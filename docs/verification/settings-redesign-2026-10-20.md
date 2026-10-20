# Redesign delle Impostazioni — 2026-10-20

## Comportamento

La pagina principale passa da un elenco lungo di controlli a tre gruppi di destinazioni:

- Personalizzazione: Aspetto, Personalizza Home.
- La tua musica: Riproduzione, Libreria, Testi (solo sulle piattaforme con AMLL).
- App: Accessibilità, Backup e ripristino, Informazioni.

Aspetto contiene anteprime selezionabili dei tre stili, scelta Sistema/Chiaro/Scuro e
anteprime dei layout a tutta larghezza e riquadro. Riproduzione contiene l’accesso EQ, ripresa al
ricollegamento, normalizzazione volume e crossfade. Testi conserva l’opzione AMLL;
Accessibilità conserva le due riduzioni e la precedenza delle preferenze di sistema.
Non cambiano valori, default o chiavi persistenti.

I nove setter e i cinque collegamenti esterni della pagina precedente sono preservati:
`function-inventory.json` negli artefatti contiene il confronto. I riferimenti ai vecchi
percorsi diretti Impostazioni → Suono/Crossfade vanno ora letti come Impostazioni →
Riproduzione. I precedenti report di verifica restano testimonianze delle rispettive versioni.

## Componenti e navigazione

Gli agganci `GlassLook.SettingsPage`, `SettingsPageTitle`, `SettingsPageGroup`,
`SettingsDestination`, `SettingsCategoryIcon` e `SettingsPreviewChoice` separano le ricette.
Liquid applica solo a questa pagina un fondo raggruppato grigio con gruppi bianchi in chiaro,
nero con gruppi grigi in scuro. Toolbar con titolo centrato e Indietro circolare; righe
compatte con icone di colori distinti, valore corrente a destra (sotto con caratteri grandi),
separatori inset e intestazioni secondarie. Le anteprime sono raccolte in una superficie
comune, con selezione sotto l’illustrazione e senza contorni su ogni opzione.
Material usa celle segmentate con sottotitoli, contenitori tonali e ripple dei colori Android;
Miuix usa Card e righe native compatte con valore corrente e icone di colori distinti. Nessuno strato aggiuntivo di blur nelle anteprime.

Le anteprime decorative sono escluse dall’albero accessibile; l’intera card ha ruolo radio,
etichetta e stato selezionato. Testi ingranditi oltre 1,3× o larghezze ridotte impilano le
anteprime e sostituiscono i controlli segmentati con righe a tutta larghezza. Le etichette
brevi della normalizzazione sono Disattivato/Brano/Album, con descrizioni complete nel layout
impilato. Nuove stringhe in italiano e inglese.

`SettingsPane` è stato UI condiviso mantenuto in `AppState`: EQ → Indietro conserva
Riproduzione, mentre una nuova apertura delle Impostazioni parte dalla panoramica.
Il gestore Indietro interno è attivo solo sulla pagina corrente senza player o overlay sopra.
Le transizioni usano `ScreenTransition` e rispettano Riduci movimento.

