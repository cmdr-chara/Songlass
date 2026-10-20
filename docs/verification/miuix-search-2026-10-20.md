# Cerca Miuix — 2026-10-20

## Direzione e ambito

Rifinitura circoscritta di campo Cerca e filtri: stesso flusso e risultati, superfici
neutre, selezione tonale, allineamento a 16 dp e controlli ufficiali della dipendenza
Miuix **0.9.4 già presente**. Nessuna nuova dipendenza o codice/asset SukiSU copiato.

Riferimenti primari: [InputField/SearchBar](https://compose-miuix-ui.github.io/miuix/components/searchbar)
e [TabRow](https://compose-miuix-ui.github.io/miuix/components/tabrow).
API confrontate con i sorgenti ufficiali del tag `v0.9.4`, salvati solo fra gli
artefatti di ricerca esterni al repository.

## Cambiamenti

- `MiuixSearch.kt` raccoglie le due implementazioni prima in `MiuixComponents.kt`.
  I contratti `GlassLook`, le schermate e il motore di ricerca restano invariati.
- Campo nativo `InputField` al posto del `TextField` da modulo: capsula tonale,
  icona da 20 dp con 16/10 dp di spaziatura, nessun bordo viola da form, altezza
  minima 52 dp. Cancella localizzato, glifo circolare e bersaglio 48×48 dp.
- Lo stato expanded serve al focus del componente nativo. Si collassa solo vuoto
  e senza focus: il callback di chiusura nativo non deve azzerare una ricerca mentre
  si consultano i risultati. Il callback IME Cerca toglie focus e nasconde la tastiera.
- `TabRowWithContour` ufficiale, sfondo trasparente, selezione tonale e grassetto.
  La tinta è precalcolata opaca sullo sfondo per evitare la resa troppo pallida
  osservata con il colore semitrasparente sul renderer dell'emulatore.
- Altezza esterna minima 58 dp: include i 5 dp sopra/sotto riservati dalla libreria,
  mantenendo 48 dp effettivi per i tab. Inset esterno 11 dp + interno nativo 5 dp:
  il bordo effettivo segue la stessa colonna da 16 dp del campo di ricerca.
- Larghezza minima misurata sulle etichette con font/peso/scaling effettivi;
  altezza adattiva. Testi lunghi o più categorie possono scorrere orizzontalmente.
  Si mantengono ruolo Tab, selezione e semantica del componente ufficiale.

Le primitive sono riusate da AutoEQ, selettore Home ed editor delle playlist
intelligenti; rivisti i contratti dei chiamanti, senza cambiare la logica di questi
schermi. Liquid/Material non ricevono modifiche. Nessuna modifica a core/audio,
navbar, cache o risoluzione delle immagini.

## Verifica

- Android debug/release R8, lintDebug e shared iOS Arm64 compilati, `git diff --check`.
  Nessun nuovo test unitario per questa modifica visuale; iOS non eseguito.
- Emulatore API 37 `emulator-5554`, 1280×2856, densità 480. Catture tramite screencap;
  nessuna modifica alla configurazione GPU o alle pagine Google/Gemini.
- Miuix chiaro/scuro: campo vuoto, `hayato`, selezione dei filtri, Cancella,
  risultato vuoto e Home → Cerca con query conservata. Bersagli tab e Cancella
  da almeno 144 px (48 dp) verificati nel dump UI.
- Caso con cinque categorie (`h`): scorrimento fino a Playlist, selezione riuscita,
  cambio a `hayato` e fallback ad All quando la categoria non ha risultati.
- Italiano, testo al 150%, modalità scura: etichette leggibili, scorrimento e
  selezione Artisti. Lingua dell'app e scala del testo ripristinate.
- Preferenze originali ripristinate byte per byte, app attiva e nessun nuovo
  fatal AndroidRuntime. Debug finale installata; release compilata/firma verificata,
  non eseguita. TalkBack, tastiera fisica completa, altri API e QA dell'intera app
  restano fuori da questa verifica mirata. Le animazioni interne restano quelle
  native della libreria, senza una nuova verifica completa di Riduci movimento.

Artefatti: `/home/chara/Work/songlass-miuix-search-2026-10-20/`, con snapshot dei
sorgenti iniziali, catture/XML, patch limitata al task e log delle build. Il primo
processo di QA lungo è terminato con codice 143 dopo il caso chiaro: i controlli
successivi sono stati eseguiti separatamente; nessun crash dell'app rilevato.

APK locali, firmati con la chiave di sviluppo già usata:
`/home/chara/Work/Songlass-exports/Songlass-2026-10-20-miuix-search-debug.apk` e
`/home/chara/Work/Songlass-exports/Songlass-2026-10-20-miuix-search-release.apk`.
Nessun commit o push.
