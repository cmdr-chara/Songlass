# Audit 2 — identità e recupero dei testi importati

Data: 21 ottobre 2026. Missione limitata `AUDIT2-LYRICS`, base `c9e07b0ca767ebb04dde97204dd69845bbafe3b6`,
successiva alla pubblicazione del blocco 8 (`042d103aae39d30ac07b1f63e555fbe0942d16eb`).

## Stato delle prove

**Implementato, integrato e verificato automaticamente:** gate finale **793 test core / 99 suite**
e **36 test design system / 4 suite**, zero fallimenti, errori o skipped; lint **0 errori / 17 warning**,
shared iOS Arm64 e APK debug completati. I **52 nuovi test** sono compresi nel totale core; tre suite
esistenti sono aggiornate ai nuovi contratti senza indebolire la protezione dell'identità.
I **23/23 probe JVM del vero AppGraph** comprendono due nuovi scenari descritti sotto.
Il probe Android aggiornato è compilato, **non eseguito**; nessuna prova UI/SAF, audio hardware o
runtime iOS è attribuita a questa integrazione.

Controlli statici eseguiti: diff senza errori di whitespace, XML IT/EN validi, 30 chiavi nuove
identiche nelle due lingue, tutte le 30 risorse usate definite; nessuna dipendenza o asset aggiunto.
Il checkout contiene soltanto sorgenti tracciati, senza `references/`, `test-media/` o directory di build.

## Difetti confermati e correzione

1. Il vecchio repository salvava `lyrics.import.<URI>`. Un URI MediaStore riutilizzato poteva dare
   al file B il testo importato per A. Una reindicizzazione sicura di A poteva invece nascondere il testo.
2. Il vecchio export ricavava l'identità del testo dalla traccia che occupava **al momento dell'export**
   quell'URI. Un `SourceTrack` in un vecchio backup non prova quindi a quale file appartenesse il testo.
3. Il restore precedente eliminava testi in conflitto o in collisione di chiave. Mantenere un vecchio
   URI non occupato non bastava: l'indirizzo poteva essere riutilizzato in seguito.
4. Il callback del selettore confrontava gli URI; una risposta asincrona poteva aggiornare il brano
   sostitutivo. Il caricamento embedded/online non verificava l'attuale disponibilità del file prima
   e dopo l'I/O.
5. Una lettura dell'import persistente poteva restituire il vecchio documento anche se un import
   più recente veniva committato durante quella lettura. I ritorni immediati e finali ora verificano
   la revisione della cache; il test forza quell'interleaving senza ritardi o rete.
6. `EmbeddedLyricsSource` usava una `CancellationException` per un semplice mismatch ID/URI del
   decoder. Dopo un reindex verificato, il decoder ancora aperto poteva avere il vecchio URI e
   interrompere il caricamento senza risultato. Il mismatch ora significa assenza embedded;
   il fallback può proseguire. La vera cancellazione della coroutine resta propagata.
7. LRCLIB poteva accettare backoff enormi da `Retry-After` e decodificare byte UTF-8 malformati
   sostituendo caratteri. Il limite è ora un'ora, come AMLL; il decoder strict respinge risposte
   malformate. Anche la cache HTTP privata tratta i byte malformati come miss, senza toccare import.
8. La revisione indipendente della prima versione del nuovo host ha trovato una race di cleanup:
   dopo conferma, il riferimento al documento veniva azzerato prima del rilascio sospendibile. Una
   ricreazione seguita da una nuova selezione dello stesso URI poteva lasciare che il cleanup vecchio
   revocasse il nuovo grant. La versione 3 conserva URI/token/intenzione di cleanup fino alla fine e
   coordina acquisizione/rilascio con proprietari distinti per richiesta.
