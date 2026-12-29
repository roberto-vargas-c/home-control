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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import app.homecontrol.R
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
        base = Color(0xFFD08A2A), // still 5.8:1 against the dark text that sits on it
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

/** Plus Jakarta Sans (SIL Open Font License, see docs/PlusJakartaSans-OFL.txt): friendly, round and clear. */
val Jakarta = FontFamily(
    Font(R.font.plus_jakarta_sans_regular, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans_medium, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans_semibold, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans_bold, FontWeight.Bold),
    Font(R.font.plus_jakarta_sans_extrabold, FontWeight.ExtraBold),
)

private val base = Typography()

private fun TextStyle.jakarta(weight: FontWeight, spacing: Float? = null) =
    copy(fontFamily = Jakarta, fontWeight = weight, letterSpacing = spacing?.sp ?: letterSpacing)

private val GlowType = Typography(
    displayLarge = base.displayLarge.jakarta(FontWeight.ExtraBold, -1.5f),
    displayMedium = base.displayMedium.jakarta(FontWeight.ExtraBold, -1.2f),
    displaySmall = base.displaySmall.jakarta(FontWeight.ExtraBold, -1f),
    headlineLarge = base.headlineLarge.jakarta(FontWeight.ExtraBold, -0.8f),
    headlineMedium = base.headlineMedium.jakarta(FontWeight.ExtraBold, -0.6f),
    headlineSmall = base.headlineSmall.jakarta(FontWeight.Bold, -0.3f),
    titleLarge = base.titleLarge.jakarta(FontWeight.Bold, -0.2f),
    titleMedium = base.titleMedium.jakarta(FontWeight.Bold),
    titleSmall = base.titleSmall.jakarta(FontWeight.SemiBold),
    bodyLarge = base.bodyLarge.jakarta(FontWeight.Normal),
    bodyMedium = base.bodyMedium.jakarta(FontWeight.Normal),
    bodySmall = base.bodySmall.jakarta(FontWeight.Medium),
    labelLarge = base.labelLarge.jakarta(FontWeight.Bold),
    labelMedium = base.labelMedium.jakarta(FontWeight.SemiBold),
    labelSmall = base.labelSmall.jakarta(FontWeight.SemiBold),
)

/** Icon sizes, so every picture in the app sits on one of three steps. */
object IconSize {
    val Small = 18.dp
    val Medium = 24.dp
    val Large = 32.dp
}

/** True when the phone asks for less motion (Settings > Accessibility > Remove animations). */
@androidx.compose.runtime.Composable
fun reduceMotion(): Boolean {
    val context = androidx.compose.ui.platform.LocalContext.current
    return androidx.compose.runtime.remember {
        android.provider.Settings.Global.getFloat(
            context.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f,
        ) == 0f
    }
}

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
