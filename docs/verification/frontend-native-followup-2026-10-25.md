# Songlass frontend follow-up: reference assessment and Android validation

## Scope and result

This continues the [first frontend source audit](frontend-source-audit-2026-10-25.md) of private upstream `85266305abe8605e6c31bf183499579ba99d6cec`. It uses the supplied Liquid Glass reference kit as qualified visual evidence, implements the seven source findings left open by that audit, and establishes an Android toolchain in the current Linux environment.

The first audit's twelve correction groups remain included. The follow-up covers welcome layouts, Liquid segments and pressed states, artwork tile feedback, empty library categories, adaptive playback actions, Miuix gesture cancellation, and Android widget states. No app dependency or material shader coefficient was changed.

All seven previously open source findings are now implemented and reviewed. The combined Android build and lint gate passed, with successful reports for 1,060 core tests and 36 design-system tests. The final gate reused those test reports. The resulting debug APK passed signature, ZIP integrity, and compiled-resource checks.

Native visual acceptance remains open. Two software-emulator attempts reached Android startup but did not provide a stable rendered interface. The final retry was stopped after repeated Android system-service ANRs, before Songlass installation or launch. This environment can build Songlass, but it did not support reliable native visual QA in this session.

The first report records the earlier review accurately for its own point in time. Its statement that the environment lacked an SDK is superseded by the installation and results below, not by historical project gates.

## What the supplied reference establishes

The attached `LiquidGlass-Mac27-Linux-reference-kit(1).zip` has SHA-256 `075a2a9d7191852ac9c7bfcedb3319ce808b69cbf521dffd31036136dff8d639`. Safe extraction found 513 archive entries. All 512 files listed in its checksum manifest matched. No supplied executable, C test, Rust test, or Kotlin/JNI bridge was run as part of this review.

Its capture metadata reports macOS 27.0.1, build 26A434, at 2x display scale, using public SwiftUI/AppKit material APIs. That provenance is internally consistent with the included capture sources and metadata. Matching the archive's own checksums does not independently authenticate the original capture machine.

The useful material set includes 32 fixtures across eight backgrounds, light/dark appearance, and regular/clear variants. The native control pages illustrate selected, focused, and disabled treatments. A separate recorded clip uses programmatic button-highlight changes. Those observations do not establish human gesture timing or Apple animation constants. The canonical derivatives are described by the kit as color-managed sRGB images. The review inspected the material fixtures and native controls, including light regular glass and the control page with explicit focus and disabled states.

The portable C/Metal renderer is the kit author's reconstruction. It is not an extracted Apple implementation. The Kotlin/JNI material has no demonstrated compiled Compose host in the kit, and the observations are desktop observations, not a new iPhone validation.

Its numerical results need their original scope. The 17 matched cases report average interior error around 0.02424, whole-image error around 0.00887, and edge error around 0.04526. These are mean absolute encoded-sRGB channel differences on a 0 to 1 scale. Whole-image averages include a large amount of unchanged background. They are errors in the kit's comparison procedure, not visual-fidelity percentages. For a correction limited to large, nonfused dark surfaces, equal-component/zone error across two then-fresh dark holdout fixtures fell by 3.19% relative to the previous model, from 0.0392206831 to 0.0379711219. Agreement between its C and Metal backends also does not establish agreement with Apple.

### Decisions applied to Songlass

- Treat focus, press, selection, and disabled feedback as separate visible states. This supported the missing Liquid and shared-tile state work.
- Preserve the app's existing violet identity and the first audit's measured contrast corrections. A desktop capture's red accent is a capture setting, not a replacement Songlass palette.
- Keep connected glass geometry and sampling coherent. The reference's joined silhouettes support reviewing seams and rim continuity, but they do not justify copying desktop dimensions into mobile navigation.
- Keep the implementation's provenance clear. `Glass.kt` now describes Songlass's own Liquid Glass approximation.
- Defer optical coefficient changes until matched Songlass captures exist. Differences in backdrop, geometry, scale, color management, and platform would otherwise make a numerical retune unreliable.

No kit code, artwork, logo, or binary was imported into the app. No redistribution license was found in the supplied kit, and independent fixes did not require reusing those assets.

## Follow-up frontend changes

