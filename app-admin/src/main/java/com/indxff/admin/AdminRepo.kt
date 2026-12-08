package com.indxff.admin

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ServerValue
import com.google.firebase.database.Transaction
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.MutableData
import com.indxff.core.data.Mappers
import com.indxff.core.data.snapshots
import com.indxff.core.model.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

// small readers (core's are internal)
fun DataSnapshot.s(vararg keys: String): String { for (k in keys) { val v = child(k).value; if (v != null) return v.toString() }; return "" }
fun DataSnapshot.n(vararg keys: String): Double {
    for (k in keys) { val v = child(k).value; if (v is Number) return v.toDouble(); if (v is String) v.toDoubleOrNull()?.let { return it } }
    return 0.0
}

data class WithdrawReq(
    val uid: String, val key: String, val amount: Double, val method: String, val account: String,
    val status: String, val date: String, val reserved: Boolean,
)
data class ConfigVersion(val id: String, val ts: Long, val by: String, val json: String)
data class QuestionForm(
    val id: String?, val text: String, val type: String, val options: List<String>, val answers: List<String>,
    val category: String, val difficulty: Int, val explanation: String, val enabled: Boolean,
)
data class QStat(val shown: Long, val answered: Long, val correct: Long)
data class ProgressRow(val uid: String, val ads: Int, val coins: Double, val quizDone: Boolean, val passed: Boolean, val correct: Int, val high: Int, val low: Int)
data class DayStats(val coinsPaid: Double, val adsWatched: Long)

object AdminRepo {
    private val db get() = FirebaseDatabase.getInstance()
    private val auth get() = FirebaseAuth.getInstance()
    fun me(): String = auth.currentUser?.uid ?: ""

    private suspend fun com.google.firebase.database.DatabaseReference.txn(handler: (MutableData) -> Transaction.Result): DataSnapshot? =
        suspendCancellableCoroutine { cont ->
            runTransaction(object : Transaction.Handler {
                override fun doTransaction(currentData: MutableData): Transaction.Result = handler(currentData)
                override fun onComplete(error: DatabaseError?, committed: Boolean, currentData: DataSnapshot?) {
                    if (error != null) cont.resumeWithException(error.toException()) else cont.resume(if (committed) currentData else null)
                }
            })
        }

    private fun sha256(x: String) = MessageDigest.getInstance("SHA-256").digest(x.toByteArray()).joinToString("") { "%02x".format(it) }
    private fun norm(x: String) = x.trim().lowercase()
    private fun now() = System.currentTimeMillis()
    private fun dateText() = SimpleDateFormat("d/M/yyyy, h:mm:ss a", Locale.US).format(Date())

    // ------------------------------------------------------------ session
    /**
     * Password-only login: the owner e-mail is fixed (BuildConfig.ADMIN_LOGIN_EMAIL), the person types only the password.
     * After sign-in the role must be "owner", otherwise we sign out again. No password is ever stored in the database.
     */
    suspend fun login(pass: String): Result<Unit> = runCatching {
        val u = auth.signInWithEmailAndPassword(BuildConfig.ADMIN_LOGIN_EMAIL, pass).await().user ?: error("Login failed")
        val role = db.getReference("users/${u.uid}/role").get().await().value
        if (role != "owner") { auth.signOut(); error("This account is not an owner account.") }
    }

    /** Re-authenticates with the old password, then sets the new one. */
    suspend fun changePassword(oldPass: String, newPass: String): Result<Unit> = runCatching {
        val u = auth.currentUser ?: error("Please login again.")
        val mail = u.email ?: BuildConfig.ADMIN_LOGIN_EMAIL
        u.reauthenticate(com.google.firebase.auth.EmailAuthProvider.getCredential(mail, oldPass)).await()
        u.updatePassword(newPass).await()
        log("change_password")
        Unit
    }

    fun roleFlow(uid: String): Flow<String> = db.getReference("users/$uid/role").snapshots().map { it.value?.toString() ?: "" }

    suspend fun log(action: String, target: String = "", detail: String = "") {
        runCatching {
            db.getReference("admin_log").push().setValue(mapOf("admin" to me(), "action" to action, "target" to target, "detail" to detail, "ts" to now())).await()
        }
    }

