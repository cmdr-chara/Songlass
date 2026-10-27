# Scrobbling Last.fm nativo (#12)

27 ottobre 2026. Base `0ffb850` (branch `main`, working tree condiviso con altri agenti). Nessun
commit: integra il Lead. Usa le fondamenta di rete di `docs/design/network-foundation-2026-10-27.md`.

## Perimetro

Aggiunto:

- `core/scrobble/` senza UI: firma MD5 delle richieste, client `auth.getToken` /
  `auth.getSession` / `track.updateNowPlaying` / `track.scrobble`, classificazione degli errori,
  regola Last.fm sull'ascolto, coda persistente con backoff e dedupe, orchestratore `LastFmScrobbler`,
  chiavi (`LastFmStorageKeys`) e adattatore delle preferenze (`lastFmConfig`).
- MD5 come `expect`/`actual`: `MessageDigest` su Android, CommonCrypto su iOS.
- Preferenze opt-in e credenziali API configurabili sul dispositivo (nessun segreto nel repository),
  `SettingsTarget` con sinonimi IT/EN.
- Pagina Impostazioni → Last.fm in un file dedicato (`LastFmSettingsPage.kt`), testi IT+EN in
  `values/lastfm.xml` e `values-it/lastfm.xml`.
- Aggancio al flusso di ascolto esistente (`PlayCounter`/`ListeningHistory`) con un solo punto di
  osservazione aggiuntivo in `AppGraph`, senza duplicare eventi.
- Test con trasporto finto: nessuna rete durante i test.

Non aggiunto: engine HTTP iOS (resta `null`), download/upload di audio, lavoro in background con
scheduler di sistema (nessun `WorkManager`), cifratura della sessione, multi-account.

## Perché un client nativo

L'utente ha scelto un client nativo con API key/secret configurabili localmente, non un servizio
terzo. Le chiamate passano dal `HttpTransport` condiviso (solo HTTPS, corpo limitato, timeout,
nessun redirect) e dalla coda locale. Non c'è nessun SDK Last.fm né dipendenza nuova.

## Configurazione delle credenziali (nessun segreto nel repo)

Last.fm richiede una coppia `api_key` + shared secret per firmare ogni richiesta. Songlass **non**
include queste credenziali nel repository: la funzione nasce **disattivata** e con spiegazione
esplicita finché l'utente non incolla la propria coppia nella pagina Impostazioni → Last.fm.

- Chiavi: `lastfm.api_key`, `lastfm.api_secret` (KeyValueStore, testo semplice).
- Sessione: `lastfm.session.key`, `lastfm.session.username` (KeyValueStore, testo semplice).
- Coda: `lastfm.queue.v1`.

Il prefisso `lastfm.` è deliberato: il backup `.songlass` v1 esporta solo `settings.*`, `library.*`
e `home.*`, e quindi **non** trascina credenziali, chiave di sessione o coda su un altro dispositivo
o in un file condiviso. Conseguenza dichiarata: reinstallando l'app la funzione va riconfigurata.

Limite noto e dichiarato: né il segreto API né la chiave di sessione sono cifrati da Songlass; sono
protetti solo dallo spazio dati privato dell'app garantito dal sistema operativo. Non esiste un
portachiavi comune tra Android e iOS senza nuove dipendenze, quindi la scelta è documentata invece
che mascherata. La pagina non mostra mai il segreto già salvato: i campi partono vuoti e servono a
sostituirlo.

## Firma delle richieste

`md5(concatenazione ordinata di "nome"+"valore" + secret)`, con `format`, `callback` e `api_sig`
esclusi dal calcolo; il corpo è un form POST a `https://ws.audioscrobbler.com/2.0/`. I nomi dei
parametri sono quelli pubblici Last.fm, mai input dell'utente. Le richieste con sessione aggiungono
`sk` (incluso nella firma). L'URL di autorizzazione è
`https://www.last.fm/api/auth/?api_key=…&token=…`, con i componenti codificati.

L'MD5 non protegge nulla di locale: è il formato del protocollo. Il traffico è HTTPS e il
`User-Agent` è quello fisso del trasporto, senza identificatori di installazione o dispositivo.

## Flusso di autorizzazione (token → sessione)

1. `auth.getToken` (firma con key+secret) restituisce un token.
2. La pagina apre la URL di autorizzazione nel browser del sistema; l'utente concede l'accesso al
   proprio account Last.fm.
3. Al ritorno, "Ho autorizzato Songlass" esegue `auth.getSession` e salva `session.key` +
   `session.username`. Un collegamento riuscito attiva anche l'interruttore: l'utente ha appena
   chiesto di collegare l'account, e può comunque disattivarlo.
4. "Scollega" cancella chiave di sessione e coda, lascia le credenziali API. "Scollega e dimentica"
   cancella anche le credenziali e disattiva la funzione, con conferma.

