package com.indxff.user.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.indxff.core.model.Match
import com.indxff.core.util.ValidationUtils
import com.indxff.user.data.JoinPlayerInput

@Composable
fun JoinMatchDialog(
    match: Match,
    availablePoints: Double,
    onDismiss: () -> Unit,
    onConfirm: (List<JoinPlayerInput>) -> Unit,
) {
    val count = match.teamSize
    val igns = remember(count) { mutableStateListOf(*Array(count) { "" }) }
    val uids = remember(count) { mutableStateListOf(*Array(count) { "" }) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Join ${match.title}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Available Virtual Points: ${ValidationUtils.formatPoints(availablePoints)}\nEntry Fee: ${ValidationUtils.formatPoints(match.entry)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                for (i in 0 until count) {
                    OutlinedTextField(
                        value = igns[i],
                        onValueChange = { igns[i] = it },
                        label = { Text("Player ${i + 1} In-Game Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = uids[i],
                        onValueChange = { uids[i] = it },
                        label = { Text("Player ${i + 1} Game UID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val list = (0 until count).map { idx -> JoinPlayerInput(igns[idx], uids[idx]) }
                    onConfirm(list)
                },
            ) {
                Text("Confirm Join")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
