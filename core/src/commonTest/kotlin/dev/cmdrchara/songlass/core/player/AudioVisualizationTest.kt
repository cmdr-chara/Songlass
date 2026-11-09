package dev.cmdrchara.songlass.core.player

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AudioVisualizationTest {
    @Test fun silenceHasNoInventedSignal() {
        val analyzer = PcmSpectrumAnalyzer(48_000)
        var frame: AudioVisualization? = null
        repeat(2_000) { analyzer.offer(0f)?.let { frame = it } }
        val result = assertNotNull(frame)
        assertEquals(0f, result.rms)
        assertTrue(result.spectrum.all { it == 0f })
        assertTrue(result.waveform.all { it == 0f })
    }

    @Test fun aKnownTonePeaksInTheCorrespondingBand() {
        for (rate in listOf(44_100, 48_000, 96_000)) {
            val analyzer = PcmSpectrumAnalyzer(rate)
            var frame: AudioVisualization? = null
            repeat(rate / 8) { index ->
                analyzer.offer((0.5 * sin(2 * PI * 1_000 * index / rate)).toFloat())?.let { frame = it }
            }
            val result = assertNotNull(frame)
            val peak = result.spectrum.indices.maxBy { result.spectrum[it] }
            assertTrue(abs(peak - PcmSpectrumAnalyzer.bandForFrequency(1_000.0, rate)) <= 1, "rate=$rate peak=$peak")
            assertTrue(result.rms in 0.34f..0.37f)
            assertTrue(result.spectrum.all { it.isFinite() && it in 0f..1f })
        }
    }

    @Test fun updatesAreBoundedAndResetDiscardsOldAudio() {
        val analyzer = PcmSpectrumAnalyzer(48_000)
        var count = 0
        repeat(48_000) { if (analyzer.offer(1f) != null) count++ }
        assertEquals(24, count)
        analyzer.reset()
        repeat(1_999) { assertNull(analyzer.offer(0f)) }
        assertEquals(0f, assertNotNull(analyzer.offer(0f)).rms)
    }

    @Test fun invalidSamplesCannotPoisonFutureFrames() {
        val analyzer = PcmSpectrumAnalyzer(48_000)
        var frame: AudioVisualization? = null
        repeat(2_000) { analyzer.offer(if (it % 2 == 0) Float.NaN else Float.POSITIVE_INFINITY)?.let { frame = it } }
        assertEquals(0f, assertNotNull(frame).rms)
        assertTrue(frame!!.spectrum.all { it == 0f })
    }
}
