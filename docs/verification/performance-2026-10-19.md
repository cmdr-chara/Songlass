# Ottimizzazione dell’indice libreria — 2026-10-19

## Intervento e limiti

`MusicLibrary` costruisce una volta l’associazione tra ID dei brani e posizioni degli album;
ogni artista risolve così le proprie appartenenze senza scandire tutti i brani di tutti gli
album. Le posizioni mantengono l’ordinamento precedente, anche con compilation, ospiti e ID
ripetuti dalla sorgente. `albumOf` usa una mappa (titolo, artista di raggruppamento),
conservando la risoluzione per metadati anche per brani esterni alla libreria.

Audio, DSP, risoluzione/cache delle copertine, rendering, blur, animazioni e impostazioni dei
due stili non cambiano. Nessuna dipendenza aggiunta. Il costo aggiunto è una piccola mappa
persistente per album (49 voci nel campione) e una mappa temporanea delle appartenenze durante
la costruzione. Non è stato misurato un miglioramento della memoria complessiva.

## Misura ripetibile

Emulatore già aperto `songlass_api37`, seriale `emulator-5554`, stessa libreria locale filtrata:
608 brani, 49 album, 174 artisti. Stessa build debug, stesso harness prima/dopo, nessuna modifica
a file, cronologia o preferenze. Tre invocazioni sequenziali per variante, ciascuna con 30
riscaldamenti e 30 misure per percorso su `Dispatchers.Default`. Input della Home fisso:
cronologia e preferiti vuoti, data costante; misura il calcolo del feed, non il rendering.
I risultati vengono consumati per impedirne l’eliminazione.

| Percorso | Mediane baseline delle 3 invocazioni (ms) | Mediane candidate (ms) |
|---|---|---|
| Costruzione indice | 29,115 / 25,848 / 24,753 | 19,489 / 15,129 / 14,392 |
| `albumOf` per tutti i 608 brani | 0,649 / 0,602 / 0,505 | 0,514 / 0,373 / 0,272 |
| Calcolo Home | 2,126 / 1,803 / 1,462 | 1,966 / 1,633 / 1,261 |

Mediana delle mediane per la costruzione: **25,848 → 15,129 ms (-41,5%)**.
Le misure calano con il riscaldamento del runtime in entrambe le varianti; i tempi di Home e
lookup sono piccoli e più sensibili al rumore. La conclusione riguarda l’indicizzazione
nell’ambiente debug misurato: non è una promessa di pari miglioramento nell’avvio, nei frame,
in release o su telefono reale. Non sono stati ridotti effetti grafici per ottenere il dato.

Digest SHA-256 identico nelle sei invocazioni per brani, album, artisti, playlist, albero delle
cartelle, lookup e Home (ordinamento e metadati inclusi):
`0b68c5fd7ed7f965439b0eb33af557a2c5ba79fa2f0e4ec3a584a236eb205d2a`.

Dati grezzi locali e baseline recuperabile:
`/home/chara/Work/songlass-verification-2026-10-19/performance/`
(`baseline.json`, `candidate.json`, `baseline-logcat.txt`, `baseline-debug.apk`,
`MusicLibrary.before.kt`). La baseline APK include lo stesso probe debug della candidata.

Probe manuale (solo debug, protetto da permesso DUMP):

```bash
ANDROID_SERIAL=emulator-5554 ~/Android/Sdk/platform-tools/adb shell am broadcast \
  -a dev.cmdrchara.songlass.debug.BROWSE_PROBE \
  -n dev.cmdrchara.songlass/.debug.BrowseProbeReceiver --ez performance true
ANDROID_SERIAL=emulator-5554 ~/Android/Sdk/platform-tools/adb logcat -d -s LibraryPerf:I '*:S'
```

Attendere il risultato prima di ripetere; lasciare la riproduzione in pausa per misure
confrontabili. Il probe richiama il normale aggiornamento libreria e non avvia riproduzione.

## Correttezza

- 231 test del core Android host passati, incluso confronto con le scansioni originali su
  compilation, ospiti, ID ripetuti, input invertito/vuoto, singoli e brani esterni.
- Build debug Android passata.
- Lint Android e compilazione Kotlin iOS Arm64 passati. iOS non eseguito.
- `git diff --check` passato; nessun commit o push eseguito.

APK esportato e installato con `adb install -r` senza cancellare dati:
`/home/chara/Work/Songlass-exports/Songlass-2026-10-19-optimized.apk`.
Dopo l’installazione MainActivity risulta in primo piano, processo attivo e nessuna
`FATAL EXCEPTION` nel log AndroidRuntime del processo osservato. È un controllo
di avvio, non una nuova verifica completa di tutte le schermate.
