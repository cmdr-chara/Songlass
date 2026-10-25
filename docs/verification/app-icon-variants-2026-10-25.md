# Varianti icona app — 25 ottobre 2026

Implementate sei scelte in Impostazioni → Aspetto, nei tre stili: **Automatica**, **Liquid Glass**, **Material Glass**,
**Miuix**, **Viola**, **Notte**. Un solo glifo originale (cuore e dieci barre radiali), otto risorse concrete.
Nessuna dipendenza aggiunta, nessuna generazione immagini AI, nessun push.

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
