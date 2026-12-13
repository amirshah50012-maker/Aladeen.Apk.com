package com.example.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AladeenDao
import com.example.data.local.LocalTimerAlarmEntity
import com.example.data.local.LocalVoiceSampleEntity
import com.example.data.local.OfflineNoteEntity
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.MemoryItem
import com.example.data.model.ReminderItem
import com.example.data.model.SmartDevice
import com.example.data.model.UserProfile
import com.example.data.model.VoiceProfile
import com.example.data.prefs.AladeenPreferences
import com.example.data.prefs.LocalAppPrefs
import com.example.data.prefs.SecureKeyStore
import com.example.data.remote.AladeenFirestoreRepository
import com.example.data.remote.AssistantActionIntent
import com.example.data.remote.ElevenLabsRepository
import com.example.data.remote.GeminiAiRepository
import com.example.data.remote.InternetToolsRepository
import com.example.data.remote.NewsHeadline
import com.example.data.remote.WeatherReport
import com.example.system.AlarmScheduler
import com.example.system.AndroidDeviceController
import com.example.system.BatterySnapshot
import com.example.system.DeviceContact
import com.example.system.InstalledAppItem
import com.example.system.PermissionStatusItem
import com.example.system.VoiceEngineManager
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private const val TAG = "AladeenViewModel"

sealed interface DataUiState<out T> {
    data object Loading : DataUiState<Nothing>
    data class Success<T>(val data: T) : DataUiState<T>
    data class Error(val message: String) : DataUiState<Nothing>
}

sealed interface PendingSensitiveAction {
    data class Call(val name: String, val phoneNumber: String) : PendingSensitiveAction
    data class Sms(val name: String, val phoneNumber: String, val message: String) : PendingSensitiveAction
}

data class MusicTrack(
    val id: String,
    val title: String,
    val artist: String,
    val uri: Uri? = null,
    val frequencyHz: Double = 220.0
)

