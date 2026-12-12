package com.youssef.nazla.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

/**
 * Resolves a public reel without any server of ours.
 *
 * The page is fetched through a CORS-enabled reader with the same header the
 * web app used (x-return-format: html), which returns the page as Instagram
 * served it. Instagram embeds the progressive MP4 list in that HTML as
 * "video_versions"; that list is what gets parsed here.
 */
class ReelResolver {

    private companion object {
        const val MOBILE_UA =
            "Mozilla/5.0 (Linux; Android 14; Pixel 6) AppleWebKit/537.36 (KHTML, like Gecko) " +
                "Chrome/126.0.0.0 Mobile Safari/537.36"
    }


    sealed class Failure(val code: String) : Exception(code) {
        class LoginRequired : Failure("LOGIN_REQUIRED")
        class AgeRestricted : Failure("AGE_RESTRICTED")
        class NotFound : Failure("NOT_FOUND")
        class RateLimited : Failure("RATE_LIMITED")
        class Network : Failure("NETWORK")
        class Parse : Failure("PARSE_FAILED")
    }

    suspend fun resolve(rawLink: String): Reel = withContext(Dispatchers.IO) {
        val code = extractCode(rawLink) ?: throw Failure.NotFound()
        val page = "https://www.instagram.com/reel/$code/"

        // The public page asks for a login. The embed endpoint does not: it serves the
        // reel's own markup, with the progressive MP4 in it, to a plain mobile browser.
        val embed = try {
            get("https://www.instagram.com/reel/$code/embed/captioned/", MOBILE_UA)
        } catch (e: Failure) {
            null
        }
        if (embed != null) {
            parseEmbed(code, page, embed)?.let { return@withContext it }
            val flat = embed.replace("\\", "")
            if (Regex("Age-restricted|age_restricted", RegexOption.IGNORE_CASE).containsMatchIn(flat)) {
                throw Failure.AgeRestricted()
            }
        }

        // Fallback for a page the embed does not carry: the reader proxy returns the
        // page as Instagram served it, with the older video_versions list.
        val html = try {
            get("https://r.jina.ai/$page", "Nazla/1.0 (Android)", mapOf("x-return-format" to "html"))
        } catch (e: Failure) {
            if (embed == null) throw e else throw Failure.Parse()
        }
        val flatHtml = html.replace("\\/", "/")
        if (Regex("Age-restricted|age_restricted", RegexOption.IGNORE_CASE).containsMatchIn(flatHtml)) {
            throw Failure.AgeRestricted()
        }
        if (Regex("accounts/login|LoginAndSignupPage|login_required").containsMatchIn(flatHtml)) {
            throw Failure.LoginRequired()
        }
        if (Regex("Page Not Found|isn't available|may have been removed").containsMatchIn(flatHtml)) {
            throw Failure.NotFound()
        }
        parseVersions(code, page, html, flatHtml)
    }

    /** Reads the reel out of the embed page's own JSON. */
    private fun parseEmbed(code: String, page: String, html: String): Reel? {
        // The JSON sits inside a script as an escaped string: dropping the backslashes
        // turns both \/ and \" back into a plain URL and plain JSON.
        val flat = unescapeJson(html)
        val video = Regex("\"video_url\":\"(https?://[^\"]+)\"").find(flat)?.groupValues?.get(1)
            ?: return null
        val thumb = Regex("\"display_url\":\"(https?://[^\"]+)\"").find(flat)?.groupValues?.get(1) ?: ""
        val author = Regex("\"username\":\"([A-Za-z0-9._]+)\"").find(flat)?.groupValues?.get(1)
            ?.let { "@$it" } ?: ""
        val height = Regex("\"height\":(\\d+)").find(flat)?.groupValues?.get(1)?.toIntOrNull() ?: 0
        return Reel(
            code = code,
            pageUrl = page,
            title = code,
            author = author,
            thumbnail = thumb,
            videos = listOf(VideoVariant(type = 101, url = video, height = height))
        )
    }

