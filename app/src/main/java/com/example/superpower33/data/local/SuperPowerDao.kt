package com.example.superpower33.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SuperPowerDao {

    @Query("SELECT * FROM superpower_day_entries WHERE dayKey = :dayKey ORDER BY id ASC")
    fun observeEntriesForDay(dayKey: String): Flow<List<SuperPowerSessionEntity>>

    @Query("SELECT * FROM superpower_day_entries WHERE dayKey = :dayKey AND powerId = :powerId LIMIT 1")
    suspend fun getEntry(dayKey: String, powerId: String): SuperPowerSessionEntity?

    @Query("SELECT * FROM superpower_day_entries WHERE dayKey = :dayKey")
    suspend fun getEntriesForDayOnce(dayKey: String): List<SuperPowerSessionEntity>

    @Query("SELECT * FROM superpower_day_entries")
    fun observeAllEntries(): Flow<List<SuperPowerSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEntry(entry: SuperPowerSessionEntity)

    @Update
    suspend fun updateEntry(entry: SuperPowerSessionEntity)

    @Query("DELETE FROM superpower_day_entries WHERE dayKey = :dayKey")
    suspend fun clearEntriesForDay(dayKey: String)
}