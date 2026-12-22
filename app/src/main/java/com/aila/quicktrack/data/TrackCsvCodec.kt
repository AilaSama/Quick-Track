package com.aila.quicktrack.data

import com.aila.quicktrack.model.DEFAULT_TRACK_LIST_ID
import com.aila.quicktrack.model.TrackColorPreset
import com.aila.quicktrack.model.TrackItem
import com.aila.quicktrack.model.TrackRecord
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.UUID

object TrackCsvCodec {
    private val EXPORT_FILE_FORMATTER: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")
    private val ISO_DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    private val HEADER = listOf(
        "track_id",
        "track_name",
        "color_key",
        "created_at_millis",
        "record_id",
        "record_date",
        "record_timestamp_millis",
        "list_id",
        "is_favorite",
        "is_pinned"
    )

    fun buildExportFileName(now: LocalDateTime = LocalDateTime.now()): String =
        "export_${now.format(EXPORT_FILE_FORMATTER)}.csv"

    fun toCsv(tracks: List<TrackItem>): String {
        val sb = StringBuilder()
        sb.append(HEADER.joinToString(",")).append("\r\n")

        tracks.forEach { track ->
            if (track.records.isEmpty()) {
                sb.append(
                    rowToCsv(
                        listOf(
                            track.id,
                            track.name,
                            track.colorKey,
                            track.createdAtMillis.toString(),
                            "",
                            "",
                            "",
                            track.listId,
                            track.isFavorite.toString(),
                            track.isPinned.toString()
                        )
                    )
                ).append("\r\n")
            } else {
                track.records.forEach { record ->
                    val dateStr = LocalDate.ofEpochDay(record.epochDay).format(ISO_DATE_FORMATTER)
                    sb.append(
                        rowToCsv(
                            listOf(
                                track.id,
                                track.name,
                                track.colorKey,
                                track.createdAtMillis.toString(),
                                record.id,
                                dateStr,
                                record.timestampMillis.toString(),
                                track.listId,
                                track.isFavorite.toString(),
                                track.isPinned.toString()
                            )
                        )
                    ).append("\r\n")
                }
            }
        }
        return sb.toString()
    }

    fun fromCsv(csvText: String): List<TrackItem> {
        val cleaned = csvText.removePrefix("\uFEFF")
        val rows = parseCsvRows(cleaned).filter { row -> row.any { it.isNotBlank() } }
        if (rows.isEmpty()) {
            throw IllegalArgumentException("CSV 文件为空")
        }

        val headerRow = rows.first().map { it.trim().lowercase() }
        val trackIdIdx = headerRow.indexOf("track_id")
        val trackNameIdx = headerRow.indexOf("track_name")
        val colorKeyIdx = headerRow.indexOf("color_key")
        val createdAtIdx = headerRow.indexOf("created_at_millis")
        val recordIdIdx = headerRow.indexOf("record_id")
        val recordDateIdx = headerRow.indexOf("record_date")
        val recordTsIdx = headerRow.indexOf("record_timestamp_millis")
        val listIdIdx = headerRow.indexOf("list_id")
        val isFavoriteIdx = headerRow.indexOf("is_favorite")
        val isPinnedIdx = headerRow.indexOf("is_pinned")

        if (trackNameIdx < 0) {
            throw IllegalArgumentException("CSV 表头缺少 track_name 列")
        }

        data class MutableTrackBuilder(
            val id: String,
            val name: String,
            val colorKey: String,
            val createdAtMillis: Long,
            val listId: String,
            val isFavorite: Boolean,
            val isPinned: Boolean,
            val records: MutableList<TrackRecord> = mutableListOf()
        )

        val builders = LinkedHashMap<String, MutableTrackBuilder>()
        val nowMillis = System.currentTimeMillis()

        for (rowIdx in 1 until rows.size) {
            val row = rows[rowIdx]
            fun col(index: Int): String =
                if (index in row.indices) row[index].trim() else ""

            val name = col(trackNameIdx)
            if (name.isEmpty()) continue

            val rawTrackId = col(trackIdIdx)
            val groupKey = rawTrackId.ifEmpty { "name:$name" }
            val colorKey = TrackColorPreset.fromKey(col(colorKeyIdx)).key
            val createdAt = col(createdAtIdx).toLongOrNull() ?: nowMillis
            val listId = col(listIdIdx).ifEmpty { DEFAULT_TRACK_LIST_ID }
            val isFavorite = col(isFavoriteIdx).equals("true", ignoreCase = true)
            val isPinned = col(isPinnedIdx).equals("true", ignoreCase = true)

            val builder = builders.getOrPut(groupKey) {
                MutableTrackBuilder(
                    id = rawTrackId.ifEmpty { UUID.randomUUID().toString() },
                    name = name,
                    colorKey = colorKey,
                    createdAtMillis = createdAt,
                    listId = listId,
                    isFavorite = isFavorite,
                    isPinned = isPinned
                )
            }

            val dateStr = col(recordDateIdx)
            if (dateStr.isNotEmpty()) {
                val parsedDate = parseDateFlexible(dateStr)
                    ?: throw IllegalArgumentException("第 ${rowIdx + 1} 行日期格式无效：$dateStr")
                val recordId = col(recordIdIdx).ifEmpty { UUID.randomUUID().toString() }
                val recordTs = col(recordTsIdx).toLongOrNull()
                    ?: parsedDate.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
                builder.records.add(
                    TrackRecord(
                        id = recordId,
                        epochDay = parsedDate.toEpochDay(),
                        timestampMillis = recordTs
                    )
                )
            }
        }

        if (builders.isEmpty()) {
            throw IllegalArgumentException("未在 CSV 中找到有效的轨道数据")
        }

        var pinnedSeen = false
        return builders.values.map { builder ->
            val pinAllowed = builder.isPinned && !pinnedSeen
            if (pinAllowed) pinnedSeen = true
            TrackItem(
                id = builder.id,
                name = builder.name,
                colorKey = builder.colorKey,
                createdAtMillis = builder.createdAtMillis,
                records = deduplicateAndSortRecords(builder.records),
                listId = builder.listId,
                isFavorite = builder.isFavorite,
                isPinned = pinAllowed
            )
        }
    }

