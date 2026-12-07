package com.indxff.admin.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.indxff.admin.*
import com.indxff.core.data.Repos
import com.indxff.core.model.*
import com.indxff.core.ui.theme.IndColors
import com.indxff.core.util.Dates
import kotlinx.coroutines.launch

private fun fmt(d: Double) = if (d % 1.0 == 0.0) d.toLong().toString() else d.toString()

@Composable
private fun Num(label: String, v: String, modifier: Modifier = Modifier, onChange: (String) -> Unit) {
    OutlinedTextField(v, onChange, label = { Text(label) }, singleLine = true, modifier = modifier,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
}

@Composable
fun DailyManagerScreen(vm: AdminViewModel) {
    var tab by remember { mutableIntStateOf(0) }
    val names = listOf("Rewards", "Questions", "Quiz", "Live", "Block")
    Column(Modifier.fillMaxSize()) {
        ScrollableTabRow(selectedTabIndex = tab, edgePadding = 8.dp) {
            names.forEachIndexed { i, n -> Tab(tab == i, { tab = i }, text = { Text(n, fontWeight = FontWeight.Bold) }) }
        }
        when (tab) {
            0 -> RewardSettings()
            1 -> QuestionBank()
            2 -> QuizSettings()
            3 -> LiveStats(vm)
            else -> BlockUsers(vm)
        }
    }
}

// ---------------------------------------------------------------- (a) rewards + ad tiers

@Composable
private fun RewardSettings() {
    val cfg by remember { Repos.daily.tiers() }.collectAsStateWithLifecycle(AdTiersConfig())
    var form by remember(cfg) { mutableStateOf(cfg) }
    var msg by remember { mutableStateOf<String?>(null) }
    var editBonus by remember { mutableStateOf<BonusTask?>(null) }
    val scope = rememberCoroutineScope()

    // what one player can earn at most in a day
    var left = form.maxAdsPerUserPerDay
    var adCoins = 0.0
    listOf(form.high, form.low).filter { it.enabled }.sortedByDescending { it.rewardPerAd }.forEach { t ->
        val n = minOf(t.dailyLimit, left).coerceAtLeast(0); left -= n; adCoins += n * t.rewardPerAd
    }
    val maxDay = adCoins + form.quizBonus

    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { TierEditor("Tier HIGH (Rewarded video)", form.high) { form = form.copy(high = it) } }
        item { TierEditor("Tier LOW (Rewarded Interstitial)", form.low) { form = form.copy(low = it) } }
        item {
            IndCard(Modifier.fillMaxWidth()) {
                Text("Global rules", fontWeight = FontWeight.ExtraBold)
                Num("Max ads per player per day", form.maxAdsPerUserPerDay.toString(), Modifier.fillMaxWidth()) { form = form.copy(maxAdsPerUserPerDay = it.toIntOrNull() ?: form.maxAdsPerUserPerDay) }
                Num("Daily budget cap (total coins the app may pay)", fmt(form.dailyBudgetCap), Modifier.fillMaxWidth()) { form = form.copy(dailyBudgetCap = it.toDoubleOrNull() ?: form.dailyBudgetCap) }
                Num("Quiz bonus (coins for completing the quiz)", fmt(form.quizBonus), Modifier.fillMaxWidth()) { form = form.copy(quizBonus = it.toDoubleOrNull() ?: form.quizBonus) }
                Text("Ad cards unlocked", Modifier.padding(top = 8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1, 2, 3).forEach { n -> FilterChip(form.adCardsUnlocked == n, { form = form.copy(adCardsUnlocked = n) }, label = { Text("$n") }) }
                }
            }
        }
        item {
            IndCard(Modifier.fillMaxWidth()) {
                Text("Live preview", fontWeight = FontWeight.ExtraBold)
                Text("One player can earn at most ${money(maxDay)} per day (${form.maxAdsPerUserPerDay - left} ads + quiz).")
                if (form.dailyBudgetCap > 0 && maxDay > 0) Text("The budget cap is reached by about ${(form.dailyBudgetCap / maxDay).toInt()} players at the maximum.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (form.dailyBudgetCap <= 0) Text("Set a daily budget cap, otherwise no ad reward is paid.", color = MaterialTheme.colorScheme.error)
            }
        }
        item {
            IndCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Bonus tasks", Modifier.weight(1f), fontWeight = FontWeight.ExtraBold)
                    TextButton(onClick = { editBonus = BonusTask(id = "b" + System.currentTimeMillis(), title = "", adsRequired = 5, bonus = 1.0, dailyLimit = 1, enabled = true) }) { Text("Add") }
                }
                if (form.bonusTasks.isEmpty()) Text("None", color = MaterialTheme.colorScheme.onSurfaceVariant)
                form.bonusTasks.values.forEach { b ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("${b.title.ifEmpty { "Watch ${b.adsRequired} ads" }}: ${b.adsRequired} ads → ${money(b.bonus)} (x${b.dailyLimit})" + if (!b.enabled) " [off]" else "", Modifier.weight(1f))
                        TextButton(onClick = { editBonus = b }) { Text("Edit") }
                        TextButton(onClick = { form = form.copy(bonusTasks = form.bonusTasks - b.id) }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                    }
                }
            }
        }
        item {
            msg?.let { Text(it, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold) }
            PrimaryButton("Save reward settings") { scope.launch { msg = AdminRepo.saveAdTiers(form).fold({ "Saved" }, { it.message }) } }
        }
    }
    editBonus?.let { b ->
        var title by remember(b) { mutableStateOf(b.title) }
        var ads by remember(b) { mutableStateOf(b.adsRequired.toString()) }
        var bonus by remember(b) { mutableStateOf(fmt(b.bonus)) }
        var lim by remember(b) { mutableStateOf(b.dailyLimit.toString()) }
        var on by remember(b) { mutableStateOf(b.enabled) }
        AlertDialog(onDismissRequest = { editBonus = null }, title = { Text("Bonus task") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(title, { title = it }, label = { Text("Title") }, singleLine = true)
                    Num("Ads required", ads) { ads = it }; Num("Bonus coins", bonus) { bonus = it }; Num("Daily limit", lim) { lim = it }
                    Row(verticalAlignment = Alignment.CenterVertically) { Switch(on, { on = it }); Text("  Enabled") }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val nb = b.copy(title = title, adsRequired = ads.toIntOrNull() ?: 1, bonus = bonus.toDoubleOrNull() ?: 0.0, dailyLimit = lim.toIntOrNull() ?: 1, enabled = on)
                    form = form.copy(bonusTasks = form.bonusTasks + (nb.id to nb)); editBonus = null
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { editBonus = null }) { Text("Cancel") } })
    }
}

