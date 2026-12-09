package ir.sina.harmonia.ui

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ir.sina.harmonia.data.spotify.SpotifyHome
import ir.sina.harmonia.data.spotify.SpotifyPlayerUi
import ir.sina.harmonia.data.spotify.SpotifyTrack
import ir.sina.harmonia.data.spotify.SpotifySession
import ir.sina.harmonia.designsystem.component.Glyph
import ir.sina.harmonia.designsystem.component.HarmoniaIcon
import ir.sina.harmonia.designsystem.component.LocalFloatingInset
import ir.sina.harmonia.designsystem.component.TrackArt
import ir.sina.harmonia.designsystem.component.brandBrush
import ir.sina.harmonia.designsystem.component.entrance
import ir.sina.harmonia.designsystem.component.pressable
import ir.sina.harmonia.designsystem.component.softSurface
import kotlinx.coroutines.delay

data class SpotifyActions(
    val onConnect: () -> Unit,
    val onDisconnect: () -> Unit,
    val onRefresh: () -> Unit,
    val onRefreshPlayback: () -> Unit,
    val onOpen: (String) -> Unit,
    val onPlay: (SpotifyTrack) -> Unit,
    val onTogglePlayback: () -> Unit,
    val onPrevious: () -> Unit,
    val onNext: () -> Unit
)

