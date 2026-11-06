package dev.cmdrchara.songlass.playback

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.SystemClock
import androidx.media3.common.AudioAttributes
import androidx.media3.common.AuxEffectInfo
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.util.Clock
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.analytics.PlayerId
import androidx.media3.exoplayer.audio.AudioOutput
import androidx.media3.exoplayer.audio.AudioOutputProvider
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.AudioTrackAudioOutput
import androidx.media3.exoplayer.audio.AudioTrackAudioOutputProvider
import dev.cmdrchara.songlass.core.player.AudioOutputIssue
import dev.cmdrchara.songlass.core.player.AudioOutputMode
import dev.cmdrchara.songlass.core.player.DirectPcmPosition
import dev.cmdrchara.songlass.core.player.OutputPcmFormat
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * A deliberately narrow PCM sink: mono/stereo, little-endian 16/24/32-bit integer or float,
 * no resampling, precision conversion, effects, channel mapping or encoder trimming. Media3's
 * AudioTrackAudioOutput owns native writes, drain timing and playback-head wrap handling.
 * Unsupported configurations fail before any bytes are submitted in strict USB mode.
 *
 * The strict path writes only after the requested USB route is observed. A lost device,
 * preference, route or unity-gain contract pauses and discards queued audio before reporting
 * failure. Route confirmation is software evidence; a device-specific DAC test is still needed.
 */
