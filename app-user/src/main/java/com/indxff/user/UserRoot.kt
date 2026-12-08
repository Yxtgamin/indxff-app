package com.indxff.user

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import com.indxff.core.ui.theme.IndGradient
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.indxff.core.nav.PlaceholderScreen
import com.indxff.core.util.APP_LANGUAGES
import com.indxff.core.util.compareVersions
import com.indxff.user.ui.*
import kotlinx.coroutines.launch

/** Decides which stage to show: maintenance > update > auth > verify > language > intro > banned > app. */
@Composable
fun UserRoot(vm: MainViewModel) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val auth by vm.auth.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val lang by vm.lang.collectAsStateWithLifecycle()
    val introSeen by vm.introSeen.collectAsStateWithLifecycle()

    when {
        settings.maintenanceOn -> MaintenanceScreen(settings.maintenanceMessage)
        settings.appVersion.isNotEmpty() && compareVersions(settings.appVersion, BuildConfig.VERSION_NAME) > 0 ->
            UpdateRequiredScreen(settings, BuildConfig.VERSION_NAME)
        auth.loading -> CenterBox { CircularProgressIndicator() }
        auth.uid == null -> AuthScreen(vm)
        !auth.verified -> VerifyEmailScreen(vm, auth.email)
        lang == null -> LanguageScreen(vm)
        !introSeen && settings.introImages.isNotEmpty() -> IntroScreen(vm, settings.introImages)
        profile?.let { it.banned && (it.bannedUntil <= 0L || it.bannedUntil > System.currentTimeMillis()) } == true -> BannedScreen(vm, profile?.banReason ?: "", profile?.banDuration ?: "")
        profile?.let { it.phone.isBlank() } == true -> CompleteProfileScreen(vm)
        else -> MainScaffold(vm)
    }
}

private data class NavItem(val route: String, val label: String, val icon: ImageVector)

/** Layout copied from the HTML: header (logo, theme, balance pill, bell, avatar) + bottom bar (Play, Chat, centre button, Offer, Profile). */
@Composable
fun MainScaffold(vm: MainViewModel) {
    val nav = rememberNavController()
    val drawer = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val dark by vm.dark.collectAsStateWithLifecycle()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val systemDark = isSystemInDarkTheme()
    val unread by vm.unread.collectAsStateWithLifecycle()
    val chatBadge by vm.chatBadge.collectAsStateWithLifecycle()

    fun go(r: String) {
        scope.launch { drawer.close() }
        nav.navigate(r) { popUpTo("home"); launchSingleTop = true }
    }

    // The side menu opens from the RIGHT (avatar button), like the HTML sidebar.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        ModalNavigationDrawer(
            drawerState = drawer,
            drawerContent = {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    ModalDrawerSheet {
                        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Avatar(profile?.photo ?: "", 64)
                            Text(profile?.name?.ifEmpty { null } ?: profile?.email?.substringBefore("@") ?: "", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                            Text(profile?.email ?: "", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        HorizontalDivider()
                        NavigationDrawerItem(label = { Text("Play") }, selected = route == "home", onClick = { go("home") }, icon = { Icon(Icons.Filled.SportsEsports, null) })
                        NavigationDrawerItem(label = { Text("My Matches") }, selected = route == "my_matches", onClick = { go("my_matches") }, icon = { Icon(Icons.Filled.EmojiEvents, null) })
                        NavigationDrawerItem(label = { Text("Wallet") }, selected = route == "wallet", onClick = { go("wallet") }, icon = { Icon(Icons.Filled.AccountBalanceWallet, null) })
                        if (settings.features.giftCardEnabled)
                            NavigationDrawerItem(label = { Text("Gift Card") }, selected = route == "gift", onClick = { go("gift") }, icon = { Icon(Icons.Filled.CardGiftcard, null) })
                        if (settings.features.dailyTasksEnabled)
                            NavigationDrawerItem(label = { Text("Daily Tasks") }, selected = route == "daily", onClick = { go("daily") }, icon = { Icon(Icons.Filled.Star, null) })
                        NavigationDrawerItem(label = { Text("Profile") }, selected = route == "profile", onClick = { go("profile") }, icon = { Icon(Icons.Filled.Person, null) })
                        NavigationDrawerItem(label = { Text("Edit Profile") }, selected = route == "edit_profile", onClick = { go("edit_profile") }, icon = { Icon(Icons.Filled.Edit, null) })
                        NavigationDrawerItem(label = { Text("Logout") }, selected = false, onClick = { vm.signOut() }, icon = { Icon(Icons.AutoMirrored.Filled.Logout, null) })
                    }
                }
            },
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                    AppHeader(
                        balance = (profile?.deposit ?: 0.0) + (profile?.winning ?: 0.0),
                        unread = unread,
                        photo = profile?.photo ?: "",
                        onHome = { go("home") },
                        onTheme = { vm.setDark(!(dark ?: systemDark)) },
                        onBalance = { go("wallet") },
                        onBell = { go("notifications") },
                        onAvatar = { scope.launch { drawer.open() } },
                    )
                    Box(Modifier.weight(1f)) {
                        NavHost(nav, startDestination = "home") {
                            composable("home") { HomeScreen(vm, nav) }
                            composable("cat/{id}", arguments = listOf(navArgument("id") { type = NavType.StringType })) {
                                MatchListScreen(vm, nav, it.arguments?.getString("id") ?: "")
                            }
                            composable("my_matches") { MyMatchesScreen(vm, nav) }
                            composable("wallet") { WalletScreen(vm) }
                            composable("gift") { GiftScreen(vm) }
                            composable("profile") { ProfileScreen(vm, nav) }
                            composable("edit_profile") { EditProfileScreen(vm, onDone = { nav.popBackStack() }) }
                            composable("chat") { ChatHomeScreen(vm, nav) }
                            composable("dm/{uid}", arguments = listOf(navArgument("uid") { type = NavType.StringType })) {
                                DmScreen(vm, nav, it.arguments?.getString("uid") ?: "")
                            }
                            composable("group/{gid}", arguments = listOf(navArgument("gid") { type = NavType.StringType })) {
                                GroupScreen(vm, nav, it.arguments?.getString("gid") ?: "")
                            }
                            composable("offers") { OffersScreen(vm) }
                            composable("refer") { ReferScreen(vm) }
                            composable("notifications") { NotificationsScreen(vm) }
                            composable("daily") { DailyScreen() }
                        }
                    }
                    BottomBar(route, chatBadge, onPlay = { go("home") }, onChat = { go("chat") }, onFab = { go("wallet") }, onOffer = { go("offers") }, onProfile = { go("profile") })
                }
            }
        }
    }
}

