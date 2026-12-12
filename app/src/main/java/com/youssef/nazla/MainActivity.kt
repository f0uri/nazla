package com.youssef.nazla

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import com.youssef.nazla.data.Settings
import com.youssef.nazla.ui.NazlaRoot
import com.youssef.nazla.ui.Feedback
import com.youssef.nazla.ui.NazlaViewModel
import com.youssef.nazla.ui.theme.NazlaTheme
import java.util.Locale

class MainActivity : ComponentActivity() {

    private val vm: NazlaViewModel by viewModels()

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
        Feedback.init(this)
        handleShare(intent)
        val settings = Settings(this)
        setContent {
            val theme by settings.theme.collectAsState()
            val dark = when (theme) {
                Settings.THEME_LIGHT -> false
                Settings.THEME_DARK -> true
                else -> isSystemInDarkTheme()
            }
            SideEffect {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.isAppearanceLightStatusBars = !dark
                controller.isAppearanceLightNavigationBars = !dark
            }
            NazlaTheme(darkTheme = dark) {
                NazlaRoot(vm = vm, dark = dark, onRecreate = { recreate() })
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleShare(intent)
    }

    /** Share from Instagram: text/plain carrying the reel link. */
    private fun handleShare(intent: Intent?) {
        if (intent?.action != Intent.ACTION_SEND) return
        val text = intent.getStringExtra(Intent.EXTRA_TEXT)
            ?: intent.getStringExtra(Intent.EXTRA_HTML_TEXT)
            ?: return
        val code = Regex("instagram\\.com/(?:reel|reels|p|tv)/([A-Za-z0-9_-]{5,})")
            .find(text)?.groupValues?.get(1) ?: return
        vm.setLink("https://www.instagram.com/reel/$code/")
        vm.analyze()
    }
}
