package com.indxff.admin.data

import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener
import com.indxff.core.data.CloudFunctionNames
import com.indxff.core.data.FirebaseClient
import com.indxff.core.data.FirebasePaths
import com.indxff.core.model.AppSettings
import com.indxff.core.model.ContactLink
import com.indxff.core.model.FontItem
import com.indxff.core.model.Group
import com.indxff.core.model.GroupStoreItem
import com.indxff.core.model.Offer
import com.indxff.core.model.OfferProof
import com.indxff.core.model.PromoRequest
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import org.json.JSONObject

class AdminCommunitySettingsRepository(
    private val authLogger: AdminAuthRepository,
    private val usersRepo: AdminUsersAndGiftsRepository,
) {
    fun observeOffers(): Flow<List<Offer>> = listFlow("${FirebasePaths.APP_SETTINGS}/offers") {
        it.getValue(Offer::class.java)?.copy(id = it.key.orEmpty())
    }

    fun observeOfferProofs(): Flow<List<OfferProof>> = listFlow(FirebasePaths.OFFER_PROOFS) {
        it.getValue(OfferProof::class.java)?.copy(id = it.key.orEmpty())
    }

    fun observePromoRequests(): Flow<List<PromoRequest>> = listFlow(FirebasePaths.PROMO_REQUESTS) {
        it.getValue(PromoRequest::class.java)?.copy(id = it.key.orEmpty())
    }

    fun observeGroups(): Flow<List<Group>> = listFlow(FirebasePaths.GROUPS) {
        it.getValue(Group::class.java)?.copy(id = it.key.orEmpty())
    }

    fun observeCustomFonts(): Flow<List<FontItem>> = listFlow("${FirebasePaths.APP_SETTINGS}/fonts_custom") {
        it.getValue(FontItem::class.java)?.copy(id = it.key.orEmpty(), isCustom = true)
    }

    fun observeGroupStore(): Flow<List<GroupStoreItem>> = listFlow("${FirebasePaths.APP_SETTINGS}/group_store") {
        it.getValue(GroupStoreItem::class.java)?.copy(id = it.key.orEmpty())
    }

    fun observeIntroImages(): Flow<List<String>> = callbackFlow {
        val ref = FirebaseClient.ref(FirebasePaths.INTRO_IMAGES)
        val l = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                trySend(snapshot.children.mapNotNull { it.getValue(String::class.java) ?: it.child("url").getValue(String::class.java) })
            }

            override fun onCancelled(error: DatabaseError) = Unit.also { trySend(emptyList()) }
        }
        ref.addValueEventListener(l)
        awaitClose { ref.removeEventListener(l) }
    }

    fun observeSettings(): Flow<AppSettings> = callbackFlow {
        val ref = FirebaseClient.ref(FirebasePaths.APP_SETTINGS)
        val l = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val base = snapshot.getValue(AppSettings::class.java) ?: AppSettings()
                val contacts = snapshot.child("contacts").children.mapNotNull { c ->
                    c.getValue(ContactLink::class.java)?.copy(id = c.key.orEmpty())
                }
                val pageRules = mutableMapOf<String, String>()
                snapshot.child("page_rules").children.forEach { p ->
                    p.getValue(String::class.java)?.let { pageRules[p.key.orEmpty()] = it }
                }
                trySend(base.copy(contacts = contacts, pageRules = pageRules))
            }

            override fun onCancelled(error: DatabaseError) = Unit.also { trySend(AppSettings()) }
        }
        ref.addValueEventListener(l)
        awaitClose { ref.removeEventListener(l) }
    }

    suspend fun saveOffer(offer: Offer) {
        runCatching {
            val ref = if (offer.id.isNotBlank()) FirebaseClient.ref("${FirebasePaths.APP_SETTINGS}/offers/${offer.id}")
            else FirebaseClient.ref("${FirebasePaths.APP_SETTINGS}/offers").push()
            ref.setValue(offer.copy(id = ref.key.orEmpty(), createdAt = System.currentTimeMillis())).await()
        }
    }

    suspend fun deleteOffer(id: String) {
        runCatching { FirebaseClient.ref("${FirebasePaths.APP_SETTINGS}/offers/$id").removeValue().await() }
    }

    suspend fun reviewOfferProof(proof: OfferProof, approve: Boolean, rewardPts: Double) {
        runCatching {
            val st = if (approve) "Approved" else "Rejected"
            FirebaseClient.ref("${FirebasePaths.OFFER_PROOFS}/${proof.id}/status").setValue(st).await()
            if (approve && rewardPts > 0.0) {
                FirebaseClient.ref("${FirebasePaths.OFFER_CLAIMS}/${proof.uid}/${proof.offerId}").setValue(true).await()
                usersRepo.adjustVirtualPoints(proof.uid, rewardPts, "deposit", "Offer Reward: ${proof.offerId}")
            }
        }
    }

    suspend fun reviewPromo(promo: PromoRequest, approve: Boolean) {
        runCatching {
            val st = if (approve) "Approved" else "Rejected"
            FirebaseClient.ref("${FirebasePaths.PROMO_REQUESTS}/${promo.id}/status").setValue(st).await()
            if (!approve && promo.costPoints > 0.0) {
                usersRepo.adjustVirtualPoints(promo.uid, promo.costPoints, "deposit", "Promo Refund: ${promo.platform}")
            }
        }
    }

    suspend fun setGroupBanned(gid: String, banned: Boolean) {
        runCatching { FirebaseClient.ref("${FirebasePaths.GROUPS}/$gid/banned").setValue(banned).await() }
    }

    suspend fun saveThemePrice(themeId: String, price: Double) {
        runCatching { FirebaseClient.ref("${FirebasePaths.APP_SETTINGS}/theme_prices/$themeId").setValue(price).await() }
    }

    suspend fun saveFontPrice(fontId: String, price: Double) {
        runCatching { FirebaseClient.ref("${FirebasePaths.APP_SETTINGS}/font_prices/$fontId").setValue(price).await() }
    }

    suspend fun saveGroupStoreItem(item: GroupStoreItem) {
        runCatching {
            val ref = if (item.id.isNotBlank()) FirebaseClient.ref("${FirebasePaths.APP_SETTINGS}/group_store/${item.id}")
            else FirebaseClient.ref("${FirebasePaths.APP_SETTINGS}/group_store").push()
            ref.setValue(item.copy(id = ref.key.orEmpty())).await()
        }
    }

    suspend fun saveIntroImages(urls: List<String>) {
        runCatching { FirebaseClient.ref(FirebasePaths.INTRO_IMAGES).setValue(urls.filter { it.isNotBlank() }).await() }
    }

    suspend fun savePageRule(pageKey: String, body: String) {
        runCatching { FirebaseClient.ref("${FirebasePaths.APP_SETTINGS}/page_rules/$pageKey").setValue(body).await() }
    }

    suspend fun saveSettings(settings: AppSettings) {
        runCatching {
            FirebaseClient.ref(FirebasePaths.APP_SETTINGS).updateChildren(
                mapOf(
                    "maintenance" to settings.maintenance,
                    "app_version" to settings.appVersion,
                    "app_update_notice" to settings.updateNotice,
                    "app_update_link" to settings.updateLink,
                    "whatsapp_number" to settings.whatsappNumber,
                    "support_link" to settings.supportLink,
                    "how_to_join_link" to settings.howToJoinLink,
                    "referral_target" to settings.referralTarget,
                    "referral_reward" to settings.referralReward,
                    "auto_reply" to settings.autoReply,
                    "contacts" to settings.contacts,
                ),
            ).await()
            authLogger.logAction("saveAppSettings", "app_settings", "version=${settings.appVersion}")
        }
    }

    suspend fun sendPush(title: String, body: String, targetUid: String): Result<String> = runCatching {
        val res = FirebaseClient.functions.getHttpsCallable(CloudFunctionNames.SEND_ADMIN_PUSH)
            .call(mapOf("title" to title, "body" to body, "targetUid" to targetUid)).await()
        @Suppress("UNCHECKED_CAST")
        (res.data as? Map<String, Any?>)?.get("message")?.toString() ?: "Notification sent."
    }

    suspend fun exportBackupJson(): Result<String> = runCatching {
        val snap = FirebaseClient.database.reference.get().await()
        JSONObject(snap.value as? Map<*, *> ?: emptyMap<String, Any>()).toString(2)
    }

    private fun <T> listFlow(path: String, mapper: (DataSnapshot) -> T?): Flow<List<T>> = callbackFlow {
        val ref = FirebaseClient.ref(path)
        val l = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) = Unit.also { trySend(snapshot.children.mapNotNull(mapper).reversed()) }
            override fun onCancelled(error: DatabaseError) = Unit.also { trySend(emptyList()) }
        }
        ref.addValueEventListener(l)
        awaitClose { ref.removeEventListener(l) }
    }
}
