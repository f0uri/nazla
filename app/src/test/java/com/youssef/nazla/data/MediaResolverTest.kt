package com.youssef.nazla.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The gate in front of every service: which platform a link is, and whether it is accepted at all.
 *
 * The table used to read the raw text for `(^|\.)host/`, so a bare host after the scheme - the
 * shape of every short domain, pin.it first - was refused before a single service was asked. He
 * pasted https://pin.it/2MHHK9W40 and got INVALID.
 */
class MediaResolverTest {

    private val media = MediaResolver()

    @Test
    fun aPinItShortLinkIsPinterest() {
        assertEquals(MediaResolver.Platform.PINTEREST, media.platform("https://pin.it/2MHHK9W40"))
        assertTrue(media.supports("https://pin.it/2MHHK9W40"))
    }

    @Test
    fun everyPinterestShapeIsPinterest() {
        val links = listOf(
            "https://www.pinterest.com/pin/123456789012345678/",
            "https://pinterest.com/pin/123456789012345678/",
            "https://www.pinterest.com/pin/a-caption-slug--123456789012345678/",
            "https://de.pinterest.com/pin/123456789012345678/",
            "https://pinterest.co.uk/pin/123456789012345678/",
            "https://pin.it/2MHHK9W40"
        )
        for (link in links) {
            assertEquals(link, MediaResolver.Platform.PINTEREST, media.platform(link))
            assertTrue(link, media.supports(link))
        }
    }

    @Test
    fun theResolverAcceptsPinIt() {
        assertTrue(ReelResolver().supports("https://pin.it/2MHHK9W40"))
    }

    @Test
    fun aBareHostAfterTheSchemeStillRoutes() {
        // No www, so the old rule saw a slash where it wanted a dot or the start of the string.
        assertEquals(MediaResolver.Platform.INSTAGRAM, media.platform("https://instagram.com/reel/Dbdvl-LPCI2/"))
        assertEquals(MediaResolver.Platform.YOUTUBE, media.platform("https://youtu.be/dQw4w9WgXcQ"))
        assertEquals(MediaResolver.Platform.YOUTUBE, media.platform("https://youtube.com/watch?v=dQw4w9WgXcQ"))
        assertEquals(MediaResolver.Platform.X, media.platform("https://x.com/someone/status/1234567890"))
        assertEquals(MediaResolver.Platform.TIKTOK, media.platform("https://tiktok.com/@someone/video/123"))
        assertEquals(MediaResolver.Platform.FACEBOOK, media.platform("https://facebook.com/share/v/abc123/"))
        assertEquals(MediaResolver.Platform.THREADS, media.platform("https://threads.net/@someone/post/abc"))
        assertEquals(MediaResolver.Platform.VIMEO, media.platform("https://vimeo.com/123456789"))
    }

    @Test
    fun theWwwFormsStillRoute() {
        assertEquals(MediaResolver.Platform.INSTAGRAM, media.platform("https://www.instagram.com/reel/Dbdvl-LPCI2/"))
        assertEquals(MediaResolver.Platform.PINTEREST, media.platform("https://www.pinterest.com/pin/123456789012345678/"))
        assertEquals(MediaResolver.Platform.TWITCH, media.platform("https://www.twitch.tv/someone/video/123"))
        assertEquals(MediaResolver.Platform.SNAPCHAT, media.platform("https://www.snapchat.com/spotlight/abc"))
    }

    @Test
    fun aHostInThePathIsNotTheHost() {
        assertFalse(media.supports("https://example.com/?u=instagram.com/reel/Dbdvl-LPCI2"))
        assertFalse(media.supports("https://notpinterest.com/pin/123456789012345678/"))
        assertFalse(media.supports("hello"))
        assertFalse(media.supports(""))
    }

    @Test
    fun instagramStoriesAreStillRefused() {
        assertFalse(ReelResolver().supports("https://www.instagram.com/stories/someone/1234567890"))
    }

    @Test
    fun aSharedSentenceYieldsItsFirstLink() {
        assertEquals(
            "https://pin.it/2MHHK9W40",
            media.firstLink("شوف هاد الفيديو https://pin.it/2MHHK9W40.")
        )
        assertEquals(
            "https://www.instagram.com/reel/Dbdvl-LPCI2/",
            media.firstLink("https://www.instagram.com/reel/Dbdvl-LPCI2/ ")
        )
        assertNull(media.firstLink("بلا رابط"))
    }

    @Test
    fun everyYouTubeAddressYieldsItsVideoId() {
        // One id per shape YouTube hands out. The extractor is asked about the id, so a shape
        // that is not read here is a link that fails before any service is called.
        val id = "dQw4w9WgXcQ"
        val links = listOf(
            "https://youtu.be/dQw4w9WgXcQ",
            "https://youtu.be/dQw4w9WgXcQ?si=abc123",
            "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
            "https://m.youtube.com/watch?v=dQw4w9WgXcQ&t=42s",
            "https://youtube.com/watch?app=desktop&v=dQw4w9WgXcQ",
            "https://www.youtube.com/shorts/dQw4w9WgXcQ",
            "https://youtube.com/shorts/dQw4w9WgXcQ?feature=share",
            "https://www.youtube.com/embed/dQw4w9WgXcQ",
            "https://www.youtube.com/live/dQw4w9WgXcQ"
        )
        for (link in links) assertEquals(link, id, media.youtubeId(link))
        assertNull(media.youtubeId("https://www.youtube.com/@someone"))
        assertNull(media.youtubeId("https://youtu.be/"))
        assertNull(media.youtubeId("https://youtu.be/tooshort"))
    }

