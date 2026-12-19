package com.youssef.nazla.data

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import java.io.File
import java.io.FileOutputStream

/**
 * A poster taken from the saved file itself.
 *
 * The services' own poster is a signed CDN link, and a link stops loading: the history row then
 * fell back to the gradient. The file is on the phone, so the picture comes from it.
 */
object Thumbs {

    /** About a second in, so a clip that fades up from black does not give a black tile. */
    private const val AT_US = 1_000_000L

    /** The row's tile is 56 dp; 320 px wide is more than it can show and a few KB on disk. */
    private const val MAX_WIDTH = 320

    /** Returns a file:// url for the frame, or null when the file yields none. */
    fun fromVideo(context: Context, videoUri: String, code: String): String? = runCatching {
        if (videoUri.isEmpty() || code.isEmpty()) return null
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, Uri.parse(videoUri))
            val raw: Bitmap = retriever.getFrameAtTime(AT_US, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.getFrameAtTime(0)
                ?: return null
            val frame = if (raw.width > MAX_WIDTH) {
                val height = (raw.height.toLong() * MAX_WIDTH / raw.width).toInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(raw, MAX_WIDTH, height, true)
            } else {
                raw
            }
            val dir = File(context.filesDir, "thumbs").apply { mkdirs() }
            val file = File(dir, code + ".jpg")
            FileOutputStream(file).use { frame.compress(Bitmap.CompressFormat.JPEG, 85, it) }
            Uri.fromFile(file).toString()
        } finally {
            runCatching { retriever.release() }
        }
    }.getOrNull()

    /** One of our own frames, still on disk. A source link, or a frame that was deleted, is not. */
    fun isLocal(thumbnail: String): Boolean {
        if (!thumbnail.startsWith("file://")) return false
        val path = runCatching { Uri.parse(thumbnail).path }.getOrNull() ?: return false
        return File(path).exists()
    }
}
