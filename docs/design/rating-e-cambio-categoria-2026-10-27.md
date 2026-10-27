# Valutazione a 5 stelle e cambio categoria dal player — 27 ottobre 2026

Voce #7 della sequenza Poweramp (`docs/research/poweramp-2026-10-20.md`): valutazione locale a più
livelli e salto alla categoria adiacente dal player. Logica di dominio in `core` con test; interfaccia
nei tre stili attraverso le primitive già esistenti (`ActionSheet`, `AppIcon`, `IconButton`), senza
condizioni di stile nelle schermate e senza nuove dipendenze.

## Valutazione

**Modello.** Valutazione intera da 1 a 5 stelle, «nessuna valutazione» quando il brano non ne ha.
Una valutazione per brano, locale: nessun account, nessun invio in rete.

**Identità.** La valutazione appartiene all'identità applicativa del brano (`Track.id`, assegnata da
`TrackIdentityRegistry`), non al row ID di MediaStore: quello è solo un indizio di posizione e può
essere riusato per un file diverso. Una sostituzione dello stesso percorso riceve un nuovo ID opaco e
non eredita la valutazione del file precedente; se il file originale ritorna con la sua identità nota,
ritrova la sua valutazione. Le righe che non corrispondono a nessun brano visibile restano conservate
ma non vengono mostrate: la risoluzione avviene sempre sulla raccolta corrente.

**Persistenza.** `Ratings` (`core/src/commonMain/.../core/library/Ratings.kt`) segue il modello di
`Favorites`: `KeyValueStore` + `RestoreMutationGate`, `StateFlow` delle valutazioni, `prepareReload`
per decodificare fuori dal thread proprietario e pubblicare solo dopo il commit. Chiave
`library.ratings` (una stringa, non una chiave per brano), formato `id RS stelle` separato da unit
separator, letto in modo tollerante: righe sconosciute o malformate vengono saltate e la prima riga
valida di un ID vince, come in `Favorites`. Il limite `MAX_RATINGS` è lo stesso delle identità note
(`TrackIdentityRegistry.MAX_IDENTITIES`). Si scrive solo quando il valore cambia.

**Backup.** `library.ratings` ricade nel namespace `library.` che `BackupKeys` considera dati utente:
viene esportato e ripristinato dal backup `.songlass` v1 (verificato da un test su `BackupKeys.kindOf`,
tipo `Plain`) e ricaricato da `AppGraph.restoreBackup` insieme agli altri repository. Limite dichiarato:
non è uno dei formati con rimappatura dei track-ID (come preferiti, cronologia o segnalibri), quindi un
ripristino su un altro dispositivo trasporta le righe ma non le rimappa sulle identità locali; quelle
righe restano inerti finché non esiste un formato dedicato (`ValueKind.Ratings` + chiave esatta in
`BackupKeys`), intervento fuori dal perimetro di questo incremento.

**Interfaccia nel menu del brano.** Nuova pagina `TrackMenuPage.Rating`, figlia della pagina principale
(azione «Valutazione», stella piena quando il brano è valutato) e raggiungibile direttamente
dall'indicatore del player. La pagina mostra cinque azioni stella, con stelle piene fino al valore
corrente, più «Nessuna valutazione» che azzera; il sottotitolo indica la valutazione attuale
(«Valutazione attuale: 4 di 5» oppure «Nessuna valutazione»). Indietro torna alla pagina principale,
il ritorno di sistema del foglio usa la stessa azione.

**Indicatore nel player.** Nella riga del titolo della pagina copertina (`NowPlayingScreen`) c'è una
riga compatta di cinque stelle, accanto al cuore dei preferiti. Mostra il valore memorizzato e apre la
stessa pagina «Valutazione»; è un unico pulsante con etichetta «Valutazione», valore letto come
«4 di 5» / «Nessuna valutazione», azione «Imposta valutazione». L'area di tocco è almeno 48×48 dp
mentre l'ingombro verticale resta quello della riga esistente (il cuore ha già un'area alta
48 dp), quindi le altezze del player non cambiano.

## Cambio categoria

**Comandi.** «Categoria successiva» e «Categoria precedente» sono due azioni della pagina principale del
menu del brano, cioè del menu che il player apre con «Altro» («…»); l'etichetta contiene il nome della
raccolta di destinazione («Categoria successiva: *Abbey Road*»). Le righe compaiono solo quando il
vicino esiste: nessuna riga che non fa nulla.

**Sorgente.** Il vicino si calcola dalla raccolta da cui è partita la coda
(`PlaybackController.context`), non dal brano corrente: un'aggiunta temporanea non cambia la categoria e
una coda senza contesto (ad esempio un segnalibro aperto fuori raccolta, o Shuffle All) non ha vicini.
La sostituzione della coda usa `playTracks`, quindi le vecchie aggiunte temporanee non seguono.

