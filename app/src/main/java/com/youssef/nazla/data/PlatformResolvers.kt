package com.youssef.nazla.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * TikTok and X, each with one public source and one fallback. Every candidate URL is
 * checked with a one-byte range request before it is handed back: several services
 * return links that look right and answer 403 when fetched.
 */
class TikTokResolver {

    fun supports(link: String): Boolean =
        Regex("(^|\\.)tiktok\\.com/", RegexOption.IGNORE_CASE).containsMatchIn(link)

    suspend fun resolve(link: String): Reel = withContext(Dispatchers.IO) {
        runCatching { fromTikwm(link) }.getOrNull()?.let { return@withContext it }
        runCatching { fromGendownload(link) }.getOrNull()
            ?: throw ReelResolver.Failure.Network()
    }

    /** tikwm answers code 0 on success but 200 either way, so the body decides. */
    private fun fromTikwm(link: String): Reel? {
        val url = "https://www.tikwm.com/api/?url=" + URLEncoder.encode(link, "UTF-8") + "&hd=1"
        val body = Http.text(url, timeoutMs = 20000) ?: return null
        val json = runCatching { JSONObject(body) }.getOrNull() ?: return null
        if (json.optInt("code", -1) != 0) return null
        val data = json.optJSONObject("data") ?: return null
        val play = data.optString("play")
        if (play.isEmpty()) return null
        val hd = data.optString("hdplay")
        // The links carry signed, short-lived parameters: never kept, always resolved now.
        val chosen = if (hd.isNotEmpty() && Http.downloads(hd)) hd else play
        if (!Http.downloads(chosen)) return null
        return Reel(
            code = data.optString("id").ifEmpty { link.takeLast(24) },
            pageUrl = link,
            title = data.optString("title").take(120),
            author = data.optJSONObject("author")?.optString("unique_id")?.let { "@$it" } ?: "",
            thumbnail = data.optString("origin_cover").ifEmpty { data.optString("cover") },
            videos = listOf(VideoVariant(type = 101, url = chosen, height = 0))
        )
    }

    private fun fromGendownload(link: String): Reel? {
        val body = Http.post(
            "https://gendownload.com/api/extract",
            "{\"url\":\"" + link + "\"}",
            "application/json",
            emptyMap(),
            timeoutMs = 25000
        ) ?: return null
        val json = runCatching { JSONObject(body) }.getOrNull() ?: return null
        val formats = json.optJSONArray("formats") ?: return null
        for (i in 0 until formats.length()) {
            val item = formats.optJSONObject(i) ?: continue
            if (!item.optString("type").equals("video", ignoreCase = true)) continue
            val url = item.optString("url")
            if (url.isEmpty() || !Http.downloads(url)) continue
            return Reel(
                code = link.takeLast(24),
                pageUrl = link,
                title = json.optString("title").take(120),
                author = "",
                thumbnail = "",
                videos = listOf(VideoVariant(type = 101, url = url, height = 0))
            )
        }
        return null
    }
}

class XResolver {

    fun supports(link: String): Boolean =
        Regex("(^|\\.)(x|twitter)\\.com/", RegexOption.IGNORE_CASE).containsMatchIn(link) &&
            id(link) != null

    fun id(link: String): String? =
        Regex("/(?:i/)?status(?:es)?/(\\d{5,})").find(link)?.groupValues?.get(1)

    suspend fun resolve(link: String): Reel = withContext(Dispatchers.IO) {
        val tweetId = id(link) ?: throw ReelResolver.Failure.NotFound()
        runCatching { fromFx(tweetId, link) }.getOrNull()?.let { return@withContext it }
        runCatching { fromSyndication(tweetId, link) }.getOrNull()
            ?: throw ReelResolver.Failure.Network()
    }

