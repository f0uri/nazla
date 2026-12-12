package com.youssef.nazla.ui.components

import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.youssef.nazla.ui.Feedback
import com.youssef.nazla.ui.theme.LocalNazla
import com.youssef.nazla.ui.theme.NazlaFonts
import com.youssef.nazla.ui.theme.NazlaType
import com.youssef.nazla.ui.theme.hueGradient
import com.youssef.nazla.ui.theme.LocalTextStep
import com.youssef.nazla.ui.theme.TypeSteps

/** Every press goes through here: our own click, then the haptic, then the action. */
@Composable
fun pressFeedback(enabled: Boolean = true): () -> Unit {
    val view = LocalView.current
    return remember(view, enabled) {
        {
            if (enabled) Feedback.tap(view)
        }
    }
}

@Composable
fun PressableBox(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    scale: Float = 0.97f,
    pressedColor: Color? = null,
    onLongClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val animated by animateFloatAsState(
        targetValue = if (pressed && enabled) scale else 1f,
        animationSpec = spring(stiffness = 500f, dampingRatio = 0.7f),
        label = "press"
    )
    val tick = pressFeedback(enabled)
    val veil = LocalNazla.current.label.copy(alpha = 0.12f)
    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = animated
                scaleY = animated
            }
            .then(
                Modifier.drawBehind {
                    if (pressed && enabled) {
                        drawRect(pressedColor ?: veil)
                    }
                }
            )
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                onLongClick = onLongClick?.let { long -> { tick(); long() } },
                onClick = {
                    tick()
                    onClick()
                }
            ),
        content = content
    )
}

@Composable
fun GroupLabel(text: String, modifier: Modifier = Modifier) {
    val p = LocalNazla.current
    Text(
        text = text,
        color = p.label2,
        style = NazlaType.footnote,
        modifier = modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 8.dp)
    )
}

@Composable
fun GroupFoot(text: String, modifier: Modifier = Modifier) {
    val p = LocalNazla.current
    Text(
        text = text,
        color = p.label2,
        style = NazlaType.footnote,
        modifier = modifier.padding(start = 20.dp, end = 20.dp, top = 9.dp)
    )
}

@Composable
fun GroupCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val p = LocalNazla.current
    Column(
        modifier = modifier
            .padding(horizontal = 20.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(p.card),
        content = content
    )
}

@Composable
fun RowDivider(startIndent: Dp = 16.dp) {
    val p = LocalNazla.current
    Row(modifier = Modifier.fillMaxWidth()) {
        Spacer(Modifier.width(startIndent))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(0.5.dp)
                .background(p.sep)
        )
    }
}

@Composable
fun InfoRow(
    title: String,
    modifier: Modifier = Modifier,
    sub: String? = null,
    value: String? = null,
    onClick: (() -> Unit)? = null,
    chevron: Boolean = false,
    trailing: (@Composable RowScope.() -> Unit)? = null
) {
    val p = LocalNazla.current
    val stacked = TypeSteps.ratio(LocalTextStep.current) >= 1.6f
    val body: @Composable BoxScope.() -> Unit = {
        if (stacked) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (chevron) {
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = null,
                            tint = p.label3,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = title, color = p.label, style = NazlaType.headline)
                        if (sub != null) {
                            Text(
                                text = sub,
                                color = p.label2,
                                style = NazlaType.rowSub,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                }
                if (value != null) {
                    Text(
                        text = value,
                        color = p.label2,
                        style = NazlaType.body.copy(fontFeatureSettings = "tnum"),
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                if (trailing != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.End
                    ) { trailing() }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (chevron) {
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = null,
                        tint = p.label3,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = title, color = p.label, style = NazlaType.headline)
                    if (sub != null) {
                        Text(
                            text = sub,
                            color = p.label2,
                            style = NazlaType.rowSub,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
                if (value != null) {
                    Text(
                        text = value,
                        color = p.label2,
                        style = NazlaType.body.copy(fontFeatureSettings = "tnum"),
                    )
                }
                if (trailing != null) trailing()
            }
        }
    }
    if (onClick != null) {
        PressableBox(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            scale = 1f,
            pressedColor = p.fill,
            content = body
        )
    } else {
        Box(modifier = modifier.fillMaxWidth(), content = body)
    }
}

@Composable
fun NazlaSwitch(
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    label: String? = null
) {
    val p = LocalNazla.current
    val offset by animateDpAsState(if (checked) 22.dp else 2.dp, spring(dampingRatio = 0.8f, stiffness = 500f), label = "switch")
    val track by animateColorAsState(if (checked) p.green else p.switchOff, label = "switchColor")
    Box(
        modifier = Modifier
            .size(width = 51.dp, height = 44.dp)
            .then(
                if (label != null) {
                    Modifier.semantics {
                        contentDescription = label
                        role = androidx.compose.ui.semantics.Role.Switch
                    }
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        PressableBox(
            onClick = { onChange(!checked) },
            enabled = enabled,
            scale = 1f,
            modifier = Modifier
                .size(width = 51.dp, height = 31.dp)
                .clip(CircleShape)
                .background(track)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = offset)
                    .size(27.dp)
                    .shadow(2.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Color.White)
            )
        }
    }
}

@Composable
fun PrimaryButton(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    busy: Boolean = false,
    onClick: () -> Unit
) {
    val p = LocalNazla.current
    PressableBox(
        onClick = onClick,
        enabled = enabled && !busy,
        scale = 0.975f,
        modifier = modifier
            .fillMaxWidth()
            .height(58.dp)
            .shadow(10.dp, CircleShape)
            .clip(CircleShape)
            .background(if (enabled || busy) p.accent else p.fill)
    ) {
        if (busy) {
            // نغمة's progress fill: a dark veil growing across the CTA.
            val sweep by rememberInfiniteTransition(label = "ctaBusy").animateFloat(
                initialValue = 0.08f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart),
                label = "ctaBusySweep"
            )
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(sweep)
                    .align(Alignment.CenterStart)
                    .background(Color(0x4D000000))
            )
        }
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = if (enabled || busy) p.onAccent else p.label2,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(Modifier.width(7.dp))
            }
            Text(
                text = text,
                color = if (enabled || busy) p.onAccent else p.label2,
                style = NazlaType.cta
            )
        }
    }
}

