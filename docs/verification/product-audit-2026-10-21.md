# Audit complessivo del prodotto — 21 ottobre 2026

## Perimetro e metodo

Seconda fase distinta, avviata **dopo** l'integrazione dei blocchi 1–8 tecnicamente eseguibili
(remote `042d103aae39d30ac07b1f63e555fbe0942d16eb`). Non è una nuova etichetta per i soli gate
precedenti. Comprende codice già esistente, percorsi di navigazione, dati locali, operazioni
asincrone, import/export, accessibilità e costo computazionale. Le correzioni vengono pubblicate
in incrementi separati dopo revisione e gate del progetto; non si aggiungono dipendenze.
La fase eseguibile è completata con **14 incrementi** e gate finale pulito **879 core +36
design system**, lint **0/19**, shared iOS Arm64, debug e release APK/AAB. Le **29 prove
AppGraph** passano sullo stesso core compilato. Il [rapporto finale](roadmap-final-verification-2026-10-21.md)
raccoglie byte, commit, limiti e checklist; la matrice nativa rimane aperta.

Gli agenti hanno lavorato in copie isolate con proprietà esclusiva: testi/backup, immagini/widget,
playlist M3U e successivi incarichi circoscritti. Il coordinatore ha integrato AppGraph/Application,
misurato history/libreria e riesaminato impostazioni, dati persistenti e percorsi globali.
I gate Gradle sono stati serializzati; i candidati hanno ricevuto review indipendenti.

### Livelli di prova

- **Sorgente:** flussi e contratti letti; non dimostra interazioni o resa grafica reali.
- **Automatico:** test core/design system e probe JVM eseguiti sui byte identificati; non
  sostituiscono Android, decoder, SAF, process death o un lettore di schermo.
- **Runtime sandbox:** un solo tentativo AVD senza KVM/GPU ha installato l'APK ma incontrato
  ANR di System UI/processo di sistema e Songlass. Causa dell'ANR dell'app non isolata.
  Due catture diagnostiche reali ispezionate; nessuna schermata utilizzabile di Songlass.
  Il tentativo è stato fermato, senza ridurre blur, rifrazione o qualità audio.
- **Hardware:** non disponibile. Nessuna nuova affermazione su BT/USB/DAC, ascolto, iPhone,
  Android Auto, TalkBack o prestazioni native. La compilazione iOS resta solo compilazione.

## Inventario della revisione complessiva

La radice condivisa registra 20 varianti di `Route`, tre tab e tre pagine del player. Le
varianti sono raggruppate qui per flusso; tutti i percorsi restano soggetti alla QA nativa.

