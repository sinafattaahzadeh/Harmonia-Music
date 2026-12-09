package ir.sina.harmonia.ui

import android.net.Uri
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ir.sina.harmonia.data.Song
import ir.sina.harmonia.data.spotify.SpotifyArtist
import ir.sina.harmonia.data.spotify.SpotifySearchState
import ir.sina.harmonia.data.spotify.SpotifyTrack
import ir.sina.harmonia.designsystem.component.Glyph
import ir.sina.harmonia.designsystem.component.HarmoniaIcon
import ir.sina.harmonia.designsystem.component.LocalFloatingInset
import ir.sina.harmonia.designsystem.component.TrackArt
import ir.sina.harmonia.designsystem.component.brandBrush
import ir.sina.harmonia.designsystem.component.entrance
import ir.sina.harmonia.designsystem.component.glassColor
import ir.sina.harmonia.designsystem.component.pressable
import ir.sina.harmonia.designsystem.component.softSurface
import kotlinx.coroutines.delay

data class SearchActions(
    val onCommit: (String) -> Unit,
    val onRemoveHistory: (String) -> Unit,
    val onClearHistory: () -> Unit,
    val onRemote: (String) -> Unit,
    val onOpenUrl: (String) -> Unit,
    val onPlaySpotify: (SpotifyTrack) -> Unit,
    val onConnectSpotify: () -> Unit
)

