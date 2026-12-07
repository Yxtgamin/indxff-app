package com.indxff.user.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.core.content.ContextCompat
import com.indxff.user.ImageUtils
import com.indxff.user.VoiceRecorder
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

fun chatTime(ts: Long): String {
    if (ts <= 0) return ""
    val d = Calendar.getInstance().apply { timeInMillis = ts }
    val n = Calendar.getInstance()
    if (d.get(Calendar.YEAR) == n.get(Calendar.YEAR) && d.get(Calendar.DAY_OF_YEAR) == n.get(Calendar.DAY_OF_YEAR))
        return SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(ts))
    n.add(Calendar.DAY_OF_YEAR, -1)
    if (d.get(Calendar.YEAR) == n.get(Calendar.YEAR) && d.get(Calendar.DAY_OF_YEAR) == n.get(Calendar.DAY_OF_YEAR)) return "Yesterday"
    return SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(ts))
}

fun lastSeenText(u: ChatUser?): String {
    if (u == null) return ""
    if (u.online) return "Online"
    if (u.lastSeen <= 0) return "Offline"
    val m = (System.currentTimeMillis() - u.lastSeen) / 60000
    return when {
        m < 1 -> "Last seen just now"
        m < 60 -> "Last seen $m min ago"
        m < 1440 -> "Last seen ${m / 60} h ago"
        else -> "Last seen " + SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(u.lastSeen))
    }
}

/** Round avatar: picture if there is one, otherwise a coloured circle with the first letter (like the HTML). */
@Composable
fun ChatAvatar(name: String, pic: String, size: Int, online: Boolean = false) {
    Box {
        if (pic.isNotEmpty()) UrlImage(pic, Modifier.size(size.dp).clip(CircleShape))
        else {
            var h = 0
            for (ch in name) h = (h * 31 + ch.code) % 360
            Box(Modifier.size(size.dp).clip(CircleShape).background(Color.hsv(h.toFloat(), 0.55f, 0.65f)), contentAlignment = Alignment.Center) {
                Text(name.trim().take(1).uppercase().ifEmpty { "?" }, color = Color.White, fontWeight = FontWeight.Bold, fontSize = (size / 2.4).sp)
            }
        }
        if (online) Box(Modifier.size((size / 4).dp).align(Alignment.BottomEnd).clip(CircleShape).background(IndColors.Success))
    }
}

// ---------------------------------------------------------------- chat home

@Composable
fun ChatHomeScreen(vm: MainViewModel, nav: NavController) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    if (!settings.features.chatEnabled) { CenterBox { Text("Chat is turned off right now.", color = MaterialTheme.colorScheme.onSurfaceVariant) }; return }
    var tab by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }
    val badge by vm.chatBadge.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = tab, containerColor = Color.Transparent) {
            Tab(tab == 0, { tab = 0 }, text = { Text("Players", fontWeight = FontWeight.Bold) })
            Tab(tab == 1, { tab = 1 }, text = { Text("Groups", fontWeight = FontWeight.Bold) })
        }
        OutlinedTextField(
            query, { query = it }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(12.dp),
            placeholder = { Text(if (tab == 0) "Search players by name..." else "Search groups & channels...") },
        )
        if (tab == 0) PlayersTab(vm, nav, query) else GroupsTab(vm, nav, query)
    }
}

