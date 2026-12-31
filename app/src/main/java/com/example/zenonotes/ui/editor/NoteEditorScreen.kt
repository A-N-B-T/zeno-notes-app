package com.example.zenonotes.ui.editor

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import android.view.inputmethod.InputMethodManager
import androidx.core.content.ContextCompat
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.zenonotes.data.local.ChecklistOperations
import com.example.zenonotes.data.local.NoteAttachment
import com.example.zenonotes.data.local.RichTextSpan
import com.example.zenonotes.data.local.RichTextSpanEngine
import com.example.zenonotes.data.local.RichTextStyle
import com.example.zenonotes.data.preferences.EditorPageViewMode
import com.example.zenonotes.ui.components.SamsungStyleColorPickerModal
import com.example.zenonotes.ui.theme.LocalIsDarkTheme
import com.example.zenonotes.ui.theme.ZenoMotion
import com.example.zenonotes.ui.theme.encodeCustomNoteColorKey
import com.example.zenonotes.ui.theme.parseCustomNoteColorArgb
import com.example.zenonotes.ui.theme.resolveNoteSurfaceColors
import com.example.zenonotes.ui.util.ActiveListKind
import com.example.zenonotes.ui.util.EditorListHelper
import com.example.zenonotes.ui.util.FindMatch
import com.example.zenonotes.ui.util.FindSection
import com.example.zenonotes.ui.util.ImeRewriteReconciliation
import com.example.zenonotes.ui.util.ListEditResult
import com.example.zenonotes.ui.util.LocalSmoothImeController
import com.example.zenonotes.ui.util.MeasuredVisualLine
import com.example.zenonotes.ui.util.NoteAttachmentManager
import com.example.zenonotes.ui.util.NoteBackgroundManager
import com.example.zenonotes.ui.util.NoteFindHelper
import com.example.zenonotes.ui.util.NoteFormatters
import com.example.zenonotes.ui.util.NotePage
import com.example.zenonotes.ui.util.NotePaginator
import com.example.zenonotes.ui.util.PendingImeRewrite
import com.example.zenonotes.ui.viewmodel.EditorUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.roundToInt

private enum class ToolbarColorTarget {
    TEXT,
    HIGHLIGHT,
    NOTE_BACKGROUND,
}

internal const val EDITOR_HANDLE_SCALE = 0.66f

/**
 * Suppresses Compose `BasicTextField`'s default `BringIntoView` jump on focus gain (which fires
 * before tap selection updates and jerks long notes toward a stale pre-tap cursor position).
 * All caret, checklist, find-match, and 1:1 IME-rise scrolling is driven directly by the editor's
 * own IME-locked scroll controllers.
 */
@OptIn(ExperimentalFoundationApi::class)
private val EditorNoOpBringIntoViewSpec = object : BringIntoViewSpec {
    override fun calculateScrollDistance(
        offset: Float,
        size: Float,
        containerSize: Float,
    ): Float = 0f
}

internal fun shouldShowEditorPageIndicator(pageViewMode: EditorPageViewMode): Boolean =
    pageViewMode == EditorPageViewMode.HORIZONTAL

internal const val EDITOR_CARD_CORNER_RADIUS_DP = 24f

/**
 * Computes the visible bottom Y coordinate of the rounded note card when lifted 1:1 with the IME
 * without resizing its layout height, clamped to keep the rounded outline valid on tiny viewports.
 */
internal fun resolveEditorCardVisibleBottomPx(
    cardHeightPx: Float,
    imeLiftPx: Float,
    cornerRadiusPx: Float,
): Float {
    if (cardHeightPx <= 0f) return 0f
    val minHeight = (cornerRadiusPx * 2f).coerceAtMost(cardHeightPx)
    return (cardHeightPx - imeLiftPx.coerceAtLeast(0f)).coerceIn(minHeight, cardHeightPx)
}

/**
 * GPU-only rounded rectangle shape whose bottom edge lifts by [bottomInsetPx] inside
 * `Modifier.graphicsLayer`, allowing the note paper card's rounded bottom corners, clip, and
 * elevation shadow to glide 1:1 with the keyboard without triggering recomposition, re-measurement,
 * background image re-cropping, or Horizontal page re-pagination.
 */
internal data class BottomLiftedRoundedRectShape(
    val cornerRadiusPx: Float,
    val bottomInsetPx: Float,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val visibleBottom = resolveEditorCardVisibleBottomPx(
            cardHeightPx = size.height,
            imeLiftPx = bottomInsetPx,
            cornerRadiusPx = cornerRadiusPx,
        )
        val effectiveRadius = cornerRadiusPx
            .coerceAtMost(minOf(size.width, visibleBottom) / 2f)
            .coerceAtLeast(0f)
        return Outline.Rounded(
            RoundRect(
                left = 0f,
                top = 0f,
                right = size.width,
                bottom = visibleBottom,
                cornerRadius = CornerRadius(effectiveRadius, effectiveRadius),
            ),
        )
    }
}

/**
 * Scales `dp` units (such as Compose's hardcoded 25.dp cursor/selection teardrop handles) by
 * [handleScale] while delegating all `sp` conversions directly to [base].
 *
 * Plain `Density(density * 0.66f, fontScale / 0.66f)` triggers Android 14+ nonlinear font scaling
 * (`FontScaleConverter` activates whenever `fontScale >= 1.15f`), which shrinks editor titles and
 * body lines inside `BasicTextField` relative to `TextMeasurer` and creates a large bottom gap in
 * Horizontal page mode. Delegating `sp` conversions to [base] keeps every `.sp` measurement
 * bit-for-bit identical to [base] (including the user's OS font scale) while keeping compact handles.
 */
internal class HandleScaledDensity(
    private val base: Density,
    private val handleScale: Float,
) : Density {
    override val density: Float = base.density * handleScale
    override val fontScale: Float = base.fontScale / handleScale

    override fun TextUnit.toDp(): Dp =
        (with(base) { this@toDp.toPx() } / this@HandleScaledDensity.density).dp

    override fun Dp.toSp(): TextUnit {
        val px = this@toSp.value * this@HandleScaledDensity.density
        return with(base) { px.toSp() }
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is HandleScaledDensity) return false
        return base == other.base && handleScale == other.handleScale
    }

    override fun hashCode(): Int = 31 * base.hashCode() + handleScale.hashCode()
}

/**
 * Scales Compose's hardcoded 25.dp cursor/selection teardrop handles down to a sleek ~16.5.dp
 * while keeping all `.sp` typography sizes and line heights 100% invariant with [LocalDensity],
 * and immediately hides handle tinting whenever overlays/menus are active.
 */
@Composable
internal fun CompactCursorHandleScope(
    hideHandles: Boolean,
    handleScale: Float = EDITOR_HANDLE_SCALE,
    content: @Composable () -> Unit,
) {
    val baseDensity = LocalDensity.current
    val compactDensity = remember(baseDensity, handleScale) {
        HandleScaledDensity(
            base = baseDensity,
            handleScale = handleScale,
        )
    }
    val baseSelectionColors = LocalTextSelectionColors.current
    val effectiveSelectionColors = remember(baseSelectionColors, hideHandles) {
        if (hideHandles) {
            TextSelectionColors(
                handleColor = Color.Transparent,
                backgroundColor = baseSelectionColors.backgroundColor,
            )
        } else {
            baseSelectionColors
        }
    }
    CompositionLocalProvider(
        LocalDensity provides compactDensity,
        LocalTextSelectionColors provides effectiveSelectionColors,
        content = content,
    )
}

private data class VerticalCaretScrollState(
    val isFocused: Boolean,
    val selection: TextRange,
    val textLength: Int,
    val layout: TextLayoutResult?,
    val imeLiftPx: Int,
    val viewportHeightPx: Int,
    val maxScroll: Int,
)

private data class ChecklistScrollState(
    val focusedItemId: String?,
    val boundsInRoot: Pair<Float, Float>?,
    val imeLiftPx: Int,
    val viewportHeightPx: Int,
    val maxScroll: Int,
)

private data class HorizontalCaretScrollState(
    val isFocused: Boolean,
    val currentPage: Int,
    val selection: TextRange,
    val textLength: Int,
    val layout: TextLayoutResult?,
    val imeLiftPx: Int,
    val viewportHeightPx: Int,
    val maxScroll: Int,
)

private data class HorizontalPageEditOutcome(
    val pageValue: TextFieldValue,
    val fullText: String,
    val globalSelection: TextRange,
    val textChanged: Boolean,
)

private class LivePageSliceState(
    var startIndex: Int,
    var endIndex: Int,
    var syncedFullText: String,
)

private fun mapGlobalSelectionToPage(
    globalSelection: TextRange,
    page: NotePage,
): TextRange {
    val len = page.text.length
    val gStart = minOf(globalSelection.start, globalSelection.end)
    val gEnd = maxOf(globalSelection.start, globalSelection.end)
    return when {
        gStart >= page.startIndex && gEnd <= page.endIndex -> TextRange(
            (globalSelection.start - page.startIndex).coerceIn(0, len),
            (globalSelection.end - page.startIndex).coerceIn(0, len),
        )
        gEnd <= page.startIndex -> TextRange(0)
        gStart >= page.endIndex -> TextRange(len)
        else -> TextRange(
            (globalSelection.start - page.startIndex).coerceIn(0, len),
            (globalSelection.end - page.startIndex).coerceIn(0, len),
        )
    }
}

