package com.indxff.user.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.indxff.core.model.*
import com.indxff.core.ui.theme.IndColors
import com.indxff.core.util.Dates
import com.indxff.user.DailyViewModel
import com.indxff.user.ads.AdManager
import com.indxff.user.ads.AdState
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun coin(v: Double) = "₹" + if (v % 1.0 == 0.0) v.toLong().toString() else "%.2f".format(v)

@Composable
fun DailyScreen() {
    val vm: DailyViewModel = viewModel()
    val tiers by vm.tiers.collectAsStateWithLifecycle()
    val cfg by vm.quizCfg.collectAsStateWithLifecycle()
    val st by vm.state.collectAsStateWithLifecycle()
    val history by vm.history.collectAsStateWithLifecycle()
    val blocked by vm.blocked.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val highState by AdManager.high.collectAsStateWithLifecycle()
    val lowState by AdManager.low.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    val activity = remember(ctx) { ctx.findActivity() }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var intro by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { while (true) { delay(1000); now = System.currentTimeMillis() } }

    val left = Dates.millisUntilIstMidnight(now) / 1000
    val countdown = "%02d:%02d:%02d".format(left / 3600, (left % 3600) / 60, left % 60)

    // third card (if the admin allows 3) = first enabled bonus task
    val bonus = tiers.bonusTasks.values.filter { it.enabled && it.adsRequired > 0 && it.bonus > 0 }
    val cardKeys = buildList {
        if (tiers.high.enabled && tiers.high.rewardPerAd > 0) add("high")
        if (tiers.low.enabled && tiers.low.rewardPerAd > 0) add("low")
    }.take(tiers.adCardsUnlocked)

    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            IndCard(Modifier.fillMaxWidth()) {
                Text("Daily Tasks", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                Text("Earned today: ${coin(st.coinsToday)}", fontWeight = FontWeight.SemiBold, color = IndColors.Success)
                Text("Resets in $countdown", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Coins go to your Main Balance and cannot be withdrawn.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        message?.let { m ->
            item {
                IndCard(Modifier.fillMaxWidth()) {
                    Text(m, fontWeight = FontWeight.SemiBold)
                    TextButton(onClick = { vm.clearMessage() }) { Text("OK") }
                }
            }
        }
        if (blocked) {
            item { Text("Daily Tasks are not available for your account.", Modifier.fillMaxWidth().padding(20.dp), textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.error) }
            return@LazyColumn
        }
        item { SectionTitle("Step 1: Daily Quiz") }
        item { QuizCard(vm, st, cfg) }
        item { SectionTitle("Step 2: Watch & Earn") }
        if (!st.quizDone) item {
            Text("Finish the quiz to unlock the ad rewards.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (cardKeys.isEmpty() && bonus.isEmpty()) item { Text("No reward tasks are available right now.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items(cardKeys, key = { it }) { key ->
            val tier = if (key == "high") tiers.high else tiers.low
            val count = if (key == "high") st.highToday else st.lowToday
            val last = if (key == "high") st.lastHighAt else st.lastLowAt
            val adState = if (key == "high") highState else lowState
            val cooldown = ((last + tier.cooldownSeconds * 1000L - now) / 1000).coerceAtLeast(0)
            val reason = when {
                !st.quizDone -> "Locked: finish the quiz"
                count >= tier.dailyLimit -> "Daily limit reached"
                st.adsToday >= tiers.maxAdsPerUserPerDay -> "Today's ad limit reached"
                cooldown > 0 -> "Next ad in ${cooldown}s"
                adState == AdState.FAILED -> "No ad available now"
                adState != AdState.READY -> "Loading ad..."
                else -> null
            }
            IndCard(Modifier.fillMaxWidth()) {
                Text(tier.title.ifEmpty { if (key == "high") "Big reward" else "Small reward" }, fontWeight = FontWeight.ExtraBold)
                if (tier.description.isNotEmpty()) Text(tier.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip("Reward ${coin(tier.rewardPerAd)}", IndColors.Success)
                    Chip("$count / ${tier.dailyLimit} today", MaterialTheme.colorScheme.primary)
                }
                Spacer(Modifier.height(10.dp))
                PrimaryButton(reason ?: "Watch ad & earn ${coin(tier.rewardPerAd)}", enabled = reason == null && activity != null) { intro = key }
            }
        }
        items(bonus.take(if (cardKeys.size < tiers.adCardsUnlocked) tiers.adCardsUnlocked - cardKeys.size else 0), key = { "b_" + it.id }) { task ->
            val claimed = st.bonusClaimed[task.id] ?: 0
            val need = task.adsRequired * (claimed + 1)
            val ready = st.adsToday >= need && claimed < task.dailyLimit
            IndCard(Modifier.fillMaxWidth()) {
                Text(task.title.ifEmpty { "Watch ${task.adsRequired} ads" }, fontWeight = FontWeight.ExtraBold)
                Text("Watch ${task.adsRequired} ads → bonus ${coin(task.bonus)}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                LinearProgressIndicator(progress = { (st.adsToday.toFloat() / need).coerceIn(0f, 1f) }, Modifier.fillMaxWidth().padding(vertical = 8.dp))
                PrimaryButton(if (claimed >= task.dailyLimit) "Claimed" else "Claim ${coin(task.bonus)}", enabled = ready) { vm.claimBonus(task) }
            }
        }
        item { SectionTitle("Today's rewards") }
        if (history.isEmpty()) item { Text("No ad rewards yet today.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items(history, key = { it.id }) { h ->
            Row(Modifier.fillMaxWidth()) {
                Text((if (h.tier == "high") "Big reward" else "Small reward") + "  •  " + SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(h.ts)), Modifier.weight(1f))
                Text("+${coin(h.amount)}", color = IndColors.Success, fontWeight = FontWeight.Bold)
            }
        }
    }

    intro?.let { key ->
        val tier = if (key == "high") tiers.high else tiers.low
        AlertDialog(
            onDismissRequest = { intro = null },
            title = { Text("Watch a short video") },
            text = { Text("Watch a short video to earn ${coin(tier.rewardPerAd)}. Watch it until the end to get the reward.") },
            confirmButton = { TextButton(onClick = { intro = null; activity?.let { vm.watch(it, key) } }) { Text("Watch") } },
            dismissButton = { TextButton(onClick = { intro = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun QuizCard(vm: DailyViewModel, st: DailyState, cfg: DailyQuizConfig) {
    val questions by vm.questions.collectAsStateWithLifecycle()
    val loading by vm.loadingQuiz.collectAsStateWithLifecycle()
    val error by vm.quizError.collectAsStateWithLifecycle()
    val last by vm.lastAnswer.collectAsStateWithLifecycle()
    val submitting by vm.submitting.collectAsStateWithLifecycle()
    var typed by remember { mutableStateOf("") }
    var picked by remember { mutableStateOf("") }

    IndCard(Modifier.fillMaxWidth()) {
        when {
            loading -> Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            error != null -> {
                Text(error ?: "", color = MaterialTheme.colorScheme.error)
                TextButton(onClick = { vm.loadQuiz() }) { Text("Try again") }
            }
            questions.isEmpty() -> Text("No quiz is available today.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            last != null -> {
                val r = last!!
                Text(if (r.correct) "Correct ✓" else "Wrong ✗", fontWeight = FontWeight.ExtraBold, color = if (r.correct) IndColors.Success else IndColors.Danger)
                if (!r.correct && !r.done) Text("Attempts left: ${r.attemptsLeft}")
                if (r.done) Text(if (r.passed) "Quiz completed! " + if (r.reward > 0) "${coin(r.reward)} added." else "" else "Quiz finished. Not enough correct answers today.")
                Spacer(Modifier.height(8.dp))
                PrimaryButton(if (r.done) "Continue" else "Next") { typed = ""; picked = ""; vm.clearAnswer() }
            }
            st.quizDone -> {
                Text("Quiz completed ✓", fontWeight = FontWeight.ExtraBold, color = IndColors.Success)
                Text("${st.correct} / ${questions.size} correct" + if (!st.quizPassed) "  •  Try again tomorrow for the quiz reward." else "")
            }
            else -> {
                val q = questions.firstOrNull { it.id !in st.solved && (st.attempts[it.id] ?: 0) < cfg.attemptsPerQuestion }
                if (q == null) {
                    Text("Checking your result...", color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    val index = questions.indexOf(q) + 1
                    val attemptsLeft = cfg.attemptsPerQuestion - (st.attempts[q.id] ?: 0)
                    Text("Question $index of ${questions.size}  •  Attempts left: $attemptsLeft", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LinearProgressIndicator(progress = { (st.solved.size.toFloat() / questions.size).coerceIn(0f, 1f) }, Modifier.fillMaxWidth().padding(vertical = 6.dp))
                    Text(q.text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    if (q.type == QuestionType.MCQ && q.options.isNotEmpty()) {
                        q.options.forEach { opt ->
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(picked == opt, { picked = opt })
                                Text(opt, Modifier.weight(1f))
                            }
                        }
                    } else {
                        OutlinedTextField(typed, { typed = it }, label = { Text("Your answer") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    Spacer(Modifier.height(10.dp))
                    val answer = if (q.type == QuestionType.MCQ && q.options.isNotEmpty()) picked else typed
                    PrimaryButton("Submit answer", enabled = answer.isNotBlank(), busy = submitting) { vm.submit(q.id, answer) }
                }
            }
        }
    }
}
