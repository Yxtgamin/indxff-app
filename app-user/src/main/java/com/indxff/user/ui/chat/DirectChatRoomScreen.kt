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
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import com.indxff.core.ui.theme.IndxffColors
import com.indxff.user.vm.ChatAndGroupUiState

@Composable
fun DirectChatRoomScreen(
    peerUid: String,
    myUid: String,
    uiState: ChatAndGroupUiState,
    onOpenChat: (String) -> Unit,
    onSendText: (String) -> Unit,
    onSendTyping: (Boolean) -> Unit,
    onSendImageUri: (android.net.Uri) -> Unit,
    onToggleVoiceRecord: () -> Unit,
    onTogglePlayVoice: (String) -> Unit,
    onToggleReaction: (String, String) -> Unit,
    onToggleMute: (Boolean) -> Unit,
    onToggleBlock: (Boolean) -> Unit,
    onReportPeer: (String) -> Unit,
) {
    val context = LocalContext.current
    var draft by rememberSaveable { mutableStateOf("") }
    var menuOpen by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) onSendImageUri(uri)
    }
    val micPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) onToggleVoiceRecord()
    }

    LaunchedEffect(peerUid) { onOpenChat(peerUid) }

    val peer = uiState.peerProfiles[peerUid]
    val chatEntry = uiState.myChats.firstOrNull { it.uid == peerUid }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(tonalElevation = 2.dp, color = MaterialTheme.colorScheme.surface) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(peer?.name ?: "Player ${peerUid.take(6)}", fontWeight = FontWeight.Bold)
                    val statusText = when {
                        uiState.peerTyping -> "Typing..."
                        peer?.online == true -> "Online"
                        else -> "Direct Message"
                    }
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (uiState.peerTyping || peer?.online == true) IndxffColors.SuccessGreen
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                BoxMenu(
                    expanded = menuOpen,
                    isMuted = chatEntry?.muted == true,
                    isBlocked = uiState.peerBlocked,
                    onOpen = { menuOpen = true },
                    onDismiss = { menuOpen = false },
                    onToggleMute = {
                        menuOpen = false
                        onToggleMute(!(chatEntry?.muted ?: false))
                    },
                    onToggleBlock = {
                        menuOpen = false
                        onToggleBlock(!uiState.peerBlocked)
                    },
                    onReport = {
                        menuOpen = false
                        showReportDialog = true
                    },
                )
            }
        }

        uiState.error?.let {
            Text(it, color = IndxffColors.DangerRed, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(8.dp))
        }
        uiState.message?.let {
            Text(it, color = IndxffColors.SuccessGreen, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(8.dp))
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(uiState.dmMessages, key = { it.id }) { msg ->
                ChatMessageBubble(
                    senderLabel = null,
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

        Surface(tonalElevation = 3.dp, color = MaterialTheme.colorScheme.surface) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                IconButton(onClick = { imagePicker.launch("image/*") }) {
                    Icon(Icons.Filled.Photo, contentDescription = "Send Photo")
                }
                IconButton(onClick = {
                    if (uiState.recordingVoice) {
                        onToggleVoiceRecord()
                    } else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                        onToggleVoiceRecord()
                    } else {
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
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
                    onValueChange = {
                        draft = it
                        onSendTyping(it.isNotBlank())
                    },
                    placeholder = { Text(if (uiState.recordingVoice) "Recording audio..." else "Type a message") },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                )
                IconButton(
                    enabled = draft.isNotBlank(),
                    onClick = {
                        onSendText(draft)
                        draft = ""
                        onSendTyping(false)
                    },
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = IndxffColors.ElectricBlue)
                }
            }
        }
    }

    if (showReportDialog) {
        var reason by rememberSaveable { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            title = { Text("Report Player") },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Reason") },
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(enabled = reason.isNotBlank(), onClick = {
                    onReportPeer(reason)
                    showReportDialog = false
                }) { Text("Submit") }
            },
            dismissButton = { TextButton(onClick = { showReportDialog = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun BoxMenu(
    expanded: Boolean,
    isMuted: Boolean,
    isBlocked: Boolean,
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleBlock: () -> Unit,
    onReport: () -> Unit,
) {
    androidx.compose.foundation.layout.Box {
        IconButton(onClick = onOpen) {
            Icon(Icons.Filled.MoreVert, contentDescription = "Chat Options")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
            DropdownMenuItem(text = { Text(if (isMuted) "Unmute" else "Mute") }, onClick = onToggleMute)
            DropdownMenuItem(text = { Text(if (isBlocked) "Unblock Player" else "Block Player") }, onClick = onToggleBlock)
            DropdownMenuItem(text = { Text("Report User") }, onClick = onReport)
        }
    }
}
