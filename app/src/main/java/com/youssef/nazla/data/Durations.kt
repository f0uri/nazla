package com.youssef.nazla.data

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri

/**
 * The length of a saved file, read from the file itself. A service that reports no length
 * and a player that guesses are both worse than the container's own header.
 */
object Durations {

    private val cache = HashMap<String, Long>()

    fun of(context: Context, uri: String): Long {
        if (uri.isEmpty()) return 0L
        synchronized(cache) { cache[uri] }?.let { return it }
        val value = runCatching {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, Uri.parse(uri))
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull() ?: 0L
            } finally {
                runCatching { retriever.release() }
            }
        }.getOrDefault(0L)
        if (value > 0) synchronized(cache) {
            if (cache.size > 40) cache.clear()
            cache[uri] = value
        }
        return value
    }
}
