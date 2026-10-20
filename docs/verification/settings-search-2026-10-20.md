# Ricerca nelle impostazioni — 20 ottobre 2026

Implementazione del blocco 1 della [roadmap corrente](../ROADMAP.md), a partire da
`a8318a446a3bb55e84257131d55d3c786091b2dc`.

Nota di aggiornamento: il blocco 1 è stato poi integrato con la PR #1. Le descrizioni
dell’editor e dello stato di bozza qui sotto sono storiche; l’ultima sezione documenta
i cambiamenti del blocco 2 e rimanda alle verifiche correnti. La QA nativa resta aperta.

## Perché questo blocco

Songlass possiede già ReplayGain, EQ e AutoEQ, profili per uscita, crossfade personalizzato,
filtri della libreria, backup e tre stili. Il problema affrontato è trovare il controllo corretto
senza ricordare in quale sottopagina si trova. Non vengono aggiunti un secondo motore audio,
una nuova fonte testi o una nuova dipendenza.

La ricerca è locale. Il core indicizza solo titoli, sinonimi e percorsi forniti dalla UI;
non riceve storage, player, client di rete o callback che modificano preferenze.

## Reference consultate e decisioni

- Lo [studio Poweramp 1032](../research/poweramp-2026-10-20.md) resta il riferimento funzionale.
  Sono state ispezionate in particolare le catture
  [impostazioni principali](../../references/poweramp/study-2026-10-20/31-settings-root.png) e
  [crossfade](../../references/poweramp/study-2026-10-20/43-crossfade-settings-01.png).
  La prima rende riconoscibile l’accesso alla ricerca; la seconda distingue transizioni manuali
  e automatiche, che rimangono il successivo blocco audio della roadmap.
