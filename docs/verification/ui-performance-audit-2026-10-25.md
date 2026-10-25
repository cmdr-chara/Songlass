# Audit UI e prestazioni — 25 ottobre 2026

## Chiusura dell’audit — 25 ottobre 2026

La matrice estesa è stata fermata per contenere i tempi dopo il riscontro dell’utente. Le modifiche implementate e le prove residue restano distinte.

- Rivisti i sei profili normali e le sei ricatture dei pannelli/contrasti. Miuix conserva il grigio dell’app, RGB 16/16/17; Material rende scorrevole la riga azioni con Importa M3U.
- **Verifica finale mirata superata:** titolo Miuix compatto centrato, ritorno al titolo grande e ricerca con focus/IME al 150%, in chiaro/scuro; apertura M3U Material e dettagli sintetici leggibili nei due aspetti. Nessuna importazione o ripristino confermati.
- Gate Android debug/release e shared iOS Arm64 riuscito; lint 0 errori / 18 avvisi. Debug finale `307b7cc…` installato e avviato su `emulator-5556`; release `137300…` firmata Debug solo per QA. Artefatti ispezionati, cinque fingerprint grafici e Playback identici alla base.
- Preferenze originali ripristinate con verifica esatta dei byte prima dell’avvio; font 1.0, locale originale `[]`, IME 0 e display originale verificati. MainActivity lasciata visibile. Commit locali noreply, nessun push.
- **Aperti:** completamento font150 (136/138 acquisizioni; alias Welcome/alcuni footer e review Material scuro incompleti), Square e confronto release accoppiato. Il driver Square usava una descrizione assente della maniglia; staging diretto Coda/Testi da rivalutare col percorso reale Artwork → tab. Nessuna certificazione Square o FPS. Hardware audio, TalkBack e runtime iOS restano aperti.


**Implementazione conclusa; QA estesa interrotta con limiti dichiarati.** Questa nota registra implementazione, misure e limiti; non certifica una release. L’indice privato dell’audit è `Work/songlass-full-ui-perf-2026-10-24/CURRENT.md`. I nomi dei report sotto indicano evidenze locali, non artefatti da pubblicare integralmente.

## Interfaccia e copertura

La matrice normale è stata acquisita e rivista per Liquid, Material e Miuix, ciascuno chiaro/scuro. Le review `review-gray-final-*.json` identificano le PNG realmente osservate con path e SHA; una voce acquisita nel manifest non basta a dichiararla rivista. Immagini duplicate non aggiungono stati. Casi non raggiunti, errori della ricetta e N/A con precondizioni esplicite restano separati dai difetti dell’app.

Le immagini normali appartengono principalmente al candidato grigio `51d6bdacd65d093c4cb5d0d3a953232577d82b1e62634b3b59bd54970e93558f`. Alcune voci SAF Miuix chiaro erano precedenti e sono escluse dalla freschezza del candidato. **Non è tutto PASS**: le review hanno confermato pannelli locali Liquid/Material sotto miniplayer/navbar e contrasti insufficienti in campi Miuix scuri, label Liquid chiare e righe selezionate della condivisione testi. Queste immagini precedono le ricatture correttive documentate nella chiusura sopra. Per esempio la riga selezionata Material scura misurava circa 1,25:1 nel PNG originale, mentre la card di anteprima era leggibile.

Le pagine lunghe mostrano i footer nei frame finali: non si dichiara un controllo tagliato solo perché passa sotto il chrome durante lo scroll. Restano limiti circoscritti: alcuni editor mostrano soltanto la toolbar IME flottante; AutoEQ dettaglio può mostrare il download anziché il profilo caricato; gli alias di route non provano il corpo lista/anteprima se il frame mostra un’altra pagina. Le review registrano questi casi senza promuoverli automaticamente.

Le impostazioni Miuix seguono la struttura dei riferimenti HyperOS dell’utente con componenti nativi e glifi originali: canvas grigio RGB 16/16/17 coerente con Riproduzione, gruppi arrotondati, inset root 12 dp, titolo grande/compatto adattivo e Back delle sottopagine conservato. La ricerca resta a minimo 52 dp per i vincoli nativi 45 dp e target Cancella 48 dp; nessuna altezza forzata a 44 dp. Il wrapper `SettingsRootChrome(enabled, …)` resta composto quando cambia ricerca/pannello.

Le spiegazioni superflue EN/IT di statistiche, cuffie e libreria sono state abbreviate senza togliere unità, limiti, permessi ed errori. Statistiche usa righe a larghezza piena per espandere/ridurre e una riga con valore attivo che apre la regola di conteggio. Header di categoria con Back in linea e logo di benvenuto centrato sono stati corretti. Backup iniziale usa un pannello nativo compatto sopra Impostazioni inattive; stato, scope e launcher rimangono nella route Backup. Lavoro, errori, anteprima e conferma tornano alla pagina completa, con Back assorbito durante il lavoro. Il chooser SAF può legittimamente provocare questo passaggio; nessun Save/Restore reale è autorizzato dalla QA.

## Correttezza di composizione e pannelli

Il player vuoto è stato ricondotto a una lettura condizionale di CompositionLocal in App: il getter è ora letto sempre prima dell’espressione nullable. Tre cicli reali Main di apertura/chiusura sono passati (`player-statusbar-fixed-native`); la prova precede l’ultimo ritocco al booleano di origine Back. Non si attribuisce automaticamente quel risultato al candidato finale. Il sorgente player e gli shader verificati restano identici alla base: nessuna riduzione di artwork, blur, rifrazione o qualità per far passare le misure.

