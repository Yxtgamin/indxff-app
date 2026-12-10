package com.indxff.user.ui.auth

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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.indxff.core.ui.components.BrandLogoPlaceholder
import com.indxff.core.ui.components.IndxffCard
import com.indxff.core.ui.components.IndxffGradientButton
import com.indxff.core.ui.theme.IndxffColors

@Composable
fun VerifyEmailScreen(
    email: String,
    cooldownSec: Int,
    busy: Boolean,
    error: String?,
    message: String?,
    onResend: () -> Unit,
    onRefreshCheck: () -> Unit,
    onSignOut: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BrandLogoPlaceholder(title = "INDxFF", subtitle = "Verify Email")
        Spacer(modifier = Modifier.height(20.dp))
        IndxffCard(accentBorder = true) {
            Text(
                text = "Check Your Inbox",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "We sent a verification link to $email. Open the link, then tap Check Verification Status below.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!error.isNullOrBlank()) {
                Text(text = error, color = IndxffColors.DangerRed, style = MaterialTheme.typography.bodyMedium)
            }
            if (!message.isNullOrBlank()) {
                Text(text = message, color = IndxffColors.SuccessGreen, style = MaterialTheme.typography.bodyMedium)
            }
            IndxffGradientButton(
                text = "I Have Verified My Email",
                enabled = !busy,
                onClick = onRefreshCheck,
            )
            OutlinedButton(
                modifier = Modifier.fillMaxWidth(),
                enabled = !busy && cooldownSec == 0,
                onClick = onResend,
            ) {
                Text(if (cooldownSec > 0) "Resend in ${cooldownSec}s" else "Resend Verification Email")
            }
            TextButton(onClick = onSignOut, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text("Sign Out", color = IndxffColors.DangerRed)
            }
        }
    }
}
