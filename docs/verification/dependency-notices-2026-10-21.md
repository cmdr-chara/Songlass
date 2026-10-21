# Android runtime dependency notices — 2026-10-21

## Scope and status

This is a bounded inventory of the resolved Android release runtime graph,
cached runtime archives, the existing debug APK, and the local license reader
prepared in the About implementation. It does not certify legal compliance and
does not claim that every resolved class survives release R8 optimization.

The inventory found three concrete text omissions: the library NOTICE files for
`kotlinx.coroutines` and `kotlinx.serialization`, and the BSD 3-Clause text for
the ThreeTenBP-derived part of Kotlin's standard library. New local assets have
been prepared for these notices, a versioned component inventory, the exact
Material Color Utilities module license, and a supplemental Boost license.
Existing AutoEQ, Miuix and TagLib notices are unchanged.

**Integrated status:** all six new assets and the About/AppInformation reader are
included in main's RELEASE08 implementation. The final clean gate passed 675 core
tests, Android lint (0 errors, 16 warnings), shared iOS compilation and debug plus
minified release APK/AAB builds. Fourteen notice files (12 Android, 2 shared AutoEQ)
were checked by exact path, byte count and SHA-256 in the final release APK and
the universal test APK derived from the same AAB. Artifact identities and the
remaining native/store checks are in the [release report](android-release-readiness-2026-10-21.md).
The inventory method below preserves the earlier investigation evidence; no native
license-reader UI execution or legal certification is claimed.

## Evidence and method

The parent ran `:androidApp:dependencies --configuration releaseRuntimeClasspath`.
Its complete output is saved in
`/workspace/scratch/29795b3c4745/evidence/release-runtime-dependencies-2026-10-21.txt`.
SHA-256: `85739e361b8effed84ee3b72a680579273df3af5753123fb17b1a80c992028d1`.

Selected versions were taken from that graph, including `->` resolution, rather
than from every version present in the Gradle cache. Constraint-only `(c)` rows
and project nodes were not counted as independent binaries. The resulting
inventory contains 168 coordinates, with 104 cached AAR/JAR archives. Eighty
coordinates have class or native-library payloads. POMs were available for all
168 coordinates; Guava and failureaccess inherit their Apache declaration from
their parent POMs. Empty KMP forwarding archives and BOMs are not presented as
additional shipped implementations.

Both outer archives and nested JARs were inspected for LICENSE/NOTICE/COPYING
text. This found 71 text entries, including nine inside nested JARs. Neither of
the two kotlinx NOTICE files nor the ThreeTenBP license was present in those
archives. The source texts added below were obtained from the exact upstream
version tags, and their bytes were verified against the Git blob identifiers.

The independently inspected debug APK was 51,417,788 bytes, SHA-256
`d452c505a1e21cf3bbf040c8cacc07c98439374bb5ce45dee9bcc696abc99750`.
Its DEX **class definitions**, rather than merely references, include:

- `com.materialkolor.hct.Hct` in `classes22.dex`.
- `kotlin.time.Instant`, `kotlin.math.MathKt__MathJVMKt`,
  `kotlinx.coroutines.Job` and `kotlinx.serialization.KSerializer` in `classes23.dex`.

This proves inclusion in this debug APK only. The release runtime dependency
graph proves selected build inputs; final release retention still requires an
actual release artifact inspection.

Scratch evidence is retained under
`/workspace/scratch/29795b3c4745/evidence/dependency-notices-2026-10-21/`:

- `resolved-runtime-inventory.json`: exact coordinates, POM provenance, archive
  paths, SHA-256 values, class/native payload counts and outer license entries.
- `inspect-nested-notices.py`, `all-artifact-notices.json`, `all-artifact-texts/`:
  reproducible nested-archive inspection and extracted text.
- `inspect-apk-notices.py`, `debug-apk-notices.json`: APK fingerprint, entries,
  native library list and a small DEX definition parser.
- `github-source-responses.json`, `github-source-provenance.json`,
  `github-source-texts/`, `new-bundled-notices.json`: exact upstream text and
  Git-blob/SHA-256 verification, including the newly packaged files.

## Findings and corrections

### 1. kotlinx library NOTICE files were absent

The exact upstream coroutines 1.11.0 and serialization 1.7.3 releases contain
NOTICE files explicitly referring to Apache section 4(d) and their respective
libraries. The pre-change APK contains their code, but neither notice. The
existing generic Apache texts do not contain these notices.

