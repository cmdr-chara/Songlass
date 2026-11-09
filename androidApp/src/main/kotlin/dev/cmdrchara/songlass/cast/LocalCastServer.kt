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
import java.io.InputStream
import java.io.OutputStream
import java.net.Inet4Address
import java.net.ServerSocket
import java.net.Socket
import java.security.SecureRandom
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.SynchronousQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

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
        val listener = ServerSocket(0, LISTENER_BACKLOG, address)
        // Direct handoff: an admitted socket starts on a worker immediately or is rejected,
        // so no accepted socket waits in a queue. Admission caps registered sockets at
        // MAX_LIVE_CONNECTIONS (= MAX_WORKERS), which cannot exceed the worker ceiling.
        val workers = ThreadPoolExecutor(CORE_WORKERS, MAX_WORKERS, WORKER_KEEP_ALIVE_SECONDS, TimeUnit.SECONDS,
            SynchronousQueue<Runnable>(), { task -> Thread(task, "Songlass-Cast-file").apply { isDaemon = true } },
            ThreadPoolExecutor.AbortPolicy())
        socket = listener
        executor = workers
        host = "http://${address.hostAddress}:${listener.localPort}"
        boundAddress = address
        Thread({ acceptLoop(listener, workers) }, "Songlass-Cast-listener").apply { isDaemon = true; start() }
    }

    /**
     * Accepts sockets until the listener closes.
     *
     * Every accepted socket is closed on every path: here if admission refuses it, by
     * [release] if submission is rejected, by the worker after `serve`, or by [close]'s
     * sweep if teardown wins the race. A refused socket is closed without a response
     * because writing to an unvetted peer would block the accept loop.
     */
    private fun acceptLoop(listener: ServerSocket, workers: ThreadPoolExecutor) {
        while (!listener.isClosed) {
            val client = try { listener.accept() } catch (_: IOException) { break }
            if (!admit(listener, workers, client)) {
                runCatching { client.close() }
                continue
            }
            var handedOff = false
            try {
                workers.execute {
                    try { client.use { serve(it) } } finally { release(client) }
                }
                handedOff = true
            } catch (_: RejectedExecutionException) {
                // Teardown or the transient exit of a worker: the finally closes this socket,
                // but the accept loop itself must keep running until the listener closes.
            } finally {
                if (!handedOff) release(client)
            }
        }
    }

    /**
     * Reserves one live-connection slot for an accepted [client], or refuses it.
     *
     * Runs under the server monitor, so it is serialized with [close]: the socket is either
     * registered in [clients] before close's sweep (and close closes it) or never registered
     * at all (and the accept loop closes it). The listener/executor identity check refuses a
     * socket accepted by a listener that a later session already replaced. The read timeout is
     * applied before handoff so the first read is bounded even if the worker starts late;
     * `serve` then applies the absolute header deadline.
     */
    @Synchronized private fun admit(listener: ServerSocket, workers: ThreadPoolExecutor, client: Socket): Boolean {
        if (socket !== listener || executor !== workers) return false
        if (clients.size >= MAX_LIVE_CONNECTIONS) return false
        runCatching { client.soTimeout = HEADER_DEADLINE_MS.toInt() }
        return clients.add(client)
    }

    /** Closes and unregisters one accepted socket; safe if `close()` already swept it. */
    private fun release(client: Socket) {
        runCatching { client.close() }
        clients.remove(client)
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
            client.soTimeout = HEADER_DEADLINE_MS.toInt()
            val input = client.getInputStream()
            val header = StringBuilder()
            val deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(HEADER_DEADLINE_MS)
            while (!header.endsWith("\r\n\r\n")) {
                val remainingMs = TimeUnit.NANOSECONDS.toMillis(deadline - System.nanoTime())
                if (remainingMs <= 0) { respond(client, 408, "Request Timeout"); return }
                client.soTimeout = remainingMs.coerceAtMost(HEADER_DEADLINE_MS).toInt().coerceAtLeast(1)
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
                    streamResponse(client, audio, output, headers.toByteArray(Charsets.US_ASCII), first,
                        if (method == "GET") count else 0L)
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

    /**
     * Streams one response with a progress watchdog.
     *
     * A socket read timeout does not bound writes. If a receiver stops reading while the app keeps
     * writing, the socket buffer fills, the worker blocks in `write` forever, and a few such peers
     * exhaust the small worker pool (cast streaming only: no data exposure). The watchdog closes the
     * socket when no byte has moved for [WRITE_STALL_TIMEOUT_MS], which unblocks the writer and frees
     * the worker; a slow but progressing receiver is never cut off.
     */
    private fun streamResponse(
        client: Socket,
        audio: InputStream,
        output: OutputStream,
        headers: ByteArray,
        skipBytes: Long,
        bodyBytes: Long,
    ) {
        val lastProgress = AtomicLong(System.nanoTime())
        val watchdog = Thread({
            while (!Thread.currentThread().isInterrupted) {
                try { Thread.sleep(WRITE_WATCHDOG_TICK_MS) } catch (_: InterruptedException) { return@Thread }
                if (System.nanoTime() - lastProgress.get() > WRITE_STALL_TIMEOUT_MS * 1_000_000L) {
                    runCatching { client.close() }
                    return@Thread
                }
            }
        }, "Songlass-Cast-watchdog").apply { isDaemon = true; start() }
        try {
            var skip = skipBytes
            while (skip > 0) {
                val amount = audio.skip(skip)
                if (amount <= 0) { if (audio.read() == -1) throw IOException("Short audio file"); skip-- } else skip -= amount
                lastProgress.set(System.nanoTime())
            }
            output.write(headers)
            lastProgress.set(System.nanoTime())
            var remaining = bodyBytes
            val buffer = ByteArray(32 * 1024)
            while (remaining > 0 && !client.isClosed) {
                val count = audio.read(buffer, 0, minOf(buffer.size.toLong(), remaining).toInt())
                if (count < 0) break
                output.write(buffer, 0, count)
                remaining -= count
                lastProgress.set(System.nanoTime())
            }
            output.flush()
        } finally {
            watchdog.interrupt()
        }
    }

    /**
     * Stops the server for this session. Clearing the generation under the monitor first makes
     * every later [admit] refuse, so no socket can be registered after the sweep starts. Then
     * the listener, every accepted socket (serving or not yet started), every reader and the
     * executor are closed before returning. A worker that races with this finds its socket
     * closed and [release] tolerates an entry already cleared by this sweep.
     */
    @Synchronized override fun close() {
        val listener = socket
        val workers = executor
        socket = null
        executor = null
        runCatching { listener?.close() }
        runCatching { workers?.shutdownNow() }
        clients.forEach { runCatching { it.close() } }
        clients.clear()
        readers.forEach { runCatching { it.close() } }
        readers.clear()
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

        /**
         * Maximum registered sockets the server owns at once: being served, or accepted and
         * about to be handed to a worker. The listener thread may briefly hold one more in the
         * synchronous accept-to-admit handoff and closes it as soon as the cap is seen. Kept
         * equal to [MAX_WORKERS], so every live socket has a worker slot; a socket beyond this
         * cap is closed immediately, authenticated or not. Cast playback needs one stream plus
         * a few range/prefetch requests, well within 4.
         */
        private const val MAX_LIVE_CONNECTIONS = 4

        /** Warm workers: enough for the current stream and a concurrent range request. */
        private const val CORE_WORKERS = 2

        /** Hard worker ceiling; equals the admission ceiling [MAX_LIVE_CONNECTIONS]. */
        private const val MAX_WORKERS = 4
        private const val WORKER_KEEP_ALIVE_SECONDS = 20L

        /** Kernel accept backlog; bounds connections the app has not accepted during a burst. */
        private const val LISTENER_BACKLOG = 8

        /**
         * Absolute budget for one complete request header, including deliberate delays, so a
         * byte-per-4.9 s slowloris still expires. Also the initial timeout set at admission.
         */
        private const val HEADER_DEADLINE_MS = 5_000L

        /** No response bytes moved for this long: the receiver stopped reading, close its socket. */
        private const val WRITE_STALL_TIMEOUT_MS = 15_000L
        private const val WRITE_WATCHDOG_TICK_MS = 2_000L
    }
}
