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

data class VideoVariant(val type: Int, val url: String, val height: Int) {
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
    val quality: String = ""
) {
    /** The page the reel came from, rebuilt from its code. */
    val pageUrl: String get() = "https://www.instagram.com/reel/$code/"
}
