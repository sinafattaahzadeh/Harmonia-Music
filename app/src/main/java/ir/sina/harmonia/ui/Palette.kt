package ir.sina.harmonia.ui

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Three vivid colors taken from the artwork; falls back to hue shifts of [fallback]. */
@Composable
fun rememberArtworkPalette(uri: Uri?, fallback: Color): State<List<Color>> {
    val context = LocalContext.current.applicationContext
    return produceState(initialValue = shifted(fallback), uri, fallback) {
        value = withContext(Dispatchers.Default) { extract(context, uri) } ?: shifted(fallback)
    }
}

private fun shifted(base: Color): List<Color> {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(android.graphics.Color.argb(255, (base.red * 255).toInt(), (base.green * 255).toInt(), (base.blue * 255).toInt()), hsv)
    return listOf(0f, 40f, -40f).map { shift ->
        Color.hsv(((hsv[0] + shift) % 360f + 360f) % 360f, hsv[1].coerceIn(0.4f, 0.9f), hsv[2].coerceIn(0.8f, 1f))
    }
}

private fun extract(context: Context, uri: Uri?): List<Color>? {
    if (uri == null) return null
    return try {
        val options = BitmapFactory.Options().apply { inSampleSize = 8 }
        val bitmap = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
            ?: return null
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        val bins = 12
        val weight = FloatArray(bins)
        val hueSum = FloatArray(bins)
        val satSum = FloatArray(bins)
        val valSum = FloatArray(bins)
        val count = IntArray(bins)
        val hsv = FloatArray(3)
        for (pixel in pixels) {
            android.graphics.Color.colorToHSV(pixel, hsv)
            if (hsv[1] < 0.18f || hsv[2] < 0.2f) continue
            val bin = (hsv[0] / 30f).toInt().coerceIn(0, bins - 1)
            val w1 = hsv[1] * hsv[2]
            weight[bin] += w1
            hueSum[bin] += hsv[0] * w1
            satSum[bin] += hsv[1]
            valSum[bin] += hsv[2]
            count[bin]++
        }
        val order = (0 until bins).filter { weight[it] > 0f }.sortedByDescending { weight[it] }
        if (order.isEmpty()) return null
        val colors = order.take(3).map { bin ->
            val hue = hueSum[bin] / weight[bin]
            val sat = (satSum[bin] / count[bin] * 1.15f + 0.1f).coerceIn(0.5f, 0.95f)
            val value = (valSum[bin] / count[bin] * 1.1f).coerceIn(0.75f, 1f)
            Color.hsv(hue, sat, value)
        }.toMutableList()
        val extra = shifted(colors.first())
        var i = 1
        while (colors.size < 3) colors += extra[i++ % extra.size]
        colors
    } catch (_: Exception) {
        null
    }
}
