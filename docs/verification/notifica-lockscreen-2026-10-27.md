# Notifica e schermata di blocco — 27 ottobre 2026

Voce 10 della sequenza Poweramp richiesta il 22 ottobre: notifica multimediale e schermata di blocco.
Nessuna nuova dipendenza: si usa Media3 1.11.1 già presente (`gradle/libs.versions.toml`). Nessuna modifica al
motore audio, alla coda, ai metadati dei brani o ai comandi della sessione, quindi Android Auto e le sessioni
esterne (Bluetooth, cuffie, comandi di sistema) restano sul percorso esistente.

Le API sono state verificate sul bytecode reale dell'artefatto 1.11.1 nella cache Gradle
(`.gradle-home/caches/modules-2/files-2.1/androidx.media3/media3-session/1.11.1/.../media3-session-1.11.1.aar`,
classi estratte e lette con `javap`), non su documentazione di altre versioni. Nota utile emersa dall'audit:
in 1.11.1 `MediaLibrarySession` è una classe annidata di `MediaLibraryService`
(`MediaLibraryService$MediaLibrarySession`), e per questo `PlaybackService` può nominarla senza qualificarla.

## Cosa era già presente (audit sul codice e sull'AAR 1.11.1)

- **Sessione e coda.** `PlaybackService` ospita una `MediaLibrarySession` con `QueueForwardingPlayer`, che
  dichiara `COMMAND_SEEK_TO_PREVIOUS`, `COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM`, `COMMAND_SEEK_TO_NEXT`,
  `COMMAND_SEEK_TO_NEXT_MEDIA_ITEM` e inoltra skip a `PlaybackController`
  (`QueueForwardingPlayer.kt:116-124`, `:175-186`). `COMMAND_PLAY_PAUSE` arriva da ExoPlayer.
- **Azioni nella notifica.** Il provider predefinito costruisce i pulsanti da quei comandi: precedente se sono
  disponibili i due comandi di skip indietro, riproduci/pausa se è disponibile `COMMAND_PLAY_PAUSE`, successivo
  se sono disponibili i due comandi di skip avanti; con tre pulsanti li mette tutti nella vista compatta
  (`DefaultMediaNotificationProvider.getMediaButtons` / `addNotificationActions`, verificato nel bytecode).
  Le tre azioni richieste c'erano quindi già, senza codice dell'app.
- **Titolo e artista.** Il brano corrente arriva alla sessione con `title`, `artist`, `album`, `albumArtist`,
  numero di traccia/disco e `artworkUri` valorizzato con la chiave canonica della copertina incorporata
  (`Media3AudioPlayer.kt:1469-1486`). Il provider predefinito usa `title` come titolo e `artist` come testo
  secondario (`getNotificationContentTitle` / `getNotificationContentText` nel bytecode).
- **Copertina grande.** `PlaybackService` imposta `EmbeddedArtworkBitmapLoader` come `BitmapLoader` della sessione
  (`PlaybackService.kt:73`). Il provider predefinito carica la large icon da `BitmapLoader.loadBitmapFromMetadata`,
  limitata per la notifica e memorizzata in cache da `SizeLimitedBitmapLoader`/`CacheBitmapLoader`; lo stesso
  caricatore alimenta i metadati legacy da cui la UI di sistema prende la copertina della schermata di blocco. Le
  viste di Android Auto leggono invece le URI di `ArtworkProvider` per le liste e la sessione per il brano corrente.
  La copertina incorporata (fino a 512 px, `EmbeddedArtworkBitmapLoader.kt:42`) era quindi già servita a notifica e
  lock screen, come registrato in `docs/PROJECT-HISTORY.md` (notifica e lock screen con copertina tramite il
  BitmapLoader Media3).
