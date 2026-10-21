# Audit dei flussi libreria, playlist e statistiche — 21 ottobre 2026

Seconda fase di QA, successiva alla roadmap. Incremento isolato dalla base
`c78bbe002cf67b9f02bd8d5af6da2a57f58bfaf2`, integrato dopo le correzioni M3U e il remoto trasporto `7d0baffb5b811fd5dda7c299f3c6c3d146fc2dd7`.
Nessuna nuova dipendenza, nessuna modifica ai file audio e nessuna riscrittura dei conteggi storici.

## Difetti confermati e correzioni

### Smart playlist: persistenza e percorso di recupero

Prima della correzione, nome e regole venivano scritti una chiave alla volta e l'indice per ultimo.
La cancellazione rimuoveva prima due valori e poi salvava il resto. Un errore intermedio poteva
lasciare una raccolta parziale sullo store, anche se lo stato osservato sembrava invariato.

Ora creazione, modifica e cancellazione preparano un solo batch `putStrings`; lo `StateFlow`
pubblica il nuovo elenco soltanto dopo l'accettazione del batch. Il caricamento usa un unico
`snapshot()` quando disponibile: un valore assente nello snapshot non viene ricercato con una
lettura separata che potrebbe appartenere a un'altra generazione. Rimangono invariati ID,
separatori, codec delle regole, normalizzazione, ordine e membership delle playlist esistenti.

La cancellazione esclude l'ID dall'indice e azzera nome e regole nello stesso batch. Le due
**chiavi vuote inattive** rimangono nello store; il contenuto eliminato non rimane nei loro valori.
Il caricamento non le considera e l'allowlist indicizzata del backup non le esporta. Questa scelta
evita due rimozioni separate o un commit sincrono Android dal callback UI. Non è stata introdotta
una pulizia generalizzata di dati preesistenti.

I guasti recuperabili mantengono la bozza dell'editor e mostrano un messaggio IT/EN con possibilità
di riprovare. La conferma di cancellazione rimane aperta quando il salvataggio fallisce. Entrambe
le operazioni controllano direttamente `isRestoringBackup.value` prima di scrivere; la UI spiega
l'attesa durante un ripristino. Un ID esplicitamente fornito a `SmartPlaylists.save` deve ancora
esistere: una vecchia bozza non può ricreare implicitamente una playlist eliminata o rimossa da
un backup. La creazione continua a usare `id = null`.

La conferma verifica anche ID richiesto e record corrente: l'ultimo nome memorizzato per
l'animazione di chiusura non può diventare l'azione di una successiva richiesta riferita a una
playlist assente. Se il record scompare il dialogo offre l'uscita, senza un'azione distruttiva.

Il fallback del `KeyValueStore` viene provato con un errore singolo, seguito da rollback possibile.
Non viene attribuita una transazione su disco a `SharedPreferences.apply()` o a `NSUserDefaults`:
su Android il batch aggiorna insieme lo stato in memoria e programma la persistenza; iOS mantiene
la serializzazione già presente nell'adapter. Crash/process death e guasti permanenti dello store
richiedono prove native distinte. Le repository conservano il loro singolo proprietario UI;
il batch non rende automaticamente atomici aggiornamenti concorrenti da più thread.

### Pagine non più disponibili

Una pagina di playlist utente o smart aperta in un'altra scheda poteva rimanere su un ID eliminato
o rimosso da un ripristino. L'operatore `?: return` produceva una superficie vuota. Anche un editor
smart obsoleto poteva tentare di salvare una nuova playlist invece di riconoscere l'assenza.

Un componente condiviso mostra ora titolo, spiegazione e collegamento Indietro. Si applica al
dettaglio utente, al dettaglio smart e all'editor smart senza cambiare le pile di navigazione.
Le primitive di design gestiscono i tre stili; nessun nuovo ramo di tema. Indietro nell'editor
chiude prima il menu locale o l'editor della condizione, conservando il comportamento della bozza.

### Export smart

L'export smart usava ancora `M3u.write(tracks)` nel callback Main: dopo l'introduzione delle regole
di sicurezza M3U, un percorso non rappresentabile poteva essere omesso senza riepilogo.

