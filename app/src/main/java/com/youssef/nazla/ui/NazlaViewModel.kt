package com.youssef.nazla.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import com.youssef.nazla.BuildConfig
import com.youssef.nazla.data.DownloadItem
import com.youssef.nazla.data.Durations
import com.youssef.nazla.data.HistoryStore
import com.youssef.nazla.data.Http
import com.youssef.nazla.data.Reel
import com.youssef.nazla.data.ReelDownloader
import com.youssef.nazla.data.ReelResolver
import com.youssef.nazla.data.ResolveCache
import com.youssef.nazla.data.ResolveTrace
import com.youssef.nazla.data.Settings
import com.youssef.nazla.data.Thumbs
import com.youssef.nazla.data.VideoVariant
import com.youssef.nazla.update.UpdateChecker
import com.youssef.nazla.update.UpdateInfo
import com.youssef.nazla.update.UpdateState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class NazlaViewModel(application: Application) : AndroidViewModel(application) {

    val settings = Settings(application)
    private val history = HistoryStore(application)
    private val resolver = ReelResolver(application)
    private val downloader = ReelDownloader(application)
    private val updateChecker = UpdateChecker(application)

    val downloads: StateFlow<List<DownloadItem>> = history.items

    sealed interface Stage {
        data object Idle : Stage
        data object Resolving : Stage
        data class Ready(val reel: Reel, val variant: VideoVariant) : Stage
        data class Saving(
            val percent: Int,
            val written: Long,
            val total: Long,
            /** True while the picture and the sound are being put back together. */
            val merging: Boolean = false
        ) : Stage
        data class Saved(val item: DownloadItem) : Stage
        data class Failed(val key: String) : Stage
    }

    sealed interface Confirm {
        data class Delete(val item: DownloadItem) : Confirm
        data object ClearAll : Confirm
    }

    data class Playback(
        val item: DownloadItem,
        val streaming: Boolean,
        val playing: Boolean,
        val buffering: Boolean,
        val positionMs: Long,
        val durationMs: Long
    ) {
        val progress: Float
            get() = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    }

    /** One pass at a time: the history screen is composed again on every tab switch. */
    private var backfilling = false

    private val _stage = MutableStateFlow<Stage>(Stage.Idle)
    val stage: StateFlow<Stage> = _stage

    private val _link = MutableStateFlow("")
    val link: StateFlow<String> = _link

    private val _toast = MutableStateFlow<String?>(null)
    val toast: StateFlow<String?> = _toast

    private val _sheetItem = MutableStateFlow<DownloadItem?>(null)
    val sheetItem: StateFlow<DownloadItem?> = _sheetItem

    private val _confirm = MutableStateFlow<Confirm?>(null)
    val confirm: StateFlow<Confirm?> = _confirm

    private val _languagePicker = MutableStateFlow(false)
    val languagePicker: StateFlow<Boolean> = _languagePicker

    private val _qualityPicker = MutableStateFlow(false)
    val qualityPicker: StateFlow<Boolean> = _qualityPicker

    private val _textPicker = MutableStateFlow(false)
    val textPicker: StateFlow<Boolean> = _textPicker

    private val _update = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val update: StateFlow<UpdateState> = _update

    private val _playerError = MutableStateFlow<String?>(null)
    val playerError: StateFlow<String?> = _playerError

    private val _muted = MutableStateFlow(false)
    val muted: StateFlow<Boolean> = _muted

    /** One player for the whole app, so the mini player resumes where it stopped. */
    val player: ExoPlayer = ExoPlayer.Builder(application).build().apply {
        repeatMode = if (settings.loop.value) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
    }

    private val _playback = MutableStateFlow<Playback?>(null)
    val playback: StateFlow<Playback?> = _playback

    /** Width / height of the video actually loaded, so the frame can match it exactly. */
    private val _videoRatio = MutableStateFlow(0f)
    val videoRatio: StateFlow<Float> = _videoRatio

    private val _playerOpen = MutableStateFlow(false)
    val playerOpen: StateFlow<Boolean> = _playerOpen

    private var job: Job? = null
    private var pendingLink: String? = null

    /** The words a share carried besides the link; Pinterest's search needs the pin's title. */
    private var shareHint: String? = null
    private var lastReel: Reel? = null
    private var localDurationMs = 0L

    /** How many times this playback has re-resolved itself without the person asking. */
    private var streamAttempts = 0

    /** Files already fetched for playback, by video and quality, so a save does not refetch. */
    private val prepared = HashMap<String, File>()

    private var previewJob: Job? = null

    /** True while a preview is being fetched: the player has nothing to report until then. */
    @Volatile
    private var preparing = false

    /** The variant whose file is being fetched right now, so the fetch is started once. */
    private var preparingKey: String? = null

    init {
        Http.warm()
        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) = sync()
            override fun onVideoSizeChanged(videoSize: androidx.media3.common.VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    _videoRatio.value =
                        videoSize.width * videoSize.pixelWidthHeightRatio / videoSize.height
                }
            }
            override fun onPlaybackStateChanged(playbackState: Int) = sync()
            override fun onPlayerError(error: PlaybackException) {
                val current = _playback.value ?: return
                val detail = error.cause?.message.orEmpty()
                // The card is the only place he can read this, so the reason goes there too.
                ResolveTrace.note("player: " + error.errorCodeName + " " + detail.take(90))
                if (!current.streaming) {
                    _playerError.value = "FAILED"
                    return
                }
                // A link can go stale between the resolve and the first byte. One silent retry
                // with a fresh link costs a second and saves the card entirely.
                if (streamAttempts < 1) {
                    streamAttempts += 1
                    refreshStream()
                    return
                }
                val code = Regex("Response code: (\\d{3})").find(detail)?.groupValues?.get(1)
                _playerError.value = when (error.errorCode) {
                    PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS ->
                        if (code != null) "REJECTED $code" else "REJECTED"
                    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
                    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT -> "NETWORK"
                    else -> "EXPIRED"
                }
            }
        })
        viewModelScope.launch {
            while (isActive) {
                if (_playback.value != null) sync()
                delay(400)
            }
        }
    }

    private fun sync() {
        if (preparing) return
        val current = _playback.value ?: return
        // A saved file has a real length in its own header. A stream may not: then the
        // player is asked, and an unknown length stays zero so the interface shows nothing
        // instead of a number that was never measured.
        val duration = if (current.item.path.isNotEmpty() && localDurationMs > 0) {
            localDurationMs
        } else {
            player.duration.coerceAtLeast(0L)
        }
        _playback.value = current.copy(
            playing = player.isPlaying,
            buffering = player.playbackState == Player.STATE_BUFFERING,
            positionMs = player.currentPosition.coerceAtLeast(0L),
            durationMs = duration
        )
    }

    /** Reads the clipboard and drops the first Instagram link it finds. */
    fun pasteFromClipboard() {
        val context = getApplication<Application>()
        val clip = context.getSystemService(android.content.ClipboardManager::class.java)
        val text = clip?.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString()
        if (text.isNullOrBlank()) {
            _stage.value = Stage.Failed("EMPTY")
            return
        }
        setLink(text.trim())
    }

    /** Screenshot harness only: puts the view model in a given state without any network. */
    @androidx.annotation.VisibleForTesting
    fun debugState(
        stage: Stage? = null,
        sheet: DownloadItem? = null,
        confirm: Confirm? = null,
        picker: Boolean? = null,
        playback: Playback? = null,
        open: Boolean? = null,
        toastKey: String? = null
    ) {
        stage?.let { _stage.value = it }
        sheet?.let { _sheetItem.value = it }
        confirm?.let { _confirm.value = it }
        picker?.let { _languagePicker.value = it }
        playback?.let { _playback.value = it }
        open?.let { _playerOpen.value = it }
        toastKey?.let { _toast.value = it }
    }

    fun setLink(value: String, shareText: String? = null) {
        shareHint = shareText
        if (_playback.value?.streaming == true) stopPlayback()
        _link.value = value
        // Clearing the field puts the screen back to its empty state: the player goes
        // with the link, so no empty frame is left behind.
        if (value.isBlank()) {
            stopPlayback()
            _stage.value = Stage.Idle
            return
        }
        val current = _stage.value
        if (current is Stage.Failed || current is Stage.Saved) _stage.value = Stage.Idle
    }

    /** Share target and paste both land here. */
    fun analyze() {
        val link = _link.value.trim()
        if (link.isEmpty()) {
            _stage.value = Stage.Failed("EMPTY")
            return
        }
        if (BuildConfig.DEBUG && link == "test://resolving") {
            _stage.value = Stage.Resolving
            return
        }
        if (_stage.value is Stage.Saving) {
            pendingLink = link
            return
        }
        // Debug builds only: a local file drives the same downstream path as a fetch,
        // so the player can be exercised without Instagram.
        if (BuildConfig.DEBUG && link.startsWith("file://")) {
            val reel = com.youssef.nazla.data.Reel(
                code = "TEST",
                pageUrl = link,
                title = "test clip",
                author = "test.user",
                thumbnail = "",
                videos = listOf(com.youssef.nazla.data.VideoVariant(101, link, 1080))
            )
            _stage.value = Stage.Ready(reel, reel.videos.first())
            playInline()
            return
        }
        if (!resolver.supports(link)) {
            _stage.value = Stage.Failed("INVALID")
            return
        }
        job?.cancel()
        job = viewModelScope.launch {
            _stage.value = Stage.Resolving
            try {
                val reel = resolver.resolve(link, shareHint)
                lastReel = reel
                dropOtherPrepared(reel.code)
                val variant = pickVariant(reel)
                if (variant == null) {
                    _stage.value = Stage.Failed("NO_VIDEO")
                } else {
                    _stage.value = Stage.Ready(reel, variant)
                    // The preview card hosts the player, so the fetch starts playback there.
                    playInline()
                }
            } catch (e: ReelResolver.Failure) {
                _stage.value = Stage.Failed(e.code)
            } catch (e: Exception) {
                _stage.value = Stage.Failed("NETWORK")
            }
        }
    }

    /**
     * Called when the home screen is composed again. The player belongs to this ViewModel,
     * so it outlives the screen; the surface does not. If the source was dropped, it is set
     * again and prepared paused, which is what puts the first frame back on screen.
     */
    fun restorePreview() {
        val current = _stage.value as? Stage.Ready ?: return
        if (player.currentMediaItem != null) {
            sync()
            return
        }
        if (current.variant.localFirst) {
            val file = prepared[key(current.reel, current.variant)]
            if (file != null && file.exists() && file.length() > 0) {
                playLocal(playbackItem(current), file)
                player.playWhenReady = false
                _playback.value = _playback.value?.copy(playing = false)
            } else {
                prepareAndPlay(current)
            }
            return
        }
        val item = playbackItem(current)
        setStream(current.variant)
        player.playWhenReady = false
        player.volume = if (_muted.value) 0f else 1f
        _playback.value = Playback(
            item, streaming = true, playing = false, buffering = true,
            positionMs = 0L, durationMs = 0L
        )
    }

    /**
     * Hands the player the stream, or both streams when YouTube sent the picture and the sound
     * apart. ExoPlayer merges them live, so the preview keeps its sound before anything is saved.
     */
    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    private fun setStream(variant: VideoVariant) {
        // The file is fetched with the app's own HTTP client - the one that asked YouTube for
        // the link and then checked that it starts downloading. The media host signs a link for
        // the address that asked for it, and ExoPlayer's own connection left from a different
        // one on his carrier, which is the 403 the card showed.
        val http = OkHttpDataSource.Factory(Http.client)
        if (!variant.userAgent.isNullOrEmpty()) http.setUserAgent(variant.userAgent)
        val factory = ProgressiveMediaSource.Factory(
            DefaultDataSource.Factory(getApplication<Application>(), http)
        )
        val sound = variant.audioUrl
        if (sound.isNullOrEmpty()) {
            player.setMediaSource(factory.createMediaSource(MediaItem.fromUri(variant.url)))
        } else {
            player.setMediaSource(
                MergingMediaSource(
                    factory.createMediaSource(MediaItem.fromUri(variant.url)),
                    factory.createMediaSource(MediaItem.fromUri(sound))
                )
            )
        }
        player.prepare()
    }

    private fun key(reel: Reel, variant: VideoVariant): String =
        reel.code + "|" + variant.height + "|" + variant.type

    /**
     * Fetches the file, then plays it.
     *
     * YouTube signs a media link for the connection that asked for it, and the player's own
     * connection was refused with 403 even when the resolver had just downloaded the first
     * kilobytes of the same link. Fetching with the app's client and playing the saved file
     * removes that second connection from the path.
     */
    private fun prepareAndPlay(current: Stage.Ready) {
        val id = key(current.reel, current.variant)
        val ready = prepared[id]
        if (ready != null && ready.exists() && ready.length() > 0) {
            playLocal(playbackItem(current), ready)
            return
        }
        // The screen asks again every time it is composed, and each ask used to cancel the
        // fetch that was already running: on a long video the file never arrived. One fetch
        // per variant is enough, and the asks that follow wait for it.
        if (preparingKey == id) return
        preparingKey = id
        preparing = true
        _playback.value = Playback(
            playbackItem(current),
            streaming = false,
            playing = false,
            buffering = true,
            positionMs = 0L,
            durationMs = 0L
        )
        previewJob?.cancel()
        previewJob = viewModelScope.launch {
            try {
                val file = withContext(Dispatchers.IO) {
                    downloader.fetchToCache(current.reel, current.variant)
                }
                prepared[id] = file
                preparing = false
                preparingKey = null
                playLocal(playbackItem(current), file)
            } catch (e: Exception) {
                preparing = false
                preparingKey = null
                // The downloader and the session already named the step that failed; only
                // speak when neither did.
                val said = ResolveTrace.last
                if (!said.startsWith("download") && !said.startsWith("sabr")) {
                    ResolveTrace.note("preview " + ResolveTrace.why(e))
                }
                _playback.value = null
                _playerError.value = "FAILED"
            }
        }
    }

    /** Plays a file that is already on the phone. */
    private fun playLocal(item: DownloadItem, file: File) {
        val uri = Uri.fromFile(file).toString()
        player.setMediaItem(MediaItem.fromUri(uri))
        player.prepare()
        player.playWhenReady = true
        player.volume = if (_muted.value) 0f else 1f
        _playback.value = Playback(
            item.copy(path = file.absolutePath, uri = uri),
            streaming = false,
            playing = true,
            buffering = true,
            positionMs = 0L,
            durationMs = 0L
        )
    }

    /** Cache files belong to one video; a new link makes the old ones dead weight. */
    private fun dropOtherPrepared(code: String) {
        val keep = code + "|"
        prepared.entries.filter { !it.key.startsWith(keep) }.forEach { entry ->
            prepared.remove(entry.key)
            runCatching { entry.value.delete() }
        }
    }

    private fun playbackItem(current: Stage.Ready): DownloadItem = DownloadItem(
        code = current.reel.code,
        title = current.reel.title,
        author = current.reel.author,
        path = "",
        uri = current.variant.url,
        sizeBytes = 0L,
        savedAt = System.currentTimeMillis(),
        thumbnail = current.reel.thumbnail,
        sourceUrl = current.reel.pageUrl
    )

    /** Streams the resolved CDN file. Nothing is written to the phone here. */
    fun preview() {
        val current = _stage.value
        if (current !is Stage.Ready) return
        streamAttempts = 0
        _playerError.value = null
        if (current.variant.localFirst) {
            prepareAndPlay(current)
            _playerOpen.value = true
            return
        }
        val item = DownloadItem(
            code = current.reel.code,
            title = current.reel.title,
            author = current.reel.author,
            path = "",
            uri = current.variant.url,
            sizeBytes = 0L,
            savedAt = System.currentTimeMillis(),
            thumbnail = current.reel.thumbnail,
            sourceUrl = current.reel.pageUrl
        )
        setStream(current.variant)
        player.playWhenReady = true
        player.volume = if (_muted.value) 0f else 1f
        _playback.value = Playback(item, streaming = true, playing = true, buffering = true, positionMs = 0L, durationMs = 0L)
        _playerOpen.value = true
    }

    /** Starts the resolved stream inside the preview card, without opening the full-screen player. */
    fun playInline() {
        val current = _stage.value
        if (current !is Stage.Ready) return
        streamAttempts = 0
        _playerError.value = null
        if (current.variant.localFirst) {
            prepareAndPlay(current)
            return
        }
        val item = DownloadItem(
            code = current.reel.code,
            title = current.reel.title,
            author = current.reel.author,
            path = "",
            uri = current.variant.url,
            sizeBytes = 0L,
            savedAt = System.currentTimeMillis(),
            thumbnail = current.reel.thumbnail,
            sourceUrl = current.reel.pageUrl
        )
        setStream(current.variant)
        player.playWhenReady = true
        player.volume = if (_muted.value) 0f else 1f
        _playback.value = Playback(item, streaming = true, playing = true, buffering = true, positionMs = 0L, durationMs = 0L)
    }

    fun play(item: DownloadItem) {
        _playerError.value = null
        if (item.path.isNotEmpty()) {
            viewModelScope.launch {
                val measured = withContext(Dispatchers.IO) {
                    Durations.of(getApplication(), item.uri)
                }
                if (_playback.value?.item?.uri == item.uri) {
                    localDurationMs = measured
                    sync()
                }
            }
        } else {
            localDurationMs = 0L
        }
        if (_playback.value?.item?.uri != item.uri) {
            player.setMediaItem(MediaItem.fromUri(item.uri))
            player.prepare()
        }
        player.playWhenReady = true
        player.volume = if (_muted.value) 0f else 1f
        _playback.value = Playback(item, streaming = false, playing = true, buffering = true, positionMs = player.currentPosition, durationMs = localDurationMs)
        _playerOpen.value = true
        backfillPoster(item)
    }

    /** A signed CDN link expires; this asks the page again and keeps the position. */
    private fun refreshStream() {
        val reel = lastReel ?: return
        viewModelScope.launch {
            val at = player.currentPosition
            val wasPlaying = player.isPlaying
            runCatching { resolver.resolve(reel.pageUrl) }.onSuccess { fresh ->
                lastReel = fresh
                val variant = fresh.videos.firstOrNull { it.type == (reel.best?.type ?: 101) }
                    ?: fresh.best
                    ?: fresh.videos.firstOrNull()
                if (variant != null) {
                    setStream(variant)
                    player.seekTo(at)
                    player.playWhenReady = wasPlaying
                    _playback.value = _playback.value?.copy(item = _playback.value!!.item.copy(uri = variant.url))
                    _playerError.value = null
                }
            }
        }
    }

    fun retryPlayback() {
        streamAttempts = 0
        _playerError.value = null
        if (_playback.value?.streaming == true) refreshStream() else player.prepare()
    }

    fun download() {
        val current = _stage.value
        if (current !is Stage.Ready) return
        val wantedType = current.variant.type
        if (settings.wifiOnly.value && !onWifi()) {
            _stage.value = Stage.Failed("WIFI_ONLY")
            return
        }
        job?.cancel()
        job = viewModelScope.launch {
            _stage.value = Stage.Saving(0, 0L, 0L)
            try {
                val fresh = resolver.resolve(current.reel.pageUrl)
                val variant = fresh.videos.firstOrNull { it.type == wantedType }
                    ?: fresh.best
                    ?: fresh.videos.firstOrNull()
                    ?: throw IllegalStateException("no variant")
                val already = prepared[key(fresh, variant)]
                val item = downloader.download(
                    fresh,
                    variant,
                    onProgress = { written, total, merging ->
                        val percent = if (total > 0) ((written * 100) / total).toInt().coerceIn(0, 100) else 0
                        _stage.value = Stage.Saving(percent, written, total, merging)
                    },
                    prepared = already
                )
                // The frame comes from the file that was just written, always. The service's
                // own poster is a signed CDN link: it stops loading, and the row it belonged to
                // fell back to the gradient with nothing on it.
                val poster = withContext(Dispatchers.IO) {
                    Thumbs.fromVideo(getApplication(), item.uri, item.code)
                }
                val saved = if (poster.isNullOrEmpty()) item else item.copy(thumbnail = poster)
                if (item.thumbnail.isEmpty() && saved.thumbnail.isNotEmpty()) {
                    ResolveCache.putThumbnail(fresh.pageUrl, saved.thumbnail)
                }
                history.add(saved)
                val shown = _playback.value
                if (saved.thumbnail.isNotEmpty() && shown?.item?.code == saved.code) {
                    _playback.value = shown.copy(item = shown.item.copy(thumbnail = saved.thumbnail))
                }
                _stage.value = Stage.Saved(saved)
                pendingLink?.let { next ->
                    pendingLink = null
                    setLink(next)
                    analyze()
                }
            } catch (e: Exception) {
                if (com.youssef.nazla.data.ResolveTrace.last.isBlank() ||
                    !com.youssef.nazla.data.ResolveTrace.last.startsWith("download")
                ) {
                    com.youssef.nazla.data.ResolveTrace.note(
                        "download " + com.youssef.nazla.data.ResolveTrace.why(e)
                    )
                }
                _stage.value = Stage.Failed("DOWNLOAD")
            }
        }
    }

    /**
     * A row with no usable poster gets one from its file, if the file is still there.
     *
     * Rows saved before the frame was taken carry the service's link instead, and that link has
     * long expired, so "no poster" means "not one of ours that still exists".
     */
    private fun backfillPoster(item: DownloadItem) {
        if (Thumbs.isLocal(item.thumbnail)) return
        viewModelScope.launch {
            val poster = withContext(Dispatchers.IO) {
                Thumbs.fromVideo(getApplication(), item.uri, item.code)
            } ?: return@launch
            history.update(item.copy(thumbnail = poster))
            val current = _playback.value
            if (current?.item?.uri == item.uri) {
                _playback.value = current.copy(item = current.item.copy(thumbnail = poster))
            }
        }
    }

    /** The whole list, once, when the history is opened: every row without a usable poster. */
    fun backfillLibraryPosters() {
        if (backfilling) return
        backfilling = true
        viewModelScope.launch {
            try {
                val missing = downloads.value.filterNot { Thumbs.isLocal(it.thumbnail) }
                for (item in missing) {
                    val poster = withContext(Dispatchers.IO) {
                        Thumbs.fromVideo(getApplication(), item.uri, item.code)
                    } ?: continue
                    history.update(item.copy(thumbnail = poster))
                }
            } finally {
                backfilling = false
            }
        }
    }

    private fun onWifi(): Boolean {
        val manager = getApplication<Application>()
            .getSystemService(android.net.ConnectivityManager::class.java) ?: return false
        val network = manager.activeNetwork ?: return false
        val caps = manager.getNetworkCapabilities(network) ?: return false
        return caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI)
    }

    /** The saved quality preference chooses among the variants Instagram lists. */
    private fun pickVariant(reel: Reel): VideoVariant? {
        val videos = reel.videos
        if (videos.isEmpty()) return null
        return when (settings.quality.value) {
            "1080" -> videos.firstOrNull { it.height >= 1080 } ?: reel.best
            "720" -> videos.firstOrNull { it.height in 700..1000 } ?: reel.best
            else -> reel.best
        } ?: videos.first()
    }

    fun cancel() {
        job?.cancel()
        _stage.value = Stage.Idle
        _toast.value = "CANCELED"
    }

    fun openPlayer() {
        _playerOpen.value = true
    }

    fun closePlayer() {
        _playerOpen.value = false
    }

    fun togglePlayPause() {
        if (player.isPlaying) player.pause() else player.play()
        sync()
    }

    fun stopPlayback() {
        player.pause()
        player.clearMediaItems()
        _playback.value = null
        _playerOpen.value = false
    }

    fun seekTo(fraction: Float) {
        val duration = player.duration
        if (duration > 0) player.seekTo((duration * fraction.coerceIn(0f, 1f)).toLong())
        sync()
    }

    /** Repeats the current reel; the choice is remembered across reels and launches. */
    fun toggleLoop() {
        val on = !settings.loop.value
        settings.setLoop(on)
        player.repeatMode = if (on) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
    }

    fun toggleMute() {
        _muted.value = !_muted.value
        player.volume = if (_muted.value) 0f else 1f
    }

    fun showToast(key: String) {
        _toast.value = key
    }

    fun clearToast() {
        _toast.value = null
    }

    fun openSheet(item: DownloadItem) {
        _sheetItem.value = item
    }

    fun closeSheet() {
        _sheetItem.value = null
    }

    /** The X on a history row deletes that record outright. */
    fun deleteItem(item: DownloadItem) {
        history.remove(item.uri)
        _toast.value = "DELETED"
    }

    fun askDelete(item: DownloadItem) {
        _sheetItem.value = null
        _confirm.value = Confirm.Delete(item)
    }

    fun askClearAll() {
        _confirm.value = Confirm.ClearAll
    }

    fun dismissConfirm() {
        _confirm.value = null
    }

    fun confirmDelete() {
        val target = (_confirm.value as? Confirm.Delete)?.item ?: return
        history.remove(target.uri)
        _confirm.value = null
        _toast.value = "DELETED"
    }

    fun confirmClearAll() {
        history.clear()
        _confirm.value = null
        _toast.value = "CLEARED"
    }

    fun openLanguagePicker() {
        _languagePicker.value = true
    }

    fun closeLanguagePicker() {
        _languagePicker.value = false
    }

    fun openTextPicker() {
        _textPicker.value = true
    }

    fun closeTextPicker() {
        _textPicker.value = false
    }

    fun openQualityPicker() {
        _qualityPicker.value = true
    }

    fun closeQualityPicker() {
        _qualityPicker.value = false
    }

    fun shareLink(item: DownloadItem) {
        _sheetItem.value = null
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, item.pageUrl)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            getApplication<Application>().startActivity(
                Intent.createChooser(intent, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    fun openInInstagram(item: DownloadItem) {
        _sheetItem.value = null
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(item.pageUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { getApplication<Application>().startActivity(intent) }
    }

    /** Copies the saved file to a folder the user picks, through the system document picker. */
    fun copyTo(target: Uri, item: DownloadItem) {
        _sheetItem.value = null
        viewModelScope.launch {
            val ok = runCatching {
                val source = Uri.parse(item.uri)
                getApplication<Application>().contentResolver.openInputStream(source)?.use { input ->
                    getApplication<Application>().contentResolver.openOutputStream(target)?.use { output ->
                        input.copyTo(output)
                    }
                } ?: throw IllegalStateException("no source")
            }.isSuccess
            _toast.value = if (ok) "COPIED" else "COPY_FAILED"
        }
    }

    /** Runs on every app open: quiet when there is nothing new. */
    fun checkQuietly() {
        viewModelScope.launch {
            runCatching { updateChecker.check() }.onFailure {
                android.util.Log.w("NazlaUpdate", "quiet check failed: ${it.javaClass.simpleName} ${it.message}")
            }.onSuccess { info ->
                android.util.Log.i("NazlaUpdate", "quiet check saw ${info?.versionCode} installed ${BuildConfig.VERSION_CODE}")
                if (info != null && info.versionCode > BuildConfig.VERSION_CODE.toLong()) {
                    _update.value = UpdateState.Available(info)
                    runCatching { updateChecker.notifyOnce(info) }
                }
            }
        }
    }

    fun checkUpdate() {
        viewModelScope.launch {
            _update.value = UpdateState.Checking
            val result = runCatching { updateChecker.check() }
            _update.value = result.fold(
                onSuccess = { info ->
                    if (info != null && info.versionCode > BuildConfig.VERSION_CODE.toLong()) {
                        UpdateState.Available(info)
                    } else {
                        UpdateState.UpToDate
                    }
                },
                onFailure = { UpdateState.Failed(it.message ?: "error") }
            )
        }
    }

    fun downloadUpdate(info: UpdateInfo) {
        viewModelScope.launch {
            _update.value = UpdateState.Downloading(0)
            val result = runCatching {
                updateChecker.download(info) { progress ->
                    _update.value = UpdateState.Downloading(progress)
                }
            }
            _update.value = result.fold(
                onSuccess = { file -> UpdateState.Ready(file, info) },
                onFailure = { UpdateState.Failed(it.message ?: "download") }
            )
        }
    }

    fun installUpdate(file: File) {
        if (updateChecker.canInstall()) updateChecker.install(file) else updateChecker.openInstallPermission()
    }

    override fun onCleared() {
        player.release()
        super.onCleared()
    }

    /**
     * Runs last, after every field exists: viewModelScope dispatches immediately on the
     * main thread, so an earlier call read the update checker before it was built and
     * the check died silently inside runCatching.
     */
    init {
        checkQuietly()
    }

}
