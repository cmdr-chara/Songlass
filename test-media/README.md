# Private test audio collection

Nine original music tracks plus one synthetic karaoke fixture, selected for repeatable Songlass tests.
These files are **private test material**, not redistributable app assets. Do not bundle them in APKs,
release artifacts, public repositories or CI uploads. Artist/label rights remain with their owners.
Before creating a public release repository, omit this directory and inspect the history you publish.

## Coverage

- Dissension: dark artwork and fade contrast.
- Heartbeat / A Duo of Courage: artwork colors, square/full-bleed layout and player morph.
- Safe And Sound: word-synced Enhanced LRC and sharing.
- The Man Who Sold The World: line-synced LRC and long metadata.
- Bad Weekend: M4A/AAC.
- Proiettile: Opus and punctuation in nested paths.
- Piece of Stradust / Strategy: short and adjacent same-album tracks for queue/transition checks.
  Their presence is not an acoustic guarantee that the recordings form a gapless master.
- SonglassKaraokeQA: synthetic multilingual karaoke timing fixture, with matching local LRC.

`manifest.json` records original-file SHA-256 hashes, format and the test purpose.
Audio is copied byte-for-byte; no transcoding or quality reduction.
`Songlass-Test-Collection.m3u8` uses relative paths.
Additional tiny synthetic FLAC/MP3/M4A/Ogg/Opus/WAV fixtures are already in
`androidApp/src/debug/assets/tag-editor-qa/` for the tag-editor probe. `bad.png` there is intentionally invalid.

## Emulator

From the repository root, copy only this collection, without replacing the existing Music library:

```bash
ANDROID_SERIAL=emulator-5554 adb push test-media/. /sdcard/Music/SonglassTestCollection/
```

Then refresh Songlass. Import a local LRC from the matching path when testing the import workflow.
Do not upload your full personal music library or preferences to run these tests.
This collection is outside app resources and is not included by the Android build.
