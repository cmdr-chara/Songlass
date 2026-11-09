package dev.cmdrchara.songlass.core.player

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** A bounded snapshot of decoded PCM, never a time-driven animation or microphone capture. */
data class AudioVisualization(
    val spectrum: List<Float> = emptyList(),
    val waveform: List<Float> = emptyList(),
    val rms: Float = 0f,
    val sampleRateHz: Int = 0,
) {
    companion object { val Empty = AudioVisualization() }
}

/** Single audio-thread owner. Storage is reused between frames; only snapshots allocate. */
class PcmSpectrumAnalyzer(val sampleRateHz: Int) {
    init { require(sampleRateHz in 8_000..768_000) }

    private val samples = DoubleArray(SIZE)
    private val real = DoubleArray(SIZE)
    private val imaginary = DoubleArray(SIZE)
    private val window = DoubleArray(SIZE) { 0.5 - 0.5 * cos(2.0 * PI * it / (SIZE - 1)) }
    private val normalization = 2.0 / window.sum()
    private var cursor = 0
    private var collected = 0
    private var sinceSnapshot = 0
    private val interval = max(SIZE, sampleRateHz / MAX_FRAMES_PER_SECOND)

    /** Returns at most 24 frames/second. The caller supplies one finite, downmixed PCM frame. */
    fun offer(sample: Float): AudioVisualization? {
        samples[cursor] = if (sample.isFinite()) sample.coerceIn(-1f, 1f).toDouble() else 0.0
        cursor = (cursor + 1) and (SIZE - 1)
        collected = min(SIZE, collected + 1)
        sinceSnapshot++
        if (collected < SIZE || sinceSnapshot < interval) return null
        sinceSnapshot = 0
        return snapshot()
    }

    fun reset() {
        samples.fill(0.0)
        cursor = 0
        collected = 0
        sinceSnapshot = 0
    }

    private fun snapshot(): AudioVisualization {
        var energy = 0.0
        val waveform = ArrayList<Float>(WAVEFORM_POINTS)
        for (i in 0 until SIZE) {
            val sample = samples[(cursor + i) and (SIZE - 1)]
            energy += sample * sample
            real[i] = sample * window[i]
            imaginary[i] = 0.0
            if (i % (SIZE / WAVEFORM_POINTS) == 0) waveform.add(sample.toFloat())
        }
        transform()
        val ceiling = min(20_000.0, sampleRateHz / 2.0)
        val ratio = ceiling / LOW_FREQUENCY_HZ
        val bands = List(BANDS) { band ->
            val low = LOW_FREQUENCY_HZ * ratio.pow(band.toDouble() / BANDS)
            val high = LOW_FREQUENCY_HZ * ratio.pow((band + 1).toDouble() / BANDS)
            val from = (low * SIZE / sampleRateHz).toInt().coerceIn(1, SIZE / 2 - 1)
            val until = (high * SIZE / sampleRateHz).toInt().coerceIn(from + 1, SIZE / 2)
            var peak = 0.0
            for (bin in from until until) peak = max(peak, sqrt(real[bin] * real[bin] + imaginary[bin] * imaginary[bin]))
            val amplitude = peak * normalization
            if (amplitude <= 0.0) 0f else ((20.0 * log10(amplitude) + 72.0) / 72.0).coerceIn(0.0, 1.0).toFloat()
        }
        return AudioVisualization(bands, waveform, sqrt(energy / SIZE).toFloat(), sampleRateHz)
    }

    private fun transform() {
        var reversed = 0
        for (i in 1 until SIZE) {
            var bit = SIZE shr 1
            while (reversed and bit != 0) { reversed = reversed xor bit; bit = bit shr 1 }
            reversed = reversed xor bit
            if (i < reversed) {
                val r = real[i]; real[i] = real[reversed]; real[reversed] = r
            }
        }
        var length = 2
        while (length <= SIZE) {
            val angle = -2.0 * PI / length
            val stepReal = cos(angle)
            val stepImaginary = sin(angle)
            var start = 0
            while (start < SIZE) {
                var wr = 1.0
                var wi = 0.0
                for (offset in 0 until length / 2) {
                    val a = start + offset
                    val b = a + length / 2
                    val br = real[b] * wr - imaginary[b] * wi
                    val bi = real[b] * wi + imaginary[b] * wr
                    real[b] = real[a] - br
                    imaginary[b] = imaginary[a] - bi
                    real[a] += br
                    imaginary[a] += bi
                    val next = wr * stepReal - wi * stepImaginary
                    wi = wr * stepImaginary + wi * stepReal
                    wr = next
                }
                start += length
            }
            length *= 2
        }
    }

    companion object {
        const val SIZE = 1024
        const val BANDS = 36
        const val WAVEFORM_POINTS = 128
        const val MAX_FRAMES_PER_SECOND = 24
        const val LOW_FREQUENCY_HZ = 40.0

        fun bandForFrequency(frequencyHz: Double, sampleRateHz: Int): Int {
            val ceiling = min(20_000.0, sampleRateHz / 2.0)
            return (ln(frequencyHz.coerceAtLeast(LOW_FREQUENCY_HZ) / LOW_FREQUENCY_HZ) /
                ln(ceiling / LOW_FREQUENCY_HZ) * BANDS).toInt().coerceIn(0, BANDS - 1)
        }
    }
}
