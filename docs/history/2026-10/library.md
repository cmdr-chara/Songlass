# Libreria e integrità dei dati

Estratti storici di ottobre 2026, revisione `71268b7`. [Indice e differenze rispetto a main](README.md).

## Registro delle identità dei brani — 21 ottobre 2026

### Difetto e confine della correzione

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

### Contratti di corrispondenza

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

### Persistenza, errori e prestazioni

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

## Audit: statistiche coerenti e costo dell'indicizzazione — 21 ottobre 2026

### Problemi e contratti

La revisione successiva ai blocchi 1–8 ha confermato che `ListeningHistory.recordPlay`
pubblicava lo StateFlow prima di quattro scritture separate. Un errore alla terza chiave
lasciava sia UI sia storage parzialmente aggiornati; su Android un export concorrente poteva
osservare conteggi nuovi e lista datata precedente. Il probe JVM `HistoryFailureProbe.java`
sullo stesso core precedente ha riprodotto il primo difetto con un guasto one-shot:
`write_rejected=true, state_unchanged=false, store_unchanged=false`.
Sul core corretto tutti e tre i valori sono `true`.

- `KeyValueStore.putStrings` offre un batch di normali preferenze. Android usa un solo
  `SharedPreferences.Editor.apply`: pubblicazione in memoria atomica, persistenza disco
  asincrona come prima. Non è una nuova garanzia di durabilità dopo un arresto improvviso.
- Il fallback usa `replace` e il suo rollback. iOS esclude lettori/snapshot concorrenti con
  un `NSRecursiveLock` condiviso dalle istanze di `UserDefaultsStore`; non promette una
  transazione disco/cross-processo. Il comportamento iOS è compilato, non eseguito.
- History pubblica lo stato solo dopo che il batch è stato accettato; load/reload leggono
  un unico snapshot quando il backend lo supporta. Un backend custom privo di snapshot
  conserva il fallback, senza garanzia di lettura concorrente multi-chiave.
- La serializzazione conserva esattamente chiavi, separatori, ordine, date e conteggi del
  formato esistente. Nessuna migrazione o reinterpretazione dei vecchi ascolti.
- La lista datata viene costruita una sola volta, limitata a 50.000; i totali storici
  restano intatti. StringBuilder diretto evita una String temporanea per ogni record.
- I facet album artist/anno evitano liste/set per tag scalare; composer vuoti non aprono
  una pipeline di parsing. Crediti multipli, case folding, prima identità ordinata e
  deduplicazione di ID restano invariati. Nessuna qualità grafica/audio è modificata.

