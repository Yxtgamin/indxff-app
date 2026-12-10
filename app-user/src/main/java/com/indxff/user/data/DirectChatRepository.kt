package com.indxff.user.data

import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener
import com.indxff.core.data.FirebaseClient
import com.indxff.core.data.FirebasePaths
import com.indxff.core.model.ChatIndexEntry
import com.indxff.core.model.ChatMessage
import com.indxff.core.model.ChatUser
import com.indxff.core.model.ModReport
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class DirectChatRepository {

    fun chatIdFor(uidA: String, uidB: String): String =
        if (uidA <= uidB) "${uidA}_$uidB" else "${uidB}_$uidA"

    suspend fun updatePresence(uid: String, online: Boolean) {
        runCatching {
            FirebaseClient.ref(FirebasePaths.user(uid)).updateChildren(
                mapOf("online" to online, "lastSeen" to System.currentTimeMillis()),
            ).await()
        }
    }

    suspend fun fetchPeerSummary(uid: String): ChatUser? = runCatching {
        val snap = FirebaseClient.ref("${FirebasePaths.LEADERBOARD_PUBLIC}/$uid").get().await()
        if (!snap.exists()) return@runCatching null
        val name = snap.child("username").getValue(String::class.java)
            ?: snap.child("name").getValue(String::class.java)
            ?: "Player"
        val pic = snap.child("profile_pic").getValue(String::class.java) ?: ""
        ChatUser(uid = uid, name = name, pic = pic, online = false, lastSeen = 0L)
    }.getOrNull()

    fun observeMyChats(uid: String): Flow<List<ChatIndexEntry>> = callbackFlow {
        val ref = FirebaseClient.ref(FirebasePaths.userChats(uid))
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val items = snapshot.children.mapNotNull { snap ->
                    snap.getValue(ChatIndexEntry::class.java)?.copy(uid = snap.key.orEmpty())
                }.sortedByDescending { it.ts }
                trySend(items)
            }

            override fun onCancelled(error: DatabaseError) = Unit.also { trySend(emptyList()) }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun observeChatMessages(chatId: String): Flow<List<ChatMessage>> = callbackFlow {
        val ref = FirebaseClient.ref(FirebasePaths.chatMessages(chatId))
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children.mapNotNull { snap ->
                    snap.getValue(ChatMessage::class.java)?.copy(id = snap.key.orEmpty())
                }.sortedBy { it.ts }
                trySend(list)
            }

            override fun onCancelled(error: DatabaseError) = Unit.also { trySend(emptyList()) }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun observeTyping(chatId: String, peerUid: String): Flow<Boolean> = callbackFlow {
        val ref = FirebaseClient.ref("${FirebasePaths.CHAT_TYPING}/$chatId/$peerUid")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val ts = snapshot.getValue(Long::class.java) ?: 0L
                trySend(ts > 0L && (System.currentTimeMillis() - ts) < 6000L)
            }

            override fun onCancelled(error: DatabaseError) = Unit.also { trySend(false) }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    suspend fun setTyping(chatId: String, myUid: String, typing: Boolean) {
        runCatching {
            val ref = FirebaseClient.ref("${FirebasePaths.CHAT_TYPING}/$chatId/$myUid")
            if (typing) ref.setValue(System.currentTimeMillis()).await() else ref.removeValue().await()
        }
    }

    suspend fun markRead(myUid: String, peerUid: String) {
        runCatching {
            FirebaseClient.ref("${FirebasePaths.USER_CHATS}/$myUid/$peerUid/unread").setValue(0).await()
            FirebaseClient.ref("${FirebasePaths.CHAT_READ}/${chatIdFor(myUid, peerUid)}/$myUid")
                .setValue(System.currentTimeMillis()).await()
        }
    }

    suspend fun toggleMuteChat(myUid: String, peerUid: String, muted: Boolean) {
        runCatching {
            FirebaseClient.ref("${FirebasePaths.USER_CHATS}/$myUid/$peerUid/muted").setValue(muted).await()
        }
    }

    suspend fun sendDirectMessage(
        myUid: String,
        peerUid: String,
        text: String,
        kind: String = "",
        mediaDataUrl: String = "",
        durationSec: Int = 0,
    ): Result<Unit> = runCatching {
        val blockSnap = FirebaseClient.ref("${FirebasePaths.CHAT_BLOCKS}/$peerUid/$myUid").get().await()
        if (blockSnap.exists()) error("You cannot message this player.")

        val chatId = chatIdFor(myUid, peerUid)
        var mediaId = ""
        if (mediaDataUrl.isNotBlank()) {
            val mediaRef = FirebaseClient.ref(FirebasePaths.CHAT_MEDIA).push()
            mediaId = mediaRef.key.orEmpty()
            mediaRef.setValue(mapOf("d" to mediaDataUrl, "f" to myUid, "ts" to System.currentTimeMillis())).await()
        }

        val now = System.currentTimeMillis()
        val msgRef = FirebaseClient.ref(FirebasePaths.chatMessages(chatId)).push()
        val msg = ChatMessage(
            id = msgRef.key.orEmpty(),
            f = myUid,
            t = text.trim(),
            ts = now,
            kind = kind,
            mid = mediaId,
            dur = durationSec,
        )
        msgRef.setValue(msg).await()

        val preview = when (kind) {
            "img" -> "Photo"
            "voice" -> "Voice message (${durationSec}s)"
            else -> text.trim().take(80)
        }
        FirebaseClient.ref("${FirebasePaths.USER_CHATS}/$myUid/$peerUid").updateChildren(
            mapOf("last" to preview, "ts" to now, "from" to myUid, "unread" to 0),
        ).await()
        FirebaseClient.ref("${FirebasePaths.USER_CHATS}/$peerUid/$myUid").updateChildren(
            mapOf("last" to preview, "ts" to now, "from" to myUid),
        ).await()
    }

    suspend fun toggleReaction(pathPrefix: String, msgId: String, uid: String, emoji: String) {
        runCatching {
            val ref = FirebaseClient.ref("$pathPrefix/$msgId/r/$uid")
            val current = ref.get().await().getValue(String::class.java)
            if (current == emoji) ref.removeValue().await() else ref.setValue(emoji).await()
        }
    }

    suspend fun toggleBlockPeer(myUid: String, peerUid: String, block: Boolean) {
        runCatching {
            val ref = FirebaseClient.ref("${FirebasePaths.CHAT_BLOCKS}/$myUid/$peerUid")
            if (block) ref.setValue(true).await() else ref.removeValue().await()
        }
    }

    suspend fun isPeerBlockedByMe(myUid: String, peerUid: String): Boolean = runCatching {
        FirebaseClient.ref("${FirebasePaths.CHAT_BLOCKS}/$myUid/$peerUid").get().await().exists()
    }.getOrDefault(false)

    suspend fun submitModReport(reporterUid: String, targetUid: String, reason: String, context: String): Result<Unit> =
        runCatching {
            val ref = FirebaseClient.ref(FirebasePaths.MOD_REPORTS).push()
            val report = ModReport(
                id = ref.key.orEmpty(),
                reporterUid = reporterUid,
                targetUid = targetUid,
                reason = reason.trim(),
                context = context,
                status = "Pending",
                createdAt = System.currentTimeMillis(),
            )
            ref.setValue(report).await()
        }
}
