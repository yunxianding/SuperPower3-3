package com.example.superpower33.ui.screens.detail

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.superpower33.R
import com.example.superpower33.data.model.SuperPowerType
import com.example.superpower33.ui.components.BreathPhase
import com.example.superpower33.ui.components.PowerRingCanvas
import com.example.superpower33.ui.components.QuitBreathworkDialog
import com.example.superpower33.ui.components.SunBreathCanvas
import com.example.superpower33.ui.screens.home.formatDurationShort

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PowerSessionScreen(
    powerId: String,
    onNavigateBack: () -> Unit,
    viewModel: PowerSessionViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshLocation()
    }

    LaunchedEffect(powerId) {
        viewModel.onScreenOpened(powerId)
        if (SuperPowerType.fromId(powerId) == SuperPowerType.SUPER_FUN) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    val isFocusLocked = state.power == SuperPowerType.SUPER_FOCUSED &&
            state.focusSprint.stage == FocusStage.ACTIVE

    BackHandler(enabled = isFocusLocked) {
        // Locked until the micro-goal timer finishes
    }

    if (state.breathwork.showQuitConfirm) {
        QuitBreathworkDialog(
            onStay = { viewModel.dismissQuitDialog() },
            onConfirmQuit = { viewModel.confirmQuitBreathwork() }
        )
    }

    val showTopBarQuit = state.power == SuperPowerType.SUPER_CONFIDENT &&
            state.breathwork.stage == BreathworkStage.ACTIVE

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(state.power.titleRes)) },
                navigationIcon = {
                    if (!isFocusLocked) {
                        IconButton(onClick = onNavigateBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.action_back)
                            )
                        }
                    }
                },
                actions = {
                    if (showTopBarQuit) {
                        TextButton(onClick = { viewModel.requestQuitBreathwork() }) {
                            Text(
                                text = stringResource(R.string.confident_quit_button),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(
                    R.string.label_remaining_fmt,
                    formatDurationShort(state.remainingSeconds)
                ),
                style = MaterialTheme.typography.titleMedium
            )

            when (state.power) {
                SuperPowerType.SUPER_FOCUSED -> {
                    SuperFocusedContent(
                        focus = state.focusSprint,
                        onGoalChange = { viewModel.updateMicroGoal(it) },
                        onSelectDuration = { viewModel.selectFocusDuration(it) },
                        onStartSprint = { viewModel.startFocusSprint() },
                        onNewGoal = { viewModel.resetFocusForNewGoal() },
                        onBackToMain = onNavigateBack
                    )
                }

                SuperPowerType.SUPER_CONFIDENT -> {
                    SuperConfidentContent(
                        state = state,
                        onStartBreathwork = { viewModel.startBreathwork() },
                        onBackToMain = onNavigateBack
                    )
                }

                SuperPowerType.SUPER_FUN -> {
                    SuperFunContent(
                        state = state,
                        onToggleTimer = { viewModel.toggleTimer() },
                        onShuffleQuest = { viewModel.shuffleFunQuest() },
                        onCompleteQuest = { viewModel.completeFunQuest() },
                        onBackToMain = onNavigateBack
                    )
                }
            }

            state.statusMessage?.let { msg ->
                Text(
                    text = msg,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun SuperFunContent(
    state: PowerSessionUiState,
    onToggleTimer: () -> Unit,
    onShuffleQuest: () -> Unit,
    onCompleteQuest: () -> Unit,
    onBackToMain: () -> Unit
) {
    val funState = state.funQuest

    Card(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.fun_intro_guide),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(14.dp)
        )
    }

    when (funState.stage) {
        FunQuestStage.ACTIVE_QUEST -> {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.fun_quest_header),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(funState.questResId),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }

            OutlinedButton(
                onClick = onShuffleQuest,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.fun_shuffle_button))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onToggleTimer,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        stringResource(
                            if (state.isRunning) R.string.action_stop else R.string.action_start
                        )
                    )
                }
                OutlinedButton(
                    onClick = onCompleteQuest,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.fun_complete_quest_button))
                }
            }
        }

        FunQuestStage.COMPLETED -> {
            Card(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.fun_complete_message),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(14.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onShuffleQuest,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.fun_new_quest_button))
                }
                Button(
                    onClick = onBackToMain,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.fun_done_button))
                }
            }
        }
    }

    val coords = state.coordinates
    Text(
        text = if (coords != null) {
            stringResource(R.string.fun_location_fmt, coords.latitude, coords.longitude)
        } else {
            stringResource(R.string.location_unavailable)
        },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun SuperFocusedContent(
    focus: FocusSprintUiState,
    onGoalChange: (String) -> Unit,
    onSelectDuration: (Int) -> Unit,
    onStartSprint: () -> Unit,
    onNewGoal: () -> Unit,
    onBackToMain: () -> Unit
) {
    when (focus.stage) {
        FocusStage.SETUP -> {
            Card(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.focused_intro_guide),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(14.dp)
                )
            }

            OutlinedTextField(
                value = focus.microGoal,
                onValueChange = onGoalChange,
                label = { Text(stringResource(R.string.focused_goal_label)) },
                placeholder = { Text(stringResource(R.string.focused_goal_placeholder)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = stringResource(R.string.focused_duration_label),
                style = MaterialTheme.typography.labelLarge
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = focus.selectedMinutes == 15,
                    onClick = { onSelectDuration(15) },
                    label = { Text(stringResource(R.string.focused_duration_15m)) }
                )
                FilterChip(
                    selected = focus.selectedMinutes == 25,
                    onClick = { onSelectDuration(25) },
                    label = { Text(stringResource(R.string.focused_duration_25m)) }
                )
                FilterChip(
                    selected = focus.selectedMinutes == 45,
                    onClick = { onSelectDuration(45) },
                    label = { Text(stringResource(R.string.focused_duration_45m)) }
                )
            }

            Button(
                onClick = onStartSprint,
                enabled = focus.microGoal.trim().isNotEmpty(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.focused_start_button))
            }
        }

        FocusStage.ACTIVE -> {
            val ringProgress = if (focus.totalSeconds > 0) {
                focus.remainingSeconds.toFloat() / focus.totalSeconds.toFloat()
            } else {
                0f
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = focus.microGoal,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(14.dp)
                )
            }

            PowerRingCanvas(
                progress = ringProgress,
                centerText = formatDurationShort(focus.remainingSeconds),
                ringSize = 200.dp,
                strokeWidth = 16.dp,
                activeColor = Color(0xFFFFC93C)
            )

            Text(
                text = stringResource(R.string.focused_locked_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        FocusStage.COMPLETED -> {
            Card(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.focused_complete_message),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(14.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onNewGoal,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.focused_another_goal_button))
                }
                Button(
                    onClick = onBackToMain,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.focused_done_button))
                }
            }
        }
    }
}

