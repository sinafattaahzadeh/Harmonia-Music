package ir.sina.harmonia.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.sina.harmonia.designsystem.component.Glyph
import ir.sina.harmonia.designsystem.component.LocalFloatingInset
import ir.sina.harmonia.designsystem.component.HarmoniaIcon
import ir.sina.harmonia.designsystem.component.TrackArt
import ir.sina.harmonia.designsystem.component.brandBrush
import ir.sina.harmonia.designsystem.component.entrance
import ir.sina.harmonia.designsystem.component.pressable
import ir.sina.harmonia.designsystem.component.softSurface

private val Gutter = 18.dp

@Composable
fun HomeScreen(
    state: HomeUiState,
    actions: HomeActions,
    menu: @Composable (dismiss: () -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 12.dp, bottom = 12.dp + LocalFloatingInset.current),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item(key = "header") { Header(actions.onSearch, menu) }
        item(key = "chips") { Chips(actions.onOpen, Modifier.entrance(0)) }
        item(key = "hero") {
            HeroBanner(
                tracks = state.recommended,
                onPlay = actions.onPlayRecommended,
                onDiscover = { actions.onOpen(HomeSection.Explore) },
                modifier = Modifier.padding(horizontal = Gutter).entrance(1)
            )
        }
        item(key = "tiles") { QuickTiles(actions.onOpen, Modifier.entrance(2)) }
        item(key = "recent") { RecentSection(state, actions, Modifier.entrance(3)) }
        item(key = "playlists") { PlaylistSection(state, actions, Modifier.entrance(4)) }
    }
}

@Composable
private fun Header(onSearch: () -> Unit, menu: @Composable (() -> Unit) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val gradient = brandBrush()
    Row(
        Modifier.fillMaxWidth().padding(start = Gutter, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            buildAnnotatedString {
                append("HAR")
                withStyle(SpanStyle(brush = gradient)) { append("MONIA") }
            },
            modifier = Modifier.weight(1f),
            style = TextStyle(fontSize = 25.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp),
            color = MaterialTheme.colorScheme.onBackground
        )
        HarmoniaIcon(Glyph.Search, "Search", Modifier.pressable(onClick = onSearch).padding(10.dp))
        Box {
            HarmoniaIcon(Glyph.More, "More options", Modifier.pressable { expanded = true }.padding(10.dp))
            DropdownMenu(expanded, { expanded = false }, shape = RoundedCornerShape(22.dp)) {
                menu { expanded = false }
            }
        }
    }
}

@Composable
private fun Chips(onOpen: (HomeSection) -> Unit, modifier: Modifier) {
    Row(
        modifier.horizontalScroll(rememberScrollState()).padding(horizontal = Gutter, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Chip("Home", Glyph.HomeFilled, true) {}
        Chip("Library", Glyph.Note, false) { onOpen(HomeSection.Library) }
        Chip("Explore", Glyph.Bars, false) { onOpen(HomeSection.Explore) }
        Chip("Favorites", Glyph.Heart, false) { onOpen(HomeSection.Favorites) }
    }
}

@Composable
private fun Chip(label: String, glyph: Glyph, selected: Boolean, onClick: () -> Unit) {
    val surface = if (selected) {
        Modifier.clip(CircleShape).background(brandBrush())
    } else {
        Modifier.softSurface(CircleShape, 4.dp)
    }
    val content = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        Modifier.pressable(onClick = onClick).then(surface).padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        HarmoniaIcon(glyph, null, size = 17.dp, tint = content)
        Text(label, color = content, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun QuickTiles(onOpen: (HomeSection) -> Unit, modifier: Modifier) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = Gutter),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        val tile = Modifier.weight(1f)
        QuickTile("Local Music", Glyph.Note, tile) { onOpen(HomeSection.Library) }
        QuickTile("Playlists", Glyph.Disc, tile) { onOpen(HomeSection.Playlists) }
        QuickTile("Favorites", Glyph.HeartFilled, tile) { onOpen(HomeSection.Favorites) }
        QuickTile("Recent", Glyph.Clock, tile) { onOpen(HomeSection.Recent) }
    }
}

@Composable
private fun QuickTile(label: String, glyph: Glyph, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .pressable(onClick = onClick)
            .softSurface(RoundedCornerShape(22.dp))
            .padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HarmoniaIcon(glyph, null, size = 30.dp, brush = brandBrush())
        Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
    }
}

@Composable
private fun SectionHeader(title: String, onSeeAll: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = Gutter),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
        Row(
            Modifier.pressable(onClick = onSeeAll).padding(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val color = MaterialTheme.colorScheme.onSurfaceVariant
            Text("See All", color = color, style = MaterialTheme.typography.bodyMedium)
            HarmoniaIcon(Glyph.Chevron, null, size = 16.dp, tint = color)
        }
    }
}

@Composable
private fun RecentSection(state: HomeUiState, actions: HomeActions, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader("Recently Played") { actions.onOpen(HomeSection.Recent) }
        if (state.recent.isEmpty()) {
            Text(
                "Play a song and it will appear here.",
                Modifier.padding(horizontal = Gutter),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = Gutter),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            itemsIndexed(state.recent.take(10), key = { _, track -> track.id }) { index, track ->
                RecentCard(track) { actions.onPlayRecent(index) }
            }
        }
    }
}

@Composable
private fun RecentCard(track: TrackUi, onClick: () -> Unit) {
    Column(Modifier.width(112.dp).pressable(onClick = onClick)) {
        Box(Modifier.fillMaxWidth().aspectRatio(1f)) {
            TrackArt(track.artwork, RoundedCornerShape(20.dp), Modifier.fillMaxSize())
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .size(30.dp)
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                HarmoniaIcon(Glyph.Play, "Play", size = 16.dp, tint = MaterialTheme.colorScheme.inverseOnSurface)
            }
        }
        Caption(track.title, track.artist)
    }
}

@Composable
private fun Caption(title: String, subtitle: String?) {
    Text(
        title,
        Modifier.padding(top = 6.dp),
        style = MaterialTheme.typography.bodyMedium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
    if (subtitle != null) {
        Text(
            subtitle,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PlaylistSection(state: HomeUiState, actions: HomeActions, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader("My Playlists") { actions.onOpen(HomeSection.Playlists) }
        LazyRow(
            contentPadding = PaddingValues(horizontal = Gutter),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "new") { IconTile("New Playlist", null, Glyph.Plus, actions.onNewPlaylist) }
            item(key = "favorites") {
                IconTile("Favorites", "${state.favoriteCount} tracks", Glyph.HeartFilled) {
                    actions.onOpen(HomeSection.Favorites)
                }
            }
            items(state.playlists, key = { "playlist:${it.name}" }) { playlist ->
                Column(Modifier.width(82.dp).pressable { actions.onPlaylist(playlist.name) }) {
                    TrackArt(playlist.artwork, RoundedCornerShape(18.dp), Modifier.size(82.dp, 70.dp))
                    Caption(playlist.name, "${playlist.count} tracks")
                }
            }
        }
    }
}

@Composable
private fun IconTile(title: String, subtitle: String?, glyph: Glyph, onClick: () -> Unit) {
    Column(Modifier.width(82.dp).pressable(onClick = onClick)) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(70.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            HarmoniaIcon(glyph, null, size = 34.dp, brush = brandBrush())
        }
        Caption(title, subtitle)
    }
}
