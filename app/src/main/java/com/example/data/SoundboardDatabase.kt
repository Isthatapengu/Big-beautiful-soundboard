package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [WordEntryEntity::class, SentenceSlotEntity::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(SoundboardTypeConverters::class)
abstract class SoundboardDatabase : RoomDatabase() {

    abstract fun soundboardDao(): SoundboardDao

    companion object {
        @Volatile
        private var INSTANCE: SoundboardDatabase? = null

        fun getInstance(context: Context): SoundboardDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SoundboardDatabase::class.java,
                    "bword_soundboard.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
