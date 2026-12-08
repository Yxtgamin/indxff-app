package com.indxff.admin

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.google.firebase.database.FirebaseDatabase
import com.indxff.core.data.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class ContactRow(val type: String, val label: String, val value: String)
data class PayMethodRow(val id: String, val name: String, val enabled: Boolean)
data class SettingsData(
    val loaded: Boolean = false,
    val values: Map<String, String> = emptyMap(),
    val maintOn: Boolean = false, val maintMsg: String = "",
    val contacts: List<ContactRow> = emptyList(),
    val autoText: String = "", val autoUsers: Set<String> = emptySet(),
    val methods: List<PayMethodRow> = emptyList(),
)
data class NoticeRow(val key: String, val title: String, val body: String, val date: String)
data class LogRow(val key: String, val admin: String, val action: String, val target: String, val detail: String, val ts: Long)
data class ActRow(val name: String, val email: String, val secs: List<Long>, val last: Long)
data class GiftRow(val code: String, val amount: Double, val status: String, val creator: String, val creatorUid: String, val claimedName: String, val claimedBy: String, val created: Long)
data class IntroSlide(val t: String, val d: String, val hasImage: Boolean)
data class IntroData(val enabled: Boolean, val audience: String, val ver: Long, val slides: List<IntroSlide>, val images: Map<Int, String>)

/** Settings, notices, intro screens, activity / admin log, gift code list. Fields copied from the web admin. */
object ExtrasRepo {
    private val db get() = FirebaseDatabase.getInstance()
    private fun stamp() = SimpleDateFormat("d/M/yyyy, h:mm:ss a", Locale.US).format(Date())

    val SETTING_KEYS = listOf(
        "support_link", "app_name", "app_icon", "whatsapp_number", "removed_contact_link", "how_to_join_link",
        "register_help_link", "promo_help_link", "app_site_link", "share_base_url",
        "mod_max_entry", "mod_max_prize", "mod_max_slots", "mod_max_active",
        "app_version", "app_update_link", "app_update_notice",
        "referral_target", "referral_reward", "withdraw_first_min", "withdraw_next_min",
    )

    // ------------------------------------------------------------ settings
    fun settings(): Flow<SettingsData> = db.getReference("app_settings").snapshots().map { s ->
        val values = HashMap<String, String>()
        SETTING_KEYS.forEach { values[it] = s.s(it) }
        values["chat_enabled"] = if (s.child("chat_enabled").value == false) "false" else "true"
        if (values["app_version"].isNullOrEmpty()) values["app_version"] = "1.0"
        val m = s.child("maintenance")
        val ar = s.child("auto_reply")
        SettingsData(
            loaded = true, values = values,
            maintOn = m.child("on").value == true, maintMsg = m.s("message"),
            contacts = s.child("contacts").children.map { ContactRow(it.s("type").ifEmpty { "other" }, it.s("label"), it.s("value")) },
            autoText = ar.s("text"), autoUsers = ar.child("users").children.mapNotNull { if (it.value == true) it.key else null }.toSet(),
            methods = s.child("payment_methods").children.map {
                PayMethodRow(it.key ?: "", (it.value as? String) ?: it.s("name", "title", "label"), it.child("enabled").value != false && it.child("active").value != false)
            },
        )
    }

    /** Main group of the web "Save Settings" button (+ withdraw minimums). Returns an error text or null. */
    suspend fun saveSettings(f: Map<String, String>, chatEnabled: Boolean): String? = runCatching {
        for (k in listOf("register_help_link", "promo_help_link", "app_site_link")) {
            val v = (f[k] ?: "").trim(); if (v.isNotEmpty() && !Regex("^https?://", RegexOption.IGNORE_CASE).containsMatchIn(v)) return "Links must start with https://"
        }
        val share = (f["share_base_url"] ?: "").trim()
        if (share.isNotEmpty() && !Regex("^https?://", RegexOption.IGNORE_CASE).containsMatchIn(share)) return "Share Link Base URL must start with https://"
        fun posInt(k: String, def: Int) = (f[k] ?: "").trim().toIntOrNull()?.takeIf { it > 0 } ?: def
        val refTarget = (f["referral_target"] ?: "").trim().toIntOrNull() ?: 5
        val refReward = (f["referral_reward"] ?: "").trim().toDoubleOrNull() ?: 20.0
        val first = (f["withdraw_first_min"] ?: "").trim().toDoubleOrNull() ?: 10.0
        val next = (f["withdraw_next_min"] ?: "").trim().toDoubleOrNull() ?: 100.0
        db.getReference("app_settings").updateChildren(mapOf(
            "referral_target" to refTarget, "referral_reward" to refReward,
            "withdraw_first_min" to first, "withdraw_next_min" to next,
            "support_link" to (f["support_link"] ?: ""), "app_name" to (f["app_name"] ?: ""), "app_icon" to (f["app_icon"] ?: ""),
            "whatsapp_number" to (f["whatsapp_number"] ?: ""), "removed_contact_link" to (f["removed_contact_link"] ?: "").trim(),
            "how_to_join_link" to (f["how_to_join_link"] ?: ""),
            "register_help_link" to (f["register_help_link"] ?: "").trim(), "promo_help_link" to (f["promo_help_link"] ?: "").trim(),
            "app_site_link" to (f["app_site_link"] ?: "").trim(), "share_base_url" to share,
            "mod_max_entry" to posInt("mod_max_entry", 50), "mod_max_prize" to posInt("mod_max_prize", 1000),
            "mod_max_slots" to posInt("mod_max_slots", 100), "mod_max_active" to posInt("mod_max_active", 5),
            "chat_enabled" to chatEnabled,
            "app_version" to (f["app_version"] ?: ""), "app_update_link" to (f["app_update_link"] ?: ""), "app_update_notice" to (f["app_update_notice"] ?: ""),
        )).await()
        AdminRepo.log("settings_save")
        null
    }.getOrElse { it.message ?: "Error" }

