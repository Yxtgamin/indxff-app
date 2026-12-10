package com.indxff.user.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

class UserPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("indxff_user_prefs", Context.MODE_PRIVATE)

    private val _darkTheme = MutableStateFlow(prefs.getBoolean(KEY_DARK_THEME, true))
    val darkTheme: StateFlow<Boolean> = _darkTheme.asStateFlow()

    private val _languageCode = MutableStateFlow(prefs.getString(KEY_LANGUAGE, "en") ?: "en")
    val languageCode: StateFlow<String> = _languageCode.asStateFlow()

    private val _introSeen = MutableStateFlow(prefs.getBoolean(KEY_INTRO_SEEN, false))
    val introSeen: StateFlow<Boolean> = _introSeen.asStateFlow()

    fun setDarkTheme(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DARK_THEME, enabled).apply()
        _darkTheme.value = enabled
    }

    fun setLanguageCode(code: String) {
        prefs.edit().putString(KEY_LANGUAGE, code).apply()
        _languageCode.value = code
    }

    fun markIntroSeen() {
        prefs.edit().putBoolean(KEY_INTRO_SEEN, true).apply()
        _introSeen.value = true
    }

    fun getOrCreateDeviceId(): String {
        val existing = prefs.getString(KEY_DEVICE_ID, null)
        if (!existing.isNullOrBlank()) return existing
        val created = UUID.randomUUID().toString()
        prefs.edit().putString(KEY_DEVICE_ID, created).apply()
        return created
    }

    companion object {
        private const val KEY_DARK_THEME = "dark_theme"
        private const val KEY_LANGUAGE = "app_lang"
        private const val KEY_INTRO_SEEN = "intro_seen"
        private const val KEY_DEVICE_ID = "device_install_id"
    }
}
