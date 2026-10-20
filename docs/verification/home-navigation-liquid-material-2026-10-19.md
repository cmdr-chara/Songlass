# Liquid e Material: revisione dalle reference — 2026-10-19

## Fonti e decisioni

Riferimenti già raccolti in `/home/chara/Work/songlass-design-references-2026-10-19/`:
Apple Music e Podcasts (`apple-07`, `apple-11`), composizione musicale ordinata Google Design
(`material-04`), Google Clock e Photos e illustrazioni ufficiali della scala tipografica.
Gli screenshot store non certificano una specifica versione del sistema operativo.

Rilette le [HIG sui materiali](https://developer.apple.com/design/human-interface-guidelines/materials)
e le [HIG sulle tab bar](https://developer.apple.com/design/human-interface-guidelines/tab-bars):
Markdown ufficiale aggiornato e conservato nella cartella di lavoro di questa revisione.
Il lettore web non gestisce il loro content-type Markdown; acquisizione diretta dal sito Apple.
Vetro nella navigazione, etichette riconoscibili e ricerca dedicata sono coerenti con questi
principi. La lente più voluminosa e il ponte restano adattamenti Songlass già richiesti.

Material: [Google Design, ricerca Expressive](https://design.google/library/expressive-material-design-google-research),
[ruoli del sistema in Compose](https://developer.android.com/develop/ui/compose/designsystems/material3)
e [navigation bar](https://developer.android.com/develop/ui/compose/components/navigation-bar).
Colore, dimensione e contenimento distinguono l’azione principale dal consiglio di un album.
Il concept musicale con copertine disordinate (`material-05`) è un controesempio della ricerca,
non una UI da replicare. La selezione che comprende icona ed etichetta e il vetro Material
rimangono scelte intenzionali di Songlass, non requisiti universali M3.

## Risultato

- Liquid: carosello editoriale da massimo 208 dp per elemento, motivazione sopra, cover
  quadrata e metadati esterni sotto. Le raccolte usano un mosaico di copertine reali e un
  simbolo decorativo dell’azione: Shuffle All non appare più come un singolo album casuale.
  Press feedback esistente, raggi 14 dp e leggibilità dei titoli fino a due righe.
- Barra Liquid: base Regular più diffusa e meno cromatica sopra le copertine, rifrazione
  della base ridotta. Lente indipendente, volume, trascinamento, ponte, Cerca separata e
  mini player non vengono rimossi o sostituiti. Nessun filtro animato aggiunto.
- Material: raccolte come azioni tonali con simbolo espressivo, titolo, conteggio e mosaico;
  consiglio album in una card orizzontale più quieta con copertina, motivo e artista.
  Callback musicali e ordinamento condivisi restano quelli di HomeHighlight.
- Titoli Material: 32/40 sp Medium per le pagine principali; titolo e Indietro nella stessa
  riga per Impostazioni, EQ e filtri libreria tramite BackPageTitle.
- Barra Material: 72 dp minimi con altezza che segue il font, icona 24 dp e label 12/16 sp;
  base tonale più stabile, bordo sottile, nessuna sovrapposizione di riflessi e grana sulla base.
  Un solo indicatore scorrevole intorno a icona ed etichetta, ripple conservato. Traslazione
  dell’indicatore corretta in funzione della direzione RTL.

Nuove composizioni nei moduli dei rispettivi look; nessun controllo sullo stile nelle
schermate, nessun cambiamento al core o ai sorgenti Miuix. Riduci movimento e trasparenza
conservano i percorsi esistenti; il fallback della barra Material è opaco e tonale.
Nessuna dipendenza, font o asset esterno aggiunto; nessun codice Apple/Google/SukiSU copiato.

## Verifica mirata

Comando riuscito, log `build-final.log` (26 s):

```bash
./gradlew :androidApp:assembleDebug :androidApp:lintDebug :shared:compileKotlinIosArm64 --console=plain
```

Installazione `adb -s emulator-5554 install -r`: Success, dati preservati.
`git diff --check`: riuscito. Nessuna nuova suite di test o commit/push.

Artefatti in `/home/chara/Work/songlass-apple-material-2026-10-19/`:

| Prova | Evidenza |
|---|---|
| Baseline prima delle modifiche | `before-liquid-light.png`, `before-material-light.png` |
| Home Liquid chiara/scura | `after-liquid-light.png`, `after-liquid-dark.png` |
| Home Material chiara/scura | `after-material-light.png`, `after-material-dark.png` |
| Navigazione Material | `material-library-dark.png`, `material-search-dark.png`: tap sui tab riusciti; ricerca aperta come landing |
| Trascinamento Liquid | `liquid-library-after-drag.png`: Home → Libreria riuscito |
| Ricerca Liquid | `liquid-search-focused.xml`: EditText focused=true e screenshot tastiera; secondo tocco Cerca esercitato |
| Nuovo consiglio album | `material-album-opened.png`: si apre One Of The Boys con i suoi dati; nessuna riproduzione avviata |
| Intestazione Material | `material-settings-compact.png`: titolo e freccia nella stessa riga |
| Processo | Attivo dopo le interazioni; nessuna voce Songlass nel buffer crash letto |

Sull’emulatore rimane Liquid Glass con aspetto Sistema; il valore originale dell’aspetto è
stato ripristinato. Nessun telefono fisico, file musicale, consenso Google o Gemini toccato.
Le impostazioni temporanee della cattura hanno riguardato esclusivamente stile e aspetto.

Sono prove dei soli stati acquisiti. Non equivalgono a una verifica completa di mini player,
font estremi, TalkBack, RTL runtime, fluidità GPU o tutti gli schermi. La compilazione shared
iOS non prova l’esecuzione su un dispositivo iOS. Le dimensioni ottiche sono scelte di questa
implementazione originale; non si rivendica equivalenza pixel per pixel con app Apple o Google.
