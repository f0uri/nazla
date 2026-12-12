package com.youssef.nazla.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.youssef.nazla.data.DownloadItem
import com.youssef.nazla.ui.LocalStrings
import com.youssef.nazla.ui.NazlaViewModel
import com.youssef.nazla.ui.components.GroupCard
import com.youssef.nazla.ui.components.RowDivider
import com.youssef.nazla.ui.components.ScreenTitle
import com.youssef.nazla.ui.formatDate
import com.youssef.nazla.ui.formatSize
import com.youssef.nazla.ui.theme.LocalNazla
import com.youssef.nazla.ui.theme.NazlaColors
import com.youssef.nazla.ui.theme.NazlaFonts

@Composable
fun LibraryScreen(vm: NazlaViewModel) {
    val palette = LocalNazla.current
    val s = LocalStrings.current
    val context = LocalContext.current
    val items by vm.downloads.collectAsState()
    var pendingDelete by remember { mutableStateOf<DownloadItem?>(null) }
    var confirmClear by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 120.dp)
    ) {
        item {
            ScreenTitle(text = s.library) {
                if (items.isNotEmpty()) {
                    Text(
                        text = s.deleteAll,
                        fontSize = 15.sp,
                        color = NazlaColors.Accent,
                        fontFamily = NazlaFonts,
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .clickable { confirmClear = true }
                    )
                }
            }
            Text(
                text = "${items.size}",
                fontSize = 13.sp,
                color = palette.mute,
                fontFamily = NazlaFonts,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
        if (items.isEmpty()) {
            item {
                Text(
                    text = s.emptyLibrary,
                    fontSize = 15.sp,
                    color = palette.mute,
                    fontFamily = NazlaFonts,
                    modifier = Modifier.padding(top = 28.dp)
                )
            }
        } else {
            item {
                GroupCard(modifier = Modifier.padding(top = 14.dp)) {
                    items.forEachIndexed { index, item ->
                        if (index > 0) RowDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 6.dp, top = 9.dp, bottom = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(palette.fill),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = null,
                                    tint = palette.ink,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { vm.play(item) }
                            ) {
                                Text(
                                    text = item.title,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.ink,
                                    fontFamily = NazlaFonts,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${formatSize(item.sizeBytes)} · ${formatDate(item.savedAt, s.english)}",
                                    fontSize = 13.sp,
                                    color = palette.mute,
                                    fontFamily = NazlaFonts,
                                    maxLines = 1
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clickable { pendingDelete = item },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = s.delete,
                                    tint = palette.highFg,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(s.deleteOneQuestion, fontFamily = NazlaFonts) },
            confirmButton = {
                TextButton(onClick = {
                    vm.deleteItem(item.uri)
                    pendingDelete = null
                }) { Text(s.yes, fontFamily = NazlaFonts) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text(s.no, fontFamily = NazlaFonts) }
            }
        )
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(s.deleteAllQuestion, fontFamily = NazlaFonts) },
            confirmButton = {
                TextButton(onClick = {
                    vm.clearAll()
                    confirmClear = false
                }) { Text(s.yes, fontFamily = NazlaFonts) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text(s.no, fontFamily = NazlaFonts) }
            }
        )
    }
}
