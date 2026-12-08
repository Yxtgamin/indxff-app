package com.indxff.admin

import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.MutableData
import com.google.firebase.database.Transaction
import com.indxff.core.data.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class AdminCategory(val key: String, val name: String, val img: String)
data class AdminBanner(val key: String, val img: String, val link: String, val title: String)
data class AdminMatch(
    val key: String, val numId: Long, val title: String, val type: String, val map: String,
    val entry: Int, val totalPrize: Int, val perKill: Int, val time: String, val timestamp: Long,
    val total: Int, val joined: Int, val status: String, val categoryId: String, val categoryName: String,
    val roomId: String, val roomPass: String, val rules: String,
    val assignedTo: String, val assignedToName: String, val createdByName: String, val proofPending: Boolean,
) {
    val isOpen get() = status != "Finished" && status != "Cancelled"
}
data class MatchForm(
    val title: String, val categoryId: String, val categoryName: String, val type: String, val map: String,
    val entry: Int, val prize: Int, val perKill: Int, val slots: Int, val timestamp: Long,
    val roomId: String, val roomPass: String, val rules: String,
)
data class PlayerRow(val partKey: String, val ign: String, val gameUid: String, val joinedBy: String, val email: String)
data class ResultEntry(val joinedBy: String, val ign: String, val gameUid: String, val kills: Int = 0, val win: Int = 0, val rank: Int = 0)
data class RuleTarget(val key: String, val label: String)

const val HOME_RULES_KEY = "__home__"

/** Tournaments, results, banners and rules. Behaviour copied from the web admin; money steps are made safe against double pay. */
object TournamentRepo {
    private val db get() = FirebaseDatabase.getInstance()
    private fun stamp(ms: Long = System.currentTimeMillis()) = SimpleDateFormat("d/M/yyyy, h:mm:ss a", Locale.US).format(Date(ms))

    private suspend fun DatabaseReference.txn(handler: (MutableData) -> Transaction.Result): DataSnapshot? =
        suspendCancellableCoroutine { cont ->
            runTransaction(object : Transaction.Handler {
                override fun doTransaction(currentData: MutableData): Transaction.Result = handler(currentData)
                override fun onComplete(error: DatabaseError?, committed: Boolean, currentData: DataSnapshot?) {
                    if (error != null) cont.resumeWithException(error.toException()) else cont.resume(if (committed) currentData else null)
                }
            })
        }

    private suspend fun addNumber(path: String, delta: Double) {
        db.getReference(path).txn { d ->
            val cur = (d.value as? Number)?.toDouble() ?: (d.value as? String)?.toDoubleOrNull() ?: 0.0
            val next = cur + delta
            d.value = if (next % 1.0 == 0.0) next.toLong() else next
            Transaction.success(d)
        }
    }

    /** Sets path=true only if it was empty. Returns true when WE set it (so a step can run only once). */
    private suspend fun claim(path: String): Boolean =
        db.getReference(path).txn { d ->
            if (d.value != null) Transaction.abort() else { d.value = true; Transaction.success(d) }
        } != null

    private suspend fun record(uid: String, type: String, method: String, amount: Int, status: String, extra: Map<String, Any> = emptyMap()) {
        db.getReference("transactions/$uid").push().setValue(
            mapOf("type" to type, "method" to method, "amount" to amount, "status" to status, "date" to stamp()) + extra
        ).await()
    }

    // ------------------------------------------------------------ readers
    private fun rulesText(s: DataSnapshot): String {
        val v = s.child("rules").value ?: return ""
        if (v is String) return v
        return s.child("rules").children.mapNotNull { it.value?.toString() }.joinToString("\n\n")
    }

    private fun match(s: DataSnapshot) = AdminMatch(
        key = s.key ?: "", numId = s.n("id").toLong(), title = s.s("title"), type = s.s("type").ifEmpty { "Solo" }, map = s.s("map"),
        entry = s.n("entry").toInt(), totalPrize = s.n("total_prize").toInt(), perKill = s.n("per_kill").toInt(),
        time = s.s("time"), timestamp = s.n("timestamp").toLong(), total = s.n("total").toInt(), joined = s.n("joined").toInt(),
        status = s.s("status").ifEmpty { "Active" }, categoryId = s.s("categoryId"), categoryName = s.s("categoryName"),
        roomId = s.s("room_id"), roomPass = s.s("room_pass"), rules = rulesText(s),
        assignedTo = s.s("assignedTo"), assignedToName = s.s("assignedToName"), createdByName = s.s("createdByName"),
        proofPending = s.s("proofStatus") == "pending",
    )

