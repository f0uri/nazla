package com.youssef.nazla.ui.screens

import com.youssef.nazla.ui.theme.TypeSteps
import com.youssef.nazla.ui.theme.LocalTextStep
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import com.youssef.nazla.update.UpdateState
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import com.youssef.nazla.ui.formatDuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.youssef.nazla.data.DownloadItem
import com.youssef.nazla.ui.LocalExtra
import com.youssef.nazla.ui.LocalStrings
import com.youssef.nazla.ui.NazlaViewModel
import com.youssef.nazla.ui.components.GroupCard
import com.youssef.nazla.ui.components.GroupFoot
import com.youssef.nazla.ui.components.GroupLabel
import com.youssef.nazla.ui.components.PressableBox
import com.youssef.nazla.ui.components.PrimaryButton
import com.youssef.nazla.ui.components.RowDivider
import com.youssef.nazla.ui.components.ScreenTitle
import com.youssef.nazla.ui.components.SecondaryButton
import com.youssef.nazla.ui.components.TextButtonSmall
import com.youssef.nazla.ui.components.Thumb
import com.youssef.nazla.ui.components.UrlField
import com.youssef.nazla.ui.formatBytes
import com.youssef.nazla.ui.ltr
import com.youssef.nazla.ui.formatDate
import com.youssef.nazla.ui.theme.LocalNazla
import com.youssef.nazla.ui.theme.NazlaType

@Composable
fun HomeScreen(vm: NazlaViewModel, onOpenLibrary: () -> Unit) {
    val s = LocalStrings.current
    val x = LocalExtra.current
    val p = LocalNazla.current
    val link by vm.link.collectAsState()
    val stage by vm.stage.collectAsState()
    val downloads by vm.downloads.collectAsState()
    val recent = downloads.take(3)

    // The player lives in the ViewModel, so leaving the tab only detaches the surface.
    // Coming back re-attaches it and restores the source at the frame it left.
    LaunchedEffect(Unit) { vm.restorePreview() }

    // The bar floats over the list, so the list ends above it: bar height plus a
    // 16 dp safety margin on top of the system navigation inset.
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val barHeight = 56.dp * TypeSteps.ratio(LocalTextStep.current).coerceIn(1f, 1.7f)
    // The mini player floats over the list as well, so it counts in the clearance.
    val cardPlaying by vm.playback.collectAsState()
    val playerOpen by vm.playerOpen.collectAsState()
    val miniHeight = if (cardPlaying != null && !playerOpen) 84.dp else 0.dp
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = navBottom + barHeight + 14.dp + 16.dp + miniHeight)
    ) {
        item {
            ScreenTitle(title = s.appName, sub = s.navHomeSub)
            Spacer(Modifier.height(16.dp))
        }
        item {
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                UrlField(
                    value = link,
                    onValueChange = vm::setLink,
                    placeholder = s.homePlaceholder,
                    clearLabel = s.homeClear,
                    pasteLabel = s.homePaste,
                    onPaste = vm::pasteFromClipboard
                )
                Spacer(Modifier.height(12.dp))
                PrimaryButton(
                    text = s.homeDownload,
                    icon = Icons.Rounded.CloudDownload,
                    enabled = stage !is NazlaViewModel.Stage.Resolving && stage !is NazlaViewModel.Stage.Saving,
                    busy = stage is NazlaViewModel.Stage.Resolving,
                    onClick = vm::analyze
                )
            }
        }
        when (val current = stage) {
            // The field carries the hint itself; the line under the button was a duplicate.
            is NazlaViewModel.Stage.Idle -> Unit
            // The fetch reports on the button itself; no card of its own.
            is NazlaViewModel.Stage.Resolving -> Unit
            is NazlaViewModel.Stage.Ready -> item {
                StatusReady(current, vm = vm, onSave = vm::download)
            }
            is NazlaViewModel.Stage.Saving -> item { StatusSaving(current, onCancel = vm::cancel) }
            is NazlaViewModel.Stage.Saved -> item {
                StatusSaved(current.item, onPlay = { vm.play(current.item) }, onLibrary = onOpenLibrary)
            }
            is NazlaViewModel.Stage.Failed -> item { StatusFailed(current.key, onRetry = vm::analyze) }
        }

    }
}

@Composable
private fun StatusResolving() {
    val s = LocalStrings.current
    val p = LocalNazla.current
    GroupCard(modifier = Modifier.padding(top = 16.dp)) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(text = s.stateResolving, color = p.label, style = NazlaType.body)
            Text(
                text = s.stateResolvingSub,
                color = p.label2,
                style = NazlaType.subheadline,
                modifier = Modifier.padding(top = 2.dp)
            )
            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(p.fill)
            )
        }
    }
}

