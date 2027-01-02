package com.example.zenonotes.ui.editor

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.zenonotes.data.local.NoteAttachment
import com.example.zenonotes.data.local.RichTextSpan
import com.example.zenonotes.data.local.RichTextSpanEngine
import com.example.zenonotes.data.preferences.EditorPageViewMode
import com.example.zenonotes.ui.theme.LocalIsDarkTheme
import com.example.zenonotes.ui.theme.NotePaperTone
import com.example.zenonotes.ui.theme.ZenoMotion
import com.example.zenonotes.ui.theme.parseCustomNoteColorArgb
import com.example.zenonotes.ui.theme.resolveNoteSurfaceColors
import com.example.zenonotes.ui.util.FindMatch
import com.example.zenonotes.ui.util.FindSection
import com.example.zenonotes.ui.util.InlineDocumentBlock
import com.example.zenonotes.ui.util.InlineDocumentEngine
import com.example.zenonotes.ui.util.InlineTextSegment
import com.example.zenonotes.ui.util.LocalSmoothImeController
import com.example.zenonotes.ui.util.MeasuredVisualLine
import com.example.zenonotes.ui.util.NoteBackgroundManager
import com.example.zenonotes.ui.util.NoteFindHelper
import com.example.zenonotes.ui.util.NoteFormatters
import com.example.zenonotes.ui.util.NotePage
import com.example.zenonotes.ui.util.NotePaginator
import com.example.zenonotes.ui.viewmodel.EditorUiState
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.math.roundToInt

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

internal fun shouldShowChecklistReorderAction(checklistItemCount: Int): Boolean =
    checklistItemCount > 0

internal fun resolveChecklistReorderMode(
    isReorderMode: Boolean,
    checklistItemCount: Int,
): Boolean = isReorderMode && checklistItemCount > 0

/**
 * In both Light Mode and Dark Mode, keep the outer editor frame strictly on the neutral base
 * `colorScheme.surface` whenever the note uses its default background (no per-note custom color
 * or custom photo), regardless of the active Color theme / accent color. Per-note custom colors
 * and photos retain their existing ambient backdrop.
 */
internal fun shouldDrawEditorAmbientTint(
    colorKey: String?,
    backgroundUri: String?,
): Boolean {
    val hasPerNoteColor = parseCustomNoteColorArgb(colorKey) != null ||
        NotePaperTone.fromKey(colorKey) != NotePaperTone.DEFAULT
    val hasCustomPhoto = !backgroundUri.isNullOrBlank()
    return hasPerNoteColor || hasCustomPhoto
}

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
    val activeSegmentKey: String,
    val selection: TextRange,
    val textLength: Int,
    val segmentTopPx: Float,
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
    val activeSegmentKey: String,
    val selection: TextRange,
    val textLength: Int,
    val segmentTopPx: Float,
    val layout: TextLayoutResult?,
    val imeLiftPx: Int,
    val viewportHeightPx: Int,
    val maxScroll: Int,
)

private class LiveSegmentSliceState(
    var rawStart: Int,
    var rawEnd: Int,
    var displayText: String,
    var hasTrailingSeparator: Boolean,
)

@Composable
fun NoteEditorScreen(
    uiState: EditorUiState,
    pageViewMode: EditorPageViewMode,
    recentCustomColors: List<Long> = emptyList(),
    onAddRecentCustomColor: (Long) -> Unit = {},
    onTitleChange: (String) -> Unit,
    onContentChange: (String, List<RichTextSpan>?, TextRange, List<NoteAttachment>?) -> Unit,
    onApplyInlineAttachmentChange: (String, List<RichTextSpan>, List<NoteAttachment>, TextRange, String?) -> Unit,
    isAttachmentReferencedInHistory: (String) -> Boolean = { false },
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
    onBeginChecklistReorder: () -> Unit = {},
    onReorderActiveChecklistItem: (Int, Int) -> Unit = { _, _ -> },
    onReorderCompletedChecklistItem: (Int, Int) -> Unit = { _, _ -> },
    onFinishChecklistReorder: () -> Unit = {},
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
    isEditorVisible: Boolean = true,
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

    val overlay = remember { NoteEditorOverlayState() }
    val session = remember(uiState.noteId) {
        NoteEditorSessionState(
            initialContent = uiState.content,
            initialSpans = uiState.spans,
            initialAttachments = uiState.attachments,
        )
    }
    val callbacks = remember {
        NoteEditorCallbacks(
            onAddRecentCustomColor = onAddRecentCustomColor,
            onTitleChange = onTitleChange,
            onContentChange = onContentChange,
            onApplyInlineAttachmentChange = onApplyInlineAttachmentChange,
            isAttachmentReferencedInHistory = isAttachmentReferencedInHistory,
            onSpansChange = onSpansChange,
            onAddChecklistItem = onAddChecklistItem,
            onSplitChecklistItem = onSplitChecklistItem,
            onMergeChecklistItemWithPrevious = onMergeChecklistItemWithPrevious,
            onEnableChecklistFromBody = onEnableChecklistFromBody,
            onDisableChecklistToBody = onDisableChecklistToBody,
            onChecklistItemContentChange = onChecklistItemContentChange,
            onChecklistItemSpansChange = onChecklistItemSpansChange,
            onToggleChecklistItem = onToggleChecklistItem,
            onRemoveChecklistItem = onRemoveChecklistItem,
            onBeginChecklistReorder = onBeginChecklistReorder,
            onReorderActiveChecklistItem = onReorderActiveChecklistItem,
            onReorderCompletedChecklistItem = onReorderCompletedChecklistItem,
            onFinishChecklistReorder = onFinishChecklistReorder,
            onUndo = onUndo,
            onRedo = onRedo,
            onAddAttachment = onAddAttachment,
            onRemoveAttachment = onRemoveAttachment,
            onColorChange = onColorChange,
            onBackgroundChange = onBackgroundChange,
            onPageViewSelect = onPageViewSelect,
            onTogglePin = onTogglePin,
            onDeleteNote = onDeleteNote,
            onSaveImmediately = onSaveImmediately,
            onShowToast = onShowToast,
            onBack = onBack,
        )
    }.apply {
        this.onAddRecentCustomColor = onAddRecentCustomColor
        this.onTitleChange = onTitleChange
        this.onContentChange = onContentChange
        this.onApplyInlineAttachmentChange = onApplyInlineAttachmentChange
        this.isAttachmentReferencedInHistory = isAttachmentReferencedInHistory
        this.onSpansChange = onSpansChange
        this.onAddChecklistItem = onAddChecklistItem
        this.onSplitChecklistItem = onSplitChecklistItem
        this.onMergeChecklistItemWithPrevious = onMergeChecklistItemWithPrevious
        this.onEnableChecklistFromBody = onEnableChecklistFromBody
        this.onDisableChecklistToBody = onDisableChecklistToBody
        this.onChecklistItemContentChange = onChecklistItemContentChange
        this.onChecklistItemSpansChange = onChecklistItemSpansChange
        this.onToggleChecklistItem = onToggleChecklistItem
        this.onRemoveChecklistItem = onRemoveChecklistItem
        this.onBeginChecklistReorder = onBeginChecklistReorder
        this.onReorderActiveChecklistItem = onReorderActiveChecklistItem
        this.onReorderCompletedChecklistItem = onReorderCompletedChecklistItem
        this.onFinishChecklistReorder = onFinishChecklistReorder
        this.onUndo = onUndo
        this.onRedo = onRedo
        this.onAddAttachment = onAddAttachment
        this.onRemoveAttachment = onRemoveAttachment
        this.onColorChange = onColorChange
        this.onBackgroundChange = onBackgroundChange
        this.onPageViewSelect = onPageViewSelect
        this.onTogglePin = onTogglePin
        this.onDeleteNote = onDeleteNote
        this.onSaveImmediately = onSaveImmediately
        this.onShowToast = onShowToast
        this.onBack = onBack
    }
    val controller = remember {
        NoteEditorController(
            overlay = overlay,
            titleFocusRequester = FocusRequester(),
            bodyFocusRequester = FocusRequester(),
            findFocusRequester = FocusRequester(),
        )
    }
    controller.bind(
        session = session,
        callbacks = callbacks,
        uiState = uiState,
        pageViewMode = pageViewMode,
        isEditorVisible = isEditorVisible,
        context = context,
        view = view,
        focusManager = focusManager,
        keyboardController = keyboardController,
        smoothImeController = smoothImeController,
        scope = scope,
    )

    val mediaLaunchers = rememberEditorMediaLaunchers(controller)

    val hasChecklistItems = shouldShowChecklistReorderAction(uiState.checklistItems.size)
    val effectiveChecklistReorderMode = resolveChecklistReorderMode(
        isReorderMode = session.isChecklistReorderMode,
        checklistItemCount = uiState.checklistItems.size,
    )

    NoteEditorLifecycleEffects(
        uiState = uiState,
        isEditorVisible = isEditorVisible,
        hasChecklistItems = hasChecklistItems,
        controller = controller,
    )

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

    // Load custom background image & softly blurred ambient bitmap asynchronously
    val cardBackgroundBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = uiState.backgroundUri) {
        value = NoteBackgroundManager.loadCardBitmap(context, uiState.backgroundUri, thumbnail = false)
    }
    val ambientBlurredBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = uiState.backgroundUri) {
        value = NoteBackgroundManager.loadAmbientBlurredBitmap(context, uiState.backgroundUri)
    }
    var displayedCardBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var displayedAmbientBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    if (cardBackgroundBitmap != null) displayedCardBitmap = cardBackgroundBitmap
    if (ambientBlurredBitmap != null) displayedAmbientBitmap = ambientBlurredBitmap
    val hasActiveBackground = !uiState.backgroundUri.isNullOrBlank() && cardBackgroundBitmap != null
    val backgroundImageAlpha by animateFloatAsState(
        targetValue = if (hasActiveBackground) 1f else 0f,
        animationSpec = ZenoMotion.glideTween(420),
        label = "noteBackgroundAlpha",
    )

    val findMatches = remember(uiState.title, uiState.content, overlay.findQuery, overlay.isFindBarOpen) {
        if (overlay.isFindBarOpen && overlay.findQuery.isNotEmpty()) {
            NoteFindHelper.findMatches(uiState.title, uiState.content, overlay.findQuery)
        } else {
            emptyList()
        }
    }
    LaunchedEffect(findMatches.size, overlay.findQuery) {
        overlay.activeMatchIndex = if (findMatches.isEmpty()) 0 else overlay.activeMatchIndex.coerceIn(0, findMatches.lastIndex)
    }
    val activeMatch: FindMatch? = if (findMatches.isNotEmpty()) {
        findMatches[overlay.activeMatchIndex.coerceIn(0, findMatches.lastIndex)]
    } else {
        null
    }

    val editedLabel = NoteFormatters.formatRelativeTime(uiState.updatedAt)
    val navBarInsets = WindowInsets.navigationBars
    val liveImeAboveNavInsets = WindowInsets.ime.exclude(navBarInsets)
    val liveBottomImeInsets = navBarInsets.union(WindowInsets.ime)

    val showEditorAmbientTint = shouldDrawEditorAmbientTint(
        colorKey = uiState.colorKey,
        backgroundUri = uiState.backgroundUri,
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.surface)
            .onGloballyPositioned { coords ->
                val rootPos = coords.positionInRoot()
                overlay.rootLeftPx = rootPos.x
                overlay.rootTopPx = rootPos.y
            },
    ) {
        // Layer 1: Subtle softly blurred ambient backdrop behind the rounded note card frame
        AmbientEditorBackdrop(
            isDark = isDark,
            showAmbientTint = showEditorAmbientTint,
            ambientTint = animatedAmbientTint,
            primaryAccent = colorScheme.primary,
            surfaceBase = colorScheme.surface,
            ambientBitmap = displayedAmbientBitmap,
            imageAlpha = backgroundImageAlpha,
            modifier = Modifier.fillMaxSize(),
        )

        // Layer 2: Main vertical column — Top Bar + Inline Find Bar + Rounded Note Card
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            EditorTopBar(
                uiState = uiState,
                isDark = isDark,
                hasChecklistItems = hasChecklistItems,
                effectiveChecklistReorderMode = effectiveChecklistReorderMode,
                showOverflowMenu = overlay.showOverflowMenu,
                onBack = controller::handleExitNote,
                onToggleReorder = controller::handleToggleChecklistReorderMode,
                onTogglePin = onTogglePin,
                onToggleOverflow = controller::toggleOverflowMenu,
            )

            // Inline Find-in-Note Search Bar (lazy-mounted so closed state has zero Frame-0 cost)
            LazyMountedOverlay(visible = overlay.isFindBarOpen) { visibleState ->
                AnimatedVisibility(
                    visibleState = visibleState,
                    enter = expandVertically(ZenoMotion.glideTween(ZenoMotion.DURATION_ACCORDION)) +
                        fadeIn(ZenoMotion.glideTween(260)),
                    exit = shrinkVertically(ZenoMotion.glideExitTween(240)) +
                        fadeOut(ZenoMotion.glideExitTween(180)),
                ) {
                    InlineFindBar(
                        query = overlay.findQuery,
                        matchCount = findMatches.size,
                        activeIndex = overlay.activeMatchIndex,
                        focusRequester = controller.findFocusRequester,
                        isDark = isDark,
                        onQueryChange = { next ->
                            overlay.findQuery = next
                            overlay.activeMatchIndex = 0
                        },
                        onPreviousMatch = {
                            if (findMatches.isNotEmpty()) {
                                overlay.activeMatchIndex =
                                    if (overlay.activeMatchIndex <= 0) findMatches.lastIndex else overlay.activeMatchIndex - 1
                            }
                        },
                        onNextMatch = {
                            if (findMatches.isNotEmpty()) {
                                overlay.activeMatchIndex = (overlay.activeMatchIndex + 1) % findMatches.size
                            }
                        },
                        onClose = {
                            overlay.isFindBarOpen = false
                            overlay.findQuery = ""
                            focusManager.clearFocus()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 14.dp, bottom = 10.dp),
                    )
                }
            }

            EditorNoteCardContainer(
                uiState = uiState,
                pageViewMode = pageViewMode,
                controller = controller,
                effectiveChecklistReorderMode = effectiveChecklistReorderMode,
                editedLabel = editedLabel,
                findQuery = if (overlay.isFindBarOpen) overlay.findQuery else "",
                activeMatch = activeMatch,
                isDark = isDark,
                animatedCardColor = animatedCardColor,
                displayedCardBitmap = displayedCardBitmap,
                hasActiveBackground = hasActiveBackground,
                backgroundImageAlpha = backgroundImageAlpha,
                liveImeAboveNavInsets = liveImeAboveNavInsets,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )
        }

        // Layer 2b: Floating Pill Bottom Editor Toolbar (locked 1:1 to raw WindowInsets.ime)
        EditorBottomToolbarHost(
            controller = controller,
            uiState = uiState,
            isDark = isDark,
            liveImeAboveNavInsets = liveImeAboveNavInsets,
            modifier = Modifier.align(Alignment.BottomCenter),
        )

        // Layers 3–5: All popovers, color pickers, and Sketch Pad (lazy-mounted on demand)
        EditorOverlaysHost(
            controller = controller,
            uiState = uiState,
            pageViewMode = pageViewMode,
            recentCustomColors = recentCustomColors,
            isDark = isDark,
            mediaLaunchers = mediaLaunchers,
            navBarInsets = navBarInsets,
            liveBottomImeInsets = liveBottomImeInsets,
        )
    }
}

