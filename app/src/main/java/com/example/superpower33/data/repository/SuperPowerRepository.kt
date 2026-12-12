package com.example.superpower33.data.repository

import com.example.superpower33.data.local.SuperPowerDao
import com.example.superpower33.data.local.SuperPowerSessionEntity
import com.example.superpower33.data.model.SuperPowerType
import com.example.superpower33.data.model.SummaryPeriod
import com.example.superpower33.data.model.UsageSummaryPoint
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class SuperPowerRepository @Inject constructor(
    private val dao: SuperPowerDao
) {
    private val dayFormatter = DateTimeFormatter.ISO_LOCAL_DATE
    private val monthFormatter = DateTimeFormatter.ofPattern("yyyy-MM")
    private val yearFormatter = DateTimeFormatter.ofPattern("yyyy")

    fun todayDayKey(date: LocalDate = LocalDate.now()): String = date.format(dayFormatter)
    fun currentMonthKey(date: LocalDate = LocalDate.now()): String = date.format(monthFormatter)
    fun currentYearKey(date: LocalDate = LocalDate.now()): String = date.format(yearFormatter)

    fun observeTodayEntries(dayKey: String = todayDayKey()): Flow<List<SuperPowerSessionEntity>> {
        return dao.observeEntriesForDay(dayKey)
    }

    fun observeAllEntries(): Flow<List<SuperPowerSessionEntity>> {
        return dao.observeAllEntries()
    }

    suspend fun setSelectedPowersForDay(
        selectedPowers: List<SuperPowerType>,
        date: LocalDate = LocalDate.now()
    ): Result<Unit> {
        if (selectedPowers.size > 3) {
            return Result.failure(IllegalArgumentException("Max 3 superpowers per day"))
        }

        val dayKey = todayDayKey(date)
        val monthKey = currentMonthKey(date)
        val yearKey = currentYearKey(date)
        val selectedIds = selectedPowers.map { it.id }.toSet()
        val existingByPower = dao.getEntriesForDayOnce(dayKey).associateBy { it.powerId }

        for (power in SuperPowerType.entries) {
            val existing = existingByPower[power.id]
            val shouldSelect = power.id in selectedIds
            if (existing != null) {
                val updated = existing.copy(
                    isSelectedForDay = shouldSelect,
                    isRunning = if (shouldSelect) existing.isRunning else false,
                    lastStartedAtMillis = if (shouldSelect) existing.lastStartedAtMillis else null
                )
                dao.updateEntry(updated)
            } else if (shouldSelect) {
                dao.upsertEntry(
                    SuperPowerSessionEntity(
                        dayKey = dayKey,
                        monthKey = monthKey,
                        yearKey = yearKey,
                        powerId = power.id,
                        isSelectedForDay = true,
                        isRunning = false,
                        lastStartedAtMillis = null,
                        elapsedSeconds = 0
                    )
                )
            }
        }
        return Result.success(Unit)
    }

    suspend fun startPowerTimerIfNeeded(
        powerId: String,
        nowMillis: Long = System.currentTimeMillis(),
        date: LocalDate = LocalDate.now()
    ): Result<Unit> {
        val dayKey = todayDayKey(date)
        val existing = dao.getEntry(dayKey, powerId)
            ?: SuperPowerSessionEntity(
                dayKey = dayKey,
                monthKey = currentMonthKey(date),
                yearKey = currentYearKey(date),
                powerId = powerId,
                isSelectedForDay = true
            )
        val limitSeconds = SuperPowerType.fromId(powerId).dailyLimitSeconds
        if (existing.elapsedSeconds >= limitSeconds) {
            return Result.failure(IllegalStateException("Daily 3-hour limit reached"))
        }
        if (!existing.isRunning) {
            dao.upsertEntry(
                existing.copy(
                    isSelectedForDay = true,
                    isRunning = true,
                    lastStartedAtMillis = nowMillis
                )
            )
        }
        return Result.success(Unit)
    }

    suspend fun recordElapsedSeconds(
        powerId: String,
        additionalSeconds: Int,
        date: LocalDate = LocalDate.now()
    ) {
        if (additionalSeconds <= 0) return
        val dayKey = todayDayKey(date)
        val existing = dao.getEntry(dayKey, powerId)
            ?: SuperPowerSessionEntity(
                dayKey = dayKey,
                monthKey = currentMonthKey(date),
                yearKey = currentYearKey(date),
                powerId = powerId,
                isSelectedForDay = true
            )
        val limitSeconds = SuperPowerType.fromId(powerId).dailyLimitSeconds
        val now = System.currentTimeMillis()
        val runningExtra = if (existing.isRunning && existing.lastStartedAtMillis != null) {
            ((now - existing.lastStartedAtMillis) / 1000L).toInt().coerceAtLeast(0)
        } else {
            0
        }
        val updatedElapsed = (existing.elapsedSeconds + runningExtra + additionalSeconds)
            .coerceAtMost(limitSeconds)
        dao.upsertEntry(
            existing.copy(
                elapsedSeconds = updatedElapsed,
                lastStartedAtMillis = if (existing.isRunning) now else null
            )
        )
    }

    suspend fun togglePowerTimer(
        powerId: String,
        nowMillis: Long = System.currentTimeMillis(),
        date: LocalDate = LocalDate.now()
    ): Result<Unit> {
        val dayKey = todayDayKey(date)
        val existing = dao.getEntry(dayKey, powerId)
            ?: SuperPowerSessionEntity(
                dayKey = dayKey,
                monthKey = currentMonthKey(date),
                yearKey = currentYearKey(date),
                powerId = powerId,
                isSelectedForDay = true
            )

        val powerType = SuperPowerType.fromId(powerId)
        val limitSeconds = powerType.dailyLimitSeconds

        return if (existing.isRunning) {
            val deltaSeconds = existing.lastStartedAtMillis?.let { started ->
                ((nowMillis - started) / 1000L).toInt().coerceAtLeast(0)
            } ?: 0
            val newElapsed = (existing.elapsedSeconds + deltaSeconds).coerceAtMost(limitSeconds)
            dao.upsertEntry(
                existing.copy(
                    isRunning = false,
                    lastStartedAtMillis = null,
                    elapsedSeconds = newElapsed
                )
            )
            Result.success(Unit)
        } else {
            if (existing.elapsedSeconds >= limitSeconds) {
                Result.failure(IllegalStateException("Daily 3-hour limit reached"))
            } else {
                dao.upsertEntry(
                    existing.copy(
                        isRunning = true,
                        lastStartedAtMillis = nowMillis
                    )
                )
                Result.success(Unit)
            }
        }
    }

    fun effectiveElapsedSeconds(
        entry: SuperPowerSessionEntity,
        nowMillis: Long = System.currentTimeMillis()
    ): Int {
        val limit = SuperPowerType.fromId(entry.powerId).dailyLimitSeconds
        val runningExtra = if (entry.isRunning && entry.lastStartedAtMillis != null) {
            ((nowMillis - entry.lastStartedAtMillis) / 1000L).toInt().coerceAtLeast(0)
        } else {
            0
        }
        return (entry.elapsedSeconds + runningExtra).coerceAtMost(limit)
    }

    fun observeSummary(
        period: SummaryPeriod,
        nowMillis: Long = System.currentTimeMillis()
    ): Flow<List<UsageSummaryPoint>> {
        return observeAllEntries().map { entries ->
            when (period) {
                SummaryPeriod.DAILY -> {
                    entries.groupBy { it.dayKey }
                        .toSortedMap()
                        .map { (key, dayEntries) ->
                            UsageSummaryPoint(
                                label = key,
                                secondsUsed = dayEntries.sumOf { effectiveElapsedSeconds(it, nowMillis) }
                            )
                        }
                }
                SummaryPeriod.MONTHLY -> {
                    entries.groupBy { it.monthKey }
                        .toSortedMap()
                        .map { (key, monthEntries) ->
                            UsageSummaryPoint(
                                label = key,
                                secondsUsed = monthEntries.sumOf { effectiveElapsedSeconds(it, nowMillis) }
                            )
                        }
                }
                SummaryPeriod.YEARLY -> {
                    entries.groupBy { it.yearKey }
                        .toSortedMap()
                        .map { (key, yearEntries) ->
                            UsageSummaryPoint(
                                label = key,
                                secondsUsed = yearEntries.sumOf { effectiveElapsedSeconds(it, nowMillis) }
                            )
                        }
                }
            }
        }
    }
}