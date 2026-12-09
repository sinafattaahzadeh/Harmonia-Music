package ir.sina.harmonia.designsystem.theme

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

val supportsDynamicColor: Boolean
    get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

@Composable
fun HarmoniaTheme(state: ThemeState, content: @Composable () -> Unit) {
    val dark = state.mode.isDark(isSystemInDarkTheme())
    val context = LocalContext.current
    val target = if (state.dynamicColor && supportsDynamicColor) {
        val dynamic = if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        dynamic.harmonize(state, dark)
    } else {
        harmoniaColorScheme(state, dark)
    }
    MaterialTheme(
        colorScheme = target.animated(),
        typography = HarmoniaTypography,
        shapes = HarmoniaShapes,
        content = content
    )
}

@Composable
private fun animate(color: Color): Color {
    val value by animateColorAsState(color, tween(350), label = "theme")
    return value
}

@Composable
private fun ColorScheme.animated(): ColorScheme = copy(
    primary = animate(primary),
    onPrimary = animate(onPrimary),
    primaryContainer = animate(primaryContainer),
    background = animate(background),
    onBackground = animate(onBackground),
    surface = animate(surface),
    onSurface = animate(onSurface),
    surfaceVariant = animate(surfaceVariant),
    onSurfaceVariant = animate(onSurfaceVariant),
    surfaceContainer = animate(surfaceContainer),
    secondaryContainer = animate(secondaryContainer)
)
