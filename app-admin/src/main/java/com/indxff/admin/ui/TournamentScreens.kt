package com.indxff.admin.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.indxff.admin.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val dateFmt get() = SimpleDateFormat("d MMM yyyy, h:mm a", Locale.getDefault())
private val numKb = KeyboardOptions(keyboardType = KeyboardType.Number)

@Composable
fun TournamentsScreen(vm: AdminViewModel) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = listOf("Matches", "Results", "Categories", "Banners", "Rules")
    Column(Modifier.fillMaxSize()) {
        ScrollableTabRow(selectedTabIndex = tab, edgePadding = 8.dp) {
            tabs.forEachIndexed { i, t -> Tab(selected = tab == i, onClick = { tab = i }, text = { Text(t) }) }
        }
        when (tab) {
            0 -> MatchesTab(vm)
            1 -> ResultsTab(vm)
            2 -> CategoriesTab(vm)
            3 -> BannersTab(vm)
            else -> RulesTab(vm)
        }
    }
}

// ------------------------------------------------------------ small shared pieces
@Composable
private fun MessageDialog(text: String, onClose: () -> Unit) {
    AlertDialog(onDismissRequest = onClose, text = { Text(text) }, confirmButton = { TextButton(onClick = onClose) { Text("OK") } })
}

@Composable
private fun ConfirmDialog(text: String, yes: String = "Yes", onYes: () -> Unit, onNo: () -> Unit) {
    AlertDialog(
        onDismissRequest = onNo, text = { Text(text) },
        confirmButton = { TextButton(onClick = { onNo(); onYes() }) { Text(yes, color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton(onClick = onNo) { Text("No") } },
    )
}

@Composable
private fun <T> Picker(label: String, current: String, options: List<Pair<String, T>>, onPick: (T) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) { Text("$label: $current", maxLines = 1) }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { (text, value) -> DropdownMenuItem(text = { Text(text) }, onClick = { open = false; onPick(value) }) }
        }
    }
}

private fun pickDateTime(ctx: android.content.Context, initial: Long, onPicked: (Long) -> Unit) {
    val c = Calendar.getInstance().apply { timeInMillis = if (initial > 0) initial else System.currentTimeMillis() }
    DatePickerDialog(ctx, { _, y, mo, d ->
        TimePickerDialog(ctx, { _, h, mi ->
            val r = Calendar.getInstance().apply { set(y, mo, d, h, mi, 0); set(Calendar.MILLISECOND, 0) }
            onPicked(r.timeInMillis)
        }, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), false).show()
    }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
}

private fun statusColor(s: String) = when (s) {
    "Finished" -> Color(0xFF16A34A); "Cancelled" -> Color(0xFFDC2626); else -> Color(0xFF0878E8)
}

// ------------------------------------------------------------ MATCHES
private data class FormState(val base: AdminMatch?, val mode: String) // mode: new | edit | dup

