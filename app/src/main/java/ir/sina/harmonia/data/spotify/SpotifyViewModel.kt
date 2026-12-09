package ir.sina.harmonia.data.spotify

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ir.sina.harmonia.data.NetworkMonitor
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SpotifyViewModel(
    private val repository: SpotifyRepository,
    network: NetworkMonitor
) : ViewModel() {
    val session: StateFlow<SpotifySession> = repository.session
    val online: StateFlow<Boolean> = network.online
    val configured: Boolean get() = repository.isConfigured

    private val mutableHome = MutableStateFlow(SpotifyHome())
    val home: StateFlow<SpotifyHome> = mutableHome.asStateFlow()

    private val mutableSearch = MutableStateFlow(SpotifySearchState())
    val search: StateFlow<SpotifySearchState> = mutableSearch.asStateFlow()

    private val mutablePlayer = MutableStateFlow(SpotifyPlayerUi())
    val player: StateFlow<SpotifyPlayerUi> = mutablePlayer.asStateFlow()

    private var searchJob: Job? = null
    private var homeJob: Job? = null

    init {
        viewModelScope.launch {
            repository.session.collect { state ->
                if (state is SpotifySession.Connected) {
                    loadHome()
                    refreshPlayback()
                } else {
                    mutableHome.value = SpotifyHome()
                    mutablePlayer.value = SpotifyPlayerUi()
                }
            }
        }
    }

    fun connect(context: Context) {
        repository.startLogin(context)
    }

    fun onRedirect(uri: Uri) {
        viewModelScope.launch { repository.handleRedirect(uri) }
    }

    fun isRedirect(uri: Uri?) = repository.isRedirect(uri)

    fun disconnect() {
        repository.logout()
        mutableSearch.value = SpotifySearchState()
        mutablePlayer.value = SpotifyPlayerUi()
    }

    fun refreshPlayback() {
        viewModelScope.launch {
            mutablePlayer.value = mutablePlayer.value.copy(loading = true, error = null)
            val playback = repository.playbackState()
            mutablePlayer.value = SpotifyPlayerUi(
                loading = false,
                playback = playback,
                error = if (playback == null) "No active Spotify playback. Open Spotify and start a song, then refresh." else null
            )
        }
    }

    private fun runPlayerCommand(command: suspend () -> String?) {
        viewModelScope.launch {
            mutablePlayer.value = mutablePlayer.value.copy(loading = true, error = null)
            val error = runCatching { command() }.getOrElse { it.message ?: "Spotify playback failed." }
            val playback = repository.playbackState()
            mutablePlayer.value = SpotifyPlayerUi(
                loading = false,
                playback = playback,
                error = error ?: if (playback == null) "Command sent. Start playback in Spotify if no active device is available." else null
            )
        }
    }

    fun play(track: SpotifyTrack) = runPlayerCommand { repository.playTrack("spotify:track:${track.id}") }
    fun togglePlayback() = runPlayerCommand {
        repository.togglePlayback(mutablePlayer.value.playback?.isPlaying == true)
    }
    fun next() = runPlayerCommand { repository.skipNext() }
    fun previous() = runPlayerCommand { repository.skipPrevious() }

    fun loadHome() {
        homeJob?.cancel()
        homeJob = viewModelScope.launch {
            mutableHome.value = mutableHome.value.copy(loading = true, error = null)
            val profile = repository.profile()
            val tracks = repository.topTracks()
            val playlists = repository.playlists()
            mutableHome.value = SpotifyHome(
                loading = false,
                profile = profile,
                topTracks = tracks.orEmpty(),
                playlists = playlists.orEmpty(),
                error = if (profile == null && tracks == null && playlists == null) "Could not load your Spotify data" else null
            )
        }
    }

    fun search(query: String) {
        searchJob?.cancel()
        val clean = query.trim()
        if (clean.length < 2 || session.value !is SpotifySession.Connected) {
            mutableSearch.value = SpotifySearchState()
            return
        }
        searchJob = viewModelScope.launch {
            mutableSearch.value = mutableSearch.value.copy(query = clean, loading = true, error = null)
            val result = repository.search(clean)
            mutableSearch.value = if (result == null) {
                SpotifySearchState(query = clean, error = "Spotify search is unavailable right now")
            } else {
                SpotifySearchState(query = clean, tracks = result.first, artists = result.second)
            }
        }
    }
}
