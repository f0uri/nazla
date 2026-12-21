package com.youssef.nazla.data

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Response
import java.io.File
import java.io.OutputStream
import java.net.URL

/**
 * Streams the resolved file into Movies/Nazla.
 * Android 10 and up: MediaStore, no storage permission.
 * Android 8 and 9: a plain file in the public Movies folder.
 *
 * YouTube sometimes hands over the picture and the sound as two files; those are fetched into
 * the cache, put back together without re-encoding, and the result is what lands in Movies.
 * The same cache file is what the player opens, so a YouTube preview never asks the media host
 * for a second connection - that second connection is what the host was refusing.
 *
 * Every media request goes through the app's own HTTP client, pinned to the address family the
 * player request used: YouTube signs a link for the address that asked for it.
 */
class ReelDownloader(private val context: Context) {

    /** The address family the media host last accepted, kept for the rest of the session. */
    private var mediaFamily: Int? = null

    /**
     * [onProgress] gets the bytes written so far, the total when the service said it, and
     * whether the merge step is running - the card says which of the two is happening.
     */
    suspend fun download(
        reel: Reel,
        variant: VideoVariant,
        onProgress: (Long, Long, Boolean) -> Unit,
        prepared: File? = null
    ): DownloadItem = withContext(Dispatchers.IO) {
        if (prepared != null && prepared.exists() && prepared.length() > 0) {
            return@withContext saveFile(reel, variant, prepared, onProgress)
        }
        if (variant.sabr) {
            // No link to stream: the whole file comes from the session first, then it is saved.
            val cached = fetchToCache(reel, variant) { done, total, merging ->
                onProgress(done, total, merging)
            }
            return@withContext saveFile(reel, variant, cached, onProgress)
        }
        val sound = variant.audioUrl
        if (sound.isNullOrEmpty()) {
            val response = open(variant.url, "video", variant.userAgent)
            try {
                saveStream(reel, variant, response, onProgress)
            } finally {
                response.close()
            }
        } else {
            saveMerged(reel, variant, sound, onProgress)
        }
    }

    /**
     * Fetches the whole file into the cache and answers with it, so it can be played without
     * touching the media host again and saved without a second download.
     */
    suspend fun fetchToCache(
        reel: Reel,
        variant: VideoVariant,
        onProgress: (Long, Long, Boolean) -> Unit = { _, _, _ -> }
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "prepared")
        if (!dir.exists() && !dir.mkdirs()) {
            ResolveTrace.note("preview: no cache folder")
            throw IllegalStateException("no cache folder")
        }
        val ready = File(dir, "nazla-${reel.code}-${variant.height}.mp4")
        if (ready.exists() && ready.length() > 0) return@withContext ready

