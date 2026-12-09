package ir.sina.harmonia.designsystem.theme

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.themeDataStore by preferencesDataStore(name = "theme")

class ThemePreferences(private val context: Context) {
    private val mode = stringPreferencesKey("mode")
    private val accent = stringPreferencesKey("accent")
    private val customHue = floatPreferencesKey("custom_hue")
    private val dynamicColor = booleanPreferencesKey("dynamic_color")
    private val background = stringPreferencesKey("background")
    private val surface = stringPreferencesKey("surface")
    private val contrast = stringPreferencesKey("contrast")

    val state: Flow<ThemeState> = context.themeDataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { it.toThemeState() }

    suspend fun update(action: ThemeAction) {
        context.themeDataStore.edit { preferences ->
            val next = preferences.toThemeState().reduce(action)
            preferences[mode] = next.mode.name
            preferences[accent] = next.accent.name
            preferences[customHue] = next.customHue
            preferences[dynamicColor] = next.dynamicColor
            preferences[background] = next.background.name
            preferences[surface] = next.surface.name
            preferences[contrast] = next.contrast.name
        }
    }

    private fun Preferences.toThemeState(): ThemeState {
        val default = ThemeState()
        return ThemeState(
            mode = enumOr(this[mode], default.mode),
            accent = enumOr(this[accent], default.accent),
            customHue = this[customHue] ?: default.customHue,
            dynamicColor = this[dynamicColor] ?: default.dynamicColor,
            background = enumOr(this[background], default.background),
            surface = enumOr(this[surface], default.surface),
            contrast = enumOr(this[contrast], default.contrast)
        )
    }

    private inline fun <reified T : Enum<T>> enumOr(name: String?, default: T): T =
        enumValues<T>().firstOrNull { it.name == name } ?: default
}
