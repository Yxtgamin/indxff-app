package com.indxff.user.vm

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.AuthCredential
import com.indxff.core.data.AuthRepository
import com.indxff.core.util.ValidationUtils
import com.indxff.user.BuildConfig
import com.indxff.user.data.UserGateRepository
import com.indxff.user.data.UserPreferences
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AppGateViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = UserPreferences(application)
    private val authRepo = AuthRepository()
    private val gateRepo = UserGateRepository()
    private val registrationDelegate = RegistrationDelegate(prefs, authRepo, gateRepo)

    private val _state = MutableStateFlow(
        AppGateUiState(
            darkTheme = prefs.darkTheme.value,
            languageCode = prefs.languageCode.value,
        ),
    )
    val state: StateFlow<AppGateUiState> = _state.asStateFlow()

    private var profileJob: Job? = null
    private var profileLoaded = false
    private var profileExists = false
    private var deviceCheckedUid: String? = null
    private var introCompletedInSession = prefs.introSeen.value
    private var languageStepVisited = false

    init {
        observePreferences()
        observeSettingsAndIntro()
        observeAuth()
    }

    private fun observePreferences() {
        viewModelScope.launch {
            prefs.darkTheme.collectLatest { dark -> _state.update { it.copy(darkTheme = dark) } }
        }
        viewModelScope.launch {
            prefs.languageCode.collectLatest { lang -> _state.update { it.copy(languageCode = lang) } }
        }
    }

    private fun observeSettingsAndIntro() {
        viewModelScope.launch {
            gateRepo.observeAppSettings().collectLatest { settings ->
                _state.update { it.copy(settings = settings) }
                recomputeGate()
            }
        }
        viewModelScope.launch {
            gateRepo.observeIntroImages().collectLatest { urls ->
                _state.update { it.copy(introImages = urls) }
                recomputeGate()
            }
        }
    }

    private fun observeAuth() {
        viewModelScope.launch {
            authRepo.observeAuthUser().collectLatest { user ->
                profileJob?.cancel()
                profileLoaded = false
                profileExists = false
                _state.update { it.copy(firebaseUser = user, profile = null, banInfo = null) }
                if (user != null) {
                    authRepo.syncFcmToken()
                    observeProfile(user.uid, user.email.orEmpty())
                } else {
                    deviceCheckedUid = null
                    recomputeGate()
                }
            }
        }
    }

    private fun observeProfile(uid: String, email: String) {
        profileJob = viewModelScope.launch {
            gateRepo.observeUserProfile(uid).collectLatest { (exists, profile) ->
                profileLoaded = true
                profileExists = exists
                _state.update {
                    it.copy(
                        profile = profile,
                        banInfo = if (profile?.banned == true) profile.ban else null,
                        needsInitialProfileSetup = !exists &&
                            authRepo.currentUser?.providerData?.any { p -> p.providerId == "google.com" } == true,
                    )
                }
                if (exists && deviceCheckedUid != uid) {
                    deviceCheckedUid = uid
                    val lock = gateRepo.checkDeviceLock(prefs.getOrCreateDeviceId(), uid, email)
                    if (!lock.allowed) {
                        _state.update {
                            it.copy(
                                gate = ActiveGate.DEVICE_BLOCKED,
                                deviceBlockedEmail = ValidationUtils.maskEmail(lock.lockedEmail),
                            )
                        }
                        return@collectLatest
                    }
                }
                recomputeGate()
            }
        }
    }

    private fun recomputeGate() {
        val nextGate = resolveActiveGate(
            state = _state.value,
            installedVersionName = BuildConfig.VERSION_NAME,
            introCompleted = introCompletedInSession,
            languageVisited = languageStepVisited,
            profileLoaded = profileLoaded,
            profileExists = profileExists,
        )
        _state.update { it.copy(gate = nextGate) }
    }

    fun toggleDarkTheme() = prefs.setDarkTheme(!_state.value.darkTheme)

    fun selectLanguage(code: String) {
        prefs.setLanguageCode(code)
        languageStepVisited = true
        _state.value.firebaseUser?.uid?.let { uid ->
            viewModelScope.launch { gateRepo.updateUserLanguage(uid, code) }
        }
        recomputeGate()
    }

    fun completeIntro() {
        introCompletedInSession = true
        prefs.markIntroSeen()
        recomputeGate()
    }

    fun clearNotices() = _state.update { it.copy(error = null, message = null) }

    fun loginWithEmail(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _state.update { it.copy(error = "Please enter your email and password.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null) }
            val res = authRepo.signInWithEmail(email, password)
            _state.update { it.copy(busy = false, error = res.exceptionOrNull()?.localizedMessage) }
        }
    }

    fun registerWithEmail(name: String, email: String, phone: String, password: String, referralCode: String) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null) }
            when (val outcome = registrationDelegate.register(name, email, phone, password, referralCode, _state.value.languageCode)) {
                is RegisterOutcome.Success -> {
                    startCooldown()
                    _state.update { it.copy(busy = false, message = outcome.message) }
                }
                is RegisterOutcome.DeviceBlocked -> {
                    _state.update {
                        it.copy(busy = false, gate = ActiveGate.DEVICE_BLOCKED, deviceBlockedEmail = outcome.maskedEmail)
                    }
                }
                is RegisterOutcome.Error -> _state.update { it.copy(busy = false, error = outcome.message) }
            }
        }
    }

    fun signInWithGoogleCredential(credential: AuthCredential) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null) }
            val res = authRepo.signInWithCredential(credential)
            _state.update { it.copy(busy = false, error = res.exceptionOrNull()?.localizedMessage) }
        }
    }

    fun completeFederatedProfile(phone: String, referralCode: String) {
        val user = _state.value.firebaseUser ?: return
        if (!ValidationUtils.isValidPhone(phone)) {
            _state.update { it.copy(error = "Enter a valid 10-digit phone number.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null) }
            val res = gateRepo.createInitialUserProfile(
                uid = user.uid,
                username = user.displayName ?: "Player",
                email = user.email.orEmpty(),
                phone = phone,
                referredByCode = referralCode,
                languageCode = _state.value.languageCode,
            )
            _state.update { it.copy(busy = false, error = res.exceptionOrNull()?.localizedMessage) }
        }
    }

    fun resendVerificationEmail() {
        if (_state.value.resendCooldownSec > 0) return
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null) }
            val res = authRepo.sendEmailVerification()
            if (res.isSuccess) startCooldown()
            _state.update {
                it.copy(
                    busy = false,
                    message = if (res.isSuccess) "Verification email sent." else null,
                    error = res.exceptionOrNull()?.localizedMessage,
                )
            }
        }
    }

    fun refreshEmailVerification() {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null) }
            val res = authRepo.reloadCurrentUser()
            val refreshed = res.getOrNull()
            _state.update {
                it.copy(
                    busy = false,
                    firebaseUser = refreshed,
                    error = if (refreshed?.isEmailVerified == false) {
                        "Email is not verified yet. Check your inbox and tap again."
                    } else {
                        res.exceptionOrNull()?.localizedMessage
                    },
                )
            }
            recomputeGate()
        }
    }

    fun sendPasswordReset(email: String) {
        if (!ValidationUtils.isValidRealEmail(email)) {
            _state.update { it.copy(error = "Enter a valid email address.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null) }
            val res = authRepo.sendPasswordReset(email)
            _state.update {
                it.copy(
                    busy = false,
                    message = if (res.isSuccess) "Password reset link sent to $email." else null,
                    error = res.exceptionOrNull()?.localizedMessage,
                )
            }
        }
    }

    fun requestAccountDeletion(reason: String) {
        val uid = _state.value.firebaseUser?.uid ?: return
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null) }
            val res = gateRepo.submitDeleteAccountRequest(uid, reason)
            _state.update {
                it.copy(
                    busy = false,
                    message = if (res.isSuccess) "Deletion request submitted to admin." else null,
                    error = res.exceptionOrNull()?.localizedMessage,
                )
            }
        }
    }

    fun signOut() {
        authRepo.signOut()
        deviceCheckedUid = null
        _state.update {
            it.copy(firebaseUser = null, profile = null, banInfo = null, deviceBlockedEmail = "", gate = ActiveGate.AUTH)
        }
    }

    private fun startCooldown() {
        viewModelScope.launch {
            for (sec in 60 downTo 0) {
                _state.update { it.copy(resendCooldownSec = sec) }
                if (sec > 0) delay(1000)
            }
        }
    }
}
