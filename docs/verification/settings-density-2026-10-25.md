# Verifica: densità delle impostazioni

## Chiusura dell’audit esteso — 25 ottobre 2026

Le modifiche funzionali sono implementate; l’audit esteso è stato **interrotto su indicazione dell’utente per la durata**, senza trasformare le verifiche residue in requisiti per dichiarare implementate le modifiche.

- Sei profili normali e sei profili dopo le correzioni acquisiti e rivisti. Il clipping reale di Importa M3U Material è stato corretto rendendo scorrevole orizzontalmente la riga azioni; due aperture dell’anteprima sono riuscite. Nuovo header root Miuix: corretto l’offset del titolo compatto da 72 dp e lettura density hoisted; verifica nativa finale circoscritta in corso.
- Font 150%: sei profili acquisiti, 136/138 casi con la vecchia ricetta, due errori di footer Durata distinti dai difetti dell’app. Review disponibili: Miuix 139 PNG, Liquid 135 PNG, Material chiaro 71 PNG. La review Material scuro non è dichiarata completa. In Material chiaro il frame Durata finale mostra Salva e Annulla; alias Welcome accesso e fondi pagina non raggiunti restano limiti espliciti.
- Square estesa **STOPPED / NON SUPERATA**: il driver cercava la vecchia descrizione Chiudi, mentre la maniglia usa onClickLabel. Gli staging diretti Coda/Testi non raggiunti non dimostrano un difetto di produzione; il percorso reale Artwork → tab resta aperto. Nessuna certificazione Square.
- Confronto release accoppiato **NON ESEGUITO**, fermato per il tempo richiesto; nessuna conclusione FPS. Restano valide le misure host di statistiche e scope navbar già documentate.
- Gate header finale 41307: BUILD SUCCESSFUL in 8m 34s, lint 0 errori / 18 avvisi e shared iOS Arm64 compilato. Ultimo debug `307b7cc…` installato nell’emulatore dedicato secondo il coordinatore; release `137300…` firmata Android Debug per sola QA locale. Report qualità finale: tutti i DEX ispezionati, cinque fingerprint grafici e player identici alla base. Compilazione/installazione non equivalgono a runtime completo né ad ascolto.
- **PENDING, a cura del coordinatore:** `focused-finish-summary.json` con soli header Miuix 150% chiaro/scuro e anteprime M3U Material normale chiaro/scuro; ripristino e verifica di preferenze originali, font, locale e IME 0. Commit solo locali, nessun push. Hardware Bluetooth/USB, TalkBack e runtime iOS restano aperti.


25 ottobre 2026 — **Implementazione conclusa; QA estesa interrotta con limiti dichiarati**. Questa nota distingue compilazione, prove native circoscritte e copertura ancora da completare; non certifica una release.

Direzione: [hyperos-settings-2026-10-25.md](../design/hyperos-settings-2026-10-25.md). Sorgenti principali: `SettingsScreen`, `MiuixSettingsRootChrome`, `SettingsPresentation`, `BackupScreen`, `ListeningStatsScreen`.

## Candidato e gate

Primo candidato grigio acquisito nei sei profili normali: debug SHA-256
`51d6bdacd65d093c4cb5d0d3a953232577d82b1e62634b3b59bd54970e93558f`.
Le immagini di questa build sono state riviste con path/SHA delle sorgenti. Hanno evidenziato layering errato di pannelli locali Liquid/Material e alcuni contrasti: **non sono prove delle correzioni successive**.

Ultimo debug locale compilato e installato nell’emulatore dedicato: SHA-256
`78771a7f1a64bce958057f6b5f2f5bb1a31cab311a3e1b8cf7e6a278a26c4258`.
Installazione non equivale a verifica di tutti i flussi. Il gate modale è successivamente passato; anche il gate header 41307 è passato. Vedi aggiornamento di chiusura sopra.

