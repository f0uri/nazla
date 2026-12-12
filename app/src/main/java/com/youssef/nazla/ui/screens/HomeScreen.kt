package com.youssef.nazla.ui.screens

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.youssef.nazla.data.VideoVariant
import com.youssef.nazla.ui.LocalStrings
import com.youssef.nazla.ui.NazlaViewModel
import com.youssef.nazla.ui.components.CtaButton
import com.youssef.nazla.ui.components.GroupCard
import com.youssef.nazla.ui.components.IconCircle
import com.youssef.nazla.ui.components.IosChip
import com.youssef.nazla.ui.components.ScreenTitle
import com.youssef.nazla.ui.formatSize
import com.youssef.nazla.ui.theme.LocalNazla
import com.youssef.nazla.ui.theme.NazlaColors
import com.youssef.nazla.ui.theme.NazlaFonts

@Composable
fun HomeScreen(vm: NazlaViewModel, dark: Boolean, onToggleTheme: () -> Unit, onOpenLibrary: () -> Unit) {
    val palette = LocalNazla.current
    val s = LocalStrings.current
    val context = LocalContext.current
    val link by vm.link.collectAsState()
    val state by vm.state.collectAsState()

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 120.dp)
    ) {
        item {
            val status = when (val current = state) {
                is NazlaViewModel.UiState.Analyzing -> s.analyzing to -1
                is NazlaViewModel.UiState.Downloading -> (s.downloading + " " + current.progress + "%") to current.progress
                is NazlaViewModel.UiState.Done -> s.downloaded to -1
                else -> null
            }
            if (status != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .clip(CircleShape)
                        .background(palette.ink)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(NazlaColors.Accent)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = status.first,
                        color = palette.bg,
                        fontSize = 13.sp,
                        fontFamily = NazlaFonts,
                        modifier = Modifier.weight(1f)
                    )
                    if (status.second >= 0) {
                        Text(
                            text = status.second.toString() + "%",
                            color = palette.bg,
                            fontSize = 13.sp,
                            fontFamily = NazlaFonts
                        )
                    }
                }
            }
        }

        item {
            ScreenTitle(text = s.appName) {
                IconCircle(
                    icon = if (dark) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                    onClick = onToggleTheme
                )
            }
        }
        item {
            Text(
                text = s.linkLabel,
                fontSize = 13.sp,
                color = palette.mute,
                fontFamily = NazlaFonts,
                modifier = Modifier.padding(top = 14.dp, bottom = 6.dp, start = 4.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(CircleShape)
                    .background(palette.fill)
                    .padding(start = 18.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (link.isEmpty()) {
                        Text(
                            text = s.linkHint,
                            fontSize = 15.sp,
                            color = palette.mute,
                            fontFamily = NazlaFonts,
                            maxLines = 1
                        )
                    }
                    BasicTextField(
                        value = link,
                        onValueChange = vm::setLink,
                        singleLine = true,
                        textStyle = TextStyle(color = palette.ink, fontSize = 15.sp, fontFamily = NazlaFonts),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Go
                        ),
                        cursorBrush = SolidColor(NazlaColors.Accent),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable {
                            val clip = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val text = clip.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
                            if (!text.isNullOrBlank()) vm.setLink(text)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.ContentPaste,
                        contentDescription = s.paste,
                        tint = palette.mute,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        item {
            Box(modifier = Modifier.padding(top = 12.dp)) {
                val enabled = link.isNotBlank() && state !is NazlaViewModel.UiState.Analyzing &&
                    state !is NazlaViewModel.UiState.Downloading
                CtaButton(text = if (state is NazlaViewModel.UiState.Analyzing) s.analyzing else s.analyze, enabled = enabled) {
                    vm.analyze()
                }
            }
        }

        when (val current = state) {
            is NazlaViewModel.UiState.Ready -> {
                item {
                    GroupCard(modifier = Modifier.padding(top = 16.dp)) {
                        if (current.reel.thumbnail.isNotEmpty()) {
                            AsyncImage(
                                model = current.reel.thumbnail,
                                contentDescription = null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1.4f)
                            )
                        }
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = current.reel.title,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.ink,
                                fontFamily = NazlaFonts,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (current.reel.author.isNotEmpty()) {
                                Text(
                                    text = "${s.author}: ${current.reel.author}",
                                    fontSize = 13.sp,
                                    color = palette.mute,
                                    fontFamily = NazlaFonts,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                            Text(
                                text = s.quality,
                                fontSize = 13.sp,
                                color = palette.mute,
                                fontFamily = NazlaFonts,
                                modifier = Modifier.padding(top = 12.dp, bottom = 6.dp)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                current.reel.videos.sortedBy { it.type }.forEach { variant: VideoVariant ->
                                    IosChip(
                                        text = variant.qualityLabel,
                                        selected = variant == current.selected,
                                        onClick = { vm.selectVariant(variant) }
                                    )
                                }
                            }
                        }
                    }
                }
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(58.dp)
                                .clip(CircleShape)
                                .background(palette.fill)
                                .clickable { vm.preview() },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = s.previewAction,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.ink,
                                fontFamily = NazlaFonts
                            )
                        }
                        Box(modifier = Modifier.weight(1.6f)) {
                            CtaButton(text = s.download) { vm.download() }
                        }
                    }
                }
            }

            is NazlaViewModel.UiState.Downloading -> {
                item {
                    GroupCard(modifier = Modifier.padding(top = 16.dp)) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "${s.downloading} ${current.progress}%",
                                fontSize = 15.sp,
                                color = palette.ink,
                                fontFamily = NazlaFonts
                            )
                            Spacer(Modifier.height(10.dp))
                            LinearProgressIndicator(
                                progress = { current.progress / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape),
                                color = NazlaColors.Accent,
                                trackColor = palette.fill
                            )
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = s.cancel,
                                fontSize = 15.sp,
                                color = NazlaColors.Accent,
                                fontFamily = NazlaFonts,
                                modifier = Modifier.clickable { vm.cancel() }
                            )
                        }
                    }
                }
            }

            is NazlaViewModel.UiState.Done -> {
                item {
                    GroupCard(modifier = Modifier.padding(top = 16.dp)) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = s.downloaded,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.safeFg,
                                fontFamily = NazlaFonts
                            )
                            Text(
                                text = "${s.savedTo}: ${current.item.path}",
                                fontSize = 13.sp,
                                color = palette.mute,
                                fontFamily = NazlaFonts,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                            Text(
                                text = formatSize(current.item.sizeBytes),
                                fontSize = 13.sp,
                                color = palette.mute,
                                fontFamily = NazlaFonts,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                            Text(
                                text = s.library,
                                fontSize = 15.sp,
                                color = NazlaColors.Accent,
                                fontFamily = NazlaFonts,
                                modifier = Modifier
                                    .padding(top = 12.dp)
                                    .clickable { onOpenLibrary() }
                            )
                        }
                    }
                }
            }

            is NazlaViewModel.UiState.Error -> {
                item {
                    GroupCard(modifier = Modifier.padding(top = 16.dp)) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = errorText(current.key, s),
                                fontSize = 15.sp,
                                color = palette.highFg,
                                fontFamily = NazlaFonts
                            )
                            Text(
                                text = s.retry,
                                fontSize = 15.sp,
                                color = NazlaColors.Accent,
                                fontFamily = NazlaFonts,
                                modifier = Modifier
                                    .padding(top = 10.dp)
                                    .clickable { vm.analyze() }
                            )
                        }
                    }
                }
            }

            else -> Unit
        }

        item {
            Text(
                text = s.resolverNote,
                fontSize = 12.sp,
                color = palette.mute,
                fontFamily = NazlaFonts,
                modifier = Modifier.padding(top = 18.dp, start = 4.dp)
            )
        }
    }
}

fun errorText(key: String, s: com.youssef.nazla.ui.Strings): String = when (key) {
    "INVALID" -> s.errInvalidLink
    "LOGIN_REQUIRED" -> s.errLoginRequired
    "NOT_FOUND" -> s.errNotFound
    "RATE_LIMITED" -> s.errRateLimited
    "NETWORK" -> s.errNetwork
    "DOWNLOAD" -> s.errDownload
    else -> s.errParse
}
