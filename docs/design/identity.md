# Identità Songlass

Direzione del 2026-10-19: mantenere il nome e il simbolo originali. Il nome resta provvisorio
fino alla verifica dei marchi e degli account degli store: [ricerca preliminare](../research/name-2026-10-19.md).

## Nome e voce

**Songlass**, una sola parola, S iniziale maiuscola. Nessuno spazio o suffisso legato allo stile.
Descrizione: «Il tuo lettore di musica locale.» / «Your local music player.».
Testi brevi, azioni concrete, titolo e artista protagonisti; evitare promesse di streaming o cloud.
Package Android attuale: `dev.cmdrchara.songlass`. Nessun contatto o dominio pubblicato inventato.

## Simbolo e colori

Le cinque barre sonore costituiscono il simbolo; la bolla di vetro è stata tolta il 22 ottobre 2026.
Ogni stile ha la propria icona (vedi sotto), ma il simbolo resta lo stesso. Il gradiente Liquid va da
`#B57BFF` a `#4A1CCB` (da `#8C5CFF` a `#2C0F86` nella variante scura). Il colore della copertina
continua a guidare gli accenti del player.
Miuix: base `#F6F6F8`/`#101011`, schede bianche/`#202023`, accento senza cover `#7146D8`/`#B49AFF`.
Usare i token semantici del tema per testo e sfondi, mai i colori dell’icona come testo arbitrario.

- Icona principale: quella Liquid (stile predefinito); Material e Miuix hanno la propria.
- Scura: stesso simbolo su viola più profondo (solo iOS e immagini interne).
- A tema: silhouette delle barre (Liquid, Miuix) o del biscotto con le barre ritagliate (Material).
- Android: foreground/background separati e layer monochrome adattivo per ognuna.
- iOS: immagini opache 1024 × 1024 default/dark/tinted nel catalogo esistente. Non è un file
  Icon Composer stratificato; aspetto clear e resa sul dispositivo restano da verificare con Xcode.

Non ritagliare il cerchio, stirare le barre o aggiungere loghi di piattaforma. Per un uso del marchio
fuori dall’icona lasciare almeno una larghezza della barra centrale libera attorno alla silhouette.
L’icona completa serve per launcher e Informazioni; a dimensioni ridotte preferire la silhouette.
I font dell’interfaccia restano quelli dei rispettivi temi: nessun SF Pro o MiSans redistribuito.

## Sorgenti e rigenerazione

Dal 22 ottobre 2026 ogni stile ha la propria icona, sempre con le cinque barre sonore e il viola
(più vivo di prima). La bolla di vetro è stata tolta.

| Stile | Icona |
|---|---|
| Liquid Glass | cinque barre di vetro (bordo luminoso, riempimento trasparente) su viola profondo |
| Material Glass | forma espressiva a «biscotto» viola con barre bianche su lavanda chiara |
| Miuix | cinque barre bianche e spesse su sfumatura viola-blu |

Da `/home/chara/Songlass`:

```bash
python3 design/icon/build_style_icons.py            # anteprime SVG in design/icon/styles/
python3 design/icon/build_style_icons.py --apply    # anche risorse Android, splash, iOS e immagini interne
```

Richiede Python e `rsvg-convert`; nessuna nuova dipendenza app. Modificare il generatore, non i file derivati.

- `design/icon/styles/`: anteprime SVG e il foglio di confronto.
- `androidApp/src/main/res/drawable/ic_launcher_{liquid,material,miuix}_{background,foreground,monochrome}.xml`
  e `mipmap-anydpi/ic_launcher_{liquid,material,miuix}.xml`; `ic_launcher.xml` è la copia di quella Liquid.
- `androidApp/src/main/res/drawable/splash_icon.xml`: disco viola con barre che crescono.
- `iosApp/iosApp/Assets.xcassets/AppIcon.appiconset/`: tre immagini (chiara, scura, a tinta).
- `shared/src/commonMain/composeResources/drawable/songlass_brand_{light,dark}.png`: il segno mostrato in Informazioni e nel benvenuto.

Il simbolo nasce dall’idea originale del progetto, semplificata nel generatore;
nessun asset o codice Apple, PixelPlayer o SukiSU è incorporato. La libreria ufficiale Miuix è usata
secondo la sua licenza Apache-2.0; non è una fonte per il logo Songlass.

Riferimenti di piattaforma consultati:
[icone adattive Android](https://developer.android.com/develop/ui/views/launch/icon_design_adaptive),
[icone Apple](https://developer.apple.com/design/human-interface-guidelines/app-icons),
[Icon Composer](https://developer.apple.com/documentation/xcode/creating-your-app-icon-using-icon-composer).
