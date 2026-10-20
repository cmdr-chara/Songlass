# Player: aspetto scelto e dissolvenza — 18 ottobre 2026

**Stato corrente:** mantenuto il rientro della cover nella miniatura, con un solo proprietario
visibile dell'immagine e pannello sempre largo quanto la cover. La prova di sola dissolvenza e
stata rimossa dopo il chiarimento dell'utente. Vedi l'ultima sezione; le sezioni precedenti sono
la cronologia delle verifiche e dei tentativi.


Base: `3a8363c`, branch `main`.

## Comportamento

Una copertina con bordo nero rendeva scuro tutto il player anche in Chiaro. Ora la palette dei controlli
usa l'aspetto scelto e la tonalità della copertina. Rimangono invariati copertina a tutta larghezza,
altezza, curve di dissolvenza, disposizione e componenti Liquid/Material.

La testata segue invece il contrasto dell'immagine: `rememberArtworkHeaderIsDark` campiona il quarto
superiore della copertina e sceglie il primo piano bianco/nero con contrasto maggiore. Il pulsante Chiudi
usa la stessa scelta. Rimosso il velo chiaro che creava una fascia grigia sulla copertina nera.

`SystemBarAppearance` distingue stato e navigazione su Android: icone chiare sulla testata nera,
indicatore scuro sul fondo chiaro. Coda, testi e copertina espansa usano l'aspetto del player.
Le pagine album/playlist mantengono la precedente gestione della tinta. Nessuna dipendenza o asset aggiunto.

## Controlli automatici

```sh
./gradlew -q :designsystem:testAndroidHostTest :core:testAndroidHostTest :androidApp:lintDebug :shared:compileKotlinIosArm64 :androidApp:assembleDebug
```

Passati: 230 test core e 14 test designsystem, senza errori o test saltati; lint Android, compilazione iOS
e build debug. Due nuovi test verificano il primo piano della testata con copertine nere/bianche e tutti
i 256 livelli di grigio (contrasto almeno 4,5:1 sul colore campionato). Rimane il warning preesistente
per un safe call superfluo in `App.kt`. iOS compilato, non eseguito.

## Emulatore

AVD `songlass_api37`, seriale esplicito `emulator-5554`, installazione con `adb install -r`.
Dissension in pausa: copertina originale, dissolvenza, superficie chiara e primo piano scuro in Chiaro;
superficie scura e primo piano chiaro in Scuro. Matrice visiva Liquid/Material × Chiaro/Scuro.
Coda e visualizzatore della copertina controllati separatamente; ripristinate le preferenze iniziali
Material/System. Evidenze in `/home/chara/Work/songlass-verification-2026-10-18/player-fade/`.

APK compilato: `androidApp/build/outputs/apk/debug/androidApp-debug.apk`.
SHA-256: `2af9b213e8d0b7a1ace1834f5e7566c32d378746f25efc441468a2835db37893`.

