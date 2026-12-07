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
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import com.indxff.core.model.AdMobConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** User Messaging Platform consent. Ads start only after consent allows it. */
object ConsentManager {
    fun gather(activity: Activity, onReady: () -> Unit) {
        val info = UserMessagingPlatform.getConsentInformation(activity)
        info.requestConsentInfoUpdate(
            activity, ConsentRequestParameters.Builder().build(),
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { _ -> if (info.canRequestAds()) onReady() }
            },
            { _ -> if (info.canRequestAds()) onReady() },
        )
        if (info.canRequestAds()) onReady()
    }
}

enum class AdState { IDLE, LOADING, READY, FAILED }

/**
 * HIGH tier  = Rewarded (full-screen video).  LOW tier = Rewarded Interstitial (shorter).
 * Ad unit ids come from the admin app (config/admob). Several ids per type are tried in order (if one has no fill, the next is used).
 * Test mode (default) always uses Google's test ads. Only onUserEarnedReward counts. Never reward banners, native ads,
 * normal interstitials or clicks (AdMob policy).
 */
object AdManager {
    private const val TEST_REWARDED = "ca-app-pub-3940256099942544/5224354917"
    private const val TEST_INTERSTITIAL = "ca-app-pub-3940256099942544/5354046379"

    private var initialized = false
    private var cfg = AdMobConfig()
    private var appCtx: Context? = null
    private var highAd: RewardedAd? = null
    private var lowAd: RewardedInterstitialAd? = null
    private val _high = MutableStateFlow(AdState.IDLE)
    private val _low = MutableStateFlow(AdState.IDLE)
    val high: StateFlow<AdState> = _high
    val low: StateFlow<AdState> = _low

    fun init(ctx: Context) {
        if (initialized) return
        initialized = true
        appCtx = ctx.applicationContext
        MobileAds.initialize(ctx) { preload(ctx, "high"); preload(ctx, "low") }
    }

    /** Called when the admin changes config/admob: forget old ads and load again with the new ids. */
    fun setConfig(ctx: Context, c: AdMobConfig) {
        appCtx = ctx.applicationContext
        if (c == cfg) return
        cfg = c
        highAd = null; lowAd = null
        _high.value = AdState.IDLE; _low.value = AdState.IDLE
        if (initialized) { preload(ctx, "high"); preload(ctx, "low") }
    }

    private fun ids(tier: String): List<String> {
        if (cfg.testMode) return listOf(if (tier == "high") TEST_REWARDED else TEST_INTERSTITIAL)
        return (if (tier == "high") cfg.rewardedIds else cfg.interstitialIds).distinct()
    }

    fun state(tier: String): StateFlow<AdState> = if (tier == "high") _high else _low

    fun preload(ctx: Context, tier: String) = load(ctx.applicationContext, tier, 0)

    private fun load(ctx: Context, tier: String, index: Int) {
        if (!initialized) return
        val list = ids(tier)
        val st = if (tier == "high") _high else _low
        if (index == 0 && (st.value == AdState.LOADING || (if (tier == "high") highAd else lowAd) != null)) return
        if (index >= list.size) { st.value = AdState.FAILED; return }
        st.value = AdState.LOADING
        val unit = list[index]
        if (tier == "high") {
            RewardedAd.load(ctx, unit, AdRequest.Builder().build(), object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) { highAd = ad; _high.value = AdState.READY }
                override fun onAdFailedToLoad(error: LoadAdError) { highAd = null; load(ctx, tier, index + 1) }
            })
        } else {
            RewardedInterstitialAd.load(ctx, unit, AdRequest.Builder().build(), object : RewardedInterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedInterstitialAd) { lowAd = ad; _low.value = AdState.READY }
                override fun onAdFailedToLoad(error: LoadAdError) { lowAd = null; load(ctx, tier, index + 1) }
            })
        }
    }

    /**
     * Shows the ad. userId + nonce go to AdMob as server-side verification data (the server pays the reward).
     * onEarned = the player finished the video (onUserEarnedReward). onClosed(earned) = ad screen closed.
     */
    fun show(
        activity: Activity, tier: String, userId: String, nonce: String,
        onEarned: () -> Unit, onClosed: (earned: Boolean) -> Unit, onError: (String) -> Unit,
    ) {
        val ssv = ServerSideVerificationOptions.Builder().setUserId(userId).setCustomData(nonce).build()
        var earned = false
        val callback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                if (tier == "high") { highAd = null; _high.value = AdState.IDLE } else { lowAd = null; _low.value = AdState.IDLE }
                preload(activity.applicationContext, tier)
                onClosed(earned)
            }
            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                if (tier == "high") { highAd = null; _high.value = AdState.IDLE } else { lowAd = null; _low.value = AdState.IDLE }
                preload(activity.applicationContext, tier)
                onError("The ad could not be shown. Please try again.")
            }
        }
        if (tier == "high") {
            val ad = highAd ?: return onError("No ad is ready yet. Please try again in a minute.")
            ad.setServerSideVerificationOptions(ssv)
            ad.fullScreenContentCallback = callback
            ad.show(activity) { earned = true; onEarned() }
        } else {
            val ad = lowAd ?: return onError("No ad is ready yet. Please try again in a minute.")
            ad.setServerSideVerificationOptions(ssv)
            ad.fullScreenContentCallback = callback
            ad.show(activity) { earned = true; onEarned() }
        }
    }
}
