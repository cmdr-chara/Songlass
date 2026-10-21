# Audit 2 — copertine, widget e azione primaria del player

Data: 2026-10-21. Base dell'implementazione isolata: `c9e07b0ca767ebb04dde97204dd69845bbafe3b6`,
successiva alla pubblicazione del blocco 8. Nessuna nuova dipendenza, modifica ai file audio o
importazione di asset privati. Questo report distingue l'analisi del codice dalla prova nativa.

## Difetti riscontrati e correzioni

| Difetto e percorso causale | Correzione |
| --- | --- |
| `Track.artworkKey` dipendeva solo da URI e revisione. Due identità canoniche diverse con lo stesso URI/revisione condividevano la cache. | La chiave comprende anche l'ID canonico opaco, codificato senza ambiguità. `Track.uri` resta il data source originale. La chiave viene calcolata alla costruzione del modello, non a ogni composizione. |
| Dopo revoca/scansione fallita, `allTracks` resta disponibile per mostrare titoli; provider, widget e loader potevano però riaprire quegli URI storici. | `ArtworkAvailability` pubblica un indice solo da una scansione verificata, respinge identità/URI ambigui e revoca i permessi durante indisponibilità o nuova scansione. Ogni nuova lettura audio controlla il permesso e la disponibilità corrente prima/dopo IO; anche il fallback thumbnail ricontrolla prima della seconda lettura. |
| Un risultato nullo veniva memorizzato senza scadenza; il ripristino del permesso con metadati identici non causava un nuovo tentativo. | I risultati nulli appartengono alla revisione della disponibilità. La revisione cambia anche quando la nuova scansione è identica; il design system rilancia immagini non risolte e prefetch visibili. Un accesso bloccato non inserisce un risultato negativo. |
| `NowPlayingWidgets.refresh` avviava render indipendenti dall'observer: una decodifica lenta di A poteva pubblicare A dopo B. | Un solo `LatestWidgetRenderer` gestisce observer e refresh manuale, invalida la generazione precedente senza attenderne IO e pubblica solo il risultato corrente. Android ricontrolla anche lo snapshot live prima dell'aggiornamento RemoteViews. |
| Il widget osservava `playWhenReady`: a `Ended`/`Error` poteva conservare l'icona/azione Pausa. | Snapshot e osservazione usano `PlayerState.isPlaying`. Posizione e tick non fanno ridisegnare il widget. |
| La copertina quadrata aveva ruolo Button ma `onClick = {}`; solo il long press espandeva. | Il tap e l'azione accessibile eseguono l'espansione già esistente, con la traduzione esistente. Il long press resta disponibile. FullBleed, geometria, ponte, animazioni e impostazioni di movimento/trasparenza non sono modificati. |

Il provider verifica inoltre il percorso di lettura, la revisione richiesta e il permesso corrente
prima di fornire il pipe; un browser che chiude anticipatamente il pipe non causa un'eccezione non
gestita. Il caricatore delle notifiche usa la stessa cache verificata e un solo executor di processo,
anziché creare un thread permanente a ogni ricreazione del servizio.

## Contratto di lettura e conservazione della cache

`ArtworkAvailability.Index.build(tracks)` prepara mappe immutabili fuori dal rendering/Main. Gli ID
canonici duplicati, gli URI condivisi da più record e i dati senza identità/URI non autorizzano letture.
Un permesso lega chiave, traccia e istanza dello snapshot: una scansione successiva lo invalida anche
se i metadati sono uguali. Il callback del loader legge direttamente `hasAccess`, `hasCompleteLibraryScan`,
`isLibraryLoading` e l'errore corrente; non attende un collector per vietare IO.

Una copertina positiva già verificata può restare visibile in Compose, widget e notifica dalla memoria,
compreso durante la riproduzione di un decoder già aperto mentre la libreria è indisponibile. Nessun
URI viene riaperto per questo. Le chiavi canoniche evitano che il nuovo file B erediti quella di A.
Se il widget non possiede un'immagine verificata, usa la copertina generativa locale; non prova un URI
storico. Il provider per browser esterni è più conservativo: senza permesso corrente rifiuta la richiesta.

La condivisione delle immagini embedded per hash, i budget delle due cache, i tre bucket dimensionali,
il downscale filtrato e il limite di decodifiche concorrenti restano attivi. Un decoder già iniziato può
completare il lavoro; un risultato di uno snapshot revocato non viene pubblicato né aggiunto alla cache
della traccia. La preview di un'immagine scelta esplicitamente dal picker del tag editor conserva il
proprio grant e percorso image-only: non autorizza l'apertura di audio privo di chiave verificata.

## Integrazione nel composition root

Gli hook sono integrati in `AppGraph` e `SonglassApplication`, preservando le correzioni successive
alla base isolata. Il contratto verificato è:

1. Un `artworkAvailability` di processo nel graph.
2. Invalidazione all'inizio della scansione e nella normale invalidazione di disponibilità.
3. Costruzione dell'indice su `Dispatchers.Default` dal risultato della scansione.
4. Pubblicazione solo dopo controllo finale della generazione di accesso e indicizzazione riuscita.
   `hasCompleteLibraryScan=true` e `isLibraryLoading=false` devono precedere la notifica della revisione:
   un observer Main.immediate non deve ricevere l'unico retry mentre il guard è ancora chiuso.
