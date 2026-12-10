package com.indxff.admin.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.indxff.admin.vm.AdminCommunityUiState
import com.indxff.admin.vm.AdminDailyConfigUiState
import com.indxff.admin.vm.AdminTournamentsUiState
import com.indxff.admin.vm.AdminUsersUiState
import com.indxff.core.nav.AdminRoutes
import com.indxff.core.ui.components.IndxffCard
import com.indxff.core.ui.theme.IndxffColors

@Composable
fun AdminDashboardScreen(
    usersState: AdminUsersUiState,
    tourneyState: AdminTournamentsUiState,
    communityState: AdminCommunityUiState,
    dailyState: AdminDailyConfigUiState,
    onNavigate: (String) -> Unit,
) {
    val totalDailyPoints = dailyState.dailyProgressMap.values.flatten().sumOf { it.pointsToday }
    val pendingProofs = tourneyState.matchProofs.count { it.status.equals("Pending", ignoreCase = true) } +
        communityState.offerProofs.count { it.status.equals("Pending", ignoreCase = true) }
    val pendingPromos = communityState.promos.count { it.status.equals("Pending", ignoreCase = true) }

    val shortcuts = listOf(
        "Users & Bans" to AdminRoutes.USERS,
        "Tournaments" to AdminRoutes.TOURNAMENTS,
        "Categories" to AdminRoutes.CATEGORIES,
        "Results & Proofs" to AdminRoutes.RESULTS,
        "Gift Codes" to AdminRoutes.GIFT_CODES,
        "Banners" to AdminRoutes.BANNERS,
        "Offers & Proofs" to AdminRoutes.OFFERS,
        "Promotions ($pendingPromos)" to AdminRoutes.PROMOTIONS,
        "Groups Moderation" to AdminRoutes.GROUPS_MODERATION,
        "Theme Store" to AdminRoutes.THEME_STORE,
        "Font Store" to AdminRoutes.FONT_STORE,
        "Group Store" to AdminRoutes.GROUP_STORE,
        "Rules Editor" to AdminRoutes.RULES_EDITOR,
        "Intro Slides" to AdminRoutes.INTRO_EDITOR,
        "Push Notifications" to AdminRoutes.NOTIFICATIONS,
        "Daily Tasks Manager" to AdminRoutes.DAILY_TASKS_MANAGER,
        "AdMob Settings" to AdminRoutes.ADMOB_SETTINGS,
        "Remote Config" to AdminRoutes.REMOTE_CONFIG_EDITOR,
        "Settings & Backup" to AdminRoutes.BACKUP_RESTORE,
        "Activity Log" to AdminRoutes.ACTIVITY_LOG,
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiCard("Players", "${usersState.users.size}", Modifier.weight(1f))
                KpiCard("Matches", "${tourneyState.matches.size}", Modifier.weight(1f))
                KpiCard("Pending", "$pendingProofs", Modifier.weight(1f))
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiCard("Gift Codes", "${usersState.giftCodes.count { it.status == "active" }}", Modifier.weight(1f))
                KpiCard("Daily Pts", "${totalDailyPoints.toLong()}", Modifier.weight(1f))
                KpiCard("Config v${dailyState.remoteConfig.version}", "Live", Modifier.weight(1f))
            }
        }
        item {
            Text("Admin Modules", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        val rows = shortcuts.chunked(2)
        items(rows.size) { idx ->
            val pair = rows[idx]
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { (label, route) ->
                    IndxffCard(modifier = Modifier.weight(1f).clickable { onNavigate(route) }) {
                        Text(label, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                if (pair.size == 1) {
                    Column(modifier = Modifier.weight(1f)) {}
                }
            }
        }
    }
}

@Composable
private fun KpiCard(title: String, value: String, modifier: Modifier = Modifier) {
    IndxffCard(modifier = modifier, accentBorder = true) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = IndxffColors.MetallicGold, fontWeight = FontWeight.Bold)
        Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
