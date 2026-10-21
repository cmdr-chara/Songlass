# Libreria, statistiche e identità dei file — 21 ottobre 2026

## Stato e perimetro

Blocco 7 implementato e verificato sul diff integrato: **648 test core / 78 suite**, zero
fallimenti/errori/skipped, lint 0 errori / 17 warning, shared iOS Arm64 e APK debug compilati.
Non è una certificazione UI o hardware.
Nessuna nuova dipendenza, servizio remoto o modifica automatica dei file audio.

| Inventario | Stato osservato |
|---|---|
| Funzioni preesistenti | Ricerca indicizzata, filtri, album/artisti/cartelle, playlist personali/intelligenti, statistiche, Home, Auto e backup v1 erano già presenti. |
| Lavoro nuovo | Categorie per album artist, anno e compositore; salto alfabetico; album in griglia/lista; regola di conteggio; inserimento e disponibilità playlist. |
| Correzioni d'integrazione | Ricerca impostazioni estesa, riferimenti dei file persistenti, errori di scansione con Riprova, riconferma del piano di restore, copertine risolte dalla libreria completa. |
| Verifica automatica | 648 test / 78 suite; lint 0 errori / 17 warning; compilazione shared iOS Arm64 e APK debug riuscite. |
| Verifica reale nell'app | Bloccata dall'unico tentativo AVD documentato nel report del blocco 3; nessuna schermata Songlass utilizzabile ottenuta. |
| Verifica hardware | Non eseguita: telefono, uscite reali, Auto, accessibilità e riavvio processo restano aperti. |

## Contratti delle nuove opzioni

### Categorie e ricerca

- Album artist usa il tag effettivo; non si deduce dal primo artista del brano. Anno deriva
  dalla data valida della traccia. Compositore usa crediti espliciti Media3/ID3/Vorbis/MediaStore.
  Dati mancanti producono uno stato vuoto comprensibile, senza crediti inventati.
- Ogni categoria ha identità stabile e gli stessi membri in Libreria, ricerca, Home/fissati,
  contesti di ascolto e browse Android. I filtri della libreria continuano ad applicarsi ovunque.
- Gli indici appartengono allo snapshot immutabile di `MusicLibrary`; non vengono ricostruiti
  per ogni riga. Il cache dei tag Android passa a v2 per acquisire i compositori.
- Da 50 elementi, le liste alfabetiche con più iniziali offrono un selettore esplicito;
  chiudere la pagina o aggiornare la libreria invalida il vecchio bersaglio. Riduci movimento
  usa lo spostamento immediato. Numeri/simboli hanno gruppo `#`, senza etichette surrogate troncate.
- `library.album_layout` seleziona griglia o lista. Le nuove preferenze sono persistenti e
  incluse nel backup; un backup precedente mantiene i default. Ricerca impostazioni: 24 destinazioni.

### Conteggio ascolti

- Tre criteri per i nuovi ascolti: 30 secondi oppure metà traccia (il minore, default), metà,
  oppure 90%. Durata ignota: 30 secondi. La scelta viene fissata all'inizio dell'occorrenza.
- Si conta progresso positivo realmente osservato in stato Ready e in riproduzione, limitato
  dal tempo monotono trascorso. Un salto, un punto di ripresa, una pausa o buffering non
  aggiungono tempo ascoltato. Un'occorrenza conta al massimo una volta; un seek normale non
  abilita un secondo conteggio. Ripartire volontariamente da zero crea una nuova occorrenza.
- Le aggiunte temporanee non vengono attribuite alla raccolta interrotta. Nessuna scrittura
  a ogni tick, nessuna reinterpretazione dei totali/delle date storiche; i byte delle voci
  storiche sono verificati anche nel round trip del backup.

### Playlist

- Inserimento all'inizio o alla fine, ordine dei nuovi brani conservato e duplicati ignorati.
  Il risultato distingue aggiunti, già presenti e playlist non più disponibile.
- Riferimenti nascosti dai filtri e file mancanti sono distinti. Una scansione fallita,
  incompleta o senza permesso non autorizza la pulizia dei mancanti.
- Rimozione dei mancanti previa conferma: l'insieme approvato viene catturato all'apertura;
  si elimina soltanto l'intersezione ancora mancante nell'ultima scansione completa. I file
  tornati, appena aggiunti o diventati mancanti dopo il dialogo non vengono rimossi.
