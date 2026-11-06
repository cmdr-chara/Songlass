package dev.cmdrchara.songlass.core.cast

import dev.cmdrchara.songlass.core.model.Track
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class CastQueuePolicyTest {
    private val track = Track("file", "Track", "content://media/external/audio/media/1")

    private fun next(id: String, slot: Long, ledger: CastOccurrenceLedger) =
        CastQueueOccurrence(id, track, slot, ledger.eventGeneration).apply { offerAsNext() }

    @Test fun repeatedFilesConsumeTheirExactSlotsAndRetainTheEventImmediately() {
        val ledger = CastOccurrenceLedger()
        ledger.beginIntent()
        val first = next("occurrence-2", 22, ledger)
        val repeat = next("occurrence-3", 23, ledger)
        val advance = ledger.accept(first, "occurrence-1")!!
        assertEquals(22L, advance.entryId)
        assertSame(advance, ledger.latestAdvance)
        assertEquals(1L, advance.serial)
        assertNull(ledger.accept(first, "occurrence-1"))
        assertNull(ledger.accept(first, first.mediaId))
        assertEquals(23L, ledger.accept(repeat, first.mediaId)!!.entryId)
        assertEquals(2L, ledger.advanceSerial)
    }

    @Test fun aRemovedNextThatAlreadyStartedKeepsItsOriginalSlotIdentity() {
        val ledger = CastOccurrenceLedger().apply { beginIntent() }
        val removed = next("old-next", 40, ledger)
        val replacement = next("new-next", 41, ledger)
        val advance = ledger.accept(removed, "current")!!
        assertEquals(40L, advance.entryId)
        assertFalse(replacement.consumed)
        // Rebuilding the now-current native item preserves the pending controller reconciliation.
        removed.retire()
        assertSame(advance, ledger.latestAdvance)
        assertNull(ledger.accept(removed, "rebuilt-current"))
    }

    @Test fun loadsStopsAndSessionFloorsRejectOldEventsWithoutResettingSerials() {
        val ledger = CastOccurrenceLedger().apply { beginIntent(generationFloor = 70, advanceSerialFloor = 99) }
        val old = next("old-next", 10, ledger)
        assertEquals(100L, ledger.accept(old, "old-current")!!.serial)
        val stale = next("stale-next", 11, ledger)
        ledger.beginIntent()
        assertNull(ledger.latestAdvance)
        assertNull(ledger.accept(stale, "new-current"))
        val fresh = next("fresh-next", 12, ledger)
        assertEquals(101L, ledger.accept(fresh, "new-current")!!.serial)
        assertTrue(ledger.eventGeneration > 70)
    }

    @Test fun seekingRetainsOnlyTheStillLivePreparedOccurrences() {
        val ledger = CastOccurrenceLedger().apply { beginIntent() }
        val current = CastQueueOccurrence("current", track, null, ledger.eventGeneration, alreadyCurrent = true)
        val prepared = next("next", 2, ledger)
        val retired = next("removed", 3, ledger)
        ledger.beginIntent(retained = listOf(current, prepared))
        assertNull(ledger.accept(retired, current.mediaId))
        assertEquals(2L, ledger.accept(prepared, current.mediaId)!!.entryId)
        assertNull(ledger.accept(current, prepared.mediaId))
    }

    @Test fun unsubmittedOccurrencesNeverAdvanceTheQueue() {
        val ledger = CastOccurrenceLedger().apply { beginIntent() }
        val notSent = CastQueueOccurrence("prepared", track, 5, ledger.eventGeneration)
        assertNull(ledger.accept(notSent, "current"))
        assertEquals(0L, ledger.advanceSerial)
    }

    @Test fun incompleteLoadMetadataCannotCauseADuplicateAppend() {
        val load = CastQueueMutation(CastQueueMutationKind.Load, setOf("current", "next"), "current")
        assertFalse(CastQueuePolicy.acknowledged(load, listOf("current"), "current", "current", false))
        assertNull(CastQueuePolicy.nextEdit(listOf("current"), 0, "current", "next", load))
        assertTrue(CastQueuePolicy.acknowledged(load, listOf("current", "next"), "current", "current", false))
        assertNull(CastQueuePolicy.nextEdit(listOf("current", "next"), 0, "current", "next", null))
        // The receiver may already have consumed and pruned the original current item.
        assertTrue(CastQueuePolicy.acknowledged(load, listOf("next"), "next", "next", false))
    }

    @Test fun replacingNextRemovesThenAppendsOnlyAfterAcknowledgement() {
        val removal = CastQueuePolicy.nextEdit(listOf("current", "old"), 0, "current", "new", null)
        assertEquals(CastQueueEdit.Remove(1, 2, setOf("old")), removal)
        val pending = CastQueueMutation(CastQueueMutationKind.Remove, setOf("old"))
        assertFalse(CastQueuePolicy.acknowledged(pending, listOf("current", "old"), "current", "current", false))
        assertNull(CastQueuePolicy.nextEdit(listOf("current", "old"), 0, "current", "newer", pending))
        assertTrue(CastQueuePolicy.acknowledged(pending, listOf("current"), "current", "current", false))
        assertEquals(CastQueueEdit.Append("newer"), CastQueuePolicy.nextEdit(listOf("current"), 0, "current", "newer", null))
    }

    @Test fun pendingAppendIsNotSentTwiceAndChangedIntentWaitsForItsAck() {
        val pending = CastQueueMutation(CastQueueMutationKind.Append, setOf("next"))
        repeat(5) {
            assertNull(CastQueuePolicy.nextEdit(listOf("current"), 0, "current", "next", pending))
        }
        assertNull(CastQueuePolicy.nextEdit(listOf("current"), 0, "current", null, pending))
        assertTrue(CastQueuePolicy.acknowledged(pending, listOf("current", "next"), "current", "current", false))
        assertEquals(CastQueueEdit.Remove(1, 2, setOf("next")),
            CastQueuePolicy.nextEdit(listOf("current", "next"), 0, "current", null, null))
    }

    @Test fun removingTheSlotThatAlreadyStartedRequiresAReplacementNativeUid() {
        val pending = CastQueueMutation(CastQueueMutationKind.Remove, setOf("old-next"))
        assertFalse(CastQueuePolicy.acknowledged(pending, listOf("old-current", "old-next"), "old-next", "old-next", false))
        assertEquals(CastQueueEdit.RebuildCurrent,
            CastQueuePolicy.nextEdit(listOf("old-current", "old-next"), 1, "old-next", "new-next", pending))
        // Waiting for or repeating the stale removal could delete the playing incoming item.
        val replacement = CastQueueMutation(CastQueueMutationKind.Load, setOf("rebuilt", "new-next"), "rebuilt")
        assertNull(CastQueuePolicy.nextEdit(listOf("old-current", "old-next"), 1, "old-next", "new-next", replacement))
    }

    @Test fun aConsumedPrefixIsRemovedBeforePreparingAnotherItem() {
        assertEquals(CastQueueEdit.Remove(0, 1, setOf("old")),
            CastQueuePolicy.nextEdit(listOf("old", "current"), 1, "current", "next", null))
        val pending = CastQueueMutation(CastQueueMutationKind.Remove, setOf("old"))
        assertNull(CastQueuePolicy.nextEdit(listOf("old", "current"), 1, "current", "next", pending))
        assertTrue(CastQueuePolicy.acknowledged(pending, listOf("current"), "current", "current", false))
        assertEquals(CastQueueEdit.Append("next"), CastQueuePolicy.nextEdit(listOf("current"), 0, "current", "next", null))
    }

    @Test fun foreignOrIncompleteTimelinesCannotBeEditedUsingStaleIndices() {
        assertNull(CastQueuePolicy.nextEdit(emptyList(), 0, "current", "next", null))
        assertNull(CastQueuePolicy.nextEdit(listOf("foreign"), 0, "current", "next", null))
        assertNull(CastQueuePolicy.nextEdit(listOf("current"), 1, "current", "next", null))
    }

    @Test fun silentQueueRejectionTimesOutButAnAcknowledgedEditNeverFailsLate() {
        val remove = CastQueueMutation(CastQueueMutationKind.Remove, setOf("deselected"))
        assertEquals(CastQueueAcknowledgement.Waiting,
            CastQueuePolicy.acknowledgement(remove, listOf("current", "deselected"), "current", "current", false, 9_999))
        assertEquals(CastQueueAcknowledgement.TimedOut,
            CastQueuePolicy.acknowledgement(remove, listOf("current", "deselected"), "current", "current", false, 10_000))
        assertEquals(CastQueueAcknowledgement.Confirmed,
            CastQueuePolicy.acknowledgement(remove, listOf("current"), "current", "current", false, 25_000))
        val load = CastQueueMutation(CastQueueMutationKind.Load, setOf("current", "next"), "current")
        assertEquals(CastQueueAcknowledgement.Waiting,
            CastQueuePolicy.acknowledgement(load, listOf("current"), "current", "current", false, 10_000))
        assertEquals(CastQueueAcknowledgement.TimedOut,
            CastQueuePolicy.acknowledgement(load, listOf("current"), "current", "current", false, 20_000))
        assertEquals(CastQueueAcknowledgement.Confirmed,
            CastQueuePolicy.acknowledgement(load, listOf("current", "next"), "current", "current", false, 20_000))
    }
}
