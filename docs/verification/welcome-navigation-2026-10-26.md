# Navigazione del benvenuto — 26 ottobre 2026

Su richiesta dell’utente, le pagine dopo la scelta dello stile mostrano un pulsante Indietro accanto all’azione primaria.
Liquid usa il proprio pulsante circolare, Material il controllo tonale e Miuix il controllo nativo. La prima pagina
mantiene l’azione primaria a tutta larghezza: nessun posto vuoto riservato a un pulsante assente.

`WelcomeModel` espone `backLabel` e `onBack` opzionali. `WelcomeFlow` governa indice e callback; i tre renderer
usano le primitive già presenti senza condizioni di stile nella schermata. Il ritorno del sistema usa lo stesso percorso.
«Non ora» resta distinto: salta la richiesta di accesso, mentre Indietro torna alla scelta dello stile.

Dopo aver concesso l’accesso si può tornare alla pagina dei permessi, che mostra Continua anziché richiedere nuovamente
il permesso già concesso. La pagina resta nel flusso in corso, mantenendo coerenti indice, indicatori e ritorno.
Quando l’accesso è già concesso all’apertura del benvenuto, resta il flusso esistente di due pagine senza richiesta.
Nessuna nuova preferenza, dipendenza o modifica ai dati della raccolta.

## Verifiche

- Gate Android passato: APK debug compilato e installato; lint 0 errori / 18 avvisi.
  I task dei test core e design system risultano UP-TO-DATE: report esistenti di 1060 + 36 test senza
  fallimenti, non nuove esecuzioni dei test. Build: 201 task, 61 eseguiti e 140 aggiornati.
- Nell’emulatore `songlass_api37`, `emulator-5556`, verificati in tutti e tre gli stili:
  Stile → Accesso → Indietro → Stile; Accesso → Non ora → Pronto → Indietro → Accesso → Indietro → Stile.
  Sei schermate acquisite; controlli visivi mirati su Liquid Pronto, Material Accesso e Miuix Pronto.
- Prova mirata Material passata con accesso concesso via ADB: avanzamento automatico a Pronto,
  Indietro → Accesso con Continua, nuovo avanzamento e ritorno di sistema alla scelta stile.
  Ripristinati Material Glass e accesso negato; lasciata visibile la pagina Accesso con freccia Indietro.
  `verification.json` registra l’esito e i limiti dei driver precedenti. Dati musicali conservati.
- APK SHA-256: `3afe2dc7ada8dc4ec0c018957c5763e9b8250604b4bcb9e00a1f854fe6106fb6`.

Il primo gate si è fermato per una cache incrementale Kotlin incoerente in `shared:compileAndroidMain`
(`MusicLibrary` non derivabile dai dirty lookup symbols). Rilanciato con `-Pkotlin.incremental=false`,
senza cancellare build o modificare opzioni persistenti del progetto.

Il primo driver è stato interrotto durante il ripristino da un SIGSEGV nel RenderThread di QEMU/gfxstream;
la causa precisa non è dimostrata. AVD riaperto conservando dati, KVM e GPU host, con Vulkan disabilitato
solo nell’emulatore. Nessuna riduzione degli effetti dell’app. Il worker limitato alla finestra dell’app
ha rifiutato il dialogo esterno dei permessi; la prova mirata successiva usa UIAutomator e concessione via
ADB. L’accettazione del dialogo Android non è certificata: lo storico dei dinieghi apre il dialogo di recupero.

Evidenze locali: `/home/chara/Work/songlass-welcome-back-2026-10-26-build-final.log`,
`/home/chara/Work/songlass-welcome-back-2026-10-26-check.log` e cartella
`/home/chara/Work/songlass-welcome-back-2026-10-26/`.

iOS, lettori di schermo, RTL e matrice completa di dimensioni/testo restano da verificare in questo incremento.
L’IPA generata il 25 ottobre precede questa modifica.
