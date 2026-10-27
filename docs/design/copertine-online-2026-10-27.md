# Copertine online: ricerca iTunes e download opt-in (#9)

27 ottobre 2026. Base `0ffb850` + fondamenta di rete (task-4) + lavoro locale non committato.
Feature #9 della sequenza Poweramp. Nessuna nuova dipendenza: usa `HttpTransport`/helper JSON di
`core/net`, i componenti dei tre stili già esistenti e il solo `ACCESS_NETWORK_STATE` aggiunto al
manifest.

## Perimetro

Due metà separate, con un confine netto:

- **Rete**: ricerca dei candidati con la iTunes Search API pubblica (nessuna chiave, nessun
  account) e download dell'immagine scelta. Solo HTTPS, solo artista e album come termine.
- **Archivio locale**: copertina scaricata in una directory privata dell'app, legata all'**album
  logico** (artista + album normalizzati), mai a un ID MediaStore o a un percorso. Nessuna
  scrittura nei file audio, in MediaStore o nella cache condivisa delle immagini.

Fuori da questo incremento, per scelta: applicare la copertina a tutte le righe di brano
dell'album fuori dalla pagina album (l'indicatore e la copertina sono sulla pagina album e nella
sua tinta), scrittura dei tag incorporati, ricerca automatica in background, suggerimenti
cachati non confermati, motore iOS.

## Provider

`https://itunes.apple.com/search?term=<artista album>&media=music&entity=album&limit=8&country=IT`

| Aspetto | Scelta | Motivo |
| --- | --- | --- |
| Chiave | nessuna | API pubblica documentata; nessun segreto da distribuire |
| Country | `IT` per default, parametro configurabile nel client | il catalogo dipende dallo store |
| Limit | 8 (massimo richiedibile 50), sempre nella richiesta | candidati sufficienti, pochi download di anteprima |
| Termine | artista + album, i soli tag; encodifica RFC 3986 (`%20` per lo spazio) | nessun titolo, nome file o percorso |
| Risposta | `parseJsonOrNull` + lettori stretti; nessun `@Serializable` | payload non fidato, campi tipizzati |

Dell'entry servono solo `collectionId` (per deduplicare), `artistName`, `collectionName`,
`artworkUrl100`/`artworkUrl60`. Un entry con `wrapperType` diverso da `collection`, senza titolo,
senza artwork HTTPS o con forma sbagliata viene scartato: non blocca gli altri.

## Match e ordinamento

Normalizzazione condivisa con la chiave dell'album: minuscole, accenti latini ripiegati,
punteggiatura → spazio singolo. Regole:

- **Album**: uguaglianza (100), uguaglianza dopo aver scartato le parentesi/edizioni `(Remastered)`
  (95), sottoinsieme di parole in un verso (85/80, es. tag locale con `(Super Deluxe)`),
  prefisso (75/70), titolo prima di `" - "` (65, es. `… - EP`). Sotto 60 il candidato è scartato.
- **Artista**: uguale (100), prefisso (90), insieme di parole (80/75). Se il tag artista locale è
  vuoto il confronto è neutro (40) e decide l'album; un artista diverso senza relazione scarta il
  candidato.
- Punteggio = album + artista, ordinamento decrescente, poi `collectionId` stabile; deduplica per
  `collectionId`; risposta limitata.

## Risoluzione dell'immagine

L'API restituisce `…/100x100bb.jpg`. La stessa immagine è disponibile a bounding box maggiori:
l'URL viene riscritto sull'ultima occorrenza del token `<n>x<n><flags>.<ext>`, conservando
estensione e flag. Si scarica a **600 px** e si mostra l'anteprima a **100 px**. Se l'URL non ha
quel token, o la riscrittura non resta HTTPS, si usa l'URL originale del provider: nessun URL
inventato. Gli URL senza HTTPS vengono rifiutati prima della richiesta.

## Identità e archivio

- `ArtworkSubject(artist, album)` con `key = normalize(artist) + "|" + normalize(album)`; album
  vuoto → nessun soggetto. Il nome file è `cover-<FNV-1a 64 bit esadecimale>.img`: deterministico,
  senza titoli o percorsi nel nome, 1 collisione attesa in 2^64.
- Un `index.json` accanto alle immagini conserva la mappa (artista, album, file, dimensione,
  timestamp) e una versione di formato; viene riletto a ogni avvio, le entry con file mancante o con
  un nome che non corrisponde al soggetto vengono scartate e l'indice riparato. Un indice corrotto
  o di versione futura equivale a cache vuota: mai un errore bloccante.
- Limiti: 32 MiB e 120 elementi; oltre, si elimina la copertina più vecchia finché rientra. La
  copertina appena salvata non viene mai eliminata in quel passaggio, anche se da sola supera il
  tetto (l'utente l'ha chiesta).
- Scrittura con file temporaneo + rename: una copertina è la precedente o la nuova, mai un'immagine
  troncata. `read`/`write`/`delete` stanno dietro `ArtworkFileStore`, quindi i test usano una
  implementazione in memoria.

