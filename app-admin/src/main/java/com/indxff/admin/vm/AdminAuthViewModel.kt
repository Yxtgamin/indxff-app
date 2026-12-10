package com.indxff.admin.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseUser
import com.indxff.admin.data.AdminAuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AdminGate { LOADING, LOGIN, UNAUTHORIZED, READY }

data class AdminAuthUiState(
    val gate: AdminGate = AdminGate.LOADING,
    val user: FirebaseUser? = null,
    val busy: Boolean = false,
    val error: String? = null,
)

class AdminAuthViewModel : ViewModel() {
    val authRepo = AdminAuthRepository()

    private val _state = MutableStateFlow(AdminAuthUiState())
    val state: StateFlow<AdminAuthUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            authRepo.observeAuthUser().collectLatest { user ->
                if (user == null) {
                    _state.update { it.copy(gate = AdminGate.LOGIN, user = null) }
                } else {
                    _state.update { it.copy(gate = AdminGate.LOADING, user = user) }
                    val isAdmin = authRepo.isCurrentUserAdmin()
                    _state.update {
                        it.copy(
                            gate = if (isAdmin) AdminGate.READY else AdminGate.UNAUTHORIZED,
                            error = null,
                        )
                    }
                }
            }
        }
    }

    fun signIn(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _state.update { it.copy(error = "Enter your admin email and password.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null) }
            val res = authRepo.signInAdmin(email.trim(), password)
            res.onSuccess { isAdmin ->
                _state.update {
                    it.copy(
                        busy = false,
                        gate = if (isAdmin) AdminGate.READY else AdminGate.UNAUTHORIZED,
                    )
                }
            }.onFailure { err ->
                _state.update { it.copy(busy = false, error = err.localizedMessage) }
            }
        }
    }

    fun signOut() {
        authRepo.signOut()
        _state.update { it.copy(gate = AdminGate.LOGIN, user = null, error = null) }
    }
}
