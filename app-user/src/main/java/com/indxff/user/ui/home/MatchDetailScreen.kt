package com.indxff.user.ui.home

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
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.indxff.core.model.Match
import com.indxff.core.model.MatchPhase
import com.indxff.core.ui.components.IndxffCard
import com.indxff.core.ui.components.IndxffGradientButton
import com.indxff.core.ui.theme.IndxffColors
import com.indxff.core.util.ValidationUtils
import com.indxff.user.data.JoinPlayerInput
import com.indxff.user.vm.HomeAndMatchUiState

@Composable
fun MatchDetailScreen(
    matchDbKey: String,
    availableVirtualPoints: Double,
    uiState: HomeAndMatchUiState,
    onObserveParticipants: (String) -> Unit,
    onConfirmJoin: (Match, List<JoinPlayerInput>) -> Unit,
    onSubmitProof: (String, String, String) -> Unit,
    onClearNotices: () -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    val match = uiState.matches.find { it.dbKey == matchDbKey }

    LaunchedEffect(matchDbKey) {
        onObserveParticipants(matchDbKey)
        onClearNotices()
    }

    var showJoinDialog by rememberSaveable { mutableStateOf(false) }
    var showProofDialog by rememberSaveable { mutableStateOf(false) }
    var proofUrl by rememberSaveable { mutableStateOf("") }
    var proofNote by rememberSaveable { mutableStateOf("") }

    if (match == null) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Match not found or removed.", style = MaterialTheme.typography.titleMedium)
        }
        return
    }

    val isJoined = match.dbKey in uiState.joinedMatchKeys

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (!uiState.error.isNullOrBlank()) {
            item {
                IndxffCard {
                    Text(uiState.error, color = IndxffColors.DangerRed, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        if (!uiState.message.isNullOrBlank()) {
            item {
                IndxffCard {
                    Text(uiState.message, color = IndxffColors.SuccessGreen, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        item {
            IndxffCard(accentBorder = true) {
                Text(match.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    text = "${match.time} • ${match.map.ifBlank { "Map TBD" }} • ${match.type.ifBlank { "Solo" }}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Total Prize: ${ValidationUtils.formatPoints(match.totalPrize)} | Per Kill: ${ValidationUtils.formatPoints(match.perKill)} | Entry: ${ValidationUtils.formatPoints(match.entry)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = IndxffColors.MetallicGold,
                )
                if (match.rules.isNotBlank()) {
                    Text(
                        text = "Rules:\n${match.rules}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (isJoined) {
            item {
                IndxffCard(accentBorder = true) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.LockOpen, contentDescription = null, tint = IndxffColors.SuccessGreen)
                        Text("Room ID & Password", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    if (match.roomId.isBlank()) {
                        Text(
                            text = "Room credentials will appear here 10–15 minutes before match start.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Room ID: ${match.roomId}", fontWeight = FontWeight.Bold)
                            IconButton(onClick = { clipboard.setText(AnnotatedString(match.roomId)) }) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy Room ID")
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Password: ${match.roomPass}", fontWeight = FontWeight.Bold)
                            IconButton(onClick = { clipboard.setText(AnnotatedString(match.roomPass)) }) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy Room Password")
                            }
                        }
                    }
                    OutlinedButton(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { showProofDialog = true },
                    ) {
                        Text("Submit Match Result Proof")
                    }
                }
            }
        } else if (match.phase == MatchPhase.UPCOMING && (match.total == 0 || match.joined < match.total)) {
            item {
                IndxffGradientButton(
                    text = "Join Match (${ValidationUtils.formatPoints(match.entry)})",
                    enabled = !uiState.busy,
                    onClick = { showJoinDialog = true },
                )
            }
        }

        if (match.results.isNotEmpty()) {
            item {
                Text("Match Results", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            items(match.results) { row ->
                IndxffCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("#${row.rank} ${row.name}", fontWeight = FontWeight.Bold)
                        Text("${row.kills} kills • ${ValidationUtils.formatPoints(row.prize)}", color = IndxffColors.MetallicGold)
                    }
                }
            }
        }

        item {
            Text(
                text = "Joined Members (${uiState.selectedMatchParticipants.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }
        items(uiState.selectedMatchParticipants) { participant ->
            IndxffCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(participant.ign.ifBlank { "Player" }, fontWeight = FontWeight.SemiBold)
                    Text("UID: ${participant.uid}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    if (showJoinDialog) {
        JoinMatchDialog(
            match = match,
            availablePoints = availableVirtualPoints,
            onDismiss = { showJoinDialog = false },
            onConfirm = { list ->
                onConfirmJoin(match, list)
                showJoinDialog = false
            },
        )
    }

    if (showProofDialog) {
        AlertDialog(
            onDismissRequest = { showProofDialog = false },
            title = { Text("Submit Match Result Proof") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = proofUrl,
                        onValueChange = { proofUrl = it },
                        label = { Text("Screenshot URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = proofNote,
                        onValueChange = { proofNote = it },
                        label = { Text("Rank / Kills Note") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSubmitProof(match.dbKey, proofUrl, proofNote)
                    showProofDialog = false
                }) { Text("Submit") }
            },
            dismissButton = {
                TextButton(onClick = { showProofDialog = false }) { Text("Cancel") }
            },
        )
    }
}

