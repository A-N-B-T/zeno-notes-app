package com.example.zenonotes.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.zenonotes.data.local.ChecklistCodec
import com.example.zenonotes.data.local.ChecklistItem
import com.example.zenonotes.data.local.ChecklistOperations
import com.example.zenonotes.data.local.NoteAttachment
import com.example.zenonotes.data.local.NoteAttachmentCodec
import com.example.zenonotes.data.local.NoteEntity
import com.example.zenonotes.data.local.RichTextCodec
import com.example.zenonotes.data.local.RichTextSpan
import com.example.zenonotes.data.local.RichTextSpanEngine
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
    val spans: List<RichTextSpan> = emptyList(),
    val checklistItems: List<ChecklistItem> = emptyList(),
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
    val externalContentVersion: Int = 0,
) {
    val isBlankNote: Boolean
        get() = title.isBlank() &&
            content.isBlank() &&
            checklistItems.none { it.text.isNotBlank() } &&
            backgroundUri.isNullOrBlank() &&
            attachments.isEmpty()
}

private data class EditorSnapshot(
    val title: String,
    val content: String,
    val spans: List<RichTextSpan>,
    val checklistItems: List<ChecklistItem>,
)

class EditorViewModel(
    private val noteRepository: NoteRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    private var autoSaveJob: Job? = null
    private val undoStack = ArrayDeque<EditorSnapshot>()
    private val redoStack = ArrayDeque<EditorSnapshot>()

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
                    spans = emptyList(),
                    checklistItems = emptyList(),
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
                        spans = RichTextSpanEngine.normalize(existing.richTextSpans, existing.content.length),
                        checklistItems = existing.checklistItems,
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
        val snapshot = EditorSnapshot(
            title = current.title,
            content = current.content,
            spans = current.spans,
            checklistItems = current.checklistItems,
        )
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

    fun onContentChange(newContent: String, newSpans: List<RichTextSpan>? = null) {
        val now = System.currentTimeMillis()
        _uiState.update { current ->
            val resolvedSpans = RichTextSpanEngine.normalize(
                spans = newSpans ?: current.spans,
                textLength = newContent.length,
            )
            if (current.content != newContent || current.spans != resolvedSpans) {
                pushUndoSnapshot(current)
            }
            current.copy(
                content = newContent,
                spans = resolvedSpans,
                updatedAt = now,
                isSaving = true,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
            )
        }
        scheduleAutoSave()
    }

    fun onSpansChange(newSpans: List<RichTextSpan>) {
        val now = System.currentTimeMillis()
        _uiState.update { current ->
            val normalized = RichTextSpanEngine.normalize(newSpans, current.content.length)
            if (current.spans == normalized) return@update current
            pushUndoSnapshot(current)
            current.copy(
                spans = normalized,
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
        redoStack.addLast(EditorSnapshot(current.title, current.content, current.spans, current.checklistItems))
        val now = System.currentTimeMillis()
        _uiState.update {
            it.copy(
                title = previous.title,
                content = previous.content,
                spans = previous.spans,
                checklistItems = previous.checklistItems,
                updatedAt = now,
                isSaving = true,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                externalContentVersion = it.externalContentVersion + 1,
            )
        }
        scheduleAutoSave()
    }

    fun onRedo() {
        val next = redoStack.removeLastOrNull() ?: return
        val current = _uiState.value
        undoStack.addLast(EditorSnapshot(current.title, current.content, current.spans, current.checklistItems))
        val now = System.currentTimeMillis()
        _uiState.update {
            it.copy(
                title = next.title,
                content = next.content,
                spans = next.spans,
                checklistItems = next.checklistItems,
                updatedAt = now,
                isSaving = true,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                externalContentVersion = it.externalContentVersion + 1,
            )
        }
        scheduleAutoSave()
    }

    fun onAddChecklistItem(text: String = "", afterItemId: String? = null): String {
        val now = System.currentTimeMillis()
        var createdId = ""
        _uiState.update { current ->
            pushUndoSnapshot(current)
            val (nextItems, created) = ChecklistOperations.addItem(
                items = current.checklistItems,
                text = text,
                afterItemId = afterItemId,
            )
            createdId = created.id
            current.copy(
                checklistItems = nextItems,
                updatedAt = now,
                isSaving = true,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
            )
        }
        scheduleAutoSave()
        return createdId
    }

    fun onEnableChecklistFromBody(): String {
        val now = System.currentTimeMillis()
        var focusTargetId = ""
        _uiState.update { current ->
            pushUndoSnapshot(current)
            val createdItems = ChecklistOperations.fromBodyText(current.content)
            focusTargetId = createdItems.last().id
            current.copy(
                content = "",
                spans = emptyList(),
                checklistItems = createdItems,
                updatedAt = now,
                isSaving = true,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                externalContentVersion = current.externalContentVersion + 1,
            )
        }
        saveImmediately()
        return focusTargetId
    }

    fun onDisableChecklistToBody(): String {
        val now = System.currentTimeMillis()
        var mergedBody = ""
        _uiState.update { current ->
            if (current.checklistItems.isEmpty()) {
                mergedBody = current.content
                return@update current
            }
            pushUndoSnapshot(current)
            val converted = ChecklistOperations.toPlainBodyLines(current.checklistItems).joinToString("\n")
            mergedBody = when {
                current.content.isBlank() && converted.isBlank() -> ""
                current.content.isBlank() -> converted
                converted.isBlank() -> current.content
                current.content.endsWith("\n") -> current.content + converted
                else -> current.content + "\n" + converted
            }
            val nextSpans = if (current.content.isBlank()) {
                emptyList()
            } else {
                RichTextSpanEngine.normalize(current.spans, mergedBody.length)
            }
            current.copy(
                content = mergedBody,
                spans = nextSpans,
                checklistItems = emptyList(),
                updatedAt = now,
                isSaving = true,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                externalContentVersion = current.externalContentVersion + 1,
            )
        }
        saveImmediately()
        return mergedBody
    }

    fun onConvertBodyLineToChecklist(
        updatedContent: String,
        updatedSpans: List<RichTextSpan>,
        lineText: String,
    ): String {
        val now = System.currentTimeMillis()
        var createdId = ""
        _uiState.update { current ->
            pushUndoSnapshot(current)
            val normalizedSpans = RichTextSpanEngine.normalize(updatedSpans, updatedContent.length)
            val (nextItems, created) = ChecklistOperations.addItem(
                items = current.checklistItems,
                text = lineText,
                afterItemId = null,
            )
            createdId = created.id
            current.copy(
                content = updatedContent,
                spans = normalizedSpans,
                checklistItems = nextItems,
                updatedAt = now,
                isSaving = true,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
            )
        }
        saveImmediately()
        return createdId
    }

    fun onChecklistItemTextChange(itemId: String, newText: String) {
        val now = System.currentTimeMillis()
        _uiState.update { current ->
            val existing = current.checklistItems.firstOrNull { it.id == itemId } ?: return@update current
            if (existing.text == newText) return@update current
            pushUndoSnapshot(current)
            val nextItems = ChecklistOperations.updateText(current.checklistItems, itemId, newText)
            current.copy(
                checklistItems = nextItems,
                updatedAt = now,
                isSaving = true,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
            )
        }
        scheduleAutoSave()
    }

    fun onToggleChecklistItem(itemId: String) {
        val now = System.currentTimeMillis()
        _uiState.update { current ->
            if (current.checklistItems.none { it.id == itemId }) return@update current
            pushUndoSnapshot(current)
            val nextItems = ChecklistOperations.toggleChecked(current.checklistItems, itemId)
            current.copy(
                checklistItems = nextItems,
                updatedAt = now,
                isSaving = true,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
            )
        }
        saveImmediately()
    }

    fun onRemoveChecklistItem(itemId: String) {
        val now = System.currentTimeMillis()
        _uiState.update { current ->
            if (current.checklistItems.none { it.id == itemId }) return@update current
            pushUndoSnapshot(current)
            val nextItems = ChecklistOperations.removeItem(current.checklistItems, itemId)
            current.copy(
                checklistItems = nextItems,
                updatedAt = now,
                isSaving = true,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
            )
        }
        saveImmediately()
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
                formattingJson = RichTextCodec.encode(state.spans),
                checklistJson = ChecklistCodec.encode(state.checklistItems),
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
            formattingJson = RichTextCodec.encode(state.spans),
            checklistJson = ChecklistCodec.encode(state.checklistItems),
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
