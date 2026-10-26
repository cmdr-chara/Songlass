# Songlass frontend audit — 25 October 2026

## Verdict and delivery status

The frontend has a coherent structure and three deliberately different visual languages, but it is not ready for an unconditional visual or accessibility sign-off. This review found specific contrast, feedback, semantics, clipping, and alignment problems. A candidate patch addresses twelve groups of findings. Seven additional source-level issues or layout risks remain open below.

**This is a source audit with a candidate patch, not a new native visual certification.** The candidate has not been compiled, installed, or rendered. No new Android/iOS screenshots, TalkBack run, gesture recording, or performance measurement was produced. Earlier verification reports describe their own revisions and do not validate this patch.

- Repository: `cmdr-chara/Songlass`, private.
- Audited `main`: [`85266305abe8605e6c31bf183499579ba99d6cec`](https://github.com/cmdr-chara/Songlass/tree/85266305abe8605e6c31bf183499579ba99d6cec). The final branch check still returned this revision.
- Scope: all three theme source sets, design-system sources, shared common UI/screens, relevant Android widget/host code, selected platform adapters, and current design/verification documentation.
- Evidence: 219 retrieved source/resource/document files verified byte-for-byte against their GitHub blob SHA-1 values; repository tree inspected separately.
- Delivery: local, apply-ready patch series with noreply author/committer identity. No branch, pull request, or remote commit was published. The local source snapshot is partial and its synthetic history must never be pushed.

## Standards used

Android's accessibility guidance recommends at least **4.5:1 for ordinary text**, **3:1 for large text** (18 sp or 14 sp bold under that guidance), and **48 dp touch targets**. A small visible icon does not automatically mean an undersized target: Compose can expand hit areas. This review checked the clickable node and its semantics instead of treating every 40/44 dp visual as a defect. [Android accessibility](https://developer.android.com/guide/topics/ui/accessibility/apps), [Compose API defaults](https://developer.android.com/develop/ui/compose/accessibility/api-defaults).

Interactive states need accessible meaning as well as visible feedback. Compose supports descriptions of state independently from a control's name. Large text must also be measured rather than assumed to equal `fontScale × fixedHeight`: Android supports nonlinear scaling up to 200%. [Compose semantics](https://developer.android.com/develop/ui/compose/accessibility/semantics), [Android 14 font scaling](https://developer.android.com/about/versions/14/features).

For glass surfaces, legibility over changing content is a design constraint. A gradient that reaches sufficient opacity only at the bottom cannot guarantee readable text above that point. The patch keeps each theme's existing identity and changes the concrete caption backing. [Apple: Meet Liquid Glass](https://developer.apple.com/videos/play/wwdc2025/219/).

## Candidate corrections

“Addressed” below means implemented and reviewed in source. Native acceptance remains open for every change.

| ID | Area and original problem | Candidate correction | Priority |
| --- | --- | --- | --- |
| F01 | Liquid light mode: secondary text and the purple accent fall below ordinary-text contrast on actual light surfaces. | Darker light-mode accent and stronger secondary-label opacity. Dark-mode tokens remain unchanged. | High |
| F02 | Liquid controls using `indication = null` expose keyboard focus without consistently drawing it. | A shared 2 dp focus outline follows each control's existing interaction source at eleven call sites. | Medium |
| F03 | Disabled Liquid settings switches can retain the same strong colored track as an enabled switch. | Disabled track becomes neutral; title/explanation use the readable secondary role; checked state and explanatory text remain. | Medium |
| F04 | Material icon-button click handling and its label live on different nested nodes. Ripple coordinates also need to match the larger target. | One 48 dp clickable semantic target owns the name, role, and selected state; the inner visual uses a centered, clipped indication. Back-button ripple receives the same coordinate correction. | High |
| F05 | Shuffle/repeat state is conveyed mainly by icon/color; a consistent explicit state description is missing. | Localized On/Off and Off/All tracks/One track descriptions on shared controls, covering compact/full player and all themes. | High |
| F06 | Material poster/carousel captions sit over a gradient that is too transparent where the first text line is drawn on bright artwork. | Caption backing follows the measured text block: 12 dp fade above it, then uniform 72% black throughout the text region. | High |
| F07 | Compact Liquid widget title shares a gradient whose strongest part is below much of the text. | Fixed 12 dp fade followed by uniform 60% black, matching the existing measured caption allocation. | High |
| F08 | Miuix's unweighted quality label competes with both timestamps for width. | Give quality the remaining weighted width, centered with 8 dp horizontal padding; timestamps measure first. | Medium |
| F09 | Miuix playback-tool rows always emit a second text line, even when the value is empty. | Omit the value line when empty, removing that unnecessary row height. | Medium |
| F10 | Material tags have an exact 28 dp height, which cannot accommodate larger text. | Use a 28 dp minimum and natural text height with vertical padding. | Medium |
| F11 | Album-track duration and overflow action are emitted as siblings into a trailing slot implemented as a `Box` by Miuix. | Wrap them in an explicit centered `Row` with a 4 dp gap. | High |
| F12 | Playlist editing forces each row to `64 dp × fontScale`; a two-line Liquid title plus artist can require about 86 dp at normal scale. | Natural row height with a 64 dp minimum; drag compensation uses measured neighboring heights and current stored order. | High |

### Color measurements

The light Liquid tokens change from accent `#7B5CFA` and secondary `#993C3C43` to accent **`#6644E0`** and secondary **`#C43C3C43`**. Ratios below use sRGB relative luminance after alpha compositing over the actual tested surface. They are deterministic color calculations, not screenshot measurements.

| Surface | Secondary before | Secondary candidate | Accent before | Accent candidate |
| --- | ---: | ---: | ---: | ---: |
| White | 3.44:1 | 5.45:1 | 4.42:1 | 6.06:1 |
| Grouped `#F2F2F7` | 3.30:1 | 5.10:1 | 3.96:1 | 5.43:1 |
| Fill composited over white | 3.25:1 | 5.00:1 | 3.83:1 | 5.25:1 |
| Fill composited over grouped | 3.12:1 | 4.69:1 | 3.46:1 | 4.74:1 |

The least favorable tested Liquid pair now exceeds 4.5:1. This does not certify every translucent overlay or every animated/pressed state in the app.

For the Material caption backing over completely white artwork, full layer opacity gives **9.23:1** for white title text, **7.23:1** for 85%-white subtitle text, and **6.86:1** for 82%-white subtitle text. The existing carousel caption fade during compression is preserved; compressed/transitional captions still require visual review. Poster top-label/caption collisions at extreme text sizes also remain a runtime check.

For the compact Liquid widget, white text over 60% black over white reaches **5.74:1**. The existing sizing code reserves the measured title, bottom margin, and 12 dp fade. The XML change places the fade above the text instead of spreading it through the text region. Layer dimensions were checked against Android's drawable model. [LayerDrawable](https://developer.android.com/reference/android/graphics/drawable/LayerDrawable), [Drawable resources](https://developer.android.com/guide/topics/resources/drawable-resource).

### Interaction and layout details

The Liquid focus helper adds a border without another focus target or a layout-size change. It covers list rows, segments, action buttons, search clear, Back, generic icon buttons, settings choices/toggles, destinations, search results, and preview choices. An independent review caught the action-button outline being faded by the pressed layer; modifier order now keeps the outline outside that alpha. This is targeted coverage, not complete keyboard certification.

Material icon buttons retain their 40/48 dp visual sizes inside a 48 dp clickable box. Their ripple is centered in the visual surface so an outer-target press coordinate does not shift it. Ordinary actions are not assigned a misleading “not selected” state. Shared playback controls supply explicit localized state descriptions in English and Italian; runtime announcement wording still needs TalkBack/VoiceOver verification.

Playlist edit rows are the highest-risk part of this candidate because sizing and drag feedback interact. Measurements are kept only for composed/prefetched keyed rows. Playlist, density, font-scale, relevant typography, and width changes reset or invalidate the measurements and active drag. Neighbor lookup uses the latest stored playlist order and skips unavailable/filtered track IDs without deleting them. Offset compensation happens only after the existing synchronous store operation confirms the requested final index.

A drag swap is deferred when the adjacent row has no recorded height; guessing that height would make the dragged item jump when rows differ in size. Accessible Move up/Move down and Remove actions remain available. The store API and persistence format are unchanged. Native checks must include alternating short/tall rows, missing/filtered entries, viewport boundaries, and a width change during dragging.

## Findings still open

These are not silently classified as fixed. “Source-confirmed” describes the implementation; a particular device failure or gesture outcome still needs observation where stated.

| ID | Finding | Evidence and consequence | Recommended action |
| --- | --- | --- | --- |
| O01 | Liquid welcome has no short-height overflow path. | `LiquidWelcome` uses a full-size column with only its hero weighted; title, explanation, options, and footer are unweighted. In a short window or at large text sizes, the remaining content can exceed the height. The exact failing size has not been rendered. | Give the content a measured scrolling path while keeping Continue reachable; verify landscape and 200% text. |
| O02 | Liquid segments force equal widths and one-line ellipsis. | `LiquidGlassSegmentedControl` gives each option equal weight and truncates its label. Statistics periods and folder sorting are actual consumers. Existing adaptive settings rows do not remove this constraint. | Measure labels and use scrolling, intrinsic minimum widths, or an appropriate alternate layout. Test English/Italian at narrow widths and large text. |
| O03 | Shared album/folder tiles have no rendered press or keyboard-focus feedback. | `AlbumTile` and `FolderTile` create private interaction sources with `indication = null`; those states are not observed to draw feedback. These paths serve all themes. | Add a theme-provided feedback treatment through the design-system interface and verify clipping to the tile. |
| O04 | Some category pages can become visually empty after data/filter changes. | Only Favorites has a dedicated empty branch in `LibraryCategoryScreen`. Empty Artists/Albums can leave just a header; Songs can retain Play/Shuffle with no tracks. Library refresh preserves the active library route. | Add category-specific explanatory empty content and useful recovery actions; disable or hide ineffective playback actions. |
| O05 | Category Play/Shuffle uses a fixed horizontal pair. | Two equally weighted actions with a fixed gap have no measured stacking fallback. A particular clipping width has not been reproduced. | Reuse the app's existing measured action-layout pattern and verify long localized labels at large text sizes. |
| O06 | Miuix navigation lacks a vertical escape/cancel path. | Its pointer handler commits the selected slot on release without the vertical-exit guard present in Material. | Decide and implement cancellation when a horizontal-selection gesture leaves the intended vertical region; verify real gesture behavior. |
| O07 | Widget transport backgrounds do not define pressed/focused states. | The six transport-background XML resources are static shapes, not state selectors or ripples. Launcher-provided feedback has not been observed. | Verify on the target launcher, then add suitable drawable states where needed. |

Primary source locations for these open findings: [LiquidWelcome.kt](https://github.com/cmdr-chara/Songlass/blob/85266305abe8605e6c31bf183499579ba99d6cec/theme-liquidglass/src/commonMain/kotlin/dev/cmdrchara/songlass/theme/liquidglass/LiquidWelcome.kt), [Liquid Content.kt](https://github.com/cmdr-chara/Songlass/blob/85266305abe8605e6c31bf183499579ba99d6cec/theme-liquidglass/src/commonMain/kotlin/dev/cmdrchara/songlass/theme/liquidglass/Content.kt), [Common.kt](https://github.com/cmdr-chara/Songlass/blob/85266305abe8605e6c31bf183499579ba99d6cec/shared/src/commonMain/kotlin/dev/cmdrchara/songlass/ui/Common.kt), [LibraryScreens.kt](https://github.com/cmdr-chara/Songlass/blob/85266305abe8605e6c31bf183499579ba99d6cec/shared/src/commonMain/kotlin/dev/cmdrchara/songlass/ui/LibraryScreens.kt), [MiuixNavigation.kt](https://github.com/cmdr-chara/Songlass/blob/85266305abe8605e6c31bf183499579ba99d6cec/theme-miuix/src/commonMain/kotlin/dev/cmdrchara/songlass/theme/miuix/MiuixNavigation.kt), and [Android drawables](https://github.com/cmdr-chara/Songlass/tree/85266305abe8605e6c31bf183499579ba99d6cec/androidApp/src/main/res/drawable).

## Coverage and what already works well

| Area | Source-review result |
| --- | --- |
| Theme architecture | `GlassLook` and theme-specific implementations provide a sound boundary. No screen-level style conditionals or new dependencies were introduced by the candidate. |
| Home and shelves | Existing logic omits empty sections and provides customization/recovery paths. Single-item layouts already avoid stretching one cover into an unnecessarily large shelf. |
| Library, albums, folders, artists, playlists | Reviewed shared routes, rows, tiles, collection headers, actions, editing, and empty/missing states. F11/F12 and O03–O05 are the main remaining concerns from this pass. |
| Search | Existing code distinguishes missing access, loading, no results, and filtering. Query/IME behavior cannot be certified through source alone. |
| Player, queue, lyrics, audio/tool panels | Shared control state descriptions and Miuix row allocation improved. Queue-empty recovery and accessible reordering already exist. Transitions, lyric timing, and actual announcements remain native checks. |
| Settings and auxiliary pages | Existing grouping/spacing and measured layouts solve several issues mentioned by older reports. Liquid focus/disabled state and Material tag sizing needed additional work. |
| Navigation and highlights | Theme identities are deliberate. Material focus/hover treatment and Liquid selected/pressed behavior are present; targeted omissions are listed above. Miuix gesture cancellation remains open. |
| Android widgets and host | Caption backing needs the candidate correction. Existing native text measurement and 48 dp transport targets are useful protections. System-bar restoration/configuration handling and system animation-scale observation have established code paths. |
| Platform coverage | Shared code is included; selected platform adapters were inspected. No Android or iOS runtime certification follows from this review. |

Material's dark `#111111` canvas and Miuix's RGB `16/16/17` canvas are recorded product decisions, not stray colors to normalize. The styles should remain recognizably different. Likewise, the unused half of the final row in an odd-count two-column cover grid follows equal cover geometry; it is not by itself an erroneous blank section.

Material/Miuix segmented controls already measure their contents and expose scrolling when needed. Collection actions and statistics summaries also contain adaptive layout work. Those existing protections should be retained and reused for the remaining cases.

## Verification actually performed

- Verified all 219 original retrieved files against their Git blob hashes at the pinned revision.
- Reviewed changes through separate author/reviewer passes, then parent integration review. This caught and corrected a filled-surface contrast gap, a pressed focus-outline alpha issue, a ripple-coordinate mismatch, and the guessed playlist-neighbor-height defect.
- Calculated all eight Liquid text/surface pairs and three Material caption text-opacity cases, plus the compact widget contrast case. Candidate values meet 4.5:1 for these specific conditions.
- Parsed the changed widget drawable and both playback string resources as XML. Checked English/Italian key parity, duplicate keys, and the five new nonempty state descriptions.
- Checked whitespace with `git diff --check` and checked the packaged patch against a pristine snapshot of the pinned source, including final file-byte comparison.
- Used local commits with the repository's noreply author and committer identity; no remote write was made.

**Not performed:** Kotlin/Gradle compilation; Android lint or host tests for this candidate; APK/IPA production; native rendering; device/emulator installation; TalkBack/VoiceOver; keyboard traversal; gesture execution; RTL; release performance; physical audio or launcher checks. This environment has no Android SDK/emulator/GPU or iOS runtime. Native Git authentication is also absent, and the available remote commit action cannot set the required author/committer identity. These are delivery limits, not test passes.

The committed welcome montage from 22 October was inspected as historical context only. It predates the audited changes and is not a current before/after comparison.

## Apply and native acceptance

Use a clean, complete checkout of the real repository. The patch contains only the candidate changes after the pinned baseline; it does not include the synthetic snapshot commit.

```bash
git switch -c audit/frontend-review-2026-10-25 85266305abe8605e6c31bf183499579ba99d6cec
git am /path/to/Songlass_frontend_fixes_2026-10-25.patch
./gradlew --offline -q :core:testAndroidHostTest :designsystem:testAndroidHostTest :androidApp:assembleDebug :androidApp:lintDebug
```

The existing Android gate above must run in the project's configured toolchain. It is a pending step, not a result of this audit. Check shared iOS compatibility separately where the toolchain is available, following the repository's policy.

Prioritize native review in this order:

1. All three themes, light/dark, ordinary and 200% text, with narrow and short windows. Check welcome reachability, long English/Italian segments, tags, album rows, category actions, and playlist edit rows.
2. Bright/white artwork in Material cards/carousel and the compact Liquid widget. Observe full-size and compressed carousel states and large-text poster captions.
3. Shuffle/repeat announcements, Material icon-button names/roles, Liquid keyboard focus, disabled switches, and shared album/folder tile feedback.
4. Playlist dragging through alternating short/tall rows, unavailable/filtered tracks, viewport boundaries, and width changes; verify accessible Move up/down and Remove.
5. Miuix navigation cancellation, keyboard/RTL behavior, launcher pressed states, and release performance on the target phone.

Visual approval should follow this native pass. The source fixes improve concrete problems; they cannot establish that every screen looks balanced, every transition is smooth, or every interaction feels correct.
