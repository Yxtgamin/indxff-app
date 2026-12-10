package com.indxff.core.model

import com.google.firebase.database.IgnoreExtraProperties

object QuestionType {
    const val MCQ = "MCQ"
    const val TYPED = "TYPED"
    const val MATH_AUTO = "MATH_AUTO"
}

@IgnoreExtraProperties
data class AdTier(
    val format: String = "REWARDED", // REWARDED | REWARDED_INTERSTITIAL
    val title: String = "",
    val description: String = "",
    val rewardPerAd: Double = 0.0,
    val dailyLimit: Int = 0,
    val cooldownSeconds: Int = 60,
    val enabled: Boolean = true,
)

@IgnoreExtraProperties
data class BonusTask(
    val id: String = "",
    val title: String = "",
    val adsRequired: Int = 0,
    val bonusPoints: Double = 0.0,
    val dailyLimit: Int = 1,
    val enabled: Boolean = true,
)

@IgnoreExtraProperties
data class AdTiersConfig(
    val high: AdTier = AdTier(
        format = "REWARDED",
        title = "Big Reward",
        description = "Watch a rewarded ad after completing your daily quiz.",
    ),
    val low: AdTier = AdTier(
        format = "REWARDED_INTERSTITIAL",
        title = "Small Reward",
        description = "Quick bonus points after quiz completion.",
    ),
    val maxAdsPerUserPerDay: Int = 10,
    val dailyBudgetCap: Double = 0.0,
    val quizBonus: Double = 0.0,
    val adCardsUnlocked: Int = 2,
    val bonusTasks: Map<String, BonusTask> = emptyMap(),
)

@IgnoreExtraProperties
data class DailyQuizConfig(
    val questionsPerDay: Int = 5,
    val mode: String = "RANDOM", // RANDOM | FIXED
    val fixedDate: String = "",
    val fixedIds: List<String> = emptyList(),
    val attemptsPerQuestion: Int = 2,
    val passRule: String = "ALL", // ALL | MIN
    val minCorrect: Int = 3,
    val quizReward: Double = 0.0,
    val mathMin: Int = 1,
    val mathMax: Int = 20,
)

/**
 * Sent to the user client. Never includes answer hashes or salts.
 */
@IgnoreExtraProperties
data class QuizQuestionPublic(
    val id: String = "",
    val text: String = "",
    val type: String = QuestionType.MCQ,
    val options: List<String> = emptyList(),
    val category: String = "",
    val difficulty: Int = 1,
)

/**
 * Admin & Cloud Functions model. Answers are verified server-side only.
 */
@IgnoreExtraProperties
data class QuizQuestionAdmin(
    val id: String = "",
    val text: String = "",
    val type: String = QuestionType.MCQ,
    val options: List<String> = emptyList(),
    val category: String = "",
    val difficulty: Int = 1,
    val enabled: Boolean = true,
    val explanation: String = "",
    val answerHashes: List<String> = emptyList(),
    val salt: String = "",
    val createdAt: Long = 0L,
)

@IgnoreExtraProperties
data class DailyProgress(
    val dateKey: String = "", // Asia/Kolkata YYYY-MM-DD
    val quizDone: Boolean = false,
    val correct: Int = 0,
    val answered: Int = 0,
    val pointsToday: Double = 0.0,
    val adsToday: Int = 0,
    val highAdsToday: Int = 0,
    val lowAdsToday: Int = 0,
    val lastAdAt: Long = 0L,
    val blocked: Boolean = false,
)

@IgnoreExtraProperties
data class AdRewardLogEntry(
    val id: String = "",
    val uid: String = "",
    val tier: String = "",
    val points: Double = 0.0,
    val nonce: String = "",
    val verified: Boolean = false,
    val createdAt: Long = 0L,
)
