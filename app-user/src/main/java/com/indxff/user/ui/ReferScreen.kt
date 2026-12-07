package com.indxff.user.ui

import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.indxff.core.data.Repos
import com.indxff.core.data.WalletResult
import com.indxff.core.ui.theme.IndColors
import com.indxff.user.MainViewModel
import kotlinx.coroutines.launch

@Composable
fun ReferScreen(vm: MainViewModel) {
    val profile by vm.profile.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    val clip = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var msg by remember { mutableStateOf<String?>(null) }
    var ok by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { vm.ensureReferralCode() }

    val p = profile
    val target = settings.referralTarget
    val reward = settings.referralReward
    val total = p?.referCount ?: 0
    val consumed = when {
        p == null -> 0
        p.referConsumed >= 0 -> p.referConsumed
        p.rewardClaimed -> minOf(total, 5)
        else -> 0
    }
    val progress = maxOf(0, total - consumed)
    val code = p?.referralCode ?: ""
    val rewardText = if (reward % 1.0 == 0.0) reward.toLong().toString() else reward.toString()

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionTitle("Refer & Earn")
        IndCard(Modifier.fillMaxWidth()) {
            Text("Invite $target friends and get ₹$rewardText FREE balance to join matches!", fontWeight = FontWeight.ExtraBold)
        }
        IndCard(Modifier.fillMaxWidth()) {
            Text("Your referral code", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(code.ifEmpty { "..." }, Modifier.fillMaxWidth().padding(vertical = 8.dp), textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { clip.setText(AnnotatedString(code)); msg = "Referral code copied: $code"; ok = true },
                    enabled = code.isNotEmpty(), modifier = Modifier.weight(1f)) { Text("Copy") }
                OutlinedButton(onClick = {
                    val i = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, "🎮 Join INDxFF and win real prizes!\nUse my referral code: $code")
                    }
                    ctx.startActivity(Intent.createChooser(i, "Share"))
                }, enabled = code.isNotEmpty(), modifier = Modifier.weight(1f)) { Text("Share") }
            }
        }
        IndCard(Modifier.fillMaxWidth()) {
            Text("Referred Friends: $progress / $target", fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(progress = { (progress.toFloat() / target).coerceIn(0f, 1f) }, Modifier.fillMaxWidth().height(8.dp))
            Spacer(Modifier.height(12.dp))
            PrimaryButton("Claim ₹$rewardText Free Balance", enabled = progress >= target, busy = busy) {
                busy = true; msg = null
                scope.launch {
                    when (val r = Repos.rewards.claimReferral(target, reward)) {
                        is WalletResult.Ok -> { ok = true; msg = "Congratulations! ₹$rewardText has been added to your Main Balance." }
                        is WalletResult.Error -> { ok = false; msg = r.message }
                    }
                    busy = false
                }
            }
        }
        msg?.let { Text(it, color = if (ok) IndColors.Success else MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold) }
        IndCard(Modifier.fillMaxWidth()) {
            Text("How it works", fontWeight = FontWeight.ExtraBold)
            Text("•  Share your referral code with friends.", style = MaterialTheme.typography.bodyMedium)
            Text("•  Your friend enters it when registering and verifies their email.", style = MaterialTheme.typography.bodyMedium)
            Text("•  Get $target verified friends and claim ₹$rewardText.", style = MaterialTheme.typography.bodyMedium)
        }
    }
}
