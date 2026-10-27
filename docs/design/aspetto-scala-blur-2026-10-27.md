# Aspetto: dimensione del testo e sfocatura dello sfondo — 27 ottobre 2026

Voce #11 della sequenza Poweramp. Due preferenze nuove nella pagina **Aspetto**, in tutti e tre gli stili:
dimensione del testo dell'app e intensità dello sfondo sfocato. I default riproducono esattamente il
rendering precedente; nessuna nuova dipendenza, nessun asset, nessun commit.

## Valori, chiavi e default

| Preferenza | Chiave | Valori offerti | Default | Semantica |
|---|---|---|---|---|
| `AppPreferences.textScale` (Float) | `settings.text_scale` | 0.85 · 1.0 · 1.15 · 1.3 · 1.5 | **1.0** | moltiplicatore della scala tipografica (sp), non dei dp |
| `AppPreferences.blurIntensity` | `settings.blur_intensity` | `off` · `low` · `default` · `high` | **default** | moltiplicatore dei raggi di blur esistenti nei tre temi |

- Entrambe rientrano in `SettingsArea.Appearance`: «Ripristina predefiniti» rimuove le due chiavi e
  riporta i valori di default, senza toccare le altre pagine.
- Le chiavi iniziano con `settings.` e quindi viaggiano già nel backup `.songlass` v1 come le altre
  preferenze; non serve alcuna modifica al formato.
- Compatibilità: un archivio esistente non contiene le chiavi → default, nessuna scrittura durante
  la lettura. Un valore sconosciuto o malformato (`0.9`, `huge`, `NaN`, `ultra`) ricade sul default
  **senza riscrivere** il dato su disco; i decimali scritti da build precedenti (`1.15`) sono
  accettati con tolleranza 0,001.
- I setter ignorano il valore se coincide con quello corrente, come le altre preferenze: impostare
  il default non crea chiavi.

## Scala del testo

Il punto unico di applicazione è `shared/.../App.kt`, alla radice del grafo Compose:

```
val density = LocalDensity.current
val fontScale = AppFontScale.resolve(density.fontScale, preferences.textScale)
CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) { AppContent(...) }
```

- Si sostituisce **solo** `fontScale`, mai `density`: ogni dp (padding, target 44/48 dp, altezze
  delle barre, seek bar) mantiene la dimensione fisica; cambiano solo i testi in sp.
- `AppFontScale.resolve(sistema, preferenza) = clamp(sistema × preferenza, 0.85, 2.0)`.
  - Il prodotto è voluto: chi ha già ingrandito il testo a livello di sistema ritrova lo stesso testo
    più grande scegliendo «Grande» nell'app, senza raddoppi silenziosi.
  - Il massimo 2.0 è il limite che il testo di sistema raggiunge già oggi: oltre, l'imbottitura fissa
    dei controlli e il chrome delle barre non regge più. Il minimo 0.85 evita testo più piccolo di
    quanto il sistema stesso permetta (0.85 × 0.85 darebbe 0.72).
  - Valori non finiti o non positivi (NaN, infinito, 0, negativi) ricadono su 1 per il fattore
    corrispondente, quindi la preferenza da sola non può svuotare la densità.
- La logica sta in `core` (`AppFontScale`), con test; i composable non contengono calcoli.
- Poiché il provider è alla radice, la scala vale anche per benvenuto, sheet, picker, menu e
  dialoghi, non solo per le schermate.
- I componenti che già si adattano al testo grande continuano a leggere `LocalDensity.fontScale`
  (ora combinato): righe valore/etichetta impilate (`LiquidSettingsValueChoice`), opzioni
  segmentate → righe radio (`SettingsOptions`), azioni Salva/Annulla impilate
  (`CrossfadeDurationEditor`), mini player non minimizzato quando le linee scalate non entrano.
  I testi oltre 1.3 continuano quindi a prendere i rami a colonna già verificati a 150%.

## Sfocatura dello sfondo

`BlurIntensity` (core) viene mappata alla radice in `BlurStrength` (designsystem, stesso schema di
`ArtworkStyle` → `ArtworkPresentation`) e fornita con `LocalBlurStrength`. I tre temi leggono il
CompositionLocal nei loro unici punti ottici; il fattore `radiusScale` è `off = 0`, `low = 0.5`,
`default = 1`, `high = 1.5` e moltiplica **solo** i raggi di blur, non tinte, rifrazione, white point
o luce.

