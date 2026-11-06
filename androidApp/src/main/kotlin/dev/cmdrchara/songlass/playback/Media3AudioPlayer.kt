package dev.cmdrchara.songlass.playback

import dev.cmdrchara.songlass.core.player.AudioFocusPolicy
import dev.cmdrchara.songlass.core.player.AudioFocusSettings
import dev.cmdrchara.songlass.core.player.AudioOutputMode
import dev.cmdrchara.songlass.core.player.AudioOutputStatus
import dev.cmdrchara.songlass.core.player.FocusDucking
import dev.cmdrchara.songlass.cast.CastAudioPlayer
import dev.cmdrchara.songlass.core.player.FocusChange
import dev.cmdrchara.songlass.core.player.FocusDecision
import dev.cmdrchara.songlass.core.player.FocusPlaybackAction

import android.net.Uri
import android.os.Handler
import android.os.SystemClock
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.extractor.metadata.id3.InternalFrame
import androidx.media3.extractor.metadata.id3.TextInformationFrame
import androidx.media3.extractor.metadata.vorbis.VorbisComment
import dev.cmdrchara.songlass.core.player.ReplayGainTags
import dev.cmdrchara.songlass.core.player.ReplayGain
import dev.cmdrchara.songlass.core.player.ReplayGainMode
import dev.cmdrchara.songlass.core.player.AudioEffectsSettings
import androidx.media3.common.PlaybackParameters
import dev.cmdrchara.songlass.core.player.ReplayGainSettings
import dev.cmdrchara.songlass.core.player.ReplayGainPlan
import dev.cmdrchara.songlass.core.player.EqualizerProcessing
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import dev.cmdrchara.songlass.core.equalizer.EqChain
import dev.cmdrchara.songlass.core.model.Track
import dev.cmdrchara.songlass.core.model.isSameFileAs
import dev.cmdrchara.songlass.core.player.AudioFormatInfo
import dev.cmdrchara.songlass.core.player.AudioPlayer
import dev.cmdrchara.songlass.core.player.AudioOutputRoute
import dev.cmdrchara.songlass.core.player.TransportAction
import dev.cmdrchara.songlass.core.player.TransportFader
import dev.cmdrchara.songlass.core.player.TransportFadeSettings
import dev.cmdrchara.songlass.core.player.TransportFadeStep
import dev.cmdrchara.songlass.core.player.OutputDisconnect
import dev.cmdrchara.songlass.core.player.ReplayGainApplication
import dev.cmdrchara.songlass.core.player.Crossfade
import dev.cmdrchara.songlass.core.player.CrossfadeKind
import dev.cmdrchara.songlass.core.player.CrossfadeSkipReason
import dev.cmdrchara.songlass.core.player.CrossfadeStatus
import dev.cmdrchara.songlass.core.player.CrossfadeInterruption
import dev.cmdrchara.songlass.core.player.CrossfadePhase
import dev.cmdrchara.songlass.core.player.CrossfadePlan
import dev.cmdrchara.songlass.core.player.CrossfadeResolution
import dev.cmdrchara.songlass.core.player.PlayerEvent
import dev.cmdrchara.songlass.core.player.PlayerState
import dev.cmdrchara.songlass.core.player.PlayerStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * [AudioPlayer] backed by Media3's ExoPlayer. The queue lives in core's PlaybackController; the
 * player holds at most the current track and the next one ([setNext]), so ExoPlayer can join
 * them without a gap. Must be used from the main thread, like ExoPlayer itself.
 *
 * **Crossfade** ([setCrossfade], off by default) overlaps the decoded audio of two tracks. It needs
 * a second ExoPlayer, which [standbyFactory] builds on demand and which is released again when
 * crossfade is turned off. With crossfade on, the next track is prepared, paused and silent, on the
 * second player; shortly before the current track ends it starts, and the gains of both follow
 * [Crossfade.gains], driven by the playback position of the track that fades out. The incoming
 * track becomes the current one the moment it starts (one [PlayerEvent.AdvancedToNext], the queue
 * moves, [activePlayer] changes so the media session follows). Afterwards the two players swap roles.
 * Whenever an overlap is not possible (unknown or short durations, a standby that fails or is late,
 * repeat one) the next track is joined gaplessly in the active player, exactly as with crossfade off.
 *
 * Every decoder leaves native focus to one session request, shared across overlap handovers.
 */
