# Anniversario singolo in Home — 22 ottobre 2026

La sezione In questo giorno non è limitata a un brano: OnThisDay.build seleziona fino a 12 tracce con anno precedente e giorno/mese corrispondenti alla data locale corrente. Servono tag con data completa. I ricordi di ascolto derivano invece dalla cronologia datata. Queste regole non sono state modificate.

Il singolo risultato usava una tessera verticale da carosello, lasciando vuota la parte destra e occupando molta altezza. Ora, soltanto nei due gruppi anniversari/ricordi quando contengono un elemento, HomeItemRow usa ListRow con copertina da 64 dp e testo affiancato. Il tap conserva openItem e la sua semantica precedente. Due o più risultati mantengono ArtworkShelf. Gli altri caroselli della Home non cambiano.

La composizione passa dalle primitive esistenti dei tre temi, senza diramazioni per stile né dipendenze. Nessuna nuova stringa o scelta persistente. Gate Android passato con 1.051 test core +36 design system, lint 0 errori/18 warning e APK debug. La compilazione shared iOS Arm64 è passata nel gate integrato precedente all’ultima calibrazione del colore del renderer Android; iOS runtime resta aperto.

Artefatti locali: /home/chara/Work/songlass-liquid-polish-2026-10-22/ ; before-light.png e after-home.png documentano lo stesso singolo anniversario. Le verifiche visive aggiuntive sono elencate nel rapporto della rifinitura della lente. Nessun file musicale modificato o riempimento artificiale della sezione con brani non pertinenti.

Verifica visiva completata nei tre stili, in chiaro e scuro, sullo stesso anniversario singolo dell’emulatore. Material usa la propria riga tonale, Miuix quella nativa e Liquid la riga con separatore. Le catture home-material_glass-*.png, home-miuix-*.png e candidate-initial.png/after-home.png sono negli artefatti locali; home-other-styles-qa.png è soltanto un montaggio per ispezione delle catture reali.
