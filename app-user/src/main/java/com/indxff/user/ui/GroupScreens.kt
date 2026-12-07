package com.indxff.user.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.indxff.core.data.Repos
import com.indxff.core.model.*
import com.indxff.core.ui.theme.IndColors
import com.indxff.user.MainViewModel
import kotlinx.coroutines.launch

// ---------------------------------------------------------------- list (Groups tab)

@Composable
fun GroupsTab(vm: MainViewModel, nav: NavController, query: String) {
    val me = vm.auth.collectAsStateWithLifecycle().value.uid ?: return
    val myName = vm.profile.collectAsStateWithLifecycle().value?.name ?: "Player"
    val groups by vm.groups.collectAsStateWithLifecycle()
    val mine by vm.myGroups.collectAsStateWithLifecycle()
    val requests by vm.myRequests.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var create by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf<String?>(null) }

    val q = query.trim().lowercase()
    val match = { g: Group -> q.isEmpty() || g.name.lowercase().contains(q) }
    val joined = groups.filter { it.id in mine && match(it) }
    val others = groups.filter { it.id !in mine && !it.banned && match(it) }

    LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { PrimaryButton("Create group / channel") { create = true } }
        msg?.let { m -> item { Text(m, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold) } }
        if (joined.isNotEmpty()) item { Text("My groups", fontWeight = FontWeight.ExtraBold) }
        items(joined, key = { "m_" + it.id }) { g ->
            val unread = mine[g.id]?.let { !it.muted && g.ts > it.read && g.lastBy.isNotEmpty() && g.lastBy != me } == true
            Box(Modifier.clickable { nav.navigate("group/${g.id}") }) { GroupRow(g) { if (unread) Chip("New", IndColors.Success) } }
        }
        if (others.isNotEmpty()) item { Text("Discover", fontWeight = FontWeight.ExtraBold) }
        items(others, key = { "o_" + it.id }) { g ->
            val requested = g.id in requests
            Row(Modifier.fillMaxWidth()) {
                Box(Modifier.weight(1f)) { GroupRow(g) {} }
            }
            Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), horizontalArrangement = Arrangement.End) {
                if (g.vis == "private") {
                    OutlinedButton(onClick = {
                        scope.launch {
                            val r = if (requested) Repos.chat.cancelRequest(me, g.id) else Repos.chat.requestJoin(me, myName, g.id)
                            msg = r.exceptionOrNull()?.message ?: if (requested) "Request cancelled" else "Request sent. The owner will accept or decline."
                        }
                    }) { Text(if (requested) "Requested (cancel)" else "Request to join") }
                } else {
                    Button(onClick = {
                        scope.launch {
                            val r = Repos.chat.joinPublic(me, g.id)
                            if (r.isSuccess) nav.navigate("group/${g.id}") else msg = "Could not join"
                        }
                    }) { Text("Join") }
                }
            }
        }
        if (joined.isEmpty() && others.isEmpty()) item {
            Text("No groups yet. Create the first one!", Modifier.fillMaxWidth().padding(24.dp), textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    if (create) CreateGroupDialog(me, groups.count { it.owner == me }, nav) { create = false }
}

@Composable
private fun GroupRow(g: Group, trailing: @Composable () -> Unit) {
    IndCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ChatAvatar(g.name, g.logo, 46)
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(g.name, fontWeight = FontWeight.Bold)
                Text((if (g.isChannel) "Channel" else "Group") + (if (g.vis == "private") " · Private" else "") +
                    if (g.last.isNotEmpty()) " · ${g.last}" else "",
                    maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            trailing()
        }
    }
}

