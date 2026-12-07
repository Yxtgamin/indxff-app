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

    fun login(email: String, pass: String, done: (String?) -> Unit) = viewModelScope.launch {
        done(AdminRepo.login(email, pass).exceptionOrNull()?.let(AuthRepository::friendly))
    }
    fun signOut() = Repos.auth.signOut()
}
