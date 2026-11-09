package dev.cmdrchara.songlass.core.tags

import dev.cmdrchara.songlass.core.model.EditableTags
import dev.cmdrchara.songlass.core.model.FileTagEditor
import dev.cmdrchara.songlass.core.model.TagEditRequest
import dev.cmdrchara.songlass.core.model.TagEditSnapshot
import dev.cmdrchara.songlass.core.model.TagEditSourceChangedException
import dev.cmdrchara.songlass.core.model.Track
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class BulkTagPhase { Idle, Reading, Editing, Review, Saving, AwaitingPermission, Finished }
enum class BulkTagItemStatus {
    Pending, Reading, Ready, Unchanged, Invalid, Saving, Saved,
    ReadFailed, SourceChanged, PermissionDenied, RecoveryRequired, Failed, NotAttempted, Interrupted,
}

data class BulkTagItem(
    val track: Track,
    val status: BulkTagItemStatus = BulkTagItemStatus.Pending,
    val original: EditableTags? = null,
    val edited: EditableTags? = null,
)

/**
 * Correlates a system prompt with the exact failed track(s) it may retry. The URIs are the ones
 * the platform reported a write-consent requirement for, never the whole remaining batch.
 */
data class BulkTagPermission(val id: String, val uris: List<String>)
enum class BulkTagPermissionResult { Granted, Denied, Unavailable }

data class BulkTagState(
    val sessionId: Long = 0,
    val phase: BulkTagPhase = BulkTagPhase.Idle,
    val items: List<BulkTagItem> = emptyList(),
    val patch: BulkTagPatch? = null,
    val permission: BulkTagPermission? = null,
    val stopRequested: Boolean = false,
    val recoveryRequired: Boolean = false,
) {
    val isWorking: Boolean get() = phase == BulkTagPhase.Reading || phase == BulkTagPhase.Saving ||
        phase == BulkTagPhase.AwaitingPermission
    val readyCount: Int get() = items.count { it.status == BulkTagItemStatus.Ready }
    val savedCount: Int get() = items.count { it.status == BulkTagItemStatus.Saved }
    val unchangedCount: Int get() = items.count { it.status == BulkTagItemStatus.Unchanged }
    val canSave: Boolean get() = phase == BulkTagPhase.Review && readyCount > 0 &&
        items.none { it.status == BulkTagItemStatus.Invalid } && !recoveryRequired
}

/**
 * A process-scoped, single-owner session: call public methods on the application's owner thread.
 * Each file uses the existing native read witness, staging, verification and rollback transaction.
 * A batch is deliberately not atomic: successful files remain saved if a later file fails.
 * Write consent is requested at most once per batch and only for the files the platform actually
 * rejected with [TagWriteConsentRequiredException], never for every reviewed URI.
 * Rotation does not lose progress. A process restart never silently resumes a batch.
 */
