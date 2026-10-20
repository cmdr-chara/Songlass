# Navbar e colori Material di sistema — 2026-10-20

## Comportamento

- Liquid: bordo e riflessi della lente più fini, tinta meno coprente e dispersione cromatica più contenuta. Il ponte usa lo stesso blur della capsula; restano la bolla Cerca separata, la fusione, il trascinamento e la minimizzazione. Il materiale del mini player conserva la propria ricetta.
- Miuix: pannello meno coprente, luce verticale lieve e selezione con gradiente/bordo sottile. Nessun nuovo strato di blur; il gradiente del pannello è conservato con `remember`. Shader, rifrazione sotto pressione, luci da sensore e gesti restano.
- Material: indicatore tonale con luce lieve, bordo sottile, peso e colore delle etichette più distinti e molla ritoccata. La selezione continua a comprendere icona ed etichetta, come richiesto dall’utente.
- Material Android segue automaticamente i colori del telefono: sfondo, card, accento, selezione, testo e controlli. Le copertine non sostituiscono questi ruoli su pagine, player e navbar. Le immagini e il loro comportamento restano disponibili.

## Colori nativi

Nessuna dipendenza aggiunta. `platformMaterialColors` ha implementazioni Android e iOS:

- Android 14+: legge i ruoli pubblici `android.R.color.system_*_light/dark`, mantenendo intatti i colori del sistema, comprese le personalizzazioni OEM e gli eventuali aggiustamenti di contrasto forniti dal sistema.
- Android 13 (minSdk): mappa i ruoli alle palette tonali pubbliche `system_accent1` e `system_neutral1/2`.
- iOS: fallback viola del tema Material; nessuna lettura di palette Android. Compilazione condivisa verificata, runtime iOS non eseguito.

`colorResource` rende la lettura sensibile alle configurazioni Android; non si ricostruisce una palette HSL a partire dal solo accento. Liquid e Miuix mantengono le proprie scelte di colore.

Fonti di riferimento: [colori dinamici Android](https://developer.android.com/develop/ui/views/theming/dynamic-colors), [ruoli e livelli API di R.color](https://developer.android.com/reference/android/R.color), [materiali Apple](https://developer.apple.com/design/human-interface-guidelines/materials), [tab bar Apple](https://developer.apple.com/design/human-interface-guidelines/tab-bars), [navigation bar Material](https://m3.material.io/components/navigation-bar/guidelines). Implementazione Songlass originale, senza codice o asset copiati dai riferimenti.

## Evidenze

Artefatti: `/home/chara/Work/songlass-navbar-polish-2026-10-20/`.

- Prima/dopo: sei schermate Home, tre stili × chiaro/scuro, su contenuti con copertine sotto la navbar. Griglie `before-navbar-grid.png` e `after-navbar-grid.png`; nessun difetto di clipping o leggibilità rilevato nel controllo visivo.
- Cambio palette a processo aperto, in Material chiaro: verde con primary `#2d6a51`, sfondo `#f7faf5`; arancio con primary `#8a5034`, sfondo `#fff8f6`. In entrambi i casi il pixel di sfondo dell’app coincide con il ruolo nativo e il PID resta invariato. Cambiano visibilmente anche accento e selezione. Screenshot `dynamic-00a879.png`, `dynamic-d15c18.png` e confronto `material-system-colors-comparison.png`.
- Ripristinati la preferenza di sistema iniziale (`null`) e i quattro ruoli registrati all’inizio. Dopo aver rimosso la preferenza temporanea Android aveva rigenerato una palette blu leggermente diversa: disabilitati i soli tre overlay generati dalla prova (`com.android.systemui:dynamic/accent/neutral`) e verificata l’uguaglianza dei colori iniziali. Dettagli in `dynamic-color-verification.json`.

## Limiti

Verifiche su emulator-5554/API 37 con renderer software temporaneo, senza conclusioni su FPS, costo GPU o fluidità a 120 Hz del telefono. Android 13 e iOS non eseguiti. Nessun file musicale modificato, riproduzione avviata, nuova dipendenza, commit o push. I widget RemoteViews non sono cambiati da questo intervento.

## Build, ripristino e limiti dei controlli sui gesti

- `:androidApp:assembleDebug`, `:androidApp:lintDebug` e `:shared:compileKotlinIosArm64` passati. Lint: zero errori, 17 avvisi preesistenti. Nessun nuovo test unitario per le ricette ottiche o i semplici ruoli nativi.
- Debug installata; preferenze finali identiche byte per byte alle originali, Songlass lasciato sulla Home Miuix scura. Buffer crash vuoto nella lettura finale.
- Catturate pressioni Liquid chiaro/scuro sulla capsula e su Cerca. Normale tocco su Libreria Miuix verificato con schermata e gerarchia (`direct-library-miuix.png`); raggiunta Libreria anche in Liquid con un normale tocco (`standard-liquid_glass-library.png`).
- La matrice completa dei tempi/gesti non è certificata: nell’emulatore software le sequenze automatizzate con `motionevent` e le acquisizioni della gerarchia durante le transizioni hanno prodotto attese, dump vuoti e fotogrammi intermedi. Alcune prime catture erano ancora splash/placeholder e sono state scartate per il giudizio estetico. Le schermate `pixels-*`, i JSON parziali e i tentativi `live-*` non sono prove di correttezza o fluidità delle transizioni. I callback di navigazione, la gestione dei puntatori Liquid/Miuix e il ponte non sono cambiati da questo intervento.
- Durante i controlli a freddo una schermata Library Liquid mostrava lo stato vuoto prima del completamento del caricamento. Non è stata attribuita una causa a questo stato; nessun file musicale è stato rimosso. La verifica estetica usa i sei screenshot `after-*` a contenuti caricati.
- Restano da valutare sul telefono la fluidità e i cambi rapidi fra pagine, soprattutto in Liquid. Le scale animazione Android lette erano 1/1/1, refresh dell’emulatore 60 Hz; nessuna impostazione di animazione modificata.

APK debug installata: `/home/chara/Songlass/androidApp/build/outputs/apk/debug/androidApp-debug.apk`.
