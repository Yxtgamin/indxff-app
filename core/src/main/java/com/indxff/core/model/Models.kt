package com.indxff.core.model

import com.google.firebase.database.IgnoreExtraProperties

/* Every field has a default so Firebase can build the objects. Phase 2 aligns remaining names with user.html. */

@IgnoreExtraProperties
data class UserProfile(
    val uid: String = "", val name: String = "", val email: String = "", val phone: String = "",
    val photo: String = "",
    val deposit: Double = 0.0,   // Main Balance
    val winning: Double = 0.0,   // withdrawable
    val role: String = "user",   // user | moderator | admin
    val banned: Boolean = false, val bannedUntil: Long = 0L, val banReason: String = "", val banDuration: String = "",
    val referralCode: String = "", val language: String = "en",
    val referCount: Int = 0, val referConsumed: Int = -1, val rewardClaimed: Boolean = false,
    val createdAt: Long = 0L, val lastSeen: Long = 0L,
)

@IgnoreExtraProperties
data class Category(
    val id: String = "", val name: String = "", val image: String = "",
    val rules: String = "", val order: Int = 0, val enabled: Boolean = true,
)

@IgnoreExtraProperties
data class Banner(
    val id: String = "", val image: String = "", val link: String = "",
    val order: Int = 0, val enabled: Boolean = true,
)

object TransactionTypes {
    const val WITHDRAW = "Withdraw"
    const val GIFT_SENT = "Gift Sent"
    const val GIFT_RECEIVED = "Gift Received"
    const val GIFT_REFUND = "Gift Refund"
    const val THEME_PURCHASE = "Theme Purchase"
    const val AD_REWARD = "Ad Reward"
    const val QUIZ_REWARD = "Quiz Reward"
}

@IgnoreExtraProperties
data class GiftCode(
    val code: String = "", val amount: Double = 0.0,
    val fromDep: Double = 0.0, val fromWin: Double = 0.0,
    val creator: String = "", val claimedBy: String = "",
    val claimed: Boolean = false, val cancelled: Boolean = false, val createdAt: Long = 0L,
)

// ---------- Daily Tasks (new) ----------

@IgnoreExtraProperties
data class AdTier(
    val format: String = "REWARDED", // REWARDED | REWARDED_INTERSTITIAL
    val title: String = "", val description: String = "",
    val rewardPerAd: Double = 0.0, val dailyLimit: Int = 0,
    val cooldownSeconds: Int = 0, val enabled: Boolean = true,
)

@IgnoreExtraProperties
data class BonusTask(
    val id: String = "", val title: String = "", val adsRequired: Int = 0,
    val bonus: Double = 0.0, val dailyLimit: Int = 1, val enabled: Boolean = true,
)

@IgnoreExtraProperties
data class AdTiersConfig(
    val high: AdTier = AdTier(format = "REWARDED", title = "Big reward"),
    val low: AdTier = AdTier(format = "REWARDED_INTERSTITIAL", title = "Small reward"),
    val maxAdsPerUserPerDay: Int = 10,
    val dailyBudgetCap: Double = 0.0, // 0 = Functions pay nothing until admin sets a cap
    val quizBonus: Double = 0.0,
    val adCardsUnlocked: Int = 2,     // 2..3
    val bonusTasks: Map<String, BonusTask> = emptyMap(),
)

@IgnoreExtraProperties
data class DailyQuizConfig(
    val questionsPerDay: Int = 5,
    val mode: String = "RANDOM", // RANDOM | FIXED
    val fixedDate: String = "", val fixedIds: List<String> = emptyList(),
    val attemptsPerQuestion: Int = 2,
    val passRule: String = "ALL", // ALL | MIN
    val minCorrect: Int = 3, val quizReward: Double = 0.0,
    val mathMin: Int = 1, val mathMax: Int = 20,
)

object QuestionType {
    const val MCQ = "MCQ"
    const val TYPED = "TYPED"
    const val MATH_AUTO = "MATH_AUTO"
}

/** What the PLAYER receives: never contains the answer or its hash. */
@IgnoreExtraProperties
data class QuizQuestionPublic(
    val id: String = "", val text: String = "", val type: String = QuestionType.MCQ,
    val options: List<String> = emptyList(), val category: String = "", val difficulty: Int = 1,
)

/** Admin/Functions only. answerHashes = SHA-256(salt + normalized answer). */
@IgnoreExtraProperties
data class QuizQuestionAdmin(
    val id: String = "", val text: String = "", val type: String = QuestionType.MCQ,
    val options: List<String> = emptyList(), val category: String = "", val difficulty: Int = 1,
    val enabled: Boolean = true, val explanation: String = "",
    val answerHashes: List<String> = emptyList(), val salt: String = "", val createdAt: Long = 0L,
)

@IgnoreExtraProperties
data class DailyProgress(
    val quizDone: Boolean = false, val correct: Int = 0, val answered: Int = 0,
    val coinsToday: Double = 0.0, val adsToday: Int = 0, val blocked: Boolean = false,
)

@IgnoreExtraProperties
data class AppFeatures(
    val withdrawEnabled: Boolean = true, val giftCardEnabled: Boolean = true,
    val chatEnabled: Boolean = true, val dailyTasksEnabled: Boolean = true,
)