@Composable
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
private fun StatusReady(
    ready: NazlaViewModel.Stage.Ready,
    vm: NazlaViewModel,
    onSave: () -> Unit
) {
    val s = LocalStrings.current
    val p = LocalNazla.current
    val playback by vm.playback.collectAsState()
    val muted by vm.muted.collectAsState()
    val ratio by vm.videoRatio.collectAsState()
    val looping by vm.settings.loop.collectAsState()
    GroupCard(modifier = Modifier.padding(top = 16.dp)) {
        Column(modifier = Modifier.padding(14.dp)) {
            // The frame is the video's own shape: the width is the card, the height
            // is width x (video height / video width), read from the player itself.
            // Until those dimensions arrive the thumbnail's own shape holds the
            // space, so the layout does not jump when the video size lands.
            val thumb = ready.reel.thumbnail
            val thumbPainter = coil3.compose.rememberAsyncImagePainter(model = thumb)
            val thumbSize = thumbPainter.intrinsicSize
            val thumbRatio =
                if (thumbSize.width.isFinite() && thumbSize.height.isFinite() &&
                    thumbSize.width > 0f && thumbSize.height > 0f
                ) {
                    thumbSize.width / thumbSize.height
                } else {
                    0f
                }
            val wanted = when {
                ratio > 0f -> ratio
                thumbRatio > 0f -> thumbRatio
                else -> 9f / 16f
            }
            val frameRatio by animateFloatAsState(wanted, tween(220), label = "frameRatio")
            // The ratio stays exact; the size is capped so a vertical reel does not own
            // the whole screen. Width follows from the capped height and the frame is
            // centred in the card.
            val capHeight = LocalConfiguration.current.screenHeightDp.dp * 0.5f
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val byWidth = maxWidth / frameRatio
                val frameHeight = if (byWidth > capHeight) capHeight else byWidth
                val frameWidth = frameHeight * frameRatio
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(frameWidth, frameHeight)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color.Black)
                ) {
                androidx.compose.ui.viewinterop.AndroidView(
                    factory = { context ->
                        androidx.media3.ui.PlayerView(context).apply {
                            useController = false
                            // The frame already carries the video's ratio, so filling it
                            // leaves no bar and crops nothing.
                            resizeMode = androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FILL
                            player = vm.player
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
                // Until the player has a measured length it has no frame on the surface,
                // so the poster sits on top; with no poster the app's own gradient holds
                // the space. Black is never the idle state of a resolved reel.
                if ((playback?.durationMs ?: 0L) <= 0L) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(com.youssef.nazla.ui.theme.hueGradient(ready.reel.code))
                    ) {
                        if (thumb.isNotEmpty()) {
                            androidx.compose.foundation.Image(
                                painter = thumbPainter,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { vm.togglePlayPause() }
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PlayerIconButton(
                        icon = if (muted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                        label = if (muted) s.playerUnmute else s.playerMute,
                        onClick = vm::toggleMute
                    )
                    PlayerIconButton(
                        icon = Icons.Rounded.Repeat,
                        label = "تكرار",
                        tint = if (looping) p.accent else Color.White,
                        onClick = vm::toggleLoop
                    )
                    PlayerIconButton(
                        icon = Icons.Rounded.Fullscreen,
                        label = s.playerClose,
                        onClick = vm::openPlayer
                    )
                }
                if (playback?.playing != true) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        PlayerIconButton(
                            icon = Icons.Rounded.PlayArrow,
                            label = s.mediaPlay,
                            big = true,
                            onClick = vm::togglePlayPause
                        )
                    }
                }
                }
            }
            Spacer(Modifier.height(10.dp))
            PlayerScrubber(progress = playback?.progress ?: 0f, onSeek = vm::seekTo)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatDuration(playback?.positionMs ?: 0L),
                    color = p.label2,
                    style = NazlaType.footnote
                )
                Text(
                    text = (playback?.durationMs ?: 0L).let { if (it > 0) formatDuration(it) else "" },
                    color = p.label2,
                    style = NazlaType.footnote
                )
            }
            Spacer(Modifier.height(10.dp))
            PrimaryButton(text = s.mediaSave, onClick = onSave)
        }
    }
}

/** 44 dp circle on the 12% ink fill, the app's one icon-button construction. */
@Composable
private fun PlayerIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    big: Boolean = false,
    tint: Color = Color.White,
    onClick: () -> Unit
) {
    val p = LocalNazla.current
    PressableBox(
        onClick = onClick,
        scale = 0.92f,
        modifier = Modifier
            .size(if (big) 64.dp else 44.dp)
            .clip(CircleShape)
            .background(if (big) p.accent else Color.White.copy(alpha = 0.12f))
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(
                icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(if (big) 30.dp else 24.dp)
            )
        }
    }
}

