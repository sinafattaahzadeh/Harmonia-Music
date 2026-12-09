package ir.sina.harmonia.data.spotify

data class SpotifyTrack(
    val id: String,
    val name: String,
    val artist: String,
    val album: String,
    val imageUrl: String?,
    val url: String
)

data class SpotifyArtist(val id: String, val name: String, val imageUrl: String?, val url: String)

data class SpotifyPlaylist(val id: String, val name: String, val imageUrl: String?, val tracks: Int, val url: String)

data class SpotifyProfile(val name: String, val imageUrl: String?, val url: String)

sealed interface SpotifySession {
    data object Disconnected : SpotifySession
    data object Connecting : SpotifySession
    data object Connected : SpotifySession
    data class Failed(val message: String) : SpotifySession
}

data class SpotifyHome(
    val loading: Boolean = false,
    val profile: SpotifyProfile? = null,
    val topTracks: List<SpotifyTrack> = emptyList(),
    val playlists: List<SpotifyPlaylist> = emptyList(),
    val error: String? = null
)

data class SpotifySearchState(
    val query: String = "",
    val loading: Boolean = false,
    val tracks: List<SpotifyTrack> = emptyList(),
    val artists: List<SpotifyArtist> = emptyList(),
    val error: String? = null
)


data class SpotifyPlayback(
    val id: String,
    val uri: String,
    val title: String,
    val artist: String,
    val imageUrl: String?,
    val isPlaying: Boolean,
    val progressMs: Long,
    val durationMs: Long,
    val deviceName: String,
    val deviceId: String
)

data class SpotifyPlayerUi(
    val loading: Boolean = false,
    val playback: SpotifyPlayback? = null,
    val error: String? = null
)
