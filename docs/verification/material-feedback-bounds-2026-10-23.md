# Feedback Material entro il controllo — 23 ottobre 2026

## Difetto e causa

Lo screenshot dell’utente mostrava un arco grigio/diagonale che attraversava più righe nel selettore Stile interfaccia. Riprodotto sull’APK `f4eadd6c3b52385c3fc8c5419b56fb22fea898e04151a7c55dbadf80e8102fdb` con una pressione mantenuta sulla riga Liquid Glass; riprodotto anche sulla destinazione Aspetto nell’indice impostazioni, invadendo Personalizza Home. I gesti sono stati annullati senza attivare i comandi.

`RippleNode.draw()` calcola correttamente il raggio fino all’angolo più lontano, ma disegnava il cerchio senza limitarlo ai propri bounds. Su una riga larga e bassa il cerchio raggiungeva le righe vicine; il ritaglio esterno del dialogo/gruppo esponeva il grande arco. Non era la sola selezione radio né una semplice tinta hover: entrambi i casi sono stati riprodotti nativamente con pressione tenuta.

## Correzione

`MaterialControls.kt`: `drawContent()` resta invariato; soltanto state layer e cerchio del feedback sono racchiusi in `clipRect`. Il ritaglio arrotondato del contenitore rimane applicabile. Non cambiano origine, raggio, opacità, durata, eventi di pressione/rilascio/cancellazione, focus/hover o modalità movimento ridotto. Il renderer condiviso copre tutti i consumer MaterialRipple; Liquid e Miuix restano invariati.

## Regressione nativa

Emulatore `songlass_api37`, Android37, GPU host. Stessa posizione e durata della pressione prima/dopo, CANCEL senza selezione. Screenshot idle, held e cancelled per selettore e indice. Confronto RGB nelle aree del controllo adiacente, soglia maggiore di5/255 per canale:

| Area adiacente osservata | Prima | Dopo |
|---|---:|---:|
| Miuix sotto Liquid Glass, selettore stile |81259 /84216 pixel alterati |0 /84216 |
| Personalizza Home sotto Aspetto, indice |33078 /37674 pixel alterati |0 /37674 |

La regione della riga premuta continua a mostrare il feedback; dopo CANCEL torna allo stato idle (zero pixel sopra soglia nelle aree confrontate). Queste sono regioni campione, non una scansione di ogni pixel di ogni schermata. Dati completi in `ripple-native-regression.json`; fotogrammi `ripple-before-*`, `ripple-after-*`, `ripple-overview-before-*` e `ripple-overview-after-*` nella cartella privata `/home/chara/Work/songlass-settings-rework-2026-10-23/`.

Gate Android offline incrementale passato (`gate-ripple-bounds.log`, exit0):1056 core +36 designsystem, nessun fallimento/errore/skipped; lint0 errori/18 avvisi, APK debug compilato. Nessuna dipendenza aggiunta. Nessuna nuova prova runtime di focus/hover, movimento ridotto, telefono o iOS; il codice di questi stati non è stato cambiato. Le verifiche di Aspetto chiaro/scuro e testo150 precedono questa sola modifica di ritaglio; non vengono dichiarate ripetute.

APK finale compilato, installato e avviato:

`c27760daf69bb52a49d118a67ce257a3a6dcb5306e00b69312387e7f0b6a403f`

Hash locale/installato coincidenti, preferenze originali byte per byte (EQ incluso), font1.0 e schermata Aspetto visibile: `ripple-final-artifact.json`. Screenshot finale `appearance-ripple-fixed.png`. Nessun cambiamento alla riproduzione, alle raccolte o ai suoni di sistema; nessun push.