    /**
     * The embed JSON sits inside a script as an escaped string, sometimes twice over.
     * Decoding the escapes instead of deleting backslashes keeps `&` intact: the
     * serialised form writes it as \u0026, and deleting the backslash would leave a
     * broken "u0026" inside the video URL.
     */
    private fun unescapeJson(raw: String): String {
        var out = raw
        repeat(8) {
            out = out
                .replace("\\u0026", "&")
                .replace("\\/", "/")
                .replace("\\\"", "\"")
        }
        return out
    }

    private fun get(url: String, userAgent: String, extra: Map<String, String> = emptyMap()): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = true
            connectTimeout = 20000
            readTimeout = 30000
            setRequestProperty("User-Agent", userAgent)
            setRequestProperty("Accept", "text/html,application/xhtml+xml")
            setRequestProperty("Accept-Language", "en-US,en;q=0.9")
            extra.forEach { (key, value) -> setRequestProperty(key, value) }
        }
        return try {
            when (connection.responseCode) {
                200 -> connection.inputStream.bufferedReader().use { it.readText() }
                429 -> throw Failure.RateLimited()
                404 -> throw Failure.NotFound()
                else -> throw Failure.Network()
            }
        } catch (e: Failure) {
            throw e
        } catch (e: Exception) {
            throw Failure.Network()
        } finally {
            connection.disconnect()
        }
    }

    fun extractCode(link: String): String? {
        val cleaned = link.trim()
        val patterns = listOf(
            Regex("instagram\\.com/(?:reel|reels|p|tv)/([A-Za-z0-9_-]{5,})"),
            Regex("^([A-Za-z0-9_-]{9,})$")
        )
        for (pattern in patterns) {
            val match = pattern.find(cleaned) ?: continue
            return match.groupValues[1]
        }
        return null
    }

    private fun parseVersions(code: String, page: String, html: String, unescaped: String): Reel {
        val unescaped = html.replace("\\/", "/")
        val block = Regex("\"video_versions\"\\s*:\\s*\\[(.{0,20000}?)]\\s*[,}]", RegexOption.DOT_MATCHES_ALL)
            .find(unescaped)?.groupValues?.get(1)
            ?: throw Failure.Parse()
        val variants = Regex("\\{[^{}]*?\"type\":(\\d+)[^{}]*?\"url\":\"(https:[^\"]+)\"")
            .findAll(block)
            .map { match ->
                VideoVariant(
                    type = match.groupValues[1].toIntOrNull() ?: 999,
                    url = match.groupValues[2],
                    height = Regex("\"height\":(\\d+)").find(match.value)?.groupValues?.get(1)?.toIntOrNull() ?: 0
                )
            }
            .toList()
        if (variants.isEmpty()) throw Failure.Parse()

        val thumbnail = Regex("\"image_versions2\":\\s*\\{.{0,900}?\"candidates\":\\s*\\[\\s*\\{\\s*\"url\":\"(https:[^\"]+)\"", RegexOption.DOT_MATCHES_ALL)
            .find(unescaped)?.groupValues?.get(1) ?: ""
        val ogTitle = Regex("<meta[^>]+property=\"og:title\"[^>]+content=\"([^\"]*)\"")
            .find(html)?.groupValues?.get(1)?.let(::decodeEntities) ?: ""
        val caption = Regex("\"edge_media_to_caption\":\\{\"edges\":\\[\\{\"node\":\\{\"text\":\"((?:[^\"\\\\]|\\\\.)*)\"")
            .find(unescaped)?.groupValues?.get(1)?.let(::decodeEntities) ?: ""
        val author = Regex("\"owner\":\\{\"username\":\"([^\"]+)\"")
            .find(unescaped)?.groupValues?.get(1)?.let { "@$it" } ?: ""
        val title = ogTitle.ifBlank { caption }.ifBlank { code }

        return Reel(
            code = code,
            pageUrl = page,
            title = title.take(120),
            author = author,
            thumbnail = thumbnail,
            videos = variants
        )
    }

    private fun decodeEntities(value: String): String = value
        .replace("&quot;", "\"")
        .replace("&#039;", "'")
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("\\u003C", "<")
        .replace("\\u003E", ">")
        .replace("\\n", " ")
}
