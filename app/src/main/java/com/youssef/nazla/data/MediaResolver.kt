package com.youssef.nazla.data

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.net.URLEncoder

/**
 * One routing table for every platform the app accepts, and the four public services the
 * table is built from. Each platform lists its services in order; the first one that
 * yields a URL which actually starts downloading wins. Facebook, Reddit and SoundCloud
 * have no working service, so they are not accepted and fall to the single failure line.
 */
class MediaResolver {

    enum class Platform {
        YOUTUBE, INSTAGRAM, TIKTOK, X, FACEBOOK, SNAPCHAT, PINTEREST, TWITCH, THREADS, VIMEO, NONE
    }

    private enum class Service {
        SAVEANYTHING, STUDIO, LISTNR_BFF, QUICKSAVE, GENDOWNLOAD, TIKWM, FX, EMBED
    }

    fun platform(link: String): Platform {
        val url = link.trim()
        return when {
            Regex("(^|\\.)(youtube\\.com|youtu\\.be)/", RegexOption.IGNORE_CASE).containsMatchIn(url) -> Platform.YOUTUBE
            Regex("(^|\\.)instagram\\.com/", RegexOption.IGNORE_CASE).containsMatchIn(url) -> Platform.INSTAGRAM
            Regex("(^|\\.)tiktok\\.com/", RegexOption.IGNORE_CASE).containsMatchIn(url) -> Platform.TIKTOK
            Regex("(^|\\.)(x|twitter)\\.com/", RegexOption.IGNORE_CASE).containsMatchIn(url) && xId(url) != null -> Platform.X
            // The /share/v/ form is what resolves, so the link is passed on as it came.
            Regex("(^|\\.)facebook\\.com/", RegexOption.IGNORE_CASE).containsMatchIn(url) -> Platform.FACEBOOK
            Regex("(^|\\.)snapchat\\.com/", RegexOption.IGNORE_CASE).containsMatchIn(url) -> Platform.SNAPCHAT
            Regex("(^|\\.)(pinterest\\.[a-z.]+|pin\\.it)/", RegexOption.IGNORE_CASE).containsMatchIn(url) -> Platform.PINTEREST
            Regex("(^|\\.)twitch\\.tv/", RegexOption.IGNORE_CASE).containsMatchIn(url) -> Platform.TWITCH
            Regex("(^|\\.)threads\\.(net|com)/", RegexOption.IGNORE_CASE).containsMatchIn(url) -> Platform.THREADS
            Regex("(^|\\.)vimeo\\.com/", RegexOption.IGNORE_CASE).containsMatchIn(url) -> Platform.VIMEO
            else -> Platform.NONE
        }
    }

    fun supports(link: String): Boolean {
        val target = platform(link)
        return target != Platform.NONE && (target != Platform.INSTAGRAM || instagramCode(link) != null)
    }

    fun instagramCode(link: String): String? =
        Regex("instagram\\.com/(?:reel|reels|p|tv)/([A-Za-z0-9_-]{5,})").find(link)?.groupValues?.get(1)

    private fun xId(link: String): String? =
        Regex("/(?:i/)?status(?:es)?/(\\d{5,})").find(link)?.groupValues?.get(1)

    /** The page every service is asked about: one canonical form per platform. */
    private fun canonical(link: String): String? {
        val url = link.trim()
        return when (platform(url)) {
            Platform.INSTAGRAM -> instagramCode(url)?.let { "https://www.instagram.com/reel/$it/" }
            Platform.X -> xId(url)?.let { "https://x.com/i/status/$it" }
            Platform.NONE -> null
            else -> url
        }
    }

    private fun chain(target: Platform): List<Service> = when (target) {
        Platform.YOUTUBE -> listOf(Service.GENDOWNLOAD)
        Platform.INSTAGRAM -> listOf(Service.SAVEANYTHING, Service.STUDIO, Service.QUICKSAVE, Service.EMBED)
        Platform.TIKTOK -> listOf(Service.TIKWM, Service.QUICKSAVE, Service.GENDOWNLOAD)
        Platform.X -> listOf(Service.FX, Service.LISTNR_BFF, Service.GENDOWNLOAD, Service.QUICKSAVE)
        Platform.FACEBOOK -> listOf(Service.QUICKSAVE, Service.GENDOWNLOAD)
        Platform.SNAPCHAT -> listOf(Service.QUICKSAVE)
        Platform.PINTEREST -> listOf(Service.QUICKSAVE, Service.SAVEANYTHING)
        Platform.TWITCH -> listOf(Service.SAVEANYTHING, Service.QUICKSAVE, Service.GENDOWNLOAD)
        Platform.THREADS -> listOf(Service.GENDOWNLOAD)
        Platform.VIMEO -> listOf(Service.QUICKSAVE, Service.GENDOWNLOAD)
        Platform.NONE -> emptyList()
    }

