package com.indxff.user.ui.store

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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.indxff.core.model.Group
import com.indxff.core.model.GroupStoreItem
import com.indxff.core.ui.components.IndxffCard
import com.indxff.core.ui.theme.IndxffColors
import com.indxff.user.vm.CommunityAndStoreUiState

@Composable
fun GroupStoreScreen(
    myUid: String,
    groups: List<Group>,
    uiState: CommunityAndStoreUiState,
    onApplyToGroup: (gid: String, designId: String) -> Unit,
) {
    val ownedGroups = remember(groups, myUid) { groups.filter { it.owner == myUid } }
    var targetDesign by remember { mutableStateOf<GroupStoreItem?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            IndxffCard(accentBorder = true) {
                Text("Group Store", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    text = "Customize welcome card styles for groups or channels you own.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (uiState.groupStoreItems.isEmpty()) {
            item {
                IndxffCard {
                    Text(
                        text = "No Group Store welcome styles published yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        items(uiState.groupStoreItems, key = { it.id }) { item ->
            IndxffCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.name, fontWeight = FontWeight.Bold)
                        if (item.description.isNotBlank()) {
                            Text(
                                text = item.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = if (item.pricePoints <= 0.0) "Free" else "${item.pricePoints.toLong()} pts",
                            style = MaterialTheme.typography.labelSmall,
                            color = IndxffColors.MetallicGold,
                        )
                    }
                    Button(
                        enabled = ownedGroups.isNotEmpty(),
                        onClick = { targetDesign = item },
                    ) { Text("Apply") }
                }
            }
        }
    }

    targetDesign?.let { design ->
        AlertDialog(
            onDismissRequest = { targetDesign = null },
            title = { Text("Apply ${design.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Select one of your owned groups:")
                    ownedGroups.forEach { group ->
                        OutlinedButton(
                            onClick = {
                                onApplyToGroup(group.id, design.id)
                                targetDesign = null
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(group.name) }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { targetDesign = null }) { Text("Cancel") } },
        )
    }
}
