package ir.sina.harmonia

import android.Manifest
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.sina.harmonia.data.spotify.SpotifyViewModel
import ir.sina.harmonia.designsystem.component.MusicSplash
import ir.sina.harmonia.designsystem.theme.HarmoniaTheme
import ir.sina.harmonia.designsystem.theme.LookViewModel
import ir.sina.harmonia.designsystem.theme.ThemeViewModel
import ir.sina.harmonia.designsystem.theme.isDark
import ir.sina.harmonia.playback.AudioAnalyzer
import org.koin.androidx.viewmodel.ext.android.viewModel
import org.koin.compose.viewmodel.koinViewModel

class MainActivity : ComponentActivity() {
    private val spotifyViewModel: SpotifyViewModel by viewModel()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) handleSpotifyRedirect(intent)
        setContent { HarmoniaRoot() }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleSpotifyRedirect(intent)
    }

    /** Spotify sends the person back through harmonia://spotify-callback after they approve access. */
    private fun handleSpotifyRedirect(intent: Intent?) {
        val uri = intent?.data ?: return
        if (spotifyViewModel.isRedirect(uri)) {
            spotifyViewModel.onRedirect(uri)
            intent.data = null
        }
    }

    @Composable
    private fun HarmoniaRoot(
        themeViewModel: ThemeViewModel = koinViewModel(),
        musicViewModel: MusicViewModel = koinViewModel(),
        lookViewModel: LookViewModel = koinViewModel()
    ) {
        val themeState by themeViewModel.state.collectAsStateWithLifecycle()
        val lookState by lookViewModel.state.collectAsStateWithLifecycle()
        var showSplash by rememberSaveable { mutableStateOf(true) }
        SystemBars(dark = themeState.mode.isDark(isSystemInDarkTheme()))

        // Permissions are requested in steps, each one when it becomes useful:
        // 1. music access at launch, 2. notifications right after, 3. microphone only when the player opens.
        val notifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
        val microphone = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            AudioAnalyzer.retry(applicationContext)
        }
        val media = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            musicViewModel.refresh()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED &&
                markAsked(Manifest.permission.POST_NOTIFICATIONS)
            ) {
                notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        LaunchedEffect(Unit) { media.launch(mediaPermissions()) }
        val onFirstPlayerOpen = {
            if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED &&
                markAsked(Manifest.permission.RECORD_AUDIO)
            ) {
                microphone.launch(Manifest.permission.RECORD_AUDIO)
            }
        }

        HarmoniaTheme(themeState) {
            Box {
                HarmoniaApp(
                    themeState,
                    themeViewModel::onAction,
                    lookState,
                    lookViewModel::update,
                    musicViewModel,
                    spotifyViewModel,
                    onFirstPlayerOpen
                )
                if (showSplash) MusicSplash { showSplash = false }
            }
        }
    }

    /** Returns true the first time a permission is asked, so the person is never nagged on every launch. */
    private fun markAsked(permission: String): Boolean {
        val prefs = getSharedPreferences("permissions", Context.MODE_PRIVATE)
        if (prefs.getBoolean(permission, false)) return false
        prefs.edit().putBoolean(permission, true).apply()
        return true
    }

    @Composable
    private fun SystemBars(dark: Boolean) {
        DisposableEffect(dark) {
            val style = if (dark) {
                SystemBarStyle.dark(Color.TRANSPARENT)
            } else {
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
            }
            enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            onDispose {}
        }
    }

    private fun mediaPermissions(): Array<String> = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> arrayOf(Manifest.permission.READ_MEDIA_AUDIO)
        // Android 9 and older also need write access to delete songs
        Build.VERSION.SDK_INT < Build.VERSION_CODES.Q -> arrayOf(
            Manifest.permission.READ_EXTERNAL_STORAGE,
            Manifest.permission.WRITE_EXTERNAL_STORAGE
        )
        else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }
}