@androidx.annotation.OptIn(UnstableApi::class)
class Media3AudioPlayer(
    primaryPlayer: ExoPlayer,
    private val scope: CoroutineScope,
    equalizer: EqualizerProcessor? = null,
    context: android.content.Context,
    private val outputController: UsbOutputController? = null,
    private val reconcileBeforeHandoff: () -> Unit = {},
    private val standbyFactory: (() -> PlayerVoice)? = null,
) : AudioPlayer {
    internal var onRelease: (() -> Unit)? = null
    private var localEventGeneration: Long = 0
    override val eventGeneration: Long get() = remote?.eventGeneration ?: localEventGeneration
    private var localLatestAdvance: PlayerEvent.AdvancedToNext? = null
    override val latestAdvance: PlayerEvent.AdvancedToNext? get() = remote?.latestAdvance ?: localLatestAdvance
    private var advanceSerial = 0L
    override val monotonicTimeMs: Long get() = SystemClock.elapsedRealtime()
    private var localLatestDisconnect: OutputDisconnect? = null
    override val latestDisconnect: OutputDisconnect? get() = if (remote != null) null else localLatestDisconnect
    private var disconnectOccurrence = 0L
    private var remote: CastAudioPlayer? = null
    private var remoteStateJob: Job? = null
    private var remoteEventJob: Job? = null
    private var outputStatusJob: Job? = null
    private var sessionPlayerJob: Job? = null
    override val isCasting: Boolean get() = remote != null
    private val directOutput: Boolean get() = outputController?.mode?.let { it != AudioOutputMode.Standard } == true
    private val strictUsb: Boolean get() = outputController?.mode == AudioOutputMode.UsbBitPerfect
    override val outputStatus: StateFlow<AudioOutputStatus> = outputController?.status ?: MutableStateFlow(AudioOutputStatus())
    override val supportsAdvancedOutput: Boolean get() = outputController != null && !isCasting
    /** Native focus/item callbacks must not expose a half-committed automatic handover. */
    private var automaticHandoverInProgress = false
    private var cancellingSuppressedTransition = false
    override val supportsCrossfade: Boolean get() = standbyFactory != null && !directOutput && !isCasting
    private val _state = MutableStateFlow(PlayerState(outputRoute = AudioOutputRoute()))
    override val state: StateFlow<PlayerState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<PlayerEvent>(extraBufferCapacity = 16)
    override val events: Flow<PlayerEvent> = _events.asSharedFlow()
    private val _visualization = MutableStateFlow(dev.cmdrchara.songlass.core.player.AudioVisualization.Empty)
    override val visualization = _visualization.asStateFlow()
    override val supportsVisualization: Boolean get() = primary.equalizer != null && !directOutput && !isCasting
    private var visualizationEnabled = false
    private var visualizationJob: Job? = null

    override fun setVisualizationEnabled(enabled: Boolean) {
        visualizationEnabled = enabled && supportsVisualization
        primary.equalizer?.visualization?.enabled = visualizationEnabled
        secondary?.equalizer?.visualization?.enabled = visualizationEnabled
        if (!visualizationEnabled) _visualization.value = dev.cmdrchara.songlass.core.player.AudioVisualization.Empty
    }

    private val primary = PlayerVoice(primaryPlayer, equalizer, focusOwner = true)
    private var secondary: PlayerVoice? = null

    /** The voice that plays the current track; everything the app sees comes from it. */
    private var active: PlayerVoice = primary

    /** The ExoPlayer of the current track. It changes when crossfade swaps the players. */
    val exoPlayer: ExoPlayer get() = active.player

    private val _activePlayer = MutableStateFlow(primaryPlayer)

    /** Emits the ExoPlayer that plays the current track, so the media session can follow it. */
    val activePlayer: StateFlow<ExoPlayer> = _activePlayer.asStateFlow()
    private val _sessionPlayer = MutableStateFlow<Player>(primaryPlayer)
    /** The notification and external controllers follow local and Cast playback alike. */
    val sessionPlayer: StateFlow<Player> = _sessionPlayer.asStateFlow()

    /** The session exposes the requested playback intent while this decoder prepares in pause. */
    val isPreparingManualTransition: Boolean get() = manualPreparing != null

    private val handler = Handler(primaryPlayer.applicationLooper)
    private val focusPolicy = AudioFocusPolicy()
    private var configuredFocus = AudioFocusSettings()
    private var applyingFocus = false
    private val nativeFocus = AndroidAudioFocus(context, handler, ::onFocusChanged, ::onCallChanged) {
        if (pauseOnDisconnect) focusPolicy.cancelResume()
    }
    override val supportsAudioFocusSettings: Boolean get() = true
    override val supportsHeadphoneSettings: Boolean get() = true
    val focusGain: Float get() = focusPolicy.gain
    val appliedFocusSettings get() = focusPolicy.settings
    var lastFocusChange: FocusChange? = null
        private set
    var focusChangeSerial = 0L
        private set
    private val playbackIntent: Boolean get() = !hasPendingTransportIntent &&
        active.player.playerError == null &&
        (resumeAfterEdit || active.player.playWhenReady || fading?.player?.playWhenReady == true)

    private fun acquireFocusForPlay(): Boolean {
        applyFocusDecision(focusPolicy.callChanged(handleAudioFocus && nativeFocus.callActive, playbackIntent,
            fading == null && !hasPendingTransportIntent && editingUri == null))
        if (!focusPolicy.explicitPlay()) return false
        if (!handleAudioFocus) return true
        if (!nativeFocus.acquire()) return false
        applyFocusDecision(focusPolicy.changed(FocusChange.Gain, playing = false))
        return true
    }

    private fun onFocusChanged(change: FocusChange) {
        if (!handleAudioFocus || isCasting) return
        lastFocusChange = change
        focusChangeSerial++
        // Reading the current mode also covers focus/mode callback ordering on the application loop.
        val wasPlaying = playbackIntent
        val resumable = fading == null && !hasPendingTransportIntent && editingUri == null
        val inCall = nativeFocus.callActive
        if (inCall) applyFocusDecision(focusPolicy.callChanged(true, wasPlaying, resumable))
        applyFocusDecision(focusPolicy.changed(change, wasPlaying, resumable))
        if (!inCall) applyFocusDecision(focusPolicy.callChanged(false, playing = false))
    }

    private fun onCallChanged(active: Boolean) {
        if (!handleAudioFocus || isCasting) return
        applyFocusDecision(focusPolicy.callChanged(active, playbackIntent,
            fading == null && !hasPendingTransportIntent && editingUri == null))
    }

    private fun applyFocusDecision(decision: FocusDecision) {
        val previous = applyingFocus
        applyingFocus = true
        try {
            when (decision.action) {
                FocusPlaybackAction.Pause -> {
                    resumeAfterEdit = false
                    interruptTransport()
                    if (fading != null) cancelTransitionInPause() else pauseImmediately()
                }
                FocusPlaybackAction.Resume -> {
                    if (loadedTrack != null && editingUri == null && fading == null) active.player.play()
                }
                FocusPlaybackAction.None -> Unit
            }
            primary.focusGain = if (strictUsb) 1f else decision.gain
            primary.applyVolume()
            secondary?.let { it.focusGain = if (strictUsb) 1f else decision.gain; it.applyVolume() }
            publishState()
        } finally { applyingFocus = previous }
    }


    private enum class NextPlacement {
        /** Nothing follows, or the next track is not held anywhere yet. */
        None,

        /** The next track is the active player's second item (gapless). */
        Active,

        /** The next track is prepared on the other player, waiting for the overlap. */
        Standby,
    }

    private var positionJob: Job? = null
    private var processingJob: Job? = null
    private var nextTrack: Track? = null
    private var nextEntryId: Long? = null
    private var nextPlacement = NextPlacement.None
    private var transportSettings = TransportFadeSettings()
    private var configuredTransport = TransportFadeSettings()
    private var configuredCrossfade = 0L
    private var configuredManualCrossfade = 0L
    private val transport = TransportFader()
    override val supportsTransportFades: Boolean get() = !directOutput && !isCasting
    val hasPendingTransportIntent: Boolean get() = transport.pendingAction == TransportAction.Pause || transport.pendingAction == TransportAction.Stop
    val transportFadeGain: Float get() = transport.gain
    val isTransportFading: Boolean get() = transport.isRunning
    private var crossfadeMs = 0L
    private var manualCrossfadeMs = 0L
    /** Non-zero only for the synchronous load/transition being prepared. */
    private var initialPositionMs = 0L
    private var outputVolume = 1f
    private var replayGainMode = ReplayGainMode.Off
    private var replayGainSettings = ReplayGainSettings()
    private var audioEffects = AudioEffectsSettings()
    override val supportsAudioEffects: Boolean get() = primary.equalizer != null && !directOutput && !isCasting
    override val supportsReplayGainProcessing: Boolean get() = primary.equalizer != null && !directOutput && !isCasting
    private var replayGainSnapshot = ReplayGainApplication(ReplayGainMode.Off, 1f)
    private var replayGainSnapshotTags: ReplayGainTags? = null
    private var outputRoute = AudioOutputRoute()
    override val handlesReplayGain: Boolean get() = true
    private var chain: EqChain = EqChain.Flat

    /** Next track that must join gaplessly although crossfade is on (it failed or cannot overlap). */
    private var noOverlapFor: String? = null
    private var noOverlapReason: CrossfadeSkipReason? = null
    private var nextSkipReason: CrossfadeSkipReason? = null
    private var fading: PlayerVoice? = null
    private var fadePlan: CrossfadePlan? = null
    private var manualPreparing: Long? = null
    private var lastCrossfadeStatus: CrossfadeStatus? = null
    private var editingUri: String? = null
    private var resumeAfterEdit = false
    private var positionAfterEdit = 0L
    private var reportedDisconnect = false

    private var overlapsStarted = 0
    private var overlapsCompleted = 0
    private var handOvers = 0
    private var fallbacks = 0
    private var lastFallback: String? = null

    private val loadedTrack: Track? get() = active.track

    init {
        primary.applyInterruptionPolicy(true)
        attach(primary)
        sessionPlayerJob = scope.launch {
            activePlayer.collect { if (remote == null) _sessionPlayer.value = it }
        }
        outputStatusJob = scope.launch {
            outputStatus.collect { status ->
                if (strictUsb && status.issue != null && !isCasting) {
                    val wasPlaying = playbackIntent
                    focusPolicy.cancelResume()
                    pauseImmediately()
                    cancelTransport()
                    if (wasPlaying && status.issue == dev.cmdrchara.songlass.core.player.AudioOutputIssue.DeviceDisconnected && !reportedDisconnect) {
                        reportedDisconnect = true
                        localLatestDisconnect = OutputDisconnect(++disconnectOccurrence, monotonicTimeMs)
                        _events.emit(PlayerEvent.PausedByDisconnect)
                    }
                }
                publishState()
            }
        }
        visualizationJob = scope.launch {
            activePlayer.collectLatest { observedPlayer ->
                _visualization.value = dev.cmdrchara.songlass.core.player.AudioVisualization.Empty
                active.equalizer?.visualization?.frame?.collect { frame ->
                    if (visualizationEnabled && active.player === observedPlayer) _visualization.value = frame
                }
            }
        }
        // Follow the current voice, cancelling the old subscription on each crossfade handover.
        // Processor configuration also updates information while paused, without another poller.
        processingJob = scope.launch {
            activePlayer.collectLatest { observedPlayer ->
                active.equalizer?.let { processor ->
                    combine(processor.processingInfo, processor.replayGainApplication) { _, _ -> Unit }.collect {
                        if (active.player === observedPlayer) {
                            updateBaseVolume(active)
                            publishState()
                        }
                    }
                }
            }
        }
    }

    private fun attach(voice: PlayerVoice) {
        voice.player.addListener(object : Player.Listener {
            override fun onEvents(player: Player, events: Player.Events) {
                if (isCasting) return
                if (voice === active) publishState()
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                if (isCasting) return
                if (voice === active) onGaplessTransition(mediaItem, reason)
            }

            override fun onTracksChanged(tracks: Tracks) {
                if (isCasting) return
                voice.replayGain = readReplayGain(tracks)
                updateBaseVolume(voice)
                if (voice === active) publishState()
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                if (isCasting) return
                if (!applyingFocus && !playWhenReady && voice === active &&
                    reason == Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST) focusPolicy.cancelResume()
                if (playWhenReady && (voice === active || voice === fading)) {
                    localLatestDisconnect = null
                    reportedDisconnect = false
                }
                // Either receiver can observe the unplug first. Report before mirroring the pause,
                // which otherwise turns the active voice's later callback into a no-op.
                if (!playWhenReady && reason == Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_BECOMING_NOISY &&
                    (voice === active || voice === fading) && !reportedDisconnect) {
                    focusPolicy.cancelResume()
                    reportedDisconnect = true
                    localLatestDisconnect = OutputDisconnect(++disconnectOccurrence, monotonicTimeMs)
                    _events.tryEmit(PlayerEvent.PausedByDisconnect)
                }
                // Only one player owns audio focus and each one watches its own noisy-output
                // broadcast. During an overlap a system pause of one must stop the other as well.
                if (reason == Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_FOCUS_LOSS ||
                    reason == Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_BECOMING_NOISY
                ) {
                    val partner = when {
                        voice === active -> fading
                        voice === fading -> active
                        else -> null
                    }
                    // The selected incoming item stays paused until READY and the envelope starts.
                    // A focus regain on the outgoing voice must not silently consume its intro.
                    val awaitingManualStart = manualPreparing != null && partner === active && playWhenReady
                    if (partner != null && !awaitingManualStart && partner.player.playWhenReady != playWhenReady) {
                        partner.player.playWhenReady = playWhenReady
                    }
                }
                if (!playWhenReady && (voice === active || voice === fading) &&
                    (reason == Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_FOCUS_LOSS ||
                        reason == Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_BECOMING_NOISY)) {
                    interruptTransport()
                }
                if (manualPreparing != null) scheduleManualStart()
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (isCasting) return
                when {
                    voice === active -> when (playbackState) {
                        Player.STATE_ENDED -> if (voice.player.playbackState == Player.STATE_ENDED) onActiveEnded()
                        Player.STATE_READY -> if (manualPreparing != null) scheduleManualStart() else scheduleTrigger()
                    }
                    voice === fading -> if (playbackState == Player.STATE_ENDED) {
                        // An estimated duration was too long: the outgoing track is done early.
                        interrupt(CrossfadeInterruption.OutgoingEnded)
                    }
                    // The prepared next track became ready.
                    playbackState == Player.STATE_READY -> scheduleTrigger()
                }
            }

            override fun onPlaybackSuppressionReasonChanged(playbackSuppressionReason: Int) {
                if (isCasting) return
                if ((voice === active || voice === fading) &&
                    playbackSuppressionReason != Player.PLAYBACK_SUPPRESSION_REASON_NONE) interruptTransport()
                // Transient focus loss can keep playWhenReady=true while suppressing the decoder.
                // The incoming voice does not own focus during an overlap, so it must be paused
                // too. A retired voice or an obsolete callback cannot cancel a newer transition.
                if (fading != null && (voice === active || voice === fading) &&
                    playbackSuppressionReason != Player.PLAYBACK_SUPPRESSION_REASON_NONE &&
                    voice.player.playbackSuppressionReason != Player.PLAYBACK_SUPPRESSION_REASON_NONE) {
                    cancelTransitionInPause()
                }
            }

            override fun onPositionDiscontinuity(oldPosition: Player.PositionInfo, newPosition: Player.PositionInfo, reason: Int) {
                if (isCasting) return
                // A seek that did not come through seekTo (media session controllers).
                if (voice === active && reason == Player.DISCONTINUITY_REASON_SEEK) interrupt(CrossfadeInterruption.Seek)
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isCasting) return
                if (voice === active) updatePositionPolling()
                scheduleTrigger()
            }

            override fun onPlayerError(error: PlaybackException) {
                if (isCasting) return
                if (voice === active) {
                    focusPolicy.cancelResume()
                    nativeFocus.abandon()
                    cancelTransport()
                }
                // The active player's error reaches the app through the state; a fading player is
                // dropped by the fade itself. Only a prepared next track needs handling here.
                if (voice === active && fading != null) {
                    finishFade(if (manualPreparing != null) CrossfadeSkipReason.PrepareFailed else CrossfadeSkipReason.Interrupted)
                    publishState()
                    return
                }
                if (voice === active || voice === fading || nextPlacement != NextPlacement.Standby) return
                noOverlapFor = voice.track?.id
                noOverlapReason = CrossfadeSkipReason.PrepareFailed
                fallbacks++
                lastFallback = "standby-failed"
                interrupt(CrossfadeInterruption.StandbyFailed)
                reconcileNext()
            }
        })
    }

    override fun loadAt(track: Track, playWhenReady: Boolean, startPositionMs: Long) {
        initialPositionMs = startPositionMs.coerceAtLeast(0)
        try { load(track, playWhenReady) } finally { initialPositionMs = 0L }
    }

    override fun transitionToAt(track: Track, playWhenReady: Boolean, startPositionMs: Long) {
        initialPositionMs = startPositionMs.coerceAtLeast(0)
        try { transitionTo(track, playWhenReady) } finally { initialPositionMs = 0L }
    }

    override fun load(track: Track, playWhenReady: Boolean) {
        remote?.let { it.loadAt(track, playWhenReady, initialPositionMs); return }
        focusPolicy.cancelResume()
        val acceptedPlay = playWhenReady && acquireFocusForPlay()
        cancelTransport()
        localEventGeneration++
        localLatestAdvance = null
        interrupt(CrossfadeInterruption.Load)
        returnToPrimaryIfDisabled()
        val voice = active
        voice.track = track
        if (track.uri == editingUri) {
            resumeAfterEdit = acceptedPlay
            if (acceptedPlay) { localLatestDisconnect = null; reportedDisconnect = false }
            positionAfterEdit = initialPositionMs
            voice.player.stop()
            voice.player.clearMediaItems()
            nextPlacement = NextPlacement.None
            publishState()
            return
        }
        voice.replayGain = null
        updateBaseVolume(voice)
        _state.value = _state.value.copy(audioFormat = null, replayGain = null)
        voice.player.setMediaItem(track.toMediaItem(), initialPositionMs)
        // setMediaItem dropped whatever followed the old track.
        nextPlacement = NextPlacement.None
        reconcileNext()
        voice.player.prepare()
        voice.player.playWhenReady = acceptedPlay
        publishState()
    }

    override fun transitionTo(track: Track, playWhenReady: Boolean) {
        remote?.let { it.transitionToAt(track, playWhenReady, initialPositionMs); return }
        focusPolicy.cancelResume()
        if (playWhenReady && !acquireFocusForPlay()) { load(track, false); return }
        // A newly selected track replaces any pending pause/stop/seek before it can fire.
        cancelTransport()
        val outgoing = active
        val decision = Crossfade.decide(
            CrossfadeKind.Manual, manualCrossfadeMs, durationOf(outgoing), track.durationMs,
            outgoing.player.currentPosition, sameTrack = outgoing.track?.isSameFileAs(track) == true,
            supported = supportsCrossfade,
            playing = playWhenReady && outgoing.player.isPlaying,
            incomingPositionMs = initialPositionMs,
            playbackSpeed = audioEffects.speed,
        )
        // Repeated commands take control immediately; never create a third voice or let a stale
        // pending request replace the newly selected track. A file write must also remain exclusive.
        val reason = when {
            fading != null || editingUri != null -> CrossfadeSkipReason.Interrupted
            else -> decision.skipReason
        }
        if (reason != null) {
            load(track, playWhenReady)
            lastCrossfadeStatus = CrossfadeStatus(CrossfadeKind.Manual, manualCrossfadeMs, skipReason = reason)
            publishState()
            return
        }
        val incoming = spareVoice(create = true)
        if (incoming == null) {
            load(track, playWhenReady)
            lastCrossfadeStatus = CrossfadeStatus(CrossfadeKind.Manual, manualCrossfadeMs, skipReason = CrossfadeSkipReason.Unsupported)
            publishState()
            return
        }
        localEventGeneration++
        localLatestAdvance = null
        handler.removeCallbacks(trigger)
        handler.removeCallbacks(tick)
        removeNextFromActive()
        val reusable = incoming.track?.isSameFileAs(track) == true &&
            incoming.player.mediaItemCount > 0 && incoming.player.playerError == null
        if (!reusable) incoming.reset()
        incoming.track = track
        if (!reusable) incoming.replayGain = null
        incoming.envelope = 0f
        updateBaseVolume(incoming)
        // A reused standby's seek delivers POSITION_DISCONTINUITY(SEEK) synchronously. Keep
        // it spare and paused until its requested start position is set, otherwise the ordinary
        // user-seek handler would cancel the manual overlap we are about to prepare.
        incoming.player.playWhenReady = false
        if (!reusable) incoming.player.setMediaItem(track.toMediaItem(), initialPositionMs)
        else if (incoming.player.currentPosition != initialPositionMs) incoming.player.seekTo(initialPositionMs)
        // The requested track becomes visible immediately in buffering state. Its predecessor is
        // only an audible tail, never the source of position, tags or future queue-advance events.
        active = incoming
        fading = outgoing
        manualPreparing = manualCrossfadeMs
        fadePlan = null
        nextPlacement = NextPlacement.None
        nextSkipReason = null
        // Decode while paused: the target's intro must not advance silently while READY waits
        // for the application looper. The pending intent is exposed by publishState instead.
        incoming.player.playWhenReady = false
        if (!reusable) incoming.player.prepare()
        _activePlayer.value = incoming.player
        updatePositionPolling()
        publishState()
        handler.removeCallbacks(manualTimeout)
        handler.postDelayed(manualTimeout, MANUAL_PREPARE_TIMEOUT_MS)
        scheduleManualStart()
    }

    override fun setNext(track: Track?) = setNext(track, null)

    override fun setNext(track: Track?, entryId: Long?) {
        nextTrack = track
        nextEntryId = entryId
        remote?.let { it.setNext(track, entryId); return }
        if (track?.id != noOverlapFor) {
            noOverlapFor = null
            noOverlapReason = null
        }
        interrupt(CrossfadeInterruption.NextChanged)
        reconcileNext(force = true)
    }

    override fun updateMetadata(track: Track) {
        remote?.let { it.updateMetadata(track); return }
        val voice = active
        if (voice.track?.isSameFileAs(track) != true) return
        voice.track = track
        if (track.uri == editingUri) return
        val player = voice.player
        if (player.currentMediaItem != null) player.replaceMediaItem(player.currentMediaItemIndex, track.toMediaItem())
    }

    /**
     * Close readers before rewriting a file whose audio offsets may move with its tags. With an
     * overlap running or the next track prepared, every decoder that holds the file is released.
     */
    suspend fun withFileWriteUri(uri: String, write: suspend () -> Unit) = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
        check(editingUri == null) { "A file write is already active" }
        val affected = loadedTrack?.uri == uri
        if (affected) interruptTransport()
        resumeAfterEdit = affected && (active.player.playWhenReady ||
            (manualPreparing != null && fading?.player?.playWhenReady == true && !isManualPreparationSuppressed()))
        positionAfterEdit = if (affected) active.player.currentPosition.coerceAtLeast(0) else 0
        var verified = false
        editingUri = uri
        try {
            // The application reconciles the controller's retained native advance immediately before
            // this guard. Only then may replacing the active decoder invalidate buffered end events.
            if (affected) { localEventGeneration++; localLatestAdvance = null }
            // An overlap holds two files open: end it if either one is the edited file.
            if (fading != null && (affected || fading?.track?.uri == uri)) {
                finishFade(CrossfadeSkipReason.Interrupted, continuePrepared = !affected)
            }
            if (affected) {
                active.player.pause()
                active.player.stop()
                active.player.clearMediaItems()
            }
            if (affected || nextTrack?.uri == uri) {
                // Both the second item of the active player and the prepared standby may hold the file.
                clearSpare()
                removeNextFromActive()
                nextPlacement = NextPlacement.None
                handler.removeCallbacks(trigger)
            }
            publishState()
            write()
            verified = true
        }
        finally {
            editingUri = null
            if (verified) {
                val latest = loadedTrack
                if (latest?.uri == uri) {
                    loadAt(latest, resumeAfterEdit, positionAfterEdit)
                } else if (nextTrack?.uri == uri) reconcileNext(force = true)
            } else {
                // The URI may now name a replacement, or a recovery may still be incomplete.
                // Do not reopen it under the old track's identity, even if rollback was attempted.
                if (nextTrack?.uri == uri) {
                    nextTrack = null
                    nextEntryId = null
                    clearSpare()
                    removeNextFromActive()
                    nextPlacement = NextPlacement.None
                    handler.removeCallbacks(trigger)
                }
                if (loadedTrack?.uri == uri) stop() else publishState()
            }
        }
    }

    override fun setVolume(volume: Float) {
        outputVolume = volume.coerceIn(0f, 1f)
        remote?.setVolume(outputVolume)
        updateBaseVolume(primary)
        secondary?.let(::updateBaseVolume)
    }

    override fun setReplayGainMode(mode: ReplayGainMode) {
        replayGainMode = mode
        updateBaseVolume(primary)
        secondary?.let(::updateBaseVolume)
        publishState()
    }

    override fun setAudioEffects(settings: AudioEffectsSettings) {
        val tempoChanged = audioEffects.tempoPercent != settings.tempoPercent
        audioEffects = settings
        applyAudioEffects(primary)
        secondary?.let(::applyAudioEffects)
        if (tempoChanged) reconcileNext()
        publishState()
    }

    private fun applyAudioEffects(voice: PlayerVoice) {
        voice.equalizer?.setAudioEffects(if (directOutput) AudioEffectsSettings() else audioEffects)
        val desired = if (directOutput) PlaybackParameters.DEFAULT else PlaybackParameters(audioEffects.speed, 1f)
        if (voice.player.playbackParameters != desired) voice.player.playbackParameters = desired
    }

    override fun setReplayGainSettings(settings: ReplayGainSettings) {
        replayGainSettings = settings
        updateBaseVolume(primary)
        secondary?.let(::updateBaseVolume)
        publishState()
    }

    override fun setOutputRoute(route: AudioOutputRoute) {
        if (outputRoute == route) return
        outputRoute = route
        publishState()
    }

    private fun updateBaseVolume(voice: PlayerVoice) {
        val pcm = !directOutput && replayGainSettings.enabled && voice.equalizer != null &&
            voice.equalizer.processingInfo.value?.equalizer != EqualizerProcessing.Unsupported
        voice.equalizer?.setReplayGain(if (pcm) ReplayGainPlan.from(voice.replayGain, replayGainMode, replayGainSettings)
            else ReplayGainPlan(ReplayGainMode.Off, 1.0))
        voice.baseVolume = when {
            strictUsb -> 1f
            directOutput || pcm -> outputVolume
            else -> outputVolume * ReplayGain.volumeFor(voice.replayGain, replayGainMode)
        }
        voice.applyVolume()
    }

    override fun setOutputMode(mode: AudioOutputMode) {
        val controller = outputController ?: return
        if (controller.mode == mode || isCasting || editingUri != null) return
        focusPolicy.cancelResume()
        pauseImmediately()
        cancelTransport()
        reconcileBeforeHandoff()
        val track = loadedTrack
        val position = active.player.currentPosition.coerceAtLeast(0)
        stopImmediately()
        localEventGeneration++
        localLatestAdvance = null
        setVisualizationEnabled(false)
        controller.setMode(mode)
        // Stored preferences remain intact; direct output has a separate effective configuration.
        crossfadeMs = if (directOutput) 0 else configuredCrossfade
        manualCrossfadeMs = if (directOutput) 0 else configuredManualCrossfade
        transportSettings = if (directOutput) TransportFadeSettings() else configuredTransport
        lastCrossfadeStatus = null
        primary.envelope = 1f
        primary.transportGain = 1f
        primary.equalizer?.setChain(if (directOutput) EqChain.Flat else chain)
        secondary?.let {
            it.envelope = 1f
            it.transportGain = 1f
            it.equalizer?.setChain(if (directOutput) EqChain.Flat else chain)
        }
        setAudioFocusSettings(configuredFocus)
        applyAudioEffects(primary)
        secondary?.let(::applyAudioEffects)
        updateBaseVolume(primary)
        secondary?.let(::updateBaseVolume)
        returnToPrimaryIfDisabled()
        if (track != null) loadAt(track, false, position) else publishState()
    }

    /** Called after the controller reconciles any native queue advance on the main thread. */
    fun attachCast(player: CastAudioPlayer): Boolean {
        if (editingUri != null || remote != null) return false
        val playing = state.value.playWhenReady
        pauseImmediately()
        cancelTransport()
        reconcileBeforeHandoff()
        val track = loadedTrack
        val position = active.player.currentPosition.coerceAtLeast(0)
        stopImmediately()
        localLatestAdvance = null
        localLatestDisconnect = null
        setVisualizationEnabled(false)
        player.onSessionAvailable(localEventGeneration + 1, advanceSerial)
        remote = player
        _sessionPlayer.value = player.nativePlayer
        remoteStateJob = scope.launch { player.state.collect { if (remote === player) _state.value = it } }
        remoteEventJob = scope.launch { player.events.collect { if (remote === player) _events.emit(it) } }
        player.setNext(nextTrack, nextEntryId)
        if (track != null) player.loadAt(track, playing, position)
        publishState()
        return true
    }

    /** A disconnected receiver never starts the phone's speaker automatically. */
    fun detachCast(player: CastAudioPlayer, restoreTrack: Boolean = true) {
        if (remote !== player) return
        val track = player.currentTrack.takeIf { restoreTrack }
        val position = player.handoffPositionMs
        localEventGeneration = maxOf(localEventGeneration, player.eventGeneration) + 1
        advanceSerial = maxOf(advanceSerial, player.advanceSerialWatermark)
        remoteStateJob?.cancel()
        remoteEventJob?.cancel()
        remote = null
        localLatestAdvance = null
        _sessionPlayer.value = active.player
        if (track != null) loadAt(track, false, position) else publishState()
    }

    override fun setEqualizer(chain: EqChain) {
        this.chain = chain
        val effective = if (directOutput) EqChain.Flat else chain
        primary.equalizer?.setChain(effective)
        secondary?.equalizer?.setChain(effective)
    }

    private var handleAudioFocus = true
    private var pauseOnDisconnect = true

    override fun setInterruptionPolicy(handleAudioFocus: Boolean, pauseOnDisconnect: Boolean) {
        val focusHandlingChanged = this.handleAudioFocus != handleAudioFocus
        this.handleAudioFocus = handleAudioFocus
        this.pauseOnDisconnect = pauseOnDisconnect
        primary.applyInterruptionPolicy(pauseOnDisconnect)
        secondary?.applyInterruptionPolicy(pauseOnDisconnect)
        if (!focusHandlingChanged || isCasting) return
        focusPolicy.cancelResume()
        if (!handleAudioFocus) {
            nativeFocus.abandon()
            focusPolicy.callChanged(false, playing = false)
            applyFocusDecision(focusPolicy.changed(FocusChange.Gain, playing = false))
        } else if (playbackIntent && !acquireFocusForPlay()) {
            applyFocusDecision(focusPolicy.changed(FocusChange.PermanentLoss, playing = true))
        }
    }

    override fun setAudioFocusSettings(settings: AudioFocusSettings) {
        configuredFocus = settings
        val effective = if (strictUsb) settings.copy(ducking = FocusDucking.Pause) else settings
        applyFocusDecision(focusPolicy.configure(effective, playbackIntent, fading == null && !hasPendingTransportIntent && editingUri == null))
    }

    override fun setTransportFades(settings: TransportFadeSettings) {
        // A running envelope keeps its captured duration. New settings affect the next command.
        configuredTransport = settings
        transportSettings = if (directOutput) TransportFadeSettings() else settings
    }

    override fun setCrossfade(durationMs: Long) {
        configuredCrossfade = Crossfade.normalize(durationMs).takeIf { it >= Crossfade.MIN_EFFECTIVE_MS } ?: 0L
        val value = if (directOutput) 0L else configuredCrossfade
        if (value == crossfadeMs) return
        crossfadeMs = value
        // Moves the next track between the active player's playlist and the second player.
        reconcileNext()
    }

    override fun setManualCrossfade(durationMs: Long) {
        configuredManualCrossfade = Crossfade.normalize(durationMs).takeIf { it >= Crossfade.MIN_EFFECTIVE_MS } ?: 0L
        manualCrossfadeMs = if (directOutput) 0L else configuredManualCrossfade
        // No eager decoder allocation. An in-flight manual transition keeps its requested duration.
        if (manualCrossfadeMs == 0L && crossfadeMs == 0L && fading == null) clearSpare()
    }

    override fun play() {
        remote?.let { it.play(); return }
        if (!acquireFocusForPlay()) { publishState(); return }
        if (loadedTrack?.uri == editingUri && editingUri != null) {
            localLatestDisconnect = null
            reportedDisconnect = false
            resumeAfterEdit = true
            publishState()
            return
        }
        if (manualPreparing != null) {
            fading?.player?.play()
            scheduleManualStart()
            return
        }
        applyTransportStep(transport.resume(transportSettings.pauseMs, monotonicTimeMs, fromSilence = !active.player.isPlaying))
        active.player.play()
        fading?.player?.play()
        reconcileNext()
        publishState()
    }

    override fun pause() {
        remote?.let { it.pause(); return }
        focusPolicy.cancelResume()
        if (loadedTrack?.uri == editingUri && editingUri != null) { resumeAfterEdit = false; publishState(); return }
        beginTransport(TransportAction.Pause, transportSettings.pauseMs)
    }

    private fun pauseImmediately() {
        active.player.pause()
        fading?.player?.pause()
        if (manualPreparing != null) finishFade(CrossfadeSkipReason.Interrupted)
    }

    override fun seekTo(positionMs: Long) {
        remote?.let { it.seekTo(positionMs); return }
        if (loadedTrack == null) return
        localEventGeneration++
        localLatestAdvance = null
        if (loadedTrack?.uri == editingUri && editingUri != null) { positionAfterEdit = positionMs.coerceAtLeast(0); publishState(); return }
        // Seeking during an overlap means the user takes over the incoming track.
        interrupt(CrossfadeInterruption.Seek)
        beginTransport(TransportAction.Seek(positionMs.coerceAtLeast(0)), transportSettings.seekMs)
    }

    override fun stop() {
        remote?.let { it.stop(); return }
        focusPolicy.cancelResume()
        localEventGeneration++
        localLatestAdvance = null
        beginTransport(TransportAction.Stop, transportSettings.stopMs)
    }

    private fun stopImmediately() {
        focusPolicy.cancelResume()
        nativeFocus.abandon()
        interrupt(CrossfadeInterruption.Stop)
        active.track = null
        active.player.pause()
        active.player.stop()
        active.player.clearMediaItems()
        nextPlacement = NextPlacement.None
        clearSpare()
        returnToPrimaryIfDisabled()
        publishState()
    }

    private fun beginTransport(action: TransportAction, durationMs: Long) {
        val step = transport.begin(action, durationMs,
            active.player.isPlaying && manualPreparing == null, monotonicTimeMs)
        // Do not run an automatic join while a user transport command is waiting to execute.
        if (transport.blocksAdvance) {
            handler.removeCallbacks(trigger)
            removeNextFromActive()
        }
        applyTransportStep(step)
        publishState()
    }

    private val transportTick = object : Runnable {
        override fun run() {
            val step = if (transport.awaitingSeek && active.player.isPlaying)
                transport.seekReady(monotonicTimeMs) else transport.tick(monotonicTimeMs)
            applyTransportStep(step)
        }
    }

    private fun applyTransportGain() {
        primary.transportGain = transport.gain
        primary.applyVolume()
        secondary?.let { it.transportGain = transport.gain; it.applyVolume() }
    }

    private fun applyTransportStep(step: TransportFadeStep) {
        handler.removeCallbacks(transportTick)
        val revision = transport.revision
        applyTransportGain()
        if (revision != transport.revision) return
        when (val action = step.action) {
            TransportAction.Pause -> pauseImmediately()
            TransportAction.Stop -> stopImmediately()
            is TransportAction.Seek -> active.player.seekTo(action.positionMs)
            null -> Unit
        }
        // Native calls can synchronously deliver focus/error callbacks or newer commands.
        if (revision != transport.revision) return
        if (transport.isRunning) handler.postDelayed(transportTick, Crossfade.TICK_MS)
        if (step.action != null || !transport.blocksAdvance) {
            reconcileNext()
            publishState()
        }
    }

    private fun cancelTransport() {
        handler.removeCallbacks(transportTick)
        transport.cancel()
        applyTransportGain()
    }

    private fun interruptTransport() {
        val pending = transport.pendingAction
        // Stop must still unload after losing focus; no fade is allowed to resume after a call.
        cancelTransport()
        if (pending == TransportAction.Stop) stopImmediately()
        else if (pending == TransportAction.Pause) pauseImmediately()
        reconcileNext()
        publishState()
    }

    /** Only on an explicit replacement/stop: never interrupt an active stream to free a player. */
    private fun returnToPrimaryIfDisabled() {
        val second = secondary ?: return
        if (crossfadeMs != 0L || manualCrossfadeMs != 0L || fading != null || active !== second) return
        second.reset()
        active = primary
        primary.setFocusOwner(true)
        second.setFocusOwner(false)
        _activePlayer.value = primary.player
        second.player.release()
        secondary = null
        nextPlacement = NextPlacement.None
    }

    override fun release() {
        onRelease?.also { onRelease = null }?.let { runCatching(it) }
        visualizationJob?.cancel()
        outputStatusJob?.cancel()
        sessionPlayerJob?.cancel()
        remoteStateJob?.cancel()
        remoteEventJob?.cancel()
        remote = null
        focusPolicy.cancelResume()
        nativeFocus.release()
        cancelTransport()
        localEventGeneration++
        localLatestAdvance = null
        handler.removeCallbacksAndMessages(null)
        positionJob?.cancel()
        processingJob?.cancel()
        fading = null
        fadePlan = null
        manualPreparing = null
        nextPlacement = NextPlacement.None
        active.track = null
        primary.player.release()
        secondary?.player?.release()
        secondary = null
        outputController?.close()
        _state.value = PlayerState(outputRoute = outputRoute)
    }

    /** What the crossfade is doing, for runtime checks. Contains no user data. */
    fun diagnostics(): CrossfadeDiagnostics {
        val outgoing = fading
        val incoming = spareVoice(create = false)
        return CrossfadeDiagnostics(
            configuredMs = crossfadeMs,
            stage = when {
                manualPreparing != null -> CrossfadeStage.PreparingManual
                outgoing != null -> CrossfadeStage.Fading
                nextPlacement == NextPlacement.Standby -> CrossfadeStage.Armed
                crossfadeMs == 0L && manualCrossfadeMs == 0L -> CrossfadeStage.Off
                else -> CrossfadeStage.Idle
            },
            secondPlayerCreated = secondary != null,
            standbyReady = nextPlacement == NextPlacement.Standby && incoming?.player?.playbackState == Player.STATE_READY,
            overlapsStarted = overlapsStarted,
            overlapsCompleted = overlapsCompleted,
            handOversWithoutOverlap = handOvers,
            gaplessFallbacks = fallbacks,
            lastFallback = lastFallback,
            progress = outgoing?.let { fadePlan?.progressAt(it.player.currentPosition) } ?: 0f,
            outgoingVolume = outgoing?.player?.volume ?: 0f,
            incomingVolume = if (outgoing != null) active.player.volume else 0f,
            manualConfiguredMs = manualCrossfadeMs,
        )
    }

    // ---- Crossfade -------------------------------------------------------------------------

    private val trigger = Runnable { onTrigger() }

    private val manualStart = Runnable { startManualFadeWhenReady() }
    private val manualTimeout = Runnable {
        if (manualPreparing != null) {
            finishFade(if (active.player.playerError != null) CrossfadeSkipReason.PrepareFailed else CrossfadeSkipReason.NotReady)
            publishState()
        }
    }

    private fun scheduleManualStart() {
        handler.removeCallbacks(manualStart)
        if (manualPreparing != null) handler.post(manualStart)
    }

    private fun isManualPreparationSuppressed(): Boolean = manualPreparing != null &&
        (active.player.playbackSuppressionReason != Player.PLAYBACK_SUPPRESSION_REASON_NONE ||
            fading?.player?.playbackSuppressionReason?.let { it != Player.PLAYBACK_SUPPRESSION_REASON_NONE } == true)

    private fun cancelTransitionInPause() {
        val outgoing = fading ?: return
        if (cancellingSuppressedTransition) return
        val incoming = active
        val generation = eventGeneration
        cancellingSuppressedTransition = true
        try {
            // Pause before transferring focus. Moving focus to an incoming voice whose intent
            // is still true would request it back from the transient owner. These native calls
            // may themselves deliver suppression callbacks; cancel this transition only once.
            incoming.player.pause()
            if (active !== incoming || fading !== outgoing || eventGeneration != generation) return
            outgoing.player.pause()
            if (active !== incoming || fading !== outgoing || eventGeneration != generation) return
            finishFade(CrossfadeSkipReason.Interrupted, continuePrepared = false)
        } finally {
            cancellingSuppressedTransition = false
            publishState()
        }
    }

    private fun startManualFadeWhenReady() {
        val requested = manualPreparing ?: return
        val outgoing = fading ?: return
        val incoming = active
        if (isManualPreparationSuppressed()) {
            cancelTransitionInPause()
            return
        }
        if (incoming.player.playerError != null) {
            finishFade(CrossfadeSkipReason.PrepareFailed)
            publishState()
            return
        }
        if (!outgoing.player.playWhenReady) {
            // A system focus/noisy-output pause during preparation must never resume the new item.
            cancelTransitionInPause()
            return
        }
        if (incoming.player.playbackState != Player.STATE_READY) return
        val decision = Crossfade.decide(
            CrossfadeKind.Manual, requested, durationOf(outgoing), durationOf(incoming),
            outgoing.player.currentPosition, sameTrack = incoming.track?.let { outgoing.track?.isSameFileAs(it) } == true,
            playing = outgoing.player.isPlaying,
            incomingPositionMs = incoming.player.currentPosition, playbackSpeed = audioEffects.speed,
        )
        val plan = decision.plan
        if (plan == null) {
            finishFade(decision.skipReason ?: CrossfadeSkipReason.NotReady)
            publishState()
            return
        }
        manualPreparing = null
        handler.removeCallbacks(manualTimeout)
        fadePlan = plan
        overlapsStarted++
        lastCrossfadeStatus = CrossfadeStatus(CrossfadeKind.Manual, requested, plan.wallTimeMs(plan.durationMs, audioEffects.speed))
        incoming.player.playWhenReady = true
        // No AdvancedToNext: the controller selected this queue entry before transitionTo.
        publishState()
        tick.run()
    }

    private val tick = object : Runnable {
        override fun run() {
            if (!applyFade()) return
            handler.postDelayed(this, if (fading?.player?.isPlaying == true) Crossfade.TICK_MS else IDLE_TICK_MS)
        }
    }

    private fun phase(): CrossfadePhase? = when {
        fading != null -> CrossfadePhase.Fading
        nextPlacement == NextPlacement.Standby -> CrossfadePhase.Armed
        else -> null
    }

    /** Applies the core policy to something that happened while an overlap was armed or running. */
    private fun interrupt(interruption: CrossfadeInterruption) {
        val phase = phase() ?: return
        when (Crossfade.resolve(phase, interruption)) {
            CrossfadeResolution.Keep -> Unit
            CrossfadeResolution.Replan -> scheduleTrigger()
            CrossfadeResolution.Disarm -> {
                nextPlacement = NextPlacement.None
                handler.removeCallbacks(trigger)
                clearSpare()
            }
            CrossfadeResolution.Finish -> if (fading != null) {
                val reason = when (interruption) {
                    CrossfadeInterruption.Load, CrossfadeInterruption.Seek, CrossfadeInterruption.Stop -> CrossfadeSkipReason.Interrupted
                    CrossfadeInterruption.OutgoingEnded -> if (manualPreparing != null) CrossfadeSkipReason.NotReady else null
                    else -> null
                }
                finishFade(reason, continuePrepared = interruption != CrossfadeInterruption.Load && interruption != CrossfadeInterruption.Stop)
            } else startTransition(null)
        }
    }

    /** Decides where the next track waits: nowhere, in the active player, or prepared on the other one. */
    private fun reconcileNext(force: Boolean = false) {
        if (isCasting) return
        if (transport.blocksAdvance) {
            removeNextFromActive()
            return
        }
        if (fading != null) {
            // The other player is still busy fading out; this runs again when the overlap ends.
            nextPlacement = NextPlacement.None
            return
        }
        val current = active.track
        val next = nextTrack
        val desired = when {
            current == null || next == null || current.uri == editingUri || next.uri == editingUri -> NextPlacement.None
            wantsOverlap(current, next) -> NextPlacement.Standby
            else -> NextPlacement.Active
        }
        nextSkipReason = if (desired == NextPlacement.Active && current != null && next != null) {
            if (noOverlapFor == next.id) noOverlapReason ?: CrossfadeSkipReason.NotReady
            else Crossfade.decide(CrossfadeKind.Automatic, crossfadeMs, durationOf(active), next.durationMs,
                sameTrack = current.isSameFileAs(next), supported = supportsCrossfade, playbackSpeed = audioEffects.speed).skipReason
        } else null
        when (desired) {
            NextPlacement.Standby -> {
                removeNextFromActive()
                prepareStandby(next!!, force)
            }
            NextPlacement.Active -> {
                clearSpare()
                ensureNextInActive(next!!, force)
            }
            NextPlacement.None -> {
                clearSpare()
                removeNextFromActive()
            }
        }
        nextPlacement = desired
        scheduleTrigger()
    }

    private fun wantsOverlap(current: Track, next: Track): Boolean =
        crossfadeMs >= Crossfade.MIN_EFFECTIVE_MS && standbyFactory != null && noOverlapFor != next.id &&
            Crossfade.plan(crossfadeMs, durationOf(active), next.durationMs, 0, sameTrack = current.isSameFileAs(next), playbackSpeed = audioEffects.speed) != null

    private fun durationOf(voice: PlayerVoice): Long =
        voice.player.duration.takeIf { it > 0 } ?: voice.track?.durationMs ?: 0L

    /** The voice that is not playing the current track; null before the second player exists. */
    private fun spareVoice(create: Boolean): PlayerVoice? =
        if (active === primary) {
            secondary ?: if (create) createSecondary() else null
        } else {
            primary
        }

    private fun createSecondary(): PlayerVoice? {
        val voice = standbyFactory?.invoke() ?: return null
        voice.equalizer?.visualization?.enabled = visualizationEnabled
        voice.applyInterruptionPolicy(pauseOnDisconnect)
        voice.focusGain = focusPolicy.gain
        applyAudioEffects(voice)
        // The equalizer must be right before the first buffer, not after a moment of flat sound.
        voice.equalizer?.setChain(chain)
        voice.envelope = 0f
        voice.transportGain = transport.gain
        voice.applyVolume()
        attach(voice)
        secondary = voice
        return voice
    }

    private fun prepareStandby(next: Track, force: Boolean) {
        val voice = spareVoice(create = true) ?: return
        val player = voice.player
        if (!force && voice.track?.isSameFileAs(next) == true && player.mediaItemCount > 0 && player.playerError == null) return
        voice.track = next
        voice.replayGain = null
        updateBaseVolume(voice)
        // Silent before anything is decoded, so the first buffers never play at full volume.
        voice.envelope = 0f
        voice.applyVolume()
        player.playWhenReady = false
        player.setMediaItem(next.toMediaItem())
        player.prepare()
    }

    /** Frees the other player. Never touches one that is still fading out. */
    private fun clearSpare() {
        if (fading != null) return
        val voice = spareVoice(create = false) ?: return
        if (voice.track != null || voice.player.mediaItemCount > 0) voice.reset()
        if (crossfadeMs == 0L && manualCrossfadeMs == 0L && voice === secondary) {
            voice.player.release()
            secondary = null
        }
    }

    private fun removeNextFromActive() {
        if (loadedTrack == null) return
        val player = active.player
        val keep = player.currentMediaItemIndex + 1
        if (player.mediaItemCount > keep) player.removeMediaItems(keep, player.mediaItemCount)
    }

    private fun ensureNextInActive(next: Track, force: Boolean) {
        if (loadedTrack == null) return
        val player = active.player
        if (player.mediaItemCount == 0) return
        val index = player.currentMediaItemIndex + 1
        if (!force && player.mediaItemCount == index + 1 && player.getMediaItemAt(index).matchesTrack(next)) return
        if (player.mediaItemCount > index) player.removeMediaItems(index, player.mediaItemCount)
        player.addMediaItem(next.toMediaItem())
    }

    private fun overlapFor(outgoing: PlayerVoice, next: Track, positionMs: Long): CrossfadePlan? {
        val standby = spareVoice(create = false)
        val incomingDuration = standby?.takeIf { it.track?.isSameFileAs(next) == true }?.let(::durationOf) ?: next.durationMs
        return Crossfade.plan(
            crossfadeMs, durationOf(outgoing), incomingDuration, positionMs,
            sameTrack = outgoing.track?.isSameFileAs(next) == true, playbackSpeed = audioEffects.speed,
        )
    }

    private fun scheduleTrigger() {
        handler.removeCallbacks(trigger)
        if (transport.blocksAdvance) return
        if (manualPreparing != null) return scheduleManualStart()
        val next = nextTrack ?: return
        if (nextPlacement != NextPlacement.Standby || fading != null) return
        val outgoing = active
        if (!outgoing.player.isPlaying) return
        val overlap = overlapFor(outgoing, next, outgoing.player.currentPosition)
        val wait = overlap?.wallTimeMs(overlap.msUntilStart(outgoing.player.currentPosition), audioEffects.speed) ?: 0L
        handler.postDelayed(trigger, wait.coerceIn(0L, MAX_WAIT_MS))
    }

    private fun onTrigger() {
        if (transport.blocksAdvance) return
        val next = nextTrack ?: return
        if (nextPlacement != NextPlacement.Standby || fading != null) return
        val outgoing = active
        if (!outgoing.player.isPlaying) return
        val position = outgoing.player.currentPosition
        val overlap = overlapFor(outgoing, next, position)
        if (overlap == null) return declineOverlap(next, "plan")
        val wait = overlap.wallTimeMs(overlap.msUntilStart(position), audioEffects.speed)
        if (wait > TRIGGER_SLACK_MS) {
            // Look again later: the playhead may be moved by a seek in the meantime.
            handler.postDelayed(trigger, minOf(wait, MAX_WAIT_MS))
            return
        }
        val standby = spareVoice(create = false)
        if (standby == null || standby.track?.isSameFileAs(next) != true || standby.player.playbackState != Player.STATE_READY) {
            // Still opening the file. The overlap shrinks as time passes and gives way to the
            // gapless join once there is too little left.
            handler.postDelayed(trigger, STANDBY_POLL_MS)
            return
        }
        if (!startTransition(overlap)) declineOverlap(next, "standby-late")
    }

    /** Joins [next] gaplessly in the active player instead of overlapping it. */
    private fun declineOverlap(next: Track, reason: String) {
        noOverlapFor = next.id
        noOverlapReason = if (reason == "plan") CrossfadeSkipReason.TooShort else CrossfadeSkipReason.NotReady
        fallbacks++
        lastFallback = reason
        nextPlacement = NextPlacement.None
        handler.removeCallbacks(trigger)
        clearSpare()
        reconcileNext()
    }

    /**
     * The prepared next track takes over as the current one. With an [overlap] both play and fade;
     * without one (the outgoing track already ended) the next one simply starts. False when the
     * prepared track is not ready, nothing has changed then.
     */
    private fun startTransition(overlap: CrossfadePlan?): Boolean {
        val incoming = spareVoice(create = false) ?: return false
        val next = nextTrack ?: return false
        val consumedId = nextEntryId
        val consumedGeneration = eventGeneration
        if (nextPlacement != NextPlacement.Standby || incoming.track?.isSameFileAs(next) != true ||
            incoming.player.playbackState != Player.STATE_READY || incoming.player.playerError != null
        ) return false
        val outgoing = active
        handler.removeCallbacks(trigger)
        automaticHandoverInProgress = true
        val advance = try {
            // The standby decoder already knows this file's own loudness tags.
            incoming.transportGain = transport.gain
            updateBaseVolume(incoming)
            incoming.envelope = if (overlap != null) 0f else 1f
            incoming.applyVolume()
            active = incoming
            nextTrack = null
            nextEntryId = null
            nextPlacement = NextPlacement.None
            if (overlap != null) {
                fading = outgoing
                fadePlan = overlap
                overlapsStarted++
            } else {
                handOvers++
                incoming.setFocusOwner(true)
                outgoing.setFocusOwner(false)
                outgoing.reset()
            }
            lastCrossfadeStatus = CrossfadeStatus(CrossfadeKind.Automatic, crossfadeMs,
                effectiveDurationMs = overlap?.wallTimeMs(overlap.durationMs, audioEffects.speed) ?: 0L,
                skipReason = if (overlap == null) CrossfadeSkipReason.TooShort else null)
            incoming.player.playWhenReady = true
            updatePositionPolling()
            PlayerEvent.AdvancedToNext(consumedGeneration, consumedId, next, ++advanceSerial).also {
                localLatestAdvance = it
            }
        } finally {
            automaticHandoverInProgress = false
        }
        // The incoming state is now coherent. A synchronous observer may pause, seek or replace
        // it here; nothing below may restore its old intent or resurrect its interrupted fade.
        publishState()
        if (active === incoming) _activePlayer.value = incoming.player
        _events.tryEmit(advance)
        if (overlap != null && fading === outgoing && fadePlan === overlap) {
            handler.removeCallbacks(tick)
            handler.post(tick)
        } else if (overlap == null && active === incoming && eventGeneration == consumedGeneration) {
            reconcileNext()
        }
        return true
    }

    /** Sets both gains from the outgoing track's position. False when the overlap is over. */
    private fun applyFade(): Boolean {
        val outgoing = fading ?: return false
        val incoming = active
        val overlap = fadePlan
        val state = outgoing.player.playbackState
        if (overlap == null || state == Player.STATE_ENDED || state == Player.STATE_IDLE || outgoing.player.playerError != null) {
            finishFade()
            return false
        }
        val progress = overlap.progressAt(outgoing.player.currentPosition)
        if (progress >= 1f) {
            finishFade()
            return false
        }
        val gains = Crossfade.gains(progress)
        outgoing.envelope = gains.outgoing
        incoming.envelope = gains.incoming
        outgoing.applyVolume()
        incoming.applyVolume()
        return true
    }

    /** Drops the outgoing track, leaves the incoming one alone at its own volume and arms the next one. */
    private fun finishFade(reason: CrossfadeSkipReason? = null, continuePrepared: Boolean = true) {
        val outgoing = fading ?: return
        val wasStarted = fadePlan != null
        val preparingDuration = manualPreparing
        // This also guards timeout/error/seek paths if the suppression callback is still queued.
        val preparationSuppressed = isManualPreparationSuppressed()
        val resolvedReason = if (preparationSuppressed) CrossfadeSkipReason.Interrupted else reason
        val resumePrepared = preparingDuration != null && !preparationSuppressed && continuePrepared && outgoing.player.playWhenReady &&
            active.player.playerError == null
        if (resolvedReason != null) {
            lastCrossfadeStatus = if (preparingDuration != null) {
                CrossfadeStatus(CrossfadeKind.Manual, preparingDuration, skipReason = resolvedReason)
            } else lastCrossfadeStatus?.copy(skipReason = resolvedReason)
        }
        // First, so pauses caused by the focus hand-over below are not copied to the incoming track.
        fading = null
        fadePlan = null
        manualPreparing = null
        handler.removeCallbacks(tick)
        handler.removeCallbacks(manualStart)
        handler.removeCallbacks(manualTimeout)
        val incoming = active
        if (preparationSuppressed) {
            incoming.player.pause()
            outgoing.player.pause()
        }
        incoming.envelope = 1f
        incoming.applyVolume()
        if (resumePrepared) incoming.player.playWhenReady = true
        if (outgoing.ownsFocus) {
            incoming.setFocusOwner(true)
            outgoing.setFocusOwner(false)
        }
        outgoing.reset()
        if (wasStarted) overlapsCompleted++
        reconcileNext()
    }

    // ---- State -----------------------------------------------------------------------------

    private fun onGaplessTransition(mediaItem: MediaItem?, reason: Int) {
        val next = nextTrack ?: return
        val consumedId = nextEntryId
        val consumedGeneration = eventGeneration
        if (reason != Player.MEDIA_ITEM_TRANSITION_REASON_AUTO || mediaItem?.matchesTrack(next) != true) return
        lastCrossfadeStatus = CrossfadeStatus(CrossfadeKind.Automatic, crossfadeMs,
            skipReason = nextSkipReason ?: CrossfadeSkipReason.NotReady)
        // The prepared next track took over: it becomes the current one.
        val voice = active
        automaticHandoverInProgress = true
        val advance = try {
            voice.track = next
            nextTrack = null
            nextEntryId = null
            nextPlacement = NextPlacement.None
            voice.replayGain = null
            updateBaseVolume(voice)
            val index = voice.player.currentMediaItemIndex
            if (index > 0) voice.player.removeMediaItems(0, index)
            PlayerEvent.AdvancedToNext(consumedGeneration, consumedId, next, ++advanceSerial).also {
                localLatestAdvance = it
            }
        } finally {
            automaticHandoverInProgress = false
        }
        publishState()
        _events.tryEmit(advance)
    }

    private fun onActiveEnded() {
        if (strictUsb && outputStatus.value.issue != null) return
        if (transport.pendingAction != null) {
            applyTransportStep(transport.finishNow())
            return
        }
        val endedGeneration = eventGeneration
        // The track ran out before an overlap could start (a seek to the end, a duration that was
        // too long): hand over to the prepared track right away instead of loading it from scratch.
        if (nextPlacement == NextPlacement.Standby && startTransition(null)) return
        if (nextTrack != null) {
            lastCrossfadeStatus = CrossfadeStatus(CrossfadeKind.Automatic, crossfadeMs,
                skipReason = nextSkipReason ?: CrossfadeSkipReason.NotReady)
            publishState()
        }
        focusPolicy.cancelResume()
        nativeFocus.abandon()
        _events.tryEmit(PlayerEvent.TrackEnded(endedGeneration))
    }

    private fun updatePositionPolling() {
        // ExoPlayer has no position callback: poll while playing.
        positionJob?.cancel()
        positionJob = null
        if (!active.player.isPlaying) return
        positionJob = scope.launch {
            while (isActive) {
                publishState()
                delay(POSITION_INTERVAL_MS)
            }
        }
    }

    private fun publishState() {
        remote?.let { _state.value = it.state.value; return }
        if (automaticHandoverInProgress || cancellingSuppressedTransition) return
        val player = active.player
        val editing = editingUri != null && loadedTrack?.uri == editingUri
        val stopping = transport.pendingAction == TransportAction.Stop
        val pausing = transport.pendingAction == TransportAction.Pause
        val error: PlaybackException? = player.playerError
        val infoReady = currentTrackIsReady()
        val sampledPosition = if (editing) positionAfterEdit else
            (transport.pendingAction as? TransportAction.Seek)?.positionMs ?: player.currentPosition.coerceAtLeast(0)
        val sampledAt = monotonicTimeMs
        _state.value = PlayerState(
            status = when {
                stopping -> PlayerStatus.Idle
                editing -> PlayerStatus.Buffering
                error != null -> PlayerStatus.Error
                manualPreparing != null -> PlayerStatus.Buffering
                player.playbackState == Player.STATE_BUFFERING -> PlayerStatus.Buffering
                player.playbackState == Player.STATE_READY -> PlayerStatus.Ready
                player.playbackState == Player.STATE_ENDED -> PlayerStatus.Ended
                else -> PlayerStatus.Idle
            },
            playWhenReady = when {
                stopping || pausing -> false
                editing -> resumeAfterEdit
                else -> manualPreparing != null || player.playWhenReady
            },
            positionMs = sampledPosition,
            durationMs = if (editing) loadedTrack?.durationMs?.coerceAtLeast(0) ?: 0 else player.duration.takeIf { it > 0 } ?: 0,
            errorMessage = if (editing) null else error?.message,
            audioFormat = currentSourceFormat(),
            replayGain = active.replayGain,
            crossfadeStatus = lastCrossfadeStatus.takeUnless { directOutput },
            processing = active.equalizer?.processingInfo?.value.takeIf { infoReady && !directOutput },
            replayGainApplication = if (infoReady && !directOutput) currentReplayGainApplication() else null,
            outputRoute = outputRoute,
            playbackSpeed = player.playbackParameters.speed,
            positionSampledAtMs = sampledAt,
            positionAdvancing = player.isPlaying && !editing && !stopping && !pausing &&
                transport.pendingAction == null && !transport.awaitingSeek,
        )
    }

    private fun currentReplayGainApplication(): ReplayGainApplication? {
        active.equalizer?.takeIf { replayGainSettings.enabled && it.processingInfo.value?.equalizer != EqualizerProcessing.Unsupported }?.let {
            return it.observedReplayGain(ReplayGainPlan.from(active.replayGain, replayGainMode, replayGainSettings))
        }
        val tags = active.replayGain
        if (replayGainSnapshot.mode != replayGainMode || replayGainSnapshotTags != tags) {
            replayGainSnapshotTags = tags
            replayGainSnapshot = ReplayGainApplication.fromTags(tags, replayGainMode)
        }
        return replayGainSnapshot
    }

    private fun currentTrackIsReady(): Boolean {
        val track = loadedTrack ?: return false
        if (track.uri == editingUri) return false
        val player = active.player
        val item = player.currentMediaItem ?: return false
        if (!item.matchesTrack(track)) return false
        // A newly loaded item may briefly retain old track groups until preparation completes.
        return manualPreparing == null &&
            (player.playbackState == Player.STATE_READY || player.playbackState == Player.STATE_ENDED)
    }

    private fun currentSourceFormat(): AudioFormatInfo? {
        if (!currentTrackIsReady()) return null
        val player = active.player
        for (group in player.currentTracks.groups) {
            if (group.type != C.TRACK_TYPE_AUDIO) continue
            for (index in 0 until group.length) {
                if (group.isTrackSelected(index)) return group.getTrackFormat(index).sourceAudioFormat()
            }
        }
        return null
    }

    /** REPLAYGAIN_* tags of the current file: Vorbis comments, ID3 TXXX frames or MP4 freeform atoms. */
    private fun readReplayGain(tracks: Tracks): ReplayGainTags? {
        val entries = mutableMapOf<String, String>()
        for (group in tracks.groups) {
            if (group.type != C.TRACK_TYPE_AUDIO) continue
            for (index in 0 until group.length) {
                val metadata = group.getTrackFormat(index).metadata ?: continue
                for (entryIndex in 0 until metadata.length()) {
                    when (val entry = metadata[entryIndex]) {
                        is VorbisComment -> entries[entry.key] = entry.value
                        is TextInformationFrame -> if (entry.id == "TXXX" && entry.description != null) {
                            entry.values.firstOrNull()?.let { entries[entry.description!!] = it }
                        }
                        is InternalFrame -> entries[entry.description] = entry.text
                    }
                }
            }
        }
        return ReplayGainTags.parse(entries)
    }

    private companion object {
        const val POSITION_INTERVAL_MS = 250L

        /** Longest wait before the playhead is looked at again, so seeks and pauses are noticed. */
        const val MAX_WAIT_MS = 1_000L

        /** Close enough to the planned start to begin the overlap. */
        const val TRIGGER_SLACK_MS = 10L

        const val STANDBY_POLL_MS = 100L

        /** A local decoder that is still loading falls back to the selected track without a tail. */
        const val MANUAL_PREPARE_TIMEOUT_MS = 2_000L

        /** Gain updates while the overlap is paused or buffering need no 25 ms rhythm. */
        const val IDLE_TICK_MS = 100L
    }
}

internal fun Track.toMediaItem(): MediaItem = MediaItem.Builder()
    .setMediaId(id)
    .setUri(uri)
    .setClippingConfiguration(MediaItem.ClippingConfiguration.Builder()
        .setStartPositionMs(clipStartMs)
        .setEndPositionMs(clipEndMs ?: androidx.media3.common.C.TIME_END_OF_SOURCE)
        .build())
    // In-process source identity only; LocalConfiguration tags are not metadata or backup data.
    .setTag(this)
    .setMediaMetadata(
        MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
            .setAlbumArtist(albumArtist)
            .setTrackNumber(trackNumber)
            .setDiscNumber(discNumber)
            // The cover is embedded in the file itself; EmbeddedArtworkBitmapLoader reads it.
            .setArtworkUri(Uri.parse(artworkKey))
            .build(),
    )
    .build()

@androidx.annotation.OptIn(UnstableApi::class)
private fun MediaItem.matchesTrack(track: Track): Boolean =
    mediaId == track.id && localConfiguration?.uri?.toString() == track.uri &&
        (localConfiguration?.tag as? Track)?.isSameFileAs(track) == true
