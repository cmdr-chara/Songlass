# Importazione TTML — 2026-10-20

## Comportamento

Da In riproduzione → Testi → Importa file di testo si possono scegliere anche `.ttml`
e `.xml` contenenti TTML, oltre a LRC/TXT. Restano il limite Android di 128 KiB e la
decodifica rigorosa UTF-8 o UTF-16 con BOM. Nessun provider o dipendenza aggiunto.

`LyricsParser` riconosce i documenti XML e delega a `TtmlParser` nel core condiviso.
L'importazione usa le stesse chiavi `lyrics.import.*`, priorità e backup precedenti:
un file non valido non sovrascrive l'importazione esistente. Nessuna migrazione.
La sorgente resta `LyricsOrigin.File`; non vengono aggiunte didascalie nel karaoke.

- Righe `p`, segmenti `span` annidati e `br`; namespace TTML predefinito o con prefisso,
  più documenti senza namespace. Metadati separati dal testo.
- Tempi media: clock, offset h/m/s/ms, frame/subframe e tick con i parametri dichiarati.
  I contenitori standard `par`/`seq` conservano i riferimenti relativi; una sequenza
  che richiede di inventare la fine del contenuto precedente viene rifiutata.
- Il dialetto musicale identificato da attributi nel namespace
  `http://itunes.apple.com/lyric-ttml-extensions` usa coordinate assolute del brano.
  Non si indovina il dialetto confrontando i valori numerici dei tempi.
- `begin`, `end` e `dur` restano distinti. Le finestre dei figli sono limitate dai
  genitori; gli intervalli inattivi non vengono visualizzati. Le fini note delle
  righe generano i marcatori di pausa già supportati dal modello. Un segmento senza
  fine propria o ereditata conserva `endMs = null`.
- Spazi XML e `xml:space`, CDATA, entità predefinite e riferimenti numerici; gli
  intervalli UTF-16 corrispondono al testo mostrato, anche con emoji e sillabe unite.
  I testi privi di sincronizzazione non ricevono tempi di parola inventati.
- Stesso `Lyrics` di Enhanced LRC: renderer karaoke, seek/pausa e selezione delle
  card esistenti, attraverso i tre look. Nessuna modifica a shader, audio o animazioni.

Il lettore XML è limitato e senza I/O: niente DTD, entità personalizzate, risoluzione
di risorse o richieste di rete. Limiti condivisi 128 Ki caratteri, 5.000 righe
(inclusi i marcatori di pausa), 20.000 intervalli; XML con profondità massima 32,
25.000 nodi e 64 attributi per elemento. Input malformati o timing non supportati
sono rifiutati interamente, senza mostrare il markup come testo.

## Verifica

63 test mirati dei testi passati, inclusi dieci nuovi casi TTML e un nuovo caso del
repository: coordinate standard/Apple, parametri temporali, sequenze anche annidate,
clipping, pause, Unicode/spazi, namespace e limiti; rigetto DTD/XML malformati e
persistenza senza sovrascrittura. Passano anche i casi LRC, karaoke e condivisione.

```sh
./gradlew -q :core:testAndroidHostTest --tests 'dev.cmdrchara.songlass.core.lyrics.*' \
  :androidApp:assembleDebug :androidApp:lintDebug :shared:compileKotlinIosArm64
```

Build release R8 con le proprietà `android.injected.signing.*` sul keystore debug
esistente, senza modificare `build.gradle.kts`. È una firma di sviluppo per prove,
non la chiave definitiva di pubblicazione. Artefatti e log:
`/home/chara/Work/songlass-ttml-2026-10-20/` (`build-integrated.log`, `checks.json`).

Le prove UI usano la build debug finale; la release è verificata per build e firma.

Verifica nativa su `emulator-5554`, Android API 37, con il brano QA silenzioso già
presente: selettore reale per `.ttml` UTF-8 e `.xml` UTF-16, testo conservato dopo
riavvio, DTD rifiutato lasciando l'import precedente intatto; righe e highlight
ispezionati in Liquid/Material/Miuix scuri, selezione di due righe e anteprima card
Miuix. Nessun invio a persone o servizi. L'XML di SharedPreferences aggiunge spazi
esterni dopo la radice: la prova confronta il contenuto originale e tollera soltanto
questa coda di whitespace, non cambia il testo interno per far passare il controllo.

Fixture TTML con tre righe originali create per la prova; nessun testo o codice
importato dalle reference. Musica esistente conservata. Preferenze e pulizia dei
soli file QA sono registrate in `restore.json`.

## Limiti

È un importatore di testi, non un renderer TTML completo: stili, layout/regione,
animazioni ed estensioni visuali del documento non vengono riprodotti. I contenuti
di metadati non sono versi. Il modello conserva i segmenti temporizzati ma non
aggiunge una vista multivoce simultanea o una selezione di traduzioni.
Time base clock/SMPTE, wallclock e sequenze ambigue vengono rifiutati.
La sola presenza del namespace iTunes, senza attributi di estensione, non cambia
la semantica standard del documento.

Nessun download automatico di TTML, estrazione da servizi o nuovo provider.
Il selettore iOS resta rimandato al blocco iOS reale; qui compila il parser comune,
non si dichiara esecuzione su iPhone. Prove UI mirate in scuro, non QA esaustiva
di accessibilità, lingue, apparenze o hardware reale. Nessun commit o push.

Riferimenti di formato consultati, senza copiarne codice o testi d'esempio:
[W3C TTML2](https://www.w3.org/TR/ttml2/),
[Apple Music Specification](https://help.apple.com/itc/musicspec/en.lproj/static.html),
[Apple Video and Audio Asset Guide](https://help.apple.com/itc/videoaudioassetguide/en.lproj/static.html).