9. Una richiesta rifiutata prima di acquisire un'identità canonica conservava soltanto il titolo;
   Riprova non poteva ricostruirne un destinatario sicuro. Il ramo ora offre Chiudi e istruzioni per
   riaprire l'import dal brano verificato dopo la scansione, senza un pulsante di retry inefficace.

Le nuove scritture usano `lyrics.saved.v1.*`, un documento strutturato indipendentemente versionato.
La chiave del brano codifica in modo reversibile l'ID, senza hash o collisioni di separatori. Il record
conserva stato dell'associazione, ID/URI/percorso, titolo/artista/album, durata, data di aggiunta e
**documento originale integrale**. Nessuna normalizzazione di LRC, TXT o TTML.

Un'associazione `Canonical` può seguire soltanto l'ID verificato dal registro della sorgente Android.
Una reindicizzazione o un vero cambio di tag dello stesso ID conserva il testo. Un file sostitutivo,
che il registro identifica con un nuovo ID, non lo eredita. I chiamanti senza registro usano
`Observed`: devono conservare i fatti osservati di identità e posizione. Questo percorso supporta
fixture/demo; non viene presentato come prova hardware di identità.

## Dati storici e recupero esplicito

Tutte le chiavi storiche `lyrics.import.*` rimangono conservate, **senza associazione automatica**.
Né URI attuale, né ID, titolo o `SourceTrack` legacy vengono usati per attribuirle a un brano.
La sola lettura non migra e non elimina dati.

Nel pannello Testi, **Recupera importazioni** apre una lista dei testi conservati. L'utente sceglie un
record, vede il brano destinatario e l'anteprima delle parole, poi conferma **Usa per questo brano**.
Se esiste già un import per quella destinazione, l'azione esplicita diventa **Sostituisci con questo
testo** e spiega la sostituzione. Indietro torna alla lista; Chiudi abbandona senza modifiche.

La conferma è legata al valore esatto del record, alla selezione verificata e all'import di destinazione
mostrati in anteprima. Se uno cambia, il repository richiede una nuova revisione. Collegamento e
rimozione della vecchia chiave avvengono in un unico `KeyValueStore.replace`; il documento resta
integrale nella nuova associazione. Un errore lascia le copie precedenti secondo il contratto atomico
dello store. Dati danneggiati o non associati che occupano una chiave di destinazione vengono conservati
sotto una chiave di recupero, anziché essere sovrascritti da una nuova importazione.

Record incompleti, versioni sconosciute e documenti non analizzabili restano visibili come conservati,
senza tasto di collegamento che potrebbe attribuirli arbitrariamente. Il backup manuale li conserva;
l'utente può importare una versione corretta. Non viene finto un recupero di testo da un record
strutturato illeggibile. Il limite generale del backup e l'avviso esplicito di omissione dei testi
voluminosi restano applicabili.

## I/O, cancellazioni e disponibilità

`LyricsRepository` riceve un resolver puro `Track -> LyricsSelection?`. `null` nega sia la lettura del
file sia la richiesta di metadati a un provider. La selezione contiene il brano attualmente verificato,
l'indicazione di ID canonico e la generazione dell'accesso. Il repository verifica la selezione prima
e dopo le fonti sospendibili, prima di un fallback remoto e prima di restituire/cacheare un risultato.
Un vecchio risultato non viene pubblicato dopo sostituzione, perdita dell'accesso o cambio di generazione.

`selectionChanged()` invalida la cache e notifica il pannello senza polling. AppGraph lo
collega a inizio/fine scansione, invalidazione dell'accesso e restore. La UI scarta immediatamente
il risultato visibile appartenente alla vecchia revisione; anche la condivisione di quel risultato si
chiude. Un import arrivato mentre una sorgente è sospesa conserva la priorità e può evitare una
richiesta online superflua. Una revisione cambiata durante la lettura sincrona di un import o
prima di restituire un risultato dalla cache avvia una nuova consultazione, senza pubblicare il
valore superato. Le opzioni AMLL e la precedenza embedded/provider restano quelle esistenti.

