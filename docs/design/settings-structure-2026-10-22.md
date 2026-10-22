# Struttura delle Impostazioni — 22 ottobre 2026

Riorganizzazione ispirata alle categorie di Poweramp (`references/poweramp/study-2026-10-20/31–68`),
con il linguaggio di ciascuno stile invariato (Liquid come Impostazioni iOS, Material come Android 16, Miuix come HyperOS).
Criterio dell'utente: nessuno spazio vuoto o inutile, quindi pagine accorpate e controlli compatti.

| Sezione | Voci |
|---|---|
| Personalizzazione | **Aspetto** (stile, tema, copertina, icona, accessibilità) · Personalizza Home |
| Audio | **Suono** (equalizzatore, timer, normalizzazione, dissolvenze, interruzioni) · Equalizzatore (accesso diretto) |
| La tua musica | **Riproduzione** (cuffie e Bluetooth, brani lunghi, fonti dei testi online) · Coda e shuffle · Libreria (con «Scansiona di nuovo») |
| App | Backup e ripristino · Informazioni |

Opzioni nuove (tutte con test, ricerca IT/EN, backup nelle chiavi `settings.*`, ripristino per pagina):

- `settings.handle_audio_focus` (predefinito acceso): spento, la musica suona sopra chiamate e altre app. Applicato a tutte le voci del player, anche al secondo player del crossfade.
- `settings.pause_on_disconnect` (acceso): `setHandleAudioBecomingNoisy` di ExoPlayer.
- `settings.headset_multi_press` (acceso): spento, ogni pressione del tasto fa play/pausa subito.
- `settings.lrclib_enabled` (acceso): LRCLIB può essere spento come AMLL; la cache dei testi distingue la configurazione.

La ricerca ora registra la posizione di ogni controllo mentre la pagina viene costruita (`SettingsItems.mark`),
al posto della tabella di indici scritta a mano.

Non verificato: comportamento audio reale con chiamate/navigatore, tasti di cuffie fisiche e Bluetooth,
TalkBack, altri due stili in chiaro/scuro (provato solo Material scuro sul telefono). Nessuna dipendenza aggiunta.
