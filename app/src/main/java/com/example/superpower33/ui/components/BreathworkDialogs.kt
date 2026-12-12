package com.example.superpower33.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.superpower33.R

@Composable
fun QuitBreathworkDialog(
    onStay: () -> Unit,
    onConfirmQuit: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onStay,
        title = { Text(stringResource(R.string.confident_quit_title)) },
        text = { Text(stringResource(R.string.confident_quit_body)) },
        confirmButton = {
            TextButton(onClick = onConfirmQuit) {
                Text(stringResource(R.string.confident_quit_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onStay) {
                Text(stringResource(R.string.confident_quit_stay))
            }
        }
    )
}