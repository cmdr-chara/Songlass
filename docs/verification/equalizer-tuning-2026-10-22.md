# Bassi, alti e numero di bande EQ — 22 ottobre 2026

## Perimetro e compatibilità

Incremento 4, base `8bbffa6`. Nessuna nuova dipendenza né pubblicazione. Bassi e alti
sono shelf a 100 Hz e 10 kHz, ±12 dB a passi di 0,5 dB; default 0 dB. Seguono il master EQ
e valgono per tutte le uscite. I filtri usano il DSP EQ esistente e il suo headroom stimato.
Layout 5, 10 (default), 15 e 31 bande. Il formato dieci conserva frequenze e Q precedenti.

Le curve sono indipendenti per layout, fallback manuale e uscita. Al primo uso di un layout
si interpola in frequenza logaritmica la curva dieci; i cambi di formato non riscrivono
le altre curve. Il vecchio `equalizer.gains` resta sempre a dieci valori. Le nuove curve
usano `equalizer.bands5|15|31` e gli analoghi suffissi dei binding output, inclusi nella
allowlist backup v1. Importazione, catalogo AutoEQ, preset, eliminazione binding e restore
conservano le curve non interessate. Nessuna migrazione con scritture all'avvio.

| Opzione | SettingsTarget | SettingsArea | Chiave backup |
|---|---|---|---|
| Bassi | EqualizerBass | Sound | settings.eq_bass_db |
| Alti | EqualizerTreble | Sound | settings.eq_treble_db |
| Numero bande | EqualizerBands | Sound | settings.eq_band_count |

IT/EN, sinonimi, valore corrente e destinazione della ricerca presenti. Reset Suono ripristina
0/0/10 preservando curve e correzioni salvate. Persistenza prima dello stato, invalid input,
fallimenti di scrittura e guardia restore coperti. Configurazione e interpolazione in core.
La demo iOS muta non espone questi target e disabilita i nuovi controlli.

## UI nei tre stili

Gruppi, ValueSlider, FilterChips e ActionButton passano da GlassLook; nessun ramo per stile
nelle schermate. I grafici a 15/31 bande scorrono in orizzontale con etichette non arrotondate
a frequenze duplicate. Bassi/alti hanno slider, ±0,5 e Ripristina. Etichette accessibili dei
pulsanti esprimono azione e unità; testo breve visibile per evitare il troncamento sul POCO.

## Compilato e testato

Gate Android offline incrementale finale, exit 0:

```bash
./gradlew --offline -q :core:testAndroidHostTest :designsystem:testAndroidHostTest :androidApp:assembleDebug :androidApp:lintDebug
```

- 1003 test core / 125 suite e 36 design system / 4 suite, zero failures/errors/skipped.
- 20 nuovi test: 15 layout/filtri/curve/output/import/backup e 5 preferenze/ricerca/reset/guardie.
- Lint zero errori e 18 warning. Log `/tmp/songlass-eq-gate.log`.
- APK debug compilato, installato con `-r` e avviato, dati utente conservati.
- iOS non compilato in questo incremento, come richiesto dall'utente. Nessuna prova iPhone.

APK `androidApp/build/outputs/apk/debug/androidApp-debug.apk`, SHA-256:
`7f2d61e0d12993d7f3f0831ed15d48034ec4f93ff35ee05d210ddd79ab04d4b8`.

## Provato sul POCO

Seriale `YD6DZDFA7DEAFQTG`, Android 16, APK finale e PID 13735:

- `PASS audio-equalizer` alle 17:31:35: PCM signed16/float32 a 48 kHz, risposta RMS dei
  quattro layout confrontata con la curva core; fino a 33 filtri e risposta dei due shelf.
- Media3: 31 bande + due shelf su entrambe le voci del crossfade; cambi live di formato
  e tono, bypass master, reset Suono, curve conservate e avanzamento coda una sola volta.
- Regressioni sullo stesso APK: `PASS audio-replaygain` 17:31:17, `PASS audio-transport`
  17:31:24 e `PASS audio-effects` 17:31:31. Log `/tmp/songlass-eq-final-native.log`.
- Probe con graph, preferenze in memoria e WAV sintetico isolati. Nessuna modifica alle
  curve o alle preferenze EQ dell'utente; 0/0/10 predefiniti osservati nella UI reale.
- Liquid scuro osservato nella cattura finale `/tmp/songlass-eq-liquid-final.png`;
  gerarchia con Bassi/Alti, ±0,5, Ripristina e selezione 5/10/15/31. L'utente conferma
  «Sì, leggibili per intero» per i pulsanti corretti.

I tocchi ADB root continuano a essere ignorati su vari controlli; causa non isolata.
La conferma di leggibilità non dimostra l'azione dei pulsanti o i gesti del grafico.
Material/Miuix finali, interazioni complete, chiaro/scuro, testo grande e TalkBack non
provati sul telefono. Nessun ascolto umano o misura dell'uscita fisica, qualità acustica,
true peak, Bluetooth/USB/auto. I probe PCM e Media3 non sostituiscono queste verifiche.
