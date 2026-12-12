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

    sealed class Failure(val code: String) : Exception(code) {
        class LoginRequired : Failure("LOGIN_REQUIRED")
        class NotFound : Failure("NOT_FOUND")
        class RateLimited : Failure("RATE_LIMITED")
        class Network : Failure("NETWORK")
        class Parse : Failure("PARSE_FAILED")
    }

    suspend fun resolve(rawLink: String): Reel = withContext(Dispatchers.IO) {
        val code = extractCode(rawLink) ?: throw Failure.NotFound()
        val page = "https://www.instagram.com/reel/$code/"
        val connection = (URL("https://r.jina.ai/$page").openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 20000
            readTimeout = 30000
            setRequestProperty("x-return-format", "html")
            setRequestProperty("Accept", "text/html")
            setRequestProperty("User-Agent", "Nazla/1.0 (Android)")
        }
        val html = try {
            when (connection.responseCode) {
                200 -> connection.inputStream.bufferedReader().use { it.readText() }
                429, 403 -> throw Failure.RateLimited()
                else -> throw Failure.Network()
            }
        } catch (e: Failure) {
            throw e
        } catch (e: Exception) {
            throw Failure.Network()
        } finally {
            connection.disconnect()
        }
        parse(code, page, html)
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

    private fun parse(code: String, page: String, html: String): Reel {
        val unescaped = html.replace("\\/", "/")
        val block = Regex("\"video_versions\"\\s*:\\s*\\[(.{0,20000}?)]\\s*[,}]", RegexOption.DOT_MATCHES_ALL)
            .find(unescaped)?.groupValues?.get(1)
            ?: throw when {
                Regex("accounts/login|LoginAndSignupPage|login_required").containsMatchIn(unescaped) ->
                    Failure.LoginRequired()
                Regex("Page Not Found|isn't available|may have been removed").containsMatchIn(unescaped) ->
                    Failure.NotFound()
                else -> Failure.Parse()
            }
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