## Precedenza

`ArtworkCovers.source(hasLocalCover, hasDownloadedCover, applied)`:

1. una copertina scaricata **applicata dall'utente** vince su quella locale (altrimenti
   «ripristina la copertina locale» non avrebbe significato);
2. altrimenti **locale** (immagine incorporata o della cartella) prima di quella scaricata;
3. poi **scaricata** (caso di una cache senza scelta esplicita, oggi non prodotta);
4. infine **generata**.

Il codice chiama la funzione con `hasLocalCover = true` quando l'album ha la sua pipeline locale:
la regola esplicita resta la sola a decidere e resta testata in tutti i casi.

## Download: perché un percorso separato

`HttpTransport.Success.body` è **testo** già decodificato in UTF-8: un JPEG o un PNG passerebbe
per sostituzioni di caratteri e sarebbe corrotto. Il contratto di rete è condiviso con Last.fm e
non va esteso in questa feature, quindi le immagini usano un downloader dedicato, iniettato:

- solo HTTPS assoluto; redirect seguiti dal sistema ma l'URL finale deve restare HTTPS;
- `image/*` o tipo assente, dimensione dichiarata e letta limitate a 2 MiB;
- timeout di connessione 10 s, di lettura 20 s;
- stesso User-Agent identificabile del trasporto testuale (`Songlass/0.1.0 (Android)`);
- nessun log e nessuna persistenza dell'URL; errori mappati sugli stessi `HttpFailureKind`.

`OnlineArtworkPolicy.canUseNetwork` decide prima di ogni richiesta: interruttore utente, motore
presente, e — con «Solo Wi-Fi» — connessione non a consumo. Una connessione **sconosciuta** conta
come a consumo (non si spendono dati mobili per un dubbio).

## UI

- **Pagina album** (`LibraryScreens.AlbumScreen`): accanto al pin un pulsante `AppIcons.Search`
  («Cerca copertina online», `selected` quando una copertina scaricata è attiva). Sotto la testata,
  se la copertina è scaricata, una riga «Copertina scaricata» («indicatore»). Con una copertina
  applicata, la tinta della pagina (navbar, status bar) segue la copertina mostrata.
- **Pagina di scelta** (`OnlineArtworkScreen`, nuova): copertina attuale con lo stato
  («Dai file dell'album» / «Copertina scaricata») e comando di rimozione; nota privacy; poi una
  sola condizione per volta: disattivata (con apertura delle Impostazioni), in attesa del Wi-Fi,
  ricerca in corso, nessun risultato, errore con «Riprova», candidati con anteprima 100 px e
  conferma «Usa questa copertina». Conferma → download 600 px, salvataggio, ritorno all'album.
- **Impostazioni → Aspetto**: sezione «Copertine online» con i due interruttori, la spiegazione del
  flusso e la riga «N copertine salvate · Rimuovi tutte» quando la cache non è vuota. La sezione e
  le due voci di ricerca compaiono **solo** dove esiste un motore HTTP (oggi Android).
- Tutto composto con le primitive esistenti (`SettingsPageGroup`, `ListRow`, `AlbumArt`,
  `ActionButton`, titoli di pagina dello stile): nessun `if (stile == …)` nelle schermate, nessun
  componente nuovo nei tre temi.
- Il pulsante e la sezione usano `LocalOnlineArtwork`, nullo su iOS; lì `platformHttpTransport()`
  è già nullo e la feature resta nascosta invece di promettere una ricerca che non gira.

## File

- `core/.../core/artwork/`: `ArtworkCovers.kt` (identità, precedenza, normalizzazione),
  `ITunesArtwork.kt` (URL, parsing, match, risoluzione), `ArtworkSearch.kt` (client + downloader +
  policy), `DownloadedArtworks.kt` (file store, indice, limiti).
- `core/src/commonTest/.../core/artwork/`: 6 file di test con trasporto e store finti.
- `core/settings`: `AppPreferences`, `AppSettings`, `SettingsSearch` (append-only).
- `shared/.../ui/`: `OnlineArtwork.kt` (platform expect/actual, controller, loader decorato,
  risoluzione della copertina), `OnlineArtworkScreen.kt`, `OnlineArtworkSettings.kt`,
  minime aggiunte additive a `SettingsScreen`, `SettingsSearchContent`, `SettingsSearchNavigation`,
  `LibraryScreens`, `AppState`, `App`.
- `shared/src/androidMain/.../ui/OnlineArtworkPlatform.android.kt` (directory, downloader,
  connessione), `shared/src/iosMain/.../ui/OnlineArtworkPlatform.ios.kt` (null).
- `shared/src/commonMain/composeResources/values{,-it}/artwork_online.xml` (testi IT+EN).
- `androidApp/src/main/AndroidManifest.xml` (una riga: `ACCESS_NETWORK_STATE`).
- `docs/PRIVACY.md` (provider e dati inviati), questo documento e
  `docs/verification/copertine-online-2026-10-27.md`.
