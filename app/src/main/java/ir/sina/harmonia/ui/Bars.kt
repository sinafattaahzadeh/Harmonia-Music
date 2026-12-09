package ir.sina.harmonia.ui

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ir.sina.harmonia.designsystem.component.Glyph
import ir.sina.harmonia.designsystem.component.HarmoniaIcon
import ir.sina.harmonia.designsystem.component.PlayPauseIcon
import ir.sina.harmonia.designsystem.component.TrackArt
import ir.sina.harmonia.designsystem.component.bass
import ir.sina.harmonia.designsystem.component.brandBrush
import ir.sina.harmonia.designsystem.component.popOnChange
import ir.sina.harmonia.designsystem.component.pressable
import ir.sina.harmonia.designsystem.component.softSurface
import ir.sina.harmonia.playback.PlayerState
import kotlinx.coroutines.launch
import kotlin.math.abs

enum class Tab(val route: String, val label: String, val glyph: Glyph) {
    Home("home", "Home", Glyph.Home),
    Library("library", "Library", Glyph.Note),
    Search("search", "Search", Glyph.Search),
    Online("online", "Online", Glyph.Globe),
    Me("me", "Me", Glyph.Person)
}

/** "For You" is no longer a tab; it is opened from Home. */
const val ExploreRoute = "explore"

/**
 * Floating mini player. [collapse] 0 = full pill, 1 = compact capsule (while scrolling down).
 * [expand] is the open-player progress; the bar hides itself while the full player morphs out of it.
 */
@Composable
fun PlayerBar(
    state: PlayerState,
    collapse: Float,
    expand: () -> Float,
    progress: () -> Float,
    spectrum: () -> FloatArray,
    onBounds: (Rect) -> Unit,
    onOpen: () -> Unit,
    onPrevious: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val offset = remember { Animatable(0f) }
    val collapsed = collapse.coerceIn(0f, 1f)
    val bob = rememberInfiniteTransition(label = "bob").animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(3600, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "bobValue"
    )
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        val fullWidth = maxWidth
        val width = lerp(fullWidth, 156.dp, collapsed).coerceAtLeast(112.dp)
        val shape = RoundedCornerShape(30.dp)
        Box(
            Modifier
                .width(width)
                .onGloballyPositioned { onBounds(it.boundsInRoot()) }
                .graphicsLayer {
                    translationY = if (state.isPlaying) bob.value.dp.toPx() else 0f
                    translationX = offset.value
                    rotationZ = offset.value / 80f
                    alpha =
                        if (expand() > 0.001f) 0f else 1f - (abs(offset.value) / 1200f).coerceIn(
                            0f,
                            0.5f
                        )
                }
                .pointerInput(state.songId) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            scope.launch {
                                val dx = offset.value
                                if (dx > 140f) onPrevious() else if (dx < -140f) onNext()
                                offset.animateTo(
                                    0f,
                                    spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium)
                                )
                            }
                        },
                        onDragCancel = { scope.launch { offset.animateTo(0f) } }
                    ) { change, drag ->
                        change.consume()
                        scope.launch { offset.snapTo(offset.value + drag) }
                    }
                }
                .pressable(onClick = onOpen)
                .shadow(14.dp, shape, ambientColor = primary, spotColor = primary)
                .softSurface(shape, 0.dp)
                .drawWithContent {
                    drawContent()
                    val thickness = 3.dp.toPx()
                    val inset = 26.dp.toPx()
                    val trackWidth = (size.width - inset * 2).coerceAtLeast(0f)
                    val top = size.height - thickness - 5.dp.toPx()
                    val fade = 1f - collapsed
                    drawRoundRect(
                        primary.copy(alpha = 0.14f * fade),
                        Offset(inset, top),
                        Size(trackWidth, thickness),
                        CornerRadius(thickness)
                    )
                    drawRoundRect(
                        Brush.horizontalGradient(
                            listOf(primary.copy(alpha = fade), tertiary.copy(alpha = fade)),
                            startX = inset, endX = inset + trackWidth
                        ),
                        Offset(inset, top),
                        Size(trackWidth * progress().coerceIn(0f, 1f), thickness),
                        CornerRadius(thickness)
                    )
                }
                .padding(
                    start = 10.dp,
                    end = 12.dp,
                    top = 10.dp,
                    bottom = 10.dp + 4.dp * (1f - collapsed)
                )
        ) {
            if (collapsed < 0.6f) Row(
                Modifier
                    .wrapContentSize(Alignment.CenterStart, unbounded = true)
                    .requiredWidth(fullWidth - 22.dp - 24.dp)
                    .graphicsLayer { alpha = (1f - collapsed * 2f).coerceIn(0f, 1f) },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MiniArt(state, spectrum)
                AnimatedContent(
                    targetState = state.title to state.artist,
                    transitionSpec = {
                        (fadeIn(tween(240)) + scaleIn(initialScale = 0.96f)) togetherWith (fadeOut(
                            tween(160)
                        ) + scaleOut(targetScale = 1.02f))
                    },
                    modifier = Modifier.weight(1f),
                    label = "track"
                ) { (title, artist) ->
                    Column {
                        Text(
                            title.ifEmpty { "Nothing playing" },
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            artist.ifEmpty { "Tap play to start" },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                HarmoniaIcon(
                    Glyph.Previous,
                    "Previous",
                    Modifier
                        .pressable(onClick = onPrevious)
                        .padding(4.dp)
                )
                PlayButton(state.isPlaying, onToggle)
                HarmoniaIcon(
                    Glyph.Next, "Next", Modifier
                        .pressable(onClick = onNext)
                        .padding(4.dp)
                )
            }
            if (collapsed > 0.4f) Row(
                Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = ((collapsed - 0.4f) / 0.6f).coerceIn(0f, 1f) },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MiniArt(state, spectrum)
                PlayButton(state.isPlaying, onToggle)
            }
        }
    }
}

