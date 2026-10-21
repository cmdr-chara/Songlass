# Audit complessivo del prodotto — 21 ottobre 2026

## Perimetro e metodo

Seconda fase distinta, avviata **dopo** l'integrazione dei blocchi 1–8 tecnicamente eseguibili
(remote `042d103aae39d30ac07b1f63e555fbe0942d16eb`). Non è una nuova etichetta per i soli gate
precedenti. Comprende codice già esistente, percorsi di navigazione, dati locali, operazioni
asincrone, import/export, accessibilità e costo computazionale. Le correzioni vengono pubblicate
in incrementi separati dopo revisione e gate del progetto; non si aggiungono dipendenze.

Gli agenti lavorano in copie isolate con proprietà esclusiva: testi/backup, immagini/widget,
playlist M3U. Il coordinatore integra AppGraph/Application, misura history/libreria e rivede
impostazioni, dati persistenti e percorsi globali. I gate Gradle sono serializzati.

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
| Home, personalizzazione, fissati, anniversari, recenti | Azioni, riferimenti di raccolta, filtri e statistiche | Revisione funzionale in corso |
| Libreria, brani, preferiti, album, artisti, cartelle, facet | Risoluzione dei membri, indici, salto alfabetico, snapshot aggiornati | Revisione + misure comparabili in corso |
| Cerca e cronologia ricerca | Risultati coerenti, campi distinti, svuotamento e navigazione | Test preesistenti preservati; revisione in corso |
| Impostazioni, ricerca e sottopagine | Destinazioni, indici lazy, evidenziazione, Indietro, bozze e accessibilità | Lettura di navigazione/mappature; QA UI aperta |
| Mini player, player esteso, coda e aggiunte temporanee | Trasporto, overlay, artwork, ritorno alla raccolta, slot non disponibili | Artwork e trasporto corretti; gate 724, testo grande in audit |
| Testi, importazione, sincronizzazione e condivisione | Identità, ordine dei risultati asincroni, errori, fonti di rete | Correzione dei testi importati in corso |
| Segnalibri e ripresa per traccia | File mancanti, riferimenti legacy/canonici, backup, fine/seek | Gate blocchi 3–8; revisione integrata ulteriore aperta |
| EQ, AutoEQ, profili per uscita, informazioni audio | Azioni e valori applicati, fallback, dati osservati vs sconosciuti | Mappature ricerca lette; prove audio native aperte |
| Playlist manuali e intelligenti, editor/import/export | Identità, duplicati, mancanti, revisione prima di importare | Manuali/M3U corretti e gate 713; smart/export e pagine mancanti in audit |
| Statistiche | Conteggi e date intatti, snapshot di backup coerenti, allocazioni | Persistenza/misure completate; aggiornamento al cambio giorno in corso |
| Backup e ripristino | Snapshot completo, conferma rivalidata, fallimenti/cancellazioni | Probe AppGraph 21/21; estensione testi in corso |
| Tag editor e recupero, Informazioni/licenze | Provenienza delle bozze, scrittura/rollback, uscita dalla UI, recupero | Gate 675 + artifact dal blocco 8; SAF/process death aperti |
| Widget, notifiche, sessione, controlli esterni e Auto | Unica identità/stato, nessuna copertina tardiva o apertura obsoleta | Artwork/widget corretti e gate 691; trasporto corretto e gate 724; prove client/native aperte |
| Liquid Glass, Material Glass, Miuix | Primitive condivise, navigazione, riduzione movimento/trasparenza, IT/EN | Revisione sorgente; sei combinazioni look/aspetto non certificate |

## Difetti autonomamente individuati

| ID | Problema osservato nel codice / probe | Correzione o verifica |
|---|---|---|
| A2-LYRICS-ID | Testi importati persistiti soltanto sotto URI: un ID MediaStore riutilizzato può ereditare testo di un altro file | Migrazione conservativa e ricollegamento esplicito in corso |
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

La fase è in corso. I singoli report saranno collegati qui solo con i risultati effettivamente
eseguiti, le misure, le regressioni corrette e i commit remoti confermati.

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
degli omessi: correzione separata in corso, senza attribuirle questo risultato.

### Incremento 4 — coda e controlli esterni

[Report con regressione riprodotta e contratti Media3](external-controls-audit-2026-10-21.md).
724 core +36 design system, lint 0/17, iOS/debug; 21/21 probe sul vero AppGraph. Un fallimento
del nuovo test di handover/Repeat One ha condotto alla correzione del prefetch consumato,
poi verificata mantenendo l'asserzione. La seconda revisione ha aggiunto la risposta di
resumption dal core, scansioni condivise non cancellate dai client e token di intento per
le gesture cuffia ritardate. Prove Android/Auto/BT e audio rimangono aperte.
