package com.indxff.admin.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.indxff.admin.vm.AdminDailyConfigUiState
import com.indxff.core.model.AdTiersConfig
import com.indxff.core.model.DailyQuizConfig
import com.indxff.core.ui.components.IndxffCard
import com.indxff.core.ui.theme.IndxffColors

@Composable
fun AdminDailyTasksManagerScreen(
    uiState: AdminDailyConfigUiState,
    onSaveAdTiers: (AdTiersConfig) -> Unit,
    onSaveQuizConfig: (DailyQuizConfig) -> Unit,
    onAddQuestion: (text: String, type: String, opts: List<String>, ans: List<String>, cat: String, exp: String) -> Unit,
    onImportJson: (String) -> Unit,
    onToggleQuestion: (String, Boolean) -> Unit,
    onDeleteQuestion: (String) -> Unit,
    onSetUserBlocked: (uid: String, dateKey: String, blocked: Boolean) -> Unit,
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Ad Tiers") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Quiz Bank") })
            Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Monitor") })
        }

        uiState.message?.let { Text(it, color = IndxffColors.SuccessGreen, style = MaterialTheme.typography.bodySmall) }
        uiState.error?.let { Text(it, color = IndxffColors.DangerRed, style = MaterialTheme.typography.bodySmall) }

        when (tab) {
            0 -> AdTiersTab(uiState.adTiers, onSaveAdTiers)
            1 -> QuizBankTab(uiState, onSaveQuizConfig, onAddQuestion, onImportJson, onToggleQuestion, onDeleteQuestion)
            else -> MonitorTab(uiState, onSetUserBlocked)
        }
    }
}

@Composable
private fun AdTiersTab(cfg: AdTiersConfig, onSave: (AdTiersConfig) -> Unit) {
    var highReward by rememberSaveable(cfg) { mutableStateOf(cfg.high.rewardPerAd.toString()) }
    var highLimit by rememberSaveable(cfg) { mutableStateOf(cfg.high.dailyLimit.toString()) }
    var lowReward by rememberSaveable(cfg) { mutableStateOf(cfg.low.rewardPerAd.toString()) }
    var lowLimit by rememberSaveable(cfg) { mutableStateOf(cfg.low.dailyLimit.toString()) }
    var maxAds by rememberSaveable(cfg) { mutableStateOf(cfg.maxAdsPerUserPerDay.toString()) }
    var cooldown by rememberSaveable(cfg) { mutableStateOf(cfg.high.cooldownSeconds.toString()) }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            IndxffCard(accentBorder = true) {
                Text("High Tier (Rewarded) & Low Tier (Rewarded Interstitial)", fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = highReward, onValueChange = { highReward = it }, label = { Text("High Pts") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = highLimit, onValueChange = { highLimit = it }, label = { Text("High Limit") }, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = lowReward, onValueChange = { lowReward = it }, label = { Text("Low Pts") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = lowLimit, onValueChange = { lowLimit = it }, label = { Text("Low Limit") }, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = maxAds, onValueChange = { maxAds = it }, label = { Text("Max Ads/Day") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = cooldown, onValueChange = { cooldown = it }, label = { Text("Cooldown (s)") }, modifier = Modifier.weight(1f))
                }
                Button(onClick = {
                    val cd = cooldown.toIntOrNull() ?: 60
                    onSave(
                        cfg.copy(
                            high = cfg.high.copy(rewardPerAd = highReward.toDoubleOrNull() ?: 10.0, dailyLimit = highLimit.toIntOrNull() ?: 5, cooldownSeconds = cd),
                            low = cfg.low.copy(rewardPerAd = lowReward.toDoubleOrNull() ?: 5.0, dailyLimit = lowLimit.toIntOrNull() ?: 5, cooldownSeconds = cd),
                            maxAdsPerUserPerDay = maxAds.toIntOrNull() ?: 10,
                        ),
                    )
                }, modifier = Modifier.fillMaxWidth()) { Text("Save Ad Tier Config") }
            }
        }
    }
}

