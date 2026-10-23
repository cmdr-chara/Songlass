# Spaziatura delle card impostazioni — 23 ottobre 2026

## Mappatura e regola comune

Dopo la segnalazione ReplayGain, due letture indipendenti hanno mappato i contenitori delle quattro pagine principali e di Libreria, EQ, AutoEQ, Backup, Personalizza Home e Informazioni. Il problema verificato era nel wrapper privato `SettingsFormGroup`: le card indipendenti non riservavano spazio verticale e potevano toccarsi. ReplayGain ne mostrava tre consecutive.

La regola è applicata nel wrapper comune delle pagine principali: 4 dp esterni per lato, quindi almeno8 dp fra card indipendenti adiacenti. Non è un’eccezione ReplayGain. I frammenti continui di Aspetto, Interruzioni e dissolvenze non passano da quel wrapper e mantengono il contorno condiviso.

Tre callsite sono normalizzati per evitare spazio doppio: gli effetti audio trasferiscono il proprio 4 dp al wrapper; i due gruppi Coda passano da 12 dp espliciti a 8+4 dp, conservando il totale precedente. I gruppi ausiliari ispezionati hanno già margini 4/6/8/12 dp o separazione di sezione; Informazioni usa 16 dp nella lista. Nessuna collisione standalone è stata dimostrata lì, quindi quei layout non sono modificati. Le primitive generiche dei temi servono anche dialoghi e liste e rimangono prive di margini imposti globalmente.

Il diff UI cambia un solo file e soltanto padding/commento. Item, chiavi, mark, anchor, range slider, setter e capability sono identici; nessuna modifica al core, alle preferenze, alle dipendenze o alle traduzioni. Revisione indipendente del delta: nessun doppio margine residuo o difetto concreto rilevato.

## Verifica

Gate Android offline incrementale passato (`gate.log`): 1056 core / 130 suite + 36 designsystem / 4 suite, zero fallimenti/errori/skipped; lint 0 errori/ 18 avvisi e APK debug compilato. Nessun test nuovo che riproduca semplicemente l’implementazione del margine. Il controllo iOS non è ripetuto per questa modifica privata di layout; runtime iOS e telefono rimangono aperti.

La schermata Miuix segnalata è acquisita prima della modifica. Nelle due giunzioni ReplayGain il tratto di canvas fra card era 0 pixel; dopo è 24 pixel, pari a 8 dp alla densità dell’AVD. Il confronto è una scansione verticale al centro delle superfici vicino ai bounds dei titoli, non una scansione di ogni pixel dell’app (`gap-comparison.json`). Miuix verificato anche al 150%, con limiter raggiungibile scorrendo dal margine. Screenshot in scuro anche per Liquid e Material. Nessuno slider o pulsante di guadagno viene azionato durante la QA.

La mappa dettagliata e le prove private sono in `/home/chara/Work/songlass-settings-spacing-2026-10-23/`: `audit.md`, `replaygain-before.png`, `miuix-after.png`, `liquid_glass-after.png`, `material_glass-after.png`, `miuix-font150-lower.png`. Preferenze originali confrontate byte per byte e font originale ripristinato; `final-artifact.json` registra anche il processo in foreground.

## Artefatto e limiti

APK `/home/chara/Songlass/androidApp/build/outputs/apk/debug/androidApp-debug.apk`:

`f2453ba2de331c9c827ecddd0109cfa1273cb4b8b6e3db518891b70bd99cc433`

Hash locale/installato coincidenti nel manifest finale. Nessun motore audio riscritto, prova di ascolto o modifica ai file musicali. Commit locale noreply, nessun push.

Mappatura delle impostazioni e verifica campione dei renderer, non una revisione visiva completa di ogni stato dell’app. Nessuna prova corrente in chiaro, TalkBack/RTL completi, tablet, hardware audio o prestazioni release; approvazione visiva aperta. La stabilità dell’AVD ha i limiti già documentati nel precedente report, senza nuovi cambi di configurazione in questo incremento.
