package com.youssef.nazla.ui.screens

import android.os.StatFs
import android.os.Environment
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.youssef.nazla.ui.ltr
import com.youssef.nazla.ui.formatDate
import com.youssef.nazla.ui.theme.LocalNazla
import com.youssef.nazla.ui.theme.LocalTextStep
import com.youssef.nazla.ui.theme.NazlaType
import com.youssef.nazla.ui.theme.TypeSteps

@Composable
fun LibraryScreen(vm: NazlaViewModel) {
    val s = LocalStrings.current
    val x = LocalExtra.current
    val p = LocalNazla.current
    val downloads by vm.downloads.collectAsState()

    val weekAgo = System.currentTimeMillis() - 7L * 24 * 60 * 60 * 1000
    val thisWeek = downloads.filter { it.savedAt >= weekAgo }
    val older = downloads.filter { it.savedAt < weekAgo }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 120.dp)
    ) {
        if (downloads.isEmpty()) {
            item {
                Spacer(Modifier.height(28.dp))
                EmptyState(title = s.libraryEmptyTitle, body = s.libraryEmptySub)
            }
        }
        if (thisWeek.isNotEmpty()) {
            item { GroupLabel(text = x.sectionThisWeek) }
            items(thisWeek) { item ->
                LibraryRow(
                    item = item,
                    english = s.english,
                    onPlay = { vm.play(item) },
                    onMore = { vm.openSheet(item) },
                    onDelete = { vm.deleteItem(item) }
                )
            }
        }
        if (older.isNotEmpty()) {
            item { GroupLabel(text = x.sectionOlder) }
            items(older) { item ->
                LibraryRow(
                    item = item,
                    english = s.english,
                    onPlay = { vm.play(item) },
                    onMore = { vm.openSheet(item) },
                    onDelete = { vm.deleteItem(item) }
                )
            }
        }
        if (downloads.isNotEmpty()) {
            item {
                val used = formatBytes(downloads.sumOf { it.sizeBytes })
                val total = totalText()
                GroupFoot(
                    text = if (total.isEmpty()) {
                        x.storageUsed.format(ltr(used))
                    } else {
                        x.storage.format(ltr(used), ltr(total))
                    },
                    modifier = Modifier.padding(top = 9.dp)
                )
            }
        }
    }
}

private fun totalText(): String = runCatching {
    val dir = Environment.getDataDirectory() ?: return ""
    val stat = StatFs(dir.absolutePath)
    formatBytes(stat.blockCountLong * stat.blockSizeLong)
}.getOrDefault("")

@Composable
private fun LibraryRow(
    item: DownloadItem,
    english: Boolean,
    onPlay: () -> Unit,
    onMore: () -> Unit,
    onDelete: () -> Unit
) {
    val p = LocalNazla.current
    val s = LocalStrings.current
    val stacked = TypeSteps.ratio(LocalTextStep.current) >= 1.6f
    PressableBox(
        onClick = onPlay,
        onLongClick = onMore,
        scale = 1f,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 5.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(p.card)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title.ifEmpty { item.code },
                    color = p.label,
                    style = NazlaType.headline,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = listOfNotNull(
                        item.quality.takeIf { it.isNotEmpty() },
                        formatDate(item.savedAt, english).takeIf { it.isNotEmpty() }
                    ).joinToString(" · "),
                    color = p.label2,
                    style = NazlaType.rowSub,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (stacked) {
                    Text(
                        text = ltr(formatBytes(item.sizeBytes)),
                        color = p.label2,
                        style = NazlaType.body.copy(fontFeatureSettings = "tnum"),
                    )
                }
            }
            if (!stacked) {
                Spacer(Modifier.width(10.dp))
                Text(
                    text = ltr(formatBytes(item.sizeBytes)),
                    color = p.label2,
                    style = NazlaType.body.copy(fontFeatureSettings = "tnum"),
                )
            }
            Spacer(Modifier.width(10.dp))
            Thumb(url = item.thumbnail, size = 56.dp, radius = 14.dp, title = item.title)
            Spacer(Modifier.width(6.dp))
            PressableBox(
                onClick = onDelete,
                scale = 0.92f,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(p.label.copy(alpha = 0.12f))
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = s.remove,
                        tint = p.label,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}
