package com.indxff.user.vm

import com.google.firebase.auth.FirebaseUser
import com.indxff.core.model.AppSettings
import com.indxff.core.model.BanInfo
import com.indxff.core.model.UserProfile
import com.indxff.core.util.ValidationUtils

enum class ActiveGate {
    LOADING,
    MAINTENANCE,
    UPDATE_REQUIRED,
    INTRO,
    LANGUAGE,
    AUTH,
    VERIFY_EMAIL,
    DEVICE_BLOCKED,
    SUSPENDED,
    REMOVED,
    READY,
}

data class AppGateUiState(
    val gate: ActiveGate = ActiveGate.LOADING,
    val firebaseUser: FirebaseUser? = null,
    val profile: UserProfile? = null,
    val settings: AppSettings = AppSettings(),
    val introImages: List<String> = emptyList(),
    val darkTheme: Boolean = true,
    val languageCode: String = "en",
    val deviceBlockedEmail: String = "",
    val banInfo: BanInfo? = null,
    val busy: Boolean = false,
    val error: String? = null,
    val message: String? = null,
    val resendCooldownSec: Int = 0,
    val needsInitialProfileSetup: Boolean = false,
)

internal fun resolveActiveGate(
    state: AppGateUiState,
    installedVersionName: String,
    introCompleted: Boolean,
    languageVisited: Boolean,
    profileLoaded: Boolean,
    profileExists: Boolean,
): ActiveGate {
    if (state.gate == ActiveGate.DEVICE_BLOCKED) return ActiveGate.DEVICE_BLOCKED

    val needsUpdate = state.settings.appVersion.isNotBlank() &&
        ValidationUtils.compareVersions(state.settings.appVersion, installedVersionName) > 0
    if (needsUpdate) return ActiveGate.UPDATE_REQUIRED

    if (state.settings.maintenance.on) return ActiveGate.MAINTENANCE

    if (!introCompleted && state.introImages.isNotEmpty()) return ActiveGate.INTRO

    val user = state.firebaseUser
    if (user == null) {
        return if (!introCompleted && !languageVisited) ActiveGate.LANGUAGE else ActiveGate.AUTH
    }

    val usesPassword = user.providerData.any { it.providerId == "password" }
    if (usesPassword && !user.isEmailVerified) return ActiveGate.VERIFY_EMAIL

    if (!profileLoaded) return ActiveGate.LOADING

    val prof = state.profile
    if (!profileExists || prof == null) return ActiveGate.REMOVED

    val banUntil = prof.ban?.until ?: 0L
    if (prof.banned && (banUntil == 0L || System.currentTimeMillis() < banUntil)) {
        return ActiveGate.SUSPENDED
    }

    return ActiveGate.READY
}