@Composable
private fun NoteEditorLifecycleEffects(
    uiState: EditorUiState,
    isEditorVisible: Boolean,
    hasChecklistItems: Boolean,
    controller: NoteEditorController,
) {
    val overlay = controller.overlay
    val session = controller.session

    LaunchedEffect(isEditorVisible, uiState.noteId) {
        if (isEditorVisible) {
            overlay.isExitingEditor = false
        }
    }

    LaunchedEffect(hasChecklistItems) {
        if (!hasChecklistItems) {
            session.isChecklistReorderMode = false
            session.isChecklistDragActive = false
        }
    }

    // Sync local editor state ONLY when a note loads or Undo/Redo/inline attachment updates content externally
    LaunchedEffect(uiState.noteId, uiState.isLoaded, uiState.externalContentVersion) {
        controller.syncFromExternalLoad(uiState)
    }

    // Keep checklist focus & typingStyle synced after Undo / Redo on checklist items
    LaunchedEffect(uiState.noteId, uiState.externalChecklistVersion) {
        controller.syncFromExternalChecklist(uiState)
    }

    // Reset transient overlays whenever a different note is opened
    LaunchedEffect(uiState.noteId) {
        overlay.resetForNewNote()
    }

    // Auto-save whenever the app pauses/backgrounds
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                controller.callbacks.onSaveImmediately()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Immediately focus title on a brand-new empty note so the keyboard rises in parallel
    // with the editor enter animation (instead of waiting until after the note finishes opening).
    LaunchedEffect(uiState.isLoaded, uiState.noteId, isEditorVisible) {
        if (
            isEditorVisible &&
            !overlay.isExitingEditor &&
            uiState.isLoaded &&
            uiState.isNewNote &&
            uiState.isBlankNote &&
            uiState.checklistItems.isEmpty() &&
            session.bodyTextFieldValue.text.isEmpty() &&
            !session.isBodyFocused &&
            session.focusedChecklistItemId == null &&
            session.pendingChecklistFocusId == null
        ) {
            val focusedNow = runCatching { controller.titleFocusRequester.requestFocus() }.isSuccess
            if (!focusedNow) {
                withFrameNanos { }
                if (
                    controller.isEditorVisible &&
                    !overlay.isExitingEditor &&
                    uiState.checklistItems.isEmpty() &&
                    session.bodyTextFieldValue.text.isEmpty() &&
                    !session.isBodyFocused &&
                    session.focusedChecklistItemId == null &&
                    session.pendingChecklistFocusId == null
                ) {
                    runCatching { controller.titleFocusRequester.requestFocus() }
                }
            }
            if (controller.isEditorVisible && !overlay.isExitingEditor) {
                controller.keyboardController?.show()
            }
        }
    }

    // Focus Find bar input immediately when opened (single-frame fallback if not yet attached)
    LaunchedEffect(overlay.isFindBarOpen) {
        if (overlay.isFindBarOpen && controller.isEditorVisible && !overlay.isExitingEditor) {
            val focusedNow = runCatching { controller.findFocusRequester.requestFocus() }.isSuccess
            if (!focusedNow) {
                withFrameNanos { }
                if (controller.isEditorVisible && !overlay.isExitingEditor) {
                    runCatching { controller.findFocusRequester.requestFocus() }
                }
            }
            if (controller.isEditorVisible && !overlay.isExitingEditor) {
                controller.keyboardController?.show()
            }
        }
    }

    // Layered BackHandler: sketch pad -> custom color modal -> insert/font/align popovers -> toolbar picker -> overflow -> find bar -> reorder mode -> exit
    BackHandler(enabled = isEditorVisible) {
        controller.handleBackPress()
    }
}