- **Schermata di blocco.** Il provider predefinito imposta `setVisibility(VISIBILITY_PUBLIC)`,
  `setOnlyAlertOnce(true)`, `setOngoing(false)` e lo stile MediaStyle con gli indici compatti (bytecode). Su
  `minSdk 33` il pannello notifiche e la schermata di blocco mostrano la scheda media di sistema, costruita dalla
  sessione: titolo, artista, copertina, trasporto e posizione non dipendono dal layout della notifica.
- **Canale e permesso.** Il canale è quello predefinito di Media3 (`default_channel_id`), con nome localizzato
  dalle risorse della libreria («Ora in riproduzione» in italiano), importanza bassa e nessun suono. Le notifiche
  di sessione multimediale sono esenti da `POST_NOTIFICATIONS` (già annotato nel progetto), quindi il manifest
  non richiedeva modifiche; il servizio aveva già `foregroundServiceType="mediaPlayback"`.
- **Avanzamento.** Il provider predefinito non imposta una barra di avanzamento nel template della notifica
  (nessuna chiamata a `setProgress` nel bytecode): su Android 13+ la posizione/seekbar della scheda media è
  responsabilità della UI di sistema, letta dalla sessione. Non è stato aggiunto un avanzamento finto lato app.

## Cosa mancava

1. **Il tocco non apriva l'app.** `MediaSession.Builder` non aveva mai `setSessionActivity`, quindi la sessione
   esponeva `getSessionActivity() == null`; il provider predefinito imposta il content intent proprio con quel
   valore, e la notifica restava senza intent (tap sulla notifica e sulla scheda della schermata di blocco senza
   effetto). Era il vuoto più visibile della funzione.
2. **Icona di stato generica.** Senza `setSmallIcon`, l'icona piccola è `media3_notification_small_icon`, cioè il
   glifo «play» generico di Media3, non il marchio dell'app.
3. **Sottotitolo senza album.** Il testo secondario era solo `artist`; nessun uso di `albumTitle` nel template.

## Cosa è stato aggiunto

- **`PlaybackService.sessionActivity()`** (`PlaybackService.kt:103-108`): `PendingIntent.getActivity` verso
  `MainActivity` (`FLAG_ACTIVITY_SINGLE_TOP`, `FLAG_IMMUTABLE | FLAG_UPDATE_CURRENT`), passato a
  `MediaLibrarySession.Builder.setSessionActivity` (`PlaybackService.kt:75`). Il tocco su notifica e scheda di
  blocco riporta l'app in primo piano; nessuna logica di sblocco o di autenticazione viene aggirata, è il normale
  avvio dell'Activity. Su API 31+ Media3 richiede un PendingIntent di tipo activity
  (`MediaSession.setSessionActivity` verifica `PendingIntent.isActivity`): `getActivity` lo soddisfa.
- **`SonglassMediaNotificationProvider`** (nuovo, `androidApp/.../playback/SonglassMediaNotificationProvider.kt`):
  sottoclasse di `DefaultMediaNotificationProvider`. Imposta
  `setSmallIcon(R.drawable.ic_stat_songlass)` e sostituisce il testo secondario con «artista · album» quando
  entrambi esistono (altrimenti artista, altrimenti album, altrimenti il comportamento predefinito). Tutto il resto
  — content title, large icon, azioni, visibilità, gruppo, chronometer, content/delete intent — resta quello del
  provider Media3, quindi non si duplica né si riscrive la notifica di sistema. Il canale resta quello predefinito
  di Media3: un id nuovo avrebbe creato un secondo canale orfano su installazioni esistenti, per un vantaggio solo
  nominale.
- **`drawable/ic_stat_songlass.xml`** (nuovo): icona di stato monocromatica 24 dp, viewport 108, con lo stesso
  glifo cuore/dieci barre del launcher. La geometria viene da `design/icon/build_style_icons.py`
  (`glyph_bars(SAFE)` + `heart(SAFE)`), racchiusa in un `<group>` con scala 1.372 per portare il glifo di 65,6 unità
  a 20 dp di contenuto nei 24 dp dell'icona (2 dp di margine, come le icone di notifica di piattaforma). È
  monocroma (bianco pieno): il colore lo applica il sistema. È l'unica risorsa icona non emessa dallo script di
  generazione; se il glifo cambia va rigenerata (vedi «Prove aperte»).
