package com.indxff.admin.data

import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener
import com.indxff.core.data.CloudFunctionNames
import com.indxff.core.data.FirebaseClient
import com.indxff.core.data.FirebasePaths
import com.indxff.core.model.AdMobSettingsConfig
import com.indxff.core.model.AdTiersConfig
import com.indxff.core.model.BonusTask
import com.indxff.core.model.DailyProgress
import com.indxff.core.model.DailyQuizConfig
import com.indxff.core.model.QuizQuestionAdmin
import com.indxff.core.model.RemoteAppConfig
import com.indxff.core.model.RemoteConfigVersion
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest
import java.util.UUID

class AdminDailyAndConfigRepository(private val authLogger: AdminAuthRepository) {

    fun observeAdTiers(): Flow<AdTiersConfig> = callbackFlow {
        val ref = FirebaseClient.ref(FirebasePaths.CONFIG_AD_TIERS)
        val l = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val base = snapshot.getValue(AdTiersConfig::class.java) ?: AdTiersConfig()
                val tasks = mutableMapOf<String, BonusTask>()
                snapshot.child("bonusTasks").children.forEach { t ->
                    t.getValue(BonusTask::class.java)?.let { bt ->
                        val id = bt.id.ifBlank { t.key.orEmpty() }
                        tasks[id] = bt.copy(id = id)
                    }
                }
                trySend(base.copy(bonusTasks = tasks))
            }

