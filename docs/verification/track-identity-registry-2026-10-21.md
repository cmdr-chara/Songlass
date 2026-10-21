# Registro delle identità dei brani — 21 ottobre 2026

## Stato e perimetro

Implementazione core integrata in Android e `AppGraph`, con gate finale superato: **648 test /
78 suite**, zero failure/error/skipped, lint 0 errori / 17 warning, shared iOS Arm64 e APK debug.
Le sezioni descrivono contratti, revisioni e prove; le annotazioni di consegna dei writer sono
storiche. Le verifiche native e la durabilità su iOS restano aperte.

File del sottocompito:

- `core/src/commonMain/kotlin/dev/cmdrchara/songlass/core/library/TrackIdentityRegistry.kt`
- `core/src/commonTest/kotlin/dev/cmdrchara/songlass/core/library/TrackIdentityRegistryTest.kt`
- `core/src/commonTest/kotlin/dev/cmdrchara/songlass/core/library/RegisteredTrackConsumersTest.kt`
- aggiornamenti circoscritti a `TrackAvailability`, `TrackMarkers` e `PlaybackController`, partendo
  dalle versioni correnti del ramo principale, per rispettare gli ID canonici;
- questo report.

Il registro non riscrive conteggi, playlist, preferiti o chiavi storiche. L'estensione descritta
nelle sezioni finali aggiunge un binding esplicito ai soli punti di ripresa/segnalibri, preservandone
i dati e isolando le identità dubbie. Non vengono modificati file audio, tag, URI di riproduzione,
dipendenze o il contenitore del backup manuale.

## Difetto e confine della correzione

Un ID numerico MediaStore identifica una riga della libreria di sistema, non un file in modo
permanente. Se A passa dalla riga 7 alla 42 e B occupa in seguito la riga 7, un riferimento storico
che conserva soltanto `"7"` può finire su B. I controlli di disponibilità che confrontano una
fotografia completa del brano aiutano coda e segnalibri, ma non possono ricostruire l'identità dei
vecchi riferimenti che contengono soltanto l'ID.

`TrackIdentityRegistry.canonicalize(rawTracks)` introduce il confine prima della pubblicazione
della libreria. Riceve la scansione originale, restituisce i brani nello stesso ordine e cambia
soltanto `Track.id`. Gli URI rimangono quelli correnti della piattaforma. Tutti i consumatori
successivi devono considerare l'ID dell'app opaco e aprire il file mediante `Track.uri`.

Alla prima scansione valida il registro conserva gli ID esistenti, per non alterare i riferimenti
storici. Anche una prima scansione vuota viene registrata. Da quel momento un file sconosciuto
riceve sempre un nuovo ID `songlass-track-<namespace>-<sequenza>`: non riceve nuovamente il proprio
ID grezzo. Il namespace casuale di 128 bit è persistito insieme al registro e separa le allocazioni
di installazioni diverse. Il semplice contatore globale sarebbe errato: un backup può mantenere
un ID mancante di un altro dispositivo e quel valore non deve coincidere sistematicamente con
il prossimo nuovo file locale. Il namespace non è una credenziale né una misura crittografica.
La sequenza non riutilizza ID canonici conservati o ID grezzi presenti nella scansione corrente.

**Limite della migrazione:** non esistono informazioni sufficienti per ricostruire retroattivamente
le identità dei riferimenti preesistenti a file assenti dalla prima scansione. Se un ID era già
stato riutilizzato prima dell'installazione di questa correzione, il registro non può stabilire a
quale file appartenessero i vecchi conteggi. Non vengono inventate associazioni o riscritti i totali.

## Contratti di corrispondenza

