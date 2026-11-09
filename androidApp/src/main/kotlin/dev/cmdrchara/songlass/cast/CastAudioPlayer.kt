package dev.cmdrchara.songlass.cast

import android.os.SystemClock
import androidx.media3.cast.RemoteCastPlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import dev.cmdrchara.songlass.core.cast.CastOccurrenceLedger
import dev.cmdrchara.songlass.core.cast.CastQueueAcknowledgement
import dev.cmdrchara.songlass.core.cast.CastQueueEdit
import dev.cmdrchara.songlass.core.cast.CastQueueMutation
import dev.cmdrchara.songlass.core.cast.CastQueueMutationKind
import dev.cmdrchara.songlass.core.cast.CastQueueOccurrence
import dev.cmdrchara.songlass.core.cast.CastQueuePolicy
import dev.cmdrchara.songlass.core.model.Track
import dev.cmdrchara.songlass.core.model.isSameFileAs
import dev.cmdrchara.songlass.core.player.AudioOutputRoute
import dev.cmdrchara.songlass.core.player.AudioPlayer
import dev.cmdrchara.songlass.core.player.PlayerEvent
import dev.cmdrchara.songlass.core.player.PlayerState
import dev.cmdrchara.songlass.core.player.PlayerStatus
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * A main-looper adapter for Media3's native Cast player. The application owns queue policy; the
 * receiver only holds the current occurrence and one prepared occurrence. Media IDs identify queue
 * slots, not files, so repeating a file and editing a queued duplicate cannot consume the wrong slot.
 *
 * The session manager owns RemoteCastPlayer's single SessionAvailabilityListener and forwards its
 * lifecycle here. It also observes receiver FINISHED/ERROR status: RemoteCastPlayer 1.11.1 maps both
 * to STATE_IDLE and never exposes STATE_ENDED or a player error. Idle alone must not advance a queue.
 */
