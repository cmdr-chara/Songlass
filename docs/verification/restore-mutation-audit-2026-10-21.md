# Backup restore and pending mutations — audit 2, 2026-10-21

## Status and observed defect

Implemented in an isolated checkout and integrated after the lyrics, EQ, UI and backup-picker increments. The complete project gate passed with **850 core tests / 108 suites and 36 design-system tests / 4 suites**, zero failures, errors or skipped tests; Android lint **0 errors / 19 warnings**, shared iOS Arm64 compilation and debug APK assembly passed. The actual-AppGraph JVM harness passed **29/29 cases**, preserving the previous 23 and adding six controlled restore races/failures. No Android or iOS runtime result is claimed here.

The previous `AppGraph.restoreBackup` committed replacement preferences on a worker and then reloaded observable repositories. While it was suspended, the root interface still accepted navigation and actions. A favorite callback could read the old in-memory collection, write it over the newly committed collection, and make the subsequent reload appear successful with the wrong data. The same read/modify/write boundary existed in other repositories. Showing a modal after recomposition alone would not protect a callback already queued in the earlier frame or an asynchronous document result.

## Behavior contract

`RestoreMutationGate` closes synchronous managed-data mutations on the owner thread before the first restore suspension. Songlass uses Main for the gate and ordinary repository actions. Toggle and Unit APIs reject an action while preserving their existing state; they do not throw because a restore is in progress. The ID-returning user/smart playlist create/save APIs throw a specific domain exception, only in paths whose forms already handle failed saves. Playlist additions have an explicit `accepted` result. No repository returns a fabricated created ID.

A process-local ticket binds pending operations to one restore generation and one gate owner. Starting a restore invalidates all earlier tickets, including when preparation or persistence later fails or when replacement data are equal to the current data. The form must be reopened or reviewed again. A nested restore is rejected without releasing the first restore's gate. The gate always reopens through `finally`.

This is an owner-thread boundary, not a general concurrent-store transaction or a lock that makes Main wait for disk. Background lyrics imports keep their existing suspending write mutex, shared with restore. AutoEQ's download cache and playback queue are outside the explicit backup allowlist and can continue changing. Actual persistence semantics remain those of `KeyValueStore.replace`: Android performs its existing synchronous commit on a worker, while nontransactional stores retain their existing rollback behavior. The change does not claim atomic durable writes by `NSUserDefaults` or immunity to process death.

## Restore sequence

1. Close the mutation gate, cancel reconnect auto-resume intent, suspend marker writes, and invalidate pending lyrics selections. The root progress dialog is a second layer of interaction feedback.
2. Take the existing backup and library-refresh mutexes in their fixed order. Require a complete, accessible, nonloading library without a reported scan failure. Capture the unfiltered track snapshot and access generation.
3. Take the existing lyrics-write mutex. A previously accepted lyrics import completes before replacement. Incrementing the library access generation also invalidates an older lyrics confirmation even if the restored document has equal values.
4. On `Dispatchers.Default`, validate the selected document again, compare the exact reviewed restore plan, and prepare it in an in-memory store. Only allowlisted managed values are retained in the staging store. Repository decoding and history/legacy-marker normalization use this store, never the real store.
5. Recheck readiness, access generation and track snapshot immediately before the one real replacement. Commit only managed keys; a cache, queue or other unmanaged update arriving during preparation is retained.
6. On Main, publish already-decoded immutable values. These publications perform no store reads or writes. Marker availability remains the current live index; a permission revocation is not undone by restoring records. EQ samples the latest actual output route at publication.
7. Refresh the derived visible library index before releasing readers. Reconcile EQ against the current route after success or failure using accepted in-memory values, cancel reconnect intent again, and reopen the gate in `finally`.

Preparation failure leaves the real store and all repositories unchanged. A failed real commit leaves published repositories unchanged and preserves the existing store rollback contract. Publication is serialized on the owner thread; this does not promise a single atomic emission across all independent StateFlows.

