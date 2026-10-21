# Follow-up audio: focus durante overlap e Play dopo Stop — 2026-10-21

**Stato integrato:** gate completo passato con **862 test core / 110 suite e 36 test
design system / 4 suite**, zero fallimenti, errori o test saltati; lint Android **0 errori /
19 warning**, compilazione shared iOS Arm64 e APK debug passati. I 12 nuovi test core sono
eseguiti. I probe Android sono compilati ma **non eseguiti**; ascolto e hardware restano aperti.

Base del handoff: `7a6ef91fa075c278f258de1822edeab126a13cf5`. Correzioni isolate, nessuna
dipendenza nuova. Questa nota descrive la revisione e il codice preparato dal writer;
non sostituisce il gate integrato del coordinatore o una prova su dispositivo.

## Difetti confermati

### Focus transitorio durante una sovrapposizione già iniziata

Durante il crossfade la voce uscente gestisce il focus, quella entrante suona senza una
richiesta propria. Media3 può mantenere `playWhenReady=true` e sopprimere soltanto la voce
che gestisce il focus. Songlass intercettava questa soppressione durante la preparazione
manuale, ma non dopo l'avvio dell'overlap: la voce entrante continuava a riprodurre e
l'inviluppo restava legato alla posizione ferma della voce uscente.

Il ramo è stato verificato anche nel bytecode delle dipendenze effettivamente risolte,
Media3 **1.11.1**: `AudioFocusManager.handlePlatformAudioFocusChange` invia
`WAIT_FOR_CALLBACK` per la perdita transitoria; `ExoPlayerImplInternal` mantiene l'intento
e aggiorna la suppression. Non è una misurazione del comportamento audio dell'hardware.

La cancellazione in pausa ora riguarda sia la preparazione sia l'overlap attivo. Prima
mette in pausa entrambe le voci, poi chiude il fade come `Interrupted`, senza continuare
la preparazione. Il trasferimento del focus avviene quindi con intento falso. Il successivo
Play esplicito riavvia soltanto la voce entrante, già corrente nella coda.

La guardia anti-rientro evita una seconda cancellazione durante i callback sincroni di
pausa; identità delle voci e generazione vengono ricontrollate prima di agire dopo ciascun
callback. Gli stati intermedi restano interni fino alla chiusura. I callback di voci ormai
estranee al passaggio e le suppression ormai superate vengono ignorati. `finishFade`
rimuove tick, avvio e timeout pendenti, e cancella il ruolo della voce uscente prima di
trasferire il focus: il suo successivo callback non può riavviare la voce corrente.

### Play remoto dopo Stop ricostruiva una raccolta diversa

Stop rilascia la timeline nativa conservando la coda core. Con timeline vuota, Media3
instrada il successivo Play remoto a `onPlaybackResumption`. Il callback ricostruiva
sempre la cronologia, perdendo eventualmente coda temporanea, ordine e selezione corrente.
Il dispatch è stato confermato nel bytecode di `MediaSessionImpl` della stessa versione.

Il nuovo contratto core `resumeForExternalPlayback` riprende la coda presente tramite
`PlaybackController.resume`. La cronologia è valutata soltanto con coda vuota. Una voce
conservata ma indisponibile fallisce senza sostituirla con altra musica; la scansione e il
percorso di recupero esistenti restano necessari. Il risultato Android deriva dalla
selezione core accettata, senza attendere il successivo `onEvents` della timeline nativa.

## Verifiche preparate e stato effettivo

Sei nuovi test core esercitano il contratto di produzione:

- Stop/Play con slot temporaneo, ordine, shuffle, ripetizione, contesto e checkpoint abilitato;
- voce conservata indisponibile, senza valutare la cronologia né aprire un altro file;
- ripresa in pausa senza ricaricamento del decoder;
- coda vuota con una sola risoluzione della cronologia e selezione corretta;
- cronologia assente senza mutare coda o decoder;
- richiesta storica rifiutata dalla disponibilità corrente, senza un risultato fittizio.

Il probe `ExternalControlsProbe` usa il vero `MediaController`, `MediaSession` e forwarder.
Conserva il player core silenzioso preesistente e svuota esplicitamente la timeline ExoPlayer
separata e mai preparata per riprodurre il confine di Stop. Verifica ripresa della coda,
rifiuto dell'indisponibile e fallback storico solo dopo Clear. **Non è una prova del decoder
audio o della riproduzione di file reali.**