@Composable
private fun PlayersTab(vm: MainViewModel, nav: NavController, query: String) {
    val me = vm.auth.collectAsStateWithLifecycle().value.uid ?: return
    val index by vm.chatIndex.collectAsStateWithLifecycle()
    val users by vm.chatUsers.collectAsStateWithLifecycle()
    var results by remember { mutableStateOf<List<ChatUser>>(emptyList()) }
    LaunchedEffect(index) { vm.loadUsers(index.map { it.uid }) }
    LaunchedEffect(query) {
        if (query.isBlank()) results = emptyList() else { delay(300); results = Repos.chat.search(query.trim(), me) }
    }
    if (query.isNotBlank()) {
        LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (results.isEmpty()) item { Text("No players found.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(results, key = { it.uid }) { u ->
                IndCard(Modifier.fillMaxWidth().clickable { nav.navigate("dm/${u.uid}") }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ChatAvatar(u.name, u.pic, 44, u.online)
                        Text(u.name, Modifier.padding(start = 12.dp), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        return
    }
    val list = index.filter { it.last.isNotEmpty() }
    if (list.isEmpty()) {
        CenterBox { Text("No messages yet.\nSearch a player above to say hello.", textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        return
    }
    LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(list, key = { it.uid }) { c ->
            val u = users[c.uid]
            IndCard(Modifier.fillMaxWidth().clickable { nav.navigate("dm/${c.uid}") }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ChatAvatar(u?.name ?: "Player", u?.pic ?: "", 46, u?.online == true)
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(u?.name ?: "Player", fontWeight = FontWeight.Bold)
                        Text((if (c.from == me) "You: " else "") + c.last, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(chatTime(c.ts), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (c.unread > 0 && !c.muted) Chip(if (c.unread > 99) "99+" else c.unread.toString(), MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- shared bits

/** What a message can show: text, photo, voice note or system card. */
data class MsgView(
    val id: String, val from: String, val name: String, val text: String, val kind: String,
    val mid: String, val dur: Int, val w: Int, val h: Int, val ts: Long,
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Bubble(m: MsgView, mine: Boolean, showSender: Boolean, ticks: String? = null, onLongClick: () -> Unit) {
    if (m.kind == "welcome") {
        if (m.text.isNotEmpty()) Text(m.text, Modifier.fillMaxWidth().padding(8.dp), textAlign = TextAlign.Center, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    val bg = if (mine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
    val fg = if (mine) Color.White else MaterialTheme.colorScheme.onSurface
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
        Column(
            Modifier.widthIn(max = 290.dp).clip(RoundedCornerShape(16.dp)).background(bg)
                .combinedClickable(onClick = {}, onLongClick = onLongClick).padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            if (showSender && m.name.isNotEmpty() && !mine) Text(m.name, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            when {
                m.kind == "img" && m.mid.isNotEmpty() -> ImageMessage(m.mid, m.w, m.h)
                m.kind == "voice" && m.mid.isNotEmpty() -> VoiceMessage(m.mid, m.dur, fg)
                m.text.isNotEmpty() -> Text(m.text, color = fg)
                else -> Text("Unsupported message", color = fg.copy(alpha = 0.7f))
            }
            Text(chatTime(m.ts) + if (mine && ticks != null) "  $ticks" else "", fontSize = 10.sp, color = fg.copy(alpha = 0.7f), modifier = Modifier.align(Alignment.End))
        }
    }
}

/** Long-press menu: copy, delete (own / moderator), report (others). */
@Composable
fun MessageActions(m: MsgView, canDelete: Boolean, canReport: Boolean, onDelete: () -> Unit, onReport: () -> Unit, onClose: () -> Unit) {
    val clip = LocalClipboardManager.current
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(when (m.kind) { "img" -> "📷 Photo"; "voice" -> "🎤 Voice message"; else -> m.text.take(60) }) },
        text = {
            Column {
                if (m.text.isNotEmpty()) TextButton(onClick = { clip.setText(AnnotatedString(m.text)); onClose() }) { Text("Copy") }
                if (canDelete) TextButton(onClick = { onDelete(); onClose() }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                if (canReport) TextButton(onClick = { onReport(); onClose() }) { Text("Report") }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Close") } },
    )
}

/**
 * Message box with photo (picker + preview) and voice (tap mic, tap send) support.
 * onText / onPhoto / onVoice start the sending; onTyping fires while the player types; onError shows a message.
 */
@Composable
fun ChatInput(
    enabled: Boolean, notice: String = "",
    onText: (String) -> Unit, onPhoto: (dataUrl: String, w: Int, h: Int) -> Unit,
    onVoice: (dataUrl: String, dur: Int) -> Unit, onTyping: () -> Unit = {}, onError: (String) -> Unit,
) {
    if (!enabled) {
        Text(notice, Modifier.fillMaxWidth().padding(14.dp), textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    val ctx = LocalContext.current
    var text by remember { mutableStateOf("") }
    var recording by remember { mutableStateOf(false) }
    var secs by remember { mutableIntStateOf(0) }
    var preview by remember { mutableStateOf<Triple<String, Int, Int>?>(null) }
    val recorder = remember { VoiceRecorder(ctx) }
    DisposableEffect(Unit) { onDispose { recorder.cancel() } }

    fun startRec() {
        if (recorder.start()) { recording = true; secs = 0 } else onError("Could not start recording")
    }
    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) startRec() else onError("Microphone permission is needed for voice messages")
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val bmp = ImageUtils.load(ctx, uri, 1000)
            if (bmp == null) { onError("Could not read this photo"); return@rememberLauncherForActivityResult }
            var q = 65
            var data = ImageUtils.toDataUrl(bmp, q)
            while (data.length > 440000 && q > 30) { q -= 10; data = ImageUtils.toDataUrl(bmp, q) }
            if (data.length > 450000) onError("This photo is too big") else preview = Triple(data, bmp.width, bmp.height)
        }
    }
    LaunchedEffect(recording) {
        while (recording) {
            kotlinx.coroutines.delay(1000); secs++
            if (secs >= 60) {   // 60 s limit, sends automatically
                recording = false
                recorder.stop()?.let { (d, s) -> onVoice(d, s) } ?: onError("Recording was too short")
            }
        }
    }

    if (recording) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { recorder.cancel(); recording = false }) { Icon(Icons.Filled.Close, "Cancel", tint = MaterialTheme.colorScheme.error) }
            Box(Modifier.size(10.dp).clip(CircleShape).background(IndColors.Danger))
            Text("  Recording  %d:%02d".format(secs / 60, secs % 60), Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
            IconButton(onClick = {
                recording = false
                recorder.stop()?.let { (d, s) -> onVoice(d, s) } ?: onError("Recording was too short")
            }) { Icon(Icons.AutoMirrored.Filled.Send, "Send voice", tint = MaterialTheme.colorScheme.primary) }
        }
    } else {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { picker.launch("image/*") }) { Icon(Icons.Filled.AttachFile, "Photo", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
            OutlinedTextField(text, { text = it; onTyping() }, Modifier.weight(1f), placeholder = { Text("Type a message") }, maxLines = 4,
                shape = RoundedCornerShape(24.dp))
            if (text.isBlank()) {
                IconButton(onClick = {
                    if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) startRec()
                    else micPermission.launch(Manifest.permission.RECORD_AUDIO)
                }) { Icon(Icons.Filled.Mic, "Voice", tint = MaterialTheme.colorScheme.primary) }
            } else {
                IconButton(onClick = { onText(text); text = "" }) { Icon(Icons.AutoMirrored.Filled.Send, "Send", tint = MaterialTheme.colorScheme.primary) }
            }
        }
    }
    preview?.let { (data, w, h) ->
        AlertDialog(
            onDismissRequest = { preview = null },
            title = { Text("Send photo?") },
            text = { UrlImage(data, Modifier.fillMaxWidth().heightIn(max = 320.dp).clip(RoundedCornerShape(12.dp)), androidx.compose.ui.layout.ContentScale.Fit) },
            confirmButton = { TextButton(onClick = { onPhoto(data, w, h); preview = null }) { Text("Send") } },
            dismissButton = { TextButton(onClick = { preview = null }) { Text("Cancel") } },
        )
    }
}

// ---------------------------------------------------------------- one-to-one chat

@Composable
fun DmScreen(vm: MainViewModel, nav: NavController, other: String) {
    val me = vm.auth.collectAsStateWithLifecycle().value.uid ?: return
    val myName = vm.profile.collectAsStateWithLifecycle().value?.name ?: "Player"
    val scope = rememberCoroutineScope()
    val msgs by remember(other) { Repos.chat.messages(me, other) }.collectAsStateWithLifecycle(emptyList())
    val peer by remember(other) { Repos.chat.user(other) }.collectAsStateWithLifecycle(null)
    val typing by remember(other) { Repos.chat.peerTyping(me, other) }.collectAsStateWithLifecycle(false)
    val peerRead by remember(other) { Repos.chat.peerRead(me, other) }.collectAsStateWithLifecycle(0L)
    val index by vm.chatIndex.collectAsStateWithLifecycle()
    val blocked by vm.blocked.collectAsStateWithLifecycle()
    val entry = index.firstOrNull { it.uid == other }
    val isBlocked = other in blocked
    var menu by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var action by remember { mutableStateOf<MsgView?>(null) }
    var lastTyping by remember { mutableLongStateOf(0L) }
    var typingToken by remember { mutableIntStateOf(0) }
    val peerName = peer?.name ?: "Player"
    val shown = msgs.filter { it.ts >= (entry?.clearedAt ?: 0L) }

    LaunchedEffect(msgs.size, entry?.unread) { Repos.chat.markRead(me, other, (entry?.unread ?: 0) > 0) }
    LaunchedEffect(typingToken) { if (typingToken > 0) { kotlinx.coroutines.delay(4000); Repos.chat.setTyping(me, other, false) } }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            ChatAvatar(peerName, peer?.pic ?: "", 40, peer?.online == true)
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Text(peerName, fontWeight = FontWeight.ExtraBold)
                Text(if (typing) "typing..." else lastSeenText(peer), fontSize = 12.sp,
                    color = if (typing) IndColors.Success else MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, "Menu") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text(if (entry?.muted == true) "Unmute" else "Mute") }, onClick = {
                        menu = false; scope.launch { Repos.chat.setMuted(me, other, entry?.muted != true) }
                    })
                    DropdownMenuItem(text = { Text("Clear chat") }, onClick = { menu = false; scope.launch { Repos.chat.clearChat(me, other) } })
                    DropdownMenuItem(text = { Text(if (isBlocked) "Unblock" else "Block") }, onClick = {
                        menu = false; scope.launch { Repos.chat.setBlocked(me, other, !isBlocked) }
                    })
                }
            }
        }
        HorizontalDivider()
        if (shown.isEmpty()) Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text("No messages yet. Say hello!", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else LazyColumn(Modifier.weight(1f).fillMaxWidth(), reverseLayout = true, contentPadding = PaddingValues(12.dp)) {
            items(shown.reversed(), key = { it.id }) { m ->
                val v = MsgView(m.id, m.f, "", m.t, m.kind, m.mid, m.dur, m.w, m.h, m.ts)
                val mine = m.f == me
                Bubble(v, mine, false, if (mine) (if (m.ts <= peerRead) "✓✓" else "✓") else null) { action = v }
            }
        }
        error?.let { Text(it, Modifier.padding(horizontal = 14.dp), color = MaterialTheme.colorScheme.error) }
        ChatInput(
            enabled = !isBlocked, notice = "You blocked this player. Unblock to send messages.",
            onText = { t -> scope.launch { error = Repos.chat.send(me, other, t).exceptionOrNull()?.message; Repos.chat.setTyping(me, other, false) } },
            onPhoto = { d, w, h -> scope.launch { error = Repos.chat.sendMedia(me, myName, other, false, "img", d, 0, w, h).exceptionOrNull()?.message } },
            onVoice = { d, s -> scope.launch { error = Repos.chat.sendMedia(me, myName, other, false, "voice", d, s).exceptionOrNull()?.message } },
            onTyping = {
                val now = System.currentTimeMillis()
                typingToken++
                if (now - lastTyping > 2500) { lastTyping = now; scope.launch { Repos.chat.setTyping(me, other, true) } }
            },
            onError = { error = it },
        )
    }
    action?.let { v ->
        MessageActions(v, canDelete = v.from == me, canReport = v.from != me,
            onDelete = { scope.launch { Repos.chat.deleteMessage(me, other, v.id) } },
            onReport = {
                scope.launch {
                    val r = Repos.chat.report(me, myName, v.from, peerName, v.text, v.kind, v.mid, v.dur, "Direct chat", "chat")
                    error = if (r.isSuccess) "Reported. Thank you!" else "Could not send the report"
                }
            },
            onClose = { action = null })
    }
}
