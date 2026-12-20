package com.youssef.nazla.data

import android.util.Log
import com.youssef.nazla.BuildConfig

/**
 * The last thing the resolver did, kept for the failure card.
 *
 * Every service failure used to be thrown away, which left one sentence for a dozen different
 * causes. This records the step that actually failed - the host, the HTTP code, or the exception -
 * and writes it to logcat under one tag so a full log can be pulled too.
 */
object ResolveTrace {

    const val TAG = "NazlaResolve"

    @Volatile
    var last: String = ""
        private set

    /** What this thread's own route recorded, for a race that reports every route at once. */
    private val mine = ThreadLocal<String>()

    fun note(line: String) {
        last = line
        mine.set(line)
        // The card reads [last]; logcat is a debugging aid only, so a release build says nothing.
        if (BuildConfig.DEBUG) Log.i(TAG, line)
    }

    /** The line this thread recorded since the last call, then forget it. */
    fun take(): String {
        val line = mine.get().orEmpty()
        mine.remove()
        return line
    }

    fun clear() {
        last = ""
        mine.remove()
    }

    /** The host of an address, for a line short enough to read on a card. */
    fun host(url: String): String = runCatching {
        java.net.URI(url).host ?: url.take(40)
    }.getOrDefault(url.take(40))

    /** A short name for a throwable: the class, and the message cut to fit. */
    fun why(error: Throwable): String {
        val name = error.javaClass.simpleName
        val message = error.message?.take(60)?.replace('\n', ' ') ?: ""
        return if (message.isBlank()) name else "$name: $message"
    }
}
