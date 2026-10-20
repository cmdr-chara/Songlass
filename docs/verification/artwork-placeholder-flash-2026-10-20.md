# Copertine senza lampeggio del segnaposto (2026-10-20)

Segnalazione dal telefono reale: aprendo un album, un brano o il player compariva per una
frazione di secondo la copertina generativa (o la tinta ricavata da essa) prima di quella vera,
anche con metadati e copertina già noti.

## Cause trovate

1. **Stato iniziale sempre `null`.** `rememberArtworkImage` usava `produceState(null)`: anche con
   la bitmap già nella LRU di `MediaStoreArtworkLoader`, il valore arrivava solo dalla coroutine
   avviata dopo il primo frame. Il primo frame disegnava `GenerativeCover` e la tinta del
   segnaposto (`rememberArtworkTint` → `animateArtworkTint` animava poi verso la tinta reale).
2. **Le due risoluzioni non si condividevano.** La cache è per chiave `uri@256` / `uri@1024`.
   Le card grandi della Home caricano solo la 1024; tinta, intestazione e velo della pagina
   chiedono la 256, che quindi richiedeva una seconda decodifica → tinta dal segnaposto.
   Al contrario, cover da 256 in cache (griglie, mini player) e pagina/player a 1024 da decodificare.
3. **Chiavi diverse tra album e brano.** L'album usa l'URI del primo brano, il brano il proprio
   URI: toccando un brano diverso dal primo, mini player e player non trovavano nulla in cache.

## Correzione (nessuna dipendenza nuova, nessuna riduzione di risoluzione)

- `ArtworkImageLoader.cached(key, sizePx)` (default `null`): lettura sincrona della cache;
  `CachedArtworkImage(image = null)` distingue «nessuna copertina» da «non ancora caricata».
- `rememberArtworkImage` legge la cache durante la composizione e, mentre la risoluzione
  richiesta decodifica, mostra un sostituto già in memoria: la 256 della stessa copertina,
  altrimenti la copertina di `Artwork.fallbackImageKey`. Il risultato esatto la sostituisce
  appena pronto. Scelta isolata nella funzione pura `artworkToShow` (7 test).
  Comportamento precedente conservato: una copertina diversa non in cache lascia visibile
  l'ultima immagine finché la nuova è pronta; «nessuna copertina» noto mostra subito il segnaposto.
- `MediaStoreArtworkLoader`: una 256 mancante viene derivata dalla 1024 già decodificata
  (un ridimensionamento filtrato, poi in cache), senza seconda lettura del file.
- `Track.artwork(library)` (shared) aggiunge come `fallbackImageKey` la copertina dell'album;
  usata per mini player, player (anche Square/coda) e tinta. Le righe dei brani nelle liste
  restano con la sola copertina propria.
- `PrefetchArtwork` in `App.kt` decodifica la 1024 del brano in riproduzione mentre si vede solo
  il mini player, così il player si apre già alla risoluzione piena.

Tutti e tre gli stili passano da `rememberArtworkImage`: nessuna modifica per stile.

## Prove su emulator-5554 (debug, Square, scuro)

Registrazioni `screenrecord` a 30 fps; colore di sfondo della pagina campionato a sinistra della
cover, fotogramma per fotogramma (script `bg.py` nella cartella scratch della sessione):

| Prova | Prima | Dopo |
|---|---|---|
| Home → album *Mutter* (Liquid) | (19,48,51) verde acqua del segnaposto → (39,37,31) in ~11 fotogrammi (~370 ms) | (38,36,32) → (39,37,31) al primo fotogramma della pagina |
| Home → album *Reise, Reise* (Material) | — | tinta reale (47,29,20)/(51,29,19) subito |
| Tocco su un brano non primo dell'album (Liquid) | mini player con copertina generativa, poi la vera | copertina reale dal primo fotogramma del mini player |
| Mini player → player (Liquid, Material, Miuix) | — | copertina reale per tutta la transizione |
| Album e cambio brano (Miuix) | — | copertina reale dal primo fotogramma |

`./gradlew :designsystem:testAndroidHostTest :androidApp:assembleDebug :androidApp:lintDebug
:shared:compileKotlinIosSimulatorArm64` riuscito. Preferenze dell'emulatore ripristinate a
Liquid scuro (copertina Square invariata), riproduzione in pausa.

## Limiti

- Non provato sul telefono reale (`adb input` non consentito): da confermare dall'utente con
  la release. Sull'emulatore la decodifica è veloce, quindi il lampeggio della cover vera e
  propria era raro; quello della tinta era sistematico.
- Primo avvio a freddo o copertina mai vista: la decodifica resta necessaria e il segnaposto
  può comparire, come prima (ridotto dal precarico, vedi sotto).
