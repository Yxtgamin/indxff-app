package com.indxff.admin

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.indxff.core.data.AuthRepository
import com.indxff.core.data.AuthState
import com.indxff.core.data.Repos
import com.indxff.core.model.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class Session(val loading: Boolean = true, val uid: String? = null, val isOwner: Boolean = false)

@OptIn(ExperimentalCoroutinesApi::class)
class AdminViewModel(app: Application) : AndroidViewModel(app) {
    private val lazily = SharingStarted.WhileSubscribed(5000)

    private val authState: StateFlow<AuthState> = Repos.auth.state().stateIn(viewModelScope, SharingStarted.Eagerly, AuthState(loading = true))

    val session: StateFlow<Session> = authState.flatMapLatest { a ->
        when {
            a.loading -> flowOf(Session(loading = true))
            a.uid == null -> flowOf(Session(loading = false))
            else -> AdminRepo.roleFlow(a.uid!!).map { Session(false, a.uid, it == "owner") }
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, Session())

    val users = AdminRepo.users().stateIn(viewModelScope, lazily, emptyList())
    val matchCount = AdminRepo.matchCount().stateIn(viewModelScope, lazily, 0)
    val withdraws = AdminRepo.withdraws().stateIn(viewModelScope, lazily, emptyList())
    val matches = TournamentRepo.matches().stateIn(viewModelScope, lazily, emptyList())
    val categories = TournamentRepo.categories().stateIn(viewModelScope, lazily, emptyList())
    val banners = TournamentRepo.banners().stateIn(viewModelScope, lazily, emptyList())
    val settings = ExtrasRepo.settings().stateIn(viewModelScope, lazily, SettingsData())
    val notices = ExtrasRepo.notices().stateIn(viewModelScope, lazily, emptyList())
    val adminLog = ExtrasRepo.adminLog().stateIn(viewModelScope, lazily, emptyList())

    // ---- brute-force protection: 5 wrong tries lock the button for 30 seconds (kept across app restarts) ----
    private val prefs = app.getSharedPreferences("admin_login", android.content.Context.MODE_PRIVATE)
    private val _lockUntil = MutableStateFlow(prefs.getLong("lockUntil", 0L))
    val lockUntil: StateFlow<Long> = _lockUntil
    private var fails = prefs.getInt("fails", 0)

    fun login(pass: String, done: (String?) -> Unit) {
        val now = System.currentTimeMillis()
        if (now < _lockUntil.value) return done("Too many wrong tries. Please wait.")
        viewModelScope.launch {
            val err = AdminRepo.login(pass).exceptionOrNull()
            if (err == null) {
                fails = 0; prefs.edit().putInt("fails", 0).apply()
                done(null)
            } else {
                fails += 1
                if (fails >= 5) {
                    fails = 0
                    _lockUntil.value = System.currentTimeMillis() + 30_000
                    prefs.edit().putLong("lockUntil", _lockUntil.value).apply()
                }
                prefs.edit().putInt("fails", fails).apply()
                val code = (err as? com.google.firebase.auth.FirebaseAuthException)?.errorCode
                done(when (code) {
                    "ERROR_WRONG_PASSWORD", "ERROR_INVALID_CREDENTIAL" -> "Wrong password. / পাসওয়ার্ড ভুল।"
                    "ERROR_USER_NOT_FOUND" -> "Admin account is not created yet. See the README (Firebase > Authentication > Add user)."
                    else -> AuthRepository.friendly(err)
                })
            }
        }
    }

    fun changePassword(old: String, new: String, done: (String?) -> Unit) = viewModelScope.launch {
        val e = AdminRepo.changePassword(old, new).exceptionOrNull()
        done(e?.let {
            when ((it as? com.google.firebase.auth.FirebaseAuthException)?.errorCode) {
                "ERROR_WRONG_PASSWORD", "ERROR_INVALID_CREDENTIAL" -> "Old password is wrong. / পুরোনো পাসওয়ার্ড ভুল।"
                "ERROR_WEAK_PASSWORD" -> "New password is too weak (use at least 8 characters)."
                "ERROR_REQUIRES_RECENT_LOGIN" -> "Please logout, login again, then retry."
                else -> AuthRepository.friendly(it)
            }
        })
    }
    fun signOut() = Repos.auth.signOut()
}
