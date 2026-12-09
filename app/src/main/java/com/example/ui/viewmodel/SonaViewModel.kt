package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.ChatMessageEntity
import com.example.data.local.OfflineNoteEntity
import com.example.data.local.SonaSettings
import com.example.data.model.AiBrainMode
import com.example.data.model.ProviderPortalInfo
import com.example.data.model.VernacularLanguage
import com.example.data.model.VoiceOutputEngine
import com.example.voice.SonaLiveStatus
import com.example.voice.SonaRuntimeCoordinator
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SonaViewModel(application: Application) : AndroidViewModel(application) {

    private val coordinator = SonaRuntimeCoordinator.getInstance(application)

    val liveStatus: StateFlow<SonaLiveStatus> = coordinator.liveStatus
    val isTorchOn: StateFlow<Boolean> = coordinator.isTorchOn

    val settings: StateFlow<SonaSettings> = coordinator.preferences.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SonaSettings()
        )

    val messages: StateFlow<List<ChatMessageEntity>> = coordinator.repository.messagesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val offlineNotes: StateFlow<List<OfflineNoteEntity>> = coordinator.repository.notesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    fun getProviderPortals(settings: SonaSettings): List<ProviderPortalInfo> =
        coordinator.repository.getProviderPortals(settings)

    val providerPortals: List<ProviderPortalInfo>
        get() = coordinator.repository.getProviderPortals(settings.value)

    fun startVoiceListening() {
        coordinator.startVoiceListening(fromBackground = false)
    }

    fun stopVoiceActivity() {
        coordinator.stopAllVoiceActivity()
    }

    fun stopSpeakingOnly() {
        coordinator.stopSpeakingOnly()
    }

    fun toggleBackgroundListening(enable: Boolean) {
        if (enable) {
            coordinator.startBackgroundListeningService()
        } else {
            coordinator.stopBackgroundListeningService()
        }
    }

    fun sendTextMessage(text: String) {
        coordinator.submitTextQuery(text)
    }

    fun replayAssistantSpeech(text: String) {
        coordinator.speakExistingReply(text)
    }

    fun triggerQuickAction(actionName: String) {
        coordinator.triggerQuickDeviceAction(actionName)
    }

    fun setBrainMode(mode: AiBrainMode) {
        viewModelScope.launch {
            coordinator.preferences.setBrainMode(mode)
        }
    }

    fun toggleOfflineMode(offline: Boolean) {
        viewModelScope.launch {
            coordinator.preferences.setBrainMode(
                if (offline) AiBrainMode.OFFLINE_ONLY else AiBrainMode.AUTO
            )
        }
    }

    fun setVoiceEngine(engine: VoiceOutputEngine) {
        viewModelScope.launch {
            coordinator.preferences.setVoiceEngine(engine)
        }
    }

    fun setLanguage(language: VernacularLanguage) {
        viewModelScope.launch {
            coordinator.preferences.setLanguage(language)
        }
    }

    fun setHandsFreeLoop(enabled: Boolean) {
        viewModelScope.launch {
            coordinator.preferences.setHandsFreeLoop(enabled)
        }
    }

    fun setWakePhraseRequired(enabled: Boolean) {
        viewModelScope.launch {
            coordinator.preferences.setWakePhraseRequired(enabled)
        }
    }

    fun setAutoSpeak(enabled: Boolean) {
        if (!enabled) coordinator.stopSpeakingOnly()
        viewModelScope.launch {
            coordinator.preferences.setAutoSpeak(enabled)
        }
    }

    fun setElevenLabsVoiceId(voiceId: String) {
        viewModelScope.launch {
            coordinator.preferences.setElevenLabsVoiceId(voiceId)
        }
    }

    fun saveCustomAvatarFromUri(uri: android.net.Uri) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val app = getApplication<Application>()
            val destFile = java.io.File(app.filesDir, "sona_custom_avatar_${System.currentTimeMillis()}.jpg")
            runCatching {
                app.contentResolver.openInputStream(uri)?.use { input ->
                    destFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                val oldPath = settings.value.customAvatarPath
                if (oldPath.isNotBlank()) {
                    runCatching { java.io.File(oldPath).delete() }
                }
                coordinator.preferences.setCustomAvatarPath(destFile.absolutePath)
            }
        }
    }

    fun resetCustomAvatar() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val oldPath = settings.value.customAvatarPath
            if (oldPath.isNotBlank()) {
                runCatching { java.io.File(oldPath).delete() }
            }
            coordinator.preferences.setCustomAvatarPath("")
        }
    }

    fun addCustomRule(trigger: String, reply: String) {
        val cleanTrigger = trigger.trim()
        val cleanReply = reply.trim()
        if (cleanTrigger.isEmpty() || cleanReply.isEmpty()) return
        viewModelScope.launch {
            val newRule = com.example.data.model.CustomCommandRule(
                id = System.currentTimeMillis().toString(),
                trigger = cleanTrigger,
                reply = cleanReply
            )
            coordinator.preferences.saveCustomRules(listOf(newRule) + settings.value.customRules)
        }
    }

    fun deleteCustomRule(id: String) {
        viewModelScope.launch {
            coordinator.preferences.saveCustomRules(settings.value.customRules.filterNot { it.id == id })
        }
    }

    fun saveOptionalApiKeys(openAi: String, gemini: String, sarvam: String, elevenLabs: String) {
        viewModelScope.launch {
            coordinator.preferences.saveApiKeys(openAi, gemini, sarvam, elevenLabs)
        }
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            coordinator.repository.clearConversation()
        }
    }

    fun deleteOfflineNote(id: Long) {
        viewModelScope.launch {
            coordinator.repository.deleteNote(id)
        }
    }
}
