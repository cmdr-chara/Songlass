# Audio e riproduzione

Estratti storici di ottobre 2026, revisione `71268b7`. [Indice e differenze rispetto a main](README.md).

## Percorso audio, uscite e concorrenza — 21 ottobre 2026

### Contratto File → Elaborazione → Uscita

La voce informazioni del player apre tre sezioni ordinate, con dettagli su richiesta.
`ActionSheet` e `InfoSheet` usano le primitive condivise dei tre linguaggi visivi,
comprese superfici opache/Riduci trasparenza, movimento ridotto e scorrimento.
Stringhe IT/EN corrispondenti; nessun ramo di tema locale o nuova interrogazione
hardware dentro la composizione.

| Sezione | Dato e origine | Limite esplicito |
|---|---|---|
| File | Codec, frequenza, canali e bitrate disponibili dall'estrattore; durata e tag del brano | Profondità PCM originale assente per formati con perdita; dati ignoti restano tali |
| Elaborazione | PCM configurato nel processore Songlass: 16-bit intero o 32-bit float, frequenza e canali | Non è il formato del mixer Android né del DAC |
| EQ osservato | In attesa, applicato, bypass piatto oppure formato non supportato; attenuazione di headroom | La curva scelta è distinta da quella effettivamente osservata dal processore |
| ReplayGain | Modalità, gain tag brano/album e moltiplicatore applicato | Volume dispositivo, focus e inviluppo crossfade sono separati |
| Transizioni | Durate configurate e ultimo piano/motivo di esclusione | Il piano non è una misura acustica al millisecondo |
| Uscita | Route media selezionata, una/molte/ignota, tipo e nome esposti da Android | Nessuna frequenza DAC, profondità finale, latenza o dichiarazione bit-perfect dedotta |

La pubblicazione `AudioProcessingInfo` avviene a configurazione, cambio curva e reset.
I buffer ordinari non allocano un oggetto di stato aggiuntivo. La UI osserva lo stesso
risultato di routing usato dall'EQ; il controllo periodico preesistente della route
resta limitato alla riproduzione, senza un secondo poller nella UI. Il nome dell'uscita
nel footer usa lo spazio disponibile e conserva l'etichetta accessibile intera,
evitando che un nome lungo sottragga larghezza ai quattro controlli vicini. Questo
limite di layout è verificato sul codice, non attraverso screenshot runtime.

### Profili di uscita e volume

- Route singola identificabile: richiama l'associazione esistente quando l'automatismo
  è attivo. Route ignota, anonima o multipla: usa la curva manuale. Non si sceglie il
  primo dispositivo soltanto collegato e non si usa un ID di sessione instabile.
- La pagina EQ distingue curva attiva, associazione salvata, automatismo disattivato
  e riserva manuale. L'eliminazione di una correzione rimuove il riferimento anche
  dalla riserva e dalle associazioni, conservando le bande grafiche.
- Curve persistite con NaN/Infinity, forma errata o filtri fuori dominio sono respinte
  integralmente. Non si eliminano singoli valori spostando le frequenze successive.
  Backup malformato, reload e riavvio sono coperti da regressioni.
- ReplayGain conserva il contratto preesistente di sola attenuazione: gain positivi
  limitati a 0 dB; un sample peak noto può richiedere ulteriore attenuazione. L'EQ
  mantiene il preamp stimato per i boost. Non si promette protezione assoluta da
  clipping dopo mixer/elaborazione del dispositivo.
- **Valutato e rinviato:** preamplificazione positiva ReplayGain, limiter e controlli
  avanzati di clipping. Aggiungerli senza prove DSP/acustiche introdurrebbe un nuovo
  rischio di guadagno e qualità; nessun interruttore simulato è stato aggiunto.
- Riconnessione cavo/Bluetooth/USB: il token nasce soltanto da pausa causata da
  scollegamento, si consuma una volta entro un'ora e richiede l'opzione attiva.
  Un comando esplicito dell'utente lo annulla anche se il player era già in pausa.
  Un orologio che arretra o un delta che trabocca non riavvia la musica.
  Android usa il tempo monotono della disconnessione effettiva, non quello della
  consegna del suo evento. Il seriale nativo impedisce che una notifica ritardata
  riattivi un token dopo Pausa/Stop/Seek o apra una nuova finestra di un'ora.
  L'avvio reale cancella il token anche se StateFlow confluisce pausa e ripresa.
- **Valutato e rinviato:** euristiche per head unit che duplicano comandi. Nessuna
  riproduzione disponibile su hardware, quindi nessuna soppressione arbitraria.

### Difetti corretti durante revisione e integrazione

1. Una transizione manuale verso un segnalibro vicino alla fine limitava l'overlap
   alla durata completa dell'entrante. Ora considera l'audio effettivamente restante;
   non avvia un overlap non sostenibile all'EOF.
2. Il seek iniziale di un decoder standby riutilizzato poteva cancellarne la stessa
   preparazione manuale. L'offset viene impostato prima della promozione; identità
   complete del file proteggono riutilizzo, metadati e media item.
3. Durante modifica tag, la posizione richiesta dall'utente poteva essere sostituita
   dal vecchio offset alla riapertura. Il valore esplicito viene mantenuto e caricato
   atomicamente al completamento del salvataggio.
4. Dopo A→B nativo, un segnalibro per A ricevuto prima dell'evento Flow poteva fare
   seek su B. Il player conserva l'avanzamento realmente consumato prima dello stato
   entrante; il controller lo riconcilia prima dei comandi e delle osservazioni.
5. Un seek dopo una fine accodata poteva avanzare comunque il brano; una pausa prima
   della consegna poteva essere annullata dal fallback. I seek invalidano la vecchia
   generazione e il fallback mantiene l'intento di pausa corrente.
6. Stato, comandi ed evento ritardato potevano elaborare due volte lo stesso join.
   Un seriale monotono lo rende idempotente, registrato prima degli effetti rientranti.
   Il handover Media3 sopprime gli stati intermedi finché voci, next, focus e fade
   sono coerenti; un observer sincrono non perde la propria pausa/seek successiva.
7. Indici di riordino catturati prima del consumo di una riga temporanea potevano
   riferirsi ad altri slot. Si catturano e risolvono le identità degli slot.

