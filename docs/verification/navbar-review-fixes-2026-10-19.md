# Navbar: correzioni della review, 2026-10-19

Correzioni dei soli difetti R01 e R02 della review dei tre stili. Nessuna nuova
libreria o modifica ai componenti Material, alla Home o alla logica musicale.

| ID | Difetto e correzione | Verifica |
| --- | --- | --- |
| R01 | La rifrazione Miuix ripiegava le coordinate della scena e ripeteva la scritta sul bordo inferiore. Il bend ora segue il 35% della fascia ottica e la pressione. | Screenshot durante trascinamento in chiaro/scuro: nessuna seconda etichetta sul bordo; lente ancora espansa. Al rilascio si apre Libreria. |
| R02 | Liquid calcolava il bersaglio dalla sinistra fisica, mentre Row e offset seguono l’ordine logico. Coordinate invertite in RTL e direzione inclusa nelle chiavi del gesto. | Home → Libreria e Libreria → Home riusciti sia in LTR sia con lingua app `ar`; tap Cerca mantiene campo focalizzato. |

Il controllo numerico della sezione centrale della lente comprende la dispersione
RGB e pressioni da 0 a 1: pendenza minima positiva 0,1865. È un controllo della
mappatura, non una prova completa di qualità ottica o prestazioni GPU.

## Build e stato finale

`./gradlew :androidApp:assembleDebug :androidApp:lintDebug :shared:compileKotlinIosArm64 --console=plain`

Riuscito in 18 secondi. Verifica sul solo `emulator-5554`; APK installato con `-r`.
Impostazioni finali ripristinate e rilette: Liquid Glass, aspetto System, scala font
1,0, lingua app predefinita, Riduci movimento/trasparenza disattivati. Processo
Songlass attivo; il buffer crash del successivo avvio non menziona il pacchetto.

Durante il primo controllo l’emulatore si è chiuso dopo le verifiche Miuix:
causa non determinata. AVD riaperto senza wipe e stessa build reinstallata con
`-r`; preferenze esistenti conservate. I controlli Liquid sono stati completati
sul successivo avvio. Questo non dimostra la stabilità GPU dell’emulatore.

Evidenze locali: `/home/chara/Work/songlass-navbar-fixes-2026-10-19/`:
`ui-checks.json`, screenshot `miuix-*-held*.png`, `liquid-rtl-*.png`,
`final-state.json`, `rim-mapping.json` e `build.log`. La review originaria resta
in `/home/chara/Work/songlass-review-three-2026-10-19/review.json`.

APK: `/home/chara/Work/Songlass-exports/Songlass-2026-10-19-navbar-fixes.apk`.
SHA-256: `6812320799fc91c30f4bed53d6a8c032a0082e87d17cd64b5e423c2d232ed924`.

R01 e R02 risolti nella verifica mirata. Nessun altro difetto individuato nel delta
di riparazione; TalkBack, iOS reale e stabilità/performance GPU restano fuori da
questa verifica. Nessun commit o push effettuato.
