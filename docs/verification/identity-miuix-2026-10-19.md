# Identità e Miuix — 2026-10-19

## Consegnato

- Simbolo Songlass originale conservato, varianti chiara/scura/a tema e silhouette coerenti.
  Generator unico per Android, asset catalog iOS e pagina Informazioni; guida in `docs/design/identity.md`.
- Terzo stile selezionabile/persistito: `theme-miuix` con `miuix-ui:0.9.4` ufficiale, autorizzata
  dall’utente dopo il confronto con la versione nel catalogo SukiSU. Licenza Apache-2.0 in assets Android.
- Card e controlli nativi, navigazione con selezione animata, moduli, ricerca, cartelle, mini player
  e controlli di riproduzione. Widget RemoteViews neutri in due formati e due apparenze.
- Stesso ramo di composizione per tutti gli stili e stessa transizione player; niente copia del
  codice SukiSU. Il tema Miuix inattivo conserva indicazione e overscroll del tema precedente e non carica
  artwork aggiuntivi per estrarne i colori.
- Informazioni in italiano/inglese: musica locale, richieste LRCLIB, backup di sistema e modifica file.

## Verificato

```bash
./gradlew -q :androidApp:assembleDebug :shared:compileKotlinIosArm64
```

Completato con codice 0 dopo l’integrazione di Miuix, icone, Informazioni e widget.
Avviso preesistente in `App.kt`: safe-call non necessaria su Track.
APK debug: `androidApp/build/outputs/apk/debug/androidApp-debug.apk`.
Installato su `emulator-5554` con `adb install -r` (Success), senza eseguire prove nell’app.
Sorgenti condivisi iOS compilati su Linux; app iOS non eseguita, asset catalog non compilato da Xcode.

Asset scuro e monocromatico controllati visivamente come immagini. Questo non prova la resa
sul launcher, le animazioni o il comportamento dell’app.

## Rimandato esplicitamente dall’utente

«test dopo»: nessun test automatico, lint o QA runtime per questo blocco. Restano da provare
chiaro/scuro nei tre stili, cambio stile mentre il player è aperto, transizione mini/esteso in
entrambi i layout artwork, scroll, ricerca, slider, accessibilità e widget piccolo/largo.
Riduci movimento conserva gli agganci Songlass per transizioni e indicatore; i dettagli animati
interni dei controlli nativi Miuix richiedono verifica. iOS reale richiede il Mac.

Il controllo legale del nome, privacy policy pubblica, schede store e release firmata restano
aperti nella roadmap. Nessun push effettuato.

Fonti: [Miuix 0.9.4](https://github.com/compose-miuix-ui/miuix/releases/tag/v0.9.4),
[catalogo SukiSU consultato](https://github.com/SukiSU-Ultra/SukiSU-Ultra/blob/main/manager/gradle/libs.versions.toml).


## Completamento secondo l’approccio SukiSU (richiesta successiva)

Riferimento consultato: SukiSU Ultra `fcbfef9b7212e8f2f4ec3961c4b683a3a850642c`.
Esaminati import e componenti usati in HomeMiuix, SettingsMiuix, MiuixTheme e BottomBarMiuix:
Miuix Scaffold/TopAppBar/Card, componenti preference e vetro `miuix-blur` con barra flottante
personalizzata. Quindi «come SukiSU» non significa usare esclusivamente componenti predefiniti.
Nessun sorgente o asset SukiSU è stato incorporato in Songlass.

Aggiornamenti implementati in Songlass:

- Host root `Scaffold` ufficiale, presente nello stesso punto dell’albero per tutti gli stili.
- Menu e informazioni con `OverlayBottomSheet`, inserimento testo con `OverlayDialog` e campo/
  pulsanti Miuix. Callback e limiti dell’inserimento restano del flusso Songlass.
- Tipografia dai `MiuixTheme.textStyles`, intestazioni principali `TopAppBar`, selettori e filtri
  `TabRow` ufficiali. Nessun font proprietario aggiunto.
- Pagine raccolta con fondo neutro e copertina in una card, pulsanti di ritorno/azione Miuix.
  Barre di sistema coerenti con lo sfondo neutro, indipendenti dalla luminosità della cover inset.
- Palette del player neutra con accento Miuix; disattivato il ridimensionamento/oscuramento Apple
  della pagina sottostante. Copertina edge-to-edge/quadrata, testi, coda e transizione mini/esteso
  restano funzioni musicali originali condivise; SukiSU non fornisce un player musicale equivalente.
- Eliminati i richiami a `LiquidLook` dal tema Miuix. Superficie neutra con bordo/ombra e pillola
  selezionata rialzata. Il modulo ufficiale `miuix-blur:0.9.4` è stato aggiunto dopo il successivo
  consenso esplicito dell’utente; nessuna aggiunta tramite Gradle prima della risposta.

Le nuove primitive passano da `GlassLook`: valori predefiniti conservano Liquid/Material.
Non vengono introdotte condizioni sullo stile nelle schermate. `PageTitle` sostituisce il vecchio
ScreenTitle mantenendo la geometria precedente nei due stili esistenti.

Nessuna dichiarazione «100% Miuix» o equivalenza visiva/runtime: layout musicali, artwork,
grafici, EQ e transizioni sono componenti Songlass, ora configurati secondo il tema; i test restano
rimandati.


### Vetro Miuix autorizzato e integrato

`top.yukonga.miuix.kmp:miuix-blur:0.9.4` in commonMain di theme-miuix; versione condivisa con
miuix-ui. Apache-2.0, avviso aggiornato in `androidApp/src/main/assets/licenses/miuix-NOTICE.txt`.
API e preset consultati nella release ufficiale, senza incorporare sorgenti SukiSU.

- Un `LayerBackdrop` registra esclusivamente il contenuto della pagina. Le barre sono sorelle
  della sorgente e non entrano nella cattura.
- Barra, mini player e indicatore selezionato usano `drawBackdrop`, blur, color blending e preset
  `Highlight.GlassStroke*` Miuix per chiaro/scuro. Ricetta e disposizione sono originali Songlass.
- La bolla campiona la stessa pagina della barra; niente sfocatura annidata della barra stessa.
- Cattura assente se Miuix è inattivo, Riduci trasparenza è attivo o gli shader non sono supportati.
  In questi ultimi casi il disegno usa lo sfondo opaco già predisposto.
- Liquid/Material continuano a usare il proprio percorso Haze; Miuix lo esclude tramite GlassLook.

I controlli musicali e la transizione artwork restano quelli di Songlass con palette Miuix: non
si dichiara identità pixel per pixel con SukiSU né che tutto provenga dalla libreria.
Compilazione e installazione finali riportate di seguito; QA runtime e test restano rimandati.


Compilazione finale con miuix-blur:
`./gradlew -q :androidApp:assembleDebug :shared:compileKotlinIosArm64` → codice 0.
Rimane soltanto l’avviso preesistente sulla safe-call in App.kt.
APK finale installato con `adb -s emulator-5554 install -r`: Success, dati conservati.
Nessun test automatico, lint o controllo comportamentale eseguito per questo aggiornamento.
