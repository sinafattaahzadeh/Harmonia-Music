package ir.sina.harmonia.feature.nowplaying

import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.sina.harmonia.designsystem.component.EqBars
import ir.sina.harmonia.designsystem.component.Glyph
import ir.sina.harmonia.designsystem.component.HarmoniaIcon
import ir.sina.harmonia.designsystem.component.HarmoniaSheet
import ir.sina.harmonia.designsystem.component.LikeButton
import ir.sina.harmonia.designsystem.component.PlayPauseIcon
import ir.sina.harmonia.designsystem.component.TrackArt
import ir.sina.harmonia.designsystem.component.bass
import ir.sina.harmonia.designsystem.component.popOnChange
import ir.sina.harmonia.designsystem.component.pressable
import ir.sina.harmonia.designsystem.component.softSurface
import ir.sina.harmonia.designsystem.theme.PlayerBackdrop
import ir.sina.harmonia.designsystem.theme.PlayerLook
import ir.sina.harmonia.designsystem.theme.SleepOptions
import ir.sina.harmonia.designsystem.theme.SpeedOptions
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

data class QueueUi(val index: Int, val title: String, val artist: String, val artwork: Uri?)

data class NowPlayingUiState(
    val title: String = "Nothing playing",
    val artist: String = "",
    val artwork: Uri? = null,
    val isPlaying: Boolean = false,
    val hasMedia: Boolean = false,
    val isFavorite: Boolean = false,
    val isFollowing: Boolean = false,
    val shuffle: Boolean = false,
    val repeat: Boolean = false,
    val speed: Float = 1f,
    val sleepMinutes: Int = 0,
    val queue: List<QueueUi> = emptyList(),
    val bookmarks: List<Long> = emptyList(),
    val palette: List<Color> = listOf(Color(0xFF8E9BFF), Color(0xFFB388FF), Color(0xFF67D4F1)),
    val look: PlayerLook = PlayerLook()
)

data class NowPlayingActions(
    val onBack: () -> Unit,
    val onDrag: (Float) -> Unit,
    val onDragEnd: () -> Unit,
    val onSeek: (Float) -> Unit,
    val onPrevious: () -> Unit,
    val onPlayPause: () -> Unit,
    val onNext: () -> Unit,
    val onShuffle: () -> Unit,
    val onRepeat: () -> Unit,
    val onFavorite: () -> Unit,
    val onFollow: () -> Unit,
    val onAddToPlaylist: () -> Unit,
    val onShare: () -> Unit,
    val onSkipSeconds: (Int) -> Unit,
    val onSpeed: (Float) -> Unit,
    val onSleep: (Int) -> Unit,
    val onBookmark: () -> Unit,
    val onJump: (Long) -> Unit,
    val onRemoveBookmark: (Long) -> Unit,
    val onClearQueue: () -> Unit,
    val onQueueItem: (Int) -> Unit,
    val onLookChange: (PlayerLook) -> Unit
)

private enum class PlayerSheet { None, Tools, Customize }

private val SoftSpring = spring<Float>(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)