I test esistenti della coda restano sette; tre aspettative sono aggiornate al brano
realmente avviato: svuotare le aggiunte pendenti conserva X già partito, rimuovere
esplicitamente X arresta se non esiste continuazione, sleep richiesto dopo A→B si
applica a B. Conservate le asserzioni su accordo decoder/coda, stop e pausa.

I primi tentativi di compilazione hanno individuato un'importazione mancante, uno
smart cast tra moduli e uno shadowing del parametro nella route Android: corretti
prima del gate finale. Un tentativo precedente è fallito su un temporaneo
`.rsync-tmp` nei sorgenti generati Compose; retry riuscito, nessuna modifica al progetto
per aggirare la sincronizzazione. Nessun test indebolito o warning soppresso.

### Checklist nativa ancora aperta

- Liquid Glass, Material Glass e Miuix, chiaro/scuro, info/uscita/EQ, nomi lunghi,
  font grande/TalkBack, Riduci movimento e Riduci trasparenza, Indietro/dialoghi.
- Ascolto gapless, overlap automatico/manuale e da segnalibro con file sintetici;
  pause/seek/skip/stop rapidi e comandi contemporanei da notifica/widget/Auto.
- Formati PCM realmente osservati (16-bit/float/altro), cambio curva durante audio,
  continuità EQ/ReplayGain e assenza di click/regressioni acustiche.
- Dispositivi distinti, nomi uguali/anonimi, route multiple e cambi BT/USB/cavo;
  binding persistito, fallback manuale e disconnessione/riconnessione con focus.
- Salvataggio tag su brano attivo e cambio/seek durante attesa del consenso.
- iOS reale, processo/Activity Android e hardware: nessuna prova dichiarata qui.

## Bilanciamento, stereo expand, tempo e riverbero — 22 ottobre 2026

### Perimetro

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

### Motore e comportamento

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

### Tre stili

`GlassLook.ValueSlider` usa il rail elastico Liquid senza icone volume; Material ha il proprio
track e handle Expressive, Miuix il proprio slider nativo. Forme, gruppi e pulsanti sono quelli
del look. Nessun ramo per stile aggiunto alle schermate. Hint completi fuori dai sottotitoli
nativi limitati a tre righe. IT/EN nelle risorse `audio_effects.xml`.

## Dissolvenze di trasporto — 22 ottobre 2026

### Perimetro e comportamento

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

### Impostazioni, ripristino e backup

| Opzione | SettingsTarget | SettingsArea | Chiave |
|---|---|---|---|
| Pausa/ripresa | PauseFadeDuration | Sound | settings.pause_fade_duration_ms |
| Stop | StopFadeDuration | Sound | settings.stop_fade_duration_ms |
| Seek | SeekFadeDuration | Sound | settings.seek_fade_duration_ms |

Sinonimi italiani/inglesi, valori correnti, ancore di scorrimento e apertura dell'editor.
Sulle piattaforme senza capacità nativa i controlli sono non modificabili e la ricerca
li esclude. Vecchie preferenze/backup mantengono i tre valori a zero. Il reset Suono
rimuove le tre chiavi; il reset di un'altra pagina le conserva. Coperti da test nuovi.

### Limiti aperti

Nessun ascolto umano, misura acustica di durata/click/distorsione, telefonata vera,
scollegamento cavo/BT, TalkBack, caratteri ingranditi o matrice completa chiaro/scuro.
Le durate descrivono il piano software, non una precisione acustica misurata.
iOS resta demo muto, senza player AVFoundation: nuove opzioni non operative su iPhone.
La compilazione iOS non equivale a esecuzione o verifica audio.

## Focus audio e ripresa dopo chiamata — 22 ottobre 2026

### Comportamento e scelta architetturale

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

### UI e piattaforme

Gruppi, chip e interruttori usano GlassLook e le implementazioni Liquid/Material/Miuix
esistenti; nessun ramo per stile nelle schermate. Le tre opzioni dipendono dal master Focus
audio; il testo esplicativo è fuori dai sottotitoli limitati. La demo iOS muta espone valori
non modificabili ed esclude i nuovi target dalla ricerca. La matrice visiva dei nuovi
controlli, le interazioni, TalkBack e testo grande non sono stati provati sul telefono.

## Ripresa cavo/Bluetooth e filtro comandi — 22 ottobre 2026

### Contratto e integrazione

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

### UI e piattaforme

Interruttori, gruppi e chip usano GlassLook e le implementazioni Liquid/Material/Miuix
esistenti; nessun ramo per stile nelle schermate. Hint fuori dai sottotitoli limitati.
Il target storico ResumeOnReconnect porta ora alla ripresa cablata; la ricerca generica
mostra anche Bluetooth. Il generico «cuffie» conserva la priorità della correzione EQ.
La demo iOS muta mostra i nuovi valori non modificabili ed esclude i target dalla ricerca.
Matrice visiva completa, testo grande e TalkBack non provati.

## ReplayGain: preamplificazione e limitatore — 22 ottobre 2026

### Perimetro e compatibilità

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

### Impostazioni, tre stili e backup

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

### Limiti

Nessun ascolto umano o misura di distorsione, true peak, consumi/CPU o qualità percepita.
Matrice chiaro/scuro, caratteri grandi, TalkBack e tutte le interazioni per ciascuno stile
non completate. Il risultato automatico sui campioni non è una certificazione dell'uscita
fisica del telefono. iOS resta una demo muta; nuova elaborazione non operativa su iPhone.

## Equalizer profile import — audit and bounded correction, 2026-10-21

### Parser contract

`AutoEq.kt` now advances a small cursor through a line. Optional field lookahead scans each token at most a fixed number of times; there is no backtracking regex. Filename suffix stripping is also a bounded number of direct string operations.

Supported ordinary AutoEQ exports retain their existing interpretation:

