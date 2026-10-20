# Karaoke e condivisione testi — 2026-10-19

## Contratto implementato

- Enhanced LRC conserva tempi e intervalli UTF-16 dei segmenti originali. Un segmento
  può essere parola, sillaba o gruppo, secondo la fonte: non vengono ricavati nuovi
  timestamp dall’audio o dalla divisione ortografica delle parole.
- Offset, timestamp ripetuti, trim e ordinamento mantengono coerenti testo/intervalli.
  Tempi decrescenti o oltre la riga successiva conservano il testo leggibile per riga.
  Il limite di 20.000 intervalli espansi impedisce moltiplicazioni patologiche dei ritornelli.
- Ultimo segmento senza fine esplicita: evidenziato al suo inizio, senza stimarne la durata.
  Righe senza intervalli: stima precedente. Fonte e tipo di timing restano nel modello;
  le didascalie sotto il testo sono state rimosse su richiesta dell’utente.
  Fonti/import/cache esistenti continuano a funzionare; nessun provider o formato TTML aggiunto.
- Disegno sui glifi reali, comprese righe a capo, RTL e caratteri Unicode supplementari.
  Clock locale interpolato per massimo 300 ms fra campioni del player; seek riancora,
  pausa ferma il clock, Riduci movimento evidenzia subito l’intera riga. Nessun cambio audio.
- `lyricsPresentation` in GlassLook definisce ritmo/peso/geometria per Liquid, Material e Miuix.
  Inchiostro neutro e parole cantate distinguibili su fondo derivato dalla copertina.
- Condivisione dalla testata dei testi: modale a tutto schermo, selezione leggibile con
  stato checkbox e anteprima separata. Indietro torna alla selezione, Chiudi al karaoke;
  controlli di riproduzione rimangono nella vista sottostante, senza duplicazioni nella modale.
- Estratto massimo quattro righe/240 punti di codice Unicode, in ordine del brano.
  Superare il limite non aggiunge né taglia il testo e mostra una spiegazione.
- PNG originale 1080×1350: copertina locale o segnaposto originale, titolo/artista,
  estratto e marchio Songlass. Stesso bitmap in anteprima ed export; testo adattato
  solo entro dimensioni leggibili, nessuna ellissi sulle righe condivise. Geometria e
  carattere della card vengono dai token `lyricsCardStyle` dei tre look.
- Android Sharesheet con `image/png`, ClipData e grant temporaneo di lettura sul singolo URI.
  FileProvider non esportato; unica radice `cache/lyric-cards/`, nomi SHA-256, scrittura
  AtomicFile. Pulizia limitata ai PNG generati vecchi di almeno un giorno. Aprire il
  pannello non viene presentato come prova di invio a un destinatario.

## Verifica

Comando integrato finale passato (`build-final.log`):

```sh
./gradlew :core:testAndroidHostTest :designsystem:testAndroidHostTest :androidApp:assembleDebug :androidApp:lintDebug :shared:compileKotlinIosArm64 --console=plain
```

351 test core e 24 designsystem, zero errori/fallimenti. I 13 casi nuovi coprono tempi
reali/finali, offset/ripetizioni, fallback incoerenti, Unicode, seek, espansione massima,
ordine/rimozione/limiti degli estratti. La build finale comprende le rifiniture visive,
il blocco della chiusura durante la scrittura e la maschera sui glifi visibili senza
anticipare la fine della parola per gli spazi finali o conteggiare due volte i glifi composti.

Artefatti locali: `/home/chara/Work/songlass-lyrics-2026-10-19/`.

- Brano QA silenzioso con testo originale e tempi Enhanced LRC, senza cambiare file musicali
  esistenti. Seconda variante con una copertina già presente nella libreria dell’utente,
  usata soltanto nel fixture locale, mai inclusa nei sorgenti o nell’APK.
- La prima prova è stata interrotta dall’arresto dell’AVD; riaperto senza wipe. Il nuovo
  file QA risultava vuoto dopo l’arresto, riscritto e verificato con SHA-256 prima della prova.
- Nella prima build verificati lettura Embedded, didascalia dei tempi misti (poi rimossa),
  frame stabile in pausa, limite
  di selezione, italiano/giapponese/arabo e pannello nativo, aperto senza scegliere destinatari.
- Ripetuta la prova nativa sulla build finale: pannello Android aperto e annullato,
  PNG letto dalla cache a 1080×1350 (495.583 byte), ritorno al karaoke e regione
  dei testi identica fra due screenshot in pausa (`latest-ui-proof.json`).
- Matrice finale e gesti: `ui-matrix.json`, screenshot `final-*`; una prima configurazione
  Liquid/chiaro aveva riusato un’Activity con palette vecchia: invalidata e ripetuta
  con avvio a freddo garantito, senza conteggiare il controllo iniziale come prova del chiaro.
- Dopo due arresti dell’AVD accompagnati da errori GLES, prove finali con SwiftShader.
  Display temporaneamente a 720×1608/270 dpi per ridurre il carico software: stessa
  dimensione logica, export sempre 1080×1350. Ripristinati 1280×2856/480 dpi, Liquid
  scuro e le preferenze di riduzione movimento/trasparenza iniziali (entrambe disattivate).
  AVD rimasto aperto in rendering software; nessuna conclusione sulle prestazioni hardware.
- Dopo l’installazione finale il dump di accessibilità ha restituito temporaneamente
  una radice nulla: ripetuto solo dopo una schermata viva, senza usare XML obsoleto.
  Processo finale presente e buffer crash vuoto; screenshot `final-screen-restored.png`.

## Limiti

Nessun invio a persone o servizi effettuato. TTML e fonti ulteriori richiedono lavoro
separato; un testo privo di tempi di parola non diventa karaoke preciso automaticamente.
Prove manuali mirate su emulatore, senza validazione esaustiva TalkBack, dispositivi reali
lenti o uso prolungato. iOS condiviso compilato, non eseguito; sharer nativo iOS rimandato
insieme alla libreria/player reali. Nessuna nuova dipendenza, commit o push.

## Rifinitura richiesta: rimozione didascalie

Rimosse fonte e tipo di sincronizzazione dalla vista condivisa dei tre stili; importazione
ancora disponibile a destra. `build-no-labels.log`: APK Android, lint e shared iOS passati;
APK esportato aggiornato e corrispondenza SHA-256 con la copia installata verificata.
Il tentativo di dump UI dopo installazione ha restituito radice nulla: nessuna nuova
verifica visiva manuale dichiarata per questa piccola rimozione.
