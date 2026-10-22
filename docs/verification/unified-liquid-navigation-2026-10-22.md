# Superficie ottica unificata Liquid — 22 ottobre 2026

Stato storico del primo prototipo. La successiva integrazione della lente e la nuova geometria sono descritte in [Liquid compatto](liquid-compact-2026-10-22.md).

## Risultato e perimetro

La navbar Liquid espansa Android usa ora una superficie ottica comune per capsula, collo e Cerca. Il precedente ponte riempito separatamente non viene disegnato in questo percorso. Una sola funzione di distanza controlla copertura, normali, rifrazione, luci e ombra esterna: la luce segue anche il contorno concavo della fusione. Rimane separata la lente di selezione, che rappresenta un oggetto rialzato e continua a campionare la pagina.

È un’implementazione originale, non una replica certificata Apple. Il modello attuale comprende due capsule, unione morbida standard, rifrazione sul bordo, tinta, luce direzionale stretta/diffusa e ombra di contatto. Non include la pipeline completa di riflessi ambientali, dispersione spettrale, materiali HDR o i preset del demo GPUI.

Il cambiamento riguarda la navbar Liquid espansa su Android 13+. Material/Miuix, mini player, navbar minimizzata e iOS conservano i loro materiali precedenti. Cerca separata, etichette, handler, trascinamento della selezione e morph del player non sono sostituiti. Riduci trasparenza sceglie il percorso solido esistente; Riduci movimento continua a escludere la deformazione gestita da liquidPress. In caso di mancata compilazione del nuovo shader, resta una superficie solida leggibile e viene registrato un avviso locale.

## Ricerca applicata

Riferimento richiesto dall’utente: [luciascarlet/gpui-glass-demo](https://github.com/luciascarlet/gpui-glass-demo), esaminato al commit `78858810d3dcb0b0ad1f6cec97db206c5efc84fe` (licenza BSD-3-Clause). Consultati README, REUSE, RESEARCH, documentazione performance e organizzazione delle forme. Il progetto si dichiara sperimentale e verificato su macOS, non pronto per produzione. Ispirazione architetturale: separare cattura/blur da ottica, derivare la luce dal contorno e delimitare le risorse GPU. Nessun codice, shader, crate o asset del demo è importato o tradotto in Songlass.

API di integrazione: [Haze custom effects](https://github.com/chrisbanes/haze/blob/347c67a1f190b71f439f3b9ca7ffb326d0044629/docs/custom-effects.md), versione 2.0.1 già presente. L’API Glass ordinaria accetta RoundedCornerShape, non il contorno concavo della fusione; il nuovo effetto usa esclusivamente l’estensione pubblica hazeEffect con Sources. Nessuna dipendenza aggiunta, modifica di Haze o API interna.

Lo ZIP privato macOS fornito in precedenza rimane materiale osservativo: nessun IR, assembly, shader Apple, preset estratto o formula trascritta dal disassemblato è copiato nel prodotto.

## Rendering e risorse

- Factory stateless e renderer di proprietà del singolo nodo Haze; shader e layer non sono globali.
- Cattura rettangolare con margine fisso di 32 dp, indipendente dal collo e dalla pressione. Nessun ritaglio che cambia con il path.
- Cattura a risoluzione piena; blur di 18 dp, costante durante il gesto e memorizzato per densità.
- Distanza e gradiente analitico delle due capsule: due valutazioni di lunghezza per il campo, evitando quattro ulteriori campioni per la normale. Controllo numerico separato delle derivate su 35 casi; non è un test GPU del programma.
- Unione morbida pilotata dalla risposta di pressione esistente. Non sono portati parametri di molle macOS.
- Layer di cattura riutilizzato, rilasciato alla dismissione o sotto pressione di memoria. Allineamento fra coordinate del layer espanso e della superficie corretto prima delle prove finali.
- La geometria considera la direzione RTL; il caso RTL nativo non è certificato.

## Verifiche

Gate Android finale: 1.051 test core +36 design system, zero failure/error/skipped; APK debug e lint, 0 errori/18 warning. Compilazione shared iOS Arm64 passata separatamente dal confronto grafico; il nuovo renderer iOS è intenzionalmente disattivato e usa Haze precedente. Un primo comando combinato era stato interrotto con exit 143: non viene contato come successo; i comandi successivi sono passati.

APK candidato installato nell’AVD songlass_api37, KVM/GPU host. Esaminati chiaro/scuro e fusione sotto pressione, passaggi Home/Libreria e fallback Riduci trasparenza. Nessun errore di compilazione RuntimeShader osservato. La prova completa di Riduci movimento è stata interrotta dal crash QEMU descritto sotto, quindi non viene dichiarata completata.

### Confronto grafico circoscritto

Baseline APK `06ea9fb`, candidato con normali analitiche. Stessa Home scura, 1280×2856, stesso AVD e backend, shader e due destinazioni riscaldati con due andate/ritorni; contatori gfxinfo azzerati, poi quattro andate/ritorni con swipe da 700 ms. Nessuna compilazione in parallelo nella sequenza finale.

| Indicatore | Baseline | Candidato |
|---|---:|---:|
| Frame registrati | 320 | 321 |
| Frame janky | 21 (6,56%) | 25 (7,79%) |
| Frame p50 / p90 / p95 | 28 /32 /117 ms | 25 /32 /48 ms |
| GPU p50 / p90 / p95 | 15 /21 /23 ms | 15 /21 /23 ms |

[Risultati conservati](evidence/unified-navigation-2026-10-22/rendering-comparison.json). Un confronto debug sull’emulatore non dimostra fluidità release, equivalenza statistica o costo sul telefono. Il candidato non è dichiarato più veloce: i percentili GPU coincidono in questa sequenza, il numero di frame lenti è lievemente superiore. Una prima misura con compilazione concorrente è stata scartata; un prototipo precedente con normali per differenze finite non è il candidato finale.

### Crash host e ripristino

Dopo le sequenze di misura, durante avvii/cambi di preferenze per l’accessibilità, QEMU ha ricevuto SIGSEGV sul RenderThread. Coredump PID 532657: stack in gfxstream TextureResize/ColorBufferGl::create. Log host con errori GL null ctx; nessun evento OOM osservato nel controllo. Questo prova il crash del processo emulatore nel backend grafico, non un crash Java di Songlass; non esclude che il nuovo percorso o il cambio di materiale lo abbiano innescato. La stabilità prolungata resta aperta.

AVD riavviato con lo stesso backend host, senza wipe o modifica della configurazione; nuova cattura del candidato sotto pressione riuscita dopo il recupero. Preferenze originali di stile/aspetto ripristinate, con sola migrazione automatica del marker onboarding già presente nelle prove precedenti. Nessun file musicale modificato o audio avviato intenzionalmente.

## Artefatti e lavoro aperto

Artefatti locali: `/home/chara/Work/songlass-liquid-study-2026-10-22/`. Screenshot `unified-final-light.png`, `unified-final-light-pressed.png`, `unified-perf-home.png`; baseline `after-light.png`, `after-dark-pressed.png`; APK baseline/candidato; log Gradle, raw gfxinfo, script dei gesti e log del recupero. Queste immagini sono screenshot Songlass reali, non le reference macOS.

Da fare: stabilità sul telefono, confronto release ripetuto, accessibilità completa, RTL, navbar minimizzata, mini player e verifica iOS nativa prima di estendere il renderer. Non promettere identità con Apple o parità di prestazioni su tutti i dispositivi. Nessun push eseguito per questa richiesta.
