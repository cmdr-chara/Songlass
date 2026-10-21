# Recupero delle modifiche ai tag — 21 ottobre 2026

## Difetto verificato nel codice

Il precedente journal conservava soltanto URI e nome della copia originale. Dopo
un'interruzione `recoverPending()` riapriva quell'URI e sovrascriveva il contenuto
senza verificare che fosse ancora lo stesso file. Un ID MediaStore riutilizzato,
un file sostituito o il trasferimento dei dati dell'app potevano quindi indirizzare
il rollback verso un'altra registrazione. Il vecchio probe creava proprio un
journal privo di identità e accettava il ripristino su byte arbitrari: quella
aspettativa è stata sostituita con il rifiuto della scrittura e la conservazione
delle copie.

Questo report riguarda la correzione del recupero e il relativo percorso utente.
Non modifica i risultati storici dei probe sui formati e non attesta nuove prove
native dei tre stili, del MediaStore o dell'editor durante la riproduzione.

## Contratto implementato

Il journal versione 2 contiene un identificatore casuale dell'installazione, URI,
identità del descrittore originale e dimensione più SHA-256 integrale delle copie
`original-*` e `staged-*`. Il token locale risiede in `noBackupFilesDir`, viene
creato solo per una nuova transazione e non viene rigenerato durante il recupero.
Un journal senza versione, malformato, di un'altra installazione o privo delle
copie richieste non autorizza alcuna scrittura.

Per MediaStore il riscontro include dispositivo/inode e percorso del descrittore
aperto, oltre a volume, versione MediaStore, ID, generazione di aggiunta, data di
aggiunta, percorso relativo e nome del file. La corrispondenza del solo ID o del
solo token dell'installazione non è sufficiente. Il descrittore tenuto aperto e una
nuova apertura dell'URI devono ancora identificare lo stesso inode. I valori
mancanti o non confrontabili interrompono il recupero automatico. I `file://`
usati dai probe richiedono comunque dispositivo/inode e percorso canonico.

Prima di modificare la destinazione:

1. Il codice verifica journal, token e hash/dimensione delle copie private.
2. Controlla l'identità della destinazione senza aprirla in modalità di scrittura.
3. Riconosce un originale già integro o uno staged interamente committato senza
   riscriverli; in questi casi completa solamente la pulizia della transazione.
4. Per un contenuto parziale richiede che **ogni byte** sia spiegato da un solo
   confine: prefisso dello staged seguito dal suffisso originale non ancora
   sovrascritto, con una lunghezza compatibile con la copia sequenziale prima del
   troncamento finale. Byte estranei, regioni alternate e troncamenti arbitrari
   non passano questa verifica.
5. Ripete identità e verifica del contenuto sul descrittore aperto per scrittura.
   Registra durevolmente un'istantanea esatta dell'immagine parziale prima del
   rollback. Se anche il rollback viene interrotto, il successivo tentativo deve
   dimostrare un prefisso originale seguito dal suffisso di quella istantanea.
6. Verifica l'intero originale ripristinato prima di eliminare journal e copie
   della transazione conclusa. Se non può stabilire il risultato, conserva tutto.

Le copie vengono lette con buffer limitati a 64 KiB; non sono caricate interamente
in memoria. Una destinazione più grande di tutte le immagini private possibili
viene respinta prima di calcolarne l'hash. La staging copy e il journal sono
sincronizzati; dopo il commit atomico del journal viene sincronizzata anche la
directory prima della prima scrittura sul file musicale. Non si ricodifica audio,
non si ricomprimono copertine e non si introducono dipendenze.

`TagRecoveryRequiredException` espone motivi distinti per journal precedente o
invalido, installazione diversa, copia mancante/danneggiata, destinazione cambiata,
contenuto non spiegabile e transazione pendente per un altro file. La UI presenta
un messaggio di recupero utilizzabile, senza mostrare all'utente token o dettagli
interni. Errori del provider o del filesystem possono ancora risultare in un
errore IO generico; anche in quel caso le copie pendenti rimangono disponibili.

## Percorso utente per i casi ambigui

Il nuovo `TagRecoveryPanel(editor: FileTagEditor, ...)` è indipendente da una
traccia. È già integrato nell'editor dei tag e può essere inserito in una schermata
globale come Informazioni/Impostazioni, anche quando la libreria è vuota o il file
è scomparso. L'aggancio globale viene effettuato dall'integrazione principale.
All'avvio il vecchio tentativo di recupero segnalava un errore nel log e lasciava
proseguire l'app; il blocco riguardava le successive modifiche ai file. Il nuovo
percorso evita di lasciare l'utente con il solo errore e un editor inutilizzabile.