| Caso | Regola |
| --- | --- |
| Stesso ID grezzo e stesso URI | Percorso invariato, nessuna contraddizione fra date di arrivo note e durata compatibile. I tag devono restare uguali, oppure devono essere noti sia il percorso sia una data di arrivo invariata. |
| Modifica dei tag dello stesso file | Può cambiare titolo, artista e album senza perdere l'ID quando percorso, ID grezzo, URI e data di arrivo nota restano invariati e la durata non contraddice l'identità. La nuova fotografia dei tag viene salvata. |
| Reindicizzazione con ID/URI diversi | Percorso esatto univoco sia nell'intero registro storico sia nella scansione corrente, stessi titolo/artista/album, durata nota positiva con differenza massima di un secondo, identità non già assegnata. |
| Riutilizzo di ID per un altro file | Il solo ID non basta. Una contraddizione fra percorso, data o durata impedisce il riuso dell'identità; il nuovo file ottiene un ID opaco. |
| Percorso duplicato o ambiguo | Nessuna scelta del primo candidato. La corrispondenza mediante percorso non viene usata. Una corrispondenza esatta non ambigua può ancora conservare l'ID. |
| Più proprietari storici compatibili dello stesso ID/URI | La scansione fallisce senza salvare o pubblicare un risultato ambiguo. |
| File assente | L'identità rimane nel registro. Una scansione vuota non elimina le identità già note. |
| File che ritorna | Può ritrovare l'identità mediante le stesse regole conservative, anche dopo un riavvio. |
| Spostamento/rinomina con percorso cambiato | Il registro non deduce l'identità dal solo titolo o da somiglianze dei tag; senza un'identità dimostrabile secondo le regole precedenti viene creato un nuovo ID. |

La durata tollerata gestisce differenze di indicizzazione; non è un'impronta audio. Non è possibile
distinguere con certezza una sostituzione che riproduca tutti gli indizi disponibili di un file:
per esempio stesso percorso, tag e durata dopo una reindicizzazione. Il registro non legge né
calcola hash dei file audio e non promette identificazione fisica o crittografica. Percorsi duplicati
fra volumi vengono trattati come ambigui quando entrambi sono conosciuti.

## Persistenza, errori e prestazioni

Il registro usa soltanto `track_identity.registry.v1`, fuori dai namespace `settings.`, `library.`
e `home.` e fuori dall'allowlist dell'esportazione manuale. Il test del confine di backup verifica
esplicitamente che la chiave non venga esportata. L'importazione esplicita continua a rimappare i
riferimenti verso gli ID canonici della libreria del dispositivo di destinazione.
Un riferimento importato a un file assente, mai indicizzato su quel dispositivo, non può essere
riassociato automaticamente in futuro dal solo vecchio ID: il registro non importa identità
storiche dal backup. È necessario rivedere/ripetere l'importazione quando quel file è disponibile.
Il ritorno di file già conosciuti dal registro locale resta coperto dalle regole precedenti.

Il formato è versionato, con campi di lunghezza esplicita, numeri canonici e rifiuto di versioni
sconosciute, troncamenti, code aggiuntive, ID canonici duplicati, campi non validi e limiti superati.
Non viene riparato silenziosamente un registro malformato creando una nuova associazione.

Limiti espliciti:

- 100.000 identità, comprese quelle dei file assenti;
- 16.777.216 caratteri UTF-16 nel valore persistito;
- 4.096 caratteri per campo;
- sequenza positiva entro l'intervallo di `Long`.

Al raggiungimento di un limite la nuova scansione fallisce; le identità assenti non vengono
eliminate per liberare spazio. Questo privilegia la correttezza dei riferimenti rispetto a una
rimappatura non verificabile. Una futura gestione esplicita di archivi oltre questi limiti deve
preservare lo stesso contratto e non può consistere nell'espulsione automatica delle identità.

Una `Mutex` serializza gli aggiornamenti del singolo registro. Il chiamante deve usare un'unica
istanza per store e invocarla da un dispatcher di lavoro, su scansioni complete con accesso ai
file ancora valido. Non è un componente da richiamare a ogni tick di riproduzione.

Gli indici per ID/URI e percorso evitano confronti incrociati fra tutti i brani: il lavoro è
lineare rispetto alla scansione più le identità conservate, oltre ai caratteri decodificati e
codificati. Le copie e gli indici sono temporanei e limitati dalla dimensione del registro.
L'assenza di file, il riordino della scansione e variazioni di copertina/genere/artista album non
causano scritture. Una variazione degli indizi di identità richiede una sola scrittura del registro
per scansione, non una scrittura per brano.

