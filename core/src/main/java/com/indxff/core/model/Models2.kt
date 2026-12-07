package com.indxff.core.model

/** Match as stored by the web admin: title, entry, total_prize, per_kill, time, timestamp, map, total, joined, status ... */
data class Match(
    val dbKey: String = "", val id: String = "", val title: String = "",
    val entry: Double = 0.0, val totalPrize: Double = 0.0, val perKill: Double = 0.0,
    val time: String = "", val timestamp: Long = 0L, val map: String = "",
    val total: Int = 0, val joined: Int = 0, val status: String = "",
    val gameMode: String = "", val categoryId: String = "", val categoryName: String = "",
    val type: String = "", val roomId: String = "", val roomPass: String = "",
    val rules: String = "", val results: List<ResultRow> = emptyList(),
) {
    val phase: MatchPhase
        get() {
            val s = status.lowercase()
            return when {
                s.contains("cancel") -> MatchPhase.CANCELLED
                s.contains("complet") || s.contains("result") || s.contains("finish") || s.contains("ended") -> MatchPhase.COMPLETED
                s.contains("live") || s.contains("ongoing") || s.contains("started") -> MatchPhase.LIVE
                else -> MatchPhase.UPCOMING
            }
        }
    /** Duo = 2 players, Squad = 4, otherwise 1. */
    val teamSize: Int
        get() = when {
            type.contains("squad", true) -> 4
            type.contains("duo", true) -> 2
            else -> 1
        }
}

enum class MatchPhase { UPCOMING, LIVE, COMPLETED, CANCELLED }

data class ResultRow(
    val uid: String = "", val name: String = "", val rank: Int = 0,
    val kills: Int = 0, val prize: Double = 0.0,
)

data class Participant(val key: String = "", val ign: String = "", val uid: String = "", val joinedBy: String = "")

data class JoinPlayer(val ign: String, val uid: String)

/** transactions/{uid}/{pushId} = { type, method, amount, status, date } */
data class WalletTransaction(
    val id: String = "", val type: String = "", val method: String = "",
    val amount: Double = 0.0, val status: String = "", val date: String = "",
) {
    val isCredit: Boolean
        get() {
            val t = type.lowercase()
            return listOf("received", "refund", "bonus", "reward", "winning", "prize", "deposit", "credit")
                .any { t.contains(it) }
        }
}

data class PaymentMethod(val id: String = "", val name: String = "", val enabled: Boolean = true)

data class Offer(
    val id: String = "", val title: String = "", val desc: String = "", val reward: Double = 0.0,
    val platform: String = "", val link: String = "", val domain: String = "",
    val active: Boolean = true, val expiresAt: Long = 0L, val createdAt: Long = 0L,
    val avatar: String = "", val byUid: String = "", val verify: Boolean = true,
    val words: List<String> = emptyList(), val rev: String = "",
) {
    /** One reward per user per offer version (same as claimKeyOf in the HTML). */
    val claimKey: String get() = if (rev.isNotEmpty()) "${id}_$rev" else id
    fun isLive(now: Long): Boolean = active && link.isNotEmpty() && !(expiresAt > 0 && expiresAt <= now)
}

data class AppNotification(
    val id: String = "", val title: String = "", val body: String = "",
    val date: String = "", val ts: Long = 0L, val personal: Boolean = false,
)

data class AppSettings(
    val loaded: Boolean = false,
    val maintenanceOn: Boolean = false, val maintenanceMessage: String = "",
    val appVersion: String = "", val updateNotice: String = "", val updateLink: String = "",
    val whatsappNumber: String = "", val supportLink: String = "", val howToJoinLink: String = "",
    val paymentMethods: List<PaymentMethod> = emptyList(),
    val minWithdraw: Double = 0.0, val maxWithdraw: Double = 0.0, val withdrawRules: String = "",
    val withdrawFirstMin: Double = 10.0, val withdrawNextMin: Double = 100.0,
    val introImages: List<String> = emptyList(),
    val offers: List<Offer> = emptyList(),
    val referralTarget: Int = 5, val referralReward: Double = 20.0,
    val features: AppFeatures = AppFeatures(),
)
