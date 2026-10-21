# Mini player, widget e focus — audit UI del 21 ottobre 2026

## Livello delle prove

Revisione del codice effettivo, delle primitive dei tre stili e dei layout Android XML.
Le modifiche risolvono vincoli e sequenze verificabili nel sorgente. **Non sono una verifica
visiva runtime:** l'unico tentativo AVD documentato ha incontrato ANR di sistema e dell'app;
non esistono catture Before/After utilizzabili di Songlass per questo incremento. Non sono
stati prodotti mockup sostitutivi, ridotti blur/rifrazione o riavviati emulatori in loop.
Il gate integrato è passato: **812 test core / 102 suite e 36 test design system / 4 suite**,
zero fallimenti/errori/skipped; lint **0 errori / 19 warning**, shared iOS Arm64 e APK debug.
Il probe dei 216 casi widget è compilato, **non eseguito**.

## Mini player e testo di sistema

I mini player imponevano altezze esatte: Liquid 56 dp, Material 64 dp e Miuix 68 dp. Due righe
di titolo/artista a dimensione di sistema elevata potevano superare quello spazio, senza che
la superficie crescesse. Le tre primitive usano ora quelle misure come **minimo**, con padding
verticale esplicito: cover e controlli mantengono le dimensioni ordinarie, mentre il testo può
far crescere il contenitore. Il frame di partenza della transizione e il padding dello scaffold
seguono la dimensione effettivamente misurata.

Liquid evita inoltre la variante minimizzata fra i due controlli circolari quando le altezze
di riga scalate più il padding non rientrano nei 56 dp. Usa la conversione della densità Compose,
non la moltiplicazione manuale per fontScale. La regola resta nella primitiva del tema;
nessuna condizione sul tema è stata sparsa nelle schermate. Riduci movimento conserva il
comportamento già previsto e la qualità dei materiali non è stata abbassata.

## Widget: dimensioni disponibili e controlli

Prima, tutti e tre i widget proponevano il layout largo a partire da **220 × 100 dp**.
Già i vincoli XML fissi richiedevano larghezze di 262 dp per Liquid e 292 dp per Material;
cover più padding richiedevano rispettivamente almeno 112 e 120 dp di altezza. Il launcher
poteva quindi selezionare una variante che non entrava nello spazio dichiarato. Miuix aveva
un'altra geometria, ma riceveva lo stesso cutoff. Questo è un confronto dei vincoli sorgente,
non una misura su launcher.

`WidgetLayoutSizing` misura gli XML Android reali, prima per la larghezza minima dei controlli,
poi a quella larghezza con le etichette effettive per l'altezza. La larghezza non cresce con un
titolo lungo: il testo usa l'ellissi già prevista. I TextView applicano anche il font scaling
non lineare di Android e gli eventuali glifi di fallback. Le misure sono su Main, memorizzate
per l'ultima coppia di etichette di ogni stile/configurazione; niente misura o allocazione su
ogni tick della riproduzione. La cache contiene al massimo tre misure larghe e una compatta.

I target play/previous/next dei sei XML ora sono almeno **48 × 48 dp**; le forme, le superfici
e i colori distinti restano propri di ogni stile. Material mantiene il play largo 64 dp nella
variante larga e il pill da 56 dp in quella piccola. L'initialLayout usa la variante compatta,
così il primo aggiornamento non parte da un layout largo incompatibile con un widget piccolo.

Nel Liquid compatto il play si trova nell'angolo superiore; il titolo occupa in basso una
larghezza di 86 dp su una tile di 110 dp. Prima della correzione del target era 46 dp; una
prima variante da 48 dp lasciava soltanto 30 dp ed è stata corretta prima dell'integrazione.
Si mantengono due righe se entrano sotto il play con almeno 4 dp di separazione; altrimenti
una riga con ellissi conserva il font richiesto dal sistema. L'altezza dello scrim segue il
titolo misurato. La descrizione accessibile della radice mantiene titolo e artista completi.
Non è stato ridotto automaticamente il font per far entrare i controlli.

Riferimenti tecnici primari consultati:

- [Layout responsive degli app widget](https://developer.android.com/develop/ui/views/appwidgets/layouts).
- [Font scaling non lineare Android 14](https://developer.android.com/about/versions/14/features#non-linear-font-scaling).

## Focus nei segnalibri

L'effetto di focus dipendeva soltanto da un contatore di attenzione. Annullare o salvare
l'editor mentre attendeva scroll/frame poteva lasciare il job attivo dopo la rimozione del
campo. Ora l'effetto dipende anche da editor, errore e presenza della selezione, e ricontrolla
lo stato prima di chiedere focus. La review successiva ha incluso anche la destinazione attiva:
lo scroll e il focus leggono di nuovo route, scheda, player e overlay, perché una schermata uscente
può rimanere composta durante la transizione. Non cambia il testo delle bozze né il comportamento dei marker.
La correzione della ricerca musicale è documentata separatamente in `search-focus-2026-10-21.md`.

## Home personalizzata e artisti secondari

La Home mostrava il recupero solo quando tutte le sezioni erano nascoste. Scegliere soltanto
«In questo giorno», in una giornata senza anniversari o ricordi, lasciava una pagina con
solo titolo e footer. Lo stato vuoto ora considera i contenuti effettivi delle sezioni visibili,
spiega la situazione e conserva il pulsante Personalizza. Non modifica le preferenze dell'utente
né aggiunge sezioni automaticamente; usa i componenti comuni e un messaggio IT/EN distinto.

Dal menu della traccia nel player, il comando verso un artista secondario apriva la route senza
chiudere Now Playing. Il dettaglio restava coperto e il comando sembrava inattivo. Artista
principale e crediti aggiuntivi ora passano dallo stesso helper, che chiude il player e apre il
dettaglio nella scheda corrente. L'elenco artisti e i dati musicali non vengono cambiati.

## Probe Android e verifiche ancora aperte

`WidgetLayoutProbe` applica i RemoteViews reali e misura le viste Android, senza file audio,
preferenze dell'utente o screenshot generati. Sono previsti 216 casi: tre stili, chiaro/scuro,
font 100/150/200%, LTR/RTL, etichette lunghe con diacritici/CJK/emoji e varianti piccola/larga.
Controlla target, bounds, altezza del testo, separazione titolo/play e copertura dello scrim.
La direzione viene impostata anche sulla radice non collegata a una finestra, per non chiamare
RTL un layout rimasto LTR. L'esecuzione del probe rimane aperta finché manca un runtime stabile.

Dopo l'installazione del debug APK:

```sh
adb shell am broadcast -n dev.cmdrchara.songlass/.debug.BrowseProbeReceiver \
  -a dev.cmdrchara.songlass.debug.BROWSE_PROBE --ez widgetLayout true
adb logcat -d -s SonglassWidgetLayout BrowseProbe
```

Restano da eseguire: selezione responsive in launcher reali, resize/ridimensionamento display,
font fallback dei dispositivi, etichette complete TalkBack, sei combinazioni look/aspetto,
scroll e transizioni mini/esteso, tastiere, gesture e focus dei segnalibri/Cerca durante Back,
annullamento e ricreazione Activity. Il probe misura viste Android quando viene eseguito;
non sostituisce l'ispezione visiva dei widget o dell'intera UI Compose.

## Seconda revisione prima della pubblicazione

La review indipendente ha trovato e fatto correggere due problemi nel primo candidato, entrambi
ricontrollati dopo il fix. Miuix usa lo scaffold Liquid senza minimizzazione e fornisce token con
lineHeight non specificato: una conversione incondizionata toDp avrebbe lanciato un'eccezione.
Il branch ora verifica prima il look e poi che entrambe le metriche siano sp; in assenza di
metriche esplicite conserva la navbar estesa. Il bytecode degli AAR risolti Miuix 0.9.4 e Compose
ui-unit 1.12.1 conferma il contratto delle unità, senza costituire una prova dell'app in esecuzione.
Il secondo problema era il focus tardivo dei segnalibri durante una transizione di uscita: il
nuovo callback isActive legge la destinazione corrente prima dello scroll e dopo il frame.

Le condizioni e gli hash della review sono conservati in
`evidence/ui-accessibility-review-2026-10-21/`. Il dispatch debug `widgetLayout` è collegato
esplicitamente al nuovo probe, prima di creare il MediaBrowser; senza tale ramo il comando
ADB sopra non avrebbe eseguito le verifiche dei layout.

## Verifica integrata

Le 22 unità del candidato e i due hook App/receiver sono state integrate dopo la seconda review;
Cerca conserva il suo consumo unico in AppState. Il gate completo include anche
`:designsystem:testAndroidHostTest` e `:androidApp:assembleDebug` oltre ai tre task richiesti.
Log `evidence/env/audit2-ui-gate1.log`; XML e hash congelati in `audit2-ui-812-final/`.
Il core è invariato rispetto all'incremento M3U e resta a 812 test; nessun test è stato rimosso.

I due warning lint aggiuntivi rispetto ai 17 precedenti sono `SetTextI18n` sul campione tipografico
«Mg» usato per misurare una vista scollegata: il campione viene sostituito dalle etichette reali
prima della misura finale e non viene pubblicato nei RemoteViews. Sono stati esaminati e lasciati
visibili nel report lint; non riguardano messaggi dell'interfaccia non tradotti. I controlli di lint
non sono stati disabilitati.

APK debug compilato: 53.363.064 byte, SHA-256
`6b9b17bf573e910f7fedc19ae0b87d6eb53a1b663fa55370624464a39993a850`.
La compilazione include i tre moduli dei temi, il nuovo helper di misura e il dispatch del probe.
Non è stato avviato: altezze/target dimostrabili dal codice e compilazione non certificano contrasto,
rifrazione, leggibilità effettiva, IME o assenza di sovrapposizioni sui dispositivi. La QA nativa dei
blocchi 1/2 e la matrice dei sei aspetti rimangono aperte.