| Area effettivamente presente | Verifica dell'audit | Stato corrente |
|---|---|---|
| Home, personalizzazione, fissati, anniversari, recenti | Azioni, riferimenti di raccolta, filtri e statistiche | Recupero Home vuota (812), persistenza coerente/retry (879); UI nativa aperta |
| Libreria, brani, preferiti, album, artisti, cartelle, facet | Risoluzione dei membri, indici, salto alfabetico, snapshot aggiornati | Indice condiviso misurato, route mancanti recuperabili; regressione finale 879; UI nativa aperta |
| Cerca e cronologia ricerca | Risultati coerenti, campi distinti, svuotamento e navigazione | Focus dopo scroll corretto (812); test preservati; tastiera/lettore di schermo aperti |
| Impostazioni, ricerca e sottopagine | Destinazioni, indici lazy, evidenziazione, Indietro, bozze e accessibilità | Navigazione/mappature riesaminate, focus/restore protetti; QA UI dei blocchi 1–2 aperta |
| Mini player, player esteso, coda e aggiunte temporanee | Trasporto, overlay, artwork, ritorno alla raccolta, slot non disponibili | Artwork/trasporto (691/724), testo grande (812), focus/Stop (862); runtime e audio aperti |
| Testi, importazione, sincronizzazione e condivisione | Identità, ordine dei risultati asincroni, errori, fonti di rete | Identità, legacy e picker corretti (793); casi AppGraph inclusi nei 29 finali; SAF/UI aperti |
| Segnalibri e ripresa per traccia | File mancanti, riferimenti legacy/canonici, backup, fine/seek | Blocco 3, focus (812) e protezione restore (850) verificati nel gate finale; processo/UI aperti |
| EQ, AutoEQ, profili per uscita, informazioni audio | Azioni e valori applicati, fallback, dati osservati vs sconosciuti | Parser/import (836) e persistenza ordinaria (879) verificati; hardware/UI aperti |
| Playlist manuali e intelligenti, editor/import/export | Identità, duplicati, mancanti, revisione prima di importare | Flussi/bozze (741), M3U/picker (812), ticket restore (850); provider/UI aperti |
| Statistiche | Conteggi e date intatti, snapshot di backup coerenti, allocazioni | Persistenza/misure (680/741), periodo/giorno e restore protetti; regressione finale 879 |
| Backup e ripristino | Snapshot completo, conferma rivalidata, fallimenti/cancellazioni | Picker (836), gate sincrono/ticket/staging (850), 29/29 AppGraph sul core finale; durabilità nativa aperta |
| Tag editor e recupero, Informazioni/licenze | Provenienza delle bozze, scrittura/rollback, uscita dalla UI, recupero | Correzioni blocco 8 conservate; regressione e nuovi artefatti finali verificati; SAF/process death aperti |
| Widget, notifiche, sessione, controlli esterni e Auto | Unica identità/stato, nessuna copertina tardiva o apertura obsoleta | Artwork/ordine (691), layout (812), audio (862), voice/permessi (866); probe nativi compilati, non eseguiti |
| Liquid Glass, Material Glass, Miuix | Primitive condivise, navigazione, riduzione movimento/trasparenza, IT/EN | Revisione sorgente; sei combinazioni look/aspetto non certificate |

## Difetti autonomamente individuati