Il nuovo valore viene scritto mediante `KeyValueStore.replace` prima di restituire qualsiasi
ID. Se l'operazione fallisce, il metodo non restituisce una nuova libreria e non mantiene una
sequenza avanzata solo in memoria. Il chiamante conserva la fotografia precedentemente pubblicata.
Il contratto richiede uno store transazionale e durevole: su Android `SharedPreferencesStore`
usa `commit()` sincrono e tenta il rollback su errore. I test usano uno store transazionale che
rifiuta la scrittura prima del commit.

**iOS:** l'attuale `UserDefaultsStore` usa la persistenza asincrona di `NSUserDefaults` e non offre
questo contratto di durabilità. L'integrazione iniziale è pertanto prevista per Android; prima di
abilitarla su iOS occorre un adattatore durevole e una prova nativa. La compilazione iOS del core
non sostituisce tale verifica.

## Verifiche preparate e risultati osservati

La revisione statica verifica che le sole mutazioni del registro riguardino la sua chiave e che il
risultato venga costruito dopo il ritorno della transazione. Sono stati preparati 20 test del registro:

- inizializzazione compatibile con gli ID storici e nessuna modifica delle altre chiavi;
- reindicizzazione A 7 → 42 e riavvio del registro;
- A reindicizzato insieme a B che riutilizza 7, in entrambi gli ordini di scansione;
- file assente, ID riutilizzato e ritorno successivo del file originale;
- prima scansione vuota e prevenzione del successivo riuso di ID legacy;
- modifica dei tag seguita da reindicizzazione;
- date di arrivo/durate contraddittorie;
- percorsi ambigui nello storico e duplicati nella scansione corrente;
- assenza di percorso o durata nota;
- proprietari storici esatti ma ambigui;
- scansioni uguali/riordinate e aggiornamenti che non devono scrivere;
- collisioni fra ID generati e ID già presenti;
- ID/URI duplicati o ID non validi nella scansione;
- registro malformato/versione sconosciuta/limiti/campi duplicati;
- fallimento della prima scrittura e di una scrittura successiva;
- esclusione del registro dall'esportazione esplicita;
- importazione reale di backup con riferimento mancante proveniente da un altro registro;
- rimappatura di un file già presente fra ID canonici di due dispositivi, senza alterare il registro.

Quattro test aggiuntivi attraversano il confine fra registro, disponibilità, controller e segnalibri:

- sostituzione con stesso percorso/tag/durata e diversa data di arrivo: vecchia coda indisponibile,
  nessuna ripresa o segnalibro trasferito, ritorno dell'originale e riproduzione del suo capitolo;
- reindicizzazione con ID canonico invariato: slot di coda e punti salvati preservati, decoder
  precedente distinto e riapertura dell'URI aggiornato su riproduzione esplicita;
- modifica di tutti i tag di visualizzazione senza perdita dei segnalibri o del punto di ripresa;
- rifiuto di ID canonici duplicati e mantenimento esplicito della modalità legacy preesistente.

**Stato esecuzione integrata:** tutti questi casi inclusi nei 648 test passati. Eseguiti
`:core:testAndroidHostTest :androidApp:lintDebug :shared:compileKotlinIosArm64 :androidApp:assembleDebug`;
nessuna prova runtime nativa deriva da questa compilazione.

## Integrazioni e verifiche native aperte

Il confine è integrato prima di `_allTracks` e della libreria filtrata, con protezioni di
generazione/permesso e conservazione della raccolta visualizzata in caso di errore. Resolver e
nuovi avvii vengono invalidati sino alla scansione riuscita. Export/import e browse ricevono le
stesse identità canoniche; `Track.id` documenta l'identificatore opaco dell'app.

Per librerie registrate, `TrackAvailability` e `TrackMarkers` ora non attraversano ID canonici
diversi con i propri fallback di percorso. Caso concreto: B sostituisce A allo stesso percorso,
con medesimi tag/durata ma nuova data di arrivo. Il registro attribuisce correttamente a B un nuovo
ID, ma il vecchio fallback di percorso potrebbe ancora risolvere la coda o un segnalibro di A su B.
Le API `TrackAvailability(tracks, stableIds)`, `TrackMarkers.setLibrary(tracks, stableIds)` e
`PlaybackController.refreshTracks(tracks, stableIds)` rendono esplicito questo contratto. Con
`stableIds = true` accettano soltanto un ID canonico univoco; una reindicizzazione conserva proprio
quell'ID anche se cambia l'URI. Il default `false` conserva la modalità legacy per piattaforme non
registrate e i relativi test. `Track.isSameFileAs` rimane rigoroso per l'identità del decoder aperto:
una nuova URI richiede ancora una riapertura su riproduzione esplicita.