@Composable
private fun TierEditor(title: String, t: AdTier, onChange: (AdTier) -> Unit) {
    IndCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.weight(1f), fontWeight = FontWeight.ExtraBold)
            Switch(t.enabled, { onChange(t.copy(enabled = it)) })
        }
        OutlinedTextField(t.title, { onChange(t.copy(title = it)) }, label = { Text("Title shown to players") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(t.description, { onChange(t.copy(description = it)) }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
        var reward by remember { mutableStateOf(fmt(t.rewardPerAd)) }
        var lim by remember { mutableStateOf(t.dailyLimit.toString()) }
        var cool by remember { mutableStateOf(t.cooldownSeconds.toString()) }
        Num("Reward per ad (coins)", reward, Modifier.fillMaxWidth()) { reward = it; it.toDoubleOrNull()?.let { v -> onChange(t.copy(rewardPerAd = v)) } }
        Num("Daily limit (ads)", lim, Modifier.fillMaxWidth()) { lim = it; it.toIntOrNull()?.let { v -> onChange(t.copy(dailyLimit = v)) } }
        Num("Cooldown (seconds)", cool, Modifier.fillMaxWidth()) { cool = it; it.toIntOrNull()?.let { v -> onChange(t.copy(cooldownSeconds = v)) } }
        Text("The app only chooses the ad format; AdMob decides the real ad and its length.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// ---------------------------------------------------------------- (b) question bank

@Composable
private fun QuestionBank() {
    val qs by remember { AdminRepo.questions() }.collectAsStateWithLifecycle(emptyList())
    val stats by remember { AdminRepo.questionStats() }.collectAsStateWithLifecycle(emptyMap())
    val scope = rememberCoroutineScope()
    var q by remember { mutableStateOf("") }
    var cat by remember { mutableStateOf("") }
    var edit by remember { mutableStateOf<QuizQuestionAdmin?>(null) }
    var adding by remember { mutableStateOf(false) }
    var bulk by remember { mutableStateOf(false) }
    var cats by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf<String?>(null) }
    var del by remember { mutableStateOf<QuizQuestionAdmin?>(null) }
    val categories = qs.map { it.category }.filter { it.isNotEmpty() }.distinct().sorted()
    val list = qs.filter { (cat.isEmpty() || it.category == cat) && (q.isBlank() || it.text.contains(q, true)) }

    LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { adding = true }) { Text("Add") }
                OutlinedButton(onClick = { bulk = true }) { Text("Bulk import") }
                OutlinedButton(onClick = { cats = true }) { Text("Categories") }
            }
        }
        item {
            OutlinedButton(onClick = { scope.launch { msg = AdminRepo.seedSamples().fold({ "Added $it sample questions" }, { it.message }) } }) { Text("Add 10 sample questions") }
            msg?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
        }
        item { OutlinedTextField(q, { q = it }, singleLine = true, placeholder = { Text("Search question") }, modifier = Modifier.fillMaxWidth()) }
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(cat.isEmpty(), { cat = "" }, label = { Text("All (${qs.size})") })
                categories.forEach { c -> FilterChip(cat == c, { cat = c }, label = { Text(c) }) }
            }
        }
        items(list, key = { it.id }) { x ->
            val s = stats[x.id]
            IndCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        Text(x.text, fontWeight = FontWeight.Bold)
                        Text("${x.type}  •  ${x.category.ifEmpty { "no category" }}" + if (x.options.isNotEmpty()) "  •  " + x.options.joinToString(" / ") else "",
                            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(if (s == null || s.answered == 0L) "Shown ${s?.shown ?: 0}  •  not answered yet" else
                            "Shown ${s.shown}  •  answered ${s.answered}  •  ${(s.correct * 100 / s.answered)}% correct", style = MaterialTheme.typography.bodyMedium)
                    }
                    Switch(x.enabled, { on -> scope.launch { AdminRepo.setQuestionEnabled(x.id, on) } })
                }
                Row {
                    TextButton(onClick = { edit = x }) { Text("Edit / Preview") }
                    TextButton(onClick = { del = x }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                }
            }
        }
    }
    if (adding) QuestionDialog(null, categories) { adding = false }
    edit?.let { QuestionDialog(it, categories) { edit = null } }
    if (bulk) BulkDialog(categories) { bulk = false }
    if (cats) CategoryDialog(qs) { cats = false }
    del?.let { d ->
        AlertDialog(onDismissRequest = { del = null }, title = { Text("Delete question?") }, text = { Text(d.text) },
            confirmButton = { TextButton(onClick = { scope.launch { AdminRepo.deleteQuestion(d.id) }; del = null }) { Text("Delete", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { del = null }) { Text("Cancel") } })
    }
}

