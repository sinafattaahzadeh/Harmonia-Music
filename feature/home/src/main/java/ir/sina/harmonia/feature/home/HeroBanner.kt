package ir.sina.harmonia.feature.home

import android.animation.ValueAnimator
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.sina.harmonia.designsystem.component.Glyph
import ir.sina.harmonia.designsystem.component.HarmoniaIcon
import ir.sina.harmonia.designsystem.component.brandBrush
import ir.sina.harmonia.designsystem.component.glassColor
import ir.sina.harmonia.designsystem.component.pressable
import kotlinx.coroutines.delay

@Composable
fun HeroBanner(tracks: List<TrackUi>, onPlay: (Int) -> Unit, onDiscover: () -> Unit, modifier: Modifier = Modifier) {
    val picks = tracks.take(3)
    val count = picks.size + 1
    val pager = rememberPagerState { count }
    LaunchedEffect(count) {
        while (count > 1 && ValueAnimator.areAnimatorsEnabled()) {
            delay(4500)
            if (!pager.isScrollInProgress) pager.animateScrollToPage((pager.currentPage + 1) % count)
        }
    }
    Box(
        modifier
            .fillMaxWidth()
            .height(200.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.primaryContainer,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                    )
                )
            )
    ) {
        FloatingNote(Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(190.dp))
        HorizontalPager(pager, Modifier.fillMaxSize()) { page ->
            if (page == 0) {
                HeroPage("Music,\nin a better way", "Enjoy every beat with\nHONOR Music", "Discover", onDiscover)
            } else {
                val track = picks[page - 1]
                HeroPage(track.title, "Picked for you · ${track.artist}", "Play") { onPlay(page - 1) }
            }
        }
        Dots(count, pager.currentPage, Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp))
    }
}

@Composable
private fun HeroPage(title: String, subtitle: String, action: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(start = 24.dp, top = 22.dp, bottom = 22.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            title,
            modifier = Modifier.fillMaxWidth(0.68f),
            fontSize = 24.sp,
            lineHeight = 28.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            subtitle,
            modifier = Modifier.fillMaxWidth(0.6f),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.weight(1f))
        Row(
            modifier = Modifier
                .pressable(onClick = onClick)
                .clip(CircleShape)
                .background(glassColor())
                .padding(horizontal = 18.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(action, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            HarmoniaIcon(Glyph.Chevron, null, size = 14.dp)
        }
    }
}

@Composable
private fun FloatingNote(modifier: Modifier) {
    val transition = rememberInfiniteTransition(label = "hero")
    val float by transition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "float"
    )
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val light = MaterialTheme.colorScheme.surface
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(
                Brush.radialGradient(listOf(light.copy(alpha = 0.7f), light.copy(alpha = 0f))),
                radius = size.minDimension * 0.55f
            )
            rotate(-18f + float * 4f) {
                drawOval(
                    brush = Brush.linearGradient(listOf(light, primary.copy(alpha = 0.6f), tertiary)),
                    topLeft = Offset(size.width * 0.05f, size.height * 0.36f),
                    size = Size(size.width * 0.9f, size.height * 0.4f),
                    style = Stroke(7.dp.toPx())
                )
            }
        }
        HarmoniaIcon(
            Glyph.Note,
            null,
            modifier = Modifier.graphicsLayer {
                translationY = float * 7.dp.toPx()
                rotationZ = float * 3f
            },
            size = 112.dp,
            brush = Brush.verticalGradient(listOf(tertiary, primary), startY = 0f, endY = 24f)
        )
    }
}

@Composable
private fun Dots(count: Int, current: Int, modifier: Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        repeat(count) { index ->
            val width by animateDpAsState(if (index == current) 18.dp else 7.dp, label = "dot")
            val base = if (index == current) {
                Modifier.background(brandBrush(), CircleShape)
            } else {
                Modifier.background(MaterialTheme.colorScheme.outline.copy(alpha = 0.35f), CircleShape)
            }
            Box(Modifier.size(width, 7.dp).then(base))
        }
    }
}
