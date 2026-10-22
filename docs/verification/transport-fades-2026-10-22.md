# Dissolvenze di trasporto — 22 ottobre 2026

## Perimetro e comportamento

Incremento 1 della sequenza richiesta. Base `2e3be9488e266a552020597c6d34620b0d9b771f`;
implementazione Android e dominio condiviso, senza nuove dipendenze e senza push.

- Tre durate indipendenti da 0 a 3000 ms interi; tutte disattivate per default.
- Pausa sfuma prima di fermare i decoder; Riprendi riparte dal guadagno corrente o dal silenzio.
- Stop pubblica subito l'intenzione di arresto, sfuma e poi scarica i decoder; conserva la coda.
- Seek divide la durata in due metà, applica lo spostamento al silenzio e rialza il guadagno
  quando il decoder riprende. Il buffering non consuma la metà di ripresa; timeout di 5 s
  senza un nuovo Play. Se già in pausa o non udibile, il comando resta immediato.
- Il comando successivo annulla quello pendente; caricamento, errore, scrittura del file,
  focus e scollegamento invalidano la rampa. Le interruzioni native restano immediate.
- Il guadagno di trasporto si moltiplica separatamente per volume, ReplayGain e inviluppo
  del crossfade su entrambe le voci. Nessun terzo decoder.

`TransportFader` in core decide guadagni, tempi e azioni una sola volta. Media3 applica i
risultati sul proprio looper. La sessione espone subito Pausa/Stop anche mentre il decoder
sta ancora sfumando. L'editor comune riusa `SettingsPageGroup`, `SettingsLink`,
`SettingsDurationField` e pulsanti dei tre `GlassLook`: Liquid inset, Material tonale,
Miuix nativo. Nessuna condizione sullo stile nelle schermate. Testi IT/EN.

## Impostazioni, ripristino e backup

| Opzione | SettingsTarget | SettingsArea | Chiave |
|---|---|---|---|
| Pausa/ripresa | PauseFadeDuration | Sound | settings.pause_fade_duration_ms |
| Stop | StopFadeDuration | Sound | settings.stop_fade_duration_ms |
| Seek | SeekFadeDuration | Sound | settings.seek_fade_duration_ms |

Sinonimi italiani/inglesi, valori correnti, ancore di scorrimento e apertura dell'editor.
Sulle piattaforme senza capacità nativa i controlli sono non modificabili e la ricerca
li esclude. Vecchie preferenze/backup mantengono i tre valori a zero. Il reset Suono
rimuove le tre chiavi; il reset di un'altra pagina le conserva. Coperti da test nuovi.

## Compilato e testato automaticamente

Eseguito con successo dopo la correzione nativa finale:

```bash
./gradlew --offline -q :core:testAndroidHostTest :designsystem:testAndroidHostTest :androidApp:assembleDebug :androidApp:lintDebug :shared:compileKotlinIosArm64
```

- 944 test core / 119 suite e 36 design system / 4 suite; zero failures/errors/skipped.
- 21 nuovi test: 14 per rampe/azioni/cancellazioni e 7 per preferenze, validazione,
  ricerca IT/EN, reset e backup/restore. Aggiornati i risultati delle ricerche generiche ms.
- Lint: zero errori, 18 warning. APK debug e shared iOS Arm64 compilati.
- Gate offline incrementale; nessuna build pulita o release dichiarata.
- Log locale: `/tmp/songlass-transport-gate.log`; report JUnit e lint nelle directory build.

APK provato: `androidApp/build/outputs/apk/debug/androidApp-debug.apk`.
SHA-256: `635d96ae2825b3f08b98a199818d87112edecf3b852414c23de59b3e4c430057`.

## Provato sul telefono

POCO `YD6DZDFA7DEAFQTG`, modello 24095PCADG, Android 16. Installazione `adb install -r`
riuscita, dati conservati; avvio e schermate dell'app osservati.

Probe debug `audio-transport`, grafico e storage isolati, WAV sintetico a volume player 0,05:

- Pausa progressiva, intenzione immediata in UI/sessione, ripresa progressiva.
- Pausa invertita da Play; seek consecutivi con ultimo target vincente; coda stabile.
- Stop progressivo, scaricamento, coda conservata e Stop obsoleto annullato da un nuovo avvio.
- Focus transitorio richiesto tramite AudioManager: annulla la pausa pendente senza ripresa
  dopo il rilascio del focus. Non è una telefonata reale.
- Entrambe le voci del crossfade ricevono il guadagno; zero mantiene i comandi immediati;
  seek in pausa non avvia l'audio.

Esito finale `PASS audio-transport` alle 15:34:52, PID 23234.
Il primo tentativo aveva riprodotto un crash nuovo: Stop esponeva STATE_IDLE con isLoading=true
nella sessione. Corretto impostando isLoading=false; stesso probe ripetuto e passato sull'APK sopra.
Log locale: `/tmp/songlass-transport-native.log`.

UI scura, testo sistema 100%, tutti e tre gli stili osservati:

- Liquid: tre righe, editor e preset; salvataggio 100 ms verificato anche nella chiave persistente.
- Material: componenti tonali, editor Stop, preset 250 ms e Annulla senza applicare la bozza.
- Miuix: campo numerico nativo, digitazione/salvataggio esatto 321 ms per seek.
- Ripristino Suono eseguito e tre chiavi temporanee assenti; stile riportato a Liquid Glass.
- Catture locali `/tmp/songlass-{liquid,material,miuix}-{fades,editor}.png`.

L'inserimento numerico via ADB non è riuscito nel campo Liquid; il valore esatto è stato
provato in Miuix. Non si estende quella prova di digitazione a Liquid o Material.

## Limiti aperti

Nessun ascolto umano, misura acustica di durata/click/distorsione, telefonata vera,
scollegamento cavo/BT, TalkBack, caratteri ingranditi o matrice completa chiaro/scuro.
Le durate descrivono il piano software, non una precisione acustica misurata.
iOS resta demo muto, senza player AVFoundation: nuove opzioni non operative su iPhone.
La compilazione iOS non equivale a esecuzione o verifica audio.
