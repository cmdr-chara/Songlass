# Confronto con Poweramp e integrazione

Estratti storici di ottobre 2026, revisione `71268b7`. [Indice e differenze rispetto a main](README.md).

## Poweramp 1032 e Songlass — differenze e primo incremento di scoperta

Lo studio del 21 ottobre 2026 riguardava 92 schermate di Poweramp 1032-uni. I numeri nella tabella identificano le schermate dello studio. Le sezioni del 27 ottobre documentano il lavoro successivo.

### Matrice delle differenze

- **A — Presente e accessibile:** esiste una funzione con un percorso esplicito.
- **B — Presente, ma poco visibile o incompleta:** il problema è l'accesso, la spiegazione
  dello stato o una parte del comportamento; non manca necessariamente il motore.
- **C — Assente nel prodotto esaminato:** manca un comando, una preferenza o un flusso
  corrispondente nei contratti consultati.
- **D — Dipendente da architettura o hardware:** richiede lavoro sul motore, integrazioni
  native o misure; un controllo grafico da solo non basta.

Le classificazioni possono coesistere nella stessa area. Le assenze si riferiscono al
perimetro esaminato, non a una promessa di parità completa con Poweramp.

| Area e riferimento Poweramp | Songlass effettivo e classificazione | Evidenza nel sorgente / conseguenza |
|---|---|---|
| Crossfade automatico/manuale, valori in ms (`43-*`) | **A:** valori distinti, modifica numerica e conferma/annullamento già presenti. Il nuovo pannello Audio aggiunge un accesso dal player. **D:** fade dedicati a pausa/stop/seek restano rinviati. | SettingsScreen, `CrossfadeDurationControl`, `CrossfadeDurationEditor`; AppPreferences, `crossfadeDurationMs` e `manualCrossfadeDurationMs`. Il collegamento usa `SettingsTarget.Crossfade`, senza creare un secondo editor. |
| EQ grafico/parametrico, AutoEQ e profili per uscita (`46-*`, `47–51`) | **B → accesso più diretto:** funzioni già disponibili nella pagina EQ; dal player era necessario cercarle nelle impostazioni. Ora Audio mostra stato e collegamenti distinti a EQ e profili. | EqualizerScreen; AudioInformationSheet, `SettingsTarget.Equalizer` e `OutputProfiles`. L'incremento non modifica filtri, importazione o associazioni. |
| ReplayGain (`44-*`) | **A/B:** modalità e applicazione osservata esistono; ora il riepilogo è vicino al punto di ascolto e porta al controllo reale. **D:** boost/limiter e parità con tutte le modalità Poweramp non sono dichiarati. | AudioInformationSheet, `processingInformationRows`; PlayerState, `replayGainApplication`; roadmap, audio per dispositivo e rinvii. |
| Informazioni File → Elaborazione → Uscita (`40`, `47–51`) | **B → leggibile dal player:** i dati esistevano, ma l'ingresso era una scelta fra pannelli separati. Ora una panoramica contiene tre sintesi e apre dettagli con ritorno alla panoramica. **D:** il formato finale del DAC non diventa conoscibile per effetto della nuova UI. | AudioInformationSheet, `fileInformationRows`, `processingInformationRows`, `outputInformationRows`; PlayerState, `audioFormat`, `processing`, `outputRoute`. Restano espliciti i dati sconosciuti. |
| Coda temporanea e ritorno alla raccolta (`17`, `20–29`, studio della coda) | **B → più esplicita:** il motore distingueva già aggiunte temporanee e sorgente; la lista non ne rendeva abbastanza leggibile la separazione. Ora sezioni, conteggi e azioni esplicitano le due parti. **C:** non viene aggiunto l'intero insieme di politiche di avvio/fine configurabili osservato in Poweramp. | PlaybackQueue, modello e ordine esistenti; QueuePane e UpcomingQueue, proiezione delle sezioni. Il segmento temporaneo resta di sessione, senza promessa di ripristino esatto dopo morte del processo. |
| Timer, testi, shuffle/repeat e comandi ordinari (`16`, `20–29`) | **A:** funzioni già presenti. **B → stato più visibile:** timer ora etichettato con minuti residui o fine brano nella barra del player, senza aprire il menu per leggere lo stato. | NowPlayingContent, `PlayerUtilityBar`, `sleepMinutesLeft`; il timer conserva la logica esistente. Non viene promessa una precisione del conto alla rovescia al secondo. |
| Ripresa per traccia, ±10 s e segnalibri (`64-*`) | **A:** ripresa e soglia globale esistono; Libreria espone Segnalibri. **B ancora aperta:** aggiungere un segnalibro al brano richiede il menu del brano e una pagina dedicata. **C:** nessun override di ripresa/soglia per singola cartella o playlist. | AppPreferences, `resumePerTrack`, `longTrackThresholdMs`; TrackMenu → `openBookmarks(track)` → BookmarksScreen. Questo incremento non abbrevia tale flusso. |
| Categorie, cartelle, playlist, navigazione alfabetica e criteri ascolti (`17`, `20–29`, `64-*`) | **A:** biblioteca locale, categorie/facet, playlist e criteri di conteggio sono già presenti. Non è corretto descrivere la libreria come ancora da costruire. Le categorie Poweramp non implicano corrispondenza completa, per esempio per stream e valutazioni. | LibraryScreen/LibraryCategoryScreen, LibraryFacetScreens, LibrarySettingsScreen e PlayCountRule. Nessun rifacimento della libreria in questa tranche. |
| Cambio categoria dal player e rating (`16`, `20–29`) | **C:** nei comandi esaminati non esistono il salto di categoria Poweramp o una valutazione a più livelli. Preferiti e cambio brano hanno un significato diverso. | NowPlayingContent, TrackMenu e AudioPlayer. Servirebbe prima definire comportamento e modello di prodotto. |
| Bilanciamento, stereo expand, tempo e riverbero (`90–94`) | **C/D:** non sono controlli esposti dal contratto attuale; aggiungerli comporterebbe capacità DSP/native e relative verifiche, oltre alla UI. | AudioPlayer. Il nuovo collegamento Audio non simula queste opzioni né estende il motore. |
| Ripresa distinta cavo/BT e filtro dei comandi dopo connessione (`65-*`) | **A:** esiste una preferenza globale di ripresa al ricollegamento. **C/D:** politiche indipendenti per uscita e filtri specifici per head unit restano lavoro distinto, da provare su dispositivi reali. | AppPreferences, `resumeOnReconnect`; roadmap, audio per dispositivo. I profili EQ per uscita non equivalgono a politiche di trasporto per uscita. |
| Resampler SW/SoX, dither, DVC, USB esclusivo, DSD/bit-perfect (`47–51`) | **D:** differenze architetturali riconosciute, non lacune da colmare aggiungendo interruttori. Nessuna equivalenza o qualità superiore viene dichiarata. | Roadmap, «Motore audio specializzato»; PlayerState distingue dati del decoder/processore dai dati di uscita osservabili. |
| Skin esterne, visualizzazioni e scrobbling (`60–62`, `66–67`) | **C:** non fanno parte dei flussi disponibili esaminati; sono rinvii espliciti. I tre stili Songlass e le integrazioni Android già presenti non equivalgono a queste estensioni. | Roadmap, «Rimandato / da decidere»; AppPreferences, `InterfaceStyle`. Richiedono una scelta di utilità/manutenzione prima dell'implementazione. |

