package com.indxff.admin.data

import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener
import com.indxff.core.data.FirebaseClient
import com.indxff.core.data.FirebasePaths
import com.indxff.core.model.ActivityLogEntry
import com.indxff.core.model.BanInfo
import com.indxff.core.model.GiftCode
import com.indxff.core.model.ModReport
import com.indxff.core.model.UserProfile
import com.indxff.core.model.UserRequest
import com.indxff.core.model.WalletTransaction
import com.indxff.core.util.ValidationUtils
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AdminUsersAndGiftsRepository(private val authLogger: AdminAuthRepository) {

    fun observeUsers(): Flow<List<UserProfile>> = listFlow(FirebasePaths.USERS) { snap ->
        snap.getValue(UserProfile::class.java)?.copy(uid = snap.key.orEmpty())
    }.let { flow ->
        callbackFlow {
            val ref = FirebaseClient.ref(FirebasePaths.USERS)
            val l = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val list = snapshot.children.mapNotNull {
                        it.getValue(UserProfile::class.java)?.copy(uid = it.key.orEmpty())
                    }.sortedByDescending { it.createdAt }
                    trySend(list)
                }

                override fun onCancelled(error: DatabaseError) = Unit.also { trySend(emptyList()) }
            }
            ref.addValueEventListener(l)
            awaitClose { ref.removeEventListener(l) }
        }
    }

    fun observeModReports(): Flow<List<ModReport>> = listFlow(FirebasePaths.MOD_REPORTS) { snap ->
        snap.getValue(ModReport::class.java)?.copy(id = snap.key.orEmpty())
    }

    fun observeUserRequests(): Flow<List<UserRequest>> = listFlow(FirebasePaths.USER_REQUESTS) { snap ->
        snap.getValue(UserRequest::class.java)?.copy(id = snap.key.orEmpty())
    }

    fun observeGiftCodes(): Flow<List<GiftCode>> = listFlow(FirebasePaths.GIFT_CODES) { snap ->
        snap.getValue(GiftCode::class.java)?.copy(code = snap.key.orEmpty())
    }

    fun observeActivityLog(): Flow<List<ActivityLogEntry>> = listFlow(FirebasePaths.ADMIN_ACTIVITY_LOG) { snap ->
        snap.getValue(ActivityLogEntry::class.java)?.copy(id = snap.key.orEmpty())
    }

    suspend fun adjustVirtualPoints(uid: String, delta: Double, bucket: String, note: String): Result<Unit> = runCatching {
        val userRef = FirebaseClient.ref(FirebasePaths.user(uid))
        val snap = userRef.get().await()
        val cur = snap.getValue(UserProfile::class.java) ?: error("User not found.")
        if (bucket == "winning") {
            val next = (cur.winning + delta).coerceAtLeast(0.0)
            userRef.child("winning").setValue(next).await()
        } else {
            val next = (cur.mainVirtualPoints + delta).coerceAtLeast(0.0)
            userRef.updateChildren(mapOf("deposit" to next, "balance" to next)).await()
        }
        val txRef = FirebaseClient.ref(FirebasePaths.userTransactions(uid)).push()
        val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        txRef.setValue(
            WalletTransaction(
                id = txRef.key.orEmpty(),
                type = if (delta >= 0) "Admin Credit" else "Admin Debit",
                method = note.ifBlank { "Admin Adjustment" },
                amount = kotlin.math.abs(delta),
                status = "Completed",
                date = dateStr,
                createdAt = System.currentTimeMillis(),
            ),
        ).await()
        authLogger.logAction("adjustVirtualPoints", uid, "$bucket delta=$delta note=$note")
    }

    suspend fun setUserBan(uid: String, banned: Boolean, reason: String, days: Int): Result<Unit> = runCatching {
        val until = if (banned && days > 0) System.currentTimeMillis() + days * 86_400_000L else 0L
        val adminUid = authLogger.currentUser?.uid.orEmpty()
        val updates = mutableMapOf<String, Any?>("banned" to banned)
        updates["ban"] = if (banned) {
            BanInfo(until = until, reason = reason.trim(), duration = if (days > 0) "${days}d" else "Permanent", by = adminUid, at = System.currentTimeMillis())
        } else {
            null
        }
        FirebaseClient.ref(FirebasePaths.user(uid)).updateChildren(updates).await()
        authLogger.logAction(if (banned) "banUser" else "unbanUser", uid, reason)
    }

    suspend fun updateUserRole(uid: String, role: String): Result<Unit> = runCatching {
        FirebaseClient.ref("${FirebasePaths.USERS}/$uid/role").setValue(role).await()
        authLogger.logAction("updateUserRole", uid, "role=$role")
    }

    suspend fun deleteUserRecord(user: UserProfile): Result<Unit> = runCatching {
        if (user.email.isNotBlank()) {
            FirebaseClient.ref(FirebasePaths.DELETED_EMAILS).push()
                .setValue(mapOf("email" to user.email.lowercase(), "uid" to user.uid, "at" to System.currentTimeMillis())).await()
        }
        FirebaseClient.ref(FirebasePaths.user(user.uid)).removeValue().await()
        authLogger.logAction("deleteUser", user.uid, user.email)
    }

    suspend fun resolveModReport(id: String, status: String) {
        runCatching {
            FirebaseClient.ref("${FirebasePaths.MOD_REPORTS}/$id/status").setValue(status).await()
            authLogger.logAction("resolveModReport", id, status)
        }
    }

    suspend fun resolveUserRequest(id: String, status: String) {
        runCatching {
            FirebaseClient.ref("${FirebasePaths.USER_REQUESTS}/$id/status").setValue(status).await()
            authLogger.logAction("resolveUserRequest", id, status)
        }
    }

    suspend fun createAdminGiftCodes(amount: Double, count: Int): Result<Int> = runCatching {
        val adminUid = authLogger.currentUser?.uid ?: "admin"
        val now = System.currentTimeMillis()
        var created = 0
        repeat(count.coerceIn(1, 25)) {
            val code = ValidationUtils.generateGiftCode()
            val entry = GiftCode(code = code, amount = amount, creator = adminUid, status = "active", createdAt = now)
            FirebaseClient.ref(FirebasePaths.giftCode(code)).setValue(entry).await()
            FirebaseClient.ref("${FirebasePaths.GIFT_IDX}/$adminUid/$code").setValue(now).await()
            created++
        }
        authLogger.logAction("createAdminGiftCodes", "gift_codes", "count=$created amount=$amount")
        created
    }

    suspend fun cancelGiftCodeAdmin(code: String) {
        runCatching {
            FirebaseClient.ref(FirebasePaths.giftCode(code)).updateChildren(mapOf("status" to "cancelled", "cancelled" to true)).await()
            authLogger.logAction("cancelGiftCode", code, "cancelled by admin")
        }
    }

    private fun <T> listFlow(path: String, mapper: (DataSnapshot) -> T?): Flow<List<T>> = callbackFlow {
        val ref = FirebaseClient.ref(path)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                trySend(snapshot.children.mapNotNull(mapper).reversed())
            }

            override fun onCancelled(error: DatabaseError) = Unit.also { trySend(emptyList()) }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }
}
