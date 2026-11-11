RUBRICA COMMERCIALE ANDROID V5 — PROGETTO ANDROID STUDIO

FUNZIONI
- Scatta una fotografia completa con la fotocamera Android, oppure scegli una foto esistente.
- Google ML Kit OCR latino integrato nell'app: riconoscimento locale (nessun account AI o costo per scansione).
- Estrae email, sito, telefono con etichetta esplicita e ragione sociale quando riconoscibile.
- Nome e ruolo NON vengono inventati: si compilano manualmente se necessari.
- Inserimento manuale anche solo con Ragione sociale. Sono facoltativi nome, ruolo, telefono, email, sito, note.
- Email generiche tipo info@azienda.it consentite.
- Esporta CSV compatibile con CRM_Import_Android.bas; seleziona la cartella OneDrive nel selettore file Android, se disponibile.

INSTALLAZIONE
1. Su un PC installa Android Studio con Android SDK.
2. Estrai lo ZIP e apri la cartella RubricaAndroidV5 come progetto.
3. Lascia completare la sincronizzazione Gradle e scaricare le dipendenze.
4. Collega un telefono Android, abilita la modalità sviluppatore e debugging USB, poi premi Run.
5. Per creare un APK: Build > Build APK(s). L'APK debug viene creato in app/build/outputs/apk/debug/.
6. Per distribuirla a colleghi, va firmato un APK di rilascio e verificata la policy IT aziendale.

SALVATAGGIO CRM
- Premi 'Salva contatto per CRM'. Il selettore file Android ti permette di scegliere un percorso compatibile, anche OneDrive se appare tra i provider.
- Su PC sincronizza la cartella con i file CSV e avvia ImportaContattiAndroid sul CRM Excel di test.
- Il CSV ha esattamente 9 colonne e separatore punto e virgola come la V4.
- La macro Excel esistente accetta persone e telefoni vuoti: richiede soltanto company.

LIMITI V5 TEST
- Non è un APK già compilato: in questo ambiente non sono disponibili Android Studio / Android SDK / Gradle.
- Non è stata testata su Android reale, né con Excel Windows.
- OCR migliore sui caratteri non implica riconoscimento perfetto di ragione sociale/nome/ruolo.
- Il salvataggio CSV richiede un'azione dell'utente; nessuna sincronizzazione OneDrive silenziosa.
- Senza email/telefono/persona, la macro precedente non individua tutti i duplicati: controllare prima di importare.
- Un account Microsoft / OneDrive per dispositivo potrebbe essere necessario per sincronizzare i CSV, anche se non serve alcun account AI.
- Prima di usare con clienti reali, approvare il trattamento dei dati in ambito aziendale.
