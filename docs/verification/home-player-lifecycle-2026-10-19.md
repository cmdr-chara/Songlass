# Home oscurata/rimpicciolita dopo ricreazione — 2026-10-19

Sintomo confermato nello screenshot dell’utente e con screencap dell’emulatore:
Home visibile senza player, ma contenuto e barre al 92% e oscurati, con nero attorno.
Nessun crash nel buffer osservato, Activity fullscreen e RESUMED.

Debugger collegato al processo originale PID 12754, lettura senza scritture:
PlayerMorph.recede$delegate.next.value = 1.0. Il debugger è stato scollegato e
il forward adb tcp:8704 rimosso. È il valore di player pienamente aperto.
La schermata era stata ricreata con CLEAR_TASK/NEW_TASK durante il ripristino QA.

PlayerMorph era un singleton di processo: recede, proprietà della cover e ancore
sopravvivevano alla radice Compose, mentre AppState/progresso del nuovo player
ripartivano chiusi. Quella condivisione consentiva a istanze vecchie/nuove di usare
lo stesso stato di disegno, lasciando visibile l’effetto arretrato senza la sheet.
La lettura prova il valore residuo; non è stata tracciata l’esatta interleaving
tra scritture/cancellazione degli effetti del vecchio e nuovo composer.

Correzione: PlayerMorph istanziato con remember in LiquidGlassTheme e fornito da
LocalPlayerMorph a scaffold, sheet e mini player, anche nello stile Material.
Nessun nuovo singleton o reset del player/audio. Lo scaffold assegna esplicitamente
scala, forma e clipping anche a progresso zero e con Riduci movimento.
Geometria della cover, fade, molle e durata delle animazioni non modificati.

Verifica: assembleDebug, lintDebug e compileKotlinIosArm64 passati. Nessuna nuova
dipendenza. Prova visiva mirata: Home iniziale, apertura/chiusura Square, Activity
ricreata con player aperto, nuova apertura/chiusura, Material apertura/chiusura.
Controllo pixel al bordo per discriminare Home piena/luminosa da scala 92%/scrim.
Evidenze in /home/chara/Work/songlass-verification-2026-10-19/features/taglib-qa/
(home-lifecycle-*.png e check-home-lifecycle.py). Liquid/Sistema ripristinato,
Witty in pausa. Nessun commit o push.
