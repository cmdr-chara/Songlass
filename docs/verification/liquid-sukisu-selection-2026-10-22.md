# Navbar Liquid: selezione ispirata a SukiSU — 22 ottobre 2026

Reference visiva locale: `/home/chara/Work/sukisu-ui-study-2026-10-19/screenshots/miuix-home-glass.png` (SukiSU UI Preview, non attestazione della release Ultra).
Confrontata con la navbar compatta precedente. Nessun codice o asset SukiSU copiato.

La lente Android usa una tinta neutra sulla cattura ottica comune, senza la schiaritura aggiuntiva del materiale rialzato; ombra attenuata. Il salto durante il cambio scheda e l'ingrandimento delle icone sono ridotti; etichette normali/medie anziché tutte semibold. Dimensioni adattive 272×56 dp, Cerca separata, ponte e SpringFollower conservati.

Non è una replica identica: Cerca rimane separata secondo la preferenza precedente; font, icone e renderer restano quelli originali Songlass. iOS conserva il materiale Haze precedente; condivide la modifica a etichette/movimento. Material e Miuix non modificati.

Gate offline Android passato: core e design system host test, assembleDebug e lintDebug. APK installato con `install -r` e avviato nell’emulatore; screenshot Liquid chiaro e scuro ispezionati. Nessun errore NavigationGlass/AndroidRuntime nel log controllato. Nessuna nuova misura prestazionale, verifica telefono, runtime iOS o equivalenza delle animazioni SukiSU dichiarata.

Screenshot locali: `/home/chara/Work/songlass-liquid-polish-2026-10-22/sukisu-lens-light.png` e `sukisu-lens-dark.png`. Log gate nella stessa cartella: `sukisu-lens-gate.log`. Nessuna nuova dipendenza.
