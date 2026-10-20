# Songlass

Local music player for Android and iOS, built with Kotlin and Compose Multiplatform.
Three interface styles: Liquid Glass, Material Glass and Miuix.

**Private development repository.** Android playback is implemented; iOS runtime/audio integration
still requires a Mac and remains on the roadmap. A successful shared iOS compilation is not an iPhone test.

## Start here

- [CLAUDE.md](CLAUDE.md): project architecture, decisions, contributor instructions and verification history.
  Coding agents should read this before changing code.
- [Current roadmap](docs/ROADMAP.md): existing features, next work and acceptance criteria.
- [Poweramp research](docs/research/poweramp-2026-10-20.md): observed features and UI references.
- [Settings search implementation and checks](docs/verification/settings-search-2026-10-20.md):
  bilingual search, focused navigation and verification of roadmap block 1.
- [Private references](references/README.md): source notes and local screenshot galleries.
- [Test music](test-media/README.md): small representative collection, local lyrics and emulator instructions.

## Build and checks

Use the Gradle wrapper, a compatible JDK and Android SDK. Current versions and platform requirements
are recorded in `CLAUDE.md` and `gradle/libs.versions.toml`. Configure your Android SDK via the usual
local `local.properties` or environment variables; do not commit machine paths or credentials.

```bash
./gradlew :androidApp:assembleDebug
./gradlew -q :core:testAndroidHostTest :androidApp:lintDebug :shared:compileKotlinIosArm64
```

Debug APK: `androidApp/build/outputs/apk/debug/androidApp-debug.apk`.
For local emulator commands use `ANDROID_SERIAL=emulator-5554` so a connected physical phone is not targeted.
Do not change the user's emulator/device setup without checking the current project notes.

## Modules

- `core`: platform-independent models, library, queue, audio settings, lyrics and tests.
- `designsystem`: shared UI contracts and foundation.
- `theme-liquidglass`, `theme-materialglass`, `theme-miuix`: the three visual languages.
- `shared`: shared screens and application wiring.
- `androidApp`, `iosApp`: platform implementations and entry points.

## Private material

The owner explicitly requested versioning the design references and selected test music here.
They retain their original rights and are not redistributable Songlass assets. They are outside app
resources and must not be bundled into release artifacts or copied into a future public repository.
Before publishing publicly, prepare an inspected export and review both content and history.
Local caches, generated build output, signing credentials and the full personal music library are excluded.