    suspend fun setMaintenance(on: Boolean, message: String): Result<Unit> = runCatching {
        db.getReference("app_settings/maintenance").setValue(mapOf("on" to on, "message" to message.trim(), "at" to System.currentTimeMillis())).await()
        AdminRepo.log("maintenance", if (on) "on" else "off")
    }

    suspend fun saveContacts(list: List<ContactRow>): Result<Int> = runCatching {
        val clean = list.map { ContactRow(it.type, it.label.trim(), it.value.trim()) }.filter { it.value.isNotEmpty() }
        db.getReference("app_settings/contacts").setValue(clean.map { mapOf("type" to it.type, "label" to it.label, "value" to it.value) }.ifEmpty { null }).await()
        AdminRepo.log("contacts_save"); clean.size
    }

    /** Auto-reply is ON only with a message and at least one player (same as the web). */
    suspend fun saveAutoReply(text: String, users: Set<String>): Result<Boolean> = runCatching {
        val on = text.trim().isNotEmpty() && users.isNotEmpty()
        db.getReference("app_settings/auto_reply").setValue(if (on) mapOf("text" to text.trim(), "users" to users.associateWith { true }) else null).await()
        AdminRepo.log("auto_reply", if (on) "on" else "off"); on
    }

    // Withdraw methods: name + on/off. Both flags are written because the web uses "active" and the Android app uses "enabled".
    suspend fun saveMethod(id: String?, name: String, enabled: Boolean): Result<Unit> = runCatching {
        if (name.isBlank()) error("Please write the payment method name.")
        val data = mapOf("name" to name.trim(), "enabled" to enabled, "active" to enabled)
        if (id == null) db.getReference("app_settings/payment_methods").push().setValue(data + ("createdAt" to System.currentTimeMillis())).await()
        else db.getReference("app_settings/payment_methods/$id").updateChildren(data).await()
        AdminRepo.log("method_save", name)
    }
    suspend fun deleteMethod(id: String): Result<Unit> = runCatching {
        db.getReference("app_settings/payment_methods/$id").removeValue().await(); AdminRepo.log("method_delete", id)
    }

    // ------------------------------------------------------------ notices
    fun notices(): Flow<List<NoticeRow>> = db.getReference("notifications").snapshots().map { s ->
        s.children.map { NoticeRow(it.key ?: "", it.s("title"), it.s("body"), it.s("date")) }.reversed()
    }
    suspend fun saveNotice(id: String?, title: String, body: String): Result<Unit> = runCatching {
        if (title.isBlank()) error("Title required")
        val payload = mapOf("title" to title.trim(), "body" to body, "date" to stamp(), "ts" to System.currentTimeMillis())
        if (id == null) db.getReference("notifications").push().setValue(payload).await()
        else db.getReference("notifications/$id").updateChildren(payload).await()
        AdminRepo.log("notice_save", title.trim())
    }
    suspend fun deleteNotice(id: String): Result<Unit> = runCatching {
        db.getReference("notifications/$id").removeValue().await(); AdminRepo.log("notice_delete", id)
    }

