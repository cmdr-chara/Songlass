# Songlass — Contesto del progetto

> Nome di lavoro: **Songlass** (canzone + vetro). Alternative valutate: Kaleidotone, Glasstone.
> Il nome NON è ancora verificato legalmente (vedi sezione "Da verificare").

## Obiettivo

Un music player per **Android e iOS** che riproduce la musica locale e offre
**tre interfacce completamente diverse**, selezionabili dall'utente in
Impostazioni ("UI Style"), tutte con un forte carattere "vetro":

1. **Apple Liquid Glass** — **stile principale e predefinito** (vedi sotto)
2. **Miuix** (stile HyperOS) — in un secondo momento
3. **Material Glass** (fan-made, basato sul file Figma "Google Sea Glass") — in un secondo momento

### Direzione di design (decisa il 2026-10-17)

- **Riferimento ufficiale da seguire: https://developer.apple.com/design/** (in particolare le Human Interface
  Guidelines: https://developer.apple.com/design/human-interface-guidelines/). Prima di progettare un componente o
  una schermata, consultare la sezione HIG corrispondente (es. tab bar, sheet, slider, materiali, tipografia,
  accessibilità) e seguirla; in caso di dubbio prevale la HIG.
- Lo stile principale segue le **Apple Human Interface Guidelines** e il linguaggio di **Apple Music**
  (iOS 26, Liquid Glass): struttura delle schermate, tab bar che si restringe durante lo scorrimento, mini player,
  schermata In riproduzione, tipografia, spaziature, gesti e animazioni.
- **Stesso aspetto su Android e iOS.**
- **Limite importante:** l'app deve *seguire il linguaggio* Apple, non *spacciarsi* per un'app Apple.
  L'App Store Review Guideline **5.2.5** vieta app "confusingly similar" a prodotti/interfacce/app Apple esistenti
  (testo esatto da riverificare su developer.apple.com/app-store/review/guidelines). Quindi:
  - identità propria: nome, icona, colore principale (non il rosso di Apple Music);
  - niente logo Apple, marchi Apple, emoji Apple, icone o asset copiati da Apple Music;
  - icone: SF Symbols solo su iOS (licenza limitata alle piattaforme Apple, da verificare); su Android serve un set
    di icone libero simile.
- **Font:** SF Pro non si può distribuire su Android (licenza Apple, da riverificare). Su iOS usare il font di sistema
  (verificare come Compose Multiplatform lo espone); su Android un font libero simile (es. Inter).
- Riferimenti visivi in `references/` (solo uso personale, esclusi da git; i materiali Apple hanno una nota legale
  che ne vieta l'uso commerciale e la modifica).

## Decisioni già prese

- **Linguaggio/UI: Kotlin + Compose Multiplatform**. Rust e Slint sono stati scartati.
  - Slint: il blur dello sfondo (`backdrop-blur`) è stato integrato nel repository a ottobre 2026
    ma, da quanto trovato, non è ancora rilasciato e funziona solo con il renderer Skia;
    il supporto iOS era ancora in anteprima; non esistono componenti "glass" pronti.
  - Compose Multiplatform ha librerie già rilasciate per blur e vetro (vedi sotto).
- **Rust**: non serve come linguaggio principale. Un music player è soprattutto integrazione con la piattaforma
  (riproduzione in background, notifiche, schermata di blocco, Bluetooth, Android Auto/CarPlay).
  Si può aggiungere in seguito un modulo Rust dietro un'interfaccia pulita, solo se serve un motore audio
  personalizzato (equalizzatore, gapless, DSP).
- Si usano i **player nativi delle piattaforme** per l'audio, non un motore custom (almeno all'inizio).

## Stack e librerie candidate (verificare sempre le versioni attuali prima di usarle)

### Versioni verificate il 2026-10-17 (fonti ufficiali + metadati Maven)

Per scelta dell'utente si usano le **ultime versioni**, anche dove superano la matrice testata da Kotlin 2.4.21 (AGP ≤ 9.3.1, Gradle ≤ 9.7.0). In caso di problemi di build, tornare ad AGP 9.3.1 + Gradle 9.7.0.

| Componente | Versione in uso | Ultima stabile | Note |
|---|---|---|---|
| Kotlin + plugin Compose compiler | 2.4.21 | 2.4.21 | Il plugin compose deve avere la stessa versione di Kotlin. 2.5.0 previsto a dic. 2026 |
| Compose Multiplatform | 1.12.2 | 1.12.2 | iOS **stabile**. Min: Android API 21, iOS 14 |
| Android Gradle Plugin | **9.4.1** | 9.4.1 | Non testato ufficialmente con Kotlin 2.4.21 (testato fino a 9.3.1) |
| Gradle | **9.8.1** | 9.8.1 | Non testato ufficialmente con Kotlin 2.4.21 (testato fino a 9.7.0) |
| JDK | 17+ | — | Richiesto da AGP 9 |
| Xcode | 26.4 | — | Indicato per Kotlin 2.4.20–2.4.21 |
| compileSdk / targetSdk | 37 / 36 | — | Google Play richiede targetSdk 36 dal 31/08/2026 |
| **minSdk** | **33** (Android 13) | — | Deciso il 2026-10-17: blur e rifrazione ovunque senza fallback, solo `READ_MEDIA_AUDIO` per i permessi, lingua per app nativa |
| Lifecycle/ViewModel (`org.jetbrains.androidx.lifecycle`) | 2.11.0 | 2.11.0 | Abbinata a CMP 1.12.2 |
| Navigation (`org.jetbrains.androidx.navigation`) | da decidere | 2.9.2 stabile | CMP 1.12.2 è abbinato a 2.10.0-rc01; valutare anche Navigation3 (1.1.2 stabile) |
| Media3 (ExoPlayer) | 1.11.1 | 1.11.1 | minSdk 23 |
| DataStore | 1.2.1 | 1.2.1 | **Supporto iOS non confermato** dalla pagina ufficiale: verificare prima di sceglierlo |
| Haze | 2.0.1 | 2.0.1 | Mantenuto attivamente; il modulo `haze-glass` è **sperimentale** |
| Kyant backdrop (`io.github.kyant0:backdrop`) | 2.0.1 | 2.0.1 | Ora stabile e multiplatform (Android, iOS, …), Apache-2.0, basso livello |

Material3 per CMP (`org.jetbrains.compose.material3`) abbinato a 1.12.2 è solo **alpha** (1.12.0-alpha03):
per lo stile Apple non serve, evitarlo se possibile.

Fonti: kotlinlang.org/docs/releases.html, kotlinlang.org/docs/multiplatform/multiplatform-compatibility-guide.html,
github.com/JetBrains/compose-multiplatform/releases, developer.android.com/build/releases/gradle-plugin,
gradle.org/releases, developer.android.com/google/play/requirements/target-sdk,
developer.android.com/jetpack/androidx/releases/media3, developer.android.com/jetpack/androidx/releases/datastore,
github.com/chrisbanes/haze/releases, github.com/Kyant0/AndroidLiquidGlass.

Non verificato: minimo Xcode stretto per CMP 1.12, compileSdk richiesto da Media3, moduli esatti generati oggi
dal wizard kmp.jetbrains.com.

Per la documentazione aggiornata delle librerie usare il server MCP **Context7** (configurato a livello utente).

### Librerie

- Kotlin, Compose Multiplatform (Android + iOS).
- **miuix-kmp**: design system in stile HyperOS per Compose (visto in uso alla v0.9.0 in un altro progetto; versione attuale non verificata).
- **Haze** (Chris Banes): blur dello sfondo per Compose Multiplatform; Haze 2 ha moduli per blur e "glass".
- **kyant.backdrop**: libreria per sfondo sfocato/vetro con rifrazione, ora 2.0.1 stabile e multiplatform.
- Esistono anche librerie KMP "liquid glass" con rifrazione, riflessi e ombre (molto giovani, versioni alpha/0.x):
  valutarle caso per caso, senza dipenderne ciecamente.
