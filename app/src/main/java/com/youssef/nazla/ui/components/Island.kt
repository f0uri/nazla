package com.youssef.nazla.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.youssef.nazla.ui.theme.NazlaColors
import com.youssef.nazla.ui.theme.NazlaType

enum class IslandState { Idle, Fetching, Saving, Done, Error }

/**
 * Geometry from the Dynamic Island Live Activity: 36.67 dp compact, 84 dp
 * expanded (160 dp ceiling), 30 dp radius, opaque black surface, colour carried
 * by the ring and the text only. Motion is a 360 ms spring, damping 0.86.
 */
private val CompactHeight = 36.67.dp
private val ExpandedHeight = 84.dp
private val ExpandedRadius = 30.dp

fun islandHeight(state: IslandState): Dp = when (state) {
    IslandState.Idle, IslandState.Done -> CompactHeight
    IslandState.Fetching, IslandState.Saving, IslandState.Error -> ExpandedHeight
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
    val expanded = state == IslandState.Fetching || state == IslandState.Saving || state == IslandState.Error
    val targetWidth = if (expanded) minOf(371.dp, maxWidth - 32.dp) else 118.dp
    val targetHeight = if (expanded) ExpandedHeight else CompactHeight
    // نغمة's card radius, applied to the pill as you asked.
    val targetRadius = 22.dp

    val width by animateDpAsState(
        targetValue = targetWidth,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = 320f),
        label = "islandW"
    )
    val height by animateDpAsState(
        targetValue = targetHeight,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = 320f),
        label = "islandH"
    )
    val radius by animateDpAsState(
        targetValue = targetRadius,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = 320f),
        label = "islandR"
    )

    Box(
        modifier = modifier
            .widthIn(max = maxWidth - 32.dp)
            .shadow(10.dp, RoundedCornerShape(radius))
            .clip(RoundedCornerShape(radius))
            .background(Color.Black)
            .size(width = width, height = height)
    ) {
        when (state) {
            IslandState.Idle -> LabelFace(title)
            IslandState.Done -> DoneFace(title)
            IslandState.Error -> ErrorFace(title, sub)
            IslandState.Fetching, IslandState.Saving -> WorkFace(title, sub, progress, onCancel)
        }
    }
}

@Composable
private fun LabelFace(text: String) {
    Row(
        modifier = Modifier.padding(horizontal = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(NazlaColors.Accent)
        )
        Text(text = text, color = Color.White, style = NazlaType.caption1, maxLines = 1)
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
        Text(text = text, color = Color.White, style = NazlaType.caption1, maxLines = 1)
    }
}

@Composable
private fun ErrorFace(text: String, sub: String) {
    Row(
        modifier = Modifier
            .padding(horizontal = 13.dp)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            Icons.Rounded.Warning,
            contentDescription = null,
            tint = NazlaColors.AccentTextDark,
            modifier = Modifier.size(19.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(text = text, color = Color.White, style = NazlaType.caption1, maxLines = 1)
            if (sub.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = sub,
                    color = Color.White.copy(alpha = 0.60f),
                    style = NazlaType.caption2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun WorkFace(title: String, sub: String, progress: Float?, onCancel: () -> Unit) {
    Row(
        modifier = Modifier
            .padding(horizontal = 13.dp)
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = Color.White,
                style = NazlaType.caption1,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(6.dp))
            ProgressHairline(progress)
            if (sub.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = sub,
                    color = NazlaColors.IslandPercent,
                    style = NazlaType.caption1.copy(fontWeight = FontWeight.Normal),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
            PressableBox(
                onClick = onCancel,
                scale = 0.9f,
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f))
            ) {
                Box(Modifier.size(18.dp), contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(10.dp)
                    )
                }
            }
        }
    }
}

/** نغمة's progress geometry: a 4 dp hairline, filled from the start edge. */
@Composable
private fun ProgressHairline(progress: Float?) {
    val sweep by animateFloatAsState(
        targetValue = (progress ?: 0f).coerceIn(0f, 1f),
        animationSpec = tween(200, easing = LinearEasing),
        label = "hairline"
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(4.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(Color.White.copy(alpha = 0.16f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(if (progress == null) 0.35f else sweep)
                .height(4.dp)
                .background(NazlaColors.Accent)
        )
    }
}

@Composable
private fun ProgressRing(progress: Float?) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val transition = rememberInfiniteTransition(label = "spin")
    val spin by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(950, easing = LinearEasing), RepeatMode.Restart),
        label = "spinAngle"
    )
    val sweep by animateFloatAsState(
        targetValue = (progress ?: 0f).coerceIn(0f, 1f),
        animationSpec = tween(200, easing = LinearEasing),
        label = "sweep"
    )
    Canvas(modifier = Modifier.size(19.dp)) {
        val stroke = 3.dp.toPx()
        val inset = stroke / 2f
        val arcSize = Size(size.width - stroke, size.height - stroke)
        drawArc(
            color = Color.White.copy(alpha = 0.16f),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = arcSize,
            style = Stroke(width = stroke)
        )
        rotate(if (progress == null) spin else 0f) {
            val start = if (rtl) 0f else -90f
            val amount = if (progress == null) 96f else 360f * sweep * (if (rtl) -1f else 1f)
            drawArc(
                color = NazlaColors.AccentTextDark,
                startAngle = start,
                sweepAngle = amount,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
    }
}
