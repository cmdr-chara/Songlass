# Liquid e Miuix: composizione dei contenuti

23 ottobre 2026. Proseguimento del lavoro visivo su richiesta dell’utente, dopo gli incrementi Material. L’obiettivo è dare più spazio alla musica e rendere più leggibili gli accessi, preservando due linguaggi distinti. Non è una riproduzione di un’app Apple o Xiaomi.

## Liquid

Continua la direzione [Cassette/Amperfy](liquid-cassette-amperfy-2026-10-19.md): contenuti senza vetro aggiuntivo, metadati esterni alle copertine, righe e separatori sobri. Shuffle All è un comando compatto con mosaico 56 dp su superficie neutra. Una sola raccomandazione occupa una riga editoriale con cover 88 dp e testo; più raccomandazioni conservano il carosello con cover e metadati esterni.

Un unico fissato usa una riga con cover 64 dp, titolo/sottotitolo e chevron. La variante richiede esplicitamente `ShelfStyle.Pins`; gli altri scaffali e i comandi playlist mantengono la propria composizione.

Campo di ricerca con altezza minima 44 dp, crescita dall’interlinea del testo, focus discreto e clear 44 dp. Scopes neutri con accento sul testo selezionato e target minimo 44 dp. Titolo/sottotitolo delle liste hanno una piccola separazione; il colore secondario è un ruolo del tema. Player, Cerca separata, ponte e renderer della navbar Liquid restano invariati.

## Miuix

Si mantengono `Card`, `InputField` e `TabRowWithContour` della dipendenza esistente, oltre alla tipografia derivata da `MiuixTheme`. Home usa ruoli nativi più leggibili, mosaico azione 48 dp, icona semplice e raccomandazioni con cover 88 dp inset. Le scorciatoie usano il ruolo subheadline nativo al posto della riduzione custom a 13 sp.

Categorie Libreria con schede native compatte minimo 112 dp, icona, titolo e conteggio; le grandi copertine decorative non occupano più il corpo di ciascuna categoria. Singolo fissato come card orizzontale con cover 56 dp, testo e chevron. Le collezioni degli altri scaffali mantengono il comportamento esistente. I comandi `isAction` per creare/importare playlist diventano pulsanti nativi compatti in una riga separata sotto le copertine, invece di sembrare cover vuote. Una playlist con icona resta una collezione: non si deduce un comando dalla sola icona.

Filtri ancora nativi, con raggio 14 dp e spaziatura 4 dp. Conservati label misurate, scorrimento e target da 48 dp. Il componente 0.9.4 usa un’unica larghezza per tutti i tab: la misura della label più lunga resta per non troncare traduzioni e testo grande. Non viene introdotto un sostituto custom. `InputField`, expanded/query e comportamento IME restano invariati.

## Alone della navbar segnalato durante il lavoro

L’utente ha indicato un’ombra esterna sul bordo inferiore/destro della navbar Miuix in scuro. Il percorso esplicito `dropShadow` disegna raggio 10 dp, offset verticale 3 dp e nero al 18% fuori dal layer ottico clippato. In scuro viene escluso; in chiaro la proiezione precedente rimane. Vetro, rifrazione, bordo luminoso e profondità interna della lente restano attivi.

La proiezione nera non spiega da sola una tonalità blu o un bordo duro: il confronto nativo serve a distinguere la riduzione dell’alone dal bordo ottico residuo. [Verifica, immagini e limiti](../verification/liquid-miuix-composition-2026-10-23.md).

## Confini

Nessuna nuova dipendenza, asset, font o logica di libreria/ricerca/riproduzione. Implementazione originale; reference e studio delle API rimangono tali. Le righe Liquid sono anche un fallback per alcune statistiche: quel consumer riceve spaziatura/colore secondario aggiornati, mentre i renderer ordinari Material/Miuix sono autonomi. Approvazione visiva dell’utente e prove complete di accessibilità/hardware sono separate dal gate di compilazione.
