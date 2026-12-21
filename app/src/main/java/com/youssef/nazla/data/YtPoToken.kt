package com.youssef.nazla.data

import android.annotation.SuppressLint
import android.content.Context
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

/**
 * Mints YouTube's proof-of-origin token on the phone, with nobody signed in.
 *
 * YouTube now wants every anonymous player request to prove it came from a real client. The
 * proof is a short token that only a browser can produce: Google's BotGuard program has to run
 * in a page, its answer is traded for an integrity token, and that token signs a string tied to
 * one video. This runs the program in a hidden WebView and keeps the page empty of everything
 * else: the app makes the two network calls, the page never touches the network, and no account,
 * cookie or third party is involved.
 *
 * The integrity token lives for hours; a per-video token is minted from it in milliseconds, so
 * the page is opened once per app run and reused.
 */
class YtPoToken(context: Context) {

    private val app: Context = context.applicationContext

    private val gate = Mutex()
    private val ids = AtomicInteger()
    private val pending = ConcurrentHashMap<Int, CompletableDeferred<String>>()
    private val minted = ConcurrentHashMap<String, Pair<String, Long>>()

    @Volatile
    private var view: WebView? = null

    @Volatile
    private var integrity: String? = null

    @Volatile
    private var integrityExpiry: Long = 0

    @Volatile
    private var visitor: String? = null

    @Volatile
    private var visitorExpiry: Long = 0

    /**
     * A token for this video id, or null when YouTube's own service cannot be reached or the
     * page cannot run the program. Never throws: a route that needs this just reports it.
     */
    suspend fun token(identifier: String): String? {
        cached(identifier)?.let { return it }
        return gate.withLock {
            cached(identifier)?.let { return@withLock it }
            if (!prepare()) return@withLock null
            val fresh = mint(identifier) ?: return@withLock null
            minted[identifier] = fresh to (System.currentTimeMillis() + MINT_TTL_MS)
            fresh
        }
    }

    /**
     * The token the media servers ask for, bound to this device's visitor id rather than to one
     * video. It is what the file itself is fetched with, once the player request has answered.
     */
    suspend fun gvsToken(): String? {
        val visitor = visitorData() ?: return null
        return token(visitor)
    }

    /** The visitor id YouTube handed this device, which its apps send back with each request. */
    /** The web client version the tokens are minted against. */
    fun clientVersion(): String = VISITOR_CLIENT_VERSION

    suspend fun visitorData(): String? {
        val now = System.currentTimeMillis()
        visitor?.let { if (now < visitorExpiry) return it }
        val answer = withContext(Dispatchers.IO) { requestVisitorData() } ?: return null
        val data = runCatching {
            JSONObject(answer).optJSONObject("responseContext")?.optString("visitorData")
        }.getOrNull()
        if (data.isNullOrEmpty()) return null
        visitor = data
        visitorExpiry = now + VISITOR_TTL_MS
        return data
    }

    private fun cached(identifier: String): String? {
        val hit = minted[identifier] ?: return null
        return if (System.currentTimeMillis() < hit.second) hit.first else null
    }

    /** Opens the page and gets an integrity token, once per session. */
    private suspend fun prepare(): Boolean {
        if (integrity != null && System.currentTimeMillis() < integrityExpiry) return true
        if (!openPage()) {
            ResolveTrace.note("attestation: the page did not load")
            return false
        }
        val challenge = withContext(Dispatchers.IO) { createChallenge() }
        if (challenge == null) {
            ResolveTrace.note("attestation: no challenge")
            return false
        }
        val script = challenge.script
            ?: challenge.url?.let { url -> withContext(Dispatchers.IO) { fetchScript(url) } }
        if (script.isNullOrEmpty()) {
            ResolveTrace.note("attestation: no interpreter")
            return false
        }
        val snapshot = eval(
            "nazlaRun(" + JSONObject.quote(challenge.program) + "," +
                JSONObject.quote(challenge.globalName) + "," + JSONObject.quote(script) + ")"
        )
        if (snapshot.isNullOrEmpty()) {
            ResolveTrace.note("attestation: the program gave no answer")
            return false
        }
        val token = withContext(Dispatchers.IO) { requestIntegrityToken(snapshot) }
        if (token.isNullOrEmpty()) {
            ResolveTrace.note("attestation: no integrity token")
            return false
        }
        integrity = token
        integrityExpiry = System.currentTimeMillis() + INTEGRITY_TTL_MS
        return true
    }

    private suspend fun mint(identifier: String): String? {
        val token = integrity ?: return null
        return eval(
            "nazlaMint(" + JSONObject.quote(token) + "," + JSONObject.quote(identifier) + ")",
            timeoutMs = 8000
        )
    }

