# Liquid: lente integrata e proporzioni compatte — 22 ottobre 2026

## Direzione concordata

L’utente ha trovato la navbar troppo larga e ha indicato SukiSU come riferimento preferito. La rifinitura passa quindi dalla sola ricchezza ottica a una capsula più raccolta, con selezione contenuta. Le catture locali dello studio SukiSU del 19 ottobre sono riferimento visivo, non codice importato; in particolare la cattura miuix-home-glass è una UI Preview, non viene presentata come screenshot della release ufficiale.

Con testo normale, larghezza massima dell’insieme da 360 a 272 dp e altezza da 64 a 56 dp. Cerca resta separata con distanza di 8 dp; il ponte compare con la pressione. Larghezza e altezza crescono con il testo di sistema. Il sollevamento della lente passa da +10%/+42% a +4%/+16% in larghezza/altezza; gli stessi coefficienti sono usati dal percorso shader e da quello Haze di fallback. Label, ruoli dei tab e aree di tocco da almeno 56 dp restano disponibili. Material e Miuix hanno override di altezza e composizione propri e non adottano queste nuove proporzioni.

## Ottica

Le lenti di selezione di capsula e Cerca ora condividono cattura, blur e shader della superficie Android. Nel percorso unificato non si crea più il secondo effetto Haze per la selezione. I controlli continuano a usare bubbleX, lift, travelLift e SpringFollower esistenti; geometria e opacità vengono lette al disegno, tramite dati locali al LiquidLink. La lente può oltrepassare il contorno della barra durante il sollevamento. Il legame viene rimosso alla dismissione e non è un singleton.

Il materiale aggiunge una risposta cromatica tenue con una lettura esterna del backdrop già filtrato, vicina al contorno. Non è una pipeline completa di riflessioni ambientali, non aggiunge un secondo blur e non simula HDR o dispersione spettrale. La lente ha tinta e luce differenziate per apparire sollevata, anche in scuro. Il fallback solido conserva un indicatore di selezione.

Nessuna dipendenza o asset nuovo, nessun codice GPUI/Apple importato. iOS conserva il renderer Haze precedente con le proporzioni compatte; mini player e morph del player restano sul percorso esistente. Le note della prima superficie unificata rimangono uno storico, non la descrizione del nuovo renderer.

## Verifica

- Gate Android passato: 1.051 core +36 design system, zero failure/error/skipped; APK debug e lint 0 errori/18 warning.
- Shared iOS Arm64 compilato nel gate compatto integrato. Non è una prova runtime iOS.
- APK finale installato nell’emulatore songlass_api37, KVM/GPU host. Controllati Liquid chiaro/scuro, la lente sotto trascinamento e la fusione. Screenshot aggiuntivo al 150% per leggibilità e crescita della barra.
- La riga singola degli anniversari è stata controllata nei sei aspetti dei tre temi; report separato single-anniversary-layout-2026-10-22.md.
- Nel primo candidato la sintassi numerica 1.0h era respinta da AGSL e attivava il fallback: corretta in half(1.0) e verificata sul renderer reale prima delle misure. La compilazione Kotlin da sola non prova uno shader RuntimeShader.

### Misura circoscritta del candidato compatto

Baseline: APK locale con prima superficie unificata, commit 0d89834. Candidato: lente integrata e geometria compatta. Stesso AVD, stessa Libreria scura e nessuna compilazione in parallelo. Due pressioni/trascinamenti entro la destinazione Libreria riscaldano il percorso; poi reset gfxinfo e sei gesti da 700 ms con assestamento di 600 ms. La Home diversa non entra nella scena misurata.

| Indicatore | Baseline | Compatto |
|---|---:|---:|
| Frame | 488 | 479 |
| Janky | 6 (1,23%) | 7 (1,46%) |
| Frame p50/p90/p95 | 16 /24 /27 ms | 16 /16 /16 ms |
| GPU p50/p90/p95 | 11 /16 /20 ms | 12 /14 /14 ms |

Dati: evidence/liquid-compact-2026-10-22/comparison.json. È una sequenza debug, non una certificazione release: il p95 GPU migliora in questa prova, la mediana GPU aumenta di 1 ms e i frame janky sono uno in più. I tentativi precedenti della versione larga non sono attribuiti al candidato compatto. Non promettere una percentuale universale di accelerazione o fluidità su telefono.

Artefatti locali: /home/chara/Work/songlass-liquid-polish-2026-10-22/ ; compact-light.png, candidate-initial.png (scuro compatto), compact-fusion.png, compact-large-text.png, raw gfxinfo, gate.log, compact-gate.log, script e APK baseline/candidato.

## Limiti

Telefono non usato in questa verifica. Restano confronto release ripetuto su hardware, stabilità prolungata, TalkBack, RTL nativo e iOS runtime. Il crash host QEMU/gfxstream del precedente incremento non è dichiarato risolto da questa modifica. Font e preferenze originali dell’emulatore vengono ripristinati dopo le catture; nessun file musicale modificato. Nessun push per questa richiesta.
