package dev.cmdrchara.songlass.cast

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.util.Base64
import dev.cmdrchara.songlass.core.cast.HttpByteRange
import dev.cmdrchara.songlass.core.model.Track
import java.io.Closeable
import java.io.IOException
import java.net.Inet4Address
import java.net.ServerSocket
import java.net.Socket
import java.security.SecureRandom
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit

/** Session-only LAN serving of explicitly queued MediaStore files, through unguessable URLs. */
class LocalCastServer(
    private val context: Context,
    private val canServe: (Track) -> Boolean,
    private val protectedTracks: () -> List<Track>,
) : Closeable {
    private data class Grant(val uri: Uri, val mimeType: String, val track: Track)
    private val random = SecureRandom()
    private val grants = ConcurrentHashMap<String, Grant>()
    private val urls = LinkedHashMap<String, String>()
    private val clients = ConcurrentHashMap.newKeySet<Socket>()
    private val readers = ConcurrentHashMap.newKeySet<Closeable>()
    private var socket: ServerSocket? = null
    private var executor: ThreadPoolExecutor? = null
    private var host: String? = null
    @Volatile var boundAddress: Inet4Address? = null
        private set

    @Synchronized fun start() {
        if (socket != null) return
        val connectivity = context.getSystemService(ConnectivityManager::class.java)
        val network = connectivity.activeNetwork ?: throw IOException("No local network")
        val capabilities = connectivity.getNetworkCapabilities(network) ?: throw IOException("No local network")
        check(capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) || capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) {
            "Casting local files requires Wi-Fi or Ethernet"
        }
        val address = connectivity.getLinkProperties(network)?.linkAddresses?.map { it.address }
            ?.filterIsInstance<Inet4Address>()?.firstOrNull { !it.isLoopbackAddress && !it.isLinkLocalAddress }
            ?: throw IOException("No local IPv4 address")
        val listener = ServerSocket(0, 8, address)
        val workers = ThreadPoolExecutor(2, 4, 20, TimeUnit.SECONDS, ArrayBlockingQueue(4),
            { task -> Thread(task, "Songlass-Cast-file").apply { isDaemon = true } }, ThreadPoolExecutor.AbortPolicy())
        socket = listener
        executor = workers
        host = "http://${address.hostAddress}:${listener.localPort}"
        boundAddress = address
        Thread({
            while (!listener.isClosed) {
                val client = try { listener.accept() } catch (_: IOException) { break }
                clients.add(client)
                try { workers.execute { try { client.use { serve(it) } } finally { clients.remove(client) } } }
                catch (_: java.util.concurrent.RejectedExecutionException) { clients.remove(client); client.close() }
            }
        }, "Songlass-Cast-listener").apply { isDaemon = true; start() }
    }

    /** CUE clips are rejected rather than silently casting the entire underlying album. */
    @Synchronized fun urlFor(track: Track): String {
        check(canServe(track)) { "The library file is no longer available" }
        require(!track.isCueTrack) { "CUE segments cannot be cast" }
        val uri = Uri.parse(track.uri)
        require(uri.scheme == "content" && uri.authority == "media") { "Only indexed local audio can be cast" }
        start()
        val identity = identityOf(track)
        urls[identity]?.let { return it }
        val mime = context.contentResolver.getType(uri)?.takeIf { it.startsWith("audio/") }
            ?: throw IOException("Unknown audio format")
        require(mime in SUPPORTED_MIME_TYPES) { "Audio format unsupported by Cast" }
        val token = Base64.encodeToString(ByteArray(32).also(random::nextBytes), Base64.NO_WRAP or Base64.NO_PADDING or Base64.URL_SAFE)
        grants[token] = Grant(uri, mime, track)
        return "$host/audio/$token".also {
            urls[identity] = it
            // Pin native current/prefetched occurrences through queue edits. Repeated next changes
            // must not revoke a long current track's URL before a later seek/range retry.
            val protected = (protectedTracks() + track).map(::identityOf).toSet()
            while (urls.size > 8) {
                val oldest = urls.entries.firstOrNull { it.key !in protected } ?: break
                grants.remove(oldest.value.substringAfterLast('/'))
                urls.remove(oldest.key)
            }
        }
    }

    private fun identityOf(track: Track): String = "${track.id}:${track.uri}:${track.artworkRevision}"

    private fun serve(client: Socket) {
        try {
            client.soTimeout = 5_000
            val input = client.getInputStream()
            val header = StringBuilder()
            val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5)
            while (!header.endsWith("\r\n\r\n")) {
                val remainingMs = TimeUnit.NANOSECONDS.toMillis(deadline - System.nanoTime())
                if (remainingMs <= 0) { respond(client, 408, "Request Timeout"); return }
                client.soTimeout = remainingMs.coerceAtMost(5_000).toInt().coerceAtLeast(1)
                val next = input.read()
                if (next < 0 || next > 127 || header.length >= 8_192) { respond(client, 400, "Bad Request"); return }
                header.append(next.toChar())
            }
            val lines = header.toString().split("\r\n")
            val request = lines.first().split(' ')
            if (request.size != 3 || request[2] !in listOf("HTTP/1.0", "HTTP/1.1")) { respond(client, 400, "Bad Request"); return }
            val method = request[0]
            if (method !in setOf("GET", "HEAD", "OPTIONS")) { respond(client, 405, "Method Not Allowed", "Allow: GET, HEAD, OPTIONS\r\n"); return }
            val path = request[1]
            if (!Regex("/audio/[A-Za-z0-9_-]{43}").matches(path)) { respond(client, 404, "Not Found"); return }
            val grant = grants[path.substringAfterLast('/')] ?: run { respond(client, 404, "Not Found"); return }
            if (!canServe(grant.track)) { respond(client, 404, "Not Found"); return }
            if (method == "OPTIONS") {
                respond(client, 204, "No Content", "Access-Control-Allow-Methods: GET, HEAD, OPTIONS\r\nAccess-Control-Allow-Headers: Range, Content-Type, Accept-Encoding\r\n")
                return
            }
            val ranges = lines.drop(1).filter { it.substringBefore(':').equals("Range", true) }
            if (ranges.size > 1) { respond(client, 400, "Bad Request"); return }
            val opened = synchronized(this) {
                    if (socket == null || grants[path.substringAfterLast('/')] !== grant || !canServe(grant.track)) return
                    // Opening and registration share close's monitor: no reader can appear after
                    // the synchronous file-write boundary has returned.
                    context.contentResolver.openAssetFileDescriptor(grant.uri, "r")?.also(readers::add)
                }
            opened?.use { descriptor ->
                try {
                val length = descriptor.length.takeIf { it >= 0 } ?: descriptor.parcelFileDescriptor.statSize
                if (length < 0) { respond(client, 503, "Service Unavailable"); return }
                val range = HttpByteRange.parse(ranges.singleOrNull()?.substringAfter(':')?.trim(), length)
                if (range == HttpByteRange.Unsatisfiable) { respond(client, 416, "Range Not Satisfiable", "Content-Range: bytes */$length\r\n"); return }
                val selected = range as? HttpByteRange.Partial
                val first = selected?.first ?: 0
                val count = selected?.length ?: length
                val headers = buildString {
                    append("HTTP/1.1 ${if (selected == null) "200 OK" else "206 Partial Content"}\r\n")
                    append("Content-Type: ${grant.mimeType}\r\nContent-Length: $count\r\nAccept-Ranges: bytes\r\n")
                    if (selected != null) append("Content-Range: bytes ${selected.first}-${selected.last}/$length\r\n")
                    append(CORS_HEADERS)
                    append("Cache-Control: no-store\r\nConnection: close\r\n\r\n")
                }
                val output = client.getOutputStream()
                // Opening the bounded stream before sending success also catches lost permissions.
                descriptor.createInputStream().use { audio ->
                    var skip = first
                    while (skip > 0) {
                        val amount = audio.skip(skip)
                        if (amount <= 0) { if (audio.read() == -1) throw IOException("Short audio file"); skip-- } else skip -= amount
                    }
                    output.write(headers.toByteArray(Charsets.US_ASCII))
                    if (method == "GET") {
                        var remaining = count
                        val buffer = ByteArray(32 * 1024)
                        while (remaining > 0 && !client.isClosed) {
                            val n = audio.read(buffer, 0, minOf(buffer.size.toLong(), remaining).toInt())
                            if (n < 0) break
                            output.write(buffer, 0, n)
                            remaining -= n
                        }
                    }
                    output.flush()
                }
                } finally { readers.remove(descriptor) }
            } ?: respond(client, 404, "Not Found")
        } catch (_: Exception) {
            // A disconnected receiver, revoked URI or short file closes this response only.
        }
    }

    private fun respond(client: Socket, status: Int, message: String, extra: String = "") {
        client.getOutputStream().write("HTTP/1.1 $status $message\r\n${extra}${CORS_HEADERS}Content-Length: 0\r\nCache-Control: no-store\r\nConnection: close\r\n\r\n".toByteArray(Charsets.US_ASCII))
    }

    @Synchronized override fun close() {
        runCatching { socket?.close() }
        socket = null
        clients.forEach { runCatching { it.close() } }
        clients.clear()
        readers.forEach { runCatching { it.close() } }
        readers.clear()
        executor?.shutdownNow()
        executor = null
        grants.clear()
        urls.clear()
        host = null
        boundAddress = null
    }

    companion object {
        // Receiver web runtimes require CORS. Access still requires an unguessable live grant;
        // no credentials/cookies are accepted and there is no discovery or directory endpoint.
        private const val CORS_HEADERS = "Access-Control-Allow-Origin: *\r\nAccess-Control-Expose-Headers: Content-Length, Content-Range, Accept-Ranges\r\n"
        private val SUPPORTED_MIME_TYPES = setOf("audio/mpeg", "audio/mp3", "audio/mp4", "audio/aac", "audio/x-aac",
            "audio/flac", "audio/x-flac", "audio/ogg", "audio/opus", "audio/vorbis", "audio/wav", "audio/x-wav", "audio/webm")
    }
}
