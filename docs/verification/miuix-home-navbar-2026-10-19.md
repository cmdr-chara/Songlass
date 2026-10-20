# Home e navbar Miuix — 2026-10-19

## Direzione e riferimenti

Revisione originale di Songlass guidata dalle schermate dell’app SukiSU Ultra ufficiale e
preview UI, dai poster HyperOS e dalle schermate Songlass confrontate nei tre stili.
Riferimenti locali: `/home/chara/Work/songlass-design-references-2026-10-19/index.html` e
`/home/chara/Work/sukisu-ui-study-2026-10-19/index.html`.
Il repository di riferimento è [SukiSU Ultra](https://github.com/sukisu-ultra/sukisu-ultra).
Le immagini Xiaomi provengono dal [sito HyperOS](https://hyperos.mi.com/); Miuix resta una
libreria di comunità, non un sistema di componenti ufficiale Xiaomi.

Nessun codice, shader o asset SukiSU è stato incorporato. Si riusano i componenti pubblici
Miuix 0.9.4 già approvati, la meccanica della navbar già presente in Songlass e nuove
composizioni scritte per questa app. Nessuna dipendenza aggiunta.

## Comportamento finale

- Home: intestazione compatta fissa con titolo e Impostazioni sulla stessa riga. Non viene
  riservata un’ulteriore riga per le azioni. Libreria e Cerca usano la stessa intestazione.
- Impostazioni, Equalizzatore e filtri libreria: Indietro e titolo sulla stessa riga,
  bersaglio del pulsante 48 dp e ruolo heading sul titolo. Gli inset sono consumati una sola volta.
- Scorciatoie: 64 dp minimi, copertine 42 dp, testo 13/18 sp; nomi comuni non spezzati inutilmente.
- Raccolte in evidenza: riga compatta con mosaico rappresentativo, titolo, conteggio e azione.
  Consiglio album: copertina da 112 dp affiancata al testo. Le azioni musicali restano condivise.
- Scaffali Miuix: cover più libera, titolo e sottotitolo sotto, senza una seconda cornice di card.
- Navbar: selezione tonale piana a riposo; lente ottica durante pressione e assestamento.
  Base più neutra e leggibile sopra le copertine, accento su icona ed etichetta, ombra interna
  proporzionata alla pressione. Dimensione verticale condivisa con lo spazio riservato dallo scaffold.
- Tocco, trascinamento, cancellazione, secondo tocco Cerca e percorso RTL conservano la
  meccanica precedente. Riduci movimento/trasparenza mantengono i percorsi dedicati;
  la scena ottica non viene creata quando non serve.

Contratti `HomePage`, `HomeHighlights` e `BackPageTitle` in `UiStyle`/`GlassLook`;
nessun controllo sullo stile dentro le schermate. Liquid e Material conservano titolo,
caroselli e composizione dei titoli delle sottopagine tramite implementazioni dedicate.
Miuix usa Scaffold/Card/IconButton e la tipografia del tema, con intestazioni e composizioni
musicali originali: non si rivendica una replica integrale dell’app di riferimento.

## Verifica eseguita

Comando finale riuscito (log `verification-compact.log`, 34 s):

```bash
./gradlew :androidApp:assembleDebug :androidApp:lintDebug :shared:compileKotlinIosArm64 --console=plain
```

`git diff --check` riuscito. Installazione con `adb -s emulator-5554 install -r`: Success,
senza cancellare dati. Emulator screenshot 1280 × 2856 tramite screencap.

Evidenze in `/home/chara/Work/songlass-miuix-redesign-2026-10-19/`:

| Stato | Evidenza e risultato |
|---|---|
| Prima della revisione | `before-light.png` |
| Home finale chiara/scura | `after-light.png`, `after-dark.png`: scorciatoie leggibili, raccolte compatte e Aggiunti di recente visibili sul primo schermo |
| Impostazioni finale | `settings-compact-light.png`: freccia e titolo allineati nella stessa riga; tap da Home e ritorno riusciti |
| Altre destinazioni finali | `library-compact-dark.png`, `search-compact-dark.png`: intestazioni compatte e navigazione funzionante |
| Gesto navbar | `navbar-drag-dark.png`, `library-after-drag.xml`: Home → Libreria riuscito, tocco Cerca e ritorno Home riusciti; acquisiti prima dell’ultima riduzione delle sole intestazioni |
| Semantica | Nei dump UI è presente un solo pulsante Impostazioni e un solo gruppo di tab interattivi; i glifi decorativi non aggiungono azioni |
| Liquid/Material | `smoke-liquid-light.png`, `smoke-material-light.png`: conservati i caroselli e i rispettivi trattamenti delle card; smoke precedente all’ultimo contratto BackPageTitle |
| Processo | PID 6156 attivo al controllo finale; nessuna voce Songlass nel buffer crash letto dopo le interazioni |

L’emulatore rimane su Songlass, Miuix, aspetto Sistema originale. Non sono stati toccati
telefono fisico, file musicali, pagine di consenso Google o Gemini. Nessun commit/push.

Questa è una verifica visiva e funzionale mirata: non certifica tutti gli schermi, font
estremi, TalkBack, RTL runtime, cancellazione multitocco o prestazioni GPU. Riduci movimento e
trasparenza sono stati controllati nel percorso del codice, senza una nuova prova completa
con tecnologie assistive. Nessuna nuova suite di test; iOS verificato solo come compilazione
dei sorgenti condivisi, non su dispositivo. Non dichiara completato l’intero blocco Miuix.
