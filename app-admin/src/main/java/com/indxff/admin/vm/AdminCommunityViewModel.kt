package com.indxff.admin.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.indxff.admin.data.AdminAuthRepository
import com.indxff.admin.data.AdminCommunitySettingsRepository
import com.indxff.admin.data.AdminUsersAndGiftsRepository
import com.indxff.core.model.AppSettings
import com.indxff.core.model.FontItem
import com.indxff.core.model.Group
import com.indxff.core.model.GroupStoreItem
import com.indxff.core.model.Offer
import com.indxff.core.model.OfferProof
import com.indxff.core.model.PromoRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminCommunityUiState(
    val offers: List<Offer> = emptyList(),
    val offerProofs: List<OfferProof> = emptyList(),
    val promos: List<PromoRequest> = emptyList(),
    val groups: List<Group> = emptyList(),
    val customFonts: List<FontItem> = emptyList(),
    val groupStoreItems: List<GroupStoreItem> = emptyList(),
    val introImages: List<String> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val backupJsonPreview: String = "",
    val busy: Boolean = false,
    val message: String? = null,
    val error: String? = null,
)

class AdminCommunityViewModel : ViewModel() {
    private val authLogger = AdminAuthRepository()
    private val usersRepo = AdminUsersAndGiftsRepository(authLogger)
    private val repo = AdminCommunitySettingsRepository(authLogger, usersRepo)

    private val _state = MutableStateFlow(AdminCommunityUiState())
    val state: StateFlow<AdminCommunityUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch { repo.observeOffers().collectLatest { l -> _state.update { it.copy(offers = l) } } }
        viewModelScope.launch { repo.observeOfferProofs().collectLatest { l -> _state.update { it.copy(offerProofs = l) } } }
        viewModelScope.launch { repo.observePromoRequests().collectLatest { l -> _state.update { it.copy(promos = l) } } }
        viewModelScope.launch { repo.observeGroups().collectLatest { l -> _state.update { it.copy(groups = l) } } }
        viewModelScope.launch { repo.observeCustomFonts().collectLatest { l -> _state.update { it.copy(customFonts = l) } } }
        viewModelScope.launch { repo.observeGroupStore().collectLatest { l -> _state.update { it.copy(groupStoreItems = l) } } }
        viewModelScope.launch { repo.observeIntroImages().collectLatest { l -> _state.update { it.copy(introImages = l) } } }
        viewModelScope.launch { repo.observeSettings().collectLatest { s -> _state.update { it.copy(settings = s) } } }
    }

    fun saveOffer(offer: Offer) = viewModelScope.launch { repo.saveOffer(offer) }
    fun deleteOffer(id: String) = viewModelScope.launch { repo.deleteOffer(id) }
    fun reviewOfferProof(proof: OfferProof, approve: Boolean, rewardPts: Double) =
        viewModelScope.launch { repo.reviewOfferProof(proof, approve, rewardPts) }

    fun reviewPromo(promo: PromoRequest, approve: Boolean) =
        viewModelScope.launch { repo.reviewPromo(promo, approve) }

    fun setGroupBanned(gid: String, banned: Boolean) =
        viewModelScope.launch { repo.setGroupBanned(gid, banned) }

    fun saveThemePrice(themeId: String, price: Double) =
        viewModelScope.launch {
            repo.saveThemePrice(themeId, price)
            _state.update { it.copy(message = "Saved price for $themeId.") }
        }

    fun saveFontPrice(fontId: String, price: Double) =
        viewModelScope.launch {
            repo.saveFontPrice(fontId, price)
            _state.update { it.copy(message = "Saved font price for $fontId.") }
        }

    fun saveGroupStoreItem(item: GroupStoreItem) =
        viewModelScope.launch { repo.saveGroupStoreItem(item) }

    fun saveIntroImages(urls: List<String>) =
        viewModelScope.launch {
            repo.saveIntroImages(urls)
            _state.update { it.copy(message = "Intro slides updated.") }
        }

    fun savePageRule(pageKey: String, body: String) =
        viewModelScope.launch {
            repo.savePageRule(pageKey, body)
            _state.update { it.copy(message = "Page rule saved.") }
        }

    fun saveSettings(settings: AppSettings) =
        viewModelScope.launch {
            repo.saveSettings(settings)
            _state.update { it.copy(message = "App settings saved.") }
        }

    fun sendPush(title: String, body: String, targetUid: String) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null) }
            val res = repo.sendPush(title, body, targetUid)
            _state.update {
                it.copy(
                    busy = false,
                    message = res.getOrNull(),
                    error = res.exceptionOrNull()?.localizedMessage,
                )
            }
        }
    }

    fun exportBackup() {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null) }
            val res = repo.exportBackupJson()
            _state.update {
                it.copy(
                    busy = false,
                    backupJsonPreview = res.getOrNull().orEmpty(),
                    message = if (res.isSuccess) "RTDB backup exported." else null,
                    error = res.exceptionOrNull()?.localizedMessage,
                )
            }
        }
    }

    fun clearNotices() = _state.update { it.copy(error = null, message = null) }
}
