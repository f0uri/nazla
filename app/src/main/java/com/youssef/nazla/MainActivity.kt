package com.youssef.nazla

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import com.youssef.nazla.data.Settings
import com.youssef.nazla.ui.NazlaApp
import com.youssef.nazla.ui.Feedback
import com.youssef.nazla.ui.NazlaViewModel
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
        setContent {
            val theme by vm.settings.theme.collectAsState()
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
            val permission = rememberLauncherForActivityResult(
                androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
            ) {}
            LaunchedEffect(Unit) {
                if (android.os.Build.VERSION.SDK_INT >= 33 &&
                    checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) !=
                    android.content.pm.PackageManager.PERMISSION_GRANTED
                ) {
                    permission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                }
            }
            NazlaApp(
                vm = vm,
                onRecreate = { recreate() },
                initialTab = if (intent?.getBooleanExtra("open_update", false) == true) {
                    com.youssef.nazla.ui.components.NazlaTab.SETTINGS
                } else {
                    com.youssef.nazla.ui.components.NazlaTab.HOME
                }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleShare(intent)
    }

    /**
     * Share from any app: text/plain carrying a link.
     *
     * This used to look for an Instagram reel code and give up on anything else, so sharing a
     * pin.it or a TikTok link to Nazla did nothing at all. The first address in the text is taken
     * as it came, and the resolver's own rule decides whether it can be fetched.
     */
    private fun handleShare(intent: Intent?) {
        if (intent?.action != Intent.ACTION_SEND) return
        val text = intent.getStringExtra(Intent.EXTRA_TEXT)
            ?: intent.getStringExtra(Intent.EXTRA_HTML_TEXT)
            ?: return
        val link = com.youssef.nazla.data.MediaResolver().firstLink(text) ?: return
        // The words around the link go with it: a Pinterest share carries the pin's title,
        // and that title is how the pin is found while logged out.
        vm.setLink(link, text)
        vm.analyze()
    }
}
