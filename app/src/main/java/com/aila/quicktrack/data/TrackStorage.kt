package com.aila.quicktrack.data

import android.content.Context
import com.aila.quicktrack.model.TrackColorPreset
import com.aila.quicktrack.model.TrackItem
import com.aila.quicktrack.model.TrackRecord
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

class TrackStorage(context: Context) {
    private val storageFile = File(context.filesDir, "quick_tracks_v1.json")

    fun loadTracks(): List<TrackItem> {
        if (!storageFile.exists()) return emptyList()
        return runCatching {
            val raw = storageFile.readText(Charsets.UTF_8)
            if (raw.isBlank()) return emptyList()
            deserializeTracks(raw)
        }.getOrDefault(emptyList())
    }

    fun saveTracks(tracks: List<TrackItem>) {
        runCatching {
            val payload = serializeTracks(tracks)
            val tempFile = File(storageFile.parentFile, "${storageFile.name}.tmp")
            tempFile.writeText(payload, Charsets.UTF_8)
            if (!tempFile.renameTo(storageFile)) {
                storageFile.writeText(payload, Charsets.UTF_8)
                tempFile.delete()
            }
        }
    }

    companion object {
        fun serializeTracks(tracks: List<TrackItem>): String {
            val array = JSONArray()
            tracks.forEach { track ->
                val obj = JSONObject().apply {
                    put("id", track.id)
                    put("name", track.name)
                    put("colorKey", track.colorKey)
                    put("createdAtMillis", track.createdAtMillis)
                    val recordsArray = JSONArray()
                    track.records.forEach { record ->
                        recordsArray.put(
                            JSONObject().apply {
                                put("id", record.id)
                                put("epochDay", record.epochDay)
                                put("timestampMillis", record.timestampMillis)
                            }
                        )
                    }
                    put("records", recordsArray)
                }
                array.put(obj)
            }
            return array.toString()
        }

        fun deserializeTracks(raw: String): List<TrackItem> {
            val array = JSONArray(raw)
            val result = mutableListOf<TrackItem>()
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val id = obj.optString("id").ifBlank { UUID.randomUUID().toString() }
                val name = obj.optString("name").trim()
                if (name.isEmpty()) continue
                val colorKey = obj.optString("colorKey", TrackColorPreset.MONET.key)
                val createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                val recordsArray = obj.optJSONArray("records") ?: JSONArray()
                val records = mutableListOf<TrackRecord>()
                for (j in 0 until recordsArray.length()) {
                    val recObj = recordsArray.optJSONObject(j) ?: continue
                    val recId = recObj.optString("id").ifBlank { UUID.randomUUID().toString() }
                    val epochDay = recObj.optLong("epochDay", Long.MIN_VALUE)
                    if (epochDay == Long.MIN_VALUE) continue
                    val timestampMillis = recObj.optLong("timestampMillis", 0L)
                    records.add(
                        TrackRecord(
                            id = recId,
                            epochDay = epochDay,
                            timestampMillis = timestampMillis
                        )
                    )
                }
                result.add(
                    TrackItem(
                        id = id,
                        name = name,
                        colorKey = TrackColorPreset.fromKey(colorKey).key,
                        createdAtMillis = createdAtMillis,
                        records = records.sortedWith(
                            compareBy<TrackRecord> { it.epochDay }.thenBy { it.timestampMillis }
                        )
                    )
                )
            }
            return result
        }
    }
}
