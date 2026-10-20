# Navigazione: revisione dalle linee guida Apple, 19 ottobre 2026

**Aggiornamento successivo:** l’utente ha preferito la lente del video SukiSU,
confermando ponte e Cerca separata. L’overlay di questa revisione è stato sostituito
come descritto in [navigation-sukisu-2026-10-19.md](navigation-sukisu-2026-10-19.md).
Ricerca, struttura delle tab e compattamento restano validi.

## Fonti primarie consultate

- [HIG Tab bars](https://developer.apple.com/design/human-interface-guidelines/tab-bars)
- [HIG Search fields](https://developer.apple.com/design/human-interface-guidelines/search-fields)
- [HIG Materials](https://developer.apple.com/design/human-interface-guidelines/materials)
- [WWDC25, Meet Liquid Glass](https://developer.apple.com/videos/play/wwdc2025/219/)
- [WWDC25, Get to know the new design system](https://developer.apple.com/videos/play/wwdc2025/356/)
- [WWDC25, Build a UIKit app with the new design](https://developer.apple.com/videos/play/wwdc2025/284/)

Le pagine HIG restituiscono al browser testuale un segnaposto JavaScript. Letti
integralmente i Markdown ufficiali, seguendo i link presenti nelle pagine:
`https://developer.apple.com/design/human-interface-guidelines/{tab-bars,search-fields,materials}.md`.
Copie temporanee di consultazione in `/tmp/songlass-apple-guidelines/`, non incluse nell'app.

## Dalle indicazioni alla modifica

- Tab bar: destinazioni stabili, icone ed etichette leggibili, accessorio di riproduzione
  e ricerca separata. Conservati Cerca, ponte liquido, trascinamento e mini player.
- Materiale: Regular per proteggere i contenuti in primo piano, effetti misurati e
  selezione come overlay sottile. Rimossa la seconda lente Haze della selezione:
  barra e selezione non sovrappongono due filtri del vetro. Rifrazione/riflessi più
  contenuti; lo sfondo resta visibile ma diffuso. L'elasticità del gesto resta.
- Ricerca: il pulsante separato porta subito in modifica con tastiera visibile;
  una nuova attivazione riporta il focus anche se la pagina è già aperta. In Material
  resta la landing di ricerca; recents, suggerimenti e filtri non sono rimossi.
- Feedback: evidenza di selezione nel cerchio Cerca, gruppo di tab accessibile unico,
  etichette da 12 sp e altezza della barra adattata a testi grandi nei due stili.
- Compattamento: scroll in giù compatta e scroll opposto riallarga con isteresi,
  senza obbligare a tornare in cima. Material conserva il proprio comportamento.

Dimensioni e parametri Haze sono scelte locali, non specifiche Apple né una replica
del rendering nativo di UIKit. Nessuna nuova dipendenza, asset o codice Apple copiato.

## Verifica

Build debug Android completata con `./gradlew -q :androidApp:assembleDebug`.
Nessuna suite core ripetuta; nessun commit o push. iOS non eseguito su questa macchina Linux.

APK installato con `adb -s emulator-5554 install -r`. Eseguiti soltanto i controlli
mirati: campo Cerca focalizzato e tastiera visibile al primo tocco, tastiera
riaperta da un secondo tocco dopo averla chiusa, compattamento verso il basso e
riapertura con scroll opposto prima del bordo superiore della lista.
Confrontati visivamente Liquid chiaro/scuro e Material chiaro/scuro; ripristinate
le preferenze originali Liquid/Sistema. Playback usato per mostrare il mini player,
lasciato in pausa. Processo Songlass vivo al termine.
Screenshot e script in `/home/chara/Work/songlass-verification-2026-10-19/navigation-apple/`.
APK: `/home/chara/Work/Songlass-exports/Songlass-2026-10-19-apple-nav.apk`.

La verifica non equivale a certificazione di accessibilita o equivalenza con UIKit;
iOS e dimensioni di testo estreme non sono stati eseguiti in questa sessione.
