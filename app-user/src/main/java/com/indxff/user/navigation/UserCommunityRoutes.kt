package com.indxff.user.navigation

import android.app.Activity
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.indxff.core.nav.UserRoutes
import com.indxff.user.ui.chat.ChatHubScreen
import com.indxff.user.ui.chat.DirectChatRoomScreen
import com.indxff.user.ui.chat.GroupRoomScreen
import com.indxff.user.ui.community.NotificationsScreen
import com.indxff.user.ui.community.OffersScreen
import com.indxff.user.ui.community.PromotionsScreen
import com.indxff.user.ui.community.ReferEarnScreen
import com.indxff.user.ui.dailytasks.DailyTasksScreen
import com.indxff.user.ui.profile.ContactSupportScreen
import com.indxff.user.ui.profile.ModeratorToolsScreen
import com.indxff.user.ui.profile.ProfileScreen
import com.indxff.user.ui.profile.RulesPagesScreen
import com.indxff.user.ui.profile.SettingsScreen
import com.indxff.user.ui.store.FontStoreScreen
import com.indxff.user.ui.store.GroupStoreScreen
import com.indxff.user.ui.store.ThemeStoreScreen
import com.indxff.user.vm.AppGateUiState
import com.indxff.user.vm.AppGateViewModel
import com.indxff.user.vm.ChatAndGroupUiState
import com.indxff.user.vm.ChatAndGroupViewModel
import com.indxff.user.vm.CommunityAndStoreUiState
import com.indxff.user.vm.CommunityAndStoreViewModel
import com.indxff.user.vm.DailyTasksUiState
import com.indxff.user.vm.DailyTasksViewModel
import com.indxff.user.vm.HomeAndMatchUiState