The real commit is the persistence boundary. Repository publication closures contain no decoding or store access, but the subsequent lyrics invalidation and derived-library refresh are separate operations; the latter can suspend. If an unexpected failure occurs there, the accepted replacement is already persisted and is not rolled back by this increment. The gate still reopens through `finally`. The report therefore does not equate every post-commit exception with an unchanged store. A changed reviewed plan is rejected before even reading the destination snapshot.

Staging adds map/decoded-value allocations proportional to the current managed preference snapshot and the validated backup. The incoming backup retains its existing size limits, but this report does not assert a new global bound on accumulated local preferences. Strings can be shared between maps; there is no extra audio-file copy. No benchmark percentage is claimed. The time and peak memory of a large restore remain a measurement item for native QA.

## Protected consumers

- Favorites, library pins, Home customization, settings, search history, user playlists, smart playlists, listening history and EQ share the same gate in `AppGraph`.
- A counted-play delivery carries a ticket so an already-produced Flow result cannot add pre-restore history after replacement. The counter treats restore time as not listened; no historical totals are reassigned.
- Existing marker `writesSuspended` protection covers checkpoints, completion and bookmark mutation. `reloadPreparation` captures indexes on Main, performs migration only in the staging store, and publishes without restoring old availability.
- M3U import and EQ file import have generation-scoped picker composition and explicit tickets for parsing and confirmation. A late result from the old generation cannot create a playlist or apply a curve. AutoEQ correction previews are similarly generation-bound; completing a download only populates its unmanaged cache.
- Playlist insertion/removal/name requests and bookmark editor requests retain their original ticket. Rejected stale actions display a reopen/retry message. Bookmark focus continues to require the live active destination from the preceding UI audit.
- Lyrics keeps its existing mutex and canonical selection validation. Its host and grant cleanup composition are preserved; restore does not reset the entire application composition.
- Playback pause remains available through system controls. Device route observations remain current while EQ preference writes are suspended. A failed restore still reconciles the previously accepted binding for a route that changed in the meantime.

## Root interface

The root input boundary checks the live gate for pointer and keyboard events, including the frame before the dialog appears. Navigation entry points also check the gate. During replacement, underlying root semantics are hidden and a nondismissable modal announces that application data are being restored. It uses the existing `SettingsGroup`, text and design tokens with English/Italian resources, safe drawing insets, a scrollable bounded surface, and no animation or percentage estimate.

The dialog is composed after the other root hosts, without discarding the Backup screen, lyrics import host or their pending coroutines. The existing three theme implementations provide its surfaces. Native modal ordering, accessibility focus and enlarged text still require real device verification.

## Added tests — all 14 executed in the integrated gate

| Suite | Cases | Evidence exercised |
| --- | ---: | --- |
| `RestoreMutationGateTest` | 4 | Actual managed repositories reject queued actions without write/publication; failure/nested restore and cancellation release the gate but not old tickets; real `PlaybackController` with fake decoder still pauses while marker/history writes are suspended. |
| `PreparedBackupRestoreTest` | 6 | Reproduces the favorite callback between commit and publication; preparation failure and one-shot real-store failure; changed confirmation; unmanaged updates; history normalization in the same replacement. |
| `EqualizerRestoreBoundaryTest` | 3 | File/catalog review from before a failed restore is rejected; latest output selected from prepared values; failure selects the old binding for a newly observed route without reading mixed store data. |
| `TrackMarkersPreparedReloadTest` | 1 | Both legacy marker collections normalize only in staging; final publication writes nothing and cannot restore revoked file availability. |

The failure adapter delegates individual store reads/writes explicitly so the fallback replacement and its rollback are actually exercised. No existing assertion is weakened and no new dependency is introduced.

## Integration and remaining verification