Added unchanged original texts:

- [coroutines NOTICE, 1.11.0](https://github.com/Kotlin/kotlinx.coroutines/blob/1.11.0/license/NOTICE.txt)
  as `androidApp/src/main/assets/licenses/kotlinx-coroutines-NOTICE.txt`.
- [serialization NOTICE, 1.7.3](https://github.com/Kotlin/kotlinx.serialization/blob/v1.7.3/license/NOTICE.txt)
  as `androidApp/src/main/assets/licenses/kotlinx-serialization-NOTICE.txt`.

The upstream spelling and copyright years were preserved, including the
serialization notice's original `kotlix.serialization` spelling in its banner.
No new service or network request is needed to read either notice in the app.

### 2. Kotlin includes a BSD-licensed runtime portion

The Kotlin 2.4.21 [license inventory](https://github.com/JetBrains/kotlin/blob/v2.4.21/license/README.md)
identifies `libraries/stdlib/src/kotlin/time` as derived from ThreeTenBP.
The exact [Instant.kt header](https://github.com/JetBrains/kotlin/blob/v2.4.21/libraries/stdlib/src/kotlin/time/Instant.kt)
confirms that origin. `kotlin.time.Instant` is actually defined in the inspected
debug APK. The [original BSD 3-Clause text](https://github.com/JetBrains/kotlin/blob/v2.4.21/license/third_party/threetenbp_license.txt)
requires its copyright, conditions and disclaimer with binary redistribution.
That text was absent from the app's prior license files.

Added `androidApp/src/main/assets/licenses/kotlin-threetenbp-BSD-3-Clause.txt`,
byte-for-byte from the exact Kotlin release. This is a runtime attribution,
not an attribution for the compiler, Gradle or a test-only library.

### 3. MaterialKolor's generic POM license is not the module license

`com.materialkolor:material-color-utilities-android:5.0.1` declares MIT in its POM.
The exact version's [README license section](https://github.com/jordond/MaterialKolor/blob/5.0.1/README.md#license)
explicitly identifies `material-color-utilities` as Apache 2.0. The module's
[own LICENSE](https://github.com/jordond/MaterialKolor/blob/5.0.1/material-color-utilities/src/commonMain/kotlin/com/materialkolor/LICENSE)
contains that license and Google LLC's 2021 copyright.

The app resolves this module, not the separate `material-kolor` Compose wrapper.
Therefore the inventory identifies the port and its Apache module license;
it does not invent a missing MIT obligation based only on inherited/generic POM
metadata. Added the module's complete original license as
`androidApp/src/main/assets/licenses/material-color-utilities-APACHE-2.0.txt`.
It also supplies a complete Apache text to the proposed additional-components
reader, without changing the existing Apache assets.

### 4. Additional component visibility and the Boost supplement

The prepared About implementation offers only AutoEQ, Miuix and TagLib. Its
wording says “included” notices and does not promise an exhaustive inventory;
the missing component listing is an improvement, not proof that every other
Apache library violated a notice condition. Generic Apache license texts were
already packaged.

Added `third-party-NOTICE.txt` listing the resolved runtime component families
and versions, their source projects, and the Kotlin third-party portions. The
inventory includes AndroidX Graphics Path because its native library is present
alongside TagLib in all four debug APK ABIs. There is no evidence here supporting
a separate Skia/BSD claim for that library; its resolved POM declares Apache 2.0.

Kotlin's inventory also identifies Boost-derived JVM special math functions.
The exact [Boost license](https://github.com/JetBrains/kotlin/blob/v2.4.21/license/third_party/boost_LICENSE.txt)
was added as `kotlin-boost-LICENSE.txt` to make the runtime portion's terms
available. That license itself has an object-code exception to its reproduction
condition. This supplemental addition is not reported as a proven binary-notice
violation. Kotlin's compiler-specific NOTICE and compiler-only third-party
licenses were deliberately excluded from app resources.

## Local reader integration

The parent-authorized follow-up copied the frozen six-file About implementation
from the markers checkout and added one item to the existing common
`LicenseReader` in `shared/.../ui/AboutScreen.kt`. It retains themed typography,
selectable paragraphs, a lazy list, loading/error/retry states and back
navigation to the same About state. The platform `AppInformation` reads Android
assets off the main thread. There is no new route or theme branch.

The Android-only `BundledLicense.OtherOpenSource` item, labelled
“Other open-source components” / “Altri componenti open source”, reads:

1. `third-party-NOTICE.txt` as Notice.
2. `kotlinx-coroutines-NOTICE.txt` as Notice.
3. `kotlinx-serialization-NOTICE.txt` as Notice.
4. `kotlin-threetenbp-BSD-3-Clause.txt` as a BSD 3-Clause document.
5. `kotlin-boost-LICENSE.txt` as a Boost Software License 1.0 document.
6. `material-color-utilities-APACHE-2.0.txt` as an Apache 2.0 document.

The BSD 3-Clause and Boost document headings and the new item title/summary are
localized in English and Italian. Original legal texts remain untranslated.
The existing three notice entries are retained. The iOS implementation still
offers only its available shared AutoEQ resources; it does not advertise the
Android-only assets. This mission does not inventory the final native iOS
framework's dependencies.

The two base `strings.xml` files were copied from current main; only
`about_privacy_body` and `about_tags_body` were changed. The privacy text scopes
the automatic cloud-backup/device-transfer exclusions explicitly to Android
and explains unencrypted exports to the user-selected provider. It must ship
together with the Android manifest/XML policy from the release-readiness
mission. It does not describe a change to iOS system backup. The tag text explains
retained local recovery copies, verified export and explicit closure without
claiming that closure repairs or replaces the music file. The parent owns the
global recovery-panel wiring after the tag-recovery integration.

## New asset provenance

The following five upstream documents match their Git blobs exactly. The
component inventory is Songlass-authored metadata derived from the graph and
sources above; it does not replace any original license text.

| New asset | Upstream Git blob | SHA-256 |
|---|---|---|
| `kotlinx-coroutines-NOTICE.txt` | `fbb2395ad6cc826c73525a1284e26cb40852269f` | `1ab6de67ef738bffae63f9aa6a8798a35e87341c83ea28d09c8dc8ca6993232a` |
| `kotlinx-serialization-NOTICE.txt` | `ee516ec09649791af5ff26c0346e748a881cacb7` | `ec77bba5c852830abfdefcdefbf4a22577ff4df79ec323a898d5100ca1d6f8d6` |
| `kotlin-threetenbp-BSD-3-Clause.txt` | `bbed3563e938dd26bdc2daeb5f5cccdd0f03eb61` | `d1bc53b493a3ab387b42717ed5c4b1976a5048996f81154278100bff86d39331` |
| `kotlin-boost-LICENSE.txt` | `127a5bc39ba030c7cb99cc0aedc4f280ffe27310` | `8d8291caf1cee26d23acf3eb67c9f9a2d58f1c681b16a4fbe8cbfb9e3c0b5a9b` |
| `material-color-utilities-APACHE-2.0.txt` | `c3df629aaa04efd6e16106db4ce95b18af5a0c72` | `8ded460ad5bd3ab9082eaa2f7502cc9bb621eaff87cecc55d823f21758707cea` |
| `third-party-NOTICE.txt` | Songlass-authored resolved inventory | `33be96a576eca8d40e45765da8208fefbc2d1ce286d78e5b03da52e59bada424` |

## Verification and remaining work

Completed: selected-graph inventory, POM and parent-POM inspection, outer and
nested runtime archive inspection, debug APK entry/native/DEX inspection,
version-specific primary-source verification, and exact byte/hash comparison
of every imported license or NOTICE. After the reader integration, static checks
also passed for XML parsing, EN/IT resource-key and format-placeholder parity,
absence of duplicate resource names, readability of all twelve Android asset
references and both shared AutoEQ files, iOS's available-only list, and the two
targeted base-string changes relative to current main. Frozen upstream notice
hashes still match. No dependency, packaging exclusion,
signing setting, or existing notice was changed. Private reference material
and test media were not copied into app resources.

The parent still needs to integrate these files, compile/lint both shared
platform boundaries, rebuild the APK, confirm the six new asset entries and
their bytes, and exercise the reader in the app when native runtime is available.
The current sandbox's prior ANRs are not a passing visual/readability test.
Release R8 retention, final release artifact notices and iOS attribution remain
distinct checks; this report does not turn a resolved graph into a release audit.

## Runtime artifact inventory

These 80 coordinates have class or native payloads in cached archives selected
by the release graph. An entry is not a claim that R8 retains every class.
The complete 168-coordinate graph and POM/variant metadata are retained in the
scratch inventory. AndroidX and other generic Apache declarations below are
supported by their selected POMs; the MaterialKolor correction and Kotlin
third-party exceptions are explained above.

| Resolved coordinate | License family | Runtime archive SHA-256 |
|---|---|---|
| `androidx.activity:activity:1.13.0` | Apache-2.0 | `bd4f19a5f00effed0eecad0a310b1f2169b9fc66236a3ba743a222eb77747ee1` |
| `androidx.activity:activity-compose:1.13.0` | Apache-2.0 | `2b5da3033d4924e833868e140c3edfc0c03208710b6b9fb2c9d9a47560ba55fa` |
| `androidx.annotation:annotation-experimental:1.4.1` | Apache-2.0 | `6bd4c7c7476f8260cd3bdbb81183583e93fc9f790c27dea7dc314181cbf87aa0` |
| `androidx.annotation:annotation-jvm:1.10.0` | Apache-2.0 | `ddd072ddbb553178e205517ce777b2f05aa9e412982d9ecb4eedc74f1212f697` |
| `androidx.arch.core:core-common:2.2.0` | Apache-2.0 | `65308a06b1c00ee186cb9e19321383f043b993813f1522c47f4a3e3303bdba41` |
| `androidx.arch.core:core-runtime:2.2.0` | Apache-2.0 | `a1be5e0caa2b07623862af6ae21b3ab0718123245184d0e30dea81b53f990a47` |
| `androidx.autofill:autofill:1.0.0` | Apache-2.0 | `c9468f56e05006ea151a426c54957cd0799b8b83a579d2846dd22061f33e5ecd` |
| `androidx.collection:collection-jvm:1.6.0` | Apache-2.0 | `839fcec147704611a222159fa84e3e062f68eee80caa549ddd1222d5210a13df` |
| `androidx.compose.animation:animation-android:1.12.1` | Apache-2.0 | `4a619ca869b9724e9cf6127ead53d8fb7dd8601a931c4006b15caf5bb3bf19f8` |
| `androidx.compose.animation:animation-core-android:1.12.1` | Apache-2.0 | `29e26959b2c5645c53a42aa8302570bf8cc3644755d6ca97bf1028d08a665b97` |
| `androidx.compose.foundation:foundation-android:1.12.1` | Apache-2.0 | `444749ea7b5a563e530504b9035c87e47ed0fb62b9f7ba00e90af8aa81e6bfb8` |
| `androidx.compose.foundation:foundation-layout-android:1.12.1` | Apache-2.0 | `274370a88621e001417e76c2d862ffad61ebc8ca2d9f151c7b60dd02d65ebe51` |
| `androidx.compose.material3:material3-window-size-class-android:1.5.0-alpha22` | Apache-2.0 | `4d79ec108fc1d661e83b39f77051762ec815f4d545e606752cbf966ab0f8979a` |
| `androidx.compose.runtime:runtime-android:1.12.1` | Apache-2.0 | `1701a61d06d2f6144f2cd8b015abbc5ad6952eacb70c24c208cdfd2bb188dde7` |
| `androidx.compose.runtime:runtime-annotation-android:1.12.1` | Apache-2.0 | `071d6200f5f34ffb5ce69cc19ee8db577c188832bb472779213d4633eca26565` |
| `androidx.compose.runtime:runtime-retain-android:1.12.1` | Apache-2.0 | `6e32111eed0f67ef2ae70c2d9c83cb6bfb54095fe2fb2fdc800febd14d0d7a61` |
| `androidx.compose.runtime:runtime-saveable-android:1.12.1` | Apache-2.0 | `0c83d47820fbc8ffb6e3e49311ccd4755676d6f94bb8c6d8564ab4c799df8779` |
| `androidx.compose.ui:ui-android:1.12.1` | Apache-2.0 | `3f1ae17e237d9dc0a2a0f42cb04b85b8de6e12f67adc5f5c12173fe31e501cb2` |
| `androidx.compose.ui:ui-geometry-android:1.12.1` | Apache-2.0 | `09a23c76f5d52ea5ec61d4a78d4876940f0f033c975e5c604246f89a63532754` |
| `androidx.compose.ui:ui-graphics-android:1.12.1` | Apache-2.0 | `1e6451f05ad569e306e7022b3c41d16aa75080bb2c99b59c4d67e7dbf6f428e7` |
| `androidx.compose.ui:ui-text-android:1.12.1` | Apache-2.0 | `e710a5776966537df09a2e5c4ca1dacc14ca11d7b20a6af16c0e992ddd3aecd3` |
| `androidx.compose.ui:ui-tooling-preview-android:1.12.1` | Apache-2.0 | `e5d8e697fcfda732734e01168296682682d31e085b77ec8245e72badbc673686` |
| `androidx.compose.ui:ui-unit-android:1.12.1` | Apache-2.0 | `97d2bf062395d981435bc8d571b1d5d75587a7f26f3444671b2287f233e18ae7` |
| `androidx.compose.ui:ui-util-android:1.12.1` | Apache-2.0 | `cd47f06626c19a06086e16823a32e49e0a0c7d903451668da2f777d063507aa5` |
| `androidx.concurrent:concurrent-futures:1.2.0` | Apache-2.0 | `4810315a798690b5d3bb40c92bcd41c045fd2c36bbfc50b27cbac3d6a0eda190` |
| `androidx.core:core:1.18.0` | Apache-2.0 | `311d83ac67d394076ec21d12ed2d10a44b59cb2929b7dce00e5a90a93842e37d` |
| `androidx.core:core-ktx:1.18.0` | Apache-2.0 | `c7c511e3df838fcbcb61ace36944de6bb7c10eb597be546974f001119939c85d` |
| `androidx.core:core-viewtree:1.0.0` | Apache-2.0 | `dc1b678d58ebcf2bfa1587be68ff826694ce3d221251b9ef30d4d4b36297e6de` |
| `androidx.customview:customview-poolingcontainer:1.0.0` | Apache-2.0 | `3584102fc49bf399c56e3b7be4bfe12000c46112320cd8cf85cc0a8f93f3e752` |
| `androidx.emoji2:emoji2:1.4.0` | Apache-2.0 | `433febd3434a45667176c76a64f3f205ca6335a6b544c5b5d57f25a38a375242` |
| `androidx.exifinterface:exifinterface:1.3.6` | Apache-2.0 | `1804105e9e05fdd8f760413bad5de498c381aa329f4f9d94c851bc891ac654c6` |
| `androidx.graphics:graphics-path:1.0.1` | Apache-2.0 | `8ca4032b6d79b351f0b59ad4b580eddbb9423e1652f7c958830687f1eee2ec03` |
| `androidx.interpolator:interpolator:1.0.0` | Apache-2.0 | `33193135a64fe21fa2c35eec6688f1a76e512606c0fc83dc1b689e37add7732a` |
| `androidx.lifecycle:lifecycle-common-jvm:2.11.0` | Apache-2.0 | `e6a66e67b9f63a0fb6344f165c1d872376e5fe6d235bffb138af45122cf452a9` |
| `androidx.lifecycle:lifecycle-livedata-core:2.11.0` | Apache-2.0 | `39b26ef1e081fc88d7054ff1a63d0a5d71876373c33a711ab789c8228d025ad1` |
| `androidx.lifecycle:lifecycle-process:2.11.0` | Apache-2.0 | `9743f0c7baf27d34497b7e9a1cd497d8260251b03124507963abfaad66c3f552` |
| `androidx.lifecycle:lifecycle-runtime-android:2.11.0` | Apache-2.0 | `8711865f8d3603bc05decc03bb42aab2faa8d8bc55b3b12a0a8e516b562b60ca` |
| `androidx.lifecycle:lifecycle-runtime-compose-android:2.11.0` | Apache-2.0 | `7b31489e6e162143c481f14e1ae5a4dc089f8ec58e65976a0502b910c641987f` |
| `androidx.lifecycle:lifecycle-service:2.11.0` | Apache-2.0 | `262c24e5218c19610c12a07465cf34e2e45b9cf63eb10471013f6ba01ff18522` |
| `androidx.lifecycle:lifecycle-viewmodel-android:2.11.0` | Apache-2.0 | `509aa5c0711e61a1571024b4f8431dc9aa20960d23cbadb01f21a33fd864352a` |
| `androidx.lifecycle:lifecycle-viewmodel-savedstate-android:2.11.0` | Apache-2.0 | `1761707c1ddee002bd97e1a0889a5016f7cd6bd8e0b6b069bcba8b2523d63723` |
| `androidx.media:media:1.7.0` | Apache-2.0 | `81a199ee87c6d3d59fb35f7dbec71b3f1d507128611099b6ac3a4b1c5a0bf1f9` |
| `androidx.media3:media3-common:1.11.1` | Apache-2.0 | `50813cf219c7c93ed8a32a750891ca6d1280729ecf7a90c49567adacd67ef31b` |
| `androidx.media3:media3-container:1.11.1` | Apache-2.0 | `930fca2f018f06f1d08c12599f8c97f31eddbd728edee5de06eb53a882f8fc54` |
| `androidx.media3:media3-database:1.11.1` | Apache-2.0 | `520e6f814e42a7d428db187ac073b453c0fcba0f4f5f4edd1cf33fafd2cfb740` |
| `androidx.media3:media3-datasource:1.11.1` | Apache-2.0 | `490fd23c7562a6a1183d63bf854b291ae3a77dce5a151450aa1937148c80c60b` |
| `androidx.media3:media3-decoder:1.11.1` | Apache-2.0 | `c3bcd704959026e0d644b0260f9e682a2e26e7357c2cf82d990bcb323f800d49` |
| `androidx.media3:media3-exoplayer:1.11.1` | Apache-2.0 | `588592baec110837c33ce0c82bb76464203e6b0621177bbe5d88779001a6f1ed` |
| `androidx.media3:media3-extractor:1.11.1` | Apache-2.0 | `6b2d58d23a0c53425249d8b7c945600019d61a8b404c8fb8cd9ca860c5738508` |
| `androidx.media3:media3-session:1.11.1` | Apache-2.0 | `bc7a495f10fb9964ffc76c50b3aea7e65af249d1b667af6713945a8dc181577e` |
| `androidx.navigationevent:navigationevent-android:1.1.2` | Apache-2.0 | `40a357103ab703762bf434f424a8486be18652b4aa25110f0d635a4cef5dcd63` |
| `androidx.navigationevent:navigationevent-compose-android:1.1.2` | Apache-2.0 | `ac9773dc9076d3b035ccf5494316d78a5f9abc18a8fa73fb211f92957286e1aa` |
| `androidx.profileinstaller:profileinstaller:1.4.0` | Apache-2.0 | `d502141fcce902430f62b674c32aecd0f75262e7ee2cd15c74adb617cd13130a` |
| `androidx.savedstate:savedstate-android:1.4.0` | Apache-2.0 | `1656ce62cd233d488bdbbd42e533b80b22435b7a690acae6dbe7302392512c14` |
| `androidx.savedstate:savedstate-compose-android:1.4.0` | Apache-2.0 | `0f0ae3032d6c6eea834ee22179c8976160d09d841d30e47f53f56b1b3438774b` |
| `androidx.startup:startup-runtime:1.1.1` | Apache-2.0 | `e0a6329a371262fe4c450372b70fdaf33b769ef6917094723787cfce896b1dd3` |
| `androidx.tracing:tracing-android:2.0.3` | Apache-2.0 | `8fffc4b79bf43dd72203e2b3619086eb2668f01d5d704080d3c7e99d19bf42a0` |
| `androidx.versionedparcelable:versionedparcelable:1.1.1` | Apache-2.0 | `57e8d93260d18d5b9007c9eed3c64ad159de90c8609ebfc74a347cbd514535a4` |
| `androidx.window:window:1.5.0` | Apache-2.0 | `5de2d48aa578402f46deb5294a955cee62f0c7d8c1840ef626fc7afb8abe22f9` |
| `androidx.window:window-core-android:1.5.0` | Apache-2.0 | `d0d50db0756194a6d49a66ad8dafd17b24b4c5fbd8379375056e2eb9bdfeaf22` |
| `com.google.guava:failureaccess:1.0.2` | Apache-2.0 | `8a8f81cf9b359e3f6dfa691a1e776985c061ef2f223c9b2c80753e1b458e8064` |
| `com.google.guava:guava:33.3.1-android` | Apache-2.0 | `2c3e41d1b380f2044d257947a3aa82dabf3ae4b978622745254aa18b6cf89ab0` |
| `com.materialkolor:material-color-utilities-android:5.0.1` | Apache-2.0 module; POM corrected above | `3805179b857d9f583d20e44f80eab51d584aac14a2347ac124e18844cec77a4f` |
| `dev.chrisbanes.haze:haze-android:2.0.1` | Apache-2.0 | `662f8cbefc9925a1239e0e93179316d0a092425a1f24bffbe84ed42968bbb922` |
| `dev.chrisbanes.haze:haze-glass-android:2.0.1` | Apache-2.0 | `a2b11bf595fd5374c6784d70876893bbc0b80daefd43ba68bf22580bbacf6cbc` |
| `dev.chrisbanes.haze:haze-utils-android:2.0.1` | Apache-2.0 | `86434e96616bbb9624d6eccdd98b4ad2d343bcf4adc641cc7e0faeb2f2d416a8` |
| `dev.drewhamilton.poko:poko-annotations-jvm:0.23.1` | Apache-2.0 | `9042e6da375ffa8e201d349e7ac926d1bab7694a818102c3a6a2f7d6e014bcc8` |
| `io.github.kyant0:taglib:1.0.6` | Apache-2.0 wrapper; native LGPL-2.1 or MPL-1.1 | `fe29a3ced5cab0ba21659d9ca88a2079ceaaa01487166f3286baa8bd45c1f157` |
| `org.jetbrains:annotations:23.0.0` | Apache-2.0 | `7b0f19724082cbfcbc66e5abea2b9bc92cf08a1ea11e191933ed43801eb3cd05` |
| `org.jetbrains.compose.components:components-resources-android:1.12.2` | Apache-2.0 | `04812fff18c192cd6415cbb155894de06093e9f4299595139cece32e3c932f20` |
| `org.jetbrains.kotlin:kotlin-stdlib:2.4.21` | Apache-2.0 + upstream portions above | `bd8250210584cb659847dce9cda660f8e9906e5def7fbebcea93dc6dcb6a88a3` |
| `org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0` | Apache-2.0 | `c2cb206d27017c7d1bf5ff179787397543d13748dbabb0d7237e1585e0b29044` |
| `org.jetbrains.kotlinx:kotlinx-coroutines-core-jvm:1.11.0` | Apache-2.0 | `d1d75aa01dffbb4d1c520e67e4c4e7f5f6174718e7cb4632412503f2f0e604fa` |
| `org.jetbrains.kotlinx:kotlinx-serialization-core-jvm:1.7.3` | Apache-2.0 | `f0adde45864144475385cf4aa7e0b7feb27f61fcf9472665ed98cc971b06b1eb` |
| `org.jspecify:jspecify:1.0.0` | Apache-2.0 | `1fad6e6be7557781e4d33729d49ae1cdc8fdda6fe477bb0cc68ce351eafdfbab` |
| `top.yukonga.miuix.kmp:miuix-blur-android:0.9.4` | Apache-2.0 | `11b68beb90e7a2a6a2b86d4fd0a345c81ba42a3e2ef10bd013ff1c76112cf2f6` |
| `top.yukonga.miuix.kmp:miuix-core-android:0.9.4` | Apache-2.0 | `5c7e6cd0239ae247805796402a63523d9fa4266a6d17a642694f590477cceb98` |
| `top.yukonga.miuix.kmp:miuix-shader-android:0.9.4` | Apache-2.0 | `a2febd9b7246db07b93cabc82afc26d1b5c1350e90e613fa9560cbff808cf787` |
| `top.yukonga.miuix.kmp:miuix-squircle-android:0.9.4` | Apache-2.0 | `80face010363e73701e498663d1940022c5a6641f36a095824945a081e1b0788` |
| `top.yukonga.miuix.kmp:miuix-ui-android:0.9.4` | Apache-2.0 | `3d40628c043c3cf880029ffda689e1b123d9082b4bc8d2907e9437a42e2eb2a9` |

### Deliberate exclusions and qualifications

- Gradle, AGP, Kotlin/Compose compilers, Poko compiler plugin, lint, test tools,
  host JVMs, Android SDK tools and sandbox installation tools are build inputs,
  not Android runtime components in this inventory.
- The graph contains `ui-tooling-preview` annotations, but not the full Compose
  UI tooling implementation. It is incorrect to infer that debug UI tooling
  ships merely from a similarly named version-catalog entry.
- The `listenablefuture:9999.0-empty-to-avoid-conflict-with-guava` archive is an
  empty conflict-avoidance placeholder. It is not counted as a separate code
  implementation. Guava itself and failureaccess are counted.
- KMP metadata and Android forwarding modules can resolve with a different
  version from their AndroidX implementations. Both names occur in the graph;
  the code-bearing variants are shown in the table, avoiding double-counting.
- This inventory did not perform a line-by-line copyright audit of all upstream
  sources. Exact local and version-specific evidence supports the omissions
  reported above; it is not an assertion that no other attribution question can
  exist in a future release or newly added dependency.
