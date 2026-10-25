# Varianti icona app — 25 ottobre 2026

Implementate sei scelte in Impostazioni → Aspetto, nei tre stili: **Automatica**, **Liquid Glass**, **Material Glass**,
**Miuix**, **Viola**, **Notte**. Un solo glifo originale (cuore e dieci barre radiali), otto risorse concrete.
Nessuna dipendenza aggiunta, nessuna generazione immagini AI, nessun push.

## Stato corrente: palette dinamiche Android

Le sei finiture Android Liquid/Material/Miuix leggono ora i colori pubblici della palette del telefono.
La tabella esadecimale iniziale sotto descrive **soltanto i fallback PNG/SVG/iOS**; non i colori attuali Android.
Violet/Night rimangono fisse. Il medesimo adaptive drawable in `shared/src/androidMain/res` è usato dagli alias e
rasterizzato per l’anteprima: nessuna palette simulata con PNG statiche su Android. Forma e tinta finale possono
comunque dipendere dalle personalizzazioni del launcher.

Liquid conserva un gradiente neutro con cuore accentato; Material un fondo tonale; Miuix un fondo colorato più deciso.
Colori di sfondo, barre e cuore cambiano insieme. Le sei geometrie e maschere monocromatiche restano invariate.
I 24 XML di stile sono stati spostati da androidApp a shared mantenendo nomi e riferimenti; Violet/Night e splash
restano nel modulo Android principale. Nessuna nuova dipendenza, preferenza, accesso allo sfondo o generazione immagini.
Il dettaglio dei riferimenti `system_*` è in `design/icon/generated-manifest.json` e nel generatore.

La preview Android è memorizzata per drawable, configurazione, densità e **tutti i colori risolti effettivamente usati**
(22 riferimenti per le sei varianti, 19 distinti). Una palette cambiata invalida la bitmap; nessuna rasterizzazione per frame.
iOS mantiene i PNG inclusi; l’API pubblica seleziona solo icone nel bundle e la tinta della Home resta una scelta di sistema.
Il selettore ha descrizioni EN/IT distinte per evitare di promettere colori Android dinamici su iPhone.

