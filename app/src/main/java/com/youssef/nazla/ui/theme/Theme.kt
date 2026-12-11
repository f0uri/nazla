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
 * Tokens taken from Naghma v1.0.11 (Theme.kt): system grey background,
 * white/dark cards, red accent #FA2D48, IBM Plex Sans Arabic.
 * Same family, different product.
 */
object NazlaColors {
    val BgLight = Color(0xFFF2F2F7)
    val CardLight = Color(0xFFFFFFFF)
    val InkLight = Color(0xFF000000)
    val MuteLight = Color(0xB83C3C43)
    val SepLight = Color(0x293C3C43)
    val FillLight = Color(0x1F767680)

    val BgDark = Color(0xFF000000)
    val CardDark = Color(0xFF1C1C1E)
    val InkDark = Color(0xFFFFFFFF)
    val MuteDark = Color(0x99EBEBF5)
    val SepDark = Color(0x8C545458)
    val FillDark = Color(0x3D767680)

    val Accent = Color(0xFFFA2D48)
    val Green = Color(0xFF34C759)
    val Amber = Color(0xFFFF9F0A)
    val Red = Color(0xFFFF3B30)
    val Blue = Color(0xFF0A84FF)
    val Banner = Color(0xFF248A3D)
}

data class NazlaPalette(
    val dark: Boolean,
    val bg: Color,
    val card: Color,
    val ink: Color,
    val mute: Color,
    val sep: Color,
    val fill: Color,
    val safeFg: Color,
    val watchFg: Color,
    val highFg: Color,
    val infoFg: Color,
    val safeBg: Color,
    val watchBg: Color,
    val highBg: Color,
    val infoBg: Color,
    val bar: Color,
    val thumb: Color
)

val LightPalette = NazlaPalette(
    dark = false,
    bg = NazlaColors.BgLight,
    card = NazlaColors.CardLight,
    ink = NazlaColors.InkLight,
    mute = NazlaColors.MuteLight,
    sep = NazlaColors.SepLight,
    fill = NazlaColors.FillLight,
    safeFg = Color(0xFF1B7A32),
    watchFg = Color(0xFF8A5200),
    highFg = Color(0xFFC1121F),
    infoFg = Color(0xFF0A63C4),
    safeBg = Color(0x2434C759),
    watchBg = Color(0x2EFF9F0A),
    highBg = Color(0x21FF3B30),
    infoBg = Color(0x1F0A84FF),
    bar = Color(0xB8FFFFFF),
    thumb = Color(0x12000000)
)

val DarkPalette = NazlaPalette(
    dark = true,
    bg = NazlaColors.BgDark,
    card = NazlaColors.CardDark,
    ink = NazlaColors.InkDark,
    mute = NazlaColors.MuteDark,
    sep = NazlaColors.SepDark,
    fill = NazlaColors.FillDark,
    safeFg = NazlaColors.Green,
    watchFg = Color(0xFFFFB340),
    highFg = Color(0xFFFF6961),
    infoFg = Color(0xFF64A8FF),
    safeBg = Color(0x2E34C759),
    watchBg = Color(0x33FF9F0A),
    highBg = Color(0x33FF3B30),
    infoBg = Color(0x330A84FF),
    bar = Color(0xB82C2C2E),
    thumb = Color(0x1AFFFFFF)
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
    lineHeight = (size * 1.35f).sp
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
            onBackground = palette.ink,
            onSurface = palette.ink
        )
    } else {
        lightColorScheme(
            primary = NazlaColors.Accent,
            background = palette.bg,
            surface = palette.card,
            onBackground = palette.ink,
            onSurface = palette.ink
        )
    }
    CompositionLocalProvider(LocalNazla provides palette) {
        MaterialTheme(colorScheme = colors, typography = NazlaTypography, content = content)
    }
}
