package com.indxff.user.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.indxff.core.model.UserProfile
import com.indxff.core.nav.UserRoutes
import com.indxff.core.ui.components.IndxffCard
import com.indxff.core.ui.components.VirtualPointsPill
import com.indxff.core.ui.theme.IndxffColors
import com.indxff.user.vm.CommunityAndStoreUiState

@Composable
fun ProfileScreen(
    profile: UserProfile?,
    uiState: CommunityAndStoreUiState,
    onUpdateProfile: (username: String, photoUrl: String?) -> Unit,
    onNavigate: (String) -> Unit,
) {
    var showEditDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            IndxffCard(accentBorder = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (!profile?.profilePic.isNullOrBlank()) {
                        AsyncImage(
                            model = profile?.profilePic,
                            contentDescription = "Avatar",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(60.dp).clip(CircleShape),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .background(IndxffColors.ElectricBlue.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.Person, contentDescription = null, tint = IndxffColors.ElectricBlue)
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(profile?.displayName ?: "Player", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(profile?.email.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("UID: ${profile?.uid?.take(10).orEmpty()}", style = MaterialTheme.typography.labelSmall, color = IndxffColors.MetallicGold)
                    }
                    IconButton(onClick = { showEditDialog = true }) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit Profile")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VirtualPointsPill(label = "Balance", points = profile?.mainVirtualPoints ?: 0.0)
                    VirtualPointsPill(label = "Winnings", points = profile?.winning ?: 0.0)
                }
                uiState.error?.let { Text(it, color = IndxffColors.DangerRed, style = MaterialTheme.typography.bodySmall) }
                uiState.message?.let { Text(it, color = IndxffColors.SuccessGreen, style = MaterialTheme.typography.bodySmall) }
            }
        }

        item { Text("Customization Stores", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
        item {
            ProfileNavTile("Theme Store", "30 color themes & 23 animated GFX backdrops", Icons.Filled.Palette) {
                onNavigate(UserRoutes.THEME_STORE)
            }
        }
        item {
            ProfileNavTile("Font Store", "26 Google fonts & custom admin styles", Icons.Filled.FontDownload) {
                onNavigate(UserRoutes.FONT_STORE)
            }
        }
        item {
            ProfileNavTile("Group Store", "Welcome card styles for your groups", Icons.Filled.Groups) {
                onNavigate(UserRoutes.GROUP_STORE)
            }
        }

        item { Text("Community & Extras", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
        item { ProfileNavTile("Offers", "Partner links & virtual point proofs", Icons.Filled.LocalOffer) { onNavigate(UserRoutes.OFFERS) } }
        item { ProfileNavTile("Promotions", "Promote your social channel", Icons.Filled.Campaign) { onNavigate(UserRoutes.PROMOTIONS) } }
        item { ProfileNavTile("Refer & Earn", "Invite teammates for bonus points", Icons.Filled.CardGiftcard) { onNavigate(UserRoutes.REFER_EARN) } }
        item { ProfileNavTile("Notifications", "Global & personal alerts", Icons.Filled.Notifications) { onNavigate(UserRoutes.NOTIFICATIONS) } }
        item { ProfileNavTile("Rules", "Tournament & community rules", Icons.Filled.Gavel) { onNavigate(UserRoutes.RULES) } }
        item { ProfileNavTile("Contact & Support", "WhatsApp, support & guides", Icons.Filled.SupportAgent) { onNavigate(UserRoutes.CONTACT) } }
        item { ProfileNavTile("Settings", "Theme mode, language, share & account", Icons.Filled.Settings) { onNavigate(UserRoutes.SETTINGS) } }

        if (profile?.role == "moderator" || profile?.role == "admin") {
            item {
                ProfileNavTile("Moderator Tools", "Chat reports & match proof queue", Icons.Filled.Shield) {
                    onNavigate(UserRoutes.MODERATOR)
                }
            }
        }
    }

    if (showEditDialog) {
        var name by rememberSaveable { mutableStateOf(profile?.displayName.orEmpty()) }
        var picUrl by rememberSaveable { mutableStateOf(profile?.profilePic.orEmpty()) }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Edit Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Display Name") }, singleLine = true)
                    OutlinedTextField(value = picUrl, onValueChange = { picUrl = it }, label = { Text("Avatar Photo URL") }, singleLine = true)
                    if (picUrl.isNotBlank()) {
                        OutlinedButton(onClick = { picUrl = "" }, modifier = Modifier.fillMaxWidth()) {
                            Text("Remove Photo")
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateProfile(name, picUrl.trim())
                    showEditDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showEditDialog = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun ProfileNavTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    IndxffCard(modifier = Modifier.clickable(onClick = onClick)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = IndxffColors.ElectricBlue)
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
        }
    }
}
