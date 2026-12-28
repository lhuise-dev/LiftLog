package com.sixeven.liftlog.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Day, night, or follow the phone's setting. */
enum class ThemeMode(val title: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark");

    companion object {
        fun fromName(name: String?) = entries.firstOrNull { it.name == name } ?: SYSTEM
    }
}

/**
 * LiftLog "Gym Floor" palette, in a dark and a light version.
 *
 * Dark: charcoal base, electric lime primary and a warm ember accent.
 * Light: soft grey base with deeper versions of the same accents so text in
 * those colors stays readable on white.
 */
@Immutable
class LiftPalette(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceLow: Color,
    val surfaceHigh: Color,
    val surfaceHighest: Color,
    val outline: Color,
    val outlineSoft: Color,
    val lime: Color,
    val limeDeep: Color,
    val onLime: Color,
    val ember: Color,
    val onEmber: Color,
    val aqua: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val error: Color,
    val shoulders: Color,
    val legs: Color,
    val glutes: Color,
    val core: Color,
    val cardio: Color,
    /** Icons drawn on an accent-colored tile. */
    val onAccent: Color
)

val DarkPalette = LiftPalette(
    isDark = true,
    background = Color(0xFF0E1014),
    surface = Color(0xFF161920),
    surfaceLow = Color(0xFF12151A),
    surfaceHigh = Color(0xFF1E222B),
    surfaceHighest = Color(0xFF272C37),
    outline = Color(0xFF3A404D),
    outlineSoft = Color(0xFF2A2F3A),
    lime = Color(0xFFC6F432),
    limeDeep = Color(0xFF8DB81A),
    onLime = Color(0xFF141A00),
    ember = Color(0xFFFF7A45),
    onEmber = Color(0xFF2A0E00),
    aqua = Color(0xFF4FD1C5),
    textPrimary = Color(0xFFF2F4F7),
    textSecondary = Color(0xFFA3AAB8),
    textMuted = Color(0xFF6E7685),
    error = Color(0xFFFF6B6B),
    shoulders = Color(0xFFFFC145),
    legs = Color(0xFF6C8CFF),
    glutes = Color(0xFFFF5D8F),
    core = Color(0xFFB57BFF),
    cardio = Color(0xFF3DDC97),
    onAccent = Color(0xFF111111)
)

val LightPalette = LiftPalette(
    isDark = false,
    background = Color(0xFFF3F4F6),
    surface = Color(0xFFFFFFFF),
    surfaceLow = Color(0xFFFFFFFF),
    surfaceHigh = Color(0xFFECEEF2),
    surfaceHighest = Color(0xFFE1E4EA),
    outline = Color(0xFFC3C8D1),
    outlineSoft = Color(0xFFE2E5EA),
    lime = Color(0xFF5B7D00),
    limeDeep = Color(0xFF7BA300),
    onLime = Color(0xFFFFFFFF),
    ember = Color(0xFFD9480F),
    onEmber = Color(0xFFFFFFFF),
    aqua = Color(0xFF00796B),
    textPrimary = Color(0xFF14171C),
    textSecondary = Color(0xFF555C6A),
    textMuted = Color(0xFF8A919E),
    error = Color(0xFFC62828),
    shoulders = Color(0xFF9A6700),
    legs = Color(0xFF3D5AFE),
    glutes = Color(0xFFD6336C),
    core = Color(0xFF7E3FD6),
    cardio = Color(0xFF0B7F52),
    onAccent = Color(0xFFFFFFFF)
)

val LocalLiftPalette = staticCompositionLocalOf { DarkPalette }

/** The current palette's colors; read inside composables. */
object LiftColors {
    private val p: LiftPalette @Composable @ReadOnlyComposable get() = LocalLiftPalette.current

    val isDark: Boolean @Composable @ReadOnlyComposable get() = p.isDark
    val Background: Color @Composable @ReadOnlyComposable get() = p.background
    val Surface: Color @Composable @ReadOnlyComposable get() = p.surface
    val SurfaceHigh: Color @Composable @ReadOnlyComposable get() = p.surfaceHigh
    val SurfaceHighest: Color @Composable @ReadOnlyComposable get() = p.surfaceHighest
    val Outline: Color @Composable @ReadOnlyComposable get() = p.outline
    val OutlineSoft: Color @Composable @ReadOnlyComposable get() = p.outlineSoft

    val Lime: Color @Composable @ReadOnlyComposable get() = p.lime
    val LimeDeep: Color @Composable @ReadOnlyComposable get() = p.limeDeep
    val OnLime: Color @Composable @ReadOnlyComposable get() = p.onLime
    val Ember: Color @Composable @ReadOnlyComposable get() = p.ember
    val OnEmber: Color @Composable @ReadOnlyComposable get() = p.onEmber
    val Aqua: Color @Composable @ReadOnlyComposable get() = p.aqua

    val TextPrimary: Color @Composable @ReadOnlyComposable get() = p.textPrimary
    val TextSecondary: Color @Composable @ReadOnlyComposable get() = p.textSecondary
    val TextMuted: Color @Composable @ReadOnlyComposable get() = p.textMuted
    val Error: Color @Composable @ReadOnlyComposable get() = p.error

