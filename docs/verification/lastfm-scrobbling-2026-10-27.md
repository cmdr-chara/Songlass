# Scrobbling Last.fm: cosa è provato e cosa resta aperto

27 ottobre 2026. Working tree condiviso con altri agenti su base `0ffb850`; nessun commit
(integra il Lead). Architettura e decisioni: [design](../design/lastfm-scrobbling-2026-10-27.md).

## File aggiunti e toccati

Nuovi, tutti nel perimetro della feature:

- `core/src/commonMain/kotlin/dev/cmdrchara/songlass/core/scrobble/`: `Md5.kt`,
  `LastFmSigning.kt`, `LastFmTypes.kt`, `LastFmClient.kt`, `LastFmListenRule.kt`,
  `ScrobbleQueue.kt`, `LastFmScrobbler.kt`, `LastFmStorageKeys.kt`, `LastFmPreferences.kt`.
- `core/src/androidMain/kotlin/dev/cmdrchara/songlass/core/scrobble/Md5.android.kt`
  (`MessageDigest`).
- `core/src/iosMain/kotlin/dev/cmdrchara/songlass/core/scrobble/Md5.ios.kt` (CommonCrypto).
- `core/src/commonTest/kotlin/dev/cmdrchara/songlass/core/scrobble/`: 7 file, trasporto finto.
- `shared/src/commonMain/kotlin/dev/cmdrchara/songlass/ui/LastFmSettingsPage.kt`.
- `shared/src/commonMain/composeResources/values/lastfm.xml` e `values-it/lastfm.xml`
  (42 stringhe ciascuno, segnaposto posizionali `%1$s`).
- `docs/design/lastfm-scrobbling-2026-10-27.md`, questo documento.

Modifiche additive, minime, ai file condivisi (con rilettura immediata prima di ogni edit):

- `core/settings/AppPreferences.kt`: `lastFmEnabled` (default `false`), `lastFmApiKey`,
  `lastFmApiSecret` (default vuote).
- `core/settings/AppSettings.kt`: lettura, `setLastFmEnabled`, `setLastFmApiCredentials`
  (trim in scrittura), `resetLastFm`, costanti chiave.
- `core/settings/SettingsSearch.kt`: `SettingsTarget.LastFm`, sinonimi IT/EN, filtro
  `supportsScrobbling` come già fatto per le altre feature opzionali.
- `coreTest/settings/AppSettingsTest.kt` e `SettingsSearchTest.kt`: un test ciascuno.
- `shared/ui/SettingsScreen.kt`: tre parametri (`supportsScrobbling`, `lastFmSummary`,
  `onOpenLastFm`), una riga `SettingsLink` nella sezione App, il nuovo flag nella ricerca.
- `shared/ui/SettingsSearchContent.kt`: titolo, sezione e valore corrente per `LastFm`.
- `shared/ui/SettingsSearchNavigation.kt`: `SettingsTarget.LastFm -> Route.LastFm`.
- `shared/ui/AppState.kt`: `data object LastFm : Route`.
- `shared/App.kt`: ramo `Route.LastFm`, wiring della riga e riepilogo di stato localizzato.
- `shared/AppGraph.kt`: proprietà `lastFm` e **una** chiamata `observePlayback` nel `combine`
  che già alimenta `PlayCounter` (nessun secondo collettore, quindi nessun doppione).
- `docs/PRIVACY.md`: due righe nella tabella di rete (`ws.audioscrobbler.com`, `www.last.fm`) e
  un paragrafo dedicato con stato opt-in, dati inviati, limite di cifratura e chiavi `lastfm.*`
  escluse dal backup.

## Cosa è stato eseguito

Comando di gate (offline, sandbox):

```
./.sandbox/gradle.sh --offline --no-daemon :core:testAndroidHostTest :androidApp:assembleDebug
```

Esito: **BUILD SUCCESSFUL** — **1228 test, 0 fallimenti, 0 errori**; APK debug costruito
(`androidApp/build/outputs/apk/debug/androidApp-debug.apk`, 61 MB).

Test della feature: **55 test, 0 fallimenti**:

| Classe | Test | Fallimenti |
|---|---|---|
| `LastFmSignatureTest` | 6 | 0 |
| `LastFmClientTest` | 10 | 0 |
| `LastFmListenRuleTest` | 10 | 0 |
| `ScrobbleQueueTest` | 10 | 0 |
| `LastFmScrobblerTest` | 15 | 0 |
| `LastFmPreferencesTest` | 2 | 0 |
| `AppSettingsTest.lastFmIsOffByDefaultTrimmedAndForgottenOnlyOnRequest` | 1 | 0 |
| `SettingsSearchTest.lastFmIsSearchableInBothLanguagesOnlyWhereTheFeatureExists` | 1 | 0 |

Nessun test apre socket: il trasporto è finto e registra i form inviati.

Copertura comportamentale:

- firma MD5 fissata a vettori noti (`md5("")`, `md5("abc")`, UTF-8 con accento) e alla stringa
  canonica Last.fm (ordinamento nomi, esclusione di `format`/`api_sig`, `sk` incluso);