Il pannello permette di salvare un **archivio di recupero**, non promette un
«originale verificato e riproducibile». Lo ZIP contiene le copie riconosciute nella
directory, il journal anche se precedente o malformato e istruzioni in italiano
e inglese. Nessun file musicale originale viene aperto dal flusso di esportazione.

L'utente sceglie un nuovo documento ZIP con il selettore Android. Songlass richiede
un descrittore locale regolare e vuoto, aperto senza troncamento; un file esistente
non vuoto o un provider non adatto viene rifiutato prima della prima scrittura.
Ogni copia esportata è confrontata con il suo hash acquisito all'inizio; lo ZIP
viene sincronizzato, riaperto e confrontato per lunghezza esatta e SHA-256. Una
ricevuta persistente lega il documento verificato all'esatto insieme di copie e
journal. Un archivio vecchio non può chiudere una nuova transazione.

L'annullamento del selettore o della copia, una scrittura fallita, un controllo
fallito o la perdita del permesso non eliminano journal né originali. Un documento
incompleto può rimanere nella posizione scelta: Songlass non elimina URI esterni
che potrebbero essere stati riutilizzati dal provider. Lo stato dell'eventuale
selettore aperto conserva l'identificatore della recovery durante la ricreazione
dell'Activity; una copia interrotta deve essere ritentata. Nessuna operazione in
background viene promessa dopo l'uscita dalla schermata.

Dopo un export verificato compare una **seconda conferma esplicita** per chiudere
il recupero. Prima della chiusura viene riletto nuovamente il documento esportato
e ricontrollato l'insieme dei file privati. L'intera directory viene quindi
spostata atomicamente in
`noBackupFilesDir/tag-recovery-archives/<identificatore-casuale>`: gli originali
privati restano conservati e le nuove modifiche ai tag possono riprendere. Questo
passaggio non ripara né sostituisce il file musicale. Le istruzioni invitano a
estrarre e controllare le copie in una posizione separata e a ripristinarle con
il gestore file soltanto dopo avere verificato brano e destinazione.

L'esportazione può richiedere la scelta di memoria locale, per esempio Download,
se un provider remoto o di sola scrittura non permette le verifiche necessarie.
Il pannello mostra operazione in corso, annullamento dell'export, errore e nuovo
tentativo; usa `SettingsGroup`, `ActionButton` e `AppText` del design system, titoli
semantici e annunci di stato. Non introduce condizioni di tema, polling, animazioni
o trasparenze proprie. Le risorse italiane e inglesi restano separate dai testi
generali dell'app. Su iOS la capacità di export resta esplicitamente assente.

## Verifica integrata RELEASE08

Il gate finale pulito sul diff integrato ha completato **675 test core / 84 suite**,
zero fallimenti, errori o test saltati: 648 precedenti, **23 nuovi test tag** e
**4 regressioni prefetch**. Lint Android: **0 errori / 16 warning**; shared iOS Arm64,
APK debug/release e AAB compilati. SHA-256 APK debug finale:
`9416bfaa65a12538a29017bfbeeea32a9dd6cabebdff2eadfdbb36c9b35bea14`,
49.547.510 byte. Log finale: `evidence/env/release08-final-gate4-clean.log`;
iterazioni e artifact nel [report Android](android-release-readiness-2026-10-21.md).

Il coordinatore ha integrato il pannello anche in Informazioni senza dipendere
dalla disponibilità della libreria. `onFileWriteFailure()` invalida inoltre la
generazione delle scansioni già iniziate: un risultato vecchio non può riabilitare
file rifiutati, e il retry fresco appartiene allo scope del processo. Il callback
di scansione dopo un salvataggio verificato viene eseguito su Main.

Questo gate non esegue `TagEditorProbe`, SAF, MediaStore, decoder o UI Android.
I probe nativi predisposti e la matrice finale restano aperti.

## Verifiche aggiunte e stato dell'handoff originale

La tabella seguente conserva la provenienza della consegna del writer; la voce
"non eseguiti" è superata dal gate integrato qui sopra **solo per i test core**.

