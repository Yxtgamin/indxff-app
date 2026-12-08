package com.indxff.core.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.database.FirebaseDatabase
import com.indxff.core.model.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.tasks.await

data class AuthState(
    val loading: Boolean = false, val uid: String? = null,
    val email: String = "", val verified: Boolean = false,
)

internal fun newReferralCode(): String {
    val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    val r = java.security.SecureRandom()
    return (1..6).map { alphabet[r.nextInt(alphabet.length)] }.joinToString("")
}

object Repos {
    private val db get() = FirebaseDatabase.getInstance()
    val auth = AuthRepository()
    val users = UserRepository()
    val settings = SettingsRepository()
    val catalog = CatalogRepository()
    val gifts = GiftRepository()
    val rewards = RewardRepository()
    val chat = ChatRepository()
    val daily = DailyTasksRepository()

    /** One switch: BuildConfig.USE_CLOUD_FUNCTIONS (gradle.properties: useCloudFunctions). */
    val wallet: WalletRepository by lazy {
        if (WalletRepositoryProvider.useCloudFunctions()) CloudFunctionsWalletRepository()
        else ClientTransactionWalletRepository()
    }

    fun transactions(uid: String): Flow<List<WalletTransaction>> =
        db.getReference("transactions/$uid").snapshots().map { s -> s.children.map(Mappers::transaction).reversed() }
}

class AuthRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseDatabase = FirebaseDatabase.getInstance(),
) {
    fun state(): Flow<AuthState> = callbackFlow {
        val l = FirebaseAuth.AuthStateListener { a ->
            val u = a.currentUser
            trySend(AuthState(false, u?.uid, u?.email ?: "", u?.isEmailVerified == true))
        }
        auth.addAuthStateListener(l)
        awaitClose { auth.removeAuthStateListener(l) }
    }

    fun isVerified(): Boolean = auth.currentUser?.isEmailVerified == true

    suspend fun login(email: String, pass: String): Result<Unit> = runCatching {
        auth.signInWithEmailAndPassword(email.trim(), pass).await(); Unit
    }

    suspend fun register(name: String, email: String, phone: String, pass: String, referral: String = ""): Result<Unit> = runCatching {
        val pd = com.indxff.core.util.Phone.norm(phone)
        com.indxff.core.util.Phone.problem(pd).takeIf { it.isNotEmpty() }?.let { error(it) }
        // same check as the web app: a number can belong to one account only (ignore read errors)
        val taken = runCatching { db.getReference("phone_index/$pd").get().await().value as? String }.getOrNull()
        if (!taken.isNullOrEmpty()) {
            val stillThere = runCatching { db.getReference("users/$taken/username").get().await().exists() }.getOrDefault(true)
            if (stillThere) error("This mobile number is already used by another account.")
        }
        val u = auth.createUserWithEmailAndPassword(email.trim(), pass).await().user ?: error("Registration failed")
        runCatching { db.getReference("phone_index/$pd").setValue(u.uid).await() }
        db.getReference("users/${u.uid}").setValue(mapOf(
            "username" to name.trim().replace(Regex("\\s+"), " "), "email" to email.trim(), "phone" to "+91$pd",
            "deposit" to 0, "winning" to 0, "role" to "user",
            "referralCode" to newReferralCode(), "referCount" to 0,
            "createdAt" to com.google.firebase.database.ServerValue.TIMESTAMP,
        ) + (if (referral.isNotBlank()) mapOf("referredBy" to referral.trim()) else emptyMap())).await()
        u.sendEmailVerification().await()
        Unit
    }

    /** Google login: the id token comes from Credential Manager (app-user). Creates the profile on first login. */
    suspend fun signInWithGoogle(idToken: String): Result<Unit> = runCatching {
        val cred = com.google.firebase.auth.GoogleAuthProvider.getCredential(idToken, null)
        val u = auth.signInWithCredential(cred).await().user ?: error("Google sign-in failed")
        val ref = db.getReference("users/${u.uid}")
        if (!ref.get().await().exists()) {
            ref.setValue(mapOf(
                "username" to (u.displayName ?: "Player"), "email" to (u.email ?: ""), "phone" to "",
                "profile_pic" to (u.photoUrl?.toString() ?: ""), "deposit" to 0, "winning" to 0, "role" to "user",
                "createdAt" to com.google.firebase.database.ServerValue.TIMESTAMP,
            )).await()
        }
        Unit
    }

    suspend fun resendVerification(): Result<Unit> = runCatching {
        auth.currentUser?.sendEmailVerification()?.await(); Unit
    }

    /** Reloads the user and returns true when the email is now verified. */
    suspend fun reloadVerified(): Boolean {
        runCatching { auth.currentUser?.reload()?.await() }
        val ok = isVerified()
        if (ok) auth.currentUser?.uid?.let { runCatching { creditReferralIfAny(it) } }
        return ok
    }

    /** The friend who gave the code gets +1 only after this new user verified a real email. */
    private suspend fun creditReferralIfAny(uid: String) {
        val meRef = db.getReference("users/$uid")
        val me = meRef.get().await()
        val by = me.child("referredBy").value as? String ?: return
        if (by.isEmpty() || me.child("referralCounted").value == true) return
        val hit = db.getReference("users").orderByChild("referralCode").equalTo(by).get().await()
            .children.firstOrNull { it.key != uid } ?: return
        db.getReference("users/${hit.key}/referCount").txnAwait { d ->
            d.value = ((d.value as? Number)?.toLong() ?: 0L) + 1L
            com.google.firebase.database.Transaction.success(d)
        }
        meRef.child("referralCounted").setValue(true).await()
    }

    suspend fun resetPassword(email: String): Result<Unit> = runCatching {
        auth.sendPasswordResetEmail(email.trim()).await(); Unit
    }

    fun signOut() = auth.signOut()

    companion object {
        fun friendly(e: Throwable): String {
            val code = (e as? FirebaseAuthException)?.errorCode
            return when (code) {
                "ERROR_INVALID_EMAIL" -> "That email address looks wrong."
                "ERROR_WRONG_PASSWORD", "ERROR_INVALID_CREDENTIAL" -> "Wrong email or password."
                "ERROR_USER_NOT_FOUND" -> "No account found with this email."
                "ERROR_EMAIL_ALREADY_IN_USE" -> "This email is already registered."
                "ERROR_WEAK_PASSWORD" -> "Password must be at least 6 characters."
                "ERROR_TOO_MANY_REQUESTS" -> "Too many attempts. Please wait a few minutes and try again."
                "ERROR_USER_DISABLED" -> "This account has been disabled."
                else -> e.message ?: "Something went wrong. Please try again."
            }
        }
    }
}

