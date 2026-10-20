# Barra Miuix ricostruita dal video SukiSU — 2026-10-19

## Riferimento e confini

L’utente chiede di riprodurre la navbar SukiSU senza copiarne il codice. Riferimento visivo:
`/home/chara/Downloads/Telegram Desktop/video_2026-10-19_10-14-52.mp4`, 576 × 1280,
48 fps, durata 19,297 s. Esaminati fotogrammi già estratti a 1, 3, 5, 8 e 12 secondi.

Osservato: capsula flottante, quattro destinazioni con icona/etichetta, una bolla arrotondata
che comprende entrambe; durante il trascinamento la bolla si solleva oltre il bordo, rifrange
il contenuto sottostante e rientra sulla destinazione scelta. Non si ricavano dal video
costanti fisiche o shader: i parametri implementati sono scelte originali di Songlass.

Intervento limitato al tema **Miuix**. Liquid e Material, ponte/Cerca separata dove presenti,
mini player e sua transizione restano fuori da questa ricostruzione. Nessun nuovo pacchetto:
si usa miuix-blur 0.9.4 già autorizzato. Nessun sorgente, shader, icona o asset SukiSU copiato.

## Implementazione

- `MiuixNavigation.kt`: capsula centrata, larghezza proporzionata alle tre destinazioni musicali
  (Home, Libreria, Cerca), icona 25 dp e testo 12 sp. Altezza e larghezza tengono conto del font.
  Nessuna destinazione rimossa; il callback viene invocato anche al secondo tocco su Cerca.
- Una sola bolla copre icona ed etichetta. Lente e barra sono sorelle, così il sollevamento non
  viene tagliato dal contenitore. Il movimento segue il dito; al rilascio sceglie la destinazione
  più vicina, alla cancellazione ritorna alla selezione corrente. Le coordinate sono logiche
  anche in RTL. Ruolo Tab, selected e testo restano esposti alle tecnologie assistive.
- Tocco, trascinamento e cambio scheda usano molle per spostamento/sollevamento. Durante il gesto
  la bolla cresce fino a +8% in larghezza e +40% in altezza; icona e testo rispondono insieme.
  Lo stato del gesto rimane locale alla barra; niente coroutine avviate per ogni evento pointer.
- `MiuixNavigationGlass.kt`: Miuix drawBackdrop, blur e riflessi; shader di rifrazione scritto
  per Songlass usando la distanza da una capsula arrotondata e uno spostamento dei campioni
  vicino al bordo. Nessun codice dell’app di riferimento usato per questo effetto.
- Barra e bolla leggono la stessa sorgente pagina, senza ricampionare una barra già sfocata.
  Blur/ottica rimangono fissi; si animano posizione e trasformazioni. Le uniformi in pixel
  tengono conto del downscaleFactor e del padding del backend Miuix.
- Riduci movimento azzera crescita e spostamenti animati, mantenendo tocco/trascinamento.
  Riduci trasparenza o shader non supportati usano superfici opache e nessun shader della lente.

## Verifica e limiti

Compilazione: `./gradlew -q :androidApp:assembleDebug :shared:compileKotlinIosArm64` riuscita.
Solo avviso preesistente sulla safe-call in App.kt. L’APK non prova la validità AGSL: lo shader
viene compilato separatamente sul compilatore grafico Android dell’emulatore, senza aprire
l’interfaccia o navigare nell’app; esito finale registrato sotto.

L’utente ha rimandato i test: nessuna suite, lint, prova dei gesti nell’app o confronto screenshot
finale. Il riferimento e il codice sono stati controllati; fedeltà visiva, fluidità, contrasto su
copertine estreme e accessibilità richiedono ancora la prova sull’app. Nessuna rivendicazione
pixel per pixel, nessuna equivalenza dei parametri interni con SukiSU. iOS reale non eseguito.


Esiti finali:

- Compilazione shader Android: `Songlass capsule AGSL compiled; uniforms and child shader accepted.`
  Sorgente esatta estratta dal file Kotlin, compilata con RuntimeShader/RenderEffect in app_process.
  Artefatti e output: `/tmp/songlass-navbar-shader-6nsz1plk/`. Nessuna interazione con l’app.
- `git diff --check`: riuscito.
- `adb -s emulator-5554 install -r .../androidApp-debug.apk`: Success; dati conservati.
- Nessun commit o push, nessuna nuova dipendenza. Test/QA visivo restano rimandati.


