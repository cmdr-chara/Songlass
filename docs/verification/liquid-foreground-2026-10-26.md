# Etichette e bordo della lente Liquid — 26 ottobre 2026

Il problema di partenza è documentato in `platform-review-2026-10-26.md`: durante un trascinamento
la lente tagliava il testo in due copie con posizioni differenti. Il difetto si vedeva sia nel candidato
`98f2155` sia nella baseline `0ffb850`.

È stato studiato il kit privato `liquidglass.zip` (SHA-256 `d573d18ddca2a7e018fe8b503428cd0a9b33d14714cf22c00937cf91d13856d5`),
in particolare `README-LINUX.txt`, `Adapters/INTEGRATION.txt` e `Results/linux-refinement-06/ACCURACY-REPORT.txt`.
Il suo renderer lascia testo, input e accessibilità al toolkit ospite; non contiene una patch Android/Compose
per Songlass né dimostra prestazioni su telefono. Nessun codice, asset o dipendenza importati.

Nel percorso della superficie condivisa, la riga interattiva disegna le etichette una sola volta davanti
al vetro. La geometria e la rifrazione della superficie restano attive; le icone hanno layer decorativi
senza semantica, uno esterno e uno rifratto interno. Il campionamento dell'icona passa gradualmente
da identità al bordo fino alla rifrazione completa a 8 dp all'interno: ciò mira a far coincidere le sagome.
Il percorso senza superficie condivisa conserva il comportamento precedente.

## Prove

- Gate Android al commit `4324b6e`: APK debug e lint passati; 0 errori e 18 avvisi. Test core e design system
  recuperati dalla cache, non rieseguiti. Seconda build del codice `479c0f0`: APK debug e lint passati,
  0 errori / 18 avvisi. SHA-256 APK: `27c216de4c6fb7fa3981db36f48d83f3ec8baec1d8f320652955b355e4fd026e`.
- AVD separato `songlass_liquid_review` / `emulator-5558`, KVM e GPU host Intel, dati di test sintetici.
  La prima build ha superato pressione/rilascio e drag nei due versi sia in chiaro che in scuro; le catture
  confermano le etichette intere. Evidenze `/home/chara/Work/songlass-liquid-foreground-{dark,light}-20261026/`.
- La seconda build ha superato la stessa prova in scuro e chiaro con sette fotogrammi ciascuna. Nei frame
  visualizzati le scritte restano intere e la continuità dell'icona al bordo appare migliorata.
  Evidenze: `/home/chara/Work/songlass-liquid-rim-dark-20261026/` e
  `/home/chara/Work/songlass-liquid-rim-light-normal-20261026/`. I frame sono istanti selezionati,
  non una prova esaustiva di tutti i punti del gesto o di tutte le copertine.
- Sullo stesso APK hanno completato sette frame anche i percorsi scuri con movimento ridotto e
  trasparenza ridotta; i frame esaminati mantengono le etichette intere. Evidenze in
  `/home/chara/Work/songlass-liquid-rim-dark-reduced-motion-20261026/` e
  `/home/chara/Work/songlass-liquid-rim-dark-reduced-transparency-20261026/`.
  L'albero native conferma una sola destinazione identificabile per ciascuna delle due tab nel test;
  non sostituisce una prova TalkBack.

Nessuna misurazione comparativa delle prestazioni: la riga ora misura un testo aggiuntivo per scheda.
Da verificare contrasto su copertine reali e sfondi estremi, tutte le posizioni, TalkBack, RTL e testo grande,
frame timing sul telefono e runtime iOS. Le prove automatiche non dimostrano gradimento o fedeltà Apple.

## Controllo sul POCO — segnalazione della linea nel vetro

L'utente ha segnalato una divisione orizzontale visibile anche a schermata ferma. Una cattura reale
mostrava la linea su entrambe le capsule; una build diagnostica temporanea ha mostrato un input opaco
su tutta la barra e contenuto campionato anche nella metà inferiore in un'altra posa. Non è stata
individuata una causa certa. Dopo le reinstallazioni/riavvii il difetto non è più stato osservato e
l'utente ha confermato che non lo vedeva più; 187 frame di scorrimento non lo riproducevano.
Non è stata applicata una correzione del materiale e non si può escludere una ricomparsa.
Sul telefono è stata ripristinata la build normale, SHA-256 `27c216de4c6fb7fa3981db36f48d83f3ec8baec1d8f320652955b355e4fd026e`;
nessun dato o preferenza è stato cancellato. Il codice diagnostico rimane non committato nel solo
worktree isolato `/home/chara/Work/songlass-glass-probe` e non è incluso nell'APK normale.
