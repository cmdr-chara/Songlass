# Search field focus after a long result list — 2026-10-21

## Observed source defect

`SearchScreen` registered the Search-button focus effect inside the search field's lazy list item. Once a long result list scrolls that item out of composition, an additional `AppState.selectTab(Search)` request has no active effect to handle it. The root Search destination and its scroll state do not change on that repeated tap.

Reproduction to verify on Android: Liquid Glass → Search → a query with many songs → Songs filter → scroll beyond the field → tap the already-selected Search button. The previous source cannot scroll or focus the detached field.

## Change

The effect now belongs to the screen. It consumes each explicit Search-button request once, waits for list measurement, scrolls to the field, waits for its visible layout and one frame, then requests focus and the keyboard. Reduce Motion uses an immediate scroll; other users get the existing list animation. Leaving the root, opening an overlay/player, changing style, a newer request, or a user-interrupted scroll prevents an obsolete request from focusing a hidden screen.

A small `AppState.consumeSearchFocusRequest` hook remembers consumption across navigation to results and Back. Material Glass and Miuix consume the activation without opening the keyboard; returning from an album or artist does not replay an old activation. Query, filter, result ordering, playback and artwork prefetch remain unchanged.

## Verification and limits

- Reviewed the callback path from `AppState.selectTab`, the screen lifetime, and the existing shared SearchField attachment.
- `git apply --check` for the standalone screen patch and root hook; whitespace check passes.
- No project dependency added. No Gradle or runtime execution in this isolated handoff.
- Required native checks remain: deep-scroll repeated Search tap; navigation away during scroll; Back from album/artist without an extra keyboard; two rapid Search taps; opening mini-player during focus; Reduce Motion; three looks, light/dark, large text and IME insets.
- This report does not claim native focus, animation or accessibility validation.

## Coordinator integration

The frozen screen and AppState hook were integrated with the UI audit. The full gate passed:
812 core +36 design-system tests, lint 0 errors /19 warnings, shared iOS Arm64 and debug APK.
The two additional lint warnings are detached widget measurement glyphs, documented in
[the UI report](ui-accessibility-audit-2026-10-21.md); no lint checks or tests were disabled.
Source review confirms the effect is screen-owned, the request is consumed once and live
navigation/player/overlay checks precede focus. Native keyboard/gesture checks above remain open.