            override fun onCancelled(error: DatabaseError) = Unit.also { trySend(AdTiersConfig()) }
        }
        ref.addValueEventListener(l)
        awaitClose { ref.removeEventListener(l) }
    }

    fun observeDailyQuizConfig(): Flow<DailyQuizConfig> = callbackFlow {
        val ref = FirebaseClient.ref(FirebasePaths.CONFIG_DAILY_QUIZ)
        val l = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) = Unit.also { trySend(snapshot.getValue(DailyQuizConfig::class.java) ?: DailyQuizConfig()) }
            override fun onCancelled(error: DatabaseError) = Unit.also { trySend(DailyQuizConfig()) }
        }
        ref.addValueEventListener(l)
        awaitClose { ref.removeEventListener(l) }
    }

    fun observeQuizQuestions(): Flow<List<QuizQuestionAdmin>> = callbackFlow {
        val ref = FirebaseClient.ref(FirebasePaths.QUIZ_QUESTIONS)
        val l = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                trySend(snapshot.children.mapNotNull { it.getValue(QuizQuestionAdmin::class.java)?.copy(id = it.key.orEmpty()) }.reversed())
            }

            override fun onCancelled(error: DatabaseError) = Unit.also { trySend(emptyList()) }
        }
        ref.addValueEventListener(l)
        awaitClose { ref.removeEventListener(l) }
    }

    fun observeAllDailyProgress(): Flow<Map<String, List<DailyProgress>>> = callbackFlow {
        val ref = FirebaseClient.ref(FirebasePaths.DAILY_PROGRESS)
        val l = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val map = mutableMapOf<String, List<DailyProgress>>()
                snapshot.children.forEach { userNode ->
                    val rows = userNode.children.mapNotNull { day ->
                        day.getValue(DailyProgress::class.java)?.copy(dateKey = day.key.orEmpty())
                    }
                    map[userNode.key.orEmpty()] = rows
                }
                trySend(map)
            }

            override fun onCancelled(error: DatabaseError) = Unit.also { trySend(emptyMap()) }
        }
        ref.addValueEventListener(l)
        awaitClose { ref.removeEventListener(l) }
    }

    fun observeRemoteConfig(): Flow<RemoteAppConfig> = callbackFlow {
        val ref = FirebaseClient.ref(FirebasePaths.APP_CONFIG)
        val l = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) = Unit.also { trySend(snapshot.getValue(RemoteAppConfig::class.java) ?: RemoteAppConfig()) }
            override fun onCancelled(error: DatabaseError) = Unit.also { trySend(RemoteAppConfig()) }
        }
        ref.addValueEventListener(l)
        awaitClose { ref.removeEventListener(l) }
    }

    fun observeAdMobSettings(): Flow<AdMobSettingsConfig> = callbackFlow {
        val ref = FirebaseClient.ref(FirebasePaths.ADMOB_SETTINGS)
        val l = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                trySend(parseAdMobSnapshot(snapshot))
            }

            override fun onCancelled(error: DatabaseError) = Unit.also { trySend(AdMobSettingsConfig()) }
        }
        ref.addValueEventListener(l)
        awaitClose { ref.removeEventListener(l) }
    }

    fun observeRemoteConfigHistory(): Flow<List<RemoteConfigVersion>> = callbackFlow {
        val ref = FirebaseClient.ref(FirebasePaths.APP_CONFIG_HISTORY)
        val l = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children.mapNotNull { entrySnap ->
                    val base = entrySnap.getValue(RemoteConfigVersion::class.java)?.copy(versionId = entrySnap.key.orEmpty())
                    val admobSnap = entrySnap.child("config").child("admob")
                    val parsedAdmob = parseAdMobSnapshot(admobSnap)
                    val byName = entrySnap.child("publishedByName").getValue(String::class.java).orEmpty()
                    base?.copy(
                        config = base.config.copy(admob = parsedAdmob),
                        publishedByName = byName.ifBlank { base.publishedByName },
                    )
                }.sortedByDescending { it.publishedAt }
                trySend(list)
            }

            override fun onCancelled(error: DatabaseError) = Unit.also { trySend(emptyList()) }
        }
        ref.addValueEventListener(l)
        awaitClose { ref.removeEventListener(l) }
    }

    private fun parseAdMobSnapshot(snapshot: DataSnapshot): AdMobSettingsConfig =
        AdMobSettingsConfig(
            appId = snapshot.child("ADMOB_APP_ID").getValue(String::class.java).orEmpty(),
            rewardedHighId = snapshot.child("ADMOB_REWARDED_HIGH_ID").getValue(String::class.java).orEmpty(),
            rewardedInterstitialLowId = snapshot.child("ADMOB_REWARDED_INTERSTITIAL_LOW_ID").getValue(String::class.java).orEmpty(),
            pendingApkBuild = snapshot.child("pendingApkBuild").getValue(Boolean::class.java) == true,
            updatedAt = snapshot.child("updatedAt").getValue(Long::class.java) ?: 0L,
            updatedBy = snapshot.child("updatedBy").getValue(String::class.java).orEmpty(),
            updatedByName = snapshot.child("updatedByName").getValue(String::class.java).orEmpty(),
        )

    suspend fun saveAdTiers(cfg: AdTiersConfig) {
        runCatching {
            FirebaseClient.ref(FirebasePaths.CONFIG_AD_TIERS).setValue(cfg).await()
            authLogger.logAction("saveAdTiers", FirebasePaths.CONFIG_AD_TIERS, "maxAds=${cfg.maxAdsPerUserPerDay}")
        }
    }

    suspend fun saveDailyQuizConfig(cfg: DailyQuizConfig) {
        runCatching {
            FirebaseClient.ref(FirebasePaths.CONFIG_DAILY_QUIZ).setValue(cfg).await()
            authLogger.logAction("saveDailyQuizConfig", FirebasePaths.CONFIG_DAILY_QUIZ, "qPerDay=${cfg.questionsPerDay}")
        }
    }

    suspend fun saveQuizQuestion(
        text: String,
        type: String,
        options: List<String>,
        correctAnswers: List<String>,
        category: String,
        explanation: String,
    ) {
        runCatching {
            val salt = UUID.randomUUID().toString().replace("-", "").take(16)
            val hashes = correctAnswers.filter { it.isNotBlank() }.map { ans ->
                sha256("$salt:${ans.trim().lowercase()}")
            }
            val ref = FirebaseClient.ref(FirebasePaths.QUIZ_QUESTIONS).push()
            ref.setValue(
                QuizQuestionAdmin(
                    id = ref.key.orEmpty(),
                    text = text.trim(),
                    type = type,
                    options = options,
                    category = category.trim(),
                    enabled = true,
                    explanation = explanation.trim(),
                    answerHashes = hashes,
                    salt = salt,
                    createdAt = System.currentTimeMillis(),
                ),
            ).await()
        }
    }

    suspend fun toggleQuizQuestionEnabled(id: String, enabled: Boolean) {
        runCatching { FirebaseClient.ref("${FirebasePaths.QUIZ_QUESTIONS}/$id/enabled").setValue(enabled).await() }
    }

    suspend fun deleteQuizQuestion(id: String) {
        runCatching { FirebaseClient.ref("${FirebasePaths.QUIZ_QUESTIONS}/$id").removeValue().await() }
    }

    suspend fun setUserDailyBlocked(uid: String, dateKey: String, blocked: Boolean) {
        runCatching { FirebaseClient.ref("${FirebasePaths.dailyProgress(uid, dateKey)}/blocked").setValue(blocked).await() }
    }

    suspend fun publishRemoteConfig(cfg: RemoteAppConfig, note: String): Result<String> = runCatching {
        val payload = hashMapOf(
            "note" to note.trim(),
            "config" to buildRemoteConfigMap(cfg),
        )
        val res = FirebaseClient.functions.getHttpsCallable(CloudFunctionNames.PUBLISH_REMOTE_CONFIG).call(payload).await()
        @Suppress("UNCHECKED_CAST")
        (res.data as? Map<String, Any?>)?.get("message")?.toString() ?: "Published remote config."
    }

    suspend fun publishAdMobSettings(
        currentCfg: RemoteAppConfig,
        admob: AdMobSettingsConfig,
        note: String,
    ): Result<String> = runCatching {
        val cfgMap = buildRemoteConfigMap(currentCfg).toMutableMap()
        cfgMap["admob"] = mapOf(
            "ADMOB_APP_ID" to admob.appId.trim(),
            "ADMOB_REWARDED_HIGH_ID" to admob.rewardedHighId.trim(),
            "ADMOB_REWARDED_INTERSTITIAL_LOW_ID" to admob.rewardedInterstitialLowId.trim(),
        )
        val payload = hashMapOf("note" to note.trim(), "config" to cfgMap)
        val res = FirebaseClient.functions.getHttpsCallable(CloudFunctionNames.PUBLISH_REMOTE_CONFIG).call(payload).await()
        @Suppress("UNCHECKED_CAST")
        (res.data as? Map<String, Any?>)?.get("message")?.toString() ?: "AdMob & Remote Config published."
    }

    private fun buildRemoteConfigMap(cfg: RemoteAppConfig): Map<String, Any> = mapOf(
        "version" to cfg.version + 1,
        "features" to mapOf(
            "giftCardEnabled" to cfg.features.giftCardEnabled,
            "chatEnabled" to cfg.features.chatEnabled,
            "groupsEnabled" to cfg.features.groupsEnabled,
            "dailyTasksEnabled" to cfg.features.dailyTasksEnabled,
            "themeStoreEnabled" to cfg.features.themeStoreEnabled,
            "fontStoreEnabled" to cfg.features.fontStoreEnabled,
            "groupStoreEnabled" to cfg.features.groupStoreEnabled,
            "offersEnabled" to cfg.features.offersEnabled,
            "promotionsEnabled" to cfg.features.promotionsEnabled,
            "referralEnabled" to cfg.features.referralEnabled,
        ),
        "homeSectionOrder" to cfg.homeSectionOrder,
        "uiLabels" to cfg.uiLabels,
        "rulesPages" to cfg.rulesPages,
        "announcements" to cfg.announcements,
        "infoPages" to cfg.infoPages,
        "maxGroupMembers" to cfg.maxGroupMembers,
        "maxPromoPerDay" to cfg.maxPromoPerDay,
    )

    suspend fun rollbackRemoteConfig(versionId: String): Result<String> = runCatching {
        val res = FirebaseClient.functions.getHttpsCallable(CloudFunctionNames.ROLLBACK_REMOTE_CONFIG)
            .call(mapOf("versionId" to versionId)).await()
        @Suppress("UNCHECKED_CAST")
        (res.data as? Map<String, Any?>)?.get("message")?.toString() ?: "Rolled back remote config."
    }

    private fun sha256(input: String): String =
        MessageDigest.getInstance("SHA-256").digest(input.toByteArray()).joinToString("") { "%02x".format(it) }
}
