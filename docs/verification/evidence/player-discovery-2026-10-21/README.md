# Evidenze del candidato V1 — 21 ottobre 2026

Accompagnano il [report](../../player-discovery-2026-10-21.md) e i sorgenti nello stesso
commit. Base: `0d94b2543b92e893e35583b6fdc7de4a999fb499`. Nessuna prova nativa è inclusa.

| File | Contenuto e limite |
|---|---|
| `gate-summary.json` | Conteggi letti dai risultati XML core/design system, lint e ispezione ZIP dell'APK debug; comando e uso della cache espliciti |
| `gradle-final.log` | Log finale dopo tutte le modifiche al frontend: compilazione Android/iOS, lint e host test; core invariato UP-TO-DATE |
| `production-source-manifest.json` | Hash Git e SHA-256 dei sorgenti e risorse modificati rispetto alla base remota; i file non modificati sono identificati dalla base |
| `queue-test-result.xml` | I 12 nuovi test di dominio eseguiti sullo stesso sorgente della coda |
| `probe-result.json`, `probe-runtime.log` | Compilazione del probe e 22 scenari JVM eseguiti: 10 conferma nomi/restore, 3 salvataggi coda, 9 ritorni player/impostazioni |
| `probe-source-assertions.json` | 12 controlli separati del sorgente, non esecuzione dei composable o dell'IME |
| `probe-conditions.json` | Comandi effettivi, hash dei 13 sorgenti ispezionati, binari di supporto, fixture e dipendenze del probe finale `final-02` |
| `PlayerDiscoveryProbe.kt`, `AutoEqPlatformProbeStub.kt` | Fixture effettivamente eseguita, con libreria fittizia e FakeAudioPlayer; nessuna traccia privata |
| `check_sources.py`, `run_probe.py` | Checker e runner congelati della sessione, identici a quelli indicati nelle condizioni |
| `SHA256SUMS` | Integrità dei file testuali di questo archivio; non firma di una release |

Il probe compila il vero `AppState`, `AppGraph`, `SampleLibrary` e `UpcomingQueue` corrente,
mettendoli prima dei binari di supporto nel classpath. Gli altri tipi condivisi provengono
da build di produzione precedenti; le loro versioni/hash sono dichiarati. Il runtime usa
JDK 17, Kotlin 2.4.21, coroutines 1.11.0 e jar Compose 1.12.1 già in cache. L'Android API jar
serve solo al linking. Il fake non esercita codec, output, servizi Android o DSP.

I runner sono conservati **come sono stati eseguiti**, non introdotti come nuovi task del
progetto. Contengono percorsi della sessione e richiedono quei binari/toolchain, non inclusi
qui. Per riprodurre fuori da quell'ambiente occorre risolvere i percorsi e ricostruire i
supporti coerenti con le condizioni; il normale gate Gradle del progetto resta distinto.
Le copie locali dei sorgenti referenziate nelle condizioni non sono duplicate nell'archivio:
sono disponibili nel commit e verificabili con gli hash. Non sono distribuiti jar, APK,
cache, credenziali, media o reference attraverso questa cartella.

Tutti i 13 hash del probe finale corrispondono ancora ai sorgenti prima della pubblicazione.
Le successive modifiche riguardano documenti/reference/evidenze. `App.kt` e i composable
sono compilati dal gate completo, ma la composizione animata, i gesti, la tastiera,
TalkBack, il layout, l'audio e la fluidità **non sono eseguiti dal probe**.
