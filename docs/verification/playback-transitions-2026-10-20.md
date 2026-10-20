# Controlli precisi e transizioni — 20 ottobre 2026

Blocco 2 della [roadmap](../ROADMAP.md), a partire da `main`
`a795b8bdb55ff17370a9e519e0ee032cceca5604` (ricerca impostazioni già integrata).

## Stato della verifica

Implementazione completata. Test del core eseguiti sul candidato integrato; gli altri esiti
sono registrati nella tabella sotto. L’ascolto su hardware e la verifica grafica nativa restano
distinti dai controlli di compilazione e non sono dichiarati superati.

## Reference e scelte

- Letti `CLAUDE.md`, roadmap corrente e [studio Poweramp 1032](../research/poweramp-2026-10-20.md).
  Ispezionate le immagini [43-01](../../references/poweramp/study-2026-10-20/43-crossfade-settings-01.png)
  e [43-02](../../references/poweramp/study-2026-10-20/43-crossfade-settings-02.png): separazione fra
  avanzamento automatico e cambio manuale, valori espliciti in ms e condizioni di esclusione.
- Consultate le Apple HIG su [campi di testo](https://developer.apple.com/design/human-interface-guidelines/text-fields)
  e [fogli](https://developer.apple.com/design/human-interface-guidelines/sheets): etichetta persistente,
  tastiera coerente con il dato, validazione e possibilità esplicita di annullare. Scelto un editor
  nella pagina Riproduzione per conservare il contesto senza un’altra pagina quasi vuota.
- Riutilizzati i campi numerici e le primitive di Songlass: gruppi Liquid, superfici Material,
  campo nativo Miuix. Nessun codice o asset Poweramp/Apple copiato e nessuna dipendenza aggiunta.
- Il toolkit richiesto `cmdr-chara/codex-toolkit` reindirizza ora a `cmdr-chara/chara-toolkit`.
  Applicati routing minimo, proprietà esclusiva dei file, review delle consegne e verifica integrata.

## Contratti e compatibilità

- La chiave esistente `settings.crossfade_duration_ms` continua a configurare l’avanzamento
  automatico. Nessuna riscrittura della preferenza durante la lettura/migrazione.
- `settings.manual_crossfade_duration_ms` è indipendente e assente significa `0`, disattivato.
  Il backup v1 gestisce già il namespace `settings.`: nessun nuovo formato. Ripristinare un
  backup precedente ripristina anche il default manuale, senza ereditare il valore automatico.
- Gli editor accettano esattamente `0` oppure `250–12000` ms. Nessun arrotondamento o clamp
  dell’input non valido. La modifica del draft o la scelta di un preset non scrive preferenze
  finché non si conferma. Ricerca, rivelazione del controllo e annullamento non cambiano l’audio.
- Il cambio manuale ha un ingresso distinto dai caricamenti tecnici (ripristino, modifica tag,
  recupero da errore). Il controller seleziona già la nuova voce: un overlap manuale non deve
  emettere un secondo avanzamento automatico.
- Le due voci conservano EQ indipendente, ReplayGain del proprio brano e guadagni complementari.
  La durata salvata è una richiesta, non una misura della precisione temporale del decoder.

## Fade di Play/Pausa/Stop e seek: valutazione

Non aggiunti in questo blocco. L’overlap esistente usa aggiornamenti ogni 25 ms e posizione del
decoder uscente. Un fade breve al seek o alla pausa richiede ordinamento e cancellazione dei
comandi propri; una pausa per perdita di focus o scollegamento deve restare immediata.
Il ramo corrente conserva questi contratti. Un futuro fade breve richiederà prove mirate su
focus, comandi rapidi, stato delle due voci e ascolto reale prima di introdurre nuove opzioni.

## Verifiche sul candidato integrato

| Verifica | Stato |
|---|---|
| Policy crossfade e controller, inclusi eventi obsoleti e skip manuali | Passati: 25 test `CrossfadeTest`, 33 `PlaybackControllerTest` |
| Parsing, preferenze indipendenti, migrazione e backup | Passati: 2 test parser, 19 preferenze, 14 backup |
| Ricerca e destinazioni dei nuovi controlli | Passati: 13 test `SettingsSearchTest`; review statica UI senza difetti individuati |
| Core host test completo | Passati: 438 test in 55 suite, 0 errori/fallimenti/saltati |
| Lint Android | Passato dopo il fix focus: 0 errori, 17 avvisi preesistenti |
| Compilazione shared iOS Arm64 | Passata, task realmente eseguito sul nuovo codice condiviso; nessuna prova iOS runtime |
| APK Android debug | Compilato dopo il fix focus |
| Probe nativi | Focus inviato, nessun esito PASS/FAIL prima dell’ANR; automatico/manuale non eseguiti nel tentativo interrotto |
| UI reale nei tre stili, chiaro/scuro, tastiera e testo grande | Non convalidata: ANR sulla build precedente nell’AVD; nuovi editor ancora da provare |
| Diff integrato e confronto della base remota | Passati: 33 file del blocco, preimmagini identiche a `main`, nessun cambio dipendenze o asset |

## Limiti

L’host non espone KVM né un telefono collegato. Un AVD Android 14 API 34 con CPU/GPU software
non certifica qualità audio, precisione al millisecondo, prestazioni o comportamento di Bluetooth,
USB e focus su un dispositivo reale. TalkBack/VoiceOver e iOS runtime richiedono prove dedicate.
La demo iOS non acquisisce un motore audio nativo da questa implementazione condivisa.

## Copertura e prove ancora necessarie

I 18 test aggiunti coprono il confine comando manuale/load, i piani automatici/manuali, le
condizioni di esclusione, gli eventi obsoleti, il parser esatto, preferenze indipendenti, backup
precedenti e disponibilità della ricerca. I test del core non eseguono i decoder Android.

Il probe debug `audio-manual` usa un WAV sintetico in cache, un grafo isolato e preferenze
in memoria. Non modifica la libreria o le impostazioni dell’utente. Controlla allocazione
su richiesta, ingresso fermo durante preparazione, intento della sessione, overlap, pausa/
ripresa, cambio impostazioni durante overlap, avanzamento naturale, seek, skip rapidi,
preparazione fallita e rilascio. Il caso `audio` continua a coprire il percorso automatico.

Checklist nativa ancora aperta:

- [ ] Liquid Glass, Material Glass e Miuix in chiaro/scuro: valore/unità, editor compatto,
  tastiera numerica, Save/Done/Cancel e scorrimento quando compare l’IME.
- [ ] Salvare `1250`, annullare una bozza, rifiutare `249` e input non valido, disattivare
  una transizione senza cambiare l’altra; riaprire dopo riavvio.
- [ ] Cercare `ms`, automatico e manuale; aprire il bersaglio, uscire e tornare ai risultati,
  scorrere fuori e dentro l’editor senza perdere la bozza. Testo al 150% e lettore di schermo.
- [ ] Ascolto reale di transizioni automatiche/manuali con EQ e ReplayGain per brano,
  Ripeti uno, durate brevi/ignote, pausa/seek/stop e comandi ripetuti.
- [ ] Focus, scollegamento/ricollegamento cuffie, Bluetooth/USB, notifica, lock screen e Auto.
  Misurare qualità e prestazioni sull’hardware pertinente prima di certificarle.

## Revisione e correzioni

La revisione UI indipendente non ha individuato difetti nei percorsi bozza/ricerca/Indietro,
nelle chiavi indipendenti o nel backup. La revisione audio ha individuato un caso nella
preparazione manuale: Media3 può conservare `playWhenReady=true` durante una perdita
transitoria del focus, sospendendo però la riproduzione. Usare quel solo flag per continuare
il brano preparato poteva richiedere nuovamente il focus troppo presto. Il caso è stato corretto
con cancellazione in pausa, controllata anche all’avvio, al timeout e nella chiusura del passaggio.
La seconda revisione statica ha chiuso il rilievo senza ulteriori difetti individuati.
Il probe dedicato `audio-manual-focus` usa una richiesta temporanea reale di AudioManager e
trattiene il caricamento sul solo thread del loader; verifica mancata riacquisizione del focus,
nessuna ripresa al ritorno del focus/vecchio timeout e ripresa soltanto su Play esplicito.
La sua presenza nel codice non equivale a un’esecuzione superata.

## Ambiente e riproducibilità

Gate richiesto, con APK aggiunto e parallelismo limitato per l’host:

```bash
./gradlew :core:testAndroidHostTest :androidApp:lintDebug :shared:compileKotlinIosArm64 \
  :androidApp:assembleDebug --no-parallel --max-workers=2 --no-build-cache --console=plain
```

Toolchain JDK 17, Gradle 9.8.1 e versioni già fissate dal progetto. Il mirror locale conserva
i sorgenti di `main`, ma inizialmente conteneva artefatti di build del vecchio percorso: un
primo confezionamento jar ha incontrato un file temporaneo e DEX ha poi rifiutato riferimenti
assoluti al vecchio workspace. Il task jar isolato è passato e le sole cache DEX generate
sono state eliminate; il gate completo è poi passato, anche dopo la correzione del focus.
Il controllo è stato ripetuto dopo l’ultimo testo localizzato, con un worker e heap locali
limitati a 2 GB per Gradle e 1 GB per il daemon Kotlin; compilazione shared iOS nuovamente
eseguita, lint e APK passati. I test core già passati risultano up-to-date perché il core non
è cambiato. Nessuna modifica alle dipendenze o alle impostazioni di build versionate.

APK finale: 49.194.523 byte; SHA-256
`7729f09492fb333d005d2e3f7f29773883c29ef95e94d10120e979210594e5cc`.

I 17 avvisi lint sono preesistenti: ApplySharedPref, OldTargetApi, SwitchIntDef, UnclosedTrace,
ExportedService, DataExtractionRules, due RedundantNamespace e nove UseKtx. Confronto
con il report della base: identici ID, severità, messaggi e file. Non sono
convertiti in verifiche hardware o in una dichiarazione di qualità audio invariata.

Evidenze temporanee del lavoro: `/tmp/songlass-transitions-verification/` (log Gradle,
risultati sintetizzati, tentativi AVD e logcat); la sintesi verificabile resta in questo report.

## Pubblicazione

L’utente autorizza commit e aggiornamento diretto di `main` privato dopo i controlli.
La pubblicazione usa l’albero completo del remoto come base, conservando anche reference
e media non presenti nel mirror locale, e rifiuta un cambio inatteso dello SHA di `main`.
Autore e committer devono entrambi usare GitHub noreply: i valori sono controllati sul
commit creato prima di aggiornare il riferimento. Nessun force-push, riscrittura o cambio
di visibilità; la verifica dei metadati finali viene riportata nella consegna.

## Tentativo nativo nell’AVD

Android 14 / API 34 AOSP x86_64, 720 × 1600 a 320 dpi, CPU/GPU in software (SwiftShader),
nessun KVM e nessun telefono collegato. Il primo avvio (4 vCPU, 2 GB) termina in circa
234 secondi. Prima di installare il candidato, la build precedente mostra un dialogo ANR:
il log indica `executing service ...PlaybackService`, insieme a timeout di MediaProvider
e servizi telefonici. Il primo frame della vecchia MainActivity arriva dopo 2 min 11 s.
La cattura non costituisce verifica dei nuovi editor; i timeout diffusi non provano da soli
che l’app sia priva di problemi. L’emulatore termina poi con codice 137 durante i controlli
di build; la causa precisa non è stata accertata.

Secondo avvio limitato nel tempo, con 4 vCPU e 1,5 GB: boot completato in circa 246 secondi.
L’installazione in streaming scade dopo 60 secondi; il successivo trasferimento tramite file
termina con `Success` e installa l’APK finale. Non sono modificati file musicali o preferenze
di un telefono dell’utente. Il broadcast `audio-manual-focus` termina con `result=0`, ma non produce alcuna riga
`SonglassFeatures` PASS/FAIL. Il log completo registra un nuovo ANR di Songlass durante
`PlaybackService`, chiusura del processo e riavvio, insieme ad ANR dei servizi Bluetooth
e telefonici. Il successo del comando broadcast **non è un successo del probe**.
Il nuovo tentativo è interrotto al limite temporale; non vengono avviati altri probe
sullo stesso ambiente instabile. Il focus resta da verificare nativamente, come i casi
`audio-manual` e `audio`. La causa precisa dei timeout dell’app non è stata dimostrata;
non sono stati introdotti rimedi speculativi né ridotti effetti grafici.

| Prova nativa | Esito effettivo |
|---|---|
| Installazione APK finale | Passata con installazione tramite file |
| `audio-manual-focus` | Comando inviato; nessun esito del probe prima della chiusura del processo |
| `audio-manual` e `audio` | Non eseguiti in questo tentativo dopo l’instabilità osservata |
| UI dei nuovi editor nei tre look | Non convalidata |
| Qualità percepita, precisione acustica, prestazioni e uscite reali | Non misurate |
