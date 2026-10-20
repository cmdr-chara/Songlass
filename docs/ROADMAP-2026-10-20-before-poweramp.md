# Roadmap di Songlass

Aggiornata il 2026-10-20. Le priorità vengono dalle richieste degli utenti raccolte in
[research/features-2026-10-18.md](research/features-2026-10-18.md) e dalle decisioni in `CLAUDE.md`.
Ogni blocco si chiude con test nel `core`, verifica sull'emulatore e una nota in `CLAUDE.md`.

## Stato attuale

| Area | Stato |
|---|---|
| Progetto Android + iOS (KMP, AGP 9) | ✅ fatto; iOS solo compilato, mai avviato in Xcode |
| Core con test (libreria, coda, casuale/ripeti, cronologia, Home, cartelle, fissati) | ✅ fatto |
| Liquid Glass: Home, Libreria, cartelle, album, artisti, ricerca, In riproduzione, testi, Impostazioni | ✅ fatto |
| Audio reale Android (Media3, notifica, schermata di blocco) | ✅ fatto |
| Audio reale iOS | ❌ libreria demo e player muto |
| Rifinitura (animazioni, accessibilità, prestazioni) | 🟡 navbar misurata sul telefono; copertine/statistiche rifinite; restano QA estesa e dispositivi lenti |
| Material Glass | ✅ fatto (selezionabile in Impostazioni) |
| Miuix | 🟡 implementato; controlli mirati runtime nei tre stili passati, QA completa/accessibilità ancora aperta |

## Prossimi blocchi

### 1. Riproduzione completa ✅ (2026-10-18)
- [x] **Gapless**: la coda del `core` rispecchiata in una playlist ExoPlayer (oggi un brano alla volta).
- [x] **ReplayGain** brano/album dai tag (verificare cosa espone Media3), con impostazione.
- [x] **Timer di spegnimento** e "ferma dopo questo brano".
- [x] **Cursore del volume** in In riproduzione.
- [x] **Crossfade Android** opzionale, spento per default, 2–12 secondi; overlap reale con EQ e ReplayGain per brano. Verificati coda, sessione, pausa/ripresa e interruzione su emulatore; ascolto e uscite fisiche ancora da provare.

### 2. Playlist dell'utente ✅ (2026-10-18)
- [x] Crea, rinomina, aggiungi dal menu del brano, riordina, elimina.
- [x] Import/export **M3U/M3U8**.
- [x] Salvare l'ordinamento delle cartelle.

### 3. Equalizzatore ✅ (2026-10-18, Android)
- [x] EQ grafico a 10 bande con preimpostazioni (`AudioProcessor` di Media3; iOS `AVAudioUnitEQ` nel blocco 4).
- [x] Parametrico: import dei profili AutoEQ (`ParametricEQ.txt`) per le cuffie.
- [x] Catalogo AutoEQ integrato: ricerca offline di 6.033 modelli consigliati, download del profilo su richiesta, anteprima, cache e associazione opzionale all’uscita. Indice da revisione fissata, licenza MIT inclusa; nessuna misura grezza o immagine distribuita.

### 4. iOS reale (serve un Mac con Xcode 26.4)
- [ ] Prima esecuzione e verifica di tutto ciò che è condiviso (hook UIKit, barre di sistema).
- [ ] Import da File/iCloud Drive (selettore documenti, cartella condivisa), lettura dei tag.
- [ ] Riproduzione con AVFoundation, Now Playing e comandi remoti.

### 5. Integrazioni Android (2026-10-18)
- [x] Android Auto (`MediaLibraryService`), ricerca e "riproduci …" a voce.
- [x] Widget (RemoteViews, due stili) — piccolo/largo, chiaro/scuro e controlli verificati su emulatore.
- [x] Gesti del tasto delle cuffie; [x] ripresa al ricollegamento (da verificare su telefono e auto reali).

### 6. Libreria avanzata ✅ (2026-10-18)
- [x] Più artisti per brano (separatori conservativi, tag ARTISTS, indice/ricerca/menu).
- [x] Escludere cartelle e file brevi (albero espandibile, durata minima, vista condivisa e reversibile).
- [x] Statistiche tipo "Replay": cronologia con date, periodi e classifiche, grafico interattivo nei tre stili, confronto col periodo precedente e classifiche espandibili.
- [x] "In questo giorno": date complete dei tag e ascolti nello stesso giorno degli anni precedenti. Il solo anno non inventa un anniversario.

