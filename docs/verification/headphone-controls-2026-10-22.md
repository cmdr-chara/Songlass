# Ripresa cavo/Bluetooth e filtro comandi — 22 ottobre 2026

## Stato e perimetro

Incremento 6, base `c6e0423`. Implementazione Android, policy e preferenze condivise.
Nessuna nuova dipendenza, permesso o pubblicazione. Implementazione conclusa; prova
Bluetooth reale interrotta su richiesta dell'utente, cuffie cablate USB non disponibili. La chiamata reale dell'incremento 5 resta
sospesa come richiesto. Non dedurre prove hardware dai test sintetici seguenti.

| Opzione | Default | SettingsTarget | SettingsArea | Chiave backup v1 |
|---|---|---|---|---|
| Riprendi con cuffie cablate | spento | ResumeOnReconnect (ID conservato) | Player | settings.resume_wired |
| Riprendi con Bluetooth | spento | ResumeBluetooth | Player | settings.resume_bluetooth |
| Filtro comandi Bluetooth | spento; 1/2/3/5/10/20 s | BluetoothCommandDelay | Player | settings.bluetooth_command_delay_ms |

IT/EN, sinonimi, valore corrente e ancora nella pagina Riproduzione. Reset Riproduzione
rimuove queste chiavi e la vecchia `settings.resume_on_reconnect`; gli altri reset le
conservano. Backup v1 include tutte le chiavi. La vecchia preferenza inizializza entrambe
le riprese se non esistono override indipendenti, senza migrazione con scritture all'avvio.
Un override malformato torna a spento, anche se il vecchio valore era attivo. Il setter
globale di compatibilità aggiorna entrambe le politiche in un batch; i nuovi setter restano
indipendenti. Persistenza prima dello stato e guardia restore rispettate.

## Contratto e integrazione

`HeadphoneSettings`, `HeadphoneConnections` e `BluetoothCommandFilter` sono in core.
La ripresa conserva la regola precedente: solo dopo una pausa causata dallo scollegamento,
entro un'ora e una volta sola. Pausa, Stop e altri intenti volontari annullano il candidato.
Una connessione disabilitata lo consuma; una successiva connessione diversa non lo riattiva.
Un batch contenente cavo e Bluetooth considera entrambe le preferenze senza dipendere
dall'ordine dei callback. Nessuna ripresa durante restore.

L'enumerazione iniziale dei dispositivi non è una nuova connessione. Gli ID di sessione
servono solo a deduplicare i callback, non vengono persistiti. Le rimozioni consentono una
nuova connessione anche con ID riutilizzato. A2DP, BLE e apparecchi acustici sono Bluetooth;
jack e cuffie USB sono cavo, preservando l'insieme di uscite gestite in precedenza.

La finestra del filtro parte da una nuova connessione Bluetooth e usa elapsedRealtime,
che include lo standby. Il tempo degli eventi tasto è stimato dalla loro età in uptime:
un tasto fresco dopo lo standby resta fresco. Eventi rimasti in coda durante la finestra
sono filtrati anche dopo una consegna ritardata mentre il dispositivo è sveglio. Una revisione
invalida gesti e richieste Bluetooth asincrone anteriori a una nuova connessione. Il filtro
spento lascia passare anche i comandi già in attesa e non invalida i gesti alla connessione.
Cambiare durata cancella la finestra corrente; il nuovo tempo vale dalla connessione seguente.

- `HeadsetButtons` consuma i tasti di trasporto durante la finestra, prima della gestione
  singola/doppia/tripla e anche con coda vuota. I gesti già accodati verificano la revisione.
- La sessione legge il controller della richiesta corrente. `com.android.bluetooth` e
  `com.google.android.bluetooth` sono filtrati per Play/Pausa/Stop, seek, precedente/successivo,
  ripetizione e shuffle; anche selezioni/resumption asincrone controllano finestra e revisione.
- Le continuazioni Media3 della resumption respinta vengono riconosciute senza eseguire Play.
- Player, controller dell'app e SystemUI sono esclusi dal filtro dei controller. I widget
  marcano il proprio PendingIntent immutabile per evitare il filtro dei tasti sintetici.
  Volume di sistema e tasti volume non vengono intercettati.

