# Xiaomi / Miuix platform study — 21 October 2026

Private visual references for Songlass. These images remain outside app resources and distributable assets. No third-party source code, shader, font or icon artwork was copied into the application. The collection contains **six image files**, inspected after download; comparison montages include multiple complete screens and control states.

## Version and provenance boundaries

- **HyperOS 4 is verified on Xiaomi’s mainland-China official product page**, whose retrieved title is “小米澎湃OS 4｜Xiaomi HyperOS 4”. It includes a beta rollout section and scopes availability to mainland China. See [the original page](https://hyperos.mi.com/) and [the compact retrieval record](hyperos4-version-evidence.json). The saved File Manager image is an **official marketing poster**, not independently verified as a real-device capture. The web-search fetch timed out; direct HTTPS retrieval succeeded.
- **Xiaomi’s global product page still identifies HyperOS 3** at retrieval: [global HyperOS page](https://www.mi.com/global/hyperos/). This is a regional/version distinction, not a basis for relabeling older screenshots.
- The official Xiaomi 14T support montage shows real system-screen content with instructional overlays; the source **does not disclose the exact OS build**. It must not be called HyperOS 4.
- Miuix is a separate Compose UI library. Its example screenshots below are official **project** references, not Xiaomi system screenshots. Their repository revision is pinned, but the app build visible in those screenshots is unknown. Songlass currently pins Miuix **0.9.4**; live documentation may describe newer APIs.
- SukiSU is supplementary app inspiration. Its screenshot visibly identifies Manager **v4.2.0 (40986-5)** on a OnePlus Ace 3. It is a user attachment to a project issue about a CI build, not an official Xiaomi design specification. Its customized typeface should not guide Songlass typography.

## Images

| File | Content and appearance | Canonical source / version |
|---|---|---|
| [xiaomi-14t-system-navigation-official.jpg](xiaomi-14t-system-navigation-official.jpg) | Annotated light-mode montage: Settings, Home screen settings, System navigation, choice previews and switches | [Xiaomi 14T support](https://www.mi.com/global/support/faq/details/KA-509311/); exact OS build undisclosed |
| [hyperos4-file-manager-official-marketing.webp](hyperos4-file-manager-official-marketing.webp) | Light File Manager product poster; large title, actions, grid, floating destination bar | [Xiaomi HyperOS 4 CN](https://hyperos.mi.com/); marketing image, device/build unknown |
| [miuix-upstream-001.webp](miuix-upstream-001.webp) | Four complete example views: neutral light/dark and dynamic-color variants; large title, search, grouped rows, bottom navigation | [Pinned Miuix README](https://github.com/compose-miuix-ui/miuix/blob/6d8419f287d964f7483f777e7db6e3341086db61/README.md); screenshot build unknown |
| [miuix-upstream-002.webp](miuix-upstream-002.webp) | Four complete views: checkbox, switch and dropdown states, compact toolbar title | Same pinned Miuix revision |
| [miuix-upstream-005.webp](miuix-upstream-005.webp) | Four complete views: vertical sliders, TabRow selection, icon styles, compact title | Same pinned Miuix revision |
| [sukisu-4.2.0-home-dark-user-capture.png](sukisu-4.2.0-home-dark-user-capture.png) | Dark home page, large title, grouped status/value rows; no app navbar visible | [SukiSU issue #988](https://github.com/SukiSU-Ultra/SukiSU-Ultra/issues/988); Manager v4.2.0 (40986-5) visible |

`manifest.json` records direct asset URLs, canonical source pages, dimensions, byte sizes, exact provenance, limitations and SHA-256 values. Images are unmodified downloads. The Xiaomi support asset has a `.png` URL but a JPEG payload; only the local extension was corrected.

## Applicable design decisions

The observations below describe what is visible. Proposed dimensions are Songlass adaptations, not measurements claimed to be Xiaomi specifications.

| Area | Observed / documented evidence | Application to Songlass audio overview and queue |
|---|---|---|
| Header and toolbar | Miuix 001 shows a large left title; 002/005 show a compact centered title after the content has moved. Xiaomi support shows large and compact states. The official TopAppBar docs support both sizes and scrolling behavior. | Keep one strong title plus a smaller summary. In an overlay with a custom large header, omit a duplicate built-in title. Use a native icon action for dismissal. A sheet does not need a second screen-sized blank title region. |
| Group surface | Miuix 001/002 show a single neutral rounded container for several related rows, with modest gaps between groups. Dark groups remain visibly separate from the black/dark canvas. | Group EQ/output-related destinations together and playback behavior together. Preserve a single group surface rather than wrapping every label/value in nested cards. Songlass Settings groups use 20 dp; the existing MiuixGroup reused by Audio uses 24 dp. These are component-specific adaptations, not measurements claimed for Xiaomi. |
| Row hierarchy | Labels are stronger than summaries; values and chevrons align at the trailing edge. Longer summaries sit beneath labels. Icons are optional, not required on every row. | Show the actual current EQ/output/ReplayGain/crossfade value. Reflow longer values below the title. Preserve the entire row as the navigation target and avoid a second redundant chevron target. |
| Spacing | In Miuix 001, group outer insets are visually about 3% of each panel width, with text further inset. Section labels align with the group’s inner text. Exact display density is unknown. Docs specify BasicComponent default inner margin 16 dp; Card inner margin 0 and radius 16 dp. | Use existing 16–18 dp horizontal row padding and roughly 16–24 dp between semantic groups as a starting adaptation. Let summaries and large fonts determine height; do not infer fixed dp heights from screenshot pixels. |
| Selection | Miuix 002 shows clear checked and unchecked controls; 005 shows a restrained tonal selected tab. Xiaomi’s preview selection uses an outline plus a colored label. | Keep native Miuix radio/switch/tab affordances with text labels. Selection needs a shape/state cue as well as color. Disabled controls must remain distinguishable from merely unselected ones. |
| Navigation | Miuix example screens use a conventional bottom bar with labels. The HyperOS 4 File Manager poster uses a floating capsule plus separate Search. These are different contexts. | Preserve existing Songlass destination navigation. Use the poster only as evidence for visual hierarchy and compact selection, not proof of required gesture/blur behavior. Do not introduce a new navbar inside an audio settings sheet. |
| Queue | Miuix grouped rows emphasize related content through surface and text hierarchy. This is a visual principle, not a queue API. | Keep queue count/duration in a quiet summary, give upcoming/previous sections readable headings, and expose Save playlist as a distinct action without presenting it as a selected queue item. |

**Proportions:** the large Miuix title appears approximately 1.7–2 times a primary row label’s visual height; this is a visual estimate. Use Miuix/Songlass typography roles, not an exact pixel conversion. Current row/group implementation was read in `theme-miuix/.../SettingsPresentation.kt`; its 20 dp groups and adaptive trailing values already match these principles.

## Primary documentation consulted

Retrieved 2026-10-21; these are live project documents, not a guarantee that every API exists in pinned 0.9.4.

- [TopAppBar](https://compose-miuix-ui.github.io/miuix/components/topappbar): large/regular title and scrolling modes.
- [BasicComponent](https://compose-miuix-ui.github.io/miuix/components/basiccomponent): title/summary plus leading and trailing content; documented default padding 16 dp.
- [Card](https://compose-miuix-ui.github.io/miuix/components/card): groups related content; documented default radius 16 dp and no extra inner padding.
- [OverlayBottomSheet](https://compose-miuix-ui.github.io/miuix/components/overlaybottomsheet): native dismiss behavior, action slots and insets; requires the Miuix Scaffold popup host. Verify API signatures against the existing dependency.
- [NavigationBar](https://compose-miuix-ui.github.io/miuix/components/navigationbar): standard bar supports multiple label modes; current floating variant is documented separately. Songlass’s labeled glass capsule is its own adaptation.
- [Theme system](https://compose-miuix-ui.github.io/miuix/guide/theme): separate light/dark schemes and dynamic color support.
- [SukiSU official site](https://sukisu.org/): confirms Material/Miuix choice and separate blur/liquid-glass customization. The visible app is not evidence that every Xiaomi control is glass.

## Retrieval limitations

An independent publisher provides an explicitly identified **Redmi Note 15 Pro 5G / HyperOS 3.0.308.0 / Android 16 / Light** sequence: [HowToSimply system-navigation guide](https://howtosimply.com/guides/how-to-switch-between-gestures-and-navigation-buttons-on-a-xiaomi-phone/). Its image downloads returned HTTP 403. The guide and attempted URLs are recorded as **URL-only** in the manifest, with no invented hash or local screenshot. They are not used for measured visual conclusions.

No real-device HyperOS 4 Settings screenshot, dark-mode Xiaomi system Settings pair, or SukiSU floating-navbar capture was verified in this bounded collection. Miuix’s official comparison montages provide the light/dark control evidence. The SukiSU issue attachment is intentionally limited to grouped app content, and does not establish a normative standard for type, colors or navigation.

## Checksums

All images were opened visually and decoded successfully. Values below identify the downloaded bytes, not screenshots of Songlass.

| File | SHA-256 |
|---|---|
| `xiaomi-14t-system-navigation-official.jpg` | `36cda596a4b3dd799ca7e55a57bbfea588cbbf23012145a69d40fdfba6af4c70` |
| `hyperos4-file-manager-official-marketing.webp` | `07bc74abf0104a6c4525369ffe9e9c20ce4153bf35af54e43e16f6fd4416ffe8` |
| `sukisu-4.2.0-home-dark-user-capture.png` | `e7f8df8907b953f21bda994deababb8285ba44726f65b0953095b9c031293982` |
| `miuix-upstream-001.webp` | `f76aa5d052e67bfa71a8e37e297e46775004ea4e81cef59379b513177dbbcc15` |
| `miuix-upstream-002.webp` | `0565a6840875e7f9cd507b662d8ad690747d1dcb37b5c59de24c98dfad3c823f` |
| `miuix-upstream-005.webp` | `1e0529213f60fe1a8db9023ec9c87819114900cf9aa529ad418c2f3c4cc6a78a` |
