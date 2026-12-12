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
 * The tokens the approved design file uses, one for one:
 * system grey background, white/dark cards, accent #FA2D48, IBM Plex Sans Arabic.
 */
object NazlaColors {
    val Accent = Color(0xFFFA2D48)
    val AccentInkLight = Color(0xFFD91E3A)
    val Green = Color(0xFF34C759)
    val Red = Color(0xFFFF3B30)
    val Blue = Color(0xFF0A84FF)
    val Orange = Color(0xFFFF9500)
    val Amber = Color(0xFFFFB86B)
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
    val fill: Color,
    val fill2: Color,
    val tint: Color,
    val tintInk: Color,
    val tintSoft: Color,
    val onTint: Color,
    val green: Color,
    val red: Color,
    val blue: Color,
    val orange: Color,
    val purple: Color,
    val pink: Color,
    val mat: Color,
    val tabbar: Color,
    val nav: Color
)

val LightPalette = Palette(
    dark = false,
    bg = Color(0xFFF2F2F7),
    card = Color(0xFFFFFFFF),
    cardElev = Color(0xFFFFFFFF),
    label = Color(0xFF000000),
    label2 = Color(0xB83C3C43),
    label3 = Color(0x663C3C43),
    sep = Color(0x293C3C43),
    fill = Color(0x1F767680),
    fill2 = Color(0x29767680),
    tint = NazlaColors.Accent,
    tintInk = NazlaColors.AccentInkLight,
    tintSoft = Color(0x1AFA2D48),
    onTint = Color(0xFFFFFFFF),
    green = NazlaColors.Green,
    red = NazlaColors.Red,
    blue = NazlaColors.Blue,
    orange = NazlaColors.Orange,
    purple = Color(0xFF1C1C1E),
    pink = NazlaColors.Accent,
    mat = Color(0xB8FFFFFF),
    tabbar = Color(0xB8FFFFFF),
    nav = Color(0xD1F2F2F7)
)

val DarkPalette = Palette(
    dark = true,
    bg = Color(0xFF000000),
    card = Color(0xFF1C1C1E),
    cardElev = Color(0xFF2C2C2E),
    label = Color(0xFFFFFFFF),
    label2 = Color(0x99EBEBF5),
    label3 = Color(0x52EBEBF5),
    sep = Color(0x8C545458),
    fill = Color(0x3D767680),
    fill2 = Color(0x52767680),
    tint = NazlaColors.Accent,
    tintInk = NazlaColors.Accent,
    tintSoft = Color(0x29FA2D48),
    onTint = Color(0xFFFFFFFF),
    green = NazlaColors.Green,
    red = NazlaColors.Red,
    blue = NazlaColors.Blue,
    orange = NazlaColors.Orange,
    purple = Color(0xFF2C2C2E),
    pink = NazlaColors.Accent,
    mat = Color(0xB82C2C2E),
    tabbar = Color(0xB82C2C2E),
    nav = Color(0xD1000000)
)

val LocalNazla = staticCompositionLocalOf { LightPalette }

val NazlaFonts = FontFamily(
    Font(R.font.ibm_plex_sans_arabic_regular, FontWeight.Normal),
    Font(R.font.ibm_plex_sans_arabic_medium, FontWeight.Medium),
    Font(R.font.ibm_plex_sans_arabic_semibold, FontWeight.SemiBold)
)

private fun style(size: Int, weight: FontWeight = FontWeight.Normal) = TextStyle(
    fontFamily = NazlaFonts,
    fontSize = size.sp,
    fontWeight = weight,
    lineHeight = (size * 1.3f).sp
)

private val NazlaTypography = Typography(
    displayLarge = style(34, FontWeight.SemiBold),
    displayMedium = style(28, FontWeight.SemiBold),
    headlineLarge = style(22, FontWeight.SemiBold),
    headlineMedium = style(22, FontWeight.SemiBold),
    titleLarge = style(22, FontWeight.SemiBold),
    titleMedium = style(17, FontWeight.Medium),
    titleSmall = style(15, FontWeight.Medium),
    bodyLarge = style(17),
    bodyMedium = style(15),
    bodySmall = style(14),
    labelLarge = style(14, FontWeight.Medium),
    labelMedium = style(13),
    labelSmall = style(11, FontWeight.Medium)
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
