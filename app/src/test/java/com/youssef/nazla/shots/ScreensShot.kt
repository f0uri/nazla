package com.youssef.nazla.shots

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import com.youssef.nazla.data.DownloadItem
import com.youssef.nazla.data.Reel
import com.youssef.nazla.data.VideoVariant
import com.youssef.nazla.ui.NazlaApp
import com.youssef.nazla.ui.NazlaViewModel
import com.youssef.nazla.ui.components.NazlaTab
import com.youssef.nazla.ui.theme.NazlaTheme
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class ScreensShot {

    @get:Rule
    val compose = createComposeRule()

    private fun app(): Application = ApplicationProvider.getApplicationContext()

    private fun seedHistory(items: List<DownloadItem>) {
        val array = JSONArray()
        items.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("code", item.code)
                    put("title", item.title)
                    put("author", item.author)
                    put("path", item.path)
                    put("uri", item.uri)
                    put("size", item.sizeBytes)
                    put("savedAt", item.savedAt)
                    put("thumb", item.thumbnail)
                }
            )
        }
        app().getSharedPreferences("nazla_history", Application.MODE_PRIVATE)
            .edit().putString("items", array.toString()).commit()
    }

    private fun shot(
        name: String,
        dark: Boolean = false,
        tab: NazlaTab = NazlaTab.HOME,
        setup: (NazlaViewModel) -> Unit = {}
    ) {
        val vm = NazlaViewModel(app())
        // The theme comes from the saved setting, exactly as it does in the app.
        vm.settings.setTheme(
            if (dark) com.youssef.nazla.data.Settings.THEME_DARK
            else com.youssef.nazla.data.Settings.THEME_LIGHT
        )
        vm.settings.setTextStep(com.youssef.nazla.ui.theme.TypeSteps.DEFAULT)
        setup(vm)
        compose.setContent {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl
            ) {
                NazlaTheme(darkTheme = dark) {
                    Box(Modifier.fillMaxSize()) {
                        NazlaApp(vm = vm, onRecreate = {}, initialTab = tab)
                    }
                }
            }
        }
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/$name.png")
    }

    private fun sample(index: Int) = DownloadItem(
        code = "Dbdvl-LPCI$index",
        title = listOf(
            "ليلة في مراكش، من سطح المقهى",
            "طريقة تحضير القهوة المقطرة في ثلاث دقائق",
            "مشهد قصير من البحر عند الغروب"
        )[index % 3],
        author = "@youssef.m",
        path = "Movies/Nazla/sample.mp4",
        uri = "content://media/external/video/media/1$index",
        sizeBytes = 12_400_000L + index * 1_300_000L,
        savedAt = 1_765_000_000_000L - index * 86_400_000L,
        thumbnail = ""
    )

    private fun reel() = Reel(
        code = "Dbdvl-LPCI2",
        pageUrl = "https://www.instagram.com/reel/Dbdvl-LPCI2/",
        title = "ليلة في مراكش، من سطح المقهى",
        author = "@youssef.m",
        thumbnail = "",
        videos = listOf(VideoVariant(101, "https://example.invalid/v.mp4", 1080))
    )

    /** The switch has to change the theme of a running screen, through the setting. */
    @Test
    fun appearanceSwitch() {
        seedHistory(listOf(sample(0), sample(1)))
        val vm = NazlaViewModel(app())
        val activitySettings = com.youssef.nazla.data.Settings(app())
        activitySettings.setTheme(com.youssef.nazla.data.Settings.THEME_LIGHT)
        compose.setContent {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl
            ) {
                NazlaApp(vm = vm, onRecreate = {}, initialTab = NazlaTab.SETTINGS)
            }
        }
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/14-appearance-light.png")
        compose.runOnIdle {
            activitySettings.setTheme(com.youssef.nazla.data.Settings.THEME_DARK)
        }
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/15-appearance-dark.png")
    }

    @Test
    fun settingsShareTheTheme() {
        val first = com.youssef.nazla.data.Settings(app())
        val second = com.youssef.nazla.data.Settings(app())
        first.setTheme(com.youssef.nazla.data.Settings.THEME_DARK)
        org.junit.Assert.assertEquals(
            com.youssef.nazla.data.Settings.THEME_DARK,
            second.theme.value
        )
    }

    @Test
    fun homeIdle() {
        seedHistory(listOf(sample(0), sample(1)))
        shot("01-home-idle")
    }

    @Test
    fun homeReady() {
        seedHistory(emptyList())
        shot("02-home-ready") { vm ->
            vm.debugState(stage = NazlaViewModel.Stage.Ready(reel(), reel().videos.first()))
        }
    }

    @Test
    fun homeSaving() {
        seedHistory(emptyList())
        shot("03-home-saving") { vm ->
            vm.debugState(stage = NazlaViewModel.Stage.Saving(46, 5_600_000L, 12_155_020L))
        }
    }

    /** The failure card with a recorded reason: the line and the copy control must show. */
    @Test
    fun failureWithATrace() {
        seedHistory(emptyList())
        com.youssef.nazla.data.ResolveTrace.note("download v1.pinimg.com HTTP 403")
        shot("16-failure-trace") { vm ->
            vm.debugState(stage = NazlaViewModel.Stage.Failed("DOWNLOAD"))
        }
    }

    /** And with nothing recorded: the key stands in, so the card is never silent. */
    @Test
    fun failureWithNoTrace() {
        seedHistory(emptyList())
        com.youssef.nazla.data.ResolveTrace.clear()
        shot("17-failure-plain") { vm ->
            vm.debugState(stage = NazlaViewModel.Stage.Failed("DOWNLOAD"))
        }
    }

    /**
     * A pin.it short link passes the gate: the field holds it and the card is resolving it, not
     * showing the INVALID failure the app used to give it.
     */
    @Test
    fun pinItPassesTheGate() {
        seedHistory(emptyList())
        val link = "https://pin.it/2MHHK9W40"
        org.junit.Assert.assertTrue(com.youssef.nazla.data.ReelResolver().supports(link))
        shot("18-pinit-resolving") { vm ->
            vm.setLink(link)
            vm.debugState(stage = NazlaViewModel.Stage.Resolving)
        }
    }

    /**
     * A picture on disk, in the same place and shape the app writes a frame to:
     * filesDir/thumbs/<code>.jpg, referred to as a file:// url.
     */
    private fun frame(code: String, top: Int, bottom: Int): String {
        val w = 320
        val h = 400
        val bitmap = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        paint.shader = android.graphics.LinearGradient(
            0f, 0f, w.toFloat(), h.toFloat(), top, bottom, android.graphics.Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
        paint.shader = null
        paint.color = android.graphics.Color.argb(110, 255, 255, 255)
        canvas.drawCircle(w * 0.72f, h * 0.26f, 44f, paint)
        paint.color = android.graphics.Color.argb(130, 0, 0, 0)
        canvas.drawRect(0f, h * 0.70f, w.toFloat(), h.toFloat(), paint)
        val dir = java.io.File(app().filesDir, "thumbs").apply { mkdirs() }
        val file = java.io.File(dir, "$code.jpg")
        java.io.FileOutputStream(file).use {
            bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 88, it)
        }
        return android.net.Uri.fromFile(file).toString()
    }

    /** The history with a frame on every row: what the app writes after a download now. */
    @Test
    fun libraryWithFrames() {
        val colors = listOf(
            android.graphics.Color.rgb(28, 34, 60) to android.graphics.Color.rgb(150, 96, 92),
            android.graphics.Color.rgb(20, 46, 44) to android.graphics.Color.rgb(96, 132, 96),
            android.graphics.Color.rgb(52, 32, 52) to android.graphics.Color.rgb(170, 130, 96)
        )
        val items = (0..2).map { i ->
            sample(i).copy(thumbnail = frame("frame$i", colors[i].first, colors[i].second))
        }
        seedHistory(items)
        shot("21-library-frames", tab = NazlaTab.LIBRARY)
    }

    @Test
    fun library() {
        seedHistory(listOf(sample(0), sample(1), sample(2)))
        shot("04-library", tab = NazlaTab.LIBRARY)
    }

    @Test
    fun libraryEmpty() {
        seedHistory(emptyList())
        shot("05-library-empty", tab = NazlaTab.LIBRARY)
    }

    @Test
    fun settings() {
        seedHistory(emptyList())
        shot("06-settings", tab = NazlaTab.SETTINGS)
    }

    @Test
    fun homeDark() {
        seedHistory(listOf(sample(0)))
        shot("07-home-dark", dark = true)
    }

    @Test
    fun libraryDark() {
        seedHistory(listOf(sample(0), sample(1)))
        shot("08-library-dark", dark = true, tab = NazlaTab.LIBRARY)
    }

    @Test
    fun settingsDark() {
        seedHistory(emptyList())
        shot("09-settings-dark", dark = true, tab = NazlaTab.SETTINGS)
    }

    @Test
    fun sheet() {
        val item = sample(0)
        seedHistory(listOf(item))
        shot("10-sheet") { vm -> vm.debugState(sheet = item) }
    }

    @Test
    fun languagePicker() {
        seedHistory(emptyList())
        shot("11-language") { vm -> vm.debugState(picker = true) }
    }

    @Test
    fun player() {
        val item = sample(0)
        seedHistory(listOf(item))
        shot("13-player") { vm ->
            vm.debugState(
                playback = NazlaViewModel.Playback(
                    item = item,
                    streaming = false,
                    playing = false,
                    buffering = false,
                    positionMs = 24_000L,
                    durationMs = 96_000L
                ),
                open = true
            )
        }
    }

    @Test
    fun miniPlayer() {
        val item = sample(1)
        seedHistory(listOf(item))
        shot("12-mini", tab = NazlaTab.LIBRARY) { vm ->
            vm.debugState(
                playback = NazlaViewModel.Playback(
                    item = item,
                    streaming = false,
                    playing = true,
                    buffering = false,
                    positionMs = 42_000L,
                    durationMs = 96_000L
                )
            )
        }
    }

    /** The ladder at its top step, on the two screens that carry the most rows. */
    @Test
    fun ladderSettingsLargest() {
        seedHistory(listOf(sample(0), sample(1), sample(2)))
        shot("16-settings-largest", tab = NazlaTab.SETTINGS) { it.settings.setTextStep(11) }
    }

    @Test
    fun ladderLibraryLargest() {
        seedHistory(listOf(sample(0), sample(1), sample(2)))
        shot("17-library-largest", tab = NazlaTab.LIBRARY) { it.settings.setTextStep(11) }
    }

    /** The player caption: handle over metadata, on black. */
    @Test
    fun playerCaption() {
        compose.setContent {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl
            ) {
                NazlaTheme(darkTheme = true) {
                    androidx.compose.foundation.layout.Box(
                        Modifier
                            .fillMaxSize()
                            .background(androidx.compose.ui.graphics.Color.Black)
                    ) {
                        com.youssef.nazla.ui.screens.PlayerCaption(
                            handle = "@youssef.m",
                            meta = "1080p \u00b7 11.8 MB",
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
        }
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/18-player-caption.png")
    }

    /** The fetch reports on the CTA, and the pill stays quiet. */
    @Test
    fun homeFetching() {
        shot("19-home-fetching") { vm ->
            vm.setLink("test://resolving")
            vm.analyze()
        }
    }
}
