package com.example.superpower33.ui.screens.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.superpower33.R
import com.example.superpower33.data.model.SuperPowerType
import com.example.superpower33.ui.components.PowerRingCanvas
import com.example.superpower33.ui.components.SelectSuperPowersDialog
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayPowersScreen(
    onOpenSession: (String) -> Unit,
    onOpenStats: () -> Unit,
    viewModel: TodayPowersViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showPicker by remember { mutableStateOf(false) }
    var pendingConfidentPrompt by remember { mutableStateOf(false) }

    if (showPicker) {
        SelectSuperPowersDialog(
            initialSelected = state.selectedPowers,
            onDismiss = { showPicker = false },
            onConfirm = { chosen ->
                viewModel.saveDailySelection(chosen)
                showPicker = false
                if (SuperPowerType.SUPER_CONFIDENT in chosen) {
                    pendingConfidentPrompt = true
                }
            }
        )
    }

    if (pendingConfidentPrompt) {
        AlertDialog(
            onDismissRequest = { pendingConfidentPrompt = false },
            title = { Text(stringResource(R.string.power_confident)) },
            text = { Text(stringResource(R.string.confident_welcome_prompt)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingConfidentPrompt = false
                        onOpenSession(SuperPowerType.SUPER_CONFIDENT.id)
                    }
                ) {
                    Text(stringResource(R.string.confident_start_breathwork))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingConfidentPrompt = false }) {
                    Text(stringResource(R.string.confident_later))
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.title_today_powers)) },
                actions = {
                    TextButton(onClick = onOpenStats) {
                        Text(stringResource(R.string.action_view_stats))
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = { showPicker = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.action_choose_powers))
            }

            state.statusMessage?.let { msg ->
                Text(
                    text = msg,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            LazyColumn(
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(state.items, key = { it.power.id }) { item ->
                    SuperPowerCard(
                        item = item,
                        onCardClick = { onOpenSession(item.power.id) },
                        onToggleClick = { viewModel.togglePower(item.power) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SuperPowerCard(
    item: TodayPowerUiItem,
    onCardClick: () -> Unit,
    onToggleClick: () -> Unit
) {
    val progress = item.elapsedSeconds.toFloat() / item.power.dailyLimitSeconds.toFloat()
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onCardClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            PowerRingCanvas(
                progress = progress,
                centerText = formatDurationShort(item.remainingSeconds),
                ringSize = 76.dp,
                strokeWidth = 7.dp
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp)
            ) {
                Text(
                    text = stringResource(item.power.titleRes),
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = stringResource(
                        R.string.label_remaining_fmt,
                        formatDurationShort(item.remainingSeconds)
                    ),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Button(onClick = onToggleClick) {
                Text(
                    stringResource(
                        if (item.isRunning) R.string.action_stop else R.string.action_start
                    )
                )
            }
        }

        if (item.power == SuperPowerType.SUPER_CONFIDENT && item.isRunning) {
            Text(
                text = stringResource(R.string.confident_active_banner),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

internal fun formatDurationShort(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val hours = safe / 3600
    val minutes = (safe % 3600) / 60
    val seconds = safe % 60
    return if (hours > 0) {
        String.format(Locale.US, "%dh %02dm", hours, minutes)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}