    // ------------------------------------------------------------ dashboard + users
    fun users(): Flow<List<UserProfile>> = db.getReference("users").snapshots().map { s -> s.children.map(Mappers::user) }
    fun matchCount(): Flow<Int> = db.getReference("matches").snapshots().map { it.childrenCount.toInt() }

    suspend fun ban(uid: String, reason: String, evidence: String, temporary: Boolean, amount: Int, unit: String): Result<Unit> = runCatching {
        if (reason.isBlank()) error("Please enter a reason")
        val ban = mutableMapOf<String, Any?>("reason" to reason.trim(), "evidence" to evidence.trim(), "bannedAt" to now(),
            "type" to if (temporary) "temporary" else "permanent", "until" to null, "duration" to "Permanent")
        if (temporary) {
            if (amount < 1) error("Enter a valid time amount")
            val ms = when (unit) { "minutes" -> 60000L; "hours" -> 3600000L; else -> 86400000L }
            ban["until"] = now() + amount * ms; ban["duration"] = "$amount $unit"
        }
        db.getReference("users/$uid").updateChildren(mapOf("banned" to true, "ban" to ban)).await()
        log("ban", uid, reason.trim())
    }

    suspend fun unban(uid: String): Result<Unit> = runCatching {
        db.getReference("users/$uid").updateChildren(mapOf<String, Any?>("banned" to false, "ban" to null)).await()
        log("unban", uid)
    }

    suspend fun setRole(uid: String, role: String): Result<Unit> = runCatching {
        db.getReference("users/$uid/role").setValue(if (role == "user") null else role).await()
        log("role", uid, role)
    }

    /** amount > 0 adds, amount < 0 takes away. field = deposit | winning. */
    suspend fun adjustBalance(uid: String, field: String, amount: Double): Result<Unit> = runCatching {
        if (amount == 0.0) error("Enter an amount")
        db.getReference("users/$uid/$field").txn { d ->
            val cur = (d.value as? Number)?.toDouble() ?: 0.0
            if (cur + amount < 0) return@txn Transaction.abort()
            d.value = cur + amount; Transaction.success(d)
        } ?: error("Balance cannot go below zero")
        db.getReference("transactions/$uid").push().setValue(mapOf(
            "type" to if (amount > 0) "Admin Bonus" else "Admin Debit", "method" to "Admin", "amount" to kotlin.math.abs(amount),
            "status" to "Success", "date" to dateText())).await()
        log("balance", uid, "$field ${if (amount > 0) "+" else ""}$amount")
    }

    suspend fun clearBalances(uid: String): Result<Unit> = runCatching {
        db.getReference("users/$uid").updateChildren(mapOf("deposit" to 0, "winning" to 0)).await()
        log("clear_balance", uid)
    }

    // ------------------------------------------------------------ withdraws
    fun withdraws(): Flow<List<WithdrawReq>> = db.getReference("transactions").snapshots().map { s ->
        buildList {
            s.children.forEach { u ->
                u.children.forEach { t ->
                    if (t.s("type") == "Withdraw") add(WithdrawReq(u.key ?: "", t.key ?: "", t.n("amount"), t.s("method"), t.s("account"),
                        t.s("status"), t.s("date"), t.child("reserved").value == true))
                }
            }
        }.sortedByDescending { it.key }
    }

    /** Requests made by the new app reserve the money at request time (reserved=true): Paid only marks it, Reject refunds.
     *  Old web requests are not reserved: Paid takes the money (like the web admin). */
    suspend fun payWithdraw(r: WithdrawReq): Result<Unit> = runCatching {
        val st = db.getReference("transactions/${r.uid}/${r.key}/status")
        st.txn { d -> if (d.value != "Pending") return@txn Transaction.abort(); d.value = "Paid"; Transaction.success(d) } ?: error("Already processed")
        if (!r.reserved) {
            db.getReference("users/${r.uid}/winning").txn { d -> d.value = maxOf(0.0, ((d.value as? Number)?.toDouble() ?: 0.0) - r.amount); Transaction.success(d) }
        }
        log("withdraw_paid", r.uid, "${r.amount}")
    }

