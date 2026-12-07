package com.indxff.core.data

import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.Transaction
import com.indxff.core.model.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/** Direct messages and groups. Same paths and fields as the web app (text messages; media/voice come next). */
class ChatRepository(private val db: FirebaseDatabase = FirebaseDatabase.getInstance()) {

    fun cid(a: String, b: String) = listOf(a, b).sorted().joinToString("_")

    private fun now() = System.currentTimeMillis()

    // ------------------------------------------------------------ people
    private fun userOf(s: DataSnapshot): ChatUser {
        val seen = s.num("lastSeen").toLong()
        val pic = s.str("profile_pic", "photo")
        return ChatUser(
            uid = s.key ?: "",
            name = s.str("username", "name").ifEmpty { "Player" },
            pic = if (pic.startsWith("data:image/") || pic.startsWith("http", ignoreCase = true)) pic else "",
            online = s.flag("online") && now() - seen < 6 * 60 * 1000,
            lastSeen = seen,
        )
    }

    fun user(uid: String): Flow<ChatUser> = db.getReference("users/$uid").snapshots().map(::userOf)

    suspend fun userOnce(uid: String): ChatUser? =
        runCatching { userOf(db.getReference("users/$uid").get().await()) }.getOrNull()

    /** Name search (needs ".indexOn": "username" on /users, see the rules in Phase 6). */
    suspend fun search(q: String, me: String): List<ChatUser> = runCatching {
        db.getReference("users").orderByChild("username").startAt(q).endAt(q + "\uf8ff").limitToFirst(20)
            .get().await().children.filter { it.key != me }.map(::userOf)
    }.getOrDefault(emptyList())

    // ------------------------------------------------------------ direct chats
    fun index(me: String): Flow<List<ChatIndexEntry>> = db.getReference("user_chats/$me").snapshots().map { s ->
        s.children.map {
            ChatIndexEntry(it.key ?: "", it.str("last"), it.num("ts").toLong(), it.str("from"),
                it.num("unread").toInt(), it.flag("muted"), it.num("clearedAt").toLong())
        }.sortedByDescending { it.ts }
    }

    fun blocked(me: String): Flow<Set<String>> =
        db.getReference("chat_blocks/$me").snapshots().map { s -> s.children.mapNotNull { it.key }.toSet() }

    fun messages(me: String, other: String): Flow<List<ChatMessage>> =
        db.getReference("chats/${cid(me, other)}/messages").limitToLast(80).snapshots().map { s ->
            s.children.map {
                ChatMessage(it.key ?: "", it.str("f"), it.str("t"), it.num("ts").toLong(), it.flag("auto"), it.str("k"), it.str("mid"), it.num("dur").toInt(), it.num("w").toInt(), it.num("h").toInt())
            }
        }

    suspend fun send(me: String, other: String, text: String): Result<Unit> = runCatching {
        val t = text.trim()
        if (t.isEmpty()) return@runCatching
        if (db.getReference("chat_blocks/$other/$me").get().await().exists()) error("You can't message this player")
        val ts = now()
        val last = t.take(80)
        db.getReference("chats/${cid(me, other)}/messages").push().setValue(mapOf("f" to me, "t" to t, "ts" to ts)).await()
        db.getReference("user_chats/$me/$other").updateChildren(mapOf("last" to last, "ts" to ts, "from" to me, "unread" to 0)).await()
        db.getReference("user_chats/$other/$me").updateChildren(mapOf("last" to last, "ts" to ts, "from" to me)).await()
        db.getReference("user_chats/$other/$me/unread").txnAwait { d ->
            d.value = ((d.value as? Number)?.toLong() ?: 0L) + 1L
            Transaction.success(d)
        }
        Unit
    }

    suspend fun markRead(me: String, other: String, hadUnread: Boolean) {
        runCatching {
            if (hadUnread) db.getReference("user_chats/$me/$other").updateChildren(mapOf("unread" to 0)).await()
            db.getReference("chat_read/${cid(me, other)}/$me").setValue(now()).await()
        }
    }

