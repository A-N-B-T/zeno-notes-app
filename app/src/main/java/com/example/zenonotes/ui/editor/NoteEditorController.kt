package com.example.zenonotes.ui.editor

import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.view.View
import android.view.inputmethod.InputMethodManager
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.automirrored.rounded.FormatIndentDecrease
import androidx.compose.material.icons.automirrored.rounded.FormatIndentIncrease
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import com.example.zenonotes.data.local.ChecklistItem
import com.example.zenonotes.data.local.ChecklistOperations
import com.example.zenonotes.data.local.NoteAttachment
import com.example.zenonotes.data.local.RichTextSpan
import com.example.zenonotes.data.local.RichTextSpanEngine
import com.example.zenonotes.data.local.RichTextStyle
import com.example.zenonotes.data.preferences.EditorPageViewMode
import com.example.zenonotes.ui.util.EditorListHelper
import com.example.zenonotes.ui.util.ImeRewriteReconciliation
import com.example.zenonotes.ui.util.InlineDocumentBlock
import com.example.zenonotes.ui.util.InlineDocumentEngine
import com.example.zenonotes.ui.util.InlineTextSegment
import com.example.zenonotes.ui.util.ListEditResult
import com.example.zenonotes.ui.util.NoteAttachmentManager
import com.example.zenonotes.ui.util.NoteBackgroundManager
import com.example.zenonotes.ui.util.NoteFormatters
import com.example.zenonotes.ui.util.NotePage
import com.example.zenonotes.ui.util.NotePaginator
import com.example.zenonotes.ui.util.PendingImeRewrite
import com.example.zenonotes.ui.util.SmoothImeController
import com.example.zenonotes.ui.viewmodel.EditorUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.io.File

internal enum class ToolbarColorTarget {
    TEXT,
    HIGHLIGHT,
    NOTE_BACKGROUND,
}

internal data class AttachmentMenuRequest(
    val attachment: NoteAttachment,
    val anchorInRoot: Offset,
    val onBeforeDelete: (() -> Unit)? = null,
)

internal data class PendingAttachmentInsertTarget(
    val segmentKey: String,
    val localCursorOffset: Int,
    val horizontalPageIndex: Int?,
    val preferPreviousPage: Boolean,
)

internal data class SegmentEditOutcome(
    val fieldValue: TextFieldValue,
    val rawStart: Int,
    val rawEnd: Int,
    val fullText: String,
    val globalSelection: TextRange,
    val textChanged: Boolean,
)

internal fun mapGlobalSelectionToSegment(
    globalSelection: TextRange,
    segment: InlineTextSegment,
): TextRange {
    val len = segment.displayText.length
    val segStart = segment.rawStart
    val segEnd = segStart + len
    val gStart = minOf(globalSelection.start, globalSelection.end)
    val gEnd = maxOf(globalSelection.start, globalSelection.end)
    return when {
        gStart >= segStart && gEnd <= segEnd -> TextRange(
            (globalSelection.start - segStart).coerceIn(0, len),
            (globalSelection.end - segStart).coerceIn(0, len),
        )
        gEnd <= segStart -> TextRange(0)
        gStart >= segEnd -> TextRange(len)
        else -> TextRange(
            (globalSelection.start - segStart).coerceIn(0, len),
            (globalSelection.end - segStart).coerceIn(0, len),
        )
    }
}

/**
 * Pure note-scoped editor state, keyed per `noteId` so switching notes resets transient editing
 * buffers without bloating `NoteEditorScreen` into a monolithic Composable.
 */
@Stable
internal class NoteEditorSessionState(
    initialContent: String,
    initialSpans: List<RichTextSpan>,
    initialAttachments: List<NoteAttachment>,
) {
    var fontSizeSp by mutableIntStateOf(16)
    var textAlign by mutableStateOf(TextAlign.Start)
    var typingStyle by mutableStateOf(RichTextStyle())
    var bodyTextFieldValue by mutableStateOf(TextFieldValue(initialContent, TextRange(initialContent.length)))
    var localSpans by mutableStateOf(initialSpans)
    var localAttachments by mutableStateOf(initialAttachments)
    var globalBodySelection by mutableStateOf(TextRange(initialContent.length))
    var activeSegmentKey by mutableStateOf(InlineDocumentEngine.START_SEGMENT_KEY)
    var lastFocusedHorizontalPageIndex by mutableStateOf<Int?>(null)
    var currentHorizontalPageIndex by mutableIntStateOf(0)
    var currentHorizontalPages by mutableStateOf<List<NotePage>>(emptyList())
    var currentHorizontalPageAtCapacity by mutableStateOf(false)
    var pendingAttachmentInsertTarget by mutableStateOf<PendingAttachmentInsertTarget?>(null)
    var pendingSegmentFocusKey by mutableStateOf<String?>(null)
    var pendingSegmentSelectionOverride by mutableStateOf<Pair<String, TextRange>?>(null)
    var segmentSelectionSyncNonce by mutableIntStateOf(0)
    var pendingScrollToSegmentKey by mutableStateOf<String?>(null)
    var pendingScrollToSegmentNonce by mutableIntStateOf(0)
    var savedSelectionBeforeColorModal by mutableStateOf<TextRange?>(null)
    var savedChecklistItemIdBeforeColorModal by mutableStateOf<String?>(null)
    var savedChecklistSelectionBeforeColorModal by mutableStateOf<TextRange?>(null)
    var restoreBodyFocusAfterColorModal by mutableStateOf(false)
    var isBodyFocused by mutableStateOf(false)
    var focusedChecklistItemId by mutableStateOf<String?>(null)
    var lastFormattedChecklistItemId by mutableStateOf<String?>(null)
    var checklistSelections by mutableStateOf<Map<String, TextRange>>(emptyMap())
    var pendingChecklistSelectionOverride by mutableStateOf<Pair<String, TextRange>?>(null)
    var pendingChecklistFocusId by mutableStateOf<String?>(null)
    var bodyFocusRequestNonce by mutableIntStateOf(0)
    var checklistFocusRequestNonce by mutableIntStateOf(0)
    var horizontalEditNonce by mutableIntStateOf(0)
    var horizontalEditStayOnPinnedPage by mutableStateOf(false)
    var pendingBodyImeRewrite by mutableStateOf<PendingImeRewrite?>(null)
    var pendingBodyImeRewriteSegmentKey by mutableStateOf<String?>(null)
    var bodyImeResyncNonce by mutableIntStateOf(0)
    var isCompletedExpanded by mutableStateOf(true)
    var isChecklistReorderMode by mutableStateOf(false)
    var isChecklistDragActive by mutableStateOf(false)
}

/**
 * Transient overlay, menu, anchor-position, and Find-in-Note state shared across editor layers.
 */
@Stable
internal class NoteEditorOverlayState {
    var isExitingEditor by mutableStateOf(false)
    var showOverflowMenu by mutableStateOf(false)
    var showInsertMenu by mutableStateOf(false)
    var showFontSizeMenu by mutableStateOf(false)
    var showAlignmentMenu by mutableStateOf(false)
    var showSketchPad by mutableStateOf(false)
    var activeToolbarColorPicker by mutableStateOf<ToolbarColorTarget?>(null)
    var customColorModalTarget by mutableStateOf<ToolbarColorTarget?>(null)
    var attachmentMenuRequest by mutableStateOf<AttachmentMenuRequest?>(null)
    var pendingCameraFile by mutableStateOf<File?>(null)
    var rootLeftPx by mutableFloatStateOf(0f)
    var rootTopPx by mutableFloatStateOf(0f)
    var fontSizeAnchorCenterXPx by mutableFloatStateOf(0f)
    var alignmentAnchorCenterXPx by mutableFloatStateOf(0f)
    var isFindBarOpen by mutableStateOf(false)
    var findQuery by mutableStateOf("")
    var activeMatchIndex by mutableIntStateOf(0)

    val hideCursorHandles: Boolean
        get() = showOverflowMenu ||
            customColorModalTarget != null ||
            showSketchPad ||
            attachmentMenuRequest != null

    fun resetForNewNote() {
        showOverflowMenu = false
        showInsertMenu = false
        showFontSizeMenu = false
        showAlignmentMenu = false
        showSketchPad = false
        activeToolbarColorPicker = null
        customColorModalTarget = null
        attachmentMenuRequest = null
        isFindBarOpen = false
        findQuery = ""
        activeMatchIndex = 0
    }
}

