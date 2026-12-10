package com.indxff.admin.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.indxff.admin.vm.AdminTournamentsUiState
import com.indxff.core.model.Match
import com.indxff.core.ui.components.IndxffCard
import com.indxff.core.ui.theme.IndxffColors

@Composable
fun AdminTournamentsScreen(
    uiState: AdminTournamentsUiState,
    onSaveMatch: (Match) -> Unit,
    onDuplicateMatch: (Match) -> Unit,
    onUpdateRoom: (dbKey: String, roomId: String, roomPass: String, status: String, modUid: String) -> Unit,
    onCancelRefund: (Match) -> Unit,
    onDeleteMatch: (String) -> Unit,
) {
    var editingMatch by remember { mutableStateOf<Match?>(null) }
    var roomTarget by remember { mutableStateOf<Match?>(null) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editingMatch = Match(status = "Upcoming", type = "Solo", total = 48) },
                containerColor = IndxffColors.ElectricBlue,
                contentColor = Color.White,
            ) { Icon(Icons.Filled.Add, contentDescription = "Create Match") }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                uiState.message?.let { Text(it, color = IndxffColors.SuccessGreen, style = MaterialTheme.typography.bodySmall) }
                uiState.error?.let { Text(it, color = IndxffColors.DangerRed, style = MaterialTheme.typography.bodySmall) }
            }
            items(uiState.matches, key = { it.dbKey }) { m ->
                IndxffCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(m.title, fontWeight = FontWeight.Bold)
                        Text(m.status, color = IndxffColors.MetallicGold, fontWeight = FontWeight.SemiBold)
                    }
                    Text(
                        text = "${m.type} • ${m.map} • Entry ${m.entry.toLong()} pts • Prize ${m.totalPrize.toLong()} pts • ${m.joined}/${m.total}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { roomTarget = m }) { Text("Room/Mod") }
                        OutlinedButton(onClick = { editingMatch = m }) { Text("Edit") }
                        OutlinedButton(onClick = { onDuplicateMatch(m) }) { Text("Copy") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { onCancelRefund(m) }) { Text("Cancel & Refund") }
                        TextButton(onClick = { onDeleteMatch(m.dbKey) }) { Text("Delete", color = IndxffColors.DangerRed) }
                    }
                }
            }
        }
    }

    editingMatch?.let { m ->
        var title by rememberSaveable { mutableStateOf(m.title) }
        var map by rememberSaveable { mutableStateOf(m.map.ifBlank { "Bermuda" }) }
        var type by rememberSaveable { mutableStateOf(m.type.ifBlank { "Solo" }) }
        var catId by rememberSaveable { mutableStateOf(m.categoryId) }
        var entry by rememberSaveable { mutableStateOf(m.entry.toLong().toString()) }
        var prize by rememberSaveable { mutableStateOf(m.totalPrize.toLong().toString()) }
        var total by rememberSaveable { mutableStateOf(m.total.toString()) }
        var time by rememberSaveable { mutableStateOf(m.time.ifBlank { "8:00 PM" }) }
        AlertDialog(
            onDismissRequest = { editingMatch = null },
            title = { Text(if (m.dbKey.isBlank()) "Create Match" else "Edit Match") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") })
                    OutlinedTextField(value = map, onValueChange = { map = it }, label = { Text("Map") })
                    OutlinedTextField(value = type, onValueChange = { type = it }, label = { Text("Solo / Duo / Squad") })
                    OutlinedTextField(value = catId, onValueChange = { catId = it }, label = { Text("Category ID") })
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(value = entry, onValueChange = { entry = it }, label = { Text("Entry") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = prize, onValueChange = { prize = it }, label = { Text("Prize") }, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(value = total, onValueChange = { total = it }, label = { Text("Slots") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = time, onValueChange = { time = it }, label = { Text("Time") }, modifier = Modifier.weight(1f))
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveMatch(
                        m.copy(
                            title = title,
                            map = map,
                            type = type,
                            categoryId = catId,
                            entry = entry.toDoubleOrNull() ?: 0.0,
                            totalPrize = prize.toDoubleOrNull() ?: 0.0,
                            total = total.toIntOrNull() ?: 48,
                            time = time,
                            timestamp = if (m.timestamp == 0L) System.currentTimeMillis() + 3600_000L else m.timestamp,
                        ),
                    )
                    editingMatch = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingMatch = null }) { Text("Cancel") } },
        )
    }

    roomTarget?.let { m ->
        var roomId by rememberSaveable { mutableStateOf(m.roomId) }
        var roomPass by rememberSaveable { mutableStateOf(m.roomPass) }
        var status by rememberSaveable { mutableStateOf(m.status) }
        var modUid by rememberSaveable { mutableStateOf(m.assignedModUid) }
        AlertDialog(
            onDismissRequest = { roomTarget = null },
            title = { Text("Room & Status: ${m.title}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = roomId, onValueChange = { roomId = it }, label = { Text("Room ID") })
                    OutlinedTextField(value = roomPass, onValueChange = { roomPass = it }, label = { Text("Room Password") })
                    OutlinedTextField(value = status, onValueChange = { status = it }, label = { Text("Status (Upcoming/Live/Completed)") })
                    OutlinedTextField(value = modUid, onValueChange = { modUid = it }, label = { Text("Assigned Moderator UID") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateRoom(m.dbKey, roomId, roomPass, status, modUid)
                    roomTarget = null
                }) { Text("Update") }
            },
            dismissButton = { TextButton(onClick = { roomTarget = null }) { Text("Cancel") } },
        )
    }
}
