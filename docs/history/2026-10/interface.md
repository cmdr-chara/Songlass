# Interfaccia e accessibilità

Estratti storici di ottobre 2026, revisione `71268b7`. [Indice e differenze rispetto a main](README.md).

## Aspetto: dimensione del testo e sfocatura dello sfondo — 27 ottobre 2026

### Valori, chiavi e default

| Preferenza | Chiave | Valori offerti | Default | Semantica |
|---|---|---|---|---|
| `AppPreferences.textScale` (Float) | `settings.text_scale` | 0.85 · 1.0 · 1.15 · 1.3 · 1.5 | **1.0** | moltiplicatore della scala tipografica (sp), non dei dp |
| `AppPreferences.blurIntensity` | `settings.blur_intensity` | `off` · `low` · `default` · `high` | **default** | moltiplicatore dei raggi di blur esistenti nei tre temi |

- Entrambe rientrano in `SettingsArea.Appearance`: «Ripristina predefiniti» rimuove le due chiavi e
  riporta i valori di default, senza toccare le altre pagine.
- Le chiavi iniziano con `settings.` e quindi viaggiano già nel backup `.songlass` v1 come le altre
  preferenze; non serve alcuna modifica al formato.
- Compatibilità: un archivio esistente non contiene le chiavi → default, nessuna scrittura durante
  la lettura. Un valore sconosciuto o malformato (`0.9`, `huge`, `NaN`, `ultra`) ricade sul default
  **senza riscrivere** il dato su disco; i decimali scritti da build precedenti (`1.15`) sono
  accettati con tolleranza 0,001.
- I setter ignorano il valore se coincide con quello corrente, come le altre preferenze: impostare
  il default non crea chiavi.

### Scala del testo

Il punto unico di applicazione è `shared/.../App.kt`, alla radice del grafo Compose:

```
val density = LocalDensity.current
val fontScale = AppFontScale.resolve(density.fontScale, preferences.textScale)
CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) { AppContent(...) }
```

- Si sostituisce **solo** `fontScale`, mai `density`: ogni dp (padding, target 44/48 dp, altezze
  delle barre, seek bar) mantiene la dimensione fisica; cambiano solo i testi in sp.
- `AppFontScale.resolve(sistema, preferenza) = clamp(sistema × preferenza, 0.85, 2.0)`.
  - Il prodotto è voluto: chi ha già ingrandito il testo a livello di sistema ritrova lo stesso testo
    più grande scegliendo «Grande» nell'app, senza raddoppi silenziosi.
  - Il massimo 2.0 è il limite che il testo di sistema raggiunge già oggi: oltre, l'imbottitura fissa
    dei controlli e il chrome delle barre non regge più. Il minimo 0.85 evita testo più piccolo di
    quanto il sistema stesso permetta (0.85 × 0.85 darebbe 0.72).
  - Valori non finiti o non positivi (NaN, infinito, 0, negativi) ricadono su 1 per il fattore
    corrispondente, quindi la preferenza da sola non può svuotare la densità.
- La logica sta in `core` (`AppFontScale`), con test; i composable non contengono calcoli.
- Poiché il provider è alla radice, la scala vale anche per benvenuto, sheet, picker, menu e
  dialoghi, non solo per le schermate.
- I componenti che già si adattano al testo grande continuano a leggere `LocalDensity.fontScale`
  (ora combinato): righe valore/etichetta impilate (`LiquidSettingsValueChoice`), opzioni
  segmentate → righe radio (`SettingsOptions`), azioni Salva/Annulla impilate
  (`CrossfadeDurationEditor`), mini player non minimizzato quando le linee scalate non entrano.
  I testi oltre 1.3 continuano quindi a prendere i rami a colonna già verificati a 150%.

### Sfocatura dello sfondo

`BlurIntensity` (core) viene mappata alla radice in `BlurStrength` (designsystem, stesso schema di
`ArtworkStyle` → `ArtworkPresentation`) e fornita con `LocalBlurStrength`. I tre temi leggono il
CompositionLocal nei loro unici punti ottici; il fattore `radiusScale` è `off = 0`, `low = 0.5`,
`default = 1`, `high = 1.5` e moltiplica **solo** i raggi di blur, non tinte, rifrazione, white point
o luce.

| Tema | Superficie | Raggio di riferimento | Low | High |
|---|---|---|---|---|
| Liquid | barra di navigazione (capsula) | 24 dp | 12 dp | 36 dp |
| Liquid | altre superfici di navigazione (mini player) | 16 dp | 8 dp | 24 dp |
| Liquid | lente della barra | 12 dp | 6 dp | 18 dp |
| Material | barra di navigazione | 22 dp | 11 dp | 33 dp |
| Material | altre superfici di navigazione | 36 dp | 18 dp | 54 dp |
| Miuix | pannello di navigazione | 16 dp | 8 dp | 24 dp |
| Miuix | superficie normale / selezionata | 24 dp / 12 dp | 12 / 6 dp | 36 / 18 dp |

