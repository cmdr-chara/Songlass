# Recupero e integrazione UI + Poweramp — 27 ottobre 2026

## Origine del problema

Il checkout `/home/chara/Songlass` era su `main` a `c3b4064`, con sei commit delle nuove funzioni
Poweramp dopo `0ffb850`. Il worktree `/home/chara/Work/songlass-liquid-review` era sul ramo
`review/platform-ui-20261026` a `d20b2cb`, con quindici commit UI separati e 34 file locali non
committati. Le build UI installate sul telefono provenivano dal secondo checkout: quel lavoro
non era presente nel `main` usato dall'altro agente. Anche la risposta sulle feature mancanti
era basata sulla roadmap di quel ramo separato ed era quindi arretrata rispetto a `main`.

## Conservazione e integrazione

- Backup locale dei 34 file con tar, patch binaria e manifest SHA-256:
  `/home/chara/Work/songlass-recovery-20261027-dldra95_`.
- `576b14c`: checkpoint completo dei 34 file, con confronto degli hash dei blob Git contro il manifest.
- `8cde506`: merge locale delle due storie nel worktree isolato
  `/home/chara/Work/songlass-integrated-20261027`.
- Quattro file con conflitti risolti: CLAUDE, roadmap, `Glass.kt` Liquid e `MaterialLook.kt`.
  Le superfici conservano i parametri della linea UI e applicano la nuova impostazione blur.
- Il renderer unificato Liquid, assente dalla base DeepSeek, riceve il raggio scalato attraverso
  il frame. Il RenderEffect viene ricreato solo quando cambia il raggio; nessun secondo blur
  e nessuna animazione della preferenza. Default rimane 6,5 dp; Off evita il renderer attraverso
  il fallback e la sorgente assente nello scaffold.
- I 109 file modificati soltanto dalla linea Poweramp risultano identici a `c3b4064`.
  I file della sola linea UI sono identici a `576b14c`, salvo i due file del renderer appena
  adattati al controllo blur. Le sette aree condivise sono state confrontate separatamente.
- Entrambi i capi originali risultano antenati del candidato. Nessuna riscrittura o force-push.

## Gate sul candidato `8cde506`

```text
:core:testAndroidHostTest :designsystem:testAndroidHostTest
:androidApp:assembleDebug :androidApp:lintDebug
```

Invocazione offline con un worker e compilatore Kotlin in-process; cache Gradle del checkout principale.
Log: `/home/chara/Work/songlass-ui-poweramp-integration.log`.

- BUILD SUCCESSFUL, 201 task: 163 eseguiti / 38 dalla cache.
- Core: 1229 test in 152 suite, zero fallimenti/errori/skipped.
- Design system: 40 test in 5 suite, zero fallimenti/errori/skipped.
- Conteggi ricalcolati dai report XML, con raccolta non vuota per entrambi i moduli.
- Lint: 0 errori / 18 avvisi. APK Android debug compilato nel checkout di integrazione.
- Le modifiche successive al gate riguardano soltanto la documentazione.

## Confini della verifica

Non è stata installata questa integrazione sul telefono e non sono state eseguite chiamate
reali a iTunes o Last.fm. Le prove native UI precedenti conservano il proprio commit/hash e
non attestano la resa delle nuove funzioni o l'ascolto del candidato unito. Restano aperte la
matrice dei tre stili, testo grande/RTL/TalkBack, gli scenari hardware audio e il runtime iOS.

Il risultato viene portato nel checkout principale con fast-forward solo dopo averne verificato
HEAD e pulizia. Le vecchie worktree restano recuperabili. Il push non fa parte di questo recupero.