Il precedente `hyperos-final-gates.log` termina con BUILD SUCCESSFUL per debug/release, lint e shared iOS Arm64: lint **0 errori / 18 avvisi**, con una safe call Kotlin non necessaria in BackupScreen. Anche `modal-window-build.log` compila debug e iOS con il primo host finestra; `modal-final-debug-build.log` termina con BUILD SUCCESSFUL. Questi esiti non sostituiscono il gate integrato finale né provano runtime iOS.

Evidenza precedente: **1057 test core + 36 designsystem** superati. Il task core in `resume-integrated-gates.log` è UP-TO-DATE: non è una nuova esecuzione dei 1093 test. Dettagli e misure nel [report dell’audit](ui-performance-audit-2026-10-25.md).

## Evidenza circoscritta

| Controllo | Stato e limite |
| --- | --- |
| Revisione statica HyperOS | Verificati confinamento Miuix, header delle sottopagine e wrapper stabile della ricerca. Il default del margine root eredita `contentHorizontalInset`; non restringe Liquid a 16 dp. |
| Grigio finale | Campionamento RGB 16/16/17 coincidente con Riproduzione. Il primo set nero è una bozza superata. |
| Ricerca nativa Miuix | Due caratteri consecutivi e tastiera aperta: focus mantenuto. Non equivale a verifica di tutti gli stati IME. |
| Regola di conteggio | Apertura nativa del controllo `PlayCountRule` verificata. Nessuna modifica della regola richiesta per la prova. |
| Backup | Apertura del pannello, apertura del chooser di esportazione e annullamento con ritorno al pannello/Impostazioni verificati. Nessun Save o Restore; anteprime ed errori conservano il flusso completo. |
| Dimensione ricerca | Vincolo di 45 dp verificato nel codice e nell’AAR Miuix 0.9.4; Cancella ha target minimo 48 dp. Campo mantenuto a 52 dp. |

Backup conserva scope e launcher sopra il ramo di presentazione. I callback condivisi rivalidano la libreria; il dismiss legge lo stato corrente e Back è bloccato durante il lavoro. Il blocco anteprima/ripristino è rimasto identico nella modifica del pannello. Queste proprietà sono evidenza statica, non prove di ogni errore IO o interruzione SAF.

## QA residua / interrotta

- Ripetere Mostra tutto/Mostra meno: l’espansione è stata osservata, ma il precedente probe cercava Mostra meno fuori schermo. La ricetta ora lo porta in vista; l’esito completo resta da acquisire.
- Ricatture finali delle pagine corrette: la matrice normale tre stili × chiaro/scuro è acquisita e rivista, ma le PNG precedenti non validano i nuovi host modali o contrasti.
- Font 150% nelle 23 famiglie e Square nelle sette famiglie per ciascun profilo; includere titolo compatto quando il contenuto scorre davvero. Non aggiungere spazio fittizio per forzare lo scroll.
- Controlli nativi negli altri stili, accessibilità delle superfici modali, anteprime/errori con soli documenti sintetici autorizzati.
- Confronto prestazionale release candidato con protocollo omogeneo; nessuna nuova conclusione FPS da queste prove visive.
- Ripristino finale delle preferenze originali e di font, locale, display e tastiera, a cura del proprietario del dispositivo.

## Indice delle prove locali

Evidenze private sotto `/home/chara/Work/songlass-full-ui-perf-2026-10-24/`: `CURRENT.md`, `hyperos-final-gates.log`, `resume-integrated-gates.log`, `modal-window-build.log`, `modal-final-debug-build.log`, `modal-final-gates.log`, `review-gray-final-*.json`, `hyperos-gray-proof.json`, `review-hyperos-source.json` e `captures/miuix-dark-user-controls/`. L’indice può evolvere durante l’audit; il coordinatore aggiornerà gli esiti dopo le prove effettive.

Nessun APK, screenshot originale dell’utente, preferenza privata o backup della cache viene incluso nel repository. Il vecchio `final-quality-artifacts.json` riferito al candidato del 24 ottobre non sostituisce la verifica del candidato attuale. Nessun trasferimento di backup privati; per SAF si usano soltanto fixture sintetiche autorizzate.