/** Online tab: connect Spotify, then browse your profile, top tracks and playlists. */
@Composable
fun SpotifyScreen(
    session: SpotifySession,
    home: SpotifyHome,
    player: SpotifyPlayerUi,
    configured: Boolean,
    online: Boolean,
    actions: SpotifyActions
) {
    LaunchedEffect(session) {
        if (session is SpotifySession.Connected) {
            while (true) {
                delay(8_000)
                actions.onRefreshPlayback()
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 16.dp + LocalFloatingInset.current),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Text("Online", style = MaterialTheme.typography.headlineLarge) }
        if (!online) {
            item {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f))
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HarmoniaIcon(Glyph.Offline, null, size = 20.dp)
                    Text("You're offline. Your local music still works.")
                }
            }
        }
        if (session !is SpotifySession.Connected) {
            item { ConnectCard(session, configured, actions) }
        } else {
            item { ProfileCard(home, actions) }
            item { SpotifyPlayerCard(player, actions) }
            if (home.error != null) item { Text(home.error, color = MaterialTheme.colorScheme.error) }
            if (home.topTracks.isNotEmpty()) {
                item { Header("Top tracks this month") }
                items(home.topTracks, key = { "top:${it.id}" }) { track ->
                    SpotifyRow(track.name, track.artist, track.imageUrl, false, Modifier.animateItem(), trailingGlyph = Glyph.Play) {
                        actions.onPlay(track)
                    }
                }
            }
            if (home.playlists.isNotEmpty()) {
                item { Header("Your playlists") }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(home.playlists, key = { "pl:${it.id}" }) { playlist ->
                            Column(
                                Modifier.width(132.dp).animateItem().pressable { actions.onOpen(playlist.url) },
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                TrackArt(
                                    playlist.imageUrl?.let(Uri::parse),
                                    RoundedCornerShape(20.dp),
                                    Modifier.size(132.dp),
                                    Glyph.Disc
                                )
                                Text(playlist.name, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
                                if (playlist.tracks > 0) {
                                    Text(
                                        "${playlist.tracks} tracks",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
            if (home.loading) {
                item { Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp) } }
            }
            item {
                Text(
                    "Tap any Spotify track to play it on your active Spotify Connect device. Premium is required for playback control.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                )
            }
        }
    }
}


@Composable
private fun SpotifyPlayerCard(player: SpotifyPlayerUi, actions: SpotifyActions) {
    val playback = player.playback
    Column(
        Modifier
            .fillMaxWidth()
            .animateContentSize()
            .softSurface(RoundedCornerShape(28.dp), 4.dp)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("SPOTIFY CONNECT", style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                Text("Now playing", style = MaterialTheme.typography.titleLarge)
            }
            HarmoniaIcon(Glyph.Refresh, "Refresh playback", Modifier.pressable(onClick = actions.onRefreshPlayback).padding(8.dp))
        }
        if (playback != null) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                TrackArt(playback.imageUrl?.let(Uri::parse), RoundedCornerShape(18.dp), Modifier.size(76.dp), Glyph.Disc)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(playback.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(playback.artist, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(playback.deviceName.ifBlank { "Spotify device" }, style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary, maxLines = 1)
                }
            }
            androidx.compose.material3.LinearProgressIndicator(
                progress = { if (playback.durationMs > 0) (playback.progressMs.toFloat() / playback.durationMs).coerceIn(0f, 1f) else 0f },
                modifier = Modifier.fillMaxWidth().clip(CircleShape),
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        } else {
            Text(
                player.error ?: "Start Spotify on a device to see and control playback here.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium
            )
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            HarmoniaIcon(Glyph.Previous, "Previous track", Modifier.pressable(onClick = actions.onPrevious).padding(12.dp), size = 25.dp)
            Box(
                Modifier.size(54.dp).clip(CircleShape).background(brandBrush()).pressable(onClick = actions.onTogglePlayback),
                contentAlignment = Alignment.Center
            ) {
                if (player.loading) CircularProgressIndicator(Modifier.size(23.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                else HarmoniaIcon(
                    if (playback?.isPlaying == true) Glyph.Pause else Glyph.Play,
                    if (playback?.isPlaying == true) "Pause Spotify" else "Resume Spotify",
                    size = 25.dp,
                    tint = MaterialTheme.colorScheme.onPrimary
                )
            }
            HarmoniaIcon(Glyph.Next, "Next track", Modifier.pressable(onClick = actions.onNext).padding(12.dp), size = 25.dp)
        }
        if (player.error != null && playback != null) {
            Text(player.error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
        }
        Text(
            "Playback runs on your active Spotify Connect device. Premium is required. If you connected before playback permissions were added, disconnect and reconnect Spotify.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun Header(text: String) {
    Text(text, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 6.dp))
}

@Composable
private fun ConnectCard(session: SpotifySession, configured: Boolean, actions: SpotifyActions) {
    Column(
        Modifier
            .fillMaxWidth()
            .entrance(0)
            .softSurface(RoundedCornerShape(28.dp), 4.dp)
            .padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(Modifier.size(72.dp).clip(CircleShape).background(brandBrush()), contentAlignment = Alignment.Center) {
            HarmoniaIcon(Glyph.Globe, null, size = 36.dp, tint = MaterialTheme.colorScheme.onPrimary)
        }
        Text("Connect Spotify", style = MaterialTheme.typography.headlineSmall)
        Text(
            "See your top tracks and playlists, and search Spotify from the search page. " +
                "You sign in on Spotify's own page; Harmonia never sees your password.",
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        when {
            !configured -> Text(
                "Spotify isn't set up in this build yet. Add SPOTIFY_CLIENT_ID to gradle.properties and rebuild.",
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium
            )
            session is SpotifySession.Connecting -> CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 3.dp)
            else -> Button(onClick = actions.onConnect, modifier = Modifier.fillMaxWidth()) { Text("Connect") }
        }
        if (session is SpotifySession.Failed) {
            Text(session.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun ProfileCard(home: SpotifyHome, actions: SpotifyActions) {
    Row(
        Modifier
            .fillMaxWidth()
            .entrance(0)
            .softSurface(RoundedCornerShape(26.dp), 3.dp)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        TrackArt(home.profile?.imageUrl?.let(Uri::parse), CircleShape, Modifier.size(60.dp), Glyph.Person)
        Column(Modifier.weight(1f)) {
            Text(home.profile?.name ?: "Spotify", style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("Connected", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyMedium)
        }
        HarmoniaIcon(Glyph.Refresh, "Refresh", Modifier.pressable(onClick = actions.onRefresh).padding(8.dp))
        OutlinedButton(onClick = actions.onDisconnect) { Text("Disconnect") }
    }
}
