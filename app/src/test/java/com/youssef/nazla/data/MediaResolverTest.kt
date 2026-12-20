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
}