All changes below received separate author and reader review. Source acceptance, compilation, and native visual acceptance remain distinct.

| Original finding | Implemented behavior | Important detail |
| --- | --- | --- |
| O01: welcome content can overflow short screens | All three welcome pages use a shared measured layout. The hero takes the remaining space when the page fits, and the complete page scrolls when it does not. | Content and footer retain their natural height. Continue belongs to the scrolling page during overflow. It is reachable by scrolling, not promised to stay fixed on screen. |
| O02: Liquid segments truncate long labels | Measure both normal and selected label weights, reserve actual padding, and make the segment row horizontally scrollable when needed. | Indicator and labels share the same content coordinates. Selected options are revealed programmatically. Empty options and invalid selection are guarded. |
| O03: artwork tiles lack app-rendered state feedback | A design-system hook supplies theme-specific feedback to album and folder tiles. | One existing click target and interaction source remain. Liquid uses bounded press scale and focus outline, Material clips only the feedback to the tile shape, and Miuix uses static state outlines. |
| O04: category pages can be blank or misleading | Categories show permission, scanning, failed-scan retry, filtering, completed-empty, and category-specific guidance. | Empty pages omit ineffective playback/layout/alphabet controls. Failed scans are not presented as an empty library. |
| O05: Play/Shuffle has no width fallback | The pair stays horizontal when both measured labels fit and stacks otherwise. | The threshold includes the actual current button padding, icon, and gap dimensions rounded to pixels, avoiding an overly conservative stack threshold. |
| O06: Miuix navigation does not cancel on vertical escape | Leaving the control's vertical range plus touch slop cancels selection. | The guard also applies at release and pointer handoff. Cancellation restores the latest selected destination. |
| O07: widget transport states are not app-defined | All 12 transport ImageViews across six layouts have separate pressed, focused, and combined foreground states. | Foregrounds remain independent of Liquid's runtime image/background tints. Existing dimensions, actions, padding, and shapes remain. |

### Welcome transition correction

Review found an additional concrete transition issue. The outgoing welcome artwork was selected by a Boolean while its renderer could read the newest model, whose covers had already been cleared by Back. Material's indexed cover accesses could then refer to an emptied collection. All three themes now retain the outgoing cover list as the transition target. The minimum cover-count requirement still protects Material's indexed layout.

`WelcomeLayout.kt` captures a finite viewport outside the scroll container, measures copy and footer once at natural height, and assigns a finite hero height. It avoids weighted content inside an unbounded scrolling column and avoids intrinsic measurement of `BoxWithConstraints`. Scroll position resets when the welcome step changes. Liquid/Material hero dimensions are bounded by width and height, and Miuix cell dimensions cannot become negative.

### Accurate empty states

The album explanation follows existing business rules. `MusicLibrary.MIN_ALBUM_TRACKS` is 2. Album membership requires a non-null album tag and groups by album title plus `albumArtist ?: artist`, after library filtering. Songs can therefore be available while no Album group qualifies. The page explains that condition and offers Songs, with Library Settings when filters are active. It does not change album classification.

An independent follow-up also corrected filtered Favorites. The recovery branch requires an actual saved favorite in the complete scanned tracks that the active filter excludes. A nondefault filter alone is insufficient. Missing favorite files or genuinely having no favorites retain the ordinary guidance, and missing library permission retains precedence.

The alphabet jump offset now counts the items actually emitted before content, including an optional scan-error notice. Grid/list mode and the retained picker callback use current values. A stacked playback pair still occupies one lazy item, so it does not shift indexing.

### Feedback without changing target geometry

Shared tiles pass the same remembered interaction source to their feedback modifier and outer clickable node. No second input or semantic node was added. Material's shape clip applies to the feedback after drawing the existing content. Liquid's animated scale stays at or below 1, and reduced motion retains static visible feedback.

Widgets use foreground state selectors so a single-state background tint cannot flatten their feedback. The disabled and resting states are transparent. A subtle two-tone inset outline marks press, a stronger outline marks keyboard focus, and the combined state retains focus while adding press feedback. Each inset contour follows the existing circle, Material pill, or Miuix rounded shape. The app-defined focus treatment replaces View's default focus highlight on those controls. The original source lacked app-defined states, which does not prove that every launcher previously lacked its own focus indication.

