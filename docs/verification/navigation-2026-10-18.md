# Navigation bar: verifica del 18 ottobre 2026

Base: `2841882`, branch `main`. Richiesta: più contrasto e rifrazione, selezione che includa icona ed etichetta.

## Risultato

Material: la capsula tonale selezionata copre l'intera destinazione, con icona e testo nello stesso colore
ad alto contrasto sul contenitore. Bordo leggero, espansione dal centro e ripple sulla medesima forma.
Liquid: capsula scorrevole conservata, con riempimento e bordo più definiti; accento di icona ed etichetta
avvicinato al colore del testo per maggiore leggibilità. Ricerca resta nel cerchio separato.

`GlassLook.navigationBarSurface` separa il materiale della barra da quello del mini player. Il default è
Liquid e Material fornisce il proprio override. Rifrazione più forte ai bordi, base più stabile sotto le
etichette; Material usa meno aberrazione cromatica. Riduci trasparenza mantiene superfici opache e Riduci
movimento evita le animazioni della selezione. Nessuna dipendenza aggiunta.

## Controlli

```sh
./gradlew -q :core:testAndroidHostTest :androidApp:lintDebug :shared:compileKotlinIosArm64 :androidApp:assembleDebug
```

Passati: 230 test core (0 fallimenti, errori o saltati), lint Android, compilazione iOS e build debug.
Resta il warning preesistente per un safe call superfluo in `App.kt`. Nessun test core aggiunto per questo
ritocco visivo. iOS compilato, non eseguito.

APK installato con `adb install -r`, esclusivamente su `ANDROID_SERIAL=emulator-5554`.
Verifica visiva e comportamentale:

- Material e Liquid in chiaro e scuro, con Home/Libreria/Cerca e copertine sotto il vetro.
- Selezione Material comprensiva di etichetta; cambi tab funzionanti, con ruoli e stato selezionato mantenuti.
- Trascinamento Liquid da Libreria a Home; mini player in pausa, riduzione durante lo scorrimento e ritorno alla barra estesa.
- Opzioni Riduci movimento e Riduci trasparenza attivate nei due stili e poi riportate ai valori precedenti.

Processo vivo e buffer crash vuoto. SHA-256 dell’APK compilato e installato identico:
`7d06d67732eb4af404f6e165407c2e622145f95bc5578b2767bc410426af5fe0`.

Evidenze complete e ridotte in `/home/chara/Work/songlass-verification-2026-10-18/navigation/`.
Nessun push; commit locale soltanto.

Riferimenti consultati: [Apple HIG, Tab bars](https://developer.apple.com/design/human-interface-guidelines/tab-bars),
[Apple HIG, Materials](https://developer.apple.com/design/human-interface-guidelines/materials),
[Material 3, Navigation bar](https://m3.material.io/components/navigation-bar/guidelines).
