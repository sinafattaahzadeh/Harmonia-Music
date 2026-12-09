package ir.sina.harmonia.designsystem.theme

import android.app.Application
import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.IOException

private val Context.lookDataStore by preferencesDataStore(name = "look")

class LookPreferences(private val context: Context) {
    private val podcast = booleanPreferencesKey("podcast")
    private val skipBack = intPreferencesKey("skip_back")
    private val skipForward = intPreferencesKey("skip_forward")
    private val backdrop = stringPreferencesKey("backdrop")
    private val backdropColor = longPreferencesKey("backdrop_color")
    private val viz = stringPreferencesKey("viz")
    private val intensity = floatPreferencesKey("intensity")
    private val radius = floatPreferencesKey("cover_radius")
    private val name = stringPreferencesKey("profile_name")
    private val bio = stringPreferencesKey("profile_bio")
    private val avatar = stringPreferencesKey("profile_avatar")
    private val color = longPreferencesKey("profile_color")

    val state: Flow<LookState> = context.lookDataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it.toState() }

    suspend fun update(block: (LookState) -> LookState) {
        context.lookDataStore.edit { p ->
            val next = block(p.toState())
            p[podcast] = next.look.podcastMode
            p[skipBack] = next.look.skipBack
            p[skipForward] = next.look.skipForward
            p[backdrop] = next.look.backdrop.name
            p[backdropColor] = next.look.backdropColor
            p[viz] = next.look.viz.name
            p[intensity] = next.look.intensity
            p[radius] = next.look.coverRadius
            p[name] = next.profile.name
            p[bio] = next.profile.bio
            val photo = next.profile.avatar
            if (photo == null) p.remove(avatar) else p[avatar] = photo
            p[color] = next.profile.color
        }
    }

    private fun Preferences.toState(): LookState {
        val d = LookState()
        return LookState(
            look = PlayerLook(
                podcastMode = this[podcast] ?: d.look.podcastMode,
                skipBack = this[skipBack] ?: d.look.skipBack,
                skipForward = this[skipForward] ?: d.look.skipForward,
                backdrop = enumOr(this[backdrop], d.look.backdrop),
                backdropColor = this[backdropColor] ?: d.look.backdropColor,
                viz = enumOr(this[viz], d.look.viz),
                intensity = this[intensity] ?: d.look.intensity,
                coverRadius = this[radius] ?: d.look.coverRadius
            ),
            profile = Profile(
                name = this[name] ?: d.profile.name,
                bio = this[bio] ?: d.profile.bio,
                avatar = this[avatar],
                color = this[color] ?: d.profile.color
            )
        )
    }

    private inline fun <reified T : Enum<T>> enumOr(value: String?, default: T): T =
        enumValues<T>().firstOrNull { it.name == value } ?: default
}

class LookViewModel(application: Application) : AndroidViewModel(application) {
    private val preferences = LookPreferences(application)

    val state: StateFlow<LookState> = preferences.state.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LookState()
    )

    fun update(block: (LookState) -> LookState) {
        viewModelScope.launch { preferences.update(block) }
    }
}