### Incremento scelto e comportamento concreto

#### 1. Audio vicino ai comandi di ascolto

`AudioInformationSheet` riunisce sintesi del file, elaborazione osservata e uscita, poi
offre collegamenti a EQ, profili, ReplayGain e crossfade. Stato configurato e stato osservato
restano distinguibili nei dettagli. `AppState.openPlayerSettings` usa i medesimi
`SettingsTarget` della ricerca impostazioni; conserva l'origine e `finishPlayerSettings`
gestisce il ritorno al player. Questo evita controlli duplicati con valori o salvataggi
divergenti. La navigazione e le bozze numeriche richiedono comunque prova interattiva.

#### 2. Coda comprensibile e riutilizzabile

`UpcomingQueue.from` fotografa **solo le voci successive**, mantenendo ordine e slot della
coda. Le sezioni distinguono aggiunte da ascoltare una volta e prosecuzione della sorgente.
Il riepilogo conta le occorrenze e somma le durate positive dei file disponibili; segnala
durate sconosciute e file non disponibili, con protezione dall'overflow. Non è una stima
del tempo alla fine dell'ascolto: ripetizione, crossfade e salti cambiano quella durata.
La ripetizione attiva ha una spiegazione separata.

**Salva i prossimi brani** è un nuovo flusso Songlass emerso da questa analisi; lo studio non
documenta una prova specifica dell'equivalente comando Poweramp. Una revisione in linea
mostra brani salvabili e omissioni. `QueuePlaylistSnapshot.capture` conserva una copia
della selezione, elimina duplicati per ID mantenendo la prima occorrenza disponibile ed
esclude le voci già non disponibili. La libreria corrente deve confermare la selezione
prima della revisione e del passaggio alla richiesta del nome.

