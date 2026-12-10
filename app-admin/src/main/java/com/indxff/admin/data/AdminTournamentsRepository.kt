package com.indxff.admin.data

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
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class AdminTournamentsRepository(private val authLogger: AdminAuthRepository) {

    fun observeMatches(): Flow<List<Match>> = callbackFlow {
        val ref = FirebaseClient.ref(FirebasePaths.MATCHES)
        val l = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val items = snapshot.children.mapNotNull { snap ->
                    val base = snap.getValue(Match::class.java) ?: return@mapNotNull null
                    val rows = snap.child("results").children.mapNotNull { it.getValue(ResultRow::class.java) }
                    base.copy(dbKey = snap.key.orEmpty(), id = base.id.ifBlank { snap.key.orEmpty() }, results = rows)
                }.sortedByDescending { it.timestamp }
                trySend(items)
            }

            override fun onCancelled(error: DatabaseError) = Unit.also { trySend(emptyList()) }
        }
        ref.addValueEventListener(l)
        awaitClose { ref.removeEventListener(l) }
    }

    fun observeCategories(): Flow<List<Category>> = callbackFlow {
        val ref = FirebaseClient.ref(FirebasePaths.CATEGORIES)
        val l = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                trySend(snapshot.children.mapNotNull { it.getValue(Category::class.java)?.copy(id = it.key.orEmpty()) }.sortedBy { it.order })
            }

            override fun onCancelled(error: DatabaseError) = Unit.also { trySend(emptyList()) }
        }
        ref.addValueEventListener(l)
        awaitClose { ref.removeEventListener(l) }
    }

    fun observeBanners(): Flow<List<Banner>> = callbackFlow {
        val ref = FirebaseClient.ref(FirebasePaths.BANNERS)
        val l = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                trySend(snapshot.children.mapNotNull { it.getValue(Banner::class.java)?.copy(id = it.key.orEmpty()) }.sortedBy { it.order })
            }

            override fun onCancelled(error: DatabaseError) = Unit.also { trySend(emptyList()) }
        }
        ref.addValueEventListener(l)
        awaitClose { ref.removeEventListener(l) }
    }

    fun observeMatchProofs(): Flow<List<MatchProof>> = callbackFlow {
        val ref = FirebaseClient.ref(FirebasePaths.MATCH_PROOFS)
        val l = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val items = mutableListOf<MatchProof>()
                snapshot.children.forEach { mNode ->
                    mNode.children.mapNotNull { p ->
                        p.getValue(MatchProof::class.java)?.copy(id = p.key.orEmpty(), matchId = mNode.key.orEmpty())
                    }.let(items::addAll)
                }
                trySend(items.sortedByDescending { it.createdAt })
            }

            override fun onCancelled(error: DatabaseError) = Unit.also { trySend(emptyList()) }
        }
        ref.addValueEventListener(l)
        awaitClose { ref.removeEventListener(l) }
    }

    fun observeHomeRules(): Flow<List<HomeRule>> = callbackFlow {
        val ref = FirebaseClient.ref(FirebasePaths.HOME_RULES)
        val l = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children.mapIndexedNotNull { idx, c ->
                    val s = c.getValue(String::class.java)
                    if (s != null) HomeRule(id = c.key.orEmpty(), title = "Rule ${idx + 1}", body = s, order = idx)
                    else c.getValue(HomeRule::class.java)?.copy(id = c.key.orEmpty())
                }.sortedBy { it.order }
                trySend(list)
            }

            override fun onCancelled(error: DatabaseError) = Unit.also { trySend(emptyList()) }
        }
        ref.addValueEventListener(l)
        awaitClose { ref.removeEventListener(l) }
    }

    suspend fun saveMatch(match: Match): Result<Unit> = runCatching {
        val ref = if (match.dbKey.isNotBlank()) FirebaseClient.ref(FirebasePaths.match(match.dbKey))
        else FirebaseClient.ref(FirebasePaths.MATCHES).push()
        val key = ref.key.orEmpty()
        ref.setValue(match.copy(dbKey = key, id = match.id.ifBlank { key })).await()
        authLogger.logAction("saveMatch", key, match.title)
    }

    suspend fun duplicateMatch(match: Match): Result<Unit> = runCatching {
        val copy = match.copy(
            dbKey = "",
            id = "",
            title = "${match.title} (Copy)",
            joined = 0,
            status = "Upcoming",
            prizesDistributed = false,
            results = emptyList(),
        )
        saveMatch(copy).getOrThrow()
    }

    suspend fun updateRoomAndStatus(dbKey: String, roomId: String, roomPass: String, status: String, modUid: String): Result<Unit> =
        runCatching {
            FirebaseClient.ref(FirebasePaths.match(dbKey)).updateChildren(
                mapOf("roomId" to roomId.trim(), "roomPass" to roomPass.trim(), "status" to status, "assignedModUid" to modUid.trim()),
            ).await()
            authLogger.logAction("updateMatchRoom", dbKey, "status=$status mod=$modUid")
        }

    suspend fun cancelAndRefundMatch(match: Match, usersRepo: AdminUsersAndGiftsRepository): Result<Int> = runCatching {
        val partSnap = FirebaseClient.ref(FirebasePaths.matchParticipants(match.dbKey)).get().await()
        val payers = partSnap.children.mapNotNull { it.getValue(Participant::class.java)?.joinedBy }
            .filter { it.isNotBlank() }.groupingBy { it }.eachCount()
        if (match.entry > 0.0) {
            payers.forEach { (uid, slots) ->
                usersRepo.adjustVirtualPoints(uid, match.entry * slots, "deposit", "Match Refund: ${match.title}")
            }
        }
        FirebaseClient.ref("${FirebasePaths.MATCHES}/${match.dbKey}/status").setValue("Cancelled").await()
        authLogger.logAction("cancelAndRefundMatch", match.dbKey, "refunded ${payers.size} accounts")
        payers.size
    }

    suspend fun deleteMatch(dbKey: String) {
        runCatching {
            FirebaseClient.ref(FirebasePaths.match(dbKey)).removeValue().await()
            authLogger.logAction("deleteMatch", dbKey, "removed")
        }
    }

    suspend fun distributePrizes(matchDbKey: String, rows: List<ResultRow>): Result<String> = runCatching {
        val payload = hashMapOf(
            "matchId" to matchDbKey,
            "results" to rows.map {
                mapOf("uid" to it.uid.trim(), "name" to it.name.trim(), "rank" to it.rank, "kills" to it.kills, "prize" to it.prize)
            },
        )
        val res = FirebaseClient.functions.getHttpsCallable(CloudFunctionNames.DISTRIBUTE_PRIZES).call(payload).await()
        @Suppress("UNCHECKED_CAST")
        (res.data as? Map<String, Any?>)?.get("message")?.toString() ?: "Prizes distributed."
    }

    suspend fun saveCategory(cat: Category) {
        runCatching {
            val ref = if (cat.id.isNotBlank()) FirebaseClient.ref("${FirebasePaths.CATEGORIES}/${cat.id}")
            else FirebaseClient.ref(FirebasePaths.CATEGORIES).push()
            ref.setValue(cat.copy(id = ref.key.orEmpty())).await()
        }
    }

    suspend fun deleteCategory(id: String) {
        runCatching { FirebaseClient.ref("${FirebasePaths.CATEGORIES}/$id").removeValue().await() }
    }

    suspend fun saveBanner(banner: Banner) {
        runCatching {
            val ref = if (banner.id.isNotBlank()) FirebaseClient.ref("${FirebasePaths.BANNERS}/${banner.id}")
            else FirebaseClient.ref(FirebasePaths.BANNERS).push()
            ref.setValue(banner.copy(id = ref.key.orEmpty())).await()
        }
    }

    suspend fun deleteBanner(id: String) {
        runCatching { FirebaseClient.ref("${FirebasePaths.BANNERS}/$id").removeValue().await() }
    }

    suspend fun saveHomeRule(rule: HomeRule) {
        runCatching {
            val ref = if (rule.id.isNotBlank()) FirebaseClient.ref("${FirebasePaths.HOME_RULES}/${rule.id}")
            else FirebaseClient.ref(FirebasePaths.HOME_RULES).push()
            ref.setValue(rule.copy(id = ref.key.orEmpty())).await()
        }
    }

    suspend fun deleteHomeRule(id: String) {
        runCatching { FirebaseClient.ref("${FirebasePaths.HOME_RULES}/$id").removeValue().await() }
    }

    suspend fun setProofStatus(matchId: String, proofId: String, status: String) {
        runCatching {
            FirebaseClient.ref("${FirebasePaths.MATCH_PROOFS}/$matchId/$proofId/status").setValue(status).await()
        }
    }
}
