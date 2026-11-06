# Roadmap di Songlass

## Implementato

- Libreria locale, cartelle, preferiti, valutazioni, playlist utente e intelligenti.
- Confronto dei possibili duplicati per metadati e durata, senza eliminazioni automatiche.
- Riproduzione con coda, gapless, crossfade, ReplayGain e controlli audio.
- Loop A–B nel player, con punti temporanei e disattivazione al cambio brano.
- Equalizzatore grafico, editor di profili parametrici, profili di uscita, AutoEQ e gestione cuffie.
- Filtri passa-basso, passa-alto, passa-banda, notch e passa-tutto; spettro e forma d'onda dal PCM reale.
- Modalità PCM Hi-Res e richiesta USB bit-perfect su Android compatibili, con stati e limiti espliciti.
- Chromecast per file locali nella stessa rete e modifica dei tag in blocco con revisione per file. [Guida](AUDIO_CAST_AND_TOOLS.md).
- Importazione CUE UTF-8 con tracce virtuali e confini di riproduzione su Android.
- Testi sincronizzati, importazione, correzione dei tempi e dimensione di lettura.
- Copertine locali e recupero online configurabile; Last.fm facoltativo.
- Tre stili, finitura Liquid Metal, accessibilità e impostazioni ricercabili.
- Backup, ripristino, editor di tag, widget e Android Auto.
- Sessione multimediale Android e integrazione Xiaomi compatibile con le capacità del dispositivo.
- Libreria Music, AVFoundation e Now Playing su iOS.

## Prima di una release Android

- Configurare una chiave di distribuzione e completare la verifica dell'APK finale.
- Verificare fluidità, consumi e interruzioni audio su dispositivi fisici.
- Completare TalkBack, RTL, testo grande e la matrice chiaro/scuro dei tre stili.
- Provare Android Auto, cuffie Bluetooth e DAC su hardware.
- Verificare i profili USB bit-perfect e l'integrità digitale su telefono/DAC compatibili; provare Cast su ricevitori reali, anche a schermo spento e durante modifiche della coda.
- Rivedere privacy, scheda store, marchio e licenze delle dipendenze.

## Verifiche Apple

- Compilare l'app completa con Xcode e verificare installazione e comportamento su iPhone.
- Verificare libreria, audio, comandi di sistema, file e backup su dispositivo.
- La compilazione Kotlin condivisa non dimostra il funzionamento su iPhone.
