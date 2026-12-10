package com.indxff.user.ui.auth

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.indxff.core.model.BanInfo
import com.indxff.core.ui.components.BrandLogoPlaceholder
import com.indxff.core.ui.components.IndxffCard
import com.indxff.core.ui.components.IndxffGradientButton
import com.indxff.core.ui.theme.IndxffColors
import java.text.DateFormat
import java.util.Date

@Composable
fun MaintenanceGateScreen(message: String) {
    GateContainer(
        title = "Under Maintenance",
        body = message.ifBlank { "The app is currently under maintenance. Please come back shortly." },
        accentColor = IndxffColors.MetallicGold,
    )
}

@Composable
fun ForcedUpdateGateScreen(
    remoteVersion: String,
    notice: String,
    downloadUrl: String,
) {
    val context = LocalContext.current
    GateContainer(
        title = "Update Required (v$remoteVersion)",
        body = notice.ifBlank { "A newer version of INDxFF is required to continue." },
        accentColor = IndxffColors.ElectricBlue,
    ) {
        if (downloadUrl.isNotBlank()) {
            IndxffGradientButton(
                text = "Download Update",
                onClick = {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(downloadUrl)))
                    }
                },
            )
        }
    }
}

@Composable
fun SuspendedGateScreen(
    banInfo: BanInfo?,
    onSignOut: () -> Unit,
) {
    val untilLabel = if (banInfo != null && banInfo.until > 0L) {
        "Until: " + DateFormat.getDateTimeInstance().format(Date(banInfo.until))
    } else {
        "Duration: Permanent"
    }
    val reasonText = banInfo?.reason?.ifBlank { "Policy violation" } ?: "Policy violation"
    GateContainer(
        title = "Account Suspended",
        body = "Reason: $reasonText\n$untilLabel",
        accentColor = IndxffColors.DangerRed,
    ) {
        OutlinedButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth()) {
            Text("Sign Out", color = IndxffColors.DangerRed)
        }
    }
}

@Composable
fun RemovedAccountGateScreen(onSignOut: () -> Unit) {
    GateContainer(
        title = "Account Removed",
        body = "Your player profile was removed or archived. Sign out to register or contact support.",
        accentColor = IndxffColors.DangerRed,
    ) {
        OutlinedButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth()) {
            Text("Sign Out")
        }
    }
}

@Composable
fun DeviceBlockedGateScreen(
    maskedEmail: String,
    onSignOut: () -> Unit,
) {
    GateContainer(
        title = "Device Linked to Another Account",
        body = "Only one account is allowed per device. This device is linked to ${maskedEmail.ifBlank { "another email" }}.",
        accentColor = IndxffColors.DangerRed,
    ) {
        OutlinedButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth()) {
            Text("Sign Out")
        }
    }
}

@Composable
private fun GateContainer(
    title: String,
    body: String,
    accentColor: androidx.compose.ui.graphics.Color,
    actions: @Composable () -> Unit = {},
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BrandLogoPlaceholder(title = "INDxFF")
        Spacer(modifier = Modifier.height(20.dp))
        IndxffCard(accentBorder = true) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = accentColor,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(6.dp))
            actions()
        }
    }
}
