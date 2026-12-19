# Archivio tecnico di Songlass

Gli estratti raccolgono 36 documenti di progettazione, ricerca e verifica del 19–27 ottobre 2026
conservati in `71268b7`. Le date identificano la versione descritta in ciascuna sezione.
Per le funzioni attuali e le prove ancora aperte consulta la [roadmap](../../ROADMAP.md).

| Ambito | Contenuti |
|---|---|
| [Audio e riproduzione](audio.md) | Percorso PCM, effetti, interruzioni, Bluetooth, ReplayGain, equalizzatore, coda temporanea, segnalibri, ripresa per raccolta e valutazioni |
| [Libreria e dati](library.md) | Identità dei brani, M3U, ripristino, scritture interrotte, tag, testi, copertine e Last.fm |
| [Interfaccia](interface.md) | Liquid, Material e Miuix, dimensione del testo, navigazione, misure sul telefono e cache delle copertine |
| [Studio e integrazione](poweramp.md) | Confronto con 92 schermate di Poweramp, funzioni aggiunte dopo il confronto e verifiche di ottobre |

## Versioni di riferimento

Il 27 ottobre `8cde506` ha unito le modifiche grafiche di `576b14c` alle funzioni di
`c3b4064`. La build ottimizzata `ec0a81b` è stata installata e avviata sul POCO.
La revisione `e839356` nella cronologia di `main` contiene gli stessi sorgenti Kotlin e Swift
dei moduli dell'app. In seguito sono cambiati alcuni comportamenti.

- In ottobre la ricerca online delle copertine richiedeva l'attivazione. In `e7beb8f` è attiva
  per impostazione predefinita, con download limitato alle reti senza costi a consumo.
- Le stelle del player sono visibili nella versione di ottobre. In `e7beb8f` la preferenza
  iniziale le nasconde. Se l'utente ha già scelto se mostrarle, la sua scelta ha precedenza.
- La migrazione a miuix-blur di `8ba79b6` corrisponde a `13699f7` nei sorgenti Kotlin e Swift.
  Il ridisegno delle tre barre in `eb33df4` è successivo.

## Test del player

I 22 scenari JVM del 21 ottobre sono ora [test di shared](../../../shared/src/commonTest/kotlin/dev/cmdrchara/songlass/ui/PlayerDiscoveryTest.kt).
Si eseguono con `./gradlew :shared:testAndroidHostTest` usando due brani sintetici e uno store in memoria.

- Dieci casi verificano creazione e rinomina delle playlist, annullamento, sostituzione della
  richiesta e invalidazione durante un ripristino riuscito o fallito.
- Tre verificano il salvataggio della coda, inclusi duplicati, sostituzione di un file e perdita
  dell'accesso alla libreria prima della conferma.
- Nove verificano il ritorno da AutoEQ, ReplayGain e crossfade al player, anche dopo il cambio
  di scheda, la rimozione di un album o lo svuotamento della coda.

## Varianti della barra

Lo [shader AGSL di ottobre](navigation.agsl) è il programma `NavigationGlassProgram` di
`71268b7`. Per riprodurre il materiale occorre passare a `backdrop` lo sfondo già sfocato
(6,5 dp alla regolazione normale del 27 ottobre, campionamento CLAMP).
La versione del 22 ottobre usava un raggio diverso. Il programma resta qui come riferimento
per il confronto visivo.

| Uniform | Valore |
|---|---|
| `pill`, `search`, `pillLens`, `searchLens` | Centro x e y, metà della parte rettilinea e raggio, in pixel. Per un cerchio la parte rettilinea è zero. |
| `lensOpacity`, `lensPressure` | Coppie di valori tra 0 e 1, prima la barra e poi la ricerca |
| `px`, `dark` | Pixel per dp e tema scuro (1 oppure 0) |
| `smoothing` | 48 dp convertiti in pixel, moltiplicati per la radice quadrata della progressione di fusione |

La variante di novembre salvata in `81af761` usa invece una lente sopra l'icona da 24 dp,
con etichetta fissa da 11 sp e sfocatura Liquid da 12 dp. In Miuix il dock è alto 64 dp,
con selezione da 56 dp, margini laterali da 28 dp e spostamento elastico fino a 4 dp.
La variante diagnostica `0d8f251` mostra la luminanza amplificata quattro volte in scala di grigi.

Le due misure del 22 ottobre provengono da sessioni debug distinte su emulatore Android API 37.
Il confronto va fatto entro ciascuna riga. I tempi riguardano il 95º percentile.

| Prova | Frame prima e dopo | GPU prima e dopo | Frame lenti prima e dopo |
|---|---|---|---|
| [Superficie unificata](unified-navigation.json) | 117 → 48 ms | 23 → 23 ms | 21/320 → 25/321 |
| [Barra compatta](liquid-compact.json) | 27 → 16 ms | 20 → 14 ms | 6/488 → 7/479 |
