package com.youssef.nazla.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.youssef.nazla.R

/**
 * Colour tokens from the design spec, section 1.4. Two reds, because #FA2D48
 * carries white text at only 3.79:1 and Apple's floor is 4.5:1: the brand red
 * fills bars, rings, switch tracks and thumbnails, and #E0223B (light) or
 * #FF4D63 (dark) carries text.
 */
object NazlaColors {
    val Accent = Color(0xFFFA2D48)
    val AccentTextLight = Color(0xFFE0223B)
    val AccentTextDark = Color(0xFFFF4D63)
    val Green = Color(0xFF34C759)
    val Red = Color(0xFFFF3B30)
    val Destructive = Color(0xFFFF453A)
    val Blue = Color(0xFF0A84FF)
    val Orange = Color(0xFFFF9500)
    val Amber = Color(0xFFFFB86B)
    val IslandPercent = Color(0xFFD7D7DC)
}

data class Palette(
    val dark: Boolean,
    val bg: Color,
    val card: Color,
    val cardElev: Color,
    val label: Color,
    val label2: Color,
    val label3: Color,
    val sep: Color,
    val fieldBorder: Color,
    val fill: Color,
    val fill2: Color,
    val accent: Color,
    val accentText: Color,
    val onAccent: Color,
    val green: Color,
    val red: Color,
    val destructive: Color,
    val switchOff: Color,
    val glass: Color,
    val glassStrong: Color,
    val scrim: Color,
    val purple: Color,
    val pink: Color
)

val LightPalette = Palette(
    dark = false,
    bg = Color(0xFFF2F2F7),
    card = Color(0xFFFFFFFF),
    cardElev = Color(0xFFFFFFFF),
    label = Color(0xFF000000),
    label2 = Color(0xFF6C6C70),
    label3 = Color(0xFF8E8E93),
    sep = Color(0xFFC7C7CC),
    fieldBorder = Color(0xFFE2E2E7),
    fill = Color(0x1F767680),
    fill2 = Color(0xFFE9E9EB),
    accent = NazlaColors.Accent,
    accentText = NazlaColors.AccentTextLight,
    onAccent = Color(0xFFFFFFFF),
    green = NazlaColors.Green,
    red = NazlaColors.Red,
    destructive = NazlaColors.Destructive,
    switchOff = Color(0xFFE9E9EB),
    glass = Color(0xBDFFFFFF),
    glassStrong = Color(0xD6FFFFFF),
    scrim = Color(0x57000000),
    purple = Color(0xFF1C1C1E),
    pink = NazlaColors.Accent
)

val DarkPalette = Palette(
    dark = true,
    bg = Color(0xFF000000),
    card = Color(0xFF1C1C1E),
    cardElev = Color(0xFF2C2C2E),
    label = Color(0xFFFFFFFF),
    label2 = Color(0xFFAEAEB2),
    label3 = Color(0xFF8E8E93),
    sep = Color(0xFF38383A),
    fieldBorder = Color(0xFF3A3A3C),
    fill = Color(0x3D767680),
    fill2 = Color(0xFF39393D),
    accent = NazlaColors.Accent,
    accentText = NazlaColors.AccentTextDark,
    onAccent = Color(0xFFFFFFFF),
    green = NazlaColors.Green,
    red = NazlaColors.Red,
    destructive = NazlaColors.Destructive,
    switchOff = Color(0xFF39393D),
    glass = Color(0xA81C1C1E),
    glassStrong = Color(0xA81C1C1E),
    scrim = Color(0x57000000),
    purple = Color(0xFF2C2C2E),
    pink = NazlaColors.Accent
)

val LocalNazla = staticCompositionLocalOf { LightPalette }

val NazlaFonts = FontFamily(
    Font(R.font.ibm_plex_sans_arabic_regular, FontWeight.Normal),
    Font(R.font.ibm_plex_sans_arabic_medium, FontWeight.Medium),
    Font(R.font.ibm_plex_sans_arabic_semibold, FontWeight.SemiBold)
)

/** Apple's iOS text styles at the Large (default) step, tracking 0 for the Arabic face. */
object NazlaType {
    private fun text(size: Int, weight: FontWeight, leading: Int) = TextStyle(
        fontFamily = NazlaFonts,
        fontSize = size.sp,
        fontWeight = weight,
        lineHeight = leading.sp
    )

    val largeTitle = text(34, FontWeight.Normal, 41)
    val title1 = text(28, FontWeight.Normal, 34)
    val title2 = text(22, FontWeight.Normal, 28)
    val title3 = text(20, FontWeight.SemiBold, 25)
    val headline = text(17, FontWeight.SemiBold, 22)
    val body = text(17, FontWeight.Normal, 22)
    val callout = text(16, FontWeight.Normal, 21)
    val subheadline = text(15, FontWeight.Normal, 20)
    val footnote = text(13, FontWeight.Normal, 18)
    val caption1 = text(12, FontWeight.SemiBold, 16)
    val caption2 = text(11, FontWeight.Normal, 13)
}

private fun style(size: Int, weight: FontWeight = FontWeight.Normal, leading: Int = size) = TextStyle(
    fontFamily = NazlaFonts,
    fontSize = size.sp,
    fontWeight = weight,
    lineHeight = leading.sp
)

private val NazlaTypography = Typography(
    displayLarge = NazlaType.largeTitle,
    displayMedium = NazlaType.title1,
    headlineLarge = NazlaType.title2,
    headlineMedium = NazlaType.title3,
    titleLarge = NazlaType.headline,
    titleMedium = NazlaType.body,
    titleSmall = NazlaType.subheadline,
    bodyLarge = NazlaType.body,
    bodyMedium = NazlaType.callout,
    bodySmall = NazlaType.subheadline,
    labelLarge = style(15, FontWeight.Medium, 20),
    labelMedium = NazlaType.footnote,
    labelSmall = NazlaType.caption2
)

@Composable
fun NazlaTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    val palette = if (darkTheme) DarkPalette else LightPalette
    val colors = if (darkTheme) {
        darkColorScheme(
            primary = NazlaColors.Accent,
            background = palette.bg,
            surface = palette.card,
            onBackground = palette.label,
            onSurface = palette.label
        )
    } else {
        lightColorScheme(
            primary = NazlaColors.Accent,
            background = palette.bg,
            surface = palette.card,
            onBackground = palette.label,
            onSurface = palette.label
        )
    }
    CompositionLocalProvider(LocalNazla provides palette) {
        MaterialTheme(colorScheme = colors, typography = NazlaTypography, content = content)
    }
}