- `Filter [number]: ON TYPE Fc frequency Hz [Gain gain dB] [Q q]` with case-insensitive field names, optional filter number, whitespace, decimal values, and existing peaking/shelf aliases (`PK`/`PEQ`, `LS`/`LSC`/`LSQ`, `HS`/`HSC`/`HSQ`).
- A UTF-8 BOM decoded at the start of the text, CRLF, finite signed/scientific numeric forms and trailing `#` comments are accepted.
- Omitted gain and Q retain the existing defaults of 0 dB and 0.71. An explicitly malformed gain/Q, invalid unit, nonfinite value, nonpositive frequency/Q, or unconsumed noncomment suffix rejects that filter. Malformed optional fields can no longer silently turn into a different/default correction.
- Disabled and unsupported filters are counted as skipped. Manual import retains the existing finite range clamp (10–22,000 Hz, ±24 dB, Q 0.1–10). Catalog parsing still rejects out-of-range values and any unusable filter through its existing `skipped` validation.
- The preamp line remains informational; the existing `EqChain.withHeadroom` computes attenuation for the combined correction and graphic EQ. No new positive-volume or clipping guarantee is introduced.
- Existing maximum: 20 accepted filters. Defensive bounds: 1,048,576 Kotlin string characters per input, 4,096 characters per filter line, 64 characters per numeric token, and 4,096 filename characters for profile preparation. Android's existing 1 MiB byte limit remains stricter for multibyte documents. Normal exported filter lines have ample room; a long invalid line is skipped without discarding a later valid filter.

