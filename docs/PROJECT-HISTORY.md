# Songlass — Storico completo del progetto

> Archivio dell'ex `CLAUDE.md` (22 ottobre 2026): ogni decisione, misura e verifica per data, nell'ordine in cui sono avvenute.
> Il file `CLAUDE.md` alla radice ne è la sintesi operativa. Cercare qui il «perché» di una scelta prima di cambiarla.
> I link relativi verso `docs/` e `references/` sono stati adattati alla nuova posizione.

> Nome di lavoro: **Songlass** (canzone + vetro). Alternative valutate: Kaleidotone, Glasstone.
> Il nome NON è ancora verificato legalmente (vedi sezione "Da verificare").

## Stato operativo corrente — 21 ottobre 2026

Gli otto blocchi della [roadmap](ROADMAP.md) e i successivi 14 incrementi correttivi
costituiscono la base. È implementato il primo incremento della **fase visibile V1**:
player con Audio e utility etichettate, accesso ai controlli esistenti con ritorno al player,
coda divisa per provenienza e salvataggio dei prossimi brani in una playlist. I nuovi
componenti hanno composizioni proprie per Liquid, Material e Miuix. Corretto anche l'ordine
conferma/chiusura dei dialoghi playlist, senza indebolire i controlli contro richieste obsolete.

Gate del candidato corrente: **891 core /115 suite +36 design system /4 suite**, zero
fallimenti/errori/skipped; lint **0 errori /19 warning**, APK debug e shared iOS Arm64
compilati. È un gate incrementale offline con cache di configurazione, non una build pulita.
**22 prove JVM sul vero AppState/AppGraph** e **12 controlli separati del sorgente** passati.
Risultati, identità dei sorgenti, hash dell'APK e limiti nel
[report V1](verification/player-discovery-2026-10-21.md). Il precedente
[gate pulito a 879 test](verification/roadmap-final-verification-2026-10-21.md),
con 29 probe e release APK/AAB, resta storico: gli artifact release non sono stati ricostruiti
per questo incremento e non rappresentano il frontend corrente.

Nessun dispositivo è collegato; l'ambiente non espone KVM/GPU. Il precedente tentativo AVD
sul blocco 3 aveva incontrato ANR di sistema e Songlass, senza UI utilizzabile e senza causa
isolata per l'ANR dell'app. Non sono disponibili screenshot prima/dopo del candidato V1.
Restano aperti sei combinazioni look/aspetto, testo grande, TalkBack, movimento/trasparenza
ridotti, fotogrammi del morph copertina, processo/SAF e audio/hardware. La compilazione iOS
non dimostra esecuzione su iPhone. La coda temporanea resta di sessione; Android `apply` e
il lock iOS non promettono durabilità sincrona. Nessuna nuova dipendenza o distribuzione
pubblica. La nuova [selezione di 14 reference](../references/platform-study-2026-10-21/README.md)
resta privata e fuori dagli asset, come la musica di test preesistente. Le sezioni storiche
sotto conservano le milestone e sono superate dove indicato.

### Contratti del primo incremento visibile

- Audio usa i dettagli osservati esistenti; non confondere EQ configurato con applicato,
  formato del file con uscita fisica o durata richiesta del crossfade con overlap osservato.
- La visita player → impostazioni conserva tab, stack, pagina e sessione di ricerca;
  i ritorni AutoEQ sono annidati. Riapertura dal mini player e cambio tab chiudono la visita
  temporanea senza lasciare destinazioni residue. Le composizioni in uscita mantengono
  la propria sessione, separata da quella della destinazione entrante.
- Il salvataggio della coda esclude il brano corrente, conserva l'ordine revisionato e
  dichiara duplicati/indisponibili. Rivalidare identità del file, accesso e scansione alla
  conferma; nessuna associazione automatica al solo ID riciclato. Salva non modifica la coda.
- Nei prompt playlist confermare prima di chiudere. Identità referenziale della richiesta,
  annullamento e ticket restore sono parte del contratto; non rimuoverli per rendere
  apparentemente funzionante un callback tardivo. Pulsante e IME condividono l'helper.
- Non reintrodurre una misura dei controlli del player tramite stato post-layout:
  `PlayerContentLayout` assegna le altezze nello stesso passaggio. Qualsiasi variazione
  geometrica va comunque verificata con fotogrammi del morph su un runtime utilizzabile.

## Obiettivo

Un music player per **Android e iOS** che riproduce la musica locale e offre
**tre interfacce completamente diverse**, selezionabili dall'utente in
Impostazioni ("UI Style"), tutte con un forte carattere "vetro":

1. **Apple Liquid Glass** — **stile principale e predefinito** (vedi sotto)
2. **Miuix** (stile HyperOS) — implementato, verifiche runtime mirate passate; QA completa ancora aperta
3. **Material Glass** — implementato; direzione corrente Material 3 Expressive e Google Pixel,
   con colori del telefono. "Google Sea Glass" resta l'origine storica della ricetta ottica.

### Direzione di design (decisa il 2026-10-17)

- **Aggiornamento 2026-10-21:** linguaggi delle rispettive piattaforme, con identità Songlass.
  Apple HIG/Apple Music per Liquid; Material 3 Expressive e app Pixel per Material;
  componenti Miuix già disponibili e catture Xiaomi verificabili per Miuix, con SukiSU
  come riferimento aggiuntivo. Le HIG non sostituiscono le convenzioni degli altri due stili.
  [Manifest, versioni e principi applicati](../references/platform-study-2026-10-21/README.md).
  Non attribuire immagini a HyperOS 4 senza fonte: nella selezione solo il poster ufficiale
  cinese è identificato così; le Impostazioni Xiaomi 14T non dichiarano la build.
- **Riferimento ufficiale da seguire: https://developer.apple.com/design/** (in particolare le Human Interface
  Guidelines: https://developer.apple.com/design/human-interface-guidelines/). Prima di progettare un componente o
  una schermata, consultare la sezione HIG corrispondente (es. tab bar, sheet, slider, materiali, tipografia,
  accessibilità) e seguirla; in caso di dubbio prevale la HIG.