    private fun fromFx(tweetId: String, link: String): Reel? {
        val body = Http.text("https://api.fxtwitter.com/status/$tweetId", timeoutMs = 8000) ?: return null
        val json = runCatching { JSONObject(body) }.getOrNull() ?: return null
        if (json.optInt("code", -1) != 200) return null
        val tweet = json.optJSONObject("tweet") ?: return null
        val media = tweet.optJSONObject("media") ?: return null
        // A photo post has media but no video: the video field is what gates this.
        val videos = media.optJSONArray("videos") ?: return null
        if (videos.length() == 0) return null
        val candidates = mutableListOf<Pair<String, Int>>()
        for (i in 0 until videos.length()) {
            val video = videos.optJSONObject(i) ?: continue
            val direct = video.optString("url")
            if (direct.isNotEmpty()) candidates.add(direct to 0)
            val variants = video.optJSONArray("variants") ?: continue
            for (v in 0 until variants.length()) {
                val variant = variants.optJSONObject(v) ?: continue
                val url = variant.optString("url")
                if (url.isEmpty() || !url.contains(".mp4")) continue
                candidates.add(url to variant.optInt("bitrate", 0))
            }
        }
        for ((url, _) in candidates.sortedByDescending { it.second }) {
            if (!Http.downloads(url)) continue
            val author = tweet.optJSONObject("author")?.optString("screen_name")?.let { "@$it" } ?: ""
            return Reel(
                code = tweetId,
                pageUrl = link,
                title = tweet.optString("text").take(120),
                author = author,
                thumbnail = videos.optJSONObject(0)?.optString("thumbnail_url") ?: "",
                videos = listOf(VideoVariant(type = 101, url = url, height = 0))
            )
        }
        return null
    }

    /** First party, no third party: the syndication endpoint the embed itself uses. */
    private fun fromSyndication(tweetId: String, link: String): Reel? {
        val body = Http.text(
            "https://cdn.syndication.twimg.com/tweet-result?id=$tweetId&lang=en&token=a",
            timeoutMs = 8000
        ) ?: return null
        val json = runCatching { JSONObject(body) }.getOrNull() ?: return null
        val details = json.optJSONArray("mediaDetails") ?: return null
        for (i in 0 until details.length()) {
            val detail = details.optJSONObject(i) ?: continue
            val info = detail.optJSONObject("video_info") ?: continue
            val variants = info.optJSONArray("variants") ?: continue
            val mp4 = bestVariant(variants) ?: continue
            if (!Http.downloads(mp4)) continue
            return Reel(
                code = tweetId,
                pageUrl = link,
                title = json.optString("text").take(120),
                author = json.optJSONObject("user")?.optString("screen_name")?.let { "@$it" } ?: "",
                thumbnail = detail.optString("media_url_https"),
                videos = listOf(VideoVariant(type = 101, url = mp4, height = 0))
            )
        }
        return null
    }

    private fun bestVariant(variants: JSONArray): String? {
        var best: String? = null
        var bestRate = -1
        for (i in 0 until variants.length()) {
            val variant = variants.optJSONObject(i) ?: continue
            val url = variant.optString("url")
            if (!url.contains(".mp4")) continue
            val rate = variant.optInt("bitrate", 0)
            if (rate > bestRate) {
                bestRate = rate
                best = url
            }
        }
        return best
    }
}

/** The two calls both resolvers need, with the headers these services expect. */
internal object Http {

    private const val UA =
        "Mozilla/5.0 (Linux; Android 14; Pixel 6) AppleWebKit/537.36 (KHTML, like Gecko) " +
            "Chrome/126.0.0.0 Mobile Safari/537.36"

    fun text(url: String, timeoutMs: Int): String? = runCatching {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = true
            connectTimeout = 10000
            readTimeout = timeoutMs
            setRequestProperty("User-Agent", UA)
            setRequestProperty("Accept", "application/json,text/html")
        }
        try {
            if (connection.responseCode != 200) return null
            connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }.getOrNull()

    fun post(
        url: String,
        body: String,
        contentType: String,
        extra: Map<String, String>,
        timeoutMs: Int
    ): String? = runCatching {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            instanceFollowRedirects = true
            connectTimeout = 10000
            readTimeout = timeoutMs
            setRequestProperty("User-Agent", UA)
            setRequestProperty("Content-Type", contentType)
            extra.forEach { (key, value) -> setRequestProperty(key, value) }
        }
        try {
            connection.outputStream.use { it.write(body.toByteArray()) }
            if (connection.responseCode != 200) return null
            connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }.getOrNull()

    /** A candidate URL is only usable if it actually starts downloading. */
    fun downloads(url: String): Boolean = runCatching {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = true
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("User-Agent", UA)
            setRequestProperty("Range", "bytes=0-0")
        }
        try {
            val code = connection.responseCode
            if (code != 200 && code != 206) return false
            val type = connection.contentType ?: ""
            type.startsWith("video/") || type.startsWith("audio/") ||
                type.startsWith("application/octet-stream")
        } finally {
            connection.disconnect()
        }
    }.getOrDefault(false)
}
