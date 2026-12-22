package com.aila.quicktrack.data

import android.content.Context
import com.aila.quicktrack.model.DEFAULT_TRACK_LIST_ID
import com.aila.quicktrack.model.TrackColorPreset
import com.aila.quicktrack.model.TrackItem
import com.aila.quicktrack.model.TrackList
import com.aila.quicktrack.model.TrackRecord
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

data class TrackWorkspaceData(
    val tracks: List<TrackItem> = emptyList(),
    val customLists: List<TrackList> = emptyList()
)

class TrackStorage(context: Context) {
    private val storageFile = File(context.filesDir, "quick_tracks_v1.json")

    fun loadWorkspace(): TrackWorkspaceData {
        if (!storageFile.exists()) return TrackWorkspaceData()
        return runCatching {
            val raw = storageFile.readText(Charsets.UTF_8).trim()
            if (raw.isEmpty()) return TrackWorkspaceData()
            deserializeWorkspace(raw)
        }.getOrDefault(TrackWorkspaceData())
    }

    fun saveWorkspace(data: TrackWorkspaceData) {
        runCatching {
            val payload = serializeWorkspace(data)
            val tempFile = File(storageFile.parentFile, "${storageFile.name}.tmp")
            tempFile.writeText(payload, Charsets.UTF_8)
            if (!tempFile.renameTo(storageFile)) {
                storageFile.writeText(payload, Charsets.UTF_8)
                tempFile.delete()
            }
        }
    }

    companion object {
        fun serializeWorkspace(data: TrackWorkspaceData): String {
            val root = JSONObject()
            val listsArray = JSONArray()
            data.customLists.forEach { list ->
                listsArray.put(
                    JSONObject().apply {
                        put("id", list.id)
                        put("name", list.name)
                        put("createdAtMillis", list.createdAtMillis)
                    }
                )
            }
            root.put("lists", listsArray)
            root.put("tracks", serializeTracksArray(data.tracks))
            return root.toString()
        }

        fun deserializeWorkspace(raw: String): TrackWorkspaceData {
            val trimmed = raw.trim()
            if (trimmed.startsWith("[")) {
                // Legacy v1 array format — keep full backwards compatibility
                return TrackWorkspaceData(
                    tracks = enforceSinglePin(deserializeTracksArray(JSONArray(trimmed))),
                    customLists = emptyList()
                )
            }

            val root = JSONObject(trimmed)
            val listsArray = root.optJSONArray("lists") ?: JSONArray()
            val customLists = mutableListOf<TrackList>()
            for (i in 0 until listsArray.length()) {
                val obj = listsArray.optJSONObject(i) ?: continue
                val id = obj.optString("id").ifBlank { UUID.randomUUID().toString() }
                if (id == DEFAULT_TRACK_LIST_ID) continue
                val name = obj.optString("name").trim()
                if (name.isEmpty()) continue
                val createdAt = obj.optLong("createdAtMillis", System.currentTimeMillis())
                customLists.add(TrackList(id = id, name = name, createdAtMillis = createdAt))
            }

            val tracksArray = root.optJSONArray("tracks") ?: JSONArray()
            val tracks = enforceSinglePin(deserializeTracksArray(tracksArray))
            return TrackWorkspaceData(tracks = tracks, customLists = customLists)
        }

        private fun serializeTracksArray(tracks: List<TrackItem>): JSONArray {
            val array = JSONArray()
            tracks.forEach { track ->
                val obj = JSONObject().apply {
                    put("id", track.id)
                    put("name", track.name)
                    put("colorKey", track.colorKey)
                    put("createdAtMillis", track.createdAtMillis)
                    put("listId", track.listId)
                    put("isFavorite", track.isFavorite)
                    put("isPinned", track.isPinned)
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
            return array
        }

        private fun deserializeTracksArray(array: JSONArray): List<TrackItem> {
            val result = mutableListOf<TrackItem>()
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val id = obj.optString("id").ifBlank { UUID.randomUUID().toString() }
                val name = obj.optString("name").trim()
                if (name.isEmpty()) continue
                val colorKey = obj.optString("colorKey", TrackColorPreset.MONET.key)
                val createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                val listId = obj.optString("listId").ifBlank { DEFAULT_TRACK_LIST_ID }
                val isFavorite = obj.optBoolean("isFavorite", false)
                val isPinned = obj.optBoolean("isPinned", false)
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
                        ),
                        listId = listId,
                        isFavorite = isFavorite,
                        isPinned = isPinned
                    )
                )
            }
            return result
        }

        private fun enforceSinglePin(tracks: List<TrackItem>): List<TrackItem> {
            var pinnedFound = false
            return tracks.map { item ->
                if (item.isPinned && !pinnedFound) {
                    pinnedFound = true
                    item
                } else if (item.isPinned) {
                    item.copy(isPinned = false)
                } else {
                    item
                }
            }
        }
    }
}