The handoff includes individual patches with baseline hashes. Shared root files are slices, especially `AppGraph.kt`, `App.kt`, `AppState.kt`, `BookmarksScreen.kt`, EQ and playlist screens. Integrate after the frozen lyrics, M3U, EQ and root UI increments; preserve the active-destination bookmark hook and all root host composition.

### Observed integration results

The gate exited 0 using the existing toolchain wrapper and external init script for generated outputs in `/tmp/songlass-build-29795b3`. All 553 build-input hashes remained identical before/after execution. Log: `evidence/env/audit2-restore-gate1.log`; frozen test XML, lint and artifact hashes: `evidence/env/audit2-restore-850-gate1/`. There was no project dependency or build-configuration change.

The actual production `AppGraph` and `SampleLibrary` were frozen and compiled against the gate's compiled core. The probe uses the existing controlled `MusicSource`, production identity registry and in-memory store with explicit fault hooks, and the core fake audio player. Only the unexercised platform AutoEQ factory has a compile stub. Worker barriers use bounded latches outside the store monitor, without sleeps, polling or blocking the owner thread.

The six new observed cases prove these integration boundaries:

1. Before the worker snapshot completes, favorites/settings/search/history/bookmark mutations are rejected without writes or publication. The actual playback controller still pauses, and exactly one restore commit follows release of the barrier.
2. After the real store commit but before repository publication, favorite callbacks cannot overwrite the committed replacement using old visible state. Both persisted and visible favorites agree after publication.
3. Cancelling the calling coroutine after commit does not abandon publication or leave the gate/marker suspension active.
4. A snapshot failure leaves persistent/visible data unchanged, releases the gate and permanently rejects the old ticket; a fresh action works.
5. A commit failure leaves favorites/settings/markers/history unchanged and releases the gate.
6. Permission loss during staging rejects the replacement before commit, preserves an independent unmanaged update and does not revive the old library's availability.

The first run passed 28/29: the new probe incorrectly expected `TrackMarkers.add` to return null while writes were suspended. Its existing nonnullable API instead throws `IllegalArgumentException`, as the preexisting marker tests already require. The probe was corrected to assert that exact existing rejection; all no-write/no-publication assertions remain. No production code or existing assertion was changed for that failure. Both run logs are retained. The second run passed **29/29** at `evidence/appgraph-jvm-2026-10-21/audit2-restore-850-attempt2/`.

- Compiled core SHA-256: `821e19c0bd402984536e4197127c5b5ba5c002bf24d7cec7ca5576ab706dbdef`.
- Production AppGraph SHA-256: `ab1edd42ab70acd3855f1ef6012335a2ff036eb190a547680982ba990707fbc8`.
- Debug APK: 53,435,157 bytes, SHA-256 `be27e0069cb1e59b5d0960e55c0cf1f35638666cf46273cc8d3fc768a86998d6`.

Source review also found that the first staging draft read the target snapshot before rejecting a changed confirmation. That was corrected before integration, with a zero-snapshot-call regression test; the original AppGraph assertion remains intact. Automatic tests prove the stated process/domain contracts, not native durability or modal behavior.

An independent final source review checked all 28 handoff files, the ten repository preparation/publication paths, pending UI tickets, the root input boundary, and the separate scan/lyrics writer locks. The 27 source/resource/test files matched the frozen handoff exactly; only this report was enriched with observed results. No additional P1/P2 defect was found in that reviewed scope. The reviewer did not run tests or claim native verification. A separate structural APK check passed ZIP CRC, contiguous DEX files, DEX headers/tables/class indices, all 39 required classes, and absence of unresolved Songlass type references. This checks packaging integrity, not Android execution.

Native checks still open: cancellation/process death during persistence; OS picker callbacks after genuine Activity recreation; root dialog layering over pending sheets; keyboard and TalkBack focus; all three styles in light/dark with large text; external pause/reconnect/route changes during restore; native store durability and measured restore latency/memory on large collections. No new emulator attempt was made for this increment.
