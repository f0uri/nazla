package com.youssef.nazla.data

import org.json.JSONArray

/**
 * YouTube's BotGuard challenge, decoded.
 *
 * The service answers with a two slot array whose second slot is scrambled: base64, then every
 * byte lifted by 97, which spells a JSON array. That array carries the program, the name the
 * interpreter installs itself under, and the interpreter itself (or a URL to fetch it from).
 * This turns the answer into the three strings the page needs, and says nothing else.
 */
internal data class YtChallenge(
    val program: String,
    val globalName: String,
    val script: String?,
    val url: String?
) {
    companion object {

        fun parse(body: String): YtChallenge? {
            val outer = runCatching { JSONArray(body) }.getOrNull() ?: return null

            // The shape the service uses now: [ null, "<scrambled>" ].
            val inner = (outer.opt(1) as? String)
                ?.takeIf { it.isNotEmpty() }
                ?.let { scrambled -> runCatching { JSONArray(unscramble(scrambled)) }.getOrNull() }
            if (inner != null) {
                val program = inner.optString(4)
                val globalName = inner.optString(5)
                if (program.isEmpty() || globalName.isEmpty()) return null
                return YtChallenge(
                    program = program,
                    globalName = globalName,
                    script = firstString(inner.optJSONArray(1)),
                    url = firstString(inner.optJSONArray(2))
                )
            }

            // The older shape, still worth reading in case the service swings back: an object.
            val flat = outer.optJSONObject(0) ?: return null
            val program = flat.optString("program")
            val globalName = flat.optString("globalName")
            if (program.isEmpty() || globalName.isEmpty()) return null
            return YtChallenge(
                program = program,
                globalName = globalName,
                script = flat.optJSONObject("interpreterJavascript")
                    ?.optString("privateDoNotAccessOrElseSafeScriptWrappedValue"),
                url = flat.optJSONObject("interpreterUrl")
                    ?.optString("privateDoNotAccessOrElseTrustedResourceUrlWrappedValue")
            )
        }

        /** Base64, then every byte lifted by 97: the service's own scrambling. */
        internal fun unscramble(scrambled: String): String {
            val bytes = decodeBase64(scrambled) ?: return ""
            val lifted = ByteArray(bytes.size) { index -> (bytes[index].toInt() + 97).toByte() }
            return String(lifted, Charsets.UTF_8)
        }

        private fun decodeBase64(text: String): ByteArray? {
            val padded = when (text.length % 4) {
                2 -> text + "=="
                3 -> text + "="
                0 -> text
                else -> return null
            }
            return runCatching { java.util.Base64.getDecoder().decode(padded) }.getOrNull()
                ?: runCatching { java.util.Base64.getUrlDecoder().decode(padded) }.getOrNull()
        }

        private fun firstString(array: JSONArray?): String? {
            if (array == null) return null
            for (index in 0 until array.length()) {
                val value = array.opt(index) as? String
                if (!value.isNullOrEmpty()) return value
            }
            return null
        }
    }
}