Un errore nella prima o nella seconda chiamata è mostrato come testo classificato (mai il messaggio
grezzo del server). Token e URL non sono persistiti: solo la sessione finale.

## Regola d'ascolto

Last.fm accetta uno scrobble se il brano dura **più di 30 secondi** ed è stato ascoltato per **metà
della durata o 4 minuti, il minore**. `LastFmListenRule` implementa esattamente questo;
`LastFmListenTracker` riceve gli stessi token di `PlayCounter` (occorrenza e discontinuità, tempo
monotono, `playing` senza buffering) e accredita il minore tra progresso osservato e tempo
trascorso. Un seek, una ripresa avanti, una pausa o il buffering non regalano credito; un'occorrenza
produce al massimo uno scrobble, anche se la riproduzione continua.

Il timestamp inviato è **l'inizio dell'ascolto** (`ora dell'ultima occorrenza − posizione iniziale`),
come documenta Last.fm, e non il momento in cui la soglia viene raggiunta.

## Coda persistente

- Un file per coda su `lastfm.queue.v1`, formato testuale versionato con separatori e percent-escape
  dei caratteri speciali: i tag reali (`%`, separatori) sopravvivono al round trip.
- Dedupe per occorrenza: `(timestamp, artista, titolo)`; un doppione non entra due volte.
- Limite: 200 ascolti; a coda piena si scarta il più vecchio.
- Backoff esponenziale su errori ritentabili: 30 s, 2 min, 10 min, 30 min, 2 h, 6 h (poi 6 h);
  dopo 8 tentativi l'ascolto viene scartato invece di ritentare per sempre.
- **Rimozione prima dell'invio**: il batch esce dalla coda prima della richiesta. Un crash durante
  la richiesta può perdere quegli ascolti, ma non può duplicarli. È la scelta documentata a favore
  del dedupe richiesto.
- Espulsione del batch: al massimo 50 ascolti per richiesta (limite Last.fm).
- La coda sopravvive al riavvio perché è nel KeyValueStore; il ciclo di invio è una coroutine nello
  scope di processo con sveglia su nuova occorrenza e tick di 60 s. Nessuna chiamata di rete sul
  thread di riproduzione.

## Errori classificati

| Categoria | Codici/condizioni | Effetto |
|---|---|---|
| `Offline` | errori di trasporto `Network`/`Timeout` | backoff, coda intatta |
| `RateLimited` | HTTP 429, codice 29 | backoff, coda intatta |
| `ServerError` | HTTP 5xx, codici 8/11/16 | backoff, coda intatta |
| `SessionExpired` | codici 9/14/15/17 | sessione da rinnovare; nessun nuovo invio finché non si ricollega la stessa sessione |
| `RejectedCredentials` | codici 4/10/13, HTTP 401/403 | blocco finché credenziali/sessione non cambiano |
| `Suspended` | codice 26 | blocco, spiegazione dedicata |
| `MalformedResponse` | JSON non valido, codici 2/3/5/6/7, altro | ritentato con backoff fino al limite |

Dopo un `SessionExpired` o `RejectedCredentials` la coda resta intatta: gli ascolti vengono inviati
dopo la riconnessione, perché Last.fm accetta timestamp passati.

Il "now playing" è best effort: non entra mai in coda, è limitato a una richiesta per occorrenza e
un throttling di 15 s, e un suo errore non tocca la coda.

## Integrazione con il player

`LastFmScrobbler.observePlayback(...)` riceve gli stessi campioni che alimentano `PlayCounter` in
`AppGraph` (coda, stato del player, timeline, sospensione del ripristino). Una sola chiamata in più
nel `combine` esistente: nessun secondo collettore, nessun doppione, nessun blocco del player.
L'istanza vive in `AppGraph` (`val lastFm`), quindi sopravvive alla schermata e usa lo scope di
processo; la pagina non crea mai un secondo client.
Quando la funzione è disattivata o senza chiave, `observePlayback` non fa nulla oltre all'aggiornamento
locale del tracker.

## UI

`LastFmSettingsPage.kt` usa solo primitive condivise (`SettingsPage`, `SettingsPageTitle`,
`SettingsGroup`, `SettingsToggleRow`, `ListRow`, `FormField`, `ActionSheet`), quindi funziona nei tre
stili senza `if (stile == …)`. Contenuti: interruttore, stato account, collegamento in due passi,
credenziali API, coda in attesa con "Riprova ora", errore classificato, privacy, "Scollega e
dimentica" con conferma. La voce è visibile solo dove `platformHttpTransport()` esiste: su iOS la
funzione è nascosta, come da fondamenta di rete.

## Test

Vedi `docs/verification/lastfm-scrobbling-2026-10-27.md` per ciò che è stato eseguito e per i limiti
(nessuna chiamata reale a Last.fm, nessun dispositivo, iOS non supportato).
