package com.indxff.admin.ui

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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.indxff.admin.vm.AdminTournamentsUiState
import com.indxff.core.model.Category
import com.indxff.core.model.ResultRow
import com.indxff.core.ui.components.IndxffCard
import com.indxff.core.ui.theme.IndxffColors

@Composable
fun AdminResultsScreen(
    uiState: AdminTournamentsUiState,
    onDistributePrizes: (matchDbKey: String, List<ResultRow>) -> Unit,
    onSetProofStatus: (matchId: String, proofId: String, status: String) -> Unit,
) {
    var prizeMatchKey by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item { Text("Distribute Match Prizes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
        items(uiState.matches, key = { it.dbKey }) { m ->
            IndxffCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(m.title, fontWeight = FontWeight.Bold)
                    Text(if (m.prizesDistributed) "Paid" else m.status, color = IndxffColors.MetallicGold)
                }
                Button(onClick = { prizeMatchKey = m.dbKey }) { Text("Enter Winner & Distribute") }
            }
        }
        item { Text("Match Proof Submissions (${uiState.matchProofs.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
        items(uiState.matchProofs, key = { it.id }) { p ->
            IndxffCard {
                Text("Match: ${p.matchId.take(10)} • ${p.status}", fontWeight = FontWeight.Bold)
                Text("Player: ${p.uid.take(10)} • ${p.imageUrl}", style = MaterialTheme.typography.bodySmall)
                if (p.status == "Pending") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { onSetProofStatus(p.matchId, p.id, "Approved") }) { Text("Approve") }
                        OutlinedButton(onClick = { onSetProofStatus(p.matchId, p.id, "Rejected") }) { Text("Reject") }
                    }
                }
            }
        }
    }

    prizeMatchKey?.let { mKey ->
        var winnerUid by rememberSaveable { mutableStateOf("") }
        var winnerName by rememberSaveable { mutableStateOf("") }
        var killsStr by rememberSaveable { mutableStateOf("5") }
        var prizeStr by rememberSaveable { mutableStateOf("100") }
        AlertDialog(
            onDismissRequest = { prizeMatchKey = null },
            title = { Text("Distribute Virtual Prize") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = winnerUid, onValueChange = { winnerUid = it }, label = { Text("Winner UID") })
                    OutlinedTextField(value = winnerName, onValueChange = { winnerName = it }, label = { Text("Winner Name") })
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(value = killsStr, onValueChange = { killsStr = it }, label = { Text("Kills") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = prizeStr, onValueChange = { prizeStr = it }, label = { Text("Virtual Pts") }, modifier = Modifier.weight(1f))
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val row = ResultRow(
                        uid = winnerUid,
                        name = winnerName.ifBlank { "Winner" },
                        rank = 1,
                        kills = killsStr.toIntOrNull() ?: 0,
                        prize = prizeStr.toDoubleOrNull() ?: 0.0,
                    )
                    onDistributePrizes(mKey, listOf(row))
                    prizeMatchKey = null
                }) { Text("Distribute") }
            },
            dismissButton = { TextButton(onClick = { prizeMatchKey = null }) { Text("Cancel") } },
        )
    }
}

@Composable
fun AdminCategoriesScreen(
    uiState: AdminTournamentsUiState,
    onSaveCategory: (Category) -> Unit,
    onDeleteCategory: (String) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var image by rememberSaveable { mutableStateOf("") }
    var rules by rememberSaveable { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            IndxffCard(accentBorder = true) {
                Text("Add Category", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Category Name") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = image, onValueChange = { image = it }, label = { Text("Image URL") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = rules, onValueChange = { rules = it }, label = { Text("Rules") }, modifier = Modifier.fillMaxWidth())
                Button(onClick = {
                    if (name.isNotBlank()) {
                        onSaveCategory(Category(name = name, image = image, rules = rules))
                        name = ""
                        image = ""
                        rules = ""
                    }
                }, modifier = Modifier.fillMaxWidth()) { Text("Save Category") }
            }
        }
        items(uiState.categories, key = { it.id }) { cat ->
            IndxffCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(cat.name, fontWeight = FontWeight.Bold)
                    TextButton(onClick = { onDeleteCategory(cat.id) }) { Text("Delete", color = IndxffColors.DangerRed) }
                }
            }
        }
    }
}
