package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.ui.components.AladeenCrownLogo
import com.example.ui.components.AladeenTopBar
import com.example.ui.components.CosmicSpaceBackground
import com.example.ui.components.NeonGlassCard
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.CosmicPurple
import com.example.ui.theme.CrimsonGlow
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalGold
import com.example.viewmodel.AladeenViewModel
import com.example.viewmodel.DataUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiMemoryScreen(
    vm: AladeenViewModel,
    onBack: () -> Unit
) {
    val profileState by vm.userProfileState.collectAsStateWithLifecycle()
    val profile = (profileState as? DataUiState.Success)?.data ?: vm.currentProfileOrDefault()
    val memoriesState by vm.memoriesState.collectAsStateWithLifecycle()
    val isOnline by vm.isOnline.collectAsStateWithLifecycle()

    var titleInput by remember { mutableStateOf("") }
    var contentInput by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("FACT") }
    var filterCategory by remember { mutableStateOf("ALL") }

    val categories = listOf("PREFERENCE", "FACT", "COMMAND", "CONTEXT")

    CosmicSpaceBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            AladeenTopBar(
                title = "AI Memory",
                subtitle = "Manage what Aladeen remembers",
                isOnline = isOnline,
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
                    .widthIn(max = 580.dp)
                    .align(Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                NeonGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Personal AI Memory", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                            Text(
                                text = "Include approved memories as context in Gemini conversations.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedSilver
                            )
                        }
                        Switch(
                            checked = profile.memoryEnabled,
                            onCheckedChange = { vm.updateAssistantSettings(mapOf("memoryEnabled" to it)) },
                            modifier = Modifier.testTag("memory_enabled_switch")
                        )
                    }
                }

                // Add Memory Card
                NeonGlassCard(modifier = Modifier.fillMaxWidth(), borderColor = NeonCyan.copy(alpha = 0.5f)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Teach Aladeen Something New", style = MaterialTheme.typography.titleMedium, color = NeonCyan, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = titleInput,
                            onValueChange = { titleInput = it },
                            label = { Text("Title (e.g., Tea Preference)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = contentInput,
                            onValueChange = { contentInput = it },
                            label = { Text("Details (e.g., Mujhe kam cheeni wali chai pasand hai)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            categories.forEach { cat ->
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = cat },
                                    label = { Text(cat) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ElectricBlue,
                                        selectedLabelColor = PureWhite
                                    )
                                )
                            }
                        }
                        Button(
                            onClick = {
                                if (contentInput.isNotBlank()) {
                                    vm.addMemory(
                                        title = titleInput.ifBlank { selectedCategory },
                                        content = contentInput.trim(),
                                        category = selectedCategory
                                    )
                                    titleInput = ""
                                    contentInput = ""
                                }
                            },
                            enabled = contentInput.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = CosmicPurple),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("add_memory_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save to AI Memory", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Filter bar
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (listOf("ALL") + categories).forEach { cat ->
                        FilterChip(
                            selected = filterCategory == cat,
                            onClick = { filterCategory = cat },
                            label = { Text(cat) }
                        )
                    }
                }

                when (val state = memoriesState) {
                    is DataUiState.Loading -> {
                        CircularProgressIndicator(color = NeonCyan, modifier = Modifier.align(Alignment.CenterHorizontally))
                    }
                    is DataUiState.Error -> {
                        NeonGlassCard(modifier = Modifier.fillMaxWidth(), borderColor = CrimsonGlow) {
                            Text(state.message, color = CrimsonGlow)
                        }
                    }
                    is DataUiState.Success -> {
                        val filtered = state.data.filter { filterCategory == "ALL" || it.category == filterCategory }
                        if (filtered.isEmpty()) {
                            NeonGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text("No saved memories in this category yet.", color = MutedSilver)
                            }
                        } else {
                            filtered.forEach { item ->
                                NeonGlassCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    borderColor = if (item.approved) EmeraldGlow.copy(alpha = 0.45f) else MutedSilver.copy(alpha = 0.3f)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(item.category, style = MaterialTheme.typography.labelSmall, color = RoyalGold)
                                                Text(
                                                    text = if (item.approved) "Active" else "Paused",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (item.approved) EmeraldGlow else MutedSilver
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(item.title, style = MaterialTheme.typography.titleMedium, color = PureWhite, fontWeight = FontWeight.Bold)
                                            Text(item.content, style = MaterialTheme.typography.bodyMedium, color = MutedSilver)
                                        }
                                        Switch(
                                            checked = item.approved,
                                            onCheckedChange = { vm.toggleMemory(item) }
                                        )
                                        IconButton(
                                            onClick = { vm.deleteMemory(item.id) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Delete memory", tint = CrimsonGlow)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    vm: AladeenViewModel,
    onBack: () -> Unit,
    onOpenVoiceSelection: () -> Unit,
    onOpenApiConfig: () -> Unit,
    onOpenPermissions: () -> Unit
) {
    val profileState by vm.userProfileState.collectAsStateWithLifecycle()
    val profile = (profileState as? DataUiState.Success)?.data ?: vm.currentProfileOrDefault()
    val localPrefs by vm.localPrefs.collectAsStateWithLifecycle()
    val isOnline by vm.isOnline.collectAsStateWithLifecycle()

    var displayName by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    var assistantName by remember(profile.assistantName) { mutableStateOf(profile.assistantName) }
    var wakeWord by remember(profile.wakeWord) { mutableStateOf(profile.wakeWord) }
    var language by remember(profile.language) { mutableStateOf(profile.language) }
    var speakingStyle by remember(profile.speakingStyle) { mutableStateOf(profile.speakingStyle) }
    var personality by remember(profile.personality) { mutableStateOf(profile.personality) }

    CosmicSpaceBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            AladeenTopBar(
                title = "Settings",
                subtitle = "Customize Aladeen persona & modes",
                isOnline = isOnline,
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
                    .widthIn(max = 580.dp)
                    .align(Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                NeonGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Identity & Wake Word", style = MaterialTheme.typography.titleMedium, color = NeonCyan, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { displayName = it },
                            label = { Text("Your Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = assistantName,
                            onValueChange = { assistantName = it },
                            label = { Text("Assistant Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = wakeWord,
                            onValueChange = { wakeWord = it },
                            label = { Text("Wake Word") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                NeonGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Primary Language", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Roman Urdu", "Urdu", "English").forEach { lang ->
                                FilterChip(
                                    selected = language == lang,
                                    onClick = { language = lang },
                                    label = { Text(lang) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Speaking Style", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Friendly", "Professional", "Concise", "Poetic").forEach { style ->
                                FilterChip(
                                    selected = speakingStyle == style,
                                    onClick = { speakingStyle = style },
                                    label = { Text(style) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Personality", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Helpful", "Witty", "Formal", "Coach").forEach { p ->
                                FilterChip(
                                    selected = personality == p,
                                    onClick = { personality = p },
                                    label = { Text(p) }
                                )
                            }
                        }

                        Button(
                            onClick = {
                                vm.updateAssistantSettings(
                                    mapOf(
                                        "displayName" to displayName.trim().ifEmpty { "User" }.take(80),
                                        "assistantName" to assistantName.trim().ifEmpty { "Aladeen" }.take(40),
                                        "wakeWord" to wakeWord.trim().ifEmpty { "Hey Aladeen" }.take(40),
                                        "language" to language,
                                        "speakingStyle" to speakingStyle,
                                        "personality" to personality
                                    )
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CosmicPurple),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("save_settings_button")
                        ) {
                            Text("Save Assistant Profile", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                NeonGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Force Offline Mode", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                            Text("Run Alarms, Timers, Notes, Math & Device Controls locally without network.", style = MaterialTheme.typography.bodyMedium, color = MutedSilver)
                        }
                        Switch(
                            checked = localPrefs.offlineModeForced,
                            onCheckedChange = { vm.setOfflineModeForced(it) },
                            modifier = Modifier.testTag("offline_mode_switch")
                        )
                    }
                }

                NeonGlassCard(modifier = Modifier.fillMaxWidth(), onClick = onOpenVoiceSelection) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = RoyalGold)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Voice Selection & Speed", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                Text(if (profile.useClonedVoice) "Cloned: ${profile.selectedVoiceName}" else "Original TTS", style = MaterialTheme.typography.bodyMedium, color = MutedSilver)
                            }
                        }
                        Text("Open", color = NeonCyan)
                    }
                }

                NeonGlassCard(modifier = Modifier.fillMaxWidth(), onClick = onOpenApiConfig) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Key, contentDescription = null, tint = NeonCyan)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("API Configuration", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                Text("Gemini AI Logic, ElevenLabs & Smart Home URL", style = MaterialTheme.typography.bodyMedium, color = MutedSilver)
                            }
                        }
                        Text("Setup", color = NeonCyan)
                    }
                }

                NeonGlassCard(modifier = Modifier.fillMaxWidth(), onClick = onOpenPermissions) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Security, contentDescription = null, tint = EmeraldGlow)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Permissions Dashboard", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                Text("Mic, Camera, Contacts, Calls, SMS & Location", style = MaterialTheme.typography.bodyMedium, color = MutedSilver)
                            }
                        }
                        Text("Check", color = NeonCyan)
                    }
                }
            }
        }
    }
}