    suspend fun rejectWithdraw(r: WithdrawReq): Result<Unit> = runCatching {
        val st = db.getReference("transactions/${r.uid}/${r.key}/status")
        st.txn { d -> if (d.value != "Pending") return@txn Transaction.abort(); d.value = "Rejected"; Transaction.success(d) } ?: error("Already processed")
        if (r.reserved) {
            db.getReference("users/${r.uid}/winning").txn { d -> d.value = ((d.value as? Number)?.toDouble() ?: 0.0) + r.amount; Transaction.success(d) }
        }
        log("withdraw_rejected", r.uid, "${r.amount}")
    }

    // ------------------------------------------------------------ Daily Tasks: config
    suspend fun saveAdTiers(cfg: AdTiersConfig): Result<Unit> = runCatching {
        fun tier(t: AdTier) = mapOf("format" to t.format, "title" to t.title, "description" to t.description, "rewardPerAd" to t.rewardPerAd,
            "dailyLimit" to t.dailyLimit, "cooldownSeconds" to t.cooldownSeconds, "enabled" to t.enabled)
        db.getReference("config/ad_tiers").setValue(mapOf(
            "high" to tier(cfg.high), "low" to tier(cfg.low), "maxAdsPerUserPerDay" to cfg.maxAdsPerUserPerDay,
            "dailyBudgetCap" to cfg.dailyBudgetCap, "quizBonus" to cfg.quizBonus, "adCardsUnlocked" to cfg.adCardsUnlocked,
            "bonusTasks" to cfg.bonusTasks.mapValues { (_, b) -> mapOf("title" to b.title, "adsRequired" to b.adsRequired, "bonus" to b.bonus, "dailyLimit" to b.dailyLimit, "enabled" to b.enabled) },
        )).await()
        log("save_ad_tiers")
    }

    suspend fun saveQuizConfig(c: DailyQuizConfig): Result<Unit> = runCatching {
        db.getReference("config/daily_quiz").setValue(mapOf(
            "questionsPerDay" to c.questionsPerDay, "mode" to c.mode, "fixedDate" to c.fixedDate, "fixedIds" to c.fixedIds,
            "attemptsPerQuestion" to c.attemptsPerQuestion, "passRule" to c.passRule, "minCorrect" to c.minCorrect,
            "quizReward" to c.quizReward, "mathMin" to c.mathMin, "mathMax" to c.mathMax)).await()
        log("save_daily_quiz")
    }

    // ------------------------------------------------------------ Daily Tasks: questions
    private fun question(s: DataSnapshot) = QuizQuestionAdmin(
        id = s.key ?: "", text = s.s("text"), type = s.s("type").ifEmpty { QuestionType.MCQ },
        options = s.child("options").children.mapNotNull { it.value?.toString() }, category = s.s("category"),
        difficulty = s.n("difficulty").toInt(), enabled = s.child("enabled").value != false, explanation = s.s("explanation"),
        answerHashes = s.child("answerHashes").children.mapNotNull { it.value?.toString() }, salt = s.s("salt"), createdAt = s.n("createdAt").toLong(),
    )

    fun questions(): Flow<List<QuizQuestionAdmin>> = db.getReference("quiz_questions").snapshots().map { s ->
        s.children.map(::question).sortedByDescending { it.createdAt }
    }

    fun questionStats(): Flow<Map<String, QStat>> = db.getReference("quiz_stats").snapshots().map { s ->
        s.children.associate { (it.key ?: "") to QStat(it.n("shown").toLong(), it.n("answered").toLong(), it.n("correct").toLong()) }
    }

    private fun validate(f: QuestionForm, needAnswer: Boolean) {
        if (f.text.trim().length < 3) error("Write the question")
        if (f.type == QuestionType.MCQ) {
            val opts = f.options.map { it.trim() }.filter { it.isNotEmpty() }
            if (opts.size < 2) error("Add at least 2 options")
            if (opts.map { norm(it) }.toSet() == setOf("true", "false")) error("True/False questions are not allowed")
            if (needAnswer && f.answers.none { a -> opts.any { norm(it) == norm(a) } }) error("The correct answer must be one of the options")
        }
        if (f.type == QuestionType.TYPED && needAnswer && f.answers.none { it.isNotBlank() }) error("Enter the correct answer")
    }