/** Draggable progress bar: tap anywhere on it, or drag. */
@Composable
private fun PlayerScrubber(progress: Float, onSeek: (Float) -> Unit) {
    val p = LocalNazla.current
    var width by remember { mutableFloatStateOf(1f) }
    var dragging by remember { mutableStateOf(false) }
    var dragValue by remember { mutableFloatStateOf(0f) }
    val shown = if (dragging) dragValue else progress.coerceIn(0f, 1f)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(24.dp)
            .onSizeChanged { width = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    onSeek((offset.x / width).coerceIn(0f, 1f))
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { dragging = true; dragValue = shown },
                    onDragEnd = { dragging = false; onSeek(dragValue) },
                    onDragCancel = { dragging = false }
                ) { change, amount ->
                    change.consume()
                    dragValue = (dragValue + amount / width).coerceIn(0f, 1f)
                }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(p.label.copy(alpha = 0.12f))
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(shown)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(p.accent)
        )
    }
}

@Composable
private fun StatusSaving(saving: NazlaViewModel.Stage.Saving, onCancel: () -> Unit) {
    val s = LocalStrings.current
    val p = LocalNazla.current
    GroupCard(modifier = Modifier.padding(top = 16.dp)) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (saving.merging) s.stateMerging else s.stateSaving,
                    color = p.label,
                    style = NazlaType.body,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${saving.percent}%",
                    color = p.label2,
                    style = NazlaType.body.copy(fontFeatureSettings = "tnum"),
                )
            }
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(p.fill)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(saving.percent / 100f)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(p.accent)
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (saving.total > 0) {
                        ltr("${formatBytes(saving.written)} / ${formatBytes(saving.total)}")
                    } else {
                        s.stateSavingSub
                    },
                    color = p.label2,
                    style = NazlaType.footnote,
                    modifier = Modifier.weight(1f)
                )
                TextButtonSmall(text = s.cancel, onClick = onCancel, danger = true)
            }
        }
    }
}

@Composable
private fun StatusSaved(item: DownloadItem, onPlay: () -> Unit, onLibrary: () -> Unit) {
    val s = LocalStrings.current
    val p = LocalNazla.current
    GroupCard(modifier = Modifier.padding(top = 16.dp)) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Thumb(url = item.thumbnail, size = 44.dp, radius = 10.dp)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = s.stateSaved, color = p.label, style = NazlaType.body)
                    Text(
                        text = s.stateSavedSub,
                        color = p.label2,
                        style = NazlaType.subheadline,
                        maxLines = 2
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SecondaryButton(text = s.tabLibrary, modifier = Modifier.weight(1f), onClick = onLibrary)
                PrimaryButton(text = s.mediaPlay, modifier = Modifier.weight(1f), onClick = onPlay)
            }
        }
    }
}

@Composable
private fun StatusFailed(key: String, onRetry: () -> Unit) {
    val s = LocalStrings.current
    val x = LocalExtra.current
    val p = LocalNazla.current
    // One short line for every failure; the retry control carries the action.
    val message = s.errFailed
    GroupCard(modifier = Modifier.padding(top = 16.dp)) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Warning, contentDescription = null, tint = p.destructive, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(text = s.errTitle, color = p.label, style = NazlaType.headline)
            }
            Spacer(Modifier.height(6.dp))
            Text(text = message, color = p.label2, style = NazlaType.subheadline)
            // The real reason, one small line, so a screenshot answers the question instead of
            // another round of guessing. Removed once the cause is fixed.
            // Never blank: if no step recorded anything, the failure's own key is the line.
            val trace = com.youssef.nazla.data.ResolveTrace.last.ifBlank { key }
            run {
                val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
                Spacer(Modifier.height(4.dp))
                Text(text = trace, color = p.label2, style = NazlaType.caption1)
                Text(
                    text = "نسخ التقرير",
                    color = p.accent,
                    style = NazlaType.caption1,
                    modifier = Modifier.clickable {
                        clipboard.setText(androidx.compose.ui.text.AnnotatedString(trace))
                    }
                )
            }
            Spacer(Modifier.height(12.dp))
            SecondaryButton(text = s.playerRetry, onClick = onRetry)
        }
    }
}

@Composable
private fun RecentRow(item: DownloadItem, english: Boolean, onClick: () -> Unit, onLong: () -> Unit) {
    val p = LocalNazla.current
    PressableBox(
        onClick = onClick,
        onLongClick = onLong,
        scale = 1f,
        pressedColor = p.fill,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title.ifEmpty { item.code },
                    color = p.label,
                    style = NazlaType.body,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = listOfNotNull(
                        item.quality.takeIf { it.isNotEmpty() },
                        formatDate(item.savedAt, english).takeIf { it.isNotEmpty() }
                    ).joinToString(" · "),
                    color = p.label2,
                    style = NazlaType.subheadline,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = ltr(formatBytes(item.sizeBytes)),
                color = p.label2,
                style = NazlaType.body.copy(fontFeatureSettings = "tnum"),
            )
            Spacer(Modifier.width(10.dp))
            Thumb(url = item.thumbnail, size = 44.dp, radius = 10.dp)
        }
    }
}

/** The green update card at the top of home: what is new, and one button that installs it. */
