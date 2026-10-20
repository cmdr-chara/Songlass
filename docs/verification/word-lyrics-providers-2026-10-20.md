# Testi online con tempi di parola — 2026-10-20

## Comportamento

Android cerca in **AMLL TTML Database** solo aprendo Testo, quando il repository non trova un import o tag incorporati. Anche tag plain/per riga mantengono la precedenza. Il risultato online viene accettato solo se contiene sincronizzazione reale delle parole; altrimenti si usa il client LRCLIB esistente. Nessuna scansione online della raccolta, modifica ai file musicali o nuova dipendenza.

`PreferWordTimedLyricsSource` compone le due sorgenti remote; `LyricsRepository` mantiene precedenza, invalidazione e cache in memoria preesistenti. Un errore AMLL seguito da un risultato LRCLIB valido viene recuperato; errore seguito da assenza resta un errore riprovabile, senza cache negativa del guasto. La cancellazione non avvia il fallback.

Il matching confronta titolo, insieme completo degli artisti e album noto, normalizzando solo maiuscole/spazi. Punteggiatura e qualificatori live/remix non vengono cancellati. Ricerca troncata e registrazioni ambigue vengono rifiutate; più revisioni possono essere ridotte alla più recente solo se **tutte** condividono una chiave di registrazione. Il dettaglio deve conservare ID/nome file e superare nuovamente il confronto dei metadati locali. Nessun URL fornito dal server viene aperto.

## Privacy e confine di rete

L’utente ha autorizzato esplicitamente `api.amll.dev` dopo la descrizione del destinatario e dei dati inviati. HTTPS nativo, TLS di sistema, due soli path autorizzati e redirect rifiutati. La ricerca invia titolo, primo artista e album disponibile; il dettaglio solo l’ID selezionato. Durata e crediti completi contribuiscono alla chiave della cache locale, senza diventare altri parametri AMLL. Il servizio riceve comunque l’IP. LRCLIB usa gli stessi metadati e la durata come prima; mai audio, percorsi o raccolta intera.

Risposte limitate a 512 KiB, anche senza Content-Length, UTF-8 stretto; TTML entro 128 Ki caratteri, massimo 20 candidati e due richieste per lookup. Richieste serializzate, almeno 350 ms fra gli avvii, timeout coroutine di 5 s per richiesta e timeout socket di 6 s; cancellazione richiede la chiusura della connessione. Il probe verifica la propagazione della cancellazione nella sorgente, **non** la latenza di interruzione di un socket Android bloccato. Cooldown 429/503 con Retry-After limitato a un’ora. Cache positiva privata separata: massimo 32 risposte per 30 giorni, svuotabile da Android. Il contenuto originale conserva i metadati dei contributori.

Informazioni privacy IT/EN aggiornate, con credito ai contributori e collegamento al progetto. Nessuna copia del catalogo distribuita come asset. La privacy policy di pubblicazione resta nella roadmap. Le parti provenienti da altre fonti non diventano automaticamente CC0: vanno rispettati i termini dei relativi titolari.

## Compatibilità TTML

I file reali verificati usano un attributo radice nel namespace esatto `http://music.apple.com/lyric-ttml-internal`, `timing=Word|Line`. Solo questo marker su una radice TTML abilita secondi senza suffisso e tempi assoluti nei contenitori annidati. Traduzioni/romanizzazioni `ttm:role=x-translation|x-roman` vengono escluse dal cantato; cori con tempi propri rimangono. Nessuno stretching dei tempi. Il TTML standard mantiene coordinate relative, il precedente dialetto iTunes resta distinto, `seq` resta rifiutato nei dialetti assoluti. Limiti XML, esclusione DTD/entità esterne e limiti di righe/parole invariati.

La specifica AMLL è sperimentale: il marker interno è verificato anche sulle risposte reali. Fixture di regressione interamente originali, senza testi dei brani scaricati nel repository.

## Verifica

- **403 test core passati**, zero fallimenti/errori/skip, inclusi 12 test nuovi per matching/composizione e sei per il dialetto TTML. I sei casi TTML prima della correzione riproducevano tre fallimenti, poi tutti risolti.
- **Probe Android sintetico:** 22 verifiche passate. Tempi originali, cache nello stesso oggetto e dopo ricreazione della sorgente, mismatch/troncamento/ID errato, fallback per righe/errori, cooldown, cancellazione senza fallback/cache; trasporto simulato con risposte sovradimensionate, UTF-8 invalido, redirect e host estraneo rifiutati.
- **API reale tramite HTTPS Android sull’emulatore:** Blinding Lights / The Weeknd / Blinding Lights: 55 righe incluse pause, 263 intervalli di parola; Cruel Summer / Taylor Swift / Lover: 117 righe incluse pause, 535 intervalli. Origine AMLL e tempi effettivi verificati. I due Track sono virtuali: questo prova ricerca/download/parsing, **non** l’allineamento a una registrazione audio locale. Nessuna riproduzione del brano necessaria.
- APK debug, lint Android e sorgenti condivisi iOS compilati; lint: zero errori, 17 avvisi. Il client online rimane Android; iOS non avviato.
- La schermata Informazioni è verificata sull’emulatore nei tre stili. Nessuna modifica al renderer karaoke o alle card: la matrice visiva completa chiaro/scuro del karaoke non è stata ripetuta in questa modifica.

