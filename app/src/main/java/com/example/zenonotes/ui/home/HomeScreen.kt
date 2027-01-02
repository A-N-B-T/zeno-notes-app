package com.example.zenonotes.ui.home

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items as staggeredItems
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.zenonotes.R
import com.example.zenonotes.data.auth.AuthUser
import com.example.zenonotes.data.local.NoteEntity
import com.example.zenonotes.data.preferences.NoteSortMode
import com.example.zenonotes.data.preferences.NoteViewMode
import com.example.zenonotes.data.preferences.ThemeMode
import com.example.zenonotes.ui.components.AnimatedIconSwap
import com.example.zenonotes.ui.components.LocalNoteCardDerivedCache
import com.example.zenonotes.ui.components.LocalNoteCardTextMeasurer
import com.example.zenonotes.ui.components.LocalNotePreviewTrimCache
import com.example.zenonotes.ui.components.NoteCard
import com.example.zenonotes.ui.components.NoteCardDerivedCache
import com.example.zenonotes.ui.components.NotePreviewTrimCache
import com.example.zenonotes.ui.components.ScrollEdgeFade
import com.example.zenonotes.ui.components.blockScrollEdgeTouches
import com.example.zenonotes.ui.components.SettingsBubbleMenuOverlay
import com.example.zenonotes.ui.components.TrashOverlay
import com.example.zenonotes.ui.components.UserAvatarCircle
import com.example.zenonotes.ui.components.ZenoConfirmDialog
import com.example.zenonotes.ui.theme.LocalIsDarkTheme
import com.example.zenonotes.ui.theme.ZenoMotion
import com.example.zenonotes.ui.util.LocalSmoothImeController
import com.example.zenonotes.ui.util.NoteFormatters
import com.example.zenonotes.ui.util.SmoothImeController
import com.example.zenonotes.ui.viewmodel.HomeUiState
import java.util.Calendar
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign

private const val LONG_PRESS_TIMEOUT_MS = 350L
private const val SWAP_COOLDOWN_MS = 100L

private data class ActiveDragState(
    val note: NoteEntity,
    val isPinned: Boolean,
    val initialTopLeft: Offset,
    val cardSizePx: IntSize,
    val layoutCalibration: Offset,
)

internal data class VisibleNoteSlot(
    val id: String,
    val rect: Rect,
    val lane: Int,
)

internal data class StaggeredSwapTarget(
    val targetIndex: Int,
    val targetId: String,
    val targetCenter: Offset,
)

internal fun clampDraggedCardTopLeft(
    rawTopLeft: Offset,
    cardHeightPx: Float,
    containerHeightPx: Float,
    headerSafeBottomPx: Float,
    navBottomSafePx: Float,
    liftScaleExtraHalfPx: Float = cardHeightPx * 0.02f,
): Offset {
    val minY = (headerSafeBottomPx + liftScaleExtraHalfPx).coerceAtLeast(0f)
    if (containerHeightPx <= 0f) {
        return rawTopLeft.copy(y = rawTopLeft.y.coerceAtLeast(minY))
    }
    val maxY = (containerHeightPx - navBottomSafePx - cardHeightPx - liftScaleExtraHalfPx)
        .coerceAtLeast(minY)
    return rawTopLeft.copy(y = rawTopLeft.y.coerceIn(minY, maxY))
}

internal fun computeDragAutoScrollPx(
    pointerY: Float,
    unclampedCardTopY: Float,
    unclampedCardBottomY: Float,
    dragDeltaY: Float,
    containerHeightPx: Float,
    headerSafeBottomPx: Float,
    navBottomSafePx: Float,
    topZoneBandPx: Float,
    bottomZoneBandPx: Float,
    dragIntentThresholdPx: Float,
    maxSpeedPxPerSec: Float,
    deltaSec: Float,
): Float {
    if (containerHeightPx <= 0f || deltaSec <= 0f) return 0f
    val clampedDt = deltaSec.coerceIn(0f, 0.05f)

    // Upward auto-scroll begins right below the top header bar so the user never has to drag
    // into "Zeno / X notes" or the status bar to scroll up.
    val topTriggerY = headerSafeBottomPx + topZoneBandPx
    val pointerUpRatio = ((topTriggerY - pointerY) / topZoneBandPx).coerceIn(0f, 1f)
    val cardUpRatio = if (dragDeltaY < -dragIntentThresholdPx) {
        val cardTopTriggerY = headerSafeBottomPx + topZoneBandPx * 0.45f
        ((cardTopTriggerY - unclampedCardTopY) / (topZoneBandPx * 0.85f)).coerceIn(0f, 1f)
    } else {
        0f
    }
    val upStrength = maxOf(pointerUpRatio, cardUpRatio)
    if (upStrength > 0f) {
        val eased = upStrength * (0.35f + 0.65f * upStrength)
        return -maxSpeedPxPerSec * eased * clampedDt
    }

    // Downward auto-scroll activates smoothly near the bottom edge with comfortable padding
    // above the Android system navigation bar.
    val bottomSafeEdgeY = containerHeightPx - navBottomSafePx
    val bottomTriggerY = bottomSafeEdgeY - bottomZoneBandPx
    val pointerDownRatio = ((pointerY - bottomTriggerY) / bottomZoneBandPx).coerceIn(0f, 1f)
    val cardDownRatio = if (dragDeltaY > dragIntentThresholdPx) {
        val cardBottomTriggerY = bottomSafeEdgeY - bottomZoneBandPx * 0.45f
        ((unclampedCardBottomY - cardBottomTriggerY) / (bottomZoneBandPx * 0.85f)).coerceIn(0f, 1f)
    } else {
        0f
    }
    val downStrength = maxOf(pointerDownRatio, cardDownRatio)
    if (downStrength > 0f) {
        val eased = downStrength * (0.35f + 0.65f * downStrength)
        return maxSpeedPxPerSec * eased * clampedDt
    }

    return 0f
}

internal fun staggeredTargetHitRect(rect: Rect, fixedMarginPx: Float): Rect {
    val insetX = fixedMarginPx.coerceAtMost(rect.width * 0.22f)
    val insetY = fixedMarginPx.coerceAtMost(rect.height * 0.22f)
    return Rect(
        left = rect.left + insetX,
        top = rect.top + insetY,
        right = rect.right - insetX,
        bottom = rect.bottom - insetY,
    )
}

internal fun buildLeadingEdgeProbes(
    draggedRect: Rect,
    moveDir: Offset,
    dirThresholdPx: Float,
): List<Offset> {
    val probes = ArrayList<Offset>(2)
    val absX = abs(moveDir.x)
    val absY = abs(moveDir.y)
    if (absY >= dirThresholdPx && absY >= absX * 0.40f) {
        val y = if (moveDir.y < 0f) draggedRect.top else draggedRect.bottom
        probes.add(Offset(draggedRect.center.x, y))
    }
    if (absX >= dirThresholdPx && absX >= absY * 0.40f) {
        val x = if (moveDir.x < 0f) draggedRect.left else draggedRect.right
        probes.add(Offset(x, draggedRect.center.y))
    }
    return probes
}

internal fun findStaggeredSwapTargetIndex(
    draggedId: String,
    fromIndex: Int,
    lockedTargetId: String?,
    pointerPos: Offset,
    leadingProbes: List<Offset>,
    moveDir: Offset,
    dirThresholdPx: Float,
    sectionSlots: List<VisibleNoteSlot>,
    sectionList: List<NoteEntity>,
    fixedMarginPx: Float,
    columns: Int,
): StaggeredSwapTarget? {
    if (fromIndex !in sectionList.indices || sectionSlots.isEmpty()) return null

    val indexById = HashMap<String, Int>(sectionList.size)
    for (i in sectionList.indices) {
        indexById[sectionList[i].id] = i
    }
    val draggedSlot = sectionSlots.firstOrNull { it.id == draggedId }
    val moveMag = moveDir.getDistance()

    fun isDirectionallyAllowed(candidate: VisibleNoteSlot): Boolean {
        if (draggedSlot == null || candidate.lane != draggedSlot.lane) return true
        if (moveMag < dirThresholdPx) return true
        val isCandidateAbove = candidate.rect.center.y < draggedSlot.rect.center.y
        val isCandidateBelow = candidate.rect.center.y > draggedSlot.rect.center.y
        if (isCandidateAbove && moveDir.y > dirThresholdPx) {
            return false
        }
        if (isCandidateBelow && moveDir.y < -dirThresholdPx) {
            return false
        }
        return true
    }

    // 1. Active finger/pointer inside any unlocked neighbor's fixed-margin hit-box
    var hitSlot: VisibleNoteSlot? = null
    for (slot in sectionSlots) {
        if (slot.id == draggedId || slot.id == lockedTargetId) continue
        if (!isDirectionallyAllowed(slot)) continue
        val hitRect = staggeredTargetHitRect(slot.rect, fixedMarginPx)
        if (hitRect.contains(pointerPos)) {
            hitSlot = slot
            break
        }
    }

    // 2. Dragged card's directional leading edge entering any unlocked neighbor's hit-box
    if (hitSlot == null && leadingProbes.isNotEmpty()) {
        for (probe in leadingProbes) {
            for (slot in sectionSlots) {
                if (slot.id == draggedId || slot.id == lockedTargetId) continue
                if (!isDirectionallyAllowed(slot)) continue
                val hitRect = staggeredTargetHitRect(slot.rect, fixedMarginPx)
                if (hitRect.contains(probe)) {
                    hitSlot = slot
                    break
                }
            }
            if (hitSlot != null) break
        }
    }

    if (hitSlot != null) {
        val toIndex = indexById[hitSlot.id] ?: return null
        if (toIndex != fromIndex) {
            return StaggeredSwapTarget(
                targetIndex = toIndex,
                targetId = hitSlot.id,
                targetCenter = hitSlot.rect.center,
            )
        }
        return null
    }

    // 3. Empty gap at the bottom of a shorter column -> move cleanly to the end of that column/section
    if (columns >= 2) {
        val maxVisibleSectionIndex = sectionSlots.maxOfOrNull { indexById[it.id] ?: -1 } ?: -1
        if (maxVisibleSectionIndex >= 0 && fromIndex != maxVisibleSectionIndex) {
            var sectionBottom = Float.NEGATIVE_INFINITY
            val laneMinX = FloatArray(columns) { Float.POSITIVE_INFINITY }
            val laneMaxX = FloatArray(columns) { Float.NEGATIVE_INFINITY }
            val laneOtherBottom = FloatArray(columns) { Float.NEGATIVE_INFINITY }

            for (slot in sectionSlots) {
                val lane = slot.lane
                if (lane !in 0 until columns) continue
                if (slot.rect.bottom > sectionBottom) sectionBottom = slot.rect.bottom
                if (slot.rect.left < laneMinX[lane]) laneMinX[lane] = slot.rect.left
                if (slot.rect.right > laneMaxX[lane]) laneMaxX[lane] = slot.rect.right
                if (slot.id != draggedId && slot.rect.bottom > laneOtherBottom[lane]) {
                    laneOtherBottom[lane] = slot.rect.bottom
                }
            }

            val targetLane = (0 until columns).firstOrNull { lane ->
                laneMinX[lane] <= laneMaxX[lane] &&
                    pointerPos.x >= laneMinX[lane] &&
                    pointerPos.x <= laneMaxX[lane]
            }

            if (targetLane != null) {
                val laneBottom = laneOtherBottom[targetLane]
                val isLastSectionItemVisible = maxVisibleSectionIndex == sectionList.lastIndex
                val isInShorterColumnGap = laneBottom > Float.NEGATIVE_INFINITY &&
                    pointerPos.y > laneBottom + fixedMarginPx &&
                    (pointerPos.y <= sectionBottom + fixedMarginPx * 2f || isLastSectionItemVisible)

                if (isInShorterColumnGap) {
                    val endNote = sectionList[maxVisibleSectionIndex]
                    if (endNote.id != lockedTargetId) {
                        return StaggeredSwapTarget(
                            targetIndex = maxVisibleSectionIndex,
                            targetId = endNote.id,
                            targetCenter = pointerPos,
                        )
                    }
                }
            }
        }
    }

    return null
}

private class DragLayoutTracker {
    var containerCoords: LayoutCoordinates? = null
    val cardBoundsInContainer = HashMap<String, Rect>()
}

private data class HomeScrollSnapshot(
    val canScrollBackward: Boolean,
    val canScrollForward: Boolean,
    val isScrollInProgress: Boolean,
    val isSuppressed: Boolean,
)

