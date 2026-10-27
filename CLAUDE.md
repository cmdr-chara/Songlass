# Songlass

Music player locale per **Android e iOS** (Kotlin Multiplatform + Compose Multiplatform) con **tre interfacce
completamente diverse**, tutte con carattere «vetro», scelte in Impostazioni → Aspetto:
**Liquid Glass** (Apple, predefinito) · **Material Glass** (Material 3 Expressive / Pixel, colori del telefono) · **Miuix** (HyperOS).
Nome di lavoro, **non verificato legalmente** (marchi, store, dominio): vedi `docs/research/name-2026-10-19.md`.

Questo file è la sintesi operativa. Il «perché» di ogni scelta, con date, misure e verifiche, sta in
**[docs/PROJECT-HISTORY.md](docs/PROJECT-HISTORY.md)** (ex CLAUDE.md completo): cercarvi prima di cambiare una decisione.
Roadmap: [docs/ROADMAP.md](docs/ROADMAP.md). Verifiche: `docs/verification/`. Reference private: `references/README.md`.

## Stato (27 ottobre 2026)

- **Integrazione UI + Poweramp:** il commit `576b14c` conserva i 34 file che erano rimasti non committati
  nel worktree UI; `8cde506` li unisce alla storia di DeepSeek fino a `c3b4064`, mantenendo entrambe le serie.
  Checkout principale: `/home/chara/Songlass`, branch `main`; il worktree `songlass-liquid-review` conserva
  la sola linea UI e non descrive le nuove feature. Gate integrato: 1229 test core + 40 design system,
  zero fallimenti/errori/skipped, APK debug compilato e lint 0 errori / 18 avvisi. La forza del blur è collegata
  anche al renderer unificato Liquid; Default conserva i raggi UI provati prima dell'integrazione.
  Release ottimizzata `ec0a81b` compilata, installata sul POCO senza cancellare dati e avviata; hash
  installato verificato. Questo controllo non copre la resa visiva, le nuove feature o l’ascolto.
  [Recupero e verifiche](docs/verification/ui-poweramp-integration-2026-10-27.md).

- **Sequenza Poweramp completata:** le sei funzioni rimaste sono implementate con logica in `core`, test, UI nei
  tre stili e doc dedicate: #7 valutazione a 5 stelle e cambio categoria dal player, #8 override di ripresa per
  cartella/playlist, #9 ricerca e download copertine (iTunes, opt-in spento per default), #10 notifica e schermata
  di blocco (content intent, icona di stato, sottotitolo artista · album), #11 scala del testo e intensità dello
  sfondo sfocato, #12 scrobbling Last.fm nativo con chiavi API fornite dall’utente e coda persistente.
  Gate Android offline: **1229 test core / 152 suite** e **40 design system / 5 suite**, zero fallimenti,
  lint **0 errori / 18 avvisi**, APK debug compilato. Nessuna nuova dipendenza oltre a Ktor e
  kotlinx-serialization-json approvate. **Nessuna prova nativa delle sei nuove funzioni:** l’emulatore senza KVM/GPU di questo ambiente
  (primo avvio e riavvii) ha perso `system_server`, il servizio pacchetti e lo storage FUSE, quindi niente
  screenshot, notifica o ascolto sono dichiarati come prova. Restano aperti: chiamata reale a Last.fm (serve
  chiave/account), richiesta reale di copertine, approvazione visiva e TalkBack delle nuove pagine, runtime iOS
  (le due funzioni di rete sono nascoste perché `platformHttpTransport()` è null). Nessun push. Dettagli e limiti
  in [ROADMAP](docs/ROADMAP.md) e nei report di verifica per funzione (`docs/verification/*2026-10-27.md`).

