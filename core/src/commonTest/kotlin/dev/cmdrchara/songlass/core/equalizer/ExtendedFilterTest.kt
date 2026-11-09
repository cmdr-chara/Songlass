package dev.cmdrchara.songlass.core.equalizer

import dev.cmdrchara.songlass.core.storage.InMemoryKeyValueStore
import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Response/impulse properties catch wrong filter wiring as well as coefficient errors. */
class ExtendedFilterTest {
    private val butterworthQ = 1 / sqrt(2.0)
    private val addedTypes = FilterType.entries.filterNot { it.supportsGain }

    @Test fun lowAndHighPassKeepTheExpectedSideAndCutAtTheCorner() {
        for (rate in listOf(44_100, 48_000, 96_000, 192_000)) {
            val low = EqFilter(FilterType.LowPass, 1_000.0, 0.0, butterworthQ).coefficients(rate)
            val high = EqFilter(FilterType.HighPass, 1_000.0, 0.0, butterworthQ).coefficients(rate)
            near(-3.0103, low.responseDb(1_000.0, rate))
            near(-3.0103, high.responseDb(1_000.0, rate))
            near(0.0, low.responseDb(20.0, rate))
            near(0.0, high.responseDb(10_000.0, rate))
            assertTrue(low.responseDb(10_000.0, rate) < -39)
            assertTrue(high.responseDb(20.0, rate) < -67)
        }
    }

    @Test fun bandPassHasUnityCentreAndNotchRejectsItsCentre() {
        for (q in listOf(.1, .707, 1.0, 10.0)) {
            val band = EqFilter(FilterType.BandPass, 1_000.0, 0.0, q).coefficients(48_000)
            near(0.0, band.responseDb(1_000.0, 48_000))
            assertTrue(band.responseDb(10.0, 48_000) < -19)
            assertTrue(band.responseDb(23_000.0, 48_000) < -19)
            val notch = EqFilter(FilterType.Notch, 1_000.0, 0.0, q).coefficients(48_000)
            assertTrue(notch.responseDb(1_000.0, 48_000) < -110)
            near(0.0, notch.responseDb(1.0, 48_000))
        }
    }

    @Test fun allPassIsNotBypassedDespiteItsFlatMagnitude() {
        val filter = EqFilter(FilterType.AllPass, 1_000.0, 0.0, .707)
        val coefficients = filter.coefficients(48_000)
        for (hz in EqChain.logFrequencies(80)) near(0.0, coefficients.responseDb(hz, 48_000), .000001)
        assertTrue(abs(coefficients.b0 - 1.0) > .01)
        assertFalse(filter.isIdentity)
        assertFalse(EqChain(listOf(filter), 0.0).isFlat)
        val chain = EqChain.withHeadroom(listOf(filter))
        assertEquals(listOf(filter), chain.filters)
        assertEquals(0.0, chain.preampDb)
    }

    @Test fun zeroGainPassFiltersStayActiveAndResonanceGetsHeadroom() {
        for (type in addedTypes) {
            val filter = EqFilter(type, 1_000.0, 0.0, .707)
            val chain = EqChain.withHeadroom(listOf(filter, EqFilter(FilterType.Peaking, 500.0, 0.0, 1.0)))
            assertEquals(listOf(filter), chain.filters)
            assertFalse(chain.isFlat)
        }
        val resonant = EqChain.withHeadroom(listOf(EqFilter(FilterType.LowPass, 987.0, 0.0, 10.0)))
        assertTrue(resonant.preampDb < -19.9)
        assertTrue(resonant.curve(4096).max() < .03)
    }

    @Test fun everyNewTypeHasFiniteStableImpulseAtSupportedExtremes() {
        for (rate in listOf(8_000, 44_100, 48_000, 96_000, 192_000)) {
            for (type in addedTypes) for (hz in listOf(10.0, 1_000.0, 22_000.0)) for (q in listOf(.1, 10.0)) {
                val b = EqFilter(type, hz, 0.0, q).coefficients(rate)
                // Jury stability conditions for the normalized real second-order denominator.
                assertTrue(abs(b.a2) < 1)
                assertTrue(1 + b.a1 + b.a2 > 0)
                assertTrue(1 - b.a1 + b.a2 > 0)
                var z1 = 0.0
                var z2 = 0.0
                repeat(8192) { sample ->
                    val x = if (sample == 0) 1.0 else 0.0
                    val y = b.b0 * x + z1
                    z1 = b.b1 * x - b.a1 * y + z2
                    z2 = b.b2 * x - b.a2 * y
                    assertTrue(y.isFinite() && abs(y) < 10, "$type / $rate / $hz / $q / $sample")
                }
            }
        }
    }

    @Test fun addedTypesImportWithoutGainAndPersistWithStableNames() {
        val text = """
            Filter 1: ON LP Fc 8000 Hz
            Filter 2: ON HPQ Fc 40 Hz Q 0.5
            Filter 3: ON BP Fc 1000 Hz Q 2
            Filter 4: ON NO Fc 50 Hz Q 10
            Filter 5: ON AP Fc 900 Hz Q 0.707
        """.trimIndent()
        val parsed = AutoEq.parse(text, rejectOutOfRange = true)
        assertEquals(addedTypes, parsed.filters.map { it.type })
        assertEquals(0, parsed.skipped)
        val store = InMemoryKeyValueStore()
        val eq = Equalizer(store)
        val profile = eq.importProfile("Pass filters.txt", text)!!
        assertEquals(parsed.filters.joinToString(";") { "${it.type.name}:${it.frequencyHz}:${it.gainDb}:${it.q}" },
            store.getString("equalizer.profiles.${profile.id}.filters"))
        assertEquals(profile, Equalizer(store).state.value.profile)
        assertEquals(5, Equalizer(store).state.value.chain.filters.size)
    }

    @Test fun ignoredGainAndAmbiguousBandwidthAreRejectedInsteadOfChangingTheSoundSilently() {
        for (type in addedTypes) assertFalse(EqFilter(type, 100.0, 6.0, 1.0).isSupported)
        val invalid = listOf(
            "Filter: ON BP Fc 1000 Hz Gain 6 dB Q 1",
            "Filter: ON NO Fc 1000 Hz",
            "Filter: ON AP Fc 1000 Hz",
            "Filter: ON BP Fc 1000 Hz",
            "Filter: ON HPQ Fc 1000 Hz Gain 0 dB Q 1",
        ).joinToString("\n")
        assertEquals(ParametricImport(emptyList(), 5), AutoEq.parse(invalid))
        val store = InMemoryKeyValueStore().apply {
            putString("equalizer.profiles", "invalid")
            putString("equalizer.profiles.invalid.name", "Invalid")
            putString("equalizer.profiles.invalid.filters", "LowPass:1000.0:6.0:1.0")
            putString("equalizer.profile", "invalid")
        }
        assertTrue(Equalizer(store).state.value.profiles.isEmpty())
    }

    private fun near(expected: Double, actual: Double, tolerance: Double = .01) =
        assertTrue(abs(expected - actual) <= tolerance, "Expected $expected dB, got $actual dB")
}