- Il sostituto da 256 px può apparire per pochi frame più morbido prima della 1024 se il
  prefetch non ha ancora finito (lasciato così su scelta dell'utente).
- iOS: il loader demo non implementa `cached`/`prefetch` (default `null`), comportamento invariato.

## Seguito: precarico e riserva nelle righe (stesso giorno, richiesta dell'utente)

Due dei limiti sopra («primo caricamento» e «righe dei brani senza riserva») sono stati affrontati.

- **Riserva nelle righe:** `TrackRow`, righe della coda, anteprima delle playlist intelligenti e
  recenti di Cerca usano `rememberTrackArtwork(track)` (`LocalMusicLibrary` fornita da `App`):
  la copertina dell'album è disegnata subito se in memoria, poi sostituita da quella del brano
  quando è pronta (di solito identica). La schermata statistiche non è stata toccata.
- **Precarico durante lo scroll:** `PrefetchListArtwork` (design system) osserva le righe visibili
  per chiave e carica in sequenza le 10 successive nella direzione dello scroll e 3 dall'altra
  parte (`prefetchOrder`, 3 test), annullando quando l'intervallo cambia. Stessa risoluzione
  delle righe (256), dentro la LRU attuale (~13 × 256 KiB). Collegato a Brani/Preferiti della
  Libreria, pagine di cartelle/playlist/artisti (non agli album, le cui righe non hanno cover)
  e risultati brani di Cerca, via `PrefetchTrackRowArtwork`.
- **Precarico alla pressione:** `Modifier.prefetchArtworkOnPress(artwork)` avvia la 1024 della
  pagina al primo contatto, senza consumare il tocco; se il gesto supera il touch slop (scroll)
  la richiesta viene annullata e il risultato scartato, quindi la cache non si riempie scorrendo.
  La decodifica gira nello scope del loader (`ArtworkImageLoader.prefetch`), così sopravvive
  alla card che naviga via e la pagina si unisce alla stessa richiesta (mutex per chiave).
  Collegato a PosterCard e ShortcutTile (wrapper), elementi degli scaffali/caroselli e dei
  consigli Home nei tre stili, tessere album/cartelle, righe artista/playlist/album di Cerca.

### Prove (log temporaneo `ArtworkTmp` nel loader, rimosso dopo la verifica)

| Prova | Liquid | Material | Miuix |
|---|---|---|---|
| Apertura Libreria → Brani | 19 decodifiche (≈9 visibili + 10 successive) | lista condivisa | 18 |
| Scroll di ~5 righe | 5 nuove decodifiche, righe già pronte all'ingresso | lista condivisa | 4 |
| Tocco 120 ms su scorciatoia | press → 1024 in cache dopo 25 ms, prima del rilascio; pagina con tinta reale dal primo frame | 27 ms | 42 ms |
| Scroll che parte su una card | press + decodifica avviata, nessun «cached»: annullata e scartata | — | — |
| Card già grande in Home | — | nessun precarico (1024 già in cache) | idem |

Durante le prove l'emulatore si è chiuso una volta (riavviato con il comando di CLAUDE.md,
senza wipe). Build finale con test designsystem, APK, lint (0 errori) e shared iOS riuscita;
emulatore riportato a Liquid scuro.

Limiti residui: uno scroll che parte su una card avvia comunque una decodifica che viene
scartata (costo CPU breve, nessuna memoria); le righe della Home (colonne orizzontali) e le
classifiche delle statistiche non hanno precarico; la riserva dell'album vale solo per brani
con album riconosciuto. Telefono reale ancora da provare.

## Scroll molto veloce (stesso giorno, segnalazione dell'utente)

Con fling veloci comparivano per poco i segnaposto. Misure su emulator-5554 (log temporanei,
rimossi): in 3 fling 132 decodifiche completate e **74 scartate** perché annullate (riga uscita o
finestra di precarico spostata), media 76 ms per decodifica con tutte le richieste in parallelo;
a scroll fermo restavano schermate di segnaposto per ~0,6 s. Senza contesa una copertina costa
~4 ms di tag (TagLib) + ~10 ms di decodifica JPEG campionata.

Correzioni (stessa risoluzione delle righe, nessuna dipendenza):
- `MediaStoreArtworkLoader`: al massimo 5 decodifiche contemporanee (`Semaphore`); una richiesta
  in coda si annulla liberamente, una decodifica avviata si completa (`NonCancellable`) e va in
  cache. Brani con la **stessa immagine incorporata** (byte identici, SHA-256) condividono una
  sola bitmap (`sharedCovers`, riferimenti deboli). Niente `getType` (IPC) per le chiavi audio
  di MediaStore. `EmbeddedCover` separa lettura (`frontCover`) e decodifica (`decode`).
