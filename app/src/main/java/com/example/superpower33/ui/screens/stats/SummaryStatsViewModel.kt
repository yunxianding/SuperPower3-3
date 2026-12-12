package com.example.superpower33.ui.screens.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.superpower33.data.model.SummaryPeriod
import com.example.superpower33.data.model.UsageSummaryPoint
import com.example.superpower33.data.repository.SuperPowerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

data class SummaryStatsUiState(
    val period: SummaryPeriod = SummaryPeriod.DAILY,
    val points: List<UsageSummaryPoint> = emptyList()
)

@HiltViewModel
class SummaryStatsViewModel @Inject constructor(
    private val repository: SuperPowerRepository
) : ViewModel() {

    private val selectedPeriod = MutableStateFlow(SummaryPeriod.DAILY)

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<SummaryStatsUiState> = selectedPeriod
        .flatMapLatest { period ->
            repository.observeSummary(period).combine(selectedPeriod) { points, currentPeriod ->
                SummaryStatsUiState(
                    period = currentPeriod,
                    points = points
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = SummaryStatsUiState()
        )

    fun selectPeriod(period: SummaryPeriod) {
        selectedPeriod.value = period
    }
}