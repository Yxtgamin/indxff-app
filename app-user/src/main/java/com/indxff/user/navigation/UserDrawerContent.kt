package com.indxff.user.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.indxff.core.model.UserProfile
import com.indxff.core.nav.UserRoutes
import com.indxff.core.ui.components.BrandLogoPlaceholder
import com.indxff.core.ui.components.VirtualPointsPill
import com.indxff.core.ui.theme.IndxffColors
import com.indxff.core.util.I18n

@Composable
fun UserDrawerContent(
    profile: UserProfile?,
    languageCode: String,
    currentRoute: String,
    onNavigate: (String) -> Unit,
    onRequestDeleteAccount: (String) -> Unit,
    onSignOut: () -> Unit,
) {
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }
    var deleteReason by rememberSaveable { mutableStateOf("") }

    ModalDrawerSheet(
        drawerContainerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            BrandLogoPlaceholder(
                title = "INDxFF",
                subtitle = profile?.displayName ?: "Player",
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = profile?.email.orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            VirtualPointsPill(
                label = "Total",
                points = (profile?.mainVirtualPoints ?: 0.0) + (profile?.winning ?: 0.0),
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            NavigationDrawerItem(
                label = { Text(I18n.text("home", languageCode, "Home")) },
                icon = { Icon(Icons.Filled.Home, contentDescription = null) },
                selected = currentRoute == UserRoutes.HOME,
                onClick = { onNavigate(UserRoutes.HOME) },
            )
            NavigationDrawerItem(
                label = { Text(I18n.text("my_matches", languageCode, "My Matches")) },
                icon = { Icon(Icons.Filled.SportsEsports, contentDescription = null) },
                selected = currentRoute == UserRoutes.MY_MATCHES,
                onClick = { onNavigate(UserRoutes.MY_MATCHES) },
            )
            NavigationDrawerItem(
                label = { Text(I18n.text("leaderboard", languageCode, "Leaderboard")) },
                icon = { Icon(Icons.Filled.Leaderboard, contentDescription = null) },
                selected = currentRoute == UserRoutes.LEADERBOARD,
                onClick = { onNavigate(UserRoutes.LEADERBOARD) },
            )
            NavigationDrawerItem(
                label = { Text(I18n.text("wallet", languageCode, "Virtual Wallet")) },
                icon = { Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null) },
                selected = currentRoute == UserRoutes.WALLET,
                onClick = { onNavigate(UserRoutes.WALLET) },
            )
            NavigationDrawerItem(
                label = { Text(I18n.text("gift_card", languageCode, "Gift Card")) },
                icon = { Icon(Icons.Filled.CardGiftcard, contentDescription = null) },
                selected = currentRoute == UserRoutes.GIFT_CARD,
                onClick = { onNavigate(UserRoutes.GIFT_CARD) },
            )
            NavigationDrawerItem(
                label = { Text(I18n.text("daily_tasks", languageCode, "Daily Tasks")) },
                icon = { Icon(Icons.Filled.TaskAlt, contentDescription = null) },
                selected = currentRoute == UserRoutes.DAILY_TASKS,
                onClick = { onNavigate(UserRoutes.DAILY_TASKS) },
            )
            NavigationDrawerItem(
                label = { Text(I18n.text("chat", languageCode, "Chat & Community")) },
                icon = { Icon(Icons.Filled.Chat, contentDescription = null) },
                selected = currentRoute == UserRoutes.CHAT,
                onClick = { onNavigate(UserRoutes.CHAT) },
            )
            NavigationDrawerItem(
                label = { Text(I18n.text("profile", languageCode, "Profile & Stores")) },
                icon = { Icon(Icons.Filled.Person, contentDescription = null) },
                selected = currentRoute == UserRoutes.PROFILE,
                onClick = { onNavigate(UserRoutes.PROFILE) },
            )
            NavigationDrawerItem(
                label = { Text("Language") },
                icon = { Icon(Icons.Filled.Language, contentDescription = null) },
                selected = currentRoute == UserRoutes.LANGUAGE,
                onClick = { onNavigate(UserRoutes.LANGUAGE) },
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            NavigationDrawerItem(
                label = { Text("Request Account Deletion") },
                icon = { Icon(Icons.Filled.DeleteForever, contentDescription = null, tint = IndxffColors.DangerRed) },
                selected = false,
                onClick = { showDeleteDialog = true },
            )
            NavigationDrawerItem(
                label = {
                    Text(
                        text = I18n.text("logout", languageCode, "Logout"),
                        color = IndxffColors.DangerRed,
                        fontWeight = FontWeight.Bold,
                    )
                },
                icon = { Icon(Icons.Filled.Logout, contentDescription = null, tint = IndxffColors.DangerRed) },
                selected = false,
                onClick = onSignOut,
            )
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Account Request") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Submit an account deletion request to INDxFF admin.")
                    OutlinedTextField(
                        value = deleteReason,
                        onValueChange = { deleteReason = it },
                        label = { Text("Reason (Optional)") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onRequestDeleteAccount(deleteReason)
                    deleteReason = ""
                    showDeleteDialog = false
                }) { Text("Submit Request") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            },
        )
    }
}
