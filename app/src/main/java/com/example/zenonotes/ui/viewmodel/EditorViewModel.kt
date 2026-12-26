package com.example.zenonotes.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.zenonotes.data.local.NoteEntity
import com.example.zenonotes.data.repository.NoteRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class EditorUiState(
    val noteId: String = "",
    val title: String = "",
    val content: String = "",
    val colorKey: String = "default",
    val isPinned: Boolean = false,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isNewNote: Boolean = true,
    val isLoaded: Boolean = false,
    val isSaving: Boolean = false,
    val hasPersistedOnce: Boolean = false,
) {
    val isBlankNote: Boolean get() = title.isBlank() && content.isBlank()
}

class EditorViewModel(
    private val noteRepository: NoteRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    private var autoSaveJob: Job? = null

    fun openNote(noteId: String?) {
        autoSaveJob?.cancel()
        _uiState.value = EditorUiState(isLoaded = false)

        viewModelScope.launch {
            if (noteId == null) {
                val draft = noteRepository.createEmptyDraft()
                _uiState.value = EditorUiState(
                    noteId = draft.id,
                    title = "",
                    content = "",
                    colorKey = draft.colorKey,
                    isPinned = false,
                    sortOrder = draft.sortOrder,
                    createdAt = draft.createdAt,
                    updatedAt = draft.updatedAt,
                    isNewNote = true,
                    isLoaded = true,
                    hasPersistedOnce = false,
                )
            } else {
                val existing = noteRepository.getNoteById(noteId)
                if (existing != null) {
                    _uiState.value = EditorUiState(
                        noteId = existing.id,
                        title = existing.title,
                        content = existing.content,
                        colorKey = existing.colorKey,
                        isPinned = existing.isPinned,
                        sortOrder = existing.sortOrder,
                        createdAt = existing.createdAt,
                        updatedAt = existing.updatedAt,
                        isNewNote = false,
                        isLoaded = true,
                        hasPersistedOnce = true,
                    )
                } else {
                    val draft = noteRepository.createEmptyDraft()
                    _uiState.value = EditorUiState(
                        noteId = draft.id,
                        sortOrder = draft.sortOrder,
                        createdAt = draft.createdAt,
                        updatedAt = draft.updatedAt,
                        isNewNote = true,
                        isLoaded = true,
                        hasPersistedOnce = false,
                    )
                }
            }
        }
    }

    fun onTitleChange(newTitle: String) {
        val now = System.currentTimeMillis()
        _uiState.update { it.copy(title = newTitle, updatedAt = now, isSaving = true) }
        scheduleAutoSave()
    }

    fun onContentChange(newContent: String) {
        val now = System.currentTimeMillis()
        _uiState.update { it.copy(content = newContent, updatedAt = now, isSaving = true) }
        scheduleAutoSave()
    }

    fun onColorSelected(colorKey: String) {
        val now = System.currentTimeMillis()
        _uiState.update { it.copy(colorKey = colorKey, updatedAt = now) }
        saveImmediately()
    }

    fun onTogglePin() {
        val now = System.currentTimeMillis()
        _uiState.update { it.copy(isPinned = !it.isPinned, updatedAt = now) }
        saveImmediately()
    }

    private fun scheduleAutoSave() {
        autoSaveJob?.cancel()
        autoSaveJob = viewModelScope.launch {
            delay(300L)
            persistCurrentState()
        }
    }

    fun saveImmediately() {
        autoSaveJob?.cancel()
        viewModelScope.launch {
            persistCurrentState()
        }
    }

    fun flushOnExit(onComplete: () -> Unit = {}) {
        autoSaveJob?.cancel()
        viewModelScope.launch {
            withContext(NonCancellable) {
                val state = _uiState.value
                if (!state.isLoaded || state.noteId.isBlank()) return@withContext
                if (state.isBlankNote) {
                    if (state.hasPersistedOnce) {
                        noteRepository.deleteNotes(listOf(state.noteId))
                    }
                } else {
                    persistCurrentState()
                }
            }
            onComplete()
        }
    }

    fun deleteCurrentNote(onDeleted: (NoteEntity?) -> Unit) {
        autoSaveJob?.cancel()
        val state = _uiState.value
        val deletedSnapshot = if (state.hasPersistedOnce && state.noteId.isNotBlank()) {
            NoteEntity(
                id = state.noteId,
                title = state.title,
                content = state.content,
                colorKey = state.colorKey,
                isPinned = state.isPinned,
                sortOrder = state.sortOrder,
                createdAt = state.createdAt,
                updatedAt = state.updatedAt,
            )
        } else {
            null
        }
        viewModelScope.launch {
            withContext(NonCancellable) {
                if (deletedSnapshot != null) {
                    noteRepository.deleteNotes(listOf(deletedSnapshot.id))
                }
            }
            onDeleted(deletedSnapshot)
        }
    }

    private suspend fun persistCurrentState() {
        val state = _uiState.value
        if (!state.isLoaded || state.noteId.isBlank()) return
        if (state.isBlankNote && !state.hasPersistedOnce) {
            _uiState.update { it.copy(isSaving = false) }
            return
        }
        val entity = NoteEntity(
            id = state.noteId,
            title = state.title,
            content = state.content,
            colorKey = state.colorKey,
            isPinned = state.isPinned,
            sortOrder = state.sortOrder,
            createdAt = state.createdAt,
            updatedAt = state.updatedAt,
        )
        noteRepository.saveNote(entity)
        _uiState.update { it.copy(isSaving = false, hasPersistedOnce = true, isNewNote = false) }
    }

    class Factory(
        private val noteRepository: NoteRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return EditorViewModel(noteRepository) as T
        }
    }
}
