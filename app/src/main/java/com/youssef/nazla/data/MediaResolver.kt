package com.youssef.nazla.data

import kotlinx.coroutines.CompletableDeferred
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

/**
 * One routing table for every platform the app accepts, and the four public services the
 * table is built from. Each platform lists its services in order; the first one that
 * yields a URL which actually starts downloading wins. Facebook, Reddit and SoundCloud
 * have no working service, so they are not accepted and fall to the single failure line.
 */
class MediaResolver(private val attest: YtPoToken? = null) {

    /** YouTube through NewPipeExtractor, when the device has a context to build it with. */
    private val newpipe: YtNewPipe? = attest?.let { YtNewPipe(it) }

    enum class Platform {
        YOUTUBE, INSTAGRAM, TIKTOK, X, FACEBOOK, SNAPCHAT, PINTEREST, TWITCH, THREADS, VIMEO, NONE
    }

    private enum class Service {
        SAVEANYTHING, STUDIO, LISTNR_BFF, QUICKSAVE, GENDOWNLOAD, TIKWM, FX, EMBED, PIN,
        NEWPIPE, YT_ANDROID, YT_IOS, YT_VR, YT_PLAYER, YT_TV
    }

    /**
     * The host the address points at: after the scheme, before the first slash, without a port.
     *
     * The table below used to ask the raw text for `(^|\.)host/`, which needs a dot or the start
     * of the string in front of the host. A short domain has neither: `https://pin.it/<code>` puts
     * a slash there, so the link was called unsupported before any service was asked. Reading the
     * host out of the address is the rule the table meant.
     */
    private fun host(link: String): String {
        val url = link.trim()
        return url.substringAfter("://", url)
            .substringBefore('/')
            .substringBefore('?')
            .substringBefore('#')
            .substringAfter('@')
            .substringBefore(':')
            .trimEnd('.')
            .lowercase()
    }

    /** The host is that domain or one of its subdomains. Nothing in the path counts. */
    private fun isOneOf(host: String, vararg domains: String): Boolean =
        domains.any { host == it || host.endsWith("." + it) }

    fun platform(link: String): Platform {
        val url = link.trim()
        val host = host(url)
        return when {
            isOneOf(host, "youtube.com") || host == "youtu.be" -> Platform.YOUTUBE
            isOneOf(host, "instagram.com") -> Platform.INSTAGRAM
            isOneOf(host, "tiktok.com") -> Platform.TIKTOK
            isOneOf(host, "x.com", "twitter.com") && xId(url) != null -> Platform.X
            // The /share/v/ form is what resolves, so the link is passed on as it came.
            isOneOf(host, "facebook.com") -> Platform.FACEBOOK
            isOneOf(host, "snapchat.com") -> Platform.SNAPCHAT
            // pin.it is the shortener and has no subdomain; pinterest keeps its country domains.
            host == "pin.it" || host.startsWith("pinterest.") || host.contains(".pinterest.") ->
                Platform.PINTEREST
            isOneOf(host, "twitch.tv") -> Platform.TWITCH
            isOneOf(host, "threads.net", "threads.com") -> Platform.THREADS
            isOneOf(host, "vimeo.com") -> Platform.VIMEO
            else -> Platform.NONE
        }
    }

    fun supports(link: String): Boolean {
        val target = platform(link)
        return target != Platform.NONE && (target != Platform.INSTAGRAM || instagramCode(link) != null)
    }

    /**
     * The first address in a shared text, without the punctuation a sentence puts after it.
     *
     * A share from the phone hands over a sentence, not a link ("شوف هاد الفيديو https://pin.it/…").
     * The share target takes the first address it finds and lets [supports] decide about it.
     */
    fun firstLink(text: String): String? {
        val match = Regex("""https?://[^\s<>"']+""").find(text) ?: return null
        return match.value.trimEnd('.', ',', ')', ']', '}', '»', '…', '"', '\'', '،')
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
        // Every route at once, YouTube's own player first. The third-party services stay in
        // the list as cheap second opinions, not as the thing the platform rests on.
        //
        // The first two are the ones that can still get past YouTube's bot wall without an
        // account: the phone's own client with a proof-of-origin token minted on the device,
        // and the headset client, which YouTube has not asked for a token yet. Both answer
        // with a single mp4 that carries its own sound, which is what this app saves.
        Platform.YOUTUBE -> listOf(
            Service.NEWPIPE,
            Service.YT_ANDROID,
            Service.YT_IOS,
            Service.YT_VR,
            Service.YT_PLAYER,
            Service.YT_TV,
            Service.GENDOWNLOAD,
            Service.SAVEANYTHING,
            Service.QUICKSAVE,
            Service.LISTNR_BFF
        )
        // listnr studio and quicksave are out of the Instagram chain: one 503s in 4-5 s,
        // the other takes 3 s against saveanything's 0.75 s. Quicksave stays for the
        // platforms where it is the only one that works.
        Platform.INSTAGRAM -> listOf(Service.SAVEANYTHING, Service.EMBED)
        Platform.TIKTOK -> listOf(Service.TIKWM, Service.QUICKSAVE, Service.GENDOWNLOAD)
        Platform.X -> listOf(Service.FX, Service.LISTNR_BFF, Service.GENDOWNLOAD, Service.QUICKSAVE)
        Platform.FACEBOOK -> listOf(Service.QUICKSAVE, Service.GENDOWNLOAD)
        Platform.SNAPCHAT -> listOf(Service.QUICKSAVE)
        // Pinterest is answered before this table is read: its own endpoints are the only ones
        // that know a pin. The third-party services stay for an address that names no pin id,
        // and they are skipped for the pin ids Pinterest hands out now, which they cannot read.
        Platform.PINTEREST -> listOf(Service.QUICKSAVE, Service.SAVEANYTHING, Service.GENDOWNLOAD)
        Platform.TWITCH -> listOf(Service.SAVEANYTHING, Service.QUICKSAVE, Service.GENDOWNLOAD)
        Platform.THREADS -> listOf(Service.GENDOWNLOAD)
        Platform.VIMEO -> listOf(Service.QUICKSAVE, Service.GENDOWNLOAD)
        Platform.NONE -> emptyList()
    }