## Android environment established here

The initial host had no Android SDK, ADB, emulator, Gradle distribution, or JDK compiler. It has no exposed `/dev/kvm` or `/dev/dri`. The available container memory limit is 8 GiB.

Installed components came from Google's official distribution endpoints. Download verification included the published Android Studio archive SHA-256 and SDK archive checksums. JBR was extracted from that verified Studio archive. The Gradle wrapper used the repository's pinned distribution.

| Component | Version/configuration used |
| --- | --- |
| JDK | Google JBR/JDK 25.0.3 |
| Gradle | Project-pinned 9.8.1 |
| Android tools | Command-line tools 23.0, platform-tools 37.0.1 |
| Compile platform | Android 37 |
| Build tools | 36.0.0 selected by the build, 37.0.0 also installed |
| Emulator | 37.2.12 |
| Guest | AOSP Android 13 / API 33, x86_64, revision 2 |
| Initial virtual device | 720 x 1600 physical pixels, 320 dpi, 2 GiB RAM, 2 guest cores |
| CPU mode | TCG software emulation, with the documented explicit opt-in |
| Graphics | Lavapipe requested, with the emulator logging Lavapipe Vulkan and SwANGLE GLES |

API 33 matches the app's minimum SDK and provides its required native graphics APIs. This choice does not validate Android 14+ nonlinear font scaling. No app graphics feature was reduced to make the emulator appear successful. TLS verification stayed enabled, with Java using the environment's trusted system certificate store.

Google documents `-no-window` for headless operation. It also documents software graphics modes, including Lavapipe, and describes unaccelerated CPU mode as unsupported and very slow. It requires `ANDROID_I_WANT_MY_TCG=yes` with `-accel off`. These are separate constraints: selecting software graphics does not supply CPU virtualization.

