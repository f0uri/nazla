package com.youssef.nazla.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.services.youtube.sabr.YoutubeSabrInfo
import org.schabi.newpipe.extractor.services.youtube.sabr.YoutubeSabrRequest
import org.schabi.newpipe.extractor.services.youtube.sabr.YoutubeSabrSession
import org.schabi.newpipe.extractor.stream.StreamInfo
import java.io.File
import java.io.FileOutputStream

/**
 * YouTube's streaming session, fetched on the phone.
 *
 * YouTube stopped handing out one address per stream for a growing share of videos: the answer
 * carries a streaming session instead, and the media comes back as numbered segments in reply to
 * the positions a player asks for. There is no link to save and no link to hand to the player.
 *
 * So this fetches the picture and the sound the way a player would - ask for a position, keep the
 * segments that come back, move the position forward - writes both into files, and leaves the
 * merge to the step that already does it. Everything stays on the device.
 */
internal object YtSabr {

    /** What came back: the picture's height, and the bytes written for both files. */
    data class Done(val height: Int, val bytes: Long)

    suspend fun fetch(
        page: String,
        picture: File,
        sound: File?,
        wantedHeight: Int,
        poToken: ByteArray?,
        onProgress: (Long, Long) -> Unit = { _, _ -> }
    ): Done? = withContext(Dispatchers.IO) {
        val info = try {
            StreamInfo.getInfo(ServiceList.YouTube, page)
        } catch (error: Throwable) {
            ResolveTrace.note("sabr: " + ResolveTrace.why(error))
            return@withContext null
        }
        val session = attached(info) ?: run {
            ResolveTrace.note("sabr: no session offered")
            return@withContext null
        }
        @Suppress("UNCHECKED_CAST")
        val formats = runCatching {
            session.formats as List<YoutubeSabrInfo.Format>
        }.getOrNull().orEmpty()
        // H.264 first: it is the one codec every phone decodes. YouTube also serves AV1 and
        // VP9 here, and a phone without that decoder opens the file and shows nothing at all.
        val pictures = formats
            .filter { it.isVideo && it.mimeType.orEmpty().startsWith("video/mp4") }
            .sortedBy { rank(it) }
        val pictureFormat = pictures
            .let { list ->
                list.filter { it.height in 1..wantedHeight }.minByOrNull { rank(it) * 10000 + (wantedHeight - it.height) }
                    ?: list.minByOrNull { rank(it) * 10000 - it.height }
            } ?: run {
            ResolveTrace.note("sabr: no picture format")
            return@withContext null
        }
        val soundFormat = if (sound == null) {
            null
        } else {
            formats
                .filter { it.isAudio && it.mimeType.orEmpty().startsWith("audio/mp4") }
                .maxByOrNull { it.bitrate }
                ?: formats.filter { it.isAudio }.maxByOrNull { it.bitrate }
        }
        if (sound != null && soundFormat == null) {
            ResolveTrace.note("sabr: no sound format")
            return@withContext null
        }

        val expected = pictureFormat.contentLength.coerceAtLeast(0L) +
            (soundFormat?.contentLength ?: 0L)
        var moved = 0L
        fun step(add: Long) {
            moved += add
            onProgress(moved, expected)
        }

        val pictureBytes = pull(session, pictureFormat, picture, poToken) { step(it) }
        if (pictureBytes <= 0L) {
            ResolveTrace.note("sabr: picture empty")
            return@withContext null
        }
        if (!playable(picture)) {
            ResolveTrace.note("sabr: picture is not a video file")
            return@withContext null
        }
        if (sound != null && soundFormat != null) {
            val soundBytes = pull(session, soundFormat, sound, poToken) { step(it) }
            if (soundBytes <= 0L) {
                ResolveTrace.note("sabr: sound empty")
                return@withContext null
            }
        }
        Done(pictureFormat.height, moved)
    }

    /** A file the phone can open: a real mp4 header, and enough bytes to be a picture. */
    fun playable(file: File): Boolean = runCatching {
        if (!file.exists() || file.length() < 100_000L) return false
        val head = ByteArray(12)
        file.inputStream().use { it.read(head) }
        String(head, 4, 4, Charsets.US_ASCII) == "ftyp"
    }.getOrDefault(false)

    /** How willing this app is to hand a codec to the phone: 0 is the safest. */
    private fun rank(format: YoutubeSabrInfo.Format): Int {
        val codec = runCatching { format.toItagItem().codec.orEmpty().lowercase() }.getOrDefault("")
        return when {
            codec.startsWith("avc") -> 0
            codec.startsWith("vp9") || codec.startsWith("vp09") -> 1
            codec.startsWith("av01") || codec.startsWith("av1") -> 2
            codec.isEmpty() -> 1
            else -> 3
        }
    }

