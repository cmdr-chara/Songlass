package dev.cmdrchara.songlass.playback

import android.content.Context
import android.media.MediaFormat
import android.os.Handler
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.audio.AudioRendererEventListener
import androidx.media3.exoplayer.audio.MediaCodecAudioRenderer
import androidx.media3.exoplayer.mediacodec.MediaCodecAdapter
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import dev.cmdrchara.songlass.core.player.AudioOutputMode

/**
 * Keeps the source and decoded formats separate and requests integer decoding for strict USB.
 * Media3 normally requests float when a sink supports it; that cannot preserve every 32-bit
 * integer sample and may not match a USB DAC's advertised bit-perfect integer profiles.
 * A codec may ignore the request. [OutputAudioSink] rejects a lossless format change before
 * playback instead of describing a truncated or resampled stream as source-preserving.
 */
@androidx.annotation.OptIn(UnstableApi::class)
class UsbPcmAudioRenderer(
    context: Context,
    codecAdapterFactory: MediaCodecAdapter.Factory,
    mediaCodecSelector: MediaCodecSelector,
    enableDecoderFallback: Boolean,
    eventHandler: Handler,
    eventListener: AudioRendererEventListener,
    private val outputSink: OutputAudioSink,
    private val controller: UsbOutputController,
) : MediaCodecAudioRenderer(context, codecAdapterFactory, mediaCodecSelector, enableDecoderFallback,
    eventHandler, eventListener, outputSink) {

    override fun getMediaFormat(format: Format, codecMimeType: String, codecMaxInputSize: Int, codecOperatingRate: Float): MediaFormat {
        val result = super.getMediaFormat(format, codecMimeType, codecMaxInputSize, codecOperatingRate)
        val preserveSourcePcm = controller.mode == AudioOutputMode.UsbBitPerfect ||
            (controller.mode == AudioOutputMode.HighResolution && format.pcmEncoding == C.ENCODING_PCM_16BIT)
        if (preserveSourcePcm && format.sampleMimeType in LOSSLESS_MIME_TYPES &&
            outputPcmEncoding(format.pcmEncoding) != null) {
            result.setInteger(MediaFormat.KEY_PCM_ENCODING, format.pcmEncoding)
        }
        return result
    }

    override fun onOutputFormatChanged(format: Format, mediaFormat: MediaFormat?) {
        outputSink.setSourceFormat(format)
        super.onOutputFormatChanged(format, mediaFormat)
    }

    // Media3 1.11 requires native queued audio for its normal readiness check. Strict USB must
    // start an empty AudioTrack first to observe its route. A decoded buffer already held by
    // the renderer is sufficient to start that handshake; it is written only after confirmation.
    override fun isReady(): Boolean = super.isReady() || outputSink.hasBufferAwaitingUsbRoute

    private companion object {
        val LOSSLESS_MIME_TYPES = setOf(MimeTypes.AUDIO_RAW, MimeTypes.AUDIO_FLAC, MimeTypes.AUDIO_ALAC)
    }
}
