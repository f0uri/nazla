package com.youssef.nazla

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.sp
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class ProbeShot {
    @get:Rule val compose = createComposeRule()

    @Test
    fun shot() {
        compose.setContent {
            Box(Modifier.fillMaxSize().background(Color(0xFFF2F2F7))) {
                Text("نزلة 1.2.0", fontSize = 34.sp, color = Color.Black)
            }
        }
        compose.onRoot().captureRoboImage("/tmp/shots/probe.png")
    }
}
