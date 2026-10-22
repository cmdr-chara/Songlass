# Rework navbar Material — 22 ottobre 2026

Ambito: sola navbar Material Glass, dopo la ricostruzione Liquid. Nessuna nuova dipendenza, nessuna modifica alle schermate condivise, al player o agli altri due temi.

## Direzione e reference

Riviste la navbar Songlass installata e le reference locali Material/Pixel. Verificata la [documentazione ufficiale Material Components Android](https://github.com/material-components/material-components-android/blob/master/docs/components/BottomNavigation.md), sezioni M3 Expressive e active indicator: barra più corta, indicatore limitato all’icona, label senza cambio di peso e ruoli secondari per la selezione. La superficie flottante in vetro rimane un adattamento Songlass, non una replica di una navbar Pixel standard. Nessun codice o asset della reference trasferito.

## Cambiamenti

- Componente isolato in `MaterialNavigation.kt`. Rimossa la grande selezione che avvolgeva icona e label e scorreva tra le celle.
- Altezza normale 64 dp, larghezza massima preferita 304 dp, entrambe adattive al testo; contenitore con angoli 28 dp, tre destinazioni sempre visibili. Celle interamente attivabili, con ruolo Tab e selected.
- Indicatore tonale 56×32 dp dietro l’icona 24 dp. Label 12/16 sp a peso medio costante, separata da 4 dp. Colore e breve espansione locali al tab selezionato; leggera compressione durante la pressione, senza lente rifrattiva sui simboli.
- Ripple nella stessa cella che emette la pressione, con coordinate coerenti e ritaglio arrotondato. Nessuna duplicazione di scene o semantiche.
- Aggiunti `secondary`, `secondaryContainer`, `onSecondaryContainer` alla palette nativa: risorse semantiche Android 14+, palette accent2 pubblica su Android 13, riserva tonale sulle altre piattaforme. Selezione indipendente dalla copertina.
- Vetro più discreto sulla sola barra: rifrazione, luce e dispersione attenuate; un unico backdrop con blur fisso. La chiave di memorizzazione del materiale include la palette completa, così variazioni dei ruoli con tinta simile non conservano vecchi colori.
- Riduci movimento rende immediata la selezione e disattiva la compressione; Riduci trasparenza conserva il pannello solido.

## Verifica

Gate Android offline passato: 1051 test core +36 design system, zero fallimenti/errori/skipped; APK debug compilato; lint 0 errori /18 avvisi. Non aggiunti test che replicano costanti visive. iOS non ricompilato in questo incremento, né eseguito.

APK aggiornato installato con `install -r`, avviato nell’emulatore GPU host. Screenshot chiaro/scuro esaminati, attivazione di Home/Libreria/Cerca controllata; testo al 150% senza sovrapposizioni osservate, poi scala e preferenze ripristinate. Buffer AndroidRuntime controllato senza errori nel processo osservato. Nessuna certificazione di TalkBack, RTL, Android 13 reale, cambio tema OEM sul telefono o prestazioni release.

Artefatti locali in `/home/chara/Work/songlass-liquid-polish-2026-10-22/`: `material-comparison.png`, `material-before-light.png`, `material-after-light.png`, `material-after-dark.png`, `material-states.png`, `material-large-text.png`, `material-runtime.log`, `material-gate.log`.
