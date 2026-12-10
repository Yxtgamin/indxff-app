package com.indxff.user.data

import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener
import com.indxff.core.data.CloudFunctionNames
import com.indxff.core.data.FirebaseClient
import com.indxff.core.data.FirebasePaths
import com.indxff.core.model.GiftCode
import com.indxff.core.model.WalletTransaction
import com.indxff.core.util.ValidationUtils
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * Virtual Points Wallet & Gift Card Repository.
 * Non-redeemable virtual points only (no real-money deposits or cash withdrawals).
 */
class WalletAndGiftRepository {

    fun observeTransactions(uid: String): Flow<List<WalletTransaction>> = callbackFlow {
        val ref = FirebaseClient.ref(FirebasePaths.userTransactions(uid))
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val items = snapshot.children.mapNotNull { snap ->
                    snap.getValue(WalletTransaction::class.java)?.copy(id = snap.key.orEmpty())
                }.reversed()
                trySend(items)
            }

            override fun onCancelled(error: DatabaseError) {
                trySend(emptyList())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    /**
     * Observes ONLY the signed-in user's own created gift codes via gift_idx/{uid}.
     */
    fun observeMyGiftCodes(uid: String): Flow<List<GiftCode>> = callbackFlow {
        val idxRef = FirebaseClient.ref(FirebasePaths.giftIndex(uid))
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val codes = snapshot.children.mapNotNull { it.key }.reversed()
                if (codes.isEmpty()) {
                    trySend(emptyList())
                    return
                }
                val loaded = mutableListOf<GiftCode>()
                var remaining = codes.size
                codes.forEach { code ->
                    FirebaseClient.ref(FirebasePaths.giftCode(code)).get()
                        .addOnSuccessListener { codeSnap ->
                            val item = codeSnap.getValue(GiftCode::class.java)
                            if (item != null && item.creator == uid) {
                                loaded.add(item.copy(code = code))
                            }
                            remaining--
                            if (remaining == 0) {
                                trySend(loaded.sortedByDescending { it.createdAt })
                            }
                        }
                        .addOnFailureListener {
                            remaining--
                            if (remaining == 0) {
                                trySend(loaded.sortedByDescending { it.createdAt })
                            }
                        }
                }
            }

            override fun onCancelled(error: DatabaseError) {
                trySend(emptyList())
            }
        }
        idxRef.addValueEventListener(listener)
        awaitClose { idxRef.removeEventListener(listener) }
    }

    suspend fun createGiftCode(amountPoints: Double): Result<String> = runCatching {
        val payload = hashMapOf("amount" to amountPoints)
        val result = FirebaseClient.functions
            .getHttpsCallable(CloudFunctionNames.GIFT_CREATE)
            .call(payload)
            .await()
        @Suppress("UNCHECKED_CAST")
        val data = result.data as? Map<String, Any?>
        data?.get("code")?.toString() ?: ValidationUtils.generateGiftCode()
    }

    suspend fun claimGiftCode(rawCode: String): Result<String> = runCatching {
        val code = ValidationUtils.normalizeGiftCode(rawCode)
        val payload = hashMapOf("code" to code)
        val result = FirebaseClient.functions
            .getHttpsCallable(CloudFunctionNames.GIFT_CLAIM)
            .call(payload)
            .await()
        @Suppress("UNCHECKED_CAST")
        val data = result.data as? Map<String, Any?>
        data?.get("message")?.toString() ?: "Gift points added to your virtual balance."
    }

    suspend fun cancelGiftCode(code: String): Result<String> = runCatching {
        val payload = hashMapOf("code" to code)
        val result = FirebaseClient.functions
            .getHttpsCallable(CloudFunctionNames.GIFT_CANCEL)
            .call(payload)
            .await()
        @Suppress("UNCHECKED_CAST")
        val data = result.data as? Map<String, Any?>
        data?.get("message")?.toString() ?: "Gift code cancelled and virtual points refunded."
    }
}
