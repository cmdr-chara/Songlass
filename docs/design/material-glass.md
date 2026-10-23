# Material Glass — token estratti da Figma

**Riferimento storico del concept.** Dal 23 ottobre il sistema corrente di tipografia, forme e movimento è descritto in [Material Glass: sistema del tema](material-system-2026-10-23.md). Le misure Figma sotto non sono specifiche ufficiali Google.

Fonte: file Figma Community "Google Sea Glass (Community)", esportato il 2026-10-17,
decodificato dal formato `fig-kiwi` (valori esatti, non campionati da immagine).
Verificare e rispettare la licenza del file Community. Non usare marchi Google/Gemini né il font
Google Sans Flex senza averne verificato la licenza.

## Palette dell’app (aggiornamento 2026-10-20)

La tavola seguente descrive i token originali di riferimento. Nell’app Android i colori
semantici seguono ora la palette scelta nelle impostazioni del telefono: ruoli nativi
`system_*_light/dark` da Android 14, palette tonali native su Android 13. Lo stile del
vetro e le forme restano Material Glass; il colore globale non deriva più dalla copertina.
iOS conserva un fallback viola. Dettagli e verifiche in
[navbar e colori di sistema](../verification/navbar-polish-system-colors-2026-10-20.md).

## Struttura del file

Una sola pagina con tre frame da 912 px di larghezza:
- **Thumbnail** (912×722): barra a schede "Photos / Collections / Create", campo "Ask Gemini", pulsante tondo.
- **Material** (912×298): sei bottoni tondi 105×104, uno per colore della palette.
- **Components** (912×636): due sfondi di riferimento, toolbar a pillola, pulsante quadrato, pulsante "Compose",
  tre varianti dello stesso bottone (raggio pieno / raggio 52) con opacità del riflesso diverse.

## La ricetta del vetro (identica per ogni elemento, cambia solo il colore)

Ogni superficie ha **3 riempimenti** e **8 effetti**. `C` = colore della superficie, `C'` = sua versione chiara.

### Riempimenti (dal basso verso l'alto)
1. Bianco, opacità 25%, blend **LUMINOSITY**.
2. `C` pieno, opacità 33%, blend normale.
3. Gradiente lineare verticale bianco 100% → bianco 75%, opacità 15%, blend **SOFT_LIGHT**.
   Nelle varianti "più lucide" questa opacità sale a 0.60 / 0.84 / 0.85.

### Effetti
| # | Tipo | Colore | Offset | Raggio | Spread | Blend | Note |
|---|---|---|---|---|---|---|---|
| 1 | **GLASS** (vetro nativo Figma) | nero 25% | 0, 4 | blur **47** | 0 | normale | refractionRadius **23**, refractionIntensity **0.42**, chromaticAberration **0.5**, bevelSize 1, specular 0, reflection 0 |
| 2 | Inner shadow | bianco 25% | 0, 20 | 29.4 | 0 | normale | luce interna dall'alto |
| 3 | Inner shadow | `C` 7% | 0, 5 | 5 | 0 | normale | bordo colorato |
| 4 | Inner shadow | bianco 17% | 0, −21 | 31.1 | −7 | **LINEAR_DODGE** (add) | riflesso dal basso |
| 5 | Drop shadow | nero 15% | 0, 22 | 3.3 | 0 | normale | ombra di contatto (25% e y=5/15 in alcune varianti) |
| 6 | Drop shadow | `C'` 70% | 0, 29 | 8.9 | −20 | **SCREEN** | bagliore colorato sotto, effetto "gonfio" |
| 7 | Grain | nero 25% | 0, 4 | 2.4 | — | normale | grana, noiseSize 100 |
| 8 | Noise (duotone) | bianco 30% / nero 10% | — | 4 | — | normale | noiseSize 2, densità 0.35, opacità 0.25 |

Il vetro di Figma (effetto 1) è **blur dello sfondo + rifrazione + aberrazione cromatica**:
serve quindi una libreria con backdrop reale, la stessa usata per lo stile Apple (vedi CLAUDE.md).
Senza blur (fallback) restano riempimenti, ombre interne, bagliore e grana.

## Palette (`C` → bagliore `C'`)

| Ruolo | `C` | `C'` (bagliore) | Testo/icona sopra |
|---|---|---|---|
| Rosso | `#FF0000` | `#FFC6C6` | `#862F2F` |
| Arancio | `#FF5E00` | `#FFDBC6` | — |
| Lime | `#D5FF00` | `#F6FFC6` | — |
| Verde | `#00FF44` | `#C6FFD6` | — |
| Blu | `#0059FF` | `#C6DAFF` | — |
| Blu (campo testo) | `#0044FF` | `#C6D6FF` | `#2F4686` |
| Azzurro | `#0099FF` | `#C6E8FF` | `#2F6386` |
| Viola | `#9500FF` | `#E7C6FF` | `#622F86` |
| Magenta | `#BF00FF` | `#F1C6FF` | `#702F86` |
| Rosa-rosso | `#FF002F` | `#FFC6D1` | `#862F3F` |

Regola osservata: il colore del testo è una versione scura e desaturata di `C`
(saturazione ~48%, luminosità ~35%); il bagliore `C'` è `C` con luminosità ~89%.

Sfondi di riferimento: lilla `#F3EDF7`, grigio-azzurro `#F8FAFD`, bianco `#FFFFFF`.
Selezione dentro la barra a schede: pillola bianca al 50%, raggio pieno.

## Forme e misure (px del file)
- Pillole: altezza 104, raggio 97 (cioè completamente arrotondate). Bottone tondo 105×104.
- Toolbar: 404×104, raggio pieno. Pulsante quadrato: 92×92, raggio 24. Pulsante "Compose": 299×117, raggio 32.
- Varianti del bottone tondo con raggio 52.
- Icone in riquadri 38×38.

## Tipografia
- Google Sans Flex, 30 px (29 per "Compose"), interlinea 100%, spaziatura 0.
- Assi variabili: peso **500** (550 per "Compose"), roundness **100**, width 100, optical size 18, grade 0, slant 0.
- Fallback libero: Roboto Flex (ha peso, width, optical size, grade; **non** ha l'asse roundness).

## Note per l'implementazione in Compose
- Blend mode: LUMINOSITY e SOFT_LIGHT non hanno equivalenti diretti in tutte le piattaforme;
  approssimare (es. bianco a bassa opacità con blend normale) e confrontare a occhio.
- Inner shadow e drop shadow con spread negativo: non sono nativi in Compose, servono
  `drawBehind` con blur o shader. Lo screen-blend del bagliore si fa con `BlendMode.Screen`.
- Grana/noise: texture di rumore statica a bassa opacità (generata una volta, non ad ogni frame).
- Le misure del file sono pensate per una tavola da 912 px: vanno riportate in dp
  (probabile fattore ~÷2,4-2,6, da decidere confrontando con la pillola di una tab bar reale).
