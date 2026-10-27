# Roadmap di Songlass

Aggiornata il **27 ottobre 2026**, con le sei funzioni rimaste della sequenza Poweramp, dopo le varianti icona app, l’audit UI/prestazioni
e le impostazioni Miuix ispirate a HyperOS, e gli otto blocchi e gli audit successivi allo [studio di Poweramp 1032](research/poweramp-2026-10-20.md).
Questa è la roadmap operativa corrente. La [roadmap precedente](ROADMAP-2026-10-20-before-poweramp.md)
conserva integralmente lo storico dei blocchi e i relativi report.

L’obiettivo è rendere le funzioni avanzate precise e comprensibili, mantenendo semplice l’uso quotidiano.
Poweramp è un riferimento funzionale: Songlass mantiene i propri tre linguaggi visivi e il proprio codice.

## Integrazione dei rami — 27 ottobre 2026

Le modifiche UI locali sono conservate in `576b14c` e unite ai sei commit Poweramp fino a `c3b4064`
nel candidato `8cde506`. Le sezioni sotto mantengono entrambe le serie: i blocchi #7–#12 sono implementati,
non sono più il prossimo lavoro da iniziare. Gate integrato passato (1229 core + 40 design system,
APK debug e lint 0 errori / 18 avvisi). Release ottimizzata `ec0a81b` compilata, installata e avviata
sul POCO senza cancellare dati, con hash verificato; verifica visiva/audio delle nuove funzioni ancora aperta.
[Recupero e limiti](verification/ui-poweramp-integration-2026-10-27.md).

## Sequenza Poweramp completata — 27 ottobre 2026

Le sei funzioni rimaste della sequenza richiesta il 22 ottobre sono implementate, ognuna con logica in `core`,
test, UI nei tre stili e documentazione di verifica. Il gate Android offline integrato passa con **1229 test
core / 152 suite** e **40 test design system / 5 suite**, zero fallimenti/errori/skipped; lint **0 errori /
18 avvisi** invariati; APK debug ricompilato. Nessun push.

- [x] **#7 Valutazione a 5 stelle e cambio categoria dal player** — store `library.ratings` per identità
  applicativa (mai il solo ID MediaStore), sottopagina «Valutazione» nel menu del brano, indicatore accessibile
  nel player, comandi «Categoria successiva/precedente» con semantica documentata per album, artisti, cartelle
  (`FolderSort`) e playlist utente.
  [Design](design/rating-e-cambio-categoria-2026-10-27.md) · [Verifica](verification/rating-cambio-categoria-2026-10-27.md)
- [x] **#8 Override di ripresa per cartella e playlist** — store `library.resume_overrides` (backup v1),
  politica effettiva calcolata nel `PlaybackController` sui tre punti reali, pulsante «Ripresa» su cartelle,
  playlist utente e smart, sezione «Ripresa per raccolta» in Impostazioni → Libreria con rimozione singola/totale.
  [Design](design/resume-overrides-2026-10-27.md) · [Verifica](verification/resume-overrides-2026-10-27.md)
- [x] **#9 Ricerca e download copertine** — provider iTunes Search con match artista/album, preferenza
  **spenta per default**, download solo Wi-Fi per default, cache privata `files/online-covers`, precedenza
  locale > scaricata > generata, rimozione e ripristino della copertina locale. Solo artista e album vengono
  inviati; nessuna scrittura nei file audio o in MediaStore.
  [Design](design/copertine-online-2026-10-27.md) · [Verifica](verification/copertine-online-2026-10-27.md)
- [x] **#10 Notifica e schermata di blocco** — content intent verso l’app (tap senza effetto prima), icona di
  stato propria derivata dal glifo launcher, sottotitolo «artista · album». Artwork, azioni, seekbar e visibilità
  restano quelli Media3 già presenti; nessuna nuova preferenza.
  [Verifica](verification/notifica-lockscreen-2026-10-27.md)
- [x] **#11 Scala del testo e intensità dello sfondo sfocato** — `settings.text_scale` 0.85–1.5 combinato con la
  scala di sistema e limitato a 2.0 (solo `fontScale`, densità invariata), `BlurIntensity` Off/Bassa/Default/Alta
  con i raggi esistenti scalati nei tre temi, nessun coefficiente animato e nessuno strato aggiuntivo.
  [Design](design/aspetto-scala-blur-2026-10-27.md) · [Verifica](verification/aspetto-scala-blur-2026-10-27.md)
- [x] **#12 Scrobbling Last.fm nativo** — chiavi API fornite dall’utente (nessun segreto nel repository),
  firma MD5, auth token → sessione, «now playing» e scrobble in batch con coda persistente (tetto 200, batch 50,
  backoff 30 s–6 h), regola Last.fm (>30 s e metà durata o 4 min), opt-in **spento per default**; prefisso
  `lastfm.*` escluso dal backup v1.
  [Design](design/lastfm-scrobbling-2026-10-27.md) · [Verifica](verification/lastfm-scrobbling-2026-10-27.md)

**Aperti di questo incremento:** la QA nativa non è stata eseguita. L’emulatore disponibile in questo ambiente
gira senza KVM né GPU (`/dev/kvm` assente, GPU host non inizializzabile): prima il primo avvio con `-wipe-data`
e poi i riavvii hanno perso `system_server`, il servizio pacchetti e lo storage esterno FUSE, quindi nessuna
schermata, notifica o sessione audio è dichiarata come prova. Restano aperti anche: prova reale di Last.fm con
chiave e account (nessuna chiamata eseguita), prova reale del download copertine su rete, approvazione visiva
delle nuove superfici nei tre stili, TalkBack/RTL e testo grande delle nuove pagine, runtime iOS (le due funzioni
di rete sono nascoste su iOS perché `platformHttpTransport()` restituisce null).

## Candidato UI delle tre piattaforme — revisione 26 ottobre 2026

- [x] Comandi Playlist con etichette brevi e ordinamento Cartelle compatto senza scorrimento laterale;
  corretta la prima variante troppo alta. Release installata e osservata in Material sul POCO, con tre azioni
  playlist in una sola riga. Successiva variante con pulsanti di uguale larghezza su tutta la riga
  compilata e installata, hash e disposizione nell'albero UI controllati; controllo visivo finale aperto.
  [Verifica](verification/library-actions-wrap-2026-10-27.md).
- [x] Anche Cartelle usa tutta la riga con opzioni di uguale larghezza nei tre stili;
  release installata e riga osservata in Liquid sul POCO. Material/Miuix e testo grande da ricontrollare.
- [ ] Verificare la variante finale in Liquid/Miuix, con testo ingrandito, TalkBack/RTL e runtime iOS.

- [x] Ritirata la finitura lucida di card e pulsanti dopo il riscontro negativo sul telefono;
  mantenuto il comando Indietro animato e resa più compatta la testata raccolte Material, con prova italiana
  a testo normale e ingrandito su AVD. Release corretta installata e osservata sul POCO, con confronto breve dello scorrimento.
  [Dettagli](verification/content-glass-regression-2026-10-27.md).
- [ ] Verificare la resa e la fluidità su telefono reale e altre palette, accessibilità completa e runtime iOS.

- [x] Material Glass: vetro più percepibile nella barra; ritirata la finitura in rilievo sulle card;
  verifiche mirate su AVD e release di prova installata sul POCO. [Dettagli](verification/material-glass-depth-2026-10-27.md).
- [ ] Verificare la resa sul telefono, fluidità e contrasto su palette e copertine differenti; runtime iOS da provare.

- [x] Android: una miniatura delle copertine grandi rimane nella cache separata per attenuare i segnaposto al
  ritorno fra schede; confronto mirato Home–Cerca sul POCO. [Dettagli](verification/artwork-tab-cache-2026-10-26.md).
- [ ] Verificare altre raccolte e navigazioni, pressione memoria, primo caricamento e prestazioni; iOS non modificato.

- [x] Navbar Material: eliminata la doppia evidenziazione alla pressione e corretto l'annullamento del trascinamento;
  gesti mirati su AVD, release di prova installata sul POCO. [Dettagli](verification/material-nav-press-2026-10-26.md).
- [ ] Verificare i gesti sul telefono, con tastiera/TalkBack, RTL e runtime iOS.

- [x] Material Glass: navbar più traslucida e bolla con rilievo tonale, conservando colori dinamici e fallback di accessibilità.
  Confronto chiaro/scuro e gesti su AVD, release di prova installata sul POCO. [Dettagli](verification/material-liquid-accent-2026-10-26.md).
- [ ] Verificare fluidità, contrasto su altre palette e sfondi estremi e runtime iOS.

- [x] Navbar Liquid Android: alone esterno rimosso e bordo leggermente più visibile su chiaro/scuro; release di prova installata sul POCO.
  [Confronto e limiti](verification/liquid-contour-2026-10-26.md).
- [ ] Verificare fluidità della nuova rifinitura con un confronto controllato e contrasto su sfondi estremi; runtime iOS da verificare separatamente.

