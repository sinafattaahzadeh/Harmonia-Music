package ir.sina.harmonia.feature.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ColorScheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ir.sina.harmonia.designsystem.component.HarmoniaCard
import ir.sina.harmonia.designsystem.component.LocalFloatingInset
import ir.sina.harmonia.designsystem.component.ScreenTitle
import ir.sina.harmonia.designsystem.component.entrance
import ir.sina.harmonia.designsystem.component.pressable
import ir.sina.harmonia.designsystem.theme.AccentColor
import ir.sina.harmonia.designsystem.theme.BackgroundVariant
import ir.sina.harmonia.designsystem.theme.ContrastLevel
import ir.sina.harmonia.designsystem.theme.SurfaceVariant
import ir.sina.harmonia.designsystem.theme.ThemeAction
import ir.sina.harmonia.designsystem.theme.ThemeMode
import ir.sina.harmonia.designsystem.theme.ThemeState
import ir.sina.harmonia.designsystem.theme.customAccent
import ir.sina.harmonia.designsystem.theme.harmoniaColorScheme
import ir.sina.harmonia.designsystem.theme.supportsDynamicColor

@Composable
fun SettingsScreen(state: ThemeState, onAction: (ThemeAction) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        ScreenTitle("Appearance")
        Group("Theme", Modifier.entrance(0)) { ModePicker(state, onAction) }
        Group("Accent color", Modifier.entrance(1)) { AccentSection(state, onAction) }
        Group("Style", Modifier.entrance(2)) { StyleSection(state, onAction) }
        Spacer(Modifier.size(LocalFloatingInset.current))
    }
}

@Composable
private fun Group(title: String, modifier: Modifier, content: @Composable () -> Unit) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            title.uppercase(),
            modifier = Modifier.padding(start = 6.dp),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        HarmoniaCard { content() }
    }
}

// ---------------------------------------------------------------- theme tiles

@Composable
private fun ModePicker(state: ThemeState, onAction: (ThemeAction) -> Unit) {
    val light = remember(state.accent, state.customHue, state.background, state.surface, state.contrast) {
        harmoniaColorScheme(state, dark = false)
    }
    val dark = remember(state.accent, state.customHue, state.background, state.surface, state.contrast) {
        harmoniaColorScheme(state, dark = true)
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        ThemeTile("Light", light, null, state.mode == ThemeMode.Light, Modifier.weight(1f)) {
            onAction(ThemeAction.SetMode(ThemeMode.Light))
        }
        ThemeTile("Dark", dark, null, state.mode == ThemeMode.Dark, Modifier.weight(1f)) {
            onAction(ThemeAction.SetMode(ThemeMode.Dark))
        }
        ThemeTile("Auto", light, dark, state.mode == ThemeMode.System, Modifier.weight(1f)) {
            onAction(ThemeAction.SetMode(ThemeMode.System))
        }
    }
}

@Composable
private fun ThemeTile(
    label: String,
    left: ColorScheme,
    right: ColorScheme?,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val scale by animateFloatAsState(
        if (selected) 1f else 0.95f,
        spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMedium),
        label = "tileScale"
    )
    val ring by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        tween(260),
        label = "tileRing"
    )
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier
            .pressable(onClick = onClick)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .aspectRatio(0.66f)
                .clip(shape)
                .border(2.dp, ring, shape)
        ) {
            if (right == null) {
                mock(left)
            } else {
                clipRect(right = size.width / 2f) { mock(left) }
                clipRect(left = size.width / 2f) { mock(right) }
            }
        }
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun DrawScope.mock(s: ColorScheme) {
    val w = size.width
    val h = size.height
    drawRect(s.background)
    drawRoundRect(s.onBackground.copy(alpha = 0.85f), Offset(w * 0.12f, h * 0.09f), Size(w * 0.4f, h * 0.035f), CornerRadius(h * 0.02f))
    drawRoundRect(s.onSurfaceVariant.copy(alpha = 0.5f), Offset(w * 0.12f, h * 0.15f), Size(w * 0.26f, h * 0.022f), CornerRadius(h * 0.012f))
    for (i in 0 until 3) {
        val top = h * (0.25f + i * 0.17f)
        drawRoundRect(s.surface, Offset(w * 0.09f, top), Size(w * 0.82f, h * 0.14f), CornerRadius(h * 0.035f))
        drawRoundRect(
            if (i == 0) s.primary else s.surfaceVariant,
            Offset(w * 0.13f, top + h * 0.025f),
            Size(h * 0.09f, h * 0.09f),
            CornerRadius(h * 0.025f)
        )
        drawRoundRect(s.onSurface.copy(alpha = 0.8f), Offset(w * 0.13f + h * 0.11f, top + h * 0.035f), Size(w * 0.26f, h * 0.02f), CornerRadius(h * 0.01f))
        drawRoundRect(s.onSurfaceVariant.copy(alpha = 0.5f), Offset(w * 0.13f + h * 0.11f, top + h * 0.075f), Size(w * 0.17f, h * 0.016f), CornerRadius(h * 0.01f))
    }
    drawRoundRect(s.surface, Offset(w * 0.08f, h * 0.86f), Size(w * 0.84f, h * 0.08f), CornerRadius(h * 0.04f))
    drawCircle(s.primary, h * 0.016f, Offset(w * 0.5f, h * 0.9f))
}

