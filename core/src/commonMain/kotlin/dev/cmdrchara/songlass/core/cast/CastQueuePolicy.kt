package dev.cmdrchara.songlass.core.cast

import dev.cmdrchara.songlass.core.model.Track
import dev.cmdrchara.songlass.core.player.PlayerEvent

/** An occurrence is a queue slot, even when several slots point to the same audio file. */
class CastQueueOccurrence(
    val mediaId: String,
    var track: Track,
    val entryId: Long?,
    generation: Long,
    alreadyCurrent: Boolean = false,
) {
    var generation = generation
        internal set
    var offeredAsNext = false
        private set
    var consumed = alreadyCurrent
        internal set

    fun offerAsNext() { offeredAsNext = true }
    fun retire() { consumed = true }
}

/** Retains an advance before a platform publishes incoming state, including across backend swaps. */
class CastOccurrenceLedger {
    var eventGeneration = 0L
        private set
    var advanceSerial = 0L
        private set
    var latestAdvance: PlayerEvent.AdvancedToNext? = null
        private set

    /** Only explicitly retained, still-live native occurrences remain valid after a seek. */
    fun beginIntent(
        generationFloor: Long = eventGeneration,
        advanceSerialFloor: Long = advanceSerial,
        retained: Collection<CastQueueOccurrence> = emptyList(),
    ) {
        eventGeneration = maxOf(eventGeneration, generationFloor) + 1
        advanceSerial = maxOf(advanceSerial, advanceSerialFloor)
        latestAdvance = null
        retained.forEach { it.generation = eventGeneration }
    }

    fun accept(incoming: CastQueueOccurrence, currentMediaId: String?): PlayerEvent.AdvancedToNext? {
        if (incoming.mediaId == currentMediaId || incoming.generation != eventGeneration ||
            !incoming.offeredAsNext || incoming.consumed) return null
        incoming.consumed = true
        return PlayerEvent.AdvancedToNext(eventGeneration, incoming.entryId, incoming.track, ++advanceSerial).also {
            latestAdvance = it
        }
    }
}

enum class CastQueueMutationKind { Load, Append, Remove }
enum class CastQueueAcknowledgement { Waiting, Confirmed, TimedOut }

/** A native command awaiting receiver acknowledgement; no duplicate request is sent in the meantime. */
data class CastQueueMutation(
    val kind: CastQueueMutationKind,
    val ids: Set<String>,
    val loadStartId: String? = null,
)

sealed interface CastQueueEdit {
    data class Remove(val fromIndex: Int, val toIndex: Int, val ids: Set<String>) : CastQueueEdit
    data class Append(val mediaId: String) : CastQueueEdit
    /** A queued removal raced with the receiver starting that slot; replace its now-doomed UID. */
    data object RebuildCurrent : CastQueueEdit
}

object CastQueuePolicy {
    fun acknowledgementTimeoutMs(kind: CastQueueMutationKind): Long =
        if (kind == CastQueueMutationKind.Load) 20_000 else 10_000

    fun acknowledgement(
        pending: CastQueueMutation,
        nativeIds: List<String>,
        nativeCurrentId: String?,
        logicalCurrentId: String?,
        awaitingLoad: Boolean,
        elapsedMs: Long,
    ): CastQueueAcknowledgement = when {
        acknowledged(pending, nativeIds, nativeCurrentId, logicalCurrentId, awaitingLoad) -> CastQueueAcknowledgement.Confirmed
        elapsedMs >= acknowledgementTimeoutMs(pending.kind) -> CastQueueAcknowledgement.TimedOut
        else -> CastQueueAcknowledgement.Waiting
    }

    fun acknowledged(
        pending: CastQueueMutation,
        nativeIds: List<String>,
        nativeCurrentId: String?,
        logicalCurrentId: String?,
        awaitingLoad: Boolean,
    ): Boolean = when (pending.kind) {
        // Cast can expose current metadata before the rest of the load's queue. Appending then
        // would duplicate the already-submitted next slot. A genuine advance may remove the prefix.
        CastQueueMutationKind.Load -> !awaitingLoad && nativeCurrentId == logicalCurrentId &&
            (pending.ids.all { it in nativeIds } ||
                nativeCurrentId != pending.loadStartId && nativeCurrentId in pending.ids)
        CastQueueMutationKind.Append -> pending.ids.all { it in nativeIds }
        CastQueueMutationKind.Remove -> pending.ids.none { it in nativeIds }
    }

    fun nextEdit(
        nativeIds: List<String>,
        currentIndex: Int,
        currentMediaId: String,
        desiredNextId: String?,
        pending: CastQueueMutation?,
    ): CastQueueEdit? {
        if (currentIndex !in nativeIds.indices || nativeIds[currentIndex] != currentMediaId) return null
        if (pending != null) {
            return if (pending.kind == CastQueueMutationKind.Remove && currentMediaId in pending.ids) {
                CastQueueEdit.RebuildCurrent
            } else null
        }
        if (currentIndex > 0) return CastQueueEdit.Remove(0, currentIndex, nativeIds.take(currentIndex).toSet())
        val tail = nativeIds.drop(1)
        if (tail == listOfNotNull(desiredNextId)) return null
        if (tail.isNotEmpty()) return CastQueueEdit.Remove(1, nativeIds.size, tail.toSet())
        return desiredNextId?.let { CastQueueEdit.Append(it) }
    }
}