Liquid e Material portano i pannelli locali in `SheetWindowHost`, sopra il chrome dell’app; Miuix mantiene il proprio overlay nativo. Transizione e scroll rimangono nei proprietari per conservare entrata/uscita; il Back di finestra inoltra al livello annidato, con callback protetti durante l’uscita. Il focus dei campi resta nel loro ciclo di composizione. Android usa finestra piena senza dim o animazione aggiuntiva, preservando scrim e motion Compose; gli aggiornamenti WindowManager sono condizionati agli attributi effettivi. Le prove native circoscritte di posizione, Back, focus e IME sono registrate nei report modali e nelle ricatture; non equivalgono alla verifica di tutti i flussi.

## Statistiche: misura host

`ListeningStats.compare` aggrega direttamente i riepiloghi necessari. La conferma `stats-benchmark/results/confirm-small-20261024T153544457725Z/REPORT.md` usa 50.000 eventi datati sintetici, due fork JVM per cella, 80 coppie di warmup alternate e 20 coppie misurate, tre operazioni per campione. Tutti gli otto fork superano 84 confronti differenziali esatti e l’uguaglianza del carico rappresentativo.

| Brani / distribuzione | CPU p50 baseline → candidato (ms) | Allocazioni p50 baseline → candidato (byte, arrotondati) |
| --- | --- | --- |
| 609 / uniforme | 1,936 → 1,545 | 1.945.720 → 1.626.580 |
| 609 / sbilanciata | 2,268 → 2,017 | 1.779.510 → 1.601.900 |
| 1000 / uniforme | 2,032 → 1,691 | 1.982.860 → 1.656.740 |
| 1000 / sbilanciata | 1,610 → 0,961 | 2.359.290 → 1.657.390 |

La CPU mediana migliora in entrambi i fork di tutte le quattro celle; le allocazioni calano in ogni coppia misurata. Campioni più lenti e GC sono conservati, senza esclusioni. Il rumore e singole coppie peggiori restano visibili nel report: non è una garanzia universale di CPU, né la fixture sintetica da 609 brani è la cronologia reale dell’utente. Nessuna inferenza su frame rate Android.

## Navigazione: costo degli scope

`nav-comparison.json` confronta tre esecuzioni dello stesso protocollo di 20 cambi tab Material. La mediana delle chiamate allo scope item passa **520 → 40**; la mediana del self time totale degli scope navbar passa **102,755 → 44,717 ms**. Sono chiamate e tempo aggregato degli scope nel protocollo, **non FPS**, latenza del tocco o prestazioni release sul telefono. La qualità grafica rimane invariata.

Il confronto release definitivo resta PENDING: baseline e candidato devono essere accoppiati nello stesso ambiente, con protocollo invariato, tre cicli caldi e tre run da 20 cambi per stile. Le misure precedenti non sono intercambiabili con quelle di oggi mentre altri emulatori o build competono per le risorse. Nessun risultato del nuovo confronto viene anticipato.

## Compilato, installato e verificato

| Livello | Evidenza disponibile e limite |
| --- | --- |
| Test Android precedenti | 1057 core + 36 designsystem, nessun fallimento/skip nel gate precedente. I task UP-TO-DATE successivi non sono una nuova esecuzione. |
| Gate grigio precedente | `hyperos-final-gates.log`: debug/release, lint 0 errori / 18 avvisi e shared iOS Arm64 riusciti; una safe call Kotlin non necessaria segnalata. |
| Host finestra | `modal-window-build.log`: debug e shared iOS Arm64 compilati. `modal-final-debug-build.log`: debug riuscito. Non è runtime iOS. |
| Debug più recente | SHA-256 `307b7cc72d651b7a32594018347c50c354f65528d50d4186cfd38f0a53b9ede9`, compilato e installato nell’emulatore dedicato secondo il coordinatore; hash del file ricontrollato. Installazione non prova tutti i flussi. |
| Gate integrato finale | `modal-final-gates.log` successivamente passato; anche gate header 41307 passato. Vedi aggiornamento di chiusura sopra. |
| Prove native circoscritte | Ricerca Miuix con due caratteri/focus e tastiera, apertura della regola conteggio e annullamenti chooser Backup osservati prima dell’ultimo host. Liquid ricerca/conteggio osservati; sequenza Backup interrotta da crash grafico QEMU, da ripetere. Nessun crash dell’app dimostrato da questo evento host. |
| Audio e hardware | Nessuna nuova prova d’ascolto; Bluetooth, USB/DAC e Android Auto fisici restano aperti. |

## Verifiche residue non completate nell’audit interrotto

- Ricatture dei fix modali e dei contrasti, inclusi Back annidato, focus, IME e azioni Backup senza disporre il proprietario dello stato.
- Font 150% nelle 23 famiglie e Square nelle sette famiglie per ciascuno dei sei profili; titolo compatto Miuix quando il contenuto scorre realmente, senza spazio fittizio.
- Controlli nativi restanti, sequenza Mostra tutto/Mostra meno con il controllo riportato in vista e gate integrato finale.
- Confronto release accoppiato e verifica dell’assenza di lavoro concorrente che alteri la misura.
- Ripristino e verifica finale dei byte originali delle preferenze e delle impostazioni font, locale, display e tastiera.
- TalkBack, runtime iOS e prove su hardware audio reale.

Nessuna nuova dipendenza, push o riduzione della qualità grafica. Nel repository restano solo sintesi tecniche: niente APK, preferenze private, cache/backup, immagini della libreria utente o screenshot originali contenenti dati di connettività. SAF usa esclusivamente documenti sintetici autorizzati; le evidenze private restano nell’indice locale.
