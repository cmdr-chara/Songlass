# Revisione del candidato UI — 26 ottobre 2026

Candidato `98f2155e98242337f91623f45f8afab9c7b5bae6`, basato su `0ffb850f563373ae9bb05267718cd9e03b4ec1a9`.
Il branch Liquid include il branch di audit delle piattaforme e aggiunge una modifica a `LiquidPress.kt`.
La revisione e le correzioni ai driver sono su un worktree isolato; non indicano integrazione in main.

## Verifiche e limiti

- Il run GitHub Actions 40365730022 ha compilato baseline e candidato `f270ba9f`, eseguendo test host,
  lint e APK debug; la cattura successiva è fallita. Il run 40371690300 ha compilato il candidato esatto
  `98f2155e` ma non ha eseguito test e lint in quel passaggio; la prova interattiva si era fermata.
- Causa della prova interattiva: il selettore esigeva `clickable=true` anche sulla tab selezionata;
  l'albero Android reale esponeva Home selezionata, abilitata e focalizzabile ma non cliccabile.
  Il selettore corretto accetta questo stato e richiede ancora cliccabilità per la destinazione.
  Tre test sintetici di regressione passano, senza includere il dump originale nel repository.
- APK esatto CI `e68f0f457a10a397e0b82d71b95d51d70271d8585c70bbf82f6a360ea1e459c4`, installato
  in AVD separato `songlass_liquid_review` / `emulator-5558` con KVM e GPU host, Vulkan dell'emulatore
  disabilitato e media sintetici. La prova ha completato pressione/rilascio e trascinamento Home → Libreria → Home;
  sette immagini originali sono in `/home/chara/Work/songlass-liquid-review-smoke-20261026/`.
- Il controllo dell'activity ora riconosce anche `topResumedActivity` di Android 37, mantenendo la verifica
  dell'activity corretta. Il primo tentativo della matrice falliva per questa differenza e non è una prova UI.
- Acquisite 18 schermate del candidato (Home, player, Aspetto × tre stili × chiaro/scuro),
  su dati sintetici; report e originali sono in `/home/chara/Work/songlass-liquid-review-matrix-20261026-v2/`.
  Questo controllo non copre tutte le sezioni e non confronta automaticamente il candidato con main.
- Su Material una card intermedia del carosello mostra testo e scrim troppo sbiaditi; il codice che
  applica opacità a entrambi è invariato rispetto a main. Contrastare il problema richiede una prova
  di scorrimento e delle copertine, oltre alla cattura statica.
- La deformazione durante il trascinamento taglia e disallinea visibilmente le etichette quando la lente passa
  sopra i glifi. Ripetuta la stessa prova sull'APK baseline `0ffb850` (SHA-256
  `ff079ddd68cd3b64088269561e2d63addb46efbc5fa452707f37bfabebcb8342`): l'immagine
  `/home/chara/Work/songlass-main-review-smoke-20261026/04-drag-library.png` mostra lo stesso problema.
  Non è una prova di prestazioni, accessibilità o qualità della resa su telefono.

Sono aperti il confronto completo con main e le prove complete di accessibilità, testo grande,
prestazioni, telefono e iOS. I dati dell'AVD personale sono conservati. Non è stata eseguita alcuna fusione
né pubblicazione di questi cambiamenti.

Il primo cambio di APK nell'AVD isolato si è bloccato con errori del renderer grafico. Dopo il riavvio
senza cancellazione dell'AVD, la prova baseline ha completato sette acquisizioni; non si attribuisce il
blocco a Songlass. Lo screenshot Material segnala il problema preesistente di opacità, ma non è stato
ancora acquisito un confronto baseline corrispondente.
