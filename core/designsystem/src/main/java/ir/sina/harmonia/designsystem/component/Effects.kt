package ir.sina.harmonia.designsystem.component

import android.net.Uri
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import kotlinx.coroutines.delay

fun Modifier.describe(text: String): Modifier = semantics { contentDescription = text }

@Composable
fun brandBrush(): Brush = Brush.linearGradient(
    listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary)
)

@Composable
fun glassColor(): Color = MaterialTheme.colorScheme.surface
    .copy(alpha = 0.72f)
    .compositeOver(MaterialTheme.colorScheme.background)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Modifier.pressable(onLongClick: (() -> Unit)? = null, onClick: () -> Unit): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale = animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "press"
    )
    return graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }.combinedClickable(
        interactionSource = source,
        indication = null,
        onLongClick = onLongClick,
        onClick = onClick
    )
}

@Composable
fun Modifier.entrance(index: Int): Modifier {
    var shown by rememberSaveable { mutableStateOf(false) }
    val progress = remember { Animatable(if (shown) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!shown) {
            delay(index * 60L)
            progress.animateTo(1f, spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessLow))
            shown = true
        }
    }
    return graphicsLayer {
        alpha = progress.value.coerceIn(0f, 1f)
        translationY = (1f - progress.value) * 32.dp.toPx()
    }
}

@Composable
fun Modifier.softSurface(shape: Shape, elevation: Dp = 6.dp): Modifier {
    val shadow = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
    return shadow(elevation, shape, ambientColor = shadow, spotColor = shadow)
        .clip(shape)
        .background(glassColor())
}

@Composable
fun TrackArt(
    artwork: Uri?,
    shape: Shape,
    modifier: Modifier = Modifier,
    placeholder: Glyph = Glyph.Note
) {
    Box(
        modifier = modifier.clip(shape).background(brandBrush()),
        contentAlignment = Alignment.Center
    ) {
        HarmoniaIcon(placeholder, null, tint = MaterialTheme.colorScheme.onPrimary)
        if (artwork != null) {
            AsyncImage(
                model = artwork,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        }
    }
}

@Composable
fun Modifier.popOnChange(key: Any?): Modifier {
    val scale = remember { Animatable(1f) }
    var first by remember { mutableStateOf(true) }
    LaunchedEffect(key) {
        if (first) {
            first = false
        } else {
            scale.snapTo(0.7f)
            scale.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessMedium))
        }
    }
    return graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}
