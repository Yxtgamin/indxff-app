package com.indxff.user.ui.chat

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.indxff.core.ui.components.IndxffCard
import com.indxff.core.ui.theme.IndxffColors
import com.indxff.user.vm.ChatAndGroupUiState

@Composable
fun GroupRoomScreen(
    groupId: String,
    myUid: String,
    uiState: ChatAndGroupUiState,
    onOpenGroup: (String) -> Unit,
    onSendText: (String) -> Unit,
    onSendImageUri: (android.net.Uri) -> Unit,
    onToggleVoiceRecord: () -> Unit,
    onTogglePlayVoice: (String) -> Unit,
    onToggleReaction: (String, String) -> Unit,
    onResolveRequest: (String, Boolean) -> Unit,
) {
    val context = LocalContext.current
    var draft by rememberSaveable { mutableStateOf("") }
    var showRequestsDialog by remember { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) onSendImageUri(uri)
    }
    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) onToggleVoiceRecord()
    }

    LaunchedEffect(groupId) { onOpenGroup(groupId) }

    val group = uiState.groups.firstOrNull { it.id == groupId }
    val myMember = uiState.groupMembers.firstOrNull { it.uid == myUid }
    val isModOrOwner = group?.owner == myUid || myMember?.role in listOf("owner", "admin", "mod")
    val canPost = group?.isChannel != true || isModOrOwner

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(tonalElevation = 2.dp, color = MaterialTheme.colorScheme.surface) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(group?.name ?: "Community Room", fontWeight = FontWeight.Bold)
                    Text(
                        text = "${uiState.groupMembers.size} members • ${group?.type ?: "group"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (isModOrOwner && uiState.groupRequests.isNotEmpty()) {
                    IconButton(onClick = { showRequestsDialog = true }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.PersonAdd, contentDescription = "Join Requests")
                            Badge { Text("${uiState.groupRequests.size}") }
                        }
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (group != null && group.welcomeDesign.isNotBlank()) {
                item {
                    IndxffCard(accentBorder = true) {
                        Text(
                            text = "Welcome to ${group.name}",
                            style = MaterialTheme.typography.titleMedium,
                            color = IndxffColors.MetallicGold,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = group.desc.ifBlank { "Style: ${group.welcomeDesign}" },
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }

            items(uiState.groupMessages, key = { it.id }) { msg ->
                ChatMessageBubble(
                    senderLabel = msg.n,
                    text = msg.t,
                    kind = msg.kind,
                    mid = msg.mid,
                    durSec = msg.dur,
                    ts = msg.ts,
                    reactions = msg.r,
                    isMine = msg.f == myUid,
                    mediaDataUrl = uiState.mediaCache[msg.mid],
                    isPlayingVoice = uiState.playingMediaId == msg.mid,
                    onTogglePlayVoice = onTogglePlayVoice,
                    onToggleReaction = { emoji -> onToggleReaction(msg.id, emoji) },
                )
            }
        }

        if (canPost) {
            Surface(tonalElevation = 3.dp, color = MaterialTheme.colorScheme.surface) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    IconButton(onClick = { imagePicker.launch("image/*") }) {
                        Icon(Icons.Filled.Photo, contentDescription = "Photo")
                    }
                    IconButton(onClick = {
                        if (uiState.recordingVoice) {
                            onToggleVoiceRecord()
                        } else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                            onToggleVoiceRecord()
                        } else {
                            micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    }) {
                        Icon(
                            imageVector = if (uiState.recordingVoice) Icons.Filled.Stop else Icons.Filled.Mic,
                            contentDescription = "Voice Note",
                            tint = if (uiState.recordingVoice) IndxffColors.DangerRed else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        placeholder = { Text(if (uiState.recordingVoice) "Recording audio..." else "Message group") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )
                    IconButton(
                        enabled = draft.isNotBlank(),
                        onClick = {
                            onSendText(draft)
                            draft = ""
                        },
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = IndxffColors.ElectricBlue)
                    }
                }
            }
        } else {
            Surface(tonalElevation = 2.dp, color = MaterialTheme.colorScheme.surface) {
                Text(
                    text = "Only channel admins can post announcements.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                )
            }
        }
    }

    if (showRequestsDialog) {
        AlertDialog(
            onDismissRequest = { showRequestsDialog = false },
            title = { Text("Pending Join Requests") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    uiState.groupRequests.forEach { req ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(req.name.ifBlank { req.uid.take(8) })
                            Row {
                                IconButton(onClick = { onResolveRequest(req.uid, true) }) {
                                    Icon(Icons.Filled.Check, contentDescription = "Approve", tint = IndxffColors.SuccessGreen)
                                }
                                IconButton(onClick = { onResolveRequest(req.uid, false) }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Decline", tint = IndxffColors.DangerRed)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showRequestsDialog = false }) { Text("Close") } },
        )
    }
}
