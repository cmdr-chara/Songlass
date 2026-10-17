# Liquid Glass — cosa mostrano i riferimenti

Analisi dei file in `references/` (2026-10-17): video ufficiale Apple della tab bar di Apple Music
(iOS 26), schermate testi di Apple Music, schermate Poweramp e Doppler.
Confronto con l'implementazione al commit `3c90ad3`.

**Aggiornamento:** applicati Cerca separato, minimizzazione della tab bar, mini player con copertina
quadrata, tab non selezionate in grigio, vetro più trasparente, sfondo morbido e barra di stato chiara
in In riproduzione; poi pulsanti tondi preferiti/altro, menu "…" sui brani (foglio azioni) e riordino della coda
trascinando la maniglia. Preferiti solo in memoria finché non si sceglie come salvare i dati.

## Apple Music — tab bar e mini player (video WWDC25)

| Riferimento | Songlass oggi | Da fare |
|---|---|---|
| Tab normali in una pillola di vetro; **Cerca è un cerchio di vetro separato** in fondo a destra | Cerca dentro la stessa pillola | Separare Cerca in un cerchio |
| Icone **piene**, grigie se non selezionate; selezionata colorata su pillola chiara | Icone nere, selezionata viola | Icone/etichette non selezionate grigie (secondaryLabel) |
| **Scorrendo verso il basso** la tab bar si riduce a un cerchio con l'icona della tab attiva e il mini player si mette **in linea** tra quel cerchio e quello di Cerca; torna grande tornando in cima o toccando una tab | Barra sempre espansa | Implementare stato "minimizzato" (anche nelle HIG) |
| Mini player: copertina **quadrata arrotondata** piccola, titolo in grassetto, artista grigio, play/avanti pieni neri | Copertina rotonda | Copertina quadrata con angoli ~6 dp |
| Vetro molto trasparente: i colori sotto passano vivi, sfocati, con bordo luminoso | Vetro più lattiginoso/bianco | Ridurre il velo bianco, lasciare passare più colore |

## Apple Music — In riproduzione (schermate testi)

| Riferimento | Songlass oggi | Da fare |
|---|---|---|
| Sfondo = **campo di colore morbido e sfumato** preso dalla copertina (un tono dominante, desaturato) | Gradiente verticale netto a due colori, tende all'oliva | Sfondo da copertina sfocata/ingrandita, più scura e morbida |
| Barra di stato con icone **bianche** | Icone scure su sfondo scuro | Icone di sistema chiare mentre il foglio è aperto |
| In modalità compatta (testi/coda): copertina 64, titolo, artista e due **pulsanti tondi traslucidi** (preferito, altro) | Solo copertina e testi | Aggiungere pulsanti tondi (preferiti/altro) quando serviranno |

## Doppler

- Pagina album con sfondo tinto dalla copertina; Play / Shuffle affiancati (come Apple, già fatto).
- Ogni brano ha un pulsante **"…"** a destra per le azioni (riproduci dopo, aggiungi in coda…).
- Coda con **maniglie di trascinamento** per riordinare.

## Poweramp

- Mini player con **barra di avanzamento sottile**; controlli grandi e tondi; tanta personalizzazione
  (non è il riferimento estetico principale, utile per funzioni avanzate come l'equalizzatore).

## Non coperto dai riferimenti

La schermata Libreria di Apple Music (lista "Playlist / Artisti / Album / Brani" + "Aggiunti di recente")
non è nei file scaricati: la struttura attuale con il controllo segmentato è una scelta nostra.