Fonti dei contratti piattaforma: [SharedPreferences.Editor.apply](https://developer.android.com/reference/android/content/SharedPreferences.Editor#apply()),
[NSRecursiveLock](https://developer.apple.com/documentation/foundation/nsrecursivelock).

## Playlist import/export audit — 2026-10-21

### Confirmed defects

1. `M3u.resolve` chose `maxByOrNull` among equal path suffix scores and `firstOrNull` among
   matching title/artist values. The chosen recording depended on scan order. EXTINF duration
   was parsed but ignored, so different recordings and a replacement at a reused path could
   be selected silently.
2. The Library import callback passed the filtered `state.library`, omitted read/no-match
   errors, and immediately created a playlist without showing skipped entries. Playlist
   management was unreachable when filters hid every track, because the Library returned
   before its playlist shelf.
3. User-playlist export also used the filtered library. Hidden tracks disappeared from the
   file; missing references and pathless entries had no feedback. The old writer removed LF
   only from labels and wrote paths verbatim, allowing CR/LF in file names to add M3U lines.
4. `file://` handling did not decode percent escapes, stripped the scheme case-sensitively,
   and did not distinguish local from remote authorities. Android replaced invalid UTF-8
   bytes and silently ignored output-stream failure.
5. `UserPlaylists.save` published state before separate per-key writes. A synchronous store
   failure could leave a visible newly created playlist and partially updated persistence.

### Matching contract

- Resolve against one complete, accessible, nonloading library scan. The UI checks scan and
  permission state before preparation and again before creation/export; a changed snapshot
  or active backup restore invalidates the prepared result. Filters affect display, not which
  tracks can be identified or exported.
- Prefer a unique exact normalized path, then the longest common suffix including a folder.
  A basename-only entry is usable when unique. A basename from a different known folder is
  insufficient without recording metadata. Existing Windows, relative and device-root paths
  remain supported.
- A known incompatible title, artist or duration rejects a path candidate. It cannot fall
  through to a weaker match elsewhere. A duplicate path/suffix requires one compatible
  candidate with positive known duration/title/artist and all competitors disproved by known
  facts. Unknown facts do not disprove another recording.
- Relocation by metadata needs nonblank title and artist, positive known duration on both
  sides, and a unique candidate within one second. This tolerance covers integer-second
  EXTINF rounding. Zero/unknown duration cannot establish a relocated identity. Identical
  recordings/copies remain ambiguous; no first candidate wins. Duplicate application IDs are
  also refused.
- EXTINF's full display label is retained so an exact path survives an artist/title containing
  ` - `. Metadata-only fallback remains conservative when that delimiter makes fields unclear.
- This is a metadata/path heuristic, not cryptographic file identity. An M3U with no recording
  facts cannot detect replacement content at a truly identical unique path. Known conflicting
  facts do prevent the demonstrated reused-path error. No audio content is opened or changed.

Unique matches keep their first occurrence and file order. Repeated references are counted
explicitly because Songlass playlists intentionally store unique track IDs. Missing,
ambiguous, conflicting, unsupported and malformed entries have separate result counts.
Existing playlists/history are not migrated or rewritten by import.

### File handling and feedback

- Accept local `file:` URIs with empty authority or `localhost`, case-insensitively. Reject
  other hosts, streams, content URIs and UNC network paths. Decode percent escapes exactly
  once as strict UTF-8; ordinary file paths retain literal `%` and `+`. Reject invalid escapes,
  encoded NUL/CR/LF, ambiguous URI backslashes, raw URI query/fragment delimiters, and paths
  longer than 4096 characters.
- Read at most 1 MiB. M3U8 and unnamed text are strict UTF-8. A named `.m3u` additionally
  supports ISO-8859-1 as a legacy fallback; arbitrary Windows code pages are not guessed.
  UTF-16 BOM files are rejected. At most 20,000 entries/issues are accepted; an oversized
  document fails as a whole instead of importing a truncated prefix.
- Malformed EXTINF cannot be dropped to accept its following path without its conflicting
  metadata. A dangling EXTINF is reported malformed. Unsupported entries do not leak their
  metadata into a following local file.
- Export includes filtered tracks from the full scan. Missing references stay in the stored
  playlist; a partial export needs explicit confirmation with counts and details. Pathless or
  unsafe file names are omitted explicitly. CR/LF/NUL labels become spaces, CR/LF/NUL paths
  are rejected, and comment-like names are prefixed with `./`. No audio is copied.
- Shared review/error sheets use the existing style hooks; all new strings are English and
  Italian. The import confirmation displays matched/skipped totals and offers full details.
  An all-unmatched result shows details without creating an empty playlist.
- Local review/result sheets install their own platform Back handler: details return to the
  confirmation, other sheets close, and preparation cancels without creating/exporting a file.
  URI classification checks leading padding; scheme-like local names use `./` on export.
- Android pickers guard overlapping requests, report failed reads/launches, preserve
  cancellation, and report successful/failed writes. An interrupted provider write may leave
  an empty/partial destination document; the message explains this without altering the
  Songlass playlist. The in-memory export payload is not process-persistent: if Activity/process
  recreation loses it, returning from the picker reports failure instead of claiming success.
- iOS still has no playlist document-picker implementation. This increment does not claim
  to add one or to have tested an iPhone.

### Persistence and cost

`UserPlaylists` now submits the existing index/name/created/tracks wire format through one
`KeyValueStore.putStrings` batch and publishes state after acceptance. Loading uses one store
snapshot when available. No-op mutations avoid writes; inactive keys keep their previous
lifetime. The default adapter rolls back a one-shot synchronous failure; Android's ordinary
preference batch publishes in memory atomically and persists asynchronously. This is **not**
a disk durability barrier, nor a promise that abrupt process/power loss cannot lose a recent
change. Existing repository ownership remains serialized; the batch alone does not make
concurrent read-modify-write operations safe.

Parsing/matching and export preparation run on `Dispatchers.Default`; provider I/O runs on
`Dispatchers.IO`. Matching indexes exact paths, basenames and title/artist pairs once. A reversed
suffix trie is allocated lazily only for a queried ambiguous basename, avoiding a full trie
for every unique file. Repeated identical input entries reuse a match result; ambiguity stops
after two compatible candidates. A pathological large bucket of identical title/artist values
can still require a linear candidate check for each distinct duration query; no measured
performance claim is made. There is no periodic polling or per-tick persistence.

### Targeted regression coverage

`M3uSafetyTest` adds 20 tests covering scan-order invariance, exact-path preference, conflicting
reused paths, unknown path metadata, strong relocation fingerprints/duration, insufficient
basename evidence, tied/unknown competitors, duplicated canonical IDs, repeated-order handling,
UTF-8 file URI decoding, literal plus/percent, remote schemes/authorities, malformed escapes,
NUL/CR/LF, malformed/dangling metadata, delimiter/comment-like filenames, export line injection,
legacy decoding and bounds, full-vs-filtered export with missing-reference retention,
padded remote URIs, and scheme-like local filenames.

`UserPlaylistPersistenceTest` adds two tests: a one-shot mid-batch failure preserves both store
and published state and permits retry; one batch per mutation plus one snapshot per load
preserves the prior encoding and roundtrip. The failure adapter implements `KeyValueStore`
directly so delegation cannot bypass the intentionally failing `putString`.

The existing `M3uTest.fallsBackToTitleAndArtist` keeps its original assertion but uses the
fixture's actual 180-second duration instead of unrelated 10 seconds. It still exercises a
renamed file relocated by tags; the new conflict/unknown-duration tests cover rejected inputs.

## Backup restore and pending mutations — audit 2, 2026-10-21

### Behavior contract

`RestoreMutationGate` closes synchronous managed-data mutations on the owner thread before the first restore suspension. Songlass uses Main for the gate and ordinary repository actions. Toggle and Unit APIs reject an action while preserving their existing state; they do not throw because a restore is in progress. The ID-returning user/smart playlist create/save APIs throw a specific domain exception, only in paths whose forms already handle failed saves. Playlist additions have an explicit `accepted` result. No repository returns a fabricated created ID.

A process-local ticket binds pending operations to one restore generation and one gate owner. Starting a restore invalidates all earlier tickets, including when preparation or persistence later fails or when replacement data are equal to the current data. The form must be reopened or reviewed again. A nested restore is rejected without releasing the first restore's gate. The gate always reopens through `finally`.

This is an owner-thread boundary, not a general concurrent-store transaction or a lock that makes Main wait for disk. Background lyrics imports keep their existing suspending write mutex, shared with restore. AutoEQ's download cache and playback queue are outside the explicit backup allowlist and can continue changing. Actual persistence semantics remain those of `KeyValueStore.replace`: Android performs its existing synchronous commit on a worker, while nontransactional stores retain their existing rollback behavior. The change does not claim atomic durable writes by `NSUserDefaults` or immunity to process death.

### Restore sequence

1. Close the mutation gate, cancel reconnect auto-resume intent, suspend marker writes, and invalidate pending lyrics selections. The root progress dialog is a second layer of interaction feedback.
2. Take the existing backup and library-refresh mutexes in their fixed order. Require a complete, accessible, nonloading library without a reported scan failure. Capture the unfiltered track snapshot and access generation.
3. Take the existing lyrics-write mutex. A previously accepted lyrics import completes before replacement. Incrementing the library access generation also invalidates an older lyrics confirmation even if the restored document has equal values.
4. On `Dispatchers.Default`, validate the selected document again, compare the exact reviewed restore plan, and prepare it in an in-memory store. Only allowlisted managed values are retained in the staging store. Repository decoding and history/legacy-marker normalization use this store, never the real store.
5. Recheck readiness, access generation and track snapshot immediately before the one real replacement. Commit only managed keys; a cache, queue or other unmanaged update arriving during preparation is retained.
6. On Main, publish already-decoded immutable values. These publications perform no store reads or writes. Marker availability remains the current live index; a permission revocation is not undone by restoring records. EQ samples the latest actual output route at publication.
7. Refresh the derived visible library index before releasing readers. Reconcile EQ against the current route after success or failure using accepted in-memory values, cancel reconnect intent again, and reopen the gate in `finally`.

Preparation failure leaves the real store and all repositories unchanged. A failed real commit leaves published repositories unchanged and preserves the existing store rollback contract. Publication is serialized on the owner thread; this does not promise a single atomic emission across all independent StateFlows.

The real commit is the persistence boundary. Repository publication closures contain no decoding or store access, but the subsequent lyrics invalidation and derived-library refresh are separate operations; the latter can suspend. If an unexpected failure occurs there, the accepted replacement is already persisted and is not rolled back by this increment. The gate still reopens through `finally`. The report therefore does not equate every post-commit exception with an unchanged store. A changed reviewed plan is rejected before even reading the destination snapshot.

Staging adds map/decoded-value allocations proportional to the current managed preference snapshot and the validated backup. The incoming backup retains its existing size limits, but this report does not assert a new global bound on accumulated local preferences. Strings can be shared between maps; there is no extra audio-file copy. No benchmark percentage is claimed. The time and peak memory of a large restore remain a measurement item for native QA.

### Protected consumers

- Favorites, library pins, Home customization, settings, search history, user playlists, smart playlists, listening history and EQ share the same gate in `AppGraph`.
- A counted-play delivery carries a ticket so an already-produced Flow result cannot add pre-restore history after replacement. The counter treats restore time as not listened; no historical totals are reassigned.
- Existing marker `writesSuspended` protection covers checkpoints, completion and bookmark mutation. `reloadPreparation` captures indexes on Main, performs migration only in the staging store, and publishes without restoring old availability.
- M3U import and EQ file import have generation-scoped picker composition and explicit tickets for parsing and confirmation. A late result from the old generation cannot create a playlist or apply a curve. AutoEQ correction previews are similarly generation-bound; completing a download only populates its unmanaged cache.
- Playlist insertion/removal/name requests and bookmark editor requests retain their original ticket. Rejected stale actions display a reopen/retry message. Bookmark focus continues to require the live active destination from the preceding UI audit.
- Lyrics keeps its existing mutex and canonical selection validation. Its host and grant cleanup composition are preserved; restore does not reset the entire application composition.
- Playback pause remains available through system controls. Device route observations remain current while EQ preference writes are suspended. A failed restore still reconciles the previously accepted binding for a route that changed in the meantime.

### Root interface

The root input boundary checks the live gate for pointer and keyboard events, including the frame before the dialog appears. Navigation entry points also check the gate. During replacement, underlying root semantics are hidden and a nondismissable modal announces that application data are being restored. It uses the existing `SettingsGroup`, text and design tokens with English/Italian resources, safe drawing insets, a scrollable bounded surface, and no animation or percentage estimate.

The dialog is composed after the other root hosts, without discarding the Backup screen, lyrics import host or their pending coroutines. The existing three theme implementations provide its surfaces. Native modal ordering, accessibility focus and enlarged text still require real device verification.

## Ordinary Home and equalizer persistence audit — 2026-10-21

### Observed defects

`HomeCustomization.save` wrote the order, hidden sections and shortcuts independently. An
exception after one write left the old `StateFlow` layout displayed while part of a new layout
was already in storage. Reset could likewise remove only part of a customization.

`Equalizer` had the same boundary in its ordinary curve/output/profile actions. In particular:

- AutoEQ application could save the profile and profile index before failing to save the
  selected correction or output binding.
- Deleting a correction could change its index or remove its fields while manual/output
  references and visible state still described the old correction.
- Removing an output binding could delete its name before updating the binding index, making
  that binding disappear on the next load despite remaining visible in the current state.
- Updating a binding could store only part of its enabled/gains/correction tuple.
- A disabled EQ band gesture and a non-flat preset selection each called two public mutations,
  allowing one part of the same gesture to be accepted before the second failed.

The asynchronous file-import confirmation already used a related-key batch and a revision
check. Its prepare/confirm result contract and existing tests have been preserved.

### Behavior after the change

`KeyValueStore.updateStrings(removing, writing)` expresses an ordinary preference batch that
can also remove old values. Keys present in both collections take their written value.
`putStrings` delegates to this ordinary path so its existing callers keep the same behavior.

Android builds one `SharedPreferences.Editor` and invokes `apply()` once for the entire batch.
It does not synchronously `commit()` from these UI actions. The explicit backup replacement
path remains separate and unchanged. The default batch retains `replace`'s rollback behavior;
the existing iOS override holds its shared recursive lock for that entire fallback. The
in-memory implementation already prepares a replacement map and needs no new implementation.

Home prepares its three related choices, then accepts the complete batch before publishing
one normalized layout. Default order, no hidden sections and no shortcuts remain **absent
keys**. Existing backup keys, separators and interpretation of missing values are unchanged.

Each ordinary EQ action prepares all of its profile/index/curve/output values and removals
before calling the batch once. It publishes the new immutable state only after that call
returns. Clearing an active binding selects the already accepted manual fallback in memory;
no fallible preference read follows a successful write. Device route selection uses the same
accepted in-memory manual fallback. Prepared restore publication still selects the latest
observed route against the prepared replacement, and route observations during restore remain
device facts without preference writes.

`setGain` and `applyPreset` accept an optional `enable` flag, defaulting to `false` for existing
callers. The screen uses it to combine audible activation and the requested curve change in
one batch. Selecting Flat retains the previous enable semantics.

Home customization and EQ show a local, dismissible error through the existing `InfoSheet`
design primitive. AutoEQ keeps the preview and Apply action available, with a storage failure
message distinct from the existing output/ticket rejection message. Navigation after an
accepted AutoEQ change is outside the storage-error catch. Cancellation is rethrown explicitly.
The strings are present in both English and Italian; no per-theme branches or dependencies
were added.

The restore mutation gate, asynchronous review tickets, headphone correction format, manual
fallback, saved binding semantics and DSP calculations are preserved. There is no automatic
retry, background write queue or tick-driven persistence.

### Limits and native checks still open

- Android `apply()` publishes preferences in memory and schedules persistence; success does
  not prove a disk flush and does not report a later disk-write failure to the UI. Forced
  process death, disk-full behavior and device-specific storage failure remain native checks.
- NSUserDefaults has no disk transaction. Its shared lock serializes in-process store access;
  it does not establish crash-atomic durability. If a non-native store continues failing during
  rollback, restoration is best effort. The tests prove the one-shot failure contract only.
- The new code keeps the existing owner-thread repository contract. It does not make arbitrary
  concurrent repository mutations thread-safe or change the restore coordinator's guarantees.
- Error sheets, retry interactions and large-text/accessibility behavior require native
  verification in Liquid Glass, Material Glass and Miuix, in both appearances. No screenshot
  or runtime result was generated for this increment.
- No performance percentage is claimed. Ordinary interactions now allocate a small complete
  change map; work remains proportional to the existing configured output list, without new
  polling or writes during playback ticks.

Exact baseline/after hashes and individual integration patches are recorded in the accompanying
handoff manifest. Root documentation and the roadmap are intentionally left to the parent.

## Recupero delle modifiche ai tag — 21 ottobre 2026

### Difetto verificato nel codice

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

### Contratto implementato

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

### Percorso utente per i casi ambigui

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

## Audit 2 — identità e recupero dei testi importati

### Difetti confermati e correzione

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

### Dati storici e recupero esplicito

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

### I/O, cancellazioni e disponibilità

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

### Backup e conferma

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

## Importazione TTML — 2026-10-20

### Comportamento

Da In riproduzione → Testi → Importa file di testo si possono scegliere anche `.ttml`
e `.xml` contenenti TTML, oltre a LRC/TXT. Restano il limite Android di 128 KiB e la
decodifica rigorosa UTF-8 o UTF-16 con BOM. Nessun provider o dipendenza aggiunto.

`LyricsParser` riconosce i documenti XML e delega a `TtmlParser` nel core condiviso.
L'importazione usa le stesse chiavi `lyrics.import.*`, priorità e backup precedenti:
un file non valido non sovrascrive l'importazione esistente. Nessuna migrazione.
La sorgente resta `LyricsOrigin.File`; non vengono aggiunte didascalie nel karaoke.

- Righe `p`, segmenti `span` annidati e `br`; namespace TTML predefinito o con prefisso,
  più documenti senza namespace. Metadati separati dal testo.
- Tempi media: clock, offset h/m/s/ms, frame/subframe e tick con i parametri dichiarati.
  I contenitori standard `par`/`seq` conservano i riferimenti relativi; una sequenza
  che richiede di inventare la fine del contenuto precedente viene rifiutata.
- Il dialetto musicale identificato da attributi nel namespace
  `http://itunes.apple.com/lyric-ttml-extensions` usa coordinate assolute del brano.
  Non si indovina il dialetto confrontando i valori numerici dei tempi.
- `begin`, `end` e `dur` restano distinti. Le finestre dei figli sono limitate dai
  genitori; gli intervalli inattivi non vengono visualizzati. Le fini note delle
  righe generano i marcatori di pausa già supportati dal modello. Un segmento senza
  fine propria o ereditata conserva `endMs = null`.
- Spazi XML e `xml:space`, CDATA, entità predefinite e riferimenti numerici; gli
  intervalli UTF-16 corrispondono al testo mostrato, anche con emoji e sillabe unite.
  I testi privi di sincronizzazione non ricevono tempi di parola inventati.
- Stesso `Lyrics` di Enhanced LRC: renderer karaoke, seek/pausa e selezione delle
  card esistenti, attraverso i tre look. Nessuna modifica a shader, audio o animazioni.

Il lettore XML è limitato e senza I/O: niente DTD, entità personalizzate, risoluzione
di risorse o richieste di rete. Limiti condivisi 128 Ki caratteri, 5.000 righe
(inclusi i marcatori di pausa), 20.000 intervalli; XML con profondità massima 32,
25.000 nodi e 64 attributi per elemento. Input malformati o timing non supportati
sono rifiutati interamente, senza mostrare il markup come testo.

### Limiti

È un importatore di testi, non un renderer TTML completo: stili, layout/regione,
animazioni ed estensioni visuali del documento non vengono riprodotti. I contenuti
di metadati non sono versi. Il modello conserva i segmenti temporizzati ma non
aggiunge una vista multivoce simultanea o una selezione di traduzioni.
Time base clock/SMPTE, wallclock e sequenze ambigue vengono rifiutati.
La sola presenza del namespace iTunes, senza attributi di estensione, non cambia
la semantica standard del documento.

Nessun download automatico di TTML, estrazione da servizi o nuovo provider.
Il selettore iOS resta rimandato al blocco iOS reale; qui compila il parser comune,
non si dichiara esecuzione su iPhone. Prove UI mirate in scuro, non QA esaustiva
di accessibilità, lingue, apparenze o hardware reale. Nessun commit o push.

Riferimenti di formato consultati, senza copiarne codice o testi d'esempio:
[W3C TTML2](https://www.w3.org/TR/ttml2/),
[Apple Music Specification](https://help.apple.com/itc/musicspec/en.lproj/static.html),
[Apple Video and Audio Asset Guide](https://help.apple.com/itc/videoaudioassetguide/en.lproj/static.html).

## Copertine online: ricerca iTunes e download opt-in (#9)

### Perimetro

Due metà separate, con un confine netto:

- **Rete**: ricerca dei candidati con la iTunes Search API pubblica (nessuna chiave, nessun
  account) e download dell'immagine scelta. Solo HTTPS, solo artista e album come termine.
- **Archivio locale**: copertina scaricata in una directory privata dell'app, legata all'**album
  logico** (artista + album normalizzati), mai a un ID MediaStore o a un percorso. Nessuna
  scrittura nei file audio, in MediaStore o nella cache condivisa delle immagini.

Fuori da questo incremento, per scelta: applicare la copertina a tutte le righe di brano
dell'album fuori dalla pagina album (l'indicatore e la copertina sono sulla pagina album e nella
sua tinta), scrittura dei tag incorporati, ricerca automatica in background, suggerimenti
cachati non confermati, motore iOS.

### Provider

`https://itunes.apple.com/search?term=<artista album>&media=music&entity=album&limit=8&country=IT`

| Aspetto | Scelta | Motivo |
| --- | --- | --- |
| Chiave | nessuna | API pubblica documentata; nessun segreto da distribuire |
| Country | `IT` per default, parametro configurabile nel client | il catalogo dipende dallo store |
| Limit | 8 (massimo richiedibile 50), sempre nella richiesta | candidati sufficienti, pochi download di anteprima |
| Termine | artista + album, i soli tag; encodifica RFC 3986 (`%20` per lo spazio) | nessun titolo, nome file o percorso |
| Risposta | `parseJsonOrNull` + lettori stretti; nessun `@Serializable` | payload non fidato, campi tipizzati |

Dell'entry servono solo `collectionId` (per deduplicare), `artistName`, `collectionName`,
`artworkUrl100`/`artworkUrl60`. Un entry con `wrapperType` diverso da `collection`, senza titolo,
senza artwork HTTPS o con forma sbagliata viene scartato: non blocca gli altri.

### Match e ordinamento

Normalizzazione condivisa con la chiave dell'album: minuscole, accenti latini ripiegati,
punteggiatura → spazio singolo. Regole:

- **Album**: uguaglianza (100), uguaglianza dopo aver scartato le parentesi/edizioni `(Remastered)`
  (95), sottoinsieme di parole in un verso (85/80, es. tag locale con `(Super Deluxe)`),
  prefisso (75/70), titolo prima di `" - "` (65, es. `… - EP`). Sotto 60 il candidato è scartato.
- **Artista**: uguale (100), prefisso (90), insieme di parole (80/75). Se il tag artista locale è
  vuoto il confronto è neutro (40) e decide l'album; un artista diverso senza relazione scarta il
  candidato.
- Punteggio = album + artista, ordinamento decrescente, poi `collectionId` stabile; deduplica per
  `collectionId`; risposta limitata.

### Risoluzione dell'immagine

L'API restituisce `…/100x100bb.jpg`. La stessa immagine è disponibile a bounding box maggiori:
l'URL viene riscritto sull'ultima occorrenza del token `<n>x<n><flags>.<ext>`, conservando
estensione e flag. Si scarica a **600 px** e si mostra l'anteprima a **100 px**. Se l'URL non ha
quel token, o la riscrittura non resta HTTPS, si usa l'URL originale del provider: nessun URL
inventato. Gli URL senza HTTPS vengono rifiutati prima della richiesta.

### Identità e archivio

- `ArtworkSubject(artist, album)` con `key = normalize(artist) + "|" + normalize(album)`; album
  vuoto → nessun soggetto. Il nome file è `cover-<FNV-1a 64 bit esadecimale>.img`: deterministico,
  senza titoli o percorsi nel nome, 1 collisione attesa in 2^64.
- Un `index.json` accanto alle immagini conserva la mappa (artista, album, file, dimensione,
  timestamp) e una versione di formato; viene riletto a ogni avvio, le entry con file mancante o con
  un nome che non corrisponde al soggetto vengono scartate e l'indice riparato. Un indice corrotto
  o di versione futura equivale a cache vuota: mai un errore bloccante.
- Limiti: 32 MiB e 120 elementi; oltre, si elimina la copertina più vecchia finché rientra. La
  copertina appena salvata non viene mai eliminata in quel passaggio, anche se da sola supera il
  tetto (l'utente l'ha chiesta).
- Scrittura con file temporaneo + rename: una copertina è la precedente o la nuova, mai un'immagine
  troncata. `read`/`write`/`delete` stanno dietro `ArtworkFileStore`, quindi i test usano una
  implementazione in memoria.

### Precedenza

`ArtworkCovers.source(hasLocalCover, hasDownloadedCover, applied)`:

1. una copertina scaricata **applicata dall'utente** vince su quella locale (altrimenti
   «ripristina la copertina locale» non avrebbe significato);
2. altrimenti **locale** (immagine incorporata o della cartella) prima di quella scaricata;
3. poi **scaricata** (caso di una cache senza scelta esplicita, oggi non prodotta);
4. infine **generata**.

Il codice chiama la funzione con `hasLocalCover = true` quando l'album ha la sua pipeline locale:
la regola esplicita resta la sola a decidere e resta testata in tutti i casi.

### Download: perché un percorso separato

`HttpTransport.Success.body` è **testo** già decodificato in UTF-8: un JPEG o un PNG passerebbe
per sostituzioni di caratteri e sarebbe corrotto. Il contratto di rete è condiviso con Last.fm e
non va esteso in questa feature, quindi le immagini usano un downloader dedicato, iniettato:

- solo HTTPS assoluto; redirect seguiti dal sistema ma l'URL finale deve restare HTTPS;
- `image/*` o tipo assente, dimensione dichiarata e letta limitate a 2 MiB;
- timeout di connessione 10 s, di lettura 20 s;
- stesso User-Agent identificabile del trasporto testuale (`Songlass/0.1.0 (Android)`);
- nessun log e nessuna persistenza dell'URL; errori mappati sugli stessi `HttpFailureKind`.

`OnlineArtworkPolicy.canUseNetwork` decide prima di ogni richiesta: interruttore utente, motore
presente, e — con «Solo Wi-Fi» — connessione non a consumo. Una connessione **sconosciuta** conta
come a consumo (non si spendono dati mobili per un dubbio).

### UI

- **Pagina album** (`LibraryScreens.AlbumScreen`): accanto al pin un pulsante `AppIcons.Search`
  («Cerca copertina online», `selected` quando una copertina scaricata è attiva). Sotto la testata,
  se la copertina è scaricata, una riga «Copertina scaricata» («indicatore»). Con una copertina
  applicata, la tinta della pagina (navbar, status bar) segue la copertina mostrata.
- **Pagina di scelta** (`OnlineArtworkScreen`, nuova): copertina attuale con lo stato
  («Dai file dell'album» / «Copertina scaricata») e comando di rimozione; nota privacy; poi una
  sola condizione per volta: disattivata (con apertura delle Impostazioni), in attesa del Wi-Fi,
  ricerca in corso, nessun risultato, errore con «Riprova», candidati con anteprima 100 px e
  conferma «Usa questa copertina». Conferma → download 600 px, salvataggio, ritorno all'album.
- **Impostazioni → Aspetto**: sezione «Copertine online» con i due interruttori, la spiegazione del
  flusso e la riga «N copertine salvate · Rimuovi tutte» quando la cache non è vuota. La sezione e
  le due voci di ricerca compaiono **solo** dove esiste un motore HTTP (oggi Android).
- Tutto composto con le primitive esistenti (`SettingsPageGroup`, `ListRow`, `AlbumArt`,
  `ActionButton`, titoli di pagina dello stile): nessun `if (stile == …)` nelle schermate, nessun
  componente nuovo nei tre temi.
- Il pulsante e la sezione usano `LocalOnlineArtwork`, nullo su iOS; lì `platformHttpTransport()`
  è già nullo e la feature resta nascosta invece di promettere una ricerca che non gira.

## Scrobbling Last.fm nativo (#12)

### Regola d'ascolto

Last.fm accetta uno scrobble se il brano dura **più di 30 secondi** ed è stato ascoltato per **metà
della durata o 4 minuti, il minore**. `LastFmListenRule` implementa esattamente questo;
`LastFmListenTracker` riceve gli stessi token di `PlayCounter` (occorrenza e discontinuità, tempo
monotono, `playing` senza buffering) e accredita il minore tra progresso osservato e tempo
trascorso. Un seek, una ripresa avanti, una pausa o il buffering non regalano credito; un'occorrenza
produce al massimo uno scrobble, anche se la riproduzione continua.

Il timestamp inviato è **l'inizio dell'ascolto** (`ora dell'ultima occorrenza − posizione iniziale`),
come documenta Last.fm, e non il momento in cui la soglia viene raggiunta.

### Coda persistente

- Un file per coda su `lastfm.queue.v1`, formato testuale versionato con separatori e percent-escape
  dei caratteri speciali: i tag reali (`%`, separatori) sopravvivono al round trip.
- Dedupe per occorrenza: `(timestamp, artista, titolo)`; un doppione non entra due volte.
- Limite: 200 ascolti; a coda piena si scarta il più vecchio.
- Backoff esponenziale su errori ritentabili: 30 s, 2 min, 10 min, 30 min, 2 h, 6 h (poi 6 h);
  dopo 8 tentativi l'ascolto viene scartato invece di ritentare per sempre.
- **Rimozione prima dell'invio**: il batch esce dalla coda prima della richiesta. Un crash durante
  la richiesta può perdere quegli ascolti, ma non può duplicarli. È la scelta documentata a favore
  del dedupe richiesto.
- Espulsione del batch: al massimo 50 ascolti per richiesta (limite Last.fm).
- La coda sopravvive al riavvio perché è nel KeyValueStore; il ciclo di invio è una coroutine nello
  scope di processo con sveglia su nuova occorrenza e tick di 60 s. Nessuna chiamata di rete sul
  thread di riproduzione.

### Errori classificati

| Categoria | Codici/condizioni | Effetto |
|---|---|---|
| `Offline` | errori di trasporto `Network`/`Timeout` | backoff, coda intatta |
| `RateLimited` | HTTP 429, codice 29 | backoff, coda intatta |
| `ServerError` | HTTP 5xx, codici 8/11/16 | backoff, coda intatta |
| `SessionExpired` | codici 9/14/15/17 | sessione da rinnovare; nessun nuovo invio finché non si ricollega la stessa sessione |
| `RejectedCredentials` | codici 4/10/13, HTTP 401/403 | blocco finché credenziali/sessione non cambiano |
| `Suspended` | codice 26 | blocco, spiegazione dedicata |
| `MalformedResponse` | JSON non valido, codici 2/3/5/6/7, altro | ritentato con backoff fino al limite |

Dopo un `SessionExpired` o `RejectedCredentials` la coda resta intatta: gli ascolti vengono inviati
dopo la riconnessione, perché Last.fm accetta timestamp passati.

Il "now playing" è best effort: non entra mai in coda, è limitato a una richiesta per occorrenza e
un throttling di 15 s, e un suo errore non tocca la coda.

### Integrazione con il player

`LastFmScrobbler.observePlayback(...)` riceve gli stessi campioni che alimentano `PlayCounter` in
`AppGraph` (coda, stato del player, timeline, sospensione del ripristino). Una sola chiamata in più
nel `combine` esistente: nessun secondo collettore, nessun doppione, nessun blocco del player.
L'istanza vive in `AppGraph` (`val lastFm`), quindi sopravvive alla schermata e usa lo scope di
processo; la pagina non crea mai un secondo client.
Quando la funzione è disattivata o senza chiave, `observePlayback` non fa nulla oltre all'aggiornamento
locale del tracker.
