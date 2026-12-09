package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST

@JsonClass(generateAdapter = true)
data class SarvamChatMessage(
    val role: String,
    val content: String
)

@JsonClass(generateAdapter = true)
data class SarvamChatRequest(
    val model: String = "sarvam-m",
    val messages: List<SarvamChatMessage>,
    val temperature: Double = 0.6,
    @Json(name = "max_tokens") val maxTokens: Int = 600
)

@JsonClass(generateAdapter = true)
data class SarvamChoice(
    val index: Int = 0,
    val message: SarvamChatMessage? = null
)

@JsonClass(generateAdapter = true)
data class SarvamChatResponse(
    val choices: List<SarvamChoice> = emptyList()
)

@JsonClass(generateAdapter = true)
data class SarvamTtsRequest(
    val inputs: List<String>,
    @Json(name = "target_language_code") val targetLanguageCode: String = "hi-IN",
    val speaker: String = "anushka",
    val pitch: Double = 0.0,
    val pace: Double = 1.0,
    val loudness: Double = 1.1,
    @Json(name = "speech_sample_rate") val speechSampleRate: Int = 22050,
    @Json(name = "enable_preprocessing") val enablePreprocessing: Boolean = true,
    val model: String = "bulbul:v2"
)

@JsonClass(generateAdapter = true)
data class SarvamTtsResponse(
    @Json(name = "request_id") val requestId: String? = null,
    val audios: List<String> = emptyList()
)

interface SarvamApiService {
    @POST("v1/chat/completions")
    suspend fun chatCompletion(
        @Header("api-subscription-key") apiKey: String,
        @Body request: SarvamChatRequest
    ): SarvamChatResponse

    @POST("text-to-speech")
    suspend fun textToSpeech(
        @Header("api-subscription-key") apiKey: String,
        @Body request: SarvamTtsRequest
    ): SarvamTtsResponse
}
