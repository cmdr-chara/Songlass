# Material Glass: maggiore profondità — 27 ottobre 2026

**Aggiornamento:** la successiva verifica sul telefono ha portato al ritiro della sfumatura e del bordo delle
card e all'attenuazione del riflesso della bolla. Il materiale del backdrop resta distinto. Vedi la
[correzione](content-glass-regression-2026-10-27.md).

La barra Material usa una tinta meno coprente e una rifrazione e luce sui bordi più visibili, continuando a campionare il backdrop già esistente. La bolla selezionata mantiene il colore primario opaco e accentua i riflessi nelle fasce esterne. Le card di scorciatoie e raccolte acquistano una sfumatura tonale e un bordo leggero: non sono blur di backdrop e non introducono una superficie di blur per ogni elemento in scorrimento. I colori derivano dalle stesse palette Material; con «Riduci trasparenza» le card e la barra tornano opache.

Su AVD Android 37 sono state osservate Home e Libreria in chiaro, Home in scuro e Aspetto con trasparenza ridotta. Il trascinamento della bolla da Home a Libreria ha cambiato correttamente sezione. Le impostazioni dell'AVD sono state riportate a tema chiaro e trasparenza normale. Le schermate locali di confronto sono in `/tmp/songlass-glass-candidate-avd2.png`, `/tmp/songlass-glass-avd-library3.png`, `/tmp/songlass-material-more-glass-dark-home.png` e `/tmp/songlass-material-more-glass-reduced.png`. Non sono una verifica delle prestazioni o del contrasto su tutte le palette e copertine.

`:androidApp:assembleDebug`, `:designsystem:testAndroidHostTest` e `:androidApp:assembleRelease` sono passati; `:androidApp:lintDebug` ha riportato 0 errori e 18 avvisi. L'APK release, firmato con la chiave di sviluppo, è stato installato sul POCO senza cancellare dati e senza aprire Songlass sopra l'app in uso. SHA-256 locale e installato: `4d5b0adbe5a0529ee4bca9a570906048baae14c07aeff018fdcbddcf47e9997e`. La release precedente è conservata in `/home/chara/Work/songlass-material-glass-before-20261027.apk`.

Restano aperti la visione della nuova build sul telefono, un confronto di fluidità su hardware reale, contrasto su sfondi e palette diverse, e la verifica runtime iOS. La firma di sviluppo non è una firma di pubblicazione.
