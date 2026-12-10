package com.indxff.core.data

import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * Shared Firebase Authentication and verified role helper for both apps.
 * Admin authentication strictly requires verified Firebase Auth credentials and
 * either a custom claim (`admin == true`) or RTDB `users/{uid}/role == "admin"`.
 */
class AuthRepository {

    val currentUser: FirebaseUser?
        get() = FirebaseClient.auth.currentUser

    fun observeAuthUser(): Flow<FirebaseUser?> = callbackFlow {
        val auth = FirebaseClient.auth
        val listener = com.google.firebase.auth.FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser)
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    suspend fun signInWithEmail(email: String, password: String): Result<FirebaseUser> = runCatching {
        val result = FirebaseClient.auth
            .signInWithEmailAndPassword(email.trim(), password)
            .await()
        result.user ?: error("Authenticated user missing.")
    }

    suspend fun registerWithEmail(
        displayName: String,
        email: String,
        password: String,
    ): Result<FirebaseUser> = runCatching {
        val result = FirebaseClient.auth
            .createUserWithEmailAndPassword(email.trim(), password)
            .await()
        val user = result.user ?: error("Registered user missing.")
        if (displayName.isNotBlank()) {
            val request = UserProfileChangeRequest.Builder()
                .setDisplayName(displayName.trim())
                .build()
            user.updateProfile(request).await()
        }
        user
    }

    suspend fun signInWithCredential(credential: AuthCredential): Result<FirebaseUser> = runCatching {
        val result = FirebaseClient.auth.signInWithCredential(credential).await()
        result.user ?: error("Federated user missing.")
    }

    suspend fun sendEmailVerification(): Result<Unit> = runCatching {
        val user = currentUser ?: error("No signed-in user.")
        user.sendEmailVerification().await()
    }

    suspend fun reloadCurrentUser(): Result<FirebaseUser?> = runCatching {
        val user = currentUser
        user?.reload()?.await()
        FirebaseClient.auth.currentUser
    }

    suspend fun sendPasswordReset(email: String): Result<Unit> = runCatching {
        FirebaseClient.auth.sendPasswordResetEmail(email.trim()).await()
    }

    suspend fun verifyAdminRole(): Result<Boolean> = runCatching {
        val user = currentUser ?: return@runCatching false
        val tokenResult = user.getIdToken(true).await()
        val hasAdminClaim = tokenResult.claims["admin"] == true
        if (hasAdminClaim) return@runCatching true

        val roleSnap = FirebaseClient
            .ref("${FirebasePaths.USERS}/${user.uid}/role")
            .get()
            .await()
        roleSnap.getValue(String::class.java)?.equals("admin", ignoreCase = true) == true
    }

    suspend fun syncFcmToken(): Result<String> = runCatching {
        val token = FirebaseClient.messaging.token.await()
        val uid = currentUser?.uid
        if (!uid.isNullOrBlank() && token.isNotBlank()) {
            FirebaseClient.ref("${FirebasePaths.USERS}/$uid/fcmToken").setValue(token).await()
        }
        token
    }

    fun signOut() {
        FirebaseClient.auth.signOut()
    }
}