### 7. Identità e pubblicazione
- [ ] Verifica del nome (EUIPO, WIPO, Play Store, App Store, dominio, package).
- [x] Identità originale e varianti icona chiara/scura/a tema (Android + asset catalog iOS).
- [x] Informazioni su Songlass e descrizione dell’uso dei dati nelle impostazioni.
- [ ] Privacy policy (AMLL TTML Database e LRCLIB per i testi; GitHub per i profili AutoEQ richiesti), schede degli store, build di release firmata.

### 8. Miuix
- [x] Terzo stile con `miuix-ui:0.9.4` ufficiale, stabile e Apache-2.0, autorizzato dall’utente.
- [x] Componenti, card, navigazione, player, widget e preferenza persistente, in chiaro/scuro.
- [x] Pannelli, host, intestazioni, tipografia e selettori ufficiali; superfici Miuix indipendenti da Liquid.
- [x] Vetro con modulo ufficiale `miuix-blur:0.9.4`, autorizzato: barra, mini player e bolla con blur/riflessi Miuix, superficie opaca con Riduci trasparenza.
- [x] Cerca rifinita con InputField e filtri ufficiali Miuix: inset e selezione coerenti,
  etichette adattive e bersagli da 48 dp. Chiaro/scuro e italiano al 150% verificati
  sull'emulatore. [Dettagli e limiti](verification/miuix-search-2026-10-20.md).
- [ ] QA runtime/accessibilità completa. Passati controlli mirati di navigazione e nuove schermate Home/backup nei tre stili, chiaro/scuro; questo non chiude la verifica di tutta l’app.

Guida identità: [design/identity.md](design/identity.md).
Stato compilazione e verifiche: [verification/identity-miuix-2026-10-19.md](verification/identity-miuix-2026-10-19.md).

L'ordine dal blocco 4 in poi è flessibile: senza un Mac a disposizione, anticipare i blocchi 5 e 6.


### 9. Personalizzazione audio, playlist intelligenti, editor (2026-10-19)
- [x] **EQ per uscita Android**: salva curva, correzione cuffie e stato acceso/spento per
  uscita; richiamo automatico opzionale, suono manuale conservato come fallback.
  Verificati logica/persistenza e altoparlante dell’emulatore; Bluetooth/auto da provare reali.
- [x] **Playlist intelligenti**: regole AND per preferiti, ascolti, aggiunta recente, artista
  e cartella/sottocartelle; ordine, limite, anteprima conteggio, modifica, eliminazione,
  export M3U e integrazione browse/ripresa/ricerca vocale per nome in Android Auto.
- [x] **Editor tag e copertine Android**: TagLib 1.0.6 autorizzata e integrata, campi e
  cover JPEG/PNG, consenso MediaStore, copia verificata prima del commit, rollback e
  recupero delle interruzioni; refresh di libreria, coda e immagini. Round trip verificati
  su FLAC, MP3, M4A, Ogg Vorbis, Opus e WAV, con audio identico. iOS reale rimandato.


### 10. Backup e Home personalizzabile (2026-10-19)
- [x] **Backup manuale Android** di preferiti, fissati, playlist, cronologia, impostazioni,
  Home, profili EQ e testi importati, senza audio e cache dei download. File `.songlass`
  validato prima del ripristino, anteprima, conferma e riconciliazione conservativa dei brani.
  Limite 16 MiB; i testi troppo voluminosi possono essere esclusi con avviso.
- [x] **Personalizzazione Home**: mostra/nascondi e riordina otto sezioni, scegli fino a sei
  scorciatoie ad album, artisti, cartelle e preferiti; ricerca, rimozione e ripristino predefiniti.
  Incluse le scorciatoie a playlist personali e intelligenti, con nomi/copertine aggiornati.
- [ ] Selettori file e riproduzione reali iOS: rimangono nel blocco 4.

Verifiche, formato del backup e limiti: [verification/features-audio-backup-home-2026-10-19.md](verification/features-audio-backup-home-2026-10-19.md).


### 11. Karaoke e condivisione testi (2026-10-19)
- [x] **Tempi di parola Enhanced LRC** conservati da import/tag/fonti esistenti: highlight
  sui tempi originali, seek/pausa e fallback per riga; nessun provider nuovo.
- [x] **Condivisione Android** di estratti fino a quattro righe/240 caratteri Unicode,
  selezione e anteprima a tutto schermo, PNG 1080×1350 e pannello nativo.
- [x] **Tre linguaggi visivi**: lettura e selezione con token Liquid/Material/Miuix;
  card con copertina, colori e tipografia, in chiaro e scuro.