Alla conferma finale, AppState.confirmPlaylistName rivalida l'inventario
completo tramite `currentTrackIds(TrackAvailability(...))` e `isSameFileAs`: se un file
catturato manca o cambia identità, il salvataggio viene rifiutato e richiede una nuova
revisione. Non vengono rimossi altri brani o sostituiti file in silenzio. Un avanzamento
della riproduzione non riscrive la selezione già revisionata. Salvataggio e revisione non
modificano la coda; spostamenti e rimozioni continuano a usare gli ID degli slot e non
attraversano il confine temporaneo/sorgente. I test puri documentano questi
contratti; questo documento non attribuisce loro un esito di esecuzione.

#### 3. Stato leggibile e composizioni proprie dei tre stili

La barra `PlayerUtilityBar` rende espliciti Audio e timer; le azioni rimangono etichettate.
Le nuove primitive PlaybackTools hanno implementazioni distinte:
Liquid usa gruppi con separatori e controlli coerenti con il player;
Material usa gruppi tonali con percorso audio numerato;
Miuix usa gruppi e pannello nativi della libreria già presente. La coda riusa righe,
gruppi e pulsanti dei tre stili, con revisione in linea e azioni accessibili per le righe.
La riduzione del movimento resta rispettata dal trascinamento della coda.

### Confine e lavoro ancora aperto

Home, libreria, navbar e mini player conservano il loro ruolo e la loro composizione in
questa tranche. In particolare non viene ridisegnato il comportamento Liquid approvato:
Cerca separata, bridge, gesti, collasso della navigazione e transizione della copertina.
Il perimetro scelto è il player con i suoi percorsi verso controlli esistenti e playlist;
non una nuova architettura generale della navigazione.

La prossima verifica utile è **comparativa e nativa**: tre stili, chiaro/scuro, testo grande,
TalkBack, ritorno da dettagli/impostazioni/editor, coda con duplicati o file mancanti,
riordino e cambi di uscita reali. Nessuna schermata o sessione hardware nuova è attestata
qui, né vengono riutilizzati i conteggi dei gate precedenti come prova dell'incremento.
La confidenza è alta sul collegamento fra contratti e UI nel sorgente; la qualità visiva,
le interazioni native e l'ascolto restano da osservare. Segnalibri più immediati e le
differenze classificate C/D rimangono questioni aperte, non obiettivi implicitamente chiusi.

## Sequenza Poweramp — incremento del 27 ottobre 2026

### Decisioni prese dall'utente prima dell'implementazione

- **Copertine:** download di rete **opt-in**, provider iTunes Search API; l'alternativa locale-only e il rinvio
  erano stati scartati.
- **Scrobbling:** client Last.fm **nativo** con chiave API configurabile fornita in seguito, non la compatibilità
  con scrobbler esterni via broadcast.