- Le [note ufficiali Poweramp build 925](https://forum.powerampapp.com/files/file/77-poweramp-build-925-uniapk/)
  documentano la ricerca nelle impostazioni. È stata usata come riferimento di scoperta delle funzioni,
  conservando la navigazione e i componenti propri di Songlass.
- Consultate anche le immagini ufficiali di [libreria](https://powerampapp.com/g/library-1-4.png),
  [player](https://powerampapp.com/g/main-screen-1-4.png) ed
  [EQ parametrico](https://powerampapp.com/g/eq-parametric-2.png).
- Le Apple HIG su [ricerca](https://developer.apple.com/design/human-interface-guidelines/search-fields)
  e [scorrimento](https://developer.apple.com/design/human-interface-guidelines/scroll-views)
  guidano risultati immediati, contesto leggibile e spostamento minimo verso il bersaglio.

Non sono copiati codice o asset di Poweramp. Liquid Glass usa il proprio gruppo arrotondato,
Material Glass la propria superficie tonale e Miuix i componenti nativi Card/BasicComponent.
Ogni risultato mantiene titolo, percorso e valore corrente senza un limite fisso di righe.

## Copertura

| Area | Destinazioni ricercabili | Valore mostrato |
|---|---|---|
| Aspetto | Stile interfaccia, aspetto chiaro/scuro/sistema, stile copertina | Scelta attuale |
| Riproduzione | Ripresa al ricollegamento, ReplayGain, crossfade, durata crossfade personalizzata | Attivo/disattivo, modalità o ms esatti |
| Testi | AMLL | Attivo/disattivo; risultato escluso se non supportato |
| Accessibilità | Riduci movimento, Riduci trasparenza | Preferenza effettiva, indicando l’imposizione del sistema |
| Equalizzatore | EQ, preset, profili per uscita, correzione cuffie | Attivazione, preset, richiamo automatico, profilo |
| Libreria | Durata minima, cartelle escluse | Soglia e numero di cartelle |
| Pagine | Personalizza Home, backup, informazioni | Percorso, senza valore inventato |

Sono 19 bersagli stabili. Titoli e percorsi visualizzati seguono la lingua della UI, mentre
i sinonimi italiani e inglesi rimangono ricercabili in entrambe le lingue. La normalizzazione
gestisce maiuscole, accenti latini anche decomposti, spazi e punteggiatura. Tutte le parole
della ricerca devono corrispondere; titoli esatti precedono prefissi, sinonimi e percorsi.
Le unità brevi come `ms` non corrispondono a lettere casuali all’interno di altre parole.

| Query della roadmap | Destinazione principale |
|---|---|
| `ms` | Editor della durata personalizzata |
| `crossfade` | Scelte di crossfade; anche la durata personalizzata è rintracciabile |
| `cuffie` | Correzione cuffie, con ripresa al ricollegamento e profili per uscita tra gli altri risultati |
| `testi` | AMLL, quando disponibile |
| `normalizzazione` | ReplayGain |

## Navigazione e modifica dei valori

- Il campo è nella pagina principale delle impostazioni. Una ricerca vuota conserva le categorie;
  una ricerca senza corrispondenze mostra un messaggio e un suggerimento espliciti.
- Il risultato apre la pagina proprietaria, compone l’elemento lazy e rivela il controllo preciso,
  anche quando è annidato in un gruppo. L’evidenziazione dura 2,5 secondi e aggiunge un’indicazione
  semantica localizzata senza attivare il controllo o spostare il focus della tastiera.
- Le misure del bersaglio includono la parte fuori schermo, evitando errori dovuti al clipping.
  Un controllo più alto della finestra viene allineato all’inizio. Riduci movimento elimina
  l’animazione dello scorrimento di rivelazione.
- Indietro conserva query e posizione dei risultati, sia nelle sottopagine interne sia tornando
  da EQ, libreria, Home, backup e informazioni. Le etichette di ritorno indicano i risultati.
- Una richiesta interrotta da Indietro viene eliminata quando si torna dalla pagina esterna;
  anche una nuova query invalida il vecchio bersaglio. Non viene riprodotto uno scorrimento obsoleto
  entrando successivamente nella stessa pagina dalla navigazione ordinaria.
- I valori sono letti dallo stato corrente, non da una copia nell’indice. Cercare/aprire un risultato
  non modifica preferenze, non avvia audio, non importa/esporta file e non scarica profili AutoEQ.
- L’editor crossfade preesistente conserva il proprio draft e il salvataggio esplicito. Se aperto
  dal risultato `ms`, Salva/Indietro riportano ai risultati; il normale percorso da Riproduzione
  continua a tornare a Riproduzione. Non cambiano validazione, limiti o motore audio.
- Query e posizione sono stato di navigazione della sessione, non nuove preferenze persistenti.

## Verifiche di compilazione e test

Ambiente Linux isolato con JDK 17, Gradle 9.8.1, Android SDK 37 e le versioni già fissate
dal repository. Toolchain e cache locali non sono incluse nel commit.

| Verifica | Risultato |
|---|---|
| `:core:testAndroidHostTest` | 420 test in 54 suite; zero errori, fallimenti o test saltati |
| Nuova suite `SettingsSearchTest` | 11 test passati: query richieste, due lingue, ranking, accenti, parole multiple, disponibilità, vuoti, duplicati e determinismo |
| `:androidApp:lintDebug` | Passato; zero errori, 17 avvisi in file non modificati |
| `:shared:compileKotlinIosArm64` | Passato; task eseguito, non saltato |
| `:androidApp:assembleDebug` | Passato sullo stato finale del codice |
| `git diff --check` | Passato |

Comando richiesto dal progetto:

```bash
./gradlew -q :core:testAndroidHostTest :androidApp:lintDebug :shared:compileKotlinIosArm64
```

Il controllo combinato è stato ripetuto dopo le correzioni finali della navigazione.
APK debug verificato: SHA-256
`39ed1c21c169ef498bdca8b7950a828475d3e2792242a96b05bc07eae779f5d9`.

È stata eseguita anche una revisione statica separata della navigazione, della corrispondenza
tra bersagli ed elementi lazy e dell’assenza di effetti sulle preferenze. La revisione ha individuato
e corretto la richiesta di rivelazione obsoleta descritta sopra.

## Verifiche runtime

È stata tentata una verifica nativa con un AVD isolato: Android 14 / API 34 AOSP x86_64,
720 × 1600, 320 dpi, 2 GB RAM e due CPU virtuali. L’host non espone KVM; CPU e GPU
sono emulate in software con SwiftShader. Non è un ambiente per misure di prestazioni.

| Passaggio | Esito osservato |
|---|---|
| Avvio Android | Completato; `sys.boot_completed=1` dopo circa 6,5 minuti |
| Installazione APK finale | `adb install` terminato con `Success` |
| Avvio MainActivity | Comando accettato; Home successivamente visibile sotto i dialoghi di timeout |
| Stabilità dell’ambiente | Non sufficiente: dialoghi di mancata risposta del processo system, di System UI e dell’app |
| Ispezione UI / catture dei risultati | Bloccata; nessuna cattura dei risultati utilizzabile per convalidare la funzione |

Il log registra ANR ripetuti di `com.android.phone` e un ANR di Songlass con motivo
`executing service dev.cmdrchara.songlass/.playback.PlaybackService`; il primo frame dell’app
arriva dopo circa 1 minuto e 22 secondi. Nel log acquisito non risultano eccezioni fatali
né stack applicativi che identifichino la nuova ricerca. I timeout diffusi sono compatibili
con un emulatore fortemente rallentato, ma **non dimostrano l’assenza di problemi nell’app**.
Il tentativo è stato interrotto dopo le prove di recupero e l’AVD è stato arrestato.

Di conseguenza, build, test del core e revisione statica passati non vengono presentati come
una verifica UI passata. La proposta resta in bozza finché non vengono completati almeno
questi controlli su un emulatore accelerato o un dispositivo:

- [ ] Query `ms`, `crossfade`, `cuffie`, `testi`, `normalizzazione` nei tre stili, con controllo
  disponibile visibile e bersaglio evidenziato senza attivazione involontaria.
- [ ] `ms`: annullare un draft, rifiutare `249`, salvare esattamente `1250`, tornare ai risultati
  con valore aggiornato e ripristinare il valore iniziale.
- [ ] Indietro da sottopagine e pagine esterne conserva query e posizione della lista;
  anche un ritorno molto rapido non ripete un vecchio scorrimento nell’accesso successivo.
- [ ] Ricerca vuota, nessuna corrispondenza e pulsante Cancella; etichette e breadcrumb in italiano
  e inglese, chiaro/scuro, caratteri grandi e Riduci movimento.
- [ ] TalkBack: singola azione per risultato, percorso/valore leggibili, controllo raggiungibile,
  annuncio del bersaglio e nessun focus trasferito a pagine uscenti.

## Limiti e lavoro successivo

- TalkBack/VoiceOver e hardware reale richiedono una verifica dedicata. La semantica dei risultati,
  il testo a capo e la segnalazione del bersaglio sono implementati; non equivalgono da soli
  a una certificazione di accessibilità.
- iOS conserva la demo con player silenzioso già presente. AMLL viene escluso dalla ricerca;
  la pagina backup mantiene il proprio messaggio per le azioni non disponibili. Nessuna capacità
  audio iOS nuova viene dichiarata da questo lavoro.
- Non sono verificate qualità audio, latenza, prestazioni GPU o comportamento Bluetooth/USB.
  Questa modifica non cambia il motore di riproduzione.
- Il prossimo blocco rimane la rifinitura dei controlli in ms e la separazione delle transizioni
  automatiche/manuali. Ripresa per traccia, segnalibri, coda temporanea e informazioni audio
  restano nei rispettivi blocchi, senza ricreare EQ, AutoEQ o ReplayGain già implementati.

## Aggiornamento dopo il blocco 2 (20 ottobre 2026)

Il blocco iniziale è stato integrato in `main` con la PR #1, commit
`a795b8bdb55ff17370a9e519e0ee032cceca5604`. Gli esiti e i timeout riportati sopra
restano evidenze di quella versione, non verifiche della nuova UI.

Il blocco 2 porta l’indice a **20 bersagli** aggiungendo la transizione manuale. Entrambi
i valori crossfade compaiono nei risultati e aprono un editor nella pagina Riproduzione;
la vecchia sottopagina dedicata è stata rimossa. La bozza vive nella sessione di navigazione,
anche se l’elemento esce dalla lista composta. Salva/Annulla chiudono l’editor; Indietro
prima scarta la bozza e poi ritorna ai risultati conservati. Una richiesta già consumata
non riapre l’editor dopo la chiusura. Ricerca e preset non persistono alcun valore.

I target crossfade sono esclusi dalla ricerca quando il player non li supporta; la demo iOS
mostra i valori non modificabili con una spiegazione. I controlli dei tre look restano condivisi
tramite le rispettive primitive. La revisione statica indipendente di questa integrazione
non ha individuato difetti; non sostituisce le prove native ancora aperte della checklist.

Verifiche correnti, prove audio e limiti: [report del blocco 2](playback-transitions-2026-10-20.md).
Il prossimo blocco funzionale è ora ripresa per traccia e segnalibri.
