# Menu brano e suoni predefiniti — 23 ottobre 2026

## Ambito

Richiesta utente: alleggerire il menu del brano e aggiungere l’uso come suoneria e suono sveglia. Android usa i suoni **predefiniti di sistema**: non crea una sveglia né cambia il suono personalizzato già scelto in una sveglia esistente. La capacità è assente su iOS; nessuna nuova dipendenza.

Il menu principale contiene cinque azioni: Prossimo, aggiungi alla coda temporanea, aggiungi a playlist, preferito e Altro. Altro conserva riproduzione dall’inizio, segnalibri, album, artisti, editor tag, eventuale rimozione dalla playlist e Usa come. Artisti e Usa come sono livelli interni, senza aprire una seconda sheet sovrapposta.

Il feedback successivo sull’identità Material è fondato in parte: menu/dialoghi e alcune testate ereditano ancora Liquid, mentre navbar, Cerca, liste e gruppi hanno renderer autonomi. Il lavoro presente corregge il menu e la testata della conferma; non rappresenta un rework completo del linguaggio Material.

## Suoni Android

- Conferma esplicita per ciascun brano e destinazione; spiegazione della copia e dell’effetto sul sistema.
- `WRITE_SETTINGS` dichiarata; la pagina Android viene aperta soltanto dal pulsante dell’utente. Al ritorno si aggiorna il permesso, senza applicare automaticamente una richiesta precedente.
- Copia pubblica byte per byte sotto `Ringtones/Songlass/` o `Alarms/Songlass/`; il file musicale originale e i suoi tag restano invariati. Ogni applicazione riuscita crea una nuova copia; nessuna deduplicazione né pulizia automatica dei suoni già applicati.
- Supportati file audio locali MediaStore con URI e identità verificabili. URI generici di documenti, alias Settings e sorgenti con metadati insufficienti sono rifiutati.
- Prima e dopo la copia: permessi, identità della richiesta, disponibilità della raccolta, riga MediaStore, generazione/provider, descrittore e identità del file. La copia verifica lunghezza e SHA-256, poi rivalida la sorgente.
- Una sola operazione alla volta; nessuna ripresa automatica dopo morte del processo. Cleanup limitato alla copia appena creata e posseduta dall’app; non elimina file già impostati o di proprietà incerta.
- I callback sono legati alla singola richiesta per identità referenziale: un dialogo successivo sullo stesso brano non riceve l’esito di quello vecchio.

API di riferimento: [RingtoneManager](https://developer.android.com/reference/android/media/RingtoneManager), [Settings.System.canWrite](https://developer.android.com/reference/android/provider/Settings.System#canWrite(android.content.Context)), [MediaStore.Audio.Media](https://developer.android.com/reference/android/provider/MediaStore.Audio.Media).

## Verifiche

Gate offline incrementale: 1056 test core /130 suite e 36 designsystem /4 suite, zero errori/fallimenti/skipped; lint Android zero errori e 18 avvisi. APK debug compilato; shared iOS Arm64 compilato come controllo di compatibilità, non eseguito.

Probe nativo debug protetto da `android.permission.DUMP`: pipeline MediaStore/descrittori/copie reale, writer dei valori di sistema in memoria. Sei casi superati: copia suoneria, copia sveglia, permesso negato, identità diversa, alias rifiutato, richiesta invalidata durante la copia. Le suonerie reali (chiamata/sveglia/notifica) sono state soltanto lette e sono rimaste invariate. Il probe pulisce il fixture sintetico e le copie registrate tramite ricevute di proprietà.

QA frontend nell’AVD API 37:

- Menu principale controllato visivamente nei tre stili in chiaro e scuro; cinque azioni visibili, senza elenco iniziale a tutta altezza.
- Back di sistema verificato nei tre stili; in Miuix anche Artisti e Usa come tornano al livello precedente. Il primo tentativo chiudeva tutto: corretto con handler Android interno all’overlay. Il modulo riusa Activity Compose già presente nel progetto, senza nuova libreria/versione.
- Conferma sveglia aperta e annullata nei tre stili; conferma suoneria controllata in Miuix. Nessuna applicazione reale.
- Material: pagina Android del permesso aperta senza concederlo, ritorno alla stessa conferma senza applicazione automatica.
- Testata Material: eliminata la riga separata della X segnalata dall’utente; titolo e chiusura condividono la riga. Anche con font di sistema 150% i bounds nativi non si sovrappongono: titolo `[72,683][1003,802]`, chiusura `[1064,670][1208,814]`.
- Preferenze originali ripristinate e confrontate byte per byte dopo l’avvio; scala del font tornata a 1.0. Songlass in primo piano alla chiusura della QA.

Schermate private: `menu-three-styles.png`, `material-header-before-after.png`, `material-header-150-confirm.png`; log `qa-*.log` nella cartella degli artefatti. Il confronto prima/dopo ritaglia solo la testata da due schermate native allo stesso fattore di scala.

APK: `/home/chara/Songlass/androidApp/build/outputs/apk/debug/androidApp-debug.apk`. Installato e avviato nell’emulatore; SHA-256 locale e del pacchetto installato coincidono:

`324e2e150af6538884c5377565f1690c9f80d4023ef2670dcde4b2c82fba5cd3`

Revisione indipendente statica del delta UI/callback completata senza rilievi forti aperti; i comportamenti Back e header sono stati poi verificati nativamente. Gate finale incrementale passato dopo le correzioni; gli XML dei test sono stati ricontati sul candidato finale.

## Limiti

L’applicazione reale del suono mediante RingtoneManager, il successivo ascolto su chiamata/sveglia, i comportamenti OEM e i dispositivi fisici non sono stati provati. Il probe verifica le copie reali e il percorso verso un writer simulato, non dimostra l’effetto acustico del sistema. Nessuna verifica runtime iOS, TalkBack completo o misura release delle prestazioni.

Artefatti locali privati: `/home/chara/Work/songlass-track-sounds-2026-10-23/` (log gate, log probe, XML e schermate; preferenze originali mai incluse nel repository). Commit locale, nessun push.
