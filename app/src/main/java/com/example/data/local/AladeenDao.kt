package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AladeenDao {
    @Query("SELECT * FROM voice_samples ORDER BY createdAtMillis DESC")
    fun observeVoiceSamples(): Flow<List<LocalVoiceSampleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVoiceSample(sample: LocalVoiceSampleEntity): Long

    @Query("DELETE FROM voice_samples WHERE id = :id")
    suspend fun deleteVoiceSample(id: Long)

    @Query("DELETE FROM voice_samples")
    suspend fun clearVoiceSamples()

    @Query("SELECT * FROM local_timers_alarms ORDER BY triggerAtMillis ASC")
    fun observeTimersAlarms(): Flow<List<LocalTimerAlarmEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTimerAlarm(item: LocalTimerAlarmEntity): Long

    @Query("UPDATE local_timers_alarms SET active = :active WHERE id = :id")
    suspend fun setTimerAlarmActive(id: Long, active: Boolean)

    @Query("DELETE FROM local_timers_alarms WHERE id = :id")
    suspend fun deleteTimerAlarm(id: Long)

    @Query("SELECT * FROM offline_notes ORDER BY createdAtMillis DESC")
    fun observeOfflineNotes(): Flow<List<OfflineNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOfflineNote(note: OfflineNoteEntity): Long

    @Query("DELETE FROM offline_notes WHERE id = :id")
    suspend fun deleteOfflineNote(id: Long)
}
