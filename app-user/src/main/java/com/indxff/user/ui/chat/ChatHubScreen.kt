package com.indxff.user.ui.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.indxff.core.model.Group
import com.indxff.core.ui.components.IndxffCard
import com.indxff.core.ui.theme.IndxffColors
import com.indxff.user.vm.ChatAndGroupUiState

@Composable
fun ChatHubScreen(
    uiState: ChatAndGroupUiState,
    myDisplayName: String,
    onOpenDirectChat: (String) -> Unit,
    onOpenGroupRoom: (String) -> Unit,
    onCreateGroup: (name: String, desc: String, type: String, vis: String) -> Unit,
    onJoinGroup: (Group, String) -> Unit,
    onOpenGroupStore: () -> Unit,
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var showNewDmDialog by rememberSaveable { mutableStateOf(false) }
    var showCreateGroupDialog by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { if (tab == 0) showNewDmDialog = true else showCreateGroupDialog = true },
                containerColor = IndxffColors.ElectricBlue,
                contentColor = Color.White,
            ) {
                Icon(Icons.Filled.Add, contentDescription = "New chat or group")
            }
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Direct Messages") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Groups & Channels") })
            }

            if (tab == 0) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (uiState.myChats.isEmpty()) {
                        item {
                            IndxffCard {
                                Text("No conversations yet", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Tap + to start a direct chat using a teammate's UID.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    items(uiState.myChats, key = { it.uid }) { entry ->
                        val peer = uiState.peerProfiles[entry.uid]
                        IndxffCard(modifier = Modifier.clickable { onOpenDirectChat(entry.uid) }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(IndxffColors.ElectricBlue.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Filled.Chat, contentDescription = null, tint = IndxffColors.ElectricBlue)
                                    }
                                    if (peer?.online == true) {
                                        Box(
                                            modifier = Modifier
                                                .size(11.dp)
                                                .clip(CircleShape)
                                                .background(IndxffColors.SuccessGreen)
                                                .align(Alignment.BottomEnd),
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = peer?.name ?: "Player ${entry.uid.take(6)}",
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = entry.last.ifBlank { "Tap to message" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (entry.muted) {
                                    Icon(
                                        Icons.Filled.NotificationsOff,
                                        contentDescription = "Muted",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        OutlinedButton(onClick = onOpenGroupStore, modifier = Modifier.fillMaxWidth()) {
                            Text("Browse Group Store Welcome Styles")
                        }
                    }
                    items(uiState.groups, key = { it.id }) { group ->
                        val joined = group.id in uiState.myGroupIds
                        IndxffCard(
                            modifier = Modifier.clickable {
                                if (joined) onOpenGroupRoom(group.id) else onJoinGroup(group, myDisplayName)
                            },
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = if (group.isChannel) Icons.Filled.Campaign else Icons.Filled.Group,
                                    contentDescription = null,
                                    tint = IndxffColors.MetallicGold,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(group.name, fontWeight = FontWeight.Bold)
                                        if (group.vis == "private") {
                                            Icon(Icons.Filled.Lock, contentDescription = "Private", modifier = Modifier.size(14.dp))
                                        }
                                    }
                                    Text(
                                        text = group.last.ifBlank { group.desc.ifBlank { group.type } },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (joined) {
                                    Button(onClick = { onOpenGroupRoom(group.id) }) { Text("Open") }
                                } else {
                                    OutlinedButton(onClick = { onJoinGroup(group, myDisplayName) }) {
                                        Text(if (group.vis == "private") "Request" else "Join")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewDmDialog) {
        var peerUid by rememberSaveable { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewDmDialog = false },
            title = { Text("Start Direct Chat") },
            text = {
                OutlinedTextField(
                    value = peerUid,
                    onValueChange = { peerUid = it },
                    label = { Text("Player UID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    enabled = peerUid.isNotBlank(),
                    onClick = {
                        showNewDmDialog = false
                        onOpenDirectChat(peerUid.trim())
                    },
                ) { Text("Open Chat") }
            },
            dismissButton = { TextButton(onClick = { showNewDmDialog = false }) { Text("Cancel") } },
        )
    }

    if (showCreateGroupDialog) {
        var name by rememberSaveable { mutableStateOf("") }
        var desc by rememberSaveable { mutableStateOf("") }
        var type by rememberSaveable { mutableStateOf("group") }
        var vis by rememberSaveable { mutableStateOf("public") }
        AlertDialog(
            onDismissRequest = { showCreateGroupDialog = false },
            title = { Text("Create Group / Channel") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = type == "group", onClick = { type = "group" }, label = { Text("Group") })
                        FilterChip(selected = type == "channel", onClick = { type = "channel" }, label = { Text("Channel") })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = vis == "public", onClick = { vis = "public" }, label = { Text("Public") })
                        FilterChip(selected = vis == "private", onClick = { vis = "private" }, label = { Text("Private") })
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onCreateGroup(name, desc, type, vis)
                    showCreateGroupDialog = false
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCreateGroupDialog = false }) { Text("Cancel") } },
        )
    }
}