    suspend fun resolve(rawLink: String): Reel = withContext(Dispatchers.IO) {
        val target = platform(rawLink)
        val page = canonical(rawLink) ?: throw ReelResolver.Failure.NotFound()
        val order = chain(target)

        // The two fastest candidates run together and the first real answer wins; the
        // loser is cancelled. Nothing waits on the slowest link in the chain.
        val raced = if (order.size >= 2) race(order[0], order[1], page, target) else null
        val found = raced ?: run {
            var hit: Found? = null
            for (service in order) {
                hit = runCatching { ask(service, page, target) }.getOrNull()
                if (hit != null) break
            }
            hit
        } ?: throw ReelResolver.Failure.Network()

        val key = page.trimEnd('/').substringAfterLast('/')
        Reel(
            code = key,
            pageUrl = page,
            // No placeholder: a raw shortcode is not a title.
            title = found.title.take(120),
            author = found.author,
            thumbnail = found.thumbnail,
            videos = listOf(VideoVariant(type = 101, url = found.url, height = found.height))
        )
    }

    private suspend fun race(a: Service, b: Service, page: String, target: Platform): Found? =
        coroutineScope {
            val winner = CompletableDeferred<Found>()
            val jobs = listOf(a, b).map { service ->
                launch {
                    val found = runCatching { ask(service, page, target) }.getOrNull()
                    if (found != null && winner.isActive) winner.complete(found)
                }
            }
            val result = withTimeoutOrNull(RACE_BUDGET_MS) { winner.await() }
            jobs.forEach { it.cancel() }
            result
        }

    private companion object {
        /** How long the race may run before the rest of the chain takes over. */
        const val RACE_BUDGET_MS = 9000L
        const val MOBILE_UA =
            "Mozilla/5.0 (Linux; Android 14; Pixel 6) AppleWebKit/537.36 (KHTML, like Gecko) " +
                "Chrome/126.0.0.0 Mobile Safari/537.36"
    }

    private class Found(
        val url: String,
        val title: String = "",
        val author: String = "",
        val thumbnail: String = "",
        val height: Int = 0
    )

    private fun ask(service: Service, page: String, target: Platform): Found? = when (service) {
        Service.SAVEANYTHING -> saveanything(page, target)
        Service.STUDIO -> studio(page)
        Service.LISTNR_BFF -> listnr(page, platformName(target))
        Service.QUICKSAVE -> quicksave(page)
        Service.GENDOWNLOAD -> gendownload(page)
        Service.TIKWM -> tikwm(page)
        Service.FX -> fxtwitter(page)
        Service.EMBED -> embed(page)
    }

    private fun platformName(target: Platform): String = when (target) {
        Platform.YOUTUBE -> "youtube"
        Platform.TIKTOK -> "tiktok"
        Platform.PINTEREST -> "pinterest"
        Platform.THREADS -> "threads"
        Platform.FACEBOOK -> "facebook"
        else -> "instagram"
    }

    /** Instagram and Twitch hand back the raw CDN; Pinterest hands back a dead tunnel. */
    private fun saveanything(page: String, target: Platform): Found? {
        val body = "{\"q\":\"" + page + "\",\"t\":\"media\",\"lang\":\"en\",\"v\":\"v2\"}"
        val res = Http.post(
            "https://saveanything.app/api/search",
            body,
            "application/json",
            mapOf("Origin" to "https://saveanything.app", "Referer" to "https://saveanything.app/"),
            timeoutMs = 6000
        ) ?: return null
        val json = JSONObject(res)
        if (json.optString("status") != "ok") return null
        val media = json.optJSONArray("media") ?: return null
        for (i in media.length() - 1 downTo 0) {
            val item = media.optJSONObject(i) ?: continue
            val raw = item.optString("cdnUrl").ifEmpty { item.optString("url") }
            if (raw.isEmpty()) continue
            val url = if (target == Platform.PINTEREST && !raw.startsWith("http")) {
                "https://saveanything.app" + raw
            } else {
                raw
            }
            if (!Http.downloads(url)) continue
            return Found(url, thumbnail = item.optString("thumb"))
        }
        return null
    }