@Composable
fun NoteEditorScreen(
    uiState: EditorUiState,
    pageViewMode: EditorPageViewMode,
    recentCustomColors: List<Long> = emptyList(),
    onAddRecentCustomColor: (Long) -> Unit = {},
    onTitleChange: (String) -> Unit,
    onContentChange: (String, List<RichTextSpan>?, TextRange) -> Unit,
    onSpansChange: (List<RichTextSpan>) -> Unit,
    onAddChecklistItem: (text: String, afterItemId: String?, spans: List<RichTextSpan>) -> String,
    onSplitChecklistItem: (
        itemId: String,
        beforeText: String,
        beforeSpans: List<RichTextSpan>,
        afterText: String,
        afterSpans: List<RichTextSpan>,
        insertAfterItemId: String?,
    ) -> String,
    onMergeChecklistItemWithPrevious: (String) -> Pair<String, Int>?,
    onEnableChecklistFromBody: () -> String,
    onDisableChecklistToBody: () -> String,
    onChecklistItemContentChange: (String, String, List<RichTextSpan>?, TextRange) -> Unit,
    onChecklistItemSpansChange: (String, List<RichTextSpan>) -> Unit,
    onToggleChecklistItem: (String) -> Unit,
    onRemoveChecklistItem: (String) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onAddAttachment: (NoteAttachment) -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onColorChange: (String) -> Unit = {},
    onBackgroundChange: (String?) -> Unit,
    onPageViewSelect: (EditorPageViewMode) -> Unit,
    onTogglePin: () -> Unit,
    onDeleteNote: () -> Unit,
    onSaveImmediately: () -> Unit,
    onShowToast: (String) -> Unit = {},
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val view = LocalView.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val smoothImeController = LocalSmoothImeController.current
    val scope = rememberCoroutineScope()

    fun dismissKeyboardNow() {
        if (smoothImeController != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            smoothImeController.hideImeSmoothly(anchorView = view) {
                focusManager.clearFocus(force = true)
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

    val resolvedSurfaceColors = remember(uiState.colorKey, isDark) {
        resolveNoteSurfaceColors(uiState.colorKey, isDark)
    }
    val animatedCardColor by animateColorAsState(
        targetValue = resolvedSurfaceColors.cardColor,
        animationSpec = tween(durationMillis = 220),
        label = "editorCardBackground",
    )
    val animatedAmbientTint by animateColorAsState(
        targetValue = resolvedSurfaceColors.ambientTint,
        animationSpec = tween(durationMillis = 260),
        label = "editorAmbientTint",
    )

    var showOverflowMenu by remember { mutableStateOf(false) }
    var showInsertMenu by remember { mutableStateOf(false) }
    var showFontSizeMenu by remember { mutableStateOf(false) }
    var showAlignmentMenu by remember { mutableStateOf(false) }
    var showSketchPad by remember { mutableStateOf(false) }
    var activeToolbarColorPicker by remember { mutableStateOf<ToolbarColorTarget?>(null) }
    var customColorModalTarget by remember { mutableStateOf<ToolbarColorTarget?>(null) }
    var fontSizeSp by remember(uiState.noteId) { mutableIntStateOf(16) }
    var textAlign by remember(uiState.noteId) { mutableStateOf(TextAlign.Start) }
    var typingStyle by remember(uiState.noteId) { mutableStateOf(RichTextStyle()) }
    var bodyTextFieldValue by remember(uiState.noteId) {
        mutableStateOf(TextFieldValue(uiState.content, TextRange(uiState.content.length)))
    }
    var localSpans by remember(uiState.noteId) {
        mutableStateOf(uiState.spans)
    }
    var globalBodySelection by remember(uiState.noteId) {
        mutableStateOf(TextRange(uiState.content.length))
    }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }
    var savedSelectionBeforeColorModal by remember(uiState.noteId) { mutableStateOf<TextRange?>(null) }
    var savedChecklistItemIdBeforeColorModal by remember(uiState.noteId) { mutableStateOf<String?>(null) }
    var savedChecklistSelectionBeforeColorModal by remember(uiState.noteId) { mutableStateOf<TextRange?>(null) }
    var restoreBodyFocusAfterColorModal by remember(uiState.noteId) { mutableStateOf(false) }
    var rootLeftPx by remember { mutableFloatStateOf(0f) }
    var fontSizeAnchorCenterXPx by remember { mutableFloatStateOf(0f) }
    var alignmentAnchorCenterXPx by remember { mutableFloatStateOf(0f) }
    var isBodyFocused by remember(uiState.noteId) { mutableStateOf(false) }
    var focusedChecklistItemId by remember(uiState.noteId) { mutableStateOf<String?>(null) }
    var lastFormattedChecklistItemId by remember(uiState.noteId) { mutableStateOf<String?>(null) }
    var checklistSelections by remember(uiState.noteId) { mutableStateOf<Map<String, TextRange>>(emptyMap()) }
    var pendingChecklistSelectionOverride by remember(uiState.noteId) { mutableStateOf<Pair<String, TextRange>?>(null) }
    var pendingChecklistFocusId by remember(uiState.noteId) { mutableStateOf<String?>(null) }
    var bodyFocusRequestNonce by remember(uiState.noteId) { mutableIntStateOf(0) }
    var checklistFocusRequestNonce by remember(uiState.noteId) { mutableIntStateOf(0) }
    var horizontalEditNonce by remember(uiState.noteId) { mutableIntStateOf(0) }
    var pendingBodyImeRewrite by remember(uiState.noteId) { mutableStateOf<PendingImeRewrite?>(null) }
    var bodyImeResyncNonce by remember(uiState.noteId) { mutableIntStateOf(0) }
    var isCompletedExpanded by remember(uiState.noteId) { mutableStateOf(true) }

    fun requestBodyFocus() {
        focusedChecklistItemId = null
        lastFormattedChecklistItemId = null
        pendingChecklistFocusId = null
        bodyFocusRequestNonce++
    }

    fun requestChecklistFocus(itemId: String, selectionOverride: TextRange? = null) {
        if (selectionOverride != null) {
            pendingChecklistSelectionOverride = itemId to selectionOverride
        }
        pendingChecklistFocusId = itemId
        checklistFocusRequestNonce++
    }

    val activeChecklistTargetId = when {
        isBodyFocused -> null
        focusedChecklistItemId != null && uiState.checklistItems.any { it.id == focusedChecklistItemId } ->
            focusedChecklistItemId
        lastFormattedChecklistItemId != null && uiState.checklistItems.any { it.id == lastFormattedChecklistItemId } ->
            lastFormattedChecklistItemId
        uiState.checklistItems.isNotEmpty() && bodyTextFieldValue.text.isEmpty() ->
            ChecklistOperations.activeItems(uiState.checklistItems).lastOrNull()?.id
                ?: uiState.checklistItems.lastOrNull()?.id
        else -> null
    }
    val activeChecklistItem = remember(uiState.checklistItems, activeChecklistTargetId) {
        activeChecklistTargetId?.let { id -> uiState.checklistItems.firstOrNull { it.id == id } }
    }
    val activeChecklistSelection = remember(checklistSelections, activeChecklistItem) {
        if (activeChecklistItem == null) {
            TextRange(0)
        } else {
            val raw = checklistSelections[activeChecklistItem.id]
                ?: TextRange(activeChecklistItem.text.length)
            TextRange(
                raw.start.coerceIn(0, activeChecklistItem.text.length),
                raw.end.coerceIn(0, activeChecklistItem.text.length),
            )
        }
    }

    fun handleSelectNoteColor(colorKey: String) {
        val previousBg = uiState.backgroundUri
        onColorChange(colorKey)
        if (!previousBg.isNullOrBlank()) {
            onBackgroundChange(null)
            scope.launch {
                NoteBackgroundManager.deleteBackgroundFileIfUnused(context, previousBg)
            }
        }
    }

    fun openCustomColorModal(target: ToolbarColorTarget) {
        if (target == ToolbarColorTarget.NOTE_BACKGROUND) {
            savedSelectionBeforeColorModal = null
            savedChecklistItemIdBeforeColorModal = null
            savedChecklistSelectionBeforeColorModal = null
            restoreBodyFocusAfterColorModal = false
        } else if (activeChecklistItem != null) {
            savedSelectionBeforeColorModal = null
            savedChecklistItemIdBeforeColorModal = activeChecklistItem.id
            savedChecklistSelectionBeforeColorModal = activeChecklistSelection
            restoreBodyFocusAfterColorModal = false
        } else {
            savedSelectionBeforeColorModal = globalBodySelection
            savedChecklistItemIdBeforeColorModal = null
            savedChecklistSelectionBeforeColorModal = null
            restoreBodyFocusAfterColorModal = isBodyFocused
        }
        activeToolbarColorPicker = null
        // Clear focus so Compose dismisses the floating cursor teardrop popup before showing the modal
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        customColorModalTarget = target
    }

    fun closeCustomColorModal() {
        val savedSelection = savedSelectionBeforeColorModal
        val savedChecklistId = savedChecklistItemIdBeforeColorModal
        val savedChecklistSel = savedChecklistSelectionBeforeColorModal
        val shouldRestoreFocus = restoreBodyFocusAfterColorModal
        savedSelectionBeforeColorModal = null
        savedChecklistItemIdBeforeColorModal = null
        savedChecklistSelectionBeforeColorModal = null
        restoreBodyFocusAfterColorModal = false
        customColorModalTarget = null
        if (savedChecklistId != null && uiState.checklistItems.any { it.id == savedChecklistId }) {
            val targetItem = uiState.checklistItems.first { it.id == savedChecklistId }
            val restoredSel = savedChecklistSel?.let {
                TextRange(
                    it.start.coerceIn(0, targetItem.text.length),
                    it.end.coerceIn(0, targetItem.text.length),
                )
            } ?: TextRange(targetItem.text.length)
            checklistSelections = checklistSelections + (savedChecklistId to restoredSel)
            lastFormattedChecklistItemId = savedChecklistId
            requestChecklistFocus(savedChecklistId, selectionOverride = restoredSel)
            return
        }
        if (savedSelection != null) {
            val textLen = bodyTextFieldValue.text.length
            val restored = TextRange(
                savedSelection.start.coerceIn(0, textLen),
                savedSelection.end.coerceIn(0, textLen),
            )
            bodyTextFieldValue = bodyTextFieldValue.copy(selection = restored)
            globalBodySelection = restored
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
        showOverflowMenu = false
        if (!keepInsert) showInsertMenu = false
        if (!keepFontSize) showFontSizeMenu = false
        if (!keepAlignment) showAlignmentMenu = false
        if (!keepColorPicker) {
            activeToolbarColorPicker = null
            if (customColorModalTarget != null) {
                closeCustomColorModal()
            }
        }
    }

    // Sync local editor state ONLY when a note loads or Undo/Redo updates content externally
    LaunchedEffect(uiState.noteId, uiState.isLoaded, uiState.externalContentVersion) {
        if (uiState.isLoaded) {
            val text = uiState.content
            val targetSel = if (uiState.externalContentVersion == 0) {
                TextRange(text.length)
            } else {
                val desired = uiState.externalSelection
                if (desired != null) {
                    TextRange(
                        desired.start.coerceIn(0, text.length),
                        desired.end.coerceIn(0, text.length),
                    )
                } else {
                    TextRange(text.length)
                }
            }
            bodyTextFieldValue = TextFieldValue(text, targetSel)
            localSpans = uiState.spans
            globalBodySelection = targetSel
            pendingBodyImeRewrite = null
            typingStyle = RichTextSpanEngine.resolveStyleAt(
                spans = uiState.spans,
                selectionStart = targetSel.start,
                selectionEnd = targetSel.end,
                textLength = text.length,
            )
        }
    }

    // Keep checklist focus & typingStyle synced after Undo / Redo on checklist items
    LaunchedEffect(uiState.noteId, uiState.externalChecklistVersion) {
        if (uiState.externalChecklistVersion > 0) {
            val focusId = uiState.externalChecklistFocusId
            if (focusId != null && uiState.checklistItems.any { it.id == focusId }) {
                lastFormattedChecklistItemId = focusId
                requestChecklistFocus(focusId)
            }
            val syncTarget = (focusId ?: focusedChecklistItemId ?: lastFormattedChecklistItemId)?.let { id ->
                uiState.checklistItems.firstOrNull { it.id == id }
            }
            if (syncTarget != null) {
                val endSel = TextRange(syncTarget.text.length)
                checklistSelections = checklistSelections + (syncTarget.id to endSel)
                typingStyle = RichTextSpanEngine.resolveStyleAt(
                    spans = syncTarget.spans,
                    selectionStart = endSel.start,
                    selectionEnd = endSel.end,
                    textLength = syncTarget.text.length,
                )
            }
        }
    }

    val activeRangeStyle = remember(
        activeChecklistItem,
        activeChecklistSelection,
        localSpans,
        globalBodySelection,
        bodyTextFieldValue.text.length,
        typingStyle,
    ) {
        if (activeChecklistItem != null) {
            if (!activeChecklistSelection.collapsed) {
                RichTextSpanEngine.resolveStyleAt(
                    spans = activeChecklistItem.spans,
                    selectionStart = activeChecklistSelection.start,
                    selectionEnd = activeChecklistSelection.end,
                    textLength = activeChecklistItem.text.length,
                )
            } else {
                typingStyle
            }
        } else if (!globalBodySelection.collapsed) {
            RichTextSpanEngine.resolveStyleAt(
                spans = localSpans,
                selectionStart = globalBodySelection.start,
                selectionEnd = globalBodySelection.end,
                textLength = bodyTextFieldValue.text.length,
            )
        } else {
            typingStyle
        }
    }
    val activeListKind = remember(
        bodyTextFieldValue.text,
        globalBodySelection,
        uiState.checklistItems.isEmpty(),
        isBodyFocused,
    ) {
        if (uiState.checklistItems.isEmpty() || isBodyFocused) {
            EditorListHelper.detectActiveListKind(bodyTextFieldValue.text, globalBodySelection.end)
        } else {
            ActiveListKind.NONE
        }
    }
    val formatState = remember(activeRangeStyle, activeListKind, fontSizeSp, textAlign) {
        EditorFormatState(
            isBold = activeRangeStyle.bold,
            isItalic = activeRangeStyle.italic,
            isUnderline = activeRangeStyle.underline,
            isBulletListActive = activeListKind == ActiveListKind.BULLET,
            isNumberedListActive = activeListKind == ActiveListKind.NUMBERED,
            fontSizeSp = activeRangeStyle.fontSizeSp ?: fontSizeSp,
            textColor = activeRangeStyle.textColorArgb?.let { Color(it.toInt()) },
            highlightColor = activeRangeStyle.highlightColorArgb?.let { Color(it.toInt()) },
            textAlign = textAlign,
        )
    }

    fun applyCharacterStyle(
        selectionAction: (spans: List<RichTextSpan>, start: Int, end: Int, len: Int) -> List<RichTextSpan>,
        collapsedTransform: (RichTextStyle) -> RichTextStyle,
        selectionOverride: TextRange? = null,
        checklistItemIdOverride: String? = null,
    ) {
        val targetChecklistId = checklistItemIdOverride ?: activeChecklistTargetId
        val targetChecklist = targetChecklistId?.let { id ->
            uiState.checklistItems.firstOrNull { it.id == id }
        }
        if (targetChecklist != null) {
            val sel = selectionOverride ?: activeChecklistSelection
            val textLen = targetChecklist.text.length
            val start = minOf(sel.start, sel.end).coerceIn(0, textLen)
            val end = maxOf(sel.start, sel.end).coerceIn(0, textLen)
            if (start < end) {
                val nextSpans = selectionAction(targetChecklist.spans, start, end, textLen)
                onChecklistItemSpansChange(targetChecklist.id, nextSpans)
                typingStyle = RichTextSpanEngine.resolveStyleAt(nextSpans, start, end, textLen)
            } else {
                typingStyle = collapsedTransform(typingStyle)
            }
            return
        }

        val sel = selectionOverride ?: globalBodySelection
        val textLen = bodyTextFieldValue.text.length
        val start = minOf(sel.start, sel.end).coerceIn(0, textLen)
        val end = maxOf(sel.start, sel.end).coerceIn(0, textLen)
        if (start < end) {
            val nextSpans = selectionAction(localSpans, start, end, textLen)
            localSpans = nextSpans
            onSpansChange(nextSpans)
            typingStyle = RichTextSpanEngine.resolveStyleAt(nextSpans, start, end, textLen)
        } else {
            typingStyle = collapsedTransform(typingStyle)
        }
    }

    fun handleVerticalBodyValueChange(incoming: TextFieldValue) {
        val nowMs = SystemClock.uptimeMillis()
        val previous = bodyTextFieldValue
        val effectiveIncoming = when (
            val reconciled = EditorListHelper.reconcileIncomingAfterRewrite(
                guard = pendingBodyImeRewrite,
                incoming = incoming,
                nowMs = nowMs,
            )
        ) {
            ImeRewriteReconciliation.IgnoreStaleEcho -> {
                // Force BasicTextField to re-run EditProcessor.reset(bodyTextFieldValue) without losing focus
                bodyImeResyncNonce++
                return
            }
            is ImeRewriteReconciliation.Rebased -> {
                pendingBodyImeRewrite = reconciled.updatedGuard
                bodyImeResyncNonce++
                reconciled.value
            }
            ImeRewriteReconciliation.Synced -> {
                pendingBodyImeRewrite = null
                incoming
            }
        }

        val listContinuation = if (effectiveIncoming.text != previous.text) {
            EditorListHelper.handleEnterContinuation(
                oldText = previous.text,
                oldSelection = previous.selection,
                newText = effectiveIncoming.text,
                newSelection = effectiveIncoming.selection,
            )
        } else {
            null
        }
        val resolved = if (listContinuation != null) {
            TextFieldValue(listContinuation.text, listContinuation.selection)
        } else {
            effectiveIncoming
        }
        if (listContinuation != null) {
            pendingBodyImeRewrite = PendingImeRewrite(
                preRewriteText = effectiveIncoming.text,
                preRewriteCursor = effectiveIncoming.selection.end.coerceIn(0, effectiveIncoming.text.length),
                rewrittenText = resolved.text,
                rewrittenSelection = resolved.selection,
                insertedPrefix = listContinuation.insertedPrefix,
                createdAtMs = nowMs,
            )
            bodyImeResyncNonce++
        }
        bodyTextFieldValue = resolved
        globalBodySelection = resolved.selection

        if (resolved.text != previous.text) {
            val nextSpans = if (listContinuation != null) {
                // Preserve active typingStyle on any autocorrected word right before '\n',
                // then shift spans losslessly around the inserted prefix / renumbering.
                val midSpans = RichTextSpanEngine.applyTextEdit(
                    oldText = previous.text,
                    newText = effectiveIncoming.text,
                    oldSpans = localSpans,
                    oldSelectionStart = previous.selection.start,
                    oldSelectionEnd = previous.selection.end,
                    newSelectionStart = effectiveIncoming.selection.start,
                    newSelectionEnd = effectiveIncoming.selection.end,
                    typingStyle = typingStyle,
                )
                RichTextSpanEngine.applyRangeReplacements(
                    oldSpans = midSpans,
                    replacements = listContinuation.rangeReplacements,
                    newTextLength = resolved.text.length,
                )
            } else {
                RichTextSpanEngine.applyTextEdit(
                    oldText = previous.text,
                    newText = resolved.text,
                    oldSpans = localSpans,
                    oldSelectionStart = previous.selection.start,
                    oldSelectionEnd = previous.selection.end,
                    newSelectionStart = resolved.selection.start,
                    newSelectionEnd = resolved.selection.end,
                    typingStyle = typingStyle,
                )
            }
            localSpans = nextSpans
            onContentChange(resolved.text, nextSpans, resolved.selection)
            if (resolved.text.length < previous.text.length) {
                typingStyle = RichTextSpanEngine.resolveStyleAt(
                    spans = nextSpans,
                    selectionStart = resolved.selection.start,
                    selectionEnd = resolved.selection.end,
                    textLength = resolved.text.length,
                )
            }
        } else if (resolved.selection != previous.selection) {
            typingStyle = RichTextSpanEngine.resolveStyleAt(
                spans = localSpans,
                selectionStart = resolved.selection.start,
                selectionEnd = resolved.selection.end,
                textLength = resolved.text.length,
            )
        }
    }

    fun handleHorizontalPageEdit(
        livePage: NotePage,
        previousPageValue: TextFieldValue,
        incomingPageValue: TextFieldValue,
    ): HorizontalPageEditOutcome {
        val nowMs = SystemClock.uptimeMillis()
        val currentFullText = bodyTextFieldValue.text
        val safeStart = livePage.startIndex.coerceIn(0, currentFullText.length)
        val safeEnd = livePage.endIndex.coerceIn(safeStart, currentFullText.length)

        val candidateFullFromIncoming = NotePaginator.applyPageEdit(
            fullContent = currentFullText,
            page = livePage.copy(startIndex = safeStart, endIndex = safeEnd),
            updatedPageText = incomingPageValue.text,
        )
        val incomingGlobalStart = (safeStart + incomingPageValue.selection.start).coerceIn(0, candidateFullFromIncoming.length)
        val incomingGlobalEnd = (safeStart + incomingPageValue.selection.end).coerceIn(0, candidateFullFromIncoming.length)

        val effectivePageValue = when (
            val reconciled = EditorListHelper.reconcileIncomingAfterRewrite(
                guard = pendingBodyImeRewrite,
                incoming = TextFieldValue(
                    text = candidateFullFromIncoming,
                    selection = TextRange(incomingGlobalStart, incomingGlobalEnd),
                    composition = incomingPageValue.composition,
                ),
                nowMs = nowMs,
            )
        ) {
            ImeRewriteReconciliation.IgnoreStaleEcho -> {
                bodyImeResyncNonce++
                return HorizontalPageEditOutcome(
                    pageValue = previousPageValue,
                    fullText = currentFullText,
                    globalSelection = globalBodySelection,
                    textChanged = false,
                )
            }
            is ImeRewriteReconciliation.Rebased -> {
                pendingBodyImeRewrite = reconciled.updatedGuard
                bodyImeResyncNonce++
                val tailLen = (currentFullText.length - safeEnd).coerceAtLeast(0)
                val rebasedPageEnd = (reconciled.value.text.length - tailLen).coerceIn(safeStart, reconciled.value.text.length)
                val rebasedPageText = reconciled.value.text.substring(safeStart, rebasedPageEnd)
                val rebasedPageSel = TextRange(
                    (reconciled.value.selection.start - safeStart).coerceIn(0, rebasedPageText.length),
                    (reconciled.value.selection.end - safeStart).coerceIn(0, rebasedPageText.length),
                )
                TextFieldValue(rebasedPageText, rebasedPageSel)
            }
            ImeRewriteReconciliation.Synced -> {
                pendingBodyImeRewrite = null
                incomingPageValue
            }
        }

        val listContinuation = if (effectivePageValue.text != previousPageValue.text) {
            EditorListHelper.handleEnterContinuation(
                oldText = previousPageValue.text,
                oldSelection = previousPageValue.selection,
                newText = effectivePageValue.text,
                newSelection = effectivePageValue.selection,
            )
        } else {
            null
        }
        val resolvedPageValue = if (listContinuation != null) {
            TextFieldValue(listContinuation.text, listContinuation.selection)
        } else {
            effectivePageValue
        }

        val prevGlobalStart = (safeStart + previousPageValue.selection.start).coerceIn(0, currentFullText.length)
        val prevGlobalEnd = (safeStart + previousPageValue.selection.end).coerceIn(0, currentFullText.length)

        if (resolvedPageValue.text != previousPageValue.text) {
            val midFull = NotePaginator.applyPageEdit(
                fullContent = currentFullText,
                page = livePage.copy(startIndex = safeStart, endIndex = safeEnd),
                updatedPageText = effectivePageValue.text,
            )
            val updatedFull = NotePaginator.applyPageEdit(
                fullContent = currentFullText,
                page = livePage.copy(startIndex = safeStart, endIndex = safeEnd),
                updatedPageText = resolvedPageValue.text,
            )
            val nextGlobalStart = (safeStart + resolvedPageValue.selection.start).coerceIn(0, updatedFull.length)
            val nextGlobalEnd = (safeStart + resolvedPageValue.selection.end).coerceIn(0, updatedFull.length)
            val nextGlobalSel = TextRange(nextGlobalStart, nextGlobalEnd)
            if (listContinuation != null) {
                val midGlobalCursor = (safeStart + effectivePageValue.selection.end).coerceIn(0, midFull.length)
                pendingBodyImeRewrite = PendingImeRewrite(
                    preRewriteText = midFull,
                    preRewriteCursor = midGlobalCursor,
                    rewrittenText = updatedFull,
                    rewrittenSelection = nextGlobalSel,
                    insertedPrefix = listContinuation.insertedPrefix,
                    createdAtMs = nowMs,
                )
                bodyImeResyncNonce++
            }
            val nextSpans = if (listContinuation != null) {
                val midGlobalStart = (safeStart + effectivePageValue.selection.start).coerceIn(0, midFull.length)
                val midGlobalEnd = (safeStart + effectivePageValue.selection.end).coerceIn(0, midFull.length)
                val midSpans = RichTextSpanEngine.applyTextEdit(
                    oldText = currentFullText,
                    newText = midFull,
                    oldSpans = localSpans,
                    oldSelectionStart = prevGlobalStart,
                    oldSelectionEnd = prevGlobalEnd,
                    newSelectionStart = midGlobalStart,
                    newSelectionEnd = midGlobalEnd,
                    typingStyle = typingStyle,
                )
                val globalReplacements = listContinuation.rangeReplacements.map { (s, e, len) ->
                    Triple(safeStart + s, safeStart + e, len)
                }
                RichTextSpanEngine.applyRangeReplacements(
                    oldSpans = midSpans,
                    replacements = globalReplacements,
                    newTextLength = updatedFull.length,
                )
            } else {
                RichTextSpanEngine.applyTextEdit(
                    oldText = currentFullText,
                    newText = updatedFull,
                    oldSpans = localSpans,
                    oldSelectionStart = prevGlobalStart,
                    oldSelectionEnd = prevGlobalEnd,
                    newSelectionStart = nextGlobalStart,
                    newSelectionEnd = nextGlobalEnd,
                    typingStyle = typingStyle,
                )
            }
            bodyTextFieldValue = TextFieldValue(updatedFull, nextGlobalSel)
            localSpans = nextSpans
            globalBodySelection = nextGlobalSel
            horizontalEditNonce++
            onContentChange(updatedFull, nextSpans, nextGlobalSel)
            if (updatedFull.length < currentFullText.length) {
                typingStyle = RichTextSpanEngine.resolveStyleAt(
                    spans = nextSpans,
                    selectionStart = nextGlobalStart,
                    selectionEnd = nextGlobalEnd,
                    textLength = updatedFull.length,
                )
            }
            return HorizontalPageEditOutcome(
                pageValue = resolvedPageValue,
                fullText = updatedFull,
                globalSelection = nextGlobalSel,
                textChanged = true,
            )
        } else if (resolvedPageValue.selection != previousPageValue.selection) {
            val nextGlobalStart = (safeStart + resolvedPageValue.selection.start).coerceIn(0, currentFullText.length)
            val nextGlobalEnd = (safeStart + resolvedPageValue.selection.end).coerceIn(0, currentFullText.length)
            val nextGlobalSel = TextRange(nextGlobalStart, nextGlobalEnd)
            bodyTextFieldValue = bodyTextFieldValue.copy(selection = nextGlobalSel)
            globalBodySelection = nextGlobalSel
            typingStyle = RichTextSpanEngine.resolveStyleAt(
                spans = localSpans,
                selectionStart = nextGlobalStart,
                selectionEnd = nextGlobalEnd,
                textLength = currentFullText.length,
            )
            return HorizontalPageEditOutcome(
                pageValue = resolvedPageValue,
                fullText = currentFullText,
                globalSelection = nextGlobalSel,
                textChanged = false,
            )
        }
        return HorizontalPageEditOutcome(
            pageValue = resolvedPageValue,
            fullText = currentFullText,
            globalSelection = globalBodySelection,
            textChanged = false,
        )
    }

    fun handleHorizontalPageBackspaceAtStart(page: NotePage) {
        val currentFullText = bodyTextFieldValue.text
        val deleteIndex = page.startIndex - 1
        if (deleteIndex < 0 || deleteIndex >= currentFullText.length) return
        val updatedFull = currentFullText.removeRange(deleteIndex, deleteIndex + 1)
        val nextSel = TextRange(deleteIndex.coerceIn(0, updatedFull.length))
        val nextSpans = RichTextSpanEngine.applyTextEdit(
            oldText = currentFullText,
            newText = updatedFull,
            oldSpans = localSpans,
            oldSelectionStart = page.startIndex.coerceIn(0, currentFullText.length),
            oldSelectionEnd = page.startIndex.coerceIn(0, currentFullText.length),
            newSelectionStart = nextSel.start,
            newSelectionEnd = nextSel.end,
            typingStyle = typingStyle,
        )
        bodyTextFieldValue = TextFieldValue(updatedFull, nextSel)
        localSpans = nextSpans
        globalBodySelection = nextSel
        horizontalEditNonce++
        onContentChange(updatedFull, nextSpans, nextSel)
        typingStyle = RichTextSpanEngine.resolveStyleAt(
            spans = nextSpans,
            selectionStart = nextSel.start,
            selectionEnd = nextSel.end,
            textLength = updatedFull.length,
        )
    }

    // Find in note state
    var isFindBarOpen by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var activeMatchIndex by remember { mutableIntStateOf(0) }

    // Route all editor toasts through the single unified top-level ZenoToastHost
    fun showEditorToast(message: String) {
        onShowToast(message)
    }

    // Reset transient overlays whenever a different note is opened
    LaunchedEffect(uiState.noteId) {
        showOverflowMenu = false
        showInsertMenu = false
        showFontSizeMenu = false
        showAlignmentMenu = false
        showSketchPad = false
        activeToolbarColorPicker = null
        customColorModalTarget = null
        isFindBarOpen = false
        findQuery = ""
        activeMatchIndex = 0
    }

    // Load custom background image & softly blurred ambient bitmap asynchronously
    val cardBackgroundBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = uiState.backgroundUri) {
        value = NoteBackgroundManager.loadCardBitmap(context, uiState.backgroundUri, thumbnail = false)
    }
    val ambientBlurredBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = uiState.backgroundUri) {
        value = NoteBackgroundManager.loadAmbientBlurredBitmap(context, uiState.backgroundUri)
    }

    // Keep last loaded bitmap briefly while fading out on background removal
    var displayedCardBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var displayedAmbientBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    if (cardBackgroundBitmap != null) {
        displayedCardBitmap = cardBackgroundBitmap
    }
    if (ambientBlurredBitmap != null) {
        displayedAmbientBitmap = ambientBlurredBitmap
    }
    val hasActiveBackground = !uiState.backgroundUri.isNullOrBlank() && cardBackgroundBitmap != null
    val backgroundImageAlpha by animateFloatAsState(
        targetValue = if (hasActiveBackground) 1f else 0f,
        animationSpec = ZenoMotion.glideTween(420),
        label = "noteBackgroundAlpha",
    )

    // Device image picker for "Change background"
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val previousPath = uiState.backgroundUri
        scope.launch {
            val saved = NoteBackgroundManager.savePickedBackground(
                context = context,
                noteId = uiState.noteId.ifBlank { "draft" },
                sourceUri = uri,
            )
            saved.onSuccess { newPath ->
                onBackgroundChange(newPath)
                if (!previousPath.isNullOrBlank() && previousPath != newPath) {
                    NoteBackgroundManager.deleteBackgroundFileIfUnused(context, previousPath)
                }
            }.onFailure {
                showEditorToast("Could not load image")
            }
        }
    }

    // Android Photo Picker for inline "Add image"
    val inlineImagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val saved = NoteAttachmentManager.savePickedImage(
                context = context,
                noteId = uiState.noteId.ifBlank { "draft" },
                sourceUri = uri,
            )
            saved.onSuccess { attachment ->
                onAddAttachment(attachment)
                showEditorToast("Image added")
            }.onFailure {
                showEditorToast("Could not add image")
            }
        }
    }

    // Native Camera capture for inline "Camera"
    val cameraCaptureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { captured ->
        val file = pendingCameraFile
        pendingCameraFile = null
        if (!captured || file == null) {
            if (file != null) runCatching { file.delete() }
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            val saved = NoteAttachmentManager.finalizeCameraCapture(
                context = context,
                noteId = uiState.noteId.ifBlank { "draft" },
                tempFile = file,
            )
            saved.onSuccess { attachment ->
                onAddAttachment(attachment)
                showEditorToast("Image added")
            }.onFailure {
                showEditorToast("Could not save camera photo")
            }
        }
    }

    // Native Document Picker for inline "Audio file"
    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val saved = NoteAttachmentManager.savePickedAudio(
                context = context,
                noteId = uiState.noteId.ifBlank { "draft" },
                sourceUri = uri,
            )
            saved.onSuccess { attachment ->
                onAddAttachment(attachment)
                showEditorToast("Audio added")
            }.onFailure {
                showEditorToast("Could not add audio file")
            }
        }
    }

    fun launchCameraCapture() {
        runCatching {
            val (file, uri) = NoteAttachmentManager.createCameraCaptureTarget(
                context = context,
                noteId = uiState.noteId.ifBlank { "draft" },
            )
            pendingCameraFile = file
            cameraCaptureLauncher.launch(uri)
        }.onFailure {
            pendingCameraFile = null
            showEditorToast("Camera unavailable")
        }
    }

    fun requiredAudioPermission(): String = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            launchCameraCapture()
        } else {
            showEditorToast("Camera permission is required")
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            audioPickerLauncher.launch(arrayOf("audio/*"))
        } else {
            showEditorToast("Audio permission is required")
        }
    }

    fun launchBackgroundPhotoPicker() {
        imagePickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
        )
    }

    fun launchInlinePhotoPicker() {
        inlineImagePickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
        )
    }

    fun requestCameraAction() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            launchCameraCapture()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun requestAudioAction() {
        val perm = requiredAudioPermission()
        if (ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED) {
            audioPickerLauncher.launch(arrayOf("audio/*"))
        } else {
            audioPermissionLauncher.launch(perm)
        }
    }

    fun handleRemoveAttachment(attachment: NoteAttachment) {
        onRemoveAttachment(attachment.id)
        scope.launch {
            NoteAttachmentManager.deleteAttachmentFile(context, attachment.filePath)
        }
    }

    val titleFocusRequester = remember { FocusRequester() }
    val bodyFocusRequester = remember { FocusRequester() }
    val findFocusRequester = remember { FocusRequester() }

    fun applyProgrammaticBodyEdit(updatedText: String, newSelection: TextRange) {
        val oldText = bodyTextFieldValue.text
        val oldSel = globalBodySelection
        val safeSelection = TextRange(
            newSelection.start.coerceIn(0, updatedText.length),
            newSelection.end.coerceIn(0, updatedText.length),
        )
        val nextSpans = RichTextSpanEngine.applyTextEdit(
            oldText = oldText,
            newText = updatedText,
            oldSpans = localSpans,
            oldSelectionStart = oldSel.start,
            oldSelectionEnd = oldSel.end,
            newSelectionStart = safeSelection.start,
            newSelectionEnd = safeSelection.end,
            typingStyle = RichTextStyle(),
        )
        bodyTextFieldValue = TextFieldValue(updatedText, safeSelection)
        localSpans = nextSpans
        globalBodySelection = safeSelection
        onContentChange(updatedText, nextSpans, safeSelection)
    }

    fun applyProgrammaticBodyEdit(updatedText: String, newCursor: Int) {
        val safeCursor = newCursor.coerceIn(0, updatedText.length)
        applyProgrammaticBodyEdit(updatedText, TextRange(safeCursor))
    }

    fun ensureNormalBodyForListAction() {
        if (uiState.checklistItems.isNotEmpty() && !isBodyFocused) {
            val (_, convertedSpans) = ChecklistOperations.toPlainBodyWithSpans(uiState.checklistItems)
            val prevBody = bodyTextFieldValue.text
            val prevBodySpans = if (prevBody.isBlank()) emptyList() else localSpans
            val convertedBody = onDisableChecklistToBody()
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
            bodyTextFieldValue = TextFieldValue(convertedBody, endSel)
            localSpans = mergedSpans
            globalBodySelection = endSel
            focusedChecklistItemId = null
            lastFormattedChecklistItemId = null
        }
    }

    fun applyProgrammaticListEdit(result: ListEditResult) {
        val oldText = bodyTextFieldValue.text
        val oldSel = globalBodySelection
        val safeSelection = TextRange(
            result.selection.start.coerceIn(0, result.text.length),
            result.selection.end.coerceIn(0, result.text.length),
        )
        val nextSpans = if (result.rangeReplacements.isNotEmpty()) {
            RichTextSpanEngine.applyRangeReplacements(
                oldSpans = localSpans,
                replacements = result.rangeReplacements,
                newTextLength = result.text.length,
            )
        } else {
            RichTextSpanEngine.applyTextEdit(
                oldText = oldText,
                newText = result.text,
                oldSpans = localSpans,
                oldSelectionStart = oldSel.start,
                oldSelectionEnd = oldSel.end,
                newSelectionStart = safeSelection.start,
                newSelectionEnd = safeSelection.end,
                typingStyle = RichTextStyle(),
            )
        }
        if (result.text != oldText) {
            pendingBodyImeRewrite = PendingImeRewrite(
                preRewriteText = oldText,
                preRewriteCursor = oldSel.end.coerceIn(0, oldText.length),
                rewrittenText = result.text,
                rewrittenSelection = safeSelection,
                insertedPrefix = result.insertedPrefix,
                createdAtMs = SystemClock.uptimeMillis(),
            )
            bodyImeResyncNonce++
        }
        bodyTextFieldValue = TextFieldValue(result.text, safeSelection)
        localSpans = nextSpans
        globalBodySelection = safeSelection
        onContentChange(result.text, nextSpans, safeSelection)
    }

    fun handleBulletListToolbarTap() {
        ensureNormalBodyForListAction()
        val result = EditorListHelper.toggleBulletList(
            text = bodyTextFieldValue.text,
            selection = globalBodySelection,
        )
        applyProgrammaticListEdit(result)
        requestBodyFocus()
    }

    fun handleNumberedListToolbarTap() {
        ensureNormalBodyForListAction()
        val result = EditorListHelper.toggleNumberedList(
            text = bodyTextFieldValue.text,
            selection = globalBodySelection,
        )
        applyProgrammaticListEdit(result)
        requestBodyFocus()
    }

    fun handleIndentToolbarTap() {
        if (uiState.checklistItems.isNotEmpty() && !isBodyFocused) return
        val result = EditorListHelper.indentLines(
            text = bodyTextFieldValue.text,
            selection = globalBodySelection,
        )
        applyProgrammaticListEdit(result)
    }

    fun handleOutdentToolbarTap() {
        if (uiState.checklistItems.isNotEmpty() && !isBodyFocused) return
        val result = EditorListHelper.outdentLines(
            text = bodyTextFieldValue.text,
            selection = globalBodySelection,
        ) ?: return
        applyProgrammaticListEdit(result)
    }

    // Compute live Find-in-Note matches
    val findMatches = remember(uiState.title, uiState.content, findQuery, isFindBarOpen) {
        if (isFindBarOpen && findQuery.isNotEmpty()) {
            NoteFindHelper.findMatches(uiState.title, uiState.content, findQuery)
        } else {
            emptyList()
        }
    }
    LaunchedEffect(findMatches.size, findQuery) {
        activeMatchIndex = if (findMatches.isEmpty()) 0 else activeMatchIndex.coerceIn(0, findMatches.lastIndex)
    }
    val activeMatch: FindMatch? = if (findMatches.isNotEmpty()) {
        findMatches[activeMatchIndex.coerceIn(0, findMatches.lastIndex)]
    } else {
        null
    }

    // Auto-save whenever the app pauses/backgrounds
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                onSaveImmediately()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Gently focus title on a brand-new empty note unless user already interacted with body/checklist
    LaunchedEffect(uiState.isLoaded, uiState.noteId) {
        if (uiState.isLoaded && uiState.isNewNote && uiState.isBlankNote) {
            delay(160L)
            if (
                uiState.checklistItems.isEmpty() &&
                bodyTextFieldValue.text.isEmpty() &&
                !isBodyFocused &&
                focusedChecklistItemId == null &&
                pendingChecklistFocusId == null
            ) {
                runCatching { titleFocusRequester.requestFocus() }
            }
        }
    }

    // Reliably focus body field and show IME after checklist exit, list toggle, or empty canvas tap
    LaunchedEffect(bodyFocusRequestNonce) {
        if (bodyFocusRequestNonce > 0) {
            withFrameNanos { }
            val focused = runCatching { bodyFocusRequester.requestFocus() }.isSuccess
            if (!focused) {
                delay(60L)
                runCatching { bodyFocusRequester.requestFocus() }
            }
            keyboardController?.show()
        }
    }

    // Focus Find bar input smoothly when opened
    LaunchedEffect(isFindBarOpen) {
        if (isFindBarOpen) {
            delay(120L)
            runCatching { findFocusRequester.requestFocus() }
        }
    }

    fun handleExitNote() {
        closeAllToolbarPopovers()
        dismissKeyboardNow()
        onBack()
    }

    // Layered BackHandler: sketch pad -> custom color modal -> insert/font/align popovers -> toolbar picker -> overflow -> find bar -> exit
    BackHandler {
        when {
            showSketchPad -> showSketchPad = false
            customColorModalTarget != null -> closeCustomColorModal()
            showInsertMenu -> showInsertMenu = false
            showFontSizeMenu -> showFontSizeMenu = false
            showAlignmentMenu -> showAlignmentMenu = false
            activeToolbarColorPicker != null -> activeToolbarColorPicker = null
            showOverflowMenu -> showOverflowMenu = false
            isFindBarOpen -> {
                isFindBarOpen = false
                findQuery = ""
                focusManager.clearFocus()
            }
            else -> handleExitNote()
        }
    }

    fun handleChecklistToolbarTap() {
        if (uiState.checklistItems.isNotEmpty()) {
            // True toggle OFF: remove checkboxes, hide + List item & Checked section,
            // convert non-empty items (with their rich-text spans) back into normal body text lines.
            focusedChecklistItemId = null
            lastFormattedChecklistItemId = null
            pendingChecklistFocusId = null
            val (_, convertedSpans) = ChecklistOperations.toPlainBodyWithSpans(uiState.checklistItems)
            val prevBody = bodyTextFieldValue.text
            val prevBodySpans = if (prevBody.isBlank()) emptyList() else localSpans
            val restoredBody = onDisableChecklistToBody()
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
            bodyTextFieldValue = TextFieldValue(restoredBody, endSel)
            localSpans = mergedSpans
            globalBodySelection = endSel
            requestBodyFocus()
        } else {
            // True toggle ON: convert current body lines + spans (or start an empty row if blank) and focus it.
            val focusItemId = onEnableChecklistFromBody()
            bodyTextFieldValue = TextFieldValue("", TextRange(0))
            localSpans = emptyList()
            globalBodySelection = TextRange(0)
            isBodyFocused = false
            lastFormattedChecklistItemId = focusItemId
            requestChecklistFocus(focusItemId)
        }
    }

    fun handleAddChecklistItemAfter(
        afterItemId: String?,
        initialText: String,
        initialSpans: List<RichTextSpan>,
    ) {
        val newId = onAddChecklistItem(initialText, afterItemId, initialSpans)
        checklistSelections = checklistSelections + (newId to TextRange(initialText.length))
        lastFormattedChecklistItemId = newId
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
        val newId = onSplitChecklistItem(
            itemId,
            beforeText,
            beforeSpans,
            afterText,
            afterSpans,
            insertAfterItemId,
        )
        checklistSelections = checklistSelections + (itemId to TextRange(beforeText.length)) + (newId to TextRange(0))
        lastFormattedChecklistItemId = newId
        requestChecklistFocus(newId, selectionOverride = TextRange(0))
    }

    fun handleChecklistItemContentChange(
        itemId: String,
        newText: String,
        newSpans: List<RichTextSpan>,
        newSelection: TextRange,
    ) {
        val oldLen = uiState.checklistItems.firstOrNull { it.id == itemId }?.text?.length ?: 0
        checklistSelections = checklistSelections + (itemId to newSelection)
        onChecklistItemContentChange(itemId, newText, newSpans, newSelection)
        if (newText.length < oldLen) {
            typingStyle = RichTextSpanEngine.resolveStyleAt(
                spans = newSpans,
                selectionStart = newSelection.start,
                selectionEnd = newSelection.end,
                textLength = newText.length,
            )
        }
    }

    fun handleChecklistSelectionChange(itemId: String, selection: TextRange) {
        checklistSelections = checklistSelections + (itemId to selection)
        val item = uiState.checklistItems.firstOrNull { it.id == itemId } ?: return
        typingStyle = RichTextSpanEngine.resolveStyleAt(
            spans = item.spans,
            selectionStart = selection.start,
            selectionEnd = selection.end,
            textLength = item.text.length,
        )
    }

    fun handleChecklistRowFocused(itemId: String, selection: TextRange) {
        focusedChecklistItemId = itemId
        lastFormattedChecklistItemId = itemId
        isBodyFocused = false
        checklistSelections = checklistSelections + (itemId to selection)
        val item = uiState.checklistItems.firstOrNull { it.id == itemId }
        if (item != null) {
            typingStyle = RichTextSpanEngine.resolveStyleAt(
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
                includeCompletedFallback = isCompletedExpanded,
            ) ?: run {
                val fallback = ChecklistOperations.completedItems(uiState.checklistItems)
                    .firstOrNull { it.id != itemId }?.id
                if (fallback != null) isCompletedExpanded = true
                fallback
            }
        } else {
            null
        }
        if (focusedChecklistItemId == itemId) {
            focusedChecklistItemId = null
        }
        if (lastFormattedChecklistItemId == itemId) {
            lastFormattedChecklistItemId = nextChecklistFocusId
        }
        checklistSelections = checklistSelections - itemId
        onRemoveChecklistItem(itemId)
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
        val merged = onMergeChecklistItemWithPrevious(itemId) ?: return
        val (targetId, cursorOffset) = merged
        if (focusedChecklistItemId == itemId) focusedChecklistItemId = null
        checklistSelections = (checklistSelections - itemId) + (targetId to TextRange(cursorOffset))
        lastFormattedChecklistItemId = targetId
        requestChecklistFocus(targetId, selectionOverride = TextRange(cursorOffset))
    }

    fun handleRemoveChecklistItem(itemId: String) {
        removeChecklistItemAndMoveFocus(itemId)
    }

    fun handleEmptyCanvasTap() {
        closeAllToolbarPopovers()
        if (uiState.checklistItems.isEmpty()) {
            val endCursor = bodyTextFieldValue.text.length
            if (!isBodyFocused) {
                val endSel = TextRange(endCursor)
                bodyTextFieldValue = bodyTextFieldValue.copy(selection = endSel)
                globalBodySelection = endSel
            }
            requestBodyFocus()
        } else {
            val active = ChecklistOperations.activeItems(uiState.checklistItems)
            val lastEmptyActive = active.lastOrNull { it.text.isEmpty() }
            if (lastEmptyActive != null) {
                requestChecklistFocus(lastEmptyActive.id)
            } else {
                val newId = onAddChecklistItem("", active.lastOrNull()?.id, emptyList())
                lastFormattedChecklistItemId = newId
                requestChecklistFocus(newId)
            }
        }
    }

    fun handleTitleNext() {
        if (uiState.checklistItems.isEmpty() || bodyTextFieldValue.text.isNotEmpty()) {
            requestBodyFocus()
        } else {
            val active = ChecklistOperations.activeItems(uiState.checklistItems)
            val firstActive = active.firstOrNull()
            if (firstActive != null) {
                requestChecklistFocus(firstActive.id)
            } else {
                val newId = onAddChecklistItem("", null, emptyList())
                lastFormattedChecklistItemId = newId
                requestChecklistFocus(newId)
            }
        }
    }

    fun handleToggleChecklistItem(itemId: String) {
        val target = uiState.checklistItems.firstOrNull { it.id == itemId }
        if (target != null && focusedChecklistItemId == itemId) {
            focusedChecklistItemId = null
        }
        onToggleChecklistItem(itemId)
    }

    val editedLabel = NoteFormatters.formatRelativeTime(uiState.updatedAt)

    val cardCornerRadius = EDITOR_CARD_CORNER_RADIUS_DP.dp
    val cardShape = RoundedCornerShape(cardCornerRadius)
    val cardShadow = if (isDark) Color.Black.copy(alpha = 0.52f) else Color(0xFF23201D).copy(alpha = 0.14f)
    val cardElevation = if (isDark) 18.dp else 12.dp
    val cardBorderWidth = 0.75.dp
    val cardBorderColor = colorScheme.outlineVariant.copy(alpha = if (isDark) 0.42f else 0.55f)

    // Highlight palette calibrated for crisp legibility in both light and dark modes
    val matchHighlightBg = if (isDark) Color(0x66D4A04A) else Color(0x59CFA04E)
    val activeMatchBg = if (isDark) Color(0xFFE0A442) else Color(0xFFB57C2B)
    val activeMatchText = if (isDark) Color(0xFF1A140D) else Color(0xFFFAF9F4)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.surface)
            .onGloballyPositioned { rootLeftPx = it.positionInRoot().x },
    ) {
        // Layer 1: Subtle softly blurred ambient backdrop behind the rounded note card frame
        AmbientEditorBackdrop(
            isDark = isDark,
            ambientTint = animatedAmbientTint,
            primaryAccent = colorScheme.primary,
            surfaceBase = colorScheme.surface,
            ambientBitmap = displayedAmbientBitmap,
            imageAlpha = backgroundImageAlpha,
            modifier = Modifier.fillMaxSize(),
        )

        // Live per-frame IME insets so the floating bottom toolbar moves 1:1 along with the
        // keyboard both going UP and going DOWN. The toolbar uses placement-only `.offset {}`
        // (zero per-frame re-measure/recomposition) so it never lags behind or jumps ahead.
        val navBarInsets = WindowInsets.navigationBars
        val liveImeAboveNavInsets = WindowInsets.ime.exclude(navBarInsets)
        val liveBottomImeInsets = navBarInsets.union(WindowInsets.ime)

        // Layer 2: Main vertical column — Top Bar + Inline Find Bar + Rounded Note Card
        // Keeping the paper card free of per-frame imePadding() avoids re-measuring BasicTextField
        // every frame during keyboard open/close; bottom scroll padding keeps text reachable above IME.
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            // Editor Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                EditorCircleAction(
                    onClick = ::handleExitNote,
                    contentDescription = "Back to notes",
                    containerColor = colorScheme.surfaceContainer.copy(alpha = if (isDark) 0.84f else 0.90f),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = null,
                        tint = colorScheme.onSurface,
                        modifier = Modifier.size(20.dp),
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    EditorCircleAction(
                        onClick = onTogglePin,
                        contentDescription = if (uiState.isPinned) "Unpin note" else "Pin note",
                        containerColor = if (uiState.isPinned) {
                            colorScheme.primary
                        } else {
                            colorScheme.surfaceContainer.copy(alpha = if (isDark) 0.84f else 0.90f)
                        },
                    ) {
                        Icon(
                            imageVector = if (uiState.isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                            contentDescription = null,
                            tint = if (uiState.isPinned) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp),
                        )
                    }

                    EditorCircleAction(
                        onClick = {
                            val nextExpanded = !showOverflowMenu
                            if (nextExpanded) {
                                // Clear focus immediately so Android's floating cursor teardrop PopupWindow
                                // never renders on top of the overflow menu.
                                focusManager.clearFocus(force = true)
                                keyboardController?.hide()
                            }
                            showInsertMenu = false
                            showFontSizeMenu = false
                            showAlignmentMenu = false
                            activeToolbarColorPicker = null
                            showOverflowMenu = nextExpanded
                        },
                        contentDescription = "More note options",
                        containerColor = if (showOverflowMenu) {
                            colorScheme.secondaryContainer
                        } else {
                            colorScheme.surfaceContainer.copy(alpha = if (isDark) 0.84f else 0.90f)
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = null,
                            tint = if (showOverflowMenu) colorScheme.onSecondaryContainer else colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            // Inline Find-in-Note Search Bar (smoothly expands directly below the editor top bar)
            AnimatedVisibility(
                visible = isFindBarOpen,
                enter = expandVertically(ZenoMotion.glideTween(ZenoMotion.DURATION_ACCORDION)) +
                    fadeIn(ZenoMotion.glideTween(260)),
                exit = shrinkVertically(ZenoMotion.glideExitTween(240)) +
                    fadeOut(ZenoMotion.glideExitTween(180)),
            ) {
                InlineFindBar(
                    query = findQuery,
                    matchCount = findMatches.size,
                    activeIndex = activeMatchIndex,
                    focusRequester = findFocusRequester,
                    isDark = isDark,
                    onQueryChange = { next ->
                        findQuery = next
                        activeMatchIndex = 0
                    },
                    onPreviousMatch = {
                        if (findMatches.isNotEmpty()) {
                            activeMatchIndex = if (activeMatchIndex <= 0) findMatches.lastIndex else activeMatchIndex - 1
                        }
                    },
                    onNextMatch = {
                        if (findMatches.isNotEmpty()) {
                            activeMatchIndex = (activeMatchIndex + 1) % findMatches.size
                        }
                    },
                    onClose = {
                        isFindBarOpen = false
                        findQuery = ""
                        focusManager.clearFocus()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 10.dp),
                )
            }

            // Rounded Note Card Frame sitting over the softly blurred ambient backdrop.
            // Layout height stays fixed (zero per-frame BasicTextField/Image/HorizontalPager
            // re-measure or re-pagination), while the GPU RenderNode outline, clip, shadow, and
            // hairline border lift 1:1 with live WindowInsets.ime so the paper card smoothly
            // shrinks/expands cleanly 10.dp above the floating bottom toolbar.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(start = 12.dp, end = 12.dp, bottom = 74.dp)
                    .graphicsLayer {
                        val liftPx = liveImeAboveNavInsets.getBottom(this).toFloat()
                        val cornerPx = cardCornerRadius.toPx()
                        shadowElevation = cardElevation.toPx()
                        shape = if (liftPx <= 0.5f) {
                            cardShape
                        } else {
                            BottomLiftedRoundedRectShape(
                                cornerRadiusPx = cornerPx,
                                bottomInsetPx = liftPx,
                            )
                        }
                        clip = true
                        ambientShadowColor = cardShadow
                        spotShadowColor = cardShadow
                    }
                    .background(animatedCardColor)
                    .drawWithContent {
                        drawContent()
                        val liftPx = liveImeAboveNavInsets.getBottom(this).toFloat()
                        val cornerPx = cardCornerRadius.toPx()
                        val strokePx = cardBorderWidth.toPx()
                        val halfStroke = strokePx / 2f
                        val visibleBottom = resolveEditorCardVisibleBottomPx(
                            cardHeightPx = size.height,
                            imeLiftPx = liftPx,
                            cornerRadiusPx = cornerPx,
                        )
                        val rectWidth = (size.width - strokePx).coerceAtLeast(0f)
                        val rectHeight = (visibleBottom - strokePx).coerceAtLeast(0f)
                        if (rectWidth > 0f && rectHeight > 0f) {
                            val borderRadius = (cornerPx - halfStroke)
                                .coerceAtMost(minOf(rectWidth, rectHeight) / 2f)
                                .coerceAtLeast(0f)
                            drawRoundRect(
                                color = cardBorderColor,
                                topLeft = Offset(halfStroke, halfStroke),
                                size = Size(rectWidth, rectHeight),
                                cornerRadius = CornerRadius(borderRadius, borderRadius),
                                style = Stroke(width = strokePx),
                            )
                        }
                    },
            ) {
                CompositionLocalProvider(LocalContentColor provides colorScheme.onSurface) {
                    Box(modifier = Modifier.fillMaxSize()) {
                    // Custom Note Background Image + Balanced Readability Overlay
                    if (displayedCardBitmap != null && backgroundImageAlpha > 0.005f) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .alpha(backgroundImageAlpha),
                        ) {
                            Image(
                                bitmap = displayedCardBitmap!!,
                                contentDescription = "Note background image",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                            val overlayBrush = remember(isDark) {
                                if (isDark) {
                                    Brush.verticalGradient(
                                        colorStops = arrayOf(
                                            0.0f to Color(0xFF161514).copy(alpha = 0.66f),
                                            0.45f to Color(0xFF161514).copy(alpha = 0.58f),
                                            1.0f to Color(0xFF161514).copy(alpha = 0.72f),
                                        ),
                                    )
                                } else {
                                    Brush.verticalGradient(
                                        colorStops = arrayOf(
                                            0.0f to Color(0xFFF6F4EE).copy(alpha = 0.74f),
                                            0.45f to Color(0xFFF6F4EE).copy(alpha = 0.68f),
                                            1.0f to Color(0xFFF6F4EE).copy(alpha = 0.78f),
                                        ),
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(overlayBrush),
                            )
                        }
                    }

                    val hideCursorHandles = showOverflowMenu || customColorModalTarget != null || showSketchPad

                    // Page View Content: Smooth transition between Vertical and Horizontal modes
                    AnimatedContent(
                        targetState = pageViewMode,
                        transitionSpec = {
                            fadeIn(ZenoMotion.glideTween(340)) togetherWith fadeOut(ZenoMotion.glideExitTween(220))
                        },
                        label = "editorPageViewMode",
                        modifier = Modifier.fillMaxSize(),
                    ) { currentMode ->
                        when (currentMode) {
                            EditorPageViewMode.VERTICAL -> {
                                VerticalNotePageContent(
                                    uiState = uiState,
                                    bodyTextFieldValue = bodyTextFieldValue,
                                    bodySpans = localSpans,
                                    bodyImeResyncNonce = bodyImeResyncNonce,
                                    typingStyle = typingStyle,
                                    isBodyFocused = isBodyFocused,
                                    hideCursorHandles = hideCursorHandles,
                                    editedLabel = editedLabel,
                                    findQuery = if (isFindBarOpen) findQuery else "",
                                    activeMatch = activeMatch,
                                    matchHighlightBg = matchHighlightBg,
                                    activeMatchBg = activeMatchBg,
                                    activeMatchText = activeMatchText,
                                    hasCustomBackground = hasActiveBackground,
                                    isDark = isDark,
                                    fontSizeSp = fontSizeSp,
                                    textAlign = textAlign,
                                    titleFocusRequester = titleFocusRequester,
                                    bodyFocusRequester = bodyFocusRequester,
                                    focusedChecklistItemId = focusedChecklistItemId,
                                    pendingChecklistFocusId = pendingChecklistFocusId,
                                    pendingChecklistSelectionOverride = pendingChecklistSelectionOverride,
                                    checklistFocusRequestNonce = checklistFocusRequestNonce,
                                    isCompletedExpanded = isCompletedExpanded,
                                    onTitleChange = onTitleChange,
                                    onTitleNext = ::handleTitleNext,
                                    onOverflowIntoBody = { overflow ->
                                        val nextBody = if (bodyTextFieldValue.text.isEmpty()) overflow else "$overflow\n${bodyTextFieldValue.text}"
                                        applyProgrammaticBodyEdit(nextBody, overflow.length)
                                    },
                                    onBodyValueChange = ::handleVerticalBodyValueChange,
                                    onBodyFocusChanged = { focused ->
                                        isBodyFocused = focused
                                        if (focused) {
                                            focusedChecklistItemId = null
                                            lastFormattedChecklistItemId = null
                                        }
                                    },
                                    onEmptyCanvasTap = ::handleEmptyCanvasTap,
                                    onToggleCompletedExpanded = { isCompletedExpanded = !isCompletedExpanded },
                                    onToggleChecklistItem = ::handleToggleChecklistItem,
                                    onChecklistItemContentChange = ::handleChecklistItemContentChange,
                                    onChecklistSelectionChange = ::handleChecklistSelectionChange,
                                    onAddChecklistItemAfter = ::handleAddChecklistItemAfter,
                                    onSplitChecklistItem = ::handleSplitChecklistItem,
                                    onRemoveChecklistItem = ::handleRemoveChecklistItem,
                                    onBackspaceEmptyChecklistItem = ::handleBackspaceEmptyChecklistItem,
                                    onBackspaceAtStartNonEmptyChecklistItem = ::handleBackspaceAtStartNonEmptyChecklistItem,
                                    onChecklistRowFocused = ::handleChecklistRowFocused,
                                    onChecklistRowBlurred = { id ->
                                        if (focusedChecklistItemId == id) focusedChecklistItemId = null
                                    },
                                    onPendingChecklistFocusConsumed = { id ->
                                        if (pendingChecklistFocusId == id) pendingChecklistFocusId = null
                                    },
                                    onPendingChecklistSelectionConsumed = { id ->
                                        if (pendingChecklistSelectionOverride?.first == id) {
                                            pendingChecklistSelectionOverride = null
                                        }
                                    },
                                    onRemoveAttachment = ::handleRemoveAttachment,
                                )
                            }
                            EditorPageViewMode.HORIZONTAL -> {
                                HorizontalNotePagerContent(
                                    uiState = uiState,
                                    showPageIndicator = shouldShowEditorPageIndicator(pageViewMode),
                                    bodyText = bodyTextFieldValue.text,
                                    bodySpans = localSpans,
                                    bodyImeResyncNonce = bodyImeResyncNonce,
                                    typingStyle = typingStyle,
                                    globalBodySelection = globalBodySelection,
                                    horizontalEditNonce = horizontalEditNonce,
                                    isBodyFocused = isBodyFocused,
                                    hideCursorHandles = hideCursorHandles,
                                    editedLabel = editedLabel,
                                    findQuery = if (isFindBarOpen) findQuery else "",
                                    activeMatch = activeMatch,
                                    matchHighlightBg = matchHighlightBg,
                                    activeMatchBg = activeMatchBg,
                                    activeMatchText = activeMatchText,
                                    hasCustomBackground = hasActiveBackground,
                                    isDark = isDark,
                                    fontSizeSp = fontSizeSp,
                                    textAlign = textAlign,
                                    titleFocusRequester = titleFocusRequester,
                                    bodyFocusRequester = bodyFocusRequester,
                                    focusedChecklistItemId = focusedChecklistItemId,
                                    pendingChecklistFocusId = pendingChecklistFocusId,
                                    pendingChecklistSelectionOverride = pendingChecklistSelectionOverride,
                                    checklistFocusRequestNonce = checklistFocusRequestNonce,
                                    isCompletedExpanded = isCompletedExpanded,
                                    onTitleChange = onTitleChange,
                                    onTitleNext = ::handleTitleNext,
                                    onOverflowIntoBody = { overflow ->
                                        val nextBody = if (bodyTextFieldValue.text.isEmpty()) overflow else "$overflow\n${bodyTextFieldValue.text}"
                                        applyProgrammaticBodyEdit(nextBody, overflow.length)
                                    },
                                    onPageBodyValueChange = ::handleHorizontalPageEdit,
                                    onPageBackspaceAtStart = ::handleHorizontalPageBackspaceAtStart,
                                    onBodyFocusChanged = { focused ->
                                        isBodyFocused = focused
                                        if (focused) {
                                            focusedChecklistItemId = null
                                            lastFormattedChecklistItemId = null
                                        }
                                    },
                                    onEmptyCanvasTap = ::handleEmptyCanvasTap,
                                    onClosePopovers = { closeAllToolbarPopovers() },
                                    onToggleCompletedExpanded = { isCompletedExpanded = !isCompletedExpanded },
                                    onToggleChecklistItem = ::handleToggleChecklistItem,
                                    onChecklistItemContentChange = ::handleChecklistItemContentChange,
                                    onChecklistSelectionChange = ::handleChecklistSelectionChange,
                                    onAddChecklistItemAfter = ::handleAddChecklistItemAfter,
                                    onSplitChecklistItem = ::handleSplitChecklistItem,
                                    onRemoveChecklistItem = ::handleRemoveChecklistItem,
                                    onBackspaceEmptyChecklistItem = ::handleBackspaceEmptyChecklistItem,
                                    onBackspaceAtStartNonEmptyChecklistItem = ::handleBackspaceAtStartNonEmptyChecklistItem,
                                    onChecklistRowFocused = ::handleChecklistRowFocused,
                                    onChecklistRowBlurred = { id ->
                                        if (focusedChecklistItemId == id) focusedChecklistItemId = null
                                    },
                                    onPendingChecklistFocusConsumed = { id ->
                                        if (pendingChecklistFocusId == id) pendingChecklistFocusId = null
                                    },
                                    onPendingChecklistSelectionConsumed = { id ->
                                        if (pendingChecklistSelectionOverride?.first == id) {
                                            pendingChecklistSelectionOverride = null
                                        }
                                    },
                                    onRemoveAttachment = ::handleRemoveAttachment,
                                )
                            }
                        }
                    }
                    }
                }
            }
        }

        // Layer 2b: Floating Pill Bottom Editor Toolbar (locked 1:1 to raw WindowInsets.ime)
        EditorBottomToolbar(
            isDark = isDark,
            isInsertMenuOpen = showInsertMenu,
            isChecklistActive = uiState.checklistItems.isNotEmpty(),
            isTextColorMenuOpen = activeToolbarColorPicker == ToolbarColorTarget.TEXT,
            isHighlightColorMenuOpen = activeToolbarColorPicker == ToolbarColorTarget.HIGHLIGHT,
            isFontSizeMenuOpen = showFontSizeMenu,
            isAlignmentMenuOpen = showAlignmentMenu,
            canUndo = uiState.canUndo,
            canRedo = uiState.canRedo,
            formatState = formatState,
            onToggleInsertMenu = {
                val next = !showInsertMenu
                closeAllToolbarPopovers(keepInsert = true)
                showInsertMenu = next
            },
            onUndo = {
                closeAllToolbarPopovers()
                onUndo()
            },
            onRedo = {
                closeAllToolbarPopovers()
                onRedo()
            },
            onInsertChecklist = {
                closeAllToolbarPopovers()
                handleChecklistToolbarTap()
            },
            onOpenTextColorPicker = {
                closeAllToolbarPopovers(keepColorPicker = true)
                activeToolbarColorPicker = if (activeToolbarColorPicker == ToolbarColorTarget.TEXT) {
                    null
                } else {
                    ToolbarColorTarget.TEXT
                }
            },
            onOpenHighlightColorPicker = {
                closeAllToolbarPopovers(keepColorPicker = true)
                activeToolbarColorPicker = if (activeToolbarColorPicker == ToolbarColorTarget.HIGHLIGHT) {
                    null
                } else {
                    ToolbarColorTarget.HIGHLIGHT
                }
            },
            onToggleFontSizeMenu = {
                val next = !showFontSizeMenu
                closeAllToolbarPopovers(keepFontSize = true)
                showFontSizeMenu = next
            },
            onFontSizeAnchorCenterX = { centerX ->
                fontSizeAnchorCenterXPx = centerX - rootLeftPx
            },
            onToggleBold = {
                closeAllToolbarPopovers()
                applyCharacterStyle(
                    selectionAction = RichTextSpanEngine::toggleBold,
                    collapsedTransform = { it.copy(bold = !it.bold) },
                )
            },
            onToggleItalic = {
                closeAllToolbarPopovers()
                applyCharacterStyle(
                    selectionAction = RichTextSpanEngine::toggleItalic,
                    collapsedTransform = { it.copy(italic = !it.italic) },
                )
            },
            onToggleUnderline = {
                closeAllToolbarPopovers()
                applyCharacterStyle(
                    selectionAction = RichTextSpanEngine::toggleUnderline,
                    collapsedTransform = { it.copy(underline = !it.underline) },
                )
            },
            onInsertNumberedList = {
                closeAllToolbarPopovers()
                handleNumberedListToolbarTap()
            },
            onInsertBulletList = {
                closeAllToolbarPopovers()
                handleBulletListToolbarTap()
            },
            onToggleAlignmentMenu = {
                val next = !showAlignmentMenu
                closeAllToolbarPopovers(keepAlignment = true)
                showAlignmentMenu = next
            },
            onAlignmentAnchorCenterX = { centerX ->
                alignmentAnchorCenterXPx = centerX - rootLeftPx
            },
            onIndent = {
                closeAllToolbarPopovers()
                handleIndentToolbarTap()
            },
            onOutdent = {
                closeAllToolbarPopovers()
                handleOutdentToolbarTap()
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .offset { IntOffset(0, -liveImeAboveNavInsets.getBottom(this)) }
                .padding(start = 12.dp, end = 12.dp, bottom = 10.dp)
                .zIndex(20f),
        )

        // Layer 3: Animated top-right `⋮` Popover Menu
        EditorOverflowMenuOverlay(
            expanded = showOverflowMenu,
            hasBackground = !uiState.backgroundUri.isNullOrBlank(),
            noteColorKey = uiState.colorKey,
            pageViewMode = pageViewMode,
            onDismiss = { showOverflowMenu = false },
            onFindInNote = {
                isFindBarOpen = true
            },
            onShare = {
                val checklistShare = ChecklistOperations.formatForShare(uiState.checklistItems)
                val combinedShareBody = listOf(uiState.content.trim(), checklistShare)
                    .filter { it.isNotEmpty() }
                    .joinToString("\n\n")
                val shareIntent = NoteBackgroundManager.buildShareIntent(
                    context = context,
                    title = uiState.title,
                    content = combinedShareBody,
                    backgroundPath = uiState.backgroundUri,
                )
                if (shareIntent != null) {
                    runCatching { context.startActivity(shareIntent) }
                        .onFailure { showEditorToast("Unable to open share sheet") }
                } else {
                    showEditorToast("Nothing to share yet")
                }
            },
            onChangeBackground = {
                launchBackgroundPhotoPicker()
            },
            onRemoveBackground = {
                val previous = uiState.backgroundUri
                onBackgroundChange(null)
                if (!previous.isNullOrBlank()) {
                    scope.launch {
                        NoteBackgroundManager.deleteBackgroundFileIfUnused(context, previous)
                    }
                }
                showEditorToast("Background removed")
            },
            onSelectNoteColor = ::handleSelectNoteColor,
            onOpenCustomNoteColorPicker = {
                openCustomColorModal(ToolbarColorTarget.NOTE_BACKGROUND)
            },
            onSelectPageView = onPageViewSelect,
            onDelete = {
                dismissKeyboardNow()
                onDeleteNote()
            },
            modifier = Modifier.zIndex(30f),
        )

        // Layer 4b: Animated `+` Insert Popover Menu above the bottom toolbar
        InsertAttachmentPopoverOverlay(
            expanded = showInsertMenu,
            isDark = isDark,
            onDismiss = { showInsertMenu = false },
            onAddImage = {
                launchInlinePhotoPicker()
            },
            onOpenDrawing = {
                focusManager.clearFocus()
                showSketchPad = true
            },
            onAddAudioFile = {
                requestAudioAction()
            },
            onOpenCamera = {
                requestCameraAction()
            },
            modifier = Modifier
                .windowInsetsPadding(if (showInsertMenu) liveBottomImeInsets else navBarInsets)
                .zIndex(32f),
        )

        // Layer 4b2: Vertically scrollable Font Size popover anchored directly above the font-size button
        FontSizePickerPopoverOverlay(
            expanded = showFontSizeMenu,
            isDark = isDark,
            selectedFontSizeSp = formatState.fontSizeSp,
            anchorCenterXPx = fontSizeAnchorCenterXPx,
            onSelectFontSize = { chosenSize ->
                fontSizeSp = chosenSize
                val normalized = if (chosenSize == 16) null else chosenSize
                applyCharacterStyle(
                    selectionAction = { spans, s, e, len ->
                        RichTextSpanEngine.setFontSize(spans, s, e, len, normalized)
                    },
                    collapsedTransform = { it.copy(fontSizeSp = normalized) },
                )
            },
            onDismiss = { showFontSizeMenu = false },
            modifier = Modifier
                .windowInsetsPadding(if (showFontSizeMenu) liveBottomImeInsets else navBarInsets)
                .zIndex(33f),
        )

        // Layer 4b3: Floating horizontal Alignment pill popover anchored directly above the alignment button
        AlignmentPickerPopoverOverlay(
            expanded = showAlignmentMenu,
            isDark = isDark,
            selectedAlignment = textAlign,
            anchorCenterXPx = alignmentAnchorCenterXPx,
            onSelectAlignment = { chosenAlign ->
                textAlign = chosenAlign
            },
            onDismiss = { showAlignmentMenu = false },
            modifier = Modifier
                .windowInsetsPadding(if (showAlignmentMenu) liveBottomImeInsets else navBarInsets)
                .zIndex(33f),
        )

        // Layer 4c: Compact Samsung Notes–style `Font color` / `Font background` quick popovers
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(if (activeToolbarColorPicker != null) liveBottomImeInsets else navBarInsets)
                .zIndex(34f),
        ) {
            if (activeToolbarColorPicker != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 68.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { activeToolbarColorPicker = null },
                        ),
                )
            }

            AnimatedVisibility(
                visible = activeToolbarColorPicker != null,
                enter = slideInVertically(ZenoMotion.glideTween(ZenoMotion.DURATION_ENTER)) { it / 5 } + fadeIn(ZenoMotion.glideTween(280)),
                exit = slideOutVertically(ZenoMotion.glideExitTween(ZenoMotion.DURATION_EXIT)) { it / 5 } + fadeOut(ZenoMotion.glideExitTween(200)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 14.dp, end = 14.dp, bottom = 74.dp),
            ) {
                val target = activeToolbarColorPicker
                when (target) {
                    ToolbarColorTarget.TEXT -> {
                        CompactFontColorPopover(
                            selectedColor = formatState.textColor,
                            isDark = isDark,
                            onSelectColor = { chosen ->
                                val argb = chosen.toArgb().toLong() and 0xFFFFFFFFL
                                applyCharacterStyle(
                                    selectionAction = { spans, s, e, len ->
                                        RichTextSpanEngine.setTextColor(spans, s, e, len, argb)
                                    },
                                    collapsedTransform = { it.copy(textColorArgb = argb) },
                                )
                            },
                            onResetColor = {
                                applyCharacterStyle(
                                    selectionAction = { spans, s, e, len ->
                                        RichTextSpanEngine.setTextColor(spans, s, e, len, null)
                                    },
                                    collapsedTransform = { it.copy(textColorArgb = null) },
                                )
                            },
                            onOpenCustomPicker = {
                                openCustomColorModal(ToolbarColorTarget.TEXT)
                            },
                            onDismiss = { activeToolbarColorPicker = null },
                        )
                    }
                    ToolbarColorTarget.HIGHLIGHT -> {
                        CompactFontBackgroundPopover(
                            selectedColor = formatState.highlightColor,
                            isDark = isDark,
                            onSelectColor = { chosen ->
                                val argb = chosen.toArgb().toLong() and 0xFFFFFFFFL
                                applyCharacterStyle(
                                    selectionAction = { spans, s, e, len ->
                                        RichTextSpanEngine.setHighlightColor(spans, s, e, len, argb)
                                    },
                                    collapsedTransform = { it.copy(highlightColorArgb = argb) },
                                )
                            },
                            onResetColor = {
                                applyCharacterStyle(
                                    selectionAction = { spans, s, e, len ->
                                        RichTextSpanEngine.setHighlightColor(spans, s, e, len, null)
                                    },
                                    collapsedTransform = { it.copy(highlightColorArgb = null) },
                                )
                            },
                            onOpenCustomPicker = {
                                openCustomColorModal(ToolbarColorTarget.HIGHLIGHT)
                            },
                            onDismiss = { activeToolbarColorPicker = null },
                        )
                    }
                    ToolbarColorTarget.NOTE_BACKGROUND -> Unit
                    null -> Unit
                }
            }
        }

        // Layer 4d: Bottom-anchored Samsung Notes–style Swatches / Spectrum custom color picker modal
        AnimatedVisibility(
            visible = customColorModalTarget != null,
            enter = fadeIn(ZenoMotion.glideTween(240)),
            exit = fadeOut(ZenoMotion.glideExitTween(180)),
            modifier = Modifier
                .fillMaxSize()
                .zIndex(45f),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = if (isDark) 0.56f else 0.34f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { closeCustomColorModal() },
                    )
                    .statusBarsPadding()
                    .windowInsetsPadding(liveBottomImeInsets)
                    .padding(start = 14.dp, end = 14.dp, top = 16.dp, bottom = 14.dp),
                contentAlignment = Alignment.BottomCenter,
            ) {
                val modalTarget = customColorModalTarget
                if (modalTarget != null) {
                    val modalInitialColor = when (modalTarget) {
                        ToolbarColorTarget.TEXT -> formatState.textColor ?: colorScheme.onSurface
                        ToolbarColorTarget.HIGHLIGHT -> formatState.highlightColor ?: Color(0xFFFFEE32)
                        ToolbarColorTarget.NOTE_BACKGROUND -> parseCustomNoteColorArgb(uiState.colorKey)
                            ?.let { Color(it.toInt()) }
                            ?: resolvedSurfaceColors.ambientTint
                    }
                    SamsungStyleColorPickerModal(
                        initialColor = modalInitialColor,
                        recentColors = recentCustomColors,
                        isDark = isDark,
                        onDismiss = { closeCustomColorModal() },
                        onConfirm = { chosen ->
                            val argb = chosen.toArgb().toLong() and 0xFFFFFFFFL
                            val targetChecklistId = savedChecklistItemIdBeforeColorModal
                            val targetSelection = if (targetChecklistId != null) {
                                savedChecklistSelectionBeforeColorModal ?: activeChecklistSelection
                            } else {
                                savedSelectionBeforeColorModal ?: globalBodySelection
                            }
                            when (modalTarget) {
                                ToolbarColorTarget.TEXT -> applyCharacterStyle(
                                    selectionAction = { spans, s, e, len ->
                                        RichTextSpanEngine.setTextColor(spans, s, e, len, argb)
                                    },
                                    collapsedTransform = { it.copy(textColorArgb = argb) },
                                    selectionOverride = targetSelection,
                                    checklistItemIdOverride = targetChecklistId,
                                )
                                ToolbarColorTarget.HIGHLIGHT -> applyCharacterStyle(
                                    selectionAction = { spans, s, e, len ->
                                        RichTextSpanEngine.setHighlightColor(spans, s, e, len, argb)
                                    },
                                    collapsedTransform = { it.copy(highlightColorArgb = argb) },
                                    selectionOverride = targetSelection,
                                    checklistItemIdOverride = targetChecklistId,
                                )
                                ToolbarColorTarget.NOTE_BACKGROUND -> {
                                    handleSelectNoteColor(encodeCustomNoteColorKey(argb))
                                }
                            }
                            onAddRecentCustomColor(argb)
                            closeCustomColorModal()
                        },
                        modifier = Modifier
                            .animateEnterExit(
                                enter = slideInVertically(ZenoMotion.glideTween(280)) { it / 6 } +
                                    scaleIn(
                                        animationSpec = ZenoMotion.glideTween(260),
                                        initialScale = 0.96f,
                                    ),
                                exit = slideOutVertically(ZenoMotion.glideExitTween(200)) { it / 6 } +
                                    scaleOut(
                                        animationSpec = ZenoMotion.glideExitTween(180),
                                        targetScale = 0.96f,
                                    ),
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {},
                            ),
                    )
                }
            }
        }

        // Layer 5: Full-Screen Native Sketch Pad Overlay
        AnimatedVisibility(
            visible = showSketchPad,
            enter = slideInVertically(
                animationSpec = ZenoMotion.glideTween(ZenoMotion.DURATION_SCREEN_ENTER),
                initialOffsetY = { (it * 0.06f).toInt() },
            ) + fadeIn(ZenoMotion.glideTween(320)),
            exit = slideOutVertically(
                animationSpec = ZenoMotion.glideExitTween(ZenoMotion.DURATION_SCREEN_EXIT),
                targetOffsetY = { (it * 0.06f).toInt() },
            ) + fadeOut(ZenoMotion.glideExitTween(220)),
            modifier = Modifier
                .fillMaxSize()
                .zIndex(50f),
        ) {
            SketchPadScreen(
                recentCustomColors = recentCustomColors,
                onAddRecentCustomColor = onAddRecentCustomColor,
                onClose = { showSketchPad = false },
                onDone = { bitmap ->
                    showSketchPad = false
                    scope.launch {
                        val saved = NoteAttachmentManager.saveSketchBitmap(
                            context = context,
                            noteId = uiState.noteId.ifBlank { "draft" },
                            bitmap = bitmap,
                        )
                        bitmap.recycle()
                        saved.onSuccess { attachment ->
                            onAddAttachment(attachment)
                            showEditorToast("Sketch added")
                        }.onFailure {
                            showEditorToast("Could not save sketch")
                        }
                    }
                },
            )
        }
    }
}