L'export smart condivide ora preparazione, riepilogo degli omessi, conferma, errore per risultato
vuoto, stato occupato e gestione Indietro con le playlist utente. La serializzazione M3U e la
risoluzione contro la scansione completa avvengono su `Dispatchers.Default`. Per le smart gli ID
richiesti sono **i membri visibili al momento dell'azione**, come definito dalle loro regole: non
si amplia l'export alle tracce nascoste dai filtri. Non viene creata una playlist utente persistente.

Prima di aprire il salvataggio si rivalidano accesso, scansione completa, assenza di ripristino,
snapshot delle tracce, regole, libreria visibile, storico, preferiti e lista visualizzata. Un cambio
durante preparazione/conferma richiede di riprovare. I contratti delle playlist manuali rimangono
gli stessi: membership memorizzata, scansione completa, riferimenti mancanti conservati e omessi
soltanto nell'export confermato. Dopo l'integrazione M3U più questo incremento, l'unica chiamata
applicativa di scrittura è `M3u.writePlaylist` nella pipeline condivisa; non rimangono callback UI
che invocano direttamente `M3u.write`.

### Statistiche al cambio periodo e giorno

Il timestamp precedente era memorizzato soltanto in funzione dello storico. Cambiare periodo
senza nuovi ascolti, o lasciare la pagina aperta oltre mezzanotte, poteva mostrare un intervallo
calcolato all'ora di apertura.

La pagina campiona l'ora quando cambia periodo o storico, quando torna in primo piano
(`ON_RESUME`) e al prossimo confine del giorno locale. `localDayStarts` fornisce già la mezzanotte
successiva tramite il calendario nativo, quindi non si assume una giornata sempre di 24 ore.
Il timer attende quel confine: nessun tick al secondo/minuto e nessun salvataggio periodico.
Lifecycle Compose è già risolto transitivamente dalla versione presente di Compose UI; non è
stata aggiunta una dipendenza. Cambio manuale dell'orologio/fuso senza eventi di lifecycle,
sospensione nativa e giorni di cambio ora restano nella verifica runtime descritta sotto.

### Indice delle tracce riutilizzato

`UserPlaylist.tracksIn` ricostruiva `library.tracks.associateBy(id)` per ogni playlist. Home e le
liste chiamano questo metodo ripetutamente sullo stesso snapshot: una libreria di N tracce e P
playlist generava P mappe di N elementi per risoluzione del gruppo.

`MusicLibrary` conserva ora una sola mappa privata ID → traccia del suo elenco visibile ordinato;
`tracksIn` esegue soltanto le ricerche degli ID richiesti. Non esisteva già un indice equivalente
riutilizzabile. Sono preservati ordine della playlist, riferimenti ripetuti, esclusione dei mancanti
e dei filtrati e, per input anomali con ID duplicati, la precedente scelta dell'ultima traccia
nell'elenco ordinato. Nessun ID viene riscritto. Il costo aggiuntivo è una mappa per snapshot,
anche quando non si apre una playlist; non è un cache globale né una copia delle tracce.

## Verifiche aggiunte e stato osservato

Scritti **9 test core**:

- 6 per batch accettato e formato invariato, guasti in creazione/modifica/cancellazione,
  rollback e nuovo tentativo, esclusione delle chiavi inattive dal backup, lettura di un solo
  snapshot e rifiuto di una bozza riferita a un ID rimosso.
- 3 per equivalenza di `tracksIn`, inclusi ordine, duplicati, librerie invertite/filtrate/vuote,
  metadati aggiornati e riferimenti storici conservati.

Il test del fallback usa un'implementazione esplicita di `KeyValueStore`, senza delegare
`putStrings` al backing store: il guasto percorre realmente le scritture individuali e il rollback.
Nessuna asserzione preesistente è stata indebolita.

Controlli eseguiti dall'autore dell'incremento: `git diff --check`, parsing XML, parità delle quattro
stringhe IT/EN e applicabilità delle patch dipendenti sul precedente handoff M3U. Il coordinatore ha eseguito il gate dopo integrazione e dopo la seconda revisione: **741 core /93 suite +36 design system /4 suite**, zero fallimenti/errori/skipped, lint **0 errori /17 warning**, shared iOS Arm64 e APK debug compilati. Non esiste una prova runtime
Compose per i nuovi stati UI in questa sandbox.