fun NavGraphBuilder.userCommunityAndProfileRoutes(
    navController: NavHostController,
    gateState: AppGateUiState,
    homeState: HomeAndMatchUiState,
    chatState: ChatAndGroupUiState,
    communityState: CommunityAndStoreUiState,
    dailyState: DailyTasksUiState,
    gateVm: AppGateViewModel,
    chatVm: ChatAndGroupViewModel,
    communityVm: CommunityAndStoreViewModel,
    dailyVm: DailyTasksViewModel,
) {
    val myUid = gateState.firebaseUser?.uid.orEmpty()
    val myName = gateState.profile?.displayName ?: "Player"

    composable(UserRoutes.CHAT) {
        ChatHubScreen(
            uiState = chatState,
            myDisplayName = myName,
            onOpenDirectChat = { peerUid -> navController.navigate("user/chat_room/$peerUid") },
            onOpenGroupRoom = { gid -> navController.navigate("user/group_room/$gid") },
            onCreateGroup = chatVm::createGroup,
            onJoinGroup = chatVm::joinGroup,
            onOpenGroupStore = { navController.navigate(UserRoutes.GROUP_STORE) },
        )
    }

    composable(UserRoutes.GROUPS) {
        ChatHubScreen(
            uiState = chatState,
            myDisplayName = myName,
            onOpenDirectChat = { peerUid -> navController.navigate("user/chat_room/$peerUid") },
            onOpenGroupRoom = { gid -> navController.navigate("user/group_room/$gid") },
            onCreateGroup = chatVm::createGroup,
            onJoinGroup = chatVm::joinGroup,
            onOpenGroupStore = { navController.navigate(UserRoutes.GROUP_STORE) },
        )
    }

    composable(
        route = UserRoutes.CHAT_ROOM,
        arguments = listOf(navArgument("peerUid") { type = NavType.StringType }),
    ) { entry ->
        val peerUid = entry.arguments?.getString("peerUid").orEmpty()
        DirectChatRoomScreen(
            peerUid = peerUid,
            myUid = myUid,
            uiState = chatState,
            onOpenChat = chatVm::openDirectChat,
            onSendText = chatVm::sendDirectText,
            onSendTyping = chatVm::sendTypingPing,
            onSendImageUri = chatVm::sendDirectImageUri,
            onToggleVoiceRecord = { chatVm.toggleVoiceRecording(isGroup = false, senderName = myName) },
            onTogglePlayVoice = chatVm::togglePlayVoice,
            onToggleReaction = { msgId, emoji -> chatVm.toggleReaction(isGroup = false, msgId, emoji) },
            onToggleMute = chatVm::toggleMuteActivePeer,
            onToggleBlock = chatVm::toggleBlockActivePeer,
            onReportPeer = { reason -> chatVm.reportUser(peerUid, reason) },
        )
    }

    composable(
        route = UserRoutes.GROUP_ROOM,
        arguments = listOf(navArgument("groupId") { type = NavType.StringType }),
    ) { entry ->
        val gid = entry.arguments?.getString("groupId").orEmpty()
        GroupRoomScreen(
            groupId = gid,
            myUid = myUid,
            uiState = chatState,
            onOpenGroup = chatVm::openGroupRoom,
            onSendText = { txt -> chatVm.sendGroupText(txt, myName) },
            onSendImageUri = { uri -> chatVm.sendGroupImageUri(uri, myName) },
            onToggleVoiceRecord = { chatVm.toggleVoiceRecording(isGroup = true, senderName = myName) },
            onTogglePlayVoice = chatVm::togglePlayVoice,
            onToggleReaction = { msgId, emoji -> chatVm.toggleReaction(isGroup = true, msgId, emoji) },
            onResolveRequest = chatVm::resolveJoinRequest,
        )
    }

    composable(UserRoutes.THEME_STORE) {
        ThemeStoreScreen(
            activeThemeId = gateState.profile?.themeId ?: "ocean",
            uiState = communityState,
            onApplyTheme = communityVm::applyTheme,
        )
    }

    composable(UserRoutes.FONT_STORE) {
        FontStoreScreen(
            activeFontId = gateState.profile?.fontId.orEmpty(),
            uiState = communityState,
            onApplyFont = communityVm::applyFont,
        )
    }

    composable(UserRoutes.GROUP_STORE) {
        GroupStoreScreen(
            myUid = myUid,
            groups = chatState.groups,
            uiState = communityState,
            onApplyToGroup = chatVm::applyGroupWelcomeDesign,
        )
    }

    composable(UserRoutes.OFFERS) {
        OffersScreen(
            uiState = communityState,
            onSubmitProof = communityVm::submitOfferProof,
            onClearNotices = communityVm::clearNotices,
        )
    }

    composable(UserRoutes.PROMOTIONS) {
        PromotionsScreen(
            uiState = communityState,
            onSubmitPromotion = communityVm::submitPromotion,
        )
    }

    composable(UserRoutes.REFER_EARN) {
        ReferEarnScreen(
            profile = gateState.profile,
            settings = gateState.settings,
            uiState = communityState,
            onClaimBonus = communityVm::claimReferralBonus,
        )
    }

    composable(UserRoutes.NOTIFICATIONS) {
        NotificationsScreen(uiState = communityState)
    }

    composable(UserRoutes.PROFILE) {
        ProfileScreen(
            profile = gateState.profile,
            uiState = communityState,
            onUpdateProfile = communityVm::updateProfile,
            onNavigate = { route -> navController.navigate(route) { launchSingleTop = true } },
        )
    }

    composable(UserRoutes.DAILY_TASKS) {
        DailyTasksScreen(
            uiState = dailyState,
            onSyncConsent = dailyVm::syncConsentAndInitAds,
            onOpenPrivacyOptions = dailyVm::openPrivacyOptions,
            onSubmitQuizAnswer = dailyVm::submitQuizAnswer,
            onNextQuestion = dailyVm::advanceToNextQuestion,
            onRetryLoadQuiz = dailyVm::loadDailyQuiz,
            onWatchAdTier = dailyVm::watchAdTier,
            onClaimBonusTask = dailyVm::claimBonusTask,
        )
    }

    composable(UserRoutes.SETTINGS) {
        val activity = LocalContext.current as? Activity
        SettingsScreen(
            darkTheme = gateState.darkTheme,
            languageCode = gateState.languageCode,
            privacyOptionsRequired = dailyState.adAvailability.privacyOptionsRequired,
            onToggleDarkTheme = gateVm::toggleDarkTheme,
            onOpenLanguageSelector = { navController.navigate(UserRoutes.LANGUAGE) },
            onOpenPrivacyOptions = { if (activity != null) dailyVm.openPrivacyOptions(activity) },
            onRequestDeleteAccount = gateVm::requestAccountDeletion,
        )
    }

    composable(UserRoutes.RULES) {
        RulesPagesScreen(settings = gateState.settings, homeRules = homeState.homeRules)
    }

    composable(UserRoutes.CONTACT) {
        ContactSupportScreen(settings = gateState.settings)
    }

    composable(UserRoutes.MODERATOR) {
        ModeratorToolsScreen(uiState = communityState)
    }
}
