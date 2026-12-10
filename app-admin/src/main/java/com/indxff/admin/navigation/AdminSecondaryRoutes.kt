package com.indxff.admin.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.indxff.admin.ui.AdminActivityLogScreen
import com.indxff.admin.ui.AdminBackupScreen
import com.indxff.admin.ui.AdminBannersScreen
import com.indxff.admin.ui.AdminCategoriesScreen
import com.indxff.admin.ui.AdminGiftCodesScreen
import com.indxff.admin.ui.AdminGroupsModScreen
import com.indxff.admin.ui.AdminNotificationsScreen
import com.indxff.admin.ui.AdminOffersScreen
import com.indxff.admin.ui.AdminPromosScreen
import com.indxff.admin.ui.AdminResultsScreen
import com.indxff.admin.ui.AdminRulesAndIntroScreen
import com.indxff.admin.ui.AdminSettingsScreen
import com.indxff.admin.ui.AdminStoresScreen
import com.indxff.admin.vm.AdminCommunityUiState
import com.indxff.admin.vm.AdminCommunityViewModel
import com.indxff.admin.vm.AdminTournamentsUiState
import com.indxff.admin.vm.AdminTournamentsViewModel
import com.indxff.admin.vm.AdminUsersUiState
import com.indxff.admin.vm.AdminUsersViewModel
import com.indxff.core.nav.AdminRoutes

fun NavGraphBuilder.adminSecondaryRoutes(
    usersState: AdminUsersUiState,
    tourneyState: AdminTournamentsUiState,
    communityState: AdminCommunityUiState,
    usersVm: AdminUsersViewModel,
    tourneyVm: AdminTournamentsViewModel,
    communityVm: AdminCommunityViewModel,
    onOpenAdMobSettings: () -> Unit,
) {
    composable(AdminRoutes.ACTIVITY_LOG) {
        AdminActivityLogScreen(usersState, usersVm::resolveModReport, usersVm::resolveUserRequest)
    }
    composable(AdminRoutes.GIFT_CODES) {
        AdminGiftCodesScreen(usersState, usersVm::createGiftCodes, usersVm::cancelGiftCode)
    }
    composable(AdminRoutes.CATEGORIES) {
        AdminCategoriesScreen(tourneyState, tourneyVm::saveCategory, tourneyVm::deleteCategory)
    }
    composable(AdminRoutes.RESULTS) {
        AdminResultsScreen(tourneyState, tourneyVm::distributePrizes, tourneyVm::setProofStatus)
    }
    composable(AdminRoutes.BANNERS) {
        AdminBannersScreen(tourneyState, tourneyVm::saveBanner, tourneyVm::deleteBanner)
    }
    composable(AdminRoutes.OFFERS) {
        AdminOffersScreen(communityState, communityVm::saveOffer, communityVm::deleteOffer, communityVm::reviewOfferProof)
    }
    composable(AdminRoutes.PROMOTIONS) {
        AdminPromosScreen(communityState, communityVm::reviewPromo)
    }
    composable(AdminRoutes.NOTIFICATIONS) {
        AdminNotificationsScreen(communityState, communityVm::sendPush)
    }
    composable(AdminRoutes.GROUPS_MODERATION) {
        AdminGroupsModScreen(communityState, communityVm::setGroupBanned)
    }
    composable(AdminRoutes.THEME_STORE) {
        AdminStoresScreen(0, communityState, communityVm::saveThemePrice, communityVm::saveFontPrice, communityVm::saveGroupStoreItem)
    }
    composable(AdminRoutes.FONT_STORE) {
        AdminStoresScreen(1, communityState, communityVm::saveThemePrice, communityVm::saveFontPrice, communityVm::saveGroupStoreItem)
    }
    composable(AdminRoutes.GROUP_STORE) {
        AdminStoresScreen(2, communityState, communityVm::saveThemePrice, communityVm::saveFontPrice, communityVm::saveGroupStoreItem)
    }
    composable(AdminRoutes.RULES_EDITOR) {
        AdminRulesAndIntroScreen(0, tourneyState, communityState, tourneyVm::saveHomeRule, tourneyVm::deleteHomeRule, communityVm::savePageRule, communityVm::saveIntroImages)
    }
    composable(AdminRoutes.INTRO_EDITOR) {
        AdminRulesAndIntroScreen(1, tourneyState, communityState, tourneyVm::saveHomeRule, tourneyVm::deleteHomeRule, communityVm::savePageRule, communityVm::saveIntroImages)
    }
    composable(AdminRoutes.BACKUP_RESTORE) {
        AdminBackupScreen(communityState, communityVm::exportBackup)
    }
    composable(AdminRoutes.SETTINGS) {
        AdminSettingsScreen(communityState, communityVm::saveSettings, onOpenAdMobSettings)
    }
}