@Composable
fun NowPlayingScreen(
    state: NowPlayingUiState,
    progress: () -> Float,
    positionMs: () -> Long,
    durationMs: () -> Long,
    spectrum: () -> FloatArray,
    actions: NowPlayingActions
) {
    var sheet by remember { mutableStateOf(PlayerSheet.None) }
    val look = state.look
    val clock = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        while (true) withFrameNanos { clock.floatValue = it / 1_000_000_000f }
    }
    val c0 by animateColorAsState(
        state.palette.getOrElse(0) { Color(0xFF8E9BFF) },
        tween(800),
        label = "c0"
    )
    val c1 by animateColorAsState(state.palette.getOrElse(1) { c0 }, tween(800), label = "c1")
    val c2 by animateColorAsState(state.palette.getOrElse(2) { c1 }, tween(800), label = "c2")
    val colors = listOf(c0, c1, c2)

    Box(Modifier.fillMaxSize()) {
        Backdrop(state, colors, clock, spectrum)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            TopBar(
                state,
                actions,
                onTools = { sheet = PlayerSheet.Tools },
                onCustomize = { sheet = PlayerSheet.Customize })
            Cover(state, colors, spectrum, actions.onFavorite)
            TitleRow(state, actions.onFavorite)
            ChubbySeek(progress, positionMs, durationMs, state, colors, clock, actions.onSeek)
            AnimatedContent(
                targetState = look.podcastMode,
                transitionSpec = {
                    (slideInVertically(
                        spring(
                            dampingRatio = 0.8f,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ) { it / 3 } +
                            fadeIn(tween(260)) + scaleIn(initialScale = 0.92f)) togetherWith
                            (slideOutVertically(tween(180)) { -it / 3 } + fadeOut(tween(140)) + scaleOut(
                                targetScale = 0.92f
                            ))
                },
                label = "controls"
            ) { podcast ->
                if (podcast) {
                    PodcastControls(state, colors, spectrum, actions) { sheet = PlayerSheet.Tools }
                } else {
                    MusicControls(state, colors, spectrum, actions)
                }
            }
            ModeSwitch(look.podcastMode) { actions.onLookChange(look.copy(podcastMode = it)) }
            QuickActions(
                state,
                actions,
                onSleep = { sheet = PlayerSheet.Tools },
                onCustomize = { sheet = PlayerSheet.Customize })
            UpNext(state, actions)
            Spacer(
                Modifier
                    .navigationBarsPadding()
                    .height(28.dp)
            )
        }
    }
    when (sheet) {
        PlayerSheet.None -> Unit
        PlayerSheet.Tools -> HarmoniaSheet(onDismiss = { sheet = PlayerSheet.None }) { close ->
            ToolsContent(state, actions, close)
        }

        PlayerSheet.Customize -> HarmoniaSheet(onDismiss = { sheet = PlayerSheet.None }) {
            Text("Customize player", style = MaterialTheme.typography.headlineSmall)
            PlayerLookEditor(look, actions.onLookChange)
        }
    }
}

// ---------- backdrop: light show ----------

private fun band(spectrum: FloatArray, index: Int, groups: Int): Float {
    if (spectrum.isEmpty()) return 0f
    val size = spectrum.size / groups
    var sum = 0f
    for (i in index * size until (index + 1) * size) sum += spectrum[i]
    return sum / size
}

