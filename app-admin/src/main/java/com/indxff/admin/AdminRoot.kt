package com.indxff.admin

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.indxff.admin.ui.*
import kotlinx.coroutines.launch

private data class Section(val route: String, val label: String, val ready: Boolean)

private val SECTIONS = listOf(
    Section("dashboard", "Dashboard", true), Section("users", "Users", true), Section("withdraws", "Withdraws", true),
    Section("daily", "Daily Tasks Manager", true), Section("admob", "AdMob IDs", true), Section("config", "Remote Config & Content", true),
    Section("tournaments", "Tournaments", true), Section("banners", "Banners", true), Section("offers", "Offers", false),
    Section("promotions", "Promotions", false), Section("notifications", "Notifications", true), Section("stores", "Theme / Font / Group stores", false),
    Section("rules", "App intro", true), Section("settings", "Settings", true), Section("backup", "Backup & restore", false),
    Section("activity", "Activity log", true), Section("gifts", "Gift codes", true),
    Section("password", "Change password", true),
)

@Composable
fun AdminRoot(vm: AdminViewModel) {
    val s by vm.session.collectAsStateWithLifecycle()
    when {
        s.loading -> CenterBox { CircularProgressIndicator() }
        s.uid == null -> AdminLoginScreen(vm, deniedNote = false)
        !s.isOwner -> {
            LaunchedEffect(Unit) { vm.signOut() }
            AdminLoginScreen(vm, deniedNote = true)
        }
        else -> AdminScaffold(vm)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminScaffold(vm: AdminViewModel) {
    val nav = rememberNavController()
    val drawer = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route ?: "dashboard"
    ModalNavigationDrawer(
        drawerState = drawer,
        drawerContent = {
            ModalDrawerSheet {
                Text("INDxFF Admin", Modifier.padding(20.dp), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                LazyColumn {
                    items(SECTIONS.size) { i ->
                        val sec = SECTIONS[i]
                        NavigationDrawerItem(
                            label = { Text(sec.label + if (sec.ready) "" else "  (next)") }, selected = route == sec.route,
                            onClick = { scope.launch { drawer.close() }; nav.navigate(sec.route) { popUpTo("dashboard"); launchSingleTop = true } },
                            modifier = Modifier.padding(horizontal = 8.dp),
                        )
                    }
                    item {
                        NavigationDrawerItem(label = { Text("Logout") }, selected = false, onClick = { vm.signOut() },
                            icon = { Icon(Icons.AutoMirrored.Filled.Logout, null) }, modifier = Modifier.padding(horizontal = 8.dp))
                    }
                }
            }
        },
    ) {
        Scaffold(topBar = {
            TopAppBar(
                title = { Text(SECTIONS.firstOrNull { it.route == route }?.label ?: "Admin") },
                navigationIcon = { IconButton(onClick = { scope.launch { drawer.open() } }) { Icon(Icons.Filled.Menu, "Menu") } },
            )
        }) { pad ->
            NavHost(nav, startDestination = "dashboard", modifier = Modifier.padding(pad)) {
                composable("dashboard") { DashboardScreen(vm) }
                composable("users") { UsersScreen(vm) }
                composable("withdraws") { WithdrawsScreen(vm) }
                composable("daily") { DailyManagerScreen(vm) }
                composable("admob") { AdMobScreen() }
                composable("config") { RemoteConfigScreen() }
                composable("password") { ChangePasswordScreen(vm) }
                composable("tournaments") { TournamentsScreen(vm) }
                composable("banners") { BannersTab(vm) }
                composable("notifications") { NoticesScreen(vm) }
                composable("settings") { SettingsScreen(vm) }
                composable("rules") { IntroEditorScreen() }
                composable("activity") { ActivityScreen(vm) }
                composable("gifts") { GiftCodesScreen() }
                SECTIONS.filter { !it.ready }.forEach { sec ->
                    composable(sec.route) {
                        CenterBox { Text("${sec.label}\n\nComing in the next admin step.", textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                }
            }
        }
    }
}