| Ambito | Evidenza disponibile in questo handoff |
|---|---|
| Decisione del journal, immagini complete e rollback | 6 test core aggiunti; esecuzione demandata al gate integrato |
| Prova del prefisso sequenziale | 8 test core aggiunti: lunghezze diverse, tutti i punti di interruzione su più buffer, byte alterati, regioni alternate, seconda interruzione, stream incompleti e overflow; non ancora eseguiti in questo worktree |
| Export/chiusura | 3 test core aggiunti: assenza di ricevuta, hash/lunghezza diversi, nuova recovery, documento revocato o modificato; esecuzione demandata al gate integrato |
| Selezione del file e barriera di scrittura | 4 test core sulla selezione corrente e 2 test con dispatcher accodato sul checkpoint prima del rilascio dei decoder; esecuzione demandata al gate integrato |
| XML/localizzazione | Parsing e parità di 22 risorse IT/EN, pluralità, placeholder e unicità controllati con script: superati |
| Diff | `git diff --check`: superato prima dell'handoff |
| API Android | Firme delle API di filesystem/journal controllate contro lo stub SDK installato; questo non è un test runtime |
| Gate del progetto e APK | Non eseguiti separatamente da questo writer; l'integratore esegue `:core:testAndroidHostTest :androidApp:lintDebug :shared:compileKotlinIosArm64` e `:androidApp:assembleDebug` sull'insieme finale |
| Runtime nativo, screenshot e hardware | Non verificati da questo intervento; nessun screenshot sintetico è presentato come prova |

Il probe debug `TagEditorProbe` conserva i precedenti casi di formati, copertine,
tag invalidi e descrittori. La sola sezione recovery ora prepara journal reali con
la stessa implementazione di produzione e inietta un'interruzione dopo la loro
scrittura durevole. Copia prefissi reali senza troncamento anticipato; include
commit parziale, seconda interruzione durante il rollback, commit già completo,
token di installazione diverso e file sostituito allo stesso percorso. I casi
legacy e JSON malformato richiedono esplicitamente che destinazione e originali
rimangano invariati e che la recovery sia ancora individuabile.

Il probe si rifiuta di iniziare se esiste già un journal pendente e tocca soltanto
fixture sintetiche private. Non elimina ricorsivamente directory di recupero. Un
caso fallito conserva le prove per l'ispezione. Comando disponibile su un ambiente
Android funzionante, **non attestato eseguito in questa verifica**:

```sh
adb shell am broadcast -a dev.cmdrchara.songlass.debug.BROWSE_PROBE --ez tagEditor true
```

## Riesame indipendente: file letto, bozza e decoder

Il riesame ha individuato altri due percorsi concreti da chiudere prima della
pubblicazione. Il form conservava soltanto i campi dei tag: un file A sostituito
prima di Salva da B con gli stessi tag poteva essere accettato come nuovo
originale. Inoltre, il recupero automatico poteva riscrivere il file senza passare
dall'esclusione dei lettori audio usata dal salvataggio ordinario.

`FileTagEditor.read()` restituisce ora `TagEditSnapshot`, separato dai dati
modificabili `EditableTags`. Il writer nativo emette una prova opaca legata alla
propria istanza, alla traccia scelta, all'identità del descrittore e alla lunghezza
più SHA-256 dell'intero file letto. Controlla anche che dimensione, mtime e ctime
restino stabili durante la lettura. Prima di richiedere apertura in scrittura,
creare copie o journal, Salva richiede la stessa prova; la ripete sul descrittore
aperto per scrittura e subito prima del commit. Anche la copia originale privata
deve coincidere esattamente con il contenuto letto dal form. Il digest usa buffer
da 64 KiB e controlli di annullamento, senza caricare l'audio in memoria.

La prova nativa non sostituisce la validazione della selezione nella libreria.
Il form e un callback di produzione verificano la più recente scansione completa,
riuscita e non filtrata: l'ID canonico deve avere un'unica corrispondenza e indicare
ancora lo stesso file. Un URI rimasto nella vecchia schermata dopo la
reindicizzazione non viene usato per leggere o scrivere la nuova registrazione
che occupa quella posizione. Il callback viene ripetuto dopo la lettura, prima
dello staging e dopo il digest finale; un permesso perso o una scansione in corso
o fallita non autorizzano il salvataggio. Il riscontro nativo controlla anche
nome, cartella, data di aggiunta e durata quando erano noti nella selezione. Gli
ID canonici dell'app non vengono confusi con gli ID delle righe MediaStore.

`TagEditSourceChangedException` produce un risultato visibile distinto. La bozza
salvata durante la ricreazione dell'Activity conserva una chiave di provenienza:
una nuova lettura di un file diverso non riutilizza silenziosamente i vecchi
campi. Il comando **Scarta la bozza e ricarica i tag** azzera tutti i campi e la
copertina scelta, aggiorna la libreria e riapre la traccia corrente con una nuova
prova soltanto se esiste un unico ID canonico corrispondente. Altrimenti torna
alla libreria per una nuova scelta. Non ripete indefinitamente la lettura del
vecchio URI e non trasferisce una bozza alla traccia reindicizzata.