Limite: i KeyEvent di trasporto non identificano sempre la sorgente fisica; nella finestra
si filtrano anche i tasti cablati. Per controller diretti di firmware con altri package
serve una verifica specifica. Nessuna pretesa di coprire ogni head unit o variante AVRCP.
Riferimenti primari: [comandi e media button Media3](https://developer.android.com/media/media3/session/control-playback)
e [controller della richiesta](https://developer.android.com/reference/androidx/media3/session/MediaSession#getControllerForCurrentRequest()).

## UI e piattaforme

Interruttori, gruppi e chip usano GlassLook e le implementazioni Liquid/Material/Miuix
esistenti; nessun ramo per stile nelle schermate. Hint fuori dai sottotitoli limitati.
Il target storico ResumeOnReconnect porta ora alla ripresa cablata; la ricerca generica
mostra anche Bluetooth. Il generico «cuffie» conserva la priorità della correzione EQ.
La demo iOS muta mostra i nuovi valori non modificabili ed esclude i target dalla ricerca.
Matrice visiva completa, testo grande e TalkBack non provati.

## Compilato e testato

Gate Android finale passato, offline incrementale, exit 0:

```bash
./gradlew --no-daemon --offline -q :core:testAndroidHostTest :designsystem:testAndroidHostTest :androidApp:assembleDebug :androidApp:lintDebug
```

- 1051 test core / 129 suite + 36 design system / 4 suite, zero failures/errors/skipped.
- 25 nuovi test: 17 policy/clock/connessioni e 8 preferenze/ricerca/reset/backup/persistenza.
- Lint zero errori e 18 warning. Log `/tmp/songlass-headphones-gate.log`.
- Il primo avvio dei test falliva prima dell'esecuzione con `Failed to exec spawn helper`;
  usare un processo Gradle nuovo con `--no-daemon` ha raggiunto e completato il gate. Nessun
  cambio di Java, dipendenze o configurazione di sistema; causa iniziale non isolata.
- APK debug compilato, installato con `-r` e avviato sul POCO; dati utente conservati.
- iOS non compilato in questo incremento su richiesta dell'utente; nessuna prova iPhone.

APK `androidApp/build/outputs/apk/debug/androidApp-debug.apk`, SHA-256:
`fd910e729b342a84052ae9a77073b9dacf9a1a9b39a07ccf14e114c6dbdb8614`.

## Probe sul POCO

Seriale `YD6DZDFA7DEAFQTG`, Android 16, APK finale e PID 23096:

- `PASS headphones` 18:39:24.722.
- `PASS audio-focus` 18:39:27.391.
- `PASS audio-manual-focus` 18:39:30.473.
- `PASS audio-overlap-focus` 18:39:33.623.
- `PASS audio-manual-overlap-focus` 18:39:36.759.
- `PASS audio-replaygain` 18:39:39.192.
- `PASS audio-transport` 18:39:46.220.
- `PASS audio-effects` 18:39:53.428.
- `PASS audio-equalizer` 18:39:57.525.

Il probe cuffie usa graph, preferenze e player fake isolati, veri adattatori Android e un
vero MediaController locale; non prepara decoder né apre file musicali. Verifica politiche
indipendenti, ripresa una volta sola, pausa manuale, KeyEvent sintetici, eventi consegnati
tardi, gesti obsoleti, marker widget, controller Bluetooth simulato e bypass del controller
reale dell'app. Lo snapshot delle uscite del telefono è letto senza nomi o indirizzi.
Non equivale a uno scollegamento fisico o a comandi provenienti da cuffie Bluetooth.

Passato anche il probe esterno precedente alle 18:40:22, stesso APK/PID: singola/doppia/tripla,
cancellazione intenti più recenti, teardown, MediaController e resumption/future asincrone.
Log `/tmp/songlass-headphones-final-native.log` e `/tmp/songlass-headphones-external-native.log`.

## Prova Bluetooth reale

Preparazione confermata dall'utente e letta dal graph reale alle 18:47:59 (PID 23096):
`wiredResume=false`, `bluetoothResume=true`, `delayMs=20000`, `routeKinds=[Bluetooth]`,
`playing=false`, `filtering=false`. La durata impostata non apre da sola una finestra.
Schermata Liquid scura osservata, testi dei nuovi controlli leggibili; interruttore Bluetooth
poi attivato manualmente dall'utente. I tocchi ADB su alcuni controlli restano inaffidabili.

L'utente ha chiesto di fermare i test prima di raccogliere un esito dettagliato sui quattro
passaggi scollegamento/ripresa/tasto entro finestra/tasto dopo finestra. Questi passaggi non
sono dichiarati superati; non sono state richieste altre prove. Preferenze lasciate come
impostate dall'utente: ripresa Bluetooth attiva, cavo spento, filtro 20 s. Log di preparazione
`/tmp/songlass-headphones-hardware.log`; schermata `/tmp/songlass-headphones-ready.png`.

Cavo USB, auto, altri firmware/AVRCP, sleep reale, chiaro/scuro, Material/Miuix e accessibilità
restano prove aperte. Nessun ascolto comparativo o calibrazione dell'uscita audio.
