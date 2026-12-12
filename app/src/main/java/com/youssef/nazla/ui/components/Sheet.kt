package com.youssef.nazla.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.youssef.nazla.ui.theme.LocalNazla
import com.youssef.nazla.ui.theme.NazlaType
import kotlin.math.roundToInt

private val SheetEase = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)

/**
 * Action sheet: opens at the medium detent (half the height), drags up to large,
 * drags down to dismiss, grabber taps between detents. At most three actions plus
 * Cancel, and the sheet never scrolls.
 */
@Composable
fun NazlaSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    title: String?,
    message: String?,
    cancelLabel: String?,
    actions: @Composable ColumnScope.() -> Unit
) {
    val p = LocalNazla.current
    val top = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(200))
        ) {
            val interaction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(p.scrim)
                    .clickable(interactionSource = interaction, indication = null) { onDismiss() }
            )
        }
        AnimatedVisibility(
            visible = visible,
            enter = slideInVertically(tween(320, easing = SheetEase)) { it } + fadeIn(tween(150)),
            exit = slideOutVertically(tween(240, easing = SheetEase)) { it } + fadeOut(tween(150))
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val full = maxHeight
                var large by remember { mutableStateOf(false) }
                var drag by remember { mutableFloatStateOf(0f) }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .then(
                            if (large) {
                                Modifier.height(full * 0.94f)
                            } else {
                                Modifier.heightIn(max = full * 0.94f)
                            }
                        )
                        .offset { IntOffset(0, drag.roundToInt()) }
                        .clip(top)
                        .background(p.card)
                        .navigationBarsPadding()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                            .pointerInput(Unit) {
                                detectTapGestures { large = !large }
                            }
                            .pointerInput(Unit) {
                                detectVerticalDragGestures(
                                    onDragEnd = {
                                        when {
                                            drag > 120f -> {
                                                drag = 0f
                                                onDismiss()
                                            }
                                            drag < -40f -> {
                                                drag = 0f
                                                large = true
                                            }
                                            else -> {
                                                drag = 0f
                                                large = false
                                            }
                                        }
                                    },
                                    onDragCancel = { drag = 0f }
                                ) { _, delta -> drag += delta }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(36.dp)
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(if (p.dark) Color.White.copy(alpha = 0.32f) else p.label3.copy(alpha = 0.5f))
                        )
                    }
                    Spacer(Modifier.height(13.dp))
                    if (title != null) {
                        Text(
                            text = title,
                            color = p.label,
                            style = NazlaType.title3,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 22.dp)
                        )
                        if (message != null) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = message,
                                color = p.label2,
                                style = NazlaType.footnote,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 22.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (p.dark) p.cardElev else p.card)
                            .verticalScroll(rememberScrollState())
                    ) {
                        actions()
                    }
                    if (cancelLabel != null) {
                        Spacer(Modifier.height(8.dp))
                        PressableBox(
                            onClick = onDismiss,
                            scale = 1f,
                            pressedColor = p.fill,
                            modifier = Modifier
                                .padding(horizontal = 12.dp)
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (p.dark) p.cardElev else p.card)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 54.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = cancelLabel, color = p.accentText, style = NazlaType.headline)
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
fun SheetAction(
    icon: ImageVector,
    label: String,
    primary: Boolean = false,
    danger: Boolean = false,
    divider: Boolean = true,
    onClick: () -> Unit
) {
    val p = LocalNazla.current
    val color = when {
        danger -> p.destructive
        primary -> p.accentText
        else -> p.label
    }
    Column {
        if (divider) {
            Row(Modifier.fillMaxWidth()) {
                Spacer(Modifier.width(16.dp))
                Box(
                    Modifier
                        .weight(1f)
                        .height(0.5.dp)
                        .background(if (p.dark) Color(0xFF3D3D41) else p.sep)
                )
            }
        }
        PressableBox(
            onClick = onClick,
            scale = 1f,
            pressedColor = p.fill,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = if (danger) p.destructive else p.label2,
                    modifier = Modifier.size(20.dp)
                )
                Text(text = label, color = color, style = NazlaType.body)
            }
        }
    }
}