    suspend fun resolve(rawLink: String, shareText: String? = null): Reel = withContext(Dispatchers.IO) {
        ResolveTrace.clear()
        val target = platform(rawLink)
        val page = canonical(rawLink) ?: throw ReelResolver.Failure.NotFound()
        val order = chain(target)

        // A shortcode that resolved before is served from memory: the url, its host, its
        // height and the poster, until the link's own expiry says otherwise.
        ResolveCache.get(page)?.let { hit ->
            val cached = page.trimEnd('/').substringAfterLast('/')
            return@withContext Reel(
                code = cached,
                pageUrl = page,
                title = titleOf(target),
                author = hit.author,
                thumbnail = hit.thumbnail,
                videos = listOf(VideoVariant(type = 101, url = hit.url, height = hit.height))
            )
        }

        // A YouTube link with no video id in it cannot be answered by anyone, and asking six
        // routes about it only wastes the wait.
        if (target == Platform.YOUTUBE && youtubeId(page) == null) {
            ResolveTrace.note("youtube: the link carries no video id")
            throw ReelResolver.Failure.NotFound()
        }

        // The two fastest candidates run together and the first real answer wins; the
        // loser is cancelled. Nothing waits on the slowest link in the chain. YouTube is the
        // exception: its whole chain runs at once, because one route dying there used to take
        // the whole platform down with it.
        // Pinterest answers on its own, before anything else is asked: one call to Pinterest
        // when it still knows the pin, one search when the pin id is the opaque kind, and
        // nothing at all after that. Waiting on services that cannot read the id is the hang.
        val pin = if (target == Platform.PINTEREST) pinReference(page) else null
        val pinAnswer = if (pin != null) pinterest(pin, page, pinQuery(shareText, rawLink)) else null
        val pinUnreadable = pin != null && pinAnswer == null && !pin.numeric

        val raced = when {
            target == Platform.PINTEREST -> pinAnswer
            target == Platform.YOUTUBE -> raceAll(order, page, target, YOUTUBE_BUDGET_MS, YOUTUBE_ROUTE_CAP_MS)
            order.size >= 2 -> race(order[0], order[1], page, target)
            else -> null
        }
        var found = raced
        if (found == null && target != Platform.YOUTUBE && !pinUnreadable) {
            val askEveryService: suspend () -> Found? = {
                var hit: Found? = null
                for (service in order) {
                    hit = runCatching { ask(service, page, target) }.getOrNull()
                    if (hit != null) break
                }
                hit
            }
            // A pin Pinterest itself will not hand over gets the services only for a short
            // while: they cannot read the new ids, and their own timeouts are what used to
            // hold the card for twenty seconds.
            found = if (target == Platform.PINTEREST) {
                withTimeoutOrNull(PIN_SERVICES_BUDGET_MS) { askEveryService() }
            } else {
                askEveryService()
            }
        }
        val found0 = found ?: run {
            if (ResolveTrace.last.isBlank()) ResolveTrace.note("no service answered for " + target.name.lowercase())
            throw ReelResolver.Failure.Network()
        }

        val key = page.trimEnd('/').substringAfterLast('/')
        Reel(
            code = key,
            pageUrl = page,
            // The title is the platform's own name, lowercase Latin. A service's internal
            // id or a file name is never shown.
            title = titleOf(target),
            author = "",
            thumbnail = found0.thumbnail,
            videos = listOf(
                VideoVariant(
                    type = 101,
                    url = found0.url,
                    height = found0.height,
                    audioUrl = found0.audioUrl,
                    userAgent = found0.userAgent,
                    localFirst = found0.localFirst,
                    sabr = found0.sabr
                )
            )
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

    /**
     * Every route in the chain at once, each on its own, first real answer wins.
     *
     * The failure line is built from what each route actually said, so a screenshot answers
     * "why" instead of showing only the last thing that went wrong.
     */
    private suspend fun raceAll(
        order: List<Service>,
        page: String,
        target: Platform,
        budgetMs: Long,
        capMs: Long = SERVICE_CAP_MS
    ): Found? {
        // YouTube is asked one route at a time, with a short gap between attempts. Six routes
        // at once, each with its own connection, is what a throttling carrier drops; the
        // session route goes first because it is the only one that can still answer.
        val reasons = LinkedHashMap<String, String>()
        val deadline = System.currentTimeMillis() + budgetMs
        for ((index, service) in order.withIndex()) {
            val left = deadline - System.currentTimeMillis()
            if (left <= 0) break
            if (index > 0) delay(ROUTE_GAP_MS)
            ResolveTrace.take()
            val found = runCatching {
                withTimeout(minOf(capMs, deadline - System.currentTimeMillis()).coerceAtLeast(1_000L)) {
                    ask(service, page, target)
                }
            }.getOrNull()
            if (found != null) return found
            val why = shortReason(ResolveTrace.take())
            reasons[label(service)] = why.ifBlank { "no answer" }
        }
        val line = order.joinToString(" · ") { label(it) + ": " + (reasons[label(it)] ?: "not tried") }
        ResolveTrace.note("youtube: " + line.take(220))
        return null
    }

    /** What a route is called on the failure line: short enough to read on a card. */
    private fun label(service: Service): String = when (service) {
        Service.SAVEANYTHING -> "saveanything"
        Service.STUDIO -> "studio"
        Service.LISTNR_BFF -> "listnr"
        Service.QUICKSAVE -> "quicksave"
        Service.GENDOWNLOAD -> "gendownload"
        Service.TIKWM -> "tikwm"
        Service.FX -> "fxtwitter"
        Service.EMBED -> "embed"
        Service.PIN -> "pinterest"
        Service.NEWPIPE -> "newpipe"
        Service.YT_ANDROID -> "android"
        Service.YT_IOS -> "ios"
        Service.YT_VR -> "vr"
        Service.YT_PLAYER -> "player"
        Service.YT_TV -> "player-tv"
    }

    /** A note as it appears on the card: the prefix is noise there, the cause is not. */
    private fun shortReason(line: String): String = line
        .removePrefix("text ")
        .removePrefix("media ")
        .removePrefix("redirect ")
        .replace('\n', ' ')
        .take(48)

    private companion object {
        /** How long the race may run before the rest of the chain takes over. */
        const val RACE_BUDGET_MS = 9000L

        /**
         * YouTube's budget. Its routes are all cheap and run together, so the wait is the
         * fastest one, not the sum; this cap only decides when a silent chain is declared dead.
         */
        const val YOUTUBE_BUDGET_MS = 26000L

        /**
         * A YouTube route may take longer than the others: the first one opens the page that
         * mints the token, which costs a second or two on a cold start.
         */
        const val YOUTUBE_ROUTE_CAP_MS = 14000L

        /** How long a plain link waits for the session route to answer first. */
        const val SESSION_WINDOW_MS = 9000L

        /** The quiet moment between two YouTube routes. */
        const val ROUTE_GAP_MS = 1_200L

        /** The most one route may take before the race stops counting on it. */
        const val SERVICE_CAP_MS = 9000L

        /** YouTube's own player endpoint, the same one its apps call. */
        const val YT_PLAYER_URL =
            "https://www.youtube.com/youtubei/v1/player?key=AIzaSyA8eiZmM1FaDVjRy-df2KTyQ_vz_yYM39w"

        /**
         * The phone's own YouTube client, which is what a downloader should look like. It is
         * the one that answers with a single mp4 carrying its own sound, and it is a client
         * YouTube checks for a proof-of-origin token, which the app mints on the device.
         */
        val YT_ANDROID = YtClient(
            name = "ANDROID",
            number = "3",
            version = "20.10.38",
            userAgent = "com.google.android.youtube/20.10.38 (Linux; U; Android 14) gzip",
            fields = mapOf(
                "androidSdkVersion" to 34,
                "osName" to "Android",
                "osVersion" to "14"
            )
        )

        /**
         * The iPhone client. YouTube checks it for a token the same way it checks the phone
         * client, and it answers with the same shape, so it is a second attested opinion
         * rather than a different kind of answer.
         */
        val YT_IOS = YtClient(
            name = "IOS",
            number = "5",
            version = "20.10.4",
            userAgent = "com.google.ios.youtube/20.10.4 (iPhone16,2; U; CPU iOS 18_3_2 like Mac OS X;)",
            fields = mapOf(
                "deviceMake" to "Apple",
                "deviceModel" to "iPhone16,2",
                "osName" to "iPhone",
                "osVersion" to "18.3.2.22D82"
            )
        )

        /**
         * The headset client. YouTube does not ask it for a token yet, so it is the cheap
         * second opinion when the attested route is refused.
         */
        val YT_VR = YtClient(
            name = "ANDROID_VR",
            number = "28",
            version = "1.62.27",
            userAgent = "com.google.android.apps.youtube.vr.oculus/1.62.27 " +
                "(Linux; U; Android 12; en_US; Quest 3; gzip)",
            fields = mapOf(
                "deviceMake" to "Oculus",
                "deviceModel" to "Quest 3",
                "osName" to "Android",
                "osVersion" to "12",
                "androidSdkVersion" to 32
            )
        )

        /**
         * The signed-out client the open-source extractors used before the bot wall, kept as
         * a last ask of the same endpoint. It needs no token and no script.
         */
        val YT_VISION = YtClient(
            name = "VISIONOS",
            number = "101",
            version = "1.02",
            userAgent = "Mozilla/5.0 (Macintosh; Intel Mac OS X 15_7_3) AppleWebKit/605.1.15 " +
                "(KHTML, like Gecko) Version/26.0 Safari/605.1.15",
            fields = mapOf(
                "deviceMake" to "Apple",
                "deviceModel" to "RealityDevice17,1",
                "osName" to "visionOS",
                "osVersion" to "26.5.23O471"
            )
        )

        /** A second, independent ask of the same endpoint, for when the first is throttled. */
        val YT_TV = YtClient(
            name = "TVHTML5",
            number = "7",
            version = "7.20260707.07.00",
            userAgent = "Mozilla/5.0 (ChromiumStylePlatform) Cobalt/25.lts.30.1034943-gold " +
                "(unlike Gecko), Unknown_TV_Unknown_0/Unknown (Unknown, Unknown)",
            fields = emptyMap()
        )
        /** How long the pin search may take before the card says it did not find it. */
        const val SEARCH_BUDGET_MS = 5000L
        /** The services' turn, when Pinterest answered nothing for a pin it knows. */
        const val PIN_SERVICES_BUDGET_MS = 6000L
        const val MOBILE_UA =
            "Mozilla/5.0 (Linux; Android 14; Pixel 6) AppleWebKit/537.36 (KHTML, like Gecko) " +
                "Chrome/126.0.0.0 Mobile Safari/537.36"
        /** `/pin/<id>/`, the slug form `/pin/<slug>--<id>/`, and every country host. */
        val PIN_PATH = Regex("""/pin/([^/?#]+)""")
        val PIN_IT = Regex("""pin\.it/([A-Za-z0-9]+)""")

    }

    private class Found(
        val url: String,
        val title: String = "",
        val author: String = "",
        val thumbnail: String = "",
        val height: Int = 0,
        /** The sound, when the service sent it as a second file that still has to be merged. */
        val audioUrl: String? = null,
        /** The client that was asked: the media servers want the same one to fetch the file. */
        val userAgent: String? = null,
        /** YouTube links are fetched before playback; the player never opens them itself. */
        val localFirst: Boolean = false,
        /** YouTube answered with a streaming session: no link, segments fetched on the phone. */
        val sabr: Boolean = false
    )

    /** One YouTube client: the name, the version, and the headers that go with them. */
    private class YtClient(
        val name: String,
        val number: String,
        val version: String,
        val userAgent: String,
        val fields: Map<String, Any>
    ) {
        fun json(): JSONObject = JSONObject()
            .put("clientName", name)
            .put("clientVersion", version)
            .put("hl", "en")
            .put("gl", "US")
            .also { client -> fields.forEach { (key, value) -> client.put(key, value) } }
    }

    private suspend fun ask(service: Service, page: String, target: Platform): Found? = when (service) {
        Service.SAVEANYTHING -> saveanything(page, target)
        Service.STUDIO -> studio(page)
        Service.LISTNR_BFF -> listnr(page, platformName(target))
        Service.QUICKSAVE -> quicksave(page)
        Service.GENDOWNLOAD -> gendownload(page)
        Service.TIKWM -> tikwm(page)
        Service.FX -> fxtwitter(page)
        Service.EMBED -> embed(page)
        Service.PIN -> pinReference(page)?.let { pinterest(it, page, null) }
        Service.NEWPIPE -> newpipeRoute(page)
        Service.YT_ANDROID -> ytPlayer(page, YT_ANDROID, "android", attested = true, required = true)
        Service.YT_IOS -> ytPlayer(page, YT_IOS, "ios", attested = true, required = false)
        Service.YT_VR -> ytPlayer(page, YT_VR, "vr", attested = true, required = false)
        Service.YT_PLAYER -> ytPlayer(page, YT_VISION, "player", attested = false, required = false)
        Service.YT_TV -> ytPlayer(page, YT_TV, "player-tv", attested = false, required = false)
    }

    /** What the interface calls this platform. Never an id, never a caption. */
    private fun titleOf(target: Platform): String = when (target) {
        Platform.INSTAGRAM -> "instagram"
        Platform.FACEBOOK -> "facebook"
        Platform.TIKTOK -> "tiktok"
        Platform.X -> "x"
        Platform.YOUTUBE -> "youtube"
        Platform.SNAPCHAT -> "snapchat"
        Platform.PINTEREST -> "pinterest"
        Platform.TWITCH -> "twitch"
        Platform.THREADS -> "threads"
        Platform.VIMEO -> "vimeo"
        Platform.NONE -> ""
    }

    private fun platformName(target: Platform): String = when (target) {
        Platform.YOUTUBE -> "youtube"
        Platform.TIKTOK -> "tiktok"
        Platform.PINTEREST -> "pinterest"
        Platform.THREADS -> "threads"
        Platform.FACEBOOK -> "facebook"
        else -> "instagram"
    }

    /**
     * The video id, from every address shape YouTube hands out: youtu.be, watch, shorts,
     * embed, live. A link that carries none of them has nothing to fetch.
     */
    internal fun youtubeId(link: String): String? {
        val url = link.trim()
        val candidate = if (host(url) == "youtu.be") {
            url.substringAfter("youtu.be/", "")
                .substringBefore('/')
                .substringBefore('?')
                .substringBefore('#')
        } else {
            Regex("[?&]v=([A-Za-z0-9_-]{11})").find(url)?.groupValues?.get(1)
                ?: Regex("/(?:shorts|embed|live|v)/([A-Za-z0-9_-]{11})").find(url)?.groupValues?.get(1)
        }
        return candidate?.takeIf { Regex("^[A-Za-z0-9_-]{11}$").matches(it) }
    }

    /**
     * YouTube's own player API, asked by the app from the phone.
     *
     * The platform used to lean on one third-party extractor, and when that service stopped
     * answering YouTube stopped working. This route has no third party in it: the phone asks
     * YouTube, and the answer carries a progressive mp4 (video and audio in one file), which
     * is what a downloader that saves a single file needs.
     *
     * An [attested] route also carries a proof-of-origin token minted on this device. YouTube
     * now asks checked clients for one and answers "sign-in check" to a request that arrives
     * without it, which is exactly what took YouTube down before this existed.
     */
    private suspend fun ytPlayer(
        page: String,
        client: YtClient,
        tag: String,
        attested: Boolean,
        required: Boolean
    ): Found? {
        val id = youtubeId(page) ?: run {
            ResolveTrace.note("$tag: the link carries no video id")
            return null
        }
        val token = if (attested) attest?.token(id) else null
        if (required && token.isNullOrEmpty()) {
            ResolveTrace.note("$tag: no attestation token")
            return null
        }
        val visitor = if (attested) attest?.visitorData() else null
        val body = JSONObject()
            .put("context", JSONObject().put("client", client.json()))
            .put("videoId", id)
            .put("contentCheckOk", true)
            .put("racyCheckOk", true)
        if (!token.isNullOrEmpty()) {
            body.put("serviceIntegrityDimensions", JSONObject().put("poToken", token))
        }
        val headers = LinkedHashMap<String, String>()
        headers["X-YouTube-Client-Name"] = client.number
        headers["X-YouTube-Client-Version"] = client.version
        if (!visitor.isNullOrEmpty()) headers["X-Goog-Visitor-Id"] = visitor
        val res = Http.post(
            YT_PLAYER_URL + "&prettyPrint=false",
            body.toString(),
            "application/json",
            headers,
            timeoutMs = 6000,
            userAgent = client.userAgent
        ) ?: return null
        val json = runCatching { JSONObject(res) }.getOrNull() ?: return null
        val play = json.optJSONObject("playabilityStatus")
        val status = play?.optString("status").orEmpty()
        if (status != "OK") {
            val reason = ytReason(status, play?.optString("reason").orEmpty())
            // A token was attached and YouTube still refused: the network is what it does not
            // like, not the missing proof. The card has to say which of the two it is.
            val told = if (!token.isNullOrEmpty() && reason == "sign-in check") {
                "sign-in check with a token"
            } else {
                reason
            }
            ResolveTrace.note("$tag: " + told)
            return null
        }
        // The single-file list first: one download, one file, nothing to put together.
        val streaming = json.optJSONObject("streamingData")
        val formats = streaming?.optJSONArray("formats")
        val candidates = ArrayList<Pair<String, Int>>()
        if (formats != null) {
            for (i in 0 until formats.length()) {
                val item = formats.optJSONObject(i) ?: continue
                val url = item.optString("url")
                if (url.isEmpty()) continue
                if (!item.optString("mimeType").startsWith("video/mp4")) continue
                candidates.add(url to item.optInt("height", 0))
            }
        }
        val thumbnail = json.optJSONObject("videoDetails")
            ?.optJSONObject("thumbnail")
            ?.optJSONArray("thumbnails")
            ?.let { list -> if (list.length() > 0) list.optJSONObject(list.length() - 1)?.optString("url").orEmpty() else "" }
            .orEmpty()

        // The file itself is served by a different host than the player, and that host asks for
        // its own proof of origin, bound to this device rather than to the video.
        val pot = if (attested) attest?.gvsToken() else null
        fun signed(url: String): String = if (pot.isNullOrEmpty()) {
            url
        } else {
            url + (if (url.contains('?')) "&" else "?") + "pot=" + pot
        }

        // YouTube now often hands the phone the picture and the sound as two streams instead of
        // one file. When those carry a taller picture than the single file, they are worth the
        // merge: that is how 720p and 1080p became reachable at all.
        val single = candidates.maxByOrNull { it.second }
        val apart = YtStreams.adaptive(streaming)
        if (apart != null && (single == null || apart.height > single.second)) {
            val video = signed(apart.video)
            val sound = signed(apart.audio)
            if (Http.downloads(video) && Http.downloads(sound)) {
                return Found(
                    video,
                    height = apart.height,
                    thumbnail = thumbnail,
                    audioUrl = sound,
                    userAgent = client.userAgent,
                    localFirst = true
                )
            }
        }

        // Best first: the highest single file is the one worth saving.
        for ((url, height) in candidates.sortedByDescending { it.second }) {
            val whole = signed(url)
            if (Http.downloads(whole)) {
                return Found(
                    whole,
                    height = height,
                    thumbnail = thumbnail,
                    userAgent = client.userAgent,
                    localFirst = true
                )
            }
        }
        ResolveTrace.note("$tag: no mp4 offered")
        return null
    }

    /**
     * YouTube through NewPipeExtractor.
     *
     * The extractor does its own client choice and signature work, and asks this app for a
     * token when it needs one. Its answer is checked the same way every other route's is - the
     * first 64 KB have to arrive - so a link that only looks right does not win the race.
     */
    private suspend fun newpipeRoute(page: String): Found? {
        val engine = newpipe ?: run {
            ResolveTrace.note("newpipe: not available")
            return null
        }
        val pick = engine.resolve(page) ?: return null
        if (pick.sabr) {
            // A streaming session: the segments are fetched on the phone, so there is no link
            // here to prove with a ranged request. The fetch itself is the proof.
            return Found("", height = pick.height, sabr = true, localFirst = true)
        }
        if (!Http.downloads(pick.video)) {
            ResolveTrace.note("newpipe: picture refused")
            return null
        }
        val sound = pick.audio
        if (sound != null && !Http.downloads(sound)) {
            ResolveTrace.note("newpipe: sound refused")
            return null
        }
        return Found(pick.video, height = pick.height, audioUrl = sound, localFirst = true)
    }

    /** What YouTube's refusal means, in the few words that fit on the card. */
    private fun ytReason(status: String, reason: String): String = when {
        status == "LOGIN_REQUIRED" && reason.contains("bot", ignoreCase = true) -> "sign-in check"
        status == "LOGIN_REQUIRED" -> "sign-in required"
        status.startsWith("AGE") -> "age check"
        status == "UNPLAYABLE" || status == "ERROR" -> "unavailable"
        status.isBlank() -> "no answer"
        else -> status.lowercase()
    }

    /**
     * A pin's file, from Pinterest's own answers.
     *
     * Two kinds of pin id are in circulation. The numeric id is the one Pinterest's web
     * endpoint still understands, and one call returns the pin with its video_list; a link
     * shared out of the app lands on one (pin.it redirects to /pin/<number>/sent/). The other
     * kind is the opaque token (`e1_AfqPShz…`) that Pinterest's search feed hands out, and
     * every endpoint that takes a pin id answers "Pin not found" for it while logged out -
     * the pin page, the resource call, related pins, comments and oEmbed all refuse. The
     * search feed is the one surface that still answers, so an opaque pin is found by its own
     * title, when the text that came with the link carries one, and the result is matched on
     * the id from the link rather than on the order it comes back in.
     */
    private suspend fun pinterest(pin: PinRef, page: String, query: String?): Found? {
        if (pin.numeric) {
            val data = pinData(pin.id)
            if (data != null) {
                val file = pinFound(data)
                if (file != null) return file
                ResolveTrace.note("pinterest: pin " + pin.id + " answered without a playable file")
            } else {
                ResolveTrace.note("pinterest: no JSON for pin " + pin.id)
            }
            // The pin's own page names the same files in its markup, so a pin the JSON endpoint
            // will not talk about still has a second way to be read.
            return pinFromPage(page)
        }
        if (query.isNullOrBlank()) {
            ResolveTrace.note("pinterest: new-style pin id, and no title came with the link")
            return null
        }
        val data = pinBySearch(query, pin.id) ?: run {
            ResolveTrace.note("pinterest: pin " + pin.id.take(14) + " is not in the search feed")
            return null
        }
        return pinFound(data)
    }

    /**
     * The search feed, asked for the pin's title.
     *
     * It answers while logged out, a handful of pins a page, and the pin that was shared is
     * matched on the id from the link rather than on the order it comes back in. A page that
     * does not carry it is followed with the bookmark the answer hands back; when the whole
     * title ranks nothing, the first words of it are asked once more, which is how a long
     * title with a lot of punctuation still finds its pin. The whole search is capped so a
     * pin that is not there fails in seconds instead of holding the card.
     */
    private fun pinBySearch(query: String, id: String): JSONObject? {
        val deadline = System.currentTimeMillis() + SEARCH_BUDGET_MS
        for (text in pinQueries(query)) {
            var bookmark = ""
            var page = 0
            while (page < 3 && System.currentTimeMillis() < deadline) {
                val answer = pinSearchPage(text, bookmark) ?: break
                val results = answer.first
                for (i in 0 until results.length()) {
                    val pin = results.optJSONObject(i) ?: continue
                    if (pin.optString("id") == id) return pin
                }
                if (answer.second.isEmpty()) break
                bookmark = answer.second
                page++
            }
        }
        return null
    }

    /** The title, and its first words: a long title sometimes ranks nothing at all. */
    private fun pinQueries(query: String): List<String> {
        val words = query.split(' ').filter { it.isNotBlank() }
        val short = words.take(6).joinToString(" ")
        return if (short.length >= 8 && short != query) listOf(query, short) else listOf(query)
    }

    /** One page of the pin search: its results and the bookmark that follows them. */
    private fun pinSearchPage(query: String, bookmark: String): Pair<JSONArray, String>? {
        val options = JSONObject()
            .put("query", query)
            .put("scope", "pins")
            .put("bookmarks", JSONArray().put(bookmark))
        val data = JSONObject().put("options", options).put("context", JSONObject())
        val url = "https://www.pinterest.com/resource/BaseSearchResource/get/".toHttpUrl().newBuilder()
            .addQueryParameter("data", data.toString())
            .addQueryParameter("source_url", "/search/pins/?q=" + query)
            .build()
        val body = Http.text(
            url.toString(),
            timeoutMs = 5000,
            headers = mapOf("X-Pinterest-PWS-Handler" to "www/search/pins.js")
        ) ?: return null
        val response = runCatching { JSONObject(body).optJSONObject("resource_response") }.getOrNull() ?: return null
        val results = response.optJSONObject("data")?.optJSONArray("results") ?: return null
        return results to response.optString("bookmark")
    }

    /** The words a share carried besides the link: the pin's own title, when the app sent one. */
    internal fun pinQuery(shareText: String?, link: String): String? {
        shareText?.let { cleanShareText(it) }?.let { return it }
        // Some addresses carry the title themselves: /pin/a-funny-cat--<id>/.
        val segment = PIN_PATH.find(link)?.groupValues?.get(1).orEmpty()
        if (!segment.contains("--")) return null
        val slug = segment.substringBeforeLast("--").replace('-', ' ').trim()
        return slug.takeIf { it.length >= 8 && it.count { c -> c == ' ' } >= 1 }?.take(120)
    }

    private fun cleanShareText(text: String): String? {
        var words = Regex("""https?://\S+""").replace(text, " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
        for (prefix in listOf(
            "Check out this Pin on Pinterest",
            "I found this Pin on Pinterest",
            "Check out this Pin",
            "Pin on Pinterest"
        )) {
            if (words.startsWith(prefix, ignoreCase = true)) {
                words = words.drop(prefix.length).trim().trimStart(':', '-', '|').trim()
            }
        }
        words = words.trim('.', ',', ':', ';', '-', '|', '"', '\'', '/')
        // A share that carries only the address, or the share sheet's own sentence, has
        // nothing in it that could find a pin.
        return words.takeIf { it.length >= 8 && it.count { c -> c == ' ' } >= 1 }?.take(120)
    }

    /** A pin's id and which kind it is: Pinterest only answers the numeric ones by id now. */
    internal class PinRef(val id: String, val numeric: Boolean)

    /** The id in the address, except for a pin.it short link, which has to land first. */
    private fun pinReference(link: String): PinRef? {
        pinFrom(link)?.let { return it }
        val code = PIN_IT.find(link)?.groupValues?.get(1) ?: return null
        val landed = Http.finalUrl("https://api.pinterest.com/url_shortener/$code/redirect/")
            ?: Http.finalUrl("https://pin.it/$code")
            ?: return null
        pinFrom(landed)?.let { return it }
        // The landing page sometimes carries no /pin/<id> (a login wall, an expired invite).
        // The redirect that got us there still names it in its Location header.
        val location = Http.location("https://api.pinterest.com/url_shortener/$code/redirect/")
        ResolveTrace.note("pinterest: landing " + ResolveTrace.host(landed) + " had no pin id, Location " + (location ?: "none"))
        return location?.let { pinFrom(it) }
    }

    /** `/pin/<id>/`, `/pin/<slug>--<id>/`, or the same under a country host. */
    internal fun pinFrom(link: String): PinRef? {
        val segment = PIN_PATH.find(link)?.groupValues?.get(1) ?: return null
        val forms = listOf(segment.substringAfterLast("--"), segment).distinct()
        for (form in forms) {
            when {
                form.length in 6..25 && form.all { it.isDigit() } -> return PinRef(form, numeric = true)
                // `e1_AfqPShz…`: forty-odd characters of url-safe base64, the id Pinterest's
                // search feed hands out, and the one nothing answers by id while logged out.
                form.length >= 20 && form.all { it.isLetterOrDigit() || it == '_' || it == '-' } ->
                    return PinRef(form, numeric = false)
            }
        }
        return null
    }

    private fun pinData(id: String): JSONObject? {
        val query = "{\"options\":{\"id\":\"$id\",\"field_set_key\":\"unauth_react_main_pin\"}}"
        val url = "https://www.pinterest.com/resource/PinResource/get/".toHttpUrl().newBuilder()
            .addQueryParameter("data", query)
            .build()
        val body = Http.text(
            url.toString(),
            timeoutMs = 6000,
            headers = mapOf("X-Pinterest-PWS-Handler" to "www/[username].js")
        ) ?: return null
        return runCatching {
            JSONObject(body).optJSONObject("resource_response")?.optJSONObject("data")
        }.getOrNull()
    }

    /** The file in a pin's answer: the direct mp4 first, then the mp4 beside the HLS hash. */
    private fun pinFound(data: JSONObject): Found? {
        // A pin that embeds YouTube or Vimeo has no file of its own to fetch.
        if (isExternalEmbed(data)) return null
        val (mp4, hls) = pinVideoUrls(data)
        // 720p first: the V_EXP tiers are the same video at lower quality.
        val files = LinkedHashSet<String>()
        files += mp4.filter { it.contains("/720p/") || it.contains("_720w") }
        files += mp4
        for (url in hls) files += hlsToMp4(url)
        val candidates = av1Last(files)
        if (candidates.isEmpty()) {
            ResolveTrace.note("pinterest: the answer carries no video address")
            return null
        }
        val thumbnail = pinThumbnail(data)
        for (url in candidates) {
            if (Http.downloads(url)) return Found(url, thumbnail = thumbnail)
        }
        ResolveTrace.note("pinterest: " + candidates.size + " addresses, none played")
        return null
    }

    /** The poster the answer already carries, so the card has a picture before the fetch. */
    private fun pinThumbnail(data: JSONObject): String {
        data.optJSONObject("images")?.optJSONObject("orig")?.optString("url")?.let {
            if (it.isNotEmpty()) return it
        }
        val list = data.optJSONObject("videos")?.optJSONObject("video_list") ?: return ""
        for (key in list.keys()) {
            val url = list.optJSONObject(key)?.optString("thumbnail").orEmpty()
            if (url.isNotEmpty()) return url
        }
        return ""
    }

    /**
     * AV1 addresses last: the file downloads, but the phone's player may not decode it, and a
     * video that saves and then shows nothing is worse than the h264 copy one address over.
     */
    internal fun av1Last(files: Collection<String>): List<String> {
        val all = files.distinct()
        return all.filterNot { it.contains("av1", ignoreCase = true) } +
            all.filter { it.contains("av1", ignoreCase = true) }
    }

    /**
     * The files a pin's own page names in its markup.
     *
     * The page is still rendered for a numeric pin while logged out, and its payload carries
     * the same v1.pinimg.com addresses the JSON endpoint does. Reading them out of the page is
     * the second opinion for a pin whose JSON answer is refused.
     */
    private fun pinFromPage(page: String): Found? {
        val html = Http.text(page, timeoutMs = 6000, userAgent = MOBILE_UA) ?: return null
        val flat = unescapeJson(html)
        val urls = Regex("""https://v1\.pinimg\.com/videos/[^"'\\\s]+\.(?:mp4|m3u8)""")
            .findAll(flat)
            .map { it.value }
            .distinct()
            .toList()
        if (urls.isEmpty()) {
            ResolveTrace.note("pinterest: the page names no video file")
            return null
        }
        val mp4 = urls.filter { it.endsWith(".mp4") }
        val files = LinkedHashSet<String>()
        files += mp4.filter { it.contains("/720p/") || it.contains("_720w") }
        files += mp4
        for (url in urls.filter { it.endsWith(".m3u8") }) files += hlsToMp4(url)
        val candidates = av1Last(files)
        for (url in candidates) {
            if (Http.downloads(url)) return Found(url)
        }
        return null
    }

    /** A pin keeps its video on the pin itself, or, for an Idea Pin, in its pages. */
    private fun pinVideoUrls(data: JSONObject): Pair<List<String>, List<String>> {
        val mp4 = LinkedHashSet<String>()
        val hls = LinkedHashSet<String>()

        fun scan(list: JSONObject?) {
            if (list == null) return
            for (key in list.keys()) {
                val url = list.optJSONObject(key)?.optString("url").orEmpty()
                when {
                    url.endsWith(".mp4") -> mp4.add(url)
                    url.endsWith(".m3u8") -> hls.add(url)
                }
            }
        }

        scan(data.optJSONObject("videos")?.optJSONObject("video_list"))
        val pages = data.optJSONObject("story_pin_data")?.optJSONArray("pages")
        if (pages != null) {
            for (i in 0 until pages.length()) {
                val blocks = pages.optJSONObject(i)?.optJSONArray("blocks") ?: continue
                for (j in 0 until blocks.length()) {
                    scan(blocks.optJSONObject(j)?.optJSONObject("video")?.optJSONObject("video_list"))
                }
            }
        }
        return mp4.toList() to hls.toList()
    }

    /**
     * HLS-only pins: the same hash is served as a progressive file one path over.
     *
     * Most pins answer at /videos/iht/expMp4/<path>/<hash>_<width>w.mp4. The rest refuse that
     * path at every width and answer at /videos/mc/720p/<path>/<hash>.mp4 instead, so both
     * shapes are offered and the first one that plays wins.
     */
    internal fun hlsToMp4(m3u8: String): List<String> {
        val out = LinkedHashSet<String>()
        if (m3u8.contains("/videos/iht/hls/")) {
            val base = m3u8.replace("/videos/iht/hls/", "/videos/iht/expMp4/").removeSuffix(".m3u8")
            for (width in listOf("_720w", "_540w", "_360w", "_240w")) out += base + width + ".mp4"
            out += m3u8.replace("/videos/iht/hls/", "/videos/mc/720p/").removeSuffix(".m3u8") + ".mp4"
        }
        if (m3u8.contains("/videos/mc/hls/")) {
            out += m3u8.replace("/videos/mc/hls/", "/videos/mc/720p/").removeSuffix(".m3u8") + ".mp4"
        }
        return out.toList()
    }

    /** `domain` says where the pin came from; an embed is a YouTube or Vimeo player. */
    private fun isExternalEmbed(data: JSONObject): Boolean {
        val domain = data.optString("domain")
        val embed = data.optJSONObject("embed")?.optString("src").orEmpty()
        return embed.isNotEmpty() && domain.isNotEmpty() &&
            !domain.equals("Uploaded by user", ignoreCase = true)
    }

    /** Instagram and Twitch hand back the raw CDN; Pinterest hands back a dead tunnel. */
    private fun saveanything(page: String, target: Platform): Found? {
        val body = "{\"q\":\"" + page + "\",\"t\":\"media\",\"lang\":\"en\",\"v\":\"v2\"}"
        val res = Http.post(
            "https://saveanything.app/api/search",
            body,
            "application/json",
            mapOf("Origin" to "https://saveanything.app", "Referer" to "https://saveanything.app/"),
            timeoutMs = 2500
        ) ?: return null
        val json = JSONObject(res)
        if (json.optString("status") != "ok") return null
        val media = json.optJSONArray("media") ?: return null
        val candidates = ArrayList<Pair<String, String>>(media.length())
        for (i in media.length() - 1 downTo 0) {
            val item = media.optJSONObject(i) ?: continue
            val raw = item.optString("cdnUrl").ifEmpty { item.optString("url") }
            if (raw.isEmpty()) continue
            val url = if (target == Platform.PINTEREST && !raw.startsWith("http")) {
                "https://saveanything.app" + raw
            } else {
                raw
            }
            candidates.add(url to item.optString("thumb"))
        }
        // Instagram returns the same file from several CDN hosts; scontent.cdninstagram.com
        // is the one that answers fastest, so it is tried before the rest.
        val ordered = candidates.filter { it.first.contains("scontent.cdninstagram.com") } +
            candidates.filter { !it.first.contains("scontent.cdninstagram.com") }
        for ((url, thumb) in ordered) {
            if (!Http.downloads(url)) continue
            return Found(url, thumbnail = thumb)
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
            timeoutMs = 4000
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
            timeoutMs = 6000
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
        val body = Http.text(url, timeoutMs = 11000) ?: return null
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

/**
 * One warm OkHttp client for the whole extraction layer: a single connection pool, HTTP/2
 * where the host offers it, and a preconnect to the fastest service at launch so the
 * first call does not pay for a handshake.
 */
internal object Http {

    private const val UA =
        "Mozilla/5.0 (Linux; Android 14; Pixel 6) AppleWebKit/537.36 (KHTML, like Gecko) " +
            "Chrome/126.0.0.0 Mobile Safari/537.36"

    val client: okhttp3.OkHttpClient by lazy {
        okhttp3.OkHttpClient.Builder()
            .connectTimeout(8, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(20, java.util.concurrent.TimeUnit.SECONDS)
            .retryOnConnectionFailure(false)
            // Keeps the address behind each host, so a refused media link can say whether the
            // player request and the file request left from different families.
            .eventListener(NetTrace.listener)
            .build()
    }

    /**
     * The YouTube path's own client: two connections at most, reused between requests.
     *
     * A carrier that inspects or throttles can drop a flow that opens many connections at
     * once, so this path asks for one thing at a time over a small pool instead.
     */
    val youtube: okhttp3.OkHttpClient by lazy {
        client.newBuilder()
            .connectionPool(okhttp3.ConnectionPool(2, 30, java.util.concurrent.TimeUnit.SECONDS))
            .build()
    }

    private val mediaClients = java.util.concurrent.ConcurrentHashMap<Int, okhttp3.OkHttpClient>()

    /**
     * The same client, reaching one address family only.
     *
     * YouTube signs a media link for the address that asked for it. A carrier can hand the
     * player request an IPv4 address and the next connection an IPv6 one, and then the link is
     * refused. Pinning the lookup to the family the player request used keeps them the same.
     */
    fun mediaClient(family: Int?): okhttp3.OkHttpClient {
        if (family == null) return client
        return mediaClients.getOrPut(family) {
            client.newBuilder().dns(FamilyDns(family)).build()
        }
    }

    private class FamilyDns(private val family: Int) : okhttp3.Dns {
        override fun lookup(hostname: String): List<java.net.InetAddress> {
            val all = okhttp3.Dns.SYSTEM.lookup(hostname)
            val same = all.filter { (it is java.net.Inet6Address) == (family == 6) }
            return same.ifEmpty { all }
        }
    }

    /** A media request the caller owns and must close, on the family the link was signed for. */
    fun stream(url: String, userAgent: String?, family: Int?): okhttp3.Response? = runCatching {
        val request = okhttp3.Request.Builder()
            .url(url)
            .header("User-Agent", userAgent?.takeIf { it.isNotEmpty() } ?: UA)
            .build()
        mediaClient(family).newCall(request).execute()
    }.onFailure { ResolveTrace.note("media " + ResolveTrace.host(url) + " " + ResolveTrace.why(it)) }.getOrNull()

    /** Opens the TLS connection to saveanything before it is needed. */
    fun warm() {
        runCatching {
            val request = okhttp3.Request.Builder()
                .url("https://saveanything.app/")
                .head()
                .build()
            client.newCall(request).enqueue(object : okhttp3.Callback {
                override fun onFailure(call: okhttp3.Call, e: java.io.IOException) = Unit
                override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) {
                    response.close()
                }
            })
        }
    }

    fun text(
        url: String,
        timeoutMs: Int,
        userAgent: String = UA,
        headers: Map<String, String> = emptyMap()
    ): String? = runCatching {
        val builder = okhttp3.Request.Builder().url(url)
        headers.forEach { (key, value) -> builder.header(key, value) }
        val request = builder
            .header("User-Agent", userAgent)
            .header("Accept", "application/json,text/html")
            .get()
            .build()
        val call = client.newCall(request)
        call.timeout().timeout(timeoutMs.toLong(), java.util.concurrent.TimeUnit.MILLISECONDS)
        call.execute().use { response ->
            if (!response.isSuccessful) {
                ResolveTrace.note("text " + ResolveTrace.host(url) + " HTTP " + response.code)
                return null
            }
            response.body?.string()
        }
    }.onFailure { ResolveTrace.note("text " + ResolveTrace.host(url) + " " + ResolveTrace.why(it)) }.getOrNull()

    /** Where a call points, without following it: the Location header, or null. */
    fun location(url: String, timeoutMs: Int = 8000): String? = runCatching {
        val client = okhttp3.OkHttpClient.Builder()
            .followRedirects(false)
            .followSslRedirects(false)
            .connectTimeout(8, java.util.concurrent.TimeUnit.SECONDS)
            .build()
        val request = okhttp3.Request.Builder().url(url).header("User-Agent", UA).get().build()
        client.newCall(request).execute().use { response -> response.header("Location") }
    }.onFailure { ResolveTrace.note("location " + ResolveTrace.host(url) + " " + ResolveTrace.why(it)) }.getOrNull()

    /** Follows a short link's redirects and says where it landed, without reading the body. */
    fun finalUrl(url: String, timeoutMs: Int = 8000): String? = runCatching {
        val request = okhttp3.Request.Builder()
            .url(url)
            .header("User-Agent", UA)
            .head()
            .build()
        val call = client.newCall(request)
        call.timeout().timeout(timeoutMs.toLong(), java.util.concurrent.TimeUnit.MILLISECONDS)
        call.execute().use { response -> response.request.url.toString() }
    }.onFailure { ResolveTrace.note("redirect " + ResolveTrace.host(url) + " " + ResolveTrace.why(it)) }.getOrNull()

    fun post(
        url: String,
        body: String,
        contentType: String,
        extra: Map<String, String>,
        timeoutMs: Int,
        userAgent: String = UA
    ): String? = runCatching {
        val builder = okhttp3.Request.Builder().url(url)
        extra.forEach { (key, value) -> builder.header(key, value) }
        builder.header("User-Agent", userAgent)
        val request = builder
            .post(okhttp3.RequestBody.create(contentType.toMediaTypeOrNull(), body))
            .build()
        val call = client.newCall(request)
        call.timeout().timeout(timeoutMs.toLong(), java.util.concurrent.TimeUnit.MILLISECONDS)
        call.execute().use { response ->
            if (!response.isSuccessful) {
                ResolveTrace.note("text " + ResolveTrace.host(url) + " HTTP " + response.code)
                return null
            }
            response.body?.string()
        }
    }.onFailure { ResolveTrace.note("text " + ResolveTrace.host(url) + " " + ResolveTrace.why(it)) }.getOrNull()

    /**
     * A candidate URL is only usable if it starts downloading and the first kilobyte is a
     * real container, not a page that merely claims to be video.
     */
    fun downloads(url: String): Boolean = runCatching {
        val request = okhttp3.Request.Builder()
            .url(url)
            .header("User-Agent", UA)
            // Sixty-four kilobytes, not one: a link that answers with a kilobyte and then
            // refuses the rest is exactly the failure this check exists to catch.
            .header("Range", "bytes=0-65535")
            .get()
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                ResolveTrace.note("media " + ResolveTrace.host(url) + " HTTP " + response.code)
                return false
            }
            val type = response.header("Content-Type") ?: ""
            val looksLikeMedia = type.startsWith("video/") || type.startsWith("audio/") ||
                type.startsWith("application/octet-stream")
            if (!looksLikeMedia) {
                ResolveTrace.note("media " + ResolveTrace.host(url) + " is " + type.take(30) + ", not video")
                return false
            }
            val head = ByteArray(65536)
            var read = 0
            response.body?.byteStream()?.use { stream ->
                while (read < head.size) {
                    val got = stream.read(head, read, head.size - read)
                    if (got <= 0) break
                    read += got
                }
            }
            hasMediaHeader(head, read)
        }
    }.getOrDefault(false)

    private fun hasMediaHeader(bytes: ByteArray, read: Int): Boolean {
        if (read < 12) return false
        if (String(bytes, 4, 4, Charsets.US_ASCII) == "ftyp") return true
        if (bytes[0] == 0x1A.toByte() && bytes[1] == 0x45.toByte() &&
            bytes[2] == 0xDF.toByte() && bytes[3] == 0xA3.toByte()
        ) {
            return true
        }
        if (bytes[0] == 0x47.toByte()) return true
        if (bytes[0] == 0x49.toByte() && bytes[1] == 0x44.toByte() && bytes[2] == 0x33.toByte()) return true
        return bytes[0] == 0xFF.toByte() && (bytes[1].toInt() and 0xE0) == 0xE0
    }
}