Fonti: [palette Android](https://source.android.com/docs/core/display/material),
[icone adaptive e tinta del launcher](https://developer.android.com/develop/ui/compose/system/icon_design_adaptive),
[icone alternative UIKit](https://developer.apple.com/documentation/uikit/uiapplication/setalternateiconname(_:completionhandler:)),
[aspetti delle icone Apple](https://developer.apple.com/design/human-interface-guidelines/app-icons).

## Comportamento e compatibilità

Automatica sceglie la famiglia dello stile attivo e il chiaro/scuro dell’aspetto dell’app. Le tre famiglie esplicite seguono
anch’esse l’aspetto dell’app; Sistema legge la configurazione OS Android o i trait iOS. Viola e Notte restano fisse.
Viola resta il default: nessuna conversione automatica delle preferenze precedenti. Chiave `settings.app_icon`, valori
legacy, reset e inclusione delle chiavi `settings.*` nel backup conservati.

Android conserva il cambio differito: si aggiorna l’alias quando tutte le Activity hanno terminato lo stop, mantenendo
un solo launcher abilitato. iOS espone il controllo solo se `supportsAlternateIcons` è vero e applica con UIKit pubblico
in stato attivo: richieste sul main thread, serializzate/accorpate, nessun retry infinito dopo errore e nessuna soppressione
privata degli avvisi Apple. Foreground e cambi di aspetto aggiornano la risoluzione automatica.

| Risorsa | Sfondo | Barre | Cuore | Alias Android / nome alternativo iOS |
|---|---|---|---|---|
| Viola | `#6C3BEE` | `#FFFFFF` | `#FFD23F` | `LauncherViolet` / primario `AppIcon` (`nil`) |
| Notte | `#0D0B14` | `#FFD23F` | `#FF2A2A` | `LauncherNight` / `AppIconNight` |
| Liquid chiaro | gradiente `#FFFFFF` → `#ECEEF5` → `#CFD6E3` | `#58657D` | `#D45561` | `LauncherLiquidLight` / `AppIconLiquidLight` |
| Liquid scuro | gradiente `#414653` → `#242833` → `#11151E` | `#E8EDF6` | `#FFD16C` | `LauncherLiquidDark` / `AppIconLiquidDark` |
| Material chiaro | `#DDE3FF` | `#485B95` | `#A93650` | `LauncherMaterialLight` / `AppIconMaterialLight` |
| Material scuro | `#26324F` | `#B7C7FF` | `#FFB4AB` | `LauncherMaterialDark` / `AppIconMaterialDark` |
| Miuix chiaro | `#16B9C2` | `#FFFFFF` | `#9B173F` | `LauncherMiuixLight` / `AppIconMiuixLight` |
| Miuix scuro | `#DE626B` | `#FFF0DF` | `#234E60` | `LauncherMiuixDark` / `AppIconMiuixDark` |

## Asset e generazione

Fonte unica: `design/icon/build_style_icons.py`. Comando dalla radice:

```bash
python3 design/icon/build_style_icons.py --apply
```

Due generazioni complete producono gli stessi byte per tutti i **99 output**: 24 SVG, 34 XML, 8 JSON e 33 PNG RGB opachi.
I **22 file legacy** restano identici; le otto risorse monochrome Android condividono gli stessi byte.
Verificati sintassi Python, XML/SVG/JSON, dimensioni/opacità PNG e manifest con otto alias e un solo default abilitato.
La correzione finale del cuore Miuix chiaro (`#9B173F`, contrasto 3,38:1 sul fondo) conserva determinismo e identità legacy.

Evidenze locali: `/home/chara/Work/songlass-icons-2026-10-25/generation-proof.json` e contact sheet
`/home/chara/Work/songlass-icons-2026-10-25/variants.png`.

Xcode dichiara sette set alternativi oltre ad `AppIcon`; ogni set contiene rendition normale, dark e tinted.
Sono PNG in asset catalog, **non** un file `.icon` multistrato di Icon Composer. Le tinte monochrome Android e tinted iOS
possono sostituire i colori selezionati quando l’utente personalizza la Home. Le otto palette sono risorse incluse:
non è un editor di palette arbitrarie né una generazione illimitata di icone a runtime.

## Verifica integrata

- **Test:** 1060 test core in 131 suite, zero failure/error/skipped, inclusi tre nuovi test per la matrice completa del resolver,
  le famiglie esplicite e il round-trip/default/reset legacy. Conteggi dagli XML reali; core aggiornato nel gate finale,
  dopo l’esecuzione nel gate precedente. Le 36 prove designsystem esistenti non sono state rieseguite in questo incremento.
- **Build/lint Android:** APK debug compilato, lint 0 errori e 18 avvisi. Gate offline incrementale riuscito in 1m03s
  (13 task eseguiti, 210 aggiornati). Il primo tentativo si è fermato per una directory temporanea assente; un successivo
  tentativo ha rilevato due import enum UIKit errati, corretti prima del gate finale.
- **Android nativo:** APK debug `c9a190c4a7b1722dafcf815c2846677e73cbe4fbb2ca56008b954d569a0e8232` installato
  conservando i dati su `emulator-5556`. Controllate le sei opzioni nel selettore Material e Automatica nella pagina Miuix.
  Il cambio resta differito in primo piano; dopo Home è attivo il solo `LauncherMiuixDark`. La corrispondenza di tutti gli
  otto alias è verificata staticamente; non sono stati provati otto cambi nativi né tutti i launcher OEM.
- **Ripristino:** preferenze originali verificate byte per byte prima del riavvio, solo alias `LauncherViolet` ripristinato,
  MainActivity lasciata visibile. Font 1.0, locale originale `[]`, IME chiusa, display 1280×2856 e densità 480 conservati.
- **iOS:** `:shared:compileKotlinIosArm64` effettivamente eseguito e passato. Build dell’app Xcode e runtime iPhone
  aperti; nessuna esecuzione iOS verificata su Linux. La configurazione del catalogo non dimostra il cambio su un dispositivo.

Evidenze locali aggiuntive: `gates.log`, `native-check.json`, `restore-proof.json`,
`icon-picker-six-options.png` e `automatic-miuix-active.png` nella cartella di verifica indicata sopra.
La copia privata delle preferenze usata per il ripristino resta fuori dalla repository.

Questo incremento non completa gli aperti precedenti su matrice UI, TalkBack o hardware audio.

## Anteprime nel selettore — 25 ottobre 2026

Su richiesta successiva, ciascuna opzione mostra il PNG reale da 36 dp accanto al nome nei tre stili.
Automatica usa il resolver esistente e aggiorna la miniatura con stile/aspetto; label e controllo di selezione
restano nella stessa riga accessibile. Le immagini sono decorative, senza target aggiuntivi. Gli altri picker
non compongono anteprime. Nessun nuovo asset, preferenza o dipendenza.

Gate Android offline incrementale passato in 1m57s (47 task eseguiti, 154 aggiornati), lint 0 errori / 18 avvisi;
core/designsystem aggiornati. APK `44e7cf3da0abe0ce9b188a8103f3befa6c29f57f656338bb7ec3af3e478b163e`
installato su emulator-5556. Selettore aperto/chiuso e sei opzioni visibili in Material, Liquid e Miuix scuri;
le tre catture sono state riviste. Preferenze originali ripristinate byte per byte prima del riavvio,
Violet ripristinata e MainActivity visibile. Evidenze locali nella sottocartella `preview/` del percorso sopra,
con log `preview-gates.log` e `preview-check.log`. Non rieseguiti iOS, testo grande o matrice chiara in questo ritocco.

## Verifica delle palette dinamiche

- Generatore: due esecuzioni `--android-only` con manifest completo dei 99 output byte-identico, SHA
  `0e19ef90686a736f165982726264bca1bae2b3a50f3a7a59d217c154e6b9f439`.
  Tutti i 22 legacy e i fallback SVG/iOS/PNG comuni identici alla base; 12 layer colore modificati,
  sei adaptive e sei monochrome identici dopo lo spostamento. Simboli pubblici verificati nell’SDK installato.
- Gate offline incrementale Android + shared iOS Arm64 passato in 2m32s (56 eseguiti, 5 da cache, 165 aggiornati).
  Lint: 0 errori / 18 avvisi. Core e designsystem aggiornati: XML precedenti con 1060 + 36 test, zero failure/error/skipped;
  nessun nuovo test core necessario per questo aggiornamento di risorse/presentazione. Task shared iOS effettivamente eseguito.
- APK debug `8cad441b69c1f013a02ac85ec7a4e92e5416fc63dae76af693b5e62ca98d7f13` installato conservando i dati su emulator-5556.
  Palette iniziale blu e palette verde impostata attraverso l’opzione di sistema; selettori dei tre stili scuri acquisiti
  con entrambe, più tre stili chiari con il verde. Le anteprime cambiano; Violet/Night restano fisse.
  Palette verde stabilizzata su due letture complete consecutive; nove catture riviste, cinque anche da un revisore indipendente.
  Contrasto glifo/sfondo sulle sei varianti × due palette: minimo 4,981:1, inclusi campioni dei gradienti;
  misura dei colori risolti, non certificazione di accessibilità o di tutte le palette possibili.
  Android ha ricreato l’Activity durante il cambio della palette: il selettore è stato riaperto, non dichiarato persistente.
- Automatica risolta nel solo alias `LauncherMiuixLight` dopo Home; preferenze originali ripristinate byte per byte prima
  del riavvio e solo alias `LauncherViolet` ripristinato. Palette OS e impostazione originale verificate dopo il ripristino.
  MainActivity visibile; font 1.0, locale `[]`, IME chiusa, display e densità originali conservati.
- Revisione sorgenti indipendente: mapping dei colori XML/cache coincidente per tutte le sei finiture; nessuna discrepanza aperta.
- Aperti: cache/maschere dei launcher OEM sul telefono, modalità icone a tema del launcher, font grande e matrice completa
  dei colori, build Xcode e runtime iPhone. Il PNG iOS non rappresenta la tinta effettiva scelta sulla Home.

Evidenze locali: `dynamic-generation-proof.json`, `dynamic-gates.log`, `dynamic-check-final.log` e la sottocartella
`dynamic/` (nove PNG/XML, `native-check.json`, `restore-proof.json`, `contrast-proof.json`) nel percorso di verifica già indicato.
Le copie private delle preferenze e dello stato OS restano fuori dalla repository.

## Successiva build IPA

La [prima build Xcode completa](../build-ios-ipa.md) è ora riuscita su GitHub Actions con Xcode 26.6:
asset catalog compilato e sette icone alternative presenti nel plist dell’IPA verificata. Le precedenti note
«build Xcode aperta» descrivono lo stato al momento dei gate locali iniziali. Firma/installazione, tinta Home
e cambio reale dell’icona su iPhone restano da verificare; nessuna inferenza runtime dalla build.
