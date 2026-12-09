package com.example.data.remote

import android.util.Log
import com.example.data.local.ChatMessageEntity
import com.example.data.model.VernacularLanguage
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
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

private const val TAG = "GeminiFallbackClient"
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

class GeminiFallbackClient {

    private fun buildSystemPrompt(language: VernacularLanguage): String =
        "You are Sona AI Assistant — a warm, crisp, intelligent, Alexa/Siri-style voice and text companion. " +
            "Keep spoken answers concise, natural, and conversational (2 to 4 sentences unless asked for detail). " +
            "Respond naturally in ${language.displayName} (${language.nativeName}) while matching the user's tone."

    private fun createModel(
        modelName: String,
        level: ThinkingLevel,
        language: VernacularLanguage
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = content { text(buildSystemPrompt(language)) }
    )

    private val primaryModels = mutableMapOf<VernacularLanguage, GenerativeModel>()
    private val fallbackModels = mutableMapOf<VernacularLanguage, GenerativeModel>()

    private fun primaryFor(language: VernacularLanguage): GenerativeModel =
        primaryModels.getOrPut(language) {
            createModel("gemini-4-hydrogen", ThinkingLevel.LOW, language)
        }

    private fun fallbackFor(language: VernacularLanguage): GenerativeModel =
        fallbackModels.getOrPut(language) {
            createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, language)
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

    private suspend fun <T> runWithModelFailover(
        language: VernacularLanguage,
        block: suspend (GenerativeModel) -> T
    ): T {
        val primary = primaryFor(language)
        val fallback = fallbackFor(language)
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary Gemini model timed out; failing over to Flash-Lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary Gemini model hit transient failure; failing over to Flash-Lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamReply(
        prompt: String,
        history: List<ChatMessageEntity>,
        language: VernacularLanguage,
        onPartialUpdate: (String) -> Unit
    ): String {
        val chatHistory = history.takeLast(10).map { msg ->
            val role = if (msg.role == "user") "user" else "model"
            content(role) { text(msg.text) }
        }
        return runWithModelFailover(language) { model ->
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onPartialUpdate(buffer.toString())
                }
            }
            buffer.toString().trim()
        }
    }
}