- Persistenza (decisa il 2026-10-17): **nessuna libreria**. `KeyValueStore` nel `core`, implementato con
  `SharedPreferences` (Android) e `NSUserDefaults` (iOS). Basta per preferiti e impostazioni; valutare
  DataStore/SQLite solo se servono dati strutturati (playlist, cronologia). I preferiti sono salvati per id
  MediaStore: se un file viene rimosso e reindicizzato, l'id può cambiare.

## I tre stili

### 1. Miuix (HyperOS)
- Usare **miuix-kmp** per componenti, colori e tipografia in stile HyperOS.
- Riferimento visivo: l'app SukiSU Ultra ha una scelta "UI Style" con Miuix e Material:
  barra inferiore fluttuante a pillola, card grandi e arrotondate con spazio tra loro, interruttori compatti.
- Dalle schermate non si capisce se la barra fluttuante sia vero blur o solo trasparenza.

### 2. Apple Liquid Glass
- Blur reale dello sfondo (Haze / kyant.backdrop / libreria KMP liquid-glass).
- La rifrazione "liquida" esatta di Apple è la parte più difficile: puntare a una buona approssimazione.
- Il blur è costoso: prevedere **livelli di qualità** e un fallback senza blur sui dispositivi lenti,
  evitare di annidare più strati di backdrop-blur e non animare direttamente il filtro (animare opacità/trasformazioni).

### 3. Material Glass (da "Google Sea Glass", file Figma Community)
- **Implementato il 2026-10-18** (`theme-materialglass`), selezionabile in Impostazioni → Stile interfaccia
  (`InterfaceStyle` nel core, chiave `settings.interface_style`). Riusa i componenti di Liquid Glass (struttura,
  gesti, animazioni) e ne cambia l'aspetto tramite `GlassLook` (`theme-liquidglass/Look.kt`: superficie del vetro
  di navigazione, superficie dei controlli, selezione, raggi). `LiquidLook` è l'aspetto Apple, `MaterialLook` la
  ricetta del file: tinta al 33%, blur, rifrazione e aberrazione cromatica (Haze), luce interna dall'alto,
  riflesso dal basso, bordo chiaro, grana statica e bagliore colorato sotto (solo controlli tra 56 dp di larghezza
  e 96 dp di altezza: sotto i pulsanti piccoli sembrava una goccia). I controlli nei contenuti non campionano lo
  sfondo (stessa ricetta senza blur). La selezione della barra è descritta nella nota di leggibilità sotto. Raggi ×1,6.
- **Componenti espressivi** (ispirazione: screenshot di PixelPlayer, licenza proprietaria, solo idee):
  `MaterialLook` ridefinisce barra di avanzamento **ondulata** (l'onda scorre
  mentre suona e si appiattisce in pausa o trascinando; ferma con Riduci movimento), **trasporto a pillole** con Play
  più largo nel colore vivo (squadrato mentre suona, tondo in pausa) e **righe come card** separate (non dentro i
  gruppi delle Impostazioni/categorie). `SeekBar` ha ora il parametro `isPlaying`.
- **Struttura Material 3** (2026-10-18, su richiesta: "più Material design", riferimenti in `references/material-glass/`:
  Gramophone, Rhythm, PixelPlayer, InnerTune, pagine M3 Expressive). Il vetro resta quello del file, cambiano i
  componenti tramite nuovi agganci di `GlassLook` (predefiniti = Liquid): `NavigationBar` (barra di navigazione
  fluttuante con tutte le destinazioni, Cerca compresa, icona sopra l'etichetta e indicatore a pillola che si
  allarga dal centro; niente cerchio separato), `minimizesOnScroll = false`, `bottomSheets` (menu come bottom sheet
  attaccato al bordo con maniglia, icone a sinistra, senza Annulla), `backIcon` e `BackButton` (freccia su cerchio
  tonale al posto di "‹ Indietro"; nuova primitiva `BackButton`, `BackLink` la usa), `SettingsChoiceRow` con radio
  button, `SettingsToggleRow` con switch M3 (traccia contornata e pallino piccolo da spento, pieno con spunta da
  acceso), `SegmentedControl` come button group connesso con spunta, e `pressIndication` = `MaterialRipple`
  (strato di stato + onda dal punto toccato, scritto con foundation: nessuna dipendenza Material).