I due nuovi casi `audio-overlap-focus` e `audio-manual-overlap-focus` usano invece le due
voci Media3 reali e il tono sintetico del probe esistente. Attendono entrambe le voci in
esecuzione prima della richiesta transitoria di AudioManager; verificano pausa di entrambe,
mancata riacquisizione del focus, nessuna ripresa automatica dopo il ritorno del focus o il
vecchio timeout e successivo Play esplicito. Il caso precedente `audio-manual-focus`, che
blocca il loader durante la preparazione, rimane invariato.

**Eseguiti dal writer:** lettura del diff e dei contratti Media3 risolti, controllo whitespace
e patch applicabili, manifest con hash. **Non eseguiti dal writer:** Gradle, test JVM,
compilazione dei probe, installazione APK o prove native. Dopo integrazione il coordinatore
deve eseguire il gate richiesto e `:androidApp:assembleDebug`; non dichiarare i probe superati
in assenza delle loro righe di esito nel log.

Invocazioni su una build debug installata, da eseguire una alla volta:

```sh
adb shell am broadcast -n dev.cmdrchara.songlass/.debug.FeatureProbeReceiver -a dev.cmdrchara.songlass.debug.FEATURE_PROBE --es case audio-overlap-focus
adb shell am broadcast -n dev.cmdrchara.songlass/.debug.FeatureProbeReceiver -a dev.cmdrchara.songlass.debug.FEATURE_PROBE --es case audio-manual-overlap-focus
adb shell am broadcast -n dev.cmdrchara.songlass/.debug.FeatureProbeReceiver -a dev.cmdrchara.songlass.debug.FEATURE_PROBE --es case audio-manual-focus
adb shell am broadcast -n dev.cmdrchara.songlass/.debug.BrowseProbeReceiver -a dev.cmdrchara.songlass.debug.BROWSE_PROBE --ez externalControls true
adb logcat -d -s SonglassFeatures:I SonglassExternal:I
```

La risposta del broadcast non equivale a un PASS: serve l'esito del probe. La QA nativa
dei blocchi 1/2 resta aperta, inclusi ascolto, focus/telefonate, Bluetooth/USB, Android Auto,
notifiche/widget e interazioni rapide su un dispositivo stabile. Nessuno screenshot o
risultato hardware viene aggiunto da questo handoff.

## Revisione indipendente e incremento v2: richieste asincrone obsolete

Il handoff v1 e i suoi sette sorgenti sono conservati separatamente nelle prove della
sessione. La revisione indipendente non ha individuato un altro difetto concreto nella
nuova cancellazione focus/overlap: entrambe le voci vengono messe in pausa prima di
trasferire il focus, i callback di una voce ritirata non hanno più un partner da riavviare,
e la pubblicazione è sospesa durante l'operazione. Questo è un risultato di lettura dei
sorgenti e dei callback risolti, non una prova audio nativa.

La stessa revisione ha trovato una ripresa tardiva ancora possibile. Dopo Stop, un Play
remoto può attendere una scansione; nel frattempo una pausa, Svuota coda o una nuova scelta
UI devono prevalere. Il precedente callback `onPlaybackResumption` continuava invece dopo
l'attesa senza rivalidare l'intento. Lo stesso confine era presente in `onSetMediaItems`.

Il solo fallimento del future non è sufficiente: nel bytecode risolto Media3 1.11.1,
`MediaSessionImpl$2.onFailure` chiama comunque `Util.handlePlayButtonAction`. Quel metodo
può preparare il player IDLE, cercare l'inizio se ENDED e chiamare Play. Anche il successo
esegue queste operazioni dopo aver applicato gli elementi. I percorsi moderno e legacy
di `onSetMediaItems` sono stati letti: usano listener direct/application-handler e
`postOrRun`/`postOrRunWithCompletion`, che proseguono nello stesso stack sul looper del
player. Le classi sono state estratte dagli AAR effettivi della cache, senza rete o nuove
dipendenze; hash e disassemblati sono conservati nelle prove di revisione.

### Contratto applicato

- `PlaybackController.beginAsyncPlaybackRequest()` registra l'intento sul thread owner,
  riconcilia un eventuale advance nativo già avvenuto e annulla i token di reconnect.
  Restituisce una nuova `transportIntentRevision`; la scelta asincrona non viene applicata
  prima della rivalidazione. La riconciliazione conserva il normale contratto degli advance.
