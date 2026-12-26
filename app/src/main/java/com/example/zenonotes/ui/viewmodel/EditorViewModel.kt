package com.example.zenonotes.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.zenonotes.data.local.NoteAttachment
import com.example.zenonotes.data.local.NoteAttachmentCodec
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
    val backgroundUri: String? = null,
    val attachments: List<NoteAttachment> = emptyList(),
    val isPinned: Boolean = false,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isNewNote: Boolean = true,
    val isLoaded: Boolean = false,
    val isSaving: Boolean = false,
    val hasPersistedOnce: Boolean = false,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
) {
    val isBlankNote: Boolean
        get() = title.isBlank() && content.isBlank() && backgroundUri.isNullOrBlank() && attachments.isEmpty()
}

class EditorViewModel(
    private val noteRepository: NoteRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    private var autoSaveJob: Job? = null
    private val undoStack = ArrayDeque<Pair<String, String>>()
    private val redoStack = ArrayDeque<Pair<String, String>>()

    fun openNote(noteId: String?) {
        autoSaveJob?.cancel()
        undoStack.clear()
        redoStack.clear()
        _uiState.value = EditorUiState(isLoaded = false)

        viewModelScope.launch {
            if (noteId == null) {
                val draft = noteRepository.createEmptyDraft()
                _uiState.value = EditorUiState(
                    noteId = draft.id,
                    title = "",
                    content = "",
                    colorKey = draft.colorKey,
                    backgroundUri = null,
                    attachments = emptyList(),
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
                        backgroundUri = existing.backgroundUri,
                        attachments = existing.attachments,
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

    private fun pushUndoSnapshot(current: EditorUiState) {
        val snapshot = current.title to current.content
        if (undoStack.lastOrNull() != snapshot) {
            undoStack.addLast(snapshot)
            if (undoStack.size > 50) undoStack.removeFirst()
        }
        redoStack.clear()
    }

    fun onTitleChange(newTitle: String) {
        val now = System.currentTimeMillis()
        _uiState.update { current ->
            if (current.title != newTitle) pushUndoSnapshot(current)
            current.copy(
                title = newTitle,
                updatedAt = now,
                isSaving = true,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
            )
        }
        scheduleAutoSave()
    }

    fun onContentChange(newContent: String) {
        val now = System.currentTimeMillis()
        _uiState.update { current ->
            if (current.content != newContent) pushUndoSnapshot(current)
            current.copy(
                content = newContent,
                updatedAt = now,
                isSaving = true,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
            )
        }
        scheduleAutoSave()
    }

    fun onUndo() {
        val previous = undoStack.removeLastOrNull() ?: return
        val current = _uiState.value
        redoStack.addLast(current.title to current.content)
        val now = System.currentTimeMillis()
        _uiState.update {
            it.copy(
                title = previous.first,
                content = previous.second,
                updatedAt = now,
                isSaving = true,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
            )
        }
        scheduleAutoSave()
    }

    fun onRedo() {
        val next = redoStack.removeLastOrNull() ?: return
        val current = _uiState.value
        undoStack.addLast(current.title to current.content)
        val now = System.currentTimeMillis()
        _uiState.update {
            it.copy(
                title = next.first,
                content = next.second,
                updatedAt = now,
                isSaving = true,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
            )
        }
        scheduleAutoSave()
    }

    fun onAddAttachment(attachment: NoteAttachment) {
        val now = System.currentTimeMillis()
        _uiState.update { current ->
            current.copy(
                attachments = current.attachments + attachment,
                updatedAt = now,
                isSaving = true,
            )
        }
        saveImmediately()
    }

    fun onRemoveAttachment(attachmentId: String) {
        val now = System.currentTimeMillis()
        _uiState.update { current ->
            current.copy(
                attachments = current.attachments.filterNot { it.id == attachmentId },
                updatedAt = now,
                isSaving = true,
            )
        }
        saveImmediately()
    }

    fun onColorSelected(colorKey: String) {
        val now = System.currentTimeMillis()
        _uiState.update { it.copy(colorKey = colorKey, updatedAt = now) }
        saveImmediately()
    }

    fun onBackgroundSelected(backgroundUri: String?) {
        val now = System.currentTimeMillis()
        _uiState.update { it.copy(backgroundUri = backgroundUri, updatedAt = now) }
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
        val shouldTrash = state.noteId.isNotBlank() && (state.hasPersistedOnce || !state.isBlankNote)
        val deletedSnapshot = if (shouldTrash) {
            NoteEntity(
                id = state.noteId,
                title = state.title,
                content = state.content,
                colorKey = state.colorKey,
                isPinned = state.isPinned,
                sortOrder = state.sortOrder,
                createdAt = state.createdAt,
                updatedAt = state.updatedAt,
                backgroundUri = state.backgroundUri,
                attachmentsJson = NoteAttachmentCodec.encode(state.attachments),
                deletedAt = System.currentTimeMillis(),
            )
        } else {
            null
        }
        viewModelScope.launch {
            withContext(NonCancellable) {
                if (deletedSnapshot != null) {
                    if (!state.hasPersistedOnce) {
                        noteRepository.saveNote(deletedSnapshot.copy(deletedAt = null))
                    }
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
            backgroundUri = state.backgroundUri,
            attachmentsJson = NoteAttachmentCodec.encode(state.attachments),
            deletedAt = null,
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