    fun matches(): Flow<List<AdminMatch>> = db.getReference("matches").snapshots().map { s -> s.children.map(::match).reversed() }
    fun categories(): Flow<List<AdminCategory>> =
        db.getReference("categories").snapshots().map { s -> s.children.map { AdminCategory(it.key ?: "", it.s("name"), it.s("img", "image")) } }
    fun banners(): Flow<List<AdminBanner>> =
        db.getReference("banners").snapshots().map { s -> s.children.map { AdminBanner(it.key ?: "", it.s("img", "image"), it.s("link"), it.s("title")) } }

    // ------------------------------------------------------------ categories + banners
    suspend fun addCategory(name: String, img: String): Result<Unit> = runCatching {
        if (name.isBlank()) error("Enter Name")
        db.getReference("categories").push().setValue(mapOf("name" to name.trim(), "img" to img.trim())).await()
        AdminRepo.log("category_add", name)
    }
    suspend fun deleteCategory(key: String): Result<Unit> = runCatching {
        db.getReference("categories/$key").removeValue().await(); AdminRepo.log("category_delete", key)
    }
    suspend fun addBanner(img: String, link: String, title: String): Result<Unit> = runCatching {
        if (img.isBlank() || link.isBlank()) error("Image URL and Link are required!")
        db.getReference("banners").push().setValue(mapOf("img" to img.trim(), "link" to link.trim(), "title" to title.trim())).await()
        AdminRepo.log("banner_add", img.trim())
    }
    suspend fun deleteBanner(key: String): Result<Unit> = runCatching {
        db.getReference("banners/$key").removeValue().await(); AdminRepo.log("banner_delete", key)
    }

    // ------------------------------------------------------------ matches
    /** editKey = null creates a new match. Entry fee cannot change once players have joined. */
    suspend fun saveMatch(f: MatchForm, editKey: String?): Result<Unit> = runCatching {
        if (f.title.isBlank() || f.categoryId.isBlank()) error("Fill Required")
        if (f.timestamp <= 0) error("Choose date and time")
        val rules = if (f.rules.isBlank()) emptyList() else listOf(f.rules.replace(Regex("^\\s*\\n+|\\s+$"), ""))
        val common = mapOf(
            "title" to f.title.trim(), "total_prize" to f.prize, "per_kill" to f.perKill,
            "time" to stamp(f.timestamp), "timestamp" to f.timestamp, "map" to f.map, "total" to f.slots,
            "gameModeName" to "${f.type} - ${f.map}", "categoryId" to f.categoryId, "categoryName" to f.categoryName, "type" to f.type,
            "room_id" to f.roomId.trim(), "room_pass" to f.roomPass.trim(), "rules" to rules,
        )
        if (editKey != null) {
            val old = db.getReference("matches/$editKey").get().await()
            val joined = old.n("joined").toInt()
            if (f.slots < joined) error("Slots cannot be less than the players already joined ($joined).")
            db.getReference("matches/$editKey").updateChildren(common + ("entry" to (if (joined > 0) old.n("entry").toInt() else f.entry))).await()
            AdminRepo.log("match_edit", editKey, f.title)
        } else {
            val ref = db.getReference("matches").push()
            ref.setValue(common + mapOf("id" to System.currentTimeMillis(), "entry" to f.entry, "joined" to 0, "status" to "Active")).await()
            AdminRepo.log("match_create", ref.key ?: "", f.title)
        }
    }

    suspend fun saveRoom(key: String, id: String, pass: String): Result<Unit> = runCatching {
        db.getReference("matches/$key").updateChildren(mapOf("room_id" to id.trim(), "room_pass" to pass.trim())).await()
        AdminRepo.log("room_update", key)
    }

    suspend fun assign(key: String, uid: String?, name: String?): Result<Unit> = runCatching {
        db.getReference("matches/$key").updateChildren(mapOf(
            "assignedTo" to uid, "assignedToName" to (if (uid == null) null else name ?: "Moderator"),
            "assignedAt" to (if (uid == null) null else System.currentTimeMillis()),
        )).await()
        AdminRepo.log("match_assign", key, uid ?: "")
    }

    /** Participants live under the match key (old data: under the numeric id). Returns the path that has data. */
    private suspend fun participantsPath(key: String, numId: Long): Pair<String, DataSnapshot> {
        val p = "match_participants/$key"
        val snap = db.getReference(p).get().await()
        if (!snap.exists() && numId != 0L) {
            val alt = db.getReference("match_participants/$numId").get().await()
            if (alt.exists()) return "match_participants/$numId" to alt
        }
        return p to snap
    }

