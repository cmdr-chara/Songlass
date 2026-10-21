# Primo incremento visibile: player, Audio e coda

Data: **21 ottobre 2026**. Base remota: `main` a
`0d94b2543b92e893e35583b6fdc7de4a999fb499`, tree
`05ed45e5505a79f5e3583e57fb32362a7dbf1113`.

**Esito:** incremento implementato e compilato nei tre stili; contratti di dominio e
flussi di stato verificati automaticamente. **UI, animazioni e audio nativi non verificati.**
Il report appartiene allo stesso commit dei sorgenti descritti. Non è una release store.

## Cosa cambia per chi ascolta

| Percorso | Risultato |
|---|---|
| In riproduzione → Audio | Un riepilogo leggibile di file, elaborazione e uscita; ogni voce apre i dettagli già disponibili nello stesso pannello. |
| Audio → Equalizzatore / profili per uscita / ReplayGain / Passaggi tra brani | Si apre il controllo esistente. Indietro riporta alla pagina del player da cui si era partiti; EQ → AutoEQ mantiene i ritorni intermedi. |
| Barra utility del player | Timer mostra minuti residui o Fine brano; Testi, Coda e Altro restano raggiungibili anche sulle rispettive pagine. L'uscita mantiene nome e azione disponibili. |
| In riproduzione → Coda | Aggiunte temporanee e continuazione della raccolta sono distinte; conteggi, durata nota, file indisponibili e ripetizione hanno spiegazioni contestuali. |
| Coda → Salva i brani in coda | Si rivede una selezione stabile dei prossimi brani, poi si sceglie il nome. Il salvataggio lascia inalterati coda e pagina corrente e mostra Apri playlist. |
| Creazione/rinomina playlist | La conferma arriva prima della chiusura del dialogo; richieste annullate, sostituite o invalidate da restore continuano a essere rifiutate. |

EQ, profili, ReplayGain, transizioni, timer, testi e motore della coda **erano già presenti**.
Il lavoro li rende più raggiungibili e comprensibili; non introduce editor audio duplicati.
Il salvataggio dei prossimi brani è un nuovo percorso Songlass, non una funzione Poweramp
asserita senza evidenza. La [matrice di confronto](../research/poweramp-gap-analysis-2026-10-21.md)
distingue funzioni accessibili, nascoste/incomplete, mancanti e dipendenti da hardware.

## Ambito e scelte di frontend

Prima dell'implementazione sono stati letti `CLAUDE.md`, la roadmap, i report recenti,
lo studio Poweramp 1032 e i componenti di player, mini player, navbar, Home, libreria,
coda e impostazioni. Il gruppo completabile scelto è player → Audio/impostazioni → coda.
Home e libreria riusano i propri percorsi; non sono state riempite di nuovi collegamenti.

| Stile | Composizione implementata | Decisione derivata dalle reference |
|---|---|---|
| Liquid Glass | Gruppi inset opachi, separatori, valori su righe leggibili, Back esplicito; utility con icone ed etichette e selezione discreta | Separare contenuto e livello dei comandi; vetro negli strati dove ha già una funzione, mantenendo stabile la lettura |
| Material Glass | Gruppi tonali connessi, percorso audio numerato, azione Audio dominante, utility con forme connesse e stati tonali | Gerarchia, forma e colori semantici M3 Expressive; palette del telefono anche nell'header del pannello |
| Miuix | `OverlayBottomSheet`, gruppi, `BasicComponent` e pulsanti nativi della dipendenza 0.9.4; navigazione del pannello e proporzioni proprie | Raggruppamenti neutri, titoli e righe Xiaomi/Miuix, senza trasformare il pannello Apple con soli colori diversi |

Le nuove primitive di design system delegano la composizione ai tre stili. Il solo algoritmo
per distribuire le utility è condiviso: quattro colonne quando c'è spazio, due o una quando
larghezza e scala dei testi lo richiedono. Il contenuto dei pulsanti rimane specifico per stile.
Material non prende la tinta della copertina per la superficie Audio. Miuix usa il callback
di dismiss del pannello per chiudere, e un'azione Back distinta per tornare al riepilogo.