    private fun listnr(page: String, name: String): Found? {
        val body = "{\"url\":\"" + page + "\",\"platform\":\"" + name + "\",\"type\":\"video\"}"
        val res = Http.post(
            "https://bff.listnr.tech/backend/user/getInfoYT",
            body,
            "application/json",
            emptyMap(),
            timeoutMs = 8000
        ) ?: return null
        val json = JSONObject(res)
        val url = json.optString("url")
        if (url.isEmpty() || !Http.downloads(url)) return null
        return Found(
            url,
            title = json.optString("title"),
            thumbnail = json.optJSONObject("data")?.optString("thumb") ?: ""
        )
    }

    /** The studio endpoint is the better one but only speaks Instagram. */
    private fun studio(page: String): Found? {
        val body = "{\"url\":\"" + page + "\"}"
        val res = Http.post(
            "https://studio.listnr.ai/api/downloaders/instagram",
            body,
            "application/json",
            emptyMap(),
            timeoutMs = 8000
        ) ?: return null
        val json = JSONObject(res)
        if (!json.optBoolean("success", false)) return null
        val data = json.optJSONObject("data") ?: return null
        val url = data.optString("videoUrl")
        if (url.isEmpty() || !Http.downloads(url)) return null
        return Found(url, thumbnail = data.optString("thumbnail"))
    }

    private fun quicksave(page: String): Found? {
        val body = "{\"url\":\"" + page + "\"}"
        val res = Http.post(
            "https://quicksave.my/api/info",
            body,
            "application/json",
            mapOf("Origin" to "https://quicksave.my", "Referer" to "https://quicksave.my/"),
            timeoutMs = 12000
        ) ?: return null
        val json = JSONObject(res)
        val formats = json.optJSONArray("formats") ?: return null
        for (i in 0 until formats.length()) {
            val item = formats.optJSONObject(i) ?: continue
            if (!item.optString("type").equals("video", ignoreCase = true)) continue
            val url = item.optString("url")
            if (url.isEmpty() || !Http.downloads(url)) continue
            return Found(
                url,
                title = json.optString("title"),
                height = item.optInt("height", 0),
                thumbnail = json.optString("thumbnail")
            )
        }
        return null
    }

    /** Its proxy ignores Range and its filesize is junk, so only the url is used. */
    private fun gendownload(page: String): Found? {
        val body = "{\"url\":\"" + page + "\"}"
        val res = Http.post(
            "https://gendownload.com/api/extract",
            body,
            "application/json",
            emptyMap(),
            timeoutMs = 20000
        ) ?: return null
        val json = JSONObject(res)
        val formats = json.optJSONArray("formats") ?: return null
        for (i in 0 until formats.length()) {
            val item = formats.optJSONObject(i) ?: continue
            val ext = item.optString("ext")
            val type = item.optString("type")
            if (!ext.equals("mp4", true) && !type.equals("video", true)) continue
            val url = item.optString("url")
            if (url.isEmpty() || !Http.downloads(url)) continue
            return Found(url, title = json.optString("title"))
        }
        return null
    }

    private fun tikwm(page: String): Found? {
        val url = "https://www.tikwm.com/api/?url=" + URLEncoder.encode(page, "UTF-8") + "&hd=1"
        val body = Http.text(url, timeoutMs = 20000) ?: return null
        val json = JSONObject(body)
        if (json.optInt("code", -1) != 0) return null
        val data = json.optJSONObject("data") ?: return null
        val play = data.optString("play")
        if (play.isEmpty()) return null
        val hd = data.optString("hdplay")
        val chosen = if (hd.isNotEmpty() && Http.downloads(hd)) hd else play
        if (!Http.downloads(chosen)) return null
        return Found(
            url = chosen,
            title = data.optString("title"),
            author = data.optJSONObject("author")?.optString("unique_id")?.let { "@$it" } ?: "",
            thumbnail = data.optString("origin_cover").ifEmpty { data.optString("cover") }
        )
    }