@Stable
internal class NoteEditorCallbacks(
    var onAddRecentCustomColor: (Long) -> Unit,
    var onTitleChange: (String) -> Unit,
    var onContentChange: (String, List<RichTextSpan>?, TextRange, List<NoteAttachment>?) -> Unit,
    var onApplyInlineAttachmentChange: (String, List<RichTextSpan>, List<NoteAttachment>, TextRange, String?) -> Unit,
    var isAttachmentReferencedInHistory: (String) -> Boolean,
    var onSpansChange: (List<RichTextSpan>) -> Unit,
    var onAddChecklistItem: (text: String, afterItemId: String?, spans: List<RichTextSpan>) -> String,
    var onSplitChecklistItem: (
        itemId: String,
        beforeText: String,
        beforeSpans: List<RichTextSpan>,
        afterText: String,
        afterSpans: List<RichTextSpan>,
        insertAfterItemId: String?,
    ) -> String,
    var onMergeChecklistItemWithPrevious: (String) -> Pair<String, Int>?,
    var onEnableChecklistFromBody: () -> String,
    var onDisableChecklistToBody: () -> String,
    var onChecklistItemContentChange: (String, String, List<RichTextSpan>?, TextRange) -> Unit,
    var onChecklistItemSpansChange: (String, List<RichTextSpan>) -> Unit,
    var onToggleChecklistItem: (String) -> Unit,
    var onRemoveChecklistItem: (String) -> Unit,
    var onBeginChecklistReorder: () -> Unit,
    var onReorderActiveChecklistItem: (Int, Int) -> Unit,
    var onReorderCompletedChecklistItem: (Int, Int) -> Unit,
    var onFinishChecklistReorder: () -> Unit,
    var onUndo: () -> Unit,
    var onRedo: () -> Unit,
    var onAddAttachment: (NoteAttachment) -> Unit,
    var onRemoveAttachment: (String) -> Unit,
    var onColorChange: (String) -> Unit,
    var onBackgroundChange: (String?) -> Unit,
    var onPageViewSelect: (EditorPageViewMode) -> Unit,
    var onTogglePin: () -> Unit,
    var onDeleteNote: () -> Unit,
    var onSaveImmediately: () -> Unit,
    var onShowToast: (String) -> Unit,
    var onBack: () -> Unit,
)

/**
 * Coordinates all non-composable editor actions (rich-text spans, inline attachments, checklists,
 * list continuations, keyboard dismissal, and overlay transitions) as compact normal Kotlin methods
 * so ART compiles every method cleanly instead of hitting the 16K-instruction limit on a monolithic
 * `NoteEditorScreen` Composable.
 */
