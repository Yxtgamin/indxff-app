package com.indxff.core.data

/**
 * Single source of truth for Firebase Realtime Database node paths.
 * Preserves every existing node name discovered in update_user.html and update_admin.html,
 * plus the new Phase 5/6 Daily Tasks and Remote Config nodes.
 */
object FirebasePaths {
    // Core user & account nodes (HTML)
    const val USERS = "users"
    const val LEADERBOARD_PUBLIC = "leaderboard_public"
    const val DEVICE_LINKS = "device_links"
    const val PHONE_INDEX = "phone_index"
    const val DELETED_EMAILS = "deleted_emails"
    const val USER_REQUESTS = "user_requests"
    const val MOD_REPORTS = "mod_reports"

    // Wallet & virtual gift card nodes (HTML)
    const val TRANSACTIONS = "transactions"
    const val GIFT_CODES = "gift_codes"
    const val GIFT_IDX = "gift_idx"

    // Legacy payment nodes present in HTML (documented for database preservation only;
    // real-money deposits/UPI are not implemented in native virtual-points builds)
    const val USED_UTR = "used_utr"
    const val DEPOSIT_LOG = "deposit_log"
    const val AUTO_PAY = "Auto Pay"
    const val XNXANIKPAY = "XNXANIKPAY"

    // Tournament nodes (HTML)
    const val MATCHES = "matches"
    const val MATCH_PARTICIPANTS = "match_participants"
    const val MATCH_PROOFS = "match_proofs"
    const val CATEGORIES = "categories"
    const val BANNERS = "banners"
    const val HOME_RULES = "home_rules"
    const val INTRO_IMAGES = "intro_images"

    // Offers, promotions & notifications (HTML)
    const val OFFER_CLAIMS = "offer_claims"
    const val OFFER_PROOFS = "offer_proofs"
    const val PROMO_REQUESTS = "promo_requests"
    const val NOTIFICATIONS = "notifications"
    const val USER_NOTIFICATIONS = "user_notifications"

    // Chat, groups & store nodes (HTML)
    const val CHATS = "chats"
    const val USER_CHATS = "user_chats"
    const val CHAT_MEDIA = "chat_media"
    const val CHAT_READ = "chat_read"
    const val CHAT_TYPING = "chat_typing"
    const val CHAT_BLOCKS = "chat_blocks"
    const val GROUPS = "groups"
    const val GROUP_MEMBERS = "group_members"
    const val GROUP_MSGS = "group_msgs"
    const val GROUP_READS = "group_reads"
    const val GROUP_REQUESTS = "group_requests"
    const val USER_GROUPS = "user_groups"
    const val GROUP_STORE_SALES = "group_store_sales"
    const val FONT_FILES = "font_files"

    // Settings node (HTML)
    const val APP_SETTINGS = "app_settings"

    // New Daily Tasks nodes (Quiz + Rewarded / Rewarded Interstitial Ads)
    const val CONFIG_AD_TIERS = "config/ad_tiers"
    const val CONFIG_DAILY_QUIZ = "config/daily_quiz"
    const val QUIZ_QUESTIONS = "quiz_questions"
    const val DAILY_PROGRESS = "daily_progress"
    const val AD_REWARDS = "ad_rewards"
    const val AD_NONCES = "ad_nonces"

    // New Remote Config & Content Editor nodes (replaces unsafe HTML app_code/user_html)
    const val APP_CONFIG = "app_config"
    const val APP_CONFIG_HISTORY = "app_config_history"
    const val ADMOB_SETTINGS = "admob_settings"
    const val ADMIN_ACTIVITY_LOG = "admin_activity_log"

    fun user(uid: String) = "$USERS/$uid"
    fun userTransactions(uid: String) = "$TRANSACTIONS/$uid"
    fun giftCode(code: String) = "$GIFT_CODES/$code"
    fun giftIndex(uid: String) = "$GIFT_IDX/$uid"
    fun match(matchId: String) = "$MATCHES/$matchId"
    fun matchParticipants(matchId: String) = "$MATCH_PARTICIPANTS/$matchId"
    fun matchProofs(matchId: String) = "$MATCH_PROOFS/$matchId"
    fun userNotifications(uid: String) = "$USER_NOTIFICATIONS/$uid"
    fun userChats(uid: String) = "$USER_CHATS/$uid"
    fun chatMessages(chatId: String) = "$CHATS/$chatId/messages"
    fun userGroups(uid: String) = "$USER_GROUPS/$uid"
    fun groupMessages(groupId: String) = "$GROUP_MSGS/$groupId"
    fun dailyProgress(uid: String, dateKey: String) = "$DAILY_PROGRESS/$uid/$dateKey"
    fun adRewards(uid: String, dateKey: String) = "$AD_REWARDS/$uid/$dateKey"
    fun adNonce(uid: String, nonce: String) = "$AD_NONCES/$uid/$nonce"
}

/**
 * Planned Firebase Cloud Function identifiers implemented in later phases.
 */
object CloudFunctionNames {
    const val JOIN_MATCH = "joinMatch"
    const val GIFT_CREATE = "giftCreate"
    const val GIFT_CLAIM = "giftClaim"
    const val GIFT_CANCEL = "giftCancel"
    const val CLAIM_REFERRAL = "claimReferral"
    const val DISTRIBUTE_PRIZES = "distributePrizes"
    const val GET_DAILY_QUIZ = "getDailyQuiz"
    const val SUBMIT_QUIZ_ANSWER = "submitQuizAnswer"
    const val ISSUE_AD_NONCE = "issueAdNonce"
    const val AD_REWARD_CALLBACK = "adRewardCallback"
    const val CLAIM_BONUS_TASK = "claimBonusTask"
    const val SEND_ADMIN_PUSH = "sendAdminPush"
    const val PUBLISH_REMOTE_CONFIG = "publishRemoteConfig"
    const val ROLLBACK_REMOTE_CONFIG = "rollbackRemoteConfig"
}
