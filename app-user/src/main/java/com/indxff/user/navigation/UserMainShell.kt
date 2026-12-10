package com.indxff.user.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.indxff.core.nav.UserRoutes
import com.indxff.core.ui.components.BrandLogoPlaceholder
import com.indxff.core.ui.components.VirtualPointsPill
import com.indxff.core.util.I18n
import com.indxff.user.ui.auth.LanguageSelectorScreen
import com.indxff.user.ui.home.CategoryMatchesScreen
import com.indxff.user.ui.home.HomeScreen
import com.indxff.user.ui.home.LeaderboardScreen
import com.indxff.user.ui.home.MatchDetailScreen
import com.indxff.user.ui.home.MyMatchesScreen
import com.indxff.user.ui.wallet.GiftCardScreen
import com.indxff.user.ui.wallet.VirtualWalletScreen
import com.indxff.user.vm.AppGateUiState
import com.indxff.user.vm.AppGateViewModel
import com.indxff.user.vm.ChatAndGroupUiState
import com.indxff.user.vm.ChatAndGroupViewModel
import com.indxff.user.vm.CommunityAndStoreUiState
import com.indxff.user.vm.CommunityAndStoreViewModel
import com.indxff.user.vm.DailyTasksUiState
import com.indxff.user.vm.DailyTasksViewModel
import com.indxff.user.vm.HomeAndMatchUiState
import com.indxff.user.vm.HomeAndMatchViewModel
import com.indxff.user.vm.WalletUiState
import com.indxff.user.vm.WalletViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserMainShell(
    gateState: AppGateUiState,
    homeState: HomeAndMatchUiState,
    walletState: WalletUiState,
    chatState: ChatAndGroupUiState,
    communityState: CommunityAndStoreUiState,
    dailyState: DailyTasksUiState,
    deepLinkRoute: String?,
    onConsumeDeepLink: () -> Unit,
    gateVm: AppGateViewModel,
    homeVm: HomeAndMatchViewModel,
    walletVm: WalletViewModel,
    chatVm: ChatAndGroupViewModel,
    communityVm: CommunityAndStoreViewModel,
    dailyVm: DailyTasksViewModel,
) {
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: UserRoutes.HOME

    LaunchedEffect(deepLinkRoute) {
        if (!deepLinkRoute.isNullOrBlank()) {
            navController.navigate(deepLinkRoute) { launchSingleTop = true }
            onConsumeDeepLink()
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            UserDrawerContent(
                profile = gateState.profile,
                languageCode = gateState.languageCode,
                currentRoute = currentRoute,
                onNavigate = { route ->
                    scope.launch { drawerState.close() }
                    navController.navigate(route) { launchSingleTop = true }
                },
                onRequestDeleteAccount = gateVm::requestAccountDeletion,
                onSignOut = {
                    scope.launch { drawerState.close() }
                    gateVm.signOut()
                },
            )
        },
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ),
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Filled.Menu, contentDescription = "Menu")
                        }
                    },
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            BrandLogoPlaceholder(title = "INDxFF")
                        }
                    },
                    actions = {
                        VirtualPointsPill(
                            label = "Pts",
                            points = walletState.balance.totalPoints,
                        )
                        IconButton(onClick = {
                            navController.navigate(UserRoutes.NOTIFICATIONS) { launchSingleTop = true }
                        }) {
                            Icon(Icons.Filled.Notifications, contentDescription = "Notifications")
                        }
                        IconButton(onClick = gateVm::toggleDarkTheme) {
                            Icon(
                                imageVector = if (gateState.darkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                contentDescription = "Toggle theme",
                            )
                        }
                    },
                )
            },
            bottomBar = {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    val tabs = listOf(
                        Triple(UserRoutes.HOME, I18n.text("play", gateState.languageCode, "Play"), Icons.Filled.Home),
                        Triple(UserRoutes.MY_MATCHES, I18n.text("my_matches", gateState.languageCode, "Matches"), Icons.Filled.SportsEsports),
                        Triple(UserRoutes.DAILY_TASKS, I18n.text("daily_tasks", gateState.languageCode, "Tasks"), Icons.Filled.TaskAlt),
                        Triple(UserRoutes.WALLET, I18n.text("wallet", gateState.languageCode, "Wallet"), Icons.Filled.AccountBalanceWallet),
                        Triple(UserRoutes.LEADERBOARD, I18n.text("leaderboard", gateState.languageCode, "Ranks"), Icons.Filled.Leaderboard),
                    )
                    tabs.forEach { (route, label, icon) ->
                        NavigationBarItem(
                            selected = currentRoute == route,
                            onClick = {
                                navController.navigate(route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(icon, contentDescription = label) },
                            label = { Text(label) },
                        )
                    }
                }
            },
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = UserRoutes.HOME,
                modifier = Modifier.padding(innerPadding),
            ) {
                composable(UserRoutes.HOME) {
                    HomeScreen(
                        uiState = homeState,
                        onOpenCategory = { catId -> navController.navigate("user/matches/$catId") },
                        onOpenMyMatches = { navController.navigate(UserRoutes.MY_MATCHES) },
                        onOpenLeaderboard = { navController.navigate(UserRoutes.LEADERBOARD) },
                        onOpenGiftCards = { navController.navigate(UserRoutes.GIFT_CARD) },
                        onOpenDailyTasks = { navController.navigate(UserRoutes.DAILY_TASKS) },
                    )
                }
                composable(
                    route = UserRoutes.MATCHES_VIEW,
                    arguments = listOf(navArgument("categoryId") { type = NavType.StringType }),
                ) { entry ->
                    CategoryMatchesScreen(
                        categoryId = entry.arguments?.getString("categoryId") ?: "all",
                        uiState = homeState,
                        onOpenDetail = { matchKey -> navController.navigate("user/match_detail/$matchKey") },
                    )
                }
                composable(
                    route = UserRoutes.MATCH_DETAIL,
                    arguments = listOf(navArgument("matchId") { type = NavType.StringType }),
                ) { entry ->
                    MatchDetailScreen(
                        matchDbKey = entry.arguments?.getString("matchId").orEmpty(),
                        availableVirtualPoints = walletState.balance.totalPoints,
                        uiState = homeState,
                        onObserveParticipants = homeVm::observeMatchParticipants,
                        onConfirmJoin = { match, players -> homeVm.joinMatch(match, players, walletState.balance.totalPoints) },
                        onSubmitProof = homeVm::submitMatchProof,
                        onClearNotices = homeVm::clearNotices,
                    )
                }
                composable(UserRoutes.MY_MATCHES) {
                    MyMatchesScreen(
                        uid = gateState.firebaseUser?.uid.orEmpty(),
                        uiState = homeState,
                        onOpenDetail = { matchKey -> navController.navigate("user/match_detail/$matchKey") },
                    )
                }
                composable(UserRoutes.LEADERBOARD) {
                    LeaderboardScreen(players = homeState.leaderboard)
                }
                composable(UserRoutes.WALLET) {
                    VirtualWalletScreen(
                        uiState = walletState,
                        onOpenGiftCards = { navController.navigate(UserRoutes.GIFT_CARD) },
                        onOpenDailyTasks = { navController.navigate(UserRoutes.DAILY_TASKS) },
                    )
                }
                composable(UserRoutes.GIFT_CARD) {
                    GiftCardScreen(
                        uiState = walletState,
                        onCreateGiftCode = walletVm::createGiftCode,
                        onClaimGiftCode = walletVm::claimGiftCode,
                        onCancelGiftCode = walletVm::cancelGiftCode,
                        onClearNotices = walletVm::clearNotices,
                    )
                }
                composable(UserRoutes.LANGUAGE) {
                    LanguageSelectorScreen(
                        selectedCode = gateState.languageCode,
                        onSelect = { code ->
                            gateVm.selectLanguage(code)
                            navController.popBackStack()
                        },
                    )
                }

                userCommunityAndProfileRoutes(
                    navController = navController,
                    gateState = gateState,
                    homeState = homeState,
                    chatState = chatState,
                    communityState = communityState,
                    dailyState = dailyState,
                    gateVm = gateVm,
                    chatVm = chatVm,
                    communityVm = communityVm,
                    dailyVm = dailyVm,
                )
            }
        }
    }
}
