package ir.sina.harmonia.data

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlin.math.ln
import kotlin.random.Random

data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val uri: Uri,
    val artwork: Uri,
    val addedAt: Long,
    val album: String = "",
    val durationMs: Long = 0L,
    val folder: String = ""
)

data class PlayEvent(val id: Long, val time: Long)

data class UserData(
    val favorites: Set<Long> = emptySet(),
    val history: List<PlayEvent> = emptyList(),
    val playlists: Map<String, Set<Long>> = emptyMap(),
    val followed: Set<String> = emptySet(),
    val bookmarks: Map<Long, List<Long>> = emptyMap()
)

class MediaStoreRepository(private val context: Context) {
    suspend fun load(): List<Song> = withContext(Dispatchers.IO) {
        try {
            query()
        } catch (_: SecurityException) {
            emptyList()
        }
    }

    private fun query(): List<Song> {
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val albumArt = Uri.parse("content://media/external/audio/albumart")
        val modern = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
        @Suppress("DEPRECATION")
        val folderColumn = if (modern) MediaStore.Audio.Media.RELATIVE_PATH else MediaStore.Audio.Media.DATA
        val columns = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            folderColumn
        )
        val songs = mutableListOf<Song>()
        context.contentResolver.query(
            collection, columns, "${MediaStore.Audio.Media.IS_MUSIC} != 0", null, null
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getLong(0)
                songs += Song(
                    id = id,
                    title = cursor.getString(1).orEmpty(),
                    artist = cursor.getString(2).orEmpty(),
                    uri = ContentUris.withAppendedId(collection, id),
                    artwork = ContentUris.withAppendedId(albumArt, cursor.getLong(3)),
                    addedAt = cursor.getLong(4) * 1000,
                    album = cursor.getString(5).orEmpty(),
                    durationMs = cursor.getLong(6),
                    folder = folderName(cursor.getString(7).orEmpty(), modern)
                )
            }
        }
        return songs
    }

    private fun folderName(raw: String, modern: Boolean): String {
        val trimmed = raw.trimEnd('/')
        val dir = if (modern) trimmed else trimmed.substringBeforeLast('/')
        return dir.substringAfterLast('/')
    }
}

private val Context.libraryStore by preferencesDataStore(name = "library")

class LibraryStore(private val context: Context) {
    private val favorites = stringSetPreferencesKey("favorites")
    private val history = stringPreferencesKey("history")
    private val playlistNames = stringSetPreferencesKey("playlists")
    private val followed = stringSetPreferencesKey("followed")
    private val bookmarks = stringSetPreferencesKey("bookmarks")
    private val searchHistory = stringPreferencesKey("search_history")

    val searches: Flow<List<String>> = context.libraryStore.data.map { prefs ->
        prefs[searchHistory].orEmpty().split("\n").filter { it.isNotBlank() }
    }

    suspend fun addSearch(query: String) {
        val clean = query.trim().replace("\n", " ")
        if (clean.length < 2) return
        context.libraryStore.edit { prefs ->
            val current = prefs[searchHistory].orEmpty().split("\n").filter { it.isNotBlank() }
            val next = (listOf(clean) + current.filterNot { it.equals(clean, ignoreCase = true) }).take(12)
            prefs[searchHistory] = next.joinToString("\n")
        }
    }

    suspend fun removeSearch(query: String) {
        context.libraryStore.edit { prefs ->
            val current = prefs[searchHistory].orEmpty().split("\n").filter { it.isNotBlank() }
            prefs[searchHistory] = current.filterNot { it == query }.joinToString("\n")
        }
    }

    suspend fun clearSearches() {
        context.libraryStore.edit { it.remove(searchHistory) }
    }

    /** Drops every trace of a song that was deleted from the device. */
    suspend fun forget(id: Long) {
        val key = id.toString()
        context.libraryStore.edit { prefs ->
            prefs[favorites] = prefs[favorites].orEmpty() - key
            prefs[bookmarks] = prefs[bookmarks].orEmpty().filterNot { it.substringBefore(":") == key }.toSet()
            prefs[playlistNames].orEmpty().forEach { name ->
                prefs[playlistKey(name)] = prefs[playlistKey(name)].orEmpty() - key
            }
            prefs[history] = parseHistory(prefs[history]).filter { it.id != id }
                .joinToString(",") { "${it.id}:${it.time}" }
        }
    }

    private fun playlistKey(name: String) = stringSetPreferencesKey("playlist_$name")

