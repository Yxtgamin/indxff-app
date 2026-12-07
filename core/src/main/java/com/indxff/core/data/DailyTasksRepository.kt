package com.indxff.core.data

import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ServerValue
import com.google.firebase.database.Transaction
import com.google.firebase.functions.FirebaseFunctions
import com.indxff.core.BuildConfig
import com.indxff.core.model.*
import com.indxff.core.util.Dates
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.Random

/**
 * Daily Tasks (quiz + rewarded ads).
 * Cloud mode (useCloudFunctions=true): the server picks questions, checks answers and pays ad rewards (SSV).
 * Fallback mode: the device does it with database transactions. Fallback is NOT safe against cheating,
 * use it only for testing before the Cloud Functions are deployed.
 */
class DailyTasksRepository(
    private val db: FirebaseDatabase = FirebaseDatabase.getInstance(),
    private val fn: FirebaseFunctions = FirebaseFunctions.getInstance(),
) {
    private val cloud get() = BuildConfig.USE_CLOUD_FUNCTIONS

    // ------------------------------------------------------------ config + live state
    private fun parseTier(n: DataSnapshot, def: AdTier) = AdTier(
        format = n.str("format").ifEmpty { def.format }, title = n.str("title").ifEmpty { def.title },
        description = n.str("description"), rewardPerAd = n.num("rewardPerAd"), dailyLimit = n.num("dailyLimit").toInt(),
        cooldownSeconds = n.num("cooldownSeconds").toInt(), enabled = n.child("enabled").value != false,
    )

    fun tiers(): Flow<AdTiersConfig> = db.getReference("config/ad_tiers").snapshots().map { s ->
        val d = AdTiersConfig()
        AdTiersConfig(
            high = parseTier(s.child("high"), d.high), low = parseTier(s.child("low"), d.low),
            maxAdsPerUserPerDay = if (s.child("maxAdsPerUserPerDay").value == null) 10 else s.num("maxAdsPerUserPerDay").toInt(),
            dailyBudgetCap = s.num("dailyBudgetCap"), quizBonus = s.num("quizBonus"),
            adCardsUnlocked = if (s.child("adCardsUnlocked").value == null) 2 else s.num("adCardsUnlocked").toInt().coerceIn(1, 3),
            bonusTasks = s.child("bonusTasks").children.associate { t ->
                (t.key ?: "") to BonusTask(t.key ?: "", t.str("title"), t.num("adsRequired").toInt(), t.num("bonus"),
                    if (t.child("dailyLimit").value == null) 1 else t.num("dailyLimit").toInt(), t.child("enabled").value != false)
            },
        )
    }

    private fun parseQuizCfg(s: DataSnapshot) = DailyQuizConfig(
        questionsPerDay = if (s.child("questionsPerDay").value == null) 5 else s.num("questionsPerDay").toInt(),
        mode = s.str("mode").ifEmpty { "RANDOM" }, fixedDate = s.str("fixedDate"),
        fixedIds = s.child("fixedIds").children.mapNotNull { it.value?.toString() },
        attemptsPerQuestion = if (s.child("attemptsPerQuestion").value == null) 2 else s.num("attemptsPerQuestion").toInt(),
        passRule = s.str("passRule").ifEmpty { "ALL" }, minCorrect = if (s.child("minCorrect").value == null) 3 else s.num("minCorrect").toInt(),
        quizReward = s.num("quizReward"),
        mathMin = if (s.child("mathMin").value == null) 1 else s.num("mathMin").toInt(),
        mathMax = if (s.child("mathMax").value == null) 20 else s.num("mathMax").toInt(),
    )

    fun quizConfig(): Flow<DailyQuizConfig> = db.getReference("config/daily_quiz").snapshots().map(::parseQuizCfg)

    fun admob(): Flow<AdMobConfig> = db.getReference("config/admob").snapshots().map { s ->
        fun ids(k: String) = s.child(k).children.mapNotNull { it.value?.toString()?.trim()?.ifEmpty { null } }
        AdMobConfig(s.str("appId"), ids("rewardedIds"), ids("interstitialIds"), s.child("testMode").value != false)
    }

    fun blocked(uid: String): Flow<Boolean> = db.getReference("daily_blocked/$uid").snapshots().map { it.value == true }

    private fun parseState(s: DataSnapshot) = DailyState(
        qIds = s.child("qIds").children.mapNotNull { it.value?.toString() },
        attempts = s.child("attempts").children.associate { (it.key ?: "") to ((it.value as? Number)?.toInt() ?: 0) },
        solved = s.child("solved").children.filter { it.value == true }.mapNotNull { it.key }.toSet(),
        quizDone = s.flag("quizDone"), quizPassed = s.flag("quizPassed"),
        correct = s.num("correct").toInt(), answered = s.num("answered").toInt(),
        coinsToday = s.num("coinsToday"), adsToday = s.num("adsToday").toInt(),
        highToday = s.num("highToday").toInt(), lowToday = s.num("lowToday").toInt(),
        lastHighAt = s.num("lastHighAt").toLong(), lastLowAt = s.num("lastLowAt").toLong(),
        bonusClaimed = s.child("bonusClaimed").children.associate { (it.key ?: "") to ((it.value as? Number)?.toInt() ?: 0) },
    )

    fun state(uid: String, date: String): Flow<DailyState> =
        db.getReference("daily_progress/$uid/$date").snapshots().map(::parseState)

    fun history(uid: String, date: String): Flow<List<RewardEntry>> =
        db.getReference("ad_rewards/$uid/$date").snapshots().map { s ->
            s.children.map { RewardEntry(it.key ?: "", it.str("tier"), it.num("amount"), it.num("ts").toLong()) }
                .filter { it.amount > 0 }.sortedByDescending { it.ts }
        }

    // ------------------------------------------------------------ helpers
    private suspend fun call(name: String, data: Map<String, Any?>): Map<String, Any?> {
        val r = fn.getHttpsCallable(name).call(data).await()
        @Suppress("UNCHECKED_CAST")
        return (r.getData() as? Map<String, Any?>) ?: emptyMap()
    }

    private fun sha256(s: String) = MessageDigest.getInstance("SHA-256").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }
    private fun norm(s: String) = s.trim().lowercase()

    private suspend fun creditDeposit(uid: String, amount: Double) {
        db.getReference("users/$uid/deposit").txnAwait { d ->
            d.value = ((d.value as? Number)?.toDouble() ?: 0.0) + amount
            Transaction.success(d)
        }
    }

    private suspend fun record(uid: String, type: String, amount: Double) {
        val date = SimpleDateFormat("d/M/yyyy, h:mm:ss a", Locale.US).format(Date())
        db.getReference("transactions/$uid").push().setValue(
            mapOf("type" to type, "method" to "Daily Tasks", "amount" to amount, "status" to "Success", "date" to date)
        ).await()
    }

    private fun adminQuestion(s: DataSnapshot) = QuizQuestionAdmin(
        id = s.key ?: "", text = s.str("text"), type = s.str("type").ifEmpty { QuestionType.MCQ },
        options = s.child("options").children.mapNotNull { it.value?.toString() },
        category = s.str("category"), difficulty = s.num("difficulty").toInt(),
        enabled = s.child("enabled").value != false, explanation = s.str("explanation"),
        answerHashes = s.child("answerHashes").children.mapNotNull { it.value?.toString() } +
            (s.str("answerHash").takeIf { it.isNotEmpty() }?.let { listOf(it) } ?: emptyList()),
        salt = s.str("salt"),
    )

    /** MATH_AUTO: same question for the same player and day. Returns (text, answer). */
    private fun mathQuestion(uid: String, date: String, id: String, cfg: DailyQuizConfig): Pair<String, String> {
        val rnd = Random(sha256("$uid|$date|$id").take(15).toLong(16))
        val lo = minOf(cfg.mathMin, cfg.mathMax); val hi = maxOf(cfg.mathMin, cfg.mathMax)
        var a = lo + rnd.nextInt(hi - lo + 1)
        var b = lo + rnd.nextInt(hi - lo + 1)
        return when (rnd.nextInt(3)) {
            0 -> "$a + $b = ?" to (a + b).toString()
            1 -> { if (b > a) { val t = a; a = b; b = t }; "$a - $b = ?" to (a - b).toString() }
            else -> "$a × $b = ?" to (a * b).toString()
        }
    }

    // ------------------------------------------------------------ quiz
    suspend fun loadQuiz(uid: String): Result<List<QuizQuestionPublic>> = runCatching {
        if (cloud) {
            @Suppress("UNCHECKED_CAST")
            val list = (call(Functions.GET_DAILY_QUIZ, emptyMap())["questions"] as? List<Map<String, Any?>>) ?: emptyList()
            list.map {
                QuizQuestionPublic(
                    id = it["id"]?.toString() ?: "", text = it["text"]?.toString() ?: "",
                    type = it["type"]?.toString() ?: QuestionType.MCQ,
                    options = (it["options"] as? List<*>)?.map { o -> o.toString() } ?: emptyList(),
                    category = it["category"]?.toString() ?: "",
                )
            }
        } else {
            val date = Dates.todayIst()
            val cfg = parseQuizCfg(db.getReference("config/daily_quiz").get().await())
            val all = db.getReference("quiz_questions").get().await().children.map(::adminQuestion).filter { it.enabled }
            val progRef = db.getReference("daily_progress/$uid/$date")
            val saved = progRef.child("qIds").get().await().children.mapNotNull { it.value?.toString() }
            val ids = if (saved.isNotEmpty()) saved else {
                val picked = if (cfg.mode == "FIXED" && cfg.fixedDate == date && cfg.fixedIds.isNotEmpty())
                    cfg.fixedIds.filter { id -> all.any { it.id == id } }
                else {
                    val rnd = Random(sha256("$uid|$date").take(15).toLong(16))
                    all.map { it.id }.sorted().shuffled(rnd).take(cfg.questionsPerDay.coerceAtLeast(1))
                }
                if (picked.isNotEmpty()) progRef.child("qIds").setValue(picked).await()
                picked.forEach { id -> runCatching { db.getReference("quiz_stats/$id/shown").txnAwait { d -> d.value = ((d.value as? Number)?.toLong() ?: 0L) + 1L; Transaction.success(d) } } }
                picked
            }
            ids.mapNotNull { id -> all.firstOrNull { it.id == id } }.map { q ->
                if (q.type == QuestionType.MATH_AUTO) {
                    QuizQuestionPublic(q.id, mathQuestion(uid, date, q.id, cfg).first, QuestionType.MATH_AUTO, emptyList(), q.category, q.difficulty)
                } else QuizQuestionPublic(q.id, q.text, q.type, q.options, q.category, q.difficulty)
            }
        }
    }

    suspend fun submitAnswer(uid: String, qid: String, answer: String): Result<AnswerResult> = runCatching {
        if (cloud) {
            val r = call(Functions.SUBMIT_QUIZ_ANSWER, mapOf("questionId" to qid, "answer" to answer))
            AnswerResult(
                correct = r["correct"] == true, attemptsLeft = (r["attemptsLeft"] as? Number)?.toInt() ?: 0,
                done = r["done"] == true, passed = r["passed"] == true, reward = (r["reward"] as? Number)?.toDouble() ?: 0.0,
            )
        } else submitLocal(uid, qid, answer)
    }

    private suspend fun submitLocal(uid: String, qid: String, answer: String): AnswerResult {
        val date = Dates.todayIst()
        val cfg = parseQuizCfg(db.getReference("config/daily_quiz").get().await())
        val ref = db.getReference("daily_progress/$uid/$date")
        val st = parseState(ref.get().await())
        if (st.quizDone) error("The quiz is already finished for today.")
        if (qid !in st.qIds) error("This question is not part of today's quiz.")
        if (qid in st.solved || (st.attempts[qid] ?: 0) >= cfg.attemptsPerQuestion) error("No attempts left for this question.")
        val q = adminQuestion(db.getReference("quiz_questions/$qid").get().await())
        val ok = if (q.type == QuestionType.MATH_AUTO) norm(answer) == mathQuestion(uid, date, qid, cfg).second
        else norm(answer).let { n -> n.isNotEmpty() && sha256(q.salt + n) in q.answerHashes }

        runCatching {
            db.getReference("quiz_stats/$qid/answered").txnAwait { d -> d.value = ((d.value as? Number)?.toLong() ?: 0L) + 1L; Transaction.success(d) }
            if (ok) db.getReference("quiz_stats/$qid/correct").txnAwait { d -> d.value = ((d.value as? Number)?.toLong() ?: 0L) + 1L; Transaction.success(d) }
        }
        val used = (ref.child("attempts/$qid").txnAwait { d ->
            d.value = ((d.value as? Number)?.toLong() ?: 0L) + 1L; Transaction.success(d)
        }?.value as? Number)?.toInt() ?: ((st.attempts[qid] ?: 0) + 1)
        if (ok) {
            ref.child("solved/$qid").setValue(true).await()
            ref.child("correct").txnAwait { d -> d.value = ((d.value as? Number)?.toLong() ?: 0L) + 1L; Transaction.success(d) }
        }
        val now = parseState(ref.get().await())
        val finished = now.qIds.all { it in now.solved || (now.attempts[it] ?: 0) >= cfg.attemptsPerQuestion }
        var passed = false
        var reward = 0.0
        if (finished) {
            passed = if (cfg.passRule == "MIN") now.correct >= cfg.minCorrect else now.correct >= now.qIds.size
            ref.updateChildren(mapOf("quizDone" to true, "quizPassed" to passed, "answered" to now.qIds.size)).await()
            if (passed) {
                val tiers = db.getReference("config/ad_tiers/quizBonus").get().await()
                val amount = if (cfg.quizReward > 0) cfg.quizReward else (tiers.value as? Number)?.toDouble() ?: 0.0
                if (amount > 0 && ref.child("quizPaid").txnAwait { d ->
                        if (d.value != null) return@txnAwait Transaction.abort()
                        d.value = true; Transaction.success(d)
                    } != null) {
                    creditDeposit(uid, amount)
                    record(uid, "Quiz Reward", amount)
                    ref.child("coinsToday").txnAwait { d -> d.value = ((d.value as? Number)?.toDouble() ?: 0.0) + amount; Transaction.success(d) }
                    reward = amount
                }
            }
        }
        return AnswerResult(ok, (cfg.attemptsPerQuestion - used).coerceAtLeast(0), finished, passed, reward)
    }

    // ------------------------------------------------------------ ads
    /** Cloud mode: one-time code sent to AdMob as SSV custom data. The server accepts each code once. */
    suspend fun createNonce(uid: String, tier: String): String {
        val ref = db.getReference("ad_nonces/$uid").push()
        val nonce = ref.key ?: error("Could not prepare the ad")
        ref.setValue(mapOf("tier" to tier, "ts" to ServerValue.TIMESTAMP, "used" to false)).await()
        return nonce
    }

    /** Fallback mode only: credit after onUserEarnedReward on the device. */
    suspend fun creditAdLocal(uid: String, tierKey: String, cfg: AdTiersConfig): Result<Double> = runCatching {
        val t = if (tierKey == "high") cfg.high else cfg.low
        val date = Dates.todayIst()
        val now = System.currentTimeMillis()
        if (!t.enabled || t.rewardPerAd <= 0) error("This reward is not available.")
        if (cfg.dailyBudgetCap <= 0) error("The daily reward budget is not set yet.")
        val coins = db.getReference("daily_stats/$date/coinsPaid")
        coins.txnAwait { d ->
            val cur = (d.value as? Number)?.toDouble() ?: 0.0
            if (cur + t.rewardPerAd > cfg.dailyBudgetCap) return@txnAwait Transaction.abort()
            d.value = cur + t.rewardPerAd; Transaction.success(d)
        } ?: error("Today's reward budget is finished. Try again tomorrow.")

        var failure: String? = null
        var applied = false
        val countKey = if (tierKey == "high") "highToday" else "lowToday"
        val lastKey = if (tierKey == "high") "lastHighAt" else "lastLowAt"
        db.getReference("daily_progress/$uid/$date").txnAwait { d ->
            if (d.value == null) return@txnAwait Transaction.success(d)
            if (d.child("quizDone").value != true) { failure = "Finish the quiz first."; return@txnAwait Transaction.abort() }
            val ads = (d.child("adsToday").value as? Number)?.toInt() ?: 0
            val c = (d.child(countKey).value as? Number)?.toInt() ?: 0
            val last = (d.child(lastKey).value as? Number)?.toLong() ?: 0L
            if (ads >= cfg.maxAdsPerUserPerDay) { failure = "You reached today's ad limit."; return@txnAwait Transaction.abort() }
            if (c >= t.dailyLimit) { failure = "Daily limit reached for this reward."; return@txnAwait Transaction.abort() }
            if (now - last < t.cooldownSeconds * 1000L) { failure = "Please wait before the next ad."; return@txnAwait Transaction.abort() }
            d.child("adsToday").value = ads + 1
            d.child(countKey).value = c + 1
            d.child(lastKey).value = now
            d.child("coinsToday").value = ((d.child("coinsToday").value as? Number)?.toDouble() ?: 0.0) + t.rewardPerAd
            applied = true
            Transaction.success(d)
        }
        if (!applied) {
            coins.txnAwait { d -> d.value = maxOf(0.0, ((d.value as? Number)?.toDouble() ?: 0.0) - t.rewardPerAd); Transaction.success(d) }
            error(failure ?: "Not available now.")
        }
        db.getReference("daily_stats/$date/adsWatched").txnAwait { d -> d.value = ((d.value as? Number)?.toLong() ?: 0L) + 1L; Transaction.success(d) }
        creditDeposit(uid, t.rewardPerAd)
        record(uid, "Ad Reward", t.rewardPerAd)
        db.getReference("ad_rewards/$uid/$date").push().setValue(mapOf("tier" to tierKey, "amount" to t.rewardPerAd, "ts" to ServerValue.TIMESTAMP)).await()
        t.rewardPerAd
    }

    suspend fun claimBonus(uid: String, task: BonusTask): Result<Double> = runCatching {
        if (cloud) {
            (call(Functions.CLAIM_BONUS_TASK, mapOf("taskId" to task.id))["bonus"] as? Number)?.toDouble() ?: task.bonus
        } else {
            val date = Dates.todayIst()
            val ref = db.getReference("daily_progress/$uid/$date")
            val st = parseState(ref.get().await())
            val claimed = st.bonusClaimed[task.id] ?: 0
            if (!task.enabled || claimed >= task.dailyLimit || st.adsToday < task.adsRequired * (claimed + 1)) error("Not ready yet.")
            ref.child("bonusClaimed/${task.id}").txnAwait { d ->
                val c = (d.value as? Number)?.toInt() ?: 0
                if (c != claimed) return@txnAwait Transaction.abort()
                d.value = c + 1; Transaction.success(d)
            } ?: error("Already claimed.")
            creditDeposit(uid, task.bonus)
            record(uid, "Ad Reward", task.bonus)
            ref.child("coinsToday").txnAwait { d -> d.value = ((d.value as? Number)?.toDouble() ?: 0.0) + task.bonus; Transaction.success(d) }
            task.bonus
        }
    }
}
