package com.indxff.core.model

import com.google.firebase.database.IgnoreExtraProperties
import com.google.firebase.database.PropertyName

/**
 * Virtual points wallet balance summary.
 * All values represent non-redeemable virtual points only.
 */
data class VirtualBalanceSummary(
    val mainPoints: Double = 0.0,
    val winningPoints: Double = 0.0,
) {
    val totalPoints: Double get() = mainPoints + winningPoints
}

object TransactionTypes {
    const val MATCH_ENTRY = "Match Entry"
    const val MATCH_WINNING = "Match Winning"
    const val MATCH_REFUND = "Match Refund"
    const val GIFT_SENT = "Gift Sent"
    const val GIFT_RECEIVED = "Gift Received"
    const val GIFT_REFUND = "Gift Refund"
    const val THEME_PURCHASE = "Theme Purchase"
    const val FONT_PURCHASE = "Font Purchase"
    const val GROUP_STORE_PURCHASE = "Group Store Purchase"
    const val OFFER_REWARD = "Offer Reward"
    const val PROMO_REWARD = "Promo Reward"
    const val REFERRAL_BONUS = "Referral Bonus"
    const val AD_REWARD = "Ad Reward"
    const val QUIZ_REWARD = "Quiz Reward"
    const val DAILY_BONUS = "Daily Bonus"
    const val ADMIN_ADJUSTMENT = "Admin Adjustment"
}

@IgnoreExtraProperties
data class WalletTransaction(
    val id: String = "",
    val type: String = "",
    val method: String = "",
    val amount: Double = 0.0,
    val status: String = "Completed",
    val date: String = "",
    val trxId: String = "",
    val createdAt: Long = 0L,
) {
    val isCredit: Boolean
        get() {
            val normalized = type.lowercase()
            return listOf(
                "received",
                "refund",
                "bonus",
                "reward",
                "winning",
                "prize",
                "credit",
                "promo",
            ).any { normalized.contains(it) }
        }
}

@IgnoreExtraProperties
data class GiftCode(
    val code: String = "",
    val amount: Double = 0.0,
    val fromDep: Double = 0.0,
    val fromWin: Double = 0.0,
    val creator: String = "",
    val status: String = "active", // active | claimed | cancelled
    @get:PropertyName("claimed_by") @set:PropertyName("claimed_by")
    var claimedBy: String = "",
    @get:PropertyName("claimed_name") @set:PropertyName("claimed_name")
    var claimedName: String = "",
    val claimed: Boolean = false,
    val cancelled: Boolean = false,
    val createdAt: Long = 0L,
    val claimedAt: Long = 0L,
)
