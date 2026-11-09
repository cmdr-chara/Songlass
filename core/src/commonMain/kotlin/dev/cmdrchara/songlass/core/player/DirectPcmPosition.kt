package dev.cmdrchara.songlass.core.player

import kotlin.math.abs

/**
 * Maps an unchanged PCM output's frame clock to decoder timestamps. Only bytes actually
 * accepted by the output advance [writtenDurationUs], including partial nonblocking writes.
 * Call [beginBuffer] once per input buffer, not again for a partial-write retry.
 */
class DirectPcmPosition(private val format: OutputPcmFormat) {
    private var anchorUs: Long? = null
    private var writtenFrames = 0L
    private var discontinuityExpected = false

    val writtenDurationUs: Long get() = framesToUs(writtenFrames)

    /** Returns true if a timestamp change requires the renderer to reset its position anchor. */
    fun beginBuffer(presentationTimeUs: Long): Boolean {
        val anchor = anchorUs
        if (anchor == null) {
            anchorUs = presentationTimeUs.coerceAtLeast(0)
            discontinuityExpected = false
            return false
        }
        val difference = presentationTimeUs - (anchor + writtenDurationUs)
        val changed = discontinuityExpected || abs(difference) > DISCONTINUITY_THRESHOLD_US
        if (changed) anchorUs = anchor + difference
        discontinuityExpected = false
        return changed
    }

    fun bytesWritten(byteCount: Int) {
        require(byteCount >= 0 && byteCount % format.bytesPerFrame == 0)
        writtenFrames += byteCount / format.bytesPerFrame
    }

    /** Null before the first input buffer. A device clock must never run ahead of written data. */
    fun positionUs(nativePositionUs: Long): Long? = anchorUs?.let {
        (it + nativePositionUs.coerceIn(0, writtenDurationUs)).coerceAtLeast(0)
    }

    fun hasPendingData(nativePositionUs: Long): Boolean = nativePositionUs < writtenDurationUs

    fun handleDiscontinuity() { discontinuityExpected = true }

    fun reset() {
        anchorUs = null
        writtenFrames = 0
        discontinuityExpected = false
    }

    private fun framesToUs(frames: Long): Long =
        frames / format.sampleRateHz * 1_000_000 + frames % format.sampleRateHz * 1_000_000 / format.sampleRateHz

    private companion object { const val DISCONTINUITY_THRESHOLD_US = 200_000L }
}