/** Dedicated search page: history, your artists, results from this device and from Spotify. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchTab(
    songs: List<Song>,
    history: List<String>,
    spotify: SpotifySearchState,
    spotifyConnected: Boolean,
    online: Boolean,
    actions: TrackActions,
    search: SearchActions
) {
    var query by rememberSaveable { mutableStateOf("") }
    val focus = LocalFocusManager.current
    val term = query.trim()
    val local = remember(term, songs) {
        if (term.isEmpty()) {
            emptyList()
        } else {
            songs.filter {
                it.title.contains(term, true) || it.artist.contains(term, true) || it.album.contains(term, true)
            }.take(40)
        }
    }
    val topArtists = remember(songs) {
        songs.map { it.artist }.filter { it.isNotBlank() }
            .groupingBy { it }.eachCount().entries
            .sortedByDescending { it.value }.take(8).map { it.key }
    }

    // Debounced online search
    LaunchedEffect(term, spotifyConnected, online) {
        if (term.length >= 2 && spotifyConnected && online) {
            delay(450)
            search.onRemote(term)
        } else {
            search.onRemote("")
        }
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        Column(
            Modifier.padding(horizontal = 18.dp).padding(top = 12.dp, bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Search", style = MaterialTheme.typography.headlineLarge)
            SearchField(
                query = query,
                onChange = { query = it },
                onSearch = {
                    search.onCommit(query)
                    focus.clearFocus()
                }
            )
        }
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 16.dp + LocalFloatingInset.current),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (term.isEmpty()) {
                if (history.isNotEmpty()) {
                    item(key = "history-header") {
                        Row(
                            Modifier.fillMaxWidth().animateItem().padding(start = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SectionLabel("Recent", Modifier.weight(1f))
                            TextButton(onClick = search.onClearHistory) { Text("Clear") }
                        }
                    }
                    items(history, key = { "h:$it" }) { entry ->
                        HistoryRow(
                            text = entry,
                            modifier = Modifier.animateItem(),
                            onClick = { query = entry },
                            onRemove = { search.onRemoveHistory(entry) }
                        )
                    }
                }
                if (topArtists.isNotEmpty()) {
                    item(key = "artists-header") { SectionLabel("Your artists", Modifier.animateItem().padding(start = 8.dp, top = 12.dp)) }
                    item(key = "artists") {
                        FlowRow(
                            Modifier.animateItem().padding(horizontal = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            topArtists.forEach { artist -> Chip(artist) { query = artist } }
                        }
                    }
                }
                if (history.isEmpty() && topArtists.isEmpty()) {
                    item(key = "hint") { Note("Search your songs, albums and artists.") }
                }
                if (!spotifyConnected) {
                    item(key = "spotify-promo") {
                        Row(
                            Modifier
                                .animateItem()
                                .padding(top = 16.dp, start = 4.dp, end = 4.dp)
                                .fillMaxWidth()
                                .pressable(onClick = search.onConnectSpotify)
                                .softSurface(RoundedCornerShape(22.dp), 2.dp)
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            HarmoniaIcon(Glyph.Globe, null, size = 30.dp, brush = brandBrush())
                            Column(Modifier.weight(1f)) {
                                Text("Search Spotify too", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Connect your account to find songs online.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            HarmoniaIcon(Glyph.Chevron, null, size = 20.dp)
                        }
                    }
                }
            } else {
                if (local.isNotEmpty()) {
                    item(key = "local-header") { SectionLabel("On this device", Modifier.animateItem().padding(start = 8.dp, top = 4.dp)) }
                    itemsIndexed(local, key = { _, song -> "song:${song.id}" }) { index, song ->
                        SongRow(song, actions, Modifier.animateItem()) {
                            search.onCommit(term)
                            actions.onPlay(local, index)
                        }
                    }
                }
                if (spotifyConnected) {
                    item(key = "spotify-header") {
                        Row(
                            Modifier.fillMaxWidth().animateItem().padding(start = 8.dp, top = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SectionLabel("On Spotify")
                            if (spotify.loading) CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
                        }
                    }
                    when {
                        !online -> item(key = "offline") { Note("You're offline. Spotify results need internet.") }
                        spotify.error != null -> item(key = "sp-error") { Note(spotify.error) }
                        else -> {
                            items(spotify.artists, key = { "spa:${it.id}" }) { artist ->
                                SpotifyRow(
                                    title = artist.name,
                                    subtitle = "Artist",
                                    imageUrl = artist.imageUrl,
                                    round = true,
                                    modifier = Modifier.animateItem()
                                ) { search.onOpenUrl(artist.url) }
                            }
                            items(spotify.tracks, key = { "spt:${it.id}" }) { track ->
                                SpotifyRow(
                                    title = track.name,
                                    subtitle = track.artist,
                                    imageUrl = track.imageUrl,
                                    round = false,
                                    modifier = Modifier.animateItem(),
                                    trailingGlyph = Glyph.Play
                                ) {
                                    search.onCommit(term)
                                    search.onPlaySpotify(track)
                                }
                            }
                        }
                    }
                }
                val nothing = local.isEmpty() && !spotify.loading &&
                    (!spotifyConnected || !online || (spotify.tracks.isEmpty() && spotify.artists.isEmpty()))
                if (nothing) item(key = "empty") { Note("No results for \"$term\"") }
            }
        }
    }
}

@Composable
private fun SearchField(query: String, onChange: (String) -> Unit, onSearch: () -> Unit) {
    val requester = remember { FocusRequester() }
    TextField(
        value = query,
        onValueChange = onChange,
        modifier = Modifier.fillMaxWidth().focusRequester(requester),
        placeholder = { Text("Songs, albums, artists") },
        singleLine = true,
        shape = CircleShape,
        leadingIcon = {
            HarmoniaIcon(Glyph.Search, null, size = 20.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                HarmoniaIcon(Glyph.Close, "Clear", Modifier.pressable { onChange("") }.padding(8.dp), size = 18.dp)
            }
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSearch() }),
        colors = TextFieldDefaults.colors(
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
            focusedContainerColor = glassColor(),
            unfocusedContainerColor = glassColor()
        )
    )
}

@Composable
private fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        modifier = modifier,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun Note(text: String?) {
    Text(
        text.orEmpty(),
        Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 14.dp),
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun Chip(text: String, onClick: () -> Unit) {
    Text(
        text,
        modifier = Modifier
            .pressable(onClick = onClick)
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
            .padding(horizontal = 14.dp, vertical = 9.dp),
        color = MaterialTheme.colorScheme.primary,
        style = MaterialTheme.typography.titleMedium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun HistoryRow(text: String, modifier: Modifier, onClick: () -> Unit, onRemove: () -> Unit) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .pressable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HarmoniaIcon(Glyph.Clock, null, size = 20.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text, Modifier.weight(1f).padding(vertical = 10.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
        HarmoniaIcon(
            Glyph.Close,
            "Remove",
            Modifier.pressable(onClick = onRemove).padding(8.dp),
            size = 16.dp,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
internal fun SpotifyRow(
    title: String,
    subtitle: String,
    imageUrl: String?,
    round: Boolean,
    modifier: Modifier = Modifier,
    trailingGlyph: Glyph = Glyph.External,
    onClick: () -> Unit
) {
    Row(
        modifier
            .fillMaxWidth()
            .pressable(onClick = onClick)
            .clip(RoundedCornerShape(24.dp))
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        TrackArt(
            imageUrl?.let(Uri::parse),
            if (round) CircleShape else RoundedCornerShape(16.dp),
            Modifier.size(52.dp),
            if (round) Glyph.Person else Glyph.Note
        )
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        HarmoniaIcon(trailingGlyph, if (trailingGlyph == Glyph.Play) "Play" else "Open in Spotify", size = 18.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
