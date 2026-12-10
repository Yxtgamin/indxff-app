package com.indxff.core.util

import java.security.SecureRandom
import java.text.DecimalFormat

/**
 * Shared validation and formatting utilities aligned with update_user.html rules.
 */
object ValidationUtils {
    private val disposableDomains = setOf(
        "mailinator.com", "guerrillamail.com", "guerrillamail.net", "guerrillamail.org",
        "sharklasers.com", "grr.la", "10minutemail.com", "10minutemail.net",
        "tempmail.com", "temp-mail.org", "temp-mail.io", "tempmailo.com",
        "tempail.com", "throwawaymail.com", "yopmail.com", "yopmail.net",
        "trashmail.com", "trashmail.net", "getnada.com", "nada.email",
        "maildrop.cc", "dispostable.com", "fakeinbox.com", "mailnesia.com",
        "mintemail.com", "mohmal.com", "emailondeck.com", "burnermail.io",
        "spamgourmet.com", "mytemp.email", "discard.email", "1secmail.com",
    )

    // Excludes ambiguous 0, O, 1, I as required for GIFT-XXXX-XXXX codes
    private const val GIFT_ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ"
    private val secureRandom = SecureRandom()
    private val pointsFormat = DecimalFormat("#,##0.##")

    fun isValidRealEmail(email: String): Boolean {
        val trimmed = email.trim().lowercase()
        val atIdx = trimmed.indexOf('@')
        if (atIdx <= 0 || atIdx >= trimmed.lastIndex) return false
        val domain = trimmed.substring(atIdx + 1)
        if (!domain.contains('.')) return false
        return domain !in disposableDomains
    }

    fun normalizePhone(phone: String): String {
        val digits = phone.filter { it.isDigit() }
        return if (digits.length >= 10) digits.takeLast(10) else digits
    }

    fun isValidPhone(phone: String): Boolean {
        val norm = normalizePhone(phone)
        return norm.length == 10 && !norm.all { it == norm.first() }
    }

    fun maskEmail(email: String): String {
        val parts = email.split("@")
        if (parts.size != 2) return "***"
        val name = parts[0]
        val masked = if (name.length <= 2) "${name.firstOrNull() ?: '*'}***"
        else "${name.take(2)}***${name.last()}"
        return "$masked@${parts[1]}"
    }

    fun generateGiftCode(): String {
        fun block(): String = buildString(4) {
            repeat(4) {
                append(GIFT_ALPHABET[secureRandom.nextInt(GIFT_ALPHABET.length)])
            }
        }
        return "GIFT-${block()}-${block()}"
    }

    fun normalizeGiftCode(input: String): String {
        val cleaned = input.uppercase().replace(Regex("[^A-Z0-9]"), "")
        val body = if (cleaned.startsWith("GIFT")) cleaned.removePrefix("GIFT") else cleaned
        if (body.length != 8) return input.trim().uppercase()
        return "GIFT-${body.substring(0, 4)}-${body.substring(4, 8)}"
    }

    fun formatPoints(points: Double): String = "${pointsFormat.format(points)} pts"

    /**
     * Semantic version comparison (e.g., "1.2.0" > "1.0.5").
     */
    fun compareVersions(remote: String, local: String): Int {
        val rParts = remote.trim().removePrefix("v").split(".").map { it.toIntOrNull() ?: 0 }
        val lParts = local.trim().removePrefix("v").split(".").map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(rParts.size, lParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val l = lParts.getOrElse(i) { 0 }
            if (r != l) return r.compareTo(l)
        }
        return 0
    }

    private const val ADMOB_TEST_PUBLISHER_PREFIX = "ca-app-pub-3940256099942544"
    private val adMobAppIdRegex = Regex("^ca-app-pub-\\d{16}~\\d{10}$")
    private val adMobUnitIdRegex = Regex("^ca-app-pub-\\d{16}/\\d{10}$")

    fun isGoogleTestAdMobId(id: String): Boolean =
        id.trim().startsWith(ADMOB_TEST_PUBLISHER_PREFIX)

    fun isValidAdMobAppId(id: String, allowTestIds: Boolean = false): Boolean {
        val trimmed = id.trim()
        if (!adMobAppIdRegex.matches(trimmed)) return false
        return allowTestIds || !isGoogleTestAdMobId(trimmed)
    }

    fun isValidAdMobUnitId(id: String, allowTestIds: Boolean = false): Boolean {
        val trimmed = id.trim()
        if (!adMobUnitIdRegex.matches(trimmed)) return false
        return allowTestIds || !isGoogleTestAdMobId(trimmed)
    }

    fun validateAdMobSettings(
        appId: String,
        highUnitId: String,
        lowUnitId: String,
    ): String? {
        val a = appId.trim()
        val h = highUnitId.trim()
        val l = lowUnitId.trim()
        return when {
            a.isBlank() || h.isBlank() || l.isBlank() ->
                "All three AdMob IDs are required."
            isGoogleTestAdMobId(a) || isGoogleTestAdMobId(h) || isGoogleTestAdMobId(l) ->
                "Google sample test IDs (ca-app-pub-3940256099942544...) cannot be published as production settings."
            !isValidAdMobAppId(a) ->
                "Invalid ADMOB_APP_ID format. Expected ca-app-pub-XXXXXXXXXXXXXXXX~YYYYYYYYYY."
            !isValidAdMobUnitId(h) ->
                "Invalid ADMOB_REWARDED_HIGH_ID format. Expected ca-app-pub-XXXXXXXXXXXXXXXX/ZZZZZZZZZZ."
            !isValidAdMobUnitId(l) ->
                "Invalid ADMOB_REWARDED_INTERSTITIAL_LOW_ID format. Expected ca-app-pub-XXXXXXXXXXXXXXXX/ZZZZZZZZZZ."
            h == l ->
                "High Reward and Low Reward Ad Unit IDs must be distinct."
            else -> null
        }
    }
}
