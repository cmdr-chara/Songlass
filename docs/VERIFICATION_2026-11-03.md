# Audio and UI patch verification — 3–4 November 2026

This record accompanies the local patch based on commit `2a4500e70157ec05e517e80745be027d9fc64316`. It separates implemented behavior, executed checks and checks that require different hardware. No release, remote push or pull request was created.

## Scope

The patch adds Android output modes, a Cast sender for local indexed audio, post-DSP spectrum/waveform views, five additional parametric filter types and a reviewed bulk tag-editing workflow. It also refines shared settings layout and the Liquid Glass, Material Glass and Miuix implementations. See [Audio output, Cast and music tools](AUDIO_CAST_AND_TOOLS.md) for behavior and limitations.

Haze remains the Liquid Glass rendering dependency. Existing glass is confined to navigation while content surfaces remain opaque; no evidence justified an engine replacement. Shared screens use the design-system contracts; themes retain their typography and surfaces. Settings content is centered with a maximum width of 720 dp. Label/value rows measure their text and stack vertically when needed, including larger text, with a 12 dp inline gap and 4 dp stacked gap. Revised compact controls use at least 48 dp interaction areas while retaining their visible glyph sizes.

| Style | Retained horizontal gutter | Preference group corner | Hierarchy decisions |
| --- | --- | --- | --- |
| Liquid Glass | 20 dp | 20 dp | Centered headline and body hierarchy, navigation glass and opaque reading surfaces. |
| Material Glass | 16 dp | 28 dp | Destination text 17 sp/24 sp Medium; title 28 sp/36 sp Semibold. |
| Miuix | 16 dp subpages; 12 dp overview | 24 dp | Native Miuix body hierarchy, 17 sp/24 sp root labels; removed duplicate nested padding. |

