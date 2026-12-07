package com.indxff.user.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.indxff.core.model.Offer
import com.indxff.core.ui.theme.IndColors
import com.indxff.user.MainViewModel
import com.indxff.user.OfferSubmit
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class Plat(val label: String, val verb: String, val color: Color)

private val PLATS = mapOf(
    "youtube" to Plat("YouTube", "Subscribe", Color(0xFFFF0000)),
    "instagram" to Plat("Instagram", "Follow", Color(0xFFE1306C)),
    "telegram" to Plat("Telegram", "Join", Color(0xFF229ED9)),
    "facebook" to Plat("Facebook", "Follow", Color(0xFF1877F2)),
    "whatsapp" to Plat("WhatsApp", "Join", Color(0xFF25D366)),
    "tiktok" to Plat("TikTok", "Follow", Color(0xFF111111)),
    "twitter" to Plat("X (Twitter)", "Follow", Color(0xFF111111)),
    "snapchat" to Plat("Snapchat", "Follow", Color(0xFFFFC400)),
    "linkedin" to Plat("LinkedIn", "Follow", Color(0xFF0A66C2)),
    "pinterest" to Plat("Pinterest", "Follow", Color(0xFFE60023)),
    "discord" to Plat("Discord", "Join", Color(0xFF5865F2)),
    "spotify" to Plat("Spotify", "Follow", Color(0xFF1DB954)),
    "reddit" to Plat("Reddit", "Join", Color(0xFFFF4500)),
    "twitch" to Plat("Twitch", "Follow", Color(0xFF9146FF)),
    "playstore" to Plat("Play Store", "Install", Color(0xFF01875F)),
    "appstore" to Plat("App Store", "Install", Color(0xFF0D96F6)),
    "call" to Plat("Call", "Call", Color(0xFF0EA5E9)),
    "email" to Plat("Email", "Email", Color(0xFFF59E0B)),
    "other" to Plat("Link", "Open", Color(0xFF0878E8)),
)

private val HOSTS = listOf(
    "youtube" to listOf("youtube.com", "youtu.be"), "instagram" to listOf("instagram.com"),
    "telegram" to listOf("t.me", "telegram.me", "telegram.org"), "facebook" to listOf("facebook.com", "fb.com", "fb.me"),
    "whatsapp" to listOf("whatsapp.com", "wa.me"), "tiktok" to listOf("tiktok.com"), "twitter" to listOf("twitter.com", "x.com"),
    "snapchat" to listOf("snapchat.com"), "linkedin" to listOf("linkedin.com"), "pinterest" to listOf("pinterest.com", "pin.it"),
    "discord" to listOf("discord.gg", "discord.com"), "spotify" to listOf("spotify.com"), "reddit" to listOf("reddit.com"),
    "twitch" to listOf("twitch.tv"), "playstore" to listOf("play.google.com"), "appstore" to listOf("apps.apple.com"),
)

private fun platOf(o: Offer): Plat {
    PLATS[o.platform]?.takeIf { o.platform != "other" && o.platform != "auto" }?.let { return it }
    val host = runCatching { Uri.parse(if (o.link.startsWith("http")) o.link else "https://${o.link}").host }.getOrNull()
        ?.lowercase()?.removePrefix("www.") ?: ""
    val key = HOSTS.firstOrNull { (_, ds) -> ds.any { host == it || host.endsWith(".$it") } }?.first ?: "other"
    return PLATS.getValue(key)
}

private fun fixLink(l: String) = if (l.startsWith("http", ignoreCase = true) || l.startsWith("tel:") || l.startsWith("mailto:")) l else "https://$l"

@Composable
fun OffersScreen(vm: MainViewModel) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val claims by vm.offerClaims.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    var statusError by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<Offer?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        val o = pending
        if (uri != null && o != null && !busy) {
            busy = true; statusError = false
            scope.launch {
                val r = OfferSubmit.submit(ctx, o, uri, profile?.email ?: "") { status = it }
                busy = false
                r.fold(
                    onSuccess = { status = "🎉 ₹${if (it % 1.0 == 0.0) it.toLong() else it} has been added to your wallet!"; statusError = false },
                    onFailure = { status = it.message; statusError = true },
                )
            }
        }
    }

    val now = System.currentTimeMillis()
    val offers = settings.offers.filter { it.isLive(now) }.sortedByDescending { it.createdAt }
    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { SectionTitle("Offers") }
        status?.let { s ->
            item { Text(s, color = if (statusError) MaterialTheme.colorScheme.error else IndColors.Success, fontWeight = FontWeight.SemiBold) }
        }
        if (offers.isEmpty()) item {
            Text("No offers available right now. Please check back later.", Modifier.fillMaxWidth().padding(24.dp),
                textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        items(offers, key = { it.id }) { o ->
            OfferCard(
                o, done = o.claimKey in claims, mine = o.byUid.isNotEmpty() && o.byUid == profile?.uid, busy = busy,
                onProof = { pending = o; picker.launch("image/*") },
            )
        }
    }
}

@Composable
private fun OfferCard(o: Offer, done: Boolean, mine: Boolean, busy: Boolean, onProof: () -> Unit) {
    val p = platOf(o)
    val uri = LocalUriHandler.current
    IndCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.Top) {
            if (o.avatar.isNotEmpty()) AsyncImage(o.avatar, null, Modifier.size(46.dp).clip(RoundedCornerShape(12.dp)))
            else Box(Modifier.size(46.dp).clip(RoundedCornerShape(12.dp)).background(p.color), contentAlignment = Alignment.Center) {
                Text(p.label.take(1), color = if (p.label == "Snapchat") Color.Black else Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
            }
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(o.title.ifEmpty { "${p.verb} ${p.label}" }, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f, fill = false))
                    if (mine) Chip("YOUR PAGE", MaterialTheme.colorScheme.primary)
                }
                if (o.desc.isNotEmpty()) Text(o.desc, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Chip("Reward ₹${if (o.reward % 1.0 == 0.0) o.reward.toLong() else o.reward}", IndColors.Success)
                if (o.expiresAt > 0) EndsIn(o.expiresAt)
            }
        }
        Spacer(Modifier.height(10.dp))
        when {
            mine -> Text("This is your page", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
            done -> Text("✔ Reward claimed", color = IndColors.Success, fontWeight = FontWeight.Bold)
            else -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { runCatching { uri.openUri(fixLink(o.link)) } }, Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) { Text("${p.verb} Now") }
                OutlinedButton(onClick = onProof, enabled = !busy, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) { Text("Submit Screenshot") }
            }
        }
    }
}

@Composable
private fun EndsIn(end: Long) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(end) { while (true) { delay(1000); now = System.currentTimeMillis() } }
    val s = ((end - now) / 1000).coerceAtLeast(0)
    val d = s / 86400
    val hms = "%02d:%02d:%02d".format((s % 86400) / 3600, (s % 3600) / 60, s % 60)
    Text("Ends in " + if (d > 0) "${d}d $hms" else hms, color = IndColors.Danger, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
}