- **Comandi Libreria compatti (27 ottobre):** Playlist mostra Nuova/Smart/Importa, distribuiti a larghezza
  uguale su tutta la riga in Material/Miuix (Liquid lo faceva già), con nomi completi
  nell'albero accessibile; anche Cartelle distribuisce le opzioni a larghezza uguale su tutta la riga.
  Niente scorrimento laterale per i comandi;
  ritorno a capo con spazio ridotto. La prima variante con etichette lunghe è stata respinta perché ingombrante.
  Release finale installata e osservata sul POCO in Material italiano scuro: tre azioni in una riga, bersagli
  da 48 dp. Successiva release a larghezza completa installata, con hash verificato e tre comandi
  sulla stessa riga nell'albero UI; controllo visivo definitivo da completare. Build/lint passati;
  resa finale Liquid/Miuix, testo ingrandito e TalkBack da verificare.
  [Dettagli](docs/verification/library-actions-wrap-2026-10-27.md).
  Successiva estensione Cartelle: release installata con hash verificato; riga completa osservata
  in Liquid italiano scuro sul POCO. Material/Miuix compilati, da ricontrollare visivamente.

- **Correzione della finitura lucida (27 ottobre):** il confronto sul telefono e il riscontro dell'utente hanno
  respinto le sfumature/bordi in rilievo su card e pulsanti. Rimossi in Material e Liquid; mantenute animazione
  di Indietro e correzione cache. Testata raccolte Material più compatta: titolo ridotto, azioni da almeno 48 dp,
  pin spostato prima di impilare i pulsanti. Italiano provato su AVD a 100/150/200%; release installata e osservata
  sul POCO nello stesso album. Confronto breve scorrimento: p50 6 ms/p95 7 ms prima e dopo, senza conclusioni generali.
  [Dettagli](docs/verification/content-glass-regression-2026-10-27.md).

- **Material Glass più presente (27 ottobre):** barra più trasparente e rifrangente; riflesso della bolla attenuato
  dopo il rifiuto delle finiture in rilievo. Confronto mirato su AVD in chiaro/scuro,
  trascinamento e fallback opaco; release firmata per sviluppo installata in background sul POCO. Fluidità e
  contrasto su copertine/palette reali e runtime iOS da verificare. [Evidenze](docs/verification/material-glass-depth-2026-10-27.md).

- **Copertine tornando da Cerca:** Android conserva una miniatura delle copertine grandi in una cache separata,
  mentre recupera l'immagine completa. Su POCO, sei cambi rapidi Home–Cerca: il segnaposto verde sulla prima
  card Home è presente prima e non rilevato dopo; primo caricamento di Cerca ancora visibile. Release firmata
  per sviluppo installata, test host design system passati. [Prova e limiti](docs/verification/artwork-tab-cache-2026-10-26.md).

- **Pressione navbar Material:** bolla solo su rilascio o trascinamento e niente evidenziazione di pressione duplicata;
  annullamento corretto. Gesti mirati verificati su AVD, release di prova installata sul POCO; tastiera/TalkBack,
  RTL, gesti fisici e iOS ancora da verificare. [Evidenze](docs/verification/material-nav-press-2026-10-26.md).

- **Accenti Liquid in Material Glass:** navbar più traslucida, bolla primaria con bordi tonali; mini-player e fallback
  di trasparenza restano protetti. Confronto chiaro/scuro e gesti su AVD; release di prova installata e vista sul POCO.
  Performance sul telefono, altre palette e runtime iOS restano aperti. [Evidenze](docs/verification/material-liquid-accent-2026-10-26.md).

- **Contorno navbar Liquid Android:** rimosso l'alone esterno, aggiunto un bordo delicato per mantenere la separazione
  su chiaro e scuro. Release di prova firmata con la chiave di sviluppo installata sul POCO; confronto visivo chiaro
  e trascinamento su AVD, controllo scuro sul telefono. Prestazioni e iOS non certificati.
  [Evidenze](docs/verification/liquid-contour-2026-10-26.md).

