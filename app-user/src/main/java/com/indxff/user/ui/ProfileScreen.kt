package com.indxff.user.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import android.content.Intent
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.indxff.core.util.APP_LANGUAGES
import com.indxff.user.MainViewModel

@Composable
fun ProfileScreen(vm: MainViewModel, nav: NavController) {
    val profile by vm.profile.collectAsStateWithLifecycle()
    val auth by vm.auth.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val dark by vm.dark.collectAsStateWithLifecycle()
    var langDialog by remember { mutableStateOf(false) }
    var info by remember { mutableStateOf<String?>(null) }
    val uri = LocalUriHandler.current
    val ctx = LocalContext.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        IndCard(Modifier.fillMaxWidth().clickable { nav.navigate("edit_profile") }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(profile?.photo ?: "", 64)
                Column(Modifier.weight(1f).padding(start = 14.dp)) {
                    Text(profile?.name?.ifEmpty { null } ?: auth.email.substringBefore("@"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    Text((profile?.email ?: "").ifEmpty { auth.email }, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                    if (!profile?.phone.isNullOrEmpty()) Text(profile?.phone ?: "", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                    Text("Edit profile", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                }
                Icon(Icons.Filled.Edit, null, tint = MaterialTheme.colorScheme.primary)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IndCard(Modifier.weight(1f)) {
                Text("Main Balance", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                Text(fmtMoney(profile?.deposit ?: 0.0), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
            }
            IndCard(Modifier.weight(1f)) {
                Text("Winning", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                Text(fmtMoney(profile?.winning ?: 0.0), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
            }
        }
        ProfileRow("Wallet & Transactions", Icons.Filled.AccountBalanceWallet) { nav.navigate("wallet") }
        ProfileRow("Offers", Icons.Filled.Star) { nav.navigate("offers") }
        ProfileRow("Refer & Earn (Get ₹" + (if (settings.referralReward % 1.0 == 0.0) settings.referralReward.toLong().toString() else settings.referralReward.toString()) + ")", Icons.Filled.CardGiftcard) { nav.navigate("refer") }
        ProfileRow("My Matches", Icons.Filled.EmojiEvents) { nav.navigate("my_matches") }
        if (settings.features.giftCardEnabled) ProfileRow("Gift Card", Icons.Filled.CardGiftcard) { nav.navigate("gift") }
        if (settings.features.dailyTasksEnabled) ProfileRow("Daily Tasks", Icons.Filled.Star) { nav.navigate("daily") }
        ProfileRow("Support (WhatsApp)", Icons.Filled.Language) {
            if (settings.whatsappNumber.isNotEmpty()) runCatching { uri.openUri("https://wa.me/${settings.whatsappNumber}?text=Hello%20Admin,%20I%20need%20help.") }
            else info = "Support contact is not set yet. Please try again later."
        }
        ProfileRow("Join our WhatsApp Channel", Icons.Filled.Language) {
            if (settings.supportLink.isNotEmpty()) runCatching { uri.openUri(settings.supportLink) }
            else info = "WhatsApp Channel link is not set yet."
        }
        ProfileRow("Share App", Icons.Filled.Menu) {
            val i = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, "🎮 Join INDxFF and win real prizes!" + (profile?.referralCode?.takeIf { it.isNotEmpty() }?.let { "\nUse my referral code: $it" } ?: ""))
            }
            ctx.startActivity(Intent.createChooser(i, "Share"))
        }
        ProfileRow("Language", Icons.Filled.Language) { langDialog = true }
        IndCard(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.DarkMode, null, tint = MaterialTheme.colorScheme.primary)
                Text("Dark mode", Modifier.weight(1f).padding(start = 14.dp), fontWeight = FontWeight.SemiBold)
                Switch(checked = dark ?: false, onCheckedChange = { vm.setDark(it) })
            }
        }
        ProfileRow("Logout", Icons.AutoMirrored.Filled.Logout) { vm.signOut() }
    }
    info?.let { AlertDialog(onDismissRequest = { info = null }, text = { Text(it) }, confirmButton = { TextButton(onClick = { info = null }) { Text("OK") } }) }
    if (langDialog) {
        AlertDialog(onDismissRequest = { langDialog = false }, title = { Text("Language") },
            text = { Column { APP_LANGUAGES.forEach { l -> TextButton(onClick = { vm.setLang(l.code); langDialog = false }) { Text("${l.nativeName}  (${l.englishName})") } } } },
            confirmButton = {})
    }
}

@Composable
private fun ProfileRow(title: String, icon: ImageVector, onClick: () -> Unit) {
    IndCard(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
            Text(title, Modifier.weight(1f).padding(start = 14.dp), fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun Avatar(url: String, size: Int) {
    if (url.isNotEmpty()) {
        UrlImage(url, Modifier.size(size.dp).clip(CircleShape))
    } else {
        Box(Modifier.size(size.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.Person, null, Modifier.size((size * 0.6).dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
