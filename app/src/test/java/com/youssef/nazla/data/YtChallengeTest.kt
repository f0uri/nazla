package com.youssef.nazla.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Base64

/**
 * The challenge YouTube's BotGuard service hands back. The real answer is scrambled, and the
 * whole token route is dead if this reads it wrong, so the shapes it can arrive in are pinned
 * here rather than discovered on his phone.
 */
// org.json is the platform's own: on a bare JVM it is a stub, so the real one comes from Robolectric.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class YtChallengeTest {

    /** The service's scrambling run backwards: text, every byte lowered by 97, then base64. */
    private fun scramble(json: String): String {
        val lowered = json.toByteArray(Charsets.UTF_8)
            .map { byte -> (byte.toInt() - 97).toByte() }
            .toByteArray()
        return Base64.getEncoder().encodeToString(lowered)
    }

    @Test
    fun `reads the scrambled challenge the service sends now`() {
        val inner = "[null,[\"interpreter source\"],[\"//example.invalid/th/x.js\"],\"hash\"," +
            "\"program text\",\"trayride\",null,\"blob\"]"
        val body = "[null,\"" + scramble(inner) + "\"]"

        val challenge = YtChallenge.parse(body)

        assertEquals("program text", challenge?.program)
        assertEquals("trayride", challenge?.globalName)
        assertEquals("interpreter source", challenge?.script)
        assertEquals("//example.invalid/th/x.js", challenge?.url)
    }

    @Test
    fun `takes the interpreter from a url when no source is inline`() {
        val inner = "[null,null,[\"//example.invalid/th/x.js\"],\"hash\",\"program\",\"vm\"]"
        val body = "[null,\"" + scramble(inner) + "\"]"

        val challenge = YtChallenge.parse(body)

        assertEquals("program", challenge?.program)
        assertNull(challenge?.script)
        assertEquals("//example.invalid/th/x.js", challenge?.url)
    }

    @Test
    fun `reads the older object shape too`() {
        val body = "[{\"program\":\"p\",\"globalName\":\"g\",\"interpreterJavascript\":" +
            "{\"privateDoNotAccessOrElseSafeScriptWrappedValue\":\"js\"}}]"

        val challenge = YtChallenge.parse(body)

        assertEquals("p", challenge?.program)
        assertEquals("g", challenge?.globalName)
        assertEquals("js", challenge?.script)
    }

    @Test
    fun `gives nothing for an answer it cannot read`() {
        assertNull(YtChallenge.parse("<html>not json</html>"))
        assertNull(YtChallenge.parse("[]"))
        assertNull(YtChallenge.parse("[null,\"%%%\"]"))
        assertNull(YtChallenge.parse("[null,\"\"]"))
    }
}