Importazione e recupero della UI lavorano su `Dispatchers.Default`, con operazioni di storage
serializzate da un `Mutex`; controllano la cancellazione prima del commit. La compatibilità sincrona
`import()` resta per i chiamanti esistenti e rifiuta la scrittura se quel lock è occupato. Il restore
AppGraph usa `withImportWritesPaused` attorno alla propria transazione e ai reload, dopo i lock
`backupMutex -> refreshMutex`. Non occorre una seconda migrazione persistente dopo il restore.

Una consultazione normale legge soltanto la chiave deterministica del brano; non enumera l'intero
store, non scrive e non viene eseguita ad ogni tick. L'enumerazione e il parsing dei documenti da
recuperare avvengono solo aprendo quel flusso, fuori dal rendering, con controllo della cancellazione
tra i record. Il parser mantiene i limiti esistenti: 128 Ki caratteri, 5.000 righe e 20.000 intervalli.
Il codec limita anche i campi di identità, la dimensione complessiva e la lunghezza delle chiavi;
non alloca in base a lunghezze dichiarate prima di confrontarle con l'input effettivo.

Il controllo non può rilevare una sostituzione fisica del file che la sorgente Android non ha ancora
osservato. Non equivale a un digest del file audio, né a una garanzia su provider esterni o hardware.
Il confine richiesto è impedire l'accesso a indirizzi già dichiarati obsoleti/non verificati dalla
scansione e impedire la pubblicazione tardiva di risultati dopo tale confine.

## Backup e conferma

Il contenitore rimane `SONGLASS-BACKUP 1`; cambia l'allowlist con un namespace di valori versionati.
Le versioni precedenti di Songlass possono rifiutare le nuove chiavi: non è garantita la lettura di un
nuovo backup da una vecchia app. I vecchi archivi continuano a essere accettati in modo conservativo.

- Gli import legacy non contribuiscono più a identità inferite dall'URI attuale.
- Record nuovi correttamente associati si riconciliano con `TrackMatching`; la preview contiene già
  i fatti del destinatario e l'associazione canonica finale.
- Missing, conflitti, identità ambigue, chiavi incoerenti e record danneggiati conservano il documento
  come non associato. Questo stato rimane tale anche dopo un successivo export/restore.
- Le collisioni non scelgono un vincitore arbitrario e non eliminano il secondo documento. Le chiavi
  alternative di recupero vengono allocate deterministicamente nella preview.
- `BackupCounts.importedLyrics` include import collegati e conservati; `unavailableImportedLyrics`
  conta quelli senza associazione verificata. I testi non vengono conteggiati fra i riferimenti
  eliminati di playlist/storia/ricerca.
- La conferma include il nuovo conteggio e le entry finali. Un mapping cambiato richiede una nuova
  preview prima di qualsiasi snapshot o modifica dello store di destinazione.
- Il limite di 16 MiB e l'omissione dichiarata dei testi troppo voluminosi coprono entrambi i namespace;
  non troncano i documenti e non eliminano gli originali dallo store.

## Copertura automatica scritta

