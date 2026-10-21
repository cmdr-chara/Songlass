# Consolidamento Android: backup e preparazione alla pubblicazione

Data: 21 ottobre 2026. Ambito di questa verifica: manifest, regole di backup automatico,
inventario dei flussi dati e requisiti ancora necessari per una release. Questo report non
chiude il blocco 8 della roadmap e non attesta una release pronta per uno store.

## Aggiornamento dopo l'audit complessivo

Il [rapporto finale della roadmap](roadmap-final-verification-2026-10-21.md) documenta il
nuovo gate pulito senza build cache: **879 core +36 design system**, lint **0/19**, shared
iOS Arm64, APK debug e release minificata APK/AAB. Contiene gli hash correnti e i risultati
dell'ispezione dei nuovi byte. Le cifre, gli artefatti e i 16 probe AppGraph di RELEASE08
riportati sotto restano prove **storiche** del blocco 8; non vengono presentati come build
dell'intero audit. Il probe AppGraph finale comprende 29 casi eseguiti sul core finale.
QA nativa, firma di produzione e input del titolare rimangono aperti.

## Stato storico integrato RELEASE08

Il gate finale pulito non incrementale ha passato **675 test / 84 suite**, 0 fallimenti/
errori/skipped, lint **0 errori / 16 warning**, shared iOS Arm64, APK debug e build
release minificate APK/AAB. L'integrazione comprende il [recupero tag](tag-recovery-2026-10-21.md),
versione installata e lettore licenze in Informazioni, le
[attribuzioni completate](dependency-notices-2026-10-21.md), e la
[scheda store privata IT/EN](../STORE-LISTING.md). Nessuna nuova dipendenza.

| Artifact della milestone RELEASE08 | Byte | SHA-256 |
|---|---:|---|
| APK debug | 49.547.510 | `9416bfaa65a12538a29017bfbeeea32a9dd6cabebdff2eadfdbb36c9b35bea14` |
| APK release unsigned | 11.141.731 | `8c0998370e0e1fac5393709cdf536b72bff877b12b9ba0b86a68782b81e81869` |
| AAB release | 10.832.147 | `2e54be37e7d09dc8c943ed4cf21cc28d7db66adb40db7bf2354d92ac6cb5dadb` |
| APK universale derivato dal medesimo AAB, firma debug | 8.184.826 | `95b37a6ba17e155c6686b7e2795fbecf79310e67989adbc057ce04531d723ebf` |

I due APK release/universale passano tutti i **16 controlli statici** dell'inspector:
14 notice verificati per percorso/dimensione/SHA, manifest non debug/testOnly, nessun
package/receiver debug, nessun percorso privato/fixture audio e nessuna corrispondenza
con i file privati effettivamente disponibili; 27 esclusioni XML compilate legate
agli ID risorsa effettivi; ELF64 arm64/x86_64 e librerie non compresse allineati a 16 KiB,
`zipalign` passato. Le due librerie TagLib a 32 bit da 4 KiB sono riportate separatamente,
non usate per affermare supporto 16 KiB. Nessun runtime su dispositivo 16 KiB.

L'AAB dichiara `PAGE_ALIGNMENT_16K`; la lettura diretta dei suoi XML resta marcata
incompleta nell'inspector, con verifica risolta nell'APK derivato **da quegli stessi byte**
tramite bundletool 1.18.3 già presente. La firma v3 è Android Debug con la chiave già
esistente nella sandbox: non è una chiave di produzione, né una release distribuita.
Gli hash sono stati riverificati a fine ispezione. Non è prova del packaging eseguito
futuramente da Play né dell'avvio dell'app.

Evidenze: `evidence/env/release08-final-gate4-clean.log`, `release08-final-result.json`,
`release08-inspection-final/paired-assessment.json`,
`release08-inspection-test-derived-final/summary.json` e relativo log di derivazione.

Le sezioni della missione manifest sotto descrivono la policy automatica separata
anche dalle modifiche all'editor integrate successivamente: i due ambiti hanno
report e verifiche distinti. Nessuna prova nativa aggiuntiva è dichiarata.

## Iterazioni della verifica integrata

- Primo gate: 671 test e compilazioni debug/shared iOS passati. Prima build R8 APK/AAB
  riuscita e ispezionata, comprese le risorse dell'APK universale derivato dall'AAB
  con la chiave debug già presente. Questi byte precedono i due fix concorrenti successivi.
- Riesame: corrette notifica SourceChanged cancellabile e corsa del prefetch, con quattro
  nuovi test core; 675/84 passati e probe reale AppGraph 16/16 passati.