## Misure JVM comparabili

Harness scratch: `evidence/library-flows-audit-2026-10-21/PlaylistTrackJvmProbe.java` e runner
`run-playlist-probe.py`. Lo stesso sorgente viene compilato contro JAR core di produzione congelati
prima/dopo. Tre JVM nuove e seriali, heap 256 MiB, SerialGC e due processori dichiarati; timeout
di 60 secondi per fork. Dati sintetici da 1.000/10.000/50.000 tracce e 50 playlist di 101 riferimenti,
inclusi mancanti e ripetizioni. Si misurano separatamente costruzione dello snapshot e ricerche
riutilizzate, con wall time, CPU del thread e byte allocati. Un confronto con la precedente
risoluzione verifica contenuto e ordine prima delle misure; checksum e condizioni sono conservati.

Le misure non rappresentano frame time Android, dimensione heap trattenuta, scrolling Compose o
costo dei decoder. La creazione delle tracce sintetiche resta fuori dagli intervalli misurati.
Il confronto è stato eseguito dopo il primo gate integrato a 733 test, usando il secondo JAR
congelato. Non si attribuiscono miglioramenti percentuali al prodotto sulla base del solo codice.

Baseline effettivamente eseguito sul JAR congelato `audit2-after-680-classes.jar` (base c78):
tre fork terminati con exit 0; tutte le equivalenze e i checksum sono riusciti. Mediane dei
campioni, **per singola playlist** per le ricerche:

| Tracce | Lookup: wall ms | Lookup: byte allocati | Costruzione snapshot: wall ms | Costruzione: byte allocati |
| --- | ---: | ---: | ---: | ---: |
| 1.000 | 0,073979 | 49.752,64 | 15,146723 | 4.748.480 |
| 10.000 | 0,205990 | 467.040,64 | 49,694940 | 50.821.384 |
| 50.000 | 2,111099 | 2.525.760 | 308,709756 | 280.606.704 |

Log, CPU del thread, percentili, checksum e hash degli input sono in
`evidence/library-flows-audit-2026-10-21/before-c78/`. Si tratta del costo precedente,
non di un risultato dell'ottimizzazione. Non è stata misurata la memoria trattenuta dopo GC.

Il dopo è `after-733-core.jar`, SHA-256
`ae7c0801e64db8acca5d977da6a2ae06f06c293bcca48558ce02b20a0b873ad2`.
I tre nuovi fork seriali sono terminati con exit 0, senza Gradle/emulatore o altre misure avviate
in parallelo. Tutti i nove risultati dataset/fork hanno gli stessi checksum ordinati del prima.

| Tracce | Lookup wall ms prima → dopo | Byte per lookup prima → dopo | Snapshot wall ms prima → dopo | Byte snapshot prima → dopo |
| --- | ---: | ---: | ---: | ---: |
| 1.000 | 0,073979 → 0,014303 | 49.752,64 → 1.464,64 | 15,146723 → 13,637674 | 4.748.480 → 4.796.768 |
| 10.000 | 0,205990 → 0,006690 | 467.040,64 → 1.464,64 | 49,694940 → 41,747535 | 50.821.384 → 51.287.016 |
| 50.000 | 2,111099 → 0,009871 | 2.525.760 → 1.464,64 | 308,709756 → 267,308037 | 280.606.704 → 283.130.968 |

Il compromesso è esplicito: si costruisce una mappa aggiuntiva per snapshot (circa 2,52 MB di
allocazioni aggiuntive a 50k in questo harness), evitando di ricostruirla per ciascuna playlist.
Il costo del lookup rimasto dipende dai 101 riferimenti della playlist. Le mediane temporali
risentono anche di JIT e condizioni del processo: il valore a 10k inferiore a quello a 1k non
è una promessa di scalabilità inversa né un risultato di UI nativa. Dati completi di CPU,
percentili e condizioni sono in `after-733/` e `comparison.json` accanto al baseline.

