# Ripresa per cartella e playlist — 27 ottobre 2026

Voce #8 della sequenza Poweramp. Oggi la ripresa è solo globale (`resumePerTrack` e
`longTrackThresholdMs`, con le scelte 1/5/10/20/30/60 min). Questa funzione aggiunge un'eccezione
facoltativa per **una cartella o una playlist**, senza toccare le preferenze globali e senza
cambiare il comportamento di chi non crea eccezioni.

## Modello e persistenza

- Nuovo store `ResumeOverrides` in `core/library`, sullo stesso schema di `Favorites`/`Pins`:
  `KeyValueStore` + `RestoreMutationGate`, una chiave sola `library.resume_overrides`.
  Il namespace `library.` è già trasportato dal backup `.songlass` v1: nessuna nuova voce di
  allowlist e nessun nuovo formato di file.
- Ogni record è `PlayContext.key` + campo ripresa (`""` eredita, `0` disattiva, `1` attiva) + campo
  soglia (`""` eredita, altrimenti millisecondi). Campi separati da `\u001E` (il separatore dei
  `PlayContext` è `\u001D`), record separati da `\u001F` come le altre liste. Il valore letto è
  tollerante: un record malformato o con soglia fuori dalle scelte è ignorato **senza riscrivere**
  il valore finché l'utente non modifica qualcosa; i duplicati si risolvono sull'ultimo.
- Identità della raccolta:
  - **cartella** = percorso canonico (`PlayContext.Playlist`), lo stesso id della playlist della
    cartella, senza `/` finali; mai un ID MediaStore riciclato;
  - **playlist utente e playlist smart** = id stabile (`PlayContext.UserPlaylist`,
    `PlayContext.SmartPlaylist`).
  Album, artisti e facet sono rifiutati dal setter: l'eccezione appartiene solo alle raccolte
  navigabili come cartelle/playlist.
- Override **parziale**: i due campi sono indipendenti (`null` = eredita il globale). «Riprendi /
  Non riprendere» tocca solo la ripresa; la soglia tocca solo la soglia. Un override vuoto equivale
  a rimuoverlo; «Usa le impostazioni globali» cancella entrambi.
- `set` valida la soglia contro `AppSettings.LONG_TRACK_CHOICES_MS` (le stesse sei scelte della
  pagina Riproduzione) e non scrive se il valore è identico.
- Ripristino backup: `prepareReload(staged.store)` viene pubblicato dopo il commit insieme agli
  altri repository; durante il ripristino il gate blocca scritture e rimozioni.
- «Ripristina predefiniti» della pagina **Libreria** include le eccezioni: oltre ai default della
  pagina, `RestoreDefaultsSheet` svuota `ResumeOverrides` quando l'area è `Library`. La sezione ha
  comunque la rimozione singola e «Rimuovi tutte le eccezioni».

## Risoluzione

- `AppPreferences.resumePolicy(override)`: `resumePerTrack = override?.resumePerTrack ?: globale`,
  `longTrackThresholdMs = override?.longTrackThresholdMs ?: globale`. È una funzione pura in core,
  testata: nessuna scrittura sulle preferenze globali.
- Il punto reale di applicazione della soglia è `PlaybackController`: risolve la policy una volta
  per ogni lettura/scrittura di marker, con il `context` (già esistente) della coda, cioè la
  raccolta da cui è partita la riproduzione. I punti sono esattamente quelli già in uso:
  `loadCurrent` (`progressFor` alla selezione esplicita), `checkpointCurrent` e il collector di
  stato (`checkpoint`), più i limiti di `TrackMarkers`. Nessuna seconda implementazione e nessuna
  copia della logica globale: il globale resta il fallback.
- La policy vale finché la coda appartiene a quella raccolta. Aggiunte temporanee non cambiano il
  contesto; un brano singolo o un risultato di ricerca azzerano il contesto e tornano al globale.
- Lo store è iniettato nel controller da `AppGraph` (come `trackMarkers`); il controller lo espone
  alle pagine raccolta, che non hanno `AppGraph`. È una scelta deliberata per non toccare `AppState`
  durante il lavoro concorrente su feature 7/9/12; l'alternativa (inoltro da `AppState`) resta
  possibile senza cambiare il modello.

## Interfaccia

- **Cartella, playlist utente, playlist smart**: pulsante «Ripresa» (icona orologio, `selected`
  quando esiste un'eccezione) accanto alle azioni già presenti nell'intestazione. Apre uno sheet a
  due passi:
  1. attiva/disattiva la ripresa per questa raccolta; riga «Soglia di ripresa: N min» che apre la
     lista delle sei scelte con la spunta sul valore effettivo; «Usa le impostazioni globali» per
     rimuovere l'eccezione;
  2. lista delle soglie, con «Indietro» come prima azione: il Back di sistema torna al primo passo
     invece di chiudere l'host.
  Lo sheet è il componente condiviso `ActionSheet`: ciascuno stile usa il proprio materiale, nessun
  `if (stile == …)` e nessun file di tema toccato.
- **Impostazioni → Libreria**: nuova sezione «Ripresa per raccolta» con le eccezioni risolte contro
  la libreria e le playlist correnti. Ogni riga mostra nome, stato effettivo («Ripresa attiva ·
  Soglia 5 min», «Ripresa: globale · Soglia 10 min») e rimozione; una raccolta sparita resta in
  elenco come «Raccolta non disponibile» ed è rimovibile. Se non ci sono eccezioni, una nota spiega
  che vale il globale; sotto l'elenco, «Rimuovi tutte le eccezioni».
- **Ricerca**: nuovo `SettingsTarget.ResumeOverrides` con sinonimi IT/EN e percorso «Impostazioni ›
  Libreria». Il valore nei risultati mostra l'impostazione globale applicata dove non ci sono
  eccezioni («Ripresa: globale · Soglia 10 min»); l'elenco completo è nella pagina Libreria. Testi
  nuovi in `values/resume_overrides.xml` e `values-it/resume_overrides.xml`, solo segnaposto
  posizionali.
- Accessibilità: pulsante ≥ 48 dp con etichetta «Ripresa», righe e sheet nativi, stato letto dalle
  primitive; il testo grande usa i rami adattivi già esistenti.

## Compatibilità e limiti

- **Default identico**: nessuna eccezione salvata → `resumePolicy(null)` restituisce esattamente le
  preferenze globali; aprire l'app non scrive la chiave. Un archivio vecchio non ha il record.
- Se una cartella viene rinominata o sparisce, il percorso non corrisponde più: l'eccezione resta
  visibile come non disponibile e non viene applicata a una raccolta diversa. Nessuna associazione
  per solo ID MediaStore.
- Le eccezioni non modificano i punti di ripresa già salvati; cambiano solo se e per quali brani
  vengono letti/scritti.
- Verifica solo Android (`:core:testAndroidHostTest`, `:androidApp:assembleDebug`); nessuna prova
  nativa, nessuna compilazione iOS in questo incremento. La QA sul dispositivo è del Lead.