La prima scansione vuota deve essere un risultato effettivamente riuscito. Il source Android
di partenza trasformava anche un cursore `null` in lista vuota; la versione LIB07 integrata
fa emergere quell'errore. Senza questa correzione, un errore
transitorio potrebbe consumare l'unica inizializzazione legacy prima che i file reali siano visibili.

La revisione ha inoltre individuato in `ArtworkProvider` un fallback numerico che ricostruiva
un URI MediaStore da `track.id` quando il brano non era nella libreria filtrata. Il fallback
è stato rimosso: il provider risolve soltanto dalla libreria completa. I percorsi di rendering
diretto player/widget richiedono ancora l'audit indicato nel report globale successivo.

Restano da provare su Android reale:

- reindicizzazione MediaStore e rimozione/rimontaggio di una memoria con playlist, conteggi,
  preferiti, ricerca, segnalibri e coda esistenti;
- riavvio del processo dopo il commit e durante una scansione cancellata;
- modifica effettiva dei tag e scansione successiva, inclusi timestamp MediaStore osservati;
- copertine di brani filtrati/assenti e richieste provenienti da browser multimediali;
- backup esplicito ripristinato su una libreria con ID canonici differenti;
- dimensioni e latenza comparabili del registro su una grande raccolta reale.

Nessuna prova hardware o misura prestazionale nativa è stata eseguita in questo sottocompito.

## Confine aggiuntivo: identità durante il ripristino manuale

La revisione successiva ha individuato una scorciatoia indipendente dal registro: `TrackMatching`
considerava sufficiente lo stesso percorso, sia per mantenere un ID sia per rimapparlo. Poteva quindi
trasferire preferiti, playlist o conteggi da A a B quando il file al vecchio percorso era stato
sostituito e titolo/artista/album/durata erano differenti.

La nuova regola del matcher richiede sempre titolo non vuoto identico, artista e album identici
(assenza `null` compatibile solo con la stessa assenza), durata positiva nota per entrambe le
fotografie e differenza massima di un secondo. L'assenza di tag opzionali non costituisce una prova;
titolo o durata sconosciuti non autorizzano la corrispondenza. Un percorso univoco localizza un
candidato, ma non prevale su indizi di registrazione contraddittori. Gli ID correnti duplicati
falliscono senza scegliere la prima o l'ultima riga. La URI può differire legittimamente fra
dispositivi e non viene usata da sola come prova d'identità.

Un ID occupato da un altro file non può riaccettare quel file mediante il fallback di percorso.
Può invece rimappare a un diverso candidato con percorso univoco e tutti gli indizi compatibili,
preservando il caso verificabile di due ID che si sono scambiati i file. Un ID invariato con
percorso rinominato resta riconoscibile solo se gli indizi di registrazione richiesti concordano.

**Compromesso esplicito:** il backup v1 non contiene una prova durevole di una modifica dei tag
effettuata sul medesimo file. Se quei tag contraddicono i dati salvati, il ripristino non presume
che si tratti di un semplice edit: mostra conflitto quando l'ID è occupato, oppure mantiene un
riferimento mancante quando l'ID è libero. Questo limite del ripristino fra dispositivi è distinto
dal registro locale, che conserva la continuità delle modifiche dei tag validate dopo il seed.
Il matcher continua a usare indizi conservativi, senza hash o promessa di identità crittografica.

Sono stati preparati otto test `TrackMatchingSafetyTest`: conflitti allo stesso ID/URI/percorso,
percorso univoco ma dati discordanti, dati sconosciuti, durata ai limiti, rimappatura sicura verso
un target diverso, ID/percorso duplicati, riferimenti ripetuti e un ripristino reale che non
trasferisce preferiti o conteggi al sostituto. Non sono ancora stati eseguiti.

Modifiche circoscritte ai test esistenti `TrackRemapTest`:

- la fixture di reindicizzazione modifica ora solo ID/URI mediante `copy`, conservando i fatti
  originali; prima il costruttore introduceva implicitamente titoli diversi come `Song 11`;
