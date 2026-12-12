package com.youssef.nazla.data

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import java.io.File
import java.io.FileOutputStream

/**
 * A poster for a clip the services do not describe. The first frame of the saved file is
 * the only real image there is, so it is written once and reused by the code's entry.
 */
object Thumbs {

    /** Returns a file:// url for the first frame, or null when the file yields none. */
    fun fromVideo(context: Context, videoUri: String, code: String): String? = runCatching {
        if (videoUri.isEmpty() || code.isEmpty()) return null
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, Uri.parse(videoUri))
            val frame: Bitmap = retriever.getFrameAtTime(0) ?: return null
            val dir = File(context.filesDir, "thumbs").apply { mkdirs() }
            val file = File(dir, code + ".jpg")
            FileOutputStream(file).use { frame.compress(Bitmap.CompressFormat.JPEG, 85, it) }
            Uri.fromFile(file).toString()
        } finally {
            runCatching { retriever.release() }
        }
    }.getOrNull()
}