| ID | Problema osservato nel codice / probe | Correzione o verifica |
|---|---|---|
| A2-LYRICS-ID | Testi importati persistiti soltanto sotto URI: un ID MediaStore riutilizzato può ereditare testo di un altro file | Corretto: identità canonica, legacy conservato e ricollegamento esplicito; gate 793 e 23 probe |
| A2-ARTWORK-ID | Aperture di copertine da snapshot trattenuti dopo scan fallita; chiave URI/revisione può collidere | Corretto: identità canonica, permesso prima/dopo IO, retry dopo recovery; gate 691 e 19 probe |
| A2-WIDGET-ORDER | Un caricamento lento A può aggiornare il widget dopo B; icona dipende dall'intento anche a fine/errore | Corretto: unica pubblicazione con generazione e stato isPlaying; test concorrenza |
| A2-ARTWORK-ACTION | Artwork quadrato dichiara un pulsante con click vuoto, espandibile solo con pressione lunga | Corretto: tap e azione accessibile espandono; runtime ancora aperto |
| A2-M3U | Matching sceglie primo candidato ambiguo; import usa raccolta filtrata e perde gli esiti | Corretto: matching univoco, inventario completo, revisione esplicita; 22 test nuovi e gate 713 |
| A2-HISTORY | Guasto one-shot riprodotto sul core precedente: storage e stato restavano parziali | Corretto: batch prima della pubblicazione, rollback e snapshot; gate 680 core +36 design system |
| A2-FACET-ALLOC | Liste/set temporanei per tag scalari e composer vuoti ad ogni indicizzazione | Corretto; allocazioni indice 10k: 72,46 → 62,09 MB/op nel medesimo probe JVM |
| A2-TRANSPORT | Slot riutilizzati e setter Media3 mutano solo un decoder; callback obsolete agiscono sulla nuova coda | Corretto: identità monotone, proprietà core, comandi supportati; 11 test nuovi e gate 724 |
| A2-PREFETCH-JOIN | Nuovo test riproduce Repeat One senza riarmo dopo consumo nativo del preparato | Corretto e stesso test passato: invalidazione prima degli observer |
| A2-BROWSE-CANCEL | Il primo browser può cancellare la scansione attesa da altri; zero brani confuso con scan mancante | Corretto: scansione process-scoped condivisa; 21/21 probe AppGraph |
| A2-RESUME-CACHE | Resumption risponde dallo stato Media3 ancora vuoto/vecchio; tap tardivo può annullare una nuova pausa | Corretto dal core/revisione intenti; probe Android compilato, runtime aperto |
| A2-SMART-PERSIST | Nome/regole/indice scritti separatamente; errore o caricamento può esporre generazioni miste | Corretto con batch/snapshot, test rollback e gate 741 |
| A2-SMART-EXPORT | Export smart saltava revisione omessi; confronto === rifiutava liste uguali dopo tick | Pipeline condivisa, witness correnti e confronto contenuto; gate 741 |
| A2-SMART-DRAFT | Bozza con ID ancora presente poteva sovrascrivere un record appena ripristinato | Baseline salvata con bozza, confronto prima della scrittura, reload esplicito; otto test |
| A2-LIBRARY-ROUTES | Dettagli/editor eliminati producevano schermata vuota | Pagina indisponibile condivisa con Indietro; native aperto |
| A2-STATS-TIME | Cambio periodo/mezzanotte usava l'ora della vecchia apertura | Resume/periodo/confine calendario, niente tick frequente; native aperto |
| A2-PLAYLIST-ALLOC | Una mappa dell'intera libreria per ogni playlist visualizzata | Indice unico; lookup 50k da 2.525.760 a 1.464,64 byte/op nel medesimo probe |
| A2-EQ-IMPORT | Regex ambigua su whitespace e parsing sul thread UI; applicazione senza review della destinazione | Parser sequenziale limitato, preparazione worker e conferma con revisione; gate 836 e replay comparabile |
| A2-BACKUP-PICKER | Callback di vecchio selettore poteva leggere il nuovo archivio o eliminare un documento senza payload | UUID/one-shot per richiesta, invalidazione owner e recupero esplicito; gate 836, prove provider aperte |
| A2-RESTORE-MUTATION | Callback con vecchio stato poteva sovrascrivere dati tra commit del restore e reload | Gate sincrono, staging e ticket; 14 test nuovi, gate 850 e 29/29 AppGraph |
| A2-AUDIO-OVERLAP | Perdita transitoria focus sopprimeva solo la voce uscente durante un overlap già attivo | Pausa di entrambe prima del trasferimento focus; probe reali compilati, esecuzione aperta |
| A2-ASYNC-PLAY | Stop/Play ricostruiva la cronologia e continuazioni dopo la scansione potevano superare una nuova pausa/scelta | Coda conservata, revisione preventiva e conferme Media3 limitate alla resumption; 12 test nuovi, gate 862 |
| A2-PERMISSION-RECOVERY | Richiesta audio ripetuta poteva non mostrare più dialoghi e lasciare senza recupero | Riprova/Impostazioni/Annulla espliciti, storia installazione separata, quattro test policy; gate 866 |
| A2-VOICE-ORDER | Voice usava snapshot non pronto e poteva ripetere l'intent iniziale dopo ricreazione | Scansione condivisa, revisione attiva prima dell'attesa, cancellazione e guard savedInstanceState; Android nativo aperto |
| A2-HOME-PERSIST | Ordine, sezioni e scorciatoie scritti separatamente; reset poteva rimuovere solo una parte | Un batch con rimozioni prima dello stato; guasti dopo cambi reali, reload e retry; gate 879 |
| A2-EQ-PERSIST | Profili, selezione e binding potevano essere persistiti solo in parte; banda/preset richiedeva due salvataggi | Un batch per gesto/azione, fallback in memoria, errori recuperabili; 13 test nuovi complessivi storage/Home/EQ, gate 879 |

