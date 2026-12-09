package ir.sina.harmonia

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.util.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.derivedStateOf
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.navigation.NavBackStackEntry
import ir.sina.harmonia.designsystem.component.LocalFloatingInset
import ir.sina.harmonia.designsystem.component.rememberScrollAware
import ir.sina.harmonia.ui.rememberArtworkPalette
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import ir.sina.harmonia.data.Song
import ir.sina.harmonia.playback.PlayerState
import ir.sina.harmonia.data.spotify.SpotifySession
import ir.sina.harmonia.data.spotify.SpotifyViewModel
import ir.sina.harmonia.ui.ExploreRoute
import ir.sina.harmonia.ui.PermissionsScreen
import ir.sina.harmonia.ui.SearchActions
import ir.sina.harmonia.ui.SearchTab
import ir.sina.harmonia.ui.SpotifyActions
import ir.sina.harmonia.ui.SpotifyScreen
import ir.sina.harmonia.designsystem.component.Glyph
import ir.sina.harmonia.designsystem.component.HarmoniaIcon
import ir.sina.harmonia.designsystem.component.MagicBackground
import ir.sina.harmonia.designsystem.component.pressable
import ir.sina.harmonia.designsystem.theme.LookState
import ir.sina.harmonia.designsystem.theme.ThemeAction
import ir.sina.harmonia.designsystem.theme.ThemeState
import ir.sina.harmonia.feature.home.HomeActions
import ir.sina.harmonia.feature.home.HomeScreen
import ir.sina.harmonia.feature.home.HomeSection
import ir.sina.harmonia.feature.home.HomeUiState
import ir.sina.harmonia.feature.home.PlaylistUi
import ir.sina.harmonia.feature.home.TrackUi
import ir.sina.harmonia.feature.nowplaying.NowPlayingActions
import ir.sina.harmonia.feature.nowplaying.NowPlayingScreen
import ir.sina.harmonia.feature.nowplaying.NowPlayingUiState
import ir.sina.harmonia.feature.nowplaying.PlayerLookEditor
import ir.sina.harmonia.feature.nowplaying.QueueUi
import ir.sina.harmonia.feature.settings.SettingsScreen
import ir.sina.harmonia.ui.AddToPlaylistSheet
import ir.sina.harmonia.ui.BottomBar
import ir.sina.harmonia.ui.LibraryScreen
import ir.sina.harmonia.ui.NewPlaylistDialog
import ir.sina.harmonia.ui.PlayerBar
import ir.sina.harmonia.ui.PlaylistsScreen
import ir.sina.harmonia.ui.ProfileLinks
import ir.sina.harmonia.ui.ProfileScreen
import ir.sina.harmonia.ui.ProfileStats
import ir.sina.harmonia.ui.Tab
import ir.sina.harmonia.ui.TrackActions
import ir.sina.harmonia.ui.TrackListScreen
import ir.sina.harmonia.ui.rememberSpectrum
import ir.sina.harmonia.ui.shareSong

