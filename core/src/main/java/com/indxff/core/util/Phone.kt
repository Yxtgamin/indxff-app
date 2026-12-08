package com.indxff.core.util

/** Phone rules copied from the web app (normPhone / phoneProblem). */
object Phone {
    /** Keeps digits only; removes a leading 91 (12 digits) or 0 (11 digits). */
    fun norm(raw: String?): String {
        var d = (raw ?: "").filter { it.isDigit() }
        if (d.length == 12 && d.startsWith("91")) d = d.substring(2)
        else if (d.length == 11 && d.startsWith("0")) d = d.substring(1)
        return d
    }

    /** Returns an error text, or "" when the number is fine. */
    fun problem(raw: String?): String {
        val d = norm(raw)
        val bad = "This number looks fake. Please enter your real mobile number."
        if (!Regex("^[6-9]\\d{9}$").matches(d)) return "Enter a valid 10-digit Indian mobile number (it starts with 6, 7, 8 or 9)."
        if (d.toSet().size < 4 || Regex("(\\d)\\1{4,}").containsMatchIn(d)) return bad
        var run = 1; var best = 1; var dir = 0
        for (i in 1 until d.length) {
            val x = d[i].code - d[i - 1].code
            if ((x == 1 || x == -1) && (x == dir || dir == 0)) { run++; dir = x }
            else if (x == 1 || x == -1) { run = 2; dir = x }
            else { run = 1; dir = 0 }
            if (run > best) best = run
        }
        if (best >= 7) return bad
        if (Regex("^(\\d{2})\\1{4}$").matches(d) || Regex("^(\\d{5})\\1$").matches(d) || Regex("^(\\d{3})\\1\\1\\d$").matches(d)) return bad
        return ""
    }
}
