# Rifinitura del materiale Liquid — 26 ottobre 2026

Il kit privato `liquidglass.zip` è stato usato come riferimento visivo e concettuale per capsule
piccole: dettaglio dello sfondo e materiale scuro distinguibile dal nero. Il report
`Results/linux-refinement-06/ACCURACY-REPORT.txt` descrive un proprio renderer Mac/Linux e mescola
campioni già disponibili; non dimostra prestazioni Android e non fornisce una ricetta equivalente
per Compose. Non sono stati importati codice, asset o dipendenze dal kit.

Nel renderer condiviso di Songlass la componente base scura a riposo passa da 0,08 a 0,12;
la protezione del contrasto della selezione e il ramo chiaro sono invariati. Su Android il blur
unico del backdrop passa da 8 a 6,5 dp, senza un secondo campionamento o layer. È un adattamento
moderato, non un port del renderer del kit. La modifica non è una correzione dimostrata della
linea intermittente osservata sul telefono.

## Verifica

- Codice `02f54a82d77ceaad87cf5dd206237657b629a5c1`: build debug e lint Android riusciti,
  lint 0 errori/18 avvisi. APK SHA-256 `c2ffb2227d5a41c8d6c5f51eb42547c54e6a20f40191dc78f1d485f3726f2d19`.
- POCO `YD6DZDFA7DEAFQTG`: aggiornamento `install -r`, APK verificato, Home avviata, impostazioni e
  raccolta conservate. Confronto dark a riposo nella stessa scena: alcuni pixel interni della capsula
  su nero sono passati da (10,10,10) a (15,15,15); accento selezionato (159,135,255) e fondo massimo
  rilevato (46,46,46) restano uguali. È una misura locale, non una certificazione del contrasto su ogni
  copertina o tinta della navigazione. I fotogrammi privati rimangono in `/tmp/songlass-optics-{before,after}-benchmark-20261026.png`.
- Sul telefono quattro andate/ritorni della bolla per campione, con `dumpsys gfxinfo` azzerato prima di
  ogni sequenza. Il 90° percentile riportato è stato 15 e 27 ms per la versione precedente; 23, 15 e 32 ms
  per la nuova. Sono brevi prove manualmente controllate, con riscaldamento/processi non perfettamente
  equivalenti e andamento molto variabile: non dimostrano né un miglioramento né una regressione di performance.
  Rapporti temporanei `/tmp/songlass-optics-gfx-{before,before2,after,after2,after3}.txt`.
- AVD isolato `songlass_liquid_review` / `emulator-5558`, KVM e GPU host: sette frame della sequenza
  pressione/rilascio e trascinamento Home → Libreria → Home in tema chiaro completati. Revisione visiva
  mirata dei frame; dati sintetici. Evidenze `/home/chara/Work/songlass-liquid-optics-light-20261026/`.

Restano aperte prove di contrasto su copertine e tinte reali estreme, frame timing controllato con app
release sul telefono e runtime iOS. Nessun giudizio generale di equivalenza Apple o di performance invariata.