- **Regola (2026-10-18, dall'utente): ogni componente nuovo o rifatto va progettato per entrambi gli stili**, Liquid
  in idioma iOS 26 e Material in idioma M3 Expressive: aggancio in `GlassLook` (predefinito Liquid) + override in
  `theme-materialglass`, verificati entrambi in chiaro e scuro.
- **Leggibilità della navigation bar** (2026-10-18, richiesta utente): in Material la capsula selezionata
  comprende **icona ed etichetta**, entrambe in `onPrimaryContainer`, con bordo leggero e ripple sulla stessa
  sagoma. È una variante voluta della selezione M3 limitata all'icona; mantenere le etichette. Nuovo aggancio
  `GlassLook.navigationBarSurface` con default Liquid e override Material: profilo ottico e contrasto della sola
  barra, separati da `navigationSurface` del mini player. Material: base tonale, lente più forte e meno
  aberrazione; Liquid: lente più forte, base più stabile, selezione contornata e accento più leggibile su icona
  e testo. Restano ricerca separata e trascinamento Liquid; superfici solide con Riduci trasparenza, transizioni
  immediate con Riduci movimento. Verifica: `docs/verification/navigation-2026-10-18.md`.
- **Mini player e volume** (2026-10-18, entrambi gli stili): il mini player si scorre di lato per cambiare brano
  (sinistra = successivo, destra = precedente con `skipToPreviousTrack`, che ignora la soglia dei 3 s; azioni
  di accessibilità equivalenti; parti comuni in `MiniPlayerParts.kt`). Liquid: capsula iOS 26 invariata. Material:
  copertina a quadrato arrotondato, Play in cerchio primario con indicatore di avanzamento circolare, Avanti con
  ripple. Volume Liquid: trascinamento relativo, binario che si ispessisce e si allunga come gomma oltre gli estremi
  (l'altoparlante da quel lato si gonfia) e torna con una molla. Volume Material: slider M3 Expressive (traccia
  24 dp, maniglia verticale con spazi ai lati che si assottiglia tenuta, icona dentro la traccia, punto di fine).
- **Home e Libreria Material** (2026-10-18): nuova primitiva `ArtworkShelf` (`ShelfItem`, `ShelfStyle.Carousel`/`Pins`)
  per le file orizzontali (Aggiunti di recente, Le tue playlist, Fissati, Playlist della Libreria); `PosterCard`,
  `ShortcutTile`, `CollectionTile` passano da `GlassLook`. Liquid: invariato (scaffali di Apple Music). Material:
  **carosello multi-browse M3** (`MaterialCarousel.kt`: elementi grandi, poi uno medio e uno piccolo che crescono
  entrando, quello che esce all'inizio si restringe; maschere su copertina di misura fissa, titolo sulla copertina
  che svanisce restringendosi, fling che si ferma su un elemento, scorrimento accessibile), azioni come pulsanti
  tonali sopra il carosello, **forme espressive** nostre (`MaterialShapes.kt`: cookie, trifoglio, sole, arco, fiore;
  formule polari, nessun asset) per Fissati, artisti, icone delle categorie e pile di copertine, card "Per te" con
  copertina piena, motivo in un chip e titolo sopra, scorciatoie come card tonali con copertina inserita.
- **Pagine e Cerca** (2026-10-18, entrambi gli stili): nuove primitive `CollectionDetails` (tipo, titolo, artista,
  dettagli, Play/Casuale e azione extra sotto la copertina di album, cartelle, playlist e artisti), `FilterChips`
  e `ArtistAvatar`; `SearchField` ha il pulsante per cancellare; `IconButton` e `Tag` passano da `GlassLook`.
  Liquid: dettagli e cerchi come prima, pillole d'ambito di Apple Music in Cerca, ⓧ nel campo, avatar tondo.
  Material: chip di tipo, artista nel colore primario, **button group** (Play pieno e Casuale tonale con etichetta;
  quello premuto si allarga e si squadra, il vicino cede), puntina come **toggle che cambia forma**, filter chip con
  spunta, barra di ricerca M3 da 56 dp, avatar a biscotto. La pagina **artista** ora è come quella degli album
  (copertina, tinta, Play/Casuale, album in uno scaffale, poi i brani) e le barre seguono la tinta anche su artisti e
  playlist. Cerca: chip Tutto/Brani/Album/Artisti/Playlist (solo i tipi con risultati); Tutto mostra un'anteprima.
- **Cerca prima della digitazione** (2026-10-18): mostra gli elementi effettivamente aperti da Cerca
  (brani, album, artisti e cartelle/playlist), con copertina, tipo, rimozione singola e Cancella tutto.
  `core/search/SearchHistory` salva al massimo 20 identità uniche, le riporta in testa quando riaperte e le
  risolve sulla libreria filtrata corrente; esclusioni temporanee non cancellano le identità salvate. Nessuna
  cronologia delle parole digitate. Senza recenti visibili, `SearchSuggestions` offre fino a 6 artisti e 6 album
  locali ordinati per aggiunta recente (brani se non ci sono album). Non inventa generi o contenuti online.
  Le composizioni riusano `ArtworkShelf`, `ListRow`, `ArtistAvatar`, `ActionButton` e `IconButton`, già instradati
  tramite `GlassLook`: scaffali/cerchi Liquid, caroselli e superfici tonali Material. Permessi, scansione,
  libreria vuota e filtri senza brani riusano `LibraryEmptyState`. Durante la digitazione restano risultati e
  chip; i chip compaiono anche con un solo tipo di risultato per accedere alla lista oltre l'anteprima.
  Verifica: `docs/verification/search-2026-10-18.md`.
- **Ruoli tonali** (2026-10-18, dopo il confronto con i riferimenti in `references/material-glass/`): dalla tonalità
  si ricavano sfondo quasi neutro, card un tono sotto, primario saturo (azione principale, Play), contenitore primario
  tenue (azioni secondarie, brano attivo) e testo pieno. Il vetro con bagliore e grana resta **solo nello strato di
  navigazione**; card e controlli sono superfici tonali pulite (un unico pastello ovunque risultava slavato).
- **Cambio di stile senza ricostruire l'interfaccia**: `MaterialGlassLayer(enabled)` sta sempre sopra
  `LiquidGlassTheme` e cambia solo i valori forniti; l'oggetto dei componenti resta `LiquidGlassStyle` e le
  differenze passano da `GlassLook` (SeekBar, TransportControls, ListRow, SettingsGroup). Con due rami o due
  `UiStyle` diversi Compose ricreava tutto (schermo bianco e animazione d'ingresso ripetuta).
- **Colori dalla copertina** (scelta dell'utente): una sola tonalità, dalla copertina in riproduzione
  (`LocalAmbientArtwork`, fornita dall'app) o, nelle pagine tinte (album, cartelle, player), da quella della pagina;
  viola #9500FF quando non suona niente. Regola del file: superficie `C` = S100 L50, bagliore L89, testo S48 L35.
- **Font**: Google Sans Flex (SIL OFL 1.1, verificato su github.com/google/fonts `ofl/googlesansflex`, nessun
  nome riservato), ridotto a latino esteso e con assi fissati come nel file (ROND 100, wdth 100, opsz 18, slnt 0;
  peso variabile 300–800): 192 KB invece di 3,9 MB. Licenza in `composeResources/files/google_sans_flex_OFL.txt`.
  Rigenerarlo con fonttools (`varLib.instancer` + `pyftsubset`) dal file originale.
Il file contiene: barra a schede a pillola (Photos / Collections / Create), campo "Ask Gemini",
pallini di colore pastello, barra strumenti con icone e pulsante "+", pulsante "Compose".
- **Token esatti estratti dal file `.fig`: vedi [docs/design/material-glass.md](docs/design/material-glass.md).**
- Stile: superfici colorate traslucide, forme a pillola, luce interna, riflesso dal basso,
  **bagliore colorato sotto** (screen blend) che dà l'aspetto "gonfio", più grana/rumore.
- **Usa vetro reale**: ogni elemento ha l'effetto GLASS di Figma (blur 47, rifrazione 23 / 0.42,
  aberrazione cromatica 0.5). Quindi serve la stessa libreria di backdrop dello stile Apple
  (una sola libreria per tutti gli stili, per evitare bloat). Senza blur resta un fallback dignitoso.
- Palette: rosso, arancio, lime, verde, blu, azzurro, viola, magenta, ciascuno con bagliore chiaro e
  testo scuro abbinati; sfondi `#F3EDF7`, `#F8FAFD`, bianco.
- Font nel file: **Google Sans Flex** (variabile: peso, larghezza, optical size, slant, grade, roundness).
  Verificare la licenza prima di includerlo; fallback: un font variabile libero come Roboto Flex.
- **Non usare** il logo "G" di Google né il marchio Gemini. Rispettare la licenza del file Figma Community.
- Le misure del file sono su una tavola da 912 px: il fattore di conversione in dp è ancora da decidere.

## Architettura proposta

Moduli (indicativi):
- `core` — dominio senza UI: libreria musicale, coda, playlist, ricerca, impostazioni, stato di riproduzione.
  Interfaccia `AudioPlayer` in `commonMain` (implementazioni `expect/actual` o per piattaforma).
- `designsystem` — **primitive UI astratte** usate da tutte le schermate:
  `AppCard`, `AppSwitch`, `AppListItem`, `AppSlider`, `AppBottomBar`, `AppSheet`,
  `MiniPlayer`, `NowPlayingSheet`, `TransportControls`, `SeekBar`, `AlbumArt` (con sfondo sfocato).
- `theme-miuix`, `theme-liquidglass`, `theme-materialglass` — ogni stile fornisce la propria
  implementazione delle primitive, scelta tramite `CompositionLocal` e un'impostazione salvata "UI Style".
- `shared` — schermate (Libreria, Album, Artista, Cerca, In riproduzione), `AppState` (solo navigazione),
  dati demo; esporta il framework iOS `Shared`.
- `AppGraph` (in `shared`): oggetti che vivono quanto il processo, non quanto l'interfaccia —
  libreria, `PlaybackController`, preferiti. Su Android lo crea `SonglassApplication` con il player
  Media3; su iOS per ora `AppGraph.demo` (libreria finta, player muto).
- Stato attuale: `core`, `designsystem` (interfaccia `UiStyle` + wrapper in `Components.kt`, token, icone),
  `theme-liquidglass` (unico stile implementato), `shared`, `androidApp`, `iosApp`.

Note tecniche (Haze 2.0.1, imparate sul campo):
- Lo sfondo va messo **dentro** `hazeSource` (`.hazeSource(state).background(...)`), altrimenti il vetro
  campiona pixel trasparenti e il contenuto sotto resta nitido.
- `GlassStyle.regular` lascia parzialmente nitidi i controlli bassi (depth ~0.65 a 64 dp): per le barre
  si usa `optics(depth = 1f, blurRadius = 20.dp)`.
- In `pressed { scale(...) }` Haze accetta solo valori ≤ 1.
- Le risorse Compose accettano solo segnaposto posizionali (`%1$d`, `%1$s`), non `%d`.
- `androidApp` (Android) e `iosApp` (progetto Xcode) — solo il collegamento alla piattaforma.

Struttura imposta da **AGP 9** (doc ufficiale "recommended project structure" e "AGP 9 migration" su kotlinlang.org):
- `androidApp` è un modulo separato con `com.android.application` (in AGP 9 il supporto Kotlin è integrato,
  niente plugin `kotlin-android`). Il vecchio layout con un unico `composeApp` che contiene l'app Android è superato.
- Tutti i moduli KMP (`core`, `designsystem`, `theme-*`) usano `com.android.kotlin.multiplatform.library`
  (DSL `kotlin { android { … } }`; una sola variante, niente BuildConfig, risorse Android e test da attivare a mano).
- Un solo modulo KMP esporta il framework iOS usato da `iosApp`.
- Versioni e plugin in `gradle/libs.versions.toml`, applicati con `alias(libs.plugins.…)`.

Regola chiave: **le schermate si scrivono una sola volta** contro le primitive.
Mai `if (stile == ...)` sparso nelle schermate.

Schermate iniziali: Libreria (brani/album/artisti), In riproduzione, Coda, Impostazioni (con "UI Style").

## Impostazioni e accessibilità (2026-10-17)

- Impostazioni si apre dall’ingranaggio nelle testate di Home e Libreria, anche senza permesso audio o brani.
- `core/settings/AppSettings` conserva `AppPreferences` nello stesso `KeyValueStore` dei preferiti,
  con chiavi separate. Aspetto **Sistema** (predefinito), **Chiaro** o **Scuro**; **Riduci movimento** e
  **Riduci trasparenza** sono disattivati per impostazione predefinita. Valori sconosciuti tornano ai default.
- Le preferenze hanno effetto immediato, sopravvivono al riavvio e non ricreano il player o la coda.
- `UiAccessibility` è un token del design system; gli stili ricevono le preferenze effettive, senza
  condizioni sullo stile dentro le schermate. Le primitive aggiunte sono `SettingsGroup`,
  `SettingsChoiceRow` e `SettingsToggleRow`; le righe espongono semantica radio/switch e testo multilinea.
- Riduci trasparenza sostituisce il vetro delle barre con superfici opache ed esclude sia `hazeSource`
  sia `hazeGlass`. Riduci movimento mantiene le barre espanse, elimina scale alla pressione e sulle
  copertine, e sostituisce le transizioni scorrevoli dei pannelli con dissolvenze brevi.
- Le impostazioni del dispositivo hanno precedenza: su Android si osserva `ValueAnimator` (API 33)
  per le animazioni disattivate; su iOS si osservano Reduce Motion e Reduce Transparency di UIKit.
  Quando il dispositivo impone una riduzione, il relativo controllo risulta attivo e non modificabile.
- Lo stile attualmente disponibile è **Liquid Glass**, mostrato come informazione; Miuix e Material Glass
  restano futuri. I testi delle impostazioni sono in italiano e inglese.
- Le icone delle barre di sistema seguono l’aspetto scelto e lo sfondo di In riproduzione. Su iOS
  un controller contenitore gestisce lo status bar senza alterare l’aspetto di sistema osservato da Compose.
- Verifica su Linux: `./gradlew :core:testAndroidHostTest :androidApp:assembleDebug :androidApp:lintDebug`.
  Non usare `:core:allTests` per la sola verifica JVM: include anche gli artefatti iOS.
- **Limite di verifica:** gli hook UIKit e il contenitore iOS richiedono ancora compilazione e prova su
  macOS/Xcode; iOS continua a usare la libreria demo e il player muto.

## Animazioni dell’interfaccia (2026-10-17)

- `ScreenTransition` è una primitiva del design system. Lo stile Liquid Glass usa una traslazione
  direzionale breve per aprire/tornare dalle pagine e una dissolvenza per cambiare scheda o mostrare la coda.
  Il contenuto uscente mantiene uno snapshot di scheda, percorso e profondità; non riceve tocchi,
  tasti o azioni di accessibilità durante l’uscita.
- `LiquidGlassMotion` centralizza le durate: feedback 120 ms, dissolvenze 160 ms, navigazione 320 ms,
  ingresso pannelli 360 ms. Interruttori, selettore della Libreria e pulsanti usano molle smorzate;
  l’area di tocco dei pulsanti rimane fissa. Il vetro non viene ricalcolato tramite un’animazione del blur.
- Il menu di un brano anima anche la prima apertura. In riproduzione conserva la coda durante la chiusura
  e torna alla copertina alla successiva apertura. Le transizioni tra coda e copertina lasciano montati
  i controlli di riproduzione e la barra di avanzamento.
- In riproduzione **nasce dal mini player** (`PlayerMorph`): la forma visibile cresce dalla capsula a tutto schermo,
  lo sfondo del pannello compare nel primo quarto (si vede ancora il mini player vero), la copertina vola dalla
  miniatura alla posizione grande e i controlli arrivano in dissolvenza alla fine. La pagina sotto si ritira come una
  scheda impilata (più piccola, arrotondata, scurita, su fondo nero) e torna mentre si trascina giù. La chiusura fa
  il percorso inverso e rientra nel mini player. Riduci movimento: solo dissolvenza.
- **Apertura dell'app**: su Android lo splash di sistema (API 31+, nessuna libreria) usa lo sfondo dell'app e
  un'icona animata (`splash_icon.xml`); all'uscita l'icona si ingrandisce e
  svanisce mentre lo splash si dissolve (`MainActivity`). Poi la pagina entra da leggermente più grande e le barre
  salgono dal basso con un attimo di ritardo (`LiquidGlassScaffold`, anche su iOS). Riduci movimento: solo dissolvenze.
  `adb shell am start` mostra lo splash senza icona: per provarlo usare `--splashscreen-show-icon`.
- **Icona** (2026-10-18): bolla di vetro con cinque barre sonore su gradiente viola. Idea generata dall'utente con
  GPT image (`design/icon/songlass-icon-source.webp`), **ridisegnata in vettoriale** da `design/icon/build_icon.py`:
  un'unica descrizione genera l'SVG master, i livelli Android (sfondo + bolla, adattiva vera con parallasse),
  lo splash animato (la bolla si gonfia, le barre crescono dal centro) e `AppIcon.png` iOS (via `rsvg-convert`).
  Solo tracciati, sfumature lineari/radiali, ritagli e trasformazioni: niente filtri, che VectorDrawable non ha.
  Per cambiare l'icona si modifica lo script e lo si rilancia; la monocromatica (barre) è a mano.
- Copertina del mini player alta quanto la capsula meno 4 dp, lato sinistro concentrico con la capsula.
- Il trascinamento per chiudere In riproduzione parte dalla testata con la maniglia (44 dp), così non
  intercetta scorrimento/riordino della coda o ricerca nella traccia. Un trascinamento breve torna indietro
  con una molla interrompibile; lo sfondo del pannello blocca i tocchi verso la libreria sottostante.
- Riduci movimento usa dissolvenze da 100 ms per pagine/pannelli e aggiornamenti immediati per i controlli;
  elimina traslazioni, scale e restringimento delle barre. Il gesto di chiusura rimane disponibile.
- I colori dello sfondo di In riproduzione cambiano gradualmente con la copertina, senza animare il blur.
  Seguono l’aspetto scelto: tinte chiare degli stessi colori con testo/controlli scuri in modalità Chiaro,
  sfumature profonde con contenuti bianchi in modalità Scuro. Anche le barre di sistema seguono l’aspetto;
  l’immagine della copertina conserva i suoi colori originali.

## Testi dei brani (2026-10-17)

- Il pulsante **Testo** in In riproduzione alterna copertina e testi; la coda resta una vista separata.
  I controlli di riproduzione rimangono montati. Testi sincronizzati: riga corrente evidenziata, scorrimento
  automatico e tocco per cercare il relativo istante senza cambiare lo stato pausa/riproduzione.
  Durante la riproduzione lo scorrimento prepara la riga successiva fino a 800 ms prima del suo timestamp,
  dopo la fine della stima corrente; enfasi e parole restano legate al timestamp reale. Nessun anticipo
  attraverso righe vuote/segnaposto musicali, in pausa o con Riduci movimento.
  Lo scorrimento manuale sospende il seguito; **Segui il testo** lo riprende. Riduci movimento elimina
  lo scorrimento animato e le dissolvenze delle righe. Testi non sincronizzati restano leggibili e scorrevoli.
- La vista testi riprende il riferimento video fornito dall’utente: caratteri grandi in grassetto,
  tinta chiara/scura ricavata dalla copertina, bordi sfumati e righe successive nitide. Su scelta esplicita
  dell’utente, l’evidenziazione progressiva **stima** i tempi delle parole fra i timestamp delle righe;
  non rappresenta una sincronizzazione parola per parola verificata. La didascalia lo indica.
  La stima termina entro il 70% dell’intervallo, anticipa di 150 ms e limita le pause lunghe in base
  alla lunghezza della frase. La primitiva interpola in avanti dal campione corrente per evitare ritardi.
  `lineProgressAt` nel core calcola la frazione; la primitiva usa le posizioni reali dei glifi anche con
  ritorni a capo e testo RTL. Riduci movimento evidenzia subito l’intera riga; Riduci trasparenza rimuove
  le dissolvenze ai bordi. La fonte del testo e i controlli conservano i propri colori.
- `core/lyrics`: modello, parser LRC/testo e repository su richiesta. Priorità: file importato per URI,
  tag incorporati, poi LRCLIB. Nessuna ricerca in rete durante la scansione della libreria; parte solo
  aprendo Testo. Testi italiani/inglesi per caricamento, assenza, errore recuperabile e brani strumentali.
- Android legge i metadati del player Media3 già preparato: MP3 ID3 USLT e SYLT con timestamp in millisecondi,
  commenti Vorbis FLAC/Ogg e M4A ©lyr. SYLT in frame MPEG non è interpretato come millisecondi.
  Nessun secondo player o decoder audio. Il cambio di brano annulla le richieste della vista precedente.
- **Importa file di testo** usa il selettore documenti Android per `.lrc`/`.txt` fino a 128 KiB (UTF-8 o UTF-16
  con BOM); il testo viene conservato nella memoria privata per il brano che ha aperto il selettore.
  `READ_MEDIA_AUDIO` non autorizza i file di testo accanto ai brani: nessuna scansione automatica dei sidecar.
- Parser comune: timestamp multipli, frazioni, offset, ordine stabile, tag di metadati, tempi di parola
  enhanced LRC rimossi dal testo e righe vuote temporizzate per le pause. Limiti: 128 Ki caratteri/5.000 righe;
  dati binari non validi rifiutati. Le righe di testo normale conservano i paragrafi.
- LRCLIB usa HTTPS nativo e `/api/get` con titolo, artista, album/durata disponibili, senza ricerca approssimativa.
  Vengono inviati solo questi metadati; mai file audio. `INTERNET` aggiunto al manifest; nessuna dipendenza nuova.
  Timeout, dimensione massima della risposta, cancellazione e `Retry-After`; cache privata fino a 32 risposte
  per 30 giorni (Android può svuotarla) e cache in memoria per evitare richieste ripetute. I testi trovati
  nella cache sono disponibili anche offline. Fonte mostrata sotto il testo: incorporato/importato/LRCLIB.
- **Limite iOS:** modello e vista sono condivisi; la libreria/player iOS rimangono demo. Lettura dei tag,
  ricerca online e selettore file nativi attendono l’integrazione della libreria iOS; nessuna verifica Xcode qui.

## In riproduzione immersivo (2026-10-17)

- Il riferimento fornito dall’utente guida la nuova vista: copertina a tutta larghezza, sfumata verso
  un fondo ricavato dai suoi colori; titolo/artista, preferito e stato locale; trasporto grande,
  shuffle/ripetizione, tempi e formato sopra il cursore sottile, uscita audio/testi/coda/menu in basso.
  Si usano le copertine dei file dell’utente: nessun asset del riferimento distribuito nell’app.
- Trascinando la copertina esposta, questa si inclina leggermente sotto il dito con un riflesso mobile
  e torna a riposo al rilascio. Nessun sensore o movimento continuo; Riduci movimento mantiene la
  copertina ferma e Riduci trasparenza elimina il riflesso. Un tocco produce una breve inclinazione
  con riflesso e ritorno elastico, restando nel player; la pressione prolungata apre la vista senza
  ritaglio. Il feedback del tocco funziona anche nelle finestre corte con contenuto scorrevole.
  Tocco, pulsante Chiudi, indietro o trascinamento verso il basso chiudono la vista espansa senza
  chiudere il player. Riduci movimento disattiva il feedback decorativo; la pressione prolungata resta disponibile.
- Il segno di spunta indica un file già sul dispositivo e apre informazioni leggibili/scorrevoli;
  non simula download o aggiunta a una libreria cloud. Preferiti, coda, testi e menu restano operativi.
- Il formato è quello d’ingresso segnalato dal player: codec, frequenza e profondità quando conosciuti.
  I dati ignoti sono omessi; nessuna promessa sul formato effettivo dell’uscita Bluetooth/DAC.
- Android usa il selettore uscita nativo da API 34; se non disponibile (inclusa API 33), apre il pannello
  volume/impostazioni audio. iOS non mostra un’uscita fittizia finché usa il player demo.

## Tinta dalla copertina (2026-10-17, ispirazione: Joi Tunes)

- Riferimenti forniti dall'utente (Joi Tunes): **solo ispirazione**, nessun asset, icona o layout copiato.
- `designsystem/theme/ArtworkTint`: dalla copertina un colore seme (`seedOf`: tonalità più caratterizzante,
  non la media) e una palette tonale nella stessa tinta: sfondo, contenuto (contrasto ≥ 7:1, testato),
  secondario, riempimento e riempimento attivo. Chiaro = sfondo pastello e contenuti scuri; Scuro = l'inverso.
  Semi quasi grigi danno una tinta neutra. `rememberArtworkTint` la calcola da copertina o segnaposto.
- `ArtworkTint.applyTo(AppColors)`: dentro `ProvideArtworkTint` tutte le primitive seguono la tinta senza
  condizioni nelle schermate. Usata da In riproduzione e da `ArtworkTintedPage` (pagine album e playlist).
- In riproduzione: stati attivi (preferito, sul dispositivo, testi, coda, casuale, ripeti) come **cerchi pieni**
  nella tinta; nei testi trasporto compatto su una riga; uscita audio con icona altoparlante nostra e nome del
  dispositivo (Android: `getAudioDevicesForAttributes`, API 33).
- Album e playlist: `ArtworkHeader` (copertina a tutta larghezza che sfuma nella tinta), `Tag`, titolo grande,
  casuale + `ProminentButton` play, `FloatingBackButton` sopra la copertina.
- Impostazione **Copertina**: *A tutta larghezza* (predefinita) o *Riquadro* (card arrotondata), per In riproduzione
  e pagine album/playlist (`ArtworkStyle` nel core → `LocalArtworkPresentation`). A tutta larghezza la tinta segue
  il **bordo inferiore della copertina** (chiara/scura e luminosità dello sfondo), non l'aspetto dell'app, così la
  sfumatura è continua; anche le icone della barra di sistema seguono quella tinta. Riquadro segue l'aspetto.
  **Eccezione nel player (2026-10-18):** i controlli e i fogli rispettano sempre l'aspetto scelto, anche con
  copertine a tutta larghezza. Copertina, dimensioni e dissolvenza restano quelle originali. Solo la testata
  (icone di stato e Chiudi) adatta il contrasto alla parte alta della copertina, senza un velo bianco/grigio.
  Android distingue le icone della barra di stato da quelle di navigazione; coda, testi e vista espansa
  riprendono l'aspetto del player. Verifica: `docs/verification/player-fade-2026-10-18.md`.
- `liquidPress` (theme), sobrio come chiedono le HIG ("use Liquid Glass effects sparingly"): al tocco il
  controllo cresce poco (pillola 1,5%, cerchio 5%), si sporge di 2–3 dp verso il dito e si illumina
  morbidamente dal punto toccato; al rilascio torna con una molla leggera. Niente gelatina, stiramento o
  arcobaleno (provati e scartati perché esagerati). Disattivato con Riduci movimento. In Haze
  `lightingIntensity` accetta 0–1 e `refractionMultiplier` 0–2.
- Pillola delle tab e cerchio della ricerca si **fondono** come le forme in un `GlassEffectContainer`:
  premendone uno (di più se ci si sporge verso l'altro) nasce tra loro un ponte di vetro a collo
  (`metaballNeck`, `LiquidBridge`) che al rilascio si assottiglia e si stacca. Haze accetta solo
  `RoundedCornerShape`, quindi il ponte è vetro "nudo" (`liquidGlass(edges = false)`, senza lente né luce
  sul bordo) ritagliato a collo e disegnato **sotto** le due forme; disegnarlo sopra i bordi lasciava
  stacchi di luminosità.
- Selezione delle tab: una sola bolla che scorre tra le tab. Come in iOS 26 si può trascinare lungo la pillola:
  si solleva (più grande della barra, bordo chiaro), segue il dito e al rilascio seleziona la tab sotto.
  Il tocco seleziona direttamente; Riduci movimento elimina sollevamento e animazioni.
- Il vetro di tab bar e mini player segue la tinta della pagina sotto (`LocalNavigationTint`): vetro scuro con
  contenuti chiari sopra pagine scure e viceversa, come in iOS.
- Rimandati su scelta dell'utente: navigazione in basso (indietro/altro come cerchi, tab solo icone) e font
  arrotondato.

## Home (2026-10-17)

- Prima tab (Home, Libreria + Cerca separato). Layout ricavato da una ricerca sulle home di Apple Music,
  Spotify, YouTube Music, Plexamp, Symfonium e Marvis (ispirazione, nessun asset): la critica più comune ad
  Apple Music è che non permette di riprendere subito, quindi in cima c'è una griglia compatta.
  1. **Griglia "riprendi"** (`ShortcutTile`, 2 colonne × 3): ultimi contesti ascoltati (album, playlist,
     artista, preferiti), poi preferiti e playlist per riempirla; nascosta se ha meno di 2 voci.
  2. **Per te** (`PosterCard`, stile Top Picks): etichetta col motivo sopra la card, copertina in alto e
     fascia nella tinta della copertina con titolo. Preferiti, Casuale su tutto, Riscopri (album non
     ascoltato da 30+ giorni; l'etichetta dice "Mai ascoltato" o da quante settimane/mesi).
  3. **Aggiunti di recente** (`DATE_ADDED` di MediaStore): carosello quadrato, ~2,3 riquadri visibili.
  4. **Cambia ritmo** (frase specifica: artista dominante negli ultimi 20 ascolti → altri artisti; molti mai
     ascoltati → conteggio; altrimenti "da un po'") e 5. **Più ascoltati**: scaffali di 8 brani in colonne
     da 4 che scorrono a pagine, con ▶ "Riproduci tutto" accanto al titolo.
  6. **Le tue playlist**: carosello.
  Sezioni vuote nascoste; le scelte casuali usano il giorno come seme (stabili in una giornata).
- `core/history`: `ListeningHistory` (solo sul dispositivo, in `KeyValueStore`), `PlayCounter` (ascolto contato dopo
  30 s o metà brano, una volta per voce di coda), `PlayContext` passato a `playTracks`/`shuffleTracks`.
  `core/home/HomeFeed.build` calcola tutte le sezioni, scorciatoie comprese (testato).
- Idee rimandate: fissare elementi nella griglia, riordinare/nascondere le sezioni in Impostazioni,
  "In questo giorno" (serve l'anno dei tag, non ancora letto).

## Libreria (2026-10-18)

- Struttura scelta in base alle richieste raccolte (`docs/research/features-2026-10-18.md`): in cima i **Fissati**
  (album, cartelle e artisti fissati con il pulsante a puntina nelle loro pagine, come i Pin di iOS 26; `core/library/Pins`,
  massimo 8, chiave `library.pins`, testato); poi le **categorie come tessere** 2×2 (`CollectionTile`: icona, conteggio
  e un ventaglio di copertine, tonde per gli artisti), ognuna con la sua pagina (`Route.LibraryPage`; Brani e Preferiti
  con Riproduci/Casuale); poi le **Cartelle** in griglia con mosaico 2×2 e ordinamento A–Z / Recenti / Più ascoltati
  (`core/library/FolderSort`, testato; salvato in `library.folder_sort`).
- Le cartelle si navigano come cartelle: `core/library/Folder` (albero sotto la radice comune, comprese le cartelle
  intermedie senza file propri, testato). `FolderScreen`: intestazione nella tinta della copertina, Riproduci/Casuale
  su tutto il contenuto (`allTracks`), sottocartelle in griglia, poi i brani propri. Le playlist (Home, ricerca,
  cronologia) aprono la cartella corrispondente (`AppState.openPlaylist`).
- **Copertine generative** per la musica senza copertina (`designsystem/foundation/GenerativeCover`): una di quattro
  composizioni astratte (sole e orizzonte, onde, dischi sovrapposti, archi concentrici) in tre colori armonici più un
  accento, con le iniziali del titolo; dipendono dal seme (`Artwork.seed`), quindi sono sempre uguali per lo stesso
  album o brano. Anche le tinte delle pagine derivano dagli stessi colori.

## Playlist dell'utente (2026-10-18)

- `core/playlists/UserPlaylists` (testato): playlist create dall'utente nel `KeyValueStore` (`playlists.index`,
  `playlists.<id>.name/.created/.tracks`), id `p<ms>`, più recenti prima. Crea, rinomina, elimina, aggiungi (salta
  i duplicati), rimuovi, sposta. Sono salvate per id MediaStore, come i preferiti.
- Interfaccia: sezione **Playlist** nella Libreria (tessere "Nuova playlist" e "Importa M3U", poi le playlist),
  pagina `UserPlaylistScreen` (copertina composta o generativa), menu del brano "Aggiungi a una playlist" /
  "Rimuovi dalla playlist", opzioni Modifica (riordino trascinando e rimozione), Rinomina, Esporta, Elimina.
  Il nome si chiede con la primitiva `PromptSheet`.
- **M3U/M3U8** (`core/playlists/M3u`, testato): l'export scrive `#EXTINF` e percorsi relativi alla memoria
  (`Track.path`, da `RELATIVE_PATH` + `DISPLAY_NAME`); l'import ignora URL non locali e associa i file per la
  coda di percorso comune più lunga, poi per titolo/artista (così funziona anche con playlist di altri dispositivi
  o del PC). Le voci non trovate sono scartate. Android: selettore documenti (max 1 MB) e `CreateDocument`;
  iOS non ancora (le funzioni tornano null).
- Verificato sull'emulatore: creazione, aggiunta dal menu, export in Download, import con un percorso assoluto
  diverso (trovato per titolo), un percorso relativo, un URL e una voce mancante.

## Libreria avanzata e statistiche (2026-10-18)

- **Filtri**: Impostazioni → Libreria. `LibraryFilter` nel core conserva le cartelle escluse e la durata minima
  (tutti / 30 / 60 / 90 / 120 s). Un percorso esclude anche i discendenti, rispettando i confini delle cartelle
  (`Voice` non esclude `Voiceover`). Durate sconosciute incluse. Chiavi `library.excluded_folders` e
  `library.minimum_duration_ms`. Nessun file eliminato, nessun id rimosso da preferiti o playlist; la coda
  attuale continua. `AppGraph.allTracks` conserva l'elenco completo, `library` espone la vista filtrata a UI,
  ricerca e browser multimediale. Le pagine di raccolte già aperte si aggiornano o vengono tolte dalla pila se
  la raccolta è stata nascosta. La scansione mostra uno stato di caricamento; tutti i brani nascosti dai filtri
  hanno un messaggio distinto dalla libreria vuota.
- **Interfaccia dei filtri, rivista dopo il feedback dell'utente**: durata in una singola riga che apre un
  pannello sopra la navigazione (Indietro lo chiude). Cartelle in un albero raggruppato ed espandibile, nomi
  propri, conteggi, rientri limitati; niente percorsi completi ripetuti e niente card separata per ogni cartella.
  Aprire una cartella ed escluderla sono due bersagli distinti. `FolderChoiceRow` passa da `GlassLook`: selezione
  tonda in Liquid, checkbox e ripple in Material. Il percorso completo rimane nel nome accessibile del controllo.
- **Più artisti**: `Track.artists` conserva i crediti espliciti ARTISTS, `artistNames` indicizza ogni artista.
  `ArtistTags` usa altrimenti punto e virgola e feat./ft./featuring; non spezza virgole, & o slash (AC/DC).
  Il testo originale rimane quello mostrato. Album e compilation restano raggruppati per album artist;
  anche i collaboratori hanno la propria pagina e sono ricercabili e raggiungibili dal menu del brano.
- **Tag Android**: `ExtraAudioTags` usa gli estrattori Media3 già disponibili, senza player o decoder aggiuntivi
  e senza rete. Legge i commenti Vorbis (FLAC/Ogg), ID3 multi-valore/TXXX e atomi MP4, con cache privata per
  id/dimensione/data di modifica, ricostruibile. Copertine escluse dalla lettura dei tag; tetto di lettura 8 MiB
  e 10.000 passi per file. File non leggibili mantengono i tag di MediaStore. La prima scansione deve leggere
  i metadati locali; le successive usano la cache. Nessuna dipendenza aggiunta.
- **Date**: `ReleaseDate` mantiene distinti anno, anno/mese e data completa; valida anche anni bisestili.
  Un anno da solo compare nei dettagli dell'album ma non crea un anniversario. Non si mescolano anno di uscita
  e mese/giorno di registrazione. iOS espone il calendario locale ma la sua libreria resta demo.
- **Statistiche**: Home → Il tuo ascolto. Ascolti qualificati (30 s o metà brano breve), brani e artisti diversi,
  classifiche di brani/artisti/album, periodi 7/30/365 giorni e Sempre. `ListeningHistory` mantiene anche
  `DatedPlay` (`history.dated_plays`, massimo 731 giorni / 50.000 eventi) e la data di inizio
  (`history.tracking_started_ms`); i totali precedenti restano intatti e non ricevono date inventate.
  Tutto è locale. Le statistiche riguardano i brani visibili; i crediti di più artisti possono sovrapporsi.
  Non si presenta la somma delle durate dei brani come tempo realmente ascoltato.
- **Grafico**, richiesto dall'utente: `ListeningTrend` aggrega su confini di mezzanotte locali forniti dalla
  piattaforma (anche nei cambi d'ora). Giorni per 7/30 giorni, settimane per 365, due settimane se Sempre
  copre più di un anno. `ListeningChart` è una primitiva con aggancio in `GlassLook`: Liquid linea/area,
  Material barre arrotondate. Tocco o trascinamento orizzontale seleziona l'intervallo; ogni intervallo ha
  semantica accessibile. Gli intervalli precedenti alla raccolta sono **sconosciuti**, non zero; niente linea
  o barre inventate. Riduci trasparenza elimina l'area sfumata. Nessuna animazione continua o libreria di grafici.
- **In questo giorno**: anniversari da date complete dei tag, più brani ascoltati nello stesso giorno locale
  negli anni precedenti. La sezione si nasconde senza risultati; il solo anno non viene trasformato in una data.
- Prove automatiche: filtri e persistenza, albero con cartelle non disponibili, crediti e compilation,
  migrazione senza date inventate, conservazione dei totali, periodi e classifiche, anniversari,
  aggregazione del grafico (mezzanotte, giorni di 23/25 ore, intervallo parziale, dati sconosciuti).
- Prove sull'emulatore: cinque file audio generati (FLAC, MP3, Ogg, M4A): crediti ARTISTS e date completi letti;
  il file con solo anno non compare negli anniversari. 645 → 644 brani con durata minima 30 s; esclusione di
  `Music/SonglassQA`: 645 → 640, ripristino → 645. Esclusione di `Music`: 0 brani, persiste dopo il riavvio,
  sottocartelle disabilitate. Le prove di dettaglio sono in `docs/verification/library-2026-10-18.md`.

## Equalizzatore (2026-10-18)

- `core/equalizer` (testato): filtri biquad (Audio EQ Cookbook: picco, shelf basso/alto), risposta in frequenza,
  `EqChain.withHeadroom` (preamp negativo pari al rinforzo massimo della curva, così non c'è clipping),
  10 bande d'ottava 31 Hz–16 kHz (±12 dB, passi di 0,5 dB, Q 1,41), 7 preimpostazioni nostre, profili cuffie.
  `Equalizer` salva tutto nel `KeyValueStore` (`equalizer.*`). Spento per impostazione predefinita.
- **AutoEQ**: si importa il file parametrico di Equalizer APO che autoeq.app esporta (`… ParametricEQ.txt`);
  filtri PK/LSC/HSC (anche LS/HS/PEQ), massimo 20, quelli spenti o di altro tipo sono scartati, il Preamp del file
  è ignorato (lo calcola `withHeadroom`). La correzione delle cuffie precede le bande grafiche. Nessun database
  incluso: le misure hanno licenze diverse e peserebbero; nessuna rete.
- Android: `EqualizerProcessor` (`BaseAudioProcessor` di Media3) dentro `DefaultAudioSink` tramite un
  `DefaultRenderersFactory` personalizzato: PCM 16 bit e float, calcolo in double, forma diretta II trasposta;
  le altre codifiche passano invariate. Il cambio di curva arriva al thread audio con un riferimento volatile e
  mantiene la memoria dei filtri (niente clic trascinando). Non usa `android.media.audiofx.Equalizer`, che dipende
  dal produttore. `AudioPlayer.setEqualizer` (predefinito vuoto, iOS demo lo ignora).
- Interfaccia: Impostazioni → Suono → Equalizzatore (`Route.Equalizer`). Primitiva `EqualizerEditor`: curva di
  risposta (senza preamp) su griglia in dB, un punto per banda trascinabile in verticale (relativo al punto di
  partenza, con soglia di movimento: un tocco non cambia nulla), fumetto col valore; ogni banda è un elemento
  regolabile per i lettori di schermo. Modificare una banda o scegliere una preimpostazione accende l'equalizzatore.
- Verificato sull'emulatore con rumore rosa registrato da un sink nullo di PipeWire: con +10,5 dB a 62 Hz,
  +3 dB a 1 kHz e −7 dB a 8 kHz la differenza misurata acceso/spento è −0,7 / −6,7 / −16,5 dB, cioè la curva
  attesa più il preamp di circa −10 dB.

## Integrazioni Android (blocco 5, 2026-10-18)

- **Android Auto**: `PlaybackService` è un `MediaLibraryService` (intent `MediaLibraryService` + `MediaBrowserService`,
  `automotive_app_desc.xml`). Albero in `core/browse/BrowseTree` (testato): schede Home (Casuale su tutto, Preferiti,
  ascolti recenti), Playlist (dell'utente + cartelle, con sottocartelle), Album, Artisti; id `c:<PlayContext.key>`
  per le raccolte e `t:<contesto>\u001F<id>` per i brani (scegliere un brano suona la sua raccolta da lì), ricerca,
  `resolveQuery` per "riproduci …" a voce, `resume` per la ripresa. `QueueForwardingPlayer` ignora gli item impostati
  dai browser (la coda è del core). Copertine per Auto: `ArtworkProvider` (non esportato, permesso di lettura concesso
  al pacchetto del browser con prefisso) che serve la copertina incorporata o quella generativa
  (`CoverImages`, `drawGenerativeCover` pubblica nel design system).
  **Verifica**: senza Android Auto (servirebbe l'accesso Google) c'è un probe solo debug,
  `adb shell am broadcast -a dev.cmdrchara.songlass.debug.BROWSE_PROBE -n dev.cmdrchara.songlass/.debug.BrowseProbeReceiver --es query X --ez play true`
  (log `BrowseProbe`): schede, ricerca, copertine e riproduzione verificate. Da app in background Android blocca
  l'avvio del servizio in primo piano: è un limite del probe, non di Auto.
- **Assistente vocale**: `MainActivity` gestisce `MEDIA_PLAY_FROM_SEARCH` (artista → suoi brani, album, brano nel suo album,
  vuoto → casuale). Verificato a freddo e con app aperta.
- **Tasto delle cuffie** (`HeadsetButtons` nel servizio): 1 pressione play/pausa, 2 successivo, 3 precedente
  (finestra 400 ms); gli altri tasti multimediali restano quelli predefiniti. Verificato con `KEYCODE_HEADSETHOOK`.
- **Riprendi al ricollegamento** (impostazione in Suono, predefinita spenta; `core/playback/OutputResume`, testato):
  se la musica si è fermata per disconnessione dell'uscita (`PlayerEvent.PausedByDisconnect`, motivo "becoming noisy"
  di ExoPlayer) e entro un'ora si collegano cuffie/auto (`AudioDeviceCallback`: A2DP, LE, cablate, USB, apparecchi
  acustici), riparte. **Non verificabile sull'emulatore**: da provare su telefono reale (cuffie e auto dell'utente);
  da controllare se Android consente l'avvio in primo piano in quel momento.
- **Ripresa** (`onPlaybackResumption`, solo per riproduzione): Play da auto/Bluetooth/widget dopo che Android ha chiuso
  l'app riprende l'ultima raccolta dall'ultimo brano.
- **Widget** (`widget/NowPlayingWidget.kt`, RemoteViews, **nessuna dipendenza**: Glance scartato per non aggiungerne):
  piccolo e largo (layout responsivi). Segue lo stile scelto: Liquid = card nel colore della copertina (`ArtworkTint`
  calcolata da 64 campioni), Material = widget Material You con colori dinamici di sistema e raggi di sistema.
  Pulsanti come tasti multimediali al servizio (come la notifica). Verificato il 2026-10-18: widget Material sul launcher con il brano
  corrente e pausa funzionante. **Verificato in seguito nella stessa giornata**: Liquid e Material, formati piccolo/largo, chiaro/scuro; Play/Pausa e Avanti/Indietro nel formato largo. Il nome accessibile del widget ora include titolo e artista (utile soprattutto nel formato Material piccolo senza testo).
- Leggibilità Material Glass: vetro di navigazione più opaco (tinta 50–55%, blur 36 dp) ed etichette piene.
- Auto dell'utente: **Hyundai i10** (domanda aperta su funzioni dedicate: vedi conversazione).

## Audio

- Android (**implementato**, Media3 1.11.1): `Media3AudioPlayer` (ExoPlayer, un brano alla volta: la coda è
  nel `core`), `PlaybackService` (MediaSessionService) con `QueueForwardingPlayer` che inoltra avanti/indietro
  di notifica, cuffie e Bluetooth al `PlaybackController`. Focus audio e pausa allo scollegamento delle cuffie
  gestiti da ExoPlayer. Libreria da MediaStore (`MediaStoreMusicSource`, permesso `READ_MEDIA_AUDIO`).
  Le notifiche delle sessioni multimediali sono esenti da `POST_NOTIFICATIONS`.
  Peso: APK release con R8 ≈ 3,9 MB (2026-10-17); l'APK debug (≈ 33 MB) non è indicativo.
  Copertine: `MediaStoreArtworkLoader` legge la copertina incorporata (`loadThumbnail`), cache LRU in memoria;
  lo sfondo di In riproduzione usa i colori della copertina.
  Notifica e schermata di blocco mostrano la copertina tramite `EmbeddedArtworkBitmapLoader` (BitmapLoader Media3).
  Album: solo con tag album e almeno 2 brani in libreria (`MusicLibrary.MIN_ALBUM_TRACKS`); singoli e file
  senza tag restano brani. Se manca l'artista e l'album coincide col nome della cartella, è il ripiego di
  MediaStore e viene ignorato.
  Playlist = cartelle (`MusicLibrary.playlists`, cartella da `RELATIVE_PATH`), sezione predefinita della Libreria;
  la radice comune (es. `Music/`) è tolta dai nomi, le sottocartelle vanno nel sottotitolo.
  **Gapless** (2026-10-18): il player tiene il brano corrente e il successivo (`AudioPlayer.setNext`, calcolato
  dal controller con ripeti/casuale); quando ExoPlayer passa da solo al successivo emette `AdvancedToNext` e il
  controller sposta solo la posizione in coda, senza ricaricare. Verificato sull'emulatore (nessuna pausa).
  **ReplayGain** (`core/player/ReplayGain`, testato): tag REPLAYGAIN_* letti da commenti Vorbis, ID3 TXXX e atomi
  MP4; il guadagno diventa il volume del player (solo attenuazione, con protezione dal clipping col picco).
  Impostazione "Normalizza volume": Disattivato (predefinito) / Brano / Album. Verificato: −12 dB con un file di prova.
  **Timer di spegnimento** (`SleepTimer`, testato): 15/30/45/60 min o fine del brano (pausa sul brano successivo);
  luna in In riproduzione. **Volume di sistema**: cursore sotto la barra di avanzamento (Android, segue i tasti
  fisici); su iOS servirà `MPVolumeView`.
- Emulatore: AVD `songlass_api37` in `~/.config/.android/avd` (percorso XDG, serve `ANDROID_AVD_HOME`).
  Avviarlo con la GPU del PC (Intel Iris Xe): `ANDROID_AVD_HOME=$HOME/.config/.android/avd
  ~/Android/Sdk/emulator/emulator -avd songlass_api37 -gpu host`. L'avviso "Your GPU cannot be used" è
  infondato (il renderer risulta Mesa Iris Xe). **Non usare `swiftshader_indirect`**: con gli shader del
  vetro l'app va in ANR all'avvio. Misura del 2026-10-17 (release, griglia album): avvio 2,1 s,
  frame mediano 16 ms, 99° percentile 21 ms.
  Su Hyprland/Wayland (XWayland, scala 1,25): l'emulatore va **flottante** (`o.window("^Emulator$", { float = true })`
  in `~/.config/hypr/hyprland.lua`) e senza cornice (`showDeviceFrame=no` nel `config.ini` dell'AVD; serve anche `hw.keyboard=yes`, altrimenti i tasti
  volume/Home della barra laterale non arrivano ad Android); affiancato,
  la finestra viene stirata e lo schermo resta in alto a sinistra su fondo grigio. Le regole valgono solo per finestre
  aperte dopo: riavviare l'emulatore. `screenrecord` ha preceduto un crash del renderer GPU: preferire `screencap`.
- Prova sull'emulatore: la musica del PC (`~/Music`, ~14 GB, 640 brani) è in `/sdcard/Music/PC`, una cartella
  per playlist; le cartelle presenti solo sull'emulatore (Altri, OST - [Destination]) hanno una copia in
  `~/Android/songlass-emulator-backup`. Partizione dati dell'AVD: 32 GB (cambiarla richiede `-wipe-data`).
  Android rifiuta `? : * " < > | \` nei nomi dei file: `adb push` si interrompe, quindi rinominarli prima.
  Scansione con `adb shell content call --uri content://media --method scan_volume --arg external_primary`.
- iOS: AVFoundation (es. AVPlayer) + controlli di sistema (Now Playing / comandi remoti).
- Da verificare: formati supportati, gapless/crossfade, ReplayGain, Android Auto / CarPlay (fase successiva).

## Da verificare / rischi

- **Nome**: controllare Google Play Store e App Store, i marchi (EUIPO TMview, WIPO Global Brand Database,
  classi software/audio), dominio e package name (es. `com.tuonome.songlass`).
  Nelle ricerche fatte non è emerso un lettore musicale con questo nome esatto, ma non è una prova.
- Alcune librerie sono **alpha**: isolarle dietro le primitive di `designsystem` così da poterle sostituire.
- Compose Multiplatform su iOS è dichiarato **stabile** (verificato il 2026-10-17 su kotlinlang.org).
- **Licenze**: SukiSU Ultra è GPL-3.0. Usarlo solo come riferimento di idee, **non copiare codice**.
- Il vetro "Apple" e quello "Google" sono linguaggi di design altrui: ispirarsi, non copiare asset o marchi.

## Ordine di lavoro suggerito

Roadmap aggiornata con lo stato e i prossimi blocchi: **[docs/ROADMAP.md](docs/ROADMAP.md)**. L'ordine qui sotto è quello iniziale.


1. Creare il progetto Kotlin Multiplatform (Android + iOS) e far partire un'app vuota su entrambi.
2. Scrivere `core` con un `AudioPlayer` finto e test automatici (libreria, coda, shuffle/repeat).
3. Creare `designsystem` e il sistema di selezione dello stile; implementare **per primo Liquid Glass**
   (stile principale, secondo le HIG; blur reale con qualità adattiva) con le schermate Libreria e In riproduzione.
4. Collegare l'audio reale su Android, poi su iOS.
5. Rifinitura dello stile principale: animazioni, accessibilità, prestazioni, test su dispositivi lenti.
6. In seguito: stili **Miuix** e **Material Glass**.

## Istruzioni di lavoro per Claude Code

- Nessuna logica di business dentro i composable; tutto in `core`, con test.
- Prima di aggiungere una dipendenza, controllarne versione attuale e stato di manutenzione, e chiedere conferma.
- Commit piccoli e descrittivi; una funzionalità per volta.
- Commenti e nomi nel codice in inglese; testi dell'interfaccia localizzabili (italiano e inglese).
- Ogni volta che qualcosa non è certo (versioni, API, licenze), dirlo esplicitamente invece di assumerlo.