@Composable
fun PrivacySecurityScreen(
    vm: AladeenViewModel,
    onBack: () -> Unit,
    onAccountDeleted: () -> Unit
) {
    val localPrefs by vm.localPrefs.collectAsStateWithLifecycle()
    val isOnline by vm.isOnline.collectAsStateWithLifecycle()
    var showDeleteConfirm by remember { mutableStateOf(false) }

    CosmicSpaceBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            AladeenTopBar(
                title = "Privacy & Security",
                subtitle = "Zero-trust controls & data deletion",
                isOnline = isOnline,
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
                    .widthIn(max = 580.dp)
                    .align(Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                NeonGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Confirm Calls & SMS", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                            Text("Always show confirmation dialog before dialing a call or sending SMS.", style = MaterialTheme.typography.bodyMedium, color = MutedSilver)
                        }
                        Switch(
                            checked = localPrefs.requireConfirmationForCallsSms,
                            onCheckedChange = { vm.setRequireConfirmation(it) }
                        )
                    }
                }

                NeonGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Voice Cloning Consent", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                            Text("Voice samples stay on-device unless you explicitly upload them in Studio.", style = MaterialTheme.typography.bodyMedium, color = MutedSilver)
                        }
                        Switch(
                            checked = localPrefs.voiceRecordingConsentGranted,
                            onCheckedChange = { vm.setVoiceConsent(it) }
                        )
                    }
                }

                NeonGlassCard(modifier = Modifier.fillMaxWidth(), borderColor = NeonCyan.copy(alpha = 0.45f)) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = EmeraldGlow)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("How Your Data Is Protected", style = MaterialTheme.typography.titleMedium, color = PureWhite, fontWeight = FontWeight.Bold)
                        }
                        Text("• Third-party API keys (ElevenLabs, Smart Home tokens) are encrypted using Android Keystore AES-256-GCM.", style = MaterialTheme.typography.bodyMedium, color = MutedSilver)
                        Text("• Cloud memory, chats, reminders, and voice profiles are isolated to your verified Google UID via Firestore security rules.", style = MaterialTheme.typography.bodyMedium, color = MutedSilver)
                        Text("• Voice listening activates only when you tap the mic or enable in-app Wake Word.", style = MaterialTheme.typography.bodyMedium, color = MutedSilver)
                    }
                }

                NeonGlassCard(modifier = Modifier.fillMaxWidth(), borderColor = CrimsonGlow.copy(alpha = 0.7f)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Warning, contentDescription = null, tint = CrimsonGlow)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Danger Zone", style = MaterialTheme.typography.titleMedium, color = CrimsonGlow, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = "Permanently wipe your cloud profile, conversations, AI memories, reminders, smart devices, and local voice samples.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSilver
                        )
                        Button(
                            onClick = { showDeleteConfirm = true },
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonGlow),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("delete_all_data_button")
                        ) {
                            Icon(Icons.Filled.DeleteForever, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Delete All Account Data", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete All Data?") },
            text = { Text("This will permanently remove all saved chats, AI memories, reminders, voice samples, and encrypted API keys.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        vm.deleteAllAccountData(onAccountDeleted)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonGlow)
                ) {
                    Text("Delete Everything")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun UserProfileScreen(
    vm: AladeenViewModel,
    onBack: () -> Unit,
    onOpenMemory: () -> Unit,
    onOpenVoiceStudio: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onLogout: () -> Unit
) {
    val profileState by vm.userProfileState.collectAsStateWithLifecycle()
    val profile = (profileState as? DataUiState.Success)?.data ?: vm.currentProfileOrDefault()
    val memoriesState by vm.memoriesState.collectAsStateWithLifecycle()
    val convsState by vm.conversationsState.collectAsStateWithLifecycle()
    val remindersState by vm.remindersState.collectAsStateWithLifecycle()
    val voicesState by vm.voiceProfilesState.collectAsStateWithLifecycle()
    val isOnline by vm.isOnline.collectAsStateWithLifecycle()

    val memCount = (memoriesState as? DataUiState.Success)?.data?.size ?: 0
    val convCount = (convsState as? DataUiState.Success)?.data?.size ?: 0
    val remCount = (remindersState as? DataUiState.Success)?.data?.size ?: 0
    val voiceCount = (voicesState as? DataUiState.Success)?.data?.size ?: 0

    CosmicSpaceBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            AladeenTopBar(
                title = "User Profile",
                subtitle = "Account & assistant stats",
                isOnline = isOnline,
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
                    .widthIn(max = 580.dp)
                    .align(Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                NeonGlassCard(modifier = Modifier.fillMaxWidth(), borderColor = RoyalGold.copy(alpha = 0.6f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(NeonCyan, CosmicPurple))),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!vm.userPhotoUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = vm.userPhotoUrl,
                                    contentDescription = "Profile photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(66.dp).clip(CircleShape)
                                )
                            } else {
                                Icon(Icons.Filled.Person, contentDescription = null, tint = PureWhite, modifier = Modifier.size(36.dp))
                            }
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AladeenCrownLogo(size = 24.dp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(profile.displayName, style = MaterialTheme.typography.titleLarge, color = PureWhite, fontWeight = FontWeight.Bold)
                            }
                            if (vm.userEmail.isNotBlank()) {
                                Text(vm.userEmail, style = MaterialTheme.typography.bodyMedium, color = MutedSilver)
                            }
                            Text("Language: ${profile.language} • Wake: ${profile.wakeWord}", style = MaterialTheme.typography.labelSmall, color = RoyalGold)
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ProfileStatCard("Chats", "$convCount", Modifier.weight(1f))
                    ProfileStatCard("Memories", "$memCount", Modifier.weight(1f))
                    ProfileStatCard("Tasks", "$remCount", Modifier.weight(1f))
                    ProfileStatCard("Voices", "$voiceCount", Modifier.weight(1f))
                }

                NeonGlassCard(modifier = Modifier.fillMaxWidth(), onClick = onOpenMemory) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Memory, contentDescription = null, tint = NeonCyan)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Manage AI Memory", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                    }
                }

                NeonGlassCard(modifier = Modifier.fillMaxWidth(), onClick = onOpenVoiceStudio) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = RoyalGold)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Voice Cloning Studio", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                    }
                }

                NeonGlassCard(modifier = Modifier.fillMaxWidth(), onClick = onOpenPrivacy) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.PrivacyTip, contentDescription = null, tint = EmeraldGlow)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Privacy & Security", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = onLogout,
                    colors = ButtonDefaults.buttonColors(containerColor = CosmicPurple),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("profile_logout_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sign Out", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ProfileStatCard(label: String, value: String, modifier: Modifier = Modifier) {
    NeonGlassCard(modifier = modifier) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = NeonCyan, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MutedSilver)
        }
    }
}

