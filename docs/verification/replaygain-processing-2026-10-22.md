# ReplayGain: preamplificazione e limitatore — 22 ottobre 2026

## Perimetro e compatibilità

Incremento 2, base `a6cf141`. Implementazione Android e dominio condiviso, nessuna nuova
dipendenza e nessuna pubblicazione. Default precedenti conservati: l'elaborazione avanzata
richiede un'attivazione esplicita e una modalità ReplayGain Brano o Album. Da spenta usa
ancora la precedente attenuazione nel volume Media3, con lo stesso limite dei guadagni positivi.
Non si abilita un aumento di volume soltanto installando l'aggiornamento.

Quando attiva:

- Due preamplificazioni indipendenti, con e senza tag, da −20 a +20 dB a passi di 1 dB.
- Guadagni RG positivi applicati nel PCM; i tag album/brano fanno fallback reciproco.
  Il ramo senza tag usa soltanto il relativo preamplificatore. Metadati estremi non possono
  richiedere un guadagno statico oltre +40 dB.
- Limitatore configurabile: il picco del file, se noto, può ridurre il guadagno statico;
  dopo l'EQ un limitatore dei picchi dei campioni mantiene i canali collegati.
  Attacco immediato, rilascio esponenziale di 50 ms; stato mantenuto fra buffer e azzerato al flush.
- Nessun lookahead né garanzia true peak/inter-sample. Spegnendolo sono possibili saturazioni
  alla conversione PCM; la UI lo spiega. Nessuna equivalenza acustica con Poweramp dichiarata.

`ReplayGainPlan` e `ReplayGainDsp` stanno in core. `EqualizerProcessor` applica il piano su
PCM signed16/float32 dopo i filtri e prima della conversione, su ciascuna voce del crossfade.
Il volume Media3 conserva soltanto volume utente e inviluppi, evitando una doppia applicazione.
Formati non supportati o renderer senza processore mantengono il percorso precedente.
La scheda Audio pubblica il guadagno statico osservato dopo un buffer, prima della limitazione
dinamica; non presenta come misura la riduzione istantanea del limitatore.

## Impostazioni, tre stili e backup

| Opzione | SettingsTarget | Area | Chiave |
|---|---|---|---|
| Attivazione avanzata | ReplayGainProcessing | Sound | settings.replay_gain_processing |
| Preamplificazione con tag | ReplayGainPreamp | Sound | settings.replay_gain_preamp_db |
| Preamplificazione senza tag | ReplayGainMissingPreamp | Sound | settings.replay_gain_missing_preamp_db |
| Limitatore | ReplayGainLimiter | Sound | settings.replay_gain_limiter |

Ricerca con titoli/sinonimi IT/EN, ancore, valori correnti e filtro per capacità della piattaforma.
Le chiavi rientrano nel backup v1; reset Suono le rimuove, altri reset le conservano.
Backup precedenti ripristinano elaborazione spenta, preamp 0/0 e limitatore configurato acceso
ma inattivo fino all'opt-in. I valori uguali sono accorpati per evitare scritture a ogni pixel.

Le schermate riusano primitive GlassLook esistenti: gruppi, switch, slider e pulsanti propri
dei tre stili. Nessun ramo sullo stile nelle schermate. Passi ±1 dB accessibili anche senza
trascinamento, descrizione dello stato in dB. In Miuix i dettagli lunghi sono fuori dalle
righe native per evitare il troncamento del sottotitolo a tre righe.

## Compilato e testato automaticamente

Gate finale passato sul candidato senza diagnostica temporanea:

```bash
./gradlew --offline -q :core:testAndroidHostTest :designsystem:testAndroidHostTest :androidApp:assembleDebug :androidApp:lintDebug :shared:compileKotlinIosArm64
```

- 962 test core / 121 suite e 36 design system / 4 suite, zero failures/errors/skipped.
- 18 test nuovi: 12 per piano/DSP/limitatore e 6 per preferenze/ricerca/reset/backup.
- Lint: zero errori, 18 warning. APK debug e shared iOS Arm64 compilati.
- Gate offline incrementale, non build pulita o release. Log `/tmp/songlass-replaygain-gate.log`.

APK: `androidApp/build/outputs/apk/debug/androidApp-debug.apk`.
SHA-256 finale: `511384da8ef713c521ec5a5f0837c2a447cea86fb1110bef3ff6e152dd1c4ece`.

## Provato sul POCO

Dispositivo `YD6DZDFA7DEAFQTG`, Android 16; aggiornamento `install -r` riuscito, dati conservati.
Due probe ripetuti sullo stesso APK finale, PID 1008:

- `PASS audio-replaygain` alle 16:22:27: buffer PCM reali 16 bit e float nel processore Android;
  rapporto stereo preservato sotto limitazione, rilascio tra buffer, reset al flush,
  attenuazione e stato osservato soltanto dopo elaborazione.
- Riproduzione WAV sintetico a volume player 0,05: boost PCM con file senza tag, modifica
  indipendente del suo preamp, volume Media3 senza secondo guadagno, entrambe le voci
  dell'overlap elaborate e ritorno al percorso legacy. Per il solo test di hand-off legacy
  viene iniettato un tag in memoria; non è una nuova prova di lettura di tag dai file.
- `PASS audio-transport` alle 16:22:36: regressione completa della funzione 1, comprese
  cancellazioni, Stop/sessione, focus transitorio e due voci.
- File e grafici di prova isolati dalla libreria e dalle preferenze dell'utente.
  Log `/tmp/songlass-replaygain-final-native.log`.

UI italiana scura osservata in Liquid, Material e Miuix; incremento di 1 dB salvato nella
chiave delle preferenze. L'utente ha confermato il cambio di stato dello switch sul telefono:
la traccia temporanea ha registrato richieste e stato successivo true/false coerenti.
I tocchi ADB su alcuni controlli e sul pulsante Impostazioni esistente non venivano ricevuti;
nessuna causa di quell'inaffidabilità di input è stata isolata. Non è stato corretto un
difetto inesistente nello switch. La diagnostica temporanea è stata rimossa dal sorgente
e dall'APK finale. Le tre catture UI precedono la rifinitura dei sottotitoli.

Preferenze temporanee ReplayGain rimosse dopo la prova, applicazione riavviata e stile
riportato a Liquid. Per evitare i tocchi inaffidabili, ripristino mirato del solo file
`/data/user/0/dev.cmdrchara.songlass/shared_prefs/songlass.xml` ad app ferma: copia integrale,
assenza del .bak verificata, rimozione delle sole quattro chiavi nuove e identità di tutti
gli altri byte verificata. Copia privata in `/tmp/songlass-rg-prefs-before-cleanup.xml`;
nessuna preferenza di libreria, storia o playlist sovrascritta.

## Limiti

Nessun ascolto umano o misura di distorsione, true peak, consumi/CPU o qualità percepita.
Matrice chiaro/scuro, caratteri grandi, TalkBack e tutte le interazioni per ciascuno stile
non completate. Il risultato automatico sui campioni non è una certificazione dell'uscita
fisica del telefono. iOS resta una demo muta; nuova elaborazione non operativa su iPhone.
