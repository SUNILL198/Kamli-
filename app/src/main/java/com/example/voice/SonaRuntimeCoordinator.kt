package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Build
import android.speech.SpeechRecognizer
import android.util.Log
import com.example.data.local.PreferencesRepository
import com.example.data.local.SonaDatabase
import com.example.data.local.SonaSettings
import com.example.data.model.AiBrainMode
import com.example.data.model.AssistantStage
import com.example.data.repository.SonaAssistantRepository
import com.example.device.DeviceActionOutcome
import com.example.device.SonaDeviceActionController
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "SonaCoordinator"

data class SonaLiveStatus(
    val stage: AssistantStage = AssistantStage.IDLE,
    val liveTranscript: String = "",
    val activeProviderLabel: String = "OpenAI → Gemini",
    val activeVoiceLabel: String = "ElevenLabs / TTS",
    val audioAmplitude: Float = 0f,
    val isBackgroundServiceRunning: Boolean = false,
    val isOnline: Boolean = true,
    val errorMessage: String? = null
)

class SonaRuntimeCoordinator private constructor(private val appContext: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val database = SonaDatabase.getInstance(appContext)
    val dao = database.sonaDao()
    val preferences = PreferencesRepository(appContext)
    val repository = SonaAssistantRepository(appContext, dao)
    val deviceActions = SonaDeviceActionController(appContext)
    private val voicePlayer = SonaVoicePlayer(appContext)

    val isTorchOn: StateFlow<Boolean> = deviceActions.isTorchOn

    private val _liveStatus = MutableStateFlow(
        SonaLiveStatus(isOnline = repository.isNetworkAvailable())
    )
    val liveStatus: StateFlow<SonaLiveStatus> = _liveStatus.asStateFlow()

    private var activeTurnJob: Job? = null
    private var currentSettings = SonaSettings()
    private var continuousSessionActive = false

    private val voiceController = SonaVoiceController(
        context = appContext,
        onRmsChanged = { level ->
            _liveStatus.update { it.copy(audioAmplitude = level) }
        },
        onPartialTranscript = { partial ->
            _liveStatus.update { it.copy(liveTranscript = partial) }
        },
        onFinalTranscript = { transcript ->
            handleVoiceTranscript(transcript)
        },
        onListeningError = { code, message ->
            handleVoiceError(code, message)
        },
        onReadyForSpeech = {
            _liveStatus.update {
                it.copy(
                    stage = AssistantStage.LISTENING,
                    errorMessage = null,
                    isOnline = repository.isNetworkAvailable()
                )
            }
        }
    )

    init {
        scope.launch {
            preferences.settingsFlow.collect { settings ->
                currentSettings = settings
                _liveStatus.update { it.copy(isOnline = repository.isNetworkAvailable()) }
            }
        }
    }

    fun startVoiceListening(fromBackground: Boolean = false) {
        continuousSessionActive = true
        voicePlayer.stop()
        val preferOffline = currentSettings.brainMode == AiBrainMode.OFFLINE_ONLY ||
            !repository.isNetworkAvailable()
        _liveStatus.update {
            it.copy(
                stage = AssistantStage.LISTENING,
                liveTranscript = if (fromBackground && currentSettings.wakePhraseRequired) {
                    "Say \"Hey Sona\" followed by your request…"
                } else {
                    ""
                },
                errorMessage = null,
                isOnline = repository.isNetworkAvailable()
            )
        }
        voiceController.startListening(
            languageTag = currentSettings.language.bcp47Code,
            preferOffline = preferOffline
        )
    }

    fun stopAllVoiceActivity() {
        continuousSessionActive = false
        activeTurnJob?.cancel()
        voiceController.stopListening()
        voicePlayer.stop()
        _liveStatus.update {
            it.copy(
                stage = AssistantStage.IDLE,
                audioAmplitude = 0f,
                liveTranscript = ""
            )
        }
    }

    fun stopSpeakingOnly() {
        voicePlayer.stop()
        _liveStatus.update {
            it.copy(
                stage = AssistantStage.IDLE,
                audioAmplitude = 0f
            )
        }
    }

    fun startBackgroundListeningService() {
        val intent = Intent(appContext, SonaVoiceForegroundService::class.java).apply {
            action = SonaVoiceForegroundService.ACTION_START
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            appContext.startForegroundService(intent)
        } else {
            appContext.startService(intent)
        }
        scope.launch { preferences.setBackgroundListening(true) }
    }

    fun stopBackgroundListeningService() {
        val intent = Intent(appContext, SonaVoiceForegroundService::class.java).apply {
            action = SonaVoiceForegroundService.ACTION_STOP
        }
        appContext.startService(intent)
        scope.launch { preferences.setBackgroundListening(false) }
        stopAllVoiceActivity()
    }

    fun markServiceRunning(running: Boolean) {
        _liveStatus.update { it.copy(isBackgroundServiceRunning = running) }
    }

    fun submitTextQuery(rawText: String, speakReply: Boolean = currentSettings.autoSpeakResponses) {
        val clean = rawText.trim()
        if (clean.isEmpty()) return
        continuousSessionActive = false
        processAssistantTurn(clean, speakReply = speakReply)
    }

    fun triggerQuickDeviceAction(actionName: String) {
        val (badge, statusMessage) = when (actionName) {
            "youtube" -> "Quick Launch • YouTube" to deviceActions.openYouTube()
            "whatsapp" -> "Quick Launch • WhatsApp" to deviceActions.openWhatsApp()
            "call" -> "Quick Launch • Phone Call" to deviceActions.openPhoneDialer()
            "instagram" -> "Quick Launch • Instagram" to deviceActions.openInstagram()
            "google" -> "Quick Launch • Google" to deviceActions.openGoogleSearch()
            "camera" -> "Quick Launch • Camera" to deviceActions.openCamera()
            "shayari" -> {
                submitTextQuery("King Queen shayari sunao")
                return
            }
            "torch" -> {
                val (_, msg) = deviceActions.toggleTorch()
                val tag = if (deviceActions.isTorchOn.value) "Torch ON" else "Torch OFF"
                "Device Action • $tag" to msg
            }
            else -> return
        }
        _liveStatus.update {
            it.copy(
                activeProviderLabel = badge,
                liveTranscript = statusMessage,
                errorMessage = null
            )
        }
    }

    fun speakExistingReply(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        activeTurnJob?.cancel()
        activeTurnJob = scope.launch {
            val settings = preferences.settingsFlow.first()
            val online = repository.isNetworkAvailable()
            _liveStatus.update { it.copy(stage = AssistantStage.SPEAKING, errorMessage = null) }
            voicePlayer.speak(
                text = clean,
                preferredEngine = settings.voiceEngine,
                language = settings.language,
                elevenLabsVoiceId = settings.elevenLabsVoiceId,
                isOnline = online && settings.brainMode != AiBrainMode.OFFLINE_ONLY,
                userElevenLabsKey = settings.userElevenLabsKey,
                userSarvamKey = settings.userSarvamKey,
                onVoiceEngineResolved = { engineName ->
                    _liveStatus.update { it.copy(activeVoiceLabel = engineName) }
                },
                onPlaybackStarted = {
                    _liveStatus.update { it.copy(stage = AssistantStage.SPEAKING, audioAmplitude = 0.65f) }
                },
                onPlaybackFinished = {
                    _liveStatus.update { it.copy(stage = AssistantStage.IDLE, audioAmplitude = 0f) }
                }
            )
        }
    }

    private fun handleVoiceTranscript(transcript: String) {
        val settings = currentSettings
        var query = transcript.trim()

        if (_liveStatus.value.isBackgroundServiceRunning && settings.wakePhraseRequired) {
            val lower = query.lowercase()
            val wakeMatch = listOf("hey sona", "hi sona", "ok sona", "okay sona", "sona")
                .firstOrNull { lower.startsWith(it) }
            if (wakeMatch == null) {
                scope.launch {
                    delay(350)
                    if (continuousSessionActive || _liveStatus.value.isBackgroundServiceRunning) {
                        startVoiceListening(fromBackground = true)
                    }
                }
                return
            }
            query = query.substring(wakeMatch.length).trimStart(',', ' ', ':', '-')
            if (query.isEmpty()) {
                query = "Hello Sona"
            }
        }

        _liveStatus.update { it.copy(liveTranscript = query) }
        processAssistantTurn(query, speakReply = true)
    }

    private fun handleVoiceError(code: Int, message: String) {
        val recoverable = code == SpeechRecognizer.ERROR_NO_MATCH ||
            code == SpeechRecognizer.ERROR_SPEECH_TIMEOUT
        if (_liveStatus.value.isBackgroundServiceRunning && recoverable) {
            scope.launch {
                delay(650)
                if (_liveStatus.value.isBackgroundServiceRunning) {
                    startVoiceListening(fromBackground = true)
                }
            }
            return
        }
        continuousSessionActive = false
        _liveStatus.update {
            it.copy(
                stage = if (recoverable) AssistantStage.IDLE else AssistantStage.ERROR,
                errorMessage = if (recoverable) null else message,
                liveTranscript = if (recoverable) message else "",
                audioAmplitude = 0f
            )
        }
    }

    private fun processAssistantTurn(query: String, speakReply: Boolean) {
        activeTurnJob?.cancel()
        activeTurnJob = scope.launch {
            val settings = preferences.settingsFlow.first()
            val shouldSpeak = speakReply && settings.autoSpeakResponses
            val online = repository.isNetworkAvailable()
            _liveStatus.update {
                it.copy(
                    stage = AssistantStage.THINKING,
                    errorMessage = null,
                    isOnline = online
                )
            }

            try {
                repository.insertUserMessage(query, settings.language)

                // Check custom user-trained Q&A rules BEFORE device commands
                val lowerQuery = query.trim().lowercase()
                val customRule = settings.customRules.firstOrNull { rule ->
                    val t = rule.trigger.trim().lowercase()
                    t.isNotEmpty() && (lowerQuery == t || lowerQuery.contains(t))
                }
                if (customRule != null) {
                    repository.insertAssistantPlaceholder(
                        providerLabel = "Custom Rule",
                        language = settings.language
                    ).also { id ->
                        repository.updateAssistantMessage(id, customRule.reply, "Custom Rule")
                    }
                    _liveStatus.update {
                        it.copy(activeProviderLabel = "Custom Rule", liveTranscript = "")
                    }
                    if (shouldSpeak) {
                        _liveStatus.update { it.copy(stage = AssistantStage.SPEAKING) }
                        voicePlayer.speak(
                            text = customRule.reply,
                            preferredEngine = settings.voiceEngine,
                            language = settings.language,
                            elevenLabsVoiceId = settings.elevenLabsVoiceId,
                            isOnline = online && settings.brainMode != AiBrainMode.OFFLINE_ONLY,
                            userElevenLabsKey = settings.userElevenLabsKey,
                            userSarvamKey = settings.userSarvamKey,
                            onVoiceEngineResolved = { engineName ->
                                _liveStatus.update { it.copy(activeVoiceLabel = engineName) }
                            },
                            onPlaybackStarted = {
                                _liveStatus.update { it.copy(stage = AssistantStage.SPEAKING, audioAmplitude = 0.65f) }
                            },
                            onPlaybackFinished = {
                                onSpeechCompleted(settings)
                            }
                        )
                    } else {
                        _liveStatus.update { it.copy(stage = AssistantStage.IDLE, audioAmplitude = 0f) }
                    }
                    return@launch
                }

                // Intercept voice/text device commands (YouTube, WhatsApp, Google, Camera, Call, Instagram, Torch)
                when (val actionOutcome = deviceActions.tryHandleVoiceCommand(query)) {
                    is DeviceActionOutcome.Handled -> {
                        repository.insertAssistantPlaceholder(
                            providerLabel = actionOutcome.actionBadge,
                            language = settings.language
                        ).also { id ->
                            repository.updateAssistantMessage(
                                id,
                                actionOutcome.spokenConfirmation,
                                actionOutcome.actionBadge
                            )
                        }
                        _liveStatus.update {
                            it.copy(
                                activeProviderLabel = actionOutcome.actionBadge,
                                liveTranscript = ""
                            )
                        }
                        if (shouldSpeak) {
                            _liveStatus.update { it.copy(stage = AssistantStage.SPEAKING) }
                            voicePlayer.speak(
                                text = actionOutcome.spokenConfirmation,
                                preferredEngine = settings.voiceEngine,
                                language = settings.language,
                                elevenLabsVoiceId = settings.elevenLabsVoiceId,
                                isOnline = online && settings.brainMode != AiBrainMode.OFFLINE_ONLY,
                                userElevenLabsKey = settings.userElevenLabsKey,
                                userSarvamKey = settings.userSarvamKey,
                                onVoiceEngineResolved = { engineName ->
                                    _liveStatus.update { it.copy(activeVoiceLabel = engineName) }
                                },
                                onPlaybackStarted = {
                                    _liveStatus.update { it.copy(stage = AssistantStage.SPEAKING, audioAmplitude = 0.65f) }
                                },
                                onPlaybackFinished = {
                                    onSpeechCompleted(settings)
                                }
                            )
                        } else {
                            _liveStatus.update { it.copy(stage = AssistantStage.IDLE, audioAmplitude = 0f) }
                        }
                        return@launch
                    }

                    DeviceActionOutcome.NotADeviceCommand -> Unit
                }

                val placeholderId = repository.insertAssistantPlaceholder(
                    providerLabel = settings.brainMode.label,
                    language = settings.language
                )

                val result = repository.generateAssistantReply(
                    userText = query,
                    settings = settings
                ) { partial, providerLabel ->
                    _liveStatus.update { it.copy(activeProviderLabel = providerLabel) }
                    scope.launch {
                        repository.updateAssistantMessage(placeholderId, partial, providerLabel)
                    }
                }

                repository.updateAssistantMessage(placeholderId, result.text, result.providerLabel)
                _liveStatus.update {
                    it.copy(
                        activeProviderLabel = result.providerLabel,
                        liveTranscript = ""
                    )
                }

                if (shouldSpeak) {
                    _liveStatus.update { it.copy(stage = AssistantStage.SPEAKING) }
                    voicePlayer.speak(
                        text = result.text,
                        preferredEngine = settings.voiceEngine,
                        language = settings.language,
                        elevenLabsVoiceId = settings.elevenLabsVoiceId,
                        isOnline = online && !result.isOffline,
                        userElevenLabsKey = settings.userElevenLabsKey,
                        userSarvamKey = settings.userSarvamKey,
                        onVoiceEngineResolved = { engineName ->
                            _liveStatus.update { it.copy(activeVoiceLabel = engineName) }
                        },
                        onPlaybackStarted = {
                            _liveStatus.update { it.copy(stage = AssistantStage.SPEAKING, audioAmplitude = 0.65f) }
                        },
                        onPlaybackFinished = {
                            onSpeechCompleted(settings)
                        }
                    )
                } else {
                    _liveStatus.update { it.copy(stage = AssistantStage.IDLE, audioAmplitude = 0f) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Assistant turn failed", e)
                _liveStatus.update {
                    it.copy(
                        stage = AssistantStage.ERROR,
                        errorMessage = e.localizedMessage ?: "Something went wrong. Try again.",
                        audioAmplitude = 0f
                    )
                }
            }
        }
    }

    private fun onSpeechCompleted(settings: SonaSettings) {
        val shouldContinueHandsFree = (continuousSessionActive && settings.handsFreeLoop) ||
            _liveStatus.value.isBackgroundServiceRunning
        if (shouldContinueHandsFree) {
            scope.launch {
                delay(400)
                startVoiceListening(fromBackground = _liveStatus.value.isBackgroundServiceRunning)
            }
        } else {
            _liveStatus.update { it.copy(stage = AssistantStage.IDLE, audioAmplitude = 0f) }
        }
    }

    companion object {
        @Volatile
        private var INSTANCE: SonaRuntimeCoordinator? = null

        fun getInstance(context: Context): SonaRuntimeCoordinator {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: SonaRuntimeCoordinator(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}