@Composable
fun ApiConfigScreen(
    vm: AladeenViewModel,
    onBack: () -> Unit
) {
    val elevenLabsConfigured by vm.elevenLabsKeyConfigured.collectAsStateWithLifecycle()
    val localPrefs by vm.localPrefs.collectAsStateWithLifecycle()
    val isOnline by vm.isOnline.collectAsStateWithLifecycle()

    var elevenLabsKeyInput by remember { mutableStateOf("") }
    var showElevenKey by remember { mutableStateOf(false) }

    var smartHomeUrl by remember(localPrefs.smartHomeWebhookBaseUrl) {
        mutableStateOf(localPrefs.smartHomeWebhookBaseUrl)
    }
    var smartHomeTokenInput by remember { mutableStateOf("") }
    var showSmartToken by remember { mutableStateOf(false) }

    CosmicSpaceBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            AladeenTopBar(
                title = "API Configuration",
                subtitle = "Gemini AI, ElevenLabs & Smart Home",
                isOnline = isOnline,
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
                    .widthIn(max = 580.dp)
                    .align(Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Gemini AI Status Card
                NeonGlassCard(modifier = Modifier.fillMaxWidth(), borderColor = EmeraldGlow.copy(alpha = 0.6f)) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = EmeraldGlow)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Google Gemini AI", style = MaterialTheme.typography.titleMedium, color = PureWhite, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = "Connected via Firebase AI Logic & App Check. No manual Gemini API key is required or stored on device.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSilver
                        )
                    }
                }

                // ElevenLabs Voice Cloning Key Card
                NeonGlassCard(modifier = Modifier.fillMaxWidth(), borderColor = RoyalGold.copy(alpha = 0.6f)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = RoyalGold)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("ElevenLabs Voice Cloning", style = MaterialTheme.typography.titleMedium, color = PureWhite, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                text = if (elevenLabsConfigured) "Configured (${vm.getMaskedElevenLabsKey()})" else "Not Set",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (elevenLabsConfigured) EmeraldGlow else AmberGlow
                            )
                        }
                        Text(
                            text = "Encrypted on-device with Android Keystore AES-256-GCM. Instant Voice Cloning requires an ElevenLabs Starter plan (\$5+/mo) or higher.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSilver
                        )
                        OutlinedTextField(
                            value = elevenLabsKeyInput,
                            onValueChange = { elevenLabsKeyInput = it },
                            label = { Text(if (elevenLabsConfigured) "Enter New Key to Replace" else "ElevenLabs API Key") },
                            singleLine = true,
                            visualTransformation = if (showElevenKey) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showElevenKey = !showElevenKey }) {
                                    Icon(
                                        imageVector = if (showElevenKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                        contentDescription = "Toggle key visibility"
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("elevenlabs_key_input")
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    if (elevenLabsKeyInput.isNotBlank()) {
                                        vm.saveElevenLabsApiKey(elevenLabsKeyInput)
                                        elevenLabsKeyInput = ""
                                    }
                                },
                                enabled = elevenLabsKeyInput.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(containerColor = CosmicPurple),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("save_elevenlabs_key_button")
                            ) {
                                Text("Save Key")
                            }
                            if (elevenLabsConfigured) {
                                OutlinedButton(
                                    onClick = { vm.saveElevenLabsApiKey("") },
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("Clear", color = CrimsonGlow)
                                }
                            }
                        }
                    }
                }

                // Smart Home Webhook Configuration
                NeonGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Home, contentDescription = null, tint = NeonCyan)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Smart Home Webhook Bridge", style = MaterialTheme.typography.titleMedium, color = PureWhite, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = "Optional Home Assistant / ESPHome / REST webhook URL called whenever you toggle a smart device.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSilver
                        )
                        OutlinedTextField(
                            value = smartHomeUrl,
                            onValueChange = { smartHomeUrl = it },
                            label = { Text("Webhook Base URL (https://...)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = smartHomeTokenInput,
                            onValueChange = { smartHomeTokenInput = it },
                            label = { Text("Optional Bearer Token (leave blank to keep existing)") },
                            singleLine = true,
                            visualTransformation = if (showSmartToken) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showSmartToken = !showSmartToken }) {
                                    Icon(
                                        imageVector = if (showSmartToken) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                        contentDescription = "Toggle token visibility"
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                vm.saveSmartHomeConfig(
                                    url = smartHomeUrl,
                                    token = smartHomeTokenInput.takeIf { it.isNotBlank() }
                                )
                                smartHomeTokenInput = ""
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_smarthome_config_button")
                        ) {
                            Text("Save Smart Home Bridge")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PermissionsDashboardScreen(
    vm: AladeenViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val permissions by vm.permissionsList.collectAsStateWithLifecycle()
    val isOnline by vm.isOnline.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        vm.refreshSystemTelemetry()
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        vm.refreshSystemTelemetry()
    }

    CosmicSpaceBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            AladeenTopBar(
                title = "Permissions",
                subtitle = "Least-privilege Android access",
                isOnline = isOnline,
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
                    .widthIn(max = 580.dp)
                    .align(Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { vm.refreshSystemTelemetry() },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, tint = NeonCyan)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Refresh", color = PureWhite)
                    }
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = Uri.parse("package:${context.packageName}")
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(intent)
                        },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("App Settings", color = NeonCyan)
                    }
                }

                permissions.forEach { item ->
                    NeonGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = if (item.granted) EmeraldGlow.copy(alpha = 0.5f) else AmberGlow.copy(alpha = 0.5f)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.titleMedium, color = PureWhite, fontWeight = FontWeight.Bold)
                                Text(item.description, style = MaterialTheme.typography.bodyMedium, color = MutedSilver)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            if (item.granted) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = EmeraldGlow.copy(alpha = 0.16f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EmeraldGlow, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Granted", style = MaterialTheme.typography.labelSmall, color = EmeraldGlow)
                                    }
                                }
                            } else {
                                Button(
                                    onClick = { permissionLauncher.launch(item.permission) },
                                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
                                ) {
                                    Text("Grant")
                                }
                            }
                        }
                    }
                }

                val canWriteSettings = vm.deviceController.canWriteSystemSettings()
                NeonGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = if (canWriteSettings) EmeraldGlow.copy(alpha = 0.5f) else AmberGlow.copy(alpha = 0.5f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("System Brightness Control", style = MaterialTheme.typography.titleMedium, color = PureWhite, fontWeight = FontWeight.Bold)
                            Text("Allow modifying screen brightness from All Tools.", style = MaterialTheme.typography.bodyMedium, color = MutedSilver)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        if (canWriteSettings) {
                            Text("Granted", style = MaterialTheme.typography.labelSmall, color = EmeraldGlow)
                        } else {
                            Button(
                                onClick = { vm.deviceController.openWriteSettingsPermission() },
                                colors = ButtonDefaults.buttonColors(containerColor = CosmicPurple)
                            ) {
                                Text("Enable")
                            }
                        }
                    }
                }
            }
        }
    }
}
