package com.abhi.smartspend.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private data class SpendPalette(
    val canvas: Color, val sheet: Color, val ink: Color, val muted: Color,
    val divider: Color, val track: Color, val blue: Color, val green: Color,
    val red: Color, val orange: Color, val warningSurface: Color
)

private val lightPalette = SpendPalette(
    Color(0xFFF3F1FC), Color(0xFFFFFFFF), Color(0xFF211B38), Color(0xFF625C77),
    Color(0xFFDCD7EB), Color(0xFFE8E3F5), Color(0xFF5942C6), Color(0xFF087958),
    Color(0xFFBA3548), Color(0xFFA85B00), Color(0xFFFFE8E8)
)
private val darkPalette = SpendPalette(
    Color(0xFF141222), Color(0xFF211D34), Color(0xFFF3EFFF), Color(0xFFC1B9D6),
    Color(0xFF403852), Color(0xFF38314D), Color(0xFFBBA9FF), Color(0xFF62DDB0),
    Color(0xFFFF8997), Color(0xFFFFB866), Color(0xFF402430)
)
private val LocalSpendPalette = staticCompositionLocalOf { lightPalette }

val Canvas: Color @Composable @ReadOnlyComposable get() = LocalSpendPalette.current.canvas
val Sheet: Color @Composable @ReadOnlyComposable get() = LocalSpendPalette.current.sheet
val Ink: Color @Composable @ReadOnlyComposable get() = LocalSpendPalette.current.ink
val InkSoft: Color @Composable @ReadOnlyComposable get() = LocalSpendPalette.current.muted
val Hairline: Color @Composable @ReadOnlyComposable get() = LocalSpendPalette.current.divider
val Track: Color @Composable @ReadOnlyComposable get() = LocalSpendPalette.current.track
val Blue: Color @Composable @ReadOnlyComposable get() = LocalSpendPalette.current.blue
val Green: Color @Composable @ReadOnlyComposable get() = LocalSpendPalette.current.green
val Red: Color @Composable @ReadOnlyComposable get() = LocalSpendPalette.current.red
val Orange: Color @Composable @ReadOnlyComposable get() = LocalSpendPalette.current.orange
val WarningSurface: Color @Composable @ReadOnlyComposable get() = LocalSpendPalette.current.warningSurface

private val lightScheme = lightColorScheme(
    primary = lightPalette.blue, onPrimary = Color.White,
    primaryContainer = Color(0xFFE8E1FF), onPrimaryContainer = Color(0xFF302072),
    secondary = lightPalette.green, onSecondary = Color.White,
    secondaryContainer = Color(0xFFD3F4E6), onSecondaryContainer = Color(0xFF064C36),
    tertiary = Color(0xFF9D3D86), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFBE0F3), onTertiaryContainer = Color(0xFF64234F),
    background = lightPalette.canvas, onBackground = lightPalette.ink,
    surface = lightPalette.sheet, onSurface = lightPalette.ink,
    surfaceVariant = lightPalette.track, onSurfaceVariant = lightPalette.muted,
    outline = lightPalette.divider, error = lightPalette.red, onError = Color.White
)
private val darkScheme = darkColorScheme(
    primary = darkPalette.blue, onPrimary = Color(0xFF2C176D),
    primaryContainer = Color(0xFF49338D), onPrimaryContainer = Color(0xFFE8DFFF),
    secondary = darkPalette.green, onSecondary = Color(0xFF003828),
    secondaryContainer = Color(0xFF164C3D), onSecondaryContainer = Color(0xFF92F5CE),
    tertiary = Color(0xFFF2A8DF), onTertiary = Color(0xFF571544),
    tertiaryContainer = Color(0xFF662B59), onTertiaryContainer = Color(0xFFFFD7F0),
    background = darkPalette.canvas, onBackground = darkPalette.ink,
    surface = darkPalette.sheet, onSurface = darkPalette.ink,
    surfaceVariant = darkPalette.track, onSurfaceVariant = darkPalette.muted,
    outline = darkPalette.divider, error = darkPalette.red, onError = Color(0xFF570E22)
)
private val sans = FontFamily.SansSerif
private fun t(size: Int, w: FontWeight, ls: Double = 0.0, line: Int = size + 6) =
    TextStyle(
        fontFamily = sans, fontSize = size.sp, fontWeight = w,
        letterSpacing = ls.sp, lineHeight = line.sp, fontFeatureSettings = "tnum"
    )

val AppTypography = Typography(
    displayLarge = t(34, FontWeight.Bold, 0.4),            // large title
    displayMedium = t(44, FontWeight.Normal, -0.5, 50),    // hero amount
    headlineMedium = t(22, FontWeight.SemiBold, 0.3),
    titleMedium = t(17, FontWeight.SemiBold, -0.4),
    bodyLarge = t(17, FontWeight.Normal, -0.4),
    bodyMedium = t(15, FontWeight.Normal, -0.2),
    labelMedium = t(14, FontWeight.Medium, 0.0, 20)
)


@Composable
fun SmartSpendTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(
        LocalSpendPalette provides
                if (darkTheme) darkPalette else lightPalette
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) darkScheme else lightScheme,
            typography = AppTypography,
            shapes = SmartSpendShapes,
            content = content
        )
    }
}