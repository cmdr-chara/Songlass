# Navigazione e lente, 19 ottobre 2026

**Stato corrente:** dopo la revisione dalle HIG, l’utente ha preferito la lente del
video SukiSU mantenendo ponte e Cerca separata. Vedere
[navigation-sukisu-2026-10-19.md](navigation-sukisu-2026-10-19.md).
La revisione HIG dell’overlay sottile e la prima prova di capsula unica qui sotto
rimangono documentate come passaggi storici.


## Richiesta e direzione

L'utente ha chiesto di ispirarsi visivamente alla barra di SukiSU e ha confermato
«Capsula unica in entrambi gli stili». Nessun codice SukiSU letto o copiato e
nessun asset incluso. Uno screenshot pubblico è stato consultato in `/tmp`;
le differenze Apple/Material seguono i rispettivi linguaggi visivi.

Una capsula centrata da massimo 360 dp, alta 64 dp, contiene Home, Libreria e Cerca.
Il mini player resta sopra e le destinazioni rimangono visibili durante lo scroll.
Liquid conserva la lente trascinabile, ora anche su Cerca. Material conserva ripple
e indicatore tonale sull'intera destinazione, con base della barra più neutra e
senza alone colorato inferiore. Le etichette sono sempre presenti e i bersagli
restano alti almeno 48 dp. Nessuna dipendenza aggiunta.

## Controlli

Build Android debug: `./gradlew -q :androidApp:assembleDebug` completata.
Non sono state ripetute le suite di test del core o le prove del player.
Installato con `adb -s emulator-5554 install -r`, mantenendo i dati. Confrontati
visivamente Liquid chiaro/scuro e Material chiaro/scuro, con copertine dietro
la barra. Capsula unica, selezione completa, tre etichette leggibili e colori
coerenti nei quattro casi. Preferenze ripristinate a Liquid/Sistema.
Screenshot in `/home/chara/Work/songlass-verification-2026-10-19/navigation/`.
APK esportato in `/home/chara/Work/Songlass-exports/Songlass-2026-10-19-navigation.apk`.
Nessun commit o push effettuato.

iOS: nessuna esecuzione disponibile su questa macchina Linux.

## Riferimenti

- [SukiSU, aspetto configurabile](https://sukisu.org/)
- [Screenshot SukiSU consultato](https://note.com/limzei89/n/nf294d5bfb13c)
- [Apple HIG, Tab bars](https://developer.apple.com/design/human-interface-guidelines/tab-bars)
- [Material 3, Navigation bar](https://m3.material.io/components/navigation-bar/overview)

Apple permette una tab di ricerca dedicata; la capsula unica è una variante
esplicitamente scelta dall'utente. L'indicatore Material che comprende anche il
testo è una variante già richiesta in Songlass, mantenuta in questa revisione.

## Riferimento video successivo

L'utente ha fornito `/home/chara/Downloads/Telegram Desktop/video_2026-10-19_10-14-52.mp4`.
I fotogrammi mostrano una selezione Liquid che si solleva fuori dalla barra e rifrange
lo sfondo, oltre alla variante Material. La sola capsula della prima revisione non
rappresentava quel movimento. La selezione Liquid ora è una lente Haze separata dal
vetro di base: stesso source della pagina, filtro ottico proprio, crescita al tocco
e al trascinamento, ritorno elastico e lieve ingrandimento di icona/etichetta.
La base non ritaglia la lente. Il nuovo aggancio `navigationSelectionSurface` ha un
override tonale Material; Riduci trasparenza usa superfici solide e Riduci movimento
mantiene la geometria ferma. Nessuna lettura o copia del codice SukiSU e nessun asset
video importato nell'app.

Revisione con lente: build debug completata, APK installato sull'emulatore;
confrontati i quattro aspetti e catturato il trascinamento con lente sporgente.
Screenshot in `/home/chara/Work/songlass-verification-2026-10-19/navigation-lens/`.
Processo vivo e buffer crash vuoto durante il controllo. Il primo dump UI dopo
l'installazione non aveva ancora una root disponibile: la schermata è stata
controllata prima di ripetere il solo confronto. Nessuna suite core ripetuta.
Preferenze Liquid/Sistema ripristinate. L'APK aggiornato è esportato come
`/home/chara/Work/Songlass-exports/Songlass-2026-10-19-navigation-lens.apk`.

## Ripristino delle funzioni Liquid

L'utente ha chiesto di riavere «la bolla di ricerca e le altre feature». Ripristinati
il cerchio Cerca, il ponte liquido già presente e la riduzione durante lo scroll
(`GlassLook.minimizesOnScroll` di nuovo true, override Material false), mantenendo
lente Haze, ingrandimento al tocco e nuova rifrazione. Nessun intervento ai fix del
player. Build debug completata e APK installato mantenendo i dati. Controllata
la barra Liquid estesa con Cerca separata: processo attivo, buffer crash vuoto.
La prova manuale dello scroll è lasciata all'utente senza ripetere la matrice UI.
Screenshot in `/home/chara/Work/songlass-verification-2026-10-19/navigation-restored/`.
APK: `/home/chara/Work/Songlass-exports/Songlass-2026-10-19-navigation-restored.apk`.