- **Rifinitura materiale Liquid:** ispirazione dal kit privato; piccolo aumento della base fumé scura e
  blur Android unico da 8 a 6,5 dp. Build/lint e confronto mirato sul POCO; variante chiara provata in AVD.
  Tempi sul telefono variabili, nessuna equivalenza di performance dimostrata; bug intermittente della linea
  non diagnosticato. [Evidenze](docs/verification/liquid-material-kit-2026-10-26.md).

- **Navbar Liquid:** su `review/platform-ui-20261026`, etichette disegnate intere sopra il vetro e
  rifrazione delle icone attenuata sul bordo, ispirandosi alla separazione foreground/materiale del kit privato.
  Build/lint Android passati e gesti provati su AVD in chiaro/scuro e con movimento/trasparenza ridotti;
  prestazioni fisiche, contrasto su copertine reali e runtime iOS aperti. [Report](docs/verification/liquid-foreground-2026-10-26.md).

- **Candidato UI 98f2155 in revisione:** tre stili acquisiti in Home, player e Aspetto, chiaro/scuro,
  con media sintetici in AVD isolato. Prova Liquid di pressione e trascinamento completata dopo il fix
  dello script. Rimangono problemi visivi osservati e verifiche su baseline, accessibilità, prestazioni e iOS;
  nessuna fusione o push. [Evidenze e limiti](docs/verification/platform-review-2026-10-26.md).

- **Welcome, navigazione bidirezionale:** Indietro visibile accanto all’azione primaria nelle pagine successive
  alla scelta stile, con primitive proprie dei tre temi; ritorno di sistema coerente e «Non ora» distinto.
  Accesso già concesso: la pagina rivisitata mostra Continua. Gate Android passato, APK debug installato,
  percorsi avanti/indietro provati nei tre stili sull’AVD; iOS e accessibilità estesa aperti.
  [Prove e limiti](docs/verification/welcome-navigation-2026-10-26.md). Nessuna nuova dipendenza o push.

- **Audit frontend, candidato locale compilato:** rivisti tre temi, UI condivisa e widget sulla base
  `85266305abe8605e6c31bf183499579ba99d6cec`. Conservate le dodici correzioni del primo audit. Implementati anche
  Welcome adattivo con snapshot delle cover in uscita, segmenti Liquid misurati, feedback delle tile, categorie
  vuote con recupero, Play/Shuffle adattivo, cancellazione verticale Miuix e foreground premuto/focus dei widget.
  Reference desktop valutata con limiti espliciti, senza importarne codice/asset o cambiare i coefficienti ottici.
  Gate Android del codice `44f05c55` passato: report di 1060 test core e 36 design system senza fallimenti,
  lint 0 errori/18 avvisi invariati e APK debug verificato anche nei byte delle risorse. Ultimo gate con output
  androidApp rigenerati, 52 task eseguiti/149 aggiornati e risultati test riutilizzati. Nessuna nuova dipendenza o push.
  Due tentativi nell'emulatore senza KVM non hanno prodotto una UI stabile. Il secondo è stato fermato per ANR
  di quattro servizi Android prima dell'avvio di Songlass. Verifica visiva, launcher, gesti e runtime iOS restano aperti.
  [Primo audit](docs/verification/frontend-source-audit-2026-10-25.md) e
  [seguito, build e limiti nativi](docs/verification/frontend-native-followup-2026-10-25.md).

- **IPA iOS:** prima app Release iPhone arm64 compilata con Xcode 26.6 su GitHub Actions, scaricata e verificata.
  File unsigned da firmare per sideload: `/home/chara/Work/songlass-ipa-2026-10-25/Songlass-unsigned.ipa`.
  Workflow e script integrati in `main` su richiesta dell’utente; branch CI conservato e repo privata. Nessuna prova iPhone;
  libreria/player iOS ancora demo muta. [Build, hash e limiti](docs/build-ios-ipa.md).