@Composable
private fun AmbientEditorBackdrop(
    isDark: Boolean,
    ambientTint: Color,
    primaryAccent: Color,
    surfaceBase: Color,
    ambientBitmap: ImageBitmap?,
    imageAlpha: Float,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        // Subtle ambient tone bloom around the rounded note card frame (even without a custom photo)
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (isDark) {
                val topGlowAlpha = 0.24f
                val bottomGlowAlpha = 0.18f

                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            ambientTint.copy(alpha = topGlowAlpha),
                            primaryAccent.copy(alpha = topGlowAlpha * 0.45f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.22f, size.height * 0.14f),
                        radius = size.maxDimension * 0.65f,
                    ),
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primaryAccent.copy(alpha = bottomGlowAlpha),
                            ambientTint.copy(alpha = bottomGlowAlpha * 0.5f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.84f, size.height * 0.88f),
                        radius = size.maxDimension * 0.68f,
                    ),
                )
            } else {
                // In light mode, DEFAULT's ambientTint (#FAF9F4) is near-white and blends invisibly
                // into the paper canvas, so anchor the bloom with a warm sunlit accent halo that
                // gives the floating note card the same atmospheric depth as dark mode.
                val lightBloomTone = if (ambientTint.luminance() > 0.86f) {
                    primaryAccent
                } else {
                    ambientTint
                }

                // Soft atmospheric edge vignette so the bright paper card lifts cleanly off the canvas
                drawRect(
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.00f to primaryAccent.copy(alpha = 0.16f),
                            0.45f to Color.Transparent,
                            1.00f to primaryAccent.copy(alpha = 0.18f),
                        ),
                    ),
                )
                // Top-left warm ambient glow
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            lightBloomTone.copy(alpha = 0.42f),
                            primaryAccent.copy(alpha = 0.22f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.18f, size.height * 0.10f),
                        radius = size.maxDimension * 0.68f,
                    ),
                )
                // Bottom-right warm ambient glow
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primaryAccent.copy(alpha = 0.38f),
                            lightBloomTone.copy(alpha = 0.20f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.86f, size.height * 0.90f),
                        radius = size.maxDimension * 0.72f,
                    ),
                )
            }
        }

        // Softly blurred custom background image ambient aura behind the rounded card frame
        if (ambientBitmap != null && imageAlpha > 0.005f) {
            val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Modifier.blur(26.dp)
            } else {
                Modifier
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(imageAlpha),
            ) {
                Image(
                    bitmap = ambientBitmap,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(blurModifier)
                        .alpha(if (isDark) 0.56f else 0.46f),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to surfaceBase.copy(alpha = if (isDark) 0.46f else 0.48f),
                                    0.5f to surfaceBase.copy(alpha = if (isDark) 0.26f else 0.30f),
                                    1.0f to surfaceBase.copy(alpha = if (isDark) 0.48f else 0.52f),
                                ),
                            ),
                        ),
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VerticalNotePageContent(
    uiState: EditorUiState,
    bodyTextFieldValue: TextFieldValue,
    bodySpans: List<RichTextSpan>,
    bodyImeResyncNonce: Int,
    typingStyle: RichTextStyle,
    isBodyFocused: Boolean,
    hideCursorHandles: Boolean,
    editedLabel: String,
    findQuery: String,
    activeMatch: FindMatch?,
    matchHighlightBg: Color,
    activeMatchBg: Color,
    activeMatchText: Color,
    hasCustomBackground: Boolean,
    isDark: Boolean,
    fontSizeSp: Int,
    textAlign: TextAlign,
    titleFocusRequester: FocusRequester,
    bodyFocusRequester: FocusRequester,
    focusedChecklistItemId: String?,
    pendingChecklistFocusId: String?,
    pendingChecklistSelectionOverride: Pair<String, TextRange>?,
    checklistFocusRequestNonce: Int,
    isCompletedExpanded: Boolean,
    onTitleChange: (String) -> Unit,
    onTitleNext: () -> Unit,
    onOverflowIntoBody: (String) -> Unit,
    onBodyValueChange: (TextFieldValue) -> Unit,
    onBodyFocusChanged: (Boolean) -> Unit,
    onEmptyCanvasTap: () -> Unit,
    onToggleCompletedExpanded: () -> Unit,
    onToggleChecklistItem: (String) -> Unit,
    onChecklistItemContentChange: (String, String, List<RichTextSpan>, TextRange) -> Unit,
    onChecklistSelectionChange: (String, TextRange) -> Unit,
    onAddChecklistItemAfter: (afterItemId: String?, initialText: String, initialSpans: List<RichTextSpan>) -> Unit,
    onSplitChecklistItem: (
        itemId: String,
        beforeText: String,
        beforeSpans: List<RichTextSpan>,
        afterText: String,
        afterSpans: List<RichTextSpan>,
        insertAfterItemId: String?,
    ) -> Unit,
    onRemoveChecklistItem: (String) -> Unit,
    onBackspaceEmptyChecklistItem: (String) -> Unit,
    onBackspaceAtStartNonEmptyChecklistItem: (String) -> Unit,
    onChecklistRowFocused: (String, TextRange) -> Unit,
    onChecklistRowBlurred: (String) -> Unit,
    onPendingChecklistFocusConsumed: (String) -> Unit,
    onPendingChecklistSelectionConsumed: (String) -> Unit,
    onRemoveAttachment: (NoteAttachment) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val scrollState = rememberScrollState()

    // Pure live WindowInsets.ime (no imeAnimationTarget) so the bottom clearance Spacer grows
    // 1:1 with the rising keyboard and caret auto-scroll pushes long text up smoothly along with
    // the toolbar instead of teleporting/jerking before the keyboard arrives.
    val imeAboveNavInsets = WindowInsets.ime.exclude(WindowInsets.navigationBars)

    var viewportHeightPx by remember { mutableIntStateOf(0) }
    var viewportTopInRootPx by remember { mutableFloatStateOf(0f) }
    var titleTopPx by remember { mutableFloatStateOf(0f) }
    var bodyTopPx by remember { mutableFloatStateOf(0f) }
    var titleLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
    var bodyLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
    var focusedChecklistBoundsInRoot by remember { mutableStateOf<Pair<Float, Float>?>(null) }

    val latestIsBodyFocused by rememberUpdatedState(isBodyFocused)
    val latestBodyValue by rememberUpdatedState(bodyTextFieldValue)
    val latestFocusedChecklistId by rememberUpdatedState(focusedChecklistItemId)

    val contentTopPaddingPx = with(density) { 20.dp.toPx() }
    val topSafeMarginPx = with(density) { 24.dp.toPx() }
    val comfortableBottomMarginPx = with(density) { 28.dp.toPx() }

    // Auto-scroll to keep the active body caret comfortably above the floating toolbar & keyboard
    // without reading WindowInsets.ime during Composition (zero per-frame editor recomposition).
    LaunchedEffect(scrollState, imeAboveNavInsets, density) {
        var wasFocused = latestIsBodyFocused
        var lastAutoScrollImeLiftPx = imeAboveNavInsets.getBottom(density)
        var lastAutoScrollMaxScroll = scrollState.maxValue
        var lastAutoScrollTextLength = latestBodyValue.text.length
        var lastAutoScrollSelection = latestBodyValue.selection
        snapshotFlow {
            VerticalCaretScrollState(
                isFocused = latestIsBodyFocused,
                selection = latestBodyValue.selection,
                textLength = latestBodyValue.text.length,
                layout = bodyLayoutResult,
                imeLiftPx = imeAboveNavInsets.getBottom(density),
                viewportHeightPx = viewportHeightPx,
                maxScroll = scrollState.maxValue,
            )
        }.distinctUntilChanged().collect { state ->
            val justGainedFocus = state.isFocused && !wasFocused
            wasFocused = state.isFocused
            val textOrSelectionChanged =
                state.textLength != lastAutoScrollTextLength || state.selection != lastAutoScrollSelection
            val imeTrackingStep = state.imeLiftPx != lastAutoScrollImeLiftPx ||
                (!textOrSelectionChanged && state.maxScroll != lastAutoScrollMaxScroll)
            if (!state.isFocused || state.viewportHeightPx <= 0 || (justGainedFocus && state.imeLiftPx == 0)) {
                lastAutoScrollImeLiftPx = state.imeLiftPx
                lastAutoScrollMaxScroll = state.maxScroll
                lastAutoScrollTextLength = state.textLength
                lastAutoScrollSelection = state.selection
                return@collect
            }
            val layout = state.layout ?: return@collect
            if (layout.layoutInput.text.length != state.textLength) {
                return@collect
            }
            lastAutoScrollImeLiftPx = state.imeLiftPx
            lastAutoScrollMaxScroll = state.maxScroll
            lastAutoScrollTextLength = state.textLength
            lastAutoScrollSelection = state.selection
            val cursorOffset = state.selection.end.coerceIn(0, layout.layoutInput.text.length)
            val cursorRect = runCatching { layout.getCursorRect(cursorOffset) }.getOrNull() ?: return@collect

            val occludedBottomPx = state.imeLiftPx.toFloat().coerceAtLeast(0f)
            val cursorTopInContent = contentTopPaddingPx + bodyTopPx + cursorRect.top
            val cursorBottomInContent = contentTopPaddingPx + bodyTopPx + cursorRect.bottom
            val visibleBottomInViewport = (state.viewportHeightPx - occludedBottomPx - comfortableBottomMarginPx)
                .coerceAtLeast(topSafeMarginPx + cursorRect.height)

            val cursorTopInViewport = cursorTopInContent - scrollState.value
            val cursorBottomInViewport = cursorBottomInContent - scrollState.value

            val targetScroll = when {
                cursorBottomInViewport > visibleBottomInViewport -> {
                    (cursorBottomInContent - visibleBottomInViewport)
                        .roundToInt()
                        .coerceIn(0, state.maxScroll)
                }
                cursorTopInViewport < topSafeMarginPx -> {
                    (cursorTopInContent - topSafeMarginPx)
                        .roundToInt()
                        .coerceIn(0, state.maxScroll)
                }
                else -> null
            }

            if (targetScroll != null && targetScroll != scrollState.value) {
                if (imeTrackingStep) {
                    scrollState.scrollTo(targetScroll)
                } else {
                    scrollState.animateScrollTo(
                        value = targetScroll,
                        animationSpec = tween(durationMillis = 110, easing = FastOutSlowInEasing),
                    )
                }
            }
        }
    }

    // Keep the focused checklist row comfortably above the floating toolbar & keyboard
    LaunchedEffect(scrollState, imeAboveNavInsets, density) {
        snapshotFlow {
            ChecklistScrollState(
                focusedItemId = latestFocusedChecklistId,
                boundsInRoot = focusedChecklistBoundsInRoot,
                imeLiftPx = imeAboveNavInsets.getBottom(density),
                viewportHeightPx = viewportHeightPx,
                maxScroll = scrollState.maxValue,
            )
        }.distinctUntilChanged().collect { state ->
            if (state.focusedItemId == null || state.viewportHeightPx <= 0) return@collect
            val (rowTopInRoot, rowBottomInRoot) = state.boundsInRoot ?: return@collect
            val occludedBottomPx = state.imeLiftPx.toFloat().coerceAtLeast(0f)
            val visibleTopInRoot = viewportTopInRootPx + topSafeMarginPx
            val visibleBottomInRoot = (viewportTopInRootPx + state.viewportHeightPx - occludedBottomPx - comfortableBottomMarginPx)
                .coerceAtLeast(visibleTopInRoot + (rowBottomInRoot - rowTopInRoot))

            val delta = when {
                rowBottomInRoot > visibleBottomInRoot -> rowBottomInRoot - visibleBottomInRoot
                rowTopInRoot < visibleTopInRoot -> rowTopInRoot - visibleTopInRoot
                else -> 0f
            }
            if (delta != 0f) {
                val targetScroll = (scrollState.value + delta).roundToInt().coerceIn(0, state.maxScroll)
                if (targetScroll != scrollState.value) {
                    scrollState.animateScrollTo(
                        value = targetScroll,
                        animationSpec = tween(durationMillis = 110, easing = FastOutSlowInEasing),
                    )
                }
            }
        }
    }

    // Scroll smoothly to bring the active Find-in-Note match into view
    LaunchedEffect(activeMatch, titleLayoutResult, bodyLayoutResult) {
        val match = activeMatch ?: return@LaunchedEffect
        val (layout, baseTop) = when (match.section) {
            FindSection.TITLE -> titleLayoutResult to titleTopPx
            FindSection.BODY -> bodyLayoutResult to bodyTopPx
        }
        if (layout != null) {
            val safeOffset = match.start.coerceIn(0, layout.layoutInput.text.length)
            val box = runCatching { layout.getBoundingBox(safeOffset) }.getOrNull()
            if (box != null) {
                val marginPx = with(density) { 80.dp.toPx() }
                val targetY = (contentTopPaddingPx + baseTop + box.top - marginPx).roundToInt().coerceAtLeast(0)
                scrollState.animateScrollTo(targetY.coerceAtMost(scrollState.maxValue))
            }
        }
    }

    val topFadeStrength by animateFloatAsState(
        targetValue = if (scrollState.value > 4) 1f else 0f,
        animationSpec = tween(durationMillis = 160),
        label = "verticalTopFade",
    )
    val bottomFadeStrength by animateFloatAsState(
        targetValue = if (scrollState.canScrollForward) 1f else 0f,
        animationSpec = tween(durationMillis = 160),
        label = "verticalBottomFade",
    )
    val topFadePx = with(density) { 28.dp.toPx() }
    val bottomFadePx = with(density) { 36.dp.toPx() }

    val titleTransformation = remember(findQuery, activeMatch, matchHighlightBg, activeMatchBg, activeMatchText) {
        NoteFindHelper.highlightTransformation(
            query = findQuery,
            section = FindSection.TITLE,
            activeMatch = activeMatch,
            highlightBackground = matchHighlightBg,
            activeBackground = activeMatchBg,
            activeTextColor = activeMatchText,
        )
    }
    val bodyTransformation = remember(
        bodySpans,
        isDark,
        findQuery,
        activeMatch,
        matchHighlightBg,
        activeMatchBg,
        activeMatchText,
    ) {
        RichTextSpanEngine.buildVisualTransformation(
            spans = bodySpans,
            isDark = isDark,
            findQuery = findQuery,
            activeMatch = activeMatch,
            highlightBackground = matchHighlightBg,
            activeBackground = activeMatchBg,
            activeTextColor = activeMatchText,
        )
    }

    val metaColor = if (hasCustomBackground) colorScheme.onSurfaceVariant else colorScheme.outline

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                viewportHeightPx = coords.size.height
                viewportTopInRootPx = coords.positionInRoot().y
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onEmptyCanvasTap,
            )
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            .drawWithContent {
                drawContent()
                if (topFadeStrength > 0.01f) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 1f - topFadeStrength),
                                Color.Black,
                            ),
                            startY = 0f,
                            endY = topFadePx,
                        ),
                        size = Size(size.width, topFadePx),
                        blendMode = BlendMode.DstIn,
                    )
                }
                if (bottomFadeStrength > 0.01f) {
                    val visibleBottom = resolveEditorCardVisibleBottomPx(
                        cardHeightPx = size.height,
                        imeLiftPx = imeAboveNavInsets.getBottom(this).toFloat(),
                        cornerRadiusPx = EDITOR_CARD_CORNER_RADIUS_DP.dp.toPx(),
                    )
                    val effectiveFadePx = bottomFadePx.coerceAtMost(visibleBottom)
                    if (effectiveFadePx > 0.5f) {
                        val startY = (visibleBottom - effectiveFadePx).coerceAtLeast(0f)
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black,
                                    Color.Black.copy(alpha = 1f - bottomFadeStrength),
                                ),
                                startY = startY,
                                endY = visibleBottom,
                            ),
                            topLeft = Offset(0f, startY),
                            size = Size(size.width, effectiveFadePx),
                            blendMode = BlendMode.DstIn,
                        )
                    }
                }
            },
    ) {
        CompositionLocalProvider(LocalBringIntoViewSpec provides EditorNoOpBringIntoViewSpec) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 22.dp, vertical = 20.dp),
        ) {
            // Metadata row (auto-save runs silently without status text)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = editedLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = metaColor,
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Title input
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { titleTopPx = it.positionInParent().y },
            ) {
                if (uiState.title.isEmpty()) {
                    Text(
                        text = "Title",
                        style = MaterialTheme.typography.headlineLarge,
                        color = metaColor.copy(alpha = 0.65f),
                    )
                }
                CompactCursorHandleScope(hideHandles = true) {
                    BasicTextField(
                        value = uiState.title,
                        onValueChange = { incoming ->
                            if (incoming.contains('\n')) {
                                val parts = incoming.split('\n', limit = 2)
                                onTitleChange(parts[0])
                                val overflow = parts.getOrNull(1).orEmpty()
                                if (overflow.isNotEmpty()) {
                                    onOverflowIntoBody(overflow)
                                    runCatching { bodyFocusRequester.requestFocus() }
                                } else {
                                    onTitleNext()
                                }
                            } else {
                                onTitleChange(incoming)
                            }
                        },
                        textStyle = MaterialTheme.typography.headlineLarge.copy(color = colorScheme.onSurface),
                        cursorBrush = SolidColor(colorScheme.primary),
                        visualTransformation = titleTransformation,
                        onTextLayout = { titleLayoutResult = it },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Next,
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { onTitleNext() },
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(titleFocusRequester)
                            .semantics { contentDescription = "Note title" },
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Body input (character-range formatting comes exclusively from RichTextSpanEngine)
            val bodyTextStyle = MaterialTheme.typography.bodyLarge.copy(
                color = colorScheme.onSurface,
                fontSize = fontSizeSp.sp,
                lineHeight = (fontSizeSp * 1.5f).sp,
                textAlign = textAlign,
            )
            val hasChecklist = uiState.checklistItems.isNotEmpty()
            val showBodyField = !hasChecklist || bodyTextFieldValue.text.isNotEmpty()
            if (showBodyField) {
                val bodyMinHeight = when {
                    hasChecklist -> 40.dp
                    uiState.attachments.isNotEmpty() -> 140.dp
                    else -> 320.dp
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = bodyMinHeight)
                        .onGloballyPositioned { bodyTopPx = it.positionInParent().y },
                ) {
                    if (bodyTextFieldValue.text.isEmpty()) {
                        Text(
                            text = "Start writing...",
                            style = bodyTextStyle.copy(color = metaColor.copy(alpha = 0.65f)),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    CompactCursorHandleScope(
                        hideHandles = hideCursorHandles || bodyTextFieldValue.selection.collapsed,
                    ) {
                        val resyncNonce = bodyImeResyncNonce
                        BasicTextField(
                            value = bodyTextFieldValue,
                            onValueChange = { incoming ->
                                // Capturing resyncNonce forces CoreTextField's SideEffect to reset
                                // EditProcessor when a stale IME echo was rejected.
                                @Suppress("UNUSED_EXPRESSION")
                                resyncNonce
                                onBodyValueChange(incoming)
                            },
                            textStyle = bodyTextStyle,
                            cursorBrush = SolidColor(colorScheme.primary),
                            visualTransformation = bodyTransformation,
                            onTextLayout = { bodyLayoutResult = it },
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = bodyMinHeight / EDITOR_HANDLE_SCALE)
                                .focusRequester(bodyFocusRequester)
                                .onFocusChanged { onBodyFocusChanged(it.isFocused) }
                                .semantics { contentDescription = "Note body" },
                        )
                    }
                }
            }

            if (hasChecklist) {
                if (showBodyField) {
                    Spacer(modifier = Modifier.height(12.dp))
                }
                NoteChecklistSection(
                    noteId = uiState.noteId,
                    items = uiState.checklistItems,
                    isDark = isDark,
                    fontSizeSp = fontSizeSp,
                    typingStyle = typingStyle,
                    hideCursorHandles = hideCursorHandles,
                    focusedItemId = focusedChecklistItemId,
                    pendingFocusItemId = pendingChecklistFocusId,
                    pendingSelectionOverride = pendingChecklistSelectionOverride,
                    focusRequestNonce = checklistFocusRequestNonce,
                    externalChecklistVersion = uiState.externalChecklistVersion,
                    isCompletedExpanded = isCompletedExpanded,
                    onToggleCompletedExpanded = onToggleCompletedExpanded,
                    onToggleItem = onToggleChecklistItem,
                    onItemContentChange = onChecklistItemContentChange,
                    onSelectionChange = onChecklistSelectionChange,
                    onAddItemAfter = onAddChecklistItemAfter,
                    onSplitItem = onSplitChecklistItem,
                    onRemoveItem = onRemoveChecklistItem,
                    onBackspaceEmptyItem = onBackspaceEmptyChecklistItem,
                    onBackspaceAtStartNonEmpty = onBackspaceAtStartNonEmptyChecklistItem,
                    onRowFocused = onChecklistRowFocused,
                    onRowBlurred = { id ->
                        if (focusedChecklistItemId == id) focusedChecklistBoundsInRoot = null
                        onChecklistRowBlurred(id)
                    },
                    onPendingFocusConsumed = onPendingChecklistFocusConsumed,
                    onPendingSelectionConsumed = onPendingChecklistSelectionConsumed,
                    onFocusedRowBoundsInRoot = { topPx, bottomPx ->
                        focusedChecklistBoundsInRoot = topPx to bottomPx
                    },
                )
            }

            if (uiState.attachments.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                NoteAttachmentsSection(
                    attachments = uiState.attachments,
                    isDark = isDark,
                    onRemoveAttachment = onRemoveAttachment,
                )
            }

            // Recomposition-free bottom clearance above the lifted note card bottom edge.
            // The parent Column already applies 20.dp bottom padding, and the card's visible bottom
            // lifts 1:1 by `imeLift` (staying 10.dp above the floating toolbar), so `imeLift + 8.dp`
            // (+ 20.dp Column padding) keeps a consistent 28.dp breathing margin above the rounded
            // card bottom whether the keyboard is up or down.
            Spacer(
                modifier = Modifier.layout { measurable, constraints ->
                    val imeLift = imeAboveNavInsets.getBottom(this)
                    val clearancePx = imeLift + 8.dp.roundToPx()
                    val placeable = measurable.measure(
                        constraints.copy(minHeight = clearancePx, maxHeight = clearancePx),
                    )
                    layout(placeable.width, clearancePx) {
                        placeable.place(0, 0)
                    }
                },
            )
        }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HorizontalNotePagerContent(
    uiState: EditorUiState,
    showPageIndicator: Boolean,
    bodyText: String,
    bodySpans: List<RichTextSpan>,
    bodyImeResyncNonce: Int,
    typingStyle: RichTextStyle,
    globalBodySelection: TextRange,
    horizontalEditNonce: Int,
    isBodyFocused: Boolean,
    hideCursorHandles: Boolean,
    editedLabel: String,
    findQuery: String,
    activeMatch: FindMatch?,
    matchHighlightBg: Color,
    activeMatchBg: Color,
    activeMatchText: Color,
    hasCustomBackground: Boolean,
    isDark: Boolean,
    fontSizeSp: Int,
    textAlign: TextAlign,
    titleFocusRequester: FocusRequester,
    bodyFocusRequester: FocusRequester,
    focusedChecklistItemId: String?,
    pendingChecklistFocusId: String?,
    pendingChecklistSelectionOverride: Pair<String, TextRange>?,
    checklistFocusRequestNonce: Int,
    isCompletedExpanded: Boolean,
    onTitleChange: (String) -> Unit,
    onTitleNext: () -> Unit,
    onOverflowIntoBody: (String) -> Unit,
    onPageBodyValueChange: (NotePage, TextFieldValue, TextFieldValue) -> HorizontalPageEditOutcome,
    onPageBackspaceAtStart: (NotePage) -> Unit,
    onBodyFocusChanged: (Boolean) -> Unit,
    onEmptyCanvasTap: () -> Unit,
    onClosePopovers: () -> Unit,
    onToggleCompletedExpanded: () -> Unit,
    onToggleChecklistItem: (String) -> Unit,
    onChecklistItemContentChange: (String, String, List<RichTextSpan>, TextRange) -> Unit,
    onChecklistSelectionChange: (String, TextRange) -> Unit,
    onAddChecklistItemAfter: (afterItemId: String?, initialText: String, initialSpans: List<RichTextSpan>) -> Unit,
    onSplitChecklistItem: (
        itemId: String,
        beforeText: String,
        beforeSpans: List<RichTextSpan>,
        afterText: String,
        afterSpans: List<RichTextSpan>,
        insertAfterItemId: String?,
    ) -> Unit,
    onRemoveChecklistItem: (String) -> Unit,
    onBackspaceEmptyChecklistItem: (String) -> Unit,
    onBackspaceAtStartNonEmptyChecklistItem: (String) -> Unit,
    onChecklistRowFocused: (String, TextRange) -> Unit,
    onChecklistRowBlurred: (String) -> Unit,
    onPendingChecklistFocusConsumed: (String) -> Unit,
    onPendingChecklistSelectionConsumed: (String) -> Unit,
    onRemoveAttachment: (NoteAttachment) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val metaColor = if (hasCustomBackground) colorScheme.onSurfaceVariant else colorScheme.outline
    val imeAboveNavInsets = WindowInsets.ime.exclude(WindowInsets.navigationBars)
    val latestIsBodyFocused by rememberUpdatedState(isBodyFocused)
    val pageContentTopPaddingPx = with(density) { 4.dp.toPx() }
    val pageTopSafeMarginPx = with(density) { 12.dp.toPx() }
    val pageComfortableBottomMarginPx = with(density) { 20.dp.toPx() }

    val pageBodyStyle = MaterialTheme.typography.bodyLarge.copy(
        color = colorScheme.onSurface,
        fontSize = fontSizeSp.sp,
        lineHeight = (fontSizeSp * 1.5f).sp,
        textAlign = textAlign,
    )
    val titleStyle = MaterialTheme.typography.headlineLarge.copy(color = colorScheme.onSurface)
    val metaStyle = MaterialTheme.typography.labelSmall

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val contentWidthPx = with(density) {
            (maxWidth - 44.dp).coerceAtLeast(180.dp).roundToPx()
        }
        val cardHeightPx = with(density) { maxHeight.toPx() }
        val headerMetaHeightPx = remember(metaStyle, density) {
            textMeasurer.measure(text = "Page 1/1", style = metaStyle).size.height.toFloat() +
                with(density) { 30.dp.toPx() } // 20.dp top + 10.dp bottom header padding
        }
        val titleHeightPx = remember(uiState.title, contentWidthPx, titleStyle) {
            textMeasurer.measure(
                text = uiState.title.ifEmpty { "Title" },
                style = titleStyle,
                constraints = Constraints(maxWidth = contentWidthPx),
            ).size.height.toFloat()
        }
        val titleSpacerPx = with(density) { 14.dp.toPx() }
        val bottomMarginPx = with(density) { 20.dp.toPx() }
        val subsequentPageBodyMaxHeightPx = (
            cardHeightPx - headerMetaHeightPx - pageContentTopPaddingPx - bottomMarginPx
        ).coerceAtLeast(with(density) { 140.dp.toPx() })
        val firstPageBodyMaxHeightPx = (
            subsequentPageBodyMaxHeightPx - titleHeightPx - titleSpacerPx
        ).coerceAtLeast(with(density) { 120.dp.toPx() })

        val styledBodyForMeasure = remember(bodyText, bodySpans, isDark) {
            RichTextSpanEngine.toAnnotatedString(bodyText, bodySpans, isDark)
        }
        val measuredBodyLines = remember(styledBodyForMeasure, pageBodyStyle, contentWidthPx) {
            if (styledBodyForMeasure.isEmpty()) {
                emptyList()
            } else {
                val layout = textMeasurer.measure(
                    text = styledBodyForMeasure,
                    style = pageBodyStyle,
                    constraints = Constraints(maxWidth = contentWidthPx),
                )
                List(layout.lineCount) { line ->
                    MeasuredVisualLine(
                        start = layout.getLineStart(line),
                        end = layout.getLineEnd(line, visibleEnd = false),
                        topPx = layout.getLineTop(line),
                        bottomPx = layout.getLineBottom(line),
                    )
                }
            }
        }
        val pages = remember(bodyText, measuredBodyLines, firstPageBodyMaxHeightPx, subsequentPageBodyMaxHeightPx) {
            NotePaginator.paginateByLineMetrics(
                content = bodyText,
                lines = measuredBodyLines,
                firstPageMaxHeightPx = firstPageBodyMaxHeightPx,
                subsequentPageMaxHeightPx = subsequentPageBodyMaxHeightPx,
            )
        }

        val pagerState = rememberPagerState(
            initialPage = 0,
            pageCount = { pages.size },
        )
        val pageFocusRequesters = remember(uiState.noteId) { mutableMapOf<Int, FocusRequester>() }
        fun focusRequesterForPage(index: Int): FocusRequester =
            if (index == 0) bodyFocusRequester else pageFocusRequesters.getOrPut(index) { FocusRequester() }

        val latestPages by rememberUpdatedState(pages)
        val latestGlobalSelection by rememberUpdatedState(globalBodySelection)
        val latestExternalSelection by rememberUpdatedState(uiState.externalSelection)

        // Clamp page index gracefully if note becomes shorter
        LaunchedEffect(pages.size) {
            if (pagerState.currentPage >= pages.size) {
                pagerState.scrollToPage((pages.size - 1).coerceAtLeast(0))
            }
        }

        // Smoothly follow active typing when text overflows to the next page or pulls back to the previous page
        LaunchedEffect(horizontalEditNonce) {
            if (horizontalEditNonce <= 0) return@LaunchedEffect
            val currentPages = latestPages
            val targetPage = NotePaginator.pageIndexForContentOffset(
                pages = currentPages,
                offset = latestGlobalSelection.end,
            ).coerceIn(0, (currentPages.size - 1).coerceAtLeast(0))
            if (targetPage != pagerState.currentPage) {
                pagerState.scrollToPage(targetPage)
                val targetRequester = focusRequesterForPage(targetPage)
                val focusedNow = runCatching { targetRequester.requestFocus() }.isSuccess
                if (!focusedNow) {
                    withFrameNanos { }
                    runCatching { targetRequester.requestFocus() }
                }
            }
        }

        // Navigate cleanly and transfer focus when Undo/Redo restores cursor on a different page
        LaunchedEffect(uiState.noteId, uiState.externalContentVersion) {
            if (uiState.externalContentVersion <= 0) return@LaunchedEffect
            val desired = latestExternalSelection ?: return@LaunchedEffect
            val currentPages = latestPages
            val targetPage = NotePaginator.pageIndexForContentOffset(
                pages = currentPages,
                offset = desired.end,
            ).coerceIn(0, (currentPages.size - 1).coerceAtLeast(0))
            if (targetPage != pagerState.currentPage) {
                val shouldTransferFocus = latestIsBodyFocused
                pagerState.scrollToPage(targetPage)
                if (shouldTransferFocus) {
                    val targetRequester = focusRequesterForPage(targetPage)
                    val focusedNow = runCatching { targetRequester.requestFocus() }.isSuccess
                    if (!focusedNow) {
                        withFrameNanos { }
                        runCatching { targetRequester.requestFocus() }
                    }
                }
            }
        }

        // Jump cleanly to the page containing the active Find-in-Note match
        LaunchedEffect(activeMatch, pages) {
            val match = activeMatch ?: return@LaunchedEffect
            val targetPage = when (match.section) {
                FindSection.TITLE -> 0
                FindSection.BODY -> NotePaginator.pageIndexForContentOffset(pages, match.start)
            }.coerceIn(0, (pages.size - 1).coerceAtLeast(0))
            if (targetPage != pagerState.currentPage) {
                pagerState.animateScrollToPage(targetPage)
            }
        }

        val titleTransformation = remember(findQuery, activeMatch, matchHighlightBg, activeMatchBg, activeMatchText) {
            NoteFindHelper.highlightTransformation(
                query = findQuery,
                section = FindSection.TITLE,
                activeMatch = activeMatch,
                highlightBackground = matchHighlightBg,
                activeBackground = activeMatchBg,
                activeTextColor = activeMatchText,
            )
        }

        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            modifier = Modifier.fillMaxSize(),
        ) { pageIndex ->
            val page: NotePage = pages.getOrElse(pageIndex) { pages.last() }
            val pageScroll = rememberScrollState()
            val pageFocusRequester = remember(uiState.noteId, pageIndex) {
                focusRequesterForPage(pageIndex)
            }
            var pageViewportHeightPx by remember { mutableIntStateOf(0) }
            var pageBodyTopPx by remember { mutableFloatStateOf(0f) }
            var pageBodyLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }

            // Track live page slice indices synchronously so rapid multi-keystroke bursts before
            // recomposition splice cleanly instead of duplicating trailing characters right of the cursor.
            val liveSlice = remember(uiState.noteId, pageIndex) {
                LivePageSliceState(
                    startIndex = page.startIndex,
                    endIndex = page.endIndex,
                    syncedFullText = bodyText,
                )
            }
            liveSlice.startIndex = page.startIndex
            liveSlice.endIndex = page.endIndex
            liveSlice.syncedFullText = bodyText

            var pageFieldValue by remember(uiState.noteId, pageIndex) {
                mutableStateOf(
                    TextFieldValue(
                        text = page.text,
                        selection = mapGlobalSelectionToPage(globalBodySelection, page),
                    ),
                )
            }
            var lastHandledExternalVersion by remember(uiState.noteId, pageIndex) {
                mutableIntStateOf(uiState.externalContentVersion)
            }
            if (lastHandledExternalVersion != uiState.externalContentVersion) {
                lastHandledExternalVersion = uiState.externalContentVersion
                val desired = uiState.externalSelection ?: globalBodySelection
                pageFieldValue = TextFieldValue(
                    text = page.text,
                    selection = mapGlobalSelectionToPage(desired, page),
                )
            } else if (pageFieldValue.text != page.text) {
                pageFieldValue = TextFieldValue(
                    text = page.text,
                    selection = mapGlobalSelectionToPage(globalBodySelection, page),
                )
            }

            // Keep active caret on the current horizontal page visible above toolbar & keyboard
            // without reading WindowInsets.ime during Composition.
            LaunchedEffect(pageScroll, imeAboveNavInsets, density, pageIndex) {
                var wasFocused = latestIsBodyFocused
                var lastPageAutoScrollImeLiftPx = imeAboveNavInsets.getBottom(density)
                var lastPageAutoScrollMaxScroll = pageScroll.maxValue
                var lastPageAutoScrollTextLength = pageFieldValue.text.length
                var lastPageAutoScrollSelection = pageFieldValue.selection
                snapshotFlow {
                    HorizontalCaretScrollState(
                        isFocused = latestIsBodyFocused,
                        currentPage = pagerState.currentPage,
                        selection = pageFieldValue.selection,
                        textLength = pageFieldValue.text.length,
                        layout = pageBodyLayoutResult,
                        imeLiftPx = imeAboveNavInsets.getBottom(density),
                        viewportHeightPx = pageViewportHeightPx,
                        maxScroll = pageScroll.maxValue,
                    )
                }.distinctUntilChanged().collect { state ->
                    val justGainedFocus = state.isFocused && !wasFocused
                    wasFocused = state.isFocused
                    val textOrSelectionChanged =
                        state.textLength != lastPageAutoScrollTextLength ||
                            state.selection != lastPageAutoScrollSelection
                    val imeTrackingStep = state.imeLiftPx != lastPageAutoScrollImeLiftPx ||
                        (!textOrSelectionChanged && state.maxScroll != lastPageAutoScrollMaxScroll)
                    if (
                        !state.isFocused ||
                        state.currentPage != pageIndex ||
                        state.viewportHeightPx <= 0 ||
                        (justGainedFocus && state.imeLiftPx == 0)
                    ) {
                        lastPageAutoScrollImeLiftPx = state.imeLiftPx
                        lastPageAutoScrollMaxScroll = state.maxScroll
                        lastPageAutoScrollTextLength = state.textLength
                        lastPageAutoScrollSelection = state.selection
                        return@collect
                    }
                    val layout = state.layout ?: return@collect
                    if (layout.layoutInput.text.length != state.textLength) {
                        return@collect
                    }
                    lastPageAutoScrollImeLiftPx = state.imeLiftPx
                    lastPageAutoScrollMaxScroll = state.maxScroll
                    lastPageAutoScrollTextLength = state.textLength
                    lastPageAutoScrollSelection = state.selection
                    val cursorOffset = state.selection.end.coerceIn(0, layout.layoutInput.text.length)
                    val cursorRect = runCatching { layout.getCursorRect(cursorOffset) }.getOrNull() ?: return@collect

                    val occludedBottomPx = state.imeLiftPx.toFloat().coerceAtLeast(0f)
                    val cursorTopInContent = pageContentTopPaddingPx + pageBodyTopPx + cursorRect.top
                    val cursorBottomInContent = pageContentTopPaddingPx + pageBodyTopPx + cursorRect.bottom
                    val visibleBottomInViewport = (state.viewportHeightPx - occludedBottomPx - pageComfortableBottomMarginPx)
                        .coerceAtLeast(pageTopSafeMarginPx + cursorRect.height)

                    val cursorTopInViewport = cursorTopInContent - pageScroll.value
                    val cursorBottomInViewport = cursorBottomInContent - pageScroll.value

                    val targetScroll = when {
                        cursorBottomInViewport > visibleBottomInViewport -> {
                            (cursorBottomInContent - visibleBottomInViewport)
                                .roundToInt()
                                .coerceIn(0, state.maxScroll)
                        }
                        cursorTopInViewport < pageTopSafeMarginPx -> {
                            (cursorTopInContent - pageTopSafeMarginPx)
                                .roundToInt()
                                .coerceIn(0, state.maxScroll)
                        }
                        else -> null
                    }

                    if (targetScroll != null && targetScroll != pageScroll.value) {
                        if (imeTrackingStep) {
                            pageScroll.scrollTo(targetScroll)
                        } else {
                            pageScroll.animateScrollTo(
                                value = targetScroll,
                                animationSpec = tween(durationMillis = 110, easing = FastOutSlowInEasing),
                            )
                        }
                    }
                }
            }

            val pageSpans = remember(bodySpans, page.startIndex, page.endIndex) {
                RichTextSpanEngine.sliceSpans(bodySpans, page.startIndex, page.endIndex)
            }
            val pageBodyTransformation = remember(
                pageSpans,
                isDark,
                findQuery,
                activeMatch,
                page.startIndex,
                matchHighlightBg,
                activeMatchBg,
                activeMatchText,
            ) {
                RichTextSpanEngine.buildVisualTransformation(
                    spans = pageSpans,
                    isDark = isDark,
                    findQuery = findQuery,
                    activeMatch = activeMatch,
                    highlightBackground = matchHighlightBg,
                    activeBackground = activeMatchBg,
                    activeTextColor = activeMatchText,
                    sectionRangeOffset = page.startIndex,
                )
            }

            Column(modifier = Modifier.fillMaxSize()) {
                // Pinned top header row so `Page X/Y` stays cleanly visible in the top-right corner
                // even when the on-screen keyboard is open or the page is scrolled.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 22.dp, end = 22.dp, top = 20.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (page.isFirstPage) editedLabel else uiState.title.ifBlank { "Untitled" },
                        style = metaStyle,
                        color = if (page.isFirstPage) metaColor else metaColor.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                    )
                    if (showPageIndicator) {
                        Text(
                            text = "Page ${pageIndex + 1}/${pages.size}",
                            style = metaStyle,
                            color = metaColor.copy(alpha = 0.85f),
                            maxLines = 1,
                            modifier = Modifier.semantics {
                                contentDescription = "Page ${pageIndex + 1} of ${pages.size}"
                            },
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .onGloballyPositioned { pageViewportHeightPx = it.size.height }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                if (page.isFirstPage) {
                                    onEmptyCanvasTap()
                                } else {
                                    onClosePopovers()
                                    val endSel = TextRange(pageFieldValue.text.length)
                                    if (!isBodyFocused || pageFieldValue.selection != endSel) {
                                        val nextValue = pageFieldValue.copy(selection = endSel)
                                        val livePage = page.copy(
                                            startIndex = liveSlice.startIndex,
                                            endIndex = liveSlice.endIndex,
                                            text = pageFieldValue.text,
                                        )
                                        val outcome = onPageBodyValueChange(livePage, pageFieldValue, nextValue)
                                        pageFieldValue = outcome.pageValue
                                    }
                                    runCatching { pageFocusRequester.requestFocus() }
                                }
                            },
                        ),
                ) {
                    CompositionLocalProvider(LocalBringIntoViewSpec provides EditorNoOpBringIntoViewSpec) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(pageScroll)
                            .padding(
                                start = 22.dp,
                                end = 22.dp,
                                top = 4.dp,
                            ),
                    ) {
                        if (page.isFirstPage) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                if (uiState.title.isEmpty()) {
                                    Text(
                                        text = "Title",
                                        style = titleStyle,
                                        color = metaColor.copy(alpha = 0.65f),
                                    )
                                }
                                CompactCursorHandleScope(hideHandles = true) {
                                    BasicTextField(
                                        value = uiState.title,
                                        onValueChange = { incoming ->
                                            if (incoming.contains('\n')) {
                                                val parts = incoming.split('\n', limit = 2)
                                                onTitleChange(parts[0])
                                                val overflow = parts.getOrNull(1).orEmpty()
                                                if (overflow.isNotEmpty()) {
                                                    onOverflowIntoBody(overflow)
                                                    runCatching { bodyFocusRequester.requestFocus() }
                                                } else {
                                                    onTitleNext()
                                                }
                                            } else {
                                                onTitleChange(incoming)
                                            }
                                        },
                                        textStyle = titleStyle,
                                        cursorBrush = SolidColor(colorScheme.primary),
                                        visualTransformation = titleTransformation,
                                        keyboardOptions = KeyboardOptions(
                                            capitalization = KeyboardCapitalization.Sentences,
                                            imeAction = ImeAction.Next,
                                        ),
                                        keyboardActions = KeyboardActions(
                                            onNext = { onTitleNext() },
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .focusRequester(titleFocusRequester)
                                            .semantics { contentDescription = "Note title" },
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                        }

                        val pageHasChecklist = page.isFirstPage && uiState.checklistItems.isNotEmpty()
                        val showPageBodyField = !pageHasChecklist || uiState.content.isNotEmpty()
                        if (showPageBodyField) {
                            val pageBodyMinHeight = when {
                                pageHasChecklist -> 40.dp
                                page.isFirstPage && uiState.attachments.isNotEmpty() -> 120.dp
                                else -> 220.dp
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = pageBodyMinHeight)
                                    .onGloballyPositioned { pageBodyTopPx = it.positionInParent().y },
                            ) {
                                if (page.isFirstPage && uiState.content.isEmpty()) {
                                    Text(
                                        text = "Start writing...",
                                        style = pageBodyStyle.copy(color = metaColor.copy(alpha = 0.65f)),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                                CompactCursorHandleScope(
                                    hideHandles = hideCursorHandles || pageFieldValue.selection.collapsed,
                                ) {
                                    val resyncNonce = bodyImeResyncNonce
                                    BasicTextField(
                                        value = pageFieldValue,
                                        onValueChange = { incomingSlice ->
                                            @Suppress("UNUSED_EXPRESSION")
                                            resyncNonce
                                            val previousSlice = pageFieldValue
                                            val livePage = page.copy(
                                                startIndex = liveSlice.startIndex,
                                                endIndex = liveSlice.endIndex,
                                                text = previousSlice.text,
                                            )
                                            val outcome = onPageBodyValueChange(livePage, previousSlice, incomingSlice)
                                            if (outcome.textChanged) {
                                                liveSlice.endIndex = liveSlice.startIndex + outcome.pageValue.text.length
                                                liveSlice.syncedFullText = outcome.fullText
                                            }
                                            pageFieldValue = outcome.pageValue
                                        },
                                        textStyle = pageBodyStyle,
                                        cursorBrush = SolidColor(colorScheme.primary),
                                        visualTransformation = pageBodyTransformation,
                                        onTextLayout = { pageBodyLayoutResult = it },
                                        keyboardOptions = KeyboardOptions(
                                            capitalization = KeyboardCapitalization.Sentences,
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = pageBodyMinHeight / EDITOR_HANDLE_SCALE)
                                            .focusRequester(pageFocusRequester)
                                            .onPreviewKeyEvent { keyEvent ->
                                                if (
                                                    !page.isFirstPage &&
                                                    keyEvent.type == KeyEventType.KeyDown &&
                                                    keyEvent.key == Key.Backspace &&
                                                    pageFieldValue.selection.collapsed &&
                                                    pageFieldValue.selection.start == 0 &&
                                                    liveSlice.startIndex > 0
                                                ) {
                                                    onPageBackspaceAtStart(
                                                        page.copy(
                                                            startIndex = liveSlice.startIndex,
                                                            endIndex = liveSlice.endIndex,
                                                        ),
                                                    )
                                                    true
                                                } else {
                                                    false
                                                }
                                            }
                                            .onFocusChanged { onBodyFocusChanged(it.isFocused) }
                                            .semantics { contentDescription = "Note body page ${pageIndex + 1}" },
                                    )
                                }
                            }
                        }

                        if (pageHasChecklist) {
                            if (showPageBodyField) {
                                Spacer(modifier = Modifier.height(12.dp))
                            }
                            NoteChecklistSection(
                                noteId = uiState.noteId,
                                items = uiState.checklistItems,
                                isDark = isDark,
                                fontSizeSp = fontSizeSp,
                                typingStyle = typingStyle,
                                hideCursorHandles = hideCursorHandles,
                                focusedItemId = focusedChecklistItemId,
                                pendingFocusItemId = pendingChecklistFocusId,
                                pendingSelectionOverride = pendingChecklistSelectionOverride,
                                focusRequestNonce = checklistFocusRequestNonce,
                                externalChecklistVersion = uiState.externalChecklistVersion,
                                isCompletedExpanded = isCompletedExpanded,
                                onToggleCompletedExpanded = onToggleCompletedExpanded,
                                onToggleItem = onToggleChecklistItem,
                                onItemContentChange = onChecklistItemContentChange,
                                onSelectionChange = onChecklistSelectionChange,
                                onAddItemAfter = onAddChecklistItemAfter,
                                onSplitItem = onSplitChecklistItem,
                                onRemoveItem = onRemoveChecklistItem,
                                onBackspaceEmptyItem = onBackspaceEmptyChecklistItem,
                                onBackspaceAtStartNonEmpty = onBackspaceAtStartNonEmptyChecklistItem,
                                onRowFocused = onChecklistRowFocused,
                                onRowBlurred = onChecklistRowBlurred,
                                onPendingFocusConsumed = onPendingChecklistFocusConsumed,
                                onPendingSelectionConsumed = onPendingChecklistSelectionConsumed,
                            )
                        }

                        if (page.isFirstPage && uiState.attachments.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(14.dp))
                            NoteAttachmentsSection(
                                attachments = uiState.attachments,
                                isDark = isDark,
                                onRemoveAttachment = onRemoveAttachment,
                            )
                        }

                        // Recomposition-free bottom clearance above the lifted note card bottom edge.
                        // The card's visible bottom lifts 1:1 by `imeLift` (staying 10.dp above the
                        // floating toolbar), so `imeLift + 20.dp` keeps the exact same 20.dp bottom
                        // margin above the rounded card edge when the keyboard is up as when it is down.
                        Spacer(
                            modifier = Modifier.layout { measurable, constraints ->
                                val imeLift = imeAboveNavInsets.getBottom(this)
                                val clearancePx = imeLift + 20.dp.roundToPx()
                                val placeable = measurable.measure(
                                    constraints.copy(minHeight = clearancePx, maxHeight = clearancePx),
                                )
                                layout(placeable.width, clearancePx) {
                                    placeable.place(0, 0)
                                }
                            },
                        )
                    }
                    }
                }
            }
        }
    }
}