@Composable
private fun QuizBankTab(
    uiState: AdminDailyConfigUiState,
    onSaveQuizCfg: (DailyQuizConfig) -> Unit,
    onAddQuestion: (String, String, List<String>, List<String>, String, String) -> Unit,
    onImportJson: (String) -> Unit,
    onToggle: (String, Boolean) -> Unit,
    onDelete: (String) -> Unit,
) {
    var qPerDay by rememberSaveable(uiState.quizConfig) { mutableStateOf(uiState.quizConfig.questionsPerDay.toString()) }
    var qReward by rememberSaveable(uiState.quizConfig) { mutableStateOf(uiState.quizConfig.quizReward.toString()) }
    var qText by rememberSaveable { mutableStateOf("") }
    var qType by rememberSaveable { mutableStateOf("MCQ") }
    var optsCsv by rememberSaveable { mutableStateOf("A,B,C,D") }
    var ans by rememberSaveable { mutableStateOf("") }
    var bulkJson by rememberSaveable { mutableStateOf("") }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            IndxffCard {
                Text("Daily Quiz Settings", fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = qPerDay, onValueChange = { qPerDay = it }, label = { Text("Q/Day") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = qReward, onValueChange = { qReward = it }, label = { Text("Reward Pts") }, modifier = Modifier.weight(1f))
                }
                Button(onClick = {
                    onSaveQuizCfg(uiState.quizConfig.copy(questionsPerDay = qPerDay.toIntOrNull() ?: 5, quizReward = qReward.toDoubleOrNull() ?: 10.0))
                }) { Text("Save Quiz Rules") }
            }
        }
        item {
            IndxffCard(accentBorder = true) {
                Text("Add Question (SHA-256 Salted)", fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = qType == "MCQ", onClick = { qType = "MCQ" }, label = { Text("MCQ") })
                    FilterChip(selected = qType == "TYPED", onClick = { qType = "TYPED" }, label = { Text("TYPED") })
                }
                OutlinedTextField(value = qText, onValueChange = { qText = it }, label = { Text("Question") }, modifier = Modifier.fillMaxWidth())
                if (qType == "MCQ") {
                    OutlinedTextField(value = optsCsv, onValueChange = { optsCsv = it }, label = { Text("Options (comma-separated)") }, modifier = Modifier.fillMaxWidth())
                }
                OutlinedTextField(value = ans, onValueChange = { ans = it }, label = { Text("Correct Answer") }, modifier = Modifier.fillMaxWidth())
                Button(onClick = {
                    onAddQuestion(qText, qType, optsCsv.split(",").map { it.trim() }, listOf(ans), "Esports", "")
                    qText = ""; ans = ""
                }, modifier = Modifier.fillMaxWidth()) { Text("Add Question") }
            }
        }
        item {
            IndxffCard {
                Text("Bulk JSON Import", fontWeight = FontWeight.Bold)
                OutlinedTextField(value = bulkJson, onValueChange = { bulkJson = it }, label = { Text("[{\"text\":\"...\",\"answer\":\"...\"}]") }, modifier = Modifier.fillMaxWidth())
                OutlinedButton(onClick = { onImportJson(bulkJson); bulkJson = "" }) { Text("Import JSON Array") }
            }
        }
        items(uiState.questions, key = { it.id }) { q ->
            IndxffCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(q.text, fontWeight = FontWeight.Bold)
                        Text("${q.type} • ${q.category}", style = MaterialTheme.typography.labelSmall)
                    }
                    Switch(checked = q.enabled, onCheckedChange = { onToggle(q.id, it) })
                }
                TextButton(onClick = { onDelete(q.id) }) { Text("Delete", color = IndxffColors.DangerRed) }
            }
        }
    }
}

@Composable
private fun MonitorTab(uiState: AdminDailyConfigUiState, onSetBlocked: (String, String, Boolean) -> Unit) {
    val flat = uiState.dailyProgressMap.entries.flatMap { (uid, list) -> list.map { uid to it } }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(flat, key = { "${it.first}_${it.second.dateKey}" }) { (uid, p) ->
            IndxffCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${uid.take(10)} (${p.dateKey})", fontWeight = FontWeight.Bold)
                    Text("${p.adsToday} ads • ${p.pointsToday.toLong()} pts", color = IndxffColors.MetallicGold)
                }
                OutlinedButton(onClick = { onSetBlocked(uid, p.dateKey, !p.blocked) }) {
                    Text(if (p.blocked) "Unblock Daily Ads" else "Block Suspicious Activity")
                }
            }
        }
    }
}
