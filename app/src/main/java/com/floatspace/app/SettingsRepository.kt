package com.floatspace.app

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.floatSpaceDataStore by preferencesDataStore(name = "floatspace_settings")

data class UserSettings(
    val bubbleEnabled: Boolean = false,
    val bubbleSize: Int = 58,
    val bubbleOpacity: Float = 0.94f,
    val darkTheme: Boolean = true,
    val favorites: Set<String> = emptySet(),
    val recents: List<String> = emptyList(),
    val bubbleX: Int = 24,
    val bubbleY: Int = 220
)

class SettingsRepository(private val context: Context) {
    private object Keys {
        val bubbleEnabled = booleanPreferencesKey("bubble_enabled")
        val bubbleSize = intPreferencesKey("bubble_size")
        val bubbleOpacity = floatPreferencesKey("bubble_opacity")
        val darkTheme = booleanPreferencesKey("dark_theme")
        val favorites = stringSetPreferencesKey("favorites")
        val recents = stringPreferencesKey("recents")
        val bubbleX = intPreferencesKey("bubble_x")
        val bubbleY = intPreferencesKey("bubble_y")
    }

    val settings: Flow<UserSettings> = context.floatSpaceDataStore.data.map { p ->
        val recents = p[Keys.recents].orEmpty().split(RECENT_SEPARATOR).filter { it.isNotBlank() }
        UserSettings(
            bubbleEnabled = p[Keys.bubbleEnabled] ?: false,
            bubbleSize = p[Keys.bubbleSize] ?: 58,
            bubbleOpacity = p[Keys.bubbleOpacity] ?: 0.94f,
            darkTheme = p[Keys.darkTheme] ?: true,
            favorites = p[Keys.favorites].orEmpty(),
            recents = recents,
            bubbleX = p[Keys.bubbleX] ?: 24,
            bubbleY = p[Keys.bubbleY] ?: 220
        )
    }

    suspend fun setBubbleEnabled(value: Boolean) = edit { it[Keys.bubbleEnabled] = value }
    suspend fun setBubbleSize(value: Int) = edit { it[Keys.bubbleSize] = value }
    suspend fun setBubbleOpacity(value: Float) = edit { it[Keys.bubbleOpacity] = value }
    suspend fun setDarkTheme(value: Boolean) = edit { it[Keys.darkTheme] = value }
    suspend fun setBubblePosition(x: Int, y: Int) = edit { p -> p[Keys.bubbleX] = x; p[Keys.bubbleY] = y }

    suspend fun toggleFavorite(packageName: String) = edit { p ->
        val current = p[Keys.favorites].orEmpty().toMutableSet()
        if (!current.add(packageName)) current.remove(packageName)
        p[Keys.favorites] = current
    }

    suspend fun recordRecent(packageName: String) = edit { p ->
        val current = p[Keys.recents].orEmpty().split('\u0001').filter { it.isNotBlank() }.toMutableList()
        current.remove(packageName)
        current.add(0, packageName)
        p[Keys.recents] = current.take(12).joinToString(RECENT_SEPARATOR)
    }

    private suspend fun edit(block: suspend (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.floatSpaceDataStore.edit(block)
    }

    companion object { private const val RECENT_SEPARATOR = "\u0001" }
}
