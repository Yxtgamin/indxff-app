package com.indxff.core.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ServerValue
import com.google.firebase.database.Transaction
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Offer and referral rewards. Same rules as the HTML app (locks first, then credit).
 * Phase 6 can move these behind Cloud Functions; the screens do not change.
 */
class RewardRepository(private val db: FirebaseDatabase = FirebaseDatabase.getInstance()) {

    private fun uid(): String = FirebaseAuth.getInstance().currentUser?.uid ?: error("Please sign in again.")

    private suspend fun creditDeposit(uid: String, amount: Double) {
        db.getReference("users/$uid/deposit").txnAwait { d ->
            d.value = ((d.value as? Number)?.toDouble() ?: 0.0) + amount
            Transaction.success(d)
        }
    }

    private suspend fun record(uid: String, type: String, method: String, amount: Double, status: String, extra: Map<String, Any?> = emptyMap()) {
        val date = SimpleDateFormat("d/M/yyyy, h:mm:ss a", Locale.US).format(Date())
        db.getReference("transactions/$uid").push().setValue(
            mapOf("type" to type, "method" to method, "amount" to amount, "status" to status, "date" to date) + extra
        ).await()
    }

    private fun sha256(s: String): String =
        MessageDigest.getInstance("SHA-256").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }

    /** proof = data-url of the screenshot. The same screenshot can never be used twice; one reward per offer version. */
    suspend fun claimOffer(offerKey: String, reward: Double, title: String, platform: String, email: String, proof: String) = guarded {
        val uid = uid()
        val h = sha256(proof)
        db.getReference("used_utr/offerproof_${offerKey}_$h").txnAwait { d ->
            if (d.value != null) return@txnAwait Transaction.abort()
            d.value = mapOf("uid" to uid, "t" to ServerValue.TIMESTAMP)
            Transaction.success(d)
        } ?: error("This screenshot was already used. Please upload your own screenshot.")

        db.getReference("offer_claims/$uid/$offerKey").txnAwait { d ->
            if (d.value != null) return@txnAwait Transaction.abort()
            d.value = mapOf("status" to "Approved", "reward" to reward, "title" to title, "platform" to platform,
                "email" to email, "time" to ServerValue.TIMESTAMP)
            Transaction.success(d)
        } ?: error("You have already claimed this offer.")

        creditDeposit(uid, reward)
        record(uid, "Offer Reward", "Offer", reward, "Completed", mapOf("trxId" to offerKey))
        runCatching { db.getReference("offer_proofs/$uid/$offerKey").setValue(proof).await() }
        Unit
    }

    /** Uses up exactly one batch of referrals (extra ones carry over), then pays the reward. */
    suspend fun claimReferral(target: Int, reward: Double) = guarded {
        val uid = uid()
        val me = db.getReference("users/$uid").get().await()
        val total = me.num("referCount").toLong()
        val consumed = if (me.child("referConsumed").value == null) {
            if (me.flag("rewardClaimed")) minOf(total, 5L) else 0L
        } else me.num("referConsumed").toLong()
        if (total - consumed < target) error("You are not eligible for the reward yet.")

        db.getReference("users/$uid/referConsumed").txnAwait { d ->
            val base = (d.value as? Number)?.toLong() ?: consumed
            if (total - base < target) return@txnAwait Transaction.abort()
            d.value = base + target
            Transaction.success(d)
        } ?: error("You are not eligible for the reward yet.")

        creditDeposit(uid, reward)
        db.getReference("users/$uid/rewardClaimed").setValue(true).await()
        record(uid, "Referral Bonus", "System", reward, "Success")
        Unit
    }
}
