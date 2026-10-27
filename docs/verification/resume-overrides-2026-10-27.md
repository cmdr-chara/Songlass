# Ripresa per cartella e playlist — verifica del 27 ottobre 2026

Voce #8 della sequenza Poweramp: eccezioni locali di ripresa per una cartella o una playlist sopra
le preferenze globali. Direzione e scelte:
[design/resume-overrides-2026-10-27.md](../design/resume-overrides-2026-10-27.md). Gate Android sul
working tree (base `79edbc0`), nessun commit.

## Modifiche

- `core/library/ResumeOverrides.kt` (nuovo): store `library.resume_overrides` sul pattern
  `Favorites`/`Pins` (`KeyValueStore` + `RestoreMutationGate`), override parziale
  `resumePerTrack: Boolean?` / `longTrackThresholdMs: Long?`, identità cartella = percorso canonico
  (mai ID MediaStore), playlist utente/smart per id stabile, `set`/`remove`/`clearAll`,
  `prepareReload` per il ripristino backup, `summaries` con raccolte mancanti, `AppPreferences.resumePolicy`.
- `core/playback/PlaybackController.kt`: una sola `effectiveResumePolicy(context)` sostituisce le
  letture dirette delle preferenze globali nei tre punti reali della ripresa (`loadCurrent` →
  `markers.progressFor`, `checkpointCurrent`, collector di stato); store iniettabile con default
  in memoria, esposto alle pagine raccolta.
- `shared/AppGraph.kt`: tre righe additive (`ResumeOverrides(store, restoreMutations)` al controller,
  `val resumeOverrides = controller.resumeOverrides`, `prepareReload` nel blocco di ripristino).
- UI: nuovo file dedicato `shared/ui/ResumeOverrideUi.kt` (pulsante «Ripresa» nell'intestazione di
  cartella/playlist utente/smart + sheet a due passi con soglie e «Indietro»; sezione «Ripresa per
  raccolta» per Impostazioni → Libreria con rimozione singola/totale e raccolte non disponibili).
  Agganci minimi: `LibraryScreens.kt` (FolderScreen), `PlaylistScreens.kt`, `SmartPlaylistScreens.kt`,
  `LibrarySettingsScreen.kt` (una riga per la sezione e un indice di ricerca),
  `RestoreDefaults.kt` (la pagina Libreria svuota anche le eccezioni).
- Ricerca: `SettingsTarget.ResumeOverrides` in `core/settings/SettingsSearch.kt`, titolo/percorso/
  valore in `SettingsSearchContent.kt`, destinazione `Route.LibrarySettings` in
  `SettingsSearchNavigation.kt`.
- Risorse: `values/resume_overrides.xml` e `values-it/resume_overrides.xml` (nuovi, solo questi due).
- Test: `core/.../library/ResumeOverridesTest.kt` (12), `core/.../playback/ResumeOverridePlaybackTest.kt`
  (7), nuovo caso in `SettingsSearchTest.kt`.
- Doc: `docs/design/resume-overrides-2026-10-27.md`.

Nessuna modifica a `AppState.kt`, `TrackMenu.kt`, `NowPlayingScreen.kt`, `androidApp`, `theme-*`,
`CLAUDE.md`, `docs/ROADMAP.md`; nessuna dipendenza aggiunta.

## Copertura automatica

- **ResumeOverridesTest** (12 test): store vuoto che lascia in carica il globale; round-trip di
  cartella, playlist utente e smart playlist; override parziale che eredita singolarmente i campi;
  override nei due versi senza toccare le preferenze globali; percorso cartella canonico (trim `/`,
  mai id di brano); rimozione singola e `clearAll` persistenti; override vuoto = rimozione; rifiuto
  di album/artista/facet, cartella vuota e soglie fuori dalle scelte, senza scritture; record
  malformati/duplicati ignorati senza riscrivere e con «ultimo vince»; summaries con raccolta
  mancante non disponibile; `prepareReload` che pubblica solo dopo il commit; gate di ripristino che
  blocca modifiche e chiave `library.*` per il backup.
- **ResumeOverridePlaybackTest** (7 test, `FakeAudioPlayer` + `TrackMarkers` reali): la soglia della
  raccolta rende riprendibile un brano corto che la soglia globale escluderebbe e viceversa; senza
  override vale il globale; override off/on prevale nei due versi; conta la raccolta da cui parte la
  riproduzione (un'altra cartella resta globale); i checkpoint usano la soglia della raccolta e non
  scrivono fuori da essa; il punto scritto sotto override viene riletto al successivo avvio.
- **SettingsSearchTest**: «resume by collection» / «ripresa per raccolta» / «eccezioni» / «cartella» /
  «playlist» trovano il nuovo target, mentre «resume each track», «long track threshold» e «soglia
  brani lunghi» restano esclusivi delle impostazioni globali.
- Nessun test strumentato della UI: il progetto non ha `compose-ui-test` e la consegna vieta nuove
  dipendenze. La UI è coperta da compilazione, primitive condivise e revisione statica; il
  comportamento visivo è nella QA nativa del Lead.

## Gate

```bash
./.sandbox/gradle.sh --offline -q :core:testAndroidHostTest :androidApp:assembleDebug
```

Esito: **BUILD SUCCESSFUL**, exit 0 (`.sandbox/logs/resume-overrides-gate-final.log`, esecuzione
fresca con risultati test rimossi e `--no-build-cache`).

- `:core:testAndroidHostTest`: **1228 test, 151 suite, 0 fallimenti/errori/skipped**.
- `:androidApp:assembleDebug`: verde; APK `androidApp/build/outputs/apk/debug/androidApp-debug.apk`,
  61.318.821 byte, sha256 `2aa794457533fd658a3ceec7897805d2fbfecdc77f945730ef19fdc8c6690509`.
  L'APK è uno snapshot del working tree condiviso (feature 9/10/12 in corso o appena concluse): le
  risorse `resume_overrides.commonMain.cvr` di entrambe le lingue sono presenti
  (22 chiavi per lingua, verificate con `unzip`/`strings`).
- Nota di concorrenza: un run intermedio è fallito perché gli alias Last.fm di task-7 facevano
  comparire il loro target nella query «statistiche» (test preesistente di `SettingsSearchTest`);
  `lastfm-scrobble` ha rimosso l'alias, nessuna modifica mia a quell'asserzione.

## Prove non eseguite (limiti)

- **Nessuna prova nativa**: installazione, screenshot e gesti nei tre stili sono del Lead; l'emulatore
  software era in avvio. Non sono quindi acquisiti il pulsante «Ripresa» nell'intestazione, lo sheet a
  due passi, la sezione nelle Impostazioni né il testo grande (150%/200%).
- Rischio grafico dichiarato: nell'intestazione della playlist smart il pulsante aggiunge una quarta
  icona alla riga delle azioni; a testo molto grande la riga non è stata misurata a schermo.
- Nessuna compilazione/runtime iOS in questo gate (gate Android per regola di progetto); il codice è
  in `commonMain` e usa solo API comuni, ma non è provato su iOS.
- Ripristino backup delle eccezioni: il percorso `prepareReload` è testato a livello di store e
  cablato in `AppGraph`, ma non è stato eseguito un ripristino `.songlass` end-to-end dalla UI.
- TalkBack/RTL e approvazione visiva restano aperti.
