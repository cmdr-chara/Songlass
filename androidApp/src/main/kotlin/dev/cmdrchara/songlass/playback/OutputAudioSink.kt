package dev.cmdrchara.songlass.playback

import android.content.Context
import android.media.AudioDeviceInfo
import androidx.media3.common.AudioAttributes
import androidx.media3.common.AuxEffectInfo
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.util.Clock
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util
import androidx.media3.exoplayer.analytics.PlayerId
import androidx.media3.exoplayer.audio.AudioCapabilities
import androidx.media3.exoplayer.audio.AudioOffloadSupport
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import dev.cmdrchara.songlass.core.player.AudioOutputMode
import dev.cmdrchara.songlass.core.player.AudioOutputIssue
import dev.cmdrchara.songlass.core.player.AudioOutputPolicy
import dev.cmdrchara.songlass.core.player.OutputPcmEncoding
import dev.cmdrchara.songlass.core.player.OutputPcmFormat
import java.nio.ByteBuffer

/**
 * Selects an output path without sharing processors or AudioTracks between voices. The normal
 * sink is supplied by the app and retains its full DSP pipeline. Direct modes use separate
 * sinks so the normal 16-bit conversion and sound effects cannot alter their samples.
 *
 * The parent stops both voices before changing [UsbOutputController.mode], suspends its
 * processing settings, then prepares again. Configuration still checks the mode at the source
 * boundary. Hardware-dependent USB failures reach the player as errors, never speaker fallback.
 */
