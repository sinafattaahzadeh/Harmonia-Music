package ir.sina.harmonia.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Space that floating bars (mini player + navigation) occupy at the bottom. */
val LocalFloatingInset = compositionLocalOf { 0.dp }

/** Tracks scroll direction: [collapsed] flips true when scrolling down, false when scrolling up. */
@Stable
class ScrollAwareState {
    var collapsed by mutableStateOf(false)

    val connection = object : NestedScrollConnection {
        private var travelled = 0f

        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            val dy = available.y
            if (dy != 0f) {
                if (dy * travelled < 0f) travelled = 0f
                travelled += dy
                if (travelled < -48f) collapsed = true else if (travelled > 32f) collapsed = false
            }
            return Offset.Zero
        }
    }
}

@Composable
fun rememberScrollAware(): ScrollAwareState = remember { ScrollAwareState() }

/** Play and pause morph into each other with a spring (rounded corners). */
@Composable
fun PlayPauseIcon(
    playing: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    tint: Color = LocalContentColor.current
) {
    val progress by animateFloatAsState(
        targetValue = if (playing) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
        label = "playPause"
    )
    Canvas(modifier.size(size)) {
        val k = this.size.minDimension / 24f
        val pairs = listOf(
            listOf(Offset(8f, 5f), Offset(13.5f, 8.2f), Offset(13.5f, 15.8f), Offset(8f, 19f)) to
                listOf(Offset(7.5f, 5f), Offset(10.5f, 5f), Offset(10.5f, 19f), Offset(7.5f, 19f)),
            listOf(Offset(13.5f, 8.2f), Offset(19f, 12f), Offset(19f, 12f), Offset(13.5f, 15.8f)) to
                listOf(Offset(13.5f, 5f), Offset(16.5f, 5f), Offset(16.5f, 19f), Offset(13.5f, 19f))
        )
        pairs.forEach { (from, to) ->
            val path = Path()
            from.indices.forEach { i ->
                val q = lerp(from[i], to[i], progress) * k
                if (i == 0) path.moveTo(q.x, q.y) else path.lineTo(q.x, q.y)
            }
            path.close()
            drawPath(path, tint)
            drawPath(path, tint, style = Stroke(width = 2.4f * k, join = StrokeJoin.Round))
        }
    }
}

/** Heart with spring pop and a particle burst when it becomes active. */
@Composable
fun LikeButton(
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 26.dp
) {
    val burst = remember { Animatable(0f) }
    val scale = remember { Animatable(1f) }
    var first by remember { mutableStateOf(true) }
    LaunchedEffect(active) {
        if (first) {
            first = false
            return@LaunchedEffect
        }
        if (active) {
            launch {
                burst.snapTo(0f)
                burst.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
            }
            scale.snapTo(0.5f)
            scale.animateTo(1f, spring(dampingRatio = 0.28f, stiffness = Spring.StiffnessMedium))
        } else {
            scale.snapTo(0.8f)
            scale.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium))
        }
    }
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val heart = Brush.linearGradient(listOf(Color(0xFFFF5C8A), Color(0xFFFF8E53)))
    Box(modifier.size(size * 2).pressable(onClick = onClick), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val p = burst.value
            if (p > 0f && p < 1f) {
                val unit = size.toPx()
                for (i in 0 until 8) {
                    val angle = i * (PI.toFloat() / 4f)
                    val distance = unit * (0.7f + 0.95f * p)
                    drawCircle(
                        color = (if (i % 2 == 0) primary else Color(0xFFFF5C8A)).copy(alpha = 1f - p),
                        radius = unit * 0.1f * (1f - p * 0.6f),
                        center = Offset(center.x + cos(angle) * distance, center.y + sin(angle) * distance)
                    )
                }
                drawCircle(
                    color = tertiary.copy(alpha = 0.5f * (1f - p)),
                    radius = unit * (0.6f + 0.9f * p),
                    style = Stroke(width = 2.dp.toPx() * (1f - p))
                )
            }
        }
        HarmoniaIcon(
            glyph = if (active) Glyph.HeartFilled else Glyph.Heart,
            description = if (active) "Unlike" else "Like",
            modifier = Modifier.graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            },
            size = size,
            brush = if (active) heart else null
        )
    }
}