    private fun newSalt(): String { val b = ByteArray(8); SecureRandom().nextBytes(b); return b.joinToString("") { "%02x".format(it) } }

    /** Answers are stored only as SHA-256(salt + lowercase answer). Empty answers on edit = keep the old answer. */
    suspend fun saveQuestion(f: QuestionForm): Result<Unit> = runCatching {
        val keepAnswer = f.id != null && f.answers.none { it.isNotBlank() }
        validate(f, needAnswer = !keepAnswer && f.type != QuestionType.MATH_AUTO)
        val map = mutableMapOf<String, Any?>("text" to f.text.trim(), "type" to f.type,
            "options" to if (f.type == QuestionType.MCQ) f.options.map { it.trim() }.filter { it.isNotEmpty() } else null,
            "category" to f.category.trim(), "difficulty" to f.difficulty, "explanation" to f.explanation.trim(), "enabled" to f.enabled)
        if (!keepAnswer && f.type != QuestionType.MATH_AUTO) {
            val salt = newSalt()
            map["salt"] = salt
            map["answerHashes"] = f.answers.filter { it.isNotBlank() }.map { sha256(salt + norm(it)) }
        }
        if (f.id == null) {
            val ref = db.getReference("quiz_questions").push()
            map["createdAt"] = now()
            ref.setValue(map).await()
        } else db.getReference("quiz_questions/${f.id}").updateChildren(map).await()
        log("save_question", f.id ?: "new")
    }

    suspend fun setQuestionEnabled(id: String, on: Boolean): Result<Unit> = runCatching { db.getReference("quiz_questions/$id/enabled").setValue(on).await(); Unit }
    suspend fun deleteQuestion(id: String): Result<Unit> = runCatching {
        db.getReference("quiz_questions/$id").removeValue().await(); db.getReference("quiz_stats/$id").removeValue().await(); log("delete_question", id)
    }

    suspend fun renameCategory(old: String, new: String, all: List<QuizQuestionAdmin>): Result<Unit> = runCatching {
        if (new.isBlank()) error("Enter a name")
        val upd = all.filter { it.category == old }.associate { "quiz_questions/${it.id}/category" to new.trim() }
        if (upd.isNotEmpty()) db.reference.updateChildren(upd).await()
    }

    /** One line = `question | option A | option B | option C | option D | correct option`  (or `question | answer` for typed). */
    fun parseBulk(text: String, category: String): Pair<List<QuestionForm>, List<String>> {
        val ok = mutableListOf<QuestionForm>(); val bad = mutableListOf<String>()
        text.lines().map { it.trim() }.filter { it.isNotEmpty() }.forEachIndexed { i, line ->
            val p = line.split("|").map { it.trim() }
            try {
                val f = when {
                    p.size == 2 -> QuestionForm(null, p[0], QuestionType.TYPED, emptyList(), p[1].split(",").map { it.trim() }, category, 1, "", true)
                    p.size >= 4 -> QuestionForm(null, p[0], QuestionType.MCQ, p.subList(1, p.size - 1), listOf(p.last()), category, 1, "", true)
                    else -> error("needs: question | options... | correct")
                }
                validate(f, needAnswer = true); ok += f
            } catch (e: Exception) { bad += "Line ${i + 1}: ${e.message}" }
        }
        return ok to bad
    }

    suspend fun importQuestions(list: List<QuestionForm>): Result<Int> = runCatching {
        val upd = mutableMapOf<String, Any?>()
        list.forEachIndexed { i, f ->
            val id = db.getReference("quiz_questions").push().key ?: error("Could not import")
            val salt = newSalt()
            upd["quiz_questions/$id"] = mapOf("text" to f.text, "type" to f.type, "options" to f.options.ifEmpty { null }, "category" to f.category, "difficulty" to 1,
                "enabled" to true, "explanation" to "", "salt" to salt, "answerHashes" to f.answers.filter { it.isNotBlank() }.map { sha256(salt + norm(it)) },
                "createdAt" to now() + i)
        }
        if (upd.isNotEmpty()) db.reference.updateChildren(upd).await()
        log("import_questions", "", "${list.size}")
        list.size
    }

