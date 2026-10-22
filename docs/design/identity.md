# Identità Songlass

Direzione del 2026-10-19: mantenere il nome e il simbolo originali. Il nome resta provvisorio
fino alla verifica dei marchi e degli account degli store: [ricerca preliminare](../research/name-2026-10-19.md).

## Nome e voce

**Songlass**, una sola parola, S iniziale maiuscola. Nessuno spazio o suffisso legato allo stile.
Descrizione: «Il tuo lettore di musica locale.» / «Your local music player.».
Testi brevi, azioni concrete, titolo e artista protagonisti; evitare promesse di streaming o cloud.
Package Android attuale: `dev.cmdrchara.songlass`. Nessun contatto o dominio pubblicato inventato.

## Simbolo e colori

Il simbolo è un **cuore circondato da dieci barre sonore** che si irradiano (decisione del 22 ottobre 2026,
dopo il confronto con le icone dei lettori più diffusi: simbolo pieno e distintivo, due colori, fondo piatto).
È **lo stesso per tutti gli stili**: Liquid, Material e Miuix non hanno icone diverse. Il colore della
copertina continua a guidare gli accenti del player.
Miuix: base `#F6F6F8`/`#101011`, schede bianche/`#202023`, accento senza cover `#7146D8`/`#B49AFF`.
Usare i token semantici del tema per testo e sfondi, mai i colori dell’icona come testo arbitrario.

| Icona | Fondo | Barre | Cuore |
|---|---|---|---|
| **Viola** (predefinita) | `#6C3BEE` | `#FFFFFF` | `#FFD23F` |
| **Notte** (alternativa, Impostazioni → Aspetto → Icona dell’app) | `#0D0B14` | `#FFD23F` | `#FF2A2A` |

- Scura (solo iOS e immagini interne): stesso disegno su viola profondo `#2A1472`.
- A tema: silhouette di barre e cuore in un solo colore (layer monochrome Android).
- Android: foreground/background separati e layer monochrome adattivo per ognuna. Il disegno sta nella
  zona sicura da 66 unità (fattore 0,82).
- La scelta dell’icona cambia l’alias del launcher; per non mandare l’app in Home mentre si sta usando,
  il cambio avviene quando l’ultima schermata esce dal primo piano.
- iOS: immagini opache 1024 × 1024 default/dark/tinted nel catalogo esistente (solo l’icona viola; nessuna
  icona alternativa su iOS per ora). Non è un file Icon Composer stratificato; aspetto clear e resa sul
  dispositivo restano da verificare con Xcode.
- Nell’app il segno compare animato (`SonglassMark`: le barre respirano, il cuore pulsa; fermo con Riduci
  movimento) nei tre benvenuti, e statico in Informazioni.

Non ritagliare il cerchio, stirare le barre o aggiungere loghi di piattaforma. Per un uso del marchio
fuori dall’icona lasciare almeno una larghezza della barra centrale libera attorno alla silhouette.
L’icona completa serve per launcher e Informazioni; a dimensioni ridotte preferire la silhouette.
Il cuore e i fiori restano generici: nessun riferimento diretto a opere di terzi nell’icona pubblica.
I font dell’interfaccia restano quelli dei rispettivi temi: nessun SF Pro o MiSans redistribuito.

## Sorgenti e rigenerazione

Da `/home/chara/Songlass`:

```bash
python3 design/icon/build_style_icons.py            # anteprime SVG in design/icon/styles/
python3 design/icon/build_style_icons.py --apply    # anche risorse Android, splash, iOS e immagini interne
```

Richiede Python e `rsvg-convert`; nessuna nuova dipendenza app. Modificare il generatore, non i file derivati.

- `design/icon/styles/`: anteprime SVG delle due icone.
- `design/icon/concepts/`: i giri di concept che hanno portato a questa scelta (solo consultazione).
- `androidApp/src/main/res/drawable/ic_launcher_{violet,night}_{background,foreground,monochrome}.xml`
  e `mipmap-anydpi/ic_launcher_{violet,night}.xml`; `ic_launcher.xml` è la copia di quella viola.
- `androidApp/src/main/res/drawable/splash_icon.xml`: disco viola con le barre che crescono una dopo l’altra e il cuore che compare per ultimo.
- `iosApp/iosApp/Assets.xcassets/AppIcon.appiconset/`: tre immagini (chiara, scura, a tinta).
- `shared/src/commonMain/composeResources/drawable/songlass_brand_{light,dark}.png` e `songlass_icon_night.png`: il segno mostrato in Informazioni e l’anteprima della scelta.

Il simbolo nasce dall’idea originale del progetto, semplificata nel generatore;
nessun asset o codice Apple, PixelPlayer o SukiSU è incorporato. La libreria ufficiale Miuix è usata
secondo la sua licenza Apache-2.0; non è una fonte per il logo Songlass.

Riferimenti di piattaforma consultati:
[icone adattive Android](https://developer.android.com/develop/ui/views/launch/icon_design_adaptive),
[icone Apple](https://developer.apple.com/design/human-interface-guidelines/app-icons),
[Icon Composer](https://developer.apple.com/documentation/xcode/creating-your-app-icon-using-icon-composer).