- **Icone app:** implementate sei scelte (Automatica, Liquid Glass, Material Glass, Miuix, Viola, Notte) e otto asset concreti,
  con un solo glifo cuore/dieci barre. Automatica segue stile e aspetto dell’app, incluso Sistema; Viola resta il predefinito
  compatibile con i dati esistenti. Generazione deterministica, 1060 test core, build/lint Android e shared iOS Arm64 passati;
  cambio automatico verificato su emulator-5556 e originali ripristinati. Asset iOS compilati nella successiva IPA; runtime aperto.
  Android: Liquid/Material/Miuix seguono la palette del telefono con finiture proprie; anteprima dal medesimo drawable
  del launcher, memorizzata per configurazione/palette/densità. Viola/Notte restano fisse. Due palette e chiaro/scuro
  controllati nell’emulatore; gate Android e shared iOS Arm64 passati. iOS conserva PNG inclusi e tinta Home di sistema.
  [Implementazione, prove e limiti](docs/verification/app-icon-variants-2026-10-25.md).

La matrice estesa è stata fermata per contenere i tempi dopo il riscontro dell’utente. Le modifiche implementate e le prove residue restano distinte.

- Rivisti i sei profili normali e le sei ricatture dei pannelli/contrasti. Miuix conserva il grigio dell’app, RGB 16/16/17; Material rende scorrevole la riga azioni con Importa M3U.
- **Verifica finale mirata superata:** titolo Miuix compatto centrato, ritorno al titolo grande e ricerca con focus/IME al 150%, in chiaro/scuro; apertura M3U Material e dettagli sintetici leggibili nei due aspetti. Nessuna importazione o ripristino confermati.
- Gate Android debug/release e shared iOS Arm64 riuscito; lint 0 errori / 18 avvisi. Debug finale `307b7cc…` installato e avviato su `emulator-5556`; release `137300…` firmata Debug solo per QA. Artefatti ispezionati, cinque fingerprint grafici e Playback identici alla base.
- Preferenze originali ripristinate con verifica esatta dei byte prima dell’avvio; font 1.0, locale originale `[]`, IME 0 e display originale verificati. MainActivity lasciata visibile. Commit locali noreply, nessun push.
- **Aperti:** completamento font150 (136/138 acquisizioni; alias Welcome/alcuni footer e review Material scuro incompleti), Square e confronto release accoppiato. Il driver Square usava una descrizione assente della maniglia; staging diretto Coda/Testi da rivalutare col percorso reale Artwork → tab. Nessuna certificazione Square o FPS. Hardware audio, TalkBack e runtime iOS restano aperti.

- Audit e misure: [report](docs/verification/ui-performance-audit-2026-10-25.md); direzione [HyperOS](docs/design/hyperos-settings-2026-10-25.md).
- Roadmap (8 blocchi) e 14 incrementi correttivi completati; primo incremento «fase visibile V1» (player con Audio, coda divisa per
  provenienza, salva coda in playlist). Gate Android noto: 1093 test (1057 core + 36 designsystem), lint 0 errori / 18 avvisi e APK debug
  compilato. Shared iOS Arm64 compilato nel controllo di compatibilità della navbar compatta; nessuna prova runtime iOS.
  Il gate è offline e incrementale, non una build pulita.
- Navbar Liquid espansa Android: lente ricostruita con scena delle icone/etichette rifratta e ingrandita, distinta dalla pagina sfocata;
  selezione neutra a riposo e trasparente/espansa al tocco. Proporzioni 232×64 dp adattive; Cerca e ponte conservati.
  Nessun codice SukiSU copiato né dipendenza aggiunta. iOS conserva Haze/lente precedenti con proporzioni aggiornate.
  Fonte, confronto, gate Android/iOS e limiti: `docs/verification/liquid-navigation-scene-2026-10-22.md`.
  Approvazione visiva utente, stabilità/performance release sul telefono e runtime iOS ancora aperti.
- Liquid/Miuix: nuova composizione di Home/Libreria/Cerca, singoli fissati in riga, controlli di ricerca adattivi.
  Liquid editoriale e neutro; Miuix conserva componenti nativi, categorie compatte e comandi playlist separati dalle cover.
  Navbar Miuix senza ombra esterna in scuro; ottica e bordo conservati, contorno blu utente non riprodotto nell’AVD.
  Direzione/prove: `docs/design/liquid-miuix-composition-2026-10-23.md`, `docs/verification/liquid-miuix-composition-2026-10-23.md`.
