# Roadmap e audit complessivo — verifica finale del 21 ottobre 2026

## Esito e confine del risultato

Gli **otto blocchi della roadmap** sono stati affrontati, completando i contratti di codice
realizzabili e documentando le decisioni rinviate. Il blocco 3 originale `4640c643` è stato
verificato per primo, riparato e sottoposto al gate integrato. Dopo il consolidamento Android
è stata eseguita una **seconda fase distinta di audit**, con **14 incrementi correttivi**,
review indipendenti, test causali e ripetizione delle regressioni. I 19 commit funzionali
sono pubblicati sul `main` privato; la chiusura documentale e una pulizia non funzionale
del compilatore sono conservate nel commit che contiene questo report.

La regressione finale pulita passa **879 test core +36 design system**, senza fallimenti,
errori o test saltati; lint **0 errori /19 warning**, compilazione shared iOS Arm64,
APK debug, APK release minificato e AAB. Le **29 prove JVM del vero AppGraph** passano sullo
stesso identico core compilato. Non sono somme dei risultati storici dei singoli incrementi.

**Non è una certificazione nativa né una release pronta per lo store.** Il solo tentativo
su AVD ha installato la build del blocco 3, ma ANR di sistema e dell'app hanno impedito
l'uso di Songlass. La causa dell'ANR dell'app non è stata isolata. Nessuna schermata
Songlass utilizzabile, ascolto su hardware, prova Android Auto o esecuzione iPhone è stata
ottenuta. L'intera matrice dei tre stili nelle due modalità di aspetto rimane aperta.

