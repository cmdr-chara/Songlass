# Equalizer profile import — audit and bounded correction, 2026-10-21

## Integrated status and observed verification

- Implemented and integrated: linear bounded parsing, worker-thread preparation, explicit destination review, revision-checked confirmation, and one related preference batch.
- Added and executed **24 core regression tests** in two new suites. The full gate passed with **836 core tests / 104 suites and 36 design-system tests / 4 suites**, zero failures, errors or skipped tests; Android lint **0 errors / 19 warnings**, iOS Arm64 compilation and debug APK assembly passed.
- Performed: original production-core JVM reproduction and candidate replay with the unchanged harness; independent source/diff review; IT/EN XML parsing and key parity; handoff hash checks; source hashes unchanged before/after the gate; APK structural and signature checks.
- Still open: actual Android picker/dialog/route and persistence interactions in all three styles, hardware audio and iOS execution. The emulator limitation is unchanged.
- No project dependency, picker implementation, audio-processing algorithm, ReplayGain behavior, backup schema, output identity, or existing test was changed.

## Confirmed problem and evidence

Before this correction, `AutoEq.parse` used the regular-expression prefix `Filter\s*\d*\s*:`. With the optional number absent, two whitespace repetitions could repeatedly divide the same long whitespace span before an invalid suffix. The manual import callback in `EqualizerScreen` called `Equalizer.importProfile` on the UI thread after document IO returned. File reads allowed a 1 MiB document, so the small reproduction was within the accepted input size.

The saved Java harness invokes the **actual previously compiled core class**, not a reimplementation. It warms a normal supported filter 30 times, then parses five synthetic ASCII inputs `Filter` + N spaces + `X`, each once. Each result correctly contains zero filters and one skipped line; the measured issue is the work needed to reject it.

| Interior spaces | Input characters/ASCII bytes | Before wall / CPU (ms) | After wall / CPU (ms) | Result in both versions |
|---:|---:|---:|---:|---|
| 500 | 507 | 3.421798 / 3.437123 | 0.093859 / 0.105506 | 0 filters, 1 skipped |
| 1,000 | 1,007 | 7.710588 / 7.686331 | 0.176060 / 0.165805 | 0 filters, 1 skipped |
| 2,000 | 2,007 | 7.640144 / 7.646152 | 0.246905 / 0.248238 | 0 filters, 1 skipped |
| 4,000 | 4,007 | 31.581260 / 31.593470 | 0.312452 / 0.314166 | 0 filters, 1 skipped |
| 8,000 | 8,007 | 130.957583 / 130.965388 | 0.516664 / 0.518901 | 0 filters, 1 skipped |

These are **single-process JVM observations for each version**, with JDK 17.0.20.1, `-Xmx128m`, `-XX:ActiveProcessorCount=1`, Kotlin stdlib 2.4.21, and a 20-second process timeout. The candidate replay ran after Gradle completed, with no concurrent Gradle job. They do not measure Android UI frames, ANR behavior, an audio callback, or device performance. Small-input timing includes warmup/JIT variability. The approximately fourfold baseline CPU growth from 4k to 8k matches the ambiguous regex structure; no app-wide improvement percentage or statistical speed guarantee is inferred.

Evidence directory in the session: `evidence/settings-audio-audit-2026-10-21/`.

- Original `AutoEqParserProbe.java` SHA-256: `1fb89a036293c00c58ba80767aec058643c8cc52c30553a703523c86707f4e6e`.
- Frozen baseline `core-classes.jar` SHA-256: `ffc35f1a6ca84c9457016ff33e95f474b153dc0b9177daf12cac23f1449dc170`.
- `conditions.json` records exact Java/classpath commands, source/artifact hashes and conditions; `parser-timings.jsonl` retains raw results.
- `replay_parser_probe.py` accepts a parent-built core jar, copies it into its own evidence directory, checks that the source artifact remained stable while copying, and uses the same harness, data, warmup, JVM flags and timeout. It never writes a project build directory.
- Observed candidate results and exact conditions are in `replays/candidate-eq-836/`; the compiled core SHA-256 is `b10f00cb3b2047c3723a216382d4de7cf1c7945c4f1a93aa54703880c94d5ff2`. The 8k input exceeds the new individual-filter-line bound; 500–4,000-space cases are inside it and exercise the sequential token reader. Every observed result preserves the same rejection outcome.

