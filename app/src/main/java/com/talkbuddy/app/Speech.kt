package com.talkbuddy.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

/** Riconoscimento vocale (inglese) con risultati parziali e livello del microfono. */
class SpeechInput(
    private val ctx: Context,
    private val onPartial: (String) -> Unit,
    private val onFinal: (String) -> Unit,
    private val onFail: (Int) -> Unit,
    private val onRms: (Float) -> Unit,
    private val onState: (Boolean) -> Unit
) {
    private var rec: SpeechRecognizer? = null

    fun available() = SpeechRecognizer.isRecognitionAvailable(ctx)

    fun start() {
        cancel()
        rec = SpeechRecognizer.createSpeechRecognizer(ctx).also { r ->
            r.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(p: Bundle?) { onState(true) }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(v: Float) { onRms(v) }
                override fun onBufferReceived(b: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onError(error: Int) { release(); onFail(error) }
                override fun onResults(b: Bundle?) {
                    val t = b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                    release(); onFinal(t)
                }
                override fun onPartialResults(b: Bundle?) {
                    b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.let(onPartial)
                }
                override fun onEvent(t: Int, b: Bundle?) {}
            })
            val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US")
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            r.startListening(i)
        }
        onState(true)
    }

    /** Termina l'ascolto e consegna il risultato. */
    fun finish() { rec?.stopListening() }

    /** Interrompe senza risultato. */
    fun cancel() { release() }

    private fun release() {
        rec?.destroy(); rec = null
        onState(false); onRms(0f)
    }
}

/** Sintesi vocale (inglese US). */
class Speaker(
    ctx: Context,
    private val onSpeaking: (Boolean) -> Unit,
    private val onFinished: () -> Unit
) {
    private var ready = false
    private lateinit var tts: TextToSpeech

    init {
        tts = TextToSpeech(ctx.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) { ready = true; tts.language = Locale.US }
        }
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) { onSpeaking(true) }
            override fun onDone(id: String?) { onSpeaking(false); onFinished() }
            @Deprecated("deprecated") override fun onError(id: String?) { onSpeaking(false) }
            override fun onStop(id: String?, interrupted: Boolean) { onSpeaking(false) }
        })
    }

    fun speak(text: String, rate: Float) {
        if (!ready) return
        tts.setSpeechRate(rate)
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "tb")
    }

    fun stop() { if (ready) tts.stop() }
    fun shutdown() { tts.stop(); tts.shutdown() }
}
