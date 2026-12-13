package com.example.data.remote

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.ChatMessage
import com.example.data.model.MemoryItem
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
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
import org.json.JSONObject

private const val TAG = "GeminiAiRepository"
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

data class AssistantActionIntent(
    val actionType: String = "NONE",
    val target: String = "",
    val param: String = "",
    val numberValue: Int = 0
)

class GeminiAiRepository {

    private fun createChatModel(
        modelName: String,
        level: ThinkingLevel,
        systemPrompt: String
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        systemInstruction = content { text(systemPrompt) },
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        }
    )

    private val intentSchema = Schema.obj(
        properties = mapOf(
            "actionType" to Schema.enumeration(
                values = listOf(
                    "NONE",
                    "FLASHLIGHT_ON",
                    "FLASHLIGHT_OFF",
                    "OPEN_CAMERA",
                    "OPEN_WIFI",
                    "OPEN_BLUETOOTH",
                    "OPEN_SETTINGS",
                    "SET_VOLUME",
                    "WEATHER_CITY",
                    "REMINDER_CREATE",
                    "ALARM_CREATE",
                    "TIMER_CREATE",
                    "SMART_DEVICE_TOGGLE",
                    "SEARCH_GOOGLE",
                    "SEARCH_YOUTUBE",
                    "OPEN_MAPS",
                    "OPEN_WHATSAPP",
                    "CALL_CONTACT",
                    "SMS_DRAFT",
                    "SAVE_MEMORY"
                ),
                description = "Device or assistant action implied by the user prompt, or NONE for pure conversation."
            ),
            "target" to Schema.string(description = "Entity name, city, contact, device name, or search query."),
            "param" to Schema.string(description = "Optional secondary detail such as message body, time, or ON/OFF."),
            "numberValue" to Schema.integer(description = "Optional numeric value like timer minutes, volume %, or AC temperature.")
        ),
        optionalProperties = listOf("target", "param", "numberValue")
    )

    private fun intentConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = intentSchema
        maxOutputTokens = 1024
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryIntentModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = intentConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackIntentModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = intentConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun buildSystemPrompt(profile: UserProfile, memories: List<MemoryItem>): String {
        val approvedMemories = memories.filter { it.approved }.take(15)
        val memoryBlock = if (profile.memoryEnabled && approvedMemories.isNotEmpty()) {
            approvedMemories.joinToString("\n") { "- [${it.category}] ${it.title}: ${it.content}" }
        } else {
            "No saved personal memories active."
        }
        return """
            You are ${profile.assistantName}, a futuristic, friendly, intelligent personal AI assistant built for ${profile.displayName}.
            Primary language preference: ${profile.language}.
            Speaking style: ${profile.speakingStyle}. Personality: ${profile.personality}.
            Wake word: "${profile.wakeWord}".
            - If language is Roman Urdu, respond naturally in warm, clear Roman Urdu (mixing clear English technical terms when helpful).
            - If language is Urdu, respond in clean Urdu script (اردو).
            - If language is English, respond in crisp, friendly English.
            - Keep voice-friendly responses concise, actionable, and natural.
            - Never claim a device action happened unless the app confirmed it; explain clearly if an external setup or permission is required.
            Approved User Memories:
            $memoryBlock
        """.trimIndent()
    }

    suspend fun detectActionIntent(userText: String): AssistantActionIntent {
        return try {
            val prompt = """
                Classify the user's request into a single device/assistant action if applicable, otherwise NONE.
                User request: "$userText"
            """.trimIndent()
            val jsonStr = runWithFallback(primaryIntentModel, fallbackIntentModel) { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    sb.append(chunk.text.orEmpty())
                }
                sb.toString()
            }
            if (jsonStr.isBlank()) return AssistantActionIntent()
            val obj = JSONObject(jsonStr)
            AssistantActionIntent(
                actionType = obj.optString("actionType", "NONE"),
                target = obj.optString("target", ""),
                param = obj.optString("param", ""),
                numberValue = obj.optInt("numberValue", 0)
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Intent classification skipped: ${e.message}")
            AssistantActionIntent()
        }
    }

    suspend fun streamChatReply(
        userMessage: String,
        historyMessages: List<ChatMessage>,
        profile: UserProfile,
        memories: List<MemoryItem>,
        imageBitmap: Bitmap? = null,
        extraContext: String? = null,
        onPartialText: (String) -> Unit
    ): String {
        val systemPrompt = buildSystemPrompt(profile, memories)
        val primary = createChatModel(PRIMARY_MODEL, ThinkingLevel.LOW, systemPrompt)
        val fallback = createChatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, systemPrompt)

        val history: List<Content> = historyMessages.takeLast(12).map { msg ->
            content(if (msg.role == "assistant") "model" else "user") {
                text(msg.text)
            }
        }

        val finalPromptText = buildString {
            append(userMessage)
            if (!extraContext.isNullOrBlank()) {
                append("\n\n[Live System/Tool Context]: ")
                append(extraContext)
            }
        }

        return runWithFallback(primary, fallback) { model ->
            val accumulated = StringBuilder()
            if (imageBitmap != null) {
                val multimodalPrompt = content {
                    image(imageBitmap)
                    text(finalPromptText)
                }
                model.generateContentStream(multimodalPrompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        onPartialText(accumulated.toString())
                    }
                }
            } else {
                val chat = model.startChat(history = history)
                chat.sendMessageStream(finalPromptText).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        onPartialText(accumulated.toString())
                    }
                }
            }
            accumulated.toString()
        }
    }
}
