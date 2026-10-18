# Roadmap di Songlass

Aggiornata il 2026-10-18. Le priorità vengono dalle richieste degli utenti raccolte in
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
| Rifinitura (animazioni, accessibilità, prestazioni) | 🟡 a buon punto; manca la prova su un dispositivo lento |
| Material Glass | ✅ fatto (selezionabile in Impostazioni) |
| Miuix | ❌ |

## Prossimi blocchi

### 1. Riproduzione completa ✅ (2026-10-18)
- [x] **Gapless**: la coda del `core` rispecchiata in una playlist ExoPlayer (oggi un brano alla volta).
- [x] **ReplayGain** brano/album dai tag (verificare cosa espone Media3), con impostazione.
- [x] **Timer di spegnimento** e "ferma dopo questo brano".
- [x] **Cursore del volume** in In riproduzione.

### 2. Playlist dell'utente ✅ (2026-10-18)
- [x] Crea, rinomina, aggiungi dal menu del brano, riordina, elimina.
- [x] Import/export **M3U/M3U8**.
- [x] Salvare l'ordinamento delle cartelle.

### 3. Equalizzatore ✅ (2026-10-18, Android)
- [x] EQ grafico a 10 bande con preimpostazioni (`AudioProcessor` di Media3; iOS `AVAudioUnitEQ` nel blocco 4).
- [x] Parametrico: import dei profili AutoEQ (`ParametricEQ.txt`) per le cuffie.
- [ ] Da valutare: database AutoEQ incluso nell'app (licenze delle misure e peso da verificare).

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
- [x] Statistiche tipo "Replay": cronologia con date, periodi e classifiche, grafico interattivo Liquid/Material.
- [x] "In questo giorno": date complete dei tag e ascolti nello stesso giorno degli anni precedenti. Il solo anno non inventa un anniversario.

### 7. Identità e pubblicazione
- [ ] Verifica del nome (EUIPO, WIPO, Play Store, App Store, dominio, package).
- [ ] Icona definitiva e varianti (chiara/scura/a tema).
- [ ] Privacy policy (rete usata solo per LRCLIB), schede degli store, build di release firmata.

### 8. Miuix
- [ ] Terzo stile con `miuix-kmp` (verificare versione e licenza prima di aggiungerlo).

L'ordine dal blocco 4 in poi è flessibile: senza un Mac a disposizione, anticipare i blocchi 5 e 6.
