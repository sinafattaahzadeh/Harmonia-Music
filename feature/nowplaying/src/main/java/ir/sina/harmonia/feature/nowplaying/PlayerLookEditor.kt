package ir.sina.harmonia.feature.nowplaying

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import ir.sina.harmonia.designsystem.component.HarmoniaCard
import ir.sina.harmonia.designsystem.component.pressable
import ir.sina.harmonia.designsystem.theme.ColorPresets
import ir.sina.harmonia.designsystem.theme.PlayerBackdrop
import ir.sina.harmonia.designsystem.theme.PlayerLook
import ir.sina.harmonia.designsystem.theme.SkipOptions

/** Every player personalisation option; used in the player sheet and in the settings page. */
@Composable
fun PlayerLookEditor(look: PlayerLook, onChange: (PlayerLook) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        HarmoniaCard {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Podcast mode", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Second-skip buttons, speed and sleep timer",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(look.podcastMode, { onChange(look.copy(podcastMode = it)) })
            }
            Choice("Skip back", SkipOptions, look.skipBack, { "${it}s" }) { onChange(look.copy(skipBack = it)) }
            Choice("Skip forward", SkipOptions, look.skipForward, { "${it}s" }) {
                onChange(look.copy(skipForward = it))
            }
        }
        HarmoniaCard {
            Choice("Background", PlayerBackdrop.entries, look.backdrop, { it.label }) {
                onChange(look.copy(backdrop = it))
            }
            Text("Color", style = MaterialTheme.typography.titleMedium)
            Swatches(look.backdropColor) { onChange(look.copy(backdropColor = it)) }
            Text("Custom hue", style = MaterialTheme.typography.labelMedium)
            CommitSlider(0f, 360f, hueOf(look.backdropColor)) {
                onChange(look.copy(backdropColor = pastel(it)))
            }
        }
        HarmoniaCard {
            Text("Light show intensity", style = MaterialTheme.typography.labelMedium)
            CommitSlider(0f, 1f, look.intensity) { onChange(look.copy(intensity = it)) }
            Text("Cover roundness", style = MaterialTheme.typography.labelMedium)
            CommitSlider(8f, 56f, look.coverRadius) { onChange(look.copy(coverRadius = it)) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> Choice(title: String, options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    Text(title, style = MaterialTheme.typography.titleMedium)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { option ->
            FilterChip(
                selected = option == selected,
                onClick = { onSelect(option) },
                label = { Text(label(option)) }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Swatches(selected: Long, onPick: (Long) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ColorPresets.forEach { value ->
            val ring = if (value == selected) MaterialTheme.colorScheme.onSurface else Color.Transparent
            Box(
                Modifier
                    .size(40.dp)
                    .border(2.dp, ring, CircleShape)
                    .pressable { onPick(value) }
                    .background(Color(value), CircleShape)
            )
        }
    }
}

@Composable
private fun CommitSlider(min: Float, max: Float, value: Float, onCommit: (Float) -> Unit) {
    var local by remember(value) { mutableFloatStateOf(value) }
    Slider(
        value = local.coerceIn(min, max),
        onValueChange = { local = it },
        onValueChangeFinished = { onCommit(local) },
        valueRange = min..max
    )
}

private fun pastel(hue: Float): Long = Color.hsv(hue.coerceIn(0f, 360f), 0.45f, 1f).toArgb().toLong() and 0xFFFFFFFFL

private fun hueOf(argb: Long): Float {
    val c = argb.toInt()
    val r = (c shr 16 and 0xFF) / 255f
    val g = (c shr 8 and 0xFF) / 255f
    val b = (c and 0xFF) / 255f
    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)
    val d = max - min
    if (d == 0f) return 0f
    val h = when (max) {
        r -> ((g - b) / d) % 6f
        g -> (b - r) / d + 2f
        else -> (r - g) / d + 4f
    } * 60f
    return if (h < 0) h + 360f else h
}
