package com.sixeven.liftlog.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * LiftLog "Gym Floor" palette.
 *
 * A dark charcoal base keeps the white exercise illustrations crisp, an
 * electric lime primary marks the main action on every screen, and a warm
 * ember accent highlights streaks, records and rank moments.
 */
object LiftColors {
    val Background = Color(0xFF0E1014)
    val Surface = Color(0xFF161920)
    val SurfaceHigh = Color(0xFF1E222B)
    val SurfaceHighest = Color(0xFF272C37)
    val Outline = Color(0xFF3A404D)
    val OutlineSoft = Color(0xFF2A2F3A)

    val Lime = Color(0xFFC6F432)
    val LimeDeep = Color(0xFF8DB81A)
    val OnLime = Color(0xFF141A00)
    val Ember = Color(0xFFFF7A45)
    val OnEmber = Color(0xFF2A0E00)
    val Aqua = Color(0xFF4FD1C5)

    val TextPrimary = Color(0xFFF2F4F7)
    val TextSecondary = Color(0xFFA3AAB8)
    val TextMuted = Color(0xFF6E7685)
    val Error = Color(0xFFFF6B6B)

    /** Accent colors for body-part cards and charts. */
    val Chest = Color(0xFFFF7A45)
    val Back = Color(0xFF4FD1C5)
    val Shoulders = Color(0xFFFFC145)
    val Arms = Color(0xFFC6F432)
    val Legs = Color(0xFF6C8CFF)
    val Glutes = Color(0xFFFF5D8F)
    val Core = Color(0xFFB57BFF)
    val Cardio = Color(0xFF3DDC97)
}

private val LiftColorScheme = darkColorScheme(
    primary = LiftColors.Lime,
    onPrimary = LiftColors.OnLime,
    primaryContainer = Color(0xFF2B3510),
    onPrimaryContainer = LiftColors.Lime,
    inversePrimary = LiftColors.LimeDeep,
    secondary = LiftColors.Ember,
    onSecondary = LiftColors.OnEmber,
    secondaryContainer = Color(0xFF3A1F14),
    onSecondaryContainer = Color(0xFFFFB899),
    tertiary = LiftColors.Aqua,
    onTertiary = Color(0xFF00201D),
    tertiaryContainer = Color(0xFF103531),
    onTertiaryContainer = Color(0xFF9EF2E9),
    background = LiftColors.Background,
    onBackground = LiftColors.TextPrimary,
    surface = LiftColors.Surface,
    onSurface = LiftColors.TextPrimary,
    surfaceVariant = LiftColors.SurfaceHigh,
    onSurfaceVariant = LiftColors.TextSecondary,
    surfaceTint = Color.Transparent,
    surfaceDim = LiftColors.Background,
    surfaceBright = LiftColors.SurfaceHighest,
    surfaceContainerLowest = LiftColors.Background,
    surfaceContainerLow = Color(0xFF12151A),
    surfaceContainer = LiftColors.Surface,
    surfaceContainerHigh = LiftColors.SurfaceHigh,
    surfaceContainerHighest = LiftColors.SurfaceHighest,
    outline = LiftColors.Outline,
    outlineVariant = LiftColors.OutlineSoft,
    error = LiftColors.Error,
    onError = Color(0xFF2D0000),
    errorContainer = Color(0xFF4A1515),
    onErrorContainer = Color(0xFFFFDAD6),
    inverseSurface = LiftColors.TextPrimary,
    inverseOnSurface = LiftColors.Background,
    scrim = Color.Black
)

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
fun LiftLogTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LiftColorScheme,
        typography = LiftTypography,
        shapes = LiftShapes,
        content = content
    )
}
