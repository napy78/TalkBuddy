package com.talkbuddy.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.delay
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class HttpError(val code: Int, msg: String) : IOException(msg)

/** Riprova con pausa crescente su errori temporanei (sovraccarico / rate limit). */
suspend fun <T> withRetry(block: suspend () -> T): T {
    var wait = 2000L
    repeat(3) {
        try { return block() } catch (e: HttpError) {
            if (e.code !in listOf(429, 500, 502, 503, 504)) throw e
        }
        delay(wait); wait *= 2
    }
    return block()
}

data class Turn(val role: String, val content: String)

data class TutorReply(
    val reply: String,
    val score: Int?,
    val corrections: List<Correction>,
    val tip: String?,
    val raw: String
)

object ClaudeClient {
    const val START_MARKER = "[SESSION START - greet me briefly and ask your first question]"

    fun systemPrompt(level: String, topic: Topic, italian: Boolean): String {
        val lang = if (italian) "Italian" else "English"
        return """
You are "Alex", a friendly, patient English conversation tutor inside a voice app. The learner's CEFR level is $level.
Scenario: ${topic.brief}

Rules:
- "reply": 1-3 short, natural, spoken sentences. No markdown, no emoji, no lists. Match vocabulary to level $level. ALWAYS end with a question or prompt that keeps the conversation going.
- Evaluate ONLY the learner's latest message. Ignore punctuation and capitalization (input comes from speech recognition).
- "score": integer 0-100 for grammar, vocabulary and naturalness of the learner's latest message.
- "corrections": up to 3 objects {"original","better","why"}; "why" is one short sentence in $lang. Use [] if the message was fine.
- "tip": one short helpful tip in $lang, or "".
- If the learner's message is the session start marker, greet them, set "score" to null and "corrections" to [].
Respond with ONLY a JSON object, no other text:
{"reply":"...","score":85,"corrections":[{"original":"...","better":"...","why":"..."}],"tip":"..."}
""".trimIndent()
    }

    suspend fun chat(apiKey: String, model: String, system: String, turns: List<Turn>): TutorReply =
        withContext(Dispatchers.IO) {
            val msgs = JSONArray()
            turns.forEach { msgs.put(JSONObject().put("role", it.role).put("content", it.content)) }
            val body = JSONObject()
                .put("model", model).put("max_tokens", 800)
                .put("system", system).put("messages", msgs)

            val conn = (URL("https://api.anthropic.com/v1/messages").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15000
                readTimeout = 60000
                doOutput = true
                setRequestProperty("content-type", "application/json")
                setRequestProperty("x-api-key", apiKey)
                setRequestProperty("anthropic-version", "2023-06-01")
            }
            try {
                conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val text = stream?.bufferedReader()?.use { it.readText() } ?: ""
                if (code !in 200..299) {
                    val msg = try { JSONObject(text).getJSONObject("error").getString("message") } catch (e: Exception) { text.take(200) }
                    throw HttpError(code, "Errore $code: $msg")
                }
                val content = JSONObject(text).getJSONArray("content")
                val sb = StringBuilder()
                for (i in 0 until content.length()) {
                    val b = content.getJSONObject(i)
                    if (b.optString("type") == "text") sb.append(b.getString("text"))
                }
                parse(sb.toString())
            } finally {
                conn.disconnect()
            }
        }

    suspend fun chatGemini(apiKey: String, model: String, system: String, turns: List<Turn>): TutorReply =
        withContext(Dispatchers.IO) {
            val contents = JSONArray()
            turns.forEach {
                contents.put(JSONObject()
                    .put("role", if (it.role == "assistant") "model" else "user")
                    .put("parts", JSONArray().put(JSONObject().put("text", it.content))))
            }
            val body = JSONObject()
                .put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", system))))
                .put("contents", contents)
                .put("generationConfig", JSONObject()
                    .put("responseMimeType", "application/json")
                    .put("maxOutputTokens", 1000)
                    .put("temperature", 0.8))
            val conn = (URL("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent")
                .openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15000
                readTimeout = 60000
                doOutput = true
                setRequestProperty("content-type", "application/json")
                setRequestProperty("x-goog-api-key", apiKey)
            }
            try {
                conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val text = stream?.bufferedReader()?.use { it.readText() } ?: ""
                if (code !in 200..299) {
                    val msg = try { JSONObject(text).getJSONObject("error").getString("message") } catch (e: Exception) { text.take(200) }
                    throw HttpError(code, "Errore $code: $msg")
                }
                val parts = JSONObject(text).getJSONArray("candidates").getJSONObject(0)
                    .getJSONObject("content").getJSONArray("parts")
                val sb = StringBuilder()
                for (i in 0 until parts.length()) sb.append(parts.getJSONObject(i).optString("text"))
                parse(sb.toString())
            } finally {
                conn.disconnect()
            }
        }

    private fun parse(raw: String): TutorReply {
        return try {
            val s = raw.indexOf('{'); val e = raw.lastIndexOf('}')
            val o = JSONObject(raw.substring(s, e + 1))
            val cs = o.optJSONArray("corrections") ?: JSONArray()
            val corrections = List(cs.length()) { i ->
                val c = cs.getJSONObject(i)
                Correction(c.optString("original"), c.optString("better"), c.optString("why"))
            }.filter { it.better.isNotBlank() }
            TutorReply(
                reply = o.getString("reply"),
                score = if (o.isNull("score")) null else o.optInt("score").coerceIn(0, 100),
                corrections = corrections,
                tip = o.optString("tip").takeIf { it.isNotBlank() },
                raw = raw.substring(s, e + 1)
            )
        } catch (ex: Exception) {
            TutorReply(raw.trim(), null, emptyList(), null, raw.trim())
        }
    }
}