    suspend fun deleteMessage(me: String, other: String, id: String): Result<Unit> = runCatching {
        db.getReference("chats/${cid(me, other)}/messages/$id").removeValue().await(); Unit
    }

    suspend fun setMuted(me: String, other: String, muted: Boolean): Result<Unit> = runCatching {
        db.getReference("user_chats/$me/$other").updateChildren(mapOf<String, Any?>("muted" to if (muted) true else null)).await(); Unit
    }

    suspend fun clearChat(me: String, other: String): Result<Unit> = runCatching {
        db.getReference("user_chats/$me/$other").updateChildren(
            mapOf<String, Any?>("last" to null, "ts" to null, "from" to null, "unread" to 0, "clearedAt" to now())
        ).await(); Unit
    }

    suspend fun setBlocked(me: String, other: String, blocked: Boolean): Result<Unit> = runCatching {
        val r = db.getReference("chat_blocks/$me/$other")
        if (blocked) r.setValue(true).await() else r.removeValue().await()
        Unit
    }

    // ------------------------------------------------------------ groups
    fun groups(): Flow<List<Group>> = db.getReference("groups").snapshots().map { s ->
        s.children.map { g ->
            Group(g.key ?: "", g.str("name"), g.str("desc"), g.str("type").ifEmpty { "group" }, g.str("vis").ifEmpty { "public" },
                g.str("owner"), g.num("createdAt").toLong(), g.num("ts").toLong(), g.str("last"), g.str("lastBy"),
                g.str("lastName"), g.str("logo"), g.child("banned").exists())
        }.sortedByDescending { it.ts }
    }

    fun myGroups(me: String): Flow<Map<String, MyGroup>> = db.getReference("user_groups/$me").snapshots().map { s ->
        s.children.associate { (it.key ?: "") to MyGroup(it.key ?: "", it.num("joined").toLong(), it.num("read").toLong(), it.flag("muted")) }
    }

    fun myRequests(me: String): Flow<Set<String>> =
        db.getReference("user_requests/$me").snapshots().map { s -> s.children.mapNotNull { it.key }.toSet() }

    fun groupMessages(gid: String): Flow<List<GroupMsg>> =
        db.getReference("group_msgs/$gid").limitToLast(100).snapshots().map { s ->
            s.children.map { GroupMsg(it.key ?: "", it.str("f"), it.str("n"), it.str("t"), it.num("ts").toLong(), it.str("k"), it.str("mid"), it.num("dur").toInt(), it.num("w").toInt(), it.num("h").toInt()) }
        }

    fun members(gid: String): Flow<List<GroupMember>> = db.getReference("group_members/$gid").snapshots().map { s ->
        s.children.map { GroupMember(it.key ?: "", it.str("role").ifEmpty { "member" }, it.num("joined").toLong()) }
    }

    fun requests(gid: String): Flow<List<JoinRequest>> = db.getReference("group_requests/$gid").snapshots().map { s ->
        s.children.map { JoinRequest(it.key ?: "", it.str("name"), it.num("ts").toLong()) }.sortedBy { it.ts }
    }

    suspend fun createGroup(me: String, name: String, desc: String, type: String, vis: String): Result<String> = runCatching {
        val n = name.replace(Regex("\\s+"), " ").trim()
        if (n.length < 3) error("Name must be at least 3 letters")
        val ref = db.getReference("groups").push()
        val id = ref.key ?: error("Could not create")
        val ts = now()
        ref.setValue(mapOf("name" to n, "desc" to desc.trim().take(120), "type" to type, "vis" to vis, "owner" to me,
            "createdAt" to ts, "ts" to ts, "last" to "", "lastBy" to "", "lastName" to "")).await()
        db.getReference("group_members/$id/$me").setValue(mapOf("role" to "owner", "joined" to ts)).await()
        db.getReference("user_groups/$me/$id").setValue(mapOf("joined" to ts, "read" to ts)).await()
        id
    }