@Composable
private fun QuestionDialog(existing: QuizQuestionAdmin?, categories: List<String>, onClose: () -> Unit) {
    var text by remember { mutableStateOf(existing?.text ?: "") }
    var type by remember { mutableStateOf(existing?.type ?: QuestionType.MCQ) }
    var options by remember { mutableStateOf(existing?.options?.joinToString("\n") ?: "") }
    var answers by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(existing?.category ?: "") }
    var diff by remember { mutableIntStateOf(existing?.difficulty ?: 1) }
    var expl by remember { mutableStateOf(existing?.explanation ?: "") }
    var on by remember { mutableStateOf(existing?.enabled ?: true) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val opts = options.lines().map { it.trim() }.filter { it.isNotEmpty() }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(if (existing == null) "New question" else "Edit question") },
        text = {
            Column(Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(QuestionType.MCQ to "Choice", QuestionType.TYPED to "Typed", QuestionType.MATH_AUTO to "Auto maths").forEach { (t, l) ->
                        FilterChip(type == t, { type = t }, label = { Text(l) })
                    }
                }
                OutlinedTextField(text, { text = it }, label = { Text("Question") })
                if (type == QuestionType.MCQ) OutlinedTextField(options, { options = it }, label = { Text("Options (one per line, no True/False)") })
                if (type != QuestionType.MATH_AUTO) OutlinedTextField(answers, { answers = it },
                    label = { Text(if (type == QuestionType.MCQ) "Correct option" else "Accepted answers (comma separated)") },
                    supportingText = { if (existing != null) Text("Leave empty to keep the current answer (answers are stored hidden).") })
                OutlinedTextField(category, { category = it }, label = { Text("Category") }, singleLine = true,
                    supportingText = { if (categories.isNotEmpty()) Text("Existing: " + categories.joinToString()) })
                OutlinedTextField(expl, { expl = it }, label = { Text("Explanation (optional)") })
                Row(verticalAlignment = Alignment.CenterVertically) { Switch(on, { on = it }); Text("  Enabled") }
                HorizontalDivider()
                Text("Preview (what the player sees)", fontWeight = FontWeight.Bold)
                Text(if (type == QuestionType.MATH_AUTO) "7 + 5 = ?   (random for every player)" else text.ifEmpty { "..." })
                if (type == QuestionType.MCQ) opts.forEach { Text("○  $it") } else if (type == QuestionType.TYPED) Text("[ Your answer ]")
                ErrorText(error)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                scope.launch {
                    AdminRepo.saveQuestion(QuestionForm(existing?.id, text, type, opts,
                        if (type == QuestionType.MCQ) listOf(answers) else answers.split(",").map { it.trim() }, category, diff, expl, on))
                        .fold({ onClose() }, { error = it.message })
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Cancel") } },
    )
}

