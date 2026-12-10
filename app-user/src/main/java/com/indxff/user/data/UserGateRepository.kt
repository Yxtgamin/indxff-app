package com.indxff.user.data

import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener
import com.indxff.core.data.FirebaseClient
import com.indxff.core.data.FirebasePaths
import com.indxff.core.model.AppSettings
import com.indxff.core.model.ContactLink
import com.indxff.core.model.MaintenanceConfig
import com.indxff.core.model.UserProfile
import com.indxff.core.model.UserRequest
import com.indxff.core.util.ValidationUtils
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom

data class DeviceLockCheck(
    val allowed: Boolean,
    val lockedEmail: String = "",
)

class UserGateRepository {

    fun observeAppSettings(): Flow<AppSettings> = callbackFlow {
        val ref = FirebaseClient.ref(FirebasePaths.APP_SETTINGS)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val maintSnap = snapshot.child("maintenance")
                val maint = MaintenanceConfig(
                    on = maintSnap.child("on").getValue(Boolean::class.java) == true,
                    message = maintSnap.child("message").getValue(String::class.java)
                        ?: "The app is under maintenance. Please come back shortly.",
                )
                val contacts = snapshot.child("contacts").children.mapNotNull { c ->
                    ContactLink(
                        id = c.key.orEmpty(),
                        label = c.child("label").getValue(String::class.java)
                            ?: c.child("name").getValue(String::class.java).orEmpty(),
                        value = c.child("value").getValue(String::class.java)
                            ?: c.child("url").getValue(String::class.java).orEmpty(),
                        type = c.child("type").getValue(String::class.java) ?: "url",
                    )
                }
                val pageRules = mutableMapOf<String, String>()
                snapshot.child("page_rules").children.forEach { child ->
                    val k = child.key.orEmpty()
                    val v = child.getValue(String::class.java)
                        ?: child.child("text").getValue(String::class.java).orEmpty()
                    if (k.isNotBlank() && v.isNotBlank()) pageRules[k] = v
                }

                trySend(
                    AppSettings(
                        maintenance = maint,
                        appVersion = snapshot.child("app_version").getValue(String::class.java) ?: "1.0.0",
                        updateNotice = snapshot.child("app_update_notice").getValue(String::class.java).orEmpty(),
                        updateLink = snapshot.child("app_update_link").getValue(String::class.java).orEmpty(),
                        whatsappNumber = snapshot.child("whatsapp_number").getValue(String::class.java).orEmpty(),
                        supportLink = snapshot.child("support_link").getValue(String::class.java).orEmpty(),
                        howToJoinLink = snapshot.child("how_to_join_link").getValue(String::class.java).orEmpty(),
                        referralTarget = (snapshot.child("referral_target").getValue(Long::class.java) ?: 5L).toInt(),
                        referralReward = snapshot.child("referral_reward").getValue(Double::class.java) ?: 20.0,
                        contacts = contacts,
                        pageRules = pageRules,
                        themeId = snapshot.child("theme").getValue(String::class.java) ?: "ocean",
                    ),
                )
            }

            override fun onCancelled(error: DatabaseError) {
                trySend(AppSettings())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun observeIntroImages(): Flow<List<String>> = callbackFlow {
        val ref = FirebaseClient.ref(FirebasePaths.INTRO_IMAGES)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val urls = snapshot.children.mapNotNull { child ->
                    child.getValue(String::class.java)
                        ?: child.child("url").getValue(String::class.java)
                        ?: child.child("image").getValue(String::class.java)
                }.filter { it.isNotBlank() }
                trySend(urls)
            }

            override fun onCancelled(error: DatabaseError) {
                trySend(emptyList())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun observeUserProfile(uid: String): Flow<Pair<Boolean, UserProfile?>> = callbackFlow {
        val ref = FirebaseClient.ref(FirebasePaths.user(uid))
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (!snapshot.exists()) {
                    trySend(false to null)
                    return
                }
                val profile = snapshot.getValue(UserProfile::class.java)?.copy(uid = uid)
                trySend(true to profile)
            }

            override fun onCancelled(error: DatabaseError) {
                trySend(false to null)
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    suspend fun checkDeviceLock(deviceId: String, uid: String, email: String): DeviceLockCheck {
        return runCatching {
            val ref = FirebaseClient.ref("${FirebasePaths.DEVICE_LINKS}/$deviceId")
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.setValue(mapOf("uid" to uid, "email" to email, "linkedAt" to System.currentTimeMillis())).await()
                DeviceLockCheck(allowed = true)
            } else {
                val linkedUid = snap.child("uid").getValue(String::class.java).orEmpty()
                val linkedEmail = snap.child("email").getValue(String::class.java).orEmpty()
                if (linkedUid.isBlank() || linkedUid == uid) {
                    DeviceLockCheck(allowed = true)
                } else {
                    DeviceLockCheck(allowed = false, lockedEmail = linkedEmail)
                }
            }
        }.getOrElse { DeviceLockCheck(allowed = true) }
    }

    suspend fun createInitialUserProfile(
        uid: String,
        username: String,
        email: String,
        phone: String,
        referredByCode: String,
        languageCode: String,
    ): Result<Unit> = runCatching {
        val normalizedPhone = ValidationUtils.normalizePhone(phone)
        val phoneRef = FirebaseClient.ref("${FirebasePaths.PHONE_INDEX}/$normalizedPhone")
        if (normalizedPhone.isNotBlank()) {
            val phoneSnap = phoneRef.get().await()
            val owner = phoneSnap.getValue(String::class.java)
            if (!owner.isNullOrBlank() && owner != uid) {
                error("This phone number is already linked to another account.")
            }
        }

        val myRefCode = buildReferralCode(uid)
        val profileData = mapOf(
            "uid" to uid,
            "username" to username.trim(),
            "name" to username.trim(),
            "email" to email.trim(),
            "phone" to normalizedPhone,
            "deposit" to 0.0,
            "winning" to 0.0,
            "matches" to 0,
            "role" to "user",
            "banned" to false,
            "referralCode" to myRefCode,
            "referredBy" to referredByCode.trim().uppercase(),
            "language" to languageCode,
            "createdAt" to System.currentTimeMillis(),
            "lastSeen" to System.currentTimeMillis(),
        )
        FirebaseClient.ref(FirebasePaths.user(uid)).setValue(profileData).await()
        if (normalizedPhone.isNotBlank()) {
            phoneRef.setValue(uid).await()
        }
    }

    suspend fun submitDeleteAccountRequest(uid: String, reason: String): Result<Unit> = runCatching {
        val ref = FirebaseClient.ref(FirebasePaths.USER_REQUESTS).push()
        val req = UserRequest(
            id = ref.key.orEmpty(),
            uid = uid,
            type = "DELETE_ACCOUNT",
            message = reason.trim().ifBlank { "User requested account deletion." },
            status = "Pending",
            createdAt = System.currentTimeMillis(),
        )
        ref.setValue(req).await()
    }

    suspend fun updateUserLanguage(uid: String, code: String) {
        runCatching {
            FirebaseClient.ref("${FirebasePaths.USERS}/$uid/language").setValue(code).await()
        }
    }

    private fun buildReferralCode(uid: String): String {
        val prefix = uid.take(4).uppercase()
        val rnd = (1000 + SecureRandom().nextInt(9000)).toString()
        return "IND$prefix$rnd"
    }
}