- [x] Scorrimento Home sul POCO: l'utente riferisce fluidità con la build release ottimizzata; la build debug precedente scattava.
  Il confronto è soggettivo e non isola una singola causa. [Prove e limiti](verification/liquid-home-scroll-2026-10-26.md).
- [ ] Misurare la release su più schermate, temi e con mini-player; verificare il comportamento su altri dispositivi.

- [x] Materiale Liquid Android: dettaglio del backdrop leggermente maggiore e vetro scuro più distinguibile;
  confronto mirato sul POCO e gesto in chiaro sull'AVD. [Prove e limiti](verification/liquid-material-kit-2026-10-26.md).
- [ ] Benchmark release controllato e contrasto su tinte/copertine estreme; la linea intermittente resta non diagnosticata.

- [x] Lente Liquid: testi interi durante il trascinamento, bordo icone con rifrazione attenuata;
  prove mirate Android in chiaro/scuro e con movimento/trasparenza ridotti. [Dettagli](verification/liquid-foreground-2026-10-26.md).
- [ ] Prestazioni sul telefono, contrasto su copertine reali e runtime iOS per la modifica Liquid. Linea nel vetro osservata
  sul POCO, scomparsa dopo riavvio senza causa dimostrata: monitorare eventuali ricomparse.

- [x] Candidato `98f2155`: prova Liquid pressione/rilascio e trascinamento superata dopo la correzione
  del selettore di test; acquisite 18 schermate dei tre stili, con media sintetici in AVD isolato.
- [ ] Confronto completo con main, qualità della lente Liquid durante i gesti, leggibilità delle card Material,
  accessibilità, prestazioni su telefono e runtime iOS. I risultati non equivalgono a un'approvazione visiva.

[Revisione, prove e limiti](verification/platform-review-2026-10-26.md).

## Benvenuto: avanti e indietro — 26 ottobre 2026

- [x] Pulsante Indietro visibile nelle pagine successive alla scelta dello stile, nei tre temi; prima pagina senza spazio riservato.
  Ritorno separato da «Non ora» e Continua quando si rivisita la pagina con accesso già concesso.
- [x] Gate Android passato e percorsi avanti/indietro verificati nell’emulatore nei tre stili; controllo accesso già concesso
  e ritorno di sistema passato in Material. Permesso di nuovo negato e Welcome lasciato visibile.
- [ ] iOS, accessibilità estesa e accettazione del dialogo di permessi Android; la prova dello stato concesso usa ADB.

[Implementazione e prove](verification/welcome-navigation-2026-10-26.md).

## Audit frontend e gate Android - candidato del 25 ottobre 2026

- [x] Rivisti tre temi, design system, schermate condivise e widget sulla base `85266305abe8605e6c31bf183499579ba99d6cec`.
  Primo audit su 219 file verificati, seguito con snapshot completo per la build. Distinti sorgenti, compilazione e accettazione visiva.
- [x] Preparate correzioni locali di contrasto Liquid, focus/toggle, semantica player e pulsanti Material, didascalie su cover chiare,
  righe Miuix, tag adattivi, durata/menu album e altezza/riordino delle playlist. Nessuna nuova dipendenza.
- [x] Calcoli di contrasto, controllo XML e revisione incrociata dei sorgenti. Autore/committer noreply, nessuna pubblicazione remota.
- [x] Welcome dei tre temi su finestre basse e cover in uscita conservate, segmenti Liquid misurati, feedback tile album/cartelle,
  categorie vuote con recupero corretto e coppia Play/Shuffle adattiva. Cancellazione verticale Miuix e stati dei 12 comandi widget.
- [x] Reference Liquid Glass desktop valutata senza importare codice/asset o cambiare i coefficienti ottici. Nessuna nuova dipendenza.
- [x] SDK/JDK installati e gate Android del codice `44f05c55` passato. Report di 1060 test core +36 design system senza fallimenti,
  riutilizzati nell'ultimo gate. Lint 0 errori/18 avvisi identici al primo candidato. APK debug, firma e risorse compilate verificati.
- [ ] QA nativa bloccata qui: due tentativi senza KVM, frame neri e ANR dei servizi Android prima dell'avvio dell'app.
  Il secondo è stato fermato dopo 11,17 minuti. Restano matrice testo grande/chiaro-scuro, gesti, launcher, TalkBack/RTL,
  font non lineare Android 14+, performance su telefono e runtime iOS.

[Primo audit](verification/frontend-source-audit-2026-10-25.md) e
[seguito con patch cumulativa, build e limiti](verification/frontend-native-followup-2026-10-25.md).

## Pacchetto iOS — 25 ottobre 2026

- [x] Workflow privato macOS e script per una vera app iPhone arm64, impacchettata come IPA non firmata per firma successiva.
  Checkout senza musica/reference, permessi minimi e artifact limitati a tre giorni; nessun certificato nella CI.
- [x] Prima build Xcode Release riuscita e IPA scaricata/verificata (Mach-O arm64 iPhoneOS, ZIP, checksum,
  sette icone alternative e 88 risorse Compose). Prima build sul branch `build/ios-ipa-2026-10-25`; workflow, script e
  aggiornamenti successivamente integrati in `main` su richiesta dell’utente, senza riscrivere la cronologia.
- [ ] Firma/installazione e runtime iPhone. Il player iOS rimane una demo muta; nessuna nuova funzione audio implicata dalla build.

[Procedura, stato e limiti](build-ios-ipa.md).

## Varianti icona app — 25 ottobre 2026

- [x] Sei scelte nelle impostazioni dei tre stili: Automatica, Liquid Glass, Material Glass, Miuix, Viola e Notte;
  otto asset concreti con glifo comune. Viola predefinita e compatibilità di preferenze, reset e backup conservati.
- [x] Automatica segue stile/aspetto dell’app e modalità Sistema; alias Android differiti allo stop di tutte le Activity,
  bridge UIKit pubblico con capability gate, serializzazione e aggiornamento al ritorno in primo piano.
- [x] Anteprime reali compatte nelle sei opzioni del selettore. Android: Liquid/Material/Miuix usano la palette del telefono,
  con finiture distinte; launcher e anteprima condividono le risorse native. Provato un cambio blu → verde, tre stili scuri
  e tre stili chiari con la seconda palette; Viola/Notte fisse. Preferenze, icona e palette originali ripristinate.
- [x] Gate dinamico Android (lint 0 errori / 18 avvisi) e shared iOS Arm64 passati; iOS mantiene palette incluse e tinta Home di sistema.
- [x] Generatore unico: 99 output deterministici su due esecuzioni, 22 derivati legacy identici; sette cataloghi alternativi iOS.
- [x] 1060 test core, build/lint Android (0 errori, 18 avvisi) e shared iOS Arm64 passati; sei opzioni controllate e
  cambio Automatica → Miuix scuro verificato su emulator-5556, con un solo alias e applicazione differita. Preferenze e icona originali ripristinate.
- [x] Asset compilati nella successiva build Xcode/IPA, sette icone alternative verificate nel bundle.
- [ ] Firma/installazione e prova iPhone aperte; nessuna verifica runtime iOS.

[Prove e limiti](verification/app-icon-variants-2026-10-25.md). Gli aperti dell’audit UI seguente restano invariati.

## Chiusura dell’audit — 25 ottobre 2026

La matrice estesa è stata fermata per contenere i tempi dopo il riscontro dell’utente. Le modifiche implementate e le prove residue restano distinte.

- Rivisti i sei profili normali e le sei ricatture dei pannelli/contrasti. Miuix conserva il grigio dell’app, RGB 16/16/17; Material rende scorrevole la riga azioni con Importa M3U.
- **Verifica finale mirata superata:** titolo Miuix compatto centrato, ritorno al titolo grande e ricerca con focus/IME al 150%, in chiaro/scuro; apertura M3U Material e dettagli sintetici leggibili nei due aspetti. Nessuna importazione o ripristino confermati.
- Gate Android debug/release e shared iOS Arm64 riuscito; lint 0 errori / 18 avvisi. Debug finale `307b7cc…` installato e avviato su `emulator-5556`; release `137300…` firmata Debug solo per QA. Artefatti ispezionati, cinque fingerprint grafici e Playback identici alla base.
- Preferenze originali ripristinate con verifica esatta dei byte prima dell’avvio; font 1.0, locale originale `[]`, IME 0 e display originale verificati. MainActivity lasciata visibile. Commit locali noreply, nessun push.
- **Aperti:** completamento font150 (136/138 acquisizioni; alias Welcome/alcuni footer e review Material scuro incompleti), Square e confronto release accoppiato. Il driver Square usava una descrizione assente della maniglia; staging diretto Coda/Testi da rivalutare col percorso reale Artwork → tab. Nessuna certificazione Square o FPS. Hardware audio, TalkBack e runtime iOS restano aperti.

## Audit UI e prestazioni — 25 ottobre 2026