- **Default = 1.0**: stessi raggi, stesse ricette, nessuna regressione visiva. Lo è per costruzione,
  perché `scale()` moltiplica per 1 e il resto della ricetta non cambia; il fattore entra solo nelle
  chiavi di `remember` dello stile ottico.
- **Off** non è un blur a raggio zero: un vetro trasparente con contenuto nitido sotto è illeggibile
  e la rifrazione lascerebbe strisce di testo. Off usa la stessa resa piena e leggibile di «Riduci
  trasparenza» (Liquid: `secondaryBackground`; Material: `containerHigh`/`seaDecor`; Miuix: superficie
  nativa piena). In più non viene allocato nessuno strato: lo scaffold Liquid non crea lo
  `HazeState` (`hazeSource`) e `MiuixLayer` non crea il `rememberLayerBackdrop`, quindi non si paga
  né cattura né blur.
- **Riduci trasparenza resta prioritario e invariato**: se è attivo (preferenza o impostazione di
  sistema) i temi usano la superficie piena, indipendentemente dall'intensità.
- **Nessuna animazione dei coefficienti**: l'intensità è letta una volta nel punto ottico e
  applicata subito; non esistono `animate*AsState` né transizioni sui raggi. Cambiare valore
  ricompone la superficie con il nuovo raggio, come il cambio stile.
- **Nessun annidamento**: ogni superficie mantiene il suo unico strato ottico attuale; la modifica
  non introduce nuovi `hazeGlass`, `drawBackdrop` o passaggi di blur. I raggi sono applicati a
  quantità già esistenti nella stessa catena.

### Interfaccia

Nella pagina Aspetto, dopo le icone app e prima di Accessibilità, nuova sezione **Testo e sfondo**:

- riga «Dimensione del testo» con il valore corrente («Predefinito · 100%», «Grande · 115%», …) e
  picker delle cinque opzioni;
- riga «Sfocatura dello sfondo» con il valore corrente («Nessuna», «Bassa», «Predefinita», «Alta») e
  picker delle quattro opzioni;
- due note esplicative: la scala si somma a quella di sistema (fino al doppio), e con «Riduci
  trasparenza» le barre restano piene.

Si usano le primitive già esistenti di `GlassLook` (`SettingsValueChoice`, `SettingsFormGroup`,
`SettingsSection`, `SettingsHint`): nessun `if (stile == …)` e nessun renderer nuovo, quindi Liquid
mostra le sue righe con separatori e picker nativo, Material e Miuix i loro controlli nativi.
Target e semantica vengono dalle primitive (≥ 52 dp in Liquid, righe native negli altri), con
titolo e valore annunciati e il picker annullabile. Le due voci sono ricercabili in IT/EN
(`SettingsTarget.TextScale`, `SettingsTarget.BlurIntensity`) con percorso «Aspetto › Testo e
sfondo» e valore corrente nei risultati.

### Limiti dichiarati

- I valori Low/High non hanno ancora una revisione visiva dell'utente né una prova nativa: la QA
  del dispositivo è del Lead. Low/High cambiano solo il raggio, ma un raggio maggiore ha un costo
  GPU maggiore; il caso «Off» è il più leggero.
- Il clamp a 2.0 si nota solo con una scala di sistema fuori dall'intervallo standard (sotto 0.85 o
  sopra 2.0), non raggiungibile dalle impostazioni Android normali.
- Su Miuix il blur interno dell'highlight (2.4 dp, luce del bordo) non è uno sfondo sfocato e resta
  invariato; il vetro Material fuori dalla navigazione era già assente e resta tale.

## Aspetto Liquid e Miuix — 23 ottobre 2026

### Obiettivo

Estendere la semplificazione di Aspetto approvata come direzione per Material agli altri due stili: quattro preferenze, valori attuali leggibili, alternative al tocco, nessuna anteprima stilizzata. Più personalità senza dilatare gli spazi o aggiungere sezioni. Material conserva la composizione e il feedback corretto del precedente incremento.

### Liquid

Gruppo neutro continuo con angoli14 dp, icone28 dp, righe min56 dp, separatori sottili e valori a destra; selezione con spunta nel picker testuale. Il colore di accento segnala lo stile attivo, senza una grande superficie primaria. Feedback di pressione contenuto alla riga, nessun nuovo livello ottico.