    /** Runs one expression in the page and waits for the bridge to answer it. */
    private suspend fun eval(expression: String, timeoutMs: Long = 15000): String? {
        val id = ids.incrementAndGet()
        val answer = CompletableDeferred<String>()
        pending[id] = answer
        val script = "(function(){try{var v=" + expression + ";" +
            "if(v&&v.then){v.then(function(r){NazlaPo.done(" + id + ",String(r));}," +
            "function(e){NazlaPo.fail(" + id + ",String((e&&e.stack)||e));});}" +
            "else{NazlaPo.done(" + id + ",String(v));}}" +
            "catch(e){NazlaPo.fail(" + id + ",String((e&&e.stack)||e));}})()"
        withContext(Dispatchers.Main) {
            view?.evaluateJavascript(script, null)
        }
        return try {
            withTimeoutOrNull(timeoutMs) { answer.await() }
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (error: Throwable) {
            ResolveTrace.note("attestation: " + ResolveTrace.why(error))
            null
        } finally {
            pending.remove(id)
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private suspend fun openPage(): Boolean {
        if (view != null) return true
        val html = runCatching {
            app.assets.open(ASSET).bufferedReader().use { it.readText() }
        }.getOrNull() ?: return false
        val loaded = CompletableDeferred<Unit>()
        withContext(Dispatchers.Main) {
            val web = WebView(app)
            web.settings.javaScriptEnabled = true
            // The page needs no network at all: every call it depends on is made here.
            web.settings.blockNetworkLoads = true
            web.settings.allowFileAccess = false
            web.settings.allowContentAccess = false
            web.addJavascriptInterface(Bridge(), BRIDGE)
            web.webViewClient = object : WebViewClient() {
                override fun onPageFinished(finished: WebView, url: String?) {
                    if (!loaded.isCompleted) loaded.complete(Unit)
                }
            }
            web.loadDataWithBaseURL(ORIGIN, html, "text/html", "utf-8", null)
            view = web
        }
        return withTimeoutOrNull(6000) { loaded.await() } != null
    }

    /** Asks the BotGuard service for a challenge. */
    private fun createChallenge(): YtChallenge? {
        val body = JSONArray().put(REQUEST_KEY).toString()
        val answer = Http.post(CREATE_URL, body, PROTOBUF, JNN_HEADERS, 8000, DESKTOP_UA) ?: return null
        return YtChallenge.parse(answer)
    }

    /** Trades the program's answer for an integrity token. */
    private fun requestIntegrityToken(snapshot: String): String? {
        val body = JSONArray().put(REQUEST_KEY).put(snapshot).toString()
        val answer = Http.post(INTEGRITY_URL, body, PROTOBUF, JNN_HEADERS, 8000, DESKTOP_UA) ?: return null
        val array = runCatching { JSONArray(answer) }.getOrNull() ?: return null
        return array.optString(0).takeIf { it.isNotEmpty() }
    }

    /** The interpreter is sometimes handed over as an address instead of as text. */
    private fun fetchScript(url: String): String? {
        val full = if (url.startsWith("//")) "https:$url" else url
        return Http.text(full, 8000, DESKTOP_UA)
    }

    private fun requestVisitorData(): String? {
        val body = JSONObject()
            .put(
                "context",
                JSONObject().put(
                    "client",
                    JSONObject()
                        .put("clientName", "WEB")
                        .put("clientVersion", VISITOR_CLIENT_VERSION)
                        .put("hl", "en")
                        .put("gl", "US")
                )
            )
            .put("engagementType", "ENGAGEMENT_TYPE_PLAYBACK")
            .toString()
        return Http.post(
            VISITOR_URL,
            body,
            "application/json",
            mapOf(
                "X-YouTube-Client-Name" to "1",
                "X-YouTube-Client-Version" to VISITOR_CLIENT_VERSION
            ),
            6000,
            DESKTOP_UA
        )
    }

    /** The page's way back: it answers by id, so several calls can be in flight. */
    private inner class Bridge {

        @JavascriptInterface
        fun done(id: Int, value: String) {
            pending[id]?.complete(value)
        }

        @JavascriptInterface
        fun fail(id: Int, error: String) {
            pending[id]?.completeExceptionally(IllegalStateException(error.take(160)))
        }
    }

    private companion object {
        const val ASSET = "po_token.html"
        const val BRIDGE = "NazlaPo"
        const val ORIGIN = "https://www.youtube.com"

        const val CREATE_URL = "https://www.youtube.com/api/jnn/v1/Create"
        const val INTEGRITY_URL = "https://www.youtube.com/api/jnn/v1/GenerateIT"
        const val VISITOR_URL = "https://www.youtube.com/youtubei/v1/att/get?prettyPrint=false"

        /** BotGuard's public web key and the request key the web player uses. */
        const val GOOGLE_API_KEY = "AIzaSyDyT5W0Jh49F30Pqqtyfdf7pDLFKLJoAnw"
        const val REQUEST_KEY = "O43z0dpjhgX20SCx4KAo"
        const val PROTOBUF = "application/json+protobuf"

        const val VISITOR_CLIENT_VERSION = "2.20260726.00.00"
        const val DESKTOP_UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) " +
                "Chrome/131.0.0.0 Safari/537.3"

        val JNN_HEADERS = mapOf(
            "x-goog-api-key" to GOOGLE_API_KEY,
            "x-user-agent" to "grpc-web-javascript/0.1",
            "Accept" to "application/json"
        )

        /** The service said 12 hours; keep a margin so a token is never used as it expires. */
        const val INTEGRITY_TTL_MS = 11 * 60 * 60 * 1000L
        const val MINT_TTL_MS = 30 * 60 * 1000L
        const val VISITOR_TTL_MS = 6 * 60 * 60 * 1000L
    }
}