@Composable
private fun Backdrop(
    state: NowPlayingUiState,
    colors: List<Color>,
    clock: FloatState,
    spectrum: () -> FloatArray
) {
    val look = state.look
    val base = MaterialTheme.colorScheme.background
    val dark = base.luminance() < 0.5f
    Box(
        Modifier
            .fillMaxSize()
            .background(base)
    ) {
        when (look.backdrop) {
            PlayerBackdrop.Artwork -> {
                TrackArt(
                    state.artwork,
                    RectangleShape,
                    Modifier
                        .fillMaxSize()
                        .blur(56.dp)
                        .graphicsLayer { alpha = 0.75f })
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(base.copy(alpha = 0.35f), base)))
                )
            }

            PlayerBackdrop.Solid -> Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(look.backdropColor).copy(alpha = 0.5f),
                                base
                            )
                        )
                    )
            )

            PlayerBackdrop.Aurora -> Canvas(Modifier.fillMaxSize()) {
                val level = bass(spectrum()) * look.intensity
                val t = clock.floatValue
                val tint = Color(look.backdropColor)
                val w = size.width
                val h = size.height
                drawRect(Brush.verticalGradient(listOf(tint.copy(alpha = 0.5f), base)))
                val c =
                    Offset(w * (0.5f + 0.35f * sin(t * 0.3f)), h * (0.25f + 0.1f * cos(t * 0.4f)))
                val r = w * (0.8f + 0.3f * level)
                drawRect(
                    Brush.radialGradient(
                        listOf(tint.copy(alpha = 0.6f), Color.Transparent),
                        c,
                        r
                    )
                )
            }

            PlayerBackdrop.Lights -> Canvas(Modifier.fillMaxSize()) {
                val t = clock.floatValue
                val s = spectrum()
                val intensity = look.intensity
                val level = bass(s) * intensity
                val w = size.width
                val h = size.height
                val mode = if (dark) BlendMode.Plus else BlendMode.SrcOver
                for (i in 0 until 5) {
                    val energy = band(s, i, 5) * intensity
                    val angle = t * (0.16f + 0.06f * i) + i * 1.7f
                    val center = Offset(
                        w * (0.5f + 0.45f * sin(angle + i)),
                        h * (0.42f + 0.36f * cos(angle * 0.8f + i * 0.6f))
                    )
                    val radius = w * (0.5f + 0.4f * energy + 0.15f * level)
                    val color = colors[i % colors.size]
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(
                                color.copy(alpha = (if (dark) 0.55f else 0.4f) + 0.35f * energy),
                                Color.Transparent
                            ),
                            center = center,
                            radius = radius
                        ),
                        radius = radius,
                        center = center,
                        blendMode = mode
                    )
                }
                val beamAlpha = (0.04f + 0.3f * level).coerceAtMost(0.4f)
                for (k in 0..1) {
                    val pivot = Offset(w * (0.25f + 0.5f * k), -h * 0.05f)
                    val sweep =
                        28f * sin(t * (0.5f + 0.2f * k) + k * 3f) + (if (k == 0) -18f else 18f)
                    rotate(sweep, pivot) {
                        drawRect(
                            Brush.verticalGradient(
                                listOf(colors[k].copy(alpha = beamAlpha), Color.Transparent),
                                startY = pivot.y,
                                endY = h * 0.85f
                            ),
                            topLeft = Offset(pivot.x - w * 0.13f, pivot.y),
                            size = Size(w * 0.26f, h),
                            blendMode = mode
                        )
                    }
                }
                val flash = (level - 0.5f).coerceAtLeast(0f) * 0.4f
                if (flash > 0f) drawRect(colors[0].copy(alpha = flash), blendMode = mode)
                drawRect(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, base.copy(alpha = 0.55f)),
                        startY = h * 0.55f,
                        endY = h
                    )
                )
            }
        }
    }
}

// ---------- top bar & cover ----------

@Composable
private fun TopBar(
    state: NowPlayingUiState,
    actions: NowPlayingActions,
    onTools: () -> Unit,
    onCustomize: () -> Unit
) {
    var menu by remember { mutableStateOf(false) }
    Column(
        Modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = actions.onDragEnd,
                    onDragCancel = actions.onDragEnd
                ) { change, dy ->
                    change.consume()
                    actions.onDrag(dy)
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .padding(top = 8.dp)
                .size(width = 38.dp, height = 5.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f))
        )
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HarmoniaIcon(
                Glyph.Down,
                "Close player",
                Modifier
                    .pressable(onClick = actions.onBack)
                    .padding(10.dp),
                size = 24.dp
            )
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                AnimatedContent(
                    targetState = state.look.podcastMode,
                    transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(150)) },
                    label = "topLabel"
                ) { podcast ->
                    Text(
                        if (podcast) "PODCAST" else "NOW PLAYING",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        letterSpacing = 2.sp
                    )
                }
            }
            Box {
                HarmoniaIcon(
                    Glyph.More, "More", Modifier
                        .pressable { menu = true }
                        .padding(10.dp))
                DropdownMenu(menu, { menu = false }, shape = RoundedCornerShape(24.dp)) {
                    DropdownMenuItem(
                        text = { Text(if (state.isFollowing) "Unfollow artist" else "Follow artist") },
                        leadingIcon = { HarmoniaIcon(Glyph.UserPlus, null, size = 20.dp) },
                        onClick = { menu = false; actions.onFollow() }
                    )
                    DropdownMenuItem(
                        text = { Text("Customize player") },
                        leadingIcon = { HarmoniaIcon(Glyph.Palette, null, size = 20.dp) },
                        onClick = { menu = false; onCustomize() }
                    )
                    DropdownMenuItem(
                        text = { Text("Speed, sleep & bookmarks") },
                        leadingIcon = { HarmoniaIcon(Glyph.Speed, null, size = 20.dp) },
                        onClick = { menu = false; onTools() }
                    )
                }
            }
        }
    }
}

