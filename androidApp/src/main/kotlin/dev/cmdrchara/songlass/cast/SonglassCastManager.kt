package dev.cmdrchara.songlass.cast

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.widget.Toast
import androidx.media3.cast.RemoteCastPlayer
import androidx.media3.cast.SessionAvailabilityListener
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.UnstableApi
import com.google.android.gms.cast.MediaStatus
import com.google.android.gms.cast.framework.CastContext
import com.google.android.gms.cast.framework.media.RemoteMediaClient
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import dev.cmdrchara.songlass.AppGraph
import dev.cmdrchara.songlass.R
import dev.cmdrchara.songlass.core.model.Track
import dev.cmdrchara.songlass.core.player.AudioOutputDevice
import dev.cmdrchara.songlass.core.player.AudioOutputKind
import dev.cmdrchara.songlass.core.player.AudioOutputRoute
import dev.cmdrchara.songlass.core.player.PlayerState
import dev.cmdrchara.songlass.core.tags.TagEditSelection
import dev.cmdrchara.songlass.playback.Media3AudioPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

/** Owns the opt-in Cast session, its local-file grants and the single playback handoff. */
@androidx.annotation.OptIn(UnstableApi::class)
class SonglassCastManager(
    private val context: Context,
    private val scope: CoroutineScope,
    private val audio: Media3AudioPlayer,
    private val graph: () -> AppGraph,
) : AutoCloseable {
    private val handler = Handler(Looper.getMainLooper())
    private val connectivity = context.getSystemService(ConnectivityManager::class.java)
    private val server = LocalCastServer(context, ::canServe, ::protectedTracks)
    private var castContext: CastContext? = null
    private var native: RemoteCastPlayer? = null
    private var adapter: CastAudioPlayer? = null
    private var client: RemoteMediaClient? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    private var active = false
    private var disconnecting = false
    private var wakeLock: PowerManager.WakeLock? = null
    private var wifiLock: WifiManager.WifiLock? = null
    private var readinessJob: Job? = null
    private var playbackJob: Job? = null
    private var closed = false

    val isAvailable: Boolean get() = !closed && GoogleApiAvailability.getInstance()
        .isGooglePlayServicesAvailable(context) == ConnectionResult.SUCCESS

    fun openPicker(owner: Context) {
        owner.startActivity(Intent(owner, CastPickerActivity::class.java).apply {
            if (owner !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }

    /** Google Play Services is not initialized until the user requests the Cast chooser. */
    fun initialize(): CastContext? {
        check(Looper.myLooper() == Looper.getMainLooper())
        castContext?.let { return it }
        if (!isAvailable) { message(R.string.cast_unavailable); return null }
        return try {
            val created = CastContext.getSharedInstance(context)
            val remote = RemoteCastPlayer.Builder(context).build()
            val playback = CastAudioPlayer(remote, scope, ::mediaItem)
            castContext = created
            native = remote
            adapter = playback
            remote.setSessionAvailabilityListener(object : SessionAvailabilityListener {
                override fun onCastSessionAvailable() {
                    // Finish RemoteCastPlayer's own session initialization before handing off.
                    handler.post { if (native === remote && remote.isCastSessionAvailable) connect() }
                }
                override fun onCastSessionUnavailable() { disconnect(endSession = false) }
            })
            readinessJob = scope.launch {
                val app = graph()
                val ready = combine(app.source.hasAccess, app.hasCompleteLibraryScan, app.isLibraryLoading,
                    app.isRestoringBackup, app.libraryRefreshFailure) { access, complete, loading, restoring, failure ->
                    access && complete && !loading && !restoring && failure == null
                }
                combine(ready, app.allTracks) { available, _ ->
                    available && (playback.currentTrack?.let(::canServe) != false)
                }.collect { allowed -> if (active && !allowed) disconnect(restoreTrack = false) }
            }
            playbackJob = scope.launch { playback.state.collect { updateWakeLocks(it) } }
            if (remote.isCastSessionAvailable) handler.post(::connect)
            created
        } catch (_: Exception) {
            native?.release()
            native = null
            adapter = null
            castContext = null
            message(R.string.cast_unavailable)
            null
        }
    }

    private fun connect() {
        if (active || disconnecting || native?.isCastSessionAvailable != true) return
        val playback = adapter ?: return
        val session = castContext?.sessionManager?.currentCastSession ?: return
        try {
            server.start()
            graph().controller.prepareForFileWrite()
            playback.setOutputRoute(AudioOutputRoute(listOf(AudioOutputDevice(null,
                session.castDevice?.friendlyName ?: "Chromecast", AudioOutputKind.Other))))
            if (!audio.attachCast(playback)) { disconnect(); return }
            active = true
            updateWakeLocks(playback.state.value)
            client = session.remoteMediaClient?.also { it.registerCallback(receiverCallback) }
            watchNetwork()
        } catch (_: Exception) {
            disconnect()
            message(R.string.cast_local_network_required)
        }
    }

    private val receiverCallback = object : RemoteMediaClient.Callback() {
        override fun onStatusUpdated() {
            val playback = adapter ?: return
            if (!active) return
            val status = client?.mediaStatus ?: return
            if (status.playerState != MediaStatus.PLAYER_STATE_IDLE) return
            val media = status.mediaInfo ?: return
            val id = media.customData?.optJSONObject("mediaItem")?.optString("mediaId")
                ?.takeIf(String::isNotBlank) ?: media.contentId
            // Capture the identity and intent together. Unknown/stale receiver items are ignored.
            val generation = playback.eventGeneration
            if (playback.trackForMediaId(id) == null) return
            when (status.idleReason) {
                MediaStatus.IDLE_REASON_FINISHED -> playback.reportPlaybackFinished(id, generation)
                MediaStatus.IDLE_REASON_ERROR -> playback.reportPlaybackFailure(id, generation)
            }
        }
    }

    private fun mediaItem(track: Track, mediaId: String): MediaItem {
        check(canServe(track)) { context.getString(R.string.cast_file_unavailable) }
        require(!track.isCueTrack) { context.getString(R.string.cast_cue_unsupported) }
        val url = server.urlFor(track)
        return MediaItem.Builder()
            .setMediaId(mediaId)
            .setUri(url)
            .setMimeType(context.contentResolver.getType(Uri.parse(track.uri)))
            .setMediaMetadata(MediaMetadata.Builder()
                .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
                .setTitle(track.title).setArtist(track.artist).setAlbumTitle(track.album)
                .setAlbumArtist(track.albumArtist).setTrackNumber(track.trackNumber).setDiscNumber(track.discNumber)
                // content:// artwork is private to this device and cannot be fetched by a receiver.
                .build())
            .build()
    }

    private fun canServe(track: Track): Boolean {
        val app = graph()
        return app.source.hasAccess.value && app.hasCompleteLibraryScan.value && !app.isLibraryLoading.value &&
            app.libraryRefreshFailure.value == null && !app.isRestoringBackup.value &&
            TagEditSelection.isCurrent(track, app.allTracks.value)
    }

    /** Called only while registering a URL on the application thread. */
    private fun protectedTracks(): List<Track> {
        return adapter?.protectedTracks().orEmpty()
    }

    private fun watchNetwork() {
        val selected = connectivity.activeNetwork ?: throw IllegalStateException("No local network")
        val address = server.boundAddress ?: throw IllegalStateException("No local address")
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onLost(network: Network) { if (network == selected) disconnect() }
            override fun onAvailable(network: Network) { if (network != selected) disconnect() }
            override fun onLinkPropertiesChanged(network: Network, properties: LinkProperties) {
                if (network == selected && properties.linkAddresses.none { it.address == address }) disconnect()
            }
        }
        networkCallback = callback
        connectivity.registerDefaultNetworkCallback(callback, handler)
    }

    /** All sockets and file descriptors close synchronously before the local writer continues. */
    fun disconnectForFileWrite() { if (active) disconnect() }

    private fun disconnect(endSession: Boolean = true, restoreTrack: Boolean = true) {
        if (disconnecting) return
        disconnecting = true
        try {
            val playback = adapter
            runCatching { client?.unregisterCallback(receiverCallback) }
            client = null
            networkCallback?.let { runCatching { connectivity.unregisterNetworkCallback(it) } }
            networkCallback = null
            if (active && playback != null) {
                // Stop network playback before restoring the local decoder in pause.
                runCatching { playback.pause() }
                graph().controller.prepareForFileWrite()
                audio.detachCast(playback, restoreTrack)
            }
            playback?.onSessionUnavailable()
            if (endSession) runCatching { castContext?.sessionManager?.endCurrentSession(true) }
        } finally {
            active = false
            server.close()
            releaseWakeLocks()
            disconnecting = false
        }
    }

    @Suppress("DEPRECATION")
    private fun updateWakeLocks(state: PlayerState) {
        if (!active || !state.isPlaying) { releaseWakeLocks(); return }
        try {
            if (wakeLock?.isHeld != true) {
                wakeLock = context.getSystemService(PowerManager::class.java)
                    .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Songlass:Cast").apply {
                        setReferenceCounted(false)
                        acquire()
                    }
            }
            val network = connectivity.activeNetwork
            val wireless = network != null && connectivity.getNetworkCapabilities(network)
                ?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
            if (wireless && wifiLock?.isHeld != true) {
                wifiLock = context.applicationContext.getSystemService(WifiManager::class.java)
                    .createWifiLock(WifiManager.WIFI_MODE_FULL_HIGH_PERF, "Songlass:Cast").apply {
                        setReferenceCounted(false)
                        acquire()
                    }
            }
        } catch (_: RuntimeException) {
            releaseWakeLocks()
            handler.post { if (active) disconnect() }
        }
    }

    private fun releaseWakeLocks() {
        wakeLock?.let { if (it.isHeld) runCatching { it.release() } }
        wifiLock?.let { if (it.isHeld) runCatching { it.release() } }
        wakeLock = null
        wifiLock = null
    }

    override fun close() {
        if (closed) return
        closed = true
        readinessJob?.cancel()
        playbackJob?.cancel()
        handler.removeCallbacksAndMessages(null)
        try { disconnect(restoreTrack = false) }
        finally {
            native?.setSessionAvailabilityListener(null)
            if (adapter != null) adapter?.release() else native?.release()
            adapter = null
            native = null
            castContext = null
        }
    }

    private fun message(resource: Int) = Toast.makeText(context, resource, Toast.LENGTH_LONG).show()
}
