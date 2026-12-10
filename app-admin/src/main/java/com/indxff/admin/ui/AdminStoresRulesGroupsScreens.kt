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
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.indxff.admin.vm.AdminCommunityUiState
import com.indxff.admin.vm.AdminTournamentsUiState
import com.indxff.core.model.GroupStoreItem
import com.indxff.core.model.HomeRule
import com.indxff.core.ui.components.IndxffCard
import com.indxff.core.ui.theme.IndxffColors

private val knownThemeIds = listOf(
    "ocean", "royal", "emerald", "sunset", "crimson", "midnight", "midgold",
    "cyber", "matrix", "hacker", "synth", "city", "space", "ember", "circuit",
    "redalert", "aurorag", "binary", "neonrain", "storm", "plasma", "golddust", "galaxy", "sakura",
)

private val knownFontIds = listOf(
    "pacifico", "lobster", "bangers", "orbitron", "press_start_2p", "righteous",
    "rajdhani", "audiowide", "russo_one", "black_ops_one", "bungee", "cinzel", "exo_2",
)

@Composable
fun AdminGroupsModScreen(
    uiState: AdminCommunityUiState,
    onSetGroupBanned: (String, Boolean) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item { Text("Groups & Channels (${uiState.groups.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
        items(uiState.groups, key = { it.id }) { g ->
            IndxffCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${g.name} (${g.type})", fontWeight = FontWeight.Bold)
                    Text(if (g.banned) "BANNED" else g.vis.uppercase(), color = if (g.banned) IndxffColors.DangerRed else IndxffColors.SuccessGreen)
                }
                Text("Owner: ${g.owner.take(10)} • ${g.desc}", style = MaterialTheme.typography.bodySmall)
                OutlinedButton(onClick = { onSetGroupBanned(g.id, !g.banned) }) {
                    Text(if (g.banned) "Unban Group" else "Ban Group")
                }
            }
        }
    }
}

@Composable
fun AdminStoresScreen(
    initialTab: Int,
    uiState: AdminCommunityUiState,
    onSaveThemePrice: (String, Double) -> Unit,
    onSaveFontPrice: (String, Double) -> Unit,
    onSaveGroupStoreItem: (GroupStoreItem) -> Unit,
) {
    var tab by rememberSaveable { mutableIntStateOf(initialTab.coerceIn(0, 2)) }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Themes") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Fonts") })
            Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Group Store") })
        }
        uiState.message?.let { Text(it, color = IndxffColors.SuccessGreen, style = MaterialTheme.typography.bodySmall) }

        when (tab) {
            0 -> PriceManagerList("Theme ID (e.g. matrix)", knownThemeIds, onSaveThemePrice)
            1 -> PriceManagerList("Font ID (e.g. orbitron)", knownFontIds + uiState.customFonts.map { it.id }, onSaveFontPrice)
            else -> GroupStoreTab(uiState.groupStoreItems, onSaveGroupStoreItem)
        }
    }
}

@Composable
private fun PriceManagerList(label: String, ids: List<String>, onSavePrice: (String, Double) -> Unit) {
    var itemId by rememberSaveable { mutableStateOf(ids.firstOrNull().orEmpty()) }
    var priceStr by rememberSaveable { mutableStateOf("50") }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            IndxffCard(accentBorder = true) {
                Text("Set Virtual Points Price", fontWeight = FontWeight.Bold)
                OutlinedTextField(value = itemId, onValueChange = { itemId = it }, label = { Text(label) }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = priceStr, onValueChange = { priceStr = it }, label = { Text("Price (Virtual Pts)") }, modifier = Modifier.fillMaxWidth())
                Button(onClick = {
                    if (itemId.isNotBlank()) onSavePrice(itemId.trim(), priceStr.toDoubleOrNull() ?: 0.0)
                }, modifier = Modifier.fillMaxWidth()) { Text("Update Price") }
            }
        }
        items(ids.distinct()) { id ->
            IndxffCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(id, fontWeight = FontWeight.SemiBold)
                    OutlinedButton(onClick = { itemId = id }) { Text("Select") }
                }
            }
        }
    }
}

