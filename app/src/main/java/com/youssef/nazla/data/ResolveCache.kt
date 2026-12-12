package com.youssef.nazla.data

/**
 * Resolved URLs, kept per page. Instagram signs its links for days and tikwm for hours,
 * so every entry carries its own expiry and a stale one is simply a miss. Nothing is
 * written to disk: a signed link that outlives the process is worth nothing.
 */
object ResolveCache {

    class Entry(
        val url: String,
        val title: String,
        val author: String,
        val thumbnail: String,
        val height: Int,
        val expiresAt: Long
    )

    private val entries = LinkedHashMap<String, Entry>()

    private const val INSTAGRAM_TTL_MS = 3L * 24 * 60 * 60 * 1000
    private const val TIKTOK_TTL_MS = 3L * 60 * 60 * 1000
    private const val OTHER_TTL_MS = 60L * 60 * 1000

    fun get(page: String): Entry? {
        val entry = synchronized(entries) { entries[page] } ?: return null
        if (System.currentTimeMillis() > entry.expiresAt) {
            synchronized(entries) { entries.remove(page) }
            return null
        }
        return entry
    }

    /** A poster taken from the saved file is kept with the entry, so a repeat has it. */
    fun putThumbnail(page: String, thumbnail: String) {
        synchronized(entries) {
            val entry = entries[page] ?: return
            entries[page] = Entry(
                entry.url, entry.title, entry.author, thumbnail, entry.height, entry.expiresAt
            )
        }
    }

    fun put(
        page: String,
        url: String,
        title: String,
        author: String,
        thumbnail: String,
        height: Int,
        platform: MediaResolver.Platform
    ) {
        val ttl = when (platform) {
            MediaResolver.Platform.INSTAGRAM -> INSTAGRAM_TTL_MS
            MediaResolver.Platform.TIKTOK -> TIKTOK_TTL_MS
            else -> OTHER_TTL_MS
        }
        synchronized(entries) {
            if (entries.size > 40) entries.remove(entries.keys.first())
            entries[page] = Entry(url, title, author, thumbnail, height, System.currentTimeMillis() + ttl)
        }
    }
}
