package com.example.zenonotes.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.zenonotes.data.auth.AuthUser
import com.example.zenonotes.data.sync.FirestoreUserPrefs
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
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

enum class EditorPageViewMode(val key: String, val label: String) {
    VERTICAL("vertical", "Vertical"),
    HORIZONTAL("horizontal", "Horizontal");

    companion object {
        fun fromKey(key: String?): EditorPageViewMode =
            entries.firstOrNull { it.key == key } ?: VERTICAL
    }
}

data class CachedAuthSnapshot(
    val hasSavedSnapshot: Boolean = false,
    val user: AuthUser? = null,
)

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val viewMode: NoteViewMode = NoteViewMode.ADAPTIVE,
    val sortMode: NoteSortMode = NoteSortMode.MANUAL,
    val sortAscending: Boolean = false,
    val groupByDate: Boolean = false,
    val accentColorArgb: Long? = null,
    val recentCustomColors: List<Long> = emptyList(),
    val pageViewMode: EditorPageViewMode = EditorPageViewMode.VERTICAL,
    val sortDirCreatedAsc: Boolean = false,
    val sortDirModifiedAsc: Boolean = false,
    val sortDirNameAsc: Boolean = true,
    val prefsUpdatedAt: Long = 0L,
    val hasSeededSamples: Boolean = false,
    val autoSyncEnabled: Boolean = true,
    val lastSyncedAt: Long = 0L,
    val lastSyncedUid: String? = null,
    val syncedNoteIds: Set<String> = emptySet(),
    val pendingPermanentDeleteIds: Set<String> = emptySet(),
)

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val VIEW_MODE = stringPreferencesKey("view_mode")
        val SORT_MODE = stringPreferencesKey("sort_mode")
        val SORT_ASCENDING = booleanPreferencesKey("sort_ascending")
        val GROUP_BY_DATE = booleanPreferencesKey("group_by_date")
        val ACCENT_COLOR_ARGB = longPreferencesKey("accent_color_argb")
        val RECENT_CUSTOM_COLORS = stringPreferencesKey("recent_custom_colors")
        val PAGE_VIEW_MODE = stringPreferencesKey("page_view_mode")
        val SORT_DIR_CREATED_ASC = booleanPreferencesKey("sort_dir_created_asc")
        val SORT_DIR_MODIFIED_ASC = booleanPreferencesKey("sort_dir_modified_asc")
        val SORT_DIR_NAME_ASC = booleanPreferencesKey("sort_dir_name_asc")
        val PREFS_UPDATED_AT = longPreferencesKey("prefs_updated_at")
        val HAS_SEEDED_SAMPLES = booleanPreferencesKey("has_seeded_samples")
        val AUTO_SYNC_ENABLED = booleanPreferencesKey("auto_sync_enabled")
        val LAST_SYNCED_AT = longPreferencesKey("last_synced_at")
        val LAST_SYNCED_UID = stringPreferencesKey("last_synced_uid")
        val SYNCED_NOTE_IDS = stringSetPreferencesKey("synced_note_ids")
        val PENDING_PERMANENT_DELETE_IDS = stringSetPreferencesKey("pending_permanent_delete_ids")
        val AUTH_SNAPSHOT_SAVED = booleanPreferencesKey("auth_snapshot_saved")
        val CACHED_AUTH_UID = stringPreferencesKey("cached_auth_uid")
        val CACHED_AUTH_NAME = stringPreferencesKey("cached_auth_name")
        val CACHED_AUTH_EMAIL = stringPreferencesKey("cached_auth_email")
        val CACHED_AUTH_PHOTO_URL = stringPreferencesKey("cached_auth_photo_url")
    }

    val cachedAuthSnapshotFlow: Flow<CachedAuthSnapshot> = context.zenoPreferencesDataStore.data.map { prefs ->
        val saved = prefs[Keys.AUTH_SNAPSHOT_SAVED] ?: false
        val uid = prefs[Keys.CACHED_AUTH_UID]?.takeIf { it.isNotBlank() }
        val user = uid?.let {
            AuthUser(
                uid = it,
                displayName = prefs[Keys.CACHED_AUTH_NAME],
                email = prefs[Keys.CACHED_AUTH_EMAIL],
                photoUrl = prefs[Keys.CACHED_AUTH_PHOTO_URL],
            )
        }
        CachedAuthSnapshot(
            hasSavedSnapshot = saved,
            user = user,
        )
    }

    suspend fun saveCachedAuthUser(user: AuthUser?) {
        val existing = cachedAuthSnapshotFlow.first()
        if (existing.hasSavedSnapshot && existing.user == user) return
        context.zenoPreferencesDataStore.edit { prefs ->
            prefs[Keys.AUTH_SNAPSHOT_SAVED] = true
            if (user != null) {
                prefs[Keys.CACHED_AUTH_UID] = user.uid
                if (user.displayName != null) {
                    prefs[Keys.CACHED_AUTH_NAME] = user.displayName
                } else {
                    prefs.remove(Keys.CACHED_AUTH_NAME)
                }
                if (user.email != null) {
                    prefs[Keys.CACHED_AUTH_EMAIL] = user.email
                } else {
                    prefs.remove(Keys.CACHED_AUTH_EMAIL)
                }
                if (user.photoUrl != null) {
                    prefs[Keys.CACHED_AUTH_PHOTO_URL] = user.photoUrl
                } else {
                    prefs.remove(Keys.CACHED_AUTH_PHOTO_URL)
                }
            } else {
                prefs.remove(Keys.CACHED_AUTH_UID)
                prefs.remove(Keys.CACHED_AUTH_NAME)
                prefs.remove(Keys.CACHED_AUTH_EMAIL)
                prefs.remove(Keys.CACHED_AUTH_PHOTO_URL)
            }
        }
    }

    val preferencesFlow: Flow<UserPreferences> = context.zenoPreferencesDataStore.data.map { prefs ->
        val sortMode = NoteSortMode.fromKey(prefs[Keys.SORT_MODE])
        val sortAscending = prefs[Keys.SORT_ASCENDING] ?: false
        UserPreferences(
            themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE]),
            viewMode = NoteViewMode.fromKey(prefs[Keys.VIEW_MODE]),
            sortMode = sortMode,
            sortAscending = sortAscending,
            groupByDate = prefs[Keys.GROUP_BY_DATE] ?: false,
            accentColorArgb = prefs[Keys.ACCENT_COLOR_ARGB],
            recentCustomColors = prefs[Keys.RECENT_CUSTOM_COLORS]
                ?.split(",")
                ?.mapNotNull { it.trim().toLongOrNull() }
                ?.take(6)
                ?: emptyList(),
            pageViewMode = EditorPageViewMode.fromKey(prefs[Keys.PAGE_VIEW_MODE]),
            sortDirCreatedAsc = prefs[Keys.SORT_DIR_CREATED_ASC]
                ?: (if (sortMode == NoteSortMode.CREATED) sortAscending else false),
            sortDirModifiedAsc = prefs[Keys.SORT_DIR_MODIFIED_ASC]
                ?: (if (sortMode == NoteSortMode.UPDATED) sortAscending else false),
            sortDirNameAsc = prefs[Keys.SORT_DIR_NAME_ASC]
                ?: (if (sortMode == NoteSortMode.TITLE) sortAscending else true),
            prefsUpdatedAt = prefs[Keys.PREFS_UPDATED_AT] ?: 0L,
            hasSeededSamples = prefs[Keys.HAS_SEEDED_SAMPLES] ?: false,
            autoSyncEnabled = prefs[Keys.AUTO_SYNC_ENABLED] ?: true,
            lastSyncedAt = prefs[Keys.LAST_SYNCED_AT] ?: 0L,
            lastSyncedUid = prefs[Keys.LAST_SYNCED_UID],
            syncedNoteIds = prefs[Keys.SYNCED_NOTE_IDS] ?: emptySet(),
            pendingPermanentDeleteIds = prefs[Keys.PENDING_PERMANENT_DELETE_IDS] ?: emptySet(),
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        val now = System.currentTimeMillis()
        context.zenoPreferencesDataStore.edit {
            it[Keys.THEME_MODE] = mode.key
            it[Keys.PREFS_UPDATED_AT] = now
        }
    }

    suspend fun setViewMode(mode: NoteViewMode) {
        val now = System.currentTimeMillis()
        context.zenoPreferencesDataStore.edit {
            it[Keys.VIEW_MODE] = mode.key
            it[Keys.PREFS_UPDATED_AT] = now
        }
    }

    suspend fun setSort(mode: NoteSortMode, ascending: Boolean) {
        val now = System.currentTimeMillis()
        context.zenoPreferencesDataStore.edit {
            it[Keys.SORT_MODE] = mode.key
            it[Keys.SORT_ASCENDING] = ascending
            when (mode) {
                NoteSortMode.CREATED -> it[Keys.SORT_DIR_CREATED_ASC] = ascending
                NoteSortMode.UPDATED -> it[Keys.SORT_DIR_MODIFIED_ASC] = ascending
                NoteSortMode.TITLE -> it[Keys.SORT_DIR_NAME_ASC] = ascending
                NoteSortMode.MANUAL -> Unit
            }
            it[Keys.PREFS_UPDATED_AT] = now
        }
    }

    suspend fun setPageViewMode(mode: EditorPageViewMode) {
        context.zenoPreferencesDataStore.edit {
            it[Keys.PAGE_VIEW_MODE] = mode.key
        }
    }

    suspend fun setGroupByDate(enabled: Boolean) {
        context.zenoPreferencesDataStore.edit {
            it[Keys.GROUP_BY_DATE] = enabled
        }
    }

    suspend fun setAccentColor(argb: Long?) {
        context.zenoPreferencesDataStore.edit {
            if (argb == null) {
                it.remove(Keys.ACCENT_COLOR_ARGB)
            } else {
                it[Keys.ACCENT_COLOR_ARGB] = argb
            }
        }
    }

    suspend fun addRecentCustomColor(argb: Long) {
        val normalized = argb and 0xFFFFFFFFL
        context.zenoPreferencesDataStore.edit { prefs ->
            val current = prefs[Keys.RECENT_CUSTOM_COLORS]
                ?.split(",")
                ?.mapNotNull { it.trim().toLongOrNull() }
                ?: emptyList()
            val updated = (listOf(normalized) + current.filterNot { it == normalized }).take(6)
            prefs[Keys.RECENT_CUSTOM_COLORS] = updated.joinToString(",")
        }
    }

    suspend fun markSamplesSeeded() {
        context.zenoPreferencesDataStore.edit {
            it[Keys.HAS_SEEDED_SAMPLES] = true
        }
    }

    suspend fun setAutoSyncEnabled(enabled: Boolean) {
        context.zenoPreferencesDataStore.edit {
            it[Keys.AUTO_SYNC_ENABLED] = enabled
        }
    }

    suspend fun recordSyncSuccess(uid: String, syncedAt: Long, syncedNoteIds: Set<String>) {
        context.zenoPreferencesDataStore.edit {
            it[Keys.LAST_SYNCED_UID] = uid
            it[Keys.LAST_SYNCED_AT] = syncedAt
            it[Keys.SYNCED_NOTE_IDS] = syncedNoteIds
        }
    }

    suspend fun addPendingPermanentDeleteIds(ids: Collection<String>) {
        if (ids.isEmpty()) return
        context.zenoPreferencesDataStore.edit { prefs ->
            val current = prefs[Keys.PENDING_PERMANENT_DELETE_IDS] ?: emptySet()
            prefs[Keys.PENDING_PERMANENT_DELETE_IDS] = current + ids
        }
    }

    suspend fun removePendingPermanentDeleteIds(ids: Collection<String>) {
        if (ids.isEmpty()) return
        context.zenoPreferencesDataStore.edit { prefs ->
            val current = prefs[Keys.PENDING_PERMANENT_DELETE_IDS] ?: emptySet()
            if (current.isNotEmpty()) {
                prefs[Keys.PENDING_PERMANENT_DELETE_IDS] = current - ids.toSet()
            }
        }
    }

    suspend fun resetSyncSessionForAccountChange() {
        context.zenoPreferencesDataStore.edit {
            it.remove(Keys.LAST_SYNCED_UID)
            it[Keys.LAST_SYNCED_AT] = 0L
            it[Keys.SYNCED_NOTE_IDS] = emptySet()
            it[Keys.PENDING_PERMANENT_DELETE_IDS] = emptySet()
        }
    }

    /**
     * Applies remote Firestore preferences to local DataStore.
     * Respects firestore.rules invariant: if local themeMode is ThemeMode.SYSTEM,
     * keep 'system' strictly local and never overwrite it with remote resolved 'light'/'dark'.
     */
    suspend fun applyRemotePreferences(remote: FirestoreUserPrefs) {
        context.zenoPreferencesDataStore.edit { prefs ->
            val currentTheme = ThemeMode.fromKey(prefs[Keys.THEME_MODE])
            if (currentTheme != ThemeMode.SYSTEM) {
                prefs[Keys.THEME_MODE] = when (remote.theme) {
                    "dark" -> ThemeMode.DARK.key
                    else -> ThemeMode.LIGHT.key
                }
            }

            prefs[Keys.VIEW_MODE] = remote.toLocalViewMode().key
            val localSortMode = remote.toLocalSortMode()
            val createdAsc = remote.sortDirs["created"] == "asc"
            val modifiedAsc = remote.sortDirs["modified"] == "asc"
            val nameAsc = remote.sortDirs["name"] != "desc"

            prefs[Keys.SORT_MODE] = localSortMode.key
            prefs[Keys.SORT_DIR_CREATED_ASC] = createdAsc
            prefs[Keys.SORT_DIR_MODIFIED_ASC] = modifiedAsc
            prefs[Keys.SORT_DIR_NAME_ASC] = nameAsc
            prefs[Keys.SORT_ASCENDING] = when (localSortMode) {
                NoteSortMode.CREATED -> createdAsc
                NoteSortMode.UPDATED -> modifiedAsc
                NoteSortMode.TITLE -> nameAsc
                NoteSortMode.MANUAL -> false
            }
            prefs[Keys.PREFS_UPDATED_AT] = remote.updatedAt
        }
    }
}
