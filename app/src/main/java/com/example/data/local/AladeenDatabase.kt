package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        LocalVoiceSampleEntity::class,
        LocalTimerAlarmEntity::class,
        OfflineNoteEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AladeenDatabase : RoomDatabase() {
    abstract fun aladeenDao(): AladeenDao

    companion object {
        @Volatile
        private var INSTANCE: AladeenDatabase? = null

        fun getInstance(context: Context): AladeenDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AladeenDatabase::class.java,
                    "aladeen_local.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