### Miuix

Superficie continua con angoli22 dp, icone28 dp, righe min60 dp e controlli nativi Miuix: BasicComponent, Card, RadioButton e overlay. Valori a destra e accento misurato sullo stile corrente, geometria e spaziatura proprie di HyperOS. Nessuna implementazione Material travestita.

### Integrazione e adattamento

I lazy item, i mark e gli anchor della ricerca rimangono sulle stesse preferenze. Un flag di fine gruppo permette a Copertina di chiudere la superficie sulle piattaforme senza cambio icona. A testo grande o larghezza ridotta i valori vanno sotto il titolo, con altezza naturale. Back e Annulla chiudono il picker; una selezione invoca la callback prima della chiusura. Le note su copertina e icona sono nei rispettivi picker.

Le miniature restano disponibili al benvenuto, che ha un’altra funzione; non sono composte nella pagina Aspetto. Nessuna nuova dipendenza, asset o codice esterno. Prove native e limiti.

## Liquid e Miuix: composizione dei contenuti

### Liquid

Continua la direzione Cassette/Amperfy: contenuti senza vetro aggiuntivo, metadati esterni alle copertine, righe e separatori sobri. Shuffle All è un comando compatto con mosaico 56 dp su superficie neutra. Una sola raccomandazione occupa una riga editoriale con cover 88 dp e testo; più raccomandazioni conservano il carosello con cover e metadati esterni.

Un unico fissato usa una riga con cover 64 dp, titolo/sottotitolo e chevron. La variante richiede esplicitamente `ShelfStyle.Pins`; gli altri scaffali e i comandi playlist mantengono la propria composizione.

Campo di ricerca con altezza minima 44 dp, crescita dall’interlinea del testo, focus discreto e clear 44 dp. Scopes neutri con accento sul testo selezionato e target minimo 44 dp. Titolo/sottotitolo delle liste hanno una piccola separazione; il colore secondario è un ruolo del tema. Player, Cerca separata, ponte e renderer della navbar Liquid restano invariati.

### Miuix

Si mantengono `Card`, `InputField` e `TabRowWithContour` della dipendenza esistente, oltre alla tipografia derivata da `MiuixTheme`. Home usa ruoli nativi più leggibili, mosaico azione 48 dp, icona semplice e raccomandazioni con cover 88 dp inset. Le scorciatoie usano il ruolo subheadline nativo al posto della riduzione custom a 13 sp.

Categorie Libreria con schede native compatte minimo 112 dp, icona, titolo e conteggio; le grandi copertine decorative non occupano più il corpo di ciascuna categoria. Singolo fissato come card orizzontale con cover 56 dp, testo e chevron. Le collezioni degli altri scaffali mantengono il comportamento esistente. I comandi `isAction` per creare/importare playlist diventano pulsanti nativi compatti in una riga separata sotto le copertine, invece di sembrare cover vuote. Una playlist con icona resta una collezione: non si deduce un comando dalla sola icona.

Filtri ancora nativi, con raggio 14 dp e spaziatura 4 dp. Conservati label misurate, scorrimento e target da 48 dp. Il componente 0.9.4 usa un’unica larghezza per tutti i tab: la misura della label più lunga resta per non troncare traduzioni e testo grande. Non viene introdotto un sostituto custom. `InputField`, expanded/query e comportamento IME restano invariati.

## Material Glass: sistema del tema

### Direzione

Tipografia, superfici, forme e feedback hanno ruoli coerenti in Home, navigazione, Impostazioni e controlli Material. I colori Android nativi sono conservati. Il vetro rimane nella navigazione; i contenuti usano superfici tonali. La bolla trascinabile richiesta dall’utente è una personalizzazione Songlass e non viene rimossa per riprodurre letteralmente la navigation bar standard.

Font, icone e implementazione restano quelli di Songlass. Nessuna libreria Material3 CMP aggiunta e nessun componente AndroidX copiato: i sorgenti ufficiali sono stati consultati fuori dal progetto, alla revisione `517b0d61080bc234d91e20cf65a275ba4b9ef848`.

### Tipografia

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

### Forme

`MaterialShapes` fornisce Small 8, Medium 12, Large 16, LargeIncreased 20, ExtraLarge 28, ExtraLargeIncreased 32 dp. Le capsule restano specifiche del ruolo. Home distingue l’azione compatta dalla raccomandazione editoriale; Impostazioni usa una superficie continua per gruppo, con icone semplici e righe ad altezza naturale. Il vecchio moltiplicatore globale 1,6 è sostituito da una mappatura discreta delle richieste legacy dei componenti condivisi.

### Movimento e stati

