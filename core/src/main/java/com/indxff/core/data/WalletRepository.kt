package com.indxff.core.data

import com.indxff.core.BuildConfig
import com.indxff.core.model.JoinPlayer
import com.indxff.core.model.Match

sealed interface WalletResult<out T> {
    data class Ok<T>(val value: T) : WalletResult<T>
    data class Error(val message: String) : WalletResult<Nothing>
}

/** Every wallet-changing action goes through this interface (see WalletRepositories.kt). */
interface WalletRepository {
    suspend fun joinMatch(match: Match, players: List<JoinPlayer>): WalletResult<Unit>
    suspend fun requestWithdraw(amount: Double, method: String, account: String): WalletResult<Unit>
    suspend fun giftCreate(amount: Double): WalletResult<String>   // returns GIFT-XXXX-XXXX
    suspend fun giftClaim(code: String): WalletResult<Double>      // returns amount credited
    suspend fun giftCancel(code: String): WalletResult<Unit>
}

object WalletRepositoryProvider {
    fun useCloudFunctions(): Boolean = BuildConfig.USE_CLOUD_FUNCTIONS
}
