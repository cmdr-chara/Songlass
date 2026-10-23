# Material: Libreria, Cerca e liste — 23 ottobre 2026

## Ambito

Incremento successivo a `43c198e`, richiesto per proseguire il lavoro visivo. Quattro file del tema Material modificati: categorie, scaffale dei fissati, righe/gruppi e campo/filtri di ricerca. Nessuna modifica a core, query/matching, conteggi, navigazione, audio, dipendenze o asset; nessun codice copiato. Le primitive esistenti continuano a fornire i contratti per Liquid e Miuix. La [direzione Material](../design/material-system-2026-10-23.md) e la roadmap sono aggiornate.

## Composizione

- Categorie Libreria: minimo 104 dp, icona su contenitore tonale, conteggio e titolo fino a due righe. Eliminate le pile di cover decorative; testo e contenitori crescono naturalmente.
- Singolo fissato: riga con cover 64 dp, titolo/sottotitolo fino a due righe, minimo 88 dp; unico click e prefetch. Più fissati e carosello multi-browse invariati nel codice; non riprovati singolarmente in questo incremento.
- Liste: renderer Material autonomo anche dentro i gruppi, senza delegare le righe a Liquid. Fondo neutro per le voci ordinarie, contenitore primario solo per highlight, ripple e ruolo Button per le righe azionabili; trailing autonomi conservati. Titolo/sottotitolo fino a due righe.
- Campo di ricerca: raggio 20 dp, bordo primario al focus, campo editabile minimo 48 dp e clear separato 48 dp. Placeholder decorativo escluso dalle semantiche duplicate; nome accessibile sul campo.
- Filtri: target minimo 48 dp con superficie interna compatta, testo 14 sp, stato selezionato e check. Nessuna altezza fissa che impedisca la crescita del testo.

Il renderer delle righe ha un ambito più ampio di Cerca: serve anche Home, dettagli raccolta, playlist, EQ, impostazioni e altri elenchi Material. Sono cambiate la presentazione e la crescita del testo, non le rispettive azioni. Rimossi i micro-ridimensionamenti delle singole righe; il feedback è il ripple con focus/hover esistente. La navbar e i coefficienti ottici non cambiano.

## Gate e installazione

`./gradlew --offline --max-workers=1 -q :core:testAndroidHostTest :designsystem:testAndroidHostTest :androidApp:assembleDebug :androidApp:lintDebug`

Gate finale offline incrementale passato: 1051 test core /129 suite e 36 designsystem /4 suite; zero fallimenti/errori/skipped. Lint 0 errori /18 avvisi, APK debug compilato. Nessun nuovo test che replichi le costanti visive. Nessuna build pulita o nuova compilazione iOS dichiarata.

APK installato con `install -r` nell’AVD `songlass_api37`, `emulator-5554`, API 37 x86_64 con GPU host/KVM. Avviato e verificato che l’hash dell’APK installato coincida con l’artefatto:

`a02b573df0aeed89e4f9f5848d1affd43001e9ba3d51e365cd342e5d095e968b`

APK: `androidApp/build/outputs/apk/debug/androidApp-debug.apk`.

## Prove native

- Libreria e Cerca prima/dopo, in chiaro e scuro; ricerca reale «Rammstein» con risultati in entrambi gli aspetti.
- Focus del campo, selezione Album, apertura dei dettagli di «Mutter», clear e ritorno ai recenti osservati; nessun comando di riproduzione inviato, nessun recente eliminato.
- Stato selezionato del filtro Album confermato anche da UIAutomator. Campo editabile misurato a 144 px di altezza con densità 3, cioè 48 dp; target del filtro All 145 px, con arrotondamento.
- Libreria, Cerca e risultati al 150% acquisiti e ispezionati: contenitori e filtri crescono, nomi della navbar completi, contenuti scorrevoli. Titoli lunghi rimangono limitati a due righe.
- Controllo visivo delle schermate Home, Impostazioni e album, consumer del sistema di righe/campo. Non è una verifica esaustiva di ogni elenco Material.
- Preferenze originali di tema/accessibilità e scala font 1,0 ripristinate e confrontate con la copia locale. App lasciata aperta sulla Libreria.

Due scope di implementazione indipendenti e integrazione del parent, ownership controllata. Revisione indipendente dei consumer delle righe e gruppi: nessun difetto concreto aperto. Le prove native non sostituiscono TalkBack o una misura delle prestazioni release.

## Limiti ed evidenze

Approvazione visiva utente, TalkBack, tastiera/hover completi, RTL nativo, palette OEM, runtime iOS e prestazioni release sul telefono ancora aperti. Nessuna promessa di FPS o qualità sonora da queste modifiche. Stabilità del precedente crash grafico QEMU non dichiarata risolta.

Evidenze locali: `/home/chara/Work/songlass-material-library-search-2026-10-23/`. `library-search-comparison.png`; `before-*`/`after-*`; `filter-albums-light.png` e `filter-albums.xml`; `album-detail-light.png`; `focused-search-light.png`; `search-cleared-dark.png`; `large-library.png`, `large-search.png`, `large-results.png`; `settings-regression-dark.png`; `final-library.png`; `final-gate.log` e `artifact.json`. Copia delle preferenze privata, esclusa dal repository.
