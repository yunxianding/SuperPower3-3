package com.example.superpower33.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [SuperPowerSessionEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun superPowerDao(): SuperPowerDao
}