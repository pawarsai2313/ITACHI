package com.example.speech

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.data.SpeechLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

private const val TAG = "SpeechManager"

class SpeechManager(context: Context) : TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = TextToSpeech(context.applicationContext, this)
    private var activeLanguage: SpeechLanguage = SpeechLanguage.ENGLISH_IN

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _speakingMessageId = MutableStateFlow<String?>(null)
    val speakingMessageId: StateFlow<String?> = _speakingMessageId.asStateFlow()

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _speakingMessageId.value = utteranceId
                }

                override fun onDone(utteranceId: String?) {
                    if (_speakingMessageId.value == utteranceId) {
                        _speakingMessageId.value = null
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    if (_speakingMessageId.value == utteranceId) {
                        _speakingMessageId.value = null
                    }
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    Log.w(TAG, "TTS utterance error code=$errorCode id=$utteranceId")
                    if (_speakingMessageId.value == utteranceId) {
                        _speakingMessageId.value = null
                    }
                }
            })
            applyLanguage(activeLanguage)
            _isReady.value = true
        } else {
            Log.w(TAG, "TextToSpeech initialization failed with status=$status")
            _isReady.value = false
        }
    }

    fun setLanguage(language: SpeechLanguage) {
        activeLanguage = language
        if (_isReady.value) {
            applyLanguage(language)
        }
    }

    private fun applyLanguage(language: SpeechLanguage) {
        val engine = tts ?: return
        val locale = Locale.forLanguageTag(language.code)
        val result = engine.setLanguage(locale)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            Log.w(TAG, "Locale ${language.code} unavailable (code=$result), falling back to en-IN/US")
            val fallbackResult = engine.setLanguage(Locale.forLanguageTag("en-IN"))
            if (fallbackResult == TextToSpeech.LANG_MISSING_DATA || fallbackResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                engine.setLanguage(Locale.US)
            }
        }
    }

    fun speak(messageId: String, rawText: String): Boolean {
        val engine = tts ?: return false
        if (!_isReady.value) return false
        val cleaned = sanitizeForSpeech(rawText)
        if (cleaned.isBlank()) return false

        applyLanguage(activeLanguage)
        _speakingMessageId.value = messageId
        val result = engine.speak(cleaned, TextToSpeech.QUEUE_FLUSH, null, messageId)
        if (result != TextToSpeech.SUCCESS) {
            _speakingMessageId.value = null
            return false
        }
        return true
    }

    fun stop() {
        tts?.stop()
        _speakingMessageId.value = null
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        _isReady.value = false
        _speakingMessageId.value = null
    }

    private fun sanitizeForSpeech(text: String): String {
        return text
            .replace(Regex("```[\\s\\S]*?```"), " code block omitted. ")
            .replace(Regex("`([^`]*)`"), "$1")
            .replace(Regex("\\*\\*([^*]+)\\*\\*"), "$1")
            .replace(Regex("\\*([^*]+)\\*"), "$1")
            .replace(Regex("^#{1,6}\\s+", RegexOption.MULTILINE), "")
            .replace(Regex("^[•\\-*]\\s+", RegexOption.MULTILINE), "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
