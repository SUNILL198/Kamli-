package com.example.data.model

enum class AiBrainMode(
    val label: String,
    val subtitle: String
) {
    AUTO(
        label = "Auto (OpenAI → Gemini)",
        subtitle = "Uses OpenAI primary with instant Gemini fallback"
    ),
    OPENAI_PRIMARY(
        label = "OpenAI GPT",
        subtitle = "Direct OpenAI GPT-4o-mini Assistant"
    ),
    GEMINI_FALLBACK(
        label = "Gemini AI",
        subtitle = "Firebase AI Logic secondary fallback brain"
    ),
    SARVAM_VERNACULAR(
        label = "Sarvam Vernacular",
        subtitle = "Indic multilingual AI for regional languages"
    ),
    OFFLINE_ONLY(
        label = "Offline Mode",
        subtitle = "100% on-device assistant, notes & local TTS"
    )
}

enum class VoiceOutputEngine(
    val label: String,
    val subtitle: String
) {
    AUTO(
        label = "Auto Smart Voice",
        subtitle = "ElevenLabs → Sarvam Bulbul → Device TTS"
    ),
    ELEVENLABS(
        label = "ElevenLabs HD",
        subtitle = "Hyper-realistic studio neural voice"
    ),
    SARVAM_TTS(
        label = "Sarvam Bulbul",
        subtitle = "Natural Indian & vernacular voice synthesis"
    ),
    DEVICE_TTS(
        label = "Device Offline TTS",
        subtitle = "Zero-latency on-device speech engine"
    )
}

enum class VernacularLanguage(
    val displayName: String,
    val nativeName: String,
    val bcp47Code: String,
    val sarvamCode: String
) {
    ENGLISH_IN("English (India)", "English", "en-IN", "en-IN"),
    HINGLISH("Hinglish", "Hindi + English", "hi-IN", "hi-IN"),
    HINDI("Hindi", "हिन्दी", "hi-IN", "hi-IN"),
    MARATHI("Marathi", "मराठी", "mr-IN", "mr-IN"),
    TAMIL("Tamil", "தமிழ்", "ta-IN", "ta-IN"),
    TELUGU("Telugu", "తెలుగు", "te-IN", "te-IN"),
    BENGALI("Bengali", "বাংলা", "bn-IN", "bn-IN"),
    GUJARATI("Gujarati", "ગુજરાતી", "gu-IN", "gu-IN"),
    KANNADA("Kannada", "ಕನ್ನಡ", "kn-IN", "kn-IN"),
    MALAYALAM("Malayalam", "മലയാളം", "ml-IN", "ml-IN"),
    PUNJABI("Punjabi", "ਪੰਜਾਬੀ", "pa-IN", "pa-IN"),
    ODIA("Odia", "ଓଡ଼ିଆ", "or-IN", "od-IN")
}

data class ElevenLabsVoicePreset(
    val voiceId: String,
    val name: String,
    val tone: String
)

object ElevenLabsPresets {
    val all = listOf(
        ElevenLabsVoicePreset("21m00Tcm4TlvDq8ikWAM", "Rachel", "Warm & Clear Companion"),
        ElevenLabsVoicePreset("EXAVITQu4vr4xnSDxMaL", "Bella", "Soft & Expressive"),
        ElevenLabsVoicePreset("9BWtsMINqrJLrRacOk9x", "Aria", "Energetic & Conversational"),
        ElevenLabsVoicePreset("pNInz6obpgDQGcFmaJgB", "Adam", "Deep & Calm")
    )
}

enum class AssistantStage {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING,
    ERROR
}

data class ProviderPortalInfo(
    val id: String,
    val name: String,
    val role: String,
    val description: String,
    val websiteUrl: String,
    val websiteLabel: String,
    val secretKeyName: String?,
    val isConfigured: Boolean,
    val statusText: String
)

data class CustomCommandRule(
    val id: String,
    val trigger: String,
    val reply: String
)

