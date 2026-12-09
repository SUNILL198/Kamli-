package com.example.voice

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Base64
import android.util.Log
import com.example.BuildConfig
import com.example.data.model.VernacularLanguage
import com.example.data.model.VoiceOutputEngine
import com.example.data.remote.ElevenLabsTtsRequest
import com.example.data.remote.RemoteServiceFactory
import com.example.data.remote.SarvamTtsRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.UUID

private const val TAG = "SonaVoicePlayer"

class SonaVoicePlayer(private val context: Context) {

    private var tts: TextToSpeech? = null
    private var ttsReadyDeferred = CompletableDeferred<Boolean>()
    private var mediaPlayer: MediaPlayer? = null

    init {
        initTts()
    }

    private fun initTts() {
        ttsReadyDeferred = CompletableDeferred()
        tts = TextToSpeech(context.applicationContext) { status ->
            ttsReadyDeferred.complete(status == TextToSpeech.SUCCESS)
        }
    }

    private fun isConfiguredSecret(value: String?, placeholder: String): Boolean {
        if (value.isNullOrBlank()) return false
        val trimmed = value.trim()
        return trimmed != placeholder && !trimmed.startsWith("MY_")
    }

    suspend fun speak(
        text: String,
        preferredEngine: VoiceOutputEngine,
        language: VernacularLanguage,
        elevenLabsVoiceId: String,
        isOnline: Boolean,
        userElevenLabsKey: String = "",
        userSarvamKey: String = "",
        onVoiceEngineResolved: (String) -> Unit,
        onPlaybackStarted: () -> Unit,
        onPlaybackFinished: () -> Unit
    ) {
        val cleanText = text
            .replace(Regex("[*_`#]+"), "")
            .replace("\n", ". ")
            .trim()
            .take(1200)

        if (cleanText.isEmpty()) {
            onPlaybackFinished()
            return
        }

        stop()

        val resolvedElevenKey = userElevenLabsKey.trim()
            .ifEmpty { BuildConfig.ELEVENLABS_API_KEY.trim() }
        val resolvedSarvamKey = userSarvamKey.trim()
            .ifEmpty { BuildConfig.SARVAM_API_KEY.trim() }

        val hasElevenLabs = userElevenLabsKey.isNotBlank() ||
            isConfiguredSecret(BuildConfig.ELEVENLABS_API_KEY, "MY_ELEVENLABS_API_KEY")
        val hasSarvam = userSarvamKey.isNotBlank() ||
            isConfiguredSecret(BuildConfig.SARVAM_API_KEY, "MY_SARVAM_API_KEY")
        val isIndicRegional = language != VernacularLanguage.ENGLISH_IN

        if (isOnline && preferredEngine != VoiceOutputEngine.DEVICE_TTS) {
            val trySarvamFirst = preferredEngine == VoiceOutputEngine.SARVAM_TTS ||
                (preferredEngine == VoiceOutputEngine.AUTO && isIndicRegional && hasSarvam && !hasElevenLabs)

            if (trySarvamFirst && hasSarvam) {
                try {
                    val file = fetchSarvamAudioFile(cleanText, language, resolvedSarvamKey)
                    onVoiceEngineResolved("Sarvam Bulbul")
                    playAudioFile(file, onPlaybackStarted, onPlaybackFinished)
                    return
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Sarvam TTS failed, falling back", e)
                }
            }

            val tryElevenLabs = preferredEngine == VoiceOutputEngine.ELEVENLABS ||
                preferredEngine == VoiceOutputEngine.AUTO
            if (tryElevenLabs && hasElevenLabs) {
                try {
                    val file = fetchElevenLabsAudioFile(cleanText, elevenLabsVoiceId, resolvedElevenKey)
                    onVoiceEngineResolved("ElevenLabs HD")
                    playAudioFile(file, onPlaybackStarted, onPlaybackFinished)
                    return
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "ElevenLabs TTS failed, falling back", e)
                }
            }

            if (preferredEngine == VoiceOutputEngine.AUTO && hasSarvam) {
                try {
                    val file = fetchSarvamAudioFile(cleanText, language, resolvedSarvamKey)
                    onVoiceEngineResolved("Sarvam Bulbul")
                    playAudioFile(file, onPlaybackStarted, onPlaybackFinished)
                    return
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Secondary Sarvam TTS failed, using device TTS", e)
                }
            }
        }

