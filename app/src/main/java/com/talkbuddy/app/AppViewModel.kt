package com.talkbuddy.app

import android.app.Application
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val store = Store(app)
    private val main = Handler(Looper.getMainLooper())
    private var nextId = 1L

    var settings by mutableStateOf(store.loadSettings()); private set
    val scores = mutableStateListOf<ScoreEntry>().apply { addAll(store.loadScores()) }
    var correctionCount by mutableIntStateOf(store.corrections); private set
    var sessionCount by mutableIntStateOf(store.sessions); private set

    val messages = mutableStateListOf<ChatMsg>()
    var topic by mutableStateOf(FREE_TALK); private set
    var inChat by mutableStateOf(false); private set
    var loading by mutableStateOf(false); private set
    var error by mutableStateOf<String?>(null)
    var listening by mutableStateOf(false); private set
    var partial by mutableStateOf(""); private set
    var micLevel by mutableFloatStateOf(0f); private set
    var speaking by mutableStateOf(false); private set

    private val speaker = Speaker(app,
        onSpeaking = { speaking = it },
        onFinished = { main.post { afterSpeech() } })

    private val speech = SpeechInput(app,
        onPartial = { partial = it },
        onFinal = { t -> partial = ""; if (t.isNotBlank()) send(t) },
        onFail = { code ->
            partial = ""
            error = when (code) {
                6, 7 -> "Non ti ho sentito, riprova."
                9 -> "Permesso microfono mancante."
                else -> "Errore riconoscimento vocale ($code)."
            }
        },
        onRms = { micLevel = ((it + 2f) / 12f).coerceIn(0f, 1f) },
        onState = { listening = it })

    fun updateSettings(s: AppSettings) { settings = s; store.saveSettings(s) }

    fun startSession(t: Topic) {
        messages.clear(); topic = t; error = null; inChat = true
        sessionCount += 1; store.sessions = sessionCount
        request()
    }

    fun endSession() {
        speaker.stop(); speech.cancel(); inChat = false; loading = false; partial = ""
    }

    fun send(text: String) {
        val t = text.trim()
        if (t.isEmpty() || loading) return
        speaker.stop(); speech.cancel()
        messages.add(ChatMsg(nextId++, true, t))
        request()
    }

    fun retry() { if (!loading) request() }

    fun toggleMic() {
        if (listening) { speech.finish(); return }
        startMic()
    }

    private fun startMic() {
        if (!speech.available()) { error = "Riconoscimento vocale non disponibile su questo dispositivo."; return }
        speaker.stop(); partial = ""; error = null
        speech.start()
    }

    fun replay(m: ChatMsg) { speech.cancel(); speaker.speak(m.text, settings.speed) }

    private fun afterSpeech() {
        if (settings.handsFree && inChat && !loading && !listening) startMic()
    }

    private fun request() {
        val s = settings
        val gem = s.provider == "gemini"
        val key = if (gem) s.geminiKey else s.apiKey
        if (key.isBlank()) { error = "Inserisci la API key nelle Impostazioni."; return }
        loading = true; error = null
        val recent = messages.takeLast(24)
        val turns = (if (recent.firstOrNull()?.fromUser == true) emptyList() else listOf(Turn("user", ClaudeClient.START_MARKER))) +
            recent.map { Turn(if (it.fromUser) "user" else "assistant", it.raw) }
        val system = ClaudeClient.systemPrompt(s.level, topic, s.explainInItalian)

        viewModelScope.launch {
            try {
                val r = withRetry {
                    if (gem) ClaudeClient.chatGemini(key, s.geminiModel, system, turns)
                    else ClaudeClient.chat(key, s.model, system, turns)
                }
                val idx = messages.indexOfLast { it.fromUser }
                if (idx >= 0 && r.score != null) {
                    messages[idx] = messages[idx].copy(score = r.score, corrections = r.corrections, tip = r.tip)
                    scores.add(ScoreEntry(System.currentTimeMillis(), r.score))
                    if (scores.size > 5000) scores.removeAt(0)
                    store.saveScores(scores)
                    correctionCount += r.corrections.size; store.corrections = correctionCount
                }
                messages.add(ChatMsg(nextId++, false, r.reply, raw = r.raw))
                if (inChat) speaker.speak(r.reply, s.speed)
            } catch (e: Exception) {
                error = e.message ?: "Errore di rete"
            } finally {
                loading = false
            }
        }
    }

    override fun onCleared() { speech.cancel(); speaker.shutdown() }
}
