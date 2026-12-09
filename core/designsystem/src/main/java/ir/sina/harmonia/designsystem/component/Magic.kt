package ir.sina.harmonia.designsystem.component

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/** Pastel, softly drifting gradient used behind every screen (Magic-style). */
@Composable
fun MagicBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.background.luminance() < 0.5f
    val transition = rememberInfiniteTransition(label = "magic")
    val drift = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(28000, easing = LinearEasing), RepeatMode.Reverse),
        label = "drift"
    )
    CompositionLocalProvider(LocalContentColor provides scheme.onBackground) {
    Box(
        modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(scheme.background)
                val strength = if (dark) 0.13f else 0.18f
                val r1 = size.width * 1.0f
                val c1 = Offset(size.width * (0.1f + 0.3f * drift.value), size.height * 0.04f)
                drawRect(
                    Brush.radialGradient(
                        listOf(scheme.primary.copy(alpha = strength), Color.Transparent),
                        center = c1,
                        radius = r1
                    )
                )
                val r2 = size.width * 0.9f
                val c2 = Offset(size.width * (0.95f - 0.3f * drift.value), size.height * 0.62f)
                drawRect(
                    Brush.radialGradient(
                        listOf(scheme.tertiary.copy(alpha = strength * 0.7f), Color.Transparent),
                        center = c2,
                        radius = r2
                    )
                )
            },
        content = content
    )
    }
}

/** Three tiny bars that dance while [active]. */
@Composable
fun EqBars(
    active: Boolean,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary
) {
    val transition = rememberInfiniteTransition(label = "eq")
    val a = transition.animateFloat(
        0.3f, 1f, infiniteRepeatable(tween(420, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "a"
    )
    val b = transition.animateFloat(
        0.5f, 1f, infiniteRepeatable(tween(560, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "b"
    )
    val c = transition.animateFloat(
        0.2f, 0.9f, infiniteRepeatable(tween(350, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "c"
    )
    Canvas(modifier.size(20.dp)) {
        val w = size.width / 5f
        listOf(a, b, c).forEachIndexed { i, h ->
            val fraction = if (active) h.value else 0.25f
            val height = size.height * fraction
            drawRoundRect(
                color = color,
                topLeft = Offset(i * 2f * w, size.height - height),
                size = Size(w, height),
                cornerRadius = CornerRadius(w / 2f)
            )
        }
    }
}

/** Rounded bottom sheet whose [content] receives a `close` that animates the sheet away first. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HarmoniaSheet(onDismiss: () -> Unit, content: @Composable ColumnScope.(close: () -> Unit) -> Unit) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val close: () -> Unit = { scope.launch { state.hide() }.invokeOnCompletion { onDismiss() } }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) { content(close) }
    }
}

fun bass(spectrum: FloatArray): Float {
    val n = minOf(4, spectrum.size)
    if (n == 0) return 0f
    var sum = 0f
    for (i in 0 until n) sum += spectrum[i]
    return sum / n
}