Il player misura prima i controlli alla loro altezza naturale, poi assegna un'altezza finita
a copertina/testi/coda. Se serve, l'intero contenuto può scorrere. La misura avviene nello
stesso passaggio di layout, senza aggiornare lo stato da `onSizeChanged` e spostare la
destinazione della copertina nella ricomposizione seguente. I numeri Material crescono con
la tipografia; i nuovi pulsanti hanno aree minime, ruolo, nome e stato selezionato.

Le preferenze Riduci movimento/trasparenza continuano a passare dagli host esistenti.
Non è stata modificata la ricetta ottica della navbar. Cerca Liquid separata, ponte,
trascinamento, minimizzazione e contratto `playerArtworkTarget` sono conservati nel codice.
**La nuova geometria del player richiede comunque fotogrammi nativi del morph:** la sola
conservazione del contratto non dimostra assenza di vuoti, duplicazioni o deriva laterale.

## Contratti funzionali e correzioni pertinenti

### Ritorno dalle impostazioni

`AppState.openPlayerSettings` conserva tab, profondità dello stack, pagina del player,
pane e oggetto della sessione di ricerca impostazioni. Apre la destinazione esistente con
il relativo focus. I ritorni annidati in AutoEQ rimangono ordinari fino al confine della
visita; il ritorno finale ripristina il contesto precedente. Riaprire dal mini player o
cambiare tab riconcilia la visita senza lasciare percorsi temporanei nello stack originale.
Una scansione che rimuove un album antenato corregge la profondità salvata. Una coda
diventata vuota non riapre un player vuoto. Il gate del restore resta applicato.

Le destinazioni Impostazioni in transizione conservano la propria sessione, pane e tipo
di ritorno; non leggono tutte la sessione globale appena cambiata. Back in un editor di
durata annulla prima la bozza. Il probe JVM verifica lo stato, mentre l'uso di quello stato
nelle composizioni animate è verificato solo da review e compilazione del frontend.

### Selezione della coda e playlist

`UpcomingQueue` proietta una copia della coda futura, **escludendo il brano corrente**.
Mantiene le sezioni contigue temporanea/raccolta e conta separatamente occorrenze,
disponibili, indisponibili e durate ignote. La somma include solo durate note e disponibili,
con saturazione sicura; è chiamata Durata nota, non tempo garantito fino alla fine
dell'ascolto. Ripeti uno/tutti hanno spiegazioni separate.

`QueuePlaylistSnapshot` conserva i brani disponibili nell'ordine della prima occorrenza.
La revisione dichiara quante ripetizioni e voci indisponibili sono escluse. L'avanzamento
della riproduzione non altera la selezione già revisionata. Prima di creare la playlist
sono ricontrollati scansione riuscita, accesso, assenza di caricamento/restore e identità
dei file. ID riciclati, associazioni ambigue o file mancanti respingono l'intera conferma,
con messaggio per ripartire dalla coda attuale. Le normali modifiche a tag/copertina che
mantengono l'identità del file non invalidano inutilmente la selezione.

Riordino e rimozione usano gli slot esistenti e non attraversano il confine dei segmenti.
Le azioni accessibili sono mantenute. Opzioni e revisione sono inline nella lista della
coda, evitando un overlay Liquid limitato all'altezza del suo viewport. Back chiude prima
opzioni/revisione/errori. L'esito del salvataggio offre Apri playlist senza auto-navigare.

### Conferma dei nomi

Il difetto trovato nel flusso esistente era causale: gli host chiudevano il prompt prima
di chiamare la conferma, invalidando il ticket che `AppState` doveva autorizzare. Liquid
e il ramo bottom sheet ereditato da Material permettono al prompt di gestire l'ordine;
le altre action sheet mantengono il comportamento precedente. Miuix applica lo stesso
ordine. Pulsante e azione Done della tastiera condividono un helper con controllo
visibilità, nome non vuoto e trim.