@Composable
private fun Cover(
    state: NowPlayingUiState,
    colors: List<Color>,
    spectrum: () -> FloatArray,
    onFavorite: () -> Unit
) {
    val look = state.look
    val scope = rememberCoroutineScope()
    val pop = remember { Animatable(0f) }
    val rest by animateFloatAsState(
        targetValue = if (state.isPlaying) 1f else 0.84f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow),
        label = "cover"
    )
    val shape = RoundedCornerShape(look.coverRadius.coerceIn(0f, 48f).dp)
    Box(
        Modifier
            .fillMaxWidth(0.86f)
            .aspectRatio(1f)
            .pointerInput(state.isFavorite) {
                detectTapGestures(onDoubleTap = {
                    if (!state.isFavorite) onFavorite()
                    scope.launch {
                        pop.snapTo(0f)
                        pop.animateTo(1f, tween(800))
                    }
                })
            },
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = state.artwork,
            transitionSpec = {
                (fadeIn(tween(400)) + scaleIn(initialScale = 0.88f)) togetherWith (fadeOut(tween(250)) + scaleOut(
                    targetScale = 1.06f
                ))
            },
            label = "artwork"
        ) { current ->
            TrackArt(
                current,
                shape,
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val energy = bass(spectrum()).coerceIn(
                            0f,
                            1f
                        )
                        val intensity = look.intensity.coerceIn(0f, 1.5f)
                        val s = rest * (1f + 0.06f * energy * intensity)
                        scaleX = s
                        scaleY = s
                    }
                    .shadow(30.dp, shape, ambientColor = colors[0], spotColor = colors[0])
            )
        }
        Canvas(Modifier.fillMaxSize()) {
            val p = pop.value
            if (p > 0f && p < 1f) {
                val scale = 0.5f + 0.9f * sin(p * PI.toFloat()).coerceAtLeast(0f) + 0.2f * p
                val radius = size.minDimension * 0.17f * scale
                drawCircle(Color(0xFFFF5C8A).copy(alpha = (1f - p) * 0.9f), radius, center)
                drawCircle(Color.White.copy(alpha = (1f - p) * 0.9f), radius * 0.45f, center)
            }
        }
    }
}

