package com.aila.quicktrack.data

import android.content.Context
import java.util.Locale

enum class AppThemeMode(val key: String) {
    SYSTEM("SYSTEM"),
    LIGHT("LIGHT"),
    DARK("DARK");

    companion object {
        fun fromKey(key: String?): AppThemeMode =
            entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

enum class AppLanguage(val key: String) {
    ZH("ZH"),
    EN("EN");

    companion object {
        fun fromKey(key: String?): AppLanguage =
            entries.firstOrNull { it.key == key } ?: defaultForSystem()

        fun defaultForSystem(locale: Locale = Locale.getDefault()): AppLanguage =
            if (locale.language.equals("zh", ignoreCase = true)) ZH else EN
    }
}

data class AppPreferences(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val language: AppLanguage = AppLanguage.defaultForSystem()
)

class AppPreferencesStorage(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): AppPreferences {
        val themeKey = prefs.getString(KEY_THEME_MODE, null)
        val langKey = prefs.getString(KEY_LANGUAGE, null)
        return AppPreferences(
            themeMode = AppThemeMode.fromKey(themeKey),
            language = AppLanguage.fromKey(langKey)
        )
    }

    fun saveThemeMode(mode: AppThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.key).apply()
    }

    fun saveLanguage(language: AppLanguage) {
        prefs.edit().putString(KEY_LANGUAGE, language.key).apply()
    }

    companion object {
        private const val PREFS_NAME = "quick_track_prefs"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_LANGUAGE = "language"
    }
}
