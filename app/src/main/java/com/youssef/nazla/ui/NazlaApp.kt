package com.youssef.nazla.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.youssef.nazla.data.Settings
import com.youssef.nazla.ui.components.NazlaTab
import com.youssef.nazla.ui.theme.NazlaTheme

/**
 * The whole app tree, including the one place that turns the saved appearance
 * setting into a theme. The activity and the screenshot harness both render this,
 * so a render proves what the app actually does.
 */
@Composable
fun NazlaApp(
    vm: NazlaViewModel,
    onRecreate: () -> Unit,
    initialTab: NazlaTab = NazlaTab.HOME
) {
    val theme by vm.settings.theme.collectAsState()
    val textStep by vm.settings.textStep.collectAsState()
    val dark = when (theme) {
        Settings.THEME_LIGHT -> false
        Settings.THEME_DARK -> true
        else -> isSystemInDarkTheme()
    }
    NazlaTheme(darkTheme = dark, textStep = textStep) {
        NazlaRoot(vm = vm, dark = dark, onRecreate = onRecreate, initialTab = initialTab)
    }
}
