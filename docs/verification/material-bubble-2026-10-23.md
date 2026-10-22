# Bolla Material — 23 ottobre 2026

Richiesta: riportare una bolla nella navbar Material dopo il rework del 22 ottobre. Il primo prototipo tonale piatto non è stato considerato una bolla dall’utente: il candidato finale aggiunge volume e sollevamento, senza imitare la rifrazione Apple.

- Una sola bolla contiene icona e label. Forma a capsula, tinta secondaria del telefono, lieve gradiente tonale, bordo e ombra; durante la pressione sale e si espande, con deformazione contenuta dalla velocità.
- Barra adattiva 304×64 dp conservata. La bolla è un adattamento Songlass, non l’indicatore standard M3 dietro la sola icona. La prima iterazione del [rework](material-navigation-rework-2026-10-22.md) resta documentata come tale.
- Anteprima al tocco e trascinamento tra le tre destinazioni; conferma al rilascio. Un solo `SpringFollower` legge un bersaglio mobile: nessun riavvio di `animateTo` a ogni evento. Coordinate logiche per RTL; annullamento ripristina la scelta corrente e un movimento verticale non avvia il drag.
- Tap, attivazione ripetuta di Cerca, tastiera e ruolo Tab restano gestiti da Foundation. Non ci sono copie dei tab né ulteriori livelli di blur. Riduci movimento elimina il sollevamento e l’inseguimento animato, Riduci trasparenza mantiene il pannello solido.
- Anche il ripple è ritagliato a capsula: il rettangolo che sporgeva dietro la bolla premuta è stato corretto dopo il confronto.

Gate Android offline passato: core + design system host test, assembleDebug e lintDebug. APK installato con `install -r` nell’emulatore, avviato e controllato in chiaro/scuro; osservati pressione, drag verso Libreria, rilascio e attivazione di Cerca. Preferenze ripristinate. iOS non ricompilato né eseguito per questo incremento; RTL e TalkBack non certificati. Prestazioni release sul telefono ancora da misurare. Nessuna dipendenza aggiunta, codice o asset SukiSU copiato, né push.

Artefatti in `/home/chara/Work/songlass-liquid-polish-2026-10-22/`: `material-bubble-raised-comparison.png`, `material-bubble-raised-light.png`, `material-bubble-raised-held.png`, `material-bubble-raised-drag.png`, `material-bubble-raised-dark.png`, `material-bubble-gate.log`. Le immagini del trascinamento sono fotogrammi, non una misura della fluidità. Nessuna approvazione visiva attribuita all’utente.
