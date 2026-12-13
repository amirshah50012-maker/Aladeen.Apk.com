package com.example.ui.screens

import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Power
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.AladeenTopBar
import com.example.ui.components.CosmicSpaceBackground
import com.example.ui.components.NeonGlassCard
import com.example.ui.theme.CosmicPurple
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalGold
import com.example.viewmodel.AladeenViewModel
import com.example.viewmodel.DataUiState

@Composable
fun SmartHomeScreen(
    vm: AladeenViewModel,
    onBack: () -> Unit,
    onOpenApiConfig: () -> Unit
) {
    val devicesState by vm.smartDevicesState.collectAsStateWithLifecycle()
    val localPrefs by vm.localPrefs.collectAsStateWithLifecycle()
    val isOnline by vm.isOnline.collectAsStateWithLifecycle()

    var showAddDialog by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var newRoom by remember { mutableStateOf("Lounge") }
    var newType by remember { mutableStateOf("LIGHT") }
    var newWebhook by remember { mutableStateOf("") }

    CosmicSpaceBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            AladeenTopBar(
                title = "Smart Home",
                subtitle = if (localPrefs.smartHomeWebhookBaseUrl.isNotBlank()) "Webhook Bridge Active" else "Local & Cloud State",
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
                val devices = (devicesState as? DataUiState.Success)?.data.orEmpty()
                val primaryGrid = devices.take(4)
                val automationList = devices.drop(4)

                // 2x2 Primary Cards matching screenshot (Lights, Fan, AC, Door Lock)
                primaryGrid.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pair.forEach { device ->
                            val icon = when (device.deviceType) {
                                "LIGHT" -> Icons.Filled.Lightbulb
                                "FAN" -> Icons.Filled.Air
                                "AC" -> Icons.Filled.AcUnit
                                "LOCK" -> Icons.Filled.Lock
                                else -> Icons.Filled.Power
                            }
                            val accent = if (device.powerOn) RoyalGold else NeonCyan
                            NeonGlassCard(
                                modifier = Modifier.weight(1f),
                                borderColor = if (device.powerOn) accent else NeonCyan.copy(alpha = 0.3f),
                                onClick = { vm.toggleSmartDevice(device, !device.powerOn, device.level) }
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(icon, contentDescription = device.name, tint = accent, modifier = Modifier.size(34.dp))
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(device.name, style = MaterialTheme.typography.titleMedium, color = PureWhite, fontWeight = FontWeight.Bold)
                                    val statusLabel = when (device.deviceType) {
                                        "AC" -> "${device.level}°C • ${if (device.powerOn) "ON" else "OFF"}"
                                        "LOCK" -> if (device.powerOn) "Locked" else "Unlocked"
                                        else -> if (device.powerOn) "ON" else "OFF"
                                    }
                                    Text(statusLabel, style = MaterialTheme.typography.labelLarge, color = accent)
                                }
                            }
                        }
                    }
                }

                // Automation Routines
                Text("Custom Automation Routines", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            devices.forEach { d ->
                                when (d.deviceType) {
                                    "LIGHT", "FAN" -> vm.toggleSmartDevice(d, true, 80L)
                                    "LOCK" -> vm.toggleSmartDevice(d, false, 100L)
                                }
                            }
                            vm.showBanner("Good Morning routine executed!")
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                        modifier = Modifier.weight(1f)
                    ) { Text("Morning") }

                    Button(
                        onClick = {
                            devices.forEach { d ->
                                when (d.deviceType) {
                                    "LIGHT" -> vm.toggleSmartDevice(d, false, 20L)
                                    "AC" -> vm.toggleSmartDevice(d, true, 22L)
                                }
                            }
                            vm.showBanner("Movie Night routine executed!")
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CosmicPurple),
                        modifier = Modifier.weight(1f)
                    ) { Text("Movie") }

                    OutlinedButton(
                        onClick = {
                            devices.forEach { d ->
                                when (d.deviceType) {
                                    "LOCK", "CAMERA" -> vm.toggleSmartDevice(d, true, 100L)
                                    else -> vm.toggleSmartDevice(d, false, d.level)
                                }
                            }
                            vm.showBanner("Away Mode secured!")
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Away") }
                }

                // Home Automation Switches matching screenshot
                Text("Home Automation", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                automationList.forEach { device ->
                    val icon = when (device.deviceType) {
                        "CAMERA" -> Icons.Filled.Videocam
                        "HEATER" -> Icons.Filled.Thermostat
                        else -> Icons.Filled.Power
                    }
                    NeonGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(icon, contentDescription = null, tint = NeonCyan)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(device.name, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                    Text(device.room, style = MaterialTheme.typography.labelSmall, color = MutedSilver)
                                }
                            }
                            Switch(
                                checked = device.powerOn,
                                onCheckedChange = { vm.toggleSmartDevice(device, it, device.level) }
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { showAddDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Device")
                    }
                    OutlinedButton(onClick = onOpenApiConfig, modifier = Modifier.weight(1f)) {
                        Text("Webhook URL")
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add Smart Device") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text("Device Name") })
                    OutlinedTextField(value = newRoom, onValueChange = { newRoom = it }, label = { Text("Room") })
                    OutlinedTextField(value = newType, onValueChange = { newType = it.uppercase() }, label = { Text("Type (LIGHT/FAN/AC/LOCK/PLUG)") })
                    OutlinedTextField(value = newWebhook, onValueChange = { newWebhook = it }, label = { Text("Optional Webhook URL") })
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newName.isNotBlank()) {
                        vm.addSmartDevice(newName, newRoom, newType, newWebhook)
                    }
                    showAddDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun MusicPlayerScreen(
    vm: AladeenViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val playlist by vm.musicPlaylist.collectAsStateWithLifecycle()
    val currentIdx by vm.currentTrackIndex.collectAsStateWithLifecycle()
    val isPlaying by vm.voiceEngine.musicPlaying.collectAsStateWithLifecycle()
    val positionMs by vm.voiceEngine.musicPositionMs.collectAsStateWithLifecycle()
    val durationMs by vm.voiceEngine.musicDurationMs.collectAsStateWithLifecycle()
    val volume by vm.mediaVolume.collectAsStateWithLifecycle()
    val isOnline by vm.isOnline.collectAsStateWithLifecycle()

    var shuffleOn by remember { mutableStateOf(false) }
    var repeatOn by remember { mutableStateOf(false) }
    var searchMediaQuery by remember { mutableStateOf("") }

    val audioPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            var name = "Device Audio"
            context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && c.moveToFirst()) name = c.getString(idx)
            }
            vm.addLocalMusicUri(uri, name)
        }
    }

    val infinite = rememberInfiniteTransition(label = "disc")
    val discSpin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing)),
        label = "disc_spin"
    )

    val currentTrack = playlist.getOrNull(currentIdx)

    CosmicSpaceBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            AladeenTopBar(
                title = "Music & Entertainment",
                subtitle = "Device Audio, Ambient Focus & YouTube",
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
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Glowing Neon Music Disc matching screenshot
                Box(
                    modifier = Modifier
                        .size(210.dp)
                        .rotate(if (isPlaying) discSpin else 0f),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(CosmicPurple.copy(alpha = 0.55f), Color.Transparent),
                                center = center,
                                radius = size.minDimension * 0.52f
                            ),
                            radius = size.minDimension * 0.52f
                        )
                        drawCircle(
                            brush = Brush.sweepGradient(listOf(NeonCyan, CosmicPurple, ElectricBlue, NeonCyan)),
                            radius = size.minDimension * 0.42f,
                            style = Stroke(width = 12f)
                        )
                        drawCircle(
                            color = ObsidianBlack,
                            radius = size.minDimension * 0.38f
                        )
                    }
                    Icon(
                        imageVector = Icons.Filled.MusicNote,
                        contentDescription = null,
                        tint = PureWhite,
                        modifier = Modifier.size(64.dp)
                    )
                }

                Text(
                    text = currentTrack?.title ?: "No Track Selected",
                    style = MaterialTheme.typography.headlineMedium,
                    color = PureWhite,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = currentTrack?.artist ?: "Aladeen Audio",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MutedSilver
                )

                // Scrub Bar
                Column(modifier = Modifier.fillMaxWidth()) {
                    Slider(
                        value = positionMs.toFloat(),
                        onValueChange = { vm.voiceEngine.seekMusicTo(it.toInt()) },
                        valueRange = 0f..durationMs.coerceAtLeast(1000).toFloat(),
                        colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = CosmicPurple)
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(formatMs(positionMs), style = MaterialTheme.typography.labelSmall, color = MutedSilver)
                        Text(formatMs(durationMs), style = MaterialTheme.typography.labelSmall, color = MutedSilver)
                    }
                }

                // Playback Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { shuffleOn = !shuffleOn }) {
                        Icon(Icons.Filled.Shuffle, contentDescription = "Shuffle", tint = if (shuffleOn) NeonCyan else MutedSilver)
                    }
                    IconButton(onClick = {
                        val prev = if (currentIdx > 0) currentIdx - 1 else playlist.lastIndex
                        vm.playTrack(prev)
                    }) {
                        Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous", tint = PureWhite, modifier = Modifier.size(34.dp))
                    }
                    Surface(
                        shape = CircleShape,
                        color = CosmicPurple,
                        border = BorderStroke(2.dp, NeonCyan),
                        modifier = Modifier.size(66.dp),
                        onClick = {
                            if (isPlaying || positionMs > 0) vm.voiceEngine.toggleMusicPauseResume()
                            else vm.playTrack(currentIdx)
                        }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = PureWhite,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                    IconButton(onClick = {
                        val next = if (currentIdx < playlist.lastIndex) currentIdx + 1 else 0
                        vm.playTrack(next)
                    }) {
                        Icon(Icons.Filled.SkipNext, contentDescription = "Next", tint = PureWhite, modifier = Modifier.size(34.dp))
                    }
                    IconButton(onClick = { repeatOn = !repeatOn }) {
                        Icon(Icons.Filled.Repeat, contentDescription = "Repeat", tint = if (repeatOn) NeonCyan else MutedSilver)
                    }
                }

                // Volume Slider
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.VolumeUp, contentDescription = null, tint = NeonCyan)
                    Spacer(modifier = Modifier.width(8.dp))
                    Slider(
                        value = volume.toFloat(),
                        onValueChange = { vm.setMediaVolume(it.toInt()) },
                        valueRange = 0f..100f,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Pick local MP3/Audio & Search YouTube Music
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { audioPicker.launch(arrayOf("audio/*")) },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                        modifier = Modifier.weight(1f).testTag("pick_audio_button")
                    ) {
                        Icon(Icons.Filled.AudioFile, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pick Audio")
                    }
                    OutlinedButton(
                        onClick = { vm.deviceController.searchYouTube(searchMediaQuery.ifBlank { "Coke Studio Pakistan" }) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("YouTube Music")
                    }
                }

                OutlinedTextField(
                    value = searchMediaQuery,
                    onValueChange = { searchMediaQuery = it },
                    placeholder = { Text("Search song, video or podcast on YouTube...", color = MutedSilver) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Playlist cards
                playlist.forEachIndexed { idx, track ->
                    NeonGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = if (idx == currentIdx) NeonCyan else NeonCyan.copy(alpha = 0.25f),
                        onClick = { vm.playTrack(idx) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(track.title, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                Text(track.artist, style = MaterialTheme.typography.labelSmall, color = MutedSilver)
                            }
                            if (idx == currentIdx && isPlaying) {
                                Text("PLAYING", style = MaterialTheme.typography.labelSmall, color = EmeraldGlow)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatMs(ms: Int): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val mins = totalSec / 60
    val secs = totalSec % 60
    return String.format("%02d:%02d", mins, secs)
}
