package com.indxff.user.ui.profile

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.indxff.core.model.AppSettings
import com.indxff.core.model.HomeRule
import com.indxff.core.ui.components.IndxffCard
import com.indxff.core.ui.theme.IndxffColors
import com.indxff.user.vm.CommunityAndStoreUiState

@Composable
fun SettingsScreen(
    darkTheme: Boolean,
    languageCode: String,
    privacyOptionsRequired: Boolean = false,
    onToggleDarkTheme: () -> Unit,
    onOpenLanguageSelector: () -> Unit,
    onOpenPrivacyOptions: () -> Unit = {},
    onRequestDeleteAccount: (String) -> Unit,
) {
    val context = LocalContext.current
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            IndxffCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("Dark Theme", fontWeight = FontWeight.Bold)
                        Text("Switch between Dark Navy & Light surfaces", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(checked = darkTheme, onCheckedChange = { onToggleDarkTheme() })
                }
            }
        }
        item {
            IndxffCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("App Language", fontWeight = FontWeight.Bold)
                        Text("Current code: $languageCode", style = MaterialTheme.typography.bodySmall)
                    }
                    OutlinedButton(onClick = onOpenLanguageSelector) { Text("Change") }
                }
            }
        }
        item {
            IndxffCard {
                if (privacyOptionsRequired) {
                    OutlinedButton(
                        onClick = onOpenPrivacyOptions,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Ad Privacy Options (Consent)") }
                }

                OutlinedButton(
                    onClick = {
                        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                        }
                        runCatching { context.startActivity(intent) }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("System Notification Settings") }

                OutlinedButton(
                    onClick = {
                        val share = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "Join INDxFF Esports Arena tournaments on Android!")
                        }
                        runCatching { context.startActivity(Intent.createChooser(share, "Share INDxFF")) }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Share INDxFF App") }

                OutlinedButton(
                    onClick = { showDeleteDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Request Account Deletion", color = IndxffColors.DangerRed) }
            }
        }
    }

    if (showDeleteDialog) {
        var reason by rememberSaveable { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Account Request") },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Reason (Optional)") },
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(onClick = {
                    onRequestDeleteAccount(reason)
                    showDeleteDialog = false
                }) { Text("Submit") }
            },
            dismissButton = { TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") } },
        )
    }
}

@Composable
fun ContactSupportScreen(settings: AppSettings) {
    val context = LocalContext.current

    fun openUrl(url: String) {
        if (url.startsWith("http://") || url.startsWith("https://")) {
            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            IndxffCard(accentBorder = true) {
                Text("Support & Help", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (settings.whatsappNumber.isNotBlank()) {
                    Button(
                        onClick = { openUrl("https://wa.me/${settings.whatsappNumber.filter(Char::isDigit)}") },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("WhatsApp Support") }
                }
                if (settings.supportLink.isNotBlank()) {
                    OutlinedButton(onClick = { openUrl(settings.supportLink) }, modifier = Modifier.fillMaxWidth()) {
                        Text("Help Desk")
                    }
                }
                if (settings.howToJoinLink.isNotBlank()) {
                    OutlinedButton(onClick = { openUrl(settings.howToJoinLink) }, modifier = Modifier.fillMaxWidth()) {
                        Text("How To Join Matches")
                    }
                }
            }
        }
        items(settings.contacts, key = { it.id.ifBlank { it.label } }) { contact ->
            IndxffCard {
                Text(contact.label, fontWeight = FontWeight.Bold)
                Text(contact.value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun RulesPagesScreen(settings: AppSettings, homeRules: List<HomeRule>) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(homeRules, key = { it.id }) { rule ->
            IndxffCard {
                Text(rule.title.ifBlank { "Rule" }, fontWeight = FontWeight.Bold)
                Text(rule.body, style = MaterialTheme.typography.bodySmall)
            }
        }
        items(settings.pageRules.entries.toList(), key = { it.key }) { (page, content) ->
            IndxffCard {
                Text(page.replace("_", " ").replaceFirstChar { it.uppercase() }, fontWeight = FontWeight.Bold)
                Text(content, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
fun ModeratorToolsScreen(uiState: CommunityAndStoreUiState) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { Text("Chat & Community Reports (${uiState.modReports.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
        items(uiState.modReports, key = { it.id }) { rep ->
            IndxffCard {
                Text("Target: ${rep.targetUid.take(10)} • ${rep.status}", fontWeight = FontWeight.Bold)
                Text(rep.reason, style = MaterialTheme.typography.bodySmall)
            }
        }
        item { Text("Match Proofs Queue (${uiState.modMatchProofs.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
        items(uiState.modMatchProofs, key = { it.id }) { proof ->
            IndxffCard {
                Text("Match: ${proof.matchId.take(10)} • ${proof.status}", fontWeight = FontWeight.Bold)
                Text("Player: ${proof.uid.take(10)}", style = MaterialTheme.typography.bodySmall)
                if (proof.note.isNotBlank()) Text(proof.note, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
