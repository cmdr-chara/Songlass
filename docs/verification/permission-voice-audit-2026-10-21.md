# Music permission recovery and voice entry — 2026-10-21

## Status

Integrated project gate passed: **866 core tests / 111 suites and 36 design-system tests /
4 suites**, zero failures, errors or skipped tests; Android lint **0 errors / 19 warnings**,
shared iOS Arm64 compilation and debug APK assembly passed. All four new policy tests ran.
Android permission/assistant/Activity flows remain unexecuted; no native result is claimed.

Second-phase product audit from coordinator checkpoint
`6a890523cf9016e3b4012bce344992d7fb6d84f3`, implemented in an isolated checkout.
Four core policy tests were added. At handoff they have **not been executed** by this writer;
no Gradle task, emulator, permission dialog or voice assistant flow ran for this increment.
Static review and XML validation do not replace those native checks.

## Permission recovery

The only previous access action always launched `READ_MEDIA_AUDIO`. Android can stop showing
that system dialog after repeated denial, leaving the action without a useful recovery path.
The [official runtime-permission guide](https://developer.android.com/training/permissions/requesting)
documents this behavior and requires checking current permission instead of assuming it.

The platform action now samples permission and `shouldShowRequestPermissionRationale` on each
explicit tap. A fresh installation uses the normal permission request. When rationale is true,
the existing music-access explanation and normal request remain available. If this installation
has already launched a request but rationale is false, a system dialog offers three explicit
choices: request again, open Songlass app settings, or cancel. Settings never opens automatically.

That combination is not treated as proof of permanent denial: auto-reset, revocation and
platform differences can produce similar observations. Retry remains a real action. No
permanent-denial flag is stored. The one request-history value lives in a separate
`songlass.permissions` preference file, outside the application backup/export store; the
existing cloud/device-transfer exclusions cover all preference files. A reinstall begins
without that history. Failed launches do not mark a request as accepted by the platform.

Returning from Settings resamples actual access in `MainActivity.onResume`; the permission
result callback also refreshes immediately. The existing access StateFlow drives the library
scan and availability checks. Launch failures offer a localized message; dialog dismissal and
Activity destruction release the dialog. The system dialog is a platform-permission recovery
surface, so it does not add per-style branches to the shared product screens.

`PermissionRecoveryTest` contains four sequence tests: first denial/rationale followed by
suppression and recreation; permission auto-reset after a grant without persisting a denial;
fresh reinstall state; and inspection/failed launch without recording an attempt. These passed in the integrated gate and prove
policy/storage behavior, not the Android permission API or system dialog.

## Voice playback entry

`MainActivity.handleVoiceRequest` previously treated an empty visible library as the signal
to scan, then played from whatever snapshot was present. This disagreed with the repaired
Media3 browser entry: a failed scan can leave a displayed snapshot, and a successfully filtered
empty library is a valid result. Two cold voice queries could also resume out of order.

The voice entry now uses the same `awaitBrowsableLibrary` contract as the service. A lifecycle
job is cancelled when a newer voice query arrives. It registers a new core transport intent with
`beginAsyncPlaybackRequest()` before waiting, checks cancellation and rejects playback if a
later pending voice/remote request or UI/external transport command changed that revision. Resolution occurs against the current filtered browse
tree only after the scan and restore-readiness checks succeed. An unavailable snapshot logs a
generic recoverable message without logging the voice query; cancellation is propagated.

The initial launch query is handled only when `savedInstanceState == null`. A true Activity
or process recreation must not replay that original query after the user has paused, sought
or selected other music. Fresh queries delivered through `onNewIntent` still run normally.
This deliberately avoids re-executing a possibly completed intent after recreation; a query
interrupted before completion can be issued again explicitly. Ordinary configuration changes
handled by the manifest are a different lifecycle path.

This reuses the process-owned scan and core revision already tested in the transport increment.
Those existing tests do not establish that the new Activity entry has run on Android.

## Integration and remaining checks

This increment changes only MainActivity's permission/voice/lifecycle hooks and adds the
platform helper, core policy/tests, dedicated Android English/Italian strings and this report.
It does not modify App.kt, LibraryScreens, the lyrics import host or the smart editor.
No dependency, SDK version or manifest permission changes.

Coordinator gate: core tests, Android lint, shared iOS Arm64 compilation and debug APK assembly.
Native checks still required:

- Fresh grant, first denial, repeated denial, cancellation, auto-reset and manual revocation.
- Explicit retry from the recovery dialog, Settings grant, return from Settings and reinstall.
- Large text, TalkBack, dark/light system dialog and multi-window pause/resume.
- Voice queries A/B during a cold or in-flight scan, cancellation on Activity destruction,
  manual pause/play while waiting, scan failure, no access and a valid fully filtered library.
- Android assistant/MediaStore intent delivery on a real device, including no matching result.
- True Activity/process recreation after a completed voice request and a later pause/seek;
  the original query must not replay, while a new `onNewIntent` query remains accepted.

Ordinary rotation is handled by manifest configuration changes. It is not presented as an
Activity/process recreation test or as a native result from this environment.

## Observed integrated verification

The exact frozen v2 handoff was integrated with the separately reviewed one-line async-intent
hook from the audio increment. The coordinator also used the already-resolved Android KTX
`SharedPreferences.edit` helper after lint identified one new UseKtx warning; the default
asynchronous `apply` behavior is unchanged. No dependency was added.

The first gate passed 866 core +36 design-system tests with lint 0 errors /20 warnings.
After that warning was corrected, the complete gate passed again with **0 errors /19 warnings**.
Both logs and result snapshots are retained; no warning was suppressed. Final log:
`evidence/env/audit2-access-gate2.log`; frozen XML/results:
`evidence/env/audit2-access-866-gate2/`. All **561 build-input hashes** matched before/after.

- Compiled core SHA-256: `9451ebe48b46aceffe8211d69697259cb0b9dd8a163fb744459aed124caee5bf`.
- Debug APK SHA-256: `5d0bb6d3e4ac6e74925caf6c38f40693a0ddfe44fe18f1be83ffe643772bfe77`.
- Structural APK verification passed ZIP CRC, contiguous DEX files, headers/tables/class
  indices, all 42 required classes and no unresolved Songlass type reference.

Independent source review covered request-history isolation, explicit retry/settings actions,
lifecycle cleanup, actual access refresh and voice ordering/recreation. Build, policy tests
and source review do not demonstrate Android runtime permission behavior. The native checklist
above remains open; the previously stopped AVD was not restarted.
