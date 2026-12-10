package com.indxff.core.nav

/**
 * Navigation route contracts for INDxFF User App (com.indxff.user)
 * covering all audited update_user.html views plus Daily Tasks.
 */
object UserRoutes {
    const val SPLASH = "user/splash"
    const val INTRO = "user/intro"
    const val LANGUAGE = "user/language"
    const val LOGIN = "user/login"
    const val REGISTER = "user/register"
    const val VERIFY_EMAIL = "user/verify_email"
    const val FORGOT_PASSWORD = "user/forgot_password"

    // Main bottom-nav & core tournament routes
    const val HOME = "user/home"
    const val MATCHES_VIEW = "user/matches/{categoryId}"
    const val MATCH_DETAIL = "user/match_detail/{matchId}"
    const val MY_MATCHES = "user/my_matches"
    const val LEADERBOARD = "user/leaderboard"

    // Virtual wallet & gift card routes (non-redeemable virtual points only)
    const val WALLET = "user/wallet"
    const val HISTORY = "user/history"
    const val GIFT_CARD = "user/gift_card"

    // Daily tasks (Quiz + Rewarded / Rewarded Interstitial Ads)
    const val DAILY_TASKS = "user/daily_tasks"

    // Community, stores & extras
    const val OFFERS = "user/offers"
    const val PROMOTIONS = "user/promotions"
    const val CHAT = "user/chat"
    const val CHAT_ROOM = "user/chat_room/{peerUid}"
    const val GROUPS = "user/groups"
    const val GROUP_ROOM = "user/group_room/{groupId}"
    const val THEME_STORE = "user/theme_store"
    const val FONT_STORE = "user/font_store"
    const val GROUP_STORE = "user/group_store"
    const val REFER_EARN = "user/refer_earn"
    const val NOTIFICATIONS = "user/notifications"
    const val PROFILE = "user/profile"
    const val SETTINGS = "user/settings"
    const val RULES = "user/rules"
    const val CONTACT = "user/contact"
    const val MODERATOR = "user/moderator"

    // Status gates
    const val MAINTENANCE = "user/maintenance"
    const val UPDATE_REQUIRED = "user/update_required"
    const val SUSPENDED = "user/suspended"
    const val REMOVED = "user/removed"
    const val DEVICE_BLOCKED = "user/device_blocked"
}

/**
 * Navigation route contracts for INDxFF Admin App (com.indxff.admin)
 * covering all audited update_admin.html tabs plus Daily Tasks Manager
 * and Remote Config & Content Editor.
 */
object AdminRoutes {
    const val LOGIN = "admin/login"
    const val DASHBOARD = "admin/dashboard"
    const val USERS = "admin/users"
    const val ACTIVITY_LOG = "admin/activity_log"
    const val GIFT_CODES = "admin/gift_codes"
    const val TOURNAMENTS = "admin/tournaments"
    const val CATEGORIES = "admin/categories"
    const val RESULTS = "admin/results"
    const val BANNERS = "admin/banners"
    const val OFFERS = "admin/offers"
    const val PROMOTIONS = "admin/promotions"
    const val NOTIFICATIONS = "admin/notifications"
    const val GROUPS_MODERATION = "admin/groups"
    const val THEME_STORE = "admin/theme_store"
    const val FONT_STORE = "admin/font_store"
    const val GROUP_STORE = "admin/group_store"
    const val RULES_EDITOR = "admin/rules_editor"
    const val INTRO_EDITOR = "admin/intro_editor"
    const val SETTINGS = "admin/settings"
    const val BACKUP_RESTORE = "admin/backup_restore"
    const val DAILY_TASKS_MANAGER = "admin/daily_tasks_manager"
    const val REMOTE_CONFIG_EDITOR = "admin/remote_config_editor"
    const val ADMOB_SETTINGS = "admin/admob_settings"
}