- Polish UI: titoli album/cartelle su due righe, fissati Material con metadati disponibili, CTA e riepiloghi adattivi senza righe vuote;
  trasporto Material simmetrico su schermi stretti, filtri leggibili e testo delle card con contrasto legato alla superficie reale.
  `docs/design/ui-polish-2026-10-24.md`, `docs/verification/ui-polish-2026-10-24.md`.
- Card indipendenti delle impostazioni: margine minimo 8 dp nel wrapper condiviso, normalizzati gli inset già presenti;
  mappate anche le pagine ausiliarie. `docs/verification/settings-card-spacing-2026-10-23.md`.
- Suono: Interruzioni e Pausa/Stop/Seek in gruppi continui nei tre temi; picker compatto del volume e testi brevi EN/IT.
  Motore e preferenze audio conservati. `docs/verification/interruptions-ui-2026-10-23.md`.
- Aspetto Liquid/Miuix: quattro righe compatte senza anteprime, valori adattivi, picker con spunte Liquid / controlli Miuix nativi;
  preferenze, ricerca e Material conservati. `docs/verification/liquid-miuix-appearance-2026-10-23.md`.
- Material: dopo il confronto giudicato troppo simile dall’utente, composizione rifatta: Shuffle All compatto, scorciatoie più leggibili,
  Impostazioni a gruppi continui e navbar da 56 dp con tab in linea/bolla primaria (testo grande adattivo).
  Canvas Material scuro neutro `#111111`, con accenti/superfici dinamici e palette player separati; `docs/verification/material-neutral-2026-10-23.md`.
  Libreria: categorie compatte e singolo fissato in riga; Cerca: campo con focus, filtri accessibili e risultati puliti.
  Impostazioni Material rifatte: indice, Aspetto senza anteprime con stile attivo tonale, icone e valori in righe compatte, Coda con selettori compatti, controlli e pagine ausiliarie coerenti;
  ricerca e preferenze conservate, fallback Liquid/Miuix protetti. `docs/verification/material-settings-2026-10-23.md`.
  Feedback Material ritagliato al controllo: corretto l’alone sulle righe vicine; `docs/verification/material-feedback-bounds-2026-10-23.md`.
  Menu/info/prompt/pannelli audio Material ora autonomi, con palette del tema e dettagli senza card ripetute; prompt centrato.
  CTA suoneria/sveglia centrata nei tre stili e spiegazioni abbreviate; `docs/verification/material-panels-2026-10-23.md`.
  Righe/gruppi Material autonomi anche nei consumer esistenti; prove: `docs/verification/material-library-search-2026-10-23.md`.
  Tipografia dedicata, token di forma e motion condivisi; focus/hover espliciti, Home/Impostazioni/navbar integrati.
  Bolla trascinabile e colori Android conservati; rimosso il rilievo lucido del prototipo a favore di una superficie tonale.
  Gate Android e shared iOS Arm64 passati; confronto chiaro/scuro, testo 150%, focus e gesti nell’emulatore.
  QEMU ha avuto un crash nel backend grafico durante la QA: riavviato senza wipe, preferenze/font ripristinati; stabilità telefono aperta.
  Direzione: `docs/design/material-system-2026-10-23.md`; prove/limiti del sistema: `docs/verification/material-system-2026-10-23.md`,
  della composizione: `docs/verification/material-visible-2026-10-23.md`. Approvazione visiva ancora aperta.
