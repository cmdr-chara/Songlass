# M3U interoperability and export-request follow-up — 2026-10-21

## Scope and verification status

Second-phase product audit follow-up, prepared from the published M3U integration at local
checkpoint `e3fdeb2cc266c4cb4619b9caff017abcfc1fbdcb`. This isolated checkout does not include
the coordinator's concurrent transport increment. The shared export hook targets the frozen
generic manual/smart export pipeline from the subsequent library-flow increment.

The three source defects are corrected and **19 new focused core tests passed** in the integrated
gate: **812 core tests / 102 suites** and **36 design-system tests / 4 suites**, zero failures,
errors or skipped; lint **0 errors / 17 warnings**, shared iOS Arm64 compilation and Android debug
assembly passed. Independent source/API review and XML/whitespace checks also passed.
**No native picker, emulator session, screenshot or other-player exchange has run for this
follow-up.** Compilation and JVM policy tests do not establish those runtime behaviors.
No existing test assertion was removed or weakened. No dependency, permission, audio file,
tag, artwork, user playlist membership or history is changed by this increment.

## Confirmed defects and changes

### Decimal EXTINF

The previous parser used `toIntOrNull()`. A normal entry such as
`#EXTINF:61.5,Artist - Song` became malformed, even when its following file path was exact.
Discarding the duration or flooring it before matching would also lose useful recording facts.

The parser now accepts a bounded decimal number with an optional sign and decimal point.
It parses fixed-point digits instead of a floating-point prefix: non-finite names, exponents,
overflow, extra attributes/garbage and negative lengths other than the `-1` unknown sentinel
are rejected. Zero remains unknown; `-1.0` is equivalent to `-1`. The upper bound preserves
the old maximum integer seconds, `Int.MAX_VALUE`, without overflowing millisecond arithmetic.

`M3uEntry` retains its existing integer-second field for source compatibility and additionally
retains the decimal duration in milliseconds. Extra sub-millisecond digits are truncated at
the library's precision. Matching uses the decimal value and one source quantization unit:
100 ms for one fractional digit, 10 ms for two, and 1 ms for three or more. Integer EXTINF
keeps the previous one-second tolerance. This tolerance covers quantization; it is not a
content fingerprint. Unknown metadata cannot disprove a competing candidate, and an exact
path with known incompatible facts still cannot fall back to a weaker relocated candidate.

`M3uDecimalDurationTest` adds eight tests: exact decimal import, precision-aware relocation,
known-path conflict, quantization boundaries/sub-millisecond truncation, short positive
durations, unknown sentinels, malformed/non-finite/overflow inputs and the accepted upper bound.

### Absolute addresses for SAF export

`Track.path` is relative to a storage root. A playlist saved in `Download/` containing
`Music/Album/song.flac` asks a normal reader to open `Download/Music/Album/song.flac`.
The SAF destination URI cannot generally establish a filesystem base directory; Songlass's
suffix-based importer had hidden this interoperability defect in its own roundtrip.

`Track.absoluteFilePath` is an optional value supplied by the platform. Android queries
MediaStore `DATA` for the existing media row. It never combines `RELATIVE_PATH` with an
invented `/storage/...` prefix, and never substitutes the new field for the playable `uri`.
Missing or unusable paths remain unknown. The canonical track identifier and artwork key
calculation are unchanged.

`M3uPathMode.Absolute` emits only an actual absolute local filesystem path. It does not fall
back to a storage-relative address or a content URI. Missing, remote, relative, directory,
line-injecting and other unsafe addresses contribute to the existing `skipped` count, so
the common export pipeline requires its existing omission confirmation. Missing playlist
references retain their separate count and remain stored. The small integration hook makes
both manual and smart UI export use this mode. The relative low-level API remains available
for callers that know their output base directory.

The matcher indexes real absolute paths before relative aliases. Thus two volumes containing
the same `Music/Album/song.flac` can roundtrip without arbitrary scan-order selection. A known
conflict at that absolute address is still terminal. Plain absolute paths preserve literal
spaces, Unicode, `%`, `+`, `#` and `?`; `file:` inputs continue to decode percent escapes once.

`M3uAbsoluteExportTest` adds seven tests: true absolute output/playable URI preservation,
multiple volumes and order, exact-address conflict, special characters and encoded file URI,
omission without relative fallback, missing/unusable count separation and an absolute path
with no fabricated relative metadata.

Absolute playlists refer to locations on the source device. They do not grant another app
storage permission, copy audio, or guarantee that those locations exist on another device.
Provider and actual player interoperability remain native checks below.

### Export request lifecycle

Previously, `rememberLauncherForActivityResult` retained a registry key through recreation,
while the separate `pending` payload and `busy` flag used plain `remember`. After recreation,
a new B request could replace `pending` before the delayed A result arrived. The A callback
then wrote B's playlist to A's chosen destination.

