package com.indxff.user.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.indxff.core.model.AppSettings
import com.indxff.user.MainViewModel

@Composable
private fun StatusScreen(title: String, body: String, content: @Composable ColumnScope.() -> Unit = {}) {
    Column(
        Modifier.fillMaxSize().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
    ) {
        LogoHeader()
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Text(body, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
        content()
    }
}

@Composable
fun MaintenanceScreen(message: String) = StatusScreen(
    "Under maintenance",
    message.ifEmpty { "The app is under maintenance. Please come back in 15–20 minutes." },
)

@Composable
fun UpdateRequiredScreen(s: AppSettings, current: String) {
    val uri = LocalUriHandler.current
    StatusScreen(
        "Update available  v$current → v${s.appVersion}",
        s.updateNotice.ifEmpty { "A new version is ready. Please update to continue." },
    ) {
        PrimaryButton("Download update", enabled = s.updateLink.isNotEmpty()) { runCatching { uri.openUri(s.updateLink) } }
    }
}

@Composable
fun BannedScreen(vm: MainViewModel, reason: String, duration: String) = StatusScreen(
    "Account suspended",
    (if (reason.isNotEmpty()) "Reason: $reason\n" else "") + (if (duration.isNotEmpty()) "Duration: $duration\n" else "") +
        "Contact support if you think this is a mistake.",
) { OutlinedButton(onClick = { vm.signOut() }) { Text("Sign out") } }
