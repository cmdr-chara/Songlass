# Ordinary Home and equalizer persistence audit — 2026-10-21

## Scope and status

Integrated gate passed with **879 core tests / 114 suites and 36 design-system tests /
4 suites**, zero failures, errors or skipped tests; Android lint **0 errors /19 warnings**,
shared iOS Arm64 compilation and debug APK assembly passed. The 13 new causal tests ran.
This result does not establish native disk durability or UI behavior.

This is the bounded follow-up to the product audit's two ordinary multi-key persistence
findings. The isolated source snapshot was copied from local `93c008c0e5080a4f5afe14763940deac1f28a14b`
with the accepted restore implementation present. The source inventory records 626 files;
no build outputs, private references, test media or tool caches were copied.

Implementation and source review are complete in the isolated checkout. **Thirteen new core
tests are written, not executed by this writer.** The parent owns the integrated core/lint/iOS
and APK gates. No native UI, process-death or physical-device result is claimed here.

## Observed defects

`HomeCustomization.save` wrote the order, hidden sections and shortcuts independently. An
exception after one write left the old `StateFlow` layout displayed while part of a new layout
was already in storage. Reset could likewise remove only part of a customization.

`Equalizer` had the same boundary in its ordinary curve/output/profile actions. In particular:

- AutoEQ application could save the profile and profile index before failing to save the
  selected correction or output binding.
- Deleting a correction could change its index or remove its fields while manual/output
  references and visible state still described the old correction.
- Removing an output binding could delete its name before updating the binding index, making
  that binding disappear on the next load despite remaining visible in the current state.
- Updating a binding could store only part of its enabled/gains/correction tuple.
- A disabled EQ band gesture and a non-flat preset selection each called two public mutations,
  allowing one part of the same gesture to be accepted before the second failed.

The asynchronous file-import confirmation already used a related-key batch and a revision
check. Its prepare/confirm result contract and existing tests have been preserved.

## Behavior after the change

`KeyValueStore.updateStrings(removing, writing)` expresses an ordinary preference batch that
can also remove old values. Keys present in both collections take their written value.
`putStrings` delegates to this ordinary path so its existing callers keep the same behavior.

Android builds one `SharedPreferences.Editor` and invokes `apply()` once for the entire batch.
It does not synchronously `commit()` from these UI actions. The explicit backup replacement
path remains separate and unchanged. The default batch retains `replace`'s rollback behavior;
the existing iOS override holds its shared recursive lock for that entire fallback. The
in-memory implementation already prepares a replacement map and needs no new implementation.

Home prepares its three related choices, then accepts the complete batch before publishing
one normalized layout. Default order, no hidden sections and no shortcuts remain **absent
keys**. Existing backup keys, separators and interpretation of missing values are unchanged.

Each ordinary EQ action prepares all of its profile/index/curve/output values and removals
before calling the batch once. It publishes the new immutable state only after that call
returns. Clearing an active binding selects the already accepted manual fallback in memory;
no fallible preference read follows a successful write. Device route selection uses the same
accepted in-memory manual fallback. Prepared restore publication still selects the latest
observed route against the prepared replacement, and route observations during restore remain
device facts without preference writes.

`setGain` and `applyPreset` accept an optional `enable` flag, defaulting to `false` for existing
callers. The screen uses it to combine audible activation and the requested curve change in
one batch. Selecting Flat retains the previous enable semantics.

Home customization and EQ show a local, dismissible error through the existing `InfoSheet`
design primitive. AutoEQ keeps the preview and Apply action available, with a storage failure
message distinct from the existing output/ticket rejection message. Navigation after an
accepted AutoEQ change is outside the storage-error catch. Cancellation is rethrown explicitly.
The strings are present in both English and Italian; no per-theme branches or dependencies
were added.

The restore mutation gate, asynchronous review tickets, headphone correction format, manual
fallback, saved binding semantics and DSP calculations are preserved. There is no automatic
retry, background write queue or tick-driven persistence.

## Verification prepared

| New test file | Tests | Causal coverage |
| --- | ---: | --- |
| `PreferenceBatchTest.kt` | 2 | A mixed removal/write fails after two changed values, restores touched keys, preserves unrelated data and retries; existing `putStrings` reaches the ordinary native hook without synchronous replacement. |
| `HomeCustomizationPersistenceTest.kt` | 3 | Section order/visibility and shortcut add/remove/reorder, full reset after two removals, both partial resets; failure leaves store, state and a new repository consistent; retry preserves default-key absence. |
| `EqualizerOrdinaryPersistenceTest.kt` | 8 | Combined enable+band/preset gestures, manual and bound AutoEQ application, profile deletion, active binding removal, saved binding overwrite, bound-curve edits, accepted route/toggle behavior without subsequent reads. |