## Seconda revisione dopo il primo gate

Il primo gate integrato ha superato **733 test core / 92 suite +36 design system /4 suite**,
zero fallimenti/errori/skipped; lint 0 errori/17 warning, iOS Arm64 e APK debug compilati.
La successiva revisione indipendente ha trovato due casi ulteriori, chiusi prima del push:

- `rememberUpdatedState` usa uguaglianza strutturale. L'export smart confrontava poi la lista
  con `===`: un tick poteva creare una nuova lista uguale senza aggiornare l'oggetto conservato,
  rendendo ogni export successivo falsamente obsoleto. Il confronto è ora per contenuto,
  mantenendo i testimoni di record, libreria, storico e preferiti. Un tick senza variazioni di
  membership non blocca l'export; un cambiamento effettivo richiede ancora una nuova revisione.
- Un ripristino poteva cambiare il record con lo stesso ID mentre una bozza era aperta.
  Il solo controllo dell'esistenza non proteggeva la versione ripristinata. La provenienza
  della bozza deve accompagnare i campi salvabili e venire rivalidata prima della scrittura;
  la correzione ora confronta il record originale completo e mantiene atomicamente baseline,
  nome, regole e campi della condizione nello stato salvabile. Il messaggio conserva la bozza
  e offre «Scarta bozza e ricarica» soltanto come azione esplicita. Nessuna sovrascrittura
  implicita del ripristino. [Contratti e otto test](smart-playlist-draft-follow-up-2026-10-21.md).


## Verifiche native ancora aperte

- Creare/modificare/eliminare smart playlist, riavviare il processo e controllare la persistenza;
  simulare errore di scrittura dove consentito e verificare che la bozza resti utilizzabile.
- Aprire lo stesso dettaglio in più schede, eliminarlo altrove e ripristinare un backup che lo
  rimuove; verificare stato esplicito e Indietro nei tre stili chiaro/scuro.
- Provare export smart e manuale completo/parziale/vuoto, file picker annullato, assenza di
  permesso, libreria aggiornata e backup avviato durante la preparazione/conferma.
- Lasciare statistiche aperte oltre mezzanotte, cambiare periodo senza ascolti, sospendere e
  riprendere l'app; includere fuso/orologio cambiati e giorni di 23/25 ore.
- Testo grande, TalkBack, menu/bottom sheet e dimensioni ridotte nei tre stili; verificare che
  messaggi, controlli e Indietro rimangano raggiungibili.
- Profilare Home e liste di playlist su Android con una libreria grande. La sandbox senza KVM
  ha già mostrato ANR di sistema/app; non è stato avviato un altro emulatore per questo incremento.

## Integrazione senza sovrascrivere incrementi precedenti

Il manifest dell'handoff distingue i file nuovi/modificati posseduti dall'incremento dalla patch
`m3u-dependent-slices.patch`. Quest'ultima modifica soltanto `UserPlaylist.tracksIn`, la pipeline
`PlaylistExport` e lo stato assente di `UserPlaylistScreen`, partendo dalla versione M3U congelata.
Non copiare versioni intere di questi tre file dalla base c78: si perderebbero batch e correzioni
M3U. `AppState.isRestoringBackup` è il prerequisito già assegnato all'integrazione M3U; nessuna
modifica di AppState viene consegnata qui.

## Gate finale e tracciabilità

Dopo entrambe le correzioni della seconda revisione: **741 test core /93 suite +36 design system
/4 suite**, zero fallimenti/errori/skipped; lint **0 errori /17 warning**, shared iOS Arm64 e debug
APK passati. I 17 test nuovi sono nove del primo handoff più otto sulla provenienza della bozza.
Log `evidence/env/audit2-library-flows-gate2.log`; XML congelati in
`evidence/env/audit2-library-flows-741/`. La misura comparabile resta quella del core 733: i file
MusicLibrary e UserPlaylist.tracksIn misurati non sono cambiati nei fix successivi della bozza/UI.
Non è stato eseguito un nuovo tentativo AVD. Le verifiche native elencate sopra restano aperte.
