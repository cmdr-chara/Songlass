# Material Glass: sistema del tema

23 ottobre 2026. Questo documento definisce la direzione corrente del tema. La [ricetta Sea Glass](material-glass.md) conserva il concept Figma storico; il concept non viene usato come prova dei componenti standard Google.

## Direzione

Tipografia, superfici, forme e feedback hanno ruoli coerenti in Home, navigazione, Impostazioni e controlli Material. I colori Android nativi sono conservati. Il vetro rimane nella navigazione; i contenuti usano superfici tonali. La bolla trascinabile richiesta dall’utente è una personalizzazione Songlass e non viene rimossa per riprodurre letteralmente la navigation bar standard.

Font, icone e implementazione restano quelli di Songlass. Nessuna libreria Material3 CMP aggiunta e nessun componente AndroidX copiato: i sorgenti ufficiali sono stati consultati fuori dal progetto, alla revisione `517b0d61080bc234d91e20cf65a275ba4b9ef848`.

## Tipografia

Google Sans Flex esistente, con pesi e tracking espliciti. I nomi del contratto condiviso sono mappati a una gerarchia Material indipendente dalle misure Liquid:

| Ruolo condiviso | Dimensione/interlinea sp | Peso |
|---|---|---|
| largeTitle | 32/40 | Semibold |
| title1 | 28/36 | Regular |
| title2 | 24/32 | Regular |
| title3 | 22/28 | Medium |
| headline | 16/24 | Semibold |
| body | 16/24 | Regular |
| callout | 16/24 | Medium |
| subheadline | 14/20 | Regular |
| footnote | 12/16 | Regular |
| caption1 | 12/16 | Medium |
| caption2 | 11/16 | Medium |

Non è una dichiarazione che ogni valore coincida con il default Google: è una mappatura intenzionale al contratto dell’app. Righe e pannelli devono crescere e andare a capo quando il testo aumenta.

## Forme

`MaterialShapes` fornisce Small 8, Medium 12, Large 16, LargeIncreased 20, ExtraLarge 28, ExtraLargeIncreased 32 dp. Le capsule restano specifiche del ruolo. Home distingue l’azione compatta dalla raccomandazione editoriale; Impostazioni usa una superficie continua per gruppo, con icone semplici e righe ad altezza naturale. Il vecchio moltiplicatore globale 1,6 è sostituito da una mappatura discreta delle richieste legacy dei componenti condivisi.

## Movimento e stati

`MaterialMotion` separa geometria, pressione ed effetti cromatici/opacità. I valori sono scelte Songlass: non sono presentati come trascrizione numerica dei token Google. Ruoli applicati a navbar, radio, switch, segmenti, trasporto, carte, gruppi di pulsanti, pulsanti icona, maniglia volume e punti del benvenuto. Fisica dello snap del carosello, risposta dell’onda del seek e apertura/chiusura del player conservano contratti dedicati.

La bolla mantiene anteprima, trascinamento, assestamento e annullamento con `SpringFollower`; usa il ruolo primario con contenuto onPrimary e una lieve elevazione. Icona e nome sono affiancati nella barra da 56 dp; oltre il 120% di scala font tornano impilati, con altezza adattiva. Una sola superficie ottica continua a catturare lo sfondo.

Il feedback Material rappresenta press/release/cancel, focus e hover; le coppie vengono seguite per identità, evitando che un rilascio vecchio dissolva una nuova pressione. Riduci movimento rende immediati i cambi geometrici dei controlli e ferma l’espansione del ripple. Il fallback solido conserva contrasto e selezione.

## Fonti primarie

