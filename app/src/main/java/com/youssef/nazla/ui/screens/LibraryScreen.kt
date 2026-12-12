package com.youssef.nazla.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.youssef.nazla.data.DownloadItem
import com.youssef.nazla.ui.LocalStrings
import com.youssef.nazla.ui.NazlaViewModel
import com.youssef.nazla.ui.components.CircleIconButton
import com.youssef.nazla.ui.components.EmptyState
import com.youssef.nazla.ui.components.GroupCard
import com.youssef.nazla.ui.components.GroupFoot
import com.youssef.nazla.ui.components.PressableBox
import com.youssef.nazla.ui.components.RowDivider
import com.youssef.nazla.ui.components.ScreenTitle
import com.youssef.nazla.ui.components.TextButtonSmall
import com.youssef.nazla.ui.components.Thumb
import com.youssef.nazla.ui.formatBytes
import com.youssef.nazla.ui.formatDate
import com.youssef.nazla.ui.theme.LocalNazla
import com.youssef.nazla.ui.theme.NazlaFonts

@Composable
fun LibraryScreen(vm: NazlaViewModel, dark: Boolean, onToggleTheme: () -> Unit) {
    val s = LocalStrings.current
    val p = LocalNazla.current
    val downloads by vm.downloads.collectAsState()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 132.dp)
    ) {
        item {
            ScreenTitle(
                title = s.tabLibrary,
                sub = s.navLibrarySub,
                action = {
                    CircleIconButton(
                        icon = if (dark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        label = s.settingsDark,
                        onClick = onToggleTheme
                    )
                }
            )
            Spacer(Modifier.height(18.dp))
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 12.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = s.libraryTitle,
                    color = p.label2,
                    fontSize = 13.sp,
                    fontFamily = NazlaFonts,
                    modifier = Modifier.weight(1f)
                )
                if (downloads.isNotEmpty()) {
                    Text(
                        text = downloads.size.toString(),
                        color = p.label2,
                        fontSize = 13.sp,
                        fontFamily = NazlaFonts
                    )
                    Spacer(Modifier.width(6.dp))
                    TextButtonSmall(text = s.libraryClear, onClick = vm::askClearAll, danger = true)
                }
            }
        }

        item {
            GroupCard {
                if (downloads.isEmpty()) {
                    EmptyState(
                        icon = Icons.Rounded.VideoLibrary,
                        title = s.libraryEmptyTitle,
                        body = s.libraryEmptySub
                    )
                } else {
                    downloads.forEachIndexed { index, item ->
                        if (index > 0) RowDivider(startIndent = 82.dp)
                        LibraryRow(
                            item = item,
                            english = s.english,
                            onPlay = { vm.play(item) },
                            onMore = { vm.openSheet(item) }
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            GroupFoot(text = s.libraryFoot)
        }
    }
}

@Composable
private fun LibraryRow(item: DownloadItem, english: Boolean, onPlay: () -> Unit, onMore: () -> Unit) {
    val p = LocalNazla.current
    val s = LocalStrings.current
    PressableBox(
        onClick = onPlay,
        scale = 1f,
        pressedColor = p.fill,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Thumb(
                url = item.thumbnail,
                width = 56.dp,
                height = 74.dp,
                radius = 14.dp,
                playIcon = Icons.Rounded.PlayArrow,
                playIconSize = 18.dp
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title.ifEmpty { item.code },
                    color = p.label,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = NazlaFonts,
                    lineHeight = 22.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = listOfNotNull(
                        formatBytes(item.sizeBytes).takeIf { it.isNotEmpty() },
                        formatDate(item.savedAt, english).takeIf { it.isNotEmpty() }
                    ).joinToString(" · "),
                    color = p.label2,
                    fontSize = 13.sp,
                    fontFamily = NazlaFonts,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            PressableBox(
                onClick = onMore,
                scale = 0.9f,
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Rounded.MoreHoriz,
                        contentDescription = s.sheetMore,
                        tint = p.label3,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