- [x] Acquisiti e rivisti i sei profili normali, conservando path/SHA delle sorgenti effettivamente osservate. Le successive ricatture correttive e i gap residui sono distinti nella chiusura sopra.
- [x] Ottimizzata l’aggregazione diretta di `ListeningStats.compare`: 84 confronti differenziali esatti in ciascuno di otto fork; CPU mediana ridotta nelle quattro celle sintetiche da 609/1000 brani e allocazioni inferiori in ogni coppia misurata. Scope di navigazione Material: mediana 520 → 40 chiamate; self time di tutti gli scope 102,755 → 44,717 ms per protocollo. Sono misure host/scope, non FPS.
- [x] Implementati grigio Miuix coerente con l’app, gruppi e titoli HyperOS adattivi con icone originali, header Back e logo allineati, testi EN/IT più brevi, righe statistiche uniformi e Backup iniziale compatto. Nessuna nuova dipendenza o riduzione di qualità grafica.
- [x] Corretto il remount del player da CompositionLocal condizionale; tre cicli reali Main passati prima dell’ultimo ritocco Back. Corretto il livello finestra dei pannelli locali Liquid/Material preservando motion, focus e ritorno annidato; correzioni di contrasto applicate.
- [ ] QA residua: limiti font 150% e Square estesa interrotta, controlli nativi non eseguiti; non bloccano la dichiarazione di implementazione. Gate finale compilazione passato, prove finali mirate superate.
- [x] Verifiche finali mirate Miuix/M3U e ripristino degli originali completati.
- [ ] Confronto release accoppiato non eseguito: restano le sole misure host/scope già validate.
- [ ] Hardware Bluetooth/USB, TalkBack e runtime iOS: aperti, senza inferenza dalle prove dell’emulatore o dalla compilazione.

[Report con misure e limiti](verification/ui-performance-audit-2026-10-25.md) · [Direzione HyperOS](design/hyperos-settings-2026-10-25.md) · [Densità e verifiche](verification/settings-density-2026-10-25.md). Nessun push in questo incremento.

## Sequenza Poweramp richiesta — 22 ottobre 2026

Una funzione per incremento, senza nuove dipendenze. Il 22 ottobre 2026 l’utente ha autorizzato la pubblicazione dei commit su `main` della repository privata; le verifiche native ancora aperte restano tali.

| Ordine | Funzione | Stato |
|---|---|---|
| 1 | Dissolvenze separate di pausa/ripresa, stop e seek | Implementate su Android; gate automatico e probe POCO passati. Tre stili controllati in scuro; ascolto, matrice accessibilità e motore iOS restano aperti. [Verifica](verification/transport-fades-2026-10-22.md) |
| 2 | ReplayGain: preamplificazione e limitatore | Implementati su Android con attivazione esplicita; gate e probe PCM/Media3 POCO passati. [Verifica](verification/replaygain-processing-2026-10-22.md) |
| 3 | Bilanciamento, stereo expand, tempo e riverbero | Implementati su Android; gate e probe PCM/Media3 POCO passati, QA visiva parziale. [Verifica](verification/audio-effects-2026-10-22.md) |
| 4 | EQ: bassi/alti e bande configurabili | Implementati su Android: 5/10/15/31 bande, curve conservate per formato/uscita. Gate e probe PCM/Media3 POCO passati; pulsanti Liquid confermati leggibili dall’utente, QA visiva restante aperta. [Verifica](verification/equalizer-tuning-2026-10-22.md) |
| 5 | Focus: abbassamento e ripresa dopo chiamata | Implementato su Android: volume 10/20/50% o pausa, riprese focus/chiamata indipendenti. Gate e otto probe POCO passati; prova di chiamata reale sospesa su richiesta dell’utente. [Verifica](verification/audio-focus-2026-10-22.md) |
| 6 | Cuffie: ripresa cavo/BT e filtro comandi | Implementati su Android; gate, nove probe e regressioni comandi esterni POCO passati. Preparazione Bluetooth confermata; prova fisica interrotta su richiesta dell’utente, cavo USB non disponibile. [Verifica](verification/headphone-controls-2026-10-22.md) |
| 7 | Cambio categoria dal player e stelle | Implementate su Android; gate verde, QA nativa e approvazione visiva aperte. [Verifica](verification/rating-cambio-categoria-2026-10-27.md) |
| 8 | Brani lunghi: override cartella/playlist | Implementati su Android; gate verde, QA nativa aperta. [Verifica](verification/resume-overrides-2026-10-27.md) |
| 9 | Ricerca e download copertine | Implementati su Android con provider iTunes e opt-in; nessuna richiesta HTTP reale eseguita. [Verifica](verification/copertine-online-2026-10-27.md) |
| 10 | Notifica e schermata di blocco | Implementate su Android (content intent, icona, sottotitolo); runtime non provato. [Verifica](verification/notifica-lockscreen-2026-10-27.md) |
| 11 | Font e intensità dello sfondo sfocato | Implementate su Android; gate verde, QA nativa e approvazione visiva aperte. [Verifica](verification/aspetto-scala-blur-2026-10-27.md) |
| 12 | Scrobbling Last.fm | Implementato su Android con chiavi utente e coda persistente; nessuna chiamata reale eseguita. [Verifica](verification/lastfm-scrobbling-2026-10-27.md) |

Esclusi: resampler, dither, USB esclusivo, bit-perfect, DSD, skin e visualizzazioni.
iOS continua a usare il player demo muto: la compilazione condivisa e i tre look non provano
una riproduzione iOS. Le parti native Android e le prove hardware sono dichiarate separatamente.

## Polish generale UI — 24 ottobre 2026

- [x] Mappati i flussi principali e secondari; titoli album/cartelle e fissati Material più leggibili, CTA raccolte/condivisione misurate, riepiloghi compatti quando le colonne non entrano. Nessuna riga vuota aggiunta per il pin o per allineare i controlli.
- [x] Trasporto Material simmetrico su finestra stretta; segmenti con label integre e selezione visibile; corretto il testo bianco sul riquadro chiaro delle card.
- [x] Gate Android e campioni nativi nei tre temi, testo 150% e riepiloghi a 320 dp/200%; snapshot originali ripristinati. [Direzione](design/ui-polish-2026-10-24.md) · [Prove e limiti](verification/ui-polish-2026-10-24.md).
- [ ] Approvazione visiva, matrice completa accessibilità/chiaro-scuro e verifica release sul telefono.

## Menu del brano e suoni di sistema — 23 ottobre 2026

- [x] Cinque azioni frequenti nel primo livello; Altro, Artisti e Usa come conservano i comandi precedenti senza sovrapporre più menu.
- [x] Android: conferma per suoneria e suono sveglia predefiniti, copia separata verificata, permesso speciale esplicito e nessuna applicazione automatica al ritorno.
- [x] Gate Android e compatibilità shared iOS Arm64; probe con IO MediaStore reale e impostazioni simulate, sei casi passati, suoni reali invariati.
- [x] Menu controllato nei tre stili chiaro/scuro; Back annidato Miuix corretto, testata Material su una riga anche con font 150%, ritorno dai permessi senza Apply. Preferenze originali ripristinate.
- [ ] Applicazione reale del default/ascolto chiamata-sveglia e comportamento OEM su telefono; runtime iOS non supportato da questa funzione.

[Ambito, verifiche e limiti](verification/track-menu-default-sounds-2026-10-23.md). Ogni applicazione riuscita conserva una nuova copia: nessuna deduplicazione o cancellazione automatica dei suoni precedenti.

## Liquid e Miuix — composizione del 23 ottobre 2026

- [x] Liquid: comandi Home compatti, singola raccomandazione/fissato in riga, ricerca e scope con target 44 dp e testo adattivo; direzione editoriale con metadati esterni.
- [x] Miuix: ruoli tipografici nativi, categorie compatte, fissato singolo in card e comandi playlist come pulsanti nativi; conservati InputField, query/IME e tab nativi.
- [x] Alone della navbar Miuix: esclusa l’ombra esterna in scuro; vetro e bordo ottico conservati. Il contorno blu netto dell’immagine utente non è stato riprodotto nell’AVD corrente.
- [ ] Approvazione visiva, TalkBack/RTL completi, stabilità e prestazioni release sul telefono, runtime iOS.

[Direzione e confini](design/liquid-miuix-composition-2026-10-23.md) · [Gate, prove e limiti](verification/liquid-miuix-composition-2026-10-23.md).

## Spaziatura delle card impostazioni — 23 ottobre 2026

- [x] Mappati i contenitori delle pagine principali e ausiliarie; margine minimo 8 dp applicato nel wrapper comune delle card indipendenti, incluso ReplayGain. Margini di effetti/Coda normalizzati; gruppi continui preservati.
- [x] Gate Android e verifica visiva nei tre temi in scuro, Miuix al 150%; confronto ReplayGain prima/dopo 0→8 dp, valori originali ripristinati. [Mappa, prove e limiti](verification/settings-card-spacing-2026-10-23.md).
- [ ] Approvazione visiva e controlli su telefono/accessibilità completa.

