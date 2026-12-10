package com.indxff.user.vm

import com.indxff.core.data.AuthRepository
import com.indxff.core.util.ValidationUtils
import com.indxff.user.data.UserGateRepository
import com.indxff.user.data.UserPreferences

sealed class RegisterOutcome {
    data class Success(val message: String) : RegisterOutcome()
    data class DeviceBlocked(val maskedEmail: String) : RegisterOutcome()
    data class Error(val message: String) : RegisterOutcome()
}

internal class RegistrationDelegate(
    private val prefs: UserPreferences,
    private val authRepo: AuthRepository,
    private val gateRepo: UserGateRepository,
) {
    suspend fun register(
        name: String,
        email: String,
        phone: String,
        password: String,
        referralCode: String,
        languageCode: String,
    ): RegisterOutcome {
        if (name.trim().length < 2) return RegisterOutcome.Error("Enter a valid player name.")
        if (!ValidationUtils.isValidRealEmail(email)) {
            return RegisterOutcome.Error("Please enter a valid non-disposable email address.")
        }
        if (!ValidationUtils.isValidPhone(phone)) {
            return RegisterOutcome.Error("Enter a valid 10-digit phone number.")
        }
        if (password.length < 6) {
            return RegisterOutcome.Error("Password must be at least 6 characters.")
        }

        val reg = authRepo.registerWithEmail(name, email, password)
        val user = reg.getOrNull()
            ?: return RegisterOutcome.Error(reg.exceptionOrNull()?.localizedMessage ?: "Registration failed.")

        val lock = gateRepo.checkDeviceLock(prefs.getOrCreateDeviceId(), user.uid, email.trim())
        if (!lock.allowed) {
            authRepo.signOut()
            return RegisterOutcome.DeviceBlocked(ValidationUtils.maskEmail(lock.lockedEmail))
        }

        val profRes = gateRepo.createInitialUserProfile(
            uid = user.uid,
            username = name,
            email = email,
            phone = phone,
            referredByCode = referralCode,
            languageCode = languageCode,
        )
        if (profRes.isFailure) {
            return RegisterOutcome.Error(profRes.exceptionOrNull()?.localizedMessage ?: "Failed to create profile.")
        }

        authRepo.sendEmailVerification()
        return RegisterOutcome.Success("Verification email sent. Check your inbox to activate your account.")
    }
}
