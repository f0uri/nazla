package com.youssef.nazla.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.youssef.nazla.data.DownloadItem
import com.youssef.nazla.data.HistoryStore
import com.youssef.nazla.data.Reel
import com.youssef.nazla.data.ReelDownloader
import com.youssef.nazla.data.ReelResolver
import com.youssef.nazla.data.Settings
import com.youssef.nazla.data.VideoVariant
import com.youssef.nazla.update.UpdateChecker
import com.youssef.nazla.update.UpdateInfo
import com.youssef.nazla.update.UpdateState
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.io.File

class NazlaViewModel(application: Application) : AndroidViewModel(application) {

    val settings = Settings(application)
    private val history = HistoryStore(application)
    private val resolver = ReelResolver()
    private val downloader = ReelDownloader(application)
    private val updateChecker = UpdateChecker(application)

    val downloads: StateFlow<List<DownloadItem>> = history.items

    sealed class UiState {
        data object Idle : UiState()
        data object Analyzing : UiState()
        data class Ready(val reel: Reel, val selected: VideoVariant) : UiState()
        data class Downloading(val progress: Int) : UiState()
        data class Done(val item: DownloadItem) : UiState()
        data class Error(val key: String) : UiState()
    }

    private val _link = MutableStateFlow("")
    val link: StateFlow<String> = _link

    private val _state = MutableStateFlow<UiState>(UiState.Idle)
    val state: StateFlow<UiState> = _state

    private val _update = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val update: StateFlow<UpdateState> = _update

    private var job: Job? = null
    private var pendingLink: String? = null

    /** One player instance for the whole app, so the mini player resumes without reloading. */
    val player: ExoPlayer = ExoPlayer.Builder(application).build()

    private val _playing = MutableStateFlow<DownloadItem?>(null)
    val playing: StateFlow<DownloadItem?> = _playing

    private val _playerOpen = MutableStateFlow(false)
    val playerOpen: StateFlow<Boolean> = _playerOpen

    fun play(item: DownloadItem) {
        if (_playing.value?.uri != item.uri) {
            player.setMediaItem(MediaItem.fromUri(item.uri))
            player.prepare()
        }
        player.playWhenReady = true
        _playing.value = item
        _playerOpen.value = true
    }

    fun openPlayer() {
        _playerOpen.value = true
    }

    fun closePlayer() {
        _playerOpen.value = false
    }

    fun stopPlayback() {
        player.pause()
        player.clearMediaItems()
        _playing.value = null
        _playerOpen.value = false
    }

    fun togglePlayPause() {
        if (player.isPlaying) player.pause() else player.play()
    }

    override fun onCleared() {
        player.release()
        super.onCleared()
    }

    fun setLink(value: String) {
        _link.value = value
        if (_state.value is UiState.Error || _state.value is UiState.Done) _state.value = UiState.Idle
    }

    fun analyze() {
        val link = _link.value.trim()
        if (_state.value is UiState.Downloading) {
            pendingLink = link
            return
        }
        if (resolver.extractCode(link) == null) {
            _state.value = UiState.Error("INVALID")
            return
        }
        job?.cancel()
        job = viewModelScope.launch {
            _state.value = UiState.Analyzing
            try {
                val reel = resolver.resolve(link)
                val variant = reel.best ?: reel.videos.first()
                _state.value = UiState.Ready(reel, variant)
            } catch (e: ReelResolver.Failure) {
                _state.value = UiState.Error(e.code)
            } catch (e: Exception) {
                _state.value = UiState.Error("NETWORK")
            }
        }
    }

    fun selectVariant(variant: VideoVariant) {
        val current = _state.value
        if (current is UiState.Ready) _state.value = current.copy(selected = variant)
    }

    /** Streams the resolved CDN url. Signed links expire, so a download re-resolves first. */
    fun preview() {
        val current = _state.value
        if (current !is UiState.Ready) return
        player.setMediaItem(MediaItem.fromUri(current.selected.url))
        player.prepare()
        player.playWhenReady = true
        _playing.value = DownloadItem(
            code = current.reel.code,
            title = current.reel.title,
            author = current.reel.author,
            path = "",
            uri = current.selected.url,
            sizeBytes = 0L,
            savedAt = System.currentTimeMillis()
        )
        _playerOpen.value = true
    }

    fun download() {
        val current = _state.value
        if (current !is UiState.Ready) return
        val wantedType = current.selected.type
        job?.cancel()
        job = viewModelScope.launch {
            _state.value = UiState.Downloading(0)
            try {
                val fresh = resolver.resolve(current.reel.pageUrl)
                val variant = fresh.videos.firstOrNull { it.type == wantedType }
                    ?: fresh.best
                    ?: fresh.videos.first()
                val item = downloader.download(fresh, variant) { progress ->
                    _state.value = UiState.Downloading(progress)
                }
                history.add(item)
                _state.value = UiState.Done(item)
                pendingLink?.let { next ->
                    pendingLink = null
                    setLink(next)
                    analyze()
                }
            } catch (e: Exception) {
                _state.value = UiState.Error("DOWNLOAD")
            }
        }
    }

    fun cancel() {
        job?.cancel()
        _state.value = UiState.Idle
    }

    fun deleteItem(uri: String) = history.remove(uri)

    fun clearAll() = history.clear()

    fun checkUpdate() {
        viewModelScope.launch {
            _update.value = UpdateState.Checking
            val result = runCatching { updateChecker.check() }
            _update.value = result.fold(
                onSuccess = { info ->
                    if (info != null && info.versionCode > com.youssef.nazla.BuildConfig.VERSION_CODE.toLong()) {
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

    fun canInstall(): Boolean = updateChecker.canInstall()
    fun openInstallPermission() = updateChecker.openInstallPermission()
}