// ---------------------------------------------------------------- accent

@Composable
private fun AccentSection(state: ThemeState, onAction: (ThemeAction) -> Unit) {
    Swatches(state, onAction)
    if (state.accent == AccentColor.Custom) {
        HueSlider(state.customHue) { onAction(ThemeAction.SetCustomHue(it)) }
    }
    if (supportsDynamicColor) {
        ToggleRow("Dynamic colors", "Use your wallpaper colors", state.dynamicColor) {
            onAction(ThemeAction.SetDynamicColor(it))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Swatches(state: ThemeState, onAction: (ThemeAction) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AccentColor.entries.forEach { accent ->
            Swatch(
                color = if (accent == AccentColor.Custom) customAccent(state.customHue) else accent.color,
                label = accent.label,
                selected = !state.dynamicColor && state.accent == accent,
                onClick = { onAction(ThemeAction.SetAccent(accent)) }
            )
        }
    }
}

@Composable
private fun Swatch(color: Color, label: String, selected: Boolean, onClick: () -> Unit) {
    val ring by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
        tween(220),
        label = "swatchRing"
    )
    val inset by animateFloatAsState(
        if (selected) 5f else 0f,
        spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
        label = "swatchInset"
    )
    Box(
        modifier = Modifier
            .size(44.dp)
            .border(2.dp, ring, CircleShape)
            .padding(inset.dp)
            .background(color, CircleShape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) {
        if (label == AccentColor.Custom.label) Text("+", color = Color.White)
    }
}

@Composable
private fun HueSlider(hue: Float, onCommit: (Float) -> Unit) {
    var value by remember(hue) { mutableFloatStateOf(hue) }
    Slider(
        value = value,
        onValueChange = { value = it },
        onValueChangeFinished = { onCommit(value) },
        valueRange = 0f..360f
    )
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

// ---------------------------------------------------------------- style

@Composable
private fun StyleSection(state: ThemeState, onAction: (ThemeAction) -> Unit) {
    Labeled("Background") {
        Segmented(BackgroundVariant.entries, state.background, { it.label }) { onAction(ThemeAction.SetBackground(it)) }
    }
    Labeled("Surface") {
        Segmented(SurfaceVariant.entries, state.surface, { it.label }) { onAction(ThemeAction.SetSurface(it)) }
    }
    Labeled("Contrast") {
        Segmented(ContrastLevel.entries, state.contrast, { it.label }) { onAction(ThemeAction.SetContrast(it)) }
    }
}

@Composable
private fun Labeled(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        content()
    }
}

@Composable
private fun <T> Segmented(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(scheme.surfaceVariant)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        options.forEach { option ->
            val on = option == selected
            val bg by animateColorAsState(if (on) scheme.surface else Color.Transparent, tween(240), label = "segBg")
            val fg by animateColorAsState(if (on) scheme.onSurface else scheme.onSurfaceVariant, tween(240), label = "segFg")
            Box(
                Modifier
                    .weight(1f)
                    .pressable { onSelect(option) }
                    .clip(RoundedCornerShape(11.dp))
                    .background(bg)
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label(option),
                    color = fg,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium
                )
            }
        }
    }
}
