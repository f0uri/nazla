package com.youssef.nazla.data

import android.content.Context
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * yt-dlp with its own Python runtime, on the phone. It needs no service, so it is tried
 * before any HTTP chain for the platforms it handles. Initialisation happens once, off
 * the main thread, and silently: the first fetch simply does not use it yet.
 */
object YtDlp {

    @Volatile
    private var ready = false

    fun available(): Boolean = ready

    suspend fun init(context: Context) = withContext(Dispatchers.IO) {
        if (ready) return@withContext
        runCatching { YoutubeDL.getInstance().init(context.applicationContext) }
        ready = true
    }

    /**
     * Returns a direct media URL, or null. The cap is short on purpose: a fetch must never
     * wait on this, and the HTTP chain behind it is still there.
     */
    suspend fun resolve(url: String, capMs: Long = 9000): String? =
        withTimeoutOrNull(capMs) {
            withContext(Dispatchers.IO) {
                runInterruptible {
                    val request = YoutubeDLRequest(url).apply {
                        addOption("--no-playlist")
                        addOption("-f", "best[ext=mp4]/best")
                        addOption("-g")
                    }
                    val out = YoutubeDL.getInstance().execute(request).out
                    out.lineSequence().firstOrNull { it.startsWith("http") }
                }
            }
        }
}
