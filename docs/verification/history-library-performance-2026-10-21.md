# Audit: statistiche coerenti e costo dell'indicizzazione — 21 ottobre 2026

## Problemi e contratti

La revisione successiva ai blocchi 1–8 ha confermato che `ListeningHistory.recordPlay`
pubblicava lo StateFlow prima di quattro scritture separate. Un errore alla terza chiave
lasciava sia UI sia storage parzialmente aggiornati; su Android un export concorrente poteva
osservare conteggi nuovi e lista datata precedente. Il probe JVM `HistoryFailureProbe.java`
sullo stesso core precedente ha riprodotto il primo difetto con un guasto one-shot:
`write_rejected=true, state_unchanged=false, store_unchanged=false`.
Sul core corretto tutti e tre i valori sono `true`.

- `KeyValueStore.putStrings` offre un batch di normali preferenze. Android usa un solo
  `SharedPreferences.Editor.apply`: pubblicazione in memoria atomica, persistenza disco
  asincrona come prima. Non è una nuova garanzia di durabilità dopo un arresto improvviso.
- Il fallback usa `replace` e il suo rollback. iOS esclude lettori/snapshot concorrenti con
  un `NSRecursiveLock` condiviso dalle istanze di `UserDefaultsStore`; non promette una
  transazione disco/cross-processo. Il comportamento iOS è compilato, non eseguito.
- History pubblica lo stato solo dopo che il batch è stato accettato; load/reload leggono
  un unico snapshot quando il backend lo supporta. Un backend custom privo di snapshot
  conserva il fallback, senza garanzia di lettura concorrente multi-chiave.
- La serializzazione conserva esattamente chiavi, separatori, ordine, date e conteggi del
  formato esistente. Nessuna migrazione o reinterpretazione dei vecchi ascolti.
- La lista datata viene costruita una sola volta, limitata a 50.000; i totali storici
  restano intatti. StringBuilder diretto evita una String temporanea per ogni record.
- I facet album artist/anno evitano liste/set per tag scalare; composer vuoti non aprono
  una pipeline di parsing. Crediti multipli, case folding, prima identità ordinata e
  deduplicazione di ID restano invariati. Nessuna qualità grafica/audio è modificata.

Fonti dei contratti piattaforma: [SharedPreferences.Editor.apply](https://developer.android.com/reference/android/content/SharedPreferences.Editor#apply()),
[NSRecursiveLock](https://developer.apple.com/documentation/foundation/nsrecursivelock).

## Verifica eseguita

Gate integrato completato con exit 0:

```bash
./gradlew -q :core:testAndroidHostTest :designsystem:testAndroidHostTest \
  :androidApp:lintDebug :shared:compileKotlinIosArm64 :androidApp:assembleDebug \
  -Pkotlin.incremental=false
```

- **680 test core / 85 suite**, zero fallimenti, errori o skipped. Quattro test aggiunti
  su batch/formato/errore/reload/limite storico e un test facet con duplicati e tag invalidi.
- **36 test design system / 4 suite**, zero fallimenti/errori/skipped (ordine prefetch,
  artwork da mostrare, geometria player e tinta). Non sono screenshot test né prove UI native.
- Lint **0 errori / 17 warning**. Il warning aggiuntivo rispetto al blocco 8 è il suggerimento
  stilistico UseKtx per il nuovo editor batch; nessuna regola disabilitata. Il commit sincrono
  di `replace` resta intenzionale per il ripristino e non è sostituito con apply.
- Shared iOS Arm64 e APK debug compilati. Nessun nuovo tentativo emulatore o prova hardware.
- Diff revisionato, nessun test indebolito/ignorato, nessuna nuova dipendenza.

## Misure comparabili

Stesso `LibraryJvmProbe.java`, stesso dataset e dipendenze; tre JVM nuove e sequenziali per
versione, JDK 17, heap 256 MiB, SerialGC, ActiveProcessorCount=2. Nessun Gradle/emulatore
durante le misure. Le condizioni e tutti i campioni JSONL sono conservati nell'evidenza.
Per le liste: 1.000/10.000 tracce sintetiche, 12 tracce per album, 40 radici, 150 artisti,
album artist/anno presenti, composer vuoti. History: 50.000 eventi, 10.000 conteggi, 50
recenti, 20 contesti. I controlli semantici del medesimo harness passano prima e dopo.

| Operazione | Mediana wall ms, prima → dopo | Mediana CPU ms, prima → dopo | Byte allocati/op, prima → dopo |
|---|---:|---:|---:|
| Indice + prima query, 1.000 tracce | 6.7653 → 7.0292 | 6.6611 → 6.9107 | 6652456.0 → 5625000.0 |
| Indice + prima query, 10.000 tracce | 82.2787 → 78.5211 | 81.4753 → 74.7845 | 72457216.0 → 62093472.0 |
| Ascolto, 50.000 eventi / 10.000 tracce | 5.9794 → 3.0669 | 5.4361 → 3.0378 | 10639104.0 → 5304508.0 |
| Ricerca calda, 1.000 tracce | 0.0997 → 0.0624 | 0.0998 → 0.0625 | 1713.3 → 1713.3 |
| Ricerca calda, 10.000 tracce | 0.4541 → 0.4842 | 0.4544 → 0.4775 | 7728.0 → 7728.0 |

I dati dimostrano una riduzione delle allocazioni di costruzione e history su questo carico.
I tempi della ricerca calda e dell'indice piccolo oscillano e **non dimostrano un miglioramento
uniforme della velocità**. Non sono misure di frame time, RAM/GC Android, disco, batteria o
scansione MediaStore. Il totale serializzato resta **1.214.136 caratteri per ascolto**; il fake
Java registra ancora quattro put tramite il fallback. Il singolo editor Android è verificato
nel codice/contratto API, non misurato con quel fake. Il costo di persistere lo storico ampio
su dispositivi reali resta da misurare; non viene nascosto da una percentuale di marketing.

### Identità degli input e delle prove

- Prima: core del blocco 8, SHA-256 `7e0f7c187a7af83ff535ef7b0db9f78d31fa8b08fa78f245a16ed6983e3ee2bd`.
- Dopo: core gate 680, SHA-256 `d28db2725e55f9a299a37dda3eb0714d99ba017744212a0ac9fe2bef543f81a0`.
- Harness SHA-256 `083acfeaaaef7ef57b09d623464edc0ebe41bc2382fa43c4681c007444cdcd7f` (identico prima/dopo).
- Cartelle prova: `evidence/library-jvm-2026-10-21/audit2-before-675/` e
  `audit2-after-680/`; log `evidence/env/audit2-performance-gate1.log`.
- Nessun file audio, reference privata, asset grafico o dato storico reale nel benchmark.

Questa è una correzione dell'audit successivo alla roadmap, non la chiusura della QA nativa.
