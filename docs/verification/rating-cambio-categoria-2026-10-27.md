# Valutazione a 5 stelle e cambio categoria — verifica del 27 ottobre 2026

Incremento #7 della sequenza Poweramp: valutazione locale a 5 stelle e comandi «categoria
successiva/precedente» dal player. Progetto e semantica in
`docs/design/rating-e-cambio-categoria-2026-10-27.md`. Logica in `core` con test; UI nei tre stili
tramite le primitive esistenti. Nessuna nuova dipendenza, nessun commit (integra il Lead).

## Gate eseguito

```
./.sandbox/gradle.sh --offline -q :core:testAndroidHostTest :androidApp:assembleDebug
```

Esito: exit 0. APK debug compilato; test core senza fallimenti.

| Prova | Esito |
|---|---|
| `:core:testAndroidHostTest` | 1112 test, 0 fallimenti, 0 errori, 0 saltati |
| `:shared:compileAndroidMain` | compilato (anche nel gate finale via `assembleDebug`) |
| `:androidApp:assembleDebug` | APK debug prodotto |
| APK debug SHA-256 | `7248542b36c6d9732e12b3c7c5060f8ab8b0c2a20629b3c2aff44cd2f6eda43e` |

I risultati dei test core sono stati prodotti alle 13:21 e rieseguiti alle 13:29 sul `core` corrente
(`rating-core-tests-2.log`: 1112 test, 0 fallimenti, 0 errori, 0 saltati, con `RatingsTest` 8/8 e
`CategoryNavigationTest` 9/9); l'APK è stato ricompilato alle 13:25 con le ultime modifiche a `shared`
e un secondo gate non lo ha cambiato (stesso SHA-256). Il gate è incrementale e offline, non una build
pulita, e i risultati vengono riutilizzati quando gli input non cambiano.

Report locali: `.sandbox/logs/rating-baseline-gate.log`, `rating-core-tests.log`,
`rating-core-tests-2.log`, `rating-final-gate.log`, `rating-final-gate-2.log`,
`rating-assemble-debug.log`; report HTML in `core/build/reports/tests/testAndroidHostTest/`.

## Nuovi test

Nessuna delle 1112 prove esisteva per questa funzione: **17 nuovi test**, tutti verdi.

**`RatingsTest` (8, `core/src/commonTest/.../library/`)**

1. stelle che sostituiscono il valore precedente; 0 cancella; cancellare un valore assente non scrive;
2. solo stelle intere 1–5: rifiutati -1, 6, ID vuoto e ID con separatori di formato;
3. persistenza su un nuovo `Ratings` con lo stesso store, ordine conservato;
4. valori malformati o sconosciuti ignorati e prima riga valida vinta (formato tollerante);
5. scritture rifiutate mentre un ripristino possiede le chiavi (`RestoreMutationGate`), store invariato;
6. `prepareReload` decodifica senza pubblicare e pubblica solo alla chiamata (ripristino del backup);
7. la chiave `library.ratings` rientra nel backup come dato utente (`BackupKeys.kindOf` → `Plain`);
8. identità riciclata: la stessa riga MediaStore che ora indica un altro file riceve un nuovo ID opaco
   e non eredita la valutazione; il file originale che ritorna ritrova la sua (con
   `TrackIdentityRegistry`).

**`CategoryNavigationTest` (9, `core/src/commonTest/.../browse/`)**

1. vicini di album nell'ordine alfabetico della libreria, con le tracce della raccolta adiacente;
2. album con lo stesso titolo ordinati per artista;
3. confini di album senza avvolgimento e album singolo senza vicini;
4. vicini di artista con nomi mancanti in fondo e senza precedente per il primo;
5. cartelle in pre-ordine: una cartella annidata ha il genitore come vicino e porta `allTracks`;
6. `FolderSort` scelto (Più ascoltate, Aggiunte di recente) decide l'ordine dei vicini;
7. playlist utente nell'ordine dello scaffale (più recenti prima) e playlist vuote saltate;
8. Preferiti, facet, playlist intelligenti, contesto assente e raccolte rimosse non hanno vicini;
9. posizione iniziale: brano ricordato se ancora presente, altrimenti primo brano.

## Copertura rispetto ai requisiti

- Valutazione intera 0–5 (0 = nessuna) persistita per identità applicativa del brano, non per il solo
  ID MediaStore: `Ratings` + test sull'identità riciclata.
- Chiave `library.ratings` esportata e ripristinata dal backup `.songlass` v1 come valore utente
  (`Plain`), ricaricata da `AppGraph.restoreBackup` insieme agli altri repository.
- Sottopagina «Valutazione» nel menu del brano con 5 azioni stella e «Nessuna valutazione», più la
  riga che vi accede; indicatore compatto nel player con etichetta, valore, azione e area di tocco
  ≥ 48 dp, senza cambiare le altezze della pagina copertina.
- Due comandi di cambio categoria nella prima pagina del menu del brano aperto dal player, etichettati
  con la raccolta di destinazione e presenti solo quando il vicino esiste.
- Nessuna condizione di stile nelle schermate, nessuna modifica a `designsystem` o `theme-*`, testi
  IT/EN nel nuovo `composeResources/values*/ratings.xml`.

## Non verificato / limiti

- **Nessuna prova nativa o visiva.** Emulatore in approntamento da parte del Lead: non sono stati
  eseguiti passaggi su schermo, screenshot, confronto dei tre stili, chiaro/scuro, testo 150% né
  TalkBack. La QA nativa resta al Lead.
- Nessuna prova runtime iOS; `:shared:compileKotlinIosArm64` non è stato eseguito (controllo
  occasionale, fuori dal gate di questo incremento).
- Ripristino del backup su un altro dispositivo: le valutazioni viaggiano come valore `Plain`, quindi
  non vengono rimappate sulle identità locali e restano inerti finché non esisterà un formato dedicato
  (`ValueKind.Ratings` in `BackupKeys`), intervento fuori dal perimetro.
- Lint non eseguito in questo incremento (gate del task: test core + APK debug). Il conteggio dei test
  è quello del working tree condiviso e include prove di altri agenti in corso: 1112 non è
  attribuibile al solo incremento e non sostituisce un gate pulito sul commit integrato.
- Il primo tentativo di gate (13:11, prima di queste modifiche) è fallito per un test di un altro
  agente ancora in corso d'opera in `core/settings`, non per questo incremento; i tentativi
  successivi, con quel file completato, sono verdi.
- Alcune esecuzioni stampano su stderr `java.nio.file.FileSystemException ... kotlin-daemon-client-tsmarker…`
  per `$HOME` in sola lettura; il messaggio non ha fatto fallire la build (exit 0, test e APK
  prodotti).

## File dell'incremento

- `core/.../core/library/Ratings.kt`, `core/.../commonTest/.../library/RatingsTest.kt` (nuovi)
- `core/.../core/browse/CategoryNavigation.kt`, `core/.../commonTest/.../browse/CategoryNavigationTest.kt` (nuovi)
- `shared/.../AppGraph.kt`, `shared/.../ui/AppState.kt`, `shared/.../ui/TrackMenu.kt`,
  `shared/.../ui/NowPlayingScreen.kt`
- `shared/src/commonMain/composeResources/values/ratings.xml`, `values-it/ratings.xml` (nuovi)
- `docs/design/rating-e-cambio-categoria-2026-10-27.md`, questo documento