@Composable
private fun MatchesTab(vm: AdminViewModel) {
    val matches by vm.matches.collectAsStateWithLifecycle()
    val cats by vm.categories.collectAsStateWithLifecycle()
    val users by vm.users.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var form by remember { mutableStateOf<FormState?>(null) }
    var room by remember { mutableStateOf<AdminMatch?>(null) }
    var assign by remember { mutableStateOf<AdminMatch?>(null) }
    var players by remember { mutableStateOf<AdminMatch?>(null) }
    var confirm by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }
    var msg by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { PrimaryButton("+ Create Match") { form = FormState(null, "new") } }
        if (busy) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
        if (matches.isEmpty()) item { Text("No matches yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items(matches, key = { it.key }) { m ->
            IndCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(m.title, Modifier.weight(1f), fontWeight = FontWeight.ExtraBold)
                    Chip(m.status, statusColor(m.status))
                }
                Text("${m.categoryName.ifEmpty { "-" }} • ${m.type} / ${m.map}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Time: ${if (m.timestamp > 0) dateFmt.format(Date(m.timestamp)) else m.time}")
                Text("Entry ₹${m.entry}  Prize ₹${m.totalPrize}  Per kill ₹${m.perKill}")
                Text("Room ID: ${m.roomId.ifEmpty { "Wait" }}   Pass: ${m.roomPass.ifEmpty { "Wait" }}")
                Text("Joined ${m.joined} / ${m.total}", fontWeight = FontWeight.SemiBold)
                if (m.proofPending) Chip("PROOF pending", Color(0xFFD97706))
                if (m.createdByName.isNotEmpty()) Text("🛡️ by ${m.createdByName}", color = MaterialTheme.colorScheme.primary)
                if (m.assignedToName.isNotEmpty()) Text("🎯 given to ${m.assignedToName}", color = Color(0xFFD97706))
                Spacer(Modifier.height(8.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { players = m }) { Text("Players") }
                    OutlinedButton(onClick = { room = m }) { Text("Room") }
                    if (m.isOpen) OutlinedButton(onClick = { form = FormState(m, "edit") }) { Text("Edit") }
                    OutlinedButton(onClick = { form = FormState(m, "dup") }) { Text("Repeat") }
                    if (m.isOpen) OutlinedButton(onClick = { assign = m }) { Text("Moderator") }
                    if (m.isOpen) OutlinedButton(onClick = {
                        confirm = "CANCEL \"${m.title}\"?\n\nAll joined players get their entry fee back automatically." to {
                            scope.launch { busy = true; msg = TournamentRepo.cancelMatch(m.key).let { it.getOrNull() ?: ("Error: " + it.exceptionOrNull()?.message) }; busy = false }
                        }
                    }) { Text("Cancel", color = MaterialTheme.colorScheme.error) }
                    OutlinedButton(onClick = {
                        confirm = "DELETE \"${m.title}\"?\n\nIf players have joined, everyone's entry fee is refunded first." to {
                            scope.launch { busy = true; msg = TournamentRepo.deleteMatch(m.key).let { it.getOrNull() ?: ("Error: " + it.exceptionOrNull()?.message) }; busy = false }
                        }
                    }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                }
            }
        }
    }

    form?.let { st ->
        MatchFormDialog(st, cats, onDismiss = { form = null }) { f ->
            val r = TournamentRepo.saveMatch(f, if (st.mode == "edit") st.base?.key else null)
            if (r.isSuccess) { form = null; msg = if (st.mode == "edit") "Match Updated!" else "Match Created!"; null } else r.exceptionOrNull()?.message ?: "Error"
        }
    }
    room?.let { m ->
        var id by remember(m.key) { mutableStateOf(m.roomId) }
        var pass by remember(m.key) { mutableStateOf(m.roomPass) }
        AlertDialog(
            onDismissRequest = { room = null }, title = { Text("Room: ${m.title}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(id, { id = it }, label = { Text("Room ID") }, singleLine = true)
                    OutlinedTextField(pass, { pass = it }, label = { Text("Room Password") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = { scope.launch { val r = TournamentRepo.saveRoom(m.key, id, pass); room = null; msg = if (r.isSuccess) "Room Info Updated!" else "Error: " + r.exceptionOrNull()?.message } }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { room = null }) { Text("Close") } },
        )
    }
    assign?.let { m ->
        val mods = users.filter { it.role == "moderator" || it.role == "owner" }
        var pick by remember(m.key) { mutableStateOf(m.assignedTo.takeIf { a -> mods.any { it.uid == a } } ?: "") }
        AlertDialog(
            onDismissRequest = { assign = null }, title = { Text("Give to moderator") },
            text = {
                if (mods.isEmpty()) Text("No moderator yet. First make someone a moderator from Users.")
                else Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(m.title, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically) { RadioButton(pick == "", { pick = "" }); Text("— nobody (take it back) —") }
                    mods.forEach { u ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(pick == u.uid, { pick = u.uid }); Text("${u.name.ifEmpty { u.email.ifEmpty { u.uid } }} (${u.role})")
                        }
                    }
                }
            },
            confirmButton = {
                if (mods.isNotEmpty()) TextButton(onClick = {
                    scope.launch {
                        val u = mods.firstOrNull { it.uid == pick }
                        val r = TournamentRepo.assign(m.key, pick.ifEmpty { null }, u?.let { it.name.ifEmpty { it.email } })
                        assign = null; msg = if (r.isSuccess) (if (pick.isEmpty()) "Match taken back" else "Match given to the moderator") else "Error: " + r.exceptionOrNull()?.message
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { assign = null }) { Text("Close") } },
        )
    }
    players?.let { m -> PlayersDialog(m) { players = null } }
    confirm?.let { (t, go) -> ConfirmDialog(t, onYes = go, onNo = { confirm = null }) }
    msg?.let { MessageDialog(it) { msg = null } }
}

@Composable
private fun MatchFormDialog(st: FormState, cats: List<AdminCategory>, onDismiss: () -> Unit, onSave: suspend (MatchForm) -> String?) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val b = st.base
    val edit = st.mode == "edit"
    var title by remember { mutableStateOf(b?.title ?: "") }
    var catId by remember { mutableStateOf(b?.categoryId ?: "") }
    var catName by remember { mutableStateOf(b?.categoryName ?: "") }
    var type by remember { mutableStateOf(b?.type ?: "Solo") }
    var map by remember { mutableStateOf(b?.map?.ifEmpty { null } ?: "Bermuda") }
    var entry by remember { mutableStateOf(b?.entry?.toString() ?: "") }
    var prize by remember { mutableStateOf(b?.totalPrize?.toString() ?: "") }
    var perKill by remember { mutableStateOf(b?.perKill?.toString() ?: "0") }
    var slots by remember { mutableStateOf(b?.total?.toString() ?: "48") }
    var time by remember {
        mutableLongStateOf(
            if (b == null || b.timestamp <= 0) 0L
            else if (st.mode == "dup") { var t = b.timestamp; while (t < System.currentTimeMillis()) t += 86_400_000L; t }   // same time, moved forward by whole days
            else b.timestamp
        )
    }
    var roomId by remember { mutableStateOf(if (st.mode == "dup") "" else b?.roomId ?: "") }   // a copy gets a new room
    var roomPass by remember { mutableStateOf(if (st.mode == "dup") "" else b?.roomPass ?: "") }
    var rules by remember { mutableStateOf(b?.rules ?: "") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(if (edit) "Edit Match" else if (st.mode == "dup") "Repeat Match (copy)" else "Create Tournament Match") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("Match Title") }, placeholder = { Text("e.g. CS Ranked | 4v4 | 500 Prize") }, modifier = Modifier.fillMaxWidth())
                Picker("Category", catName.ifEmpty { "choose" }, cats.map { it.name to it }) { catId = it.key; catName = it.name }
                OutlinedTextField(map, { map = it }, label = { Text("Map") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Solo", "Duo", "Squad").forEach { t -> FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t) }) }
                }
                OutlinedButton(onClick = { pickDateTime(ctx, time) { time = it } }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (time > 0) "Date & Time: ${dateFmt.format(Date(time))}" else "Choose Date & Time")
                }
                OutlinedTextField(entry, { entry = it.filter(Char::isDigit) }, label = { Text("Entry Fee (₹)") }, singleLine = true, enabled = !(edit && (b?.joined ?: 0) > 0),
                    keyboardOptions = numKb, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(prize, { prize = it.filter(Char::isDigit) }, label = { Text("Total Prize (₹)") }, singleLine = true, keyboardOptions = numKb, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(perKill, { perKill = it.filter(Char::isDigit) }, label = { Text("Per Kill (₹)") }, singleLine = true, keyboardOptions = numKb, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(slots, { slots = it.filter(Char::isDigit) }, label = { Text("Total Slots") }, singleLine = true, keyboardOptions = numKb, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(roomId, { roomId = it }, label = { Text("Room ID (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(roomPass, { roomPass = it }, label = { Text("Room Password (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(rules, { rules = it }, label = { Text("Match Rules") }, placeholder = { Text("Rule 1\nRule 2\nRule 3") }, minLines = 4, modifier = Modifier.fillMaxWidth())
                ErrorText(error)
            }
        },
        confirmButton = {
            TextButton(enabled = !busy, onClick = {
                error = null
                if (title.isBlank() || catId.isEmpty() || entry.isEmpty()) { error = "Fill Required (title, category, entry fee)"; return@TextButton }
                if (time <= 0) { error = "Choose date and time"; return@TextButton }
                busy = true
                scope.launch {
                    val e = onSave(MatchForm(title, catId, catName, type, map.ifBlank { "Bermuda" }, entry.toIntOrNull() ?: 0, prize.toIntOrNull() ?: 0,
                        perKill.toIntOrNull() ?: 0, slots.toIntOrNull() ?: 48, time, roomId, roomPass, rules))
                    busy = false; error = e
                }
            }) { Text(if (edit) "Save Changes" else "Create Match") }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !busy) { Text("Close") } },
    )
}

@Composable
private fun PlayersDialog(m: AdminMatch, onClose: () -> Unit) {
    val scope = rememberCoroutineScope()
    var reload by remember { mutableIntStateOf(0) }
    var rows by remember { mutableStateOf<List<PlayerRow>?>(null) }
    var err by remember { mutableStateOf<String?>(null) }
    var remove by remember { mutableStateOf<PlayerRow?>(null) }
    LaunchedEffect(reload) {
        val r = TournamentRepo.players(m.key)
        rows = r.getOrNull(); err = r.exceptionOrNull()?.message
    }
    AlertDialog(
        onDismissRequest = onClose, title = { Text("${m.title} — Joined Players") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ErrorText(err)
                val list = rows
                if (list == null) { if (err == null) CircularProgressIndicator() }
                else {
                    Text("Total users joined: ${list.map { it.joinedBy }.distinct().size}  |  Total game entries: ${list.size}", fontWeight = FontWeight.SemiBold)
                    if (list.isEmpty()) Text("No players joined yet")
                    list.forEachIndexed { i, p ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("${i + 1}. ${p.ign.ifEmpty { "-" }}", fontWeight = FontWeight.Bold)
                                Text("Game UID: ${p.gameUid.ifEmpty { "-" }}", style = MaterialTheme.typography.bodySmall)
                                Text(p.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (m.isOpen) TextButton(onClick = { remove = p }) { Text("Remove", color = MaterialTheme.colorScheme.error) }
                        }
                        HorizontalDivider()
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Close") } },
    )
    remove?.let { p ->
        var reason by remember { mutableStateOf("") }
        var e by remember { mutableStateOf<String?>(null) }
        var busy by remember { mutableStateOf(false) }
        val presets = listOf(
            "Fake / invalid In-Game Name", "Fake / invalid Game UID", "Both In-Game Name and Game UID are fake or wrong", "Game UID does not match the In-Game Name",
        )
        AlertDialog(
            onDismissRequest = { remove = null }, title = { Text("Remove player") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Remove \"${p.ign}\" (${p.email}) from \"${m.title}\"? Their entry fee will be refunded.")
                    Picker("Reason", "choose", presets.map { it to it }) { reason = it }
                    OutlinedTextField(reason, { reason = it }, label = { Text("Reason / message for the user") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                    ErrorText(e)
                }
            },
            confirmButton = {
                TextButton(enabled = !busy, onClick = {
                    busy = true
                    scope.launch {
                        val r = TournamentRepo.removePlayer(m.key, p.joinedBy, reason.trim())
                        busy = false
                        if (r.isSuccess) { remove = null; reload++ } else e = r.exceptionOrNull()?.message
                    }
                }) { Text("Remove & Send Notice", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { remove = null }) { Text("Cancel") } },
        )
    }
}

// ------------------------------------------------------------ RESULTS
@Composable
private fun ResultsTab(vm: AdminViewModel) {
    val matches by vm.matches.collectAsStateWithLifecycle()
    var opened by remember { mutableStateOf<AdminMatch?>(null) }
    var msg by remember { mutableStateOf<String?>(null) }
    val list = matches.filter { it.isOpen }
    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { SectionTitle("Declare Result") }
        if (list.isEmpty()) item { Text("No open matches.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items(list, key = { it.key }) { m ->
            IndCard(Modifier.fillMaxWidth()) {
                Text(m.title, fontWeight = FontWeight.ExtraBold)
                Text("${m.time}  •  Joined ${m.joined}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                PrimaryButton("Declare Result") { opened = m }
            }
        }
    }
    opened?.let { m -> ResultDialog(m, onClose = { opened = null }, onDone = { opened = null; msg = it }) }
    msg?.let { MessageDialog(it) { msg = null } }
}

@Composable
private fun ResultDialog(m: AdminMatch, onClose: () -> Unit, onDone: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    val rows = remember { mutableStateListOf<ResultEntry>() }
    var loaded by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var ask by remember { mutableStateOf(false) }
    LaunchedEffect(m.key) {
        val r = TournamentRepo.resultEntries(m.key)
        r.getOrNull()?.let { rows.clear(); rows.addAll(it) }
        error = r.exceptionOrNull()?.message; loaded = true
    }
    AlertDialog(
        onDismissRequest = { if (!busy) onClose() }, title = { Text("Result: ${m.title}") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Per kill: ₹${m.perKill}. Total for a player = kills × per kill + win prize.", style = MaterialTheme.typography.bodySmall)
                ErrorText(error)
                if (!loaded) CircularProgressIndicator()
                else if (rows.isEmpty()) Text("No participants found.")
                rows.forEachIndexed { i, e ->
                    Column {
                        Text("${e.ign}  (UID ${e.gameUid.ifEmpty { "-" }})", fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(if (e.rank == 0) "" else e.rank.toString(), { v -> rows[i] = e.copy(rank = v.filter(Char::isDigit).toIntOrNull() ?: 0) },
                                label = { Text("Rank") }, singleLine = true, keyboardOptions = numKb, modifier = Modifier.weight(1f))
                            OutlinedTextField(e.kills.toString(), { v -> rows[i] = e.copy(kills = v.filter(Char::isDigit).toIntOrNull() ?: 0) },
                                label = { Text("Kills") }, singleLine = true, keyboardOptions = numKb, modifier = Modifier.weight(1f))
                            OutlinedTextField(e.win.toString(), { v -> rows[i] = e.copy(win = v.filter(Char::isDigit).toIntOrNull() ?: 0) },
                                label = { Text("Win ₹") }, singleLine = true, keyboardOptions = numKb, modifier = Modifier.weight(1f))
                        }
                        Text("Total: ₹${e.kills * m.perKill + e.win}", color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        },
        confirmButton = { TextButton(enabled = !busy && rows.isNotEmpty(), onClick = { ask = true }) { Text("Submit & Distribute") } },
        dismissButton = { TextButton(onClick = onClose, enabled = !busy) { Text("Close") } },
    )
    if (ask) ConfirmDialog("Are you sure? This will add money to user wallets. It can be done only once for this match.", "Distribute", onYes = {
        busy = true; error = null
        scope.launch {
            val r = TournamentRepo.distribute(m.key, rows.toList())
            busy = false
            if (r.isSuccess) onDone(r.getOrNull() ?: "Done") else error = r.exceptionOrNull()?.message
        }
    }, onNo = { ask = false })
}

// ------------------------------------------------------------ CATEGORIES
@Composable
private fun CategoriesTab(vm: AdminViewModel) {
    val cats by vm.categories.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var img by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var del by remember { mutableStateOf<AdminCategory?>(null) }
    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            IndCard(Modifier.fillMaxWidth()) {
                SectionTitle("Add Category")
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(name, { name = it }, label = { Text("Category Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(img, { img = it }, label = { Text("Image URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                ErrorText(error)
                Spacer(Modifier.height(8.dp))
                PrimaryButton("Save Category") {
                    scope.launch {
                        val r = TournamentRepo.addCategory(name, img)
                        if (r.isSuccess) { name = ""; img = ""; error = null } else error = r.exceptionOrNull()?.message
                    }
                }
            }
        }
        items(cats, key = { it.key }) { c ->
            IndCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (c.img.isNotEmpty()) AsyncImage(c.img, null, Modifier.size(44.dp))
                    Column(Modifier.weight(1f).padding(start = 10.dp)) {
                        Text(c.name, fontWeight = FontWeight.Bold)
                        Text(c.key, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = { del = c }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                }
            }
        }
    }
    del?.let { c -> ConfirmDialog("Delete category \"${c.name}\"?", onYes = { scope.launch { TournamentRepo.deleteCategory(c.key) } }, onNo = { del = null }) }
}

// ------------------------------------------------------------ BANNERS
@Composable
fun BannersTab(vm: AdminViewModel) {
    val banners by vm.banners.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var img by remember { mutableStateOf("") }
    var link by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var del by remember { mutableStateOf<AdminBanner?>(null) }
    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            IndCard(Modifier.fillMaxWidth()) {
                SectionTitle("Add Banner")
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(img, { img = it }, label = { Text("Image URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(link, { link = it }, label = { Text("Link") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(title, { title = it }, label = { Text("Title (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                ErrorText(error)
                Spacer(Modifier.height(8.dp))
                PrimaryButton("Add Banner") {
                    scope.launch {
                        val r = TournamentRepo.addBanner(img, link, title)
                        if (r.isSuccess) { img = ""; link = ""; title = ""; error = null } else error = r.exceptionOrNull()?.message
                    }
                }
            }
        }
        items(banners, key = { it.key }) { b ->
            IndCard(Modifier.fillMaxWidth()) {
                if (b.img.isNotEmpty()) AsyncImage(b.img, null, Modifier.fillMaxWidth().height(120.dp))
                Text(b.title.ifEmpty { "No Title" }, fontWeight = FontWeight.Bold)
                Text("Link: ${b.link}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = { del = b }) { Text("Remove", color = MaterialTheme.colorScheme.error) }
            }
        }
    }
    del?.let { b -> ConfirmDialog("Remove this banner?", "Remove", onYes = { scope.launch { TournamentRepo.deleteBanner(b.key) } }, onNo = { del = null }) }
}

// ------------------------------------------------------------ RULES (home, pages, categories)
@Composable
private fun RulesTab(vm: AdminViewModel) {
    val cats by vm.categories.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var target by rememberSaveable { mutableStateOf(HOME_RULES_KEY) }
    var rules by remember { mutableStateOf<List<String>>(emptyList()) }
    var text by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<Int?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var delIdx by remember { mutableStateOf<Int?>(null) }
    val options: List<Pair<String, String>> = listOf("🏠 Home page rules" to HOME_RULES_KEY) +
        TournamentRepo.PAGE_RULES.map { it.label to it.key } + cats.map { "🎮 ${it.name}" to it.key }
    val label = options.firstOrNull { it.second == target }?.first ?: target
    LaunchedEffect(target) { rules = runCatching { TournamentRepo.readRules(target) }.getOrDefault(emptyList()); editing = null; text = "" }

    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            IndCard(Modifier.fillMaxWidth()) {
                SectionTitle("Rules")
                Spacer(Modifier.height(8.dp))
                Picker("Show rules for", label, options) { target = it }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(text, { text = it }, label = { Text(if (editing == null) "New rule" else "Edit rule") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                ErrorText(error)
                Spacer(Modifier.height(8.dp))
                PrimaryButton(if (editing == null) "Add Rule" else "Update Rule") {
                    scope.launch {
                        val r = TournamentRepo.saveRule(target, text, editing)
                        if (r.isSuccess) { rules = r.getOrNull() ?: rules; text = ""; editing = null; error = null } else error = r.exceptionOrNull()?.message
                    }
                }
                if (editing != null) TextButton(onClick = { editing = null; text = "" }) { Text("Cancel edit") }
            }
        }
        if (rules.isEmpty()) item { Text("No rules here yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items(rules.size) { i ->
            IndCard(Modifier.fillMaxWidth()) {
                Text(rules[i])
                Row {
                    TextButton(onClick = { editing = i; text = rules[i] }) { Text("Edit") }
                    TextButton(onClick = { delIdx = i }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                }
            }
        }
    }
    delIdx?.let { i ->
        ConfirmDialog("Delete this rule?", "Delete", onYes = {
            scope.launch { TournamentRepo.deleteRule(target, i).getOrNull()?.let { rules = it }; editing = null; text = "" }
        }, onNo = { delIdx = null })
    }
}
