package com.akhm.study.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.akhm.study.domain.AppThemeMode

@Immutable
data class NeonGlassPalette(
    val isDark: Boolean,
    val bg0: Color,
    val bg1: Color,
    val glass: Color,
    val glassStrong: Color,
    val glassEdge: Color,
    val line: Color,
    val lineBright: Color,
    val ink: Color,
    val mute: Color,
    val accent: Color,
    val accent2: Color,
    val sand: Color,
    val sandTop: Color,
    val ok: Color,
    val warn: Color,
    val bad: Color,
    val orbCyan: Color,
    val orbViolet: Color,
    val orbAmber: Color,
    val gridLine: Color
)

val ChronoDarkPalette = NeonGlassPalette(
    isDark = true,
    bg0 = Color(0xFF050814),
    bg1 = Color(0xFF0A1026),
    glass = Color(0x940E1630),
    glassStrong = Color(0xD1101938),
    glassEdge = Color(0x3878DCFF),
    line = Color(0x2E6EA8FF),
    lineBright = Color(0x8C00F0FF),
    ink = Color(0xFFEDF4FF),
    mute = Color(0xFF8FA3CC),
    accent = Color(0xFF00F0FF),
    accent2 = Color(0xFF8B5CF6),
    sand = Color(0xFFFFB830),
    sandTop = Color(0xFFFFD166),
    ok = Color(0xFF10F5A0),
    warn = Color(0xFFFFB830),
    bad = Color(0xFFFF4D6D),
    orbCyan = Color(0x3800F0FF),
    orbViolet = Color(0x3D8B5CF6),
    orbAmber = Color(0x2EFFB830),
    gridLine = Color(0x1400F0FF)
)

val ChronoLightPalette = NeonGlassPalette(
    isDark = false,
    bg0 = Color(0xFFEEF2FF),
    bg1 = Color(0xFFE0E7FF),
    glass = Color(0xA3FFFFFF),
    glassStrong = Color(0xD9FFFFFF),
    glassEdge = Color(0xEBFFFFFF),
    line = Color(0x2E4452A0),
    lineBright = Color(0x730088CC),
    ink = Color(0xFF0D1229),
    mute = Color(0xFF4A5378),
    accent = Color(0xFF0088CC),
    accent2 = Color(0xFF6246EA),
    sand = Color(0xFFD97706),
    sandTop = Color(0xFFF59E0B),
    ok = Color(0xFF059669),
    warn = Color(0xFFD97706),
    bad = Color(0xFFDC2626),
    orbCyan = Color(0x290088CC),
    orbViolet = Color(0x266246EA),
    orbAmber = Color(0x21D97706),
    gridLine = Color(0x124452A0)
)

val LocalNeonPalette = staticCompositionLocalOf { ChronoDarkPalette }

private val AkhmTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 54.sp,
        letterSpacing = (-1).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        letterSpacing = (-0.4).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 20.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        letterSpacing = 0.8.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.5.sp,
        letterSpacing = 1.0.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 10.5.sp,
        letterSpacing = 1.2.sp
    )
)

@Composable
fun AkhmTheme(
    themeMode: AppThemeMode,
    content: @Composable () -> Unit
) {
    val palette = if (themeMode == AppThemeMode.DARK) ChronoDarkPalette else ChronoLightPalette
    val colorScheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = Color(0xFF04101D),
            secondary = palette.accent2,
            onSecondary = Color.White,
            tertiary = palette.sand,
            background = palette.bg0,
            onBackground = palette.ink,
            surface = palette.bg1,
            onSurface = palette.ink,
            surfaceVariant = palette.glassStrong,
            onSurfaceVariant = palette.mute,
            error = palette.bad,
            onError = Color.White,
            outline = palette.line
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = Color.White,
            secondary = palette.accent2,
            onSecondary = Color.White,
            tertiary = palette.sand,
            background = palette.bg0,
            onBackground = palette.ink,
            surface = palette.bg1,
            onSurface = palette.ink,
            surfaceVariant = palette.glassStrong,
            onSurfaceVariant = palette.mute,
            error = palette.bad,
            onError = Color.White,
            outline = palette.line
        )
    }

    CompositionLocalProvider(LocalNeonPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AkhmTypography,
            content = content
        )
    }
}
