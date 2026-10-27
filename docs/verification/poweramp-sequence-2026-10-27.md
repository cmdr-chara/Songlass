# Sequenza Poweramp — incremento del 27 ottobre 2026

Le sei funzioni rimaste della [sequenza richiesta il 22 ottobre](../ROADMAP.md) sono implementate in un unico
incremento: #7 valutazione e cambio categoria, #8 override di ripresa per cartella/playlist, #9 ricerca e download
copertine, #10 notifica e schermata di blocco, #11 scala del testo e intensità dello sfondo sfocato, #12 scrobbling
Last.fm. Base di partenza: `0ffb850`.

## Decisioni prese dall'utente prima dell'implementazione

- **Copertine:** download di rete **opt-in**, provider iTunes Search API; l'alternativa locale-only e il rinvio
  erano stati scartati.
- **Scrobbling:** client Last.fm **nativo** con chiave API configurabile fornita in seguito, non la compatibilità
  con scrobbler esterni via broadcast.
- **Valutazione:** **5 stelle locali 1–5**, non solo like/dislike.
- **Dipendenze:** approvati Ktor 2.3.2 e kotlinx-serialization-json 1.8.1, senza plugin di compilazione
  serialization (si usa l'albero `JsonElement`).

## Gate integrato verificato dal Lead

```bash
./.sandbox/gradle.sh --offline :core:testAndroidHostTest :designsystem:testAndroidHostTest \
  :androidApp:assembleDebug :androidApp:lintDebug
```

- **BUILD SUCCESSFUL**, exit 0 (`201 actionable tasks`, 18 eseguite; gate offline e incrementale, non una build
  pulita).
- Core: **1229 test / 152 suite**, 0 fallimenti, 0 errori, 0 skipped. Design system: **40 test / 5 suite**, 0
  fallimenti. Conteggi letti dai report XML di `testAndroidHostTest`, non dalle righe di log.
- Lint: **0 errori / 18 avvisi**, identici alla baseline.
- APK debug ricompilato (`androidApp/build/outputs/apk/debug/androidApp-debug.apk`).
- Rispetto a `0ffb850` i test dichiarati passano da 1059 a 1229 in `core` (`@Test` nei sorgenti di test) e da 36 a
  40 in design system.

Commit locali, in ordine:

| Commit | Contenuto |
|---|---|
| `35102e3` | #7 valutazione a 5 stelle e cambio categoria dal player |
| `d3364eb` | fondamenta di rete condivise (Ktor, JSON, `HttpTransport`) |
| `79edbc0` | #11 scala del testo e intensità dello sfondo sfocato |
| `730c151` | #10 notifica: content intent e icona di stato propria |
| `ec1c481` | #8 override di ripresa, #9 copertine online, #12 Last.fm |

Le ultime tre condividono gli stessi file di impostazioni, rotte e documenti: sono state integrate in un unico
commit invece di forzare una separazione per hunks che avrebbe attribuito modifiche parziali alla funzione
sbagliata.

## Cosa è stato verificato e cosa no

Verificato in questo incremento:

- compilazione Android debug e lint sul commit `ec1c481`;
- test automatici core e design system sopra indicati, compresi i test nuovi per ogni feature (17 per #7,
  20 per #8, 41 per #9, 4 design system e 10 core per #11, 55 per #12, 24 per le fondamenta di rete);
- revisione del diff integrato da parte del Lead, inclusi `AndroidManifest.xml` (+`ACCESS_NETWORK_STATE`) e
  `docs/PRIVACY.md`;
- `:core:compileKotlinIosArm64` e `:shared:compileKotlinIosArm64` verdi come controllo di compatibilità
  dichiarato a parte (non prova di runtime iOS).

**Non verificato** — dichiarato tale, non attribuito alle prove sopra:

- **Nessuna prova nativa Android.** L'emulatore di questo ambiente non ha KVM (`/dev/kvm` assente) né GPU host
  utilizzabile (Vulkan `VK_ERROR_INITIALIZATION_FAILED`), quindi gira in emulazione software con rendering
  SwiftShader. Le sessioni ottenute in 25–30 minuti di boot hanno perso `system_server`, il servizio pacchetti e
  lo storage FUSE (`Transport endpoint is not connected`), rendendo impossibili installazione, MediaStore e
  screenshot. Dettagli e log in `QA nativa` qui sotto.
- Nessuna chiamata reale a Last.fm (serve chiave API e account), nessuna richiesta HTTP reale a iTunes, nessun
  runtime iOS: le due funzioni di rete sono nascoste su iOS perché `platformHttpTransport()` restituisce `null`.
- Approvazione visiva delle nuove superfici nei tre stili, TalkBack/RTL e testo grande delle nuove pagine non
  acquisiti.

## Limiti specifici per funzione

- **#7 valutazione:** il backup `.songlass` v1 conserva la chiave `library.ratings` come valore semplice, quindi
  su un altro dispositivo le valutazioni viaggiano ma restano inerti (nessuna rimappatura dei track-id). I comandi
  di cambio categoria sono nel menu del brano e non nella barra utility per non far andare a capo le azioni a
  360 dp.
- **#8 override di ripresa:** quarto pulsante nell'intestazione della playlist smart non misurato a testo grande.
- **#9 copertine:** la copertina scaricata si vede sulla pagina album e nella tinta, non nelle righe di lista;
  provider e termini d'uso non valutati legalmente; download solo dopo conferma, ricerca all'apertura della pagina.
- **#10 notifica:** nessuna preferenza utente; colori e sfondo restano quelli della scheda di sistema; icona di
  stato non generata da `design/icon/build_style_icons.py`.
- **#11 scala/blur:** nessun test strumentato di layout (il progetto non include `compose-ui-test`); Off usa la
  resa piena già usata da Riduci trasparenza.
- **#12 Last.fm:** chiave, segreto e sessione in chiaro nel `KeyValueStore` (protetti solo dallo spazio dati del
  sistema); `lastfm.*` esclusi dal backup v1; «Scollega e dimentica» sostituisce il generico ripristino predefiniti.

## QA nativa: tentativi e risultati negativi

Ambiente: sandbox con `$HOME` in sola lettura, `/tmp` effimero per comando, host a 12 core senza KVM.

1. **Copia dell'AVD nel workspace** (`songlass_api37`, 24 GB), avvio con `-accel off -gpu swiftshader_indirect
   -no-window -no-snapshot -wipe-data`. Primo boot riuscito dopo ~25 minuti (`sys.boot_completed=1`), con TCG e
   `dex2oat` a saturazione.
2. **Storage rotto al primo uso**: `/sdcard` rispondeva `Transport endpoint is not connected`, il push della
   raccolta di prova falliva e `sm list-volumes` restava in attesa. Due riavvii di userspace (`stop; start`)
   hanno ripristinato lo storage in modo intermittente.
3. **Crash ripetuti di `system_server`** (PID cambiato più volte, `DeadSystemException`, `service check package`
   → not found, `content query` → `Could not find provider: media`). Il carico host (tre agenti che compilavano
   in parallelo) coincide con i riavvii; anche con build limitate a `--max-workers=4` e priorità `nice` il guest
   non è rimasto stabile.
4. **Installazione APK**: riuscita una sola volta (~4 minuti per 57 MB); dopo i riavvii il servizio pacchetti non
   era più disponibile. Nessuna schermata dell'app, nessuna notifica, nessun `dumpsys media_session` ottenuti.
5. MediaStore: dopo il soft reboot `MediaProvider` è tornato, ma con 0 brani indicizzati e directory di test non
   più coerenti tra vista FUSE e `/data/media/0`; l'emulatore è stato fermato e riavviato `-read-only` per un
   ultimo tentativo, senza esito utile.

Log e tracce (fuori dal repository, esclusi da Git): `.sandbox/logs/emulator.log`, `.sandbox/logs/emulator2.log`,
`.sandbox/logs/media-push.log`, `.sandbox/logs/gate-integrated.log`.

Conclusione: la QA nativa resta **aperta** e richiede un telefono reale o un AVD con KVM/GPU. Non viene
riutilizzato come prova nessun tentativo precedente e nessun conteggio di test è presentato come verifica visiva.

## Riproducibilità in sandbox

Per chi riapre questo ambiente: `$HOME` è in sola lettura, quindi

```bash
cp -a --reflink=auto "$HOME/.gradle" .gradle-home          # una volta
cp "$HOME/.config/.android/debug.keystore" .sandbox/android-user-home/
GRADLE_USER_HOME=$PWD/.gradle-home ANDROID_USER_HOME=$PWD/.sandbox/android-user-home \
  ./gradlew --offline --no-daemon --max-workers=4 -Pkonan.data.dir=$PWD/.sandbox/konan <task...>
```

`.sandbox/` e `.gradle-home/` sono esclusi con `.git/info/exclude`, non con il `.gitignore` del repository.