@Composable
private fun SuperConfidentContent(
    state: PowerSessionUiState,
    onStartBreathwork: () -> Unit,
    onBackToMain: () -> Unit
) {
    val bw = state.breathwork
    val phaseTextRes = when (bw.phase) {
        BreathPhase.INHALE -> R.string.confident_phase_inhale
        BreathPhase.HOLD -> R.string.confident_phase_hold
        BreathPhase.EXHALE -> R.string.confident_phase_exhale
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.confident_intro_guide),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(14.dp)
        )
    }

    SunBreathCanvas(
        phase = bw.phase,
        phaseProgress = bw.phaseProgress
    )

    when (bw.stage) {
        BreathworkStage.IDLE -> {
            Button(
                onClick = onStartBreathwork,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.confident_start_breathwork))
            }
        }

        BreathworkStage.ACTIVE -> {
            Text(
                text = stringResource(R.string.confident_cycle_fmt, bw.cycleIndex, bw.totalCycles),
                style = MaterialTheme.typography.labelLarge
            )
            Text(
                text = stringResource(phaseTextRes),
                style = MaterialTheme.typography.titleMedium
            )
        }

        BreathworkStage.FINISHED_CHOICE -> {
            Card(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.confident_complete_message),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(14.dp)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onStartBreathwork,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.confident_repeat_button))
                }
                Button(
                    onClick = onBackToMain,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.confident_done_button))
                }
            }
        }

        BreathworkStage.QUIT_FAREWELL -> {
            Card(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.confident_quit_farewell),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(14.dp)
                )
            }
            Button(
                onClick = onBackToMain,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.confident_done_button))
            }
        }
    }
}