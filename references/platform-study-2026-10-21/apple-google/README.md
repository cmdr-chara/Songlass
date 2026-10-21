# Apple / Google platform study — 2026-10-21

Eight unchanged images from official Apple and Google pages, selected for Songlass player, queue, navigation and settings work. These are private study references outside the app assets. They are not Songlass captures, mockups generated for this project, or permission to redistribute another company’s artwork. Do not copy the images, logos, icons, album covers, UI source code or proprietary assets into Songlass.

## Version and provenance

- **Apple:** the four screenshots come from the iPhone User Guide with **iOS 26 selected**, verified in each page’s HTML. The source pages use the explicit `/26/ios/26` path. They identify the major version, not an exact 26.x build. These are official documentation images in an iPhone frame; they are not device captures made during this task. Manuals can be revised after the original OS launch.
- **Google:** the May 13, 2025 launch composite illustrates **Material 3 Expressive for Android 16**. It contains design examples and must not be described as a screenshot of a single shipping Google app. The three Pixel 9 Pro images come from the **September 3, 2025 rollout announcement**, which explicitly announces M3 Expressive for Pixel 6 and newer and Pixel Tablet. They are official product UI marketing images, not independently captured runtime evidence. No build number is supplied.
- **Current versus historical:** this study deliberately pins the approved iOS 26 / Android 16 visual baseline. Searches on retrieval day also return iOS 27 material and later Android changes. A current unversioned support page is not evidence of what shipped in iOS 26; the explicit version paths matter.
- Retrieval date: **2026-10-21 UTC**. Original bytes are preserved, with a complete SHA256 in every filename. `manifest.json` records source pages, exact image URLs, ownership, sizes, appearance observations, and provenance. `SHA256SUMS` verifies the files.

## Image index

Appearance describes what is visible; an artwork-tinted or dark-looking screen does not prove the device’s system theme setting.

| Image | Native size | Observed appearance | What to study |
|---|---|---|---|
| [Apple Music · Library and MiniPlayer](apple-01-library-miniplayer-644e521feacf0c8a14a0f4efe25a1e413eee8b07d97ef205d2812b20a5712a91.png) | 814 × 1008 | Light content, translucent navigation | Full phone screen plus original callout. Separate Search, grouped navigation, MiniPlayer above it. |
| [Apple Music · Now Playing](apple-02-now-playing-34f8e12b762269e58e455680e5cb1fd2f9b3708ba2a0153bd25be9d2b23278de.png) | 490 × 1008 | Artwork-tinted canvas; system appearance unspecified | Large cover, title/artist, small secondary actions, progress, transport, volume and three bottom actions. |
| [Apple Music · Queue](apple-03-queue-8c0d946a9528f2f103d33badb7e163d269b54f9599b1517a3bbcb742d059ced1.png) | 490 × 1008 | Artwork-tinted canvas; system appearance unspecified | Compact current-track summary; dedicated queue actions; editable rows; transport remains in place. |
| [iPhone · Settings](apple-04-settings-2501f91a6374f3fc241a76c1af3ee6a3db06e14a696ada449f55fa4f76369eec.png) | 490 × 1008 | Light | Opaque grouped rows, leading category icons, trailing values, separators and bottom search. |
| [Material 3 Expressive · launch examples](google-01-m3e-overview-8504ac8dbf9b6e35d6a680113b64c3fed9a831c79289884c1f7ed872fd2c630f.webp) | 2096 × 1182 | Light and dark examples in a composite | Official design illustration, not a full screen or evidence that each example app shipped. Includes media slider and transport details. |
| [Pixel 9 Pro · incoming call](google-02-pixel-drop-31a6f702645db43120ebb81177ba46bcd8a2b85153187452573b3c7dba6a30a3.webp) | 523 × 1080 | Photo with light controls; system appearance unspecified | Full phone marketing image; legible pale control surface over a detailed image. |
| [Pixel 9 Pro · lock screen](google-03-pixel-drop-e3a07c4a09406bd59326fde3b685b7dac79e1df0622027336fa21618599768da.webp) | 523 × 1080 | Green tonal background; system appearance unspecified | Full phone marketing image; color relationships across clock, background and controls. |
| [Pixel 9 Pro · Quick Settings and notifications](google-04-pixel-drop-86dd83cc79d582fdd37ec41b7a87f5421572c12b29d921e198bcf91c680fe24a.webp) | 523 × 1080 | Dark tonal surfaces; system appearance unspecified | Full phone marketing image; selected tile emphasis, grouped cards, mixed shapes and clear secondary actions. |

