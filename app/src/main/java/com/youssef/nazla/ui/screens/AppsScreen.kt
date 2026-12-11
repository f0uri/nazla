package com.youssef.nazla.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.youssef.nazla.data.AppFacts
import com.youssef.nazla.data.PermGroup
import com.youssef.nazla.data.RiskLevel
import com.youssef.nazla.risk.PermissionCopy
import com.youssef.nazla.ui.Feedback
import com.youssef.nazla.ui.LocalStrings
import com.youssef.nazla.ui.NazlaViewModel
import com.youssef.nazla.ui.components.AppIcon
import com.youssef.nazla.ui.components.GroupCard
import com.youssef.nazla.ui.components.IosChip
import com.youssef.nazla.ui.components.LevelPill
import com.youssef.nazla.ui.components.RowDivider
import com.youssef.nazla.ui.components.ScreenTitle
import com.youssef.nazla.ui.formatDate
import com.youssef.nazla.ui.theme.LocalNazla
import com.youssef.nazla.ui.theme.NazlaColors
import com.youssef.nazla.ui.theme.NazlaFonts

private enum class Filter { ALL, HIGH, CAMERA, MIC, LOCATION }

@Composable
fun AppsScreen(vm: NazlaViewModel, onOpenApp: (AppFacts) -> Unit) {
    val palette = LocalNazla.current
    val s = LocalStrings.current
    val view = LocalView.current
    val apps by vm.apps.collectAsState()
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(Filter.ALL) }
    var byName by remember { mutableStateOf(false) }

    val shown = apps.filter { app ->
        val matchesQuery = query.isBlank() || app.label.contains(query, ignoreCase = true)
        val matchesFilter = when (filter) {
            Filter.ALL -> true
            Filter.HIGH -> vm.levelOf(app) == RiskLevel.HIGH
            Filter.CAMERA -> app.permissions.contains("android.permission.CAMERA")
            Filter.MIC -> app.permissions.contains("android.permission.RECORD_AUDIO")
            Filter.LOCATION -> PermissionCopy.groupsOf(app.permissions).contains(PermGroup.LOCATION)
        }
        matchesQuery && matchesFilter
    }.let { list ->
        if (byName) list.sortedBy { it.label.lowercase() }
        else list.sortedWith(
            compareByDescending<AppFacts> { vm.levelOf(it).ordinal }.thenBy { it.label.lowercase() }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 110.dp)
    ) {
        item {
            ScreenTitle(text = s.tabApps)
            Text(
                text = "${apps.size} ${s.apps}",
                fontSize = 13.sp,
                color = palette.mute,
                fontFamily = NazlaFonts,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp)
                    .height(44.dp)
                    .clip(CircleShape)
                    .background(palette.fill)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                    tint = palette.mute,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            text = s.searchHint,
                            fontSize = 17.sp,
                            color = palette.mute,
                            fontFamily = NazlaFonts
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = palette.ink,
                            fontSize = 17.sp,
                            fontFamily = NazlaFonts
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        cursorBrush = SolidColor(NazlaColors.Accent),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IosChip(s.all, filter == Filter.ALL) { filter = Filter.ALL }
                IosChip(s.filterHigh, filter == Filter.HIGH) { filter = Filter.HIGH }
                IosChip(s.filterCamera, filter == Filter.CAMERA) { filter = Filter.CAMERA }
                IosChip(s.filterMic, filter == Filter.MIC) { filter = Filter.MIC }
                IosChip(s.filterLocation, filter == Filter.LOCATION) { filter = Filter.LOCATION }
            }
        }
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (byName) s.sortName else s.sortByRisk,
                    fontSize = 13.sp,
                    color = palette.mute,
                    fontFamily = NazlaFonts,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = s.change,
                    fontSize = 13.sp,
                    color = NazlaColors.Accent,
                    fontFamily = NazlaFonts,
                    modifier = Modifier
                        .clickable {
                            Feedback.tap(view)
                            byName = !byName
                        }
                        .padding(start = 8.dp)
                )
            }
        }
        if (shown.isEmpty()) {
            item {
                Text(
                    text = s.noApps,
                    fontSize = 15.sp,
                    color = palette.mute,
                    fontFamily = NazlaFonts,
                    modifier = Modifier.padding(top = 24.dp)
                )
            }
        }
        item {
            GroupCard {
                shown.forEachIndexed { index, app ->
                    if (index > 0) RowDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                            Feedback.tap(view)
                            onOpenApp(app)
                        }
                            .padding(horizontal = 16.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppIcon(vm.repo, app.packageName, 40.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = app.label,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.ink,
                                fontFamily = NazlaFonts,
                                maxLines = 1
                            )
                            val source = when {
                                app.installSourceLabel.isNotEmpty() -> app.installSourceLabel
                                app.isSystem -> s.systemApp
                                else -> s.unknownSource
                            }
                            Text(
                                text = "$source · ${formatDate(app.lastUpdate, s.english)}",
                                fontSize = 13.sp,
                                color = palette.mute,
                                fontFamily = NazlaFonts,
                                maxLines = 1
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        LevelPill(vm.levelOf(app))
                    }
                }
            }
        }
    }
}
