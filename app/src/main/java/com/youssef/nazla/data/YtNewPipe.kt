package com.youssef.nazla.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.downloader.CancellableCall
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.localization.ContentCountry
import org.schabi.newpipe.extractor.localization.Localization
import org.schabi.newpipe.extractor.services.youtube.YoutubePoTokenResult
import org.schabi.newpipe.extractor.services.youtube.sabr.YoutubeSabrInfo
import org.schabi.newpipe.extractor.stream.Stream
import org.schabi.newpipe.extractor.stream.StreamInfo
import java.util.concurrent.atomic.AtomicBoolean

/**
 * YouTube through NewPipeExtractor.
 *
 * The extractor brings years of work on YouTube's clients, its own signature and throttling
 * handling, and a shape of answer this app already knows how to save: picture and sound apart,
 * or one file when YouTube offers it. It asks for a proof-of-origin token the same way this app
 * already mints one, so the token made on the phone is handed to it rather than to nobody.
 *
 * Every request it makes goes through this app's HTTP client, and nothing about it is off the
 * device.
 */
class YtNewPipe(private val tokens: YtPoToken?) {

    data class Pick(
        val video: String,
        val height: Int,
        val audio: String?,
        /** True when YouTube sent a streaming session instead of file addresses. */
        val sabr: Boolean = false
    )

    private val started = AtomicBoolean(false)

    suspend fun resolve(page: String): Pick? = withContext(Dispatchers.IO) {
        start()
        val info = try {
            StreamInfo.getInfo(ServiceList.YouTube, page)
        } catch (error: Throwable) {
            ResolveTrace.note("newpipe: " + ResolveTrace.why(error))
            return@withContext null
        }
        // YouTube's newer answers carry a streaming session and no per-format addresses. When
        // one is attached, the addresses below are empty by design and the segments are what
        // this app has to fetch.
        val sessionStreams = info.videoOnlyStreams + info.videoStreams
        val session = sessionStreams.firstOrNull {
            runCatching { it.deliveryMethodInfo }.getOrNull() is YoutubeSabrInfo
        }
        if (session != null) {
            val height = sessionStreams.maxOfOrNull { it.itagItem?.height ?: 0 } ?: 0
            ResolveTrace.note("newpipe: streaming session, " + height + "p")
            return@withContext Pick("", height, null, sabr = true)
        }
        ResolveTrace.note("newpipe: no session offered")

        val sound = info.audioStreams
            .filter { it.format?.mimeType?.startsWith("audio/mp4") == true }
            .maxByOrNull { it.itagItem?.bitrate ?: 0 }
        // H.264 first: it is the one codec every phone decodes. A taller AV1 stream would
        // open in the player and show nothing.
        val picture = info.videoOnlyStreams
            .filter { it.format?.mimeType?.startsWith("video/mp4") == true }
            .maxByOrNull { (it.itagItem?.height ?: 0) - codecRank(it) * 10000 }
        if (picture != null && sound != null) {
            val videoUrl = address(picture)
            val audioUrl = address(sound)
            if (videoUrl != null && audioUrl != null) {
                return@withContext Pick(videoUrl, picture.itagItem?.height ?: 0, audioUrl)
            }
        }
        // One file that carries its own sound is still the simpler answer when it exists.
        val whole = info.videoStreams
            .filter { it.format?.mimeType?.startsWith("video/mp4") == true }
            .maxByOrNull { it.itagItem?.height ?: 0 }
        if (whole != null) {
            val single = address(whole)
            if (single != null) {
                return@withContext Pick(single, whole.itagItem?.height ?: 0, null)
            }
        }
        ResolveTrace.note("newpipe: no mp4 offered")
        null
    }

