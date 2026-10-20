# Ottimizzazione player, navbar e caricamento immagini — 2026-10-19

## Modifiche mantenute

- **Player, tutti gli stili:** la presenza dello sheet uscente è uno stato derivato booleano.
  La chiusura non ricompone più l’intero player ad ogni variazione del progresso della molla.
  Posizione, sagoma, crop, opacità, fade e proprietà della copertina continuano a leggere
  il progresso nelle fasi di layout/disegno, con gli stessi valori e la stessa fisica.
- **Navbar Liquid:** la destinazione visiva durante il drag è derivata. L’inchiostro cambia
  alle soglie delle destinazioni, mentre bolla, lente e rifrazione seguono ogni frame.
  Material e Miuix già differiscono nel disegno e usano letture differite per il movimento;
  non sono stati riscritti. Conservate Cerca separata, ponte, interazioni e accessibilità.
- **Copertine Android, tutte le schermate e stili:** un mutex per chiave attiva evita
  decodifiche contemporanee della stessa copertina/dimensione. La cache viene ricontrollata
  dopo l’attesa. Chiavi diverse restano indipendenti; il conteggio degli utenti elimina
  l’entrata temporanea anche dopo cancellazione. Cache, budget heap/8, chiavi con revisione,
  assenza di copertina, decoder, risoluzioni 256/1024 e pixel prodotti rimangono invariati.

Nessun taglio a DSP, bitrate, file musicali, blur, downsampling, molle, artwork,
transizione miniatura/copertina o dipendenze. La correzione Miuix sotto separa la
composizione della tinta dalla catena di filtri, senza ridurne il raggio o l’illuminazione.

## Striscia visiva Miuix rilevata durante la verifica

Lo screenshot dell’utente ha mostrato una fascia di sfondo nitido dentro il mini player
scuro. Il difetto è riprodotto anche nell’APK baseline, prima e dopo l’apertura del player;
non è introdotto dalle ottimizzazioni. I controlli semantici del precedente harness non
verificavano il fondo visivo e non erano sufficienti a rilevarlo.

