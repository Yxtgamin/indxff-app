package com.indxff.admin.data

import com.google.firebase.auth.FirebaseUser
import com.indxff.core.data.AuthRepository
import com.indxff.core.data.FirebaseClient
import com.indxff.core.data.FirebasePaths
import com.indxff.core.model.ActivityLogEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await

class AdminAuthRepository {
    private val authRepo = AuthRepository()

    fun observeAuthUser(): Flow<FirebaseUser?> = authRepo.observeAuthUser()
    val currentUser: FirebaseUser? get() = authRepo.currentUser

    suspend fun signInAdmin(email: String, password: String): Result<Boolean> = runCatching {
        authRepo.signInWithEmail(email, password).getOrThrow()
        isCurrentUserAdmin()
    }

    suspend fun isCurrentUserAdmin(): Boolean {
        val user = authRepo.currentUser ?: return false
        val tokenClaim = runCatching {
            user.getIdToken(false).await().claims["admin"] == true
        }.getOrDefault(false)
        if (tokenClaim) return true
        val role = runCatching {
            FirebaseClient.ref("${FirebasePaths.USERS}/${user.uid}/role").get().await().getValue(String::class.java)
        }.getOrNull()
        return role == "admin"
    }

    suspend fun logAction(action: String, target: String, details: String) {
        val uid = authRepo.currentUser?.uid ?: return
        runCatching {
            val name = FirebaseClient.ref("${FirebasePaths.USERS}/$uid/username").get().await()
                .getValue(String::class.java) ?: "Admin"
            val ref = FirebaseClient.ref(FirebasePaths.ADMIN_ACTIVITY_LOG).push()
            ref.setValue(
                ActivityLogEntry(
                    id = ref.key.orEmpty(),
                    actorUid = uid,
                    actorName = name,
                    action = action,
                    target = target,
                    details = details,
                    createdAt = System.currentTimeMillis(),
                ),
            ).await()
        }
    }

    fun signOut() = authRepo.signOut()
}
