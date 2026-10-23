# Gruppi audio e Interruzioni — UI del 23 ottobre 2026

## Problema e modifica

Lo screenshot utente mostrava quattro card arrotondate senza separazione e un selettore a chip diverso dalle righe vicine. Lo stesso stato Miuix era già aperto nell’emulatore: acquisito senza cambiare i valori (`miuix-interruptions-before.png`).

I quattro controlli condividono ora una superficie continua, con angoli solo agli estremi. Interruzioni brevi mostra il valore attuale e apre un picker con10%,20%,50% e Pausa. Le spiegazioni EN/IT sono abbreviate, senza promettere una ripresa incondizionata. La stessa composizione corregge le tre righe adiacenti Pausa/Stop/Seek, che presentavano lo stesso difetto. Nessun cambiamento ai valori, alle regole o al motore audio.

`SettingsGroupFragment` e `SettingsValueChoice` sono hook GlassLook con implementazioni proprie: Liquid con separatori e spunta, Material con superficie tonale e radio, Miuix con Card/BasicComponent/overlay nativi. Nessuna dipendenza o asset aggiunto. I picker e il feedback già esistenti vengono riusati; i consumer di Aspetto conservano gli inset precedenti.

Restano gli stessi lazy item, mark, chiavi e anchor. Gli altri tre controlli di Interruzioni sono modificabili solo con capability e master attivo; altrimenti mostrano una riga informativa. Material conserva LocalInsideGroup anche nei frammenti, evitando card annidate nei fallback. La lista delle dissolvenze resta ordinata Pausa→Stop→Seek con le stesse callback, bozze e regole. Due revisioni indipendenti mirate non hanno rilevato difetti concreti.

## Gate

Gate finale offline incrementale passato (`gate-final.log`):1056 core /130 suite +36 designsystem /4 suite, zero fallimenti/errori/skipped. Lint Android0 errori/18 avvisi; APK debug e compilazione condivisa iOS Arm64 passati. Esecuzione con cartella temporanea nel workspace e Kotlin in-process, come nel precedente recupero della quota di `/tmp`; nessuna pulizia o cambio dipendenze.

## Prove native

Sul primo candidato, Miuix: ogni opzione ducking scrive l’enum corretto (Quiet/Normal/Soft/Pause); i due switch di ripresa sono indipendenti. Master disattivato: valori informativi, nessun picker apribile; alla riattivazione le preferenze subordinate restano conservate. Back chiude il picker restando su Suono. Font150 e X provati (`miuix-behavior.log`).

Il candidato finale aggiunge soltanto il raggruppamento delle dissolvenze di trasporto. Il confronto visivo copre i tre temi chiaro/scuro, picker/Back e font150. I log e gli screenshot sono nella cartella privata `/home/chara/Work/songlass-interruptions-ui-2026-10-23/`. L’automazione è stata corretta per scorrere il campo sopra la navbar dopo il cambio font: il primo tentativo Liquid aveva toccato Libreria, senza avviare audio o cambiare valori. Quel tentativo non viene contato come PASS.

Dopo il ripristino Miuix è stato aperto l’editor Stop nel gruppo continuo e annullato: nessun valore è stato scritto, come confermato dal confronto integrale delle preferenze originali (`final-restore.log`).

Screenshot correnti: `miuix-dark-final.png`, `liquid_glass-dark-final.png`, `material_glass-dark-final.png` e varianti `light-final`. I file `*-font150.png` e `*-picker-font150.png` mostrano il testo ingrandito. L’evidenziazione temporanea della ricerca viene lasciata terminare prima delle catture a riposo.

## Recupero dell’emulatore

Durante il passaggio verso Material, QEMU PID253608 è terminato con SIGSEGV nel RenderThread: la traccia include `TextureResize` e `ColorBufferGl::create` di `libgfxstream_backend.so`. Il crash riguarda il processo host dell’emulatore; la causa precisa del puntatore invalido non è dimostrata. Log e metadati sono nella cartella privata delle prove. L’AVD è stato riaperto con gli stessi argomenti GPU host/KVM, senza wipe o modifiche alla configurazione. Le verifiche Material sono riprese dopo il boot; la stabilità dell’emulatore non viene presentata come verificata.

## Artefatto e limiti

APK `/home/chara/Songlass/androidApp/build/outputs/apk/debug/androidApp-debug.apk`:

`a5dd99565c8e123759c4c317b981f0b82a4d3175a507617aa1484e8c87ff96f9`

Confronto hash locale/installato, ripristino originale delle preferenze e del font registrati in `final-artifact.json`. Nessuna riproduzione o prova di chiamata/focus reale, nessun profilo EQ applicato, nessun file musicale o suono di sistema modificato. Commit locale noreply, nessun push.

Nessuna verifica su telefono, runtime iOS, TalkBack/RTL completi, tablet o prestazioni release. Il fallback senza capability è verificato nel codice e nella compilazione condivisa; la disattivazione dal master è provata nativamente su Android. L’approvazione visiva dell’utente resta aperta.
