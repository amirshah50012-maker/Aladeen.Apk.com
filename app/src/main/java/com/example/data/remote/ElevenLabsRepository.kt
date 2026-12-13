package com.example.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

data class ElevenLabsVoiceInfo(
    val voiceId: String,
    val name: String,
    val category: String
)

class ElevenLabsRepository {
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    suspend fun cloneVoice(
        apiKey: String,
        voiceName: String,
        description: String,
        sampleFiles: List<File>
    ): Result<String> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.failure(IllegalStateException("ElevenLabs API key is not configured. Add it in API Configuration."))
        }
        val validFiles = sampleFiles.filter { it.exists() && it.length() > 0L }
        if (validFiles.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("At least one valid audio sample is required to clone your voice."))
        }
        try {
            val multipart = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("name", voiceName.trim().ifEmpty { "Aladeen Personal Voice" })
                .addFormDataPart("description", description.trim().ifEmpty { "User personal voice clone created in Aladeen Studio" })

            validFiles.forEachIndexed { idx, file ->
                val mime = if (file.extension.lowercase() == "wav") "audio/wav" else "audio/mp4"
                multipart.addFormDataPart(
                    "files",
                    "sample_${idx + 1}.${file.extension.ifEmpty { "m4a" }}",
                    file.asRequestBody(mime.toMediaType())
                )
            }

            val request = Request.Builder()
                .url("https://api.elevenlabs.io/v1/voices/add")
                .addHeader("xi-api-key", apiKey.trim())
                .post(multipart.build())
                .build()

            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val detail = runCatching {
                        JSONObject(body).optJSONObject("detail")?.optString("message")
                            ?: JSONObject(body).optString("detail")
                    }.getOrNull().orEmpty().ifBlank { body.take(220) }
                    return@withContext Result.failure(
                        IllegalStateException("ElevenLabs HTTP ${response.code}: $detail")
                    )
                }
                val voiceId = JSONObject(body).optString("voice_id")
                if (voiceId.isBlank()) {
                    return@withContext Result.failure(IllegalStateException("ElevenLabs did not return a voice_id."))
                }
                Result.success(voiceId)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addSamplesToVoice(
        apiKey: String,
        voiceId: String,
        voiceName: String,
        sampleFiles: List<File>
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.failure(IllegalStateException("ElevenLabs API key missing."))
        }
        val validFiles = sampleFiles.filter { it.exists() && it.length() > 0L }
        if (validFiles.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("No audio samples selected."))
        }
        try {
            val multipart = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("name", voiceName)
            validFiles.forEachIndexed { idx, file ->
                val mime = if (file.extension.lowercase() == "wav") "audio/wav" else "audio/mp4"
                multipart.addFormDataPart(
                    "files",
                    "update_${idx + 1}.${file.extension.ifEmpty { "m4a" }}",
                    file.asRequestBody(mime.toMediaType())
                )
            }
            val request = Request.Builder()
                .url("https://api.elevenlabs.io/v1/voices/$voiceId/edit")
                .addHeader("xi-api-key", apiKey.trim())
                .post(multipart.build())
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val body = response.body?.string().orEmpty()
                    return@withContext Result.failure(IllegalStateException("ElevenLabs HTTP ${response.code}: ${body.take(200)}"))
                }
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteVoice(apiKey: String, voiceId: String): Result<Unit> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.failure(IllegalStateException("ElevenLabs API key missing."))
        }
        try {
            val request = Request.Builder()
                .url("https://api.elevenlabs.io/v1/voices/$voiceId")
                .addHeader("xi-api-key", apiKey.trim())
                .delete()
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful && response.code != 404) {
                    val body = response.body?.string().orEmpty()
                    return@withContext Result.failure(IllegalStateException("ElevenLabs HTTP ${response.code}: ${body.take(200)}"))
                }
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun synthesizeSpeech(
        apiKey: String,
        voiceId: String,
        text: String,
        outputFile: File
    ): Result<File> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.failure(IllegalStateException("ElevenLabs API key not configured."))
        }
        if (voiceId.isBlank()) {
            return@withContext Result.failure(IllegalStateException("No cloned voice ID selected."))
        }
        try {
            val payload = JSONObject().apply {
                put("text", text.take(2500))
                put("model_id", "eleven_multilingual_v2")
                put("voice_settings", JSONObject().apply {
                    put("stability", 0.5)
                    put("similarity_boost", 0.8)
                })
            }.toString()

            val request = Request.Builder()
                .url("https://api.elevenlabs.io/v1/text-to-speech/$voiceId")
                .addHeader("xi-api-key", apiKey.trim())
                .addHeader("Accept", "audio/mpeg")
                .post(payload.toRequestBody("application/json".toMediaType()))
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val body = response.body?.string().orEmpty()
                    return@withContext Result.failure(IllegalStateException("TTS HTTP ${response.code}: ${body.take(200)}"))
                }
                val bytes = response.body?.bytes()
                    ?: return@withContext Result.failure(IllegalStateException("Empty audio stream from ElevenLabs."))
                outputFile.parentFile?.mkdirs()
                outputFile.writeBytes(bytes)
                Result.success(outputFile)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun listVoices(apiKey: String): Result<List<ElevenLabsVoiceInfo>> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.failure(IllegalStateException("ElevenLabs API key missing."))
        }
        try {
            val request = Request.Builder()
                .url("https://api.elevenlabs.io/v1/voices")
                .addHeader("xi-api-key", apiKey.trim())
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("HTTP ${response.code}: ${body.take(180)}"))
                }
                val arr = JSONObject(body).optJSONArray("voices") ?: return@withContext Result.success(emptyList())
                val list = (0 until arr.length()).map { idx ->
                    val v = arr.getJSONObject(idx)
                    ElevenLabsVoiceInfo(
                        voiceId = v.optString("voice_id"),
                        name = v.optString("name"),
                        category = v.optString("category", "custom")
                    )
                }
                Result.success(list)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
