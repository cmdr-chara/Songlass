# Aspetto: scala del testo e sfocatura dello sfondo — verifica del 27 ottobre 2026

Voce #11 della sequenza Poweramp: due preferenze nella pagina Aspetto (`settings.text_scale`,
`settings.blur_intensity`), applicate nei tre stili. Direzione e valori:
[design/aspetto-scala-blur-2026-10-27.md](../design/aspetto-scala-blur-2026-10-27.md).
Gate Android sul commit di lavoro (baseline `0ffb850`), nessun commit e nessun push.

## Modifiche

- `core/settings/AppPreferences.kt`: `BlurIntensity` (off/low/default/high), `textScale` (default 1.0),
  `blurIntensity` (default Default), `AppFontScale.resolve` (prodotto, clamp 0.85..2.0).
- `core/settings/AppSettings.kt`: lettura tollerante, setter con validazione, chiavi
  `settings.text_scale` / `settings.blur_intensity`, reset della pagina Aspetto.
- `core/settings/SettingsSearch.kt`: `SettingsTarget.TextScale` e `SettingsTarget.BlurIntensity` con
  sinonimi IT/EN.
- `designsystem/theme/BackgroundBlur.kt`: `BlurStrength` (fattori 0 · 0.5 · 1 · 1.5) e
  `LocalBlurStrength`; `scale(radius)` non tocca tinte/rifrazione.
- Temi: raggi moltiplicati e resa piena quando il blur è off — `theme-liquidglass/Glass.kt`
  (24/16/12 dp), `theme-liquidglass/Navigation.kt` (niente `HazeState` con blur off),
  `theme-materialglass/MaterialLook.kt` (22/36 dp), `theme-miuix/MiuixSurface.kt` (24/12 dp),
  `theme-miuix/MiuixNavigationGlass.kt` (16 dp), `theme-miuix/MiuixLayer.kt` (niente
  `rememberLayerBackdrop` con blur off).
- `shared/App.kt`: `LocalDensity(Density(density.density, AppFontScale.resolve(...)))` e
  `LocalBlurStrength`, alla radice.
- `shared/ui/SettingsScreen.kt`: sezione «Testo e sfondo» con due righe valore → picker, due note.
- `shared/ui/SettingsSearchContent.kt` + `SettingsSearchNavigation.kt`: titolo, percorso e valore
  della pagina, destinazione Aspetto.
- Risorse nuove `values/appearance_scale.xml` e `values-it/appearance_scale.xml` (un solo XML per
  lingua, solo segnaposto posizionali assenti: nessun argomento formattato).
- Test: `core/.../settings/AppearanceScaleTest.kt` (nuovo), `AppSettingsTest.kt`,
  `SettingsSearchTest.kt` (estesi), `designsystem/.../theme/BackgroundBlurTest.kt` (nuovo).

## Copertura automatica

- `AppearanceScaleTest` (10 test): default senza chiavi scritte; round-trip di tutti i cinque
  moltiplicatori e delle quattro intensità; rifiuto dei valori non offerti senza modificare stato o
  storage; fallback di valori sconosciuti/malformati senza riscrivere il dato; nessuna scrittura
  quando il valore coincide; reset Aspetto che azzera entrambe le voci e lascia intatte le altre
  pagine; setter ignorati durante un ripristino backup; `AppFontScale` (prodotto, clamp 2.0 e 0.85,
  fallback su valori non finiti/non positivi).
- `AppSettingsTest`: la pagina Aspetto del test «ogni pagina ripristina i propri default» ora
  include i due campi nuovi.
- `SettingsSearchTest`: le due voci si trovano in IT e EN («text size»/«dimensione del testo»,
  «background blur»/«sfocatura dello sfondo»), `blur` e `sfocatura` classificano l'intensità prima
  di «Riduci trasparenza», e le parole condivise non nascondono le voci di accessibilità.
- `BackgroundBlurTest` (4 test): i fattori sono esattamente 0/0.5/1/1.5; Default non cambia i raggi
  di riferimento (24/16 dp); Low/High li dimezzano/accrescono senza toccare altro; solo Off
  disattiva lo strato di blur.
- Nessun test strumentato di layout: il progetto non ha dipendenze `compose-ui-test` e la consegna
  vieta nuove dipendenze. Il comportamento a testo grande è quindi coperto da compilazione,
  revisione statica dei rami esistenti (sotto) e dalla QA nativa del Lead, non da un test automatico.

## Gate