    /** Gives the entry fee back ONCE per player (marker matches/{key}/refund_done/{uid}); then clears the players. */
    private suspend fun refundPlayers(key: String): Pair<Int, Int> {
        val m = db.getReference("matches/$key").get().await()
        if (!m.exists()) return 0 to 0
        val fee = m.n("entry").toInt()
        if (m.s("status") == "Finished" || m.child("refunded").value == true) return 0 to 0
        val (path, pSnap) = participantsPath(key, m.n("id").toLong())
        var count = 0
        if (fee > 0 && pSnap.exists()) {
            val uids = pSnap.children.map { it.s("joinedBy") }.filter { it.isNotEmpty() }.distinct()
            for (uid in uids) {
                if (!db.getReference("users/$uid").get().await().exists()) continue
                if (!claim("matches/$key/refund_done/$uid")) continue
                addNumber("users/$uid/deposit", fee.toDouble())
                record(uid, "Match Refund", "System", fee, "Success", mapOf("matchTitle" to m.s("title")))
                count++
            }
        }
        db.getReference("matches/$key/refunded").setValue(true).await()
        if (pSnap.exists()) db.getReference(path).removeValue().await()
        return count to fee
    }

    /** Returns a message for the admin. */
    suspend fun cancelMatch(key: String): Result<String> = runCatching {
        val (n, fee) = refundPlayers(key)
        db.getReference("matches/$key").updateChildren(mapOf("status" to "Cancelled", "joined" to 0)).await()
        AdminRepo.log("match_cancel", key)
        if (n > 0) "Match Cancelled! Refunded ₹$fee to $n players." else "Match Cancelled! (No refund needed)"
    }

    suspend fun deleteMatch(key: String): Result<String> = runCatching {
        val (n, fee) = refundPlayers(key)
        db.getReference("matches/$key").removeValue().await()
        AdminRepo.log("match_delete", key)
        if (n > 0) "Match Deleted! Refunded ₹$fee to $n players." else "Match Deleted!"
    }

    // ------------------------------------------------------------ players
    suspend fun players(key: String): Result<List<PlayerRow>> = runCatching {
        val m = db.getReference("matches/$key").get().await()
        val (_, snap) = participantsPath(key, m.n("id").toLong())
        val emails = HashMap<String, String>()
        snap.children.map { it.s("joinedBy") }.filter { it.isNotEmpty() }.distinct().forEach { uid ->
            emails[uid] = runCatching { db.getReference("users/$uid/email").get().await().value?.toString() }.getOrNull() ?: "Unknown"
        }
        snap.children.map { PlayerRow(it.key ?: "", it.s("ign"), it.s("uid"), it.s("joinedBy"), emails[it.s("joinedBy")] ?: "Unknown") }
    }

    suspend fun removePlayer(key: String, joinedBy: String, reason: String): Result<Unit> = runCatching {
        if (reason.isBlank()) error("Please write a reason for the user")
        val m = db.getReference("matches/$key").get().await()
        if (!m.exists()) error("Match not found.")
        if (m.s("status") == "Finished" || m.s("status") == "Cancelled") error("Match already closed.")
        val fee = m.n("entry").toInt()
        val (path, snap) = participantsPath(key, m.n("id").toLong())
        val rows = snap.children.filter { it.s("joinedBy") == joinedBy }
        if (rows.isEmpty()) error("Player not found (already removed?)")
        val ign = rows[0].s("ign")
        rows.forEach { db.getReference("$path/${it.key}").removeValue().await() }
        if (fee > 0) {
            addNumber("users/$joinedBy/deposit", fee.toDouble())
            record(joinedBy, "Match Refund", "System", fee, "Success", mapOf("matchTitle" to m.s("title"), "note" to "Removed by admin: $reason"))
        }
        db.getReference("matches/$key/joined").txn { d ->
            d.value = maxOf(0L, ((d.value as? Number)?.toLong() ?: 0L) - 1L); Transaction.success(d)
        }
        db.getReference("user_notifications/$joinedBy").push().setValue(mapOf(
            "title" to "Removed from match",
            "body" to "You were removed from \"${m.s("title")}\" (Game name: $ign).\nReason: $reason" +
                (if (fee > 0) "\nYour entry fee ₹$fee has been refunded." else "") +
                "\nPlease rejoin with your real game name and real Game UID.",
            "date" to stamp(), "ts" to System.currentTimeMillis(),
        )).await()
        AdminRepo.log("match_remove_player", key, joinedBy)
    }

    // ------------------------------------------------------------ results + prizes
    suspend fun resultEntries(key: String): Result<List<ResultEntry>> = runCatching {
        val m = db.getReference("matches/$key").get().await()
        val (_, snap) = participantsPath(key, m.n("id").toLong())
        snap.children.map { ResultEntry(it.s("joinedBy"), it.s("ign"), it.s("uid")) }
    }