@Stable
internal class NoteEditorController(
    val overlay: NoteEditorOverlayState,
    val titleFocusRequester: FocusRequester,
    val bodyFocusRequester: FocusRequester,
    val findFocusRequester: FocusRequester,
) {
    lateinit var session: NoteEditorSessionState
    lateinit var callbacks: NoteEditorCallbacks
    lateinit var uiState: EditorUiState
    var pageViewMode: EditorPageViewMode = EditorPageViewMode.VERTICAL
    var isEditorVisible: Boolean = true
    lateinit var context: Context
    lateinit var view: View
    lateinit var focusManager: FocusManager
    var keyboardController: SoftwareKeyboardController? = null
    var smoothImeController: SmoothImeController? = null
    lateinit var scope: CoroutineScope

    fun bind(
        session: NoteEditorSessionState,
        callbacks: NoteEditorCallbacks,
        uiState: EditorUiState,
        pageViewMode: EditorPageViewMode,
        isEditorVisible: Boolean,
        context: Context,
        view: View,
        focusManager: FocusManager,
        keyboardController: SoftwareKeyboardController?,
        smoothImeController: SmoothImeController?,
        scope: CoroutineScope,
    ) {
        this.session = session
        this.callbacks = callbacks
        this.uiState = uiState
        this.pageViewMode = pageViewMode
        this.isEditorVisible = isEditorVisible
        this.context = context
        this.view = view
        this.focusManager = focusManager
        this.keyboardController = keyboardController
        this.smoothImeController = smoothImeController
        this.scope = scope
    }

    fun showEditorToast(message: String) {
        callbacks.onShowToast(message)
    }

    fun dismissKeyboardNow(clearFocusOnlyWhileExiting: Boolean = false) {
        val ime = smoothImeController
        if (ime != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            ime.hideImeSmoothly(anchorView = view) {
                if (!clearFocusOnlyWhileExiting || overlay.isExitingEditor) {
                    focusManager.clearFocus(force = true)
                }
            }
        } else {
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                view.windowInsetsController?.hide(android.view.WindowInsets.Type.ime())
            } else {
                val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                imm?.hideSoftInputFromWindow(view.windowToken, 0)
            }
        }
    }

    fun activeChecklistTargetId(checklistItems: List<ChecklistItem> = uiState.checklistItems): String? = when {
        session.isBodyFocused -> null
        session.focusedChecklistItemId != null && checklistItems.any { it.id == session.focusedChecklistItemId } ->
            session.focusedChecklistItemId
        session.lastFormattedChecklistItemId != null && checklistItems.any { it.id == session.lastFormattedChecklistItemId } ->
            session.lastFormattedChecklistItemId
        checklistItems.isNotEmpty() && session.bodyTextFieldValue.text.isEmpty() ->
            ChecklistOperations.activeItems(checklistItems).lastOrNull()?.id
                ?: checklistItems.lastOrNull()?.id
        else -> null
    }

    fun activeChecklistItem(checklistItems: List<ChecklistItem> = uiState.checklistItems): ChecklistItem? {
        val id = activeChecklistTargetId(checklistItems) ?: return null
        return checklistItems.firstOrNull { it.id == id }
    }

    fun activeChecklistSelection(item: ChecklistItem?): TextRange {
        if (item == null) return TextRange(0)
        val raw = session.checklistSelections[item.id] ?: TextRange(item.text.length)
        return TextRange(
            raw.start.coerceIn(0, item.text.length),
            raw.end.coerceIn(0, item.text.length),
        )
    }

    fun requestBodyFocus(
        segmentKey: String? = null,
        selectionOverride: TextRange? = null,
    ) {
        session.focusedChecklistItemId = null
        session.lastFormattedChecklistItemId = null
        session.pendingChecklistFocusId = null
        val resolvedKey = segmentKey ?: session.activeSegmentKey
        session.activeSegmentKey = resolvedKey
        session.pendingSegmentFocusKey = resolvedKey
        if (selectionOverride != null) {
            session.pendingSegmentSelectionOverride = resolvedKey to selectionOverride
            session.segmentSelectionSyncNonce++
        }
        session.bodyFocusRequestNonce++
    }

    fun requestChecklistFocus(itemId: String, selectionOverride: TextRange? = null) {
        if (selectionOverride != null) {
            session.pendingChecklistSelectionOverride = itemId to selectionOverride
        }
        session.pendingChecklistFocusId = itemId
        session.checklistFocusRequestNonce++
    }

    fun handleSelectNoteColor(colorKey: String) {
        val previousBg = uiState.backgroundUri
        callbacks.onColorChange(colorKey)
        if (!previousBg.isNullOrBlank()) {
            callbacks.onBackgroundChange(null)
            scope.launch {
                NoteBackgroundManager.deleteBackgroundFileIfUnused(context, previousBg)
            }
        }
    }

    fun openCustomColorModal(target: ToolbarColorTarget) {
        val currentChecklistItem = activeChecklistItem()
        if (target == ToolbarColorTarget.NOTE_BACKGROUND) {
            session.savedSelectionBeforeColorModal = null
            session.savedChecklistItemIdBeforeColorModal = null
            session.savedChecklistSelectionBeforeColorModal = null
            session.restoreBodyFocusAfterColorModal = false
        } else if (currentChecklistItem != null) {
            session.savedSelectionBeforeColorModal = null
            session.savedChecklistItemIdBeforeColorModal = currentChecklistItem.id
            session.savedChecklistSelectionBeforeColorModal = activeChecklistSelection(currentChecklistItem)
            session.restoreBodyFocusAfterColorModal = false
        } else {
            session.savedSelectionBeforeColorModal = session.globalBodySelection
            session.savedChecklistItemIdBeforeColorModal = null
            session.savedChecklistSelectionBeforeColorModal = null
            session.restoreBodyFocusAfterColorModal = session.isBodyFocused
        }
        overlay.activeToolbarColorPicker = null
        // Clear focus so Compose dismisses the floating cursor teardrop popup before showing the modal
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        overlay.customColorModalTarget = target
    }

    fun closeCustomColorModal() {
        val savedSelection = session.savedSelectionBeforeColorModal
        val savedChecklistId = session.savedChecklistItemIdBeforeColorModal
        val savedChecklistSel = session.savedChecklistSelectionBeforeColorModal
        val shouldRestoreFocus = session.restoreBodyFocusAfterColorModal
        session.savedSelectionBeforeColorModal = null
        session.savedChecklistItemIdBeforeColorModal = null
        session.savedChecklistSelectionBeforeColorModal = null
        session.restoreBodyFocusAfterColorModal = false
        overlay.customColorModalTarget = null
        if (savedChecklistId != null && uiState.checklistItems.any { it.id == savedChecklistId }) {
            val targetItem = uiState.checklistItems.first { it.id == savedChecklistId }
            val restoredSel = savedChecklistSel?.let {
                TextRange(
                    it.start.coerceIn(0, targetItem.text.length),
                    it.end.coerceIn(0, targetItem.text.length),
                )
            } ?: TextRange(targetItem.text.length)
            session.checklistSelections = session.checklistSelections + (savedChecklistId to restoredSel)
            session.lastFormattedChecklistItemId = savedChecklistId
            requestChecklistFocus(savedChecklistId, selectionOverride = restoredSel)
            return
        }
        if (savedSelection != null) {
            val textLen = session.bodyTextFieldValue.text.length
            val restored = TextRange(
                savedSelection.start.coerceIn(0, textLen),
                savedSelection.end.coerceIn(0, textLen),
            )
            session.bodyTextFieldValue = session.bodyTextFieldValue.copy(selection = restored)
            session.globalBodySelection = restored
        }
        if (shouldRestoreFocus) {
            requestBodyFocus()
        }
    }

    fun closeAllToolbarPopovers(
        keepInsert: Boolean = false,
        keepFontSize: Boolean = false,
        keepAlignment: Boolean = false,
        keepColorPicker: Boolean = false,
    ) {
        overlay.showOverflowMenu = false
        overlay.attachmentMenuRequest = null
        if (!keepInsert) overlay.showInsertMenu = false
        if (!keepFontSize) overlay.showFontSizeMenu = false
        if (!keepAlignment) overlay.showAlignmentMenu = false
        if (!keepColorPicker) {
            overlay.activeToolbarColorPicker = null
            if (overlay.customColorModalTarget != null) {
                closeCustomColorModal()
            }
        }
    }

    fun openAttachmentMenu(
        attachment: NoteAttachment,
        anchorInRoot: Offset,
        onBeforeDelete: (() -> Unit)? = null,
    ) {
        closeAllToolbarPopovers()
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        overlay.attachmentMenuRequest = AttachmentMenuRequest(
            attachment = attachment,
            anchorInRoot = anchorInRoot,
            onBeforeDelete = onBeforeDelete,
        )
    }

    fun dismissAttachmentMenu() {
        overlay.attachmentMenuRequest = null
    }

    fun handleDeleteAttachmentFromMenu(request: AttachmentMenuRequest) {
        overlay.attachmentMenuRequest = null
        request.onBeforeDelete?.invoke()
        handleRemoveAttachment(request.attachment)
    }

    fun handleCopyAttachment(attachment: NoteAttachment) {
        overlay.attachmentMenuRequest = null
        if (!NoteAttachmentManager.supportsCopy(attachment.type)) return
        scope.launch {
            NoteAttachmentManager.copyImageAttachmentToClipboard(context, attachment)
                .onSuccess {
                    showEditorToast("Copied")
                }
                .onFailure {
                    showEditorToast("Could not copy image")
                }
        }
    }

    fun handleSendAttachment(attachment: NoteAttachment) {
        overlay.attachmentMenuRequest = null
        scope.launch {
            NoteAttachmentManager.buildAttachmentShareIntent(context, attachment)
                .onSuccess { chooserIntent ->
                    runCatching { context.startActivity(chooserIntent) }
                        .onFailure { showEditorToast("Unable to open share sheet") }
                }
                .onFailure {
                    showEditorToast("Unable to share attachment")
                }
        }
    }

    fun syncFromExternalLoad(state: EditorUiState) {
        if (!state.isLoaded) return
        val text = state.content
        val targetSel = if (state.externalContentVersion == 0) {
            TextRange(text.length)
        } else {
            val desired = state.externalSelection
            if (desired != null) {
                TextRange(
                    desired.start.coerceIn(0, text.length),
                    desired.end.coerceIn(0, text.length),
                )
            } else {
                TextRange(text.length)
            }
        }
        session.bodyTextFieldValue = TextFieldValue(text, targetSel)
        session.localSpans = state.spans
        session.localAttachments = state.attachments
        session.globalBodySelection = targetSel
        session.pendingBodyImeRewrite = null
        session.pendingBodyImeRewriteSegmentKey = null
        val sortedAtts = InlineDocumentEngine.canonicalSortAttachments(state.attachments, text.length)
        val resolvedSegmentKey = when {
            state.externalFocusSegmentKey != null -> state.externalFocusSegmentKey
            state.externalContentVersion == 0 -> {
                sortedAtts.lastOrNull()?.let { InlineDocumentEngine.segmentKeyAfter(it.id) }
                    ?: InlineDocumentEngine.START_SEGMENT_KEY
            }
            else -> {
                val blocks = InlineDocumentEngine.buildBlocks(text, sortedAtts)
                InlineDocumentEngine.resolveSegmentForOffset(
                    blocks = blocks,
                    globalOffset = targetSel.end,
                    preferredSegmentKey = session.activeSegmentKey,
                ).stableKey
            }
        }
        session.activeSegmentKey = resolvedSegmentKey
        session.typingStyle = RichTextSpanEngine.resolveStyleAt(
            spans = state.spans,
            selectionStart = targetSel.start,
            selectionEnd = targetSel.end,
            textLength = text.length,
        )
    }

    fun syncFromExternalChecklist(state: EditorUiState) {
        if (state.externalChecklistVersion <= 0) return
        val focusId = state.externalChecklistFocusId
        if (focusId != null && state.checklistItems.any { it.id == focusId }) {
            session.lastFormattedChecklistItemId = focusId
            requestChecklistFocus(focusId)
        }
        val syncTarget = (focusId ?: session.focusedChecklistItemId ?: session.lastFormattedChecklistItemId)?.let { id ->
            state.checklistItems.firstOrNull { it.id == id }
        }
        if (syncTarget != null) {
            val endSel = TextRange(syncTarget.text.length)
            session.checklistSelections = session.checklistSelections + (syncTarget.id to endSel)
            session.typingStyle = RichTextSpanEngine.resolveStyleAt(
                spans = syncTarget.spans,
                selectionStart = endSel.start,
                selectionEnd = endSel.end,
                textLength = syncTarget.text.length,
            )
        }
    }

    fun applyCharacterStyle(
        selectionAction: (spans: List<RichTextSpan>, start: Int, end: Int, len: Int) -> List<RichTextSpan>,
        collapsedTransform: (RichTextStyle) -> RichTextStyle,
        selectionOverride: TextRange? = null,
        checklistItemIdOverride: String? = null,
    ) {
        val targetChecklistId = checklistItemIdOverride ?: activeChecklistTargetId()
        val targetChecklist = targetChecklistId?.let { id ->
            uiState.checklistItems.firstOrNull { it.id == id }
        }
        if (targetChecklist != null) {
            val sel = selectionOverride ?: activeChecklistSelection(targetChecklist)
            val textLen = targetChecklist.text.length
            val start = minOf(sel.start, sel.end).coerceIn(0, textLen)
            val end = maxOf(sel.start, sel.end).coerceIn(0, textLen)
            if (start < end) {
                val nextSpans = selectionAction(targetChecklist.spans, start, end, textLen)
                callbacks.onChecklistItemSpansChange(targetChecklist.id, nextSpans)
                session.typingStyle = RichTextSpanEngine.resolveStyleAt(nextSpans, start, end, textLen)
            } else {
                session.typingStyle = collapsedTransform(session.typingStyle)
            }
            return
        }

        val sel = selectionOverride ?: session.globalBodySelection
        val textLen = session.bodyTextFieldValue.text.length
        val start = minOf(sel.start, sel.end).coerceIn(0, textLen)
        val end = maxOf(sel.start, sel.end).coerceIn(0, textLen)
        if (start < end) {
            val nextSpans = selectionAction(session.localSpans, start, end, textLen)
            session.localSpans = nextSpans
            callbacks.onSpansChange(nextSpans)
            session.typingStyle = RichTextSpanEngine.resolveStyleAt(nextSpans, start, end, textLen)
        } else {
            session.typingStyle = collapsedTransform(session.typingStyle)
        }
    }

    fun handleInlineSegmentEdit(
        liveSegment: InlineTextSegment,
        previousValue: TextFieldValue,
        incomingValue: TextFieldValue,
        isHorizontalPageEdit: Boolean = false,
        horizontalPageIndex: Int? = null,
    ): SegmentEditOutcome {
        val nowMs = SystemClock.uptimeMillis()
        val activeGuard = if (session.pendingBodyImeRewriteSegmentKey == liveSegment.stableKey) {
            session.pendingBodyImeRewrite
        } else {
            null
        }
        val effectiveIncoming = when (
            val reconciled = EditorListHelper.reconcileIncomingAfterRewrite(
                guard = activeGuard,
                incoming = incomingValue,
                nowMs = nowMs,
            )
        ) {
            ImeRewriteReconciliation.IgnoreStaleEcho -> {
                session.bodyImeResyncNonce++
                return SegmentEditOutcome(
                    fieldValue = previousValue,
                    rawStart = liveSegment.rawStart,
                    rawEnd = liveSegment.rawEnd,
                    fullText = session.bodyTextFieldValue.text,
                    globalSelection = session.globalBodySelection,
                    textChanged = false,
                )
            }
            is ImeRewriteReconciliation.Rebased -> {
                session.pendingBodyImeRewrite = reconciled.updatedGuard
                session.pendingBodyImeRewriteSegmentKey = liveSegment.stableKey
                session.bodyImeResyncNonce++
                reconciled.value
            }
            ImeRewriteReconciliation.Synced -> {
                if (session.pendingBodyImeRewriteSegmentKey == liveSegment.stableKey) {
                    session.pendingBodyImeRewrite = null
                    session.pendingBodyImeRewriteSegmentKey = null
                }
                incomingValue
            }
        }

        val listContinuation = if (effectiveIncoming.text != previousValue.text) {
            EditorListHelper.handleEnterContinuation(
                oldText = previousValue.text,
                oldSelection = previousValue.selection,
                newText = effectiveIncoming.text,
                newSelection = effectiveIncoming.selection,
            )
        } else {
            null
        }
        val resolvedValue = if (listContinuation != null) {
            TextFieldValue(listContinuation.text, listContinuation.selection)
        } else {
            effectiveIncoming
        }

        session.activeSegmentKey = liveSegment.stableKey
        if (horizontalPageIndex != null) {
            session.lastFocusedHorizontalPageIndex = horizontalPageIndex
        }

        if (resolvedValue.text != previousValue.text) {
            if (listContinuation != null) {
                session.pendingBodyImeRewrite = PendingImeRewrite(
                    preRewriteText = effectiveIncoming.text,
                    preRewriteCursor = effectiveIncoming.selection.end.coerceIn(0, effectiveIncoming.text.length),
                    rewrittenText = resolvedValue.text,
                    rewrittenSelection = resolvedValue.selection,
                    insertedPrefix = listContinuation.insertedPrefix,
                    createdAtMs = nowMs,
                )
                session.pendingBodyImeRewriteSegmentKey = liveSegment.stableKey
                session.bodyImeResyncNonce++
            }

            val editResult = if (listContinuation != null) {
                val midResult = InlineDocumentEngine.applySegmentTextEdit(
                    fullContent = session.bodyTextFieldValue.text,
                    fullSpans = session.localSpans,
                    allAttachments = session.localAttachments,
                    segment = liveSegment.copy(displayText = previousValue.text),
                    newDisplayText = effectiveIncoming.text,
                    oldLocalSelection = previousValue.selection,
                    newLocalSelection = effectiveIncoming.selection,
                    typingStyle = session.typingStyle,
                    isHorizontalPageEdit = isHorizontalPageEdit,
                )
                val midSegment = liveSegment.copy(
                    rawStart = midResult.rawStart,
                    rawEnd = midResult.rawEnd,
                    displayText = effectiveIncoming.text,
                )
                InlineDocumentEngine.applySegmentTextEdit(
                    fullContent = midResult.content,
                    fullSpans = midResult.spans,
                    allAttachments = midResult.attachments,
                    segment = midSegment,
                    newDisplayText = resolvedValue.text,
                    oldLocalSelection = effectiveIncoming.selection,
                    newLocalSelection = resolvedValue.selection,
                    typingStyle = session.typingStyle,
                    rangeReplacements = listContinuation.rangeReplacements,
                    isHorizontalPageEdit = isHorizontalPageEdit,
                )
            } else {
                InlineDocumentEngine.applySegmentTextEdit(
                    fullContent = session.bodyTextFieldValue.text,
                    fullSpans = session.localSpans,
                    allAttachments = session.localAttachments,
                    segment = liveSegment.copy(displayText = previousValue.text),
                    newDisplayText = resolvedValue.text,
                    oldLocalSelection = previousValue.selection,
                    newLocalSelection = resolvedValue.selection,
                    typingStyle = session.typingStyle,
                    isHorizontalPageEdit = isHorizontalPageEdit,
                )
            }

            val previousTextLen = session.bodyTextFieldValue.text.length
            session.bodyTextFieldValue = TextFieldValue(editResult.content, editResult.globalSelection)
            session.localSpans = editResult.spans
            session.localAttachments = editResult.attachments
            session.globalBodySelection = editResult.globalSelection
            if (isHorizontalPageEdit) {
                session.horizontalEditStayOnPinnedPage = editResult.stayOnPinnedAttachmentPage
                session.horizontalEditNonce++
            }
            callbacks.onContentChange(editResult.content, editResult.spans, editResult.globalSelection, editResult.attachments)
            if (editResult.content.length < previousTextLen) {
                session.typingStyle = RichTextSpanEngine.resolveStyleAt(
                    spans = editResult.spans,
                    selectionStart = editResult.globalSelection.start,
                    selectionEnd = editResult.globalSelection.end,
                    textLength = editResult.content.length,
                )
            }
            return SegmentEditOutcome(
                fieldValue = resolvedValue.copy(selection = editResult.localSelection),
                rawStart = editResult.rawStart,
                rawEnd = editResult.rawEnd,
                fullText = editResult.content,
                globalSelection = editResult.globalSelection,
                textChanged = true,
            )
        } else if (resolvedValue.selection != previousValue.selection) {
            val currentFullText = session.bodyTextFieldValue.text
            val safeStart = liveSegment.rawStart.coerceIn(0, currentFullText.length)
            val nextGlobalStart = (safeStart + resolvedValue.selection.start).coerceIn(0, currentFullText.length)
            val nextGlobalEnd = (safeStart + resolvedValue.selection.end).coerceIn(0, currentFullText.length)
            val nextGlobalSel = TextRange(nextGlobalStart, nextGlobalEnd)
            session.bodyTextFieldValue = session.bodyTextFieldValue.copy(selection = nextGlobalSel)
            session.globalBodySelection = nextGlobalSel
            session.typingStyle = RichTextSpanEngine.resolveStyleAt(
                spans = session.localSpans,
                selectionStart = nextGlobalStart,
                selectionEnd = nextGlobalEnd,
                textLength = currentFullText.length,
            )
            return SegmentEditOutcome(
                fieldValue = resolvedValue,
                rawStart = liveSegment.rawStart,
                rawEnd = liveSegment.rawEnd,
                fullText = currentFullText,
                globalSelection = nextGlobalSel,
                textChanged = false,
            )
        }
        return SegmentEditOutcome(
            fieldValue = resolvedValue,
            rawStart = liveSegment.rawStart,
            rawEnd = liveSegment.rawEnd,
            fullText = session.bodyTextFieldValue.text,
            globalSelection = session.globalBodySelection,
            textChanged = false,
        )
    }

    fun handleHorizontalPageBackspaceAtStart(page: NotePage) {
        val currentFullText = session.bodyTextFieldValue.text
        val pinnedAttAtStart = if (
            page.startIndex in currentFullText.indices &&
            currentFullText[page.startIndex] == '\n'
        ) {
            InlineDocumentEngine.canonicalSortAttachments(session.localAttachments, currentFullText.length)
                .lastOrNull {
                    it.preferPreviousPage &&
                        InlineDocumentEngine.resolvedAnchorOffset(it, currentFullText.length) == page.startIndex
                }
        } else {
            null
        }

        val deleteIndex = if (pinnedAttAtStart != null) page.startIndex else page.startIndex - 1
        if (deleteIndex < 0 || deleteIndex >= currentFullText.length) return
        val updatedFull = currentFullText.removeRange(deleteIndex, deleteIndex + 1)
        val nextSel = TextRange(deleteIndex.coerceIn(0, updatedFull.length))
        val nextSpans = RichTextSpanEngine.applyTextEdit(
            oldText = currentFullText,
            newText = updatedFull,
            oldSpans = session.localSpans,
            oldSelectionStart = (deleteIndex + 1).coerceIn(0, currentFullText.length),
            oldSelectionEnd = (deleteIndex + 1).coerceIn(0, currentFullText.length),
            newSelectionStart = nextSel.start,
            newSelectionEnd = nextSel.end,
            typingStyle = session.typingStyle,
        )
        val nextAttachments = session.localAttachments.map { att ->
            val resolved = InlineDocumentEngine.resolvedAnchorOffset(att, currentFullText.length)
            val shifted = if (resolved > deleteIndex) resolved - 1 else resolved
            att.copy(anchorOffset = shifted.coerceIn(0, updatedFull.length))
        }
        session.bodyTextFieldValue = TextFieldValue(updatedFull, nextSel)
        session.localSpans = nextSpans
        session.localAttachments = nextAttachments
        session.globalBodySelection = nextSel
        if (pinnedAttAtStart != null) {
            session.activeSegmentKey = InlineDocumentEngine.segmentKeyAfter(pinnedAttAtStart.id)
            session.horizontalEditStayOnPinnedPage = true
        } else {
            session.horizontalEditStayOnPinnedPage = false
        }
        session.horizontalEditNonce++
        callbacks.onContentChange(updatedFull, nextSpans, nextSel, nextAttachments)
        session.typingStyle = RichTextSpanEngine.resolveStyleAt(
            spans = nextSpans,
            selectionStart = nextSel.start,
            selectionEnd = nextSel.end,
            textLength = updatedFull.length,
        )
    }

    fun captureAttachmentInsertTarget(): PendingAttachmentInsertTarget {
        val fullText = session.bodyTextFieldValue.text
        val currentAttachments = session.localAttachments
        if (pageViewMode == EditorPageViewMode.HORIZONTAL && session.currentHorizontalPages.isNotEmpty()) {
            val pageIdx = session.currentHorizontalPageIndex.coerceIn(0, session.currentHorizontalPages.lastIndex)
            val page = session.currentHorizontalPages[pageIdx]
            val buckets = InlineDocumentEngine.partitionAttachmentsByPage(
                pages = session.currentHorizontalPages,
                attachments = currentAttachments,
                fullContentLength = fullText.length,
            )
            val pageAttachments = buckets.getOrElse(pageIdx) { emptyList() }
            val precedingAttId = buckets.take(pageIdx).flatten().lastOrNull()?.id
            val pageBlocks = InlineDocumentEngine.buildBlocks(
                content = fullText,
                attachments = pageAttachments,
                rangeStart = page.startIndex,
                rangeEnd = page.endIndex,
                precedingAttachmentId = precedingAttId,
            )
            val pageSegments = pageBlocks.mapNotNull { (it as? InlineDocumentBlock.TextBlock)?.segment }
            val matchedOnVisiblePage = if (session.lastFocusedHorizontalPageIndex == pageIdx) {
                pageSegments.firstOrNull { seg ->
                    seg.stableKey == session.activeSegmentKey
                } ?: pageSegments.firstOrNull { seg ->
                    val endEditable = seg.rawStart + seg.displayText.length
                    session.globalBodySelection.end in seg.rawStart..endEditable ||
                        session.globalBodySelection.end in seg.rawStart..seg.rawEnd
                }
            } else {
                null
            }
            val targetSeg = matchedOnVisiblePage ?: pageSegments.last()
            val localCursor = if (matchedOnVisiblePage != null) {
                (session.globalBodySelection.end - targetSeg.rawStart).coerceIn(0, targetSeg.displayText.length)
            } else {
                targetSeg.displayText.length
            }
            val isPageFull = pageIdx < session.currentHorizontalPages.lastIndex || session.currentHorizontalPageAtCapacity
            val atPageEnd = targetSeg.stableKey == pageSegments.last().stableKey &&
                localCursor == targetSeg.displayText.length
            val isAfterFilledOverflowLine =
                page.trailingAttachmentOverflowLineStart != null &&
                    targetSeg.rawStart == page.trailingAttachmentOverflowLineStart &&
                    localCursor > 0
            return PendingAttachmentInsertTarget(
                segmentKey = targetSeg.stableKey,
                localCursorOffset = localCursor,
                horizontalPageIndex = pageIdx,
                preferPreviousPage = isPageFull && atPageEnd && !isAfterFilledOverflowLine,
            )
        }

        val blocks = InlineDocumentEngine.buildBlocks(fullText, currentAttachments)
        val targetSeg = InlineDocumentEngine.resolveSegmentForOffset(
            blocks = blocks,
            globalOffset = session.globalBodySelection.end,
            preferredSegmentKey = session.activeSegmentKey,
        )
        val localCursor = (session.globalBodySelection.end - targetSeg.rawStart)
            .coerceIn(0, targetSeg.displayText.length)
        return PendingAttachmentInsertTarget(
            segmentKey = targetSeg.stableKey,
            localCursorOffset = localCursor,
            horizontalPageIndex = null,
            preferPreviousPage = false,
        )
    }

    fun handleInsertInlineAttachment(attachment: NoteAttachment) {
        val captured = session.pendingAttachmentInsertTarget ?: captureAttachmentInsertTarget()
        session.pendingAttachmentInsertTarget = null

        val fullText = session.bodyTextFieldValue.text
        if (uiState.checklistItems.isNotEmpty() && fullText.isEmpty()) {
            val anchored = attachment.copy(
                anchorOffset = 0,
                anchorOrder = session.localAttachments.size,
                preferPreviousPage = false,
            )
            session.localAttachments = session.localAttachments + anchored
            callbacks.onAddAttachment(anchored)
            return
        }

        val targetSegment = if (
            pageViewMode == EditorPageViewMode.HORIZONTAL &&
            captured.horizontalPageIndex != null &&
            session.currentHorizontalPages.isNotEmpty()
        ) {
            val pageIdx = captured.horizontalPageIndex.coerceIn(0, session.currentHorizontalPages.lastIndex)
            val page = session.currentHorizontalPages[pageIdx]
            val buckets = InlineDocumentEngine.partitionAttachmentsByPage(
                pages = session.currentHorizontalPages,
                attachments = session.localAttachments,
                fullContentLength = fullText.length,
            )
            val pageAttachments = buckets.getOrElse(pageIdx) { emptyList() }
            val precedingAttId = buckets.take(pageIdx).flatten().lastOrNull()?.id
            val pageBlocks = InlineDocumentEngine.buildBlocks(
                content = fullText,
                attachments = pageAttachments,
                rangeStart = page.startIndex,
                rangeEnd = page.endIndex,
                precedingAttachmentId = precedingAttId,
            )
            val pageSegments = pageBlocks.mapNotNull { (it as? InlineDocumentBlock.TextBlock)?.segment }
            pageSegments.firstOrNull { it.stableKey == captured.segmentKey } ?: pageSegments.last()
        } else {
            val blocks = InlineDocumentEngine.buildBlocks(fullText, session.localAttachments)
            val segments = blocks.mapNotNull { (it as? InlineDocumentBlock.TextBlock)?.segment }
            segments.firstOrNull { it.stableKey == captured.segmentKey }
                ?: InlineDocumentEngine.resolveSegmentForOffset(blocks, session.globalBodySelection.end, session.activeSegmentKey)
        }

        val result = InlineDocumentEngine.insertAttachment(
            fullContent = fullText,
            fullSpans = session.localSpans,
            allAttachments = session.localAttachments,
            newAttachment = attachment,
            targetSegment = targetSegment,
            cursorOffsetInSegment = captured.localCursorOffset,
            preferPreviousPage = captured.preferPreviousPage,
        )

        session.bodyTextFieldValue = TextFieldValue(result.content, result.globalSelection)
        session.localSpans = result.spans
        session.localAttachments = result.attachments
        session.globalBodySelection = result.globalSelection
        session.activeSegmentKey = result.focusSegmentKey
        if (captured.horizontalPageIndex != null) {
            session.lastFocusedHorizontalPageIndex = captured.horizontalPageIndex
        }
        session.pendingSegmentSelectionOverride = result.focusSegmentKey to result.localSelection
        session.segmentSelectionSyncNonce++
        session.pendingScrollToSegmentKey = result.focusSegmentKey
        session.pendingScrollToSegmentNonce++
        session.pendingBodyImeRewrite = null
        session.pendingBodyImeRewriteSegmentKey = null

        callbacks.onApplyInlineAttachmentChange(
            result.content,
            result.spans,
            result.attachments,
            result.globalSelection,
            result.focusSegmentKey,
        )
    }

    fun handleRemoveAttachment(attachment: NoteAttachment) {
        val result = InlineDocumentEngine.removeAttachment(
            fullContent = session.bodyTextFieldValue.text,
            fullSpans = session.localSpans,
            allAttachments = session.localAttachments,
            attachmentId = attachment.id,
        )
        val remainingBlocks = InlineDocumentEngine.buildBlocks(result.content, result.attachments)
        val nextSeg = InlineDocumentEngine.resolveSegmentForOffset(
            blocks = remainingBlocks,
            globalOffset = result.globalSelection.end,
            preferredSegmentKey = if (session.activeSegmentKey == InlineDocumentEngine.segmentKeyAfter(attachment.id)) {
                null
            } else {
                session.activeSegmentKey
            },
        )
        session.bodyTextFieldValue = TextFieldValue(result.content, result.globalSelection)
        session.localSpans = result.spans
        session.localAttachments = result.attachments
        session.globalBodySelection = result.globalSelection
        session.activeSegmentKey = nextSeg.stableKey
        callbacks.onApplyInlineAttachmentChange(
            result.content,
            result.spans,
            result.attachments,
            result.globalSelection,
            nextSeg.stableKey,
        )
        if (!callbacks.isAttachmentReferencedInHistory(attachment.filePath)) {
            scope.launch {
                NoteAttachmentManager.deleteAttachmentFile(context, attachment.filePath)
            }
        }
    }

    fun handleOverflowIntoBody(overflow: String) {
        val blocks = InlineDocumentEngine.buildBlocks(session.bodyTextFieldValue.text, session.localAttachments)
        val firstSegment = blocks.firstNotNullOf { it as? InlineDocumentBlock.TextBlock }.segment
        val nextDisplay = if (firstSegment.displayText.isEmpty()) {
            overflow
        } else {
            "$overflow\n${firstSegment.displayText}"
        }
        val editRes = InlineDocumentEngine.applySegmentTextEdit(
            fullContent = session.bodyTextFieldValue.text,
            fullSpans = session.localSpans,
            allAttachments = session.localAttachments,
            segment = firstSegment,
            newDisplayText = nextDisplay,
            oldLocalSelection = TextRange(0),
            newLocalSelection = TextRange(overflow.length),
            typingStyle = RichTextStyle(),
        )
        session.bodyTextFieldValue = TextFieldValue(editRes.content, editRes.globalSelection)
        session.localSpans = editRes.spans
        session.localAttachments = editRes.attachments
        session.globalBodySelection = editRes.globalSelection
        session.activeSegmentKey = firstSegment.stableKey
        session.pendingSegmentSelectionOverride = firstSegment.stableKey to editRes.localSelection
        session.segmentSelectionSyncNonce++
        callbacks.onContentChange(editRes.content, editRes.spans, editRes.globalSelection, editRes.attachments)
        requestBodyFocus(segmentKey = firstSegment.stableKey, selectionOverride = editRes.localSelection)
    }

    private fun ensureNormalBodyForListAction() {
        if (uiState.checklistItems.isNotEmpty() && !session.isBodyFocused) {
            val (_, convertedSpans) = ChecklistOperations.toPlainBodyWithSpans(uiState.checklistItems)
            val prevBody = session.bodyTextFieldValue.text
            val prevBodySpans = if (prevBody.isBlank()) emptyList() else session.localSpans
            val convertedBody = callbacks.onDisableChecklistToBody()
            val offset = when {
                prevBody.isBlank() -> 0
                prevBody.endsWith("\n") -> prevBody.length
                else -> prevBody.length + 1
            }
            val mergedSpans = RichTextSpanEngine.normalize(
                prevBodySpans + convertedSpans.map { it.copy(start = it.start + offset, end = it.end + offset) },
                convertedBody.length,
            )
            val endSel = TextRange(convertedBody.length)
            session.bodyTextFieldValue = TextFieldValue(convertedBody, endSel)
            session.localSpans = mergedSpans
            session.globalBodySelection = endSel
            session.focusedChecklistItemId = null
            session.lastFormattedChecklistItemId = null
        }
    }

    private fun applyProgrammaticListEditOnActiveSegment(
        transform: (segmentText: String, localSelection: TextRange) -> ListEditResult?,
        focusAfter: Boolean,
    ) {
        val blocks = InlineDocumentEngine.buildBlocks(session.bodyTextFieldValue.text, session.localAttachments)
        val seg = InlineDocumentEngine.resolveSegmentForOffset(
            blocks = blocks,
            globalOffset = session.globalBodySelection.end,
            preferredSegmentKey = session.activeSegmentKey,
        )
        val localSel = mapGlobalSelectionToSegment(session.globalBodySelection, seg)
        val listResult = transform(seg.displayText, localSel) ?: return
        val editRes = InlineDocumentEngine.applySegmentTextEdit(
            fullContent = session.bodyTextFieldValue.text,
            fullSpans = session.localSpans,
            allAttachments = session.localAttachments,
            segment = seg,
            newDisplayText = listResult.text,
            oldLocalSelection = localSel,
            newLocalSelection = listResult.selection,
            typingStyle = RichTextStyle(),
            rangeReplacements = listResult.rangeReplacements.takeIf { it.isNotEmpty() },
        )
        if (listResult.text != seg.displayText) {
            session.pendingBodyImeRewrite = PendingImeRewrite(
                preRewriteText = seg.displayText,
                preRewriteCursor = localSel.end.coerceIn(0, seg.displayText.length),
                rewrittenText = listResult.text,
                rewrittenSelection = editRes.localSelection,
                insertedPrefix = listResult.insertedPrefix,
                createdAtMs = SystemClock.uptimeMillis(),
            )
            session.pendingBodyImeRewriteSegmentKey = seg.stableKey
            session.bodyImeResyncNonce++
        }
        session.bodyTextFieldValue = TextFieldValue(editRes.content, editRes.globalSelection)
        session.localSpans = editRes.spans
        session.localAttachments = editRes.attachments
        session.globalBodySelection = editRes.globalSelection
        session.activeSegmentKey = seg.stableKey
        session.pendingSegmentSelectionOverride = seg.stableKey to editRes.localSelection
        session.segmentSelectionSyncNonce++
        callbacks.onContentChange(editRes.content, editRes.spans, editRes.globalSelection, editRes.attachments)
        if (focusAfter) {
            requestBodyFocus(segmentKey = seg.stableKey, selectionOverride = editRes.localSelection)
        }
    }

    fun handleBulletListToolbarTap() {
        ensureNormalBodyForListAction()
        applyProgrammaticListEditOnActiveSegment(
            transform = { segText, localSel -> EditorListHelper.toggleBulletList(segText, localSel) },
            focusAfter = true,
        )
    }

    fun handleNumberedListToolbarTap() {
        ensureNormalBodyForListAction()
        applyProgrammaticListEditOnActiveSegment(
            transform = { segText, localSel -> EditorListHelper.toggleNumberedList(segText, localSel) },
            focusAfter = true,
        )
    }

    fun handleIndentToolbarTap() {
        if (uiState.checklistItems.isNotEmpty() && !session.isBodyFocused) return
        applyProgrammaticListEditOnActiveSegment(
            transform = { segText, localSel -> EditorListHelper.indentLines(segText, localSel) },
            focusAfter = false,
        )
    }

    fun handleOutdentToolbarTap() {
        if (uiState.checklistItems.isNotEmpty() && !session.isBodyFocused) return
        applyProgrammaticListEditOnActiveSegment(
            transform = { segText, localSel -> EditorListHelper.outdentLines(segText, localSel) },
            focusAfter = false,
        )
    }

    fun handleExitNote() {
        overlay.isExitingEditor = true
        session.isChecklistReorderMode = false
        session.isChecklistDragActive = false
        closeAllToolbarPopovers()
        dismissKeyboardNow(clearFocusOnlyWhileExiting = true)
        callbacks.onBack()
    }

    fun handleToggleChecklistReorderMode() {
        if (!shouldShowChecklistReorderAction(uiState.checklistItems.size)) {
            session.isChecklistReorderMode = false
            session.isChecklistDragActive = false
            return
        }
        val nextMode = !session.isChecklistReorderMode
        session.isChecklistReorderMode = nextMode
        if (nextMode) {
            closeAllToolbarPopovers()
            session.focusedChecklistItemId = null
            session.pendingChecklistFocusId = null
            dismissKeyboardNow()
        } else {
            session.isChecklistDragActive = false
        }
    }

    fun handleChecklistToolbarTap() {
        if (uiState.checklistItems.isNotEmpty()) {
            session.isChecklistReorderMode = false
            session.isChecklistDragActive = false
            session.focusedChecklistItemId = null
            session.lastFormattedChecklistItemId = null
            session.pendingChecklistFocusId = null
            val (_, convertedSpans) = ChecklistOperations.toPlainBodyWithSpans(uiState.checklistItems)
            val prevBody = session.bodyTextFieldValue.text
            val prevBodySpans = if (prevBody.isBlank()) emptyList() else session.localSpans
            val restoredBody = callbacks.onDisableChecklistToBody()
            val offset = when {
                prevBody.isBlank() -> 0
                prevBody.endsWith("\n") -> prevBody.length
                else -> prevBody.length + 1
            }
            val mergedSpans = RichTextSpanEngine.normalize(
                prevBodySpans + convertedSpans.map { it.copy(start = it.start + offset, end = it.end + offset) },
                restoredBody.length,
            )
            val endSel = TextRange(restoredBody.length)
            session.bodyTextFieldValue = TextFieldValue(restoredBody, endSel)
            session.localSpans = mergedSpans
            session.globalBodySelection = endSel
            requestBodyFocus()
        } else {
            val focusItemId = callbacks.onEnableChecklistFromBody()
            session.bodyTextFieldValue = TextFieldValue("", TextRange(0))
            session.localSpans = emptyList()
            session.globalBodySelection = TextRange(0)
            session.isBodyFocused = false
            session.lastFormattedChecklistItemId = focusItemId
            requestChecklistFocus(focusItemId)
        }
    }

    fun handleAddChecklistItemAfter(
        afterItemId: String?,
        initialText: String,
        initialSpans: List<RichTextSpan>,
    ) {
        val newId = callbacks.onAddChecklistItem(initialText, afterItemId, initialSpans)
        session.checklistSelections = session.checklistSelections + (newId to TextRange(initialText.length))
        session.lastFormattedChecklistItemId = newId
        requestChecklistFocus(newId)
    }

    fun handleSplitChecklistItem(
        itemId: String,
        beforeText: String,
        beforeSpans: List<RichTextSpan>,
        afterText: String,
        afterSpans: List<RichTextSpan>,
        insertAfterItemId: String?,
    ) {
        val newId = callbacks.onSplitChecklistItem(
            itemId,
            beforeText,
            beforeSpans,
            afterText,
            afterSpans,
            insertAfterItemId,
        )
        session.checklistSelections =
            session.checklistSelections + (itemId to TextRange(beforeText.length)) + (newId to TextRange(0))
        session.lastFormattedChecklistItemId = newId
        requestChecklistFocus(newId, selectionOverride = TextRange(0))
    }

    fun handleChecklistItemContentChange(
        itemId: String,
        newText: String,
        newSpans: List<RichTextSpan>,
        newSelection: TextRange,
    ) {
        val oldLen = uiState.checklistItems.firstOrNull { it.id == itemId }?.text?.length ?: 0
        session.checklistSelections = session.checklistSelections + (itemId to newSelection)
        callbacks.onChecklistItemContentChange(itemId, newText, newSpans, newSelection)
        if (newText.length < oldLen) {
            session.typingStyle = RichTextSpanEngine.resolveStyleAt(
                spans = newSpans,
                selectionStart = newSelection.start,
                selectionEnd = newSelection.end,
                textLength = newText.length,
            )
        }
    }

    fun handleChecklistSelectionChange(itemId: String, selection: TextRange) {
        session.checklistSelections = session.checklistSelections + (itemId to selection)
        val item = uiState.checklistItems.firstOrNull { it.id == itemId } ?: return
        session.typingStyle = RichTextSpanEngine.resolveStyleAt(
            spans = item.spans,
            selectionStart = selection.start,
            selectionEnd = selection.end,
            textLength = item.text.length,
        )
    }

    fun handleChecklistRowFocused(itemId: String, selection: TextRange) {
        session.focusedChecklistItemId = itemId
        session.lastFormattedChecklistItemId = itemId
        session.isBodyFocused = false
        session.checklistSelections = session.checklistSelections + (itemId to selection)
        val item = uiState.checklistItems.firstOrNull { it.id == itemId }
        if (item != null) {
            session.typingStyle = RichTextSpanEngine.resolveStyleAt(
                spans = item.spans,
                selectionStart = selection.start,
                selectionEnd = selection.end,
                textLength = item.text.length,
            )
        }
    }

    fun removeChecklistItemAndMoveFocus(itemId: String) {
        val remainingCount = uiState.checklistItems.count { it.id != itemId }
        val nextChecklistFocusId = if (remainingCount > 0) {
            ChecklistOperations.adjacentVisualItemIdAfterRemoval(
                items = uiState.checklistItems,
                itemId = itemId,
                includeCompletedFallback = session.isCompletedExpanded,
            ) ?: run {
                val fallback = ChecklistOperations.completedItems(uiState.checklistItems)
                    .firstOrNull { it.id != itemId }?.id
                if (fallback != null) session.isCompletedExpanded = true
                fallback
            }
        } else {
            null
        }
        if (session.focusedChecklistItemId == itemId) {
            session.focusedChecklistItemId = null
        }
        if (session.lastFormattedChecklistItemId == itemId) {
            session.lastFormattedChecklistItemId = nextChecklistFocusId
        }
        if (remainingCount == 0) {
            session.isChecklistReorderMode = false
            session.isChecklistDragActive = false
        }
        session.checklistSelections = session.checklistSelections - itemId
        callbacks.onRemoveChecklistItem(itemId)
        if (nextChecklistFocusId != null) {
            requestChecklistFocus(nextChecklistFocusId)
        } else {
            requestBodyFocus()
        }
    }

    fun handleBackspaceEmptyChecklistItem(itemId: String) {
        removeChecklistItemAndMoveFocus(itemId)
    }

    fun handleBackspaceAtStartNonEmptyChecklistItem(itemId: String) {
        val merged = callbacks.onMergeChecklistItemWithPrevious(itemId) ?: return
        val (targetId, cursorOffset) = merged
        if (session.focusedChecklistItemId == itemId) session.focusedChecklistItemId = null
        session.checklistSelections = (session.checklistSelections - itemId) + (targetId to TextRange(cursorOffset))
        session.lastFormattedChecklistItemId = targetId
        requestChecklistFocus(targetId, selectionOverride = TextRange(cursorOffset))
    }

    fun handleRemoveChecklistItem(itemId: String) {
        removeChecklistItemAndMoveFocus(itemId)
    }

    fun handleEmptyCanvasTap() {
        closeAllToolbarPopovers()
        if (uiState.checklistItems.isEmpty()) {
            val blocks = InlineDocumentEngine.buildBlocks(session.bodyTextFieldValue.text, session.localAttachments)
            val finalSegment = blocks.mapNotNull { it as? InlineDocumentBlock.TextBlock }.last().segment
            val endLocal = TextRange(finalSegment.displayText.length)
            val endGlobal = TextRange(
                (finalSegment.rawStart + finalSegment.displayText.length).coerceIn(0, session.bodyTextFieldValue.text.length),
            )
            session.bodyTextFieldValue = session.bodyTextFieldValue.copy(selection = endGlobal)
            session.globalBodySelection = endGlobal
            requestBodyFocus(segmentKey = finalSegment.stableKey, selectionOverride = endLocal)
        } else {
            val active = ChecklistOperations.activeItems(uiState.checklistItems)
            val lastEmptyActive = active.lastOrNull { it.text.isEmpty() }
            if (lastEmptyActive != null) {
                requestChecklistFocus(lastEmptyActive.id)
            } else {
                val newId = callbacks.onAddChecklistItem("", active.lastOrNull()?.id, emptyList())
                session.lastFormattedChecklistItemId = newId
                requestChecklistFocus(newId)
            }
        }
    }

    fun handleTitleNext() {
        if (uiState.checklistItems.isEmpty() || session.bodyTextFieldValue.text.isNotEmpty()) {
            requestBodyFocus(segmentKey = InlineDocumentEngine.START_SEGMENT_KEY)
        } else {
            val active = ChecklistOperations.activeItems(uiState.checklistItems)
            val firstActive = active.firstOrNull()
            if (firstActive != null) {
                requestChecklistFocus(firstActive.id)
            } else {
                val newId = callbacks.onAddChecklistItem("", null, emptyList())
                session.lastFormattedChecklistItemId = newId
                requestChecklistFocus(newId)
            }
        }
    }

    fun handleToggleChecklistItem(itemId: String) {
        val target = uiState.checklistItems.firstOrNull { it.id == itemId }
        if (target != null && session.focusedChecklistItemId == itemId) {
            session.focusedChecklistItemId = null
        }
        callbacks.onToggleChecklistItem(itemId)
    }

    fun onVerticalSegmentFocusChanged(
        segKey: String,
        focused: Boolean,
        localSel: TextRange,
        seg: InlineTextSegment,
    ) {
        if (focused) {
            session.isBodyFocused = true
            session.activeSegmentKey = segKey
            session.focusedChecklistItemId = null
            session.lastFormattedChecklistItemId = null
            val gStart = (seg.rawStart + localSel.start).coerceIn(0, session.bodyTextFieldValue.text.length)
            val gEnd = (seg.rawStart + localSel.end).coerceIn(0, session.bodyTextFieldValue.text.length)
            val gSel = TextRange(gStart, gEnd)
            session.globalBodySelection = gSel
            session.bodyTextFieldValue = session.bodyTextFieldValue.copy(selection = gSel)
            session.typingStyle = RichTextSpanEngine.resolveStyleAt(
                spans = session.localSpans,
                selectionStart = gStart,
                selectionEnd = gEnd,
                textLength = session.bodyTextFieldValue.text.length,
            )
        } else if (session.activeSegmentKey == segKey) {
            session.isBodyFocused = false
        }
    }

    fun onHorizontalSegmentFocusChanged(
        pageIdx: Int,
        segKey: String,
        focused: Boolean,
        localSel: TextRange,
        seg: InlineTextSegment,
    ) {
        if (focused) {
            session.isBodyFocused = true
            session.activeSegmentKey = segKey
            session.lastFocusedHorizontalPageIndex = pageIdx
            session.focusedChecklistItemId = null
            session.lastFormattedChecklistItemId = null
            val gStart = (seg.rawStart + localSel.start).coerceIn(0, session.bodyTextFieldValue.text.length)
            val gEnd = (seg.rawStart + localSel.end).coerceIn(0, session.bodyTextFieldValue.text.length)
            val gSel = TextRange(gStart, gEnd)
            session.globalBodySelection = gSel
            session.bodyTextFieldValue = session.bodyTextFieldValue.copy(selection = gSel)
            session.typingStyle = RichTextSpanEngine.resolveStyleAt(
                spans = session.localSpans,
                selectionStart = gStart,
                selectionEnd = gEnd,
                textLength = session.bodyTextFieldValue.text.length,
            )
        } else if (session.activeSegmentKey == segKey && session.lastFocusedHorizontalPageIndex == pageIdx) {
            session.isBodyFocused = false
        }
    }

    fun onPendingSegmentFocusConsumed(consumedKey: String) {
        if (session.pendingSegmentFocusKey == consumedKey) {
            session.pendingSegmentFocusKey = null
        }
    }

    fun onPendingSegmentSelectionConsumed(consumedKey: String) {
        if (session.pendingSegmentSelectionOverride?.first == consumedKey) {
            session.pendingSegmentSelectionOverride = null
        }
    }

    fun onChecklistRowBlurred(id: String) {
        if (session.focusedChecklistItemId == id) {
            session.focusedChecklistItemId = null
        }
    }

    fun onPendingChecklistFocusConsumed(id: String) {
        if (session.pendingChecklistFocusId == id) {
            session.pendingChecklistFocusId = null
        }
    }

    fun onPendingChecklistSelectionConsumed(id: String) {
        if (session.pendingChecklistSelectionOverride?.first == id) {
            session.pendingChecklistSelectionOverride = null
        }
    }

    fun dismissKeyboardForChecklistDrag() {
        session.focusedChecklistItemId = null
        session.pendingChecklistFocusId = null
        dismissKeyboardNow()
    }

    fun onHorizontalPageStateChanged(pageIdx: Int, pageList: List<NotePage>, isAtCapacity: Boolean) {
        session.currentHorizontalPageIndex = pageIdx
        session.currentHorizontalPages = pageList
        session.currentHorizontalPageAtCapacity = isAtCapacity
    }

    fun toggleOverflowMenu() {
        val nextExpanded = !overlay.showOverflowMenu
        if (nextExpanded) {
            // Clear focus immediately so Android's floating cursor teardrop PopupWindow
            // never renders on top of the overflow menu.
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
        }
        overlay.showInsertMenu = false
        overlay.showFontSizeMenu = false
        overlay.showAlignmentMenu = false
        overlay.activeToolbarColorPicker = null
        overlay.attachmentMenuRequest = null
        overlay.showOverflowMenu = nextExpanded
    }

    fun handleBackPress() {
        val effectiveReorder = resolveChecklistReorderMode(
            isReorderMode = session.isChecklistReorderMode,
            checklistItemCount = uiState.checklistItems.size,
        )
        when {
            overlay.showSketchPad -> overlay.showSketchPad = false
            overlay.customColorModalTarget != null -> closeCustomColorModal()
            overlay.attachmentMenuRequest != null -> overlay.attachmentMenuRequest = null
            overlay.showInsertMenu -> overlay.showInsertMenu = false
            overlay.showFontSizeMenu -> overlay.showFontSizeMenu = false
            overlay.showAlignmentMenu -> overlay.showAlignmentMenu = false
            overlay.activeToolbarColorPicker != null -> overlay.activeToolbarColorPicker = null
            overlay.showOverflowMenu -> overlay.showOverflowMenu = false
            overlay.isFindBarOpen -> {
                overlay.isFindBarOpen = false
                overlay.findQuery = ""
                focusManager.clearFocus()
            }
            effectiveReorder -> {
                session.isChecklistReorderMode = false
                session.isChecklistDragActive = false
            }
            else -> handleExitNote()
        }
    }
}