        // Device Offline TextToSpeech Fallback (with natural female Hindi/Indian English voice preference)
        onVoiceEngineResolved(if (isOnline) "Female TTS" else "Offline Female TTS")
        speakWithDeviceTts(cleanText, language, onPlaybackStarted, onPlaybackFinished)
    }

    private suspend fun fetchElevenLabsAudioFile(text: String, voiceId: String, apiKey: String): File =
        withContext(Dispatchers.IO) {
            val responseBody = RemoteServiceFactory.elevenLabsService.textToSpeech(
                voiceId = voiceId,
                apiKey = apiKey,
                request = ElevenLabsTtsRequest(text = text)
            )
            val tempFile = File(context.cacheDir, "sona_el_${System.currentTimeMillis()}.mp3")
            responseBody.byteStream().use { input ->
                tempFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            tempFile
        }

    private suspend fun fetchSarvamAudioFile(text: String, language: VernacularLanguage, apiKey: String): File =
        withContext(Dispatchers.IO) {
            val response = RemoteServiceFactory.sarvamService.textToSpeech(
                apiKey = apiKey,
                request = SarvamTtsRequest(
                    inputs = listOf(text.take(490)),
                    targetLanguageCode = language.sarvamCode
                )
            )
            val base64Audio = response.audios.firstOrNull()
                ?: throw IllegalStateException("Sarvam TTS returned empty audio list.")
            val bytes = Base64.decode(base64Audio, Base64.DEFAULT)
            val tempFile = File(context.cacheDir, "sona_sarvam_${System.currentTimeMillis()}.wav")
            tempFile.writeBytes(bytes)
            tempFile
        }

    private suspend fun playAudioFile(
        file: File,
        onPlaybackStarted: () -> Unit,
        onPlaybackFinished: () -> Unit
    ) = withContext(Dispatchers.Main) {
        val player = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .setUsage(AudioAttributes.USAGE_ASSISTANT)
                    .build()
            )
            setDataSource(file.absolutePath)
            setOnPreparedListener {
                onPlaybackStarted()
                it.start()
            }
            setOnCompletionListener {
                runCatching { file.delete() }
                releasePlayer()
                onPlaybackFinished()
            }
            setOnErrorListener { _, _, _ ->
                runCatching { file.delete() }
                releasePlayer()
                onPlaybackFinished()
                true
            }
        }
        mediaPlayer = player
        player.prepareAsync()
    }

    private suspend fun speakWithDeviceTts(
        text: String,
        language: VernacularLanguage,
        onPlaybackStarted: () -> Unit,
        onPlaybackFinished: () -> Unit
    ) {
        val ready = runCatching { ttsReadyDeferred.await() }.getOrDefault(false)
        if (!ready || tts == null) {
            onPlaybackFinished()
            return
        }
        val engine = tts ?: run {
            onPlaybackFinished()
            return
        }
        val locale = Locale.forLanguageTag(language.bcp47Code)
        val langResult = engine.setLanguage(locale)
        if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            engine.setLanguage(Locale("en", "IN"))
        }

        // Prefer a natural female voice for the target locale when exposed by the TTS engine
        runCatching {
            val femaleHints = listOf("female", "hia", "hin", "ind", "lekha", "heera", "swara", "aditi", "veena", "raveena", "samantha", "-f-")
            val matchingVoice = engine.voices?.firstOrNull { v ->
                val nameLower = v.name.lowercase(Locale.ROOT)
                val langMatch = v.locale.language == locale.language || v.locale.country == "IN"
                langMatch && femaleHints.any { hint -> nameLower.contains(hint) }
            }
            if (matchingVoice != null) {
                engine.voice = matchingVoice
            }
        }

        engine.setSpeechRate(0.98f)
        engine.setPitch(1.10f)

        val utteranceId = UUID.randomUUID().toString()
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) {
                if (id == utteranceId) onPlaybackStarted()
            }

            override fun onDone(id: String?) {
                if (id == utteranceId) onPlaybackFinished()
            }

            @Deprecated("Deprecated in Java")
            override fun onError(id: String?) {
                if (id == utteranceId) onPlaybackFinished()
            }

            override fun onError(id: String?, errorCode: Int) {
                if (id == utteranceId) onPlaybackFinished()
            }
        })

        val params = Bundle().apply {
            putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
        }
        val result = engine.speak(text, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
        if (result == TextToSpeech.ERROR) {
            onPlaybackFinished()
        }
    }

    fun stop() {
        runCatching { tts?.stop() }
        releasePlayer()
    }

    private fun releasePlayer() {
        runCatching {
            mediaPlayer?.let {
                if (it.isPlaying) it.stop()
                it.reset()
                it.release()
            }
        }
        mediaPlayer = null
    }

    fun shutdown() {
        stop()
        runCatching { tts?.shutdown() }
        tts = null
    }
}
