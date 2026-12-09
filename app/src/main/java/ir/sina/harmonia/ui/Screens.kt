package ir.sina.harmonia.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ir.sina.harmonia.data.Song
import ir.sina.harmonia.designsystem.component.EqBars
import ir.sina.harmonia.designsystem.component.Glyph
import ir.sina.harmonia.designsystem.component.LocalFloatingInset
import ir.sina.harmonia.designsystem.component.HarmoniaIcon
import ir.sina.harmonia.designsystem.component.TrackArt
import ir.sina.harmonia.designsystem.component.brandBrush
import ir.sina.harmonia.designsystem.component.entrance
import ir.sina.harmonia.designsystem.component.pressable
import ir.sina.harmonia.designsystem.component.softSurface

data class TrackActions(
    val favoriteIds: Set<Long>,
    val currentId: Long?,
    val isPlaying: Boolean,
    val onPlay: (List<Song>, Int) -> Unit,
    val onFavorite: (Long) -> Unit,
    val onAddToPlaylist: (Long) -> Unit,
    val onShare: (Song) -> Unit,
    val onDelete: (Song) -> Unit
)

@Composable
fun TrackListScreen(title: String, songs: List<Song>, actions: TrackActions) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 16.dp, bottom = 16.dp + LocalFloatingInset.current),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        item { Text(title, style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)) }
        if (songs.isEmpty()) {
            item { Text("No songs here yet.", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(8.dp)) }
        }
        itemsIndexed(songs, key = { _, song -> song.id }) { index, song ->
            SongRow(song, actions, Modifier.animateItem()) { actions.onPlay(songs, index) }
        }
    }
}

@Composable
fun SongRow(song: Song, actions: TrackActions, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val current = song.id == actions.currentId
    var menu by remember { mutableStateOf(false) }
    val background by animateColorAsState(
        if (current) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f) else Color.Transparent,
        label = "rowBg"
    )
    Row(
        modifier
            .fillMaxWidth()
            .pressable(onLongClick = { menu = true }, onClick = onClick)
            .clip(RoundedCornerShape(24.dp))
            .background(background)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        TrackArt(song.artwork, RoundedCornerShape(18.dp), Modifier.size(56.dp))
        Column(Modifier.weight(1f)) {
            Text(
                song.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                song.artist,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (current) EqBars(actions.isPlaying)
        HarmoniaIcon(Glyph.More, "More", Modifier.pressable { menu = true }.padding(6.dp))
    }
    if (menu) {
        SongActionSheet(
            song = song,
            favorite = song.id in actions.favoriteIds,
            onFavorite = { actions.onFavorite(song.id) },
            onAddToPlaylist = { actions.onAddToPlaylist(song.id) },
            onShare = { actions.onShare(song) },
            onDelete = { actions.onDelete(song) },
            onDismiss = { menu = false }
        )
    }
}

@Composable
fun PlaylistsScreen(playlists: Map<String, List<Song>>, onOpen: (String) -> Unit, onNew: () -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 16.dp + LocalFloatingInset.current),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { Text("Playlists", style = MaterialTheme.typography.headlineLarge) }
        item { PlaylistRow("New Playlist", "Create your own", Glyph.Plus, Modifier.entrance(0), onNew) }
        items(playlists.keys.toList(), key = { "playlist:$it" }) { name ->
            PlaylistRow(name, "${playlists[name]?.size ?: 0} tracks", Glyph.Disc, Modifier) { onOpen(name) }
        }
    }
}

@Composable
private fun PlaylistRow(title: String, subtitle: String, glyph: Glyph, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier
            .fillMaxWidth()
            .pressable(onClick = onClick)
            .softSurface(RoundedCornerShape(20.dp), 3.dp)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        HarmoniaIcon(glyph, null, size = 32.dp, brush = brandBrush())
        Column {
            Text(title)
            Text(subtitle, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
fun NewPlaylistDialog(onDismiss: () -> Unit, onCreate: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Playlist") },
        text = { OutlinedTextField(name, { name = it }, singleLine = true, label = { Text("Name") }) },
        confirmButton = {
            TextButton(onClick = { onCreate(name) }, enabled = name.isNotBlank()) { Text("Create") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