## Gruppi audio e Interruzioni — 23 ottobre 2026

- [x] Gruppi continui nei tre temi per Interruzioni e Pausa/Stop/Seek; valore compatto con picker per10/20/50% o Pausa, testi EN/IT abbreviati. Nessuna modifica al motore audio.
- [x] Gate Android e compilazione condivisa iOS; verifica UI e persistenza nell’emulatore, master disattivato e testo grande. [Prove e limiti](verification/interruptions-ui-2026-10-23.md).
- [ ] Approvazione visiva, telefono, accessibilità completa e runtime iOS.

## Aspetto Liquid e Miuix — 23 ottobre 2026

- [x] Quattro righe compatte senza anteprime: gruppo Liquid con separatori e spunte; gruppo e selettori Miuix nativi. Valori adattivi, note solo al tocco, nessuna sezione aggiunta.
- [x] Gate Android e compilazione condivisa iOS; scelte persistite, ricerca/Back, testo150, feedback contenuto e passaggi tra stili provati nell’emulatore. Preferenze originali ripristinate. [Direzione](design/liquid-miuix-appearance-2026-10-23.md) · [Prove e limiti](verification/liquid-miuix-appearance-2026-10-23.md).
- [ ] Approvazione visiva, telefono, accessibilità completa e runtime iOS.

## Sistema Material — 23 ottobre 2026

- [x] Feedback di pressione ritagliato al controllo: corretto l’arco che invadeva righe vicine, riprodotto e confrontato prima/dopo nel selettore e nell’indice. [Prove e limiti](verification/material-feedback-bounds-2026-10-23.md).

- [x] Fondo generale e pagine raccolta in scuro neutro `#111111`; accenti dinamici, player e modalità chiara conservati. [Verifica](verification/material-neutral-2026-10-23.md).
- [x] Estensione a Libreria e Cerca: categorie compatte, singolo fissato in riga, renderer delle liste Material autonomo, campo con focus esplicito e filtri con target 48 dp. Nessun cambiamento a ricerca/dati/audio. [Verifica](verification/material-library-search-2026-10-23.md).
- [x] Dopo il feedback «non vedo cambiamenti», revisione della composizione: Home con Shuffle All compatto e titoli più leggibili, navbar con tab in linea e bolla primaria, Impostazioni a gruppi continui più densi. L’intervento precedente sui token non equivale ad approvazione visiva. [Prove e limiti](verification/material-visible-2026-10-23.md).
- [x] Tipografia, forme per ruolo, motion condiviso e feedback focus/hover; integrazione in Home, Impostazioni e navbar conservando bolla e colori del telefono. [Direzione](design/material-system-2026-10-23.md).
- [x] Gate Android e compilazione condivisa iOS; confronto emulatore chiaro/scuro, testo 150%, focus, gesti e fallback solido. Crash QEMU e recupero senza wipe documentati, preferenze ripristinate. [Verifica e limiti](verification/material-system-2026-10-23.md).
- [ ] Approvazione visiva, stabilità/performance release sul telefono, hover reale e accessibilità completa.

Il feedback successivo dell’utente segnala identità Material ancora discontinua: i componenti autonomi non coprono tutti gli overlay e le testate. La chiusura dei gate tecnici sopra non equivale a una composizione Material approvata.

- [x] Menu, info, prompt e pannelli audio Material autonomi: palette del tema, gruppi tonali, metadati di lettura, prompt centrato e CTA centrata. Conferma suoneria/sveglia abbreviata nei tre stili. [Verifiche e limiti](verification/material-panels-2026-10-23.md).
- [ ] Valutare le testate album e gli altri consumer Material ancora ereditati da Liquid, mantenendo colori dinamici, accessibilità e bolla richiesta. Non rifatti nell’incremento dei pannelli.

## Impostazioni Material — rework del 23 ottobre 2026

- [x] Indice e tutte le pagine preferenze collegati al sistema Material: gerarchia, gruppi, controlli e azioni coerenti; Aspetto con quattro righe e alternative testuali al tocco, senza anteprime stilizzate; Coda con selettori compatti.
- [x] Aspetto Material rifinito dopo il feedback: stile attivo tonale, icone originali e righe più compatte; nessuna anteprima o sezione aggiuntiva.
- [x] Ricerca, ancore, bozza millisecondi, capability e preferenze conservati; fallback degli altri stili protetti. [Direzione](design/material-settings-2026-10-23.md) · [Prove e limiti](verification/material-settings-2026-10-23.md).
- [ ] Approvazione visiva, telefono, accessibilità completa, tablet e runtime iOS.

## Navbar Material — 22–23 ottobre 2026

- [x] Su richiesta utente, bolla tonale che avvolge icona e label, trascinabile e con volume/sollevamento. Prototipo piatto rivisto dopo il feedback negativo; gate Android e confronto emulatore chiaro/scuro passati. [Verifica e limiti](verification/material-bubble-2026-10-23.md).

- [x] Rework con anatomia M3 Expressive: indicatore dell’icona, label separata, ruoli secondari dinamici, feedback locale e superficie flottante più compatta. Gate Android, tre tab, chiaro/scuro e testo al 150% controllati nell’emulatore. [Verifica e limiti](verification/material-navigation-rework-2026-10-22.md).
- [ ] Conferma visiva dell’utente, verifica dei colori e delle prestazioni release sul telefono, accessibilità completa.

## Rifinitura visiva Liquid — 22 ottobre 2026

- [x] Ricostruzione Liquid dopo il rifiuto del primo confronto: scena di icone/testo campionata nella lente, materiale distinto fra riposo/pressione, celle compatte e anteprima al tocco. Cerca e ponte conservati. [Fonte, prove e differenze residue](verification/liquid-navigation-scene-2026-10-22.md).
- [ ] Approvazione visiva della ricostruzione da parte dell’utente; verifica release su telefono ancora aperta.

- [x] Primo tentativo, superato dalla ricostruzione sopra dopo il feedback negativo: selezione Liquid più piatta e neutra, etichette più leggere e salto attenuato dalla reference SukiSU; Cerca separata conservata. [Verifica e differenze](verification/liquid-sukisu-selection-2026-10-22.md).

- [x] Feedback utente applicato: navbar Liquid più compatta (272×56 dp, adattiva), lente meno ingombrante,
  selezione integrata nella cattura comune e risposta cromatica sul bordo. Confronto circoscritto e limiti:
  [report](verification/liquid-compact-2026-10-22.md).
- [x] Home: singolo anniversario/ricordo in riga orizzontale nei tre stili, senza cambiare i criteri della sezione.
  [Verifica](verification/single-anniversary-layout-2026-10-22.md).

- [x] Prototipo Android a superficie ottica unificata: capsula/ponte/Cerca condividono distanza, normali,
  rifrazione e luci. Shader originale tramite Haze, senza codice GPUI/Apple importato. Gate Android e
  compilazione iOS con fallback passati; confronto GPU circoscritto e crash QEMU documentati.
  [Implementazione e limiti](verification/unified-liquid-navigation-2026-10-22.md).
- [ ] Stabilità e qualità release sul telefono prima di considerare concluso il nuovo renderer; iOS resta sul materiale precedente.

- [x] Bordo e riflessi di navbar, lente e ponte calibrati con codice originale; confronto prima/dopo
  sull’emulatore in chiaro/scuro, senza nuove dipendenze o geometria diversa.
- [ ] Validazione release su telefono e accessibilità completa. [Ambito e prove](verification/liquid-navigation-lighting-2026-10-22.md).

## Fase visibile — funzioni raggiungibili e frontend coerente

La [matrice aggiornata Poweramp → Songlass](research/poweramp-gap-analysis-2026-10-21.md)
separa ciò che è presente e accessibile, presente ma nascosto/incompleto, assente e dipendente
da architettura o hardware. Il primo gruppo scelto valorizza EQ, profili per uscita,
ReplayGain, crossfade e coda già implementati. Il salvataggio dei prossimi brani è un nuovo
flusso Songlass: non viene attribuito a Poweramp un comando che le catture non dimostrano.

### V1 — Player, Audio e coda: implementato, verifica nativa aperta

- [x] **Audio nel player:** riepilogo File sorgente → Elaborazione → Uscita selezionata,
  con dettagli esistenti e valori non osservabili espliciti. Collegamenti a EQ, profili,
  ReplayGain e passaggi tra brani; Indietro torna al player e alla pagina di provenienza,
  anche dopo la navigazione annidata in AutoEQ. Nessun nuovo motore o promessa audio.
- [x] **Utility leggibili:** Timer con stato, Testi, Coda e Altro restano raggiungibili
  in tutte le pagine del player. Griglia adattiva e controlli misurati alla propria altezza,
  con scorrimento quando lo spazio non basta. Ruoli e nomi accessibili per le nuove azioni.