@Composable
private fun TitleRow(state: NowPlayingUiState, onFavorite: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            AnimatedContent(
                targetState = state.title to state.artist,
                transitionSpec = {
                    (fadeIn(tween(350)) + slideInVertically { it / 4 }) togetherWith fadeOut(
                        tween(150)
                    )
                },
                label = "title"
            ) { (title, artist) ->
                Column {
                    Text(
                        title,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        artist,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        LikeButton(state.isFavorite, onFavorite, size = 28.dp)
    }
}

// ---------- chubby seek bar ----------

@Composable
private fun ChubbySeek(
    progress: () -> Float,
    positionMs: () -> Long,
    durationMs: () -> Long,
    state: NowPlayingUiState,
    colors: List<Color>,
    clock: FloatState,
    onSeek: (Float) -> Unit
) {
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    var widthPx by remember { mutableIntStateOf(1) }
    val dragging = dragFraction != null
    val thickness by animateFloatAsState(
        if (dragging) 20f else 11f,
        spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
        label = "thick"
    )
    val enabled = state.hasMedia
    val track = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
    val duration = durationMs()
    val shown = dragFraction?.let { (it * duration).toLong() } ?: positionMs()
    val marks = if (state.look.podcastMode) state.bookmarks else emptyList()
    Column(Modifier.fillMaxWidth()) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(40.dp)
                .onSizeChanged { widthPx = it.width.coerceAtLeast(1) }
                .pointerInput(enabled) {
                    if (enabled) detectTapGestures { onSeek((it.x / widthPx).coerceIn(0f, 1f)) }
                }
                .pointerInput(enabled) {
                    if (enabled) {
                        detectHorizontalDragGestures(
                            onDragStart = { dragFraction = (it.x / widthPx).coerceIn(0f, 1f) },
                            onDragEnd = {
                                dragFraction?.let(onSeek)
                                dragFraction = null
                            },
                            onDragCancel = { dragFraction = null }
                        ) { change, _ ->
                            change.consume()
                            dragFraction = (change.position.x / widthPx).coerceIn(0f, 1f)
                        }
                    }
                }
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val t = clock.floatValue
                val f = dragFraction ?: progress()
                val th = thickness.dp.toPx()
                val r = th / 2f
                val cy = size.height / 2f
                drawRoundRect(track, Offset(0f, cy - r), Size(size.width, th), CornerRadius(r))
                val fillW = (size.width * f).coerceAtLeast(th)
                val rect = Size(fillW, th)
                drawRoundRect(
                    Brush.horizontalGradient(colors, startX = 0f, endX = size.width),
                    Offset(0f, cy - r), rect, CornerRadius(r)
                )
                if (state.isPlaying) {
                    val sx = ((t * 0.45f) % 1.5f - 0.25f) * fillW
                    drawRoundRect(
                        Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.4f),
                                Color.Transparent
                            ),
                            startX = sx - 60f, endX = sx + 60f
                        ),
                        Offset(0f, cy - r), rect, CornerRadius(r)
                    )
                }
                if (duration > 0) {
                    marks.forEach { ms ->
                        drawCircle(
                            Color.White.copy(alpha = 0.9f), 3.dp.toPx(),
                            Offset(
                                (size.width * ms / duration).coerceIn(r, size.width - r),
                                cy - r - 7.dp.toPx()
                            )
                        )
                    }
                }
                val knob = Offset(fillW - r, cy)
                drawCircle(colors.last().copy(alpha = if (dragging) 0.4f else 0.2f), r * 1.9f, knob)
                drawCircle(Color.White, r * 0.62f, knob)
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(formatTime(shown), style = MaterialTheme.typography.labelMedium)
            Text(formatTime(duration), style = MaterialTheme.typography.labelMedium)
        }
    }
}

private fun formatTime(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    val hours = total / 3600
    val minutes = (total % 3600) / 60
    val seconds = total % 60
    return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, seconds) else "%02d:%02d".format(
        minutes,
        seconds
    )
}

// ---------- controls ----------

@Composable
private fun MusicControls(
    state: NowPlayingUiState,
    colors: List<Color>,
    spectrum: () -> FloatArray,
    actions: NowPlayingActions
) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Toggle(Glyph.Shuffle, "Shuffle", state.shuffle, actions.onShuffle)
        SkipButton(Glyph.Previous, "Previous", 30.dp, actions.onPrevious)
        PlayButton(state.isPlaying, colors, spectrum, actions.onPlayPause)
        SkipButton(Glyph.Next, "Next", 30.dp, actions.onNext)
        Toggle(Glyph.Repeat, "Repeat", state.repeat, actions.onRepeat)
    }
}

@Composable
private fun PodcastControls(
    state: NowPlayingUiState,
    colors: List<Color>,
    spectrum: () -> FloatArray,
    actions: NowPlayingActions,
    onTools: () -> Unit
) {
    val look = state.look
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SkipButton(Glyph.Previous, "Previous episode", 26.dp, actions.onPrevious)
            SecondsButton(
                Glyph.ReplayBack,
                look.skipBack,
                -1
            ) { actions.onSkipSeconds(-look.skipBack) }
            PlayButton(state.isPlaying, colors, spectrum, actions.onPlayPause)
            SecondsButton(
                Glyph.ReplayForward,
                look.skipForward,
                1
            ) { actions.onSkipSeconds(look.skipForward) }
            SkipButton(Glyph.Next, "Next episode", 26.dp, actions.onNext)
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
        ) {
            Pill(Glyph.Speed, "${trim(state.speed)}x", state.speed != 1f, onTools)
            Pill(Glyph.Plus, "Bookmark", false, actions.onBookmark)
            Pill(
                Glyph.Moon,
                if (state.sleepMinutes > 0) "${state.sleepMinutes} min" else "Sleep",
                state.sleepMinutes > 0,
                onTools
            )
        }
    }
}

