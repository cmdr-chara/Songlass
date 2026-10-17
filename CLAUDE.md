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
  Limiti attuali: niente gapless (un brano alla volta).
- Emulatore: AVD `songlass_api37` in `~/.config/.android/avd` (percorso XDG, serve `ANDROID_AVD_HOME`).
  Avviarlo con la GPU del PC (Intel Iris Xe): `ANDROID_AVD_HOME=$HOME/.config/.android/avd
  ~/Android/Sdk/emulator/emulator -avd songlass_api37 -gpu host`. L'avviso "Your GPU cannot be used" è
  infondato (il renderer risulta Mesa Iris Xe). **Non usare `swiftshader_indirect`**: con gli shader del
  vetro l'app va in ANR all'avvio. Misura del 2026-10-17 (release, griglia album): avvio 2,1 s,
  frame mediano 16 ms, 99° percentile 21 ms.
- Prova sull'emulatore: file generati con ffmpeg in `/sdcard/Music/SonglassTest`, scansione con
  `adb shell content call --uri content://media --method scan_volume --arg external_primary`.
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
