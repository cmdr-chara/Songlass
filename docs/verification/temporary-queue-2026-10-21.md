# Coda temporanea — verifica del 21 ottobre 2026

Base remota: `af5ef38b4dc7f75fcd1410eea7cd16785c69174c`. Il blocco 4 estende
la coda immutabile esistente; non sostituisce decoder, shuffle o controller esterni.
Nessuna nuova dipendenza e nessuna modifica ai file audio.

## Contratto implementato

| Azione / situazione | Risultato |
|---|---|
| Aggiungi alla coda temporanea | Accoda al segmento temporaneo, prima della continuazione della raccolta |
| Riproduci dopo | Inserisce dopo il brano attivo, prima delle altre aggiunte in attesa |
| Fine di un'aggiunta | Consuma quello slot una volta e prosegue con la successiva; poi torna alla raccolta |
| Ripeti tutti | Ripete la raccolta originale; non reinserisce aggiunte consumate |
| Ripeti uno | Mantiene il brano attivo; Avanti manuale consuma l'aggiunta e prosegue |
| Selezione di un'altra aggiunta | Consuma le aggiunte saltate precedenti |
| Selezione di un brano della raccolta | Consuma l'eventuale aggiunta attiva e sposta quelle ancora in attesa dopo il brano scelto |
| Indietro da un'aggiunta | Torna all'ancora nella raccolta; mantiene le aggiunte successive |
| Svuota aggiunte in attesa | Conserva il brano temporaneo già in riproduzione |
| Torna alla raccolta | Elimina il segmento temporaneo e prosegue dopo l'ancora; alla fine senza ripetizione arresta |
| Nuova raccolta | Sostituisce tutta la coda, comprese le aggiunte |
| Shuffle / ritorno all'ordine originale | Conserva gli slot della raccolta e il loro ordine nascosto; le aggiunte restano distinte |
| File assente o identità conflittuale | Mantiene lo slot visibile come indisponibile; non apre il vecchio URI e lo salta nell'avanzamento |

Gli slot hanno ID propri: tre aggiunte dello stesso file sono tre occorrenze indipendenti.
Il riordino opera all'interno della raccolta o del segmento temporaneo; non sposta
un'aggiunta in riproduzione dietro quelle in attesa. Rimuovere l'ancora conserva la
continuazione della raccolta. Pausa e sleep timer mantengono le regole del controller.
Le aggiunte non attribuiscono ascolti al contesto dell'album/playlist interrotto;
il contatore del blocco 7 usa questo confine esplicito.

La coda rimane uno stato di sessione. Questo blocco non introduce una promessa di
ripristino esatto della coda temporanea dopo morte del processo. La ripresa Android
preesistente dell'ultima raccolta e i checkpoint per traccia restano contratti separati;
il backup esplicito continua a escludere la coda.

## Identità e scansioni concorrenti

`TrackAvailability` risolve una scansione completa, non la vista filtrata della libreria.
Un ID/URI ancora presente ma conflittuale non può aggirare la protezione cercando il
solo percorso. Un file reindicizzato può cambiare ID/URI soltanto con percorso unico e
metadata compatibili. Non è un fingerprint: una sostituzione con tutti i dati osservabili
identici resta indistinguibile senza leggere il contenuto.

I duplicati e l'ordine nascosto ricevono la stessa disponibilità. Il decoder già aperto
può terminare senza essere ricaricato dalla scansione; un nuovo comando esplicito usa
l'identità risolta. Un segnalibro catturato prima della reindicizzazione viene rivalidato
al click e ritrova lo slot della raccolta. Una selezione obsoleta non interrompe una
riproduzione sana. Dopo revoca dei permessi, una scansione iniziata prima della revoca
non può ripubblicare disponibilità tramite un risultato asincrono tardivo.

## UI e accessibilità

- Etichette IT/EN distinguono aggiunte e file indisponibili e spiegano il ritorno alla raccolta.
- Opzioni del segmento e menu delle righe riutilizzano `ActionSheet`, `ListRow`, `IconButton`
  e i token dei tre stili. Nessun ramo di tema nuovo nelle schermate.
- Sposta prima/dopo e Rimuovi sono disponibili tramite tap e azioni accessibili, oltre al drag.
- Il drag usa l'altezza misurata della riga; non presume più 60 dp con font ingrandito.
- Riduci movimento mantiene il proprio comportamento. La verifica visuale runtime resta aperta.

## Difetti trovati durante l'integrazione

1. La preparazione del successivo confrontava soltanto `Track`: duplicati consecutivi
   potevano consumare la preparazione senza riarmarla. Ora osserva lo slot della coda.
2. Ripeti uno e Ripeti tutti su una sola traccia non cambiano lo stato della coda:
   l'avanzamento nativo riarma esplicitamente il prossimo elemento già consumato.