class AladeenViewModel(
    private val appContext: Context,
    val currentUserId: String,
    val userEmail: String,
    val userPhotoUrl: String?,
    private val initialDisplayName: String,
    private val firestoreRepo: AladeenFirestoreRepository,
    private val geminiRepo: GeminiAiRepository,
    private val elevenLabsRepo: ElevenLabsRepository,
    private val internetRepo: InternetToolsRepository,
    private val dao: AladeenDao,
    private val prefs: AladeenPreferences,
    private val secureKeyStore: SecureKeyStore,
    val deviceController: AndroidDeviceController,
    private val alarmScheduler: AlarmScheduler,
    val voiceEngine: VoiceEngineManager
) : ViewModel() {

    private fun <T> Flow<T>.toDataUiState(label: String): StateFlow<DataUiState<T>> =
        this.map<T, DataUiState<T>> { DataUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Error observing $label", root)
                emit(DataUiState.Error(root.message ?: "Failed to load $label"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DataUiState.Loading)

    val userProfileState: StateFlow<DataUiState<UserProfile?>> =
        firestoreRepo.observeUserProfile(currentUserId).toDataUiState("profile")

    val memoriesState: StateFlow<DataUiState<List<MemoryItem>>> =
        firestoreRepo.observeMemories(currentUserId).toDataUiState("memories")

    val conversationsState: StateFlow<DataUiState<List<Conversation>>> =
        firestoreRepo.observeConversations(currentUserId).toDataUiState("conversations")

    val remindersState: StateFlow<DataUiState<List<ReminderItem>>> =
        firestoreRepo.observeReminders(currentUserId).toDataUiState("reminders")

    val voiceProfilesState: StateFlow<DataUiState<List<VoiceProfile>>> =
        firestoreRepo.observeVoiceProfiles(currentUserId).toDataUiState("voice_profiles")

    val smartDevicesState: StateFlow<DataUiState<List<SmartDevice>>> =
        firestoreRepo.observeSmartDevices(currentUserId).toDataUiState("smart_devices")

    val localVoiceSamples: StateFlow<List<LocalVoiceSampleEntity>> =
        dao.observeVoiceSamples().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val localTimersAlarms: StateFlow<List<LocalTimerAlarmEntity>> =
        dao.observeTimersAlarms().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val offlineNotes: StateFlow<List<OfflineNoteEntity>> =
        dao.observeOfflineNotes().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val localPrefs: StateFlow<LocalAppPrefs> =
        prefs.prefsFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), LocalAppPrefs())

    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeConversationId: StateFlow<String?> = _activeConversationId.asStateFlow()

    @Suppress("OPT_IN_USAGE")
    val activeMessages: StateFlow<List<ChatMessage>> = _activeConversationId
        .flatMapLatest { convId ->
            if (convId.isNullOrBlank()) flowOf(emptyList())
            else firestoreRepo.observeMessages(currentUserId, convId)
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing active messages", error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _isThinking = MutableStateFlow(false)
    val isThinking: StateFlow<Boolean> = _isThinking.asStateFlow()

    private val _streamingReply = MutableStateFlow("")
    val streamingReply: StateFlow<String> = _streamingReply.asStateFlow()

    private val _lastAssistantReply = MutableStateFlow("Assalam-o-Alaikum! Main Aladeen hoon. Aapki kya madad kar sakta hoon?")
    val lastAssistantReply: StateFlow<String> = _lastAssistantReply.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _weatherState = MutableStateFlow<DataUiState<WeatherReport>>(DataUiState.Loading)
    val weatherState: StateFlow<DataUiState<WeatherReport>> = _weatherState.asStateFlow()

    private val _newsState = MutableStateFlow<DataUiState<List<NewsHeadline>>>(DataUiState.Loading)
    val newsState: StateFlow<DataUiState<List<NewsHeadline>>> = _newsState.asStateFlow()

    private val _batterySnapshot = MutableStateFlow(deviceController.getBatteryInfo())
    val batterySnapshot: StateFlow<BatterySnapshot> = _batterySnapshot.asStateFlow()

    private val _isOnline = MutableStateFlow(deviceController.isOnline())
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val _flashlightOn = MutableStateFlow(false)
    val flashlightOn: StateFlow<Boolean> = _flashlightOn.asStateFlow()

    private val _mediaVolume = MutableStateFlow(deviceController.getMediaVolumePercent())
    val mediaVolume: StateFlow<Int> = _mediaVolume.asStateFlow()

    private val _contacts = MutableStateFlow<List<DeviceContact>>(emptyList())
    val contacts: StateFlow<List<DeviceContact>> = _contacts.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppItem>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppItem>> = _installedApps.asStateFlow()

    private val _permissionsList = MutableStateFlow(deviceController.getPermissionsDashboard())
    val permissionsList: StateFlow<List<PermissionStatusItem>> = _permissionsList.asStateFlow()

    private val _pendingSensitiveAction = MutableStateFlow<PendingSensitiveAction?>(null)
    val pendingSensitiveAction: StateFlow<PendingSensitiveAction?> = _pendingSensitiveAction.asStateFlow()

    private val _elevenLabsKeyConfigured = MutableStateFlow(secureKeyStore.getElevenLabsApiKey().isNotBlank())
    val elevenLabsKeyConfigured: StateFlow<Boolean> = _elevenLabsKeyConfigured.asStateFlow()

    private val _voiceCloneBusy = MutableStateFlow(false)
    val voiceCloneBusy: StateFlow<Boolean> = _voiceCloneBusy.asStateFlow()

    private val _wakeWordLoopActive = MutableStateFlow(false)
    val wakeWordLoopActive: StateFlow<Boolean> = _wakeWordLoopActive.asStateFlow()

    private val _musicPlaylist = MutableStateFlow(
        listOf(
            MusicTrack("ambient_1", "Cosmic Focus Aura", "Aladeen Synth", null, 220.0),
            MusicTrack("ambient_2", "Neon Midnight Drift", "Aladeen Synth", null, 261.63),
            MusicTrack("ambient_3", "Deep Space Calm", "Aladeen Synth", null, 196.0)
        )
    )
    val musicPlaylist: StateFlow<List<MusicTrack>> = _musicPlaylist.asStateFlow()

    private val _currentTrackIndex = MutableStateFlow(0)
    val currentTrackIndex: StateFlow<Int> = _currentTrackIndex.asStateFlow()

    private var timerTickerJob: Job? = null

    init {
        viewModelScope.launch {
            firestoreRepo.ensureUserProfile(initialDisplayName)
        }
        refreshSystemTelemetry()
        refreshWeather()
        refreshNews()
        startSystemPulse()
    }

    private fun startSystemPulse() {
        timerTickerJob = viewModelScope.launch {
            while (isActive) {
                _batterySnapshot.value = deviceController.getBatteryInfo()
                _isOnline.value = deviceController.isOnline() && !localPrefs.value.offlineModeForced
                delay(15_000L)
            }
        }
    }

    fun refreshSystemTelemetry() {
        _batterySnapshot.value = deviceController.getBatteryInfo()
        _isOnline.value = deviceController.isOnline() && !localPrefs.value.offlineModeForced
        _mediaVolume.value = deviceController.getMediaVolumePercent()
        _permissionsList.value = deviceController.getPermissionsDashboard()
        _installedApps.value = deviceController.getQuickLaunchableApps()
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun showBanner(msg: String) {
        _statusBanner.value = msg
    }

    fun currentProfileOrDefault(): UserProfile {
        val state = userProfileState.value
        return (state as? DataUiState.Success)?.data ?: UserProfile(
            userId = currentUserId,
            displayName = initialDisplayName
        )
    }

    // --- Weather & News ---
    fun refreshWeather(cityOverride: String? = null) {
        viewModelScope.launch {
            _weatherState.value = DataUiState.Loading
            val coords = if (cityOverride.isNullOrBlank()) deviceController.getLastKnownCoords() else null
            val result = if (coords != null) {
                internetRepo.fetchWeatherByCoords(coords.first, coords.second, localPrefs.value.preferredWeatherCity)
            } else {
                val targetCity = cityOverride ?: localPrefs.value.preferredWeatherCity
                if (!cityOverride.isNullOrBlank()) prefs.setPreferredWeatherCity(cityOverride)
                internetRepo.fetchWeatherByCity(targetCity)
            }
            _weatherState.value = result.fold(
                onSuccess = { DataUiState.Success(it) },
                onFailure = { DataUiState.Error(it.localizedMessage ?: "Weather unavailable offline") }
            )
        }
    }

    fun refreshNews() {
        viewModelScope.launch {
            _newsState.value = DataUiState.Loading
            val res = internetRepo.fetchNewsHeadlines()
            _newsState.value = res.fold(
                onSuccess = { DataUiState.Success(it) },
                onFailure = { DataUiState.Error(it.localizedMessage ?: "News unavailable offline") }
            )
        }
    }

    suspend fun convertCurrency(amount: Double, from: String, to: String): Result<Double> {
        return internetRepo.convertCurrency(amount, from, to)
    }

    fun evaluateCalculator(expr: String): Result<Double> = internetRepo.evaluateMathExpression(expr)

    // --- Conversations & Gemini AI + Offline Fallback ---
    fun selectConversation(convId: String?) {
        _activeConversationId.value = convId
    }

    fun startNewConversation() {
        _activeConversationId.value = null
        _streamingReply.value = ""
    }

    fun sendChatPrompt(
        userText: String,
        imageUri: Uri? = null,
        speakReply: Boolean = false
    ) {
        val clean = userText.trim()
        if (clean.isEmpty() && imageUri == null) return

        viewModelScope.launch {
            _isThinking.value = true
            _streamingReply.value = ""

            val profile = currentProfileOrDefault()
            val memories = (memoriesState.value as? DataUiState.Success)?.data ?: emptyList()
            val online = deviceController.isOnline() && !localPrefs.value.offlineModeForced

            // Ensure conversation exists when online
            var convId = _activeConversationId.value
            if (convId == null && online) {
                val created = firestoreRepo.createConversation(
                    title = clean.ifEmpty { "Image Query" }.take(40),
                    preview = clean.take(120),
                    language = profile.language
                )
                convId = created.getOrNull()
                if (convId != null) _activeConversationId.value = convId
            }

            if (convId != null) {
                firestoreRepo.appendMessage(
                    convId,
                    ChatMessage(role = "user", text = clean.ifEmpty { "[Image attached]" }),
                    conversationTitle = if (activeMessages.value.isEmpty()) clean.take(40) else null
                )
            }

            if (!online) {
                val offlineResult = processOfflineCommand(clean)
                _isThinking.value = false
                _lastAssistantReply.value = offlineResult
                _streamingReply.value = offlineResult
                if (speakReply) speakText(offlineResult)
                return@launch
            }

            try {
                val bitmap = imageUri?.let { loadBitmap(it) }
                val intent = if (clean.isNotEmpty()) geminiRepo.detectActionIntent(clean) else AssistantActionIntent()
                val actionOutcome = executeAssistantIntent(intent)

                val currentWeather = (_weatherState.value as? DataUiState.Success)?.data
                val reply = geminiRepo.streamChatReply(
                    userMessage = clean.ifEmpty { "Please analyze this image." },
                    historyMessages = activeMessages.value,
                    profile = profile,
                    memories = memories,
                    imageBitmap = bitmap,
                    extraContext = actionOutcome.contextSummary,
                    onPartialText = { partial ->
                        _streamingReply.value = partial
                    }
                )

                val finalReply = reply.ifBlank { actionOutcome.contextSummary ?: "Main samajh gaya hoon." }
                _lastAssistantReply.value = finalReply
                _streamingReply.value = ""

                if (convId != null) {
                    val includeWeather = intent.actionType == "WEATHER_CITY" && currentWeather != null
                    firestoreRepo.appendMessage(
                        convId,
                        ChatMessage(
                            role = "assistant",
                            text = finalReply,
                            actionTag = intent.actionType.takeIf { it != "NONE" },
                            weatherCity = if (includeWeather) currentWeather?.city else null,
                            weatherTempC = if (includeWeather) currentWeather?.temperatureC else null,
                            weatherCondition = if (includeWeather) currentWeather?.condition else null
                        )
                    )
                }

                if (speakReply) speakText(finalReply)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat error", e)
                val errText = "AI error: ${e.localizedMessage ?: "Unable to reach Gemini"}"
                _lastAssistantReply.value = errText
                _statusBanner.value = errText
                _streamingReply.value = ""
            } finally {
                _isThinking.value = false
            }
        }
    }

    private data class ActionExecutionResult(val contextSummary: String? = null)

    private suspend fun executeAssistantIntent(intent: AssistantActionIntent): ActionExecutionResult {
        return when (intent.actionType) {
            "FLASHLIGHT_ON" -> {
                toggleFlashlight(true)
                ActionExecutionResult("Flashlight turned ON.")
            }
            "FLASHLIGHT_OFF" -> {
                toggleFlashlight(false)
                ActionExecutionResult("Flashlight turned OFF.")
            }
            "OPEN_CAMERA" -> {
                val ok = deviceController.openCamera()
                ActionExecutionResult(if (ok) "Camera opened." else "No camera app found.")
            }
            "OPEN_WIFI" -> {
                deviceController.openWifiSettings()
                ActionExecutionResult("Wi-Fi settings opened.")
            }
            "OPEN_BLUETOOTH" -> {
                deviceController.openBluetoothSettings()
                ActionExecutionResult("Bluetooth settings opened.")
            }
            "OPEN_SETTINGS" -> {
                deviceController.openSystemSettings()
                ActionExecutionResult("Android Settings opened.")
            }
            "SET_VOLUME" -> {
                val pct = intent.numberValue.coerceIn(0, 100)
                setMediaVolume(pct)
                ActionExecutionResult("Media volume set to $pct%.")
            }
            "WEATHER_CITY" -> {
                val city = intent.target.ifBlank { localPrefs.value.preferredWeatherCity }
                val report = internetRepo.fetchWeatherByCity(city).getOrNull()
                if (report != null) {
                    _weatherState.value = DataUiState.Success(report)
                    ActionExecutionResult(
                        "Live weather for ${report.city}: ${report.temperatureC}°C, ${report.condition}, humidity ${report.humidityPercent}%, wind ${report.windKmh} km/h."
                    )
                } else {
                    ActionExecutionResult("Could not fetch live weather for $city.")
                }
            }
            "REMINDER_CREATE" -> {
                val title = intent.target.ifBlank { "Aladeen Reminder" }
                val trigger = System.currentTimeMillis() + (intent.numberValue.coerceAtLeast(15) * 60_000L)
                createReminder(title = title, details = intent.param, kind = "REMINDER", triggerAtMillis = trigger)
                ActionExecutionResult("Reminder '$title' created and scheduled.")
            }
            "ALARM_CREATE" -> {
                val title = intent.target.ifBlank { "Aladeen Alarm" }
                val trigger = System.currentTimeMillis() + (intent.numberValue.coerceAtLeast(1) * 60_000L)
                createLocalTimerOrAlarm(title, "ALARM", trigger, 0)
                ActionExecutionResult("Alarm '$title' scheduled.")
            }
            "TIMER_CREATE" -> {
                val mins = intent.numberValue.coerceAtLeast(1)
                val trigger = System.currentTimeMillis() + mins * 60_000L
                createLocalTimerOrAlarm(intent.target.ifBlank { "$mins min Timer" }, "TIMER", trigger, mins * 60)
                ActionExecutionResult("Timer for $mins minute(s) started.")
            }
            "SMART_DEVICE_TOGGLE" -> {
                val devices = (smartDevicesState.value as? DataUiState.Success)?.data ?: emptyList()
                val match = devices.firstOrNull {
                    it.name.contains(intent.target, ignoreCase = true) ||
                        it.deviceType.contains(intent.target, ignoreCase = true)
                }
                if (match != null) {
                    val on = !intent.param.equals("OFF", ignoreCase = true)
                    toggleSmartDevice(match, on, if (intent.numberValue > 0) intent.numberValue.toLong() else match.level)
                    ActionExecutionResult("${match.name} set to ${if (on) "ON" else "OFF"}.")
                } else ActionExecutionResult("No matching smart home device '${intent.target}' found.")
            }
            "SEARCH_GOOGLE" -> {
                deviceController.searchGoogle(intent.target)
                ActionExecutionResult("Opened Google Search for '${intent.target}'.")
            }
            "SEARCH_YOUTUBE" -> {
                deviceController.searchYouTube(intent.target)
                ActionExecutionResult("Opened YouTube Search for '${intent.target}'.")
            }
            "OPEN_MAPS" -> {
                deviceController.openMaps(intent.target)
                ActionExecutionResult("Opened Maps for '${intent.target}'.")
            }
            "OPEN_WHATSAPP" -> {
                deviceController.openWhatsApp(intent.target, intent.param)
                ActionExecutionResult("Opened WhatsApp draft.")
            }
            "CALL_CONTACT" -> {
                val matches = deviceController.searchContacts(intent.target)
                val phone = matches.firstOrNull()?.phoneNumber ?: intent.target.filter { it.isDigit() || it == '+' }
                if (phone.isNotBlank()) {
                    _pendingSensitiveAction.value = PendingSensitiveAction.Call(
                        name = matches.firstOrNull()?.name ?: intent.target,
                        phoneNumber = phone
                    )
                    ActionExecutionResult("Requested user confirmation to call ${matches.firstOrNull()?.name ?: phone}.")
                } else {
                    ActionExecutionResult("Could not find a phone number for '${intent.target}'.")
                }
            }
            "SMS_DRAFT" -> {
                val matches = deviceController.searchContacts(intent.target)
                val phone = matches.firstOrNull()?.phoneNumber ?: intent.target.filter { it.isDigit() || it == '+' }
                if (phone.isNotBlank()) {
                    _pendingSensitiveAction.value = PendingSensitiveAction.Sms(
                        name = matches.firstOrNull()?.name ?: intent.target,
                        phoneNumber = phone,
                        message = intent.param.ifBlank { "Assalam-o-Alaikum!" }
                    )
                    ActionExecutionResult("Requested user confirmation to send SMS.")
                } else {
                    ActionExecutionResult("Could not find recipient phone number for SMS.")
                }
            }
            "SAVE_MEMORY" -> {
                val contentText = intent.param.ifBlank { intent.target }
                if (contentText.isNotBlank()) {
                    firestoreRepo.addMemory(
                        title = intent.target.ifBlank { "Remembered Fact" },
                        content = contentText,
                        category = "FACT",
                        approved = true
                    )
                }
                ActionExecutionResult("Saved to AI Memory: $contentText")
            }
            else -> ActionExecutionResult(null)
        }
    }

    private suspend fun processOfflineCommand(input: String): String {
        val lower = input.lowercase()
        return when {
            "flashlight" in lower || "torch" in lower -> {
                val turnOn = "off" !in lower && "band" !in lower
                toggleFlashlight(turnOn)
                if (turnOn) "Offline Mode: Flashlight ON kar di hai." else "Offline Mode: Flashlight OFF kar di hai."
            }
            "wifi" in lower -> {
                deviceController.openWifiSettings()
                "Offline Mode: Wi-Fi settings open kar di hain."
            }
            "bluetooth" in lower -> {
                deviceController.openBluetoothSettings()
                "Offline Mode: Bluetooth settings open kar di hain."
            }
            "camera" in lower -> {
                deviceController.openCamera()
                "Offline Mode: Camera open kar diya hai."
            }
            "settings" in lower -> {
                deviceController.openSystemSettings()
                "Offline Mode: Android Settings open kar di hain."
            }
            "timer" in lower -> {
                val mins = Regex("\\d+").find(lower)?.value?.toIntOrNull() ?: 5
                createLocalTimerOrAlarm("$mins Min Offline Timer", "TIMER", System.currentTimeMillis() + mins * 60_000L, mins * 60)
                "Offline Mode: $mins minute ka timer set kar diya hai."
            }
            "alarm" in lower -> {
                createLocalTimerOrAlarm("Offline Alarm", "ALARM", System.currentTimeMillis() + 10 * 60_000L, 0)
                "Offline Mode: 10 minutes baad ka local alarm set kar diya hai."
            }
            "note" in lower || "likho" in lower -> {
                saveOfflineNote("Quick Offline Note", input)
                "Offline Mode: Aapka note local storage mein save ho gaya hai."
            }
            Regex("[0-9+\\-*/().]+").matches(lower.replace(" ", "")) -> {
                val res = internetRepo.evaluateMathExpression(lower)
                res.fold(
                    onSuccess = { "Offline Calculator result: $it" },
                    onFailure = { "Invalid math expression." }
                )
            }
            else -> {
                "Abhi Offline Mode active hai. Gemini AI conversation, Weather, News, aur ElevenLabs Voice Cloning ke liye internet zaroori hai. Offline mein aap Alarms, Timers, Local Notes, Flashlight, Volume, Camera, aur Settings control kar sakte hain."
            }
        }
    }

    private suspend fun loadBitmap(uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val raw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                ImageDecoder.decodeBitmap(ImageDecoder.createSource(appContext.contentResolver, uri))
            } else {
                @Suppress("DEPRECATION")
                MediaStore.Images.Media.getBitmap(appContext.contentResolver, uri)
            }
            // Keep well below 20MB inline payload limit
            val maxDim = 1024
            val scale = minOf(1f, maxDim.toFloat() / maxOf(raw.width, raw.height).coerceAtLeast(1))
            if (scale < 1f) {
                Bitmap.createScaledBitmap(raw, (raw.width * scale).toInt(), (raw.height * scale).toInt(), true)
            } else raw
        } catch (e: Exception) {
            Log.w(TAG, "Failed to decode bitmap", e)
            null
        }
    }

    // --- Speech Recognition & Voice Synthesis ---
    fun startVoiceListening(onRecognizedPrompt: ((String) -> Unit)? = null) {
        val profile = currentProfileOrDefault()
        voiceEngine.startSpeechRecognition(
            language = profile.language,
            onResult = { transcript ->
                val wake = profile.wakeWord.lowercase()
                val cleaned = transcript.lowercase().removePrefix(wake).trim().ifEmpty { transcript }
                if (onRecognizedPrompt != null) {
                    onRecognizedPrompt(cleaned)
                } else {
                    sendChatPrompt(cleaned, speakReply = true)
                }
            },
            onError = { msg ->
                _statusBanner.value = msg
            }
        )
    }

    fun toggleWakeWordLoop() {
        val next = !_wakeWordLoopActive.value
        _wakeWordLoopActive.value = next
        if (next) {
            runContinuousWakeCycle()
        } else {
            voiceEngine.stopSpeechRecognition()
        }
    }

    private fun runContinuousWakeCycle() {
        if (!_wakeWordLoopActive.value) return
        val profile = currentProfileOrDefault()
        voiceEngine.startSpeechRecognition(
            language = profile.language,
            onResult = { transcript ->
                val wake = profile.wakeWord.lowercase()
                val lower = transcript.lowercase()
                if (lower.contains(wake) || lower.contains("aladeen")) {
                    val command = lower.substringAfter(wake).ifBlank {
                        lower.substringAfter("aladeen")
                    }.trim()
                    if (command.isNotBlank()) {
                        sendChatPrompt(command, speakReply = true)
                    } else {
                        speakText("Ji, main sun raha hoon. Boliye!")
                    }
                }
                if (_wakeWordLoopActive.value) {
                    viewModelScope.launch {
                        delay(800)
                        runContinuousWakeCycle()
                    }
                }
            },
            onError = {
                if (_wakeWordLoopActive.value) {
                    viewModelScope.launch {
                        delay(1200)
                        runContinuousWakeCycle()
                    }
                }
            }
        )
    }

    fun speakText(text: String) {
        val profile = currentProfileOrDefault()
        val apiKey = secureKeyStore.getElevenLabsApiKey()
        if (profile.useClonedVoice && profile.selectedVoiceId != "default_tts" && apiKey.isNotBlank()) {
            viewModelScope.launch {
                val outFile = File(appContext.cacheDir, "cloned_reply_${System.currentTimeMillis()}.mp3")
                val res = elevenLabsRepo.synthesizeSpeech(apiKey, profile.selectedVoiceId, text, outFile)
                res.fold(
                    onSuccess = { file ->
                        voiceEngine.playAudioFile(
                            file = file,
                            speed = profile.voiceSpeed.toFloat(),
                            pitch = profile.voicePitch.toFloat()
                        )
                    },
                    onFailure = { err ->
                        _statusBanner.value = "Cloned voice fallback to device TTS: ${err.message}"
                        voiceEngine.speakWithSystemTts(
                            text = text,
                            language = profile.language,
                            speed = profile.voiceSpeed.toFloat(),
                            pitch = profile.voicePitch.toFloat()
                        )
                    }
                )
            }
        } else {
            voiceEngine.speakWithSystemTts(
                text = text,
                language = profile.language,
                speed = profile.voiceSpeed.toFloat(),
                pitch = profile.voicePitch.toFloat()
            )
        }
    }

    // --- Personal Voice Cloning Studio ---
    fun startRecordingVoiceSample(label: String) {
        val res = voiceEngine.startRecordingSample(label)
        res.onFailure { _statusBanner.value = it.localizedMessage ?: "Recording failed" }
    }

    fun stopAndSaveVoiceSample(label: String) {
        val result = voiceEngine.stopRecordingSample()
        if (result == null) {
            _statusBanner.value = "No valid audio recorded."
            return
        }
        val (file, secs) = result
        viewModelScope.launch {
            dao.insertVoiceSample(
                LocalVoiceSampleEntity(
                    label = label.ifBlank { "Sample ${localVoiceSamples.value.size + 1}" },
                    filePath = file.absolutePath,
                    durationSec = secs
                )
            )
            _statusBanner.value = "Voice sample saved (${secs}s)."
        }
    }

    fun importVoiceSampleUri(uri: Uri) {
        viewModelScope.launch {
            val res = voiceEngine.copyUriToVoiceSample(uri)
            res.fold(
                onSuccess = { file ->
                    dao.insertVoiceSample(
                        LocalVoiceSampleEntity(
                            label = "Uploaded Audio",
                            filePath = file.absolutePath,
                            durationSec = 10
                        )
                    )
                    _statusBanner.value = "Audio file imported to Voice Studio."
                },
                onFailure = { _statusBanner.value = it.localizedMessage ?: "Failed to import audio" }
            )
        }
    }

    fun deleteVoiceSample(sample: LocalVoiceSampleEntity) {
        viewModelScope.launch {
            runCatching { File(sample.filePath).delete() }
            dao.deleteVoiceSample(sample.id)
        }
    }

    fun clonePersonalVoice(voiceName: String, consentGranted: Boolean) {
        if (!consentGranted) {
            _statusBanner.value = "Explicit voice recording consent is required before uploading."
            return
        }
        val apiKey = secureKeyStore.getElevenLabsApiKey()
        if (apiKey.isBlank()) {
            _statusBanner.value = "Configure your ElevenLabs API key in API Configuration first."
            return
        }
        val samples = localVoiceSamples.value.map { File(it.filePath) }.filter { it.exists() }
        if (samples.isEmpty()) {
            _statusBanner.value = "Record or upload at least one voice sample first."
            return
        }

        viewModelScope.launch {
            _voiceCloneBusy.value = true
            prefs.setVoiceRecordingConsent(true)
            val result = elevenLabsRepo.cloneVoice(
                apiKey = apiKey,
                voiceName = voiceName,
                description = "Personal voice model for ${currentProfileOrDefault().displayName}",
                sampleFiles = samples
            )
            result.fold(
                onSuccess = { externalVoiceId ->
                    val profile = VoiceProfile(
                        name = voiceName.ifBlank { "My Cloned Voice" },
                        provider = "ElevenLabs",
                        externalVoiceId = externalVoiceId,
                        sampleCount = samples.size.toLong(),
                        status = "READY",
                        consentGranted = true
                    )
                    firestoreRepo.saveVoiceProfile(profile)
                    selectVoice(externalVoiceId, profile.name, useCloned = true)
                    _statusBanner.value = "Voice model created and activated!"
                },
                onFailure = { err ->
                    _statusBanner.value = err.localizedMessage ?: "Voice cloning failed."
                }
            )
            _voiceCloneBusy.value = false
        }
    }

    fun updateExistingClonedVoice(voiceProfile: VoiceProfile) {
        val apiKey = secureKeyStore.getElevenLabsApiKey()
        val samples = localVoiceSamples.value.map { File(it.filePath) }.filter { it.exists() }
        if (apiKey.isBlank() || samples.isEmpty()) {
            _statusBanner.value = "API key and at least one local sample are required."
            return
        }
        viewModelScope.launch {
            _voiceCloneBusy.value = true
            val res = elevenLabsRepo.addSamplesToVoice(apiKey, voiceProfile.externalVoiceId, voiceProfile.name, samples)
            res.fold(
                onSuccess = {
                    firestoreRepo.updateVoiceProfile(voiceProfile.id, samples.size.toLong())
                    _statusBanner.value = "Cloned voice updated with ${samples.size} samples."
                },
                onFailure = { _statusBanner.value = it.localizedMessage ?: "Failed to update voice." }
            )
            _voiceCloneBusy.value = false
        }
    }

    fun deleteClonedVoice(voiceProfile: VoiceProfile) {
        viewModelScope.launch {
            _voiceCloneBusy.value = true
            val apiKey = secureKeyStore.getElevenLabsApiKey()
            if (apiKey.isNotBlank()) {
                elevenLabsRepo.deleteVoice(apiKey, voiceProfile.externalVoiceId)
            }
            firestoreRepo.deleteVoiceProfile(voiceProfile.id)
            if (currentProfileOrDefault().selectedVoiceId == voiceProfile.externalVoiceId) {
                selectVoice("default_tts", "Aladeen Original", useCloned = false)
            }
            _voiceCloneBusy.value = false
            _statusBanner.value = "Voice model deleted."
        }
    }

    fun previewVoiceProfile(voiceProfile: VoiceProfile, sampleText: String) {
        val apiKey = secureKeyStore.getElevenLabsApiKey()
        if (apiKey.isBlank()) {
            _statusBanner.value = "Add ElevenLabs API key in API Configuration to preview cloned voice."
            return
        }
        viewModelScope.launch {
            val outFile = File(appContext.cacheDir, "preview_${voiceProfile.externalVoiceId}.mp3")
            val res = elevenLabsRepo.synthesizeSpeech(apiKey, voiceProfile.externalVoiceId, sampleText, outFile)
            res.fold(
                onSuccess = { file ->
                    val p = currentProfileOrDefault()
                    voiceEngine.playAudioFile(file, p.voiceSpeed.toFloat(), p.voicePitch.toFloat())
                },
                onFailure = { _statusBanner.value = it.localizedMessage ?: "Preview failed" }
            )
        }
    }

    fun selectVoice(voiceId: String, voiceName: String, useCloned: Boolean) {
        viewModelScope.launch {
            firestoreRepo.updateUserProfile(
                mapOf(
                    "selectedVoiceId" to voiceId,
                    "selectedVoiceName" to voiceName,
                    "useClonedVoice" to useCloned
                )
            )
        }
    }

    // --- Device Control & Sensitive Actions ---
    fun toggleFlashlight(enable: Boolean) {
        val res = deviceController.setFlashlight(enable)
        res.fold(
            onSuccess = { _flashlightOn.value = it },
            onFailure = { _statusBanner.value = it.localizedMessage ?: "Flashlight unavailable" }
        )
    }

    fun setMediaVolume(percent: Int) {
        deviceController.setMediaVolumePercent(percent)
        _mediaVolume.value = percent.coerceIn(0, 100)
    }

    fun loadContacts(query: String) {
        _contacts.value = deviceController.searchContacts(query)
    }

    fun requestCallConfirmation(name: String, phone: String) {
        if (localPrefs.value.requireConfirmationForCallsSms) {
            _pendingSensitiveAction.value = PendingSensitiveAction.Call(name, phone)
        } else {
            confirmSensitiveAction()
        }
    }

    fun requestSmsConfirmation(name: String, phone: String, message: String) {
        if (localPrefs.value.requireConfirmationForCallsSms) {
            _pendingSensitiveAction.value = PendingSensitiveAction.Sms(name, phone, message)
        } else {
            val res = deviceController.sendSms(phone, message)
            _statusBanner.value = res.getOrElse { it.localizedMessage ?: "Failed" }
        }
    }

    fun confirmSensitiveAction() {
        val pending = _pendingSensitiveAction.value ?: return
        _pendingSensitiveAction.value = null
        val res = when (pending) {
            is PendingSensitiveAction.Call -> deviceController.placeCall(pending.phoneNumber)
            is PendingSensitiveAction.Sms -> deviceController.sendSms(pending.phoneNumber, pending.message)
        }
        _statusBanner.value = res.getOrElse { it.localizedMessage ?: "Action failed" }
    }

    fun dismissSensitiveAction() {
        _pendingSensitiveAction.value = null
    }

    // --- Smart Home ---
    fun toggleSmartDevice(device: SmartDevice, powerOn: Boolean, level: Long) {
        viewModelScope.launch {
            firestoreRepo.updateSmartDeviceState(device.id, powerOn, level)
            val targetUrl = device.webhookUrl.ifBlank { localPrefs.value.smartHomeWebhookBaseUrl }
            if (targetUrl.isNotBlank()) {
                val res = internetRepo.triggerSmartHomeWebhook(
                    webhookUrl = targetUrl,
                    bearerToken = secureKeyStore.getSmartHomeToken(),
                    deviceName = device.name,
                    deviceType = device.deviceType,
                    powerOn = powerOn,
                    level = level.toInt()
                )
                res.onFailure {
                    _statusBanner.value = "Updated locally; webhook failed: ${it.message}"
                }
            }
        }
    }

    fun addSmartDevice(name: String, room: String, type: String, webhook: String) {
        viewModelScope.launch {
            firestoreRepo.addSmartDevice(
                SmartDevice(name = name, room = room, deviceType = type, powerOn = false, level = 50L, webhookUrl = webhook)
            )
        }
    }

    // --- Reminders, Calendar, Timers & Offline Notes ---
    fun createReminder(
        title: String,
        details: String,
        kind: String,
        triggerAtMillis: Long,
        recurrence: String = "NONE"
    ) {
        viewModelScope.launch {
            val res = firestoreRepo.addReminder(
                ReminderItem(
                    title = title,
                    details = details,
                    kind = kind,
                    triggerAtMillis = triggerAtMillis,
                    recurrence = recurrence
                )
            )
            res.onSuccess { docId ->
                if (kind in listOf("REMINDER", "ALARM", "EVENT") && triggerAtMillis > System.currentTimeMillis()) {
                    alarmScheduler.scheduleNotification(docId.hashCode(), triggerAtMillis, title, details.ifBlank { "Aladeen $kind" })
                }
                _statusBanner.value = "$kind set successfully!"
            }.onFailure { err ->
                // Save offline fallback note if Firestore unavailable
                dao.insertOfflineNote(OfflineNoteEntity(title = title, body = details))
                _statusBanner.value = "Saved offline (${err.localizedMessage})"
            }
        }
    }

    fun toggleReminderDone(item: ReminderItem) {
        viewModelScope.launch {
            firestoreRepo.toggleReminderCompleted(item.id, !item.completed)
        }
    }

    fun deleteReminder(item: ReminderItem) {
        viewModelScope.launch {
            alarmScheduler.cancelNotification(item.id.hashCode())
            firestoreRepo.deleteReminder(item.id)
        }
    }

    fun createLocalTimerOrAlarm(label: String, kind: String, triggerAtMillis: Long, durationSec: Int) {
        viewModelScope.launch {
            val rowId = dao.insertTimerAlarm(
                LocalTimerAlarmEntity(
                    label = label,
                    kind = kind,
                    triggerAtMillis = triggerAtMillis,
                    durationSeconds = durationSec,
                    active = true
                )
            )
            alarmScheduler.scheduleNotification(
                id = (rowId + 10_000).toInt(),
                triggerAtMillis = triggerAtMillis,
                title = label,
                body = "Aladeen $kind finished!"
            )
            _statusBanner.value = "$label scheduled."
        }
    }

    fun deleteLocalTimerAlarm(item: LocalTimerAlarmEntity) {
        viewModelScope.launch {
            alarmScheduler.cancelNotification((item.id + 10_000).toInt())
            dao.deleteTimerAlarm(item.id)
        }
    }

    fun saveOfflineNote(title: String, body: String) {
        viewModelScope.launch {
            dao.insertOfflineNote(OfflineNoteEntity(title = title.ifBlank { "Note" }, body = body))
            _statusBanner.value = "Note saved locally."
        }
    }

    fun deleteOfflineNote(id: Long) {
        viewModelScope.launch { dao.deleteOfflineNote(id) }
    }

    // --- Memory & Conversation History ---
    fun addMemory(title: String, content: String, category: String) {
        viewModelScope.launch {
            firestoreRepo.addMemory(title, content, category, approved = true)
        }
    }

    fun toggleMemory(item: MemoryItem) {
        viewModelScope.launch {
            firestoreRepo.toggleMemoryApproved(item.id, !item.approved)
        }
    }

    fun deleteMemory(memoryId: String) {
        viewModelScope.launch {
            firestoreRepo.deleteMemory(memoryId)
        }
    }

    fun deleteConversation(convId: String) {
        viewModelScope.launch {
            if (_activeConversationId.value == convId) _activeConversationId.value = null
            firestoreRepo.deleteConversation(convId)
        }
    }

    // --- Music Player ---
    fun playTrack(index: Int) {
        val list = _musicPlaylist.value
        if (list.isEmpty()) return
        val safeIdx = index.coerceIn(0, list.lastIndex)
        _currentTrackIndex.value = safeIdx
        val track = list[safeIdx]
        if (track.uri != null) {
            voiceEngine.playMusicUri(track.uri)
        } else {
            voiceEngine.playAmbientFocusTone(track.frequencyHz)
        }
    }

    fun addLocalMusicUri(uri: Uri, title: String) {
        val updated = _musicPlaylist.value + MusicTrack(
            id = "local_${System.currentTimeMillis()}",
            title = title.ifBlank { "Local Audio Track" },
            artist = "Device Audio",
            uri = uri
        )
        _musicPlaylist.value = updated
        playTrack(updated.lastIndex)
    }

    // --- Settings, API Keys & Privacy ---
    fun updateAssistantSettings(fields: Map<String, Any>) {
        viewModelScope.launch {
            firestoreRepo.updateUserProfile(fields)
            _statusBanner.value = "Settings updated."
        }
    }

    fun saveApiConfig(elevenLabsKey: String, smartHomeUrl: String, smartHomeToken: String) {
        viewModelScope.launch {
            secureKeyStore.setElevenLabsApiKey(elevenLabsKey)
            secureKeyStore.setSmartHomeToken(smartHomeToken)
            prefs.setSmartHomeWebhookBaseUrl(smartHomeUrl)
            _elevenLabsKeyConfigured.value = secureKeyStore.getElevenLabsApiKey().isNotBlank()
            _statusBanner.value = "API configuration saved securely."
        }
    }

    fun saveElevenLabsApiKey(elevenLabsKey: String) {
        viewModelScope.launch {
            secureKeyStore.setElevenLabsApiKey(elevenLabsKey)
            _elevenLabsKeyConfigured.value = secureKeyStore.getElevenLabsApiKey().isNotBlank()
            _statusBanner.value = if (_elevenLabsKeyConfigured.value) {
                "ElevenLabs API key encrypted and saved."
            } else {
                "ElevenLabs API key cleared."
            }
        }
    }

    fun saveSmartHomeConfig(url: String, token: String?) {
        viewModelScope.launch {
            prefs.setSmartHomeWebhookBaseUrl(url)
            if (token != null) {
                secureKeyStore.setSmartHomeToken(token)
            }
            _statusBanner.value = "Smart Home bridge saved."
        }
    }

    fun getMaskedElevenLabsKey(): String {
        val k = secureKeyStore.getElevenLabsApiKey()
        return if (k.length > 6) "${k.take(4)}••••${k.takeLast(3)}" else if (k.isNotBlank()) "••••" else ""
    }

    fun setOfflineModeForced(forced: Boolean) {
        viewModelScope.launch {
            prefs.setOfflineModeForced(forced)
            _isOnline.value = deviceController.isOnline() && !forced
        }
    }

    fun setRequireConfirmation(required: Boolean) {
        viewModelScope.launch { prefs.setRequireConfirmation(required) }
    }

    fun setVoiceConsent(granted: Boolean) {
        viewModelScope.launch { prefs.setVoiceRecordingConsent(granted) }
    }

    fun deleteAllAccountData(onComplete: () -> Unit) {
        viewModelScope.launch {
            firestoreRepo.deleteAllUserData()
            dao.clearVoiceSamples()
            secureKeyStore.clearAll()
            _elevenLabsKeyConfigured.value = false
            onComplete()
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerTickerJob?.cancel()
        voiceEngine.release()
    }
}
