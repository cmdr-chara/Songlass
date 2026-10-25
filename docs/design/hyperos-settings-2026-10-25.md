# Impostazioni Miuix: direzione HyperOS

## Chiusura dell’audit — 25 ottobre 2026

La matrice estesa è stata fermata per contenere i tempi dopo il riscontro dell’utente. Le modifiche implementate e le prove residue restano distinte.

- Rivisti i sei profili normali e le sei ricatture dei pannelli/contrasti. Miuix conserva il grigio dell’app, RGB 16/16/17; Material rende scorrevole la riga azioni con Importa M3U.
- **Verifica finale mirata superata:** titolo Miuix compatto centrato, ritorno al titolo grande e ricerca con focus/IME al 150%, in chiaro/scuro; apertura M3U Material e dettagli sintetici leggibili nei due aspetti. Nessuna importazione o ripristino confermati.
- Gate Android debug/release e shared iOS Arm64 riuscito; lint 0 errori / 18 avvisi. Debug finale `307b7cc…` installato e avviato su `emulator-5556`; release `137300…` firmata Debug solo per QA. Artefatti ispezionati, cinque fingerprint grafici e Playback identici alla base.
- Preferenze originali ripristinate con verifica esatta dei byte prima dell’avvio; font 1.0, locale originale `[]`, IME 0 e display originale verificati. MainActivity lasciata visibile. Commit locali noreply, nessun push.
- **Aperti:** completamento font150 (136/138 acquisizioni; alias Welcome/alcuni footer e review Material scuro incompleti), Square e confronto release accoppiato. Il driver Square usava una descrizione assente della maniglia; staging diretto Coda/Testi da rivalutare col percorso reale Artwork → tab. Nessuna certificazione Square o FPS. Hardware audio, TalkBack e runtime iOS restano aperti.


25 ottobre 2026. Decisioni del cambiamento locale; verifica in [settings-density-2026-10-25.md](../verification/settings-density-2026-10-25.md).

## Riferimenti e correzione finale

L’utente ha fornito due riferimenti della pagina Impostazioni HyperOS: stato iniziale con titolo grande e stato dopo lo scroll con titolo compatto centrato. Identificatori SHA-256:

- iniziale: `9b0a6389f6256d51c135518ff00d49c5a514e1ff7036fc2a3e136d3b5077552e`;
- dopo lo scroll: `baf066053ac7765fb69f48b21e421cc977baa5877dec2480e94f4ae88d681710`.

Le immagini originali restano private e non sono incluse: contengono informazioni di connettività. Si riprende la struttura, usando i glifi originali di `AppIcons` e componenti nativi Miuix, senza asset o marchi Xiaomi.

La successiva correzione dell’utente prevale sul nero del riferimento: il canvas conserva il grigio dell’app. In scuro è RGB **16, 16, 17**, uguale alla pagina Riproduzione; i gruppi sono `#242424`. La variante chiara usa la palette chiara Miuix esistente.

## Contratto dell’interfaccia

- Solo l’indice Impostazioni adotta titolo espanso 32 sp normale, gruppi arrotondati, badge colorati e margini laterali di 12 dp. Quando il primo elemento esce dalla vista compare il titolo compatto centrato a 20 sp.
- Le righe native hanno altezza minima 58 dp, testo 17 sp, valori selezionati e chevron. I riepiloghi descrittivi generici sono omessi; i valori effettivi restano visibili e vanno sotto il titolo con testo grande o spazio stretto. Le intestazioni di gruppo conservano la semantica di heading, senza didascalie visive.
- Le sottopagine conservano l’header compatto con ritorno. Liquid e Material mantengono i propri componenti e margini.
- `SettingsRootChrome(enabled, title, listState, content)` mantiene stabili contenitore e provider anche quando si entra nella ricerca. `enabled` cambia lo stile, non ricrea il campo al primo carattere. I getter dei CompositionLocal sono letti senza condizioni.
- La ricerca conserva almeno 52 dp: `InputField` Miuix 0.9.4 richiede internamente 45 dp e il pulsante Cancella richiede 48 dp. Non si forza un’altezza di 44 dp né si riduce l’area di tocco per imitare il riferimento.

## Densità e flussi condivisi

Le spiegazioni ripetitive EN/IT sono state abbreviate o rimosse da statistiche, libreria e impostazioni audio/cuffie. Restano valori, unità, limiti, errori, permessi e avvisi di ripristino. Le vecchie chiavi statistiche non più mostrate restano nelle risorse; nessuna stringa viene svuotata per nasconderla.

In Statistiche, Mostra tutto/Mostra meno sono righe a larghezza piena. La riga della regola di conteggio mostra il valore attivo e apre `SettingsTarget.PlayCountRule`, senza cambiare la regola al tocco.

Backup mantiene la propria route come proprietaria di stato, coroutine e launcher dei documenti. Solo lo stato iniziale sicuro presenta due azioni native sopra le vere Impostazioni inattive, escluse dalla semantica accessibile. Esportazione e apertura documento riusano i callback della pagina completa e non lasciano la route.

Il pannello richiede libreria pronta, entrambi i launcher disponibili, nessun lavoro, avviso, omissione di testi, documento, anteprima o conferma. Lavoro, errori, risultati, anteprime e conferma restano nella pagina completa. Back è assorbito durante il lavoro; il ripristino richiede sempre la conferma esistente. Il passaggio alla pagina completa mentre si apre SAF è previsto.

I sei profili normali sono stati acquisiti e rivisti; i difetti osservati non sono trasformati in PASS dal solo intervento sul codice. Liquid e Material usano ora un host finestra modale sopra navigazione e miniplayer: stato di transizione e scroll restano nei proprietari, Back annidato e focus sono conservati. Android disabilita dim e animazione finestra aggiuntivi, mantenendo scrim e motion Compose; Miuix conserva il proprio overlay nativo.

Ricatture dei pannelli e dei contrasti registrate nella nota di verifica; la copertura estesa font 150% e Square resta parziale. La qualità di player, artwork, blur e shader non viene ridotta per migliorare densità o prestazioni. Nessuna nuova dipendenza.
