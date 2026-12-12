package com.youssef.nazla.ui.components

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.youssef.nazla.ui.theme.NazlaColors
import com.youssef.nazla.ui.theme.NazlaFonts

enum class IslandState { Idle, Fetching, Saving, Done, Error }

private val IslandEase = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)
private const val IslandDur = 460

/** The height the pill occupies in a given state, so the title below can glide down with it. */
fun islandHeight(state: IslandState): Dp = when (state) {
    IslandState.Idle, IslandState.Done -> 34.dp
    IslandState.Fetching -> 64.dp
    IslandState.Saving -> 70.dp
    IslandState.Error -> 64.dp
}

@Composable
fun DynamicIsland(
    state: IslandState,
    title: String,
    sub: String,
    progress: Float?,
    onCancel: () -> Unit,
    maxWidth: Dp,
    modifier: Modifier = Modifier
) {
    val targetWidth = when (state) {
        IslandState.Idle -> 118.dp
        IslandState.Done -> 150.dp
        IslandState.Fetching -> minOf(302.dp, maxWidth - 44.dp)
        IslandState.Saving -> minOf(346.dp, maxWidth - 40.dp)
        IslandState.Error -> minOf(322.dp, maxWidth - 44.dp)
    }
    val targetHeight = islandHeight(state)
    val targetRadius = when (state) {
        IslandState.Idle, IslandState.Done -> 999.dp
        IslandState.Fetching, IslandState.Error -> 30.dp
        IslandState.Saving -> 32.dp
    }
    val spec = tween<Dp>(IslandDur, easing = IslandEase)
    val width by animateDpAsState(targetWidth, spec, label = "islandW")
    val height by animateDpAsState(targetHeight, spec, label = "islandH")
    val radius by animateDpAsState(targetRadius, spec, label = "islandR")

    Box(
        modifier = modifier
            .width(width)
            .height(height)
            .shadow(
                elevation = 14.dp,
                shape = CircleShape,
                ambientColor = Color.Black.copy(alpha = 0.24f),
                spotColor = Color.Black.copy(alpha = 0.3f)
            )
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(radius))
            .background(Color.Black)
    ) {
        when (state) {
            IslandState.Idle -> IdleFace(title)
            IslandState.Done -> DoneFace(title)
            IslandState.Error -> ErrorFace(title)
            IslandState.Fetching, IslandState.Saving -> WorkFace(
                title = title,
                sub = sub,
                progress = progress,
                onCancel = onCancel
            )
        }
    }
}

@Composable
private fun IdleFace(text: String) {
    Row(
        modifier = Modifier.padding(horizontal = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(NazlaColors.Accent)
        )
        Text(
            text = text,
            color = Color.White.copy(alpha = 0.92f),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = NazlaFonts,
            maxLines = 1
        )
    }
}

@Composable
private fun DoneFace(text: String) {
    Row(
        modifier = Modifier.padding(horizontal = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Icon(
            Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = Color(0xFF30D158),
            modifier = Modifier.size(17.dp)
        )
        Text(
            text = text,
            color = Color.White.copy(alpha = 0.92f),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = NazlaFonts,
            maxLines = 1
        )
    }
}

@Composable
private fun ErrorFace(text: String) {
    Row(
        modifier = Modifier.padding(horizontal = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Icon(
            Icons.Rounded.Warning,
            contentDescription = null,
            tint = NazlaColors.Orange,
            modifier = Modifier.size(17.dp)
        )
        Text(
            text = text,
            color = Color.White.copy(alpha = 0.92f),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = NazlaFonts,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun WorkFace(title: String, sub: String, progress: Float?, onCancel: () -> Unit) {
    Row(
        modifier = Modifier
            .padding(horizontal = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ProgressRing(progress)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = NazlaFonts,
                lineHeight = 16.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = sub,
                color = Color.White.copy(alpha = 0.58f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = NazlaFonts,
                lineHeight = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        PressableBox(
            onClick = onCancel,
            scale = 0.9f,
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.16f))
        ) {
            Box(Modifier.size(26.dp), contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Rounded.Close,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

@Composable
private fun ProgressRing(progress: Float?) {
    val transition = rememberInfiniteTransition(label = "spin")
    val spin by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(950, easing = LinearEasing), RepeatMode.Restart),
        label = "spinAngle"
    )
    val sweep by animateFloatAsState(
        targetValue = (progress ?: 0f).coerceIn(0f, 1f),
        animationSpec = tween(320),
        label = "sweep"
    )
    Canvas(modifier = Modifier.size(24.dp)) {
        val stroke = 2.6.dp.toPx()
        val inset = stroke / 2f
        val arcSize = Size(size.width - stroke, size.height - stroke)
        drawArc(
            color = Color.White.copy(alpha = 0.20f),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        rotate(if (progress == null) spin else -90f) {
            if (progress == null) {
                drawArc(
                    color = NazlaColors.Accent,
                    startAngle = 0f,
                    sweepAngle = 100f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            } else {
                drawArc(
                    color = NazlaColors.Accent,
                    startAngle = 0f,
                    sweepAngle = 360f * sweep,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
        }
    }
}