5. Costruzione del `MediaStoreArtworkLoader` dopo l'assegnazione del graph; tutte le superfici Android
   condividono l'istanza dell'applicazione.

L'invalidazione passa dal metodo comune: durante ogni scansione restano visibili i titoli e il
decoder già aperto, mentre marker, nuove aperture, prefetch e immagini attendono l'indice completo.
La migrazione persistente dei marker legacy precede la pubblicazione dei nuovi titoli, senza aprire
la disponibilità: un errore di scrittura non pubblica una scansione parziale. Il nuovo
`reconcileStoredIdentities` conserva le modifiche dell'utente avvenute prima del successivo
`setLibrary`, che usa lo stato corrente.

## Test e prove disponibili

Sono stati aggiunti **11 test core** in `ArtworkAvailabilityTest` e `WidgetRenderingTest`:

- Identità diversa sullo stesso URI, revisione distinta, ID opachi con punteggiatura/Unicode.
- Indici incompleti o ambigui; revoca e recovery con metadati identici.
- Divieto di IO con readiness già revocata prima del collector.
- Revoca di permesso o sostituzione dello snapshot durante una lettura sospesa.
- Azione widget per Ready/Buffering/Ended/Error/Idle e assenza di render per i tick.
- Cambiamento della sola disponibilità, refresh manuale identico e completamento tardivo di una
  decodifica non cancellabile di A dopo il render di B.

Il probe Android esistente `PlayerPerformanceProbe` conserva le decodifiche reali delle fixture a
256/1024 px e i controlli di hash/condivisione/cancellazione. La chiave inventata ora deve essere
rifiutata. Sono aggiunte verifiche del loader reale per snapshot assente, raw URI non autorizzato,
readiness diretta, positivo conservato in memoria, risultato negativo e retry dopo invalidazione.
Lo stato di disponibilità del probe è locale: non invalida il graph e non modifica file multimediali.

**Verifica integrata eseguita dal coordinatore:**

- Gate richiesto dal progetto, più `:designsystem:testAndroidHostTest` e
  `:androidApp:assembleDebug`, completato con exit 0. **691 test core / 87 suite** e
  **36 test design system / 4 suite**, zero fallimenti/errori/skipped; lint **0 errori / 17 warning**,
  compilazione shared iOS Arm64 e APK debug riuscite. Log `evidence/env/audit2-artwork-gate1.log`.
- **19/19 probe JVM del vero AppGraph**: i 16 casi precedenti restano verdi; i tre nuovi controllano
  invalidazione sincrona a inizio scansione, osservatori immediati della revisione artwork e
  impossibilità di riarmare comandi quando sono stati pubblicati i titoli ma non ancora l'indice.
  Rimangono verificati anche fallimenti della migrazione marker, backup, permessi e file riscritti.
  Evidenza `evidence/appgraph-jvm-2026-10-21/audit2-artwork-691-canonical-fixture/`;
  SHA-256 del core `ffc35f1a6ca84c9457016ff33e95f474b153dc0b9177daf12cac23f1449dc170`.
- Il primo passaggio del probe nuovo cercava il nuovo file tramite ID di piattaforma anziché
  tramite l'ID canonico assegnato dal registro: 18/19, errore del fixture conservato nel log
  `audit2-artwork-691/`. Corretto il fixture, mantenendo tutti i controlli e aggiungendo l'asserzione
  che l'ID nuovo sia canonico; nessun test di produzione indebolito.
- Revisione indipendente delle aperture/cache/provider/widget, revisione del diff integrato e
  `git diff --check` completate. Nessuna dipendenza o asset distribuito aggiunto.

Il probe Android è aggiornato e compilato ma **non eseguito**. Nessun nuovo screenshot, misura
Android o risultato di prestazioni viene attribuito a questa implementazione. La possibilità di
conservare un'immagine positiva già verificata in memoria è intenzionale; non autorizza una nuova
lettura dopo la revoca e non trasferisce la cache a un'altra identità canonica.

## QA nativa ancora aperta

- Sei combinazioni stile/aspetto: tap, TalkBack e long press sulla copertina quadrata, espansione,
  ritorno, testo grande e Riduci movimento; regressione della presentazione FullBleed.
- Widget piccoli/larghi dei tre stili: cambi rapidi A/B, cache fredda, cambio tema/configurazione,
  aggiunta di un widget durante una lettura, fine naturale, errore decoder e ripresa effettiva.
- Revoca/ripristino permessi con player o pagina conservata aperti; scansione fallita/ripetuta e
  ricreazione del processo. Un risultato nullo deve essere ritentato senza navigare via dalla pagina.
- Notifica/lock screen e Android Auto: richieste vecchie, URI riutilizzato o reindicizzato, chiusura
  anticipata del pipe, recovery e frequenza dei retry richiesti da Media3/browser reali.
- Probe di cache/decodifica e confronto prestazionale Android con le stesse fixture e impostazioni.

I test del modello dimostrano ordinamento e autorizzazione dichiarati, non il comportamento del
launcher, l'integrazione Media3, la qualità visiva o le prestazioni di un dispositivo fisico.
