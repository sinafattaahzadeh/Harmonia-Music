package ir.sina.harmonia.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class Glyph(val data: String, val filled: Boolean = false) {
    Home("M3 10.5L12 3l9 7.5V20a1 1 0 0 1-1 1h-5v-6H9v6H4a1 1 0 0 1-1-1z"),
    HomeFilled("M3 10.5L12 3l9 7.5V20a1 1 0 0 1-1 1h-5v-6H9v6H4a1 1 0 0 1-1-1z", true),
    Note("M9 18V5l11-2v13M9 18a3 3 0 1 1-6 0a3 3 0 1 1 6 0M20 16a3 3 0 1 1-6 0a3 3 0 1 1 6 0"),
    Bars("M4 13h3v7H4zM10.5 4h3v16h-3zM17 9h3v11h-3z"),
    Heart("M12 20C5 15.5 3 12 3 8.8C3 6 5.2 4 7.8 4c1.7 0 3.300 1 4.200 2.500C12.9 5 14.500 4 16.200 4C18.800 4 21 6 21 8.800C21 12 19 15.5 12 20z"),
    HeartFilled("M12 20C5 15.5 3 12 3 8.8C3 6 5.2 4 7.8 4c1.7 0 3.300 1 4.200 2.500C12.9 5 14.500 4 16.200 4C18.800 4 21 6 21 8.800C21 12 19 15.5 12 20z", true),
    Search("M18 11a7 7 0 1 1-14 0a7 7 0 1 1 14 0M16 16l5 5"),
    More("M13.8 5a1.800 1.800 0 1 1-3.600 0a1.800 1.800 0 1 1 3.600 0M13.8 12a1.800 1.800 0 1 1-3.600 0a1.800 1.800 0 1 1 3.600 0M13.8 19a1.800 1.800 0 1 1-3.600 0a1.800 1.800 0 1 1 3.600 0", true),
    Play("M8 5l11 7l-11 7z", true),
    Pause("M7 5h3.500v14H7zM13.500 5H17v14h-3.500z", true),
    Next("M5 6l10 6l-10 6zM16.500 6H19v12h-2.500z", true),
    Previous("M19 6L9 12l10 6zM5 6h2.500v12H5z", true),
    Plus("M12 5v14M5 12h14"),
    Chevron("M9 5l7 7l-7 7"),
    Back("M15 5l-7 7l7 7"),
    Compass("M21 12a9 9 0 1 1-18 0a9 9 0 1 1 18 0M15.500 8.500l-2 5l-5 2l2-5z"),
    Person("M16 8a4 4 0 1 1-8 0a4 4 0 1 1 8 0M4 21c0-4.500 3.500-7 8-7s8 2.500 8 7"),
    Disc("M21 12a9 9 0 1 1-18 0a9 9 0 1 1 18 0M14 12a2 2 0 1 1-4 0a2 2 0 1 1 4 0"),
    Clock("M21 12a9 9 0 1 1-18 0a9 9 0 1 1 18 0M12 7v5h4"),
    Shuffle("M3 7h3c5 0 7 10 12 10h3M3 17h3c5 0 7-10 12-10h3M18 4l3 3l-3 3M18 14l3 3l-3 3"),
    Repeat("M17 3l3 3l-3 3M4 11V9a3 3 0 0 1 3-3h13M7 21l-3-3l3-3M20 13v2a3 3 0 0 1-3 3H4"),
    Refresh("M20 12a8 8 0 1 1-2.500-5.800M20 4v5h-5"),
    Sort("M4 7h16M7 12h10M10 17h4"),
    Down("M5 9l7 7l7-7"),
    ReplayBack("M4 12a8 8 0 1 0 2.5-5.8M4 4v5h5"),
    ReplayForward("M20 12a8 8 0 1 1-2.5-5.8M20 4v5h-5"),
    Speed("M4 18a9 9 0 1 1 16 0M12 15l4-5"),
    Moon("M20 14.5A8 8 0 1 1 9.5 4a6.5 6.5 0 0 0 10.5 10.5z"),
    Mic("M9 5a3 3 0 0 1 6 0v6a3 3 0 0 1-6 0zM5 11a7 7 0 0 0 14 0M12 18v3"),
    Palette("M12 3a9 9 0 1 0 0 18c1.5 0 2-1 1.5-2s0-2 1.5-2h2a3 3 0 0 0 3-3A9 9 0 0 0 12 3z"),
    PlaylistAdd("M4 7h12M4 12h8M4 17h8M17 12v8M13 16h8"),
    Folder("M3 7a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"),
    Check("M5 12l5 5L20 7"),
    Close("M6 6l12 12M18 6L6 18"),
    Camera("M4 8h3l2-3h6l2 3h3v11H4zM16 13a4 4 0 1 1-8 0a4 4 0 1 1 8 0"),
    Trash("M5 7h14M10 7V4h4v3M7 7l1 13h8l1-13"),
    Share("M21 5a3 3 0 1 1-6 0a3 3 0 1 1 6 0M9 12a3 3 0 1 1-6 0a3 3 0 1 1 6 0M21 19a3 3 0 1 1-6 0a3 3 0 1 1 6 0M8.6 13.5l6.8 4M15.4 6.5l-6.8 4"),
    Edit("M4 20h4L19 9l-4-4L4 16zM13 7l4 4"),
    Globe("M21 12a9 9 0 1 1-18 0a9 9 0 1 1 18 0M3 12h18M12 3c3 3 3 15 0 18M12 3c-3 3-3 15 0 18"),
    External("M14 4h6v6M20 4l-9 9M18 14v5a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1V7a1 1 0 0 1 1-1h5"),
    Shield("M12 3l8 3v6c0 5-3.500 8-8 9c-4.500-1-8-4-8-9V6z"),
    Bell("M6 17V11a6 6 0 0 1 12 0v6l1.500 2h-15zM10 21h4"),
    Offline("M3 3l18 18M8.500 8.500A7 7 0 0 0 5 14M16 16a7 7 0 0 0-6-3M12 20h.010"),
    UserPlus("M14 8a4 4 0 1 1-8 0a4 4 0 1 1 8 0M2 20c0-3.5 3-6 6-6s6 2.5 6 6M19 8v6M16 11h6")
}

@Composable
fun HarmoniaIcon(
    glyph: Glyph,
    description: String?,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
    tint: Color = LocalContentColor.current,
    brush: Brush? = null
) {
    val path = remember(glyph) { PathParser().parsePathString(glyph.data).toPath() }
    val semantics = if (description != null) Modifier.describe(description) else Modifier
    Canvas(modifier.size(size).then(semantics)) {
        val paint = brush ?: SolidColor(tint)
        val round = Stroke(1.7f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        scale(this.size.minDimension / 24f, pivot = Offset.Zero) {
            if (glyph.filled) {
                drawPath(path, paint, style = Fill)
                drawPath(path, paint, style = Stroke(2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            } else {
                drawPath(path, paint, style = round)
            }
        }
    }
}