Comandi:

```bash
./gradlew -q :core:testAndroidHostTest :androidApp:assembleDebug :androidApp:lintDebug :shared:compileKotlinIosArm64
adb -s emulator-5554 shell am broadcast -a dev.cmdrchara.songlass.debug.BROWSE_PROBE -n dev.cmdrchara.songlass/.debug.BrowseProbeReceiver --es wordLyricsProbe checks
adb -s emulator-5554 shell am broadcast -a dev.cmdrchara.songlass.debug.BROWSE_PROBE -n dev.cmdrchara.songlass/.debug.BrowseProbeReceiver --es wordLyricsProbe live
```

I probe sono solo debug, non avviano ricerche all’apertura dell’app e non registrano corpi dei testi. I campioni live non sono inseriti nella libreria e usano cache di prova distinte.

## Limiti residui

Copertura parziale; confronto esatto volutamente restrittivo. I tag uguali non provano identità della registrazione: il controllo durata rifiuta testi chiaramente più lunghi, senza certificare altre differenze. Vecchi TTML con namespace azzerati nei discendenti e ulteriori dialetti restano non supportati e ricadono nel fallback. LRCLIB espone anche word timing nel contenitore YAML `lyricsfile`, che non viene interpretato con un parser improvvisato; nessuna dipendenza aggiunta per questo formato. API commerciali/private Apple/Musixmatch non integrate.

## Fonti primarie

- [API pubblica AMLL](https://amll.dev/reference/http-api/native)
- [Specifica TTML AMLL, sezioni 4 e 5](https://github.com/amll-dev/amll-ttml-db/blob/main/instructions/ttml-specification-en.md)
- [Archivio, crediti e condizioni dei contenuti](https://github.com/amll-dev/amll-ttml-db)
- [Specifica lyricsfile](https://github.com/tranxuanthang/lyricsfile/blob/main/SPECIFICATION.md)

Evidenze private: `/home/chara/Work/songlass-lyrics-providers-2026-10-20/` (log di build/probe, snapshot iniziali, fixture API esterne al Git, screenshot, diff e manifest degli artefatti). Nessun commit o push effettuato.

## Artefatti locali

- Debug installato sull’emulatore: `/home/chara/Work/Songlass-exports/Songlass-2026-10-20-word-lyrics-debug.apk`.
- Release locale: `/home/chara/Work/Songlass-exports/Songlass-2026-10-20-word-lyrics-release.apk` (10.704.612 byte, SHA-256 `675fa7cca791bc261419f279e617c0a7982fb357244b62cc8453ead6e51b2d90`).
- Entrambi verificati con apksigner, firmati con la chiave di sviluppo esistente: la release non è una firma di pubblicazione.
- Preferenze dell’emulatore ripristinate byte per byte; app attiva dopo il ripristino. Nessun file musicale modificato, nessuna riproduzione avviata.


## Aggiornamento: interruttore AMLL

L’utente ha confermato di mantenere AMLL attivo per default e ha richiesto solo un’opzione per
disattivarlo. Impostazioni → Testi usa `SettingsToggleRow` nei tre stili; risorse italiane e inglesi.
`settings.amll_enabled` salva entrambe le scelte e viene incluso nei backup delle preferenze.
Nessuna nuova dipendenza o ulteriore schermata di consenso.

Da spento, `EnabledLyricsSource` evita l’accesso alla fonte AMLL (compresa la sua cache) e annulla
un caricamento pendente. Import, tag e LRCLIB mantengono la priorità e il comportamento precedenti.
La versione della cache del repository segue la scelta del provider: risultati, assenze e caricamenti
precedenti non vengono riutilizzati con la configurazione sbagliata. La voce non è mostrata nel demo iOS,
che non configura una fonte AMLL nativa. Le informazioni nell’app indicano dove disattivarla.

Verifica: 409 test core passati, inclusi sei casi nuovi su persistenza, scelta della fonte, cache,
cancellazione e import. Android debug, lint e compilazione dei sorgenti condivisi iOS passati.
Le prove usano fonti sintetiche: non certificano disponibilità del servizio o allineamento musicale.
Artefatti dell’aggiornamento: `/home/chara/Work/songlass-amll-toggle-2026-10-20/`.
Gli APK esportati nella sezione precedente precedono questo interruttore.


Verifica UI aggiuntiva: riga Miuix scura leggibile, interruttore passato a spento e valore `false`
scritto nelle SharedPreferences. Riavvio e matrice grafica dei tre stili interrotti: il processo
dell’emulatore avviato con GPU host è terminato con exit 139/SIGSEGV, dopo errori grafici.
Le prove non dimostrano un crash di Songlass o la causa del crash dell’emulatore.
L’errore iniziale del parser XML nello script di verifica (riferimenti a caratteri di controllo
validi per le preferenze Android ma rifiutati da ElementTree) è separato dal codice dell’app.
Preferenze originali poi ripristinate byte per byte, debug finale installata e app avviata.
L’AVD è temporaneamente aperto con rendering software, senza modificare la configurazione salvata
o gli snapshot; non è una base valida per misure delle prestazioni GPU. Nessuna riproduzione avviata.