| Suite | Casi nuovi | Contratti |
| --- | ---: | --- |
| `ImportedLyricsIdentityTest` | 13 | Registro reale: URI/ID riciclati, reindex/tag edit; legacy; anteprima/annullamento; collisione con import recente; errore atomico; sostituzione durante conferma; gate I/O; risultati locali/remoti obsoleti; preservazione record danneggiato; nessuna enumerazione/scrittura sui load normali e lock restore |
| `ImportedLyricsCodecTest` | 4 | Unicode, documento originale e null; troncamento/versione/lunghezze non canoniche; sovradimensionamento; chiavi senza collisioni |
| `ImportedLyricsBackupTest` | 10 | Legacy senza identità inventata anche con SourceTrack fuorviante; remap finale in un commit; missing/conflitti/ambiguità; stato non associato persistente; collisioni; record malformati/ignoti; testo strutturalmente valido ma non analizzabile; nuova conferma; omissione esplicita su entrambi i namespace |
| `LyricsImportRequestTest` | 9 | Richiesta canonica ripristinabile; rifiuto di stato malformato/non canonico; attesa della scansione; destinatario originale; URI riutilizzato; nuova conferma dopo cambio di generazione/testo; preview/annullamento senza scrittura; errori typed; retry del commit; copia danneggiata conservata |
| `LyricsTransportPolicyTest` | 7 | Backoff numerico/date e overflow; valori negativi/malformati; Unicode valido; UTF-8 troncato, overlong, surrogate e fuori range; limite esatto dei byte |
| `LyricsReadGrantsTest` | 9 | Acquisizione/rilascio serializzati con callback differite; nuovo proprietario dello stesso URI; vecchio cleanup tardivo; acquisizione durante cancellazione; token ripristinato; proprietà salvata; grant preesistenti e documenti distinti |

`WordLyricsProbe` aggiunge **16 verifiche native scritte, non eseguite dal writer**: trasporto LRCLIB
con connessione finta (limite dichiarato/effettivo, UTF-8, redirect, endpoint), parser HTTP-date,
cache malformata e riscrittura, due mismatch embedded che raggiungono il fallback, cancellazione
reale che lo impedisce. Il piccolo ExoPlayer del probe non prepara audio. Nessuna richiesta live
fa parte di questi nuovi casi. Non sono test JVM e non provano da soli il lifecycle del picker.

`LyricsRepositoryTest` sostituisce l'aspettativa obsoleta «stesso URI = stesso testo» con persistenza
del documento e rifiuto di un cambio d'identità non verificato. I test nuovi con `TrackIdentityRegistry`
coprono il vero reindex sicuro. `TrackRemapTest` mantiene le verifiche per favoriti, playlist, storia e
ricerca, e richiede ora conservazione integra/inattiva del testo in conflitto. Il fixture di
`DataBackupTest` dichiara esplicitamente il resolver canonico che il prodotto configura su Android.

## Selettore Android e conferma dell'import

`LyricsImportHost` registra il selettore **incondizionatamente nella radice comune**, dentro il tema
ma fuori dal player e dalla pagina Testi. Il vecchio `AppState` riparte con player chiuso dopo una
ricreazione: lasciare la registrazione nella sola `LyricsPane` avrebbe perso il callback, anche
salvando il Track. Il nuovo hook App è fornito separatamente.

La richiesta cattura soltanto un'identità canonica verificata. `rememberSaveable` conserva i fatti
limitati della richiesta, un token per la registrazione e il riferimento al documento; non mette
nel Bundle il testo importato o il precedente testo salvato. Una selezione successiva usa un'altra
registrazione (`key(token)`), e il callback controlla comunque il token corrente: un risultato
vecchio dopo Annulla non viene associato a una nuova richiesta. Non esiste fallback al brano corrente.

Il risultato usa `OpenDocument`. Il callback salva subito URI e token senza I/O: un'Activity
ricreata mentre l'acquisizione è sospesa non perde anche il risultato del selettore. Il coordinatore
`LyricsReadGrants` serializza acquisizione e rilascio e associa i proprietari attivi a ciascun URI;
una nuova richiesta dello stesso documento impedisce al cleanup vecchio di revocarle l'accesso.
Ripetere lo stesso token dopo ricreazione non crea un secondo proprietario. Le operazioni Android
sui permessi avvengono in IO, prima della lettura del testo, anche se la libreria è ancora in scansione.
Un grant già posseduto dall'app al di fuori di questo flusso non viene rivendicato né rilasciato.

