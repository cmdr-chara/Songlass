# Colori delle copertine: analisi condivisa — 2026-10-20

## Ambito e causa

Player, tinta della pagina e protezione delle icone usavano gli stessi pixel a 256 px,
ma ogni sito di composizione chiamava `samplePixels()` e ricalcolava i colori.
`toPixelMap()` legge l’intera bitmap anche quando poi si usano solo 256 campioni.
La lettura e il calcolo avvenivano sincronicamente durante la composizione.

`CachedArtworkImage.colors` conserva ora campioni e analisi lazy nel risultato del loader.
Il loader Android restituisce lo stesso oggetto della propria cache, condiviso anche fra
brani che incorporano la stessa cover. Seed, bordo inferiore, header e scrim si calcolano
una volta quando richiesti. Nessuna cache globale aggiuntiva di bitmap.

Il consumo comune verifica l’identità della bitmap prima di riusare l’analisi: una
riserva dell’album o l’immagine precedente non eredita i colori dell’URI ancora in carica.
In assenza di un risultato condivisibile mantiene l’analisi locale con `remember`.
I segnaposto continuano a usare i loro colori. Immagini, formule, ordine dei campioni,
fade, blur/rifrazione, molle e percorso audio non sono stati modificati.

Trade-off: i piccoli elenchi dei 256 campioni e dei 64 campioni superiori restano in
memoria con le voci analizzate della cache, anziché essere ricreati in ogni consumatore.
Si liberano con la voce; nessuna copia o ulteriore riferimento globale alle bitmap.

## Protocollo e risultati

HEAD di partenza `d828a0d`, con lavoro precedente non committato preservato.
Emulator-5554, Android API 37 x86_64, 1280×2856, densità 480; renderer software
SwiftShader. Solo emulatore collegato. Build debug, bitmap già decodificate a 256 px;
nessuna lettura file nel tratto misurato. Libreria di 609 brani.

Prima è stata misurata la versione originale: mediana 19,45 ms e 14.057.472 byte
allocati per lotto. Poi il confronto originale/candidato è stato eseguito nello stesso
APK, sul thread principale: 10 giri di riscaldamento, 30 misure per variante, ordine
ruotato a ogni giro. Ogni lotto contiene 12 richieste, 10 bitmap distinte; tre palette
(context/player/header) più scrim, con gli stessi valori delle funzioni di produzione.

| Variante | Mediana per lotto | P90 | Mediana byte allocati osservati |
| --- | ---: | ---: | ---: |
| Algoritmo originale | 20,064 ms | 29,964 ms | 14.090.240 |
| Analisi condivisa appena creata | 9,540 ms | 13,686 ms | 3.686.400 |
| Analisi già disponibile | 0,373 ms | 0,866 ms | sotto la granularità del contatore |

Prima analisi: −10,525 ms (−52,45%) e −10.403.840 byte temporanei (−73,84%)
per lotto. Le allocazioni sono lette con `Debug.getRuntimeStat("art.gc.bytes-allocated")`,
un contatore globale e quantizzato: il valore caldo osservato di zero **non** significa
assenza di allocazioni. Il costo dei nuovi piccoli elenchi mantenuti dalla cache è
incluso nella variante fredda, ma il contatore non misura la memoria trattenuta.

Confronto causale del percorso CPU isolato; questi numeri non sono una misura degli FPS,
della RAM totale o dell’aumento di fluidità dell’intera app. Nessuna percentuale sul
telefono reale o sulla release. Il limite GPU della navbar Liquid a 120 Hz resta aperto.

Riproduzione, con APK debug e raccolta già autorizzata:

```bash
adb -s emulator-5554 shell am broadcast \
  -a dev.cmdrchara.songlass.debug.BROWSE_PROBE \
  -n dev.cmdrchara.songlass/.debug.BrowseProbeReceiver \
  --ez artworkColorPerformance true
adb -s emulator-5554 logcat -d -s ArtworkColorPerf:I
```

Sonda solo debug; legge la raccolta, senza riprodurre brani o scrivere preferenze/file.
Il riferimento originale resta nella sonda per confronti ripetibili.

## Qualità e verifiche

- Uguaglianza esatta degli oggetti palette e dell’alpha dello scrim per tutte le bitmap
  del campione; controllati anche media dell’header, cover assente e identità del
  risultato nativo ripetuto/separazione 256–1024. Digest palette identico nelle tre
  varianti: `37ef8ae7690b36b579c17d4414f90c57615c03b9b4607cd26cd2b3acbd65e770`.
- `:designsystem:testAndroidHostTest`: 36 test, zero errori/fallimenti.
- `:androidApp:assembleDebug`, `:androidApp:lintDebug`, `:shared:compileKotlinIosArm64`
  e `:androidApp:assembleRelease` passati. Nessuna nuova dipendenza.
- Player FullBleed con lo stesso brano in pausa nei tre stili, chiaro/scuro: sei
  schermate ispezionate, controlli presenti, nessuna eccezione fatale nei log.
- 37 valori stringa delle preferenze iniziali ripristinati esattamente; app riavviata
  e attiva. Nessuna modifica ai file musicali.
- Android debug finale installata sull’emulatore; release compilata e firma verificata,
  non eseguita su telefono. iOS: compilazione condivisa, nessuna esecuzione nativa.

## Artefatti

Cartella: `/home/chara/Work/songlass-artwork-analysis-2026-10-20/`.
`baseline.json`, `paired.json`, `metrics-summary.json`, log di build, `ui-cases.json`,
sei schermate player, `restore.json`, snapshot iniziali e patch dei due file di produzione.

Release di prova, firmata con la chiave di sviluppo esistente:
`/home/chara/Work/Songlass-exports/Songlass-2026-10-20-artwork-optimized-release.apk`.
SHA-256: `168182fb8cffe09d2aec75cb56f0c42357186ae786b14f724cb1125e5428381e`.
Debug: `/home/chara/Work/Songlass-exports/Songlass-2026-10-20-artwork-optimized-debug.apk`.
Hash/firme in `exports.json`. Nessun commit o push.