`MaterialMotion` separa geometria, pressione ed effetti cromatici/opacità. I valori sono scelte Songlass: non sono presentati come trascrizione numerica dei token Google. Ruoli applicati a navbar, radio, switch, segmenti, trasporto, carte, gruppi di pulsanti, pulsanti icona, maniglia volume e punti del benvenuto. Fisica dello snap del carosello, risposta dell’onda del seek e apertura/chiusura del player conservano contratti dedicati.

La bolla mantiene anteprima, trascinamento, assestamento e annullamento con `SpringFollower`; usa il ruolo primario con contenuto onPrimary e una lieve elevazione. Icona e nome sono affiancati nella barra da 56 dp; oltre il 120% di scala font tornano impilati, con altezza adattiva. Una sola superficie ottica continua a catturare lo sfondo.

Il feedback Material rappresenta press/release/cancel, focus e hover; le coppie vengono seguite per identità, evitando che un rilascio vecchio dissolva una nuova pressione. Riduci movimento rende immediati i cambi geometrici dei controlli e ferma l’espansione del ripple. Il fallback solido conserva contrasto e selezione.

### Libreria e ricerca

La revisione successiva estende la composizione a Libreria e Cerca. Le categorie privilegiano icona, conteggio e titolo, con minimo 104 dp e altezza naturale; le pile di copertine decorative sono omesse per dare spazio al testo. Un solo fissato diventa una riga con cover 64 dp; più fissati e carosello multi-browse mantengono il comportamento precedente.

Le liste Material usano un renderer autonomo anche nei gruppi: fondo neutro per i contenuti ordinari e contenitore tonale soltanto per la riga evidenziata. Questo riguarda anche i consumer esistenti in Home, dettagli raccolta e impostazioni, senza cambiare le loro azioni. Titolo e sottotitolo possono usare due righe.

La ricerca usa una superficie da 20 dp con bordo primario al focus, campo editabile di almeno 48 dp e cancellazione separata. I filtri hanno target minimo 48 dp e superficie interna compatta, testo 14 sp, stato selezionato e check. Prove e limiti.

### Fondo scuro neutro

Dopo il feedback sul blu, il canvas generale Material scuro è `#111111`; le pagine raccolta usano lo stesso ruolo. Colori dinamici di controlli/superfici tonali e palette del player restano separati e invariati. La modalità chiara conserva il fondo nativo Android. Verifica.

### Pannelli e conferme Material Expressive

I contratti ActionSheet, InfoSheet e PromptSheet hanno ora renderer Material autonomi; anche PlaybackTools usa un host Material dedicato. La palette arriva dalla radice del tema: i menu sopra una cover non ne prendono più la tinta. Il contenuto mantiene superfici opache, header fisso con titolo/copertina opzionale e controlli48dp, corpo scorrevole con insetIME/navigazione, raggio superiore28dp e larghezza massima640dp. Le azioni sono connesse tonalmente; informazioni e metadati sono testo di lettura, senza una card per ogni coppia.

Il prompt è un dialog centrato con campo outlined e azioni adattive; conferma, annullamento e nomi lunghi sono conservati. La nuova variante `PlaybackToolRow.prominent` distingue una CTA centrata da una riga che apre una destinazione. Le conferme suoneria/sveglia usano questa variante nei tre stili, con testo ridotto a effetto, copia e permesso. File originali, consenso e callback non cambiano.

I componenti sono implementazioni Songlass sulle Foundation esistenti nello spirito M3 Expressive, senza nuova libreria Material3CMP o codice Google copiato. Testate album e gli altri consumer legacy ancora ereditati non sono stati rifatti in questo incremento. Verifiche e limiti.

## Impostazioni Miuix: direzione HyperOS

### Contratto dell’interfaccia

- Solo l’indice Impostazioni adotta titolo espanso 32 sp normale, gruppi arrotondati, badge colorati e margini laterali di 12 dp. Quando il primo elemento esce dalla vista compare il titolo compatto centrato a 20 sp.
- Le righe native hanno altezza minima 58 dp, testo 17 sp, valori selezionati e chevron. I riepiloghi descrittivi generici sono omessi; i valori effettivi restano visibili e vanno sotto il titolo con testo grande o spazio stretto. Le intestazioni di gruppo conservano la semantica di heading, senza didascalie visive.
- Le sottopagine conservano l’header compatto con ritorno. Liquid e Material mantengono i propri componenti e margini.
- `SettingsRootChrome(enabled, title, listState, content)` mantiene stabili contenitore e provider anche quando si entra nella ricerca. `enabled` cambia lo stile, non ricrea il campo al primo carattere. I getter dei CompositionLocal sono letti senza condizioni.
- La ricerca conserva almeno 52 dp: `InputField` Miuix 0.9.4 richiede internamente 45 dp e il pulsante Cancella richiede 48 dp. Non si forza un’altezza di 44 dp né si riduce l’area di tocco per imitare il riferimento.

