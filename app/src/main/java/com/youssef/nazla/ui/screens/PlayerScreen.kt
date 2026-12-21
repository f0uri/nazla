package com.youssef.nazla.ui.screens

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil3.compose.AsyncImage
import com.youssef.nazla.ui.LocalStrings
import com.youssef.nazla.ui.NazlaViewModel
import com.youssef.nazla.ui.components.PressableBox
import com.youssef.nazla.ui.formatDuration
import com.youssef.nazla.ui.theme.NazlaColors
import com.youssef.nazla.ui.theme.NazlaFonts
import com.youssef.nazla.ui.formatBytes
import com.youssef.nazla.ui.ltr
import com.youssef.nazla.ui.theme.NazlaType

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
fun PlayerScreen(vm: NazlaViewModel) {
    val s = LocalStrings.current
    val playback by vm.playback.collectAsState()
    val error by vm.playerError.collectAsState()
    // A delegated property cannot be smart cast, and the card reads it several times.
    val errorKey = error.orEmpty()
    val muted by vm.muted.collectAsState()
    var fullscreen by remember { mutableStateOf(false) }
    val view = LocalView.current

    DisposableEffect(fullscreen) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        if (fullscreen) {
            controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller?.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
        onDispose { controller?.show(WindowInsetsCompat.Type.systemBars()) }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
            factory = { context ->
                PlayerView(context).apply {
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    setShutterBackgroundColor(android.graphics.Color.BLACK)
                    player = vm.player
                }
            },
            update = { it.player = vm.player },
            modifier = Modifier.fillMaxSize()
        )

        val poster = playback?.item?.thumbnail
        if (poster != null && playback?.buffering == true) {
            AsyncImage(
                model = poster,
                contentDescription = null,
                contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.62f),
                        0.16f to Color.Black.copy(alpha = 0.18f),
                        0.34f to Color.Transparent,
                        0.52f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.72f)
                    )
                )
        )

        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassButton(Icons.Rounded.Close, s.playerClose) { vm.closePlayer() }
                Spacer(Modifier.width(10.dp))
                val item = playback?.item
                PlayerCaption(
                    handle = item?.author?.takeIf { it.isNotEmpty() }?.let {
                        if (it.startsWith("@")) it else "@" + it
                    } ?: item?.code ?: "",
                    meta = listOfNotNull(
                        item?.quality?.takeIf { it.isNotEmpty() }?.let { ltr(it) },
                        item?.sizeBytes?.takeIf { it > 0 }?.let { ltr(formatBytes(it)) }
                    ).joinToString(" · "),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.weight(1f))

            if (playback?.playing != true) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    PressableBox(
                        onClick = vm::togglePlayPause,
                        scale = 0.9f,
                        modifier = Modifier
                            .size(74.dp)
                            .clip(CircleShape)
                            .background(NazlaColors.Accent)
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.PlayArrow,
                                contentDescription = s.mediaPlay,
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Scrubber(
                    progress = playback?.progress ?: 0f,
                    onSeek = vm::seekTo
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = formatDuration(playback?.positionMs ?: 0L),
                        color = Color.White.copy(alpha = 0.75f),
                        style = NazlaType.footnote
                    )
                    Text(
                        text = (playback?.durationMs ?: 0L).let { if (it > 0) formatDuration(it) else "" },
                        color = Color.White.copy(alpha = 0.75f),
                        style = NazlaType.footnote
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    PressableBox(
                        onClick = { fullscreen = !fullscreen },
                        scale = 0.92f,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f))
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.Fullscreen,
                                contentDescription = if (fullscreen) s.playerExitFull else s.playerFull,
                                tint = Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }

        if (error != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.88f)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 30.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Rounded.Warning,
                        contentDescription = null,
                        tint = NazlaColors.Accent,
                        modifier = Modifier.size(30.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = when {
                            errorKey == "EXPIRED" -> s.playerExpiredTitle
                            errorKey.startsWith("REJECTED") -> s.playerRejectedTitle
                            errorKey == "NETWORK" -> s.playerNetworkTitle
                            else -> s.playerFailedTitle
                        },
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = NazlaFonts,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = when {
                            errorKey == "EXPIRED" -> s.playerExpiredBody
                            errorKey.startsWith("REJECTED") -> {
                                val code = errorKey.removePrefix("REJECTED").trim()
                                if (code.isEmpty()) s.playerRejectedBody else s.playerRejectedBody + " ($code)"
                            }
                            errorKey == "NETWORK" -> s.playerNetworkBody
                            else -> s.playerFailedBody
                        },
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        fontFamily = NazlaFonts,
                        textAlign = TextAlign.Center
                    )
                    // The step that failed, in one small line, so a screenshot answers the
                    // question instead of another round of guessing.
                    val trace = com.youssef.nazla.data.ResolveTrace.last
                    if (trace.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = trace,
                            color = Color.White.copy(alpha = 0.55f),
                            fontSize = 11.sp,
                            fontFamily = NazlaFonts,
                            textAlign = TextAlign.Center
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    PressableBox(
                        onClick = vm::retryPlayback,
                        scale = 0.96f,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(NazlaColors.Accent)
                            .padding(horizontal = 18.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = s.playerRetry,
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = NazlaFonts
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    PressableBox(
        onClick = onClick,
        scale = 0.92f,
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.12f))
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(24.dp))
        }
    }
}

@Composable
private fun Scrubber(progress: Float, onSeek: (Float) -> Unit) {
    var width by remember { mutableFloatStateOf(1f) }
    var dragging by remember { mutableStateOf(false) }
    var dragValue by remember { mutableFloatStateOf(0f) }
    val shown = if (dragging) dragValue else progress
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(30.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    onSeek((offset.x / size.width).coerceIn(0f, 1f))
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        dragging = true
                        dragValue = progress
                    },
                    onDragEnd = {
                        dragging = false
                        onSeek(dragValue)
                    },
                    onDragCancel = { dragging = false }
                ) { change, dragAmount ->
                    change.consume()
                    dragValue = (dragValue + dragAmount / size.width).coerceIn(0f, 1f)
                }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        width = 1f
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.26f))
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(shown.coerceIn(0f, 1f))
                .height(4.dp)
                .clip(CircleShape)
                .background(NazlaColors.Accent)
        )
    }
}

/** Spec 5: the handle at 17/22 semibold over a 13/18 metadata line at 75% white. */
@Composable
fun PlayerCaption(handle: String, meta: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = ltr(handle),
            color = Color.White,
            style = NazlaType.headline,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (meta.isNotEmpty()) {
            Text(
                text = meta,
                color = Color.White.copy(alpha = 0.6f),
                style = NazlaType.rowSub,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