## Parser contract

[`AutoEq.kt`](../../core/src/commonMain/kotlin/dev/cmdrchara/songlass/core/equalizer/AutoEq.kt) now advances a small cursor through a line. Optional field lookahead scans each token at most a fixed number of times; there is no backtracking regex. Filename suffix stripping is also a bounded number of direct string operations.

Supported ordinary AutoEQ exports retain their existing interpretation:

- `Filter [number]: ON TYPE Fc frequency Hz [Gain gain dB] [Q q]` with case-insensitive field names, optional filter number, whitespace, decimal values, and existing peaking/shelf aliases (`PK`/`PEQ`, `LS`/`LSC`/`LSQ`, `HS`/`HSC`/`HSQ`).
- A UTF-8 BOM decoded at the start of the text, CRLF, finite signed/scientific numeric forms and trailing `#` comments are accepted.
- Omitted gain and Q retain the existing defaults of 0 dB and 0.71. An explicitly malformed gain/Q, invalid unit, nonfinite value, nonpositive frequency/Q, or unconsumed noncomment suffix rejects that filter. Malformed optional fields can no longer silently turn into a different/default correction.
- Disabled and unsupported filters are counted as skipped. Manual import retains the existing finite range clamp (10–22,000 Hz, ±24 dB, Q 0.1–10). Catalog parsing still rejects out-of-range values and any unusable filter through its existing `skipped` validation.
- The preamp line remains informational; the existing `EqChain.withHeadroom` computes attenuation for the combined correction and graphic EQ. No new positive-volume or clipping guarantee is introduced.
- Existing maximum: 20 accepted filters. Defensive bounds: 1,048,576 Kotlin string characters per input, 4,096 characters per filter line, 64 characters per numeric token, and 4,096 filename characters for profile preparation. Android's existing 1 MiB byte limit remains stricter for multibyte documents. Normal exported filter lines have ample room; a long invalid line is skipped without discarding a later valid filter.

