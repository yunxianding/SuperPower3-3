package com.example.superpower33.ui.screens.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.superpower33.R
import com.example.superpower33.data.local.SuperPowerSessionEntity
import com.example.superpower33.data.location.LocationProvider
import com.example.superpower33.data.location.UserCoordinates
import com.example.superpower33.data.model.SuperPowerType
import com.example.superpower33.data.repository.SuperPowerRepository
import com.example.superpower33.ui.components.BreathPhase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlin.random.Random
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class BreathworkStage {
    IDLE,
    ACTIVE,
    FINISHED_CHOICE,
    QUIT_FAREWELL
}

data class BreathworkUiState(
    val stage: BreathworkStage = BreathworkStage.IDLE,
    val cycleIndex: Int = 1,
    val totalCycles: Int = 6,
    val phase: BreathPhase = BreathPhase.INHALE,
    val phaseProgress: Float = 0f,
    val elapsedBreathworkSeconds: Float = 0f,
    val showQuitConfirm: Boolean = false
)

enum class FocusStage {
    SETUP,
    ACTIVE,
    COMPLETED
}

data class FocusSprintUiState(
    val stage: FocusStage = FocusStage.SETUP,
    val microGoal: String = "",
    val selectedMinutes: Int = 25,
    val totalSeconds: Int = 25 * 60,
    val remainingSeconds: Int = 25 * 60
)

enum class FunQuestStage {
    ACTIVE_QUEST,
    COMPLETED
}

data class FunQuestUiState(
    val stage: FunQuestStage = FunQuestStage.ACTIVE_QUEST,
    val questResId: Int = R.string.fun_quest_1
)

data class PowerSessionUiState(
    val power: SuperPowerType = SuperPowerType.SUPER_FOCUSED,
    val elapsedSeconds: Int = 0,
    val remainingSeconds: Int = 3 * 60 * 60,
    val isRunning: Boolean = false,
    val coordinates: UserCoordinates? = null,
    val statusMessage: String? = null,
    val breathwork: BreathworkUiState = BreathworkUiState(),
    val focusSprint: FocusSprintUiState = FocusSprintUiState(),
    val funQuest: FunQuestUiState = FunQuestUiState()
)

