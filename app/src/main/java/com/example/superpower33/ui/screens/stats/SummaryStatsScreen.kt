package com.example.superpower33.ui.screens.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.superpower33.R
import com.example.superpower33.data.model.SummaryPeriod
import com.example.superpower33.ui.components.SummaryBarChart
import com.example.superpower33.ui.screens.home.formatDurationShort

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SummaryStatsScreen(
    onNavigateBack: () -> Unit,
    viewModel: SummaryStatsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.title_summary)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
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
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = state.period == SummaryPeriod.DAILY,
                    onClick = { viewModel.selectPeriod(SummaryPeriod.DAILY) },
                    label = { Text(stringResource(R.string.label_tab_daily)) }
                )
                FilterChip(
                    selected = state.period == SummaryPeriod.MONTHLY,
                    onClick = { viewModel.selectPeriod(SummaryPeriod.MONTHLY) },
                    label = { Text(stringResource(R.string.label_tab_monthly)) }
                )
                FilterChip(
                    selected = state.period == SummaryPeriod.YEARLY,
                    onClick = { viewModel.selectPeriod(SummaryPeriod.YEARLY) },
                    label = { Text(stringResource(R.string.label_tab_yearly)) }
                )
            }

            SummaryBarChart(points = state.points)

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(state.points, key = { it.label }) { point ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = point.label)
                            Text(
                                text = stringResource(
                                    R.string.label_used_fmt,
                                    formatDurationShort(point.secondsUsed)
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}
