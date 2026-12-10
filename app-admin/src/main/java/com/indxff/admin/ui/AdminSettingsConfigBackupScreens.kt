package com.indxff.admin.ui

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.indxff.admin.vm.AdminCommunityUiState
import com.indxff.admin.vm.AdminDailyConfigUiState
import com.indxff.core.model.AppSettings
import com.indxff.core.model.AutoReplyConfig
import com.indxff.core.model.MaintenanceConfig
import com.indxff.core.model.RemoteAppConfig
import com.indxff.core.ui.components.IndxffCard
import com.indxff.core.ui.theme.IndxffColors

@Composable
fun AdminSettingsScreen(
    uiState: AdminCommunityUiState,
    onSaveSettings: (AppSettings) -> Unit,
    onOpenAdMobSettings: () -> Unit,
) {
    val s = uiState.settings
    var maintOn by rememberSaveable(s) { mutableStateOf(s.maintenance.on) }
    var maintMsg by rememberSaveable(s) { mutableStateOf(s.maintenance.message) }
    var version by rememberSaveable(s) { mutableStateOf(s.appVersion) }
    var updateNotice by rememberSaveable(s) { mutableStateOf(s.updateNotice) }
    var updateLink by rememberSaveable(s) { mutableStateOf(s.updateLink) }
    var whatsapp by rememberSaveable(s) { mutableStateOf(s.whatsappNumber) }
    var supportLink by rememberSaveable(s) { mutableStateOf(s.supportLink) }
    var refTarget by rememberSaveable(s) { mutableStateOf(s.referralTarget.toString()) }
    var refReward by rememberSaveable(s) { mutableStateOf(s.referralReward.toString()) }
    var autoReplyOn by rememberSaveable(s) { mutableStateOf(s.autoReply.enabled) }
    var autoReplyMsg by rememberSaveable(s) { mutableStateOf(s.autoReply.message) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            IndxffCard(accentBorder = true) {
                Text("AdMob Settings", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "Manage ADMOB_APP_ID (pending build config) and live Rewarded / Rewarded Interstitial Ad Unit IDs via Remote Config.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(onClick = onOpenAdMobSettings, modifier = Modifier.fillMaxWidth()) {
                    Text("Open AdMob Settings")
                }
            }
        }
        item {
            IndxffCard(accentBorder = true) {
                Text("Maintenance & Update Gate", fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Maintenance Mode")
                    Switch(checked = maintOn, onCheckedChange = { maintOn = it })
                }
                OutlinedTextField(value = maintMsg, onValueChange = { maintMsg = it }, label = { Text("Maintenance Message") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = version, onValueChange = { version = it }, label = { Text("Required App Version") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = updateNotice, onValueChange = { updateNotice = it }, label = { Text("Update Notice") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = updateLink, onValueChange = { updateLink = it }, label = { Text("Update APK/Store Link") }, modifier = Modifier.fillMaxWidth())
            }
        }
        item {
            IndxffCard {
                Text("Support, Referral & Auto-Reply", fontWeight = FontWeight.Bold)
                OutlinedTextField(value = whatsapp, onValueChange = { whatsapp = it }, label = { Text("WhatsApp Support") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = supportLink, onValueChange = { supportLink = it }, label = { Text("Support Link") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = refTarget, onValueChange = { refTarget = it }, label = { Text("Ref Target") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = refReward, onValueChange = { refReward = it }, label = { Text("Ref Reward Pts") }, modifier = Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Chat Auto-Reply")
                    Switch(checked = autoReplyOn, onCheckedChange = { autoReplyOn = it })
                }
                OutlinedTextField(value = autoReplyMsg, onValueChange = { autoReplyMsg = it }, label = { Text("Auto-Reply Message") }, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        onSaveSettings(
                            s.copy(
                                maintenance = MaintenanceConfig(maintOn, maintMsg),
                                appVersion = version.trim(),
                                updateNotice = updateNotice.trim(),
                                updateLink = updateLink.trim(),
                                whatsappNumber = whatsapp.trim(),
                                supportLink = supportLink.trim(),
                                referralTarget = refTarget.toIntOrNull() ?: 5,
                                referralReward = refReward.toDoubleOrNull() ?: 20.0,
                                autoReply = AutoReplyConfig(autoReplyOn, autoReplyMsg),
                            ),
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Save App Settings") }
                uiState.message?.let { Text(it, color = IndxffColors.SuccessGreen, style = MaterialTheme.typography.bodySmall) }
            }
        }
    }
}

@Composable
fun AdminRemoteConfigScreen(
    uiState: AdminDailyConfigUiState,
    onPublish: (RemoteAppConfig, String) -> Unit,
    onRollback: (String) -> Unit,
) {
    val rc = uiState.remoteConfig
    var features by remember(rc) { mutableStateOf(rc.features) }
    var sectionCsv by rememberSaveable(rc) { mutableStateOf(rc.homeSectionOrder.joinToString(",")) }
    var announcementsText by rememberSaveable(rc) { mutableStateOf(rc.announcements.joinToString("\n")) }
    var note by rememberSaveable { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            IndxffCard(accentBorder = true) {
                Text("Remote Config & Feature Flags (v${rc.version})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                FlagSwitch("Gift Cards", features.giftCardEnabled) { features = features.copy(giftCardEnabled = it) }
                FlagSwitch("Private Chat", features.chatEnabled) { features = features.copy(chatEnabled = it) }
                FlagSwitch("Groups & Channels", features.groupsEnabled) { features = features.copy(groupsEnabled = it) }
                FlagSwitch("Daily Tasks & Quiz", features.dailyTasksEnabled) { features = features.copy(dailyTasksEnabled = it) }
                FlagSwitch("Theme Store", features.themeStoreEnabled) { features = features.copy(themeStoreEnabled = it) }
                FlagSwitch("Font Store", features.fontStoreEnabled) { features = features.copy(fontStoreEnabled = it) }
                FlagSwitch("Group Store", features.groupStoreEnabled) { features = features.copy(groupStoreEnabled = it) }
                FlagSwitch("Offers", features.offersEnabled) { features = features.copy(offersEnabled = it) }
                FlagSwitch("Promotions", features.promotionsEnabled) { features = features.copy(promotionsEnabled = it) }
                FlagSwitch("Refer & Earn", features.referralEnabled) { features = features.copy(referralEnabled = it) }
                OutlinedTextField(value = sectionCsv, onValueChange = { sectionCsv = it }, label = { Text("Home Section Order (csv)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = announcementsText, onValueChange = { announcementsText = it }, label = { Text("Announcements (1/line)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Release Note") }, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        onPublish(
                            rc.copy(
                                features = features,
                                homeSectionOrder = sectionCsv.split(",").map { it.trim() }.filter { it.isNotBlank() },
                                announcements = announcementsText.lines().map { it.trim() }.filter { it.isNotBlank() },
                            ),
                            note,
                        )
                        note = ""
                    },
                    enabled = !uiState.busy,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Publish Validated Config") }
                uiState.message?.let { Text(it, color = IndxffColors.SuccessGreen, style = MaterialTheme.typography.bodySmall) }
                uiState.error?.let { Text(it, color = IndxffColors.DangerRed, style = MaterialTheme.typography.bodySmall) }
            }
        }
        item { Text("Version History (Max 20 Rollbacks)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
        items(uiState.configHistory, key = { it.versionId }) { v ->
            IndxffCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("v${v.config.version} • ${v.note.ifBlank { v.versionId }}", fontWeight = FontWeight.Bold)
                    OutlinedButton(onClick = { onRollback(v.versionId) }) { Text("Rollback") }
                }
            }
        }
    }
}

@Composable
private fun FlagSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
fun AdminBackupScreen(
    uiState: AdminCommunityUiState,
    onExportBackup: () -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            IndxffCard(accentBorder = true) {
                Text("RTDB JSON Export & Backup", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Button(onClick = onExportBackup, enabled = !uiState.busy, modifier = Modifier.fillMaxWidth()) {
                    Text(if (uiState.busy) "Exporting..." else "Export Database Snapshot")
                }
                if (uiState.backupJsonPreview.isNotBlank()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { clipboard.setText(AnnotatedString(uiState.backupJsonPreview)) }) { Text("Copy JSON") }
                        OutlinedButton(onClick = {
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "application/json"
                                putExtra(Intent.EXTRA_TEXT, uiState.backupJsonPreview.take(80_000))
                            }
                            context.startActivity(Intent.createChooser(send, "Share RTDB Backup"))
                        }) { Text("Share") }
                    }
                    Text(uiState.backupJsonPreview.take(4000), style = MaterialTheme.typography.bodySmall)
                }
                uiState.error?.let { Text(it, color = IndxffColors.DangerRed, style = MaterialTheme.typography.bodySmall) }
            }
        }
    }
}
