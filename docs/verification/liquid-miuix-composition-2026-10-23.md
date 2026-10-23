# Liquid/Miuix: composizione e alone navbar — 23 ottobre 2026

## Ambito e risultato

Su richiesta utente, migliorati Home, Libreria e Cerca dei due stili. Durante il lavoro l’utente ha segnalato un’ombra sotto/destra della navbar Miuix: esclusa la proiezione esterna in scuro, conservando ottica e bordo luminoso. La sagoma blu netta dell’immagine utente non è stata riprodotta nell’AVD corrente e non viene dichiarata risolta.

[Direzione dei due stili](../design/liquid-miuix-composition-2026-10-23.md). Nove file di presentazione modificati: quattro Liquid, quattro Miuix per contenuti/ricerca e il renderer dell’ombra Miuix. Nessun cambiamento a core, preferenze/protocolli, motore audio, dipendenze, asset o font. Material conserva i propri renderer; alcune statistiche usano direttamente la riga Liquid e ricevono la lieve modifica a spaziatura/colore secondario.

Liquid: azione Home compatta, singola raccomandazione editoriale e singolo fissato in riga, campo/scope adattivi con target 44 dp. Multi-raccomandazioni e scaffali restano supportati. Miuix: tipografia derivata dai ruoli nativi, categorie compatte, singolo fissato in card e comandi playlist come pulsanti nativi separati dalle cover. `isAction` distingue i comandi dalle collezioni con icona; callback/key/prefetch conservati. InputField e gestione query/IME Miuix invariati.

## Gate e artefatto

Gate finale offline incrementale passato:

`./gradlew --offline --max-workers=1 -q :core:testAndroidHostTest :designsystem:testAndroidHostTest :androidApp:assembleDebug :androidApp:lintDebug :shared:compileKotlinIosArm64`

1051 test core /129 suite e 36 designsystem /4 suite, zero fallimenti/errori/skipped. Lint 0 errori /18 avvisi. APK Android debug compilato; shared iOS Arm64 compilato come controllo occasionale di compatibilità. Nessuna build pulita o runtime iOS dichiarato; il player iOS rimane la demo muta. Nessun test nuovo che replichi costanti estetiche.

APK installato con `install -r`, avviato nell’AVD `songlass_api37` su `emulator-5554`, API 37 x86_64, GPU host/KVM. SHA256 locale confrontato con quello dell’APK installato:

`d3d58e87b561b195fc2a13a3804e817ffab9bac0a0e7e4f73807191d85963b04`

Percorso: `androidApp/build/outputs/apk/debug/androidApp-debug.apk`.

## Prove native

- Home, Libreria e Cerca nei quattro aspetti Liquid/Miuix × chiaro/scuro acquisiti sulla build finale e ispezionati.
- Stesse pagine e risultati della ricerca «Rammstein» al 150% in chiaro per entrambi gli stili. Campi, contenitori e filtri crescono; alcuni testi secondari mantengono l’ellissi prevista dal renderer, quindi non si dichiara assenza universale di troncamenti.
- Filtro Album raggiunto e selezionato nei due stili; in Miuix provato lo scorrimento orizzontale necessario a raggiungerlo. La libreria nativa mantiene larghezze uguali per i tab; con font grande si vedono meno opzioni contemporaneamente.
- Clear trovato nell’albero accessibile e azionato; query vuota verificata. Nessuna selezione di un brano né comando di riproduzione.
- Comandi playlist Miuix acquisiti dopo scorrimento: pulsanti distinti dalle cover reali. Non sono stati ripetuti i flussi completi di creazione/importazione.
- Preferenze originali e scala font 1,0 ripristinate; controllo dei valori salvati e hash dell’APK installato. Copia privata delle preferenze fuori dal repository.

Due writer con ownership separate, integrazione del parent e review indipendente dei dispatcher Home, scaffali, consumer della riga Liquid e del delta finale comandi/ombra: nessun difetto concreto aperto. Multi-fissati, tutte le code/fogli/statistiche e ogni variante di raccomandazioni restano verificati staticamente, non con una matrice runtime esaustiva.

## Diagnosi circoscritta dell’ombra

Il pannello Miuix applicava `dropShadow` fuori dal layer ottico clippato: raggio 10 dp, offset verticale 3 dp, nero al 18% in scuro. Questo percorso spiega la proiezione sotto e attorno al pannello. In scuro ora è escluso; in chiaro restano raggio/offset/alpha precedenti. Profondità interna della lente e bordo ottico invariati.

Il confronto sulla medesima ricerca scura mostra minore scurimento del contenuto chiaro sotto il bordo della capsula. La misura locale dei pixel esterni è conservata in `shadow-pixels.json`; è soltanto un confronto delle catture, non una misura di qualità/performance generale. Un’ombra nera non spiega da sola il contorno blu duro della foto utente: quel caso resta non riprodotto. Il precedente crash del backend grafico QEMU non è dichiarato risolto.

## Integrità delle evidenze e limiti

Una sostituzione testuale nello script di cattura ha rieseguito il batch iniziale, sovrascrivendo i file `*-before-home/library/search.png` con immagini aggiornate. Questi file sono esclusi dai confronti e non documentano più il prima. Driver e batch sono stati separati per evitare l’esecuzione implicita. Le catture originali `*-dark-before-results.png` e `miuix-shadow-reported.png` sono rimaste intatte e sono le sole basi prima/dopo usate.

`liquid-miuix-current.png` mostra composizioni correnti, senza etichette prima/dopo. `search-before-after.png` e `miuix-shadow-comparison.png` usano le basi originali rimaste valide. Le schermate principali finali e i probe filtro/clear sono stati rieseguiti dopo l’ultima modifica Miuix. La query Liquid del confronto proviene dal primo candidato; il suo renderer è invariato nella rifinitura finale dei comandi playlist Miuix.

Directory locale: `/home/chara/Work/songlass-liquid-miuix-2026-10-23/`. Evidenze: `*-after-*`, `*-large-*`, `*-filter-albums.png`/`.xml`, `*-cleared.png`, `miuix-playlist-actions.png`, `final-restored-home.png`, `artifact.json`, `final-gate.log`, grafo ownership e driver corretti.

Restano aperti approvazione estetica, TalkBack completo, tastiera/hover e RTL nativi, palette OEM, performance release sul telefono e runtime iOS. Nessuna promessa di FPS o qualità sonora da queste modifiche. Nessun push.
