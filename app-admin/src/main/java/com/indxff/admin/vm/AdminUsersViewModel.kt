package com.indxff.admin.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.indxff.admin.data.AdminAuthRepository
import com.indxff.admin.data.AdminUsersAndGiftsRepository
import com.indxff.core.model.ActivityLogEntry
import com.indxff.core.model.GiftCode
import com.indxff.core.model.ModReport
import com.indxff.core.model.UserProfile
import com.indxff.core.model.UserRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminUsersUiState(
    val users: List<UserProfile> = emptyList(),
    val searchQuery: String = "",
    val modReports: List<ModReport> = emptyList(),
    val userRequests: List<UserRequest> = emptyList(),
    val giftCodes: List<GiftCode> = emptyList(),
    val activityLog: List<ActivityLogEntry> = emptyList(),
    val busy: Boolean = false,
    val message: String? = null,
    val error: String? = null,
) {
    val filteredUsers: List<UserProfile>
        get() = if (searchQuery.isBlank()) users else users.filter {
            it.displayName.contains(searchQuery, ignoreCase = true) ||
                it.email.contains(searchQuery, ignoreCase = true) ||
                it.uid.contains(searchQuery, ignoreCase = true)
        }
}

class AdminUsersViewModel : ViewModel() {
    val repo = AdminUsersAndGiftsRepository(AdminAuthRepository())

    private val _state = MutableStateFlow(AdminUsersUiState())
    val state: StateFlow<AdminUsersUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch { repo.observeUsers().collectLatest { l -> _state.update { it.copy(users = l) } } }
        viewModelScope.launch { repo.observeModReports().collectLatest { l -> _state.update { it.copy(modReports = l) } } }
        viewModelScope.launch { repo.observeUserRequests().collectLatest { l -> _state.update { it.copy(userRequests = l) } } }
        viewModelScope.launch { repo.observeGiftCodes().collectLatest { l -> _state.update { it.copy(giftCodes = l) } } }
        viewModelScope.launch { repo.observeActivityLog().collectLatest { l -> _state.update { it.copy(activityLog = l) } } }
    }

    fun setSearch(q: String) = _state.update { it.copy(searchQuery = q) }

    fun adjustPoints(uid: String, delta: Double, bucket: String, note: String) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null) }
            val res = repo.adjustVirtualPoints(uid, delta, bucket, note)
            _state.update {
                it.copy(
                    busy = false,
                    message = if (res.isSuccess) "Virtual points updated." else null,
                    error = res.exceptionOrNull()?.localizedMessage,
                )
            }
        }
    }

    fun setBan(uid: String, banned: Boolean, reason: String, days: Int) {
        viewModelScope.launch {
            val res = repo.setUserBan(uid, banned, reason, days)
            _state.update {
                it.copy(
                    message = if (res.isSuccess) (if (banned) "User banned." else "User unbanned.") else null,
                    error = res.exceptionOrNull()?.localizedMessage,
                )
            }
        }
    }

    fun updateRole(uid: String, role: String) {
        viewModelScope.launch {
            repo.updateUserRole(uid, role)
            _state.update { it.copy(message = "Role updated to $role.") }
        }
    }

    fun deleteUser(user: UserProfile) {
        viewModelScope.launch {
            repo.deleteUserRecord(user)
            _state.update { it.copy(message = "User record removed.") }
        }
    }

    fun cleanGhostAccounts() {
        viewModelScope.launch {
            val ghosts = _state.value.users.filter { it.email.isBlank() && it.username.isBlank() && it.mainVirtualPoints == 0.0 }
            ghosts.forEach { repo.deleteUserRecord(it) }
            _state.update { it.copy(message = "Removed ${ghosts.size} ghost user records.") }
        }
    }

    fun resolveModReport(id: String, status: String) {
        viewModelScope.launch { repo.resolveModReport(id, status) }
    }

    fun resolveUserRequest(id: String, status: String) {
        viewModelScope.launch { repo.resolveUserRequest(id, status) }
    }

    fun createGiftCodes(amount: Double, count: Int) {
        if (amount < 5.0) {
            _state.update { it.copy(error = "Minimum 5 virtual points.") }
            return
        }
        viewModelScope.launch {
            val res = repo.createAdminGiftCodes(amount, count)
            _state.update {
                it.copy(
                    message = res.getOrNull()?.let { c -> "Generated $c gift codes." },
                    error = res.exceptionOrNull()?.localizedMessage,
                )
            }
        }
    }

    fun cancelGiftCode(code: String) {
        viewModelScope.launch { repo.cancelGiftCodeAdmin(code) }
    }

    fun clearNotices() = _state.update { it.copy(error = null, message = null) }
}