- Menu brano compatto: cinque azioni principali e livelli Altro / Artisti / Usa come; comandi precedenti conservati.
  Android: copia verificata del brano e conferma per suoneria/suono sveglia predefiniti, permesso speciale esplicito e nessun
  Apply al ritorno dalle impostazioni. File originale invariato; ogni applicazione riuscita conserva una nuova copia pubblica.
  Menu verificato nei tre stili chiaro/scuro, Back Miuix annidato e header Material corretti (anche font 150%).
  Probe nativo con copie reali e writer dei default simulato passato; suoni reali invariati, applicazione/ascolto fisico non provati.
  Verifiche e limiti: `docs/verification/track-menu-default-sounds-2026-10-23.md`.
- Home: anniversari/ricordi con un solo risultato in riga compatta nei tre stili; criteri di data e limite 12 invariati.
  Verifica sei aspetti: `docs/verification/single-anniversary-layout-2026-10-22.md`.
- Rifinitura locale navbar Liquid: bordo condiviso con il ponte, rimossa la schiaritura aggiuntiva del collo,
  riflessi della lente attenuati; confronti emulatore chiaro/scuro. Nessun porting del codice Apple dallo ZIP.
  Dettagli e limiti: `docs/verification/liquid-navigation-lighting-2026-10-22.md`.
- Fatto il 22/10: **icona unica** (cuore con dieci barre radiali, viola; alternativa «Notte» nelle impostazioni), benvenuto per
  piattaforma, **Impostazioni riorganizzate** (`docs/design/settings-structure-2026-10-22.md`), opzioni focus audio / pausa allo
  scollegamento / tasti cuffie / LRCLIB.
- **Verifiche complete ancora aperte:** iOS su iPhone (la libreria e il player iOS sono ancora una demo muta), TalkBack/RTL, testo grande in tutti i flussi, hardware audio,
  Android Auto reale e ricatture finali della matrice 3 stili × chiaro/scuro dopo le correzioni. Compilare iOS non dimostra l'esecuzione.
- Nessun commit pubblico: repository privato `cmdr-chara/Songlass`. Commit locali liberi; **push solo su richiesta**, autore e committer
  `Commander Chara <249489759+cmdr-chara@users.noreply.github.com>`, mai force-push né cambio di visibilità. Nessuna nuova
  dipendenza senza conferma.

## Regole di lavoro

- **Ogni componente nuovo o rifatto va progettato per tutti e tre gli stili**, ciascuno nel suo idioma, con un aggancio in `GlassLook`
  (predefinito Liquid) e override in `theme-materialglass` / `theme-miuix`. Mai `if (stile == …)` nelle schermate.
- Nessuna logica di business nei composable: va in `core`, con test. Testi in italiano e inglese (risorse Compose: solo segnaposto
  posizionali `%1$s`). Codice e commenti in inglese.
- Dichiarare ciò che non è certo (versioni, API, licenze). Non attribuire a una verifica ciò che non è stato eseguito: distinguere
  «compilato», «testato», «provato sul telefono».
- Commit piccoli e descrittivi, una funzionalità per volta. Prima di aggiungere una dipendenza: controllare versione e manutenzione, chiedere.
- Per il tema: seguire le HIG Apple (developer.apple.com/design) per Liquid, M3 Expressive per Material, componenti Miuix per Miuix.
  Seguire il linguaggio, **non spacciarsi** per app Apple/Google/Xiaomi (App Store 5.2.5): niente marchi, asset o icone copiati,
  nessun colore Apple Music. Reference e musica di test sono materiale privato, mai asset né distribuzione.
- Subagenti: solo modelli sonnet/haiku (mai opus).

## Stack (verificato il 2026-10-17; riverificare prima di cambiare)

