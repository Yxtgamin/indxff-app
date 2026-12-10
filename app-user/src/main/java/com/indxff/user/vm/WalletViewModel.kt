package com.indxff.user.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.indxff.core.data.AuthRepository
import com.indxff.core.model.GiftCode
import com.indxff.core.model.VirtualBalanceSummary
import com.indxff.core.model.WalletTransaction
import com.indxff.user.data.WalletAndGiftRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class WalletUiState(
    val balance: VirtualBalanceSummary = VirtualBalanceSummary(),
    val transactions: List<WalletTransaction> = emptyList(),
    val myGiftCodes: List<GiftCode> = emptyList(),
    val busy: Boolean = false,
    val message: String? = null,
    val error: String? = null,
)

class WalletViewModel : ViewModel() {
    private val authRepo = AuthRepository()
    private val repo = WalletAndGiftRepository()

    private val _state = MutableStateFlow(WalletUiState())
    val state: StateFlow<WalletUiState> = _state.asStateFlow()

    private var txJob: Job? = null
    private var giftJob: Job? = null

    init {
        viewModelScope.launch {
            authRepo.observeAuthUser().collectLatest { user ->
                txJob?.cancel()
                giftJob?.cancel()
                if (user == null) {
                    _state.update { it.copy(transactions = emptyList(), myGiftCodes = emptyList()) }
                } else {
                    txJob = viewModelScope.launch {
                        repo.observeTransactions(user.uid).collectLatest { list ->
                            _state.update { it.copy(transactions = list) }
                        }
                    }
                    giftJob = viewModelScope.launch {
                        repo.observeMyGiftCodes(user.uid).collectLatest { codes ->
                            _state.update { it.copy(myGiftCodes = codes) }
                        }
                    }
                }
            }
        }
    }

    fun syncBalance(mainPoints: Double, winningPoints: Double) {
        _state.update {
            it.copy(
                balance = VirtualBalanceSummary(
                    mainPoints = mainPoints,
                    winningPoints = winningPoints,
                ),
            )
        }
    }

    fun createGiftCode(amountPoints: Double) {
        if (amountPoints < 5.0) {
            _state.update { it.copy(error = "Minimum virtual gift amount is 5 points.") }
            return
        }
        if (amountPoints > _state.value.balance.totalPoints) {
            _state.update { it.copy(error = "Insufficient virtual points balance.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null, message = null) }
            val res = repo.createGiftCode(amountPoints)
            _state.update {
                it.copy(
                    busy = false,
                    message = res.getOrNull()?.let { code -> "Gift code created: $code" },
                    error = res.exceptionOrNull()?.localizedMessage,
                )
            }
        }
    }

    fun claimGiftCode(rawCode: String) {
        if (rawCode.isBlank()) {
            _state.update { it.copy(error = "Enter a valid GIFT-XXXX-XXXX code.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null, message = null) }
            val res = repo.claimGiftCode(rawCode)
            _state.update {
                it.copy(
                    busy = false,
                    message = res.getOrNull(),
                    error = res.exceptionOrNull()?.localizedMessage,
                )
            }
        }
    }

    fun cancelGiftCode(code: String) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null, message = null) }
            val res = repo.cancelGiftCode(code)
            _state.update {
                it.copy(
                    busy = false,
                    message = res.getOrNull(),
                    error = res.exceptionOrNull()?.localizedMessage,
                )
            }
        }
    }

    fun clearNotices() {
        _state.update { it.copy(error = null, message = null) }
    }
}
