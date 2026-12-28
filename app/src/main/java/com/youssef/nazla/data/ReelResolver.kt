package com.youssef.nazla.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The one entry point the app uses. It keeps the link rules and the failure keys, and
 * hands the work to [MediaResolver], which owns the per-platform routing table.
 */
class ReelResolver(context: android.content.Context? = null) {

    sealed class Failure(val code: String) : Exception(code) {
        class LoginRequired : Failure("LOGIN_REQUIRED")
        class AgeRestricted : Failure("AGE_RESTRICTED")
        class NotFound : Failure("NOT_FOUND")
        class RateLimited : Failure("RATE_LIMITED")
        class Network : Failure("NETWORK")
        class Parse : Failure("PARSE_FAILED")
    }

    // The minter needs a context only for the hidden page that mints YouTube's token.
    private val media = MediaResolver(context?.let { YtPoToken(it) })

    /** Stories links are refused before any network call: no service serves them. */
    fun supports(link: String): Boolean =
        !Regex("instagram\\.com/stories/", RegexOption.IGNORE_CASE).containsMatchIn(link) &&
            media.supports(link)

    fun extractCode(link: String): String? = media.instagramCode(link)

    suspend fun resolve(rawLink: String, shareText: String? = null): Reel = withContext(Dispatchers.IO) {
        media.resolve(rawLink, shareText)
    }
}
