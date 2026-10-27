# Copertine tornando fra Home e Cerca — 26 ottobre 2026

Sul POCO, in Material Glass scuro, sei sequenze rapide fra Home e Cerca hanno riprodotto il segnaposto colorato sulla prima card di Home già caricata. Una registrazione della release precedente contiene 35 frame rilevati con il segnaposto verde in quella regione. Il conteggio è un'indicazione visiva per questa singola copertina e registrazione, non una misura temporale o un benchmark.

La cache Android ha budget separati per miniature e immagini grandi; l'evizione della versione grande senza una miniatura disponibile è coerente con il sintomo, ma non è stata misurata direttamente. La modifica crea una miniatura sulla coda IO quando una copertina grande viene decodificata con successo, mantenendola nella cache piccola limitata. Il composable può mostrare questa stessa copertina mentre recupera la versione completa; la qualità finale resta invariata.

Con la release candidata, dopo il primo caricamento, la stessa prova di sei sequenze non ha rilevato frame verdi nella regione della prima card Home. Al primo accesso a Cerca dopo il riavvio sono comparsi segnaposto prima del caricamento iniziale. Le registrazioni private sono in `/tmp`, non nel repository; non costituiscono una verifica di tutte le card, stili o condizioni di memoria.

Build `:androidApp:assembleRelease` e `:designsystem:testAndroidHostTest` riuscite. L'APK di prova, firmato con la chiave di sviluppo e installato senza cancellare i dati, ha SHA-256 `edcc9c85b1ef519d3b5684be80c87ce954b52cf2c9e8db5e347ee2eca506f2f6`, verificato anche sul dispositivo. Il precedente è conservato in `/home/chara/Work/songlass-placeholder-before-20261026.apk`.

Da verificare: altre raccolte e schermate, carichi prolungati e pressione memoria, impatto sulla fluidità e iOS. Non è stato aggiunto un test automatico Android che simuli l'evizione della cache.
