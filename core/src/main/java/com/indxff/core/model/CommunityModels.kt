package com.indxff.core.model

import com.google.firebase.database.IgnoreExtraProperties

@IgnoreExtraProperties
data class ChatUser(
    val uid: String = "",
    val name: String = "Player",
    val pic: String = "",
    val online: Boolean = false,
    val lastSeen: Long = 0L,
)

@IgnoreExtraProperties
data class ChatIndexEntry(
    val uid: String = "",
    val last: String = "",
    val ts: Long = 0L,
    val from: String = "",
    val unread: Int = 0,
    val muted: Boolean = false,
    val clearedAt: Long = 0L,
)

@IgnoreExtraProperties
data class ChatMessage(
    val id: String = "",
    val f: String = "",
    val t: String = "",
    val ts: Long = 0L,
    val auto: Boolean = false,
    val kind: String = "", // "" | img | voice | welcome
    val mid: String = "",
    val dur: Int = 0,
    val w: Int = 0,
    val h: Int = 0,
    val r: Map<String, String> = emptyMap(),
) {
    val hasMedia: Boolean get() = mid.isNotEmpty()
}

@IgnoreExtraProperties
data class Group(
    val id: String = "",
    val name: String = "",
    val desc: String = "",
    val type: String = "group", // group | channel
    val vis: String = "public", // public | private
    val owner: String = "",
    val createdAt: Long = 0L,
    val ts: Long = 0L,
    val last: String = "",
    val lastBy: String = "",
    val lastName: String = "",
    val logo: String = "",
    val welcomeDesign: String = "",
    val banned: Boolean = false,
) {
    val isChannel: Boolean get() = type == "channel"
}

@IgnoreExtraProperties
data class MyGroup(
    val gid: String = "",
    val joined: Long = 0L,
    val read: Long = 0L,
    val muted: Boolean = false,
)

@IgnoreExtraProperties
data class GroupMember(
    val uid: String = "",
    val role: String = "member", // owner | admin | mod | member
    val joined: Long = 0L,
    val restrictedUntil: Long = 0L,
)

@IgnoreExtraProperties
data class GroupMsg(
    val id: String = "",
    val f: String = "",
    val n: String = "",
    val t: String = "",
    val ts: Long = 0L,
    val kind: String = "",
    val mid: String = "",
    val dur: Int = 0,
    val w: Int = 0,
    val h: Int = 0,
    val r: Map<String, String> = emptyMap(),
) {
    val hasMedia: Boolean get() = mid.isNotEmpty()
}

@IgnoreExtraProperties
data class JoinRequest(
    val uid: String = "",
    val name: String = "",
    val ts: Long = 0L,
)

@IgnoreExtraProperties
data class Offer(
    val id: String = "",
    val title: String = "",
    val desc: String = "",
    val reward: Double = 0.0,
    val platform: String = "",
    val link: String = "",
    val domain: String = "",
    val active: Boolean = true,
    val expiresAt: Long = 0L,
    val createdAt: Long = 0L,
    val avatar: String = "",
    val byUid: String = "",
    val verify: Boolean = true,
    val words: List<String> = emptyList(),
    val rev: String = "",
) {
    val claimKey: String get() = if (rev.isNotEmpty()) "${id}_$rev" else id
    fun isLive(nowMillis: Long): Boolean =
        active && link.isNotEmpty() && !(expiresAt > 0L && expiresAt <= nowMillis)
}

@IgnoreExtraProperties
data class OfferProof(
    val id: String = "",
    val offerId: String = "",
    val uid: String = "",
    val imageUrl: String = "",
    val note: String = "",
    val status: String = "Pending",
    val createdAt: Long = 0L,
)

@IgnoreExtraProperties
data class PromoRequest(
    val id: String = "",
    val uid: String = "",
    val platform: String = "",
    val link: String = "",
    val targetClicks: Int = 0,
    val costPoints: Double = 0.0,
    val status: String = "Pending", // Pending | Approved | Rejected
    val createdAt: Long = 0L,
)

@IgnoreExtraProperties
data class AppNotification(
    val id: String = "",
    val title: String = "",
    val body: String = "",
    val date: String = "",
    val ts: Long = 0L,
    val personal: Boolean = false,
)