- [Material 3 in Compose](https://developer.android.com/develop/ui/compose/designsystems/material3): ruoli di colore, tipo e forma.
- [Motion](https://m3.material.io/styles/motion) e [MotionScheme AndroidX](https://github.com/androidx/androidx/blob/517b0d61080bc234d91e20cf65a275ba4b9ef848/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/MotionScheme.kt): separazione fra movimento geometrico ed effetti.
- [Button groups](https://github.com/material-components/material-components-android/blob/master/docs/components/ButtonGroup.md): forma e larghezza come risposta all’interazione.
- [Interazioni](https://developer.android.com/develop/ui/compose/touch-input/user-interactions/handling-interactions) e [accessibilità](https://developer.android.com/develop/ui/compose/accessibility/api-defaults).

La ricerca estesa con fonti, snapshot e limiti resta in `/home/chara/Work/material-official-study-2026-10-23/ANALISI.md`. [Verifiche del candidato](../verification/material-system-2026-10-23.md).

## Revisione della composizione dopo il confronto

L’utente ha giudicato troppo simili le schermate del primo intervento: la sistemazione dei token resta utile come base, ma non vale come approvazione visiva. La revisione successiva modifica la composizione: Shuffle All in riga con mosaico 56 dp e azione da 48 dp; raccomandazione con cover 80 dp e titolo 18/24 sp; scorciatoie con testo 14/20 sp e raggi 12 dp; Impostazioni con gruppi continui e righe minimo 64 dp. Nessun cambiamento a dati, ordine, callback o destinazioni.

La navbar mantiene tutte e tre le destinazioni e la bolla trascinabile; cambia disposizione e contrasto della selezione. Non è una riproduzione letterale del componente Google. [Verifica della composizione](../verification/material-visible-2026-10-23.md).

## Libreria e ricerca

La revisione successiva estende la composizione a Libreria e Cerca. Le categorie privilegiano icona, conteggio e titolo, con minimo 104 dp e altezza naturale; le pile di copertine decorative sono omesse per dare spazio al testo. Un solo fissato diventa una riga con cover 64 dp; più fissati e carosello multi-browse mantengono il comportamento precedente.

Le liste Material usano un renderer autonomo anche nei gruppi: fondo neutro per i contenuti ordinari e contenitore tonale soltanto per la riga evidenziata. Questo riguarda anche i consumer esistenti in Home, dettagli raccolta e impostazioni, senza cambiare le loro azioni. Titolo e sottotitolo possono usare due righe.

La ricerca usa una superficie da 20 dp con bordo primario al focus, campo editabile di almeno 48 dp e cancellazione separata. I filtri hanno target minimo 48 dp e superficie interna compatta, testo 14 sp, stato selezionato e check. [Prove e limiti](../verification/material-library-search-2026-10-23.md).

## Fondo scuro neutro

Dopo il feedback sul blu, il canvas generale Material scuro è `#111111`; le pagine raccolta usano lo stesso ruolo. Colori dinamici di controlli/superfici tonali e palette del player restano separati e invariati. La modalità chiara conserva il fondo nativo Android. [Verifica](../verification/material-neutral-2026-10-23.md).


## Pannelli e conferme Material Expressive

I contratti ActionSheet, InfoSheet e PromptSheet hanno ora renderer Material autonomi; anche PlaybackTools usa un host Material dedicato. La palette arriva dalla radice del tema: i menu sopra una cover non ne prendono più la tinta. Il contenuto mantiene superfici opache, header fisso con titolo/copertina opzionale e controlli48dp, corpo scorrevole con insetIME/navigazione, raggio superiore28dp e larghezza massima640dp. Le azioni sono connesse tonalmente; informazioni e metadati sono testo di lettura, senza una card per ogni coppia.

Il prompt è un dialog centrato con campo outlined e azioni adattive; conferma, annullamento e nomi lunghi sono conservati. La nuova variante `PlaybackToolRow.prominent` distingue una CTA centrata da una riga che apre una destinazione. Le conferme suoneria/sveglia usano questa variante nei tre stili, con testo ridotto a effetto, copia e permesso. File originali, consenso e callback non cambiano.

I componenti sono implementazioni Songlass sulle Foundation esistenti nello spirito M3 Expressive, senza nuova libreria Material3CMP o codice Google copiato. Testate album e gli altri consumer legacy ancora ereditati non sono stati rifatti in questo incremento. [Verifiche e limiti](../verification/material-panels-2026-10-23.md).