    /** 0 for the codec every phone decodes, higher for the ones some phones cannot. */
    private fun codecRank(stream: Stream): Int {
        val codec = runCatching { stream.itagItem?.codec.orEmpty().lowercase() }.getOrDefault("")
        return when {
            codec.startsWith("avc") -> 0
            codec.startsWith("vp9") || codec.startsWith("vp09") -> 1
            codec.startsWith("av01") || codec.startsWith("av1") -> 2
            codec.isEmpty() -> 1
            else -> 3
        }
    }

    /** The address of a stream, which the extractor may only work out when asked for it. */
    private fun address(stream: Stream): String? {
        val direct = runCatching { stream.url }.getOrNull()
        if (!direct.isNullOrEmpty()) return direct
        return runCatching { stream.content }.getOrNull()?.takeIf { it.isNotEmpty() }
    }

    /** NewPipe is a static library: it is set up once, with this app's client and tokens. */
    private fun start() {
        if (!started.compareAndSet(false, true)) return
        runCatching {
            NewPipe.init(Bridge(), Localization("en", "US"), ContentCountry("US"))
        }.onFailure { ResolveTrace.note("newpipe: init " + ResolveTrace.why(it)) }

        // The engine's default player client is visionOS, and that client is never answered
        // with a streaming session - only mweb is. Without this line the session route can
        // never find one, and every video falls back to a link that YouTube refuses.
        runCatching { NewPipe.setYoutubePlayerClient("mweb") }
            .onFailure { ResolveTrace.note("newpipe: client " + ResolveTrace.why(it)) }

        val minter = tokens ?: return
        // The extractor asks for a proof of origin by video id and gets back what it needs:
        // who is asking, the client version, and the token itself. The token is made on the
        // phone, in the same place this app has always made one.
        runCatching {
            NewPipe.setYoutubePoTokenResolver { videoId ->
                runCatching {
                    runBlocking {
                        val visitor = minter.visitorData()
                        val player = minter.token(videoId)
                        if (visitor == null || player == null) {
                            null
                        } else {
                            YoutubePoTokenResult(visitor, minter.clientVersion(), player)
                        }
                    }
                }.getOrNull()
            }
        }.onFailure { ResolveTrace.note("newpipe: token " + ResolveTrace.why(it)) }
    }

    /** Every request the extractor makes, through the client the rest of the app uses. */
    private class Bridge : Downloader() {
        override fun execute(request: Request): Response {
            Http.youtube.newCall(built(request)).execute().use { response ->
                return answer(response)
            }
        }

        /**
         * The engine also has an asynchronous door. This app's work is already off the main
         * thread, so the answer is made right here and handed back the same way.
         */
        override fun executeAsync(
            request: Request,
            callback: Downloader.AsyncCallback
        ): CancellableCall {
            val call = Http.youtube.newCall(built(request))
            val handle = CancellableCall(call)
            try {
                call.execute().use { response -> callback.onSuccess(answer(response)) }
            } catch (error: Exception) {
                callback.onError(error)
            } finally {
                runCatching { handle.setFinished() }
            }
            return handle
        }

        private fun built(request: Request): okhttp3.Request {
            val builder = okhttp3.Request.Builder().url(request.url())
            request.headers()?.forEach { (name, values) ->
                values.forEach { value -> builder.addHeader(name, value) }
            }
            val data = request.dataToSend()
            return when (request.httpMethod().uppercase()) {
                "HEAD" -> builder.head().build()
                "POST" -> builder.post(
                    okhttp3.RequestBody.create(null, data ?: ByteArray(0))
                ).build()
                else -> builder.get().build()
            }
        }

        /**
         * The body is read once, as bytes: the streaming session's answers are binary and are
         * parsed from those bytes, while everything else reads the same bytes as text.
         */
        private fun answer(response: okhttp3.Response): Response {
            val bytes = response.body?.bytes() ?: ByteArray(0)
            return Response(
                response.code,
                response.message,
                response.headers.toMultimap(),
                String(bytes, Charsets.UTF_8),
                bytes,
                response.request.url.toString()
            )
        }
    }
}
