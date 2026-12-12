package com.youssef.nazla.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.youssef.nazla.data.DownloadItem
import com.youssef.nazla.ui.LocalExtra
import com.youssef.nazla.ui.LocalStrings
import com.youssef.nazla.ui.NazlaViewModel
import com.youssef.nazla.ui.components.GroupCard
import com.youssef.nazla.ui.components.GroupFoot
import com.youssef.nazla.ui.components.GroupLabel
import com.youssef.nazla.ui.components.PressableBox
import com.youssef.nazla.ui.components.PrimaryButton
import com.youssef.nazla.ui.components.RowDivider
import com.youssef.nazla.ui.components.ScreenTitle
import com.youssef.nazla.ui.components.SecondaryButton
import com.youssef.nazla.ui.components.TextButtonSmall
import com.youssef.nazla.ui.components.Thumb
import com.youssef.nazla.ui.components.UrlField
import com.youssef.nazla.ui.formatBytes
import com.youssef.nazla.ui.ltr
import com.youssef.nazla.ui.formatDate
import com.youssef.nazla.ui.theme.LocalNazla
import com.youssef.nazla.ui.theme.NazlaType

@Composable
fun HomeScreen(vm: NazlaViewModel, onOpenLibrary: () -> Unit) {
    val s = LocalStrings.current
    val x = LocalExtra.current
    val p = LocalNazla.current
    val link by vm.link.collectAsState()
    val stage by vm.stage.collectAsState()
    val downloads by vm.downloads.collectAsState()
    val recent = downloads.take(3)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 120.dp)
    ) {
        item {
            ScreenTitle(title = s.appName, sub = s.navHomeSub)
            Spacer(Modifier.height(16.dp))
        }
        item {
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                UrlField(
                    value = link,
                    onValueChange = vm::setLink,
                    placeholder = s.homePlaceholder,
                    clearLabel = s.homeClear,
                    pasteLabel = s.homePaste,
                    onPaste = vm::pasteFromClipboard
                )
                Spacer(Modifier.height(12.dp))
                PrimaryButton(
                    text = s.homeDownload,
                    icon = Icons.Rounded.CloudDownload,
                    enabled = stage !is NazlaViewModel.Stage.Resolving && stage !is NazlaViewModel.Stage.Saving,
                    busy = stage is NazlaViewModel.Stage.Resolving,
                    onClick = vm::analyze
                )
            }
        }
        when (val current = stage) {
            // The field carries the hint itself; the line under the button was a duplicate.
            is NazlaViewModel.Stage.Idle -> Unit
            is NazlaViewModel.Stage.Resolving -> Unit
            is NazlaViewModel.Stage.Ready -> item {
                StatusReady(current, onPreview = vm::preview, onSave = vm::download)
            }
            is NazlaViewModel.Stage.Saving -> item { StatusSaving(current, onCancel = vm::cancel) }
            is NazlaViewModel.Stage.Saved -> item {
                StatusSaved(current.item, onPlay = { vm.play(current.item) }, onLibrary = onOpenLibrary)
            }
            is NazlaViewModel.Stage.Failed -> item { StatusFailed(current.key, onRetry = vm::analyze) }
        }

        if (recent.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 12.dp, top = 20.dp, bottom = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = s.recentTitle, color = p.label2, style = NazlaType.footnote)
                    Spacer(Modifier.weight(1f))
                    TextButtonSmall(text = s.tabLibrary, onClick = onOpenLibrary)
                }
            }
            item {
                GroupCard {
                    recent.forEachIndexed { index, item ->
                        if (index > 0) RowDivider(startIndent = 14.dp)
                        RecentRow(
                            item = item,
                            english = s.english,
                            onClick = { vm.play(item) },
                            onLong = { vm.openSheet(item) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusResolving() {
    val s = LocalStrings.current
    val p = LocalNazla.current
    GroupCard(modifier = Modifier.padding(top = 16.dp)) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(text = s.stateResolving, color = p.label, style = NazlaType.body)
            Text(
                text = s.stateResolvingSub,
                color = p.label2,
                style = NazlaType.subheadline,
                modifier = Modifier.padding(top = 2.dp)
            )
            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(p.fill)
            )
        }
    }
}

@Composable
private fun StatusReady(
    ready: NazlaViewModel.Stage.Ready,
    onPreview: () -> Unit,
    onSave: () -> Unit
) {
    val s = LocalStrings.current
    val p = LocalNazla.current
    GroupCard(modifier = Modifier.padding(top = 16.dp)) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Thumb(url = ready.reel.thumbnail, size = 44.dp, radius = 10.dp)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = ready.reel.title.ifEmpty { ready.reel.code },
                        color = p.label,
                        style = NazlaType.body,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = listOfNotNull(
                            ready.reel.author.takeIf { it.isNotEmpty() },
                            ready.variant.qualityLabel
                        ).joinToString(" · "),
                        color = p.label2,
                        style = NazlaType.subheadline,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SecondaryButton(
                    text = s.homePreview,
                    modifier = Modifier.weight(1f),
                    onClick = onPreview
                )
                PrimaryButton(
                    text = s.mediaSave,
                    modifier = Modifier.weight(1f),
                    onClick = onSave
                )
            }
        }
    }
}

