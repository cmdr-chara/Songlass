# Ricerca e aggiornamento della libreria — 2026-10-20

## Ambito e modifica

Percorso condiviso dai tre look, senza modifiche a UI, audio, artwork o dipendenze.
`MusicLibrary` precalcola i campi minuscoli, compresi i crediti degli artisti, una
volta per snapshot. Le stringhe comuni condividono la normalizzazione durante
la costruzione; i campi rimangono separati. Stessi oggetti, duplicati e ordine dei
risultati; stessi trim/lowercase Unicode e ricerca per sottostringa.

`LibraryIndex` coordina refresh esplicito e flusso brani/filtri con un mutex.
Costruzione su `Dispatchers.Default`, riuso dello snapshot per input uguali e
scarto delle costruzioni superate da nuovi input. `refreshLibrary()` continua ad
attendere una libreria pronta. Il flusso di processo completa l'aggiornamento anche
se la coroutine della schermata richiedente viene cancellata. MediaStore viene
comunque riletto: nessuna cache che nasconda file o tag appena cambiati.

## Protocollo e risultati

Emulatore `songlass_api37`, Android API 37 x86_64, GPU host Intel/Mesa, 60 Hz,
6 core/6 GiB. Debug, stesso processo/APK per il confronto di ricerca; nessuna
modifica alla configurazione dell'AVD. HEAD `d828a0d`, con ampio lavoro locale
preesistente conservato. R8/release compilata separatamente, non misurata.

609 brani reali filtrati; scenario grande: 10.000 copie in memoria, con ID e titoli
unici, ricavate dalla stessa raccolta. Nessun file musicale creato o modificato.
Query: `h`, `ha`, `hayato`, `jo`, `jojo`, `love`, `zzqzx-no-match`, `İ`.
Otto passaggi di riscaldamento, poi 20 coppie alternate originale/indicizzata.
La sonda contiene la funzione di ricerca precedente e verifica l'uguaglianza
completa dei risultati per ogni query prima delle misure.

Tempi in ms per **gruppo di otto ricerche**, non per singola ricerca o frame:

| Brani | Originale p50 / p90 | Indicizzata p50 / p90 | Riduzione p50 |
| --- | --- | --- | --- |
| 609 | 37,110 / 46,824 | 3,853 / 4,279 | 33,256 ms (89,6%) |
| 10.000 sintetici | 564,870 / 612,956 | 42,327 / 44,049 | 522,543 ms (92,5%) |

Confronto CPU isolato comparabile. Non misura FPS, latenza completa della UI,
fluidità della navbar, tempi su telefono o prestazioni della release.

Allocazioni ART mediane per gruppo: circa 7,93 MB → 0,033 MB e 127,36 MB →
0,401 MB. Il contatore è globale al processo e aggiornato a blocchi: include
attività concorrente e attribuzioni ritardate, con zeri e outlier conservati.
Sono indicazioni del lavoro temporaneo, non misure esatte del solo metodo o
RAM trattenuta. Il nuovo indice conserva campi normalizzati lineari nella libreria;
il dizionario di costruzione viene scartato. L'aumento di heap residente e il
costo aggiuntivo di preparazione dell'indice non sono stati isolati/misurati.

Prima: due pubblicazioni non vuote per un refresh, con costruzioni sul chiamante
Main. Dopo: una pubblicazione, costruzione in background. Refresh diagnostico
finale: 33,3 ms / 443,9 ms; refresh con dati uguali: 1,6 ms / 6,5 ms e identità
dell'indice conservata. Sono singole osservazioni, non un confronto statistico dei
tempi di scansione/refresh. Il costo MediaStore resta separato.

## Verifiche e riproduzione

- Suite core: 385 test passati, sei nuovi su ricerca e indice. Confronto completo
  di risultati ordinati con Unicode, crediti multipli, null, duplicati, limiti fra
  campi e tag modificati. Concorrenza, cancellazione e input cambiati in volo;
  controllo mirato ripetuto dopo estensione al cambio dei soli filtri.
- Android debug/release, lintDebug e shared iOS Arm64 compilati. iOS non eseguito.
- Sonda Android: filtri e tag pronti al ritorno, riuso per input uguali e
  pubblicazione anche con chiamante cancellato, su entrambi gli scenari.
- Ricerca `hayato` e risultato vuoto nei tre look: Liquid chiaro, Material scuro,
  Miuix chiaro. Controllo mirato, non QA completa chiaro/scuro. Preferenze originali
  ripristinate byte per byte; debug finale lasciata installata. Release firmata
  con la chiave di sviluppo esistente, non eseguita su dispositivo.

Sonda presente **solo nella build debug**:

```bash
adb -s emulator-5554 shell am broadcast \
  -a dev.cmdrchara.songlass.debug.BROWSE_PROBE \
  -n dev.cmdrchara.songlass/.debug.BrowseProbeReceiver \
  --es searchPerformance real
# Ripetere con --es searchPerformance large; log SearchPerf.
```

Artefatti: `/home/chara/Work/songlass-search-library-2026-10-20/`, inclusi APK
iniziale, snapshot dei sorgenti, patch limitata al task, dati grezzi e riepilogo.
Conservati anche i tentativi intermedi: iterazione con iteratori dei campi, sonda
interrotta da una durata non supportata (corretta a 120 secondi), prime catture UI
con etichette enum non valide per il vecchio helper (scartate e ripetute usando i
valori persistenti verificati). Nessuno di questi tentativi è nei risultati finali.

APK locali in `/home/chara/Work/Songlass-exports/`:
`Songlass-2026-10-20-search-optimized-debug.apk` e
`Songlass-2026-10-20-search-optimized-release.apk`.
Nessun commit o push.
