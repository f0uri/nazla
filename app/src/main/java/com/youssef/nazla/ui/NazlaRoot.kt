package com.youssef.nazla.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.youssef.nazla.data.DownloadItem
import com.youssef.nazla.ui.components.DynamicIsland
import com.youssef.nazla.ui.components.FloatingTabBar
import com.youssef.nazla.ui.components.FloatingUpdateNotice
import com.youssef.nazla.ui.components.InlineTitle
import com.youssef.nazla.ui.components.IslandState
import com.youssef.nazla.ui.components.MiniPlayer
import com.youssef.nazla.ui.components.NazlaSheet
import com.youssef.nazla.ui.components.NazlaTab
import com.youssef.nazla.ui.components.NazlaToast
import com.youssef.nazla.ui.components.SheetAction
import com.youssef.nazla.ui.components.islandHeight
import com.youssef.nazla.ui.screens.HomeScreen
import com.youssef.nazla.ui.screens.LibraryScreen
import com.youssef.nazla.ui.screens.PlayerScreen
import com.youssef.nazla.ui.screens.SettingsScreen
import com.youssef.nazla.ui.theme.LocalNazla
import com.youssef.nazla.update.UpdateState
import com.youssef.nazla.ui.theme.LocalTextStep
import com.youssef.nazla.ui.theme.TypeSteps
import kotlinx.coroutines.delay