### Densità e flussi condivisi

Le spiegazioni ripetitive EN/IT sono state abbreviate o rimosse da statistiche, libreria e impostazioni audio/cuffie. Restano valori, unità, limiti, errori, permessi e avvisi di ripristino. Le vecchie chiavi statistiche non più mostrate restano nelle risorse; nessuna stringa viene svuotata per nasconderla.

In Statistiche, Mostra tutto/Mostra meno sono righe a larghezza piena. La riga della regola di conteggio mostra il valore attivo e apre `SettingsTarget.PlayCountRule`, senza cambiare la regola al tocco.

Backup mantiene la propria route come proprietaria di stato, coroutine e launcher dei documenti. Solo lo stato iniziale sicuro presenta due azioni native sopra le vere Impostazioni inattive, escluse dalla semantica accessibile. Esportazione e apertura documento riusano i callback della pagina completa e non lasciano la route.

Il pannello richiede libreria pronta, entrambi i launcher disponibili, nessun lavoro, avviso, omissione di testi, documento, anteprima o conferma. Lavoro, errori, risultati, anteprime e conferma restano nella pagina completa. Back è assorbito durante il lavoro; il ripristino richiede sempre la conferma esistente. Il passaggio alla pagina completa mentre si apre SAF è previsto.

I sei profili normali sono stati acquisiti e rivisti; i difetti osservati non sono trasformati in PASS dal solo intervento sul codice. Liquid e Material usano ora un host finestra modale sopra navigazione e miniplayer: stato di transizione e scroll restano nei proprietari, Back annidato e focus sono conservati. Android disabilita dim e animazione finestra aggiuntivi, mantenendo scrim e motion Compose; Miuix conserva il proprio overlay nativo.

Ricatture dei pannelli e dei contrasti registrate nella nota di verifica; la copertura estesa font 150% e Square resta parziale. La qualità di player, artwork, blur e shader non viene ridotta per migliorare densità o prestazioni. Nessuna nuova dipendenza.

## Ricerca nelle impostazioni — 20 ottobre 2026

### Copertura

| Area | Destinazioni ricercabili | Valore mostrato |
|---|---|---|
| Aspetto | Stile interfaccia, aspetto chiaro/scuro/sistema, stile copertina | Scelta attuale |
| Riproduzione | Ripresa al ricollegamento, ReplayGain, crossfade, durata crossfade personalizzata | Attivo/disattivo, modalità o ms esatti |
| Testi | AMLL | Attivo/disattivo; risultato escluso se non supportato |
| Accessibilità | Riduci movimento, Riduci trasparenza | Preferenza effettiva, indicando l’imposizione del sistema |
| Equalizzatore | EQ, preset, profili per uscita, correzione cuffie | Attivazione, preset, richiamo automatico, profilo |
| Libreria | Durata minima, cartelle escluse | Soglia e numero di cartelle |
| Pagine | Personalizza Home, backup, informazioni | Percorso, senza valore inventato |

Sono 19 bersagli stabili. Titoli e percorsi visualizzati seguono la lingua della UI, mentre
i sinonimi italiani e inglesi rimangono ricercabili in entrambe le lingue. La normalizzazione
gestisce maiuscole, accenti latini anche decomposti, spazi e punteggiatura. Tutte le parole
della ricerca devono corrispondere; titoli esatti precedono prefissi, sinonimi e percorsi.
Le unità brevi come `ms` non corrispondono a lettere casuali all’interno di altre parole.

| Query della roadmap | Destinazione principale |
|---|---|
| `ms` | Editor della durata personalizzata |
| `crossfade` | Scelte di crossfade; anche la durata personalizzata è rintracciabile |
| `cuffie` | Correzione cuffie, con ripresa al ricollegamento e profili per uscita tra gli altri risultati |
| `testi` | AMLL, quando disponibile |
| `normalizzazione` | ReplayGain |

### Navigazione e modifica dei valori

- Il campo è nella pagina principale delle impostazioni. Una ricerca vuota conserva le categorie;
  una ricerca senza corrispondenze mostra un messaggio e un suggerimento espliciti.
- Il risultato apre la pagina proprietaria, compone l’elemento lazy e rivela il controllo preciso,
  anche quando è annidato in un gruppo. L’evidenziazione dura 2,5 secondi e aggiunge un’indicazione
  semantica localizzata senza attivare il controllo o spostare il focus della tastiera.
