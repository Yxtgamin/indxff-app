package com.indxff.admin.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.indxff.admin.vm.AdminUsersUiState
import com.indxff.core.ui.components.IndxffCard
import com.indxff.core.ui.theme.IndxffColors

@Composable
fun AdminGiftCodesScreen(
    uiState: AdminUsersUiState,
    onCreateCodes: (amount: Double, count: Int) -> Unit,
    onCancelCode: (String) -> Unit,
) {
    var amountStr by rememberSaveable { mutableStateOf("50") }
    var countStr by rememberSaveable { mutableStateOf("5") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            IndxffCard(accentBorder = true) {
                Text("Generate Virtual Gift Codes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = amountStr, onValueChange = { amountStr = it }, label = { Text("Pts Each") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = countStr, onValueChange = { countStr = it }, label = { Text("Count (1-25)") }, modifier = Modifier.weight(1f))
                }
                Button(onClick = {
                    onCreateCodes(amountStr.toDoubleOrNull() ?: 0.0, countStr.toIntOrNull() ?: 1)
                }, modifier = Modifier.fillMaxWidth()) { Text("Create Codes") }
                uiState.message?.let { Text(it, color = IndxffColors.SuccessGreen, style = MaterialTheme.typography.bodySmall) }
                uiState.error?.let { Text(it, color = IndxffColors.DangerRed, style = MaterialTheme.typography.bodySmall) }
            }
        }
        items(uiState.giftCodes, key = { it.code }) { g ->
            IndxffCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(g.code, fontWeight = FontWeight.Bold, color = IndxffColors.MetallicGold)
                    Text("${g.amount.toLong()} pts • ${g.status}")
                }
                if (g.status == "active") {
                    OutlinedButton(onClick = { onCancelCode(g.code) }) { Text("Cancel Code") }
                }
            }
        }
    }
}

@Composable
fun AdminActivityLogScreen(
    uiState: AdminUsersUiState,
    onResolveModReport: (String, String) -> Unit,
    onResolveUserRequest: (String, String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item { Text("Moderation Reports (${uiState.modReports.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
        items(uiState.modReports, key = { it.id }) { rep ->
            IndxffCard {
                Text("${rep.targetUid.take(10)} • ${rep.status}", fontWeight = FontWeight.Bold)
                Text(rep.reason, style = MaterialTheme.typography.bodySmall)
                if (rep.status == "Pending") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { onResolveModReport(rep.id, "Reviewed") }) { Text("Mark Reviewed") }
                        OutlinedButton(onClick = { onResolveModReport(rep.id, "Dismissed") }) { Text("Dismiss") }
                    }
                }
            }
        }
        item { Text("Account Deletion & User Requests (${uiState.userRequests.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
        items(uiState.userRequests, key = { it.id }) { req ->
            IndxffCard {
                Text("${req.type} • ${req.uid.take(10)} • ${req.status}", fontWeight = FontWeight.Bold)
                if (req.message.isNotBlank()) Text(req.message, style = MaterialTheme.typography.bodySmall)
                if (req.status == "Pending") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { onResolveUserRequest(req.id, "Approved") }) { Text("Approve") }
                        OutlinedButton(onClick = { onResolveUserRequest(req.id, "Rejected") }) { Text("Reject") }
                    }
                }
            }
        }
        item { Text("Admin Activity Log (${uiState.activityLog.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
        items(uiState.activityLog.take(60), key = { it.id }) { entry ->
            IndxffCard {
                Text("${entry.action} -> ${entry.target}", fontWeight = FontWeight.Bold)
                Text("${entry.actorName}: ${entry.details}", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
