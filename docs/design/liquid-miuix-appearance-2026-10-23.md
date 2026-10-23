# Aspetto Liquid e Miuix — 23 ottobre 2026

## Obiettivo

Estendere la semplificazione di Aspetto approvata come direzione per Material agli altri due stili: quattro preferenze, valori attuali leggibili, alternative al tocco, nessuna anteprima stilizzata. Più personalità senza dilatare gli spazi o aggiungere sezioni. Material conserva la composizione e il feedback corretto del precedente incremento.

## Liquid

Gruppo neutro continuo con angoli14 dp, icone28 dp, righe min56 dp, separatori sottili e valori a destra; selezione con spunta nel picker testuale. Il colore di accento segnala lo stile attivo, senza una grande superficie primaria. Feedback di pressione contenuto alla riga, nessun nuovo livello ottico.

## Miuix

Superficie continua con angoli22 dp, icone28 dp, righe min60 dp e controlli nativi Miuix: BasicComponent, Card, RadioButton e overlay. Valori a destra e accento misurato sullo stile corrente, geometria e spaziatura proprie di HyperOS. Nessuna implementazione Material travestita.

## Integrazione e adattamento

I lazy item, i mark e gli anchor della ricerca rimangono sulle stesse preferenze. Un flag di fine gruppo permette a Copertina di chiudere la superficie sulle piattaforme senza cambio icona. A testo grande o larghezza ridotta i valori vanno sotto il titolo, con altezza naturale. Back e Annulla chiudono il picker; una selezione invoca la callback prima della chiusura. Le note su copertina e icona sono nei rispettivi picker.

Le miniature restano disponibili al benvenuto, che ha un’altra funzione; non sono composte nella pagina Aspetto. Nessuna nuova dipendenza, asset o codice esterno. [Prove native e limiti](../verification/liquid-miuix-appearance-2026-10-23.md).