Sources: [Emulator command line](https://developer.android.com/studio/run/emulator-commandline), [Emulator acceleration](https://developer.android.com/studio/run/emulator-acceleration), [Official Android downloads](https://developer.android.com/studio).

The initial launch was equivalent to:

```bash
ANDROID_I_WANT_MY_TCG=yes emulator -avd Songlass_API_33 \
  -no-window -accel off -gpu lavapipe -no-snapshot -no-boot-anim \
  -memory 2048 -cores 2 -port 5554 -no-audio -verbose
```

The installed tools and helper scripts use workspace-specific SDK, Gradle, and AVD directories. No existing user phone, library, music, or preferences were used. Twelve original silent FLAC fixtures with six embedded contrast-chart covers were prepared separately from the app source.

## Build evidence

The complete build snapshot contains 691 files verified against upstream Git blob hashes before candidate overlays. The original 219-file source audit and the additional build inputs overlap. The assembled local source snapshot contains 702 unique upstream files after hydration. Internal snapshot hydration is excluded from the deliverable patch, and synthetic local Git history must never be pushed as the upstream history.

### Earlier candidate `fbb6b83`

The full Android gate completed successfully in 13 minutes 42 seconds:

| Check | Result |
| --- | --- |
| Core Android host tests | 1,060 passed, 0 failures/errors/skips |
| Design-system Android host tests | 36 passed, 0 failures/errors/skips |
| Debug APK assembly | Passed |
| Android lint | 0 errors, 18 warnings |

The APK is 52,663,844 bytes, SHA-256 `a45b79153b75c003d7f89b9d3b9075344403287033c57d7c47c721c32c444ded`. It contains the first audit's fixes, not the follow-up changes described above. The earlier candidate was built from a fresh project output tree and a newly populated dependency cache. Two tasks used Gradle cache results, so it is not claimed as an entirely uncached build.

### Combined follow-up

The combined source candidate is `44f05c55eb1a8d4f5df4bcb268c03d22ed34de83`. Its 31 follow-up build-file overlays are SHA-256 recorded. The accepted gate completed successfully in 3 minutes 40 seconds after clearing the Android app module's generated outputs. It ran offline, with build and configuration caches disabled. Of 201 actionable tasks, 52 executed and 149 were up to date. Retained module outputs mean this is not an entirely clean repository build.

| Check | Accepted result |
| --- | --- |
| Core Android host tests | 1,060 tests in 131 suites, 0 failures/errors/skips |
| Design-system Android host tests | 36 tests in 4 suites, 0 failures/errors/skips |
| Debug APK assembly | Passed |
| Android lint | 0 errors, 18 warnings |
| APK signature | Android Debug signer, APK Signature Scheme v2 verified |
| Linked archive and APK | ZIP integrity passed, no duplicate entry names |
| Packaged widget resources | Four feedback drawables and six updated layouts verified in both artifacts |

Both host-test tasks were up to date in the last invocation. Core's successful reports are from the first gate, with core inputs unchanged, and the design-system reports were regenerated during the combined follow-up checks. The final gate reused those results. All 699 files in the build-input comparison match the reviewed candidate, including the 31 recorded follow-up overlays.

The 18 lint warnings are identical to the first candidate when compared by rule, repository-relative path, and message. No warning was added or removed. The existing findings include Kotlin extension suggestions, target-version currency, playback/persistence/debug-trace checks, and two measurement-only widget strings. They are not automatically established bugs and were not mechanically silenced. Four existing application Kotlin warnings also remain unchanged.

The accepted APK is 52,751,081 bytes, SHA-256 `7ea5a0277ccc651dd0789a789f822c9c6df94027b11ae8ffbcbc13f687c05eab`. It is a debug build for QA, not a production-signed release.

Independent artifact inspection resolved all 12 compiled foreground references to the expected circle, pill, Miuix button, or Miuix tonal resource. Each control also has `focusable=true`, `foregroundGravity=fill`, and `defaultFocusHighlightEnabled=false`. The ten relevant compiled XML files and the resource table match byte for byte between the linked archive and final APK. This establishes correct packaging, not launcher rendering.

The validation command uses the project's specified tasks:

```bash
./gradlew --offline --no-daemon --no-configuration-cache --no-build-cache --max-workers=2 \
  :core:testAndroidHostTest :designsystem:testAndroidHostTest \
  :androidApp:assembleDebug :androidApp:lintDebug
```

The local invocation also limits Gradle and Kotlin compiler heaps for the container and supplies the system trust store. No test was added merely to mirror an implementation detail.

The first combined attempt compiled all changed Kotlin and resources, then failed during dex merging. Investigation found two generated resource-class output families from the earlier and current R.jar, each defining the same 153 classes, although the current input map contained only the new R.jar. The older output family was therefore orphaned. The affected dex output/state directories were preserved and removed from the active build, then regenerated without task-cache reuse. The reason the old family survived is not established. A separately flagged generated-JDK transform was also quarantined for regeneration. The evidence does not establish that the two cache conditions shared a cause. No frontend or dependency change was used to address either condition.

That targeted regeneration completed with a successful Gradle exit, but inspection of the actual APK rejected the result: the four new widget resources were absent. A second independent investigation found current compiled resources and generated symbols beside an older linked resource archive. That rejected APK contained the older archive's resource table and layouts. The entire Android app module's generated output directory was therefore preserved and replaced with an empty directory for a fresh app-module build. Core, shared, and theme compilation outputs and dependency versions were retained. The accepted fresh build includes the linked-archive and final-APK inspection described above, covering all four new drawables and all six updated layouts.

## Native runtime evidence and limits

The initial two-core emulator connected through ADB and reported API 33. Android's display service initialized, but System UI reported an ImageWallpaper ANR and tethering also timed out. The crash buffer subsequently recorded an audioserver timer abort and a DeadSystemException during system-service restart. Captured frames were black. A streamed install failed with a broken package-service connection. A nonstreamed retry transferred the earlier candidate APK but found the package service unavailable. Neither attempt established successful Songlass installation or launch.

One bounded cold retry retained the AVD data, Lavapipe graphics, and 2 GiB RAM, changed the guest CPU count from two to one, and ran with no build active. ADB became available after about 4.5 minutes. The package service responded, and boot completion was observed after about 8.3 minutes. A real screenshot was still completely black while the power service reported `mWakefulness=Awake`.

The complete retry event buffer recorded ANRs in four Android system services:

| Service | Recorded timeout |
| --- | --- |
| System UI | `com.android.systemui/.wallpapers.ImageWallpaper` |
| Tethering | `com.android.networkstack.tethering/.TetheringService` |
| Bluetooth | `com.android.bluetooth/.btservice.AdapterService` |
| Autofill | `android.ext.services/.autofill.InlineSuggestionRenderServiceImpl` |

The retry was stopped gracefully after 11.17 minutes, meeting the earlier stop condition for repeated system ANRs. The owned emulator process was confirmed stopped. The retry's captured crash buffer was empty, so the first attempt's audioserver abort and framework restart are not attributed to the retry.

Songlass was not installed or launched successfully in either session. The 216-case RemoteViews probe, app screenshots, gestures, and accessibility review therefore remain unexecuted. The black Android frames are environment diagnostics and are not presented as Songlass UI evidence.

Broad scheduling pressure under unaccelerated emulation is a plausible explanation for the multiple service timeouts. The evidence does not isolate a single cause or establish a Songlass rendering defect. A KVM-capable Linux host or a connected Android phone is the practical next environment for native acceptance. Software graphics alone does not provide CPU acceleration, as described in the official acceleration guidance linked above.

Compilation and host tests do not certify visual balance, motion, touch cancellation, accessibility announcements, or launcher behavior. Unaccelerated emulator timings cannot support a phone performance or frame-rate claim. No iOS build or runtime result is added by this Linux follow-up.

## Targeted acceptance still required

On a stable native runtime, use the existing shell-only debug harness and confirm its fresh `VisualAudit: READY` message for each case. An Activity launch result alone is insufficient.

1. Three themes at ordinary portrait, 200% text, and short landscape. Check welcome scrolling and Continue reachability, long segment labels, Play/Shuffle thresholds, tags, and playlist row heights.
2. Welcome Ready to Back with at least three cover keys. Inspect the outgoing artwork fade and crash log.
3. Permission loss, failed-scan retry, completed empty libraries, filtering all songs, filtering only Favorites, and albums reduced below two tracks. Check recovery actions and alphabet jumps with scan notices.
4. Album/folder press, cancellation, Tab focus, and reduced motion. Check Material feedback clipping and Miuix vertical escape.
5. Bright embedded covers in Material captions and the compact Liquid widget. Check full and compressed carousel states.
6. Playlist reordering with alternating tall/short rows, unavailable tracks, viewport boundaries, and width changes during a drag. Verify accessible Move up/down and Remove.
7. Run the existing 216-case RemoteViews layout probe, then separately inspect widgets mounted in the launcher. The probe alone does not exercise production tints, PendingIntents, or launcher press/focus behavior.
8. TalkBack/VoiceOver, RTL interaction, Android 14+ nonlinear text scaling, actual phone performance, and iOS runtime remain separate acceptance work.

## Delivery and applying the changes

`Songlass_frontend_complete_fixes_2026-10-25.patch` is the cumulative 16-commit authored series. It includes the first audit, all follow-up changes, and current verification documentation. The synthetic snapshot root and the unchanged-file hydration commit are excluded.

The actual patch was applied with `git am` to a fresh snapshot whose 702 baseline paths and Git blob IDs match the verified upstream files. The applied Git tree equals the complete reviewed candidate tree. Whitespace checks passed, the verification checkout is clean, and all authored commit identities use the required noreply address. The separate verification JSON records the final tree and artifact hashes.

Use the cumulative patch once on a clean checkout of the pinned upstream revision. It already includes the earlier patch's fixes. Do not apply both patch files on the same branch.

```bash
git switch -c audit/frontend-complete-2026-10-25 85266305abe8605e6c31bf183499579ba99d6cec
git -c user.name="Commander Chara" \
    -c user.email="249489759+cmdr-chara@users.noreply.github.com" \
    am /path/to/Songlass_frontend_complete_fixes_2026-10-25.patch
```

The build command above assumes the project's SDK and dependency cache are available. For native review, use the supplied debug APK or build the applied source in the configured project toolchain. The APK has the combined source changes but uses a QA debug signature.

All authored commits use `Commander Chara <249489759+cmdr-chara@users.noreply.github.com>` for author and committer. No remote branch or commit was published by this follow-up. The available remote commit action cannot set the required identity, and native Git authentication is absent. These restrictions do not prevent producing and validating a patch against the real upstream file contents.
