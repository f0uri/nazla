package com.youssef.nazla.ui.components

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.youssef.nazla.ui.theme.LocalNazla
import com.youssef.nazla.ui.theme.NazlaFonts

enum class NazlaTab(val index: Int) { HOME(0), LIBRARY(1), SETTINGS(2) }

@Composable
fun FloatingTabBar(
    current: NazlaTab,
    onSelect: (NazlaTab) -> Unit,
    labels: List<String>,
    modifier: Modifier = Modifier
) {
    val p = LocalNazla.current
    val shape = RoundedCornerShape(999.dp)
    val icons: List<ImageVector> = listOf(Icons.Rounded.Home, Icons.Rounded.History, Icons.Rounded.Settings)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(62.dp)
            .shadow(
                elevation = 14.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.14f),
                spotColor = Color.Black.copy(alpha = 0.2f)
            )
            .clip(shape)
            .background(p.tabbar)
            .border(0.5.dp, p.sep, shape)
            .padding(5.dp)
    ) {
        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
            val cell = (maxWidth - 0.dp) / 3
            val offsetX by animateDpAsState(
                targetValue = cell * (if (rtl) (2 - current.index) else current.index),
                animationSpec = tween(320, easing = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)),
                label = "thumb"
            )
            Box(
                modifier = Modifier
                    .offset(x = offsetX)
                    .width(cell)
                    .fillMaxHeight()
                    .clip(shape)
                    .background(p.fill)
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
                                tint = if (selected) p.tintInk else p.label2,
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                text = labels[tab.index],
                                color = if (selected) p.tintInk else p.label2,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                fontFamily = NazlaFonts
                            )
                        }
                    }
                }
            }
        }
    }
}