## Verifiche native ancora necessarie

Resta aperta l'intera matrice Liquid/Material/Miuix × chiaro/scuro: Home, Libreria, Cerca,
Impostazioni, player aperto/mini, playlist/album/artisti/cartelle, EQ/audio, coda, segnalibri,
import/relink testi, M3U e recovery. Controllare tastiere, dialoghi/sheet, loading/errore/assenza
permessi, contenuti lunghi, testo grande e schermi piccoli/grandi. Servono catture reali
Before/After e ripetizione dopo ogni difetto visivo corretto; non sono sostituite da mockup.

Servono inoltre due tracce lunghe indipendenti dopo Activity recreation/process death,
revoca/ripristino permessi, media rinominati/reindicizzati/sostituiti, SAF fallito o parziale,
controlli di notifica/widget/Bluetooth, focus, gapless/overlap, cancellazioni e cambi rapidi,
EQ/ReplayGain per uscite reali. Nessun risultato dell'audit dichiara l'app priva di bug.

## Registro degli incrementi e ripetizione del QA

I 14 incrementi sotto sono integrati e pubblicati; i report conservano i risultati delle
rispettive milestone, le misure e i limiti. Il gate finale ripete l'intera regressione
disponibile sul codice corrente. Non è una dichiarazione di assenza di bug: le prove
native elencate sopra richiedono un ambiente funzionante e l'hardware pertinente.

### Incremento 1 — history e facet

[Report con contratti, regressione riprodotta, gate e misure](history-library-performance-2026-10-21.md).
680 test core +36 design system; lint 0/17, iOS e debug passati. Allocazioni history
10,64 → 5,30 MB/op nel carico 50k/10k; tempi e limiti riportati integralmente.

### Incremento 2 — immagini, widget e disponibilità durante le scansioni

[Report di integrazione e limiti nativi](artwork-widget-audit-2026-10-21.md).
691 test core +36 design system; lint 0/17, iOS e debug passati. I 19 probe JVM del vero
AppGraph includono i 16 precedenti e tre casi con osservatori immediati/scan sospesa.
Il primo errore del nuovo fixture (ID di piattaforma invece del canonico) è documentato,
senza allentare le asserzioni. Il probe Android delle immagini è compilato ma non eseguito.

### Incremento 3 — M3U e playlist manuali

[Report matching, file, persistenza e flussi UI](playlist-import-audit-2026-10-21.md).
713 test core +36 design system; lint 0/17, iOS/debug passati. I 22 nuovi test coprono
ambiguità, metadati incompatibili, encoding, limiti, ordine, file omessi e guasto di persistenza.
Il successivo audit dei caller ha individuato l'export smart da uniformare alla revisione
degli omessi: correzione completata nell'incremento 5, senza attribuirla a questo risultato.

### Incremento 4 — coda e controlli esterni

[Report con regressione riprodotta e contratti Media3](external-controls-audit-2026-10-21.md).
724 core +36 design system, lint 0/17, iOS/debug; 21/21 probe sul vero AppGraph. Un fallimento
del nuovo test di handover/Repeat One ha condotto alla correzione del prefetch consumato,
poi verificata mantenendo l'asserzione. La seconda revisione ha aggiunto la risposta di
resumption dal core, scansioni condivise non cancellate dai client e token di intento per
le gesture cuffia ritardate. Prove Android/Auto/BT e audio rimangono aperte.

### Incremento 5 — flussi di libreria e statistiche

[Report con confronti prima/dopo e revisione delle bozze](library-flows-audit-2026-10-21.md).
Primo gate 733, revisione indipendente con due difetti aggiuntivi, fix e gate finale **741 core
+36 design system**, lint 0/17, iOS/debug. I benchmark seriali confermano stessi risultati
ordinati; allocazioni lookup ridotte con il costo esplicito di una mappa per snapshot.
La review ha coperto anche cancellazione con record corrente, restore, schermate assenti,
menu/Indietro e confine di giorno. L'AVD resta fermo e le prove native sono ancora da eseguire.

