# UI Liquid: studio Cassette e Amperfy — 19 ottobre 2026

## Riferimenti visivi e limiti

Esaminati nel browser sei screenshot pubblicati dai progetti:
- [Cassette](https://github.com/CassetteLab/cassette#screenshots): Home, album, player.
- [Amperfy](https://github.com/BLeeEZ/amperfy#ios): Libreria, menu contestuale album, player con coda.
- [HIG liste](https://developer.apple.com/design/human-interface-guidelines/lists-and-tables),
  [layout](https://developer.apple.com/design/human-interface-guidelines/layout) e
  [pulsanti](https://developer.apple.com/design/human-interface-guidelines/buttons).

L’analisi riguarda immagini ufficiali, non una prova delle due app su iOS. La schermata
Amperfy chiamata AlbumDetail mostra un menu contestuale; quella Player mostra la coda.
Non le si considera prova dei rispettivi layout completi. Le scelte seguenti sono un
adattamento originale per Songlass, non misure dichiarate dagli autori o prescritte da Apple.
Non sono stati importati codice, icone, artwork, font o dipendenze dei progetti.

## Osservazioni e applicazione

Cassette dà risalto alle copertine e lascia i metadati fuori dalle immagini; la sua Home
usa anche navigazione a elenco. Amperfy rende le categorie della libreria come righe con
icona e indicatore di apertura. Album e comandi hanno ruoli visivi distinti.

- Home: scorciatoie senza card piene, copertine da 48 dp, titolo da 15 sp fino a due righe;
  margine da 20 dp e raccomandazioni da massimo 192 dp con metadati esterni e mosaici reali.
- Libreria: le quattro categorie Liquid sono righe con icona, conteggio e chevron; rotte,
  preferiti, Fissati e ordinamento delle cartelle restano quelli esistenti.
- Playlist: cover e titoli prima dei comandi. Nuova playlist, nuova playlist intelligente
  e importazione sono una riga di azioni compatte con altezza comune e testi adattabili.
- Dettagli: tipo e azioni secondarie discreti; titolo, artista e metadati centrati; Play
  primario e Casuale secondario con etichette. Restano tinta, header artwork e azioni esistenti.
- Liste: separatori più leggeri, testo secondario più leggibile, titoli fino a due righe e
  altezza minima che può crescere con contenuto e caratteri grandi.

## Confini dell’implementazione

`GlassLook.contentHorizontalInset`, `sectionTitleBottomPadding` e `libraryCategoriesAsRows`
selezionano la geometria Liquid. Material e Miuix dichiarano i valori precedenti e mantengono
i propri override. `ShelfItem.isAction` distingue un comando da una playlist con icona
segnaposto: il solo possesso di un’icona non determina la posizione del contenuto.
Nessun cambiamento a core, persistenza o riproduzione; navbar, Cerca separata, ponte,
transizione del mini player, layout square/edge e ultimo editor Liquid sono conservati.

## Verifica

Log, screenshot e inventario del delta in
`/home/chara/Work/songlass-liquid-reference-2026-10-19`.
Build Android, lint e `:shared:compileKotlinIosArm64` passati (`build-final.log`).
Controllo mirato dell’emulatore: Home, Libreria e album ABBA Gold in chiaro/scuro;
apertura categorie e annullamento del nuovo editor; smoke della Libreria Material/Miuix
nelle due apparenze e ripristino delle preferenze originali. Esito finale in `completion.md`.
Non ripetuta la suite core per modifiche di sola presentazione. Non eseguiti una verifica
TalkBack completa, benchmark prestazionali o una prova reale iOS.