    /**
     * Pays winners and closes the match. Safe against double pay:
     * - a match that is already Finished is refused;
     * - every player's prize is paid only once (marker matches/{key}/prize_paid/{uid}), even if the button is pressed twice or the app dies half way and you run it again.
     * One player with several rows (Duo/Squad) gets the SUM, paid once.
     */
    suspend fun distribute(key: String, entries: List<ResultEntry>): Result<String> = runCatching {
        val m = db.getReference("matches/$key").get().await()
        if (!m.exists()) error("Match not found.")
        if (m.s("status") == "Finished") error("This match is already finished. Prizes were already paid.")
        if (m.s("status") == "Cancelled") error("This match is cancelled.")
        val perKill = m.n("per_kill").toInt()
        val totals = LinkedHashMap<String, Int>()
        entries.forEach { e -> if (e.joinedBy.isNotEmpty()) totals[e.joinedBy] = (totals[e.joinedBy] ?: 0) + e.kills * perKill + e.win }
        var paid = 0; var sum = 0
        for ((uid, amt) in totals) {
            if (amt <= 0) continue
            if (!claim("matches/$key/prize_paid/$uid")) continue
            addNumber("users/$uid/winning", amt.toDouble())
            record(uid, "Match Winnings", "Prize", amt, "Won", mapOf("matchTitle" to m.s("title")))
            paid++; sum += amt
        }
        // rank: typed value, otherwise by prize then kills
        val withTotal = entries.map { it to (it.kills * perKill + it.win) }
        val sorted = withTotal.sortedWith(compareByDescending<Pair<ResultEntry, Int>> { it.second }.thenByDescending { it.first.kills })
        val results = sorted.mapIndexed { i, (e, t) ->
            mapOf("name" to e.ign, "ign" to e.ign, "uid" to e.gameUid, "joinedBy" to e.joinedBy,
                "rank" to (if (e.rank > 0) e.rank else i + 1), "kill" to e.kills, "kills" to e.kills, "win" to t, "prize" to t)
        }
        db.getReference("matches/$key").updateChildren(mapOf("status" to "Finished", "results" to results, "finishedAt" to System.currentTimeMillis())).await()
        AdminRepo.log("match_distribute", key, "paid $paid players, ₹$sum")
        "Results distributed. Paid ₹$sum to $paid players."
    }

    // ------------------------------------------------------------ rules (home, pages, categories)
    val PAGE_RULES = listOf(
        RuleTarget("page:withdraw", "🏧 Withdraw"), RuleTarget("page:offers", "🎁 Offers"), RuleTarget("page:profile", "👤 Profile"),
        RuleTarget("page:my-matches", "🏆 My Match"), RuleTarget("page:leaderboard", "🥇 Leaderboard"),
        RuleTarget("page:refer-earn", "🤝 Refer & Earn"), RuleTarget("page:history", "🧾 History"),
        RuleTarget("page:contact", "🎧 Support"), RuleTarget("page:login", "🔐 Login Screen"),
    )

    private fun rulesPath(key: String) = when {
        key == HOME_RULES_KEY -> "home_rules"
        key.startsWith("page:") -> "app_settings/page_rules/${key.removePrefix("page:")}"
        else -> "categories/$key/rules"
    }

    suspend fun readRules(key: String): List<String> {
        val s = db.getReference(rulesPath(key)).get().await()
        if (!s.exists()) return emptyList()
        if (s.value is String) return listOf(s.value as String)
        return s.children.mapNotNull { it.value?.toString() }
    }

    private suspend fun writeRules(key: String, rules: List<String>) {
        db.getReference(rulesPath(key)).setValue(if (rules.isEmpty()) null else rules).await()
        AdminRepo.log("rules_save", key)
    }

    /** index = null adds a new rule, otherwise replaces that rule. */
    suspend fun saveRule(key: String, text: String, index: Int?): Result<List<String>> = runCatching {
        val clean = text.replace(Regex("^\\s*\\n+|\\s+$"), "")
        if (clean.isBlank()) error("Write a rule")
        val rules = readRules(key).toMutableList()
        if (index != null && index in rules.indices) rules[index] = clean else rules.add(clean)
        writeRules(key, rules); rules
    }

    suspend fun deleteRule(key: String, index: Int): Result<List<String>> = runCatching {
        val rules = readRules(key).toMutableList()
        if (index in rules.indices) rules.removeAt(index)
        writeRules(key, rules); rules
    }
}
