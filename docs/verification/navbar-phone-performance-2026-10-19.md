# Navbar sul telefono reale: bolla bloccata e costo per frame (2026-10-19)

Segnalazione dell'utente sull'APK `Songlass-2026-10-19-player-navbar-optimized`: «in Miuix la bolla
lagga tantissimo con la navigation bar, includendo in Liquid Glass». Telefono Xiaomi `24095PCADG`
(`YD6DZDFA7DEAFQTG`), Android 16, Mali-G615 MC2, 120 Hz, 335 brani.

## Causa principale: la bolla non seguiva il dito

Registrazione dello schermo a 10 fps durante il trascinamento (APK di partenza, Miuix): la lente si
gonfiava ma **restava ferma sulla tab di partenza** finché il dito si muoveva, poi saltava al rilascio.
Il rilascio sceglieva comunque la tab giusta, perché la destinazione interna avanzava.

Ogni evento del puntatore riavviava `Animatable.animateTo` verso il nuovo bersaglio. Un'animazione
Compose appena avviata passa il primo frame a tempo zero; il telefono consegna un evento touch a ogni
frame, quindi l'animazione veniva annullata e riavviata senza mai avanzare. Sull'emulatore gli eventi
arrivano meno spesso, per questo il difetto non era emerso. Stesso schema in:

- Miuix: posizione della lente (`snapshotFlow` + `collectLatest { animateTo }`) e cedimento del pannello;
- Liquid: `bubbleX` durante il trascinamento e inclinazione `liquidPress` verso il dito.

Correzione: `designsystem/foundation/SpringFollower`, una molla a massa unitaria con lo stesso
smorzamento e la stessa rigidità di `spring(...)` (0,93/950 lente Miuix, 0,88/460 pannello Miuix,
0,85/2200 bolla Liquid, 0,9/900 inclinazione), integrata frame per frame verso un bersaglio che il dito
sposta liberamente. Al rilascio le animazioni di assestamento esistenti ripartono con la velocità
dell'inseguitore. Riduci movimento invariato (spostamento immediato). Verifica video sul telefono:
in Miuix e in Liquid la bolla, il ponte e l'inclinazione seguono il dito in modo continuo e il rilascio
seleziona la tab sotto il dito.

## Lavoro per frame eliminato (nessun effetto ridotto)

- **Liquid, `TabPill` ricomposta a ogni frame** durante l'animazione del colore della tab: `tabTint`
  leggeva lo stato animato nello scope della pillola e ricreava i modifier dei vetri Haze. Ora icona ed
  etichetta sono `TabLabel`/`TabIcon` con scope proprio. Atrace con marker di composizione, 15 s:
  `TabPill` 305 → 46 ricomposizioni (le rimanenti sono cambi di tab reali). Stessa correzione nella
  barra Material (`MaterialNavigationItem`).
- **Liquid, lenti trasparenti**: la lente del cerchio Cerca (non selezionata) e quella della pillola
  (con Cerca selezionata) a alpha 0 costavano comunque un passaggio Haze per frame. Ora non sono composte
  finché la loro opacità è zero; la dissolvenza resta identica.
- **Miuix, pannello**: gli `effects` di `drawBackdrop` vengono rieseguiti a ogni stato letto. Le due
  barre di base leggevano `pressure()` senza usarlo e il bagliore sotto la lente (posizione) nel loro
  `onDrawSurface`: ridisegno e ricostruzione della catena di blur a ogni frame. Ora la pressione si legge
  solo nella lente e il bagliore (`NavigationGlow`) è uno strato proprio tra superficie e contenuto,
  con lo stesso ritaglio, ordine e aspetto.

## Misure (`gfxinfo framestats`, 20–26 s di trascinamento senza cambio pagina)

Script e dati grezzi: `/home/chara/Work/songlass-navbar-perf-2026-10-19/` (`framestats.py`,
`*-summary.json`, `*-frames.json`). A = APK di partenza (debug), B = correzioni (debug),
C = correzioni (release R8 firmata con chiave debug). Millisecondi, p50 / p99.

| Fase | Liquid A | Liquid B | Liquid C | Miuix A | Miuix B | Miuix C |
|---|---|---|---|---|---|---|
| Animazione + ricomposizione | 3,92 / 9,40 | 0,64 / 3,37 | 0,30 / 1,08 | 2,51 / 4,73 | 0,35 / 1,16 | 0,24 / 0,62 |
| Registrazione disegno | 5,10 / 11,76 | 1,82 / 4,12 | 1,15 / 3,02 | 1,54 / 5,56 | 1,28 / 2,47 | 0,83 / 1,86 |
| RenderThread | 4,44 / 6,67 | 4,57 / 7,30 | 5,23 / 10,73 | 2,97 / 6,72 | 3,64 / 5,24 | 4,25 / 8,36 |
| GPU | 8,81 / 12,84 | 9,93 / 13,27 | 10,45 / 14,82 | 6,90 / 11,66 | 7,38 / 11,52 | 7,82 / 12,62 |
| Frame totale | 26,77 / 50,37 | 16,11 / 28,63 | 14,50 / 29,86 | 13,03 / 30,58 | 11,92 / 18,39 | 11,67 / 21,03 |
| Frame oltre 2 intervalli | 89% | 41% | 20% | 8,6% | 2,7% | 4,3% |

In A la bolla era ferma; in B/C bolla, ponte e inclinazione si muovono davvero, per questo GPU e
RenderThread salgono leggermente pur con meno lavoro sul thread UI. Il gesto è manuale: confronto
direzionale, non benchmark. Temperatura CPU circa 60 °C durante le prove, stato termico 0.

## Limiti e lavoro aperto

- In Liquid la **GPU** (≈10 ms p50 con 4–5 vetri Haze in movimento) supera il budget di 8,3 ms a
  120 Hz: è il limite residuo, non affrontato senza toccare la qualità del vetro.
- La build debug pesa sul thread UI (B contro C); per provare la fluidità usare la release.
- Non verificati: iOS reale, accessibilità con TalkBack, Material sul telefono (solo compilazione).
- Diagnostica solo debug aggiunta: `debug/ComposeTraceReceiver` inoltra i marker di composizione del
  compilatore ad `android.os.Trace` (`am broadcast -a dev.cmdrchara.songlass.debug.COMPOSE_TRACE
  -n dev.cmdrchara.songlass/.debug.ComposeTraceReceiver --ez on true`), nessuna dipendenza.