Direzione verificata sulle [HIG Settings](https://developer.apple.com/design/human-interface-guidelines/settings)
e su [Material lists](https://m3.material.io/components/lists/overview). Il layout e il codice
sono propri di Songlass; nessun asset o codice Apple/SukiSU copiato.

## Reference Apple osservate

- [Impostazioni iOS 26, guida O2 iPhone 17 Pro](https://www.o2.co.uk/help/phones-sims-and-devices/apple/iphone-17-pro-ios-26/set-up-and-first-use/change-lock-screen-settings):
  fondo grigio, gruppi bianchi, righe compatte e icone colorate; screenshot di una lista scorsa.
- [Aspetto chiaro, guida EE iPhone 17e iOS 26](https://deviceguides.ee.co.uk/apple/iphone-17e-ios-26/basic-functions/using-dark-mode/):
  toolbar centrata, anteprime nello stesso gruppo, selezione sotto l’illustrazione.
- [Aspetto scuro, guida EE iPhone 16 Pro Max iOS 26](https://deviceguides.ee.co.uk/apple/iphone-16-pro-max-ios-26/basic-functions/using-dark-mode/):
  fondo nero e contenitori grigi. I valori di spaziatura e i colori di categoria sono
  scelte proprie di Songlass, non specifiche numeriche pubblicate da Apple.
- [Apple HIG Lists and tables](https://developer.apple.com/design/human-interface-guidelines/lists-and-tables):
  gerarchia di liste, gruppi, intestazioni e separazione dei contenuti.

Le immagini sono state osservate nel browser, non inserite nell’app o distribuite come asset.
Il precedente confronto `after-*.png` precede la rifinitura Liquid: usare ora `apple-liquid-*`.

## Verifica

- Android debug, lint e `:shared:compileKotlinIosArm64` compilati. Lint: 0 errori,
  17 avvisi preesistenti. Log finale `gradle-apple-final.log`. Debug finale installata.
- Inventario di nove setter e cinque callback conservato. Verificati salvataggio
  copertina, normalizzazione e AMLL, Indietro dalla sottopagina e EQ → Riproduzione.
  Al 150% le tre anteprime sono impilate, con etichette leggibili.
- Panoramica e Aspetto dei tre stili in chiaro e scuro acquisiti; Liquid nuovamente
  verificato dopo la rifinitura sulle reference iOS 26; Indietro verso la
  panoramica verificato in tutte e sei le combinazioni.
- Preferenze originali ripristinate byte per byte e scala caratteri tornata a 1,0.
  Nessun file musicale modificato o riproduzione avviata.
- Durante gli avvii ripetuti è comparso un ANR sulla Home: il thread principale
  attende `HardwareRenderer.syncAndDrawFrame`, mentre RenderThread è in
  `qemu_pipe_read → glCreateProgram_enc`. Tracce `lastanr.txt` e `anr-trace.txt`.
  Le catture `visual-*` di quegli avvii sono scartate: mostrano Home/ANR, non le
  Impostazioni. I controlli riusciti a processo già avviato sono elencati nei JSON.
  Non è una correzione del renderer né una certificazione di fluidità.
- Emulatore temporaneamente SwiftShader, come nel precedente handoff. Nessuna
  conclusione sulle prestazioni reali, nessuna prova TalkBack o runtime iOS.


Artefatti: `/home/chara/Work/songlass-settings-redesign-2026-10-20/`.
Nessuna nuova dipendenza, commit o push. Nessun file musicale modificato o riproduzione avviata.


## Rifinitura Material e Miuix

Il percorso delle sole destinazioni ha un aggancio `SettingsDestinationGroup` separato
dai gruppi di controlli; Liquid delega alla superficie esistente. `SettingsSectionTitle`
permette alle sezioni Material e Miuix di avere tipografia e colore propri.
Material usa celle segmentate da almeno 72 dp, un gap da 2 dp e un contorno esterno
arrotondato a 28 dp. Le etichette e i sottotitoli possono rifluire, senza tagliarli a una riga.
Le sezioni usano il primario; le anteprime indicano la scelta con un radio con punto.
Miuix usa `Card`, `BasicComponent` (tramite MiuixRow) e `RadioButton` della libreria
esistente. Destinazioni compatte senza descrizioni ripetute, valore corrente a destra,
reflow sotto l’etichetta per testo grande o spazio ridotto. Colori di categoria propri di
Songlass; card di anteprima con tinta tenue e controllo radio nativo, semantica del
figlio decorativo esclusa per mantenere un’unica scelta accessibile per card.

Reference:

- [M3 Lists](https://m3.material.io/components/lists/overview): varianti segmentate,
  densità e slot per etichette/sottotitoli. Le dimensioni citate sopra sono scelte di Songlass.
- [Android 16, screenshot di Xataka Android](https://www.xatakandroid.com/sistema-operativo/gran-rediseno-android-16-profundo-que-creiamos-material-3-ha-cambiado-que-parece-otro).
- [Xiaomi 15 Pro, screenshot di Notebookcheck](https://www.notebookcheck.net/Xiaomi-15-Pro-review-One-of-the-most-efficient-flagship-smartphones-thanks-to-a-special-display.939116.0.html):
  gruppi compatti e icone di categoria; non è stato classificato come HyperOS 4.
- [Miuix Card](https://compose-miuix-ui.github.io/miuix/components/card) e
  [TabRow](https://compose-miuix-ui.github.io/miuix/components/tabrow).

Android debug/lint e shared iOS compilati. Panoramica e Aspetto acquisiti in quattro
combinazioni (Material/Miuix, chiaro/scuro), selezioni salvate e Indietro verso la
panoramica verificati. In Miuix provati layout anteprime al 150% ed EQ → Indietro →
Riproduzione. Preferenze originali e font ripristinati. Nessuna riproduzione avviata,
dipendenza nuova, commit o push; nessuna nuova prova su telefono, TalkBack o runtime iOS.
Artefatti e diff della sola rifinitura:
`/home/chara/Work/songlass-settings-material-miuix-2026-10-20/`.
