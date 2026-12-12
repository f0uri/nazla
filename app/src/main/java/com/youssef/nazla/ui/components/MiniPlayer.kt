package com.youssef.nazla.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.youssef.nazla.ui.theme.LocalNazla
import com.youssef.nazla.ui.theme.NazlaType

/** Tab bar accessory: 56 dp capsule, 40 dp thumbnail, 2 dp hairline inset 26 dp. */
@Composable
fun MiniPlayer(
    title: String,
    sub: String,
    thumbUrl: String?,
    playing: Boolean,
    progress: Float,
    onToggle: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalNazla.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val shape = RoundedCornerShape(999.dp)
    val clamped = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(shape)
            .background(p.glassStrong)
            .border(0.5.dp, p.sep, shape)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 8.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PressableBox(
                onClick = onOpen,
                scale = 1f,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Thumb(url = thumbUrl, size = 40.dp, radius = 10.dp)
                    Spacer(Modifier.width(11.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            color = p.label,
                            style = NazlaType.subheadline.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = sub,
                            color = p.label2,
                            style = NazlaType.footnote.copy(fontFeatureSettings = "tnum"),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                PressableBox(
                    onClick = onToggle,
                    scale = 0.9f,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(p.accent)
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = p.onAccent,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 26.dp)
                .height(2.dp)
        ) {
            if (rtl) {
                Spacer(Modifier.weight((1f - clamped).coerceAtLeast(0.0001f)))
                Box(
                    Modifier
                        .weight(clamped.coerceAtLeast(0.0001f))
                        .height(2.dp)
                        .background(p.accent)
                )
            } else {
                Box(
                    Modifier
                        .weight(clamped.coerceAtLeast(0.0001f))
                        .height(2.dp)
                        .background(p.accent)
                )
                Spacer(Modifier.weight((1f - clamped).coerceAtLeast(0.0001f)))
            }
        }
    }
}