        val part = File(dir, "part-${System.currentTimeMillis()}.mp4")
        try {
            val sound = variant.audioUrl
            if (variant.sabr) {
                val work = File(dir, "work-${System.currentTimeMillis()}")
                if (!work.mkdirs()) throw IllegalStateException("no work folder")
                try {
                    val pictureFile = File(work, "picture.mp4")
                    val soundFile = File(work, "sound.m4a")
                    val done = YtSabr.fetch(
                        page = reel.pageUrl,
                        picture = pictureFile,
                        sound = soundFile,
                        wantedHeight = variant.height,
                        poToken = null
                    ) { soFar, total -> onProgress(soFar, total, false) }
                    if (done == null) {
                        ResolveTrace.note("sabr: nothing fetched")
                        throw IllegalStateException("session empty")
                    }
                    mergeStep(pictureFile, soundFile, part, done.bytes, onProgress)
                    if (!YtSabr.playable(part)) {
                        // The merge finished but the result is not a video: say so here, rather
                        // than let the player open a file that shows a black screen at 0:00.
                        ResolveTrace.note("sabr: merged file is not playable")
                        throw IllegalStateException("sabr merged")
                    }
                } finally {
                    work.deleteRecursively()
                }
            } else if (sound.isNullOrEmpty()) {
                val response = open(variant.url, "video", variant.userAgent)
                try {
                    val total = response.body?.contentLength() ?: -1L
                    var written = 0L
                    part.outputStream().use { output ->
                        response.body?.byteStream()?.use { input ->
                            val buffer = ByteArray(CHUNK)
                            while (true) {
                                val read = input.read(buffer)
                                if (read <= 0) break
                                output.write(buffer, 0, read)
                                written += read
                                onProgress(written, total, false)
                            }
                        }
                    }
                } finally {
                    response.close()
                }
            } else {
                val work = File(dir, "work-${System.currentTimeMillis()}")
                if (!work.mkdirs()) throw IllegalStateException("no work folder")
                try {
                    val pictureFile = File(work, "picture.mp4")
                    val soundFile = File(work, "sound.m4a")
                    val picture = open(variant.url, "video", variant.userAgent)
                    var soundResponse: Response? = null
                    try {
                        val opened = open(sound, "audio", variant.userAgent)
                        soundResponse = opened
                        val total = (picture.body?.contentLength() ?: 0L).coerceAtLeast(0L) +
                            (opened.body?.contentLength() ?: 0L).coerceAtLeast(0L)
                        var written = 0L
                        written += fetch(picture, pictureFile, written, total, onProgress)
                        written += fetch(opened, soundFile, written, total, onProgress)
                        mergeStep(pictureFile, soundFile, part, total, onProgress)
                    } finally {
                        runCatching { picture.close() }
                        runCatching { soundResponse?.close() }
                    }
                } finally {
                    work.deleteRecursively()
                }
            }
            if (ready.exists()) ready.delete()
            if (!part.renameTo(ready)) {
                part.copyTo(ready, overwrite = true)
                part.delete()
            }
            ready
        } catch (error: Throwable) {
            part.delete()
            throw error
        }
    }

    /** One file that already carries its own sound: straight from the service into Movies. */
    private fun saveStream(
        reel: Reel,
        variant: VideoVariant,
        response: Response,
        onProgress: (Long, Long, Boolean) -> Unit
    ): DownloadItem {
        val total = response.body?.contentLength() ?: -1L
        val target = target(name(reel))
        var written = 0L
        try {
            output(target).use { output ->
                response.body?.byteStream()?.use { input ->
                    val buffer = ByteArray(CHUNK)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        written += read
                        onProgress(written, total, false)
                    }
                }
            }
            finish(target)
        } catch (error: Throwable) {
            discard(target)
            throw error
        }
        return item(reel, variant, target, written)
    }

    /**
     * Two files, one video: fetch both, merge them without touching the codecs, save the result.
     * Every step that can fail says which step it was on the card.
     */
    private fun saveMerged(
        reel: Reel,
        variant: VideoVariant,
        soundUrl: String,
        onProgress: (Long, Long, Boolean) -> Unit
    ): DownloadItem {
        val work = File(context.cacheDir, "merge-" + System.currentTimeMillis())
        if (!work.mkdirs()) {
            ResolveTrace.note("download: no work folder")
            throw IllegalStateException("no work folder")
        }
        try {
            val pictureFile = File(work, "picture.mp4")
            val soundFile = File(work, "sound.m4a")
            val merged = File(work, "merged.mp4")

            val picture = open(variant.url, "video", variant.userAgent)
            var sound: Response? = null
            try {
                val opened = open(soundUrl, "audio", variant.userAgent)
                sound = opened
                val total = (picture.body?.contentLength() ?: 0L).coerceAtLeast(0L) +
                    (opened.body?.contentLength() ?: 0L).coerceAtLeast(0L)
                var written = 0L
                written += fetch(picture, pictureFile, written, total, onProgress)
                written += fetch(opened, soundFile, written, total, onProgress)
                mergeStep(pictureFile, soundFile, merged, total, onProgress)
            } finally {
                runCatching { picture.close() }
                runCatching { sound?.close() }
            }
            return saveFile(reel, variant, merged, onProgress)
        } finally {
            work.deleteRecursively()
        }
    }

    /** Copies a finished file into Movies, the same way a single-file download lands there. */
    private fun saveFile(
        reel: Reel,
        variant: VideoVariant,
        source: File,
        onProgress: (Long, Long, Boolean) -> Unit
    ): DownloadItem {
        val target = target(name(reel))
        val total = source.length()
        var written = 0L
        try {
            output(target).use { output ->
                source.inputStream().use { input ->
                    val buffer = ByteArray(CHUNK)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        written += read
                        onProgress(written, total, false)
                    }
                }
            }
            finish(target)
        } catch (error: Throwable) {
            discard(target)
            throw error
        }
        return item(reel, variant, target, written)
    }

    /** Puts the two files back together, and says so on the card while it runs. */
    private fun mergeStep(
        picture: File,
        sound: File,
        merged: File,
        total: Long,
        onProgress: (Long, Long, Boolean) -> Unit
    ) {
        try {
            Muxer.merge(picture, sound, merged) { fraction ->
                val at = (total * (0.9f + 0.1f * fraction)).toLong()
                onProgress(at.coerceAtMost(total), total, true)
            }
        } catch (error: Throwable) {
            ResolveTrace.note("download: merge " + ResolveTrace.why(error))
            throw error
        }
    }

    /** Copies one response into a file, keeping the running total across both downloads. */
    private fun fetch(
        response: Response,
        into: File,
        alreadyWritten: Long,
        total: Long,
        onProgress: (Long, Long, Boolean) -> Unit
    ): Long {
        var written = 0L
        into.outputStream().use { output ->
            response.body?.byteStream()?.use { input ->
                val buffer = ByteArray(CHUNK)
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    output.write(buffer, 0, read)
                    written += read
                    onProgress(alreadyWritten + written, total, false)
                }
            }
        }
        return written
    }

    /**
     * One media request, on the address family the player request used and with the same user
     * agent. The caller owns the response and closes it.
     */
    private fun open(url: String, step: String, userAgent: String?): Response {
        val family = mediaFamily ?: NetTrace.familyOf(NetTrace.PLAYER_HOST)
        var opened = Http.stream(url, userAgent, family)
        if (opened != null && opened.code == 403) {
            // The same link over the other address family. A refusal on a link the app has
            // just been given is often the address rather than the link, and this costs one
            // request when it is not. The family that answers is kept for the session.
            val other = if (family == 6) 4 else 6
            val first = opened
            val retry = runCatching {
                first.close()
                Http.stream(url, userAgent, other)
            }.getOrNull()
            if (retry != null && retry.isSuccessful) {
                mediaFamily = other
                ResolveTrace.note("download: $step moved to IPv$other")
                return retry
            }
            opened = retry ?: Http.stream(url, userAgent, family)
        }
        val response = opened ?: run {
            // No answer at all is the connection going away, not the host refusing. The card
            // says which of the two happened, because they need different answers.
            ResolveTrace.note("download: $step network dropped")
            throw IllegalStateException("network dropped")
        }
        if (!response.isSuccessful) {
            // A refusal carries its reason in the body, and the reason decides the next move:
            // an attestation refusal means the token, an expired link means a fresh one, and
            // a plain refusal means this address is not welcome.
            val why = runCatching { response.peekBody(2_048).string() }.getOrDefault("")
            val kind = when {
                why.contains("attestation", true) || why.contains("po_token", true) -> " attestation"
                why.contains("expired", true) || why.contains("expire", true) -> " expired"
                why.contains("signature", true) -> " signature"
                else -> ""
            }
            ResolveTrace.note("download: $step HTTP " + response.code + kind)
            if (response.code == 403) {
                // The code stays in the line, because the next screenshot has to name the
                // wall, not just the family.
                runCatching { NetTrace.families(fileHost = URL(url).host) }
                    .getOrNull()
                    ?.let { line -> ResolveTrace.note("download: $step HTTP ${response.code} · " + line) }
            }
            response.close()
            throw IllegalStateException("HTTP ${response.code}")
        }
        return response
    }

    private fun name(reel: Reel): String =
        "nazla-${reel.code}-${System.currentTimeMillis()}.mp4"

    private fun item(reel: Reel, variant: VideoVariant, target: Target, size: Long): DownloadItem =
        DownloadItem(
            code = reel.code,
            title = reel.title,
            author = reel.author,
            path = target.path,
            uri = target.uri?.toString() ?: Uri.fromFile(checkNotNull(target.file)).toString(),
            sizeBytes = size,
            savedAt = System.currentTimeMillis(),
            thumbnail = reel.thumbnail,
            quality = variant.qualityLabel,
            sourceUrl = reel.pageUrl
        )

    /** Where the finished file goes: MediaStore on Android 10, a public file before that. */
    private class Target(val uri: Uri?, val file: File?, val path: String)

    private fun target(name: String): Target =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, name)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(
                    MediaStore.Video.Media.RELATIVE_PATH,
                    Environment.DIRECTORY_MOVIES + File.separator + "Nazla"
                )
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
            val collection = MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            val uri = context.contentResolver.insert(collection, values)
                ?: throw IllegalStateException("insert failed")
            Target(uri, null, "Movies/Nazla/$name")
        } else {
            @Suppress("DEPRECATION")
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES),
                "Nazla"
            )
            if (!dir.exists()) dir.mkdirs()
            val file = File(dir, name)
            Target(null, file, file.absolutePath)
        }

    private fun output(target: Target): OutputStream =
        target.uri?.let { context.contentResolver.openOutputStream(it) }
            ?: target.file?.outputStream()
            ?: throw IllegalStateException("no stream")

    private fun finish(target: Target) {
        val uri = target.uri ?: return
        val values = ContentValues().apply { put(MediaStore.Video.Media.IS_PENDING, 0) }
        context.contentResolver.update(uri, values, null, null)
    }

    private fun discard(target: Target) {
        target.uri?.let { uri -> runCatching { context.contentResolver.delete(uri, null, null) } }
        target.file?.let { file -> runCatching { file.delete() } }
    }

    private companion object {
        const val CHUNK = 128 * 1024
    }
}
