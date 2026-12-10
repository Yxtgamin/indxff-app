package com.indxff.admin.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.indxff.admin.vm.AdminUsersUiState
import com.indxff.core.model.UserProfile
import com.indxff.core.ui.components.IndxffCard
import com.indxff.core.ui.theme.IndxffColors

@Composable
fun AdminUsersScreen(
    uiState: AdminUsersUiState,
    onSearchChange: (String) -> Unit,
    onAdjustPoints: (uid: String, delta: Double, bucket: String, note: String) -> Unit,
    onSetBan: (uid: String, banned: Boolean, reason: String, days: Int) -> Unit,
    onUpdateRole: (uid: String, role: String) -> Unit,
    onDeleteUser: (UserProfile) -> Unit,
    onCleanGhosts: () -> Unit,
) {
    var pointsTarget by remember { mutableStateOf<UserProfile?>(null) }
    var banTarget by remember { mutableStateOf<UserProfile?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            IndxffCard(accentBorder = true) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchChange,
                    label = { Text("Search by Name, Email, or UID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedButton(onClick = onCleanGhosts, modifier = Modifier.fillMaxWidth()) {
                    Text("Clean Ghost Accounts")
                }
                uiState.error?.let { Text(it, color = IndxffColors.DangerRed, style = MaterialTheme.typography.bodySmall) }
                uiState.message?.let { Text(it, color = IndxffColors.SuccessGreen, style = MaterialTheme.typography.bodySmall) }
            }
        }
        items(uiState.filteredUsers, key = { it.uid }) { u ->
            IndxffCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${u.displayName} (${u.role})", fontWeight = FontWeight.Bold)
                    Text(
                        text = if (u.banned) "BANNED" else "ACTIVE",
                        color = if (u.banned) IndxffColors.DangerRed else IndxffColors.SuccessGreen,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(u.email.ifBlank { u.uid }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    text = "Main: ${u.mainVirtualPoints.toLong()} pts • Winning: ${u.winning.toLong()} pts • Matches: ${u.matches}",
                    style = MaterialTheme.typography.labelSmall,
                    color = IndxffColors.MetallicGold,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { pointsTarget = u }) { Text("Points") }
                    OutlinedButton(onClick = {
                        if (u.banned) onSetBan(u.uid, false, "Unbanned by admin", 0) else banTarget = u
                    }) { Text(if (u.banned) "Unban" else "Ban") }
                    OutlinedButton(onClick = {
                        val nextRole = when (u.role) {
                            "user" -> "moderator"
                            "moderator" -> "admin"
                            else -> "user"
                        }
                        onUpdateRole(u.uid, nextRole)
                    }) { Text("Role") }
                    TextButton(onClick = { onDeleteUser(u) }) { Text("Delete", color = IndxffColors.DangerRed) }
                }
            }
        }
    }

    pointsTarget?.let { user ->
        var deltaStr by rememberSaveable { mutableStateOf("50") }
        var bucket by rememberSaveable { mutableStateOf("deposit") }
        var note by rememberSaveable { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { pointsTarget = null },
            title = { Text("Adjust Virtual Points: ${user.displayName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = deltaStr, onValueChange = { deltaStr = it }, label = { Text("Delta (+/- pts)") })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = bucket == "deposit", onClick = { bucket = "deposit" }, label = { Text("Main Pts") })
                        FilterChip(selected = bucket == "winning", onClick = { bucket = "winning" }, label = { Text("Winning Pts") })
                    }
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Reason/Note") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    val delta = deltaStr.toDoubleOrNull() ?: 0.0
                    if (delta != 0.0) onAdjustPoints(user.uid, delta, bucket, note)
                    pointsTarget = null
                }) { Text("Apply") }
            },
            dismissButton = { TextButton(onClick = { pointsTarget = null }) { Text("Cancel") } },
        )
    }

    banTarget?.let { user ->
        var reason by rememberSaveable { mutableStateOf("") }
        var daysStr by rememberSaveable { mutableStateOf("7") }
        AlertDialog(
            onDismissRequest = { banTarget = null },
            title = { Text("Ban Player: ${user.displayName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Reason") })
                    OutlinedTextField(value = daysStr, onValueChange = { daysStr = it }, label = { Text("Days (0 = Permanent)") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSetBan(user.uid, true, reason, daysStr.toIntOrNull() ?: 0)
                    banTarget = null
                }) { Text("Ban User") }
            },
            dismissButton = { TextButton(onClick = { banTarget = null }) { Text("Cancel") } },
        )
    }
}