- Il service usa questo token prima di attendere la libreria; immediatamente prima della
  selezione/ripresa richiede che sia ancora corrente. Una seconda richiesta anche soltanto
  pendente, una pausa già attiva, Stop o Clear rendono obsoleta la precedente.
- **Solo il future di `onPlaybackResumption`** avvolge i listener in uno scope del forwarder
  sul looper del player. Prepare, Seek e Play della sua continuazione del framework diventano
  conferme senza un secondo comando, sia dopo successo sia dopo fallimento/cancellazione.
  La Pausa resta un comando esplicito. Lo scope è ripristinato in `finally`, anche con
  annidamenti o eccezioni; una cancellazione da un altro thread rientra sul looper.
- `onSetMediaItems` restituisce invece il future normale. La review ha verificato che il
  suo completamento può sbloccare sincronicamente `ConnectedControllersManager.flushCommandQueue`:
  uno scope più ampio intercetterebbe anche un nuovo Play già accodato. Il successo moderno
  applica solo gli elementi già confermati dal core; il fallimento non riproduce. Il consumer
  legacy ha fallimento senza azioni e successo inline sullo stesso Main looper, dopo la
  selezione rivalidata. Non viene usata una fragile classificazione per versione del controller.
- `COMMAND_PREPARE` non è più pubblicizzato. Anche il relativo handler rifiuta l'operazione
  fuori dallo scope di conferma senza chiamare il decoder. `load`/`loadAt` preparano già una
  selezione validata; il nuovo Play da Idle/Error passa da `PlaybackController.resume` e
  dalla disponibilità corrente. Il Prepare diretto senza selezione non è supportato.
  Nel bytecode risolto, PlayFromMediaId/Search legacy entra con `SET_MEDIA_ITEM` (31),
  mentre la riproduzione verifica `PLAY_PAUSE` (1): non richiede `PREPARE` (2). La semantica
  di selezione/avvio di `onSetMediaItems` resta quella preesistente; non si aggiunge un
  percorso separato di preparazione in pausa.
- Non rimane un flag da consumare al prossimo Play: il nuovo comando volontario successivo
  al callback continua a funzionare. Sono coperti anche future già completati prima che
  Media3 registri il listener. La libreria conserva la scansione di processo condivisa:
  cancellare il singolo browser non cancella il lavoro necessario agli altri chiamanti.
- Il piccolo hook separato di MainActivity sostituisce la cattura passiva della revisione
  voice con `beginAsyncPlaybackRequest()`, così anche voice e controlli remoti pendenti
  condividono lo stesso ordine degli intenti. Va applicato al handoff accessi aggiornato,
  senza sovrascrivere altre modifiche di MainActivity.

### Test scritti per v2 e limiti

Cinque nuovi test core verificano cancellazione del reconnect senza IO, token distinti
fra richieste A/B/A, pausa finale anche se già in pausa, Stop/Clear e riconciliazione di
un advance nativo prima della notifica dell'intento. Insieme ai sei test del contratto
Stop/Resume di v1 e al test preventivo v3 descritto sotto, il handoff contiene **12 nuovi
test core**, eseguiti nel gate integrato riportato sotto.

`ExternalControlsProbe` usa ora anche l'helper asincrono di produzione con il vero
MediaController/MediaSession, un MusicSource controllabile e una scansione trattenuta da
un latch. I casi scritti sono pausa tardiva, Clear, selezione vecchia, richiesta voice
ancora pendente, cancellazione del caller da un altro thread e scansione fallita. Un latch
distinto attende la vera continuazione del framework, non soltanto il future della
scansione; ogni gruppo controlla anche che un successivo Play esplicito sia accettato.
Due ulteriori varianti accodano Pausa e Play durante una selezione sospesa, dopo successo
oppure dopo invalidazione della selezione da parte della UI. Una timeline nativa sintetica
non vuota forza il percorso Play diretto; un latch attende la ricezione dei due comandi
prima di rilasciare la scansione. Il controllo finale rileva lo scope troppo ampio che
avrebbe assorbito il nuovo Play durante il flush sincrono.

Altri casi del probe esercitano l'adapter reale con successo già completato, fallimento,
future già cancellato, listener annidati, listener accodato che lancia un'eccezione e
cancellazione off-main. Verificano che Prepare/Seek/Play di conferma non modifichino stato,
posizione o revisione e che il nuovo Play successivo funzioni. Il player core è Fake;
ExoPlayer fornisce una timeline sintetica mai preparata e un contatore intercetta Prepare
senza aprire file. Un caso distinto verifica Prepare non pubblicizzato, invocazione
diretta con URI nativa conservata e errore, nessuna chiamata nativa, rifiuto del Play
indisponibile e successiva ripresa core dopo una scansione valida. Questi casi non
sostituiscono una prova di focus o decoder.