- Secondo gate: compilatore incrementale Kotlin fallito internamente su
  `DirtyData`/`TrackSignature`; i 675 test erano passati. Nessun test/dependency modificato.
- Terzo gate senza incremental: compilazioni proseguite, D8 ha trovato due copie generate
  di `androidx.activity.compose.R` negli archive intermedi debug. Ancora 675 test passati.
- Recupero mirato: pulizia degli output generati e gate completo non incrementale, senza
  eliminare sorgenti o cambiare dipendenze. **Passato**, con gli artifact e i risultati finali riportati sopra.

Log conservati in `evidence/env/release08-*.log`; un fallimento degli intermedi non
è stato ignorato né presentato come una build riuscita. L'ispezione preliminare non
viene sostituita a quella degli artifact finali.

## Difetto osservato e decisione

Il manifest dichiarava `allowBackup="true"` senza regole XML. Lo
[store Android](../../androidApp/src/main/kotlin/dev/cmdrchara/songlass/SharedPreferencesStore.kt)
conserva in `shared_prefs/songlass.xml` dati che comprendono identificativi MediaStore,
riferimenti alla coda e alla libreria, preferenze, cronologia e profili audio. L'
[editor dei tag](../../androidApp/src/main/kotlin/dev/cmdrchara/songlass/library/TagLibFileTagEditor.kt)
conserva in `files/tag-editor` copie complete dell'audio e `pending.json` quando servono
al recupero di una scrittura interrotta. Un ripristino automatico su un altro dispositivo
può trasferire riferimenti non validi per la nuova raccolta e materiale audio privato destinato
al recupero locale. Il backup esplicito Songlass ha invece un'
[allowlist](../../core/src/commonMain/kotlin/dev/cmdrchara/songlass/core/backup/BackupKeys.kt)
e un [abbinamento delle tracce](../../core/src/commonMain/kotlin/dev/cmdrchara/songlass/core/backup/TrackMatching.kt).

