package dev.cmdrchara.songlass.core.player

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AudioOutputPolicyTest {
    private val pcm = OutputPcmFormat(96_000, 2, OutputPcmEncoding.Signed24)
    private val supported = listOf(UsbMixerProfile(pcm, true))

    private fun select(
        formats: List<UsbMixerProfile> = supported,
        api: Int = 34,
        routes: Int = 1,
        usb: Boolean = true,
        format: OutputPcmFormat = pcm,
    ) = AudioOutputPolicy.selectUsbProfile(format, formats, api, routes, usb)

    @Test fun `an exact native profile is accepted without converting precision or rate`() {
        assertEquals(UsbOutputSelection.Supported(supported.single()), select())
        for (encoding in OutputPcmEncoding.entries) {
            val format = pcm.copy(encoding = encoding)
            val profile = UsbMixerProfile(format, true)
            assertEquals(UsbOutputSelection.Supported(profile), select(listOf(profile), format = format))
        }
    }

    @Test fun `normal mixer support never stands in for bit perfect support`() {
        assertEquals(UsbOutputSelection.Unavailable(AudioOutputIssue.BitPerfectUnavailable), select(emptyList()))
        assertEquals(UsbOutputSelection.Unavailable(AudioOutputIssue.BitPerfectUnavailable),
            select(listOf(UsbMixerProfile(pcm, false))))
    }

    @Test fun `nearby advertised formats never silently resample or reduce source precision`() {
        for (format in listOf(
            pcm.copy(sampleRateHz = 48_000), pcm.copy(channelCount = 1),
            pcm.copy(encoding = OutputPcmEncoding.Signed16), pcm.copy(encoding = OutputPcmEncoding.Float32),
        )) {
            assertEquals(UsbOutputSelection.Unavailable(AudioOutputIssue.UnsupportedMixerFormat),
                select(listOf(UsbMixerProfile(format, true))))
        }
    }

    @Test fun `only a single selected USB route qualifies`() {
        assertEquals(UsbOutputSelection.Unavailable(AudioOutputIssue.UsbNotSelected), select(routes = 0))
        assertEquals(UsbOutputSelection.Unavailable(AudioOutputIssue.UsbNotSelected), select(usb = false))
        assertEquals(UsbOutputSelection.Unavailable(AudioOutputIssue.AmbiguousRoute), select(routes = 2))
        assertEquals(UsbOutputSelection.Unavailable(AudioOutputIssue.Android14Required), select(api = 33))
    }

    @Test fun `surround formats are rejected before a channel map could change them`() {
        assertEquals(UsbOutputSelection.Unavailable(AudioOutputIssue.UnsupportedPcm),
            select(format = pcm.copy(channelCount = 6)))
    }

    @Test fun `accepted preference and observed route are distinct from device measurements`() {
        val accepted = AudioOutputStatus(AudioOutputMode.UsbBitPerfect, AudioOutputStage.UsbPreferenceAccepted, pcm)
        val routed = accepted.copy(stage = AudioOutputStage.UsbRouteConfirmed)
        assertFalse(accepted == routed)
        assertNull(routed.issue)
        assertFailsWith<IllegalArgumentException> { AudioOutputStatus(stage = AudioOutputStage.Unavailable) }
        assertFailsWith<IllegalArgumentException> {
            AudioOutputStatus(AudioOutputMode.HighResolution, AudioOutputStage.UsbRouteConfirmed)
        }
    }

    @Test fun `strict output rejects codec truncation resampling and integer to float conversion`() {
        assertNull(AudioOutputPolicy.checkDecodedPcm(pcm, pcm))
        for (decoded in listOf(null, pcm.copy(encoding = OutputPcmEncoding.Signed16),
            pcm.copy(encoding = OutputPcmEncoding.Float32), pcm.copy(sampleRateHz = 48_000), pcm.copy(channelCount = 1))) {
            assertEquals(AudioOutputIssue.DecoderFormatChanged, AudioOutputPolicy.checkDecodedPcm(pcm, decoded))
        }
        val integer32 = pcm.copy(encoding = OutputPcmEncoding.Signed32)
        assertEquals(AudioOutputIssue.DecoderFormatChanged,
            AudioOutputPolicy.checkDecodedPcm(integer32, integer32.copy(encoding = OutputPcmEncoding.Float32)))
        assertEquals(AudioOutputIssue.DecoderFormatChanged, AudioOutputPolicy.checkDecodedPcm(null, pcm))
    }

    @Test fun `switching from HiRes to unsupported USB never presents the rejected PCM as active`() {
        val hiRes = AudioOutputStatus(AudioOutputMode.HighResolution, AudioOutputStage.DirectPcm, pcm)
        assertEquals(pcm, hiRes.activePcmFormat)
        assertNull(hiRes.copy(format = null).activePcmFormat)

        val unavailable = AudioOutputStatus(AudioOutputMode.UsbBitPerfect, AudioOutputStage.Unavailable,
            pcm, issue = AudioOutputIssue.Android14Required)
        assertEquals(pcm, unavailable.format) // Keep the attempted format for diagnostics.
        assertNull(unavailable.activePcmFormat)
    }

    @Test fun `USB PCM becomes active only after routing and disappears when the route is lost`() {
        val accepted = AudioOutputStatus(AudioOutputMode.UsbBitPerfect, AudioOutputStage.UsbPreferenceAccepted, pcm)
        assertNull(accepted.activePcmFormat)
        assertNull(accepted.copy(stage = AudioOutputStage.WaitingForAudio).activePcmFormat)
        assertNull(AudioOutputStatus(format = pcm).activePcmFormat)

        val routed = accepted.copy(stage = AudioOutputStage.UsbRouteConfirmed)
        assertEquals(pcm, routed.activePcmFormat)
        assertNull(routed.copy(format = null).activePcmFormat)
        val disconnected = routed.copy(stage = AudioOutputStage.Unavailable, issue = AudioOutputIssue.DeviceDisconnected)
        assertEquals(pcm, disconnected.format)
        assertNull(disconnected.activePcmFormat)
    }
}

