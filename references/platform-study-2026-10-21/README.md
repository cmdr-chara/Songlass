# Reference per il primo incremento visibile — 21 ottobre 2026

Selezione privata di **14 immagini**, consultata dopo il codice, `CLAUDE.md`, la roadmap,
i report recenti e lo [studio Poweramp 1032](../poweramp/study-2026-10-20/README.md).
Sono immagini di riferimento delle piattaforme e dei progetti indicati, **non screenshot
prima/dopo di Songlass**. Non sono incluse negli asset o nei pacchetti dell'app.

## Selezione e provenienza

| Raccolta | Materiale selezionato | Versioni e limiti |
|---|---|---|
| [Apple / Google](apple-google/README.md) | 4 immagini Apple Music/Impostazioni, 1 composizione ufficiale M3 Expressive, 3 schermate prodotto Pixel | Guida iPhone esplicitamente iOS 26; Android 16 / rollout Pixel di settembre 2025. Documentazione HIG e Material consultata il 21 ottobre 2026. Nessun numero di build inventato. |
| [Xiaomi / Miuix / SukiSU](xiaomi-miuix/README.md) | Impostazioni Xiaomi 14T, poster File Manager HyperOS 4, 3 tavole Miuix con chiaro/scuro e controlli, cattura SukiSU | Supporto Xiaomi: build non dichiarata. HyperOS 4: pagina ufficiale cinese, poster promozionale. Miuix: progetto indipendente, commit fissato; Songlass usa 0.9.4. SukiSU: v4.2.0 visibile, cattura utente su OnePlus. |

I manifest delle due raccolte registrano URL della pagina e dell'immagine, dimensioni,
versione attribuibile, osservazioni e SHA-256; tutti i **14 hash** sono stati ricontrollati.
Le immagini originali non sono state modificate. Il codice UI di Songlass è originale;
Miuix viene utilizzato attraverso la dipendenza già presente, senza copiarne il sorgente.

**HyperOS 4:** la pagina cinese ufficiale identifica effettivamente quella versione e una
fase beta, mentre la pagina globale consultata resta HyperOS 3. Questo non autorizza a
rinominare la cattura Impostazioni 14T o le schermate Miuix come HyperOS 4. Il record della
verifica è nella [raccolta Xiaomi](xiaomi-miuix/hyperos4-version-evidence.json). Non è stata
ottenuta una coppia verificata di Impostazioni HyperOS 4 su dispositivo, in chiaro/scuro.

La raccolta Apple/Pixel non contiene coppie della stessa schermata in entrambi gli aspetti;
la tinta di una copertina non dimostra la modalità scura del sistema. Pixel Quick Settings
è distinto dall'app Impostazioni. Concept e mockup di terzi non sono usati per attribuire
comportamenti alle piattaforme.

## Principi applicati subito

| Principio | Decisione nell'incremento Songlass | Fonte principale |
|---|---|---|
| Separare contenuto e comandi flottanti | Liquid Audio usa gruppi opachi, valori leggibili e separatori. Il vetro resta nei livelli già dedicati a player e navigazione. | [HIG Materials](https://developer.apple.com/design/human-interface-guidelines/materials), [Meet Liquid Glass](https://developer.apple.com/videos/play/wwdc2025/219/) |
| Conservare l'orientamento nel player | La coda mantiene il riepilogo del brano e gli stessi controlli di ascolto; aggiunge sezioni comprensibili senza una nuova schermata di navigazione. | [Coda Apple Music, iOS 26](https://support.apple.com/guide/iphone/ipha4521ef7d/26/ios/26) |
| Dare forma e peso allo stato, con colori semantici | Material Audio usa gruppi tonali con percorso numerato e controlli connessi; il pannello mantiene la palette del telefono anche nell'header. | [Material 3 Expressive](https://blog.google/products-and-platforms/platforms/android/material-3-expressive-android-wearos-launch/), [Pixel Drop](https://blog.google/products-and-platforms/devices/pixel/september-2025-pixel-drop/) |
| Usare componenti e gerarchia Miuix | `OverlayBottomSheet`, `BasicComponent`, gruppi e pulsanti nativi; intestazioni fuori dai gruppi, valori che vanno a capo, frecce soltanto per destinazioni. | [BasicComponent](https://compose-miuix-ui.github.io/miuix/components/basiccomponent), [OverlayBottomSheet](https://compose-miuix-ui.github.io/miuix/components/overlaybottomsheet), [SukiSU #988](https://github.com/SukiSU-Ultra/SukiSU-Ultra/issues/988) |
| Rendere visibili funzioni esistenti | Audio collega EQ/profili/ReplayGain/transizioni; la coda distingue aggiunte e sorgente, descrive la durata e permette di salvare una selezione stabile. | [Confronto Poweramp–Songlass](../../docs/research/poweramp-gap-analysis-2026-10-21.md) |
| Conservare spazio con testo grande | Misura dei controlli prima della pagina nella stessa passata; utility su due colonne o una quando serve, target minimi e descrizioni accessibili esplicite. | Adattamento progettuale Songlass; la resa reale resta da provare. |

Non si attribuiscono dimensioni esatte alle piattaforme ricavandole da poster. La scelta di
margini, forme e gerarchie è un adattamento al prodotto e alle primitive esistenti, non una
riproduzione dei marchi, del codice o degli asset delle app osservate.

## Perimetro della verifica

Home, libreria, navbar e mini player sono stati esaminati come contesto dei percorsi;
questa tranche modifica player, coda, pannelli Audio e ritorno dalle impostazioni. Cerca
separata Liquid, ponte, gesti e minimizzazione restano nel codice approvato. Non vengono
rivendicati nuovi confronti visivi o fluidità della copertina senza esecuzione nativa.

Il [report dell'incremento](../../docs/verification/player-discovery-2026-10-21.md) distingue
implementazione, prove automatiche e matrice visiva ancora aperta.
