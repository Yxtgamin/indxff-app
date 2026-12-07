package com.indxff.admin.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.indxff.admin.AdminRepo
import com.indxff.core.data.Repos
import com.indxff.core.model.AdMobConfig
import com.indxff.core.ui.theme.IndColors
import kotlinx.coroutines.launch

/** Admin enters the AdMob ids here. The player app reads them live; no new APK is needed for ad unit ids. */
@Composable
fun AdMobScreen() {
    val cfg by remember { Repos.daily.admob() }.collectAsStateWithLifecycle(AdMobConfig())
    var test by remember(cfg) { mutableStateOf(cfg.testMode) }
    var appId by remember(cfg) { mutableStateOf(cfg.appId) }
    val rewarded = remember(cfg) { mutableStateListOf<String>().apply { addAll(cfg.rewardedIds.ifEmpty { listOf("") }) } }
    val inter = remember(cfg) { mutableStateListOf<String>().apply { addAll(cfg.interstitialIds.ifEmpty { listOf("") }) } }
    var msg by remember { mutableStateOf<String?>(null) }
    var ok by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val error = AdminRepo.validateAdMob(appId, rewarded, inter, test)

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        IndCard(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Test mode", fontWeight = FontWeight.ExtraBold)
                    Text(if (test) "ON: players see Google TEST ads. Safe. No real money."
                    else "OFF: players see REAL ads with your ids below.", color = if (test) IndColors.Success else IndColors.Danger)
                }
                Switch(test, { test = it })
            }
            Text("Never tap your own real ads while testing. AdMob can close your account. Keep Test mode ON until everything works.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        IndCard(Modifier.fillMaxWidth()) {
            Text("AdMob App ID", fontWeight = FontWeight.ExtraBold)
            OutlinedTextField(appId, { appId = it }, singleLine = true, modifier = Modifier.fillMaxWidth(), placeholder = { Text("ca-app-pub-1234567890123456~1234567890") })
            Text("Saved for reference. The App ID must also be inside the APK: set ADMOB_APP_ID when you build (local.properties, or the GitHub variable ADMOB_APP_ID), then build the app again.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        IdList("Rewarded ad unit ids (Big reward)", "Tried from top to bottom. If one has no ad, the next one is used.", rewarded)
        IdList("Rewarded Interstitial ad unit ids (Small reward)", "Tried from top to bottom.", inter)
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        msg?.let { Text(it, color = if (ok) IndColors.Success else MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold) }
        PrimaryButton("Save", enabled = error == null) {
            scope.launch {
                val r = AdminRepo.saveAdMob(AdMobConfig(appId, rewarded.toList(), inter.toList(), test))
                ok = r.isSuccess; msg = r.fold({ "Saved. Players get the new ids within seconds." }, { it.message })
            }
        }
        IndCard(Modifier.fillMaxWidth()) {
            Text("How to get the ids", fontWeight = FontWeight.ExtraBold)
            Text("1. admob.google.com > Apps > Add app (Android), name it INDxFF.\n2. Copy the App ID.\n3. In the app open Ad units > Add ad unit > Rewarded. Copy its id.\n4. Add another ad unit > Rewarded Interstitial. Copy its id.\n5. Paste them here, turn Test mode OFF, Save.",
                style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun IdList(title: String, hint: String, list: androidx.compose.runtime.snapshots.SnapshotStateList<String>) {
    IndCard(Modifier.fillMaxWidth()) {
        Text(title, fontWeight = FontWeight.ExtraBold)
        Text(hint, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        list.forEachIndexed { i, v ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(v, { list[i] = it }, singleLine = true, modifier = Modifier.weight(1f), placeholder = { Text("ca-app-pub-1234567890123456/1234567890") })
                if (list.size > 1) TextButton(onClick = { list.removeAt(i) }) { Text("✕") }
            }
        }
        TextButton(onClick = { list.add("") }) { Text("+ Add another id") }
    }
}
