# Poweramp: studio della UI e delle funzioni

**92 schermate distinte** nella galleria, con originali e XML; **198 catture complessive** conservate includendo passaggi e duplicati.

20 ottobre 2026. Installazione effettuata nell’emulatore `emulator-5554` dalla distribuzione ufficiale. Versione effettivamente aperta: **build-1032-uni, 64 bit, versionCode 1032009**, in prova. Il sito presenta anche una beta 1033: questo studio riguarda la 1032 installata.

Fonte APK: [Poweramp ufficiale](https://powerampapp.com/) e [download stabile](https://powerampapp.com/downloads/Poweramp-v3-build-last-uni.apk). La [guida sul forum ufficiale](https://forum.powerampapp.com/kb/en_us/guides/installing-and-getting-started-with-poweramp-r48/) descrive la distribuzione di prova e l’accesso alla libreria.

## Cosa si vede nell’app

| Area | Funzioni osservate | Dove guardare negli screenshot |
|---|---|---|
| Riproduzione | Cambio categoria oltre a cambio brano, timer, ripetizione, shuffle, rating, testi, informazioni audio, mini player con avanzamento | `16`, `17`, `20`–`29`, `40` |
| Crossfade | Regole separate per avanzamento automatico e cambio manuale; durata normale e breve in ms; fade di pausa/stop e seek; precaricamento gapless e silenzio tra brani | `43-crossfade-settings-*` |
| ReplayGain | Modalità con prevenzione del clipping, sorgente album/brano, preamplificazione distinta con e senza tag RG | `44-replay-gain-rg-*` |
| Focus audio | Ripresa dopo chiamate, avvio e riapertura; attesa del montaggio dell’archivio; ducking e gestione dei cambi di focus | `45-audio-focus-*` |
| Equalizzatore | Modalità grafica e parametrica; bande configurabili; bassi/alti e fattore Q; salvataggio automatico; suggerimenti e importazione AutoEQ | `46-equalizer-*` |
| Controlli audio diretti | Volume, bilanciamento, stereo expand, tempo, bassi/alti e pannello riverbero con preset | `90`–`94` |
| Motore e uscite | Resampler SW/SoX, dither, DVC, uscite distinte per speaker/cavo/Bluetooth/USB/Chromecast, profili per dispositivo e opzioni bit-perfect | `47`–`51` |
| Libreria | Brani, cartelle e gerarchia, album, artisti e artisti dell’album, generi, anni, compositori, playlist, stream, coda, segnalibri e categorie basate sulla cronologia/valutazione | `17`, `20`–`29`, `64` |
| Brani lunghi | Posizione conservata per traccia, soglia di durata, pulsanti ±10 secondi, configurazione anche per singole cartelle/playlist | `64-library-*` |
| Conteggio ascolti | Percentuale minima riprodotta configurabile, invece di un criterio invisibile | `64-library-*` |
| Copertine | Ricerca immagini, qualità e Wi-Fi; precedenza tra immagini scaricate e locali; rapporto d’aspetto; invio alle API multimediali | `63-album-art-*` |
| Aspetto | Skin, tema delle impostazioni, font, sfondo sfocato, gradiente, intensità e saturazione, visualizzazioni | `60`–`62` |
| Cuffie/Bluetooth | Ripresa separata per cavo e BT; pausa su disconnessione/USB; gesti dei tasti; filtro temporaneo dei comandi dopo la connessione | `65-headset-bluetooth-*` |
| Integrazioni | Schermata di blocco, impostazioni Android Auto, compatibilità scrobbler e API per altre app | `66`–`67` |

Le voci sono state lette nella UI, non dedotte dal solo sito. **La presenza di un’opzione non dimostra che funzioni su ogni telefono o DAC.** Non ho misurato qualità audio, bit-perfect reale, consumi o fluidità; l’emulatore non rappresenta una prova di quelle proprietà. Alcune righe indicano esplicitamente un Feature Package: non le considero automaticamente incluse nella licenza base.

## Valutazione della UI

**Cosa funziona bene.** La copertina ha una presenza forte; il player rende accessibili molte operazioni e mostra i dati tecnici del brano. Il mini player conserva l’avanzamento anche nella libreria. Le liste offrono navigazione alfabetica e azioni di gruppo. Nelle impostazioni i valori numerici e le unità sono visibili accanto al controllo: il crossfade non nasconde che si stiano impostando 5000 o 400 ms. Le opzioni più specialistiche sono separate per argomento; la ricerca è presente nella toolbar. La schermata Audio Info descrive la catena, comprese conversioni e formato finale, invece di mostrare solo il formato del file.

**Cosa eviterei di riprendere pari pari.** Nella configurazione osservata il player usa titoli molto pesanti, tanti pulsanti, fondi derivati dalla cover e diverse azioni a pressione prolungata. È ricco, ma alcune funzioni richiedono suggerimenti iniziali per essere scoperte. La navbar usa sole icone. Nel menu del brano l’eliminazione è collocata prima delle azioni ordinarie: in Songlass le darei meno risalto visivo; qui non ne ho provato la conferma. Le pagine avanzate alternano controlli e paragrafi lunghi: utili a chi sa cosa cerca, impegnativi per un uso ordinario. La prima pagina delle impostazioni della prova dedica molto spazio a permessi/licenza. La skin catturata è Dark, con Alternative layout e font Bold selezionati; le impostazioni usano il loro tema Default chiaro. Queste sono osservazioni sulla configurazione catturata, non giudizi su ogni skin disponibile.

## Spunti per Songlass, in ordine di utilità

1. **Controlli precisi con un valore sempre leggibile.** Millisecondi espliciti, modifica numerica comoda, conferma e annullamento. Per il crossfade distinguerei in una sezione avanzata cambio manuale e avanzamento automatico.
2. **Ricerca nelle impostazioni.** Diventa utile con tre stili e molte sottopagine; i risultati dovrebbero portare al controllo esatto.
3. **Audio Info che spiega il percorso effettivo.** File → elaborazione → uscita, con valori reali e conversioni dichiarate. Richiede dati della piattaforma: niente numeri decorativi.
4. **Ripresa per traccia e segnalibri per contenuti lunghi.** Ha un’utilità distinta dalla semplice ripresa dell’ultima sessione.
5. **Opzioni per uscita e gestione Bluetooth più esplicite.** Songlass ha già EQ/AutoEQ e ripresa al ricollegamento: lo spunto è rendere stato, assegnazioni e comportamento comprensibili, evitando controlli duplicati.
6. **Coda temporanea con regole esplicite.** Poweramp permette di scegliere quando iniziarla e se tornare alla raccolta precedente quando finisce: una separazione utile tra ascolto della raccolta e aggiunte temporanee.
7. **Interfaccia ordinaria semplice, dettagli tecnici su richiesta.** Conservare le identità Liquid, Material e Miuix; ridurre il numero di azioni sempre visibili e mantenere etichette nella navigazione.

Crossfade, ReplayGain, EQ/AutoEQ, libreria locale, widget e Android Auto non sono idee nuove da aggiungere indiscriminatamente: Songlass ne ha già implementazioni. L’interesse qui è soprattutto nella precisione dei controlli, nella spiegazione dello stato e nelle opzioni avanzate mirate. USB esclusivo, DVC e resampling dedicato comporterebbero invece lavoro sul motore audio e verifiche su hardware reale: non sono un semplice ritocco grafico.

## Artefatti e limiti

- `gallery.html`: galleria ricercabile; ogni miniatura apre il PNG originale e può mostrare il testo accessibile della schermata.
- `screens.json`: inventario delle schermate distinte incluse nella galleria.
- `overview.png`: confronto visivo sintetico.
- `player-and-skin.png`: player, pannelli audio, skin e menu.
- `metadata.json`: versione installata, provenienza APK e SHA-256.
- PNG originali a **1280 × 2856**, con XML della relativa UI. I fogli riassuntivi sono ridotti; gli originali sono conservati.
- Sono escluse dalla galleria le schermate di navigazione ripetute e alcuni tentativi che mostravano una pagina diversa da quella prevista. `capture-notes.txt` documenta queste esclusioni. Non sono stati cancellati gli originali.
- Scansionata la cartella Music esistente dell’emulatore (609 brani, inclusi file di verifica Songlass). Nessun file musicale modificato, account inserito o acquisto effettuato. Nessun codice Poweramp copiato o decompilato; nessun asset inserito in Songlass.
- Le preferenze Songlass temporanee del precedente controllo in ms risultano ripristinate byte per byte (`/home/chara/Work/songlass-crossfade-ms-2026-10-20/restoration.json`). Questo studio non cambia la UI di Songlass.
