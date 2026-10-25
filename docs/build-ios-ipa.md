# Build IPA iPhone

Il workflow `.github/workflows/ios-ipa.yml` compila `iosApp` su un runner macOS standard e produce
`Songlass-unsigned.ipa`, checksum SHA-256, metadati e log. Il risultato è una build Release per iPhone/iPad arm64,
**non firmata**: prima dell’installazione serve la firma tramite il proprio strumento di sideload.
Non è un pacchetto App Store/TestFlight. Non servono certificati o credenziali Apple nella CI.

## Esecuzione

Il primo avvio avviene con un push su un branch `build/ios-ipa-*` che modifica codice, configurazione o script di build.
È previsto anche `workflow_dispatch`: GitHub mostra normalmente l’avvio manuale quando il workflow è presente sul branch
predefinito. Il workflow è ora integrato in `main`; il branch iniziale `build/ios-ipa-2026-10-25` è conservato.

Aprire il run GitHub Actions linkato sotto e scaricare l’artifact **Songlass-unsigned-iphoneos**.
Gli artifact sono conservati per tre giorni; i log sono nell’artifact **Songlass-ios-build-logs**.
Repository e artifact restano privati. Il runner consuma la quota Actions del proprietario, con eventuale eccedenza secondo il piano;
nessuna impostazione di fatturazione viene modificata dal workflow.

In locale, su macOS con Xcode completo configurato, JDK 21 e SDK/dipendenze disponibili:

```bash
bash tools/build-ios-ipa.sh
```

L’output è sotto `build/ios-ipa/run-*`. Le directory sono uniche: lo script non pulisce né sovrascrive build precedenti.
Su Linux si ferma prima della compilazione; un framework Kotlin compilato non viene rinominato o spacciato per IPA.

## Controlli e limiti

La build mantiene la fase Gradle `embedAndSignAppleFrameworkForXcode`; non bypassarla.
Sono controllati eseguibile Mach-O arm64, plist, piattaforma iPhoneOS, catalogo compilato, sette icone alternative,
risorse Compose presenti e integrità ZIP. La correzione di `FRAMEWORK_SEARCH_PATHS` rimuove un percorso duplicato con newline.

La CI usa permessi repository di sola lettura, Actions ufficiali bloccate a SHA e checkout senza `references/`,
`test-media/` e `.claude/`. Non esporta dati o musica di test nell’app. Non usa cache persistenti nella prima configurazione.

**Una IPA generata non dimostra l’esecuzione su iPhone.** La libreria e il player iOS attuali restano una demo muta;
questo workflow non implementa scansione o riproduzione native. Firma/installazione, flussi reali e runtime iOS restano da verificare.

## Prima esecuzione

**Build riuscita e IPA scaricata/verificata**: [run 40229462675](https://github.com/cmdr-chara/Songlass/actions/runs/40229462675),
commit `7147911c5a1623b5402bf1ba3c2b6246829ab709`. Runner macOS 26, Xcode 26.6 (17F113), SDK iPhoneOS 26.5,
JDK 21. Job completato in 7m25s; build/package 7m09s. Il tentativo precedente si era fermato nella validazione del workflow
per l’uso di `runner.temp` nel contesto `jobs.env`; corretto spostando l’impostazione in uno step.

Verifica locale indipendente dell’artifact: checksum coincidente con metadati CI e file SHA, ZIP integro,
eseguibile Mach-O 64 bit arm64 di tipo executable, piattaforma binaria iOS device (2), bundle
`dev.cmdrchara.songlass`, minimo iOS 15.3, sette icone alternative e 88 file di risorse Compose.
Catalogo compilato presente; nessun profilo di provisioning incluso. Nessun runtime iPhone dichiarato.

- File: `/home/chara/Work/songlass-ipa-2026-10-25/Songlass-unsigned.ipa`
- Dimensione: **18.074.146 byte**
- SHA-256: `9839fb1119e1977c8fb13e3cadcf561c547b460160140c0c23ed9077d6ba1007`
- Evidenze locali: `verification.json`, `build-state.json`, artifact originali e log nella stessa cartella.

La repository è stata riconfermata privata dopo il run. Durante la prima build, main era rimasto a
`5e4f1a99d9f5f0b18d1b59783ae5c2317e151ae2`; in seguito l’utente ha richiesto commit e push in repo privata.
Workflow, script, correzione Xcode e aggiornamenti precedenti sono quindi integrati in `main` con fast-forward,
senza force-push né cambio di visibilità. Il branch CI e il commit dell’IPA restano disponibili.
