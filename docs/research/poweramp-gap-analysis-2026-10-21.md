# Poweramp 1032 e Songlass — differenze e primo incremento di scoperta

21 ottobre 2026. Questa analisi confronta le capacità **osservate nella UI di Poweramp
build 1032-uni** con i contratti e i percorsi presenti nel sorgente Songlass. La fonte è lo
[studio del 20 ottobre][study]: 92 schermate distinte, con riferimenti alle catture nella
matrice seguente. Le opzioni osservate non dimostrano prestazioni audio, supporto di ogni
dispositivo o disponibilità nella licenza base.

Gli otto blocchi della [roadmap][roadmap] costituiscono la base già implementata. Il nuovo
incremento riguarda la scoperta delle funzioni nel player e l'uso della coda: non ripropone
quei blocchi come lavoro nuovo. «Presente» significa raggiungibile nel codice e sostenuto da
un contratto esistente; non significa verificato in una sessione nativa. I limiti del
[rapporto conclusivo precedente][baseline] restano separati dai risultati di questo lavoro.

## Matrice delle differenze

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
| Crossfade automatico/manuale, valori in ms (`43-*`) | **A:** valori distinti, modifica numerica e conferma/annullamento già presenti. Il nuovo pannello Audio aggiunge un accesso dal player. **D:** fade dedicati a pausa/stop/seek restano rinviati. | [SettingsScreen][settings], `CrossfadeDurationControl`, `CrossfadeDurationEditor`; [AppPreferences][preferences], `crossfadeDurationMs` e `manualCrossfadeDurationMs`. Il collegamento usa `SettingsTarget.Crossfade`, senza creare un secondo editor. |
| EQ grafico/parametrico, AutoEQ e profili per uscita (`46-*`, `47–51`) | **B → accesso più diretto:** funzioni già disponibili nella pagina EQ; dal player era necessario cercarle nelle impostazioni. Ora Audio mostra stato e collegamenti distinti a EQ e profili. | [EqualizerScreen][equalizer]; [AudioInformationSheet][audio], `SettingsTarget.Equalizer` e `OutputProfiles`. L'incremento non modifica filtri, importazione o associazioni. |
| ReplayGain (`44-*`) | **A/B:** modalità e applicazione osservata esistono; ora il riepilogo è vicino al punto di ascolto e porta al controllo reale. **D:** boost/limiter e parità con tutte le modalità Poweramp non sono dichiarati. | [AudioInformationSheet][audio], `processingInformationRows`; [PlayerState][player-contract], `replayGainApplication`; [roadmap][roadmap], audio per dispositivo e rinvii. |
| Informazioni File → Elaborazione → Uscita (`40`, `47–51`) | **B → leggibile dal player:** i dati esistevano, ma l'ingresso era una scelta fra pannelli separati. Ora una panoramica contiene tre sintesi e apre dettagli con ritorno alla panoramica. **D:** il formato finale del DAC non diventa conoscibile per effetto della nuova UI. | [AudioInformationSheet][audio], `fileInformationRows`, `processingInformationRows`, `outputInformationRows`; [PlayerState][player-contract], `audioFormat`, `processing`, `outputRoute`. Restano espliciti i dati sconosciuti. |
| Coda temporanea e ritorno alla raccolta (`17`, `20–29`, studio della coda) | **B → più esplicita:** il motore distingueva già aggiunte temporanee e sorgente; la lista non ne rendeva abbastanza leggibile la separazione. Ora sezioni, conteggi e azioni esplicitano le due parti. **C:** non viene aggiunto l'intero insieme di politiche di avvio/fine configurabili osservato in Poweramp. | [PlaybackQueue][queue], modello e ordine esistenti; [QueuePane][queue-ui] e [UpcomingQueue][upcoming], proiezione delle sezioni. Il segmento temporaneo resta di sessione, senza promessa di ripristino esatto dopo morte del processo. |
| Timer, testi, shuffle/repeat e comandi ordinari (`16`, `20–29`) | **A:** funzioni già presenti. **B → stato più visibile:** timer ora etichettato con minuti residui o fine brano nella barra del player, senza aprire il menu per leggere lo stato. | [NowPlayingContent][now-playing], `PlayerUtilityBar`, `sleepMinutesLeft`; il timer conserva la logica esistente. Non viene promessa una precisione del conto alla rovescia al secondo. |
| Ripresa per traccia, ±10 s e segnalibri (`64-*`) | **A:** ripresa e soglia globale esistono; Libreria espone Segnalibri. **B ancora aperta:** aggiungere un segnalibro al brano richiede il menu del brano e una pagina dedicata. **C:** nessun override di ripresa/soglia per singola cartella o playlist. | [AppPreferences][preferences], `resumePerTrack`, `longTrackThresholdMs`; [TrackMenu][track-menu] → `openBookmarks(track)` → [BookmarksScreen][bookmarks]. Questo incremento non abbrevia tale flusso. |
| Categorie, cartelle, playlist, navigazione alfabetica e criteri ascolti (`17`, `20–29`, `64-*`) | **A:** biblioteca locale, categorie/facet, playlist e criteri di conteggio sono già presenti. Non è corretto descrivere la libreria come ancora da costruire. Le categorie Poweramp non implicano corrispondenza completa, per esempio per stream e valutazioni. | [LibraryScreen/LibraryCategoryScreen][library], [LibraryFacetScreens][facets], [LibrarySettingsScreen][library-settings] e [PlayCountRule][play-count]. Nessun rifacimento della libreria in questa tranche. |
| Cambio categoria dal player e rating (`16`, `20–29`) | **C:** nei comandi esaminati non esistono il salto di categoria Poweramp o una valutazione a più livelli. Preferiti e cambio brano hanno un significato diverso. | [NowPlayingContent][now-playing], [TrackMenu][track-menu] e [AudioPlayer][player-contract]. Servirebbe prima definire comportamento e modello di prodotto. |
| Bilanciamento, stereo expand, tempo e riverbero (`90–94`) | **C/D:** non sono controlli esposti dal contratto attuale; aggiungerli comporterebbe capacità DSP/native e relative verifiche, oltre alla UI. | [AudioPlayer][player-contract]. Il nuovo collegamento Audio non simula queste opzioni né estende il motore. |
| Ripresa distinta cavo/BT e filtro dei comandi dopo connessione (`65-*`) | **A:** esiste una preferenza globale di ripresa al ricollegamento. **C/D:** politiche indipendenti per uscita e filtri specifici per head unit restano lavoro distinto, da provare su dispositivi reali. | [AppPreferences][preferences], `resumeOnReconnect`; [roadmap][roadmap], audio per dispositivo. I profili EQ per uscita non equivalgono a politiche di trasporto per uscita. |
| Resampler SW/SoX, dither, DVC, USB esclusivo, DSD/bit-perfect (`47–51`) | **D:** differenze architetturali riconosciute, non lacune da colmare aggiungendo interruttori. Nessuna equivalenza o qualità superiore viene dichiarata. | [Roadmap][roadmap], «Motore audio specializzato»; [PlayerState][player-contract] distingue dati del decoder/processore dai dati di uscita osservabili. |
| Skin esterne, visualizzazioni e scrobbling (`60–62`, `66–67`) | **C:** non fanno parte dei flussi disponibili esaminati; sono rinvii espliciti. I tre stili Songlass e le integrazioni Android già presenti non equivalgono a queste estensioni. | [Roadmap][roadmap], «Rimandato / da decidere»; [AppPreferences][preferences], `InterfaceStyle`. Richiedono una scelta di utilità/manutenzione prima dell'implementazione. |

