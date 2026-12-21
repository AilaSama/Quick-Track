package com.aila.quicktrack.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class TrackAnalyzerTest {

    private fun recordOn(year: Int, month: Int, day: Int, seq: Long = 0L): TrackRecord =
        TrackRecord(
            id = "rec-$year-$month-$day-$seq",
            epochDay = LocalDate.of(year, month, day).toEpochDay(),
            timestampMillis = seq
        )

    @Test
    fun emptyRecordsReturnNoLastResponseOrPredictions() {
        val result = TrackAnalyzer.analyze(emptyList(), today = LocalDate.of(2026, 12, 21))
        assertNull(result.daysSinceLastResponse)
        assertNull(result.stablePeriodDays)
        assertTrue(result.upcomingEpochDays.isEmpty())
    }

    @Test
    fun fewerThanThreeDistinctDaysDoNotPredictUpcoming() {
        val records = listOf(
            recordOn(2026, 12, 18),
            recordOn(2026, 12, 20)
        )
        val result = TrackAnalyzer.analyze(records, today = LocalDate.of(2026, 12, 21))
        assertEquals(1L, result.daysSinceLastResponse)
        assertNull(result.stablePeriodDays)
        assertTrue(result.upcomingEpochDays.isEmpty())
    }

    @Test
    fun stableTwoDayIntervalPredictsTwoUpcomingDates() {
        val records = listOf(
            recordOn(2026, 12, 15),
            recordOn(2026, 12, 17),
            recordOn(2026, 12, 19)
        )
        val result = TrackAnalyzer.analyze(records, today = LocalDate.of(2026, 12, 21))
        assertEquals(2L, result.daysSinceLastResponse)
        assertEquals(2L, result.stablePeriodDays)
        assertEquals(
            listOf(
                LocalDate.of(2026, 12, 21).toEpochDay(),
                LocalDate.of(2026, 12, 23).toEpochDay()
            ),
            result.upcomingEpochDays
        )
    }

    @Test
    fun slightlyVaryingTwoToThreeDayIntervalIsStillStable() {
        val records = listOf(
            recordOn(2026, 12, 10),
            recordOn(2026, 12, 12),
            recordOn(2026, 12, 15),
            recordOn(2026, 12, 17)
        )
        val result = TrackAnalyzer.analyze(records, today = LocalDate.of(2026, 12, 17))
        assertEquals(0L, result.daysSinceLastResponse)
        assertEquals(2L, result.stablePeriodDays)
        assertEquals(2, result.upcomingEpochDays.size)
        assertEquals(LocalDate.of(2026, 12, 19).toEpochDay(), result.upcomingEpochDays[0])
        assertEquals(LocalDate.of(2026, 12, 21).toEpochDay(), result.upcomingEpochDays[1])
    }

    @Test
    fun irregularIntervalsDoNotPredictUpcoming() {
        val records = listOf(
            recordOn(2026, 12, 1),
            recordOn(2026, 12, 2),
            recordOn(2026, 12, 9),
            recordOn(2026, 12, 11)
        )
        val result = TrackAnalyzer.analyze(records, today = LocalDate.of(2026, 12, 21))
        assertEquals(10L, result.daysSinceLastResponse)
        assertNull(result.stablePeriodDays)
        assertTrue(result.upcomingEpochDays.isEmpty())
    }

    @Test
    fun multipleRecordsOnSameDayDoNotBreakCycleDetection() {
        val records = listOf(
            recordOn(2026, 12, 11, 1),
            recordOn(2026, 12, 11, 2),
            recordOn(2026, 12, 14, 1),
            recordOn(2026, 12, 17, 1)
        )
        val result = TrackAnalyzer.analyze(records, today = LocalDate.of(2026, 12, 19))
        assertEquals(2L, result.daysSinceLastResponse)
        assertEquals(3L, result.stablePeriodDays)
        assertEquals(
            listOf(
                LocalDate.of(2026, 12, 20).toEpochDay(),
                LocalDate.of(2026, 12, 23).toEpochDay()
            ),
            result.upcomingEpochDays
        )
    }
}
