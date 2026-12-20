package com.youssef.nazla.data

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import java.io.File
import java.nio.ByteBuffer

/**
 * Puts a picture file and a sound file back into one mp4.
 *
 * Both tracks are copied, never re-encoded: no codec runs, so this costs one pass over the bytes
 * and nothing else, and the result is exactly the quality YouTube served. The container is mp4
 * on both sides by the time this is called, which is what keeps the copy legal.
 */
internal object Muxer {

    private const val BUFFER_BYTES = 1 shl 20

    /**
     * Merges [video] and [audio] into [into]. [onProgress] is called with 0..1 over the whole
     * copy, so the card keeps moving while this runs.
     */
    fun merge(video: File, audio: File, into: File, onProgress: (Float) -> Unit = {}) {
        val picture = MediaExtractor()
        val sound = MediaExtractor()
        var muxer: MediaMuxer? = null
        try {
            picture.setDataSource(video.absolutePath)
            sound.setDataSource(audio.absolutePath)
            val pictureTrack = firstTrack(picture, "video/")
            val soundTrack = firstTrack(sound, "audio/")
            if (pictureTrack < 0) throw IllegalStateException("no picture track")
            if (soundTrack < 0) throw IllegalStateException("no sound track")
            picture.selectTrack(pictureTrack)
            sound.selectTrack(soundTrack)

            val created = MediaMuxer(into.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            muxer = created
            val pictureOut = created.addTrack(picture.getTrackFormat(pictureTrack))
            val soundOut = created.addTrack(sound.getTrackFormat(soundTrack))
            created.start()

            val duration = runCatching {
                picture.getTrackFormat(pictureTrack).getLong(MediaFormat.KEY_DURATION)
            }.getOrDefault(0L)
            // Nine tenths of the bar for the picture, the rest for the sound: a long video's
            // sound track is a fraction of its picture, so this keeps the bar honest.
            copy(picture, created, pictureOut, duration) { fraction -> onProgress(fraction * 0.9f) }
            copy(sound, created, soundOut, 0L) { fraction -> onProgress(0.9f + fraction * 0.1f) }
            created.stop()
        } finally {
            runCatching { muxer?.release() }
            runCatching { picture.release() }
            runCatching { sound.release() }
        }
    }

    private fun firstTrack(extractor: MediaExtractor, mime: String): Int {
        for (index in 0 until extractor.trackCount) {
            val type = extractor.getTrackFormat(index).getString(MediaFormat.KEY_MIME) ?: continue
            if (type.startsWith(mime)) return index
        }
        return -1
    }

    private fun copy(
        extractor: MediaExtractor,
        muxer: MediaMuxer,
        track: Int,
        durationUs: Long,
        onProgress: (Float) -> Unit
    ) {
        val buffer = ByteBuffer.allocateDirect(BUFFER_BYTES)
        val info = MediaCodec.BufferInfo()
        while (true) {
            val size = extractor.readSampleData(buffer, 0)
            if (size < 0) break
            info.offset = 0
            info.size = size
            info.presentationTimeUs = extractor.sampleTime
            info.flags = if (extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC != 0) {
                MediaCodec.BUFFER_FLAG_KEY_FRAME
            } else {
                0
            }
            muxer.writeSampleData(track, buffer, info)
            if (durationUs > 0) {
                onProgress((extractor.sampleTime.toFloat() / durationUs).coerceIn(0f, 1f))
            }
            extractor.advance()
        }
    }
}
