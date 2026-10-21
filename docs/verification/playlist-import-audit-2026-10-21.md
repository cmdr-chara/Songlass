# Playlist import/export audit — 2026-10-21

## Status and provenance

Formal second-phase product audit, after roadmap blocks 3–8. This increment was prepared in
`audit-playlists`, based on local checkpoint `c9e07b0ca767ebb04dde97204dd69845bbafe3b6`
(published release-readiness increment `042d103aae39d30ac07b1f63e555fbe0942d16eb`).
It adds no dependency, service, audio asset, private reference, or media fixture.

Implementation, source review and integrated automatic verification are complete. The writer
performed XML parity/uniqueness validation and `git diff --check`; the coordinator integrated
the hooks, reviewed matching, persistence and UI/provider paths, and ran the project gate.
No screenshot or native execution is claimed.

## Confirmed defects

1. `M3u.resolve` chose `maxByOrNull` among equal path suffix scores and `firstOrNull` among
   matching title/artist values. The chosen recording depended on scan order. EXTINF duration
   was parsed but ignored, so different recordings and a replacement at a reused path could
   be selected silently.
2. The Library import callback passed the filtered `state.library`, omitted read/no-match
   errors, and immediately created a playlist without showing skipped entries. Playlist
   management was unreachable when filters hid every track, because the Library returned
   before its playlist shelf.
3. User-playlist export also used the filtered library. Hidden tracks disappeared from the
   file; missing references and pathless entries had no feedback. The old writer removed LF
   only from labels and wrote paths verbatim, allowing CR/LF in file names to add M3U lines.
4. `file://` handling did not decode percent escapes, stripped the scheme case-sensitively,
   and did not distinguish local from remote authorities. Android replaced invalid UTF-8
   bytes and silently ignored output-stream failure.
5. `UserPlaylists.save` published state before separate per-key writes. A synchronous store
   failure could leave a visible newly created playlist and partially updated persistence.

## Matching contract

- Resolve against one complete, accessible, nonloading library scan. The UI checks scan and
  permission state before preparation and again before creation/export; a changed snapshot
  or active backup restore invalidates the prepared result. Filters affect display, not which
  tracks can be identified or exported.
- Prefer a unique exact normalized path, then the longest common suffix including a folder.
  A basename-only entry is usable when unique. A basename from a different known folder is
  insufficient without recording metadata. Existing Windows, relative and device-root paths
  remain supported.
- A known incompatible title, artist or duration rejects a path candidate. It cannot fall
  through to a weaker match elsewhere. A duplicate path/suffix requires one compatible
  candidate with positive known duration/title/artist and all competitors disproved by known
  facts. Unknown facts do not disprove another recording.
- Relocation by metadata needs nonblank title and artist, positive known duration on both
  sides, and a unique candidate within one second. This tolerance covers integer-second
  EXTINF rounding. Zero/unknown duration cannot establish a relocated identity. Identical
  recordings/copies remain ambiguous; no first candidate wins. Duplicate application IDs are
  also refused.
- EXTINF's full display label is retained so an exact path survives an artist/title containing
  ` - `. Metadata-only fallback remains conservative when that delimiter makes fields unclear.
- This is a metadata/path heuristic, not cryptographic file identity. An M3U with no recording
  facts cannot detect replacement content at a truly identical unique path. Known conflicting
  facts do prevent the demonstrated reused-path error. No audio content is opened or changed.

Unique matches keep their first occurrence and file order. Repeated references are counted
explicitly because Songlass playlists intentionally store unique track IDs. Missing,
ambiguous, conflicting, unsupported and malformed entries have separate result counts.
Existing playlists/history are not migrated or rewritten by import.

## File handling and feedback

- Accept local `file:` URIs with empty authority or `localhost`, case-insensitively. Reject
  other hosts, streams, content URIs and UNC network paths. Decode percent escapes exactly
  once as strict UTF-8; ordinary file paths retain literal `%` and `+`. Reject invalid escapes,
  encoded NUL/CR/LF, ambiguous URI backslashes, raw URI query/fragment delimiters, and paths
  longer than 4096 characters.
- Read at most 1 MiB. M3U8 and unnamed text are strict UTF-8. A named `.m3u` additionally
  supports ISO-8859-1 as a legacy fallback; arbitrary Windows code pages are not guessed.
  UTF-16 BOM files are rejected. At most 20,000 entries/issues are accepted; an oversized
  document fails as a whole instead of importing a truncated prefix.
- Malformed EXTINF cannot be dropped to accept its following path without its conflicting
  metadata. A dangling EXTINF is reported malformed. Unsupported entries do not leak their
  metadata into a following local file.
- Export includes filtered tracks from the full scan. Missing references stay in the stored
  playlist; a partial export needs explicit confirmation with counts and details. Pathless or
  unsafe file names are omitted explicitly. CR/LF/NUL labels become spaces, CR/LF/NUL paths
  are rejected, and comment-like names are prefixed with `./`. No audio is copied.
