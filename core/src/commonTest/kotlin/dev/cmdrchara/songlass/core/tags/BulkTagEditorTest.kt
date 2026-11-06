package dev.cmdrchara.songlass.core.tags

import dev.cmdrchara.songlass.core.model.EditableTags
import dev.cmdrchara.songlass.core.model.FileTagEditor
import dev.cmdrchara.songlass.core.model.TagEditRequest
import dev.cmdrchara.songlass.core.model.TagEditSnapshot
import dev.cmdrchara.songlass.core.model.TagEditSourceChangedException
import dev.cmdrchara.songlass.core.model.TagEditWitness
import dev.cmdrchara.songlass.core.model.TagRecoveryInfo
import dev.cmdrchara.songlass.core.model.Track
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class BulkTagEditorTest {
    private fun track(n: Int) = Track("id-$n", "Song $n", "content://media/external/audio/media/$n",
        fileName = "$n.flac", folder = "Music/Album", durationMs = 60_000)
    private val tracks = (1..3).map(::track)
    private val patch = BulkTagPatch(mapOf(BulkTagField.Album to "New album"))

    @Test fun onlyExplicitFieldsChangeAndUnusualUneditedTagsArePreserved() {
        val original = EditableTags("Title", "Artist", "Album", "Album artist", "side A", "disc X", "unknown date")
        val edit = BulkTagPatch(mapOf(BulkTagField.Album to " New album ", BulkTagField.AlbumArtist to "")).applyTo(original)
        assertEquals(original.copy(album = "New album", albumArtist = ""), edit)
        assertTrue(edit.isValidComparedTo(original))
        assertEquals(mapOf("ALBUM" to "New album", "ALBUMARTIST" to ""), edit.changesFrom(original))
        assertFalse(BulkTagPatch(mapOf(BulkTagField.Title to " ")).applyTo(original).isValidComparedTo(original))
        assertFalse(BulkTagPatch(mapOf(BulkTagField.Date to "tomorrow")).applyTo(original).isValidComparedTo(original))
    }

    @Test fun patchDoesNotRetainTheCallersMutableFieldMap() {
        val fields = mutableMapOf(BulkTagField.Album to "Reviewed")
        val edit = BulkTagPatch(fields)
        fields[BulkTagField.Album] = "Unexpected"
        fields[BulkTagField.Title] = "Another title"
        assertEquals(EditableTags("Track", album = "Reviewed"), edit.applyTo(EditableTags("Track")))
    }

    @Test fun rejectsDuplicateUrisDuplicateIdsCueTracksAndOversizedBatches() = runTest {
        val native = FakeEditor()
        val batch = BulkTagEditor(native, this) { true }
        assertFalse(batch.prepare(emptyList()))
        assertFalse(batch.prepare(listOf(track(1), track(1).copy(id = "other"))))
        assertFalse(batch.prepare(listOf(track(1), track(2).copy(id = track(1).id))))
        assertFalse(batch.prepare(listOf(track(1).copy(clipEndMs = 10_000))))
        assertFalse(batch.prepare((1..BulkTagEditor.MAX_TRACKS + 1).map(::track)))
        assertEquals(BulkTagPhase.Idle, batch.state.value.phase)
        assertTrue(native.reads.isEmpty())
    }

    @Test fun prepareAndReviewNeverWriteAndConfirmUsesTheOriginalWitnesses() = runTest {
        val native = FakeEditor()
        val batch = BulkTagEditor(native, this) { true }
        assertTrue(batch.prepare(tracks))
        advanceUntilIdle()
        assertEquals(BulkTagPhase.Editing, batch.state.value.phase)
        assertEquals(3, batch.state.value.readyCount)
        assertTrue(native.written.isEmpty())
        assertFalse(batch.confirm())
        assertTrue(batch.review(patch))
        assertTrue(native.written.isEmpty())
        assertTrue(batch.confirm())
        assertFalse(batch.confirm())
        assertFalse(batch.reset())
        advanceUntilIdle()
        assertEquals(BulkTagPhase.Finished, batch.state.value.phase)
        assertEquals(3, batch.state.value.savedCount)
        for (request in native.written) {
            assertSame(native.snapshots[request.track.id], request.snapshot)
            assertEquals(request.original.copy(album = "New album"), request.edited)
            assertNull(request.coverUri)
        }
    }

    @Test fun invalidFieldsBlockTheEntireConfirmationAndCanBeCorrected() = runTest {
        val native = FakeEditor()
        val batch = BulkTagEditor(native, this) { true }
        batch.prepare(tracks)
        advanceUntilIdle()
        assertFalse(batch.review(BulkTagPatch(emptyMap())))
        assertTrue(batch.review(BulkTagPatch(mapOf(BulkTagField.TrackNumber to "0"))))
        assertFalse(batch.state.value.canSave)
        assertFalse(batch.confirm())
        assertTrue(native.written.isEmpty())
        assertTrue(batch.editFields())
        assertTrue(batch.review(patch))
        assertTrue(batch.confirm())
        advanceUntilIdle()
        assertEquals(3, batch.state.value.savedCount)
    }

    @Test fun unchangedFilesDoNotRequestPermissionOrRunAWrite() = runTest {
        val native = FakeEditor()
        native.tags[track(1).id] = EditableTags("First", album = "New album")
        val batch = BulkTagEditor(native, this) { true }
        batch.prepare(tracks)
        advanceUntilIdle()
        batch.review(patch)
        assertEquals(1, batch.state.value.unchangedCount)
        assertEquals(2, batch.state.value.readyCount)
        batch.confirm()
        advanceUntilIdle()
        assertEquals(listOf(track(2).id, track(3).id), native.attempts.map { it.track.id })
    }

    @Test fun aFileChangedAfterReviewIsNotRereadOrSilentlyOverwritten() = runTest {
        val native = FakeEditor()
        var current = true
        val batch = BulkTagEditor(native, this) { current || it.id != track(1).id }
        batch.prepare(tracks)
        advanceUntilIdle()
        batch.review(patch)
        current = false
        // Also change a different file behind its witness while the library identity is unchanged.
        native.tags[track(2).id] = EditableTags("Changed elsewhere")
        batch.confirm()
        advanceUntilIdle()
        assertEquals(listOf(BulkTagItemStatus.SourceChanged, BulkTagItemStatus.SourceChanged, BulkTagItemStatus.Saved),
            batch.state.value.items.map { it.status })
        assertEquals(3, native.reads.size)
        assertEquals(listOf(track(3).id), native.written.map { it.track.id })
    }

    @Test fun readFailuresAreVisibleAndOnlyReviewedReadableFilesCanBeSaved() = runTest {
        val native = FakeEditor()
        native.onRead = { if (it.id == track(2).id) error("Unsupported") }
        val batch = BulkTagEditor(native, this) { true }
        batch.prepare(tracks)
        advanceUntilIdle()
        assertEquals(BulkTagItemStatus.ReadFailed, batch.state.value.items[1].status)
        batch.review(patch)
        assertEquals(2, batch.state.value.readyCount)
        batch.confirm()
        advanceUntilIdle()
        assertEquals(listOf(track(1).id, track(3).id), native.written.map { it.track.id })
        assertEquals(BulkTagItemStatus.ReadFailed, batch.state.value.items[1].status)
    }

    @Test fun consentCoversOnlyTheFailedTrackAndDenialKeepsPriorSuccesses() = runTest {
        val native = FakeEditor()
        native.onSave = { if (it.track.id == track(2).id) throw TagWriteConsentRequiredException(it.track.uri) }
        val batch = BulkTagEditor(native, this) { true }
        batch.prepare(tracks)
        advanceUntilIdle()
        batch.review(patch)
        batch.confirm()
        advanceUntilIdle()
        // The files that did not need consent are already written, so the prompt lists exactly
        // the rejected one instead of every remaining Ready track.
        assertEquals(2, batch.state.value.savedCount)
        val permission = assertNotNull(batch.state.value.permission)
        assertEquals(listOf(track(2).uri), permission.uris)
        batch.permissionResult("stale token", BulkTagPermissionResult.Granted)
        assertEquals(BulkTagPhase.AwaitingPermission, batch.state.value.phase)
        batch.permissionResult(permission.id, BulkTagPermissionResult.Denied)
        advanceUntilIdle()
        assertEquals(listOf(BulkTagItemStatus.Saved, BulkTagItemStatus.PermissionDenied, BulkTagItemStatus.Saved),
            batch.state.value.items.map { it.status })
        assertEquals(3, native.attempts.size)
    }

    @Test fun grantedConsentRetriesOnlyTheCollectedFile() = runTest {
        val native = FakeEditor()
        var allowed = false
        native.onSave = { if (!allowed && it.track.id == track(2).id) throw TagWriteConsentRequiredException(it.track.uri) }
        val batch = BulkTagEditor(native, this) { true }
        batch.prepare(tracks)
        advanceUntilIdle()
        batch.review(patch)
        batch.confirm()
        advanceUntilIdle()
        val permission = assertNotNull(batch.state.value.permission)
        assertEquals(listOf(track(2).uri), permission.uris)
        assertEquals(2, batch.state.value.savedCount)
        allowed = true
        batch.permissionResult(permission.id, BulkTagPermissionResult.Granted)
        advanceUntilIdle()
        assertEquals(3, batch.state.value.savedCount)
        // The two files that never needed consent are not written a second time.
        assertEquals(2, native.attempts.count { it.track.id == track(2).id })
        assertEquals(1, native.attempts.count { it.track.id == track(1).id })
        assertEquals(1, native.attempts.count { it.track.id == track(3).id })
    }

    @Test fun grantedConsentResumesWithoutRewritingCompletedFilesOrLoopingPrompts() = runTest {
        val native = FakeEditor()
        var allowed = false
        native.onSave = { if (!allowed) throw TagWriteConsentRequiredException(it.track.uri) }
        val batch = BulkTagEditor(native, this) { true }
        batch.prepare(tracks)
        advanceUntilIdle()
        batch.review(patch)
        batch.confirm()
        advanceUntilIdle()
        val permission = assertNotNull(batch.state.value.permission)
        assertEquals(tracks.map { it.uri }, permission.uris)
        allowed = true
        batch.permissionResult(permission.id, BulkTagPermissionResult.Granted)
        advanceUntilIdle()
        assertEquals(3, batch.state.value.savedCount)
        assertEquals(2, native.attempts.count { it.track.id == track(1).id })
        assertTrue(batch.reset())
        allowed = false
        batch.prepare(listOf(track(2), track(3)))
        advanceUntilIdle()
        batch.review(BulkTagPatch(mapOf(BulkTagField.Album to "Second album")))
        batch.confirm()
        advanceUntilIdle()
        val next = assertNotNull(batch.state.value.permission)
        assertEquals(listOf(track(2).uri, track(3).uri), next.uris)
        batch.permissionResult(permission.id, BulkTagPermissionResult.Granted)
        assertEquals(next, batch.state.value.permission)
        batch.permissionResult(next.id, BulkTagPermissionResult.Granted)
        advanceUntilIdle()
        // The retry still failed, so these files may not prompt again.
        assertNull(batch.state.value.permission)
        assertEquals(BulkTagPhase.Finished, batch.state.value.phase)
        assertEquals(listOf(BulkTagItemStatus.PermissionDenied, BulkTagItemStatus.PermissionDenied),
            batch.state.value.items.map { it.status })
    }

    @Test fun anUnavailablePromptBlamesOnlyTheFailedTrack() = runTest {
        val native = FakeEditor()
        native.onSave = { if (it.track.id == track(2).id) throw TagWriteConsentRequiredException(it.track.uri) }
        val batch = BulkTagEditor(native, this) { true }
        batch.prepare(tracks)
        advanceUntilIdle()
        batch.review(patch)
        batch.confirm()
        advanceUntilIdle()
        val permission = assertNotNull(batch.state.value.permission)
        assertEquals(listOf(track(2).uri), permission.uris)
        batch.permissionResult(permission.id, BulkTagPermissionResult.Unavailable)
        advanceUntilIdle()
        assertEquals(listOf(BulkTagItemStatus.Saved, BulkTagItemStatus.Failed, BulkTagItemStatus.Saved),
            batch.state.value.items.map { it.status })
        assertEquals(BulkTagPhase.Finished, batch.state.value.phase)
        assertEquals(3, native.attempts.size)
    }

    @Test fun onePromptCoversExactlyTheFilesThatFailedAndNeverLoops() = runTest {
        val native = FakeEditor()
        native.onSave = { throw TagWriteConsentRequiredException(it.track.uri) }
        val batch = BulkTagEditor(native, this) { true }
        batch.prepare(tracks)
        advanceUntilIdle()
        batch.review(patch)
        batch.confirm()
        advanceUntilIdle()
        val permission = assertNotNull(batch.state.value.permission)
        assertEquals(tracks.map { it.uri }, permission.uris)
        batch.permissionResult(permission.id, BulkTagPermissionResult.Granted)
        advanceUntilIdle()
        // One initial attempt plus one granted retry per track; no track is prompted twice.
        assertNull(batch.state.value.permission)
        assertEquals(BulkTagPhase.Finished, batch.state.value.phase)
        assertTrue(batch.state.value.items.all { it.status == BulkTagItemStatus.PermissionDenied })
        assertEquals(2 * tracks.size, native.attempts.size)
    }

    @Test fun aNonConsentFailureIsReportedWithoutAWritePrompt() = runTest {
        val native = FakeEditor()
        // In common code a revoked Android read permission is an ordinary Exception. Only the
        // dedicated type is a MediaStore write-consent signal; everything else is a plain failure.
        native.onSave = { if (it.track.id == track(2).id) throw IllegalStateException("Read access was revoked") }
        val batch = BulkTagEditor(native, this) { true }
        batch.prepare(tracks)
        advanceUntilIdle()
        batch.review(patch)
        batch.confirm()
        advanceUntilIdle()
        assertNull(batch.state.value.permission)
        assertEquals(listOf(BulkTagItemStatus.Saved, BulkTagItemStatus.Failed, BulkTagItemStatus.Saved),
            batch.state.value.items.map { it.status })
        assertEquals(BulkTagPhase.Finished, batch.state.value.phase)
    }

    @Test fun stopLetsTheCurrentFileFinishAndDoesNotStartTheNextOne() = runTest {
        val native = FakeEditor()
        val finishFirst = CompletableDeferred<Unit>()
        native.onSave = { if (it.track.id == track(1).id) finishFirst.await() }
        val batch = BulkTagEditor(native, this) { true }
        batch.prepare(tracks)
        advanceUntilIdle()
        batch.review(patch)
        batch.confirm()
        runCurrent()
        batch.stop()
        assertEquals(BulkTagItemStatus.Saving, batch.state.value.items[0].status)
        finishFirst.complete(Unit)
        advanceUntilIdle()
        assertEquals(listOf(BulkTagItemStatus.Saved, BulkTagItemStatus.NotAttempted, BulkTagItemStatus.NotAttempted),
            batch.state.value.items.map { it.status })
        assertEquals(1, native.attempts.size)
    }

    @Test fun stopWhileAwaitingConsentInvalidatesTheLaterNativeResult() = runTest {
        val native = FakeEditor()
        native.onSave = { throw TagWriteConsentRequiredException(it.track.uri) }
        val batch = BulkTagEditor(native, this) { true }
        batch.prepare(tracks)
        advanceUntilIdle()
        batch.review(patch)
        batch.confirm()
        advanceUntilIdle()
        val permission = assertNotNull(batch.state.value.permission)
        batch.stop()
        batch.permissionResult(permission.id, BulkTagPermissionResult.Granted)
        advanceUntilIdle()
        assertEquals(BulkTagPhase.Finished, batch.state.value.phase)
        assertTrue(batch.state.value.items.all { it.status == BulkTagItemStatus.NotAttempted })
        // Every file was attempted once to discover which ones need consent; none was retried.
        assertEquals(3, native.attempts.size)
    }

    @Test fun unresolvedRollbackStopsTheBatchBeforeAnotherFileCanBeTouched() = runTest {
        val native = FakeEditor()
        native.onSave = {
            if (it.track.id == track(2).id) {
                native.recovery = true
                error("Write and rollback failed")
            }
        }
        val batch = BulkTagEditor(native, this) { true }
        batch.prepare(tracks)
        advanceUntilIdle()
        batch.review(patch)
        batch.confirm()
        advanceUntilIdle()
        assertTrue(batch.state.value.recoveryRequired)
        assertEquals(listOf(BulkTagItemStatus.Saved, BulkTagItemStatus.RecoveryRequired, BulkTagItemStatus.NotAttempted),
            batch.state.value.items.map { it.status })
        assertEquals(2, native.attempts.size)
    }

    @Test fun existingRecoveryPreventsEvenPreparingAnotherBatch() = runTest {
        val native = FakeEditor().apply { recovery = true }
        val batch = BulkTagEditor(native, this) { true }
        batch.prepare(tracks)
        advanceUntilIdle()
        assertTrue(batch.state.value.recoveryRequired)
        assertEquals(BulkTagPhase.Finished, batch.state.value.phase)
        assertTrue(native.reads.isEmpty())
        assertFalse(batch.review(patch))
    }

    @Test fun ordinaryVerifiedFailureReportsPartialResultsAndContinuesSafely() = runTest {
        val native = FakeEditor()
        native.onSave = { if (it.track.id == track(2).id) error("Unsupported write") }
        val batch = BulkTagEditor(native, this) { true }
        batch.prepare(tracks)
        advanceUntilIdle()
        batch.review(patch)
        batch.confirm()
        advanceUntilIdle()
        assertEquals(listOf(BulkTagItemStatus.Saved, BulkTagItemStatus.Failed, BulkTagItemStatus.Saved),
            batch.state.value.items.map { it.status })
        assertEquals(2, batch.state.value.savedCount)
    }

    private class FakeEditor : FileTagEditor {
        val tags = mutableMapOf<String, EditableTags>()
        val reads = mutableListOf<Track>()
        val snapshots = mutableMapOf<String, TagEditSnapshot>()
        val attempts = mutableListOf<TagEditRequest>()
        val written = mutableListOf<TagEditRequest>()
        var recovery = false
        var onRead: suspend (Track) -> Unit = {}
        var onSave: suspend (TagEditRequest) -> Unit = {}
        override suspend fun read(track: Track): TagEditSnapshot {
            reads += track
            onRead(track)
            val value = tags.getOrPut(track.id) { EditableTags(track.title, "Artist ${track.id}", "Old album", trackNumber = track.id.takeLast(1)) }
            return TagEditSnapshot(value, object : TagEditWitness { override val sourceKey = track.uri }).also { snapshots[track.id] = it }
        }
        override suspend fun save(request: TagEditRequest) {
            attempts += request
            if (tags[request.track.id] != request.original) throw TagEditSourceChangedException()
            onSave(request)
            tags[request.track.id] = request.edited
            written += request
        }
        override suspend fun recoveryInfo(): TagRecoveryInfo? = if (recovery) TagRecoveryInfo("recovery", 2, 100, false) else null
    }
}
