package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AiBrainMode
import com.example.data.model.CustomCommandRule
import com.example.data.model.ElevenLabsPresets
import com.example.data.model.VernacularLanguage
import com.example.data.model.VoiceOutputEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "sona_prefs")

data class SonaSettings(
    val brainMode: AiBrainMode = AiBrainMode.AUTO,
    val voiceEngine: VoiceOutputEngine = VoiceOutputEngine.AUTO,
    val language: VernacularLanguage = VernacularLanguage.HINGLISH,
    val handsFreeLoop: Boolean = true,
    val wakePhraseRequired: Boolean = false,
    val backgroundListeningRequested: Boolean = false,
    val elevenLabsVoiceId: String = ElevenLabsPresets.all.first().voiceId,
    val autoSpeakResponses: Boolean = true,
    val customAvatarPath: String = "",
    val customRules: List<CustomCommandRule> = DEFAULT_CUSTOM_RULES,
    val userOpenAiKey: String = "",
    val userGeminiKey: String = "",
    val userSarvamKey: String = "",
    val userElevenLabsKey: String = ""
) {
    companion object {
        val DEFAULT_CUSTOM_RULES = listOf(
            CustomCommandRule(
                id = "default_king",
                trigger = "who is king",
                reply = "Aap mere King hain, aur main aapki Sona AI Queen hoon! 👑💜"
            ),
            CustomCommandRule(
                id = "default_love",
                trigger = "love you sona",
                reply = "Love you too King! Hamesha aapke saath hoon 💜👑"
            )
        )
    }
}

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val BRAIN_MODE = stringPreferencesKey("brain_mode")
        val VOICE_ENGINE = stringPreferencesKey("voice_engine")
        val LANGUAGE = stringPreferencesKey("language")
        val HANDS_FREE_LOOP = booleanPreferencesKey("hands_free_loop")
        val WAKE_PHRASE_REQUIRED = booleanPreferencesKey("wake_phrase_required")
        val BACKGROUND_LISTENING = booleanPreferencesKey("background_listening")
        val ELEVENLABS_VOICE_ID = stringPreferencesKey("elevenlabs_voice_id")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak")
        val CUSTOM_AVATAR_PATH = stringPreferencesKey("custom_avatar_path")
        val CUSTOM_RULES_JSON = stringPreferencesKey("custom_rules_json")
        val USER_OPENAI_KEY = stringPreferencesKey("user_openai_key")
        val USER_GEMINI_KEY = stringPreferencesKey("user_gemini_key")
        val USER_SARVAM_KEY = stringPreferencesKey("user_sarvam_key")
        val USER_ELEVENLABS_KEY = stringPreferencesKey("user_elevenlabs_key")
    }

    val settingsFlow: Flow<SonaSettings> = context.dataStore.data.map { prefs ->
        SonaSettings(
            brainMode = prefs[Keys.BRAIN_MODE]?.let { runCatching { AiBrainMode.valueOf(it) }.getOrNull() }
                ?: AiBrainMode.AUTO,
            voiceEngine = prefs[Keys.VOICE_ENGINE]?.let { runCatching { VoiceOutputEngine.valueOf(it) }.getOrNull() }
                ?: VoiceOutputEngine.AUTO,
            language = prefs[Keys.LANGUAGE]?.let { runCatching { VernacularLanguage.valueOf(it) }.getOrNull() }
                ?: VernacularLanguage.HINGLISH,
            handsFreeLoop = prefs[Keys.HANDS_FREE_LOOP] ?: true,
            wakePhraseRequired = prefs[Keys.WAKE_PHRASE_REQUIRED] ?: false,
            backgroundListeningRequested = prefs[Keys.BACKGROUND_LISTENING] ?: false,
            elevenLabsVoiceId = prefs[Keys.ELEVENLABS_VOICE_ID] ?: ElevenLabsPresets.all.first().voiceId,
            autoSpeakResponses = prefs[Keys.AUTO_SPEAK] ?: true,
            customAvatarPath = prefs[Keys.CUSTOM_AVATAR_PATH].orEmpty(),
            customRules = prefs[Keys.CUSTOM_RULES_JSON]?.let(::decodeRules)
                ?: SonaSettings.DEFAULT_CUSTOM_RULES,
            userOpenAiKey = prefs[Keys.USER_OPENAI_KEY].orEmpty(),
            userGeminiKey = prefs[Keys.USER_GEMINI_KEY].orEmpty(),
            userSarvamKey = prefs[Keys.USER_SARVAM_KEY].orEmpty(),
            userElevenLabsKey = prefs[Keys.USER_ELEVENLABS_KEY].orEmpty()
        )
    }

    suspend fun setBrainMode(mode: AiBrainMode) {
        context.dataStore.edit { it[Keys.BRAIN_MODE] = mode.name }
    }

    suspend fun setVoiceEngine(engine: VoiceOutputEngine) {
        context.dataStore.edit { it[Keys.VOICE_ENGINE] = engine.name }
    }

    suspend fun setLanguage(language: VernacularLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.name }
    }

    suspend fun setHandsFreeLoop(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HANDS_FREE_LOOP] = enabled }
    }

    suspend fun setWakePhraseRequired(enabled: Boolean) {
        context.dataStore.edit { it[Keys.WAKE_PHRASE_REQUIRED] = enabled }
    }

    suspend fun setBackgroundListening(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BACKGROUND_LISTENING] = enabled }
    }

    suspend fun setElevenLabsVoiceId(voiceId: String) {
        context.dataStore.edit { it[Keys.ELEVENLABS_VOICE_ID] = voiceId }
    }

    suspend fun setAutoSpeak(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_SPEAK] = enabled }
    }

    suspend fun setCustomAvatarPath(path: String) {
        context.dataStore.edit { it[Keys.CUSTOM_AVATAR_PATH] = path }
    }

    suspend fun saveCustomRules(rules: List<CustomCommandRule>) {
        context.dataStore.edit { it[Keys.CUSTOM_RULES_JSON] = encodeRules(rules) }
    }

    suspend fun saveApiKeys(
        openAi: String,
        gemini: String,
        sarvam: String,
        elevenLabs: String
    ) {
        context.dataStore.edit {
            it[Keys.USER_OPENAI_KEY] = openAi.trim()
            it[Keys.USER_GEMINI_KEY] = gemini.trim()
            it[Keys.USER_SARVAM_KEY] = sarvam.trim()
            it[Keys.USER_ELEVENLABS_KEY] = elevenLabs.trim()
        }
    }

    private fun encodeRules(rules: List<CustomCommandRule>): String {
        val arr = JSONArray()
        rules.forEach { rule ->
            arr.put(
                JSONObject().apply {
                    put("id", rule.id)
                    put("trigger", rule.trigger)
                    put("reply", rule.reply)
                }
            )
        }
        return arr.toString()
    }

    private fun decodeRules(json: String): List<CustomCommandRule>? {
        return runCatching {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val trigger = obj.optString("trigger").trim()
                    val reply = obj.optString("reply").trim()
                    if (trigger.isNotEmpty() && reply.isNotEmpty()) {
                        add(
                            CustomCommandRule(
                                id = obj.optString("id", i.toString()),
                                trigger = trigger,
                                reply = reply
                            )
                        )
                    }
                }
            }
        }.getOrNull()
    }
}