URI, token, proprietà e intenzione di cleanup restano in `rememberSaveable` fino al completamento
del rilascio dopo conferma/annullamento. Fine e nuova selezione non sono disponibili durante quel
cleanup. I token dei callback obsoleti e i callback duplicati vengono rifiutati prima di acquisire
un grant. I nove test del coordinator verificano soltanto l'ordine e la proprietà con callback
controllate: non simulano Android come prova di permessi reali o di ricreazione del processo.

URI non content, troppo lunghi, nomi/formati non ammessi e dati oltre 128 KiB non vengono importati.
Lettura a blocchi, parsing e scritture non sono eseguiti nel rendering. Le letture controllano
cancellazione e decodifica UTF-8/UTF-16 rigorosa; non modificano il documento selezionato.

Dopo ricreazione l'host attende una scansione completa valida prima di leggere il documento,
ricostruisce l'anteprima e mostra **il destinatario originale** e le parole. Importa richiede una
conferma esplicita. `confirmImport` confronta selezione/generazione e valore esatto da sostituire
sotto lo stesso mutex usato dal restore; un nuovo import o un restore concorrente richiede un'altra
preview. Riprova aggiorna la libreria quando esiste una richiesta canonica già catturata ma il
destinatario è momentaneamente indisponibile. Se l'identità iniziale non può essere catturata, o lo
stato ripristinato è malformato, la UI spiega di chiudere, aggiornare la libreria e riaprire il brano;
non offre un retry incapace di recuperare il destinatario. Scegli un altro file permette di riprendere
un documento non leggibile; Annulla non chiama il commit. Un callback annullato
non scrive. Una conferma già avviata non viene descritta come un annullamento del commit.