    suspend fun joinPublic(me: String, gid: String): Result<Unit> = runCatching {
        val ts = now()
        db.getReference("group_members/$gid/$me").setValue(mapOf("role" to "member", "joined" to ts)).await()
        db.getReference("user_groups/$me/$gid").setValue(mapOf("joined" to ts, "read" to ts)).await()
        Unit
    }

    suspend fun requestJoin(me: String, myName: String, gid: String): Result<Unit> = runCatching {
        val ts = now()
        db.reference.updateChildren(mapOf<String, Any?>(
            "group_requests/$gid/$me" to mapOf("name" to myName, "ts" to ts), "user_requests/$me/$gid" to ts,
        )).await(); Unit
    }

    suspend fun cancelRequest(me: String, gid: String): Result<Unit> = runCatching {
        db.reference.updateChildren(mapOf<String, Any?>("group_requests/$gid/$me" to null, "user_requests/$me/$gid" to null)).await(); Unit
    }

    suspend fun acceptRequest(gid: String, uid: String): Result<Unit> = runCatching {
        val ts = now()
        db.getReference("group_members/$gid/$uid").setValue(mapOf("role" to "member", "joined" to ts)).await()
        db.getReference("user_groups/$uid/$gid").setValue(mapOf("joined" to ts, "read" to ts)).await()
        db.reference.updateChildren(mapOf<String, Any?>("group_requests/$gid/$uid" to null, "user_requests/$uid/$gid" to null)).await()
        Unit
    }

    suspend fun declineRequest(gid: String, uid: String): Result<Unit> = cancelRequest(uid, gid)

    suspend fun leave(me: String, gid: String): Result<Unit> = runCatching {
        db.getReference("group_members/$gid/$me").removeValue().await()
        db.getReference("user_groups/$me/$gid").removeValue().await(); Unit
    }

    suspend fun removeMember(gid: String, uid: String): Result<Unit> = leave(uid, gid)

    suspend fun setRole(gid: String, uid: String, role: String): Result<Unit> = runCatching {
        db.getReference("group_members/$gid/$uid").updateChildren(mapOf("role" to role)).await(); Unit
    }

    suspend fun deleteGroup(gid: String): Result<Unit> = runCatching {
        val members = db.getReference("group_members/$gid").get().await().children.mapNotNull { it.key }
        members.forEach { runCatching { db.getReference("user_groups/$it/$gid").removeValue().await() } }
        db.getReference("group_msgs/$gid").removeValue().await()
        db.getReference("group_members/$gid").removeValue().await()
        db.getReference("group_requests/$gid").removeValue().await()
        db.getReference("groups/$gid").removeValue().await()
        Unit
    }

    suspend fun sendGroup(me: String, myName: String, gid: String, text: String): Result<Unit> = runCatching {
        val t = text.trim()
        if (t.isEmpty()) return@runCatching
        val ts = now()
        db.getReference("group_msgs/$gid").push().setValue(mapOf("f" to me, "n" to myName, "t" to t, "ts" to ts)).await()
        db.getReference("groups/$gid").updateChildren(mapOf("last" to t.take(80), "ts" to ts, "lastBy" to me, "lastName" to myName)).await()
        db.getReference("user_groups/$me/$gid").updateChildren(mapOf("read" to ts)).await()
        Unit
    }

    suspend fun deleteGroupMessage(gid: String, id: String): Result<Unit> = runCatching {
        db.getReference("group_msgs/$gid/$id").removeValue().await(); Unit
    }

    suspend fun markGroupRead(me: String, gid: String) {
        runCatching { db.getReference("user_groups/$me/$gid").updateChildren(mapOf("read" to now())).await() }
    }

    suspend fun setGroupMuted(me: String, gid: String, muted: Boolean): Result<Unit> = runCatching {
        db.getReference("user_groups/$me/$gid").updateChildren(mapOf<String, Any?>("muted" to if (muted) true else null)).await(); Unit
    }

    // ------------------------------------------------------------ media, typing, reports (3C-2)

