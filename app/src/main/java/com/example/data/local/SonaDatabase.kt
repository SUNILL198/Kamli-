package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ChatMessageEntity::class, OfflineNoteEntity::class],
    version = 1,
    exportSchema = false
)
abstract class SonaDatabase : RoomDatabase() {
    abstract fun sonaDao(): SonaDao

    companion object {
        @Volatile
        private var INSTANCE: SonaDatabase? = null

        fun getInstance(context: Context): SonaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SonaDatabase::class.java,
                    "sona_ai_database"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