- [x] **Coda comprensibile:** distingue aggiunte temporanee e continuazione della raccolta;
  mostra conteggi, durata nota, indisponibilità e regole di ripetizione. Riordino e rimozione
  restano nel rispettivo segmento, con azioni accessibili e recupero dagli stati vuoti.
- [x] **Salva i brani in coda:** revisione dei prossimi brani, escluso quello corrente;
  ordine della selezione congelato, duplicati/indisponibili dichiarati, identità dei file e
  accesso alla libreria rivalidati alla conferma. Nome, esito e Apri playlist nello stesso
  percorso, senza interrompere il player al salvataggio.
- [x] **Tre composizioni:** Liquid con gruppi inset e separatori; Material con gruppi
  tonali, percorso numerato, utility connesse e colori del telefono; Miuix con pannello,
  righe e pulsanti nativi della dipendenza esistente. I contratti approvati di Cerca,
  ponte, gesti, minimizzazione e morph copertina restano nel codice.
- [x] **Correzione necessaria al flusso:** conferma creazione/rinomina playlist prima
  della chiusura del prompt; controlli di identità, annullamento e restore preservati.
- [x] **Ricerca applicata:** 14 immagini private, URL/versioni/provenienza e principi
  in [references](../references/platform-study-2026-10-21/README.md). Nessun asset copiato
  nell'app; nessuna nuova dipendenza. Home, libreria, mini player, navbar e impostazioni
  esaminati nel contesto, senza avviare una riscrittura indiscriminata.
- [x] **Gate automatico:** 891 core /115 suite +36 design system /4 suite, zero
  fallimenti/errori/skipped; lint 0 errori /19 warning; Android debug e shared iOS Arm64.
  Gate incrementale offline; 22 probe JVM sullo stato reale e 12 asserzioni del sorgente
  separati. [Report, condizioni e hash](verification/player-discovery-2026-10-21.md).
- [ ] **Verifica nativa V1:** sei combinazioni Liquid/Material/Miuix × chiaro/scuro,
  testo grande, TalkBack, Riduci movimento/trasparenza, tastiera e flussi completi.
  Installare conservando i dati e registrare SHA del commit/APK effettivamente provato.
- [ ] **Continuità visiva:** confronti prima/dopo e fotogrammi intermedi mini player ↔
  player, ritorno dalle impostazioni e passaggio Audio/dettagli. Il nuovo layout misura
  i controlli in un solo passaggio, ma nessun fotogramma nativo corrente è stato ottenuto.

**Stato del runtime:** `adb devices` è vuoto e KVM/GPU non sono disponibili. Il precedente
AVD senza accelerazione aveva prodotto ANR di sistema e dell'app: non viene riutilizzato
come prova del candidato corrente. Non sono dichiarate verificate qualità sonora,
fluidità o fedeltà visiva. Le checklist native e hardware degli otto blocchi restano aperte.

### Prossimi risultati visibili, senza duplicare il dominio

| Ordine | Risultato | Criterio per completarlo |
|---|---|---|
| V1 — completamento nativo | Convalidare e rifinire i nuovi percorsi sul dispositivo | Matrice sei aspetti, testo grande, preferenze accessibilità, ritorni e morph documentati sul commit esatto |
| V2 — contenuti lunghi | Rendere più scopribili ripresa per traccia e segnalibri già esistenti | Accesso contestuale nel player, posizione e recupero comprensibili, nessun nuovo repository di segnalibri |
| V3 — libreria quotidiana | Affinare Home/libreria e accessi a categorie/filtri già disponibili | Scegliere problemi riproducibili dalla matrice e dalle prove native; evitare nuove card o sottopagine senza un compito preciso |

Questi ultimi due gruppi sono **priorità proposte, non implementazioni dichiarate**.
Ripresa per cartella, rating, salto fra categorie e Last.fm sono ora implementati negli incrementi
del 27 ottobre descritti sopra, con QA nativa ancora aperta. I DSP specializzati restano da valutare;
non sono necessari per completare V1.

## Base storica dopo la seconda fase

I contratti implementabili degli **otto blocchi** sono integrati. Dopo il blocco 8 è stato
eseguito un audit distinto, con **14 incrementi correttivi**, review indipendenti e regressioni
ripetute. Il gate finale pulito, senza build cache, passa **879 test core / 114 suite e 36 test
design system / 4 suite**, zero fallimenti/errori/skipped; lint **0 errori / 19 warning**,
shared iOS Arm64, APK debug e release minificata APK/AAB. Le **29 prove JVM del vero AppGraph**
passano sullo stesso identico core compilato. Prove, hash e commit nel
[rapporto finale](verification/roadmap-final-verification-2026-10-21.md).

| Blocco | Implementazione e prova automatica alla chiusura della seconda fase | Runtime / hardware |
|---|---|---|
| 1 — Ricerca impostazioni | Implementata; navigazione/focus riesaminati, gate finale passato | UI, tastiera, testo grande e TalkBack nei tre stili ancora aperti |
| 2 — Riproduzione | Transizioni, intenti concorrenti, focus/Stop corretti; contratti core verificati | Overlap Media3, ascolto e uscite fisiche non verificati |
| 3 — Ripresa e segnalibri | Diff originario riparato; identità, due tracce, restore e mutazioni verificati | Activity/process death, UI e backup Android reali aperti |
| 4 — Coda temporanea | Ordine, ritorno, shuffle/repeat e slot verificati; stato temporaneo di sessione | UI/Auto/audio aperti; nessuna promessa di ripristino esatto dopo process death |
| 5 — Informazioni audio | File/elaborazione/uscita separati; valori ignoti espliciti | Aggiornamento e dati di uscite reali da verificare |
| 6 — Audio per uscita | Profili/fallback, import e persistenza EQ verificati; reconnect annullabile | Bluetooth/USB/cuffie, volume e qualità sonora aperti |
| 7 — Libreria/statistiche | Organizzazione, identità, playlist/testi e conteggi implementati; misure JVM | Sei combinazioni visive, librerie grandi e persistenza Android aperte |
| 8 — Consolidamento | Policy backup, recupero tag, licenze, gate e packaging verificati | QA nativa e prerequisiti personali/store ancora necessari |

**Non è dichiarata conclusa la certificazione nativa del prodotto.** Il solo tentativo AVD
è stato fermato dopo ANR di sistema e dell'app; causa dell'ANR Songlass non isolata. Nessuna
schermata Songlass utilizzabile, prova su hardware o esecuzione iPhone è stata ottenuta.
Le cifre riportate nelle sezioni seguenti sono le **milestone storiche dei singoli blocchi**,
non conteggi da sommare né prove della UI corrente. Le caselle native aperte restano tali.

## Base già disponibile

Non ripartire da queste funzioni come se mancassero:

- Android: riproduzione locale Media3, gapless, ReplayGain, crossfade, timer, volume,
  notifica, lock screen, Android Auto, widget e comandi cuffie.
- EQ grafico/parametrico, import e catalogo AutoEQ, profili EQ per uscita.
- Playlist personali, M3U/M3U8, regole intelligenti avanzate, Home personalizzabile e backup.
- Filtri della libreria, più artisti, statistiche con grafici e «In questo giorno».
- Editor tag/copertine Android; testi Enhanced LRC/TTML, AMLL facoltativo nelle impostazioni,
  fallback LRCLIB e card di condivisione.
- Liquid Glass, Material Glass con colori del telefono, Miuix; impostazioni organizzate in sottopagine.
- Crossfade personalizzato in ms già presente nel codice: `0` oppure `250–12000` ms.
  Salvataggio esatto di `1250`, annullamento, rifiuto di `249`, preset e disattivazione verificati
  in Miuix sull’emulatore; compilazioni Android/lint/core/shared iOS passate.
  Il controllo visivo dedicato di quel nuovo campo negli altri due look resta aperto.
  Evidenze locali: `/home/chara/Work/songlass-crossfade-ms-2026-10-20/`.

«Disponibile» non significa verificato su ogni dispositivo. Le verifiche ancora aperte sono in fondo.

## Ordine storico degli otto blocchi

| Priorità | Blocco | Risultato per l’utente |
|---|---|---|
| 1 | Ricerca nelle impostazioni | Trovare subito un controllo senza ricordarne la sottopagina |
| 2 | Riproduzione: controlli precisi | Millisecondi comodi, transizioni manuali distinte dalle automatiche |
| 3 | Contenuti lunghi e segnalibri | Riprendere ogni traccia dal punto giusto |
| 4 | Coda temporanea | Ascoltare aggiunte e poi tornare alla raccolta precedente |
| 5 | Informazioni audio reali | Capire file, elaborazione e uscita senza indicazioni ingannevoli |
| 6 | Opzioni audio per uscita | Vedere e gestire chiaramente cosa viene applicato al dispositivo |
| 7 | Libreria e statistiche configurabili | Più controllo su organizzazione e criteri di ascolto |
| 8 | Consolidamento Android e pubblicazione | Trasformare le verifiche mirate in una build distribuibile |