3. Il riavvio da zero dopo reindicizzazione poteva conservare il vecchio decoder/URI.
   L'apertura esplicita ora adotta il file risolto e conserva la cancellazione del checkpoint.
4. Un test preesistente presumeva che selezionare la fine della raccolta scartasse
   le aggiunte in attesa. Conservata l'asserzione originale sulla fine di una coda normale;
   aggiunte asserzioni sul nuovo contratto e sullo svuotamento esplicito.
5. Revisione indipendente: un evento di avanzamento nativo accodato poteva arrivare
   dopo rimozione/riordino, etichettando il decoder come un'altra traccia. L'evento ora
   conserva ID dello slot e file effettivamente consumati. Se lo slot è stato eliminato,
   il controller carica davvero la continuazione modificata o arresta; non attribuisce
   la posizione del decoder entrante alla traccia uscente. Il token viene catturato
   prima dei callback nativi rientranti. Coperti anche duplicati e richiesta sleep tardiva.
6. Un'azione di riordino ancora visibile poteva usare indici precedenti al consumo di
   un'aggiunta, causando un errore fuori indice. Le azioni ora risolvono l'ID contro la
   coda corrente nel controller e rifiutano quelle divenute invalide.

## Test e build

Gate integrato completato: **516 test / 62 suite**, 0 fallimenti/errori/saltati;
lint Android 0 errori e 17 warning, shared iOS Arm64 compilato, APK debug prodotto.
Comando: `./gradlew -q :core:testAndroidHostTest :androidApp:lintDebug
:shared:compileKotlinIosArm64 :androidApp:assembleDebug`.

APK: 51.180.193 byte, SHA-256
`7c8a39c72f8adc9ba70854da99d0ba0f44e3d9bdf86aba94cce9bcd261609160`.
46 test aggiunti rispetto al gate correttivo del blocco 3. Il primo giro ha rilevato i
due casi descritti sopra; dopo la correzione il gate completo è passato. Log/XML locali
in `evidence/env/queue-*` e nelle directory dei risultati Gradle.

La successiva revisione indipendente ha aggiunto sette test con dispatcher accodato,
senza esecuzione immediata artificiale dei collector. Il gate è stato rieseguito per
intero dopo le due correzioni concorrenti; il conteggio riportato è quello finale.

Sono presenti test mirati su segmenti, inserimento, duplicati, riordino, rimozione,
shuffle, ripetizione, fine coda, sonno/pausa, prefetch nativo simulato, identità riusate,
file mancanti e reindicizzazione. Le prove JVM con `FakeAudioPlayer` dimostrano il
contratto controller/coda, non l'assenza di click o buchi sul dispositivo.

## Tentativo runtime e limiti

La build del blocco 3 è stata realmente installata sull'AVD AOSP API 34 (x86_64,
720×1280, SwiftShader, 2 vCPU / 2 GB), in un host privo di KVM e GPU. Un solo avvio
effettivo: boot in circa 7,3 minuti, poi ANR di System UI; dopo un tap su «Wait», ANR
del processo di sistema. Il lancio di Songlass è andato in timeout e il log contiene
anche un ANR durante l'avvio di PlaybackService. L'ambiente era già degradato, ma la
causa dell'ANR dell'app non è stata isolata. L'AVD è stato arrestato, senza cicli di riavvio.

Le due catture reali mostrano errori Android, **non schermate utilizzabili di Songlass**.
Sono state ispezionate visivamente; non costituiscono QA di UI, animazioni o audio.
Log/catture: `evidence/runtime/` nella sandbox, riepilogo `RUNTIME-2026-10-21.md`.
Non è stata ridotta la qualità grafica dell'app.

Restano aperti: sei combinazioni stile/aspetto, player e mini player, schermate e sheet,
font 150–200%, TalkBack, orientamento/dimensioni, processo/Activity, playback nativo,
focus/comandi esterni, Bluetooth/USB/Auto, ascolto gapless/crossfade e restore nativo.
La QA dei blocchi 1–2 resta separatamente aperta. Compilare iOS non prova un iPhone.


## Revisione successiva nel blocco audio

Il [report audio/uscite](audio-path-output-2026-10-21.md) documenta un ulteriore
confine concorrente: il controller riconcilia il join realmente avvenuto prima
di comandi e checkpoint, anche se il suo evento Flow è ancora accodato. Svuotare
le aggiunte pendenti conserva quindi la traccia temporanea già partita; sleep
richiesto dopo il join si applica alla nuova traccia. Rimozione esplicita, accordo
decoder/coda e pausa restano verificati. Il gate successivo comprende 553 test;
nessuna nuova prova nativa della coda è dichiarata.
