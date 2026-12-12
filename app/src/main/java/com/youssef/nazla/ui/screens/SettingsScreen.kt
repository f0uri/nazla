package com.youssef.nazla.ui.screens

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.youssef.nazla.BuildConfig
import com.youssef.nazla.ui.LocalStrings
import com.youssef.nazla.ui.NazlaViewModel
import com.youssef.nazla.ui.components.Badge
import com.youssef.nazla.ui.components.CircleIconButton
import com.youssef.nazla.ui.components.GroupCard
import com.youssef.nazla.ui.components.GroupFoot
import com.youssef.nazla.ui.components.GroupLabel
import com.youssef.nazla.ui.components.InfoRow
import com.youssef.nazla.ui.components.NazlaSwitch
import com.youssef.nazla.ui.components.RowDivider
import com.youssef.nazla.ui.components.ScreenTitle
import com.youssef.nazla.ui.theme.LocalNazla
import com.youssef.nazla.ui.theme.NazlaFonts
import com.youssef.nazla.update.UpdateState

@Composable
fun SettingsScreen(vm: NazlaViewModel, dark: Boolean, onToggleTheme: () -> Unit) {
    val s = LocalStrings.current
    val p = LocalNazla.current
    val english by vm.settings.english.collectAsState()
    val sound by vm.settings.sound.collectAsState()
    val haptics by vm.settings.haptics.collectAsState()
    val update by vm.update.collectAsState()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 132.dp)
    ) {
        item {
            ScreenTitle(
                title = s.tabSettings,
                sub = s.navSettingsSub,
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
            GroupLabel(text = s.settingsAppearance)
            GroupCard {
                InfoRow(
                    title = s.settingsDark,
                    icon = Icons.Rounded.DarkMode,
                    trailing = {
                        NazlaSwitch(checked = dark, onChange = { on ->
                            vm.settings.setTheme(
                                if (on) com.youssef.nazla.data.Settings.THEME_DARK
                                else com.youssef.nazla.data.Settings.THEME_LIGHT
                            )
                        })
                    }
                )
            }
            Spacer(Modifier.height(20.dp))
        }

        item {
            GroupLabel(text = s.settingsLanguage)
            GroupCard {
                InfoRow(
                    title = s.settingsLanguageRow,
                    icon = Icons.Rounded.Language,
                    onClick = vm::openLanguagePicker,
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (english) "English" else "العربية",
                                color = p.label2,
                                fontSize = 17.sp,
                                fontFamily = NazlaFonts
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = p.label3,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                )
            }
            GroupFoot(text = s.settingsLanguageFoot)
            Spacer(Modifier.height(20.dp))
        }

        item {
            GroupLabel(text = s.settingsFeedback)
            GroupCard {
                InfoRow(
                    title = s.settingsSound,
                    icon = Icons.Rounded.VolumeUp,
                    trailing = {
                        NazlaSwitch(checked = sound, onChange = vm.settings::setSound)
                    }
                )
                RowDivider(startIndent = 57.dp)
                InfoRow(
                    title = s.settingsHaptics,
                    icon = Icons.Rounded.Vibration,
                    trailing = {
                        NazlaSwitch(checked = haptics, onChange = vm.settings::setHaptics)
                    }
                )
            }
            GroupFoot(text = s.settingsFeedbackFoot)
            Spacer(Modifier.height(20.dp))
        }

        item {
            GroupLabel(text = s.settingsUpdates)
            GroupCard {
                InfoRow(
                    title = s.settingsCheck,
                    sub = updateSub(update),
                    icon = Icons.Rounded.Refresh,
                    onClick = {
                        when (val current = update) {
                            is UpdateState.Available -> vm.downloadUpdate(current.info)
                            is UpdateState.Ready -> vm.installUpdate(current.file)
                            else -> vm.checkUpdate()
                        }
                    },
                    trailing = {
                        when (val current = update) {
                            is UpdateState.Available -> Badge(text = current.info.versionName.ifEmpty { "new" }, live = true)
                            is UpdateState.Ready -> Badge(text = s.settingsInstall, live = true)
                            is UpdateState.Downloading -> Text(
                                text = "${current.progress}%",
                                color = p.label2,
                                fontSize = 15.sp,
                                fontFamily = NazlaFonts
                            )
                            else -> Unit
                        }
                    }
                )
                RowDivider(startIndent = 57.dp)
                InfoRow(
                    title = s.settingsVersion,
                    icon = Icons.Rounded.Info,
                    value = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
                )
            }
            Spacer(Modifier.height(20.dp))
        }

        item {
            GroupLabel(text = s.settingsAbout)
            GroupFoot(text = s.settingsAboutFoot)
        }
    }
}

@Composable
private fun updateSub(state: UpdateState): String {
    val s = LocalStrings.current
    return when (state) {
        is UpdateState.Idle -> s.settingsCheckIdle
        is UpdateState.Checking -> s.settingsChecking
        is UpdateState.UpToDate -> s.settingsUpToDate
        is UpdateState.Available -> s.settingsAvailable.format(state.info.versionName)
        is UpdateState.Downloading -> "${state.progress}%"
        is UpdateState.Ready -> s.settingsUpdateReady.format(state.info.versionName)
        is UpdateState.Failed -> s.settingsFailed
    }
}
