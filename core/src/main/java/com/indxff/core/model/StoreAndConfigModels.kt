package com.indxff.core.model

import com.google.firebase.database.IgnoreExtraProperties
import com.google.firebase.database.PropertyName

@IgnoreExtraProperties
data class ThemePreset(
    val id: String = "",
    val name: String = "",
    val primaryHex: String = "#0878E8",
    val brightHex: String = "#168BFF",
    val darkHex: String = "#0757B8",
    val gradientStartHex: String = "#0066D9",
    val gradientEndHex: String = "#19A8FF",
    val bgHex: String = "#F8FAFF",
    val cardHex: String = "#FFFFFF",
    val softHex: String = "#F1F5FC",
    val borderHex: String = "#D9E3F2",
    val isDark: Boolean = false,
    val isAnimatedGfx: Boolean = false,
    val fxType: String = "",
    val pricePoints: Double = 0.0,
    val hidden: Boolean = false,
)

@IgnoreExtraProperties
data class FontItem(
    val id: String = "",
    val name: String = "",
    val isCustom: Boolean = false,
    val fileKey: String = "",
    val pricePoints: Double = 0.0,
    val hidden: Boolean = false,
)

@IgnoreExtraProperties
data class GroupStoreItem(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val previewStyle: String = "",
    val pricePoints: Double = 0.0,
    val enabled: Boolean = true,
)

@IgnoreExtraProperties
data class ContactLink(
    val id: String = "",
    val label: String = "",
    val value: String = "",
    val type: String = "url",
)

@IgnoreExtraProperties
data class MaintenanceConfig(
    val on: Boolean = false,
    val message: String = "The app is under maintenance. Please come back shortly.",
)

@IgnoreExtraProperties
data class AutoReplyConfig(
    val enabled: Boolean = false,
    val message: String = "",
)

@IgnoreExtraProperties
data class AppFeaturesConfig(
    val giftCardEnabled: Boolean = true,
    val chatEnabled: Boolean = true,
    val groupsEnabled: Boolean = true,
    val dailyTasksEnabled: Boolean = true,
    val themeStoreEnabled: Boolean = true,
    val fontStoreEnabled: Boolean = true,
    val groupStoreEnabled: Boolean = true,
    val offersEnabled: Boolean = true,
    val promotionsEnabled: Boolean = true,
    val referralEnabled: Boolean = true,
)

@IgnoreExtraProperties
data class AdMobSettingsConfig(
    @get:PropertyName("ADMOB_APP_ID") @set:PropertyName("ADMOB_APP_ID")
    var appId: String = "",
    @get:PropertyName("ADMOB_REWARDED_HIGH_ID") @set:PropertyName("ADMOB_REWARDED_HIGH_ID")
    var rewardedHighId: String = "",
    @get:PropertyName("ADMOB_REWARDED_INTERSTITIAL_LOW_ID") @set:PropertyName("ADMOB_REWARDED_INTERSTITIAL_LOW_ID")
    var rewardedInterstitialLowId: String = "",
    val pendingApkBuild: Boolean = false,
    val updatedAt: Long = 0L,
    val updatedBy: String = "",
    val updatedByName: String = "",
)

@IgnoreExtraProperties
data class AdMobRemoteUnits(
    @get:PropertyName("ADMOB_REWARDED_HIGH_ID") @set:PropertyName("ADMOB_REWARDED_HIGH_ID")
    var rewardedHighId: String = "",
    @get:PropertyName("ADMOB_REWARDED_INTERSTITIAL_LOW_ID") @set:PropertyName("ADMOB_REWARDED_INTERSTITIAL_LOW_ID")
    var rewardedInterstitialLowId: String = "",
)

@IgnoreExtraProperties
data class RemoteAppConfig(
    val version: Int = 1,
    val features: AppFeaturesConfig = AppFeaturesConfig(),
    val homeSectionOrder: List<String> = listOf("banners", "daily_tasks", "categories", "matches", "rules"),
    val uiLabels: Map<String, String> = emptyMap(),
    val rulesPages: Map<String, String> = emptyMap(),
    val announcements: List<String> = emptyList(),
    val infoPages: Map<String, String> = emptyMap(),
    val maxGroupMembers: Int = 200,
    val maxPromoPerDay: Int = 3,
    val admob: AdMobSettingsConfig = AdMobSettingsConfig(),
    val publishedAt: Long = 0L,
    val publishedBy: String = "",
    val publishedByName: String = "",
)

@IgnoreExtraProperties
data class RemoteConfigVersion(
    val versionId: String = "",
    val config: RemoteAppConfig = RemoteAppConfig(),
    val note: String = "",
    val publishedAt: Long = 0L,
    val publishedBy: String = "",
    val publishedByName: String = "",
)

@IgnoreExtraProperties
data class ActivityLogEntry(
    val id: String = "",
    val actorUid: String = "",
    val actorName: String = "",
    val action: String = "",
    val target: String = "",
    val details: String = "",
    val createdAt: Long = 0L,
)

@IgnoreExtraProperties
data class AppSettings(
    val maintenance: MaintenanceConfig = MaintenanceConfig(),
    val appVersion: String = "1.0.0",
    val updateNotice: String = "",
    val updateLink: String = "",
    val whatsappNumber: String = "",
    val supportLink: String = "",
    val howToJoinLink: String = "",
    val referralTarget: Int = 5,
    val referralReward: Double = 20.0,
    val autoReply: AutoReplyConfig = AutoReplyConfig(),
    val contacts: List<ContactLink> = emptyList(),
    val pageRules: Map<String, String> = emptyMap(),
    val introImages: List<String> = emptyList(),
    val themeId: String = "ocean",
)