`confirmPlaylistName` centralizza la mutazione reale, mentre lo stato del prompt usa
uguaglianza referenziale: anche una nuova richiesta con contenuto uguale invalida quella
precedente. Il callback usa il prompt vivo; la copia usata per l'animazione di uscita non
autorizza mutazioni. Nessun controllo di annullamento, generazione restore o identità è rimosso.

## Ricerca visiva e provenienza

La [selezione privata](../../references/platform-study-2026-10-21/README.md) contiene **14
immagini** con manifest, URL pagina/asset, versione attribuibile e SHA-256 verificati.
Include schermate intere, dettagli dei controlli e tavole chiare/scure dove disponibili.

- Apple Music e Impostazioni: guida ufficiale **iOS 26**, pagine fissate alla versione;
  HIG e sessione WWDC ufficiale per materiali e struttura.
- Google: documentazione M3 Expressive, composizione ufficiale di lancio Android 16 e
  schermate Pixel del rollout di settembre 2025. Quick Settings non viene chiamato
  schermata dell'app Impostazioni; il composito promozionale non è una cattura singola.
- Xiaomi: supporto Xiaomi 14T con build non dichiarata; la pagina cinese ufficiale
  identifica HyperOS 4 e il solo asset così etichettato è un poster promozionale File
  Manager. La pagina globale consultata rimane HyperOS 3. Nessuna coppia verificata di
  Impostazioni HyperOS 4 su dispositivo è disponibile.
- Miuix: tavole del progetto indipendente a commit fissato, non catture ufficiali Xiaomi.
  SukiSU: cattura utente v4.2.0 in un issue del progetto, su OnePlus, con font personalizzato.

Le coppie della stessa schermata Apple/Pixel in chiaro/scuro non sono disponibili nella
selezione. La tinta della copertina non è classificata come modalità scura. Nessun codice
o asset di queste app è copiato nel prodotto; le immagini restano materiale privato di studio.

## Verifiche eseguite sul candidato

Comando Gradle finale, con JDK 17.0.20.1+1, Gradle 9.8.1 e dipendenze già in cache:

```sh
./gradlew :core:testAndroidHostTest :designsystem:testAndroidHostTest \
  :androidApp:assembleDebug :androidApp:lintDebug \
  :shared:compileKotlinIosArm64 --offline
```

Nell'ambiente il comando è passato attraverso un wrapper esterno al repository che
seleziona toolchain e cache locali. La prima esecuzione confinata aveva fallito per il
socket locale di lock Gradle; l'esecuzione offline con quel vincolo rimosso è riuscita.
Non sono stati modificati build script, versioni o dipendenze del progetto.

| Controllo | Esito e limite |
|---|---|
| Core Android host | **891 test /115 suite**, 0 failure/error/skipped; 12 nuovi test per proiezione e selezione della coda. Eseguiti nel gate integrato; nel comando finale il core invariato risulta UP-TO-DATE. |
| Design system Android host | **36 test /4 suite**, 0 failure/error/skipped; eseguiti nel comando finale. |
| Android lint debug | **0 errori, 0 fatal, 19 warning**; stesso conteggio della base, non zero warning. |
| Android debug | APK compilato dopo le ultime modifiche del frontend. Nessuna installazione corrente. |
| Shared iOS Arm64 | Compilazione passata, compresi i moduli tema modificati. Non è una build firmata né un'esecuzione iPhone. |
| Probe JVM mirato sul vero AppState/AppGraph | **22/22 passati**: 10 nomi/annullamento/restore, 3 salvataggi coda e 9 percorsi player/impostazioni. Nessun renderer o tastiera nativa. |
| Asserzioni statiche del probe | **12/12 passate**, cablaggio/ordine delle callback e rami del prompt. Sono controlli del sorgente, distinti dai 22 casi eseguiti. |
| Diff, risorse e reference | Whitespace controllato; XML IT/EN e argomenti coerenti; 14 immagini corrispondenti ai manifest/checksum. |
| Contenuto APK | 23 file DEX; nessun percorso `references/`, `test-media/`, studio Poweramp o nuovo archivio visuale nei nomi delle entry ZIP. Non è un audit generale del contenuto binario. |