@androidx.annotation.OptIn(UnstableApi::class)
internal class DirectPcmAudioSink(
    context: Context,
    private val controller: UsbOutputController,
    private val outputMode: AudioOutputMode,
) : AudioSink {
    private val strict: Boolean get() = outputMode == AudioOutputMode.UsbBitPerfect
    private val provider = AudioTrackAudioOutputProvider.Builder(context).build()
    private val nativeLock = Any()
    private var listener: AudioSink.Listener? = null
    private var configuration: AudioSink.AudioSinkConfig? = null
    private var pendingConfiguration: AudioSink.AudioSinkConfig? = null
    private var pcm: OutputPcmFormat? = null
    private var position: DirectPcmPosition? = null
    private var output: AudioTrackAudioOutput? = null
    private var outputConfig: AudioOutputProvider.OutputConfig? = null
    private var routingListener: android.media.AudioRouting.OnRoutingChangedListener? = null
    private var usbLease: UsbOutputLease? = null
    private var attributes = AudioAttributes.DEFAULT
    private var sessionId = C.AUDIO_SESSION_ID_UNSET
    private var playerId: PlayerId? = null
    private var pendingBuffer: ByteBuffer? = null
    private var volume = 1f
    private var parameters = PlaybackParameters.DEFAULT
    private var skipSilence = false
    private var effectId = 0
    private var playing = false
    private var ended = false
    private var routeWaitStartedAtMs: Long? = null
    private var routeBufferWaiting = false
    private var lastFeedAtMs = 0L
    private var interruptedAtUs: Long? = null

    /** A real decoded buffer is held by the renderer, while the native track is still empty. */
    internal val hasBufferAwaitingRoute: Boolean get() = synchronized(nativeLock) {
        strict && routeBufferWaiting && output != null && usbLease?.valid == true && interruptedAtUs == null
    }

    override fun setListener(listener: AudioSink.Listener) { this.listener = listener }
    override fun setPlayerId(playerId: PlayerId?) { this.playerId = playerId; playerId?.let { output?.setPlayerId(it) } }
    override fun setClock(clock: Clock) { provider.setClock(clock) }
    override fun supportsFormat(format: Format): Boolean = getFormatSupport(format) != AudioSink.SINK_FORMAT_UNSUPPORTED
    override fun getFormatSupport(format: Format): Int = if (format.sampleMimeType == MimeTypes.AUDIO_RAW &&
        outputPcmEncoding(format.pcmEncoding) != null) AudioSink.SINK_FORMAT_SUPPORTED_DIRECTLY else AudioSink.SINK_FORMAT_UNSUPPORTED

    override fun configure(audioSinkConfig: AudioSink.AudioSinkConfig) {
        val format = audioSinkConfig.format
        val issue = directPcmIssue(audioSinkConfig)
        if (issue != null) {
            controller.reportFailure(outputMode, issue, format.outputPcmFormat())
            throw AudioSink.ConfigurationException("Direct PCM output: $issue", format)
        }
        if (output != null) pendingConfiguration = audioSinkConfig
        else activate(audioSinkConfig)
    }

    private fun activate(config: AudioSink.AudioSinkConfig) {
        configuration = config
        pcm = requireNotNull(config.format.outputPcmFormat())
        position = DirectPcmPosition(requireNotNull(pcm))
        pendingBuffer = null
        ended = false
        routeBufferWaiting = false
        interruptedAtUs = null
    }

    override fun handleBuffer(buffer: ByteBuffer, presentationTimeUs: Long, encodedAccessUnitCount: Int): Boolean {
        if (!buffer.hasRemaining()) return true
        val config = configuration ?: throw IllegalStateException("PCM sink is not configured")
        if (controller.mode != outputMode) return fail(AudioOutputIssue.ProcessingConflict, config.format)
        if (strict && !processingIsNeutral()) return fail(AudioOutputIssue.ProcessingConflict, config.format)
        if (interruptedAtUs != null) return fail(usbLease?.failure ?: AudioOutputIssue.ProcessingConflict, config.format)

        pendingConfiguration?.let { next ->
            // Finish the previous format before reopening a different hardware output. Reusing
            // an identical format keeps the native stream for ordinary gapless joins.
            if (!ended && next.format.outputPcmFormat() == pcm && next.format.channelMask == config.format.channelMask) {
                configuration = next
                pendingConfiguration = null
            } else {
                if (hasPendingData()) return false
                releaseOutput()
                pendingConfiguration = null
                activate(next)
            }
        }
        val currentConfig = requireNotNull(configuration)
        val currentPcm = requireNotNull(pcm)
        if (pendingBuffer == null && (buffer.remaining() % currentPcm.bytesPerFrame != 0 ||
                buffer.order() != ByteOrder.LITTLE_ENDIAN || !buffer.isDirect)) {
            return fail(AudioOutputIssue.UnsupportedPcm, currentConfig.format)
        }
        if (pendingBuffer != null && pendingBuffer !== buffer) throw IllegalStateException("Partial PCM buffer replaced")

        val native = try { initializeOutput(currentConfig) ?: return false }
        catch (failure: UsbOutputException) { return fail(failure.issue, currentConfig.format, failure) }
        catch (failure: Exception) { return fail(AudioOutputIssue.OutputInitializationFailed, currentConfig.format, failure) }

        try {
            synchronized(nativeLock) {
                if (output !== native) return false
                if (strict) {
                    val lease = requireNotNull(usbLease)
                    if (!controller.confirmRoute(lease, native.audioTrack.routedDevice)) {
                        routeBufferWaiting = true
                        if (playing && SystemClock.elapsedRealtime() - (routeWaitStartedAtMs ?: SystemClock.elapsedRealtime()) > ROUTE_WAIT_MS) {
                            throw UsbOutputException(AudioOutputIssue.RouteNotConfirmed)
                        }
                        return false
                    }
                }
                routeBufferWaiting = false
                val clock = requireNotNull(position)
                if (pendingBuffer == null) {
                    if (clock.beginBuffer(presentationTimeUs)) listener?.onPositionDiscontinuity()
                    pendingBuffer = buffer
                }
                val before = buffer.position()
                val complete = native.write(buffer, 1, presentationTimeUs)
                clock.bytesWritten(buffer.position() - before)
                if (complete) pendingBuffer = null
                lastFeedAtMs = SystemClock.elapsedRealtime()
                controller.reportPcm(outputMode, currentPcm)
                return complete
            }
        } catch (failure: UsbOutputException) {
            return fail(failure.issue, currentConfig.format, failure)
        } catch (failure: AudioOutput.WriteException) {
            controller.reportFailure(outputMode, AudioOutputIssue.OutputWriteFailed, currentPcm)
            stopNativeImmediately()
            throw AudioSink.WriteException(failure.errorCode, currentConfig.format, false)
        }
    }

    private fun initializeOutput(config: AudioSink.AudioSinkConfig): AudioTrackAudioOutput? {
        output?.let { return it }
        if (provider.hasPendingReleases()) return null
        val currentPcm = requireNotNull(pcm)
        if (strict) {
            usbLease = controller.acquire(this, currentPcm, attributes, ::stopNativeImmediately)
        }
        val nativeConfig = provider.getOutputConfig(AudioOutputProvider.FormatConfig.Builder(config.format)
            .setAudioAttributes(attributes)
            .setAudioSessionId(sessionId)
            .setPreferredDevice(usbLease?.device)
            .setEnableHighResolutionPcmOutput(true)
            .setEnablePlaybackParameters(false)
            .setEnableOffload(false)
            .build())
        if (nativeConfig.encoding != config.format.pcmEncoding || nativeConfig.sampleRate != currentPcm.sampleRateHz ||
            nativeConfig.channelMask != canonicalChannelMask(currentPcm.channelCount) || nativeConfig.isOffload || nativeConfig.isTunneling) {
            throw UsbOutputException(AudioOutputIssue.UnsupportedPcm)
        }
        val native = provider.getAudioOutput(nativeConfig)
        synchronized(nativeLock) {
            output = native
            outputConfig = nativeConfig
            val lease = usbLease
            if (lease != null && (!lease.valid || !native.audioTrack.setPreferredDevice(lease.device))) {
                throw UsbOutputException(AudioOutputIssue.RouteNotConfirmed)
            }
            // AudioTrack's client format must be identical too. This still does not measure the DAC.
            val actual = native.audioTrack.format
            if (actual.encoding != nativeConfig.encoding || actual.sampleRate != nativeConfig.sampleRate ||
                actual.channelMask != nativeConfig.channelMask) throw UsbOutputException(AudioOutputIssue.UnsupportedPcm)
            native.setVolume(if (strict) 1f else volume)
            playerId?.let(native::setPlayerId)
            native.addListener(object : AudioOutput.Listener {
                override fun onPositionAdvancing(playoutStartSystemTimeMs: Long) {
                    if (output === native) listener?.onPositionAdvancing(playoutStartSystemTimeMs)
                }
                override fun onOffloadDataRequest() = Unit
                override fun onOffloadPresentationEnded() = Unit
                override fun onUnderrun() {
                    if (output === native) listener?.onUnderrun(nativeConfig.bufferSize,
                        native.bufferSizeInFrames * 1000 / nativeConfig.sampleRate,
                        SystemClock.elapsedRealtime() - lastFeedAtMs)
                }
                override fun onReleased() { listener?.onAudioTrackReleased(nativeConfig.toTrackConfig()) }
            })
            val routeListener = android.media.AudioRouting.OnRoutingChangedListener { routing ->
                if (strict && output === native && lease != null && lease.valid) {
                    val routed = routing.routedDevice
                    if (routed != null && routed.id != lease.device.id) controller.invalidate(lease, AudioOutputIssue.RouteChanged)
                }
            }
            routingListener = routeListener
            native.audioTrack.addOnRoutingChangedListener(routeListener,
                android.os.Handler(requireNotNull(android.os.Looper.myLooper())))
            listener?.onAudioTrackInitialized(nativeConfig.toTrackConfig())
            if (sessionId != native.audioSessionId) {
                sessionId = native.audioSessionId
                listener?.onAudioSessionIdChanged(sessionId)
            }
            if (playing) {
                routeWaitStartedAtMs = SystemClock.elapsedRealtime()
                native.play()
            }
        }
        return native
    }

    private fun fail(issue: AudioOutputIssue, format: Format, cause: Exception? = null): Nothing {
        controller.reportFailure(outputMode, issue, pcm)
        stopNativeImmediately()
        throw AudioSink.InitializationException("Direct PCM output: $issue", AudioTrack.STATE_UNINITIALIZED,
            format, false, cause)
    }

    override fun getCurrentPositionUs(sourceEnded: Boolean): Long = synchronized(nativeLock) {
        interruptedAtUs?.let { return@synchronized it }
        val native = output ?: return@synchronized AudioSink.CURRENT_POSITION_NOT_SET
        position?.positionUs(native.positionUs) ?: AudioSink.CURRENT_POSITION_NOT_SET
    }

    override fun hasPendingData(): Boolean = synchronized(nativeLock) {
        if (interruptedAtUs != null) return@synchronized false
        val native = output ?: return@synchronized false
        position?.hasPendingData(native.positionUs) == true
    }

    override fun isEnded(): Boolean = ended && !hasPendingData()
    override fun playToEndOfStream() { ended = true; synchronized(nativeLock) { output?.stop() } }
    override fun handleDiscontinuity() { position?.handleDiscontinuity() }

    override fun play() {
        playing = true
        synchronized(nativeLock) {
            if (!strict || processingIsNeutral() && usbLease?.valid != false) {
                routeWaitStartedAtMs = SystemClock.elapsedRealtime()
                output?.play()
            }
        }
    }

    override fun pause() { playing = false; synchronized(nativeLock) { output?.pause() }; routeWaitStartedAtMs = null }
    override fun setVolume(volume: Float) {
        this.volume = volume.takeIf { it.isFinite() && it in 0f..1f } ?: 0f
        synchronized(nativeLock) {
            if (strict) { if (!processingIsNeutral()) stopNativeImmediately() }
            else output?.setVolume(this.volume)
        }
    }
    override fun setPlaybackParameters(playbackParameters: PlaybackParameters) {
        parameters = playbackParameters
        if (strict && !processingIsNeutral()) stopNativeImmediately()
    }
    override fun getPlaybackParameters(): PlaybackParameters = PlaybackParameters.DEFAULT
    override fun setSkipSilenceEnabled(skipSilenceEnabled: Boolean) {
        skipSilence = skipSilenceEnabled
        if (strict && !processingIsNeutral()) stopNativeImmediately()
        listener?.onSkipSilenceEnabledChanged(false)
    }
    override fun getSkipSilenceEnabled(): Boolean = false
    override fun setAuxEffectInfo(auxEffectInfo: AuxEffectInfo) {
        effectId = auxEffectInfo.effectId
        if (strict && !processingIsNeutral()) stopNativeImmediately()
    }
    private fun processingIsNeutral(): Boolean = volume == 1f && parameters == PlaybackParameters.DEFAULT && !skipSilence && effectId == 0

    override fun setAudioAttributes(audioAttributes: AudioAttributes) {
        if (attributes != audioAttributes) { flush(); attributes = audioAttributes }
    }
    override fun getAudioAttributes(): AudioAttributes = attributes
    override fun setAudioSessionId(audioSessionId: Int) {
        if (sessionId != audioSessionId) { flush(); sessionId = audioSessionId }
    }
    override fun setPreferredDevice(audioDeviceInfo: AudioDeviceInfo?) {
        if (!strict) synchronized(nativeLock) { output?.setPreferredDevice(audioDeviceInfo) }
        else if (audioDeviceInfo != null && usbLease?.device?.id?.let { it != audioDeviceInfo.id } == true) {
            usbLease?.let { controller.invalidate(it, AudioOutputIssue.RouteChanged) }
        }
    }
    override fun getAudioTrackBufferSizeUs(): Long = output?.let { it.bufferSizeInFrames * 1_000_000 / it.sampleRate } ?: C.TIME_UNSET
    override fun enableTunnelingV21() { throw IllegalStateException("Tunneling is not supported by the direct PCM output") }
    override fun disableTunneling() = Unit

    private fun stopNativeImmediately() = synchronized(nativeLock) {
        output?.let { native ->
            if (interruptedAtUs == null) interruptedAtUs = position?.positionUs(native.positionUs) ?: 0L
            runCatching { native.pause() }
            runCatching { native.flush() }
        }
    }

    private fun releaseOutput() {
        synchronized(nativeLock) {
            output?.let { native ->
                routingListener?.let(native.audioTrack::removeOnRoutingChangedListener)
                native.pause()
                native.flush()
                native.release()
            }
            output = null
            outputConfig = null
            routingListener = null
            usbLease = null
            routeWaitStartedAtMs = null
            routeBufferWaiting = false
        }
        controller.release(this)
    }

    override fun flush() {
        releaseOutput()
        pendingConfiguration?.let { activate(it) }
        pendingConfiguration = null
        position?.reset()
        pendingBuffer = null
        ended = false
        interruptedAtUs = null
    }

    override fun reset() {
        flush()
        configuration = null
        pcm = null
        position = null
        playing = false
    }
    override fun release() { reset(); provider.release() }

    private companion object { const val ROUTE_WAIT_MS = 2_000L }
}

