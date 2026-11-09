package dev.cmdrchara.songlass.playback

import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioMixerAttributes
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.annotation.RequiresApi
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import dev.cmdrchara.songlass.core.player.AudioOutputIssue
import dev.cmdrchara.songlass.core.player.AudioOutputMode
import dev.cmdrchara.songlass.core.player.AudioOutputPolicy
import dev.cmdrchara.songlass.core.player.AudioOutputStage
import dev.cmdrchara.songlass.core.player.AudioOutputStatus
import dev.cmdrchara.songlass.core.player.OutputPcmEncoding
import dev.cmdrchara.songlass.core.player.OutputPcmFormat
import dev.cmdrchara.songlass.core.player.UsbMixerProfile
import dev.cmdrchara.songlass.core.player.UsbOutputSelection
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * One application-owned USB preference, shared by all voices. This controller never treats a
 * connected USB device as the selected media route and never substitutes a different PCM format.
 * Its state describes Android's API responses and AudioTrack routing, not an acoustic or DAC test.
 *
 * Change [mode] through [setMode] while both voices are stopped, then prepare the selected track
 * again. The caller must suspend DSP, ReplayGain, speed changes, fades and overlapping voices in
 * direct modes. A strict sink also rejects non-unity gain and altered playback parameters.
 */
@androidx.annotation.OptIn(UnstableApi::class)
class UsbOutputController(context: Context) : AutoCloseable {
    private val manager = context.applicationContext.getSystemService(AudioManager::class.java)
    private val lock = Any()
    @Volatile var mode: AudioOutputMode = AudioOutputMode.Standard
        private set
    private val _status = MutableStateFlow(AudioOutputStatus())
    val status: StateFlow<AudioOutputStatus> = _status.asStateFlow()
    private var lease: UsbOutputLease? = null
    private var closed = false