    /** Accent colors for body-part cards and charts. */
    val Chest: Color @Composable @ReadOnlyComposable get() = p.ember
    val Back: Color @Composable @ReadOnlyComposable get() = p.aqua
    val Shoulders: Color @Composable @ReadOnlyComposable get() = p.shoulders
    val Arms: Color @Composable @ReadOnlyComposable get() = p.lime
    val Legs: Color @Composable @ReadOnlyComposable get() = p.legs
    val Glutes: Color @Composable @ReadOnlyComposable get() = p.glutes
    val Core: Color @Composable @ReadOnlyComposable get() = p.core
    val Cardio: Color @Composable @ReadOnlyComposable get() = p.cardio
    val OnAccent: Color @Composable @ReadOnlyComposable get() = p.onAccent
}

private fun colorSchemeFor(p: LiftPalette) = (if (p.isDark) darkColorScheme() else lightColorScheme()).copy(
    primary = p.lime,
    onPrimary = p.onLime,
    primaryContainer = if (p.isDark) Color(0xFF2B3510) else Color(0xFFE3F5A8),
    onPrimaryContainer = if (p.isDark) p.lime else Color(0xFF2A3A00),
    inversePrimary = p.limeDeep,
    secondary = p.ember,
    onSecondary = p.onEmber,
    secondaryContainer = if (p.isDark) Color(0xFF3A1F14) else Color(0xFFFFE1D3),
    onSecondaryContainer = if (p.isDark) Color(0xFFFFB899) else Color(0xFF5A1D00),
    tertiary = p.aqua,
    onTertiary = if (p.isDark) Color(0xFF00201D) else Color.White,
    tertiaryContainer = if (p.isDark) Color(0xFF103531) else Color(0xFFCCF1EC),
    onTertiaryContainer = if (p.isDark) Color(0xFF9EF2E9) else Color(0xFF00382F),
    background = p.background,
    onBackground = p.textPrimary,
    surface = p.surface,
    onSurface = p.textPrimary,
    surfaceVariant = p.surfaceHigh,
    onSurfaceVariant = p.textSecondary,
    surfaceTint = Color.Transparent,
    surfaceDim = p.background,
    surfaceBright = p.surfaceHighest,
    surfaceContainerLowest = p.background,
    surfaceContainerLow = p.surfaceLow,
    surfaceContainer = p.surface,
    surfaceContainerHigh = if (p.isDark) p.surfaceHigh else p.surface,
    surfaceContainerHighest = p.surfaceHighest,
    outline = p.outline,
    outlineVariant = p.outlineSoft,
    error = p.error,
    onError = if (p.isDark) Color(0xFF2D0000) else Color.White,
    errorContainer = if (p.isDark) Color(0xFF4A1515) else Color(0xFFFFDAD6),
    onErrorContainer = if (p.isDark) Color(0xFFFFDAD6) else Color(0xFF410002),
    inverseSurface = p.textPrimary,
    inverseOnSurface = p.background,
    scrim = Color.Black
)

private val DarkScheme = colorSchemeFor(DarkPalette)
private val LightScheme = colorSchemeFor(LightPalette)

private val Display = FontFamily.SansSerif

private val LiftTypography = Typography(
    displaySmall = TextStyle(fontFamily = Display, fontWeight = FontWeight.Black, fontSize = 36.sp, lineHeight = 42.sp, letterSpacing = (-0.5).sp),
    headlineLarge = TextStyle(fontFamily = Display, fontWeight = FontWeight.ExtraBold, fontSize = 30.sp, lineHeight = 36.sp, letterSpacing = (-0.4).sp),
    headlineMedium = TextStyle(fontFamily = Display, fontWeight = FontWeight.ExtraBold, fontSize = 26.sp, lineHeight = 32.sp, letterSpacing = (-0.3).sp),
    headlineSmall = TextStyle(fontFamily = Display, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 28.sp),
    titleLarge = TextStyle(fontFamily = Display, fontWeight = FontWeight.Bold, fontSize = 19.sp, lineHeight = 24.sp),
    titleMedium = TextStyle(fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontFamily = Display, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = Display, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = Display, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontFamily = Display, fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.2.sp),
    labelMedium = TextStyle(fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.3.sp),
    labelSmall = TextStyle(fontFamily = Display, fontWeight = FontWeight.Bold, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.8.sp)
)

private val LiftShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun LiftLogTheme(mode: ThemeMode = ThemeMode.DARK, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    CompositionLocalProvider(LocalLiftPalette provides if (dark) DarkPalette else LightPalette) {
        MaterialTheme(
            colorScheme = if (dark) DarkScheme else LightScheme,
            typography = LiftTypography,
            shapes = LiftShapes,
            content = content
        )
    }
}

/**
 * The exercise artwork is white line art made for a dark background; in the
 * light theme it is inverted to dark lines. Null in the dark theme.
 */
val illustrationFilter: ColorFilter?
    @Composable @ReadOnlyComposable get() = if (LocalLiftPalette.current.isDark) null else InvertFilter

private val InvertFilter = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            -1f, 0f, 0f, 0f, 255f,
            0f, -1f, 0f, 0f, 255f,
            0f, 0f, -1f, 0f, 255f,
            0f, 0f, 0f, 1f, 0f
        )
    )
)