Primary format references consulted: [Equalizer APO configuration reference](https://sourceforge.net/p/equalizerapo/wiki/Configuration%20reference/) and the [official AutoEq result export](https://github.com/jaakkopasanen/AutoEq/blob/master/results/Rtings/Bruel%20%26%20Kjaer%205128%20in-ear/Truthear%20Hexa/Truthear%20Hexa%20ParametricEQ.txt). Tests use synthetic local text; no third-party profile or private reference asset is bundled by this change.

### Preparation, review and application

`Equalizer.kt` exposes two bounded stages:

1. Capture the current immutable `EqualizerState` on its owner thread. `prepareProfileImport(fileName, text, expectedState)` only parses and constructs an immutable preview; it does not allocate a persistent profile ID, read/write the store, or change the sound. UI dispatches this work to `Dispatchers.Default`.
2. Display the name, usable-filter count, skipped-line count and destination: an already active automatic output binding, or the manual fallback. The destination is derived from that captured revision, never independently inferred from a device list.
3. `confirmProfileImport(prepared)` executes on the owner thread. It compares the actual state object to the captured revision before allocating an ID or writing. Changed output, bands, mode, profile list or backup reload reject the old review. An A→B→A change also invalidates it. Repeated equivalent no-op state assignments need not invalidate a review.
4. The selected profile, profile index and existing curve/binding selection are written through one `KeyValueStore.putStrings` batch. The in-memory state is published only after that call returns. Existing key/value encoding and ID collision handling remain compatible with backup and saved profiles.
5. Successful manual import enables/selects the correction and retains the graphic bands. Import into an active output binding updates only that binding's enable/profile fields, retaining the manual fallback, its bands, and every other output. An unbound output keeps using the manual fallback; importing does not implicitly create a new binding.

The compatibility `importProfile` entry point delegates to the same prepare/confirm implementation for existing callers. The shared UI no longer invokes it synchronously for document content. Catalog application keeps its existing separate contract.

On a changed revision the user sees a localized instruction to import again and review the current destination. Invalid files and failed saves have separate messages. Cancel, dismiss, or leaving the screen before confirmation performs no import. Native preference batching schedules persistence asynchronously; this is not a disk-durability guarantee. The fallback store's existing rollback contract is exercised by tests.

### Shared UI and accessibility

`EqualizerScreen.kt` uses a platform modal dialog so its confirmation remains above app navigation, with the existing themed `SettingsGroup`, `AppText`, and `ActionButton` primitives. There are no per-style branches. The dialog has a heading, vertically scrollable content, safe drawing insets, explicit Import/Cancel actions, polite live-region feedback for errors, and no new motion or transparency override. Strings are supplied together in IT and EN through `eq_import_review.xml`.

The review is intentionally transient: Activity/screen recreation may discard an unconfirmed preview; it never applies it automatically. Native rotation while a document provider is open remains an integration check for the existing importer. This change does not claim to make an EQ document request survive process death.

## Bassi, alti e numero di bande EQ — 22 ottobre 2026

### Perimetro e compatibilità

Incremento 4, base `8bbffa6`. Nessuna nuova dipendenza né pubblicazione. Bassi e alti
sono shelf a 100 Hz e 10 kHz, ±12 dB a passi di 0,5 dB; default 0 dB. Seguono il master EQ
e valgono per tutte le uscite. I filtri usano il DSP EQ esistente e il suo headroom stimato.
Layout 5, 10 (default), 15 e 31 bande. Il formato dieci conserva frequenze e Q precedenti.

Le curve sono indipendenti per layout, fallback manuale e uscita. Al primo uso di un layout
si interpola in frequenza logaritmica la curva dieci; i cambi di formato non riscrivono
le altre curve. Il vecchio `equalizer.gains` resta sempre a dieci valori. Le nuove curve
usano `equalizer.bands5|15|31` e gli analoghi suffissi dei binding output, inclusi nella
allowlist backup v1. Importazione, catalogo AutoEQ, preset, eliminazione binding e restore
conservano le curve non interessate. Nessuna migrazione con scritture all'avvio.

| Opzione | SettingsTarget | SettingsArea | Chiave backup |
|---|---|---|---|
| Bassi | EqualizerBass | Sound | settings.eq_bass_db |
| Alti | EqualizerTreble | Sound | settings.eq_treble_db |
| Numero bande | EqualizerBands | Sound | settings.eq_band_count |

IT/EN, sinonimi, valore corrente e destinazione della ricerca presenti. Reset Suono ripristina
0/0/10 preservando curve e correzioni salvate. Persistenza prima dello stato, invalid input,
fallimenti di scrittura e guardia restore coperti. Configurazione e interpolazione in core.
La demo iOS muta non espone questi target e disabilita i nuovi controlli.

### UI nei tre stili

Gruppi, ValueSlider, FilterChips e ActionButton passano da GlassLook; nessun ramo per stile
nelle schermate. I grafici a 15/31 bande scorrono in orizzontale con etichette non arrotondate
a frequenze duplicate. Bassi/alti hanno slider, ±0,5 e Ripristina. Etichette accessibili dei
pulsanti esprimono azione e unità; testo breve visibile per evitare il troncamento sul POCO.

## External controls and queue identity — AUDIT2, 2026-10-21

### Confirmed defects and contracts

#### Queue row identity survives replacement

Previously, `PlaybackQueue.of` restarted slot IDs at zero and `clearQueue` discarded the
allocator. A composed row/menu callback referring to old slot 1 could select, remove or
move unrelated slot 1 after another album was selected. Selecting the same file twice
also conflated distinct occurrences.

The queue factory now accepts the controller's next unused ID. Every replacement path
(`playTracks`, `shuffleTracks`, a bookmark outside the queue) and every empty/clear path
preserves this allocator. Insertions already consume it. Shuffle, reordering, metadata
refresh and safe reindexing retain existing slot IDs. IDs describe occurrences during
the controller's lifetime; they are not MediaStore IDs or persisted file identities.

A missing slot is a no-op for skip, removal and accessible movement. In particular it
does not cancel reconnect intent, stop an already empty player, change a checkpoint or
seek another occurrence. Native advance synchronization still runs first so a stale
UI action cannot conceal a physically completed handover.

#### Repeat and shuffle belong to core

Inherited `ForwardingSimpleBasePlayer` setters previously mutated only the active
ExoPlayer. Core queue mode, its prepared next slot and the other decoder then disagreed.

The forwarder maps repeat/shuffle setters to `PlaybackController`, and its reported
state reads the same core values. The service observes mode changes from the app too,
including changes while paused that generate no native player event. The controller's
direct repeat setter and shuffle setter reconcile prefetch synchronously; a native join
between the command and a dispatched Flow collector therefore uses the selected mode.
Repeat one still loops through core's occurrence/marker/advance machinery, and manual
Next still advances. The existing retained-advance and prefetch deduplication contracts
are preserved.

#### Unsupported decoder mutations are not exposed

The underlying Media3 playlist represents active/prepared decoders, not Songlass's
collection plus temporary additions. Inherited move/remove/replace methods could mutate
that native list without updating core. A previously no-op Add also reported success.

| Media3 operation | Contract after this change |
| --- | --- |
| Next, previous, Play, Pause, Stop, current-position seek | Existing core transport route retained |
| Repeat, shuffle | Core setters; reported state follows core |
| Single library item selection, including an album or query resolved by the callback | `COMMAND_SET_MEDIA_ITEM` retained; `onSetMediaItems` remains the resolver |
| Playback resumption | Retained through the same single-selection capability |
| Bulk playlist replacement/add/move/remove/clear | `COMMAND_CHANGE_MEDIA_ITEMS` not advertised; mutation handlers cannot delegate to a decoder |
| Seek to an index in the native decoder timeline | Not advertised or executed as a core queue selection |
| Playlist metadata and playback-speed/pitch mutation | Not advertised; no unsupported one-decoder-only state change |

The existing library callback resolves a valid browser selection before the forwarder
acknowledges it. An unresolved selection now fails its future instead of reporting a
successful no-op. Arbitrary remote bulk queue editing remains unsupported. This does not
remove Songlass's own queue editor or saved-playlist editing.

#### Empty-queue headset Play and lifecycle

Previously, the custom one/two/three-click handler consumed Play even when core had no
current entry. Its eventual toggle stopped an empty player instead of allowing
MediaSession's playback-resumption callback. Its delayed Handler callback also survived
`PlaybackService.onDestroy`, retaining the process-owned controller and potentially
executing after the service was released.

The handler now leaves a Play/toggle event with an empty queue to MediaSession. While a
queue exists, one/two/three presses retain their toggle/next/previous meaning. Another
explicit media key or newer UI transport intent cancels the pending gesture. A monotonic
controller intent revision rejects a delayed tap after Pause or collection replacement;
playback ticks and native joins do not masquerade as manual intent. Clearing the queue before resolution
does not resurrect it. Service destruction releases the handler and rejects even a
previously dequeued callback. The 400 ms gesture window is unchanged.

#### Browse readiness uses a successful scan

`withTree` previously used `library.tracks.isEmpty()` as its cold-start test. A successfully
scanned empty library, or a library filtered to zero tracks, therefore rescanned on every
browse/search request. Conversely, retained tracks after a failed scan could be treated
as a valid browsing/playback source.

The service now waits for restore reload to finish and joins an already running scan,
or awaits a shared process-owned cold-start scan when no complete scan exists. Cancelling
the initiating browser future cannot cancel the scan awaited by another browser. The
process-owned owner also coalesces callers queued before the scan starts. Explicit refresh
requests stay separate: SourceChanged must queue a fresh scan after an obsolete in-flight
scan, as the retained integration probes verify. The service then requires current access
plus successful completed readiness, outside restore. Empty and
filtered successful results are valid. Failed/revoked snapshots are rejected. Future
cancellation cancels its coroutine, and service cancellation completes/cancels pending
futures even if their coroutine had not started yet.

### Focused regression coverage

`ExternalControlsTest` contains eleven queued-dispatcher tests:

1. Old skip/remove/move callbacks after queue replacement preserve the new queue,
   paused position, timeline, native generation and user-command count.
2. Slot identity remains distinct across ordinary replacement, clear, empty selection,
   temporary insertion, removing the final row, shuffle replacement and bookmark fallback.
3. Replacing a queue with the same files still creates distinct occurrences.
4. Removing a stale row after clear does not issue another Stop.
5. Direct repeat selection changes prefetch before collection, including repeat-one
   rearming, normal Next and repeat-all wrap/disable.
6. A repeat command first reconciles an already completed but not yet delivered native join.
7. Shuffle/unshuffle changes prefetch without seeking, restarting or resuming a paused track.
8. Explicit browser start position (including zero) overrides a saved resume position for
   the accepted selection, including shuffle, without a late seek into an outgoing decoder.
9. An unspecified browser position preserves the existing resume preference.
10. A rejected/unavailable browser selection never seeks the outgoing track.
11. Manual transport revisions distinguish a newer user intent from ticks, native joins
    and stale row callbacks.

Existing queue, marker, delayed-advance, repeat, shuffle, temporary-addition and availability
tests must remain enabled in the integration gate. No existing assertion was weakened.

## Coda temporanea — verifica del 21 ottobre 2026

### Contratto implementato

| Azione / situazione | Risultato |
|---|---|
| Aggiungi alla coda temporanea | Accoda al segmento temporaneo, prima della continuazione della raccolta |
| Riproduci dopo | Inserisce dopo il brano attivo, prima delle altre aggiunte in attesa |
| Fine di un'aggiunta | Consuma quello slot una volta e prosegue con la successiva; poi torna alla raccolta |
| Ripeti tutti | Ripete la raccolta originale; non reinserisce aggiunte consumate |
| Ripeti uno | Mantiene il brano attivo; Avanti manuale consuma l'aggiunta e prosegue |
| Selezione di un'altra aggiunta | Consuma le aggiunte saltate precedenti |
| Selezione di un brano della raccolta | Consuma l'eventuale aggiunta attiva e sposta quelle ancora in attesa dopo il brano scelto |
| Indietro da un'aggiunta | Torna all'ancora nella raccolta; mantiene le aggiunte successive |
| Svuota aggiunte in attesa | Conserva il brano temporaneo già in riproduzione |
| Torna alla raccolta | Elimina il segmento temporaneo e prosegue dopo l'ancora; alla fine senza ripetizione arresta |
| Nuova raccolta | Sostituisce tutta la coda, comprese le aggiunte |
| Shuffle / ritorno all'ordine originale | Conserva gli slot della raccolta e il loro ordine nascosto; le aggiunte restano distinte |
| File assente o identità conflittuale | Mantiene lo slot visibile come indisponibile; non apre il vecchio URI e lo salta nell'avanzamento |

Gli slot hanno ID propri: tre aggiunte dello stesso file sono tre occorrenze indipendenti.
Il riordino opera all'interno della raccolta o del segmento temporaneo; non sposta
un'aggiunta in riproduzione dietro quelle in attesa. Rimuovere l'ancora conserva la
continuazione della raccolta. Pausa e sleep timer mantengono le regole del controller.
Le aggiunte non attribuiscono ascolti al contesto dell'album/playlist interrotto;
il contatore del blocco 7 usa questo confine esplicito.

La coda rimane uno stato di sessione. Questo blocco non introduce una promessa di
ripristino esatto della coda temporanea dopo morte del processo. La ripresa Android
preesistente dell'ultima raccolta e i checkpoint per traccia restano contratti separati;
il backup esplicito continua a escludere la coda.

### Identità e scansioni concorrenti

`TrackAvailability` risolve una scansione completa, non la vista filtrata della libreria.
Un ID/URI ancora presente ma conflittuale non può aggirare la protezione cercando il
solo percorso. Un file reindicizzato può cambiare ID/URI soltanto con percorso unico e
metadata compatibili. Non è un fingerprint: una sostituzione con tutti i dati osservabili
identici resta indistinguibile senza leggere il contenuto.

I duplicati e l'ordine nascosto ricevono la stessa disponibilità. Il decoder già aperto
può terminare senza essere ricaricato dalla scansione; un nuovo comando esplicito usa
l'identità risolta. Un segnalibro catturato prima della reindicizzazione viene rivalidato
al click e ritrova lo slot della raccolta. Una selezione obsoleta non interrompe una
riproduzione sana. Dopo revoca dei permessi, una scansione iniziata prima della revoca
non può ripubblicare disponibilità tramite un risultato asincrono tardivo.

### UI e accessibilità

- Etichette IT/EN distinguono aggiunte e file indisponibili e spiegano il ritorno alla raccolta.
- Opzioni del segmento e menu delle righe riutilizzano `ActionSheet`, `ListRow`, `IconButton`
  e i token dei tre stili. Nessun ramo di tema nuovo nelle schermate.
- Sposta prima/dopo e Rimuovi sono disponibili tramite tap e azioni accessibili, oltre al drag.
- Il drag usa l'altezza misurata della riga; non presume più 60 dp con font ingrandito.
- Riduci movimento mantiene il proprio comportamento. La verifica visuale runtime resta aperta.

### Difetti trovati durante l'integrazione

1. La preparazione del successivo confrontava soltanto `Track`: duplicati consecutivi
   potevano consumare la preparazione senza riarmarla. Ora osserva lo slot della coda.
2. Ripeti uno e Ripeti tutti su una sola traccia non cambiano lo stato della coda:
   l'avanzamento nativo riarma esplicitamente il prossimo elemento già consumato.
3. Il riavvio da zero dopo reindicizzazione poteva conservare il vecchio decoder/URI.
   L'apertura esplicita ora adotta il file risolto e conserva la cancellazione del checkpoint.
4. Un test preesistente presumeva che selezionare la fine della raccolta scartasse
   le aggiunte in attesa. Conservata l'asserzione originale sulla fine di una coda normale;
   aggiunte asserzioni sul nuovo contratto e sullo svuotamento esplicito.
5. Revisione indipendente: un evento di avanzamento nativo accodato poteva arrivare
   dopo rimozione/riordino, etichettando il decoder come un'altra traccia. L'evento ora
   conserva ID dello slot e file effettivamente consumati. Se lo slot è stato eliminato,
   il controller carica davvero la continuazione modificata o arresta; non attribuisce
   la posizione del decoder entrante alla traccia uscente. Il token viene catturato
   prima dei callback nativi rientranti. Coperti anche duplicati e richiesta sleep tardiva.
6. Un'azione di riordino ancora visibile poteva usare indici precedenti al consumo di
   un'aggiunta, causando un errore fuori indice. Le azioni ora risolvono l'ID contro la
   coda corrente nel controller e rifiutano quelle divenute invalide.

## Blocco 3 — ripresa per traccia e segnalibri (21 ottobre 2026)

### Contratto di comportamento implementato nel codice

- **Disattivato per default:** `settings.resume_per_track` è indipendente dalla ripresa Android
  dell'ultima sessione, che ricostruisce l'ultima raccolta dall'ultimo brano ascoltato tramite la
  cronologia. Quest'ultima **non** promette il ripristino esatto di ordine, coda temporanea e
  timestamp del processo precedente. L'attivazione per singola traccia non cambia tale meccanismo.
- **Soglia unica configurabile:** 1/5/10/20/30/60 minuti (10 predefiniti), usata per l'idoneità
  al punto di ripresa e per mostrare i pulsanti ±10 s. I comandi Avanti/Indietro restano sempre
  presenti. I valori sconosciuti nelle preferenze usano 10 min senza migrazione invasiva.
- **Scelta volontaria di un brano lungo:** solo quando l'opzione è attiva, una scelta manuale
  carica dalla posizione propria del file. Un eventuale seek iniziale è incorporato in
  `loadAt`/`transitionToAt`, **prima** della preparazione/avvio del decoder e non con un
  seek aggiuntivo che interromperebbe il crossfade manuale. L'eventuale fade mantiene il
  limite di due voci, la coda già avanzata e la generazione degli eventi.
- **Fine naturale:** il punto del brano terminato viene eliminato. Gapless, crossfade automatico,
  ripeti uno e timer a fine brano continuano dal principio della nuova riproduzione, **senza**
  riutilizzare automaticamente il punto salvato del brano entrante.
- **Seek e scelta dall'inizio:** uno spostamento della testina conserva il punto utile quando
  l'opzione è attiva; scegliere intenzionalmente 0 o «Riproduci dall'inizio» elimina il punto.
  Vicino alla fine (ultimi 5 s) o nei primi 5 s non si conserva una ripresa. I segnalibri
  rimangono indipendenti dalla ripresa e non vengono rimossi alla fine del brano.
- **Cambio raccolta o cambio rapido:** salva il punto del decoder uscente prima della
  sostituzione e rilegge quello specifico della scelta in entrata, mantenendo invariata la
  struttura della coda. Il decoder corrente viene identificato separatamente dai metadati
  della coda, quindi una reindicizzazione non fa attribuire la posizione a un ID riutilizzato.
  Un guasto del key-value store non deve impedire Play, Pausa, Stop o l'avanzamento.
- **Scritture limitate:** la UI può ricevere campioni di posizione frequenti ma il core scrive
  solo alla prima posizione utile, a una distanza di almeno 60 s dall'ultimo checkpoint
  registrato e su pause, seek, cambio traccia/raccolta o fine. Nessuna scrittura per ogni tick.
  Durante il restore del backup gli aggiornamenti sono sospesi.
- **Segnalibri:** più punti per brano; titolo libero facoltativo, rinomina, eliminazione;
  percorso dalla traccia e dalla Libreria (anche se la libreria non è accessibile). Aprire il
  segnalibro dello stesso brano esegue un seek; di un altro brano già in coda mantiene
  ordine e ripetizione; fuori coda riproduce il singolo brano. La schermata segnala la
  mancata disponibilità e non apre un sostituto presunto. I file audio e i tag non sono modificati.

### Identità, indisponibilità e backup

`core/playback/TrackMarkers.kt` conserva per ogni voce ID, URI, percorso relativo (se
disponibile), titolo, artista, album e durata, oltre a timestamp/titolo del punto.
La riconciliazione richiede una corrispondenza **univoca** per percorso + metadati +
durata (tolleranza di 1 s) o, senza percorso, ID + URI + metadati/durata. Un ID MediaStore
da solo non basta; candidati duplicati sono indisponibili. Questo è un matching
conservativo dei metadati, **non un'impronta crittografica del contenuto audio**:
un file sostituito nello stesso percorso con gli stessi tag e durata non è distinguibile
senza leggere e improntare il contenuto.

I dati di file mancanti o ambigui **restano** nell'archivio ma non possono essere aperti;
l'utente può comunque rinominare/eliminare il segnalibro. La reindicizzazione con un solo
candidato compatibile consente di recuperare il punto. Una modifica di tag che renda
inconfrontabile l'identità può rendere il punto temporaneamente indisponibile:
si preferisce questo alla ripresa del file sbagliato.

Il backup esistente conserva il contenitore `SONGLASS-BACKUP 1`, checksum e limiti.
La allowlist aggiunge soltanto `playback.progress.v1` e `playback.bookmarks.v1`,
validati come record versionati a lunghezza prefissata con limiti di cardinalità e
contenuto. La preview conta progressi, segnalibri, mancanti e conflitti; i rimappaggi
per ID sicuri mantengono le informazioni d'identità originarie, mentre i casi dubbi
restano indisponibili. Le chiavi non presenti in un backup **precedente al blocco 3**
sono rimosse al restore, come già avviene per gli altri dati gestiti; le preferenze
di ripresa tornano ai default quando assenti. La coda, i file audio e le cache non
entrano nel backup.

## Ripresa per cartella e playlist — 27 ottobre 2026

### Modello e persistenza

- Nuovo store `ResumeOverrides` in `core/library`, sullo stesso schema di `Favorites`/`Pins`:
  `KeyValueStore` + `RestoreMutationGate`, una chiave sola `library.resume_overrides`.
  Il namespace `library.` è già trasportato dal backup `.songlass` v1: nessuna nuova voce di
  allowlist e nessun nuovo formato di file.
- Ogni record è `PlayContext.key` + campo ripresa (`""` eredita, `0` disattiva, `1` attiva) + campo
  soglia (`""` eredita, altrimenti millisecondi). Campi separati da `\u001E` (il separatore dei
  `PlayContext` è `\u001D`), record separati da `\u001F` come le altre liste. Il valore letto è
  tollerante: un record malformato o con soglia fuori dalle scelte è ignorato **senza riscrivere**
  il valore finché l'utente non modifica qualcosa; i duplicati si risolvono sull'ultimo.
- Identità della raccolta:
  - **cartella** = percorso canonico (`PlayContext.Playlist`), lo stesso id della playlist della
    cartella, senza `/` finali; mai un ID MediaStore riciclato;
  - **playlist utente e playlist smart** = id stabile (`PlayContext.UserPlaylist`,
    `PlayContext.SmartPlaylist`).
  Album, artisti e facet sono rifiutati dal setter: l'eccezione appartiene solo alle raccolte
  navigabili come cartelle/playlist.
- Override **parziale**: i due campi sono indipendenti (`null` = eredita il globale). «Riprendi /
  Non riprendere» tocca solo la ripresa; la soglia tocca solo la soglia. Un override vuoto equivale
  a rimuoverlo; «Usa le impostazioni globali» cancella entrambi.
- `set` valida la soglia contro `AppSettings.LONG_TRACK_CHOICES_MS` (le stesse sei scelte della
  pagina Riproduzione) e non scrive se il valore è identico.
- Ripristino backup: `prepareReload(staged.store)` viene pubblicato dopo il commit insieme agli
  altri repository; durante il ripristino il gate blocca scritture e rimozioni.
- «Ripristina predefiniti» della pagina **Libreria** include le eccezioni: oltre ai default della
  pagina, `RestoreDefaultsSheet` svuota `ResumeOverrides` quando l'area è `Library`. La sezione ha
  comunque la rimozione singola e «Rimuovi tutte le eccezioni».

### Risoluzione

- `AppPreferences.resumePolicy(override)`: `resumePerTrack = override?.resumePerTrack ?: globale`,
  `longTrackThresholdMs = override?.longTrackThresholdMs ?: globale`. È una funzione pura in core,
  testata: nessuna scrittura sulle preferenze globali.
- Il punto reale di applicazione della soglia è `PlaybackController`: risolve la policy una volta
  per ogni lettura/scrittura di marker, con il `context` (già esistente) della coda, cioè la
  raccolta da cui è partita la riproduzione. I punti sono esattamente quelli già in uso:
  `loadCurrent` (`progressFor` alla selezione esplicita), `checkpointCurrent` e il collector di
  stato (`checkpoint`), più i limiti di `TrackMarkers`. Nessuna seconda implementazione e nessuna
  copia della logica globale: il globale resta il fallback.
- La policy vale finché la coda appartiene a quella raccolta. Aggiunte temporanee non cambiano il
  contesto; un brano singolo o un risultato di ricerca azzerano il contesto e tornano al globale.
- Lo store è iniettato nel controller da `AppGraph` (come `trackMarkers`); il controller lo espone
  alle pagine raccolta, che non hanno `AppGraph`. È una scelta deliberata per non toccare `AppState`
  durante il lavoro concorrente su feature 7/9/12; l'alternativa (inoltro da `AppState`) resta
  possibile senza cambiare il modello.

### Interfaccia

- **Cartella, playlist utente, playlist smart**: pulsante «Ripresa» (icona orologio, `selected`
  quando esiste un'eccezione) accanto alle azioni già presenti nell'intestazione. Apre uno sheet a
  due passi:
  1. attiva/disattiva la ripresa per questa raccolta; riga «Soglia di ripresa: N min» che apre la
     lista delle sei scelte con la spunta sul valore effettivo; «Usa le impostazioni globali» per
     rimuovere l'eccezione;
  2. lista delle soglie, con «Indietro» come prima azione: il Back di sistema torna al primo passo
     invece di chiudere l'host.
  Lo sheet è il componente condiviso `ActionSheet`: ciascuno stile usa il proprio materiale, nessun
  `if (stile == …)` e nessun file di tema toccato.
- **Impostazioni → Libreria**: nuova sezione «Ripresa per raccolta» con le eccezioni risolte contro
  la libreria e le playlist correnti. Ogni riga mostra nome, stato effettivo («Ripresa attiva ·
  Soglia 5 min», «Ripresa: globale · Soglia 10 min») e rimozione; una raccolta sparita resta in
  elenco come «Raccolta non disponibile» ed è rimovibile. Se non ci sono eccezioni, una nota spiega
  che vale il globale; sotto l'elenco, «Rimuovi tutte le eccezioni».
- **Ricerca**: nuovo `SettingsTarget.ResumeOverrides` con sinonimi IT/EN e percorso «Impostazioni ›
  Libreria». Il valore nei risultati mostra l'impostazione globale applicata dove non ci sono
  eccezioni («Ripresa: globale · Soglia 10 min»); l'elenco completo è nella pagina Libreria. Testi
  nuovi in `values/resume_overrides.xml` e `values-it/resume_overrides.xml`, solo segnaposto
  posizionali.
- Accessibilità: pulsante ≥ 48 dp con etichetta «Ripresa», righe e sheet nativi, stato letto dalle
  primitive; il testo grande usa i rami adattivi già esistenti.

### Compatibilità e limiti

- **Default identico**: nessuna eccezione salvata → `resumePolicy(null)` restituisce esattamente le
  preferenze globali; aprire l'app non scrive la chiave. Un archivio vecchio non ha il record.
- Se una cartella viene rinominata o sparisce, il percorso non corrisponde più: l'eccezione resta
  visibile come non disponibile e non viene applicata a una raccolta diversa. Nessuna associazione
  per solo ID MediaStore.
- Le eccezioni non modificano i punti di ripresa già salvati; cambiano solo se e per quali brani
  vengono letti/scritti.
- Verifica solo Android (`:core:testAndroidHostTest`, `:androidApp:assembleDebug`); nessuna prova
  nativa, nessuna compilazione iOS in questo incremento. La QA sul dispositivo è del Lead.

## Valutazione a 5 stelle e cambio categoria dal player — 27 ottobre 2026

### Valutazione

**Modello.** Valutazione intera da 1 a 5 stelle, «nessuna valutazione» quando il brano non ne ha.
Una valutazione per brano, locale: nessun account, nessun invio in rete.

**Identità.** La valutazione appartiene all'identità applicativa del brano (`Track.id`, assegnata da
`TrackIdentityRegistry`), non al row ID di MediaStore: quello è solo un indizio di posizione e può
essere riusato per un file diverso. Una sostituzione dello stesso percorso riceve un nuovo ID opaco e
non eredita la valutazione del file precedente; se il file originale ritorna con la sua identità nota,
ritrova la sua valutazione. Le righe che non corrispondono a nessun brano visibile restano conservate
ma non vengono mostrate: la risoluzione avviene sempre sulla raccolta corrente.

**Persistenza.** `Ratings` (`core/src/commonMain/.../core/library/Ratings.kt`) segue il modello di
`Favorites`: `KeyValueStore` + `RestoreMutationGate`, `StateFlow` delle valutazioni, `prepareReload`
per decodificare fuori dal thread proprietario e pubblicare solo dopo il commit. Chiave
`library.ratings` (una stringa, non una chiave per brano), formato `id RS stelle` separato da unit
separator, letto in modo tollerante: righe sconosciute o malformate vengono saltate e la prima riga
valida di un ID vince, come in `Favorites`. Il limite `MAX_RATINGS` è lo stesso delle identità note
(`TrackIdentityRegistry.MAX_IDENTITIES`). Si scrive solo quando il valore cambia.

**Backup.** `library.ratings` ricade nel namespace `library.` che `BackupKeys` considera dati utente:
viene esportato e ripristinato dal backup `.songlass` v1 (verificato da un test su `BackupKeys.kindOf`,
tipo `Plain`) e ricaricato da `AppGraph.restoreBackup` insieme agli altri repository. Limite dichiarato:
non è uno dei formati con rimappatura dei track-ID (come preferiti, cronologia o segnalibri), quindi un
ripristino su un altro dispositivo trasporta le righe ma non le rimappa sulle identità locali; quelle
righe restano inerti finché non esiste un formato dedicato (`ValueKind.Ratings` + chiave esatta in
`BackupKeys`), intervento fuori dal perimetro di questo incremento.

**Interfaccia nel menu del brano.** Nuova pagina `TrackMenuPage.Rating`, figlia della pagina principale
(azione «Valutazione», stella piena quando il brano è valutato) e raggiungibile direttamente
dall'indicatore del player. La pagina mostra cinque azioni stella, con stelle piene fino al valore
corrente, più «Nessuna valutazione» che azzera; il sottotitolo indica la valutazione attuale
(«Valutazione attuale: 4 di 5» oppure «Nessuna valutazione»). Indietro torna alla pagina principale,
il ritorno di sistema del foglio usa la stessa azione.

**Indicatore nel player.** Nella riga del titolo della pagina copertina (`NowPlayingScreen`) c'è una
riga compatta di cinque stelle, accanto al cuore dei preferiti. Mostra il valore memorizzato e apre la
stessa pagina «Valutazione»; è un unico pulsante con etichetta «Valutazione», valore letto come
«4 di 5» / «Nessuna valutazione», azione «Imposta valutazione». L'area di tocco è almeno 48×48 dp
mentre l'ingombro verticale resta quello della riga esistente (il cuore ha già un'area alta
48 dp), quindi le altezze del player non cambiano.