Riferimenti di lettura: [roadmap corrente](../ROADMAP.md),
[inventario completo dell'audit](product-audit-2026-10-21.md),
[contesto del progetto](../../CLAUDE.md). Le milestone storiche nei report sono conservate,
senza attribuire loro prove successive.

## Stato degli otto blocchi

| Blocco | Risultato implementato e verificato automaticamente | Limite ancora aperto |
|---|---|---|
| 1 — Ricerca impostazioni | Indice IT/EN, destinazione/scroll/evidenziazione, ritorno ai risultati e valori correnti; navigazione e focus riesaminati | Ricerca e tastiera nei tre look, testo grande, TalkBack e UI chiara/scura |
| 2 — Riproduzione | Automatico/manuale separati, millisecondi esatti, cancellazione e generazioni; ulteriori correzioni focus, Stop/Play e intenti asincroni | Esecuzione overlap Media3, ascolto gapless/crossfade, focus e uscite reali; fade Play/Pausa/Stop/seek rinviati |
| 3 — Ripresa e segnalibri | Punti indipendenti per identità, file mancanti/ID riciclati, fine e seek, backup, guasti e callback obsolete | Due file lunghi dopo riavvio/uccisione processo, interazioni e backup Android end-to-end |
| 4 — Coda temporanea | Segmento temporaneo, ritorno esplicito/automatico, ordine, shuffle/repeat, slot distinti e continuità dopo Stop | UI/Auto/audio; stato temporaneo di sessione, senza ripristino esatto dopo process death |
| 5 — Informazioni audio | File → Elaborazione → Uscita, dati realmente osservabili e valori sconosciuti espliciti | Uscite e cambi route fisici; nessuna promessa bit-perfect o di formato hardware non osservato |
| 6 — Audio per dispositivo | Profili/binding/fallback, reconnect annullabile, EQ import revisionabile e batch coerenti | BT/USB/cuffie, picchi/volume e ascolto; boost ReplayGain, limiter e politiche head unit rinviati |
| 7 — Libreria/statistiche | Facet, layout album, salto alfabetico, criteri nuovi ascolti, playlist robuste, identità persistenti, testi importati protetti | Performance Android, UI grandi librerie, process death, provider e integrazione Auto |
| 8 — Consolidamento Android | Licenze/versione, backup cloud/D2D escluso, recupero tag conservativo, bozze store/privacy, release R8 e ispezione artefatti | Runtime, firma di produzione, titolare/contatto/privacy pubblica e account/canale store |

Report originari: [ricerca](settings-search-2026-10-20.md),
[transizioni](playback-transitions-2026-10-20.md),
[ripresa/segnalibri](track-resume-bookmarks-2026-10-21.md),
[coda](temporary-queue-2026-10-21.md), [audio](audio-path-output-2026-10-21.md),
[libreria](library-options-2026-10-21.md),
[registro identità](track-identity-registry-2026-10-21.md),
[consolidamento Android](android-release-readiness-2026-10-21.md).

## Seconda fase: difetti corretti e benefici

L'inventario ha coperto Home, libreria e categorie, Cerca, impostazioni/sottopagine,
player/coda/testi, segnalibri, EQ/AutoEQ, playlist, statistiche, backup, tag/recovery,
Informazioni/licenze, widget, sessione e ingressi esterni. Dove il runtime non era
disponibile, la prova è dichiarata sorgente o JVM, mai end-to-end Android.

| Incremento | Correzione e contratto utile | Prova principale |
|---|---|---|
| 1 | Statistiche persistite insieme prima dello stato; meno liste/set temporanei nei facet | Guasto riprodotto, test e benchmark prima/dopo: [report](history-library-performance-2026-10-21.md) |
| 2 | Copertine legate a identità e disponibilità; widget aggiornati in ordine; artwork con tap accessibile | Concorrenza, revisioni e AppGraph: [report](artwork-widget-audit-2026-10-21.md) |
| 3 | M3U con abbinamenti univoci, ambiguità/omissioni visibili e inventario completo; playlist in batch | 22 test nuovi: [report](playlist-import-audit-2026-10-21.md) |
| 4 | Slot coda non riutilizzati, repeat/shuffle di proprietà del core, scan condivisa non cancellata dal primo browser | Regressione Repeat One riprodotta e corretta; AppGraph: [report](external-controls-audit-2026-10-21.md) |
| 5 | Export smart revisionabile, bozze protette, pagine mancanti recuperabili, periodo statistico aggiornato, indice condiviso | Guasti/bozze/lookup e misure: [report](library-flows-audit-2026-10-21.md) |
| 6 | Testi importati associati al file verificato; legacy conservato e ricollegato esplicitamente; grant e picker con proprietario | 52 test nuovi, scan/restore concorrenti AppGraph: [report](imported-lyrics-identity-2026-10-21.md) |
| 7 | Durate M3U decimali, percorsi assoluti osservati, volumi non confusi; export one-shot e interruzioni recuperabili | 19 test nuovi: [report](playlist-interoperability-follow-up-2026-10-21.md) |
| 8 | Mini player adattabile al testo, widget con controlli da almeno 48dp, Home vuota recuperabile, artista raggiungibile, focus corretto | Review e gate; 216 casi widget compilati/non eseguiti: [UI](ui-accessibility-audit-2026-10-21.md), [Cerca](search-focus-2026-10-21.md) |
| 9 | AutoEQ parser sequenziale limitato, preparazione fuori dalla UI e revisione della destinazione prima di applicare | 24 test nuovi e replay identico del parser: [report](equalizer-import-2026-10-21.md) |
| 10 | Ogni export backup possiede un payload immutabile: vecchi risultati non scrivono un nuovo archivio | Quattro test one-shot preservati, review lifecycle: [report](backup-picker-audit-2026-10-21.md) |
| 11 | Restore con barriera sincrona, ticket, preparazione senza mutare lo store, commit unico e pubblicazione coerente | 14 test core nuovi, sei casi AppGraph aggiuntivi: [report](restore-mutation-audit-2026-10-21.md) |
| 12 | Focus perso durante overlap pausa entrambe le voci; Stop/Play conserva la coda; risultati vecchi non superano nuovi comandi | 12 test core nuovi; probe Media3 compilati: [report](audio-overlap-stop-follow-up-2026-10-21.md) |
| 13 | Recupero permessi con scelta esplicita; richieste vocali attendono la scansione e rispettano la revisione del comando | Quattro test policy; API Android ancora aperte: [report](permission-voice-audit-2026-10-21.md) |
| 14 | Home ed EQ persistono ogni gesto in un batch prima di pubblicare lo stato; errori recuperabili e retry | 13 test causali con guasti dopo modifiche reali: [report](ordinary-persistence-audit-2026-10-21.md) |

Le aggiunte sono state scelte per recupero dagli errori, correttezza dei dati e uso quotidiano.
Non sono stati aggiunti nuovi servizi esterni, dipendenze o copie di asset delle reference.
Le integrazioni UI usano le primitive dei tre design system e stringhe IT/EN. La revisione
dei sorgenti non dimostra contrasto, fluidità o assenza di clipping visivo a runtime.

## Gate finale e riproducibilità

Ambiente locale: Linux, JDK 17.0.20.1, Gradle 9.8.1, Android compile SDK 37, target 36,
min 33. I valori del progetto non sono stati aumentati per nascondere warning. Solo il
coordinatore ha eseguito Gradle, evitando build concorrenti sullo stesso output.

Il wrapper locale `toolchain/run-gradle.sh` configura SDK/JDK/cache della sandbox e invoca
il wrapper del progetto. Il comando finale è equivalente al gate richiesto più design
system, pulizia e pacchetti di release:

```sh
./gradlew -I /tmp/songlass-build-output-29795b3.init.gradle \
  --no-build-cache --console=plain clean \
  :core:testAndroidHostTest :designsystem:testAndroidHostTest \
  :androidApp:lintDebug :shared:compileKotlinIosArm64 \
  :androidApp:assembleDebug :androidApp:assembleRelease :androidApp:bundleRelease \
  '-Dorg.gradle.jvmargs=-Xmx2g -Dfile.encoding=UTF-8' \
  -Pkotlin.daemon.jvmargs=-Xmx1g -Pkotlin.incremental=false
```

L'init script **locale, fuori dal repository** sposta soltanto gli output, non sorgenti,
dipendenze o impostazioni distribuite:

```groovy
allprojects {
    layout.buildDirectory.set(new File("/tmp/songlass-build-29795b3", project.name))
}
```

| Controllo osservato | Esito |
|---|---|
| Gate pulito senza build cache | Exit 0, `BUILD SUCCESSFUL in 4m 39s`; 320 task, 285 eseguiti e 35 up-to-date |
| Core | 879 test /114 suite; 0 failure, error, skipped |
| Design system | 36 test /4 suite; 0 failure, error, skipped |
| Lint debug | 0 errori, 0 fatal, 19 warning |
| Shared iOS Arm64 | Compilazione riuscita; nessuna esecuzione iOS |
| Android debug | APK prodotto; probe debug compilati, non eseguiti |
| Android release | R8, riduzione risorse, APK unsigned e AAB riusciti; lint vital passato |
| Stabilità degli input | 566 file di input con gli stessi SHA-256 prima e dopo il gate |
| Prove AppGraph | 29/29 passate su core e sorgenti identificati; core byte-identico al gate finale |

Provenienza: `evidence/env/final-clean-gate1.log`,
`evidence/env/final-clean-gate1/result.json`, XML originali di core/design system e lint,
`evidence/env/final-clean-gate1-sources.json`,
`evidence/final-artifacts-2026-10-21/frozen-inputs.json`.
SHA-256 del core compilato:
`a2897cc8579a77e1af91def874e0c0ab8340dbf3c36f4a912244b0f767744c29`.
SHA-256 dell'inventario dei 566 input:
`2a0b9cd209c9c5b7281b6c3bbd04686d14c0b2f6ee352c5bc078dcbe9a357a45`.

La sola modifica di codice successiva al commit funzionale `5fdb5499`, già compresa nel
gate finale, è una safe call ridondante rimossa dopo il ramo che esclude null nella
conferma di eliminazione playlist smart. Nessun test viene ignorato o indebolito.

### Cosa provano i 29 casi AppGraph

Il runner compila i veri `AppGraph.kt` e `SampleLibrary.kt` con il registro identità e il
core compilato del gate. Usa una sorgente musicale controllata, store in memoria con
guasti e `FakeAudioPlayer`; soltanto il factory AutoEQ di piattaforma non esercitato è
sostituito per la compilazione. Condizioni, sorgenti congelati e log:
`evidence/appgraph-jvm-2026-10-21/audit2-persistence-879/`.

I casi coprono scan condivise/cancellate/fallite, raccolte vuote valide, permessi revocati,
registro e migrazioni fallite, risultati obsoleti, tag e prefetch, artwork, testi associati
durante scan/restore, preview backup rivalidata prima dello snapshot, gate prima delle
mutazioni, callback tra commit e pubblicazione, caller cancellato, snapshot/commit falliti
e perdita del permesso durante staging. Pausa resta disponibile durante restore.

Questo dimostra i confini di integrazione del codice condiviso con dipendenze controllate.
Non esegue Activity, renderer Compose, Media3 audio, provider SAF, SharedPreferences su
disco, NSUserDefaults, Android Auto o API di focus/permesso reali.

### Warning conservati e valutati

| Warning lint | Numero | Valutazione |
|---|---:|---|
| UseKtx | 10 | Suggerimenti di stile preesistenti; non sostituire alla cieca chiamate di cui serve l'esito Boolean |
| RedundantNamespace | 2 | Namespace ridondanti nelle risorse splash; nessun errore di risoluzione |
| SetTextI18n | 2 | Testo nascosto `Mg` usato per misurare i widget, non etichetta mostrata all'utente |
| ApplySharedPref | 1 | Restore usa intenzionalmente commit fuori dal main thread per osservare fallimento/rollback |
| OldTargetApi | 1 | target 36 conservato; adeguamento store futuro richiede la propria verifica |
| SwitchIntDef | 1 | Callback Media3 agisce su Ready/Ended; Idle/Buffering non richiedono quella azione |
| UnclosedTrace | 1 | Tracer Compose debug separa apertura/chiusura nei callback dell'interfaccia |
| ExportedService | 1 | MediaLibraryService esposto intenzionalmente per browser/sessione/Android Auto |

Non sono state aggiunte soppressioni per far risultare verde il gate. Il log conserva anche
le deprecazioni del toolchain e i warning Kotlin: build riuscita non significa zero warning.

## Artefatti finali: provenienza e ispezione

I tre file sono stati copiati solo dopo l'exit 0, verificando hash sorgente/destinazione.
Sono conservati in `evidence/final-artifacts-2026-10-21/artifacts/`.

| Artefatto | Byte | SHA-256 |
|---|---:|---|
| `Songlass-2026-10-21-debug.apk` | 50.470.180 | `49458b80b1157e78014fb6ced623a2340272db8e60e1e3d49f55f4c1f139e691` |
| `Songlass-2026-10-21-release-unsigned.apk` | 11.310.457 | `f6af2c1717b9d364e27f72376da04b570e6e4183ad6ab47d34353e647e8ef97a` |
| `Songlass-2026-10-21-release.aab` | 11.106.843 | `1f985e798bf034230574c49571a55052b4be110f3d0fc188f704fedb5be4249f` |
| APK universale di verifica derivato dall'esatto AAB | 8.273.872 | `d88c9964198484daaa3d005a8e727841300a4fef02db3c029136c49958e138a5` |

| Ispezione dei byte finali | Risultato osservato |
|---|---|
| APK debug ZIP/DEX | PASS: CRC, 23 DEX consecutivi, 26.500 classi, 42/42 classi richieste, nessun riferimento Songlass irrisolto |
| APK release e universale derivato ZIP/DEX | PASS: un DEX e 5.490 classi ciascuno; nomi debug non richiesti dopo R8 |
| Inspector release | 16/16 controlli PASS sull'APK unsigned e 16/16 sull'universale derivato |
| Notice | Tutti i 14 file verificati per percorso, dimensione e hash |
| Backup | Manifest non debug/testOnly, `allowBackup=false`, 27 esclusioni XML compilate nei domini cloud/D2D/legacy |
| Contenuto privato/debug | Nessun percorso riservato o componente/debug fixture nella release; nessuna corrispondenza con gli 11 file privati materializzati |
| Librerie native | ELF arm64/x86_64 e allineamento ZIP delle librerie non compresse a 16 KiB; `zipalign -c -P 16 -v 4` passato |
| APK debug, firma | apksigner PASS, schema v2, certificato Android Debug esistente |
| APK universale derivato, firma | apksigner PASS, schema v3, stesso certificato Android Debug |
| APK release unsigned | Non firmato, come previsto; apksigner rifiuta il pacchetto per firma assente |
| Stabilità | Hash dei tre input e degli strumenti ricontrollati invariati a fine ispezione |

Il debug contiene otto fixture sintetiche già approvate, confrontate con l'inventario
precedente; non contiene i media privati originali. Le verifiche private coprono nomi
e byte esatti dei file disponibili, non materiali trasformati o non materializzati.
La presenza delle notice è prova di packaging, non una certificazione legale esaustiva.
Le due librerie TagLib a 32 bit con segmenti a 4 KiB restano riportate separatamente:
il risultato ELF 16 KiB riguarda le architetture a 64 bit, senza prova su dispositivo.

La lettura diretta dei backup XML nell'AAB resta **INCOMPLETE** nell'inspector; gli altri
11 controlli applicabili passano, mentre l'allineamento ZIP installato non si applica
al contenitore AAB. Il controllo degli XML è risolto separatamente nell'APK universale
derivato **dall'esatto AAB con hash sopra**, con bundletool 1.18.3 già nella cache.
La configurazione AAB dichiara `PAGE_ALIGNMENT_16K`. Non è una prova di tutti gli split
che Play genererebbe in futuro. È stata riusata la chiave debug esistente, senza crearne
una nuova, firmare per produzione, installare o pubblicare la release.

Evidenze in `evidence/final-artifacts-2026-10-21/inspection/`: `paired-assessment.json`,
`commands.json`, `input-revalidation.json`, report ZIP/DEX, log apksigner e cartelle
`release/` e `derived/` con manifest, XML, notice e zipalign. La derivazione conserva
comando, hash e log in `test-derived/derivation.json` e relativo log. Valutazione finale:
**PASS_STATIC_FINAL_ARTIFACTS_WITH_TEST_DERIVED_APK**, senza prova runtime.
SHA-256 della valutazione abbinata:
`1d0866f72d9df0a9e5b590bc658a29f52eea9fa47f37f05470eaf0a99996d99b`.

### Problema locale di packaging incontrato e risolto

Durante un gate precedente sono scomparsi temporanei D8 sul filesystem sincronizzato della
sandbox, con tracce `.rsync-tmp`. Un vecchio APK di quel percorso aveva CRC ZIP e firma
validi, ma mancava `classes12.dex` mentre erano presenti i successivi: la sola firma non
ne dimostrava la completezza. Quel file non è un artefatto consegnabile.

Gli output sono stati isolati in `/tmp`; i gate successivi e quello finale pulito sono
stati controllati anche strutturalmente. Il controllo ZIP/DEX verifica continuità dei DEX,
checksum/header/tabelle, classi duplicate, riferimenti Songlass e classi attese. I suoi
otto casi di corruzione sintetica hanno verificato rifiuti pertinenti. Non è un interprete
ART né prova l'eseguibilità di ogni istruzione. L'APK del tentativo AVD precedente era
strutturalmente completo: non è stato confuso con l'APK parziale prodotto più tardi.

## Prestazioni: misure comparabili e costi

Queste sono misure JVM, **non frame time Android, memoria residente, qualità audio o durata
della batteria**. Sono confronti alle milestone dei rispettivi fix: history/facet 675→680,
lookup 680→733 (implementazione invariata nel gate 741) e parser EQ 836. Non sono nuove
misure di tutta la build finale 879. Harness, input, warm-up e condizioni sono conservati
nei report collegati.

| Carico e confronto | Prima | Dopo | Interpretazione |
|---|---:|---:|---|
| Indice + prima query, 10k, allocazioni per operazione | 72,457 MB | 62,093 MB | Meno temporanei dei facet; medesimo carico e risultati |
| Indice + prima query, 10k, tempo mediano | 82,2787 ms | 78,5211 ms | Tre fork seriali per versione, non una promessa UI |
| Indice + prima query, 1k, tempo mediano | 6,7653 ms | 7,0292 ms | Non tutti i carichi diventano più veloci |
| Registrazione ascolto, history 50k, allocazioni per operazione | 10,639 MB | 5,305 MB | Snapshot condiviso e batch; formato storico invariato |
| Registrazione ascolto, history 50k, tempo mediano | 5,9794 ms | 3,0669 ms | Stesso harness, tre fork per versione |
| Lookup playlist, libreria 50k, allocazioni per operazione | 2.525.760 B | 1.464,64 B | Indice condiviso; costruzione snapshot costa circa 2,52 MB aggiuntivi |
| Lookup playlist, libreria 50k, tempo mediano | 2,111099 ms | 0,009871 ms | Stessi risultati ordinati; non misura lo scrolling |

Fonti: [history/facet](history-library-performance-2026-10-21.md) e
[lookup condiviso](library-flows-audit-2026-10-21.md). Il costo della mappa costruita per
snapshot non viene scambiato per memoria viva misurata. Nessuna ottimizzazione di blur,
rifrazione o animazioni è giustificata da questi benchmark.

Il replay del parser EQ sullo stesso harness ha mantenuto per cinque input invalidi
`0 filtri /1 scartato`. Nel caso di 4.000 spazi è passato da **31,581260 a 0,312452 ms**;
8.000 spazi da **130,957583 a 0,516664 ms**, con rifiuto per limite di riga. Sono campioni
di un solo fork dopo 30 warm-up, non una stima statistica della velocità generale dell'app.
Il beneficio dimostrato è il percorso limitato del parser e la preparazione fuori dalla UI;
condizioni complete nel [report EQ](equalizer-import-2026-10-21.md).

## Runtime tentato: evidenza effettiva

Prima dell'avvio sono stati verificati SDK, AVD, KVM e GPU: host senza `/dev/kvm` e senza
GPU disponibile. Un AVD API 34 AOSP x86_64 con 2 vCPU, 2 GiB e SwiftShader ha completato
il boot dopo circa 7,3 minuti. Installazione della build `af5ef38b`: `Success`.
SHA-256 APK di quel tentativo:
`e30056fdfa13d903b62f3222e9cebed878efffa4891c916ed7de27a0b91ca20d`.

Avvio dell'app e gerarchia UiAutomator sono andati in timeout. I log contengono ANR di
SystemUI, Bluetooth, processo di sistema e Songlass durante l'avvio del servizio di
riproduzione. Le due immagini reali sono state aperte e analizzate: la prima mostra
«System UI isn't responding», la seconda, dopo un solo tap su Wait, «Process system
isn't responding». Non mostrano schermate utilizzabili di Songlass.

L'AVD è stato fermato; nessuna catena di riavvii, nessun nuovo tentativo dichiarato riuscito,
nessuna riduzione degli effetti dell'app. La causa dell'ANR Songlass rimane non isolata.
Log e immagini diagnostiche: `evidence/runtime/RUNTIME-2026-10-21.md`,
`install-block3.log`, `launch-after-boot.log`, `final-emulator-logcat.txt`,
`songlass-after-boot.png`, `songlass-after-wait.png`, `emulator-stop.log`.
Il nuovo APK finale non è stato installato né avviato su questo AVD.

## Checklist nativa e decisioni ancora aperte

- [ ] **Liquid Glass, Material Glass e Miuix × chiaro/scuro:** Home, Libreria, Cerca,
  Impostazioni, mini player/player esteso, playlist/album/artisti/cartelle, EQ/audio,
  coda/segnalibri, testi, tag/recovery, backup e Informazioni/licenze.
- [ ] **Interazioni e accessibilità:** Indietro, gesture, overlay/sheet/dialoghi,
  tastiere, focus/evidenziazione dei blocchi 1–2, font grande, RTL, TalkBack, schermi
  piccoli/grandi, Riduci movimento e Riduci trasparenza; loading/vuoto/errore/permessi.
- [ ] **Catture reali Before/After:** osservare contrasto, tagli/overlap/spaziature,
  contenuti lunghi, icone, transizioni e regressioni; ripetere dopo ogni difetto corretto.
  Nessun mockup o probe compilato sostituisce questa prova.
- [ ] **Riproduzione reale:** play/pausa/seek/skip rapidi, fine brano, repeat/shuffle,
  gapless e overlap automatico/manuale, cancellazioni durante preparazione, due decoder,
  EQ/ReplayGain, clipping percepibile e qualità sonora.
- [ ] **Uscite e controlli:** altoparlante, cavo, Bluetooth e USB/DAC, rimozione e ritorno,
  focus da altre app/chiamate, notifica/lock screen/widget, MediaController, voice e Auto.
- [ ] **Persistenza e identità:** due tracce lunghe indipendenti, ricreazione Activity e
  morte del processo, file cancellati/rinominati/reindicizzati/ID riutilizzati; ripresa
  prevista della raccolta senza promettere persistenza esatta della coda temporanea.
- [ ] **Provider e recupero:** picker testi/M3U/backup, grant, cancellazione e vecchie
  callback, export chiuso dopo accettazione, errore/flush/close parziali, restore e
  recupero tag, cloud/D2D/OEM e document provider. Le esclusioni statiche non provano
  il comportamento di ogni utility del produttore.
- [ ] **Prestazioni Android:** frame time navbar/player, grandi librerie, copertine,
  ricerca/scansione, heap e decoder con carichi comparabili; dispositivo 16 KiB reale.
- [ ] **Pubblicazione:** titolare, contatto, URL privacy, nome, store/canale, chiave/firma
  di produzione, asset e screenshot reali; nessuna identità o credenziale inventata.
- [ ] **iOS reale, esplicitamente rinviato:** File/iCloud, audio AVFoundation, comandi
  remoti, condivisione, storage e interfaccia su Mac/iPhone.

USB esclusivo, DVC, resampler selezionabili, DSD/bit-perfect, limiter/boost ReplayGain,
fade separati Play/Pausa/Stop/seek e politiche head unit restano decisioni distinte con
prove DSP/hardware. Visualizer, skin esterne e ulteriori servizi testi/scrobbling non
sono stati aggiunti senza valutazione di utilità, privacy, manutenzione e dipendenze.

Android `SharedPreferences.apply` accetta un aggiornamento ma non certifica un flush
sincrono su disco; il lock iOS non rende NSUserDefaults una transazione filesystem.
Rollback con errore persistente resta best effort. Dopo un commit di restore accettato,
un errore di aggiornamento derivato non è chiamato rollback. Questi limiti sono mantenuti
nei report e nei messaggi, senza promettere recupero impossibile.

## Commit funzionali pubblicati e verificati sul remoto

Tutti con autore e committer **Commander Chara
<249489759+cmdr-chara@users.noreply.github.com>**. Pubblicazione incrementale sul repository
privato, controllo dell'ultimo `main`, parent atteso e verifica della ref dopo ciascun
aggiornamento. Nessun force-push o riscrittura. I commit locali della snapshot sandbox
non sono usati come prova del remoto.

| Ambito | Commit GitHub |
|---|---|
| Blocco 3 — riparazione e verifica integrata | [af5ef38b](https://github.com/cmdr-chara/Songlass/commit/af5ef38b4dc7f75fcd1410eea7cd16785c69174c) |
| Blocco 4 — coda temporanea | [350601bd](https://github.com/cmdr-chara/Songlass/commit/350601bda215381e8cc3efe2e1977ce46e878e48) |
| Blocchi 5–6 — informazioni e uscite audio | [1cc21fea](https://github.com/cmdr-chara/Songlass/commit/1cc21fea2b21207298809d30216b5bc3161e6766) |
| Blocco 7 — libreria e identità | [80b89ba4](https://github.com/cmdr-chara/Songlass/commit/80b89ba4fea5b34589a6221838333190b4d9b933) |
| Blocco 8 — consolidamento Android | [042d103a](https://github.com/cmdr-chara/Songlass/commit/042d103aae39d30ac07b1f63e555fbe0942d16eb) |
| Audit 1 — history/facet | [36d9673c](https://github.com/cmdr-chara/Songlass/commit/36d9673ccc27fdd5b304b13c6693c8b1bfb3a49b) |
| Audit 2 — artwork/widget | [af2a4c7e](https://github.com/cmdr-chara/Songlass/commit/af2a4c7e1cfbd321ab07ed9b01353e689509ee4d) |
| Audit 3 — M3U/playlist | [98fce005](https://github.com/cmdr-chara/Songlass/commit/98fce0059b167d8e5a16a30cb1797629271e075f) |
| Audit 4 — controlli esterni | [7d0baffb](https://github.com/cmdr-chara/Songlass/commit/7d0baffb5b811fd5dda7c299f3c6c3d146fc2dd7) |
| Audit 5 — flussi libreria | [2eaaa82c](https://github.com/cmdr-chara/Songlass/commit/2eaaa82c2665b5475e67a6e7a7618fafd16cb5fc) |
| Audit 6 — testi importati | [3e6df6f9](https://github.com/cmdr-chara/Songlass/commit/3e6df6f93e48a607b6f90c801ec9ade8d3c27454) |
| Audit 7 — interoperabilità M3U | [4db66e0e](https://github.com/cmdr-chara/Songlass/commit/4db66e0efafc6a804b1923fe059a6c9a3cdcb8b3) |
| Audit 8 — UI/accessibilità | [06d940a5](https://github.com/cmdr-chara/Songlass/commit/06d940a54199855f9df0ba945d07c1be2fcb3e03) |
| Audit 9 — import EQ | [c5d8714d](https://github.com/cmdr-chara/Songlass/commit/c5d8714dd4c8f83c3f46d49e4b1903ed19d6e1dd) |
| Audit 10 — export backup | [a2e757cc](https://github.com/cmdr-chara/Songlass/commit/a2e757cce7f1b1551c6f49ff9ed4a5006782f5b2) |
| Audit 11 — restore e mutazioni | [96fbfd54](https://github.com/cmdr-chara/Songlass/commit/96fbfd5411d43c35957386da4f0fe4733993214e) |
| Audit 12 — focus e comandi asincroni | [9fde8914](https://github.com/cmdr-chara/Songlass/commit/9fde8914512b16588e7f501f22e78c58e7399e79) |
| Audit 13 — permessi e voce | [859dd74c](https://github.com/cmdr-chara/Songlass/commit/859dd74c8154622217bbfc051f6434cb5a562222) |
| Audit 14 — persistenza Home/EQ | [5fdb5499](https://github.com/cmdr-chara/Songlass/commit/5fdb54993e5e9885166b82ace492175b1ecb4859) |

La revisione finale non ha individuato altri requisiti di codice aperti nei contratti
implementabili degli otto blocchi. Restano le prove e decisioni esplicitamente elencate,
senza dichiarare l'app priva di bug o promettere lavoro in background. Reference e media
privati rimangono materiale di consultazione nel repository privato e non vengono inclusi
negli artefatti consegnati o distribuiti.