class BulkTagEditor(
    private val editor: FileTagEditor,
    private val scope: CoroutineScope,
    private val isCurrentSelection: (Track) -> Boolean,
) {
    private val _state = MutableStateFlow(BulkTagState())
    val state: StateFlow<BulkTagState> = _state.asStateFlow()
    private val snapshots = mutableMapOf<Int, TagEditSnapshot>()
    private val requests = mutableMapOf<Int, TagEditRequest>()
    private val ownerId = Random.nextLong().toString(16)
    private var permissionSerial = 0L
    // Tracks whose save the platform refused with a write-consent signal during this pass. They
    // stay Ready but are skipped until one prompt can cover exactly the files that failed.
    private val consentPending = mutableSetOf<String>()
    // Tracks already included in a consent prompt. A retry that fails again is a denied result,
    // so one batch can never loop on the same system dialog. Process death discards both sets.
    private val consentRequested = mutableSetOf<String>()

    /** Bounds both expensive full-file witnesses and the consent prompt of one batch. */
    fun prepare(tracks: List<Track>): Boolean {
        if (_state.value.phase != BulkTagPhase.Idle || !validSelection(tracks)) return false
        snapshots.clear()
        requests.clear()
        consentPending.clear()
        consentRequested.clear()
        _state.value = BulkTagState(sessionId = _state.value.sessionId + 1,
            phase = BulkTagPhase.Reading, items = tracks.map { BulkTagItem(it) })
        scope.launch {
            try {
                if (hasRecovery()) {
                    finishForRecovery()
                    return@launch
                }
                for (index in _state.value.items.indices) {
                    currentCoroutineContext().ensureActive()
                    if (_state.value.stopRequested) break
                    val track = _state.value.items[index].track
                    updateItem(index) { it.copy(status = BulkTagItemStatus.Reading) }
                    try {
                        if (!isCurrentSelection(track)) throw TagEditSourceChangedException()
                        val snapshot = editor.read(track)
                        if (!isCurrentSelection(track)) throw TagEditSourceChangedException()
                        snapshots[index] = snapshot
                        updateItem(index) { it.copy(status = BulkTagItemStatus.Ready, original = snapshot.tags) }
                    } catch (cancelled: CancellationException) { throw cancelled }
                    catch (_: TagEditSourceChangedException) {
                        updateItem(index) { it.copy(status = BulkTagItemStatus.SourceChanged) }
                        if (hasRecovery()) { finishForRecovery(index); return@launch }
                    } catch (_: TagRecoveryRequiredException) {
                        finishForRecovery(index)
                        return@launch
                    } catch (_: Exception) {
                        updateItem(index) { it.copy(status = BulkTagItemStatus.ReadFailed) }
                        if (hasRecovery()) {
                            finishForRecovery(index)
                            return@launch
                        }
                    }
                }
                val current = _state.value
                _state.value = current.copy(
                    phase = if (current.stopRequested || current.readyCount == 0) BulkTagPhase.Finished else BulkTagPhase.Editing,
                    items = current.items.map { if (it.status == BulkTagItemStatus.Pending) it.copy(status = BulkTagItemStatus.NotAttempted) else it },
                )
            } catch (cancelled: CancellationException) {
                finishStopped(interrupted = true)
                throw cancelled
            }
        }
        return true
    }

    /** Retains the explicit field draft across page/activity recreation. Does not write. */
    fun setFields(patch: BulkTagPatch): Boolean {
        if (_state.value.phase != BulkTagPhase.Editing) return false
        _state.value = _state.value.copy(patch = BulkTagPatch(patch.values))
        return true
    }

    /** Builds every exact write request before displaying the final review. Does not write. */
    fun review(patch: BulkTagPatch): Boolean {
        val current = _state.value
        if (current.phase != BulkTagPhase.Editing || patch.isEmpty || current.readyCount == 0) return false
        val accepted = BulkTagPatch(patch.values)
        requests.clear()
        val items = current.items.mapIndexed { index, item ->
            val snapshot = snapshots[index] ?: return@mapIndexed item
            val edited = accepted.applyTo(snapshot.tags)
            val status = when {
                !edited.isValidComparedTo(snapshot.tags) -> BulkTagItemStatus.Invalid
                edited.changesFrom(snapshot.tags).isEmpty() -> BulkTagItemStatus.Unchanged
                else -> BulkTagItemStatus.Ready
            }
            if (status == BulkTagItemStatus.Ready) requests[index] = TagEditRequest(item.track, snapshot, edited)
            item.copy(status = status, edited = edited)
        }
        _state.value = current.copy(phase = BulkTagPhase.Review, items = items, patch = accepted)
        return true
    }

    fun editFields(): Boolean {
        val current = _state.value
        if (current.phase != BulkTagPhase.Review) return false
        requests.clear()
        _state.value = current.copy(phase = BulkTagPhase.Editing, items = current.items.mapIndexed { index, item ->
            if (index in snapshots) item.copy(status = BulkTagItemStatus.Ready, edited = null) else item
        })
        return true
    }

    fun confirm(): Boolean {
        if (!_state.value.canSave) return false
        _state.value = _state.value.copy(phase = BulkTagPhase.Saving, stopRequested = false)
        launchSaving()
        return true
    }

    /** Stops after the current native transaction, whose rollback must never be cancelled. */
    fun stop() {
        val current = _state.value
        if (!current.isWorking) return
        _state.value = current.copy(stopRequested = true)
        if (current.phase == BulkTagPhase.AwaitingPermission) finishStopped()
    }

    /** Stale native callbacks cannot authorize another batch, even after process recreation. */
    fun permissionResult(id: String, result: BulkTagPermissionResult) {
        val current = _state.value
        val permission = current.permission ?: return
        if (current.phase != BulkTagPhase.AwaitingPermission || permission.id != id) return
        if (result == BulkTagPermissionResult.Granted) {
            if (current.stopRequested) { finishStopped(); return }
            _state.value = current.copy(phase = BulkTagPhase.Saving, permission = null)
            launchSaving()
            return
        }
        // Denial/unavailability only blames the files the platform actually rejected. Anything
        // that was never attempted stays explicitly NotAttempted instead of inheriting a failure
        // it may not even have.
        val failed = if (result == BulkTagPermissionResult.Denied) BulkTagItemStatus.PermissionDenied else BulkTagItemStatus.Failed
        consentPending.clear()
        _state.value = current.copy(phase = BulkTagPhase.Finished, permission = null,
            items = current.items.map { item ->
                when {
                    item.status == BulkTagItemStatus.Ready && item.track.uri in permission.uris -> item.copy(status = failed)
                    item.status == BulkTagItemStatus.Ready -> item.copy(status = BulkTagItemStatus.NotAttempted)
                    else -> item
                }
            })
    }

    fun reset(): Boolean {
        if (_state.value.isWorking) return false
        snapshots.clear()
        requests.clear()
        consentPending.clear()
        consentRequested.clear()
        _state.value = BulkTagState(sessionId = _state.value.sessionId + 1)
        return true
    }

    private fun launchSaving() {
        scope.launch {
            try {
                while (true) {
                    currentCoroutineContext().ensureActive()
                    if (_state.value.stopRequested) { finishStopped(); return@launch }
                    // Files that already reported a consent requirement wait for one prompt, so
                    // the batch keeps writing everything that does not need one.
                    val index = _state.value.items.indexOfFirst {
                        it.status == BulkTagItemStatus.Ready && it.track.id !in consentPending
                    }
                    if (index < 0) {
                        if (_state.value.stopRequested) finishStopped() else promptForPendingConsent()
                        return@launch
                    }
                    val request = requests[index]
                    if (request == null) {
                        updateItem(index) { it.copy(status = BulkTagItemStatus.Failed) }
                        continue
                    }
                    updateItem(index) { it.copy(status = BulkTagItemStatus.Saving) }
                    try {
                        if (!isCurrentSelection(request.track)) throw TagEditSourceChangedException()
                        editor.save(request)
                        updateItem(index) { it.copy(status = BulkTagItemStatus.Saved) }
                    } catch (cancelled: CancellationException) { throw cancelled }
                    catch (_: TagEditSourceChangedException) {
                        updateItem(index) { it.copy(status = BulkTagItemStatus.SourceChanged) }
                        if (hasRecovery()) { finishForRecovery(index); return@launch }
                    } catch (_: TagRecoveryRequiredException) {
                        finishForRecovery(index)
                        return@launch
                    } catch (failure: Exception) {
                        // A native failure may carry an unresolved rollback as a suppressed
                        // exception. Inspect the durable journal before attempting another file.
                        if (hasRecovery()) { finishForRecovery(index); return@launch }
                        // Only a dedicated platform signal is a MediaStore write-consent failure.
                        // Any other failure (including a plain SecurityException from a revoked
                        // read or a provider query) stays an ordinary per-file failure.
                        if (failure is TagWriteConsentRequiredException) {
                            if (_state.value.stopRequested) { finishStopped(); return@launch }
                            if (!consentRequested.add(request.track.id)) {
                                // This file already consumed its one prompt; never loop a dialog.
                                updateItem(index) { it.copy(status = BulkTagItemStatus.PermissionDenied) }
                            } else {
                                updateItem(index) { it.copy(status = BulkTagItemStatus.Ready) }
                                consentPending += request.track.id
                            }
                        } else updateItem(index) { it.copy(status = BulkTagItemStatus.Failed) }
                    }
                }
            } catch (cancelled: CancellationException) {
                // The process owns this scope. Never automatically retry a cancelled transaction.
                finishStopped(interrupted = true)
                throw cancelled
            }
        }
    }

    /**
     * One prompt for exactly the files the platform rejected, in batch order. Asking for every
     * reviewed URI instead would widen the system grant to files that may not need it.
     */
    private fun promptForPendingConsent() {
        val current = _state.value
        if (current.stopRequested) { finishStopped(); return }
        val uris = current.items.filter { it.status == BulkTagItemStatus.Ready && it.track.id in consentPending }
            .map { it.track.uri }
        consentPending.clear()
        if (uris.isEmpty()) {
            _state.value = current.copy(phase = BulkTagPhase.Finished, permission = null)
            return
        }
        _state.value = current.copy(phase = BulkTagPhase.AwaitingPermission,
            permission = BulkTagPermission("$ownerId:${++permissionSerial}", uris))
    }

    private suspend fun hasRecovery(): Boolean = try { editor.recoveryInfo() != null }
    catch (cancelled: CancellationException) { throw cancelled }
    catch (_: Exception) { true }

    private fun finishForRecovery(index: Int? = null) {
        if (index != null) updateItem(index) { it.copy(status = BulkTagItemStatus.RecoveryRequired) }
        _state.value = _state.value.copy(recoveryRequired = true)
        finishStopped()
    }

    private fun finishStopped(interrupted: Boolean = false) {
        consentPending.clear()
        _state.value = _state.value.copy(phase = BulkTagPhase.Finished, permission = null,
            items = _state.value.items.map {
                when {
                    interrupted && it.status == BulkTagItemStatus.Saving -> it.copy(status = BulkTagItemStatus.Interrupted)
                    it.status in listOf(BulkTagItemStatus.Pending, BulkTagItemStatus.Reading,
                        BulkTagItemStatus.Ready, BulkTagItemStatus.Saving) -> it.copy(status = BulkTagItemStatus.NotAttempted)
                    else -> it
                }
            })
    }

    private inline fun updateItem(index: Int, change: (BulkTagItem) -> BulkTagItem) {
        _state.value = _state.value.copy(items = _state.value.items.mapIndexed { i, item -> if (i == index) change(item) else item })
    }

    companion object {
        const val MAX_TRACKS = 100

        fun validSelection(tracks: List<Track>): Boolean = tracks.size in 1..MAX_TRACKS &&
            tracks.none { it.isCueTrack || it.id.isBlank() || it.uri.isBlank() } &&
            tracks.map { it.id }.toSet().size == tracks.size && tracks.map { it.uri }.toSet().size == tracks.size
    }
}
