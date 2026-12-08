package com.indxff.core.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.MutableData
import com.google.firebase.database.ServerValue
import com.google.firebase.database.Transaction
import com.google.firebase.functions.FirebaseFunctions
import com.indxff.core.model.JoinPlayer
import com.indxff.core.model.Match
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

internal suspend fun <T> guarded(block: suspend () -> T): WalletResult<T> = try {
    WalletResult.Ok(block())
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    WalletResult.Error(e.message ?: "Something went wrong")
}

/** Preferred: all money logic runs on the server (Cloud Functions, Phase 6). */
class CloudFunctionsWalletRepository(
    private val fn: FirebaseFunctions = FirebaseFunctions.getInstance(),
) : WalletRepository {

    private suspend fun call(name: String, data: Map<String, Any?>): Map<String, Any?> {
        val r = fn.getHttpsCallable(name).call(data).await()
        @Suppress("UNCHECKED_CAST")
        return (r.getData() as? Map<String, Any?>) ?: emptyMap()
    }

    override suspend fun joinMatch(match: Match, players: List<JoinPlayer>) = guarded {
        call(Functions.JOIN_MATCH, mapOf(
            "matchKey" to match.dbKey,
            "players" to players.map { mapOf("ign" to it.ign, "uid" to it.uid) },
        ))
        Unit
    }

    override suspend fun requestWithdraw(amount: Double, method: String, account: String) = guarded {
        call(Functions.REQUEST_WITHDRAW, mapOf("amount" to amount, "method" to method, "account" to account))
        Unit
    }

    override suspend fun giftCreate(amount: Double) = guarded {
        (call(Functions.GIFT_CREATE, mapOf("amount" to amount))["code"] as? String) ?: error("No code returned")
    }

    override suspend fun giftClaim(code: String) = guarded {
        (call(Functions.GIFT_CLAIM, mapOf("code" to code))["amount"] as? Number)?.toDouble() ?: 0.0
    }

    override suspend fun giftCancel(code: String) = guarded {
        call(Functions.GIFT_CANCEL, mapOf("code" to code))
        Unit
    }
}

