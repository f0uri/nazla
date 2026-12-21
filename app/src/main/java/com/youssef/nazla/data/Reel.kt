package com.youssef.nazla.data

/** One resolved reel: the media links Instagram embedded for logged-out viewers. */
data class Reel(
    val code: String,
    val pageUrl: String,
    val title: String,
    val author: String,
    val thumbnail: String,
    val videos: List<VideoVariant>
) {
    val best: VideoVariant? get() = videos.minByOrNull { it.type }
}

data class VideoVariant(
    val type: Int,
    val url: String,
    val height: Int,
    /**
     * The sound, when the service sends the picture and the sound as two files. Null for every
     * file that already carries its own sound, which is every other platform and most YouTube
     * answers.
     */
    val audioUrl: String? = null,
    /**
     * The client that was asked for this link. YouTube's media servers hand the file to the
     * client that asked for it, so the player and the downloader have to introduce themselves
     * the same way or the link is refused.
     */
    val userAgent: String? = null,
    /**
     * True when the file should be fetched to the phone before it is played. YouTube signs its
     * media links for the connection that asked for them, and a stream opened later can be
     * refused; fetching with the app's own client removes that second connection.
     */
    val localFirst: Boolean = false,
    /**
     * True when YouTube answered with a streaming session instead of file addresses. There is
     * nothing to open in the player and nothing to save straight from a link: the file has to be
     * fetched segment by segment first.
     */
    val sabr: Boolean = false
) {
    /** 101 is the highest progressive quality Instagram exposes; 102 and 103 are smaller. */
    val qualityLabel: String
        get() = when {
            height >= 1080 -> "1080p"
            height >= 720 -> "720p"
            height >= 480 -> "480p"
            height > 0 -> "${height}p"
            type == 101 -> "HD"
            type == 102 -> "SD"
            else -> "SD"
        }
}

/** A finished download, kept in the local history list. */
data class DownloadItem(
    val code: String,
    val title: String,
    val author: String,
    val path: String,
    val uri: String,
    val sizeBytes: Long,
    val savedAt: Long,
    val thumbnail: String = "",
    val quality: String = "",
    /** The page this came from. Older rows have none, so the Instagram form is rebuilt. */
    val sourceUrl: String = ""
) {
    val pageUrl: String
        get() = sourceUrl.ifEmpty { "https://www.instagram.com/reel/$code/" }
}
