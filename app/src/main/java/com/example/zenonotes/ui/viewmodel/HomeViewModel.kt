package com.example.zenonotes.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.zenonotes.data.auth.AuthUser
import com.example.zenonotes.data.auth.GoogleAuthManager
import com.example.zenonotes.data.auth.GoogleSignInResult
import com.example.zenonotes.data.local.NoteEntity
import com.example.zenonotes.data.preferences.EditorPageViewMode
import com.example.zenonotes.data.preferences.NoteSortMode
import com.example.zenonotes.data.preferences.ThemeMode
import com.example.zenonotes.data.preferences.UserPreferences
import com.example.zenonotes.data.preferences.UserPreferencesRepository
import com.example.zenonotes.data.repository.NoteRepository
import com.example.zenonotes.data.sync.FirestoreSyncManager
import com.example.zenonotes.data.sync.SyncUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong

private val pendingUndoTokenGenerator = AtomicLong(0L)

data class PendingUndoDeletion(
    val notes: List<NoteEntity>,
    val customMessage: String? = null,
    val token: Long = pendingUndoTokenGenerator.incrementAndGet(),
) {
    val message: String
        get() = customMessage ?: if (notes.size == 1) "Moved to Trash" else "${notes.size} notes moved to Trash"
}

data class HomeUiState(
    val pinnedNotes: List<NoteEntity> = emptyList(),
    val regularNotes: List<NoteEntity> = emptyList(),
    val trashedNotes: List<NoteEntity> = emptyList(),
    val totalNoteCount: Int = 0,
    val nextNewNoteSortOrder: Int = -1,
    val searchQuery: String = "",
    val selectedNoteIds: Set<String> = emptySet(),
    val isSelectionMode: Boolean = false,
    val preferences: UserPreferences = UserPreferences(),
    val pendingUndo: PendingUndoDeletion? = null,
    val restoreGeneration: Int = 0,
    val authUser: AuthUser? = null,
    val isAuthReady: Boolean = false,
    val isSigningIn: Boolean = false,
    val syncState: SyncUiState = SyncUiState(),
    val isLoading: Boolean = true,
    val isInitialDataReady: Boolean = false,
) {
    val filteredCount: Int get() = pinnedNotes.size + regularNotes.size
    val allVisibleNotes: List<NoteEntity> get() = pinnedNotes + regularNotes
    val trashedCount: Int get() = trashedNotes.size
}