Each launch now registers a fresh UUID key with the resolved AndroidX Activity Result API.
The callback closes over its own `M3uExportRequest`; it cannot look up a newer request's text.
The payload can be claimed once. Cancellation/disposal invalidates it, and UI disposal
unregisters its callback. A recreated UI never re-registers the old key with a new payload.
A late old result has no authorized payload and cannot open a destination stream.

Only the unfinished request's small identifier is saved in Android state, never playlist
text. Losing the UI/process while a request is unfinished shows a dedicated English/Italian
interrupted/retry message. The next explicit export uses a new registration. Provider I/O
stays on `Dispatchers.IO`; success is shown only after write/flush/close succeeds. Cancellation
is propagated. An interrupted provider write can still leave an empty/partial destination,
which the message explains. The export snapshot remains deliberately immutable after its
existing pre-picker library/membership revalidation.

`M3uExportRequestTest` adds four causal policy tests: duplicate result, A disposal/recreation
followed by B with late A delivery, cancellation isolation and explicit retry after provider
failure. These exercise the actual payload-claim primitive. They do **not** simulate the
Android framework or establish that Compose/SAF recreation has run successfully.

The API was inspected in the already-resolved `androidx.activity:activity` and
`activity-compose` 1.13.0 class artifacts: the non-lifecycle `ActivityResultRegistry.register`
overload and explicit launcher `unregister` are present. Registration ownership is disposed
with the composing UI. This is API/source evidence, not a device test.

## Integration and checks to run

Copy the files listed in the accompanying handoff manifest. Apply the `Track.kt` field slice
to the coordinator's current file so its artwork and other concurrent fields stay intact.
After integrating the frozen library-flow generic export, apply the two-line import/call
hook in `PlaylistExport.kt`; do not replace that screen with this checkout's older version.

Suggested targeted gate:

```sh
./gradlew :core:testAndroidHostTest --tests '*M3u*Test'
```

Required integration gate and APK:

```sh
./gradlew -q :core:testAndroidHostTest :androidApp:lintDebug :shared:compileKotlinIosArm64
./gradlew :androidApp:assembleDebug
```

Native checks still open:

- Export a real MediaStore track to Music, Download and a different document provider;
  open the resulting playlist in an independent player with appropriate media access.
- Two storage volumes with identical relative names, absent/null DATA and changing/removable
  storage; verify omission counts and explicit confirmation in all three visual styles.
- Activity recreation and process death with picker A open, then a new export B and delayed
  old result; verify no stream for A uses B content and interrupted/retry feedback is visible.
- Picker cancellation, duplicate/delayed provider result, failed launch, denied/null output
  stream, write/close failure and cancellation during I/O. No false success is allowed.
- Large text and screen-reader navigation in the interrupted notice and omission sheets,
  plus decimal playlists produced by real third-party players.

## Reference evidence

- Android's [shared-media documentation](https://developer.android.com/training/data-storage/shared/media#data-column)
  allows using `DATA` for an existing media file and warns that the file can become unavailable.
  This change only reads that column; it does not create/update a media file through DATA.
- VLC's [M3U importer](https://github.com/videolan/vlc/blob/master/modules/demux/playlist/m3u.c)
  parses fractional EXTINF durations and resolves paths relative to the playlist URL.
- VLC's [M3U exporter](https://github.com/videolan/vlc/blob/master/modules/misc/playlist/m3u.c)
  uses a known playlist parent when deciding whether an entry can be relative. Songlass's
  SAF picker cannot assume that filesystem parent, hence the explicit absolute mode.

These references establish the format/platform contracts; they are not evidence of this
APK executing on a device or of an external player accepting a generated file.

## Integrated result

The coordinator verified all twelve manifest hashes and applied eleven owned files plus the two
small Track/export hooks, preserving artwork identity, generic smart/manual export and the
content-equality guard for recomposed smart membership. No existing assertions were weakened.
The full required gate plus design-system tests and assembleDebug completed with exit 0:
`evidence/env/audit2-m3u-interop-gate1.log`; XML/results frozen in
`evidence/env/audit2-m3u-interop-812-final/`. Generated outputs use the task-local `/tmp` isolation
documented in the lyrics report; project dependencies/configuration are unchanged.

Compiled core SHA-256: `35f123bc3e8648261e577db508ab20ec3afbecf6c7fbf20a59e6307d54efd5ac`.
Debug APK: 53,356,171 bytes, SHA-256
`10e0518021ea8ee446e59c34040271a51f6a7fa3a86993c076f4b254e0ffaa0d`.
These are build artifacts, not an installed/runtime interoperability result. The native checklist
above remains open, including null DATA, external-player access and provider lifecycle behavior.
