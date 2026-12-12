package com.example.superpower33.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "superpower_day_entries",
    indices = [Index(value = ["dayKey", "powerId"], unique = true)]
)
data class SuperPowerSessionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val dayKey: String,
    val monthKey: String,
    val yearKey: String,
    val powerId: String,
    val isSelectedForDay: Boolean = true,
    val isRunning: Boolean = false,
    val lastStartedAtMillis: Long? = null,
    val elapsedSeconds: Int = 0
)