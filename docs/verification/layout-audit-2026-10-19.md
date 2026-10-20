# Spaziatura e allineamenti — 19 ottobre 2026

Scansione dei sorgenti UI condivisi, design system e tre moduli di tema, con lettura delle
catene di chiamata coinvolte. Baseline `main`, `d828a0d`, albero di lavoro preesistente
conservato. Inventario, prove e screenshot in
`/home/chara/Work/songlass-layout-audit-2026-10-19`.
Non è un audit di audio, sicurezza o di ogni percorso funzionale dell’app.

## Correzioni

- **Margini di pagina:** `pageInset` legge `GlassLook.contentHorizontalInset`. Liquid usa
  20 dp, gli altri look mantengono 16 dp. Titoli, griglie, ricerca, gruppi dei moduli e grafici
  seguono il token. Restano distinti i padding interni delle celle, i gap delle griglie,
  i rientri gerarchici e le fasce più ampie degli stati vuoti/spiegazioni.
- **Filtri:** eliminato il secondo padding orizzontale in Personalizza Home, periodi delle
  statistiche e builder Material/Miuix. La primitiva possiede il margine laterale, il chiamante
  lo spazio verticale. Anche i filtri Liquid leggono il token del look.
- **Scaffali dei brani:** il carosello possiede il margine; `LocalGlassRowHorizontalInset`
  evita che le righe Liquid lo sommino una seconda volta. Dati, paginazione e callback restano.
- **Testo grande:** chip e segmenti Liquid ricavano l’altezza dalla line height scalata, con
  i minimi precedenti; i pulsanti possono crescere. Nessuna altezza del player modificata.
- **Formato audio centrato:** misurate le larghezze effettive di entrambi i tempi, assegnate
  colonne laterali uguali. Se non c’è spazio, il formato occupa una riga centrata separata.
  Restano invariati seek, progressione e gesti; non si usano offset correttivi.
- **Tastiera:** i due moduli con footer fisso consumano lo spazio già applicato dallo scaffold
  prima di `imePadding`. Adeguamento al contratto Compose; il simulatore ha mostrato una
  tastiera flottante laterale, quindi non prova l’esito con IME agganciata al fondo.
- **Informazioni:** la tagline multilinea usa allineamento del testo al centro, oltre al box.
- **Viewport delle liste:** nella prova al 150% testo della Libreria scorreva dietro l’orologio.
  Home glass, Libreria/categorie e Cerca applicano l’inset di stato al viewport. Il padding
  del titolo viene consumato e la posizione iniziale resta; le pagine artwork restano full bleed.

## Criteri adottati

Un solo proprietario per ogni margine; token del look per i bordi, valori locali per spazi
interni con ruoli diversi. Centratura tramite vincoli/larghezze, non spostamenti empirici.
Altezze adattabili al testo. Inset applicati e consumati esplicitamente dove serve.
Non rimossi gli inset di stato ripetuti in modo indiscriminato: Compose ne evita già il doppio
consumo. Non imposta al centro contenuti che per gerarchia devono restare allineati all’inizio.

## Prove e limiti

`build-final.log`: APK Android, lint e compilazione shared iOS passati. Nessun cambiamento
al core o alle dipendenze; non ripetuta la suite core per questa presentazione.
`ui.json`: schermate Liquid normali e al 150%, Impostazioni/statistiche Material e Miuix,
ripristino di font e preferenze originali. `geometry.json` contiene le misure ricavate dalla
gerarchia nativa. `completion.md` e hash APK documentano l’esito finale.
La riga formato audio è verificata nel codice e in compilazione; non eseguita una nuova
prova di playback. Non dichiarati test TalkBack completi, iOS reale, landscape o tutte le
lingue/dimensioni. Nessuna modifica a brani, playlist o cronologia.

Fonti primarie consultate:
- [Compose: consumo degli inset](https://developer.android.com/develop/ui/compose/system/insets-ui#inset-consumption)
- [Compose: vincoli e allineamenti](https://developer.android.com/develop/ui/compose/layouts/basics)
- [Apple HIG: layout](https://developer.apple.com/design/human-interface-guidelines/layout)