Comando (script `.sandbox/gradle.sh` aggiornato dal Lead con `ANDROID_USER_HOME` e copia del
debug keystore, workaround reso permanente; nessuna modifica ai file del repository):

```bash
./.sandbox/gradle.sh --offline \
  :core:testAndroidHostTest :designsystem:testAndroidHostTest \
  :androidApp:assembleDebug :androidApp:lintDebug
```

Esito: **BUILD SUCCESSFUL**, exit 0 in due esecuzioni consecutive sull'albero condiviso
(`.sandbox/logs/appearance-scale-gate.log` alle 13:27 e `appearance-scale-gate-final.log` alle
13:33, con l'APK poi ricostruito dagli altri agenti ma sempre verde).

- `:core:testAndroidHostTest`: **1112 test, 138 suite, 0 fallimenti/errori/skipped**, eseguiti
  davvero con `--no-build-cache` (`appearance-scale-tests-final.log`, exit 0), non ripristinati da
  cache.
- `:designsystem:testAndroidHostTest`: **40 test, 5 suite, 0 fallimenti** (36 preesistenti + 4
  nuovi).
- `:androidApp:assembleDebug`: verde. Ultimo APK dello snapshot condiviso:
  `androidApp/build/outputs/apk/debug/androidApp-debug.apk`, 57.527.084 byte,
  sha256 `5b8be8148eef5abca0ce840b5761b97f8c8758fc08251a95a38c7846f27f6041`. L'hash cambia a ogni
  modifica degli altri agenti (l'APK è dell'albero, non della sola funzione): il riferimento stabile
  è il gate verde, non l'hash. Al primo gate di questa funzione l'APK era 56.729.886 byte,
  sha256 `7248542b…`; entrambi contenevano le risorse e il codice descritti qui.
- `:androidApp:lintDebug`: verde, **0 errori / 18 avvisi** (`androidApp/build/reports/lint-results-debug.txt`,
  aggiornato alle 13:33 del 27/10), invariati rispetto alla base.
- Risorse verificate nell'APK: `assets/composeResources/.../values/appearance_scale.commonMain.cvr` e
  `values-it/appearance_scale.commonMain.cvr` contengono tutte le 14 chiavi IT/EN previste.

Il working tree è condiviso con altri agenti (valutazione/cambio categoria, rete, notifica): il gate
ha compilato anche il loro codice in corso, quindi l'APK è uno snapshot dell'albero, non un
artefatto della sola funzione #11. Le prove attribuibili a questa funzione sono i test core e
designsystem, la compilazione, il lint e le risorse impacchettate. Durante la sessione un test di un
altro agente (`core.net.JsonParsingTest`) ha fallito una volta; non è stato toccato e il gate finale
è verde.

## Revisione statica del testo grande

Il clamp permette al massimo 2.0 (prima raggiungibile solo come impostazione di sistema), e i
componenti esistenti che leggono `LocalDensity.fontScale` ricevono ora il valore combinato:

- `SettingsScreen`/`SettingsOptions`: oltre 1.3 il controllo segmentato diventa righe radio a piena
  larghezza; `CrossfadeDurationEditor` impila Salva/Annulla.
- `LiquidSettingsValueChoice`: oltre 1.3 titolo e valore si impilano; le due nuove righe usano questa
  primitiva e restano quindi leggibili a qualunque scala.
- Mini player della navbar: la minimizzazione è consentita solo se le altezze di linea scalate
  entrano nell'altezza compatta (nessun taglio del sottotitolo).
- Righe valore e picker delle altre pagine non sono stati modificati: la scala arriva dal provider
  unico, non da override locali.

## Prove non eseguite (limiti)

- **Nessuna prova nativa**: nessuna installazione, nessuno screenshot, nessuna cattura a 150%/200%;
  l'emulatore e la QA sul dispositivo sono del Lead. Rese Off/Bassa/Alta non sono state viste a
  schermo, solo derivate dai raggi e dal fallback esistente di «Riduci trasparenza».
- Nessuna misura di costo GPU con Alta (raggio ×1.5); il caso Off è il più leggero per costruzione
  (nessuno strato allocato), ma non è stato misurato.
- Nessuna compilazione o runtime iOS in questo gate (gate Android per regola di progetto); le
  modifiche sono in `commonMain` e usano solo API Compose comuni.
- TalkBack/RTL e approvazione visiva dell'utente restano aperti; i valori Bassa/Alta non sono stati
  scelti insieme all'utente.
- Il fallback «Off = superficie piena» è una scelta di prodotto documentata, non una verifica visiva:
  riproduce la resa già approvata di «Riduci trasparenza».
