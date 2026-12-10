package com.indxff.core.model

import com.google.firebase.database.IgnoreExtraProperties
import com.google.firebase.database.PropertyName

@IgnoreExtraProperties
data class BanInfo(
    val until: Long = 0L,
    val reason: String = "",
    val duration: String = "",
    val by: String = "",
    val at: Long = 0L,
)

@IgnoreExtraProperties
data class UserProfile(
    val uid: String = "",
    val username: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    @get:PropertyName("profile_pic") @set:PropertyName("profile_pic")
    var profilePic: String = "",
    // Non-redeemable virtual points balances (HTML used deposit + winning keys)
    val deposit: Double = 0.0,
    val winning: Double = 0.0,
    val balance: Double = 0.0,
    val matches: Int = 0,
    val role: String = "user", // user | moderator | admin
    val banned: Boolean = false,
    val ban: BanInfo? = null,
    val referralCode: String = "",
    val referredBy: String = "",
    val referCount: Int = 0,
    val referConsumed: Int = -1,
    val rewardClaimed: Boolean = false,
    val language: String = "en",
    val themeId: String = "ocean",
    val fontId: String = "",
    val online: Boolean = false,
    val lastSeen: Long = 0L,
    val createdAt: Long = 0L,
    val fcmToken: String = "",
) {
    val displayName: String
        get() = username.ifBlank { name }.ifBlank { "Player" }

    val mainVirtualPoints: Double
        get() = if (deposit > 0.0) deposit else balance
}

@IgnoreExtraProperties
data class ModReport(
    val id: String = "",
    val reporterUid: String = "",
    val targetUid: String = "",
    val reason: String = "",
    val context: String = "",
    val status: String = "Pending",
    val createdAt: Long = 0L,
)

@IgnoreExtraProperties
data class UserRequest(
    val id: String = "",
    val uid: String = "",
    val type: String = "",
    val message: String = "",
    val status: String = "Pending",
    val createdAt: Long = 0L,
)

data class AppLanguage(
    val code: String,
    val nativeName: String,
    val englishName: String,
)

/**
 * Matches the 6 languages defined in update_user.html (LANGS).
 */
val SUPPORTED_LANGUAGES = listOf(
    AppLanguage("en", "English", "English"),
    AppLanguage("bn", "বাংলা", "Bengali"),
    AppLanguage("hi", "हिन्दी", "Hindi"),
    AppLanguage("ta", "தமிழ்", "Tamil"),
    AppLanguage("te", "తెలుగు", "Telugu"),
    AppLanguage("mr", "मराठी", "Marathi"),
)
