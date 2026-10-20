# Catalogo AutoEQ integrato — 2026-10-19

## Ambito

Ricerca cuffie, anteprima della correzione e applicazione opzionale per uscita. Crossfade
è una funzione successiva separata. Nessuna nuova dipendenza e nessun push/commit.

## Dati e rete

Fonte: [AutoEQ, risultati consigliati](https://github.com/jaakkopasanen/AutoEq/tree/7ae0f56d53074872b028649617a22bbb4232feb7/results).
Indice da `results/README.md`: 6.033 voci uniche, modelli e varianti distinti. Generato con
`python3 tools/update_autoeq_catalog.py --revision 7ae0f56d53074872b028649617a22bbb4232feb7`.
Licenza MIT upstream e nota di origine incluse nei Compose resources comuni Android/iOS;
non si incorporano misure grezze o immagini. Catalogo TSV di 519.152 byte, 95.130 byte
compressi nell’APK debug verificato.

Ricerca completamente locale. Solo aprire il dettaglio di un profilo non disponibile
localmente scarica il corrispondente ParametricEQ.txt da raw.githubusercontent.com,
alla medesima revisione dell’indice. Timeout e limite di 64 KiB; le risposte incomplete,
con filtri non supportati, non interpretabili o fuori dai limiti non entrano nella cache;
non si limita silenziosamente la curva scaricata. Errori hanno
Riprova. Cancellazione rispettata; nessuna richiesta durante scansione libreria o avvio.
Cache persistente dei 32 download più recenti; i profili applicati vengono salvati a parte
e rimangono consultabili/utilizzabili anche quando il download esce dalla cache.

## Audio e interfaccia

Anteprima grafica della sola correzione, da 20 Hz a 20 kHz; nessuna modifica alla catena
audio prima di Applica. L’applicazione conserva le bande grafiche personali e usa il
calcolo headroom esistente. Lo stesso modello/revisione mantiene un’identità stabile,
senza duplicati a ogni applicazione. Importazione manuale precedente conservata.

L’associazione opzionale all’uscita corrente abilita il richiamo automatico e salva
curva/profileId direttamente nel binding; non sovrascrive prima la curva manuale.
Un’uscita cambiata prima dell’applicazione viene rifiutata senza modifiche. I binding
esistenti mantengono il proprio significato; eliminare un profilo ne ripulisce i riferimenti.

Browser e dettaglio usano SearchField, ListRow, SettingsGroup, SettingsToggleRow,
ActionButton ed EqualizerEditor delle primitive esistenti: idioma dei tre stili,
chiaro/scuro, impostazioni di accessibilità condivise. Italiano e inglese. Informazioni
su Songlass aggiornate per modello richiesto/IP ricevuti da GitHub; non si inviano
metadati della libreria. Nessuna promessa di migliore qualità per ogni orecchio o cuffia.

## Verifiche

- 8 test AutoEqCatalogTest: ricerca/modelli distinti, percorsi vincolati, cache persistente,
  errore/riprova, cancellazione, anteprima inerte, applicazione senza duplicati, profilo
  installato offline, conservazione manuale/binding e uscita obsoleta.
- 2 test OutputEqualizerTest e 6 test EqualizerTest preesistenti: passati.
  La modalità rigorosa per i profili di catalogo conserva l’importazione manuale esistente.
- Android APK e shared iOS compilati. Unico warning: safe-call preesistente in App.kt.
- APK installato con `adb -s emulator-5554 install -r`: Success, dati conservati.
- Catalogo, licenza e NOTICE presenti nello ZIP dell’APK.
- `git diff --check`: riuscito.

Prova UI mirata completata: catalogo con conteggio 6033, ricerca `hd600` (7 modelli/varianti),
profilo Sennheiser HD 600 scaricato realmente e anteprima con curva. Ritorno dal dettaglio
con ricerca conservata. Le prove di uscita Bluetooth/auto e iOS reale non sono eseguite.

Screenshot finali acquisiti e ispezionati, stesso profilo e build installata:

- `/tmp/songlass-autoeq-final-liquid-light.png`, `/tmp/songlass-autoeq-final-liquid-dark.png`
- `/tmp/songlass-autoeq-final-material-light.png`, `/tmp/songlass-autoeq-final-material-dark.png`
- `/tmp/songlass-autoeq-final-miuix-light.png`, `/tmp/songlass-autoeq-final-miuix-dark.png`

Titoli dei dettagli adattati per andare a capo con nomi/varianti lunghi e senza un secondo
inset della barra di stato. Applicazione audio verificata nei test del core; nell’emulatore
si è aperta soltanto l’anteprima, senza applicare una correzione scelta per la prova.
Ripristinati Miuix e `uimode night no`; processo attivo (PID 15634) dopo le interazioni.

Il primo tentativo automatico subito dopo una reinstallazione ha incontrato la schermata
PackageUpdateActivity e una gerarchia UI nulla: tentativo inconcludente, non un crash
dell’app. Ripetuto dopo l’apertura effettiva con gerarchie nuove, senza riusare XML vecchi;
percorso finale riuscito. Buffer crash letto senza eventi. Nessun wipe dei dati.
Suite complete/lint e matrice estesa dispositivi/accessibilità restano rimandate come
già chiesto dall’utente. La compilazione iOS non prova l’esecuzione del client di rete.