**Ordine di navigazione.** Lo stesso che mostrano già le schermate della libreria:

| Sorgente | Ordine | Vicino |
|---|---|---|
| Album | `MusicLibrary.albums`: titolo con chiave alfabetica minuscola, poi artista | album adiacente |
| Artisti | `MusicLibrary.artists`: nome con la stessa chiave; nomi mancanti in fondo | artista adiacente |
| Cartelle | `FolderSort` scelto (Nome, Aggiunte di recente, Più ascoltate) sulle cartelle di primo livello, figli nell'ordine della libreria, appiattite in pre-ordine | cartella adiacente, con tutto quello che contiene |
| Playlist utente | ordine dello scaffale (più recenti prima) | playlist adiacente, dalle tracce visibili |

La cartella annidata ha il genitore come vicino (pre-ordine): dopo «Gym» viene «Gym/Cardio», non una
cartella di primo livello. Le playlist utente vuote non sono raccolte riproducibili: vengono saltate e
non fanno da vicino. Preferiti, facet (anno, compositore, artista dell'album), playlist intelligenti e
un contesto assente non rientrano in questo ordine e non hanno comandi.

**Confini e casi senza vicino.** Non c'è avvolgimento: la prima raccolta non ha «precedente», l'ultima
non ha «successiva», una raccolta singola non ha né l'una né l'altra. Anche una raccolta non più
presente in libreria (rinominata, rimossa, filtro cambiato) non ha vicini.

**Posizione iniziale.** Si riparte dall'ultimo brano ascoltato in quella raccolta se è ancora presente
(memoria di sessione in `AppState`), altrimenti dalla prima traccia. La memoria viene aggiornata quando
si lascia una raccolta, non a ogni avanzamento, così non altera la coda corrente.

**Shuffle e ripetizione.** `playTracks` conserva la modalità di ripetizione corrente. Lo shuffle segue la
preferenza «mantieni shuffle alla selezione» esattamente come qualsiasi altra scelta: se è attiva la
nuova raccolta viene rimescolata con il brano scelto in testa, altrimenti l'ordine è quello della
raccolta. Nessuna modifica al motore di riproduzione e nessun nuovo stato persistente.

## Tre stili e accessibilità

Tutto passa da primitive già rese dai tre temi: il foglio azioni e le sue pagine (`ActionSheet`), le
icone (`AppIcon`, `AppIcons.Star`/`StarFilled`, `Next`/`Previous`), il cuore dei preferiti esistente.
Nessuna schermata contiene `if (stile == …)`; `designsystem` e i moduli `theme-*` non sono stati
modificati. I testi IT/EN vivono nel nuovo `composeResources/values*/ratings.xml` con soli segnaposto
posizionali `%1$s`.

Accessibilità: l'indicatore del player è un solo nodo con etichetta, valore e azione leggibili e area di
tocco ≥ 48 dp; le azioni del foglio sono righe standard, già navigabili e annunciate dai temi.

## File toccati

- `core/src/commonMain/kotlin/dev/cmdrchara/songlass/core/library/Ratings.kt` (nuovo)
- `core/src/commonTest/kotlin/dev/cmdrchara/songlass/core/library/RatingsTest.kt` (nuovo)
- `core/src/commonMain/kotlin/dev/cmdrchara/songlass/core/browse/CategoryNavigation.kt` (nuovo)
- `core/src/commonTest/kotlin/dev/cmdrchara/songlass/core/browse/CategoryNavigationTest.kt` (nuovo)
- `shared/src/commonMain/kotlin/dev/cmdrchara/songlass/AppGraph.kt` (repository e ricarica dopo il ripristino)
- `shared/src/commonMain/kotlin/dev/cmdrchara/songlass/ui/AppState.kt` (pagina del menu, vicini, salto categoria)
- `shared/src/commonMain/kotlin/dev/cmdrchara/songlass/ui/TrackMenu.kt` (pagina Valutazione, comandi categoria)
- `shared/src/commonMain/kotlin/dev/cmdrchara/songlass/ui/NowPlayingScreen.kt` (indicatore nel player)
- `shared/src/commonMain/composeResources/values/ratings.xml`, `values-it/ratings.xml` (nuovi)
- `docs/verification/rating-cambio-categoria-2026-10-27.md`

## Limiti

- Nessuna prova nativa o visiva: emulatore approntato dal Lead, QA nativa non eseguita in questo
  incremento; i tre stili non sono stati confrontati su schermo.
- Ripristino del backup su un altro dispositivo: le valutazioni viaggiano ma non vengono rimappate
  (vedi sopra).
- L'indicatore vive nella pagina copertina del player; le pagine Testi e Coda non lo mostrano.
- Nessuna nuova dipendenza; nessuna modifica a `CLAUDE.md`, `docs/ROADMAP.md`, `designsystem` o `theme-*`.