- **Stringa `notification_media_subtitle`** (nuovi file `values/notification_strings.xml`,
  `values-it/notification_strings.xml`): formato posizionale `%1$s · %2$s`, così il separatore e l'ordine restano
  traducibili. Nessun'altra stringa o preferenza. I file esistenti di stringhe non sono stati toccati.

Niente preferenze utente: il comportamento aggiunto è quello standard di piattaforma e non c'è una scelta reale da
esporre; le impostazioni sono inoltre in carico a un altro agente e non sono state toccate.

## Cosa è stato lasciato com'è, deliberatamente

- **Sfondo e colori della notifica.** Su Android 13+ la scheda media è disegnata dal sistema; un colore di sfondo o
  un accento forzato non sarebbero «coerenti con il tema» ma un finto chrome di sistema. Non è stato aggiunto
  nessun colore, nessuna imitazione di marchi Apple/Google e nessun colore Apple Music.
- **Barra di avanzamento.** Non impostata nel template: la scheda di sistema la ricava dalla sessione. Non è stata
  aggiunta una `setProgress` separata che potrebbe disallinearsi dalla posizione reale.
- **Pulsanti extra (shuffle/repeat).** Non aggiunti: la scheda di sistema mostra il trasporto standard e cambiare
  il layout dei comandi avrebbe toccato la sessione condivisa con Auto/Bluetooth. Coda e comandi non sono stati
  modificati.
- **Canale e manifest.** Nessun nuovo canale, nessun permesso, nessuna modifica ad `AndroidManifest.xml`.
- **Nessuna nuova dipendenza**; nessun intervento su motore audio, EQ, widget o impostazioni.

## Verifiche

- **Gate Android (offline, wrapper serializzato)**:
  `./.sandbox/gradle.sh --offline -q :androidApp:assembleDebug :androidApp:lintDebug` → exit 0.
  Lint `0 errors, 18 warnings`, invariato rispetto alla baseline. Anche
  `:androidApp:validateSigningDebug --rerun-tasks` è stato eseguito con successo dopo l'aggiornamento del wrapper
  (`ANDROID_USER_HOME` nel workspace + copia del debug keystore): il keystore usato ha lo stesso md5 di
  `~/.config/.android/debug.keystore`, quindi l'`install -r` su build di QA precedenti resta compatibile.
  Log: `.sandbox/logs/notification-lock-gate.log`, `.sandbox/logs/notification-lock-gate2.log`.
  Il codice Kotlin di questa funzione non è cambiato dopo quel build verde; l'unica modifica successiva è lo
  spostamento della stringa in due file nuovi. I rebuild delle 13:44, 13:52, 13:56 e 14:00 sono stati fermati da
  file in lavorazione di altri agenti (`core/.../DownloadedArtworks.kt`, poi `shared/.../OnlineArtworkScreen.kt`,
  `App.kt`, `LastFmSettingsPage.kt`), non da questo delta (`logs/notification-lock-gate-final*.log`). Il delta
  risorse è stato comunque validato da solo: `:androidApp:processDebugResources` → exit 0
  (`logs/notification-lock-resources.log`). Il gate integrato finale resta al Lead, che committa l'albero condiviso.