class UserRepository(private val db: FirebaseDatabase = FirebaseDatabase.getInstance()) {
    fun observe(uid: String): Flow<UserProfile?> =
        db.getReference("users/$uid").snapshots().map { if (it.exists()) Mappers.user(it) else null }

    /** Old and Google accounts may have no referral code yet: create one. */
    suspend fun ensureReferralCode(uid: String) {
        runCatching {
            val ref = db.getReference("users/$uid/referralCode")
            if (ref.get().await().value == null) ref.setValue(newReferralCode()).await()
        }
    }

    /** Online / last seen, same fields the HTML uses (users/{uid}/online, lastSeen). */
    fun setOnline(uid: String, online: Boolean) {
        val ref = db.getReference("users/$uid")
        runCatching {
            if (online) ref.child("online").onDisconnect().setValue(false)
            ref.updateChildren(mapOf("online" to online, "lastSeen" to com.google.firebase.database.ServerValue.TIMESTAMP))
        }
    }

    /**
     * Same as the web "Edit Profile": username + phone (+91...) and optionally the photo.
     * photo: null = remove the photo, a data-url = new photo; only used when changePhoto is true.
     */
    suspend fun saveProfile(uid: String, name: String, phoneRaw: String, photo: String?, changePhoto: Boolean, oldPhoneRaw: String): Result<Unit> = runCatching {
        val clean = name.replace(Regex("\\s+"), " ").trim()
        if (clean.length < 2) error("Please enter your name (at least 2 letters).")
        val pd = com.indxff.core.util.Phone.norm(phoneRaw)
        com.indxff.core.util.Phone.problem(pd).takeIf { it.isNotEmpty() }?.let { error(it) }
        val owner = runCatching { db.getReference("phone_index/$pd").get().await().value as? String }.getOrNull()
        if (!owner.isNullOrEmpty() && owner != uid) {
            val stillThere = runCatching { db.getReference("users/$owner/username").get().await().exists() }.getOrDefault(true)
            if (stillThere) error("This mobile number is already used by another account.")
        }
        val updates = HashMap<String, Any?>()
        updates["username"] = clean
        updates["phone"] = "+91$pd"
        if (changePhoto) updates["profile_pic"] = photo   // null removes the node
        db.getReference("users/$uid").updateChildren(updates).await()
        runCatching {
            db.getReference("phone_index/$pd").setValue(uid).await()
            val od = com.indxff.core.util.Phone.norm(oldPhoneRaw)
            if (od.isNotEmpty() && od != pd && db.getReference("phone_index/$od").get().await().value == uid)
                db.getReference("phone_index/$od").removeValue().await()
        }
        runCatching {
            FirebaseAuth.getInstance().currentUser?.updateProfile(
                com.google.firebase.auth.UserProfileChangeRequest.Builder().setDisplayName(clean).build())?.await()
        }
        Unit
    }

