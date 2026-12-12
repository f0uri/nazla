package com.youssef.nazla.ui.components

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.youssef.nazla.ui.theme.LocalNazla
import com.youssef.nazla.ui.theme.LocalTextStep
import com.youssef.nazla.ui.theme.NazlaType
import com.youssef.nazla.ui.theme.TypeSteps

enum class NazlaTab(val index: Int) { HOME(0), LIBRARY(1), SETTINGS(2) }

/** Floating capsule on a material: 56 dp tall, 16 dp inset, hairline, no shadow. */
@Composable
fun FloatingTabBar(
    current: NazlaTab,
    onSelect: (NazlaTab) -> Unit,
    labels: List<String>,
    modifier: Modifier = Modifier
) {
    val p = LocalNazla.current
    // The capsule grows with the reader's text step so the labels never clip.
    val ratio = TypeSteps.ratio(LocalTextStep.current)
    val barHeight = 56.dp * ratio.coerceIn(1f, 1.7f)
    val iconSize = 24.dp * ratio.coerceIn(1f, 1.35f)
    val showLabels = ratio < 1.7f
    val shape = RoundedCornerShape(999.dp)
    val icons: List<ImageVector> = listOf(Icons.Rounded.Home, Icons.Rounded.History, Icons.Rounded.Settings)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(barHeight)
            .shadow(10.dp, shape)
            .clip(shape)
            .background(p.card.copy(alpha = 0.45f))
            .padding(5.dp)
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val cell = maxWidth / 3
            val offsetX by animateDpAsState(
                // Modifier.offset mirrors x in RTL, so the pill index is the same in both directions.
                targetValue = cell * current.index,
                animationSpec = tween(320, easing = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)),
                label = "thumb"
            )
            Box(
                modifier = Modifier
                    .offset(x = offsetX)
                    .width(cell)
                    .fillMaxHeight()
                    .clip(shape)
                    .background(p.label.copy(alpha = 0.12f))
            )
            Row(modifier = Modifier.fillMaxSize()) {
                NazlaTab.entries.forEach { tab ->
                    val selected = tab == current
                    PressableBox(
                        onClick = { onSelect(tab) },
                        scale = 0.93f,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(shape)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                icons[tab.index],
                                contentDescription = null,
                                tint = if (selected) p.accent else p.label.copy(alpha = 0.6f),
                                modifier = Modifier.size(iconSize)
                            )
                            if (showLabels) {
                                Text(
                                    text = labels[tab.index],
                                    color = if (selected) p.accent else p.label.copy(alpha = 0.6f),
                                    style = NazlaType.caption2,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