@UnstableApi
class CastAudioPlayer(
    remote: RemoteCastPlayer,
    private val scope: CoroutineScope,
    private val mediaItemForTrack: (Track, String) -> MediaItem,
) : AudioPlayer {
    val nativePlayer: RemoteCastPlayer = remote

    private data class Selection(val track: Track, val entryId: Long?) {
        fun matches(track: Track, entryId: Long?) = this.entryId == entryId && this.track.isSameFileAs(track)
    }

    private val instanceId = UUID.randomUUID().toString()
    private var slotSerial = 0L
    private val ledger = CastOccurrenceLedger()
    private val occurrences = LinkedHashMap<String, CastQueueOccurrence>()
    private val mediaItems = mutableMapOf<String, MediaItem>()
    private var current: CastQueueOccurrence? = null
    private var nextSelection: Selection? = null
    private var preparedNext: CastQueueOccurrence? = null
    private var mutationTimeout: Job? = null
    private var mutationStartedAt = 0L
    private var pendingMutation: CastQueueMutation? = null
        set(value) {
            field = value
            mutationTimeout?.cancel()
            mutationTimeout = null
            if (value != null) {
                mutationStartedAt = monotonicTimeMs
                mutationTimeout = scope.launch(Dispatchers.Main.immediate) {
                    delay(CastQueuePolicy.acknowledgementTimeoutMs(value.kind))
                    if (!released && available && pendingMutation === value) refresh()
                }
            }
        }
    private var awaitingLoad = false
    private var queueEditsBlocked = false
    private var available = remote.isCastSessionAvailable
    private var released = false
    private var commandDepth = 0
    private var updating = false
    private var updateRequested = false
    private var ended = false
    private var failed = false
    private var failureMessage: String? = null
    private var playIntent = false
    private var position = 0L
    private var duration = 0L
    private var route: AudioOutputRoute? = null
    private var positionJob: Job? = null
    private var loadTimeout: Job? = null

    private val mutableState = MutableStateFlow(PlayerState())
    override val state = mutableState.asStateFlow()
    private val mutableEvents = MutableSharedFlow<PlayerEvent>(extraBufferCapacity = 16)
    override val events = mutableEvents.asSharedFlow()
    override val eventGeneration: Long get() = ledger.eventGeneration
    override val latestAdvance: PlayerEvent.AdvancedToNext? get() = ledger.latestAdvance
    override val monotonicTimeMs: Long get() = SystemClock.elapsedRealtime()
    override val isCasting: Boolean get() = available && !released

    /** Preserved when a session goes away; a handoff resumes this logical occurrence while paused. */
    val currentTrack: Track? get() = current?.track
    val handoffPositionMs: Long get() = position
    val advanceSerialWatermark: Long get() = ledger.advanceSerial

    /** Used by the native MediaItemConverter; mediaId is opaque and never parsed as a track ID. */
    fun trackForMediaId(mediaId: String): Track? = occurrences[mediaId]?.track

    /** Main-thread URL retention includes requests not yet visible in Cast's asynchronous timeline. */
    fun protectedTracks(): List<Track> {
        val ids = listOfNotNull(current?.mediaId, preparedNext?.mediaId) +
            pendingMutation?.ids.orEmpty() + nativeIds()
        return ids.mapNotNull { occurrences[it]?.track }
            .distinctBy { Triple(it.id, it.uri, it.artworkRevision) }
    }

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) = refresh()

        override fun onPlayerError(error: PlaybackException) {
            reportPlaybackFailure(nativePlayer.currentMediaItem?.mediaId, eventGeneration, error.message)
        }

        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo,
            newPosition: Player.PositionInfo,
            reason: Int,
        ) {
            // Defensive invalidation for direct native seeks. Application and MediaSession seeks
            // use fresh occurrences below because receiver notifications do not carry our generation.
            if (reason == Player.DISCONTINUITY_REASON_SEEK && commandDepth == 0 &&
                newPosition.mediaItem?.mediaId == current?.mediaId && !released && available) {
                invalidateSeekEvents()
            }
        }
    }

    init { nativePlayer.addListener(listener) }

    /** Floors preserve the outer AudioPlayer's counters when switching between local and Cast. */
    fun onSessionAvailable(
        generationFloor: Long = eventGeneration,
        advanceSerialFloor: Long = advanceSerialWatermark,
    ) {
        if (released) return
        ledger.beginIntent(generationFloor, advanceSerialFloor)
        available = nativePlayer.isCastSessionAvailable
        awaitingLoad = false
        pendingMutation = null
        preparedNext = null
        nextSelection = null
        current = null
        occurrences.clear()
        mediaItems.clear()
        ended = false
        failed = false
        failureMessage = null
        position = 0
        duration = 0
        queueEditsBlocked = false
        playIntent = false
        cancelLoadTimeout()
        // A stale native timeline from the previous session must not be adopted. The manager makes
        // the new handoff concrete with loadAt after installing the event-generation floors.
        publishSnapshot()
        updatePositionPolling()
    }

    fun onSessionUnavailable() {
        if (released) return
        // RemoteCastPlayer retains its last timeline and position after disconnect. Sample that
        // occurrence before freezing, but never resume it or infer a natural end from the disconnect.
        refresh()
        available = false
        awaitingLoad = false
        pendingMutation = null
        preparedNext = null
        playIntent = false
        cancelLoadTimeout()
        positionJob?.cancel()
        positionJob = null
        publishSnapshot()
    }

    override fun load(track: Track, playWhenReady: Boolean) = loadAt(track, playWhenReady, 0)

    override fun loadAt(track: Track, playWhenReady: Boolean, startPositionMs: Long) {
        if (released) return
        ledger.beginIntent()
        ended = false
        failed = false
        failureMessage = null
        queueEditsBlocked = false
        pendingMutation = null
        preparedNext = null
        awaitingLoad = false
        cancelLoadTimeout()
        playIntent = playWhenReady
        position = startPositionMs.coerceAtLeast(0).let { if (track.durationMs > 0) it.coerceAtMost(track.durationMs) else it }
        duration = track.durationMs.coerceAtLeast(0)
        val incoming = newOccurrence(track, entryId = null, alreadyCurrent = true).also { current = it }
        try {
            check(available && nativePlayer.isCastSessionAvailable)
            mediaItems[incoming.mediaId] = convert(incoming)
        } catch (failure: Exception) {
            if (failure is CancellationException) throw failure
            // Core already selected this track. Keep its identity for a safe paused local handoff;
            // never relabel the old receiver's audio as the requested unsupported file.
            position = 0
            failCurrent(failure.message, stopPrevious = true)
            return
        }
        preparedNext = prepareSelection()
        submitQueueLoad(incoming)
        refresh()
    }

    private fun submitQueueLoad(incoming: CastQueueOccurrence) {
        val items = listOfNotNull(mediaItems[incoming.mediaId], preparedNext?.mediaId?.let(mediaItems::get))
        preparedNext?.offerAsNext()
        awaitingLoad = true
        pendingMutation = CastQueueMutation(CastQueueMutationKind.Load, items.map { it.mediaId }.toSet(), incoming.mediaId)
        try {
            nativeCommand {
                nativePlayer.repeatMode = Player.REPEAT_MODE_OFF
                nativePlayer.shuffleModeEnabled = false
                nativePlayer.playWhenReady = playIntent
                nativePlayer.setMediaItems(items, 0, position)
                nativePlayer.prepare()
            }
        } catch (failure: Exception) {
            if (failure is CancellationException) throw failure
            failCurrent(failure.message, stopPrevious = true)
            return
        }
        val loadedId = incoming.mediaId
        val generation = eventGeneration
        loadTimeout = scope.launch(Dispatchers.Main.immediate) {
            delay(LOAD_TIMEOUT_MS)
            if (!released && available && awaitingLoad && current?.mediaId == loadedId && eventGeneration == generation) {
                failCurrent(null, stopPrevious = true)
            }
        }
    }

    override fun transitionTo(track: Track, playWhenReady: Boolean) = load(track, playWhenReady)
    override fun transitionToAt(track: Track, playWhenReady: Boolean, startPositionMs: Long) =
        loadAt(track, playWhenReady, startPositionMs)

    override fun setNext(track: Track?) = setNext(track, null)

    override fun setNext(track: Track?, entryId: Long?) {
        if (released) return
        refresh()
        if (track == null && nextSelection == null) return
        if (track != null && nextSelection?.matches(track, entryId) == true) {
            nextSelection = Selection(track, entryId)
            preparedNext?.track = track
            return
        }
        nextSelection = track?.let { Selection(it, entryId) }
        preparedNext = if (current != null && !failed) prepareSelection() else null
        refresh()
    }

    override fun updateMetadata(track: Track) {
        val occurrence = current?.takeIf { it.track.isSameFileAs(track) } ?: return
        occurrence.track = track
        // Cast replaceMediaItem is a remove/insert operation, not a metadata-only update. Refresh
        // application metadata now and send the new native metadata on the next explicit load.
        refresh()
    }

    override fun setVolume(volume: Float) {
        if (released || !available || !volume.isFinite()) return
        val accepted = volume.coerceIn(0f, 1f)
        if (nativePlayer.volume == accepted) return
        nativeCommand { nativePlayer.volume = accepted }
        refresh()
    }

    override fun setOutputRoute(route: AudioOutputRoute) {
        if (this.route == route) return
        this.route = route
        refresh()
    }

    override fun play() {
        if (released || !available) return
        refresh()
        val track = current?.track ?: return
        if (failed) { loadAt(track, true, position); return }
        if (ended) { loadAt(track, true, 0); return }
        playIntent = true
        nativeCommand { nativePlayer.play() }
        refresh()
    }

    override fun pause() {
        if (released) return
        refresh()
        playIntent = false
        if (available) nativeCommand { nativePlayer.pause() }
        refresh()
    }

    override fun seekTo(positionMs: Long) {
        if (released || !available) return
        refresh()
        val occurrence = current ?: return
        val target = positionMs.coerceAtLeast(0).let { if (duration > 0) it.coerceAtMost(duration) else it }
        // A delayed pre-seek FINISHED/ERROR is stamped with the generation current at reception.
        // A fresh media ID rejects it even then; loadAt retains nextSelection and the play intent.
        loadAt(occurrence.track, playIntent, target)
    }

    override fun stop() {
        if (released) return
        ledger.beginIntent()
        ended = false
        failed = false
        failureMessage = null
        playIntent = false
        awaitingLoad = false
        pendingMutation = null
        preparedNext = null
        nextSelection = null
        current = null
        position = 0
        duration = 0
        cancelLoadTimeout()
        positionJob?.cancel()
        positionJob = null
        if (available) nativeCommand {
            nativePlayer.pause()
            nativePlayer.stop()
            nativePlayer.clearMediaItems()
        }
        occurrences.clear()
        mediaItems.clear()
        publishSnapshot()
    }

    override fun release() {
        if (released) return
        stop()
        released = true
        available = false
        nativePlayer.removeListener(listener)
        nativePlayer.release()
    }

    /** Forward only the receiver's actual IDLE_REASON_FINISHED, never a generic idle callback. */
    fun reportPlaybackFinished(mediaId: String?, generation: Long = eventGeneration) {
        if (released || !available || generation != eventGeneration || mediaId == null) return
        refresh()
        if (generation != eventGeneration || current?.mediaId != mediaId || awaitingLoad || failed || ended) return
        ended = true
        position = duration.takeIf { it > 0 } ?: position
        pendingMutation = null
        cancelLoadTimeout()
        publishSnapshot()
        updatePositionPolling()
        mutableEvents.tryEmit(PlayerEvent.TrackEnded(generation))
    }

    /** Receiver errors are visible errors; skipping a file silently would consume the wrong slot. */
    fun reportPlaybackFailure(mediaId: String?, generation: Long = eventGeneration, message: String? = null) {
        if (released || !available || generation != eventGeneration || mediaId == null) return
        refresh()
        if (generation != eventGeneration || current?.mediaId != mediaId || ended) return
        failCurrent(message, stopPrevious = false)
    }

    private fun newOccurrence(track: Track, entryId: Long?, alreadyCurrent: Boolean = false): CastQueueOccurrence {
        val id = "songlass-cast:$instanceId:${++slotSerial}"
        return CastQueueOccurrence(id, track, entryId, eventGeneration, alreadyCurrent).also { occurrences[id] = it }
    }

    private fun convert(occurrence: CastQueueOccurrence): MediaItem {
        // The platform factory supplies its localized unsupported-source diagnostic first. Keep a
        // defensive no-message guard so a future factory cannot accidentally cast a whole CUE file.
        val item = mediaItemForTrack(occurrence.track, occurrence.mediaId)
        if (occurrence.track.isCueTrack) throw UnsupportedOperationException()
        return item.buildUpon().setMediaId(occurrence.mediaId).build()
    }

    private fun prepareSelection(): CastQueueOccurrence? {
        val selected = nextSelection ?: return null
        val occurrence = newOccurrence(selected.track, selected.entryId)
        return try { occurrence.also { mediaItems[it.mediaId] = convert(it) } } catch (failure: Exception) {
            if (failure is CancellationException) throw failure
            occurrences.remove(occurrence.mediaId)
            // An unsupported next item must not stop this track. At its natural end, core's explicit
            // load reports the failure with the correct selected track and without casting its source.
            null
        }
    }

    private fun invalidateSeekEvents() {
        ended = false
        val nativeIds = nativeIds().toSet()
        ledger.beginIntent(retained = (occurrences.values.filter {
            it.mediaId in nativeIds && (!it.consumed || it === current)
        } + listOfNotNull(current, preparedNext)).distinct())
    }

    private fun nativeIds(): List<String> = (0 until nativePlayer.mediaItemCount).map {
        nativePlayer.getMediaItemAt(it).mediaId
    }

    private fun refresh() {
        if (released) return
        if (updating || commandDepth > 0) { updateRequested = true; return }
        updating = true
        try {
            do {
                updateRequested = false
                val advance = reconcileOccurrence()
                acknowledgeMutation()
                publishSnapshot()
                // The retained occurrence always precedes both incoming state and its Flow event.
                if (advance != null) mutableEvents.tryEmit(advance)
                reconcileQueue()
                pruneOccurrences()
                updatePositionPolling()
            } while (updateRequested && !released)
        } finally { updating = false }
    }

    private fun reconcileOccurrence(): PlayerEvent.AdvancedToNext? {
        if (!available || failed || ended) return null
        val currentId = nativePlayer.currentMediaItem?.mediaId ?: return null
        val incoming = occurrences[currentId]?.takeIf { it.generation == eventGeneration } ?: return null
        if (incoming === current) {
            awaitingLoad = false
            cancelLoadTimeout()
            return null
        }
        val advance = ledger.accept(incoming, current?.mediaId) ?: return null
        current = incoming
        position = 0
        duration = incoming.track.durationMs.coerceAtLeast(0)
        awaitingLoad = false
        cancelLoadTimeout()
        if (nextSelection?.matches(incoming.track, incoming.entryId) == true) {
            nextSelection = null
            preparedNext = null
        }
        return advance
    }

    private fun acknowledgeMutation() {
        val pending = pendingMutation ?: return
        val ids = nativeIds()
        val currentId = nativePlayer.currentMediaItem?.mediaId
        when (CastQueuePolicy.acknowledgement(pending, ids, currentId, current?.mediaId, awaitingLoad,
            monotonicTimeMs - mutationStartedAt)) {
            CastQueueAcknowledgement.Confirmed -> pendingMutation = null
            CastQueueAcknowledgement.Waiting -> Unit
            CastQueueAcknowledgement.TimedOut -> failCurrent(null, stopPrevious = false)
        }
    }

    private fun reconcileQueue() {
        if (!available || failed || ended || awaitingLoad || queueEditsBlocked) return
        val active = current ?: return
        if (active.generation != eventGeneration || nativePlayer.currentMediaItem?.mediaId != active.mediaId) return
        val ids = nativeIds()
        val index = nativePlayer.currentMediaItemIndex
        val edit = CastQueuePolicy.nextEdit(ids, index, active.mediaId, preparedNext?.mediaId, pendingMutation) ?: return
        try {
            when (edit) {
                is CastQueueEdit.Remove -> {
                    pendingMutation = CastQueueMutation(CastQueueMutationKind.Remove, edit.ids)
                    nativeCommand { nativePlayer.removeMediaItems(edit.fromIndex, edit.toIndex) }
                }
                is CastQueueEdit.Append -> {
                    val nextItem = mediaItems[edit.mediaId] ?: return
                    preparedNext?.offerAsNext()
                    pendingMutation = CastQueueMutation(CastQueueMutationKind.Append, setOf(edit.mediaId))
                    nativeCommand { nativePlayer.addMediaItem(nextItem) }
                }
                CastQueueEdit.RebuildCurrent -> rebuildCurrentAfterRemovalRace(active)
            }
        } catch (failure: Exception) {
            if (failure is CancellationException) throw failure
            // Native queue edits are asynchronous. Retrying blindly can duplicate an append, while
            // continuing with an unconfirmed removal can play a deselected slot. Pause with an error;
            // explicit play makes a fresh load of the logical current item and reviewed next intent.
            queueEditsBlocked = true
            failCurrent(failure.message, stopPrevious = false)
        }
    }

    private fun rebuildCurrentAfterRemovalRace(active: CastQueueOccurrence) {
        // The in-flight remove targets the old native UID. Rebuild under fresh IDs so it cannot
        // delete the incoming audio after it became current. This is the same logical occurrence:
        // preserve generation and latestAdvance until the controller has reconciled that slot.
        occurrences.values.filter { it.generation == eventGeneration }.forEach { it.retire() }
        val replacement = newOccurrence(active.track, active.entryId, alreadyCurrent = true)
        current = replacement
        try { mediaItems[replacement.mediaId] = convert(replacement) } catch (failure: Exception) {
            if (failure is CancellationException) throw failure
            failCurrent(failure.message, stopPrevious = true)
            return
        }
        preparedNext = prepareSelection()
        submitQueueLoad(replacement)
        updateRequested = true
    }

    private fun publishSnapshot() {
        val occurrence = current
        val observed = available && occurrence != null && occurrence.generation == eventGeneration &&
            nativePlayer.currentMediaItem?.mediaId == occurrence.mediaId && !awaitingLoad
        if (observed && !ended && !failed) {
            position = nativePlayer.currentPosition.coerceAtLeast(0)
            duration = nativePlayer.duration.takeIf { it > 0 } ?: occurrence!!.track.durationMs.coerceAtLeast(0)
            if (nativePlayer.playbackState == Player.STATE_READY || nativePlayer.playbackState == Player.STATE_BUFFERING) {
                playIntent = nativePlayer.playWhenReady
            }
        }
        val status = when {
            occurrence == null || !available -> PlayerStatus.Idle
            failed -> PlayerStatus.Error
            ended -> PlayerStatus.Ended
            awaitingLoad -> PlayerStatus.Buffering
            !observed -> PlayerStatus.Idle
            nativePlayer.playbackState == Player.STATE_BUFFERING -> PlayerStatus.Buffering
            nativePlayer.playbackState == Player.STATE_READY -> PlayerStatus.Ready
            else -> PlayerStatus.Idle
        }
        mutableState.value = PlayerState(
            status = status,
            playWhenReady = available && playIntent && !failed,
            positionMs = position,
            durationMs = duration,
            errorMessage = failureMessage.takeIf { failed },
            playbackSpeed = if (observed) nativePlayer.playbackParameters.speed else 1f,
            outputRoute = route.takeIf { available },
            positionSampledAtMs = monotonicTimeMs,
            positionAdvancing = observed && !failed && !ended && nativePlayer.isPlaying,
        )
    }

    private fun failCurrent(message: String?, stopPrevious: Boolean) {
        failed = true
        failureMessage = message
        playIntent = false
        ended = false
        awaitingLoad = false
        pendingMutation = null
        preparedNext = null
        cancelLoadTimeout()
        publishSnapshot()
        if (available) {
            try {
                nativeCommand {
                    nativePlayer.pause()
                    if (stopPrevious) {
                        nativePlayer.stop()
                        nativePlayer.clearMediaItems()
                    }
                }
            } catch (failure: Exception) { if (failure is CancellationException) throw failure }
        }
        updatePositionPolling()
    }

    private inline fun nativeCommand(command: () -> Unit) {
        commandDepth++
        try { command() } finally { commandDepth-- }
    }

    private fun cancelLoadTimeout() { loadTimeout?.cancel(); loadTimeout = null }

    private fun updatePositionPolling() {
        val polling = !released && available && !failed && !ended && !awaitingLoad &&
            nativePlayer.currentMediaItem?.mediaId == current?.mediaId && current?.generation == eventGeneration && nativePlayer.isPlaying
        if (!polling) {
            positionJob?.cancel()
            positionJob = null
        } else if (positionJob?.isActive != true) {
            positionJob = scope.launch(Dispatchers.Main.immediate) {
                while (isActive) {
                    delay(POSITION_INTERVAL_MS)
                    refresh()
                }
            }
        }
    }

    private fun pruneOccurrences() {
        if (occurrences.size <= RETAINED_OCCURRENCES) return
        val protected = nativeIds().toSet() + listOfNotNull(current?.mediaId, preparedNext?.mediaId) +
            pendingMutation?.ids.orEmpty()
        val obsolete = occurrences.keys.filterNot { it in protected }.take(occurrences.size - RETAINED_OCCURRENCES)
        obsolete.forEach { occurrences.remove(it); mediaItems.remove(it) }
    }

    private companion object {
        const val POSITION_INTERVAL_MS = 250L
        const val LOAD_TIMEOUT_MS = 20_000L
        const val RETAINED_OCCURRENCES = 64
    }
}