- Lo stile principale segue le **Apple Human Interface Guidelines** e il linguaggio di **Apple Music**
  (iOS 26, Liquid Glass): struttura delle schermate, tab bar flottante con Cerca separata e riduzione durante lo scroll, mini player,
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
- Riferimenti visivi in `references/` (materiale privato di consultazione; i materiali Apple hanno una nota legale
  che ne vieta l'uso commerciale e la modifica). L'esclusione iniziale da Git è stata superata dalla
  pubblicazione autorizzata nel repository privato: vedi «Pubblicazione privata e materiale per test» e
  [references/README.md](../references/README.md). Restano esclusi dagli asset e dalle distribuzioni dell'app.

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
- **miuix-kmp**: `top.yukonga.miuix.kmp:miuix-ui:0.9.4`, stabile verificata e autorizzata il 2026-10-19, Apache-2.0.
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

### 3. Material Glass (direzione corrente: Material 3 Expressive / Pixel)

- **2026-10-21:** le nuove superfici Audio e le utility del player usano gruppi tonali,
  percorso numerato, forme connesse e gerarchia Material; il pannello mantiene la palette
  del telefono anche nell'header, senza tinta globale dalla copertina. Layout e componenti
  propri, non solo raggi/colori applicati alla composizione Apple. I punti datati sotto
  documentano l'origine e le revisioni precedenti, non una specifica da copiare alla lettera.
- **Colori di sistema Android (2026-10-20)**: Material segue ora la palette scelta sul telefono,
  usando i ruoli nativi (Android 14+) e le palette tonali pubbliche su Android 13. Base UI,
  navbar e controlli mantengono questi colori sulle copertine; niente nuova dipendenza.
  iOS usa il fallback viola. Questa scelta sostituisce il precedente colore globale dal brano.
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
- **Regola (2026-10-18, dall'utente): ogni componente nuovo o rifatto va progettato per tutti e tre gli stili**, Liquid
  in idioma iOS 26, Material in idioma M3 Expressive e Miuix in idioma HyperOS: aggancio in `GlassLook`
  (predefinito Liquid) + override nei moduli corrispondenti, da verificare in chiaro e scuro.
- **Leggibilità della navigation bar** (2026-10-18, richiesta utente): in Material la capsula selezionata
  comprende **icona ed etichetta**, entrambe in `onPrimaryContainer`, con bordo leggero e ripple sulla stessa
  sagoma. È una variante voluta della selezione M3 limitata all'icona; mantenere le etichette. Nuovo aggancio
  `GlassLook.navigationBarSurface` con default Liquid e override Material: profilo ottico e contrasto della sola
  barra, separati da `navigationSurface` del mini player. Material: base tonale, lente più forte e meno
  aberrazione; Liquid: lente più forte, base più stabile, selezione contornata e accento più leggibile su icona
  e testo. Il trascinamento Liquid e il cerchio Cerca separato restano. Superfici solide con Riduci trasparenza, transizioni
  immediate con Riduci movimento. Verifica: `docs/verification/navigation-2026-10-18.md`.
- **Navigazione, rifinita sulle HIG Apple** (2026-10-19; il video SukiSU resta un riferimento di movimento):
  Liquid conserva **Cerca separata**, ponte/fusione, selezione trascinabile e mini player che passa in
  linea durante lo scroll. Materiale Regular sulla barra con dettaglio dello sfondo più diffuso,
  rifrazione/riflessi contenuti e **un solo strato ottico**: `GlassLook.navigationSelectionSurface`
  fornisce un overlay sottile neutro, elastico al tocco, senza una seconda lente Haze sopra la prima.
  Selezione visibile anche nel cerchio Cerca. Etichette da 12 sp con altezza della barra che segue
  i testi grandi (`navigationBarHeight`). Gruppo accessibile unico per le tre destinazioni Liquid.
  Cerca Liquid attiva subito campo e tastiera, anche al secondo tocco; Material mantiene la landing
  di ricerca. La barra Liquid si riallarga dopo uno scroll in direzione opposta con soglia di 24 dp,
  oltre che tornando in cima o toccando la tab. Material conserva capsula unificata, indicatore
  tonale su icona/etichetta, ripple e mini player sopra (`minimizesOnScroll = false`).
  Riduci movimento e Riduci trasparenza rimangono rispettati. I valori ottici e le dimensioni sono
  scelte dell'adattamento Compose, non valori prescritti da Apple. Nessun asset o codice Apple copiato.
  Fonti e verifica in `docs/verification/navigation-apple-2026-10-19.md`.
- **Preferenza successiva: bolla SukiSU** (2026-10-19): l’utente preferisce il volume,
  il vetro e il movimento della lente del video fornito, mantenendo ponte e Cerca separata.
  `navigationSelectionSurface` Liquid torna a essere una lente Haze indipendente sullo
  stesso source della pagina, con bordo luminoso e sollevamento al trascinamento/tocco.
  Material conserva il proprio override tonale e ripple, con un unico indicatore che
  scorre tra le destinazioni. Riduci movimento/trasparenza restano rispettati.
  Questa scelta supera l’overlay sottile della precedente revisione HIG; dettagli e
  limiti di verifica in `docs/verification/navigation-sukisu-2026-10-19.md`.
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
- **Ritocco leggero della Home** (2026-10-19): scorciatoie con copertina inserita da 44 dp,
  altezza minima 64 dp e più spazio per il testo, con angoli Liquid e forme espressive Material.
  Griglia leggermente più ariosa. Card Per te meno larghe/alte, con anteprima della successiva;
  in Liquid sfumatura della cover più corta e titolo fino a due righe. Accesso alle statistiche
  con icona a barre originale e sottotitolo più breve in italiano/inglese. Primitive esistenti
  via `GlassLook.PosterCard`/`ShortcutTile`/`ListRow`, senza cambiare ordine o contenuti del feed.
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
- **Token esatti estratti dal file `.fig`: vedi [docs/design/material-glass.md](../design/material-glass.md).**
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
  `theme-liquidglass`, `theme-materialglass`, `theme-miuix`, `shared`, `androidApp`, `iosApp`.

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
- Gli stili selezionabili sono **Liquid Glass** (predefinito), **Material Glass** e **Miuix**.
  I testi delle impostazioni sono in italiano e inglese.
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
- In riproduzione **nasce dalla copertina del mini player** (`PlayerMorph`) e vi rientra chiudendo.
  **Ciclo di vita (2026-10-19):** PlayerMorph è una classe locale alla radice
  LiquidGlassTheme (CompositionLocal), condivisa dai suoi scaffold/player/mini player,
  non un singleton di processo. Una Activity ricreata non eredita recede/ownership/ancore
  da quella precedente. Scala e clipping dello scaffold assegnano esplicitamente anche
  lo stato chiuso e Riduci movimento. Verifica: docs/verification/home-player-lifecycle-2026-10-19.md.
  `playerArtworkFrame` nel design system mantiene gli stessi bordi laterali per pannello e cover:
  verso il mini player il pannello diventa una card della sola immagine, senza spazio vuoto accanto;
  il corpo con i controlli emerge solo nell'ultima parte dell'apertura. A player aperto layout e fade
  restano invariati. La miniatura reale resta misurata, ma `miniPlayerCover` non la disegna finche la
  transizione possiede l'immagine (`artworkInFlight`): una sola cover, con passaggio alla miniatura
  nello stesso momento in cui termina il movimento. **Chiarimento dell'utente (2026-10-18): voleva
  mantenere il rientro, correggendo fascia vuota e duplicazione; la prova di sola dissolvenza e stata rimossa.**
  Ancore congelate prima che la pagina si ritiri; `GlassLook` sceglie molle e forma della miniatura
  per Liquid e Material. Drag e velocita sono convertiti da coordinate della testata scalata a pixel
  della finestra, senza accelerazione mentre il player si restringe. Un gesto breve torna all'origine.
  Coda e testi cedono il posto alla cover nel rientro. Riduci movimento: sola dissolvenza senza cover
  aggiuntive. La pagina sotto si ritira e torna come una scheda impilata; le icone di stato seguono la
  copertura del pannello e la fascia nera sopra la scheda. Geometria verificata con test del design system.
- **Square, stessa apertura/chiusura dal mini player** (2026-10-19): geometria della
  cover separata anche per Square, con target misurato dal contenuto tramite
  `PlayerArtworkTransition`/`playerArtworkTarget` nel design system; il pannello
  compare tardi e i controlli seguono il bordo inferiore della cover. Proprietà
  della miniatura condivisa per evitare duplicati o vuoti al rientro. Liquid e
  Material conservano molle e forme del rispettivo `GlassLook`.
  Corretto anche il vecchio layout height-first che tagliava i lati a riposo:
  Square ora entra in larghezza e altezza ed è un vero quadrato arrotondato.
  Su richiesta successiva («troppo piccolo»), usa tutta la larghezza utile anche
  in pausa: eliminato il restringimento 0,86. Risoluzione e fade Edge to Edge
  invariati. Cover e pannello condividono l’ancora orizzontale: i margini Square
  spariscono con il reveal, poi la cover si restringe sulla verticale della miniatura,
  senza inversioni dei bordi laterali nell’ultimo tratto. Verifica:
  `docs/verification/player-square-2026-10-19.md`.
- **Apertura dell'app**: su Android lo splash di sistema (API 31+, nessuna libreria) usa lo sfondo dell'app e
  un'icona animata (`splash_icon.xml`); all'uscita l'icona si ingrandisce e
  svanisce mentre lo splash si dissolve (`MainActivity`). Poi la pagina entra da leggermente più grande e le barre
  salgono dal basso con un attimo di ritardo (`LiquidGlassScaffold`, anche su iOS). Riduci movimento: solo dissolvenze.
  `adb shell am start` mostra lo splash senza icona: per provarlo usare `--splashscreen-show-icon`.
- **Impostazioni riorganizzate (2026-10-22):** panoramica in quattro sezioni (Aspetto con accessibilità, Suono, Riproduzione con cuffie/brani lunghi/testi online, Coda, Libreria con rescan). Nuove opzioni: focus audio, pausa allo scollegamento, tasti cuffie a pressione singola, LRCLIB disattivabile. Dettagli in `docs/design/settings-structure-2026-10-22.md`.
- **Icona (2026-10-22, sostituisce le tre icone per stile):** un'unica icona per tutti gli stili, cuore con dieci barre radiali bianche su viola `#6C3BEE`; alternativa «Notte» (barre oro, cuore rosso su nero) scelta in Impostazioni → Aspetto → Icona dell'app (`AppIconChoice`, chiave `settings.app_icon`, alias `.LauncherViolet`/`.LauncherNight` commutati quando l'app esce dal primo piano). `SonglassMark` anima il segno nei tre benvenuti. Dettagli in `docs/design/identity.md`.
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
  dell’utente, l’evidenziazione progressiva usa ora gli intervalli Enhanced LRC originali quando presenti;
  le righe senza tempi di parola conservano la stima fra i timestamp delle righe. Fonte e tipo
  di sincronizzazione non sono mostrati sotto il testo, su richiesta dell’utente.
  La stima termina entro il 70% dell’intervallo, anticipa di 150 ms e limita le pause lunghe in base
  alla lunghezza della frase. La primitiva interpola in avanti dal campione corrente per evitare ritardi.
  `lineProgressAt` nel core usa i tempi originali quando disponibili, altrimenti calcola la stima;
  la primitiva usa le posizioni reali dei glifi anche con
  ritorni a capo e testo RTL. Riduci movimento evidenzia subito l’intera riga; Riduci trasparenza rimuove
  le dissolvenze ai bordi. I controlli conservano i propri colori.
- `core/lyrics`: modello, parser LRC/testo e repository su richiesta. Priorità: testo importato associato
  all'identità verificata del brano, tag incorporati, poi AMLL TTML Database per tempi di parola originali
  e LRCLIB come fallback Android. I vecchi import legati soltanto a URI restano conservati senza
  associazione automatica; ricollegamento esplicito e limiti nel
  [report dell'identità dei testi](verification/imported-lyrics-identity-2026-10-21.md).
  Anche i tag incorporati non sincronizzati mantengono la precedenza. Nessuna ricerca in rete durante la scansione della libreria; parte solo
  aprendo Testo. Testi italiani/inglesi per caricamento, assenza, errore recuperabile e brani strumentali.
- Android legge i metadati del player Media3 già preparato: MP3 ID3 USLT e SYLT con timestamp in millisecondi,
  commenti Vorbis FLAC/Ogg e M4A ©lyr. SYLT in frame MPEG non è interpretato come millisecondi.
  Nessun secondo player o decoder audio. Il cambio di brano annulla le richieste della vista precedente.
- **Importa file di testo** usa il selettore documenti Android per `.lrc`/`.ttml`/`.xml`/`.txt` fino a 128 KiB (UTF-8 o UTF-16
  con BOM); il testo viene conservato nella memoria privata per il brano che ha aperto il selettore.
  `READ_MEDIA_AUDIO` non autorizza i file di testo accanto ai brani: nessuna scansione automatica dei sidecar.
- Parser comune: timestamp multipli, frazioni, offset, ordine stabile, tag di metadati, tempi di parola
  Enhanced LRC conservati come intervalli sul testo e righe vuote temporizzate per le pause.
  Limiti: 128 Ki caratteri/5.000 righe/20.000 intervalli espansi;
  dati binari non validi rifiutati. Le righe di testo normale conservano i paragrafi.
- AMLL Android usa la API pubblica `https://api.amll.dev/v1/lyrics/search` (titolo/primo artista/album) e
  `/get?id=…`; nessun token, audio, percorso o scansione della raccolta inviato. Autorizzato dall’utente il
  2026-10-20 dopo spiegazione del destinatario e dei metadati. Matching locale esatto salvo maiuscole/spazi:
  titolo, insieme completo degli artisti, album se noto; risultati troncati e ambiguità rifiutati. Revisioni
  multiple accettate solo con identificativo di registrazione comune. Il dettaglio viene rimatchato e deve
  conservare ID/nome file della ricerca. Nessuna verifica dell’identità audio: le edizioni con tag uguali
  possono comunque differire. Timings chiaramente più lunghi del brano rifiutati, nessuna risincronizzazione.
  Trasporto HTTPS nativo a due path autorizzati, redirect rifiutati, 512 KiB per risposta, timeout/cancellazione,
  mutex e 350 ms fra richieste, cooldown 429/503; cache positiva privata distinta, 32 risposte/30 giorni.
  Se il TTML non contiene tempi di parola utilizzabili, si passa a LRCLIB. Gli errori seguiti da assenza
  restano errori riprovabili. Informazioni privacy IT/EN e link/credito al progetto in Informazioni.
- **AMLL disattivabile** (2026-10-20): resta attivo per default su richiesta dell’utente.
  Impostazioni → Testi → «Testi parola per parola da AMLL», con le primitive esistenti nei tre look.
  Chiave persistente `settings.amll_enabled`; effetto senza riavvio e inclusione nei backup delle preferenze.
  `EnabledLyricsSource` esclude il provider anche dalla sua cache su disco e annulla la ricerca in corso
  quando viene spento. La cache del repository distingue la configurazione delle fonti e non riusa risultati
  AMLL dopo lo spegnimento. Import, tag e fallback LRCLIB restano disponibili. L’opzione è mostrata solo
  sulle piattaforme con una fonte AMLL nativa configurata (per ora Android).
- LRCLIB usa HTTPS nativo e `/api/get` con titolo, artista, album/durata disponibili, senza ricerca approssimativa.
  Vengono inviati solo questi metadati; mai file audio. `INTERNET` aggiunto al manifest; nessuna dipendenza nuova.
  Timeout, dimensione massima della risposta, cancellazione e `Retry-After`; cache privata fino a 32 risposte
  per 30 giorni (Android può svuotarla) e cache in memoria per evitare richieste ripetute. I testi trovati
  nella cache sono disponibili anche offline. La fonte resta nel modello, senza didascalia nella vista testi.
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
- Il pulsante **informazioni** accanto al preferito usa `AppIcons.InfoCircle` (icona originale
  condivisa fra Liquid e Material) e apre i metadati leggibili/scorrevoli del brano locale.
  Dal 2026-10-19 sostituisce la vecchia spunta, che sembrava confermare un’aggiunta o download;
  etichetta accessibile «Informazioni sul brano» / «Song Information». Preferiti, coda, testi
  e menu restano operativi.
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
- In riproduzione: stati attivi (preferito, testi, coda, casuale, ripeti) e pulsante informazioni come **cerchi pieni**
  nella tinta; nei testi trasporto compatto su una riga; uscita audio con icona altoparlante nostra e nome del
  dispositivo (Android: `getAudioDevicesForAttributes`, API 33).
- Album e playlist: `ArtworkHeader` (copertina a tutta larghezza che sfuma nella tinta), `Tag`, titolo grande,
  casuale + `ProminentButton` play, `FloatingBackButton` sopra la copertina.
- Impostazione **Copertina**: *A tutta larghezza* (predefinita) o *Riquadro* (card arrotondata), per In riproduzione
  e pagine album/playlist (`ArtworkStyle` nel core → `LocalArtworkPresentation`). A tutta larghezza la tinta segue
  il **bordo inferiore della copertina** (chiara/scura e luminosità dello sfondo), non l'aspetto dell'app, così la
  sfumatura è continua; anche le icone della barra di sistema seguono quella tinta. Riquadro segue l'aspetto.
  **Eccezione nel player (2026-10-18):** i controlli e i fogli rispettano sempre l'aspetto scelto, anche con
  copertine a tutta larghezza. Copertina e dimensioni restano quelle originali; il fade parte al 44% e termina al 94% della copertina. Solo la testata
  (icone di stato e Chiudi) usa icone chiare e un velo nero adattivo: assente sulle copertine gia scure,
  proporzionato ai dettagli luminosi del quarto superiore, al massimo 56%, completamente trasparente entro
  il primo 15% della copertina. Identico in Chiaro e Scuro, senza veli bianchi/grigi. Nel rientro i veli
  scompaiono mentre il pannello torna alla sola cover; la miniatura sottostante e nascosta fino al passaggio.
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

- Prima tab (Home e Libreria nella capsula Liquid, Cerca nel cerchio separato; Material unificata). Layout ricavato da una ricerca sulle home di Apple Music,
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
- Aggiornamento 2026-10-19: "In questo giorno" usa le date complete dei tag; ordine/visibilità
  delle sezioni e fino a sei scorciatoie scelte sono ora in Impostazioni → Personalizza Home
  (`HomeCustomization`). Le prime scorciatoie manuali supportavano album, artisti, cartelle e preferiti;
  il selettore include ora anche le playlist dell’utente/intelligenti, tramite `HomeShortcuts.savedPlaylists`.
  Vedi il [report della libreria](verification/library-options-2026-10-21.md).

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
  i duplicati), rimuovi, sposta. All'introduzione i riferimenti erano gli ID MediaStore, anche per i preferiti.
  La sorgente Android fornisce ora ID applicativi tramite `TrackIdentityRegistry`; regole di compatibilità
  iniziale e limiti dei riferimenti legacy nel [report del registro](verification/track-identity-registry-2026-10-21.md).
- Interfaccia: sezione **Playlist** nella Libreria (tessere "Nuova playlist" e "Importa M3U", poi le playlist),
  pagina `UserPlaylistScreen` (copertina composta o generativa), menu del brano "Aggiungi a una playlist" /
  "Rimuovi dalla playlist", opzioni Modifica (riordino trascinando e rimozione), Rinomina, Esporta, Elimina.
  Il nome si chiede con la primitiva `PromptSheet`.
- **M3U/M3U8** (`core/playlists/M3u`, testato): la versione iniziale esportava percorsi relativi alla memoria
  e sceglieva la coda di percorso comune più lunga, poi titolo/artista, omettendo le voci non trovate.
  Il contratto attuale richiede abbinamenti univoci e presenta in revisione mancanti, ambiguità e conflitti;
  l'export Android usa percorsi assoluti osservati e segnala gli omessi senza rimuovere riferimenti salvati.
  Dettagli nel [primo audit M3U](verification/playlist-import-audit-2026-10-21.md) e nel
  [follow-up di interoperabilità](verification/playlist-interoperability-follow-up-2026-10-21.md).
  Android usa il selettore documenti (max 1 MB) e `CreateDocument`; iOS non ancora (le funzioni tornano null).
- Verificato sull'emulatore sulla versione iniziale del 2026-10-18: creazione, aggiunta dal menu, export in
  Download, import con un percorso assoluto diverso (trovato per titolo), un percorso relativo, un URL e una
  voce mancante. Queste prove storiche non verificano i successivi flussi di revisione e selezione documenti.

## Prestazioni della libreria (2026-10-19)

- `MusicLibrary` indicizza le appartenenze brano/album una volta per la costruzione degli
  artisti e risolve `albumOf` per chiave titolo/artista, preservando ordine e metadati.
  Sull’emulatore con 608 brani: costruzione indice debug 25,8 → 15,1 ms (mediana delle
  mediane di tre invocazioni). Nessuna modifica ad audio, copertine o resa dei due stili.
- Probe manuale solo debug: stesso comando `BROWSE_PROBE` con `--ez performance true`,
  risultati nel tag `LibraryPerf`. Misura CPU isolata, non benchmark di avvio/rendering
  in release. Metodo, risultati grezzi e limiti: `docs/verification/performance-2026-10-19.md`.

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
- **Statistiche rifinite (2026-10-20)**: `StatSummary`/`RankedRow` con agganci `GlassLook` (Liquid colonne inset,
  Material card tonali e rank in forma espressiva, Miuix card a cifre centrate); posizioni con parità e confronto
  col periodo precedente solo se registrato per intero (`ListeningStats.compare`); fascia «Non ancora registrato»
  nel grafico; periodo in `SegmentedControl` a larghezza piena; top 5 espandibili a 25. Verifica: `docs/verification/stats-2026-10-20.md`.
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
  `EqChain.withHeadroom` (attenuazione ricavata dal picco stimato della risposta della catena; non è un
  limiter né una garanzia assoluta contro il clipping nel percorso audio del dispositivo),
  10 bande d'ottava 31 Hz–16 kHz (±12 dB, passi di 0,5 dB, Q 1,41), 7 preimpostazioni nostre, profili cuffie.
  `Equalizer` salva tutto nel `KeyValueStore` (`equalizer.*`). Spento per impostazione predefinita.
- **AutoEQ**: si importa il file parametrico di Equalizer APO che autoeq.app esporta (`… ParametricEQ.txt`);
  filtri PK/LSC/HSC (anche LS/HS/PEQ), massimo 20, quelli spenti o di altro tipo sono scartati, il Preamp del file
  è ignorato (lo calcola `withHeadroom`). La correzione delle cuffie precede le bande grafiche.
  La prima implementazione offriva soltanto l'import locale, senza catalogo o rete. È stato poi aggiunto
  l'indice offline con download HTTPS all'apertura di un profilo: vedi il
  [report del catalogo](verification/autoeq-catalog-2026-10-19.md).
  Parser limitato e import con revisione sono descritti nel
  [successivo audit EQ](verification/equalizer-import-2026-10-21.md); i limiti dell'headroom nel
  [report audio](verification/audio-path-output-2026-10-21.md).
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
  ~/Android/Sdk/emulator/emulator -avd songlass_api37 -gpu host -cores 6 -memory 6144`. L'avviso "Your GPU cannot be used" è
  infondato (il renderer risulta Mesa Iris Xe). **Non usare `swiftshader_indirect`**: con gli shader del
  vetro l'app va in ANR all'avvio. Misura del 2026-10-17 (release, griglia album): avvio 2,1 s,
  frame mediano 16 ms, 99° percentile 21 ms.
  Profilo aumentato su richiesta il 2026-10-19: **6 vCPU e 6 GB RAM**, salvati anche
  nel `config.ini` dell’AVD, GPU `host` abilitata. Primo riavvio con `-no-snapshot-load`
  per evitare lo snapshot del profilo precedente; nessun wipe. Verificati guest CPU
  `0-5`, MemTotal 6065876 kB, renderer Intel Iris Xe, Songlass in primo piano e 608
  voci audio MediaStore. Le misure prestazionali precedenti usavano il vecchio profilo;
  non confrontarle direttamente con il nuovo senza ripetere la baseline.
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
- Da verificare su hardware reale: compatibilità dei formati, transizioni audio, focus/Bluetooth
  e Android Auto. Gapless, ReplayGain e crossfade hanno verifiche mirate su emulatore;
  AVFoundation e CarPlay restano nel lavoro iOS.

## Da verificare / rischi

- **Nome**: controllare Google Play Store e App Store, i marchi (EUIPO TMview, WIPO Global Brand Database,
  classi software/audio), dominio e package name (es. `com.tuonome.songlass`).
  Nelle ricerche fatte non è emerso un lettore musicale con questo nome esatto, ma non è una prova.
- Alcune librerie sono **alpha**: isolarle dietro le primitive di `designsystem` così da poterle sostituire.
- Compose Multiplatform su iOS è dichiarato **stabile** (verificato il 2026-10-17 su kotlinlang.org).
- **Licenze**: SukiSU Ultra è GPL-3.0. Usarlo solo come riferimento di idee, **non copiare codice**.
- Il vetro "Apple" e quello "Google" sono linguaggi di design altrui: ispirarsi, non copiare asset o marchi.

## Ordine di lavoro suggerito

Roadmap aggiornata con lo stato e i prossimi blocchi: **[docs/ROADMAP.md](ROADMAP.md)**. L'ordine qui sotto è quello iniziale.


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


## EQ per uscita, playlist intelligenti ed editor (2026-10-19)

- `Equalizer` conserva il suono manuale nelle chiavi precedenti. Le nuove associazioni
  `equalizer.outputs.*` salvano enabled/bande/profileId per uscita. Il cambio automatico
  è spento inizialmente. Una curva associata si modifica in loco; togliere associazione,
  disattivare l’automatismo o passare a un’uscita sconosciuta ripristina il suono manuale.
  Eliminare una correzione AutoEQ elimina anche i riferimenti nelle associazioni.
- `OutputEqualizerRouting` Android usa `getAudioDevicesForAttributes(USAGE_MEDIA)`, non
  l’elenco dei dispositivi collegati. Callback dispositivi, callback del controller MediaRouter2
  e controllo ogni 2 s durante playWhenReady coprono cambi di collegamento e di selezione.
  Identità tipo+indirizzo, con nome prodotto come fallback; id di sessione mai persistiti.
  Uscite simultanee/ignote usano il suono manuale. Dispositivi con stesso nome e indirizzo
  nascosto non sono distinguibili: resta una limitazione da verificare su hardware reale.
- `SmartPlaylists` nel core salva regole `smart.*`, non elenchi di brani. Si sceglie fra tutte
  o almeno una delle condizioni attive: preferiti, mai/già ascoltati, aggiunti negli ultimi N giorni,
  artista (include crediti multipli), cartella/sottocartelle, genere, intervallo di anno o durata.
  Ogni intervallo è una condizione unica con estremi inclusi; anno/durata ignoti non la soddisfano.
  Esclusioni di artista, cartella e genere prevalgono sempre, anche in modalità OR. Senza condizioni
  di inclusione sono ammessi tutti i brani visibili rimasti dopo le esclusioni.
  Ordine titolo/recenti/più o meno ascoltati e limite facoltativo. `Track.genre` arriva da MediaStore.
  Lettura compatibile di formato storico e v1; scrittura v1 per regole semplici, v2 per le nuove.
  Input numerici errati o intervalli invertiti non vengono salvati né trattati come filtri vuoti.
  Date ignote/future non contano come aggiunte recenti; cartelle confrontate per segmento.
  Il risultato usa solo la libreria visibile, si aggiorna con preferiti/cronologia e ogni minuto
  per le regole temporali. Una coda già avviata mantiene la propria fotografia dei risultati.
- Accesso da Libreria, accanto a Nuova playlist. Creazione e modifica con conteggio dal vivo,
  eliminazione confermata, export M3U dei risultati attuali. `PlayContext.SmartPlaylist`
  consente browse e ripresa in Android Auto; richieste vocali con nome esatto della playlist.
- `FormField`: nuova primitiva con aggancio `GlassLook` e override Material, etichetta sempre
  presente e focus visibile. Moduli Liquid/Material verificati nelle due apparenze.
- **Editor tag/copertine Android:** autorizzata TagLib dall’utente il 2026-10-19.
  `io.github.kyant0:taglib:1.0.6`, ultima release del wrapper verificata; incorpora
  TagLib 2.2.1 (upstream separato già a 2.3.2: non confondere le due versioni).
  Backend `TagLibFileTagEditor`, collegato ad AppGraph; voce Modifica tag nel menu brano.
  Titolo, artista, album, artista album, numeri traccia/disco, data e cover JPEG/PNG.
  Mantiene i valori originali quando i campi non cambiano; aggiorna ARTISTS esistente
  solo se cambia ARTIST. Copertina frontale sostituita, altre immagini conservate;
  M4A usa la prima immagine covr, priva di tipo/descrizione, mantenendo le successive.
  Lavora su file temporaneo: verifica metadati/immagini e hash dei pacchetti audio con
  MediaExtractor prima del commit; nessuna ricodifica audio o compressione della cover.
  File originali mantenuti transitoriamente per rollback e recupero delle interruzioni,
  poi eliminati. Journal privato, ripristino all’apertura con consenso MediaStore se serve.
  Salvataggio non cancellabile durante il commit; scanner MediaStore e refresh libreria
  aggiornano coda, metadati di sessione e cover (chiave versionata da GENERATION_MODIFIED).
  Il player chiude/riapre il file corrente conservando posizione e stato play/pausa;
  durante la copia rinvia i comandi che riaprirebbero il file. Refresh indipendente
  dalla durata del composable. Cover frontale preferita anche su widget/notifica/Auto.
  Licenze wrapper Apache-2.0 e native LGPL-2.1/MPL-1.1 in androidApp/assets/licenses,
  con riferimenti ai sorgenti non modificati. Nessuna dipendenza aggiunta a iOS.
- Verifiche e stato dei tre risultati: `docs/verification/features-2026-10-19.md`.


## Identità e Miuix (2026-10-19)

- Si mantiene **Songlass** come nome di lavoro. Controllo preliminare degli store e dei domini in
  `docs/research/name-2026-10-19.md`; verifica marchi e disponibilità negli account store ancora aperte.
- Il simbolo originale resta la bolla con cinque barre sonore. Un solo generatore,
  `design/icon/build_icon.py`, produce varianti chiara/scura, silhouette monocromatica Android,
  asset catalog iOS default/dark/tinted e immagini per Informazioni. Guida: `docs/design/identity.md`.
  Non sono asset Apple né un'icona stratificata Icon Composer; iOS reale resta da verificare su Mac.
- `theme-miuix`: libreria ufficiale Miuix **0.9.4** (Apache-2.0), aggiunta con consenso esplicito.
  È la versione dichiarata anche dal catalogo SukiSU consultato; nessun codice/asset SukiSU copiato.
  Avvisi e licenza in `androidApp/src/main/assets/licenses/miuix-*` (da includere anche nella futura distribuzione iOS).
- `InterfaceStyle.Miuix` persiste come `miuix` nella chiave esistente dello stile. Default e chiavi
  Liquid/Material invariati. Albero stabile `LiquidGlassTheme > MiuixLayer > MaterialGlassLayer`:
  cambiare stile non sostituisce il ramo di composizione contenente schermate, scroll e player.
  Il tema Miuix non propaga indicazione/overscroll nativi agli altri stili quando è inattivo.
- Componenti nativi Miuix: card, righe, radio, switch, checkbox cartelle, pulsanti, campi e slider.
  Colori neutri chiaro/scuro con accento dalla copertina; font di sistema, nessun MiSans distribuito.
  Barra flottante a capsula unica con Home/Libreria/Cerca e selezione animata; mini player con swipe.
  La transizione mini/esteso riusa la meccanica musicale Songlass; grafico ascolti ed EQ condividono
  il disegno indipendente dallo stile. I widget RemoteViews hanno una terza variante neutra Miuix.
- Informazioni su Songlass nelle impostazioni: icona coerente col tema, descrizione, dati locali,
  richieste LRCLIB e modifica dei file. La nota iniziale sui backup dipendenti dal dispositivo è superata
  per Android: backup automatico disabilitato ed esclusioni cloud/D2D esplicite; export manuali e archivi di
  recupero non cifrati da Songlass, nella destinazione scelta. Nessuna modifica equivalente al backup iOS
  è dichiarata. Policy e verifiche native aperte nel [report Android](verification/android-release-readiness-2026-10-21.md).
  Non sostituisce la futura privacy policy pubblica e i campi richiesti dagli store.
- Compilazione Android e sorgenti condivisi iOS riuscita; **test/lint e QA runtime rimandati per
  richiesta esplicita dell'utente**. Non dichiarare chiuso il blocco Miuix prima delle prove nei tre
  stili e nelle due apparenze. Stato: `docs/verification/identity-miuix-2026-10-19.md`.

- **Completamento Miuix richiesto dopo il confronto con SukiSU**: `Scaffold` root e overlay
  Miuix ufficiali, `TopAppBar` per le intestazioni principali, `TabRow` per selettori/filtri,
  tipografia da `MiuixTheme.textStyles`. Pagine album/cartelle neutre con cover inset e icone
  delle barre di sistema coerenti. Player con palette neutra e senza pagina sottostante che
  rimpicciolisce; transizione artwork, EQ e testi restano componenti musicali originali condivisi.
  Eliminato il riuso di `LiquidLook` dalle superfici Miuix. Modulo ufficiale `miuix-blur:0.9.4`
  **autorizzato dall’utente e integrato**: cattura `LayerBackdrop` soltanto sui contenuti della pagina,
  `drawBackdrop` su barra, mini player e bolla selezionata, blur e riflessi con preset Miuix
  chiaro/scuro. La bolla campiona la pagina, non la barra già sfocata. Niente Haze nel percorso
  Miuix. Con Riduci trasparenza o shader non supportati: superficie opaca senza cattura; quando
  Miuix è inattivo non crea un backdrop. Nessun codice SukiSU copiato.
  Non descrivere il tema come «100% Miuix» o equivalente a SukiSU: separare componenti della
  libreria, adattamenti Songlass, vetro e verifiche runtime ancora aperte.


### Navbar Miuix dal riferimento video (2026-10-19)

- Su richiesta esplicita, ricostruzione originale della barra mostrata nel video SukiSU già
  fornito. `theme-miuix/MiuixNavigation.kt`: capsula compatta centrata, icone **con etichette**,
  una bolla sollevabile, trascinamento orizzontale, rilascio sulla destinazione più vicina,
  ritorno alla selezione corrente se il gesto viene annullato. Tocco e secondo tocco su Cerca
  conservano i callback della navigazione. Dimensioni adattate a tre destinazioni e font grandi.
- `MiuixNavigationGlass.kt`: API Miuix blur/highlight approvate, più shader originale di
  rifrazione della capsula. Nessun codice/shader/asset SukiSU copiato. Sorgente comune della
  pagina per barra e lente, coordinate dello shader corrette per il downscale del blur.
  Si animano trasformazioni, non i coefficienti del filtro. Riduci movimento/trasparenza
  mantengono i percorsi dedicati. Liquid/Material e il mini player non sono stati ridisegnati.
- Compilazione riuscita; test e confronto finale nell’app rimandati dall’utente. Non dichiarare
  la barra identica al video prima del confronto visivo. Dettagli:
  `docs/verification/navigation-miuix-reference-2026-10-19.md`.

- **Navbar Miuix, revisione guidata dai componenti SukiSU**: letti integralmente FloatingBottomBar,
  wrapper Miuix/stato e helper di lenti, livelli, ombra e input, in una cartella esterna al repo.
  Analisi: `docs/research/sukisu-navbar-components-2026-10-19.md`. Ricostruzione originale con
  scena accentata dei tab campionata dalla lente (non più testo soltanto sopra il vetro),
  pressione dal pointer-down, inseguimento con rilascio dopo assestamento, molle separate X/Y,
  deformazione dalla velocità, cedimento della capsula, luce locale e sensore Miuix, dispersione
  RGB e ombra interna Compose. Nessun componente/helper/shader dell’app copiato nel progetto.
  Questa revisione supera l’impulso breve e l’ottica fissa della prima barra: la pressione
  aggiorna uniformi della lente, senza ricompilare lo shader. Nessuna prestazione GPU rivendicata.
  Riduci movimento/trasparenza, semantica unica, RTL e secondo tocco Cerca conservati; fonte
  sensore disattivata quando non serve. Test e confronto visivo ancora rimandati dall’utente.

- **Navbar Miuix, confronto visivo successivo**: screenshot su emulatore chiaro/scuro e
  trascinamento Home → Libreria. Corretti ingombro troppo stretto (ora fino a 360 dp,
  margini 28 dp sul viewport corrente), campioni ottici fuori dal bordo e fascia netta
  sopra le copertine: clipping esplicito, ombra esterna distinta, blur della base 16 dp
  e rifrazione periferica più lieve. La lente/gestualità restano quelle della revisione
  guidata dal sorgente. Build Android/shared iOS riuscita e APK installato; questo è un
  confronto mirato, non una verifica completa di fluidità/accessibilità o iOS reale.
  Evidenze nella stessa nota `docs/verification/navigation-miuix-reference-2026-10-19.md`.


### Home e navbar Miuix, composizione compatta (2026-10-19)

- `HomePage`, `HomeHighlights` e `BackPageTitle` consentono ai look di comporre la pagina
  senza controlli sullo stile nelle schermate. Liquid/Material mantengono i caroselli e i
  titoli delle sottopagine; Miuix ha raccolte compatte a mosaico, consigli album orizzontali,
  scorciatoie più leggibili e scaffali senza doppia cornice.
- Intestazioni Miuix finali **compatte**, senza una fascia vuota per le azioni: Home/Libreria/Cerca
  con titolo e azioni in riga; Impostazioni, EQ e filtri libreria con Indietro accanto al titolo.
  La Home usa una testata fissa, non il precedente titolo espanso a due livelli.
- Navbar Miuix: selezione tonale piana a riposo e lente ottica durante pressione/assestamento,
  base neutra più leggibile sulle copertine. Gesti e callback musicali esistenti conservati.
  API Miuix già autorizzate e codice originale; nessun codice/asset/shader SukiSU copiato.
- Android APK, lint e shared iOS compilati; Home chiara/scura, intestazioni compatte,
  Impostazioni e navigazione verificate sull’emulatore. Verifica mirata, non chiusura del
  blocco Miuix né prova completa di accessibilità/fluidità o iOS reale. Evidenze:
  `docs/verification/miuix-home-navbar-2026-10-19.md`.


### Liquid e Material dalle reference (2026-10-19)

- Home Liquid: carosello editoriale con cover quadrate, metadati esterni e mosaici reali per
  le raccolte. Home Material: azioni tonali in evidenza e consigli album orizzontali. Entrambi
  usano HomeHighlight e i callback esistenti; nessun controllo sullo stile nelle schermate.
  Le composizioni sostituiscono i precedenti poster Home dei rispettivi look; Miuix invariato.
- Base navbar Liquid più diffusa e neutra; lente voluminosa, ponte, Cerca separata e mini player
  restano. Material: base tonale con riflessi contenuti, capsula con icona+etichetta, 72 dp minimi,
  font e traslazione dell’indicatore sensibili alla direzione di layout. Ripple conservato.
- Intestazioni Material dedicate: titoli principali 32/40 sp Medium e Indietro accanto al titolo
  nelle sottopagine che usano BackPageTitle. Nessun nuovo pacchetto/asset o codice copiato.
- Build Android, lint e shared iOS riusciti. Home dei due stili in chiaro/scuro, navigazione,
  ricerca Liquid con focus e apertura consiglio album verificate su emulator-5554. Verifica
  mirata, senza rivendicare QA completo del player, accessibilità, performance o iOS reale:
  `docs/verification/home-navigation-liquid-material-2026-10-19.md`.


### Correzioni navbar dopo la review (2026-10-19)

- Miuix: deformazione periferica limitata al 35% della fascia ottica, così il campionamento
  della scena resta monotono e non ripete le etichette sul bordo della lente premuta.
  Espansione, molle e gesti conservati; confronto mirato in chiaro/scuro sull’emulatore.
- Liquid: coordinate del trascinamento normalizzate in ordine logico anche in RTL;
  Home ↔ Libreria verificato in entrambe le direzioni di layout e Cerca con focus conservata.
  APK/lint/shared iOS riusciti; nessuna dipendenza aggiunta. Dettagli e limiti:
  `docs/verification/navbar-review-fixes-2026-10-19.md`.


## Catalogo cuffie AutoEQ integrato (2026-10-19)

- Impostazioni → Equalizzatore → Cerca cuffie in AutoEQ. Catalogo offline dei 6.033
  risultati consigliati ufficiali, fissato alla revisione
  `7ae0f56d53074872b028649617a22bbb4232feb7`. Ricerca tollerante a spazi/trattini;
  modelli e varianti ANC/cuscinetti restano distinti; fonte delle misure visibile.
- Download HTTPS da raw.githubusercontent.com soltanto aprendo il profilo; cache
  persistente limitata a 32 download. I profili applicati restano disponibili anche
  dopo l’evizione dalla cache. Anteprima della sola correzione, senza cambiare audio;
  Applica conserva le bande personali e usa la protezione clipping già presente.
- Identità stabile dei profili di catalogo: applicare di nuovo non crea duplicati.
  L’associazione opzionale all’uscita corrente attiva il richiamo automatico senza
  sovrascrivere la curva manuale. Un’uscita cambiata prima del commit viene rifiutata.
- `AutoEqCatalog`/`AutoEqRepository` nel core; client Android/iOS senza nuove dipendenze.
  UI tramite primitive dei tre stili. About aggiornato per il download da GitHub.
  Generatore riproducibile: `python3 tools/update_autoeq_catalog.py --revision <sha40>`.
  Licenza MIT e fonte incluse nei Compose resources comuni (Android/iOS).
- Android e shared iOS compilati; 8 test nuovi + 2 test dell’EQ per uscita e 6 dell’EQ/importazione passati.
  Verifica UI e limiti in `docs/verification/autoeq-catalog-2026-10-19.md`.
  Crossfade Android aggiunto nel blocco successivo (vedi sotto); iOS reale richiede ancora un Mac.

- Verifica finale AutoEQ: percorso di ricerca e download reale HD 600 su emulatore,
  anteprima ispezionata in Liquid/Material/Miuix, chiaro/scuro. Ripristinato Miuix/chiaro,
  nessuna correzione applicata all’audio durante la prova UI. Profili scaricati dal catalogo
  validati anche nei limiti: non si modifica silenziosamente una curva non supportata.
  I 16 controlli mirati e le compilazioni Android/shared iOS finali sono passati; suite
  complete, uscite fisiche e iOS reale rimangono fuori da questa verifica.


## Crossfade, backup e Home personalizzabile (2026-10-19)

- **Crossfade Android**: Impostazioni → Suono → Crossfade, spento per default. Scelte
  2/4/6/8/12 s, accorciate fino a metà del brano più corto; durata ignota, stesso brano
  o ripeti uno conservano il percorso gapless. Due ExoPlayer con DSP separato: EQ su
  entrambi, ReplayGain del rispettivo brano e inviluppi a somma costante. Nessuna
  ricodifica dei file. Una sessione stabile segue il player attivo; un solo avanzamento
  della coda all’inizio dell’overlap. Pausa sospende entrambe le voci; seek/stop/tag edit
  chiudono la coda uscente. Cambiare durata durante un fade influenza il successivo.
- **Backup Android**: Impostazioni → Backup e ripristino. Esporta i dati gestiti in un
  file scelto con SAF; musica, coda e cache non sono incluse. Formato UTF-8 versionato
  `.songlass`, limite 16 MiB e checksum per danni accidentali (non autenticazione).
  Testi importati omessi se troppo grandi con avviso. L’import valida prima di scrivere,
  mostra conteggi/mancanti/conflitti e richiede conferma. Usa la libreria completa per
  gli id: corrispondenze univoche riassociate, assenti conservati, conflitti scartati
  dai riferimenti. Android usa un commit di SharedPreferences e tenta rollback in caso
  di errore; il rollback non garantisce recupero da guasti permanenti del disco.
  I repository vengono ricaricati senza ricreare player o processo. Picker iOS rimandato.
- **Personalizza Home**: otto sezioni con ordine/visibilità, pulsanti accessibili su/giù,
  fino a sei scorciatoie manuali (album/artisti/cartelle/preferiti/playlist personali e intelligenti),
  ricerca e reset. Chiavi `home.*`; i valori predefiniti restano assenti. Le scelte non disponibili
  nella libreria visibile vengono conservate e nascoste temporaneamente. Le playlist vuote restano
  apribili; rinomina, composizione e copertina seguono i repository correnti. Le intelligenti si
  aggiornano con libreria, cronologia, preferiti e ogni minuto per le condizioni temporali.
  Identità e ordinamento preesistenti, backup e contesti di ascolto restano compatibili.
- UI tramite primitive Liquid/Material/Miuix, in chiaro/scuro; nessuna dipendenza nuova.
  338 test core passati, APK/lint/shared iOS compilati. Probe debug isolato con store
  privato e audio sintetico: commit/rimappatura/ricarica backup, due decoder durante
  overlap, pause/resume, seek/stop e continuità sessione/coda. Non usa dati dell’utente.
  Dettagli UI, selettore file e limiti hardware in
  `docs/verification/features-audio-backup-home-2026-10-19.md`.


## Karaoke parola per parola e card dei testi (2026-10-19)

- `LyricsWord` conserva intervalli UTF-16 e inizio/fine originali dei segmenti Enhanced LRC
  (parola/sillaba o gruppo secondo la fonte). Offset e ritornelli ripetuti spostano anche i tempi
  dei segmenti. Tempi decrescenti o oltre la riga successiva tornano al testo per riga; espansioni
  oltre 20.000 intervalli vengono rifiutate prima di allocare le copie. Ultimo segmento senza
  fine: evidenziato al suo inizio, senza inventarne una durata. Nessun nuovo provider o analisi vocale.
- Renderer condiviso: lettura del clock nella fase di disegno, interpolazione limitata fra i
  campioni del player e maschere sui glifi reali, anche RTL/Unicode. Seek riancora subito;
  pausa ferma il disegno, Riduci movimento evidenzia l’intera riga. I look forniscono
  `lyricsPresentation` per ritmo, peso e geometria; testo cantato neutro su fondo dalla copertina.
- Condividi è nella testata dei testi. Vista modale a tutto schermo, selezione fino a quattro
  righe/240 punti di codice Unicode, ordine del brano conservato e limite esplicito senza tagli.
  Anteprima separata; indietro torna alla selezione e Chiudi al player. Il pannello nativo
  Android sceglie il destinatario, senza inviare automaticamente nulla.
- La card originale è generata nel codice condiviso a 1080×1350, con copertina, titolo/artista,
  estratto e marchio Songlass. Stesso bitmap per anteprima e PNG, testo adattato senza clipping;
  `lyricsCardStyle` in `GlassLook`, Material e Miuix definisce geometria/tipografia proprie.
  FileProvider Android espone solo `cache/lyric-cards/`, non esportato e con grant temporaneo
  per il singolo PNG; scrittura atomica e pulizia dei soli file generati vecchi di un giorno.
- 351 test core e 24 designsystem passati, compilazione Android/lint/shared iOS. Risultati UI,
  PNG, condivisione e limiti in `docs/verification/karaoke-sharing-2026-10-19.md`.
  iOS nativo resta rimandato: anteprima condivisa compila, sharer iOS non disponibile.


## Playlist in Home e regole avanzate (2026-10-19)

- Editor a condizioni compatte, aggiunta da menu, modifica/annullamento di un criterio per
  volta e risultato/Salva sempre visibili. Home con panoramica delle scelte, menu sposta/rimuovi,
  selettore ricercabile dedicato e riordino delle sezioni separato. Miuix usa un menu per il
  tipo di contenuto (`homeShortcutKindMenu`), Liquid/Material filtri scorrevoli.
- Ritocco successivo Liquid: modulo inset su fondo neutro, valori a destra, sezioni sobrie,
  Salva/Applica nella barra superiore fissa e anteprima separata in basso. La rimozione è nella
  modifica del criterio; preferiti come switch. `GlassLook.compactPlaylistForm` è attivo solo
  in Liquid; Material e Miuix conservano il builder precedente.
- Selettore Home con filtri distinti per playlist personali e intelligenti; anche i contesti
  recenti dei due tipi sono risolti. Scelte manuali prima delle automatiche, massimo sei e
  deduplicazione per `PlayContext`. Cancellare una playlist ne nasconde la scorciatoia senza
  riscrivere le preferenze; ripristinare l’identità la rende nuovamente disponibile.
- Intervalli numerici nel core: anni 1–9999, durata 0–604800 secondi, giorni 1–3650 e
  limite 1–10000. Formati sconosciuti, lunghezze malformate e numeri invalidi vengono rifiutati.
- v2 riguarda solo la stringa delle regole: chiavi `smart.*` e formato `.songlass` invariati.
  Nessuna riscrittura all’apertura. Un APK precedente non legge le regole v2: per un downgrade
  conservare un backup; usare questa versione per leggere/ripristinare le regole avanzate.
- Dettagli, verifiche e limiti: `docs/verification/playlist-shortcuts-rules-2026-10-19.md`.

## Rifinitura Liquid da Cassette/Amperfy (2026-10-19)

- Analisi visiva di sei screenshot ufficiali; ricomposizione originale senza codice o asset importati.
- Home con scorciatoie più leggere e testi più leggibili, margini coerenti; Libreria Liquid
  a categorie testuali con icona/conteggio, playlist reali prima delle azioni compatte.
- Dettagli con metadati centrati e Play/Casuale entrambi etichettati; liste con separatori
  più discreti e titoli multilinea. Colori, comportamento e transizione del player conservati.
- Hook `contentHorizontalInset`, `sectionTitleBottomPadding`, `libraryCategoriesAsRows` in
  `GlassLook`, override Material/Miuix ai valori preesistenti. `ShelfItem.isAction` distingue
  i comandi dalle playlist vuote con icona segnaposto.
- Fonti, misure e limiti: `docs/design/liquid-cassette-amperfy-2026-10-19.md`.

## Spaziatura e allineamenti (2026-10-19)

- I bordi delle pagine condivise leggono `pageInset` / `GlassLook.contentHorizontalInset`;
  padding delle celle, gap e rientri gerarchici restano misure distinte. `FilterChips` gestisce
  il proprio margine orizzontale: i chiamanti aggiungono solo quello verticale.
- Scaffali dei brani Liquid: il carosello possiede il margine, le righe interne ricevono
  `LocalGlassRowHorizontalInset = 0.dp`. Chip/segmenti crescono con la line height scalata.
- La riga formato audio usa tempi con colonne della stessa larghezza misurata e una riga
  separata se il testo non entra. Seek e transizione del player non cambiano.
- Le liste normali gestiscono l’inset di stato nel viewport, le copertine full bleed restano
  sotto le barre. I moduli con footer fisso consumano il padding dello scaffold prima dell’IME.
- Prove, criteri ed esclusioni: `docs/verification/layout-audit-2026-10-19.md`.


## Seconda ottimizzazione Home (2026-10-19)

- `HomeFeed.recentlyAdded`: deduplica per identità titolo/artista degli album e sequenza
  limitata alle prime dodici card. I singoli conservano l’uguaglianza completa dei metadati.
- Sei misure native sui 609 brani: output identico, passaggio isolato più rapido;
  Home completa 1,8462 → 0,9056 ms (mediane delle mediane debug, dato direzionale).
  Non interpretarlo come miglioramento misurato degli FPS o dell’avvio.
- Probe debug: `BROWSE_PROBE --ez homePerformance true`, tag `HomePerf`.
  Nessuna riduzione della qualità grafica/audio o nuova dipendenza; 364 test core passati.
  Metodo e limiti: `docs/verification/performance-home-2026-10-19.md`.


## Ottimizzazione player/navbar/copertine (2026-10-19)

- Presenza dello sheet e destinazione visiva della bolla Liquid sono stati derivati;
  progresso, ottica e movimento rimangono nelle fasi layout/disegno. Nei carichi misurati:
  chiusura Square 7–8 → 2 ricomposizioni; navbar 21–29 → 3–4 con stessa destinazione.
- Rilascio Liquid corretto: decide dalla posizione finale del dito, non dalla molla in ritardo.
- `MediaStoreArtworkLoader`: mutex per chiave attiva, cache ricontrollata, entrate temporanee
  rilasciate anche con cancellazione. Quattro richieste alla cover 1024 condividono 4 MiB
  invece di restituire quattro bitmap (16 MiB); pixel, risoluzioni e cache invariati.
- Nessun taglio ad audio, shader/blur o animazioni. Il frame time su SwiftShader resta
  200 ms nel carico misurato: non rivendicare un guadagno di FPS da questi dati.
- Verifiche native, sei casi dei tre stili chiaro/scuro, APK/lint/shared iOS passati;
  preferenze originali ripristinate. Corretto inoltre un difetto preesistente della superficie
  Miuix: tinta composta dopo il blur, eliminando la striscia nitida senza ridurre i 24 dp.
  Dettagli: `docs/verification/performance-player-navigation-2026-10-19.md`.


## Navbar fluida sul telefono reale (2026-10-19)

- Segnalazione: bolla «lagga tantissimo» in Miuix e Liquid sul telefono Xiaomi `YD6DZDFA7DEAFQTG`
  (Android 16, Mali-G615, 120 Hz). **Causa principale:** durante il trascinamento la bolla restava ferma
  e saltava al rilascio. Ogni evento touch riavviava `animateTo`, che passa il primo frame a tempo zero;
  con un evento a ogni frame non avanzava mai (sull'emulatore gli eventi sono più radi).
- `designsystem/foundation/SpringFollower`: molla che insegue un bersaglio mobile frame per frame, con
  gli stessi smorzamento/rigidità di prima. Usata per lente e cedimento Miuix, bolla e inclinazione
  `liquidPress` Liquid; al rilascio le molle di assestamento ripartono con la sua velocità.
  **Regola:** per seguire il dito non riavviare `animateTo` a ogni evento del puntatore.
- Lavoro per frame tolto senza ridurre effetti: icona/etichetta delle tab Liquid e Material in scope
  proprio (`TabPill` 305 → 46 ricomposizioni in 15 s); lenti Haze trasparenti non composte; in Miuix
  gli `effects` del pannello non leggono più la pressione e il bagliore sotto la lente è uno strato
  proprio (`NavigationGlow`), così il blur del pannello non si ridisegna a ogni frame.
- Misure sullo stesso gesto (p50/p99 frame): Liquid 26,8/50,4 → 16,1/28,6 ms (debug) e 14,5/29,9 ms
  (release); Miuix 13,0/30,6 → 11,9/18,4 ms (debug). Limite residuo: GPU Liquid ≈10 ms p50 con 4–5
  vetri Haze in movimento, sopra il budget di 8,3 ms a 120 Hz. Verifica video della bolla in entrambi gli
  stili. Dettagli, tabelle e limiti: `docs/verification/navbar-phone-performance-2026-10-19.md`.
- Provare la fluidità con la **release** (la debug pesa sul thread UI). Release firmata con la chiave
  debug, senza toccare `build.gradle.kts`: `assembleRelease` con le proprietà
  `-Pandroid.injected.signing.*` sul keystore `~/.config/.android/debug.keystore`. Si installa sopra la
  debug conservando i dati, ma `run-as` non funziona più.
- Telefono: `adb input` è vietato (`INJECT_EVENTS`), i gesti li fa l'utente; usare sempre `adb -s`.
  `screenrecord` + ffmpeg (fotogrammi della navbar in griglia) è il modo affidabile per vedere i gesti.
  Strumenti in `/home/chara/Work/songlass-navbar-perf-2026-10-19/` (`framestats.py`, `atrace_sections.py`).
  Diagnostica solo debug: `debug/ComposeTraceReceiver` (marker di composizione in atrace, nessuna dipendenza).
- Non verificati: Material sul telefono, TalkBack, iOS reale. Nessun commit.


## Copertine senza lampeggio (2026-10-20)

- `rememberArtworkImage` legge la cache in modo sincrono (`ArtworkImageLoader.cached`) e mostra un
  sostituto già in memoria (256 della stessa cover o `Artwork.fallbackImageKey`, la cover dell'album
  per mini player/player via `Track.artwork(library)`) finché la risoluzione richiesta è pronta;
  il loader Android deriva la 256 dalla 1024 già decodificata; `PrefetchArtwork` prepara la 1024
  del brano in riproduzione. Niente più segnaposto/tinta generativa al primo frame con cover nota.
  Seguito: righe dei brani con cover dell'album come riserva (`rememberTrackArtwork`),
  `PrefetchListArtwork` (righe avanti/3 indietro durante lo scroll) e
  `Modifier.prefetchArtworkOnPress` (1024 della pagina al tocco, annullata se diventa scroll).
  Scroll veloce: loader con 5 decodifiche contemporanee, decodifiche avviate mai scartate,
  bitmap condivisa fra brani con la stessa immagine incorporata; precarico 10–60 righe in base
  alla velocità, copertine degli album prima. Righe in ritardo nei fling forti ~29% → ~14%.
  Cache: due LRU (miniature ≤256 px e copertine più grandi, 1/10 dell'heap ciascuna) e taglie
  256/512/1024 (`ARTWORK_SIZE_BUCKETS`, sempre ≥ la dimensione a schermo): scorrendo la Home le
  copertine grandi non espellono più le miniature (26 → 0–3 espulsioni nella stessa prova).
  Verificato sull'emulatore nei tre stili; telefono reale da confermare:
  `docs/verification/artwork-placeholder-flash-2026-10-20.md`.


## Importazione TTML (2026-10-20)

- Testi → Importa file di testo Android accetta anche `.ttml` e `.xml` contenenti TTML,
  oltre a LRC/TXT; sempre massimo 128 KiB, UTF-8 o UTF-16 con BOM. Parser comune
  `core/lyrics/TtmlParser.kt`, lettore XML limitato `TtmlXml.kt`, nessuna dipendenza nuova.
- `p` per righe, `span` annidati per parole/sillabe/gruppi e `br`; intervalli UTF-16
  sul testo effettivo, namespace, spazi XML/`xml:space`, CDATA ed entità predefinite/numeriche.
  Tempi originali begin/end/dur, clock/offset/frame/tick; contenitori standard par/seq
  relativi, dialetto musicale con attributi nel namespace iTunes a coordinate assolute.
  Sequenze che richiedono una fine ignota vengono rifiutate; niente timing inventato.
- Stesso modello/renderer dei testi e stesse card nei tre look. Fini note delle righe
  diventano marcatori di pausa; segmenti senza fine propria/ereditata mantengono endMs null.
  Chiavi `lyrics.import.*` e backup invariati; XML non valido non sostituisce il testo precedente.
  DTD, entità personalizzate e risorse esterne escluse; limiti di profondità/nodi/righe/intervalli.
  Importatore di testi, non renderer TTML completo: styling/layout/animazioni del documento
  non riprodotti, niente nuova vista multivoce o traduzioni; clock/SMPTE/wallclock non supportati.
- 63 test mirati dei testi passati (11 nuovi), Android debug/release, lint e shared iOS compilati.
  Su emulator-5554: selettore TTML UTF-8/XML UTF-16, persistenza dopo riavvio, errore senza
  sovrascrittura, seek in pausa avanti/indietro, karaoke scuro nei tre stili e anteprima card.
  37 preferenze originali ripristinate; rimossi solo tre documenti QA creati in Download,
  nessuna modifica ai file musicali. Nessun provider nuovo, commit o push.
- APK release di prova, firmato con la chiave debug esistente senza cambiare Gradle:
  `/home/chara/Work/Songlass-exports/Songlass-2026-10-20-ttml-release.apk`.
  Debug finale installata sull’emulatore; release verificata per compilazione e firma.
  iOS reale/selettore nativo e provider TTML ulteriori rimangono aperti.
  Dettagli: `docs/verification/ttml-import-2026-10-20.md`;
  artefatti `/home/chara/Work/songlass-ttml-2026-10-20/`.


## Ottimizzazione colori delle copertine (2026-10-20)

- `CachedArtworkImage.colors` condivide campioni e calcoli lazy fra tinta pagina,
  player e scrim. `MediaStoreArtworkLoader.cached` restituisce la voce stabile;
  i consumatori verificano l’identità esatta della bitmap, incluse le riserve dell’album.
  Nessuna cache globale di bitmap, nessuna riduzione di risoluzione, effetti o animazioni.
- Confronto CPU nello stesso APK debug, thread principale, 12 richieste/10 bitmap a 256 px,
  30 misure alternate dopo riscaldamento: originale mediana 20,064 ms/14,09 MB temporanei,
  prima analisi condivisa 9,540 ms/3,69 MB; già disponibile 0,373 ms. Sono misure del
  percorso isolato sull’emulatore, non FPS né una percentuale di velocità dell’intera app.
  Palette e alpha dello scrim esattamente uguali. I piccoli campioni restano con la voce
  della cache; nessuna bitmap duplicata. Limite GPU Liquid a 120 Hz ancora aperto.
- 36 test design system, Android debug/release, lint e shared iOS passati; sei casi player
  FullBleed nei tre look chiaro/scuro ispezionati. Debug installata sull’emulatore,
  37 preferenze ripristinate e nessun crash. Telefono reale e iOS runtime non verificati.
- Release di prova firmata con la chiave di sviluppo già usata:
  `/home/chara/Work/Songlass-exports/Songlass-2026-10-20-artwork-optimized-release.apk`.
  Sonda solo debug: BrowseProbe `--ez artworkColorPerformance true`, log `ArtworkColorPerf`.
  Dettagli/limiti: `docs/verification/performance-artwork-colors-2026-10-20.md`;
  artefatti `/home/chara/Work/songlass-artwork-analysis-2026-10-20/`.


## Navbar Liquid: cattura del ponte (2026-10-20)

- `Navigation.kt/LiquidBridge` mantiene lo slot completo e usa una fascia di cattura
  orizzontale fissa, con path/bordi traslati e altezza invariata. Se il path supera
  la fascia più il margine AA, ripiega sull’area intera. Ottica, qualità e molle invariate.
- Trace emulator-5554: intermedio del ponte 346×232 → 232×232 px (−32,95%), due draw
  in entrambi i casi dopo riscaldamento: resta il riuso del blur. È la superficie
  di uno strato, non un risparmio percentuale della GPU/RAM totale della navbar.
- Tempi frame inconclusivi: originale p50/p99 19,18/26,38 ms, candidato 19,61/28,48 ms.
  Nessun aumento FPS dimostrato. **Non ripristinare il ritaglio dinamico aderente al path**:
  forzava 294 draw dello strato contro due. Prototipo scartato, dati conservati.
- L’utente ha scelto il solo emulatore. Questa prova usava GPU host Intel/Mesa a 60 Hz,
  non SwiftShader; non sono state cambiate le impostazioni dell’AVD. Il limite
  Liquid a 120 Hz sul telefono rimane aperto. Player Square aperto e seek in pausa:
  già zero sezioni Haze in 188 frame, quindi nessun nuovo flag per nascondere la navbar.
- Confronti Liquid chiaro/scuro, riposo/pressione capsula/Cerca, due cicli player/mini;
  debug/release, lint e shared iOS passati. 37 preferenze ripristinate byte per byte.
  Material e Miuix non modificati; release e iOS reale non eseguiti.
- Release di prova con chiave di sviluppo esistente:
  `/home/chara/Work/Songlass-exports/Songlass-2026-10-20-navbar-rendering-release.apk`.
  Dettagli: `docs/verification/navbar-capture-2026-10-20.md`;
  artefatti `/home/chara/Work/songlass-navbar-rendering-2026-10-20/`.


## Ricerca e aggiornamento libreria (2026-10-20)

- `MusicLibrary` precalcola i campi di ricerca e i crediti degli artisti per snapshot,
  con normalizzazione condivisa delle stringhe ripetute. Campi separati, ordine,
  duplicati e semantica Unicode identici. Nessuna cache dei risultati per query.
- `LibraryIndex` centralizza refresh e flusso brani/filtri: costruzione su Default,
  mutex/deduplica, input ricontrollati prima della pubblicazione. Dati uguali
  mantengono l'identità dell'indice; `refreshLibrary()` continua ad attendere la
  libreria pronta. Il collector di processo resta necessario per completare
  aggiornamenti il cui chiamante UI viene cancellato. MediaStore viene riletto.
- Confronto alternato nello stesso APK debug, 20 coppie dopo riscaldamento, otto
  query per gruppo: 609 brani 37,110 → 3,853 ms; 10.000 sintetici 564,870 → 42,327 ms.
  Risultati esattamente uguali. Sono tempi CPU del percorso isolato, non FPS o una
  percentuale di velocità di tutta l'app. La navbar non è stata modificata.
- Una pubblicazione per refresh contro due iniziali; riuso per input identici.
  I campi normalizzati occupano memoria proporzionale alla libreria: heap residente
  e overhead di costruzione non isolati. Allocazioni ART molto ridotte ma il
  contatore globale/quantizzato non fornisce attribuzione esatta al metodo.
- 385 test core passati (sei nuovi), più controllo mirato dei soli filtri in volo;
  Android debug/release, lint e shared iOS compilati. Ricerca e risultato vuoto
  su emulatore nei tre look (Liquid chiaro, Material scuro, Miuix chiaro), filtri,
  tag e cancellazione del chiamante verificati. Preferenze ripristinate byte per
  byte. Nessuna nuova dipendenza, modifica audio, commit o push. iOS/telefono e
  prestazioni release non misurati; limite GPU/navbar ancora aperto.
- Debug finale installata. Release di prova con chiave di sviluppo esistente:
  `/home/chara/Work/Songlass-exports/Songlass-2026-10-20-search-optimized-release.apk`.
  Sonda debug: BrowseProbe `--es searchPerformance real` oppure `large`, log SearchPerf.
  Dettagli: `docs/verification/search-library-performance-2026-10-20.md`;
  artefatti `/home/chara/Work/songlass-search-library-2026-10-20/`.


## Rifinitura Cerca Miuix (2026-10-20)

- `theme-miuix/.../MiuixSearch.kt`: input di ricerca ufficiale `InputField` e filtri
  `TabRowWithContour` della 0.9.4 già presente. Campo tonale senza bordo da modulo,
  icona/testo distanziati, Cancella localizzato da 48 dp; selezione tonale chiara
  e grassetto. Colonna effettiva da 16 dp, compensando i 5 dp interni del TabRow.
- Larghezze misurate sulle etichette/peso/font effettivi e altezza adattiva;
  tab da almeno 48 dp, scorrimento per più categorie e caratteri grandi.
  Tinta selezionata compositata opaca per la resa del renderer Miuix.
- InputField conserva la query quando perde focus o si torna alla schermata;
  collassa solo vuoto e senza focus. Il callback IME Cerca nasconde la tastiera.
  Primitive condivise Miuix, nessuna condizione nuova nelle schermate o modifica
  a Liquid/Material, navbar, audio, motore di ricerca o dipendenze.
- Compilati Android debug/release R8, lint e shared iOS. Verifica mirata su emulatore:
  chiaro/scuro, campo vuoto/risultati/nessun risultato, filtri/Cancella e ritorno
  Home → Cerca; italiano al 150%, scorrimento fino ad Artisti. Preferenze, lingua
  app e scala originali ripristinate. TalkBack/iOS runtime e QA Miuix completa
  restano aperti; nessuna nuova certificazione di Riduci movimento dei controlli nativi.
- Debug installata, release di prova con chiave di sviluppo esistente:
  `/home/chara/Work/Songlass-exports/Songlass-2026-10-20-miuix-search-release.apk`.
  Dettagli: `docs/verification/miuix-search-2026-10-20.md`;
  artefatti `/home/chara/Work/songlass-miuix-search-2026-10-20/`.
  Nessun commit/push.


## Provider aggiuntivo di testi con tempi di parola (2026-10-20)

- AMLL TTML Database integrato **su richiesta Android**, come sopra; import e tag hanno sempre priorità.
  Composizione remota `PreferWordTimedLyricsSource`, matching conservativo condiviso `WordLyricsMatch`.
  Nessuna nuova dipendenza o modifica alla grafica/audio. LRCLIB resta il fallback esistente.
- Compatibilità TTML estesa al marker radice esatto `http://music.apple.com/lyric-ttml-internal` con
  `timing=Word|Line`: secondi senza suffisso, coordinate assolute, traduzioni/romanizzazioni escluse, cori
  temporizzati conservati. TTML standard relativo e vecchio dialetto iTunes restano invariati.
- Limiti: copertura parziale del catalogo, matching volutamente rigido, nessuna garanzia di allineamento
  alla registrazione locale solo dai tag. Vecchi documenti con namespace azzerati nei discendenti e altre
  estensioni restano non supportati. LRCLIB espone anche un contenitore YAML `lyricsfile`: non usato finché
  non esiste un parser approvato/endpoint adatto, niente parser YAML improvvisato o dipendenza aggiunta.
- Evidenze, comandi e limiti aggiornati in `docs/verification/word-lyrics-providers-2026-10-20.md`.


### Verifica dell’opzione AMLL (2026-10-20)

- 409 test core passati (sei nuovi); debug Android, lint (0 errori, 17 avvisi preesistenti) e
  shared iOS compilati. Nessuna nuova dipendenza, commit o push.
- Nell’emulatore verificati la riga Miuix scura, il cambio a spento e la scrittura della scelta
  nelle SharedPreferences. Il riavvio e la matrice grafica dei tre stili non sono stati completati:
  il processo dell’emulatore con `-gpu host` è terminato con SIGSEGV/exit 139, con errori grafici
  nei log. Questo non dimostra un crash dell’app né identifica la causa del crash dell’emulatore.
- Debug finale installata. Preferenze originali ripristinate byte per byte e Songlass avviato.
  L’emulatore è temporaneamente aperto con `-gpu swiftshader -no-snapshot-load -no-snapshot-save`,
  solo per il ripristino: `config.ini` conserva `hw.gpu.mode=host`. Non usarlo per confronti GPU
  con le misure precedenti. Nessun file musicale modificato o playback avviato.
- Evidenze: `/home/chara/Work/songlass-amll-toggle-2026-10-20/` (`task.patch`, log, screenshot
  Miuix scuro, `restoration.json`). Gli APK esportati prima dell’opzione non la contengono.


## Distanza fra azioni e contenuti (2026-10-20)

- `MiuixDetails` ora termina con 16 dp di spazio: la prima riga dei brani evidenziata non
  tocca Play/Casuale. Liquid (18 dp) e Material (16 dp) avevano già il proprio distacco.
- La riga titolo/azioni del player condiviso usa un gap di 8 dp, anche fra Preferito e
  Informazioni; dimensioni e area di tocco dei pulsanti restano invariate nei tre look.
- Android debug/lint e shared iOS compilati. Controllo visivo Miuix scuro su Reise, Reise:
  misurati 48 px (16 dp) sotto i pulsanti e 24 px (8 dp) fra le due icone, densità 3.
  Un brano selezionato e subito messo in pausa per la verifica; preferenze originali
  ripristinate byte per byte. Nessun file musicale modificato. Non rifatta la matrice
  grafica completa Liquid/Material/chiaro né iOS runtime. Emulatore ancora sul renderer
  software temporaneo documentato sopra, nessuna misura di prestazioni.
- Screenshot/diff/log: `/home/chara/Work/songlass-button-spacing-2026-10-20/`.


## Stiramento al bordo in Miuix (2026-10-20)

- Segnalato un grande vuoto tirando molto oltre l’inizio di Home, Libreria e Impostazioni.
  Con il gesto touch y=700→2600, la traslazione Miuix spostava il contenuto di 914 px
  (circa 305 dp, densità 3). Il padding a riposo era corretto.
- Il primo fix sulla sola Home disabilitava l’effetto: superato su chiarimento dell’utente,
  che vuole conservare il leggero stiramento già presente negli altri stili.
- `MiuixLayer` ora conserva la `LocalOverscrollFactory` del contesto esterno al tema nativo,
  come Liquid e Material, invece di ereditare la traslazione Miuix. La Home non ha più
  `overscrollEffect = null`; resta rimosso il modifier esplicito `overScrollVertical`.
  Gli elenchi ereditano un solo effetto standard della piattaforma, senza fisica copiata
  o limiti arbitrari. Indicazione di pressione, vetro, navbar e padding invariati.
- Verifica Android Miuix scuro: stesso gesto forte in Home, Libreria e Impostazioni,
  screenshot a dito premuto con stiramento contenuto e senza il grande vuoto; scroll
  normale e ritorno dalla navigazione funzionanti. La gerarchia UI non misura la
  deformazione grafica dello stretch: non interpretare coordinate identiche come
  assenza dell’effetto. Screenshot prima/dopo conservati.
- Debug Android, lint (0 errori, 17 avvisi preesistenti) e shared iOS compilati; debug
  installata. Preferenze originali invariate byte per byte, nessuna riproduzione o
  modifica ai file musicali. Nessun nuovo test automatico per questa modifica visiva.
  Liquid/Material, modalità chiara e iOS runtime non riprovati in questo controllo.
  Emulatore sul renderer software temporaneo documentato sopra: nessuna misura GPU.
- Artefatti finali: `/home/chara/Work/songlass-page-overscroll-2026-10-20/`
  (`task.patch`, `gradle-platform-stretch.log`, screenshot `before-*`/`after-*`,
  `verification.json`). Il tentativo non installato di disabilitare gli effetti sulle
  altre pagine è stato rimosso. Nessuna nuova dipendenza, commit o push.
- Prova originale Home: `/home/chara/Work/songlass-home-overscroll-2026-10-20/`.
  Per le gerarchie UI usare destinazioni nuove e verificare l’esito del dump; un primo
  dump dopo l’installazione non ha prodotto output ed è stato scartato. Non attribuire
  il problema al bug upstream wheel/click: la prova wheel non lo ha riprodotto.


## Rifinitura delle tre navbar e colori di sistema Material (2026-10-20)

- Liquid: riflessi e bordo della lente più fini, tinta meno coprente e ponte con lo stesso
  blur della capsula. Conservati Cerca separata, ponte, rifrazione, minimizzazione e gesti;
  la ricetta del materiale del mini player resta separata.
- Miuix: pannello meno coprente, luce verticale conservata con `remember`, gradiente/bordo
  della selezione. Nessun nuovo livello di blur; shader e luci/gesti restano disponibili.
- Material: selezione tonale più distinta e coerente; accento, sfondi, card e controlli
  seguono la palette Android e non il brano. `platformMaterialColors` usa risorse native,
  senza rigenerare una palette approssimata dall’accento. Le apparenze chiara/scura
  continuano a seguire la scelta dell’app; fallback viola su iOS.
- Debug/lint e shared iOS compilati; confronti Home dei tre stili in chiaro/scuro.
  Provate due palette, verde e arancio, a processo aperto: l’app cambia senza riavvio,
  con sfondo coincidente al ruolo nativo. Preferenza di tema e colori iniziali ripristinati.
- Fonte e limiti: `docs/verification/navbar-polish-system-colors-2026-10-20.md`;
  artefatti `/home/chara/Work/songlass-navbar-polish-2026-10-20/`.
  Emulatore software, nessuna conclusione GPU/120 Hz o runtime iOS/Android 13.
  I tempi/gesti completi restano da certificare: dump UI intermittenti e fotogrammi intermedi
  nelle sequenze automatizzate; usare le catture `after-*` per il confronto estetico.
  Nessuna nuova dipendenza, modifica ai file musicali, commit o push.


## Rework delle Impostazioni (2026-10-20)

- Panoramica divisa in Personalizzazione, La tua musica e App; otto destinazioni
  (sette dove AMLL non è supportato), righe e icone coerenti con il look.
  Aspetto, Riproduzione, Testi e Accessibilità hanno sottopagine dedicate.
- Aspetto: anteprime radio dei tre stili e della copertina; scelta Sistema/Chiaro/Scuro
  in controllo segmentato. Normalizzazione: etichette brevi Disattivato/Brano/Album.
  Testi grandi o schermi stretti passano a card/righe verticali, con descrizioni complete.
- Agganci GlassLook SettingsPage/PageTitle/PageGroup/Destination/CategoryIcon/PreviewChoice:
  Liquid usa fondo grigio e gruppi bianchi in chiaro, nero/grigio in scuro, toolbar centrata
  con Indietro circolare, icone di colori distinti e righe compatte con valori a destra.
  Intestazioni secondarie e anteprime in un gruppo comune, con selezione sotto l’illustrazione.
  Riferimenti: screenshot iOS 26 di O2/EE e HIG Lists and tables; link nel report. Nessun
  asset/codice Apple copiato. Material e Card/righe native Miuix conservano le proprie ricette. Nessuna dipendenza o chiave persistente nuova.
  Tutti i nove setter e cinque collegamenti esterni precedenti conservati.
- SettingsPane vive in AppState: EQ → Indietro conserva Riproduzione; una nuova
  apertura riparte dalla panoramica. Handler interno disattivo con route esterne,
  player o overlay sopra. Transizioni condivise, Riduci movimento rispettato.
- Debug Android/lint e shared iOS compilati, debug installata. Verificati i nuovi
  percorsi, persistenza di copertina/normalizzazione/AMLL e anteprime al 150%.
- Matrice panoramica/Aspetto dei tre look in chiaro/scuro completata; Liquid nuovamente
  verificato dopo la rifinitura sui riferimenti Apple, anche al 150%.
- Durante gli avvii ripetuti nell’emulatore software è comparso un ANR in Home:
  main attende HardwareRenderer.syncAndDrawFrame, RenderThread attende nel pipe QEMU
  durante glCreateProgram. Nessuna correzione speculativa o riduzione della grafica.
  Catture dei tentativi falliti escluse dai confronti; nessuna nuova misura GPU.
- Preferenze originali ripristinate byte per byte e font 1,0. Nessun file musicale
  modificato, riproduzione avviata, nuova dipendenza, commit o push.
- Dettagli/limiti: `docs/verification/settings-redesign-2026-10-20.md`;
  artefatti `/home/chara/Work/songlass-settings-redesign-2026-10-20/`.
  TalkBack e iOS runtime non provati.


### Rifinitura dedicata Impostazioni Material e Miuix (2026-10-20)

- Material: panoramica in liste segmentate, celle da almeno 72 dp con sottotitolo,
  gap di 2 dp e angoli esterni più ampi; nessuna riga Liquid nel percorso delle
  destinazioni. Intestazioni più discrete nel primario di sistema, ripple e colori
  nativi conservati. Le anteprime usano un indicatore radio con punto, oltre alla tinta.
- Ultima riga Material separata dalla navbar: spazio sopra le sezioni ridotto a 16 dp;
  distanza dei target misurata nel file final-state.json.
- Miuix: Card e BasicComponent nativi, righe compatte senza descrizioni ripetitive,
  icone con colori distinti e valore corrente a destra (sotto su spazio ridotto/font grandi).
  Intestazioni secondarie, anteprime con selezione tenue e RadioButton Miuix nativo.
- Nuovi agganci SettingsDestinationGroup e SettingsSectionTitle in GlassLook; i default
  delegano al form Liquid esistente. Nessuna modifica a valori, default o persistenza.
  Nessuna dipendenza aggiunta: Card/BasicComponent/RadioButton sono in miuix-ui già approvato.
- Riferimenti osservati: schermate Android 16 Material Expressive e Xiaomi HyperOS,
  documentazione ufficiale M3 Lists e Miuix Card/TabRow. Nessun codice o asset copiato.
  Non presentare la reference Xiaomi osservata come HyperOS 4: proviene da Xiaomi 15 Pro.
- Debug/lint e shared iOS compilati; confronti panoramica/Aspetto in chiaro e scuro per
  entrambi. Anteprime impilate al 150% e ritorno EQ → Riproduzione provati in Miuix.
  Preferenze correnti ripristinate byte per byte e scala caratteri iniziale ripristinata;
  debug installata, Impostazioni lasciate visibili nello stile originale.
- Report aggiornato: docs/verification/settings-redesign-2026-10-20.md;
  artefatti /home/chara/Work/songlass-settings-material-miuix-2026-10-20/.
  Emulatore SwiftShader, nessuna misura GPU o nuova prova telefono/iOS/TalkBack.
  Nessun file musicale modificato, riproduzione avviata, commit o push.


## Reference Poweramp e nuova roadmap (2026-10-20)

- Su richiesta dell’utente, studio della build ufficiale Poweramp 1032 nell’emulatore:
  92 schermate distinte (198 catture totali), player, EQ, libreria e impostazioni avanzate.
  Galleria, PNG/XML e analisi locali in `references/poweramp/study-2026-10-20/`;
  in quel momento `references/` era esclusa da Git. La successiva pubblicazione privata autorizzata,
  descritta nella sezione seguente, ha versionato queste reference senza renderle asset distribuibili.
  APK e catture ripetute rimangono negli artefatti in `/home/chara/Work/poweramp-ui-study-2026-10-20/`.
- Analisi testuale nel repository: `docs/research/poweramp-2026-10-20.md`.
  Nessun codice Poweramp copiato o decompilato, nessun asset importato nella UI di Songlass.
  Opzioni osservate, non certificazione di qualità audio, bit-perfect o prestazioni reali.
- `docs/ROADMAP.md` è la nuova roadmap operativa; la precedente è conservata integralmente
  in `docs/ROADMAP-2026-10-20-before-poweramp.md`, con gli stessi collegamenti relativi.
- Ordine proposto: ricerca impostazioni → controlli audio precisi → ripresa per traccia/segnalibri
  → coda temporanea → informazioni audio → opzioni per uscita → libreria/statistiche → release Android.
  La roadmap distingue funzioni esistenti e verifiche aperte. Il campo crossfade personalizzato
  è già nel codice; non ricrearlo. iOS reale rimandato; motore USB/DVC/DSD da decidere separatamente.
- La sola richiesta dello studio autorizzava allora documentazione e conservazione delle reference,
  non l’avvio automatico dei nuovi blocchi; in quell'incremento non furono aggiunte dipendenze né eseguiti commit o push.
  Le autorizzazioni successive per il lavoro corrente sono riportate nella [roadmap](ROADMAP.md);
  non autorizzano cambi di visibilità o distribuzione dei materiali privati.


## Pubblicazione privata e materiale per test (2026-10-20)

- L’utente ha autorizzato commit e push dell’intero stato su `cmdr-chara/Songlass`, privato,
  usando autore/committer GitHub noreply. Questa autorizzazione riguarda il push corrente;
  non rende il repository pubblico né autorizza futuri cambi di visibilità.
- Ha richiesto anche reference e una raccolta musicale utile ai test: `references/` è ora
  versionata, superando le precedenti note di esclusione; consultare `references/README.md`.
- `test-media/` contiene nove brani reali rappresentativi e una fixture karaoke sintetica,
  con LRC, playlist relativa e manifest SHA-256. Audio originale, nessuna ricodifica;
  niente intera raccolta personale da 13 GB, credenziali, preferenze del telefono o cache.
- Musica e reference di terzi sono materiale privato di consultazione/test, non asset dell’app
  o file da distribuire. Per un futuro repository pubblico usare un’esportazione controllata
  che li escluda, conservando la cronologia di sviluppo nel repository privato.

## Ricerca nelle impostazioni (2026-10-20)

- Implementato il blocco 1 della roadmap su richiesta di proseguire: indice locale nel core
  con 19 bersagli stabili, titoli/percorso localizzati e sinonimi italiani/inglesi. Ranking,
  accenti, query a più parole, unità `ms` e disponibilità AMLL sono coperti da test.
- Il risultato apre la pagina proprietaria, scorre al controllo preciso e lo evidenzia per
  2,5 secondi senza attivarlo. Valori letti dallo stato corrente. Nessuna rete, nuovo provider,
  modifica delle preferenze o riproduzione avviata dalla ricerca/rivelazione.
- Query e posizione dei risultati vivono in AppState; Indietro le conserva anche da EQ,
  libreria, Home, backup e informazioni. Le richieste interrotte vengono eliminate per non
  ripetere vecchi scorrimenti. Il percorso normale dell’editor crossfade resta invariato;
  quando aperto da `ms`, Salva/Indietro tornano ai risultati.
- Nuovo hook GlassLook per i risultati: Liquid, Material e Miuix conservano i propri componenti
  e mostrano titolo, breadcrumb e valore senza troncamenti imposti. Riduci movimento applicato
  allo scorrimento, bersagli grandi allineati all’inizio, annuncio semantico localizzato.
- Reference principali: impostazioni e crossfade dello studio Poweramp 1032, note ufficiali
  sulla ricerca e Apple HIG per ricerca/scorrimento. Nessun asset Poweramp usato nell’app.
- Gate finale passato: 420 test core (11 nuovi), lint Android senza errori, compilazione shared
  iOS Arm64 realmente eseguita e APK debug compilato. Lint conserva 17 avvisi in file non modificati.
  Nessuna nuova dipendenza. iOS reale, lettori di schermo e hardware audio non sono certificati
  da questi controlli; dettagli e prove UI nel
  [report](verification/settings-search-2026-10-20.md).
- Tentativo UI su AVD API 34 senza KVM: APK installato e Home mostrata, ma timeout di sistema,
  System UI e PlaybackService di Songlass hanno impedito verifiche attendibili. Ricerca, Indietro,
  evidenziazione e aspetto nei tre temi restano da provare; non dedurre correttezza runtime dalle
  compilazioni. La causa dell’ANR non è stabilita dal log disponibile. Proposta in bozza.
- Prossimo blocco funzionale: rifinitura editor ms e transizioni manuali/automatiche distinte,
  senza ricreare crossfade, EQ, profili per uscita o ReplayGain già esistenti.


## Controlli precisi e transizioni (2026-10-20)

- Proseguito il blocco 2 dopo avere confrontato il codice con `main` `a795b8b` (PR #1 già
  integrata). Non ricreati ricerca, editor numerico, overlap a due voci, EQ o ReplayGain.
  Reference Poweramp 1032, soprattutto schermate crossfade 43-01/43-02; consultate HIG
  campi di testo/fogli. Nessun codice o asset copiato e nessuna dipendenza aggiunta.
- I campi ms sono ora nella pagina Riproduzione, con unità esplicita, Salva/Annulla e preset
  che modificano solo la bozza. Validazione esatta `0` oppure `250–12000`, senza arrotondare.
  Riutilizzate le primitive Liquid Glass, Material Glass e Miuix, senza nuovi rami di tema.
- Ricerca estesa a 20 bersagli. La bozza vive nella sessione fuori dall’elemento lazy;
  Indietro annulla prima di tornare ai risultati, conservando query e scroll. Richieste di
  apertura consumate una volta. Le piattaforme senza supporto escludono i target crossfade
  dalla ricerca e mostrano valori non modificabili con una spiegazione.
- `settings.crossfade_duration_ms` mantiene il comportamento automatico esistente.
  Nuova `settings.manual_crossfade_duration_ms`, default 0 indipendente e senza scritture
  di migrazione; compresa nel backup v1 già esistente. Ripristinare un vecchio backup
  conserva il suo automatico e ripristina manuale disattivato.
- `AudioPlayer.transitionTo` separa i cambi volontari dai load tecnici. Android prepara
  il brano entrante fermo, poi avvia il piano manuale con due sole voci. Lo stato della
  sessione conserva l’intento durante la preparazione, con timeout e cancellazioni.
  Solo manuale non alloca anticipatamente il secondo decoder né aggiunge polling inattivo.
  Il piano in corso resta stabile se cambia l’impostazione; EQ/RG restano per voce.
- Un comando manuale muove già la coda e non emette `AdvancedToNext`. La generazione
  degli eventi scarta fine/avanzamento rimasti nel buffer prima di un load/stop esplicito.
  Sono mantenuti i percorsi automatici gapless e Ripeti uno. L’esito dell’ultimo tentativo
  indica tipo, richiesta, piano applicato o motivo di esclusione, senza inventare misure
  temporali del decoder. Durante la preparazione resta visibile l’esito precedente.
- Valutati e rinviati i fade separati di Play/Pausa/Stop/seek: richiedono ordinamento e
  cancellazione dedicati e prove audio reali; le pause di focus/scollegamento restano immediate.
- Gate integrato passato: 438 test core in 55 suite (18 aggiunti), 0 fallimenti/errori/saltati;
  lint Android con 0 errori e 17 avvisi preesistenti, shared iOS Arm64 realmente compilato
  e APK debug. La revisione audio ha individuato e corretto la ripresa anticipata dopo
  perdita temporanea di focus durante la preparazione; ora richiede Play esplicito.
  Esiti dei probe e limiti runtime nel
  [report del blocco 2](verification/playback-transitions-2026-10-20.md). La verifica UI
  dei nuovi editor nei tre look, accessibilità, ascolto e hardware audio restano distinte
  dalla compilazione. Sull’AVD senza KVM la build finale è installata, ma il probe focus
  non restituisce PASS/FAIL prima dell’ANR di PlaybackService e della chiusura del processo;
  ANR anche di servizi Android. Probe automatico/manuale non eseguiti; nessuna prova audio
  nativa dichiarata superata e causa precisa non dimostrata. iOS mantiene la demo silenziosa;
  compilare shared non convalida iOS runtime.
- Per questa continuazione l’utente autorizza commit e push diretti su `main` privato, con
  autore e committer GitHub noreply dopo controlli e diff. Nessun force-push, riscrittura
  della cronologia o cambio di visibilità. Prossimo blocco funzionale: ripresa per traccia
  e segnalibri; conservare nella roadmap la QA aperta dei blocchi precedenti.

## Contenuti lunghi e segnalibri — blocco 3 (2026-10-21)

- Continuazione da `main` `8a67eff68d972de5bcc5d1411894580f37efef84`: controllati
  `docs/ROADMAP.md`, i report dei blocchi 1–2, il codice di riproduzione/coda/backup
  e le reference Poweramp 1032 della sezione Libreria. Ispirazione funzionale,
  senza codice, asset o modifiche a file audio di terze parti.
- `core/playback/TrackMarkers` mantiene segnalibri e punti di ripresa persistenti nel
  KeyValueStore, con identità di file esplicite e gestione conservativa di MediaStore.
  Soglia configurabile da 1 a 60 minuti (10 min predefiniti); ripresa per traccia
  **disattivata per default** e indipendente dalla ripresa Android dell'ultima raccolta.
  Corrispondenze mancanti/ambigue non aprono né riassociano file a caso.
- Caricamento da una posizione iniziale nel player con `loadAt`/`transitionToAt`:
  le transizioni manuali preparano il decoder entrante già al punto richiesto,
  evitando un seek tardivo che annullerebbe l'overlap. Inizio volontario e fine
  naturale cancellano il punto; l'avanzamento automatico non applica il punto
  della traccia successiva. Checkpoint distanziati, pause e cambi traccia;
  salvataggi non per ogni tick o evento di drag.
- UI nelle primitive preesistenti dei tre look: ±10 secondi contestuali senza
  sostituire precedente/successivo; segnalibri dalla traccia e dalla libreria;
  aggiunta, apertura, rinomina, eliminazione, messaggi per file assenti.
  Risorse IT/EN e nomi accessibili; nessuna dipendenza nuova.
- Backup `.songlass` mantiene la versione del contenitore **v1**: due nuove chiavi
  esplicite (`playback.progress.v1`, `playback.bookmarks.v1`) con decoder versionati
  e validazione, contatori nella preview, riconciliazione prima del commit e
  ricaricamento osservabile durante restore. I backup precedenti restano leggibili.
- I nuovi test coprono indipendenza di due brani dopo ricreazione, checkpoint,
  seek, fine brano, mancanti/reindicizzazione/conflitti, CRUD dei segnalibri,
  round trip e backup precedenti, guasti storage e regressioni di coda.
- **Stato delle verifiche:** in questa sessione solo analisi/revisione dei
  sorgenti remoti e preparazione di test; **non attestati** test Gradle, lint,
  compilazioni Android/iOS, screenshot, riproduzione reale o prove AVD.
  L'AVD senza accelerazione aveva già mostrato ANR nei blocchi 1–2; non è
  stato ritentato. Prima di dichiarare il blocco verificato, eseguire
  `./gradlew -q :core:testAndroidHostTest :androidApp:lintDebug :shared:compileKotlinIosArm64`
  e `:androidApp:assembleDebug`, correggere gli errori e svolgere QA nativa
  nei tre look/chiaro-scuro, testo grande, TalkBack, audio/BT/Auto e backup reale.
  La QA non ancora conclusa dei blocchi 1 e 2 resta **separatamente aperta**.
- Decisioni, compromessi, test progettati e limiti:
  `docs/verification/track-resume-bookmarks-2026-10-21.md`.


## Verifica integrata e continuazione autonoma — 2026-10-21

- Base remota verificata `4640c643`; snapshot locale verificato contro gli SHA blob GitHub.
- Il blocco 3 ora passa il gate completo: 470 test core / 58 suite, 0 failure/error/skipped;
  lint 0 errori / 17 warning, shared iOS Arm64 e APK debug compilati. La vecchia nota
  «test scritti ma non eseguiti» descrive soltanto la prima sessione ed è superata da queste prove.
- `Track.isSameFileAs` protegge metadata/decoder da ID riusati; i marker validano writer e
  reader con gli stessi limiti e notificano revisioni di disponibilità. Stop esterno salva
  dal controller; le azioni bookmark rivalidano l'identità al momento dell'uso.
- `PlaybackTimeline` distingue occorrenze di ascolto da seek espliciti; pause/shuffle non
  creano nuove occorrenze. `onUserTransport` è riservato ai comandi volontari e serve a
  cancellare intenti di ripresa precedenti (integrazione output nel blocco 6).
- In questa fase i blocchi 4–7 erano in lavorazione in checkout isolati, con ownership esclusiva e senza
  nuove dipendenze. Implementazioni e limiti successivi sono descritti nelle rispettive sezioni e nella
  [roadmap corrente](ROADMAP.md). La coda temporanea deve preservare l'ordine originale e consumare
  aggiunte una volta anche con Repeat all. Non attribuire queste aggiunte alla raccolta originale nelle statistiche.
- Sandbox Linux: SDK/AVD installati, nessuna KVM/GPU. Tentativi nativi limitati; non modificare
  qualità grafica per nascondere il limite, non confondere KLIB iOS con esecuzione iPhone.
- Pubblicazione privata su main autorizzata dall'utente, incrementale, autore/committer
  Commander Chara <249489759+cmdr-chara@users.noreply.github.com>, senza force o history rewrite.
  Ogni commit remoto deve essere verificato. Prove e checklist nel report aggiornato del blocco 3.

## Coda temporanea e identità dopo scansione — blocco 4 (2026-10-21)

- `QueueEntry` distingue origine temporanea e disponibilità. `enqueueTemporary` conserva
  la raccolta originale (anche l'ordine non-shuffle), ancora le aggiunte dopo il corrente,
  le consuma una volta e torna alla continuazione. Repeat all non le reinserisce; Repeat one
  resta sul brano attivo. Selezionare la raccolta riancora le aggiunte ancora in attesa.
- Svuota aggiunte conserva quella attiva; ritorno esplicito la interrompe e prosegue nella
  raccolta. Riordino entro la stessa origine, senza spostare l'aggiunta attiva dietro le altre.
  La coda resta stato di sessione: non è aggiunta al backup né garantita dopo process death.
- `TrackAvailability` usa la scansione completa: identità conflittuali non fanno fallback
  al percorso, reindicizzazione solo con corrispondenza unica e metadata compatibili.
  Mantiene slot mancanti visibili, salta quelli indisponibili e rivalida selezioni obsolete.
  Scansioni iniziate prima della revoca permessi non possono ripubblicare disponibilità.
- Prefetch osserva `QueueEntry`, non solo `Track`, e si riarma esplicitamente dopo un
  avanzamento nativo sullo stesso slot. Coperti duplicati, Repeat one e Repeat all singolo.
- `setNext(track, entryId)` e `AdvancedToNext` conservano lo slot consumato anche quando
  rimozione/shuffle/riordino precedono il collector. Token/file/generazione sono catturati
  prima dei callback; la continuazione modificata richiede un vero load, non una nuova
  etichetta sul decoder vecchio. Azioni UI basate su ID rivalidati, non indici di frame passati.
- UI comune: etichette IT/EN, azioni di spostamento/rimozione anche via accessibilità,
  altezza effettiva delle righe per il drag. Tre stili e Riduci movimento preservati.
- Gate integrato passato: 516 test / 62 suite, zero fallimenti/errori/saltati, lint 0 errori
  / 17 warning, shared iOS Arm64 e APK debug. Report `docs/verification/temporary-queue-2026-10-21.md`.
- Tentativo runtime reale del blocco 3: APK installato, ma System UI/processo di sistema
  in ANR e avvio app in timeout/ANR. Due catture diagnostiche ispezionate, nessuna UI Songlass
  utilizzabile; AVD fermato. Non certificare audio, UI o processo; non ridurre il rendering
  per nascondere i limiti della sandbox. La causa dell'ANR dell'app resta da isolare.


### Percorso audio e uscite — 21 ottobre 2026

- Blocchi 5–6: informazioni File → Elaborazione → Uscita nelle primitive condivise;
  formato sorgente distinto da PCM del processore e formato DAC non osservabile.
  `AudioProcessingInfo` pubblica solo configurazioni/cambi curva/reset; niente per-buffer
  o poller UI nuovo. Route selezionata unica condivisa fra EQ e informazioni.
- EQ: curva manuale di riserva visibile, binding attivo/salvato distinto, route
  anonima/multipla su fallback. Persistenza NaN/Infinity/forma errata respinta integralmente.
  ReplayGain resta solo attenuazione, boost/limiter aggiuntivi e head-unit heuristics rinviati.
- Comandi manuali annullano `OutputResume` anche durante una pausa già attiva; clock
  arretrato/overflow non riattivano token. Le prove BT/USB/cavo restano hardware.
- `AudioPlayer.latestAdvance` conserva l'identità del join nativo prima dello stato
  entrante; seriale monotono idempotente. Il controller riconcilia prima di comandi,
  mutazioni coda e checkpoint. Seek invalida fini vecchie; fallback mantiene la pausa.
  Media3 pubblica handover coerenti e non sovrascrive successivi comandi rientranti.
- Offset di segnalibri considerato nel limite crossfade; preparazione manuale standby
  non cancellata dal proprio seek iniziale; offset richiesto durante tag edit conservato.
- Gate completo + APK sul diff integrato: **553 test / 66 suite**, 0 fallimenti/errori/saltati;
  lint 0 errori / 17 warning, shared iOS Arm64 compilato. Report:
  `docs/verification/audio-path-output-2026-10-21.md`. Nessuna prova UI/hardware nuova,
  nessuna dipendenza aggiunta. API target 36 già presente, nessun aggiornamento SDK qui.

### Libreria e statistiche — blocco 7 (21 ottobre 2026)

- Categorie album artist, anno e compositore da tag effettivi, indicizzate una volta per snapshot;
  stessa identità in ricerca, Home, fissati, history e browse Android. Dati mancanti espliciti.
- Salto alfabetico da 50 elementi, selettore accessibile e invalidazione al cambio di pagina/scan;
  preferenza album lista/griglia. Nuove opzioni in backup e ricerca impostazioni (24 destinazioni).
- `PlayCounter` conta progresso osservato Ready+playing, limitato al clock monotono; una volta
  per occorrenza, con token separato per i seek. Regola fissata all'inizio: 30 s/metà, metà o 90%;
  durata ignota 30 s. Non riscrivere né reinterpretare i conteggi e le date storiche.
- Playlist uniche con inserimento inizio/fine e risultato esplicito, mancanti distinti dai filtri,
  pulizia solo dopo scansione completa e conferma dell'insieme preciso ancora mancante.
  Riordino conserva i riferimenti nascosti, testo grande e azioni accessibili Su/Giù.
- `TrackIdentityRegistry` Android conserva tombstone e namespace duraturo prima di pubblicare
  i nuovi ID applicativi; niente fallback numero→URI in ArtworkProvider. Fonti non registrate
  mantengono matching conservativo. iOS necessita store duraturo prima di attivare il registro.
- Errori di scan recuperabili con Riprova e snapshot precedente conservato. Export/preview
  rifiutano scansioni incomplete/obsolete; restore rivalida l'intero piano approvato sotto lock
  e richiede una nuova conferma quando cambia. Fallimento/cancellazione invalidano nuovi avvii,
  marker e prefetch; la raccolta visualizzata e il decoder già aperto restano conservati.
- Marker: codec v1 compatibile, v2 con Legacy/Canonical/Unresolved. Migrazione locale atomica;
  restore verificato lega il target nella stessa transazione. Progressi convergenti conservati
  indisponibili senza scelta/merge; preview mostra i conteggi non collegabili. Il dettaglio
  conserva i marker del file mancante; firme inerti non diventano selezioni riproducibili.
- Gate finale passato: **648 test / 78 suite**, zero fallimenti/errori/skipped, lint 0 errori
  / 17 warning, shared iOS Arm64 e APK debug. Quattro test del vecchio contatore sostituiti
  da otto sul progresso realmente ascoltato; nessun test ignorato. Misure JVM e limiti:
  `docs/verification/library-options-2026-10-21.md`; nessuna prova UI/hardware aggiuntiva.
- Al completamento del blocco 7 restava obbligatorio l'audit successivo al blocco 8: i candidati osservati
  comprendevano testi importati legati a URI e allocazioni di indicizzazione/history. Le correzioni sono
  documentate nei report [testi](verification/imported-lyrics-identity-2026-10-21.md) e
  [history/facet](verification/history-library-performance-2026-10-21.md), con i rispettivi limiti.

### Consolidamento Android — blocco 8 (21 ottobre 2026)

- Integrazione verificata automaticamente: versione installata e licenze locali in Informazioni, errori/Riprova
  e testo selezionabile. Notice delle dipendenze risolte verificati contro gli upstream;
  nessuna nuova dipendenza. iOS offre solo i documenti realmente inclusi nella piattaforma.
- Android disabilita backup automatico e include esclusioni cloud/D2D/legacy per tutti i
  domini privati; non cancellare copie storiche o confondere questa policy con backup manuale.
  `docs/PRIVACY.md` e `docs/STORE-LISTING.md` restano bozze private: titolare, contatto,
  URL pubblico, firma/account store e QA reale ancora necessari.
- Tag editor: `TagEditSnapshot` contiene una prova opaca del file letto, verificata prima
  di staging e commit. Journal v2 usa identità del descrittore/MediaStore, UUID locale
  escluso dal backup e SHA-256 completi; casi ambigui conservano copie senza riscrivere audio.
- Salvataggio e rollback escludono ogni decoder per URI. La barriera controller riconcilia
  un avanzamento nativo e salva il punto; pausa/seek/Stop/nuova scelta durante IO prevalgono.
  Un errore non riapre automaticamente il file. `onFileWriteFailure()` su Main invalida
  disponibilità e scansioni già iniziate, poi richiede una scansione process-scoped fresca.
- Recupero globale accessibile da Informazioni anche senza libreria: esportazione ZIP con
  lettura di verifica, poi chiusura esplicita che conserva le copie in no-backup. Nessuna
  cancellazione implicita degli originali e nessuna promessa di riparazione di file ambigui.
- Prefetch ricalcolato sullo stato corrente e deduplicato; disarmo sincrono al refresh della
  disponibilità e Stop a fine brano. Advance tardivi richiedono entry disponibili. Riarmo
  forzato della stessa entry conservato per Repeat one/all. Notifica SourceChanged già dovuta
  termina anche se il form viene chiuso, poi ripropaga l'eventuale cancellazione.
- Gate finale pulito non incrementale passato: **675 test / 84 suite**, zero fallimenti/errori/
  skipped, lint **0 errori / 16 warning**, shared iOS Arm64, APK debug/release e AAB. Risolti
  intermedi Kotlin/D8 incoerenti eliminando solo gli output generati, senza modificare test
  o dipendenze. Probe JVM del vero AppGraph: **16/16**, inclusa regressione riprodotta e corretta.
- Artifact release e APK di verifica derivato dall'AAB: 14 notice esatti, 27 esclusioni
  compilate, nessun contenuto privato/debug e allineamento statico ELF64/ZIP 16 KiB verificati.
  Nessuna firma di produzione o pubblicazione store. Prove UI/native, processo/SAF e decoder
  non sono sostituite da questi controlli. La fase distinta di audit è stata avviata dopo questa milestone;
  stato e incrementi nel [report complessivo](verification/product-audit-2026-10-21.md).

### Audit complessivo — seconda fase avviata (21 ottobre 2026)

- Dopo il blocco 8 remoto `042d103a` è stato avviato il ciclo distinto di audit/fix/regressione.
  Inventario e stato: `docs/verification/product-audit-2026-10-21.md`.
- Non riabilitare letture di immagini/testi a partire da sole URI o snapshot di libreria
  conservati dopo un errore. Prima/dopo IO verificare identità e disponibilità correnti;
  risultati asincroni vecchi non devono sovrascrivere quelli di un'altra traccia.
- Conservare testi legacy non collegabili e chiedere un ricollegamento esplicito. M3U ambiguo
  non deve scegliere arbitrariamente; import/export devono distinguere file mancanti e filtrati.
- Misurare history/facet con lo stesso harness e dataset; mantenere date, conteggi, formato
  backup e qualità grafica/audio. Nessuna promessa di frame time nativo da misure JVM.
- L'AVD resta fermo dopo il tentativo documentato: niente nuovi loop di riavvio. Mantenere
  distinta la checklist UI/processo/SAF/audio/hardware non verificabile in questo ambiente.

- Primo incremento AUDIT2: history salva un batch prima di pubblicare lo stato; Android apply
  unico, iOS lock fra istanze, fallback rollback. Formato storico invariato. Test 680 core
  +36 design system, lint 0/17, shared iOS e debug passati. Misure e limiti nel report
  `docs/verification/history-library-performance-2026-10-21.md`; niente claim di velocità UI.
- Secondo incremento AUDIT2: chiavi artwork canoniche, permessi di lettura legati a scansioni
  complete e revisioni per il retry; cache positiva verificata mantenibile senza nuova IO.
  Widget pubblicato da una sola corsia e basato su isPlaying; tap accessibile sulla cover
  quadrata espande il player. L'inizio della scansione invalida sincronicamente nuovi avvii,
  marker e prefetch, conservando raccolta visibile/decoder aperto. Migrazione marker persistita
  prima dei titoli, disponibilità riaperta soltanto dopo indice completo; observer artwork
  notificati dopo readiness. Gate **691 core +36 design system**, lint 0/17, iOS/debug;
  **19/19 probe AppGraph**. Report `docs/verification/artwork-widget-audit-2026-10-21.md`.
  Prove native/widget/Auto e sei combinazioni look/aspetto restano aperte.
- Terzo incremento AUDIT2: import M3U limitato e rigoroso, abbinamenti univoci con controllo
  dei fatti noti/durata, revisione esplicita degli esclusi; URI file locali decodificati una
  sola volta. Import/export manuali usano la scansione completa e rivalidano permessi,
  snapshot e ripristino. Omissioni esplicite, nessuna pulizia automatica della playlist.
  Persistenza UserPlaylists in un batch prima della pubblicazione; formato invariato.
  Gate **713 core +36 design system**, lint 0/17, iOS/debug. Report
  `docs/verification/playlist-import-audit-2026-10-21.md`; il follow-up dell'export smart è stato integrato
  nel quinto incremento, descritto nel [report dei flussi libreria](verification/library-flows-audit-2026-10-21.md).

- Quarto incremento AUDIT2: slot coda univoci per tutta la vita del controller; callback
  obsolete innocue. Repeat/shuffle esterni appartengono al core; mutazioni del solo decoder
  non esposte. Posizione iniziale applicata alla selezione accettata, resumption descritta
  dal core, tap cuffia tardivi scartati dopo nuovi intenti. Scan cold-start condivisa e di
  processo; cancellare un browser non cancella gli altri. Non coalescere i retry espliciti
  SourceChanged, che devono accodare una scansione fresca. Prefetch consumato invalidato
  prima degli observer; regressione Repeat One riprodotta/corretta. Gate **724 core +36
  design system**, lint 0/17, iOS/debug; **21/21 AppGraph**. Report
  `docs/verification/external-controls-audit-2026-10-21.md`. Probe Android compilato, non eseguito.

- Quinto incremento AUDIT2: SmartPlaylists in batch/snapshot, pagine mancanti con Indietro,
  export smart attraverso la stessa revisione delle omissioni delle manuali. Confrontare la
  membership per contenuto, non con === su rememberUpdatedState strutturale. La bozza smart
  salva baseline+campi insieme e rifiuta un record cambiato/rimosso dal restore; ricaricare
  solo con azione esplicita. Statistiche aggiornate a periodo/resume/mezzanotte, niente polling.
  MusicLibrary riusa un indice ID per tutte le playlist; misure e tradeoff documentati.
  Gate **741 core +36 design system**, lint 0/17, iOS/debug. Report
  `docs/verification/library-flows-audit-2026-10-21.md`; UI/processo/SAF restano aperti.

- Sesto incremento AUDIT2: testi nuovi in `lyrics.saved.v1.*`, originali preservati e resolver
  canonico da scansione completa; legacy `lyrics.import.*` inattivo e recuperabile con conferma.
  Host picker incondizionato, stato limitato/URI/token salvati; grant con proprietari e cleanup
  serializzato, senza revocare grant esterni. Restore e import condividono il mutex; risultati
  vecchi sono rivalidati. Gate **793 core +36 design system**, lint 0/17, iOS/debug, **23/23
  AppGraph**. Report `docs/verification/imported-lyrics-identity-2026-10-21.md`.
  Gli output Gradle sono ora in `/tmp` tramite init script locale per evitare temporanei rsync
  negli artifact D8; nessuna modifica di dipendenze o test. UI/picker/processo restano aperti.

- Settimo incremento AUDIT2: M3U accetta EXTINF decimali con tolleranza coerente alla precisione;
  export UI manuale/smart usa percorsi assoluti osservati da MediaStore DATA, senza inventare
  storage root o base del documento SAF. Unknown/unsafe restano omissioni da confermare.
  Ogni export ha registrazione UUID e payload one-shot; una callback vecchia non usa dati nuovi.
  Ricreazione interrotta richiede retry esplicito. Gate **812 core +36 design system**, lint 0/17,
  iOS/debug. Report `docs/verification/playlist-interoperability-follow-up-2026-10-21.md`;
  altre app, volumi reali, picker e process death restano prove native aperte.

- Ottavo incremento AUDIT2: mini player nei tre stili con altezza minima e geometria misurata;
  Liquid minimizzato solo con metriche sp verificate che entrano (Miuix lascia lineHeight
  non specificato e non minimizza). Widget misurati dagli XML reali, target >=48dp, cache
  per stile/configurazione/etichette e initialLayout compatto. Home vuota ha Personalizza;
  artista secondario chiude il player. Cerca consuma il focus una volta a livello screen;
  segnalibri ricontrollano destinazione live dopo scroll/frame. Gate **812 core +36 design
  system**, lint 0/19 (due campioni di misura non mostrati), iOS/debug; probe widget216 compilato
  non eseguito. Report `docs/verification/ui-accessibility-audit-2026-10-21.md`. Nessuna prova
  visiva o certificazione della matrice look/aspetto è sostituita da questi risultati.

- Nono incremento AUDIT2: parser AutoEQ sequenziale e limitato, preparazione su worker e review
  esplicita della destinazione; conferma rifiuta revisioni obsolete anche A→B→A. Salvataggio in
  un batch prima dello stato, senza cambiare bande/fallback/altre uscite. Gate **836 core +36
  design system**, lint 0/19, iOS/debug; 24 nuovi test e replay del medesimo harness JVM eseguiti.
  APK con 23 DEX consecutivi, classi richieste e firma verificati. Report
  `docs/verification/equalizer-import-2026-10-21.md`; dialoghi, SAF e audio reali ancora aperti.

- Decimo incremento AUDIT2: export backup con UUID e archivio one-shot per richiesta;
  `DocumentExportRequest` condiviso con M3U sostituisce il nome specifico precedente.
  Disposal invalida solo payload non acquisiti; una scrittura accettata termina su IO e
  notifica soltanto il proprio owner attivo. Stato salvato solo token, recovery esplicito;
  nessuna garanzia contro process death. Quattro test trasferiti senza cambiare asserzioni.
  Gate **836 core +36 design system**, lint 0/19, iOS/debug e integrità APK passati. Report
  `docs/verification/backup-picker-audit-2026-10-21.md`; registry/SAF nativi restano aperti.

- Undicesimo incremento AUDIT2: restore chiude le mutazioni gestite su Main prima di sospendere,
  invalida ticket anche se fallisce, prepara su store in memoria e pubblica dati già decodificati
  dopo un solo replace reale. Chiavi unmanaged e route audio restano aggiornabili; pausa consentita.
  Preview cambiata respinta prima dello snapshot; non confondere errori successivi al commit con
  rollback. Dialogo radice non distrugge host lyrics/backup. Gate **850 core +36 design system**,
  lint 0/19, iOS/debug; **29/29 AppGraph**, sei nuove gare/failure con barriere controllate.
  Report `docs/verification/restore-mutation-audit-2026-10-21.md`; niente garanzie filesystem,
  process death o runtime dei tre stili dalle sole prove JVM.

- Dodicesimo incremento AUDIT2: entrambe le voci del crossfade vengono messe in pausa prima
  del trasferimento focus dopo una suppression; Stop/Play remoto conserva coda e checkpoint.
  Le richieste asincrone registrano una revisione prima della scansione; continuazioni Media3
  della sola resumption sono conferme, senza consumare il Play volontario successivo.
  Una voce conservata indisponibile è rifiutata prima di toccare il decoder. Gate **862 core
  +36 design system**, lint 0/19, iOS/debug e integrità APK passati; 12 nuovi test core.
  Report `docs/verification/audio-overlap-stop-follow-up-2026-10-21.md`; probe Android compilati,
  non eseguiti. Focus, controlli esterni, ascolto e hardware restano verifiche aperte.

- Tredicesimo incremento AUDIT2: recupero permessi dopo rifiuti ripetuti con Riprova/Impostazioni/
  Annulla espliciti, cronologia richiesta separata dal backup e nessun flag di rifiuto permanente.
  La voce condivide scansione completa e revisione degli intenti, annulla query precedenti e non
  riesegue l'intent iniziale dopo vera ricreazione. Quattro test policy passati; gate **866 core
  +36 design system**, lint 0/19, iOS/debug e integrità APK. Report
  `docs/verification/permission-voice-audit-2026-10-21.md`; dialoghi sistema, assistant e
  Activity/process recreation non eseguiti nell'ambiente corrente.

- Quattordicesimo incremento AUDIT2: preferenze Home ed EQ preparate in un solo batch ordinario
  con rimozioni; Android una apply, fallback con rollback esistente e stato pubblicato solo dopo
  accettazione. Applicazione/eliminazione AutoEQ e binding non lasciano selezioni parziali nei
  guasti one-shot; attivazione+banda/preset è un unico gesto persistente. Fallback manuale
  selezionato in memoria, errori locali recuperabili IT/EN. **879 core +36 design system**,
  lint 0/19, iOS/debug e integrità APK; 13 test causali nuovi. Report
  `docs/verification/ordinary-persistence-audit-2026-10-21.md`; apply non è una barriera di
  durabilità, lock iOS non è una transazione su disco; UI e process death restano aperti.


## Focus di sessione configurabile (2026-10-22)

- Incremento 5: una richiesta Android per entrambe le voci sostituisce la gestione Media3
  per decoder, per avere ducking 10/20/50% o pausa e riprese generica/chiamata indipendenti.
  Policy in core; nessuna dipendenza o permesso nuovo. Gli overlap interrotti continuano
  a richiedere Play esplicito. Curve, ReplayGain, volume utente e fade restano separati.
- Chiamate/VoIP riconosciute dalle modalità AudioManager, senza dati telefonici. Se il
  firmware non le segnala resta la policy focus generica: prova reale sospesa dall'utente.
  Gate Android 1026 core +36 design system e otto probe POCO passati; iOS non ricompilato.
  Dettagli e limiti: [verifica focus](verification/audio-focus-2026-10-22.md).


## Ripresa separata e filtro Bluetooth (2026-10-22)

- Incremento 6: preferenze cavo e Bluetooth indipendenti, con fallback individuale alla
  vecchia `settings.resume_on_reconnect`. Nessuna scrittura di migrazione all'avvio;
  il reset Riproduzione rimuove anche la chiave storica. Restano pausa da scollegamento,
  scadenza di un'ora, consumo singolo e annullamento tramite intento volontario.
- Il filtro opzionale 1/2/3/5/10/20 s usa elapsedRealtime per includere lo standby;
  i timestamp KeyEvent in uptime vengono stimati per età. Enumerazione iniziale e
  callback duplicati non aprono finestre. Revisione della connessione per gesti e richieste
  asincrone; disattivato, il filtro lascia passare anche quelli già in attesa.
- Filtrati i tasti di trasporto e i controller Bluetooth Android noti; player, controller
  dell'app e widget restano utilizzabili. I KeyEvent non identificano sempre la sorgente:
  nella finestra vengono filtrati anche i tasti cablati. Package di firmware diversi
  richiedono prove specifiche; nessuna pretesa universale AVRCP.
- Gate Android 1051 core +36 design system e dieci casi probe POCO passati (nove feature,
  uno comandi esterni). Sono prove sintetiche distinte dalla verifica fisica Bluetooth,
  interrotta su richiesta dell’utente; cavo USB non disponibile. iOS non ricompilato. Evidenze e stato hardware:
  [verifica cuffie](verification/headphone-controls-2026-10-22.md).
