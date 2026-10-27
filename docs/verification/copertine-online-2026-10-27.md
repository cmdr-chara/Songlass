# Copertine online (#9): cosa è stato provato

27 ottobre 2026. Base `0ffb850` + fondamenta di rete + lavoro locale non committato (working tree
condiviso con altri agenti). Feature #9 della sequenza Poweramp: ricerca copertine con iTunes
Search API e download opt-in. Direzione e scelte: `docs/design/copertine-online-2026-10-27.md`.

## Implementato

- **Core** (`core/artwork/`): URL di ricerca e parsing robusto della iTunes Search API, filtro per
  artista/album normalizzati con ordinamento, upgrade dell'URL 100 px → 600 px (fallback all'URL
  originale), client di ricerca sul `HttpTransport` condiviso con errori distinti
  (offline/timeout/provider/malformed), downloader di byte dietro interfaccia iniettabile, policy
  "l'interruttore decide prima", cache privata con indice, limiti, rimozione, svuotamento e
  precedenza locale > scaricata > generata.
- **Preferenze** append-only: `onlineArtworkEnabled` (default **off**), `onlineArtworkWifiOnly`
  (default **on**), con `SettingsTarget`, sinonimi IT/EN, sezione in Aspetto, reset di Aspetto e
  test.
- **UI**: pulsante sulla pagina album, indicatore «Copertina scaricata», pagina di scelta dei
  candidati con anteprime e conferma, comando di rimozione, stato di errore leggibile; sezione
  «Copertine online» nelle Impostazioni con «Rimuovi tutte» quando la cache non è vuota. Testi IT+EN
  in `artwork_online.xml`. Solo primitive esistenti, quindi presente nei tre stili senza
  `if (stile == …)`.
- **Privacy**: solo artista e album come termine di ricerca; nessun titolo, nome file, percorso,
  audio o ID di libreria. `docs/PRIVACY.md` aggiornata con provider, dati inviati e limiti della
  cache privata.
- **Android**: directory `files/online-covers`, downloader HTTPS a byte, rilevamento connessione a
  consumo; una riga aggiunta al manifest (`ACCESS_NETWORK_STATE`, permesso normale, nessun prompt).
- **iOS**: nessun motore HTTP provato su dispositivo, quindi `rememberPlatformOnlineArtwork()`
  restituisce null e voce/sezione restano nascoste.

## Test automatici (nessuna rete)

`core/src/commonTest/.../core/artwork/` (42 test nuovi, tutti verdi):

| File | Test | Copre |
| --- | --- | --- |
| `ITunesArtworkTest` | 11 | URL (parametri, `%20`/UTF-8, country non valido, limit), parsing della fixture, match artista/album, suffissi di edizione, upgrade 600/1000 px e fallback, deduplica, limit, payload vuoto/malformato, entry scartate |
| `ITunesArtworkLiveShapeTest` | 1 | forma di una risposta reale del provider (vedi sotto): URL con `.jpg` anche nel percorso e token di dimensione solo in coda, riscritto a 600 px |
| `ArtworkSearchTest` | 7 | trasporto finto: candidati, nessun risultato, 400/403/404/429/500/503 → provider error, timeout/offline/malformed distinti, corpo non JSON, nessuna richiesta senza album, country configurabile |
| `DownloadedArtworksTest` | 11 | salvataggio e rilettura byte per byte, indice dopo un riavvio, file sparito potato, rimozione, svuotamento, indice corrotto/sconosciuto, entry con nome estraneo ignorata, sfratto per numero e per byte, copertina singola oltre il tetto conservata, scrittura rifiutata, revisione |
| `ArtworkCoversTest` | 6 | matrice di precedenza, identità artista+album, chiavi normalizzate, nomi file deterministici, policy di rete |
| `OnlineArtworkSettingsTest` | 6 | default off/on, persistenza, reset di Aspetto, altre aree non toccate, ricerca IT/EN, voci nascoste senza motore |

Fixture JSON: scritte a mano sulla forma documentata pubblicamente dalla iTunes Search API
(`wrapperType`, `collectionId`, `artistName`, `collectionName`, `artworkUrl100`, `artworkUrl60`),
poi **confrontate con una risposta reale** del provider (`term=The Beatles Abbey Road`,
`country=IT`, `limit=2`) recuperata il 27 ottobre 2026 **fuori dall'app** (strumento del banco di
lavoro, non una richiesta dell'app): la forma dei campi coincide e gli URL hanno rivelato una
struttura non prevista dalla fixture scritta a mano — un `.jpg` anche nel percorso e il token di
dimensione solo in coda. Quel caso ora è un test (`ITunesArtworkLiveShapeTest`). Resta non
provato ciò che l'app riceve eseguendo davvero la richiesta (TLS, User-Agent, timeout, CDN).

Trasporto e store sono finti: `FakeHttpTransport` (già in `core/commonTest/net`) e
`FakeArtworkFileStore` (in memoria). Nessun test apre una socket o scrive su disco.

## Gate offline

Comandi eseguiti con lo script sandbox serializzato, offline:

```bash
./.sandbox/gradle.sh --offline -q :core:testAndroidHostTest :androidApp:assembleDebug
./.sandbox/gradle.sh --offline -q :androidApp:lintDebug
./.sandbox/gradle.sh --offline -q :shared:compileKotlinIosArm64
```

