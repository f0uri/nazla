package com.youssef.nazla

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.youssef.nazla.data.Settings
import com.youssef.nazla.ui.NazlaRoot
import com.youssef.nazla.ui.NazlaViewModel
import com.youssef.nazla.ui.theme.NazlaTheme
import java.util.Locale

class MainActivity : ComponentActivity() {

    /**
     * Per-app language without AppCompat: the stored tag is applied to the
     * configuration before the activity builds its resources.
     */
    override fun attachBaseContext(newBase: Context) {
        val prefs = newBase.getSharedPreferences("nazla", Context.MODE_PRIVATE)
        val tag = prefs.getString("lang", "ar") ?: "ar"
        val locale = Locale.forLanguageTag(tag)
        val config = Configuration(newBase.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val settings = Settings(this)
        setContent {
            val theme by settings.theme.collectAsState()
            val dark = when (theme) {
                Settings.THEME_LIGHT -> false
                Settings.THEME_DARK -> true
                else -> isSystemInDarkTheme()
            }
            val vm: NazlaViewModel = viewModel()
            SideEffect {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.isAppearanceLightStatusBars = !dark
                controller.isAppearanceLightNavigationBars = !dark
            }
            NazlaTheme(darkTheme = dark) {
                NazlaRoot(
                    vm = vm,
                    dark = dark,
                    onRecreate = { recreate() }
                )
            }
        }
    }
}
