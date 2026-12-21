package com.aila.quicktrack.model

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.luminance
import com.aila.quicktrack.data.AppLanguage
import com.aila.quicktrack.data.AppThemeMode
import com.aila.quicktrack.ui.i18n.stringsFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class AppPreferencesAndPaletteTest {

    @Test
    fun darkModeCardBackgroundsAreLowLuminanceAndDistinctFromLightMode() {
        val lightScheme = lightColorScheme()
        val darkScheme = darkColorScheme()

        assertTrue("Should offer expanded color choices", TrackColorPreset.entries.size >= 12)

        TrackColorPreset.entries
            .filter { it != TrackColorPreset.MONET }
            .forEach { preset ->
                val light = preset.resolvePalette(lightScheme, darkTheme = false)
                val dark = preset.resolvePalette(darkScheme, darkTheme = true)

                assertNotEquals(
                    "Preset ${preset.key} should have distinct light/dark backgrounds",
                    light.cardBackground,
                    dark.cardBackground
                )
                assertTrue(
                    "Preset ${preset.key} dark background luminance (${dark.cardBackground.luminance()}) should be comfortable in dark mode",
                    dark.cardBackground.luminance() < 0.12f
                )
                assertTrue(
                    "Preset ${preset.key} light background luminance (${light.cardBackground.luminance()}) should be bright in light mode",
                    light.cardBackground.luminance() > 0.50f
                )
            }
    }

    @Test
    fun bilingualStringsCoverSettingAboutAndImportHint() {
        val zh = stringsFor(AppLanguage.ZH)
        val en = stringsFor(AppLanguage.EN)

        assertEquals("设置", zh.menuSetting)
        assertEquals("关于", zh.menuAbout)
        assertEquals("选择受Quick Track支持的.csv文件", zh.importPickerHint)

        assertEquals("Setting", en.menuSetting)
        assertEquals("About", en.menuAbout)
        assertTrue(en.importPickerHint.contains(".csv"))
    }

    @Test
    fun preferenceEnumParsingFallsBackSafely() {
        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.fromKey("UNKNOWN"))
        assertEquals(AppThemeMode.DARK, AppThemeMode.fromKey("DARK"))
        assertEquals(AppThemeMode.LIGHT, AppThemeMode.fromKey("LIGHT"))

        assertEquals(AppLanguage.ZH, AppLanguage.defaultForSystem(Locale.SIMPLIFIED_CHINESE))
        assertEquals(AppLanguage.EN, AppLanguage.defaultForSystem(Locale.US))
    }
}