### Incremento 6 — testi importati e ripristino dell'identità

[Report con picker, grant, backup e prove integrate](imported-lyrics-identity-2026-10-21.md).
793 core +36 design system, lint 0/17, iOS/debug; **23/23 AppGraph**. I 52 nuovi test comprendono
ID/URI riutilizzati, reindex, conservazione del documento, parsing rigoroso, conferme obsolete,
backup e proprietà dei grant. Due nuove prove del vero AppGraph esercitano scansione sospesa e
restore concorrente con un import vecchio. I temporanei D8/rsync sono stati isolati spostando
soltanto gli output di build locali; log dei fallimenti conservati. Nessuna prova picker/SAF o
UI nativa è dichiarata. I finding su focus overlap, Stop/Play, permessi e restore generale
sono stati corretti e verificati negli incrementi separati 11–13 prima della chiusura disponibile.

### Incremento 7 — interoperabilità playlist ed export dopo ricreazione

[Report con contratti decimali, percorsi e request lifecycle](playlist-interoperability-follow-up-2026-10-21.md).
812 core +36 design system, lint 0/17, iOS/debug. I 19 nuovi test mantengono precisione durata,
conflitti e ambiguità, distinguono volumi con uguali percorsi relativi e verificano payload one-shot.
La UI riusa la revisione delle omissioni sia per playlist manuali sia per smart. Una destinazione
SAF non autorizza a inventare la sua directory filesystem; l'export usa solo indirizzi assoluti
forniti dalla sorgente. Compatibilità con lettori terzi e ciclo Activity/SAF restano aperti.

### Incremento 8 — UI, focus e widget

[Report delle modifiche e seconda review](ui-accessibility-audit-2026-10-21.md) e
[focus Cerca](search-focus-2026-10-21.md). Gate 812 core +36 design system, lint 0/19, iOS/debug.
Mini player flessibili al testo nei tre stili; soglie widget misurate con etichette reali e
controlli >=48dp; Home senza contenuti recuperabile; dettaglio artista raggiungibile dal player.
La review ha intercettato prima della pubblicazione una conversione Unspecified→dp Miuix e un
focus tardivo sui segnalibri uscenti: entrambi corretti e ricontrollati. I 216 casi del probe widget
sono soltanto compilati. Nessuno screenshot o test visivo del nuovo APK è dichiarato.

### Incremento 9 — importazione EQ e rifiuto dei file patologici

[Report con contratti, test e replay del parser](equalizer-import-2026-10-21.md).
836 core +36 design system, lint 0/19, iOS/debug. I 24 nuovi test coprono parsing limitato,
destinazioni manuali/automatiche, cambi A→B→A e sei punti di errore di persistenza con rollback.
Preparazione su worker e review esplicita non cambiano l'audio prima della conferma; le revisioni
obsolete sono rifiutate. Il medesimo harness sul core compilato ha ripetuto cinque input invalidi,
con identici risultati; tempi e limiti statistici nel report. Integrità ZIP/DEX/classi richieste e
firma dell'APK verificati separatamente. Non è una prova di esecuzione, frame time o qualità audio.

### Incremento 10 — proprietà delle richieste di export backup

[Report di lifecycle, recupero e integrazione](backup-picker-audit-2026-10-21.md).
836 core +36 design system, lint 0/19, iOS/debug. L'helper one-shot è condiviso con M3U e conserva
esattamente i quattro test esistenti; rinomina e gate verificati. Una risposta tardiva non può
scrivere un archivio nuovo nella vecchia destinazione; le scritture già accettate mantengono il
proprio contenuto anche se la schermata viene chiusa. Review indipendente e controllo strutturale
APK completati; callback Android, errori provider e ricreazione restano verifiche native aperte.