    private val deviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) {
            val current = synchronized(lock) { lease } ?: return
            if (removedDevices.any { it.id == current.device.id }) {
                invalidate(current, AudioOutputIssue.DeviceDisconnected)
            }
        }
    }

    private val mixerApi: MixerApi? = if (Build.VERSION.SDK_INT >= 34) MixerApi(manager) else null

    init {
        manager.registerAudioDeviceCallback(deviceCallback, Handler(Looper.getMainLooper()))
        if (Build.VERSION.SDK_INT >= 34) {
            mixerApi?.start(context.mainExecutor) { deviceId, currentMixer ->
                val current = synchronized(lock) { lease } ?: return@start
                if (current.device.id == deviceId && current.nativeMixer != currentMixer) {
                    invalidate(current, AudioOutputIssue.MixerPreferenceLost)
                }
            }
        }
    }

    fun setMode(value: AudioOutputMode) {
        val previous = synchronized(lock) {
            check(!closed)
            if (mode == value) return
            mode = value
            lease.also { lease = null }
        }
        previous?.let(::retire)
        _status.value = waitingStatus(value)
    }

    /** Read-only capability check for the exact decoded PCM format on the current media route. */
    fun checkUsbFormat(format: OutputPcmFormat, attributes: AudioAttributes): AudioOutputIssue? {
        if (Build.VERSION.SDK_INT < 34) return AudioOutputIssue.Android14Required
        return runCatching { mixerApi!!.select(format, attributes).second }.getOrElse {
            AudioOutputIssue.MixerRequestRejected
        }
    }

    internal fun acquire(
        owner: Any,
        format: OutputPcmFormat,
        attributes: AudioAttributes,
        stopOutput: () -> Unit,
    ): UsbOutputLease {
        synchronized(lock) {
            if (closed || mode != AudioOutputMode.UsbBitPerfect) throw UsbOutputException(AudioOutputIssue.ProcessingConflict)
            lease?.let {
                if (it.owner === owner && it.format == format && it.valid) return it
                throw UsbOutputException(AudioOutputIssue.OutputBusy)
            }
            if (Build.VERSION.SDK_INT < 34) throw UsbOutputException(AudioOutputIssue.Android14Required)
            val (selection, issue) = mixerApi!!.select(format, attributes)
            if (selection == null) throw UsbOutputException(issue ?: AudioOutputIssue.MixerRequestRejected)
            if (!mixerApi.request(selection, attributes)) throw UsbOutputException(AudioOutputIssue.MixerRequestRejected)
            val next = UsbOutputLease(owner, selection.first, format, attributes, selection.second, stopOutput)
            lease = next
            _status.value = AudioOutputStatus(mode, AudioOutputStage.UsbPreferenceAccepted, format,
                next.device.productName?.toString())
            return next
        }
    }

    /** Returns false until Android reports the selected route. No audio is written before then. */
    internal fun confirmRoute(current: UsbOutputLease, routedDevice: AudioDeviceInfo?): Boolean {
        if (!current.valid) throw UsbOutputException(current.failure ?: AudioOutputIssue.MixerPreferenceLost)
        if (routedDevice == null) return false
        if (routedDevice.id != current.device.id) {
            invalidate(current, AudioOutputIssue.RouteChanged)
            throw UsbOutputException(AudioOutputIssue.RouteChanged)
        }
        synchronized(lock) {
            if (lease !== current || !current.valid) throw UsbOutputException(AudioOutputIssue.MixerPreferenceLost)
            if (_status.value.stage != AudioOutputStage.UsbRouteConfirmed) {
                _status.value = AudioOutputStatus(mode, AudioOutputStage.UsbRouteConfirmed, current.format,
                    current.device.productName?.toString())
            }
        }
        return true
    }

    internal fun invalidate(current: UsbOutputLease, issue: AudioOutputIssue) {
        val previous = synchronized(lock) {
            if (lease !== current || !current.valid) return
            current.failure = issue
            lease = null
            current.valid = false
            _status.value = AudioOutputStatus(AudioOutputMode.UsbBitPerfect, AudioOutputStage.Unavailable,
                current.format, current.device.productName?.toString(), issue)
            current
        }
        retire(previous)
    }

    internal fun release(owner: Any) {
        val previous = synchronized(lock) {
            lease?.takeIf { it.owner === owner }?.also { lease = null }
        } ?: return
        retire(previous)
        if (_status.value.stage != AudioOutputStage.Unavailable) _status.value = waitingStatus(mode)
    }

    internal fun reportPcm(outputMode: AudioOutputMode, format: OutputPcmFormat?) {
        synchronized(lock) {
            if (mode != outputMode || outputMode == AudioOutputMode.UsbBitPerfect) return
            val stage = if (outputMode == AudioOutputMode.Standard) AudioOutputStage.SystemManaged else AudioOutputStage.DirectPcm
            val current = _status.value
            if (current.mode == outputMode && current.stage == stage && current.format == format) return
            _status.value = AudioOutputStatus(outputMode, stage, format)
        }
    }

    internal fun reportFailure(outputMode: AudioOutputMode, issue: AudioOutputIssue, format: OutputPcmFormat?) {
        if (mode != outputMode) return
        val current = synchronized(lock) { lease }
        if (current != null) invalidate(current, issue)
        else _status.value = AudioOutputStatus(outputMode, AudioOutputStage.Unavailable, format, issue = issue)
    }

    private fun retire(previous: UsbOutputLease) {
        previous.valid = false
        // Stop queued audio before clearing the native preference. It must not resume on speakers.
        previous.stopOutput()
        if (Build.VERSION.SDK_INT >= 34) mixerApi?.clear(previous)
    }

    override fun close() {
        val previous = synchronized(lock) {
            if (closed) return
            closed = true
            lease.also { lease = null }
        }
        previous?.let(::retire)
        manager.unregisterAudioDeviceCallback(deviceCallback)
        if (Build.VERSION.SDK_INT >= 34) mixerApi?.close()
    }

    private fun waitingStatus(value: AudioOutputMode) = if (value == AudioOutputMode.UsbBitPerfect && Build.VERSION.SDK_INT < 34)
        AudioOutputStatus(value, AudioOutputStage.Unavailable, issue = AudioOutputIssue.Android14Required)
    else AudioOutputStatus(value,
        if (value == AudioOutputMode.Standard) AudioOutputStage.SystemManaged else AudioOutputStage.WaitingForAudio)

    /** API-34 types stay behind an API-level boundary so Android 13 can use the other modes. */
    @RequiresApi(34)
    private class MixerApi(private val manager: AudioManager) {
        private var listener: AudioManager.OnPreferredMixerAttributesChangedListener? = null

        fun select(format: OutputPcmFormat, attributes: AudioAttributes): Pair<Pair<AudioDeviceInfo, AudioMixerAttributes>?, AudioOutputIssue?> {
            val routes = manager.getAudioDevicesForAttributes(attributes.platformAudioAttributes)
            val device = routes.singleOrNull()
            val profiles = if (device != null && device.isUsbOutput()) manager.getSupportedMixerAttributes(device) else emptyList()
            val compatible = profiles.filter { it.format.canonicalPcmFormat() != null }
            val decision = AudioOutputPolicy.selectUsbProfile(format, compatible.map {
                UsbMixerProfile(requireNotNull(it.format.canonicalPcmFormat()),
                    it.mixerBehavior == AudioMixerAttributes.MIXER_BEHAVIOR_BIT_PERFECT)
            }, Build.VERSION.SDK_INT, routes.size, device?.isUsbOutput() == true)
            if (decision is UsbOutputSelection.Unavailable) return null to decision.issue
            return (requireNotNull(device) to compatible.first {
                it.mixerBehavior == AudioMixerAttributes.MIXER_BEHAVIOR_BIT_PERFECT && it.format.canonicalPcmFormat() == format
            }) to null
        }

        fun request(selection: Pair<AudioDeviceInfo, AudioMixerAttributes>, attributes: AudioAttributes): Boolean {
            val nativeAttributes = attributes.platformAudioAttributes
            val success = manager.setPreferredMixerAttributes(nativeAttributes, selection.first, selection.second)
            if (!success) return false
            if (manager.getPreferredMixerAttributes(nativeAttributes, selection.first) == selection.second) return true
            manager.clearPreferredMixerAttributes(nativeAttributes, selection.first)
            return false
        }

        fun clear(previous: UsbOutputLease) {
            runCatching {
                val attributes = previous.attributes.platformAudioAttributes
                // Do not clear a newer preference installed after this lease was invalidated.
                if (manager.getPreferredMixerAttributes(attributes, previous.device) == previous.nativeMixer) {
                    manager.clearPreferredMixerAttributes(attributes, previous.device)
                }
            }
        }

        fun start(executor: java.util.concurrent.Executor, onChanged: (Int, Any?) -> Unit) {
            val next = AudioManager.OnPreferredMixerAttributesChangedListener { _, device, mixer ->
                onChanged(device.id, mixer)
            }
            manager.addOnPreferredMixerAttributesChangedListener(executor, next)
            listener = next
        }

        fun close() {
            listener?.let(manager::removeOnPreferredMixerAttributesChangedListener)
            listener = null
        }
    }
}

