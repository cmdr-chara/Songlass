# Impostazioni Material 3 Expressive

23 ottobre 2026. Rework dell’indice, dei controlli e delle pagine impostazioni Material, a partire dallo screenshot Aspetto dell’utente.

## Direzione

Le preferenze privilegiano nomi leggibili, valore attuale e controlli familiari. Canvas scuro neutro `#111111`, palette del telefono per superfici e selezioni, niente blur nei contenuti. Titoli28/36 sp, icone categoria36 dp, gruppi tonali con raggio24 dp, righe di altezza naturale e larghezza di lettura limitata a720 dp. I titoli lunghi dei modelli AutoEQ possono andare a capo integralmente.

Aspetto mostra quattro righe semplici: stile interfaccia, tema, copertina e icona dell’app. Ogni riga presenta il nome e il valore corrente, senza miniature, simulazioni della pagina o card di anteprima. Al tocco si apre un dialogo con le alternative testuali e la selezione radio. Le brevi note su copertina e icona compaiono soltanto nei rispettivi dialoghi. Testo e valori possono andare a capo; i controlli di accessibilità rimangono nella pagina.

Rifinitura successiva al feedback «più personalità» e «evitare spazi vuoti»: lo stile corrente è l’unico campo con superficie primaria tonale, valore tipografico22/28 e badge Cookie. Tema, copertina e icona hanno simboli originali40 dp e righe compatte con minimo64 dp; i valori riprendono il colore primario Android. Un solo accento di forma, nessun colore fisso e nessuna anteprima. I quattro campi occupano un minimo complessivo di276 dp contro304 dp della prima lista, con crescita naturale per il testo grande. Non sono distribuiti verticalmente per riempire lo schermo e non aggiungono contenuti decorativi. I picker conservano scelte testuali e ricevono soltanto l’icona della preferenza nella testata.

La prima revisione con anteprime è stata respinta dall’utente, comprese le simulazioni stilizzate; la composizione finale elimina questi esempi. La Coda mostra il valore selezionato per ogni preferenza e apre le alternative in un dialogo radio, invece di esporre tutte le opzioni insieme. Gli altri stili conservano la presentazione inline precedente. Toggle, radio, segmenti, campo numerico e azioni Material condividono ritmo, feedback e ruoli cromatici; il campo non introduce filtri o regole di validazione.

Suono, Riproduzione, Libreria, EQ, AutoEQ, Backup, Home personalizzabile e Informazioni adottano la stessa presentazione Material attraverso i loro contratti. Il motore audio, le curve EQ e le funzioni dei comandi non vengono riscritti. Gli hook ausiliari hanno fallback alla composizione precedente per Liquid/Miuix. Le primitive Material ActionButton sono ora dedicate anche ai consumer già esistenti fuori dalle impostazioni.

## Vincoli

`SettingsItems.mark` e `SettingsSearchAnchor` rimangono sugli stessi lazy item e controlli. Query, ritorno ai risultati, bozze dei millisecondi, capability e preferenze forzate dal sistema mantengono il comportamento precedente. Nessuna nuova dipendenza, nessun codice o asset Google copiato, nessuna libreria Material 3 CMP alpha.

Riferimento primario: [Android—Settings](https://developer.android.com/design/ui/mobile/guides/patterns/settings): gruppi contenuti, panoramica leggibile, scelte radio nei dialoghi, selezioni appropriate e adattamento alla larghezza. Le misure e i renderer di questo documento sono scelte Songlass nello spirito M3 Expressive, non componenti ufficiali Google.

[Verifiche e limiti](../verification/material-settings-2026-10-23.md).
