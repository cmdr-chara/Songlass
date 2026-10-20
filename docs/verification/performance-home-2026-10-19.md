# Ottimizzazione Home, seconda passata — 2026-10-19

## Risultato

Il calcolo di “Aggiunti di recente” deduplica gli album tramite la chiave titolo/artista
che `MusicLibrary` usa già per identificarli. Prima, `HomeItem.AlbumItem.hashCode()`
visitava tutti i metadati di tutti i brani dell’album per ogni canzone candidata.
La sequenza ora si ferma dopo dodici card distinte; resta necessario ordinare gli
inserimenti per data. I singoli mantengono l’uguaglianza completa di `Track`, anche
se una sorgente restituisce lo stesso ID con metadati diversi.

Non cambia alcun contenuto, ordine, suggerimento o limite delle card. Nessuna modifica
a DSP, decoder audio, immagini, cache, shader, blur, animazioni o componenti dei tre stili.
Nessuna nuova dipendenza. L’indice ottimizzato nella prima passata rimane invariato.

## Metodo e misure

Emulatore visibile `emulator-5554`, Android 17/API 37, x86_64, renderer Google SwiftShader,
1280×2856, densità 480. Build debug, stesso checkout iniziale `d828a0d` con modifiche
locali preservate; snapshot di 347 file prima del lavoro. Nessuna misura su telefono reale.
Libreria reale: **609 brani, 49 album, 38 ascolti**. Snapshot di preferiti, scorciatoie,
playlist e cronologia reali; orologio del probe fissato a `1792368000000` ms.

`HomePerformanceProbe` gira su `Dispatchers.Default`, consuma i risultati e non avvia audio.
Per ogni invocazione: trenta riscaldamenti per ciascuna variante del passaggio isolato,
quaranta campioni alternando l’ordine vecchio/nuovo; poi trenta riscaldamenti e quaranta
campioni del `HomeFeed.build` effettivo. Tre invocazioni prima e tre dopo. Il passaggio
isolato nel probe riproduce esattamente le due trasformazioni e controlla l’uguaglianza.
La misura dell’intera Home usa direttamente la funzione di produzione.

Mediane, ms:

| Build / invocazione | Passaggio originale | Passaggio ottimizzato | Home completa |
| --- | ---: | ---: | ---: |
| Baseline 1 | 3,3025 | 1,2652 | 3,0041 |
| Baseline 2 | 1,2510 | 0,1773 | 1,8462 |
| Baseline 3 | 1,6440 | 0,2468 | 1,7464 |
| Candidata 1 | 2,1728 | 0,9524 | 1,9126 |
| Candidata 2 | 1,4329 | 0,1913 | 0,9056 |
| Candidata 3 | 1,4189 | 0,2228 | 0,8529 |

Il confronto isolato è **comparabile**: varianti intercalate nello stesso processo e
stesso input, miglioramento in tutte e sei le invocazioni. Per l’intera Home la mediana
delle mediane passa da **1,8462 a 0,9056 ms**; il dato è **direzionale**, perché i processi
sono separati e risentono del riscaldamento ART. I p95 delle tre invocazioni vanno da
3,2632–3,3932 ms prima e 1,0149–2,5322 ms dopo. Non sono tempi di avvio né frame time;
non dimostrano un aumento degli FPS, una riduzione della memoria o prestazioni release.

Digest SHA-256 dell’intero feed identico in tutte e sei le invocazioni:
`1d1ed3894265f41c86a60cf51dcc6ed88689b7b8f546eb7a476b5bc8cd8bb709`.

## Ipotesi scartata

Contatori `SideEffect` temporanei nel contenitore principale e nel mini player durante
una breve riproduzione reale: tre finestre da circa 2,46–2,49 s, rispettivamente
**0/0/0** e **10/10/10** ricomposizioni. Non emerge lavoro ripetuto in quel contenitore:
nessun refactoring delle subscription audio è stato applicato. Il contatore non copre
ogni discendente né sostituisce un profilo completo CPU/GPU. `App.kt` è tornato identico
allo snapshot iniziale e i marcatori sono assenti dai DEX finali.

La prima preparazione di questa prova è stata scartata: dopo l’installazione il servizio
era in stato NONE, non PAUSED. È stato preparato un brano reale tramite Cerca e messo
subito in pausa prima della misura; la voce aggiunta nei recenti è stata poi rimossa.
Le schermate catturate immediatamente dopo installazione, prima del layout pronto,
non sono utilizzate come prova visiva né come misura di avvio.

## Verifiche e riproduzione

- **364 test core**, zero fallimenti, incluse due nuove verifiche di equivalenza con
  album densi, date uguali/assenti, compilation, artisti diversi e ID ripetuti.
- APK Android, lint Android e compilazione Kotlin iOS Arm64 riusciti; iOS non eseguito.
- Home e card recenti verificate sul solo emulatore; nessuna modifica ai file musicali.
- APK finale installato con `install -r`, senza cancellare i dati.
- Preferenze e recenti originali confrontati prima/dopo; dettagli in `final-device.json`.

Probe solo debug, protetto dal permesso DUMP del ricevitore esistente:

```bash
/home/chara/Android/Sdk/platform-tools/adb -s emulator-5554 shell am broadcast \
  -a dev.cmdrchara.songlass.debug.BROWSE_PROBE \
  -n dev.cmdrchara.songlass/.debug.BrowseProbeReceiver --ez homePerformance true
/home/chara/Android/Sdk/platform-tools/adb -s emulator-5554 logcat -d -s HomePerf:I '*:S'
```

Attendere il risultato prima di ripetere e lasciare la riproduzione in pausa.
Dati grezzi, baseline APK e sorgenti, misure candidate, log e screenshot:
`/home/chara/Work/songlass-performance-2026-10-19-round2/`.
APK: `/home/chara/Work/Songlass-exports/Songlass-2026-10-19-home-optimized.apk`.
Nessun commit o push eseguito.
