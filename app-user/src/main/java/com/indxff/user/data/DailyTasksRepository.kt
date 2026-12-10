package com.indxff.user.data

import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener
import com.indxff.core.data.CloudFunctionNames
import com.indxff.core.data.FirebaseClient
import com.indxff.core.data.FirebasePaths
import com.indxff.core.model.AdMobRemoteUnits
import com.indxff.core.model.AdRewardLogEntry
import com.indxff.core.model.AdTiersConfig
import com.indxff.core.model.BonusTask
import com.indxff.core.model.DailyProgress
import com.indxff.core.model.DailyQuizConfig
import com.indxff.core.model.QuestionType
import com.indxff.core.model.QuizQuestionPublic
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class DailyQuizPayload(
    val dateKey: String = "",
    val questions: List<QuizQuestionPublic> = emptyList(),
    val quizDone: Boolean = false,
    val correctCount: Int = 0,
    val answeredCount: Int = 0,
)

data class QuizAnswerOutcome(
    val isCorrect: Boolean = false,
    val explanation: String = "",
    val correctCount: Int = 0,
    val answeredCount: Int = 0,
    val quizDone: Boolean = false,
    val pointsAwarded: Double = 0.0,
    val message: String = "",
)

class DailyTasksRepository {

    fun todayIstDateKey(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("Asia/Kolkata")
        return sdf.format(Date())
    }

    fun observeAdTiersConfig(): Flow<AdTiersConfig> = callbackFlow {
        val ref = FirebaseClient.ref(FirebasePaths.CONFIG_AD_TIERS)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val base = snapshot.getValue(AdTiersConfig::class.java) ?: AdTiersConfig()
                val tasks = mutableMapOf<String, BonusTask>()
                snapshot.child("bonusTasks").children.forEach { tSnap ->
                    tSnap.getValue(BonusTask::class.java)?.let { t ->
                        val id = t.id.ifBlank { tSnap.key.orEmpty() }
                        tasks[id] = t.copy(id = id)
                    }
                }
                trySend(base.copy(bonusTasks = tasks))
            }

            override fun onCancelled(error: DatabaseError) = Unit.also { trySend(AdTiersConfig()) }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun observeDailyQuizConfig(): Flow<DailyQuizConfig> = callbackFlow {
        val ref = FirebaseClient.ref(FirebasePaths.CONFIG_DAILY_QUIZ)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                trySend(snapshot.getValue(DailyQuizConfig::class.java) ?: DailyQuizConfig())
            }

            override fun onCancelled(error: DatabaseError) = Unit.also { trySend(DailyQuizConfig()) }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun observeRemoteAdUnits(): Flow<AdMobRemoteUnits> = callbackFlow {
        val ref = FirebaseClient.ref("${FirebasePaths.APP_CONFIG}/admob")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                trySend(
                    AdMobRemoteUnits(
                        rewardedHighId = snapshot.child("ADMOB_REWARDED_HIGH_ID").getValue(String::class.java).orEmpty(),
                        rewardedInterstitialLowId = snapshot.child("ADMOB_REWARDED_INTERSTITIAL_LOW_ID").getValue(String::class.java).orEmpty(),
                    ),
                )
            }

            override fun onCancelled(error: DatabaseError) = Unit.also { trySend(AdMobRemoteUnits()) }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun observeDailyProgress(uid: String, dateKey: String): Flow<DailyProgress> = callbackFlow {
        val ref = FirebaseClient.ref(FirebasePaths.dailyProgress(uid, dateKey))
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                trySend(snapshot.getValue(DailyProgress::class.java)?.copy(dateKey = dateKey) ?: DailyProgress(dateKey = dateKey))
            }

            override fun onCancelled(error: DatabaseError) = Unit.also { trySend(DailyProgress(dateKey = dateKey)) }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun observeAdRewards(uid: String, dateKey: String): Flow<List<AdRewardLogEntry>> = callbackFlow {
        val ref = FirebaseClient.ref(FirebasePaths.adRewards(uid, dateKey))
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children.mapNotNull { snap ->
                    snap.getValue(AdRewardLogEntry::class.java)?.copy(id = snap.key.orEmpty())
                }.sortedByDescending { it.createdAt }
                trySend(list)
            }

            override fun onCancelled(error: DatabaseError) = Unit.also { trySend(emptyList()) }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    @Suppress("UNCHECKED_CAST")
    suspend fun fetchDailyQuiz(): Result<DailyQuizPayload> = runCatching {
        val res = FirebaseClient.functions
            .getHttpsCallable(CloudFunctionNames.GET_DAILY_QUIZ)
            .call()
            .await()
        val data = res.data as? Map<String, Any?> ?: emptyMap()
        val rawQs = data["questions"] as? List<Map<String, Any?>> ?: emptyList()
        val questions = rawQs.map { q ->
            QuizQuestionPublic(
                id = q["id"]?.toString().orEmpty(),
                text = q["text"]?.toString().orEmpty(),
                type = q["type"]?.toString() ?: QuestionType.MCQ,
                options = (q["options"] as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList(),
                category = q["category"]?.toString().orEmpty(),
                difficulty = (q["difficulty"] as? Number)?.toInt() ?: 1,
            )
        }
        DailyQuizPayload(
            dateKey = data["dateKey"]?.toString() ?: todayIstDateKey(),
            questions = questions,
            quizDone = data["quizDone"] as? Boolean ?: false,
            correctCount = (data["correctCount"] as? Number)?.toInt() ?: 0,
            answeredCount = (data["answeredCount"] as? Number)?.toInt() ?: 0,
        )
    }

    @Suppress("UNCHECKED_CAST")
    suspend fun submitQuizAnswer(questionId: String, answer: String): Result<QuizAnswerOutcome> = runCatching {
        val res = FirebaseClient.functions
            .getHttpsCallable(CloudFunctionNames.SUBMIT_QUIZ_ANSWER)
            .call(mapOf("questionId" to questionId, "answer" to answer.trim()))
            .await()
        val data = res.data as? Map<String, Any?> ?: emptyMap()
        QuizAnswerOutcome(
            isCorrect = data["isCorrect"] as? Boolean ?: false,
            explanation = data["explanation"]?.toString().orEmpty(),
            correctCount = (data["correctCount"] as? Number)?.toInt() ?: 0,
            answeredCount = (data["answeredCount"] as? Number)?.toInt() ?: 0,
            quizDone = data["quizDone"] as? Boolean ?: false,
            pointsAwarded = (data["pointsAwarded"] as? Number)?.toDouble() ?: 0.0,
            message = data["message"]?.toString().orEmpty(),
        )
    }

    @Suppress("UNCHECKED_CAST")
    suspend fun issueAdNonce(tier: String): Result<String> = runCatching {
        val res = FirebaseClient.functions
            .getHttpsCallable(CloudFunctionNames.ISSUE_AD_NONCE)
            .call(mapOf("tier" to tier))
            .await()
        val data = res.data as? Map<String, Any?> ?: emptyMap()
        data["nonce"]?.toString()?.takeIf { it.isNotBlank() }
            ?: error("Unable to initialize verified ad session.")
    }

    @Suppress("UNCHECKED_CAST")
    suspend fun claimBonusTask(taskId: String): Result<String> = runCatching {
        val res = FirebaseClient.functions
            .getHttpsCallable(CloudFunctionNames.CLAIM_BONUS_TASK)
            .call(mapOf("taskId" to taskId))
            .await()
        val data = res.data as? Map<String, Any?> ?: emptyMap()
        data["message"]?.toString() ?: "Bonus virtual points claimed!"
    }
}