Kotlin 2.4.21 · Compose Multiplatform 1.12.2 (iOS stabile) · AGP 9.4.1 · Gradle 9.8.1 (oltre la matrice testata di Kotlin: se la build
si rompe, tornare ad AGP 9.3.1 + Gradle 9.7.0) · JDK 17+ · compileSdk 37 / targetSdk 36 / **minSdk 33** (blur e rifrazione ovunque, solo
`READ_MEDIA_AUDIO`) · Media3 1.11.1 · Lifecycle 2.11.0 · Haze 2.0.1 (vetro Liquid/Material) · miuix-kmp + `miuix-blur` 0.9.4 (Apache-2.0,
nessun codice SukiSU copiato) · TagLib wrapper `io.github.kyant0:taglib:1.0.6` (Android) · font Google Sans Flex ridotto (OFL).
Persistenza: nessuna libreria, `KeyValueStore` (SharedPreferences / NSUserDefaults). Audio: player nativi (Media3/ExoPlayer; AVFoundation su iOS).
Material3 per CMP è alpha: non usarlo. Rust e Slint scartati.

## Architettura

Moduli: `core` (dominio senza UI: libreria, coda, playlist, ricerca, impostazioni, `AudioPlayer`) · `designsystem` (interfaccia `UiStyle`,
token, primitive, icone) · `theme-liquidglass` / `theme-materialglass` / `theme-miuix` (un'implementazione delle primitive per stile, scelta
via `CompositionLocal` / `GlassLook`) · `shared` (schermate, `AppState` solo navigazione, `AppGraph` per gli oggetti con vita di processo;
esporta il framework iOS) · `androidApp` (modulo `com.android.application`, AGP 9) · `iosApp` (Xcode).
Moduli KMP: plugin `com.android.kotlin.multiplatform.library`. Versioni in `gradle/libs.versions.toml`.

Albero di composizione stabile `LiquidGlassTheme > MiuixLayer > MaterialGlassLayer`: cambiare stile non deve ricreare schermate, scroll e player.

## Invarianti da non rompere (dettagli in PROJECT-HISTORY)

- **Player:** `PlayerMorph` è locale alla radice del tema (non un singleton). Cover unica durante la transizione (`artworkInFlight`);
  non misurare i controlli del player con stato post-layout (`PlayerContentLayout` assegna le altezze nello stesso passaggio).
  Il gesto di chiusura parte dalla testata (44 dp).
- **Navbar:** per seguire il dito non riavviare `animateTo` a ogni evento: usare `SpringFollower`. Non animare i coefficienti del blur.
  Non ripristinare il ritaglio dinamico aderente al path nel ponte Liquid (294 draw invece di 2). Provare la fluidità con la **release**.
- **Haze:** lo sfondo va *dentro* `hazeSource`; `scale` in `pressed` ≤ 1; per le barre `optics(depth = 1f, blurRadius = 20.dp)`; un solo
  strato ottico per la navbar; il blur è costoso (livelli di qualità, niente annidamento).
- **Identità dei brani:** rivalidare file, accesso e scansione completa prima/dopo IO; mai associare un ID MediaStore riciclato. Salvare la
  coda in playlist esclude il brano corrente e rivalida alla conferma. I prompt playlist confermano prima di chiudere (identità
  referenziale della richiesta, ticket restore).
- **Persistenza ordinaria:** preferenze e history in un solo batch prima di pubblicare lo stato; formati su disco compatibili all'indietro;
  `apply` Android e lock iOS non sono barriere di durabilità. Backup `.songlass` v1 (tutte le chiavi `settings.*`/`library.*`/`home.*`; le `onboarding.*` no).
- **Audio:** EQ nel `DefaultAudioSink` (non `android.media.audiofx`); crossfade a due voci con una sola richiesta focus di sessione; gapless
  con `setNext`; ReplayGain solo attenuazione per default, boost/preamplificazione/limitatore PCM solo con attivazione esplicita. Copertina/Auto/widget usano la cover frontale. La coda è di sessione.
- **Impostazioni:** le pagine dichiarano la posizione dei controlli con `SettingsItems.mark` (la ricerca scorre per quelli); ogni preferenza
  ha un `SettingsTarget` con sinonimi IT/EN, una `SettingsArea` per «Ripristina predefiniti» e un test.
  Nelle pagine principali le card indipendenti usano `SettingsFormGroup` (minimo 8 dp fra card); per righe continue usare `SettingsGroupFragment`.
  Non spostare il margine nei renderer generici, condivisi anche con dialoghi e liste.
