package com.indxff.core.model

import com.google.firebase.database.IgnoreExtraProperties
import com.google.firebase.database.PropertyName

enum class MatchPhase { UPCOMING, LIVE, COMPLETED, CANCELLED }

@IgnoreExtraProperties
data class Category(
    val id: String = "",
    val name: String = "",
    val image: String = "",
    val rules: String = "",
    val order: Int = 0,
    val enabled: Boolean = true,
)

@IgnoreExtraProperties
data class Banner(
    val id: String = "",
    val image: String = "",
    val link: String = "",
    val title: String = "",
    val order: Int = 0,
    val enabled: Boolean = true,
)

@IgnoreExtraProperties
data class ResultRow(
    val uid: String = "",
    val name: String = "",
    val rank: Int = 0,
    val kills: Int = 0,
    val prize: Double = 0.0,
)

@IgnoreExtraProperties
data class Match(
    val dbKey: String = "",
    val id: String = "",
    val title: String = "",
    val entry: Double = 0.0,
    @get:PropertyName("total_prize") @set:PropertyName("total_prize")
    var totalPrize: Double = 0.0,
    @get:PropertyName("per_kill") @set:PropertyName("per_kill")
    var perKill: Double = 0.0,
    val time: String = "",
    val timestamp: Long = 0L,
    val map: String = "",
    val total: Int = 0,
    val joined: Int = 0,
    val status: String = "",
    val gameMode: String = "",
    val categoryId: String = "",
    val categoryName: String = "",
    val type: String = "", // Solo | Duo | Squad
    val roomId: String = "",
    val roomPass: String = "",
    val rules: String = "",
    val assignedModUid: String = "",
    val prizesDistributed: Boolean = false,
    val results: List<ResultRow> = emptyList(),
) {
    val phase: MatchPhase
        get() {
            val normalized = status.lowercase()
            return when {
                normalized.contains("cancel") -> MatchPhase.CANCELLED
                normalized.contains("complet") ||
                    normalized.contains("result") ||
                    normalized.contains("finish") ||
                    normalized.contains("ended") -> MatchPhase.COMPLETED
                normalized.contains("live") ||
                    normalized.contains("ongoing") ||
                    normalized.contains("started") -> MatchPhase.LIVE
                else -> MatchPhase.UPCOMING
            }
        }

    val teamSize: Int
        get() = when {
            type.contains("squad", ignoreCase = true) -> 4
            type.contains("duo", ignoreCase = true) -> 2
            else -> 1
        }
}

@IgnoreExtraProperties
data class Participant(
    val key: String = "",
    val ign: String = "",
    val uid: String = "",
    val joinedBy: String = "",
    val slot: Int = 0,
    val joinedAt: Long = 0L,
)

@IgnoreExtraProperties
data class MatchProof(
    val id: String = "",
    val matchId: String = "",
    val uid: String = "",
    val imageUrl: String = "",
    val note: String = "",
    val status: String = "Pending",
    val createdAt: Long = 0L,
)

@IgnoreExtraProperties
data class HomeRule(
    val id: String = "",
    val title: String = "",
    val body: String = "",
    val order: Int = 0,
)