/**
 * Pure helper controlling whether a lazy-mounted overlay should remain mounted while animating out.
 */
internal fun shouldKeepLazyOverlayMounted(
    visible: Boolean,
    isIdle: Boolean,
    currentState: Boolean,
): Boolean = visible || !isIdle || currentState

/**
 * Defers composing closed popovers, modals, and `BoxWithConstraints` subcompositions until the
 * first time [visible] turns `true`, then plays the full enter/exit animation via a
 * [MutableTransitionState] and unmounts cleanly once the exit animation finishes.
 */
@Composable
internal fun LazyMountedOverlay(
    visible: Boolean,
    content: @Composable (visibleState: MutableTransitionState<Boolean>) -> Unit,
) {
    var mounted by remember { mutableStateOf(visible) }
    if (visible && !mounted) {
        mounted = true
    }
    if (!mounted) return

    val visibleState = remember { MutableTransitionState(false) }
    visibleState.targetState = visible
    content(visibleState)

    val keepMounted = shouldKeepLazyOverlayMounted(
        visible = visible,
        isIdle = visibleState.isIdle,
        currentState = visibleState.currentState,
    )
    LaunchedEffect(keepMounted) {
        if (!keepMounted) {
            mounted = false
        }
    }
}

/**
 * Pre-warms thread-safe editor vector icons and helper classes strictly after the first Home
 * frame renders so opening the very first note after a cold start avoids first-use class loading
 * and lazy vector construction stalls during the keyboard-up animation.
 */
