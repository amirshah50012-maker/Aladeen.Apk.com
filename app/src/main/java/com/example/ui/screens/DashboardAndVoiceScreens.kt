package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.ui.components.AladeenCrownLogo
import com.example.ui.components.AladeenRobotMascot
import com.example.ui.components.AladeenTopBar
import com.example.ui.components.AnimatedVoiceOrb
import com.example.ui.components.AudioEqualizerWaveform
import com.example.ui.components.CosmicSpaceBackground
import com.example.ui.components.NeonGlassCard
import com.example.ui.navigation.AladeenRoutes
import com.example.ui.theme.CosmicPurple
import com.example.ui.theme.DeepSpaceNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SubtleBorder
import com.example.viewmodel.AladeenViewModel
import com.example.viewmodel.DataUiState
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class DrawerMenuEntry(
    val label: String,
    val route: String,
    val icon: ImageVector
)

@Composable
fun HomeDashboardScreen(
    vm: AladeenViewModel,
    onNavigate: (String) -> Unit,
    onLogout: () -> Unit
) {
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val profileState by vm.userProfileState.collectAsStateWithLifecycle()
    val profile = (profileState as? DataUiState.Success)?.data ?: vm.currentProfileOrDefault()
    val weatherState by vm.weatherState.collectAsStateWithLifecycle()
    val conversationsState by vm.conversationsState.collectAsStateWithLifecycle()
    val battery by vm.batterySnapshot.collectAsStateWithLifecycle()
    val isOnline by vm.isOnline.collectAsStateWithLifecycle()

    val isListening by vm.voiceEngine.isListening.collectAsStateWithLifecycle()
    val isSpeaking by vm.voiceEngine.isSpeaking.collectAsStateWithLifecycle()
    val isThinking by vm.isThinking.collectAsStateWithLifecycle()
    val amplitude by vm.voiceEngine.rmsAmplitude.collectAsStateWithLifecycle()
    val wakeWordActive by vm.wakeWordLoopActive.collectAsStateWithLifecycle()

    val micPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        vm.refreshSystemTelemetry()
        if (granted) vm.startVoiceListening()
        else vm.showBanner("Microphone permission denied.")
    }

    val drawerEntries = remember {
        listOf(
            DrawerMenuEntry("Home", AladeenRoutes.HOME, Icons.Filled.Home),
            DrawerMenuEntry("Voice Assistant", AladeenRoutes.VOICE_ASSISTANT, Icons.Filled.Mic),
            DrawerMenuEntry("AI Chat", AladeenRoutes.AI_CHAT, Icons.AutoMirrored.Filled.Chat),
            DrawerMenuEntry("Voice Cloning Studio", AladeenRoutes.VOICE_CLONING_STUDIO, Icons.Filled.GraphicEq),
            DrawerMenuEntry("Calls & Messages", AladeenRoutes.CALLS_MESSAGES, Icons.Filled.Call),
            DrawerMenuEntry("All Tools", AladeenRoutes.ALL_TOOLS, Icons.Filled.Apps),
            DrawerMenuEntry("Smart Home", AladeenRoutes.SMART_HOME, Icons.Filled.Home),
            DrawerMenuEntry("Reminders & Calendar", AladeenRoutes.REMINDERS, Icons.Filled.CalendarMonth),
            DrawerMenuEntry("Music & Media", AladeenRoutes.MUSIC_PLAYER, Icons.Filled.MusicNote),
            DrawerMenuEntry("Weather", AladeenRoutes.WEATHER, Icons.Filled.WbSunny),
            DrawerMenuEntry("AI Memory", AladeenRoutes.AI_MEMORY, Icons.Filled.Memory),
            DrawerMenuEntry("Conversation History", AladeenRoutes.CONVERSATION_HISTORY, Icons.Filled.History),
            DrawerMenuEntry("Settings", AladeenRoutes.SETTINGS, Icons.Filled.Settings),
            DrawerMenuEntry("Privacy & Security", AladeenRoutes.PRIVACY_SECURITY, Icons.Filled.PrivacyTip),
            DrawerMenuEntry("API Configuration", AladeenRoutes.API_CONFIG, Icons.Filled.Key),
            DrawerMenuEntry("Permissions", AladeenRoutes.PERMISSIONS, Icons.Filled.Security),
            DrawerMenuEntry("User Profile", AladeenRoutes.USER_PROFILE, Icons.Filled.Person)
        )
    }

    val nowDate = remember {
        SimpleDateFormat("EEE, MMM d • hh:mm a", Locale.getDefault()).format(Date())
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = DeepSpaceNavy,
                drawerContentColor = PureWhite,
                modifier = Modifier.width(300.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    // Drawer Profile Header matching screenshot
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(NeonCyan, CosmicPurple))),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!vm.userPhotoUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = vm.userPhotoUrl,
                                    contentDescription = "User avatar",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(CircleShape)
                                )
                            } else {
                                Icon(Icons.Filled.Person, contentDescription = null, tint = PureWhite)
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            AladeenCrownLogo(size = 24.dp)
                            Text(
                                text = profile.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                color = PureWhite,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (profile.useClonedVoice) "Cloned Voice Active" else "Premium Assistant",
                                style = MaterialTheme.typography.labelSmall,
                                color = RoyalGold
                            )
                        }
                    }

                    HorizontalDivider(color = SubtleBorder)

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 8.dp)
                    ) {
                        drawerEntries.forEach { item ->
                            NavigationDrawerItem(
                                label = { Text(item.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                selected = item.route == AladeenRoutes.HOME,
                                onClick = {
                                    scope.launch { drawerState.close() }
                                    if (item.route != AladeenRoutes.HOME) onNavigate(item.route)
                                },
                                icon = { Icon(item.icon, contentDescription = null) },
                                colors = NavigationDrawerItemDefaults.colors(
                                    selectedContainerColor = ElectricBlue.copy(alpha = 0.35f),
                                    selectedIconColor = NeonCyan,
                                    selectedTextColor = PureWhite,
                                    unselectedIconColor = NeonCyan.copy(alpha = 0.8f),
                                    unselectedTextColor = PureWhite.copy(alpha = 0.9f)
                                ),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Button(
                        onClick = {
                            scope.launch { drawerState.close() }
                            onLogout()
                        },
                        shape = RoundedCornerShape(26.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CosmicPurple, contentColor = PureWhite),
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                            .height(48.dp)
                            .testTag("drawer_logout_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Logout", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    ) {
        CosmicSpaceBackground {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
            ) {
                AladeenTopBar(
                    title = profile.assistantName.uppercase(),
                    subtitle = "${profile.language} • ${if (profile.useClonedVoice) profile.selectedVoiceName else "Original Voice"}",
                    isOnline = isOnline,
                    onMenu = { scope.launch { drawerState.open() } },
                    onSettings = { onNavigate(AladeenRoutes.SETTINGS) }
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                        .widthIn(max = 600.dp)
                        .align(Alignment.CenterHorizontally),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Date/Time + Battery Info strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = nowDate,
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSilver
                        )
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = GlassSurface,
                            border = BorderStroke(1.dp, SubtleBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (battery.isCharging) Icons.Filled.BatteryChargingFull else Icons.Filled.BatteryStd,
                                    contentDescription = "Battery level",
                                    tint = if (battery.levelPercent > 20) EmeraldGlow else RoyalGold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${battery.levelPercent}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PureWhite
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Robot Mascot + Personalized Greeting Bubble matching screenshot
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AladeenRobotMascot(
                            isSpeaking = isSpeaking,
                            isListening = isListening,
                            size = 136.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        NeonGlassCard(
                            modifier = Modifier.weight(1f),
                            borderColor = NeonCyan.copy(alpha = 0.55f)
                        ) {
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    AladeenCrownLogo(size = 24.dp)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Hello ${profile.displayName.substringBefore(" ")}!",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = RoyalGold,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "How can I help you today? Roman Urdu, Urdu ya English mein bolein.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = PureWhite
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Animated Voice Orb + Equalizer Bars
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        AudioEqualizerWaveform(
                            active = isListening || isSpeaking || isThinking,
                            amplitude = amplitude,
                            modifier = Modifier.weight(1f),
                            barCount = 10
                        )
                        AnimatedVoiceOrb(
                            isListening = isListening,
                            isThinking = isThinking,
                            isSpeaking = isSpeaking,
                            amplitude = amplitude,
                            onClick = {
                                if (isListening) {
                                    vm.voiceEngine.stopSpeechRecognition()
                                } else if (isSpeaking) {
                                    vm.voiceEngine.stopSpeaking()
                                } else if (vm.deviceController.isGranted(Manifest.permission.RECORD_AUDIO)) {
                                    vm.startVoiceListening()
                                } else {
                                    micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            modifier = Modifier.testTag("dashboard_mic_orb"),
                            orbSize = 96.dp
                        )
                        AudioEqualizerWaveform(
                            active = isListening || isSpeaking || isThinking,
                            amplitude = amplitude,
                            modifier = Modifier.weight(1f),
                            barCount = 10
                        )
                    }

                    Text(
                        text = when {
                            isListening -> "Listening... Boliye"
                            isThinking -> "Soch raha hoon..."
                            isSpeaking -> "Speaking (${if (profile.useClonedVoice) "Cloned Voice" else "Original"})..."
                            else -> "Tap to Speak or Say \"${profile.wakeWord}\""
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isListening) NeonCyan else PureWhite,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Hey Aladeen Wake Word Live Toggle
                    NeonGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = if (wakeWordActive) NeonCyan else SubtleBorder
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "\"${profile.wakeWord}\" Hands-Free Mode",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PureWhite
                                )
                                Text(
                                    text = if (wakeWordActive) "Mic active in-app • Say '${profile.wakeWord}' anytime"
                                    else "Tap switch to enable continuous in-app wake listening",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MutedSilver
                                )
                            }
                            Switch(
                                checked = wakeWordActive,
                                onCheckedChange = {
                                    if (!vm.deviceController.isGranted(Manifest.permission.RECORD_AUDIO)) {
                                        micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    } else {
                                        vm.toggleWakeWordLoop()
                                    }
                                },
                                modifier = Modifier.testTag("wake_word_switch")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Quick Action Buttons matching screenshot bottom row (Chat, Apps/Voice Studio, Tools, More)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickDashTile(
                            label = "AI Chat",
                            icon = Icons.AutoMirrored.Filled.Chat,
                            accent = NeonCyan,
                            modifier = Modifier.weight(1f).testTag("quick_chat_tile"),
                            onClick = { onNavigate(AladeenRoutes.AI_CHAT) }
                        )
                        QuickDashTile(
                            label = "Voice Clone",
                            icon = Icons.Filled.GraphicEq,
                            accent = RoyalGold,
                            modifier = Modifier.weight(1f).testTag("quick_voice_clone_tile"),
                            onClick = { onNavigate(AladeenRoutes.VOICE_CLONING_STUDIO) }
                        )
                        QuickDashTile(
                            label = "Tools",
                            icon = Icons.Filled.Build,
                            accent = CosmicPurple,
                            modifier = Modifier.weight(1f).testTag("quick_tools_tile"),
                            onClick = { onNavigate(AladeenRoutes.ALL_TOOLS) }
                        )
                        QuickDashTile(
                            label = "Voice Hub",
                            icon = Icons.Filled.Dashboard,
                            accent = ElectricBlue,
                            modifier = Modifier.weight(1f).testTag("quick_voice_hub_tile"),
                            onClick = { onNavigate(AladeenRoutes.VOICE_ASSISTANT) }
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Weather Widget
                    NeonGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onNavigate(AladeenRoutes.WEATHER) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            when (val ws = weatherState) {
                                is DataUiState.Success -> {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.WbSunny, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(36.dp))
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(ws.data.city, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                            Text(ws.data.condition, style = MaterialTheme.typography.bodyMedium, color = MutedSilver)
                                        }
                                    }
                                    Text(
                                        text = "${ws.data.temperatureC.toInt()}°C",
                                        style = MaterialTheme.typography.headlineLarge,
                                        color = NeonCyan
                                    )
                                }
                                is DataUiState.Loading -> {
                                    Text("Loading live weather...", color = MutedSilver)
                                }
                                is DataUiState.Error -> {
                                    Text("Weather unavailable offline • Tap to retry", color = MutedSilver)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Recent Conversations preview
                    val convs = (conversationsState as? DataUiState.Success)?.data.orEmpty().take(3)
                    if (convs.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Recent Conversations", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                            androidx.compose.material3.TextButton(
                                onClick = { onNavigate(AladeenRoutes.CONVERSATION_HISTORY) }
                            ) {
                                Text(
                                    text = "See all",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = NeonCyan
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        convs.forEach { conv ->
                            NeonGlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                onClick = {
                                    vm.selectConversation(conv.id)
                                    onNavigate(AladeenRoutes.AI_CHAT)
                                }
                            ) {
                                Column {
                                    Text(conv.title, style = MaterialTheme.typography.titleMedium, color = PureWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(conv.preview, style = MaterialTheme.typography.bodyMedium, color = MutedSilver, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun QuickDashTile(
    label: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    NeonGlassCard(
        modifier = modifier,
        borderColor = accent.copy(alpha = 0.55f),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(26.dp))
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = PureWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun VoiceAssistantScreen(
    vm: AladeenViewModel,
    onBack: () -> Unit,
    onOpenChat: () -> Unit
) {
    val profileState by vm.userProfileState.collectAsStateWithLifecycle()
    val profile = (profileState as? DataUiState.Success)?.data ?: vm.currentProfileOrDefault()
    val isListening by vm.voiceEngine.isListening.collectAsStateWithLifecycle()
    val isSpeaking by vm.voiceEngine.isSpeaking.collectAsStateWithLifecycle()
    val isThinking by vm.isThinking.collectAsStateWithLifecycle()
    val amplitude by vm.voiceEngine.rmsAmplitude.collectAsStateWithLifecycle()
    val partialTranscript by vm.voiceEngine.partialTranscript.collectAsStateWithLifecycle()
    val streamingReply by vm.streamingReply.collectAsStateWithLifecycle()
    val lastReply by vm.lastAssistantReply.collectAsStateWithLifecycle()
    val isOnline by vm.isOnline.collectAsStateWithLifecycle()
    val wakeWordActive by vm.wakeWordLoopActive.collectAsStateWithLifecycle()

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) vm.startVoiceListening()
    }

    val followUps = listOf(
        "Aaj ka mausam kaisa hai?",
        "Flashlight on karo",
        "5 minute ka timer lagao",
        "Mujhe ek motivational baat sunao"
    )

    CosmicSpaceBackground(showEarthHorizon = true) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            AladeenTopBar(
                title = "Voice Assistant",
                subtitle = "${profile.language} • ${if (profile.useClonedVoice) "Cloned Voice" else "Original TTS"}",
                isOnline = isOnline,
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
                    .widthIn(max = 560.dp)
                    .align(Alignment.CenterHorizontally),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Language quick switcher
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Roman Urdu", "Urdu", "English").forEach { lang ->
                        FilterChip(
                            selected = profile.language == lang,
                            onClick = { vm.updateAssistantSettings(mapOf("language" to lang)) },
                            label = { Text(lang) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricBlue,
                                selectedLabelColor = PureWhite
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                AnimatedVoiceOrb(
                    isListening = isListening,
                    isThinking = isThinking,
                    isSpeaking = isSpeaking,
                    amplitude = amplitude,
                    onClick = {
                        if (isSpeaking) {
                            vm.voiceEngine.stopSpeaking()
                            vm.startVoiceListening()
                        } else if (isListening) {
                            vm.voiceEngine.stopSpeechRecognition()
                        } else if (vm.deviceController.isGranted(Manifest.permission.RECORD_AUDIO)) {
                            vm.startVoiceListening()
                        } else {
                            micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    modifier = Modifier.testTag("voice_assistant_orb"),
                    orbSize = 140.dp
                )

                Spacer(modifier = Modifier.height(10.dp))
                AudioEqualizerWaveform(
                    active = isListening || isSpeaking || isThinking,
                    amplitude = amplitude,
                    modifier = Modifier.fillMaxWidth(0.75f),
                    barCount = 24
                )
                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = when {
                        isListening -> if (partialTranscript.isNotBlank()) "\"$partialTranscript\"" else "Sun raha hoon... Bolein"
                        isThinking -> "Gemini soch raha hai..."
                        isSpeaking -> "Jawab suna raha hoon (Tap orb to interrupt)"
                        else -> "Tap orb & speak in ${profile.language}"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = NeonCyan,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(14.dp))

                NeonGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Text("Aladeen Response", style = MaterialTheme.typography.labelSmall, color = RoyalGold)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = streamingReply.ifBlank { lastReply },
                            style = MaterialTheme.typography.bodyLarge,
                            color = PureWhite
                        )
                        if (isSpeaking) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = { vm.voiceEngine.stopSpeaking() },
                                colors = ButtonDefaults.buttonColors(containerColor = ObsidianBlack, contentColor = NeonCyan),
                                border = BorderStroke(1.dp, NeonCyan)
                            ) {
                                Icon(Icons.Filled.Stop, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Interrupt Voice")
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                NeonGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Continuous \"${profile.wakeWord}\"", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                            Text("Keep listening for follow-up commands", style = MaterialTheme.typography.bodyMedium, color = MutedSilver)
                        }
                        Switch(
                            checked = wakeWordActive,
                            onCheckedChange = {
                                if (vm.deviceController.isGranted(Manifest.permission.RECORD_AUDIO)) {
                                    vm.toggleWakeWordLoop()
                                } else {
                                    micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text("Try asking:", style = MaterialTheme.typography.labelLarge, color = MutedSilver, modifier = Modifier.align(Alignment.Start))
                Spacer(modifier = Modifier.height(8.dp))

                followUps.forEach { prompt ->
                    NeonGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        onClick = { vm.sendChatPrompt(prompt, speakReply = true) }
                    ) {
                        Text(prompt, style = MaterialTheme.typography.bodyLarge, color = PureWhite)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onOpenChat,
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CosmicPurple),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Switch to Text Chat")
                }
            }
        }
    }
}
