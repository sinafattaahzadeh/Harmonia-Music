package ir.sina.harmonia.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

/** Light and dark palettes are authored separately, so each one is tuned on its own. */
private object LightPalette {
    val Background = Color(0xFFF2F3F7)
    val Pure = Color(0xFFFFFFFF)
    val Surface = Color(0xFFFFFFFF)
    val SurfaceLow = Color(0xFFF7F8FB)
    val SurfaceHigh = Color(0xFFE9EBF1)
    val Content = Color(0xFF14161B)
    val Muted = Color(0xFF6A6F7B)
    val Hairline = Color(0xFFD9DCE4)
    val Lavender = Color(0xFF7E6FEA)
}

private object DarkPalette {
    val Background = Color(0xFF0B0C10)
    val Pure = Color(0xFF000000)
    val Surface = Color(0xFF17181E)
    val SurfaceLow = Color(0xFF121318)
    val SurfaceHigh = Color(0xFF23252D)
    val Content = Color(0xFFF4F5F8)
    val Muted = Color(0xFF9EA3B0)
    val Hairline = Color(0xFF2E3039)
    val Lavender = Color(0xFFA79CFF)
}

private val White = Color(0xFFFFFFFF)
private val Black = Color(0xFF000000)

fun ThemeState.resolveAccent(): Color =
    if (accent == AccentColor.Custom) customAccent(customHue) else accent.color

fun contentColorOn(color: Color): Color =
    if (color.luminance() > 0.179f) Black else White

fun harmoniaColorScheme(state: ThemeState, dark: Boolean): ColorScheme {
    val high = state.contrast == ContrastLevel.High
    val accent = state.resolveAccent()
    val primary = when {
        dark -> lerp(accent, White, if (high) 0.45f else 0.18f)
        high -> lerp(accent, Black, 0.3f)
        else -> accent
    }
    val lavender = if (dark) DarkPalette.Lavender else LightPalette.Lavender
    val base = if (dark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = primary,
        onPrimary = contentColorOn(primary),
        secondary = lerp(primary, lavender, 0.5f),
        tertiary = lavender
    ).harmonize(state, dark)
}

fun ColorScheme.harmonize(state: ThemeState, dark: Boolean): ColorScheme {
    val high = state.contrast == ContrastLevel.High
    val background = backgroundFor(state.background, dark, primary)
    val solid = if (dark) DarkPalette.Surface else LightPalette.Surface
    val surface = when (state.surface) {
        SurfaceVariant.Solid -> solid
        SurfaceVariant.Soft -> primary.copy(alpha = if (dark) 0.07f else 0.05f).compositeOver(solid)
        SurfaceVariant.Glass -> solid.copy(alpha = if (dark) 0.78f else 0.74f).compositeOver(background)
    }
    val content = when {
        high -> if (dark) White else Black
        else -> if (dark) DarkPalette.Content else LightPalette.Content
    }
    val muted = if (high) content else if (dark) DarkPalette.Muted else LightPalette.Muted
    val container = primary.copy(alpha = if (dark) 0.26f else 0.13f).compositeOver(surface)
    return copy(
        background = background,
        onBackground = content,
        surface = surface,
        onSurface = content,
        surfaceVariant = if (dark) DarkPalette.SurfaceHigh else LightPalette.SurfaceHigh,
        onSurfaceVariant = muted,
        surfaceContainer = surface,
        surfaceContainerLow = if (dark) DarkPalette.SurfaceLow else LightPalette.SurfaceLow,
        surfaceContainerHigh = if (dark) DarkPalette.SurfaceHigh else LightPalette.SurfaceHigh,
        primaryContainer = container,
        onPrimaryContainer = content,
        secondaryContainer = container,
        onSecondaryContainer = content,
        outline = muted,
        outlineVariant = if (dark) DarkPalette.Hairline else LightPalette.Hairline
    )
}

private fun backgroundFor(variant: BackgroundVariant, dark: Boolean, tint: Color): Color {
    val base = if (dark) DarkPalette.Background else LightPalette.Background
    return when (variant) {
        BackgroundVariant.Mist -> base
        BackgroundVariant.Pure -> if (dark) DarkPalette.Pure else LightPalette.Pure
        BackgroundVariant.Tinted -> tint.copy(alpha = if (dark) 0.06f else 0.06f).compositeOver(base)
    }
}