Riferimenti: [Apple HIG, Dark Mode](https://developer.apple.com/design/human-interface-guidelines/dark-mode)
e [Color](https://developer.apple.com/design/human-interface-guidelines/color), per contrasto e aspetto scelto.

## Prova del fade più basso

Base `d828a0d`: il fade normale parte al 44% della copertina (prima 28%) e termina ancora al 94%.
Con Riduci trasparenza parte al 34% (prima 20%) e termina ancora al 75%. Curva, tinta, copertina,
layout e controlli conservati; nessun dithering aggiunto in questa prova.

Controlli passati: test core, lint Android, compilazione iOS e assembleDebug. Confronto prima/dopo
su Dissension, con limiti delle viste identici per copertina, titolo e controlli.
Evidenze: `/home/chara/Work/songlass-verification-2026-10-18/player-fade-lower/`.
APK della prova: `0ec783379202c114b8ca0437465a231c8270412b0805e4973eb71d4d9f8e1cc0`. Modifica locale in prova nell'emulatore.


## Testata adattiva e rientro nel mini player

Richiesta successiva: velatura superiore e transizione di ritorno nella miniatura del mini player,
con apertura e chiusura coerenti. Base locale `d828a0d`, conservata la prova del fade piu basso.

- `rememberArtworkHeaderScrimAlpha`: campiona il quarto superiore, usa il 90esimo percentile della
  luminosita e sceglie un velo nero sufficiente per icone bianche sul colore campionato (contrasto
  almeno 4,5:1). Zero sulle copertine gia scure, massimo 56%; tenuta sul bordo superiore e dissolvenza
  completa entro il primo 15% del hero. Regola identica in Chiaro/Scuro; il fondo resta quello scelto.
- Pannello, immagine e pagina sottostante condividono un solo avanzamento anche durante il drag.
  Ancore congelate prima che la pagina si ritiri. La sola copertina viene rimisurata dal quadrato
  al rettangolo alto: il ritaglio cambia progressivamente e torna alla miniatura originale, invece
  di scalare una copertina gia ritagliata con una curva diversa da quella del pannello.
- I controlli accompagnano la superficie e svaniscono; i fade dell'immagine scompaiono nel ritorno.
  Coda/testi cedono gradualmente lo sfondo alla copertina durante la chiusura. La copertina invisibile
  non intercetta tocchi e non espone azioni accessibili dietro tali pannelli.
- `GlassLook.playerOpenMotion`, `playerCloseMotion`, `playerThumbnailShape`: default Liquid con molla
  smorzata e miniatura asimmetrica; override Material con molle senza rimbalzo e raggio 14 dp.
- Il tema riceve la copertura effettiva della barra di stato: niente icone bianche sulla Home chiara
  gia scoperta. Riduci movimento mantiene una dissolvenza breve senza morph; Riduci trasparenza
  mantiene il fade inferiore anticipato e la protezione funzionale della testata.

Verifica automatica del candidato: 230 test core e 17 designsystem, lint Android, assembleDebug e
compilazione Kotlin iOS Arm64 passati. Tre nuovi test coprono tutti i 256 grigi, i colori saturi
chiari/scuri, copertina nera e assenza di campioni. Non e una garanzia di contrasto su ogni singolo
pixel di una copertina eterogenea. Rimane il warning preesistente sul safe call di `App.kt`.
iOS compilato, non eseguito.

Evidenze e script della verifica nell'emulatore: `/home/chara/Work/songlass-verification-2026-10-18/player-transition/`.
Le catture native sono il riferimento per il fade: l'indagine precedente ha localizzato il salto
nero/grigio fra l'output Android e la superficie X11 dell'emulatore, prima del compositor; le prove
su oscuramento, blur, alpha e FP16 di Hyprland non lo eliminano. Tale difetto non viene corretto
cambiando la curva dell'app. Indagine: `../fade-display-investigation/REPORT.md` nella cartella delle evidenze.
Nessuna dipendenza o asset aggiunto.


Matrice manuale del candidato finale: Liquid/System (sistema chiaro), Liquid/Dark,
Material/Light e Material/Dark; apertura/chiusura e mini player ricontrollati per ciascuno.
Heartbeat come copertina di confronto. Posizioni native di hero, titolo, Chiudi, trasporto,
casuale/ripeti, volume, testi e coda identiche alla cattura precedente alla modifica.
Il ritaglio superiore della cover e identico nei quattro casi (eccetto le aree delle icone).
Provati anche trascinamento completo, trascinamento breve con ritorno, chiusura con Indietro
da coda/testi e riapertura sulla copertina. Provati Riduci movimento e Riduci trasparenza;
preferenze riportate a Liquid/System, entrambe le riduzioni disattivate.
APK finale: `1e8db7452c891eb88c84a691d3545ce9c6c03a5a515e71f19e53066e9ccfba62`.

Ultimo controllo: tre catture con gesto mantenuto (`drag-progression.png`) mostrano il ritorno
progressivo della copertina, senza il taglio che lasciava un'immagine grande sul bordo del pannello.
Durante il ritiro della pagina le icone restano chiare sulla fascia nera, poi passano al contrasto
della Home; coda/testi a pieno schermo mantengono invece il contrasto dell'aspetto scelto.
`onStatusBarAppearanceChange` restituisce un override opzionale, nullo quando la pagina sottostante
riprende possesso della barra di stato. Nessuna modifica alle impostazioni del desktop.


## Revisione della chiusura: niente copertina volante

L'utente ha rifiutato la fase intermedia della precedente transizione: la cover diventava piccola
sul bordo sinistro di un pannello ancora grande, e alla fine si sovrapponeva alla miniatura reale.
La nuova chiusura congela la geometria del contenuto e sposta/dissolve l'intero player come una
sola superficie. Immagine, fade e controlli mantengono le loro proporzioni; l'opacita arriva a zero
prima del mini player. Il trascinamento usa lo stesso trattamento e un gesto breve torna all'origine.
Da coda e testi non compare piu una copertina durante la chiusura. L'apertura conserva il proprio
morph, mentre Riduci movimento conserva la dissolvenza breve. Nessun cambiamento al fade a player aperto.
I paragrafi precedenti sul rientro della copertina documentano il tentativo ora sostituito.


Verifica di questa revisione: Liquid/System chiaro, Liquid/Dark, Material/Light e Material/Dark;
chiusura dal pulsante, drag lungo, drag breve con ritorno, chiusura da coda/testi e riapertura.
Tre catture a dito fermo mostrano l'assenza della cover separata e del pannello vuoto:
`/home/chara/Work/songlass-verification-2026-10-18/player-dismiss/dismissal-progression.png`.
Quando l'opacita arriva a zero l'overlay viene smontato: verificata riapertura dal mini player dopo
180 ms senza aspettare che la pagina sotto completi la molla. Preferenze ripristinate a Liquid/System,
Riduci movimento e Riduci trasparenza disattivati; installazione senza cancellazione dati.
247 test, lint Android, assembleDebug e compilazione Kotlin iOS Arm64 passati; iOS non eseguito.
APK installato e verificato tramite SHA-256: `290af1bbf66e0f598fcede357f09854e731a6c934e55ebfb4589f81dc2d9bd5a`.
Audit finale: `/home/chara/Work/songlass-verification-2026-10-18/player-dismiss/final-audit.json`.


## Correzione richiesta: rientro senza fascia vuota o miniatura duplicata

Il chiarimento dell'utente riguarda due difetti del morph, non la rimozione del morph stesso.
Rimossa la prova di dissolvenza/scorrimento dell'intero pannello. Ora `playerArtworkFrame` ha
pannello e immagine con i medesimi bordi laterali a ogni avanzamento; per il primo 60% dell'apertura
(e l'ultimo 60% della chiusura) il pannello coincide interamente con la cover. Il corpo dei controlli
emerge gradualmente nel tratto finale. La stessa geometria viene percorsa in entrambe le direzioni.

`PlayerMorph.artworkInFlight` assegna alla transizione il disegno della cover: la miniatura reale
resta nella sua posizione di layout, ma viene nascosta tramite un layer alpha e riappare solo quando
il morph termina. L'aggancio `miniPlayerCover` e condiviso da Liquid e Material. Forma e molle
rimangono specifiche del look. Riduci movimento non nasconde la miniatura e usa la dissolvenza.

Il drag della testata scalata viene convertito in coordinate della finestra tramite le coordinate
reali del layer, anche per la velocita: evitare feedback che accelerava la chiusura quando il layer
si restringeva. A player aperto copertina, titolo, controlli, fade e testata adattiva restano invariati.

Quattro test di regressione della geometria: estremi esatti, nessuna fascia laterale vuota su
finestre verticali/orizzontali/compatte, nessun pannello dei controlli vuoto vicino alla miniatura,
clamp dell'overshoot. Nessuna nuova dipendenza.
Evidenze correnti: `/home/chara/Work/songlass-verification-2026-10-18/player-single-cover/`.

### Bordo inferiore durante il trascinamento

Il feedback successivo mostra il fondo del player fuori dallo schermo all'inizio del
trascinamento. La somma delle altezze interpolate separatamente di cover e corpo,
aggiunta allo spostamento verticale, superava l'altezza della finestra. Ora si
interpola prima l'altezza totale, poi la si divide tra cover e corpo; il corpo dei
controlli usa la stessa altezza disponibile. Il rientro e la miniatura nascosta
restano invariati. Verifica visiva lasciata all'utente, senza ripetere la matrice UI.

### Crash durante la chiusura (19 ottobre)

Riprodotto con trascinamento prolungato: `Corner size ... NaN` in
`CornerBasedShape.createOutline`. La scala verticale dei controlli diventava zero
mentre il drag era ancora attivo; la trasformazione non invertibile produceva
coordinate non finite che contaminavano il progresso. La scala conserva ora un
minimo positivo anche quando i controlli sono invisibili, e il gesto scarta delta
non finiti. Nessuna modifica ai dati o alle impostazioni dell'utente.

### Passaggio finale alla miniatura (19 ottobre)

La miniatura e la cover in transizione leggono ora lo stesso stato derivato dalla
frazione visibile, direttamente nella fase di disegno. Il passaggio non attende
più il completamento della coroutine della molla; anche un trascinamento arrivato
a zero restituisce subito la miniatura. Sotto un pixel residuo la geometria si
assesta sul punto finale. Le due immagini hanno visibilità complementare, senza
mostrare la miniatura sotto una cover ancora in movimento.
