# Material: composizione visibile — 23 ottobre 2026

## Motivo e ambito

L’utente non vedeva un cambiamento sufficiente nel confronto del primo intervento sul sistema Material (`9e08872`). La base tipografica e i token rimangono, ma non sono considerati un’approvazione del design. Questo incremento cambia la disposizione di Home, navbar e Impostazioni. La direzione è in [Material Glass](../design/material-system-2026-10-23.md).

Modificati soltanto cinque file di presentazione Material e la documentazione. Nessun cambiamento a dati, ordine dei contenuti, callback, player, motore audio, dipendenze, font o asset. Liquid e Miuix restano fuori dallo scope. Colorazione dinamica Android, bolla trascinabile e singolo strato Haze conservati; nessuna riduzione della qualità ottica per accelerare le prove.

## Differenze osservabili

- Home: Shuffle All diventa una riga con mosaico 56 dp, titolo/conteggio e azione visiva da 48 dp. Tutta la riga ha un solo callback, senza pulsanti annidati. Raccomandazione con cover 80 dp e titolo 18/24 sp; scorciatoie con testo 14/20 sp e forma da 12 dp.
- Navbar: altezza ordinaria 56 dp, icona e nome affiancati, selezione piena primary/onPrimary. Oltre il 120% di scala font passa a icona sopra il nome; altezza e larghezza crescono con il testo. Sono sempre tab con etichette e stato selezionato.
- Impostazioni: una superficie tonale per gruppo, icone semplici 24 dp, righe minimo 64 dp e crescita naturale; riepiloghi a più righe. Scompaiono i grandi riquadri delle icone e i distacchi fra ogni riga.

La prima prova al 150% ha trovato nomi della navbar abbreviati. La conversione di `168.sp` non seguiva quella delle piccole etichette con lo scaling non lineare Android. La larghezza ora converte `14.sp` prima della moltiplicazione, e i font ingranditi usano la disposizione impilata. La nuova acquisizione al 150% e al 200% mostra i tre nomi completi.

## Gate e artefatto

Comando: `./gradlew --offline --max-workers=1 -q :core:testAndroidHostTest :designsystem:testAndroidHostTest :androidApp:assembleDebug :androidApp:lintDebug`.

Gate finale offline incrementale passato: 1051 test core /129 suite e 36 designsystem /4 suite, zero fallimenti/errori/skipped; lint 0 errori /18 avvisi; APK debug compilato. Nessun test aggiunto per replicare costanti estetiche. Non è una build pulita. iOS non compilato nuovamente in questo incremento; nessuna prova runtime iOS.

APK installato con `install -r`, conservando i dati, e avviato nell’AVD `songlass_api37` su `emulator-5554` (API 37 x86_64, GPU host/KVM). SHA256 dell’APK installato confrontato con quello dell’artefatto locale:

`72f6935399ba4ce6ee8b809c89eea3e2adb1b2c1135a63bd370bc0a8ab848ae9`

Percorso APK: `androidApp/build/outputs/apk/debug/androidApp-debug.apk`.

## Prove native e limiti

Home e Impostazioni prima/dopo in chiaro/scuro, Home/Impostazioni al 150%, Home al 200% e fallback con Riduci movimento/Riduci trasparenza acquisiti e ispezionati. Al 150–200% la navbar mostra i nomi interi; le schede crescono e il contenuto rimane scorrevole. I titoli delle raccolte mantengono il proprio limite di righe e possono terminare con ellissi.

Selezione di Cerca, trascinamento verso Libreria e annullamento verticale osservati sulla build definitiva; focus da tastiera sulla riga Aspetto confermato visivamente e da UIAutomator (`focused=true`). Non sono misure di fluidità. Un primo script di input è stato escluso perché un comando Indietro era uscito da Songlass; nessun consenso esterno è stato confermato. Le prove sono state ripetute verificando il foreground prima di ogni input.

Scala font originale 1,0 e preferenze originali di tema/accessibilità ripristinate, con controllo dei valori salvati. L’APK installato corrisponde all’artefatto compilato. Copia privata delle preferenze esclusa dal repository.

Due writer con ownership separata e integrazione del parent; review statica indipendente dei consumer delle Impostazioni e di misura/RTL/semantica della navbar. Il difetto al 150% è emerso dalla prova nativa e corretto: la review statica non lo aveva individuato.

Approvazione estetica dell’utente ancora aperta. Nessuna misura di FPS o promessa di fluidità sul telefono; TalkBack, hover reale, RTL nativo, cambio palette OEM e runtime iOS restano aperti. Il crash del backend grafico QEMU osservato nel precedente incremento non è dichiarato risolto da queste prove.

## Evidenze locali

Directory `/home/chara/Work/songlass-material-visible-2026-10-23/`: `material-visible-comparison.png` e `home-before-after.png`; immagini complete `before-*`/`after-*`; `large-home.png`, `large-settings.png`, `largest-home.png`, `reduced-home.png`; `gesture-checks.png`, `keyboard-focus.png`/`.xml`, `final-gate.log`, `artifact.json` e `restore-result.txt`. Le immagini nel report del primo sistema Material documentano il tentativo precedente, non questo candidato.
