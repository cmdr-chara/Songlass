# Verifica impostazioni Material — 23 ottobre 2026

## Ambito e codice

Aspetto finale: quattro righe con valore attuale (stile, tema, copertina, icona) e dialoghi radio testuali, senza anteprime o esempi stilizzati. La prima composizione con miniature è stata respinta dall’utente e sostituita.

Rework di indice e Aspetto, controlli comuni e pagine Suono/Riproduzione/Coda/Libreria/EQ/AutoEQ/Backup/Home/Informazioni. Nuovi modelli visuali in designsystem, hook di presentazione in GlassLook e renderer Material dedicati. I fallback Liquid/Miuix conservano griglie, liste e composizioni ausiliarie precedenti; nessun if sul tema nelle schermate condivise. Nessuna nuova dipendenza o modifica del core audio.

La revisione indipendente ha fatto correggere prima della consegna il canvas che avrebbe reintrodotto una tinta blu e l’applicazione dei nuovi contenitori alle pagine ausiliarie degli altri temi. I titoli lunghi AutoEQ conservano il ritorno a capo. La ricerca mantiene mark, indici e ancore.

Nota successiva: la presentazione di Aspetto nei due fallback è stata poi rifatta intenzionalmente; vedi [Liquid e Miuix](liquid-miuix-appearance-2026-10-23.md). Le prove storiche di questo report restano associate alle rispettive build.

## Gate automatico

Offline incrementale:1056 test core / 130 suite +36 designsystem / 4 suite; zero fallimenti/errori/skipped. Lint Android 0 errori / 18 avvisi. APK debug e shared iOS Arm64 compilati; iOS non eseguito. Gate iniziale in `gate-verified.log`; gate del candidato senza anteprime in `gate-no-previews-isolated.log` (exit 0), conteggi in `gate-no-previews-result.json`. Nessun test nuovo che si limiti a riprodurre il layout.

I primi due tentativi della revisione finale sono stati bloccati dalla quota di `/tmp`, prima nel backup Kotlin e poi nel vecchio daemon del compilatore. Nessuna pulizia eseguita. Il gate è passato usando una cartella temporanea dedicata nel workspace, `--no-daemon`, `-Pkotlin.compiler.execution.strategy=in-process` e l’override temporaneo di `kotlin.daemon.jvmargs`; dipendenze e configurazione del progetto invariate.

## Prove native

- Indice, Aspetto, Suono, Riproduzione, Coda, Libreria, EQ, Home personalizzabile, Backup e Informazioni aperti; AutoEQ ha mostrato il catalogo di 6033 profili, senza applicarne uno.
- Artwork Edge to Edge/Square, Light/Dark e Night/Violet hanno aggiornato il valore persistito. Dialogo Coda: selezione applicata al valore enum corretto, Back chiude il dialogo restando sulla pagina.
- Ricerca `crossfade`: apre il campo durata automatico; input 125 non valido rifiutato senza scrittura, Annulla e Indietro ritornano ai risultati conservando la query.
- Aspetto al 150% e scorrimento fino ai controlli inferiori; passaggio Liquid→Miuix→Material verificato con salvataggio del valore. Il font viene ripristinato.
- Il candidato senza anteprime è installato e avviato nell’emulatore. Dialoghi di stile, tema, copertina e icona verificati: Light/Dark, Edge to Edge/Square, Night/Violet persistono il valore corretto; Back e X chiudono soltanto il dialogo.
- Aspetto senza anteprime verificato in chiaro/scuro e al 150%; nome e valore possono andare a capo, dialogo ancora selezionabile e annullabile. Passaggio Liquid→Miuix→Material nuovamente verificato; i due fallback conservano la presentazione precedente.
- Ricerca `artwork`: apre la riga Copertina e il picker testuale; Back chiude il dialogo, poi torna ai risultati con la query conservata (`no-previews-anchor.log`).
- La QA di tutte le altre pagine precede la revisione circoscritta di Aspetto e del picker condiviso con Coda. Non viene presentata come una nuova matrice completa di ogni pagina sul candidato finale.

Incidente di automazione: un gesto dentro l’editor EQ ha intercettato uno slider e cambiato `equalizer.enabled` e `equalizer.gains` nell’emulatore. La differenza è stata identificata, le preferenze originali sono state ripristinate byte per byte prima di proseguire e i successivi scorrimenti sono avvenuti dal margine esterno. Non viene presentato come una regressione del motore o una prova audio. Le preferenze originali sono ripristinate anche alla fine della QA.

