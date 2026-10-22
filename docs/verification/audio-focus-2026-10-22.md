# Focus audio e ripresa dopo chiamata — 22 ottobre 2026

## Stato e perimetro

Incremento 5, base `37da953`. Implementazione Android, preferenze e policy condivise.
Nessuna nuova dipendenza o permesso, nessuna pubblicazione. La prova con chiamata reale
è **sospesa su richiesta esplicita dell'utente** («Lascia la verifica in sospeso»).
Non viene dichiarata superata; nessuna chiamata, ascolto o prova Bluetooth eseguiti.

| Opzione | Default | SettingsTarget | Area | Chiave backup v1 |
|---|---|---|---|---|
| Volume interruzioni brevi | 20%; scelte 10/20/50% o Pausa | FocusDucking | Sound | settings.focus_ducking |
| Riprendi al ritorno del focus | attivo | ResumeOnFocusGain | Sound | settings.resume_on_focus_gain |
| Riprendi dopo le chiamate | attivo | ResumeAfterCall | Sound | settings.resume_after_call |

La percentuale indica il volume rimanente del player, moltiplicato una volta per ciascuna
voce dopo volume utente, ReplayGain e inviluppi. Il volume di sistema non viene modificato.
Tutte le opzioni hanno IT/EN, sinonimi, valore corrente, ancora della ricerca e reset Suono.
Backup v1 include le tre chiavi `settings.*`; un archivio precedente ripristina i default.
Scrittura prima dello stato, guardia restore, valori malformati e guasti di IO coperti.

## Comportamento e scelta architetturale

Media3 non espone una regolazione pubblica del suo ducking fisso. Una sola richiesta nativa
`AudioFocusRequest` appartiene ora alla sessione, mentre entrambi i decoder disabilitano la
propria gestione focus. Gli scambi fra voci non acquisiscono né abbandonano il focus.
`setWillPauseWhenDucked(true)` permette di ricevere il callback e applicare la scelta comune.
Richieste fallite non avviano la riproduzione; Stop, fine effettiva, errore e release rilasciano
il focus. I callback di richieste abbandonate vengono scartati per identità della richiesta.
Release idempotente e listener/receiver disiscritti.

La macchina a stati `AudioFocusPolicy` vive in core. Solo un intento già in riproduzione
può produrre una ripresa. Pausa volontaria, Stop, sostituzione, errore e scollegamento
invalidano il candidato; una perdita permanente non riprende automaticamente. Preparazione
e overlap interrotti restano in pausa su entrambe le voci e richiedono Play esplicito,
conservando la regola precedente. Le interruzioni di sistema non usano il fade utente.
Il cambio live da percentuale a Pausa interrompe; il ritorno del focus riprende solo se
consentito. Disattivare una ripresa durante l'interruzione la annulla anche se riattivata dopo.

Chiamate e chat vocali sono riconosciute tramite AudioManager.mode e OnModeChangedListener:
RINGTONE, IN_CALL, IN_COMMUNICATION e CALL_SCREENING. Nessun accesso a numeri o stato SIM.
La regola chiamata prevale sulla ripresa generica; si attende anche il ritorno del focus.
Gestiti in core entrambi gli ordini dei callback e della fine chiamata/ritorno focus.
**Limite:** se il firmware non segnala una modalità di chiamata, l'interruzione resta
classificata come focus generico. Il riconoscimento sul POCO richiede la prova reale sospesa.

Riferimenti API consultati: [audio focus Android](https://developer.android.com/media/optimize/audio-focus?hl=en)
e [AudioManager](https://developer.android.com/reference/android/media/AudioManager).
Le restrizioni Android su focus e foreground service restano applicabili; nessun aggiramento.

## UI e piattaforme

Gruppi, chip e interruttori usano GlassLook e le implementazioni Liquid/Material/Miuix
esistenti; nessun ramo per stile nelle schermate. Le tre opzioni dipendono dal master Focus
audio; il testo esplicativo è fuori dai sottotitoli limitati. La demo iOS muta espone valori
non modificabili ed esclude i nuovi target dalla ricerca. La matrice visiva dei nuovi
controlli, le interazioni, TalkBack e testo grande non sono stati provati sul telefono.

## Compilato e testato

Gate Android finale offline incrementale passato, exit 0:

```bash
./gradlew --offline -q :core:testAndroidHostTest :designsystem:testAndroidHostTest :androidApp:assembleDebug :androidApp:lintDebug
```

- 1026 test core / 127 suite e 36 design system / 4 suite; zero failures/errors/skipped.
- 23 nuovi test: 16 policy e 7 preferenze/ricerca/reset/backup/guardie di persistenza.
- Lint zero errori e 18 warning; log `/tmp/songlass-focus-gate.log`.
- APK debug compilato, installato con `-r` e avviato sul POCO, dati utente conservati.
- iOS non compilato in questo incremento secondo la richiesta dell'utente; nessuna prova iPhone.

APK `androidApp/build/outputs/apk/debug/androidApp-debug.apk`, SHA-256:
`4a3d276af539b476c41f0ad355e9d2bddb8c1f15640de41adf522a024604eb42`.

## Provato sul POCO

Seriale `YD6DZDFA7DEAFQTG`, Android 16, APK finale, PID 17835. Richieste focus native
con proprietario concorrente di prova, graph/preferenze in memoria e WAV sintetico isolati.

- `PASS audio-focus` 18:00:05.506.
- `PASS audio-manual-focus` 18:00:08.550.
- `PASS audio-overlap-focus` 18:00:11.558.
- `PASS audio-manual-overlap-focus` 18:00:14.559.
- `PASS audio-replaygain` 18:00:17.203.
- `PASS audio-transport` 18:00:24.104.
- `PASS audio-effects` 18:00:31.491.
- `PASS audio-equalizer` 18:00:35.241.

Verificati volumi nativi 10/20/50%, cambio live, pausa breve e ripresa una volta sola,
ripresa disattivata, Pausa/Stop durante l'interruzione, attenuazione identica sulle due voci,
cancellazione overlap automatico/manuale e preparazione, nessuna riacquisizione dal player
interrotto, coda stabile e Play esplicito. Verificata anche perdita permanente senza ripresa
e successiva nuova richiesta esplicita. Log `/tmp/songlass-focus-final-native.log`.

Il primo probe confrontava il focusGain del wrapper esterno della prima voce, che non è
quello posseduto dal player. Corretto confrontando i volumi nativi di entrambe le voci
con il piano del crossfade e la loro somma; nessuna modifica al comportamento per farlo passare.
I vecchi probe di focus osservano ora il callback della richiesta di sessione, anziché
la suppression interna di ExoPlayer che è stata sostituita.

I getter del volume dei decoder e i callback non misurano il mixer o l'uscita acustica.
Rimangono aperti chiamate reali/VoIP, background durante chiamate lunghe, Bluetooth, USB,
Android Auto, avvio da comandi esterni in background, ascolto e matrice visiva. Nessuna di
queste prove è dedotta dai PASS automatici.
Per la prova telefonica futura: master Focus attivo e ripresa generica attiva; confrontare
prima Riprendi dopo le chiamate attivo, poi disattivo, partendo ogni volta da musica in
riproduzione. Atteso rispettivamente ripresa e pausa al riaggancio; annotare i valori iniziali.