- **Icona:** un solo glifo cuore/dieci barre, con finiture Viola, Notte e Liquid/Material/Miuix chiaro/scuro.
  Le sei risorse Android di stile sono in `shared/src/androidMain/res` e leggono colori pubblici `system_*`; launcher e
  anteprima nativa consumano gli stessi drawable. SVG/PNG/iOS sono fallback fissi, non la palette Android effettiva.
  Rigenerare con `python3 design/icon/build_style_icons.py --apply` (`--android-only` per le sole risorse Android dinamiche),
  senza modificare i derivati. Viola resta il default;
  Automatica risolve stile e aspetto dell’app, incluso Sistema. Android cambia alias solo dopo lo stop di tutte le Activity;
  iOS usa l’API pubblica UIKit quando supportata e attiva. Tinte monocromatiche/di sistema restano sotto il controllo del launcher/OS.
- Testi/lyrics: AMLL e LRCLIB sono disattivabili; nessuna ricerca in rete durante la scansione; mai inviare audio o percorsi.

## Verifica

```bash
./gradlew --offline -q :core:testAndroidHostTest :designsystem:testAndroidHostTest :androidApp:assembleDebug :androidApp:lintDebug
```

Dal 22/10, su richiesta dell’utente senza dispositivo iOS, il gate per funzione è Android.
Compilare `:shared:compileKotlinIosArm64` soltanto nei controlli occasionali di compatibilità, dichiarandolo separatamente.

Non usare `:core:allTests` per la sola verifica JVM (include gli artefatti iOS). Gli output Gradle possono stare in `/tmp` tramite un init script
locale. Release di prova firmata con la chiave debug (`-Pandroid.injected.signing.*`, keystore `~/.config/.android/debug.keystore`).

**Telefono reale** (Xiaomi/POCO, HyperOS, root, debug USB): usare sempre `adb -s <seriale>`; i tocchi passano da `su -c 'input …'`
(`adb input` diretto è vietato). Il primo avvio a freddo è lento (~10–15 s): aspettare prima di toccare. Non toccare a vuoto la Home:
parte la musica. `screenrecord` + ffmpeg per i gesti. Debug probe: `BROWSE_PROBE` (log `BrowseProbe`, `LibraryPerf`, `HomePerf`).
**Emulatore** `songlass_api37` (`ANDROID_AVD_HOME=$HOME/.config/.android/avd`): serve la GPU `host`; non usare `swiftshader_indirect`
(ANR con gli shader del vetro). Nella sandbox senza KVM/GPU il suo uso è inaffidabile: non ridurre la grafica per nasconderlo.

## Direzione di prodotto

Principale: Liquid Glass (iOS 26 / Apple Music, tab bar flottante con Cerca separata, mini player che passa in linea). Material: base tonale
con colori di sistema Android (palette del telefono, fallback viola su iOS), vetro solo nello strato di navigazione, forme espressive,
carosello multi-browse. Miuix: componenti ufficiali, barra a capsula con lente (blur Miuix), intestazioni compatte. Home personalizzabile,
Libreria con Fissati / categorie / cartelle, playlist utente e intelligenti, statistiche, testi sincronizzati (parola per parola),
editor di tag, widget (RemoteViews), Android Auto, ripresa per traccia e segnalibri, EQ per uscita con AutoEQ. Funzioni Poweramp ancora
assenti: `docs/research/poweramp-gap-analysis-2026-10-21.md`.

## Rischi e da verificare

Nome/marchio/store; librerie alpha isolate dietro le primitive; licenze (SukiSU GPL-3.0 solo come riferimento, SF Pro non distribuibile su
Android, nessun asset Apple/Google); privacy policy e scheda store sono bozze (`docs/PRIVACY.md`, `docs/STORE-LISTING.md`); iOS reale con
libreria, player, selettore file e backup nativi; Android 13 reale; hardware audio (Bluetooth, DAC, auto).
