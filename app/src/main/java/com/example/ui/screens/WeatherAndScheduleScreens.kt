package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.ui.components.CosmicSpaceBackground
import com.example.ui.components.NeonGlassCard
import com.example.ui.theme.CosmicPurple
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalGold
import com.example.viewmodel.AladeenViewModel
import com.example.viewmodel.DataUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun WeatherScreen(
    vm: AladeenViewModel,
    onBack: () -> Unit
) {
    val weatherState by vm.weatherState.collectAsStateWithLifecycle()
    val localPrefs by vm.localPrefs.collectAsStateWithLifecycle()
    val isOnline by vm.isOnline.collectAsStateWithLifecycle()

    var cityInput by remember { mutableStateOf(localPrefs.preferredWeatherCity) }

    CosmicSpaceBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            AladeenTopBar(
                title = "Live Weather",
                subtitle = "Powered by Open-Meteo",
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = cityInput,
                        onValueChange = { cityInput = it },
                        label = { Text("City Name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { vm.refreshWeather(cityInput) },
                        modifier = Modifier.height(54.dp)
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Search weather")
                    }
                }

                when (val state = weatherState) {
                    is DataUiState.Loading -> {
                        Box(modifier = Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = NeonCyan)
                        }
                    }
                    is DataUiState.Error -> {
                        NeonGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(state.message, color = RoyalGold)
                        }
                    }
                    is DataUiState.Success -> {
                        val w = state.data
                        NeonGlassCard(modifier = Modifier.fillMaxWidth(), borderColor = NeonCyan.copy(alpha = 0.6f)) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Filled.WbSunny, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(64.dp))
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("${w.city} ${if (w.country.isNotBlank()) "• ${w.country}" else ""}", style = MaterialTheme.typography.titleLarge, color = PureWhite)
                                Text("${w.temperatureC.toInt()}°C", style = MaterialTheme.typography.displayLarge, color = NeonCyan, fontWeight = FontWeight.Bold)
                                Text(w.condition, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("Feels Like", style = MaterialTheme.typography.labelSmall, color = MutedSilver)
                                        Text("${w.feelsLikeC.toInt()}°C", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("Humidity", style = MaterialTheme.typography.labelSmall, color = MutedSilver)
                                        Text("${w.humidityPercent}%", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("Wind", style = MaterialTheme.typography.labelSmall, color = MutedSilver)
                                        Text("${w.windKmh} km/h", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                    }
                                }
                            }
                        }

                        Text("5-Day Forecast", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                        w.daily.forEach { day ->
                            NeonGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(day.dateLabel, style = MaterialTheme.typography.bodyLarge, color = PureWhite)
                                    Text(day.condition, style = MaterialTheme.typography.bodyMedium, color = MutedSilver)
                                    Text("${day.minTempC.toInt()}° / ${day.maxTempC.toInt()}°C", style = MaterialTheme.typography.titleMedium, color = NeonCyan)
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
fun RemindersScreen(
    vm: AladeenViewModel,
    onBack: () -> Unit
) {
    val remindersState by vm.remindersState.collectAsStateWithLifecycle()
    val localTimers by vm.localTimersAlarms.collectAsStateWithLifecycle()
    val offlineNotes by vm.offlineNotes.collectAsStateWithLifecycle()
    val isOnline by vm.isOnline.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    var titleInput by remember { mutableStateOf("") }
    var detailsInput by remember { mutableStateOf("") }
    var delayMinutes by remember { mutableStateOf("10") }
    var recurrence by remember { mutableStateOf("NONE") }
    var timerMinutes by remember { mutableStateOf("5") }

    val dateFormatter = remember { SimpleDateFormat("MMM d • hh:mm a", Locale.getDefault()) }

    CosmicSpaceBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            AladeenTopBar(
                title = "Reminders & Tasks",
                subtitle = "AlarmManager + Cloud & Offline Sync",
                isOnline = isOnline,
                onBack = onBack
            )

            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Reminders") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Alarms/Timers") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Notes/Shop") })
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
                        // Reminder Creator matching screenshot
                        NeonGlassCard(modifier = Modifier.fillMaxWidth(), borderColor = NeonCyan.copy(alpha = 0.55f)) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.WaterDrop, contentDescription = null, tint = NeonCyan)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Create Reminder", style = MaterialTheme.typography.titleMedium, color = PureWhite, fontWeight = FontWeight.Bold)
                                }
                                OutlinedTextField(
                                    value = titleInput,
                                    onValueChange = { titleInput = it },
                                    label = { Text("Remind me to... (e.g., Drink Water)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = detailsInput,
                                    onValueChange = { detailsInput = it },
                                    label = { Text("Notes / Details") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = delayMinutes,
                                    onValueChange = { delayMinutes = it.filter { ch -> ch.isDigit() } },
                                    label = { Text("Remind after (minutes)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("NONE", "DAILY", "WEEKLY").forEach { rec ->
                                        FilterChip(
                                            selected = recurrence == rec,
                                            onClick = { recurrence = rec },
                                            label = { Text(rec) }
                                        )
                                    }
                                }
                                Button(
                                    onClick = {
                                        if (titleInput.isNotBlank()) {
                                            val mins = delayMinutes.toLongOrNull()?.coerceAtLeast(1L) ?: 10L
                                            vm.createReminder(
                                                title = titleInput,
                                                details = detailsInput,
                                                kind = "REMINDER",
                                                triggerAtMillis = System.currentTimeMillis() + mins * 60_000L,
                                                recurrence = recurrence
                                            )
                                            titleInput = ""
                                            detailsInput = ""
                                        }
                                    },
                                    shape = RoundedCornerShape(24.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = CosmicPurple),
                                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("set_reminder_button")
                                ) {
                                    Icon(Icons.Filled.NotificationsActive, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Set Reminder", fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        val reminders = (remindersState as? DataUiState.Success)?.data.orEmpty()
                        reminders.forEach { item ->
                            NeonGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(onClick = { vm.toggleReminderDone(item) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                                        Icon(
                                            Icons.Filled.CheckCircle,
                                            contentDescription = "Toggle complete",
                                            tint = if (item.completed) EmeraldGlow else MutedSilver
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.title, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                        Text(
                                            text = "${item.kind} • ${dateFormatter.format(Date(item.triggerAtMillis))} • ${item.recurrence}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = NeonCyan
                                        )
                                    }
                                    IconButton(onClick = { vm.deleteReminder(item) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = MutedSilver)
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        // Offline Alarms & Timers (Room + AlarmManager)
                        NeonGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Offline Alarms & Timers", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                OutlinedTextField(
                                    value = timerMinutes,
                                    onValueChange = { timerMinutes = it.filter { c -> c.isDigit() } },
                                    label = { Text("Minutes from now") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(
                                        onClick = {
                                            val mins = timerMinutes.toIntOrNull()?.coerceAtLeast(1) ?: 5
                                            vm.createLocalTimerOrAlarm("$mins Min Timer", "TIMER", System.currentTimeMillis() + mins * 60_000L, mins * 60)
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Filled.Timer, contentDescription = null)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Start Timer")
                                    }
                                    Button(
                                        onClick = {
                                            val mins = timerMinutes.toIntOrNull()?.coerceAtLeast(1) ?: 10
                                            vm.createLocalTimerOrAlarm("Aladeen Alarm", "ALARM", System.currentTimeMillis() + mins * 60_000L, 0)
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = CosmicPurple),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Filled.Alarm, contentDescription = null)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Set Alarm")
                                    }
                                }
                            }
                        }

                        localTimers.forEach { t ->
                            NeonGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        if (t.kind == "TIMER") Icons.Filled.Timer else Icons.Filled.Alarm,
                                        contentDescription = null,
                                        tint = RoyalGold
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(t.label, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                        Text("Triggers ${dateFormatter.format(Date(t.triggerAtMillis))}", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                                    }
                                    IconButton(onClick = { vm.deleteLocalTimerAlarm(t) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = MutedSilver)
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        // Notes & Shopping List (works both online & offline)
                        NeonGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Notes & Shopping List", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                OutlinedTextField(value = titleInput, onValueChange = { titleInput = it }, label = { Text("Title / Item") }, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = detailsInput, onValueChange = { detailsInput = it }, label = { Text("Details") }, modifier = Modifier.fillMaxWidth())
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            if (titleInput.isNotBlank()) {
                                                vm.saveOfflineNote(titleInput, detailsInput)
                                                titleInput = ""
                                                detailsInput = ""
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Save Local Note") }
                                    OutlinedButton(
                                        onClick = {
                                            if (titleInput.isNotBlank()) {
                                                vm.createReminder(titleInput, detailsInput, "SHOPPING", System.currentTimeMillis())
                                                titleInput = ""
                                                detailsInput = ""
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Add Shopping") }
                                }
                            }
                        }

                        offlineNotes.forEach { note ->
                            NeonGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(note.title, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                        if (note.body.isNotBlank()) Text(note.body, style = MaterialTheme.typography.bodyMedium, color = MutedSilver)
                                    }
                                    IconButton(onClick = { vm.deleteOfflineNote(note.id) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete note", tint = MutedSilver)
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
fun CalendarScreen(
    vm: AladeenViewModel,
    onBack: () -> Unit
) {
    val remindersState by vm.remindersState.collectAsStateWithLifecycle()
    val isOnline by vm.isOnline.collectAsStateWithLifecycle()

    var eventTitle by remember { mutableStateOf("") }
    var isBirthday by remember { mutableStateOf(false) }
    var daysAhead by remember { mutableStateOf("1") }
    val dateFmt = remember { SimpleDateFormat("EEE, MMM d, yyyy", Locale.getDefault()) }

    CosmicSpaceBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            AladeenTopBar(
                title = "Calendar & Birthdays",
                subtitle = "Personal schedules & recurring events",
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
                NeonGlassCard(modifier = Modifier.fillMaxWidth(), borderColor = CosmicPurple.copy(alpha = 0.6f)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Schedule Event or Birthday", style = MaterialTheme.typography.titleMedium, color = PureWhite, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = eventTitle,
                            onValueChange = { eventTitle = it },
                            label = { Text("Event or Birthday Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = daysAhead,
                            onValueChange = { daysAhead = it.filter { c -> c.isDigit() } },
                            label = { Text("Days from today (0 = today)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = !isBirthday, onClick = { isBirthday = false }, label = { Text("Calendar Event") })
                            FilterChip(selected = isBirthday, onClick = { isBirthday = true }, label = { Text("Birthday (Yearly)") })
                        }
                        Button(
                            onClick = {
                                if (eventTitle.isNotBlank()) {
                                    val days = daysAhead.toLongOrNull() ?: 1L
                                    val trigger = System.currentTimeMillis() + days * 86_400_000L
                                    vm.createReminder(
                                        title = if (isBirthday) "🎂 $eventTitle" else eventTitle,
                                        details = if (isBirthday) "Birthday Reminder" else "Calendar Event",
                                        kind = "EVENT",
                                        triggerAtMillis = trigger,
                                        recurrence = if (isBirthday) "YEARLY" else "NONE"
                                    )
                                    eventTitle = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add to Schedule")
                        }
                    }
                }

                val events = (remindersState as? DataUiState.Success)?.data.orEmpty()
                    .filter { it.kind == "EVENT" || it.kind == "REMINDER" }

                if (events.isEmpty()) {
                    NeonGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("No upcoming events scheduled yet.", color = MutedSilver)
                    }
                } else {
                    events.forEach { ev ->
                        NeonGlassCard(modifier = Modifier.fillMaxWidth(), borderColor = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.4f)).brush.let { NeonCyan.copy(alpha = 0.4f) }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    if (ev.recurrence == "YEARLY") Icons.Filled.Cake else Icons.Filled.CalendarMonth,
                                    contentDescription = null,
                                    tint = if (ev.recurrence == "YEARLY") RoyalGold else NeonCyan
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ev.title, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                    Text("${dateFmt.format(Date(ev.triggerAtMillis))} • ${ev.recurrence}", style = MaterialTheme.typography.labelSmall, color = MutedSilver)
                                }
                                IconButton(onClick = { vm.deleteReminder(ev) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete event", tint = MutedSilver)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