    /**
     * The reel's own embed page. It cannot see restricted reels and it is slow, so it is
     * a late fallback rather than the opening move, and its cap is short.
     */
    private fun embed(page: String): Found? {
        val code = instagramCode(page) ?: return null
        val html = Http.text(
            "https://www.instagram.com/reel/$code/embed/captioned/",
            timeoutMs = 6000,
            userAgent = MOBILE_UA
        ) ?: return null
        val flat = unescapeJson(html)
        val url = Regex("\"video_url\":\"(https?://[^\"]+)\"").find(flat)?.groupValues?.get(1)
            ?: return null
        if (!Http.downloads(url)) return null
        val thumb = Regex("\"display_url\":\"(https?://[^\"]+)\"").find(flat)?.groupValues?.get(1) ?: ""
        return Found(url, thumbnail = thumb)
    }

    /** The embed JSON arrives escaped, sometimes twice over; decode, never strip. */
    private fun unescapeJson(raw: String): String {
        var out = raw
        repeat(8) {
            out = out.replace("\\u0026", "&").replace("\\/", "/").replace("\\\"", "\"")
        }
        return out
    }

    private fun fxtwitter(page: String): Found? {
        val id = xId(page) ?: return null
        val body = Http.text("https://api.fxtwitter.com/status/$id", timeoutMs = 8000) ?: return null
        val json = JSONObject(body)
        if (json.optInt("code", -1) != 200) return null
        val tweet = json.optJSONObject("tweet") ?: return null
        val videos = tweet.optJSONObject("media")?.optJSONArray("videos") ?: return null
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
            return Found(
                url = url,
                title = tweet.optString("text"),
                author = tweet.optJSONObject("author")?.optString("screen_name")?.let { "@$it" } ?: "",
                thumbnail = videos.optJSONObject(0)?.optString("thumbnail_url") ?: ""
            )
        }
        return null
    }
}

/** The two calls every service needs, with the headers these services expect. */
internal object Http {

    private const val UA =
        "Mozilla/5.0 (Linux; Android 14; Pixel 6) AppleWebKit/537.36 (KHTML, like Gecko) " +
            "Chrome/126.0.0.0 Mobile Safari/537.36"

    fun text(url: String, timeoutMs: Int, userAgent: String = UA): String? = runCatching {
        val connection = (java.net.URL(url).openConnection() as java.net.HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = true
            connectTimeout = 10000
            readTimeout = timeoutMs
            setRequestProperty("User-Agent", userAgent)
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
        val connection = (java.net.URL(url).openConnection() as java.net.HttpURLConnection).apply {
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
        val connection = (java.net.URL(url).openConnection() as java.net.HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = true
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("User-Agent", UA)
            // The first kilobyte, so the container can be checked and not only the header.
            setRequestProperty("Range", "bytes=0-1023")
        }
        try {
            val code = connection.responseCode
            if (code != 200 && code != 206) return false
            val type = connection.contentType ?: ""
            val looksLikeMedia = type.startsWith("video/") || type.startsWith("audio/") ||
                type.startsWith("application/octet-stream")
            if (!looksLikeMedia) return false
            val head = ByteArray(1024)
            val read = connection.inputStream.use { it.read(head) }
            hasMediaHeader(head, read)
        } finally {
            connection.disconnect()
        }
    }.getOrDefault(false)

    /**
     * A real container, not a page that merely claims to be video: MP4 keeps "ftyp" at
     * offset 4, WebM starts with the EBML magic, MPEG-TS starts with 0x47, and an MP3
     * with ID3 or a frame sync. Anything else is not worth showing a card for.
     */
    private fun hasMediaHeader(bytes: ByteArray, read: Int): Boolean {
        if (read < 12) return false
        val ascii = String(bytes, 4, 4, Charsets.US_ASCII)
        if (ascii == "ftyp") return true
        if (bytes[0] == 0x1A.toByte() && bytes[1] == 0x45.toByte() &&
            bytes[2] == 0xDF.toByte() && bytes[3] == 0xA3.toByte()
        ) {
            return true
        }
        if (bytes[0] == 0x47.toByte()) return true
        if (bytes[0] == 0x49.toByte() && bytes[1] == 0x44.toByte() && bytes[2] == 0x33.toByte()) return true
        return (bytes[0] == 0xFF.toByte() && (bytes[1].toInt() and 0xE0) == 0xE0)
    }
}