### Source observation worth preserving

The official Settings screenshot visibly places its search field at the **bottom**, although its source alt text says “at the top.” The image, the selected iOS 26 version and the source URL were checked independently. Do not turn that stale alt text into a layout requirement.

## Actionable principles for Songlass

### Liquid: keep content stable and controls distinct

Apple’s materials guidance separates a floating functional layer from the content layer. In Songlass, reserve the expressive optics for the established navigation, MiniPlayer and relevant controls. The queue’s titles, track metadata and Settings groups need a quiet, readable foundation. A thick rounded translucent card around every row would lose the hierarchy visible in the Apple Music and Settings references. This is a design recommendation grounded in [HIG Materials](https://developer.apple.com/design/human-interface-guidelines/materials) and [Meet Liquid Glass](https://developer.apple.com/videos/play/wwdc2025/219/).

The existing approved **separate Search, bridge/fusion, draggable selection, scroll collapse and artwork transition remain requirements**. The official [software-design announcement](https://www.apple.com/newsroom/2025/06/apple-introduces-a-delightful-and-elegant-new-software-design/) confirms the general pattern of shrinking the tab bar during forward scrolling and expanding it when returning. It does not prescribe Songlass’s exact geometry, thresholds or Compose shader parameters.

### Player and queue: preserve orientation while changing density

Compare Apple images 02 and 03: the same artwork-derived environment and lower transport controls persist while the upper part changes from large art to a compact track summary and queue. For Songlass, keep the identity of the current track and access to playback clear when opening the queue. Queue manipulation should have its own understandable row actions and reordering affordance; a visible reorder handle must have an equivalent accessible action. The underlying reference is the [versioned Music controls guide](https://support.apple.com/guide/iphone/iph676daac9b/26/ios/26) and [versioned queue guide](https://support.apple.com/guide/iphone/ipha4521ef7d/26/ios/26). The accessible-action recommendation is an adaptation for Songlass, not a claim visible in a screenshot.

### Settings: group by task, with quiet rows

The [versioned Settings reference](https://support.apple.com/guide/iphone/iph079e1fe9d/26/ios/26) shows a clear page heading and groups separated by space. Within groups, the trailing value communicates a current choice; navigation and toggles use different affordances. Preserve Songlass’s source order, controls and behavior while tuning group rhythm and baseline alignment. Do not force a decorative optical layer behind preference text. At large text sizes, allow titles and values to wrap or stack rather than compressing type. These are implementation recommendations informed by the reference, not measurements extracted from it.

### Material: use semantic system colors and purposeful expression

The [Google launch announcement](https://blog.google/products-and-platforms/platforms/android/material-3-expressive-android-wearos-launch/) describes dynamic color, responsive components, typography and spring motion as related parts of the design. Pixel image 04 shows their practical hierarchy: the selected tile has a much stronger tonal fill, surrounding controls have calm contrast, and notification groups use shape and spacing. For Songlass, give Play and selected queue actions clear emphasis, keep secondary actions quieter, and let the phone’s palette carry through player, queue and settings. Do not replace the approved **phone-derived dynamic color** with the album color. Artwork can remain visually rich without changing the semantic UI roles.

The [Android Developers Material 3 guide](https://developer.android.com/develop/ui/compose/designsystems/material3) documents paired foreground/container color roles and separate light/dark schemes, with dynamic color derived from the user’s wallpaper. Its Reply examples are component documentation, not Pixel Settings screenshots. Use those semantics to evaluate Songlass contrast; do not sample fixed purple values from a marketing image.

### Accessibility: verify state without relying on the optical effect

Apple’s [WWDC25 session](https://developer.apple.com/videos/play/wwdc2025/219/) describes adaptation for reduced transparency, increased contrast and reduced motion. Songlass’s custom cross-platform components must implement equivalent outcomes explicitly; they do not inherit UIKit behavior automatically. Keep the existing reduced-motion and reduced-transparency paths. Check selection, disabled state, playback status and focus using text, symbols and shape as well as color; ensure the queue and Settings remain understandable in the solid fallback. Motion should reveal continuity and state, not be the only way to find an action.

## Documentation references and URL-only entries

| Reference | Verified scope | Why retained |
|---|---|---|
| [Apple HIG Materials](https://developer.apple.com/design/human-interface-guidelines/materials) · [Markdown](https://developer.apple.com/design/human-interface-guidelines/materials.md) | Current guidance retrieved 2026-10-21; not tied to an iOS 26 point release | Distinguishes Liquid Glass from content materials; regular and clear variants; legibility considerations. |
| [HIG image metadata](https://developer.apple.com/tutorials/data/design/human-interface-guidelines/materials.json) | Official metadata lists `materials-ios-liquid-glass-over-dark` and `materials-ios-liquid-glass-over-light` | Paired regular-glass control examples on different backgrounds. Relative image paths could not be resolved (HTTP 404 in attempted official locations), so no local images or invented captures are supplied. These are background examples, not paired full-screen dark/light screenshots. |
| [Meet Liquid Glass, WWDC25](https://developer.apple.com/videos/play/wwdc2025/219/) | 2025 design presentation | Functional layering, variants, adaptivity and accessibility; useful motion evidence. |
| [iOS 26 update notes](https://support.apple.com/en-us/123075) | iOS 26.1 adds a more opaque tinted option | Later accessibility/appearance changes should not be attributed to the original June 2025 preview. |
| [Material 3 Expressive launch](https://blog.google/products-and-platforms/platforms/android/material-3-expressive-android-wearos-launch/) | 2025-05-13 preview for Android 16 / Wear OS 6 | Official source for the launch composite and design intent. |
| [September 2025 Pixel Drop](https://blog.google/products-and-platforms/devices/pixel/september-2025-pixel-drop/) | 2025-09-03 rollout | Actual rollout context for the three Pixel 9 Pro product images. |
| [Material Design 3 in Compose](https://developer.android.com/develop/ui/compose/designsystems/material3) | Current technical documentation | Dynamic color, light/dark schemes, semantic container/foreground roles. No code was copied into Songlass. |
| [Material sliders](https://m3.material.io/components/sliders/overview) | Official component documentation; JS page | Follow-up reference for the expressive seek and volume controls; no additional image downloaded. |

## Limits and next visual verification

- No independently verified full **Pixel Settings app** screenshot was found in this bounded official collection. Pixel Quick Settings is explicitly labeled as such; it must not stand in for the Settings app.
- There is no matched light/dark pair of the same full screen. Apple Settings and Library are light; Music is artwork-tinted. Pixel Quick Settings has dark tonal surfaces. This is insufficient to claim both app themes have been validated.
- Marketing composites establish design direction, not exact measurements, touch-target bounds, all states or real-device performance. The reference archive does not establish that Songlass matches any screenshot.
- The current implementation should still be reviewed on actual Songlass screens in each look and appearance, with long titles, large type, empty/error/loading states, queue editing and reduced motion/transparency. This is a scoped acceptance recommendation, not a claim that those checks have run.
- The existing `CLAUDE.md`, Liquid/Material settings frontend and cached `references/material-glass/INDEX.md` were read. Older third-party concepts and app screenshots were not reclassified as official references.

No application source, dependencies, runtime behavior or existing references outside this folder were changed. No commit or publication was performed by this mission.
