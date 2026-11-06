package dev.cmdrchara.songlass.core.equalizer

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** Keep names stable: profiles persist them instead of ordinal positions. */
enum class FilterType(val supportsGain: Boolean) {
    Peaking(true), LowShelf(true), HighShelf(true),
    LowPass(false), HighPass(false), BandPass(false), Notch(false), AllPass(false),
}

/** One second-order filter of an equalizer, as AutoEQ and most parametric equalizers describe it. */
data class EqFilter(val type: FilterType, val frequencyHz: Double, val gainDb: Double, val q: Double) {
    /** The same supported domain as imported AutoEQ profiles; persisted data is not trusted. */
    val isSupported: Boolean get() = frequencyHz.isFinite() && frequencyHz in 10.0..22_000.0 &&
        gainDb.isFinite() && gainDb in -24.0..24.0 && (type.supportsGain || gainDb == 0.0) &&
        q.isFinite() && q in 0.1..10.0

    /** Pass/notch filters still process at zero gain; all-pass changes phase, not magnitude. */
    val isIdentity: Boolean get() = type.supportsGain && gainDb == 0.0

    /** Biquad coefficients for [sampleRate] (Robert Bristow-Johnson's Audio EQ Cookbook), normalised by a0. */
    fun coefficients(sampleRate: Int): Biquad {
        require(sampleRate > 2)
        // A filter above Nyquist is meaningless: keep it just below.
        val f = frequencyHz.coerceIn(1.0, sampleRate * 0.45)
        val a = 10.0.pow(gainDb / 40.0)
        val w0 = 2.0 * PI * f / sampleRate
        val cosW = cos(w0)
        val alpha = sin(w0) / (2.0 * q.coerceAtLeast(0.05))
        return when (type) {
            FilterType.Peaking -> Biquad.normalised(
                b0 = 1 + alpha * a, b1 = -2 * cosW, b2 = 1 - alpha * a,
                a0 = 1 + alpha / a, a1 = -2 * cosW, a2 = 1 - alpha / a,
            )
            FilterType.LowShelf -> {
                val s = 2 * sqrt(a) * alpha
                Biquad.normalised(
                    b0 = a * ((a + 1) - (a - 1) * cosW + s),
                    b1 = 2 * a * ((a - 1) - (a + 1) * cosW),
                    b2 = a * ((a + 1) - (a - 1) * cosW - s),
                    a0 = (a + 1) + (a - 1) * cosW + s,
                    a1 = -2 * ((a - 1) + (a + 1) * cosW),
                    a2 = (a + 1) + (a - 1) * cosW - s,
                )
            }
            FilterType.HighShelf -> {
                val s = 2 * sqrt(a) * alpha
                Biquad.normalised(
                    b0 = a * ((a + 1) + (a - 1) * cosW + s),
                    b1 = -2 * a * ((a - 1) + (a + 1) * cosW),
                    b2 = a * ((a + 1) + (a - 1) * cosW - s),
                    a0 = (a + 1) - (a - 1) * cosW + s,
                    a1 = 2 * ((a - 1) - (a + 1) * cosW),
                    a2 = (a + 1) - (a - 1) * cosW - s,
                )
            }
            FilterType.LowPass -> Biquad.normalised(
                b0 = (1 - cosW) / 2, b1 = 1 - cosW, b2 = (1 - cosW) / 2,
                a0 = 1 + alpha, a1 = -2 * cosW, a2 = 1 - alpha,
            )
            FilterType.HighPass -> Biquad.normalised(
                b0 = (1 + cosW) / 2, b1 = -(1 + cosW), b2 = (1 + cosW) / 2,
                a0 = 1 + alpha, a1 = -2 * cosW, a2 = 1 - alpha,
            )
            // Constant 0 dB peak gain. Q controls bandwidth without adding a gain stage.
            FilterType.BandPass -> Biquad.normalised(
                b0 = alpha, b1 = 0.0, b2 = -alpha,
                a0 = 1 + alpha, a1 = -2 * cosW, a2 = 1 - alpha,
            )
            FilterType.Notch -> Biquad.normalised(
                b0 = 1.0, b1 = -2 * cosW, b2 = 1.0,
                a0 = 1 + alpha, a1 = -2 * cosW, a2 = 1 - alpha,
            )
            FilterType.AllPass -> Biquad.normalised(
                b0 = 1 - alpha, b1 = -2 * cosW, b2 = 1 + alpha,
                a0 = 1 + alpha, a1 = -2 * cosW, a2 = 1 - alpha,
            )
        }
    }
}

