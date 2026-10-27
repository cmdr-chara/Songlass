# Correzione della finitura lucida — 27 ottobre 2026

L'utente ha segnalato un peggioramento rispetto alla versione precedente e richiesto una verifica sul telefono.
Sul POCO Material scuro sono state acquisite Home e dettaglio album reale, senza avviare musica. Le scorciatoie
Home mostravano sfumature e bordi in rilievo; i pulsanti dell'album avevano una finitura lucida generica. Questa
soluzione non forniva la trasparenza/rifrazione richiesta dall'utente. Il difetto è estetico: non è stata
dimostrata una regressione prestazionale.

Decisione: ritirare la decorazione aggiunta a card e pulsanti Material/Liquid e attenuare il riflesso della bolla
Material. Conservare l'animazione di pressione di Indietro, l'area di tocco, il comportamento dei controlli,
la cache delle copertine e il materiale separato del backdrop della navbar. Nessun cambiamento di navigazione
o azione audio.

L'utente ha chiarito che anche disposizione e dimensioni erano insoddisfacenti. Nel dettaglio album reale
la misura conservativa delle etichette italiane riservava lo spazio dell'animazione di pressione e impilava
precocemente le due azioni. La testata Material ora usa il titolo da 24 sp, etichette delle azioni da 14 sp
e pulsanti da almeno 48 dp, crescenti con il testo. Il pin passa ai metadati prima di impilare Play/Shuffle;
l'allargamento alla pressione avviene solo se rimane spazio per l'etichetta vicina. Il layout resta espandibile
quando il testo non entra.

Prove AVD Android 37: italiano con scala testo 100%, 150% e 200%. Le etichette Riproduci/Casuale restano intere;
al 200% il pin passa ai metadati. Lingua e scala sono state ripristinate. Immagini in
`/tmp/songlass-compact-it-default.png`, `/tmp/songlass-compact-it-font150.png` e `/tmp/songlass-compact-it-font200.png`.

Sul POCO, tre sequenze di sei scorrimenti nell'album reale della release precedente hanno riportato 0 frame
janky, p50/p90 di 6 ms e p95 di 7 ms nelle statistiche Android. È una misura limitata al percorso e al dispositivo;
non dimostra la fluidità generale dell'app. I file sono in `/tmp/songlass-plastic-baseline-gfx-1.txt` e successivi.

Il diff precedente è conservato fuori repository in `/home/chara/Work/songlass-ui-before-regression-fix-20261027.patch`;
il helper ritirato in `/home/chara/Work/songlass-content-glass-rejected-20261027.kt`. Le acquisizioni private prima
della correzione sono in `/tmp/songlass-buttons-user-regression-phone.png` e
`/tmp/songlass-regression-album-buttons.png`.

La release corretta è stata compilata, installata senza cancellare dati e osservata sul POCO nello stesso album:
il titolo completo occupa meno spazio, Riproduci/Casuale/pin restano su una riga e i primi brani sono già visibili.
La Home mostra le scorciatoie con il precedente riempimento tonale. Sono state conservate le preferenze del telefono.
Il confronto locale dell'album è in `/tmp/songlass-regression-album-comparison.jpg`; stato finale in
`/tmp/songlass-regression-final-phone.png`.

Confronto dello stesso gesto di scorrimento dopo la correzione: tre sequenze, p50 6 ms e p95 7 ms in tutte;
p90 7/7/6 ms contro 6/6/6 ms prima. La prima sequenza ha avuto 1 frame janky su 774 (0,13%), le altre 0 su
960 e 0 su 962; prima erano 0 in tutte le sequenze. Il percorso è ora più compatto e i campioni sono limitati:
questi dati non dimostrano un miglioramento o equivalenza generale delle prestazioni. Nessuna musica è stata
avviata sul telefono durante il confronto. I file sono in `/tmp/songlass-plastic-corrected-gfx-1.txt` e successivi.

`:androidApp:assembleDebug`, `:androidApp:assembleRelease` e `:androidApp:lintDebug` passati; lint 0 errori/18 avvisi.
SHA-256 della release firmata per sviluppo, verificato anche sul dispositivo:
`5f7ea4beb9c2c296e90acdf869d4ad791f092b52758a677810fb91102ed5c5c9`.
Il candidato rifiutato è conservato in `/home/chara/Work/songlass-buttons-rejected-phone-20261027.apk`.
Restano aperti altri stili/palette, testo grande sul telefono, TalkBack e runtime iOS.
