package ir.sina.harmonia

import android.content.IntentSender
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ir.sina.harmonia.data.DeleteOutcome
import ir.sina.harmonia.data.LibraryStore
import ir.sina.harmonia.data.MediaStoreRepository
import ir.sina.harmonia.data.Recommender
import ir.sina.harmonia.data.Song
import ir.sina.harmonia.data.SongDeleter
import ir.sina.harmonia.data.UserData
import ir.sina.harmonia.playback.PlayerConnection
import ir.sina.harmonia.playback.Playhead
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MusicState(
    val songs: List<Song> = emptyList(),
    val recommended: List<Song> = emptyList(),
    val recent: List<Song> = emptyList(),
    val favorites: List<Song> = emptyList(),
    val favoriteIds: Set<Long> = emptySet(),
    val playlists: Map<String, List<Song>> = emptyMap(),
    val followed: Set<String> = emptySet(),
    val bookmarks: Map<Long, List<Long>> = emptyMap(),
    val plays: Int = 0
)

class MusicViewModel(
    private val repository: MediaStoreRepository,
    private val store: LibraryStore,
    private val deleter: SongDeleter,
    val player: PlayerConnection
) : ViewModel() {
    private val songs = MutableStateFlow<List<Song>>(emptyList())
    private val sortByNewest = MutableStateFlow(false)

    val state = combine(songs, store.data, sortByNewest) { all, data, newest -> buildState(all, data, newest) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MusicState())

    val searchHistory = store.searches
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList<String>())

    private val mutableMessages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = mutableMessages.asSharedFlow()

    val playhead = flow {
        while (true) {
            emit(player.playhead())
            delay(250)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(), Playhead())

    init {
        refresh()
        viewModelScope.launch {
            player.state
                .map { if (it.isPlaying) it.songId else null }
                .filterNotNull()
                .distinctUntilChanged()
                .collect { store.recordPlay(it) }
        }
    }

    private fun buildState(all: List<Song>, data: UserData, newest: Boolean): MusicState {
        val sorted = if (newest) all.sortedByDescending { it.addedAt } else all.sortedBy { it.title.lowercase() }
        val byId = all.associateBy { it.id }
        return MusicState(
            songs = sorted,
            recommended = Recommender.rank(all, data, System.currentTimeMillis()),
            recent = data.history.map { it.id }.distinct().mapNotNull { byId[it] }.take(50),
            favorites = sorted.filter { it.id in data.favorites },
            favoriteIds = data.favorites,
            playlists = data.playlists.mapValues { entry -> entry.value.mapNotNull { byId[it] } },
            followed = data.followed,
            bookmarks = data.bookmarks,
            plays = data.history.size
        )
    }

    fun refresh() {
        viewModelScope.launch { songs.value = repository.load() }
    }

    fun toggleSort() {
        sortByNewest.value = !sortByNewest.value
    }

    fun toggleFavorite(id: Long) {
        viewModelScope.launch { store.toggleFavorite(id) }
    }

    fun createPlaylist(name: String) {
        val clean = name.trim()
        if (clean.isNotEmpty()) viewModelScope.launch { store.createPlaylist(clean) }
    }

    fun addToPlaylist(name: String, id: Long) {
        viewModelScope.launch { store.addToPlaylist(name, id) }
    }

    fun addBookmark(id: Long, ms: Long) {
        viewModelScope.launch { store.addBookmark(id, ms) }
    }

    fun removeBookmark(id: Long, ms: Long) {
        viewModelScope.launch { store.removeBookmark(id, ms) }
    }

    fun toggleFollow(artist: String) {
        if (artist.isNotBlank()) viewModelScope.launch { store.toggleFollow(artist) }
    }

    fun createAndAdd(name: String, id: Long) {
        val clean = name.trim()
        if (clean.isNotEmpty()) viewModelScope.launch { store.createAndAdd(clean, id) }
    }

    fun commitSearch(query: String) {
        viewModelScope.launch { store.addSearch(query) }
    }

    fun removeSearch(query: String) {
        viewModelScope.launch { store.removeSearch(query) }
    }

    fun clearSearches() {
        viewModelScope.launch { store.clearSearches() }
    }

    /** Starts deleting [song] from the device. [onConfirm] is called when the system needs to ask the person. */
    fun delete(song: Song, onConfirm: (IntentSender, Boolean) -> Unit) {
        viewModelScope.launch {
            when (val outcome = deleter.delete(song)) {
                DeleteOutcome.Deleted -> afterDelete(song)
                is DeleteOutcome.Confirm -> onConfirm(outcome.sender, outcome.retry)
                DeleteOutcome.Failed -> mutableMessages.tryEmit("Couldn't delete this song")
            }
        }
    }

    fun onDeleteResult(song: Song, approved: Boolean, retry: Boolean) {
        if (!approved) return
        if (retry) delete(song) { _, _ -> } else afterDelete(song)
    }

    private fun afterDelete(song: Song) {
        if (player.state.value.songId == song.id) player.next()
        songs.value = songs.value.filterNot { it.id == song.id }
        viewModelScope.launch { store.forget(song.id) }
        mutableMessages.tryEmit("Deleted \"${song.title}\"")
    }

    fun shuffleAll() {
        val all = state.value.songs
        if (all.isNotEmpty()) player.play(all, all.indices.random(), shuffle = true)
    }

    fun togglePlayback() {
        if (player.state.value.songId == null) {
            player.play(state.value.recommended, 0)
        } else {
            player.toggle()
        }
    }

    override fun onCleared() {
        player.release()
    }
}
