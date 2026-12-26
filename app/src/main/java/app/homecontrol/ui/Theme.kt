package app.homecontrol.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

// Warm "lamp light" amber, used where the phone has no wallpaper colours (Android 11 and older).
private val Light = lightColorScheme(
    primary = Color(0xFF8A5100),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDCBC),
    onPrimaryContainer = Color(0xFF2C1600),
    secondary = Color(0xFF725A42),
    secondaryContainer = Color(0xFFFFDCBC),
    surface = Color(0xFFFFF8F4),
    background = Color(0xFFFFF8F4),
)

private val Dark = darkColorScheme(
    primary = Color(0xFFFFB86C),
    onPrimary = Color(0xFF4A2800),
    primaryContainer = Color(0xFF693C00),
    onPrimaryContainer = Color(0xFFFFDCBC),
    secondary = Color(0xFFE1C1A4),
    secondaryContainer = Color(0xFF594330),
    surface = Color(0xFF1A120B),
    background = Color(0xFF1A120B),
)

/** Uses the phone's wallpaper colours on Android 12+ (Material You), the amber scheme otherwise. */
@Composable
fun HomeTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val context = LocalContext.current
    val scheme = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        dark -> Dark
        else -> Light
    }
    MaterialTheme(colorScheme = scheme, content = content)
}