### Incremento 11 — ripristino e mutazioni concorrenti

[Report con confine del commit, ticket e prove integrate](restore-mutation-audit-2026-10-21.md).
850 core +36 design system, lint 0/19, iOS/debug; **29/29 probe del vero AppGraph**. I 14 nuovi
test core e sei prove integrate coprono mutazioni mentre il worker è sospeso, callback dopo commit
prima della pubblicazione, cancellazione del caller, snapshot/commit falliti e perdita dei permessi.
Nessun vecchio ticket torna valido al termine. Pausa e osservazione della route restano disponibili.
La preparazione non tocca dati reali; solo chiavi gestite sono sostituite. Un'eccezione successiva
al commit non viene descritta come rollback. Modalità visive, storage nativo e process death restano aperti.

### Incremento 12 — focus, ripresa esterna e richieste asincrone

[Report con contratti Media3, casi causali e limiti nativi](audio-overlap-stop-follow-up-2026-10-21.md).
862 core +36 design system, lint 0/19, iOS/debug e controllo strutturale APK passati. I 12 nuovi
test core coprono coda temporanea/checkpoint dopo Stop, indisponibilità prima del Play, fallback
storico solo a coda vuota e prevalenza di richieste/pausa più recenti. La review ha corretto uno
scope di conferma troppo ampio prima dell'integrazione e il precheck del decoder già in pausa.
I casi focus con due voci Media3 e i casi del vero MediaController sono soltanto compilati;
non vengono convertiti in prove native superate.

### Incremento 13 — accesso alla musica e ingresso vocale

[Report di recupero permessi, lifecycle e intenti](permission-voice-audit-2026-10-21.md).
866 core +36 design system, lint 0/19, iOS/debug e integrità APK passati. La scelta di recupero
non dichiara un rifiuto permanente e conserva sempre il tentativo esplicito; la cronologia
locale della richiesta non entra nel backup Songlass. Voice registra il proprio intento prima
della scansione e una richiesta vecchia non prevale su un comando nuovo. Il guard alla vera
ricreazione evita di ripetere l'intent iniziale. Quattro test di sequenza passati; le API
Android e l'assistente richiedono ancora prove native.

### Incremento 14 — persistenza ordinaria Home ed equalizzatore

[Report con guasti causali, rollback e retry](ordinary-persistence-audit-2026-10-21.md).
879 core +36 design system, lint 0/19, iOS/debug e integrità APK passati. I 13 nuovi test
iniettano errori dopo modifiche effettive e verificano store, stato e repository ricreati,
poi il retry. Le azioni EQ includono tutte le selezioni/rimozioni correlate nello stesso
batch; la UI unisce attivazione e banda/preset. Nessuna scrittura per tick, nessuna nuova
dipendenza. I messaggi non promettono una durabilità che apply/NSUserDefaults non forniscono.

## Regressione conclusiva e limiti residui

Build pulita senza cache: **879 core /114 suite +36 design system /4 suite**, zero test
falliti, in errore o saltati. Lint **0 errori /19 warning**, shared iOS Arm64, APK debug e
release minificata APK/AAB passati. Inventario di **566 input** identico prima/dopo il gate.
Il core finale è byte-identico a quello delle **29/29 prove AppGraph** dell'incremento 14;
non è stato contato come una nuova esecuzione Android. L'ultima pulizia del compilatore
rimuove soltanto una safe call ridondante dopo un controllo non-null nella conferma di
eliminazione playlist smart. Hash, ispezione dei pacchetti e warning nel
[rapporto finale](roadmap-final-verification-2026-10-21.md).

La review di copertura non ha individuato un altro requisito di codice aperto nei contratti
degli otto blocchi. Rimangono le verifiche native documentate, le decisioni esplicitamente
rinviate nella roadmap e gli input del titolare per una pubblicazione store. Non sono stati
abbassati effetti grafici o qualità audio, aggiunte dipendenze o riavviato ripetutamente l'AVD.
