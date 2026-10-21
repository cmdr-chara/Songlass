# Percorso audio, uscite e concorrenza — 21 ottobre 2026

Base remota: `350601bda215381e8cc3efe2e1977ce46e878e48` (coda temporanea).
Incremento dei blocchi 5–6 con correzioni integrate ai confini dei blocchi 2–4.
Nessuna dipendenza aggiunta, nessun nuovo servizio, nessuna modifica ai file audio.

## Stato e prove

**Implementato e verificato automaticamente:** 553 test core / 65 suite, zero
fallimenti, errori o test saltati; lint Android zero errori / 17 warning; shared
Kotlin iOS Arm64 e APK debug compilati. Il gate è stato eseguito dopo l'integrazione
del controllo nativo dell'avanzamento, non soltanto sui checkout separati.

```bash
./gradlew -q :core:testAndroidHostTest :androidApp:lintDebug :shared:compileKotlinIosArm64 :androidApp:assembleDebug
```

APK: 51.212.442 byte; SHA-256
`7899a0f476d72539b0b032679500581b8f577eb24de3d35d12406d468b20031a`.
Log e conteggi locali: `evidence/env/audio-final-gate.log`, `audio-final-result.json`.
37 test in più rispetto all'incremento coda: 18 per dati audio, EQ, riconnessione e
limiti della transizione; 11 per comandi concorrenti con avanzamenti/fini accodati;
8 per notifiche di scollegamento ritardate e riconnessione.

**Non verificato realmente nell'app né su hardware:** le nuove schermate, il formato
osservato sui decoder reali, il cambio effettivo di uscita e il suono delle transizioni.
L'unico AVD API 34 avviato in questa sessione, privo di KVM/GPU, ha prodotto ANR di
System UI/processo di sistema, timeout UI e ANR PlaybackService prima di una UI
Songlass utilizzabile. È stato arrestato; le due catture diagnostiche non sono prove
di UI dell'app. Non è stata isolata la causa dell'ANR Songlass. Vedi anche il report
del blocco 3. iOS Arm64 significa compilazione, non esecuzione su iPhone.

## Contratto File → Elaborazione → Uscita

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

## Profili di uscita e volume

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

## Difetti corretti durante revisione e integrazione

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

## Checklist nativa ancora aperta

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
