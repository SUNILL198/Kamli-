package com.example.data.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import com.example.BuildConfig
import com.example.data.local.ChatMessageEntity
import com.example.data.local.OfflineNoteEntity
import com.example.data.local.SonaDao
import com.example.data.model.AiBrainMode
import com.example.data.model.ProviderPortalInfo
import com.example.data.model.VernacularLanguage
import com.example.data.offline.OfflineAssistantEngine
import com.example.data.remote.GeminiFallbackClient
import com.example.data.remote.OpenAiChatRequest
import com.example.data.remote.OpenAiMessage
import com.example.data.remote.RemoteServiceFactory
import com.example.data.remote.SarvamChatMessage
import com.example.data.remote.SarvamChatRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow

private const val TAG = "SonaRepository"

data class AssistantReplyResult(
    val text: String,
    val providerLabel: String,
    val isOffline: Boolean = false
)

class SonaAssistantRepository(
    private val context: Context,
    private val dao: SonaDao
) {
    private val geminiFallbackClient = GeminiFallbackClient()
    private val offlineEngine = OfflineAssistantEngine(dao)

    val messagesFlow: Flow<List<ChatMessageEntity>> = dao.observeMessages()
    val notesFlow: Flow<List<OfflineNoteEntity>> = dao.observeNotes()

    fun isNetworkAvailable(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun hasOpenAiKey(userKey: String = ""): Boolean =
        userKey.isNotBlank() || isConfiguredSecret(BuildConfig.OPENAI_API_KEY, "MY_OPENAI_API_KEY")

    fun hasElevenLabsKey(userKey: String = ""): Boolean =
        userKey.isNotBlank() || isConfiguredSecret(BuildConfig.ELEVENLABS_API_KEY, "MY_ELEVENLABS_API_KEY")

    fun hasSarvamKey(userKey: String = ""): Boolean =
        userKey.isNotBlank() || isConfiguredSecret(BuildConfig.SARVAM_API_KEY, "MY_SARVAM_API_KEY")

    private fun resolveOpenAiKey(userKey: String): String =
        userKey.trim().ifEmpty { BuildConfig.OPENAI_API_KEY.trim() }

    private fun resolveSarvamKey(userKey: String): String =
        userKey.trim().ifEmpty { BuildConfig.SARVAM_API_KEY.trim() }

    private fun isConfiguredSecret(value: String?, placeholder: String): Boolean {
        if (value.isNullOrBlank()) return false
        val trimmed = value.trim()
        return trimmed != placeholder && !trimmed.startsWith("MY_")
    }

    fun getProviderPortals(settings: com.example.data.local.SonaSettings = com.example.data.local.SonaSettings()): List<ProviderPortalInfo> = listOf(
        ProviderPortalInfo(
            id = "openai",
            name = "OpenAI Assistant",
            role = "Primary AI Brain",
            description = "Powers Sona AI's primary GPT-4o-mini conversational voice & text intelligence.",
            websiteUrl = "https://platform.openai.com/api-keys",
            websiteLabel = "OpenAI API Keys",
            secretKeyName = "OPENAI_API_KEY",
            isConfigured = hasOpenAiKey(settings.userOpenAiKey),
            statusText = if (hasOpenAiKey(settings.userOpenAiKey)) "Configured" else "Optional: Paste key below or use Offline / Gemini"
        ),
        ProviderPortalInfo(
            id = "gemini",
            name = "Google Gemini AI",
            role = "Secondary Fallback Brain",
            description = "Seamless automatic fallback when OpenAI is busy, unconfigured, or unreachable — powered via Firebase AI Logic.",
            websiteUrl = "https://aistudio.google.com/",
            websiteLabel = "Google AI Studio",
            secretKeyName = null,
            isConfigured = true,
            statusText = "Active via Firebase AI Logic (No API key needed)"
        ),
        ProviderPortalInfo(
            id = "elevenlabs",
            name = "ElevenLabs Voice AI",
            role = "Hyper-Realistic Voice Output",
            description = "Studio-grade multilingual neural speech synthesis for lifelike Alexa/Siri-style replies.",
            websiteUrl = "https://elevenlabs.io/app/settings/api-keys",
            websiteLabel = "ElevenLabs API Key",
            secretKeyName = "ELEVENLABS_API_KEY",
            isConfigured = hasElevenLabsKey(settings.userElevenLabsKey),
            statusText = if (hasElevenLabsKey(settings.userElevenLabsKey)) "Configured" else "Optional: Paste key below (Female Device TTS active)"
        ),
        ProviderPortalInfo(
            id = "sarvam",
            name = "Sarvam AI",
            role = "Vernacular India AI & Voice",
            description = "Native Indian language AI & Bulbul TTS across Hindi, Hinglish, Marathi, Tamil, Telugu, Bengali & more.",
            websiteUrl = "https://dashboard.sarvam.ai/",
            websiteLabel = "Sarvam AI Portal",
            secretKeyName = "SARVAM_API_KEY",
            isConfigured = hasSarvamKey(settings.userSarvamKey),
            statusText = if (hasSarvamKey(settings.userSarvamKey)) "Configured" else "Optional: Paste key below for Sarvam Indic AI"
        )
    )

    suspend fun insertUserMessage(text: String, language: VernacularLanguage): Long {
        return dao.insertMessage(
            ChatMessageEntity(
                role = "user",
                text = text,
                providerUsed = "Voice/Text",
                languageCode = language.bcp47Code
            )
        )
    }

    suspend fun insertAssistantPlaceholder(providerLabel: String, language: VernacularLanguage): Long {
        return dao.insertMessage(
            ChatMessageEntity(
                role = "assistant",
                text = "",
                providerUsed = providerLabel,
                languageCode = language.bcp47Code
            )
        )
    }

    suspend fun updateAssistantMessage(id: Long, text: String, providerLabel: String) {
        dao.updateMessage(id, text, providerLabel)
    }

    suspend fun clearConversation() {
        dao.clearMessages()
    }

    suspend fun deleteNote(id: Long) {
        dao.deleteNoteById(id)
    }

    suspend fun generateAssistantReply(
        userText: String,
        settings: com.example.data.local.SonaSettings,
        onPartialStream: (partialText: String, providerLabel: String) -> Unit
    ): AssistantReplyResult {
        val brainMode = settings.brainMode
        val language = settings.language
        val online = isNetworkAvailable()

        // 0. Check Custom User-Trained Q&A Rules first (works both online & offline)
        val lower = userText.trim().lowercase()
        val customMatch = settings.customRules.firstOrNull { rule ->
            val t = rule.trigger.trim().lowercase()
            t.isNotEmpty() && (lower == t || lower.contains(t))
        }
        if (customMatch != null) {
            onPartialStream(customMatch.reply, "Custom Rule")
            return AssistantReplyResult(text = customMatch.reply, providerLabel = "Custom Rule", isOffline = true)
        }

        // Offline Mode route (manual toggle or no internet)
        if (brainMode == AiBrainMode.OFFLINE_ONLY || !online) {
            val offlineText = offlineEngine.respondOffline(userText, language, settings.customRules)
            val label = if (!online && brainMode != AiBrainMode.OFFLINE_ONLY) {
                "Offline Auto-Fallback"
            } else {
                "Offline Mode"
            }
            onPartialStream(offlineText, label)
            return AssistantReplyResult(text = offlineText, providerLabel = label, isOffline = true)
        }

        val recentHistory = dao.getRecentMessages(12).reversed()
            .filter { it.text.isNotBlank() }

        return when (brainMode) {
            AiBrainMode.OPENAI_PRIMARY -> {
                if (!hasOpenAiKey(settings.userOpenAiKey)) {
                    val offlineText = offlineEngine.respondOffline(userText, language, settings.customRules)
                    onPartialStream(offlineText, "Offline Fallback")
                    return AssistantReplyResult(offlineText, "Offline Fallback", isOffline = true)
                }
                val reply = callOpenAi(userText, recentHistory, language, resolveOpenAiKey(settings.userOpenAiKey))
                onPartialStream(reply, "OpenAI GPT")
                AssistantReplyResult(reply, "OpenAI GPT")
            }

            AiBrainMode.GEMINI_FALLBACK -> {
                val reply = geminiFallbackClient.streamReply(userText, recentHistory, language) { partial ->
                    onPartialStream(partial, "Gemini AI")
                }
                if (reply.isBlank()) throw IllegalStateException("Gemini returned an empty response.")
                AssistantReplyResult(reply, "Gemini AI")
            }

            AiBrainMode.SARVAM_VERNACULAR -> {
                if (hasSarvamKey(settings.userSarvamKey)) {
                    try {
                        val reply = callSarvam(userText, recentHistory, language, resolveSarvamKey(settings.userSarvamKey))
                        onPartialStream(reply, "Sarvam Vernacular")
                        return AssistantReplyResult(reply, "Sarvam Vernacular")
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w(TAG, "Sarvam call failed; falling back to Gemini", e)
                    }
                }
                val fallbackReply = geminiFallbackClient.streamReply(userText, recentHistory, language) { partial ->
                    onPartialStream(partial, "Gemini Fallback")
                }
                if (fallbackReply.isBlank()) throw IllegalStateException("Assistant returned an empty response.")
                AssistantReplyResult(fallbackReply, "Gemini Fallback")
            }

            AiBrainMode.AUTO -> {
                val isRegionalIndic = language != VernacularLanguage.ENGLISH_IN &&
                    language != VernacularLanguage.HINGLISH
                if (isRegionalIndic && hasSarvamKey(settings.userSarvamKey)) {
                    try {
                        val sarvamReply = callSarvam(userText, recentHistory, language, resolveSarvamKey(settings.userSarvamKey))
                        if (sarvamReply.isNotBlank()) {
                            onPartialStream(sarvamReply, "Sarvam Vernacular")
                            return AssistantReplyResult(sarvamReply, "Sarvam Vernacular")
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w(TAG, "Sarvam failed in Auto mode; trying OpenAI/Gemini", e)
                    }
                }

                if (hasOpenAiKey(settings.userOpenAiKey)) {
                    try {
                        val openAiReply = callOpenAi(userText, recentHistory, language, resolveOpenAiKey(settings.userOpenAiKey))
                        if (openAiReply.isNotBlank()) {
                            onPartialStream(openAiReply, "OpenAI GPT")
                            return AssistantReplyResult(openAiReply, "OpenAI GPT")
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w(TAG, "OpenAI primary failed; failing over to Gemini secondary fallback", e)
                    }
                }

                // Secondary fallback: Gemini via Firebase AI Logic (with offline fallback if unreachable)
                try {
                    val geminiLabel = if (hasOpenAiKey(settings.userOpenAiKey)) "Gemini Fallback" else "Gemini AI"
                    val geminiReply = geminiFallbackClient.streamReply(userText, recentHistory, language) { partial ->
                        onPartialStream(partial, geminiLabel)
                    }
                    if (geminiReply.isNotBlank()) {
                        return AssistantReplyResult(geminiReply, geminiLabel)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Gemini fallback failed; using Offline Assistant", e)
                }

                val offlineText = offlineEngine.respondOffline(userText, language, settings.customRules)
                onPartialStream(offlineText, "Offline Fallback")
                AssistantReplyResult(offlineText, "Offline Fallback", isOffline = true)
            }

            AiBrainMode.OFFLINE_ONLY -> {
                val offlineText = offlineEngine.respondOffline(userText, language, settings.customRules)
                onPartialStream(offlineText, "Offline Mode")
                AssistantReplyResult(offlineText, "Offline Mode", isOffline = true)
            }
        }
    }

    private suspend fun callOpenAi(
        userText: String,
        history: List<ChatMessageEntity>,
        language: VernacularLanguage,
        apiKey: String
    ): String {
        val systemMsg = OpenAiMessage(
            role = "system",
            content = "You are Sona AI Assistant (King Queen edition), a warm, friendly, natural female voice and text companion. " +
                "Keep replies clear and natural for voice playback (2-4 sentences unless the user asks for deep detail). " +
                "Respond in ${language.displayName} (${language.nativeName})."
        )
        val messages = buildList {
            add(systemMsg)
            history.takeLast(8).forEach {
                add(OpenAiMessage(role = if (it.role == "user") "user" else "assistant", content = it.text))
            }
            if (history.lastOrNull()?.text != userText) {
                add(OpenAiMessage(role = "user", content = userText))
            }
        }
        val response = RemoteServiceFactory.openAiService.createChatCompletion(
            authorization = "Bearer $apiKey",
            request = OpenAiChatRequest(messages = messages)
        )
        return response.choices.firstOrNull()?.message?.content?.trim()
            ?: throw IllegalStateException("OpenAI returned no message choices.")
    }

    private suspend fun callSarvam(
        userText: String,
        history: List<ChatMessageEntity>,
        language: VernacularLanguage,
        apiKey: String
    ): String {
        val systemMsg = SarvamChatMessage(
            role = "system",
            content = "You are Sona AI Assistant, an Indian vernacular voice and text assistant. " +
                "Respond naturally in ${language.displayName} (${language.nativeName}) with warm, concise phrasing suited for voice output."
        )
        val messages = buildList {
            add(systemMsg)
            history.takeLast(6).forEach {
                add(SarvamChatMessage(role = if (it.role == "user") "user" else "assistant", content = it.text))
            }
            if (history.lastOrNull()?.text != userText) {
                add(SarvamChatMessage(role = "user", content = userText))
            }
        }
        val response = RemoteServiceFactory.sarvamService.chatCompletion(
            apiKey = apiKey,
            request = SarvamChatRequest(messages = messages)
        )
        return response.choices.firstOrNull()?.message?.content?.trim()
            ?: throw IllegalStateException("Sarvam AI returned no message choices.")
    }
}