Il **blocco 1 è implementato**; verifiche e limiti sono nel
[report della ricerca impostazioni](verification/settings-search-2026-10-20.md).
Il **blocco 2 è implementato** nelle parti descritte sotto; verifiche e limiti sono nel
[report dei controlli e delle transizioni](verification/playback-transitions-2026-10-20.md).
Il **blocco 3** è stato corretto e verificato sul diff integrato: **470 test core passati**,
lint Android senza errori (17 warning), shared iOS Arm64 e APK debug compilati.
La QA nativa resta distinta e aperta: vedi [report](verification/track-resume-bookmarks-2026-10-21.md).
Il **blocco 4 è implementato e verificato nel core**: 516 test passati, lint senza errori,
shared iOS Arm64 e APK debug compilati. Il [report](verification/temporary-queue-2026-10-21.md)
separa i contratti automatici dalla QA nativa bloccata. I **blocchi 5–6 sono implementati nelle parti verificabili senza hardware**: 553 test,
lo stesso gate completo e APK debug. Il [report audio](verification/audio-path-output-2026-10-21.md)
distingue dati osservati, contratti, correzioni concorrenti e prove native aperte.
Il **blocco 7 è implementato e verificato automaticamente**: 648 test / 78 suite, zero errori
lint, shared iOS Arm64 e APK debug. Il [report libreria](verification/library-options-2026-10-21.md)
distingue funzionalità, migrazioni, correzioni, misure JVM e limiti nativi.
Il **blocco 8 è implementato nelle parti eseguibili senza hardware o credenziali del titolare**:
675 test / 84 suite, lint senza errori, shared iOS Arm64 e APK debug/release + AAB compilati.
Artifact minificati ispezionati: licenze, esclusioni backup, assenza di materiale privato/debug
e allineamento statico 16 KiB verificati. Firma di produzione, input del titolare e QA nativa
restano aperti. L'audit complessivo obbligatorio è stato poi eseguito nelle parti disponibili,
con 14 incrementi e la regressione finale descritta sopra.
La QA nativa ancora aperta dei blocchi 1–2 resta tracciata separatamente e non è dichiarata superata.
Nuove dipendenze richiedono conferma. Per questa continuazione l’utente ha autorizzato commit e push
diretti su `main` della repository privata, con autore e committer GitHub noreply, dopo controlli
e revisione del diff. Nessun force-push, riscrittura della cronologia o cambio di visibilità.
iOS reale resta rimandato per scelta dell’utente.

## 1. Ricerca nelle impostazioni

**Stato:** implementato e compilato; validazione UI ancora aperta. Il tentativo su AVD senza
accelerazione ha incontrato timeout di sistema e dell’app prima di poter verificare la ricerca.

- [x] Indice locale di 24 destinazioni e controlli, con titoli, sinonimi italiani/inglesi e percorso
  (19 iniziali, transizione manuale nel blocco 2, ripresa e soglia nel blocco 3,
  regola ascolti e layout album nel blocco 7).
- [x] Risultati che aprono la pagina corretta, portano al controllo ed evidenziano brevemente il bersaglio.
- [x] Valori correnti leggibili; gestire ricerche vuote/senza risultati e disponibilità AMLL per piattaforma.
- [x] Stato e Indietro prevedibili: tornare ai risultati senza perdere ricerca e posizione della lista.

**Criterio di chiusura:** ricerche come «ms», «crossfade», «cuffie», «testi» e «normalizzazione»
portano al controllo disponibile nei tre stili; nessuna chiamata di rete o modifica delle preferenze
quando si cerca o si apre un risultato. Etichette grandi e lettore di schermo mantengono il contesto.

Le prove native nei tre stili, con testo grande e lettori di schermo, restano necessarie per chiudere
il blocco. Il report contiene la checklist e il limite osservato durante il tentativo di verifica.

## 2. Riproduzione: controlli precisi e transizioni

**Stato:** implementato; 438 test core passati, lint Android senza errori, shared iOS Arm64
e APK debug compilati. Dettagli e limiti nel
[report dedicato](verification/playback-transitions-2026-10-20.md). La chiusura completa richiede
ancora verifica UI nativa e ascolto su hardware reale.

- [x] Editor compatto nella pagina Riproduzione, con valore/unità espliciti, tastiera numerica,
  Salva/Annulla e preset che modificano soltanto la bozza. Riutilizza i campi dei tre look.
  Accetta esattamente `0` oppure `250–12000` ms; Indietro annulla prima di lasciare la pagina.
- [x] Transizione automatica distinta dal cambio manuale (Avanti/Indietro, coda e raccolta).
  Durata manuale indipendente, disattivata per default; vecchio valore automatico e backup v1 conservati.
- [x] Alla milestone originaria i fade separati erano rinviati. Il rinvio Android è superato
  dall'incremento 1 del 22 ottobre: rampe cancellabili per pausa/ripresa, stop e seek;
  interruzioni di sistema immediate. [Evidenze e limiti](verification/transport-fades-2026-10-22.md).
- [x] Esito dell’ultimo tentativo e motivi di esclusione leggibili. Il piano applicato non viene
  presentato come durata acustica misurata. Conservati i percorsi gapless e Ripeti uno.
- [x] Generazioni degli eventi per ignorare fine/avanzamento obsoleti dopo un comando manuale;
  nessun secondo avanzamento emesso dal cambio manuale. Al massimo due voci, preparazione entrante
  ferma fino all’avvio, durata in corso stabile e timeout/cancellazione della preparazione.
- [ ] Verifica UI nativa nei tre look, chiaro/scuro, tastiera, testo grande e lettori di schermo.
- [ ] Verifica dell’overlap nativo e ascolto su hardware reale, inclusi focus, comandi esterni,
  pause/seek/skip rapidi, EQ/ReplayGain, uscite Bluetooth/USB e assenza di click introdotti.

**Criterio di chiusura:** valori esatti conservati; default esistenti mantenuti nella migrazione;
nessun doppio avanzamento della coda, click introdotto, perdita di EQ/ReplayGain o cambio inatteso
alla pausa/seek. Test mirati del core e dell’overlap, poi ascolto su hardware reale prima di dichiarare
la qualità audio invariata. Nessuna promessa di durata al singolo ms basata sul solo valore salvato.

## 3. Contenuti lunghi e segnalibri

**Stato (21 ottobre 2026, verifica integrata):** implementato e corretto; **470 test core
passati**, lint Android senza errori (17 warning), shared iOS Arm64 e APK debug compilati.
QA UI nativa, processo Android e prove audio su hardware ancora aperti. Dettagli, regole e limiti nel
[report del blocco 3](verification/track-resume-bookmarks-2026-10-21.md).

- [x] **Implementato nel core:** ripresa persistente per singola traccia, disattivata per default,
  separata dalla ripresa dell'ultima raccolta Android; soglia 1/5/10/20/30/60 minuti,
  predefinita a 10 minuti. Punti indipendenti salvati per identità di file.
- [x] **Implementato nella UI:** ±10 secondi soltanto quando la durata supera la soglia;
  Avanti/Indietro restano intatti. Etichette accessibili e stringhe italiane/inglesi.
- [x] **Implementato nel core e nella UI:** più segnalibri per traccia con posizione e titolo
  facoltativo, apertura, rinomina ed eliminazione, accessibili dalla traccia e dalla libreria,
  inclusi i riferimenti temporaneamente non disponibili.
- [x] **Implementato:** nuovi record ammessi nel backup esistente v1, preview/contatori,
  restore e riconciliazione conservativa. Non associare mai un punto al solo ID MediaStore.
- [x] **Implementato:** fine brano/riavvio volontario azzerano il punto; avanzamento
  automatico non applica il punto eventualmente salvato del successivo; cambiare raccolta
  salva il brano uscente. Il seek aggiorna solo checkpoint utili, non ogni evento di drag.
- [x] **Test scritti:** ricreazione su due tracce, segnalibri/round trip e vecchi backup,
  ID riciclati e file mancanti, seek/fine/cambi rapidi, errori di scrittura, coda.
- [x] **Test automatici/build eseguiti:** gate richiesto e `:androidApp:assembleDebug`
  completati sul diff correttivo integrato (470 test, zero fallimenti/errori/skipped).
  Corrette due importazioni mancanti e la strumentazione del player di test, senza indebolire
  le tre asserzioni preesistenti. Aggiunte 11 regressioni per identità, persistenza e trasporto.
- [ ] **Da verificare:** riavvio/process death su Android reale con almeno due file lunghi,
  editor e segnalibri in Liquid/Material/Miuix chiaro/scuro, testo grande/TalkBack,
  ripristino del backup reale, crossfade/coda e comandi Bluetooth/Auto.
- [ ] **QA ancora aperta:** APK installato su AVD API 34 senza KVM/GPU, ma ANR di
  System UI/processo di sistema e timeout/ANR dell'app impediscono i flussi. Un avvio
  effettivo, log e due schermate diagnostiche ispezionate; AVD arrestato. Nessuna schermata
  utilizzabile di Songlass o prova audio certificata. Causa dell'ANR dell'app non isolata.