/** Fallback (same logic as the HTML app): Realtime Database transactions on the device. */
class ClientTransactionWalletRepository(
    private val db: FirebaseDatabase = FirebaseDatabase.getInstance(),
) : WalletRepository {

    private data class Split(val fromDep: Double, val fromWin: Double)

    private fun uid(): String = FirebaseAuth.getInstance().currentUser?.uid ?: error("Please sign in again.")

    private suspend fun DatabaseReference.txn(handler: (MutableData) -> Transaction.Result): DataSnapshot? =
        suspendCancellableCoroutine { cont ->
            runTransaction(object : Transaction.Handler {
                override fun doTransaction(currentData: MutableData): Transaction.Result = handler(currentData)
                override fun onComplete(error: DatabaseError?, committed: Boolean, currentData: DataSnapshot?) {
                    if (error != null) cont.resumeWithException(error.toException())
                    else cont.resume(if (committed) currentData else null)
                }
            })
        }

    /** Takes `amount` from deposit first, then winning (or only winning). Returns the split, or null if not enough. */
    private suspend fun debit(uid: String, amount: Double, onlyWinning: Boolean = false): Split? {
        var split: Split? = null
        val snap = db.getReference("users/$uid").txn { d ->
            if (d.value == null) return@txn Transaction.success(d)
            val dep = (d.child("deposit").value as? Number)?.toDouble() ?: 0.0
            val win = (d.child("winning").value as? Number)?.toDouble() ?: 0.0
            val fd = if (onlyWinning) 0.0 else minOf(dep, amount)
            val fw = amount - fd
            if (fw > win + 1e-9) return@txn Transaction.abort()
            d.child("deposit").value = dep - fd
            d.child("winning").value = win - fw
            split = Split(fd, fw)
            Transaction.success(d)
        }
        return if (snap == null) null else split
    }

    private suspend fun credit(uid: String, field: String, amount: Double) {
        if (amount <= 0.0) return
        db.getReference("users/$uid/$field").txn { d ->
            d.value = ((d.value as? Number)?.toDouble() ?: 0.0) + amount
            Transaction.success(d)
        }
    }

    private suspend fun record(uid: String, type: String, method: String, amount: Double, status: String = "Success", extra: Map<String, Any?> = emptyMap()) {
        val date = SimpleDateFormat("d/M/yyyy, h:mm:ss a", Locale.US).format(Date())
        db.getReference("transactions/$uid").push().setValue(
            mapOf("type" to type, "method" to method, "amount" to amount, "status" to status, "date" to date) + extra
        ).await()
    }

    override suspend fun joinMatch(match: Match, players: List<JoinPlayer>) = guarded {
        val uid = uid()
        if (match.total > 0 && match.joined >= match.total) error("This match is full.")
        val pRef = db.getReference("match_participants/${match.dbKey}")
        val existing = pRef.get().await()
        if (existing.children.any { it.child("joinedBy").value == uid }) error("You have already joined this match.")
        if (match.entry > 0.0) debit(uid, match.entry) ?: error("Not enough balance to join this match.")
        for (p in players) {
            pRef.push().setValue(mapOf("ign" to p.ign, "uid" to p.uid, "joinedBy" to uid)).await()
        }
        db.getReference("matches/${match.dbKey}/joined").txn { d ->
            d.value = ((d.value as? Number)?.toLong() ?: 0L) + 1L
            Transaction.success(d)
        }
        Unit
    }

    override suspend fun requestWithdraw(amount: Double, method: String, account: String) = guarded {
        val uid = uid()
        if (amount <= 0.0) error("Enter a valid amount.")
        debit(uid, amount, onlyWinning = true) ?: error("Not enough winning balance.")
        record(uid, "Withdraw", method, amount, status = "Pending", extra = mapOf("account" to account, "reserved" to true))
        Unit
    }

    // Gift codes use the SAME fields as the web app (status active|claimed|cancelled, creator_uid, claimed_by, created),
    // so a code made in one app can be claimed in the other.
    private fun myName(): String = FirebaseAuth.getInstance().currentUser?.displayName ?: ""

    override suspend fun giftCreate(amount: Double) = guarded {
        val uid = uid()
        if (amount < 1.0) error("Minimum gift is ₹1.")
        val split = debit(uid, amount) ?: error("Not enough balance.")
        var code: String? = null
        try {
            for (i in 0 until 6) {
                if (code != null) break
                val c = newCode()
                val now = System.currentTimeMillis()
                val committed = db.getReference("gift_codes/$c").txn { d ->
                    if (d.value != null) return@txn Transaction.abort()   // code exists, try another
                    d.value = mapOf(
                        "code" to c, "amount" to amount, "fromDep" to split.fromDep, "fromWin" to split.fromWin,
                        "creator_uid" to uid, "creator_name" to myName(), "status" to "active", "created" to now,
                    )
                    Transaction.success(d)
                }
                if (committed != null) code = c
            }
            if (code == null) error("Could not create a code. Please try again.")
            runCatching { db.getReference("gift_idx/$uid/$code").setValue(mapOf("amount" to amount, "created" to System.currentTimeMillis())).await() }
        } catch (e: Exception) {
            credit(uid, "deposit", split.fromDep)
            credit(uid, "winning", split.fromWin)
            throw e
        }
        record(uid, "Gift Sent", "Gift Code", amount, status = "Completed", extra = mapOf("trxId" to code))
        code!!
    }

    override suspend fun giftClaim(code: String) = guarded {
        val uid = uid()
        val clean = code.trim().uppercase()
        val snap = db.getReference("gift_codes/$clean").txn { d ->
            if (d.value == null) return@txn Transaction.success(d)   // wait for the real data from the server
            if (d.child("status").value != "active") return@txn Transaction.abort()
            if (d.child("creator_uid").value == uid) return@txn Transaction.abort()
            d.child("status").value = "claimed"
            d.child("claimed_by").value = uid
            d.child("claimed_name").value = myName()
            d.child("claimed_at").value = System.currentTimeMillis()
            Transaction.success(d)
        }
        if (snap == null || snap.child("claimed_by").value != uid || snap.child("status").value != "claimed")
            error("This code is invalid, already used, cancelled, or your own.")
        val amount = (snap.child("amount").value as? Number)?.toDouble() ?: 0.0
        try {
            credit(uid, "deposit", amount)
        } catch (e: Exception) {
            // could not add the money: give the code back so it is not lost (same as the web)
            runCatching {
                db.getReference("gift_codes/$clean").txn { d ->
                    if (d.child("claimed_by").value == uid && d.child("status").value == "claimed") {
                        d.child("status").value = "active"; d.child("claimed_by").value = null
                        d.child("claimed_name").value = null; d.child("claimed_at").value = null
                        Transaction.success(d)
                    } else Transaction.abort()
                }
            }
            throw e
        }
        record(uid, "Gift Received", "Gift Code", amount, status = "Completed", extra = mapOf("trxId" to clean))
        amount
    }

    override suspend fun giftCancel(code: String) = guarded {
        val uid = uid()
        val clean = code.trim().uppercase()
        val snap = db.getReference("gift_codes/$clean").txn { d ->
            if (d.value == null) return@txn Transaction.success(d)
            if (d.child("status").value != "active" || d.child("creator_uid").value != uid) return@txn Transaction.abort()
            d.child("status").value = "cancelled"
            d.child("cancelled_at").value = System.currentTimeMillis()
            Transaction.success(d)
        }
        if (snap == null || snap.child("status").value != "cancelled") error("This code was already used or cancelled.")
        val fd = (snap.child("fromDep").value as? Number)?.toDouble() ?: 0.0
        val fw = (snap.child("fromWin").value as? Number)?.toDouble() ?: 0.0
        credit(uid, "deposit", fd)
        credit(uid, "winning", fw)
        record(uid, "Gift Refund", "Gift Code", fd + fw, status = "Completed", extra = mapOf("trxId" to clean))
        Unit
    }

    private fun newCode(): String {
        // alphabet without 0, O, 1, I
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val r = SecureRandom()
        fun part() = (1..4).map { alphabet[r.nextInt(alphabet.length)] }.joinToString("")
        return "GIFT-${part()}-${part()}"
    }
}
