# Aspetto Liquid e Miuix — verifica del 23 ottobre 2026

## Ambito

Quattro preferenze compatte al posto delle griglie di anteprima: Stile, Tema, Copertina e Icona. Liquid usa un gruppo neutro, separatori inset, icone di categoria e spunte nel picker; Miuix usa BasicComponent, Card, RadioButton e OverlayBottomSheet nativi della dipendenza già presente. Note mostrate solo nel picker. Nessuna nuova dipendenza, codice o asset esterno.

Il contratto GlassLook inoltra `lastInGroup`: Copertina chiude la superficie quando il cambio icona non è supportato. Il renderer Material ignora soltanto questo metadato e mantiene composizione e feedback precedenti. Lazy item, mark, anchor, ordine enum e callback invariati. `StylePreview` resta necessario al benvenuto, ma le nuove righe Aspetto non compongono `choice.preview`. Revisione indipendente: nessun difetto concreto aperto; Back nativo e cambio stile sono poi verificati nell’emulatore.

## Gate

Gate finale offline incrementale passato (`gate-final.log`, exit0):1056 core /130 suite +36 designsystem /4 suite; nessun fallimento/errore/skipped. Lint Android0 errori/18 avvisi. APK debug e compilazione condivisa iOS Arm64 passati; nessun runtime iOS. Invocazione con `--no-daemon --max-workers=1`, cartella temporanea nel workspace e compilatore Kotlin in-process, come nel precedente recupero della quota di `/tmp`; nessuna pulizia o modifica delle dipendenze.

## Prove native

- Entrambi gli stili: scelte Tema Light/Dark, Copertina Edge to Edge/Square, Icona Night/Violet persistono i valori previsti; Back e X chiudono soltanto il selettore.
- Entrambi: font150, righe con valore sotto l’etichetta, picker ancora selezionabile e azioni inferiori raggiungibili con scorrimento dal margine. Font originale ripristinato.
- Ricerca `artwork`: apre Copertina, il picker si chiude con Back restando in Aspetto, poi torna ai risultati conservando la query. Miuix richiedeva un selettore più preciso del campo nativo, che espone due nodi con la stessa etichetta: corretta l’automazione, nessuna modifica all’app per quel caso.
- Cambio Miuix→Liquid sul primo candidato e Liquid→Miuix→Material sul finale, senza overlay rimasti aperti. Picker Material ancora apribile e annullabile.
- Feedback: DOWN mantenuto e CANCEL sulla prima opzione. La riga attiva cambia e torna allo stato idle; nessun pixel oltre soglia5/255 nelle regioni campione della riga Miuix adiacente (6669 pixel Miuix,55696 Liquid). Non è una scansione di ogni controllo dell’app. Dati in `feedback-result.json`.

La QA completa dei quattro valori, ricerca, font150 e pressione è sul primo APK `51629f2bbec68b5cf80f43805908e3a2e9514fb3954f82dcefb8bb7fd97990ed`. La sola successiva modifica è l’allineamento del valore Liquid nel ramo a testo normale: rimosso il peso dal valore, mantenuto il titolo flessibile. Sul candidato finale sono ricontrollati allineamento, entrambi gli stili in chiaro/scuro, selettore Liquid/Back, passaggi tra stili e picker Material (`final-smoke-verified.log`). Il primo tentativo dello smoke finale aveva un punto di ingresso errato nello script Python, poi corretto; non era un errore dell’app. I log dei tentativi restano disponibili.

## Artefatto finale

APK `/home/chara/Songlass/androidApp/build/outputs/apk/debug/androidApp-debug.apk`:

`0fcc521e14ca13352541b24eb9750d298ed587ffb166035b8dd1acf74d619daa`

Hash locale/installato, preferenze originali byte per byte (EQ incluso), font iniziale e foreground sono registrati in `final-artifact.json`. Nessuna riproduzione avviata, nessun profilo EQ applicato e nessun file musicale o suono di sistema modificato. Commit locale noreply, nessun push.

Cartella privata delle prove: `/home/chara/Work/songlass-appearance-other-styles-2026-10-23/`. Screenshot correnti: `liquid-final-dark.png`, `liquid-final-light.png`, `miuix-final-dark.png`, `miuix-final-light.png`. `*-appearance-before.png` mostrano la versione precedente, `*-font150.png` e `*-search-picker.png` documentano le prove estese. Il confronto finale preserva lo stile originario dell’emulatore.

## Limiti

Nessuna prova sul telefono, runtime iOS, TalkBack/RTL completi, tablet o performance release. La chiusura del gruppo senza scelta icona è verificata nel codice e nella compilazione condivisa, non su un iPhone. La revisione visiva dell’utente rimane aperta. Non sono state rifatte le altre pagine delle impostazioni in questo incremento.