@Composable
private fun MiniArt(state: PlayerState, spectrum: () -> FloatArray) {
    TrackArt(
        state.artwork,
        RoundedCornerShape(16.dp),
        Modifier
            .size(48.dp)
            .graphicsLayer {
                val s = 1f + 0.08f * bass(spectrum()).coerceIn(0f, 1f)
                scaleX = s
                scaleY = s
            }
    )
}

@Composable
private fun PlayButton(isPlaying: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .pressable(onClick = onClick)
            .size(46.dp)
            .clip(CircleShape)
            .background(brandBrush()),
        contentAlignment = Alignment.Center
    ) {
        PlayPauseIcon(isPlaying, size = 22.dp, tint = MaterialTheme.colorScheme.onPrimary)
    }
}

/** Floating glass navigation pill with a springy sliding bubble. */
@Composable
fun BottomBar(route: String?, onSelect: (Tab) -> Unit) {
    val selected = Tab.entries.indexOfFirst { it.route == route }
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        val itemWidth = maxWidth / Tab.entries.size
        val bubble by animateDpAsState(
            targetValue = itemWidth * selected.coerceAtLeast(0),
            animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
            label = "bubble"
        )
        val primary = MaterialTheme.colorScheme.primary
        val tertiary = MaterialTheme.colorScheme.tertiary
        Box(
            Modifier
                .fillMaxWidth()
                .height(68.dp)
                .softSurface(RoundedCornerShape(32.dp), 12.dp)
        ) {
            if (selected >= 0) {
                Box(
                    Modifier
                        .offset(x = bubble)
                        .width(itemWidth)
                        .fillMaxHeight()
                        .padding(7.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    primary.copy(alpha = 0.2f),
                                    tertiary.copy(alpha = 0.2f)
                                )
                            )
                        )
                )
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
            ) {
                Tab.entries.forEachIndexed { index, tab ->
                    BottomItem(tab, index == selected, Modifier.width(itemWidth)) { onSelect(tab) }
                }
            }
        }
    }
}

@Composable
private fun BottomItem(tab: Tab, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val color by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "tabColor"
    )
    val lift by animateFloatAsState(
        targetValue = if (selected) -2f else 0f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
        label = "tabLift"
    )
    Column(
        modifier
            .fillMaxHeight()
            .pressable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)
    ) {
        HarmoniaIcon(
            glyph = if (selected && tab == Tab.Home) Glyph.HomeFilled else tab.glyph,
            description = null,
            modifier = Modifier
                .popOnChange(selected)
                .graphicsLayer { translationY = lift.dp.toPx() },
            tint = color,
            brush = if (selected) brandBrush() else null
        )
        Text(tab.label, color = color, style = MaterialTheme.typography.labelMedium)
    }
}
