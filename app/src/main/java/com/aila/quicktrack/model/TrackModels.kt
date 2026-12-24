package com.aila.quicktrack.model

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.aila.quicktrack.data.AppLanguage
import com.aila.quicktrack.data.MinTimeUnit
import com.aila.quicktrack.data.TimeFormatMode
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import java.util.UUID
import kotlin.math.ln
import kotlin.math.roundToLong

const val DEFAULT_TRACK_LIST_ID = "default"

data class TrackList(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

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
    val records: List<TrackRecord> = emptyList(),
    val listId: String = DEFAULT_TRACK_LIST_ID,
    val isFavorite: Boolean = false,
    val isPinned: Boolean = false
)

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

private fun lightCardPalette(
    swatch: Long,
    cardBg: Long,
    barPrimary: Long,
    barSecondary: Long,
    title: Long,
    subtitle: Long,
    trackLine: Long,
    buttonBg: Long,
    buttonText: Long = 0xFFFFFFFF
): TrackPalette = TrackPalette(
    swatch = Color(swatch),
    cardBackground = Color(cardBg),
    barPrimary = Color(barPrimary),
    // Opaque solid lighter tint prevents color bleed where the bar intersects the horizontal line
    barSecondary = Color(barSecondary),
    title = Color(title),
    subtitle = Color(subtitle).copy(alpha = 0.80f),
    dateLabel = Color(0xFF616161),
    trackLine = Color(trackLine),
    buttonContainer = Color(buttonBg),
    buttonContent = Color(buttonText)
)

private fun darkCardPalette(
    swatch: Long,
    cardBg: Long,
    barPrimary: Long,
    title: Long,
    buttonBg: Long,
    buttonText: Long
): TrackPalette {
    val bgColor = Color(cardBg)
    val primaryBarColor = Color(barPrimary)
    // Pre-blend as an opaque solid color against cardBg so crossing trackLine never shows alpha seam
    val solidSecondaryBar = lerp(bgColor, primaryBarColor, 0.45f)
    return TrackPalette(
        swatch = Color(swatch),
        cardBackground = bgColor,
        barPrimary = primaryBarColor,
        barSecondary = solidSecondaryBar,
        title = Color(title),
        subtitle = Color(title).copy(alpha = 0.68f),
        dateLabel = Color(title).copy(alpha = 0.62f),
        trackLine = Color(title).copy(alpha = 0.24f),
        buttonContainer = Color(buttonBg),
        buttonContent = Color(buttonText)
    )
}