### Cambio categoria

**Comandi.** «Categoria successiva» e «Categoria precedente» sono due azioni della pagina principale del
menu del brano, cioè del menu che il player apre con «Altro» («…»); l'etichetta contiene il nome della
raccolta di destinazione («Categoria successiva: *Abbey Road*»). Le righe compaiono solo quando il
vicino esiste: nessuna riga che non fa nulla.

**Sorgente.** Il vicino si calcola dalla raccolta da cui è partita la coda
(`PlaybackController.context`), non dal brano corrente: un'aggiunta temporanea non cambia la categoria e
una coda senza contesto (ad esempio un segnalibro aperto fuori raccolta, o Shuffle All) non ha vicini.
La sostituzione della coda usa `playTracks`, quindi le vecchie aggiunte temporanee non seguono.

**Ordine di navigazione.** Lo stesso che mostrano già le schermate della libreria:

| Sorgente | Ordine | Vicino |
|---|---|---|
| Album | `MusicLibrary.albums`: titolo con chiave alfabetica minuscola, poi artista | album adiacente |
| Artisti | `MusicLibrary.artists`: nome con la stessa chiave; nomi mancanti in fondo | artista adiacente |
| Cartelle | `FolderSort` scelto (Nome, Aggiunte di recente, Più ascoltate) sulle cartelle di primo livello, figli nell'ordine della libreria, appiattite in pre-ordine | cartella adiacente, con tutto quello che contiene |
| Playlist utente | ordine dello scaffale (più recenti prima) | playlist adiacente, dalle tracce visibili |

