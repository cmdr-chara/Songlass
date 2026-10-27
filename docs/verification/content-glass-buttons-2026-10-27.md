# Finitura vetrosa dei pulsanti — 27 ottobre 2026

**Proposta ritirata:** l'utente ha giudicato il risultato sul telefono un peggioramento. Le finiture descritte
qui sono state rimosse; il report conserva le prove del candidato precedente. Vedi la
[correzione](content-glass-regression-2026-10-27.md).

I controlli riempiti in Liquid e Material condividono una finitura con bordo e sfumatura, con toni propri di ciascuno stile. È applicata alle azioni condivise, alle icone riempite, ai pulsanti Play/Shuffle delle raccolte e ad alcuni controlli del player e del welcome Material. Le icone prive di riempimento non acquisiscono un bordo alla pressione. Il centro del pulsante conserva il colore precedente e le fasce esterne si allontanano dalla luminanza del testo; non è una verifica del contrasto per ogni palette.

Questa finitura **non campiona né sfoca lo sfondo**: usa una sfumatura e un bordo ricordati, evitando di aggiungere un blur per ogni bottone nelle liste. La navbar continua a usare il proprio materiale separato. Con trasparenza ridotta, la finitura torna a un riempimento opaco. Il pulsante Indietro flottante nelle raccolte e i back button Liquid/Material condivisi hanno una piccola compressione alla pressione, con area di tocco invariata; l'animazione è disattivata con movimento ridotto.

Su AVD Android 37 sono stati osservati la stessa raccolta in Material chiaro e in Liquid con tinta scura della cover, la pressione e il rilascio di Indietro in entrambi, e il fallback Liquid con movimento e trasparenza ridotti. Nel confronto dei crop dell'icona Indietro con movimento ridotto, prima e durante la pressione, i pixel coincidono. Play e Shuffle hanno avviato brani sintetici, e il pulsante pin ha cambiato stato; il fissaggio è stato ripristinato e la riproduzione messa in pausa. L'AVD è stato riportato a Material chiaro con opzioni di accessibilità disattivate.

Una prova iniziale di scorrimento nell'AVD software ha registrato frame quasi interamente lenti: non è un benchmark utile del telefono e non dimostra assenza di regressioni prestazionali. Restano da provare fluidità e contrasto su dispositivo fisico e palette diverse, accessibilità estesa e runtime iOS. Screenshot di prova in `/tmp/songlass-button-glass-material.png`, `/tmp/songlass-button-glass-liquid.png`, `/tmp/songlass-back-held-material.png` e `/tmp/songlass-button-liquid-reduced.png`.

`:androidApp:assembleDebug`, `:designsystem:testAndroidHostTest`, `:androidApp:assembleRelease` e `:androidApp:lintDebug` passati; lint ha riportato 0 errori e 18 avvisi. La release firmata con la chiave di sviluppo è stata installata sul POCO senza cancellare i dati; SHA-256 locale e installato `e4908b299cfbaeb235d2216fc1b7100e5fa4b5148f41170e76dae3cd3017081c`. La precedente è conservata in `/home/chara/Work/songlass-buttons-glass-before-20261027.apk`. La firma di sviluppo non è adatta alla pubblicazione.
