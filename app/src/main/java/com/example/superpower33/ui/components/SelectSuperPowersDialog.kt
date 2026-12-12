package com.example.superpower33.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.superpower33.R
import com.example.superpower33.data.model.SuperPowerType

@Composable
fun SelectSuperPowersDialog(
    initialSelected: Set<SuperPowerType>,
    onDismiss: () -> Unit,
    onConfirm: (List<SuperPowerType>) -> Unit
) {
    var selected by remember(initialSelected) { mutableStateOf(initialSelected) }
    var limitError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_select_powers_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SuperPowerType.entries.forEach { power ->
                    val checked = power in selected
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { isChecked ->
                                if (!isChecked) {
                                    selected = selected - power
                                    limitError = false
                                } else if (selected.size < 3) {
                                    selected = selected + power
                                    limitError = false
                                } else {
                                    limitError = true
                                }
                            }
                        )
                        Column(modifier = Modifier.padding(start = 8.dp)) {
                            Text(
                                text = stringResource(power.titleRes),
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                text = stringResource(power.descriptionRes),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
                if (limitError) {
                    Text(
                        text = stringResource(R.string.error_max_three_powers),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(selected.toList()) }) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}