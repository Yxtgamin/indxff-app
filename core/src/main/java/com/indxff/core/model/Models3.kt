package com.indxff.core.model

data class ChatUser(
    val uid: String = "", val name: String = "Player", val pic: String = "",
    val online: Boolean = false, val lastSeen: Long = 0L,
)

/** user_chats/{me}/{other} */
data class ChatIndexEntry(
    val uid: String = "", val last: String = "", val ts: Long = 0L, val from: String = "",
    val unread: Int = 0, val muted: Boolean = false, val clearedAt: Long = 0L,
)

/** kind: "" (text), "img", "voice", "welcome". Media bytes live in chat_media/{mid}/d as a data: url. */
data class ChatMessage(
    val id: String = "", val f: String = "", val t: String = "", val ts: Long = 0L,
    val auto: Boolean = false, val kind: String = "", val mid: String = "",
    val dur: Int = 0, val w: Int = 0, val h: Int = 0,
) {
    val media: Boolean get() = mid.isNotEmpty()
}

data class Group(
    val id: String = "", val name: String = "", val desc: String = "",
    val type: String = "group", val vis: String = "public", val owner: String = "",
    val createdAt: Long = 0L, val ts: Long = 0L,
    val last: String = "", val lastBy: String = "", val lastName: String = "",
    val logo: String = "", val banned: Boolean = false,
) {
    val isChannel: Boolean get() = type == "channel"
}

/** user_groups/{me}/{gid} */
data class MyGroup(val gid: String = "", val joined: Long = 0L, val read: Long = 0L, val muted: Boolean = false)

data class GroupMember(val uid: String = "", val role: String = "member", val joined: Long = 0L)

data class GroupMsg(
    val id: String = "", val f: String = "", val n: String = "", val t: String = "", val ts: Long = 0L,
    val kind: String = "", val mid: String = "", val dur: Int = 0, val w: Int = 0, val h: Int = 0,
) {
    val media: Boolean get() = mid.isNotEmpty()
}

data class JoinRequest(val uid: String = "", val name: String = "", val ts: Long = 0L)
