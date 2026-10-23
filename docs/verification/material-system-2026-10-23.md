# Sistema Material Glass — verifica del 23 ottobre 2026

## Ambito e risultato

Implementata la direzione in [Material Glass: sistema del tema](../design/material-system-2026-10-23.md): scala tipografica dedicata, forme per ruolo, motion condiviso, feedback di focus/hover e integrazione Home/Impostazioni/navbar. Conservati bolla trascinabile, colori Android e contratti di input. Nessuna modifica a core, motore audio, temi Liquid/Miuix, dipendenze, font o asset.

Due scope di implementazione indipendenti (tipografia/forme e motion/stati) e integrazione del parent; ownership controllata. Revisione statica indipendente della gestione stati e dei consumer a rischio di altezza fissa: nessun rilievo aperto. Questo non sostituisce l’accessibilità nativa completa.

## Gate

Gate offline incrementale Android: core 1051 test /129 suite e design system 36 /4 suite, zero fallimenti/errori/skipped. Lint 0 errori /18 avvisi; APK debug compilato. Shared iOS Arm64 compilato separatamente come controllo di compatibilità; nessun runtime iOS. Nessun nuovo test che duplica le costanti estetiche.

Comando finale: `./gradlew --offline -q :core:testAndroidHostTest :designsystem:testAndroidHostTest :androidApp:assembleDebug :androidApp:lintDebug :shared:compileKotlinIosArm64 --max-workers=1`.

Log e artefatti locali: `/home/chara/Work/songlass-material-system-2026-10-23/`, `final-gate.log` e APK in `androidApp/build/outputs/apk/debug/androidApp-debug.apk`.

## Verifiche native eseguite

- APK installato con `install -r` e avviato su `songlass_api37`, API 37 x86_64, GPU host/KVM; nessun telefono collegato.
- Home e Impostazioni in chiaro/scuro esaminate prima/dopo. Le prime catture delle Impostazioni durante la transizione sono state escluse dal confronto; usate quelle assestate.
- Testo al 150% su Home e Impostazioni: righe più alte e ritorno a capo osservati; nessun ritaglio intrinseco dei testi dei controlli in queste schermate. Il contenuto scorre sotto la navbar flottante come prima; non tutto deve stare contemporaneamente nel viewport.
- Trascinamento verso Libreria, rilascio, annullamento di un gesto verticale e attivazione di Cerca osservati. Sono fotogrammi e prove funzionali, non misure della fluidità release.
- Focus da tastiera su Aspetto confermato da XML UIAutomator (`focused=true`) e sfondo della riga visibilmente evidenziato; spostamento successivo del focus controllato. Hover verificato nella gestione delle coppie di eventi, non con un puntatore reale: la shell `input` disponibile non offre HOVER_MOVE.
- Fallback con Riduci movimento e Riduci trasparenza attivi insieme catturato e ispezionato dopo il recupero dell’emulatore.
- Scala font originale 1,0 e preferenze originali ripristinate. La copia privata delle preferenze resta fuori dal repository e non è materiale da pubblicare.

Il controllo delle molle dei gruppi di pagina, della maniglia volume e dei punti di benvenuto è stato completato dopo il primo confronto. Gate finale eseguito sul sorgente integrato; non sono stati azionati singolarmente tutti questi controlli in runtime. Nessuna prova audio dichiarata.

## Limite emulatore osservato

Durante l’ultima serie di riconfigurazioni l’AVD ha smesso di rispondere. Il sistema ha registrato SIGSEGV del processo host QEMU `125872`, thread RenderThread, con frame `gfxstream::host::gl::TextureResize` e `ColorBufferGl::create`. Non è una stack trace Kotlin di Songlass; il trigger preciso non è dimostrato e non si esclude un’interazione con il percorso di rendering dell’app.

AVD riavviato con gli stessi parametri GPU host, senza wipe o reinstallazione distruttiva. Preferenze ripristinate da copia originale, verificate byte per byte prima dell’avvio; scala font verificata 1,0. Il fallback solido è stato poi acquisito. Nessuna riduzione del vetro o cambio a software rendering per nascondere il problema. Il core dump è stato letto soltanto tramite metadati; non estratto né copiato.

Restano aperti stabilità/performance release sul telefono, hover reale, TalkBack, matrice completa RTL/lingue, cambio palette OEM e runtime iOS. Non si dichiara risolto il crash del backend dell’emulatore, né un incremento di FPS.

## Evidenze

`material-system-comparison.png`: Home chiaro e Impostazioni scuro prima/dopo. `after-home-light.png`, `after-home-dark.png`, `after-settings-light.png`, `after-settings-dark.png`: immagini complete. `large-home.png`, `large-settings.png`: testo 150%. `keyboard-focus.png` e `.xml`, `keyboard-next-focus.png`: focus. `gesture-checks.png`, `bubble-drag.png`: navbar. `reduced-home.png`: fallback. `restore-result.txt`: ripristino verificato. File locali nello stesso percorso del log.
