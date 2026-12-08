package com.indxff.core.data

import com.google.firebase.database.DataSnapshot
import com.indxff.core.model.*

/** Tolerant readers: numbers may be stored as strings, names may differ slightly. */
internal fun DataSnapshot.str(vararg keys: String): String {
    for (k in keys) { val v = child(k).value; if (v != null) return v.toString() }
    return ""
}

internal fun DataSnapshot.num(vararg keys: String): Double {
    for (k in keys) {
        val v = child(k).value
        if (v is Number) return v.toDouble()
        if (v is String) { val d = v.toDoubleOrNull(); if (d != null) return d }
    }
    return 0.0
}

/** Rules are stored as a list (web admin) or as one string: return them as one text. */
internal fun DataSnapshot.rulesText(key: String = "rules"): String {
    val c = child(key)
    val v = c.value ?: return ""
    if (v is String) return v
    return c.children.mapNotNull { it.value?.toString() }.joinToString("\n\n")
}

internal fun DataSnapshot.flag(key: String): Boolean = child(key).value == true

object Mappers {
    fun user(s: DataSnapshot) = UserProfile(
        uid = s.key ?: "", name = s.str("username", "name", "displayName", "userName"), email = s.str("email"), phone = s.str("phone"),
        photo = s.str("profile_pic", "photo", "avatar"), deposit = s.num("deposit"), winning = s.num("winning"),
        role = s.str("role").ifEmpty { "user" }, banned = s.flag("banned"), bannedUntil = s.child("ban").num("until").toLong(),
        banReason = s.child("ban").str("reason"), banDuration = s.child("ban").str("duration"),
        referralCode = s.str("referralCode"), language = s.str("language").ifEmpty { "en" },
        referCount = s.num("referCount").toInt(),
        referConsumed = if (s.child("referConsumed").value == null) -1 else s.num("referConsumed").toInt(),
        rewardClaimed = s.flag("rewardClaimed"),
    )

    fun match(s: DataSnapshot) = Match(
        dbKey = s.key ?: "", id = s.str("id"), title = s.str("title"),
        entry = s.num("entry", "fee"), totalPrize = s.num("total_prize", "prize"), perKill = s.num("per_kill"),
        time = s.str("time"), timestamp = s.num("timestamp").toLong(), map = s.str("map"),
        total = s.num("total").toInt(), joined = s.num("joined").toInt(), status = s.str("status"),
        gameMode = s.str("gameModeName"), categoryId = s.str("categoryId"), categoryName = s.str("categoryName"),
        type = s.str("type"), roomId = s.str("room_id"), roomPass = s.str("room_pass"), rules = s.rulesText(),
        results = s.child("results").children.map {
            ResultRow(
                uid = it.str("uid").ifEmpty { it.key ?: "" }, name = it.str("ign", "name"),
                rank = it.num("rank", "position").toInt(), kills = it.num("kills", "kill").toInt(),
                prize = it.num("prize", "amount", "winning", "win"),
            )
        },
    )

    fun category(s: DataSnapshot) = Category(
        id = s.key ?: "", name = s.str("name", "title"), image = s.str("image", "img", "url"), rules = s.rulesText(),
    )

    fun banner(s: DataSnapshot) = Banner(id = s.key ?: "", image = s.str("image", "img", "url"), link = s.str("link"))

    fun transaction(s: DataSnapshot) = WalletTransaction(
        id = s.key ?: "", type = s.str("type"), method = s.str("method"),
        amount = s.num("amount"), status = s.str("status"), date = s.str("date"),
    )

    /** Web format (status, creator_uid, claimed_by, created); the old Android test format (claimed/cancelled flags) is still read. */
    fun gift(s: DataSnapshot): GiftCode {
        val status = s.str("status")
        return GiftCode(
            code = s.key ?: "", amount = s.num("amount"), fromDep = s.num("fromDep"), fromWin = s.num("fromWin"),
            creator = s.str("creator_uid", "creator"), claimedBy = s.str("claimed_by", "claimedBy"),
            claimed = status == "claimed" || s.flag("claimed"), cancelled = status == "cancelled" || s.flag("cancelled"),
            createdAt = s.num("created", "createdAt").toLong(),
        )
    }

    fun settings(s: DataSnapshot, intro: DataSnapshot, feat: DataSnapshot): AppSettings {
        val m = s.child("maintenance")
        return AppSettings(
            loaded = true,
            maintenanceOn = m.flag("on"), maintenanceMessage = m.str("message"),
            appVersion = s.str("app_version"), updateNotice = s.str("app_update_notice"), updateLink = s.str("app_update_link"),
            whatsappNumber = s.str("whatsapp_number"), supportLink = s.str("support_link"), howToJoinLink = s.str("how_to_join_link"),
            paymentMethods = s.child("payment_methods").children.map {
                PaymentMethod(it.key ?: "", (it.value as? String) ?: it.str("name", "title", "label"), it.child("enabled").value != false)
            },
            withdrawFirstMin = if (s.child("withdraw_first_min").value == null) 10.0 else s.num("withdraw_first_min"),
            withdrawNextMin = if (s.child("withdraw_next_min").value == null) 100.0 else s.num("withdraw_next_min"),
            minWithdraw = s.num("min_withdraw"), maxWithdraw = s.num("max_withdraw"), withdrawRules = s.str("withdraw_rules"),
            introImages = intro.children.mapNotNull { (it.value as? String) ?: it.str("url", "image", "img").ifEmpty { null } },
            offers = s.child("offers").children.map { o ->
                Offer(
                    id = o.key ?: "", title = o.str("title"), desc = o.str("desc"), reward = o.num("reward"),
                    platform = o.str("platform"), link = o.str("link"), domain = o.str("domain"),
                    active = o.child("active").value != false, expiresAt = o.num("expiresAt").toLong(),
                    createdAt = o.num("createdAt").toLong(), avatar = o.str("avatar"), byUid = o.str("byUid"),
                    verify = o.child("verify").value != false,
                    words = o.child("words").children.mapNotNull { it.value?.toString()?.trim()?.ifEmpty { null } },
                    rev = o.str("rev"),
                )
            },
            referralTarget = s.num("referral_target").toInt().let { if (it > 0) it else 5 },
            referralReward = if (s.child("referral_reward").value == null) 20.0 else s.num("referral_reward"),
            features = AppFeatures(
                withdrawEnabled = feat.child("withdrawEnabled").value != false,
                giftCardEnabled = feat.child("giftCardEnabled").value != false,
                chatEnabled = feat.child("chatEnabled").value != false && s.child("chat_enabled").value != false,
                dailyTasksEnabled = feat.child("dailyTasksEnabled").value != false,
            ),
        )
    }
}