@Composable
private fun EditorNoteCardContainer(
    uiState: EditorUiState,
    pageViewMode: EditorPageViewMode,
    controller: NoteEditorController,
    effectiveChecklistReorderMode: Boolean,
    editedLabel: String,
    findQuery: String,
    activeMatch: FindMatch?,
    isDark: Boolean,
    animatedCardColor: Color,
    displayedCardBitmap: ImageBitmap?,
    hasActiveBackground: Boolean,
    backgroundImageAlpha: Float,
    liveImeAboveNavInsets: WindowInsets,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val cardCornerRadius = EDITOR_CARD_CORNER_RADIUS_DP.dp
    val cardShape = remember { RoundedCornerShape(EDITOR_CARD_CORNER_RADIUS_DP.dp) }
    val cardShadow = if (isDark) Color.Black.copy(alpha = 0.52f) else Color(0xFF23201D).copy(alpha = 0.14f)
    val cardElevation = if (isDark) 18.dp else 12.dp
    val cardBorderWidth = 0.75.dp
    val cardBorderColor = colorScheme.outlineVariant.copy(alpha = if (isDark) 0.42f else 0.55f)

    // Highlight palette calibrated for crisp legibility in both light and dark modes
    val matchHighlightBg = if (isDark) Color(0x66D4A04A) else Color(0x59CFA04E)
    val activeMatchBg = if (isDark) Color(0xFFE0A442) else Color(0xFFB57C2B)
    val activeMatchText = if (isDark) Color(0xFF1A140D) else Color(0xFFFAF9F4)

    // Rounded Note Card Frame sitting over the softly blurred ambient backdrop.
    // Layout height stays fixed (zero per-frame BasicTextField/Image/HorizontalPager
    // re-measure or re-pagination), while the GPU RenderNode outline, clip, shadow, and
    // hairline border lift 1:1 with live WindowInsets.ime so the paper card smoothly
    // shrinks/expands cleanly 10.dp above the floating bottom toolbar.
    Box(
        modifier = modifier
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
                            bitmap = displayedCardBitmap,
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
                                controller = controller,
                                isChecklistReorderMode = effectiveChecklistReorderMode,
                                editedLabel = editedLabel,
                                findQuery = findQuery,
                                activeMatch = activeMatch,
                                matchHighlightBg = matchHighlightBg,
                                activeMatchBg = activeMatchBg,
                                activeMatchText = activeMatchText,
                                hasCustomBackground = hasActiveBackground,
                                isDark = isDark,
                            )
                        }
                        EditorPageViewMode.HORIZONTAL -> {
                            HorizontalNotePagerContent(
                                uiState = uiState,
                                controller = controller,
                                showPageIndicator = shouldShowEditorPageIndicator(pageViewMode),
                                isChecklistReorderMode = effectiveChecklistReorderMode,
                                editedLabel = editedLabel,
                                findQuery = findQuery,
                                activeMatch = activeMatch,
                                matchHighlightBg = matchHighlightBg,
                                activeMatchBg = activeMatchBg,
                                activeMatchText = activeMatchText,
                                hasCustomBackground = hasActiveBackground,
                                isDark = isDark,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AmbientEditorBackdrop(
    isDark: Boolean,
    showAmbientTint: Boolean,
    ambientTint: Color,
    primaryAccent: Color,
    surfaceBase: Color,
    ambientBitmap: ImageBitmap?,
    imageAlpha: Float,
    modifier: Modifier = Modifier,
) {
    val ambientAlpha by animateFloatAsState(
        targetValue = if (showAmbientTint) 1f else 0f,
        animationSpec = tween(durationMillis = 260),
        label = "editorAmbientAlpha",
    )

    Box(modifier = modifier) {
        // Subtle ambient tone bloom around the rounded note card frame (only when the note has
        // a per-note custom color or custom photo; default notes stay strictly on neutral `surface`).
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (ambientAlpha > 0.005f) {
                if (isDark) {
                    val topGlowAlpha = 0.24f * ambientAlpha
                    val bottomGlowAlpha = 0.18f * ambientAlpha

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
                    val lightBloomTone = if (ambientTint.luminance() > 0.86f) {
                        primaryAccent
                    } else {
                        ambientTint
                    }

                    // Soft atmospheric edge vignette so the bright paper card lifts cleanly off the canvas
                    drawRect(
                        brush = Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.00f to primaryAccent.copy(alpha = 0.16f * ambientAlpha),
                                0.45f to Color.Transparent,
                                1.00f to primaryAccent.copy(alpha = 0.18f * ambientAlpha),
                            ),
                        ),
                    )
                    // Top-left warm ambient glow
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                lightBloomTone.copy(alpha = 0.42f * ambientAlpha),
                                primaryAccent.copy(alpha = 0.22f * ambientAlpha),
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
                                primaryAccent.copy(alpha = 0.38f * ambientAlpha),
                                lightBloomTone.copy(alpha = 0.20f * ambientAlpha),
                                Color.Transparent,
                            ),
                            center = Offset(size.width * 0.86f, size.height * 0.90f),
                            radius = size.maxDimension * 0.72f,
                        ),
                    )
                }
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