Primary format references consulted: [Equalizer APO configuration reference](https://sourceforge.net/p/equalizerapo/wiki/Configuration%20reference/) and the [official AutoEq result export](https://github.com/jaakkopasanen/AutoEq/blob/master/results/Rtings/Bruel%20%26%20Kjaer%205128%20in-ear/Truthear%20Hexa/Truthear%20Hexa%20ParametricEQ.txt). Tests use synthetic local text; no third-party profile or private reference asset is bundled by this change.

## Preparation, review and application

[`Equalizer.kt`](../../core/src/commonMain/kotlin/dev/cmdrchara/songlass/core/equalizer/Equalizer.kt) exposes two bounded stages:

1. Capture the current immutable `EqualizerState` on its owner thread. `prepareProfileImport(fileName, text, expectedState)` only parses and constructs an immutable preview; it does not allocate a persistent profile ID, read/write the store, or change the sound. UI dispatches this work to `Dispatchers.Default`.
2. Display the name, usable-filter count, skipped-line count and destination: an already active automatic output binding, or the manual fallback. The destination is derived from that captured revision, never independently inferred from a device list.
3. `confirmProfileImport(prepared)` executes on the owner thread. It compares the actual state object to the captured revision before allocating an ID or writing. Changed output, bands, mode, profile list or backup reload reject the old review. An A→B→A change also invalidates it. Repeated equivalent no-op state assignments need not invalidate a review.
4. The selected profile, profile index and existing curve/binding selection are written through one `KeyValueStore.putStrings` batch. The in-memory state is published only after that call returns. Existing key/value encoding and ID collision handling remain compatible with backup and saved profiles.
5. Successful manual import enables/selects the correction and retains the graphic bands. Import into an active output binding updates only that binding's enable/profile fields, retaining the manual fallback, its bands, and every other output. An unbound output keeps using the manual fallback; importing does not implicitly create a new binding.

The compatibility `importProfile` entry point delegates to the same prepare/confirm implementation for existing callers. The shared UI no longer invokes it synchronously for document content. Catalog application keeps its existing separate contract.

On a changed revision the user sees a localized instruction to import again and review the current destination. Invalid files and failed saves have separate messages. Cancel, dismiss, or leaving the screen before confirmation performs no import. Native preference batching schedules persistence asynchronously; this is not a disk-durability guarantee. The fallback store's existing rollback contract is exercised by tests.

## Shared UI and accessibility

[`EqualizerScreen.kt`](../../shared/src/commonMain/kotlin/dev/cmdrchara/songlass/ui/EqualizerScreen.kt) uses a platform modal dialog so its confirmation remains above app navigation, with the existing themed `SettingsGroup`, `AppText`, and `ActionButton` primitives. There are no per-style branches. The dialog has a heading, vertically scrollable content, safe drawing insets, explicit Import/Cancel actions, polite live-region feedback for errors, and no new motion or transparency override. Strings are supplied together in IT and EN through `eq_import_review.xml`.

The review is intentionally transient: Activity/screen recreation may discard an unconfirmed preview; it never applies it automatically. Native rotation while a document provider is open remains an integration check for the existing importer. This change does not claim to make an EQ document request survive process death.

## Added tests and required integration checks

`AutoEqParserSafetyTest` (12 tests) covers normal exports, aliases/BOM/CRLF/comments, finite decimal/exponent syntax, preserved defaults, malformed partial fields, nonfinite/oversized numbers, manual clamp versus strict catalog parsing, filter count/unsupported/disabled handling, pathological whitespace, file/line limits, repeated invalid lines and filename suffixes.

`EqualizerProfileImportTest` (12 tests) covers preparation/cancel with no writes, manual/bound/unbound destinations, retained graphic/manual/other-output settings after reload, route/curve/mode changes, A→B→A, delayed worker preparation using the original revision, backup reload, duplicate/cross-owner confirmation, existing profile IDs/schema, six different failure points during fallback batch writes with rollback/retry, and invalid input without ID allocation.

No existing assertions were removed or loosened. Integration executed the existing `EqualizerTest`, `OutputEqualizerTest`, `AutoEqCatalogTest`, backup/profile tests and the complete required gate, plus design-system tests:

```sh
./gradlew -q :core:testAndroidHostTest :androidApp:lintDebug :shared:compileKotlinIosArm64
./gradlew :androidApp:assembleDebug
```

The environment wrapper used the installed toolchain and an external init script placing generated outputs in `/tmp/songlass-build-29795b3`, keeping workspace synchronization temporaries out of D8 packaging. No project build configuration or dependency changed. The gate exited 0; its log is `evidence/env/audit2-eq-gate1.log`, frozen XML/lint and hashes are in `evidence/env/audit2-eq-836-final/`, and the before/after input hash inventory is `audit2-eq-gate1-sources.json`. The 19 lint warnings include the two existing hidden widget measurement samples described in the UI audit; none was suppressed here.

The frozen debug APK is 53,386,139 bytes, SHA-256 `6aef318e63759e968a58a8fbadf7b38b74fd0e60848b8be6ca1ed04649950bc1`. Independent artifact inspection passed all 401 ZIP-member CRCs, 23 consecutive DEX files with internal checksums/tables, 26,349 unique class definitions with no duplicate or unresolved Songlass type, all 35 required classes including the new import model/result, and APK signature v2. Evidence: `evidence/apk-integrity-audit-2026-10-21/gate836-eq-integrity.json`. These checks do not establish ART execution or replace the open native checks below.

### Native checks still open

- Import a valid AutoEQ file, malformed fields, oversized/invalid-UTF-8 documents, denied/unavailable providers and cancellation; confirm retained bands and no accidental playback change before confirmation.
- Switch output or edit a curve while preparation/review is pending, including A→B→A; verify the stale review is refused with its recovery instruction.
- Confirm manual, active-bound and unbound fallback imports, then recreate Activity/restart process and re-open the output profiles.
- Inspect the review in Liquid Glass, Material Glass and Miuix, each light/dark, large text and small/landscape windows; test Back, screen reader labels and button reachability.
- Real hardware routing/audio quality and Android preference durability remain outside what these JVM/source checks establish.
