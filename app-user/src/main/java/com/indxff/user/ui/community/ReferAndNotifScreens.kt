package com.indxff.user.ui.community

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.indxff.core.model.AppSettings
import com.indxff.core.model.UserProfile
import com.indxff.core.ui.components.IndxffCard
import com.indxff.core.ui.components.IndxffGradientButton
import com.indxff.core.ui.theme.IndxffColors
import com.indxff.user.vm.CommunityAndStoreUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ReferEarnScreen(
    profile: UserProfile?,
    settings: AppSettings,
    uiState: CommunityAndStoreUiState,
    onClaimBonus: () -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var copiedBanner by remember { mutableStateOf(false) }

    val code = profile?.referralCode?.ifBlank { profile.uid.take(8).uppercase() } ?: "INDXFF"
    val target = settings.referralTarget.coerceAtLeast(1)
    val count = profile?.referCount ?: 0
    val progress = (count.toFloat() / target.toFloat()).coerceIn(0f, 1f)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            IndxffCard(accentBorder = true) {
                Text("Refer & Earn Virtual Points", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    text = "Invite $target friends using your referral code to unlock ${settings.referralReward.toLong()} non-redeemable bonus virtual points.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(code, style = MaterialTheme.typography.headlineSmall, color = IndxffColors.MetallicGold, fontWeight = FontWeight.Bold)
                    Row {
                        IconButton(onClick = {
                            clipboard.setText(AnnotatedString(code))
                            copiedBanner = true
                        }) { Icon(Icons.Filled.ContentCopy, contentDescription = "Copy Code") }
                        IconButton(onClick = {
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, "Join me on INDxFF Esports Arena! Use referral code: $code")
                            }
                            runCatching { context.startActivity(Intent.createChooser(send, "Share Referral Code")) }
                        }) { Icon(Icons.Filled.Share, contentDescription = "Share Code") }
                    }
                }
                if (copiedBanner) {
                    Text("Code copied to clipboard.", color = IndxffColors.SuccessGreen, style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        item {
            IndxffCard {
                Text("Milestone Progress: $count / $target", fontWeight = FontWeight.Bold)
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                uiState.error?.let { Text(it, color = IndxffColors.DangerRed, style = MaterialTheme.typography.bodySmall) }
                uiState.message?.let { Text(it, color = IndxffColors.SuccessGreen, style = MaterialTheme.typography.bodySmall) }
                IndxffGradientButton(
                    text = if (uiState.busy) "Checking..." else "Claim Referral Bonus",
                    enabled = !uiState.busy && count >= target,
                    onClick = onClaimBonus,
                )
            }
        }
    }
}

@Composable
fun NotificationsScreen(uiState: CommunityAndStoreUiState) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (uiState.notifications.isEmpty()) {
            item {
                IndxffCard {
                    Text("No notifications yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        items(uiState.notifications, key = { "${it.personal}_${it.id}" }) { note ->
            val formatted = remember(note.ts, note.date) {
                if (note.ts > 0L) SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()).format(Date(note.ts))
                else note.date
            }
            IndxffCard(accentBorder = note.personal) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Notifications,
                        contentDescription = null,
                        tint = if (note.personal) IndxffColors.MetallicGold else IndxffColors.ElectricBlue,
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(note.title.ifBlank { "Announcement" }, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Text(formatted, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(note.body, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