| Tema | Superficie | Raggio di riferimento | Low | High |
|---|---|---|---|---|
| Liquid | barra di navigazione (capsula) | 24 dp | 12 dp | 36 dp |
| Liquid | altre superfici di navigazione (mini player) | 16 dp | 8 dp | 24 dp |
| Liquid | lente della barra | 12 dp | 6 dp | 18 dp |
| Material | barra di navigazione | 22 dp | 11 dp | 33 dp |
| Material | altre superfici di navigazione | 36 dp | 18 dp | 54 dp |
| Miuix | pannello di navigazione | 16 dp | 8 dp | 24 dp |
| Miuix | superficie normale / selezionata | 24 dp / 12 dp | 12 / 6 dp | 36 / 18 dp |

- **Default = 1.0**: stessi raggi, stesse ricette, nessuna regressione visiva. Lo è per costruzione,
  perché `scale()` moltiplica per 1 e il resto della ricetta non cambia; il fattore entra solo nelle
  chiavi di `remember` dello stile ottico.
- **Off** non è un blur a raggio zero: un vetro trasparente con contenuto nitido sotto è illeggibile
  e la rifrazione lascerebbe strisce di testo. Off usa la stessa resa piena e leggibile di «Riduci
  trasparenza» (Liquid: `secondaryBackground`; Material: `containerHigh`/`seaDecor`; Miuix: superficie
  nativa piena). In più non viene allocato nessuno strato: lo scaffold Liquid non crea lo
  `HazeState` (`hazeSource`) e `MiuixLayer` non crea il `rememberLayerBackdrop`, quindi non si paga
  né cattura né blur.
- **Riduci trasparenza resta prioritario e invariato**: se è attivo (preferenza o impostazione di
  sistema) i temi usano la superficie piena, indipendentemente dall'intensità.
- **Nessuna animazione dei coefficienti**: l'intensità è letta una volta nel punto ottico e
  applicata subito; non esistono `animate*AsState` né transizioni sui raggi. Cambiare valore
  ricompone la superficie con il nuovo raggio, come il cambio stile.
- **Nessun annidamento**: ogni superficie mantiene il suo unico strato ottico attuale; la modifica
  non introduce nuovi `hazeGlass`, `drawBackdrop` o passaggi di blur. I raggi sono applicati a
  quantità già esistenti nella stessa catena.

## Interfaccia

Nella pagina Aspetto, dopo le icone app e prima di Accessibilità, nuova sezione **Testo e sfondo**:

- riga «Dimensione del testo» con il valore corrente («Predefinito · 100%», «Grande · 115%», …) e
  picker delle cinque opzioni;
- riga «Sfocatura dello sfondo» con il valore corrente («Nessuna», «Bassa», «Predefinita», «Alta») e
  picker delle quattro opzioni;
- due note esplicative: la scala si somma a quella di sistema (fino al doppio), e con «Riduci
  trasparenza» le barre restano piene.

Si usano le primitive già esistenti di `GlassLook` (`SettingsValueChoice`, `SettingsFormGroup`,
`SettingsSection`, `SettingsHint`): nessun `if (stile == …)` e nessun renderer nuovo, quindi Liquid
mostra le sue righe con separatori e picker nativo, Material e Miuix i loro controlli nativi.
Target e semantica vengono dalle primitive (≥ 52 dp in Liquid, righe native negli altri), con
titolo e valore annunciati e il picker annullabile. Le due voci sono ricercabili in IT/EN
(`SettingsTarget.TextScale`, `SettingsTarget.BlurIntensity`) con percorso «Aspetto › Testo e
sfondo» e valore corrente nei risultati.

## Limiti dichiarati

- I valori Low/High non hanno ancora una revisione visiva dell'utente né una prova nativa: la QA
  del dispositivo è del Lead. Low/High cambiano solo il raggio, ma un raggio maggiore ha un costo
  GPU maggiore; il caso «Off» è il più leggero.
- Il clamp a 2.0 si nota solo con una scala di sistema fuori dall'intervallo standard (sotto 0.85 o
  sopra 2.0), non raggiungibile dalle impostazioni Android normali.
- Su Miuix il blur interno dell'highlight (2.4 dp, luce del bordo) non è uno sfondo sfocato e resta
  invariato; il vetro Material fuori dalla navigazione era già assente e resta tale.
