package dev.cmdrchara.songlass.ui

import androidx.compose.runtime.staticCompositionLocalOf
import dev.cmdrchara.songlass.core.model.Track

/**
 * Platform capability to delete the audio files behind [Track]s.
 *
 * Deletion needs a consent surface that only the host can show (MediaStore's delete request on
 * Android, a document picker elsewhere), so screens ask through this local instead of touching
 * files themselves. Null on platforms that cannot delete, which hides the affordance.
 */
fun interface TrackDeleter {
    /** Returns true when at least one file was removed and the library should be scanned again. */
    suspend fun delete(tracks: List<Track>): Boolean
}

val LocalTrackDeleter = staticCompositionLocalOf<TrackDeleter?> { null }
