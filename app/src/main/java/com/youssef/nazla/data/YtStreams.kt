package com.youssef.nazla.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * Picks the two files YouTube offers when it offers no single one.
 *
 * The phone client used to answer with a progressive mp4 - picture and sound in one file. On
 * many videos now it answers with the two streams apart, and a downloader that only looks at
 * the single-file list finds nothing to save. This chooses the best picture and the best sound
 * that can be put back together into an mp4, and refuses the pairs that cannot be: a sound in a
 * webm/opus track needs a different container, so those videos keep falling through to the
 * routes that still serve one file.
 */
internal object YtStreams {

    data class Pick(val video: String, val height: Int, val audio: String)

    fun adaptive(streaming: JSONObject?): Pick? {
        val list = streaming?.optJSONArray("adaptiveFormats") ?: return null
        val video = bestVideo(list) ?: return null
        val audio = bestAudio(list) ?: return null
        return Pick(video.first, video.second, audio)
    }

    /**
     * The tallest H.264 picture, and only if there is none, the tallest of any other mp4 codec.
     *
     * H.264 first because every phone plays it and nothing has to decode something new just to
     * watch a download; it also stops at 1080p, which keeps a saved file a sensible size.
     */
    private fun bestVideo(list: JSONArray): Pair<String, Int>? {
        pickVideo(list, avcOnly = true)?.let { return it }
        return pickVideo(list, avcOnly = false)
    }

    private fun pickVideo(list: JSONArray, avcOnly: Boolean): Pair<String, Int>? {
        var best: Pair<String, Int>? = null
        for (index in 0 until list.length()) {
            val item = list.optJSONObject(index) ?: continue
            val type = item.optString("mimeType")
            if (!type.startsWith("video/mp4")) continue
            if (avcOnly && !type.contains("avc1")) continue
            val url = item.optString("url")
            if (url.isEmpty()) continue
            val height = item.optInt("height", 0)
            if (height <= 0) continue
            if (best == null || height > best.second) best = url to height
        }
        return best
    }

    /** AAC in an mp4 track: the only sound that merges into mp4 without touching the codec. */
    private fun bestAudio(list: JSONArray): String? {
        var best: String? = null
        var bestBitrate = -1
        for (index in 0 until list.length()) {
            val item = list.optJSONObject(index) ?: continue
            if (!item.optString("mimeType").startsWith("audio/mp4")) continue
            val url = item.optString("url")
            if (url.isEmpty()) continue
            val bitrate = item.optInt("bitrate", 0)
            if (bitrate > bestBitrate) {
                bestBitrate = bitrate
                best = url
            }
        }
        return best
    }
}
