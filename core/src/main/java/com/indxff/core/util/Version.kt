package com.indxff.core.util

/** Same idea as cmpVer() in the HTML: >0 when a is newer than b. */
fun compareVersions(a: String, b: String): Int {
    val x = a.split('.').map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
    val y = b.split('.').map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
    for (i in 0 until maxOf(x.size, y.size)) {
        val d = (x.getOrElse(i) { 0 }) - (y.getOrElse(i) { 0 })
        if (d != 0) return if (d > 0) 1 else -1
    }
    return 0
}
