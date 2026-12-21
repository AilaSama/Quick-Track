package com.aila.quicktrack.model

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.luminance
import com.aila.quicktrack.data.AnimationSpeedConfig
import com.aila.quicktrack.data.AppColorScheme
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
    fun deviceDynamicColorSchemeIsAlwaysFirst() {
        assertEquals(AppColorScheme.DEVICE_DYNAMIC, AppColorScheme.entries.first())
        assertTrue(AppColorScheme.entries.size >= 6)
    }

    @Test
    fun animationSpeedSnapsAndScalesCorrectly() {
        assertEquals(0.6f, AnimationSpeedConfig.snap(0.4f), 0.001f)
        assertEquals(0.6f, AnimationSpeedConfig.snap(0.62f), 0.001f)
        assertEquals(0.8f, AnimationSpeedConfig.snap(0.79f), 0.001f)
        assertEquals(1.0f, AnimationSpeedConfig.snap(1.0f), 0.001f)
        assertEquals(1.2f, AnimationSpeedConfig.snap(1.18f), 0.001f)
        assertEquals(1.4f, AnimationSpeedConfig.snap(1.6f), 0.001f)

        assertEquals("1x", AnimationSpeedConfig.formatLabel(1.0f))
        assertEquals("0.6x", AnimationSpeedConfig.formatLabel(0.6f))
        assertEquals("1.4x", AnimationSpeedConfig.formatLabel(1.4f))

        assertEquals(500, AnimationSpeedConfig.scaledDuration(300, 0.6f))
        assertEquals(300, AnimationSpeedConfig.scaledDuration(300, 1.0f))
        assertEquals(214, AnimationSpeedConfig.scaledDuration(300, 1.4f))
    }

    @Test
    fun bilingualStringsCoverAllRequiredLabels() {
        val zh = stringsFor(AppLanguage.ZH)
        val en = stringsFor(AppLanguage.EN)

        assertEquals("设置", zh.menuSetting)
        assertEquals("关于", zh.menuAbout)
        assertEquals("导入轨道数据", zh.menuImport)
        assertEquals("导出轨道数据", zh.menuExport)
        assertEquals("此操作将删除该轨道，是否继续？", zh.deleteTrackConfirmMessage)
        assertEquals("这将创建一个.csv文件到下载文件夹内，是否继续？", zh.exportConfirmMessage)
        assertEquals("恢复撤销的响应", zh.actionRedoUndone)
        assertEquals("配色", zh.settingsColorSchemeTitle)
        assertEquals("选择配色", zh.dialogChooseColorSchemeTitle)
        assertEquals("动画速率", zh.settingsAnimationSpeedTitle)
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
        assertEquals(AppColorScheme.DEVICE_DYNAMIC, AppColorScheme.fromKey("UNKNOWN"))
        assertEquals(AppColorScheme.OCEAN, AppColorScheme.fromKey("OCEAN"))

        assertEquals(AppLanguage.ZH, AppLanguage.defaultForSystem(Locale.SIMPLIFIED_CHINESE))
        assertEquals(AppLanguage.EN, AppLanguage.defaultForSystem(Locale.US))
    }
}
