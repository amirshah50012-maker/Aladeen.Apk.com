package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Aamir",
    val assistantName: String = "Aladeen",
    val wakeWord: String = "Hey Aladeen",
    val language: String = "Roman Urdu",
    val speakingStyle: String = "Friendly",
    val personality: String = "Helpful",
    val selectedVoiceId: String = "default_tts",
    val selectedVoiceName: String = "Aladeen Original",
    val useClonedVoice: Boolean = false,
    val voiceSpeed: Double = 1.0,
    val voicePitch: Double = 1.0,
    val continuousListening: Boolean = false,
    val memoryEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "displayName" to displayName.trim().ifEmpty { "User" }.take(80),
        "assistantName" to assistantName.trim().ifEmpty { "Aladeen" }.take(40),
        "wakeWord" to wakeWord.trim().ifEmpty { "Hey Aladeen" }.take(40),
        "language" to if (language in listOf("Roman Urdu", "Urdu", "English")) language else "Roman Urdu",
        "speakingStyle" to if (speakingStyle in listOf("Friendly", "Professional", "Concise", "Poetic")) speakingStyle else "Friendly",
        "personality" to if (personality in listOf("Helpful", "Witty", "Formal", "Coach")) personality else "Helpful",
        "selectedVoiceId" to selectedVoiceId.take(128),
        "selectedVoiceName" to selectedVoiceName.take(80),
        "useClonedVoice" to useClonedVoice,
        "voiceSpeed" to voiceSpeed.coerceIn(0.5, 2.0),
        "voicePitch" to voicePitch.coerceIn(0.5, 2.0),
        "continuousListening" to continuousListening,
        "memoryEnabled" to memoryEnabled,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class MemoryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val content: String = "",
    val category: String = "FACT",
    val approved: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "title" to title.trim().ifEmpty { "Memory" }.take(120),
        "content" to content.trim().ifEmpty { "-" }.take(1000),
        "category" to if (category in listOf("PREFERENCE", "FACT", "COMMAND", "CONTEXT")) category else "FACT",
        "approved" to approved,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "New Conversation",
    val preview: String = "",
    val language: String = "Roman Urdu",
    val messageCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "title" to title.trim().ifEmpty { "New Conversation" }.take(120),
        "preview" to preview.trim().take(300),
        "language" to language.trim().ifEmpty { "Roman Urdu" }.take(40),
        "messageCount" to messageCount.coerceIn(0L, 10000L),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "user",
    val text: String = "",
    val actionTag: String? = null,
    val weatherCity: String? = null,
    val weatherTempC: Double? = null,
    val weatherCondition: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    @Suppress("UNCHECKED_CAST")
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "role" to if (role in listOf("user", "assistant")) role else "user",
        "text" to text.trim().ifEmpty { "..." }.take(8000),
        "actionTag" to actionTag?.take(100),
        "weatherCity" to weatherCity?.take(80),
        "weatherTempC" to weatherTempC,
        "weatherCondition" to weatherCondition?.take(80),
        "createdAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class ReminderItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val details: String = "",
    val kind: String = "REMINDER",
    val triggerAtMillis: Long = 0L,
    val recurrence: String = "NONE",
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "title" to title.trim().ifEmpty { "Reminder" }.take(160),
        "details" to details.trim().take(1000),
        "kind" to if (kind in listOf("REMINDER", "ALARM", "EVENT", "NOTE", "SHOPPING")) kind else "REMINDER",
        "triggerAtMillis" to triggerAtMillis.coerceAtLeast(0L),
        "recurrence" to if (recurrence in listOf("NONE", "DAILY", "WEEKLY", "YEARLY")) recurrence else "NONE",
        "completed" to completed,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class VoiceProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val provider: String = "ElevenLabs",
    val externalVoiceId: String = "",
    val sampleCount: Long = 1L,
    val status: String = "READY",
    val consentGranted: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "name" to name.trim().ifEmpty { "My Cloned Voice" }.take(80),
        "provider" to provider.trim().ifEmpty { "ElevenLabs" }.take(40),
        "externalVoiceId" to externalVoiceId.trim().take(128),
        "sampleCount" to sampleCount.coerceIn(1L, 50L),
        "status" to if (status in listOf("READY", "PENDING", "FAILED")) status else "READY",
        "consentGranted" to consentGranted,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class SmartDevice(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val room: String = "Lounge",
    val deviceType: String = "LIGHT",
    val powerOn: Boolean = false,
    val level: Long = 50L,
    val webhookUrl: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "name" to name.trim().ifEmpty { "Device" }.take(80),
        "room" to room.trim().ifEmpty { "Lounge" }.take(60),
        "deviceType" to if (deviceType in listOf("LIGHT", "FAN", "AC", "LOCK", "CAMERA", "PLUG", "HEATER")) deviceType else "LIGHT",
        "powerOn" to powerOn,
        "level" to level.coerceIn(0L, 100L),
        "webhookUrl" to webhookUrl.trim().take(500),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}