@Composable
private fun InlineBodySegmentField(
    noteId: String,
    segment: InlineTextSegment,
    bodySpans: List<RichTextSpan>,
    globalBodySelection: TextRange,
    externalContentVersion: Int,
    externalSelection: TextRange?,
    segmentSelectionSyncNonce: Int,
    pendingSelectionOverride: Pair<String, TextRange>?,
    bodyImeResyncNonce: Int,
    hideCursorHandles: Boolean,
    textStyle: TextStyle,
    placeholder: String?,
    placeholderColor: Color,
    minHeight: Dp,
    topTapPadding: Dp,
    bottomPadding: Dp,
    isDark: Boolean,
    findQuery: String,
    activeMatch: FindMatch?,
    matchHighlightBg: Color,
    activeMatchBg: Color,
    activeMatchText: Color,
    focusRequester: FocusRequester,
    semanticsLabel: String,
    onSegmentEdit: (InlineTextSegment, TextFieldValue, TextFieldValue) -> SegmentEditOutcome,
    onFocusChanged: (Boolean, TextRange) -> Unit,
    onTextLayout: (TextLayoutResult) -> Unit,
    onTopInParent: (Float) -> Unit,
    onPendingSelectionConsumed: (String) -> Unit,
    onLocalValueChanged: (TextFieldValue) -> Unit,
    onBackspaceAtStart: (() -> Unit)? = null,
) {
    val colorScheme = MaterialTheme.colorScheme
    val keyboardController = LocalSoftwareKeyboardController.current

    val liveSlice = remember(noteId, segment.stableKey) {
        LiveSegmentSliceState(
            rawStart = segment.rawStart,
            rawEnd = segment.rawEnd,
            displayText = segment.displayText,
            hasTrailingSeparator = segment.hasTrailingSeparator,
        )
    }
    liveSlice.rawStart = segment.rawStart
    liveSlice.rawEnd = segment.rawEnd
    liveSlice.displayText = segment.displayText
    liveSlice.hasTrailingSeparator = segment.hasTrailingSeparator

    var fieldValue by remember(noteId, segment.stableKey) {
        mutableStateOf(
            TextFieldValue(
                text = segment.displayText,
                selection = mapGlobalSelectionToSegment(globalBodySelection, segment),
            ),
        )
    }
    var lastExternalVersion by remember(noteId, segment.stableKey) {
        mutableIntStateOf(externalContentVersion)
    }
    var lastSyncNonce by remember(noteId, segment.stableKey) {
        mutableIntStateOf(segmentSelectionSyncNonce)
    }

    if (lastExternalVersion != externalContentVersion) {
        lastExternalVersion = externalContentVersion
        val overrideSel = pendingSelectionOverride
            ?.takeIf { it.first == segment.stableKey }
            ?.second
            ?.let { sel ->
                TextRange(
                    sel.start.coerceIn(0, segment.displayText.length),
                    sel.end.coerceIn(0, segment.displayText.length),
                )
            }
        fieldValue = TextFieldValue(
            text = segment.displayText,
            selection = overrideSel ?: mapGlobalSelectionToSegment(externalSelection ?: globalBodySelection, segment),
        )
        if (overrideSel != null) {
            lastSyncNonce = segmentSelectionSyncNonce
            onPendingSelectionConsumed(segment.stableKey)
        }
    } else if (lastSyncNonce != segmentSelectionSyncNonce) {
        lastSyncNonce = segmentSelectionSyncNonce
        val overrideSel = pendingSelectionOverride
            ?.takeIf { it.first == segment.stableKey }
            ?.second
        if (overrideSel != null) {
            val clamped = TextRange(
                overrideSel.start.coerceIn(0, segment.displayText.length),
                overrideSel.end.coerceIn(0, segment.displayText.length),
            )
            fieldValue = TextFieldValue(segment.displayText, clamped)
            onPendingSelectionConsumed(segment.stableKey)
        } else if (fieldValue.text != segment.displayText) {
            fieldValue = TextFieldValue(
                text = segment.displayText,
                selection = mapGlobalSelectionToSegment(globalBodySelection, segment),
            )
        }
    } else if (fieldValue.text != segment.displayText) {
        fieldValue = TextFieldValue(
            text = segment.displayText,
            selection = mapGlobalSelectionToSegment(globalBodySelection, segment),
        )
    }

    SideEffect {
        onLocalValueChanged(fieldValue)
    }

    val segmentSpans = remember(bodySpans, segment.rawStart, segment.displayText.length) {
        RichTextSpanEngine.sliceSpans(
            bodySpans,
            segment.rawStart,
            segment.rawStart + segment.displayText.length,
        )
    }
    val segmentTransformation = remember(
        segmentSpans,
        isDark,
        findQuery,
        activeMatch,
        segment.rawStart,
        matchHighlightBg,
        activeMatchBg,
        activeMatchText,
    ) {
        RichTextSpanEngine.buildVisualTransformation(
            spans = segmentSpans,
            isDark = isDark,
            findQuery = findQuery,
            activeMatch = activeMatch,
            highlightBackground = matchHighlightBg,
            activeBackground = activeMatchBg,
            activeTextColor = activeMatchText,
            sectionRangeOffset = segment.rawStart,
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { onTopInParent(it.positionInParent().y) },
    ) {
        // Zero-dead-zone tap strip directly beneath an attachment so tapping the bottom edge of
        // any image, drawing, or audio card immediately places the cursor right below it.
        if (topTapPadding > 0.dp) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(topTapPadding)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            val startSel = TextRange(0)
                            val prevVal = fieldValue
                            val nextVal = prevVal.copy(selection = startSel)
                            val liveSeg = segment.copy(
                                rawStart = liveSlice.rawStart,
                                rawEnd = liveSlice.rawEnd,
                                displayText = prevVal.text,
                                hasTrailingSeparator = liveSlice.hasTrailingSeparator,
                            )
                            val outcome = onSegmentEdit(liveSeg, prevVal, nextVal)
                            fieldValue = outcome.fieldValue
                            onLocalValueChanged(outcome.fieldValue)
                            runCatching { focusRequester.requestFocus() }
                            keyboardController?.show()
                        },
                    ),
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = minHeight)
                .padding(bottom = bottomPadding),
        ) {
            if (!placeholder.isNullOrEmpty() && fieldValue.text.isEmpty()) {
                Text(
                    text = placeholder,
                    style = textStyle.copy(color = placeholderColor),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            CompactCursorHandleScope(
                hideHandles = hideCursorHandles || fieldValue.selection.collapsed,
            ) {
                val resyncNonce = bodyImeResyncNonce
                BasicTextField(
                    value = fieldValue,
                    onValueChange = { incoming ->
                        @Suppress("UNUSED_EXPRESSION")
                        resyncNonce
                        val previousVal = fieldValue
                        val liveSeg = segment.copy(
                            rawStart = liveSlice.rawStart,
                            rawEnd = liveSlice.rawEnd,
                            displayText = previousVal.text,
                            hasTrailingSeparator = liveSlice.hasTrailingSeparator,
                        )
                        val outcome = onSegmentEdit(liveSeg, previousVal, incoming)
                        if (outcome.textChanged) {
                            liveSlice.rawStart = outcome.rawStart
                            liveSlice.rawEnd = outcome.rawEnd
                            liveSlice.displayText = outcome.fieldValue.text
                        }
                        fieldValue = outcome.fieldValue
                        onLocalValueChanged(outcome.fieldValue)
                    },
                    textStyle = textStyle,
                    cursorBrush = SolidColor(colorScheme.primary),
                    visualTransformation = segmentTransformation,
                    onTextLayout = onTextLayout,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = minHeight / EDITOR_HANDLE_SCALE)
                        .focusRequester(focusRequester)
                        .then(
                            if (onBackspaceAtStart != null) {
                                Modifier.onPreviewKeyEvent { keyEvent ->
                                    if (
                                        keyEvent.type == KeyEventType.KeyDown &&
                                        keyEvent.key == Key.Backspace &&
                                        fieldValue.selection.collapsed &&
                                        fieldValue.selection.start == 0 &&
                                        liveSlice.rawStart > 0
                                    ) {
                                        onBackspaceAtStart()
                                        true
                                    } else {
                                        false
                                    }
                                }
                            } else {
                                Modifier
                            },
                        )
                        .onFocusChanged { focusState ->
                            onFocusChanged(focusState.isFocused, fieldValue.selection)
                        }
                        .semantics { contentDescription = semanticsLabel },
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VerticalNotePageContent(
    uiState: EditorUiState,
    controller: NoteEditorController,
    isChecklistReorderMode: Boolean,
    editedLabel: String,
    findQuery: String,
    activeMatch: FindMatch?,
    matchHighlightBg: Color,
    activeMatchBg: Color,
    activeMatchText: Color,
    hasCustomBackground: Boolean,
    isDark: Boolean,
) {
    val session = controller.session
    val overlay = controller.overlay
    val bodyText = session.bodyTextFieldValue.text
    val bodySpans = session.localSpans
    val attachments = session.localAttachments
    val globalBodySelection = session.globalBodySelection
    val activeSegmentKey = session.activeSegmentKey
    val pendingSegmentFocusKey = session.pendingSegmentFocusKey
    val pendingSegmentSelectionOverride = session.pendingSegmentSelectionOverride
    val bodyFocusRequestNonce = session.bodyFocusRequestNonce
    val segmentSelectionSyncNonce = session.segmentSelectionSyncNonce
    val pendingScrollToSegmentKey = session.pendingScrollToSegmentKey
    val pendingScrollToSegmentNonce = session.pendingScrollToSegmentNonce
    val bodyImeResyncNonce = session.bodyImeResyncNonce
    val typingStyle = session.typingStyle
    val isBodyFocused = session.isBodyFocused
    val hideCursorHandles = overlay.hideCursorHandles
    val fontSizeSp = session.fontSizeSp
    val textAlign = session.textAlign
    val titleFocusRequester = controller.titleFocusRequester
    val bodyFocusRequester = controller.bodyFocusRequester
    val focusedChecklistItemId = session.focusedChecklistItemId
    val pendingChecklistFocusId = session.pendingChecklistFocusId
    val pendingChecklistSelectionOverride = session.pendingChecklistSelectionOverride
    val checklistFocusRequestNonce = session.checklistFocusRequestNonce
    val isCompletedExpanded = session.isCompletedExpanded
    val isChecklistDragActive = session.isChecklistDragActive
    val colorScheme = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val scrollState = rememberScrollState()

    val imeAboveNavInsets = WindowInsets.ime.exclude(WindowInsets.navigationBars)

    var viewportHeightPx by remember { mutableIntStateOf(0) }
    var viewportTopInRootPx by remember { mutableFloatStateOf(0f) }
    var titleTopPx by remember { mutableFloatStateOf(0f) }
    var titleLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
    var focusedChecklistBoundsInRoot by remember { mutableStateOf<Pair<Float, Float>?>(null) }

    val segmentFocusRequesters = remember(uiState.noteId) { mutableMapOf<String, FocusRequester>() }
    fun focusRequesterForSegment(key: String): FocusRequester =
        if (key == InlineDocumentEngine.START_SEGMENT_KEY) {
            bodyFocusRequester
        } else {
            segmentFocusRequesters.getOrPut(key) { FocusRequester() }
        }

    val segmentTopPxMap = remember(uiState.noteId) { mutableStateMapOf<String, Float>() }
    val segmentLayoutMap = remember(uiState.noteId) { mutableStateMapOf<String, TextLayoutResult>() }
    val segmentValuesMap = remember(uiState.noteId) { mutableStateMapOf<String, TextFieldValue>() }
    val attachmentTopPxMap = remember(uiState.noteId) { mutableStateMapOf<String, Float>() }

    val blocks = remember(bodyText, attachments) {
        InlineDocumentEngine.buildBlocks(bodyText, attachments)
    }

    val latestIsBodyFocused by rememberUpdatedState(isBodyFocused)
    val latestActiveSegmentKey by rememberUpdatedState(activeSegmentKey)
    val latestFocusedChecklistId by rememberUpdatedState(focusedChecklistItemId)
    val latestBlocks by rememberUpdatedState(blocks)

    val contentTopPaddingPx = with(density) { 20.dp.toPx() }
    val topSafeMarginPx = with(density) { 24.dp.toPx() }
    val comfortableBottomMarginPx = with(density) { 28.dp.toPx() }

    // Reliably focus the requested inline body segment and show IME without an unnecessary frame delay
    LaunchedEffect(bodyFocusRequestNonce) {
        if (bodyFocusRequestNonce > 0) {
            val targetKey = pendingSegmentFocusKey ?: latestActiveSegmentKey
            val requester = focusRequesterForSegment(targetKey)
            var focused = runCatching { requester.requestFocus() }.isSuccess
            if (!focused) {
                withFrameNanos { }
                focused = runCatching { requester.requestFocus() }.isSuccess
            }
            if (!focused) {
                withFrameNanos { }
                runCatching { requester.requestFocus() }
            }
            controller.onPendingSegmentFocusConsumed(targetKey)
            keyboardController?.show()
        }
    }

    // Smoothly scroll newly inserted attachment + ready-to-tap space below it into view
    LaunchedEffect(pendingScrollToSegmentNonce) {
        if (pendingScrollToSegmentNonce <= 0) return@LaunchedEffect
        val segKey = pendingScrollToSegmentKey ?: return@LaunchedEffect
        withFrameNanos { }
        withFrameNanos { }
        if (viewportHeightPx <= 0) return@LaunchedEffect
        val segTop = segmentTopPxMap[segKey] ?: return@LaunchedEffect
        val attId = segKey.removePrefix("seg_after_").takeIf { it != segKey }
        val attTop = attId?.let { attachmentTopPxMap[it] }
        val occludedBottomPx = imeAboveNavInsets.getBottom(density).toFloat().coerceAtLeast(0f)
        val visibleHeightPx = (viewportHeightPx - occludedBottomPx).coerceAtLeast(1f)
        val spaceBelowPx = with(density) { 88.dp.toPx() }
        val desiredBottomInContent = contentTopPaddingPx + segTop + spaceBelowPx
        val desiredTopInContent = contentTopPaddingPx + (attTop ?: segTop) - topSafeMarginPx
        val currentTop = scrollState.value.toFloat()
        val currentBottom = currentTop + visibleHeightPx
        val targetScroll = when {
            desiredBottomInContent > currentBottom -> {
                val revealBottom = desiredBottomInContent - visibleHeightPx
                if (attTop != null && revealBottom > desiredTopInContent) {
                    desiredTopInContent
                } else {
                    revealBottom
                }
            }
            desiredTopInContent < currentTop -> desiredTopInContent
            else -> null
        }
        if (targetScroll != null) {
            val clamped = targetScroll.roundToInt().coerceIn(0, scrollState.maxValue)
            if (clamped != scrollState.value) {
                scrollState.animateScrollTo(
                    value = clamped,
                    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                )
            }
        }
    }

    // Auto-scroll to keep the active segment caret comfortably above the floating toolbar & keyboard
    LaunchedEffect(scrollState, imeAboveNavInsets, density) {
        var wasFocused = latestIsBodyFocused
        var lastAutoScrollImeLiftPx = imeAboveNavInsets.getBottom(density)
        var lastAutoScrollMaxScroll = scrollState.maxValue
        var lastAutoScrollTextLength = segmentValuesMap[latestActiveSegmentKey]?.text?.length ?: 0
        var lastAutoScrollSelection = segmentValuesMap[latestActiveSegmentKey]?.selection ?: TextRange(0)
        var lastAutoScrollSegKey = latestActiveSegmentKey
        snapshotFlow {
            val segKey = latestActiveSegmentKey
            val segVal = segmentValuesMap[segKey]
            VerticalCaretScrollState(
                isFocused = latestIsBodyFocused,
                activeSegmentKey = segKey,
                selection = segVal?.selection ?: TextRange(0),
                textLength = segVal?.text?.length ?: 0,
                segmentTopPx = segmentTopPxMap[segKey] ?: 0f,
                layout = segmentLayoutMap[segKey],
                imeLiftPx = imeAboveNavInsets.getBottom(density),
                viewportHeightPx = viewportHeightPx,
                maxScroll = scrollState.maxValue,
            )
        }.distinctUntilChanged().collect { state ->
            val justGainedFocus = state.isFocused && !wasFocused
            wasFocused = state.isFocused
            val textOrSelectionChanged =
                state.activeSegmentKey != lastAutoScrollSegKey ||
                    state.textLength != lastAutoScrollTextLength ||
                    state.selection != lastAutoScrollSelection
            val imeTrackingStep = state.imeLiftPx != lastAutoScrollImeLiftPx ||
                (!textOrSelectionChanged && state.maxScroll != lastAutoScrollMaxScroll)
            if (!state.isFocused || state.viewportHeightPx <= 0 || (justGainedFocus && state.imeLiftPx == 0)) {
                lastAutoScrollImeLiftPx = state.imeLiftPx
                lastAutoScrollMaxScroll = state.maxScroll
                lastAutoScrollTextLength = state.textLength
                lastAutoScrollSelection = state.selection
                lastAutoScrollSegKey = state.activeSegmentKey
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
            lastAutoScrollSegKey = state.activeSegmentKey
            val cursorOffset = state.selection.end.coerceIn(0, layout.layoutInput.text.length)
            val cursorRect = runCatching { layout.getCursorRect(cursorOffset) }.getOrNull() ?: return@collect

            val occludedBottomPx = state.imeLiftPx.toFloat().coerceAtLeast(0f)
            val cursorTopInContent = contentTopPaddingPx + state.segmentTopPx + cursorRect.top
            val cursorBottomInContent = contentTopPaddingPx + state.segmentTopPx + cursorRect.bottom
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

    // Scroll smoothly to bring the active Find-in-Note match into view across title or any inline segment
    LaunchedEffect(activeMatch, titleLayoutResult, segmentLayoutMap.size) {
        val match = activeMatch ?: return@LaunchedEffect
        val (layout, baseTop, localOffset) = when (match.section) {
            FindSection.TITLE -> Triple(titleLayoutResult, titleTopPx, match.start)
            FindSection.BODY -> {
                val targetSeg = InlineDocumentEngine.resolveSegmentForOffset(
                    blocks = latestBlocks,
                    globalOffset = match.start,
                )
                Triple(
                    segmentLayoutMap[targetSeg.stableKey],
                    segmentTopPxMap[targetSeg.stableKey] ?: 0f,
                    (match.start - targetSeg.rawStart).coerceAtLeast(0),
                )
            }
        }
        if (layout != null) {
            val safeOffset = localOffset.coerceIn(0, layout.layoutInput.text.length)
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
                onClick = controller::handleEmptyCanvasTap,
            )
            .graphicsLayer {
                compositingStrategy = if (topFadeStrength > 0.01f || bottomFadeStrength > 0.01f) {
                    CompositingStrategy.Offscreen
                } else {
                    CompositingStrategy.Auto
                }
            }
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
                .verticalScroll(scrollState, enabled = !isChecklistDragActive)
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
                                controller.callbacks.onTitleChange(parts[0])
                                val overflow = parts.getOrNull(1).orEmpty()
                                if (overflow.isNotEmpty()) {
                                    controller.handleOverflowIntoBody(overflow)
                                } else {
                                    controller.handleTitleNext()
                                }
                            } else {
                                controller.callbacks.onTitleChange(incoming)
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
                            onNext = { controller.handleTitleNext() },
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(titleFocusRequester)
                            .semantics { contentDescription = "Note title" },
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Body & inline attachments (interleaved seamlessly at cursor anchor offsets)
            val bodyTextStyle = MaterialTheme.typography.bodyLarge.copy(
                color = colorScheme.onSurface,
                fontSize = fontSizeSp.sp,
                lineHeight = (fontSizeSp * 1.5f).sp,
                textAlign = textAlign,
            )
            val hasChecklist = uiState.checklistItems.isNotEmpty()
            val showBodyField = !hasChecklist || bodyText.isNotEmpty()
            if (showBodyField) {
                val hasAttachments = attachments.isNotEmpty()
                val lastSegmentIndex = blocks.count { it is InlineDocumentBlock.TextBlock } - 1
                val singleLineMinHeight = with(density) { (fontSizeSp * 1.5f).sp.toDp() }.coerceAtLeast(24.dp)
                blocks.forEach { block ->
                    when (block) {
                        is InlineDocumentBlock.TextBlock -> {
                            val seg = block.segment
                            val isFirstSeg = seg.segmentIndex == 0
                            val isLastSeg = seg.segmentIndex == lastSegmentIndex
                            val segMinHeight = when {
                                !hasAttachments -> if (hasChecklist) 40.dp else 320.dp
                                isLastSeg -> singleLineMinHeight
                                isFirstSeg -> if (seg.displayText.isEmpty()) 18.dp else 28.dp
                                else -> 32.dp // Tappable gap between adjacent attachments
                            }
                            val segTopTapPadding = if (!isFirstSeg) 12.dp else 0.dp
                            val segBottomPadding = if (!isLastSeg) 10.dp else 0.dp
                            val placeholderText = if (!hasAttachments && isFirstSeg) "Start writing..." else null
                            val semanticsLabel = if (isFirstSeg && !hasAttachments) {
                                "Note body"
                            } else {
                                "Note body section ${seg.segmentIndex + 1}"
                            }
                            key(seg.stableKey) {
                                InlineBodySegmentField(
                                    noteId = uiState.noteId,
                                    segment = seg,
                                    bodySpans = bodySpans,
                                    globalBodySelection = globalBodySelection,
                                    externalContentVersion = uiState.externalContentVersion,
                                    externalSelection = uiState.externalSelection,
                                    segmentSelectionSyncNonce = segmentSelectionSyncNonce,
                                    pendingSelectionOverride = pendingSegmentSelectionOverride,
                                    bodyImeResyncNonce = bodyImeResyncNonce,
                                    hideCursorHandles = hideCursorHandles,
                                    textStyle = bodyTextStyle,
                                    placeholder = placeholderText,
                                    placeholderColor = metaColor.copy(alpha = 0.65f),
                                    minHeight = segMinHeight,
                                    topTapPadding = segTopTapPadding,
                                    bottomPadding = segBottomPadding,
                                    isDark = isDark,
                                    findQuery = findQuery,
                                    activeMatch = activeMatch,
                                    matchHighlightBg = matchHighlightBg,
                                    activeMatchBg = activeMatchBg,
                                    activeMatchText = activeMatchText,
                                    focusRequester = focusRequesterForSegment(seg.stableKey),
                                    semanticsLabel = semanticsLabel,
                                    onSegmentEdit = { liveSeg, prevVal, incVal ->
                                        controller.handleInlineSegmentEdit(
                                            liveSegment = liveSeg,
                                            previousValue = prevVal,
                                            incomingValue = incVal,
                                            isHorizontalPageEdit = false,
                                        )
                                    },
                                    onFocusChanged = { focused, localSel ->
                                        controller.onVerticalSegmentFocusChanged(seg.stableKey, focused, localSel, seg)
                                    },
                                    onTextLayout = { layout ->
                                        segmentLayoutMap[seg.stableKey] = layout
                                    },
                                    onTopInParent = { topPx ->
                                        segmentTopPxMap[seg.stableKey] = topPx
                                    },
                                    onPendingSelectionConsumed = controller::onPendingSegmentSelectionConsumed,
                                    onLocalValueChanged = { value ->
                                        segmentValuesMap[seg.stableKey] = value
                                    },
                                )
                            }
                        }
                        is InlineDocumentBlock.AttachmentBlock -> {
                            key(block.stableKey) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onGloballyPositioned { coords ->
                                            attachmentTopPxMap[block.attachment.id] = coords.positionInParent().y
                                        },
                                ) {
                                    InlineAttachmentCard(
                                        attachment = block.attachment,
                                        isDark = isDark,
                                        onOpenMenu = controller::openAttachmentMenu,
                                    )
                                }
                            }
                        }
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
                    isReorderMode = isChecklistReorderMode,
                    hideCursorHandles = hideCursorHandles,
                    focusedItemId = focusedChecklistItemId,
                    pendingFocusItemId = pendingChecklistFocusId,
                    pendingSelectionOverride = pendingChecklistSelectionOverride,
                    focusRequestNonce = checklistFocusRequestNonce,
                    externalChecklistVersion = uiState.externalChecklistVersion,
                    isCompletedExpanded = isCompletedExpanded,
                    onToggleCompletedExpanded = { session.isCompletedExpanded = !session.isCompletedExpanded },
                    onToggleItem = controller::handleToggleChecklistItem,
                    onItemContentChange = controller::handleChecklistItemContentChange,
                    onSelectionChange = controller::handleChecklistSelectionChange,
                    onAddItemAfter = controller::handleAddChecklistItemAfter,
                    onSplitItem = controller::handleSplitChecklistItem,
                    onRemoveItem = controller::handleRemoveChecklistItem,
                    onBackspaceEmptyItem = controller::handleBackspaceEmptyChecklistItem,
                    onBackspaceAtStartNonEmpty = controller::handleBackspaceAtStartNonEmptyChecklistItem,
                    onBeginReorder = { controller.callbacks.onBeginChecklistReorder() },
                    onReorderActiveItem = { from, to -> controller.callbacks.onReorderActiveChecklistItem(from, to) },
                    onReorderCompletedItem = { from, to -> controller.callbacks.onReorderCompletedChecklistItem(from, to) },
                    onFinishReorder = { controller.callbacks.onFinishChecklistReorder() },
                    onDragActiveChanged = { session.isChecklistDragActive = it },
                    onDismissKeyboardForDrag = controller::dismissKeyboardForChecklistDrag,
                    onRowFocused = controller::handleChecklistRowFocused,
                    onRowBlurred = { id ->
                        if (focusedChecklistItemId == id) focusedChecklistBoundsInRoot = null
                        controller.onChecklistRowBlurred(id)
                    },
                    onPendingFocusConsumed = controller::onPendingChecklistFocusConsumed,
                    onPendingSelectionConsumed = controller::onPendingChecklistSelectionConsumed,
                    onFocusedRowBoundsInRoot = { topPx, bottomPx ->
                        focusedChecklistBoundsInRoot = topPx to bottomPx
                    },
                )
            }

            // Pure checklist note with no body text: render attachments cleanly below the checklist
            if (!showBodyField && attachments.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                NoteAttachmentsSection(
                    attachments = attachments,
                    isDark = isDark,
                    onOpenAttachmentMenu = controller::openAttachmentMenu,
                )
            }

            // Recomposition-free bottom clearance above the lifted note card bottom edge.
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
    controller: NoteEditorController,
    showPageIndicator: Boolean,
    isChecklistReorderMode: Boolean,
    editedLabel: String,
    findQuery: String,
    activeMatch: FindMatch?,
    matchHighlightBg: Color,
    activeMatchBg: Color,
    activeMatchText: Color,
    hasCustomBackground: Boolean,
    isDark: Boolean,
) {
    val session = controller.session
    val overlay = controller.overlay
    val bodyText = session.bodyTextFieldValue.text
    val bodySpans = session.localSpans
    val attachments = session.localAttachments
    val bodyImeResyncNonce = session.bodyImeResyncNonce
    val typingStyle = session.typingStyle
    val globalBodySelection = session.globalBodySelection
    val activeSegmentKey = session.activeSegmentKey
    val pendingSegmentFocusKey = session.pendingSegmentFocusKey
    val pendingSegmentSelectionOverride = session.pendingSegmentSelectionOverride
    val bodyFocusRequestNonce = session.bodyFocusRequestNonce
    val segmentSelectionSyncNonce = session.segmentSelectionSyncNonce
    val pendingScrollToSegmentKey = session.pendingScrollToSegmentKey
    val pendingScrollToSegmentNonce = session.pendingScrollToSegmentNonce
    val horizontalEditNonce = session.horizontalEditNonce
    val horizontalEditStayOnPinnedPage = session.horizontalEditStayOnPinnedPage
    val isBodyFocused = session.isBodyFocused
    val hideCursorHandles = overlay.hideCursorHandles
    val fontSizeSp = session.fontSizeSp
    val textAlign = session.textAlign
    val titleFocusRequester = controller.titleFocusRequester
    val bodyFocusRequester = controller.bodyFocusRequester
    val focusedChecklistItemId = session.focusedChecklistItemId
    val pendingChecklistFocusId = session.pendingChecklistFocusId
    val pendingChecklistSelectionOverride = session.pendingChecklistSelectionOverride
    val checklistFocusRequestNonce = session.checklistFocusRequestNonce
    val isCompletedExpanded = session.isCompletedExpanded
    val isChecklistDragActive = session.isChecklistDragActive
    val colorScheme = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val textMeasurer = rememberTextMeasurer()
    val metaColor = if (hasCustomBackground) colorScheme.onSurfaceVariant else colorScheme.outline
    val imeAboveNavInsets = WindowInsets.ime.exclude(WindowInsets.navigationBars)
    val latestIsBodyFocused by rememberUpdatedState(isBodyFocused)
    val latestActiveSegmentKey by rememberUpdatedState(activeSegmentKey)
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
        val pinnedAttachmentOffsets = remember(attachments, bodyText.length) {
            attachments.asSequence()
                .filter { it.preferPreviousPage }
                .map { InlineDocumentEngine.resolvedAnchorOffset(it, bodyText.length) }
                .toSet()
        }
        val pinnedTrailingLineOffsets = remember(attachments, bodyText.length) {
            attachments.asSequence()
                .filter { it.preferPreviousPage && it.hasTrailingLineOnPage }
                .map { InlineDocumentEngine.resolvedAnchorOffset(it, bodyText.length) }
                .toSet()
        }
        val preserveLeadingBlankAtOffset = if (isBodyFocused && globalBodySelection.collapsed) {
            globalBodySelection.end
        } else {
            null
        }
        val pages = remember(
            bodyText,
            measuredBodyLines,
            firstPageBodyMaxHeightPx,
            subsequentPageBodyMaxHeightPx,
            pinnedAttachmentOffsets,
            pinnedTrailingLineOffsets,
            preserveLeadingBlankAtOffset,
        ) {
            NotePaginator.paginateByLineMetrics(
                content = bodyText,
                lines = measuredBodyLines,
                firstPageMaxHeightPx = firstPageBodyMaxHeightPx,
                subsequentPageMaxHeightPx = subsequentPageBodyMaxHeightPx,
                pinnedAttachmentOffsets = pinnedAttachmentOffsets,
                pinnedTrailingLineOffsets = pinnedTrailingLineOffsets,
                preserveLeadingBlankAtOffset = preserveLeadingBlankAtOffset,
            )
        }
        val pageAttachmentBuckets = remember(pages, attachments, bodyText.length) {
            InlineDocumentEngine.partitionAttachmentsByPage(
                pages = pages,
                attachments = attachments,
                fullContentLength = bodyText.length,
            )
        }

        val pagerState = rememberPagerState(
            initialPage = 0,
            pageCount = { pages.size },
        )

        val singleLineHeightPx = with(density) { (fontSizeSp * 1.5f).sp.toPx() }.coerceAtLeast(1f)
        val isCurrentPageAtCapacity = remember(
            pages,
            pagerState.currentPage,
            measuredBodyLines,
            firstPageBodyMaxHeightPx,
            subsequentPageBodyMaxHeightPx,
            singleLineHeightPx,
        ) {
            val idx = pagerState.currentPage.coerceIn(0, (pages.size - 1).coerceAtLeast(0))
            if (idx < pages.lastIndex) {
                true
            } else {
                val page = pages.getOrNull(idx) ?: return@remember false
                if (page.trailingAttachmentOverflowLineStart != null) return@remember true
                val pageLines = measuredBodyLines.filter { line ->
                    line.start >= page.startIndex && line.start <= page.endIndex
                }
                if (pageLines.isEmpty()) {
                    false
                } else {
                    val usedHeightPx = pageLines.last().bottomPx - pageLines.first().topPx
                    val maxHeightPx = if (page.isFirstPage) {
                        firstPageBodyMaxHeightPx
                    } else {
                        subsequentPageBodyMaxHeightPx
                    }
                    usedHeightPx + singleLineHeightPx > maxHeightPx + 0.5f
                }
            }
        }

        // Report active page & page slices up to NoteEditorScreen so `+` inserts on the visible page
        LaunchedEffect(pagerState.currentPage, pages, isCurrentPageAtCapacity) {
            controller.onHorizontalPageStateChanged(
                pagerState.currentPage.coerceIn(0, (pages.size - 1).coerceAtLeast(0)),
                pages,
                isCurrentPageAtCapacity,
            )
        }

        val pageSegmentFocusRequesters = remember(uiState.noteId) {
            mutableMapOf<Pair<Int, String>, FocusRequester>()
        }
        fun focusRequesterFor(pageIndex: Int, segKey: String): FocusRequester =
            if (pageIndex == 0 && segKey == InlineDocumentEngine.START_SEGMENT_KEY) {
                bodyFocusRequester
            } else {
                pageSegmentFocusRequesters.getOrPut(pageIndex to segKey) { FocusRequester() }
            }

        val latestPages by rememberUpdatedState(pages)
        val latestBuckets by rememberUpdatedState(pageAttachmentBuckets)
        val latestGlobalSelection by rememberUpdatedState(globalBodySelection)
        val latestExternalSelection by rememberUpdatedState(uiState.externalSelection)
        val latestStayOnPinnedPage by rememberUpdatedState(horizontalEditStayOnPinnedPage)

        // Clamp page index gracefully if note becomes shorter
        LaunchedEffect(pages.size) {
            if (pagerState.currentPage >= pages.size) {
                pagerState.scrollToPage((pages.size - 1).coerceAtLeast(0))
            }
        }

        // Reliably focus requested segment on the current Horizontal page without an unnecessary frame delay
        LaunchedEffect(bodyFocusRequestNonce) {
            if (bodyFocusRequestNonce > 0) {
                val targetKey = pendingSegmentFocusKey ?: latestActiveSegmentKey
                val pageIdx = pagerState.currentPage.coerceIn(0, (latestPages.size - 1).coerceAtLeast(0))
                val requester = focusRequesterFor(pageIdx, targetKey)
                var focused = runCatching { requester.requestFocus() }.isSuccess
                if (!focused) {
                    withFrameNanos { }
                    focused = runCatching { requester.requestFocus() }.isSuccess
                }
                if (!focused) {
                    withFrameNanos { }
                    runCatching { requester.requestFocus() }
                }
                controller.onPendingSegmentFocusConsumed(targetKey)
                keyboardController?.show()
            }
        }

        // Smoothly follow active typing when text overflows to the next page or pulls back to the previous page
        LaunchedEffect(horizontalEditNonce) {
            if (horizontalEditNonce <= 0) return@LaunchedEffect
            val currentPages = latestPages
            val pinnedPageForEdit = if (
                latestStayOnPinnedPage &&
                latestActiveSegmentKey.startsWith("seg_after_")
            ) {
                val attId = latestActiveSegmentKey.removePrefix("seg_after_")
                latestBuckets.indexOfFirst { bucket -> bucket.any { it.id == attId } }
                    .takeIf { it >= 0 }
            } else {
                null
            }
            val targetPage = (
                pinnedPageForEdit ?: NotePaginator.pageIndexForContentOffset(
                    pages = currentPages,
                    offset = latestGlobalSelection.end,
                )
            ).coerceIn(0, (currentPages.size - 1).coerceAtLeast(0))
            if (targetPage != pagerState.currentPage) {
                pagerState.scrollToPage(targetPage)
                val pageAtts = latestBuckets.getOrElse(targetPage) { emptyList() }
                val prevAttId = latestBuckets.take(targetPage).flatten().lastOrNull()?.id
                val targetBlocks = InlineDocumentEngine.buildBlocks(
                    content = bodyText,
                    attachments = pageAtts,
                    rangeStart = currentPages[targetPage].startIndex,
                    rangeEnd = currentPages[targetPage].endIndex,
                    precedingAttachmentId = prevAttId,
                )
                val targetSeg = InlineDocumentEngine.resolveSegmentForOffset(
                    blocks = targetBlocks,
                    globalOffset = latestGlobalSelection.end,
                    preferredSegmentKey = if (pinnedPageForEdit != null) latestActiveSegmentKey else null,
                )
                val targetRequester = focusRequesterFor(targetPage, targetSeg.stableKey)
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
            // Skip page jump when we intentionally pinned an attachment to the current page
            val currentPages = latestPages
            val focusKey = uiState.externalFocusSegmentKey
            val pinnedPageIndex = if (focusKey != null && focusKey.startsWith("seg_after_")) {
                val attId = focusKey.removePrefix("seg_after_")
                latestBuckets.indexOfFirst { bucket -> bucket.any { it.id == attId } }
                    .takeIf { it >= 0 }
            } else {
                null
            }
            val targetPage = (
                pinnedPageIndex ?: NotePaginator.pageIndexForContentOffset(
                    pages = currentPages,
                    offset = desired.end,
                )
            ).coerceIn(0, (currentPages.size - 1).coerceAtLeast(0))
            if (targetPage != pagerState.currentPage) {
                val shouldTransferFocus = latestIsBodyFocused
                pagerState.scrollToPage(targetPage)
                if (shouldTransferFocus) {
                    val pageAtts = latestBuckets.getOrElse(targetPage) { emptyList() }
                    val prevAttId = latestBuckets.take(targetPage).flatten().lastOrNull()?.id
                    val targetBlocks = InlineDocumentEngine.buildBlocks(
                        content = bodyText,
                        attachments = pageAtts,
                        rangeStart = currentPages[targetPage].startIndex,
                        rangeEnd = currentPages[targetPage].endIndex,
                        precedingAttachmentId = prevAttId,
                    )
                    val targetSeg = InlineDocumentEngine.resolveSegmentForOffset(
                        blocks = targetBlocks,
                        globalOffset = desired.end,
                        preferredSegmentKey = focusKey,
                    )
                    val targetRequester = focusRequesterFor(targetPage, targetSeg.stableKey)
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
            userScrollEnabled = !isChecklistDragActive,
            modifier = Modifier.fillMaxSize(),
        ) { pageIndex ->
            val page: NotePage = pages.getOrElse(pageIndex) { pages.last() }
            val pageAttachments = pageAttachmentBuckets.getOrElse(pageIndex) { emptyList() }
            val precedingAttachmentId = remember(pageAttachmentBuckets, pageIndex) {
                pageAttachmentBuckets.take(pageIndex).flatten().lastOrNull()?.id
            }
            val pageBlocks = remember(bodyText, pageAttachments, page.startIndex, page.endIndex, precedingAttachmentId) {
                InlineDocumentEngine.buildBlocks(
                    content = bodyText,
                    attachments = pageAttachments,
                    rangeStart = page.startIndex,
                    rangeEnd = page.endIndex,
                    precedingAttachmentId = precedingAttachmentId,
                )
            }
            val pageSegments = remember(pageBlocks) {
                pageBlocks.mapNotNull { (it as? InlineDocumentBlock.TextBlock)?.segment }
            }

            val pageScroll = rememberScrollState()
            var pageViewportHeightPx by remember { mutableIntStateOf(0) }
            val pageSegTopPxMap = remember(uiState.noteId, pageIndex) { mutableStateMapOf<String, Float>() }
            val pageSegLayoutMap = remember(uiState.noteId, pageIndex) { mutableStateMapOf<String, TextLayoutResult>() }
            val pageSegValuesMap = remember(uiState.noteId, pageIndex) { mutableStateMapOf<String, TextFieldValue>() }
            val pageAttTopPxMap = remember(uiState.noteId, pageIndex) { mutableStateMapOf<String, Float>() }
            val latestPageBlocks by rememberUpdatedState(pageBlocks)

            // Smoothly scroll this page vertically to reveal a newly added attachment + space below it
            LaunchedEffect(pendingScrollToSegmentNonce, pageIndex) {
                if (pendingScrollToSegmentNonce <= 0 || pagerState.currentPage != pageIndex) return@LaunchedEffect
                val segKey = pendingScrollToSegmentKey ?: return@LaunchedEffect
                withFrameNanos { }
                withFrameNanos { }
                if (pageViewportHeightPx <= 0) return@LaunchedEffect
                val segTop = pageSegTopPxMap[segKey] ?: return@LaunchedEffect
                val attId = segKey.removePrefix("seg_after_").takeIf { it != segKey }
                val attTop = attId?.let { pageAttTopPxMap[it] }
                val occludedBottomPx = imeAboveNavInsets.getBottom(density).toFloat().coerceAtLeast(0f)
                val visibleHeightPx = (pageViewportHeightPx - occludedBottomPx).coerceAtLeast(1f)
                val spaceBelowPx = with(density) { 80.dp.toPx() }
                val desiredBottom = pageContentTopPaddingPx + segTop + spaceBelowPx
                val desiredTop = pageContentTopPaddingPx + (attTop ?: segTop) - pageTopSafeMarginPx
                val currentTop = pageScroll.value.toFloat()
                val currentBottom = currentTop + visibleHeightPx
                val targetScroll = when {
                    desiredBottom > currentBottom -> {
                        val revealBottom = desiredBottom - visibleHeightPx
                        if (attTop != null && revealBottom > desiredTop) desiredTop else revealBottom
                    }
                    desiredTop < currentTop -> desiredTop
                    else -> null
                }
                if (targetScroll != null) {
                    val clamped = targetScroll.roundToInt().coerceIn(0, pageScroll.maxValue)
                    if (clamped != pageScroll.value) {
                        pageScroll.animateScrollTo(
                            value = clamped,
                            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                        )
                    }
                }
            }

            // Scroll vertically inside a scrollable page to reveal an active Find-in-Note match
            LaunchedEffect(activeMatch, pageIndex, pageSegLayoutMap.size) {
                val match = activeMatch ?: return@LaunchedEffect
                if (match.section != FindSection.BODY) return@LaunchedEffect
                val matchPage = NotePaginator.pageIndexForContentOffset(pages, match.start)
                if (matchPage != pageIndex) return@LaunchedEffect
                val targetSeg = InlineDocumentEngine.resolveSegmentForOffset(
                    blocks = latestPageBlocks,
                    globalOffset = match.start,
                )
                val layout = pageSegLayoutMap[targetSeg.stableKey] ?: return@LaunchedEffect
                val segTop = pageSegTopPxMap[targetSeg.stableKey] ?: 0f
                val localOffset = (match.start - targetSeg.rawStart).coerceIn(0, layout.layoutInput.text.length)
                val box = runCatching { layout.getBoundingBox(localOffset) }.getOrNull() ?: return@LaunchedEffect
                val marginPx = with(density) { 64.dp.toPx() }
                val targetY = (pageContentTopPaddingPx + segTop + box.top - marginPx)
                    .roundToInt()
                    .coerceIn(0, pageScroll.maxValue)
                if (targetY != pageScroll.value) {
                    pageScroll.animateScrollTo(targetY)
                }
            }

            // Keep active caret on the current Horizontal page visible above toolbar & keyboard
            LaunchedEffect(pageScroll, imeAboveNavInsets, density, pageIndex) {
                var wasFocused = latestIsBodyFocused
                var lastPageAutoScrollImeLiftPx = imeAboveNavInsets.getBottom(density)
                var lastPageAutoScrollMaxScroll = pageScroll.maxValue
                var lastPageAutoScrollSegKey = latestActiveSegmentKey
                var lastPageAutoScrollTextLength = pageSegValuesMap[latestActiveSegmentKey]?.text?.length ?: 0
                var lastPageAutoScrollSelection = pageSegValuesMap[latestActiveSegmentKey]?.selection ?: TextRange(0)
                snapshotFlow {
                    val segKey = latestActiveSegmentKey
                    val segVal = pageSegValuesMap[segKey]
                    HorizontalCaretScrollState(
                        isFocused = latestIsBodyFocused,
                        currentPage = pagerState.currentPage,
                        activeSegmentKey = segKey,
                        selection = segVal?.selection ?: TextRange(0),
                        textLength = segVal?.text?.length ?: 0,
                        segmentTopPx = pageSegTopPxMap[segKey] ?: 0f,
                        layout = pageSegLayoutMap[segKey],
                        imeLiftPx = imeAboveNavInsets.getBottom(density),
                        viewportHeightPx = pageViewportHeightPx,
                        maxScroll = pageScroll.maxValue,
                    )
                }.distinctUntilChanged().collect { state ->
                    val justGainedFocus = state.isFocused && !wasFocused
                    wasFocused = state.isFocused
                    val textOrSelectionChanged =
                        state.activeSegmentKey != lastPageAutoScrollSegKey ||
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
                        lastPageAutoScrollSegKey = state.activeSegmentKey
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
                    lastPageAutoScrollSegKey = state.activeSegmentKey
                    lastPageAutoScrollTextLength = state.textLength
                    lastPageAutoScrollSelection = state.selection
                    val cursorOffset = state.selection.end.coerceIn(0, layout.layoutInput.text.length)
                    val cursorRect = runCatching { layout.getCursorRect(cursorOffset) }.getOrNull() ?: return@collect

                    val occludedBottomPx = state.imeLiftPx.toFloat().coerceAtLeast(0f)
                    val cursorTopInContent = pageContentTopPaddingPx + state.segmentTopPx + cursorRect.top
                    val cursorBottomInContent = pageContentTopPaddingPx + state.segmentTopPx + cursorRect.bottom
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

            // Subtle vertical scroll edge fades (only active on pages that scroll vertically, e.g. pages with images/audio)
            val pageTopFadeStrength by animateFloatAsState(
                targetValue = if (pageScroll.value > 4) 1f else 0f,
                animationSpec = tween(durationMillis = 160),
                label = "horizontalPageTopFade",
            )
            val pageBottomFadeStrength by animateFloatAsState(
                targetValue = if (pageScroll.canScrollForward) 1f else 0f,
                animationSpec = tween(durationMillis = 160),
                label = "horizontalPageBottomFade",
            )
            val pageTopFadePx = with(density) { 22.dp.toPx() }
            val pageBottomFadePx = with(density) { 28.dp.toPx() }

            Column(modifier = Modifier.fillMaxSize()) {
                // Pinned top header row so `Page X/Y` stays cleanly visible in the top-right corner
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
                                if (page.isFirstPage && uiState.checklistItems.isNotEmpty()) {
                                    controller.handleEmptyCanvasTap()
                                } else {
                                    controller.closeAllToolbarPopovers()
                                    val lastSeg = pageSegments.last()
                                    val endSel = TextRange(lastSeg.displayText.length)
                                    val prevVal = pageSegValuesMap[lastSeg.stableKey]
                                        ?: TextFieldValue(lastSeg.displayText, endSel)
                                    val outcome = controller.handleInlineSegmentEdit(
                                        liveSegment = lastSeg,
                                        previousValue = prevVal,
                                        incomingValue = prevVal.copy(selection = endSel),
                                        isHorizontalPageEdit = true,
                                        horizontalPageIndex = pageIndex,
                                    )
                                    pageSegValuesMap[lastSeg.stableKey] = outcome.fieldValue
                                    runCatching { focusRequesterFor(pageIndex, lastSeg.stableKey).requestFocus() }
                                    keyboardController?.show()
                                }
                            },
                        )
                        .graphicsLayer {
                            compositingStrategy = if (pageTopFadeStrength > 0.01f || pageBottomFadeStrength > 0.01f) {
                                CompositingStrategy.Offscreen
                            } else {
                                CompositingStrategy.Auto
                            }
                        }
                        .drawWithContent {
                            drawContent()
                            if (pageTopFadeStrength > 0.01f) {
                                drawRect(
                                    brush = Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Black.copy(alpha = 1f - pageTopFadeStrength),
                                            Color.Black,
                                        ),
                                        startY = 0f,
                                        endY = pageTopFadePx,
                                    ),
                                    size = Size(size.width, pageTopFadePx),
                                    blendMode = BlendMode.DstIn,
                                )
                            }
                            if (pageBottomFadeStrength > 0.01f) {
                                val visibleBottom = resolveEditorCardVisibleBottomPx(
                                    cardHeightPx = size.height,
                                    imeLiftPx = imeAboveNavInsets.getBottom(this).toFloat(),
                                    cornerRadiusPx = EDITOR_CARD_CORNER_RADIUS_DP.dp.toPx(),
                                )
                                val effectiveFadePx = pageBottomFadePx.coerceAtMost(visibleBottom)
                                if (effectiveFadePx > 0.5f) {
                                    val startY = (visibleBottom - effectiveFadePx).coerceAtLeast(0f)
                                    drawRect(
                                        brush = Brush.verticalGradient(
                                            colors = listOf(
                                                Color.Black,
                                                Color.Black.copy(alpha = 1f - pageBottomFadeStrength),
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
                            .verticalScroll(pageScroll, enabled = !isChecklistDragActive)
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
                                                controller.callbacks.onTitleChange(parts[0])
                                                val overflow = parts.getOrNull(1).orEmpty()
                                                if (overflow.isNotEmpty()) {
                                                    controller.handleOverflowIntoBody(overflow)
                                                } else {
                                                    controller.handleTitleNext()
                                                }
                                            } else {
                                                controller.callbacks.onTitleChange(incoming)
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
                                            onNext = { controller.handleTitleNext() },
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
                        val showPageBodyField = !pageHasChecklist || bodyText.isNotEmpty()
                        if (showPageBodyField) {
                            val pageHasAttachments = pageAttachments.isNotEmpty()
                            val lastSegIdx = pageSegments.lastIndex
                            val singleLineMinHeight = with(density) { (fontSizeSp * 1.5f).sp.toDp() }.coerceAtLeast(24.dp)
                            pageBlocks.forEach { block ->
                                when (block) {
                                    is InlineDocumentBlock.TextBlock -> {
                                        val seg = block.segment
                                        val isFirstSeg = seg.segmentIndex == 0
                                        val isLastSeg = seg.segmentIndex == lastSegIdx
                                        val segMinHeight = when {
                                            !pageHasAttachments -> if (pageHasChecklist) 40.dp else 220.dp
                                            isLastSeg -> singleLineMinHeight
                                            isFirstSeg -> if (seg.displayText.isEmpty()) 16.dp else 24.dp
                                            else -> 28.dp // Tappable gap between adjacent attachments on page
                                        }
                                        val segTopTapPadding = if (!isFirstSeg) 12.dp else 0.dp
                                        val segBottomPadding = if (!isLastSeg) 10.dp else 0.dp
                                        val placeholderText = if (
                                            page.isFirstPage &&
                                            isFirstSeg &&
                                            !pageHasAttachments &&
                                            bodyText.isEmpty()
                                        ) {
                                            "Start writing..."
                                        } else {
                                            null
                                        }
                                        val semanticsLabel = if (!pageHasAttachments) {
                                            "Note body page ${pageIndex + 1}"
                                        } else {
                                            "Note body page ${pageIndex + 1} section ${seg.segmentIndex + 1}"
                                        }
                                        val backspaceHandler: (() -> Unit)? = if (!page.isFirstPage && isFirstSeg) {
                                            { controller.handleHorizontalPageBackspaceAtStart(page) }
                                        } else {
                                            null
                                        }
                                        key(pageIndex, seg.stableKey) {
                                            InlineBodySegmentField(
                                                noteId = uiState.noteId,
                                                segment = seg,
                                                bodySpans = bodySpans,
                                                globalBodySelection = globalBodySelection,
                                                externalContentVersion = uiState.externalContentVersion,
                                                externalSelection = uiState.externalSelection,
                                                segmentSelectionSyncNonce = segmentSelectionSyncNonce,
                                                pendingSelectionOverride = pendingSegmentSelectionOverride,
                                                bodyImeResyncNonce = bodyImeResyncNonce,
                                                hideCursorHandles = hideCursorHandles,
                                                textStyle = pageBodyStyle,
                                                placeholder = placeholderText,
                                                placeholderColor = metaColor.copy(alpha = 0.65f),
                                                minHeight = segMinHeight,
                                                topTapPadding = segTopTapPadding,
                                                bottomPadding = segBottomPadding,
                                                isDark = isDark,
                                                findQuery = findQuery,
                                                activeMatch = activeMatch,
                                                matchHighlightBg = matchHighlightBg,
                                                activeMatchBg = activeMatchBg,
                                                activeMatchText = activeMatchText,
                                                focusRequester = focusRequesterFor(pageIndex, seg.stableKey),
                                                semanticsLabel = semanticsLabel,
                                                onSegmentEdit = { liveSeg, prevVal, incVal ->
                                                    controller.handleInlineSegmentEdit(
                                                        liveSegment = liveSeg,
                                                        previousValue = prevVal,
                                                        incomingValue = incVal,
                                                        isHorizontalPageEdit = true,
                                                        horizontalPageIndex = pageIndex,
                                                    )
                                                },
                                                onFocusChanged = { focused, localSel ->
                                                    controller.onHorizontalSegmentFocusChanged(pageIndex, seg.stableKey, focused, localSel, seg)
                                                },
                                                onTextLayout = { layout ->
                                                    pageSegLayoutMap[seg.stableKey] = layout
                                                },
                                                onTopInParent = { topPx ->
                                                    pageSegTopPxMap[seg.stableKey] = topPx
                                                },
                                                onPendingSelectionConsumed = controller::onPendingSegmentSelectionConsumed,
                                                onLocalValueChanged = { value ->
                                                    pageSegValuesMap[seg.stableKey] = value
                                                },
                                                onBackspaceAtStart = backspaceHandler,
                                            )
                                        }
                                    }
                                    is InlineDocumentBlock.AttachmentBlock -> {
                                        key(pageIndex, block.stableKey) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .onGloballyPositioned { coords ->
                                                        pageAttTopPxMap[block.attachment.id] = coords.positionInParent().y
                                                    },
                                            ) {
                                                InlineAttachmentCard(
                                                    attachment = block.attachment,
                                                    isDark = isDark,
                                                    onOpenMenu = controller::openAttachmentMenu,
                                                )
                                            }
                                        }
                                    }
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
                                isReorderMode = isChecklistReorderMode,
                                hideCursorHandles = hideCursorHandles,
                                focusedItemId = focusedChecklistItemId,
                                pendingFocusItemId = pendingChecklistFocusId,
                                pendingSelectionOverride = pendingChecklistSelectionOverride,
                                focusRequestNonce = checklistFocusRequestNonce,
                                externalChecklistVersion = uiState.externalChecklistVersion,
                                isCompletedExpanded = isCompletedExpanded,
                                onToggleCompletedExpanded = { session.isCompletedExpanded = !session.isCompletedExpanded },
                                onToggleItem = controller::handleToggleChecklistItem,
                                onItemContentChange = controller::handleChecklistItemContentChange,
                                onSelectionChange = controller::handleChecklistSelectionChange,
                                onAddItemAfter = controller::handleAddChecklistItemAfter,
                                onSplitItem = controller::handleSplitChecklistItem,
                                onRemoveItem = controller::handleRemoveChecklistItem,
                                onBackspaceEmptyItem = controller::handleBackspaceEmptyChecklistItem,
                                onBackspaceAtStartNonEmpty = controller::handleBackspaceAtStartNonEmptyChecklistItem,
                                onBeginReorder = { controller.callbacks.onBeginChecklistReorder() },
                                onReorderActiveItem = { from, to -> controller.callbacks.onReorderActiveChecklistItem(from, to) },
                                onReorderCompletedItem = { from, to -> controller.callbacks.onReorderCompletedChecklistItem(from, to) },
                                onFinishReorder = { controller.callbacks.onFinishChecklistReorder() },
                                onDragActiveChanged = { session.isChecklistDragActive = it },
                                onDismissKeyboardForDrag = controller::dismissKeyboardForChecklistDrag,
                                onRowFocused = controller::handleChecklistRowFocused,
                                onRowBlurred = controller::onChecklistRowBlurred,
                                onPendingFocusConsumed = controller::onPendingChecklistFocusConsumed,
                                onPendingSelectionConsumed = controller::onPendingChecklistSelectionConsumed,
                            )
                        }

                        // Pure checklist note on Page 1 with no body text: render attachments cleanly below checklist
                        if (!showPageBodyField && page.isFirstPage && pageAttachments.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(14.dp))
                            NoteAttachmentsSection(
                                attachments = pageAttachments,
                                isDark = isDark,
                                onOpenAttachmentMenu = controller::openAttachmentMenu,
                            )
                        }

                        // Recomposition-free bottom clearance above the lifted note card bottom edge.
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
internal fun EditorCircleAction(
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
