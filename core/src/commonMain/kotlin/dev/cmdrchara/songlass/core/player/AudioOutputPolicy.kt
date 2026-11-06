package dev.cmdrchara.songlass.core.player

/** The standard path retains processing. Direct modes bypass Songlass's sound effects. */
enum class AudioOutputMode { Standard, HighResolution, UsbBitPerfect }

/** An observed decoder/sink format, never a claim about a file's original precision or the DAC. */
enum class OutputPcmEncoding(val bitsPerSample: Int, val bytesPerSample: Int) {
    Signed16(16, 2), Signed24(24, 3), Signed32(32, 4), Float32(32, 4),
}

data class OutputPcmFormat(
    val sampleRateHz: Int,
    val channelCount: Int,
    val encoding: OutputPcmEncoding,
) {
    init { require(sampleRateHz > 0 && channelCount in 1..32) }
    val bytesPerFrame: Int get() = channelCount * encoding.bytesPerSample
}

/** These stages describe software evidence. None is a physical measurement at the DAC. */
enum class AudioOutputStage {
    SystemManaged,
    WaitingForAudio,
    DirectPcm,
    UsbPreferenceAccepted,
    UsbRouteConfirmed,
    Unavailable,
}

enum class AudioOutputIssue {
    Android14Required,
    UsbNotSelected,
    AmbiguousRoute,
    UnsupportedPcm,
    UnsupportedChannelMap,
    EncoderTrimmingRequired,
    DecoderFormatChanged,
    BitPerfectUnavailable,
    UnsupportedMixerFormat,
    MixerRequestRejected,
    MixerPreferenceLost,
    RouteNotConfirmed,
    RouteChanged,
    DeviceDisconnected,
    ProcessingConflict,
    OutputInitializationFailed,
    OutputWriteFailed,
    OutputBusy,
}

data class AudioOutputStatus(
    val mode: AudioOutputMode = AudioOutputMode.Standard,
    val stage: AudioOutputStage = AudioOutputStage.SystemManaged,
    val format: OutputPcmFormat? = null,
    val deviceName: String? = null,
    val issue: AudioOutputIssue? = null,
) {
    init {
        require((stage == AudioOutputStage.Unavailable) == (issue != null))
        require(stage != AudioOutputStage.UsbRouteConfirmed || mode == AudioOutputMode.UsbBitPerfect)
    }

    /**
     * The configured PCM of a usable output path, not proof that samples reached a DAC.
     * [format] may retain an attempted or retired format for failure diagnostics.
     */
    val activePcmFormat: OutputPcmFormat?
        get() = format.takeIf {
            issue == null && (stage == AudioOutputStage.DirectPcm || stage == AudioOutputStage.UsbRouteConfirmed)
        }
}

/** A device-advertised profile. Android channel masks are validated at the platform boundary. */
data class UsbMixerProfile(val format: OutputPcmFormat, val bitPerfect: Boolean)

sealed interface UsbOutputSelection {
    data class Supported(val profile: UsbMixerProfile) : UsbOutputSelection
    data class Unavailable(val issue: AudioOutputIssue) : UsbOutputSelection
}

object AudioOutputPolicy {
    /** A lossless source may not silently lose precision or be resampled before strict output. */
    fun checkDecodedPcm(source: OutputPcmFormat?, decoded: OutputPcmFormat?): AudioOutputIssue? =
        if (source != null && source == decoded) null else AudioOutputIssue.DecoderFormatChanged

    /**
     * Select only an exact, advertised bit-perfect format on the selected USB media route.
     * Connected devices are not selected devices. Never replace an unsupported request by a
     * nearby rate, another encoding, a different channel count, or the ordinary system mixer.
     */
    fun selectUsbProfile(
        format: OutputPcmFormat,
        supported: List<UsbMixerProfile>,
        apiLevel: Int,
        selectedRouteCount: Int,
        selectedRouteIsUsb: Boolean,
    ): UsbOutputSelection {
        val issue = when {
            apiLevel < 34 -> AudioOutputIssue.Android14Required
            selectedRouteCount > 1 -> AudioOutputIssue.AmbiguousRoute
            selectedRouteCount != 1 || !selectedRouteIsUsb -> AudioOutputIssue.UsbNotSelected
            format.channelCount !in 1..2 -> AudioOutputIssue.UnsupportedPcm
            supported.none { it.bitPerfect } -> AudioOutputIssue.BitPerfectUnavailable
            else -> null
        }
        if (issue != null) return UsbOutputSelection.Unavailable(issue)
        val profile = supported.firstOrNull { it.bitPerfect && it.format == format }
            ?: return UsbOutputSelection.Unavailable(AudioOutputIssue.UnsupportedMixerFormat)
        return UsbOutputSelection.Supported(profile)
    }
}
