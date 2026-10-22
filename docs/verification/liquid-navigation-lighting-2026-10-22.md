# Rifinitura luce della navbar Liquid — 22 ottobre 2026

## Modifica

Ricetta originale sopra Haze: bordo verticale condiviso fra capsula e ponte, con riflesso inferiore discreto; stesso spessore 0,65 dp nei giunti. Eliminato il riempimento bianco aggiuntivo del ponte. Ridotte luce speculare, sheen e aberrazione cromatica della navbar e della lente selezionata. Gradiente di bordo e sheen del materiale conservati con remember.

Il materiale del mini player conserva i propri parametri. Material e Miuix mantengono gli override esistenti. Non sono stati modificati geometria, gesto, SpringFollower, capture del ponte, blur, morph del player o fallback Riduci trasparenza. Nessuna nuova dipendenza.

## Fonti e perimetro

Studio privato fornito dall’utente: Liquid-Glass-macOS27-Astra-v31-20261022.zip. Usati come riferimento percettivo le gallerie di fusione chiara/scura e i limiti descritti in VISUAL-BUTTON.md, TEMPORALE.md e BORDO-LUMINOSO.md. Nessun IR, assembly, formula trascritta, preset host, codice o asset dello ZIP è stato inserito nell’app. Le osservazioni macOS non provano fedeltà a iOS.

Consultata la pagina ufficiale HIG Materials: https://developer.apple.com/design/human-interface-guidelines/materials . L’accesso testuale nel tool richiede JavaScript e il fallback Markdown non è stato recuperato; non viene presentato come una nuova verifica integrale delle HIG.

## Verifica locale

APK debug compilato e installato con aggiornamento conservativo nell’AVD songlass_api37, GPU host e KVM. Baseline costruita prima della modifica, candidato dopo. Esaminati screenshot Home Liquid chiaro e scuro su copertine colorate; confronto aggiuntivo scuro durante la pressione di Cerca. Nessun crash nel buffer crash durante il controllo. Le catture temporizzate non costituiscono una misura frame-by-frame dell’animazione.

Preferenze dell’emulatore salvate prima del cambio di aspetto. Aspetto e stile originali ripristinati e verificati; all’avvio l’app ha aggiunto il solo marker onboarding.done, per cui il file non è byte per byte identico. Nessun file musicale modificato o playback avviato intenzionalmente. Telefono non collegato.

Artefatti: /home/chara/Work/songlass-liquid-study-2026-10-22/ (before/after-light.png, before/after-dark.png, before/after-dark-pressed.png, build.log, gate.log, ANALISI.md).

La modifica non aggiunge passate Haze; ciò non dimostra un miglioramento misurato delle prestazioni. Non effettuati confronto release dei frame, prova telefono, matrice completa Material/Miuix, font grandi, TalkBack o iOS runtime. Riduci movimento/trasparenza conservano i percorsi esistenti, senza nuova certificazione nativa.

Gate Android prescritto passato: 1.051 test core e 36 design system, zero fallimenti/errori/skipped; lint 0 errori e 18 warning. APK debug compilato. Non rieseguita la compilazione iOS per questa rifinitura Android, secondo il gate corrente di progetto.
