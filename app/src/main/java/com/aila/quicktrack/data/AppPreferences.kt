package com.aila.quicktrack.data

import android.content.Context
import java.util.Locale
import kotlin.math.roundToInt

enum class AppThemeMode(val key: String) {
    SYSTEM("SYSTEM"),
    LIGHT("LIGHT"),
    DARK("DARK");

    companion object {
        fun fromKey(key: String?): AppThemeMode =
            entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

enum class AppColorScheme(val key: String) {
    DEVICE_DYNAMIC("DEVICE_DYNAMIC"),
    VIOLET("VIOLET"),
    OCEAN("OCEAN"),
    FOREST("FOREST"),
    SUNSET("SUNSET"),
    SAKURA("SAKURA"),
    TEAL("TEAL"),
    TERRACOTTA("TERRACOTTA");

    companion object {
        fun fromKey(key: String?): AppColorScheme =
            entries.firstOrNull { it.key == key } ?: DEVICE_DYNAMIC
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

enum class UpdateChannel(val key: String, val rank: Int) {
    STABLE("STABLE", 2),
    BETA("BETA", 1),
    ALPHA("ALPHA", 0);

    companion object {
        fun fromKey(key: String?): UpdateChannel =
            entries.firstOrNull { it.key == key } ?: ALPHA
    }
}

object AnimationSpeedConfig {
    const val MIN_SPEED = 0.6f
    const val MAX_SPEED = 1.4f
    const val STEP = 0.2f
    const val DEFAULT_SPEED = 1.0f
    const val SLIDER_STEPS = 3 // 0.6, 0.8, 1.0, 1.2, 1.4

    fun snap(raw: Float): Float {
        val clamped = raw.coerceIn(MIN_SPEED, MAX_SPEED)
        val stepIndex = ((clamped - MIN_SPEED) / STEP).roundToInt().coerceIn(0, 4)
        return ((6 + stepIndex * 2) / 10f)
    }

    fun formatLabel(speed: Float): String {
        val snapped = snap(speed)
        return if (snapped == 1.0f) "1x" else String.format(Locale.US, "%.1fx", snapped)
    }

    fun scaledDuration(baseMs: Int, speed: Float): Int {
        val safeSpeed = snap(speed)
        return (baseMs / safeSpeed).roundToInt().coerceAtLeast(1)
    }

    fun scaledStiffness(baseStiffness: Float, speed: Float): Float {
        val safeSpeed = snap(speed)
        return baseStiffness * safeSpeed
    }
}

data class AppPreferences(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val colorScheme: AppColorScheme = AppColorScheme.DEVICE_DYNAMIC,
    val language: AppLanguage = AppLanguage.defaultForSystem(),
    val animationSpeed: Float = AnimationSpeedConfig.DEFAULT_SPEED,
    val autoCheckUpdates: Boolean = true,
    val updateChannel: UpdateChannel = UpdateChannel.ALPHA
)

class AppPreferencesStorage(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): AppPreferences {
        val themeKey = prefs.getString(KEY_THEME_MODE, null)
        val colorKey = prefs.getString(KEY_COLOR_SCHEME, null)
        val langKey = prefs.getString(KEY_LANGUAGE, null)
        val animSpeed = prefs.getFloat(KEY_ANIMATION_SPEED, AnimationSpeedConfig.DEFAULT_SPEED)
        val autoCheckUpdates = prefs.getBoolean(KEY_AUTO_CHECK_UPDATES, true)
        val updateChannelKey = prefs.getString(KEY_UPDATE_CHANNEL, null)
        return AppPreferences(
            themeMode = AppThemeMode.fromKey(themeKey),
            colorScheme = AppColorScheme.fromKey(colorKey),
            language = AppLanguage.fromKey(langKey),
            animationSpeed = AnimationSpeedConfig.snap(animSpeed),
            autoCheckUpdates = autoCheckUpdates,
            updateChannel = UpdateChannel.fromKey(updateChannelKey)
        )
    }

    fun saveThemeMode(mode: AppThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.key).apply()
    }

    fun saveColorScheme(scheme: AppColorScheme) {
        prefs.edit().putString(KEY_COLOR_SCHEME, scheme.key).apply()
    }

    fun saveLanguage(language: AppLanguage) {
        prefs.edit().putString(KEY_LANGUAGE, language.key).apply()
    }

    fun saveAnimationSpeed(speed: Float) {
        prefs.edit().putFloat(KEY_ANIMATION_SPEED, AnimationSpeedConfig.snap(speed)).apply()
    }

    fun saveAutoCheckUpdates(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_CHECK_UPDATES, enabled).apply()
    }

    fun saveUpdateChannel(channel: UpdateChannel) {
        prefs.edit().putString(KEY_UPDATE_CHANNEL, channel.key).apply()
    }

    companion object {
        private const val PREFS_NAME = "quick_track_prefs"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_COLOR_SCHEME = "color_scheme"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_ANIMATION_SPEED = "animation_speed"
        private const val KEY_AUTO_CHECK_UPDATES = "auto_check_updates"
        private const val KEY_UPDATE_CHANNEL = "update_channel"
    }
}