@androidx.annotation.OptIn(UnstableApi::class)
class OutputAudioSink(
    context: Context,
    private val standardSink: AudioSink,
    private val controller: UsbOutputController,
) : AudioSink {
    private val highResolutionPcm = DirectPcmAudioSink(context, controller, AudioOutputMode.HighResolution)
    private val usbPcm = DirectPcmAudioSink(context, controller, AudioOutputMode.UsbBitPerfect)
    // Media3 owns channel mapping and encoder delay/padding outside our narrow unchanged-PCM path.
    // No custom processors are attached here. Its resulting sink format is reported explicitly.
    private val compatibleHighResolution = DefaultAudioSink.Builder(context).setEnableFloatOutput(true).build()
    private val sinks: List<AudioSink> = listOf(standardSink, highResolutionPcm, compatibleHighResolution, usbPcm)
    private var selected = standardSink
    private var selectedMode = AudioOutputMode.Standard
    private var pending: Pair<AudioSink, AudioSink.AudioSinkConfig>? = null
    private var pendingMode: AudioOutputMode? = null
    private var configuredFormat: Format? = null
    private var sourceFormat: Format? = null
    private var outputChannels: Int? = null
    private var listener: AudioSink.Listener? = null
    private var playerId: PlayerId? = null
    private var clock: Clock = Clock.DEFAULT
    private var audioAttributes = AudioAttributes.DEFAULT
    private var sessionId = C.AUDIO_SESSION_ID_UNSET
    private var volume = 1f
    private var playbackParameters = PlaybackParameters.DEFAULT
    private var skipSilence = false
    private var auxEffectInfo = AuxEffectInfo(0, 0f)
    private var preferredDevice: AudioDeviceInfo? = null
    private var streamOffsetUs = 0L
    private var virtualDeviceId = C.INDEX_UNSET
    private var playing = false

    internal val hasBufferAwaitingUsbRoute: Boolean get() =
        controller.mode == AudioOutputMode.UsbBitPerfect && selected === usbPcm && usbPcm.hasBufferAwaitingRoute

    override fun setListener(listener: AudioSink.Listener) { this.listener = listener; sinks.forEach { it.setListener(listener) } }
    override fun setPlayerId(playerId: PlayerId?) { this.playerId = playerId; selected.setPlayerId(playerId) }
    override fun setClock(clock: Clock) { this.clock = clock; sinks.forEach { it.setClock(clock) } }
    override fun supportsFormat(format: Format): Boolean = getFormatSupport(format) != AudioSink.SINK_FORMAT_UNSUPPORTED
    override fun getFormatSupport(format: Format): Int = when (controller.mode) {
        AudioOutputMode.Standard -> standardSink.getFormatSupport(format)
        AudioOutputMode.HighResolution -> if (highResolutionPcm.supportsFormat(format)) highResolutionPcm.getFormatSupport(format)
            else compatibleHighResolution.getFormatSupport(format)
        AudioOutputMode.UsbBitPerfect -> usbPcm.getFormatSupport(format)
    }
    override fun getFormatOffloadSupport(format: Format): AudioOffloadSupport =
        if (controller.mode == AudioOutputMode.Standard) standardSink.getFormatOffloadSupport(format) else AudioOffloadSupport.DEFAULT_UNSUPPORTED

    override fun configure(audioSinkConfig: AudioSink.AudioSinkConfig) {
        val mode = controller.mode
        if (mode == AudioOutputMode.UsbBitPerfect) {
            val source = sourceFormat
            val sourcePcm = source?.let { source ->
                val encoding = outputPcmEncoding(source.pcmEncoding)
                if (encoding != null && source.sampleRate > 0 && source.channelCount in 1..32)
                    OutputPcmFormat(source.sampleRate, source.channelCount, encoding) else null
            }
            val issue = when {
                source == null -> AudioOutputIssue.UnsupportedPcm
                source.sampleMimeType in LOSSLESS_MIME_TYPES -> AudioOutputPolicy.checkDecodedPcm(sourcePcm, audioSinkConfig.format.outputPcmFormat())
                else -> null
            }
            if (issue != null) {
                controller.reportFailure(mode, issue, audioSinkConfig.format.outputPcmFormat())
                throw AudioSink.ConfigurationException("Strict USB decoder format: $issue", audioSinkConfig.format)
            }
        }
        val next = when (mode) {
            AudioOutputMode.Standard -> standardSink
            AudioOutputMode.HighResolution -> if (directPcmIssue(audioSinkConfig) == null) highResolutionPcm else compatibleHighResolution
            AudioOutputMode.UsbBitPerfect -> usbPcm
        }
        if (next !== selected && selectedMode == mode && selected.hasPendingData()) {
            pending = next to audioSinkConfig
            pendingMode = mode
        } else select(next, audioSinkConfig, mode)
    }

    /** Called by [UsbPcmAudioRenderer] with the source format before the decoded PCM configuration. */
    internal fun setSourceFormat(format: Format) { sourceFormat = format }

    private fun select(next: AudioSink, config: AudioSink.AudioSinkConfig, mode: AudioOutputMode) {
        if (selected !== next) {
            selected.reset()
            selected = next
            listener?.let(selected::setListener)
            selected.setClock(clock)
            selected.setPlayerId(playerId)
            selected.setAudioAttributes(audioAttributes)
            selected.setAudioSessionId(sessionId)
            selected.setPreferredDevice(preferredDevice)
            selected.setVirtualDeviceId(virtualDeviceId)
            selected.setOutputStreamOffsetUs(streamOffsetUs)
            selected.setVolume(volume)
            selected.setPlaybackParameters(playbackParameters)
            selected.setSkipSilenceEnabled(skipSilence)
            selected.setAuxEffectInfo(auxEffectInfo)
        }
        selectedMode = mode
        configuredFormat = config.format
        outputChannels = config.outputChannelMapping?.length() ?: config.format.channelCount
        pending = null
        pendingMode = null
        selected.configure(config)
        if (playing) selected.play()
    }

    override fun handleBuffer(buffer: ByteBuffer, presentationTimeUs: Long, encodedAccessUnitCount: Int): Boolean {
        pending?.let { (sink, config) ->
            if (selected.hasPendingData()) return false
            select(sink, config, requireNotNull(pendingMode))
        }
        if (selectedMode != controller.mode) {
            // ExoPlayer stop is asynchronous. Discard the old output while its queued stop /
            // reconfiguration catches up, without turning an intentional mode switch into an error.
            selected.pause()
            selected.flush()
            return false
        }
        val before = buffer.position()
        val handled = selected.handleBuffer(buffer, presentationTimeUs, encodedAccessUnitCount)
        if (buffer.position() > before && selected === compatibleHighResolution) {
            configuredFormat?.let { format ->
                val encoding = if (Util.isEncodingHighResolutionPcm(format.pcmEncoding)) {
                    OutputPcmEncoding.Float32
                } else OutputPcmEncoding.Signed16
                val channels = outputChannels ?: format.channelCount
                if (format.sampleRate > 0 && channels in 1..32) {
                    controller.reportPcm(selectedMode, OutputPcmFormat(format.sampleRate, channels, encoding))
                }
            }
        }
        return handled
    }

    override fun getCurrentPositionUs(sourceEnded: Boolean): Long = selected.getCurrentPositionUs(sourceEnded)
    override fun play() { playing = true; selected.play() }
    override fun pause() { playing = false; selected.pause() }
    override fun handleDiscontinuity() = selected.handleDiscontinuity()
    override fun playToEndOfStream() = selected.playToEndOfStream()
    override fun isEnded(): Boolean = pending == null && selected.isEnded
    override fun hasPendingData(): Boolean = selected.hasPendingData()
    override fun setPlaybackParameters(playbackParameters: PlaybackParameters) {
        this.playbackParameters = playbackParameters
        selected.setPlaybackParameters(playbackParameters)
    }
    override fun getPlaybackParameters(): PlaybackParameters = selected.playbackParameters
    override fun setSkipSilenceEnabled(skipSilenceEnabled: Boolean) {
        skipSilence = skipSilenceEnabled
        selected.setSkipSilenceEnabled(skipSilenceEnabled)
    }
    override fun getSkipSilenceEnabled(): Boolean = selected.skipSilenceEnabled
    override fun setAudioAttributes(audioAttributes: AudioAttributes) {
        this.audioAttributes = audioAttributes
        selected.setAudioAttributes(audioAttributes)
    }
    override fun getAudioAttributes(): AudioAttributes? = selected.audioAttributes
    override fun getAudioCapabilities(): AudioCapabilities? = selected.audioCapabilities
    override fun setAudioSessionId(audioSessionId: Int) { sessionId = audioSessionId; selected.setAudioSessionId(audioSessionId) }
    override fun setAuxEffectInfo(auxEffectInfo: AuxEffectInfo) { this.auxEffectInfo = auxEffectInfo; selected.setAuxEffectInfo(auxEffectInfo) }
    override fun setPreferredDevice(audioDeviceInfo: AudioDeviceInfo?) { preferredDevice = audioDeviceInfo; selected.setPreferredDevice(audioDeviceInfo) }
    override fun setVirtualDeviceId(virtualDeviceId: Int) { this.virtualDeviceId = virtualDeviceId; selected.setVirtualDeviceId(virtualDeviceId) }
    override fun setOutputStreamOffsetUs(outputStreamOffsetUs: Long) { streamOffsetUs = outputStreamOffsetUs; selected.setOutputStreamOffsetUs(outputStreamOffsetUs) }
    override fun getAudioTrackBufferSizeUs(): Long = selected.audioTrackBufferSizeUs
    override fun enableTunnelingV21() = selected.enableTunnelingV21()
    override fun disableTunneling() = selected.disableTunneling()
    override fun setOffloadMode(offloadMode: Int) {
        if (controller.mode == AudioOutputMode.Standard) standardSink.setOffloadMode(offloadMode)
    }
    override fun setOffloadDelayPadding(delayInFrames: Int, paddingInFrames: Int) {
        if (selectedMode == AudioOutputMode.Standard) selected.setOffloadDelayPadding(delayInFrames, paddingInFrames)
    }
    override fun setVolume(volume: Float) { this.volume = volume; selected.setVolume(volume) }
    override fun flush() {
        selected.flush()
        pending = null
        pendingMode = null
    }
    override fun reset() {
        sinks.forEach(AudioSink::reset)
        pending = null
        pendingMode = null
        configuredFormat = null
        sourceFormat = null
        playing = false
    }
    override fun release() { sinks.forEach(AudioSink::release) }

    private companion object {
        val LOSSLESS_MIME_TYPES = setOf(MimeTypes.AUDIO_RAW, MimeTypes.AUDIO_FLAC, MimeTypes.AUDIO_ALAC)
    }
}
