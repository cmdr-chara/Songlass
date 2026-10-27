# Rete condivisa: fondamenta per copertine (#9) e Last.fm (#12)

27 ottobre 2026. Base `0ffb850` (branch `main`, working tree condiviso con altri agenti). Nessun commit:
integra il Lead. Questo documento descrive l'infrastruttura di rete condivisa e ciò che è stato
verificato; le due feature che la useranno restano fuori perimetro.

## Perimetro

Aggiunto:

- Ktor 2.3.2 (`ktor-client-core`, `ktor-client-okhttp` solo in `androidMain`) e
  `kotlinx-serialization-json` 1.8.1, senza il plugin del compilatore kotlinx-serialization.
- Contratto comune `core/net`: `HttpTransport`, `HttpResult`/`HttpFailureKind`, `platformHttpTransport()`,
  mappatura stato HTTP → risultato, helper JSON sicuri (`JsonElement`) e policy URL HTTPS-only.
- Actual Android basato su Ktor + OkHttp; actual iOS che restituisce `null`.
- Test con transport finto e helper JSON.
- Questo documento.

Non aggiunto, per scelta: ricerca copertine, chiamate a iTunes o Last.fm, scrobbling, cache su disco,
rate limiting, UI, motore HTTP iOS, migrazione dei trasporti testi esistenti (LRCLIB e AMLL restano su
`HttpsURLConnection` in `androidApp`). Nessuna dipendenza oltre a quelle autorizzate.

## Dipendenze

| Modulo | Versione | Dove | Perché |
|---|---|---|---|
| `io.ktor:ktor-client-core` | 2.3.2 | `core` `androidMain` | client HTTP e plugin (timeout, redirect) |
| `io.ktor:ktor-client-okhttp` | 2.3.2 | `core` `androidMain` | engine Android su OkHttp 4.11 |
| `org.jetbrains.kotlinx:kotlinx-serialization-json` | 1.8.1 | `core` `commonMain` (`api`) | helper JSON condivisi |

Ktor non compare in `commonMain`: il contratto comune non espone tipi Ktor, così il modulo resta KMP
puro e iOS non trascina un engine mai provato. `kotlinx-serialization-json` è `api` perché gli helper
pubblici espongono `JsonElement` (le feature future li consumeranno da `shared`). Nessun `@Serializable`,
nessun plugin del compilatore: si usa solo l'albero `JsonElement`.

## API comune

```kotlin
sealed interface HttpResult {
    val retryable: Boolean
    data class Success(val status: Int, val body: String) : HttpResult
    data class Failure(val kind: HttpFailureKind, val detail: String) : HttpResult
}

enum class HttpFailureKind(val retryable: Boolean) {
    Network(true), Timeout(true), HttpError(false), Malformed(false),
}

interface HttpTransport {
    suspend fun get(url: String, headers: Map<String, String> = emptyMap()): HttpResult
    suspend fun post(url: String, form: Map<String, String>, headers: Map<String, String> = emptyMap()): HttpResult
}

expect fun platformHttpTransport(): HttpTransport?
```