## Revisione successiva: lettura dei componenti effettivi

L’utente ha richiesto di studiare il sorgente, oltre al video. Analisi completa e confronto:
[componenti SukiSU](../research/sukisu-navbar-components-2026-10-19.md).
Questa revisione sostituisce le precedenti descrizioni su testo sopra la lente, impulso breve
fisso, ottica della bolla costante e riflessi statici.

Implementati: scena dei tab colorati campionata dalla lente, pressione immediata, inseguimento
con pressione mantenuta fino all’assestamento, molle separate della forma, deformazione dalla
velocità, cedimento/espansione della capsula, luce locale e riflessi con sensore Miuix,
dispersione RGB e ombra interna Compose. Gesti gestiti anche col trasferimento del dito attivo;
annullamento e secondo tocco Cerca conservati. Nessun helper o shader SukiSU incorporato.

Il materiale della capsula rimane fisso. La pressione controlla ottica/profondità della lente:
uniformi dello shader compilato una volta e riusato. Questa scelta di fedeltà sostituisce la
prima versione che animava esclusivamente le trasformazioni. Non è stata misurata una nuova
baseline prestazionale e non si dichiara un miglioramento del costo GPU.

Compilazione dello shader v2 sul compilatore grafico Android: riuscita, tutte le uniformi e il
child shader accettati. Evidenza: `/tmp/songlass-navbar-optics-v2-qgjfcba0/result.txt`.
Nessuna prova UI o suite automatica: rimangono rimandate. La compilazione iniziale ha segnalato
le unità dell’API innerShadow; adattate a pixel secondo il contratto effettivo Compose.


Esito finale della revisione guidata dal sorgente: Android APK e shared iOS compilati con
codice 0; shader AGSL v2 accettato dal compilatore grafico Android. Installazione su
emulator-5554 con `adb install -r`: Success. Nessuna suite, lint, interazione nell’app o
confronto screenshot eseguito in questo blocco, secondo la richiesta di rimandare i test.


## Confronto visivo nell’app e correzione della base

Dopo il nuovo feedback dell’utente è stato eseguito un confronto mirato sull’emulatore
1280 × 2856, con screenshot in chiaro/scuro e un trascinamento Home → Libreria.
Non è una riapertura delle suite automatiche/lint rimandate dall’utente.

| Stato | Differenza osservata | Correzione | Evidenza |
|---|---|---|---|
| Home, riposo | La barra da 260 dp risultava troppo raccolta rispetto al riferimento | Ingombro fino a 360 dp, margini laterali di 28 dp su questo viewport, altezza 64 dp | `/tmp/songlass-navbar-current-20261019.png`, `/tmp/songlass-navbar-home-light-final.png` |
| Home, sfondo con copertine | Fascia marcata nella metà inferiore e campioni fuori dal bordo | Ritaglio della registrazione ottica; ombra esterna distinta; blur della sola base 16 dp, rifrazione periferica ridotta, tinta adattata alle copertine | `/tmp/songlass-navbar-before-dark.png`, `/tmp/songlass-navbar-after-dark.png` |
| Trascinamento in scuro | Verifica della lente sollevata e della destinazione al rilascio | Meccanica precedente conservata; gesto arrivato a Libreria | `/tmp/songlass-navbar-held-dark.png`, `/tmp/songlass-navbar-library-dark.png` |
| Libreria, chiaro | Leggibilità di icone/etichette e selezione | Controllo visivo senza ulteriori modifiche ai contenuti | `/tmp/songlass-navbar-after-light.png` |

La maggiore diffusione della base è un adattamento deliberato: le copertine della musica
hanno bordi e colori più forti delle pagine impostazioni del riferimento. La lente conserva
la rifrazione dei glifi e la crescita durante la pressione. Lo shader è invariato rispetto
alla versione v2 compilata in precedenza; cambiano uniformi e composizione/ritaglio.

Android APK e shared iOS ricompilati con esito 0; installazione `-r`: Success. Gesto
Home → Libreria riuscito, ritorno Home riuscito, processo attivo dopo le interazioni.
Ripristinato `uimode night no`, lo stato originale dell’emulatore. `git diff --check` riuscito.

Questo confronto conferma i soli stati acquisiti: non prova equivalenza fotogramma per
fotogramma, fluidità GPU, accessibilità completa, font estremi o comportamento iOS reale.
Liquid/Material non modificati, nessuna nuova dipendenza, nessun commit/push.
