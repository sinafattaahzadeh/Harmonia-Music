package ir.sina.harmonia.playback

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.audiofx.Visualizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Real-time spectrum of whatever the player outputs (needs RECORD_AUDIO).
 * [active] is false when unavailable, so the UI can fall back to a simulated rhythm.
 */
object AudioAnalyzer {
    const val BANDS = 24

    @Volatile private var sessionId = 0
    @Volatile private var wanted = false
    private var visualizer: Visualizer? = null

    private val mutableBands = MutableStateFlow(FloatArray(BANDS))
    val bands: StateFlow<FloatArray> = mutableBands.asStateFlow()

    private val mutableActive = MutableStateFlow(false)
    val active: StateFlow<Boolean> = mutableActive.asStateFlow()

    fun onSession(context: Context, id: Int) {
        sessionId = id
        if (wanted) restart(context)
    }

    fun setWanted(context: Context, value: Boolean) {
        wanted = value
        if (value) restart(context) else release()
    }

    fun retry(context: Context) {
        if (wanted && visualizer == null) restart(context)
    }

    @Synchronized
    private fun restart(context: Context) {
        release()
        if (sessionId <= 0) return
        val granted = context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) return
        try {
            val v = Visualizer(sessionId)
            v.enabled = false
            v.captureSize = Visualizer.getCaptureSizeRange()[1].coerceAtMost(512)
            v.setDataCaptureListener(listener, Visualizer.getMaxCaptureRate(), false, true)
            v.enabled = true
            visualizer = v
            mutableActive.value = true
        } catch (_: Exception) {
            release()
        }
    }

    @Synchronized
    private fun release() {
        visualizer?.let {
            try {
                it.enabled = false
                it.release()
            } catch (_: Exception) {
            }
        }
        visualizer = null
        mutableActive.value = false
    }

    private val listener = object : Visualizer.OnDataCaptureListener {
        override fun onWaveFormDataCapture(v: Visualizer?, waveform: ByteArray?, samplingRate: Int) = Unit

        override fun onFftDataCapture(v: Visualizer?, fft: ByteArray?, samplingRate: Int) {
            if (fft == null) return
            val bins = fft.size / 2
            val usable = (bins * 0.45f).toInt()
            val out = FloatArray(BANDS)
            for (b in 0 until BANDS) {
                val start = max(1, (usable * (b.toFloat() / BANDS).pow(2f)).toInt())
                val end = max(start + 1, (usable * ((b + 1).toFloat() / BANDS).pow(2f)).toInt())
                var peak = 0f
                for (i in start until min(end, bins)) {
                    val re = fft[2 * i].toInt()
                    val im = fft[2 * i + 1].toInt()
                    peak = max(peak, sqrt((re * re + im * im).toFloat()))
                }
                out[b] = (peak / 90f).coerceIn(0f, 1f).pow(0.8f)
            }
            mutableBands.value = out
        }
    }
}
