package com.youssef.nazla.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import com.youssef.nazla.data.PackageRepository
import com.youssef.nazla.data.RiskLevel
import com.youssef.nazla.ui.Feedback
import com.youssef.nazla.ui.LocalStrings
import com.youssef.nazla.ui.levelName
import com.youssef.nazla.ui.theme.LocalNazla
import com.youssef.nazla.ui.theme.NazlaColors
import com.youssef.nazla.ui.theme.NazlaFonts

/** The one press effect: shrink to .95 with a soft veil, like Naghma. */
@Composable
fun Modifier.glassyPress(
    shape: Shape,
    interactionSource: MutableInteractionSource,
    pressedVeil: Float = 0.12f,
    pressedScale: Float = 0.95f,
    onClick: () -> Unit
): Modifier {
    val view = LocalView.current
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(stiffness = 500f, dampingRatio = 0.7f),
        label = "pressScale"
    )
    val veil by animateFloatAsState(
        targetValue = if (pressed) pressedVeil else 0f,
        animationSpec = tween(120),
        label = "pressVeil"
    )
    return this
        .clip(shape)
        .background(LocalNazla.current.ink.copy(alpha = veil), shape)
        .graphicsLayer(scaleX = scale, scaleY = scale)
        .clickable(interactionSource = interactionSource, indication = null) {
            Feedback.tap(view)
            onClick()
        }
}

@Composable
fun IosSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val palette = LocalNazla.current
    val offset by animateDpAsState(
        targetValue = if (checked) 22.dp else 2.dp,
        animationSpec = spring(stiffness = 500f, dampingRatio = 0.8f),
        label = "knob"
    )
    val interaction = remember { MutableInteractionSource() }
    val view = LocalView.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Box(
        modifier = Modifier
            .size(width = 51.dp, height = 31.dp)
            .clip(CircleShape)
            .background(if (checked) NazlaColors.Green else palette.fill)
            .clickable(interactionSource = interaction, indication = null) {
                Feedback.tap(view)
                onCheckedChange(!checked)
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .padding(start = if (rtl) 0.dp else offset, end = if (rtl) offset else 0.dp)
                .size(27.dp)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

@Composable
fun IosChip(text: String, selected: Boolean, onClick: () -> Unit) {
    val palette = LocalNazla.current
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) NazlaColors.Accent else palette.fill)
            .padding(horizontal = 15.dp, vertical = 8.dp)
            .glassyPress(CircleShape, interaction, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (selected) Color.White else palette.ink,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = NazlaFonts
        )
    }
}

@Composable
fun SectionHeader(text: String) {
    val palette = LocalNazla.current
    Text(
        text = text,
        fontSize = 13.sp,
        color = palette.mute,
        fontFamily = NazlaFonts,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 7.dp)
    )
}

@Composable
fun GroupCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val palette = LocalNazla.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(palette.card),
        content = content
    )
}

@Composable
fun RowDivider() {
    val palette = LocalNazla.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp)
            .height(0.5.dp)
            .background(palette.sep)
    )
}

@Composable
fun IosRow(
    label: String,
    sublabel: String? = null,
    value: String? = null,
    showDivider: Boolean = false,
    onClick: (() -> Unit)? = null,
    trailing: @Composable (RowScope.() -> Unit)? = null
) {
    val palette = LocalNazla.current
    val interaction = remember { MutableInteractionSource() }
    Column(modifier = Modifier.fillMaxWidth()) {
        if (showDivider) RowDivider()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (onClick != null) {
                        Modifier.glassyPress(RoundedCornerShape(12.dp), interaction, onClick = onClick)
                    } else {
                        Modifier
                    }
                )
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = NazlaFonts,
                    color = palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (sublabel != null) {
                    Text(
                        text = sublabel,
                        fontSize = 14.sp,
                        color = palette.mute,
                        fontFamily = NazlaFonts,
                        maxLines = 2
                    )
                }
            }
            if (value != null) {
                Spacer(Modifier.width(8.dp))
                Text(
                    text = value,
                    fontSize = 15.sp,
                    color = palette.mute,
                    fontFamily = NazlaFonts,
                    maxLines = 1
                )
            }
            if (trailing != null) {
                Spacer(Modifier.width(8.dp))
                trailing()
            }
        }
    }
}

@Composable
fun LevelPill(level: RiskLevel) {
    val palette = LocalNazla.current
    val s = LocalStrings.current
    val bg = when (level) {
        RiskLevel.FINE -> palette.safeBg
        RiskLevel.WATCH -> palette.watchBg
        RiskLevel.HIGH -> palette.highBg
    }
    val fg = when (level) {
        RiskLevel.FINE -> palette.safeFg
        RiskLevel.WATCH -> palette.watchFg
        RiskLevel.HIGH -> palette.highFg
    }
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = levelName(level, s),
            color = fg,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = NazlaFonts,
            maxLines = 1
        )
    }
}

