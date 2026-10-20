# Navbar SukiSU: lettura dei componenti e ricostruzione Songlass

Data: 2026-10-19. Richiesta: leggere come SukiSU realizza effettivamente la barra, analizzare
con cura e ricrearne il comportamento senza copiarne il codice. Questa analisi supera la
prima ricostruzione fatta soprattutto dal video.

## Sorgente esaminata

Revisione fissata: `fcbfef9b7212e8f2f4ec3961c4b683a3a850642c` del repository ufficiale.
Percorso base: `manager/app/src/main/java/com/sukisu/ultra/ui/component/`.

| File letto interamente | Responsabilità osservata |
|---|---|
| `bottombar/BottomBar.kt` | Stato di navigazione/pager, scelta dello stile, badge e rail |
| `bottombar/BottomBarMiuix.kt` | Modalità standard/flottante, insets, destinazioni e label |
| `FloatingBottomBar.kt` | Scene/lente, pressione, deformazioni, luce, disposizione e semantica |
| `liquid/CombinedBackdrop.kt` | Composizione ordinata di sfondo e scena dei tab |
| `liquid/Lens.kt` | Rifrazione del rettangolo arrotondato e dispersione cromatica |
| `liquid/Vibrancy.kt` | Regolazione cromatica del materiale |
| `liquid/InnerShadow.kt` | Profondità interna alla lente premuta |
| `miuix/animation/DampedDragAnimation.kt` | Inseguimento, velocità, pressione, scale separate, rilascio |
| `miuix/animation/InteractiveHighlight.kt` | Luce locale che reagisce al contatto |
| `miuix/modifier/InspectDragGestures.kt` | Pressione immediata, trasferimento del dito, fine/annullamento |

[Componente principale](https://github.com/SukiSU-Ultra/SukiSU-Ultra/blob/fcbfef9b7212e8f2f4ec3961c4b683a3a850642c/manager/app/src/main/java/com/sukisu/ultra/ui/component/FloatingBottomBar.kt),
[collegamento Miuix](https://github.com/SukiSU-Ultra/SukiSU-Ultra/blob/fcbfef9b7212e8f2f4ec3961c4b683a3a850642c/manager/app/src/main/java/com/sukisu/ultra/ui/component/bottombar/BottomBarMiuix.kt).

Le copie di studio sono fuori da Songlass, in
`/home/chara/Work/songlass-identity-miuix-2026-10-19/reference/sukisu-components/`.
Nessun file, helper, shader o asset dell’app è stato trasferito nel progetto. Si riusano solo
le API pubbliche delle librerie Miuix già autorizzate e quelle Compose già dipendenti.

## Come funziona

La differenza fondamentale rispetto alla prima versione Songlass è la **scena della lente**.
Non basta disegnare una pillola traslucida sotto icona e testo. SukiSU disegna i tab normali,
prepara separatamente una versione con colore di accento e la rende campionabile. La lente
combina lo sfondo e quella scena: colore, ingrandimento e rifrazione si applicano quindi anche
ai simboli che attraversa, senza cambiare di colpo un tab intero quando si supera una soglia.
La copia usata per il disegno non duplica gli elementi accessibili.

La capsula resta compatta, con una spaziatura esterna e una lente interna alta quasi quanto
la barra. La pressione viene rilevata subito. Il contatto avvia il movimento verso il tab sotto
il dito; il trascinamento aggiorna il bersaglio e la destinazione viene confermata al rilascio.
L’annullamento riporta alla scelta corrente. Il rilascio della forma viene ritardato finché
lo spostamento non è abbastanza vicino alla destinazione: questo evita che la bolla si chiuda
mentre è ancora in viaggio.

Posizione, velocità, pressione, larghezza e altezza hanno ruoli distinti. Le due scale usano
molle separate, la velocità altera le proporzioni e la capsula ha un piccolo cedimento laterale.
La luce ha sia una componente locale al contatto sia un bordo speculare influenzato dalla
gravità; piccole oscillazioni del sensore vengono quantizzate. Il materiale della capsula e
quello della lente hanno ottiche diverse: la lente premuta è più chiara, profonda e dispersiva.

## Ricostruzione originale in Songlass

| Prima versione Songlass | Versione dopo la lettura |
|---|---|
| Rifrazione del solo sfondo; icone sopra la lente | Scena composta con una copia colorata e ingrandita dei tab dentro la lente |
| Pressione completa solo dopo la soglia drag | Anteprima e sollevamento fin dal pointer-down |
| Impulso temporizzato breve al cambio tab | Pressione mantenuta fino all’assestamento della posizione |
| Proporzioni dipendenti da un unico progresso | Molle separate per larghezza/altezza, più deformazione dalla velocità |
| Capsula ferma | Cedimento laterale elastico e piccola espansione della capsula |
| Bordo statico | Luce locale al contatto e riflessi orientati dalla gravità con API Miuix |
| Bolla molto opaca e sfocata | Lente sulla scena composta, dispersione di bordo e ombra interna Compose |

Implementazione isolata nei file `theme-miuix/.../MiuixNavigation{,Motion,Scene,Glass}.kt`.
Il motore usa un solo inseguimento della destinazione con `snapshotFlow`/`collectLatest`, la
velocità dell’Animatable e stati separati della forma; non introduce coroutine per ogni evento.
La composizione usa il contratto pubblico Backdrop. Il campo di distanza e il campionamento
RGB sono dello shader originale Songlass, esteso per i due materiali; non è lo shader letto
nel repository di riferimento. L’ombra interna usa l’API standard Compose, non l’helper SukiSU.

## Adattamenti intenzionali

- Tre destinazioni musicali e icone originali Songlass. Nessun badge o contenuto del gestore root.
- Tinta della capsula più stabile del riferimento: qui la barra passa sopra copertine anche
  molto chiare o scure, mentre le pagine mostrate da SukiSU sono principalmente superfici neutre.
- Navigazione applicativa esistente: non si introduce un pager delle pagine perché SukiSU lo usa.
- Secondo tocco su Cerca conserva il callback Songlass; il gestore di riferimento evita cambi
  ridondanti di pagina, ma qui una riattivazione può servire per focus e tastiera.
- RTL, font grandi e semantica Tab conservati. Le copie grafiche non sono interattive/accessibili.
- Riduci movimento spegne deformazioni/inseguimento animato. Riduci trasparenza evita catture,
  shader e sensori, mantenendo una selezione opaca con testo colorato ritagliato nella pillola.
- Sensori solo nel percorso vetro attivo e con movimento consentito. L’API Miuix fornisce luce
  statica sulle piattaforme senza supporto sensore, compreso l’attuale backend iOS della libreria.
- Nessun cambiamento a Liquid/Material, al mini player o all’audio.

I valori numerici delle molle, delle ottiche e delle luci sono scelti per questa implementazione;
non si dichiara equivalenza dei parametri interni. Compilazione e shader vengono controllati;
confronto visivo e prove dei gesti restano rimandati dall’utente. Nessuna promessa di identità
pixel per pixel prima di quel confronto.