Il contratto di salvataggio separato e registrazione incondizionata segue la documentazione
[Activity Result di Android](https://developer.android.com/training/basics/intents/result).
La decodifica comune usa l'opzione strict documentata da
[Kotlin `decodeToString`](https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.text/decode-to-string.html).
Sono scelte implementate e revisionate staticamente, **non una prova di ricreazione/process death**.
Alcuni provider non concedono grant persistenti o possono revocarli: in quel caso il documento resta
una richiesta da riprovare/sostituire, senza scritture sul brano errato. Un provider bloccato durante
una singola chiamata nativa di I/O può ritardarne il completamento: il limite dei byte non è una
misura di latenza del provider e non viene presentato come tale.
Grant persistente e salvataggio dello stato Android non sono una singola transazione: resta
aperta la prova di arresto forzato esattamente tra l'acquisizione del grant e il salvataggio del flag
di proprietà. In quel caso può restare un permesso non più rivendicato dal flusso; il codice privilegia
il non revocare grant di altri flussi e non importa parole senza una nuova conferma verificata.

## UI, integrazione e limiti aperti

Il flusso usa gli stessi `ListRow`, `SettingsGroup`, `ActionButton`, `IconButton`, tipografia e colori
dei tre design system, senza condizioni per stile. Il documento lungo è in una lista lazy; titolo e
pulsante Chiudi hanno spazio indipendente. Errori/stato usano live region; testo e azioni sono IT/EN.
L'anteprima è una modalità dedicata, coerente con il flusso di condivisione già presente e con le
[HIG sulle sheet](https://developer.apple.com/design/human-interface-guidelines/sheets) e sulla
[modalità](https://developer.apple.com/design/human-interface-guidelines/modality): una sola presentazione,
conferma esplicita, Indietro e uscita senza salvare.

Gli hook AppGraph e App vengono forniti separatamente al coordinatore (`AppGraph-lyrics-hook.patch`
e `App-lyrics-import-hook.patch`), rigenerati sul main corrente con le modifiche artwork, senza
modificare i file posseduti dal root. `LyricsImportHost(graph.lyrics, graph::requestLibraryRefresh)`
avvolge incondizionatamente il contenuto di `InterfaceTheme`. Il resolver AppGraph deve usare esclusivamente la scansione completa corrente,
accesso concesso, assenza di scansione/restore in corso e rifiuto di una selezione non canonica mutata.
Il callback non deve leggere mappe mutabili non sincronizzate del repository dei marker.

**QA nativa ancora aperta:** picker reale, annullamento e Activity/process death durante import/relink;
archivi vecchi/nuovi sul dispositivo; sei combinazioni stile/aspetto, font grande, TalkBack, Indietro e
contenuti lunghi; cambio traccia durante selettore e richieste online; accesso revocato durante lettura.
Nessuno screenshot mockup è usato come prova runtime. Nessun nuovo test hardware o avvio iOS è dichiarato.
La precedente instabilità dell'AVD resta il limite ambientale registrato dal coordinatore.

## Integrazione e prove eseguite dal coordinatore

Le 29 unità del manifest v3 sono state verificate per SHA-256 e integrate insieme ai due hook
AppGraph/App, preservando le correzioni artwork e trasporto già pubblicate. La review indipendente
ha corretto cleanup dei grant e retry senza identità prima dell'integrazione. I tre warning nuovi
ridondanti sono stati eliminati; nessun comportamento/test è stato allentato.

Gate finale: `:core:testAndroidHostTest :designsystem:testAndroidHostTest :androidApp:lintDebug
:shared:compileKotlinIosArm64 :androidApp:assembleDebug`. XML e risultato congelati in
`evidence/env/audit2-lyrics-793-final/`; log `audit2-lyrics-gate4-isolated-outputs.log`.

Il primo gate completo era passato; due riesecuzioni hanno poi incontrato file temporanei
D8/rsync spariti fra il task dex e il packaging. I log `gate2` e `gate3` sono conservati. La prima
rigenerazione del solo output D8 non era sufficiente: il secondo errore nominava esplicitamente
`.rsync-tmp/classes.dex`. Il gate finale usa un init script **esterno al repository** per collocare
soltanto gli output generati in `/tmp/songlass-build-29795b3`, fuori dalla directory sincronizzata.
Stessi sorgenti, test, plugin e dipendenze; nessuna disattivazione dei controlli Gradle. L'APK finale
è di 50.148.264 byte, SHA-256 `9fee9c45b54fba8f4ae85714f140ee47ded2d6a412138f2b85bbe6161750a301`.
Questo APK è compilato, non avviato nell'AVD.

Il runner JVM compila i sorgenti reali AppGraph/SampleLibrary e il core compilato, sostituendo solo
la factory piattaforma AutoEQ non esercitata; sorgente musicale controllata, registro canonico
reale, fake player core e store in memoria con guasti iniettati sono fixture dichiarate. Le 21 prove
precedenti restano invariate. Le due nuove verificano:

1. Scansione sospesa: lookup e conferma testi sono indisponibili e lo store non cambia. Al ritorno,
   il file reindicizzato mantiene il suo ID canonico e il testo; il sostituto al vecchio URI non lo
   eredita. La vecchia preview è rifiutata e soltanto una nuova revisione può salvare.
2. Ripristino reale AppGraph in attesa del mutex testi: l'import sincrono è rifiutato; una conferma
   vecchia accodata dopo il restore non vince. Il testo ripristinato resta integro, il gate e la
   sospensione marker vengono rilasciati, una conferma ancora vecchia non modifica lo store.

Risultato: **23 passati / 0 falliti**, in `evidence/appgraph-jvm-2026-10-21/audit2-lyrics-793/`.
Core SHA-256 `fa0d5327f3d4837a417230b0a5d9520ddef060f3b6bb7e57c7174f7bbc86a091`, identico al
core del gate finale; AppGraph SHA-256 `fa199c7ce0e7a92bd0c6c993c592c6114e22816d8ffcaa5b377e44afd1abe8ac`.
Questi risultati non sostituiscono le prove native elencate sopra. Il successivo audit del restore
sta esaminando separatamente le mutazioni di altri repository durante la transazione.
