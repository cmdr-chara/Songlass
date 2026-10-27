# Liquid Home scrolling — 26 October 2026

On the POCO 24095PCADG, using the existing local debug build at `d20b2cb`, the dark Liquid Home and the user's existing library, we measured two down/up swipe pairs per sample. The initial screen and player state were kept the same; graphics counters were reset for each sample. The phone's display reported 120 Hz. These are debug-build `gfxinfo` summaries, not a production benchmark or a complete diagnosis of perceived input latency.

| Build, run order | Per-sample frame-time p95 | Per-sample GPU-time p95 |
| --- | --- | --- |
| Existing build, A1 | 9, 11, 11 ms | 2, 2, 2 ms |
| Experimental effect reuse, B | 14, 14, 12 ms | 2, 2, 2 ms |
| Existing build reinstalled, A2 | 14, 13, 13 ms | 2, 2, 2 ms |

The drift in A makes the comparison inconclusive; it does not establish an improvement or a causal regression. A short Android trace on A showed RenderThread `DrawFrames` p95 6.56 ms and main-thread traversal p95 2.54 ms, but does not isolate the cost of the glass or cover loading. The experimental change reused the navigation `RenderEffect` only when its uniforms were identical, while continuing to record the backdrop. It was discarded because its benefit was not demonstrated. The original APK was reinstalled without clearing app data and its SHA-256 matched the pre-experiment APK.

The previous measurement covers only this Home gesture, dark Liquid, without a playing mini-player, using a debug APK. Other screens, long flings, playback, theme variants, input latency, thermal effects, and release-build behavior remain unverified. Phone screenshots, traces, and app/library data are intentionally not included in the repository.

## Follow-up: real-finger reproduction and candidate

A faster synthetic gesture exposed slow UI-thread composition/measurement while Home shelves entered the viewport, but its A/B gesture rates and distances were not comparable. The user then reproduced the problem with a finger on the existing APK. During six grouped gestures, an Android `atrace` capture recorded 286 touch callbacks; during contact, the observed UI-thread `Choreographer#doFrame` wall times were p95 64.73 ms and max 157.93 ms. These are instrumented UI-thread slices, not direct display-presentation latency; the trace does not distinguish CPU time from scheduling or GC. RenderThread `DrawFrames` p95 was 7.53 ms in that same contact interval. The observed trace supports a composition/measurement bottleneck, without identifying one sole function.

An **uncommitted experiment** gives the shared Liquid/Material Home list a one-viewport ahead and half-viewport behind cache window; this can prepare nested shelves earlier at the cost of retaining/preparing more content. It does not alter artwork or glass effects. Android debug assembly, host tests and lint (0 errors, 18 warnings) passed. The experimental debug APK was installed without clearing data. Its measured effect is **not established**: synthetic A/B runs traversed different distances and the two candidate trace windows did not capture the user's gesture. A second real-finger comparison, memory assessment, visual checks and iOS/runtime coverage remain open. Do not report this as a proven fix.

The user reported no perceptible change from this cache-window candidate. It was discarded and the previous debug APK was restored with `install -r`. A same-revision, development-key-signed, R8-optimized release build is being prepared for a separate comparison; no benefit from that build has yet been established.

Follow-up release: the unchanged code at `d20b2cb` was assembled with R8, signed with the existing development certificate and installed using `install -r`. SHA-256 of the installed APK matches the built APK, `d654bbf343dcc193247ec8e3cb59690d3f388a8b5a3d8c1f86db669f23b10589`. The user reported that scrolling is now fluid. This is a subjective comparison on the phone, not a controlled frame-time benchmark or proof of which specific optimization caused the difference. It is a development-signed release **for testing**, not a production-signed package.