enum class TrackColorPreset(
    val key: String,
    private val lightPalette: TrackPalette,
    private val darkPalette: TrackPalette
) {
    MONET(
        key = "MONET",
        lightPalette = lightCardPalette(
            swatch = 0xFF6750A4,
            cardBg = 0xFFEADDFF,
            barPrimary = 0xFF6750A4,
            barSecondary = 0xFF9A82DB,
            title = 0xFF21005D,
            subtitle = 0xFF4F378B,
            trackLine = 0xFF79747E,
            buttonBg = 0xFF6750A4
        ),
        darkPalette = darkCardPalette(
            swatch = 0xFFD0BCFF,
            cardBg = 0xFF2C2342,
            barPrimary = 0xFFD0BCFF,
            title = 0xFFEADDFF,
            buttonBg = 0xFFD0BCFF,
            buttonText = 0xFF381E72
        )
    ),
    AMBER(
        key = "AMBER",
        lightPalette = lightCardPalette(
            swatch = 0xFFFFB300,
            cardBg = 0xFFFFE599,
            barPrimary = 0xFFFFA000,
            barSecondary = 0xFFFFCA28,
            title = 0xFF3E2723,
            subtitle = 0xFF6D4C41,
            trackLine = 0xFF787066,
            buttonBg = 0xFFBF6900
        ),
        darkPalette = darkCardPalette(
            swatch = 0xFFFFCA28,
            cardBg = 0xFF332914,
            barPrimary = 0xFFFFCA28,
            title = 0xFFFCE8B2,
            buttonBg = 0xFFE5B23A,
            buttonText = 0xFF2B1F00
        )
    ),
    PEACH(
        key = "PEACH",
        lightPalette = lightCardPalette(
            swatch = 0xFFFB8C00,
            cardBg = 0xFFFFE0B2,
            barPrimary = 0xFFEF6C00,
            barSecondary = 0xFFFFB74D,
            title = 0xFF4A2500,
            subtitle = 0xFF7A491E,
            trackLine = 0xFF7C7066,
            buttonBg = 0xFFD85A00
        ),
        darkPalette = darkCardPalette(
            swatch = 0xFFFFB74D,
            cardBg = 0xFF362315,
            barPrimary = 0xFFFFB057,
            title = 0xFFFFE0C2,
            buttonBg = 0xFFE89B4F,
            buttonText = 0xFF301800
        )
    ),
    CORAL(
        key = "CORAL",
        lightPalette = lightCardPalette(
            swatch = 0xFFEF5350,
            cardBg = 0xFFFFCDD2,
            barPrimary = 0xFFE53935,
            barSecondary = 0xFFEF9A9A,
            title = 0xFF4A1515,
            subtitle = 0xFF7B3B3B,
            trackLine = 0xFF787070,
            buttonBg = 0xFFC62828
        ),
        darkPalette = darkCardPalette(
            swatch = 0xFFFF8A80,
            cardBg = 0xFF381C1E,
            barPrimary = 0xFFFF8A80,
            title = 0xFFFFDAD6,
            buttonBg = 0xFFE57373,
            buttonText = 0xFF3B090C
        )
    ),
    ROSE(
        key = "ROSE",
        lightPalette = lightCardPalette(
            swatch = 0xFFEC407A,
            cardBg = 0xFFF8BBD0,
            barPrimary = 0xFFD81B60,
            barSecondary = 0xFFF48FB1,
            title = 0xFF4A0E24,
            subtitle = 0xFF7B3850,
            trackLine = 0xFF7A6E73,
            buttonBg = 0xFFC2185B
        ),
        darkPalette = darkCardPalette(
            swatch = 0xFFF48FB1,
            cardBg = 0xFF361A27,
            barPrimary = 0xFFF48FB1,
            title = 0xFFFFD8E6,
            buttonBg = 0xFFDF7A9E,
            buttonText = 0xFF3A081E
        )
    ),
    MINT(
        key = "MINT",
        lightPalette = lightCardPalette(
            swatch = 0xFF43A047,
            cardBg = 0xFFC8E6C9,
            barPrimary = 0xFF2E7D32,
            barSecondary = 0xFF81C784,
            title = 0xFF1B3A1D,
            subtitle = 0xFF456447,
            trackLine = 0xFF707870,
            buttonBg = 0xFF2E7D32
        ),
        darkPalette = darkCardPalette(
            swatch = 0xFF81C784,
            cardBg = 0xFF19301D,
            barPrimary = 0xFF81C784,
            title = 0xFFD2F0D4,
            buttonBg = 0xFF6FB573,
            buttonText = 0xFF0A290E
        )
    ),
    SAGE(
        key = "SAGE",
        lightPalette = lightCardPalette(
            swatch = 0xFF7CB342,
            cardBg = 0xFFDCEDC8,
            barPrimary = 0xFF558B2F,
            barSecondary = 0xFFAED581,
            title = 0xFF263814,
            subtitle = 0xFF52663D,
            trackLine = 0xFF727A6B,
            buttonBg = 0xFF558B2F
        ),
        darkPalette = darkCardPalette(
            swatch = 0xFFAED581,
            cardBg = 0xFF222E17,
            barPrimary = 0xFFAED581,
            title = 0xFFE1F2CC,
            buttonBg = 0xFF9AC06E,
            buttonText = 0xFF1A2909
        )
    ),
    TEAL(
        key = "TEAL",
        lightPalette = lightCardPalette(
            swatch = 0xFF00897B,
            cardBg = 0xFFB2DFDB,
            barPrimary = 0xFF00695C,
            barSecondary = 0xFF4DB6AC,
            title = 0xFF0A332E,
            subtitle = 0xFF38605B,
            trackLine = 0xFF6E7A78,
            buttonBg = 0xFF00695C
        ),
        darkPalette = darkCardPalette(
            swatch = 0xFF4DB6AC,
            cardBg = 0xFF132E2B,
            barPrimary = 0xFF4DB6AC,
            title = 0xFFC5ECE8,
            buttonBg = 0xFF45A89F,
            buttonText = 0xFF042623
        )
    ),
    CYAN(
        key = "CYAN",
        lightPalette = lightCardPalette(
            swatch = 0xFF00ACC1,
            cardBg = 0xFFB2EBF2,
            barPrimary = 0xFF00838F,
            barSecondary = 0xFF4DD0E1,
            title = 0xFF093238,
            subtitle = 0xFF365E64,
            trackLine = 0xFF6C7A7C,
            buttonBg = 0xFF00838F
        ),
        darkPalette = darkCardPalette(
            swatch = 0xFF4DD0E1,
            cardBg = 0xFF132C33,
            barPrimary = 0xFF4DD0E1,
            title = 0xFFC6EFF5,
            buttonBg = 0xFF46BCD0,
            buttonText = 0xFF042429
        )
    ),
    SKY(
        key = "SKY",
        lightPalette = lightCardPalette(
            swatch = 0xFF1E88E5,
            cardBg = 0xFFBBDEFB,
            barPrimary = 0xFF1565C0,
            barSecondary = 0xFF64B5F6,
            title = 0xFF0D2B4E,
            subtitle = 0xFF3B5A7A,
            trackLine = 0xFF6D7680,
            buttonBg = 0xFF1565C0
        ),
        darkPalette = darkCardPalette(
            swatch = 0xFF64B5F6,
            cardBg = 0xFF16283D,
            barPrimary = 0xFF64B5F6,
            title = 0xFFCFE6FC,
            buttonBg = 0xFF5CA6E6,
            buttonText = 0xFF061E36
        )
    ),
    INDIGO(
        key = "INDIGO",
        lightPalette = lightCardPalette(
            swatch = 0xFF5C6BC0,
            cardBg = 0xFFC5CAE9,
            barPrimary = 0xFF3949AB,
            barSecondary = 0xFF7986CB,
            title = 0xFF181F4A,
            subtitle = 0xFF434B78,
            trackLine = 0xFF6F7382,
            buttonBg = 0xFF3949AB
        ),
        darkPalette = darkCardPalette(
            swatch = 0xFF9FA8DA,
            cardBg = 0xFF1E223B,
            barPrimary = 0xFF9FA8DA,
            title = 0xFFDCE0F7,
            buttonBg = 0xFF8C97CE,
            buttonText = 0xFF111638
        )
    ),
    LAVENDER(
        key = "LAVENDER",
        lightPalette = lightCardPalette(
            swatch = 0xFF8E24AA,
            cardBg = 0xFFE1BEE7,
            barPrimary = 0xFF7B1FA2,
            barSecondary = 0xFFBA68C8,
            title = 0xFF380C4A,
            subtitle = 0xFF643B73,
            trackLine = 0xFF78707C,
            buttonBg = 0xFF6A1B9A
        ),
        darkPalette = darkCardPalette(
            swatch = 0xFFCE93D8,
            cardBg = 0xFF2E1C36,
            barPrimary = 0xFFCE93D8,
            title = 0xFFF0D9F5,
            buttonBg = 0xFFBA7EC4,
            buttonText = 0xFF2B0A33
        )
    ),
    SLATE(
        key = "SLATE",
        lightPalette = lightCardPalette(
            swatch = 0xFF607D8B,
            cardBg = 0xFFCFD8DC,
            barPrimary = 0xFF455A64,
            barSecondary = 0xFF90A4AE,
            title = 0xFF1E2A30,
            subtitle = 0xFF4B5B63,
            trackLine = 0xFF727C80,
            buttonBg = 0xFF455A64
        ),
        darkPalette = darkCardPalette(
            swatch = 0xFF90A4AE,
            cardBg = 0xFF222A2F,
            barPrimary = 0xFF90A4AE,
            title = 0xFFDCE4E8,
            buttonBg = 0xFF8498A3,
            buttonText = 0xFF131D22
        )
    );

    fun resolvePalette(colorScheme: ColorScheme, darkTheme: Boolean): TrackPalette {
        if (this == MONET) {
            val solidSecondary = lerp(
                colorScheme.primaryContainer,
                colorScheme.primary,
                if (darkTheme) 0.44f else 0.48f
            )
            return TrackPalette(
                swatch = colorScheme.primary,
                cardBackground = colorScheme.primaryContainer,
                barPrimary = colorScheme.primary,
                barSecondary = solidSecondary,
                title = colorScheme.onPrimaryContainer,
                subtitle = colorScheme.onPrimaryContainer.copy(alpha = 0.70f),
                dateLabel = colorScheme.onPrimaryContainer.copy(alpha = 0.60f),
                trackLine = colorScheme.onPrimaryContainer.copy(alpha = if (darkTheme) 0.26f else 0.36f),
                buttonContainer = colorScheme.primary,
                buttonContent = colorScheme.onPrimary
            )
        }
        return if (darkTheme) darkPalette else lightPalette
    }

    companion object {
        fun fromKey(key: String): TrackColorPreset =
            entries.firstOrNull { it.key == key } ?: MONET
    }
}

