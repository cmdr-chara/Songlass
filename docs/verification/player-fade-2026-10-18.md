# Player: aspetto scelto e dissolvenza — 18 ottobre 2026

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
