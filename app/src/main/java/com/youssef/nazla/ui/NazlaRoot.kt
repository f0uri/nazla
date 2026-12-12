package com.youssef.nazla.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoLibrary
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
import com.youssef.nazla.ui.components.MiniPlayer
import com.youssef.nazla.ui.components.NazlaTab
import com.youssef.nazla.ui.screens.HomeScreen
import com.youssef.nazla.ui.screens.PlayerScreen
import com.youssef.nazla.ui.screens.LibraryScreen
import com.youssef.nazla.ui.screens.SettingsScreen
import com.youssef.nazla.ui.theme.LocalNazla
import com.youssef.nazla.update.UpdateState

@Composable
fun NazlaRoot(vm: NazlaViewModel, dark: Boolean, onRecreate: () -> Unit) {
    val english by vm.settings.english.collectAsState()
    val feedbackOn by vm.settings.feedback.collectAsState()
    val s = if (english) EnStrings else ArStrings
    val palette = LocalNazla.current
    val update by vm.update.collectAsState()

    SideEffect { Feedback.enabled = feedbackOn }

    val playing by vm.playing.collectAsState()
    val playerOpen by vm.playerOpen.collectAsState()
    var tab by remember { mutableStateOf(NazlaTab.HOME) }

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
                when (tab) {
                    NazlaTab.HOME -> HomeScreen(
                        vm = vm,
                        dark = dark,
                        onToggleTheme = {
                            vm.settings.setTheme(if (dark) Settings.THEME_LIGHT else Settings.THEME_DARK)
                        },
                        onOpenLibrary = { tab = NazlaTab.LIBRARY }
                    )
                    NazlaTab.LIBRARY -> LibraryScreen(vm = vm)
                    NazlaTab.SETTINGS -> SettingsScreen(vm = vm, dark = dark, onRecreate = onRecreate)
                }
            }
            if (playerOpen) {
                PlayerScreen(vm = vm)
            } else {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 12.dp)
                ) {
                    playing?.let { item ->
                        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                            MiniPlayer(
                                player = vm.player,
                                title = item.title,
                                onOpen = { vm.openPlayer() },
                                onClose = { vm.stopPlayback() }
                            )
                        }
                    }
                    BottomTabBar(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        current = tab,
                        homeIcon = Icons.Filled.Home,
                        appsIcon = Icons.Filled.VideoLibrary,
                        settingsIcon = Icons.Filled.Settings,
                        hasBadge = update is UpdateState.Available,
                        onSelect = { tab = it }
                    )
                }
            }
        }
    }
}
