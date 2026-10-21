# Backup export request ownership — 2026-10-21

## Status and integration

Second-phase product audit, prepared in an isolated checkout and integrated after the M3U,
lyrics, UI and EQ increments. Independent source review found no new P1/P2 blocker in this
bounded change. The full integration gate passed with **836 core tests / 104 suites and 36
design-system tests / 4 suites**, zero failures, errors or skipped tests; Android lint **0
errors / 19 warnings**, shared iOS Arm64 compilation and debug APK assembly passed.

The shared one-shot payload is now `core/storage/DocumentExportRequest`, used by both Android
exporters. Its four existing causal tests were moved without changing any condition or
assertion; an exact text comparison verified the rename, and all four ran in the full gate.
The small `BackupScreen` integration slice preserves the newer lyrics preview fields. No
Android registry/provider interaction has been executed in this environment.

## Confirmed defect

The previous Android backup exporter registered a restorable activity-result key while keeping
the archive in a separate mutable `remember` variable. A new request could replace that variable
before an old result arrived. The callback then used the new archive with the old destination.
Its missing-payload branch only handled the case where no subsequent request supplied content.

This is an Activity/process recreation or overlapping-request boundary. The manifest handles
ordinary orientation changes itself, so a simple rotation is not a demonstrated trigger.
The sequence is supported by source ownership and the resolved Activity Result API; it has
not been reproduced on a device in this environment.

## Resulting behavior

Each launch registers a new UUID and captures only its own immutable archive. A callback
claims that archive once. Cancelling or disposing its UI registration invalidates an unclaimed
payload and unregisters the callback. A recreated screen never registers the old UUID with
new content, and an inactive/duplicate result cannot open or delete a destination document.
Only a small unfinished-request token enters saved UI state; backup text does not.

A restored unfinished token reports an explicit English/Italian `Interrupted` outcome. It
asks the user to inspect the previous destination and retry explicitly. The old document may
be empty, incomplete or already saved; the UI does not assert a specific provider outcome.
This applies when the screen's saved token is restored; it is not a guarantee that application
navigation immediately reopens the backup screen after process recreation.

Once a live request accepts a destination, its write is intentionally non-cancellable with
respect to screen disposal, preserving the existing backup contract. The coroutine starts
with that ownership, including disposal before it is dispatched. The provider write, flush,
close and best-effort failed-document cleanup run on IO. A success/failure callback is delivered
only while its original registration owner is still active. This does not make filesystem or
provider writes transactional, and it cannot survive termination of the application process.

No backup format, restored data, audio files, signing settings or project dependencies change.
The import picker and backup preview/confirmation comparison retain their existing contracts.

## Verification and remaining native checks

The reused four core policy tests cover a duplicate result, A disposal followed by B and a
late A result, cancellation isolation, and explicit retry after provider failure. The rename
patch retains them. They exercise the real payload primitive, not Android registry delivery.

Observed gate log: `evidence/env/audit2-backup-picker-gate1.log`; frozen XML/lint/hash results:
`evidence/env/audit2-backup-picker-836-final/`. All 544 tracked/new build inputs had identical
hashes before and after the gate (`audit2-backup-picker-gate1-sources.json`). The existing
environment wrapper and external output-directory init script were used; no project dependency
or build configuration changed.

The resulting debug APK is 53,396,366 bytes, SHA-256
`956080e633e9ef57362be44a81445255c43ff181a989459cde87ddd355c3337d`.
The independent structural checker passed all 403 ZIP CRCs, 23 consecutive DEX files, internal
DEX checksums/tables, 26,356 unique class definitions and all 35 required classes. The required
class inventory was explicitly updated from the removed playlist-specific helper to the new
storage helper. Evidence: `evidence/apk-integrity-audit-2026-10-21/gate836-backup-integrity.json`.
This is artifact verification, not an Android execution result.

Still open on Android:

- Real Activity/process recreation with a picker pending and delayed result delivery.
- New request B after interruption of A; no A result may use B content or delete B's document.
- Provider cancellation, null output stream, write/flush/close failure and duplicate callback.
- Screen disposal before and during an accepted write; the original write attempts to finish,
  and its result must not change a later screen's notice.
- Interrupted notice in all three styles, large text and a screen reader.

The official [Activity Result guide](https://developer.android.com/training/basics/intents/result)
documents recreation between launch and callback. This implementation intentionally abandons
an unclaimed request whose private payload is no longer available, instead of restoring a key
with unrelated content. API inspection used the already resolved Activity 1.13.0 classes.
