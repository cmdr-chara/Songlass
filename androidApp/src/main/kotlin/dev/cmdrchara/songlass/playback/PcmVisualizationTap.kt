package dev.cmdrchara.songlass.playback

import dev.cmdrchara.songlass.core.player.AudioVisualization
import dev.cmdrchara.songlass.core.player.PcmSpectrumAnalyzer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicLong

/** Observes already decoded, post-DSP PCM. It never advances or writes the playback buffer. */
class PcmVisualizationTap {
    private val revision = AtomicLong()
    @Volatile var enabled: Boolean = false
        set(value) {
            if (field == value) return
            field = value
            revision.incrementAndGet()
            if (!value) mutableFrame.value = AudioVisualization.Empty
        }
    private var analyzer: PcmSpectrumAnalyzer? = null
    private var wasEnabled = false
    private var observedRevision = -1L
    private val mutableFrame = MutableStateFlow(AudioVisualization.Empty)
    val frame = mutableFrame.asStateFlow()

    fun observe(buffer: ByteBuffer, sampleRate: Int, channels: Int, floating: Boolean) {
        val sampleRevision = revision.get()
        if (!enabled) {
            if (wasEnabled) reset()
            wasEnabled = false
            return
        }
        if (observedRevision != sampleRevision) {
            analyzer = null
            observedRevision = sampleRevision
        }
        wasEnabled = true
        if (sampleRate !in 8_000..768_000 || channels !in 1..32) return
        val current = analyzer?.takeIf { it.sampleRateHz == sampleRate }
            ?: PcmSpectrumAnalyzer(sampleRate).also { analyzer = it }
        val input = buffer.asReadOnlyBuffer().order(ByteOrder.nativeOrder())
        val frameBytes = channels * if (floating) 4 else 2
        while (input.remaining() >= frameBytes) {
            var mixed = 0f
            repeat(channels) {
                val value = if (floating) input.float else input.short / 32768f
                mixed += if (value.isFinite()) value else 0f
            }
            current.offer(mixed / channels)?.let {
                if (enabled && revision.get() == sampleRevision) mutableFrame.value = it
            }
        }
    }

    fun reset() {
        analyzer?.reset()
        mutableFrame.value = AudioVisualization.Empty
    }
}
