package com.youssef.nazla.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * What to save when YouTube sends the picture and the sound as two streams.
 *
 * On his phone the phone client answered with no single-file mp4 at all, so this choice is now
 * the whole YouTube download rather than a fallback: the pairs it refuses are videos that fail
 * instead of saving something that will not play.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class YtStreamsTest {

    private fun streaming(adaptive: String): JSONObject =
        JSONObject("""{"adaptiveFormats":$adaptive}""")

    @Test
    fun `takes the tallest h264 picture and the aac sound`() {
        val json = streaming(
            """
            [
              {"mimeType":"video/mp4; codecs=\"avc1.42001E\"","height":360,"url":"https://v/360"},
              {"mimeType":"video/mp4; codecs=\"avc1.640028\"","height":1080,"url":"https://v/1080"},
              {"mimeType":"video/mp4; codecs=\"avc1.4d401f\"","height":720,"url":"https://v/720"},
              {"mimeType":"audio/mp4; codecs=\"mp4a.40.2\"","bitrate":128000,"url":"https://a/128"},
              {"mimeType":"audio/mp4; codecs=\"mp4a.40.2\"","bitrate":48000,"url":"https://a/48"}
            ]
            """
        )

        val pick = YtStreams.adaptive(json)

        assertEquals("https://v/1080", pick?.video)
        assertEquals(1080, pick?.height)
        assertEquals("https://a/128", pick?.audio)
    }

    @Test
    fun `h264 wins over a taller codec the phone may not play`() {
        val json = streaming(
            """
            [
              {"mimeType":"video/mp4; codecs=\"av01.0.08M.08\"","height":2160,"url":"https://v/av1"},
              {"mimeType":"video/mp4; codecs=\"avc1.640028\"","height":1080,"url":"https://v/avc"},
              {"mimeType":"audio/mp4; codecs=\"mp4a.40.2\"","bitrate":128000,"url":"https://a/128"}
            ]
            """
        )

        assertEquals("https://v/avc", YtStreams.adaptive(json)?.video)
    }

    @Test
    fun `falls back to another mp4 codec when there is no h264`() {
        val json = streaming(
            """
            [
              {"mimeType":"video/mp4; codecs=\"av01.0.08M.08\"","height":2160,"url":"https://v/av1"},
              {"mimeType":"audio/mp4; codecs=\"mp4a.40.2\"","bitrate":128000,"url":"https://a/128"}
            ]
            """
        )

        assertEquals("https://v/av1", YtStreams.adaptive(json)?.video)
        assertEquals(2160, YtStreams.adaptive(json)?.height)
    }

    @Test
    fun `refuses a sound that cannot go into an mp4`() {
        val json = streaming(
            """
            [
              {"mimeType":"video/mp4; codecs=\"avc1.640028\"","height":1080,"url":"https://v/1080"},
              {"mimeType":"audio/webm; codecs=\"opus\"","bitrate":160000,"url":"https://a/opus"}
            ]
            """
        )

        assertNull(YtStreams.adaptive(json))
    }

    @Test
    fun `refuses a stream that carries no address`() {
        val json = streaming(
            """
            [
              {"mimeType":"video/mp4; codecs=\"avc1.640028\"","height":1080,"signatureCipher":"s=..."},
              {"mimeType":"audio/mp4; codecs=\"mp4a.40.2\"","bitrate":128000,"url":"https://a/128"}
            ]
            """
        )

        assertNull(YtStreams.adaptive(json))
    }
}
