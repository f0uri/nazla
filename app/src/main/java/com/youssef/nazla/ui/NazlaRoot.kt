package com.youssef.nazla.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.youssef.nazla.data.Settings
import com.youssef.nazla.ui.components.BottomTabBar
import com.youssef.nazla.ui.components.FullScreenLoading
import com.youssef.nazla.ui.components.NazlaTab
import com.youssef.nazla.ui.screens.AppsScreen
import com.youssef.nazla.ui.screens.DetailScreen
import com.youssef.nazla.ui.screens.HomeScreen
import com.youssef.nazla.ui.screens.LimitsScreen
import com.youssef.nazla.ui.screens.SettingsScreen
import com.youssef.nazla.ui.theme.LocalNazla
import com.youssef.nazla.update.UpdateState

@Composable
fun NazlaRoot(vm: NazlaViewModel, dark: Boolean, onRecreate: () -> Unit) {
    val english by vm.settings.english.collectAsState()
    val s = if (english) EnStrings else ArStrings
    val palette = LocalNazla.current
    val apps by vm.apps.collectAsState()
    val scanning by vm.scanning.collectAsState()
    val update by vm.update.collectAsState()
    val feedbackOn by vm.settings.feedback.collectAsState()

    SideEffect { Feedback.enabled = feedbackOn }

    var tab by remember { mutableStateOf(NazlaTab.HOME) }
    var detailPackage by remember { mutableStateOf<String?>(null) }
    var showLimits by remember { mutableStateOf(false) }

    CompositionLocalProvider(LocalStrings provides s) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.bg)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars)
            ) {
                val detail = detailPackage?.let { pkg -> apps.firstOrNull { it.packageName == pkg } }
                when {
                    detail != null -> DetailScreen(
                        vm = vm,
                        app = detail,
                        onBack = { detailPackage = null }
                    )
                    showLimits -> LimitsScreen(onBack = { showLimits = false })
                    tab == NazlaTab.HOME -> if (scanning && apps.isEmpty()) {
                        FullScreenLoading(s.scanning)
                    } else {
                        HomeScreen(
                            vm = vm,
                            dark = dark,
                            onToggleTheme = {
                                vm.settings.setTheme(
                                    if (dark) Settings.THEME_LIGHT else Settings.THEME_DARK
                                )
                            },
                            onOpenApp = { detailPackage = it.packageName },
                            onOpenLimits = { showLimits = true }
                        )
                    }
                    tab == NazlaTab.APPS -> AppsScreen(vm = vm) { detailPackage = it.packageName }
                    else -> SettingsScreen(
                        vm = vm,
                        dark = dark,
                        onRecreate = onRecreate,
                        onOpenLimits = { showLimits = true }
                    )
                }
            }
            if (detailPackage == null && !showLimits) {
                BottomTabBar(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 16.dp)
                        .navigationBarsPadding()
                        .padding(bottom = 12.dp),
                    current = tab,
                    homeIcon = Icons.Filled.Home,
                    appsIcon = Icons.Filled.Apps,
                    settingsIcon = Icons.Filled.Settings,
                    hasBadge = update is UpdateState.Available,
                    onSelect = { tab = it }
                )
            }
        }
    }
}
