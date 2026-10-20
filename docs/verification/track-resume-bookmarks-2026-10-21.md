# Blocco 3 — ripresa per traccia e segnalibri (21 ottobre 2026)

Base: Songlass `main` `8a67eff68d972de5bcc5d1411894580f37efef84`. Letti `CLAUDE.md`,
`docs/ROADMAP.md`, i report di ricerca impostazioni e di transizioni del 20 ottobre, lo studio
Poweramp 1032 e le reference private della schermata Libreria (serie `64-library-*`).
Le reference informano comportamento e organizzazione: nessun asset, codice o file audio importato.
Il blocco 4 della coda **non** viene anticipato.

## Contratto di comportamento implementato nel codice

- **Disattivato per default:** `settings.resume_per_track` è indipendente dalla ripresa Android
  dell'ultima sessione, che ricostruisce l'ultima raccolta dall'ultimo brano ascoltato tramite la
  cronologia. Quest'ultima **non** promette il ripristino esatto di ordine, coda temporanea e
  timestamp del processo precedente. L'attivazione per singola traccia non cambia tale meccanismo.
- **Soglia unica configurabile:** 1/5/10/20/30/60 minuti (10 predefiniti), usata per l'idoneità
  al punto di ripresa e per mostrare i pulsanti ±10 s. I comandi Avanti/Indietro restano sempre
  presenti. I valori sconosciuti nelle preferenze usano 10 min senza migrazione invasiva.
- **Scelta volontaria di un brano lungo:** solo quando l'opzione è attiva, una scelta manuale
  carica dalla posizione propria del file. Un eventuale seek iniziale è incorporato in
  `loadAt`/`transitionToAt`, **prima** della preparazione/avvio del decoder e non con un
  seek aggiuntivo che interromperebbe il crossfade manuale. L'eventuale fade mantiene il
  limite di due voci, la coda già avanzata e la generazione degli eventi.
- **Fine naturale:** il punto del brano terminato viene eliminato. Gapless, crossfade automatico,
  ripeti uno e timer a fine brano continuano dal principio della nuova riproduzione, **senza**
  riutilizzare automaticamente il punto salvato del brano entrante.
- **Seek e scelta dall'inizio:** uno spostamento della testina conserva il punto utile quando
  l'opzione è attiva; scegliere intenzionalmente 0 o «Riproduci dall'inizio» elimina il punto.
  Vicino alla fine (ultimi 5 s) o nei primi 5 s non si conserva una ripresa. I segnalibri
  rimangono indipendenti dalla ripresa e non vengono rimossi alla fine del brano.
- **Cambio raccolta o cambio rapido:** salva il punto del decoder uscente prima della
  sostituzione e rilegge quello specifico della scelta in entrata, mantenendo invariata la
  struttura della coda. Il decoder corrente viene identificato separatamente dai metadati
  della coda, quindi una reindicizzazione non fa attribuire la posizione a un ID riutilizzato.
  Un guasto del key-value store non deve impedire Play, Pausa, Stop o l'avanzamento.
- **Scritture limitate:** la UI può ricevere campioni di posizione frequenti ma il core scrive
  solo alla prima posizione utile, a una distanza di almeno 60 s dall'ultimo checkpoint
  registrato e su pause, seek, cambio traccia/raccolta o fine. Nessuna scrittura per ogni tick.
  Durante il restore del backup gli aggiornamenti sono sospesi.
- **Segnalibri:** più punti per brano; titolo libero facoltativo, rinomina, eliminazione;
  percorso dalla traccia e dalla Libreria (anche se la libreria non è accessibile). Aprire il
  segnalibro dello stesso brano esegue un seek; di un altro brano già in coda mantiene
  ordine e ripetizione; fuori coda riproduce il singolo brano. La schermata segnala la
  mancata disponibilità e non apre un sostituto presunto. I file audio e i tag non sono modificati.

## Identità, indisponibilità e backup