    @Test
    fun aPinIdIsReadFromEveryAddressShape() {
        // The numeric id is the one Pinterest still answers by id.
        assertEquals("123456789012345678", media.pinFrom("https://www.pinterest.com/pin/123456789012345678/")?.id)
        assertTrue(media.pinFrom("https://www.pinterest.com/pin/123456789012345678/")!!.numeric)
        assertEquals("123456789012345678", media.pinFrom("https://de.pinterest.com/pin/a-caption-slug--123456789012345678/")?.id)
        assertTrue(media.pinFrom("https://www.pinterest.com/pin/a-caption-slug--123456789012345678/")!!.numeric)

        // The id the search feed and the share sheet hand out now: opaque, and answered by
        // nobody while logged out. It still has to be recognised, or the link reads as broken.
        val opaque = "e1_AfqPShzQJ3ghPeUYfsQDaeyxwA-2_3AbCP85jPS4D5zNNfKz52xE8g"
        assertEquals(opaque, media.pinFrom("https://www.pinterest.com/pin/$opaque/")?.id)
        assertFalse(media.pinFrom("https://www.pinterest.com/pin/$opaque/")!!.numeric)
        assertEquals(opaque, media.pinFrom("https://www.pinterest.com/pin/some-slug--$opaque/")?.id)

        // Not a pin: a board, a profile, a search page.
        assertNull(media.pinFrom("https://www.pinterest.com/someone/some-board/"))
        assertNull(media.pinFrom("https://www.pinterest.com/search/pins/?q=cats"))
    }

    @Test
    fun theShareTextIsTheSearchQuery() {
        val link = "https://pin.it/2MHHK9W40"
        assertEquals(
            "Funny Cat Video: White Kitten Puts Both Paws Up",
            media.pinQuery(
                "Check out this Pin on Pinterest: Funny Cat Video: White Kitten Puts Both Paws Up https://pin.it/2MHHK9W40",
                link
            )
        )
        assertEquals(
            "Funny Cat Video: White Kitten Puts Both Paws Up",
            media.pinQuery("Funny Cat Video: White Kitten Puts Both Paws Up\nhttps://pin.it/2MHHK9W40", link)
        )
        // The share sheet's own sentence, with no title in it, is not a query.
        assertNull(media.pinQuery("Check out this Pin on Pinterest: https://pin.it/2MHHK9W40", link))
        assertNull(media.pinQuery("https://pin.it/2MHHK9W40", link))
        assertNull(media.pinQuery(null, link))
        // A paste carries no words, but the address may carry the title itself.
        assertEquals(
            "funny cat video",
            media.pinQuery(null, "https://www.pinterest.com/pin/funny-cat-video--123456789012345678/")
        )
    }

    @Test
    fun everyHlsShapeYieldsTheMp4BesideIt() {
        val iht = media.hlsToMp4("https://v1.pinimg.com/videos/iht/hls/1f/59/dd/1f59dd3d3513386aef8b7bfb2d97cb98.m3u8")
        assertEquals(
            listOf(
                "https://v1.pinimg.com/videos/iht/expMp4/1f/59/dd/1f59dd3d3513386aef8b7bfb2d97cb98_720w.mp4",
                "https://v1.pinimg.com/videos/iht/expMp4/1f/59/dd/1f59dd3d3513386aef8b7bfb2d97cb98_540w.mp4",
                "https://v1.pinimg.com/videos/iht/expMp4/1f/59/dd/1f59dd3d3513386aef8b7bfb2d97cb98_360w.mp4",
                "https://v1.pinimg.com/videos/iht/expMp4/1f/59/dd/1f59dd3d3513386aef8b7bfb2d97cb98_240w.mp4",
                // The pins whose iht copy is refused answer on the mc path, same hash.
                "https://v1.pinimg.com/videos/mc/720p/1f/59/dd/1f59dd3d3513386aef8b7bfb2d97cb98.mp4"
            ),
            iht
        )
        assertEquals(
            listOf("https://v1.pinimg.com/videos/mc/720p/aa/bb/cc/aabbcc.mp4"),
            media.hlsToMp4("https://v1.pinimg.com/videos/mc/hls/aa/bb/cc/aabbcc.m3u8")
        )
        assertEquals(emptyList<String>(), media.hlsToMp4("https://example.com/a.m3u8"))
    }

    @Test
    fun theAv1CopyIsOfferedLast() {
        // The page names both copies of the same video. AV1 saves fine and then shows nothing
        // on a phone without a decoder, so the h264 address is the one tried first.
        val h264 = "https://v1.pinimg.com/videos/iht/expMp4/aa/bb/cc/hash_720w.mp4"
        val av1 = "https://v1.pinimg.com/videos/iht/av1Mp4-control-v4/aa/bb/cc/hash_720w.mp4"
        assertEquals(listOf(h264, av1), media.av1Last(listOf(av1, h264)))
        assertEquals(listOf(h264), media.av1Last(listOf(h264, h264)))
    }
}