Il gate finale è **incrementale offline**, con cache di configurazione: `BUILD SUCCESSFUL`
in 1m16s, 226 task (79 eseguiti, 147 up-to-date). Non ripete il gate release pulito della
fase precedente. Nessun APK release/AAB di questo incremento è stato costruito.

APK debug: **54.162.876 byte**, SHA-256:

```text
83d60b49698d8bb4a36cbbba909a6c91665445186d25eefe86617216e80dd422
```

[Evidenze del candidato](evidence/player-discovery-2026-10-21/README.md): log Gradle,
riepilogo test/lint/artefatto, identità dei sorgenti modificati, risultati dei 22 scenari,
condizioni e fixture del probe. Il probe compila i sorgenti reali correnti di AppState,
AppGraph, SampleLibrary e UpcomingQueue; usa binari di produzione già compilati per
tipi di supporto invariati, FakeAudioPlayer e MusicSource in memoria. Non è una rebuild
pulita dell'intero shared e non esercita DSP, servizi Android o rendering Compose.

## Verifica nativa e confronti prima/dopo

La fattibilità è stata controllata: nessun `/dev/kvm`, nessun render node GPU e
`adb devices -l` senza dispositivi. Il tentativo storico dell'AVD API 34 in software
aveva incontrato ANR di sistema e Songlass; la causa dell'ANR dell'app non è isolata.
Non è stata effettuata un'altra installazione su un runtime inutilizzabile, né sono
state scambiate vecchie schermate per quelle di questo candidato.

| Stile | Chiaro prima/dopo | Scuro prima/dopo | Testo grande / transizioni |
|---|---|---|---|
| Liquid Glass | Non disponibile | Non disponibile | Da verificare sul commit corrente |
| Material Glass | Non disponibile | Non disponibile | Da verificare sul commit corrente |
| Miuix | Non disponibile | Non disponibile | Da verificare sul commit corrente |

**Le immagini in references sono riferimenti esterni, non prove del risultato Songlass.**
Compilazione, lint, probe JVM e review sorgente non sostituiscono screenshot, TalkBack,
ascolto o misure di fluidità.

Alla disponibilità di un dispositivo: installare l'APK corrente con aggiornamento che
conservi i dati, registrare commit e SHA del file installato, provare Audio/dettagli/chiusura,
EQ → AutoEQ → ritorno, ReplayGain/crossfade, timer e coda/salvataggio/apertura playlist.
Ripetere nei sei aspetti, con testo grande e preferenze di movimento/trasparenza; acquisire
fotogrammi intermedi del morph copertina e della transizione dalle impostazioni.
Restano inoltre le checklist native storiche di processo/SAF, Bluetooth/USB/Auto e qualità
sonora. iOS reale rimane rimandato per scelta dell'utente.

## Pubblicazione e limiti

Pubblicazione autorizzata sulla sola `main` privata, come figlio della base remota indicata,
con autore/committer `249489759+cmdr-chara@users.noreply.github.com`, senza force-push o
riscrittura. Il mirror locale aveva gli stessi blob applicativi della base, ma non tutti
i media/reference pubblicati: il tree remoto è la base della pubblicazione e conserva
tutti i file privati preesistenti, senza interpretarli come cancellazioni.

Roadmap e `CLAUDE.md` aggiornati prima della pubblicazione. Nessuna dipendenza nuova,
modifica del motore audio, promessa bit-perfect, distribuzione di reference o musica,
firma di produzione o modifica della visibilità. La fase V1 resta **implementata e
verificata automaticamente, con completamento visivo/nativo aperto**.