- l'asserzione che autorizzava tag contraddittori al medesimo percorso è stata sostituita con
  un'asserzione esplicita di conflitto, perché rappresentava il comportamento pericoloso corretto;
- le fixture di ambiguità e di due proprietari dello stesso target hanno metadati uguali, così
  dimostrano la gestione dell'ambiguità e non passano soltanto perché i titoli erano incompatibili;
- le asserzioni su rimappatura di playlist/storico/ricerca/testi e sugli ID scambiati rimangono.

Il contenitore di backup `SONGLASS-BACKUP 1` e il suo checksum non vengono modificati.

## Segnalibri: binding locale, migrazione e ripristino atomico

La modalità a ID stabili da sola non poteva distinguere due casi già esistenti:

- un record locale v1 di A conserva ID 7 e fatti di A, ma il primo seed del registro vede B a ID 7;
- il backup mantiene un segnalibro in conflitto sotto il suo vecchio ID, che sulla destinazione
  identifica già un altro file.

Le firme dei segnalibri contengono fatti sufficienti per rifiutare contraddizioni che lo storico
di soli ID non può ricostruire. `TrackSignature` aggiunge quindi `MarkerBinding`:

| Binding | Comportamento |
| --- | --- |
| `Legacy` | Firma v1, record importato mancante o dato privo di una verifica locale. In modalità registrata richiede ID univoco, stesso percorso noto (oppure entrambe le firme senza percorso e stessa URI), titolo non vuoto identico, artista/album compatibili e durate positive entro un secondo. |
| `Canonical` | Collegamento già verificato all'ID del registro locale o al target convalidato dal ripristino. Con ID stabili segue quell'ID univoco anche dopo reindicizzazione o modifica dei tag. In modalità non registrata il resolver continua a confrontare percorso e metadati. |
| `Unresolved` | Conflitto esplicito: ID, testo, metadati, posizione e titolo del segnalibro sono conservati, ma il record non si riapre automaticamente. Rimane inerte anche se in seguito ricompare un brano con tutti gli stessi campi, dopo una rinomina del segnalibro e dopo un ulteriore export/import. |

Il nuovo valore `v2|` aggiunge un campo di binding a ogni record. Il lettore accetta ancora `v1|`
come `Legacy`; quando tutti i record sono Legacy, l'encoder conserva esattamente il formato v1.
Restano i limiti di 2.500 punti, 10.000 segnalibri, 4.096 caratteri per campo e 16 Mi caratteri
per valore. Versioni/binding sconosciuti, campi mancanti, troncamenti e limiti superati non vengono
interpretati come dati validi. Non sono introdotti ID sintetici, hashing o collisioni artificiali
per rappresentare un conflitto.

Al primo `setLibrary(..., stableIds = true)`, le firme Legacy con file presente vengono promosse
a Canonical oppure isolate come Unresolved. Un ID assente resta Legacy, senza scritture. Gli ID
presenti duplicati non producono una scelta arbitraria. Le collezioni modificate sono codificate
e scritte nella stessa `KeyValueStore.replace` **prima** di pubblicare l'indice e lo stato dei
segnalibri. Un errore viene rilanciato e non pubblica mezzo aggiornamento. La prova preparata
simula un errore sulla seconda scrittura e usa il rollback reale del contratto di store; non
asserisce durabilità nativa non misurata. Le scansioni invariate non riscrivono il binding.

`reload()` applica lo stesso controllo ai dati locali legacy rispetto alla libreria già caricata,
anche mentre il chiamante sospende i normali checkpoint. Non attende una futura scansione per
chiudere il confine. I nuovi record creati sulla libreria registrata sono Canonical. Il checkpoint
di un decoder ancora caricato dopo la revoca dell'accesso conserva il binding già provato del
proprio punto esatto: non crea un secondo record Legacy e non degrada un'identità già verificata.
La scorciatoia di uguaglianza esatta esclude sempre Unresolved, anche per completamento/ripartenza.

### Ripristino e singola transazione

`DataBackup.preview` fornisce al codec una risoluzione distinta `Matched(target)`, `Missing` o
`Conflict`, senza nascondere la differenza dietro il fallback dei riferimenti mancanti. Per firme
Legacy, i fatti del segnalibro devono prima concordare anche con il `SourceTrack` esportato: un
vecchio punto non può prendere in prestito i fatti del nuovo occupante del medesimo ID. Senza
`SourceTrack`, un ID occupato è un conflitto; un ID libero è mancante.

