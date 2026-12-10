package com.indxff.user.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.indxff.core.data.AuthRepository
import com.indxff.core.model.Banner
import com.indxff.core.model.Category
import com.indxff.core.model.HomeRule
import com.indxff.core.model.Match
import com.indxff.core.model.MatchPhase
import com.indxff.core.model.Participant
import com.indxff.core.model.UserProfile
import com.indxff.user.data.JoinPlayerInput
import com.indxff.user.data.TournamentRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeAndMatchUiState(
    val banners: List<Banner> = emptyList(),
    val categories: List<Category> = emptyList(),
    val homeRules: List<HomeRule> = emptyList(),
    val matches: List<Match> = emptyList(),
    val joinedMatchKeys: Set<String> = emptySet(),
    val selectedMatchParticipants: List<Participant> = emptyList(),
    val leaderboard: List<UserProfile> = emptyList(),
    val busy: Boolean = false,
    val message: String? = null,
    val error: String? = null,
) {
    fun matchesForCategory(categoryId: String): List<Match> =
        if (categoryId.isBlank() || categoryId == "all") matches
        else matches.filter { it.categoryId == categoryId || it.categoryName.equals(categoryId, ignoreCase = true) }

    fun myMatchesByTab(tabIndex: Int, uid: String): List<Match> {
        val joined = matches.filter { it.dbKey in joinedMatchKeys }
        return when (tabIndex) {
            0 -> joined.filter { it.phase == MatchPhase.UPCOMING }
            1 -> joined.filter { it.phase == MatchPhase.LIVE }
            2 -> joined.filter { it.phase == MatchPhase.COMPLETED }
            3 -> joined.filter { m -> m.phase == MatchPhase.COMPLETED && m.results.any { it.uid == uid && it.prize > 0.0 } }
            4 -> joined.filter { m -> m.phase == MatchPhase.COMPLETED && m.results.none { it.uid == uid && it.prize > 0.0 } }
            else -> joined
        }
    }
}

class HomeAndMatchViewModel : ViewModel() {
    private val authRepo = AuthRepository()
    private val repo = TournamentRepository()

    private val _state = MutableStateFlow(HomeAndMatchUiState())
    val state: StateFlow<HomeAndMatchUiState> = _state.asStateFlow()

    private var participantsJob: Job? = null
    private var joinedKeysJob: Job? = null

    init {
        viewModelScope.launch {
            repo.observeBanners().collectLatest { list ->
                _state.update { it.copy(banners = list) }
            }
        }
        viewModelScope.launch {
            repo.observeCategories().collectLatest { list ->
                _state.update { it.copy(categories = list) }
            }
        }
        viewModelScope.launch {
            repo.observeHomeRules().collectLatest { list ->
                _state.update { it.copy(homeRules = list) }
            }
        }
        viewModelScope.launch {
            repo.observeMatches().collectLatest { list ->
                _state.update { it.copy(matches = list) }
            }
        }
        viewModelScope.launch {
            repo.observeLeaderboard().collectLatest { list ->
                _state.update { it.copy(leaderboard = list) }
            }
        }
        viewModelScope.launch {
            authRepo.observeAuthUser().collectLatest { user ->
                joinedKeysJob?.cancel()
                if (user == null) {
                    _state.update { it.copy(joinedMatchKeys = emptySet()) }
                } else {
                    joinedKeysJob = viewModelScope.launch {
                        repo.observeJoinedMatchKeys(user.uid).collectLatest { keys ->
                            _state.update { it.copy(joinedMatchKeys = keys) }
                        }
                    }
                }
            }
        }
    }

    fun observeMatchParticipants(matchKey: String) {
        participantsJob?.cancel()
        participantsJob = viewModelScope.launch {
            repo.observeMatchParticipants(matchKey).collectLatest { list ->
                _state.update { it.copy(selectedMatchParticipants = list) }
            }
        }
    }

    fun joinMatch(
        match: Match,
        players: List<JoinPlayerInput>,
        availableVirtualPoints: Double,
    ) {
        if (players.any { it.ign.isBlank() || it.gameUid.isBlank() }) {
            _state.update { it.copy(error = "Please enter Name and Game UID for all players.") }
            return
        }
        if (match.dbKey in _state.value.joinedMatchKeys) {
            _state.update { it.copy(error = "You have already joined this match.") }
            return
        }
        if (match.total > 0 && match.joined >= match.total) {
            _state.update { it.copy(error = "Match slots are full.") }
            return
        }
        if (availableVirtualPoints < match.entry) {
            _state.update {
                it.copy(error = "Insufficient virtual points. Earn more via Daily Tasks or Gift Cards.")
            }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null, message = null) }
            val res = repo.joinMatch(match.dbKey, players)
            _state.update {
                it.copy(
                    busy = false,
                    message = res.getOrNull(),
                    error = res.exceptionOrNull()?.localizedMessage,
                )
            }
        }
    }

    fun submitMatchProof(matchDbKey: String, imageUrl: String, note: String) {
        val uid = authRepo.currentUser?.uid ?: return
        if (imageUrl.isBlank()) {
            _state.update { it.copy(error = "Please provide a proof screenshot URL.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null) }
            val res = repo.submitMatchProof(matchDbKey, uid, imageUrl, note)
            _state.update {
                it.copy(
                    busy = false,
                    message = if (res.isSuccess) "Match result proof submitted." else null,
                    error = res.exceptionOrNull()?.localizedMessage,
                )
            }
        }
    }

    fun clearNotices() {
        _state.update { it.copy(error = null, message = null) }
    }
}