`core/playback/TrackMarkers.kt` conserva per ogni voce ID, URI, percorso relativo (se
disponibile), titolo, artista, album e durata, oltre a timestamp/titolo del punto.
La riconciliazione richiede una corrispondenza **univoca** per percorso + metadati +
durata (tolleranza di 1 s) o, senza percorso, ID + URI + metadati/durata. Un ID MediaStore
da solo non basta; candidati duplicati sono indisponibili. Questo è un matching
conservativo dei metadati, **non un'impronta crittografica del contenuto audio**:
un file sostituito nello stesso percorso con gli stessi tag e durata non è distinguibile
senza leggere e improntare il contenuto.

I dati di file mancanti o ambigui **restano** nell'archivio ma non possono essere aperti;
l'utente può comunque rinominare/eliminare il segnalibro. La reindicizzazione con un solo
candidato compatibile consente di recuperare il punto. Una modifica di tag che renda
inconfrontabile l'identità può rendere il punto temporaneamente indisponibile:
si preferisce questo alla ripresa del file sbagliato.

Il backup esistente conserva il contenitore `SONGLASS-BACKUP 1`, checksum e limiti.
La allowlist aggiunge soltanto `playback.progress.v1` e `playback.bookmarks.v1`,
validati come record versionati a lunghezza prefissata con limiti di cardinalità e
contenuto. La preview conta progressi, segnalibri, mancanti e conflitti; i rimappaggi
per ID sicuri mantengono le informazioni d'identità originarie, mentre i casi dubbi
restano indisponibili. Le chiavi non presenti in un backup **precedente al blocco 3**
sono rimosse al restore, come già avviene per gli altri dati gestiti; le preferenze
di ripresa tornano ai default quando assenti. La coda, i file audio e le cache non
entrano nel backup.

## Copertura aggiunta e limiti

Aggiunti test di dominio:
- due brani indipendenti e ricreazione del controller/store;
- soglia, opt-in, seek, zero, fine e salti di dieci secondi;
- persistenza/CRUD dei segnalibri, file mancanti, ID riutilizzati e duplicati;
- volume di scritture non per-tick e gestione di un errore dello store;
- preview/restore/round trip dei nuovi record e di backup v1 precedenti, rimappatura
  conservativa, rigetto dei record malformati.

**Distinguere presenza dei test da loro esecuzione.** Nell'ambiente di questa
sessione le API GitHub private sono disponibili, mentre il clone HTTPS non riesce
a risolvere il proxy; la toolchain Gradle/Android SDK e un AVD accelerato non sono
disponibili. Di conseguenza il gate richiesto dal progetto
`./gradlew -q :core:testAndroidHostTest :androidApp:lintDebug :shared:compileKotlinIosArm64`
e `:androidApp:assembleDebug` **non sono attestati qui**, né sono attestati
test UI nativi dei tre temi, chiaro/scuro, font grande, TalkBack, audio reale,
AVD, Android Auto o runtime iOS. Non si ripetono i tentativi con emulatore
software instabile. La QA ancora aperta dei blocchi 1–2 resta invariata.

`test-media/` è stato consultato dal manifest: la raccolta reale è utile per
riproduzione, coda e formati vari, ma i brani inclusi non raggiungono la soglia
predefinita di 10 minuti; per la prova manuale è disponibile il preset 1 minuto.
Non sono stati modificati né redistribuiti i file di test.

## QA nativa ancora aperta

- Verificare la ripresa di due brani lunghi su Android dopo arresto processo e
  riavvio, inclusa ripresa da un controllo esterno.
- Provare passaggi rapidi, fine naturale, ripeti uno, seek, crossfade manuale/
  automatico e coda su dispositivo reale senza regressioni audio.
- Eseguire export/import/ripristino dei segnalibri con file rimosso/reindicizzato,
  e testare l'anteprima di un backup precedente.
- Provare Material Glass, Liquid Glass e Miuix, entrambi gli aspetti, testo al
  150–200%, TalkBack, tastiera e annuncio dei controlli.
- Eseguire il gate Gradle sull'esatto diff destinato a `main` prima di dichiarare
  **verificato**, e conservare separata la QA dei blocchi 1–2.
