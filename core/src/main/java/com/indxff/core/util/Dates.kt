package com.indxff.core.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

object Dates {
    private val IST: TimeZone = TimeZone.getTimeZone("Asia/Kolkata")

    /** yyyy-MM-dd in Asia/Kolkata (the daily reset is IST midnight). */
    fun todayIst(now: Long = System.currentTimeMillis()): String {
        val f = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        f.timeZone = IST
        return f.format(now)
    }

    /** Milliseconds until the next IST midnight (countdown timer). */
    fun millisUntilIstMidnight(now: Long = System.currentTimeMillis()): Long {
        val c = Calendar.getInstance(IST)
        c.timeInMillis = now
        c.add(Calendar.DAY_OF_YEAR, 1)
        c.set(Calendar.HOUR_OF_DAY, 0)
        c.set(Calendar.MINUTE, 0)
        c.set(Calendar.SECOND, 0)
        c.set(Calendar.MILLISECOND, 0)
        return c.timeInMillis - now
    }
}
