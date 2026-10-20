# Navbar Liquid: area di cattura del ponte — 2026-10-20

## Risultato e limiti

Ridotta l’area di uno strato intermedio del **ponte** fra capsula e Cerca: nel trace
346×232 → 232×232 px (−32,95%). Il riuso del blur resta attivo: due draw dello strato
in entrambe le tracce dopo riscaldamento. Non è una riduzione del 33% del costo o della
memoria totale della navbar. I frame complessivi del confronto finale restano simili:
**nessun aumento degli FPS dimostrato** e nessuna conclusione sui 120 Hz dello Xiaomi.

L’utente ha chiesto esplicitamente di procedere solo con l’emulatore. Nessuna modifica
al renderer o alle impostazioni dell’AVD. Al momento della prova il renderer era
Intel Iris Xe / Mesa 26.2.5 tramite Android Emulator OpenGL ES Translator, a 60 Hz,
non SwiftShader come in alcune verifiche precedenti.

## Modifica

Solo `LiquidBridge` in `theme-liquidglass/Navigation.kt`:

- conserva dimensioni esterne, altezza e coordinate del ponte;
- cattura una fascia orizzontale fissa intorno al collegamento; path e bordi sono
  traslati nel sistema locale senza cambiare posizione sullo schermo;
- conserva l’intera altezza, quindi il gradiente verticale rimane lo stesso;
- verifica i bounds del path più un pixel di margine: una geometria che supera la
  fascia usa automaticamente il rettangolo completo;
- non cambia blur, margini di campionamento Haze, risoluzione, rifrazione, luci, tinta,
  ponte, Cerca separata, gesti o molle. `Glass.kt`, `LiquidPress.kt` e i look sono invariati.

Material e Miuix conservano le proprie implementazioni della navbar. Nessuna nuova
API pubblica, dipendenza, impostazione, modifica al player audio o ai file musicali.

La direzione segue la [guida ufficiale Haze sulle prestazioni](https://chrisbanes.github.io/haze/latest/performance/):
ridurre l’area degli effetti e verificare il riuso dell’input stabile. Non sono stati
adottati profili di qualità inferiori o il backdrop nativo sperimentale.

## Esperimenti scartati e controlli negativi

1. **Ritaglio dinamico aderente al path:** visualmente coerente, ma cambiando bounds
   invalidava l’output conservato. Nel trace sono comparsi 294 draw dello strato del
   ponte invece dei due originali. Scartato; APK e misure restano negli artefatti.
2. **Navbar sotto il player aperto:** con il player Square completamente aperto, seek
   in pausa, 188 frame dell’app registrati e zero sezioni Haze. Il disegno risulta già
   escluso in quel percorso; non sono stati aggiunti flag di visibilità o modifiche
   alla consegna della copertina fra player e mini player.

## Protocollo e dati

HEAD iniziale `d828a0d`, con modifiche precedenti non committate preservate. Emulator-5554,
Android API 37 x86_64, 1280×2856, densità 480, 60 Hz. APK debug: il confronto serve a
verificare il meccanismo, non sostituisce una misura della release su hardware reale.

`measure.py` invia DOWN, 180 MOVE su quattro andate/ritorni sinusoidali e UP sulla
capsula. Il gesto dura circa nove secondi e termina su Home; nessun cambio pagina a
metà gesto. `framestats.py` raccoglie per 14 secondi e filtra i flag non ordinari.
`atrace gfx view` documenta Haze e le dimensioni dei layer.

Conservati tutti i dati: tre giri iniziali originali, tre del ritaglio dinamico, tre
con fascia fissa; poi reinstallazione dell’originale e del candidato, ciascuno con
un giro di riscaldamento seguito dal giro confrontato. Nessuna build Gradle eseguita
contemporaneamente ai profili. Le prime serie mostravano forte deriva fra giri;
non sono usate per dichiarare un miglioramento percentuale.

Confronto finale dopo lo stesso riscaldamento:

| Misura | Originale | Fascia fissa |
| --- | ---: | ---: |
| Frame acquisiti | 558 | 563 |
| Strato intermedio del ponte | 346×232 px | 232×232 px |
| Draw di quello strato nel trace | 2 | 2 |
| Frame totale p50 | 19,18 ms | 19,61 ms |
| Frame totale p99 | 26,38 ms | 28,48 ms |
| Registrazione disegno p50 | 2,41 ms | 2,50 ms |
| Misura/layout p50 | 0,04 ms | 0,04 ms |
| Frame oltre due intervalli | 1 | 1 |

Conclusione: **riduzione comparabile della superficie intermedia**; **tempi frame
inconclusivi**. Il divario p50 +0,43 ms non giustifica una promessa di maggiore fluidità;
la variabilità dell’emulatore e del driver host supera queste piccole differenze.
Le fasi chiamate GPU da `gfxinfo` comprendono code/attese e non misurano direttamente
il solo tempo dello shader. Nessuna percentuale di risparmio GPU o RAM globale.

## Qualità e build

- Sei confronti della navbar Liquid: chiaro/scuro, riposo, pressione sulla capsula e
  su Cerca. Aspetto ispezionato; gradiente, bordi, lente e ponte conservati.
- ROI 1120×260 px: differenza RGB media 0,35–0,56, massima 7/255. Differenze simili
  compaiono anche a riposo, quando il ponte non esiste: non si dichiara identità
  pixel per pixel fra esecuzioni. Nessuna differenza visibile rilevata nel confronto.
- Due cicli player → mini player → player con controlli presenti; verifica aggiuntiva
  del ponte con mini player visibile. Nessuna modifica alle animazioni del player.
- `:androidApp:assembleDebug`, `:androidApp:lintDebug`, `:shared:compileKotlinIosArm64`
  e `:androidApp:assembleRelease` passati. Nessun nuovo test unitario per il ritaglio:
  verifiche native del rendering e confronto delle schermate.
- Debug finale installata, processo attivo, nessuna eccezione fatale nei log.
  Tutte le 37 preferenze iniziali ripristinate, file identico byte per byte.
- Release compilata e firma verificata; esecuzione release, telefono e iOS reale
  non verificati. Nessun commit o push.

## Riproduzione e artefatti

`/home/chara/Work/songlass-navbar-rendering-2026-10-20/` contiene snapshot iniziali,
`navigation-only.patch`, `measure.py`, `capture.py`, `paired.py`, tutti i JSON e trace,
schermate originali/candidate, `fixed-image-comparison.json`, `native-final.json`,
log di build ed `exports.json`. Gli script usano esclusivamente emulator-5554.
Le catture e le prove cambiano temporaneamente stile e navigazione: conservare e
ripristinare le preferenze come nella verifica, senza riusare vecchi snapshot utente.

APK release di prova con la chiave di sviluppo esistente:
`/home/chara/Work/Songlass-exports/Songlass-2026-10-20-navbar-rendering-release.apk`.
SHA-256: `34e712d2f2f012a37659655f644ad87885dca88465407c842aff23bcd61fb428`.
Debug: `/home/chara/Work/Songlass-exports/Songlass-2026-10-20-navbar-rendering-debug.apk`.