class HomeViewModel(
    private val noteRepository: NoteRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val authManager: GoogleAuthManager,
    private val syncManager: FirestoreSyncManager,
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedIds = MutableStateFlow<Set<String>>(emptySet())
    private val selectionMode = MutableStateFlow(false)
    private val pendingUndo = MutableStateFlow<PendingUndoDeletion?>(null)
    private val restoreGeneration = MutableStateFlow(0)
    private val isSigningIn = MutableStateFlow(false)
    private var undoDismissJob: Job? = null

    private val _messages = MutableSharedFlow<String>(
        extraBufferCapacity = 4,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val prefs = preferencesRepository.preferencesFlow.first()
            if (!prefs.hasSeededSamples) {
                noteRepository.seedSampleNotesIfEmpty()
                preferencesRepository.markSamplesSeeded()
            }
        }
    }

    private data class AccountSyncSnapshot(
        val user: AuthUser?,
        val isAuthReady: Boolean,
        val isSigningIn: Boolean,
        val syncState: SyncUiState,
    )

    private val accountSyncFlow = combine(
        authManager.currentUser,
        authManager.isInitialAuthReady,
        isSigningIn,
        syncManager.syncState,
    ) { user, isAuthReady, signingIn, sync ->
        AccountSyncSnapshot(user, isAuthReady, signingIn, sync)
    }

    val uiState: StateFlow<HomeUiState> = combine(
        combine(
            noteRepository.observeAllNotesIncludingTrash(),
            preferencesRepository.preferencesFlow,
            searchQuery,
            combine(selectedIds, selectionMode) { selected, inSelection -> selected to inSelection },
        ) { allNotesWithTrash, prefs, query, selectionState ->
            Quad(allNotesWithTrash, prefs, query, selectionState)
        },
        pendingUndo,
        restoreGeneration,
        accountSyncFlow,
    ) { (allNotesWithTrash, prefs, query, selectionState), undo, restoreGen, accountSync ->
        val (selected, inSelection) = selectionState
        val allNotes = allNotesWithTrash.filterNot { it.isTrashed }
        val trashed = allNotesWithTrash
            .filter { it.isTrashed }
            .sortedByDescending { it.deletedAt ?: it.updatedAt }
        val trimmedQuery = query.trim()
        val filtered = if (trimmedQuery.isEmpty()) {
            allNotes
        } else {
            allNotes.filter { note ->
                note.title.contains(trimmedQuery, ignoreCase = true) ||
                    note.content.contains(trimmedQuery, ignoreCase = true) ||
                    note.checklistItems.any { it.text.contains(trimmedQuery, ignoreCase = true) }
            }
        }

        val sorted = applySort(filtered, prefs.sortMode, prefs.sortAscending)
        val pinned = sorted.filter { it.isPinned }
        val regular = sorted.filterNot { it.isPinned }
        val nextNewNoteSortOrder = (
            allNotes.asSequence()
                .filterNot { it.isPinned }
                .minOfOrNull { it.sortOrder }
                ?: 0
            ) - 1
        val validSelection = selected.intersect(allNotes.map { it.id }.toSet())
        val isReady = accountSync.isAuthReady

        HomeUiState(
            pinnedNotes = pinned,
            regularNotes = regular,
            trashedNotes = trashed,
            totalNoteCount = allNotes.size,
            nextNewNoteSortOrder = nextNewNoteSortOrder,
            searchQuery = query,
            selectedNoteIds = validSelection,
            isSelectionMode = inSelection,
            preferences = prefs,
            pendingUndo = undo,
            restoreGeneration = restoreGen,
            authUser = accountSync.user,
            isAuthReady = accountSync.isAuthReady,
            isSigningIn = accountSync.isSigningIn,
            syncState = accountSync.syncState,
            isLoading = !isReady,
            isInitialDataReady = isReady,
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = HomeUiState(),
    )

    fun onFirstFrameRendered() {
        syncManager.onFirstFrameRendered()
    }

    fun setEditorTransitionBusy(busy: Boolean) {
        syncManager.setUiTransitionBusy(busy)
    }

    fun onResolvedDarkThemeChanged(isDark: Boolean) {
        syncManager.updateResolvedSystemDark(isDark)
    }

    fun signInWithGoogle(activityContext: Context) {
        if (isSigningIn.value) return
        viewModelScope.launch {
            isSigningIn.value = true
            try {
                when (val result = authManager.signInWithGoogle(activityContext)) {
                    is GoogleSignInResult.Success -> {
                        _messages.tryEmit("Signed in as ${result.user.resolvedName}")
                        if (!uiState.value.syncState.autoSyncEnabled) {
                            syncManager.syncNow()
                        }
                    }
                    is GoogleSignInResult.Cancelled -> Unit
                    is GoogleSignInResult.Error -> {
                        _messages.tryEmit(result.message)
                    }
                }
            } finally {
                isSigningIn.value = false
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            authManager.signOut()
            _messages.tryEmit("Signed out")
        }
    }

    fun syncNow() {
        if (uiState.value.authUser == null) {
            _messages.tryEmit("Sign in with Google to sync notes")
            return
        }
        if (uiState.value.syncState.isSyncing) return
        viewModelScope.launch {
            syncManager.syncNow()
                .onSuccess { _messages.tryEmit("Notes synced") }
                .onFailure { err ->
                    _messages.tryEmit(err.localizedMessage ?: "Sync failed")
                }
        }
    }

    fun setAutoSyncEnabled(enabled: Boolean) {
        viewModelScope.launch {
            syncManager.setAutoSyncEnabled(enabled)
        }
    }

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun clearSearch() {
        searchQuery.value = ""
    }

    fun cycleViewMode() {
        viewModelScope.launch {
            val next = uiState.value.preferences.viewMode.next()
            preferencesRepository.setViewMode(next)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(mode)
        }
    }

    fun setSort(mode: NoteSortMode, ascending: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setSort(mode, ascending)
        }
    }

    fun setPageViewMode(mode: EditorPageViewMode) {
        viewModelScope.launch {
            preferencesRepository.setPageViewMode(mode)
        }
    }

    fun setGroupByDate(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setGroupByDate(enabled)
        }
    }

    fun setAccentColor(argb: Long?) {
        viewModelScope.launch {
            preferencesRepository.setAccentColor(argb)
        }
    }

    fun addRecentCustomColor(argb: Long) {
        viewModelScope.launch {
            preferencesRepository.addRecentCustomColor(argb)
        }
    }

    fun restoreFromTrash(note: NoteEntity) {
        viewModelScope.launch {
            preferencesRepository.removePendingPermanentDeleteIds(listOf(note.id))
            noteRepository.restoreNotes(listOf(note))
            _messages.tryEmit("Note restored")
        }
    }

    fun permanentlyDeleteFromTrash(noteId: String) {
        if (pendingUndo.value?.notes?.any { it.id == noteId } == true) {
            dismissPendingUndo()
        }
        viewModelScope.launch {
            preferencesRepository.addPendingPermanentDeleteIds(listOf(noteId))
            noteRepository.permanentlyDeleteNotes(listOf(noteId))
            syncManager.notifyLocalPermanentDelete()
            _messages.tryEmit("Deleted permanently")
        }
    }

    fun emptyTrash() {
        viewModelScope.launch {
            val dbTrashedIds = noteRepository.getAllNotesIncludingTrashOnce()
                .filter { it.isTrashed }
                .map { it.id }
            val uiTrashedIds = uiState.value.trashedNotes.map { it.id }
            val ids = (dbTrashedIds + uiTrashedIds).distinct()
            if (ids.isEmpty()) return@launch

            val idSet = ids.toSet()
            if (pendingUndo.value?.notes?.any { it.id in idSet } == true) {
                dismissPendingUndo()
            }

            preferencesRepository.addPendingPermanentDeleteIds(ids)
            noteRepository.permanentlyDeleteNotes(ids)
            syncManager.notifyLocalPermanentDelete()
            _messages.tryEmit("Trash emptied")
        }
    }

    fun toggleSelection(noteId: String) {
        selectionMode.value = true
        selectedIds.update { current ->
            if (noteId in current) current - noteId else current + noteId
        }
    }

    fun selectAllVisible() {
        val visibleIds = uiState.value.allVisibleNotes.map { it.id }.toSet()
        selectionMode.value = true
        selectedIds.update { current ->
            if (current.size == visibleIds.size && visibleIds.isNotEmpty()) emptySet() else visibleIds
        }
    }

    fun clearSelection() {
        selectionMode.value = false
        selectedIds.value = emptySet()
    }

    fun deleteNoteWithUndo(note: NoteEntity) {
        selectedIds.update { it - note.id }
        showUndoFor(listOf(note))
        viewModelScope.launch {
            noteRepository.deleteNotes(listOf(note.id))
        }
    }

    fun deleteSelectedNotes() {
        val ids = selectedIds.value
        if (ids.isEmpty()) return
        val deletedNotes = uiState.value.allVisibleNotes.filter { it.id in ids }
        selectionMode.value = false
        selectedIds.value = emptySet()
        if (deletedNotes.isNotEmpty()) {
            showUndoFor(deletedNotes)
        }
        viewModelScope.launch {
            noteRepository.deleteNotes(ids.toList())
        }
    }

    fun recordExternalDeletion(note: NoteEntity, customMessage: String? = "Moved to Trash") {
        showUndoFor(listOf(note), customMessage = customMessage)
    }

    fun undoPendingDeletion() {
        val current = pendingUndo.value ?: return
        undoDismissJob?.cancel()
        pendingUndo.value = null
        restoreGeneration.update { it + 1 }
        viewModelScope.launch {
            noteRepository.restoreNotes(current.notes)
        }
    }

    fun dismissPendingUndo() {
        undoDismissJob?.cancel()
        pendingUndo.value = null
    }

    private fun showUndoFor(notes: List<NoteEntity>, customMessage: String? = null) {
        if (notes.isEmpty()) return
        val pending = PendingUndoDeletion(notes = notes, customMessage = customMessage)
        pendingUndo.value = pending
        undoDismissJob?.cancel()
        undoDismissJob = viewModelScope.launch {
            delay(4_500L)
            if (pendingUndo.value?.token == pending.token) {
                pendingUndo.value = null
            }
        }
    }

    fun togglePinSelectedNotes() {
        val ids = selectedIds.value
        if (ids.isEmpty()) return
        val selectedNotes = uiState.value.allVisibleNotes.filter { it.id in ids }
        val shouldPin = selectedNotes.any { !it.isPinned }
        selectionMode.value = false
        selectedIds.value = emptySet()
        viewModelScope.launch {
            noteRepository.setPinned(ids.toList(), shouldPin)
        }
    }

    /**
     * Persists reordered note lists immediately to Room in a single atomic transaction
     * and then switches sort mode to MANUAL so DataStore never emits a stale sort order
     * before Room commits the new sortOrder values.
     */
    fun persistReorderedNotes(pinnedOrdered: List<NoteEntity>, regularOrdered: List<NoteEntity>) {
        val combinedIds = (pinnedOrdered + regularOrdered).map { it.id }
        viewModelScope.launch {
            noteRepository.persistOrder(combinedIds)
            if (uiState.value.preferences.sortMode != NoteSortMode.MANUAL) {
                preferencesRepository.setSort(NoteSortMode.MANUAL, ascending = false)
            }
        }
    }

    suspend fun exportBackupJson(): Pair<String, Int> = noteRepository.exportNotesJson()

    suspend fun importBackupJson(rawJson: String): Result<Int> {
        val result = noteRepository.importNotesJson(rawJson)
        if (result.isSuccess) {
            val activeIds = noteRepository.getAllNotesIncludingTrashOnce().map { it.id }
            preferencesRepository.removePendingPermanentDeleteIds(activeIds)
        }
        return result
    }

    private fun applySort(
        notes: List<NoteEntity>,
        mode: NoteSortMode,
        ascending: Boolean,
    ): List<NoteEntity> {
        val comparator: Comparator<NoteEntity> = when (mode) {
            NoteSortMode.MANUAL -> compareBy<NoteEntity> { it.sortOrder }.thenByDescending { it.updatedAt }
            NoteSortMode.UPDATED -> if (ascending) {
                compareBy { it.updatedAt }
            } else {
                compareByDescending { it.updatedAt }
            }
            NoteSortMode.CREATED -> if (ascending) {
                compareBy { it.createdAt }
            } else {
                compareByDescending { it.createdAt }
            }
            NoteSortMode.TITLE -> if (ascending) {
                compareBy(String.CASE_INSENSITIVE_ORDER) { it.title.ifBlank { it.content } }
            } else {
                compareByDescending(String.CASE_INSENSITIVE_ORDER) { it.title.ifBlank { it.content } }
            }
        }
        return notes.sortedWith(comparator)
    }

    private data class Quad<A, B, C, D>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D,
    )

    class Factory(
        private val noteRepository: NoteRepository,
        private val preferencesRepository: UserPreferencesRepository,
        private val authManager: GoogleAuthManager,
        private val syncManager: FirestoreSyncManager,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(
                noteRepository = noteRepository,
                preferencesRepository = preferencesRepository,
                authManager = authManager,
                syncManager = syncManager,
            ) as T
        }
    }
}
