package com.talkbuddy.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class Store(ctx: Context) {
    private val p = ctx.getSharedPreferences("talkbuddy", Context.MODE_PRIVATE)

    fun loadSettings(): AppSettings {
        val d = AppSettings()
        return AppSettings(
            provider = p.getString("provider", d.provider) ?: d.provider,
            geminiKey = p.getString("geminiKey", d.geminiKey) ?: d.geminiKey,
            geminiModel = (p.getString("geminiModel", d.geminiModel) ?: d.geminiModel).let { if (it.startsWith("gemini-2.")) d.geminiModel else it },
            apiKey = p.getString("apiKey", d.apiKey) ?: d.apiKey,
            model = p.getString("model", d.model) ?: d.model,
            level = p.getString("level", d.level) ?: d.level,
            speed = p.getFloat("speed", d.speed),
            handsFree = p.getBoolean("handsFree", d.handsFree),
            explainInItalian = p.getBoolean("explainIt", d.explainInItalian)
        )
    }

    fun saveSettings(s: AppSettings) {
        p.edit()
            .putString("provider", s.provider).putString("geminiKey", s.geminiKey)
            .putString("geminiModel", s.geminiModel).putString("apiKey", s.apiKey).putString("model", s.model).putString("level", s.level)
            .putFloat("speed", s.speed).putBoolean("handsFree", s.handsFree)
            .putBoolean("explainIt", s.explainInItalian).apply()
    }

    fun loadScores(): List<ScoreEntry> = try {
        val arr = JSONArray(p.getString("scores", "[]"))
        List(arr.length()) { i -> arr.getJSONObject(i).let { ScoreEntry(it.getLong("t"), it.getInt("s")) } }
    } catch (e: Exception) { emptyList() }

    fun saveScores(list: List<ScoreEntry>) {
        val arr = JSONArray()
        list.forEach { arr.put(JSONObject().put("t", it.ts).put("s", it.score)) }
        p.edit().putString("scores", arr.toString()).apply()
    }

    var corrections: Int
        get() = p.getInt("corrections", 0)
        set(v) { p.edit().putInt("corrections", v).apply() }

    var sessions: Int
        get() = p.getInt("sessions", 0)
        set(v) { p.edit().putInt("sessions", v).apply() }
}
