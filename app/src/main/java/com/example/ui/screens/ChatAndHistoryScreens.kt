package com.example.ui.screens

import android.Manifest
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.model.ChatMessage
import com.example.ui.components.AladeenCrownLogo
import com.example.ui.components.AladeenRobotMascot
import com.example.ui.components.AladeenTopBar
import com.example.ui.components.AudioEqualizerWaveform
import com.example.ui.components.CosmicSpaceBackground
import com.example.ui.components.NeonGlassCard
import com.example.ui.theme.CosmicPurple
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SubtleBorder
import com.example.viewmodel.AladeenViewModel
import com.example.viewmodel.DataUiState

@Composable
fun AiChatScreen(
    vm: AladeenViewModel,
    onBack: () -> Unit,
    onOpenVoiceHub: () -> Unit
) {
    val messages by vm.activeMessages.collectAsStateWithLifecycle()
    val isThinking by vm.isThinking.collectAsStateWithLifecycle()
    val streamingReply by vm.streamingReply.collectAsStateWithLifecycle()
    val isOnline by vm.isOnline.collectAsStateWithLifecycle()
    val isListening by vm.voiceEngine.isListening.collectAsStateWithLifecycle()
    val amplitude by vm.voiceEngine.rmsAmplitude.collectAsStateWithLifecycle()

    var inputText by remember { mutableStateOf("") }
    var attachedImageUri by remember { mutableStateOf<Uri?>(null) }

    val listState = rememberLazyListState()

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) attachedImageUri = uri
    }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            vm.startVoiceListening { spoken ->
                inputText = spoken
                vm.sendChatPrompt(spoken, speakReply = true)
                inputText = ""
            }
        }
    }

    LaunchedEffect(messages.size, streamingReply) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    CosmicSpaceBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .imePadding()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    AladeenTopBar(
                        title = "Aladeen Chat",
                        subtitle = "Gemini AI • Roman Urdu / Urdu / EN",
                        isOnline = isOnline,
                        onBack = onBack
                    )
                }
                IconButton(onClick = { vm.startNewConversation() }, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Filled.Add, contentDescription = "New Chat", tint = NeonCyan)
                }
                IconButton(onClick = onOpenVoiceHub, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Filled.Call, contentDescription = "Voice Mode", tint = RoyalGold)
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (messages.isEmpty() && streamingReply.isBlank()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 36.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            AladeenCrownLogo(size = 64.dp)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Assalam-o-Alaikum! Kuch bhi poochein.",
                                style = MaterialTheme.typography.titleMedium,
                                color = PureWhite
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Try: \"Karachi ka weather kaisa hai?\" or attach a photo for Gemini Vision.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedSilver
                            )
                        }
                    }
                }

                items(messages, key = { it.id.ifEmpty { it.hashCode().toString() } }) { msg ->
                    ChatMessageBubble(
                        message = msg,
                        onSpeak = { vm.speakText(msg.text) }
                    )
                }

                if (streamingReply.isNotBlank() || isThinking) {
                    item {
                        ChatMessageBubble(
                            message = ChatMessage(
                                role = "assistant",
                                text = streamingReply.ifBlank { "Soch raha hoon..." }
                            ),
                            isStreaming = isThinking,
                            onSpeak = { if (streamingReply.isNotBlank()) vm.speakText(streamingReply) }
                        )
                    }
                }
            }

            // Audio equalizer bar above input bar matching screenshot
            AudioEqualizerWaveform(
                active = isListening || isThinking,
                amplitude = amplitude,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 4.dp),
                barCount = 26
            )

            // Attached image preview chip
            attachedImageUri?.let { uri ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = uri,
                        contentDescription = "Selected photo",
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Image attached for Gemini Vision", style = MaterialTheme.typography.bodyMedium, color = NeonCyan, modifier = Modifier.weight(1f))
                    TextButton(onClick = { attachedImageUri = null }) {
                        Text("Remove", color = RoyalGold)
                    }
                }
            }

            // Futuristic Pill Input Bar
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                shape = RoundedCornerShape(30.dp),
                color = GlassSurfaceElevated,
                border = BorderStroke(1.dp, SubtleBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Filled.Image, contentDescription = "Attach image", tint = NeonCyan)
                    }

                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = { Text("Type a message...", color = MutedSilver) },
                        singleLine = false,
                        maxLines = 4,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            focusedTextColor = PureWhite,
                            unfocusedTextColor = PureWhite
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_input_field")
                    )

                    IconButton(
                        onClick = {
                            val txt = inputText.trim()
                            val img = attachedImageUri
                            if (txt.isNotEmpty() || img != null) {
                                inputText = ""
                                attachedImageUri = null
                                vm.sendChatPrompt(txt, img, speakReply = false)
                            }
                        },
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(ElectricBlue, CosmicPurple)))
                            .testTag("chat_send_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = PureWhite, modifier = Modifier.size(20.dp))
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    IconButton(
                        onClick = {
                            if (vm.deviceController.isGranted(Manifest.permission.RECORD_AUDIO)) {
                                vm.startVoiceListening { spoken ->
                                    vm.sendChatPrompt(spoken, speakReply = true)
                                }
                            } else {
                                micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("chat_mic_button")
                    ) {
                        Icon(
                            Icons.Filled.Mic,
                            contentDescription = "Speak message",
                            tint = if (isListening) RoyalGold else NeonCyan
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatMessageBubble(
    message: ChatMessage,
    isStreaming: Boolean = false,
    onSpeak: () -> Unit
) {
    val isUser = message.role == "user"
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top
    ) {
        if (!isUser) {
            AladeenRobotMascot(size = 34.dp, isSpeaking = isStreaming)
            Spacer(modifier = Modifier.width(8.dp))
        }

        Surface(
            modifier = Modifier.widthIn(max = 320.dp),
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp
            ),
            color = if (isUser) ElectricBlue.copy(alpha = 0.85f) else GlassSurface,
            border = BorderStroke(
                1.dp,
                if (isUser) NeonCyan.copy(alpha = 0.5f) else SubtleBorder
            )
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = PureWhite
                )

                // Embedded Weather Card inside AI Chat matching screenshot
                if (!message.weatherCity.isNullOrBlank() && message.weatherTempC != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ObsidianBlack.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Icon(Icons.Filled.WbSunny, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(34.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Text("${message.weatherTempC.toInt()}°C", style = MaterialTheme.typography.headlineMedium, color = PureWhite, fontWeight = FontWeight.Bold)
                                Text(message.weatherCondition.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = MutedSilver)
                                Text(message.weatherCity, style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                            }
                        }
                    }
                }

                if (!isUser) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (!message.actionTag.isNullOrBlank()) {
                            Text(
                                text = "Action: ${message.actionTag}",
                                style = MaterialTheme.typography.labelSmall,
                                color = RoyalGold
                            )
                        } else {
                            Spacer(modifier = Modifier.width(1.dp))
                        }
                        if (isStreaming) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = NeonCyan)
                        } else {
                            IconButton(onClick = onSpeak, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Filled.VolumeUp, contentDescription = "Listen to reply", tint = NeonCyan, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ConversationHistoryScreen(
    vm: AladeenViewModel,
    onBack: () -> Unit,
    onOpenConversation: (String) -> Unit
) {
    val convState by vm.conversationsState.collectAsStateWithLifecycle()
    val isOnline by vm.isOnline.collectAsStateWithLifecycle()
    var searchQuery by remember { mutableStateOf("") }

    CosmicSpaceBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            AladeenTopBar(
                title = "Conversation History",
                subtitle = "Cloud-synced Gemini threads",
                isOnline = isOnline,
                onBack = onBack
            )

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search conversations...", color = MutedSilver) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )

            when (val state = convState) {
                is DataUiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = NeonCyan)
                    }
                }
                is DataUiState.Error -> {
                    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(state.message, color = RoyalGold)
                    }
                }
                is DataUiState.Success -> {
                    val filtered = state.data.filter {
                        searchQuery.isBlank() ||
                            it.title.contains(searchQuery, ignoreCase = true) ||
                            it.preview.contains(searchQuery, ignoreCase = true)
                    }
                    if (filtered.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                            Text("No saved conversations yet. Start chatting with Aladeen!", color = MutedSilver)
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(filtered, key = { it.id }) { conv ->
                                NeonGlassCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = { onOpenConversation(conv.id) }
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(conv.title, style = MaterialTheme.typography.titleMedium, color = PureWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(conv.preview, style = MaterialTheme.typography.bodyMedium, color = MutedSilver, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text("${conv.messageCount} messages • ${conv.language}", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                                        }
                                        IconButton(
                                            onClick = { vm.deleteConversation(conv.id) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Delete conversation", tint = MutedSilver)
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