- URL di autorizzazione con componenti codificati;
- `auth.getToken` / `auth.getSession` (token, nome account, chiave di sessione; risposta senza
  `session` classificata come inutilizzabile);
- `track.updateNowPlaying` con soli metadati e parametri `[i]` indicizzati per `track.scrobble`,
  firma ricalcolata nel test e confrontata;
- batch oltre 50 rifiutato prima di qualunque richiesta;
- classificazione dei codici API 2/3/4/5/6/8/9/10/11/13/14/15/16/17/26/29 e degli stati HTTP
  400/401/403/429/5xx, timeout e rete; corpo non JSON o non oggetto;
- regola Last.fm: brani ≤30 s mai, soglia = metà durata oppure 4 minuti, una sola volta per
  occorrenza; seek avanti/indietro, orologio fermo e pausa non accreditano tempo;
- coda: round-trip completo dei campi, escape di `%` e dei separatori nei tag reali, doppioni
  scartati, tetto di 200 con espulsione del più vecchio, backoff 30 s→6 h e limite di tentativi,
  "riprova ora" che azzera il backoff, storage corrotto ignorato senza eccezioni;
- scrobbler: disattivato / chiave assente / trasporto assente non inviano nulla; ascolto in coda
  con errore di rete, retry dopo il backoff e invio riuscito; la coda sopravvive a una nuova
  istanza; batch da 50; sessione scaduta e credenziali rifiutate bloccano senza perdere la coda;
  flusso di autorizzazione salva la sessione; "scollega" cancella sessione e coda; "now playing"
  una volta per occorrenza; nessun percorso o URI del brano nel corpo della richiesta;
- preferenze: default spenti, credenziali con trim, round-trip dopo riavvio, reset della pagina
  Aspetto che non tocca Last.fm, `resetLastFm` che rimuove anche sessione e coda, chiavi
  `lastfm.*` fuori dai prefissi del backup;
- ricerca impostazioni: "last.fm"/"lastfm"/"scrobbling" nei due sensi, destinazione nascosta
  quando la piattaforma non ha un engine di rete.

## Cosa non è provato

- **Nessuna chiamata reale a Last.fm.** Servono un API account Last.fm (key + shared secret) e
  l'autorizzazione di un account reale: la funzione nasce disattivata e senza chiave. Firma,
  flusso token→sessione e batch sono verificati solo contro le fixture e la specifica pubblica.
- **Nessun test su dispositivo o emulatore.** La pagina Impostazioni → Last.fm compila ed entra
  nell'APK, ma non è stata aperta su schermo; nessuna prova dei tre stili a runtime, del testo
  grande o di TalkBack. Nessuna richiesta HTTP reale ha origine da questa verifica.
- **iOS**: `platformHttpTransport()` restituisce `null`, quindi la voce è nascosta e la pagina
  mostra "non disponibile". L'actual `Md5.ios.kt` (CommonCrypto `CC_MD5`) è stato **compilato**
  con `:core:compileKotlinIosArm64 :shared:compileKotlinIosArm64` (BUILD SUCCESSFUL, solo warning
  già presenti in altri file), quindi il binding dei tipi C è corretto; **non è mai stato eseguito**
  su dispositivo e nessun traffico iOS è stato provato; `CC_MD5` è deprecato da Apple dal iOS 13 ma resta disponibile e il protocollo
  Last.fm richiede MD5.
- **Cifratura**: chiave API, segreto e chiave di sessione sono nel KeyValueStore in testo semplice,
  protetti solo dallo spazio dati privato del sistema. Limite dichiarato, non mascherato.
- **Perdita possibile al crash**: il batch esce dalla coda prima dell'invio per non duplicare mai;
  un crash nell'esatto intervallo della richiesta può perdere quegli ascolti.
- Le credenziali e la coda usano il prefisso `lastfm.*`, quindi **non** entrano nel backup
  `.songlass` v1 (che esporta `settings.*`, `library.*`, `home.*`). È una scelta di privacy: dopo un
  ripristino su un altro dispositivo la funzione va riconfigurata.
- **"Ripristina predefiniti" della pagina Aspetto non tocca Last.fm** (e viceversa): la pagina
  Last.fm ha una propria azione "Scollega e dimentica" perché deve revocare anche una sessione
  account e una coda di rete, non solo preferenze. È una deviazione dichiarata dall'invariante
  «ogni preferenza ha una `SettingsArea`», motivata dalla semantica diversa.

## Gate condiviso

Il comando compila l'intero modulo e include il lavoro degli altri agenti. All'ultima esecuzione
(27/10, dopo l'integrazione completa) il gate è **verde**: 1228 test, 0 fallimenti, APK debug
costruito. Le esecuzioni intermedie erano rosse solo per lavoro in corso di altri agenti
(`ITunesArtworkTest`, `ResumeOverridePlaybackTest`, e un'asserzione di `SettingsSearchTest` su
"statistiche" causata da un mio alias poi rimosso).