## Incremento scelto e comportamento concreto

### 1. Audio vicino ai comandi di ascolto

`AudioInformationSheet` riunisce sintesi del file, elaborazione osservata e uscita, poi
offre collegamenti a EQ, profili, ReplayGain e crossfade. Stato configurato e stato osservato
restano distinguibili nei dettagli. `AppState.openPlayerSettings` usa i medesimi
`SettingsTarget` della ricerca impostazioni; conserva l'origine e `finishPlayerSettings`
gestisce il ritorno al player. Questo evita controlli duplicati con valori o salvataggi
divergenti. La navigazione e le bozze numeriche richiedono comunque prova interattiva.

### 2. Coda comprensibile e riutilizzabile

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

Alla conferma finale, [AppState.confirmPlaylistName][app-state] rivalida l'inventario
completo tramite `currentTrackIds(TrackAvailability(...))` e `isSameFileAs`: se un file
catturato manca o cambia identità, il salvataggio viene rifiutato e richiede una nuova
revisione. Non vengono rimossi altri brani o sostituiti file in silenzio. Un avanzamento
della riproduzione non riscrive la selezione già revisionata. Salvataggio e revisione non
modificano la coda; spostamenti e rimozioni continuano a usare gli ID degli slot e non
attraversano il confine temporaneo/sorgente. I [test puri][queue-tests] documentano questi
contratti; questo documento non attribuisce loro un esito di esecuzione.