private fun trim(value: Float): String =
    if (value % 1f == 0f) value.toInt().toString() else value.toString()

@Composable
private fun SecondsButton(glyph: Glyph, seconds: Int, direction: Int, onClick: () -> Unit) {
    var taps by remember { mutableIntStateOf(0) }
    val rotation by animateFloatAsState(
        targetValue = taps * direction * 360f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessLow),
        label = "skipSpin"
    )
    Box(
        Modifier
            .pressable { taps++; onClick() }
            .size(56.dp),
        contentAlignment = Alignment.Center
    ) {
        HarmoniaIcon(
            glyph,
            if (direction < 0) "Back $seconds seconds" else "Forward $seconds seconds",
            Modifier.graphicsLayer { rotationZ = rotation },
            size = 44.dp
        )
        Text("$seconds", fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun Pill(glyph: Glyph, label: String, active: Boolean, onClick: () -> Unit) {
    val container by animateColorAsState(
        if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface.copy(
            alpha = 0.7f
        ),
        label = "pillBg"
    )
    Row(
        Modifier
            .pressable(onClick = onClick)
            .clip(CircleShape)
            .background(container)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HarmoniaIcon(glyph, null, Modifier.popOnChange(label), size = 18.dp)
        Text(label, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun Toggle(glyph: Glyph, label: String, active: Boolean, onClick: () -> Unit) {
    val tint by animateColorAsState(
        if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "toggle"
    )
    HarmoniaIcon(
        glyph,
        label,
        Modifier
            .pressable(onClick = onClick)
            .padding(10.dp)
            .popOnChange(active),
        tint = tint
    )
}

@Composable
private fun SkipButton(glyph: Glyph, label: String, size: Dp, onClick: () -> Unit) {
    HarmoniaIcon(
        glyph, label, Modifier
            .pressable(onClick = onClick)
            .padding(8.dp), size = size
    )
}

@Composable
private fun PlayButton(
    isPlaying: Boolean,
    colors: List<Color>,
    spectrum: () -> FloatArray,
    onClick: () -> Unit
) {
    Box(
        Modifier
            .drawBehind {
                val r = size.minDimension * (0.62f + 0.3f * bass(spectrum()))
                drawCircle(
                    Brush.radialGradient(
                        listOf(colors[0].copy(alpha = 0.45f), Color.Transparent),
                        radius = r
                    ),
                    radius = r
                )
            }
            .pressable(onClick = onClick)
            .size(76.dp)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(colors[0], colors[1]))),
        contentAlignment = Alignment.Center
    ) {
        PlayPauseIcon(isPlaying, size = 34.dp, tint = Color.White)
    }
}

// ---------- mode switch & quick actions ----------

@Composable
private fun ModeSwitch(podcast: Boolean, onChange: (Boolean) -> Unit) {
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .height(48.dp)
            .softSurface(RoundedCornerShape(24.dp), 2.dp)
    ) {
        val half = maxWidth / 2
        val x by animateDpAsState(
            if (podcast) half else 0.dp,
            spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
            label = "modeX"
        )
        Box(
            Modifier
                .offset(x = x)
                .width(half)
                .fillMaxHeight()
                .padding(4.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
        )
        Row(Modifier.fillMaxSize()) {
            ModeOption(Glyph.Note, "Music", !podcast) { onChange(false) }
            ModeOption(Glyph.Mic, "Podcast", podcast) { onChange(true) }
        }
    }
}

@Composable
private fun RowScope.ModeOption(
    glyph: Glyph,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val color by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "modeColor"
    )
    Row(
        Modifier
            .weight(1f)
            .fillMaxHeight()
            .pressable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
    ) {
        HarmoniaIcon(glyph, null, Modifier.popOnChange(selected), size = 18.dp, tint = color)
        Text(label, color = color, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun QuickActions(
    state: NowPlayingUiState,
    actions: NowPlayingActions,
    onSleep: () -> Unit,
    onCustomize: () -> Unit
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        RoundAction(Glyph.PlaylistAdd, "Playlist", false, actions.onAddToPlaylist)
        RoundAction(Glyph.Moon, "Sleep", state.sleepMinutes > 0, onSleep)
        RoundAction(Glyph.Share, "Share", false, actions.onShare)
        RoundAction(Glyph.Palette, "Style", false, onCustomize)
    }
}

@Composable
private fun RoundAction(glyph: Glyph, label: String, active: Boolean, onClick: () -> Unit) {
    val tint by animateColorAsState(
        if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        label = "actionTint"
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            Modifier
                .pressable(onClick = onClick)
                .size(52.dp)
                .softSurface(CircleShape, 3.dp),
            contentAlignment = Alignment.Center
        ) {
            HarmoniaIcon(glyph, label, Modifier.popOnChange(active), size = 20.dp, tint = tint)
        }
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// ---------- up next ----------

@Composable
private fun UpNext(state: NowPlayingUiState, actions: NowPlayingActions) {
    Column(
        Modifier
            .fillMaxWidth()
            .softSurface(RoundedCornerShape(32.dp), 3.dp)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Up Next",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f)
            )
            Row(
                Modifier
                    .pressable(onClick = actions.onClearQueue)
                    .padding(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HarmoniaIcon(Glyph.Trash, null, size = 18.dp)
                Text("Clear", style = MaterialTheme.typography.labelMedium)
            }
        }
        if (state.queue.isEmpty()) {
            Text("The queue is empty", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        state.queue.take(8).forEachIndexed { position, item ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .pressable { actions.onQueueItem(item.index) },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TrackArt(item.artwork, RoundedCornerShape(16.dp), Modifier.size(52.dp))
                Column(Modifier.weight(1f)) {
                    Text(item.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        item.artist,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (position == 0) EqBars(state.isPlaying)
            }
        }
    }
}

// ---------- podcast tools sheet ----------

@Composable
private fun ToolsContent(state: NowPlayingUiState, actions: NowPlayingActions, close: () -> Unit) {
    var local by remember(state.speed) { mutableFloatStateOf(state.speed) }
    Text("Speed, sleep & bookmarks", style = MaterialTheme.typography.headlineSmall)
    Text(
        "${trim(local)}x",
        fontSize = 44.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.fillMaxWidth(),
        textAlign = TextAlign.Center
    )
    Slider(
        value = local,
        onValueChange = {
            val snapped = (it * 20f).roundToInt() / 20f
            if (snapped != local) {
                local = snapped
                actions.onSpeed(snapped)
            }
        },
        valueRange = 0.5f..3f
    )
    ChipRow(SpeedOptions, local, { "${trim(it)}x" }) {
        local = it
        actions.onSpeed(it)
    }
    Text("Sleep timer", style = MaterialTheme.typography.titleMedium)
    ChipRow(SleepOptions, state.sleepMinutes, { if (it == 0) "Off" else "$it min" }) {
        actions.onSleep(it)
        close()
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            "Bookmarks",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f)
        )
        Pill(Glyph.Plus, "Add here", false, actions.onBookmark)
    }
    if (state.bookmarks.isEmpty()) {
        Text(
            "Add a bookmark to jump back to this moment later.",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    state.bookmarks.sorted().forEach { ms ->
        Row(
            Modifier
                .fillMaxWidth()
                .softSurface(RoundedCornerShape(22.dp), 2.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                Modifier
                    .weight(1f)
                    .pressable { actions.onJump(ms); close() },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HarmoniaIcon(Glyph.Clock, null, size = 20.dp)
                Text(formatTime(ms), style = MaterialTheme.typography.titleMedium)
            }
            HarmoniaIcon(
                Glyph.Trash,
                "Remove",
                Modifier
                    .pressable { actions.onRemoveBookmark(ms) }
                    .padding(6.dp),
                size = 20.dp
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> ChipRow(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { option ->
            FilterChip(
                selected = option == selected,
                onClick = { onSelect(option) },
                label = { Text(label(option)) })
        }
    }
}
