package com.indxff.user.ui.wallet

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.indxff.core.model.GiftCode
import com.indxff.core.ui.components.IndxffCard
import com.indxff.core.ui.components.IndxffGradientButton
import com.indxff.core.ui.theme.IndxffColors
import com.indxff.core.util.ValidationUtils
import com.indxff.user.vm.WalletUiState

@Composable
fun GiftCardScreen(
    uiState: WalletUiState,
    onCreateGiftCode: (Double) -> Unit,
    onClaimGiftCode: (String) -> Unit,
    onCancelGiftCode: (String) -> Unit,
    onClearNotices: () -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var createAmount by rememberSaveable { mutableStateOf("") }
    var claimCode by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(Unit) { onClearNotices() }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Create / Claim") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("My Codes (${uiState.myGiftCodes.size})") })
        }

        if (uiState.busy) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = IndxffColors.ElectricBlue)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (!uiState.error.isNullOrBlank()) {
                item {
                    IndxffCard {
                        Text(uiState.error, color = IndxffColors.DangerRed, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            if (!uiState.message.isNullOrBlank()) {
                item {
                    IndxffCard {
                        Text(uiState.message, color = IndxffColors.SuccessGreen, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            if (selectedTab == 0) {
                item {
                    IndxffCard(accentBorder = true) {
                        Text(
                            text = "Create Virtual Gift Card",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Available: ${ValidationUtils.formatPoints(uiState.balance.totalPoints)}. Codes use GIFT-XXXX-XXXX format.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedTextField(
                            value = createAmount,
                            onValueChange = { createAmount = it },
                            label = { Text("Virtual Points Amount") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        IndxffGradientButton(
                            text = "Generate Gift Code",
                            enabled = !uiState.busy,
                            onClick = {
                                val pts = createAmount.toDoubleOrNull() ?: 0.0
                                onCreateGiftCode(pts)
                                createAmount = ""
                            },
                        )
                    }
                }

                item {
                    IndxffCard(accentBorder = true) {
                        Text(
                            text = "Claim Virtual Gift Card",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        OutlinedTextField(
                            value = claimCode,
                            onValueChange = { claimCode = it.uppercase() },
                            label = { Text("Enter Code (GIFT-XXXX-XXXX)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        IndxffGradientButton(
                            text = "Claim Virtual Points",
                            enabled = !uiState.busy,
                            onClick = {
                                onClaimGiftCode(claimCode)
                                claimCode = ""
                            },
                        )
                    }
                }
            } else {
                if (uiState.myGiftCodes.isEmpty()) {
                    item {
                        IndxffCard {
                            Text(
                                text = "You have not created any gift codes yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    items(uiState.myGiftCodes, key = { it.code }) { gift ->
                        MyGiftCodeCard(
                            gift = gift,
                            busy = uiState.busy,
                            onCopy = { clipboard.setText(AnnotatedString(gift.code)) },
                            onShare = {
                                val shareText = "I sent you ${ValidationUtils.formatPoints(gift.amount)} on INDxFF! Open Virtual Wallet -> Gift Card -> Claim: ${gift.code}"
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                }
                                runCatching {
                                    context.startActivity(Intent.createChooser(sendIntent, "Share Gift Code"))
                                }
                            },
                            onCancel = { onCancelGiftCode(gift.code) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MyGiftCodeCard(
    gift: GiftCode,
    busy: Boolean,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onCancel: () -> Unit,
) {
    val isActive = !gift.claimed && !gift.cancelled && gift.status.equals("active", ignoreCase = true)
    val statusLabel = when {
        gift.claimed || gift.status.equals("claimed", ignoreCase = true) -> "Claimed"
        gift.cancelled || gift.status.equals("cancelled", ignoreCase = true) -> "Cancelled"
        else -> "Active"
    }
    val statusColor = when (statusLabel) {
        "Claimed" -> IndxffColors.SuccessGreen
        "Cancelled" -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> IndxffColors.MetallicGold
    }

    IndxffCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(gift.code, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                Text(ValidationUtils.formatPoints(gift.amount), color = IndxffColors.ElectricBlue, fontWeight = FontWeight.Bold)
            }
            Text(statusLabel, color = statusColor, fontWeight = FontWeight.Bold)
        }
        if (gift.claimedBy.isNotBlank() || gift.claimedName.isNotBlank()) {
            Text(
                text = "Claimed by ${gift.claimedName.ifBlank { "a player" }}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (isActive) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onCopy, modifier = Modifier.weight(1f)) { Text("Copy") }
                OutlinedButton(onClick = onShare, modifier = Modifier.weight(1f)) { Text("Share") }
                OutlinedButton(onClick = onCancel, enabled = !busy, modifier = Modifier.weight(1f)) {
                    Text("Cancel", color = IndxffColors.DangerRed)
                }
            }
        }
    }
}
