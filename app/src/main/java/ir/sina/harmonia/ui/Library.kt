package ir.sina.harmonia.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.IntSize
import ir.sina.harmonia.designsystem.component.LocalFloatingInset
import ir.sina.harmonia.designsystem.component.rememberScrollAware
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.sina.harmonia.data.Song
import ir.sina.harmonia.designsystem.component.Glyph
import ir.sina.harmonia.designsystem.component.HarmoniaIcon
import ir.sina.harmonia.designsystem.component.TrackArt
import ir.sina.harmonia.designsystem.component.brandBrush
import ir.sina.harmonia.designsystem.component.glassColor
import ir.sina.harmonia.designsystem.component.pressable
import ir.sina.harmonia.designsystem.component.softSurface
import kotlinx.coroutines.launch

private enum class LibraryTab(val label: String, val glyph: Glyph) {
    All("All", Glyph.Note),
    Albums("Albums", Glyph.Disc),
    Artists("Artists", Glyph.Person),
    Folders("Folders", Glyph.Folder)
}

@Composable
fun LibraryScreen(
    songs: List<Song>,
    actions: TrackActions,
    onSearch: () -> Unit,
    onShuffleAll: () -> Unit,
    menu: @Composable (dismiss: () -> Unit) -> Unit
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var showMenu by remember { mutableStateOf(false) }
    val scroll = rememberScrollAware()
    val collapsed = scroll.collapsed
    val titleSize by animateFloatAsState(
        if (collapsed) 22f else 34f,
        spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
        label = "titleSize"
    )
    val expandSpec = spring<IntSize>(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
    Column(Modifier.fillMaxSize().nestedScroll(scroll.connection)) {
        Row(
            Modifier.fillMaxWidth().padding(start = 22.dp, end = 12.dp, top = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("Songs", fontSize = titleSize.sp, fontWeight = FontWeight.Bold)
                AnimatedVisibility(
                    visible = !collapsed,
                    enter = expandVertically(expandSpec) + fadeIn(),
                    exit = shrinkVertically(expandSpec) + fadeOut()
                ) {
                    Text(
                        "${songs.size} songs  •  ${totalDuration(songs)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            AnimatedVisibility(visible = collapsed, enter = scaleIn(spring(0.6f)) + fadeIn(), exit = scaleOut() + fadeOut()) {
                HarmoniaIcon(Glyph.Search, "Search", Modifier.pressable(onClick = onSearch).padding(10.dp), size = 24.dp)
            }
            Box {
                HarmoniaIcon(Glyph.More, "More", Modifier.pressable { showMenu = true }.padding(10.dp), size = 24.dp)
                androidx.compose.material3.DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false },
                    shape = RoundedCornerShape(24.dp)
                ) { menu { showMenu = false } }
            }
        }
        AnimatedVisibility(
            visible = !collapsed,
            enter = expandVertically(expandSpec) + fadeIn(),
            exit = shrinkVertically(expandSpec) + fadeOut()
        ) {
            Column {
                Row(
                    Modifier
                        .padding(horizontal = 18.dp, vertical = 10.dp)
                        .fillMaxWidth()
                        .pressable(onClick = onSearch)
                        .softSurface(CircleShape, 2.dp)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HarmoniaIcon(Glyph.Search, null, size = 20.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Search songs & artists", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(
                    Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LibraryTab.entries.forEachIndexed { index, item ->
                        TabChip(item, tab == index) { tab = index }
                    }
                }
            }
        }
        AnimatedContent(
            targetState = tab,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "libraryTab",
            modifier = Modifier.weight(1f)
        ) { current ->
            when (LibraryTab.entries[current]) {
                LibraryTab.All -> AllSongs(songs, actions, onShuffleAll)
                LibraryTab.Albums -> Groups(
                    songs.groupBy { it.album.ifBlank { "Unknown album" } }, Glyph.Disc, actions
                )
                LibraryTab.Artists -> Groups(
                    songs.groupBy { it.artist.ifBlank { "Unknown artist" } }, Glyph.Person, actions
                )
                LibraryTab.Folders -> Groups(
                    songs.groupBy { it.folder.ifBlank { "Internal storage" } }, Glyph.Folder, actions
                )
            }
        }
    }
}

@Composable
private fun TabChip(tab: LibraryTab, selected: Boolean, onClick: () -> Unit) {
    val background by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else glassColor(),
        label = "chipBg"
    )
    val content by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        label = "chipFg"
    )
    Row(
        Modifier
            .pressable(onClick = onClick)
            .clip(RoundedCornerShape(22.dp))
            .background(background)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HarmoniaIcon(tab.glyph, null, size = 22.dp, tint = content)
        Text(tab.label, color = content, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun AllSongs(songs: List<Song>, actions: TrackActions, onShuffleAll: () -> Unit) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val letters = remember(songs) { songs.map { it.letter() } }
    val firstIndex = remember(songs) {
        val map = linkedMapOf<Char, Int>()
        letters.forEachIndexed { index, c -> if (c !in map) map[c] = index }
        map
    }
    val current by remember(letters) {
        derivedStateOf { letters.getOrNull(listState.firstVisibleItemIndex) }
    }
    Column(Modifier.fillMaxSize()) {
        PlayAllRow(
            onPlay = { if (songs.isNotEmpty()) actions.onPlay(songs, 0) },
            onShuffle = onShuffleAll
        )
        Box(Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 10.dp, end = 44.dp, top = 6.dp, bottom = 16.dp + LocalFloatingInset.current),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                itemsIndexed(songs, key = { _, song -> song.id }) { index, song ->
                    SongRow(song, actions, Modifier.animateItem()) { actions.onPlay(songs, index) }
                }
            }
            AlphabetIndex(
                available = firstIndex.keys,
                current = current,
                onPick = { letter -> firstIndex[letter]?.let { scope.launch { listState.scrollToItem(it) } } },
                modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(0.88f).padding(end = 6.dp)
            )
        }
    }
}