    suspend fun seedSamples(): Result<Int> = runCatching {
        val s = listOf(
            QuestionForm(null, "How many players are in a Free Fire squad?", "MCQ", listOf("2", "3", "4", "5"), listOf("4"), "Free Fire", 1, "", true),
            QuestionForm(null, "7 + 5 = ?", "TYPED", emptyList(), listOf("12"), "Math", 1, "", true),
            QuestionForm(null, "Which game does this app host tournaments for?", "MCQ", listOf("Free Fire", "Chess", "Ludo", "Carrom"), listOf("Free Fire"), "App", 1, "", true),
            QuestionForm(null, "Random maths (a new sum for every player)", "MATH_AUTO", emptyList(), emptyList(), "Math", 1, "", true),
            QuestionForm(null, "How many moderators does the app have? (EDIT THIS ANSWER)", "TYPED", emptyList(), listOf("0"), "Moderators", 1, "", true),
            QuestionForm(null, "Who is the owner of the app? (EDIT THIS ANSWER)", "TYPED", emptyList(), listOf("owner"), "App Owner", 1, "", true),
            QuestionForm(null, "What is the name of this app?", "TYPED", emptyList(), listOf("indxff", "ind xff"), "App", 1, "", true),
            QuestionForm(null, "15 - 6 = ?", "TYPED", emptyList(), listOf("9"), "Math", 1, "", true),
            QuestionForm(null, "3 x 4 = ?", "TYPED", emptyList(), listOf("12"), "Math", 1, "", true),
            QuestionForm(null, "Which balance can be withdrawn?", "MCQ", listOf("Main Balance", "Winning"), listOf("Winning"), "App", 1, "", true),
        )
        s.forEach { saveQuestion(it).getOrThrow() }
        s.size
    }

    // ------------------------------------------------------------ Daily Tasks: live data
    fun dayStats(date: String): Flow<DayStats> = db.getReference("daily_stats/$date").snapshots().map { DayStats(it.n("coinsPaid"), it.n("adsWatched").toLong()) }

    suspend fun todayProgress(date: String): List<ProgressRow> {
        val all = db.getReference("daily_progress").get().await()
        return all.children.mapNotNull { u ->
            val d = u.child(date)
            if (!d.exists()) null else ProgressRow(u.key ?: "", d.n("adsToday").toInt(), d.n("coinsToday"), d.child("quizDone").value == true,
                d.child("quizPassed").value == true, d.n("correct").toInt(), d.n("highToday").toInt(), d.n("lowToday").toInt())
        }.sortedByDescending { it.ads }
    }

    fun blockedUsers(): Flow<Set<String>> = db.getReference("daily_blocked").snapshots().map { s -> s.children.filter { it.value == true }.mapNotNull { it.key }.toSet() }
    suspend fun setDailyBlocked(uid: String, on: Boolean): Result<Unit> = runCatching {
        val r = db.getReference("daily_blocked/$uid")
        if (on) r.setValue(true).await() else r.removeValue().await()
        log(if (on) "daily_block" else "daily_unblock", uid)
    }

    // ------------------------------------------------------------ Remote config
    private fun toJson(v: Any?): Any? = when (v) {
        is Map<*, *> -> JSONObject().also { o -> v.forEach { (k, x) -> o.put(k.toString(), toJson(x)) } }
        is List<*> -> JSONArray().also { a -> v.forEach { a.put(toJson(it)) } }
        else -> v
    }

    private fun fromJson(v: Any?): Any? = when (v) {
        is JSONObject -> v.keys().asSequence().associateWith { fromJson(v.get(it)) }.filterValues { it != JSONObject.NULL }
        is JSONArray -> (0 until v.length()).map { fromJson(v.get(it)) }
        JSONObject.NULL -> null
        else -> v
    }

    fun configJson(): Flow<String> = db.getReference("app_config").snapshots().map { s ->
        if (!s.exists()) "{}" else (toJson(s.value) as? JSONObject)?.toString(2) ?: "{}"
    }