- **Contenuto dell'APK (verifica statica, non runtime)**: `aapt2 dump resources` elenca
  `drawable/ic_stat_songlass` e `string/notification_media_subtitle`; il file
  `res/drawable/ic_stat_songlass.xml` è impacchettato e `SonglassMediaNotificationProvider` compare in
  `classes18.dex`. SHA-256 dell'APK ispezionato:
  `5b8be8148eef5abca0ce840b5761b97f8c8758fc08251a95a38c7846f27f6041` (build delle 13:31, 57.527.084 byte).
  In quella build la stringa era ancora nei file `values*/strings.xml` esistenti (stesso nome e stesso valore);
  è stata poi spostata nei due file nuovi dedicati e la sola compilazione delle risorse è stata rieseguita come
  sopra. Avvertenza: il working tree è condiviso con altri agenti, quindi l'APK contiene anche il loro lavoro non
  committato; il delta di questa funzione è isolato nei file elencati sopra, e il commit lo fa il Lead.
- **Geometria dell'icona**: gli stessi path del drawable, resi con `rsvg-convert` (non con il renderer Android)
  mostrano il cuore e le dieci barre centrati e non tagliati a 20 dp di contenuto su 24 dp
  (`.sandbox/logs/screens/notification-icon-preview.png`). È un controllo della geometria, non una prova
  dell'aspetto finale nel sistema.
- **Prova runtime sull'emulatore: non ottenuta.** L'AVD `songlass_api37` è partito in modalità software (niente
  KVM/GPU host). Cronologia misurata: `adb devices` lo mostra come `device` dalle 13:13; `SurfaceFlinger` dichiara
  «Boot is finished» alle 13:32; `sys.boot_completed=1` alle 13:35. Ma il sistema non è utilizzabile:
  `system_server` è morto e ripartito due volte (`DeadSystemException: The system died` per SystemUI, permission
  controller e altri processi alle 13:28 e 13:32; cinque voci nel buffer crash), alle 13:42 `dumpsys user` va in
  timeout. Il volume esterno è `emulated;0 unmountable` all'avvio; `sm mount emulated;0` lo monta per pochi minuti
  alle 13:39 (un brano copiato, il secondo interrotto), poi la FUSE muore («Transport endpoint is not connected»)
  e `/sdcard` non è più scrivibile. `adb install` risponde `Can't find service: package` alle 13:34 e fallisce di
  nuovo alle 13:41, dopo il boot. Non è quindi stato possibile installare l'APK, avviare una riproduzione,
  acquisire screenshot di notifica o lock screen, né eseguire `dumpsys notification` / `dumpsys media_session`.
  Nessuno screenshot di notifica o lock screen in `.sandbox/logs/screens/`; l'unico file è l'anteprima
  dell'icona citata sopra. **Compilato e ispezionato staticamente ≠ provato sul dispositivo.**

## Limiti e prove aperte

- Prova runtime (da fare su telefono o AVD con KVM/GPU): notifica con copertina grande, titolo/artista, precedente /
  riproduci-pausa / successivo, seekbar di sistema, tap che apre l'app da notifica e da schermata di blocco,
  icona di stato dell'app, notifica che resta in pausa e sparisce quando previsto, comportamento in lock screen.
- Il testo «artista · album» raggiunge il template della notifica e la sua etichetta di accessibilità. Su Android
  13+ la scheda di pannello/lock screen stampa il titolo e l'artista dei metadati della sessione: l'album non è
  garantito su quella scheda (limite di piattaforma, non dell'app); non è stato alterato `artist` per forzarlo.
- Android Auto e sessioni esterne: per costruzione non toccati (nessun cambiamento a metadati, comandi, player o
  provider della libreria), ma la regressione va confermata a runtime insieme alla prova precedente.
- TalkBack e testo grande sulla scheda di sistema non sono stati provati.
- L'icona di stato è oggi l'unica risorsa icona non emessa da `design/icon/build_style_icons.py`; se il glifo
  cambia, va rigenerata a mano. Sarebbe preferibile che lo script la emetta (fuori dallo scope di questa
  funzione), così non può divergere.
- Nessun commit e nessun push: committa il Lead. Nessuna modifica a `CLAUDE.md`, `docs/ROADMAP.md`,
  `core/`, `theme-*`, `TrackMenu`, `NowPlayingScreen` o `App.kt`.