- `retryable` è **consultivo**: in questa base non esiste alcun retry automatico. `Network` e `Timeout`
  lo hanno vero, `HttpError` e `Malformed` falso (ripetere la stessa richiesta non cambia l'esito).
- `Failure.detail` è un testo fisso e sicuro da mostrare o loggare: mai URL, query, header o messaggi
  delle eccezioni. Per gli errori HTTP contiene solo il codice (`HTTP 500`).
- Solo l'annullamento della coroutine viene rilanciato; errori di rete, timeout, stati HTTP e payload
  non validi sono mappati su `HttpResult`.
- `httpResultOf(status, body)` (2xx → `Success`, altrimenti `HttpError`) è in `commonMain`, così la
  mappatura è testabile senza Android.
- `HttpTransport.getJsonElement(...)` è la scorciatoia GET + parse per le feature future: `null` su
  qualunque fallimento, stato non 2xx o corpo non JSON.

## Trasporto Android

Un solo `HttpClient(OkHttp)` per processo, creato in modo lazy: il client possiede il connection pool e
i thread, quindi non va istanziato per richiesta.

| Parametro | Valore |
|---|---|
| Timeout connessione | 10 s |
| Timeout richiesta (totale) | 20 s |
| Timeout socket (lettura/scrittura) | 20 s |
| Corpo massimo | 1 MiB, oltre il corpo viene scartato e la richiesta annullata |
| Retry automatici | nessuno (`retryOnConnectionFailure = false`) |
| Redirect | disabilitati; un 3xx è `HttpError` |
| Schema | solo HTTPS assoluto, senza credenziali nell'authority |
| User-Agent | `Songlass/0.1.0 (Android)`, allineato a `versionName` |

Redirect disabilitati per una ragione concreta, non per preferenza: in Ktor 2.3.2 il plugin
`HttpRedirect` segue i redirect in un ciclo `while (true)` senza tetto (sorgente `HttpRedirect.kt`
del tag 2.3.2), mentre OkHttp ne segue al massimo 20 prima di restituire la risposta. Disattivarli sia
nel client Ktor sia nel builder OkHttp rende il comportamento deterministico: nessuna catena di
redirect, nessun downgrade HTTPS→HTTP. Il prezzo è che un provider che risponde 3xx viene trattato
come errore; iTunes e Last.fm non lo fanno.

Errori Ktor/OkHttp mappati così:

| Eccezione | Esito |
|---|---|
| `HttpRequestTimeoutException`, `SocketTimeoutException`, `ConnectTimeoutException`, `InterruptedIOException` | `Timeout` |
| `IOException` | `Network` |
| qualunque altra `Exception` | `Malformed` |
| `CancellationException` | rilanciata |

Il trasporto è chiamabile dal main thread: l'I/O avviene sul dispatcher dell'engine e il chiamante
decide il contesto. L'annullamento non viene mai mascherato da un esito: `CancellationException` è
rilanciata e, dopo qualunque altra eccezione, si verifica che la coroutine sia ancora attiva (una
cancellazione può arrivare come errore di socket).

Stato di verifica: l'actual Android **compila** e viene incluso nell'APK; non è stato eseguito su
dispositivo o emulatore e nessuna richiesta HTTP reale è partita da questa base. Timeout, redirect e
limite del corpo sono quindi corretti rispetto alle API usate ma non provati a runtime: è un limite
dichiarato, non una verifica.

## Helper JSON

File `core/net/JsonParsing.kt`. Tutti i lettori restituiscono `null` invece di lanciare:

- `parseJsonOrNull(text)`: `null` per JSON malformato.
- `asJsonObjectOrNull()`, `asJsonArrayOrNull()`: forma dell'elemento.
- `asStringOrNull()`: solo stringhe JSON; un numero non diventa `"5"`.
- `asIntOrNull()`, `asLongOrNull()`, `asDoubleOrNull()`: solo numeri, niente coercizione da stringa;
  i valori non finiti (overflow di letterali come `1e400`) sono rifiutati.
- `asBooleanOrNull()`: solo `true`/`false`.
- Accessi per chiave su `JsonObject`: `elementOrNull`, `objectOrNull`, `arrayOrNull`, `stringOrNull`,
  `intOrNull`, `longOrNull`, `doubleOrNull`, `booleanOrNull`.

La tipizzazione è volutamente stretta: se un provider cambia il tipo di un campo il valore diventa
mancante invece di diventare silenziosamente sbagliato. Limite noto, verificato con test: il lettore
di kotlinx-serialization accetta un token nudo di primo livello (anche `<html></html>`) come letterale;
`parseJsonOrNull` restituisce quindi un elemento non-oggetto, e chi si aspetta un oggetto deve
controllare `asJsonObjectOrNull()`. Un JSON annidato in modo patologico può inoltre esaurire lo stack
del parser: il corpo è limitato a 1 MiB ma non c'è un controllo di profondità.

## Privacy

- Solo i metadati necessari alle feature future: artista, album, titolo (e parametri di ricerca
  derivati). Mai percorsi di file, nomi di file, audio, testi o contenuto della libreria.
- Nessun URL o parametro viene loggato; i dettagli dei fallimenti sono testi fissi.
- User-Agent fisso senza identificatori di installazione, dispositivo o utente.
- Solo HTTPS e nessuna credenziale nell'URL; nessun fallback in chiaro.
- Nessuna cache e nessuna telemetria in questa base: le due feature decideranno le proprie politiche.

## iOS

`platformHttpTransport()` restituisce `null` su iOS. La build iPhone è ancora una demo muta (niente
libreria, player o funzioni di rete) e nessun engine Ktor è stato provato su dispositivo; restituire un
trasporto non testato sarebbe una promessa non verificata. Le feature future devono degradare
nascondendo le voci (copertine, scrobbling) quando il trasporto è `null`. Quando arriverà un engine
iOS, l'actual dovrà rispettare lo stesso contratto (HTTPS-only, corpo limitato, timeout, errori mappati)
e questo documento andrà aggiornato.

## Permesso INTERNET

`androidApp/src/main/AndroidManifest.xml` conteneva già `<uses-permission android:name="android.permission.INTERNET" />`
nella base `0ffb850` (verificato con `git show HEAD:...`, riga 6): non è stata fatta alcuna modifica al
manifest e nessun altro file fuori perimetro è stato toccato da questo task. Con `targetSdk 36` il
traffico in chiaro è comunque bloccato di default e il trasporto rifiuta `http://`.

## Test aggiunti

`core/src/commonTest/kotlin/dev/cmdrchara/songlass/core/net/`:

- `FakeHttpTransport.kt`: trasporto finto che registra metodo, URL, form e header e restituisce una
  risposta predefinita per URL; nessuna rete.
- `HttpResultTest.kt`: `retryable` per tipo, mappatura 2xx/3xx/4xx/5xx, dettaglio fisso senza payload.
- `HttpTransportTest.kt`: successo GET + parse JSON, HTTP 500, timeout, corpo non JSON, POST con form e
  header, fallimento predefinito quando manca una risposta finta.
- `JsonParsingTest.kt`: forme corrette e sbagliate, chiavi mancanti, coercizioni vietate, numeri
  limitati, Unicode e escape, array ordinati, letterale nudo di primo livello.
- `HttpUrlsTest.kt`: HTTPS assoluto accettato; HTTP/FTP, URL relativi, spazi, caratteri di controllo e
  credenziali rifiutati.

## Verifiche eseguite

- `:core:testAndroidHostTest`: **1112 test, 0 fallimenti** (comprende i 24 nuovi test del pacchetto `net`),
  eseguito offline.
- `:androidApp:assembleDebug`: compilato offline con lo script sandbox aggiornato, che imposta
  `ANDROID_USER_HOME=.sandbox/android-user-home` e vi copia il keystore debug esistente: serviva perché
  `$HOME` è in sola lettura e `validateSigningDebug` non poteva creare il keystore in
  `$XDG_CONFIG_HOME/.android`. Il keystore copiato è quello esistente (stesso identificativo), `.sandbox/`
  è escluso da Git.
- Compatibilità iOS, `:core:compileKotlinIosArm64`: verde offline dopo due accorgimenti d'ambiente.
  1. Mancava in cache `kotlinx-serialization-json-iosarm64:1.8.1` (con `kotlinx-serialization-core-iosarm64`
     e le varianti `iossimulatorarm64`); una sola esecuzione online ha scaricato i `.pom`, i `.module` e i
     `.klib` di json/core 1.8.1 per arm64 e simulatorarm64. Quella esecuzione si è poi fermata sul
     toolchain Kotlin/Native (`~/.konan/.../.lock`, HOME in sola lettura), senza altri download.
  2. Kotlin/Native scrive un lock dentro `~/.konan`; il prebuilt 2.4.21 (763 MB) è stato copiato in
     `.sandbox/konan` e si passa `-Pkonan.data.dir=/home/chara/Songlass/.sandbox/konan`. Dopo di che la
     compilazione offline è verde.
- `:shared:compileKotlinIosArm64`: **verde offline**, quindi `shared` consuma correttamente l'`api`
  kotlinx-serialization-json di `core` (e l'actual iOS nullo non rompe la compilazione).
- Non verificato: qualunque traffico di rete reale (Android, emulatore, iOS), installazione dell'APK,
  comportamento effettivo di timeout/redirect/limite del corpo.

## File toccati

- `gradle/libs.versions.toml` (versioni e alias delle tre librerie)
- `core/build.gradle.kts` (Ktor in `androidMain`, JSON `api` in `commonMain`)
- `core/src/commonMain/kotlin/dev/cmdrchara/songlass/core/net/` (5 file)
- `core/src/androidMain/kotlin/dev/cmdrchara/songlass/core/net/HttpTransport.android.kt`
- `core/src/iosMain/kotlin/dev/cmdrchara/songlass/core/net/HttpTransport.ios.kt`
- `core/src/commonTest/kotlin/dev/cmdrchara/songlass/core/net/` (5 file)
- `docs/design/network-foundation-2026-10-27.md` (questo documento)

Nessuna modifica a `CLAUDE.md`, `docs/ROADMAP.md`, manifest, `shared`, `theme-*`, `AppGraph`.

## Prossimi passi (fuori perimetro)

- #9: provider copertine iTunes Search API sopra `HttpTransport` + helper JSON.
- #12: Last.fm con chiave configurabile, POST form e gestione errori con `retryable`.
- Eventuale migrazione dei trasporti testi (`LRCLIB`, `AMLL`) sul nuovo contratto, mantenendo le loro
  politiche di rate limit e cache.
- Engine iOS quando esisterà una prova su dispositivo.
