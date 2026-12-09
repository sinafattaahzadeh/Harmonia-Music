package ir.sina.harmonia.ui

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.TextButton
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ir.sina.harmonia.data.Song
import ir.sina.harmonia.designsystem.component.Glyph
import ir.sina.harmonia.designsystem.component.HarmoniaIcon
import ir.sina.harmonia.designsystem.component.HarmoniaSheet
import ir.sina.harmonia.designsystem.component.TrackArt
import ir.sina.harmonia.designsystem.component.brandBrush
import ir.sina.harmonia.designsystem.component.pressable
import ir.sina.harmonia.designsystem.component.softSurface

@Composable
fun AddToPlaylistSheet(
    song: Song,
    playlists: Map<String, List<Song>>,
    onPick: (String) -> Unit,
    onCreate: (String) -> Unit,
    onDismiss: () -> Unit
) {
    HarmoniaSheet(onDismiss) { close ->
        var creating by remember { mutableStateOf(false) }
        var name by remember { mutableStateOf("") }
        Text("Add to playlist", style = MaterialTheme.typography.headlineSmall)
        Text(
            song.title,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (creating) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(20.dp),
                label = { Text("Playlist name") }
            )
            Button(
                onClick = {
                    onCreate(name)
                    close()
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Create and add") }
        } else {
            SheetRow(Glyph.Plus, "New playlist", "Create and add this song", true) { creating = true }
        }
        playlists.forEach { (playlist, songs) ->
            val added = songs.any { it.id == song.id }
            Row(
                Modifier
                    .fillMaxWidth()
                    .pressable {
                        if (!added) {
                            onPick(playlist)
                            close()
                        }
                    }
                    .softSurface(RoundedCornerShape(22.dp), 2.dp)
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TrackArt(songs.firstOrNull()?.artwork, RoundedCornerShape(14.dp), Modifier.size(48.dp), Glyph.Disc)
                Column(Modifier.weight(1f)) {
                    Text(playlist, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${songs.size} tracks",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                AnimatedContent(
                    targetState = added,
                    transitionSpec = { (scaleIn() + fadeIn()) togetherWith (scaleOut() + fadeOut()) },
                    label = "added"
                ) { isAdded ->
                    if (isAdded) HarmoniaIcon(Glyph.Check, "Added", brush = brandBrush())
                    else HarmoniaIcon(Glyph.Plus, "Add")
                }
            }
        }
    }
}

@Composable
fun SongActionSheet(
    song: Song,
    favorite: Boolean,
    onFavorite: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    HarmoniaSheet(onDismiss) { close ->
        var confirmDelete by remember { mutableStateOf(false) }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            TrackArt(song.artwork, RoundedCornerShape(18.dp), Modifier.size(64.dp))
            Column {
                Text(
                    song.title,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(song.artist, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
        SheetRow(
            if (favorite) Glyph.HeartFilled else Glyph.Heart,
            if (favorite) "Remove from favorites" else "Add to favorites",
            null,
            favorite
        ) {
            onFavorite()
            close()
        }
        SheetRow(Glyph.PlaylistAdd, "Add to playlist", null, false) {
            close()
            onAddToPlaylist()
        }
        SheetRow(Glyph.Share, "Share", null, false) {
            close()
            onShare()
        }
        SheetRow(Glyph.Trash, "Delete from device", "Removes the file permanently", false, danger = true) {
            confirmDelete = true
        }
        if (confirmDelete) {
            AlertDialog(
                onDismissRequest = { confirmDelete = false },
                title = { Text("Delete song?") },
                text = { Text("\"${song.title}\" will be removed from your device. This can't be undone.") },
                confirmButton = {
                    TextButton(onClick = {
                        confirmDelete = false
                        close()
                        onDelete()
                    }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                },
                dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } }
            )
        }
    }
}

@Composable
private fun SheetRow(
    glyph: Glyph,
    title: String,
    subtitle: String?,
    highlight: Boolean,
    danger: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .pressable(onClick = onClick)
            .softSurface(RoundedCornerShape(22.dp), 2.dp)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        HarmoniaIcon(
            glyph,
            null,
            tint = if (danger) MaterialTheme.colorScheme.error else LocalContentColor.current,
            brush = if (highlight) brandBrush() else null
        )
        Column {
            Text(title, color = if (danger) MaterialTheme.colorScheme.error else Color.Unspecified)
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

fun Context.shareSong(song: Song) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "audio/*"
        putExtra(Intent.EXTRA_STREAM, song.uri)
        putExtra(Intent.EXTRA_TITLE, song.title)
        clipData = ClipData.newRawUri(song.title, song.uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    startActivity(Intent.createChooser(send, song.title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}
