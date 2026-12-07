package com.indxff.admin.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.indxff.admin.AdminRepo
import com.indxff.admin.ConfigVersion
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Remote Config and Content Editor (replaces the old web "Code Editor").
 * A native app cannot download new code, so the admin edits app_config nodes (feature flags, values) and content pages here.
 * Every publish keeps the old version (last 20), can be rolled back, and is written to admin_log.
 */
@Composable
fun RemoteConfigScreen() {
    var tab by remember { mutableIntStateOf(0) }
    val json by remember { AdminRepo.configJson() }.collectAsStateWithLifecycle("{}")
    Column(Modifier.fillMaxSize()) {
        ScrollableTabRow(selectedTabIndex = tab, edgePadding = 8.dp) {
            listOf("Features", "JSON", "Pages", "History").forEachIndexed { i, n -> Tab(tab == i, { tab = i }, text = { Text(n, fontWeight = FontWeight.Bold) }) }
        }
        when (tab) {
            0 -> FeatureFlags(json)
            1 -> JsonEditor(json)
            2 -> PagesEditor(json)
            else -> HistoryList()
        }
    }
}

private val FLAGS = listOf(
    "withdrawEnabled" to "Withdraw", "giftCardEnabled" to "Gift card", "chatEnabled" to "Chat", "dailyTasksEnabled" to "Daily Tasks",
)

@Composable
private fun FeatureFlags(json: String) {
    val scope = rememberCoroutineScope()
    var msg by remember { mutableStateOf<String?>(null) }
    val features = remember(json) { runCatching { JSONObject(json).optJSONObject("features") }.getOrNull() ?: JSONObject() }
    var state by remember(json) { mutableStateOf(FLAGS.associate { (k, _) -> k to features.optBoolean(k, true) }) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        IndCard(Modifier.fillMaxWidth()) {
            Text("Feature switches", fontWeight = FontWeight.ExtraBold)
            Text("Players see the change live, without a new APK.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FLAGS.forEach { (k, label) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(label, Modifier.weight(1f))
                    Switch(state[k] == true, { on -> state = state + (k to on) })
                }
            }
        }
        msg?.let { Text(it, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold) }
        PrimaryButton("Publish") {
            scope.launch {
                val obj = runCatching { JSONObject(json) }.getOrDefault(JSONObject())
                obj.put("features", JSONObject(state.mapValues { it.value }))
                msg = AdminRepo.publishConfig(obj.toString()).fold({ "Published" }, { it.message })
            }
        }
    }
}