    fun mergeTracks(existing: List<TrackItem>, imported: List<TrackItem>): List<TrackItem> {
        val result = existing.toMutableList()
        val indexById = existing.mapIndexed { index, item -> item.id to index }.toMap().toMutableMap()
        val alreadyHasPin = existing.any { it.isPinned }
        var pinAssigned = alreadyHasPin

        imported.forEach { incoming ->
            val existingIdx = indexById[incoming.id]
            if (existingIdx != null) {
                val current = result[existingIdx]
                result[existingIdx] = current.copy(
                    name = incoming.name,
                    colorKey = incoming.colorKey,
                    isFavorite = current.isFavorite || incoming.isFavorite,
                    records = deduplicateAndSortRecords(current.records + incoming.records)
                )
            } else {
                val allowPin = incoming.isPinned && !pinAssigned
                if (allowPin) pinAssigned = true
                indexById[incoming.id] = result.size
                result.add(
                    incoming.copy(
                        isPinned = allowPin,
                        records = deduplicateAndSortRecords(incoming.records)
                    )
                )
            }
        }
        return result
    }

    private fun deduplicateAndSortRecords(records: List<TrackRecord>): List<TrackRecord> {
        val seenIds = HashSet<String>()
        val seenDayTs = HashSet<Pair<Long, Long>>()
        return records
            .sortedWith(compareBy<TrackRecord> { it.epochDay }.thenBy { it.timestampMillis })
            .filter { rec ->
                val idAdded = seenIds.add(rec.id)
                val keyAdded = seenDayTs.add(rec.epochDay to rec.timestampMillis)
                idAdded && keyAdded
            }
    }

    private fun parseDateFlexible(raw: String): LocalDate? {
        val normalized = raw.trim().replace('/', '-').replace('.', '-')
        runCatching { return LocalDate.parse(normalized, ISO_DATE_FORMATTER) }
        val parts = normalized.split("-")
        if (parts.size == 3) {
            val y = parts[0].toIntOrNull()
            val m = parts[1].toIntOrNull()
            val d = parts[2].toIntOrNull()
            if (y != null && m != null && d != null) {
                return runCatching { LocalDate.of(y, m, d) }.getOrNull()
            }
        }
        return null
    }

    private fun rowToCsv(fields: List<String>): String =
        fields.joinToString(",") { escapeCsvField(it) }

    private fun escapeCsvField(value: String): String {
        val needsQuotes = value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        if (!needsQuotes) return value
        return "\"" + value.replace("\"", "\"\"") + "\""
    }

    private fun parseCsvRows(text: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        var currentRow = mutableListOf<String>()
        val currentField = StringBuilder()
        var inQuotes = false
        var i = 0

        while (i < text.length) {
            val ch = text[i]
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < text.length && text[i + 1] == '"') {
                        currentField.append('"')
                        i += 2
                        continue
                    } else {
                        inQuotes = false
                    }
                } else {
                    currentField.append(ch)
                }
            } else {
                when (ch) {
                    '"' -> inQuotes = true
                    ',' -> {
                        currentRow.add(currentField.toString())
                        currentField.setLength(0)
                    }
                    '\r' -> {
                        if (i + 1 < text.length && text[i + 1] == '\n') {
                            i++
                        }
                        currentRow.add(currentField.toString())
                        currentField.setLength(0)
                        rows.add(currentRow)
                        currentRow = mutableListOf()
                    }
                    '\n' -> {
                        currentRow.add(currentField.toString())
                        currentField.setLength(0)
                        rows.add(currentRow)
                        currentRow = mutableListOf()
                    }
                    else -> currentField.append(ch)
                }
            }
            i++
        }

        if (currentField.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(currentField.toString())
            rows.add(currentRow)
        }
        return rows
    }
}
