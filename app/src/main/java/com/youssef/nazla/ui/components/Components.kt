package com.youssef.nazla.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.draw.drawBehind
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.youssef.nazla.ui.Feedback
import com.youssef.nazla.ui.theme.LocalNazla
import com.youssef.nazla.ui.theme.NazlaFonts

/** Every press goes through here: platform click, haptic tick, then the action. */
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
    content: @Composable BoxScope.() -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val animated by animateFloatAsState(
        targetValue = if (pressed && enabled) scale else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 900f),
        label = "press"
    )
    val tick = pressFeedback(enabled)
    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = animated
                scaleY = animated
            }
            .then(
                if (pressedColor != null) {
                    Modifier.drawBehind { if (pressed && enabled) drawRect(pressedColor) }
                } else {
                    Modifier
                }
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled
            ) {
                tick()
                onClick()
            },
        content = content
    )
}

@Composable
fun GroupLabel(text: String, modifier: Modifier = Modifier) {
    val p = LocalNazla.current
    Text(
        text = text,
        color = p.label2,
        fontSize = 13.sp,
        fontFamily = NazlaFonts,
        modifier = modifier.padding(start = 20.dp, end = 20.dp, bottom = 8.dp)
    )
}

@Composable
fun GroupFoot(text: String, modifier: Modifier = Modifier) {
    val p = LocalNazla.current
    Text(
        text = text,
        color = p.label2,
        fontSize = 13.sp,
        lineHeight = 19.sp,
        fontFamily = NazlaFonts,
        modifier = modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp)
    )
}

@Composable
fun GroupCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val p = LocalNazla.current
    Column(
        modifier = modifier
            .padding(horizontal = 16.dp)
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
fun IconTile(icon: ImageVector, size: Dp = 29.dp, iconSize: Dp = 18.dp) {
    val p = LocalNazla.current
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(8.dp))
            .background(if (p.dark) Color(0x33FA2D48) else p.tintSoft),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (p.dark) Color(0xFFFF8095) else p.tintInk,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun InfoRow(
    title: String,
    modifier: Modifier = Modifier,
    sub: String? = null,
    value: String? = null,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null
) {
    val p = LocalNazla.current
    val body: @Composable BoxScope.() -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (icon != null) IconTile(icon)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = p.label,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = NazlaFonts,
                    lineHeight = 22.sp
                )
                if (sub != null) {
                    Text(
                        text = sub,
                        color = p.label2,
                        fontSize = 14.sp,
                        fontFamily = NazlaFonts,
                        lineHeight = 19.sp,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
            if (value != null) {
                Text(text = value, color = p.label2, fontSize = 17.sp, fontFamily = NazlaFonts)
            }
            if (trailing != null) trailing()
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
fun NazlaSwitch(checked: Boolean, onChange: (Boolean) -> Unit, enabled: Boolean = true) {
    val p = LocalNazla.current
    val offset by animateDpAsState(if (checked) 20.dp else 0.dp, spring(dampingRatio = 0.7f, stiffness = 900f), label = "switch")
    val bg by animateColorAsState(if (checked) p.green else p.fill2, label = "switchColor")
    PressableBox(
        onClick = { onChange(!checked) },
        enabled = enabled,
        scale = 1f,
        modifier = Modifier
            .size(width = 51.dp, height = 31.dp)
            .clip(CircleShape)
            .background(bg)
    ) {
        Box(
            modifier = Modifier
                .padding(2.dp)
                .offset(x = offset)
                .size(27.dp)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

@Composable
fun Segmented(left: String, right: String, leftSelected: Boolean, onSelect: (Boolean) -> Unit) {
    val p = LocalNazla.current
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(p.fill)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        listOf(left to true, right to false).forEach { (label, isLeft) ->
            val selected = leftSelected == isLeft
            PressableBox(
                onClick = { onSelect(isLeft) },
                scale = 1f,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (selected) p.tint else Color.Transparent)
                    .padding(horizontal = 14.dp, vertical = 7.dp)
            ) {
                Text(
                    text = label,
                    color = if (selected) p.onTint else p.label,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = NazlaFonts
                )
            }
        }
    }
}

@Composable
fun PrimaryButton(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val p = LocalNazla.current
    PressableBox(
        onClick = onClick,
        enabled = enabled,
        scale = 0.975f,
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(CircleShape)
            .background(if (enabled) p.tint else p.tint.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = p.onTint, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                color = p.onTint,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = NazlaFonts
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
            .height(52.dp)
            .clip(CircleShape)
            .background(p.fill)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = p.label, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(7.dp))
            }
            Text(text = text, color = p.label, fontSize = 16.sp, fontWeight = FontWeight.Medium, fontFamily = NazlaFonts)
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
            .height(50.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(p.fill)
            .padding(start = 14.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    color = p.label3,
                    fontSize = 17.sp,
                    fontFamily = NazlaFonts
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(
                    color = p.label,
                    fontSize = 17.sp,
                    fontFamily = NazlaFonts,
                    textDirection = TextDirection.Ltr
                ),
                cursorBrush = SolidColor(p.tint),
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
                    Icon(Icons.Rounded.Close, contentDescription = clearLabel, tint = p.label2, modifier = Modifier.size(19.dp))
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
                Icon(Icons.Rounded.ContentPaste, contentDescription = pasteLabel, tint = p.tintInk, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
fun Badge(text: String, live: Boolean = false, modifier: Modifier = Modifier) {
    val p = LocalNazla.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (live) p.green.copy(alpha = 0.18f) else p.fill)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            color = if (live) p.green else p.label2,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = NazlaFonts
        )
    }
}

@Composable
fun Thumb(
    url: String?,
    width: Dp,
    height: Dp,
    radius: Dp,
    modifier: Modifier = Modifier,
    playIcon: ImageVector? = null,
    playIconSize: Dp = 18.dp
) {
    val p = LocalNazla.current
    Box(
        modifier = modifier
            .size(width = width, height = height)
            .clip(RoundedCornerShape(radius))
            .background(Brush.linearGradient(listOf(p.purple, p.pink)))
    ) {
        if (!url.isNullOrEmpty()) {
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        if (playIcon != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x2E000000)),
                contentAlignment = Alignment.Center
            ) {
                Icon(playIcon, contentDescription = null, tint = Color.White, modifier = Modifier.size(playIconSize))
            }
        }
    }
}

@Composable
fun EmptyState(icon: ImageVector, title: String, body: String, modifier: Modifier = Modifier) {
    val p = LocalNazla.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 26.dp, vertical = 30.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(p.fill),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = p.label2, modifier = Modifier.size(30.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = title,
            color = p.label,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = NazlaFonts,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = body,
            color = p.label2,
            fontSize = 14.sp,
            lineHeight = 21.sp,
            fontFamily = NazlaFonts,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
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
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text = text,
            color = if (danger) p.red else p.tintInk,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = NazlaFonts
        )
    }
}

@Composable
fun ScreenTitle(title: String, sub: String?, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    val p = LocalNazla.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = p.label,
                fontSize = 34.sp,
                lineHeight = 42.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = NazlaFonts
            )
            if (sub != null) {
                Text(
                    text = sub,
                    color = p.label2,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    fontFamily = NazlaFonts,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
        if (action != null) action()
    }
}

@Composable
fun CircleIconButton(icon: ImageVector, label: String, onClick: () -> Unit, filled: Boolean = true) {
    val p = LocalNazla.current
    PressableBox(
        onClick = onClick,
        scale = 0.95f,
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(if (filled) p.fill else Color.Transparent)
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = label, tint = p.label, modifier = Modifier.size(23.dp))
        }
    }
}
