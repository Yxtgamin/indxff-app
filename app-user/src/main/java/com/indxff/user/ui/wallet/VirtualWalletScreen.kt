package com.indxff.user.ui.wallet

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.indxff.core.model.WalletTransaction
import com.indxff.core.ui.components.IndxffCard
import com.indxff.core.ui.components.IndxffGradientButton
import com.indxff.core.ui.theme.IndxffColors
import com.indxff.core.util.ValidationUtils
import com.indxff.user.vm.WalletUiState

@Composable
fun VirtualWalletScreen(
    uiState: WalletUiState,
    onOpenGiftCards: () -> Unit,
    onOpenDailyTasks: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            IndxffCard(accentBorder = true) {
                Text(
                    text = "Virtual Points Wallet",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "All balances and rewards are non-redeemable virtual points used strictly inside INDxFF.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    BalanceBox(
                        label = "Main Points",
                        amount = uiState.balance.mainPoints,
                        accent = IndxffColors.ElectricBlue,
                        modifier = Modifier.weight(1f),
                    )
                    BalanceBox(
                        label = "Winning Points",
                        amount = uiState.balance.winningPoints,
                        accent = IndxffColors.MetallicGold,
                        modifier = Modifier.weight(1f),
                    )
                }
                Text(
                    text = "Total Available: ${ValidationUtils.formatPoints(uiState.balance.totalPoints)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = IndxffColors.ElectricBlue,
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                IndxffGradientButton(
                    text = "Gift Cards",
                    onClick = onOpenGiftCards,
                    modifier = Modifier.weight(1f),
                )
                OutlinedButton(
                    onClick = onOpenDailyTasks,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Filled.TaskAlt, contentDescription = null, modifier = Modifier.padding(end = 6.dp))
                    Text("Earn Points")
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Transaction History",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Icon(Icons.Filled.CardGiftcard, contentDescription = null, tint = IndxffColors.MetallicGold)
            }
        }

        if (uiState.transactions.isEmpty()) {
            item {
                IndxffCard {
                    Text(
                        text = "No virtual point transactions yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            items(uiState.transactions, key = { it.id.ifBlank { "${it.type}_${it.date}_${it.amount}" } }) { trx ->
                TransactionRow(trx)
            }
        }
    }
}

@Composable
private fun BalanceBox(
    label: String,
    amount: Double,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = ValidationUtils.formatPoints(amount),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = accent,
            )
        }
    }
}

@Composable
private fun TransactionRow(trx: WalletTransaction) {
    val isCredit = trx.isCredit
    val color = if (isCredit) IndxffColors.SuccessGreen else IndxffColors.DangerRed
    val sign = if (isCredit) "+" else "-"
    IndxffCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = if (isCredit) Icons.Filled.ArrowDownward else Icons.Filled.ArrowUpward,
                    contentDescription = null,
                    tint = color,
                )
                Column {
                    Text(
                        text = trx.type.ifBlank { "Transaction" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (trx.method.isNotBlank()) {
                        Text(
                            text = trx.method,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (trx.date.isNotBlank()) {
                        Text(
                            text = trx.date,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "$sign${ValidationUtils.formatPoints(trx.amount)}",
                    color = color,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = trx.status,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