class DirectPcmPositionTest {
    private val pcm = OutputPcmFormat(48_000, 2, OutputPcmEncoding.Signed24)

    @Test fun `only whole frames actually written advance a partially accepted buffer`() {
        val position = DirectPcmPosition(pcm)
        assertNull(position.positionUs(0))
        assertFalse(position.beginBuffer(2_000_000))
        position.bytesWritten(24_000 * pcm.bytesPerFrame)
        assertEquals(500_000L, position.writtenDurationUs)
        assertEquals(2_125_000L, position.positionUs(125_000))
        assertEquals(2_500_000L, position.positionUs(900_000))
        position.bytesWritten(24_000 * pcm.bytesPerFrame)
        assertEquals(1_000_000L, position.writtenDurationUs)
        assertTrue(position.hasPendingData(999_999))
        assertFalse(position.hasPendingData(1_000_000))
        assertFailsWith<IllegalArgumentException> { position.bytesWritten(1) }
    }

    @Test fun `a seek or timestamp discontinuity replaces the old media anchor`() {
        val position = DirectPcmPosition(pcm)
        position.beginBuffer(10_000_000)
        position.bytesWritten(48_000 * pcm.bytesPerFrame)
        assertFalse(position.beginBuffer(11_000_000))
        position.handleDiscontinuity()
        assertTrue(position.beginBuffer(20_000_000))
        assertEquals(20_000_000L, position.positionUs(1_000_000))
        position.reset()
        assertNull(position.positionUs(1_000_000))
        assertFalse(position.hasPendingData(0))
        position.beginBuffer(1_000_000)
        assertEquals(1_000_000L, position.positionUs(0))
    }

    @Test fun `frame conversion retains long running precision and tolerates decoder rounding`() {
        val position = DirectPcmPosition(OutputPcmFormat(44_100, 2, OutputPcmEncoding.Signed32))
        position.beginBuffer(0)
        repeat(500) { position.bytesWritten(44_100 * 8) }
        assertEquals(500_000_000L, position.writtenDurationUs)
        assertFalse(position.beginBuffer(500_000_001))
        assertEquals(0L, position.positionUs(-100))
    }
}
