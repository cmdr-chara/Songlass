# Navbar Liquid: ricostruzione della scena della lente

22 ottobre 2026. Il confronto precedente, limitato a tinta/ombra e dimensioni della barra esistente, è stato rifiutato dall’utente perché non somigliava a SukiSU. Questo incremento lo supera con una composizione diversa.

## Reference lette e osservate

Clone di studio `/home/chara/Work/SukiSU-Ultra-reference-2026-10-19`, revisione `2aaf338bb3eb09a6e4309993e7c5cb1a2658da99`. Letti `FloatingBottomBar.kt`, `bottombar/BottomBarMiuix.kt`, `miuix/animation/DampedDragAnimation.kt`, `liquid/CombinedBackdrop.kt` e il contratto di `liquid/Lens.kt`.

Screenshot originali dello studio del 19 ottobre: `miuix-home-glass.png` e `miuix-navbar-drag.png`, in `/home/chara/Work/sukisu-ui-study-2026-10-19/screenshots/`. Sono della variante **UI Preview**, con la composizione della navbar del clone; non sono prove della release ufficiale su un telefono con kernel SukiSU. La schermata `official-release-home.png`, anch’essa rivista, non mostra la navbar perché il kernel non è installato. Provenienza nello [studio](../research/sukisu-navbar-components-2026-10-19.md).

Osservazioni determinanti: barra alta 64 dp con inset 4 dp; celle compatte, icona e label separate da poco spazio; selezione neutra a riposo e lente espansa durante la pressione; scena colorata dei tab campionata insieme allo sfondo, anziché semplici simboli sovrapposti alla bolla; anteprima al contatto e selezione al rilascio; deformazione sensibile al movimento.

## Ricostruzione originale Songlass

- Liquid ha due celle di circa 76 dp più inset e Cerca separata: ingombro totale **232×64 dp** al testo normale. Larghezza e altezza crescono con il testo. Non si comprime artificialmente una barra a quattro destinazioni per farla sembrare quella a due.
- Il testo normale conserva input, ruolo Tab e stato selected. Una seconda riga **soltanto dipinta**, esclusa dalla semantica e senza gestori di input, fornisce l’inchiostro colorato alla lente. La maschera toglie la prima riga sotto la lente e lo shader locale campiona la seconda, con ingrandimento e piegatura limitata al contorno. Il colore segue la copertura della lente, senza cambiare un’intera etichetta alla soglia di una cella.
- `NavigationInk.kt` e il relativo RuntimeShader Android sono nuovi e originali. Registrazione GPU locale con `rememberGraphicsLayer`, nessuna conversione in bitmap/lettura CPU e nessuna seconda sfocatura. La sorgente pagina resta indipendente dalla scena dei tab, evitando una cattura ricorsiva della navbar.
- Il materiale della lente passa da tinta neutra a rifrazione più trasparente con la pressione; dispersione RGB limitata al bordo. La pagina mantiene una sfocatura fissa a piena risoluzione, ora 8 dp, distinta dall’inchiostro nitido. Nessun coefficiente di blur viene animato durante il gesto.
- Anteprima della destinazione al pointer-down; un solo `SpringFollower` insegue il dito durante il drag. Rilascio e annullamento ripristinano posizione e forma; un contatore locale evita che il rilascio vecchio chiuda una nuova pressione. L’espansione mantiene le proporzioni della lente; la velocità aggiunge una deformazione contenuta.
- Cerca, ponte, mini player e minimizzazione conservati. Nessuna modifica a Material/Miuix o al motore audio; nessuna dipendenza e nessun codice, shader o asset SukiSU trasferito.

## Verifica e limiti

Gate offline Android e compilazione shared iOS Arm64 nel file locale `scene-gate.log`: core 1051 test e design system 36, zero errori/fallimenti/skipped; lint 0 errori e 18 avvisi. APK aggiornato installato con `install -r` nell’emulatore host/KVM e avviato. Screenshot di riposo chiaro/scuro e fotogrammi durante pressione/trascinamento ispezionati; passaggio a Libreria al rilascio e ritorno a Home osservati. Controllato anche il testo al 150%, poi ripristinata la scala originale. Non si tratta di una certificazione TalkBack.

Artefatti locali: `/home/chara/Work/songlass-liquid-polish-2026-10-22/`, in particolare `sukisu-scene-comparison.png`, `scene-final-light.png`, `scene-final-dark.png`, `scene-held-light.png`, `scene-drag-light.png`, `scene-large-text.png`. I crop del confronto mantengono la stessa scala fra immagini dello stesso emulatore; contenuto sottostante e stato di navigazione non sono identici fra le due app. Nessuna percentuale di fedeltà dedotta dal confronto.

**Differenze residue esplicite:** due tab musicali e Cerca separata contro quattro destinazioni SukiSU; font e icone Songlass; modello ottico e molle originali, senza equivalenza numerica con SukiSU né illuminazione gravitazionale riprodotta. Lo shader della scena è Android: iOS mantiene Haze e la precedente lente con proporzioni aggiornate; compilazione iOS non equivale a runtime. Modalità Riduci trasparenza mantiene il fallback solido; Riduci movimento esclude sollevamento/ingrandimento. Validazione finale sul telefono, prestazioni release, RTL e accessibilità completa ancora aperte. Nessun giudizio di approvazione visiva attribuito all’utente.
