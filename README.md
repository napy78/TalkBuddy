# TalkBuddy – tutor di inglese AI a voce (stile Loora)

Android nativo (Kotlin + Jetpack Compose, minSdk 26).

## Come compilare
1. Apri la cartella in **Android Studio** (Ladybug o successivo) → Sync → Run.
2. Oppure da riga di comando: `./gradlew :app:assembleRelease` → `app/build/outputs/apk/release/`.
3. Oppure push su GitHub: il workflow `.github/workflows/build.yml` produce l'APK come artifact.

## Primo avvio
Impostazioni → scegli Gemini (gratis, chiave da aistudio.google.com/apikey) o Claude e incolla la chiave, scegli livello (A2–C1) e modello.

## Funzioni
- Conversazione vocale: riconoscimento (SpeechRecognizer, en-US) → AI → voce (TextToSpeech)
- Modalita' a mani libere: il microfono si riapre dopo la risposta di Alex
- Correzioni frase per frase con spiegazione in italiano, punteggio 0-100 e consigli
- 8 scenari (colloquio, ristorante, dottore, viaggi…) + conversazione libera
- Progressi: grafico con scala 10min / 30min / 1ora / 12ore / 1giorno / Full, navigazione
  avanti/indietro e tooltip al tocco o trascinamento

## Nota sicurezza
La API key e' salvata sul dispositivo e le chiamate partono dall'app: ok per uso personale.
Per distribuire l'app a terzi, passa da un tuo backend che custodisca la chiave.
