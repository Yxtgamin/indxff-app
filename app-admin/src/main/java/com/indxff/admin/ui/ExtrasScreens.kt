package com.indxff.admin.ui

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.indxff.admin.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val whenFmt get() = SimpleDateFormat("d MMM yyyy, h:mm a", Locale.getDefault())
private fun whenText(ms: Long) = if (ms > 0) whenFmt.format(Date(ms)) else "-"
private fun secs(s: Long): String {
    if (s <= 0) return "-"
    val h = s / 3600; val m = (s % 3600) / 60
    return if (h > 0) "${h}h ${m}m" else if (m > 0) "${m}m" else "${s}s"
}

@Composable
private fun Msg(text: String, onClose: () -> Unit) =
    AlertDialog(onDismissRequest = onClose, text = { Text(text) }, confirmButton = { TextButton(onClick = onClose) { Text("OK") } })

@Composable
private fun Ask(text: String, yes: String, onYes: () -> Unit, onNo: () -> Unit) =
    AlertDialog(
        onDismissRequest = onNo, text = { Text(text) },
        confirmButton = { TextButton(onClick = { onNo(); onYes() }) { Text(yes, color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton(onClick = onNo) { Text("No") } },
    )

/** Shows a data:image string or an https link. */
@Composable
private fun AnyImage(url: String, modifier: Modifier) {
    if (url.startsWith("data:image")) {
        val bmp = remember(url) {
            runCatching {
                val b = Base64.decode(url.substringAfter("base64,"), Base64.DEFAULT)
                BitmapFactory.decodeByteArray(b, 0, b.size)?.asImageBitmap()
            }.getOrNull()
        }
        if (bmp != null) Image(bmp, null, modifier, contentScale = ContentScale.Fit)
    } else AsyncImage(url, null, modifier, contentScale = ContentScale.Fit)
}

// ============================================================ SETTINGS
private val CONTACT_TYPES = listOf(
    "whatsapp" to "WhatsApp Number", "call" to "Phone Call Number", "telegram" to "Telegram Link", "instagram" to "Instagram Link",
    "youtube" to "YouTube Link", "facebook" to "Facebook Link", "email" to "Email", "other" to "Other Link",
)

@Composable
fun SettingsScreen(vm: AdminViewModel) {
    val st by vm.settings.collectAsStateWithLifecycle()
    val users by vm.users.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val f = remember { mutableStateMapOf<String, String>() }
    var chat by remember { mutableStateOf(true) }
    var maintMsg by remember { mutableStateOf("") }
    val contacts = remember { mutableStateListOf<ContactRow>() }
    var arText by remember { mutableStateOf("") }
    val arUsers = remember { mutableStateListOf<String>() }
    var arSearch by remember { mutableStateOf("") }
    var filled by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf<String?>(null) }
    var askMaint by remember { mutableStateOf(false) }
    var methodDialog by remember { mutableStateOf<PayMethodRow?>(null) }
    var newMethod by remember { mutableStateOf(false) }
    var delMethod by remember { mutableStateOf<PayMethodRow?>(null) }

    // fill the form once, when the first data arrives (later live changes do not overwrite what you type)
    LaunchedEffect(st.loaded) {
        if (st.loaded && !filled) {
            filled = true
            f.putAll(st.values); chat = st.values["chat_enabled"] != "false"; maintMsg = st.maintMsg
            contacts.clear(); contacts.addAll(st.contacts); arText = st.autoText; arUsers.clear(); arUsers.addAll(st.autoUsers)
        }
    }

    @Composable
    fun Field(label: String, key: String, numeric: Boolean = false, lines: Int = 1) {
        OutlinedTextField(
            f[key] ?: "", { f[key] = it }, label = { Text(label) }, singleLine = lines == 1, minLines = lines, modifier = Modifier.fillMaxWidth(),
            keyboardOptions = if (numeric) KeyboardOptions(keyboardType = KeyboardType.Number) else KeyboardOptions.Default,
        )
    }

    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // ---- maintenance
        item {
            IndCard(Modifier.fillMaxWidth()) {
                SectionTitle("Maintenance")
                Spacer(Modifier.height(6.dp))
                Text(if (st.maintOn) "🔴 Maintenance is ON — users cannot use the app" else "🟢 Maintenance is OFF",
                    color = if (st.maintOn) Color(0xFFDC2626) else Color(0xFF16A34A), fontWeight = FontWeight.Bold)
                OutlinedTextField(maintMsg, { maintMsg = it }, label = { Text("Message shown to users") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { askMaint = true }, Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))) { Text("Turn ON") }
                    Button(onClick = { scope.launch { val r = ExtrasRepo.setMaintenance(false, maintMsg); msg = if (r.isSuccess) "Maintenance is OFF" else "Error: " + r.exceptionOrNull()?.message } }, Modifier.weight(1f)) { Text("Turn OFF") }
                }
            }
        }
        // ---- main settings
        item {
            IndCard(Modifier.fillMaxWidth()) {
                SectionTitle("App, update and links")
                Spacer(Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Field("App name", "app_name"); Field("App icon link", "app_icon")
                    Field("App version (players below this must update)", "app_version")
                    Field("Update link", "app_update_link"); Field("Update notice", "app_update_notice", lines = 2)
                    Field("Support link (WhatsApp channel)", "support_link"); Field("WhatsApp number (91xxxxxxxxxx)", "whatsapp_number")
                    Field("How to join video link", "how_to_join_link"); Field("Removed-account contact link", "removed_contact_link")
                    Field("Register help link (https://)", "register_help_link"); Field("Promotion help link (https://)", "promo_help_link")
                    Field("App website link (https://)", "app_site_link"); Field("Share link base URL (https://)", "share_base_url")
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Chat is enabled", Modifier.weight(1f)); Switch(chat, { chat = it })
                    }
                }
            }
        }
        item {
            IndCard(Modifier.fillMaxWidth()) {
                SectionTitle("Referral, withdraw and moderator limits")
                Spacer(Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Field("Referral target (friends needed)", "referral_target", true); Field("Referral reward (₹)", "referral_reward", true)
                    Field("Withdraw minimum: first request (₹)", "withdraw_first_min", true); Field("Withdraw minimum: next requests (₹)", "withdraw_next_min", true)
                    Field("Moderator max entry fee (₹)", "mod_max_entry", true); Field("Moderator max prize (₹)", "mod_max_prize", true)
                    Field("Moderator max slots", "mod_max_slots", true); Field("Moderator max active matches", "mod_max_active", true)
                }
                Spacer(Modifier.height(10.dp))
                PrimaryButton("Save Settings") {
                    scope.launch { val e = ExtrasRepo.saveSettings(f.toMap(), chat); msg = e ?: "Settings Saved" }
                }
            }
        }
        // ---- contacts
        item {
            IndCard(Modifier.fillMaxWidth()) {
                SectionTitle("Contacts shown to players")
                Spacer(Modifier.height(6.dp))
                contacts.forEachIndexed { i, c ->
                    var open by remember { mutableStateOf(false) }
                    Column(Modifier.padding(vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box {
                            OutlinedButton(onClick = { open = true }, Modifier.fillMaxWidth()) { Text(CONTACT_TYPES.firstOrNull { it.first == c.type }?.second ?: c.type) }
                            DropdownMenu(open, { open = false }) {
                                CONTACT_TYPES.forEach { (v, l) -> DropdownMenuItem(text = { Text(l) }, onClick = { open = false; contacts[i] = c.copy(type = v) }) }
                            }
                        }
                        OutlinedTextField(c.label, { contacts[i] = c.copy(label = it) }, label = { Text("Name shown to users (e.g. Support 2)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(c.value, { contacts[i] = c.copy(value = it) }, label = { Text("Number (91xxxxxxxxxx) or link") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        TextButton(onClick = { contacts.removeAt(i) }) { Text("Remove", color = MaterialTheme.colorScheme.error) }
                        HorizontalDivider()
                    }
                }
                OutlinedButton(onClick = { contacts.add(ContactRow("whatsapp", "", "")) }) { Text("+ Add contact") }
                Spacer(Modifier.height(8.dp))
                PrimaryButton("Save Contacts") {
                    scope.launch { val r = ExtrasRepo.saveContacts(contacts.toList()); msg = if (r.isSuccess) "Contacts saved (${r.getOrNull()})" else "Error: " + r.exceptionOrNull()?.message }
                }
            }
        }
        // ---- withdraw methods
        item {
            IndCard(Modifier.fillMaxWidth()) {
                SectionTitle("Withdraw methods")
                Spacer(Modifier.height(6.dp))
                if (st.methods.isEmpty()) Text("No methods yet. Players need at least one to withdraw.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                st.methods.forEach { m ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(m.name, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                        Chip(if (m.enabled) "Live" else "Hidden", if (m.enabled) Color(0xFF16A34A) else Color(0xFFDC2626))
                        TextButton(onClick = { scope.launch { ExtrasRepo.saveMethod(m.id, m.name, !m.enabled) } }) { Text(if (m.enabled) "Hide" else "Show") }
                        TextButton(onClick = { methodDialog = m }) { Text("Edit") }
                        TextButton(onClick = { delMethod = m }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                    }
                }
                OutlinedButton(onClick = { newMethod = true }) { Text("+ Add method") }
            }
        }
        // ---- auto reply
        item {
            IndCard(Modifier.fillMaxWidth()) {
                SectionTitle("Auto-reply (when a chosen player is offline)")
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(arText, { arText = it }, label = { Text("Auto-reply message") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(arSearch, { arSearch = it }, label = { Text("Search name or email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("${arUsers.size} player(s) selected", color = MaterialTheme.colorScheme.onSurfaceVariant)
                val q = arSearch.trim().lowercase()
                val shown = users.filter { it.name.isNotEmpty() || it.email.isNotEmpty() }
                    .filter { q.isEmpty() || it.name.lowercase().contains(q) || it.email.lowercase().contains(q) }
                    .sortedWith(compareByDescending<com.indxff.core.model.UserProfile> { it.uid in arUsers }.thenBy { it.name.ifEmpty { it.email }.lowercase() })
                    .take(100)
                shown.forEach { u ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(u.uid in arUsers, { on -> if (on) arUsers.add(u.uid) else arUsers.remove(u.uid) })
                        Column { Text(u.name.ifEmpty { "No name" }, fontWeight = FontWeight.SemiBold); Text(u.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                }
                Spacer(Modifier.height(8.dp))
                PrimaryButton("Save Auto-reply") {
                    scope.launch {
                        val r = ExtrasRepo.saveAutoReply(arText, arUsers.toSet())
                        msg = if (r.isSuccess) (if (r.getOrNull() == true) "Auto-reply saved" else "Auto-reply is OFF (it needs a message and at least one player)") else "Error: " + r.exceptionOrNull()?.message
                    }
                }
            }
        }
    }

    if (askMaint) Ask("Turn ON maintenance? Every user will be blocked until you turn it OFF.", "Turn ON", {
        scope.launch { val r = ExtrasRepo.setMaintenance(true, maintMsg); msg = if (r.isSuccess) "Maintenance is ON" else "Error: " + r.exceptionOrNull()?.message }
    }, { askMaint = false })
    if (newMethod || methodDialog != null) {
        val editing = methodDialog
        var name by remember(editing?.id) { mutableStateOf(editing?.name ?: "") }
        var on by remember(editing?.id) { mutableStateOf(editing?.enabled ?: true) }
        val close = { newMethod = false; methodDialog = null }
        AlertDialog(
            onDismissRequest = close, title = { Text(if (editing == null) "Add withdraw method" else "Edit method") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Method name (e.g. PhonePe)") }, singleLine = true)
                    Row(verticalAlignment = Alignment.CenterVertically) { Text("Live", Modifier.weight(1f)); Switch(on, { on = it }) }
                }
            },
            confirmButton = {
                TextButton(onClick = { scope.launch { val r = ExtrasRepo.saveMethod(editing?.id, name, on); close(); msg = if (r.isSuccess) "Saved" else "Error: " + r.exceptionOrNull()?.message } }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = close) { Text("Cancel") } },
        )
    }
    delMethod?.let { m -> Ask("Delete \"${m.name}\"?", "Delete", { scope.launch { ExtrasRepo.deleteMethod(m.id) } }, { delMethod = null }) }
    msg?.let { Msg(it) { msg = null } }
}

// ============================================================ NOTICES
@Composable
fun NoticesScreen(vm: AdminViewModel) {
    val list by vm.notices.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var editId by remember { mutableStateOf<String?>(null) }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf<String?>(null) }
    var del by remember { mutableStateOf<NoticeRow?>(null) }
    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            IndCard(Modifier.fillMaxWidth()) {
                SectionTitle(if (editId == null) "Post a notice" else "Edit notice")
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(title, { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(body, { body = it }, label = { Text("Message") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                PrimaryButton(if (editId == null) "Post Notice" else "Update Notice") {
                    scope.launch {
                        val r = ExtrasRepo.saveNotice(editId, title, body)
                        if (r.isSuccess) { msg = if (editId == null) "Posted" else "Updated"; editId = null; title = ""; body = "" } else msg = "Error: " + r.exceptionOrNull()?.message
                    }
                }
                if (editId != null) TextButton(onClick = { editId = null; title = ""; body = "" }) { Text("Cancel edit") }
                Text("Push message (FCM) comes with the server part (Phase F). Players see the notice in the bell list.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        items(list, key = { it.key }) { n ->
            IndCard(Modifier.fillMaxWidth()) {
                Text(n.title, fontWeight = FontWeight.ExtraBold)
                Text(n.date, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (n.body.isNotEmpty()) Text(n.body)
                Row {
                    TextButton(onClick = { editId = n.key; title = n.title; body = n.body }) { Text("Edit") }
                    TextButton(onClick = { del = n }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                }
            }
        }
    }
    del?.let { n -> Ask("Delete this notice?", "Delete", { scope.launch { ExtrasRepo.deleteNotice(n.key) } }, { del = null }) }
    msg?.let { Msg(it) { msg = null } }
}

// ============================================================ APP INTRO
@Composable
fun IntroEditorScreen() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var data by remember { mutableStateOf<IntroData?>(null) }
    var err by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var enabled by remember { mutableStateOf(true) }
    var audience by remember { mutableStateOf("new") }
    val titles = remember { mutableStateListOf("", "", "", "", "", "") }
    val descs = remember { mutableStateListOf("", "", "", "", "", "") }
    val newImgs = remember { mutableStateMapOf<Int, String>() }
    var pickIndex by remember { mutableIntStateOf(0) }
    var msg by remember { mutableStateOf<String?>(null) }
    var askBump by remember { mutableStateOf(false) }

    LaunchedEffect(reload) {
        val r = ExtrasRepo.loadIntro()
        r.getOrNull()?.let { d ->
            data = d; enabled = d.enabled; audience = d.audience; newImgs.clear()
            d.slides.forEachIndexed { i, s -> titles[i] = s.t; descs[i] = s.d }
        }
        err = r.exceptionOrNull()?.message
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) scope.launch {
            val url = withContext(Dispatchers.IO) { runCatching { ExtrasRepo.introPicture(ctx, uri) }.getOrNull() }
            if (url == null) msg = "Could not read this picture" else newImgs[pickIndex] = url
        }
    }
    val d = data
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionTitle("App intro screens")
        ErrorText(err)
        if (d == null) { if (err == null) CircularProgressIndicator() } else {
            Row(verticalAlignment = Alignment.CenterVertically) { Text("Show intro screens", Modifier.weight(1f)); Switch(enabled, { enabled = it }) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(audience == "new", { audience = "new" }, label = { Text("New players only") })
                FilterChip(audience == "all", { audience = "all" }, label = { Text("Everyone, once") })
            }
            (0 until 6).forEach { i ->
                val img = newImgs[i] ?: d.images[i] ?: ""
                IndCard(Modifier.fillMaxWidth()) {
                    Text("Screen ${i + 1}", fontWeight = FontWeight.ExtraBold)
                    Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                        if (img.isNotEmpty()) AnyImage(img, Modifier.fillMaxSize()) else Text("No picture", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { pickIndex = i; picker.launch("image/*") }) { Text("Choose picture") }
                        if (img.isNotEmpty()) OutlinedButton(onClick = { newImgs[i] = "" }) { Text("Remove", color = MaterialTheme.colorScheme.error) }
                    }
                    OutlinedTextField(titles[i], { titles[i] = it.take(40) }, label = { Text("Title (e.g. Join Tournaments)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(descs[i], { descs[i] = it.take(120) }, label = { Text("One short line under the title") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                }
            }
            PrimaryButton("Save intro screens") {
                scope.launch {
                    val slides = (0 until 6).map { IntroSlide(titles[it], descs[it], false) }
                    val r = ExtrasRepo.saveIntro(enabled, audience, d.ver, slides, d.images, newImgs.toMap())
                    if (r.isSuccess) { msg = "Intro screens saved"; reload++ } else msg = "Error: " + r.exceptionOrNull()?.message
                }
            }
            OutlinedButton(onClick = { askBump = true }, Modifier.fillMaxWidth()) { Text("Show again to everyone") }
            Text("Players see the pictures in order. Texts are saved for the web app; the Android player app shows the pictures.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    if (askBump) Ask("Everyone will see the intro screens once more (needs \"Everyone, once\"). Continue?", "Continue", {
        scope.launch { val r = ExtrasRepo.bumpIntro(); msg = if (r.isSuccess) "Done" else "Error: " + r.exceptionOrNull()?.message }
    }, { askBump = false })
    msg?.let { Msg(it) { msg = null } }
}

// ============================================================ ACTIVITY + ADMIN LOG
@Composable
fun ActivityScreen(vm: AdminViewModel) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = tab) {
            Tab(tab == 0, { tab = 0 }, text = { Text("Admin log") })
            Tab(tab == 1, { tab = 1 }, text = { Text("Player activity") })
        }
        if (tab == 0) AdminLogTab(vm) else PlayerActivityTab()
    }
}

@Composable
private fun AdminLogTab(vm: AdminViewModel) {
    val log by vm.adminLog.collectAsStateWithLifecycle()
    val users by vm.users.collectAsStateWithLifecycle()
    var q by remember { mutableStateOf("") }
    val names = remember(users) { users.associate { it.uid to it.name.ifEmpty { it.email } } }
    val shown = log.filter { q.isBlank() || (it.action + it.target + it.detail).lowercase().contains(q.trim().lowercase()) }
    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { OutlinedTextField(q, { q = it }, label = { Text("Search the log") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
        if (shown.isEmpty()) item { Text("No log entries.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items(shown, key = { it.key }) { r ->
            IndCard(Modifier.fillMaxWidth()) {
                Text(r.action, fontWeight = FontWeight.ExtraBold)
                if (r.target.isNotEmpty()) Text("Target: ${r.target}")
                if (r.detail.isNotEmpty()) Text(r.detail, style = MaterialTheme.typography.bodySmall)
                Text("${names[r.admin] ?: r.admin} • ${whenText(r.ts)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun PlayerActivityTab() {
    var res by remember { mutableStateOf<Pair<List<String>, List<ActRow>>?>(null) }
    var err by remember { mutableStateOf<String?>(null) }
    var q by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { val r = ExtrasRepo.activity(); res = r.getOrNull(); err = r.exceptionOrNull()?.message }
    val r = res
    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { OutlinedTextField(q, { q = it }, label = { Text("Search name or email") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
        item { ErrorText(err) }
        if (r == null) { if (err == null) item { CircularProgressIndicator() } }
        else {
            val rows = r.second.filter { q.isBlank() || it.name.lowercase().contains(q.trim().lowercase()) || it.email.lowercase().contains(q.trim().lowercase()) }
            item { Text("Time in the app, last 7 days (today is the last box).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(rows.size) { i ->
                val a = rows[i]
                IndCard(Modifier.fillMaxWidth()) {
                    Text(a.name, fontWeight = FontWeight.ExtraBold)
                    Text("7-day total: ${secs(a.secs.sum())}   Avg/day: ${secs(a.secs.sum() / 7)}   Last seen: ${whenText(a.last)}", style = MaterialTheme.typography.bodySmall)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        a.secs.forEachIndexed { k, v ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(r.first[k].drop(5), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(secs(v), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ============================================================ GIFT CODES (read only)
@Composable
fun GiftCodesScreen() {
    var list by remember { mutableStateOf<List<GiftRow>?>(null) }
    var err by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    LaunchedEffect(reload) { val r = ExtrasRepo.giftCodes(); list = r.getOrNull(); err = r.exceptionOrNull()?.message }
    val l = list
    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Row(verticalAlignment = Alignment.CenterVertically) { SectionTitle("Gift codes"); Spacer(Modifier.weight(1f)); TextButton(onClick = { list = null; reload++ }) { Text("Refresh") } } }
        item { ErrorText(err?.let { "Could not load: $it (check the Firebase rules for gift_codes)" }) }
        if (l == null) { if (err == null) item { CircularProgressIndicator() } }
        else {
            val act = l.filter { it.status == "active" }; val cl = l.filter { it.status == "claimed" }
            item { Text("Active: ${act.size} (₹${"%.2f".format(act.sumOf { it.amount })})   |   Claimed: ${cl.size} (₹${"%.2f".format(cl.sumOf { it.amount })})   |   Total: ${l.size}", fontWeight = FontWeight.SemiBold) }
            if (l.isEmpty()) item { Text("No gift codes yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(l.take(300), key = { it.code }) { g ->
                val color = when (g.status) { "claimed" -> Color(0xFF20B45A); "cancelled" -> Color(0xFF8A8F98); else -> Color(0xFFF59E0B) }
                IndCard(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(g.code, Modifier.weight(1f), fontWeight = FontWeight.ExtraBold)
                        Chip(g.status, color)
                    }
                    Text("₹${if (g.amount % 1.0 == 0.0) g.amount.toLong().toString() else "%.2f".format(g.amount)}  •  ${whenText(g.created)}")
                    Text("From: ${g.creator.ifEmpty { "-" }} (${g.creatorUid})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (g.claimedBy.isNotEmpty()) Text("Claimed by: ${g.claimedName.ifEmpty { "-" }} (${g.claimedBy})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