    /** Same format as the web app: chat_media/{id} = {d, by, ts}; message = {f, ts, k, mid, t:"", w,h | dur}. */
    suspend fun sendMedia(
        me: String, myName: String, target: String, isGroup: Boolean,
        kind: String, dataUrl: String, dur: Int = 0, w: Int = 0, h: Int = 0,
    ): Result<Unit> = runCatching {
        if (dataUrl.length > (if (kind == "img") 450000 else 520000)) error(if (kind == "img") "This photo is too big" else "This voice message is too long")
        if (!isGroup && db.getReference("chat_blocks/$target/$me").get().await().exists()) error("You can't message this player")
        val ts = now()
        val mr = db.getReference("chat_media").push()
        val mid = mr.key ?: error("Could not send")
        mr.setValue(mapOf("d" to dataUrl, "by" to me, "ts" to ts)).await()
        val body = mutableMapOf<String, Any>("k" to kind, "mid" to mid, "t" to "")
        if (kind == "img") { body["w"] = w; body["h"] = h } else body["dur"] = dur
        val label = if (kind == "img") "📷 Photo" else "🎤 Voice message"
        if (!isGroup) {
            db.getReference("chats/${cid(me, target)}/messages").push().setValue(mapOf<String, Any>("f" to me, "ts" to ts) + body).await()
            db.getReference("user_chats/$me/$target").updateChildren(mapOf("last" to label, "ts" to ts, "from" to me, "unread" to 0)).await()
            db.getReference("user_chats/$target/$me").updateChildren(mapOf("last" to label, "ts" to ts, "from" to me)).await()
            db.getReference("user_chats/$target/$me/unread").txnAwait { d ->
                d.value = ((d.value as? Number)?.toLong() ?: 0L) + 1L
                Transaction.success(d)
            }
        } else {
            db.getReference("group_msgs/$target").push().setValue(mapOf<String, Any>("f" to me, "n" to myName, "ts" to ts) + body).await()
            db.getReference("groups/$target").updateChildren(mapOf("last" to label, "ts" to ts, "lastBy" to me, "lastName" to myName)).await()
            db.getReference("user_groups/$me/$target").updateChildren(mapOf("read" to ts)).await()
        }
        Unit
    }

    suspend fun loadMedia(mid: String): String? =
        runCatching { db.getReference("chat_media/$mid/d").get().await().value as? String }.getOrNull()

    suspend fun setTyping(me: String, other: String, on: Boolean) {
        runCatching {
            val r = db.getReference("chat_typing/${cid(me, other)}/$me")
            if (on) r.setValue(now()).await() else r.removeValue().await()
        }
    }

    fun peerTyping(me: String, other: String): Flow<Boolean> =
        db.getReference("chat_typing/${cid(me, other)}/$other").snapshots().map { s ->
            val t = (s.value as? Number)?.toLong()
            t != null && now() - t < 6000
        }

    fun peerRead(me: String, other: String): Flow<Long> =
        db.getReference("chat_read/${cid(me, other)}/$other").snapshots().map { (it.value as? Number)?.toLong() ?: 0L }

    suspend fun updateGroup(gid: String, name: String, desc: String, vis: String): Result<Unit> = runCatching {
        val n = name.replace(Regex("\\s+"), " ").trim()
        if (n.length < 3) error("Name must be at least 3 letters")
        db.getReference("groups/$gid").updateChildren(mapOf("name" to n, "desc" to desc.trim().take(120), "vis" to vis)).await(); Unit
    }

    suspend fun report(
        reporter: String, reporterName: String, target: String, targetName: String, text: String,
        kind: String, mid: String, dur: Int, where: String, ctx: String,
    ): Result<Unit> = runCatching {
        db.getReference("mod_reports").push().setValue(mapOf(
            "reporter" to reporter, "reporterName" to reporterName, "target" to target, "targetName" to targetName,
            "text" to text.take(300), "kind" to kind.ifEmpty { "text" }, "mid" to mid, "dur" to dur,
            "where" to where, "ctx" to ctx, "ts" to now(), "status" to "open",
        )).await(); Unit
    }
}