@androidx.annotation.OptIn(UnstableApi::class)
internal fun directPcmIssue(config: AudioSink.AudioSinkConfig): AudioOutputIssue? {
    val format = config.format
    val pcm = format.outputPcmFormat() ?: return AudioOutputIssue.UnsupportedPcm
    if (pcm.channelCount !in 1..2 || (format.channelMask != Format.NO_VALUE &&
            format.channelMask != canonicalChannelMask(pcm.channelCount))) return AudioOutputIssue.UnsupportedPcm
    if (format.encoderDelay != 0 || format.encoderPadding != 0) return AudioOutputIssue.EncoderTrimmingRequired
    val mapping = config.outputChannelMapping
    if (mapping != null && (mapping.length() != pcm.channelCount || (0 until mapping.length()).any { mapping.get(it) != it })) {
        return AudioOutputIssue.UnsupportedChannelMap
    }
    return null
}

@androidx.annotation.OptIn(UnstableApi::class)
internal fun Format.outputPcmFormat(): OutputPcmFormat? {
    if (sampleMimeType != MimeTypes.AUDIO_RAW || sampleRate <= 0 || channelCount !in 1..32) return null
    return OutputPcmFormat(sampleRate, channelCount, outputPcmEncoding(pcmEncoding) ?: return null)
}

private fun canonicalChannelMask(channels: Int): Int = when (channels) {
    1 -> AudioFormat.CHANNEL_OUT_MONO
    2 -> AudioFormat.CHANNEL_OUT_STEREO
    else -> AudioFormat.CHANNEL_INVALID
}

@androidx.annotation.OptIn(UnstableApi::class)
private fun AudioOutputProvider.OutputConfig.toTrackConfig() = AudioSink.AudioTrackConfig(
    encoding, sampleRate, channelMask, isTunneling, isOffload, bufferSize)
