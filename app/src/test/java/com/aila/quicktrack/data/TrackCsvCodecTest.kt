package com.aila.quicktrack.data

import com.aila.quicktrack.model.TrackAnalyzer
import com.aila.quicktrack.model.TrackColorPreset
import com.aila.quicktrack.model.TrackItem
import com.aila.quicktrack.model.TrackRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime

class TrackCsvCodecTest {

    @Test
    fun exportFileNameMatchesExpectedPattern() {
        val dt = LocalDateTime.of(2026, 11, 2, 16, 31, 1)
        assertEquals("export_20261102_163101.csv", TrackCsvCodec.buildExportFileName(dt))
    }

    @Test
    fun roundTripPreservesTracksWithAndWithoutRecordsAndSpecialCharacters() {
        val tracks = listOf(
            TrackItem(
                id = "track-1",
                name = "买奶茶, \"少糖\"",
                colorKey = TrackColorPreset.AMBER.key,
                createdAtMillis = 1700000000000L,
                records = listOf(
                    TrackRecord(
                        id = "r-1",
                        epochDay = LocalDate.of(2026, 12, 17).toEpochDay(),
                        timestampMillis = 1797500000000L
                    ),
                    TrackRecord(
                        id = "r-2",
                        epochDay = LocalDate.of(2026, 12, 19).toEpochDay(),
                        timestampMillis = 1797672800000L
                    )
                )
            ),
            TrackItem(
                id = "track-2",
                name = "洗床单",
                colorKey = TrackColorPreset.MONET.key,
                createdAtMillis = 1700000001000L,
                records = emptyList()
            )
        )

        val csv = TrackCsvCodec.toCsv(tracks)
        val parsed = TrackCsvCodec.fromCsv("\uFEFF$csv")

        assertEquals(2, parsed.size)
        assertEquals("买奶茶, \"少糖\"", parsed[0].name)
        assertEquals(TrackColorPreset.AMBER.key, parsed[0].colorKey)
        assertEquals(2, parsed[0].records.size)
        assertEquals(LocalDate.of(2026, 12, 17).toEpochDay(), parsed[0].records[0].epochDay)
        assertEquals(LocalDate.of(2026, 12, 19).toEpochDay(), parsed[0].records[1].epochDay)

        assertEquals("洗床单", parsed[1].name)
        assertTrue(parsed[1].records.isEmpty())
    }

    @Test
    fun sampleBathCsvHasTenRecordsAndPredictsTwoUpcomingResponses() {
        val candidates = listOf(
            File("samples/sample_bath_10_records.csv"),
            File("../samples/sample_bath_10_records.csv")
        )
        val sampleFile = candidates.first { it.exists() }
        val imported = TrackCsvCodec.fromCsv(sampleFile.readText(Charsets.UTF_8))

        assertEquals(1, imported.size)
        val bath = imported.first()
        assertEquals("洗澡", bath.name)
        assertEquals(10, bath.records.size)

        val analysis = TrackAnalyzer.analyze(bath.records, today = LocalDate.of(2026, 12, 21))
        assertEquals(2L, analysis.daysSinceLastResponse)
        assertEquals(2L, analysis.stablePeriodDays)
        assertEquals(2, analysis.upcomingEpochDays.size)
        assertEquals(LocalDate.of(2026, 12, 21).toEpochDay(), analysis.upcomingEpochDays[0])
        assertEquals(LocalDate.of(2026, 12, 23).toEpochDay(), analysis.upcomingEpochDays[1])
    }

    @Test
    fun mergeTracksDeduplicatesExistingRecordsAndAppendsNewTracks() {
        val existing = listOf(
            TrackItem(
                id = "t-1",
                name = "洗澡",
                colorKey = TrackColorPreset.SKY.key,
                records = listOf(
                    TrackRecord(id = "r-1", epochDay = 20000L, timestampMillis = 100L)
                )
            )
        )
        val imported = listOf(
            TrackItem(
                id = "t-1",
                name = "洗澡",
                colorKey = TrackColorPreset.SKY.key,
                records = listOf(
                    TrackRecord(id = "r-1", epochDay = 20000L, timestampMillis = 100L),
                    TrackRecord(id = "r-2", epochDay = 20002L, timestampMillis = 200L)
                )
            ),
            TrackItem(
                id = "t-2",
                name = "买奶茶",
                colorKey = TrackColorPreset.AMBER.key,
                records = emptyList()
            )
        )

        val merged = TrackCsvCodec.mergeTracks(existing, imported)
        assertEquals(2, merged.size)
        assertEquals(2, merged[0].records.size)
        assertEquals("买奶茶", merged[1].name)
    }
}
