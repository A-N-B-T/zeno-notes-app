package com.example.zenonotes.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.zenoPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "zeno_preferences",
)

enum class ThemeMode(val key: String, val label: String) {
    SYSTEM("system", "System"),
    LIGHT("light", "Light"),
    DARK("dark", "Dark");

    companion object {
        fun fromKey(key: String?): ThemeMode = entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

enum class NoteViewMode(val key: String, val label: String) {
    ADAPTIVE("adaptive", "Fit text"),
    LIST("list", "List"),
    GRID("grid", "Grid");

    fun next(): NoteViewMode = when (this) {
        ADAPTIVE -> LIST
        LIST -> GRID
        GRID -> ADAPTIVE
    }

    companion object {
        fun fromKey(key: String?): NoteViewMode = entries.firstOrNull { it.key == key } ?: ADAPTIVE
    }
}

enum class NoteSortMode(val key: String, val label: String) {
    MANUAL("manual", "Custom order"),
    UPDATED("updated", "Date modified"),
    CREATED("created", "Date created"),
    TITLE("title", "Name");

    companion object {
        fun fromKey(key: String?): NoteSortMode = entries.firstOrNull { it.key == key } ?: MANUAL
    }
}

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val viewMode: NoteViewMode = NoteViewMode.ADAPTIVE,
    val sortMode: NoteSortMode = NoteSortMode.MANUAL,
    val sortAscending: Boolean = false,
    val hasSeededSamples: Boolean = false,
)

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val VIEW_MODE = stringPreferencesKey("view_mode")
        val SORT_MODE = stringPreferencesKey("sort_mode")
        val SORT_ASCENDING = booleanPreferencesKey("sort_ascending")
        val HAS_SEEDED_SAMPLES = booleanPreferencesKey("has_seeded_samples")
    }

    val preferencesFlow: Flow<UserPreferences> = context.zenoPreferencesDataStore.data.map { prefs ->
        UserPreferences(
            themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE]),
            viewMode = NoteViewMode.fromKey(prefs[Keys.VIEW_MODE]),
            sortMode = NoteSortMode.fromKey(prefs[Keys.SORT_MODE]),
            sortAscending = prefs[Keys.SORT_ASCENDING] ?: false,
            hasSeededSamples = prefs[Keys.HAS_SEEDED_SAMPLES] ?: false,
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.zenoPreferencesDataStore.edit { it[Keys.THEME_MODE] = mode.key }
    }

    suspend fun setViewMode(mode: NoteViewMode) {
        context.zenoPreferencesDataStore.edit { it[Keys.VIEW_MODE] = mode.key }
    }

    suspend fun setSort(mode: NoteSortMode, ascending: Boolean) {
        context.zenoPreferencesDataStore.edit {
            it[Keys.SORT_MODE] = mode.key
            it[Keys.SORT_ASCENDING] = ascending
        }
    }

    suspend fun markSamplesSeeded() {
        context.zenoPreferencesDataStore.edit {
            it[Keys.HAS_SEEDED_SAMPLES] = true
        }
    }
}