Il match convalidato adotta i fatti correnti del target e il binding Canonical **nel piano di
ripristino**, prima di `apply`. Questo rende atomici dati e collegamento al target nella singola
transazione del backup. Il successivo `reload()` non richiede un secondo commit obbligatorio
che potrebbe fallire dopo un ripristino già applicato. La prova end-to-end preparata conta le
transazioni e confronta lo snapshot prima/dopo reload. Un endpoint che supera la durata positiva
del target per la tolleranza di indicizzazione di un secondo viene limitato a tale durata, senza
invalidare l'intero backup. Missing conserva i fatti originali come Legacy; Conflict li conserva
come Unresolved. Le risoluzioni sono deterministiche per la conferma del piano di ripristino.

`ValueCodecs.references` non esporta un riferimento di file per un marker Unresolved. Il valore
del marker rimane nel backup, ma non induce l'esportazione dei fatti di un sostituto con il suo
vecchio ID. Un ulteriore import mantiene il conflitto inerte anche quando esiste un `SourceTrack`
fornito da altre raccolte. Il contenitore esterno resta `SONGLASS-BACKUP 1`.

### Prove aggiunte e limiti

Preparati 12 test `TrackMarkersBindingTest`: prima migrazione con ID riciclato; percorso noto
discordante; identità senza percorso; migrazione una tantum e tag/reindex; assenza e ambiguità;
rollback di due chiavi senza pubblicazione; reload sospeso e fallito; conflitto al reload prima
della scan; nuovi record registrati con tag mancanti; checkpoint dopo revoca; fixture letterali
v1 e validazione v2; risoluzioni del codec senza trasferire fiducia estera.

`TrackMarkersBackupTest` passa da cinque a dodici casi: conserva roundtrip, impostazioni,
reindicizzazione, conflitti e validazione precedenti e aggiunge re-export del conflitto, spostamento
con target verificato senza secondo commit, Canonical mancante, discordanza fra Legacy e SourceTrack,
tag edit già verificato, assenza di SourceTrack e endpoint su target leggermente più corto.
Il vecchio confronto byte-per-byte dopo il primo import v1 verifica ora la normalizzazione
esplicita del binding e il roundtrip byte-per-byte delle successive esportazioni v2: tutti gli
altri campi, posizioni, titoli e impostazioni restano confrontati integralmente.

**Alla consegna del sottocompito:** `git diff --check` superato; revisione statica del callback
del writer backup eseguita. I nuovi test e il gate Gradle **non sono stati eseguiti da questo
writer**; devono essere eseguiti dopo l'integrazione di codec, matching e callback insieme.

**Costo da misurare:** repository e pubblicazione restano serializzati sul thread chiamante per
evitare corse con checkpoint/add/delete. La prima migrazione locale può serializzare e committare
fino ai limiti già esistenti sul thread principale; non sono dichiarate latenze o percentuali
misurate. Va misurata su una raccolta reale prima di progettare un'eventuale migrazione in due
fasi. Le scansioni senza cambiamento del binding non scrivono. Restano aperte migrazione nativa,
interruzione reale del processo durante il commit, limiti OEM e durabilità iOS.


## Verifica integrata finale

Il parent ha integrato registro, marker, backup e UI: gate completo e APK debug passati con
**648 test / 78 suite**, zero failure/error/skipped, lint 0 errori / 17 warning e shared iOS Arm64.
La revisione aggiuntiva ha coperto due progressi storici che convergono sullo stesso target:
sono conservati tutti come Unresolved con fatti e posizioni originali. Duplicati ammessi solo
in questi record inerti v2, unicità mantenuta per quelli apribili; migrazione sempre atomica.
La preview mostra marker/progressi indisponibili separatamente dai riferimenti eliminati.
Le nuove API per selezione corrente e display mantengono visibili i segnalibri del file assente,
senza rendere riproducibile un record Unresolved. Nove test aggiuntivi coprono questi contratti.
Dettagli di gate, correzioni ai dati di test e limiti nel [report libreria](library-options-2026-10-21.md).
