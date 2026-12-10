package com.indxff.user.data

import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener
import com.indxff.core.data.CloudFunctionNames
import com.indxff.core.data.FirebaseClient
import com.indxff.core.data.FirebasePaths
import com.indxff.core.model.Banner
import com.indxff.core.model.Category
import com.indxff.core.model.HomeRule
import com.indxff.core.model.Match
import com.indxff.core.model.MatchProof
import com.indxff.core.model.Participant
import com.indxff.core.model.ResultRow
import com.indxff.core.model.UserProfile
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

data class JoinPlayerInput(
    val ign: String,
    val gameUid: String,
)

class TournamentRepository {

    fun observeBanners(): Flow<List<Banner>> = callbackFlow {
        val ref = FirebaseClient.ref(FirebasePaths.BANNERS)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val items = snapshot.children.mapNotNull { snap ->
                    snap.getValue(Banner::class.java)?.copy(id = snap.key.orEmpty())
                }.filter { it.enabled && it.image.isNotBlank() }.sortedBy { it.order }
                trySend(items)
            }

            override fun onCancelled(error: DatabaseError) {
                trySend(emptyList())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun observeCategories(): Flow<List<Category>> = callbackFlow {
        val ref = FirebaseClient.ref(FirebasePaths.CATEGORIES)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val items = snapshot.children.mapNotNull { snap ->
                    snap.getValue(Category::class.java)?.copy(id = snap.key.orEmpty())
                }.filter { it.enabled }.sortedBy { it.order }
                trySend(items)
            }

            override fun onCancelled(error: DatabaseError) {
                trySend(emptyList())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun observeHomeRules(): Flow<List<HomeRule>> = callbackFlow {
        val ref = FirebaseClient.ref(FirebasePaths.HOME_RULES)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val items = snapshot.children.mapIndexedNotNull { idx, snap ->
                    val textVal = snap.getValue(String::class.java)
                    if (textVal != null) {
                        HomeRule(id = snap.key.orEmpty(), title = "Rule ${idx + 1}", body = textVal, order = idx)
                    } else {
                        snap.getValue(HomeRule::class.java)?.copy(id = snap.key.orEmpty())
                    }
                }.sortedBy { it.order }
                trySend(items)
            }

            override fun onCancelled(error: DatabaseError) {
                trySend(emptyList())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun observeMatches(): Flow<List<Match>> = callbackFlow {
        val ref = FirebaseClient.ref(FirebasePaths.MATCHES)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val items = snapshot.children.mapNotNull { snap ->
                    parseMatch(snap)
                }.sortedBy { it.timestamp }
                trySend(items)
            }

            override fun onCancelled(error: DatabaseError) {
                trySend(emptyList())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun observeMatchParticipants(matchKey: String): Flow<List<Participant>> = callbackFlow {
        val ref = FirebaseClient.ref(FirebasePaths.matchParticipants(matchKey))
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val items = snapshot.children.mapNotNull { snap ->
                    snap.getValue(Participant::class.java)?.copy(key = snap.key.orEmpty())
                }.sortedBy { it.joinedAt }
                trySend(items)
            }

            override fun onCancelled(error: DatabaseError) {
                trySend(emptyList())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun observeJoinedMatchKeys(uid: String): Flow<Set<String>> = callbackFlow {
        val ref = FirebaseClient.ref(FirebasePaths.MATCH_PARTICIPANTS)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val keys = mutableSetOf<String>()
                snapshot.children.forEach { matchNode ->
                    val joined = matchNode.children.any { p ->
                        p.child("joinedBy").getValue(String::class.java) == uid || p.key == uid
                    }
                    if (joined) {
                        matchNode.key?.let { keys.add(it) }
                    }
                }
                trySend(keys)
            }

            override fun onCancelled(error: DatabaseError) {
                trySend(emptySet())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun observeLeaderboard(): Flow<List<UserProfile>> = callbackFlow {
        val ref = FirebaseClient.ref(FirebasePaths.LEADERBOARD_PUBLIC)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children.mapNotNull { snap ->
                    snap.getValue(UserProfile::class.java)?.copy(uid = snap.key.orEmpty())
                }.filter { !it.banned }.sortedByDescending { it.winning }.take(50)
                trySend(list)
            }

            override fun onCancelled(error: DatabaseError) {
                trySend(emptyList())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    suspend fun joinMatch(
        matchDbKey: String,
        players: List<JoinPlayerInput>,
    ): Result<String> = runCatching {
        val payload = hashMapOf(
            "matchId" to matchDbKey,
            "players" to players.map { mapOf("ign" to it.ign.trim(), "uid" to it.gameUid.trim()) },
        )
        val result = FirebaseClient.functions
            .getHttpsCallable(CloudFunctionNames.JOIN_MATCH)
            .call(payload)
            .await()
        @Suppress("UNCHECKED_CAST")
        val data = result.data as? Map<String, Any?>
        data?.get("message")?.toString() ?: "Successfully joined match!"
    }

    suspend fun submitMatchProof(
        matchDbKey: String,
        uid: String,
        imageUrl: String,
        note: String,
    ): Result<Unit> = runCatching {
        val ref = FirebaseClient.ref(FirebasePaths.matchProofs(matchDbKey)).push()
        val proof = MatchProof(
            id = ref.key.orEmpty(),
            matchId = matchDbKey,
            uid = uid,
            imageUrl = imageUrl.trim(),
            note = note.trim(),
            status = "Pending",
            createdAt = System.currentTimeMillis(),
        )
        ref.setValue(proof).await()
    }

    private fun parseMatch(snap: DataSnapshot): Match? {
        val base = snap.getValue(Match::class.java) ?: return null
        val results = snap.child("results").children.mapNotNull { r ->
            r.getValue(ResultRow::class.java)
        }.sortedBy { it.rank }
        return base.copy(
            dbKey = snap.key.orEmpty(),
            id = base.id.ifBlank { snap.key.orEmpty() },
            results = results,
        )
    }
}