@Composable
private fun BulkDialog(categories: List<String>, onClose: () -> Unit) {
    var text by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    AlertDialog(
        onDismissRequest = onClose, title = { Text("Bulk import") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("One question per line:\nquestion | option A | option B | option C | option D | correct option\nor for typed answers:\nquestion | answer", style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(category, { category = it }, label = { Text("Category") }, singleLine = true)
                OutlinedTextField(text, { text = it }, label = { Text("Questions") }, modifier = Modifier.heightIn(min = 160.dp))
                result?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val (ok, bad) = AdminRepo.parseBulk(text, category)
                if (bad.isNotEmpty()) result = bad.take(6).joinToString("\n") + (if (bad.size > 6) "\n..." else "") + "\nFix these lines, then try again."
                else if (ok.isEmpty()) result = "Nothing to import."
                else scope.launch { result = AdminRepo.importQuestions(ok).fold({ "Imported $it questions" }, { it.message }) }
            }) { Text("Import") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Close") } },
    )
}

@Composable
private fun CategoryDialog(qs: List<QuizQuestionAdmin>, onClose: () -> Unit) {
    val groups = qs.groupBy { it.category.ifEmpty { "(none)" } }
    var rename by remember { mutableStateOf<String?>(null) }
    var newName by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    AlertDialog(
        onDismissRequest = onClose, title = { Text("Categories") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                groups.forEach { (c, l) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("$c  (${l.size})", Modifier.weight(1f))
                        if (c != "(none)") TextButton(onClick = { rename = c; newName = c }) { Text("Rename") }
                    }
                }
                rename?.let { old ->
                    OutlinedTextField(newName, { newName = it }, singleLine = true, label = { Text("New name for $old") })
                    TextButton(onClick = { scope.launch { AdminRepo.renameCategory(old, newName, qs); rename = null } }) { Text("Save name") }
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Close") } },
    )
}

// ---------------------------------------------------------------- (c) daily quiz settings

@Composable
private fun QuizSettings() {
    val cfg by remember { Repos.daily.quizConfig() }.collectAsStateWithLifecycle(DailyQuizConfig())
    var f by remember(cfg) { mutableStateOf(cfg) }
    var fixed by remember(cfg) { mutableStateOf(cfg.fixedIds.joinToString(",")) }
    var msg by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        IndCard(Modifier.fillMaxWidth()) {
            Text("Daily Quiz", fontWeight = FontWeight.ExtraBold)
            Num("Questions per day", f.questionsPerDay.toString(), Modifier.fillMaxWidth()) { f = f.copy(questionsPerDay = it.toIntOrNull() ?: f.questionsPerDay) }
            Num("Attempts per question", f.attemptsPerQuestion.toString(), Modifier.fillMaxWidth()) { f = f.copy(attemptsPerQuestion = it.toIntOrNull() ?: f.attemptsPerQuestion) }
            Num("Quiz reward (coins, 0 = use quiz bonus)", fmt(f.quizReward), Modifier.fillMaxWidth()) { f = f.copy(quizReward = it.toDoubleOrNull() ?: f.quizReward) }
            Text("Pass rule", Modifier.padding(top = 6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(f.passRule == "ALL", { f = f.copy(passRule = "ALL") }, label = { Text("All correct") })
                FilterChip(f.passRule == "MIN", { f = f.copy(passRule = "MIN") }, label = { Text("Minimum N correct") })
            }
            if (f.passRule == "MIN") Num("Minimum correct", f.minCorrect.toString(), Modifier.fillMaxWidth()) { f = f.copy(minCorrect = it.toIntOrNull() ?: f.minCorrect) }
            Text("Questions come from", Modifier.padding(top = 6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(f.mode == "RANDOM", { f = f.copy(mode = "RANDOM") }, label = { Text("Random pool") })
                FilterChip(f.mode == "FIXED", { f = f.copy(mode = "FIXED") }, label = { Text("Fixed set for a date") })
            }
            if (f.mode == "FIXED") {
                OutlinedTextField(f.fixedDate, { f = f.copy(fixedDate = it) }, label = { Text("Date (yyyy-MM-dd, India time)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(fixed, { fixed = it }, label = { Text("Question ids (comma separated)") }, modifier = Modifier.fillMaxWidth())
            }
            Text("Auto maths range", Modifier.padding(top = 6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Num("From", f.mathMin.toString(), Modifier.weight(1f)) { f = f.copy(mathMin = it.toIntOrNull() ?: f.mathMin) }
                Num("To", f.mathMax.toString(), Modifier.weight(1f)) { f = f.copy(mathMax = it.toIntOrNull() ?: f.mathMax) }
            }
        }
        msg?.let { Text(it, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold) }
        PrimaryButton("Save quiz settings") {
            val ids = fixed.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            scope.launch { msg = AdminRepo.saveQuizConfig(f.copy(fixedIds = ids)).fold({ "Saved" }, { it.message }) }
        }
    }
}

// ---------------------------------------------------------------- (d)(e) log + live stats

@Composable
private fun LiveStats(vm: AdminViewModel) {
    val date = remember { Dates.todayIst() }
    val day by remember { AdminRepo.dayStats(date) }.collectAsStateWithLifecycle(DayStats(0.0, 0))
    val cfg by remember { Repos.daily.tiers() }.collectAsStateWithLifecycle(AdTiersConfig())
    val users by vm.users.collectAsStateWithLifecycle()
    val names = remember(users) { users.associate { it.uid to it.name } }
    var rows by remember { mutableStateOf<List<ProgressRow>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()
    fun load() { loading = true; scope.launch { rows = runCatching { AdminRepo.todayProgress(date) }.getOrDefault(emptyList()); loading = false } }
    LaunchedEffect(Unit) { load() }
    LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            IndCard(Modifier.fillMaxWidth()) {
                Text("Today ($date)", fontWeight = FontWeight.ExtraBold)
                Text("Ads watched: ${day.adsWatched}")
                Text("Coins paid: ${money(day.coinsPaid)}")
                Text("Budget left: " + if (cfg.dailyBudgetCap > 0) money((cfg.dailyBudgetCap - day.coinsPaid).coerceAtLeast(0.0)) + " of ${money(cfg.dailyBudgetCap)}" else "no cap set")
                Text("Players with activity: ${rows.size}")
            }
        }
        item { Row { Text("Ad rewards log", Modifier.weight(1f), fontWeight = FontWeight.ExtraBold); TextButton(onClick = { load() }) { Text("Refresh") } } }
        if (loading) item { CircularProgressIndicator() }
        items(rows.take(100), key = { it.uid }) { r ->
            val flagged = r.ads >= cfg.maxAdsPerUserPerDay || r.high > cfg.high.dailyLimit || r.low > cfg.low.dailyLimit
            IndCard(Modifier.fillMaxWidth()) {
                Row {
                    Text(names[r.uid] ?: r.uid, Modifier.weight(1f), fontWeight = FontWeight.Bold)
                    if (flagged) Chip("FLAGGED", IndColors.Danger)
                }
                Text("Ads ${r.ads} (big ${r.high} / small ${r.low})  •  Coins ${money(r.coins)}", style = MaterialTheme.typography.bodyMedium)
                Text("Quiz: " + if (!r.quizDone) "not finished" else if (r.passed) "passed (${r.correct})" else "finished, not passed (${r.correct})", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

// ---------------------------------------------------------------- (f) block users

@Composable
private fun BlockUsers(vm: AdminViewModel) {
    val users by vm.users.collectAsStateWithLifecycle()
    val blocked by remember { AdminRepo.blockedUsers() }.collectAsStateWithLifecycle(emptySet())
    var q by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val list = users.filter { (q.isBlank() && it.uid in blocked) || (q.isNotBlank() && listOf(it.name, it.email, it.uid).any { s -> s.contains(q.trim(), true) }) }.take(50)
    Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(q, { q = it }, singleLine = true, placeholder = { Text("Search a player to block / unblock") }, modifier = Modifier.fillMaxWidth())
        Text(if (q.isBlank()) "Blocked players (${blocked.size})" else "Results", fontWeight = FontWeight.Bold)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(list, key = { it.uid }) { u ->
                IndCard(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { Text(u.name.ifEmpty { "No Name" }, fontWeight = FontWeight.Bold); Text(u.email, style = MaterialTheme.typography.bodyMedium) }
                        val isB = u.uid in blocked
                        OutlinedButton(onClick = { scope.launch { AdminRepo.setDailyBlocked(u.uid, !isB) } }) { Text(if (isB) "Unblock" else "Block") }
                    }
                }
            }
        }
    }
}