**Criterio di chiusura:** due tracce conservano punti indipendenti dopo chiusura e riavvio;
fine brano, seek, ripresa volontaria dall'inizio e file mancanti rispettano le regole descritte
nel report. Scritture non per-tick e nessuna modifica ai file audio. **Contratti di dominio
verificati automaticamente; persistenza e interazioni native ancora da certificare.**

## 4. Coda temporanea con ritorno alla raccolta

**Stato:** implementato e verificato automaticamente; **516 test core / 62 suite**,
0 fallimenti/errori/skipped, lint 0 errori / 17 warning, shared iOS Arm64 e APK debug compilati.
Contratti, correzioni e limiti nel [report](verification/temporary-queue-2026-10-21.md).

- [x] Aggiunte temporanee con slot indipendenti dalla sequenza originale di album/cartella/playlist.
- [x] «Riproduci dopo» precede le aggiunte in attesa; aggiunta normale va alla fine del segmento,
  prima della continuazione della raccolta. Una coda vuota avvia la prima aggiunta.
- [x] Ritorno automatico o esplicito alla raccolta; Repeat all non ripete le aggiunte consumate,
  Repeat one mantiene quella attiva sino al comando manuale. Shuffle conserva l'ordine originale.
- [x] Origine e indisponibilità visibili; riordino nello stesso segmento, rimozione e svuotamento,
  azioni accessibili e righe misurate per font grande, primitive dei tre stili e IT/EN.
- [x] Scansioni complete e selezioni obsolete non riaprono URI riciclati; reindicizzazione
  conservativa conserva gli slot. Riarmo gapless corretto per duplicati e ripetizione singola.
- [ ] UI nativa, ricreazione Activity e integrazione reale Auto/focus/audio: aperte.
  La coda temporanea è uno stato della sessione: il ripristino esatto dopo morte del processo
  non è implementato né promesso. Va verificato il comportamento di ripresa Android previsto.

**Criterio di chiusura:** nessuna traccia saltata o ripetuta al rientro; comportamento definito con
shuffle, ripeti, cambio manuale e raccolta modificata. Stato coerente con ripresa e Android Auto.
La coda attuale resta utilizzabile durante la migrazione; non basta salvare il solo nome della raccolta.

## 5. Informazioni audio reali

**Stato:** implementato, test automatici/build passati; UI runtime e cambi uscita su hardware
ancora aperti. [Report con contratti e limiti](verification/audio-path-output-2026-10-21.md).

- [x] Scheda leggibile File → Elaborazione → Uscita, con dettaglio tecnico espandibile.
- [x] Riutilizzare formato del file, ReplayGain ed EQ già disponibili; aggiungere solo dati misurabili
  dell’uscita e delle conversioni effettive che la piattaforma consente di osservare.
- [x] Indicare valori ignoti/non esposti; aggiornare la scheda quando cambia l’uscita.
- [x] Separare risoluzione della sorgente e formato finale; distinguere opzione richiesta e stato effettivo.

**Criterio di chiusura:** niente etichette «bit-perfect», frequenze, latenza o profondità inventate;
essuna modifica della riproduzione aprendo la scheda. Cambio uscita provato su telefono, non dedotto
dall’emulatore. Nessun sondaggio continuo costoso nel percorso di disegno della UI.

## 6. Opzioni audio per uscita

**Stato:** profili/fallback e cancellazione della ripresa implementati, 553 test e gate completo
passati. Verifica Bluetooth/USB/cavo e ascolto ancora aperti; decisioni nel [report](verification/audio-path-output-2026-10-21.md).

- [x] Migliorare la gestione dei profili EQ esistenti: dispositivo attivo, associazione, valore manuale
  di riserva, richiamo automatico ed eliminazione del profilo chiaramente distinti.
- [x] Alla milestone originaria boost/limiter erano rinviati. Il rinvio Android è superato
  dall'incremento 2 del 22 ottobre: preamplificazioni con/senza tag e limitatore dei picchi PCM,
  attivazione esplicita e percorso precedente conservato per default.
  [Evidenze e limiti](verification/replaygain-processing-2026-10-22.md).
- [x] Regole di pausa/ripresa esplicite e token annullato da comandi manuali; clock anomalo
  rifiutato. Verifica fisica di cavo, Bluetooth e USB ancora aperta.
- [x] Valutate protezioni per head unit: rinviate, perché non esiste una riproduzione
  osservata su hardware. Nessuna euristica arbitraria di soppressione comandi.

**Criterio di chiusura:** migrazione dei profili esistenti senza perdita di curve o fallback;
nessuna ripresa inattesa e nessun aumento improvviso del volume. Bluetooth, auto e USB da verificare
sull’hardware pertinente. Non ricreare da zero l’EQ per uscita già implementato.

## 7. Libreria e statistiche configurabili

**Stato:** implementato e corretto; **648 test / 78 suite**, zero fallimenti/errori/skipped,
lint 0 errori / 17 warning, shared iOS Arm64 e APK debug compilati. Verifica reale UI/hardware
ancora aperta. [Report funzionale e misure](verification/library-options-2026-10-21.md),
[identità persistenti](verification/track-identity-registry-2026-10-21.md).

- [x] Categorie per artista dell'album, compositore e anno da tag realmente disponibili;
  dati mancanti espliciti, stessi membri in ricerca/Home/fissati/browse/Auto.
- [x] Salto alfabetico per liste grandi e preferenza album lista/griglia, con etichette
  accessibili e primitive dei tre stili. UI nativa e testo grande da verificare.
- [x] Tre regole di conteggio sui nuovi ascolti effettivi; seek/ripresa/buffering esclusi,
  una volta per occorrenza e nessuna riscrittura dei dati storici.
- [x] Playlist: inserimento inizio/fine, duplicati ignorati con risultato esplicito, mancanti
  distinti dai filtri, pulizia e cancellazione confermate, riordino dei soli elementi visibili.
- [x] Correzioni d'integrazione: registro ID persistenti, scansioni fallite/cancellate che
  invalidano nuovi avvii senza cancellare la raccolta visualizzata, Riprova e backup rivalidato.
  Marker legacy migrati atomicamente, conflitti conservati indisponibili e mostrati in preview.
- [x] Misure JVM comparabili a 1k/10k tracce e 50k ascolti: costo aggiuntivo dei facet
  documentato, senza affermazioni di miglioramento UI. Ottimizzazioni nell'audit successivo.
- [ ] Flussi UI e sei combinazioni look/aspetto, performance Android, process death e Auto reali.

**Criterio di chiusura:** stessi filtri e contenuti in Home, ricerca, browse e Auto; nessuna riscrittura
silenziosa delle statistiche storiche. Verificare librerie piccole/grandi senza peggiorare immagini,
memoria o risultati della ricerca. Le viste aggiuntive devono avere un’utilità concreta, non essere
copie di tutte le categorie Poweramp.

## 8. Consolidamento Android e pubblicazione

**Stato alla milestone RELEASE08:** implementato e verificato automaticamente nelle parti disponibili: 675 test / 84 suite,
lint 0 errori / 16 warning, shared iOS Arm64 e artifact Android debug/release. Non è una release
pronta per lo store. [Report Android](verification/android-release-readiness-2026-10-21.md),
[recupero tag](verification/tag-recovery-2026-10-21.md),
[attribuzioni](verification/dependency-notices-2026-10-21.md). Dopo l'audit sono stati ripetuti
gate pulito e controllo dei nuovi artefatti: [stato finale](verification/roadmap-final-verification-2026-10-21.md).

- [x] Informazioni con versione realmente installata e lettore locale delle licenze;
  caricamento, errore/Riprova, selezione del testo e Indietro senza perdere il contesto.
- [x] Inventario delle dipendenze risolte e notice mancanti aggiunti, senza nuove dipendenze.
- [x] Esclusioni esplicite Android cloud/D2D per dati privati e recupero audio; export manuale
  conservato. Bozze [privacy](PRIVACY.md) e [scheda IT/EN](STORE-LISTING.md) basate sui flussi reali.
- [x] Recupero tag legato a installazione, file e contenuto; originale/staging conservati
  nei casi ambigui, esportazione verificata e chiusura esplicita senza cancellare le copie.
  Bozze legate al file letto e guard dei decoder per salvataggio e rollback.
- [x] Gate integrato e build pulita non incrementale, R8 APK/AAB e ispezione dei byte finali:
  14 notice esatti, 27 esclusioni compilate, nessun asset privato/debug, ELF64/ZIP a 16 KiB.
  APK universale derivato dall'AAB con chiave debug esistente: solo verifica, non firma release.
- [x] Corrette due gare del tag editor/prefetch; 16 probe JVM sul vero AppGraph passati,
  preservando disponibilità, retry e rifiuto dei risultati obsoleti.
