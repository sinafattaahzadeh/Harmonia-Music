package ir.sina.harmonia.data.spotify

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import ir.sina.harmonia.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Spotify connection using the Authorization Code flow with PKCE (no client secret in the app).
 * Needs INTERNET. The person signs in inside their browser, the app only receives a code.
 */
class SpotifyRepository(private val context: Context) {
    private val prefs = context.getSharedPreferences("spotify", Context.MODE_PRIVATE)
    private val lock = Mutex()

    private val mutableSession = MutableStateFlow<SpotifySession>(
        if (prefs.getString(KEY_REFRESH, null) != null) SpotifySession.Connected else SpotifySession.Disconnected
    )
    val session: StateFlow<SpotifySession> = mutableSession.asStateFlow()

    val isConfigured: Boolean get() = BuildConfig.SPOTIFY_CLIENT_ID.isNotBlank()

    // ------------------------------------------------------------ sign in

    /** Opens the Spotify consent page in the browser. Returns false when no client id is configured. */
    fun startLogin(from: Context): Boolean {
        if (!isConfigured) {
            mutableSession.value = SpotifySession.Failed("Spotify client id is missing")
            return false
        }
        val verifier = randomString(64)
        val state = randomString(16)
        prefs.edit().putString(KEY_VERIFIER, verifier).putString(KEY_STATE, state).apply()
        val challenge = Base64.encodeToString(
            MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII)),
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
        )
        val uri = Uri.Builder()
            .scheme("https").authority("accounts.spotify.com").path("/authorize")
            .appendQueryParameter("client_id", BuildConfig.SPOTIFY_CLIENT_ID)
            .appendQueryParameter("response_type", "code")
            .appendQueryParameter("redirect_uri", REDIRECT_URI)
            .appendQueryParameter("scope", SCOPES)
            .appendQueryParameter("code_challenge_method", "S256")
            .appendQueryParameter("code_challenge", challenge)
            .appendQueryParameter("state", state)
            .build()
        mutableSession.value = SpotifySession.Connecting
        return try {
            from.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (_: Exception) {
            mutableSession.value = SpotifySession.Failed("No browser available")
            false
        }
    }

    fun isRedirect(uri: Uri?): Boolean = uri != null && uri.scheme == REDIRECT_SCHEME && uri.host == REDIRECT_HOST

    suspend fun handleRedirect(uri: Uri) {
        val expected = prefs.getString(KEY_STATE, null)
        val verifier = prefs.getString(KEY_VERIFIER, null)
        prefs.edit().remove(KEY_STATE).remove(KEY_VERIFIER).apply()
        val error = uri.getQueryParameter("error")
        val code = uri.getQueryParameter("code")
        when {
            error != null -> mutableSession.value = SpotifySession.Failed("Spotify: $error")
            code == null || verifier == null || uri.getQueryParameter("state") != expected ->
                mutableSession.value = SpotifySession.Failed("Sign-in was not completed")
            else -> {
                mutableSession.value = SpotifySession.Connecting
                val ok = requestToken(
                    "grant_type" to "authorization_code",
                    "code" to code,
                    "redirect_uri" to REDIRECT_URI,
                    "client_id" to BuildConfig.SPOTIFY_CLIENT_ID,
                    "code_verifier" to verifier
                )
                mutableSession.value = if (ok) SpotifySession.Connected else SpotifySession.Failed("Could not sign in")
            }
        }
    }

    fun logout() {
        prefs.edit().clear().apply()
        mutableSession.value = SpotifySession.Disconnected
    }

    // ------------------------------------------------------------ tokens

    private suspend fun requestToken(vararg form: Pair<String, String>): Boolean = withContext(Dispatchers.IO) {
        try {
            val body = form.joinToString("&") { "${it.first}=${enc(it.second)}" }
            val connection = (URL("https://accounts.spotify.com/api/token").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 10_000
                readTimeout = 15_000
                setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
            }
            connection.outputStream.use { it.write(body.toByteArray()) }
            if (connection.responseCode !in 200..299) {
                if (connection.responseCode == 400 || connection.responseCode == 401) {
                    // refresh token is no longer valid
                    if (form.any { it.first == "refresh_token" }) prefs.edit().clear().apply()
                }
                return@withContext false
            }
            val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            val edit = prefs.edit()
                .putString(KEY_ACCESS, json.getString("access_token"))
                .putLong(KEY_EXPIRES, System.currentTimeMillis() + json.optLong("expires_in", 3600) * 1000 - 60_000)
            if (json.has("refresh_token")) edit.putString(KEY_REFRESH, json.getString("refresh_token"))
            edit.apply()
            true
        } catch (_: Exception) {
            false
        }
    }

    private suspend fun token(): String? = lock.withLock {
        val access = prefs.getString(KEY_ACCESS, null)
        if (access != null && System.currentTimeMillis() < prefs.getLong(KEY_EXPIRES, 0)) return@withLock access
        val refresh = prefs.getString(KEY_REFRESH, null) ?: return@withLock null
        val ok = requestToken(
            "grant_type" to "refresh_token",
            "refresh_token" to refresh,
            "client_id" to BuildConfig.SPOTIFY_CLIENT_ID
        )
        if (!ok && prefs.getString(KEY_REFRESH, null) == null) mutableSession.value = SpotifySession.Disconnected
        if (ok) prefs.getString(KEY_ACCESS, null) else null
    }

    // ------------------------------------------------------------ API

    private suspend fun get(path: String): JSONObject? = withContext(Dispatchers.IO) {
        val bearer = token() ?: return@withContext null
        try {
            val connection = (URL("https://api.spotify.com/v1$path").openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 15_000
                setRequestProperty("Authorization", "Bearer $bearer")
            }
            if (connection.responseCode !in 200..299) return@withContext null
            JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
        } catch (_: Exception) {
            null
        }
    }

    suspend fun profile(): SpotifyProfile? = get("/me")?.let { json ->
        SpotifyProfile(
            name = json.optString("display_name").ifBlank { json.optString("id") },
            imageUrl = json.optJSONArray("images")?.optJSONObject(0)?.optString("url")?.ifBlank { null },
            url = json.optJSONObject("external_urls")?.optString("spotify").orEmpty()
        )
    }

    suspend fun topTracks(): List<SpotifyTrack>? =
        get("/me/top/tracks?limit=10&time_range=short_term")?.optJSONArray("items")?.toTracks()

    suspend fun playlists(): List<SpotifyPlaylist>? =
        get("/me/playlists?limit=20")?.optJSONArray("items")?.let { array ->
            (0 until array.length()).mapNotNull { index ->
                val item = array.optJSONObject(index) ?: return@mapNotNull null
                SpotifyPlaylist(
                    id = item.optString("id"),
                    name = item.optString("name"),
                    imageUrl = item.optJSONArray("images")?.optJSONObject(0)?.optString("url")?.ifBlank { null },
                    tracks = (item.optJSONObject("items") ?: item.optJSONObject("tracks"))?.optInt("total") ?: 0,
                    url = item.optJSONObject("external_urls")?.optString("spotify").orEmpty()
                )
            }
        }

    /** The search endpoint allows at most 10 results per request for development-mode apps. */
    suspend fun search(query: String): Pair<List<SpotifyTrack>, List<SpotifyArtist>>? {
        val json = get("/search?type=track,artist&limit=10&q=${enc(query)}") ?: return null
        val tracks = json.optJSONObject("tracks")?.optJSONArray("items")?.toTracks().orEmpty()
        val artists = json.optJSONObject("artists")?.optJSONArray("items")?.let { array ->
            (0 until array.length()).mapNotNull { index ->
                val item = array.optJSONObject(index) ?: return@mapNotNull null
                SpotifyArtist(
                    id = item.optString("id"),
                    name = item.optString("name"),
                    imageUrl = item.optJSONArray("images")?.optJSONObject(0)?.optString("url")?.ifBlank { null },
                    url = item.optJSONObject("external_urls")?.optString("spotify").orEmpty()
                )
            }
        }.orEmpty()
        return tracks to artists
    }

    private fun org.json.JSONArray.toTracks(): List<SpotifyTrack> = (0 until length()).mapNotNull { index ->
        val item = optJSONObject(index) ?: return@mapNotNull null
        val album = item.optJSONObject("album")
        SpotifyTrack(
            id = item.optString("id"),
            name = item.optString("name"),
            artist = item.optJSONArray("artists")?.let { artists ->
                (0 until artists.length()).mapNotNull { artists.optJSONObject(it)?.optString("name") }.joinToString(", ")
            }.orEmpty(),
            album = album?.optString("name").orEmpty(),
            imageUrl = album?.optJSONArray("images")?.optJSONObject(0)?.optString("url")?.ifBlank { null },
            url = item.optJSONObject("external_urls")?.optString("spotify").orEmpty()
        )
    }


    // ------------------------------------------------------------ Spotify Connect playback
    // These commands control an active Spotify Connect device. Spotify does not stream
    // its audio through Harmonia's local Media3 player.
    suspend fun playbackState(): SpotifyPlayback? {
        val response = request("/me/player", "GET")
        if (response.first == 204 || response.first == 404) return null
        val json = response.second ?: return null
        val item = json.optJSONObject("item") ?: return null
        val album = item.optJSONObject("album")
        val artists = item.optJSONArray("artists")
        val artist = if (artists == null) "" else (0 until artists.length())
            .mapNotNull { artists.optJSONObject(it)?.optString("name") }
            .joinToString(", ")
        val device = json.optJSONObject("device")
        return SpotifyPlayback(
            id = item.optString("id"),
            uri = item.optString("uri"),
            title = item.optString("name"),
            artist = artist,
            imageUrl = album?.optJSONArray("images")?.optJSONObject(0)?.optString("url")?.ifBlank { null },
            isPlaying = json.optBoolean("is_playing"),
            progressMs = json.optLong("progress_ms"),
            durationMs = item.optLong("duration_ms"),
            deviceName = device?.optString("name").orEmpty(),
            deviceId = device?.optString("id").orEmpty()
        )
    }

    suspend fun playTrack(uri: String): String? {
        if (!uri.startsWith("spotify:track:")) return "Invalid Spotify track"
        val body = JSONObject().put("uris", org.json.JSONArray().put(uri))
        var error = playbackCommand("/me/player/play", "PUT", body)
        if (error?.startsWith("Open Spotify") == true) {
            val activationError = activateAvailableDevice()
            if (activationError != null) return activationError
            delay(450)
            error = playbackCommand("/me/player/play", "PUT", body)
        }
        return error
    }

    private suspend fun activateAvailableDevice(): String? {
        val (status, json) = request("/me/player/devices", "GET")
        if (status !in 200..299) return "Couldn't find a Spotify Connect device. Open Spotify and try again."
        val devices = json?.optJSONArray("devices")
            ?: return "No Spotify Connect device is available. Open Spotify on a device first."
        val device = (0 until devices.length())
            .mapNotNull { devices.optJSONObject(it) }
            .firstOrNull { !it.optBoolean("is_restricted") }
            ?: return "No available Spotify device. Open the Spotify app and try again."
        val id = device.optString("id").takeIf { it.isNotBlank() }
            ?: return "Spotify did not provide a device ID."
        val transfer = request(
            "/me/player",
            "PUT",
            JSONObject().put("device_ids", org.json.JSONArray().put(id)).put("play", true)
        )
        return if (transfer.first in 200..299 || transfer.first == 204) null
        else "Couldn't activate ${device.optString("name", "Spotify device")}. Open Spotify and try again."
    }

    suspend fun togglePlayback(isPlaying: Boolean): String? =
        playbackCommand(if (isPlaying) "/me/player/pause" else "/me/player/play", "PUT")

    suspend fun skipNext(): String? = playbackCommand("/me/player/next", "POST")
    suspend fun skipPrevious(): String? = playbackCommand("/me/player/previous", "POST")

    private suspend fun playbackCommand(path: String, method: String, body: JSONObject? = null): String? {
        val (status, json) = request(path, method, body)
        return when {
            status in 200..299 || status == 204 -> null
            status == 401 -> "Spotify session expired. Connect again."
            status == 403 -> "Playback requires Spotify Premium and playback permissions. Reconnect Spotify."
            status == 404 -> "Open Spotify and start a playback session on a device first."
            status == 429 -> "Spotify is receiving too many requests. Try again shortly."
            else -> json?.optJSONObject("error")?.optString("message")
                ?.ifBlank { null } ?: "Spotify playback failed ($status)."
        }
    }

    private suspend fun request(
        path: String,
        method: String,
        body: JSONObject? = null
    ): Pair<Int, JSONObject?> = withContext(Dispatchers.IO) {
        val bearer = token() ?: return@withContext 401 to null
        var connection: HttpURLConnection? = null
        try {
            connection = (URL("https://api.spotify.com/v1$path").openConnection() as HttpURLConnection).apply {
                requestMethod = method
                connectTimeout = 10_000
                readTimeout = 15_000
                setRequestProperty("Authorization", "Bearer $bearer")
                if (body != null) {
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                }
            }
            if (body != null) connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val payload = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            status to payload.takeIf { it.isNotBlank() }?.let { runCatching { JSONObject(it) }.getOrNull() }
        } catch (_: Exception) {
            0 to null
        } finally {
            connection?.disconnect()
        }
    }

    private fun enc(value: String) = URLEncoder.encode(value, "UTF-8")

    private fun randomString(length: Int): String {
        val chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-._~"
        val random = SecureRandom()
        return buildString { repeat(length) { append(chars[random.nextInt(chars.length)]) } }
    }

    companion object {
        const val REDIRECT_SCHEME = "harmonia"
        const val REDIRECT_HOST = "spotify-callback"
        const val REDIRECT_URI = "$REDIRECT_SCHEME://$REDIRECT_HOST"
        private const val SCOPES = "user-read-private playlist-read-private user-top-read user-read-playback-state user-modify-playback-state user-read-currently-playing"
        private const val KEY_ACCESS = "access"
        private const val KEY_REFRESH = "refresh"
        private const val KEY_EXPIRES = "expires"
        private const val KEY_VERIFIER = "verifier"
        private const val KEY_STATE = "state"
    }
}