@Composable
private fun CreateGroupDialog(me: String, ownedCount: Int, nav: NavController, onClose: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("group") }
    var vis by remember { mutableStateOf("public") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    AlertDialog(
        onDismissRequest = { if (!busy) onClose() },
        title = { Text("Create new") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(type == "group", { type = "group" }, label = { Text("👥 Group") })
                    FilterChip(type == "channel", { type = "channel" }, label = { Text("📢 Channel") })
                }
                Text(if (type == "group") "Everyone can chat" else "Only you and admins can post", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true)
                OutlinedTextField(desc, { if (it.length <= 120) desc = it }, label = { Text("Description (optional)") })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(vis == "public", { vis = "public" }, label = { Text("Public") })
                    FilterChip(vis == "private", { vis = "private" }, label = { Text("Private") })
                }
                ErrorText(error)
            }
        },
        confirmButton = {
            TextButton(enabled = !busy, onClick = {
                if (ownedCount >= 5) { error = "You can create up to 5 groups"; return@TextButton }
                busy = true; error = null
                scope.launch {
                    val r = Repos.chat.createGroup(me, name, desc, type, vis)
                    busy = false
                    r.fold({ id -> onClose(); nav.navigate("group/$id") }, { error = it.message })
                }
            }) { Text(if (busy) "Creating..." else "Create") }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onClose) { Text("Cancel") } },
    )
}

// ---------------------------------------------------------------- group room

@Composable
fun GroupScreen(vm: MainViewModel, nav: NavController, gid: String) {
    val me = vm.auth.collectAsStateWithLifecycle().value.uid ?: return
    val myName = vm.profile.collectAsStateWithLifecycle().value?.name ?: "Player"
    val groups by vm.groups.collectAsStateWithLifecycle()
    val g = groups.firstOrNull { it.id == gid }
    val msgs by remember(gid) { Repos.chat.groupMessages(gid) }.collectAsStateWithLifecycle(emptyList())
    val members by remember(gid) { Repos.chat.members(gid) }.collectAsStateWithLifecycle(emptyList())
    val scope = rememberCoroutineScope()
    var info by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var action by remember { mutableStateOf<MsgView?>(null) }

    if (g == null) { CenterBox { Text("This group is not available.", color = MaterialTheme.colorScheme.onSurfaceVariant) }; return }
    val role = members.firstOrNull { it.uid == me }?.role
    val isMod = role == "owner" || role == "admin"
    val canPost = role != null && !g.banned && (!g.isChannel || isMod)
    LaunchedEffect(msgs.size) { Repos.chat.markGroupRead(me, gid) }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            ChatAvatar(g.name, g.logo, 40)
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Text(g.name, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text((if (g.isChannel) "Channel" else "Group") + " · ${members.size} " + if (members.size == 1) "member" else "members",
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = { info = true }) { Icon(Icons.Filled.Info, "Info") }
        }
        HorizontalDivider()
        if (g.banned) Text("This group has been banned by the admin.", Modifier.fillMaxWidth().padding(10.dp), color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
        if (msgs.isEmpty()) Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text("No messages yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else LazyColumn(Modifier.weight(1f).fillMaxWidth(), reverseLayout = true, contentPadding = PaddingValues(12.dp)) {
            items(msgs.reversed(), key = { it.id }) { m ->
                val v = MsgView(m.id, m.f, m.n, m.t, m.kind, m.mid, m.dur, m.w, m.h, m.ts)
                Bubble(v, m.f == me, true, null) { action = v }
            }
        }
        error?.let { Text(it, Modifier.padding(horizontal = 14.dp), color = MaterialTheme.colorScheme.error) }
        ChatInput(
            enabled = canPost,
            notice = when {
                role == null -> "Join this group to send messages."
                g.isChannel -> "Only admins can post in this channel."
                else -> "Messaging is off."
            },
            onText = { t -> scope.launch { error = Repos.chat.sendGroup(me, myName, gid, t).exceptionOrNull()?.message } },
            onPhoto = { d, w, h -> scope.launch { error = Repos.chat.sendMedia(me, myName, gid, true, "img", d, 0, w, h).exceptionOrNull()?.message } },
            onVoice = { d, s -> scope.launch { error = Repos.chat.sendMedia(me, myName, gid, true, "voice", d, s).exceptionOrNull()?.message } },
            onError = { error = it },
        )
    }
    action?.let { v ->
        MessageActions(v, canDelete = v.from == me || isMod, canReport = v.from != me,
            onDelete = { scope.launch { Repos.chat.deleteGroupMessage(gid, v.id) } },
            onReport = {
                scope.launch {
                    val r = Repos.chat.report(me, myName, v.from, v.name, v.text, v.kind, v.mid, v.dur, g.name, "group")
                    error = if (r.isSuccess) "Reported. Thank you!" else "Could not send the report"
                }
            },
            onClose = { action = null })
    }
    if (info) GroupInfoDialog(vm, g, me, role, members, nav) { info = false }
}

