package com.indxff.core.util

data class AppLanguage(val code: String, val nativeName: String, val englishName: String)

/** Same list as the HTML app (LANGS). */
val APP_LANGUAGES = listOf(
    AppLanguage("en", "English", "English"),
    AppLanguage("bn", "বাংলা", "Bengali"),
    AppLanguage("hi", "हिन्दी", "Hindi"),
    AppLanguage("ta", "தமிழ்", "Tamil"),
    AppLanguage("te", "తెలుగు", "Telugu"),
    AppLanguage("mr", "मराठी", "Marathi"),
)
