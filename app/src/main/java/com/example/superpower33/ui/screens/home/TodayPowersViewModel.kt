package com.example.superpower33.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.superpower33.data.model.SuperPowerType
import com.example.superpower33.data.repository.SuperPowerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TodayPowerUiItem(
    val power: SuperPowerType,
    val elapsedSeconds: Int,
    val remainingSeconds: Int,
    val isRunning: Boolean
)

data class TodayPowersUiState(
    val items: List<TodayPowerUiItem> = emptyList(),
    val selectedPowers: Set<SuperPowerType> = emptySet(),
    val statusMessage: String? = null
)

@HiltViewModel
class TodayPowersViewModel @Inject constructor(
    private val repository: SuperPowerRepository
) : ViewModel() {

    private val tickerMillis = MutableStateFlow(System.currentTimeMillis())
    private val statusMessage = MutableStateFlow<String?>(null)

    init {
        viewModelScope.launch {
            while (true) {
                tickerMillis.value = System.currentTimeMillis()
                delay(1000L)
            }
        }
    }

    val uiState: StateFlow<TodayPowersUiState> = combine(
        repository.observeTodayEntries(),
        tickerMillis,
        statusMessage
    ) { entries, now, message ->
        val selectedEntries = entries.filter { it.isSelectedForDay }
        val items = selectedEntries.map { entry ->
            val power = SuperPowerType.fromId(entry.powerId)
            val elapsed = repository.effectiveElapsedSeconds(entry, now)
            val remaining = (power.dailyLimitSeconds - elapsed).coerceAtLeast(0)
            TodayPowerUiItem(
                power = power,
                elapsedSeconds = elapsed,
                remainingSeconds = remaining,
                isRunning = entry.isRunning
            )
        }
        TodayPowersUiState(
            items = items,
            selectedPowers = items.map { it.power }.toSet(),
            statusMessage = message
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = TodayPowersUiState()
    )

    fun saveDailySelection(powers: List<SuperPowerType>) {
        viewModelScope.launch {
            val result = repository.setSelectedPowersForDay(powers)
            if (result.isFailure) {
                statusMessage.value = result.exceptionOrNull()?.message
            } else {
                statusMessage.value = null
            }
        }
    }

    fun togglePower(power: SuperPowerType) {
        viewModelScope.launch {
            val result = repository.togglePowerTimer(power.id)
            statusMessage.value = result.exceptionOrNull()?.message
        }
    }

    fun clearStatusMessage() {
        statusMessage.value = null
    }
}