- `:core:testAndroidHostTest`: **1229 test, 0 fallimenti** (152 classi di test, incluse le 42
  aggiunte da questa feature), verde offline.
- `:androidApp:assembleDebug`: **verde offline**; APK debug in
  `androidApp/build/outputs/apk/debug/androidApp-debug.apk` (61.318.709 byte), ricompilato dopo
  l'ultima modifica al codice.
- `:androidApp:lintDebug`: **0 errori / 18 avvisi**, gli stessi 18 già presenti nella baseline
  (SharedPreferences, Media3, widget, servizio esportato nel manifest…): nessun avviso nuovo e
  nessuno nei file di questa feature.
- `:shared:compileKotlinIosArm64`: **verde offline**, senza errori e senza avvisi nei file di
  questa feature. È un controllo di compatibilità di compilazione: non è una prova di runtime iOS.

L'esito è stato verificato *dopo* che il lato core di Last.fm (task-7) ha smesso di rompere
`AppSettings`; le prove precedenti erano rosse per file di altri agenti, non per questa feature.
`:shared:compileAndroidMain` è verde, quindi il codice comune e gli actual Android compilano.

## Non verificato (dichiarato, non provato)

- **Nessuna richiesta HTTP reale** è partita dall'app: ricerca, download dell'immagine, redirect del
  CDN, disponibilità effettiva delle risoluzioni 600/1000 px sul CDN Apple. La sola cosa verificata
  contro il provider reale è la forma del JSON di ricerca (fuori dall'app, vedi sopra).
- **Nessuna prova su dispositivo o emulatore** della feature: apertura della pagina, anteprime,
  conferma, copertina scaricata sulla pagina album, rimozione, tre stili, testo al 150%, TalkBack,
  connessione a consumo reale.
- **Downloader binario**: HTTP non reale, quindi timeout, limite di 2 MiB, tipo non-immagine e
  downgrade da redirect sono corretti rispetto al codice e alle API usate ma non osservati.
- **Rilevamento della connessione a consumo**: richiede `ACCESS_NETWORK_STATE`; senza permesso
  effettivo (o su un dispositivo che non lo riporta) il codice assume "a consumo" e attende il
  Wi-Fi. Non provato su rete mobile.
- **iOS**: tutto nascosto per costruzione; nessuna prova che il nascondimento sia visibile
  sull'interfaccia iPhone (la build iOS è ancora una demo muta).
- **Cache su disco**: sfratti, indice riparato e rename atomico sono testati solo con lo store in
  memoria; il limite di 32 MiB/120 elementi non è stato misurato con file reali.
- **Licenze/termini del provider**: iTunes Search API è pubblica e senza chiave ma ha condizioni
  d'uso proprie; non è stata fatta una valutazione legale per la pubblicazione.

## Limiti dichiarati sul comportamento

- La copertina scaricata e applicata compare sulla **pagina album** (testata e tinta della pagina);
  le righe di brano e le altre schermate continuano a usare la copertina del file in questo
  incremento. Non è stato allargato lo scope.
- La copertina scaricata non viene scritta nei tag dei file né in MediaStore, e non viene
  incorporata nei backup `.songlass` (non è fra le chiavi `settings.*`/`library.*`/`home.*`).
- La pagina di scelta invia solo artista e album dell'album logico; con l'interruttore spento non
  contatta il provider e mostra la spiegazione.
- Con «Solo Wi-Fi» e connessione sconosciuta/assente l'app non scarica: mostra l'attesa del Wi-Fi.
  Un telefono in mobilità senza Wi-Fi vede quindi quel messaggio invece di un errore di rete.

## File toccati

- `core/src/commonMain/kotlin/dev/cmdrchara/songlass/core/artwork/` (4 file nuovi)
- `core/src/commonTest/kotlin/dev/cmdrchara/songlass/core/artwork/` (6 file nuovi)
- `core/src/commonMain/kotlin/dev/cmdrchara/songlass/core/settings/` (AppPreferences,
  AppSettings, SettingsSearch: aggiunte append-only)
- `shared/src/commonMain/kotlin/dev/cmdrchara/songlass/ui/` (OnlineArtwork.kt,
  OnlineArtworkScreen.kt, OnlineArtworkSettings.kt nuovi; aggiunte additive a SettingsScreen,
  SettingsSearchContent, SettingsSearchNavigation, LibraryScreens, AppState)
- `shared/src/commonMain/kotlin/dev/cmdrchara/songlass/App.kt` (provider del servizio, loader
  decorato, route della pagina, tinta della pagina album)
- `shared/src/androidMain/kotlin/dev/cmdrchara/songlass/ui/OnlineArtworkPlatform.android.kt`,
  `shared/src/iosMain/kotlin/dev/cmdrchara/songlass/ui/OnlineArtworkPlatform.ios.kt`
- `shared/src/commonMain/composeResources/values{,-it}/artwork_online.xml`
- `androidApp/src/main/AndroidManifest.xml` (una riga)
- `docs/PRIVACY.md`, questo documento, `docs/design/copertine-online-2026-10-27.md`

Nessun commit: committa il Lead. Nessuna nuova dipendenza.
