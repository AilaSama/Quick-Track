package com.aila.quicktrack.data

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.aila.quicktrack.model.TrackItem
import java.io.File
import java.io.IOException
import java.time.LocalDateTime

object TrackCsvFileManager {
    private const val EXPORT_FOLDER_NAME = "Quick_Track"

    fun exportToDownloads(
        context: Context,
        tracks: List<TrackItem>,
        now: LocalDateTime = LocalDateTime.now()
    ): Result<String> = runCatching {
        val fileName = TrackCsvCodec.buildExportFileName(now)
        val csvBytes = TrackCsvCodec.toCsv(tracks).toByteArray(Charsets.UTF_8)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, "text/csv")
                put(
                    MediaStore.MediaColumns.RELATIVE_PATH,
                    "${Environment.DIRECTORY_DOWNLOADS}/$EXPORT_FOLDER_NAME"
                )
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IOException("无法在 Downloads/$EXPORT_FOLDER_NAME 创建文件")

            try {
                resolver.openOutputStream(uri)?.use { out ->
                    out.write(csvBytes)
                    out.flush()
                } ?: throw IOException("无法打开导出文件输出流")

                val publishValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.IS_PENDING, 0)
                }
                resolver.update(uri, publishValues, null, null)
            } catch (e: Throwable) {
                resolver.delete(uri, null, null)
                throw e
            }
        } else {
            @Suppress("DEPRECATION")
            val downloadsDir = Environment.getExternalStoragePublicDirectory(
                Environment.DIRECTORY_DOWNLOADS
            )
            val targetDir = File(downloadsDir, EXPORT_FOLDER_NAME)
            if (!targetDir.exists() && !targetDir.mkdirs()) {
                throw IOException("无法创建目录 ${targetDir.absolutePath}")
            }
            val targetFile = File(targetDir, fileName)
            targetFile.writeBytes(csvBytes)
        }

        fileName
    }

    fun importFromUri(
        context: Context,
        uri: Uri
    ): Result<List<TrackItem>> = runCatching {
        val rawText = context.contentResolver.openInputStream(uri)?.use { input ->
            input.bufferedReader(Charsets.UTF_8).readText()
        } ?: throw IOException("无法读取所选文件")

        TrackCsvCodec.fromCsv(rawText)
    }
}
