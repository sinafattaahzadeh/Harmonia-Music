package ir.sina.harmonia.feature.home

import android.net.Uri

data class TrackUi(val id: Long, val title: String, val artist: String, val artwork: Uri?)

data class PlaylistUi(val name: String, val count: Int, val artwork: Uri?)

data class HomeUiState(
    val recommended: List<TrackUi> = emptyList(),
    val recent: List<TrackUi> = emptyList(),
    val playlists: List<PlaylistUi> = emptyList(),
    val favoriteCount: Int = 0
)

enum class HomeSection { Library, Explore, Favorites, Recent, Playlists }

data class HomeActions(
    val onSearch: () -> Unit,
    val onOpen: (HomeSection) -> Unit,
    val onPlayRecommended: (Int) -> Unit,
    val onPlayRecent: (Int) -> Unit,
    val onNewPlaylist: () -> Unit,
    val onPlaylist: (String) -> Unit
)
