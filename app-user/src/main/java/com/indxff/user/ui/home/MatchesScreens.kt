package com.indxff.user.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.indxff.core.model.Match
import com.indxff.core.model.MatchPhase
import com.indxff.core.ui.components.IndxffCard
import com.indxff.core.ui.components.IndxffGradientButton
import com.indxff.core.ui.theme.IndxffColors
import com.indxff.core.util.ValidationUtils
import com.indxff.user.vm.HomeAndMatchUiState

@Composable
fun CategoryMatchesScreen(
    categoryId: String,
    uiState: HomeAndMatchUiState,
    onOpenDetail: (String) -> Unit,
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showRules by rememberSaveable { mutableStateOf(false) }

    val category = uiState.categories.find { it.id == categoryId }
    val scopedMatches = uiState.matchesForCategory(categoryId)
    val filtered = if (selectedTab == 0) {
        scopedMatches.filter { it.phase == MatchPhase.UPCOMING || it.phase == MatchPhase.LIVE }
    } else {
        scopedMatches.filter { it.phase == MatchPhase.COMPLETED || it.phase == MatchPhase.CANCELLED }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = category?.name ?: "All Tournaments",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            if (!category?.rules.isNullOrBlank()) {
                TextButton(onClick = { showRules = true }) {
                    Text("Rules", color = IndxffColors.ElectricBlue)
                }
            }
        }

        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Play") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Result") })
        }

        MatchListContent(
            matches = filtered,
            joinedMatchKeys = uiState.joinedMatchKeys,
            emptyText = if (selectedTab == 0) "No upcoming or live matches in this category." else "No completed results yet.",
            onOpenDetail = onOpenDetail,
        )
    }

    if (showRules && category != null) {
        AlertDialog(
            onDismissRequest = { showRules = false },
            title = { Text("${category.name} Rules") },
            text = { Text(category.rules) },
            confirmButton = {
                TextButton(onClick = { showRules = false }) { Text("Close") }
            },
        )
    }
}

@Composable
fun MyMatchesScreen(
    uid: String,
    uiState: HomeAndMatchUiState,
    onOpenDetail: (String) -> Unit,
) {
    val tabs = listOf("Upcoming", "Live", "Completed", "Won", "Lost")
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val filtered = uiState.myMatchesByTab(selectedTab, uid)

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "My Matches",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        )
        ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = { Text(title) },
                )
            }
        }
        MatchListContent(
            matches = filtered,
            joinedMatchKeys = uiState.joinedMatchKeys,
            emptyText = "No matches found in ${tabs[selectedTab]}.",
            onOpenDetail = onOpenDetail,
        )
    }
}

@Composable
private fun MatchListContent(
    matches: List<Match>,
    joinedMatchKeys: Set<String>,
    emptyText: String,
    onOpenDetail: (String) -> Unit,
) {
    if (matches.isEmpty()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = emptyText,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        items(matches, key = { it.dbKey }) { match ->
            MatchCard(
                match = match,
                isJoined = match.dbKey in joinedMatchKeys,
                onClick = { onOpenDetail(match.dbKey) },
            )
        }
    }
}

@Composable
fun MatchCard(
    match: Match,
    isJoined: Boolean,
    onClick: () -> Unit,
) {
    IndxffCard(accentBorder = isJoined, modifier = Modifier.clickable(onClick = onClick)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = match.title.ifBlank { "INDxFF Match" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "${match.time} • ${match.map.ifBlank { match.type.ifBlank { "Battle Royale" } }}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = when {
                    isJoined -> IndxffColors.SuccessGreen.copy(alpha = 0.16f)
                    match.phase == MatchPhase.LIVE -> IndxffColors.DangerRed.copy(alpha = 0.16f)
                    else -> IndxffColors.ElectricBlue.copy(alpha = 0.14f)
                },
                border = BorderStroke(
                    1.dp,
                    if (isJoined) IndxffColors.SuccessGreen else IndxffColors.ElectricBlue.copy(alpha = 0.45f),
                ),
            ) {
                Text(
                    text = if (isJoined) "JOINED" else match.type.ifBlank { match.phase.name },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isJoined) IndxffColors.SuccessGreen else IndxffColors.ElectricBlue,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatPill("TOTAL PRIZE", ValidationUtils.formatPoints(match.totalPrize), Modifier.weight(1f), highlightGold = true)
            StatPill("PER KILL", ValidationUtils.formatPoints(match.perKill), Modifier.weight(1f))
            StatPill("ENTRY", if (match.entry <= 0.0) "FREE" else ValidationUtils.formatPoints(match.entry), Modifier.weight(1f))
        }

        if (match.total > 0) {
            val progress = (match.joined.toFloat() / match.total.toFloat()).coerceIn(0f, 1f)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)),
                    color = IndxffColors.ElectricBlue,
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = "${(match.total - match.joined).coerceAtLeast(0)} spots left",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "${match.joined}/${match.total}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        IndxffGradientButton(
            text = when {
                isJoined -> "View Match & Room Details"
                match.phase == MatchPhase.COMPLETED -> "View Results"
                match.total > 0 && match.joined >= match.total -> "Match Full — View"
                else -> "Join Match"
            },
            onClick = onClick,
        )
    }
}

@Composable
private fun StatPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    highlightGold: Boolean = false,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (highlightGold) IndxffColors.MetallicGold else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
