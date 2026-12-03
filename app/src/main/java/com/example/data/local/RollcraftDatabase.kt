package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [RollHistoryEntity::class, WeightProfileEntity::class],
    version = 1,
    exportSchema = false
)
abstract class RollcraftDatabase : RoomDatabase() {
    abstract fun rollDao(): RollDao

    companion object {
        @Volatile
        private var INSTANCE: RollcraftDatabase? = null

        fun getInstance(context: Context): RollcraftDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    RollcraftDatabase::class.java,
                    "rollcraft_database"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
