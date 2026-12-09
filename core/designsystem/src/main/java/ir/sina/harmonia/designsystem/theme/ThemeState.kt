package ir.sina.harmonia.designsystem.theme

enum class BackgroundVariant(val label: String) {
    Mist("Mist"),
    Pure("Pure"),
    Tinted("Tinted")
}

enum class SurfaceVariant(val label: String) {
    Solid("Solid"),
    Soft("Soft"),
    Glass("Translucent")
}

enum class ContrastLevel(val label: String) {
    Standard("Standard"),
    High("High")
}

data class ThemeState(
    val mode: ThemeMode = ThemeMode.System,
    val accent: AccentColor = AccentColor.HonorBlue,
    val customHue: Float = 220f,
    val dynamicColor: Boolean = false,
    val background: BackgroundVariant = BackgroundVariant.Tinted,
    val surface: SurfaceVariant = SurfaceVariant.Glass,
    val contrast: ContrastLevel = ContrastLevel.Standard
)

sealed interface ThemeAction {
    data class SetMode(val mode: ThemeMode) : ThemeAction
    data class SetAccent(val accent: AccentColor) : ThemeAction
    data class SetCustomHue(val hue: Float) : ThemeAction
    data class SetDynamicColor(val enabled: Boolean) : ThemeAction
    data class SetBackground(val variant: BackgroundVariant) : ThemeAction
    data class SetSurface(val variant: SurfaceVariant) : ThemeAction
    data class SetContrast(val level: ContrastLevel) : ThemeAction
}

fun ThemeState.reduce(action: ThemeAction): ThemeState = when (action) {
    is ThemeAction.SetMode -> copy(mode = action.mode)
    is ThemeAction.SetAccent -> copy(accent = action.accent, dynamicColor = false)
    is ThemeAction.SetCustomHue -> copy(customHue = action.hue, accent = AccentColor.Custom, dynamicColor = false)
    is ThemeAction.SetDynamicColor -> copy(dynamicColor = action.enabled)
    is ThemeAction.SetBackground -> copy(background = action.variant)
    is ThemeAction.SetSurface -> copy(surface = action.variant)
    is ThemeAction.SetContrast -> copy(contrast = action.level)
}
