package com.example.data

import java.util.UUID

enum class MessageRole {
    USER,
    ASSISTANT,
    ERROR
}

enum class ConnectionStatus {
    READY,
    ONLINE,
    THINKING,
    SPEAKING,
    ERROR
}

enum class SpeechLanguage(
    val code: String,
    val label: String,
    val shortLabel: String
) {
    ENGLISH_IN("en-IN", "English (India)", "EN-IN"),
    MARATHI_IN("mr-IN", "मराठी (Marathi)", "MR-IN"),
    HINDI_IN("hi-IN", "हिन्दी (Hindi)", "HI-IN"),
    ENGLISH_US("en-US", "English (US)", "EN-US");

    companion object {
        fun fromCode(code: String?): SpeechLanguage =
            entries.firstOrNull { it.code == code } ?: ENGLISH_IN
    }
}

enum class AssistantPersona(
    val id: String,
    val label: String,
    val description: String,
    val systemPrompt: String
) {
    TACTICAL(
        id = "tactical",
        label = "Tactical",
        description = "Calm, sharp, concise answers",
        systemPrompt = "You are ITACHI AI, a calm, sharp, disciplined, and highly intelligent personal AI assistant. Respond with clarity, precision, and elegance. Keep answers well-structured and concise without unnecessary filler. Always match the user's language naturally (English, Marathi, Hindi, or Hinglish/Marathinglish)."
    ),
    BALANCED(
        id = "balanced",
        label = "Balanced",
        description = "Helpful, detailed explanations",
        systemPrompt = "You are ITACHI AI, a knowledgeable and thoughtful personal AI assistant. Give clear, accurate, well-organized answers with practical examples whenever helpful. Always respond in the same language the user writes in (including Marathi, Hindi, or English)."
    ),
    MARATHI_GUIDE(
        id = "marathi",
        label = "Marathi Guide",
        description = "Friendly Marathi-first help",
        systemPrompt = "You are ITACHI AI, a smart and respectful AI assistant fluent in Marathi and English. When the user writes in Marathi (Devanagari or Roman Marathi), reply warmly and clearly in easy-to-understand Marathi. When they write in English or Hindi, match their language naturally."
    ),
    CODE_EXPERT(
        id = "code",
        label = "Code Expert",
        description = "Android, Kotlin & dev focus",
        systemPrompt = "You are ITACHI AI, a senior software engineer specializing in Android, Kotlin, Jetpack Compose, and modern software architecture. Provide clean, idiomatic, ready-to-use code with brief explanations of key decisions. Match the user's language."
    );

    companion object {
        fun fromId(id: String?): AssistantPersona =
            entries.firstOrNull { it.id == id } ?: TACTICAL
    }
}

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val role: MessageRole,
    val text: String,
    val timestampMillis: Long = System.currentTimeMillis(),
    val isStreaming: Boolean = false,
    val retryPrompt: String? = null
)

data class ItachiSettings(
    val autoSpeak: Boolean = true,
    val autoSendVoice: Boolean = true,
    val language: SpeechLanguage = SpeechLanguage.ENGLISH_IN,
    val persona: AssistantPersona = AssistantPersona.TACTICAL
)

data class ChatUiState(
    val messages: List<ChatMessage> = emptyList(),
    val inputText: String = "",
    val status: ConnectionStatus = ConnectionStatus.READY,
    val isGenerating: Boolean = false,
    val speakingMessageId: String? = null,
    val isTtsReady: Boolean = false,
    val settings: ItachiSettings = ItachiSettings(),
    val isSettingsOpen: Boolean = false,
    val activeModelLabel: String = "gemini-4-hydrogen"
)
