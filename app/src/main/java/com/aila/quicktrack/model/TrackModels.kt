package com.aila.quicktrack.model

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.UUID
import kotlin.math.roundToLong

data class TrackRecord(
    val id: String = UUID.randomUUID().toString(),
    val epochDay: Long,
    val timestampMillis: Long = System.currentTimeMillis()
)

data class TrackItem(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val colorKey: String = TrackColorPreset.MONET.key,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val records: List<TrackRecord> = emptyList()
)

enum class TrackColorPreset(
    val key: String,
    val swatchHex: Long,
    val cardBgHex: Long,
    val barPrimaryHex: Long,
    val barSecondaryHex: Long,
    val titleHex: Long,
    val subtitleHex: Long,
    val trackLineHex: Long,
    val buttonBgHex: Long,
    val buttonTextHex: Long
) {
    MONET(
        key = "MONET",
        swatchHex = 0xFF6750A4,
        cardBgHex = 0xFFEADDFF,
        barPrimaryHex = 0xFF6750A4,
        barSecondaryHex = 0xFF9A82DB,
        titleHex = 0xFF21005D,
        subtitleHex = 0xFF4F378B,
        trackLineHex = 0xFF79747E,
        buttonBgHex = 0xFF6750A4,
        buttonTextHex = 0xFFFFFFFF
    ),
    AMBER(
        key = "AMBER",
        swatchHex = 0xFFFFB300,
        cardBgHex = 0xFFFFE082,
        barPrimaryHex = 0xFFFFA000,
        barSecondaryHex = 0xFFFFCA28,
        titleHex = 0xFF3E2723,
        subtitleHex = 0xFF6D4C41,
        trackLineHex = 0xFF757575,
        buttonBgHex = 0xFFE65100,
        buttonTextHex = 0xFFFFFFFF
    ),
    CORAL(
        key = "CORAL",
        swatchHex = 0xFFEF5350,
        cardBgHex = 0xFFFFCDD2,
        barPrimaryHex = 0xFFE53935,
        barSecondaryHex = 0xFFEF9A9A,
        titleHex = 0xFF4A1515,
        subtitleHex = 0xFF7B3B3B,
        trackLineHex = 0xFF787070,
        buttonBgHex = 0xFFC62828,
        buttonTextHex = 0xFFFFFFFF
    ),
    MINT(
        key = "MINT",
        swatchHex = 0xFF43A047,
        cardBgHex = 0xFFC8E6C9,
        barPrimaryHex = 0xFF2E7D32,
        barSecondaryHex = 0xFF81C784,
        titleHex = 0xFF1B3A1D,
        subtitleHex = 0xFF456447,
        trackLineHex = 0xFF707870,
        buttonBgHex = 0xFF2E7D32,
        buttonTextHex = 0xFFFFFFFF
    ),
    SKY(
        key = "SKY",
        swatchHex = 0xFF1E88E5,
        cardBgHex = 0xFFBBDEFB,
        barPrimaryHex = 0xFF1565C0,
        barSecondaryHex = 0xFF64B5F6,
        titleHex = 0xFF0D2B4E,
        subtitleHex = 0xFF3B5A7A,
        trackLineHex = 0xFF6D7680,
        buttonBgHex = 0xFF1565C0,
        buttonTextHex = 0xFFFFFFFF
    ),
    LAVENDER(
        key = "LAVENDER",
        swatchHex = 0xFF8E24AA,
        cardBgHex = 0xFFE1BEE7,
        barPrimaryHex = 0xFF7B1FA2,
        barSecondaryHex = 0xFFBA68C8,
        titleHex = 0xFF380C4A,
        subtitleHex = 0xFF643B73,
        trackLineHex = 0xFF78707C,
        buttonBgHex = 0xFF6A1B9A,
        buttonTextHex = 0xFFFFFFFF
    ),
    TEAL(
        key = "TEAL",
        swatchHex = 0xFF00897B,
        cardBgHex = 0xFFB2DFDB,
        barPrimaryHex = 0xFF00695C,
        barSecondaryHex = 0xFF4DB6AC,
        titleHex = 0xFF0A332E,
        subtitleHex = 0xFF38605B,
        trackLineHex = 0xFF6E7A78,
        buttonBgHex = 0xFF00695C,
        buttonTextHex = 0xFFFFFFFF
    );

    companion object {
        fun fromKey(key: String): TrackColorPreset =
            entries.firstOrNull { it.key == key } ?: MONET
    }
}

