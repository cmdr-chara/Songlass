# Smart-playlist draft identity follow-up — 2026-10-21

## Confirmed path

The library-flow audit blocks an editor whose playlist was removed and blocks writes while
backup restore is in progress. It did not block a stale draft after restore replaced the name
or rules under the **same** playlist ID. `AppGraph.restoreBackup` continues in `NonCancellable`;
the tab bar can open an editor while that restore is running. After `smartPlaylists.reload()`
publishes the updated record, the old draft could overwrite it as soon as the busy flag cleared.

## Contract and correction

`SmartPlaylistEditDraft` retains the exact original record with the editable name/rules.
Immediately before calling the existing synchronous repository save, it verifies the route ID
and current original record. A removed, replaced or different-route record throws a typed
changed error before any write. Unrelated playlist changes and recoverable store failures do
not invalidate this draft. The existing UI restore-in-progress barrier remains in place.

The editor now saves one form value containing original record, edited fields and the open
condition's values. Its codec restores provenance and edited fields together; it never samples
a newer baseline beside old restored edits. Incomplete provenance rejects the whole saved form.
Callbacks read the latest form when applying/removing rules or saving, including rapid events
before a new composition.

When the source changes, a localized live-region message explains why Save cannot apply the
draft. The text and rules remain intact. **Discard draft and reload** is an explicit action
that replaces the entire form from the current record, including condition fields. Normal
Back remains available. A successful own save suppresses the changed message while the old
screen exits. Existing three-style primitives are used; no theme branches or dependencies.

## Evidence and limits

Eight core regression tests cover same-ID restore without store mutation, deleted source,
different route/lost baseline, unrelated changes, explicit reopening, rejected storage batch
and retry, recreation with the old baseline, and incomplete/corrupt saved provenance. They
call the production draft save/codec contracts and preserve existing repository behavior.

The writer inspected the full scoped diff, verified the English/Italian resources and generated
an exact file/hash handoff plus a screen-only patch against the integrated library-flow source.
**No Gradle or native runtime was executed by the writer.** The coordinator must run core tests,
the Android/iOS compile gate and APK build after integration. Activity recreation, restore
while editing, keyboard/large text, Back and the explicit reload action in all three styles
remain native checks; no screenshots or device results are claimed.

The separate smart-export issue (`rememberUpdatedState` structural equality combined with
reference identity) is fixed by the coordinator in `PlaylistExport.kt`; that file is outside
this handoff. The already-frozen M3U interoperability handoff is unchanged.

## Integrazione eseguita dal coordinatore

Gli otto test sono stati eseguiti nel gate integrato finale: **741 core /93 suite +36 design
system /4 suite**, zero fallimenti/errori/skipped, lint 0/17, shared iOS Arm64 e APK debug passati.
Log: `evidence/env/audit2-library-flows-gate2.log`. La review root ha controllato codec atomico,
provenienza completa, lettura del form corrente nei callback e reset solo su azione esplicita.
Ricreazione Android e interazione nei sei look/aspetti restano non verificate realmente.
