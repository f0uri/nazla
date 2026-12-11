package com.youssef.nazla.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.youssef.nazla.ui.LocalStrings
import com.youssef.nazla.ui.components.BackTopBar
import com.youssef.nazla.ui.components.GroupCard
import com.youssef.nazla.ui.components.IosRow
import com.youssef.nazla.ui.components.SectionHeader
import com.youssef.nazla.ui.theme.LocalNazla
import com.youssef.nazla.ui.theme.NazlaFonts

@Composable
fun LimitsScreen(onBack: () -> Unit) {
    val palette = LocalNazla.current
    val s = LocalStrings.current

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 0.dp, bottom = 40.dp)
    ) {
        item {
            BackTopBar(
                title = s.limitsTitle,
                onBack = onBack,
                backIcon = Icons.AutoMirrored.Filled.KeyboardArrowRight
            )
        }
        item {
            Text(
                text = s.limitsLead,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.ink,
                fontFamily = NazlaFonts,
                modifier = Modifier.padding(top = 6.dp)
            )
            Text(
                text = s.limitsSub,
                fontSize = 14.sp,
                color = palette.mute,
                fontFamily = NazlaFonts,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        item { SectionHeader(s.fourThings) }
        item {
            GroupCard {
                LimitRow(Icons.Filled.BarChart, s.traffic, s.trafficSub, false)
                LimitRow(Icons.Filled.TrackChanges, s.trackers, s.trackersSub, true)
                LimitRow(Icons.Filled.Schedule, s.live, s.liveSub, true)
                LimitRow(Icons.Filled.Visibility, s.dataUse, s.dataUseSub, true)
            }
        }
        item { SectionHeader(s.whatIRead) }
        item {
            GroupCard {
                IosRow(label = s.readPerms, value = "PackageManager")
                IosRow(label = s.readSource, value = "InstallSourceInfo", showDivider = true)
                IosRow(label = s.readTarget, value = "targetSdk", showDivider = true)
            }
        }
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(palette.infoBg)
                    .padding(14.dp)
            ) {
                Text(
                    text = s.limitsNote,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.infoFg,
                    fontFamily = NazlaFonts
                )
            }
        }
    }
}

@Composable
private fun LimitRow(icon: ImageVector, title: String, sub: String, divider: Boolean) {
    val palette = LocalNazla.current
    Column {
        if (divider) {
            androidx.compose.foundation.layout.Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp)
                    .size(width = 1.dp, height = 0.5.dp)
                    .background(palette.sep)
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.ink,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.ink,
                    fontFamily = NazlaFonts
                )
                Text(
                    text = sub,
                    fontSize = 13.sp,
                    color = palette.mute,
                    fontFamily = NazlaFonts
                )
            }
        }
    }
}