@Composable
private fun PlayAllRow(onPlay: () -> Unit, onShuffle: () -> Unit) {
    Row(
        Modifier
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .fillMaxWidth()
            .softSurface(RoundedCornerShape(26.dp), 3.dp)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            Modifier.weight(1f).pressable(onClick = onPlay),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(Modifier.size(46.dp).clip(CircleShape).background(brandBrush()), contentAlignment = Alignment.Center) {
                HarmoniaIcon(Glyph.Play, "Play all", tint = MaterialTheme.colorScheme.onPrimary)
            }
            Text("Play All", style = MaterialTheme.typography.titleMedium)
        }
        Box(
            Modifier
                .pressable(onClick = onShuffle)
                .size(46.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) { HarmoniaIcon(Glyph.Shuffle, "Shuffle all") }
    }
}

@Composable
private fun AlphabetIndex(
    available: Set<Char>,
    current: Char?,
    onPick: (Char) -> Unit,
    modifier: Modifier
) {
    val alphabet = remember { listOf('#') + ('A'..'Z').toList() }
    var height by remember { mutableIntStateOf(1) }
    fun pick(y: Float) {
        val index = (y / height * alphabet.size).toInt().coerceIn(0, alphabet.lastIndex)
        val letter = alphabet.drop(index).firstOrNull { it in available }
            ?: alphabet.take(index).lastOrNull { it in available }
        if (letter != null) onPick(letter)
    }
    Column(
        modifier
            .clip(RoundedCornerShape(20.dp))
            .background(glassColor())
            .onSizeChanged { height = it.height.coerceAtLeast(1) }
            .pointerInput(available) { detectTapGestures { pick(it.y) } }
            .pointerInput(available) { detectVerticalDragGestures { change, _ -> pick(change.position.y) } }
            .padding(horizontal = 3.dp),
        verticalArrangement = Arrangement.SpaceEvenly,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        alphabet.forEach { letter ->
            val selected = letter == current
            val background by animateColorAsState(
                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else androidx.compose.ui.graphics.Color.Transparent,
                label = "letterBg"
            )
            Box(Modifier.size(22.dp).clip(CircleShape).background(background), contentAlignment = Alignment.Center) {
                Text(
                    letter.toString(),
                    fontSize = 11.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = when {
                        selected -> MaterialTheme.colorScheme.primary
                        letter in available -> MaterialTheme.colorScheme.onSurfaceVariant
                        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                    }
                )
            }
        }
    }
}

@Composable
private fun Groups(groups: Map<String, List<Song>>, glyph: Glyph, actions: TrackActions) {
    val sorted = remember(groups) { groups.toList().sortedBy { it.first.lowercase() } }
    var expanded by rememberSaveable { mutableStateOf<String?>(null) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 6.dp, bottom = 6.dp + LocalFloatingInset.current),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        sorted.forEach { (name, list) ->
            item(key = "group:$name") {
                val open = expanded == name
                Row(
                    Modifier
                        .animateItem()
                        .fillMaxWidth()
                        .pressable { expanded = if (open) null else name }
                        .clip(RoundedCornerShape(24.dp))
                        .background(if (open) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f) else androidx.compose.ui.graphics.Color.Transparent)
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    TrackArt(list.first().artwork, RoundedCornerShape(18.dp), Modifier.size(56.dp), glyph)
                    Column(Modifier.weight(1f)) {
                        Text(name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "${list.size} songs",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    HarmoniaIcon(if (open) Glyph.Down else Glyph.Chevron, null, size = 22.dp)
                }
            }
            if (expanded == name) {
                itemsIndexed(list, key = { _, song -> "group:$name:${song.id}" }) { index, song ->
                    Box(Modifier.padding(start = 20.dp)) {
                        SongRow(song, actions, Modifier.animateItem()) { actions.onPlay(list, index) }
                    }
                }
            }
        }
    }
}

private fun Song.letter(): Char {
    val c = title.trim().firstOrNull()?.uppercaseChar() ?: '#'
    return if (c in 'A'..'Z') c else '#'
}

private fun totalDuration(songs: List<Song>): String {
    val minutes = songs.sumOf { it.durationMs } / 60_000
    val hours = minutes / 60
    return if (hours > 0) "${hours}h ${minutes % 60}m" else "${minutes}m"
}
