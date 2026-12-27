package app.homecontrol.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * "Glow": the app's own look. Lamp-light amber for things that are on, a twilight
 * indigo night for the dark theme and a warm paper daylight for the light theme.
 * The palette is fixed on purpose (no wallpaper colours), so a lit tile always looks lit.
 */

private val Twilight = darkColorScheme(
    primary = Color(0xFFFFB648),
    onPrimary = Color(0xFF3D2200),
    primaryContainer = Color(0xFF5C3A00),
    onPrimaryContainer = Color(0xFFFFDDB0),
    secondary = Color(0xFFB7A6FF),
    onSecondary = Color(0xFF24165E),
    secondaryContainer = Color(0xFF3B2D7A),
    onSecondaryContainer = Color(0xFFE6DEFF),
    tertiary = Color(0xFF6EE7B7),
    onTertiary = Color(0xFF003828),
    tertiaryContainer = Color(0xFF00513A),
    onTertiaryContainer = Color(0xFFB9F3DF),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    background = Color(0xFF12101C),
    onBackground = Color(0xFFEDE7F6),
    surface = Color(0xFF12101C),
    onSurface = Color(0xFFEDE7F6),
    surfaceVariant = Color(0xFF2E2940),
    onSurfaceVariant = Color(0xFFB9B1CC),
    surfaceContainerLowest = Color(0xFF0D0B15),
    surfaceContainerLow = Color(0xFF1A1726),
    surfaceContainer = Color(0xFF1F1B2E),
    surfaceContainerHigh = Color(0xFF282339),
    surfaceContainerHighest = Color(0xFF322C45),
    outline = Color(0xFF6E6684),
    outlineVariant = Color(0xFF3A344D),
)

private val Daylight = lightColorScheme(
    primary = Color(0xFF9A5B00),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDDB0),
    onPrimaryContainer = Color(0xFF311A00),
    secondary = Color(0xFF5B4BB7),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE6DEFF),
    onSecondaryContainer = Color(0xFF170A52),
    tertiary = Color(0xFF006C4C),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFB9F3DF),
    onTertiaryContainer = Color(0xFF002116),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    background = Color(0xFFFFF9F2),
    onBackground = Color(0xFF221A12),
    surface = Color(0xFFFFF9F2),
    onSurface = Color(0xFF221A12),
    surfaceVariant = Color(0xFFF1E2D3),
    onSurfaceVariant = Color(0xFF6A5D51),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFFF3E6),
    surfaceContainer = Color(0xFFFAEDE0),
    surfaceContainerHigh = Color(0xFFF4E6D8),
    surfaceContainerHighest = Color(0xFFEEDFD0),
    outline = Color(0xFF8C7E71),
    outlineVariant = Color(0xFFDCCFC2),
)

/** Colours for a tile that is switched on. They are the same in both themes: light is light. */
/** base: the unlit part of a dimmed tile. fill to halo: the lit part. content: text and icons on it. */
data class GlowColors(val base: Color, val fill: Color, val halo: Color, val content: Color)

object Glow {
    /** Lamps and light strips: warm amber. */
    val Lamp = GlowColors(
        base = Color(0xFFB8690A),
        fill = Color(0xFFFFC960),
        halo = Color(0xFFFFF4CC),
        content = Color(0xFF3A1F00),
    )

    /** Plugs: a cool mint, so "power" reads differently from "light". */
    val Power = GlowColors(
        base = Color(0xFF34D399),
        fill = Color(0xFF9FF2D0),
        halo = Color(0xFFE6FFF6),
        content = Color(0xFF00382A),
    )
}

private val base = Typography()

private val GlowType = Typography(
    displaySmall = base.displaySmall.copy(fontWeight = FontWeight.Black, letterSpacing = (-1).sp),
    headlineLarge = base.headlineLarge.copy(fontWeight = FontWeight.Black, letterSpacing = (-0.8).sp),
    headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.6).sp),
    headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.4).sp),
    titleLarge = base.titleLarge.copy(fontWeight = FontWeight.Bold),
    titleMedium = base.titleMedium.copy(fontWeight = FontWeight.Bold),
    titleSmall = base.titleSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.4.sp),
    labelLarge = base.labelLarge.copy(fontWeight = FontWeight.Bold),
    labelMedium = base.labelMedium.copy(fontWeight = FontWeight.SemiBold),
)

private val GlowShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

@Composable
fun HomeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) Twilight else Daylight,
        typography = GlowType,
        shapes = GlowShapes,
        content = content,
    )
}
