package com.youssef.nazla.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.youssef.nazla.BuildConfig
import com.youssef.nazla.data.Settings
import com.youssef.nazla.ui.Feedback
import com.youssef.nazla.ui.LocalStrings
import com.youssef.nazla.ui.NazlaViewModel
import com.youssef.nazla.ui.components.GroupCard
import com.youssef.nazla.ui.components.IosRow
import com.youssef.nazla.ui.components.IosSwitch
import com.youssef.nazla.ui.components.ScreenTitle
import com.youssef.nazla.ui.components.SectionHeader
import com.youssef.nazla.ui.formatDate
import com.youssef.nazla.ui.theme.LocalNazla
import com.youssef.nazla.ui.theme.NazlaColors
import com.youssef.nazla.ui.theme.NazlaFonts
import com.youssef.nazla.update.UpdateState

@Composable
fun SettingsScreen(
    vm: NazlaViewModel,
    dark: Boolean,
    onRecreate: () -> Unit,
    onOpenLimits: () -> Unit
) {
    val palette = LocalNazla.current
    val s = LocalStrings.current
    val theme by vm.settings.theme.collectAsState()
    val hideSystem by vm.settings.hideSystem.collectAsState()
    val autoScan by vm.settings.autoScan.collectAsState()
    val feedbackOn by vm.settings.feedback.collectAsState()
    val lastScan by vm.lastScan.collectAsState()
    val update by vm.update.collectAsState()

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 110.dp)
    ) {
        item { ScreenTitle(text = s.tabSettings) }

        when (val state = update) {
            is UpdateState.Available -> item {
                UpdateBanner(
                    title = "${s.updateFound} ${state.info.versionName}",
                    sub = s.downloadUpdate,
                    action = s.downloadUpdate,
                    onAction = { vm.downloadUpdate(state.info) }
                )
            }
            is UpdateState.Downloading -> item {
                UpdateBanner(
                    title = "${s.downloadingUpdate} ${state.progress}%",
                    sub = "",
                    action = null,
                    onAction = {}
                )
            }
            is UpdateState.Ready -> item {
                UpdateBanner(
                    title = s.updateReady,
                    sub = "${state.info.versionName}",
                    action = s.installNow,
                    onAction = {
                        if (vm.canInstall()) vm.installUpdate(state.file) else vm.openInstallPermission()
                    }
                )
            }
            is UpdateState.Failed -> item {
                Text(
                    text = "${s.checkFailed}: ${state.reason}",
                    fontSize = 13.sp,
                    color = palette.mute,
                    fontFamily = NazlaFonts,
                    modifier = Modifier.padding(top = 10.dp)
                )
            }
            else -> Unit
        }

        item { SectionHeader(s.appearance) }
        item {
            GroupCard {
                IosRow(
                    label = s.darkMode,
                    trailing = {
                        IosSwitch(checked = dark) { checked ->
                            vm.settings.setTheme(
                                if (checked) Settings.THEME_DARK else Settings.THEME_LIGHT
                            )
                        }
                    }
                )
                IosRow(
                    label = s.soundFeedback,
                    sublabel = s.soundFeedbackSub,
                    showDivider = true,
                    trailing = {
                        IosSwitch(checked = feedbackOn) { vm.settings.setFeedback(it) }
                    }
                )
                IosRow(
                    label = s.language,
                    value = if (s.english) s.englishLabel else s.arabic,
                    showDivider = true,
                    onClick = {
                        vm.settings.setEnglish(!s.english)
                        onRecreate()
                    }
                )
            }
        }

        item { SectionHeader(s.scanGroup) }
        item {
            GroupCard {
                IosRow(
                    label = s.autoScan,
                    sublabel = s.autoScanSub,
                    trailing = {
                        IosSwitch(checked = autoScan) { vm.settings.setAutoScan(it) }
                    }
                )
                IosRow(
                    label = s.hideSystem,
                    sublabel = s.hideSystemSub,
                    showDivider = true,
                    trailing = {
                        IosSwitch(checked = hideSystem) {
                            vm.settings.setHideSystem(it)
                            vm.scan()
                        }
                    }
                )
                IosRow(
                    label = s.lastScanRow,
                    value = if (lastScan == 0L) s.neverChecked else formatDate(lastScan, s.english),
                    showDivider = true
                )
            }
        }

        item { SectionHeader(s.updatesGroup) }
        item {
            GroupCard {
                IosRow(
                    label = s.checkUpdate,
                    value = when (update) {
                        is UpdateState.Checking -> s.checking
                        is UpdateState.UpToDate -> s.upToDate
                        is UpdateState.Available, is UpdateState.Downloading, is UpdateState.Ready -> s.updateFound
                        else -> null
                    },
                    onClick = { vm.checkUpdate() }
                )
                IosRow(
                    label = s.versionRow,
                    value = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                    showDivider = true
                )
            }
        }

        item { SectionHeader(s.aboutGroup) }
        item {
            GroupCard {
                IosRow(label = s.cantSeeTitle, showDivider = false, onClick = onOpenLimits)
                IosRow(
                    label = s.privacyNote,
                    sublabel = null,
                    showDivider = true
                )
            }
        }
        item {
            Text(
                text = "github.com/f0uri/nazla",
                fontSize = 13.sp,
                color = palette.mute,
                fontFamily = NazlaFonts,
                modifier = Modifier.padding(top = 12.dp, start = 4.dp)
            )
        }
    }
}

@Composable
private fun UpdateBanner(title: String, sub: String, action: String?, onAction: () -> Unit) {
    val view = LocalView.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(22.dp))
            .background(NazlaColors.Banner)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Filled.Download,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = NazlaFonts
            )
            if (sub.isNotEmpty()) {
                Text(
                    text = sub,
                    color = Color.White.copy(alpha = 0.92f),
                    fontSize = 13.sp,
                    fontFamily = NazlaFonts
                )
            }
        }
        if (action != null) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0x38FFFFFF))
                    .clickable {
                        Feedback.tap(view)
                        onAction()
                    }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = action,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = NazlaFonts
                )
            }
        }
    }
}
