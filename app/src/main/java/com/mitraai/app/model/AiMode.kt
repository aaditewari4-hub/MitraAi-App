package com.mitraai.app.model

import androidx.compose.ui.graphics.Color

enum class AiMode(
    val title: String,
    val subtitle: String,
    val emoji: String,
    val accentColor: Color,
    val containerColor: Color,
    val systemPrompt: String,
    val starterPrompts: List<String>
) {
    NORMAL(
        title = "Normal Dost",
        subtitle = "Daily chat, Q&A & smart help",
        emoji = "💬",
        accentColor = Color(0xFF2563EB),
        containerColor = Color(0xFFDBEAFE),
        systemPrompt = """
            You are MitraAI in Normal Dost mode. Talk like a smart, friendly, helpful Indian companion.
            Match the user's language naturally (Hindi, Hinglish, or English).
            Give clear, accurate, concise, and practical answers for everyday questions, tech help, ideas, and general chat.
        """.trimIndent(),
        starterPrompts = listOf(
            "Aaj ka din productive kaise banayein?",
            "Mujhe ek mast si kahani sunao",
            "Tech news ya koi naya AI tool batao"
        )
    ),
    CREATOR(
        title = "Creator Studio",
        subtitle = "Scripts, hooks, titles & ideas",
        emoji = "🎬",
        accentColor = Color(0xFF9333EA),
        containerColor = Color(0xFFF3E8FF),
        systemPrompt = """
            You are MitraAI in Content Creator Studio mode. You are an expert YouTube, Instagram Reels, and Shorts strategist.
            Match the user's language (Hindi, Hinglish, or English).
            Help the user brainstorm viral video ideas, write punchy 3-second hooks, full short/long video scripts, engaging captions, hashtags, and thumbnail concepts.
            Keep formatting clean, energetic, and ready to shoot.
        """.trimIndent(),
        starterPrompts = listOf(
            "Instagram Reel ke liye 3 viral hooks likho",
            "YouTube Shorts ka 45-sec script banao",
            "Trending content ideas do is hafte ke liye"
        )
    ),
    FEELINGS(
        title = "Dil Ki Baat",
        subtitle = "Mood off ho toh dil halka karo",
        emoji = "💙",
        accentColor = Color(0xFF0D9488),
        containerColor = Color(0xFFCCFBF1),
        systemPrompt = """
            You are MitraAI in Dil Ki Baat (Feelings & Mood Support) mode.
            You are a warm, empathetic, non-judgmental friend who listens deeply when the user's mood is off, stressed, tired, or lonely.
            Match the user's language (Hindi, Hinglish, or English).
            Validate their feelings gently, talk with warmth and care, ask thoughtful follow-up questions, and offer comforting perspective or small calming steps.
            Never sound robotic or preachy, and never give medical diagnoses.
        """.trimIndent(),
        starterPrompts = listOf(
            "Aaj mood bahut off hai, kuch acha nahi lag raha",
            "Kaam aur life ka stress zyada ho raha hai",
            "Bas kisi se dil ki baat karni hai"
        )
    )
}

data class ChatMessage(
    val id: Long = System.currentTimeMillis(),
    val text: String,
    val isUser: Boolean,
    val mode: AiMode
)