Salvataggio e rollback ora usano lo stesso guard nativo basato sull'URI reale.
Prima del guard, `PlaybackController.prepareForFileWrite()` riconcilia un
eventuale passaggio automatico già avvenuto nel decoder e salva la posizione
della traccia effettiva. Questa manutenzione non simula un comando dell'utente.
Il guard rilascia i lettori attivi, in dissolvenza e preparati che corrispondono
all'URI; impedisce che il prefetch lo riapra durante la scrittura. Lo stato
pubblicato conserva posizione e intenzione di riproduzione mentre il decoder è
rilasciato. Pausa, seek, Stop o una nuova scelta durante l'IO rimangono validi alla
fine del guard; Stop non viene annullato dal ripristino del vecchio decoder.

Un ulteriore riesame ha verificato il percorso in cui la prova finale rifiuta una
sostituzione di A con B dopo lo staging, quando il guard ha già rilasciato A.
Il ripristino automatico nel `finally` avrebbe riaperto B sotto l'identità e la
posizione di A. Ora la riapertura dell'URI modificato e il riarmo del suo prefetch
richiedono che il blocco di scrittura sia terminato senza errori. In caso di
errore l'URI resta chiuso, il suo prossimo elemento preparato viene rimosso e una
nuova selezione su un URI diverso conserva i comandi ricevuti. La policy è
conservativa anche se un rollback è stato verificato prima di rilanciare
l'errore: nessuna ripartenza automatica dopo il fallimento. L'integrazione su Main
chiama `graph.onFileWriteFailure()` prima di esporre l'errore; il coordinatore
invalida la disponibilità delle aperture e dei segnalibri e avvia una nuova
scansione, per impedire anche un successivo Play basato sulla vecchia libreria.

Il rifiuto anticipato è coperto dallo stesso confine: il wrapper completo di
`read()` e `save()` intercetta soltanto `TagEditSourceChangedException`, dopo che
il mutex dell'editor è stato rilasciato, e chiama il callback sospendibile
`onSourceChanged` prima di rilanciare l'errore. In produzione il callback invalida
le vecchie disponibilità su Main anche se non si è ancora entrati nello staging
o nel guard. Il catch del guard esclude questo errore tipizzato, evitando una
seconda notifica; gli altri fallimenti del guard continuano a invalidare subito.
Le cancellazioni conservano il loro tipo e non vengono trasformate in modifiche
della sorgente. Il probe richiede una sola notifica per ciascun rifiuto anticipato
di lettura/salvataggio e acquisisce di nuovo il mutex nel callback, con timeout,
per verificare il rilascio del lock; include inoltre cancellazioni di entrambe
le operazioni senza notifica e senza scrittura.

Sono stati aggiunti sei test core, oltre ai diciassette del journal/export:
quattro casi sulla selezione corrente e sui fatti noti del file, e due casi con
dispatcher accodato che verificano il checkpoint dopo un passaggio fisico e di
una traccia in pausa. Il probe nativo prepara due WAV sintetici con tag identici
e un byte PCM diverso, prova sia la sostituzione dell'inode sia la modifica dello
stesso inode, e richiede rifiuto prima di staging/journal/guard senza alterare B.
Un altro probe copre esclusione URI e conservazione di pausa/seek/Stop/nuova
selezione; il recupero parziale richiede che il callback riceva l'URI reale.
Il probe del guard include inoltre rifiuto della prova con corrente e prossimo
elemento sullo stesso URI, errore durante il recupero di un elemento soltanto
preparato, nuova selezione su URI diverso durante il fallimento e Stop. Anche una
successiva riconciliazione del crossfade deve lasciare chiuso il prefetch fallito.

**Questi nuovi test e probe sono predisposti, non attestati eseguiti da questo
writer.** Il riesame ha controllato diff, riferimenti API interni e parsing delle
risorse; il gate integrato deve ancora compilare ed eseguire i 23 test core di
questa consegna. La consegna di un broadcast non equivale al superamento del
probe: occorrono i suoi risultati `PASS` e l'assenza di `FAIL` nel log.

## Riesame integrato: cancellazione e prefetch differito

Una notifica già dovuta per `TagEditSourceChangedException` poteva essere annullata
nel passaggio al dispatcher Main dopo la chiusura della schermata. Ora soltanto
questa notifica limitata usa `NonCancellable`; dopo il callback viene rispettata
l'eventuale cancellazione del chiamante. Le operazioni fallite originariamente con
`CancellationException` non vengono convertite in SourceChanged. Due nuovi casi
nel probe nativo preparano questo ordine per lettura e salvataggio; sono compilati,
ma la loro esecuzione Android resta aperta.