La documentazione Android conferma che `allowBackup="false"` può non disattivare il
trasferimento tra dispositivi su alcuni produttori. La policy ora combina quel flag con
regole di esclusione esplicite per cloud e D2D Android. Sono presenti anche le regole legacy;
l'app attuale richiede API 33, perciò quel formato non aggiunge supporto Android precedente.
Fonti ufficiali consultate il 21 ottobre 2026:
[Auto Backup, sintassi e domini](https://developer.android.com/identity/data/autobackup#XML)
e [cambiamenti Android 12](https://developer.android.com/about/versions/12/behavior-changes-12#backup-restore).

## Implementazione

| File | Comportamento |
| --- | --- |
| [AndroidManifest.xml](../../androidApp/src/main/AndroidManifest.xml) | `allowBackup=false`, `dataExtractionRules=@xml/data_extraction_rules`, `fullBackupContent=@xml/backup_rules`. |
| [data_extraction_rules.xml](../../androidApp/src/main/res/xml/data_extraction_rules.xml) | Sezioni `cloud-backup` e `device-transfer`, ognuna con esclusione ricorsiva `path="."` per tutti i nove domini documentati. |
| [backup_rules.xml](../../androidApp/src/main/res/xml/backup_rules.xml) | Stesse nove esclusioni nel formato `full-backup-content`. |
| [PRIVACY.md](../PRIVACY.md) | Bozza basata sul sorgente, con servizi contattati, dati locali, backup manuali, condivisioni e informazioni mancanti del titolare. |

I domini esclusi sono `root`, `file`, `database`, `sharedpref`, `external`, `device_root`,
`device_file`, `device_database`, `device_sharedpref`. `external` riguarda la directory
esterna specifica dell'app, non tutti i file musicali dell'utente. Le esclusioni di tutti i
domini sono intenzionali: la policy non dipende dall'attuale nome di una preferenza o di un
file e copre anche futuri dati privati in quei domini. Cache, code cache e no-backup sono
già esclusi dal meccanismo Android documentato. Non è stato aggiunto un `BackupAgent`.

| Dato/percorso | Copertura |
| --- | --- |
| `shared_prefs/songlass.xml`, inclusi queue, marker, cronologia, playlist e profili | Intero dominio `sharedpref`. |
| `files/tag-editor/pending.json`, `original-*`, `staged-*` | Intero dominio `file`, senza cancellazione o modifica del recupero locale. |
| Futuri database e altri file privati | `database`, `root` e `file`. |
| Eventuali dati protetti del dispositivo | Quattro domini `device_*`. |
| Eventuali file esterni specifici dell'app | `external`. |
| Cache di testi, metadati e schede condivise | Directory cache escluse da Android; nessuna inclusione aggiunta. |
| Backup manuali salvati tramite il selettore Android | Flusso esplicito separato: non intercettato da queste regole. La destinazione scelta può appartenere a un provider cloud. |
| File musicali della libreria | Nessuna cancellazione, spostamento o modifica introdotta da questa patch. |

L'esportazione/importazione manuale e il recupero dei tag sullo stesso dispositivo non sono
stati modificati. Le regole riguardano l'estrazione automatica dei dati, non le normali
letture/scritture locali. La conseguenza per l'utente è esplicita: preferenze e raccolte
organizzate nell'app richiedono un'esportazione manuale per essere trasferite/ripristinate;
non si promette il loro recupero automatico dopo disinstallazione.

La modifica non elimina copie eventualmente già create da precedenti versioni o conservate
da provider/strumenti esterni. Non dimostra il comportamento di ogni utility OEM. L'API
Android 36.1 documenta anche una configurazione di trasferimento verso iOS che richiede
identità dell'app destinataria e Team ID; non è stata configurata o abilitata in questo
intervento e non sono stati inventati identificativi. Un futuro supporto a quel flusso
richiede una verifica separata della policy e dell'abbinamento dei dati.

## Controlli eseguiti e stato delle prove

| Controllo | Risultato e limite |
| --- | --- |
| Lettura dello schema ufficiale | Verificati i nove domini, l'esclusione ricorsiva di una directory, i due formati e il limite del solo `allowBackup=false`. |
| Parsing XML dei tre file | Eseguito con il parser XML della libreria standard Python. Manifest e regole sono ben formati. |
| Assert delle regole | Verificati i riferimenti del manifest; esattamente nove esclusioni uniche con `path="."` per ogni sezione cloud/D2D/legacy; nessun `include`; stessi insiemi di domini. |
| Copertura dei percorsi osservati | Verificati `songlass.xml` nel dominio preferenze e directory `tag-editor` nel dominio file, entrambi esclusi. Nessun codice di cancellazione/migrazione introdotto. |
| Diff dei file di questa missione | Controllo whitespace e revisione delle modifiche mirate. Nessuna modifica a dipendenze, SDK, versioni, firma, export/import o editor dei tag. |
| Lint, manifest unito, compilazione release e risorse AAPT | Passati nel gate finale; manifest e 27 esclusioni compilate verificati nei due APK. |
| Backup/restore con trasporto Android e trasferimento OEM | Non eseguiti; richiedono un dispositivo/emulatore stabile e un flusso di trasferimento disponibile. |
| Ripristino manuale e recupero tag dopo riavvio sulla build finale | Da ripetere realmente dopo l'integrazione; i test unitari delle funzioni esistenti non equivalgono alla prova nativa. |

Per ripetere il controllo statico dalla root del repository:

```sh
python3 - <<'PY'
from pathlib import Path
import xml.etree.ElementTree as ET

base = Path('androidApp/src/main')
android = '{http://schemas.android.com/apk/res/android}'
app = ET.parse(base / 'AndroidManifest.xml').getroot().find('application')
assert app is not None
assert app.get(android + 'allowBackup') == 'false'
assert app.get(android + 'dataExtractionRules') == '@xml/data_extraction_rules'
assert app.get(android + 'fullBackupContent') == '@xml/backup_rules'
assert app.get(android + 'backupAgent') is None
domains = {'root', 'file', 'database', 'sharedpref', 'external',
           'device_root', 'device_file', 'device_database', 'device_sharedpref'}
legacy = ET.parse(base / 'res/xml/backup_rules.xml').getroot()
current = ET.parse(base / 'res/xml/data_extraction_rules.xml').getroot()
assert legacy.tag == 'full-backup-content'
assert current.tag == 'data-extraction-rules'
assert [part.tag for part in current] == ['cloud-backup', 'device-transfer']
for part in [legacy, *current]:
    assert len(part) == len(domains)
    assert all(rule.tag == 'exclude' and rule.get('path') == '.' for rule in part)
    assert {rule.get('domain') for rule in part} == domains
    assert all(set(rule.attrib) == {'domain', 'path'} for rule in part)
print('PASS: manifest + 27 exclusions across legacy/cloud/device-transfer')
PY
git diff --check -- androidApp/src/main/AndroidManifest.xml androidApp/src/main/res/xml/backup_rules.xml androidApp/src/main/res/xml/data_extraction_rules.xml docs/PRIVACY.md docs/verification/android-release-readiness-2026-10-21.md
```

## Evidenza runtime disponibile nella sessione

È stato realmente installato l'APK debug del precedente commit di riparazione blocco 3,
`af5ef38`, sull'AVD API 34 AOSP x86_64. SHA-256 dell'APK conservato:
`e30056fdfa13d903b62f3222e9cebed878efffa4891c916ed7de27a0b91ca20d`.
Quella build precede le regole di backup di questo report e le successive funzioni roadmap.
Non è una prova della patch attuale.

L'host non espone KVM o GPU. Un solo avvio effettivo, con 2 vCPU, 2 GiB e SwiftShader,
ha completato il boot dopo circa 7,3 minuti. L'installazione ha restituito `Success`;
il tentativo di avviare l'app dopo il boot è andato in timeout. Le catture reali sono state
osservate: mostravano prima «System UI isn't responding», poi «Process system isn't
responding». Un tap sul pulsante Wait non ha reso disponibile un'interfaccia utilizzabile.
UiAutomator non è riuscito a produrre la gerarchia. I log contengono ANR di SystemUI,
Bluetooth, processo di sistema e successivamente di Songlass durante l'avvio del servizio
di riproduzione. Non è stato attribuito con certezza ogni ANR al solo ambiente.

L'emulatore è stato fermato dopo questo tentativo limitato. Nessun riavvio ripetuto e nessuna
riduzione della qualità grafica dell'app. Le immagini sono prove diagnostiche Android,
non screenshot validi delle schermate Songlass. Evidenza locale della sessione in
`evidence/runtime/`: `RUNTIME-2026-10-21.md`, `emulator-boot-1.log`,
`install-block3.log`, `launch-after-boot.log`, `final-emulator-logcat.txt`,
`songlass-after-boot.png`, `songlass-after-wait.png`, `emulator-stop.log`.
Questi artefatti non vengono incorporati negli asset dell'app.

Restano aperte le prove native sui tre stili, chiaro/scuro, testo grande, accessibilità,
animazioni, controlli esterni, persistenza end-to-end, focus audio, Bluetooth/USB e Android
Auto. Una compilazione iOS non è una prova di esecuzione su iPhone.

## Pubblicazione: elementi ancora necessari

Il [build Android](../../androidApp/build.gradle.kts) dichiara app ID
`dev.cmdrchara.songlass`, nome/versione iniziale `0.1.0` e versionCode `1`; il nome visibile
resta Songlass. La build release abilita R8 e riduzione risorse, ma non contiene una
configurazione di firma release. Non sono state create chiavi di firma, scelte credenziali,
incrementate versioni o pubblicati artefatti in uno store.

| Area | Stato richiesto prima di dichiarare una release distribuibile |
| --- | --- |
| Build | Gate, APK debug e release/AAB minificati, manifest e risorse effettivi verificati sui byte finali sopra. Runtime ancora aperto. |
| Dati e backup | Confermare su dispositivi reali che i dati esclusi non ritornino tramite cloud/D2D, e che export/import manuale e recupero locale continuino a funzionare. |
| UI e prestazioni | Eseguire la matrice dei tre temi, dimensioni e font; confrontare misure sullo stesso ambiente. Nessuna percentuale di miglioramento è dedotta dall'AVD instabile. |
| Audio e hardware | Eseguire output EQ, reconnect/focus, crossfade/gapless e controlli Auto/Bluetooth; non basta la compilazione. |
| Policy pubblica | Il proprietario deve fornire titolare, contatto, URL pubblico, data di efficacia e dettagli di distribuzione. Bozza in [PRIVACY.md](../PRIVACY.md). |
| Scheda dati dello store | Classificare i flussi di metadati verso AMLL/LRCLIB, AutoEQ, condivisione esplicita e document provider; non dichiarare genericamente «nessun dato lascia il dispositivo». |
| Licenze | Confrontare le attribuzioni incluse con tutte le dipendenze effettivamente risolte e le condizioni di distribuzione degli asset. L'inventario statico non sostituisce il controllo della release finale. |
| Materiale privato | Verificare che `references/`, `test-media/` e fixture riservate non compaiano in APK/AAB/release/export pubblici. |
| Firma e store | Firma/app signing, eventuale recupero chiavi, account/canale dello store, testi e immagini della scheda da predisporre con il proprietario. |

Questo incremento completa la policy di esclusione automatica, la bozza tecnica privacy,
Informazioni/licenze, il recupero tag conservativo e la verifica statica degli artifact finali.
Le prove native e gli input del proprietario restano separati dal lavoro implementato.
