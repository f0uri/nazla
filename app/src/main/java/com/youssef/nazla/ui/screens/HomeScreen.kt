package com.youssef.nazla.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Warning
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
import com.youssef.nazla.ui.components.Badge
import com.youssef.nazla.ui.components.CircleIconButton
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
import com.youssef.nazla.ui.formatDate
import com.youssef.nazla.ui.theme.LocalNazla
import com.youssef.nazla.ui.theme.NazlaFonts

@Composable
fun HomeScreen(
    vm: NazlaViewModel,
    dark: Boolean,
    onToggleTheme: () -> Unit,
    onOpenLibrary: () -> Unit
) {
    val s = LocalStrings.current
    val p = LocalNazla.current
    val link by vm.link.collectAsState()
    val stage by vm.stage.collectAsState()
    val downloads by vm.downloads.collectAsState()
    val recent = downloads.take(3)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 132.dp)
    ) {
        item {
            ScreenTitle(
                title = s.appName,
                sub = s.navHomeSub,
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
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                UrlField(
                    value = link,
                    onValueChange = vm::setLink,
                    placeholder = s.homePlaceholder,
                    clearLabel = s.homeClear,
                    pasteLabel = s.homePaste,
                    onPaste = { vm.pasteFromClipboard() }
                )
                Spacer(Modifier.height(12.dp))
                PrimaryButton(
                    text = if (stage is NazlaViewModel.Stage.Resolving) s.stateResolving else s.homeDownload,
                    icon = Icons.Rounded.CloudDownload,
                    enabled = stage !is NazlaViewModel.Stage.Resolving && stage !is NazlaViewModel.Stage.Saving,
                    onClick = vm::analyze
                )
                Spacer(Modifier.height(16.dp))
            }
        }

        when (val current = stage) {
            is NazlaViewModel.Stage.Idle -> {
                item {
                    GroupFoot(text = s.homeHint, modifier = Modifier.padding(top = 0.dp))
                }
            }
            is NazlaViewModel.Stage.Resolving -> {
                item { StatusResolving() }
            }
            is NazlaViewModel.Stage.Ready -> {
                item { StatusReady(current, onPreview = vm::preview, onSave = vm::download) }
            }
            is NazlaViewModel.Stage.Saving -> {
                item { StatusSaving(current, onCancel = vm::cancel) }
            }
            is NazlaViewModel.Stage.Saved -> {
                item { StatusSaved(current.item, onPlay = { vm.play(current.item) }, onLibrary = onOpenLibrary) }
            }
            is NazlaViewModel.Stage.Failed -> {
                item { StatusFailed(current.key, onRetry = vm::analyze) }
            }
        }

        if (recent.isNotEmpty()) {
            item {
                Spacer(Modifier.height(24.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 12.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = s.recentTitle,
                        color = p.label2,
                        fontSize = 13.sp,
                        fontFamily = NazlaFonts,
                        modifier = Modifier.weight(1f)
                    )
                    TextButtonSmall(text = s.tabLibrary, onClick = onOpenLibrary)
                }
            }
            item {
                GroupCard {
                    recent.forEachIndexed { index, item ->
                        if (index > 0) RowDivider(startIndent = 70.dp)
                        RecentRow(item = item, english = s.english, onClick = { vm.play(item) })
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
    GroupCard {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = s.stateResolving,
                color = p.label,
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = NazlaFonts
            )
            Text(
                text = s.stateResolvingSub,
                color = p.label2,
                fontSize = 14.sp,
                fontFamily = NazlaFonts,
                modifier = Modifier.padding(top = 2.dp)
            )
            Spacer(Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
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
    GroupCard {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                PressableBox(
                    onClick = onPreview,
                    scale = 0.97f,
                    modifier = Modifier.clip(RoundedCornerShape(14.dp))
                ) {
                    Thumb(
                        url = ready.reel.thumbnail,
                        width = 56.dp,
                        height = 74.dp,
                        radius = 14.dp,
                        playIcon = Icons.Rounded.PlayArrow,
                        playIconSize = 20.dp
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = ready.reel.title.ifEmpty { ready.reel.code },
                        color = p.label,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = NazlaFonts,
                        lineHeight = 22.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = listOfNotNull(
                            ready.reel.author.takeIf { it.isNotEmpty() },
                            ready.variant.qualityLabel
                        ).joinToString(" · "),
                        color = p.label2,
                        fontSize = 13.sp,
                        fontFamily = NazlaFonts,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Badge(text = s.streamBadge, live = true)
                        Badge(text = s.stateReady)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SecondaryButton(
                    text = s.homePreview,
                    icon = Icons.Rounded.PlayArrow,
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
    GroupCard {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = s.stateSaving,
                    color = p.label,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = NazlaFonts,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${saving.percent}%",
                    color = p.label2,
                    fontSize = 17.sp,
                    fontFamily = NazlaFonts
                )
            }
            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(p.fill)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(saving.percent / 100f)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(p.tint)
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (saving.total > 0) {
                        "${formatBytes(saving.written)} / ${formatBytes(saving.total)}"
                    } else {
                        s.stateSavingSub
                    },
                    color = p.label2,
                    fontSize = 13.sp,
                    fontFamily = NazlaFonts,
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
    GroupCard {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                PressableBox(
                    onClick = onPlay,
                    scale = 0.97f,
                    modifier = Modifier.clip(RoundedCornerShape(14.dp))
                ) {
                    Thumb(
                        url = item.thumbnail,
                        width = 56.dp,
                        height = 74.dp,
                        radius = 14.dp,
                        playIcon = Icons.Rounded.PlayArrow,
                        playIconSize = 20.dp
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = s.stateSaved,
                        color = p.label,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = NazlaFonts
                    )
                    Text(
                        text = s.stateSavedSub,
                        color = p.label2,
                        fontSize = 13.sp,
                        fontFamily = NazlaFonts,
                        modifier = Modifier.padding(top = 3.dp)
                    )
                    Text(
                        text = listOfNotNull(
                            formatBytes(item.sizeBytes).takeIf { it.isNotEmpty() },
                            formatDate(item.savedAt, s.english).takeIf { it.isNotEmpty() }
                        ).joinToString(" · "),
                        color = p.label2,
                        fontSize = 13.sp,
                        fontFamily = NazlaFonts,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SecondaryButton(
                    text = s.tabLibrary,
                    modifier = Modifier.weight(1f),
                    onClick = onLibrary
                )
                PrimaryButton(
                    text = s.mediaPlay,
                    icon = Icons.Rounded.PlayArrow,
                    modifier = Modifier.weight(1f),
                    onClick = onPlay
                )
            }
        }
    }
}

@Composable
private fun StatusFailed(key: String, onRetry: () -> Unit) {
    val s = LocalStrings.current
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
        else -> s.errNetwork
    }
    GroupCard {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(29.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(p.red.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Warning, contentDescription = null, tint = p.red, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    text = s.errTitle,
                    color = p.label,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = NazlaFonts
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = message,
                color = p.label2,
                fontSize = 14.sp,
                lineHeight = 21.sp,
                fontFamily = NazlaFonts
            )
            Spacer(Modifier.height(12.dp))
            SecondaryButton(text = s.playerRetry, onClick = onRetry)
        }
    }
}

@Composable
private fun RecentRow(item: DownloadItem, english: Boolean, onClick: () -> Unit) {
    val p = LocalNazla.current
    PressableBox(
        onClick = onClick,
        scale = 1f,
        pressedColor = p.fill,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Thumb(
                url = item.thumbnail,
                width = 46.dp,
                height = 60.dp,
                radius = 12.dp,
                playIcon = Icons.Rounded.PlayArrow,
                playIconSize = 16.dp
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title.ifEmpty { item.code },
                    color = p.label,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = NazlaFonts,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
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
        }
    }
}
