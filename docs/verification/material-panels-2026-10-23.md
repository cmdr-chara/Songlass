# Pannelli Material 3 Expressive — 23 ottobre 2026

## Problema e ambito

Material aveva navbar, liste e Cerca dedicati ma riutilizzava menu, prompt e host dei pannelli Liquid. Sulle pagine album il menu assumeva inoltre la tinta della copertina. Il nuovo incremento rende autonomi i pannelli ActionSheet, InfoSheet, PromptSheet e PlaybackToolsSheet di Material; Home, player, navbar e testate album non vengono ridisegnati qui.

Il feedback successivo dell’utente richiede CTA centrata e meno testo nella conferma suoneria/sveglia. `PlaybackToolRow.prominent` distingue un pulsante principale da una riga di navigazione; default false conserva i consumer precedenti e i costruttori rimangono compatibili. I tre stili forniscono il proprio pulsante, icona e testo centrati, senza chevron. Il testo della conferma spiega solo effetto, copia/originale invariato e permesso richiesto; le spiegazioni sono state abbreviate in italiano e inglese. I comportamenti di accesso e conferma non cambiano.

## Direzione implementata

- Palette Material passata dalla radice del tema, indipendente dalla copertina; contenuti opachi, senza nuovi layer blur.
- Sheet ancorata in basso, raggio superiore28dp e larghezza massima640dp; header con copertina opzionale, titolo, Back e chiusura48dp. Il corpo scorre entro altezza finita e include inset navigazione/IME. Nessuna maniglia decorativa.
- Azioni in gruppo tonale con altezze naturali, minimo56dp, icone leading e feedback Material. Il Back interno passa al header e conserva la callback; Back di sistema resta gestito da AppState.
- Info e dettagli audio come colonna di lettura: nessuna card o altezza da pulsante per ciascun metadato. Le azioni restano riconoscibili; numerazione/percorso audio conservati.
- Prompt come dialog centrato28dp, campo outlined56dp con focus/tastiera, pulsanti adattivi; onConfirm precede onDismiss e la doppia conferma è bloccata. Nomi lunghi conservati integralmente: la revisione ha corretto un troncamento a80 caratteri prima della verifica finale.
- Motion geometrico/effects separati; Riduci movimento usa transizioni immediate. Il proprietario di visible resta autorevole: rifiutare dismiss durante Apply non nasconde internamente la sheet.

Implementazione originale sulle Foundation Compose esistenti; nessun codice/asset ufficiale copiato e nessuna nuova dipendenza Material3 CMP alpha. Le misure e la composizione sono scelte Songlass nello spirito M3 Expressive, non una dichiarazione di componente Google ufficiale.

## Fonti e metodo

Direzione generale nel [sistema Material](../design/material-system-2026-10-23.md). Ricontrollate le fonti primarie [Android bottom sheets](https://developer.android.com/develop/ui/compose/components/bottom-sheets), [Android dialogs](https://developer.android.com/develop/ui/compose/components/dialog), [Material Components bottom sheets](https://github.com/material-components/material-components-android/blob/master/docs/components/BottomSheet.md). Le pagine m3.material.io sulle linee guida restituiscono soltanto il requisito JavaScript in questa esecuzione: non sono presentate come una nuova ispezione completa del sito.

Baseline: commit0e7ab23, APK SHA256324e2e150af6538884c5377565f1690c9f80d4023ef2670dcde4b2c82fba5cd3. Confronti privati nella cartella `/home/chara/Work/songlass-material-panels-2026-10-23/`.

## Verifiche

Gate offline incrementale finale:1056 test core/130suite +36 designsystem/4suite, zero fallimenti/errori/skipped; lint0errori/18avvisi; debugAPK e sharediOSArm64 compilati. Nessun nuovo test che ricalchi soltanto il layout. Revisione indipendente statica di callbacks, Back, visibilità busy e compatibilità dei costruttori completata senza rilievi forti aperti dopo il fix dei nomi lunghi.

Prove native nell’AVD API37, GPU host/KVM:

- Material chiaro/scuro: menu principale, Altro, Usa come, Back dal header e di sistema; conferma sveglia e annullamento.
- Prompt: vuoto e soli spazi non abilitano Crea; creato un solo fixture playlist con nome di113 caratteri, poi Rinomina senza edit e IME Done conservano esattamente il nome. Il fixture viene rimosso dal successivo ripristino delle preferenze originali.
- InfoSheet: aggiunto un solo riferimento brano al fixture; riepilogo Songs added1 / Already in the playlist0 e chiusura Done verificati. Nessun file musicale modificato.
- Material150%: menu, conferma/CTA e prompt/Annulla leggibili; nessuna sovrapposizione osservata nelle schermate scelte.
- Riduci movimento/trasparenza: configurazione attiva, apertura/chiusura controllate; nessuna misura frame-time o prestazione release.
- CTA e testo abbreviato controllati nei tre stili in scuro; il tema Material anche in chiaro. Nessuna applicazione del suono reale.
- Dopo recupero dell’AVD: preferenze dell’app confrontate byte per byte con la copia iniziale; fixture assente, font1.0 e impostazioni IME temporanee ripristinate. Songlass in primo piano.

Il Gboard di questo AVD mostrava la barra della scrittura a mano: input e IME Done sono stati eseguiti, ma la geometria con una tastiera QWERTY software a piena altezza non viene dichiarata verificata. La relativa matrice su telefono resta aperta.

Crash ambientale durante la QA: QEMU147825 ha terminato con SIGSEGV il23/10 alle20:04:23CEST nel RenderThread/gfxstream TextureResize→ColorBufferGl::create; nessun OOM nella finestra. È un crash del processo host dell’emulatore; non è stata dimostrata una causa nell’app. Due timeout am force-stop precedono la scomparsa del device. AVD riaperto senza wipe, stessa GPU host/KVM e nessuna riduzione grafica; le due catture CTA Liquid/Miuix mancanti sono state poi completate. La stabilità del backend emulatore non è considerata risolta.

Schermate: `comparison.png`, `after-dark-main.png`, `after-dark-confirm.png`, `after-light-main.png`, `after-light-confirm.png`, `after-150-confirm.png`, `after-150-prompt.png`, `after-dark-info.png`, `liquid_glass-cta.png`, `miuix-cta.png`. Log finali: `gate-steering-final.log`, `qa-dark-final.log`, `qa-prompt.log`, `qa-remaining.log`, `qa-recovery.log`. Nei log restano due controlli dell’automazione con selettori inizialmente ambigui/etichette errate, corretti usando i nodi reali; non vengono contati come difetti dell’app o PASS precedenti alla correzione del controllo.
APK: `/home/chara/Songlass/androidApp/build/outputs/apk/debug/androidApp-debug.apk`. Compilato, installato e avviato; SHA256 locale e del pacchetto effettivamente installato coincidono:

`a8ca4e3701b0072c3140242714d966cd72d1bf66064efcc2184b2293cd687009`

## Limiti

Non è una certificazione Material né un rework completo dell’app. Testate album e altri consumer legacy ancora ereditati restano da valutare. Nessuna verifica fisica, runtime iOS, TalkBack completo, RTL completo, performance release o ascolto chiamata/sveglia. Le API di applicazione dei suoni non sono state eseguite su impostazioni reali durante questo incremento. Repository privata, commit locale, nessun push.