La cartella privata `/home/chara/Work/songlass-settings-rework-2026-10-23/` conserva baseline, screenshot, XML e log. I log conservano i tentativi dei selettori dell’automazione poi corretti con le etichette effettive; nessun errore del selettore viene contato come PASS dell’app. Le preferenze originali non sono incluse nel repository.

## Artefatto della prima revisione senza anteprime

APK `/home/chara/Songlass/androidApp/build/outputs/apk/debug/androidApp-debug.apk`, SHA256 del candidato senza anteprime:

`6b355a481adbb555af2361bf2ef7da8cc09c9a01edbc89a62aeaa66761125ca8`

La corrispondenza con l’APK installato e il ripristino finale sono registrati in `no-previews-final-artifact.json`.

Build precedenti: `c985bd04cc8c08262debd627ff50e86649d936f4fa188af141f53481cfd0dd1e` (tutte le pagine ricontrollate in `final-smoke.log`) e `2430436578478f805f494a589c043d4d57ff6c0abd528cb71593d8cdefe54f26` (QA estesa in `native-qa-build.json`). Entrambe mostravano la composizione Aspetto poi respinta; non sono il risultato visivo finale.

Preferenze originali ed EQ ripristinati byte per byte, font di sistema iniziale `1.0`. Nessuna prova di riproduzione, modifica ai file musicali o applicazione di profili AutoEQ. Commit locale noreply, nessun push.

Screenshot finali: `appearance-no-previews-dark.png`, `appearance-no-previews-light.png`, `appearance-no-previews-font150.png`, `appearance-style-text-dialog.png` e `appearance-artwork-text-dialog.png`. `comparison.png` e `settings-after.png` documentano il tentativo precedente. Lo screenshot finale dopo il ripristino è `appearance-no-previews-final.png`.

## Rifinitura della personalità e densità

Dopo il feedback «sembra migliore» ma «più personalità», Aspetto mantiene le quattro preferenze e i dialoghi testuali. Lo stile corrente è l’unica superficie primaria tonale, con simbolo Palette su badge Cookie e valore22/28. Tema, Copertina e Icona hanno icone originali; minimo64 dp per le righe standard, senza nuovi spaziatori/sezioni. Simboli Palette/Contrast/AppTile in designsystem, nessun asset o dipendenza aggiunto. I valori riprendono la palette del telefono.

Build della rifinitura: `f4eadd6c3b52385c3fc8c5419b56fb22fea898e04151a7c55dbadf80e8102fdb`, installata e avviata. Gate Android offline incrementale passato:1056 core +36 designsystem, zero errori/fallimenti/skipped; lint0 errori/18 avvisi (`gate-personality-final.log`, `gate-personality-result.json`). Il controllo iOS non è stato ripetuto per questa rifinitura; il precedente compile condiviso resta distinto dal runtime.

Prova nativa: dialogo stile/Back, Tema chiaro/scuro con persistenza, font150 e scorrimento dal margine fino a Ripristina predefiniti (`personality-final-qa.log`). Verifica statica indipendente: nessun problema concreto, Coda mantiene le opzioni di default e le callback. `personality-final-artifact.json` conferma hash locale/installato coincidenti, preferenze originali byte per byte e font1.0. Screenshot `appearance-personality-final.png`, `appearance-personality-final-light.png`, `appearance-personality-final-font150.png` e `appearance-personality-final-font150-lower.png`. Approvazione finale dell’utente ancora aperta.

La segnalazione successiva di un alone sulle righe ha portato a un fix del renderer Material condiviso. L’APK integrato più recente e il confronto prima/dopo sono nel [report del feedback](material-feedback-bounds-2026-10-23.md).

## Limiti

Nessuna prova sul telefono o runtime iOS, TalkBack/RTL completi, tablet, QWERTY software a piena altezza o prestazioni release. Nessun giudizio su qualità sonora, precisione dei fade o uscite fisiche. Il backend grafico di questo AVD ha avuto crash in prove precedenti: la stabilità del telefono non è dedotta dall’emulatore. Il confronto visivo non equivale ad approvazione finale dell’utente.