- [x] **Importazione TTML/XML Android**: righe e parole/sillabe con tempi originali,
  UTF-8/UTF-16, persistenza e card esistenti nei tre stili; nessuna dipendenza nuova.
  Supporto al sottoinsieme musicale documentato, non al rendering TTML completo.
  Verifiche e limiti: [verification/ttml-import-2026-10-20.md](verification/ttml-import-2026-10-20.md).
- [x] **AMLL TTML Database Android** su richiesta, con tempi di parola originali, matching
  conservativo, cache privata e fallback LRCLIB; precedenza di import/tag preservata.
  Attivo per default, disattivabile in Impostazioni → Testi senza disabilitare LRCLIB.
  Dialetto TTML interno con tempi assoluti e secondi senza suffisso riconosciuto esplicitamente.
  Verifiche e limiti: [verification/word-lyrics-providers-2026-10-20.md](verification/word-lyrics-providers-2026-10-20.md).
- [ ] Ulteriori provider/estensioni TTML (inclusi vecchi documenti con namespace azzerati) e
  contenitore `lyricsfile` di LRCLIB; nessun supporto universale ai tempi di parola dichiarato.
- [ ] Condivisione nativa e lettura dei tag su iOS reale (blocco 4).

Nota di verifica: [verification/karaoke-sharing-2026-10-19.md](verification/karaoke-sharing-2026-10-19.md).


### 12. Playlist in Home e regole avanzate (2026-10-19)
- [x] **Scorciatoie alle playlist personali e intelligenti**: selettore, ricerca, filtri,
  ordine, copertine e apertura del dettaglio; aggiornamento live e playlist vuote gestite.
  Panoramica, selettore ricercabile e riordino sezioni separati.
- [x] **Regole avanzate**: genere, intervalli inclusivi di anno e durata, tutte/almeno una
  condizione ed esclusioni permanenti di artista/cartella/genere; conteggio e modifica.
  Editor a condizioni aggiungibili con risultato/Salva sempre visibili.
- [x] **Compatibilità**: formati precedenti conservati in lettura, v2 soltanto quando serve,
  riferimenti Home e regole avanzate inclusi nel backup esistente.

Verifiche e limiti: [verification/playlist-shortcuts-rules-2026-10-19.md](verification/playlist-shortcuts-rules-2026-10-19.md).


### 13. Rifinitura e prestazioni (2026-10-19/20)
- [x] **Navbar sul telefono reale**: SpringFollower per il trascinamento, scope delle
  etichette e filtri statici separati; nessun taglio agli effetti. Profilata Liquid/Miuix,
  con limite GPU Liquid a 120 Hz ancora documentato. Usare la release per la fluidità.
  [Verifica e limiti](verification/navbar-phone-performance-2026-10-19.md).
- [x] **Copertine senza lampeggio**: cache sincrona, riserva dell’album, prefetch e cache
  separate per miniature/copertine; verifica sull’emulatore nei tre stili.
  [Verifica e limiti](verification/artwork-placeholder-flash-2026-10-20.md).
- [x] **Cattura del ponte Liquid**: superficie intermedia ridotta del 33% con cattura
  fissa e qualità invariata; riuso del blur conservato. Tempi dei frame inconclusivi,
  limite dei 120 Hz sul telefono ancora aperto.
  [Verifica e limiti](verification/navbar-capture-2026-10-20.md).
- [x] **Analisi colori condivisa**: stessi campioni e palette per player/pagina/scrim,
  nessun taglio a immagini o effetti. Sul percorso CPU isolato in debug: prima analisi
  −52% tempo e −74% allocazioni temporanee; fluidità del telefono da verificare.
  [Verifica e limiti](verification/performance-artwork-colors-2026-10-20.md).
- [x] **Ricerca e refresh condivisi**: campi normalizzati per snapshot, indicizzazione
  in background e deduplica dei refresh. Stessi risultati e ordinamento; confronto
  CPU debug su 609/10.000 brani, senza modifiche a UI/audio. Nessuna misura FPS.
  [Verifica e limiti](verification/search-library-performance-2026-10-20.md).
- [x] **Statistiche rifinite**: riepiloghi dei tre look, confronto con periodo precedente
  registrato, intervalli sconosciuti espliciti e classifiche espandibili.
  [Verifica e limiti](verification/stats-2026-10-20.md).
- [ ] Confermare le copertine sul telefono, Material su hardware reale e QA/accessibilità
  estesa; questi interventi non chiudono automaticamente i blocchi 4, 7 o 8.
