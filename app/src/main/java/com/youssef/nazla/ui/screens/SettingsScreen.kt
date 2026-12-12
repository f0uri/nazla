package com.youssef.nazla.ui.screens

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.youssef.nazla.BuildConfig
import com.youssef.nazla.ui.LocalExtra
import com.youssef.nazla.ui.LocalStrings
import com.youssef.nazla.ui.NazlaViewModel
import com.youssef.nazla.ui.components.GroupCard
import com.youssef.nazla.ui.components.GroupFoot
import com.youssef.nazla.ui.components.GroupLabel
import com.youssef.nazla.ui.components.InfoRow
import com.youssef.nazla.ui.components.NazlaSwitch
import com.youssef.nazla.ui.components.RowDivider
import com.youssef.nazla.ui.theme.LocalNazla
import com.youssef.nazla.ui.theme.NazlaType
import com.youssef.nazla.ui.theme.TypeSteps
import com.youssef.nazla.update.UpdateState

@Composable
fun SettingsScreen(vm: NazlaViewModel, dark: Boolean) {
    val s = LocalStrings.current
    val x = LocalExtra.current
    val p = LocalNazla.current
    val english by vm.settings.english.collectAsState()
    val sound by vm.settings.sound.collectAsState()
    val wifiOnly by vm.settings.wifiOnly.collectAsState()
    val quality by vm.settings.quality.collectAsState()
    val textStep by vm.settings.textStep.collectAsState()
    val update by vm.update.collectAsState()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 120.dp)
    ) {
        item {
            GroupLabel(text = x.settingsDownload)
            GroupCard {
                InfoRow(
                    title = x.settingsQuality,
                    value = when (quality) {
                        "1080" -> x.quality1080
                        "720" -> x.quality720
                        else -> x.qualityBest
                    },
                    chevron = true,
                    onClick = vm::openQualityPicker
                )
                RowDivider(startIndent = 14.dp)
                InfoRow(
                    title = x.settingsWifiOnly,
                    trailing = {
                        NazlaSwitch(checked = wifiOnly, onChange = vm.settings::setWifiOnly, label = x.settingsWifiOnly)
                    }
                )
            }
        }

        item {
            GroupLabel(text = x.settingsInterface)
            GroupCard {
                InfoRow(
                    title = s.settingsDark,
                    trailing = {
                        NazlaSwitch(
                            label = s.settingsDark,
                            checked = dark,
                            onChange = { on ->
                                vm.settings.setTheme(
                                    if (on) com.youssef.nazla.data.Settings.THEME_DARK
                                    else com.youssef.nazla.data.Settings.THEME_LIGHT
                                )
                            }
                        )
                    }
                )
                RowDivider(startIndent = 14.dp)
                InfoRow(
                    title = s.settingsLanguageRow,
                    value = if (english) "English" else "العربية",
                    chevron = true,
                    onClick = vm::openLanguagePicker
                )
                RowDivider(startIndent = 14.dp)
                InfoRow(
                    title = x.settingsTextSize,
                    value = if (s.english) TypeSteps.namesEn[textStep.coerceIn(0, TypeSteps.COUNT - 1)]
                            else TypeSteps.namesAr[textStep.coerceIn(0, TypeSteps.COUNT - 1)],
                    chevron = true,
                    onClick = vm::openTextPicker
                )
                RowDivider(startIndent = 14.dp)
                InfoRow(
                    title = x.settingsFeedbackRow,
                    trailing = {
                        NazlaSwitch(checked = sound, onChange = vm.settings::setFeedback, label = x.settingsFeedbackRow)
                    }
                )
            }
        }

        item {
            GroupLabel(text = s.settingsUpdates)
            GroupCard {
                InfoRow(
                    title = s.settingsCheck,
                    sub = updateSub(update),
                    chevron = true,
                    onClick = {
                        when (val current = update) {
                            is UpdateState.Available -> vm.downloadUpdate(current.info)
                            is UpdateState.Ready -> vm.installUpdate(current.file)
                            else -> vm.checkUpdate()
                        }
                    }
                )
            }
            Spacer(Modifier.height(9.dp))
            Text(
                text = x.versionFoot.format(
                    "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
                ),
                color = p.label2,
                style = NazlaType.footnote,
                modifier = Modifier.padding(horizontal = 18.dp)
            )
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