@Composable
private fun StatusSaving(saving: NazlaViewModel.Stage.Saving, onCancel: () -> Unit) {
    val s = LocalStrings.current
    val p = LocalNazla.current
    GroupCard(modifier = Modifier.padding(top = 16.dp)) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = s.stateSaving,
                    color = p.label,
                    style = NazlaType.body,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${saving.percent}%",
                    color = p.label2,
                    style = NazlaType.body.copy(fontFeatureSettings = "tnum"),
                )
            }
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(p.fill)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(saving.percent / 100f)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(p.accent)
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (saving.total > 0) {
                        ltr("${formatBytes(saving.written)} / ${formatBytes(saving.total)}")
                    } else {
                        s.stateSavingSub
                    },
                    color = p.label2,
                    style = NazlaType.footnote,
                    modifier = Modifier.weight(1f)
                )
                TextButtonSmall(text = s.cancel, onClick = onCancel, danger = true)
            }
        }
    }
}

@Composable
private fun StatusSaved(item: DownloadItem, onPlay: () -> Unit, onLibrary: () -> Unit) {
    val s = LocalStrings.current
    val p = LocalNazla.current
    GroupCard(modifier = Modifier.padding(top = 16.dp)) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Thumb(url = item.thumbnail, size = 44.dp, radius = 10.dp)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = s.stateSaved, color = p.label, style = NazlaType.body)
                    Text(
                        text = s.stateSavedSub,
                        color = p.label2,
                        style = NazlaType.subheadline,
                        maxLines = 2
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SecondaryButton(text = s.tabLibrary, modifier = Modifier.weight(1f), onClick = onLibrary)
                PrimaryButton(text = s.mediaPlay, modifier = Modifier.weight(1f), onClick = onPlay)
            }
        }
    }
}

@Composable
private fun StatusFailed(key: String, onRetry: () -> Unit) {
    val s = LocalStrings.current
    val x = LocalExtra.current
    val p = LocalNazla.current
    val message = when (key) {
        "EMPTY" -> s.errEmpty
        "INVALID" -> s.errInvalid
        "NOT_FOUND" -> s.errNotFound
        "LOGIN_REQUIRED" -> s.errLogin
        "RATE_LIMITED" -> s.errRate
        "PARSE_FAILED" -> s.errParse
        "NO_VIDEO" -> s.errNoVideo
        "DOWNLOAD" -> s.errDownload
        "WIFI_ONLY" -> x.errWifiOnly
        else -> s.errNetwork
    }
    GroupCard(modifier = Modifier.padding(top = 16.dp)) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Warning, contentDescription = null, tint = p.destructive, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(text = s.errTitle, color = p.label, style = NazlaType.headline)
            }
            Spacer(Modifier.height(6.dp))
            Text(text = message, color = p.label2, style = NazlaType.subheadline)
            Spacer(Modifier.height(12.dp))
            SecondaryButton(text = s.playerRetry, onClick = onRetry)
        }
    }
}

@Composable
private fun RecentRow(item: DownloadItem, english: Boolean, onClick: () -> Unit, onLong: () -> Unit) {
    val p = LocalNazla.current
    PressableBox(
        onClick = onClick,
        onLongClick = onLong,
        scale = 1f,
        pressedColor = p.fill,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp),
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
                text = ltr(formatBytes(item.sizeBytes)),
                color = p.label2,
                style = NazlaType.body.copy(fontFeatureSettings = "tnum"),
            )
            Spacer(Modifier.width(10.dp))
            Thumb(url = item.thumbnail, size = 44.dp, radius = 10.dp)
        }
    }
}
