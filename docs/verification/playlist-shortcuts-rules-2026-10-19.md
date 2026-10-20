# Playlist Home e regole avanzate — 2026-10-19

## Comportamento

Scorciatoie personali/intelligenti nella stessa griglia Home: massimo sei, manuali prima
delle automatiche, identità distinte anche con lo stesso id, ordinamento e ricerca esistenti.
Nomi, copertine e brani arrivano dai repository correnti e dalla libreria visibile. Playlist
vuote apribili con copertina generata; playlist cancellate nascoste ma riferimento conservato.
Home aggiornata anche da preferiti, cronologia e clock al minuto per i filtri temporali.

Le inclusioni attive si combinano con Tutte o Almeno una. Un intervallo di anno/durata
è una sola condizione, con estremi inclusi; dati sconosciuti non la soddisfano. Senza
inclusioni si parte dalla libreria visibile. Esclusioni di artista/cartella/genere applicate
sempre prima del risultato, anche con OR. Cartelle confrontate per segmento/sottocartella;
artisti su tutti i crediti, testo/genere senza distinzione di maiuscole. Ordine e limite
applicati dopo il filtro. Nessun brano nascosto dai filtri della libreria viene reintrodotto.

Modello `Track.genre` opzionale, letto da MediaStore su Android; nessuna nuova scansione
dei file o richiesta in rete. Anni 1–9999, secondi 0–604800, giorni 1–3650, limite 1–10000.
Campi vuoti disattivi; campi numerici errati, overflow o intervalli invertiti bloccano il
salvataggio e mostrano una spiegazione. Modulo condiviso tramite primitive dei tre look.

## Interfaccia finale

- Editor a condizioni: righe compatte solo per i filtri attivi, aggiunta da menu, modifica di
  un criterio alla volta. Indietro annulla il valore in modifica; Applica valida e aggiorna la
  bozza. Conteggio, anteprima in sola lettura e Salva restano sopra la navigazione.
- Rifinitura successiva del solo Liquid: superficie neutra e gruppi inset, etichette e valori
  affiancati, righe che si adattano ai valori lunghi/testi grandi. Salva/Applica nella barra
  fissa superiore, anteprima autonoma in basso; rimozione nel criterio in modifica e switch
  per i preferiti. Aggancio `compactPlaylistForm`, disattivato esplicitamente negli altri look.
- Personalizza Home separa la panoramica delle scelte dal riordino delle sezioni e dal selettore.
  Ogni scorciatoia ha un solo menu per sposta/rimuovi. Ricerca e filtro restano fissi nel
  selettore, con conteggio/Fatto in basso. Playlist personali/intelligenti prima di album/artisti.
- Liquid/Material usano filtri scorrevoli. Miuix usa il menu nativo per categorie lunghe,
  tramite `GlassLook.homeShortcutKindMenu`: evita etichette accorciate su sei tab.

## Compatibilità e recupero

Le chiavi e le identità Home non cambiano. Stringhe storiche e v1 delle regole continuano
a essere lette; le regole semplici scrivono ancora v1. Le nuove usano v2 con 16 campi a
lunghezza prefissata. Unicode e separatori nei testi preservati, fine record verificata.
Nessuna conversione distruttiva all’apertura; formato del backup invariato (valori opachi).
Prima di un downgrade salvare un backup: una versione precedente non comprende v2;
questa build può riaprire/ripristinare le regole avanzate. Nessun vecchio parser rimosso.

## Evidenza

Artefatti locali: `/home/chara/Work/songlass-playlist-rules-2026-10-19/`.

- `core-tests-1.log`: 362 test core, zero fallimenti/errori; 11 casi nuovi su combinazione,
  estremi/dati ignoti, esclusioni, formati precedenti/v2, input, backup e scorciatoie live.
- `build-final-miuix.log`: test core, APK Android, lint e `shared:compileKotlinIosArm64`, tutti passati.
- `ui-qa.json`: salvataggio del modulo attraverso i controlli reali, lettura della stringa
  v2 con tutti i campi attesi e apertura dei due tipi di playlist dalla Home.
- `ui-matrix-compact.json`: sei combinazioni stile/apparenza, editor con Salva visibile,
  panoramica e selettore; menu Miuix rivisto ricontrollato in chiaro/scuro dopo la correzione.
  I dati di `ui-matrix.json` precedono la ristrutturazione e non provano la UI finale.
- `ui-qa.json`: modifica annullata/applicata di un intervallo, numero errato rifiutato,
  anteprima, menu di aggiunta, selezione/deselezione e Indietro delle nuove viste.
- Screenshot `compact-*`, `shortcuts-*`, `shortcut-*` nella stessa cartella. L’AVD usa
  SwiftShader già presente nella sessione; display 1280×2856/480 dpi conservato.
- `data-preservation.json`: i 34 valori stringa iniziali sono identici dopo le prove;
  Liquid/scuro ripristinato, playlist QA tolte dagli indici e riferimenti Home rimossi
  mediante controlli nativi. Le definizioni preesistenti e la musica sono conservate.
- Un tentativo del solo harness ha selezionato un sottotitolo invece del tab; la scorciatoia
  aggiunta per errore è stata rimossa subito, senza eliminare la playlist originale. Corretta
  anche la cancellazione del testo nell’harness: l’anno concatenato 191991 è stato rifiutato
  dall’app. Dump con radice nulla non usati come gerarchie valide.
- `apk-export.json`: APK debug esportato e hash confrontato con quello installato.

## Limiti

Controlli mirati su emulatore; accessibilità completa/TalkBack, dispositivi fisici e
prestazioni su hardware lento non dichiarati verificati. iOS solo compilato: la sua
libreria/player reali rimangono separati. Nessuna dipendenza aggiunta, nessun push.

## Riferimenti consultati

- [Android MediaStore GENRE](https://developer.android.com/reference/android/provider/MediaStore.MediaColumns#GENRE):
  colonna indicizzata disponibile da API 30 (minSdk Songlass 33).
- [Apple HIG: Pickers](https://developer.apple.com/design/human-interface-guidelines/pickers).
- [Material 3: Chips](https://m3.material.io/components/chips/overview).

## Ritocco estetico Liquid successivo

- `liquid-editor-refinement/build-final.log`: APK Android, lint e compilazione shared iOS
  riusciti. Nessuna modifica al core: non ripetuti i 362 test già passati.
- Bozza non salvata nell’emulatore: criterio Tutte/Qualsiasi, applicazione di genere/anno,
  rimozione e riaggiunta, anteprima. Screenshot del modulo finale in chiaro e scuro.
- Dati persistenti e preferenze originali controllati dopo l’uscita dalla bozza.
- Nessuna nuova dipendenza, commit o push; nessuna esecuzione su iOS reale.
