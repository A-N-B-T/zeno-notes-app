package com.example.zenonotes.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridItemInfo
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.zenonotes.R
import com.example.zenonotes.data.auth.AuthUser
import com.example.zenonotes.data.local.NoteEntity
import com.example.zenonotes.data.preferences.NoteSortMode
import com.example.zenonotes.data.preferences.NoteViewMode
import com.example.zenonotes.data.preferences.ThemeMode
import com.example.zenonotes.ui.components.NoteCard
import com.example.zenonotes.ui.components.ScrollEdgeFade
import com.example.zenonotes.ui.components.SettingsBubbleMenuOverlay
import com.example.zenonotes.ui.components.TrashOverlay
import com.example.zenonotes.ui.components.UserAvatarCircle
import com.example.zenonotes.ui.theme.LocalIsDarkTheme
import com.example.zenonotes.ui.theme.ZenoMotion
import com.example.zenonotes.ui.util.NoteFormatters
import com.example.zenonotes.ui.viewmodel.HomeUiState
import com.example.zenonotes.ui.viewmodel.PendingUndoDeletion
import java.util.Calendar
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign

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
    onUndoDelete: () -> Unit,
    onTogglePinSelected: () -> Unit,
    onPersistReorder: (List<NoteEntity>, List<NoteEntity>) -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onRestoreFromTrash: (NoteEntity) -> Unit,
    onPermanentlyDeleteFromTrash: (String) -> Unit,
    onEmptyTrash: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current

    var menuExpanded by remember { mutableStateOf(false) }
    var showTrashOverlay by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    // Layered BackHandler: close trash -> close menu -> clear selection -> clear search
    BackHandler(enabled = showTrashOverlay || menuExpanded || uiState.isSelectionMode || uiState.searchQuery.isNotEmpty()) {
        when {
            showTrashOverlay -> showTrashOverlay = false
            menuExpanded -> menuExpanded = false
            uiState.isSelectionMode -> onClearSelection()
            uiState.searchQuery.isNotEmpty() -> {
                onClearSearch()
                focusManager.clearFocus()
            }
        }
    }

    val gridState = rememberLazyStaggeredGridState()

    // Drag-and-drop overlay state: keeps cards visible and 100% glitch-free while Room commits
    var activeDragId by remember { mutableStateOf<String?>(null) }
    var activeDragIsPinned by remember { mutableStateOf(false) }
    var dragInitialCenter by remember { mutableStateOf(Offset.Zero) }
    var dragTotalDelta by remember { mutableStateOf(Offset.Zero) }
    var dragPointerY by remember { mutableFloatStateOf(0f) }
    var lastSwapTimestamp by remember { mutableLongStateOf(0L) }

    var workingPinned by remember { mutableStateOf<List<NoteEntity>?>(null) }
    var workingRegular by remember { mutableStateOf<List<NoteEntity>?>(null) }
    var pendingCommitOrder by remember { mutableStateOf<List<String>?>(null) }

    // Reconcile pending commit once Room emits matching order (or if note count changes)
    LaunchedEffect(uiState.pinnedNotes, uiState.regularNotes, activeDragId) {
        if (activeDragId == null && pendingCommitOrder != null) {
            val emittedIds = (uiState.pinnedNotes + uiState.regularNotes).map { it.id }
            if (emittedIds == pendingCommitOrder || emittedIds.size != pendingCommitOrder?.size) {
                workingPinned = null
                workingRegular = null
                pendingCommitOrder = null
            }
        }
    }

    val displayedPinned = workingPinned ?: uiState.pinnedNotes
    val displayedRegular = workingRegular ?: uiState.regularNotes

    val latestPinned by rememberUpdatedState(displayedPinned)
    val latestRegular by rememberUpdatedState(displayedRegular)
    val latestSelectionMode by rememberUpdatedState(uiState.isSelectionMode)
    val latestSearchQuery by rememberUpdatedState(uiState.searchQuery)
    val latestOnToggleSelection by rememberUpdatedState(onToggleSelection)
    val latestOnClearSelection by rememberUpdatedState(onClearSelection)
    val latestOnPersistReorder by rememberUpdatedState(onPersistReorder)

    // Track grid container coordinates; read settled non-animating slot rects directly from layoutInfo
    var gridCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val contentStartPaddingPx = with(density) { 16.dp.toPx() }

    fun LazyStaggeredGridItemInfo.toSlotRect(): Rect {
        val left = offset.x.toFloat() + contentStartPaddingPx
        val top = offset.y.toFloat() + gridState.layoutInfo.beforeContentPadding.toFloat()
        return Rect(
            left = left,
            top = top,
            right = left + size.width.toFloat(),
            bottom = top + size.height.toFloat(),
        )
    }

    fun visibleNoteSlotRects(): Map<String, Rect> {
        val result = HashMap<String, Rect>()
        for (info in gridState.layoutInfo.visibleItemsInfo) {
            val key = info.key as? String ?: continue
            if (key.startsWith("section_header_")) continue
            result[key] = info.toSlotRect()
        }
        return result
    }

    // Smooth edge auto-scroll during active drag
    LaunchedEffect(activeDragId) {
        if (activeDragId == null) return@LaunchedEffect
        val edgeZonePx = with(density) { 88.dp.toPx() }
        val maxStepPx = with(density) { 12.dp.toPx() }
        while (activeDragId != null) {
            val gridHeight = gridCoords?.size?.height?.toFloat() ?: 0f
            if (gridHeight > 0f) {
                val scrollAmount = when {
                    dragPointerY < edgeZonePx -> -maxStepPx * (1f - (dragPointerY / edgeZonePx).coerceIn(0f, 1f))
                    dragPointerY > gridHeight - edgeZonePx -> maxStepPx * (1f - ((gridHeight - dragPointerY) / edgeZonePx).coerceIn(0f, 1f))
                    else -> 0f
                }
                if (scrollAmount != 0f) {
                    val consumed = gridState.scrollBy(scrollAmount)
                    if (consumed != 0f) {
                        dragInitialCenter = dragInitialCenter.copy(y = dragInitialCenter.y - consumed)
                    }
                }
            }
            delay(16L)
        }
    }

    val columns = when (uiState.preferences.viewMode) {
        NoteViewMode.LIST -> 1
        NoteViewMode.ADAPTIVE, NoteViewMode.GRID -> 2
    }

    val statusTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val headerContentHeight = 76.dp
    val bottomDockClearance = 116.dp

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.surface),
    ) {
        if (!uiState.isLoading && displayedPinned.isEmpty() && displayedRegular.isEmpty()) {
            EmptyNotesState(
                isSearchActive = uiState.searchQuery.isNotBlank(),
                searchQuery = uiState.searchQuery,
                onClearSearch = onClearSearch,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 32.dp),
            )
        } else {
            val dragThresholdPx = with(density) { 10.dp.toPx() }
            val touchSlopPx = with(density) { 14.dp.toPx() }
            val minMoveBetweenSwapsPx = with(density) { 12.dp.toPx() }
            val reenterUnlockDistancePx = with(density) { 36.dp.toPx() }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .onGloballyPositioned { gridCoords = it }
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            val downPos = down.position
                            val pointerId = down.id

                            // Wait for long press (~380ms) without breaking normal clicks or scrolling
                            var movedEarly = false
                            var liftedEarly = false
                            withTimeoutOrNull(380L) {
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

                            // Determine which note card was long-pressed using true settled slot rects
                            val initialSlots = visibleNoteSlotRects()
                            val hitEntry = initialSlots.entries.firstOrNull { (_, rect) ->
                                rect.contains(downPos)
                            } ?: return@awaitEachGesture

                            val hitNoteId = hitEntry.key
                            val hitRect = hitEntry.value
                            val isPinnedSection = latestPinned.any { it.id == hitNoteId }
                            val inRegularSection = latestRegular.any { it.id == hitNoteId }
                            if (!isPinnedSection && !inRegularSection) return@awaitEachGesture

                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)

                            val wasAlreadyInSelectionMode = latestSelectionMode
                            // Immediately enter selection mode (or toggle selection) on hold — before finger release
                            latestOnToggleSelection(hitNoteId)

                            val canReorder = !wasAlreadyInSelectionMode && latestSearchQuery.isBlank()
                            var startedDragging = false
                            var accumulatedDrag = Offset.Zero
                            var lastSwapPointerPos = Offset.Unspecified
                            var lockedTargetId: String? = null

                            while (true) {
                                val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                                val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                if (change.changedToUpIgnoreConsumed()) {
                                    change.consume()
                                    break
                                }

                                val delta = change.positionChange()
                                if (delta != Offset.Zero) {
                                    accumulatedDrag += delta
                                    if (!startedDragging && canReorder && accumulatedDrag.getDistance() > dragThresholdPx) {
                                        startedDragging = true
                                        latestOnClearSelection()
                                        activeDragId = hitNoteId
                                        activeDragIsPinned = isPinnedSection
                                        dragInitialCenter = hitRect.center
                                        dragTotalDelta = accumulatedDrag
                                        dragPointerY = change.position.y
                                        workingPinned = latestPinned
                                        workingRegular = latestRegular
                                        lastSwapTimestamp = 0L
                                        lastSwapPointerPos = Offset.Unspecified
                                        lockedTargetId = null
                                    }

                                    if (startedDragging) {
                                        change.consume()
                                        dragTotalDelta = accumulatedDrag
                                        val pointerPos = change.position
                                        dragPointerY = pointerPos.y

                                        val slotRects = visibleNoteSlotRects()

                                        // Unlock the previously swapped card only after leaving it or intentionally reversing back into it
                                        if (lockedTargetId != null) {
                                            val lockedRect = slotRects[lockedTargetId]
                                            if (lockedRect == null || !lockedRect.contains(pointerPos)) {
                                                lockedTargetId = null
                                            } else if (lastSwapPointerPos != Offset.Unspecified) {
                                                val movedSinceSwap = (pointerPos - lastSwapPointerPos).getDistance()
                                                val distAtSwapToNewCenter = (lastSwapPointerPos - lockedRect.center).getDistance()
                                                val currentDistToNewCenter = (pointerPos - lockedRect.center).getDistance()
                                                if (movedSinceSwap >= reenterUnlockDistancePx &&
                                                    currentDistToNewCenter < distAtSwapToNewCenter - minMoveBetweenSwapsPx
                                                ) {
                                                    lockedTargetId = null
                                                }
                                            }
                                        }

                                        val nowMs = System.currentTimeMillis()
                                        val movedEnoughSinceLastSwap = lastSwapPointerPos == Offset.Unspecified ||
                                            (pointerPos - lastSwapPointerPos).getDistance() >= minMoveBetweenSwapsPx

                                        if (nowMs - lastSwapTimestamp >= 220L && movedEnoughSinceLastSwap) {
                                            val sectionList = if (activeDragIsPinned) {
                                                workingPinned ?: latestPinned
                                            } else {
                                                workingRegular ?: latestRegular
                                            }
                                            val fromIndex = sectionList.indexOfFirst { it.id == hitNoteId }

                                            // Match against inset core of settled non-animating slot rects
                                            val targetEntry = slotRects.entries.firstOrNull { (candidateId, rect) ->
                                                if (candidateId == hitNoteId || candidateId == lockedTargetId) return@firstOrNull false
                                                if (sectionList.none { it.id == candidateId }) return@firstOrNull false
                                                val insetX = rect.width * 0.14f
                                                val insetY = rect.height * 0.16f
                                                val coreRect = Rect(
                                                    left = rect.left + insetX,
                                                    top = rect.top + insetY,
                                                    right = rect.right - insetX,
                                                    bottom = rect.bottom - insetY,
                                                )
                                                coreRect.contains(pointerPos)
                                            }

                                            if (targetEntry != null && fromIndex >= 0) {
                                                val targetId = targetEntry.key
                                                val toIndex = sectionList.indexOfFirst { it.id == targetId }
                                                if (toIndex >= 0 && toIndex != fromIndex) {
                                                    val savedFirstIndex = gridState.firstVisibleItemIndex
                                                    val savedFirstOffset = gridState.firstVisibleItemScrollOffset

                                                    val mutable = sectionList.toMutableList()
                                                    val movedItem = mutable.removeAt(fromIndex)
                                                    mutable.add(toIndex, movedItem)
                                                    if (activeDragIsPinned) {
                                                        workingPinned = mutable
                                                    } else {
                                                        workingRegular = mutable
                                                    }

                                                    // Anchor scroll offset so moving the first visible key never jumps the grid
                                                    gridState.requestScrollToItem(savedFirstIndex, savedFirstOffset)

                                                    lastSwapTimestamp = nowMs
                                                    lastSwapPointerPos = pointerPos
                                                    lockedTargetId = targetId
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (startedDragging) {
                                val finalPinned = workingPinned ?: latestPinned
                                val finalRegular = workingRegular ?: latestRegular
                                pendingCommitOrder = (finalPinned + finalRegular).map { it.id }
                                activeDragId = null
                                dragTotalDelta = Offset.Zero
                                latestOnPersistReorder(finalPinned, finalRegular)
                            }
                        }
                    },
            ) {
                val calmPlacementSpec = remember { ZenoMotion.cardPlacementSpec }
                val shouldGroupByDate = uiState.preferences.groupByDate &&
                    (uiState.preferences.sortMode == NoteSortMode.CREATED || uiState.preferences.sortMode == NoteSortMode.UPDATED) &&
                    activeDragId == null

                LazyVerticalStaggeredGrid(
                    columns = StaggeredGridCells.Fixed(columns),
                    state = gridState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = statusTopPadding + headerContentHeight + 12.dp,
                        bottom = navBottomPadding + bottomDockClearance,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalItemSpacing = 12.dp,
                ) {
                    if (displayedPinned.isNotEmpty()) {
                        item(
                            key = "section_header_pinned",
                            span = StaggeredGridItemSpan.FullLine,
                        ) {
                            SectionHeader(
                                label = "Pinned",
                                showPinIcon = true,
                            )
                        }

                        items(
                            items = displayedPinned,
                            key = { it.id },
                        ) { note ->
                            val isDragging = activeDragId == note.id
                            val currentRect = if (isDragging) {
                                gridState.layoutInfo.visibleItemsInfo
                                    .firstOrNull { it.key == note.id }
                                    ?.toSlotRect()
                            } else {
                                null
                            }
                            val translation = if (isDragging && currentRect != null) {
                                (dragInitialCenter + dragTotalDelta) - currentRect.center
                            } else {
                                Offset.Zero
                            }

                            SwipeToDeleteNoteCard(
                                note = note,
                                viewMode = uiState.preferences.viewMode,
                                isSelected = note.id in uiState.selectedNoteIds,
                                isDragging = isDragging,
                                swipeEnabled = !uiState.isSelectionMode && activeDragId == null,
                                restoreGeneration = uiState.restoreGeneration,
                                onClick = {
                                    if (uiState.isSelectionMode) {
                                        onToggleSelection(note.id)
                                    } else {
                                        onNoteClick(note.id)
                                    }
                                },
                                onSwipeDelete = { onSwipeDeleteNote(note) },
                                modifier = Modifier
                                    .then(
                                        if (!isDragging) {
                                            Modifier.animateItem(
                                                fadeInSpec = null,
                                                fadeOutSpec = null,
                                                placementSpec = calmPlacementSpec,
                                            )
                                        } else {
                                            Modifier
                                        },
                                    )
                                    .zIndex(if (isDragging) 12f else 0f)
                                    .graphicsLayer {
                                        translationX = translation.x
                                        translationY = translation.y
                                    },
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
                                ) {
                                    SectionHeader(
                                        label = bucketLabel,
                                        showPinIcon = false,
                                        modifier = Modifier.padding(top = 8.dp),
                                    )
                                }

                                items(
                                    items = bucketNotes,
                                    key = { it.id },
                                ) { note ->
                                    SwipeToDeleteNoteCard(
                                        note = note,
                                        viewMode = uiState.preferences.viewMode,
                                        isSelected = note.id in uiState.selectedNoteIds,
                                        isDragging = false,
                                        swipeEnabled = !uiState.isSelectionMode && activeDragId == null,
                                        restoreGeneration = uiState.restoreGeneration,
                                        onClick = {
                                            if (uiState.isSelectionMode) {
                                                onToggleSelection(note.id)
                                            } else {
                                                onNoteClick(note.id)
                                            }
                                        },
                                        onSwipeDelete = { onSwipeDeleteNote(note) },
                                        modifier = Modifier.animateItem(
                                            fadeInSpec = ZenoMotion.glideTween(280),
                                            fadeOutSpec = ZenoMotion.glideExitTween(220),
                                            placementSpec = calmPlacementSpec,
                                        ),
                                    )
                                }
                            }
                        } else {
                            if (displayedPinned.isNotEmpty()) {
                                item(
                                    key = "section_header_notes",
                                    span = StaggeredGridItemSpan.FullLine,
                                ) {
                                    SectionHeader(
                                        label = "Notes",
                                        showPinIcon = false,
                                        modifier = Modifier.padding(top = 8.dp),
                                    )
                                }
                            }

                            items(
                                items = displayedRegular,
                                key = { it.id },
                            ) { note ->
                                val isDragging = activeDragId == note.id
                                val currentRect = if (isDragging) {
                                    gridState.layoutInfo.visibleItemsInfo
                                        .firstOrNull { it.key == note.id }
                                        ?.toSlotRect()
                                } else {
                                    null
                                }
                                val translation = if (isDragging && currentRect != null) {
                                    (dragInitialCenter + dragTotalDelta) - currentRect.center
                                } else {
                                    Offset.Zero
                                }

                                SwipeToDeleteNoteCard(
                                    note = note,
                                    viewMode = uiState.preferences.viewMode,
                                    isSelected = note.id in uiState.selectedNoteIds,
                                    isDragging = isDragging,
                                    swipeEnabled = !uiState.isSelectionMode && activeDragId == null,
                                    restoreGeneration = uiState.restoreGeneration,
                                    onClick = {
                                        if (uiState.isSelectionMode) {
                                            onToggleSelection(note.id)
                                        } else {
                                            onNoteClick(note.id)
                                        }
                                    },
                                    onSwipeDelete = { onSwipeDeleteNote(note) },
                                    modifier = Modifier
                                        .then(
                                            if (!isDragging) {
                                                Modifier.animateItem(
                                                    fadeInSpec = null,
                                                    fadeOutSpec = null,
                                                    placementSpec = calmPlacementSpec,
                                                )
                                            } else {
                                                Modifier
                                            },
                                        )
                                        .zIndex(if (isDragging) 12f else 0f)
                                        .graphicsLayer {
                                            translationX = translation.x
                                            translationY = translation.y
                                        },
                                )
                            }
                        }
                    }
                }
            }
        }

        // Translucent top fading background + floating header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .background(ScrollEdgeFade.topBrush(colorScheme.surface))
                .statusBarsPadding()
                .padding(start = 18.dp, end = 16.dp, top = 12.dp, bottom = 38.dp),
        ) {
            AnimatedContent(
                targetState = uiState.isSelectionMode,
                transitionSpec = {
                    (fadeIn(ZenoMotion.glideTween(300)) + slideInVertically(ZenoMotion.glideTween(300)) { -it / 4 }) togetherWith
                        (fadeOut(ZenoMotion.glideExitTween(220)) + slideOutVertically(ZenoMotion.glideExitTween(220)) { -it / 4 })
                },
                label = "topBarTransition",
            ) { selectionMode ->
                if (selectionMode) {
                    SelectionTopBar(
                        selectedCount = uiState.selectedNoteIds.size,
                        onSelectAll = onSelectAll,
                        onCancel = onClearSelection,
                    )
                } else {
                    HomeTopBar(
                        noteCount = uiState.totalNoteCount,
                        viewMode = uiState.preferences.viewMode,
                        authUser = uiState.authUser,
                        onCycleViewMode = onCycleViewMode,
                        onOpenMenu = { menuExpanded = !menuExpanded },
                    )
                }
            }
        }

        // Translucent bottom fading background + floating bottom dock
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .imePadding()
                .background(ScrollEdgeFade.bottomBrush(colorScheme.surface))
                .windowInsetsPadding(WindowInsets.navigationBars.exclude(WindowInsets.ime))
                .padding(start = 16.dp, end = 16.dp, top = 44.dp, bottom = 18.dp),
        ) {
            AnimatedContent(
                targetState = uiState.isSelectionMode,
                transitionSpec = {
                    (fadeIn(ZenoMotion.glideTween(300)) + slideInVertically(ZenoMotion.glideTween(300)) { it / 4 }) togetherWith
                        (fadeOut(ZenoMotion.glideExitTween(220)) + slideOutVertically(ZenoMotion.glideExitTween(220)) { it / 4 })
                },
                label = "bottomDockTransition",
            ) { selectionMode ->
                if (selectionMode) {
                    val selectedNotes = uiState.allVisibleNotes.filter { it.id in uiState.selectedNoteIds }
                    val allPinned = selectedNotes.isNotEmpty() && selectedNotes.all { it.isPinned }
                    SelectionBottomBar(
                        allPinned = allPinned,
                        onTogglePin = onTogglePinSelected,
                        onDelete = { showDeleteConfirm = true },
                    )
                } else {
                    FloatingSearchAndCreateDock(
                        searchQuery = uiState.searchQuery,
                        isDark = isDark,
                        onSearchQueryChange = onSearchQueryChange,
                        onClearSearch = onClearSearch,
                        onCreateNote = onCreateNote,
                    )
                }
            }
        }
        // Pill-shaped Undo popup rising cleanly from the bottom above the floating dock
        var lastUndoSnapshot by remember { mutableStateOf<PendingUndoDeletion?>(null) }
        if (uiState.pendingUndo != null) {
            lastUndoSnapshot = uiState.pendingUndo
        }
        AnimatedVisibility(
            visible = uiState.pendingUndo != null,
            enter = slideInVertically(
                animationSpec = ZenoMotion.glideTween(360),
                initialOffsetY = { it / 2 },
            ) + fadeIn(ZenoMotion.glideTween(280)),
            exit = slideOutVertically(
                animationSpec = ZenoMotion.glideExitTween(250),
                targetOffsetY = { it / 2 },
            ) + fadeOut(ZenoMotion.glideExitTween(200)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .imePadding()
                .windowInsetsPadding(WindowInsets.navigationBars.exclude(WindowInsets.ime))
                .padding(start = 20.dp, end = 20.dp, bottom = 84.dp)
                .zIndex(20f),
        ) {
            val undoData = uiState.pendingUndo ?: lastUndoSnapshot
            if (undoData != null) {
                UndoDeletePill(
                    message = undoData.message,
                    isDark = isDark,
                    onUndo = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onUndoDelete()
                    },
                )
            }
        }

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
            onExportJson = onExportJson,
            onImportJson = onImportJson,
            onOpenTrash = { showTrashOverlay = true },
            modifier = Modifier.zIndex(30f),
        )

        // Full-screen gliding Trash overlay
        TrashOverlay(
            visible = showTrashOverlay,
            trashedNotes = uiState.trashedNotes,
            onClose = { showTrashOverlay = false },
            onRestoreNote = onRestoreFromTrash,
            onPermanentlyDeleteNote = onPermanentlyDeleteFromTrash,
            onEmptyTrash = onEmptyTrash,
            modifier = Modifier.zIndex(40f),
        )
    }

    if (showDeleteConfirm) {
        val count = uiState.selectedNoteIds.size
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = if (isDark) colorScheme.surfaceContainerHigh else colorScheme.surfaceContainerLowest,
            title = {
                Text(
                    text = if (count == 1) "Delete note?" else "Delete $count notes?",
                    style = MaterialTheme.typography.headlineMedium,
                )
            },
            text = {
                Text(
                    text = "This removes the selected notes from your device.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteSelected()
                    },
                ) {
                    Text(
                        text = "Delete",
                        color = colorScheme.error,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(
                        text = "Cancel",
                        color = colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            },
        )
    }
}

