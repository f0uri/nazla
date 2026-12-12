package com.youssef.nazla.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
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
    label2 = Color(0x99000000),
    label3 = Color(0x4D000000),
    sep = Color(0x1F000000),
    fieldBorder = Color(0x1F000000),
    fill = Color(0x1F000000),
    fill2 = Color(0x1F000000),
    accent = NazlaColors.Accent,
    accentText = NazlaColors.Accent,
    onAccent = Color(0xFFFFFFFF),
    green = NazlaColors.Green,
    red = NazlaColors.Red,
    destructive = NazlaColors.Destructive,
    switchOff = Color(0x3D767680),
    glass = Color(0x73FFFFFF),
    glassStrong = Color(0x73FFFFFF),
    scrim = Color(0x52000000),
    purple = Color(0xFF1C1C1E),
    pink = NazlaColors.Accent
)

val DarkPalette = Palette(
    dark = true,
    bg = Color(0xFF000000),
    card = Color(0xFF1C1C1E),
    cardElev = Color(0xFF1C1C1E),
    label = Color(0xFFFFFFFF),
    label2 = Color(0x99FFFFFF),
    label3 = Color(0x4DFFFFFF),
    sep = Color(0x1FFFFFFF),
    fieldBorder = Color(0x1FFFFFFF),
    fill = Color(0x1FFFFFFF),
    fill2 = Color(0x1FFFFFFF),
    accent = NazlaColors.Accent,
    accentText = NazlaColors.Accent,
    onAccent = Color(0xFFFFFFFF),
    green = NazlaColors.Green,
    red = NazlaColors.Red,
    destructive = NazlaColors.Destructive,
    switchOff = Color(0x3D767680),
    glass = Color(0x731C1C1E),
    glassStrong = Color(0x731C1C1E),
    scrim = Color(0x57000000),
    purple = Color(0xFF2C2C2E),
    pink = NazlaColors.Accent
)

/** Hue from a title, as نغمة derives it: rolling hash of the characters, mod 360. */
fun hueFor(title: String): Float {
    var h = 0
    for (c in title) h = (h * 31 + c.code) % 360
    return h.toFloat()
}

/** نغمة's two-stop cover gradient: HSL(h, 85%, 60%) to HSL(h + 55, 80%, 42%). */
fun hueGradient(title: String): Brush {
    val h = hueFor(title)
    return Brush.linearGradient(
        listOf(
            Color.hsl(h, 0.85f, 0.60f),
            Color.hsl((h + 55f) % 360f, 0.80f, 0.42f)
        )
    )
}

val LocalNazla = staticCompositionLocalOf { LightPalette }

val NazlaFonts = FontFamily(
    Font(R.font.ibm_plex_sans_arabic_regular, FontWeight.Normal),
    Font(R.font.ibm_plex_sans_arabic_medium, FontWeight.Medium),
    Font(R.font.ibm_plex_sans_arabic_semibold, FontWeight.SemiBold)
)

/**
 * The Dynamic Type ladder from spec 1.2: twelve steps, and every style has its own
 * size at each one. The spec tabulates Large Title, Title 2, Body and Footnote; a
 * style that is not in the table is read off the two rows either side of it, and
 * nothing is ever drawn below 11 sp.
 */
object TypeSteps {
    const val COUNT = 12
    /** The app's baseline is the smallest step of the ladder. */
    const val DEFAULT = 0

    val namesAr = listOf(
        "صغير جدًا", "صغير", "متوسط", "افتراضي", "كبير", "كبير جدًا",
        "الأكبر", "تكبير 1", "تكبير 2", "تكبير 3", "تكبير 4", "تكبير 5"
    )
    val namesEn = listOf(
        "Extra small", "Small", "Medium", "Default", "Large", "Extra large",
        "Largest", "Larger 1", "Larger 2", "Larger 3", "Larger 4", "Larger 5"
    )

    private val largeTitle = listOf(31 to 38, 32 to 39, 33 to 40, 34 to 41, 36 to 43, 38 to 46,
        40 to 48, 44 to 52, 48 to 57, 52 to 61, 56 to 66, 60 to 70)
    private val title2 = listOf(19 to 24, 20 to 25, 21 to 26, 22 to 28, 24 to 30, 26 to 32,
        28 to 34, 34 to 41, 39 to 47, 44 to 52, 50 to 59, 56 to 66)
    private val body = listOf(14 to 19, 15 to 20, 16 to 21, 17 to 22, 19 to 24, 21 to 26,
        23 to 29, 28 to 34, 33 to 40, 40 to 48, 47 to 56, 53 to 62)
    private val footnote = listOf(12 to 16, 12 to 16, 12 to 16, 13 to 18, 15 to 20, 17 to 22,
        19 to 24, 23 to 29, 27 to 33, 33 to 40, 38 to 46, 44 to 52)

