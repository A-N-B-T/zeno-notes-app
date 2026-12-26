package com.example.zenonotes.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.zenonotes.data.local.NoteEntity
import com.example.zenonotes.data.preferences.NoteSortMode
import com.example.zenonotes.data.preferences.NoteViewMode
import com.example.zenonotes.data.preferences.ThemeMode
import com.example.zenonotes.data.preferences.UserPreferences
import com.example.zenonotes.data.preferences.UserPreferencesRepository
import com.example.zenonotes.data.repository.NoteRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PendingUndoDeletion(
    val notes: List<NoteEntity>,
    val token: Long = System.nanoTime(),
) {
    val message: String
        get() = if (notes.size == 1) "Note deleted" else "${notes.size} notes deleted"
}

data class HomeUiState(
    val pinnedNotes: List<NoteEntity> = emptyList(),
    val regularNotes: List<NoteEntity> = emptyList(),
    val totalNoteCount: Int = 0,
    val searchQuery: String = "",
    val selectedNoteIds: Set<String> = emptySet(),
    val preferences: UserPreferences = UserPreferences(),
    val pendingUndo: PendingUndoDeletion? = null,
    val restoreGeneration: Int = 0,
    val isLoading: Boolean = true,
) {
    val isSelectionMode: Boolean get() = selectedNoteIds.isNotEmpty()
    val filteredCount: Int get() = pinnedNotes.size + regularNotes.size
    val allVisibleNotes: List<NoteEntity> get() = pinnedNotes + regularNotes
}

class HomeViewModel(
    private val noteRepository: NoteRepository,
    private val preferencesRepository: UserPreferencesRepository,
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedIds = MutableStateFlow<Set<String>>(emptySet())
    private val pendingUndo = MutableStateFlow<PendingUndoDeletion?>(null)
    private val restoreGeneration = MutableStateFlow(0)
    private var undoDismissJob: Job? = null

    init {
        viewModelScope.launch {
            val prefs = preferencesRepository.preferencesFlow.first()
            if (!prefs.hasSeededSamples) {
                noteRepository.seedSampleNotesIfEmpty()
                preferencesRepository.markSamplesSeeded()
            }
        }
    }

    val uiState: StateFlow<HomeUiState> = combine(
        combine(
            noteRepository.observeAllNotes(),
            preferencesRepository.preferencesFlow,
            searchQuery,
            selectedIds,
        ) { allNotes, prefs, query, selected ->
            Quad(allNotes, prefs, query, selected)
        },
        pendingUndo,
        restoreGeneration,
    ) { (allNotes, prefs, query, selected), undo, restoreGen ->
        val trimmedQuery = query.trim()
        val filtered = if (trimmedQuery.isEmpty()) {
            allNotes
        } else {
            allNotes.filter { note ->
                note.title.contains(trimmedQuery, ignoreCase = true) ||
                    note.content.contains(trimmedQuery, ignoreCase = true)
            }
        }

        val sorted = applySort(filtered, prefs.sortMode, prefs.sortAscending)
        val pinned = sorted.filter { it.isPinned }
        val regular = sorted.filterNot { it.isPinned }
        val validSelection = selected.intersect(allNotes.map { it.id }.toSet())

        HomeUiState(
            pinnedNotes = pinned,
            regularNotes = regular,
            totalNoteCount = allNotes.size,
            searchQuery = query,
            selectedNoteIds = validSelection,
            preferences = prefs,
            pendingUndo = undo,
            restoreGeneration = restoreGen,
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = HomeUiState(),
    )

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

    fun toggleSelection(noteId: String) {
        selectedIds.update { current ->
            if (noteId in current) current - noteId else current + noteId
        }
    }

    fun selectAllVisible() {
        val visibleIds = uiState.value.allVisibleNotes.map { it.id }.toSet()
        selectedIds.update { current ->
            if (current.size == visibleIds.size && visibleIds.isNotEmpty()) emptySet() else visibleIds
        }
    }

    fun clearSelection() {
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
        selectedIds.value = emptySet()
        if (deletedNotes.isNotEmpty()) {
            showUndoFor(deletedNotes)
        }
        viewModelScope.launch {
            noteRepository.deleteNotes(ids.toList())
        }
    }

    fun recordExternalDeletion(note: NoteEntity) {
        showUndoFor(listOf(note))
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

    private fun showUndoFor(notes: List<NoteEntity>) {
        if (notes.isEmpty()) return
        val pending = PendingUndoDeletion(notes = notes)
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
        selectedIds.value = emptySet()
        viewModelScope.launch {
            noteRepository.setPinned(ids.toList(), shouldPin)
        }
    }

    /**
     * Persists reordered note lists immediately to Room in a single atomic transaction
     * and switches sort mode to MANUAL so the user's arrangement stays sticky.
     */
    fun persistReorderedNotes(pinnedOrdered: List<NoteEntity>, regularOrdered: List<NoteEntity>) {
        val combinedIds = (pinnedOrdered + regularOrdered).map { it.id }
        viewModelScope.launch {
            if (uiState.value.preferences.sortMode != NoteSortMode.MANUAL) {
                preferencesRepository.setSort(NoteSortMode.MANUAL, ascending = false)
            }
            noteRepository.persistOrder(combinedIds)
        }
    }

    suspend fun exportBackupJson(): Pair<String, Int> = noteRepository.exportNotesJson()

    suspend fun importBackupJson(rawJson: String): Result<Int> = noteRepository.importNotesJson(rawJson)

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
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(noteRepository, preferencesRepository) as T
        }
    }
}