@Composable
fun NazlaRoot(
    vm: NazlaViewModel,
    dark: Boolean,
    onRecreate: () -> Unit,
    initialTab: NazlaTab = NazlaTab.HOME
) {
    val english by vm.settings.english.collectAsState()
    val soundOn by vm.settings.sound.collectAsState()
    val hapticsOn by vm.settings.haptics.collectAsState()
    val s = stringsFor(english)
    val x = extraFor(english)
    val p = LocalNazla.current

    SideEffect {
        Feedback.sound = soundOn
        Feedback.haptics = hapticsOn
    }

    val stage by vm.stage.collectAsState()
    val playback by vm.playback.collectAsState()
    val playerOpen by vm.playerOpen.collectAsState()
    val sheetItem by vm.sheetItem.collectAsState()
    val confirm by vm.confirm.collectAsState()
    val picker by vm.languagePicker.collectAsState()
    val qualityPicker by vm.qualityPicker.collectAsState()
    val textPicker by vm.textPicker.collectAsState()
    val textStep by vm.settings.textStep.collectAsState()
    val update by vm.update.collectAsState()
    val quality by vm.settings.quality.collectAsState()
    val toast by vm.toast.collectAsState()
    var tab by remember { mutableStateOf(initialTab) }
    var pendingCopy by remember { mutableStateOf<DownloadItem?>(null) }

    val createDoc = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("video/mp4")
    ) { uri ->
        val target = pendingCopy
        if (uri != null && target != null) vm.copyTo(uri, target)
        pendingCopy = null
    }

    val islandState = when (stage) {
        is NazlaViewModel.Stage.Idle -> IslandState.Idle
        is NazlaViewModel.Stage.Ready -> IslandState.Idle
        // The fetch reports on the CTA itself, so the pill stays out of the way.
        is NazlaViewModel.Stage.Resolving -> IslandState.Idle
        is NazlaViewModel.Stage.Saving -> IslandState.Saving
        is NazlaViewModel.Stage.Saved -> IslandState.Done
        is NazlaViewModel.Stage.Failed -> IslandState.Error
    }
    // The pill only appears while it has something to say, as the spec asks.
    val bandHeight by animateDpAsState(
        targetValue = if (islandState == IslandState.Idle) 0.dp else islandHeight(islandState),
        animationSpec = spring(dampingRatio = 0.86f, stiffness = 320f),
        label = "islandBand"
    )
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    LaunchedEffect(toast) {
        if (toast != null) {
            delay(1800)
            vm.clearToast()
        }
    }

    CompositionLocalProvider(LocalStrings provides s, LocalExtra provides x) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(p.bg)
        ) {
            val screenWidth = maxWidth
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = statusTop + bandHeight + 8.dp)
            ) {
                if (tab != NazlaTab.HOME) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp * TypeSteps.ratio(LocalTextStep.current).coerceIn(1f, 2.2f))
                            .padding(vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        InlineTitle(text = if (tab == NazlaTab.LIBRARY) s.tabLibrary else s.tabSettings)
                    }
                }
                Box(modifier = Modifier.fillMaxSize()) {
                    when (tab) {
                        NazlaTab.HOME -> HomeScreen(vm = vm, onOpenLibrary = { tab = NazlaTab.LIBRARY })
                        NazlaTab.LIBRARY -> LibraryScreen(vm = vm)
                        NazlaTab.SETTINGS -> SettingsScreen(vm = vm, dark = dark)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(18.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(p.bg.copy(alpha = 0.95f), Color.Transparent)
                                )
                            )
                    )
                }
            }

            if (islandState != IslandState.Idle) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = statusTop + 6.dp)
                ) {
                    DynamicIsland(
                    state = islandState,
                    title = when (islandState) {
                        IslandState.Fetching -> s.islandFetching
                        IslandState.Saving -> s.islandSaving
                        IslandState.Done -> s.islandDone
                        IslandState.Error -> s.islandError
                        IslandState.Idle -> s.islandIdle
                    },
                    sub = when (val current = stage) {
                        is NazlaViewModel.Stage.Saving -> ltr(
                            listOfNotNull(
                                "${current.percent}%",
                                if (current.total > 0) {
                                    "${formatBytes(current.written)} / ${formatBytes(current.total)}"
                                } else {
                                    null
                                }
                            ).joinToString(" · ")
                        )
                        is NazlaViewModel.Stage.Resolving -> s.islandFetchingSub
                        is NazlaViewModel.Stage.Failed -> errorLine(current.key, s, x)
                        else -> ""
                    },
                        progress = (stage as? NazlaViewModel.Stage.Saving)?.let { it.percent / 100f },
                        onCancel = vm::cancel,
                        maxWidth = screenWidth
                    )
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 14.dp, start = 16.dp, end = 16.dp)
            ) {
                val notice = when (val u = update) {
                    is UpdateState.Available -> s.settingsAvailable.format(u.info.versionName) to
                        (s.noticeDownload to { vm.downloadUpdate(u.info) })
                    is UpdateState.Ready -> s.settingsUpdateReady.format(u.info.versionName) to
                        (s.noticeInstall to { vm.installUpdate(u.file) })
                    else -> null
                }
                if (notice != null) {
                    FloatingUpdateNotice(
                        text = notice.first,
                        action = notice.second.first,
                        onAction = notice.second.second
                    )
                    Spacer(Modifier.height(8.dp))
                }
                val current = playback
                if (current != null && !playerOpen) {
                    MiniPlayer(
                        title = current.item.title.ifEmpty { current.item.code },
                        sub = if (current.durationMs > 0) {
                            ltr("${formatDuration(current.positionMs)} · ${formatDuration(current.durationMs)}")
                        } else {
                            s.miniStopped
                        },
                        thumbUrl = current.item.thumbnail,
                        playing = current.playing,
                        progress = current.progress,
                        onToggle = vm::togglePlayPause,
                        onOpen = vm::openPlayer,
                        onClose = vm::stopPlayback
                    )
                    Spacer(Modifier.height(8.dp))
                }
                FloatingTabBar(
                    current = tab,
                    onSelect = { tab = it },
                    labels = listOf(s.tabHome, s.tabLibrary, s.tabSettings)
                )
            }

            NazlaToast(
                text = toastText(toast, s),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = if (playback != null && !playerOpen) 162.dp else 96.dp)
            )

            if (playerOpen) {
                PlayerScreen(vm = vm)
            }

            val sheet = sheetItem
            NazlaSheet(
                visible = sheet != null,
                onDismiss = vm::closeSheet,
                title = sheet?.title?.ifEmpty { sheet?.code },
                message = null,
                cancelLabel = s.cancel
            ) {
                if (sheet != null) {
                    SheetAction(
                        icon = Icons.Rounded.PlayArrow,
                        label = s.mediaPlay,
                        primary = true,
                        divider = false
                    ) {
                        vm.closeSheet()
                        vm.play(sheet)
                    }
                    SheetAction(icon = Icons.Rounded.SaveAlt, label = s.sheetSaveCopy) {
                        pendingCopy = sheet
                        createDoc.launch("nazla-${sheet.code}.mp4")
                    }
                    SheetAction(icon = Icons.Rounded.DeleteOutline, label = s.remove, danger = true) {
                        vm.askDelete(sheet)
                    }
                }
            }

            val question = confirm
            NazlaSheet(
                visible = question != null,
                onDismiss = vm::dismissConfirm,
                title = when (question) {
                    is NazlaViewModel.Confirm.Delete -> s.sheetDeleteTitle
                    is NazlaViewModel.Confirm.ClearAll -> s.sheetClearTitle
                    null -> null
                },
                message = when (question) {
                    is NazlaViewModel.Confirm.Delete -> s.sheetDeleteMsg
                    is NazlaViewModel.Confirm.ClearAll -> s.sheetClearMsg
                    null -> null
                },
                cancelLabel = s.cancel
            ) {
                SheetAction(
                    icon = Icons.Rounded.DeleteOutline,
                    label = if (question is NazlaViewModel.Confirm.ClearAll) s.clear else s.remove,
                    danger = true,
                    divider = false
                ) {
                    when (question) {
                        is NazlaViewModel.Confirm.Delete -> vm.confirmDelete()
                        is NazlaViewModel.Confirm.ClearAll -> vm.confirmClearAll()
                        null -> Unit
                    }
                }
            }

            NazlaSheet(
                visible = picker,
                onDismiss = vm::closeLanguagePicker,
                title = s.settingsLanguage,
                message = null,
                cancelLabel = s.cancel
            ) {
                SheetAction(
                    icon = if (!english) Icons.Rounded.Check else Icons.Rounded.Language,
                    label = "العربية",
                    primary = !english,
                    divider = false
                ) {
                    if (english) {
                        vm.settings.setEnglish(false)
                        onRecreate()
                    }
                    vm.closeLanguagePicker()
                }
                SheetAction(
                    icon = if (english) Icons.Rounded.Check else Icons.Rounded.Language,
                    label = "English",
                    primary = english
                ) {
                    if (!english) {
                        vm.settings.setEnglish(true)
                        onRecreate()
                    }
                    vm.closeLanguagePicker()
                }
            }

            NazlaSheet(
                visible = textPicker,
                onDismiss = vm::closeTextPicker,
                title = x.settingsTextSize,
                message = null,
                cancelLabel = s.cancel
            ) {
                val names = if (s.english) TypeSteps.namesEn else TypeSteps.namesAr
                names.forEachIndexed { index, name ->
                    SheetAction(
                        icon = if (textStep == index) Icons.Rounded.Check else Icons.Rounded.FormatSize,
                        label = name,
                        primary = textStep == index,
                        divider = index > 0
                    ) {
                        vm.settings.setTextStep(index)
                        vm.closeTextPicker()
                    }
                }
            }

            NazlaSheet(
                visible = qualityPicker,
                onDismiss = vm::closeQualityPicker,
                title = x.qualityTitle,
                message = null,
                cancelLabel = s.cancel
            ) {
                listOf(
                    "best" to x.qualityBest,
                    "1080" to x.quality1080,
                    "720" to x.quality720
                ).forEachIndexed { index, entry ->
                    SheetAction(
                        icon = if (quality == entry.first) Icons.Rounded.Check else Icons.Rounded.PlayArrow,
                        label = entry.second,
                        primary = quality == entry.first,
                        divider = index > 0
                    ) {
                        vm.settings.setQuality(entry.first)
                        vm.closeQualityPicker()
                    }
                }
            }
        }
    }
}

private fun errorLine(key: String, s: Strings, x: ExtraStrings): String = when (key) {
    "EMPTY" -> s.errEmpty
    "INVALID" -> s.errInvalid
    "NOT_FOUND" -> s.errNotFound
    "LOGIN_REQUIRED" -> s.errLogin
    "RATE_LIMITED" -> s.errRate
    "PARSE_FAILED" -> s.errParse
    "NO_VIDEO" -> s.errNoVideo
    "DOWNLOAD" -> s.errDownload
    "WIFI_ONLY" -> x.errWifiOnly
    else -> s.errNetwork
}

private fun toastText(key: String?, s: Strings): String? = when (key) {
    null -> null
    "DELETED" -> s.toastDeleted
    "CLEARED" -> s.toastCleared
    "CANCELED" -> s.toastCanceled
    "COPIED" -> s.toastCopied
    "COPY_FAILED" -> s.errDownload
    else -> null
}