@Composable
fun HarmoniaApp(
    themeState: ThemeState,
    onThemeAction: (ThemeAction) -> Unit,
    lookState: LookState,
    onLook: ((LookState) -> LookState) -> Unit,
    music: MusicViewModel,
    spotify: SpotifyViewModel,
    onFirstPlayerOpen: () -> Unit
) {
    val navController = rememberNavController()
    val entry by navController.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val state by music.state.collectAsStateWithLifecycle()
    val player by music.player.state.collectAsStateWithLifecycle()
    val playhead by music.playhead.collectAsStateWithLifecycle()
    val spectrum = rememberSpectrum(player.isPlaying)
    val context = LocalContext.current
    var toast by remember { mutableStateOf<String?>(null) }
    var creating by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val expand = remember { Animatable(0f) }
    // Spring/gesture values are clamped before they reach layout and graphics APIs.
    // Compose shapes and fixed constraints must never receive extrapolated values.
    val safeExpand = expand.value.coerceIn(0f, 1f)
    var miniRect by remember { mutableStateOf(Rect.Zero) }
    val bars = rememberScrollAware()
    val collapse by animateFloatAsState(
        if (bars.collapsed) 1f else 0f,
        spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
        label = "barsCollapse"
    )
    val openPlayer: () -> Unit = {
        onFirstPlayerOpen()
        scope.launch { expand.animateTo(1f, tween(520, easing = IosEase)) }
    }
    val closePlayer: () -> Unit = {
        scope.launch { expand.animateTo(0f, tween(420, easing = IosEase)) }
    }
    var playlistSheetFor by rememberSaveable { mutableStateOf<Long?>(null) }

    val history by music.searchHistory.collectAsStateWithLifecycle()
    val spotifySession by spotify.session.collectAsStateWithLifecycle()
    val spotifyHome by spotify.home.collectAsStateWithLifecycle()
    val spotifySearch by spotify.search.collectAsStateWithLifecycle()
    val spotifyPlayer by spotify.player.collectAsStateWithLifecycle()
    val online by spotify.online.collectAsStateWithLifecycle()
    val spotifyConnected = spotifySession is SpotifySession.Connected

    var pendingDelete by remember { mutableStateOf<Pair<Song, Boolean>?>(null) }
    val deleteLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        pendingDelete?.let { (song, retry) -> music.onDeleteResult(song, result.resultCode == Activity.RESULT_OK, retry) }
        pendingDelete = null
    }
    LaunchedEffect(Unit) { music.messages.collect { toast = it } }
    LaunchedEffect(toast) {
        if (toast != null) {
            kotlinx.coroutines.delay(2200)
            toast = null
        }
    }
    val openUrl: (String) -> Unit = { url ->
        if (url.isNotBlank()) {
            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }
    }
    val spotifyActions = SpotifyActions(
        onConnect = { spotify.connect(context) },
        onDisconnect = spotify::disconnect,
        onRefresh = { spotify.loadHome(); spotify.refreshPlayback() },
        onRefreshPlayback = spotify::refreshPlayback,
        onOpen = openUrl,
        onPlay = spotify::play,
        onTogglePlayback = spotify::togglePlayback,
        onPrevious = spotify::previous,
        onNext = spotify::next
    )

    val tracks = TrackActions(
        favoriteIds = state.favoriteIds,
        currentId = player.songId,
        isPlaying = player.isPlaying,
        onPlay = { songs, index -> music.player.play(songs, index) },
        onFavorite = music::toggleFavorite,
        onAddToPlaylist = { playlistSheetFor = it },
        onShare = { song -> context.shareSong(song) },
        onDelete = { song ->
            music.delete(song) { sender, retry ->
                pendingDelete = song to retry
                deleteLauncher.launch(IntentSenderRequest.Builder(sender).build())
            }
        }
    )
    val look = lookState.look

    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val playerVisible by remember { derivedStateOf { expand.value.coerceIn(0f, 1f) > 0.001f } }
    LaunchedEffect(route) { bars.collapsed = false }

    MagicBackground {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val screenW = maxWidth
            val screenH = maxHeight
            val screenHeightPx = with(LocalDensity.current) { screenH.toPx() }
            CompositionLocalProvider(LocalFloatingInset provides (172.dp + navInset)) {
                Scaffold(
                    containerColor = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.onBackground,
                    contentWindowInsets = WindowInsets.statusBars
                ) { padding ->
                    NavHost(
                        navController = navController,
                        startDestination = Tab.Home.route,
                        modifier = Modifier.padding(padding).nestedScroll(bars.connection),
                        enterTransition = {
                            if (targetState.destination.route.isSub()) {
                                slideInHorizontally(tween(420, easing = IosEase)) { it } + fadeIn(tween(300))
                            } else {
                                fadeIn(tween(320)) + scaleIn(spring(stiffness = 300f), initialScale = 0.985f)
                            }
                        },
                        exitTransition = {
                            if (targetState.destination.route.isSub()) {
                                slideOutHorizontally(tween(420, easing = IosEase)) { -it / 4 } + fadeOut(tween(300))
                            } else {
                                fadeOut(tween(160))
                            }
                        },
                        popEnterTransition = {
                            if (initialState.destination.route.isSub()) {
                                slideInHorizontally(tween(420, easing = IosEase)) { -it / 4 } + fadeIn(tween(300))
                            } else {
                                fadeIn(tween(320)) + scaleIn(spring(stiffness = 300f), initialScale = 0.985f)
                            }
                        },
                        popExitTransition = {
                            if (initialState.destination.route.isSub()) {
                                slideOutHorizontally(tween(420, easing = IosEase)) { it } + fadeOut(tween(300))
                            } else {
                                fadeOut(tween(160))
                            }
                        }
                    ) {
                        composable(Tab.Home.route) {
                            HomeScreen(
                                state = state.toHomeState(),
                                actions = HomeActions(
                                    onSearch = { navController.open(Tab.Search.route) },
                                    onOpen = { navController.open(it.route()) },
                                    onPlayRecommended = { music.player.play(state.recommended, it) },
                                    onPlayRecent = { music.player.play(state.recent, it) },
                                    onNewPlaylist = { creating = true },
                                    onPlaylist = { navController.open("playlist/${Uri.encode(it)}") }
                                ),
                                menu = { dismiss ->
                                    OverflowMenu(music, dismiss) { navController.open(Tab.Me.route) }
                                }
                            )
                        }
                        composable(Tab.Library.route) {
                            LibraryScreen(
                                songs = state.songs,
                                actions = tracks,
                                onSearch = { navController.open(Tab.Search.route) },
                                onShuffleAll = music::shuffleAll,
                                menu = { dismiss ->
                                    OverflowMenu(music, dismiss) { navController.open(Tab.Me.route) }
                                }
                            )
                        }
                        composable(Tab.Search.route) {
                            SearchTab(
                                songs = state.songs,
                                history = history,
                                spotify = spotifySearch,
                                spotifyConnected = spotifyConnected,
                                online = online,
                                actions = tracks,
                                search = SearchActions(
                                    onCommit = music::commitSearch,
                                    onRemoveHistory = music::removeSearch,
                                    onClearHistory = music::clearSearches,
                                    onRemote = spotify::search,
                                    onOpenUrl = openUrl,
                                    onPlaySpotify = spotify::play,
                                    onConnectSpotify = { navController.open(Tab.Online.route) }
                                )
                            )
                        }
                        composable(Tab.Online.route) {
                            SpotifyScreen(spotifySession, spotifyHome, spotifyPlayer, spotify.configured, online, spotifyActions)
                        }
                        composable(ExploreRoute) { TrackListScreen("For You", state.recommended, tracks) }
                        composable("permissions") {
                            SubPage(onBack = { navController.popBackStack() }) { PermissionsScreen(onChanged = {
                                    music.refresh()
                                    ir.sina.harmonia.playback.AudioAnalyzer.retry(context.applicationContext)
                                })
                            }
                        }
                        composable("favorites") { TrackListScreen("Favorites", state.favorites, tracks) }
                        composable("recent") { TrackListScreen("Recently Played", state.recent, tracks) }
                        composable("playlists") {
                            PlaylistsScreen(
                                playlists = state.playlists,
                                onOpen = { navController.open("playlist/${Uri.encode(it)}") },
                                onNew = { creating = true }
                            )
                        }
                        composable("playlist/{name}") { backStack ->
                            val name = backStack.arguments?.getString("name").orEmpty()
                            TrackListScreen(name, state.playlists[name].orEmpty(), tracks)
                        }
                        composable(Tab.Me.route) {
                            ProfileScreen(
                                profile = lookState.profile,
                                stats = ProfileStats(
                                    songs = state.songs.size,
                                    favorites = state.favorites.size,
                                    playlists = state.playlists.size,
                                    plays = state.plays
                                ),
                                links = ProfileLinks(
                                    onAppearance = { navController.navigate("appearance") },
                                    onPlayerSettings = { navController.navigate("player_settings") },
                                    onFavorites = { navController.navigate("favorites") },
                                    onPlaylists = { navController.navigate("playlists") },
                                    onRescan = music::refresh,
                                    onPermissions = { navController.navigate("permissions") }
                                ),
                                onSave = { saved -> onLook { it.copy(profile = saved) } }
                            )
                        }
                        composable("appearance") {
                            SubPage(onBack = { navController.popBackStack() }) {
                                SettingsScreen(themeState, onThemeAction)
                            }
                        }
                        composable("player_settings") {
                            SubPage(onBack = { navController.popBackStack() }) {
                                Column(
                                    Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 8.dp),
                                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(14.dp)
                                ) {
                                    Text("Player & Podcast", style = MaterialTheme.typography.headlineLarge)
                                    PlayerLookEditor(look) { changed -> onLook { it.copy(look = changed) } }
                                    androidx.compose.foundation.layout.Spacer(Modifier.size(LocalFloatingInset.current))
                                }
                            }
                        }
                    }
                }
            }

            // The same floating mini player can represent local playback or Spotify Connect.
            val remoteTrack = spotifyPlayer.playback
            val showingSpotify = remoteTrack != null
            val miniPlayerState = if (remoteTrack != null) {
                PlayerState(
                    title = remoteTrack.title,
                    artist = remoteTrack.artist,
                    artwork = remoteTrack.imageUrl?.let(Uri::parse),
                    isPlaying = remoteTrack.isPlaying
                )
            } else player

            // Floating mini player + navigation: nothing sits underneath them.
            Column(Modifier.align(Alignment.BottomCenter).navigationBarsPadding()) {
                PlayerBar(
                    state = miniPlayerState,
                    collapse = collapse,
                    expand = { if (showingSpotify) 0f else safeExpand },
                    progress = {
                        if (remoteTrack != null && remoteTrack.durationMs > 0L) {
                            (remoteTrack.progressMs.toFloat() / remoteTrack.durationMs).coerceIn(0f, 1f)
                        } else playhead.fraction
                    },
                    spectrum = { spectrum.value },
                    onBounds = { miniRect = it },
                    onOpen = { if (showingSpotify) navController.open(Tab.Online.route) else openPlayer() },
                    onPrevious = { if (showingSpotify) spotify.previous() else music.player.previous() },
                    onToggle = { if (showingSpotify) spotify.togglePlayback() else music.togglePlayback() },
                    onNext = { if (showingSpotify) spotify.next() else music.player.next() }
                )
                Box(
                    Modifier
                        .layout { measurable, constraints ->
                            val placeable = measurable.measure(constraints)
                            val height = (placeable.height * (1f - collapse.coerceIn(0f, 1f))).roundToInt().coerceAtLeast(0)
                            layout(placeable.width, height) { placeable.place(0, 0) }
                        }
                        .graphicsLayer {
                            alpha = 1f - collapse.coerceIn(0f, 1f)
                            translationY = collapse.coerceIn(0f, 1f) * 24.dp.toPx()
                        }
                ) { BottomBar(route) { navController.open(it.route) } }
            }

            AnimatedVisibility(
                visible = toast != null,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 64.dp),
                enter = fadeIn(tween(220)) + slideInVertically(spring(dampingRatio = 0.85f, stiffness = 400f)) { -it },
                exit = fadeOut(tween(200)) + slideOutVertically { -it }
            ) {
                Text(
                    toast.orEmpty(),
                    modifier = Modifier
                        .clip(RoundedCornerShape(22.dp))
                        .background(MaterialTheme.colorScheme.inverseSurface)
                        .padding(horizontal = 18.dp, vertical = 11.dp),
                    color = MaterialTheme.colorScheme.inverseOnSurface,
                    style = MaterialTheme.typography.titleMedium
                )
            }

            if (playerVisible) {
                BackHandler { closePlayer() }
                val cardColor = MaterialTheme.colorScheme.surface
                Box(Modifier.fillMaxSize()) {
                    Box(
                        Modifier
                            .layout { measurable, constraints ->
                                val p = safeExpand
                                val sw = constraints.maxWidth.toFloat()
                                val sh = constraints.maxHeight.toFloat()
                                val w = lerp(miniRect.width, sw, p).roundToInt().coerceAtLeast(1)
                                val h = lerp(miniRect.height, sh, p).roundToInt().coerceAtLeast(1)
                                val x = lerp(miniRect.left, 0f, p).roundToInt()
                                val y = lerp(miniRect.top, 0f, p).roundToInt()
                                val placeable = measurable.measure(Constraints.fixed(w, h))
                                layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(x, y) }
                            }
                            .graphicsLayer {
                                shape = RoundedCornerShape(lerp(30.dp.toPx(), 0f, safeExpand).coerceIn(0f, 30.dp.toPx()))
                                clip = true
                            }
                            .background(cardColor)
                    ) {
                        Box(
                            Modifier
                                .wrapContentSize(Alignment.TopStart, unbounded = true)
                                .size(screenW, screenH)
                                .graphicsLayer { alpha = ((safeExpand - 0.2f) / 0.6f).coerceIn(0f, 1f) }
                        ) {
                            NowPlaying(
                                music = music,
                                look = look,
                                onLook = { changed -> onLook { it.copy(look = changed) } },
                                spectrum = { spectrum.value },
                                onBack = closePlayer,
                                onDrag = { dy ->
                                    scope.launch { expand.snapTo((expand.value - dy / screenHeightPx * 1.3f).coerceIn(0f, 1f)) }
                                },
                                onDragEnd = { if (safeExpand > 0.6f) openPlayer() else closePlayer() },
                                onAddToPlaylist = { playlistSheetFor = it },
                                onShare = { song -> context.shareSong(song) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (creating) {
        NewPlaylistDialog(onDismiss = { creating = false }) {
            music.createPlaylist(it)
            creating = false
        }
    }

    playlistSheetFor?.let { id ->
        state.songs.firstOrNull { it.id == id }?.let { song ->
            AddToPlaylistSheet(
                song = song,
                playlists = state.playlists,
                onPick = { music.addToPlaylist(it, song.id) },
                onCreate = { music.createAndAdd(it, song.id) },
                onDismiss = { playlistSheetFor = null }
            )
        }
    }
}

@Composable
private fun SubPage(onBack: () -> Unit, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        HarmoniaIcon(Glyph.Back, "Back", Modifier.padding(start = 10.dp, top = 6.dp).pressable(onClick = onBack).padding(10.dp))
        content()
    }
}

@Composable
private fun NowPlaying(
    music: MusicViewModel,
    look: ir.sina.harmonia.designsystem.theme.PlayerLook,
    onLook: (ir.sina.harmonia.designsystem.theme.PlayerLook) -> Unit,
    spectrum: () -> FloatArray,
    onBack: () -> Unit,
    onDrag: (Float) -> Unit,
    onDragEnd: () -> Unit,
    onAddToPlaylist: (Long) -> Unit,
    onShare: (Song) -> Unit
) {
    val player by music.player.state.collectAsStateWithLifecycle()
    val library by music.state.collectAsStateWithLifecycle()
    val playhead by music.playhead.collectAsStateWithLifecycle()
    val songId = player.songId
    val palette by rememberArtworkPalette(player.artwork, Color(look.backdropColor))
    val song = library.songs.firstOrNull { it.id == songId }
    NowPlayingScreen(
        state = NowPlayingUiState(
            title = player.title.ifEmpty { "Nothing playing" },
            artist = player.artist,
            artwork = player.artwork,
            isPlaying = player.isPlaying,
            hasMedia = songId != null,
            isFavorite = songId != null && songId in library.favoriteIds,
            isFollowing = player.artist in library.followed,
            shuffle = player.shuffle,
            repeat = player.repeat,
            speed = player.speed,
            sleepMinutes = player.sleepMinutes,
            queue = player.queue.map { QueueUi(it.index, it.title, it.artist, it.artwork) },
            bookmarks = library.bookmarks[songId].orEmpty(),
            palette = palette,
            look = look
        ),
        progress = { playhead.fraction },
        positionMs = { playhead.positionMs },
        durationMs = { playhead.durationMs },
        spectrum = spectrum,
        actions = NowPlayingActions(
            onBack = onBack,
            onDrag = onDrag,
            onDragEnd = onDragEnd,
            onSeek = music.player::seek,
            onPrevious = music.player::previous,
            onPlayPause = music::togglePlayback,
            onNext = music.player::next,
            onShuffle = music.player::toggleShuffle,
            onRepeat = music.player::toggleRepeat,
            onFavorite = { songId?.let(music::toggleFavorite) },
            onFollow = { music.toggleFollow(player.artist) },
            onAddToPlaylist = { songId?.let(onAddToPlaylist) },
            onShare = { song?.let(onShare) },
            onBookmark = { songId?.let { music.addBookmark(it, playhead.positionMs) } },
            onJump = music.player::seekToMs,
            onRemoveBookmark = { ms -> songId?.let { music.removeBookmark(it, ms) } },
            onSkipSeconds = music.player::skipBy,
            onSpeed = music.player::setSpeed,
            onSleep = music.player::setSleep,
            onClearQueue = music.player::clearQueue,
            onQueueItem = music.player::skipTo,
            onLookChange = onLook
        )
    )
}

@Composable
private fun OverflowMenu(music: MusicViewModel, dismiss: () -> Unit, onSettings: () -> Unit) {
    val player by music.player.state.collectAsStateWithLifecycle()
    MenuRow("Shuffle all", Glyph.Shuffle, dismiss, music::shuffleAll)
    MenuRow(if (player.shuffle) "Shuffle: On" else "Shuffle: Off", Glyph.Shuffle, dismiss, music.player::toggleShuffle)
    MenuRow(if (player.repeat) "Repeat: On" else "Repeat: Off", Glyph.Repeat, dismiss, music.player::toggleRepeat)
    MenuRow("Sort by name / newest", Glyph.Sort, dismiss, music::toggleSort)
    MenuRow("Rescan library", Glyph.Refresh, dismiss, music::refresh)
    MenuRow("Profile & appearance", Glyph.Person, dismiss, onSettings)
}

@Composable
private fun MenuRow(label: String, glyph: Glyph, dismiss: () -> Unit, action: () -> Unit) {
    DropdownMenuItem(
        text = { Text(label) },
        leadingIcon = { HarmoniaIcon(glyph, null, size = 20.dp) },
        onClick = {
            dismiss()
            action()
        }
    )
}

private val IosEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

private fun String?.isSub(): Boolean = this != null &&
    (startsWith("playlist/") || this == "favorites" || this == "recent" || this == "playlists" ||
        this == "appearance" || this == "player_settings" || this == "permissions")

private fun NavHostController.open(route: String) {
    navigate(route) {
        popUpTo(Tab.Home.route) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

private fun HomeSection.route(): String = when (this) {
    HomeSection.Library -> Tab.Library.route
    HomeSection.Explore -> ExploreRoute
    HomeSection.Favorites -> "favorites"
    HomeSection.Recent -> "recent"
    HomeSection.Playlists -> "playlists"
}

private fun Song.toUi() = TrackUi(id, title, artist, artwork)

private fun MusicState.toHomeState() = HomeUiState(
    recommended = recommended.take(3).map { it.toUi() },
    recent = recent.take(10).map { it.toUi() },
    playlists = playlists.map { (name, songs) -> PlaylistUi(name, songs.size, songs.firstOrNull()?.artwork) },
    favoriteCount = favorites.size
)