internal class UsbOutputException(val issue: AudioOutputIssue) : IllegalStateException("USB audio output: $issue")

internal class UsbOutputLease(
    val owner: Any,
    val device: AudioDeviceInfo,
    val format: OutputPcmFormat,
    val attributes: AudioAttributes,
    val nativeMixer: Any,
    val stopOutput: () -> Unit,
) {
    @Volatile var valid = true
    @Volatile var failure: AudioOutputIssue? = null
}

private fun AudioDeviceInfo.isUsbOutput(): Boolean = isSink && type in setOf(
    AudioDeviceInfo.TYPE_USB_DEVICE, AudioDeviceInfo.TYPE_USB_HEADSET, AudioDeviceInfo.TYPE_USB_ACCESSORY)

private fun AudioFormat.canonicalPcmFormat(): OutputPcmFormat? {
    val expectedMask = when (channelCount) { 1 -> AudioFormat.CHANNEL_OUT_MONO; 2 -> AudioFormat.CHANNEL_OUT_STEREO; else -> return null }
    if (channelMask != expectedMask || channelIndexMask != 0 || sampleRate <= 0) return null
    val pcm = outputPcmEncoding(encoding) ?: return null
    return OutputPcmFormat(sampleRate, channelCount, pcm)
}

@androidx.annotation.OptIn(UnstableApi::class)
internal fun outputPcmEncoding(encoding: Int): OutputPcmEncoding? = when (encoding) {
    C.ENCODING_PCM_16BIT -> OutputPcmEncoding.Signed16
    C.ENCODING_PCM_24BIT -> OutputPcmEncoding.Signed24
    C.ENCODING_PCM_32BIT -> OutputPcmEncoding.Signed32
    C.ENCODING_PCM_FLOAT -> OutputPcmEncoding.Float32
    else -> null
}