private fun isNoteItemKey(key: Any): Boolean {
    val str = key as? String ?: return false
    return !str.startsWith("section_header_") && !str.startsWith("date_bucket_")
}

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onNoteClick: (String) -> Unit,
    onCreateNote: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onClearSearch: () -> Unit,
    onCycleViewMode: () -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectAccentColor: (Long?) -> Unit,
    onAddRecentCustomColor: (Long) -> Unit = {},
    onSelectSort: (NoteSortMode, Boolean) -> Unit,
    onToggleGroupByDate: (Boolean) -> Unit,
    onSignInWithGoogle: () -> Unit,
    onSignOut: () -> Unit,
    onSyncNow: () -> Unit,
    onToggleAutoSync: (Boolean) -> Unit,
    onToggleSelection: (String) -> Unit,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    onDeleteSelected: () -> Unit,
    onSwipeDeleteNote: (NoteEntity) -> Unit,
    onTogglePinSelected: () -> Unit,
    onPersistReorder: (List<NoteEntity>, List<NoteEntity>) -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onRestoreFromTrash: (NoteEntity) -> Unit,
    onPermanentlyDeleteFromTrash: (String) -> Unit,
    onEmptyTrash: () -> Unit,
    isToastVisible: Boolean = false,
    isEditorVisible: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Live periodic ticker so relative timestamps ("Just now", "Xm ago") stay fresh on Home
    // and match identically between settled note cards and lifted drag-overlay cards.
    var liveNowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            liveNowMillis = System.currentTimeMillis()
        }
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                liveNowMillis = System.currentTimeMillis()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var menuExpanded by remember { mutableStateOf(false) }
    var showTrashOverlay by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    // Synchronous local TextFieldState for Home Search so async ViewModel filtering never
    // overwrites active IME composition or drops/transposes fast keystrokes.
    val searchTextFieldState = rememberTextFieldState(initialText = uiState.searchQuery)
    val localSearchQuery = searchTextFieldState.text.toString()

    LaunchedEffect(searchTextFieldState) {
        snapshotFlow { searchTextFieldState.text.toString() }
            .distinctUntilChanged()
            .collect { query ->
                onSearchQueryChange(query)
            }
    }

    fun clearSearch(dismissKeyboard: Boolean) {
        searchTextFieldState.clearText()
        onClearSearch()
        if (dismissKeyboard) {
            focusManager.clearFocus()
        }
    }

    // Layered BackHandler: close trash -> close menu -> clear selection -> clear search
    BackHandler(
        enabled = showTrashOverlay ||
            menuExpanded ||
            uiState.isSelectionMode ||
            localSearchQuery.isNotEmpty() ||
            uiState.searchQuery.isNotEmpty(),
    ) {
        when {
            showTrashOverlay -> showTrashOverlay = false
            menuExpanded -> menuExpanded = false
            uiState.isSelectionMode -> onClearSelection()
            localSearchQuery.isNotEmpty() || uiState.searchQuery.isNotEmpty() -> {
                clearSearch(dismissKeyboard = true)
            }
        }
    }

    val staggeredGridState = rememberLazyStaggeredGridState()
    val uniformGridState = rememberLazyGridState()
    val listGridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()

    val viewMode = uiState.preferences.viewMode
    val isStaggeredMode = viewMode == NoteViewMode.ADAPTIVE

    // Non-observable coordinate tracker so onGloballyPositioned never causes recomposition
    val layoutTracker = remember { DragLayoutTracker() }
    var previousViewMode by remember { mutableStateOf(viewMode) }
    LaunchedEffect(viewMode) {
        layoutTracker.cardBoundsInContainer.clear()
        val prev = previousViewMode
        if (prev != viewMode) {
            previousViewMode = viewMode
            val savedIndex = when (prev) {
                NoteViewMode.ADAPTIVE -> staggeredGridState.firstVisibleItemIndex
                NoteViewMode.GRID -> uniformGridState.firstVisibleItemIndex
                NoteViewMode.LIST -> listGridState.firstVisibleItemIndex
            }
            when (viewMode) {
                NoteViewMode.ADAPTIVE -> staggeredGridState.scrollToItem(savedIndex, 0)
                NoteViewMode.GRID -> uniformGridState.scrollToItem(savedIndex, 0)
                NoteViewMode.LIST -> listGridState.scrollToItem(savedIndex, 0)
            }
        }
    }

    // Top-level drag overlay & optimistic order-hold state
    var activeDrag by remember { mutableStateOf<ActiveDragState?>(null) }
    var isDragActive by remember { mutableStateOf(false) }
    var dragTotalOffset by remember { mutableStateOf(Offset.Zero) }
    var dragPointerY by remember { mutableFloatStateOf(0f) }
    var lastSwapTimestamp by remember { mutableLongStateOf(0L) }
    var isSettlingDrop by remember { mutableStateOf(false) }
    var settleDisplayOffset by remember { mutableStateOf<Offset?>(null) }

    var workingPinned by remember { mutableStateOf<List<NoteEntity>?>(null) }
    var workingRegular by remember { mutableStateOf<List<NoteEntity>?>(null) }
    var pendingCommitOrder by remember { mutableStateOf<List<String>?>(null) }
    var pendingCommitToken by remember { mutableStateOf<Long?>(null) }

    // Hold optimistic local order after drop until Room emits matching order in MANUAL mode
    LaunchedEffect(
        uiState.pinnedNotes,
        uiState.regularNotes,
        uiState.preferences.sortMode,
        activeDrag,
        pendingCommitOrder,
    ) {
        val expected = pendingCommitOrder
        if (activeDrag == null && expected != null) {
            val emittedIds = (uiState.pinnedNotes + uiState.regularNotes).map { it.id }
            val orderMatches = emittedIds == expected && uiState.preferences.sortMode == NoteSortMode.MANUAL
            val countChanged = emittedIds.size != expected.size
            if (orderMatches || countChanged) {
                workingPinned = null
                workingRegular = null
                pendingCommitOrder = null
                pendingCommitToken = null
            }
        }
    }

    // Fallback timeout so optimistic order can never stall indefinitely
    LaunchedEffect(pendingCommitToken) {
        val token = pendingCommitToken ?: return@LaunchedEffect
        delay(1_800L)
        if (activeDrag == null && pendingCommitToken == token) {
            workingPinned = null
            workingRegular = null
            pendingCommitOrder = null
            pendingCommitToken = null
        }
    }

    // Suppress staggered-grid placement animations ONLY while actively scrolling (so staggered
    // lane recalculations during passive scroll never fly cards across columns), and re-arm on
    // the next stationary frame so LazyLayoutItemAnimator's keyToItemInfoMap is always pre-warmed
    // before any swipe-delete, multi-select delete, restore, pin, or reorder mutation arrives.
    var isStaggeredScrollSettled by remember { mutableStateOf(true) }
    LaunchedEffect(staggeredGridState) {
        snapshotFlow { staggeredGridState.isScrollInProgress }
            .distinctUntilChanged()
            .collect { scrolling ->
                if (scrolling) {
                    isStaggeredScrollSettled = false
                } else {
                    withFrameNanos { }
                    isStaggeredScrollSettled = true
                }
            }
    }
    val isStaggeredReordering = isDragActive || pendingCommitOrder != null
    val allowStaggeredPlacement by remember(isStaggeredReordering) {
        derivedStateOf {
            isStaggeredReordering || (isStaggeredScrollSettled && !staggeredGridState.isScrollInProgress)
        }
    }

    val displayedPinned = workingPinned ?: uiState.pinnedNotes
    val displayedRegular = workingRegular ?: uiState.regularNotes

    val latestPinned by rememberUpdatedState(displayedPinned)
    val latestRegular by rememberUpdatedState(displayedRegular)
    val latestSelectionMode by rememberUpdatedState(uiState.isSelectionMode)
    val latestSearchQuery by rememberUpdatedState(localSearchQuery.ifEmpty { uiState.searchQuery })
    val latestSortMode by rememberUpdatedState(uiState.preferences.sortMode)
    val latestIsStaggered by rememberUpdatedState(isStaggeredMode)
    val latestViewMode by rememberUpdatedState(viewMode)
    val latestMenuExpanded by rememberUpdatedState(menuExpanded)
    val latestShowTrashOverlay by rememberUpdatedState(showTrashOverlay)
    val latestOnToggleSelection by rememberUpdatedState(onToggleSelection)
    val latestOnPersistReorder by rememberUpdatedState(onPersistReorder)

    fun activeNonStaggeredGridState() =
        if (latestViewMode == NoteViewMode.LIST) listGridState else uniformGridState

    val contentStartPaddingPx = with(density) { 16.dp.toPx() }

    fun rawVisibleNoteRects(): Map<String, Rect> {
        val result = HashMap<String, Rect>()
        if (latestIsStaggered) {
            for (info in staggeredGridState.layoutInfo.visibleItemsInfo) {
                if (!isNoteItemKey(info.key)) continue
                val key = info.key as String
                result[key] = Rect(
                    left = info.offset.x.toFloat(),
                    top = info.offset.y.toFloat(),
                    right = (info.offset.x + info.size.width).toFloat(),
                    bottom = (info.offset.y + info.size.height).toFloat(),
                )
            }
        } else {
            for (info in activeNonStaggeredGridState().layoutInfo.visibleItemsInfo) {
                if (!isNoteItemKey(info.key)) continue
                val key = info.key as String
                result[key] = Rect(
                    left = info.offset.x.toFloat(),
                    top = info.offset.y.toFloat(),
                    right = (info.offset.x + info.size.width).toFloat(),
                    bottom = (info.offset.y + info.size.height).toFloat(),
                )
            }
        }
        return result
    }

    fun defaultLayoutCalibration(): Offset {
        val beforePadding = if (latestIsStaggered) {
            staggeredGridState.layoutInfo.beforeContentPadding.toFloat()
        } else {
            activeNonStaggeredGridState().layoutInfo.beforeContentPadding.toFloat()
        }
        return Offset(contentStartPaddingPx, beforePadding)
    }

    fun visibleNoteSlotRects(calibration: Offset? = null): Map<String, Rect> {
        val delta = calibration ?: defaultLayoutCalibration()
        val raw = rawVisibleNoteRects()
        if (raw.isEmpty()) return raw
        val translated = HashMap<String, Rect>(raw.size)
        for ((id, rect) in raw) {
            translated[id] = rect.translate(delta)
        }
        return translated
    }

    fun visibleNoteSlots(calibration: Offset? = null): List<VisibleNoteSlot> {
        val delta = calibration ?: defaultLayoutCalibration()
        if (latestIsStaggered) {
            val infos = staggeredGridState.layoutInfo.visibleItemsInfo
            if (infos.isEmpty()) return emptyList()
            val result = ArrayList<VisibleNoteSlot>(infos.size)
            for (info in infos) {
                if (!isNoteItemKey(info.key)) continue
                val key = info.key as String
                val rect = Rect(
                    left = info.offset.x.toFloat(),
                    top = info.offset.y.toFloat(),
                    right = (info.offset.x + info.size.width).toFloat(),
                    bottom = (info.offset.y + info.size.height).toFloat(),
                ).translate(delta)
                result.add(VisibleNoteSlot(id = key, rect = rect, lane = info.lane))
            }
            return result
        } else {
            val infos = activeNonStaggeredGridState().layoutInfo.visibleItemsInfo
            if (infos.isEmpty()) return emptyList()
            val result = ArrayList<VisibleNoteSlot>(infos.size)
            for (info in infos) {
                if (!isNoteItemKey(info.key)) continue
                val key = info.key as String
                val rect = Rect(
                    left = info.offset.x.toFloat(),
                    top = info.offset.y.toFloat(),
                    right = (info.offset.x + info.size.width).toFloat(),
                    bottom = (info.offset.y + info.size.height).toFloat(),
                ).translate(delta)
                result.add(VisibleNoteSlot(id = key, rect = rect, lane = info.column))
            }
            return result
        }
    }

    val statusTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val imeInsets = WindowInsets.ime
    val navInsets = WindowInsets.navigationBars
    val smoothImeController = LocalSmoothImeController.current
    var isSearchFocused by remember { mutableStateOf(false) }
    var homeOwnsIme by remember { mutableStateOf(false) }
    val latestIsEditorVisible by rememberUpdatedState(isEditorVisible)
    val latestIsSearchFocused by rememberUpdatedState(isSearchFocused)
    val latestHomeOwnsIme by rememberUpdatedState(homeOwnsIme)
    // Short-circuit IME reads while the Editor is visible or Home doesn't own the keyboard so
    // opening/closing the Editor keyboard never recomposes HomeScreen on the UI thread.
    val isImeOpen by remember(imeInsets, density) {
        derivedStateOf {
            !latestIsEditorVisible &&
                (latestHomeOwnsIme || latestIsSearchFocused) &&
                imeInsets.getBottom(density) > 0
        }
    }
    val hasActiveSearchQuery = localSearchQuery.isNotEmpty()
    val isHomeDrivingIme = !isEditorVisible && (homeOwnsIme || isSearchFocused)
    val isReorderingNotes = !uiState.isSelectionMode && isDragActive && !isSettlingDrop
    val isTopBarHidden = shouldHideHomeTopBar(
        isSelectionMode = uiState.isSelectionMode,
        hasActiveSearchQuery = hasActiveSearchQuery,
        isSearchFocused = isSearchFocused,
        isImeOpen = isImeOpen,
        isImeHiding = !isEditorVisible && smoothImeController?.isImeHiding == true,
        isDragActive = isDragActive,
        isSettlingDrop = isSettlingDrop,
    )
    // Close the settings bubble menu cleanly if the user enters Search Mode or starts reordering
    LaunchedEffect(isTopBarHidden) {
        if (isTopBarHidden && menuExpanded) {
            menuExpanded = false
        }
    }
    // Pinned search hide animator:
    // - On API 30+ with a soft keyboard and empty query, live WindowInsets.ime drives the top bar
    //   and feed lift 1:1 in exact lockstep with the rising/falling keyboard.
    // - When a search query is non-empty (browsing results after keyboard close), or on hardware/
    //   floating keyboards & API < 30, this Animatable smoothly holds and glides with butter easing.
    val pinnedSearchHideAnim = remember { Animatable(if (hasActiveSearchQuery && !uiState.isSelectionMode) 1f else 0f) }
    val latestIsImeOpenForHeader by rememberUpdatedState(isImeOpen)
    val latestIsSearchFocusedForHeader by rememberUpdatedState(isSearchFocused)
    val latestHasActiveSearchQuery by rememberUpdatedState(hasActiveSearchQuery)
    val latestIsSelectionModeForHeader by rememberUpdatedState(uiState.isSelectionMode)
    LaunchedEffect(hasActiveSearchQuery, uiState.isSelectionMode, isSearchFocused, isImeOpen, isEditorVisible) {
        if (isEditorVisible) return@LaunchedEffect
        if (uiState.isSelectionMode) {
            if (pinnedSearchHideAnim.value > 0f) {
                pinnedSearchHideAnim.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(
                        durationMillis = HOME_TOP_BAR_HIDE_DURATION_MS,
                        easing = HOME_TOP_BAR_BUTTER_EASING,
                    ),
                )
            }
            return@LaunchedEffect
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            val target = if (hasActiveSearchQuery || isSearchFocused || isImeOpen) 1f else 0f
            pinnedSearchHideAnim.animateTo(
                targetValue = target,
                animationSpec = tween(
                    durationMillis = if (target > 0.5f) HOME_TOP_BAR_HIDE_DURATION_MS else HOME_TOP_BAR_SHOW_DURATION_MS,
                    easing = HOME_TOP_BAR_BUTTER_EASING,
                ),
            )
            return@LaunchedEffect
        }
        when {
            hasActiveSearchQuery -> {
                if (isImeOpen) {
                    // Keyboard is already at/approaching 1.0f; snap silently under it so closing
                    // the keyboard keeps Search results cleanly tucked with zero visual seam.
                    pinnedSearchHideAnim.snapTo(1f)
                } else {
                    pinnedSearchHideAnim.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(
                            durationMillis = HOME_TOP_BAR_HIDE_DURATION_MS,
                            easing = HOME_TOP_BAR_BUTTER_EASING,
                        ),
                    )
                }
            }
            isImeOpen -> {
                // Soft keyboard insets drive 1:1 sync directly while query is empty.
                if (pinnedSearchHideAnim.value != 0f) {
                    pinnedSearchHideAnim.snapTo(0f)
                }
            }
            isSearchFocused -> {
                // Hardware/floating keyboard fallback after grace window
                delay(240L)
                if (
                    !latestIsSelectionModeForHeader &&
                    !latestHasActiveSearchQuery &&
                    latestIsSearchFocusedForHeader &&
                    !latestIsImeOpenForHeader &&
                    smoothImeController?.isImeAnimating != true
                ) {
                    pinnedSearchHideAnim.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(
                            durationMillis = HOME_TOP_BAR_HIDE_DURATION_MS,
                            easing = HOME_TOP_BAR_BUTTER_EASING,
                        ),
                    )
                }
            }
            else -> {
                if (pinnedSearchHideAnim.value > 0f) {
                    pinnedSearchHideAnim.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(
                            durationMillis = HOME_TOP_BAR_SHOW_DURATION_MS,
                            easing = HOME_TOP_BAR_BUTTER_EASING,
                        ),
                    )
                }
            }
        }
    }

    // Separate buttery reorder top-bar hide state (never delegated -> zero HomeScreen recomposition).
    val reorderTopBarHideState: State<Float> = animateFloatAsState(
        targetValue = if (isReorderingNotes) 1f else 0f,
        animationSpec = if (isReorderingNotes) {
            tween(durationMillis = HOME_TOP_BAR_HIDE_DURATION_MS, easing = HOME_TOP_BAR_BUTTER_EASING)
        } else {
            tween(durationMillis = HOME_TOP_BAR_SHOW_DURATION_MS, easing = HOME_TOP_BAR_BUTTER_EASING)
        },
        label = "reorderTopBarHideProgress",
    )

    fun readLiveHomeImeProgress(drawDensity: Density): Float {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R || !isHomeDrivingIme || uiState.isSelectionMode) {
            return 0f
        }
        return computeImeDockLiftProgress(
            currentImeBottomPx = imeInsets.getBottom(drawDensity),
            navBottomPx = navInsets.getBottom(drawDensity),
            targetImeBottomPx = smoothImeController?.imeTargetHeightPx ?: 0,
            isImeResizingWhileOpen = smoothImeController?.isImeResizingWhileOpen == true,
        )
    }

    val searchFeedShiftMaxPx = with(density) { HOME_TOP_BAR_SEARCH_FEED_SHIFT_DP.toPx() }
    val searchFeedShiftExtraHeightPx = with(density) { HOME_TOP_BAR_SEARCH_FEED_SHIFT_DP.roundToPx() }
    LaunchedEffect(isSearchFocused, isEditorVisible, isImeOpen) {
        when {
            isEditorVisible -> homeOwnsIme = false
            isSearchFocused -> homeOwnsIme = true
            !isImeOpen -> homeOwnsIme = false
        }
    }
    // Clear Search focus as soon as the keyboard finishes dismissing so no blinking cursor
    // remains in the Search bar when the keyboard is closed.
    var searchSawImeOpen by remember { mutableStateOf(false) }
    LaunchedEffect(isSearchFocused, isImeOpen, isEditorVisible) {
        if (!isSearchFocused || isEditorVisible) {
            searchSawImeOpen = false
        } else if (isImeOpen) {
            searchSawImeOpen = true
        } else if (searchSawImeOpen) {
            searchSawImeOpen = false
            focusManager.clearFocus(force = true)
        }
    }
    // Only lift Home's floating search dock when Home Search actually owns the keyboard, and
    // track live `WindowInsets.ime` 1:1 so it moves along with the keyboard both up and down.
    val bottomImeInsets = if ((homeOwnsIme || isSearchFocused) && !isEditorVisible) {
        navInsets.union(imeInsets)
    } else {
        navInsets
    }
    val headerContentHeight = 76.dp
    val bottomDockClearance = 116.dp

    // Measured bottom edge of the top "Zeno" header bar and top edge of the bottom Search/Create
    // dock (+ breathing cushion) so dragged cards stay strictly between both bars across every
    // density/cutout without hiding the bottom dock or glitching through it.
    var containerHeightPx by remember { mutableFloatStateOf(0f) }
    var measuredHeaderContentBottomPx by remember { mutableFloatStateOf(0f) }
    var measuredBottomDockTopPx by remember { mutableFloatStateOf(0f) }
    val fallbackHeaderSafeBottomPx = with(density) { (statusTopPadding + 74.dp).toPx() }
    val statusOnlyHeaderSafeBottomPx = with(density) { (statusTopPadding + 14.dp).toPx() }
    val restingHeaderSafeBottomPx = if (measuredHeaderContentBottomPx > 0f) {
        measuredHeaderContentBottomPx + with(density) { 14.dp.toPx() }
    } else {
        fallbackHeaderSafeBottomPx
    }
    // While actively reordering notes the top bar glides away, opening the full space right
    // below the status bar for smooth card movement and upward auto-scrolling.
    val headerSafeBottomPx = if (isDragActive && !isSettlingDrop) {
        statusOnlyHeaderSafeBottomPx
    } else {
        restingHeaderSafeBottomPx
    }
    val fallbackBottomDockSafePx = with(density) { (navBottomPadding + 88.dp).toPx() }
    val bottomDockSafePx = if (containerHeightPx > 0f && measuredBottomDockTopPx > 0f) {
        (containerHeightPx - measuredBottomDockTopPx).coerceAtLeast(0f) + with(density) { 14.dp.toPx() }
    } else {
        fallbackBottomDockSafePx
    }
    val latestHeaderSafeBottomPx by rememberUpdatedState(headerSafeBottomPx)
    val latestBottomDockSafePx by rememberUpdatedState(bottomDockSafePx)

    fun clampedDragTopLeft(drag: ActiveDragState, offset: Offset): Offset =
        clampDraggedCardTopLeft(
            rawTopLeft = drag.initialTopLeft + offset,
            cardHeightPx = drag.cardSizePx.height.toFloat(),
            containerHeightPx = layoutTracker.containerCoords?.size?.height?.toFloat() ?: 0f,
            headerSafeBottomPx = latestHeaderSafeBottomPx,
            navBottomSafePx = latestBottomDockSafePx,
        )

    // Smooth 120 Hz frame-synchronized edge auto-scroll during active drag
    LaunchedEffect(activeDrag?.note?.id, isDragActive, isSettlingDrop) {
        if (activeDrag == null || !isDragActive || isSettlingDrop) return@LaunchedEffect
        val topZoneBandPx = with(density) { 92.dp.toPx() }
        val bottomZoneBandPx = with(density) { 96.dp.toPx() }
        val dragIntentThresholdPx = with(density) { 8.dp.toPx() }
        val maxSpeedPxPerSec = with(density) { 780.dp.toPx() }
        var lastFrameNanos = withFrameNanos { it }
        while (activeDrag != null && isDragActive && !isSettlingDrop) {
            val frameNanos = withFrameNanos { it }
            val deltaSec = ((frameNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
            lastFrameNanos = frameNanos
            val dragSnapshot = activeDrag ?: break
            val containerHeight = layoutTracker.containerCoords?.size?.height?.toFloat() ?: 0f
            if (containerHeight > 0f && deltaSec > 0f) {
                val unclampedTopY = dragSnapshot.initialTopLeft.y + dragTotalOffset.y
                val unclampedBottomY = unclampedTopY + dragSnapshot.cardSizePx.height
                val scrollAmount = computeDragAutoScrollPx(
                    pointerY = dragPointerY,
                    unclampedCardTopY = unclampedTopY,
                    unclampedCardBottomY = unclampedBottomY,
                    dragDeltaY = dragTotalOffset.y,
                    containerHeightPx = containerHeight,
                    headerSafeBottomPx = latestHeaderSafeBottomPx,
                    navBottomSafePx = latestBottomDockSafePx,
                    topZoneBandPx = topZoneBandPx,
                    bottomZoneBandPx = bottomZoneBandPx,
                    dragIntentThresholdPx = dragIntentThresholdPx,
                    maxSpeedPxPerSec = maxSpeedPxPerSec,
                    deltaSec = deltaSec,
                )
                if (scrollAmount != 0f) {
                    if (latestIsStaggered) {
                        staggeredGridState.scrollBy(scrollAmount)
                    } else {
                        activeNonStaggeredGridState().scrollBy(scrollAmount)
                    }
                }
            }
        }
    }

    fun activeScrollBounds(): Pair<Boolean, Boolean> = when (latestViewMode) {
        NoteViewMode.ADAPTIVE -> staggeredGridState.canScrollBackward to staggeredGridState.canScrollForward
        NoteViewMode.GRID -> uniformGridState.canScrollBackward to uniformGridState.canScrollForward
        NoteViewMode.LIST -> listGridState.canScrollBackward to listGridState.canScrollForward
    }

    val scrollDeadzonePx = with(density) { 12.dp.toPx().coerceIn(24f, 36f) }
    val scrollJumpController = remember(scrollDeadzonePx) {
        HomeScrollJumpController(
            deadzonePx = scrollDeadzonePx,
            scrollBoundsProvider = { activeScrollBounds() },
        )
    }
    var scrollJumpJob by remember { mutableStateOf<Job?>(null) }

    val isScrollJumpSuppressed = uiState.isSelectionMode ||
        activeDrag != null ||
        isDragActive ||
        isSettlingDrop ||
        isImeOpen ||
        uiState.pendingUndo != null ||
        isToastVisible ||
        menuExpanded ||
        showTrashOverlay ||
        showDeleteConfirm
    val latestScrollJumpSuppressed by rememberUpdatedState(isScrollJumpSuppressed)

    LaunchedEffect(viewMode) {
        scrollJumpJob?.cancel()
        scrollJumpJob = null
        scrollJumpController.onViewModeChanged()
        snapshotFlow {
            val canBack: Boolean
            val canFwd: Boolean
            val scrolling: Boolean
            when (viewMode) {
                NoteViewMode.ADAPTIVE -> {
                    canBack = staggeredGridState.canScrollBackward
                    canFwd = staggeredGridState.canScrollForward
                    scrolling = staggeredGridState.isScrollInProgress
                }
                NoteViewMode.GRID -> {
                    canBack = uniformGridState.canScrollBackward
                    canFwd = uniformGridState.canScrollForward
                    scrolling = uniformGridState.isScrollInProgress
                }
                NoteViewMode.LIST -> {
                    canBack = listGridState.canScrollBackward
                    canFwd = listGridState.canScrollForward
                    scrolling = listGridState.isScrollInProgress
                }
            }
            HomeScrollSnapshot(
                canScrollBackward = canBack,
                canScrollForward = canFwd,
                isScrollInProgress = scrolling,
                isSuppressed = latestScrollJumpSuppressed,
            )
        }.distinctUntilChanged().collect { snap ->
            scrollJumpController.updateEnvironment(
                canScrollBackward = snap.canScrollBackward,
                canScrollForward = snap.canScrollForward,
                isScrollInProgress = snap.isScrollInProgress,
                isSuppressed = snap.isSuppressed,
            )
        }
    }

    LaunchedEffect(isScrollJumpSuppressed) {
        if (isScrollJumpSuppressed) {
            scrollJumpJob?.cancel()
            scrollJumpJob = null
        }
    }

    // Reset all layout scroll states to (0, 0) whenever search filtering changes or clears so
    // LazyGrid key-anchoring never jams the Pinned header or first note underneath the top bar.
    var lastHandledSearchQuery by remember { mutableStateOf(uiState.searchQuery) }
    LaunchedEffect(
        uiState.searchQuery,
        displayedPinned.size,
        displayedRegular.size,
    ) {
        val emittedQuery = uiState.searchQuery
        if (emittedQuery != lastHandledSearchQuery) {
            if (emittedQuery.isEmpty() && displayedPinned.isEmpty() && displayedRegular.isEmpty()) {
                return@LaunchedEffect
            }
            lastHandledSearchQuery = emittedQuery
            staggeredGridState.scrollToItem(0, 0)
            uniformGridState.scrollToItem(0, 0)
            listGridState.scrollToItem(0, 0)
            withFrameNanos { }
            staggeredGridState.scrollToItem(0, 0)
            uniformGridState.scrollToItem(0, 0)
            listGridState.scrollToItem(0, 0)
        }
    }

    // Also guarantee clean top-padding scroll alignment once the keyboard finishes dismissing after Search.
    var hadSearchWithIme by remember { mutableStateOf(false) }
    LaunchedEffect(isImeOpen, uiState.searchQuery, localSearchQuery) {
        if (isImeOpen && (localSearchQuery.isNotEmpty() || uiState.searchQuery.isNotEmpty())) {
            hadSearchWithIme = true
        } else if (!isImeOpen && hadSearchWithIme && localSearchQuery.isEmpty() && uiState.searchQuery.isEmpty()) {
            hadSearchWithIme = false
            staggeredGridState.scrollToItem(0, 0)
            uniformGridState.scrollToItem(0, 0)
            listGridState.scrollToItem(0, 0)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.surface)
            .onGloballyPositioned {
                layoutTracker.containerCoords = it
                containerHeightPx = it.size.height.toFloat()
            },
    ) {
        if (!uiState.isLoading && displayedPinned.isEmpty() && displayedRegular.isEmpty()) {
            EmptyNotesState(
                isSearchActive = uiState.searchQuery.isNotBlank(),
                searchQuery = uiState.searchQuery,
                onClearSearch = { clearSearch(dismissKeyboard = true) },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 32.dp),
            )
        } else {
            val dragThresholdPx = with(density) { 6.dp.toPx() }
            val touchSlopPx = with(density) { 14.dp.toPx() }
            val swapEdgeMarginPx = with(density) { 14.dp.toPx() }
            val swapMinMovePx = with(density) { 6.dp.toPx() }
            val swapReversalUnlockPx = with(density) { 20.dp.toPx() }
            val dirThresholdPx = with(density) { 1.5.dp.toPx() }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(scrollJumpController.nestedScrollConnection)
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            if (latestMenuExpanded || latestShowTrashOverlay || (isSettlingDrop && isDragActive)) {
                                return@awaitEachGesture
                            }
                            val downPos = down.position
                            val pointerId = down.id

                            // Wait for long press without breaking normal taps, scrolling, or swipe-to-delete
                            var movedEarly = false
                            var liftedEarly = false
                            withTimeoutOrNull(LONG_PRESS_TIMEOUT_MS) {
                                while (true) {
                                    val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                                    val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                    if (change.changedToUpIgnoreConsumed()) {
                                        liftedEarly = true
                                        break
                                    }
                                    if ((change.position - downPos).getDistance() > touchSlopPx) {
                                        movedEarly = true
                                        break
                                    }
                                }
                            }

                            if (movedEarly || liftedEarly) return@awaitEachGesture

                            // Determine which stationary note card was long-pressed
                            val rawVisible = rawVisibleNoteRects()
                            val hitNoteId = rawVisible.keys.firstOrNull { id ->
                                layoutTracker.cardBoundsInContainer[id]?.contains(downPos) == true
                            } ?: visibleNoteSlotRects().entries.firstOrNull { (_, rect) ->
                                rect.contains(downPos)
                            }?.key ?: return@awaitEachGesture

                            val hitPinnedNote = latestPinned.firstOrNull { it.id == hitNoteId }
                            val hitRegularNote = if (hitPinnedNote == null) {
                                latestRegular.firstOrNull { it.id == hitNoteId }
                            } else {
                                null
                            }
                            val hitNote = hitPinnedNote ?: hitRegularNote ?: return@awaitEachGesture
                            val isPinnedSection = hitPinnedNote != null

                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)

                            val wasAlreadyInSelectionMode = latestSelectionMode
                            val canReorder = !wasAlreadyInSelectionMode && latestSearchQuery.isBlank()

                            // If already selecting or searching, toggle selection immediately and consume until release
                            if (!canReorder) {
                                latestOnToggleSelection(hitNoteId)
                                while (true) {
                                    val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                                    val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                    change.consume()
                                    if (change.changedToUpIgnoreConsumed()) break
                                }
                                return@awaitEachGesture
                            }

                            // Immediately lift the held card into the armed glowing state while finger is stationary,
                            // deferring Selection Mode until finger lifts without dragging -> ZERO selection flash on drag
                            val armedRaw = rawVisibleNoteRects()[hitNoteId]
                            val armedMeasuredRect = layoutTracker.cardBoundsInContainer[hitNoteId]
                            val armedDefaultCal = defaultLayoutCalibration()
                            val armedInitialRect = armedMeasuredRect ?: armedRaw?.translate(armedDefaultCal)
                            var dragCalibration = if (armedMeasuredRect != null && armedRaw != null) {
                                armedMeasuredRect.topLeft - armedRaw.topLeft
                            } else {
                                armedDefaultCal
                            }

                            if (armedInitialRect != null) {
                                settleDisplayOffset = null
                                isSettlingDrop = false
                                isDragActive = false
                                dragTotalOffset = Offset.Zero
                                dragPointerY = downPos.y
                                activeDrag = ActiveDragState(
                                    note = hitNote,
                                    isPinned = isPinnedSection,
                                    initialTopLeft = armedInitialRect.topLeft,
                                    cardSizePx = IntSize(
                                        width = armedInitialRect.width.roundToInt().coerceAtLeast(1),
                                        height = armedInitialRect.height.roundToInt().coerceAtLeast(1),
                                    ),
                                    layoutCalibration = dragCalibration,
                                )
                            }

                            var startedDragging = false
                            var liftedCleanly = false
                            var accumulatedDrag = Offset.Zero
                            var lastSwapPointerPos = Offset.Unspecified
                            var lockedTargetId: String? = null
                            var lastSwapDir = Offset.Zero
                            var maxProgressAlongSwapDir = 0f
                            var smoothedMoveDir = Offset.Zero
                            var initialOrderIds: List<String> = emptyList()

                            while (true) {
                                val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                                val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                if (change.changedToUpIgnoreConsumed()) {
                                    change.consume()
                                    liftedCleanly = true
                                    break
                                }

                                // Consume events post-long-press so clicks, swipes, and grid scroll stay quiet
                                val delta = change.positionChange()
                                change.consume()

                                if (delta != Offset.Zero) {
                                    accumulatedDrag += delta
                                    if (!startedDragging && accumulatedDrag.getDistance() > dragThresholdPx) {
                                        if (activeDrag == null) {
                                            val currentRaw = rawVisibleNoteRects()[hitNoteId]
                                            val measuredRect = layoutTracker.cardBoundsInContainer[hitNoteId]
                                            val defaultCal = defaultLayoutCalibration()
                                            val initialRect = measuredRect
                                                ?: currentRaw?.translate(defaultCal)
                                                ?: continue
                                            dragCalibration = if (measuredRect != null && currentRaw != null) {
                                                measuredRect.topLeft - currentRaw.topLeft
                                            } else {
                                                defaultCal
                                            }
                                            activeDrag = ActiveDragState(
                                                note = hitNote,
                                                isPinned = isPinnedSection,
                                                initialTopLeft = initialRect.topLeft,
                                                cardSizePx = IntSize(
                                                    width = initialRect.width.roundToInt().coerceAtLeast(1),
                                                    height = initialRect.height.roundToInt().coerceAtLeast(1),
                                                ),
                                                layoutCalibration = dragCalibration,
                                            )
                                        }

                                        startedDragging = true
                                        isDragActive = true
                                        initialOrderIds = (latestPinned + latestRegular).map { it.id }
                                        workingPinned = latestPinned
                                        workingRegular = latestRegular
                                        settleDisplayOffset = null
                                        isSettlingDrop = false
                                        dragTotalOffset = accumulatedDrag
                                        dragPointerY = change.position.y
                                        lastSwapTimestamp = 0L
                                        lastSwapPointerPos = Offset.Unspecified
                                        lockedTargetId = null
                                        lastSwapDir = Offset.Zero
                                        maxProgressAlongSwapDir = 0f
                                        smoothedMoveDir = accumulatedDrag
                                    }

                                    if (startedDragging) {
                                        dragTotalOffset = accumulatedDrag
                                        val pointerPos = change.position
                                        dragPointerY = pointerPos.y

                                        smoothedMoveDir = smoothedMoveDir * 0.55f + delta
                                        val dragSnapshot = activeDrag
                                        if (dragSnapshot != null) {
                                            val draggedTopLeft = clampedDragTopLeft(dragSnapshot, dragTotalOffset)
                                            val draggedRect = Rect(
                                                left = draggedTopLeft.x,
                                                top = draggedTopLeft.y,
                                                right = draggedTopLeft.x + dragSnapshot.cardSizePx.width,
                                                bottom = draggedTopLeft.y + dragSnapshot.cardSizePx.height,
                                            )
                                            val leadingProbes = buildLeadingEdgeProbes(
                                                draggedRect = draggedRect,
                                                moveDir = smoothedMoveDir,
                                                dirThresholdPx = dirThresholdPx,
                                            )
                                            val visibleSlots = visibleNoteSlots(dragCalibration)
                                            val nowMs = System.currentTimeMillis()

                                            // Smart anti-oscillation lock: ignore swapping back with B while moving
                                            // in the same direction or within ~20dp / ~100ms; unlock immediately on
                                            // leaving B or reversing direction.
                                            if (lockedTargetId != null) {
                                                val lockedRect = visibleSlots.firstOrNull { it.id == lockedTargetId }?.rect
                                                val stillOverLocked = lockedRect != null && (
                                                    lockedRect.contains(pointerPos) ||
                                                        leadingProbes.any { lockedRect.contains(it) }
                                                    )
                                                if (!stillOverLocked) {
                                                    lockedTargetId = null
                                                    lastSwapDir = Offset.Zero
                                                    maxProgressAlongSwapDir = 0f
                                                } else if (lastSwapPointerPos != Offset.Unspecified && lastSwapDir != Offset.Zero) {
                                                    val disp = pointerPos - lastSwapPointerPos
                                                    val progress = disp.x * lastSwapDir.x + disp.y * lastSwapDir.y
                                                    if (progress > maxProgressAlongSwapDir) {
                                                        maxProgressAlongSwapDir = progress
                                                    }
                                                    val reversalDist = maxProgressAlongSwapDir - progress
                                                    val moveMag = smoothedMoveDir.getDistance()
                                                    val movingOpposite = moveMag >= dirThresholdPx &&
                                                        ((smoothedMoveDir.x * lastSwapDir.x + smoothedMoveDir.y * lastSwapDir.y) / moveMag) < -0.25f
                                                    if (nowMs - lastSwapTimestamp >= SWAP_COOLDOWN_MS &&
                                                        reversalDist >= swapReversalUnlockPx &&
                                                        movingOpposite
                                                    ) {
                                                        lockedTargetId = null
                                                        lastSwapDir = Offset.Zero
                                                        maxProgressAlongSwapDir = 0f
                                                    }
                                                }
                                            }

                                            val movedEnoughSinceLastSwap = lastSwapPointerPos == Offset.Unspecified ||
                                                (pointerPos - lastSwapPointerPos).getDistance() >= swapMinMovePx

                                            if (nowMs - lastSwapTimestamp >= SWAP_COOLDOWN_MS && movedEnoughSinceLastSwap) {
                                                val sectionList = if (isPinnedSection) {
                                                    workingPinned ?: latestPinned
                                                } else {
                                                    workingRegular ?: latestRegular
                                                }
                                                val fromIndex = sectionList.indexOfFirst { it.id == hitNoteId }
                                                if (fromIndex >= 0) {
                                                    val sectionIds = sectionList.mapTo(HashSet(sectionList.size)) { it.id }
                                                    val sectionSlots = visibleSlots.filter { it.id in sectionIds }
                                                    val currentColumns = if (latestViewMode == NoteViewMode.LIST) 1 else 2
                                                    val swapTarget = findStaggeredSwapTargetIndex(
                                                        draggedId = hitNoteId,
                                                        fromIndex = fromIndex,
                                                        lockedTargetId = lockedTargetId,
                                                        pointerPos = pointerPos,
                                                        leadingProbes = leadingProbes,
                                                        moveDir = smoothedMoveDir,
                                                        dirThresholdPx = dirThresholdPx,
                                                        sectionSlots = sectionSlots,
                                                        sectionList = sectionList,
                                                        fixedMarginPx = swapEdgeMarginPx,
                                                        columns = currentColumns,
                                                    )
                                                    if (swapTarget != null && swapTarget.targetIndex != fromIndex) {
                                                        val mutable = sectionList.toMutableList()
                                                        val movedItem = mutable.removeAt(fromIndex)
                                                        mutable.add(swapTarget.targetIndex, movedItem)

                                                        if (latestIsStaggered) {
                                                            val savedFirstIndex = staggeredGridState.firstVisibleItemIndex
                                                            val savedFirstOffset = staggeredGridState.firstVisibleItemScrollOffset
                                                            if (isPinnedSection) {
                                                                workingPinned = mutable
                                                            } else {
                                                                workingRegular = mutable
                                                            }
                                                            // Anchor scroll offset so moving the first visible key never jumps the grid
                                                            staggeredGridState.requestScrollToItem(savedFirstIndex, savedFirstOffset)
                                                        } else {
                                                            val gridState = activeNonStaggeredGridState()
                                                            val savedFirstIndex = gridState.firstVisibleItemIndex
                                                            val savedFirstOffset = gridState.firstVisibleItemScrollOffset
                                                            if (isPinnedSection) {
                                                                workingPinned = mutable
                                                            } else {
                                                                workingRegular = mutable
                                                            }
                                                            // Anchor scroll offset so moving the first visible key never jumps the grid
                                                            gridState.requestScrollToItem(savedFirstIndex, savedFirstOffset)
                                                        }

                                                        val moveMag = smoothedMoveDir.getDistance()
                                                        lastSwapDir = if (moveMag >= dirThresholdPx) {
                                                            Offset(smoothedMoveDir.x / moveMag, smoothedMoveDir.y / moveMag)
                                                        } else {
                                                            val toTarget = swapTarget.targetCenter - draggedRect.center
                                                            val dist = toTarget.getDistance()
                                                            if (dist > 1f) Offset(toTarget.x / dist, toTarget.y / dist) else Offset(0f, 1f)
                                                        }
                                                        maxProgressAlongSwapDir = 0f
                                                        lastSwapTimestamp = nowMs
                                                        lastSwapPointerPos = pointerPos
                                                        lockedTargetId = swapTarget.targetId
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (!startedDragging) {
                                // Long-press released without dragging -> settle glow/scale smoothly and enter selection mode
                                if (liftedCleanly) {
                                    latestOnToggleSelection(hitNoteId)
                                }
                                if (activeDrag != null) {
                                    isSettlingDrop = true
                                    scope.launch {
                                        delay(170L)
                                        if (!isDragActive) {
                                            activeDrag = null
                                            dragTotalOffset = Offset.Zero
                                            isSettlingDrop = false
                                            settleDisplayOffset = null
                                        }
                                    }
                                }
                            } else {
                                val dragSnapshot = activeDrag
                                val finalPinned = workingPinned ?: latestPinned
                                val finalRegular = workingRegular ?: latestRegular
                                val expectedIds = (finalPinned + finalRegular).map { it.id }
                                val orderChanged = expectedIds != initialOrderIds
                                val needsPersist = orderChanged || latestSortMode != NoteSortMode.MANUAL

                                if (needsPersist) {
                                    pendingCommitOrder = expectedIds
                                    pendingCommitToken = System.nanoTime()
                                    latestOnPersistReorder(finalPinned, finalRegular)
                                }

                                if (dragSnapshot != null) {
                                    val releaseTopLeft = clampedDragTopLeft(dragSnapshot, dragTotalOffset)
                                    isSettlingDrop = true
                                    settleDisplayOffset = releaseTopLeft
                                    scope.launch {
                                        withFrameNanos { }
                                        val targetRect = visibleNoteSlotRects(dragSnapshot.layoutCalibration)[dragSnapshot.note.id]
                                        if (targetRect != null) {
                                            val settleX = Animatable(releaseTopLeft.x)
                                            val settleY = Animatable(releaseTopLeft.y)
                                            val jobX = launch {
                                                settleX.animateTo(
                                                    targetValue = targetRect.left,
                                                    animationSpec = ZenoMotion.dropSettleSpring,
                                                ) {
                                                    settleDisplayOffset = Offset(value, settleY.value)
                                                }
                                            }
                                            val jobY = launch {
                                                settleY.animateTo(
                                                    targetValue = targetRect.top,
                                                    animationSpec = ZenoMotion.dropSettleSpring,
                                                ) {
                                                    settleDisplayOffset = Offset(settleX.value, value)
                                                }
                                            }
                                            jobX.join()
                                            jobY.join()
                                        }
                                        activeDrag = null
                                        isDragActive = false
                                        dragTotalOffset = Offset.Zero
                                        isSettlingDrop = false
                                        settleDisplayOffset = null
                                        if (!needsPersist) {
                                            workingPinned = null
                                            workingRegular = null
                                        }
                                    }
                                } else {
                                    activeDrag = null
                                    isDragActive = false
                                    dragTotalOffset = Offset.Zero
                                    if (!needsPersist) {
                                        workingPinned = null
                                        workingRegular = null
                                    }
                                }
                            }
                        }
                    },
            ) {
                val calmPlacementSpec = remember { ZenoMotion.cardPlacementSpec }
                val configuration = LocalConfiguration.current
                val sharedNoteCardTextMeasurer = rememberTextMeasurer(cacheSize = 200)
                val sharedPreviewTrimCache = remember(configuration.screenWidthDp, density.fontScale) {
                    NotePreviewTrimCache(maxEntries = 256)
                }
                val sharedDerivedCardCache = remember {
                    NoteCardDerivedCache(maxEntries = 256)
                }
                val shouldGroupByDate = uiState.preferences.groupByDate &&
                    (uiState.preferences.sortMode == NoteSortMode.CREATED || uiState.preferences.sortMode == NoteSortMode.UPDATED) &&
                    !isDragActive &&
                    pendingCommitOrder == null
                val gridContentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = statusTopPadding + headerContentHeight + 12.dp,
                    bottom = navBottomPadding + bottomDockClearance + HOME_TOP_BAR_SEARCH_FEED_SHIFT_DP,
                )

                // Constant extended-height wrapper (+HOME_TOP_BAR_SEARCH_FEED_SHIFT_DP) paired with
                // pure GPU translationY so entering/exiting Search Mode glides notes smoothly into
                // the vacated header space at 120fps with ZERO LazyGrid re-measure or bottom clipping.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .layout { measurable, constraints ->
                            val extendedHeight = if (constraints.hasBoundedHeight) {
                                constraints.maxHeight + searchFeedShiftExtraHeightPx
                            } else {
                                constraints.maxHeight
                            }
                            val placeable = measurable.measure(
                                constraints.copy(
                                    minHeight = extendedHeight.coerceAtLeast(constraints.minHeight),
                                    maxHeight = extendedHeight,
                                ),
                            )
                            layout(constraints.maxWidth, constraints.maxHeight) {
                                placeable.place(0, 0)
                            }
                        }
                        .graphicsLayer {
                            val feedShiftProgress = resolveSearchFeedShiftProgress(
                                liveImeLiftProgress = readLiveHomeImeProgress(this),
                                pinnedSearchHideProgress = pinnedSearchHideAnim.value,
                            )
                            translationY = -searchFeedShiftMaxPx * feedShiftProgress
                        },
                ) {
                CompositionLocalProvider(
                    LocalNoteCardTextMeasurer provides sharedNoteCardTextMeasurer,
                    LocalNotePreviewTrimCache provides sharedPreviewTrimCache,
                    LocalNoteCardDerivedCache provides sharedDerivedCardCache,
                ) {
                AnimatedContent(
                    targetState = viewMode,
                    transitionSpec = {
                        val enter = fadeIn(
                            animationSpec = tween(
                                durationMillis = 300,
                                delayMillis = 45,
                                easing = ZenoMotion.GlideEasing,
                            ),
                        ) + scaleIn(
                            animationSpec = tween(
                                durationMillis = 320,
                                easing = ZenoMotion.GlideEasing,
                            ),
                            initialScale = 0.965f,
                        )
                        val exit = fadeOut(
                            animationSpec = tween(
                                durationMillis = 160,
                                easing = ZenoMotion.GlideExitEasing,
                            ),
                        ) + scaleOut(
                            animationSpec = tween(
                                durationMillis = 200,
                                easing = ZenoMotion.GlideExitEasing,
                            ),
                            targetScale = 0.975f,
                        )
                        (enter togetherWith exit).using(SizeTransform(clip = false))
                    },
                    modifier = Modifier.fillMaxSize(),
                    label = "homeViewModeTransition",
                ) { animatedViewMode ->
                    val animatedIsStaggered = animatedViewMode == NoteViewMode.ADAPTIVE
                    val animatedColumns = if (animatedViewMode == NoteViewMode.LIST) 1 else 2
                    val isCurrentView = animatedViewMode == viewMode

                    if (animatedIsStaggered) {
                        LazyVerticalStaggeredGrid(
                            columns = StaggeredGridCells.Fixed(animatedColumns),
                            state = staggeredGridState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = gridContentPadding,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalItemSpacing = 12.dp,
                        ) {
                            if (displayedPinned.isNotEmpty()) {
                                item(
                                    key = "section_header_pinned",
                                    span = StaggeredGridItemSpan.FullLine,
                                    contentType = "section_header",
                                ) {
                                    SectionHeader(
                                        label = "Pinned",
                                        showPinIcon = true,
                                    )
                                }

                                staggeredItems(
                                    items = displayedPinned,
                                    key = { it.id },
                                    contentType = { "note_card" },
                                ) { note ->
                                    val isDraggedSlot = isCurrentView && activeDrag?.note?.id == note.id
                                    SwipeToDeleteNoteCard(
                                        note = note,
                                        viewMode = animatedViewMode,
                                        isSelected = note.id in uiState.selectedNoteIds,
                                        isSelectionMode = uiState.isSelectionMode,
                                        isDragging = false,
                                        swipeEnabled = isCurrentView && !uiState.isSelectionMode && activeDrag == null && !isDragActive && !isSettlingDrop,
                                        clickEnabled = isCurrentView && activeDrag == null && !isDraggedSlot,
                                        restoreGeneration = uiState.restoreGeneration,
                                        nowMillis = liveNowMillis,
                                        onClick = {
                                            if (uiState.isSelectionMode) {
                                                onToggleSelection(note.id)
                                            } else {
                                                onNoteClick(note.id)
                                            }
                                        },
                                        onSwipeDelete = { onSwipeDeleteNote(note) },
                                        modifier = Modifier
                                            .animateItem(
                                                fadeInSpec = null,
                                                fadeOutSpec = null,
                                                placementSpec = if (isDraggedSlot || !allowStaggeredPlacement) null else calmPlacementSpec,
                                            )
                                            .onGloballyPositioned { coords ->
                                                if (isCurrentView) {
                                                    val container = layoutTracker.containerCoords
                                                    if (container != null && container.isAttached && coords.isAttached) {
                                                        val topLeft = container.localPositionOf(coords, Offset.Zero)
                                                        layoutTracker.cardBoundsInContainer[note.id] = Rect(
                                                            offset = topLeft,
                                                            size = Size(coords.size.width.toFloat(), coords.size.height.toFloat()),
                                                        )
                                                    }
                                                }
                                            }
                                            .then(
                                                if (isDraggedSlot) {
                                                    Modifier.graphicsLayer { alpha = 0f }
                                                } else {
                                                    Modifier
                                                },
                                            ),
                                    )
                                }
                            }

                            if (displayedRegular.isNotEmpty()) {
                                if (shouldGroupByDate) {
                                    val groupedRegular = displayedRegular.groupBy { note ->
                                        val ts = if (uiState.preferences.sortMode == NoteSortMode.CREATED) note.createdAt else note.updatedAt
                                        formatDateGroupBucket(ts)
                                    }
                                    groupedRegular.forEach { (bucketLabel, bucketNotes) ->
                                        item(
                                            key = "date_bucket_$bucketLabel",
                                            span = StaggeredGridItemSpan.FullLine,
                                            contentType = "section_header",
                                        ) {
                                            SectionHeader(
                                                label = bucketLabel,
                                                showPinIcon = false,
                                                modifier = Modifier.padding(top = 8.dp),
                                            )
                                        }

                                        staggeredItems(
                                            items = bucketNotes,
                                            key = { it.id },
                                            contentType = { "note_card" },
                                        ) { note ->
                                            val isDraggedSlot = isCurrentView && activeDrag?.note?.id == note.id
                                            SwipeToDeleteNoteCard(
                                                note = note,
                                                viewMode = animatedViewMode,
                                                isSelected = note.id in uiState.selectedNoteIds,
                                                isSelectionMode = uiState.isSelectionMode,
                                                isDragging = false,
                                                swipeEnabled = isCurrentView && !uiState.isSelectionMode && activeDrag == null && !isDragActive && !isSettlingDrop,
                                                clickEnabled = isCurrentView && !isDragActive && !isDraggedSlot,
                                                restoreGeneration = uiState.restoreGeneration,
                                                nowMillis = liveNowMillis,
                                                onClick = {
                                                    if (uiState.isSelectionMode) {
                                                        onToggleSelection(note.id)
                                                    } else {
                                                        onNoteClick(note.id)
                                                    }
                                                },
                                                onSwipeDelete = { onSwipeDeleteNote(note) },
                                                modifier = Modifier
                                                    .animateItem(
                                                        fadeInSpec = null,
                                                        fadeOutSpec = null,
                                                        placementSpec = if (isDraggedSlot || !allowStaggeredPlacement) null else calmPlacementSpec,
                                                    )
                                                    .onGloballyPositioned { coords ->
                                                        if (isCurrentView) {
                                                            val container = layoutTracker.containerCoords
                                                            if (container != null && container.isAttached && coords.isAttached) {
                                                                val topLeft = container.localPositionOf(coords, Offset.Zero)
                                                                layoutTracker.cardBoundsInContainer[note.id] = Rect(
                                                                    offset = topLeft,
                                                                    size = Size(coords.size.width.toFloat(), coords.size.height.toFloat()),
                                                                )
                                                            }
                                                        }
                                                    }
                                                    .then(
                                                        if (isDraggedSlot) {
                                                            Modifier.graphicsLayer { alpha = 0f }
                                                        } else {
                                                            Modifier
                                                        },
                                                    ),
                                            )
                                        }
                                    }
                                } else {
                                    if (displayedPinned.isNotEmpty()) {
                                        item(
                                            key = "section_header_notes",
                                            span = StaggeredGridItemSpan.FullLine,
                                            contentType = "section_header",
                                        ) {
                                            SectionHeader(
                                                label = "Notes",
                                                showPinIcon = false,
                                                modifier = Modifier.padding(top = 8.dp),
                                            )
                                        }
                                    }

                                    staggeredItems(
                                        items = displayedRegular,
                                        key = { it.id },
                                        contentType = { "note_card" },
                                    ) { note ->
                                        val isDraggedSlot = isCurrentView && activeDrag?.note?.id == note.id
                                        SwipeToDeleteNoteCard(
                                            note = note,
                                            viewMode = animatedViewMode,
                                            isSelected = note.id in uiState.selectedNoteIds,
                                            isSelectionMode = uiState.isSelectionMode,
                                            isDragging = false,
                                            swipeEnabled = isCurrentView && !uiState.isSelectionMode && activeDrag == null && !isDragActive && !isSettlingDrop,
                                            clickEnabled = isCurrentView && activeDrag == null && !isDraggedSlot,
                                            restoreGeneration = uiState.restoreGeneration,
                                            nowMillis = liveNowMillis,
                                            onClick = {
                                                if (uiState.isSelectionMode) {
                                                    onToggleSelection(note.id)
                                                } else {
                                                    onNoteClick(note.id)
                                                }
                                            },
                                            onSwipeDelete = { onSwipeDeleteNote(note) },
                                            modifier = Modifier
                                                .animateItem(
                                                    fadeInSpec = null,
                                                    fadeOutSpec = null,
                                                    placementSpec = if (isDraggedSlot || !allowStaggeredPlacement) null else calmPlacementSpec,
                                                )
                                                .onGloballyPositioned { coords ->
                                                    if (isCurrentView) {
                                                        val container = layoutTracker.containerCoords
                                                        if (container != null && container.isAttached && coords.isAttached) {
                                                            val topLeft = container.localPositionOf(coords, Offset.Zero)
                                                            layoutTracker.cardBoundsInContainer[note.id] = Rect(
                                                                offset = topLeft,
                                                                size = Size(coords.size.width.toFloat(), coords.size.height.toFloat()),
                                                            )
                                                        }
                                                    }
                                                }
                                                .then(
                                                    if (isDraggedSlot) {
                                                        Modifier.graphicsLayer { alpha = 0f }
                                                    } else {
                                                        Modifier
                                                    },
                                                ),
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        val nonStaggeredGridState = if (animatedViewMode == NoteViewMode.LIST) {
                            listGridState
                        } else {
                            uniformGridState
                        }
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(animatedColumns),
                            state = nonStaggeredGridState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = gridContentPadding,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            if (displayedPinned.isNotEmpty()) {
                                item(
                                    key = "section_header_pinned",
                                    span = { GridItemSpan(maxLineSpan) },
                                    contentType = "section_header",
                                ) {
                                    SectionHeader(
                                        label = "Pinned",
                                        showPinIcon = true,
                                    )
                                }

                                gridItems(
                                    items = displayedPinned,
                                    key = { it.id },
                                    contentType = { "note_card" },
                                ) { note ->
                                    val isDraggedSlot = isCurrentView && activeDrag?.note?.id == note.id
                                    SwipeToDeleteNoteCard(
                                        note = note,
                                        viewMode = animatedViewMode,
                                        isSelected = note.id in uiState.selectedNoteIds,
                                        isSelectionMode = uiState.isSelectionMode,
                                        isDragging = false,
                                        swipeEnabled = isCurrentView && !uiState.isSelectionMode && activeDrag == null && !isDragActive && !isSettlingDrop,
                                        clickEnabled = isCurrentView && activeDrag == null && !isDraggedSlot,
                                        restoreGeneration = uiState.restoreGeneration,
                                        nowMillis = liveNowMillis,
                                        onClick = {
                                            if (uiState.isSelectionMode) {
                                                onToggleSelection(note.id)
                                            } else {
                                                onNoteClick(note.id)
                                            }
                                        },
                                        onSwipeDelete = { onSwipeDeleteNote(note) },
                                        modifier = Modifier
                                            .animateItem(
                                                fadeInSpec = null,
                                                fadeOutSpec = null,
                                                placementSpec = if (isDraggedSlot) null else calmPlacementSpec,
                                            )
                                            .onGloballyPositioned { coords ->
                                                if (isCurrentView) {
                                                    val container = layoutTracker.containerCoords
                                                    if (container != null && container.isAttached && coords.isAttached) {
                                                        val topLeft = container.localPositionOf(coords, Offset.Zero)
                                                        layoutTracker.cardBoundsInContainer[note.id] = Rect(
                                                            offset = topLeft,
                                                            size = Size(coords.size.width.toFloat(), coords.size.height.toFloat()),
                                                        )
                                                    }
                                                }
                                            }
                                            .then(
                                                if (isDraggedSlot) {
                                                    Modifier.graphicsLayer { alpha = 0f }
                                                } else {
                                                    Modifier
                                                },
                                            ),
                                    )
                                }
                            }

                            if (displayedRegular.isNotEmpty()) {
                                if (shouldGroupByDate) {
                                    val groupedRegular = displayedRegular.groupBy { note ->
                                        val ts = if (uiState.preferences.sortMode == NoteSortMode.CREATED) note.createdAt else note.updatedAt
                                        formatDateGroupBucket(ts)
                                    }
                                    groupedRegular.forEach { (bucketLabel, bucketNotes) ->
                                        item(
                                            key = "date_bucket_$bucketLabel",
                                            span = { GridItemSpan(maxLineSpan) },
                                            contentType = "section_header",
                                        ) {
                                            SectionHeader(
                                                label = bucketLabel,
                                                showPinIcon = false,
                                                modifier = Modifier.padding(top = 8.dp),
                                            )
                                        }

                                        gridItems(
                                            items = bucketNotes,
                                            key = { it.id },
                                            contentType = { "note_card" },
                                        ) { note ->
                                            val isDraggedSlot = isCurrentView && activeDrag?.note?.id == note.id
                                            SwipeToDeleteNoteCard(
                                                note = note,
                                                viewMode = animatedViewMode,
                                                isSelected = note.id in uiState.selectedNoteIds,
                                                isSelectionMode = uiState.isSelectionMode,
                                                isDragging = false,
                                                swipeEnabled = isCurrentView && !uiState.isSelectionMode && activeDrag == null && !isDragActive && !isSettlingDrop,
                                                clickEnabled = isCurrentView && !isDragActive && !isDraggedSlot,
                                                restoreGeneration = uiState.restoreGeneration,
                                                nowMillis = liveNowMillis,
                                                onClick = {
                                                    if (uiState.isSelectionMode) {
                                                        onToggleSelection(note.id)
                                                    } else {
                                                        onNoteClick(note.id)
                                                    }
                                                },
                                                onSwipeDelete = { onSwipeDeleteNote(note) },
                                                modifier = Modifier
                                                    .animateItem(
                                                        fadeInSpec = null,
                                                        fadeOutSpec = null,
                                                        placementSpec = if (isDraggedSlot) null else calmPlacementSpec,
                                                    )
                                                    .onGloballyPositioned { coords ->
                                                        if (isCurrentView) {
                                                            val container = layoutTracker.containerCoords
                                                            if (container != null && container.isAttached && coords.isAttached) {
                                                                val topLeft = container.localPositionOf(coords, Offset.Zero)
                                                                layoutTracker.cardBoundsInContainer[note.id] = Rect(
                                                                    offset = topLeft,
                                                                    size = Size(coords.size.width.toFloat(), coords.size.height.toFloat()),
                                                                )
                                                            }
                                                        }
                                                    }
                                                    .then(
                                                        if (isDraggedSlot) {
                                                            Modifier.graphicsLayer { alpha = 0f }
                                                        } else {
                                                            Modifier
                                                        },
                                                    ),
                                            )
                                        }
                                    }
                                } else {
                                    if (displayedPinned.isNotEmpty()) {
                                        item(
                                            key = "section_header_notes",
                                            span = { GridItemSpan(maxLineSpan) },
                                            contentType = "section_header",
                                        ) {
                                            SectionHeader(
                                                label = "Notes",
                                                showPinIcon = false,
                                                modifier = Modifier.padding(top = 8.dp),
                                            )
                                        }
                                    }

                                    gridItems(
                                        items = displayedRegular,
                                        key = { it.id },
                                        contentType = { "note_card" },
                                    ) { note ->
                                        val isDraggedSlot = isCurrentView && activeDrag?.note?.id == note.id
                                        SwipeToDeleteNoteCard(
                                            note = note,
                                            viewMode = animatedViewMode,
                                            isSelected = note.id in uiState.selectedNoteIds,
                                            isSelectionMode = uiState.isSelectionMode,
                                            isDragging = false,
                                            swipeEnabled = isCurrentView && !uiState.isSelectionMode && activeDrag == null && !isDragActive && !isSettlingDrop,
                                            clickEnabled = isCurrentView && activeDrag == null && !isDraggedSlot,
                                            restoreGeneration = uiState.restoreGeneration,
                                            nowMillis = liveNowMillis,
                                            onClick = {
                                                if (uiState.isSelectionMode) {
                                                    onToggleSelection(note.id)
                                                } else {
                                                    onNoteClick(note.id)
                                                }
                                            },
                                            onSwipeDelete = { onSwipeDeleteNote(note) },
                                            modifier = Modifier
                                                .animateItem(
                                                    fadeInSpec = null,
                                                    fadeOutSpec = null,
                                                    placementSpec = if (isDraggedSlot) null else calmPlacementSpec,
                                                )
                                                .onGloballyPositioned { coords ->
                                                    if (isCurrentView) {
                                                        val container = layoutTracker.containerCoords
                                                        if (container != null && container.isAttached && coords.isAttached) {
                                                            val topLeft = container.localPositionOf(coords, Offset.Zero)
                                                            layoutTracker.cardBoundsInContainer[note.id] = Rect(
                                                                offset = topLeft,
                                                                size = Size(coords.size.width.toFloat(), coords.size.height.toFloat()),
                                                            )
                                                        }
                                                    }
                                                }
                                                .then(
                                                    if (isDraggedSlot) {
                                                        Modifier.graphicsLayer { alpha = 0f }
                                                    } else {
                                                        Modifier
                                                    },
                                                ),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                }
                }
            }
        }

        // Top-level floating drag overlay: moves strictly by initialTopLeft + dragTotalOffset
        // independent of moving grid slots, then smoothly glides into the settled slot on drop
        activeDrag?.let { drag ->
            val liveNote = remember(drag.note.id, displayedPinned, displayedRegular) {
                displayedPinned.firstOrNull { it.id == drag.note.id }
                    ?: displayedRegular.firstOrNull { it.id == drag.note.id }
                    ?: drag.note
            }
            var overlayLifted by remember(drag.note.id) { mutableStateOf(false) }
            LaunchedEffect(drag.note.id, isSettlingDrop) {
                overlayLifted = !isSettlingDrop
            }
            val overlayTopLeft = settleDisplayOffset ?: if (isDragActive) {
                clampedDragTopLeft(drag, dragTotalOffset)
            } else {
                drag.initialTopLeft + dragTotalOffset
            }
            val cardWidthDp = with(density) { drag.cardSizePx.width.toDp() }
            val cardHeightDp = with(density) { drag.cardSizePx.height.toDp() }

            Box(
                modifier = Modifier
                    .size(width = cardWidthDp, height = cardHeightDp)
                    .zIndex(15f)
                    .graphicsLayer {
                        translationX = overlayTopLeft.x
                        translationY = overlayTopLeft.y
                    },
            ) {
                NoteCard(
                    note = liveNote,
                    viewMode = viewMode,
                    isSelected = !isDragActive && liveNote.id in uiState.selectedNoteIds,
                    isDragging = overlayLifted,
                    clickEnabled = false,
                    isSelectionMode = uiState.isSelectionMode,
                    enableStateAnimations = true,
                    nowMillis = liveNowMillis,
                    onClick = {},
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        // Isolated floating top chrome overlay (always above active drag overlay):
        // Smoothly glides Zeno, note count, view toggle, and burger menu upward & out of sight
        // 1:1 with the rising/falling keyboard during Search Mode and with buttery easing during
        // note reordering — pure GPU draw-phase transforms with zero recomposition.
        HomeTopChromeOverlay(
            isSelectionMode = uiState.isSelectionMode,
            isTopBarHidden = isTopBarHidden,
            readHideProgress = { drawDensity ->
                resolveHomeTopBarHideProgress(
                    liveImeLiftProgress = readLiveHomeImeProgress(drawDensity),
                    pinnedSearchHideProgress = pinnedSearchHideAnim.value,
                    reorderHideProgress = reorderTopBarHideState.value,
                )
            },
            noteCount = uiState.totalNoteCount,
            viewMode = uiState.preferences.viewMode,
            authUser = uiState.authUser,
            isAuthReady = uiState.isAuthReady,
            selectedCount = uiState.selectedNoteIds.size,
            allSelected = uiState.allVisibleNotes.isNotEmpty() &&
                uiState.allVisibleNotes.all { it.id in uiState.selectedNoteIds },
            onSelectAll = onSelectAll,
            onClearSelection = onClearSelection,
            onCycleViewMode = onCycleViewMode,
            onOpenMenu = { menuExpanded = !menuExpanded },
            onHeaderContentBottomMeasured = { coords ->
                val container = layoutTracker.containerCoords
                if (container != null && container.isAttached && coords.isAttached) {
                    val topLeft = container.localPositionOf(coords, Offset.Zero)
                    measuredHeaderContentBottomPx = topLeft.y + coords.size.height
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .zIndex(16f),
        )

        // Translucent bottom fading background + floating bottom dock locked 1:1 to raw WindowInsets.ime,
        // always above active drag overlay (matching the top header bar) so dragged cards clamp cleanly
        // above it and never glitch through the Search bar or `+` button.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .zIndex(16f)
                .blockScrollEdgeTouches(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ScrollEdgeFade.bottomBrush(colorScheme.surface))
                    .padding(top = 44.dp, bottom = 18.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { coords ->
                            val container = layoutTracker.containerCoords
                            if (container != null && container.isAttached && coords.isAttached) {
                                val topLeft = container.localPositionOf(coords, Offset.Zero)
                                measuredBottomDockTopPx = topLeft.y
                            }
                        },
                ) {
                    AnimatedContent(
                        targetState = uiState.isSelectionMode,
                        transitionSpec = {
                            ((fadeIn(ZenoMotion.glideTween(300)) + slideInVertically(ZenoMotion.glideTween(300)) { it / 4 }) togetherWith
                                (fadeOut(ZenoMotion.glideExitTween(220)) + slideOutVertically(ZenoMotion.glideExitTween(220)) { it / 4 }))
                                .using(SizeTransform(clip = false))
                        },
                        label = "bottomDockTransition",
                    ) { selectionMode ->
                        if (selectionMode) {
                            val selectedNotes = uiState.allVisibleNotes.filter { it.id in uiState.selectedNoteIds }
                            val hasSelection = selectedNotes.isNotEmpty()
                            val allPinned = hasSelection && selectedNotes.all { it.isPinned }
                            SelectionBottomBar(
                                hasSelection = hasSelection,
                                allPinned = allPinned,
                                onTogglePin = onTogglePinSelected,
                                onDelete = { if (hasSelection) showDeleteConfirm = true },
                            )
                        } else {
                            FloatingSearchAndCreateDock(
                                searchTextFieldState = searchTextFieldState,
                                isDark = isDark,
                                isSearchFocused = isSearchFocused,
                                isHomeDrivingIme = !isEditorVisible && (homeOwnsIme || isSearchFocused),
                                isImeOpen = isImeOpen,
                                isEditorVisible = isEditorVisible,
                                showCursor = isImeOpen,
                                onSearchFocusChanged = { focused ->
                                    isSearchFocused = focused
                                    if (focused && !isEditorVisible) {
                                        homeOwnsIme = true
                                    }
                                },
                                onClearSearch = { clearSearch(dismissKeyboard = false) },
                                onCreateNote = {
                                    if (isSearchFocused) focusManager.clearFocus(force = true)
                                    onCreateNote()
                                },
                            )
                        }
                    }
                }
            }
            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colorScheme.surface.copy(alpha = 0.98f))
                    .windowInsetsPadding(bottomImeInsets),
            )
        }
        // Smart auto-hiding Scroll-to-Top / Scroll-to-Bottom button directly above the bottom dock.
        // Hosted in its own leaf composable so scroll state & idle-timer nonces never recompose HomeScreen.
        HomeScrollJumpHost(
            controller = scrollJumpController,
            isGridScrolling = {
                when (viewMode) {
                    NoteViewMode.ADAPTIVE -> staggeredGridState.isScrollInProgress
                    NoteViewMode.GRID -> uniformGridState.isScrollInProgress
                    NoteViewMode.LIST -> listGridState.isScrollInProgress
                }
            },
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                val targetDirection = scrollJumpController.direction
                val targetMode = latestViewMode
                scrollJumpJob?.cancel()
                scrollJumpJob = scope.launch {
                    scrollJumpController.onProgrammaticJumpStarted()
                    var completedCleanly = false
                    try {
                        when (targetDirection) {
                            ScrollJumpDirection.UP -> when (targetMode) {
                                NoteViewMode.ADAPTIVE -> staggeredGridState.smoothScrollToVeryTop(columns = 2)
                                NoteViewMode.GRID -> uniformGridState.smoothScrollToVeryTop(columns = 2)
                                NoteViewMode.LIST -> listGridState.smoothScrollToVeryTop(columns = 1)
                            }
                            ScrollJumpDirection.DOWN -> when (targetMode) {
                                NoteViewMode.ADAPTIVE -> staggeredGridState.smoothScrollToVeryBottom(columns = 2)
                                NoteViewMode.GRID -> uniformGridState.smoothScrollToVeryBottom(columns = 2)
                                NoteViewMode.LIST -> listGridState.smoothScrollToVeryBottom(columns = 1)
                            }
                        }
                        completedCleanly = true
                    } finally {
                        val (canBack, canFwd) = activeScrollBounds()
                        scrollJumpController.onProgrammaticJumpFinished(
                            canScrollBackward = canBack,
                            canScrollForward = canFwd,
                            wasInterrupted = !completedCleanly,
                        )
                    }
                }
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(bottomImeInsets)
                .padding(bottom = 82.dp)
                .zIndex(17f),
        )

        // Gliding top-right Settings Bubble Menu overlay
        SettingsBubbleMenuOverlay(
            expanded = menuExpanded,
            authUser = uiState.authUser,
            isSigningIn = uiState.isSigningIn,
            syncState = uiState.syncState,
            sortMode = uiState.preferences.sortMode,
            sortAscending = uiState.preferences.sortAscending,
            groupByDate = uiState.preferences.groupByDate,
            themeMode = uiState.preferences.themeMode,
            accentColorArgb = uiState.preferences.accentColorArgb,
            recentCustomColors = uiState.preferences.recentCustomColors,
            trashedCount = uiState.trashedCount,
            onDismiss = { menuExpanded = false },
            onSignInWithGoogle = onSignInWithGoogle,
            onSignOut = onSignOut,
            onSyncNow = onSyncNow,
            onToggleAutoSync = onToggleAutoSync,
            onSelectSort = onSelectSort,
            onToggleGroupByDate = onToggleGroupByDate,
            onSelectTheme = onSelectTheme,
            onSelectAccentColor = onSelectAccentColor,
            onAddRecentCustomColor = onAddRecentCustomColor,
            onExportJson = onExportJson,
            onImportJson = onImportJson,
            onOpenTrash = { showTrashOverlay = true },
            modifier = Modifier.zIndex(30f),
        )

        // Full-screen gliding Trash overlay
        TrashOverlay(
            visible = showTrashOverlay,
            trashedNotes = uiState.trashedNotes,
            nowMillis = liveNowMillis,
            onClose = { showTrashOverlay = false },
            onRestoreNote = onRestoreFromTrash,
            onPermanentlyDeleteNote = onPermanentlyDeleteFromTrash,
            onEmptyTrash = onEmptyTrash,
            modifier = Modifier.zIndex(40f),
        )
    }

    if (showDeleteConfirm) {
        val count = uiState.selectedNoteIds.size
        ZenoConfirmDialog(
            icon = Icons.Outlined.DeleteOutline,
            title = if (count == 1) "Delete note?" else "Delete $count notes?",
            message = buildAnnotatedString {
                append("Are you sure you want to move ")
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = colorScheme.onSurface)) {
                    append(if (count == 1) "1 note" else "$count notes")
                }
                append(" to Trash? You can restore ")
                append(if (count == 1) "it" else "them")
                append(" later.")
            },
            confirmText = if (count == 1) "Delete" else "Delete all",
            dismissText = "Cancel",
            isDestructive = true,
            onDismiss = { showDeleteConfirm = false },
            onConfirm = {
                showDeleteConfirm = false
                onDeleteSelected()
            },
        )
    }
}

internal const val HOME_TOP_BAR_HIDE_DURATION_MS = 350
internal const val HOME_TOP_BAR_SHOW_DURATION_MS = 380
internal val HOME_TOP_BAR_BUTTER_EASING = CubicBezierEasing(0.32f, 0.0f, 0.16f, 1.0f)
internal val HOME_TOP_BAR_SEARCH_FEED_SHIFT_DP = 62.dp

internal data class HomeTopBarAnimationMetrics(
    val titleTranslationYFraction: Float,
    val titleScale: Float,
    val titleAlpha: Float,
    val actionsTranslationYFraction: Float,
    val actionsScale: Float,
    val actionsAlpha: Float,
    val fullScrimAlpha: Float,
    val compactScrimAlpha: Float,
)

internal fun shouldHideHomeTopBar(
    isSelectionMode: Boolean,
    hasActiveSearchQuery: Boolean,
    isSearchFocused: Boolean,
    isImeOpen: Boolean,
    isImeHiding: Boolean,
    isDragActive: Boolean,
    isSettlingDrop: Boolean,
): Boolean {
    if (isSelectionMode) return false
    val isSearchModeActive = hasActiveSearchQuery ||
        ((isSearchFocused || isImeOpen) && !isImeHiding)
    val isReorderingNotes = isDragActive && !isSettlingDrop
    return isSearchModeActive || isReorderingNotes
}

internal fun resolveHomeTopBarHideProgress(
    liveImeLiftProgress: Float,
    pinnedSearchHideProgress: Float,
    reorderHideProgress: Float,
): Float = maxOf(
    maxOf(liveImeLiftProgress, pinnedSearchHideProgress),
    reorderHideProgress,
).coerceIn(0f, 1f)

internal fun resolveSearchFeedShiftProgress(
    liveImeLiftProgress: Float,
    pinnedSearchHideProgress: Float,
): Float = maxOf(liveImeLiftProgress, pinnedSearchHideProgress).coerceIn(0f, 1f)

internal fun computeHomeTopBarAnimationMetrics(hideProgress: Float): HomeTopBarAnimationMetrics {
    val p = hideProgress.coerceIn(0f, 1f)
    val titleAlpha = (1f - p / 0.94f).coerceIn(0f, 1f)
    val actionsAlpha = (1f - p / 0.84f).coerceIn(0f, 1f)
    val titleScale = 1f - 0.05f * p
    val actionsScale = 1f - 0.08f * p
    return HomeTopBarAnimationMetrics(
        titleTranslationYFraction = -p,
        titleScale = titleScale,
        titleAlpha = titleAlpha,
        actionsTranslationYFraction = -p * 1.08f,
        actionsScale = actionsScale,
        actionsAlpha = actionsAlpha,
        fullScrimAlpha = (1f - p).coerceIn(0f, 1f),
        compactScrimAlpha = p,
    )
}

@Composable
private fun HomeTopChromeOverlay(
    isSelectionMode: Boolean,
    isTopBarHidden: Boolean,
    readHideProgress: (Density) -> Float,
    noteCount: Int,
    viewMode: NoteViewMode,
    authUser: AuthUser?,
    isAuthReady: Boolean,
    selectedCount: Int,
    allSelected: Boolean,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    onCycleViewMode: () -> Unit,
    onOpenMenu: () -> Unit,
    onHeaderContentBottomMeasured: (LayoutCoordinates) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme

    Box(modifier = modifier) {
        // Compact status-bar-only edge fade while header is tucked away, keeping system status
        // bar icons clean and readable while freeing the full header zone for notes.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    alpha = computeHomeTopBarAnimationMetrics(readHideProgress(this)).compactScrimAlpha
                }
                .background(ScrollEdgeFade.topBrush(colorScheme.surface))
                .statusBarsPadding()
                .height(28.dp),
        )

        // Full header translucent scrim that crossfades smoothly away with the top bar.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .matchParentSize()
                .graphicsLayer {
                    alpha = computeHomeTopBarAnimationMetrics(readHideProgress(this)).fullScrimAlpha
                }
                .background(ScrollEdgeFade.topBrush(colorScheme.surface)),
        )

        // Interactive header container — releases touch interception immediately while hidden so
        // scrolling, tapping, and dragging flow effortlessly across the vacated top area.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (!isTopBarHidden) Modifier.blockScrollEdgeTouches() else Modifier)
                .statusBarsPadding()
                .padding(start = 18.dp, end = 10.dp, top = 12.dp, bottom = 38.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned(onHeaderContentBottomMeasured),
            ) {
                AnimatedContent(
                    targetState = isSelectionMode,
                    transitionSpec = {
                        ((fadeIn(ZenoMotion.glideTween(300)) + slideInVertically(ZenoMotion.glideTween(300)) { -it / 4 }) togetherWith
                            (fadeOut(ZenoMotion.glideExitTween(220)) + slideOutVertically(ZenoMotion.glideExitTween(220)) { -it / 4 }))
                            .using(SizeTransform(clip = false))
                    },
                    label = "topBarTransition",
                ) { selectionMode ->
                    if (selectionMode) {
                        SelectionTopBar(
                            selectedCount = selectedCount,
                            allSelected = allSelected,
                            onSelectAll = onSelectAll,
                            onCancel = onClearSelection,
                            modifier = Modifier.padding(end = 6.dp),
                        )
                    } else {
                        HomeTopBar(
                            noteCount = noteCount,
                            viewMode = viewMode,
                            authUser = authUser,
                            isAuthReady = isAuthReady,
                            readHideProgress = readHideProgress,
                            interactionsEnabled = !isTopBarHidden,
                            onCycleViewMode = onCycleViewMode,
                            onOpenMenu = onOpenMenu,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeTopBar(
    noteCount: Int,
    viewMode: NoteViewMode,
    authUser: AuthUser?,
    isAuthReady: Boolean,
    readHideProgress: (Density) -> Float,
    interactionsEnabled: Boolean,
    onCycleViewMode: () -> Unit,
    onOpenMenu: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val maxSlideUpPx = with(LocalDensity.current) { 28.dp.toPx() }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.graphicsLayer {
                val m = computeHomeTopBarAnimationMetrics(readHideProgress(this))
                translationY = maxSlideUpPx * m.titleTranslationYFraction
                scaleX = m.titleScale
                scaleY = m.titleScale
                alpha = m.titleAlpha
                transformOrigin = TransformOrigin(0f, 0.25f)
            },
        ) {
            Text(
                text = "Zeno",
                style = MaterialTheme.typography.displayLarge,
                color = colorScheme.onSurface,
            )
            Text(
                text = NoteFormatters.formatNoteCount(noteCount),
                style = MaterialTheme.typography.labelSmall,
                color = colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 6.dp),
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.graphicsLayer {
                val m = computeHomeTopBarAnimationMetrics(readHideProgress(this))
                translationY = maxSlideUpPx * m.actionsTranslationYFraction
                scaleX = m.actionsScale
                scaleY = m.actionsScale
                alpha = m.actionsAlpha
                transformOrigin = TransformOrigin(1f, 0.5f)
            },
        ) {
            val viewIcon = when (viewMode) {
                NoteViewMode.ADAPTIVE -> Icons.Outlined.Dashboard
                NoteViewMode.LIST -> Icons.Outlined.ViewAgenda
                NoteViewMode.GRID -> Icons.Outlined.GridView
            }
            Surface(
                onClick = onCycleViewMode,
                enabled = interactionsEnabled,
                shape = CircleShape,
                color = Color.Transparent,
                modifier = Modifier
                    .size(40.dp)
                    .semantics { contentDescription = "Switch view mode (${viewMode.label})" },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    AnimatedIconSwap(
                        targetState = viewIcon,
                        label = "viewModeIcon",
                    ) { icon ->
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }

            Surface(
                onClick = onOpenMenu,
                enabled = interactionsEnabled,
                shape = CircleShape,
                color = Color.Transparent,
                modifier = Modifier
                    .size(40.dp)
                    .semantics {
                        contentDescription = if (authUser != null) {
                            "Open account and settings menu (${authUser.resolvedName})"
                        } else {
                            "Open settings menu"
                        }
                    },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    AnimatedContent(
                        targetState = Pair(authUser, isAuthReady),
                        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                        label = "accountAvatarButton",
                    ) { (user, authReady) ->
                        when {
                            user != null -> {
                                UserAvatarCircle(
                                    user = user,
                                    size = 36.dp,
                                    borderWidth = 1.5.dp,
                                )
                            }
                            authReady -> {
                                Icon(
                                    imageVector = Icons.Rounded.Menu,
                                    contentDescription = null,
                                    tint = colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                            else -> {
                                Spacer(modifier = Modifier.size(24.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectionTopBar(
    selectedCount: Int,
    allSelected: Boolean,
    onSelectAll: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val circleFill by animateColorAsState(
        targetValue = if (allSelected) colorScheme.primary else Color.Transparent,
        animationSpec = tween(durationMillis = 160),
        label = "selectAllCircleFill",
    )
    val circleBorder by animateColorAsState(
        targetValue = if (allSelected) {
            colorScheme.primary
        } else {
            colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
        },
        animationSpec = tween(durationMillis = 160),
        label = "selectAllCircleBorder",
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Surface(
            onClick = onSelectAll,
            shape = CircleShape,
            color = colorScheme.surfaceContainer,
            border = BorderStroke(
                width = 1.dp,
                color = colorScheme.outlineVariant.copy(alpha = if (isDark) 0.55f else 0.72f),
            ),
            modifier = Modifier.semantics {
                contentDescription = if (allSelected) {
                    "Deselect all, $selectedCount selected"
                } else {
                    "Select all, $selectedCount selected"
                }
            },
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(circleFill)
                        .border(
                            width = 1.5.dp,
                            color = circleBorder,
                            shape = CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = allSelected,
                        enter = fadeIn(tween(150)) + scaleIn(tween(150), initialScale = 0.7f),
                        exit = fadeOut(tween(120)) + scaleOut(tween(120), targetScale = 0.7f),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = colorScheme.onPrimary,
                            modifier = Modifier.size(12.dp),
                        )
                    }
                }
                Text(
                    text = "$selectedCount",
                    style = MaterialTheme.typography.labelLarge,
                    color = colorScheme.onSurface,
                )
            }
        }

        Surface(
            onClick = onCancel,
            shape = CircleShape,
            color = colorScheme.surfaceContainer,
        ) {
            Text(
                text = "Cancel",
                style = MaterialTheme.typography.labelLarge,
                color = colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            )
        }
    }
}

internal data class SearchDockFrameMetrics(
    val searchStartX: Int,
    val searchWidthPx: Int,
    val createButtonStartX: Int,
    val createButtonAlpha: Float,
    val createButtonScale: Float,
    val placeCreateButton: Boolean,
)

internal fun computeImeDockLiftProgress(
    currentImeBottomPx: Int,
    navBottomPx: Int,
    targetImeBottomPx: Int,
    isImeResizingWhileOpen: Boolean,
): Float {
    if (isImeResizingWhileOpen && currentImeBottomPx > navBottomPx) {
        return 1f
    }
    if (currentImeBottomPx <= 0) return 0f

    val effectiveTargetPx = maxOf(targetImeBottomPx, currentImeBottomPx)
    if (effectiveTargetPx <= 0) return 0f

    val travelSpanPx = effectiveTargetPx - navBottomPx
    return if (travelSpanPx > 0) {
        ((currentImeBottomPx - navBottomPx).toFloat() / travelSpanPx.toFloat()).coerceIn(0f, 1f)
    } else {
        (currentImeBottomPx.toFloat() / effectiveTargetPx.toFloat()).coerceIn(0f, 1f)
    }
}

internal fun computeSearchDockFrameMetrics(
    totalWidthPx: Int,
    horizontalInsetPx: Int,
    gapPx: Int,
    buttonSizePx: Int,
    offscreenClearancePx: Int,
    expansionProgress: Float,
): SearchDockFrameMetrics {
    val p = expansionProgress.coerceIn(0f, 1f)
    val expandedSearchWidth = (totalWidthPx - horizontalInsetPx * 2).coerceAtLeast(0)
    val expandTravel = (buttonSizePx + gapPx).coerceAtMost(expandedSearchWidth)
    val restingSearchWidth = (expandedSearchWidth - expandTravel).coerceAtLeast(0)
    val searchWidth = (restingSearchWidth + expandTravel * p)
        .roundToInt()
        .coerceIn(restingSearchWidth, expandedSearchWidth)

    val restingButtonX = horizontalInsetPx + restingSearchWidth + gapPx
    // Linear term matches the expanding Search bar's leading-edge speed at p=0 for a physical
    // push feel; quadratic clearance term smoothly glides the button (and its elevation shadow)
    // completely past the screen edge by p=1.0.
    val totalPushTravel = (buttonSizePx + horizontalInsetPx + offscreenClearancePx).toFloat()
    val extraClearance = (totalPushTravel - expandTravel.toFloat()).coerceAtLeast(0f)
    val buttonTravel = expandTravel * p + extraClearance * p * p
    val buttonStartX = (restingButtonX + buttonTravel).roundToInt()

    // Keep the button vivid & solid while sliding right ahead of the expanding Search bar,
    // fading only once ~70%+ of the circle has exited the bezel so its elevation shadow
    // dissolves invisibly with zero clip or premature ghosting.
    val buttonAlpha = 1f - ((p - 0.72f) / 0.24f).coerceIn(0f, 1f)
    val buttonScale = 1f - 0.04f * p * p

    return SearchDockFrameMetrics(
        searchStartX = horizontalInsetPx,
        searchWidthPx = searchWidth,
        createButtonStartX = buttonStartX,
        createButtonAlpha = buttonAlpha,
        createButtonScale = buttonScale,
        placeCreateButton = p < 0.995f && buttonAlpha > 0.005f,
    )
}

@Composable
private fun FloatingSearchAndCreateDock(
    searchTextFieldState: TextFieldState,
    isDark: Boolean,
    isSearchFocused: Boolean,
    isHomeDrivingIme: Boolean,
    isImeOpen: Boolean,
    isEditorVisible: Boolean,
    showCursor: Boolean,
    onSearchFocusChanged: (Boolean) -> Unit,
    onClearSearch: () -> Unit,
    onCreateNote: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current
    val smoothImeController = LocalSmoothImeController.current
    val imeInsets = WindowInsets.ime
    val navInsets = WindowInsets.navigationBars
    val searchFocusRequester = remember { FocusRequester() }
    val searchInteractionSource = remember { MutableInteractionSource() }
    val dockShadow = if (isDark) Color.Black.copy(alpha = 0.52f) else Color(0xFF23201D).copy(alpha = 0.14f)
    val searchBg = if (isDark) colorScheme.surfaceContainerHigh else colorScheme.surfaceContainerLowest
    val focusBorderColor = colorScheme.primary
    val focusBorderMaxAlpha = if (isDark) 0.50f else 0.45f
    val hasSearchText = searchTextFieldState.text.isNotEmpty()

    // Fallback animator strictly for hardware/floating keyboards (no bottom IME inset) and API < 30.
    // On API 30+ with a soft keyboard, live WindowInsets.ime drives expansion 1:1 with zero lag.
    val fallbackExpansion = remember { Animatable(0f) }
    val latestIsImeOpen by rememberUpdatedState(isImeOpen)
    val latestIsSearchFocused by rememberUpdatedState(isSearchFocused)
    LaunchedEffect(isSearchFocused, isImeOpen, isEditorVisible) {
        if (isEditorVisible) {
            fallbackExpansion.snapTo(0f)
            return@LaunchedEffect
        }
        val durationMs = (smoothImeController?.learnedShowDurationMs
            ?: SmoothImeController.DEFAULT_SHOW_DURATION_MS).toInt()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            val target = if (isSearchFocused || isImeOpen) 1f else 0f
            fallbackExpansion.animateTo(
                targetValue = target,
                animationSpec = tween(durationMillis = durationMs, easing = FastOutSlowInEasing),
            )
            return@LaunchedEffect
        }
        when {
            isImeOpen -> {
                if (fallbackExpansion.value != 0f) {
                    fallbackExpansion.snapTo(0f)
                }
            }
            isSearchFocused -> {
                delay(240L)
                if (latestIsSearchFocused && !latestIsImeOpen && smoothImeController?.isImeAnimating != true) {
                    fallbackExpansion.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = durationMs, easing = FastOutSlowInEasing),
                    )
                }
            }
            else -> {
                if (fallbackExpansion.value > 0f) {
                    fallbackExpansion.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = durationMs, easing = FastOutSlowInEasing),
                    )
                }
            }
        }
    }

    fun readExpansionProgress(density: Density): Float {
        if (isEditorVisible) return 0f
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            return fallbackExpansion.value.coerceIn(0f, 1f)
        }
        val liveImeProgress = if (isHomeDrivingIme) {
            computeImeDockLiftProgress(
                currentImeBottomPx = imeInsets.getBottom(density),
                navBottomPx = navInsets.getBottom(density),
                targetImeBottomPx = smoothImeController?.imeTargetHeightPx ?: 0,
                isImeResizingWhileOpen = smoothImeController?.isImeResizingWhileOpen == true,
            )
        } else {
            0f
        }
        return maxOf(liveImeProgress, fallbackExpansion.value).coerceIn(0f, 1f)
    }

    Layout(
        modifier = Modifier.fillMaxWidth(),
        content = {
            // Child 0: Expanding Search pill — widens 1:1 with the rising keyboard
            Surface(
                modifier = Modifier
                    .zIndex(1f)
                    .shadow(
                        elevation = 14.dp,
                        shape = CircleShape,
                        ambientColor = dockShadow,
                        spotColor = dockShadow,
                    )
                    .clickable(
                        interactionSource = searchInteractionSource,
                        indication = null,
                        onClick = { searchFocusRequester.requestFocus() },
                    )
                    .drawWithContent {
                        drawContent()
                        val p = readExpansionProgress(this)
                        if (p > 0.005f) {
                            val strokeWidthPx = 1.15.dp.toPx()
                            val inset = strokeWidthPx / 2f
                            val radius = (size.height - strokeWidthPx) / 2f
                            drawRoundRect(
                                color = focusBorderColor.copy(alpha = focusBorderMaxAlpha * p),
                                topLeft = Offset(inset, inset),
                                size = Size(size.width - strokeWidthPx, size.height - strokeWidthPx),
                                cornerRadius = CornerRadius(radius, radius),
                                style = Stroke(width = strokeWidthPx),
                            )
                        }
                    },
                shape = CircleShape,
                color = searchBg,
                border = BorderStroke(0.5.dp, colorScheme.outlineVariant.copy(alpha = 0.4f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier.size(20.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    alpha = 1f - readExpansionProgress(this)
                                },
                        )
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = colorScheme.primary,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    alpha = readExpansionProgress(this)
                                },
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    val baseSearchSelectionColors = LocalTextSelectionColors.current
                    val hideSearchCursorTeardrop = searchTextFieldState.selection.collapsed
                    val searchSelectionColors = remember(baseSearchSelectionColors, hideSearchCursorTeardrop) {
                        if (hideSearchCursorTeardrop) {
                            TextSelectionColors(
                                handleColor = Color.Transparent,
                                backgroundColor = baseSearchSelectionColors.backgroundColor,
                            )
                        } else {
                            baseSearchSelectionColors
                        }
                    }
                    CompositionLocalProvider(LocalTextSelectionColors provides searchSelectionColors) {
                        BasicTextField(
                            state = searchTextFieldState,
                            lineLimits = TextFieldLineLimits.SingleLine,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = colorScheme.onSurface),
                            cursorBrush = SolidColor(if (showCursor) colorScheme.primary else Color.Transparent),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            onKeyboardAction = {
                                if (smoothImeController != null) {
                                    smoothImeController.hideImeSmoothly {
                                        focusManager.clearFocus(force = true)
                                    }
                                } else {
                                    focusManager.clearFocus()
                                }
                            },
                            decorator = { innerTextField ->
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.CenterStart,
                                ) {
                                    if (!hasSearchText) {
                                        Text(
                                            text = "Search notes",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colorScheme.outline,
                                        )
                                    }
                                    innerTextField()
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(searchFocusRequester)
                                .onFocusChanged { onSearchFocusChanged(it.isFocused) }
                                .semantics { contentDescription = "Search notes" },
                        )
                    }
                    if (hasSearchText) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onClearSearch),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }

            // Child 1: Circular icon-only "New Note" button — physically pushed off the end edge
            // of the screen in 1:1 sync with the expanding Search bar & rising keyboard
            Surface(
                onClick = onCreateNote,
                enabled = !isSearchFocused && !isImeOpen,
                modifier = Modifier
                    .size(52.dp)
                    .shadow(
                        elevation = 14.dp,
                        shape = CircleShape,
                        ambientColor = dockShadow,
                        spotColor = dockShadow,
                    )
                    .semantics { contentDescription = "New note" },
                shape = CircleShape,
                color = colorScheme.primary,
                contentColor = colorScheme.onPrimary,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_compose_note),
                        contentDescription = "New note",
                        modifier = Modifier.size(23.dp),
                    )
                }
            }
        },
    ) { measurables, constraints ->
        val totalWidthPx = constraints.maxWidth
        val dockHeightPx = 52.dp.roundToPx()
        val horizontalInsetPx = 16.dp.roundToPx()
        val gapPx = 12.dp.roundToPx()
        val buttonSizePx = 52.dp.roundToPx()
        val offscreenClearancePx = 6.dp.roundToPx()

        val progress = readExpansionProgress(this)
        val metrics = computeSearchDockFrameMetrics(
            totalWidthPx = totalWidthPx,
            horizontalInsetPx = horizontalInsetPx,
            gapPx = gapPx,
            buttonSizePx = buttonSizePx,
            offscreenClearancePx = offscreenClearancePx,
            expansionProgress = progress,
        )

        val searchPlaceable = measurables[0].measure(
            Constraints.fixed(
                width = metrics.searchWidthPx.coerceAtLeast(0),
                height = dockHeightPx,
            ),
        )
        val buttonPlaceable = measurables[1].measure(
            Constraints.fixed(
                width = buttonSizePx,
                height = buttonSizePx,
            ),
        )

        layout(width = totalWidthPx, height = dockHeightPx) {
            searchPlaceable.placeRelative(
                x = metrics.searchStartX,
                y = 0,
            )
            if (metrics.placeCreateButton) {
                buttonPlaceable.placeRelativeWithLayer(
                    x = metrics.createButtonStartX,
                    y = 0,
                ) {
                    alpha = metrics.createButtonAlpha
                    scaleX = metrics.createButtonScale
                    scaleY = metrics.createButtonScale
                    transformOrigin = TransformOrigin.Center
                }
            }
        }
    }
}

@Composable
private fun SelectionBottomBar(
    hasSelection: Boolean,
    allPinned: Boolean,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val dockShadow = if (isDark) Color.Black.copy(alpha = 0.52f) else Color(0xFF23201D).copy(alpha = 0.14f)
    val dockBg = if (isDark) colorScheme.surfaceContainerHigh else colorScheme.surfaceContainerLowest
    val actionAlpha by animateFloatAsState(
        targetValue = if (hasSelection) 1f else 0.36f,
        animationSpec = tween(durationMillis = 160),
        label = "selectionActionAlpha",
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(54.dp)
            .shadow(
                elevation = 10.dp,
                shape = CircleShape,
                ambientColor = dockShadow,
                spotColor = dockShadow,
            ),
        shape = CircleShape,
        color = dockBg,
        border = BorderStroke(0.5.dp, colorScheme.outlineVariant.copy(alpha = 0.4f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .clickable(enabled = hasSelection, onClick = onTogglePin)
                    .graphicsLayer { alpha = actionAlpha }
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.PushPin,
                    contentDescription = null,
                    tint = colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (allPinned) "Unpin" else "Pin",
                    style = MaterialTheme.typography.labelLarge,
                    color = colorScheme.onSurface,
                )
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .clickable(enabled = hasSelection, onClick = onDelete)
                    .graphicsLayer { alpha = actionAlpha }
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = null,
                    tint = colorScheme.error,
                    modifier = Modifier.size(19.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Delete",
                    style = MaterialTheme.typography.labelLarge,
                    color = colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(
    label: String,
    showPinIcon: Boolean,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (showPinIcon) {
            Icon(
                imageVector = Icons.Rounded.PushPin,
                contentDescription = null,
                tint = colorScheme.primary,
                modifier = Modifier.size(14.dp),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = colorScheme.onSurfaceVariant,
        )
    }
}

private fun formatDateGroupBucket(timestampMillis: Long): String {
    val now = Calendar.getInstance()
    val target = Calendar.getInstance().apply { timeInMillis = timestampMillis }
    val sameYear = now.get(Calendar.YEAR) == target.get(Calendar.YEAR)
    val dayDiff = now.get(Calendar.DAY_OF_YEAR) - target.get(Calendar.DAY_OF_YEAR)
    return when {
        sameYear && dayDiff == 0 -> "Today"
        sameYear && dayDiff == 1 -> "Yesterday"
        sameYear && dayDiff in 2..6 -> "This week"
        sameYear && now.get(Calendar.MONTH) == target.get(Calendar.MONTH) -> "This month"
        else -> "Earlier"
    }
}

@Composable
private fun EmptyNotesState(
    isSearchActive: Boolean,
    searchQuery: String,
    onClearSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = if (isSearchActive) "No matching notes" else "A quiet page",
            style = MaterialTheme.typography.headlineMedium,
            color = colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = if (isSearchActive) {
                "Nothing matched \"$searchQuery\"."
            } else {
                "Tap the new note button below to capture a thought, sketch an outline, or start a list."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (isSearchActive) {
            Spacer(modifier = Modifier.height(14.dp))
            TextButton(onClick = onClearSearch) {
                Text(
                    text = "Clear search",
                    style = MaterialTheme.typography.labelLarge,
                    color = colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun SwipeToDeleteNoteCard(
    note: NoteEntity,
    viewMode: NoteViewMode,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    isDragging: Boolean,
    swipeEnabled: Boolean,
    clickEnabled: Boolean,
    restoreGeneration: Int,
    nowMillis: Long,
    onClick: () -> Unit,
    onSwipeDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val latestOnSwipeDelete by rememberUpdatedState(onSwipeDelete)
    val latestSwipeEnabled by rememberUpdatedState(swipeEnabled)
    val latestNoteId by rememberUpdatedState(note.id)
    val latestRestoreGeneration by rememberUpdatedState(restoreGeneration)

    // Keep swipe state & pointerInput stable across LazyGrid slot recycling so scrolling/staging
    // never cancels/relaunches pointerInput coroutines or reallocates Animatables per card.
    val offsetX = remember { Animatable(0f) }
    var cardWidthPx by remember { mutableFloatStateOf(0f) }
    var boundNoteId by remember { mutableStateOf(note.id) }
    var boundRestoreGeneration by remember { mutableIntStateOf(restoreGeneration) }
    var swipeDirection by remember { mutableIntStateOf(0) }
    var hasPassedThreshold by remember { mutableStateOf(false) }
    var isDeleting by remember { mutableStateOf(false) }
    if (boundNoteId != note.id || boundRestoreGeneration != restoreGeneration) {
        boundNoteId = note.id
        boundRestoreGeneration = restoreGeneration
        if (swipeDirection != 0 || hasPassedThreshold || isDeleting || offsetX.value != 0f) {
            swipeDirection = 0
            hasPassedThreshold = false
            isDeleting = false
            scope.launch {
                offsetX.snapTo(0f)
            }
        }
    }
    val latestIsDeleting by rememberUpdatedState(isDeleting)

    val minThresholdPx = with(density) { 56.dp.toPx() }
    val flingVelocityThresholdPx = with(density) { 800.dp.toPx() }
    val minFlingDistancePx = with(density) { 32.dp.toPx() }
    val revealFadePx = with(density) { 28.dp.toPx() }

    fun currentThresholdPx(): Float = if (cardWidthPx > 0f) {
        (cardWidthPx * 0.37f).coerceAtLeast(minThresholdPx)
    } else {
        minThresholdPx
    }

    // Immediately cancel any horizontal swipe offset if reorder arms or selection mode activates
    if (!swipeEnabled && !isDeleting && (swipeDirection != 0 || offsetX.value != 0f)) {
        LaunchedEffect(swipeEnabled, note.id, restoreGeneration) {
            if (!swipeEnabled && !isDeleting && (swipeDirection != 0 || offsetX.value != 0f)) {
                hasPassedThreshold = false
                swipeDirection = 0
                offsetX.snapTo(0f)
            }
        }
    }

    val isSwiping = swipeDirection != 0

    // Key on Unit so pointerInput NEVER restarts on slot recycling, mid-drag, or selection toggle
    Box(
        modifier = modifier
            .fillMaxWidth()
            .onSizeChanged { cardWidthPx = it.width.toFloat() }
            .zIndex(if (isSwiping && !isDragging) 6f else 0f)
            .pointerInput(Unit) {
                val touchSlop = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    if (!latestSwipeEnabled || latestIsDeleting) return@awaitEachGesture

                    val gestureNoteId = latestNoteId
                    val gestureRestoreGen = latestRestoreGeneration
                    val downPos = down.position
                    var lockedHorizontal = false
                    var initialOverSlop = 0f

                    // Strict horizontal intent gate: abs(dx) > touchSlop AND abs(dx) > abs(dy) * 1.5f
                    // Runs on Initial pass (after parent long-press handler, before NoteCard clickable)
                    // so vertical scrolling, normal taps, and press-and-hold reorder never clash
                    while (true) {
                        val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: return@awaitEachGesture
                        if (
                            change.isConsumed ||
                            change.changedToUpIgnoreConsumed() ||
                            !latestSwipeEnabled ||
                            latestIsDeleting ||
                            latestNoteId != gestureNoteId ||
                            latestRestoreGeneration != gestureRestoreGen
                        ) {
                            return@awaitEachGesture
                        }

                        val dx = change.position.x - downPos.x
                        val dy = change.position.y - downPos.y
                        val absDx = abs(dx)
                        val absDy = abs(dy)

                        if (absDy > touchSlop && absDx <= absDy * 1.5f) {
                            return@awaitEachGesture
                        }
                        if (absDx > touchSlop && absDx > absDy * 1.5f) {
                            lockedHorizontal = true
                            initialOverSlop = dx - sign(dx) * touchSlop
                            change.consume()
                            break
                        }
                    }

                    if (
                        !lockedHorizontal ||
                        !latestSwipeEnabled ||
                        latestIsDeleting ||
                        latestNoteId != gestureNoteId ||
                        latestRestoreGeneration != gestureRestoreGen
                    ) {
                        return@awaitEachGesture
                    }

                    val velocityTracker = VelocityTracker()
                    velocityTracker.addPosition(down.uptimeMillis, downPos)

                    val maxTravel = if (cardWidthPx > 0f) cardWidthPx * 0.95f else 900f
                    var trackedOffset = (offsetX.value + initialOverSlop).coerceIn(-maxTravel, maxTravel)
                    swipeDirection = when {
                        trackedOffset > 0f -> 1
                        trackedOffset < 0f -> -1
                        else -> if (initialOverSlop >= 0f) 1 else -1
                    }
                    hasPassedThreshold = abs(trackedOffset) >= currentThresholdPx()
                    val firstSnap = trackedOffset
                    scope.launch {
                        offsetX.snapTo(firstSnap)
                    }

                    var completed = false
                    while (true) {
                        val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (
                            !latestSwipeEnabled ||
                            latestIsDeleting ||
                            latestNoteId != gestureNoteId ||
                            latestRestoreGeneration != gestureRestoreGen
                        ) {
                            break
                        }
                        if (change.changedToUpIgnoreConsumed()) {
                            change.consume()
                            completed = true
                            break
                        }

                        val delta = change.positionChange()
                        if (delta.x != 0f) {
                            change.consume()
                            velocityTracker.addPosition(change.uptimeMillis, change.position)
                            val limit = if (cardWidthPx > 0f) cardWidthPx * 0.95f else 900f
                            trackedOffset = (trackedOffset + delta.x).coerceIn(-limit, limit)
                            if (trackedOffset > 0.5f && swipeDirection != 1) {
                                swipeDirection = 1
                            } else if (trackedOffset < -0.5f && swipeDirection != -1) {
                                swipeDirection = -1
                            }
                            val passed = abs(trackedOffset) >= currentThresholdPx()
                            if (passed != hasPassedThreshold) {
                                hasPassedThreshold = passed
                                if (passed) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }
                            val snapTarget = trackedOffset
                            scope.launch {
                                offsetX.snapTo(snapTarget)
                            }
                        } else if (delta.y != 0f) {
                            // Consume vertical drift once locked into horizontal swipe so grid doesn't scroll
                            change.consume()
                        }
                    }

                    val stillSameNote = latestNoteId == gestureNoteId && latestRestoreGeneration == gestureRestoreGen
                    if (completed && latestSwipeEnabled && !latestIsDeleting && stillSameNote) {
                        val releasedOffset = trackedOffset
                        val velocityX = velocityTracker.calculateVelocity().x
                        val isFlingDismiss = abs(velocityX) >= flingVelocityThresholdPx &&
                            abs(releasedOffset) >= minFlingDistancePx &&
                            sign(velocityX) == sign(releasedOffset)
                        val shouldDismiss = abs(releasedOffset) >= currentThresholdPx() || isFlingDismiss

                        if (shouldDismiss) {
                            isDeleting = true
                            hasPassedThreshold = true
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            val dir = if (releasedOffset != 0f) sign(releasedOffset) else sign(velocityX)
                            val exitTarget = dir * (if (cardWidthPx > 0f) cardWidthPx * 1.18f else 1000f)
                            scope.launch {
                                offsetX.animateTo(
                                    targetValue = exitTarget,
                                    animationSpec = tween(durationMillis = 165, easing = FastOutSlowInEasing),
                                )
                                if (latestNoteId == gestureNoteId && latestRestoreGeneration == gestureRestoreGen) {
                                    latestOnSwipeDelete()
                                }
                            }
                        } else {
                            hasPassedThreshold = false
                            scope.launch {
                                offsetX.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMediumLow,
                                    ),
                                )
                                if (abs(offsetX.value) < 0.5f) {
                                    swipeDirection = 0
                                }
                            }
                        }
                    } else if (!latestIsDeleting && stillSameNote) {
                        hasPassedThreshold = false
                        scope.launch {
                            offsetX.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMediumLow,
                                ),
                            )
                            if (abs(offsetX.value) < 0.5f) {
                                swipeDirection = 0
                            }
                        }
                    }
                }
            },
    ) {
        if (isSwiping) {
            // Allocate swipe backdrop animations only while actively swiping so normal scroll
            // composition of NoteCards stays lightweight with zero idle coroutine allocations.
            val coralRed = Color(0xFFE06C68)
            val armedBackdrop = coralRed
            val unarmedBackdrop = coralRed.copy(alpha = if (isDark) 0.28f else 0.20f)
            val backdropColor by animateColorAsState(
                targetValue = if (hasPassedThreshold) armedBackdrop else unarmedBackdrop,
                animationSpec = tween(durationMillis = 140),
                label = "swipeBackdropColor",
            )
            val iconTint by animateColorAsState(
                targetValue = if (hasPassedThreshold) Color(0xFF1C1515) else coralRed,
                animationSpec = tween(durationMillis = 140),
                label = "swipeIconTint",
            )
            val iconScale by animateFloatAsState(
                targetValue = if (hasPassedThreshold) 1.15f else 0.92f,
                animationSpec = tween(durationMillis = 140),
                label = "swipeDeleteIconScale",
            )
            val alignment = if (swipeDirection > 0) Alignment.CenterStart else Alignment.CenterEnd
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        alpha = (abs(offsetX.value) / revealFadePx).coerceIn(0f, 1f)
                    }
                    .clip(RoundedCornerShape(20.dp))
                    .background(backdropColor)
                    .padding(horizontal = 20.dp),
                contentAlignment = alignment,
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Delete note",
                    tint = iconTint,
                    modifier = Modifier
                        .size(22.dp)
                        .graphicsLayer {
                            scaleX = iconScale
                            scaleY = iconScale
                        },
                )
            }
        }

        // Pure GPU-layer transform allocated ONLY while actively swiping/deleting so idle cards
        // avoid an extra hardware RenderNode during fast scrolling.
        val swipeLayerModifier = if (isSwiping || isDeleting) {
            Modifier.graphicsLayer {
                val dx = offsetX.value
                translationX = dx
                val width = if (cardWidthPx > 0f) cardWidthPx else size.width.coerceAtLeast(1f)
                val progress = (abs(dx) / width).coerceIn(0f, 1f)
                alpha = (1f - progress * 0.45f).coerceIn(0.35f, 1f)
            }
        } else {
            Modifier
        }
        NoteCard(
            note = note,
            viewMode = viewMode,
            isSelected = isSelected,
            isSelectionMode = isSelectionMode,
            isDragging = isDragging,
            clickEnabled = clickEnabled && !isSwiping && !isDeleting,
            nowMillis = nowMillis,
            onClick = onClick,
            modifier = swipeLayerModifier,
        )
    }
}
