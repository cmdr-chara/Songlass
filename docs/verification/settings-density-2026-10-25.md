# Verifica: densità delle impostazioni

## Chiusura dell’audit — 25 ottobre 2026

La matrice estesa è stata fermata per contenere i tempi dopo il riscontro dell’utente. Le modifiche implementate e le prove residue restano distinte.

- Rivisti i sei profili normali e le sei ricatture dei pannelli/contrasti. Miuix conserva il grigio dell’app, RGB 16/16/17; Material rende scorrevole la riga azioni con Importa M3U.
- **Verifica finale mirata superata:** titolo Miuix compatto centrato, ritorno al titolo grande e ricerca con focus/IME al 150%, in chiaro/scuro; apertura M3U Material e dettagli sintetici leggibili nei due aspetti. Nessuna importazione o ripristino confermati.
- Gate Android debug/release e shared iOS Arm64 riuscito; lint 0 errori / 18 avvisi. Debug finale `307b7cc…` installato e avviato su `emulator-5556`; release `137300…` firmata Debug solo per QA. Artefatti ispezionati, cinque fingerprint grafici e Playback identici alla base.
- Preferenze originali ripristinate con verifica esatta dei byte prima dell’avvio; font 1.0, locale originale `[]`, IME 0 e display originale verificati. MainActivity lasciata visibile. Commit locali noreply, nessun push.
- **Aperti:** completamento font150 (136/138 acquisizioni; alias Welcome/alcuni footer e review Material scuro incompleti), Square e confronto release accoppiato. Il driver Square usava una descrizione assente della maniglia; staging diretto Coda/Testi da rivalutare col percorso reale Artwork → tab. Nessuna certificazione Square o FPS. Hardware audio, TalkBack e runtime iOS restano aperti.


25 ottobre 2026 — **Implementazione conclusa; QA estesa interrotta con limiti dichiarati**. Questa nota distingue compilazione, prove native circoscritte e copertura ancora da completare; non certifica una release.

Direzione: [hyperos-settings-2026-10-25.md](../design/hyperos-settings-2026-10-25.md). Sorgenti principali: `SettingsScreen`, `MiuixSettingsRootChrome`, `SettingsPresentation`, `BackupScreen`, `ListeningStatsScreen`.

## Candidato e gate

Primo candidato grigio acquisito nei sei profili normali: debug SHA-256
`51d6bdacd65d093c4cb5d0d3a953232577d82b1e62634b3b59bd54970e93558f`.
Le immagini di questa build sono state riviste con path/SHA delle sorgenti. Hanno evidenziato layering errato di pannelli locali Liquid/Material e alcuni contrasti: **non sono prove delle correzioni successive**.

Ultimo debug locale compilato e installato nell’emulatore dedicato: SHA-256
`307b7cc72d651b7a32594018347c50c354f65528d50d4186cfd38f0a53b9ede9`.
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