The shared fault fixture explicitly implements `KeyValueStore`, so the default batch cannot
be bypassed by interface delegation to another store. It throws once **after one to three
actual stored values change**. Tests assert the complete saved map and visible state remain
the previous values after rollback, recreate the actual repository from that map, and retry
the same action. Observers inside individual writes also assert that no new repository state
is published before the batch finishes.

Static checks for this handoff: bilingual XML parsing and resource-name parity; unchanged
baseline hashes of all seven modified production files against the parent checkout at handoff;
patch applicability and whitespace review. The test and build gates passed after parent
integration as detailed below. Existing tests have not been changed or weakened.

## Limits and native checks still open

- Android `apply()` publishes preferences in memory and schedules persistence; success does
  not prove a disk flush and does not report a later disk-write failure to the UI. Forced
  process death, disk-full behavior and device-specific storage failure remain native checks.
- NSUserDefaults has no disk transaction. Its shared lock serializes in-process store access;
  it does not establish crash-atomic durability. If a non-native store continues failing during
  rollback, restoration is best effort. The tests prove the one-shot failure contract only.
- The new code keeps the existing owner-thread repository contract. It does not make arbitrary
  concurrent repository mutations thread-safe or change the restore coordinator's guarantees.
- Error sheets, retry interactions and large-text/accessibility behavior require native
  verification in Liquid Glass, Material Glass and Miuix, in both appearances. No screenshot
  or runtime result was generated for this increment.
- No performance percentage is claimed. Ordinary interactions now allocate a small complete
  change map; work remains proportional to the existing configured output list, without new
  polling or writes during playback ticks.

Exact baseline/after hashes and individual integration patches are recorded in the accompanying
handoff manifest. Root documentation and the roadmap are intentionally left to the parent.

## Observed integrated results

The coordinator applied all 13 frozen handoff files against their exact baseline hashes.
The only source adjustment was removal of the unnecessary `reviewed?.ticket` safe call in
AutoEQ, already reported by the compiler on the preceding gates; compilation confirmed the
nonnull smart cast. Core implementation and all 13 new tests match the handoff.

The complete project gate plus design-system tests and debug assembly exited 0. All **566
build-input hashes** matched before and after; generated outputs stayed in the external
`/tmp/songlass-build-29795b3` directory. No project build/dependency setting changed.
Log: `evidence/env/audit2-persistence-gate1.log`; frozen XML, lint and hashes:
`evidence/env/audit2-persistence-879-gate1/`.

- **879 core /114 suites +36 design-system /4 suites**, zero failures/errors/skipped.
- Lint **0 errors /19 warnings**, shared iOS Arm64 compilation and debug APK passed.
- Compiled core SHA-256: `a2897cc8579a77e1af91def874e0c0ab8340dbf3c36f4a912244b0f767744c29`.
- Debug APK SHA-256: `45f562b5cc5c0680edc76f92e8490cf30314a4b3a1bc4def8504941d10be231b`.
- Structural APK check passed ZIP CRC, contiguous DEX files, headers/tables/class indices,
  all 42 required classes and no unresolved Songlass type reference.

The actual-AppGraph JVM harness was repeated against that exact compiled core and passed
**29/29** cases unchanged. It covers scan/identity/permission boundaries, retained displays,
lyrics/backup lock ordering, late managed mutations, caller cancellation and restore failures.
Production AppGraph SHA-256 remains
`ab1edd42ab70acd3855f1ef6012335a2ff036eb190a547680982ba990707fbc8`;
results are frozen in `evidence/appgraph-jvm-2026-10-21/audit2-persistence-879/`.
The harness uses the documented controlled source, store fault hooks and fake decoder;
it is an integration test of production orchestration, not native Android playback.

Independent review checked all 13 frozen file hashes and four patch hashes, ordinary/native
batch dispatch, every mutating EQ action, Home defaults, fault-fixture dispatch and the local
UI recovery paths. It found no additional P1/P2 defect in that scope. The only integrated
differences from the handoff were the compiler-proven safe-call cleanup and this evidence
update. That reviewer performed source review only, without claiming tests or native execution.

The tested failures happen after real changes in the fallback store; they do not simulate
Android's asynchronous disk writer or claim that it reports late I/O failures to the UI.
The native checklist and best-effort rollback limits above remain unchanged.