    // ------------------------------------------------------------ intro screens
    suspend fun loadIntro(): Result<IntroData> = runCatching {
        val meta = db.getReference("app_settings/intro_meta").get().await()
        val imgs = db.getReference("intro_images").get().await()
        val images = HashMap<Int, String>()
        imgs.children.forEach { c -> c.key?.toIntOrNull()?.let { i -> c.value?.toString()?.let { v -> if (v.isNotEmpty()) images[i] = v } } }
        val sl = meta.child("slides").children.toList()
        IntroData(
            enabled = meta.child("enabled").value != false && meta.child("slides").exists(),
            audience = if (meta.s("audience") == "all") "all" else "new", ver = meta.n("ver").toLong(),
            slides = (0 until 6).map { i -> sl.getOrNull(i)?.let { IntroSlide(it.s("t"), it.s("d"), false) } ?: IntroSlide("", "", false) },
            images = images,
        )
    }

    /** newImages: index -> data-url (new picture) or "" (remove). Missing index = unchanged. */
    suspend fun saveIntro(enabled: Boolean, audience: String, ver: Long, slides: List<IntroSlide>, images: Map<Int, String>, newImages: Map<Int, String>): Result<Unit> = runCatching {
        fun has(i: Int) = (newImages[i] ?: images[i] ?: "").isNotEmpty()
        if (enabled && slides.indices.none { slides[it].t.isNotBlank() || slides[it].d.isNotBlank() || has(it) }) error("Add at least one screen (picture or text).")
        newImages.forEach { (i, v) -> db.getReference("intro_images/$i").setValue(v.ifEmpty { null }).await() }
        db.getReference("app_settings/intro_meta").setValue(mapOf(
            "enabled" to enabled, "audience" to audience, "ver" to (if (ver > 0) ver else System.currentTimeMillis()),
            "slides" to slides.mapIndexed { i, s -> mapOf("t" to s.t.trim(), "d" to s.d.trim(), "i" to (if (has(i)) 1 else 0)) },
        )).await()
        AdminRepo.log("intro_save")
    }
    suspend fun bumpIntro(): Result<Unit> = runCatching {
        db.getReference("app_settings/intro_meta/ver").setValue(System.currentTimeMillis()).await(); AdminRepo.log("intro_bump")
    }

    /** Picture for an intro screen: longest side 1100 px, JPEG, under about 330 000 characters. */
    fun introPicture(ctx: Context, uri: Uri): String? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0) return null
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 2200) sample *= 2
        val raw = ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) } ?: return null
        val k = minOf(1f, 1100f / maxOf(raw.width, raw.height))
        val bmp = if (k < 1f) Bitmap.createScaledBitmap(raw, (raw.width * k).toInt(), (raw.height * k).toInt(), true) else raw
        var out = ""
        for (q in listOf(85, 70, 55, 40)) {
            val b = ByteArrayOutputStream(); bmp.compress(Bitmap.CompressFormat.JPEG, q, b)
            out = "data:image/jpeg;base64," + Base64.encodeToString(b.toByteArray(), Base64.NO_WRAP)
            if (out.length < 330_000) break
        }
        return out
    }

    // ------------------------------------------------------------ logs
    fun adminLog(): Flow<List<LogRow>> = db.getReference("admin_log").limitToLast(200).snapshots().map { s ->
        s.children.map { LogRow(it.key ?: "", it.s("admin"), it.s("action"), it.s("target"), it.s("detail"), it.n("ts").toLong()) }.sortedByDescending { it.ts }
    }

    /** Seconds in the app per day, last 7 days (users/{uid}/activity/{yyyy-MM-dd}). Returns the day labels and the rows. */
    suspend fun activity(): Result<Pair<List<String>, List<ActRow>>> = runCatching {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val days = (6 downTo 0).map { i -> fmt.format(Calendar.getInstance().apply { add(Calendar.DAY_OF_MONTH, -i) }.time) }
        val rows = db.getReference("users").get().await().children.map { u ->
            val a = u.child("activity")
            ActRow(u.s("username", "email").ifEmpty { u.key ?: "" }, u.s("email"), days.map { d -> a.n(d).toLong() }, u.n("lastSeen").toLong())
        }.sortedByDescending { it.secs.sum() }
        days to rows
    }

    suspend fun giftCodes(): Result<List<GiftRow>> = runCatching {
        db.getReference("gift_codes").get().await().children.map { g ->
            val status = g.s("status").ifEmpty { if (g.child("claimed").value == true) "claimed" else if (g.child("cancelled").value == true) "cancelled" else "active" }
            GiftRow(g.s("code").ifEmpty { g.key ?: "" }, g.n("amount"), status, g.s("creator_name"), g.s("creator_uid", "creator"),
                g.s("claimed_name"), g.s("claimed_by", "claimedBy"), g.n("created", "createdAt").toLong())
        }.sortedByDescending { it.created }
    }
}