@Composable
private fun JsonEditor(json: String) {
    var text by remember(json) { mutableStateOf(json) }
    var msg by remember { mutableStateOf<String?>(null) }
    var preview by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val error = AdminRepo.validateJson(text)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Raw app_config (advanced)", fontWeight = FontWeight.ExtraBold)
        OutlinedTextField(text, { text = it }, modifier = Modifier.fillMaxWidth().heightIn(min = 260.dp), textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace))
        if (error != null) Text("Invalid JSON: $error", color = MaterialTheme.colorScheme.error) else Text("JSON is valid ✓", color = MaterialTheme.colorScheme.primary)
        msg?.let { Text(it, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { preview = true }, enabled = error == null, modifier = Modifier.weight(1f)) { Text("Preview") }
            Button(onClick = { scope.launch { msg = AdminRepo.publishConfig(text).fold({ "Published" }, { it.message }) } }, enabled = error == null, modifier = Modifier.weight(1f)) { Text("Publish") }
        }
    }
    if (preview) {
        val oldO = runCatching { JSONObject(json) }.getOrDefault(JSONObject())
        val newO = runCatching { JSONObject(text) }.getOrDefault(JSONObject())
        val keys = (oldO.keys().asSequence() + newO.keys().asSequence()).toSet()
        val changed = keys.filter { oldO.opt(it)?.toString() != newO.opt(it)?.toString() }
        AlertDialog(onDismissRequest = { preview = false }, title = { Text("Preview") },
            text = {
                Column(Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState())) {
                    Text(if (changed.isEmpty()) "No changes." else "Changed keys: " + changed.joinToString(), fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Text(runCatching { JSONObject(text).toString(2) }.getOrDefault(text), fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = { TextButton(onClick = { preview = false }) { Text("Close") } })
    }
}

@Composable
private fun PagesEditor(json: String) {
    val pages = remember(json) { AdminRepo.pagesFrom(json) }
    var edit by remember { mutableStateOf<Triple<String, String, Pair<String, String>>?>(null) }
    var adding by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("Content pages: rules, announcements, info. Write HTML or Markdown.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        item { Button(onClick = { adding = true }) { Text("New page") } }
        msg?.let { item { Text(it, color = MaterialTheme.colorScheme.primary) } }
        items(pages, key = { it.first }) { p ->
            IndCard(Modifier.fillMaxWidth()) {
                Text(p.second.ifEmpty { p.first }, fontWeight = FontWeight.Bold)
                Text("id: ${p.first}  •  ${p.third.first}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row {
                    TextButton(onClick = { edit = p }) { Text("Edit") }
                    TextButton(onClick = { scope.launch { msg = AdminRepo.deletePage(p.first).fold({ "Deleted" }, { it.message }) } }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                }
            }
        }
    }
    if (adding) PageDialog(null) { adding = false }
    edit?.let { PageDialog(it) { edit = null } }
}

@Composable
private fun PageDialog(page: Triple<String, String, Pair<String, String>>?, onClose: () -> Unit) {
    var id by remember { mutableStateOf(page?.first ?: "") }
    var title by remember { mutableStateOf(page?.second ?: "") }
    var format by remember { mutableStateOf(page?.third?.first ?: "md") }
    var body by remember { mutableStateOf(page?.third?.second ?: "") }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    AlertDialog(
        onDismissRequest = onClose, title = { Text(if (page == null) "New page" else "Edit page") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(id, { id = it.filter { c -> c.isLetterOrDigit() || c == '_' || c == '-' } }, label = { Text("Page id (letters, numbers, - _)") }, singleLine = true, enabled = page == null)
                OutlinedTextField(title, { title = it }, label = { Text("Title") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(format == "md", { format = "md" }, label = { Text("Markdown") })
                    FilterChip(format == "html", { format = "html" }, label = { Text("HTML") })
                }
                OutlinedTextField(body, { body = it }, label = { Text("Content") }, modifier = Modifier.heightIn(min = 180.dp))
                ErrorText(error)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (id.isBlank()) { error = "Enter a page id"; return@TextButton }
                scope.launch { AdminRepo.editPage(id, title, format, body).fold({ onClose() }, { error = it.message }) }
            }) { Text("Publish") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Cancel") } },
    )
}

@Composable
private fun HistoryList() {
    val list by remember { AdminRepo.configHistory() }.collectAsStateWithLifecycle(emptyList())
    var confirm by remember { mutableStateOf<ConfigVersion?>(null) }
    var msg by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("Last 20 versions. Rollback puts an old version back (the current one is saved too).", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        msg?.let { item { Text(it, color = MaterialTheme.colorScheme.primary) } }
        if (list.isEmpty()) item { Text("No versions yet.") }
        items(list, key = { it.id }) { v ->
            IndCard(Modifier.fillMaxWidth()) {
                Text(SimpleDateFormat("d MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(v.ts)), fontWeight = FontWeight.Bold)
                Text(v.json.take(120), style = MaterialTheme.typography.bodyMedium, fontFamily = FontFamily.Monospace)
                TextButton(onClick = { confirm = v }) { Text("Rollback to this") }
            }
        }
    }
    confirm?.let { v ->
        AlertDialog(onDismissRequest = { confirm = null }, title = { Text("Roll back?") }, text = { Text("Players get this older configuration immediately.") },
            confirmButton = { TextButton(onClick = { confirm = null; scope.launch { msg = AdminRepo.publishConfig(v.json).fold({ "Rolled back" }, { it.message }) } }) { Text("Roll back") } },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text("Cancel") } })
    }
}
