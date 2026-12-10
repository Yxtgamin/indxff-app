package com.indxff.user.data

import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener
import com.indxff.core.data.CloudFunctionNames
import com.indxff.core.data.FirebaseClient
import com.indxff.core.data.FirebasePaths
import com.indxff.core.model.AppNotification
import com.indxff.core.model.FontItem
import com.indxff.core.model.GroupStoreItem
import com.indxff.core.model.MatchProof
import com.indxff.core.model.ModReport
import com.indxff.core.model.Offer
import com.indxff.core.model.OfferProof
import com.indxff.core.model.PromoRequest
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class StoreAndCommunityRepository {

    fun observeOffers(): Flow<List<Offer>> = callbackFlow {
        val ref = FirebaseClient.ref("${FirebasePaths.APP_SETTINGS}/offers")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val now = System.currentTimeMillis()
                val items = snapshot.children.mapNotNull { snap ->
                    snap.getValue(Offer::class.java)?.copy(id = snap.key.orEmpty())
                }.filter { it.isLive(now) }
                trySend(items)
            }

            override fun onCancelled(error: DatabaseError) = Unit.also { trySend(emptyList()) }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun observeOfferClaims(uid: String): Flow<Set<String>> = callbackFlow {
        val ref = FirebaseClient.ref("${FirebasePaths.OFFER_CLAIMS}/$uid")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                trySend(snapshot.children.mapNotNull { it.key }.toSet())
            }

            override fun onCancelled(error: DatabaseError) = Unit.also { trySend(emptySet()) }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    suspend fun submitOfferProof(offerId: String, uid: String, imageUrl: String, note: String): Result<Unit> =
        runCatching {
            val ref = FirebaseClient.ref(FirebasePaths.OFFER_PROOFS).push()
            val proof = OfferProof(
                id = ref.key.orEmpty(),
                offerId = offerId,
                uid = uid,
                imageUrl = imageUrl.trim(),
                note = note.trim(),
                status = "Pending",
                createdAt = System.currentTimeMillis(),
            )
            ref.setValue(proof).await()
        }

    fun observeMyPromos(uid: String): Flow<List<PromoRequest>> = callbackFlow {
        val ref = FirebaseClient.ref(FirebasePaths.PROMO_REQUESTS)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val items = snapshot.children.mapNotNull { snap ->
                    snap.getValue(PromoRequest::class.java)?.copy(id = snap.key.orEmpty())
                }.filter { it.uid == uid }.sortedByDescending { it.createdAt }
                trySend(items)
            }

            override fun onCancelled(error: DatabaseError) = Unit.also { trySend(emptyList()) }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    suspend fun submitPromotion(uid: String, platform: String, link: String, days: Int, costPoints: Double): Result<Unit> =
        runCatching {
            val ref = FirebaseClient.ref(FirebasePaths.PROMO_REQUESTS).push()
            val req = PromoRequest(
                id = ref.key.orEmpty(),
                uid = uid,
                platform = platform,
                link = link.trim(),
                targetClicks = days,
                costPoints = costPoints,
                status = "Pending",
                createdAt = System.currentTimeMillis(),
            )
            ref.setValue(req).await()
        }

    fun observeNotifications(uid: String): Flow<List<AppNotification>> = callbackFlow {
        val globalRef = FirebaseClient.ref(FirebasePaths.NOTIFICATIONS)
        val personalRef = FirebaseClient.ref(FirebasePaths.userNotifications(uid))
        var globalList: List<AppNotification> = emptyList()
        var personalList: List<AppNotification> = emptyList()

        fun emitMerged() {
            trySend((globalList + personalList).sortedByDescending { it.ts })
        }

        val gListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                globalList = snapshot.children.mapNotNull { snap ->
                    snap.getValue(AppNotification::class.java)?.copy(id = snap.key.orEmpty(), personal = false)
                }
                emitMerged()
            }

            override fun onCancelled(error: DatabaseError) = Unit
        }
        val pListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                personalList = snapshot.children.mapNotNull { snap ->
                    snap.getValue(AppNotification::class.java)?.copy(id = snap.key.orEmpty(), personal = true)
                }
                emitMerged()
            }

            override fun onCancelled(error: DatabaseError) = Unit
        }
        globalRef.addValueEventListener(gListener)
        personalRef.addValueEventListener(pListener)
        awaitClose {
            globalRef.removeEventListener(gListener)
            personalRef.removeEventListener(pListener)
        }
    }

    fun observeThemePrices(): Flow<Map<String, Double>> = observePriceMap("${FirebasePaths.APP_SETTINGS}/theme_prices")
    fun observeFontPrices(): Flow<Map<String, Double>> = observePriceMap("${FirebasePaths.APP_SETTINGS}/font_prices")

    fun observeCustomFonts(): Flow<List<FontItem>> = callbackFlow {
        val ref = FirebaseClient.ref("${FirebasePaths.APP_SETTINGS}/fonts_custom")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children.mapNotNull { snap ->
                    snap.getValue(FontItem::class.java)?.copy(id = snap.key.orEmpty(), isCustom = true)
                }
                trySend(list)
            }

            override fun onCancelled(error: DatabaseError) = Unit.also { trySend(emptyList()) }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun observeGroupStoreItems(): Flow<List<GroupStoreItem>> = callbackFlow {
        val ref = FirebaseClient.ref("${FirebasePaths.APP_SETTINGS}/group_store")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children.mapNotNull { snap ->
                    snap.getValue(GroupStoreItem::class.java)?.copy(id = snap.key.orEmpty())
                }.filter { it.enabled }
                trySend(list)
            }

            override fun onCancelled(error: DatabaseError) = Unit.also { trySend(emptyList()) }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    suspend fun claimReferralBonus(): Result<String> = runCatching {
        val res = FirebaseClient.functions
            .getHttpsCallable(CloudFunctionNames.CLAIM_REFERRAL)
            .call()
            .await()
        @Suppress("UNCHECKED_CAST")
        val data = res.data as? Map<String, Any?>
        data?.get("message")?.toString() ?: "Referral virtual points claimed!"
    }

    suspend fun updateProfileDetails(uid: String, username: String, photoUrl: String?): Result<Unit> =
        runCatching {
            val updates = mutableMapOf<String, Any>(
                "username" to username.trim(),
                "name" to username.trim(),
            )
            if (photoUrl != null) {
                updates["profile_pic"] = photoUrl
            }
            FirebaseClient.ref(FirebasePaths.user(uid)).updateChildren(updates).await()
        }

    suspend fun applyThemeId(uid: String, themeId: String) {
        runCatching {
            FirebaseClient.ref("${FirebasePaths.USERS}/$uid/themeId").setValue(themeId).await()
        }
    }

    suspend fun applyFontId(uid: String, fontId: String) {
        runCatching {
            FirebaseClient.ref("${FirebasePaths.USERS}/$uid/fontId").setValue(fontId).await()
        }
    }

    fun observeModReports(): Flow<List<ModReport>> = callbackFlow {
        val ref = FirebaseClient.ref(FirebasePaths.MOD_REPORTS)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children.mapNotNull { snap ->
                    snap.getValue(ModReport::class.java)?.copy(id = snap.key.orEmpty())
                }.sortedByDescending { it.createdAt }
                trySend(list)
            }

            override fun onCancelled(error: DatabaseError) = Unit.also { trySend(emptyList()) }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun observePendingMatchProofs(): Flow<List<MatchProof>> = callbackFlow {
        val ref = FirebaseClient.ref(FirebasePaths.MATCH_PROOFS)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val items = mutableListOf<MatchProof>()
                snapshot.children.forEach { matchNode ->
                    matchNode.children.mapNotNull { proofSnap ->
                        proofSnap.getValue(MatchProof::class.java)?.copy(
                            id = proofSnap.key.orEmpty(),
                            matchId = matchNode.key.orEmpty(),
                        )
                    }.let(items::addAll)
                }
                trySend(items.sortedByDescending { it.createdAt })
            }

            override fun onCancelled(error: DatabaseError) = Unit.also { trySend(emptyList()) }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    private fun observePriceMap(path: String): Flow<Map<String, Double>> = callbackFlow {
        val ref = FirebaseClient.ref(path)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val map = mutableMapOf<String, Double>()
                snapshot.children.forEach { c ->
                    val k = c.key ?: return@forEach
                    val v = c.getValue(Double::class.java)
                        ?: c.child("price").getValue(Double::class.java)
                        ?: 0.0
                    map[k] = v
                }
                trySend(map)
            }

            override fun onCancelled(error: DatabaseError) = Unit.also { trySend(emptyMap()) }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }
}
