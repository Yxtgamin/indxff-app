package com.indxff.admin.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.indxff.admin.data.AdminAuthRepository
import com.indxff.admin.data.AdminTournamentsRepository
import com.indxff.admin.data.AdminUsersAndGiftsRepository
import com.indxff.core.model.Banner
import com.indxff.core.model.Category
import com.indxff.core.model.HomeRule
import com.indxff.core.model.Match
import com.indxff.core.model.MatchProof
import com.indxff.core.model.ResultRow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminTournamentsUiState(
    val matches: List<Match> = emptyList(),
    val categories: List<Category> = emptyList(),
    val banners: List<Banner> = emptyList(),
    val matchProofs: List<MatchProof> = emptyList(),
    val homeRules: List<HomeRule> = emptyList(),
    val busy: Boolean = false,
    val message: String? = null,
    val error: String? = null,
)

class AdminTournamentsViewModel : ViewModel() {
    private val authLogger = AdminAuthRepository()
    private val usersRepo = AdminUsersAndGiftsRepository(authLogger)
    private val repo = AdminTournamentsRepository(authLogger)

    private val _state = MutableStateFlow(AdminTournamentsUiState())
    val state: StateFlow<AdminTournamentsUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch { repo.observeMatches().collectLatest { l -> _state.update { it.copy(matches = l) } } }
        viewModelScope.launch { repo.observeCategories().collectLatest { l -> _state.update { it.copy(categories = l) } } }
        viewModelScope.launch { repo.observeBanners().collectLatest { l -> _state.update { it.copy(banners = l) } } }
        viewModelScope.launch { repo.observeMatchProofs().collectLatest { l -> _state.update { it.copy(matchProofs = l) } } }
        viewModelScope.launch { repo.observeHomeRules().collectLatest { l -> _state.update { it.copy(homeRules = l) } } }
    }

    fun saveMatch(match: Match) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null) }
            val res = repo.saveMatch(match)
            _state.update {
                it.copy(
                    busy = false,
                    message = if (res.isSuccess) "Match saved." else null,
                    error = res.exceptionOrNull()?.localizedMessage,
                )
            }
        }
    }

    fun duplicateMatch(match: Match) {
        viewModelScope.launch {
            repo.duplicateMatch(match)
            _state.update { it.copy(message = "Duplicated ${match.title}.") }
        }
    }

    fun updateRoomAndStatus(dbKey: String, roomId: String, roomPass: String, status: String, modUid: String) {
        viewModelScope.launch {
            val res = repo.updateRoomAndStatus(dbKey, roomId, roomPass, status, modUid)
            _state.update {
                it.copy(
                    message = if (res.isSuccess) "Match room/status updated." else null,
                    error = res.exceptionOrNull()?.localizedMessage,
                )
            }
        }
    }

    fun cancelAndRefundMatch(match: Match) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null) }
            val res = repo.cancelAndRefundMatch(match, usersRepo)
            _state.update {
                it.copy(
                    busy = false,
                    message = res.getOrNull()?.let { n -> "Match cancelled; refunded $n players." },
                    error = res.exceptionOrNull()?.localizedMessage,
                )
            }
        }
    }

    fun deleteMatch(dbKey: String) {
        viewModelScope.launch {
            repo.deleteMatch(dbKey)
            _state.update { it.copy(message = "Match deleted.") }
        }
    }

    fun distributePrizes(matchDbKey: String, rows: List<ResultRow>) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null) }
            val res = repo.distributePrizes(matchDbKey, rows)
            _state.update {
                it.copy(
                    busy = false,
                    message = res.getOrNull(),
                    error = res.exceptionOrNull()?.localizedMessage,
                )
            }
        }
    }

    fun saveCategory(cat: Category) = viewModelScope.launch { repo.saveCategory(cat) }
    fun deleteCategory(id: String) = viewModelScope.launch { repo.deleteCategory(id) }
    fun saveBanner(banner: Banner) = viewModelScope.launch { repo.saveBanner(banner) }
    fun deleteBanner(id: String) = viewModelScope.launch { repo.deleteBanner(id) }
    fun saveHomeRule(rule: HomeRule) = viewModelScope.launch { repo.saveHomeRule(rule) }
    fun deleteHomeRule(id: String) = viewModelScope.launch { repo.deleteHomeRule(id) }
    fun setProofStatus(matchId: String, proofId: String, status: String) =
        viewModelScope.launch { repo.setProofStatus(matchId, proofId, status) }

    fun clearNotices() = _state.update { it.copy(error = null, message = null) }
}
