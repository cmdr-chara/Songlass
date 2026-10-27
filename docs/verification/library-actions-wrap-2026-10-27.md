# Comandi Playlist e ordinamento Cartelle — 27 ottobre 2026

## Problema osservato

Sul POCO, in Material Glass scuro e italiano, la riga Playlist lasciava Importa fuori
schermo; l'ordinamento Cartelle ingrandiva tutte le opzioni alla larghezza della più
lunga e tagliava Più ascoltati. Il riscontro dell'utente riguarda sia l'aspetto sia
la necessità di scorrere lateralmente per raggiungere i comandi.

## Modifica

- Componente dedicato `SortOptions`, distinto dai selettori delle impostazioni:
  larghezza naturale delle etichette e ritorno a capo, con bersagli di almeno 48 dp.
- Material: superfici tonali compatte e forma coerente, senza deformare le opzioni
  quando cambia la selezione. Liquid e Miuix mantengono colori e feedback del tema.
- Azioni Playlist Material e Miuix in una disposizione che va a capo; etichette
  brevi Nuova/Smart/Importa (New/Smart/Import in inglese) e altezza minima 48 dp.
  Il nome completo rimane nella semantica accessibile. Liquid le mostrava già
  tutte in tre colonne e adotta anch'esso le etichette brevi.
- Callback di ordinamento, creazione, playlist intelligente e importazione
  conservate. Nessuna nuova dipendenza, shader o lettura della libreria.

## Verifica

La prima variante con etichette estese era compilata e installata (`14c660d…`),
con ritorno a capo osservato in Material italiano a 100/150/200% e selezione
Recenti → A–Z provata. L'utente l'ha respinta perché occupava troppo spazio:
quelle schermate non sono prova della variante compatta successiva.

Variante compatta precedente (`71f1076…`):

- `:androidApp:assembleRelease :androidApp:lintDebug`: riusciti; lint 0 errori / 18 avvisi.
  Log locale: `/home/chara/Work/songlass-library-compact-actions.log`.
- APK ottimizzato R8 firmato con la chiave di sviluppo e installato con `install -r -t`, senza
  cancellare i dati. SHA-256 locale e installato identico:
  `71f107626ecf63714c17a572fb73a9ccdf2891b3d58ba283b59204b415d85193`.
- Avvio dell'Activity riuscito. Material italiano scuro, testo 100%: Nuova/Smart/Importa su
  un'unica riga e tutte le opzioni Cartelle visibili. Schermata:
  `/tmp/songlass-library-actions-compact-phone.png`.
- Albero UI letto: nomi completi Nuova playlist, Nuova playlist intelligente e Importa M3U;
  bersagli cliccabili rispettivamente `[52,1201][337,1357]`, `[363,1201][643,1357]`,
  `[669,1201][987,1357]`. Altezza 156 px = 48 dp alla densità 520 del telefono.
- Ordinamento A–Z ripristinato; scala del testo ripristinata a 1.0. Non sono state create
  playlist né selezionati file per importazione.

La verifica visiva finale riguarda Material sul POCO. Liquid e Miuix sono compilati ma non
ricontrollati visivamente in questa iterazione. Le prove 150/200% documentate sopra riguardano
la variante estesa respinta: il testo ingrandito della variante compatta resta da ricontrollare.
Nessuna misura di fluidità per questa modifica, nessun nuovo test automatico e nessun push.

Le prove Android non attestano il runtime iOS né una verifica completa con TalkBack/RTL.

## Larghezza completa dei comandi Playlist

Su richiesta successiva dell'utente, i pulsanti Material e Miuix dividono in modo uniforme
tutto lo spazio disponibile della riga, con 8 dp fra le azioni. Material centra icona ed
etichetta nel pulsante; Liquid usava già tre colonne di uguale larghezza. La disposizione
adattiva continua a consentire il ritorno a capo quando le etichette non entrano.

- Build release e lint riusciti: 0 errori / 18 avvisi; log
  `/home/chara/Work/songlass-library-full-row.log`.
- Release installata con `install -r -t`; hash locale e installato identico:
  `1650d0d651474f9e0152566e7f999823b5790a5ca718faff79ce05767deaa633`.
- Avvio riuscito. Albero UI Material italiano: i tre nomi accessibili mantengono la stessa
  coordinata verticale `[2165,2214]`, con etichette rispettivamente a x `[211,333]`,
  `[594,711]`, `[956,1111]`. La cattura successiva mostrava un'altra pagina/stile:
  non è stata utilizzata come prova visiva della riga. Nessun ulteriore tocco dopo quel riscontro.
- Il tap istantaneo ADB non attivava Libreria; una pressione senza spostamento di 120 ms
  ha consentito la navigazione. Non è stata diagnosticata la causa né modificata la navbar.
- Controllo visivo definitivo, testo ingrandito e runtime degli altri stili restano da completare.
  Nessun push e nessuna nuova dipendenza.

Le coordinate e l'hash della sezione precedente si riferiscono alla variante con pulsanti
di larghezza naturale, non a questa estensione.

## Larghezza completa dell'ordinamento Cartelle

Su ulteriore richiesta dell'utente, anche A–Z/Recenti/Più ascoltati dividono tutta la riga
in parti uguali nei tre stili. Le superfici visibili Liquid/Material riempiono i rispettivi
target, con contenuto centrato e altezza minima del target di 48 dp. Rimane il ritorno a
capo adattivo; nessuna modifica all'ordinamento salvato o alle relative callback.

- Build release e lint riusciti: 0 errori / 18 avvisi.
  Log: `/home/chara/Work/songlass-folder-full-row.log`.
- Verifica successiva `:theme-liquidglass:compileAndroidMain` UP-TO-DATE: sorgenti Liquid
  finali corrispondenti alla compilazione; log `/home/chara/Work/songlass-folder-source-check.log`.
- Installazione con dati conservati e avvio riusciti. SHA-256 locale e installato identico:
  `327d08201a00cb0b3cbb238dc8334c4380c40bb73d41b0673b39e6df44b71ddf`.
- Osservata sul POCO la Libreria Liquid italiana scura: tre opzioni Cartelle sulla stessa
  riga, di uguale larghezza e allineate ai margini della sezione Playlist.
  Schermata `/tmp/songlass-folder-wide-live.png`.
- Material/Miuix compilati ma non osservati in questa iterazione. Testo ingrandito,
  TalkBack/RTL e runtime iOS aperti. Nessun nuovo test automatico o push.
