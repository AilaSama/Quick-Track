package com.aila.quicktrack.model

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import com.aila.quicktrack.data.AppLanguage
import com.aila.quicktrack.data.BarDensity
import com.aila.quicktrack.data.MinTimeUnit
import com.aila.quicktrack.data.TimeFormatMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset

class TimelineFormattingAndLayoutTest {

    @Test
    fun allSecondaryBarsAreFullyOpaqueToAvoidTrackLineIntersectionSeam() {
        val lightScheme = lightColorScheme()
        val darkScheme = darkColorScheme()

        TrackColorPreset.entries.forEach { preset ->
            val light = preset.resolvePalette(lightScheme, darkTheme = false)
            val dark = preset.resolvePalette(darkScheme, darkTheme = true)

            assertEquals("Light ${preset.key} barSecondary must be opaque", 1.0f, light.barSecondary.alpha, 0.001f)
            assertEquals("Dark ${preset.key} barSecondary must be opaque", 1.0f, dark.barSecondary.alpha, 0.001f)
            assertEquals("Light ${preset.key} barPrimary must be opaque", 1.0f, light.barPrimary.alpha, 0.001f)
            assertEquals("Dark ${preset.key} barPrimary must be opaque", 1.0f, dark.barPrimary.alpha, 0.001f)
        }
    }

    @Test
    fun topAndBottomLabelsRespectMinTimeUnitAndClockFormat() {
        val dt = LocalDateTime.of(2026, 12, 22, 13, 20, 5)
        val epochDay = dt.toLocalDate().toEpochDay()
        val tsMillis = dt.toInstant(ZoneOffset.UTC).toEpochMilli()

        assertEquals("2026", TimelineTimeFormatter.formatTopLabel(epochDay, MinTimeUnit.YEAR))
        assertEquals("2026/12", TimelineTimeFormatter.formatTopLabel(epochDay, MinTimeUnit.MONTH))
        assertEquals("12/22", TimelineTimeFormatter.formatTopLabel(epochDay, MinTimeUnit.DAY))
        assertEquals("12/22", TimelineTimeFormatter.formatTopLabel(epochDay, MinTimeUnit.MINUTE))
        assertEquals("12/22", TimelineTimeFormatter.formatTopLabel(epochDay, MinTimeUnit.SECOND))

        assertNull(
            TimelineTimeFormatter.formatBottomLabel(
                tsMillis,
                MinTimeUnit.DAY,
                TimeFormatMode.HOUR_24,
                AppLanguage.ZH,
                ZoneOffset.UTC
            )
        )
        assertEquals(
            "13:20",
            TimelineTimeFormatter.formatBottomLabel(
                tsMillis,
                MinTimeUnit.MINUTE,
                TimeFormatMode.HOUR_24,
                AppLanguage.ZH,
                ZoneOffset.UTC
            )
        )
        assertEquals(
            "13:20:05",
            TimelineTimeFormatter.formatBottomLabel(
                tsMillis,
                MinTimeUnit.SECOND,
                TimeFormatMode.HOUR_24,
                AppLanguage.ZH,
                ZoneOffset.UTC
            )
        )
        assertEquals(
            "下午1:20",
            TimelineTimeFormatter.formatBottomLabel(
                tsMillis,
                MinTimeUnit.MINUTE,
                TimeFormatMode.HOUR_12,
                AppLanguage.ZH,
                ZoneOffset.UTC
            )
        )
        assertEquals(
            "1:20 PM",
            TimelineTimeFormatter.formatBottomLabel(
                tsMillis,
                MinTimeUnit.MINUTE,
                TimeFormatMode.HOUR_12,
                AppLanguage.EN,
                ZoneOffset.UTC
            )
        )
    }

    @Test
    fun timelineSpacingReflectsRealResponseIntervals() {
        fun rec(day: Int, hour: Int = 12): TrackRecord {
            val dt = LocalDateTime.of(2026, 12, day, hour, 0, 0)
            return TrackRecord(
                id = "r-$day",
                epochDay = dt.toLocalDate().toEpochDay(),
                timestampMillis = dt.toInstant(ZoneOffset.UTC).toEpochMilli()
            )
        }

        // Intervals: 1 day (10->11), 2 days (11->13), 1 day (13->14)
        val records = listOf(rec(10), rec(11), rec(13), rec(14))
        val positions = TimelineLayoutCalculator.computePositions(records, emptyList())

        assertEquals(4, positions.historyPositions.size)
        val gap10To11 = positions.historyPositions[1] - positions.historyPositions[0]
        val gap11To13 = positions.historyPositions[2] - positions.historyPositions[1]
        val gap13To14 = positions.historyPositions[3] - positions.historyPositions[2]

        assertEquals(0f, positions.historyPositions[3], 0.001f)
        assertEquals(1.0f, gap10To11, 0.01f)
        assertEquals(2.0f, gap11To13, 0.01f)
        assertEquals(1.0f, gap13To14, 0.01f)
        assertTrue("2-day gap must be wider than 1-day gap", gap11To13 > gap10To11 * 1.8f)
    }

    @Test
    fun barDensityMatchesFiveSevenNineCounts() {
        assertEquals(5, BarDensity.SPARSE.visibleBarCount)
        assertEquals(7, BarDensity.DEFAULT.visibleBarCount)
        assertEquals(9, BarDensity.DENSE.visibleBarCount)
    }
}
