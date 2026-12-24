package com.aila.quicktrack.model

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import com.aila.quicktrack.data.AppLanguage
import com.aila.quicktrack.data.BarDensity
import com.aila.quicktrack.data.MinTimeUnit
import com.aila.quicktrack.data.TimeFormatMode
import com.aila.quicktrack.ui.i18n.stringsFor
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
    fun timelineSpacingReflectsRealResponseIntervalsAndIgnoresSubUnitTimeOfDay() {
        fun rec(day: Int, hour: Int, minute: Int = 0): TrackRecord {
            val dt = LocalDateTime.of(2026, 12, day, hour, minute, 0)
            return TrackRecord(
                id = "r-$day-$hour-$minute",
                epochDay = dt.toLocalDate().toEpochDay(),
                timestampMillis = dt.toInstant(ZoneOffset.UTC).toEpochMilli()
            )
        }

        // Morning vs late-night timestamps on Dec 10, 11, 13, 14:
        // In DAY mode, 10->11 is 1 day, 11->13 is 2 days, 13->14 is 1 day regardless of AM/PM!
        val records = listOf(
            rec(10, 23, 30),
            rec(11, 6, 15),
            rec(13, 22, 45),
            rec(14, 7, 5)
        )
        val layout = TimelineLayoutCalculator.computeBucketLayout(
            records = records,
            upcomingEpochDays = emptyList(),
            unit = MinTimeUnit.DAY,
            zoneId = ZoneOffset.UTC
        )

        assertEquals(4, layout.buckets.size)
        val gap10To11 = layout.historyPositions[1] - layout.historyPositions[0]
        val gap11To13 = layout.historyPositions[2] - layout.historyPositions[1]
        val gap13To14 = layout.historyPositions[3] - layout.historyPositions[2]

        assertEquals(0f, layout.historyPositions[3], 0.001f)
        assertEquals(1.0f, gap10To11, 0.001f)
        assertEquals(2.0f, gap11To13, 0.001f)
        assertEquals(1.0f, gap13To14, 0.001f)
        assertEquals("All 1-day gaps must be identical regardless of AM/PM", gap10To11, gap13To14, 0.0001f)
        assertTrue("2-day gap must be exactly 2x 1-day gap", gap11To13 > gap10To11 * 1.99f)
    }

    @Test
    fun sameUnitResponsesMergeIntoStackedBucketsAcrossAllUnits() {
        fun rec(
            year: Int,
            month: Int,
            day: Int,
            hour: Int,
            minute: Int,
            second: Int,
            millisOffset: Long = 0L
        ): TrackRecord {
            val dt = LocalDateTime.of(year, month, day, hour, minute, second)
            return TrackRecord(
                id = "r-$year-$month-$day-$hour-$minute-$second-$millisOffset",
                epochDay = dt.toLocalDate().toEpochDay(),
                timestampMillis = dt.toInstant(ZoneOffset.UTC).toEpochMilli() + millisOffset
            )
        }

        // Two responses on the same day (morning & afternoon) + one two days later
        val sameDayRecords = listOf(
            rec(2026, 12, 20, 9, 10, 0),
            rec(2026, 12, 20, 18, 45, 0),
            rec(2026, 12, 22, 10, 0, 0)
        )
        val dayLayout = TimelineLayoutCalculator.computeBucketLayout(
            records = sameDayRecords,
            upcomingEpochDays = emptyList(),
            unit = MinTimeUnit.DAY,
            zoneId = ZoneOffset.UTC
        )
        assertEquals(2, dayLayout.buckets.size)
        assertEquals(2, dayLayout.buckets[0].count)
        assertEquals(1, dayLayout.buckets[1].count)

        // Same records in HOUR mode stay separate because 09:xx and 18:xx are different hours
        val hourLayoutFromSameDay = TimelineLayoutCalculator.computeBucketLayout(
            records = sameDayRecords,
            upcomingEpochDays = emptyList(),
            unit = MinTimeUnit.HOUR,
            zoneId = ZoneOffset.UTC
        )
        assertEquals(3, hourLayoutFromSameDay.buckets.size)

        // Same hour (13:05 and 13:55) merges in HOUR mode, and 14:02 -> 16:59 has 1h vs 2h quantized spacing
        val hourRecords = listOf(
            rec(2026, 12, 22, 13, 5, 0),
            rec(2026, 12, 22, 13, 55, 0),
            rec(2026, 12, 22, 14, 2, 0),
            rec(2026, 12, 22, 16, 59, 0)
        )
        val hourLayout = TimelineLayoutCalculator.computeBucketLayout(
            records = hourRecords,
            upcomingEpochDays = emptyList(),
            unit = MinTimeUnit.HOUR,
            zoneId = ZoneOffset.UTC
        )
        assertEquals(3, hourLayout.buckets.size)
        assertEquals(2, hourLayout.buckets[0].count)
        assertEquals(1, hourLayout.buckets[1].count)
        assertEquals(1, hourLayout.buckets[2].count)
        val gap13To14 = hourLayout.historyPositions[1] - hourLayout.historyPositions[0]
        val gap14To16 = hourLayout.historyPositions[2] - hourLayout.historyPositions[1]
        assertEquals(1.0f, gap13To14, 0.001f)
        assertEquals(2.0f, gap14To16, 0.001f)

        // Same second merges in SECOND mode
        val secondRecords = listOf(
            rec(2026, 12, 22, 13, 5, 10, millisOffset = 100L),
            rec(2026, 12, 22, 13, 5, 10, millisOffset = 800L),
            rec(2026, 12, 22, 13, 5, 11, millisOffset = 200L)
        )
        val secondLayout = TimelineLayoutCalculator.computeBucketLayout(
            records = secondRecords,
            upcomingEpochDays = emptyList(),
            unit = MinTimeUnit.SECOND,
            zoneId = ZoneOffset.UTC
        )
        assertEquals(2, secondLayout.buckets.size)
        assertEquals(2, secondLayout.buckets[0].count)
        assertEquals(1, secondLayout.buckets[1].count)

        // Same month / same year merge in MONTH and YEAR modes
        val multiMonthRecords = listOf(
            rec(2025, 11, 5, 10, 0, 0),
            rec(2025, 11, 20, 10, 0, 0),
            rec(2025, 12, 1, 10, 0, 0),
            rec(2026, 1, 2, 10, 0, 0)
        )
        assertEquals(
            3,
            TimelineLayoutCalculator.bucketRecords(multiMonthRecords, MinTimeUnit.MONTH, ZoneOffset.UTC).size
        )
        val yearBuckets = TimelineLayoutCalculator.bucketRecords(multiMonthRecords, MinTimeUnit.YEAR, ZoneOffset.UTC)
        assertEquals(2, yearBuckets.size)
        assertEquals(3, yearBuckets[0].count)
        assertEquals(1, yearBuckets[1].count)
    }

    @Test
    fun elapsedUnitsAndStatusLabelsFollowSelectedMinTimeUnit() {
        val lastDt = LocalDateTime.of(2025, 10, 15, 10, 0, 0)
        val nowDt = LocalDateTime.of(2026, 12, 24, 13, 25, 40)
        val record = TrackRecord(
            id = "last",
            epochDay = lastDt.toLocalDate().toEpochDay(),
            timestampMillis = lastDt.toInstant(ZoneOffset.UTC).toEpochMilli()
        )
        val nowMillis = nowDt.toInstant(ZoneOffset.UTC).toEpochMilli()

        assertEquals(
            1L,
            TimelineTimeFormatter.elapsedUnitsSinceLastResponse(listOf(record), MinTimeUnit.YEAR, nowMillis, ZoneOffset.UTC)
        )
        assertEquals(
            14L,
            TimelineTimeFormatter.elapsedUnitsSinceLastResponse(listOf(record), MinTimeUnit.MONTH, nowMillis, ZoneOffset.UTC)
        )
        assertEquals(
            435L,
            TimelineTimeFormatter.elapsedUnitsSinceLastResponse(listOf(record), MinTimeUnit.DAY, nowMillis, ZoneOffset.UTC)
        )

        val recentDt = LocalDateTime.of(2026, 12, 24, 11, 20, 10)
        val recentRec = TrackRecord(
            id = "recent",
            epochDay = recentDt.toLocalDate().toEpochDay(),
            timestampMillis = recentDt.toInstant(ZoneOffset.UTC).toEpochMilli()
        )
        assertEquals(
            2L,
            TimelineTimeFormatter.elapsedUnitsSinceLastResponse(listOf(recentRec), MinTimeUnit.HOUR, nowMillis, ZoneOffset.UTC)
        )
        assertEquals(
            125L,
            TimelineTimeFormatter.elapsedUnitsSinceLastResponse(listOf(recentRec), MinTimeUnit.MINUTE, nowMillis, ZoneOffset.UTC)
        )
        assertEquals(
            7530L,
            TimelineTimeFormatter.elapsedUnitsSinceLastResponse(listOf(recentRec), MinTimeUnit.SECOND, nowMillis, ZoneOffset.UTC)
        )

        val zh = stringsFor(AppLanguage.ZH)
        assertEquals("（上次响应是在1年前）", zh.lastResponseElapsed(MinTimeUnit.YEAR, 1L))
        assertEquals("（上次响应是在今年）", zh.lastResponseElapsed(MinTimeUnit.YEAR, 0L))
        assertEquals("（上次响应是在2个月前）", zh.lastResponseElapsed(MinTimeUnit.MONTH, 2L))
        assertEquals("（上次响应是在本月）", zh.lastResponseElapsed(MinTimeUnit.MONTH, 0L))
        assertEquals("（上次响应是在3天前）", zh.lastResponseElapsed(MinTimeUnit.DAY, 3L))
        assertEquals("（上次响应是在今天）", zh.lastResponseElapsed(MinTimeUnit.DAY, 0L))
        assertEquals("（上次响应是在2小时前）", zh.lastResponseElapsed(MinTimeUnit.HOUR, 2L))
        assertEquals("（上次响应是在1小时内）", zh.lastResponseElapsed(MinTimeUnit.HOUR, 0L))
        assertEquals("（上次响应是在5分钟前）", zh.lastResponseElapsed(MinTimeUnit.MINUTE, 5L))
        assertEquals("（上次响应是在1分钟内）", zh.lastResponseElapsed(MinTimeUnit.MINUTE, 0L))
        assertEquals("（上次响应是在12秒前）", zh.lastResponseElapsed(MinTimeUnit.SECOND, 12L))
        assertEquals("（上次响应是在刚刚）", zh.lastResponseElapsed(MinTimeUnit.SECOND, 0L))

        val en = stringsFor(AppLanguage.EN)
        assertEquals("(Last responded 2 hrs ago)", en.lastResponseElapsed(MinTimeUnit.HOUR, 2L))
        assertEquals("(Last responded just now)", en.lastResponseElapsed(MinTimeUnit.SECOND, 0L))
    }

    @Test
    fun barDensityMatchesFiveSevenNineCounts() {
        assertEquals(5, BarDensity.SPARSE.visibleBarCount)
        assertEquals(7, BarDensity.DEFAULT.visibleBarCount)
        assertEquals(9, BarDensity.DENSE.visibleBarCount)
    }
}
