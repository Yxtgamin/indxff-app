package com.indxff.admin.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.indxff.admin.ui.AdminAdMobSettingsScreen
import com.indxff.admin.ui.AdminDailyTasksManagerScreen
import com.indxff.admin.ui.AdminDashboardScreen
import com.indxff.admin.ui.AdminLoadingScreen
import com.indxff.admin.ui.AdminLoginScreen
import com.indxff.admin.ui.AdminRemoteConfigScreen
import com.indxff.admin.ui.AdminTournamentsScreen
import com.indxff.admin.ui.AdminUnauthorizedScreen
import com.indxff.admin.ui.AdminUsersScreen
import com.indxff.admin.vm.AdminAuthViewModel
import com.indxff.admin.vm.AdminCommunityViewModel
import com.indxff.admin.vm.AdminDailyConfigViewModel
import com.indxff.admin.vm.AdminGate
import com.indxff.admin.vm.AdminTournamentsViewModel
import com.indxff.admin.vm.AdminUsersViewModel
import com.indxff.core.nav.AdminRoutes
import com.indxff.core.ui.components.BrandLogoPlaceholder

private data class AdminNavTab(
    val route: String,
    val label: String,
    val icon: @Composable () -> Unit,
)

@Composable
fun AdminNavGraph(
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
) {
    val authVm: AdminAuthViewModel = viewModel()
    val authState by authVm.state.collectAsState()

    when (authState.gate) {
        AdminGate.LOADING -> AdminLoadingScreen()
        AdminGate.LOGIN -> AdminLoginScreen(state = authState, onSignIn = authVm::signIn)
        AdminGate.UNAUTHORIZED -> AdminUnauthorizedScreen(
            email = authState.user?.email.orEmpty(),
            onSignOut = authVm::signOut,
        )
        AdminGate.READY -> AdminConsoleShell(
            darkTheme = darkTheme,
            onToggleTheme = onToggleTheme,
            onSignOut = authVm::signOut,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminConsoleShell(
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onSignOut: () -> Unit,
) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: AdminRoutes.DASHBOARD

    val usersVm: AdminUsersViewModel = viewModel()
    val tourneyVm: AdminTournamentsViewModel = viewModel()
    val communityVm: AdminCommunityViewModel = viewModel()
    val dailyVm: AdminDailyConfigViewModel = viewModel()

    val usersState by usersVm.state.collectAsState()
    val tourneyState by tourneyVm.state.collectAsState()
    val communityState by communityVm.state.collectAsState()
    val dailyState by dailyVm.state.collectAsState()

    val navTabs = listOf(
        AdminNavTab(AdminRoutes.DASHBOARD, "Dashboard") { Icon(Icons.Filled.Dashboard, contentDescription = "Dashboard") },
        AdminNavTab(AdminRoutes.USERS, "Users") { Icon(Icons.Filled.People, contentDescription = "Users") },
        AdminNavTab(AdminRoutes.TOURNAMENTS, "Matches") { Icon(Icons.Filled.EmojiEvents, contentDescription = "Matches") },
        AdminNavTab(AdminRoutes.DAILY_TASKS_MANAGER, "Tasks") { Icon(Icons.Filled.TaskAlt, contentDescription = "Tasks") },
        AdminNavTab(AdminRoutes.REMOTE_CONFIG_EDITOR, "Config") { Icon(Icons.Filled.Tune, contentDescription = "Config") },
    )

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                navigationIcon = {
                    if (currentRoute !in navTabs.map { it.route }) {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        BrandLogoPlaceholder(title = "INDxFF", subtitle = "ADMIN")
                    }
                },
                actions = {
                    IconButton(onClick = { navController.navigate(AdminRoutes.SETTINGS) }) {
                        Icon(Icons.Filled.Settings, contentDescription = "Admin Settings")
                    }
                    IconButton(onClick = onToggleTheme) {
                        Icon(if (darkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode, contentDescription = "Toggle theme")
                    }
                    IconButton(onClick = onSignOut) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign Out")
                    }
                },
            )
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                navTabs.forEach { tab ->
                    NavigationBarItem(
                        selected = currentRoute == tab.route,
                        onClick = {
                            navController.navigate(tab.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = tab.icon,
                        label = { Text(tab.label) },
                    )
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = AdminRoutes.DASHBOARD,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(AdminRoutes.DASHBOARD) {
                AdminDashboardScreen(usersState, tourneyState, communityState, dailyState) { route ->
                    navController.navigate(route)
                }
            }
            composable(AdminRoutes.USERS) {
                AdminUsersScreen(
                    uiState = usersState,
                    onSearchChange = usersVm::setSearch,
                    onAdjustPoints = usersVm::adjustPoints,
                    onSetBan = usersVm::setBan,
                    onUpdateRole = usersVm::updateRole,
                    onDeleteUser = usersVm::deleteUser,
                    onCleanGhosts = usersVm::cleanGhostAccounts,
                )
            }
            composable(AdminRoutes.TOURNAMENTS) {
                AdminTournamentsScreen(
                    uiState = tourneyState,
                    onSaveMatch = tourneyVm::saveMatch,
                    onDuplicateMatch = tourneyVm::duplicateMatch,
                    onUpdateRoom = tourneyVm::updateRoomAndStatus,
                    onCancelRefund = tourneyVm::cancelAndRefundMatch,
                    onDeleteMatch = tourneyVm::deleteMatch,
                )
            }
            composable(AdminRoutes.DAILY_TASKS_MANAGER) {
                AdminDailyTasksManagerScreen(
                    uiState = dailyState,
                    onSaveAdTiers = dailyVm::saveAdTiers,
                    onSaveQuizConfig = dailyVm::saveQuizConfig,
                    onAddQuestion = dailyVm::addQuestion,
                    onImportJson = dailyVm::importQuizJson,
                    onToggleQuestion = dailyVm::toggleQuestionEnabled,
                    onDeleteQuestion = dailyVm::deleteQuestion,
                    onSetUserBlocked = dailyVm::setUserDailyBlocked,
                )
            }
            composable(AdminRoutes.REMOTE_CONFIG_EDITOR) {
                AdminRemoteConfigScreen(dailyState, dailyVm::publishRemoteConfig, dailyVm::rollbackRemoteConfig)
            }
            composable(AdminRoutes.ADMOB_SETTINGS) {
                AdminAdMobSettingsScreen(
                    uiState = dailyState,
                    onPublishAdMob = dailyVm::publishAdMobSettings,
                    onRollback = dailyVm::rollbackRemoteConfig,
                    onClearNotices = dailyVm::clearNotices,
                )
            }
            adminSecondaryRoutes(usersState, tourneyState, communityState, usersVm, tourneyVm, communityVm) {
                navController.navigate(AdminRoutes.ADMOB_SETTINGS)
            }
        }
    }
}
