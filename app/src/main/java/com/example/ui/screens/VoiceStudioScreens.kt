package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.AladeenTopBar
import com.example.ui.components.AudioEqualizerWaveform
import com.example.ui.components.CosmicSpaceBackground
import com.example.ui.components.NeonGlassCard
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
import java.io.File

@Composable
fun VoiceCloningStudioScreen(
    vm: AladeenViewModel,
    onBack: () -> Unit,
    onOpenApiConfig: () -> Unit,
    onOpenVoiceSelection: () -> Unit
) {
    val samples by vm.localVoiceSamples.collectAsStateWithLifecycle()
    val voiceProfilesState by vm.voiceProfilesState.collectAsStateWithLifecycle()
    val profileState by vm.userProfileState.collectAsStateWithLifecycle()
    val profile = (profileState as? DataUiState.Success)?.data ?: vm.currentProfileOrDefault()
    val isRecording by vm.voiceEngine.isRecordingSample.collectAsStateWithLifecycle()
    val recSeconds by vm.voiceEngine.recordingSeconds.collectAsStateWithLifecycle()
    val amplitude by vm.voiceEngine.rmsAmplitude.collectAsStateWithLifecycle()
    val busy by vm.voiceCloneBusy.collectAsStateWithLifecycle()
    val elevenLabsReady by vm.elevenLabsKeyConfigured.collectAsStateWithLifecycle()
    val isOnline by vm.isOnline.collectAsStateWithLifecycle()

    var sampleLabel by remember { mutableStateOf("Sample ${samples.size + 1}") }
    var voiceModelName by remember { mutableStateOf("${profile.displayName.substringBefore(" ")} Voice") }
    var consentChecked by remember { mutableStateOf(false) }
    var previewText by remember { mutableStateOf("Assalam-o-Alaikum! Main Aladeen hoon, aapki apni cloned awaaz mein.") }

    val micPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) vm.startRecordingVoiceSample(sampleLabel)
        else vm.showBanner("Microphone permission required to record your voice.")
    }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) vm.importVoiceSampleUri(uri)
    }

    CosmicSpaceBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            AladeenTopBar(
                title = "Voice Cloning Studio",
                subtitle = "ElevenLabs Instant Voice Clone",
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
                // Transparent API & Paid Tier Info Card
                NeonGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = if (elevenLabsReady) EmeraldGlow.copy(alpha = 0.6f) else RoyalGold.copy(alpha = 0.6f)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (elevenLabsReady) "ElevenLabs Connected" else "ElevenLabs API Key Required",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (elevenLabsReady) EmeraldGlow else RoyalGold,
                                fontWeight = FontWeight.Bold
                            )
                            OutlinedButton(onClick = onOpenApiConfig) {
                                Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("API Setup")
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Note: Instant Voice Cloning requires an ElevenLabs Starter plan or higher (\$5+/mo) and your own ElevenLabs API key. Aladeen never fakes voice cloning.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSilver
                        )
                    }
                }

                // Step 1: Record or Upload Voice Samples
                NeonGlassCard(modifier = Modifier.fillMaxWidth(), borderColor = NeonCyan.copy(alpha = 0.5f)) {
                    Column {
                        Text("1. Record or Upload Samples", style = MaterialTheme.typography.titleMedium, color = PureWhite, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tip: Clear voice in a quiet room (10–30 seconds total across 1–3 samples) gives the best Roman Urdu & English clone.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSilver
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = sampleLabel,
                            onValueChange = { sampleLabel = it },
                            label = { Text("Sample Label") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(10.dp))
                        AudioEqualizerWaveform(
                            active = isRecording,
                            amplitude = amplitude,
                            modifier = Modifier.fillMaxWidth(),
                            barCount = 24
                        )
                        if (isRecording) {
                            Text(
                                text = "Recording: ${recSeconds}s",
                                style = MaterialTheme.typography.labelLarge,
                                color = CrimsonGlow,
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    if (isRecording) {
                                        vm.stopAndSaveVoiceSample(sampleLabel)
                                        sampleLabel = "Sample ${samples.size + 2}"
                                    } else if (vm.deviceController.isGranted(Manifest.permission.RECORD_AUDIO)) {
                                        vm.startRecordingVoiceSample(sampleLabel)
                                    } else {
                                        micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isRecording) CrimsonGlow else ElectricBlue
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("record_sample_button")
                            ) {
                                Icon(if (isRecording) Icons.Filled.Stop else Icons.Filled.Mic, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isRecording) "Stop" else "Record")
                            }

                            OutlinedButton(
                                onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("upload_sample_button")
                            ) {
                                Icon(Icons.Filled.UploadFile, contentDescription = null, tint = NeonCyan)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Upload", color = PureWhite)
                            }
                        }

                        if (samples.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Local Samples (${samples.size})", style = MaterialTheme.typography.labelLarge, color = NeonCyan)
                            samples.forEach { sample ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(sample.label, style = MaterialTheme.typography.bodyLarge, color = PureWhite)
                                        Text("${sample.durationSec}s • On-device encrypted storage", style = MaterialTheme.typography.labelSmall, color = MutedSilver)
                                    }
                                    IconButton(
                                        onClick = { vm.voiceEngine.playAudioFile(File(sample.filePath)) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Filled.PlayArrow, contentDescription = "Play sample", tint = NeonCyan)
                                    }
                                    IconButton(
                                        onClick = { vm.deleteVoiceSample(sample) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete sample", tint = MutedSilver)
                                    }
                                }
                            }
                        }
                    }
                }

                // Step 2: Generate Personal Voice Model
                NeonGlassCard(modifier = Modifier.fillMaxWidth(), borderColor = CosmicPurple.copy(alpha = 0.65f)) {
                    Column {
                        Text("2. Generate Personal Voice Model", style = MaterialTheme.typography.titleMedium, color = PureWhite, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = voiceModelName,
                            onValueChange = { voiceModelName = it },
                            label = { Text("Voice Profile Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Checkbox(
                                checked = consentChecked,
                                onCheckedChange = { consentChecked = it },
                                modifier = Modifier.testTag("voice_consent_checkbox")
                            )
                            Text(
                                text = "I confirm these recordings are my own voice (or I have explicit permission) and consent to upload them to ElevenLabs.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedSilver
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { vm.clonePersonalVoice(voiceModelName, consentChecked) },
                            enabled = !busy && samples.isNotEmpty(),
                            shape = RoundedCornerShape(24.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CosmicPurple),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("generate_cloned_voice_button")
                        ) {
                            if (busy) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = PureWhite, strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Cloning Voice...")
                            } else {
                                Icon(Icons.Filled.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Generate Cloned Voice Model", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Step 3: Saved Voice Profiles, Preview, Update & Delete
                NeonGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("3. Saved Cloned Profiles", style = MaterialTheme.typography.titleMedium, color = PureWhite, fontWeight = FontWeight.Bold)
                            OutlinedButton(onClick = onOpenVoiceSelection) {
                                Text("Voice Settings")
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = previewText,
                            onValueChange = { previewText = it },
                            label = { Text("Preview Phrase") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        val profiles = (voiceProfilesState as? DataUiState.Success)?.data.orEmpty()
                        if (profiles.isEmpty()) {
                            Text(
                                text = "No cloned voice models created yet. Record samples and tap Generate above.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedSilver
                            )
                        } else {
                            profiles.forEach { vp ->
                                val isActive = profile.useClonedVoice && profile.selectedVoiceId == vp.externalVoiceId
                                NeonGlassCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    borderColor = if (isActive) EmeraldGlow else NeonCyan.copy(alpha = 0.4f)
                                ) {
                                    Column {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(vp.name, style = MaterialTheme.typography.titleMedium, color = PureWhite, fontWeight = FontWeight.Bold)
                                                Text("${vp.provider} • ${vp.sampleCount} samples • ${vp.status}", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                                            }
                                            if (isActive) {
                                                Icon(Icons.Filled.CheckCircle, contentDescription = "Default voice", tint = EmeraldGlow)
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(onClick = { vm.previewVoiceProfile(vp, previewText) }) {
                                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Preview")
                                            }
                                            Button(
                                                onClick = { vm.selectVoice(vp.externalVoiceId, vp.name, useCloned = true) },
                                                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
                                            ) {
                                                Text(if (isActive) "Active" else "Use Default")
                                            }
                                            IconButton(onClick = { vm.updateExistingClonedVoice(vp) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                                                Icon(Icons.Filled.Refresh, contentDescription = "Update with new samples", tint = RoyalGold)
                                            }
                                            IconButton(onClick = { vm.deleteClonedVoice(vp) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                                                Icon(Icons.Filled.Delete, contentDescription = "Delete voice model", tint = CrimsonGlow)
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
}

@Composable
fun VoiceSelectionScreen(
    vm: AladeenViewModel,
    onBack: () -> Unit,
    onOpenStudio: () -> Unit
) {
    val profileState by vm.userProfileState.collectAsStateWithLifecycle()
    val profile = (profileState as? DataUiState.Success)?.data ?: vm.currentProfileOrDefault()
    val voiceProfilesState by vm.voiceProfilesState.collectAsStateWithLifecycle()
    val clonedProfiles = (voiceProfilesState as? DataUiState.Success)?.data.orEmpty()
    val isOnline by vm.isOnline.collectAsStateWithLifecycle()

    var speed by remember(profile.voiceSpeed) { mutableFloatStateOf(profile.voiceSpeed.toFloat()) }
    var pitch by remember(profile.voicePitch) { mutableFloatStateOf(profile.voicePitch.toFloat()) }

    CosmicSpaceBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            AladeenTopBar(
                title = "Voice Selection",
                subtitle = "Original vs Cloned Voice, Speed & Pitch",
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
                // Switch between Original & Cloned
                NeonGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Use Personal Cloned Voice", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                            Text(
                                text = if (profile.useClonedVoice) "Active: ${profile.selectedVoiceName}" else "Using Aladeen Original Device TTS",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedSilver
                            )
                        }
                        Switch(
                            checked = profile.useClonedVoice,
                            onCheckedChange = { useCloned ->
                                if (useCloned && clonedProfiles.isNotEmpty()) {
                                    val first = clonedProfiles.first()
                                    vm.selectVoice(first.externalVoiceId, first.name, true)
                                } else if (!useCloned) {
                                    vm.selectVoice("default_tts", "Aladeen Original", false)
                                } else {
                                    onOpenStudio()
                                }
                            }
                        )
                    }
                }

                // Speed & Pitch controls
                NeonGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Text("Voice Speed: ${String.format("%.2fx", speed)}", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                        Slider(
                            value = speed,
                            onValueChange = { speed = it },
                            valueRange = 0.6f..1.8f,
                            onValueChangeFinished = {
                                vm.updateAssistantSettings(mapOf("voiceSpeed" to speed.toDouble()))
                            },
                            colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Voice Pitch: ${String.format("%.2fx", pitch)}", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                        Slider(
                            value = pitch,
                            onValueChange = { pitch = it },
                            valueRange = 0.6f..1.6f,
                            onValueChangeFinished = {
                                vm.updateAssistantSettings(mapOf("voicePitch" to pitch.toDouble()))
                            },
                            colors = SliderDefaults.colors(thumbColor = CosmicPurple, activeTrackColor = CosmicPurple)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = { vm.speakText("Assalam-o-Alaikum! Main Aladeen hoon. Yeh meri voice speed aur pitch ka sample hai.") },
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Test Current Voice")
                        }
                    }
                }

                // Original Voice Option
                NeonGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = if (!profile.useClonedVoice) EmeraldGlow else NeonCyan.copy(alpha = 0.35f),
                    onClick = { vm.selectVoice("default_tts", "Aladeen Original", false) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Aladeen Original (Device TTS)", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                            Text("Works offline • Supports Urdu, Roman Urdu & English", style = MaterialTheme.typography.bodyMedium, color = MutedSilver)
                        }
                        if (!profile.useClonedVoice) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = "Selected", tint = EmeraldGlow)
                        }
                    }
                }

                // Cloned Voice Profiles
                clonedProfiles.forEach { vp ->
                    val selected = profile.useClonedVoice && profile.selectedVoiceId == vp.externalVoiceId
                    NeonGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = if (selected) EmeraldGlow else RoyalGold.copy(alpha = 0.45f),
                        onClick = { vm.selectVoice(vp.externalVoiceId, vp.name, true) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(vp.name, style = MaterialTheme.typography.titleMedium, color = RoyalGold)
                                Text("ElevenLabs Cloned Voice • ${vp.sampleCount} samples", style = MaterialTheme.typography.bodyMedium, color = MutedSilver)
                            }
                            if (selected) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = "Selected", tint = EmeraldGlow)
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = onOpenStudio,
                    border = BorderStroke(1.dp, RoyalGold),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = RoyalGold)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Open Voice Cloning Studio", color = RoyalGold)
                }
            }
        }
    }
}