/** Coefficients of y = b0·x + b1·x₁ + b2·x₂ − a1·y₁ − a2·y₂. */
data class Biquad(val b0: Double, val b1: Double, val b2: Double, val a1: Double, val a2: Double) {
    /** Gain in dB at [frequencyHz]. */
    fun responseDb(frequencyHz: Double, sampleRate: Int): Double {
        val w = 2.0 * PI * frequencyHz / sampleRate
        val c1 = cos(w); val s1 = sin(w); val c2 = cos(2 * w); val s2 = sin(2 * w)
        val numRe = b0 + b1 * c1 + b2 * c2
        val numIm = -(b1 * s1 + b2 * s2)
        val denRe = 1 + a1 * c1 + a2 * c2
        val denIm = -(a1 * s1 + a2 * s2)
        val power = (numRe * numRe + numIm * numIm) / (denRe * denRe + denIm * denIm)
        return 10.0 * log10(max(power, 1e-12))
    }

    companion object {
        fun normalised(b0: Double, b1: Double, b2: Double, a0: Double, a1: Double, a2: Double) =
            Biquad(b0 / a0, b1 / a0, b2 / a0, a1 / a0, a2 / a0)
    }
}

/**
 * What the player applies: [filters] in series after a [preampDb] attenuation that leaves room
 * for the estimated response of the boosts. It is not a guarantee about inter-sample peaks or
 * later processing in the platform and the output device.
 */
data class EqChain(val filters: List<EqFilter>, val preampDb: Double) {
    val isFlat: Boolean get() = filters.all { it.isIdentity } && preampDb == 0.0

    /** Gain of the whole chain at [frequencyHz], preamp included. */
    fun responseDb(frequencyHz: Double, sampleRate: Int = REFERENCE_RATE): Double =
        filtersResponseDb(filters.map { it.coefficients(sampleRate) }, frequencyHz, sampleRate) + preampDb

    /** [points] values of [responseDb] spaced evenly on a log scale from 20 Hz to 20 kHz. */
    fun curve(points: Int): List<Double> = logFrequencies(points).let { freqs ->
        val biquads = filters.map { it.coefficients(REFERENCE_RATE) }
        freqs.map { filtersResponseDb(biquads, it, REFERENCE_RATE) + preampDb }
    }

    companion object {
        val Flat = EqChain(emptyList(), 0.0)
        const val REFERENCE_RATE = 48_000
        const val MIN_HZ = 20.0
        const val MAX_HZ = 20_000.0

        /** A chain of [filters] with the preamp that keeps its loudest boost at 0 dB. */
        fun withHeadroom(filters: List<EqFilter>): EqChain {
            val active = filters.filterNot { it.isIdentity }
            if (active.isEmpty()) return Flat
            val biquads = active.map { it.coefficients(REFERENCE_RATE) }
            // Include filter centres so a narrow resonant pass filter is not sampled only
            // between its peak and the surrounding grid points.
            val probes = logFrequencies(HEADROOM_POINTS) + active.map { it.frequencyHz.coerceAtMost(REFERENCE_RATE * .45) }
            val peak = probes.maxOf { filtersResponseDb(biquads, it, REFERENCE_RATE) }
            return EqChain(active, if (peak > 1e-9) -peak else 0.0)
        }

        fun logFrequencies(points: Int): List<Double> = List(points) { i ->
            MIN_HZ * (MAX_HZ / MIN_HZ).pow(i / (points - 1).toDouble())
        }

        private const val HEADROOM_POINTS = 256

        private fun filtersResponseDb(biquads: List<Biquad>, frequencyHz: Double, sampleRate: Int) =
            biquads.sumOf { it.responseDb(frequencyHz, sampleRate) }
    }
}