- **Valutazione:** **5 stelle locali 1–5**, non solo like/dislike.
- **Dipendenze:** approvati Ktor 2.3.2 e kotlinx-serialization-json 1.8.1, senza plugin di compilazione
  serialization (si usa l'albero `JsonElement`).

### Cosa è stato verificato e cosa no

Verificato in questo incremento:

- compilazione Android debug e lint sul commit `ec1c481`;
- test automatici core e design system, compresi i test nuovi per ogni feature (17 per #7,
  20 per #8, 41 per #9, 4 design system e 10 core per #11, 55 per #12, 24 per le fondamenta di rete);
- revisione del diff integrato da parte del Lead, inclusi `AndroidManifest.xml` (+`ACCESS_NETWORK_STATE`) e
  `docs/PRIVACY.md`;
- `:core:compileKotlinIosArm64` e `:shared:compileKotlinIosArm64` verdi come controllo di compatibilità
  dichiarato a parte (non prova di runtime iOS).

**Non verificato** — dichiarato tale, non attribuito alle prove sopra:

- **Nessuna prova nativa Android.** L'emulatore di questo ambiente non ha KVM (`/dev/kvm` assente) né GPU host
  utilizzabile (Vulkan `VK_ERROR_INITIALIZATION_FAILED`), quindi gira in emulazione software con rendering
  SwiftShader. Le sessioni ottenute in 25–30 minuti di boot hanno perso `system_server`, il servizio pacchetti e
  lo storage FUSE (`Transport endpoint is not connected`), rendendo impossibili installazione, MediaStore e
  screenshot.
- Nessuna chiamata reale a Last.fm (serve chiave API e account), nessuna richiesta HTTP reale a iTunes, nessun
  runtime iOS: le due funzioni di rete sono nascoste su iOS perché `platformHttpTransport()` restituisce `null`.
- Approvazione visiva delle nuove superfici nei tre stili, TalkBack/RTL e testo grande delle nuove pagine non
  acquisiti.

### Limiti specifici per funzione

- **#7 valutazione:** il backup `.songlass` v1 conserva la chiave `library.ratings` come valore semplice, quindi
  su un altro dispositivo le valutazioni viaggiano ma restano inerti (nessuna rimappatura dei track-id). I comandi
  di cambio categoria sono nel menu del brano e non nella barra utility per non far andare a capo le azioni a
  360 dp.
- **#8 override di ripresa:** quarto pulsante nell'intestazione della playlist smart non misurato a testo grande.
- **#9 copertine:** la copertina scaricata si vede sulla pagina album e nella tinta, non nelle righe di lista;
  provider e termini d'uso non valutati legalmente; download solo dopo conferma, ricerca all'apertura della pagina.
- **#10 notifica:** nessuna preferenza utente; colori e sfondo restano quelli della scheda di sistema; icona di
  stato non generata da `design/icon/build_style_icons.py`.
- **#11 scala/blur:** nessun test strumentato di layout (il progetto non include `compose-ui-test`); Off usa la
  resa piena già usata da Riduci trasparenza.
- **#12 Last.fm:** chiave, segreto e sessione in chiaro nel `KeyValueStore` (protetti solo dallo spazio dati del
  sistema); `lastfm.*` esclusi dal backup v1; «Scollega e dimentica» sostituisce il generico ripristino predefiniti.

## Recupero e integrazione UI + Poweramp — 27 ottobre 2026

### Conservazione e integrazione

- `576b14c`: checkpoint completo dei 34 file, con confronto degli hash dei blob Git contro il manifest.
- `8cde506`: merge delle due storie.
- Quattro file con conflitti risolti: CLAUDE, roadmap, `Glass.kt` Liquid e `MaterialLook.kt`.
  Le superfici conservano i parametri della linea UI e applicano la nuova impostazione blur.
- Il renderer unificato Liquid riceve il raggio scalato attraverso
  il frame. Il RenderEffect viene ricreato solo quando cambia il raggio; nessun secondo blur
  e nessuna animazione della preferenza. Default rimane 6,5 dp; Off evita il renderer attraverso
  il fallback e la sorgente assente nello scaffold.
- I 109 file modificati soltanto dalla linea Poweramp risultano identici a `c3b4064`.
  I file della sola linea UI sono identici a `576b14c`, salvo i due file del renderer appena
  adattati al controllo blur. Le sette aree condivise sono state confrontate separatamente.
- Entrambi i capi originali risultano antenati del candidato. Nessuna riscrittura o force-push.

### Gate sul candidato `8cde506`

```text
:core:testAndroidHostTest :designsystem:testAndroidHostTest
:androidApp:assembleDebug :androidApp:lintDebug
```

Invocazione offline con un worker e compilatore Kotlin in-process; cache Gradle del checkout principale.

- BUILD SUCCESSFUL, 201 task: 163 eseguiti / 38 dalla cache.
- Core: 1229 test in 152 suite, zero fallimenti/errori/skipped.
- Design system: 40 test in 5 suite, zero fallimenti/errori/skipped.
- Conteggi ricalcolati dai report XML, con raccolta non vuota per entrambi i moduli.
- Lint: 0 errori / 18 avvisi. APK Android debug compilato nel checkout di integrazione.
- Le modifiche successive al gate riguardano soltanto la documentazione.
