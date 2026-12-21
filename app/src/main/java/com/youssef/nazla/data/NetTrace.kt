package com.youssef.nazla.data

import java.net.InetSocketAddress
import java.util.concurrent.ConcurrentHashMap

/**
 * Which address the app actually reached each host from.
 *
 * YouTube signs a media link for the address that asked for it. A carrier can hand one
 * connection an IPv4 address and the next an IPv6 one, and then the link is refused even
 * though nothing about the request changed. This keeps the address behind each host so a
 * failure can say whether that is what happened, in one short line, without asking him.
 */
object NetTrace {

    const val PLAYER_HOST = "www.youtube.com"

    private val seen = ConcurrentHashMap<String, String>()

    val listener = object : okhttp3.EventListener() {
        override fun connectionAcquired(call: okhttp3.Call, connection: okhttp3.Connection) {
            val remote = connection.socket().remoteSocketAddress as? InetSocketAddress ?: return
            val address = remote.address?.hostAddress ?: return
            seen[call.request().url.host] = address
        }
    }

    fun addressOf(host: String): String? = seen[host]

    /** 4 or 6, for the address the app actually reached this host on. */
    fun familyOf(host: String): Int? {
        val address = seen[host] ?: return null
        return if (address.contains(':')) 6 else 4
    }

    /**
     * "net: same family (IPv4)" or "net: player IPv4, file IPv6". Null until both hosts have
     * been reached, so a line only appears when there is something to compare.
     */
    fun families(playerHost: String = PLAYER_HOST, fileHost: String): String? {
        val player = seen[playerHost] ?: return null
        val file = seen[fileHost] ?: return null
        val playerV6 = player.contains(':')
        val fileV6 = file.contains(':')
        return if (playerV6 == fileV6) {
            "net: same family (" + (if (playerV6) "IPv6" else "IPv4") + ")"
        } else {
            "net: player " + (if (playerV6) "IPv6" else "IPv4") +
                ", file " + (if (fileV6) "IPv6" else "IPv4")
        }
    }
}
