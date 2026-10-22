# Bilanciamento, stereo expand, tempo e riverbero — 22 ottobre 2026

## Perimetro

Incremento 3, base `080ca98`. Implementazione Android, dominio condiviso e controlli in tutti
i tre stili. Nessuna nuova dipendenza, nessuna pubblicazione. Default neutri: bilanciamento
centrale, espansione e riverbero spenti, tempo 100%. Le preferenze precedenti restano compatibili.

| Controllo | Intervallo | Target | Area | Chiave backup v1 |
|---|---|---|---|---|
| Bilanciamento | −100 sinistra / +100 destra | Balance | Sound | settings.balance_percent |
| Espansione stereo | 0–100% | StereoExpand | Sound | settings.stereo_expand_percent |
| Tempo | 50–200%, intonazione configurata invariata | Tempo | Sound | settings.tempo_percent |
| Riverbero | 0–100%, ambiente fisso | Reverb | Sound | settings.reverb_percent |

Tutte hanno titolo e sinonimi IT/EN, valore corrente nei risultati, ancora e destinazione
Suono. Backup e ripristino includono le quattro chiavi `settings.*`. Ripristina Suono le
rimuove insieme; gli altri reset le conservano. Valori su disco malformati tornano al default
individuale; scritture fallite e restore in corso non pubblicano uno stato mai salvato.
Slider a passi interi, pulsanti ±5 e Ripristina per ogni controllo, stato accessibile testuale.

## Motore e comportamento

`AudioEffectsSettings`, `AudioEffect` e `AudioEffectsDsp` sono in core. Ogni decoder possiede
uno stato DSP indipendente; il secondo riceve i parametri prima dei primi buffer. La catena
custom è EQ → espansione → riverbero → bilanciamento → ReplayGain/limitatore → conversione PCM.
Restano separati volume utente, focus, inviluppi di trasporto e crossfade.

- Bilanciamento: attenua soltanto il canale opposto; agli estremi lo azzera anche per la coda
  del riverbero. Si applica soltanto a flussi con esattamente due canali.
- Espansione: matrice mid/side, larghezza da 1 a 2, centro attenuato per conservare headroom.
  Somma dei moduli dei coefficienti per riga pari a uno; niente aumento del picco per la sola
  matrice. Mono e layout surround non vengono reinterpretati come stereo.
- Riverbero: quattro comb smorzati e due diffusori all-pass per canale, ritardi scalati al
  sample rate, feedback limitato; miscela da asciutto fino al 50% wet al valore 100%.
  Mono/stereo supportati; surround lasciato invariato. Stato e coda azzerati al flush;
  spegnendolo la rampa arriva a zero e non può far ricomparire la coda riaccendendolo.
  Nessuna allocazione nel ciclo per frame; l'ambiente viene costruito al cambio parametri.
- Cambi di guadagno con transizione one-pole da 10 ms. Il dato osservato rappresenta il
  parametro accettato dal buffer, non una misura campione per campione della rampa.
- Tempo: `PlaybackParameters(speed, pitch = 1)` Media3, su entrambe le voci e anche durante
  l'overlap. Nessuna dipendenza aggiunta. Il pannello Audio legge il parametro nativo effettivo;
  non lo presenta come una misura acustica dell'intonazione.

Il crossfade pianifica in posizioni del file, convertendo durata richiesta e attese Handler
per la velocità corrente. Un trigger tardivo accorcia il piano all'audio rimasto. Una variazione
del tempo durante un overlap conserva il piano già catturato in posizioni del file: cambia
quindi il tempo reale residuo senza un salto dell'inviluppo. Le dissolvenze di trasporto
restano sul loro clock monotono.

La scheda Audio mostra gli effetti compatibili osservati nel PCM; quelli stereo risultano
neutri su un file mono. Per un encoding non elaborato restano sconosciuti, non vengono
spacciati per applicati. La conversione PCM conserva il limite finale dei campioni: non è
una garanzia di assenza di saturazione per qualunque combinazione di EQ, effetti e boost.

## Tre stili

