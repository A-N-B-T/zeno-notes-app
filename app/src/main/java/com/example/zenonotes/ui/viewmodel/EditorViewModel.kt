package com.example.zenonotes.ui.viewmodel

import androidx.compose.ui.text.TextRange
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
    val externalSelection: TextRange? = null,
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
    val contentSelection: TextRange = TextRange(content.length),
)

private enum class EditBurstKind {
    NONE,
    BODY_INSERT,
    BODY_DELETE,
    TITLE_INSERT,
    TITLE_DELETE,
}

class EditorViewModel(
    private val noteRepository: NoteRepository,
    private val clock: () -> Long = System::currentTimeMillis,
) : ViewModel() {

    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    private var autoSaveJob: Job? = null
    private val undoStack = ArrayDeque<EditorSnapshot>()
    private val redoStack = ArrayDeque<EditorSnapshot>()
    private var currentContentSelection: TextRange = TextRange(0)
    private var lastBurstKind: EditBurstKind = EditBurstKind.NONE
    private var lastBurstCursor: Int = 0
    private var lastEditTimestampMs: Long = 0L

    fun openNote(noteId: String?) {
        autoSaveJob?.cancel()
        undoStack.clear()
        redoStack.clear()
        resetEditBurst()
        currentContentSelection = TextRange(0)
        _uiState.value = EditorUiState(isLoaded = false)

        viewModelScope.launch {
            if (noteId == null) {
                val draft = noteRepository.createEmptyDraft()
                currentContentSelection = TextRange(0)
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
                    currentContentSelection = TextRange(existing.content.length)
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
                    currentContentSelection = TextRange(0)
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

    private fun resetEditBurst() {
        lastBurstKind = EditBurstKind.NONE
        lastBurstCursor = 0
        lastEditTimestampMs = 0L
    }

    private fun clampedSelection(selection: TextRange, textLength: Int): TextRange = TextRange(
        start = selection.start.coerceIn(0, textLength),
        end = selection.end.coerceIn(0, textLength),
    )

    private fun pushUndoSnapshot(
        current: EditorUiState,
        selectionOverride: TextRange? = null,
    ) {
        val sel = clampedSelection(selectionOverride ?: currentContentSelection, current.content.length)
        val snapshot = EditorSnapshot(
            title = current.title,
            content = current.content,
            spans = current.spans,
            checklistItems = current.checklistItems,
            contentSelection = sel,
        )
        if (undoStack.lastOrNull() != snapshot) {
            undoStack.addLast(snapshot)
            if (undoStack.size > 50) undoStack.removeFirst()
        }
        redoStack.clear()
        resetEditBurst()
    }

    fun onTitleChange(newTitle: String) {
        val now = clock()
        _uiState.update { current ->
            val oldTitle = current.title
            if (oldTitle != newTitle) {
                val withinPause = (now - lastEditTimestampMs) in 0L..UNDO_GROUP_PAUSE_MS
                val delta = newTitle.length - oldTitle.length
                if (delta in 1..4 && newTitle.startsWith(oldTitle)) {
                    val inserted = newTitle.substring(oldTitle.length)
                    val isSameBurst = lastBurstKind == EditBurstKind.TITLE_INSERT &&
                        withinPause &&
                        undoStack.isNotEmpty() &&
                        lastBurstCursor == oldTitle.length &&
                        !inserted.contains('\n')
                    if (!isSameBurst) {
                        pushUndoSnapshot(current)
                    } else {
                        redoStack.clear()
                    }
                    lastBurstKind = if (inserted.lastOrNull()?.isWhitespace() == true) {
                        EditBurstKind.NONE
                    } else {
                        EditBurstKind.TITLE_INSERT
                    }
                    lastBurstCursor = newTitle.length
                    lastEditTimestampMs = now
                } else if (delta in -4..-1 && oldTitle.startsWith(newTitle)) {
                    val deleted = oldTitle.substring(newTitle.length)
                    val isSameBurst = lastBurstKind == EditBurstKind.TITLE_DELETE &&
                        withinPause &&
                        undoStack.isNotEmpty() &&
                        lastBurstCursor == oldTitle.length &&
                        !deleted.contains('\n')
                    if (!isSameBurst) {
                        pushUndoSnapshot(current)
                    } else {
                        redoStack.clear()
                    }
                    lastBurstKind = if (deleted.all { it.isWhitespace() }) {
                        EditBurstKind.NONE
                    } else {
                        EditBurstKind.TITLE_DELETE
                    }
                    lastBurstCursor = newTitle.length
                    lastEditTimestampMs = now
                } else {
                    pushUndoSnapshot(current)
                    resetEditBurst()
                    lastEditTimestampMs = now
                }
            }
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

    fun onContentChange(
        newContent: String,
        newSpans: List<RichTextSpan>? = null,
        newSelection: TextRange = TextRange(newContent.length),
    ) {
        val now = clock()
        _uiState.update { current ->
            val oldContent = current.content
            val resolvedSpans = RichTextSpanEngine.normalize(
                spans = newSpans ?: current.spans,
                textLength = newContent.length,
            )
            val clampedNewSel = clampedSelection(newSelection, newContent.length)
            if (oldContent != newContent) {
                val withinPause = (now - lastEditTimestampMs) in 0L..UNDO_GROUP_PAUSE_MS
                val delta = newContent.length - oldContent.length
                val handled = when {
                    delta in 1..4 -> {
                        val insertEnd = clampedNewSel.end.coerceIn(delta, newContent.length)
                        val insertStart = insertEnd - delta
                        val isPureInsert = oldContent.regionMatches(0, newContent, 0, insertStart) &&
                            oldContent.regionMatches(
                                insertStart,
                                newContent,
                                insertEnd,
                                oldContent.length - insertStart,
                            )
                        if (isPureInsert) {
                            val inserted = newContent.substring(insertStart, insertEnd)
                            val startsWithWhitespace = inserted.first().isWhitespace()
                            val endsWithWhitespace = inserted.last().isWhitespace()
                            val allHorizontalSpace = inserted.all { it == ' ' || it == '\t' }
                            val isContiguous = lastBurstKind == EditBurstKind.BODY_INSERT &&
                                withinPause &&
                                undoStack.isNotEmpty() &&
                                lastBurstCursor == insertStart &&
                                !inserted.contains('\n')

                            val shouldCoalesce = isContiguous &&
                                (allHorizontalSpace || !startsWithWhitespace)
                            val wasInWordBurst = lastBurstKind == EditBurstKind.BODY_INSERT
                            if (!shouldCoalesce) {
                                pushUndoSnapshot(current, selectionOverride = TextRange(insertStart))
                            } else {
                                redoStack.clear()
                            }
                            lastBurstKind = when {
                                inserted.contains('\n') -> EditBurstKind.NONE
                                allHorizontalSpace && !wasInWordBurst -> EditBurstKind.BODY_INSERT
                                endsWithWhitespace -> EditBurstKind.NONE
                                else -> EditBurstKind.BODY_INSERT
                            }
                            lastBurstCursor = insertEnd
                            lastEditTimestampMs = now
                            true
                        } else {
                            false
                        }
                    }
                    delta in -4..-1 -> {
                        val removeCount = -delta
                        val delStart = clampedNewSel.start.coerceIn(0, newContent.length)
                        val delEnd = delStart + removeCount
                        val isPureDelete = delEnd <= oldContent.length &&
                            oldContent.regionMatches(0, newContent, 0, delStart) &&
                            oldContent.regionMatches(
                                delEnd,
                                newContent,
                                delStart,
                                newContent.length - delStart,
                            )
                        if (isPureDelete) {
                            val deleted = oldContent.substring(delStart, delEnd)
                            val isContiguous = lastBurstKind == EditBurstKind.BODY_DELETE &&
                                withinPause &&
                                undoStack.isNotEmpty() &&
                                (lastBurstCursor == delEnd || lastBurstCursor == delStart) &&
                                !deleted.contains('\n')
                            if (!isContiguous) {
                                pushUndoSnapshot(current, selectionOverride = TextRange(delEnd))
                            } else {
                                redoStack.clear()
                            }
                            lastBurstKind = if (deleted.contains('\n') || deleted.all { it.isWhitespace() }) {
                                EditBurstKind.NONE
                            } else {
                                EditBurstKind.BODY_DELETE
                            }
                            lastBurstCursor = delStart
                            lastEditTimestampMs = now
                            true
                        } else {
                            false
                        }
                    }
                    else -> false
                }
                if (!handled) {
                    pushUndoSnapshot(current)
                    resetEditBurst()
                    lastEditTimestampMs = now
                }
            } else if (current.spans != resolvedSpans) {
                pushUndoSnapshot(current)
                resetEditBurst()
                lastEditTimestampMs = now
            }
            currentContentSelection = clampedNewSel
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
        val now = clock()
        _uiState.update { current ->
            val normalized = RichTextSpanEngine.normalize(newSpans, current.content.length)
            if (current.spans == normalized) return@update current
            pushUndoSnapshot(current)
            resetEditBurst()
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
        val currentSel = clampedSelection(currentContentSelection, current.content.length)
        redoStack.addLast(
            EditorSnapshot(
                title = current.title,
                content = current.content,
                spans = current.spans,
                checklistItems = current.checklistItems,
                contentSelection = currentSel,
            ),
        )
        resetEditBurst()
        val restoredSel = clampedSelection(previous.contentSelection, previous.content.length)
        currentContentSelection = restoredSel
        val now = clock()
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
                externalSelection = restoredSel,
            )
        }
        scheduleAutoSave()
    }

    fun onRedo() {
        val next = redoStack.removeLastOrNull() ?: return
        val current = _uiState.value
        val currentSel = clampedSelection(currentContentSelection, current.content.length)
        undoStack.addLast(
            EditorSnapshot(
                title = current.title,
                content = current.content,
                spans = current.spans,
                checklistItems = current.checklistItems,
                contentSelection = currentSel,
            ),
        )
        resetEditBurst()
        val restoredSel = clampedSelection(next.contentSelection, next.content.length)
        currentContentSelection = restoredSel
        val now = clock()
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
                externalSelection = restoredSel,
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
            currentContentSelection = TextRange(0)
            current.copy(
                content = "",
                spans = emptyList(),
                checklistItems = createdItems,
                updatedAt = now,
                isSaving = true,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                externalContentVersion = current.externalContentVersion + 1,
                externalSelection = TextRange(0),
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
            val endSel = TextRange(mergedBody.length)
            currentContentSelection = endSel
            current.copy(
                content = mergedBody,
                spans = nextSpans,
                checklistItems = emptyList(),
                updatedAt = now,
                isSaving = true,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                externalContentVersion = current.externalContentVersion + 1,
                externalSelection = endSel,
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
        _uiState.update { it.copy(isPinned = !it.isPinned) }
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
        val snapshot = _uiState.value
        viewModelScope.launch {
            withContext(NonCancellable) {
                if (!snapshot.isLoaded || snapshot.noteId.isBlank()) return@withContext
                if (snapshot.isBlankNote) {
                    if (snapshot.hasPersistedOnce) {
                        noteRepository.deleteNotes(listOf(snapshot.noteId))
                    }
                } else {
                    persistState(snapshot)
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
        persistState(_uiState.value)
    }

    private suspend fun persistState(state: EditorUiState) {
        if (!state.isLoaded || state.noteId.isBlank()) return
        if (state.isBlankNote && !state.hasPersistedOnce) {
            _uiState.update { current ->
                if (current.noteId == state.noteId) current.copy(isSaving = false) else current
            }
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
        _uiState.update { current ->
            if (current.noteId == state.noteId) {
                current.copy(isSaving = false, hasPersistedOnce = true, isNewNote = false)
            } else {
                current
            }
        }
    }

    class Factory(
        private val noteRepository: NoteRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return EditorViewModel(noteRepository = noteRepository) as T
        }
    }

    companion object {
        internal const val UNDO_GROUP_PAUSE_MS = 1_200L
    }
}