internal object EditorPrewarmer {
    @Volatile
    private var backgroundWarmed = false

    @Volatile
    private var mainIconsWarmed = false

    fun warmOnBackground() {
        if (backgroundWarmed) return
        backgroundWarmed = true
        runCatching {
            // Thread-safe Kotlin `by lazy` custom editor toolbar vectors
            UndoArrowIcon
            RedoArrowIcon
            RoundedChecklistIcon
            SerifBoldIcon
            SerifItalicIcon
            SerifUnderlineIcon

            // Lightweight class-loading & static init of editor document/formatting engines
            InlineDocumentEngine.buildBlocks("", emptyList())
            RichTextSpanEngine.normalize(emptyList(), 0)
            EditorListHelper.detectActiveListKind("", 0)
            NoteFormatters.formatRelativeTime(0L, 0L)
            NotePaginator.pageIndexForContentOffset(emptyList(), 0)
            ChecklistOperations.activeItems(emptyList())
            BottomLiftedRoundedRectShape(cornerRadiusPx = 48f, bottomInsetPx = 0f)
            NoteEditorSessionState("", emptyList(), emptyList())
            NoteEditorOverlayState()
        }
    }

    /**
     * Touches Material `Icons.*` used by the editor top bar & bottom toolbar on the main thread
     * (after Home's first frame) because Material icon getters cache into unsynchronized fields.
     */
    fun warmMainThreadIcons() {
        if (mainIconsWarmed) return
        mainIconsWarmed = true
        runCatching {
            Icons.AutoMirrored.Rounded.ArrowBack
            Icons.Outlined.PushPin
            Icons.Rounded.PushPin
            Icons.Rounded.MoreVert
            Icons.Rounded.Add
            Icons.Rounded.ArrowDropDown
            Icons.Rounded.FormatListNumbered
            Icons.AutoMirrored.Rounded.FormatListBulleted
            Icons.AutoMirrored.Rounded.FormatAlignLeft
            Icons.AutoMirrored.Rounded.FormatIndentIncrease
            Icons.AutoMirrored.Rounded.FormatIndentDecrease
        }
    }
}
