package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.AssistantPersona
import com.example.data.ChatMessage
import com.example.data.ChatUiState
import com.example.data.ConnectionStatus
import com.example.data.GeminiChatRepository
import com.example.data.MessageRole
import com.example.data.SettingsRepository
import com.example.data.SpeechLanguage
import com.example.speech.SpeechManager
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "ChatViewModel"

class ChatViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsRepository = SettingsRepository(application)
    private val chatRepository = GeminiChatRepository()
    private val speechManager = SpeechManager(application)

    private val conversationHistory = mutableListOf<Content>()
    private var generationJob: Job? = null

    private val _uiState = MutableStateFlow(
        ChatUiState(settings = settingsRepository.load())
    )
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    private val _events = MutableStateFlow<String?>(null)
    val events: StateFlow<String?> = _events.asStateFlow()

    init {
        speechManager.setLanguage(_uiState.value.settings.language)

        viewModelScope.launch {
            speechManager.isReady.collect { ready ->
                _uiState.update { it.copy(isTtsReady = ready) }
            }
        }

        viewModelScope.launch {
            speechManager.speakingMessageId.collect { speakingId ->
                _uiState.update { state ->
                    val nextStatus = when {
                        state.isGenerating -> ConnectionStatus.THINKING
                        speakingId != null -> ConnectionStatus.SPEAKING
                        state.status == ConnectionStatus.SPEAKING -> ConnectionStatus.ONLINE
                        else -> state.status
                    }
                    state.copy(
                        speakingMessageId = speakingId,
                        status = nextStatus
                    )
                }
            }
        }
    }

    fun onInputChanged(text: String) {
        _uiState.update { it.copy(inputText = text) }
    }

    fun sendPrompt(rawPrompt: String = _uiState.value.inputText) {
        val prompt = rawPrompt.trim()
        if (prompt.isEmpty() || _uiState.value.isGenerating) return

        speechManager.stop()

        val userMsg = ChatMessage(role = MessageRole.USER, text = prompt)
        val assistantPlaceholder = ChatMessage(
            role = MessageRole.ASSISTANT,
            text = "",
            isStreaming = true
        )

        val historySnapshot = conversationHistory.toList()
        val persona = _uiState.value.settings.persona

        _uiState.update { state ->
            state.copy(
                messages = state.messages + userMsg + assistantPlaceholder,
                inputText = "",
                status = ConnectionStatus.THINKING,
                isGenerating = true
            )
        }

        generationJob = viewModelScope.launch {
            try {
                val reply = chatRepository.streamReply(
                    history = historySnapshot,
                    prompt = prompt,
                    persona = persona
                ) { accumulatedText, modelName ->
                    _uiState.update { state ->
                        state.copy(
                            activeModelLabel = modelName,
                            messages = state.messages.map { msg ->
                                if (msg.id == assistantPlaceholder.id) {
                                    msg.copy(text = accumulatedText, isStreaming = true)
                                } else msg
                            }
                        )
                    }
                }

                if (reply.text.isBlank()) {
                    replaceWithError(
                        placeholderId = assistantPlaceholder.id,
                        errorText = getApplication<Application>().getString(R.string.error_empty_response),
                        retryPrompt = prompt
                    )
                    return@launch
                }

                conversationHistory.add(content("user") { text(prompt) })
                conversationHistory.add(content("model") { text(reply.text) })

                _uiState.update { state ->
                    state.copy(
                        status = ConnectionStatus.ONLINE,
                        isGenerating = false,
                        activeModelLabel = reply.modelUsed,
                        messages = state.messages.map { msg ->
                            if (msg.id == assistantPlaceholder.id) {
                                msg.copy(text = reply.text, isStreaming = false)
                            } else msg
                        }
                    )
                }

                if (_uiState.value.settings.autoSpeak) {
                    speechManager.speak(assistantPlaceholder.id, reply.text)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini chat request timed out", e)
                replaceWithError(
                    placeholderId = assistantPlaceholder.id,
                    errorText = getApplication<Application>().getString(R.string.error_timeout),
                    retryPrompt = prompt
                )
            } catch (e: CancellationException) {
                _uiState.update { state ->
                    val cleaned = state.messages.mapNotNull { msg ->
                        if (msg.id != assistantPlaceholder.id) msg
                        else if (msg.text.isNotBlank()) msg.copy(isStreaming = false)
                        else null
                    }
                    state.copy(
                        messages = cleaned,
                        isGenerating = false,
                        status = if (cleaned.isNotEmpty()) ConnectionStatus.ONLINE else ConnectionStatus.READY
                    )
                }
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini chat request failed", e)
                replaceWithError(
                    placeholderId = assistantPlaceholder.id,
                    errorText = e.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "Gemini request failed. Please try again.",
                    retryPrompt = prompt
                )
            }
        }
    }

    private fun replaceWithError(
        placeholderId: String,
        errorText: String,
        retryPrompt: String
    ) {
        _uiState.update { state ->
            state.copy(
                status = ConnectionStatus.ERROR,
                isGenerating = false,
                messages = state.messages.map { msg ->
                    if (msg.id == placeholderId) {
                        ChatMessage(
                            id = msg.id,
                            role = MessageRole.ERROR,
                            text = errorText,
                            isStreaming = false,
                            retryPrompt = retryPrompt
                        )
                    } else msg
                }
            )
        }
    }

    fun stopGeneration() {
        generationJob?.cancel()
        generationJob = null
    }

    fun retryPrompt(errorMessageId: String, prompt: String) {
        _uiState.update { state ->
            state.copy(messages = state.messages.filterNot { it.id == errorMessageId })
        }
        sendPrompt(prompt)
    }

    fun onVoiceResult(spokenText: String) {
        if (spokenText.isBlank()) return
        if (_uiState.value.settings.autoSendVoice) {
            sendPrompt(spokenText)
        } else {
            _uiState.update { it.copy(inputText = spokenText) }
        }
    }

    fun toggleSpeakMessage(message: ChatMessage) {
        if (_uiState.value.speakingMessageId == message.id) {
            speechManager.stop()
        } else {
            val started = speechManager.speak(message.id, message.text)
            if (!started) {
                _events.value = getApplication<Application>().getString(R.string.msg_tts_unavailable)
            }
        }
    }

    fun toggleAutoSpeak() {
        val next = _uiState.value.settings.copy(autoSpeak = !_uiState.value.settings.autoSpeak)
        if (!next.autoSpeak) {
            speechManager.stop()
        }
        saveSettings(next)
    }

    fun setAutoSendVoice(enabled: Boolean) {
        saveSettings(_uiState.value.settings.copy(autoSendVoice = enabled))
    }

    fun setSpeechLanguage(language: SpeechLanguage) {
        speechManager.setLanguage(language)
        saveSettings(_uiState.value.settings.copy(language = language))
    }

    fun setPersona(persona: AssistantPersona) {
        saveSettings(_uiState.value.settings.copy(persona = persona))
    }

    fun setSettingsOpen(open: Boolean) {
        _uiState.update { it.copy(isSettingsOpen = open) }
    }

    fun clearConversation() {
        generationJob?.cancel()
        speechManager.stop()
        conversationHistory.clear()
        _uiState.update {
            it.copy(
                messages = emptyList(),
                isGenerating = false,
                status = ConnectionStatus.READY,
                isSettingsOpen = false
            )
        }
        _events.value = getApplication<Application>().getString(R.string.msg_chat_cleared)
    }

    fun postMessage(message: String) {
        _events.value = message
    }

    fun consumeEvent() {
        _events.value = null
    }

    private fun saveSettings(updated: com.example.data.ItachiSettings) {
        settingsRepository.save(updated)
        _uiState.update { it.copy(settings = updated) }
    }

    override fun onCleared() {
        generationJob?.cancel()
        speechManager.shutdown()
        super.onCleared()
    }
}
