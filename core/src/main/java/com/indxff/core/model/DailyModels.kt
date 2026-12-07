package com.indxff.core.model

/** daily_progress/{uid}/{yyyy-MM-dd}: everything the player needs to see about today. */
data class DailyState(
    val qIds: List<String> = emptyList(),
    val attempts: Map<String, Int> = emptyMap(),
    val solved: Set<String> = emptySet(),
    val quizDone: Boolean = false, val quizPassed: Boolean = false,
    val correct: Int = 0, val answered: Int = 0,
    val coinsToday: Double = 0.0, val adsToday: Int = 0,
    val highToday: Int = 0, val lowToday: Int = 0,
    val lastHighAt: Long = 0L, val lastLowAt: Long = 0L,
    val bonusClaimed: Map<String, Int> = emptyMap(),
)

data class AnswerResult(
    val correct: Boolean, val attemptsLeft: Int, val done: Boolean,
    val passed: Boolean, val reward: Double,
)

data class RewardEntry(val id: String, val tier: String, val amount: Double, val ts: Long)

/** config/admob, written by the admin app. testMode = Google test ads (safe, default). appId is only informational:
 *  the AdMob App ID itself must be inside the APK (build setting ADMOB_APP_ID). */
data class AdMobConfig(
    val appId: String = "",
    val rewardedIds: List<String> = emptyList(),
    val interstitialIds: List<String> = emptyList(),
    val testMode: Boolean = true,
)
