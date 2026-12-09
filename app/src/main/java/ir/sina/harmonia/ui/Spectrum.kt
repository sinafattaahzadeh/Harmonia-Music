package ir.sina.harmonia.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.withFrameMillis
import ir.sina.harmonia.playback.AudioAnalyzer
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sin

/**
 * Smoothed frequency bands (0..1). Uses real audio when the analyzer is available,
 * otherwise a simulated beat so the UI still dances.
 */
@Composable
fun rememberSpectrum(playing: Boolean): State<FloatArray> {
    val context = LocalContext.current.applicationContext
    val owner = LocalLifecycleOwner.current
    val active by AudioAnalyzer.active.collectAsStateWithLifecycle()
    val output = remember { mutableStateOf(FloatArray(AudioAnalyzer.BANDS)) }

    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> AudioAnalyzer.setWanted(context, true)
                Lifecycle.Event.ON_STOP -> AudioAnalyzer.setWanted(context, false)
                else -> Unit
            }
        }
        if (owner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            AudioAnalyzer.setWanted(context, true)
        }
        owner.lifecycle.addObserver(observer)
        onDispose {
            owner.lifecycle.removeObserver(observer)
            AudioAnalyzer.setWanted(context, false)
        }
    }

    LaunchedEffect(playing, active) {
        val smooth = FloatArray(AudioAnalyzer.BANDS)
        while (isActive) {
            var settled = true
            withFrameMillis { time ->
                val source = when {
                    !playing -> null
                    active -> AudioAnalyzer.bands.value
                    else -> simulate(time)
                }
                for (i in smooth.indices) {
                    val target = source?.getOrNull(i) ?: 0f
                    val rate = if (target > smooth[i]) 0.55f else 0.1f
                    smooth[i] += (target - smooth[i]) * rate
                    if (smooth[i] > 0.01f) settled = false
                }
                output.value = smooth.copyOf()
            }
            if (!playing && settled) break
        }
    }
    return output
}

private fun simulate(timeMs: Long): FloatArray {
    val t = timeMs / 1000f
    val beat = abs(sin(t * PI.toFloat() * 2.1f)).pow(6f)
    return FloatArray(AudioAnalyzer.BANDS) { i ->
        val position = i / AudioAnalyzer.BANDS.toFloat()
        val shimmer = 0.25f + 0.45f * abs(sin(t * (2.2f + i * 0.35f) + i))
        ((shimmer * (1f - position * 0.5f)) + beat * (1f - position) * 0.6f).coerceIn(0f, 1f)
    }
}