@Composable
fun SecondaryButton(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    onClick: () -> Unit
) {
    val p = LocalNazla.current
    PressableBox(
        onClick = onClick,
        scale = 0.975f,
        modifier = modifier
            .height(44.dp)
            .clip(CircleShape)
            .background(p.fill)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = p.label, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(text = text, color = p.label, style = NazlaType.subheadline)
        }
    }
}

@Composable
fun UrlField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    clearLabel: String,
    pasteLabel: String,
    onPaste: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalNazla.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .shadow(10.dp, CircleShape)
            .clip(CircleShape)
            .background(p.card.copy(alpha = 0.45f))
            .padding(start = 16.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text(text = placeholder, color = p.label3, style = NazlaType.body)
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(
                    color = p.label,
                    fontSize = NazlaType.body.fontSize,
                    lineHeight = NazlaType.body.lineHeight,
                    fontFamily = NazlaFonts,
                    textDirection = TextDirection.Ltr
                ),
                cursorBrush = SolidColor(p.accent),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (value.isNotEmpty()) {
            PressableBox(
                onClick = { onValueChange("") },
                scale = 0.9f,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Close, contentDescription = clearLabel, tint = p.label3, modifier = Modifier.size(20.dp))
                }
            }
        }
        PressableBox(
            onClick = onPaste,
            scale = 0.9f,
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.ContentPaste, contentDescription = pasteLabel, tint = p.accentText, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
fun Badge(text: String, live: Boolean = false, modifier: Modifier = Modifier) {
    val p = LocalNazla.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(7.dp))
            .background(if (live) p.accent.copy(alpha = 0.14f) else p.fill)
            .padding(horizontal = 7.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            color = if (live) p.accentText else p.label2,
            style = NazlaType.caption1
        )
    }
}

/** 44 dp rounded tile, radius 10, gradient placeholder until the thumbnail loads. */
@Composable
fun Thumb(
    url: String?,
    size: Dp = 44.dp,
    radius: Dp = 14.dp,
    title: String = "",
    modifier: Modifier = Modifier,
    overlay: (@Composable BoxScope.() -> Unit)? = null
) {
    val p = LocalNazla.current
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(radius))
            .background(hueGradient(title))
    ) {
        if (!url.isNullOrEmpty()) {
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        if (overlay != null) overlay()
    }
}

@Composable
fun EmptyState(title: String, body: String, modifier: Modifier = Modifier) {
    val p = LocalNazla.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 26.dp, vertical = 34.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            color = p.label,
            style = NazlaType.emptyTitle,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = body,
            color = p.label2,
            style = NazlaType.subheadline,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun TextButtonSmall(text: String, onClick: () -> Unit, danger: Boolean = false) {
    val p = LocalNazla.current
    PressableBox(
        onClick = onClick,
        scale = 1f,
        modifier = Modifier
            .clip(CircleShape)
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Text(
            text = text,
            color = if (danger) p.destructive else p.accentText,
            style = NazlaType.subheadline
        )
    }
}

/** Large title that the screen scrolls under; the inline title lives in the bar above it. */
@Composable
fun ScreenTitle(title: String, sub: String?, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    val p = LocalNazla.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = p.label, style = NazlaType.largeTitle)
            if (sub != null) {
                Text(
                    text = sub,
                    color = p.label2,
                    style = NazlaType.footnote,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
        if (action != null) action()
    }
}

@Composable
fun CircleIconButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    val p = LocalNazla.current
    PressableBox(
        onClick = onClick,
        scale = 0.95f,
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = label, tint = p.label, modifier = Modifier.size(24.dp))
        }
    }
}

/** The inline navigation title that replaces the large one once content scrolls. */
@Composable
fun InlineTitle(text: String, modifier: Modifier = Modifier) {
    val p = LocalNazla.current
    Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Text(
            text = text,
            color = p.label,
            style = NazlaType.headline,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Floating update notice: the app's card surface, its radius and its floating shadow. */
@Composable
fun FloatingUpdateNotice(
    text: String,
    action: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalNazla.current
    // Green in both themes, as asked: the app's card construction, its radius and its
    // floating shadow, with the green fill instead of the surface colour.
    val shape = RoundedCornerShape(22.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(10.dp, shape)
            .clip(shape)
            .background(p.green)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Rounded.FileDownload,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = text,
            color = Color.White,
            style = NazlaType.headline,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(12.dp))
        PressableBox(
            onClick = onAction,
            scale = 0.95f,
            modifier = Modifier
                .clip(CircleShape)
                .background(Color.White)
                .padding(horizontal = 18.dp, vertical = 9.dp)
        ) {
            Text(text = action, color = p.green, style = NazlaType.subheadline)
        }
    }
}