package ir.sina.harmonia.ui

import androidx.compose.animation.core.animateFloat
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ir.sina.harmonia.designsystem.component.Glyph
import ir.sina.harmonia.designsystem.component.HarmoniaIcon
import ir.sina.harmonia.designsystem.component.LocalFloatingInset
import ir.sina.harmonia.designsystem.component.HarmoniaSheet
import ir.sina.harmonia.designsystem.component.TrackArt
import ir.sina.harmonia.designsystem.component.brandBrush
import ir.sina.harmonia.designsystem.component.entrance
import ir.sina.harmonia.designsystem.component.pressable
import ir.sina.harmonia.designsystem.component.softSurface
import ir.sina.harmonia.designsystem.theme.ColorPresets
import ir.sina.harmonia.designsystem.theme.Profile
import ir.sina.harmonia.designsystem.theme.contentColorOn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class ProfileStats(val songs: Int, val favorites: Int, val playlists: Int, val plays: Int)

data class ProfileLinks(
    val onAppearance: () -> Unit,
    val onPlayerSettings: () -> Unit,
    val onFavorites: () -> Unit,
    val onPlaylists: () -> Unit,
    val onRescan: () -> Unit,
    val onPermissions: () -> Unit
)

@Composable
fun ProfileScreen(
    profile: Profile,
    stats: ProfileStats,
    links: ProfileLinks,
    onSave: (Profile) -> Unit
) {
    var editing by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Me", style = MaterialTheme.typography.headlineLarge)
        Header(profile, { editing = true }, Modifier.entrance(0))
        Row(Modifier.fillMaxWidth().entrance(1), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Stat("Songs", stats.songs, Modifier.weight(1f))
            Stat("Liked", stats.favorites, Modifier.weight(1f))
            Stat("Playlists", stats.playlists, Modifier.weight(1f))
            Stat("Plays", stats.plays, Modifier.weight(1f))
        }
        Column(Modifier.entrance(2), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            MenuRow(Glyph.Palette, "Appearance", "Theme, accent color, surfaces", links.onAppearance)
            MenuRow(Glyph.Mic, "Player & Podcast", "Skip seconds, speed, background, rhythm", links.onPlayerSettings)
            MenuRow(Glyph.Heart, "Favorites", "Songs you liked", links.onFavorites)
            MenuRow(Glyph.Disc, "Playlists", "Your collections", links.onPlaylists)
            MenuRow(Glyph.Shield, "Privacy & permissions", "What Harmonia can access, and why", links.onPermissions)
            MenuRow(Glyph.Refresh, "Rescan library", "Look for new songs", links.onRescan)
        }
        androidx.compose.foundation.layout.Spacer(Modifier.size(LocalFloatingInset.current))
    }
    if (editing) {
        EditProfileSheet(profile, onSave, onDismiss = { editing = false })
    }
}

