package com.indxff.admin.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.indxff.admin.vm.AdminDailyConfigUiState
import com.indxff.core.model.RemoteConfigVersion
import com.indxff.core.ui.components.IndxffCard
import com.indxff.core.ui.theme.IndxffColors
import com.indxff.core.util.ValidationUtils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AdminAdMobSettingsScreen(
    uiState: AdminDailyConfigUiState,
    onPublishAdMob: (appId: String, highUnitId: String, lowUnitId: String, note: String) -> Unit,
    onRollback: (versionId: String) -> Unit,
    onClearNotices: () -> Unit,
) {
    val saved = uiState.adMobSettings
    var appId by rememberSaveable(saved.appId, saved.updatedAt) { mutableStateOf(saved.appId) }
    var highUnitId by rememberSaveable(saved.rewardedHighId, saved.updatedAt) { mutableStateOf(saved.rewardedHighId) }
    var lowUnitId by rememberSaveable(saved.rewardedInterstitialLowId, saved.updatedAt) { mutableStateOf(saved.rewardedInterstitialLowId) }
    var note by rememberSaveable { mutableStateOf("") }
    var localError by rememberSaveable { mutableStateOf<String?>(null) }
    var showPublishConfirm by rememberSaveable { mutableStateOf(false) }
    var pendingRollback by rememberSaveable { mutableStateOf<String?>(null) }

    val admobHistory = uiState.configHistory.filter { it.config.admob.appId.isNotBlank() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            IndxffCard(accentBorder = true) {
                Text("AdMob Settings", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    "Manage production AdMob IDs from Firebase Remote Config without editing code. Google sample test IDs (3940256099942544) are blocked here; debug builds stay isolated on sample test IDs.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (saved.updatedAt > 0L) {
                    Text(
                        "Last updated by ${saved.updatedByName.ifBlank { saved.updatedBy }} • ${formatTimestamp(saved.updatedAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = IndxffColors.MetallicGold,
                    )
                } else {
                    Text(
                        "No production AdMob settings published in Firebase yet.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        item {
            IndxffCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Build, contentDescription = null, tint = IndxffColors.MetallicGold)
                    Column {
                        Text("ADMOB_APP_ID • Requires a new APK build", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Android reads com.google.android.gms.ads.APPLICATION_ID from AndroidManifest.xml at startup. Publishing ADMOB_APP_ID saves it as a pending build config for your next APK/AAB release—it cannot alter an already-installed APK.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.CloudDone, contentDescription = null, tint = IndxffColors.SuccessGreen)
                    Column {
                        Text("Ad Unit IDs • Live via Remote Config", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "ADMOB_REWARDED_HIGH_ID and ADMOB_REWARDED_INTERSTITIAL_LOW_ID update dynamically in the release User App for future ad requests.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        item {
            IndxffCard(accentBorder = true) {
                Text("Production AdMob Configuration", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = appId,
                    onValueChange = { appId = it; localError = null; onClearNotices() },
                    label = { Text("AdMob App ID (ADMOB_APP_ID) — Requires a new APK build") },
                    placeholder = { Text("ca-app-pub-XXXXXXXXXXXXXXXX~YYYYYYYYYY") },
                    supportingText = { Text("Pending build config only • Format: ~10 digits") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = highUnitId,
                    onValueChange = { highUnitId = it; localError = null; onClearNotices() },
                    label = { Text("Rewarded Ad Unit ID (High Reward) • ADMOB_REWARDED_HIGH_ID") },
                    placeholder = { Text("ca-app-pub-XXXXXXXXXXXXXXXX/ZZZZZZZZZZ") },
                    supportingText = { Text("Dynamic via Remote Config • Format: /10 digits") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = lowUnitId,
                    onValueChange = { lowUnitId = it; localError = null; onClearNotices() },
                    label = { Text("Rewarded Interstitial Ad Unit ID (Low Reward) • ADMOB_REWARDED_INTERSTITIAL_LOW_ID") },
                    placeholder = { Text("ca-app-pub-XXXXXXXXXXXXXXXX/WWWWWWWWWW") },
                    supportingText = { Text("Dynamic via Remote Config • Must differ from High Reward ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Change Note (for audit & rollback history)") },
                    placeholder = { Text("e.g. Updated production rewarded ad units") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                val displayError = localError ?: uiState.error
                if (!displayError.isNullOrBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = IndxffColors.DangerRed)
                        Text(displayError, color = IndxffColors.DangerRed, style = MaterialTheme.typography.bodySmall)
                    }
                }
                uiState.message?.let {
                    Text(it, color = IndxffColors.SuccessGreen, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            appId = saved.appId
                            highUnitId = saved.rewardedHighId
                            lowUnitId = saved.rewardedInterstitialLowId
                            localError = null
                            onClearNotices()
                        },
                        enabled = !uiState.busy,
                        modifier = Modifier.weight(1f),
                    ) { Text("Reload Saved") }
                    Button(
                        onClick = {
                            val err = ValidationUtils.validateAdMobSettings(appId, highUnitId, lowUnitId)
                            if (err != null) {
                                localError = err
                            } else {
                                localError = null
                                showPublishConfirm = true
                            }
                        },
                        enabled = !uiState.busy,
                        modifier = Modifier.weight(1.4f),
                    ) { Text(if (uiState.busy) "Updating..." else "Save & Update") }
                }
            }
        }

        item {
            Text("AdMob Change History & Safe Rollback", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        if (admobHistory.isEmpty()) {
            item {
                IndxffCard {
                    Text("No AdMob configuration snapshots recorded yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            items(admobHistory, key = { it.versionId }) { ver ->
                AdMobHistoryRow(
                    version = ver,
                    busy = uiState.busy,
                    onRequestRollback = { pendingRollback = ver.versionId },
                )
            }
        }
    }

    if (showPublishConfirm) {
        AlertDialog(
            onDismissRequest = { showPublishConfirm = false },
            title = { Text("Publish AdMob Settings?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Verify these production IDs before publishing:")
                    Text("ADMOB_APP_ID (Requires a new APK build):\n${appId.trim()}", style = MaterialTheme.typography.bodySmall)
                    Text("ADMOB_REWARDED_HIGH_ID:\n${highUnitId.trim()}", style = MaterialTheme.typography.bodySmall)
                    Text("ADMOB_REWARDED_INTERSTITIAL_LOW_ID:\n${lowUnitId.trim()}", style = MaterialTheme.typography.bodySmall)
                    Text(
                        "Rewarded & Rewarded Interstitial unit IDs take effect immediately via Remote Config. ADMOB_APP_ID is saved as a pending build config only.",
                        style = MaterialTheme.typography.labelSmall,
                        color = IndxffColors.MetallicGold,
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    showPublishConfirm = false
                    onPublishAdMob(appId, highUnitId, lowUnitId, note)
                    note = ""
                }) { Text("Confirm Update") }
            },
            dismissButton = {
                TextButton(onClick = { showPublishConfirm = false }) { Text("Cancel") }
            },
        )
    }

    pendingRollback?.let { versionId ->
        AlertDialog(
            onDismissRequest = { pendingRollback = null },
            title = { Text("Rollback AdMob Config?") },
            text = { Text("Restore the AdMob IDs and Remote Config from snapshot $versionId? Rewarded unit IDs will update immediately for users.") },
            confirmButton = {
                Button(onClick = {
                    pendingRollback = null
                    onRollback(versionId)
                }) { Text("Confirm Rollback") }
            },
            dismissButton = {
                TextButton(onClick = { pendingRollback = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun AdMobHistoryRow(
    version: RemoteConfigVersion,
    busy: Boolean,
    onRequestRollback: () -> Unit,
) {
    IndxffCard {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("v${version.config.version} • ${version.note.ifBlank { "AdMob Update" }}", fontWeight = FontWeight.Bold)
                Text(
                    "By ${version.publishedByName.ifBlank { version.publishedBy }} • ${formatTimestamp(version.publishedAt)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text("App ID: ${version.config.admob.appId}", style = MaterialTheme.typography.labelSmall)
                Text("High: ${version.config.admob.rewardedHighId}", style = MaterialTheme.typography.labelSmall)
                Text("Low: ${version.config.admob.rewardedInterstitialLowId}", style = MaterialTheme.typography.labelSmall)
            }
            OutlinedButton(onClick = onRequestRollback, enabled = !busy) { Text("Rollback") }
        }
    }
}

private fun formatTimestamp(ts: Long): String {
    if (ts <= 0L) return "Unknown time"
    return SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(ts))
}