Il probe JVM del **sorgente reale AppGraph** ha inoltre riprodotto un difetto del
prefetch. `MainScope()` usa il dispatcher Main non immediato: fra invalidazione e
collector della coda, una traccia B già preparata poteva avanzare; un comando
sincrono successivo la adottava nonostante `isAvailable=false`. Prima del fix:
`loaded=8 queue=8 available=false`. Dopo: `loaded=7 queue=7 available=false`,
con A già aperta conservata e B non adottata.

La riconciliazione del prefetch è ora sincrona durante `refreshTracks` e Stop a fine
brano. Il collector rilegge sempre lo stato corrente e deduplica la stessa entry
prima di `setNext`; una vecchia emissione non riabilita un URI. Il riarmo forzato
per Ripeti uno/Ripeti tutto con una voce resta esplicito. Gli advance arrivati dopo
il confine devono riferirsi a una entry ancora disponibile. Quattro nuove regressioni
passano insieme alla suite precedente: **675 test core / 84 suite**, zero errori,
fallimenti o saltati. Nessuna asserzione preesistente indebolita.

Il probe AppGraph passa **16/16 scenari**, comprese le asserzioni sul disarmo
immediato prima del drain, scansioni obsolete e retry appartenente allo scope del
processo. Artefatti: `evidence/appgraph-jvm-2026-10-21/RELEASE08-BOUNDARY.md` e
`release08-prefetch-fixed-675/`. Core SHA-256
`7e0f7c187a7af83ff535ef7b0db9f78d31fa8b08fa78f245a16ed6983e3ee2bd`;
AppGraph SHA-256 `1374c3ff74eacec43f349c09d876006586fbfb1d99032577d2a5b4d7243daae5`.
Il player del probe è FakeAudioPlayer, MediaStore è una sorgente controllata e la
factory AutoEQ è isolata; non è una prova dei callback/decoder Android.

## Limiti e QA nativa ancora aperta

- Eseguire il probe sull'APK integrato e ripetere con arresto reale del processo,
  perché l'eccezione di fault injection dimostra un percorso di codice, non la
  durabilità fisica dopo perdita di alimentazione.
- Provare MediaStore con autorizzazione negata/revocata, ID riutilizzati, file
  rinominati, reindicizzati e sostituiti, storage rimovibile e riavvio del dispositivo.
  La policy è conservativa: un cambiamento di inode, percorso o metadati d'identità
  può richiedere export manuale anche per una registrazione apparentemente uguale.
- Provare export, annullamento, spazio esaurito, documento modificato/eliminato,
  nuova Activity e processo riavviato, provider Download/Documenti e provider che
  espongono pipe o accesso di sola scrittura. I test core non dimostrano il
  comportamento dei provider SAF né la persistenza dei permessi Android.
- Verificare il pannello globale con libreria vuota/file mancante e, nell'editor,
  la riapertura del form dopo la chiusura esplicita della recovery. Eseguire tutti
  i tre stili, chiaro/scuro, testo grande, TalkBack e navigazione Indietro.
- Provare il salvataggio con bozza aperta durante reindicizzazione, sostituzione
  con tag identici, ricreazione dell'Activity e attesa del consenso di scrittura.
  Provare recupero/salvataggio durante riproduzione, prefetch e crossfade,
  intercalando pausa, seek, Stop, nuova selezione, disconnessione audio e focus.
  I test core della barriera non dimostrano il comportamento dei decoder nativi.
- Le copie private archiviate sono conservate ma non dispongono di un nuovo
  browser interno dedicato; il percorso utente ordinario usa lo ZIP già esportato
  e verificato prima della chiusura. Cancellare dati o disinstallare l'app elimina
  anche le copie private: conservare lo ZIP resta necessario.
- Non si pretende di identificare qualsiasi sostituzione possibile attraverso
  metadati: la decisione richiede anche il contenuto completo della transazione.
  Modifiche esterne simultanee e difetti del filesystem restano una verifica
  nativa; non esiste un lock obbligatorio condiviso con tutte le altre app.
- Nessuna nuova dichiarazione di conformità, pubblicazione, sicurezza assoluta o
  assenza di bug deriva da questo intervento. L'esclusione dal backup Android
  generale è oggetto del blocco di preparazione alla pubblicazione coordinato
  separatamente; token e archivi chiusi usano già `noBackupFilesDir`.