@Composable
private fun GroupInfoDialog(vm: MainViewModel, g: Group, me: String, role: String?, members: List<GroupMember>, nav: NavController, onClose: () -> Unit) {
    val users by vm.chatUsers.collectAsStateWithLifecycle()
    val requests by remember(g.id) { Repos.chat.requests(g.id) }.collectAsStateWithLifecycle(emptyList())
    val mine by vm.myGroups.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var confirmDelete by remember { mutableStateOf(false) }
    var edit by remember { mutableStateOf(false) }
    LaunchedEffect(members) { vm.loadUsers(members.map { it.uid }) }
    val owner = role == "owner"
    val isMod = owner || role == "admin"
    val muted = mine[g.id]?.muted == true

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(g.name) },
        text = {
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (g.desc.isNotEmpty()) Text(g.desc, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (role != null) TextButton(onClick = { scope.launch { Repos.chat.setGroupMuted(me, g.id, !muted) } }) { Text(if (muted) "Unmute" else "Mute") }
                if (owner) TextButton(onClick = { edit = true }) { Text("Edit name / description") }
                if (owner && requests.isNotEmpty()) {
                    Text("Join requests (${requests.size})", fontWeight = FontWeight.ExtraBold)
                    requests.forEach { r ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(r.name.ifEmpty { "Player" }, Modifier.weight(1f))
                            TextButton(onClick = { scope.launch { Repos.chat.acceptRequest(g.id, r.uid) } }) { Text("Accept") }
                            TextButton(onClick = { scope.launch { Repos.chat.declineRequest(g.id, r.uid) } }) { Text("Decline") }
                        }
                    }
                }
                Text("Members (${members.size})", fontWeight = FontWeight.ExtraBold)
                members.sortedBy { when (it.role) { "owner" -> 0; "admin" -> 1; else -> 2 } }.forEach { m ->
                    val u = users[m.uid]
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ChatAvatar(u?.name ?: "Player", u?.pic ?: "", 32)
                        Column(Modifier.weight(1f).padding(start = 8.dp)) {
                            Text(u?.name ?: "Player", fontWeight = FontWeight.SemiBold)
                            if (m.role != "member") Text(m.role.replaceFirstChar { it.uppercase() }, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                        }
                        if (m.uid != me && m.role != "owner") {
                            if (owner) TextButton(onClick = { scope.launch { Repos.chat.setRole(g.id, m.uid, if (m.role == "admin") "member" else "admin") } }) {
                                Text(if (m.role == "admin") "Remove admin" else "Make admin", fontSize = 11.sp)
                            }
                            if (isMod && (owner || m.role == "member")) TextButton(onClick = { scope.launch { Repos.chat.removeMember(g.id, m.uid) } }) {
                                Text("Remove", fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (owner) TextButton(onClick = { confirmDelete = true }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            else if (role != null) TextButton(onClick = {
                scope.launch { Repos.chat.leave(me, g.id); onClose(); nav.popBackStack() }
            }) { Text("Leave") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Close") } },
    )
    if (edit) EditGroupDialog(g) { edit = false }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete ${g.name}?") },
            text = { Text("The ${if (g.isChannel) "channel" else "group"} and all its messages will be deleted for everyone. This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch { Repos.chat.deleteGroup(g.id); confirmDelete = false; onClose(); nav.popBackStack() }
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun EditGroupDialog(g: Group, onClose: () -> Unit) {
    var name by remember { mutableStateOf(g.name) }
    var desc by remember { mutableStateOf(g.desc) }
    var vis by remember { mutableStateOf(g.vis) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Edit ${if (g.isChannel) "channel" else "group"}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true)
                OutlinedTextField(desc, { if (it.length <= 120) desc = it }, label = { Text("Description") })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(vis == "public", { vis = "public" }, label = { Text("Public") })
                    FilterChip(vis == "private", { vis = "private" }, label = { Text("Private") })
                }
                ErrorText(error)
            }
        },
        confirmButton = {
            TextButton(onClick = { scope.launch { Repos.chat.updateGroup(g.id, name, desc, vis).fold({ onClose() }, { error = it.message }) } }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Cancel") } },
    )
}
