package ir.sina.harmonia.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

/**
 * Music splash: a soft gradient disc with a gently moving equalizer, then the wordmark.
 * Calm and low-contrast on purpose. [onFinished] runs after the fade-out.
 */
@Composable
fun MusicSplash(onFinished: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val appear = remember { Animatable(0f) }
    val leave = remember { Animatable(0f) }
    val text = remember { Animatable(0f) }
    val transition = rememberInfiniteTransition(label = "splashEq")
    val phase = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Restart),
        label = "phase"
    )
    LaunchedEffect(Unit) {
        appear.animateTo(1f, spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessLow))
        text.animateTo(1f, tween(420))
        delay(750)
        leave.animateTo(1f, tween(380))
        onFinished()
    }
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = 1f - leave.value }
            .background(scheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(22.dp)) {
            Canvas(
                Modifier
                    .size(112.dp)
                    .graphicsLayer {
                        val s = 0.7f + 0.3f * appear.value
                        scaleX = s * (1f + 0.04f * leave.value)
                        scaleY = s * (1f + 0.04f * leave.value)
                        alpha = appear.value
                    }
            ) {
                drawCircle(
                    brush = Brush.linearGradient(
                        listOf(scheme.primary, scheme.tertiary),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height)
                    )
                )
                val bars = 5
                val barW = size.width * 0.07f
                val gap = size.width * 0.045f
                val total = bars * barW + (bars - 1) * gap
                val startX = (size.width - total) / 2f
                val maxH = size.height * 0.46f
                val minH = size.height * 0.12f
                for (i in 0 until bars) {
                    val wave = 0.5f + 0.5f * sin(2f * PI.toFloat() * (phase.value + i * 0.17f))
                    val h = minH + (maxH - minH) * wave
                    drawRoundRect(
                        color = scheme.onPrimary,
                        topLeft = Offset(startX + i * (barW + gap), (size.height - h) / 2f),
                        size = Size(barW, h),
                        cornerRadius = CornerRadius(barW / 2f)
                    )
                }
            }
            Text(
                "Harmonia",
                modifier = Modifier.graphicsLayer {
                    alpha = text.value
                    translationY = (1f - text.value) * 10.dp.toPx()
                },
                color = scheme.onBackground,
                fontSize = 30.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.5.sp
            )
        }
    }
}