@Composable
private fun AppHeader(
    balance: Double, unread: Int, photo: String, onHome: () -> Unit, onTheme: () -> Unit,
    onBalance: () -> Unit, onBell: () -> Unit, onAvatar: () -> Unit,
) {
    Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 4.dp) {
        Column {
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f).clickable(onClick = onHome), verticalAlignment = Alignment.CenterVertically) {
                    Image(painterResource(com.indxff.core.R.drawable.app_logo), null, Modifier.size(42.dp).clip(RoundedCornerShape(10.dp)))
                    Spacer(Modifier.width(10.dp))
                    Text("INDxFF", fontWeight = FontWeight.ExtraBold, fontSize = 21.sp, color = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = onTheme, Modifier.size(36.dp)) { Icon(Icons.Filled.DarkMode, "Theme", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                Row(
                    Modifier.padding(horizontal = 4.dp).clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.surfaceVariant)
                        .border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(50)).clickable(onClick = onBalance)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.AccountBalanceWallet, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(6.dp))
                    Text((if (balance % 1.0 == 0.0) balance.toLong().toString() else "%.2f".format(balance)) + " ₹",
                        fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = onBell, Modifier.size(36.dp)) {
                    BadgedBox(badge = { if (unread > 0) Badge { Text(if (unread > 9) "9+" else unread.toString()) } }) {
                        Icon(Icons.Filled.Notifications, "Notifications", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Box(Modifier.padding(start = 4.dp).clickable(onClick = onAvatar)) { Avatar(photo, 30) }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        }
    }
}

@Composable
private fun BottomBar(route: String?, chatBadge: Int, onPlay: () -> Unit, onChat: () -> Unit, onFab: () -> Unit, onOffer: () -> Unit, onProfile: () -> Unit) {
    // The round button sits in a sibling layer ABOVE the bar, so nothing clips it.
    // Total height = 10 dp (space for the raised part) + 60 dp bar (+ system navigation bar inset).
    Box(Modifier.fillMaxWidth()) {
        Surface(Modifier.fillMaxWidth().padding(top = 10.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 12.dp) {
            Column(Modifier.navigationBarsPadding()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Row(Modifier.fillMaxWidth().height(59.dp), verticalAlignment = Alignment.CenterVertically) {
                    BarItem("Play", Icons.Filled.SportsEsports, route == "home" || route?.startsWith("cat") == true, onPlay, Modifier.weight(1f))
                    BarItem("Chat", Icons.Filled.ChatBubble, route == "chat" || route?.startsWith("dm") == true || route?.startsWith("group") == true, onChat, Modifier.weight(1f), chatBadge)
                    Spacer(Modifier.weight(1f)) // room for the centre button
                    BarItem("Offer", Icons.Filled.CardGiftcard, route == "offers", onOffer, Modifier.weight(1f))
                    BarItem("Profile", Icons.Filled.Person, route == "profile", onProfile, Modifier.weight(1f))
                }
            }
        }
        // centre round button (was Add Money in the HTML; now opens the Wallet): 56 dp, raised about 10 dp, white ring
        Box(
            Modifier.align(Alignment.TopCenter).size(56.dp)
                .shadow(8.dp, CircleShape).background(IndGradient, CircleShape)
                .border(4.dp, MaterialTheme.colorScheme.surface, CircleShape).clip(CircleShape).clickable(onClick = onFab),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Filled.AccountBalanceWallet, "Wallet", tint = Color.White, modifier = Modifier.size(24.dp)) }
    }
}

@Composable
private fun BarItem(label: String, icon: ImageVector, active: Boolean, onClick: () -> Unit, modifier: Modifier, badge: Int = 0) {
    val c = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Column(modifier.fillMaxHeight().clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        BadgedBox(badge = { if (badge > 0) Badge { Text(if (badge > 9) "9+" else badge.toString()) } }) {
            Icon(icon, label, Modifier.size(20.dp), tint = c)
        }
        Spacer(Modifier.height(3.dp))
        Text(label, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = c)
    }
}