### 3. Stato leggibile e composizioni proprie dei tre stili

La barra `PlayerUtilityBar` rende espliciti Audio e timer; le azioni rimangono etichettate.
Le nuove primitive [PlaybackTools][tools] hanno implementazioni distinte:
[Liquid][liquid] usa gruppi con separatori e controlli coerenti con il player;
[Material][material] usa gruppi tonali con percorso audio numerato;
[Miuix][miuix] usa gruppi e pannello nativi della libreria già presente. La coda riusa righe,
gruppi e pulsanti dei tre stili, con revisione in linea e azioni accessibili per le righe.
La riduzione del movimento resta rispettata dal trascinamento della coda.

## Confine e lavoro ancora aperto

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

[study]: poweramp-2026-10-20.md
[roadmap]: ../ROADMAP.md
[baseline]: ../verification/roadmap-final-verification-2026-10-21.md
[settings]: ../../shared/src/commonMain/kotlin/dev/cmdrchara/songlass/ui/SettingsScreen.kt
[preferences]: ../../core/src/commonMain/kotlin/dev/cmdrchara/songlass/core/settings/AppPreferences.kt
[equalizer]: ../../shared/src/commonMain/kotlin/dev/cmdrchara/songlass/ui/EqualizerScreen.kt
[audio]: ../../shared/src/commonMain/kotlin/dev/cmdrchara/songlass/ui/AudioInformationSheet.kt
[player-contract]: ../../core/src/commonMain/kotlin/dev/cmdrchara/songlass/core/player/AudioPlayer.kt
[queue]: ../../core/src/commonMain/kotlin/dev/cmdrchara/songlass/core/queue/PlaybackQueue.kt
[queue-ui]: ../../shared/src/commonMain/kotlin/dev/cmdrchara/songlass/ui/QueuePane.kt
[upcoming]: ../../core/src/commonMain/kotlin/dev/cmdrchara/songlass/core/queue/UpcomingQueue.kt
[now-playing]: ../../shared/src/commonMain/kotlin/dev/cmdrchara/songlass/ui/NowPlayingScreen.kt
[track-menu]: ../../shared/src/commonMain/kotlin/dev/cmdrchara/songlass/ui/TrackMenu.kt
[bookmarks]: ../../shared/src/commonMain/kotlin/dev/cmdrchara/songlass/ui/BookmarksScreen.kt
[library]: ../../shared/src/commonMain/kotlin/dev/cmdrchara/songlass/ui/LibraryScreens.kt
[facets]: ../../shared/src/commonMain/kotlin/dev/cmdrchara/songlass/ui/LibraryFacetScreens.kt
[library-settings]: ../../shared/src/commonMain/kotlin/dev/cmdrchara/songlass/ui/LibrarySettingsScreen.kt
[play-count]: ../../core/src/commonMain/kotlin/dev/cmdrchara/songlass/core/history/PlayCounter.kt
[app-state]: ../../shared/src/commonMain/kotlin/dev/cmdrchara/songlass/ui/AppState.kt
[queue-tests]: ../../core/src/commonTest/kotlin/dev/cmdrchara/songlass/core/queue/UpcomingQueueTest.kt
[tools]: ../../designsystem/src/commonMain/kotlin/dev/cmdrchara/songlass/designsystem/PlaybackTools.kt
[liquid]: ../../theme-liquidglass/src/commonMain/kotlin/dev/cmdrchara/songlass/theme/liquidglass/PlaybackTools.kt
[material]: ../../theme-materialglass/src/commonMain/kotlin/dev/cmdrchara/songlass/theme/materialglass/PlaybackTools.kt
[miuix]: ../../theme-miuix/src/commonMain/kotlin/dev/cmdrchara/songlass/theme/miuix/PlaybackTools.kt
