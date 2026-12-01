package com.talkbuddy.app

import androidx.compose.ui.graphics.Color

data class Correction(val original: String, val better: String, val why: String)

data class ChatMsg(
    val id: Long,
    val fromUser: Boolean,
    val text: String,
    val raw: String = text,
    val score: Int? = null,
    val corrections: List<Correction> = emptyList(),
    val tip: String? = null
)

data class ScoreEntry(val ts: Long, val score: Int)

data class Topic(
    val emoji: String,
    val title: String,
    val brief: String,
    val c1: Color,
    val c2: Color
)

data class AppSettings(
    val provider: String = "gemini",
    val geminiKey: String = "",
    val geminiModel: String = "gemini-2.5-flash",
    val apiKey: String = "",
    val model: String = "claude-haiku-5-5",
    val level: String = "B1",
    val speed: Float = 0.95f,
    val handsFree: Boolean = true,
    val explainInItalian: Boolean = true
)

val GEMINI_MODELS = listOf(
    "gemini-2.5-flash" to "Flash (consigliato)",
    "gemini-2.5-flash-lite" to "Flash-Lite (piu' leggero)"
)

val LEVELS = listOf("A2", "B1", "B2", "C1")

val MODELS = listOf(
    "claude-haiku-5-5" to "Veloce",
    "claude-sonnet-5-5" to "Bilanciato",
    "claude-opus-5-5" to "Top qualita'"
)

val FREE_TALK = Topic(
    "💬", "Conversazione libera",
    "Free conversation: ask about the learner's day, interests and plans, and follow wherever they lead.",
    Color(0xFF7C5CFF), Color(0xFF22D3EE)
)

val TOPICS = listOf(
    Topic("✈️", "Viaggi", "Travel: trips, airports, hotels, directions and holiday stories.", Color(0xFF0EA5E9), Color(0xFF6366F1)),
    Topic("💼", "Colloquio di lavoro", "Role-play a job interview. You are the interviewer; ask realistic questions one at a time.", Color(0xFFF59E0B), Color(0xFFEF4444)),
    Topic("🍝", "Al ristorante", "Role-play ordering food at a restaurant. You are the waiter.", Color(0xFFEC4899), Color(0xFFF97316)),
    Topic("🎬", "Film e serie", "Movies and TV series: favourites, opinions, recommendations.", Color(0xFF8B5CF6), Color(0xFFEC4899)),
    Topic("🏥", "Dal dottore", "Role-play a visit to the doctor. You are the doctor; learner describes symptoms.", Color(0xFF10B981), Color(0xFF06B6D4)),
    Topic("🛍️", "Shopping", "Role-play shopping for clothes: sizes, prices, returns. You are the shop assistant.", Color(0xFFF43F5E), Color(0xFFA855F7)),
    Topic("💻", "Tecnologia", "Technology: apps, AI, gadgets, social media, the future.", Color(0xFF14B8A6), Color(0xFF3B82F6)),
    Topic("🎵", "Musica e hobby", "Music, hobbies and free time activities.", Color(0xFFEAB308), Color(0xFF22C55E))
)