La peer review v2 ha controllato anche il gate precedente a `onPlaybackResumption`:
`MediaSessionService.MediaSessionListener.onPlayRequested` restituisce un future già
completato su API 33+, il minimo supportato dal progetto. Il ramo di attesa notifica
presente solo su API 31/32 non è raggiungibile in Songlass e non richiede una nuova guardia.
Non è stata dimostrata una pausa reentrant applicativa nel select corrente: service e
osservatori usano il Main dispatcher normale, la notifica di intento annulla solo reconnect,
e il consumer legacy termina prima del successivo input sul looper. L'eventuale cambio di
questi contratti o della versione Media3 richiede una nuova verifica di questo adattatore.

**Verifiche eseguite dal writer v2:** revisione del sorgente, bytecode dei callback Media3,
controlli statici di diff/hash/patch. **Non eseguiti:** Gradle, test JVM, compilazione o
esecuzione dei probe, APK e prove hardware. I due probe focus reali e quello della
preparazione manuale restano distinti e non vengono dichiarati superati. Nessuna modifica
a dipendenze, UI, qualità grafica/audio, formato della coda o dati persistenti.

## Emendamento v3: indisponibile conservato con decoder già in pausa

La review del coordinatore ha rilevato un confine nel solo helper core: verificare
`current.isAvailable` dopo `resume()` è troppo tardi quando il decoder è ancora Ready e
in pausa. Se una scansione ha reso indisponibile la voce conservata, `resume()` può prima
impostare l'intento Play e solo dopo il controllo finale segnala l'errore.

`resumeForExternalPlayback` verifica ora la disponibilità della voce conservata prima di
chiamare `resume`, mantenendo anche il controllo finale sulla selezione risultante. La
cronologia resta esclusa quando esiste una voce corrente, anche se indisponibile. Nessuna
modifica viene apportata al decoder, al service o agli scope di conferma Media3 di v2.

Il dodicesimo test core prepara una voce Ready/in pausa, la rende indisponibile con
`refreshTracks` e invoca l'helper: attende l'eccezione e verifica stato completo del player,
generazione, coda, traccia aperta e contatore della cronologia invariati. È una regressione
causale del contratto core; **non dimostra che il percorso nativo sia stato riprodotto**.
Test scritto, non eseguito dal writer. Il handoff v2 e tutti i suoi sorgenti sono conservati
separatamente; v3 cambia soltanto helper, test e questo report.

## Risultati dell'integrazione osservati dal coordinatore

Il gate richiesto dal progetto, i test del design system e `:androidApp:assembleDebug` sono
terminati con exit 0. Sono stati usati toolchain/cache già predisposti e l'init script locale
che isola gli output generati in `/tmp/songlass-build-29795b3`; nessuna configurazione di
progetto o dipendenza aggiunta. Tutti i **556 input di build** hanno mantenuto lo stesso hash
prima e dopo l'esecuzione. Log `evidence/env/audit2-audio-followup-gate1.log`; XML e risultati
congelati in `evidence/env/audit2-audio-followup-862-gate1/`.

- **862 core / 110 suite +36 design system / 4 suite**; zero failures/errors/skipped.
- Lint **0 errori / 19 warning**; shared iOS Arm64 compilato; debug APK assemblato.
- Core compilato SHA-256: `2f7b8480a290caf8365c49a17315d40183f1229df5db4ffd8c08a4629bed97c0`.
- APK debug SHA-256: `23c22f48f4c75824d7b488befc666c74620520524b9f5cb5edd3efcd55fdbfed`.
- Controllo strutturale APK passato: CRC ZIP, 23 DEX contigui, intestazioni/tabelle/indici,
  40 classi richieste e nessun riferimento a un tipo Songlass privo di definizione.

La revisione indipendente ha controllato i confini dei callback Media3 v2 e l'emendamento v3,
verificando gli hash congelati. Non ha trovato ulteriori blocker nel perimetro esaminato.
Ha confermato che il nuovo test sull'indisponibile Ready/in pausa rileva causalmente il Play
anticipato del candidato precedente. La review è statica: non equivale all'esecuzione
dei probe Android, che rimane impossibile nella sessione AVD già fermata. Il hook voice
di MainActivity è assegnato al successivo incremento permessi/voice.
