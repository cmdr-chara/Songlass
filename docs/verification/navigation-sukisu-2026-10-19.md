# Navigation bar: lente ispirata al video SukiSU — 2026-10-19

L’utente preferisce la bolla e il materiale di SukiSU e ha precisato che ponte e
bolla Cerca possono restare. Riferimento esclusivamente visivo: video locale
`/home/chara/Downloads/Telegram Desktop/video_2026-10-19_10-14-52.mp4`, soprattutto
la lente sollevata attorno ai secondi 1–3 e la selezione a riposo nei secondi 5–8.
Nessun codice SukiSU consultato o copiato, nessun asset importato dal video.

## Risultato

- Liquid conserva la propria struttura: pillola Home/Libreria, Cerca separata,
  ponte/fusione, trascinamento e compattamento con mini player durante lo scroll.
- `GlassLook.navigationSelectionSurface` torna a fornire una lente Haze indipendente:
  stesso sfondo della pagina, non un filtro della barra o del testo. Rifrazione al
  bordo, riflesso diagonale, ombra corta e tinta stabilizzante per la leggibilità.
  Base della barra leggermente più trasparente e meno bianca.
- La lente si solleva e si ingrandisce durante il gesto (fino a +42% verticale,
  +10% orizzontale); icona ed etichetta rispondono insieme. Un cambio scheda con
  tocco mantiene un breve sollevamento, seguito da ritorno elastico. Interrompere
  il movimento con Cerca azzera il sollevamento residuo.
- Material mantiene capsula unica, selezione tonale su icona/etichetta e ripple.
  Ora un solo indicatore scorre tra le destinazioni, anziché far scomparire e
  riapparire indicatori distinti. Override Material della superficie conservato.
- Riduci trasparenza usa il fallback opaco senza Haze; Riduci movimento azzera
  sollevamento/ingrandimento e sposta la selezione immediatamente.

L’ottica della lente è costante: si animano trasformazioni, non blur o shader.
Rispetto alla revisione HIG precedente, la selezione Liquid aggiunge nuovamente
un filtro circoscritto alla sua area. Non sono stati misurati nuovi tempi GPU e
non si rivendica un miglioramento delle prestazioni del rendering. L’ottimizzazione
precedente del core e tutte le animazioni del player restano nel workspace.

Le HIG [Tab bars](https://developer.apple.com/design/human-interface-guidelines/tab-bars)
e [Materials](https://developer.apple.com/design/human-interface-guidelines/materials)
sono state ricontrollate nella versione Markdown ufficiale. Dimensioni e parametri
ottici sono scelte di Songlass per la preferenza espressa dall’utente, non valori
prescritti da Apple. Nessuna dipendenza aggiunta.

## Verifica

- Build debug, lint Android e compilazione condivisa Kotlin iOS Arm64 passati.
- Controllati Liquid e Material in chiaro/scuro su copertine reali, oltre alla lente
  Liquid durante il trascinamento. La rifinitura finale di trasparenza/contrasto
  interessa solo Liquid; screenshot finali distinti da quelli della prima passata.
- Nessuna suite core ripetuta per questa modifica grafica. iOS non eseguito.
- Screenshot, script del controllo e copie precedenti dei quattro file modificati:
  `/home/chara/Work/songlass-verification-2026-10-19/navigation-sukisu-refinement/`.
- Nessun commit o push.

Cerca Liquid verificata con campo focalizzato e tastiera; preferenze ripristinate a
Liquid/Sistema. Processo attivo e nessuna FATAL EXCEPTION nel suo log osservato.
APK installato senza cancellare dati ed esportato in:
`/home/chara/Work/Songlass-exports/Songlass-2026-10-19-navigation-sukisu.apk`.
