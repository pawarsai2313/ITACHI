package com.example.data

import android.content.Context

class SettingsRepository(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    fun load(): ItachiSettings = ItachiSettings(
        autoSpeak = prefs.getBoolean(KEY_AUTO_SPEAK, true),
        autoSendVoice = prefs.getBoolean(KEY_AUTO_SEND_VOICE, true),
        language = SpeechLanguage.fromCode(prefs.getString(KEY_LANGUAGE, null)),
        persona = AssistantPersona.fromId(prefs.getString(KEY_PERSONA, null))
    )

    fun save(settings: ItachiSettings) {
        prefs.edit()
            .putBoolean(KEY_AUTO_SPEAK, settings.autoSpeak)
            .putBoolean(KEY_AUTO_SEND_VOICE, settings.autoSendVoice)
            .putString(KEY_LANGUAGE, settings.language.code)
            .putString(KEY_PERSONA, settings.persona.id)
            .apply()
    }

    private companion object {
        const val PREFS_NAME = "itachi_ai_settings"
        const val KEY_AUTO_SPEAK = "auto_speak"
        const val KEY_AUTO_SEND_VOICE = "auto_send_voice"
        const val KEY_LANGUAGE = "speech_language"
        const val KEY_PERSONA = "assistant_persona"
    }
}
