package com.indxff.user.ads

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.gms.ads.rewarded.ServerSideVerificationOptions
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAd
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAdLoadCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import com.indxff.core.util.ValidationUtils
import com.indxff.user.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.atomic.AtomicBoolean

data class AdMobAvailabilityState(
    val canRequestAds: Boolean = false,
    val privacyOptionsRequired: Boolean = false,
    val highAdReady: Boolean = false,
    val lowAdReady: Boolean = false,
    val loadingHigh: Boolean = false,
    val loadingLow: Boolean = false,
    val lastAdError: String? = null,
)

class AdMobManager {
    private val _state = MutableStateFlow(AdMobAvailabilityState())
    val state: StateFlow<AdMobAvailabilityState> = _state.asStateFlow()

    private val initialized = AtomicBoolean(false)
    private var rewardedAd: RewardedAd? = null
    private var rewardedInterstitialAd: RewardedInterstitialAd? = null
    private var activeHighUnitId: String = BuildConfig.ADMOB_REWARDED_HIGH_ID
    private var activeLowUnitId: String = BuildConfig.ADMOB_REWARDED_INTERSTITIAL_LOW_ID

    fun updateRemoteAdUnits(context: Context?, highUnitId: String, lowUnitId: String) {
        // Keep debug builds strictly on Google's official sample test Ad Unit IDs.
        val resolvedHigh = if (!BuildConfig.DEBUG && ValidationUtils.isValidAdMobUnitId(highUnitId)) {
            highUnitId.trim()
        } else {
            BuildConfig.ADMOB_REWARDED_HIGH_ID
        }
        val resolvedLow = if (!BuildConfig.DEBUG && ValidationUtils.isValidAdMobUnitId(lowUnitId)) {
            lowUnitId.trim()
        } else {
            BuildConfig.ADMOB_REWARDED_INTERSTITIAL_LOW_ID
        }

        val highChanged = resolvedHigh != activeHighUnitId
        val lowChanged = resolvedLow != activeLowUnitId
        if (highChanged) {
            activeHighUnitId = resolvedHigh
            rewardedAd = null
            _state.update { it.copy(highAdReady = false, loadingHigh = false) }
        }
        if (lowChanged) {
            activeLowUnitId = resolvedLow
            rewardedInterstitialAd = null
            _state.update { it.copy(lowAdReady = false, loadingLow = false) }
        }
        val appCtx = context?.applicationContext ?: return
        if (initialized.get() && _state.value.canRequestAds) {
            if (highChanged) preloadHighRewarded(appCtx)
            if (lowChanged) preloadLowRewardedInterstitial(appCtx)
        }
    }