Spostare il solo clipping sul livello di backdrop non ha risolto: prova conservata e
modifica scartata. È stata invece verificata la separazione del compositing: blur e
saturazione restano nei filtri, la tinta è disegnata con `onDrawSurface`. Rimangono 24 dp
(di base) / 12 dp (selezione), gli stessi colori, opacità, ombre e preset di illuminazione.
La fascia scompare prima e dopo la chiusura; risultato ricontrollato in chiaro e scuro.
La conclusione riguarda la catena di effetti nel renderer Android provato, senza attribuire
un difetto generale a tutti i backend Miuix. API consultata nella [documentazione Miuix
0.9.4](https://github.com/compose-miuix-ui/miuix/blob/v0.9.4/docs/guide/blur.md).

Prove: `baseline-miuix-before-player.png`, `baseline-miuix-after-player.png`,
`miuix-clip-trial-*` (negativa), `miuix-compositing-trial-*` e casi Miuix finali.


## Difetto preesistente corretto durante la verifica

Nella navbar Liquid il rilascio sceglieva la scheda dalla posizione corrente della
molla. Con rendering lento quella posizione poteva essere ancora dietro al dito.
Nell’APK baseline un drag Home→Libreria da 700 ms terminava su Home, quello da 2000 ms
su Libreria; il tap selezionava correttamente Libreria. Il controllo esclude quindi
un errore nell’area toccata e dimostra che il difetto precedeva queste ottimizzazioni.

Ora il rilascio usa l’ultima posizione logica del dito, aggiornata anche sull’evento UP.
La stessa conversione gestisce RTL e limiti della capsula. Il movimento e l’assestamento
mantengono le molle precedenti. I gesti da 700 e 2000 ms selezionano entrambi Libreria;
verificati inoltre ritorno a Home, tap e trascinamenti nelle due direzioni.

## Misure ripetibili

Emulatore visibile `emulator-5554`, Android 17/API 37 x86_64, 1280×2856, densità 480,
renderer **Google SwiftShader**. Build debug sul checkout `main`/`d828a0d` con lavoro locale
preservato; snapshot di 349 file sorgente/configurazione/documentazione. Libreria reale
con 609 brani. Nessun dato di telefono reale o prestazione release.

Contatori `SideEffect` temporanei in `LiquidGlassNowPlayingSheet` e `TabPill`:

| Carico | Baseline | Candidata |
| --- | --- | --- |
| Chiusura player Square scuro, tre cicli | 7 / 7 / 8 | 2 / 2 / 2 |
| Apertura degli stessi cicli | 1 / 1 / 1 | 1 / 1 / 1 |
| Navbar chiara, tre drag da 2 s, stessa destinazione verificata | 29 / 28 / 21 | 4 / 3 / 3 |

Per la navbar sono stati scaldati due percorsi prima dei tre campioni; Home→Libreria,
Libreria→Home, Home→Libreria. Un primo confronto con gesti da 1 s è conservato, ma il
confronto principale usa il carico da 2 s con destinazioni verificate anche nella baseline.
Questi numeri misurano invocazioni del composable osservato, non l’intero albero o gli FPS.
I contatori e i log di decodifica sono stati rimossi e risultano assenti dai DEX finali.

`PlayerPerformanceProbe`: otto burst per dimensione, quattro richieste concorrenti alla
stessa copertina locale, caricatore e cache immagine nuovi per ogni burst. Cache del
filesystem calda, non misura I/O disco a freddo. Risultati consumati; hash dei pixel dopo
la misura e hit caldo verificato. Le due build sono misurate sequenzialmente:

| Immagine | Bitmap per 4 richieste prima→dopo | Byte delle bitmap restituite prima→dopo | Mediana burst prima→dopo |
| --- | --- | --- | --- |
| 256×256 | 4 → 1 | 1.048.576 → 262.144 | 16,918 → 14,061 ms |
| 1024×1024 | 4 → 1 | 16.777.216 → 4.194.304 | 31,249 → 23,554 ms |

Numero di buffer e hash dei pixel sono confronti diretti: ogni campione della candidata
ha un solo buffer, con dimensioni e digest identici a quelli originali. I byte riguardano
le immagini mantenute dai quattro chiamanti, **non** una misura della RAM dell’intera app.
I tempi sono **direzionali**, soggetti a filesystem, ART e rumore dell’emulatore.
Nel percorso UI reale i log mostrano nella baseline quattro decodifiche da 256 entro 7 ms
e tre da 1024 entro 12 ms della stessa chiave; nessun burst duplicato entro 50 ms nella
candidata. I log conservano i timestamp per separare questi casi da caricamenti successivi.

`gfxinfo` è conservato integralmente: 103/106 frame nel primo carico e mediana del frame
time **200 ms in entrambe le build**. Non emerge un miglioramento complessivo di frame time
in questa misura su SwiftShader; non viene rivendicato un aumento degli FPS. Il guadagno
provato riguarda lavoro di composizione e bitmap duplicate. Nessun effetto è stato ridotto
per alleggerire artificialmente il rendering.

## Correttezza e qualità

- Hash dei pixel identico tra build per ogni dimensione in tutti gli otto burst.
- Screenshot del player Square aperto: **3.412.480 pixel identici** nell’area confrontata,
  esclusi status bar e barra di sistema (`visual-comparison.json`). La Home chiusa non è
  bit-identica: differenze fino a 21/255, prevalentemente nelle superfici di vetro dinamiche;
  non viene rivendicata identità pixel per pixel di ogni fotogramma dell’app.
- Verifiche native su dimensioni indipendenti, revisione della chiave, copertina assente,
  annullamento di quattro chiamanti concorrenti, richieste successive e zero chiavi attive
  trattenute dopo il completamento. Nessun campo di diagnostica aggiunto all’API release.
- Sei casi UI finali: Liquid/Material/Miuix **Square in chiaro** ed **Edge to Edge in scuro**;
  apertura, chiusura, ricomparsa del mini player e selezione schede. Square scuro Liquid
  verificato anche nei confronti baseline/candidata. Non è una matrice completa di tutti
  gli stati, orientamenti, font, dispositivi, testi, gesture multitocco o accessibilità.
- APK Android, lint Android e compilazione Kotlin iOS Arm64 riusciti. Nessuna modifica
  al core: i suoi 364 test della precedente passata non sono stati rieseguiti inutilmente.
  iOS compilato, non eseguito; il caricatore modificato è specifico di Android.
- APK installato con `install -r`, dati conservati, processo e MainActivity verificati.
  **37 preferenze stringa originali identiche**, comprese cronologie e playlist, dopo il
  ripristino di Liquid/scuro/Square. Nessun file musicale modificato, commit o push.

Il primo script candidata ha terminato con codice 143 dopo aver già salvato le tre misure
player, tre drag e `gfxinfo`, nel ritorno finale alla Home. Le misure non sono state scartate;
UI e processo sono stati ricontrollati separatamente. Il primo harness Square cercava
un’etichetta testuale sul manico, che espone invece l’etichetta dell’azione accessibile:
il controllo è stato corretto per verificare i controlli effettivi e la chiusura con Indietro.
Non era un crash dell’app.

## Riproduzione e artefatti

Probe espliciti **solo debug**, dietro il ricevitore protetto da DUMP:

```bash
/home/chara/Android/Sdk/platform-tools/adb -s emulator-5554 shell am broadcast \
  -a dev.cmdrchara.songlass.debug.BROWSE_PROBE \
  -n dev.cmdrchara.songlass/.debug.BrowseProbeReceiver --ez artworkPerformance true
/home/chara/Android/Sdk/platform-tools/adb -s emulator-5554 shell am broadcast \
  -a dev.cmdrchara.songlass.debug.BROWSE_PROBE \
  -n dev.cmdrchara.songlass/.debug.BrowseProbeReceiver --ez artworkConcurrencyChecks true
```

`preparePlayerPerformance` prepara il brano QA reale in pausa, modificando la sola coda;
`performanceUiCase` prepara stile/aspetto/presentazione tramite le API delle impostazioni,
da ripristinare dopo il controllo. Non usare queste opzioni come benchmark passivi.

Metodo Compose: [letture differite e fasi](https://developer.android.com/develop/ui/compose/performance/phases),
[buone pratiche](https://developer.android.com/develop/ui/compose/performance/bestpractices).

Dati grezzi, APK baseline/candidata, snapshot sorgenti, controlli e screenshot:
`/home/chara/Work/songlass-player-nav-performance-2026-10-19/`.
APK finale: `/home/chara/Work/Songlass-exports/Songlass-2026-10-19-player-navbar-optimized.apk`.
