# Artwork Square: transizione dalla miniatura — 2026-10-19

## Problema e causa

L’utente ha precisato di volere apertura e chiusura dal mini player come in Edge to
Edge. Square seguiva la vecchia trasformazione dell’intero pannello, mentre solo
FullBleed aveva geometria separata della copertina e proprietà `artworkOwner`.

Durante la prima correzione l’utente ha mostrato un secondo difetto: il quadrato
arrotondato diventava un’immagine più stretta e tagliata al termine dell’animazione.
Il layout a riposo usava `fillMaxHeight().aspectRatio(...matchHeightConstraintsFirst
= true)`: la copertina superava la larghezza disponibile e veniva ritagliata dal
contenitore. Nel dump precedente, `Album artwork` aveva bounds `[84,409][1196,1597]`
(**1112 × 1188 px**), quindi la parte visibile non era quadrata.

## Correzione

- `PlayerArtworkTransition` nel design system scambia la geometria fra sheet e
  Square tramite coordinate relative al contenuto, annullando le trasformazioni
  del pannello. `playerArtworkTarget` mantiene la cover a riposo misurata e
  interattiva, nascondendone solo il disegno mentre la cover animata la sostituisce.
- `squarePlayerArtworkFrame` parte dalla stessa miniatura e arriva al rettangolo
  realmente misurato. Prima si muove solo la cover; il pannello si rivela nella
  parte finale. Le molle di apertura/chiusura e le forme delle miniature restano
  quelle dei due `GlassLook` esistenti, Liquid e Material.
- Anche i controlli Square sono ancorati sotto la copertina durante il viaggio:
  niente compressione verticale di tutta la pagina che anticipava un piccolo footer.
- Copertina a riposo dimensionata con `minOf(maxWidth, maxHeight)`, dentro entrambi
  i limiti. Dopo il feedback «troppo piccolo», rimosso il precedente restringimento
  a 0,86 in pausa: la cover ora usa tutta la larghezza utile, con identica misura
  in pausa e in riproduzione. La posizione di titolo e controlli resta invariata.
- Risoluzione del volo fissata al bucket LARGE esistente (1024 px); nessuna modifica
  al motore audio, ai tag, al fade Edge to Edge o alla barra di navigazione.
- Proprietà della miniatura derivata dalla stessa frazione visiva anche per Square:
  niente seconda cover o attesa della coda della molla prima del passaggio finale.
  Riduci movimento conserva la dissolvenza breve e la cover a riposo.

Nessuna dipendenza aggiunta e nessun codice o asset esterno copiato.

## Evidenza e limiti

- Sei test geometrici `PlayerArtworkFrameTest` passati, compreso il nuovo controllo
  Square su endpoint, contenimento della cover e assenza di pannello nella prima fase.
  Nessuna suite core completa ripetuta per questa modifica.
- Build debug Android, lint Android e compilazione Kotlin iOS Arm64 passati.
  iOS non eseguito su questa macchina Linux.
- Verificati Square Liquid/Material chiaro/scuro durante la correzione del ritaglio.
  Dopo il successivo ingrandimento e l’aggancio finale dei controlli, ricontrollati
  Liquid chiaro e Material scuro, compreso un trascinamento di chiusura per stile.
- Misura finale della cover: **1112 × 1112 px** su entrambi gli stili (display
  1280 × 2856 px). Mini player ritrovato dopo i gesti, processo attivo e nessuna
  FATAL EXCEPTION nel log osservato. Edge to Edge aperto e ricontrollato nella
  passata precedente all’ingrandimento (che riguarda solo Square).
- Preferenze finali Liquid/Sistema, Square lasciato aperto, brano in pausa.
- Screenshot, dump precedente, bounds JSON, copie dei file prima della modifica e
  script manuali in `/home/chara/Work/songlass-verification-2026-10-19/square-player/`.
  I file `large-*` rappresentano la versione finale ingrandita; `final-*` documentano
  la passata precedente con quadrato più piccolo.

APK installato senza cancellare dati:
`/home/chara/Work/Songlass-exports/Songlass-2026-10-19-square-player.apk`.
Nessun commit o push.