- Shared review/error sheets use the existing style hooks; all new strings are English and
  Italian. The import confirmation displays matched/skipped totals and offers full details.
  An all-unmatched result shows details without creating an empty playlist.
- Local review/result sheets install their own platform Back handler: details return to the
  confirmation, other sheets close, and preparation cancels without creating/exporting a file.
  URI classification checks leading padding; scheme-like local names use `./` on export.
- Android pickers guard overlapping requests, report failed reads/launches, preserve
  cancellation, and report successful/failed writes. An interrupted provider write may leave
  an empty/partial destination document; the message explains this without altering the
  Songlass playlist. The in-memory export payload is not process-persistent: if Activity/process
  recreation loses it, returning from the picker reports failure instead of claiming success.
- iOS still has no playlist document-picker implementation. This increment does not claim
  to add one or to have tested an iPhone.

## Persistence and cost

`UserPlaylists` now submits the existing index/name/created/tracks wire format through one
`KeyValueStore.putStrings` batch and publishes state after acceptance. Loading uses one store
snapshot when available. No-op mutations avoid writes; inactive keys keep their previous
lifetime. The default adapter rolls back a one-shot synchronous failure; Android's ordinary
preference batch publishes in memory atomically and persists asynchronously. This is **not**
a disk durability barrier, nor a promise that abrupt process/power loss cannot lose a recent
change. Existing repository ownership remains serialized; the batch alone does not make
concurrent read-modify-write operations safe.

Parsing/matching and export preparation run on `Dispatchers.Default`; provider I/O runs on
`Dispatchers.IO`. Matching indexes exact paths, basenames and title/artist pairs once. A reversed
suffix trie is allocated lazily only for a queried ambiguous basename, avoiding a full trie
for every unique file. Repeated identical input entries reuse a match result; ambiguity stops
after two compatible candidates. A pathological large bucket of identical title/artist values
can still require a linear candidate check for each distinct duration query; no measured
performance claim is made. There is no periodic polling or per-tick persistence.

## Targeted regression coverage

`M3uSafetyTest` adds 20 tests covering scan-order invariance, exact-path preference, conflicting
reused paths, unknown path metadata, strong relocation fingerprints/duration, insufficient
basename evidence, tied/unknown competitors, duplicated canonical IDs, repeated-order handling,
UTF-8 file URI decoding, literal plus/percent, remote schemes/authorities, malformed escapes,
NUL/CR/LF, malformed/dangling metadata, delimiter/comment-like filenames, export line injection,
legacy decoding and bounds, full-vs-filtered export with missing-reference retention,
padded remote URIs, and scheme-like local filenames.

`UserPlaylistPersistenceTest` adds two tests: a one-shot mid-batch failure preserves both store
and published state and permits retry; one batch per mutation plus one snapshot per load
preserves the prior encoding and roundtrip. The failure adapter implements `KeyValueStore`
directly so delegation cannot bypass the intentionally failing `putString`.

The existing `M3uTest.fallsBackToTitleAndArtist` keeps its original assertion but uses the
fixture's actual 180-second duration instead of unrelated 10 seconds. It still exercises a
renamed file relocated by tags; the new conflict/unknown-duration tests cover rejected inputs.

## Integration and remaining native checks

Integrated coordinator hooks: LibraryScreens uses `rememberPlaylistImportAction(state)`
and keeps the playlist shelf reachable for empty/filtered/unavailable libraries; AppState
exposes `graph.isRestoringBackup`. No AppGraph mutation is required. The prerequisite
`KeyValueStore.putStrings` belongs to the coordinating performance increment and is not
duplicated in this handoff.

The integrated gate completed with exit 0: **713 core tests / 89 suites** and **36 design-system
tests / 4 suites**, zero failures/errors/skips; Android lint **0 errors / 17 warnings**,
`shared:compileKotlinIosArm64` and `androidApp:assembleDebug` passed. This includes the 22 new
targeted tests without reducing existing assertions. Log: `evidence/env/audit2-m3u-gate1.log`;
result/XML snapshot: `evidence/env/audit2-m3u-result.json` and `audit2-m3u-gate-713/`.
IT/EN key parity and uniqueness, the integrated diff and `git diff --check` were checked again.

Follow-up audit identified a separate caller in the smart-playlist screen that still invokes
the low-level writer directly. Its visible membership is intentional, but unsafe-path omissions
also need review before export; that integration belongs to the next library-flow increment.
This report does not claim that follow-up is already complete.

Native QA remains open: three styles in light/dark, TalkBack and large text for result rows,
back/cancel behavior across review/details/picker, providers with denied/null/failing streams,
permission revoke and rescan during review, process/Activity recreation with a picker open,
large-library preparation on a real device, filesystem Unicode/case variants, and actual
M3U exchange with other players. Previously observed software-emulator ANRs do not count as
validation of these flows. The successful gate and APK build do not close those native checks.