@HiltViewModel
class PowerSessionViewModel @Inject constructor(
    private val repository: SuperPowerRepository,
    private val locationProvider: LocationProvider
) : ViewModel() {

    private val inhaleSec = 7.5f
    private val holdSec = 7.5f
    private val exhaleSec = 15.0f
    private val cycleDurationSec = inhaleSec + holdSec + exhaleSec
    private val totalCycles = 6

    private val funQuestPool = listOf(
        R.string.fun_quest_1,
        R.string.fun_quest_2,
        R.string.fun_quest_3,
        R.string.fun_quest_4,
        R.string.fun_quest_5,
        R.string.fun_quest_6,
        R.string.fun_quest_7,
        R.string.fun_quest_8
    )

    private val activePowerId = MutableStateFlow(SuperPowerType.SUPER_FOCUSED.id)
    private val tickerMillis = MutableStateFlow(System.currentTimeMillis())
    private val coordinates = MutableStateFlow<UserCoordinates?>(null)
    private val statusMessage = MutableStateFlow<String?>(null)
    private val breathworkState = MutableStateFlow(BreathworkUiState(totalCycles = totalCycles))
    private val focusSprintState = MutableStateFlow(FocusSprintUiState())
    private val funQuestState = MutableStateFlow(
        FunQuestUiState(questResId = funQuestPool[Random.nextInt(funQuestPool.size)])
    )

    private var breathworkJob: Job? = null
    private var focusJob: Job? = null

    init {
        viewModelScope.launch {
            while (true) {
                tickerMillis.value = System.currentTimeMillis()
                delay(1000L)
            }
        }
    }

    val uiState: StateFlow<PowerSessionUiState> = combine(
        activePowerId,
        repository.observeTodayEntries(),
        tickerMillis,
        coordinates,
        statusMessage,
        breathworkState,
        focusSprintState,
        funQuestState
    ) { args ->
        val powerId = args[0] as String
        @Suppress("UNCHECKED_CAST")
        val entries = args[1] as List<SuperPowerSessionEntity>
        val now = args[2] as Long
        val coords = args[3] as UserCoordinates?
        val msg = args[4] as String?
        val bw = args[5] as BreathworkUiState
        val focus = args[6] as FocusSprintUiState
        val funQuest = args[7] as FunQuestUiState

        val power = SuperPowerType.fromId(powerId)
        val entry = entries.firstOrNull { it.powerId == power.id }
        val elapsed = entry?.let { repository.effectiveElapsedSeconds(it, now) } ?: 0
        val remaining = (power.dailyLimitSeconds - elapsed).coerceAtLeast(0)

        PowerSessionUiState(
            power = power,
            elapsedSeconds = elapsed,
            remainingSeconds = remaining,
            isRunning = entry?.isRunning == true,
            coordinates = coords,
            statusMessage = msg,
            breathwork = bw,
            focusSprint = focus,
            funQuest = funQuest
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = PowerSessionUiState()
    )

    fun onScreenOpened(powerId: String) {
        activePowerId.value = powerId
        val power = SuperPowerType.fromId(powerId)
        if (power == SuperPowerType.SUPER_FUN) {
            refreshLocation()
        } else if (power == SuperPowerType.SUPER_CONFIDENT) {
            viewModelScope.launch {
                val res = repository.startPowerTimerIfNeeded(power.id)
                if (res.isFailure) {
                    statusMessage.value = res.exceptionOrNull()?.message
                } else if (breathworkState.value.stage == BreathworkStage.IDLE) {
                    startBreathwork()
                }
            }
        }
    }

    fun shuffleFunQuest() {
        val currentId = funQuestState.value.questResId
        val candidates = funQuestPool.filter { it != currentId }
        val nextId = if (candidates.isNotEmpty()) {
            candidates[Random.nextInt(candidates.size)]
        } else {
            currentId
        }
        funQuestState.value = FunQuestUiState(
            stage = FunQuestStage.ACTIVE_QUEST,
            questResId = nextId
        )
    }

    fun completeFunQuest() {
        funQuestState.value = funQuestState.value.copy(stage = FunQuestStage.COMPLETED)
    }

    fun updateMicroGoal(goal: String) {
        focusSprintState.value = focusSprintState.value.copy(microGoal = goal)
    }

    fun selectFocusDuration(minutes: Int) {
        focusSprintState.value = focusSprintState.value.copy(
            selectedMinutes = minutes,
            totalSeconds = minutes * 60,
            remainingSeconds = minutes * 60
        )
    }

    fun startFocusSprint() {
        val current = focusSprintState.value
        val goal = current.microGoal.trim()
        if (goal.isEmpty()) return

        focusJob?.cancel()
        viewModelScope.launch {
            val res = repository.startPowerTimerIfNeeded(SuperPowerType.SUPER_FOCUSED.id)
            if (res.isFailure) {
                statusMessage.value = res.exceptionOrNull()?.message
                return@launch
            }
            statusMessage.value = null
            val totalSec = current.selectedMinutes * 60
            focusSprintState.value = current.copy(
                stage = FocusStage.ACTIVE,
                microGoal = goal,
                totalSeconds = totalSec,
                remainingSeconds = totalSec
            )

            focusJob = viewModelScope.launch {
                var rem = totalSec
                while (rem > 0) {
                    delay(1000L)
                    rem -= 1
                    focusSprintState.value = focusSprintState.value.copy(remainingSeconds = rem)
                }
                if (uiState.value.isRunning) {
                    repository.togglePowerTimer(SuperPowerType.SUPER_FOCUSED.id)
                }
                focusSprintState.value = focusSprintState.value.copy(stage = FocusStage.COMPLETED)
            }
        }
    }

    fun resetFocusForNewGoal() {
        focusJob?.cancel()
        val mins = focusSprintState.value.selectedMinutes
        focusSprintState.value = FocusSprintUiState(
            stage = FocusStage.SETUP,
            microGoal = "",
            selectedMinutes = mins,
            totalSeconds = mins * 60,
            remainingSeconds = mins * 60
        )
    }

    fun startBreathwork() {
        breathworkJob?.cancel()
        viewModelScope.launch {
            repository.startPowerTimerIfNeeded(SuperPowerType.SUPER_CONFIDENT.id)
        }
        breathworkState.value = BreathworkUiState(
            stage = BreathworkStage.ACTIVE,
            cycleIndex = 1,
            totalCycles = totalCycles,
            phase = BreathPhase.INHALE,
            phaseProgress = 0f,
            elapsedBreathworkSeconds = 0f,
            showQuitConfirm = false
        )

        val totalDurationSec = cycleDurationSec * totalCycles
        val tickMs = 50L
        breathworkJob = viewModelScope.launch {
            var elapsed = 0f
            while (elapsed < totalDurationSec) {
                delay(tickMs)
                if (breathworkState.value.showQuitConfirm) continue
                elapsed = (elapsed + tickMs / 1000f).coerceAtMost(totalDurationSec)
                val currentCycle = ((elapsed / cycleDurationSec).toInt() + 1).coerceIn(1, totalCycles)
                val intoCycle = elapsed % cycleDurationSec

                val (phase, progress) = when {
                    intoCycle < inhaleSec -> BreathPhase.INHALE to (intoCycle / inhaleSec)
                    intoCycle < inhaleSec + holdSec -> BreathPhase.HOLD to ((intoCycle - inhaleSec) / holdSec)
                    else -> BreathPhase.EXHALE to ((intoCycle - inhaleSec - holdSec) / exhaleSec)
                }

                breathworkState.value = BreathworkUiState(
                    stage = BreathworkStage.ACTIVE,
                    cycleIndex = currentCycle,
                    totalCycles = totalCycles,
                    phase = phase,
                    phaseProgress = progress,
                    elapsedBreathworkSeconds = elapsed,
                    showQuitConfirm = false
                )
            }
            breathworkState.value = breathworkState.value.copy(
                stage = BreathworkStage.FINISHED_CHOICE,
                showQuitConfirm = false
            )
        }
    }

    fun requestQuitBreathwork() {
        breathworkState.value = breathworkState.value.copy(showQuitConfirm = true)
    }

    fun dismissQuitDialog() {
        breathworkState.value = breathworkState.value.copy(showQuitConfirm = false)
    }

    fun confirmQuitBreathwork() {
        breathworkJob?.cancel()
        breathworkState.value = breathworkState.value.copy(
            stage = BreathworkStage.QUIT_FAREWELL,
            showQuitConfirm = false
        )
    }

    fun toggleTimer() {
        viewModelScope.launch {
            val result = repository.togglePowerTimer(activePowerId.value)
            statusMessage.value = result.exceptionOrNull()?.message
        }
    }

    fun refreshLocation() {
        viewModelScope.launch {
            coordinates.value = locationProvider.getCurrentCoordinates()
        }
    }

    override fun onCleared() {
        breathworkJob?.cancel()
        focusJob?.cancel()
        super.onCleared()
    }
}