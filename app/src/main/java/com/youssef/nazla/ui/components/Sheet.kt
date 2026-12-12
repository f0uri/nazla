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
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.youssef.nazla.ui.theme.LocalNazla
import com.youssef.nazla.ui.theme.NazlaFonts
import kotlin.math.roundToInt

private val SheetEase = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)

/**
 * Bottom sheet with a grabber and two detents: it opens at the height of its
 * content, drags up to the large detent, and drags down to close.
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
    val top = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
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
                    .background(Color.Black.copy(alpha = 0.35f))
                    .clickable(interactionSource = interaction, indication = null) { onDismiss() }
            )
        }
        AnimatedVisibility(
            visible = visible,
            enter = slideInVertically(tween(420, easing = SheetEase)) { it } + fadeIn(tween(160)),
            exit = slideOutVertically(tween(280, easing = SheetEase)) { it } + fadeOut(tween(200))
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val maxSheet = maxHeight * 0.92f
                var expanded by remember { mutableStateOf(false) }
                var drag by remember { mutableFloatStateOf(0f) }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .then(
                            if (expanded) Modifier.height(maxHeight * 0.88f) else Modifier.heightIn(max = maxSheet)
                        )
                        .offset { IntOffset(0, drag.roundToInt()) }
                        .shadow(
                            elevation = 24.dp,
                            shape = top,
                            ambientColor = Color.Black.copy(alpha = 0.2f),
                            spotColor = Color.Black.copy(alpha = 0.26f)
                        )
                        .clip(top)
                        .background(p.card)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 9.dp, bottom = 6.dp)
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
                                                expanded = true
                                            }
                                            else -> {
                                                drag = 0f
                                                if (expanded) expanded = false
                                            }
                                        }
                                    },
                                    onDragCancel = { drag = 0f }
                                ) { _, delta ->
                                    drag += delta
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(38.dp)
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(p.label3)
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                    ) {
                        if (title != null) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 22.dp, end = 22.dp, top = 2.dp, bottom = 14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = title,
                                    color = p.label,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = NazlaFonts,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 22.sp
                                )
                                if (message != null) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = message,
                                        color = p.label2,
                                        fontSize = 13.sp,
                                        lineHeight = 19.sp,
                                        fontFamily = NazlaFonts,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(if (p.dark) p.cardElev else p.bg)
                        ) {
                            actions()
                        }
                        if (cancelLabel != null) {
                            Spacer(Modifier.height(10.dp))
                            PressableBox(
                                onClick = onDismiss,
                                scale = 1f,
                                pressedColor = p.fill,
                                modifier = Modifier
                                    .padding(horizontal = 12.dp)
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(if (p.dark) p.cardElev else p.bg)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = cancelLabel,
                                        color = p.tintInk,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = NazlaFonts
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(26.dp))
                    }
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
        danger -> p.red
        primary -> p.tintInk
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
                        .background(p.sep)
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
                    .padding(horizontal = 16.dp, vertical = 15.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(13.dp)
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = if (danger) p.red else p.label2,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = label,
                    color = color,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = NazlaFonts
                )
            }
        }
    }
}