@Composable
private fun GroupStoreTab(itemsList: List<GroupStoreItem>, onSave: (GroupStoreItem) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var desc by rememberSaveable { mutableStateOf("") }
    var style by rememberSaveable { mutableStateOf("neon") }
    var price by rememberSaveable { mutableStateOf("100") }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            IndxffCard(accentBorder = true) {
                Text("Add Group Welcome Design", fontWeight = FontWeight.Bold)
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Item Name") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = style, onValueChange = { style = it }, label = { Text("Style Key") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = price, onValueChange = { price = it }, label = { Text("Pts") }, modifier = Modifier.weight(1f))
                }
                Button(onClick = {
                    if (name.isNotBlank()) {
                        onSave(GroupStoreItem(name = name.trim(), description = desc.trim(), previewStyle = style.trim(), pricePoints = price.toDoubleOrNull() ?: 100.0))
                        name = ""; desc = ""
                    }
                }, modifier = Modifier.fillMaxWidth()) { Text("Save Item") }
            }
        }
        items(itemsList, key = { it.id }) { g ->
            IndxffCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(g.name, fontWeight = FontWeight.Bold)
                    Text("${g.pricePoints.toLong()} pts", color = IndxffColors.MetallicGold)
                }
                Text("${g.previewStyle} • ${g.description}", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
fun AdminRulesAndIntroScreen(
    initialTab: Int,
    tourneyState: AdminTournamentsUiState,
    communityState: AdminCommunityUiState,
    onSaveHomeRule: (HomeRule) -> Unit,
    onDeleteHomeRule: (String) -> Unit,
    onSavePageRule: (String, String) -> Unit,
    onSaveIntroImages: (List<String>) -> Unit,
) {
    var tab by rememberSaveable { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    var ruleTitle by rememberSaveable { mutableStateOf("") }
    var ruleBody by rememberSaveable { mutableStateOf("") }
    var pageKey by rememberSaveable { mutableStateOf("tournament_rules") }
    var pageContent by rememberSaveable { mutableStateOf("") }
    var introUrls by rememberSaveable(communityState.introImages) { mutableStateOf(communityState.introImages.joinToString("\n")) }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Rules Editor") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Intro Slides") })
        }
        communityState.message?.let { Text(it, color = IndxffColors.SuccessGreen, style = MaterialTheme.typography.bodySmall) }
        if (tab == 0) {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    IndxffCard(accentBorder = true) {
                        Text("Add Home Rule", fontWeight = FontWeight.Bold)
                        OutlinedTextField(value = ruleTitle, onValueChange = { ruleTitle = it }, label = { Text("Rule Title") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = ruleBody, onValueChange = { ruleBody = it }, label = { Text("Rule Body") }, modifier = Modifier.fillMaxWidth())
                        Button(onClick = {
                            if (ruleTitle.isNotBlank()) {
                                onSaveHomeRule(HomeRule(title = ruleTitle.trim(), body = ruleBody.trim(), order = tourneyState.homeRules.size))
                                ruleTitle = ""; ruleBody = ""
                            }
                        }, modifier = Modifier.fillMaxWidth()) { Text("Save Home Rule") }
                    }
                }
                items(tourneyState.homeRules, key = { it.id }) { r ->
                    IndxffCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(r.title, fontWeight = FontWeight.Bold)
                            TextButton(onClick = { onDeleteHomeRule(r.id) }) { Text("Delete", color = IndxffColors.DangerRed) }
                        }
                        Text(r.body, style = MaterialTheme.typography.bodySmall)
                    }
                }
                item {
                    IndxffCard {
                        Text("Page Rules (app_settings/page_rules)", fontWeight = FontWeight.Bold)
                        OutlinedTextField(value = pageKey, onValueChange = { pageKey = it }, label = { Text("Page Key") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = pageContent, onValueChange = { pageContent = it }, label = { Text("Rule Content") }, modifier = Modifier.fillMaxWidth())
                        OutlinedButton(onClick = { if (pageKey.isNotBlank()) onSavePageRule(pageKey.trim(), pageContent) }) { Text("Save Page Rule") }
                    }
                }
            }
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    IndxffCard(accentBorder = true) {
                        Text("Intro Slider Image URLs (1 per line)", fontWeight = FontWeight.Bold)
                        OutlinedTextField(value = introUrls, onValueChange = { introUrls = it }, minLines = 5, modifier = Modifier.fillMaxWidth())
                        Button(onClick = {
                            onSaveIntroImages(introUrls.lines().map { it.trim() }.filter { it.isNotBlank() })
                        }, modifier = Modifier.fillMaxWidth()) { Text("Save Intro Slides") }
                    }
                }
            }
        }
    }
}