Design references include the requested [Apple HIG introduction](https://developer.apple.com/design/human-interface-guidelines/getting-started), [layout](https://developer.apple.com/design/human-interface-guidelines/layout) and [accessibility](https://developer.apple.com/design/human-interface-guidelines/accessibility), together with [Android Compose accessibility defaults](https://developer.android.com/develop/ui/compose/accessibility/api-defaults). The numeric theme gutters and corners above are Songlass design choices. They are not presented as Apple-mandated measurements or as certification of an Apple-platform implementation.

## Automated checks

| Check | Recorded result | What it establishes |
| --- | --- | --- |
| `:core:testAndroidHostTest` | 1,391 tests, 174 suites; no failures, errors or skipped tests | Domain and policy behavior, including output eligibility, Cast occurrence policy, ranges, FFT, filters, bulk-edit coordination and settings search. |
| `:designsystem:testAndroidHostTest` | 69 tests, 8 suites; no failures, errors or skipped tests | Existing design-system host checks; not native visual inspection. |
| `python3 -B -m unittest discover -s tools/tests -v` | 34 tests passed | Repository/release helper behavior. |
| `python3 -B tools/check_repository_hygiene.py` | Passed | Required files, license consistency and documentation links. |
| `:androidApp:assembleDebug` | Passed in the clean combined verification | Android compilation and APK packaging. |
| `:androidApp:lintDebug` | Passed: 0 errors, 21 warnings | Static Android checks; this is not a zero-warning claim. |

The host tests include 9 output-policy cases, 3 direct-PCM clock cases, 12 Cast queue-policy cases, 3 HTTP range cases, 4 visualization cases, 7 extended-filter cases and 15 bulk-edit coordinator cases. These test policies and calculations, not physical DAC, receiver or MediaStore integration.

Evidence: [check counts](verification/audio-ui-2026-11-03/automated-checks.json), [successful clean verification log](verification/audio-ui-2026-11-03/android-clean-verification.txt), [UI-revision APK/lint log](verification/audio-ui-2026-11-03/android-ui-apk-lint.txt), and [final output-status regression/build/lint log](verification/audio-ui-2026-11-03/android-final-verification.txt). Workspace paths and trailing whitespace in the copied logs are normalized for portability and Git whitespace checks; messages and diagnostic values are retained. Failure logs from superseded attempts are not represented as successful runs.

An earlier `chrome` settings-search regression was corrected and its suite passed. Interrupted/cached builds left duplicate generated DEX shards; cleaning the Android application module and rebuilding with `--no-build-cache` resolved that failure. No project toolchain version was changed to work around it. The complete verification ended with `BUILD SUCCESSFUL` and exit code 0. A subsequent APK/lint run including the final English/Italian privacy strings also ended successfully, in 2 minutes 4 seconds. Lint still reports 0 errors and 21 warnings.

The native Hi-Res → unavailable USB smoke then found that a retained diagnostic PCM format was labelled as active output. The correction derives `activePcmFormat` only for DirectPcm or UsbRouteConfirmed states without an issue, uses the neutral “Output PCM format” heading and reuses English/Italian channel plurals. Two regression tests cover the mode transition and USB route loss. The final combined host-test/APK/lint command passed with exit code 0 in 3 minutes 14 seconds; the table above reports this final result.

Cast brought an old transitive Fragment version into the application. The native chooser now declares AndroidX Fragment 1.9.1 explicitly. AppCompat's tint check also flagged eight framework `ImageView` nodes in launcher widgets. Each affected node documents a scoped exception: `RemoteViews` requires framework `android:tint`, and `app:tint` would not tint the launcher-rendered view. No project-wide lint suppression or lint baseline was added.

## Build environment

- Linux x86_64; Temurin JDK 17.0.21+9.
- Gradle 9.8.1, Android Gradle Plugin 9.4.1 and Kotlin 2.4.21.
- Compile SDK 37, target SDK 36, minimum SDK 33; Media3 1.11.1.
- Resource-limited verification used one Gradle worker, the in-process Kotlin compiler, a 2.5 GiB Java heap and two active Java processors. These invocation options do not change the repository's build configuration.
- Build and emulator execution were serialized after an overlapping run exhausted the environment's 8 GiB memory limit.

The APK is a local debug/test build, not an official release or signed release validation. APK SHA-256 values distinguish the baseline from the uncommitted patched working tree:

| Build | Bytes | SHA-256 |
| --- | ---: | --- |
| Baseline | 58,367,439 | `931367479cc969edc835c9fa6dde614d08dc4aaa5d07c8b0c9f12aaf44775667` |
| Patched UI revision | 73,714,662 | `49663aec0ddf46b84f79252ccd973ada4c761f82ec29fb2ca289de79b52a5815` |
| Final output-status correction | 77,713,482 | `1aef33185669eae24439585ec5d77f1d6d9128317ef51d4b4b23baa9e3a2bee4` |

## Native UI evidence

The comparison is complete: **12 accepted native Appearance captures**, covering baseline and the patched UI-revision APK for all three styles at 100% and 200% Android system font scale. These two APKs used the same Android 13/API 33 emulator at 720 × 1600 pixels, 320 dpi, English locale and light appearance. Six original generated FLAC files with original cover images provide the fixtures; no personal music is used. System animation scales remained at 1.0, with app Reduce Motion and Reduce Transparency disabled. The emulator uses software TCG CPU execution and host Mesa/llvmpipe GLES rendering, with audio output disabled.

The 24 UI/theme source files are byte-identical between the captured UI revision and the final output-status correction. The latter changes only output-status presentation, its English/Italian strings and two focused domain tests; only the affected sequential Hi-Res/USB captures are repeated on the final APK. Each capture records its actual APK SHA-256, and the earlier theme matrix is not presented as a final-APK rerun. The 200% setting is Android system font scale; the in-app Text size preference remains at its default multiplier.

Every accepted capture passed the real six-track library/route readiness gate, three identical native frames after animations settled, expected UIAutomator labels, resumed foreground activity and the application/shader error check. PNG hashes, dimensions and font-scale metadata were verified. Native hierarchy XML, route logs, APK hashes and per-case profile metadata accompany the [capture manifest](verification/audio-ui-2026-11-03/native-captures.json).

| Style | 100% baseline | 100% patched | 200% baseline | 200% patched |
| --- | --- | --- | --- | --- |
| Liquid Glass | [Before](images/audio-ui-2026-11-03/before-liquid_glass-light-normal-appearance.png) | [After](images/audio-ui-2026-11-03/after-liquid_glass-light-normal-appearance.png) | [Before](images/audio-ui-2026-11-03/before-liquid_glass-light-large-font-appearance.png) | [After](images/audio-ui-2026-11-03/after-liquid_glass-light-large-font-appearance.png) |
| Material Glass | [Before](images/audio-ui-2026-11-03/before-material_glass-light-normal-appearance.png) | [After](images/audio-ui-2026-11-03/after-material_glass-light-normal-appearance.png) | [Before](images/audio-ui-2026-11-03/before-material_glass-light-large-font-appearance.png) | [After](images/audio-ui-2026-11-03/after-material_glass-light-large-font-appearance.png) |
| Miuix | [Before](images/audio-ui-2026-11-03/before-miuix-light-normal-appearance.png) | [After](images/audio-ui-2026-11-03/after-miuix-light-normal-appearance.png) | [Before](images/audio-ui-2026-11-03/before-miuix-light-large-font-appearance.png) | [After](images/audio-ui-2026-11-03/after-miuix-light-large-font-appearance.png) |

Parent-side inspection found the visible preference labels and values readable without new clipping. Liquid Glass and Miuix align short values inline at 100% and stack them at 200%; Material retains its expressive hierarchy and wraps the selected style name. The three navigation treatments remain distinct. Long mini-player metadata still uses its existing marquee/truncation behavior. Static captures establish these displayed layouts, not complete interactive accessibility, TalkBack, motion, wide-window or dark-appearance coverage.

Android 13 SystemUI enlarges and partially clips its own status clock at 200%; the same fixture behavior appears in baseline and patched captures, outside the app content. SystemUI-not-responding dialogs on the initial and corrected-build boots were rejected, SystemUI was restarted through the normal dialog action, and captures were retaken with the original gates. Earlier inaccessible hierarchies, memory-exhausted runs, recovery images and screenshots taken before the demo-clock fixture was restored are excluded from the accepted evidence. Copied logs retain SystemUI/demo warnings; a passing capture is not a claim that the emulator was globally warning-free. After the final accepted captures and integrity checks, the host emulator exited with code -11 during requested shutdown; no emulator/qemu/Xvfb process remained. This teardown failure is an environment limitation and is recorded separately from the completed app captures.

### Native feature smoke checks

Five smoke routes completed in Liquid Glass/light/100%. The first three use the captured UI revision; the sequential Hi-Res → USB checks were repeated successfully on the final corrected APK. Their exact build identities are recorded per capture, for **17 final accepted images** including the Appearance matrix.

| Native check | Observed result | Evidence |
| --- | --- | --- |
| Audio output page | Standard selected; System-managed output and This Phone; all three mode choices are visible. | [Screenshot](images/audio-ui-2026-11-03/after-liquid_glass-light-normal-audio-output-mode.png) |
| Visualizations page | Spectrum/Waveform choices, actual fixture metadata, empty paused canvas and Play a song guidance. This is a paused-route rendering check, not active signal/animation validation. | [Screenshot](images/audio-ui-2026-11-03/after-liquid_glass-light-normal-audio-visualizer.png) |
| Bulk tag review | Three files readable and ready to change, zero already matching or unavailable/invalid; Album artist changes from Songlass Studio to Songlass QA Ensemble. Save was not invoked. | [Screenshot](images/audio-ui-2026-11-03/after-liquid_glass-light-normal-bulk-tags-review.png) |
| Hi-Res mode, final APK | Native status HighResolution / DirectPcm / 44100 Hz / mono Signed16 / no issue. The screen shows Output PCM format and the corrected singular 1 channel. | [Screenshot](images/audio-ui-2026-11-03/after-liquid_glass-light-normal-audio-hires.png), [native log](verification/audio-ui-2026-11-03/after-liquid_glass-light-normal-audio-hires-logcat.txt) |
| USB mode after Hi-Res, final APK | Native status UsbBitPerfect / Unavailable / Android14Required. The screen shows the requirement and This Phone, with no output-PCM row or stale 44100 Hz value. This is the expected unsupported-platform outcome. | [Screenshot](images/audio-ui-2026-11-03/after-liquid_glass-light-normal-audio-usb.png), [native log](verification/audio-ui-2026-11-03/after-liquid_glass-light-normal-audio-usb-logcat.txt) |

The [native output-status regression record](verification/audio-ui-2026-11-03/native-output-status-fix.json) contains the corrected-build assertions, accessible labels, image hashes and exact status logs. The Hi-Res fixture is ordinary 44.1 kHz/16-bit mono audio: the observation verifies the application's selected direct path for that format, not a high-rate source or a physical DAC. The USB check verifies refusal on Android 13; it does not validate a USB bit-perfect profile on compatible hardware.

The bulk review exercised native tag reading and preview only. A read-only [fixture integrity check](verification/audio-ui-2026-11-03/fixture-integrity.json) found all six on-device FLAC SHA-256 values identical to their originals after the smoke checks. Native consent, writes and recovery remain untested. The [UI source hashes](verification/audio-ui-2026-11-03/ui-source-digests.json) confirm that all 24 captured theme/layout files remain unchanged in the final build.

## Limits requiring further verification

| Area | Remaining verification |
| --- | --- |
| Strict USB / exclusive output | Physical Android 14+ phone and compatible USB DAC; exact profiles, routing, focus/calls, unplug, competing playback and digital bit comparison. The implementation uses Android's preferred mixer path, not a universal USB host driver. |
| Hi-Res | Actual decoder precision and downstream device processing. Reported client PCM is not a DAC measurement. Compressed 32-bit lossless audio negotiated through float32 is not claimed to preserve every source bit. |
| Chromecast | Real discovery/receiver playback, current/next transitions, repeated tracks, seeking, screen-off operation, network changes and access revocation. Seeking reloads with a fresh occurrence identity and may rebuffer. |
| Native file writing | MediaStore consent, file rewriting, interruption and recovery on device. Coordinator host tests do not establish these platform outcomes. |
| Visualization | Known-tone/silence host tests passed. Physical audible synchronization, performance and battery behavior remain unmeasured. |
| Apple platforms | No iOS compilation or runtime check was performed. Apple HIG informs layout/accessibility decisions, not a claim of Apple-platform validation. |

The software emulator cannot substantiate real-time performance, battery behavior, audible quality or USB sample integrity. Follow the [physical-device verification plan](AUDIO_CAST_AND_TOOLS.md#physical-device-verification-plan) before making those claims.

## Patch review

The deliverable is a full-index binary Git patch based on `2a4500e70157ec05e517e80745be027d9fc64316`, including new source, resources, tests, documentation and accepted native UI evidence. A temporary index includes new files without staging the primary working copy.

Delivery validation applies the complete patch to a separate clean worktree at that exact baseline. It runs `git apply --check --index`, applies the patch, compares the resulting Git tree ID with the expected tree, and compares every changed file's bytes, symlink target and executable bits. The final delivery response records the result and the exact patch SHA-256. Use a clean baseline checkout when applying the patch elsewhere; the main working copy already contains these changes.

**AI assistance: Yes.** Code, tests, documentation and UI refinements were prepared with AI assistance and reviewed against repository contracts and official API documentation. Executed checks are listed above; generated output is not itself verification.
