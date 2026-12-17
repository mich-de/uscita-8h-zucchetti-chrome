# Uscita 8h — Zucchetti

Add-on Chrome e app Android che leggono le timbrature di oggi da Zucchetti HR
nella sessione già loggata e calcolano l'ora di uscita per totalizzare
**8 ore lavorative**, pausa inclusa.

Sola lettura: non timbrano, non modificano nulla, nessuna password salvata.
Nessun dato personale o aziendale nel codice: il portale è configurabile,
ad esempio `https://saas.hrzucchetti.it/tuaazienda`.

## Regole ufficio incluse
- Primo ingresso tra le **08:30 e le 09:30** (avviso se fuori finestra o mancante)
- Secondo ingresso (rientro pausa) entro le **15:00**
- Uscita massima entro le **19:30** (avviso se le 8 ore vanno oltre)
- Timbratura mancante rilevata e segnalata, con nuova uscita stimata
- Notifiche 15 minuti prima e all'ora di uscita
- Controllo aggiornamenti dalle release di questo repository
- Tutti gli orari sono modificabili

## Chrome (`chrome/`)
1. Apri `chrome://extensions`, attiva «Modalità sviluppatore».
2. «Carica estensione non pacchettizzata» → cartella `chrome/`
   (genera prima le icone con `python3 chrome/make-icons.py`, richiede Pillow),
   oppure usa il pacchetto `.crx`/`.zip` delle release.
3. Imposta il portale della tua azienda nell'add-on.
4. Apri Zucchetti già loggato e scorri fino a «Visualizzazione timbrature»:
   l'add-on legge entrata/pausa/rientro e mostra l'uscita come badge.

## Android (`android/`)
APK nelle release. In alternativa build da sorgente con `android/build.sh`
(Android SDK build-tools 34 + JDK 17, firma con il tuo keystore).
Nell'app: imposta il portale, tocca «Aggiorna da Zucchetti», accedi e scorri
fino a «Visualizzazione timbrature». Widget Home e statistiche inclusi.

Fa fede il totale sul cartellino Zucchetti: il calcolo non applica
arrotondamenti o flessibilità aziendali.