@Composable
private fun InlineFindBar(
    query: String,
    matchCount: Int,
    activeIndex: Int,
    focusRequester: FocusRequester,
    isDark: Boolean,
    onQueryChange: (String) -> Unit,
    onPreviousMatch: () -> Unit,
    onNextMatch: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val imeInsets = WindowInsets.ime
    var isFindFocused by remember { mutableStateOf(false) }
    var findSawImeOpen by remember { mutableStateOf(false) }
    val isFindImeOpen by remember(imeInsets, density) {
        derivedStateOf { imeInsets.getBottom(density) > 0 }
    }
    LaunchedEffect(isFindFocused, isFindImeOpen) {
        if (!isFindFocused) {
            findSawImeOpen = false
        } else if (isFindImeOpen) {
            findSawImeOpen = true
        } else if (findSawImeOpen) {
            findSawImeOpen = false
            focusManager.clearFocus(force = true)
        }
    }
    val barBg = if (isDark) {
        colorScheme.surfaceContainerHigh.copy(alpha = 0.95f)
    } else {
        colorScheme.surfaceContainerLowest.copy(alpha = 0.97f)
    }
    val barShadow = if (isDark) Color.Black.copy(alpha = 0.42f) else Color(0xFF23201D).copy(alpha = 0.12f)
    val barShape = RoundedCornerShape(24.dp)

    Surface(
        modifier = modifier
            .height(48.dp)
            .shadow(
                elevation = 8.dp,
                shape = barShape,
                ambientColor = barShadow,
                spotColor = barShadow,
            ),
        shape = barShape,
        color = barBg,
        border = BorderStroke(0.75.dp, colorScheme.outlineVariant.copy(alpha = if (isDark) 0.45f else 0.55f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 14.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = "Find in note",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.outline,
                    )
                }
                CompactCursorHandleScope(hideHandles = true) {
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = colorScheme.onSurface),
                        cursorBrush = SolidColor(if (isFindImeOpen) colorScheme.primary else Color.Transparent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onNextMatch() }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                            .onFocusChanged { isFindFocused = it.isFocused }
                            .semantics { contentDescription = "Find in note input" },
                    )
                }
            }

            if (query.isNotEmpty()) {
                val counterText = if (matchCount > 0) "${activeIndex + 1}/$matchCount" else "0/0"
                Text(
                    text = counterText,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (matchCount > 0) colorScheme.onSurfaceVariant else colorScheme.error,
                    modifier = Modifier.padding(horizontal = 6.dp),
                )
            }

            val navEnabled = matchCount > 0
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable(enabled = navEnabled, onClick = onPreviousMatch)
                    .semantics { contentDescription = "Previous match" },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowUp,
                    contentDescription = null,
                    tint = colorScheme.onSurfaceVariant.copy(alpha = if (navEnabled) 1f else 0.30f),
                    modifier = Modifier.size(20.dp),
                )
            }

            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable(enabled = navEnabled, onClick = onNextMatch)
                    .semantics { contentDescription = "Next match" },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = colorScheme.onSurfaceVariant.copy(alpha = if (navEnabled) 1f else 0.30f),
                    modifier = Modifier.size(20.dp),
                )
            }

            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onClose)
                    .semantics { contentDescription = "Close find in note" },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = null,
                    tint = colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun EditorCircleAction(
    onClick: () -> Unit,
    contentDescription: String,
    containerColor: Color,
    content: @Composable () -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    val buttonShadow = if (isDark) Color.Black.copy(alpha = 0.45f) else Color(0xFF23201D).copy(alpha = 0.14f)
    Surface(
        onClick = onClick,
        modifier = Modifier
            .size(40.dp)
            .shadow(
                elevation = 5.dp,
                shape = CircleShape,
                ambientColor = buttonShadow,
                spotColor = buttonShadow,
            )
            .semantics { this.contentDescription = contentDescription },
        shape = CircleShape,
        color = containerColor,
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}
