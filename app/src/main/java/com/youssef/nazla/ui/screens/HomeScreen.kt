package com.youssef.nazla.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.youssef.nazla.data.AppFacts
import com.youssef.nazla.data.RiskLevel
import com.youssef.nazla.risk.PermissionCopy
import com.youssef.nazla.ui.components.IconCircle
import com.youssef.nazla.ui.components.LevelPill
import com.youssef.nazla.ui.LocalStrings
import com.youssef.nazla.ui.NazlaViewModel
import com.youssef.nazla.ui.components.SectionHeader
import com.youssef.nazla.ui.components.ScreenTitle
import com.youssef.nazla.ui.components.AppIcon
import com.youssef.nazla.ui.components.GroupCard
import com.youssef.nazla.ui.components.IosRow
import com.youssef.nazla.ui.components.RowDivider
import com.youssef.nazla.ui.theme.LocalNazla
import com.youssef.nazla.ui.theme.NazlaColors
import com.youssef.nazla.ui.theme.NazlaFonts

@Composable
fun HomeScreen(
    vm: NazlaViewModel,
    dark: Boolean,
    onToggleTheme: () -> Unit,
    onOpenApp: (AppFacts) -> Unit,
    onOpenLimits: () -> Unit
) {
    val palette = LocalNazla.current
    val s = LocalStrings.current
    val apps by vm.apps.collectAsState()
    val scanning by vm.scanning.collectAsState()

    val counts = vm.countByLevel()
    val fine = counts.first
    val watch = counts.second
    val high = counts.third
    val total = apps.size

    val groupCounts = remember(apps) {
        apps.flatMap { PermissionCopy.groupsOf(it.permissions) }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(3)
    }

    val worthLook = remember(apps) {
        apps.filter { vm.levelOf(it) != RiskLevel.FINE }
            .sortedByDescending { vm.levelOf(it).ordinal }
            .take(3)
    }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 110.dp)
    ) {
        item {
            ScreenTitle(text = s.appName) {
                IconCircle(
                    icon = if (dark) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                    onClick = onToggleTheme
                )
            }
            Text(
                text = s.tagline,
                fontSize = 13.sp,
                color = palette.mute,
                fontFamily = NazlaFonts,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        item {
            GroupCard(modifier = Modifier.padding(top = 16.dp)) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = if (scanning) "—" else total.toString(),
                            fontSize = 34.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.ink,
                            fontFamily = NazlaFonts
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = s.installedApps,
                            fontSize = 14.sp,
                            color = palette.mute,
                            fontFamily = NazlaFonts,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                    ) {
                        if (total > 0) {
                            if (fine > 0) Box(
                                Modifier
                                    .weight(fine.toFloat())
                                    .fillMaxWidth()
                                    .background(NazlaColors.Green)
                            )
                            if (watch > 0) Box(
                                Modifier
                                    .weight(watch.toFloat())
                                    .fillMaxWidth()
                                    .background(NazlaColors.Amber)
                            )
                            if (high > 0) Box(
                                Modifier
                                    .weight(high.toFloat())
                                    .fillMaxWidth()
                                    .background(NazlaColors.Red)
                            )
                        } else {
                            Box(Modifier.weight(1f).fillMaxWidth().background(palette.fill))
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        LegendDot(NazlaColors.Green, "$fine ${s.levelFine}")
                        LegendDot(NazlaColors.Amber, "$watch ${s.levelWatch}")
                        LegendDot(NazlaColors.Red, "$high ${s.levelHigh}")
                    }
                }
            }
        }

        if (groupCounts.isNotEmpty()) {
            item { SectionHeader(s.mostPerms) }
            item {
                GroupCard {
                    groupCounts.forEachIndexed { index, entry ->
                        IosRow(
                            label = PermissionCopy.title(entry.key).get(s.english),
                            value = "${entry.value} ${s.appUnit}",
                            showDivider = index > 0,
                            onClick = null
                        )
                    }
                }
            }
        }

        if (worthLook.isNotEmpty()) {
            item { SectionHeader(s.worthLook) }
            item {
                GroupCard {
                    worthLook.forEachIndexed { index, app ->
                        if (index > 0) RowDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AppIcon(vm.repo, app.packageName, 36.dp)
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
                                Text(
                                    text = PermissionCopy.groupsOf(app.permissions)
                                        .take(3)
                                        .joinToString(" · ") { PermissionCopy.title(it).get(s.english) },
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

        item {
            GroupCard(modifier = Modifier.padding(top = 12.dp)) {
                IosRow(
                    label = s.cantSeeTitle,
                    sublabel = s.cantSeeSub,
                    onClick = onOpenLimits,
                    trailing = {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = null,
                            tint = palette.infoFg,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun LegendDot(color: androidx.compose.ui.graphics.Color, text: String) {
    val palette = LocalNazla.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(5.dp))
        Text(text = text, fontSize = 13.sp, color = palette.mute, fontFamily = NazlaFonts)
    }
}
