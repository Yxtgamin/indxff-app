package com.indxff.user.ui.dailytasks

import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.indxff.core.model.AdTier
import com.indxff.core.ui.components.IndxffCard
import com.indxff.core.ui.components.VirtualPointsPill
import com.indxff.core.ui.theme.IndxffColors
import com.indxff.user.vm.DailyTasksUiState

@Composable
fun DailyTasksScreen(
    uiState: DailyTasksUiState,
    onSyncConsent: (Activity) -> Unit,
    onOpenPrivacyOptions: (Activity) -> Unit,
    onSubmitQuizAnswer: (String, String) -> Unit,
    onNextQuestion: () -> Unit,
    onRetryLoadQuiz: () -> Unit,
    onWatchAdTier: (Activity, String) -> Unit,
    onClaimBonusTask: (String) -> Unit,
) {
    val activity = LocalContext.current as? Activity

    LaunchedEffect(activity) {
        if (activity != null) {
            onSyncConsent(activity)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            IndxffCard(accentBorder = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("Daily Tasks", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("IST Date: ${uiState.dateKey}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    VirtualPointsPill(label = "Today", points = uiState.progress.pointsToday)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Ads Watched: ${uiState.progress.adsToday} / ${uiState.adTiers.maxAdsPerUserPerDay}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        text = if (uiState.progress.quizDone) "Quiz Unlocked" else "Complete Quiz First",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (uiState.progress.quizDone) IndxffColors.SuccessGreen else IndxffColors.MetallicGold,
                        fontWeight = FontWeight.Bold,
                    )
                }

                if (uiState.adAvailability.privacyOptionsRequired && activity != null) {
                    OutlinedButton(onClick = { onOpenPrivacyOptions(activity) }) {
                        Text("Ad Privacy Options")
                    }
                }

                uiState.error?.let { Text(it, color = IndxffColors.DangerRed, style = MaterialTheme.typography.bodySmall) }
                uiState.message?.let { Text(it, color = IndxffColors.SuccessGreen, style = MaterialTheme.typography.bodySmall) }
                uiState.adAvailability.lastAdError?.let {
                    Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        item {
            DailyQuizSection(
                uiState = uiState,
                onSubmitAnswer = onSubmitQuizAnswer,
                onNextQuestion = onNextQuestion,
                onRetryLoadQuiz = onRetryLoadQuiz,
            )
        }

        item {
            Text("Watch & Earn Virtual Points", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }

        if (uiState.adTiers.adCardsUnlocked >= 1 && uiState.adTiers.high.enabled) {
            item {
                AdTierCard(
                    tier = uiState.adTiers.high,
                    tierLabel = "Rewarded Video",
                    watchedToday = uiState.progress.highAdsToday,
                    cooldownSec = uiState.highCooldownSec,
                    quizDone = uiState.progress.quizDone,
                    adReady = uiState.adAvailability.highAdReady,
                    busy = uiState.busy || uiState.pendingSsvVerification,
                    onWatch = { if (activity != null) onWatchAdTier(activity, "high") },
                )
            }
        }

        if (uiState.adTiers.adCardsUnlocked >= 2 && uiState.adTiers.low.enabled) {
            item {
                AdTierCard(
                    tier = uiState.adTiers.low,
                    tierLabel = "Rewarded Interstitial",
                    watchedToday = uiState.progress.lowAdsToday,
                    cooldownSec = uiState.lowCooldownSec,
                    quizDone = uiState.progress.quizDone,
                    adReady = uiState.adAvailability.lowAdReady,
                    busy = uiState.busy || uiState.pendingSsvVerification,
                    onWatch = { if (activity != null) onWatchAdTier(activity, "low") },
                )
            }
        }

        val bonusList = uiState.adTiers.bonusTasks.values.filter { it.enabled }.toList()
        if (bonusList.isNotEmpty()) {
            item {
                Text("Daily Bonus Milestones", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            items(bonusList, key = { it.id }) { task ->
                val req = task.adsRequired.coerceAtLeast(1)
                val ratio = (uiState.progress.adsToday.toFloat() / req.toFloat()).coerceIn(0f, 1f)
                IndxffCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(task.title.ifBlank { "Watch $req Ads" }, fontWeight = FontWeight.Bold)
                        Text("+${task.bonusPoints.toLong()} pts", color = IndxffColors.MetallicGold, fontWeight = FontWeight.Bold)
                    }
                    LinearProgressIndicator(progress = { ratio }, modifier = Modifier.fillMaxWidth())
                    Button(
                        enabled = !uiState.busy && uiState.progress.adsToday >= req,
                        onClick = { onClaimBonusTask(task.id) },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Claim Bonus (${uiState.progress.adsToday}/$req)") }
                }
            }
        }

        if (uiState.adRewards.isNotEmpty()) {
            item {
                Text("Today's Verified Ad Rewards", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            items(uiState.adRewards, key = { it.id }) { log ->
                IndxffCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Verified, contentDescription = null, tint = IndxffColors.SuccessGreen)
                            Text("${log.tier.uppercase()} Ad Reward", fontWeight = FontWeight.Bold)
                        }
                        Text("+${log.points.toLong()} pts", color = IndxffColors.MetallicGold, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdTierCard(
    tier: AdTier,
    tierLabel: String,
    watchedToday: Int,
    cooldownSec: Int,
    quizDone: Boolean,
    adReady: Boolean,
    busy: Boolean,
    onWatch: () -> Unit,
) {
    val limitReached = tier.dailyLimit > 0 && watchedToday >= tier.dailyLimit
    val unlocked = quizDone && !limitReached && cooldownSec == 0 && !busy
    IndxffCard(accentBorder = unlocked && adReady) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(tier.title.ifBlank { tierLabel }, fontWeight = FontWeight.Bold)
                Text(tier.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    text = "$watchedToday / ${if (tier.dailyLimit > 0) tier.dailyLimit else "∞"} today • +${tier.rewardPerAd.toLong()} pts",
                    style = MaterialTheme.typography.labelSmall,
                    color = IndxffColors.MetallicGold,
                )
            }
            Button(enabled = unlocked, onClick = onWatch) {
                Icon(
                    imageVector = if (quizDone) Icons.Filled.PlayCircle else Icons.Filled.Lock,
                    contentDescription = null,
                )
                Text(
                    text = when {
                        !quizDone -> " Locked"
                        limitReached -> " Done"
                        cooldownSec > 0 -> " ${cooldownSec}s"
                        !adReady -> " Loading"
                        else -> " Watch"
                    },
                )
            }
        }
    }
}