    val data: Flow<UserData> = context.libraryStore.data.map { it.toUserData() }

    private fun Preferences.toUserData() = UserData(
        favorites = this[favorites].toIds(),
        history = parseHistory(this[history]),
        playlists = this[playlistNames].orEmpty().sorted().associateWith { this[playlistKey(it)].toIds() },
        followed = this[followed].orEmpty(),
        bookmarks = this[bookmarks].orEmpty().mapNotNull { entry ->
            val id = entry.substringBefore(":").toLongOrNull()
            val ms = entry.substringAfter(":", "").toLongOrNull()
            if (id != null && ms != null) id to ms else null
        }.groupBy({ it.first }, { it.second })
    )

    private fun Set<String>?.toIds(): Set<Long> = orEmpty().mapNotNull { it.toLongOrNull() }.toSet()

    private fun parseHistory(raw: String?): List<PlayEvent> = raw.orEmpty()
        .split(",")
        .mapNotNull { entry ->
            val id = entry.substringBefore(":").toLongOrNull()
            val time = entry.substringAfter(":", "").toLongOrNull()
            if (id != null && time != null) PlayEvent(id, time) else null
        }

    suspend fun recordPlay(id: Long) {
        context.libraryStore.edit { prefs ->
            val events = listOf(PlayEvent(id, System.currentTimeMillis())) + parseHistory(prefs[history])
            prefs[history] = events.take(300).joinToString(",") { "${it.id}:${it.time}" }
        }
    }

    suspend fun toggleFavorite(id: Long) {
        context.libraryStore.edit { prefs ->
            val current = prefs[favorites].orEmpty()
            val key = id.toString()
            prefs[favorites] = if (key in current) current - key else current + key
        }
    }

    suspend fun createPlaylist(name: String) {
        context.libraryStore.edit { it[playlistNames] = it[playlistNames].orEmpty() + name }
    }

    suspend fun addBookmark(id: Long, ms: Long) {
        context.libraryStore.edit { it[bookmarks] = it[bookmarks].orEmpty() + "$id:$ms" }
    }

    suspend fun removeBookmark(id: Long, ms: Long) {
        context.libraryStore.edit { it[bookmarks] = it[bookmarks].orEmpty() - "$id:$ms" }
    }

    suspend fun toggleFollow(artist: String) {
        context.libraryStore.edit { prefs ->
            val current = prefs[followed].orEmpty()
            prefs[followed] = if (artist in current) current - artist else current + artist
        }
    }

    suspend fun createAndAdd(name: String, id: Long) {
        context.libraryStore.edit {
            it[playlistNames] = it[playlistNames].orEmpty() + name
            it[playlistKey(name)] = it[playlistKey(name)].orEmpty() + id.toString()
        }
    }

    suspend fun addToPlaylist(name: String, id: Long) {
        context.libraryStore.edit {
            it[playlistKey(name)] = it[playlistKey(name)].orEmpty() + id.toString()
        }
    }
}

object Recommender {
    private const val HOUR = 3_600_000L
    private const val DAY = 24 * HOUR

    fun rank(songs: List<Song>, data: UserData, now: Long, limit: Int = 30): List<Song> {
        val plays = data.history.groupingBy { it.id }.eachCount()
        val lastPlayed = data.history.groupBy { it.id }.mapValues { entry -> entry.value.maxOf { it.time } }
        val byId = songs.associateBy { it.id }
        val artistPlays = data.history.mapNotNull { byId[it.id]?.artist }.groupingBy { it }.eachCount()
        val scored = songs.map { song ->
            var score = 3.0 * ln(1.0 + (plays[song.id] ?: 0))
            score += 1.5 * ln(1.0 + (artistPlays[song.artist] ?: 0))
            if (song.id in data.favorites) score += 2.5
            if (now - song.addedAt < 14 * DAY) score += 2.0
            val last = lastPlayed[song.id]
            if (last == null) score += 1.0 else if (now - last < 6 * HOUR) score -= 4.0
            score += Random(song.id * 31 + now / DAY).nextDouble() * 2.0
            song to score
        }
        val perArtist = mutableMapOf<String, Int>()
        val ordered = scored.sortedByDescending { it.second }.map { it.first }
        val diverse = ordered.filter { song ->
            val used = perArtist.getOrDefault(song.artist, 0)
            perArtist[song.artist] = used + 1
            used < 2
        }
        return (diverse + ordered).distinctBy { it.id }.take(limit)
    }
}