    /** The session YouTube attached to one of the video's streams, if it sent one at all. */
    private fun attached(info: StreamInfo): YoutubeSabrInfo? {
        val streams = runCatching { info.videoOnlyStreams }.getOrNull().orEmpty() +
            runCatching { info.videoStreams }.getOrNull().orEmpty()
        for (stream in streams) {
            val attached = runCatching { stream.deliveryMethodInfo }.getOrNull()
            if (attached is YoutubeSabrInfo) return attached
        }
        return null
    }

    /**
     * One format, asked for position by position until the whole length is on disk.
     *
     * The session answers with segments in order; each one is written as it arrives. The position
     * moves by the share of the file that has been written, so a slow answer asks again where the
     * file actually ends instead of where a guess says it should.
     */
    private fun pull(
        info: YoutubeSabrInfo,
        format: YoutubeSabrInfo.Format,
        into: File,
        poToken: ByteArray?,
        onBytes: (Long) -> Unit
    ): Long {
        val length = format.contentLength.coerceAtLeast(0L)
        val duration = format.approxDurationMs.coerceAtLeast(1L)
        val session = YoutubeSabrSession(info)
        // The token the extractor already asked this app for is on the session info; the one
        // passed in wins when there is one, because it is the freshest.
        val proof = poToken ?: runCatching { info.poToken }.getOrNull()
        runCatching { if (proof != null) session.setPoToken(proof) }
        var written = 0L
        var idle = 0
        var first = true
        var playerTime = 0L
        var requests = 0
        // A dropped connection is not a refusal. It gets one quiet retry before the session
        // is given up on, because opening a fresh connection straight away is what a
        // throttling carrier reacts to.
        var drops = 0
        // A session repeats itself: the init segment comes back with every request, and a
        // position asked for twice brings the same media again. Writing either twice makes a
        // file that opens and plays nothing, so each piece is written once, in the order the
        // session numbered it.
        var wroteInit = false
        val writtenSequences = HashSet<Long>()
        FileOutputStream(into).use { sink ->
            while (requests < MAX_REQUESTS) {
                if (length > 0 && written >= length * 99 / 100) break
                if (idle >= MAX_IDLE) break
                val request = if (first) {
                    YoutubeSabrRequest.preparation(0L, listOf(format))
                } else {
                    YoutubeSabrRequest.playback(
                        playerTime,
                        1.0f,
                        listOf(YoutubeSabrRequest.Track.of(format, null, -1))
                    )
                }
                first = false
                requests++
                val before = written
                val result = try {
                    session.requestOnce(request) { segment ->
                        val header = runCatching { segment.header }.getOrNull()
                        val itag: Int = runCatching { header?.itag ?: -1 }.getOrDefault(-1)
                        val mine: Boolean = itag == -1 || itag == format.itag
                        val init: Boolean = runCatching { header?.isInitSegment == true }.getOrDefault(false)
                        val number: Long = runCatching {
                            header?.sequenceNumber?.toLong() ?: -1L
                        }.getOrDefault(-1L)
                        val fresh: Boolean = if (!mine) {
                            false
                        } else if (init) {
                            !wroteInit
                        } else if (number < 0L) {
                            true
                        } else {
                            writtenSequences.add(number)
                        }
                        if (segment.isComplete && fresh) {
                            if (init) wroteInit = true
                            val copied = runCatching {
                                segment.openStream().use { input ->
                                    val buffer = ByteArray(64 * 1024)
                                    var total = 0
                                    while (true) {
                                        val read = input.read(buffer)
                                        if (read <= 0) break
                                        sink.write(buffer, 0, read)
                                        total += read
                                    }
                                    total
                                }
                            }.getOrElse { 0 }
                            if (copied > 0) {
                                written += copied
                                onBytes(copied.toLong())
                            }
                        }
                    }
                } catch (error: Throwable) {
                    if (error is java.io.IOException && drops == 0) {
                        drops++
                        ResolveTrace.note("sabr: network dropped · " + ResolveTrace.why(error))
                        Thread.sleep(RETRY_PAUSE_MS)
                        continue
                    }
                    if (error is java.io.IOException) {
                        ResolveTrace.note("sabr: network dropped again · " + ResolveTrace.why(error))
                    } else {
                        ResolveTrace.note("sabr: segment refused · " + ResolveTrace.why(error))
                    }
                    break
                }
                if (written == before) {
                    idle++
                } else {
                    idle = 0
                }
                val wait = runCatching { result.backoffMs }.getOrDefault(0)
                if (wait > 0) Thread.sleep(wait.coerceAtMost(2000).toLong())
                playerTime = if (length > 0) {
                    (written * duration / length).coerceIn(0L, duration)
                } else {
                    playerTime + SEGMENT_STEP_MS
                }
            }
            runCatching { sink.flush() }
        }
        return written
    }

    private const val MAX_REQUESTS = 4000
    private const val MAX_IDLE = 4
    private const val SEGMENT_STEP_MS = 5_000L
    private const val RETRY_PAUSE_MS = 3_000L
}
