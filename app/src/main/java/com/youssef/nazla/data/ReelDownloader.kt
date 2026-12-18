package com.youssef.nazla.data

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Streams the resolved MP4 into Movies/Nazla.
 * Android 10 and up: MediaStore, no storage permission.
 * Android 8 and 9: a plain file in the public Movies folder.
 */
class ReelDownloader(private val context: Context) {

    suspend fun download(
        reel: Reel,
        variant: VideoVariant,
        onProgress: (Long, Long) -> Unit
    ): DownloadItem = withContext(Dispatchers.IO) {
        val name = "nazla-${reel.code}-${System.currentTimeMillis()}.mp4"
        val connection = (URL(variant.url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 20000
            readTimeout = 30000
            setRequestProperty("User-Agent", "Nazla/1.0 (Android)")
        }
        try {
            if (connection.responseCode !in 200..299) {
                ResolveTrace.note(
                    "download " + ResolveTrace.host(variant.url) + " HTTP " + connection.responseCode
                )
                throw IllegalStateException("HTTP ${connection.responseCode}")
            }
            val total = connection.contentLengthLong
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, name)
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    put(
                        MediaStore.Video.Media.RELATIVE_PATH,
                        Environment.DIRECTORY_MOVIES + File.separator + "Nazla"
                    )
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
                val collection = MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                val uri = context.contentResolver.insert(collection, values)
                    ?: throw IllegalStateException("insert failed")
                var written = 0L
                context.contentResolver.openOutputStream(uri)?.use { output ->
                    connection.inputStream.use { input ->
                        val buffer = ByteArray(128 * 1024)
                        var read: Int
                        while (input.read(buffer).also { read = it } > 0) {
                            output.write(buffer, 0, read)
                            written += read
                            onProgress(written, total)
                        }
                    }
                } ?: throw IllegalStateException("no stream")
                values.clear()
                values.put(MediaStore.Video.Media.IS_PENDING, 0)
                context.contentResolver.update(uri, values, null, null)
                DownloadItem(
                    code = reel.code,
                    title = reel.title,
                    author = reel.author,
                    path = "Movies/Nazla/$name",
                    uri = uri.toString(),
                    sizeBytes = written,
                    savedAt = System.currentTimeMillis(),
                    thumbnail = reel.thumbnail,
                    quality = variant.qualityLabel,
                    sourceUrl = reel.pageUrl
                )
            } else {
                @Suppress("DEPRECATION")
                val dir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES),
                    "Nazla"
                )
                if (!dir.exists()) dir.mkdirs()
                val file = File(dir, name)
                var written = 0L
                file.outputStream().use { output ->
                    connection.inputStream.use { input ->
                        val buffer = ByteArray(128 * 1024)
                        var read: Int
                        while (input.read(buffer).also { read = it } > 0) {
                            output.write(buffer, 0, read)
                            written += read
                            onProgress(written, total)
                        }
                    }
                }
                DownloadItem(
                    code = reel.code,
                    title = reel.title,
                    author = reel.author,
                    path = file.absolutePath,
                    uri = Uri.fromFile(file).toString(),
                    sizeBytes = written,
                    savedAt = System.currentTimeMillis(),
                    thumbnail = reel.thumbnail,
                    quality = variant.qualityLabel,
                    sourceUrl = reel.pageUrl
                )
            }
        } finally {
            connection.disconnect()
        }
    }
}
