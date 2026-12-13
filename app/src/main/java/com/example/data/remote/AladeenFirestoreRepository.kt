package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.MemoryItem
import com.example.data.model.ReminderItem
import com.example.data.model.SmartDevice
import com.example.data.model.UserProfile
import com.example.data.model.VoiceProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class AladeenFirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun <T> Flow<T>.logFirestoreStreamErrors(uid: String, path: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(exceptionToLog, OperationType.LIST, path)
            }
            throw error
        }

    // --- User Profile ---
    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .logFirestoreStreamErrors(userId, path)
        )
    }

    suspend fun ensureUserProfile(displayName: String): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            path = ref.path
            val snap = ref.get().await()
            if (!snap.exists()) {
                val initial = UserProfile(
                    userId = uid,
                    displayName = displayName.trim().ifEmpty { "User" }.take(80)
                )
                ref.set(initial.toCreateMap(uid)).await()
                seedDefaultSmartDevices(uid)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfile(fields: Map<String, Any>): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            path = ref.path
            val payload = fields.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            ref.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Memories ---
    fun observeMemories(userId: String): Flow<List<MemoryItem>> = flow {
        val path = "users/$userId/memories"
        emitAll(
            db.collection("users").document(userId).collection("memories")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        MemoryItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .logFirestoreStreamErrors(userId, path)
        )
    }

    suspend fun addMemory(title: String, content: String, category: String, approved: Boolean = true): Result<Unit> {
        var path = "users/unknown/memories"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("memories").document()
            path = ref.path
            val item = MemoryItem(title = title, content = content, category = category, approved = approved)
            ref.set(item.toCreateMap(uid)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleMemoryApproved(memoryId: String, approved: Boolean): Result<Unit> {
        var path = "users/unknown/memories/$memoryId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("memories").document(memoryId)
            path = ref.path
            ref.update(mapOf("approved" to approved, "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMemory(memoryId: String): Result<Unit> {
        var path = "users/unknown/memories/$memoryId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("memories").document(memoryId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Conversations & Messages ---
    fun observeConversations(userId: String): Flow<List<Conversation>> = flow {
        val path = "users/$userId/conversations"
        emitAll(
            db.collection("users").document(userId).collection("conversations")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        Conversation::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .logFirestoreStreamErrors(userId, path)
        )
    }

    fun observeMessages(userId: String, conversationId: String): Flow<List<ChatMessage>> = flow {
        val path = "users/$userId/conversations/$conversationId/messages"
        emitAll(
            db.collection("users").document(userId)
                .collection("conversations").document(conversationId)
                .collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ChatMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .logFirestoreStreamErrors(userId, path)
        )
    }

    suspend fun createConversation(title: String, preview: String, language: String): Result<String> {
        var path = "users/unknown/conversations"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("conversations").document()
            path = ref.path
            val conv = Conversation(title = title, preview = preview, language = language, messageCount = 0L)
            ref.set(conv.toCreateMap(uid)).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun appendMessage(
        conversationId: String,
        message: ChatMessage,
        conversationTitle: String? = null
    ): Result<Unit> {
        var path = "users/unknown/conversations/$conversationId/messages"
        return try {
            val uid = requireUserId()
            val convRef = db.collection("users").document(uid)
                .collection("conversations").document(conversationId)
            val msgRef = convRef.collection("messages").document()
            path = msgRef.path
            msgRef.set(message.toCreateMap(uid)).await()

            val convUpdate = mutableMapOf<String, Any>(
                "preview" to message.text.trim().take(280),
                "messageCount" to FieldValue.increment(1L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!conversationTitle.isNullOrBlank()) {
                convUpdate["title"] = conversationTitle.trim().take(120)
            }
            convRef.update(convUpdate).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteConversation(conversationId: String): Result<Unit> {
        var path = "users/unknown/conversations/$conversationId"
        return try {
            val uid = requireUserId()
            val convRef = db.collection("users").document(uid)
                .collection("conversations").document(conversationId)
            path = convRef.path
            val msgs = convRef.collection("messages").get().await()
            for (doc in msgs.documents) {
                doc.reference.delete().await()
            }
            convRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Reminders, Alarms, Calendar Events, Notes ---
    fun observeReminders(userId: String): Flow<List<ReminderItem>> = flow {
        val path = "users/$userId/reminders"
        emitAll(
            db.collection("users").document(userId).collection("reminders")
                .orderBy("triggerAtMillis", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ReminderItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .logFirestoreStreamErrors(userId, path)
        )
    }

    suspend fun addReminder(item: ReminderItem): Result<String> {
        var path = "users/unknown/reminders"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("reminders").document()
            path = ref.path
            ref.set(item.toCreateMap(uid)).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleReminderCompleted(reminderId: String, completed: Boolean): Result<Unit> {
        var path = "users/unknown/reminders/$reminderId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("reminders").document(reminderId)
            path = ref.path
            ref.update(mapOf("completed" to completed, "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteReminder(reminderId: String): Result<Unit> {
        var path = "users/unknown/reminders/$reminderId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("reminders").document(reminderId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Voice Profiles ---
    fun observeVoiceProfiles(userId: String): Flow<List<VoiceProfile>> = flow {
        val path = "users/$userId/voice_profiles"
        emitAll(
            db.collection("users").document(userId).collection("voice_profiles")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        VoiceProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .logFirestoreStreamErrors(userId, path)
        )
    }

    suspend fun saveVoiceProfile(profile: VoiceProfile): Result<String> {
        var path = "users/unknown/voice_profiles"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("voice_profiles").document()
            path = ref.path
            ref.set(profile.toCreateMap(uid)).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateVoiceProfile(profileId: String, sampleCount: Long): Result<Unit> {
        var path = "users/unknown/voice_profiles/$profileId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("voice_profiles").document(profileId)
            path = ref.path
            ref.update(
                mapOf(
                    "sampleCount" to sampleCount.coerceIn(1L, 50L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteVoiceProfile(profileId: String): Result<Unit> {
        var path = "users/unknown/voice_profiles/$profileId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("voice_profiles").document(profileId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Smart Home Devices ---
    fun observeSmartDevices(userId: String): Flow<List<SmartDevice>> = flow {
        val path = "users/$userId/smart_devices"
        emitAll(
            db.collection("users").document(userId).collection("smart_devices")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        SmartDevice::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .logFirestoreStreamErrors(userId, path)
        )
    }

    private suspend fun seedDefaultSmartDevices(uid: String) {
        val defaults = listOf(
            SmartDevice(name = "Lights", room = "Lounge", deviceType = "LIGHT", powerOn = true, level = 80L),
            SmartDevice(name = "Fan", room = "Bedroom", deviceType = "FAN", powerOn = false, level = 50L),
            SmartDevice(name = "AC", room = "Lounge", deviceType = "AC", powerOn = true, level = 24L),
            SmartDevice(name = "Door Lock", room = "Main Door", deviceType = "LOCK", powerOn = true, level = 100L),
            SmartDevice(name = "Security Camera", room = "Entrance", deviceType = "CAMERA", powerOn = true, level = 100L),
            SmartDevice(name = "Smart Plug", room = "Workspace", deviceType = "PLUG", powerOn = true, level = 100L),
            SmartDevice(name = "Room Heater", room = "Bedroom", deviceType = "HEATER", powerOn = false, level = 22L)
        )
        val col = db.collection("users").document(uid).collection("smart_devices")
        if (col.limit(1).get().await().isEmpty) {
            for (device in defaults) {
                col.document().set(device.toCreateMap(uid)).await()
            }
        }
    }

    suspend fun addSmartDevice(device: SmartDevice): Result<Unit> {
        var path = "users/unknown/smart_devices"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("smart_devices").document()
            path = ref.path
            ref.set(device.toCreateMap(uid)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSmartDeviceState(
        deviceId: String,
        powerOn: Boolean,
        level: Long,
        webhookUrl: String? = null
    ): Result<Unit> {
        var path = "users/unknown/smart_devices/$deviceId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("smart_devices").document(deviceId)
            path = ref.path
            val payload = mutableMapOf<String, Any>(
                "powerOn" to powerOn,
                "level" to level.coerceIn(0L, 100L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (webhookUrl != null) {
                payload["webhookUrl"] = webhookUrl.trim().take(500)
            }
            ref.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Delete All User Account Data ---
    suspend fun deleteAllUserData(): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            path = userRef.path

            val conversations = userRef.collection("conversations").get().await()
            for (conv in conversations.documents) {
                val msgs = conv.reference.collection("messages").get().await()
                for (msg in msgs.documents) msg.reference.delete().await()
                conv.reference.delete().await()
            }

            for (sub in listOf("memories", "reminders", "voice_profiles", "smart_devices")) {
                val docs = userRef.collection(sub).get().await()
                for (doc in docs.documents) doc.reference.delete().await()
            }

            userRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
