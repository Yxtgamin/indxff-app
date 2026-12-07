package com.indxff.user.ui
import androidx.compose.foundation.ExperimentalFoundationApi

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.indxff.core.data.Repos
import com.indxff.core.data.WalletResult
import com.indxff.core.model.*
import com.indxff.core.ui.theme.IndColors
import com.indxff.user.MainViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// ---------------------------------------------------------------- HOME

@Composable
fun HomeScreen(vm: MainViewModel, nav: NavController) {
    val banners by vm.banners.collectAsStateWithLifecycle()
    val cats by vm.categories.collectAsStateWithLifecycle()
    val rules by vm.homeRules.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (banners.isNotEmpty()) item { BannerSlider(banners) }
        if (settings.features.dailyTasksEnabled) item {
            IndCard(Modifier.fillMaxWidth().clickable { nav.navigate("daily") }) {
                Text("Daily Tasks", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                Text("Answer the quiz and watch ads to earn coins.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item { SectionTitle("Select Game Category") }
        if (cats.isEmpty()) item { Text("Loading Categories...", Modifier.fillMaxWidth(), textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items(cats.chunked(2)) { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                row.forEach { c -> GameCard(c, Modifier.weight(1f)) { nav.navigate("cat/${c.id}") } }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        if (rules.isNotEmpty()) item { RulesBox("Rules & Conditions", rules) }
    }
}

@Composable
fun RulesBox(title: String, rules: List<String>) {
    IndCard(Modifier.fillMaxWidth()) {
        Text(title, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(6.dp))
        rules.forEach { Text("•  $it", Modifier.padding(vertical = 2.dp), style = MaterialTheme.typography.bodyMedium) }
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun BannerSlider(banners: List<Banner>) {
    val pager = rememberPagerState(pageCount = { banners.size })
    val uri = LocalUriHandler.current
    LaunchedEffect(banners.size) {
        while (banners.size > 1) {
            delay(3500)
            pager.animateScrollToPage((pager.currentPage + 1) % banners.size)
        }
    }
    Box(Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(18.dp))) {
        HorizontalPager(pager, Modifier.fillMaxSize()) { i ->
            val b = banners[i]
            AsyncImage(b.image, null, Modifier.fillMaxSize().clickable(enabled = b.link.isNotEmpty()) { runCatching { uri.openUri(b.link) } },
                contentScale = ContentScale.Crop)
        }
        // segmented progress at the top, like the HTML slider
        Row(Modifier.fillMaxWidth().padding(top = 10.dp, start = 14.dp, end = 14.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            banners.indices.forEach { i ->
                Box(Modifier.weight(1f).height(3.dp).clip(RoundedCornerShape(3.dp))
                    .background(if (i <= pager.currentPage) Color.White else Color.White.copy(alpha = 0.35f)))
            }
        }
    }
}

/** .game-card: 16:11 image, dark gradient at the bottom, white title. */
@Composable
private fun GameCard(c: Category, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Box(modifier.aspectRatio(16f / 11f).shadow(8.dp, shape).clip(shape).background(Color(0xFF05070B)).clickable(onClick = onClick)) {
        if (c.image.isNotEmpty()) AsyncImage(c.image, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(0.65f)
            .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xD905070B)))))
        Text(c.name, Modifier.align(Alignment.BottomStart).padding(12.dp), color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
    }
}

// ---------------------------------------------------------------- MATCH LIST

@Composable
fun MatchListScreen(vm: MainViewModel, nav: NavController, catId: String) {
    val matches by vm.matches.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val uri = LocalUriHandler.current
    var tab by remember { mutableIntStateOf(0) }
    val list = matches.filter { it.categoryId == catId }.filter {
        if (tab == 0) it.phase == MatchPhase.UPCOMING || it.phase == MatchPhase.LIVE else it.phase == MatchPhase.COMPLETED
    }.let { if (tab == 0) it else it.reversed() }
    Column {
        Row(Modifier.fillMaxWidth().clickable { nav.popBackStack() }.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.ArrowBack, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Text("Back to Categories", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
        }
        if (settings.howToJoinLink.isNotEmpty()) {
            OutlinedButton(onClick = { runCatching { uri.openUri(settings.howToJoinLink) } },
                modifier = Modifier.padding(horizontal = 14.dp).fillMaxWidth()) { Text("How to join a tournament?") }
        }
        TabRow(selectedTabIndex = tab, containerColor = Color.Transparent) {
            Tab(tab == 0, { tab = 0 }, text = { Text("Play", fontWeight = FontWeight.Bold) })
            Tab(tab == 1, { tab = 1 }, text = { Text("Result", fontWeight = FontWeight.Bold) })
        }
        MatchHost(vm, list, "No matches here yet.")
    }
}

@Composable
fun MyMatchesScreen(vm: MainViewModel, nav: NavController) {
    val matches by vm.matches.collectAsStateWithLifecycle()
    val joined by vm.joinedKeys.collectAsStateWithLifecycle()
    val auth by vm.auth.collectAsStateWithLifecycle()
    val uid = auth.uid ?: ""
    var tab by remember { mutableIntStateOf(0) }
    val mine = matches.filter { it.dbKey in joined }
    fun won(m: Match) = m.results.any { it.uid == uid && it.prize > 0 }
    val tabs = listOf("Upcoming", "Live", "Completed", "Won", "Lost")
    val list = when (tab) {
        0 -> mine.filter { it.phase == MatchPhase.UPCOMING }
        1 -> mine.filter { it.phase == MatchPhase.LIVE }
        2 -> mine.filter { it.phase == MatchPhase.COMPLETED }
        3 -> mine.filter { it.phase == MatchPhase.COMPLETED && won(it) }
        else -> mine.filter { it.phase == MatchPhase.COMPLETED && !won(it) }
    }
    Column {
        ScrollableTabRow(selectedTabIndex = tab, edgePadding = 8.dp, containerColor = Color.Transparent) {
            tabs.forEachIndexed { i, t -> Tab(tab == i, { tab = i }, text = { Text(t, fontWeight = FontWeight.Bold) }) }
        }
        MatchHost(vm, list, "Nothing here yet.")
    }
}

/** Shows the cards and owns the dialogs (join, room id, prize list, joined players). */
@Composable
private fun MatchHost(vm: MainViewModel, list: List<Match>, empty: String) {
    val joined by vm.joinedKeys.collectAsStateWithLifecycle()
    val cats by vm.categories.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    var joinM by remember { mutableStateOf<Match?>(null) }
    var roomM by remember { mutableStateOf<Match?>(null) }
    var prizeM by remember { mutableStateOf<Match?>(null) }
    var membersM by remember { mutableStateOf<Match?>(null) }

    if (list.isEmpty()) CenterBox { Text(empty, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    else LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        items(list, key = { it.dbKey }) { m ->
            MatchCard(
                m, cats.firstOrNull { it.id == m.categoryId }?.image ?: "", m.dbKey in joined,
                onJoin = { joinM = m }, onRoom = { roomM = m }, onPrize = { prizeM = m }, onMembers = { membersM = m },
            )
        }
    }
    joinM?.let { JoinDialog(it, (profile?.deposit ?: 0.0) + (profile?.winning ?: 0.0)) { joinM = null } }
    roomM?.let { m ->
        val isJoined = m.dbKey in joined
        AlertDialog(onDismissRequest = { roomM = null }, title = { Text("Room details") },
            text = {
                if (isJoined && (m.roomId.isNotEmpty() || m.roomPass.isNotEmpty())) {
                    Column { Text("Room ID: ${m.roomId}", fontWeight = FontWeight.Bold); Text("Password: ${m.roomPass}", fontWeight = FontWeight.Bold) }
                } else if (isJoined) Text("Room ID and password are not published yet.")
                else Text("Join the match to see the Room ID and Password.")
            },
            confirmButton = { TextButton(onClick = { roomM = null }) { Text("OK") } })
    }
    prizeM?.let { m ->
        AlertDialog(onDismissRequest = { prizeM = null }, title = { Text("Prize List") },
            text = { Column { Text("Total prize: ${fmtMoney(m.totalPrize)}"); Text("Per kill: ${fmtMoney(m.perKill)}") } },
            confirmButton = { TextButton(onClick = { prizeM = null }) { Text("OK") } })
    }
    membersM?.let { m ->
        val people by remember(m.dbKey) { vm.participants(m.dbKey) }.collectAsStateWithLifecycle(emptyList())
        AlertDialog(onDismissRequest = { membersM = null }, title = { Text("Joined players (${people.size})") },
            text = {
                Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                    if (people.isEmpty()) Text("No one has joined yet.")
                    people.forEach { Text("•  ${it.ign}", Modifier.padding(vertical = 2.dp)) }
                }
            },
            confirmButton = { TextButton(onClick = { membersM = null }) { Text("Close") } })
    }
}

/** .match-card: header, 3x2 stat boxes, progress, Joined/Available, action, Prize List + ROOM ID, countdown. */
@Composable
fun MatchCard(
    m: Match, catImage: String, joined: Boolean,
    onJoin: () -> Unit, onRoom: () -> Unit, onPrize: () -> Unit, onMembers: () -> Unit,
) {
    val ctx = LocalContext.current
    val full = m.total > 0 && m.joined >= m.total
    val pct = if (m.total > 0) (m.joined.toFloat() / m.total).coerceIn(0f, 1f) else 0f
    IndCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (catImage.isNotEmpty()) AsyncImage(catImage, null, Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Crop)
            Column(Modifier.weight(1f).padding(start = if (catImage.isNotEmpty()) 12.dp else 0.dp)) {
                Text(m.title, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                Text(m.time, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = {
                val i = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, "Join \"${m.title}\" on INDxFF!") }
                ctx.startActivity(Intent.createChooser(i, "Share"))
            }, modifier = Modifier.size(32.dp)) { Icon(Icons.Filled.Share, "Share", Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatBox("TOTAL PRIZE", "₹ ${m.totalPrize.trimZero()}", Modifier.weight(1f))
            StatBox("PER KILL", "₹ ${m.perKill.trimZero()}", Modifier.weight(1f))
            StatBox("ENTRY FEE", "₹ ${m.entry.trimZero()}", Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatBox("TYPE", m.type.ifEmpty { "-" }, Modifier.weight(1f))
            StatBox("GAME MODE", m.gameMode.ifEmpty { "Classic" }, Modifier.weight(1f))
            StatBox("MAP", m.map.ifEmpty { "-" }, Modifier.weight(1f))
        }
        if (m.rules.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text("Match Rules", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
            Text(m.rules, style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.height(12.dp))
        LinearProgressIndicator(progress = { pct }, Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(8.dp)))
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("${m.joined} Joined", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("${(m.total - m.joined).coerceAtLeast(0)} Available", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(10.dp))
        when {
            m.phase == MatchPhase.COMPLETED -> Chip("Match finished", IndColors.Success)
            m.phase == MatchPhase.CANCELLED -> Chip("Match cancelled", IndColors.Danger)
            joined -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Chip("Joined", IndColors.Success)
                TextButton(onClick = onMembers) { Text("View Joined") }
            }
            full -> Chip("Match full", IndColors.Danger)
            else -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PrimaryButton("Join  •  " + if (m.entry > 0) "₹ ${m.entry.trimZero()}" else "Free", Modifier.weight(1f), onClick = onJoin)
                OutlinedButton(onClick = onMembers, Modifier.height(50.dp), shape = RoundedCornerShape(14.dp)) { Text("View Joined") }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = onPrize, Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) { Text("Prize List", fontWeight = FontWeight.Bold) }
            Button(onClick = onRoom, Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) { Text("ROOM ID", fontWeight = FontWeight.Bold) }
        }
        if (m.phase == MatchPhase.UPCOMING && m.timestamp > 0) {
            Spacer(Modifier.height(10.dp))
            Countdown(m.timestamp)
        }
        if (m.phase == MatchPhase.COMPLETED && m.results.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Text("Leaderboard", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
            m.results.sortedBy { if (it.rank == 0) Int.MAX_VALUE else it.rank }.forEach { r ->
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                    Text(if (r.rank > 0) "#${r.rank}  ${r.name}" else r.name, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                    Text("${r.kills} kills  •  ${fmtMoney(r.prize)}", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

private fun Double.trimZero(): String = if (this % 1.0 == 0.0) toLong().toString() else "%.2f".format(this)

@Composable
private fun StatBox(label: String, value: String, modifier: Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        Text(value, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, maxLines = 1)
    }
}

@Composable
private fun Countdown(timestamp: Long) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(timestamp) { while (true) { delay(1000); now = System.currentTimeMillis() } }
    val left = timestamp - now
    val text = if (left <= 0) "Match is starting" else {
        val s = left / 1000
        val d = s / 86400
        val hms = "%02d:%02d:%02d".format((s % 86400) / 3600, (s % 3600) / 60, s % 60)
        if (d > 0) "Starts in ${d}d $hms" else "Starts in $hms"
    }
    Text(text, Modifier.fillMaxWidth(), textAlign = TextAlign.Center, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
}

@Composable
private fun JoinDialog(m: Match, balance: Double, onClose: () -> Unit) {
    val size = m.teamSize
    val igns = remember { mutableStateListOf(*Array(size) { "" }) }
    val uids = remember { mutableStateListOf(*Array(size) { "" }) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val enough = balance >= m.entry
    AlertDialog(
        onDismissRequest = { if (!busy) onClose() },
        title = { Text("Join match") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Entry fee: ${fmtMoney(m.entry)}   •   Balance: ${fmtMoney(balance)}")
                if (!enough) Text("Not enough balance.", color = MaterialTheme.colorScheme.error)
                repeat(size) { i ->
                    OutlinedTextField(igns[i], { igns[i] = it }, label = { Text("Player ${i + 1} in-game name") }, singleLine = true)
                    OutlinedTextField(uids[i], { uids[i] = it }, label = { Text("Player ${i + 1} Free Fire UID") }, singleLine = true)
                }
                ErrorText(error)
            }
        },
        confirmButton = {
            TextButton(enabled = enough && !busy, onClick = {
                if (igns.any { it.isBlank() } || uids.any { it.isBlank() }) { error = "Please fill Name and UID for all players."; return@TextButton }
                busy = true; error = null
                scope.launch {
                    val players = igns.indices.map { JoinPlayer(igns[it].trim(), uids[it].trim()) }
                    when (val r = Repos.wallet.joinMatch(m, players)) {
                        is WalletResult.Ok -> onClose()
                        is WalletResult.Error -> { busy = false; error = r.message }
                    }
                }
            }) { Text(if (busy) "Joining..." else "Confirm") }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onClose) { Text("Cancel") } },
    )
}
