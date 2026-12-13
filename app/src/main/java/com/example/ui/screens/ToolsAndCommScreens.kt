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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.NoteAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.AladeenTopBar
import com.example.ui.components.CosmicSpaceBackground
import com.example.ui.components.NeonGlassCard
import com.example.ui.navigation.AladeenRoutes
import com.example.ui.theme.CosmicPurple
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalGold
import com.example.viewmodel.AladeenViewModel
import com.example.viewmodel.DataUiState
import kotlinx.coroutines.launch

private data class ToolGridItem(
    val title: String,
    val icon: ImageVector,
    val accent: Color,
    val onClick: () -> Unit
)

@Composable
fun AllToolsScreen(
    vm: AladeenViewModel,
    onBack: () -> Unit,
    onNavigate: (String) -> Unit
) {
    val flashlightOn by vm.flashlightOn.collectAsStateWithLifecycle()
    val volume by vm.mediaVolume.collectAsStateWithLifecycle()
    val installedApps by vm.installedApps.collectAsStateWithLifecycle()
    val newsState by vm.newsState.collectAsStateWithLifecycle()
    val isOnline by vm.isOnline.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    var quickQuery by remember { mutableStateOf("") }
    var calcExpr by remember { mutableStateOf("250 * 4 + 120") }
    var calcResult by remember { mutableStateOf("") }
    var currAmount by remember { mutableStateOf("100") }
    var currFrom by remember { mutableStateOf("USD") }
    var currTo by remember { mutableStateOf("PKR") }
    var currResult by remember { mutableStateOf("") }
    var brightnessSlider by remember { mutableFloatStateOf(70f) }

    val toolsGrid = listOf(
        ToolGridItem("Voice Control", Icons.Filled.Mic, NeonCyan) { onNavigate(AladeenRoutes.VOICE_ASSISTANT) },
        ToolGridItem("Make Call", Icons.Filled.Call, EmeraldGlow) { onNavigate(AladeenRoutes.CALLS_MESSAGES) },
        ToolGridItem("Send SMS", Icons.Filled.Sms, ElectricBlue) { onNavigate(AladeenRoutes.CALLS_MESSAGES) },
        ToolGridItem("WhatsApp", Icons.AutoMirrored.Filled.Send, EmeraldGlow) { vm.deviceController.openWhatsApp() },
        ToolGridItem("Search Web", Icons.Filled.Search, NeonCyan) { vm.deviceController.searchGoogle(quickQuery.ifBlank { "Pakistan tech news" }) },
        ToolGridItem("Maps", Icons.Filled.Map, RoyalGold) { vm.deviceController.openMaps(quickQuery.ifBlank { "Karachi" }) },
        ToolGridItem("YouTube", Icons.Filled.VideoLibrary, Color(0xFFFF4B4B)) { vm.deviceController.searchYouTube(quickQuery.ifBlank { "Coke Studio" }) },
        ToolGridItem("Music", Icons.Filled.MusicNote, CosmicPurple) { onNavigate(AladeenRoutes.MUSIC_PLAYER) },
        ToolGridItem("Camera", Icons.Filled.CameraAlt, MutedSilver) { vm.deviceController.openCamera() },
        ToolGridItem("Smart Home", Icons.Filled.Home, NeonCyan) { onNavigate(AladeenRoutes.SMART_HOME) },
        ToolGridItem("Reminders", Icons.Filled.NoteAlt, RoyalGold) { onNavigate(AladeenRoutes.REMINDERS) },
        ToolGridItem("Settings", Icons.Filled.Settings, ElectricBlue) { vm.deviceController.openSystemSettings() }
    )

    CosmicSpaceBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            AladeenTopBar(
                title = "Aladeen Tools",
                subtitle = "Device Controls, Internet & Utilities",
                isOnline = isOnline,
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 3x4 Neon Tools Grid matching screenshot
                toolsGrid.chunked(3).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { item ->
                            NeonGlassCard(
                                modifier = Modifier.weight(1f),
                                borderColor = item.accent.copy(alpha = 0.55f),
                                onClick = item.onClick
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(item.icon, contentDescription = item.title, tint = item.accent, modifier = Modifier.size(30.dp))
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PureWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Quick Web / YouTube / Maps Search Bar
                NeonGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Text("Internet Search, Maps & Websites", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = quickQuery,
                            onValueChange = { quickQuery = it },
                            placeholder = { Text("Search query, city, or website URL...", color = MutedSilver) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { vm.deviceController.searchGoogle(quickQuery.ifBlank { "Aladeen AI" }) },
                                modifier = Modifier.weight(1f)
                            ) { Text("Google") }
                            Button(
                                onClick = { vm.deviceController.searchYouTube(quickQuery.ifBlank { "Nasheed" }) },
                                colors = ButtonDefaults.buttonColors(containerColor = CosmicPurple),
                                modifier = Modifier.weight(1f)
                            ) { Text("YouTube") }
                            OutlinedButton(
                                onClick = {
                                    val q = quickQuery.trim()
                                    if ("." in q && " " !in q) vm.deviceController.openUrl(q)
                                    else vm.deviceController.openMaps(q.ifBlank { "Karachi" })
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text(if ("." in quickQuery) "Open URL" else "Maps") }
                        }
                    }
                }

                // Native Device Control Panel
                NeonGlassCard(modifier = Modifier.fillMaxWidth(), borderColor = NeonCyan.copy(alpha = 0.5f)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Android Device Controls", style = MaterialTheme.typography.titleMedium, color = PureWhite, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { vm.toggleFlashlight(!flashlightOn) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (flashlightOn) RoyalGold else ElectricBlue
                                ),
                                modifier = Modifier.weight(1f).testTag("flashlight_toggle_button")
                            ) {
                                Icon(Icons.Filled.FlashlightOn, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (flashlightOn) "Flash ON" else "Flash OFF")
                            }
                            OutlinedButton(
                                onClick = { vm.deviceController.openWifiSettings() },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Wifi, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Wi-Fi")
                            }
                            OutlinedButton(
                                onClick = { vm.deviceController.openBluetoothSettings() },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Bluetooth, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("BT")
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.VolumeUp, contentDescription = null, tint = NeonCyan)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Media Volume: $volume%", style = MaterialTheme.typography.bodyMedium, color = PureWhite)
                        }
                        Slider(
                            value = volume.toFloat(),
                            onValueChange = { vm.setMediaVolume(it.toInt()) },
                            valueRange = 0f..100f,
                            colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.LightMode, contentDescription = null, tint = RoyalGold)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Brightness: ${brightnessSlider.toInt()}%", style = MaterialTheme.typography.bodyMedium, color = PureWhite)
                            }
                            if (!vm.deviceController.canWriteSystemSettings()) {
                                OutlinedButton(onClick = { vm.deviceController.openWriteSettingsPermission() }) {
                                    Text("Allow")
                                }
                            }
                        }
                        Slider(
                            value = brightnessSlider,
                            onValueChange = { brightnessSlider = it },
                            onValueChangeFinished = {
                                val res = vm.deviceController.setScreenBrightness(brightnessSlider.toInt())
                                res.onFailure { vm.showBanner(it.localizedMessage ?: "Permission required") }
                            },
                            valueRange = 5f..100f,
                            colors = SliderDefaults.colors(thumbColor = RoyalGold, activeTrackColor = RoyalGold)
                        )
                    }
                }

                // Calculator & Currency Converter
                NeonGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Calculate, contentDescription = null, tint = NeonCyan)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Calculator", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = calcExpr,
                                onValueChange = { calcExpr = it },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(onClick = {
                                calcResult = vm.evaluateCalculator(calcExpr).fold(
                                    onSuccess = { "= $it" },
                                    onFailure = { it.message ?: "Error" }
                                )
                            }) { Text("=") }
                        }
                        if (calcResult.isNotBlank()) {
                            Text(calcResult, style = MaterialTheme.typography.titleMedium, color = EmeraldGlow)
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.CurrencyExchange, contentDescription = null, tint = RoyalGold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Live Currency Converter", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = currAmount, onValueChange = { currAmount = it }, label = { Text("Amt") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = currFrom, onValueChange = { currFrom = it }, label = { Text("From") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = currTo, onValueChange = { currTo = it }, label = { Text("To") }, modifier = Modifier.weight(1f))
                        }
                        Button(
                            onClick = {
                                val amt = currAmount.toDoubleOrNull() ?: 1.0
                                scope.launch {
                                    currResult = vm.convertCurrency(amt, currFrom, currTo).fold(
                                        onSuccess = { "$amt $currFrom = ${String.format("%.2f", it)} $currTo" },
                                        onFailure = { "Conversion failed: ${it.message}" }
                                    )
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CosmicPurple),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Convert Live Rate") }
                        if (currResult.isNotBlank()) {
                            Text(currResult, style = MaterialTheme.typography.titleMedium, color = NeonCyan)
                        }
                    }
                }

                // Live World News Headlines
                NeonGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Newspaper, contentDescription = null, tint = NeonCyan)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Latest News Updates", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                            }
                            OutlinedButton(onClick = { vm.refreshNews() }) { Text("Refresh") }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        when (val ns = newsState) {
                            is DataUiState.Loading -> Text("Fetching live headlines...", color = MutedSilver)
                            is DataUiState.Error -> Text(ns.message, color = RoyalGold)
                            is DataUiState.Success -> {
                                ns.data.take(5).forEach { headline ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "• ${headline.title}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = PureWhite,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        IconButton(onClick = { vm.deviceController.openUrl(headline.link) }) {
                                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open article", tint = NeonCyan, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Installed Apps Launcher
                if (installedApps.isNotEmpty()) {
                    NeonGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Apps, contentDescription = null, tint = RoyalGold)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Launch Installed Apps", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            installedApps.take(12).chunked(3).forEach { appRow ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    appRow.forEach { app ->
                                        OutlinedButton(
                                            onClick = { vm.deviceController.launchApp(app.packageName) },
                                            modifier = Modifier.weight(1f),
                                            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.4f))
                                        ) {
                                            Text(app.label, maxLines = 1, overflow = TextOverflow.Ellipsis, color = PureWhite)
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
fun CallsAndMessagesScreen(
    vm: AladeenViewModel,
    onBack: () -> Unit
) {
    val contacts by vm.contacts.collectAsStateWithLifecycle()
    val isOnline by vm.isOnline.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var phoneInput by remember { mutableStateOf("") }
    var recipientName by remember { mutableStateOf("") }
    var messageBody by remember { mutableStateOf("") }
    var emailTo by remember { mutableStateOf("") }
    var emailSubject by remember { mutableStateOf("") }

    val contactsPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) vm.loadContacts(searchQuery)
        else vm.showBanner("Contacts permission denied. You can still type any phone number manually.")
    }

    LaunchedEffect(Unit) {
        if (vm.deviceController.isGranted(Manifest.permission.READ_CONTACTS)) {
            vm.loadContacts("")
        }
    }

    CosmicSpaceBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            AladeenTopBar(
                title = "Calls & Messages",
                subtitle = "Confirmation enforced before calls & SMS",
                isOnline = isOnline,
                onBack = onBack
            )

            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Call & SMS") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("WhatsApp & Email") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Contacts") })
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
                    .widthIn(max = 580.dp)
                    .align(Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (selectedTab) {
                    0 -> {
                        NeonGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Phone Call & SMS", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                OutlinedTextField(
                                    value = recipientName,
                                    onValueChange = { recipientName = it },
                                    label = { Text("Contact Name (Optional)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = phoneInput,
                                    onValueChange = { phoneInput = it },
                                    label = { Text("Phone Number") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = messageBody,
                                    onValueChange = { messageBody = it },
                                    label = { Text("SMS Message") },
                                    minLines = 3,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    Button(
                                        onClick = {
                                            if (phoneInput.isNotBlank()) {
                                                vm.requestCallConfirmation(recipientName.ifBlank { phoneInput }, phoneInput)
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldGlow),
                                        modifier = Modifier.weight(1f).testTag("place_call_button")
                                    ) {
                                        Icon(Icons.Filled.Call, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Call")
                                    }
                                    Button(
                                        onClick = {
                                            if (phoneInput.isNotBlank() && messageBody.isNotBlank()) {
                                                vm.requestSmsConfirmation(recipientName.ifBlank { phoneInput }, phoneInput, messageBody)
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                                        modifier = Modifier.weight(1f).testTag("send_sms_button")
                                    ) {
                                        Icon(Icons.Filled.Sms, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Send SMS")
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        NeonGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("WhatsApp Message Draft", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                OutlinedTextField(
                                    value = phoneInput,
                                    onValueChange = { phoneInput = it },
                                    label = { Text("WhatsApp Number (with country code, e.g. 92300...)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = messageBody,
                                    onValueChange = { messageBody = it },
                                    label = { Text("WhatsApp Message") },
                                    minLines = 3,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = { vm.deviceController.openWhatsApp(phoneInput, messageBody) },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldGlow),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Open in WhatsApp")
                                }
                            }
                        }

                        NeonGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Email Drafting", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                OutlinedTextField(value = emailTo, onValueChange = { emailTo = it }, label = { Text("Recipient Email") }, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = emailSubject, onValueChange = { emailSubject = it }, label = { Text("Subject") }, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = messageBody, onValueChange = { messageBody = it }, label = { Text("Email Body") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                                Button(
                                    onClick = { vm.deviceController.draftEmail(emailTo, emailSubject, messageBody) },
                                    colors = ButtonDefaults.buttonColors(containerColor = CosmicPurple),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Filled.Email, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Draft Email")
                                }
                            }
                        }
                    }

                    2 -> {
                        if (!vm.deviceController.isGranted(Manifest.permission.READ_CONTACTS)) {
                            NeonGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Contacts permission allows searching and selecting contacts.", color = MutedSilver)
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Button(onClick = { contactsPermLauncher.launch(Manifest.permission.READ_CONTACTS) }) {
                                        Text("Grant Contacts Access")
                                    }
                                }
                            }
                        } else {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = {
                                    searchQuery = it
                                    vm.loadContacts(it)
                                },
                                label = { Text("Search Contacts") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            contacts.forEach { contact ->
                                NeonGlassCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = {
                                        recipientName = contact.name
                                        phoneInput = contact.phoneNumber
                                        selectedTab = 0
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(contact.name, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                            Text(contact.phoneNumber, style = MaterialTheme.typography.bodyMedium, color = NeonCyan)
                                        }
                                        IconButton(
                                            onClick = { vm.requestCallConfirmation(contact.name, contact.phoneNumber) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Filled.Call, contentDescription = "Call ${contact.name}", tint = EmeraldGlow)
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
