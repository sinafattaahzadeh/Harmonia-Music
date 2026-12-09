package ir.sina.harmonia.designsystem.theme

import androidx.compose.ui.graphics.Color

enum class AccentColor(val label: String, val color: Color) {
    HonorBlue("HONOR Blue", Color(0xFF256FFF)),
    OceanBlue("Ocean Blue", Color(0xFF0089B3)),
    Violet("Violet", Color(0xFF6C63E8)),
    Purple("Purple", Color(0xFF9A4DCC)),
    Mint("Mint Green", Color(0xFF12A37F)),
    Rose("Rose", Color(0xFFE0527A)),
    Custom("Custom", Color.Unspecified)
}

fun customAccent(hue: Float): Color = Color.hsv(hue.coerceIn(0f, 360f), 0.72f, 0.88f)
