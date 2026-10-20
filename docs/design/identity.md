# Identità Songlass

Direzione del 2026-10-19: mantenere il nome e il simbolo originali. Il nome resta provvisorio
fino alla verifica dei marchi e degli account degli store: [ricerca preliminare](../research/name-2026-10-19.md).

## Nome e voce

**Songlass**, una sola parola, S iniziale maiuscola. Nessuno spazio o suffisso legato allo stile.
Descrizione: «Il tuo lettore di musica locale.» / «Your local music player.».
Testi brevi, azioni concrete, titolo e artista protagonisti; evitare promesse di streaming o cloud.
Package Android attuale: `dev.cmdrchara.songlass`. Nessun contatto o dominio pubblicato inventato.

## Simbolo e colori

La bolla di vetro e le cinque barre sonore costituiscono il simbolo. È indipendente dai tre stili;
non cambia passando da Liquid a Material o Miuix. Il generatore conserva la geometria originale.
Il gradiente chiaro usa `#B396FB`, `#7C55F6`, `#4C22E4`; la variante scura usa una base carbone
violacea (`#292337` → `#08090F`). I riflessi caldi/freddi rimangono parte dell’icona, non diventano
colori obbligatori per i controlli. Il colore della copertina continua a guidare gli accenti del player.
Miuix: base `#F6F6F8`/`#101011`, schede bianche/`#202023`, accento senza cover `#7146D8`/`#B49AFF`.
Usare i token semantici del tema per testo e sfondi, mai i colori dell’icona come testo arbitrario.

- Icona principale: bolla e barre sul gradiente viola, identità già presente nel progetto.
- Scura: stesso simbolo su fondo carbone, senza invertire riflessi e luci.
- A tema: silhouette delle cinque barre; niente dettagli fotometrici indispensabili alla lettura.
- Android: foreground/background separati, drawable notturno e layer monochrome adattivo.
- iOS: immagini opache 1024 × 1024 default/dark/tinted nel catalogo esistente. Non è un file
  Icon Composer stratificato; aspetto clear e resa sul dispositivo restano da verificare con Xcode.

Non ritagliare il cerchio, stirare le barre o aggiungere loghi di piattaforma. Per un uso del marchio
fuori dall’icona lasciare almeno una larghezza della barra centrale libera attorno alla silhouette.
L’icona completa serve per launcher e Informazioni; a dimensioni ridotte preferire la silhouette.
I font dell’interfaccia restano quelli dei rispettivi temi: nessun SF Pro o MiSans redistribuito.

## Sorgenti e rigenerazione

Da `/home/chara/Songlass`:

```bash
python design/icon/build_icon.py
```

Richiede Python e `rsvg-convert` già presenti nell’ambiente di sviluppo; nessuna nuova dipendenza
app. Modificare il generatore, non gli XML/PNG derivati.

- `design/icon/songlass-icon.svg`: master principale.
- `design/icon/variants/songlass-{light,dark,tinted,mark}.svg`: varianti vettoriali.
- `androidApp/src/main/res/drawable/ic_launcher_{foreground,background,monochrome}.xml`.
- `androidApp/src/main/res/drawable-night/ic_launcher_background.xml`.
- `iosApp/iosApp/Assets.xcassets/AppIcon.appiconset/`: tre immagini e catalogo.
- `shared/src/commonMain/composeResources/drawable/songlass_brand_{light,dark}.png`.

Il simbolo deriva dall’illustrazione originale già presente nel progetto, ricostruita dal generatore;
nessun asset o codice Apple, PixelPlayer o SukiSU è incorporato. La libreria ufficiale Miuix è usata
secondo la sua licenza Apache-2.0; non è una fonte per il logo Songlass.

Riferimenti di piattaforma consultati:
[icone adattive Android](https://developer.android.com/develop/ui/views/launch/icon_design_adaptive),
[icone Apple](https://developer.apple.com/design/human-interface-guidelines/app-icons),
[Icon Composer](https://developer.apple.com/documentation/xcode/creating-your-app-icon-using-icon-composer).