La cartella annidata ha il genitore come vicino (pre-ordine): dopo «Gym» viene «Gym/Cardio», non una
cartella di primo livello. Le playlist utente vuote non sono raccolte riproducibili: vengono saltate e
non fanno da vicino. Preferiti, facet (anno, compositore, artista dell'album), playlist intelligenti e
un contesto assente non rientrano in questo ordine e non hanno comandi.

**Confini e casi senza vicino.** Non c'è avvolgimento: la prima raccolta non ha «precedente», l'ultima
non ha «successiva», una raccolta singola non ha né l'una né l'altra. Anche una raccolta non più
presente in libreria (rinominata, rimossa, filtro cambiato) non ha vicini.

**Posizione iniziale.** Si riparte dall'ultimo brano ascoltato in quella raccolta se è ancora presente
(memoria di sessione in `AppState`), altrimenti dalla prima traccia. La memoria viene aggiornata quando
si lascia una raccolta, non a ogni avanzamento, così non altera la coda corrente.

**Shuffle e ripetizione.** `playTracks` conserva la modalità di ripetizione corrente. Lo shuffle segue la
preferenza «mantieni shuffle alla selezione» esattamente come qualsiasi altra scelta: se è attiva la
nuova raccolta viene rimescolata con il brano scelto in testa, altrimenti l'ordine è quello della
raccolta. Nessuna modifica al motore di riproduzione e nessun nuovo stato persistente.

### Tre stili e accessibilità

Tutto passa da primitive già rese dai tre temi: il foglio azioni e le sue pagine (`ActionSheet`), le
icone (`AppIcon`, `AppIcons.Star`/`StarFilled`, `Next`/`Previous`), il cuore dei preferiti esistente.
Nessuna schermata contiene `if (stile == …)`; `designsystem` e i moduli `theme-*` non sono stati
modificati. I testi IT/EN vivono nel nuovo `composeResources/values*/ratings.xml` con soli segnaposto
posizionali `%1$s`.

Accessibilità: l'indicatore del player è un solo nodo con etichetta, valore e azione leggibili e area di
tocco ≥ 48 dp; le azioni del foglio sono righe standard, già navigabili e annunciate dai temi.

### Limiti

- Nessuna prova nativa o visiva: emulatore approntato dal Lead, QA nativa non eseguita in questo
  incremento; i tre stili non sono stati confrontati su schermo.
- Ripristino del backup su un altro dispositivo: le valutazioni viaggiano ma non vengono rimappate
  (vedi sopra).
- L'indicatore vive nella pagina copertina del player; le pagine Testi e Coda non lo mostrano.
- Nessuna nuova dipendenza; nessuna modifica a `CLAUDE.md`, `docs/ROADMAP.md`, `designsystem` o `theme-*`.