    private val rows = listOf(34 to largeTitle, 22 to title2, 17 to body, 13 to footnote)

    fun sizeAt(baseSize: Int, step: Int): Int {
        val s = step.coerceIn(0, COUNT - 1)
        val hi = rows.firstOrNull { it.first >= baseSize } ?: rows.first()
        val lo = rows.lastOrNull { it.first <= baseSize } ?: rows.last()
        if (hi.first == lo.first) return hi.second[s].first
        val t = (baseSize - lo.first).toFloat() / (hi.first - lo.first)
        val size = lo.second[s].first + t * (hi.second[s].first - lo.second[s].first)
        return size.roundToInt().coerceAtLeast(11)
    }

    /** How much bigger body text is than at the default step, for re-flow decisions. */
    fun ratio(step: Int): Float = body[step.coerceIn(0, COUNT - 1)].first / 17f
}

val LocalTextStep = compositionLocalOf { TypeSteps.DEFAULT }

/** Apple's iOS text styles, resolved at the reader's step. */
object NazlaType {
    @Composable
    private fun at(baseSize: Int, baseLeading: Int, weight: FontWeight): TextStyle {
        val step = LocalTextStep.current
        val size = TypeSteps.sizeAt(baseSize, step)
        // نغمة sets no lineHeight on Arabic text; the font's own metrics are used.
        return TextStyle(
            fontFamily = NazlaFonts,
            fontSize = size.sp,
            fontWeight = weight
        )
    }

    val largeTitle: TextStyle
        @Composable get() = at(34, 41, FontWeight.SemiBold)
    val title1: TextStyle
        @Composable get() = at(28, 34, FontWeight.SemiBold)
    val title2: TextStyle
        @Composable get() = at(22, 28, FontWeight.SemiBold)
    val title3: TextStyle
        @Composable get() = at(20, 25, FontWeight.SemiBold)
    val headline: TextStyle
        @Composable get() = at(17, 22, FontWeight.Medium)
    val body: TextStyle
        @Composable get() = at(17, 22, FontWeight.Normal)
    val callout: TextStyle
        @Composable get() = at(15, 20, FontWeight.Medium)
    val subheadline: TextStyle
        @Composable get() = at(15, 20, FontWeight.Medium)
    val footnote: TextStyle
        @Composable get() = at(13, 18, FontWeight.Normal)
    val caption1: TextStyle
        @Composable get() = at(13, 18, FontWeight.Normal)
    val caption2: TextStyle
        @Composable get() = at(11, 13, FontWeight.Medium)
    /** نغمة's CTA label: 18 sp SemiBold. */
    val cta: TextStyle
        @Composable get() = at(18, 23, FontWeight.SemiBold)
    /** نغمة's row sub-label: 14 sp Regular, drawn muted. */
    val rowSub: TextStyle
        @Composable get() = at(14, 19, FontWeight.Normal)
    /** نغمة's empty-state title: 22 sp Regular. */
    val emptyTitle: TextStyle
        @Composable get() = at(22, 28, FontWeight.Normal)
}

private fun style(size: Int, weight: FontWeight = FontWeight.Normal, leading: Int = size) = TextStyle(
    fontFamily = NazlaFonts,
    fontSize = size.sp,
    fontWeight = weight,
    lineHeight = leading.sp
)

private val NazlaTypography = Typography(
    displayLarge = style(34, FontWeight.Normal, 41),
    displayMedium = style(28, FontWeight.Normal, 34),
    headlineLarge = style(22, FontWeight.Normal, 28),
    headlineMedium = style(20, FontWeight.SemiBold, 25),
    titleLarge = style(17, FontWeight.SemiBold, 22),
    titleMedium = style(17, FontWeight.Normal, 22),
    titleSmall = style(15, FontWeight.Normal, 20),
    bodyLarge = style(17, FontWeight.Normal, 22),
    bodyMedium = style(16, FontWeight.Normal, 21),
    bodySmall = style(15, FontWeight.Normal, 20),
    labelLarge = style(15, FontWeight.Medium, 20),
    labelMedium = style(13, FontWeight.Normal, 18),
    labelSmall = style(11, FontWeight.Normal, 13)
)

@Composable
fun NazlaTheme(darkTheme: Boolean, textStep: Int = TypeSteps.DEFAULT, content: @Composable () -> Unit) {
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
    CompositionLocalProvider(LocalNazla provides palette, LocalTextStep provides textStep) {
        MaterialTheme(colorScheme = colors, typography = NazlaTypography, content = content)
    }
}
