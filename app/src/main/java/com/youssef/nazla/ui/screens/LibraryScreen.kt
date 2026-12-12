package com.youssef.nazla.ui.screens

import android.os.StatFs
import android.os.Environment
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.youssef.nazla.data.DownloadItem
import com.youssef.nazla.ui.LocalExtra
import com.youssef.nazla.ui.LocalStrings
import com.youssef.nazla.ui.NazlaViewModel
import com.youssef.nazla.ui.components.EmptyState
import com.youssef.nazla.ui.components.GroupCard
import com.youssef.nazla.ui.components.GroupFoot
import com.youssef.nazla.ui.components.GroupLabel
import com.youssef.nazla.ui.components.PressableBox
import com.youssef.nazla.ui.components.RowDivider
import com.youssef.nazla.ui.components.Thumb
import com.youssef.nazla.ui.formatBytes
import com.youssef.nazla.ui.formatDate
import com.youssef.nazla.ui.theme.LocalNazla
import com.youssef.nazla.ui.theme.NazlaType

@Composable
fun LibraryScreen(vm: NazlaViewModel) {
    val s = LocalStrings.current
    val x = LocalExtra.current
    val p = LocalNazla.current
    val downloads by vm.downloads.collectAsState()
    val context = LocalContext.current

    val weekAgo = System.currentTimeMillis() - 7L * 24 * 60 * 60 * 1000
    val thisWeek = downloads.filter { it.savedAt >= weekAgo }
    val older = downloads.filter { it.savedAt < weekAgo }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 120.dp)
    ) {
        if (downloads.isEmpty()) {
            item {
                GroupCard {
                    EmptyState(title = s.libraryEmptyTitle, body = s.libraryEmptySub)
                }
            }
        }
        if (thisWeek.isNotEmpty()) {
            item { GroupLabel(text = x.sectionThisWeek) }
            item {
                GroupCard {
                    thisWeek.forEachIndexed { index, item ->
                        if (index > 0) RowDivider(startIndent = 14.dp)
                        LibraryRow(
                            item = item,
                            english = s.english,
                            onPlay = { vm.play(item) },
                            onMore = { vm.openSheet(item) }
                        )
                    }
                }
            }
        }
        if (older.isNotEmpty()) {
            item { GroupLabel(text = x.sectionOlder) }
            item {
                GroupCard {
                    older.forEachIndexed { index, item ->
                        if (index > 0) RowDivider(startIndent = 14.dp)
                        LibraryRow(
                            item = item,
                            english = s.english,
                            onPlay = { vm.play(item) },
                            onMore = { vm.openSheet(item) }
                        )
                    }
                }
            }
        }
        if (downloads.isNotEmpty()) {
            item {
                GroupFoot(
                    text = x.storage.format(storageText(context, downloads), totalText(context)),
                    modifier = Modifier.padding(top = 9.dp)
                )
            }
        }
    }
}

private fun storageText(context: android.content.Context, items: List<DownloadItem>): String {
    val used = items.sumOf { it.sizeBytes }
    return formatBytes(used).ifEmpty { "0 MB" }
}

private fun totalText(context: android.content.Context): String = runCatching {
    val stat = StatFs(Environment.getDataDirectory().absolutePath)
    formatBytes(stat.blockCountLong * stat.blockSizeLong)
}.getOrDefault("")

@Composable
private fun LibraryRow(item: DownloadItem, english: Boolean, onPlay: () -> Unit, onMore: () -> Unit) {
    val p = LocalNazla.current
    PressableBox(
        onClick = onPlay,
        onLongClick = onMore,
        scale = 1f,
        pressedColor = p.fill,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title.ifEmpty { item.code },
                    color = p.label,
                    style = NazlaType.body,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = listOfNotNull(
                        item.quality.takeIf { it.isNotEmpty() },
                        formatDate(item.savedAt, english).takeIf { it.isNotEmpty() }
                    ).joinToString(" · "),
                    color = p.label2,
                    style = NazlaType.subheadline,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = formatBytes(item.sizeBytes),
                color = p.label2,
                style = NazlaType.body.copy(fontFeatureSettings = "tnum"),
            )
            Spacer(Modifier.width(10.dp))
            Thumb(url = item.thumbnail, size = 44.dp, radius = 10.dp)
        }
    }
}
