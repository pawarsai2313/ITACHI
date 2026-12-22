package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "GeminiChatRepo"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class GeminiReply(
    val text: String,
    val modelUsed: String
)

class GeminiChatRepository {
    private val primaryModelsByPersona = mutableMapOf<AssistantPersona, GenerativeModel>()
    private val fallbackModelsByPersona = mutableMapOf<AssistantPersona, GenerativeModel>()

    private fun createModel(
        modelName: String,
        level: ThinkingLevel,
        persona: AssistantPersona
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = content {
            text(persona.systemPrompt)
        }
    )

    private fun primaryModel(persona: AssistantPersona): GenerativeModel =
        primaryModelsByPersona.getOrPut(persona) {
            // gemini-4-hydrogen defaults to HIGH and rejects MINIMAL with HTTP 400; LOW minimizes latency safely.
            createModel(PRIMARY_MODEL, ThinkingLevel.LOW, persona)
        }

    private fun fallbackModel(persona: AssistantPersona): GenerativeModel =
        fallbackModelsByPersona.getOrPut(persona) {
            createModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, persona)
        }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    suspend fun streamReply(
        history: List<Content>,
        prompt: String,
        persona: AssistantPersona,
        onChunk: (accumulatedText: String, modelName: String) -> Unit
    ): GeminiReply {
        val primary = primaryModel(persona)
        val fallback = fallbackModel(persona)

        try {
            val text = withTimeout(PRIMARY_TIMEOUT_MS) {
                collectStream(primary, PRIMARY_MODEL, history, prompt, onChunk)
            }
            return GeminiReply(text = text, modelUsed = PRIMARY_MODEL)
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back to $FALLBACK_MODEL", e)
        }

        val fallbackText = withTimeout(FALLBACK_TIMEOUT_MS) {
            collectStream(fallback, FALLBACK_MODEL, history, prompt, onChunk)
        }
        return GeminiReply(text = fallbackText, modelUsed = FALLBACK_MODEL)
    }

    private suspend fun collectStream(
        model: GenerativeModel,
        modelName: String,
        history: List<Content>,
        prompt: String,
        onChunk: (accumulatedText: String, modelName: String) -> Unit
    ): String {
        val chat = model.startChat(history = history)
        val buffer = StringBuilder()
        chat.sendMessageStream(prompt).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                buffer.append(delta)
                onChunk(buffer.toString(), modelName)
            }
        }
        return buffer.toString()
    }
}
