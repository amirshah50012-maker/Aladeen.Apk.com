package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "voice_samples")
data class LocalVoiceSampleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val label: String,
    val filePath: String,
    val durationSec: Int,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "local_timers_alarms")
data class LocalTimerAlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val label: String,
    val kind: String, // "ALARM" or "TIMER"
    val triggerAtMillis: Long,
    val durationSeconds: Int = 0,
    val active: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "offline_notes")
data class OfflineNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val body: String,
    val syncedToCloud: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)