data class TrackAnalysis(
    val daysSinceLastResponse: Long?,
    val stablePeriodDays: Long?,
    val upcomingEpochDays: List<Long>
)

data class TimelinePositions(
    val historyPositions: List<Float>,
    val futurePositions: List<Float>
)

data class TimelineBarBucket(
    val bucketIndex: Long,
    val records: List<TrackRecord>,
    val representativeEpochDay: Long,
    val representativeTimestampMillis: Long
) {
    val count: Int get() = records.size
    val key: String get() = "bucket-$bucketIndex"
}

data class TimelineBucketLayout(
    val buckets: List<TimelineBarBucket>,
    val historyPositions: List<Float>,
    val futurePositions: List<Float>
)

object TimelineTimeFormatter {
    private val MONTH_DAY_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("M/d")
    private val YEAR_MONTH_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy/M")
    private val YEAR_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy")

    fun recordZonedDateTime(
        record: TrackRecord,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): ZonedDateTime = if (record.timestampMillis > 0L) {
        Instant.ofEpochMilli(record.timestampMillis).atZone(zoneId)
    } else {
        LocalDate.ofEpochDay(record.epochDay).atStartOfDay(zoneId)
    }

    fun effectiveTimestampMillis(
        record: TrackRecord,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long = if (record.timestampMillis > 0L) {
        record.timestampMillis
    } else {
        LocalDate.ofEpochDay(record.epochDay).atStartOfDay(zoneId).toInstant().toEpochMilli()
    }

    fun bucketIndexForRecord(
        record: TrackRecord,
        unit: MinTimeUnit,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long = when (unit) {
        MinTimeUnit.YEAR -> LocalDate.ofEpochDay(record.epochDay).year.toLong()
        MinTimeUnit.MONTH -> {
            val d = LocalDate.ofEpochDay(record.epochDay)
            d.year.toLong() * 12L + (d.monthValue - 1).toLong()
        }
        MinTimeUnit.DAY -> record.epochDay
        MinTimeUnit.HOUR -> Math.floorDiv(
            recordZonedDateTime(record, zoneId).toLocalDateTime().toEpochSecond(ZoneOffset.UTC),
            3600L
        )
        MinTimeUnit.MINUTE -> Math.floorDiv(
            recordZonedDateTime(record, zoneId).toLocalDateTime().toEpochSecond(ZoneOffset.UTC),
            60L
        )
        MinTimeUnit.SECOND ->
            recordZonedDateTime(record, zoneId).toLocalDateTime().toEpochSecond(ZoneOffset.UTC)
    }

    fun bucketIndexForUpcomingDay(
        epochDay: Long,
        anchorRecord: TrackRecord,
        unit: MinTimeUnit,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long = when (unit) {
        MinTimeUnit.YEAR -> LocalDate.ofEpochDay(epochDay).year.toLong()
        MinTimeUnit.MONTH -> {
            val d = LocalDate.ofEpochDay(epochDay)
            d.year.toLong() * 12L + (d.monthValue - 1).toLong()
        }
        MinTimeUnit.DAY -> epochDay
        MinTimeUnit.HOUR -> {
            val anchorTime = recordZonedDateTime(anchorRecord, zoneId).toLocalTime()
            Math.floorDiv(
                LocalDate.ofEpochDay(epochDay)
                    .atTime(anchorTime.hour, 0, 0)
                    .toEpochSecond(ZoneOffset.UTC),
                3600L
            )
        }
        MinTimeUnit.MINUTE -> {
            val anchorTime = recordZonedDateTime(anchorRecord, zoneId).toLocalTime()
            Math.floorDiv(
                LocalDate.ofEpochDay(epochDay)
                    .atTime(anchorTime.hour, anchorTime.minute, 0)
                    .toEpochSecond(ZoneOffset.UTC),
                60L
            )
        }
        MinTimeUnit.SECOND -> {
            val anchorTime = recordZonedDateTime(anchorRecord, zoneId).toLocalTime()
            LocalDate.ofEpochDay(epochDay)
                .atTime(anchorTime.hour, anchorTime.minute, anchorTime.second)
                .toEpochSecond(ZoneOffset.UTC)
        }
    }

    fun elapsedUnitsSinceLastResponse(
        records: List<TrackRecord>,
        unit: MinTimeUnit,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long? {
        if (records.isEmpty()) return null
        val latest = records.maxWith(
            compareBy<TrackRecord> { it.epochDay }.thenBy { it.timestampMillis }
        )
        val nowZdt = Instant.ofEpochMilli(nowMillis).atZone(zoneId)
        val nowDate = nowZdt.toLocalDate()
        val lastDate = LocalDate.ofEpochDay(latest.epochDay)

        return when (unit) {
            MinTimeUnit.YEAR -> (nowDate.year - lastDate.year).toLong().coerceAtLeast(0L)
            MinTimeUnit.MONTH -> (
                (nowDate.year.toLong() * 12L + nowDate.monthValue) -
                    (lastDate.year.toLong() * 12L + lastDate.monthValue)
                ).coerceAtLeast(0L)
            MinTimeUnit.DAY -> ChronoUnit.DAYS.between(lastDate, nowDate).coerceAtLeast(0L)
            MinTimeUnit.HOUR -> {
                val lastMillis = effectiveTimestampMillis(latest, zoneId)
                ((nowMillis - lastMillis) / 3_600_000L).coerceAtLeast(0L)
            }
            MinTimeUnit.MINUTE -> {
                val lastMillis = effectiveTimestampMillis(latest, zoneId)
                ((nowMillis - lastMillis) / 60_000L).coerceAtLeast(0L)
            }
            MinTimeUnit.SECOND -> {
                val lastMillis = effectiveTimestampMillis(latest, zoneId)
                ((nowMillis - lastMillis) / 1_000L).coerceAtLeast(0L)
            }
        }
    }

    fun formatTopLabel(epochDay: Long, unit: MinTimeUnit): String {
        val date = LocalDate.ofEpochDay(epochDay)
        return when (unit) {
            MinTimeUnit.YEAR -> date.format(YEAR_FORMATTER)
            MinTimeUnit.MONTH -> date.format(YEAR_MONTH_FORMATTER)
            MinTimeUnit.DAY,
            MinTimeUnit.HOUR,
            MinTimeUnit.MINUTE,
            MinTimeUnit.SECOND -> date.format(MONTH_DAY_FORMATTER)
        }
    }

    fun formatBottomLabel(
        timestampMillis: Long,
        unit: MinTimeUnit,
        timeFormatMode: TimeFormatMode,
        language: AppLanguage,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String? {
        if (!unit.showsTimeBelowBar || timestampMillis <= 0L) return null
        val time = Instant.ofEpochMilli(timestampMillis).atZone(zoneId).toLocalTime()
        val hour24 = time.hour
        val minute = time.minute
        val second = time.second

        return when (timeFormatMode) {
            TimeFormatMode.HOUR_24 -> when (unit) {
                MinTimeUnit.HOUR -> if (language == AppLanguage.ZH) {
                    "${hour24}时"
                } else {
                    String.format(Locale.US, "%02d:00", hour24)
                }
                MinTimeUnit.MINUTE -> String.format(Locale.US, "%02d:%02d", hour24, minute)
                MinTimeUnit.SECOND -> String.format(
                    Locale.US,
                    "%02d:%02d:%02d",
                    hour24,
                    minute,
                    second
                )
                else -> null
            }

            TimeFormatMode.HOUR_12 -> {
                val isPm = hour24 >= 12
                val hour12 = when {
                    hour24 == 0 -> 12
                    hour24 > 12 -> hour24 - 12
                    else -> hour24
                }
                if (language == AppLanguage.ZH) {
                    val period = if (isPm) "下午" else "上午"
                    when (unit) {
                        MinTimeUnit.HOUR -> "$period${hour12}时"
                        MinTimeUnit.MINUTE -> String.format(
                            Locale.US,
                            "%s%d:%02d",
                            period,
                            hour12,
                            minute
                        )
                        MinTimeUnit.SECOND -> String.format(
                            Locale.US,
                            "%s%d:%02d:%02d",
                            period,
                            hour12,
                            minute,
                            second
                        )
                        else -> null
                    }
                } else {
                    val period = if (isPm) "PM" else "AM"
                    when (unit) {
                        MinTimeUnit.HOUR -> "$hour12 $period"
                        MinTimeUnit.MINUTE -> String.format(
                            Locale.US,
                            "%d:%02d %s",
                            hour12,
                            minute,
                            period
                        )
                        MinTimeUnit.SECOND -> String.format(
                            Locale.US,
                            "%d:%02d:%02d %s",
                            hour12,
                            minute,
                            second,
                            period
                        )
                        else -> null
                    }
                }
            }
        }
    }
}

object TimelineLayoutCalculator {
    private const val MIN_GAP_UNITS = 0.55f
    private const val LINEAR_CAP_UNITS = 3.0f
    private const val MAX_GAP_UNITS = 4.2f

    fun bucketRecords(
        records: List<TrackRecord>,
        unit: MinTimeUnit,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<TimelineBarBucket> {
        if (records.isEmpty()) return emptyList()

        val sorted = records.sortedWith(
            compareBy<TrackRecord> { TimelineTimeFormatter.bucketIndexForRecord(it, unit, zoneId) }
                .thenBy { it.epochDay }
                .thenBy { it.timestampMillis }
        )

        val buckets = mutableListOf<TimelineBarBucket>()
        var currentIndex = Long.MIN_VALUE
        val currentGroup = mutableListOf<TrackRecord>()

        fun flush() {
            if (currentGroup.isEmpty()) return
            val representative = currentGroup.last()
            buckets.add(
                TimelineBarBucket(
                    bucketIndex = currentIndex,
                    records = currentGroup.toList(),
                    representativeEpochDay = representative.epochDay,
                    representativeTimestampMillis = representative.timestampMillis
                )
            )
            currentGroup.clear()
        }

        for (rec in sorted) {
            val idx = TimelineTimeFormatter.bucketIndexForRecord(rec, unit, zoneId)
            if (currentGroup.isNotEmpty() && idx != currentIndex) {
                flush()
            }
            currentIndex = idx
            currentGroup.add(rec)
        }
        flush()
        return buckets
    }

    fun computeBucketLayout(
        records: List<TrackRecord>,
        upcomingEpochDays: List<Long>,
        unit: MinTimeUnit = MinTimeUnit.DAY,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): TimelineBucketLayout {
        val buckets = bucketRecords(records, unit, zoneId)
        if (buckets.isEmpty()) {
            return TimelineBucketLayout(emptyList(), emptyList(), emptyList())
        }

        // Quantize every interval strictly by the selected minimum unit so sub-unit
        // differences (e.g. morning vs afternoon in DAY mode) never distort spacing.
        val historyDeltas = (1 until buckets.size).map { idx ->
            (buckets[idx].bucketIndex - buckets[idx - 1].bucketIndex)
                .coerceAtLeast(1L)
                .toDouble()
        }

        val lastBucket = buckets.last()
        val anchorRecord = lastBucket.records.last()
        val futureBucketIndices = upcomingEpochDays.map { epochDay ->
            TimelineTimeFormatter.bucketIndexForUpcomingDay(
                epochDay = epochDay,
                anchorRecord = anchorRecord,
                unit = unit,
                zoneId = zoneId
            )
        }
        val futureDeltas = futureBucketIndices.mapIndexed { idx, futureBucket ->
            val prevBucket = if (idx == 0) lastBucket.bucketIndex else futureBucketIndices[idx - 1]
            (futureBucket - prevBucket).coerceAtLeast(1L).toDouble()
        }

        val allPositive = (historyDeltas + futureDeltas).filter { it > 0.0 }.sorted()
        val referenceDelta = when {
            allPositive.isEmpty() -> 1.0
            else -> allPositive[(allPositive.size - 1) / 2]
        }.coerceAtLeast(1.0)

        fun toGapUnits(delta: Double): Float {
            if (delta <= 0.0) return MIN_GAP_UNITS
            val ratio = (delta / referenceDelta).toFloat()
            val compressed = if (ratio <= LINEAR_CAP_UNITS) {
                ratio
            } else {
                LINEAR_CAP_UNITS + ln(1f + (ratio - LINEAR_CAP_UNITS)) * 0.5f
            }
            return compressed.coerceIn(MIN_GAP_UNITS, MAX_GAP_UNITS)
        }

        val historyPositions = FloatArray(buckets.size)
        val latestIdx = buckets.lastIndex
        historyPositions[latestIdx] = 0f
        for (i in latestIdx - 1 downTo 0) {
            historyPositions[i] = historyPositions[i + 1] - toGapUnits(historyDeltas[i])
        }

        val futurePositions = mutableListOf<Float>()
        var cursor = 0f
        futureDeltas.forEach { delta ->
            cursor += toGapUnits(delta)
            futurePositions.add(cursor)
        }

        return TimelineBucketLayout(
            buckets = buckets,
            historyPositions = historyPositions.toList(),
            futurePositions = futurePositions
        )
    }

    fun computePositions(
        records: List<TrackRecord>,
        upcomingEpochDays: List<Long>,
        unit: MinTimeUnit = MinTimeUnit.DAY,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): TimelinePositions {
        val layout = computeBucketLayout(records, upcomingEpochDays, unit, zoneId)
        return TimelinePositions(
            historyPositions = layout.historyPositions,
            futurePositions = layout.futurePositions
        )
    }
}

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
