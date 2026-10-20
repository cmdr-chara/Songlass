# Crossfade, backup e Home — 2026-10-19

Implementazione Android integrata nel working tree di `main` su `d828a0d`, conservando
le modifiche preesistenti. Nessuna nuova dipendenza, commit o push in questa verifica.

## Comportamento

- **Crossfade** in Impostazioni → Suono: spento per default, scelte 2/4/6/8/12 s.
  La durata effettiva non supera metà del brano più corto; durata ignota, stesso brano
  e ripeti uno mantengono il gapless. Un fade già iniziato termina con la durata scelta
  all’avvio; modificare l’impostazione influenza il successivo.
- Due decoder ExoPlayer con EQ separati e ReplayGain del rispettivo brano, prima
  che diventi udibile. Gli inviluppi cos²/sin² sommano a uno. Il player secondario viene
  preparato solo con crossfade attivo; spegnerlo non interrompe il brano corrente.
  Nessuna ricodifica né modifica dei file audio.
- Una sessione mantiene lo stesso wrapper passando al decoder attivo. La coda avanza
  una volta all’inizio dell’overlap; pausa/ripresa interessano entrambe le voci.
  Seek, stop e modifica del file chiudono la voce uscente. Stop conserva la coda.
- **Backup** in Impostazioni → Backup e ripristino: preferiti, fissati, playlist normali
  e intelligenti, cronologia, impostazioni, Home, profili EQ, cronologia ricerca e testi
  importati. Esclusi file musicali, coda, cache e chiavi sconosciute; i profili AutoEQ
  applicati sono inclusi, la cache dei download no.
- File UTF-8 `.songlass`, versione 1, massimo 16 MiB. Lunghezze e checksum rilevano
  danni accidentali; il checksum non autentica il mittente. I testi importati possono
  essere omessi per rientrare nel limite, con avviso visibile dopo l’esportazione.
- Import con validazione prima delle scritture, anteprima e seconda conferma. Gli id
  vengono confrontati con la libreria completa: percorso univoco riassocia un id
  cambiato, id uguali richiedono identità coerente, riferimenti assenti conservati,
  corrispondenze ambigue/conflittuali eliminate dai riferimenti e segnalate.
  Una libreria ancora in scansione blocca creazione e ripristino del backup.
- Android applica le chiavi gestite in un commit SharedPreferences e tenta rollback
  su errore. Il fallback generico/iOS è un rollback per chiave: non è una transazione
  durevole e nessun rollback garantisce recupero da un guasto permanente del disco.
  Dopo la scrittura vengono ricaricati i repository; player/processo non sono ricreati.
- **Home** in Impostazioni → Personalizza Home: otto sezioni riordinabili e nascondibili,
  sei scorciatoie manuali ad album/artisti/cartelle/preferiti, ricerca, rimozione e reset.
  Playlist normali/intelligenti non sono ancora candidati del selettore manuale.
  Scelte temporaneamente assenti dalla libreria visibile restano salvate; i valori
  predefiniti rimuovono le chiavi `home.*` e mantengono il feed precedente.

## Evidenze

Comando della suite integrata, passato (`build-2.log`):

```sh
./gradlew :core:testAndroidHostTest :androidApp:assembleDebug :androidApp:lintDebug :shared:compileKotlinIosArm64 --console=plain
```

- 338 test core, 42 suite, zero errori/fallimenti: policy audio, round trip backup,
  corruzione/versioni/limiti, rollback, rimappatura, normalizzazione e persistenza Home.
- Le successive correzioni Android/UI sono compilate e lintate (`build-4.log`): pausa
  esplicita prima di stop/clear e cancellazione dell’anteprima precedente a un nuovo import.
  Build finale `build-5.log`: include anche il blocco dell’esportazione durante la scansione
  e la precisazione nei commenti sul rollback. Nessuna modifica audio dopo i probe nativi.
- Probe debug isolato (`native-probes-final.log`, PID 4888), permesso `android.permission.DUMP`:
  store privato `songlass-feature-probe`, WAV sintetico e istanze di player dedicate.
  PASS commit nativo, import invalido senza mutazioni, rimappatura e ricarica live;
  PASS gapless con un decoder, due decoder realmente in riproduzione durante l’overlap,
  gain limitati, pausa/ripresa, avanzamento singolo, sessione che segue il brano,
  seek che annulla la coda uscente e stop di entrambe le voci mantenendo la coda.
- Il primo probe aveva rilevato `playWhenReady` rimasto acceso dopo stop; corretto e
  ripetuto con esito positivo. Nessun dato reale dell’utente usato per il ripristino.
- Schermate Home personalizzabile e backup acquisite in Liquid, Material e Miuix,
  chiaro/scuro (12 screenshot). Controllati ordine, visibilità e reset persistiti;
  ricerca/aggiunta/rimozione tramite reset di una scorciatoia e scelta crossfade 6 s/Off.
- SAF Android: creato un nuovo file in Downloads, ricevuto il callback di salvataggio,
  riaperto, visualizzata l’anteprima e verificata la seconda conferma annullandola.
  Il ripristino sullo store reale dell’utente non è stato eseguito: lo copre il probe isolato.
- Emulatore lasciato sulla Home, Liquid/scuro, riduzioni movimento/trasparenza spente,
  crossfade Off e nessuna personalizzazione Home. Nessuna interazione col telefono.

Artefatti e log locali: `/home/chara/Work/songlass-features-2026-10-19/`.
La revisione aggiuntiva Sonnet in sola lettura si è fermata al limite settimanale:
non viene conteggiata come review completata. Integrazione, controllo invarianti e
prove native sono stati svolti dall’agente principale dopo la consegna dei tre writer Sonnet.

## Limiti ancora aperti

Ascolto comparativo, latenza/cambi di uscita, focus reale, chiamate, Bluetooth/auto,
prestazioni su hardware lento e TalkBack non verificati qui. La matrice delle nuove
schermate non chiude la QA completa dei tre stili. iOS compila il codice condiviso,
ma picker backup e riproduzione reali restano rimandati; nessuna esecuzione iOS.
