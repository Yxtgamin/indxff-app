package com.indxff.user.data

import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener
import com.indxff.core.data.FirebaseClient
import com.indxff.core.data.FirebasePaths
import com.indxff.core.model.Group
import com.indxff.core.model.GroupMember
import com.indxff.core.model.GroupMsg
import com.indxff.core.model.JoinRequest
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class GroupRepository {

    fun observeGroups(): Flow<List<Group>> = callbackFlow {
        val ref = FirebaseClient.ref(FirebasePaths.GROUPS)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val items = snapshot.children.mapNotNull { snap ->
                    snap.getValue(Group::class.java)?.copy(id = snap.key.orEmpty())
                }.filter { !it.banned }.sortedByDescending { it.ts }
                trySend(items)
            }

            override fun onCancelled(error: DatabaseError) = Unit.also { trySend(emptyList()) }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun observeMyGroupIds(uid: String): Flow<Set<String>> = callbackFlow {
        val ref = FirebaseClient.ref(FirebasePaths.userGroups(uid))
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                trySend(snapshot.children.mapNotNull { it.key }.toSet())
            }

            override fun onCancelled(error: DatabaseError) = Unit.also { trySend(emptySet()) }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun observeGroupMessages(gid: String): Flow<List<GroupMsg>> = callbackFlow {
        val ref = FirebaseClient.ref(FirebasePaths.groupMessages(gid))
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children.mapNotNull { snap ->
                    snap.getValue(GroupMsg::class.java)?.copy(id = snap.key.orEmpty())
                }.sortedBy { it.ts }
                trySend(list)
            }

            override fun onCancelled(error: DatabaseError) = Unit.also { trySend(emptyList()) }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun observeGroupMembers(gid: String): Flow<List<GroupMember>> = callbackFlow {
        val ref = FirebaseClient.ref("${FirebasePaths.GROUP_MEMBERS}/$gid")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children.mapNotNull { snap ->
                    snap.getValue(GroupMember::class.java)?.copy(uid = snap.key.orEmpty())
                }
                trySend(list)
            }

            override fun onCancelled(error: DatabaseError) = Unit.also { trySend(emptyList()) }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun observeGroupRequests(gid: String): Flow<List<JoinRequest>> = callbackFlow {
        val ref = FirebaseClient.ref("${FirebasePaths.GROUP_REQUESTS}/$gid")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children.mapNotNull { snap ->
                    snap.getValue(JoinRequest::class.java)?.copy(uid = snap.key.orEmpty())
                }
                trySend(list)
            }

            override fun onCancelled(error: DatabaseError) = Unit.also { trySend(emptyList()) }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    suspend fun createGroup(
        ownerUid: String,
        name: String,
        desc: String,
        type: String,
        vis: String,
    ): Result<String> = runCatching {
        val now = System.currentTimeMillis()
        val ref = FirebaseClient.ref(FirebasePaths.GROUPS).push()
        val gid = ref.key.orEmpty()
        val group = Group(
            id = gid,
            name = name.trim(),
            desc = desc.trim(),
            type = type,
            vis = vis,
            owner = ownerUid,
            createdAt = now,
            ts = now,
        )
        ref.setValue(group).await()
        FirebaseClient.ref("${FirebasePaths.GROUP_MEMBERS}/$gid/$ownerUid")
            .setValue(GroupMember(uid = ownerUid, role = "owner", joined = now)).await()
        FirebaseClient.ref("${FirebasePaths.USER_GROUPS}/$ownerUid/$gid")
            .setValue(mapOf("joined" to now, "read" to now, "muted" to false)).await()
        gid
    }

    suspend fun joinOrRequestGroup(group: Group, uid: String, displayName: String): Result<String> = runCatching {
        val now = System.currentTimeMillis()
        if (group.vis == "private") {
            FirebaseClient.ref("${FirebasePaths.GROUP_REQUESTS}/${group.id}/$uid")
                .setValue(JoinRequest(uid = uid, name = displayName, ts = now)).await()
            "Join request sent to ${group.name}."
        } else {
            FirebaseClient.ref("${FirebasePaths.GROUP_MEMBERS}/${group.id}/$uid")
                .setValue(GroupMember(uid = uid, role = "member", joined = now)).await()
            FirebaseClient.ref("${FirebasePaths.USER_GROUPS}/$uid/${group.id}")
                .setValue(mapOf("joined" to now, "read" to now, "muted" to false)).await()
            "Joined ${group.name}."
        }
    }

    suspend fun resolveGroupRequest(gid: String, uid: String, accept: Boolean) {
        runCatching {
            val now = System.currentTimeMillis()
            FirebaseClient.ref("${FirebasePaths.GROUP_REQUESTS}/$gid/$uid").removeValue().await()
            if (accept) {
                FirebaseClient.ref("${FirebasePaths.GROUP_MEMBERS}/$gid/$uid")
                    .setValue(GroupMember(uid = uid, role = "member", joined = now)).await()
                FirebaseClient.ref("${FirebasePaths.USER_GROUPS}/$uid/$gid")
                    .setValue(mapOf("joined" to now, "read" to now, "muted" to false)).await()
            }
        }
    }

    suspend fun applyWelcomeDesign(gid: String, designId: String) {
        runCatching {
            FirebaseClient.ref("${FirebasePaths.GROUPS}/$gid/welcomeDesign").setValue(designId).await()
        }
    }

    suspend fun sendGroupMessage(
        gid: String,
        senderUid: String,
        senderName: String,
        text: String,
        kind: String = "",
        mediaDataUrl: String = "",
        durationSec: Int = 0,
    ): Result<Unit> = runCatching {
        val now = System.currentTimeMillis()
        var mediaId = ""
        if (mediaDataUrl.isNotBlank()) {
            val mRef = FirebaseClient.ref(FirebasePaths.CHAT_MEDIA).push()
            mediaId = mRef.key.orEmpty()
            mRef.setValue(mapOf("d" to mediaDataUrl, "f" to senderUid, "ts" to now)).await()
        }
        val msgRef = FirebaseClient.ref(FirebasePaths.groupMessages(gid)).push()
        val msg = GroupMsg(
            id = msgRef.key.orEmpty(),
            f = senderUid,
            n = senderName,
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
        FirebaseClient.ref("${FirebasePaths.GROUPS}/$gid").updateChildren(
            mapOf("last" to preview, "lastBy" to senderUid, "lastName" to senderName, "ts" to now),
        ).await()
    }
}
