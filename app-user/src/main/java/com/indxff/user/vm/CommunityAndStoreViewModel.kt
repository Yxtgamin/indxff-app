package com.indxff.user.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.indxff.core.data.AuthRepository
import com.indxff.core.model.AppNotification
import com.indxff.core.model.FontItem
import com.indxff.core.model.GroupStoreItem
import com.indxff.core.model.MatchProof
import com.indxff.core.model.ModReport
import com.indxff.core.model.Offer
import com.indxff.core.model.PromoRequest
import com.indxff.user.data.StoreAndCommunityRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CommunityAndStoreUiState(
    val offers: List<Offer> = emptyList(),
    val claimedOfferKeys: Set<String> = emptySet(),
    val myPromos: List<PromoRequest> = emptyList(),
    val notifications: List<AppNotification> = emptyList(),
    val themePrices: Map<String, Double> = emptyMap(),
    val fontPrices: Map<String, Double> = emptyMap(),
    val customFonts: List<FontItem> = emptyList(),
    val groupStoreItems: List<GroupStoreItem> = emptyList(),
    val modReports: List<ModReport> = emptyList(),
    val modMatchProofs: List<MatchProof> = emptyList(),
    val busy: Boolean = false,
    val message: String? = null,
    val error: String? = null,
)

class CommunityAndStoreViewModel : ViewModel() {
    private val authRepo = AuthRepository()
    private val repo = StoreAndCommunityRepository()

    private val _state = MutableStateFlow(CommunityAndStoreUiState())
    val state: StateFlow<CommunityAndStoreUiState> = _state.asStateFlow()

    private var userScopedJob: Job? = null

    init {
        viewModelScope.launch { repo.observeOffers().collectLatest { l -> _state.update { it.copy(offers = l) } } }
        viewModelScope.launch { repo.observeThemePrices().collectLatest { m -> _state.update { it.copy(themePrices = m) } } }
        viewModelScope.launch { repo.observeFontPrices().collectLatest { m -> _state.update { it.copy(fontPrices = m) } } }
        viewModelScope.launch { repo.observeCustomFonts().collectLatest { l -> _state.update { it.copy(customFonts = l) } } }
        viewModelScope.launch { repo.observeGroupStoreItems().collectLatest { l -> _state.update { it.copy(groupStoreItems = l) } } }

        viewModelScope.launch {
            authRepo.observeAuthUser().collectLatest { user ->
                userScopedJob?.cancel()
                if (user != null) {
                    userScopedJob = viewModelScope.launch {
                        launch { repo.observeOfferClaims(user.uid).collectLatest { c -> _state.update { it.copy(claimedOfferKeys = c) } } }
                        launch { repo.observeMyPromos(user.uid).collectLatest { p -> _state.update { it.copy(myPromos = p) } } }
                        launch { repo.observeNotifications(user.uid).collectLatest { n -> _state.update { it.copy(notifications = n) } } }
                        launch { repo.observeModReports().collectLatest { r -> _state.update { it.copy(modReports = r) } } }
                        launch { repo.observePendingMatchProofs().collectLatest { p -> _state.update { it.copy(modMatchProofs = p) } } }
                    }
                }
            }
        }
    }

    fun submitOfferProof(offerId: String, imageUrl: String, note: String) {
        val uid = authRepo.currentUser?.uid ?: return
        if (imageUrl.isBlank()) {
            _state.update { it.copy(error = "Provide a screenshot proof URL.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null) }
            val res = repo.submitOfferProof(offerId, uid, imageUrl, note)
            _state.update {
                it.copy(
                    busy = false,
                    message = if (res.isSuccess) "Offer proof submitted for verification." else null,
                    error = res.exceptionOrNull()?.localizedMessage,
                )
            }
        }
    }

    fun submitPromotion(platform: String, link: String, days: Int, costPoints: Double) {
        val uid = authRepo.currentUser?.uid ?: return
        if (link.isBlank()) {
            _state.update { it.copy(error = "Enter a valid page/channel link.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null) }
            val res = repo.submitPromotion(uid, platform, link, days, costPoints)
            _state.update {
                it.copy(
                    busy = false,
                    message = if (res.isSuccess) "Promotion submitted for admin review." else null,
                    error = res.exceptionOrNull()?.localizedMessage,
                )
            }
        }
    }

    fun claimReferralBonus() {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null) }
            val res = repo.claimReferralBonus()
            _state.update {
                it.copy(
                    busy = false,
                    message = res.getOrNull(),
                    error = res.exceptionOrNull()?.localizedMessage,
                )
            }
        }
    }

    fun updateProfile(username: String, photoUrl: String?) {
        val uid = authRepo.currentUser?.uid ?: return
        if (username.trim().length < 2) {
            _state.update { it.copy(error = "Enter a valid display name.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null) }
            val res = repo.updateProfileDetails(uid, username, photoUrl)
            _state.update {
                it.copy(
                    busy = false,
                    message = if (res.isSuccess) "Profile updated." else null,
                    error = res.exceptionOrNull()?.localizedMessage,
                )
            }
        }
    }

    fun applyTheme(themeId: String) {
        val uid = authRepo.currentUser?.uid ?: return
        viewModelScope.launch {
            repo.applyThemeId(uid, themeId)
            _state.update { it.copy(message = "Theme applied.") }
        }
    }

    fun applyFont(fontId: String) {
        val uid = authRepo.currentUser?.uid ?: return
        viewModelScope.launch {
            repo.applyFontId(uid, fontId)
            _state.update { it.copy(message = "Font style applied.") }
        }
    }

    fun clearNotices() = _state.update { it.copy(error = null, message = null) }
}
