package com.youssef.nazla.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.youssef.nazla.data.AppFacts
import com.youssef.nazla.data.PermGroup
import com.youssef.nazla.data.RiskLevel
import com.youssef.nazla.risk.PermissionCopy
import com.youssef.nazla.ui.LocalStrings
import com.youssef.nazla.ui.NazlaViewModel
import com.youssef.nazla.ui.components.AppIcon
import com.youssef.nazla.ui.components.BackTopBar
import com.youssef.nazla.ui.components.CtaButton
import com.youssef.nazla.ui.components.GroupCard
import com.youssef.nazla.ui.components.IosRow
import com.youssef.nazla.ui.components.LevelPill
import com.youssef.nazla.ui.components.SectionHeader
import com.youssef.nazla.ui.formatDate
import com.youssef.nazla.ui.theme.LocalNazla
import com.youssef.nazla.ui.theme.NazlaFonts

private fun groupIcon(group: PermGroup): ImageVector = when (group) {
    PermGroup.CAMERA_MIC -> Icons.Filled.CameraAlt
    PermGroup.LOCATION -> Icons.Filled.Place
    PermGroup.CONTACTS -> Icons.Filled.Contacts
    PermGroup.MESSAGES_CALLS -> Icons.Filled.Sms
    PermGroup.FILES_MEDIA -> Icons.Filled.PhotoLibrary
    PermGroup.CALENDAR -> Icons.Filled.CalendarMonth
    PermGroup.BODY_MOTION -> Icons.Filled.DirectionsRun
    PermGroup.OVERLAY -> Icons.Filled.Layers
    PermGroup.INSTALL_APPS -> Icons.Filled.Download
    PermGroup.INTERNET -> Icons.Filled.Language
    PermGroup.NOTIFICATIONS -> Icons.Filled.Notifications
}

@Composable
fun DetailScreen(vm: NazlaViewModel, app: AppFacts, onBack: () -> Unit) {
    val palette = LocalNazla.current
    val s = LocalStrings.current
    val context = LocalContext.current
    val read = vm.riskOf(app)
    val groups = PermissionCopy.groupsOf(app.permissions)
    val source = when {
        app.installSourceLabel.isNotEmpty() -> app.installSourceLabel
        app.isSystem -> s.systemApp
        else -> s.unknownSource
    }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 0.dp, bottom = 40.dp)
    ) {
        item {
            BackTopBar(
                title = s.detailTitle,
                onBack = onBack,
                backIcon = Icons.AutoMirrored.Filled.KeyboardArrowRight
            )
        }
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppIcon(vm.repo, app.packageName, 56.dp, corner = 15.dp)
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.label,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.ink,
                        fontFamily = NazlaFonts,
                        maxLines = 1
                    )
                    Text(
                        text = "${app.versionName ?: "—"} · $source",
                        fontSize = 13.sp,
                        color = palette.mute,
                        fontFamily = NazlaFonts,
                        maxLines = 1
                    )
                }
                Spacer(Modifier.width(8.dp))
                LevelPill(read.level)
            }
        }
        item {
            GroupCard(modifier = Modifier.padding(top = 14.dp)) {
                Column(modifier = Modifier.padding(14.dp)) {
                    val fg = when (read.level) {
                        RiskLevel.FINE -> palette.safeFg
                        RiskLevel.WATCH -> palette.watchFg
                        RiskLevel.HIGH -> palette.highFg
                    }
                    Text(
                        text = s.reasonsTitle,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = fg,
                        fontFamily = NazlaFonts
                    )
                    Spacer(Modifier.height(6.dp))
                    read.reasons.forEach { reason ->
                        Row(modifier = Modifier.padding(vertical = 3.dp)) {
                            Text(
                                text = "•",
                                color = palette.mute,
                                fontSize = 15.sp,
                                fontFamily = NazlaFonts,
                                modifier = Modifier.padding(end = 8.dp)
                            )
                            Text(
                                text = reason.text.get(s.english),
                                fontSize = 15.sp,
                                color = palette.ink,
                                fontFamily = NazlaFonts
                            )
                        }
                    }
                }
            }
        }
        if (groups.isNotEmpty()) {
            item { SectionHeader(s.permissionsPlain) }
            item {
                GroupCard {
                    groups.forEachIndexed { index, group ->
                        if (index > 0) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 16.dp)
                                    .height(0.5.dp)
                                    .background(palette.sep)
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = groupIcon(group),
                                contentDescription = null,
                                tint = palette.ink,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = PermissionCopy.title(group).get(s.english),
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.ink,
                                    fontFamily = NazlaFonts
                                )
                                Text(
                                    text = PermissionCopy.sentence(group).get(s.english),
                                    fontSize = 13.sp,
                                    color = palette.mute,
                                    fontFamily = NazlaFonts
                                )
                            }
                        }
                    }
                }
            }
        }
        item { SectionHeader(s.techInfo) }
        item {
            GroupCard {
                IosRow(label = s.installSourceRow, value = source)
                IosRow(label = s.lastUpdateRow, value = formatDate(app.lastUpdate, s.english), showDivider = true)
                IosRow(label = s.targetSdkRow, value = app.targetSdk.toString(), showDivider = true)
                IosRow(label = s.firstInstallRow, value = formatDate(app.firstInstall, s.english), showDivider = true)
                IosRow(
                    label = s.versionRow,
                    value = "${app.versionName ?: "—"} (${app.versionCode})",
                    showDivider = true
                )
                app.signatureSha256?.let {
                    IosRow(label = s.signatureRow, value = it.take(23) + "…", showDivider = true)
                }
            }
        }
        item {
            Box(modifier = Modifier.padding(top = 16.dp)) {
                CtaButton(text = s.openSettings) { openAppSettings(context, app.packageName) }
            }
        }
        item {
            Text(
                text = s.uninstallHint,
                fontSize = 13.sp,
                color = palette.mute,
                fontFamily = NazlaFonts,
                modifier = Modifier.padding(top = 10.dp)
            )
        }
    }
}

private fun openAppSettings(context: Context, packageName: String) {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.parse("package:$packageName")
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}