@Composable
private fun Header(profile: Profile, onEdit: () -> Unit, modifier: Modifier) {
    val base = Color(profile.color)
    val end = lerp(base, MaterialTheme.colorScheme.tertiary, 0.55f)
    val onColor = contentColorOn(base)
    Box(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(32.dp))
            .background(Brush.linearGradient(listOf(base, end)))
            .drawBehind {
                drawCircle(Color.White.copy(alpha = 0.14f), radius = size.width * 0.42f, center = Offset(size.width * 0.95f, 0f))
                drawCircle(Color.White.copy(alpha = 0.1f), radius = size.width * 0.3f, center = Offset(0f, size.height))
            }
            .padding(vertical = 26.dp, horizontal = 20.dp)
    ) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Avatar(profile.avatar, onEdit)
            Text(profile.name, style = MaterialTheme.typography.headlineSmall, color = onColor, fontWeight = FontWeight.Bold)
            if (profile.bio.isNotBlank()) {
                Text(profile.bio, color = onColor.copy(alpha = 0.85f), textAlign = TextAlign.Center)
            }
            Row(
                Modifier
                    .pressable(onClick = onEdit)
                    .clip(RoundedCornerShape(22.dp))
                    .background(onColor.copy(alpha = 0.18f))
                    .padding(horizontal = 16.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HarmoniaIcon(Glyph.Edit, null, size = 18.dp, tint = onColor)
                Text("Edit profile", color = onColor, style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun Avatar(avatar: String?, onClick: () -> Unit) {
    val angle = rememberInfiniteTransition(label = "ring").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(30000, easing = LinearEasing), RepeatMode.Restart),
        label = "ringAngle"
    )
    Box(
        Modifier
            .size(110.dp)
            .pressable(onClick = onClick)
            .drawBehind {
                rotate(angle.value) {
                    drawCircle(
                        Brush.sweepGradient(listOf(Color.White, Color.White.copy(alpha = 0.1f), Color.White)),
                        style = Stroke(width = 4.dp.toPx())
                    )
                }
            },
        contentAlignment = Alignment.Center
    ) {
        TrackArt(avatar?.let(Uri::parse), CircleShape, Modifier.size(96.dp), Glyph.Person)
    }
}

@Composable
private fun Stat(label: String, value: Int, modifier: Modifier) {
    val shown by animateIntAsState(value, tween(900), label = "stat")
    Column(
        modifier.softSurface(RoundedCornerShape(24.dp), 3.dp).padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("$shown", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun MenuRow(glyph: Glyph, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .pressable(onClick = onClick)
            .softSurface(RoundedCornerShape(26.dp), 3.dp)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        HarmoniaIcon(glyph, null, size = 28.dp, brush = brandBrush())
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        HarmoniaIcon(Glyph.Chevron, null, size = 20.dp)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditProfileSheet(profile: Profile, onSave: (Profile) -> Unit, onDismiss: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    var draft by remember { mutableStateOf(profile) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = withContext(Dispatchers.IO) { copyAvatar(context, uri) }
                if (saved != null) draft = draft.copy(avatar = saved)
            }
        }
    }
    HarmoniaSheet(onDismiss) { close ->
        Text("Edit profile", style = MaterialTheme.typography.headlineSmall)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            TrackArt(draft.avatar?.let(Uri::parse), CircleShape, Modifier.size(72.dp), Glyph.Person)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Button(onClick = {
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }) {
                    HarmoniaIcon(Glyph.Camera, null, size = 18.dp, tint = MaterialTheme.colorScheme.onPrimary)
                    Text("  Change photo")
                }
                if (draft.avatar != null) {
                    TextButton(onClick = { draft = draft.copy(avatar = null) }) { Text("Remove photo") }
                }
            }
        }
        OutlinedTextField(
            value = draft.name,
            onValueChange = { draft = draft.copy(name = it.take(30)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(20.dp),
            label = { Text("Name") }
        )
        OutlinedTextField(
            value = draft.bio,
            onValueChange = { draft = draft.copy(bio = it.take(80)) },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            label = { Text("Bio") }
        )
        Text("Profile color", style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ColorPresets.forEach { value ->
                val ring = if (value == draft.color) MaterialTheme.colorScheme.onSurface else Color.Transparent
                Box(
                    Modifier
                        .size(40.dp)
                        .border(2.dp, ring, CircleShape)
                        .pressable { draft = draft.copy(color = value) }
                        .background(Color(value), CircleShape)
                )
            }
        }
        Button(
            onClick = {
                onSave(draft.copy(name = draft.name.trim().ifEmpty { "Music Lover" }))
                close()
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Save") }
    }
}

private fun copyAvatar(context: Context, source: Uri): String? = try {
    context.filesDir.listFiles { file -> file.name.startsWith("avatar_") }?.forEach { it.delete() }
    val target = File(context.filesDir, "avatar_${System.currentTimeMillis()}.jpg")
    context.contentResolver.openInputStream(source)?.use { input ->
        target.outputStream().use { output -> input.copyTo(output) }
    }
    if (target.length() > 0) Uri.fromFile(target).toString() else null
} catch (_: Exception) {
    null
}
