package dev.cmdrchara.songlass.core.playlists

import dev.cmdrchara.songlass.core.model.Track
import dev.cmdrchara.songlass.core.track
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * IMP-04 regression: the relocation fallback now indexes same-title/artist tracks by duration
 * and precomputes normalised tag forms instead of re-normalising the whole bucket per entry.
 * These fixtures pin the result set the full scan produced: which track is returned and when
 * the outcome is Conflict, Ambiguous or a path-bucket decision.
 */
class M3uRelocationIndexTest {
    private val title = "Same Song"
    private val artist = "Same Artist"

    private fun duplicate(id: String, durationMs: Long): Track =
        track(id, title = title, artist = artist, durationMs = durationMs)
            .copy(folder = "Library/$id", fileName = "$id.flac")

    /** Three decimals keep the one-millisecond tolerance of a decimal EXTINF duration. */
    private fun preciseExtinf(durationMs: Long): String =
        "#EXTINF:${durationMs / 1_000}.${(durationMs % 1_000).toString().padStart(3, '0')},$artist - $title\n"

    /** An integer EXTINF keeps its one-second tolerance. */
    private fun integerExtinf(durationSec: Int): String = "#EXTINF:$durationSec,$artist - $title\n"

    private fun resolve(extinf: String, path: String, library: List<Track>) =
        M3u.resolve(M3u.parseDetailed(extinf + path + "\n"), library)

    @Test
    fun aLargeDuplicateBucketResolvesTheSingleDurationCompatibleRelocation() {
        val library = (1..512).map { duplicate("track-$it", 100_000L + it * 1_000L) }
        val target = library[371]
        val imported = resolve(preciseExtinf(target.durationMs), "Moved/relocated.flac", library)
        assertEquals(listOf(target.id), imported.tracks.map { it.id })
        assertTrue(imported.issues.isEmpty())
    }

    @Test
    fun theInclusiveSecondToleranceIsUnchanged() {
        val exact = duplicate("exact", 100_000)
        val lower = duplicate("lower", 99_000)
        val upper = duplicate("upper", 101_000)
        val outside = duplicate("outside", 101_001)

        assertEquals(listOf(exact.id), resolve(integerExtinf(100), "Moved/one.flac", listOf(exact)).tracks.map { it.id })
        assertEquals(listOf(lower.id), resolve(integerExtinf(100), "Moved/two.flac", listOf(lower)).tracks.map { it.id })
        assertEquals(listOf(upper.id), resolve(integerExtinf(100), "Moved/three.flac", listOf(upper)).tracks.map { it.id })
        assertEquals(1, resolve(integerExtinf(100), "Moved/four.flac", listOf(outside)).count(M3uIssueKind.Conflict))
        val ambiguous = resolve(integerExtinf(100), "Moved/five.flac", listOf(lower, upper))
        assertTrue(ambiguous.tracks.isEmpty())
        assertEquals(1, ambiguous.count(M3uIssueKind.Ambiguous))
    }

    @Test
    fun decimalExtinfPrecisionStillSelectsOnlyTheExactRecording() {
        val exact = duplicate("exact", 100_000)
        val near = duplicate("near", 100_002)
        assertEquals(listOf(exact.id), resolve(preciseExtinf(100_000), "Moved/exact.flac", listOf(exact, near)).tracks.map { it.id })
        assertEquals(1, resolve(preciseExtinf(100_000), "Moved/near.flac", listOf(near)).count(M3uIssueKind.Conflict))
    }

    @Test
    fun relocationDoesNotDependOnLibraryScanOrder() {
        val first = duplicate("first", 100_000)
        val second = duplicate("second", 200_000)
        for (library in listOf(listOf(first, second), listOf(second, first))) {
            assertEquals(listOf(second.id), resolve(preciseExtinf(200_000), "Moved/scan.flac", library).tracks.map { it.id })
        }
    }

    @Test
    fun aDuplicatedApplicationIdNeverBecomesAUniqueRelocation() {
        val shared = duplicate("shared", 100_000)
        val sameIdElsewhere = track("shared", title = "Other Song", artist = "Other Artist", durationMs = 200_000)
            .copy(folder = "Elsewhere", fileName = "other.flac")
        val imported = resolve(preciseExtinf(100_000), "Moved/relocated.flac", listOf(shared, sameIdElsewhere))
        assertTrue(imported.tracks.isEmpty())
        assertEquals(1, imported.count(M3uIssueKind.Ambiguous))
    }

    @Test
    fun aPathBucketSkipsDurationConflictsButStillWeighsUnknownDurations() {
        val conflicting = track("conflicting", title = title, artist = artist, durationMs = 500_000)
            .copy(folder = "Duplicate", fileName = "same.flac")
        val target = track("target", title = title, artist = artist, durationMs = 100_000)
            .copy(folder = "Duplicate", fileName = "same.flac")
        assertEquals(
            listOf(target.id),
            resolve(integerExtinf(100), "Duplicate/same.flac", listOf(target, conflicting)).tracks.map { it.id },
        )
        assertEquals(1, resolve(integerExtinf(100), "Duplicate/same.flac", listOf(conflicting)).count(M3uIssueKind.Conflict))

        // A library track with an unknown duration cannot prove a unique recording, but it must
        // still be compared; dropping it would wrongly turn this entry into a Conflict.
        val unknown = track("unknown", title = title, artist = artist, durationMs = 0)
            .copy(folder = "Duplicate", fileName = "same.flac")
        val ambiguous = resolve(integerExtinf(100), "Duplicate/same.flac", listOf(unknown, conflicting))
        assertTrue(ambiguous.tracks.isEmpty())
        assertEquals(1, ambiguous.count(M3uIssueKind.Ambiguous))
    }

    @Test
    fun aCapSizedRelocationPlaylistKeepsEntryOrderAndDuplicateAccounting() {
        val library = (1..2_048).map { duplicate("track-$it", 100_000L + it * 1_000L) }
        val entries = (0 until M3u.MAX_ENTRIES).map { index ->
            val target = library[index % library.size]
            M3uEntry(
                path = "Moved/entry-$index.flac",
                title = title,
                artist = artist,
                displayLabel = "$artist - $title",
                durationMs = target.durationMs,
                durationToleranceMs = 1,
            )
        }
        val imported = M3u.resolve(M3uDocument(entries), library)
        assertEquals(library.map { it.id }, imported.tracks.map { it.id })
        assertEquals(M3u.MAX_ENTRIES - library.size, imported.duplicates)
        assertTrue(imported.issues.isEmpty())
    }
}