data class TrackPalette(
    val swatch: Color,
    val cardBackground: Color,
    val barPrimary: Color,
    val barSecondary: Color,
    val title: Color,
    val subtitle: Color,
    val dateLabel: Color,
    val trackLine: Color,
    val buttonContainer: Color,
    val buttonContent: Color
)

fun TrackColorPreset.resolvePalette(colorScheme: ColorScheme): TrackPalette {
    if (this == TrackColorPreset.MONET) {
        return TrackPalette(
            swatch = colorScheme.primary,
            cardBackground = colorScheme.primaryContainer,
            barPrimary = colorScheme.primary,
            barSecondary = colorScheme.primary.copy(alpha = 0.45f),
            title = colorScheme.onPrimaryContainer,
            subtitle = colorScheme.onPrimaryContainer.copy(alpha = 0.70f),
            dateLabel = colorScheme.onPrimaryContainer.copy(alpha = 0.58f),
            trackLine = colorScheme.onPrimaryContainer.copy(alpha = 0.36f),
            buttonContainer = colorScheme.primary,
            buttonContent = colorScheme.onPrimary
        )
    }

    return TrackPalette(
        swatch = Color(swatchHex),
        cardBackground = Color(cardBgHex),
        barPrimary = Color(barPrimaryHex),
        barSecondary = Color(barSecondaryHex),
        title = Color(titleHex),
        subtitle = Color(subtitleHex).copy(alpha = 0.80f),
        dateLabel = Color(0xFF616161),
        trackLine = Color(trackLineHex),
        buttonContainer = Color(buttonBgHex),
        buttonContent = Color(buttonTextHex)
    )
}

data class TrackAnalysis(
    val daysSinceLastResponse: Long?,
    val stablePeriodDays: Long?,
    val upcomingEpochDays: List<Long>
)

object TrackAnalyzer {
    const val MAX_UPCOMING_COUNT = 2
    private const val RECENT_INTERVAL_WINDOW = 5
    private val DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("M/d")

    fun formatShortDate(epochDay: Long): String =
        LocalDate.ofEpochDay(epochDay).format(DATE_FORMATTER)

    fun analyze(
        records: List<TrackRecord>,
        today: LocalDate = LocalDate.now()
    ): TrackAnalysis {
        if (records.isEmpty()) {
            return TrackAnalysis(
                daysSinceLastResponse = null,
                stablePeriodDays = null,
                upcomingEpochDays = emptyList()
            )
        }

        val sortedRecords = records.sortedWith(
            compareBy<TrackRecord> { it.epochDay }.thenBy { it.timestampMillis }
        )
        val lastDate = LocalDate.ofEpochDay(sortedRecords.last().epochDay)
        val daysSinceLast = ChronoUnit.DAYS.between(lastDate, today).coerceAtLeast(0L)

        // Compute intervals from distinct calendar days so multiple taps on the same day
        // do not distort the recurring day-cycle stability.
        val uniqueDays = sortedRecords.map { it.epochDay }.distinct()
        if (uniqueDays.size < 3) {
            return TrackAnalysis(
                daysSinceLastResponse = daysSinceLast,
                stablePeriodDays = null,
                upcomingEpochDays = emptyList()
            )
        }

        val intervals = (0 until uniqueDays.lastIndex).map { idx ->
            uniqueDays[idx + 1] - uniqueDays[idx]
        }.filter { it >= 1L }

        if (intervals.size < 2) {
            return TrackAnalysis(
                daysSinceLastResponse = daysSinceLast,
                stablePeriodDays = null,
                upcomingEpochDays = emptyList()
            )
        }

        val recentIntervals = intervals.takeLast(RECENT_INTERVAL_WINDOW)
        val minInterval = recentIntervals.min()
        val maxInterval = recentIntervals.max()
        val avgInterval = recentIntervals.average()
        val spread = maxInterval - minInterval

        val isStable = avgInterval >= 1.0 && (
            spread <= 1L || (spread <= 2L && spread.toDouble() / avgInterval <= 0.35)
        )

        if (!isStable) {
            return TrackAnalysis(
                daysSinceLastResponse = daysSinceLast,
                stablePeriodDays = null,
                upcomingEpochDays = emptyList()
            )
        }

        val periodDays = avgInterval.roundToLong().coerceAtLeast(1L)
        val upcoming = (1..MAX_UPCOMING_COUNT).map { step ->
            lastDate.plusDays(periodDays * step).toEpochDay()
        }

        return TrackAnalysis(
            daysSinceLastResponse = daysSinceLast,
            stablePeriodDays = periodDays,
            upcomingEpochDays = upcoming
        )
    }
}