## Prima correzione della sporgenza laterale (incompleta)

L’utente ha chiarito di volere eliminare la sporgenza verso sinistra, mantenendo il
rientro nella miniatura. Nella chiusura lenta, pannello e cover usavano due centri
diversi durante la comparsa dei margini: il pannello interpolava verso la finestra,
ma la cover restava sulla prima interpolazione verso la miniatura a sinistra.
Con il caso del test (finestra 430 px), a progresso 0,8 i centri erano rispettivamente
198,3 e 181,6 px: 16,7 px di disallineamento. Il problema è distinto dall’ipotesi
iniziale di un’ancora registrata durante la pressione sul mini player.

`squarePlayerArtworkFrame` ora compensa lo scarto orizzontale della sola cover
durante il reveal. Rettangolo del pannello, dimensioni, molle e punti di partenza
e arrivo restano identici. Il calcolo è condiviso da Liquid e Material; nessuna
variazione al percorso FullBleed. Esteso il test esistente con l’invariante di
centratura durante tutti i 101 passi della transizione.

Sei test geometrici mirati e build Android passati. Un gesto lento prima/dopo
verificato su Liquid/Square, con lo stesso brano `Spiritoso ~ Witty` in pausa:
cover centrata nel pannello nella fase intermedia, miniatura ripristinata alla fine,
processo attivo senza FATAL EXCEPTION osservata. Nessuna nuova matrice completa
di schermate o test del core. Non eseguita una prova iOS.
Screenshot prima/dopo e copia della geometria precedente in
`/home/chara/Work/songlass-verification-2026-10-19/player-left-protrusion/`.
APK debug aggiornato già installato sull’emulatore; l’export `square-player.apk`
indicato sopra documenta la revisione precedente a questa correzione.


## Rientro sulla verticale della miniatura

L’utente ha segnalato ancora una deviazione laterale dopo la prima compensazione.
Una misura temporanea della geometria effettivamente disegnata su Liquid/Square
ha confermato che miniatura congelata e miniatura a riposo coincidono:
`Rect(60, 2388, 204, 2532)`. Anche il target Square è rimasto
`Rect(84, 447, 1196, 1559)` durante la chiusura. In questa riproduzione non si è
quindi verificato lo scarto fra ancora premuta e ancora a riposo ipotizzato prima.

La compensazione precedente centrava la cover nel pannello, ma lasciava una curva
con inversione dei bordi: il bordo sinistro della cover passava da 84 a circa
133 px prima di tornare a 60 px; quello del pannello da 0 a circa 74,5 e poi a
60 px. La centratura da sola non garantiva la traiettoria richiesta.

Ora l’inset orizzontale Square si risolve durante il reveal del corpo, con una
sola ancora per cover e pannello. Sotto progresso 0,6, entrambi hanno il bordo
sinistro già a 60 px e la cover si restringe sulla verticale della miniatura.
Dimensioni iniziali/finali, geometria verticale, molle, fade e qualità invariati.
Il calcolo è condiviso dai due stili; FullBleed non modificato.

Verifica limitata alla modifica:
- Sette test geometrici passati, compreso il nuovo controllo su 1001 posizioni
  della chiusura: nessuna inversione dei bordi, ultimo tratto ancorato alla miniatura.
- Build Android passata e installata senza cancellare dati. Rimossa tutta la
  strumentazione temporanea prima della build finale.
- Eseguiti un trascinamento lento e uno rapido su Liquid/Square, stesso brano in
  pausa; miniatura ritrovata, processo attivo, nessun crash nel buffer osservato.
  Screenshot dei due punti intermedi e del ritorno in
  `/home/chara/Work/songlass-verification-2026-10-19/player-lateral-return/`.
- Nessuna nuova matrice chiaro/scuro o esecuzione iOS. L’effetto visivo complessivo
  resta soggetto al riscontro dell’utente, che aveva respinto la correzione precedente.

APK finale installato:
`/home/chara/Songlass/androidApp/build/outputs/apk/debug/androidApp-debug.apk`.
Nessun nuovo export, commit o push.