- [ ] Verificare nuove schermate nei tre stili, chiaro/scuro, testo grande e accessibilità.
- [ ] Confermare Material sul telefono, copertine e animazioni del player; mantenere blur,
  rifrazione, ponte e gesti. Nuove ottimizzazioni solo con misure comparabili.
- [ ] Provare EQ per uscita, ripresa BT/auto, crossfade e Android Auto su hardware reale.
- [ ] Verifica del nome, titolare/contatto e URL pubblico privacy, account/canale store,
  firma della release e screenshot reali. Non inventare credenziali, recapiti o certificazioni.
- [x] Audit complessivo successivo, 14 incrementi correttivi e ripetizione dei controlli
  disponibili completati; inventario e prove nel report. La parte nativa resta aperta nelle
  caselle precedenti e non viene considerata superata dai test automatici.

Le verifiche si fanno insieme al blocco modificato; non serve ripetere una suite enorme dopo
semplici cambi di documentazione. Prima di un commit di codice rimane il controllo richiesto dal progetto:

```bash
./gradlew -q :core:testAndroidHostTest :androidApp:lintDebug :shared:compileKotlinIosArm64
```

Una compilazione iOS non è una prova runtime. Per il lavoro corrente vale l’autorizzazione
al push su `main` indicata sopra; non equivale a una release pubblica o a una verifica su hardware.

## Seconda fase — audit completo del prodotto

**Stato: controlli disponibili completati dopo il blocco 8** (`042d103a`), con 14 incrementi
e regressione finale pulita; QA nativa bloccata dall'ambiente e ancora aperta.
Il [report complessivo](verification/product-audit-2026-10-21.md)
traccia inventario delle schermate, revisione funzionale/UI, difetti autonomamente individuati,
misure comparabili e verifiche native ancora aperte. Il primo incremento ha corretto persistenza
e costo delle statistiche/facet: [680 test core + 36 design system e gate completo](verification/history-library-performance-2026-10-21.md).
Il secondo incremento integra [copertine verificate, widget ordinati e azione artwork accessibile](verification/artwork-widget-audit-2026-10-21.md):
**691 test core + 36 design system**, 19/19 probe del vero AppGraph, lint 0/17, iOS e debug passati.
Il terzo incremento corregge [M3U e persistenza delle playlist manuali](verification/playlist-import-audit-2026-10-21.md):
revisione esplicita, abbinamenti univoci e raccolta completa per import/export;
**713 core +36 design system**, lint 0/17, iOS e debug passati.
Il quarto incremento corregge [controlli esterni, identità della coda e scansione condivisa](verification/external-controls-audit-2026-10-21.md):
**724 core +36 design system**, **21/21 probe AppGraph**, lint 0/17, iOS/debug passati.
La regressione prefetch/Repeat One è stata riprodotta e corretta senza allentare il test.
Il quinto incremento completa [flussi playlist, statistiche e indice condiviso](verification/library-flows-audit-2026-10-21.md):
**741 core +36 design system**, lint 0/17, iOS/debug. Export smart con revisione, recupero
pagine mancanti, bozze protette dal ripristino e misure JVM comparabili eseguite.
Il sesto incremento protegge [testi importati, recupero e picker](verification/imported-lyrics-identity-2026-10-21.md):
identità canonica, legacy conservato senza associazioni automatiche, conferma e grant legati alla
richiesta; **793 core +36 design system**, **23/23 AppGraph**, lint 0/17, iOS/debug passati.
Il settimo incremento completa [interoperabilità M3U ed export isolato per richiesta](verification/playlist-interoperability-follow-up-2026-10-21.md):
durate decimali, percorsi assoluti osservati e recupero dopo interruzione; **812 core +36 design
system**, lint 0/17, iOS/debug passati. Scambio reale con altri player e SAF rimangono aperti.
L'ottavo incremento corregge [mini player, widget, Home, artisti e focus](verification/ui-accessibility-audit-2026-10-21.md),
compresa [Cerca dopo scroll lungo](verification/search-focus-2026-10-21.md): **812 core +36 design
system**, lint 0/19, iOS/debug. Probe widget 216 casi compilato/non eseguito; due difetti del
candidato intercettati e corretti nella review, nessuna verifica visiva nativa dichiarata.
Il nono incremento rende [l'importazione EQ limitata, revisionabile e coerente](verification/equalizer-import-2026-10-21.md):
**836 core +36 design system**, lint 0/19, iOS/debug; 24 test nuovi e replay JVM del parser sullo
stesso harness. APK verificato anche per integrità DEX, classi richieste e firma; UI/audio nativi aperti.
Il decimo incremento protegge [l'export backup da callback di vecchie richieste](verification/backup-picker-audit-2026-10-21.md):
payload one-shot condiviso con M3U, UUID per selettore, recupero esplicito e scrittura accettata
indipendente dalla chiusura della schermata. **836 core +36 design system**, lint 0/19, iOS/debug;
i quattro test trasferiti sono invariati e passati. Registry e provider Android restano da provare.
L'undicesimo incremento protegge [restore, repository e callback tardive](verification/restore-mutation-audit-2026-10-21.md):
gate sincrono, ticket di generazione, preparazione in memoria e un solo commit delle chiavi
gestite; **850 core +36 design system**, lint 0/19, iOS/debug e **29/29 probe AppGraph**.
Pausa disponibile durante il restore, mutazioni tardive respinte; durabilità e dialoghi nativi aperti.
Il dodicesimo incremento corregge [focus nell'overlap, Stop/Play e intenti asincroni](verification/audio-overlap-stop-follow-up-2026-10-21.md):
**862 core +36 design system**, lint 0/19, iOS/debug e integrità APK passati; 12 test core nuovi.
Continuazioni obsolete non possono applicare una scelta dopo una pausa o richiesta più recente;
probe nativi compilati, non eseguiti. Il tredicesimo incremento completa [recupero permessi e
ordine delle richieste vocali](verification/permission-voice-audit-2026-10-21.md): **866 core +36
design system**, lint 0/19, iOS/debug e integrità APK; quattro test policy nuovi. Nessun replay
dell'intent iniziale dopo ricreazione; dialoghi/assistant/processo reali ancora aperti.
Il quattordicesimo incremento corregge [persistenza ordinaria Home/EQ e guasti intermedi](verification/ordinary-persistence-audit-2026-10-21.md):
batch con rimozioni, stato dopo accettazione, fallback manuale in memoria e messaggi recuperabili;
**879 core +36 design system**, lint 0/19, iOS/debug e integrità APK, 13 test causali nuovi.
Durabilità nativa e messaggi nei tre stili restano da provare. Il gate finale pulito degli
artifact aggiornati è passato; risultati e limiti dell'ispezione dei byte finali nel
[rapporto conclusivo](verification/roadmap-final-verification-2026-10-21.md). Queste aggiunte sono distinte dagli
obiettivi originari e non aggiungono dipendenze. Test automatici e controlli sorgente non chiudono
la matrice nativa dei tre look nelle due modalità di aspetto.

## Rimandato / da decidere

- **iOS reale:** import File/iCloud, AVFoundation, comandi remoti, condivisione e verifica su Mac/iPhone.
  Conservare i confini KMP durante il lavoro Android senza bloccare ogni nuova funzione sul Mac.
- **Motore audio specializzato:** USB esclusivo, DVC, resampler selezionabili, DSD e percorso bit-perfect.
  Serve una decisione architetturale separata, prove di supporto/qualità/consumi e consenso a eventuali
  dipendenze. La presenza di questi controlli in Poweramp non basta a giustificarne l’aggiunta.
- **Visualizer e sistema di skin esterne:** priorità bassa; Songlass ha già tre temi completi.
- **Ulteriori fonti testi/estensioni TTML e altri servizi di scrobbling:** Last.fm nativo è implementato
  (vedi sopra); per ListenBrainz o altri servizi valutare utilità, manutenzione e privacy prima di integrare
  nuove reti. Conservare l’opzione AMLL e la precedenza dei testi locali esistenti.

## Reference e tracciabilità

- [Matrice funzionale aggiornata](research/poweramp-gap-analysis-2026-10-21.md) e
  [report del primo incremento visibile](verification/player-discovery-2026-10-21.md).
- [Reference Apple / Pixel / Xiaomi / Miuix](../references/platform-study-2026-10-21/README.md):
  14 immagini, manifest e versioni, con limiti espliciti per HyperOS 4 e coppie chiaro/scuro.
- [Studio Poweramp e inventario](research/poweramp-2026-10-20.md): 92 schermate distinte,
  build 1032; funzionalità osservate separate da capacità hardware non verificate.
- Reference locali: `references/poweramp/study-2026-10-20/gallery.html`, PNG/XML originali e due
  fogli di confronto. Materiale versionato nella sola repo privata per consultazione personale; da escludere dalla futura esportazione pubblica.
- [Roadmap precedente e report storici](ROADMAP-2026-10-20-before-poweramp.md).
- [Richieste raccolte](research/features-2026-10-18.md) e decisioni correnti in `../CLAUDE.md`.