- Eliminazione playlist confermata. Riordino visibile tradotto negli indici memorizzati per
  conservare i riferimenti nascosti; altezza proporzionale al testo e azioni accessibili Su/Giù.

## Identità, scansione e backup

La nuova `TrackIdentityRegistry` Android assegna ID applicativi prima di pubblicare una
scansione. I consumatori non devono ricavare un URI MediaStore da un numero. File rimossi
mantengono una voce storica, ID riutilizzati non acquisiscono dati altrui e reindicizzazione
richiede prove compatibili e univoche. La registrazione è duratura prima della pubblicazione,
senza scritture per scansioni invariate; errore/corruzione/capacità esaurita mantengono i dati.
Limiti e prove sono nel [report dell'identità](track-identity-registry-2026-10-21.md).

Una scansione fallita mostra Riprova in Home, Libreria, Cerca e nelle impostazioni pertinenti.
Conserva lo snapshot precedente; al primo avvio non viene descritta come una raccolta vuota.
Revoca del permesso e generazioni delle scansioni impediscono di riattivare URI obsoleti.
Fallimento o cancellazione invalidano il resolver dei nuovi avvii e dei segnalibri e disarmano
il successivo preparato, conservando il decoder già aperto e la raccolta visualizzata. Una
nuova scansione riuscita ripristina l'abilitazione. Ripartire da Ended non può riaprire un URI
indisponibile; un comando Play esplicito su Ended/Error disponibile funziona anche se il
player conserva `playWhenReady=true` dall'ascolto precedente.

Export e preview richiedono una scansione completa e controllano che snapshot e accesso non
cambino durante la codifica. Restore serializza scansione e scrittura; se l'intero piano
rivalidato differisce da quello esaminato, non scrive e mostra una nuova anteprima da confermare.
Il solo numero dei brani non è una prova di equivalenza: si confrontano identità della sorgente,
valori rimappati, conteggi, conflitti e riferimenti esclusi. La crescita irrilevante della
libreria non invalida un piano identico.

Il matching non tratta un percorso uguale come prova sufficiente contro metadati incompatibili.
I casi di segnalibri legacy/conflittuali e identità persistenti sono coperti da regressioni
dedicate. Non eliminare o riassegnare silenziosamente punti non risolvibili.

Il binding dei marker distingue Legacy, Canonical e Unresolved. La migrazione locale promuove
soltanto firme coerenti, scrive entrambe le collezioni atomicamente prima di pubblicare gli
indici e conserva ogni conflitto come indisponibile. Il contenitore backup resta v1; i valori
marker con binding usano un codec v2 limitato. Un restore verificato registra i fatti target e
Canonical nella stessa transazione, senza un secondo commit obbligatorio al reload.

Se due progressi storici convergono sullo stesso target, vengono conservati entrambi con fatti
e posizioni originali e binding Unresolved, senza sceglierne uno o bloccare l'intero backup.
I duplicati sono ammessi soltanto fra questi record inerti v2. La preview mostra separatamente
i punti e segnalibri conservati ma non collegabili, anche se altri dati della traccia risultano
abbinati; non li confonde con riferimenti eliminati. Nel dettaglio della traccia i marker
Canonical mancanti restano visibili, rinominabili ed eliminabili. Una selezione corrente usa
l'indice canonico, mentre l'avvio di un marker continua a richiedere la sua firma verificata.

## Revisione UI e limiti

Nuovi contenuti costruiti con `ListRow`, `SettingsGroup`, `SettingsChoiceRow`, `ActionSheet`,
`InfoSheet` e le pagine raccolta esistenti; nessun ramo di stile sparso nelle nuove schermate.
Stringhe inglesi/italiane, gruppi di scelta, nomi delle azioni e annunci di errore accessibili.
Indietro dalle opzioni libreria mantiene il nome della pagina madre Settings/Statistiche.
La revisione ha corretto anche uno slot finale delle categorie: Miuix lo ospita in un `Box`,
quindi numero e freccia senza contenitore si sovrapponevano per costruzione. Una `Row` esplicita
con spazio di 12 dp mantiene gli elementi affiancati in tutti i look. Correzione verificata
nel contratto del layout e in compilazione; confronto screenshot non disponibile.

Questa è revisione del codice, non analisi di screenshot delle sei combinazioni. Da provare:
Liquid Glass/Material Glass/Miuix chiaro/scuro, TalkBack, testo grande, nomi lunghi, schermo
piccolo/grande, liste vuote, picker e dialoghi, nuova scansione mentre una conferma è aperta,
Activity recreation/process death e interazione Auto. Nessuna riduzione di blur/rifrazione.

## Esecuzioni e difetti emersi nel gate

Prima esecuzione: 604 test, 2 fallimenti nei nuovi dati/aspettative di test. Il credito
«Hidden credit» conteneva esso stesso la sottostringa `de` usata per verificare il confine
tra titolo e artista; sostituito il dato con «Guest credit», conservando tutte le verifiche.
La ricerca «album layout» ammette anche ArtworkStyle tramite «album art» + «Cover layout»:
aspettativa precisa aggiornata ai due risultati nell'ordine corretto, senza cambiare il motore.
Nessuna asserzione preesistente disattivata e nessun test ignorato.

Il vecchio contatore basato sul solo playhead e i suoi quattro test sono stati sostituiti da
`PlayCounter.kt` e otto test del nuovo contratto: soglia, brani brevi, nessuna voce, cambio voce,
ripetizione volontaria, seek, pausa/buffering, progresso impossibile e clock. Il test precedente
che contava un salto diretto a 30 s non rappresentava tempo effettivamente ascoltato; ora sono
necessari campioni di progresso e tempo. Le quattro proprietà originali restano coperte senza
reintrodurre il conteggio dei seek.

Seconda esecuzione preliminare: **604 test / 73 suite**, zero failure/error/skipped;
lint zero errori, 18 warning (uno nuovo `UseKtx` nella modifica delle copertine, corretto
prima del gate finale), shared iOS Arm64 e APK debug compilati. Questa esecuzione precede
le ultime regressioni di trust dei segnalibri e non sostituisce il gate finale.

Nel gate esteso è stata corretta un'omissione del clock obbligatorio nel nuovo test di backup.
L'esecuzione successiva (631 test) ha segnalato il round trip preesistente delle playlist
intelligenti: la fixture condivisa comprendeva appositamente un brano di durata ignota per
verificare i filtri. Solo il round trip backup ora usa una copia locale a durata nota, mantenendo
tutte le asserzioni originali e la fixture ignota nei test dei filtri. Un test aggiuntivo verifica
che il backup con durata ignota mostri il conflitto e il riferimento escluso prima di scrivere:
non si allenta il matching per fidarsi di un ID occupato.

Un tentativo successivo è stato interrotto dall'infrastruttura durante la scoperta dei test:
Gradle ha osservato un percorso transitorio `.rsync-tmp` nel build output. Nessun test è stato
saltato o disabilitato; verificata l'assenza di un secondo build, il gate invariato è stato rieseguito con successo.

Un harness aggiuntivo, separato dai test Gradle, usa i veri `PlaybackController`,
`FakeAudioPlayer` e `PlayCounter` riproducendo il `combine` di AppGraph: **16 casi passati**.
Avanzamento A→B, Ripeti uno sullo stesso slot, ripresa non zero e avanzamento seguito subito
da seek, sui dispatcher Standard/Unconfined, con/senza un aggiornamento sincrono `setNext`.
Snapshot transitori sotto Unconfined non hanno guadagnato tempo ascoltato. Questo verifica
quegli ordini di eventi nel core; non certifica i callback e il clock del player Android.

Un secondo harness compila il **sorgente reale di AppGraph e SampleLibrary** con il core finale:
**12/12 scenari passati**. Verifica fallimenti di lettura/registro, migrazione marker fallita,
cancellazione e revoca, conservazione dello snapshot visualizzato ma rifiuto di nuovi avvii,
retry riuscito, backup indisponibile durante scan incompleta e piano cambiato senza mutazione.
La sola factory AutoEQ della piattaforma è sostituita per evitare UI/network: le logiche di
scansione, lock, backup, identità, marker e controller sono quelle di produzione. Store in memoria
e FakeAudioPlayer: non sono una prova MediaStore/SharedPreferences/Activity o hardware.
Core JAR SHA-256 `73b30bbd08336896b605d6cfd342e6bb748e518f11cb7fcc5aa1a21bc7e5d745`;
sorgente AppGraph `c923f0d116cb6b295f7bcd68a9c410f3185fdd9c777e4088153e3e4836d6da72`.
Condizioni, sorgenti e log: `evidence/appgraph-jvm-2026-10-21/lib07-final-648/`.

### Misure JVM comparabili

Tre processi JVM sequenziali per ciascun artefatto; JDK 17.0.20.1, heap 256 MiB, SerialGC,
due CPU dichiarate alla JVM. Stesso harness, seed, dataset e query. Store in memoria:
le misure non comprendono MediaStore, disco Android, frame time o decoder. Il dataset ha
12 brani/cartella-album, album artist e anno, lista compositori vuota. Indice + prima query:
60 costruzioni misurate dopo warmup; ricerca calda: 60 medie di batch, non tail latency singola.

| Operazione | Mediana baseline | Mediana LIB07 preliminare | Allocazione baseline → LIB07 |
|---|---:|---:|---:|
| Conteggio, 50k date / 10k ID | 4,280 ms | 4,143 ms | 10,639 → 10,639 MB |
| Indice + prima query, 1k tracce | 5,628 ms | 4,567 ms | 5,140 → 6,652 MB |
| Indice + prima query, 10k tracce | 60,431 ms | 68,245 ms | 58,189 → 72,548 MB |
| Ricerca calda, 10k tracce | 0,3694 ms/query | 0,4449 ms/query | 7.626,7 → 7.728 byte/query |

Le categorie e i campi cercabili aggiunti comportano lavoro misurabile: **nessuna affermazione
di miglioramento generale delle prestazioni**. L'indicizzazione resta fuori dal thread UI;
le allocazioni aggiuntive sono una voce dell'audit successivo. Il conteggio continua a scrivere
quattro stringhe / 1.214.136 caratteri per ascolto nel dataset massimo: costo preesistente da
valutare senza riscrivere i dati storici o inventare una misura di jank Android.

Artefatti misurati: baseline SHA-256
`af0966444d80407f868308795796fb4e2858e3f0953421375a1ba5f20579db85`,
candidato preliminare `63c33b687a5152f90eeaf2fafc558bc28afd211a7de9eb95b008800e749052f8`.
Log, harness e condizioni nella cartella di lavoro `evidence/library-jvm-2026-10-21/`;
pilot con cartelle errate esplicitamente escluso. I numeri descrivono questi artefatti,
non un confronto UI del telefono.

### Gate finale integrato

Comando eseguito tramite la toolchain locale JDK 17 / Gradle 9.8.1:

```sh
./gradlew -q :core:testAndroidHostTest :androidApp:lintDebug :shared:compileKotlinIosArm64 :androidApp:assembleDebug
```

**Risultato:** 648 test in 78 suite; 0 failure, error o skipped. Lint: 0 errori, 17 warning
preesistenti. Compilazione shared iOS Arm64 e APK debug riuscite. Risorse condivise IT/EN
verificate per parsing, unicità e parità. Il gate comprende anche la UI segnalibri aggiornata,
la preview dei punti indisponibili e i confini di scansione fallita/cancellata e ripresa Ended/Error.

APK debug: **51.420.659 byte**, SHA-256
`78ebffb40b1b4510c86f3cd6ecb6fa55adcf22e4b23af9daa34db488f8ca4f3c`.
Log locale: `evidence/env/library-final-gate4.log`; riepilogo: `library-final-result.json`.
Nessuna nuova prova runtime nativa è implicata da questo risultato.

## Audit successivo obbligatorio

Al completamento del blocco 7 restava da eseguire l'audit globale dopo il consolidamento Android.
Era già emerso il rischio dei testi importati memorizzati per URI, che potevano seguire un URI
MediaStore riciclato: il solo registro della libreria non correggeva quel formato. Il successivo
[audit dei testi importati](imported-lyrics-identity-2026-10-21.md) ha introdotto associazioni verificate,
conservazione dei record legacy senza associazione automatica e ricollegamento esplicito. Le prove
native restano aperte come indicato in quel report; il risultato non è attribuito al gate del blocco 7.
