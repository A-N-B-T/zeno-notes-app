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
import java.util.UUID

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
    val externalFocusSegmentKey: String? = null,
    val externalChecklistVersion: Int = 0,
    val externalChecklistFocusId: String? = null,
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
    val attachments: List<NoteAttachment> = emptyList(),
    val contentSelection: TextRange = TextRange(content.length),
)

private enum class EditBurstKind {
    NONE,
    BODY_INSERT,
    BODY_DELETE,
    TITLE_INSERT,
    TITLE_DELETE,
    CHECKLIST_INSERT,
    CHECKLIST_DELETE,
}

class EditorViewModel(
    private val noteRepository: NoteRepository,
    private val clock: () -> Long = System::currentTimeMillis,
) : ViewModel() {

    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    private var autoSaveJob: Job? = null
    private var openNoteJob: Job? = null
    private val undoStack = ArrayDeque<EditorSnapshot>()
    private val redoStack = ArrayDeque<EditorSnapshot>()
    private var currentContentSelection: TextRange = TextRange(0)
    private var lastBurstKind: EditBurstKind = EditBurstKind.NONE
    private var lastBurstCursor: Int = 0
    private var lastEditTimestampMs: Long = 0L
    private var lastChecklistBurstItemId: String? = null
    private var preDragChecklistSnapshot: EditorSnapshot? = null
    private var dragReorderDidChange: Boolean = false

    fun openNote(
        noteId: String?,
        initialNote: NoteEntity? = null,
        nextRegularSortOrder: Int? = null,
    ) {
        autoSaveJob?.cancel()
        openNoteJob?.cancel()
        undoStack.clear()
        redoStack.clear()
        resetEditBurst()
        preDragChecklistSnapshot = null
        dragReorderDidChange = false
        currentContentSelection = TextRange(0)

        // Fast synchronous path: populate EditorUiState immediately before Frame 0 so
        // NoteEditorScreen never renders a blank loading frame, never double-composes,
        // and can request focus / open the keyboard immediately alongside the enter animation.
        if (noteId == null && nextRegularSortOrder != null) {
            val now = clock()
            _uiState.value = EditorUiState(
                noteId = UUID.randomUUID().toString(),
                title = "",
                content = "",
                spans = emptyList(),
                checklistItems = emptyList(),
                colorKey = "default",
                backgroundUri = null,
                attachments = emptyList(),
                isPinned = false,
                sortOrder = nextRegularSortOrder,
                createdAt = now,
                updatedAt = now,
                isNewNote = true,
                isLoaded = true,
                hasPersistedOnce = false,
            )
            return
        }

        if (noteId != null && initialNote != null && initialNote.id == noteId) {
            currentContentSelection = TextRange(initialNote.content.length)
            _uiState.value = EditorUiState(
                noteId = initialNote.id,
                title = initialNote.title,
                content = initialNote.content,
                spans = RichTextSpanEngine.normalize(initialNote.richTextSpans, initialNote.content.length),
                checklistItems = initialNote.checklistItems,
                colorKey = initialNote.colorKey,
                backgroundUri = initialNote.backgroundUri,
                attachments = initialNote.attachments,
                isPinned = initialNote.isPinned,
                sortOrder = initialNote.sortOrder,
                createdAt = initialNote.createdAt,
                updatedAt = initialNote.updatedAt,
                isNewNote = false,
                isLoaded = true,
                hasPersistedOnce = true,
            )
            return
        }

        _uiState.value = EditorUiState(isLoaded = false)

        openNoteJob = viewModelScope.launch {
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
        lastChecklistBurstItemId = null
    }

    private fun resolveChecklistFocusAfterHistoryTransition(
        fromItems: List<ChecklistItem>,
        toItems: List<ChecklistItem>,
    ): String? {
        if (fromItems == toItems || toItems.isEmpty()) return null
        val fromById = fromItems.associateBy { it.id }
        val toById = toItems.associateBy { it.id }

        // 1. Newly restored/added unchecked item (e.g. Undo of delete, Redo of add)
        val addedUnchecked = toItems.firstOrNull { !it.isChecked && it.id !in fromById }
        if (addedUnchecked != null) return addedUnchecked.id

        // 2. Existing unchecked item whose text or formatting changed
        val modifiedUnchecked = toItems.firstOrNull { item ->
            val prev = fromById[item.id]
            !item.isChecked && prev != null && (prev.text != item.text || prev.spans != item.spans)
        }
        if (modifiedUnchecked != null) return modifiedUnchecked.id

        // 3. Item was removed (e.g. Redo of delete, Undo of add) -> focus adjacent unchecked row
        val removed = fromItems.firstOrNull { it.id !in toById }
        if (removed != null) {
            val adjacentId = ChecklistOperations.adjacentVisualItemIdAfterRemoval(
                items = fromItems,
                itemId = removed.id,
                includeCompletedFallback = false,
            )
            if (adjacentId != null && toById[adjacentId]?.isChecked == false) {
                return adjacentId
            }
        }
        return null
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
            attachments = current.attachments,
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
        newAttachments: List<NoteAttachment>? = null,
    ) {
        val now = clock()
        _uiState.update { current ->
            val oldContent = current.content
            val resolvedSpans = RichTextSpanEngine.normalize(
                spans = newSpans ?: current.spans,
                textLength = newContent.length,
            )
            val resolvedAttachments = newAttachments ?: current.attachments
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
            } else if (current.spans != resolvedSpans || current.attachments != resolvedAttachments) {
                pushUndoSnapshot(current)
                resetEditBurst()
                lastEditTimestampMs = now
            }
            currentContentSelection = clampedNewSel
            current.copy(
                content = newContent,
                spans = resolvedSpans,
                attachments = resolvedAttachments,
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
                attachments = current.attachments,
                contentSelection = currentSel,
            ),
        )
        resetEditBurst()
        val restoredSel = clampedSelection(previous.contentSelection, previous.content.length)
        currentContentSelection = restoredSel
        val checklistChanged = current.checklistItems != previous.checklistItems
        val focusChecklistId = if (checklistChanged) {
            resolveChecklistFocusAfterHistoryTransition(current.checklistItems, previous.checklistItems)
        } else {
            null
        }
        val now = clock()
        _uiState.update {
            it.copy(
                title = previous.title,
                content = previous.content,
                spans = previous.spans,
                checklistItems = previous.checklistItems,
                attachments = previous.attachments,
                updatedAt = now,
                isSaving = true,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                externalContentVersion = it.externalContentVersion + 1,
                externalSelection = restoredSel,
                externalFocusSegmentKey = null,
                externalChecklistVersion = if (checklistChanged) it.externalChecklistVersion + 1 else it.externalChecklistVersion,
                externalChecklistFocusId = focusChecklistId,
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
                attachments = current.attachments,
                contentSelection = currentSel,
            ),
        )
        resetEditBurst()
        val restoredSel = clampedSelection(next.contentSelection, next.content.length)
        currentContentSelection = restoredSel
        val checklistChanged = current.checklistItems != next.checklistItems
        val focusChecklistId = if (checklistChanged) {
            resolveChecklistFocusAfterHistoryTransition(current.checklistItems, next.checklistItems)
        } else {
            null
        }
        val now = clock()
        _uiState.update {
            it.copy(
                title = next.title,
                content = next.content,
                spans = next.spans,
                checklistItems = next.checklistItems,
                attachments = next.attachments,
                updatedAt = now,
                isSaving = true,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                externalContentVersion = it.externalContentVersion + 1,
                externalSelection = restoredSel,
                externalFocusSegmentKey = null,
                externalChecklistVersion = if (checklistChanged) it.externalChecklistVersion + 1 else it.externalChecklistVersion,
                externalChecklistFocusId = focusChecklistId,
            )
        }
        scheduleAutoSave()
    }

    fun onAddChecklistItem(
        text: String = "",
        afterItemId: String? = null,
        spans: List<RichTextSpan> = emptyList(),
    ): String {
        val now = clock()
        var createdId = ""
        _uiState.update { current ->
            pushUndoSnapshot(current)
            val (nextItems, created) = ChecklistOperations.addItem(
                items = current.checklistItems,
                text = text,
                afterItemId = afterItemId,
                spans = spans,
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

    fun onSplitChecklistItem(
        itemId: String,
        beforeText: String,
        beforeSpans: List<RichTextSpan>,
        afterText: String,
        afterSpans: List<RichTextSpan>,
        insertAfterItemId: String? = itemId,
    ): String {
        val now = clock()
        var createdId = ""
        _uiState.update { current ->
            pushUndoSnapshot(current)
            val (nextItems, created) = ChecklistOperations.splitItem(
                items = current.checklistItems,
                itemId = itemId,
                beforeText = beforeText,
                beforeSpans = beforeSpans,
                afterText = afterText,
                afterSpans = afterSpans,
                insertAfterItemId = insertAfterItemId,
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

    fun onMergeChecklistItemWithPrevious(itemId: String): Pair<String, Int>? {
        val now = clock()
        var mergeResult: Pair<String, Int>? = null
        _uiState.update { current ->
            val merged = ChecklistOperations.mergeWithPrevious(current.checklistItems, itemId)
                ?: return@update current
            pushUndoSnapshot(current)
            mergeResult = merged.targetItemId to merged.cursorOffset
            current.copy(
                checklistItems = merged.items,
                updatedAt = now,
                isSaving = true,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
            )
        }
        if (mergeResult != null) {
            saveImmediately()
        }
        return mergeResult
    }

    fun onEnableChecklistFromBody(): String {
        val now = clock()
        var focusTargetId = ""
        _uiState.update { current ->
            pushUndoSnapshot(current)
            val createdItems = ChecklistOperations.fromBodyTextWithSpans(current.content, current.spans)
            focusTargetId = createdItems.last().id
            currentContentSelection = TextRange(0)
            val clampedAttachments = current.attachments.map { att ->
                att.copy(anchorOffset = 0, preferPreviousPage = false)
            }
            current.copy(
                content = "",
                spans = emptyList(),
                checklistItems = createdItems,
                attachments = clampedAttachments,
                updatedAt = now,
                isSaving = true,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                externalContentVersion = current.externalContentVersion + 1,
                externalSelection = TextRange(0),
                externalFocusSegmentKey = null,
            )
        }
        saveImmediately()
        return focusTargetId
    }

    fun onDisableChecklistToBody(): String {
        val now = clock()
        var mergedBody = ""
        _uiState.update { current ->
            if (current.checklistItems.isEmpty()) {
                mergedBody = current.content
                return@update current
            }
            pushUndoSnapshot(current)
            val (converted, convertedSpans) = ChecklistOperations.toPlainBodyWithSpans(current.checklistItems)
            val convertedOffset: Int
            mergedBody = when {
                current.content.isBlank() && converted.isBlank() -> {
                    convertedOffset = 0
                    ""
                }
                current.content.isBlank() -> {
                    convertedOffset = 0
                    converted
                }
                converted.isBlank() -> {
                    convertedOffset = 0
                    current.content
                }
                current.content.endsWith("\n") -> {
                    convertedOffset = current.content.length
                    current.content + converted
                }
                else -> {
                    convertedOffset = current.content.length + 1
                    current.content + "\n" + converted
                }
            }
            val shiftedChecklistSpans = if (converted.isBlank()) {
                emptyList()
            } else {
                convertedSpans.map { span ->
                    span.copy(start = span.start + convertedOffset, end = span.end + convertedOffset)
                }
            }
            val baseBodySpans = if (current.content.isBlank()) emptyList() else current.spans
            val nextSpans = RichTextSpanEngine.normalize(baseBodySpans + shiftedChecklistSpans, mergedBody.length)
            val endSel = TextRange(mergedBody.length)
            currentContentSelection = endSel
            val adjustedAttachments = if (current.content.isBlank() && current.attachments.isNotEmpty()) {
                current.attachments.mapIndexed { idx, att ->
                    att.copy(anchorOffset = mergedBody.length, anchorOrder = idx, preferPreviousPage = false)
                }
            } else {
                current.attachments.map { att ->
                    if (att.anchorOffset < 0) {
                        att
                    } else {
                        att.copy(anchorOffset = att.anchorOffset.coerceIn(0, mergedBody.length))
                    }
                }
            }
            current.copy(
                content = mergedBody,
                spans = nextSpans,
                checklistItems = emptyList(),
                attachments = adjustedAttachments,
                updatedAt = now,
                isSaving = true,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                externalContentVersion = current.externalContentVersion + 1,
                externalSelection = endSel,
                externalFocusSegmentKey = null,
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
        val now = clock()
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
        onChecklistItemContentChange(itemId = itemId, newText = newText, newSpans = null)
    }

    fun onChecklistItemContentChange(
        itemId: String,
        newText: String,
        newSpans: List<RichTextSpan>? = null,
        newSelection: TextRange = TextRange(newText.length),
    ) {
        val now = clock()
        _uiState.update { current ->
            val existing = current.checklistItems.firstOrNull { it.id == itemId } ?: return@update current
            val oldText = existing.text
            val resolvedSpans = RichTextSpanEngine.normalize(
                spans = newSpans ?: existing.spans,
                textLength = newText.length,
            )
            if (oldText == newText && existing.spans == resolvedSpans) return@update current

            val clampedNewSel = clampedSelection(newSelection, newText.length)
            if (oldText != newText) {
                val withinPause = (now - lastEditTimestampMs) in 0L..UNDO_GROUP_PAUSE_MS
                val sameItem = lastChecklistBurstItemId == itemId
                val delta = newText.length - oldText.length
                val handled = when {
                    delta in 1..4 -> {
                        val insertEnd = clampedNewSel.end.coerceIn(delta, newText.length)
                        val insertStart = insertEnd - delta
                        val isPureInsert = oldText.regionMatches(0, newText, 0, insertStart) &&
                            oldText.regionMatches(
                                insertStart,
                                newText,
                                insertEnd,
                                oldText.length - insertStart,
                            )
                        if (isPureInsert) {
                            val inserted = newText.substring(insertStart, insertEnd)
                            val startsWithWhitespace = inserted.first().isWhitespace()
                            val endsWithWhitespace = inserted.last().isWhitespace()
                            val allHorizontalSpace = inserted.all { it == ' ' || it == '\t' }
                            val isContiguous = sameItem &&
                                lastBurstKind == EditBurstKind.CHECKLIST_INSERT &&
                                withinPause &&
                                undoStack.isNotEmpty() &&
                                lastBurstCursor == insertStart &&
                                !inserted.contains('\n')
                            val shouldCoalesce = isContiguous &&
                                (allHorizontalSpace || !startsWithWhitespace)
                            val wasInWordBurst = sameItem && lastBurstKind == EditBurstKind.CHECKLIST_INSERT
                            if (!shouldCoalesce) {
                                pushUndoSnapshot(current)
                            } else {
                                redoStack.clear()
                            }
                            lastBurstKind = when {
                                inserted.contains('\n') -> EditBurstKind.NONE
                                allHorizontalSpace && !wasInWordBurst -> EditBurstKind.CHECKLIST_INSERT
                                endsWithWhitespace -> EditBurstKind.NONE
                                else -> EditBurstKind.CHECKLIST_INSERT
                            }
                            lastChecklistBurstItemId = itemId
                            lastBurstCursor = insertEnd
                            lastEditTimestampMs = now
                            true
                        } else {
                            false
                        }
                    }
                    delta in -4..-1 -> {
                        val removeCount = -delta
                        val delStart = clampedNewSel.start.coerceIn(0, newText.length)
                        val delEnd = delStart + removeCount
                        val isPureDelete = delEnd <= oldText.length &&
                            oldText.regionMatches(0, newText, 0, delStart) &&
                            oldText.regionMatches(
                                delEnd,
                                newText,
                                delStart,
                                newText.length - delStart,
                            )
                        if (isPureDelete) {
                            val deleted = oldText.substring(delStart, delEnd)
                            val isContiguous = sameItem &&
                                lastBurstKind == EditBurstKind.CHECKLIST_DELETE &&
                                withinPause &&
                                undoStack.isNotEmpty() &&
                                (lastBurstCursor == delEnd || lastBurstCursor == delStart) &&
                                !deleted.contains('\n')
                            if (!isContiguous) {
                                pushUndoSnapshot(current)
                            } else {
                                redoStack.clear()
                            }
                            lastBurstKind = if (deleted.contains('\n') || deleted.all { it.isWhitespace() }) {
                                EditBurstKind.NONE
                            } else {
                                EditBurstKind.CHECKLIST_DELETE
                            }
                            lastChecklistBurstItemId = itemId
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
            } else {
                pushUndoSnapshot(current)
                resetEditBurst()
                lastEditTimestampMs = now
            }

            val nextItems = ChecklistOperations.updateItemContent(
                items = current.checklistItems,
                itemId = itemId,
                newText = newText,
                newSpans = resolvedSpans,
            )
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

    fun onChecklistItemSpansChange(itemId: String, newSpans: List<RichTextSpan>) {
        val now = clock()
        _uiState.update { current ->
            val existing = current.checklistItems.firstOrNull { it.id == itemId } ?: return@update current
            val normalized = RichTextSpanEngine.normalize(newSpans, existing.text.length)
            if (existing.spans == normalized) return@update current
            pushUndoSnapshot(current)
            resetEditBurst()
            val nextItems = ChecklistOperations.updateSpans(current.checklistItems, itemId, normalized)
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

    fun onBeginChecklistReorder() {
        val current = _uiState.value
        val sel = clampedSelection(currentContentSelection, current.content.length)
        preDragChecklistSnapshot = EditorSnapshot(
            title = current.title,
            content = current.content,
            spans = current.spans,
            checklistItems = current.checklistItems,
            attachments = current.attachments,
            contentSelection = sel,
        )
        dragReorderDidChange = false
    }

    fun onReorderActiveChecklistItem(fromActiveIndex: Int, toActiveIndex: Int) {
        applyChecklistSectionReorder(
            fromIndex = fromActiveIndex,
            toIndex = toActiveIndex,
            reorder = ChecklistOperations::reorderActiveItem,
        )
    }

    fun onReorderCompletedChecklistItem(fromCompletedIndex: Int, toCompletedIndex: Int) {
        applyChecklistSectionReorder(
            fromIndex = fromCompletedIndex,
            toIndex = toCompletedIndex,
            reorder = ChecklistOperations::reorderCompletedItem,
        )
    }

    private fun applyChecklistSectionReorder(
        fromIndex: Int,
        toIndex: Int,
        reorder: (List<ChecklistItem>, Int, Int) -> List<ChecklistItem>,
    ) {
        if (fromIndex == toIndex) return
        val now = clock()
        _uiState.update { current ->
            val reordered = reorder(current.checklistItems, fromIndex, toIndex)
            if (reordered == current.checklistItems) return@update current
            val pendingSnap = preDragChecklistSnapshot
            if (pendingSnap != null) {
                if (undoStack.lastOrNull() != pendingSnap) {
                    undoStack.addLast(pendingSnap)
                    if (undoStack.size > 50) undoStack.removeFirst()
                }
                redoStack.clear()
                resetEditBurst()
                preDragChecklistSnapshot = null
            } else if (!dragReorderDidChange) {
                pushUndoSnapshot(current)
            }
            dragReorderDidChange = true
            current.copy(
                checklistItems = reordered,
                updatedAt = now,
                isSaving = true,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
            )
        }
    }

    fun onFinishChecklistReorder() {
        val changed = dragReorderDidChange
        preDragChecklistSnapshot = null
        dragReorderDidChange = false
        if (changed) {
            saveImmediately()
        }
    }

    fun onToggleChecklistItem(itemId: String) {
        val target = _uiState.value.checklistItems.firstOrNull { it.id == itemId } ?: return
        if (!ChecklistOperations.canToggleChecked(target)) return
        val now = System.currentTimeMillis()
        _uiState.update { current ->
            val currentTarget = current.checklistItems.firstOrNull { it.id == itemId } ?: return@update current
            if (!ChecklistOperations.canToggleChecked(currentTarget)) return@update current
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
        val now = clock()
        _uiState.update { current ->
            pushUndoSnapshot(current)
            current.copy(
                attachments = current.attachments + attachment,
                updatedAt = now,
                isSaving = true,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
            )
        }
        saveImmediately()
    }

    fun onApplyInlineAttachmentChange(
        newContent: String,
        newSpans: List<RichTextSpan>,
        newAttachments: List<NoteAttachment>,
        newSelection: TextRange,
        focusSegmentKey: String? = null,
    ) {
        val now = clock()
        _uiState.update { current ->
            pushUndoSnapshot(current)
            val normalizedSpans = RichTextSpanEngine.normalize(newSpans, newContent.length)
            val clampedSel = clampedSelection(newSelection, newContent.length)
            currentContentSelection = clampedSel
            current.copy(
                content = newContent,
                spans = normalizedSpans,
                attachments = newAttachments,
                updatedAt = now,
                isSaving = true,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                externalContentVersion = current.externalContentVersion + 1,
                externalSelection = clampedSel,
                externalFocusSegmentKey = focusSegmentKey,
            )
        }
        saveImmediately()
    }

    fun onRemoveAttachment(attachmentId: String) {
        val now = clock()
        _uiState.update { current ->
            pushUndoSnapshot(current)
            current.copy(
                attachments = current.attachments.filterNot { it.id == attachmentId },
                updatedAt = now,
                isSaving = true,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
            )
        }
        saveImmediately()
    }

    fun isAttachmentReferencedInHistory(filePath: String): Boolean {
        if (_uiState.value.attachments.any { it.filePath == filePath }) return true
        if (undoStack.any { snap -> snap.attachments.any { it.filePath == filePath } }) return true
        if (redoStack.any { snap -> snap.attachments.any { it.filePath == filePath } }) return true
        return false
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