    fun syncConsentAndInitialize(activity: Activity) {
        val consentInfo = UserMessagingPlatform.getConsentInformation(activity)
        val params = ConsentRequestParameters.Builder().build()

        consentInfo.requestConsentInfoUpdate(
            activity,
            params,
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { formError ->
                    updateConsentFlags(activity, consentInfo, formError?.message)
                    if (consentInfo.canRequestAds()) {
                        initializeMobileAds(activity)
                    }
                }
            },
            { reqError ->
                updateConsentFlags(activity, consentInfo, reqError.message)
                if (consentInfo.canRequestAds()) {
                    initializeMobileAds(activity)
                }
            },
        )
    }

    fun showPrivacyOptionsForm(activity: Activity, onComplete: (String?) -> Unit) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { formError ->
            val info = UserMessagingPlatform.getConsentInformation(activity)
            updateConsentFlags(activity, info, formError?.message)
            onComplete(formError?.message)
        }
    }

    private fun updateConsentFlags(
        activity: Activity,
        info: ConsentInformation,
        errorMsg: String?,
    ) {
        val required = info.privacyOptionsRequirementStatus ==
            ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
        _state.update {
            it.copy(
                canRequestAds = info.canRequestAds(),
                privacyOptionsRequired = required,
                lastAdError = errorMsg,
            )
        }
        if (info.canRequestAds()) {
            initializeMobileAds(activity.applicationContext)
        }
    }

    private fun initializeMobileAds(context: Context) {
        if (initialized.compareAndSet(false, true)) {
            MobileAds.initialize(context) {
                preloadHighRewarded(context)
                preloadLowRewardedInterstitial(context)
            }
        } else {
            preloadHighRewarded(context)
            preloadLowRewardedInterstitial(context)
        }
    }

    fun preloadHighRewarded(context: Context) {
        if (!_state.value.canRequestAds || rewardedAd != null || _state.value.loadingHigh) return
        _state.update { it.copy(loadingHigh = true) }
        RewardedAd.load(
            context,
            activeHighUnitId,
            AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    rewardedAd = ad
                    _state.update { it.copy(highAdReady = true, loadingHigh = false, lastAdError = null) }
                }

                override fun onAdFailedToLoad(err: LoadAdError) {
                    rewardedAd = null
                    _state.update { it.copy(highAdReady = false, loadingHigh = false, lastAdError = err.message) }
                }
            },
        )
    }

    fun preloadLowRewardedInterstitial(context: Context) {
        if (!_state.value.canRequestAds || rewardedInterstitialAd != null || _state.value.loadingLow) return
        _state.update { it.copy(loadingLow = true) }
        RewardedInterstitialAd.load(
            context,
            activeLowUnitId,
            AdRequest.Builder().build(),
            object : RewardedInterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedInterstitialAd) {
                    rewardedInterstitialAd = ad
                    _state.update { it.copy(lowAdReady = true, loadingLow = false, lastAdError = null) }
                }

                override fun onAdFailedToLoad(err: LoadAdError) {
                    rewardedInterstitialAd = null
                    _state.update { it.copy(lowAdReady = false, loadingLow = false, lastAdError = err.message) }
                }
            },
        )
    }

    fun showHighRewarded(
        activity: Activity,
        uid: String,
        nonce: String,
        onEarnedReward: () -> Unit,
        onDismissed: () -> Unit,
        onFailed: (String) -> Unit,
    ) {
        val ad = rewardedAd
        if (ad == null) {
            preloadHighRewarded(activity.applicationContext)
            onFailed("Rewarded ad is still loading. Please try again shortly.")
            return
        }
        val ssv = ServerSideVerificationOptions.Builder()
            .setUserId(uid)
            .setCustomData("high:$nonce")
            .build()
        ad.setServerSideVerificationOptions(ssv)
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewardedAd = null
                _state.update { it.copy(highAdReady = false) }
                preloadHighRewarded(activity.applicationContext)
                onDismissed()
            }

            override fun onAdFailedToShowFullScreenContent(err: AdError) {
                rewardedAd = null
                _state.update { it.copy(highAdReady = false, lastAdError = err.message) }
                preloadHighRewarded(activity.applicationContext)
                onFailed(err.message)
            }
        }
        ad.show(activity) { onEarnedReward() }
    }

    fun showLowRewardedInterstitial(
        activity: Activity,
        uid: String,
        nonce: String,
        onEarnedReward: () -> Unit,
        onDismissed: () -> Unit,
        onFailed: (String) -> Unit,
    ) {
        val ad = rewardedInterstitialAd
        if (ad == null) {
            preloadLowRewardedInterstitial(activity.applicationContext)
            onFailed("Small reward ad is still loading. Please try again shortly.")
            return
        }
        val ssv = ServerSideVerificationOptions.Builder()
            .setUserId(uid)
            .setCustomData("low:$nonce")
            .build()
        ad.setServerSideVerificationOptions(ssv)
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewardedInterstitialAd = null
                _state.update { it.copy(lowAdReady = false) }
                preloadLowRewardedInterstitial(activity.applicationContext)
                onDismissed()
            }

            override fun onAdFailedToShowFullScreenContent(err: AdError) {
                rewardedInterstitialAd = null
                _state.update { it.copy(lowAdReady = false, lastAdError = err.message) }
                preloadLowRewardedInterstitial(activity.applicationContext)
                onFailed(err.message)
            }
        }
        ad.show(activity) { onEarnedReward() }
    }
}