@Composable
fun CtaButton(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    val palette = LocalNazla.current
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .clip(CircleShape)
            .background(if (enabled) NazlaColors.Accent else palette.fill)
            .then(
                if (enabled) {
                    Modifier.glassyPress(CircleShape, interaction, pressedScale = 0.97f, onClick = onClick)
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (enabled) Color.White else palette.mute,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = NazlaFonts,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun IconCircle(icon: ImageVector, onClick: (() -> Unit)? = null) {
    val palette = LocalNazla.current
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(palette.fill)
            .then(
                if (onClick != null) {
                    Modifier.glassyPress(CircleShape, interaction, onClick = onClick)
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = palette.ink, modifier = Modifier.size(21.dp))
    }
}

@Composable
fun AppIcon(repo: PackageRepository, packageName: String, size: Dp, corner: Dp = 11.dp) {
    val palette = LocalNazla.current
    val bitmap by produceState<ImageBitmap?>(initialValue = null, packageName) {
        value = repo.icon(packageName)
    }
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(corner))
            .background(palette.fill),
        contentAlignment = Alignment.Center
    ) {
        bitmap?.let {
            Image(
                bitmap = it,
                contentDescription = null,
                modifier = Modifier
                    .size(size)
                    .clip(RoundedCornerShape(corner))
            )
        }
    }
}

enum class NazlaTab { HOME, APPS, SETTINGS }

/** Floating glass pill tab bar, same shape as Naghma's. */
@Composable
fun BottomTabBar(
    modifier: Modifier = Modifier,
    current: NazlaTab,
    homeIcon: ImageVector,
    appsIcon: ImageVector,
    settingsIcon: ImageVector,
    hasBadge: Boolean,
    onSelect: (NazlaTab) -> Unit
) {
    val palette = LocalNazla.current
    val s = LocalStrings.current
    val tabs = listOf(
        Triple(NazlaTab.HOME, homeIcon, s.tabHome),
        Triple(NazlaTab.APPS, appsIcon, s.tabApps),
        Triple(NazlaTab.SETTINGS, settingsIcon, s.tabSettings)
    )
    val index = tabs.indexOfFirst { it.first == current }.coerceAtLeast(0)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(palette.bar)
            .padding(5.dp)
    ) {
        val thumbWidth = (maxWidth - 10.dp) / 3
        val x by animateDpAsState(
            targetValue = if (rtl) thumbWidth * -index else thumbWidth * index,
            animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
            label = "thumb"
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .absoluteOffset(x = x)
                .size(width = thumbWidth, height = 52.dp)
                .clip(CircleShape)
                .background(palette.thumb)
        )
        Row(modifier = Modifier.fillMaxWidth()) {
            tabs.forEach { (tab, icon, label) ->
                val selected = tab == current
                val interaction = remember { MutableInteractionSource() }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .glassyPress(RoundedCornerShape(16.dp), interaction) { onSelect(tab) }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = if (selected) NazlaColors.Accent else palette.mute,
                            modifier = Modifier.size(24.dp)
                        )
                        if (hasBadge && tab == NazlaTab.SETTINGS) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .absoluteOffset(x = 4.dp, y = (-2).dp)
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(NazlaColors.Green)
                            )
                        }
                    }
                    Text(
                        text = label,
                        color = if (selected) NazlaColors.Accent else palette.mute,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = NazlaFonts,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun ScreenTitle(text: String, trailing: (@Composable () -> Unit)? = null) {
    val palette = LocalNazla.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            fontSize = 34.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = NazlaFonts,
            color = palette.ink,
            modifier = Modifier.weight(1f)
        )
        trailing?.invoke()
    }
}

@Composable
fun BackTopBar(title: String, onBack: () -> Unit, backIcon: ImageVector) {
    val palette = LocalNazla.current
    val view = LocalView.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .clickable {
                    Feedback.tap(view)
                    onBack()
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(backIcon, contentDescription = null, tint = palette.ink, modifier = Modifier.size(24.dp))
        }
        Text(
            text = title,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = NazlaFonts,
            color = palette.ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.size(40.dp))
    }
}

@Composable
fun FullScreenLoading(text: String) {
    val palette = LocalNazla.current
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text = text, color = palette.mute, fontSize = 15.sp, fontFamily = NazlaFonts)
    }
}