    suspend fun setLanguage(uid: String, code: String) {
        runCatching { db.getReference("users/$uid/language").setValue(code).await() }
    }
}

class SettingsRepository(private val db: FirebaseDatabase = FirebaseDatabase.getInstance()) {
    fun observe(): Flow<AppSettings> = combine(
        db.getReference("app_settings").snapshots(),
        db.getReference("intro_images").snapshots(),
        db.getReference("app_config/features").snapshots(),
    ) { s, intro, feat -> Mappers.settings(s, intro, feat) }
}

class CatalogRepository(private val db: FirebaseDatabase = FirebaseDatabase.getInstance()) {
    fun banners(): Flow<List<Banner>> =
        db.getReference("banners").snapshots().map { s -> s.children.map(Mappers::banner).filter { it.image.isNotEmpty() } }

    fun categories(): Flow<List<Category>> =
        db.getReference("categories").snapshots().map { s -> s.children.map(Mappers::category) }

    fun homeRules(): Flow<List<String>> =
        db.getReference("home_rules").snapshots().map { s ->
            s.children.mapNotNull { (it.value as? String) ?: it.str("text", "title", "rule").ifEmpty { null } }
        }

    /** Personal notifications first (red), then global ones, newest first (same order as the HTML). */
    fun notifications(uid: String): Flow<List<AppNotification>> = combine(
        db.getReference("notifications").snapshots(),
        db.getReference("user_notifications/$uid").snapshots(),
    ) { g, p ->
        val personal = p.children.map {
            val ts = it.num("ts").toLong()
            AppNotification("p_${it.key}|$ts", it.str("title"), it.str("body"), "", ts, true)
        }.sortedByDescending { it.ts }
        val global = g.children.reversed().map {
            AppNotification("g_${it.key}|${it.str("date")}", it.str("title"), it.str("body"), it.str("date"), 0L, false)
        }
        personal + global
    }

    fun offerClaims(uid: String): Flow<Set<String>> =
        db.getReference("offer_claims/$uid").snapshots().map { s -> s.children.mapNotNull { it.key }.toSet() }

    fun matches(): Flow<List<Match>> =
        db.getReference("matches").snapshots().map { s -> s.children.map(Mappers::match).sortedBy { it.timestamp } }

    fun participants(matchKey: String): Flow<List<Participant>> =
        db.getReference("match_participants/$matchKey").snapshots().map { s ->
            s.children.map { Participant(it.key ?: "", it.str("ign"), it.str("uid"), it.str("joinedBy")) }
        }

    /** Keys of matches the user joined (same approach as the HTML: read match_participants). */
    fun joinedMatchKeys(uid: String): Flow<Set<String>> =
        db.getReference("match_participants").snapshots().map { s ->
            s.children.filter { m -> m.children.any { it.child("joinedBy").value == uid } }.mapNotNull { it.key }.toSet()
        }
}

class GiftRepository(private val db: FirebaseDatabase = FirebaseDatabase.getInstance()) {
    /** Only codes listed in gift_idx/{uid} AND created by this user are ever returned. */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun myCodes(uid: String): Flow<List<GiftCode>> =
        db.getReference("gift_idx/$uid").snapshots().mapLatest { idx ->
            idx.children.mapNotNull { it.key }.mapNotNull { code ->
                runCatching { db.getReference("gift_codes/$code").get().await() }.getOrNull()
                    ?.takeIf { it.exists() }?.let(Mappers::gift)?.takeIf { it.creator == uid }
            }.sortedByDescending { it.createdAt }
        }
}