`GlassLook.ValueSlider` usa il rail elastico Liquid senza icone volume; Material ha il proprio
track e handle Expressive, Miuix il proprio slider nativo. Forme, gruppi e pulsanti sono quelli
del look. Nessun ramo per stile aggiunto alle schermate. Hint completi fuori dai sottotitoli
nativi limitati a tre righe. IT/EN nelle risorse `audio_effects.xml`.

## Compilato e testato

Gate Android finale, offline incrementale, passato (exit 0):

```bash
./gradlew --offline -q :core:testAndroidHostTest :designsystem:testAndroidHostTest :androidApp:assembleDebug :androidApp:lintDebug
```

- 983 test core / 123 suite; 36 design system / 4 suite. Zero failures/errors/skipped.
- 21 test nuovi: 14 DSP/tempo/crossfade e 7 preferenze/ricerca/reset/backup/guardie di scrittura.
- Lint: zero errori, 18 warning. APK debug compilato, installazione `-r` riuscita.
- Log `/tmp/songlass-effects-gate.log`; non build pulita né release.
- iOS **non compilato in questo incremento**, secondo la modifica del gate richiesta
  dall'utente senza dispositivo iOS. Non ci sono nuove capacità operative su iPhone;
  le opzioni sono disabilitate e escluse dalla ricerca della demo muta.

APK `androidApp/build/outputs/apk/debug/androidApp-debug.apk`.
SHA-256: `5b7ca612df7c585a3d540101ad298266df02642670904ca45a810e59d9be1571`.

## Provato sul POCO

Dispositivo `YD6DZDFA7DEAFQTG`, Android 16. Stesso APK e PID 11167:

- `PASS audio-effects` due volte, 16:58:40 e 16:59:45.
- PCM stereo signed16/float32 nel processore Android: canale azzerato dal bilanciamento,
  matrice di espansione con campioni attesi, impulso/coda del riverbero e silenzio dopo flush.
- Riproduzione WAV sintetico **mono**, volume player 0,05: riverbero applicato a entrambe
  le voci, bilanciamento/espansione correttamente neutri per quel layout, parametri tempo
  150% / pitch 1 e cambio al 75% durante il crossfade. Coda avanzata una sola volta.
- Crossfade automatico a 200%: avvio prima della finestra sbagliata non scalata; piano
  confrontato con il playhead residuo. Trigger a 2447 / 2502 ms dal punto di prova;
  piano effettivo 672 / 636 ms su richiesta di 750 ms, accorciato per l'avvio tardivo.
- Regressioni `PASS audio-replaygain` alle 16:59:31 e `PASS audio-transport` alle 16:59:38.
- Log `/tmp/songlass-effects-final-native.log`. Graph, preferenze e file di prova isolati
  dalla libreria e dalle preferenze dell'utente; nessun reset dei dati dell'app.

I probe iniziali contenevano aspettative errate: bilanciamento stereo su fixture mono e
uguaglianza esatta della durata automatica nonostante il trigger tardivo. Corrette verificando
layout e audio residuo, conservando il controllo contro una finestra calcolata senza velocità.
La misura di progressione del playhead ha una tolleranza ampia e distingue un intervallo di
avvio: 999–1004 ms sorgente in 602 ms nel campione successivo con parametro 150%. Non dimostra
una precisione del 150% dell'uscita fisica o una misura dell'intonazione; il clock AudioTrack
non è stato caratterizzato separatamente.

UI Liquid scura osservata sul POCO dopo apertura manuale della pagina Suono da parte
dell'utente: bilanciamento ed espansione leggibili. Cattura `/tmp/songlass-effects-liquid-top.png`
precede la rimozione delle icone speaker, quindi non prova l'aspetto finale del rail.
Tocchi e swipe ADB root non ricevuti; nessuna causa isolata. UI finale Material/Miuix,
interazioni complete, chiaro/scuro, testo grande e TalkBack **non provati** sul telefono.

Nessun ascolto umano o misura di pitch, distorsione, true peak, latenza d'uscita o consumi.
Nessuna equivalenza acustica con Poweramp dichiarata. Restano aperte qualità percepita e uscite
Bluetooth/USB/auto reali: compilazione e probe del motore non costituiscono queste verifiche.