    fun configHistory(): Flow<List<ConfigVersion>> = db.getReference("app_config_history").snapshots().map { s ->
        s.children.map { ConfigVersion(it.key ?: "", it.n("ts").toLong(), it.s("by"), it.s("json")) }.sortedByDescending { it.ts }
    }

    /** Strict check: must be a JSON object. Returns an error text or null. */
    fun validateJson(text: String): String? = try { JSONObject(text); null } catch (e: Exception) { e.message ?: "Invalid JSON" }

    /** Saves the old config as a version (last 20 kept), writes the new one, logs it. */
    suspend fun publishConfig(text: String): Result<Unit> = runCatching {
        val obj = try { JSONObject(text) } catch (e: Exception) { error("Invalid JSON: ${e.message}") }
        val cur = db.getReference("app_config").get().await()
        val curText = if (cur.exists()) (toJson(cur.value) as? JSONObject)?.toString() ?: "{}" else "{}"
        db.getReference("app_config_history").push().setValue(mapOf("ts" to now(), "by" to me(), "json" to curText)).await()
        val hist = db.getReference("app_config_history").get().await().children.sortedBy { it.n("ts") }
        hist.dropLast(20).forEach { it.ref.removeValue() }
        @Suppress("UNCHECKED_CAST")
        val map = fromJson(obj) as Map<String, Any?>
        if (map.isEmpty()) db.getReference("app_config").removeValue().await() else db.getReference("app_config").setValue(map).await()
        log("config_publish")
    }

    suspend fun editPage(id: String, title: String, format: String, body: String): Result<Unit> = runCatching {
        val cur = db.getReference("app_config").get().await()
        val obj = if (cur.exists()) (toJson(cur.value) as? JSONObject) ?: JSONObject() else JSONObject()
        val pages = obj.optJSONObject("pages") ?: JSONObject()
        pages.put(id, JSONObject().put("title", title).put("format", format).put("body", body))
        obj.put("pages", pages)
        publishConfig(obj.toString()).getOrThrow()
    }

    suspend fun deletePage(id: String): Result<Unit> = runCatching {
        val cur = db.getReference("app_config").get().await()
        val obj = if (cur.exists()) (toJson(cur.value) as? JSONObject) ?: JSONObject() else JSONObject()
        obj.optJSONObject("pages")?.remove(id)
        publishConfig(obj.toString()).getOrThrow()
    }

    fun pagesFrom(json: String): List<Triple<String, String, Pair<String, String>>> = runCatching {
        val p = JSONObject(json).optJSONObject("pages") ?: return emptyList()
        p.keys().asSequence().map { k -> val o = p.getJSONObject(k); Triple(k, o.optString("title"), o.optString("format", "md") to o.optString("body")) }.toList()
    }.getOrDefault(emptyList())

    // ------------------------------------------------------------ AdMob ids
    private val appIdRe = Regex("^ca-app-pub-\\d{16}~\\d{10}$")
    private val unitRe = Regex("^ca-app-pub-\\d{16}/\\d{10}$")

    /** Returns an error text or null. */
    fun validateAdMob(appId: String, rewarded: List<String>, inter: List<String>, test: Boolean): String? {
        if (appId.isNotBlank() && !appIdRe.matches(appId.trim())) return "AdMob App ID looks wrong. Example: ca-app-pub-1234567890123456~1234567890"
        (rewarded + inter).filter { it.isNotBlank() }.forEach {
            if (!unitRe.matches(it.trim())) return "Ad unit id looks wrong: $it  (example: ca-app-pub-1234567890123456/1234567890)"
        }
        if (!test && rewarded.none { it.isNotBlank() } && inter.none { it.isNotBlank() }) return "Add at least one ad unit id, or keep Test mode ON"
        return null
    }

    suspend fun saveAdMob(c: AdMobConfig): Result<Unit> = runCatching {
        val r = c.rewardedIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        val i = c.interstitialIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        validateAdMob(c.appId, r, i, c.testMode)?.let { error(it) }
        db.getReference("config/admob").setValue(mapOf("appId" to c.appId.trim(), "rewardedIds" to r, "interstitialIds" to i, "testMode" to c.testMode)).await()
        log("save_admob", "", if (c.testMode) "test" else "live")
    }
}