@Composable
private fun HomeTopBar(
    noteCount: Int,
    viewMode: NoteViewMode,
    authUser: AuthUser?,
    onCycleViewMode: () -> Unit,
    onOpenMenu: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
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
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val viewIcon = when (viewMode) {
                NoteViewMode.ADAPTIVE -> Icons.Rounded.Dashboard
                NoteViewMode.LIST -> Icons.Rounded.ViewAgenda
                NoteViewMode.GRID -> Icons.Rounded.GridView
            }
            CircleIconButton(
                onClick = onCycleViewMode,
                contentDescription = "Switch view mode (${viewMode.label})",
            ) {
                AnimatedContent(
                    targetState = viewIcon,
                    transitionSpec = {
                        (fadeIn(ZenoMotion.glideTween(260)) + scaleIn(ZenoMotion.glideTween(260), initialScale = 0.82f)) togetherWith
                            (fadeOut(ZenoMotion.glideExitTween(180)) + scaleOut(ZenoMotion.glideExitTween(180), targetScale = 0.82f))
                    },
                    label = "viewModeIcon",
                ) { icon ->
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            CircleIconButton(
                onClick = onOpenMenu,
                contentDescription = if (authUser != null) {
                    "Open account and settings menu (${authUser.resolvedName})"
                } else {
                    "Open settings menu"
                },
            ) {
                AnimatedContent(
                    targetState = authUser,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                    label = "accountAvatarButton",
                ) { user ->
                    if (user != null) {
                        UserAvatarCircle(
                            user = user,
                            size = 40.dp,
                            borderWidth = 1.5.dp,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = null,
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectionTopBar(
    selectedCount: Int,
    onSelectAll: () -> Unit,
    onCancel: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Surface(
            onClick = onSelectAll,
            shape = CircleShape,
            color = colorScheme.surfaceContainer,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.DoneAll,
                    contentDescription = "Select all",
                    tint = colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "$selectedCount selected",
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

@Composable
private fun FloatingSearchAndCreateDock(
    searchQuery: String,
    isDark: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onClearSearch: () -> Unit,
    onCreateNote: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current
    val dockShadow = if (isDark) Color.Black.copy(alpha = 0.52f) else Color(0xFF23201D).copy(alpha = 0.14f)
    val searchBg = if (isDark) colorScheme.surfaceContainerHigh else colorScheme.surfaceContainerLowest

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            modifier = Modifier
                .weight(1f)
                .height(52.dp)
                .shadow(
                    elevation = 14.dp,
                    shape = CircleShape,
                    ambientColor = dockShadow,
                    spotColor = dockShadow,
                ),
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
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = "Search notes",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.outline,
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = colorScheme.onSurface),
                        cursorBrush = SolidColor(colorScheme.primary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics { contentDescription = "Search notes" },
                    )
                }
                if (searchQuery.isNotEmpty()) {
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

        // Circular icon-only "New Note" button
        Surface(
            onClick = onCreateNote,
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
    }
}

@Composable
private fun SelectionBottomBar(
    allPinned: Boolean,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val dockShadow = if (isDark) Color.Black.copy(alpha = 0.52f) else Color(0xFF23201D).copy(alpha = 0.14f)
    val dockBg = if (isDark) colorScheme.surfaceContainerHigh else colorScheme.surfaceContainerLowest

    Surface(
        modifier = Modifier
            .fillMaxWidth()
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
                    .clickable(onClick = onTogglePin)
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
                    .clickable(onClick = onDelete)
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

@Composable
private fun CircleIconButton(
    onClick: () -> Unit,
    contentDescription: String,
    content: @Composable () -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val buttonShadow = if (isDark) Color.Black.copy(alpha = 0.44f) else Color(0xFF23201D).copy(alpha = 0.14f)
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
        color = colorScheme.surfaceContainer,
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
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
    isDragging: Boolean,
    swipeEnabled: Boolean,
    restoreGeneration: Int,
    onClick: () -> Unit,
    onSwipeDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val latestOnSwipeDelete by rememberUpdatedState(onSwipeDelete)

    val offsetX = remember(note.id, restoreGeneration) { Animatable(0f) }
    var cardWidthPx by remember { mutableFloatStateOf(0f) }
    var hasPassedThreshold by remember(note.id, restoreGeneration) { mutableStateOf(false) }
    var isDeleting by remember(note.id, restoreGeneration) { mutableStateOf(false) }

    val minThresholdPx = with(density) { 68.dp.toPx() }
    fun currentThresholdPx(): Float = if (cardWidthPx > 0f) {
        (cardWidthPx * 0.40f).coerceAtLeast(minThresholdPx)
    } else {
        minThresholdPx
    }

    val currentOffset = offsetX.value
    val isSwiping = abs(currentOffset) > 0.5f

    // Coral red matching the reference delete button (#E06C68)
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

    Box(
        modifier = modifier
            .fillMaxWidth()
            .onSizeChanged { cardWidthPx = it.width.toFloat() }
            .zIndex(if (isSwiping && !isDragging) 6f else 0f)
            .pointerInput(swipeEnabled, note.id, restoreGeneration, isDeleting) {
                if (!swipeEnabled || isDeleting) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = {
                        hasPassedThreshold = abs(offsetX.value) >= currentThresholdPx()
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        val maxTravel = if (cardWidthPx > 0f) cardWidthPx * 0.92f else 900f
                        val nextOffset = (offsetX.value + dragAmount).coerceIn(-maxTravel, maxTravel)
                        val passed = abs(nextOffset) >= currentThresholdPx()
                        if (passed != hasPassedThreshold) {
                            hasPassedThreshold = passed
                            if (passed) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        }
                        scope.launch {
                            offsetX.snapTo(nextOffset)
                        }
                    },
                    onDragCancel = {
                        hasPassedThreshold = false
                        scope.launch {
                            offsetX.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMedium,
                                ),
                            )
                        }
                    },
                    onDragEnd = {
                        val releasedOffset = offsetX.value
                        if (abs(releasedOffset) >= currentThresholdPx() && !isDeleting) {
                            isDeleting = true
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            val exitTarget = sign(releasedOffset) * (if (cardWidthPx > 0f) cardWidthPx * 1.15f else 1000f)
                            scope.launch {
                                offsetX.animateTo(
                                    targetValue = exitTarget,
                                    animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                                )
                                latestOnSwipeDelete()
                            }
                        } else {
                            hasPassedThreshold = false
                            scope.launch {
                                offsetX.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMedium,
                                    ),
                                )
                            }
                        }
                    },
                )
            },
    ) {
        if (isSwiping) {
            val alignment = if (currentOffset > 0f) Alignment.CenterStart else Alignment.CenterEnd
            Box(
                modifier = Modifier
                    .matchParentSize()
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

        NoteCard(
            note = note,
            viewMode = viewMode,
            isSelected = isSelected,
            isDragging = isDragging,
            onClick = onClick,
            modifier = Modifier.graphicsLayer {
                translationX = currentOffset
            },
        )
    }
}

@Composable
private fun UndoDeletePill(
    message: String,
    isDark: Boolean,
    onUndo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val pillShadow = if (isDark) Color.Black.copy(alpha = 0.42f) else Color(0xFF23201D).copy(alpha = 0.16f)
    val undoBg = if (isDark) {
        colorScheme.inverseOnSurface.copy(alpha = 0.11f)
    } else {
        colorScheme.inverseOnSurface.copy(alpha = 0.14f)
    }
    val undoBorder = if (isDark) {
        colorScheme.inverseOnSurface.copy(alpha = 0.14f)
    } else {
        colorScheme.inversePrimary.copy(alpha = 0.24f)
    }
    val undoTextColor = if (isDark) Color(0xFF4A392B) else colorScheme.inversePrimary

    Surface(
        modifier = modifier.shadow(
            elevation = 8.dp,
            shape = CircleShape,
            ambientColor = pillShadow,
            spotColor = pillShadow,
        ),
        shape = CircleShape,
        color = colorScheme.inverseSurface,
        contentColor = colorScheme.inverseOnSurface,
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.inverseOnSurface,
            )

            Surface(
                onClick = onUndo,
                shape = CircleShape,
                color = undoBg,
                border = BorderStroke(0.75.dp, undoBorder),
                modifier = Modifier.semantics { contentDescription = "Undo delete" },
            ) {
                Text(
                    text = "Undo",
                    style = MaterialTheme.typography.labelMedium,
                    color = undoTextColor,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
    }
}