- Le misure del bersaglio includono la parte fuori schermo, evitando errori dovuti al clipping.
  Un controllo più alto della finestra viene allineato all’inizio. Riduci movimento elimina
  l’animazione dello scorrimento di rivelazione.
- Indietro conserva query e posizione dei risultati, sia nelle sottopagine interne sia tornando
  da EQ, libreria, Home, backup e informazioni. Le etichette di ritorno indicano i risultati.
- Una richiesta interrotta da Indietro viene eliminata quando si torna dalla pagina esterna;
  anche una nuova query invalida il vecchio bersaglio. Non viene riprodotto uno scorrimento obsoleto
  entrando successivamente nella stessa pagina dalla navigazione ordinaria.
- I valori sono letti dallo stato corrente, non da una copia nell’indice. Cercare/aprire un risultato
  non modifica preferenze, non avvia audio, non importa/esporta file e non scarica profili AutoEQ.
- L’editor crossfade preesistente conserva il proprio draft e il salvataggio esplicito. Se aperto
  dal risultato `ms`, Salva/Indietro riportano ai risultati; il normale percorso da Riproduzione
  continua a tornare a Riproduzione. Non cambiano validazione, limiti o motore audio.
- Query e posizione sono stato di navigazione della sessione, non nuove preferenze persistenti.

## Mini player, widget e focus — audit UI del 21 ottobre 2026

### Mini player e testo di sistema

I mini player imponevano altezze esatte: Liquid 56 dp, Material 64 dp e Miuix 68 dp. Due righe
di titolo/artista a dimensione di sistema elevata potevano superare quello spazio, senza che
la superficie crescesse. Le tre primitive usano ora quelle misure come **minimo**, con padding
verticale esplicito: cover e controlli mantengono le dimensioni ordinarie, mentre il testo può
far crescere il contenitore. Il frame di partenza della transizione e il padding dello scaffold
seguono la dimensione effettivamente misurata.

Liquid evita inoltre la variante minimizzata fra i due controlli circolari quando le altezze
di riga scalate più il padding non rientrano nei 56 dp. Usa la conversione della densità Compose,
non la moltiplicazione manuale per fontScale. La regola resta nella primitiva del tema;
nessuna condizione sul tema è stata sparsa nelle schermate. Riduci movimento conserva il
comportamento già previsto e la qualità dei materiali non è stata abbassata.

### Widget: dimensioni disponibili e controlli

Prima, tutti e tre i widget proponevano il layout largo a partire da **220 × 100 dp**.
Già i vincoli XML fissi richiedevano larghezze di 262 dp per Liquid e 292 dp per Material;
cover più padding richiedevano rispettivamente almeno 112 e 120 dp di altezza. Il launcher
poteva quindi selezionare una variante che non entrava nello spazio dichiarato. Miuix aveva
un'altra geometria, ma riceveva lo stesso cutoff. Questo è un confronto dei vincoli sorgente,
non una misura su launcher.

`WidgetLayoutSizing` misura gli XML Android reali, prima per la larghezza minima dei controlli,
poi a quella larghezza con le etichette effettive per l'altezza. La larghezza non cresce con un
titolo lungo: il testo usa l'ellissi già prevista. I TextView applicano anche il font scaling
non lineare di Android e gli eventuali glifi di fallback. Le misure sono su Main, memorizzate
per l'ultima coppia di etichette di ogni stile/configurazione; niente misura o allocazione su
ogni tick della riproduzione. La cache contiene al massimo tre misure larghe e una compatta.

I target play/previous/next dei sei XML ora sono almeno **48 × 48 dp**; le forme, le superfici
e i colori distinti restano propri di ogni stile. Material mantiene il play largo 64 dp nella
variante larga e il pill da 56 dp in quella piccola. L'initialLayout usa la variante compatta,
così il primo aggiornamento non parte da un layout largo incompatibile con un widget piccolo.

Nel Liquid compatto il play si trova nell'angolo superiore; il titolo occupa in basso una
larghezza di 86 dp su una tile di 110 dp. Prima della correzione del target era 46 dp; una
prima variante da 48 dp lasciava soltanto 30 dp ed è stata corretta prima dell'integrazione.
Si mantengono due righe se entrano sotto il play con almeno 4 dp di separazione; altrimenti
una riga con ellissi conserva il font richiesto dal sistema. L'altezza dello scrim segue il
titolo misurato. La descrizione accessibile della radice mantiene titolo e artista completi.
Non è stato ridotto automaticamente il font per far entrare i controlli.

Riferimenti tecnici primari consultati:

- [Layout responsive degli app widget](https://developer.android.com/develop/ui/views/appwidgets/layouts).
- [Font scaling non lineare Android 14](https://developer.android.com/about/versions/14/features#non-linear-font-scaling).

### Focus nei segnalibri

L'effetto di focus dipendeva soltanto da un contatore di attenzione. Annullare o salvare
l'editor mentre attendeva scroll/frame poteva lasciare il job attivo dopo la rimozione del
campo. Ora l'effetto dipende anche da editor, errore e presenza della selezione, e ricontrolla
lo stato prima di chiedere focus. La review successiva ha incluso anche la destinazione attiva:
lo scroll e il focus leggono di nuovo route, scheda, player e overlay, perché una schermata uscente
può rimanere composta durante la transizione. Non cambia il testo delle bozze né il comportamento dei marker.
La correzione della ricerca musicale è documentata separatamente in `search-focus-2026-10-21.md`.

### Home personalizzata e artisti secondari

La Home mostrava il recupero solo quando tutte le sezioni erano nascoste. Scegliere soltanto
«In questo giorno», in una giornata senza anniversari o ricordi, lasciava una pagina con
solo titolo e footer. Lo stato vuoto ora considera i contenuti effettivi delle sezioni visibili,
spiega la situazione e conserva il pulsante Personalizza. Non modifica le preferenze dell'utente
né aggiunge sezioni automaticamente; usa i componenti comuni e un messaggio IT/EN distinto.

Dal menu della traccia nel player, il comando verso un artista secondario apriva la route senza
chiudere Now Playing. Il dettaglio restava coperto e il comando sembrava inattivo. Artista
principale e crediti aggiuntivi ora passano dallo stesso helper, che chiude il player e apre il
dettaglio nella scheda corrente. L'elenco artisti e i dati musicali non vengono cambiati.

## Superficie ottica unificata Liquid — 22 ottobre 2026

### Rendering e risorse

- Factory stateless e renderer di proprietà del singolo nodo Haze; shader e layer non sono globali.
- Cattura rettangolare con margine fisso di 32 dp, indipendente dal collo e dalla pressione. Nessun ritaglio che cambia con il path.
- Cattura a risoluzione piena; blur di 18 dp, costante durante il gesto e memorizzato per densità.
- Distanza e gradiente analitico delle due capsule: due valutazioni di lunghezza per il campo, evitando quattro ulteriori campioni per la normale. Controllo numerico separato delle derivate su 35 casi; non è un test GPU del programma.
- Unione morbida pilotata dalla risposta di pressione esistente. Non sono portati parametri di molle macOS.
- Layer di cattura riutilizzato, rilasciato alla dismissione o sotto pressione di memoria. Allineamento fra coordinate del layer espanso e della superficie corretto prima delle prove finali.
- La geometria considera la direzione RTL; il caso RTL nativo non è certificato.

## Navbar sul telefono reale: bolla bloccata e costo per frame (2026-10-19)

### Causa principale: la bolla non seguiva il dito

Registrazione dello schermo a 10 fps durante il trascinamento (APK di partenza, Miuix): la lente si
gonfiava ma **restava ferma sulla tab di partenza** finché il dito si muoveva, poi saltava al rilascio.
Il rilascio sceglieva comunque la tab giusta, perché la destinazione interna avanzava.

Ogni evento del puntatore riavviava `Animatable.animateTo` verso il nuovo bersaglio. Un'animazione
Compose appena avviata passa il primo frame a tempo zero; il telefono consegna un evento touch a ogni
frame, quindi l'animazione veniva annullata e riavviata senza mai avanzare. Sull'emulatore gli eventi
arrivano meno spesso, per questo il difetto non era emerso. Stesso schema in:

- Miuix: posizione della lente (`snapshotFlow` + `collectLatest { animateTo }`) e cedimento del pannello;
- Liquid: `bubbleX` durante il trascinamento e inclinazione `liquidPress` verso il dito.

Correzione: `designsystem/foundation/SpringFollower`, una molla a massa unitaria con lo stesso
smorzamento e la stessa rigidità di `spring(...)` (0,93/950 lente Miuix, 0,88/460 pannello Miuix,
0,85/2200 bolla Liquid, 0,9/900 inclinazione), integrata frame per frame verso un bersaglio che il dito
sposta liberamente. Al rilascio le animazioni di assestamento esistenti ripartono con la velocità
dell'inseguitore. Riduci movimento invariato (spostamento immediato). Verifica video sul telefono:
in Miuix e in Liquid la bolla, il ponte e l'inclinazione seguono il dito in modo continuo e il rilascio
seleziona la tab sotto il dito.

### Lavoro per frame eliminato (nessun effetto ridotto)

- **Liquid, `TabPill` ricomposta a ogni frame** durante l'animazione del colore della tab: `tabTint`
  leggeva lo stato animato nello scope della pillola e ricreava i modifier dei vetri Haze. Ora icona ed
  etichetta sono `TabLabel`/`TabIcon` con scope proprio. Atrace con marker di composizione, 15 s:
  `TabPill` 305 → 46 ricomposizioni (le rimanenti sono cambi di tab reali). Stessa correzione nella
  barra Material (`MaterialNavigationItem`).
- **Liquid, lenti trasparenti**: la lente del cerchio Cerca (non selezionata) e quella della pillola
  (con Cerca selezionata) a alpha 0 costavano comunque un passaggio Haze per frame. Ora non sono composte
  finché la loro opacità è zero; la dissolvenza resta identica.
- **Miuix, pannello**: gli `effects` di `drawBackdrop` vengono rieseguiti a ogni stato letto. Le due
  barre di base leggevano `pressure()` senza usarlo e il bagliore sotto la lente (posizione) nel loro
  `onDrawSurface`: ridisegno e ricostruzione della catena di blur a ogni frame. Ora la pressione si legge
  solo nella lente e il bagliore (`NavigationGlow`) è uno strato proprio tra superficie e contenuto,
  con lo stesso ritaglio, ordine e aspetto.

### Misure (`gfxinfo framestats`, 20–26 s di trascinamento senza cambio pagina)

A = APK di partenza (debug), B = correzioni (debug),
C = correzioni (release R8 firmata con chiave debug). Millisecondi, p50 / p99.

| Fase | Liquid A | Liquid B | Liquid C | Miuix A | Miuix B | Miuix C |
|---|---|---|---|---|---|---|
| Animazione + ricomposizione | 3,92 / 9,40 | 0,64 / 3,37 | 0,30 / 1,08 | 2,51 / 4,73 | 0,35 / 1,16 | 0,24 / 0,62 |
| Registrazione disegno | 5,10 / 11,76 | 1,82 / 4,12 | 1,15 / 3,02 | 1,54 / 5,56 | 1,28 / 2,47 | 0,83 / 1,86 |
| RenderThread | 4,44 / 6,67 | 4,57 / 7,30 | 5,23 / 10,73 | 2,97 / 6,72 | 3,64 / 5,24 | 4,25 / 8,36 |
| GPU | 8,81 / 12,84 | 9,93 / 13,27 | 10,45 / 14,82 | 6,90 / 11,66 | 7,38 / 11,52 | 7,82 / 12,62 |
| Frame totale | 26,77 / 50,37 | 16,11 / 28,63 | 14,50 / 29,86 | 13,03 / 30,58 | 11,92 / 18,39 | 11,67 / 21,03 |
| Frame oltre 2 intervalli | 89% | 41% | 20% | 8,6% | 2,7% | 4,3% |

In A la bolla era ferma; in B/C bolla, ponte e inclinazione si muovono davvero, per questo GPU e
RenderThread salgono leggermente pur con meno lavoro sul thread UI. Il gesto è manuale: confronto
direzionale, non benchmark. Temperatura CPU circa 60 °C durante le prove, stato termico 0.

## Copertine tornando fra Home e Cerca — 26 ottobre 2026

Sul POCO, in Material Glass scuro, sei sequenze rapide fra Home e Cerca hanno riprodotto il segnaposto colorato sulla prima card di Home già caricata. Una registrazione della release precedente contiene 35 frame rilevati con il segnaposto verde in quella regione. Il conteggio è un'indicazione visiva per questa singola copertina e registrazione, non una misura temporale o un benchmark.

La cache Android ha budget separati per miniature e immagini grandi; l'evizione della versione grande senza una miniatura disponibile è coerente con il sintomo, ma non è stata misurata direttamente. La modifica crea una miniatura sulla coda IO quando una copertina grande viene decodificata con successo, mantenendola nella cache piccola limitata. Il composable può mostrare questa stessa copertina mentre recupera la versione completa; la qualità finale resta invariata.

Con la release candidata, dopo il primo caricamento, la stessa prova di sei sequenze non ha rilevato frame verdi nella regione della prima card Home. Al primo accesso a Cerca dopo il riavvio sono comparsi segnaposto prima del caricamento iniziale. La verifica riguarda la prima card nelle condizioni descritte.

Build `:androidApp:assembleRelease` e `:designsystem:testAndroidHostTest` riuscite.

Da verificare: altre raccolte e schermate, carichi prolungati e pressione memoria, impatto sulla fluidità e iOS. Non è stato aggiunto un test automatico Android che simuli l'evizione della cache.