- `PrefetchListArtwork`: finestra che cresce con la velocità (0,75 s di scorrimento, 10–60 righe,
  `prefetchAhead`), 3 richieste in parallelo nell'ordine di priorità, e **prima le copertine degli
  album** della finestra (una per album, usate subito come riserva) poi quelle dei brani
  (`prefetchKeys`). Le righe usano `Track.artwork(library)` anche per il precarico.
- 5 test su ordine, finestra e chiavi (`PrefetchOrderTest`), 36 test designsystem in tutto.

Metodo: Libreria → Brani da avvio a freddo, 6 fling forti con `adb input swipe` (distanza
variabile), contando le righe composte senza immagine né riserva per cui una copertina esisteva.

| Configurazione | Righe in ritardo |
|---|---|
| Tetto 4/2 slot, finestra 0,5 s ≤ 30 righe (5 esecuzioni) | 26–31% |
| 5/3 slot, 0,75 s ≤ 30 righe (3) | 21–22% |
| **5/3 slot, 0,75 s ≤ 60 righe — finale (6 Liquid)** | **14% complessivo** (3–21%), ritardo mediano ~80 ms |
| Finale, Material (2) / Miuix (2) | 6–8% / 4–12% |

Dopo lo scroll le decodifiche risultano p50 9 ms, p90 ~30 ms. Le schermate generative che restano
sono brani senza copertina incorporata (contenuto vero, non segnaposto).

Durante queste prove il renderer GPU dell'emulatore (gfxstream, «null ctx») è andato in crash
due volte; al secondo riavvio l'APK risultava disinstallato con i dati dell'app ancora in
`/data/data`. Dati salvati in un tar nella cartella scratch della sessione, APK reinstallato
sopra: preferenze, permesso audio e uid conservati. Emulatore riportato a Liquid scuro.

Limiti: alle velocità massime (oltre ~240 righe/s) qualche riga resta ancora per ~80 ms con il
segnaposto; la finestra è limitata dalla cache (24 MB sull'emulatore, `heapgrowthlimit` 192 MB:
~90 copertine piccole). Sul telefono reale la cache è probabilmente più grande ma non è misurata.

## Home: copertine generative tornando in cima dopo uno scroll veloce (stesso giorno)

Segnalazione con screenshot: dopo uno scroll veloce della Home, tornando in cima scorciatoie e
card «Per te» mostravano la copertina generativa. Causa misurata (log temporaneo delle espulsioni
della LRU, rimosso): **una sola cache da 24 MB** (1/8 dell'heap di 192 MB dell'emulatore) per tutte
le taglie e **due sole taglie**, 256 e 1024 px: i caroselli da ~460 px venivano decodificati a 1024
(4 MB l'uno). Una discesa e risalita veloce: 30 decodifiche, 11 a 1024 px, **26 espulsioni**
(15 miniature), cache piena a 23,3/24 MB → al ritorno le copertine in cima andavano ridecodificate.

Correzione (`MediaStoreArtworkLoader`, `ArtworkImages.kt`):
- due LRU separate, miniature (≤ 256 px) e copertine più grandi, ognuna da 1/10 dell'heap
  (1/5 in tutto invece di 1/8: i pixel delle bitmap sono in memoria nativa da Android 8);
- taglia intermedia `MEDIUM_ARTWORK_PX` = 512: ogni vista riceve la prima taglia **almeno grande
  quanto lei** (`ARTWORK_SIZE_BUCKETS`), quindi nessuna copertina è disegnata sotto la propria
  risoluzione a schermo; le viste oltre 512 px restano a 1024;
- una taglia mancante si ricava ridimensionando la più piccola taglia maggiore già in memoria;
  il sostituto temporaneo usa la più grande taglia minore disponibile.

| Stessa prova (avvio a freddo, 4 fling giù + 5 su) | Prima | Dopo |
|---|---|---|
| Liquid: decodifiche / a 1024 px / espulsioni | 30 / 11 / 26 | 17–18 / 1–2 / 0–3 (solo 512) |
| Material | — | 22 / 8 / 9 (solo 512–1024; il carosello grande supera 512 px) |
| Miuix | — | 18 / 2 / 0 |

Nessuna miniatura espulsa e nessuna copertina ridecodificata; gli screenshot presi subito dopo
il ritorno in cima mostrano le copertine reali nei tre stili. 36 test designsystem, APK, lint
(0 errori) e shared iOS riusciti; emulatore riportato a Liquid scuro.
Limite: la memoria massima per le copertine sale da 1/8 a 1/5 dell'heap; non misurata sul telefono.
