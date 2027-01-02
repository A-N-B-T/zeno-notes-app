package com.example.zenonotes.ui.editor

import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.zenonotes.data.local.ChecklistItem
import com.example.zenonotes.data.local.ChecklistOperations
import com.example.zenonotes.data.local.RichTextSpan
import com.example.zenonotes.data.local.RichTextSpanEngine
import com.example.zenonotes.data.local.RichTextStyle
import com.example.zenonotes.ui.theme.ZenoMotion
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

private const val EMPTY_FIELD_SENTINEL = "\u200B"
private const val SPLIT_ECHO_GUARD_MS = 240L
private const val CHECKLIST_ROW_MOTION_MS = 280
private val CHECKLIST_ROW_MOTION_EASING = CubicBezierEasing(0.22f, 0.0f, 0.12f, 1.0f)
private val CHECKLIST_ACCORDION_EASING = CubicBezierEasing(0.20f, 0.0f, 0.08f, 1.0f)
private val DRAG_HANDLE_SLOT_WIDTH = 28.dp

private class AnimatedChecklistEntry(
    val id: String,
    initialItem: ChecklistItem,
    initialVisible: Boolean,
) {
    var item by mutableStateOf(initialItem)
    var isExiting by mutableStateOf(false)
    var exitCheckedVisual by mutableStateOf(initialItem.isChecked)
    val visibleState = MutableTransitionState(initialVisible)
}

private data class ChecklistRowMetrics(
    val topPx: Float,
    val heightPx: Float,
)

/**
 * Reconciles an animated display list of checklist entries against [targetItems], keeping
 * exiting rows anchored in-place while they shrink/fade out and inserting newly added rows
 * with smooth expand/fade enter transitions.
 */
private fun reconcileAnimatedEntries(
    entries: MutableList<AnimatedChecklistEntry>,
    targetItems: List<ChecklistItem>,
    allItemsById: Map<String, ChecklistItem>,
    animateAdditions: Boolean,
    collapseExitingRows: Boolean,
) {
    val targetById = targetItems.associateBy { it.id }
    val existingById = entries.associateBy { it.id }

    // Remember each exiting entry's immediate predecessor so exiting rows collapse right in-place
    val anchorAfterId = HashMap<String, String?>(entries.size)
    var prevId: String? = null
    for (entry in entries) {
        if (entry.id !in targetById) {
            anchorAfterId[entry.id] = prevId
        }
        prevId = entry.id
    }

    // Update live state for existing entries
    for (entry in entries) {
        val target = targetById[entry.id]
        if (target != null) {
            entry.item = target
            entry.isExiting = false
            entry.exitCheckedVisual = target.isChecked
            entry.visibleState.targetState = true
        } else {
            val globalLatest = allItemsById[entry.id]
            if (globalLatest != null) {
                entry.item = globalLatest
                entry.exitCheckedVisual = globalLatest.isChecked
            }
            entry.isExiting = true
            if (collapseExitingRows) {
                entry.visibleState.targetState = false
            }
        }
    }

    // Group exiting entries by their anchor predecessor (preserving relative order)
    val exitingEntries = entries.filter { it.isExiting }
    val exitingByAnchor = LinkedHashMap<String?, MutableList<AnimatedChecklistEntry>>()
    for (exiting in exitingEntries) {
        val anchor = anchorAfterId[exiting.id]
        exitingByAnchor.getOrPut(anchor) { mutableListOf() }.add(exiting)
    }

    val rebuilt = ArrayList<AnimatedChecklistEntry>(targetItems.size + exitingEntries.size)
    val emittedIds = HashSet<String>(targetItems.size + exitingEntries.size)

    fun appendChainedExitingAfter(anchorKey: String?) {
        val queue = ArrayDeque<String?>()
        queue.add(anchorKey)
        while (queue.isNotEmpty()) {
            val key = queue.removeFirst()
            val bucket = exitingByAnchor.remove(key) ?: continue
            for (exiting in bucket) {
                if (emittedIds.add(exiting.id)) {
                    rebuilt.add(exiting)
                    queue.add(exiting.id)
                }
            }
        }
    }

    // Exiting rows that were at the very top of the section
    appendChainedExitingAfter(null)

    for (target in targetItems) {
        val entry = existingById[target.id] ?: AnimatedChecklistEntry(
            id = target.id,
            initialItem = target,
            initialVisible = !animateAdditions,
        ).apply {
            visibleState.targetState = true
        }
        if (emittedIds.add(entry.id)) {
            rebuilt.add(entry)
        }
        appendChainedExitingAfter(entry.id)
    }

    // Append any remaining exiting rows whose anchor was itself removed earlier
    for (exiting in exitingEntries) {
        if (emittedIds.add(exiting.id)) {
            rebuilt.add(exiting)
        }
    }

    val orderChanged = rebuilt.size != entries.size ||
        rebuilt.indices.any { idx -> entries[idx].id != rebuilt[idx].id }
    if (orderChanged) {
        entries.clear()
        entries.addAll(rebuilt)
    }
}

/**
 * Interactive checklist section for the Note Editor.
 * Keeps Zeno's exact original layout and visual styling (flush-left checkboxes, "+ List item",
 * and collapsible "Completed (N)" section) with 0dp drag handles by default; when [isReorderMode]
 * is toggled ON via the top app bar, smoothly expands 6-dot drag handles on the left of each item
 * for live drag-and-drop reordering.
 */
@Composable
fun NoteChecklistSection(
    noteId: String,
    items: List<ChecklistItem>,
    isDark: Boolean,
    fontSizeSp: Int,
    typingStyle: RichTextStyle,
    isReorderMode: Boolean = false,
    hideCursorHandles: Boolean = false,
    focusedItemId: String?,
    pendingFocusItemId: String?,
    pendingSelectionOverride: Pair<String, TextRange>? = null,
    focusRequestNonce: Int,
    externalChecklistVersion: Int = 0,
    isCompletedExpanded: Boolean,
    onToggleCompletedExpanded: () -> Unit,
    onToggleItem: (String) -> Unit,
    onItemContentChange: (itemId: String, newText: String, newSpans: List<RichTextSpan>, newSelection: TextRange) -> Unit,
    onSelectionChange: (itemId: String, selection: TextRange) -> Unit,
    onAddItemAfter: (afterItemId: String?, initialText: String, initialSpans: List<RichTextSpan>) -> Unit,
    onSplitItem: (
        itemId: String,
        beforeText: String,
        beforeSpans: List<RichTextSpan>,
        afterText: String,
        afterSpans: List<RichTextSpan>,
        insertAfterItemId: String?,
    ) -> Unit,
    onRemoveItem: (String) -> Unit,
    onBackspaceEmptyItem: (String) -> Unit,
    onBackspaceAtStartNonEmpty: (String) -> Unit,
    onBeginReorder: () -> Unit = {},
    onReorderActiveItem: (fromActiveIndex: Int, toActiveIndex: Int) -> Unit = { _, _ -> },
    onReorderCompletedItem: (fromCompletedIndex: Int, toCompletedIndex: Int) -> Unit = { _, _ -> },
    onFinishReorder: () -> Unit = {},
    onDragActiveChanged: (Boolean) -> Unit = {},
    onDismissKeyboardForDrag: () -> Unit = {},
    onRowFocused: (itemId: String, selection: TextRange) -> Unit,
    onRowBlurred: (String) -> Unit,
    onPendingFocusConsumed: (String) -> Unit,
    onPendingSelectionConsumed: (String) -> Unit,
    onFocusedRowBoundsInRoot: ((Float, Float) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return

    val colorScheme = MaterialTheme.colorScheme
    val allItemsById = remember(items) { items.associateBy { it.id } }
    val activeItems = remember(items) { ChecklistOperations.activeItems(items) }
    val completedItems = remember(items) { ChecklistOperations.completedItems(items) }

    // Animated entry lists keyed by noteId so opening an existing note never plays spurious enter animations
    val activeEntries = remember(noteId) { mutableStateListOf<AnimatedChecklistEntry>() }
    var activeInitialized by remember(noteId) { mutableStateOf(false) }
    var lastActiveTarget by remember(noteId) { mutableStateOf<List<ChecklistItem>>(emptyList()) }

    if (!activeInitialized) {
        activeInitialized = true
        lastActiveTarget = activeItems
        activeItems.forEach { activeEntries.add(AnimatedChecklistEntry(it.id, it, initialVisible = true)) }
    } else if (lastActiveTarget != activeItems) {
        lastActiveTarget = activeItems
        reconcileAnimatedEntries(
            entries = activeEntries,
            targetItems = activeItems,
            allItemsById = allItemsById,
            animateAdditions = true,
            collapseExitingRows = true,
        )
    }

    val completedEntries = remember(noteId) { mutableStateListOf<AnimatedChecklistEntry>() }
    var completedInitialized by remember(noteId) { mutableStateOf(false) }
    var lastCompletedTarget by remember(noteId) { mutableStateOf<List<ChecklistItem>>(emptyList()) }
    var lastNonZeroCompletedCount by remember(noteId) { mutableIntStateOf(completedItems.size) }
    if (completedItems.isNotEmpty()) {
        lastNonZeroCompletedCount = completedItems.size
    }

    val completedSectionVisibleState = remember(noteId) {
        MutableTransitionState(completedItems.isNotEmpty())
    }
    completedSectionVisibleState.targetState = completedItems.isNotEmpty()

    if (!completedInitialized) {
        completedInitialized = true
        lastCompletedTarget = completedItems
        completedItems.forEach { completedEntries.add(AnimatedChecklistEntry(it.id, it, initialVisible = true)) }
    } else if (lastCompletedTarget != completedItems) {
        val wasEmpty = lastCompletedTarget.isEmpty()
        val becameEmpty = completedItems.isEmpty()
        lastCompletedTarget = completedItems
        if (wasEmpty && !becameEmpty) {
            // Fresh 0 -> N transition: clear any stale exiting rows and let the outer section expand cleanly
            completedEntries.clear()
            completedItems.forEach {
                completedEntries.add(AnimatedChecklistEntry(it.id, it, initialVisible = true))
            }
        } else {
            reconcileAnimatedEntries(
                entries = completedEntries,
                targetItems = completedItems,
                allItemsById = allItemsById,
                animateAdditions = true,
                // When the last completed item is unchecked (1 -> 0), the outer AnimatedVisibility
                // handles the single smooth collapse while showing the unchecked feedback inside.
                collapseExitingRows = !becameEmpty,
            )
        }
    }

    // Prune completed exit transitions in the active list once fully collapsed
    LaunchedEffect(noteId, activeEntries) {
        snapshotFlow {
            activeEntries
                .filter { it.isExiting && it.visibleState.isIdle && !it.visibleState.currentState }
                .map { it.id }
        }.distinctUntilChanged().collect { finishedIds ->
            if (finishedIds.isNotEmpty()) {
                val idSet = finishedIds.toHashSet()
                activeEntries.removeAll { it.id in idSet && it.isExiting }
            }
        }
    }

    // Prune completed exit transitions in the completed list once fully collapsed
    LaunchedEffect(noteId, completedEntries) {
        snapshotFlow {
            completedEntries
                .filter { it.isExiting && it.visibleState.isIdle && !it.visibleState.currentState }
                .map { it.id }
        }.distinctUntilChanged().collect { finishedIds ->
            if (finishedIds.isNotEmpty()) {
                val idSet = finishedIds.toHashSet()
                completedEntries.removeAll { it.id in idSet && it.isExiting }
            }
        }
    }

    // Clear frozen exiting rows in the completed list once the outer section has fully collapsed
    LaunchedEffect(noteId, completedSectionVisibleState) {
        snapshotFlow {
            completedSectionVisibleState.isIdle && !completedSectionVisibleState.currentState
        }.distinctUntilChanged().collect { fullyHidden ->
            if (fullyHidden && completedItems.isEmpty() && completedEntries.isNotEmpty()) {
                completedEntries.clear()
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
    ) {
        // Active unchecked items with smooth in-place enter/exit motion and toggleable drag reorder
        ReorderableChecklistGroup(
            groupKey = "${noteId}_active",
            isCompletedSection = false,
            entries = activeEntries,
            sectionItems = activeItems,
            isReorderMode = isReorderMode,
            isDark = isDark,
            fontSizeSp = fontSizeSp,
            typingStyle = typingStyle,
            hideCursorHandles = hideCursorHandles,
            focusedItemId = focusedItemId,
            pendingFocusItemId = pendingFocusItemId,
            pendingSelectionOverride = pendingSelectionOverride,
            focusRequestNonce = focusRequestNonce,
            externalChecklistVersion = externalChecklistVersion,
            splitInsertAfterProvider = { entryId -> entryId },
            onToggleItem = onToggleItem,
            onItemContentChange = onItemContentChange,
            onSelectionChange = onSelectionChange,
            onSplitItem = onSplitItem,
            onRemoveItem = onRemoveItem,
            onBackspaceEmptyItem = onBackspaceEmptyItem,
            onBackspaceAtStartNonEmpty = onBackspaceAtStartNonEmpty,
            onBeginReorder = onBeginReorder,
            onReorder = onReorderActiveItem,
            onFinishReorder = onFinishReorder,
            onDragActiveChanged = onDragActiveChanged,
            onDismissKeyboardForDrag = onDismissKeyboardForDrag,
            onRowFocused = onRowFocused,
            onRowBlurred = onRowBlurred,
            onPendingFocusConsumed = onPendingFocusConsumed,
            onPendingSelectionConsumed = onPendingSelectionConsumed,
            onFocusedRowBoundsInRoot = onFocusedRowBoundsInRoot,
        )

        // Subtle "+ List item" quick-add action directly beneath active items
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable { onAddItemAfter(activeItems.lastOrNull()?.id, "", emptyList()) }
                .padding(vertical = 7.dp)
                .semantics { contentDescription = "Add list item" },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AnimatedVisibility(
                visible = isReorderMode,
                enter = expandHorizontally(
                    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                    expandFrom = Alignment.Start,
                ),
                exit = shrinkHorizontally(
                    animationSpec = tween(durationMillis = 200, easing = ZenoMotion.GlideExitEasing),
                    shrinkTowards = Alignment.Start,
                ),
            ) {
                Spacer(modifier = Modifier.width(DRAG_HANDLE_SLOT_WIDTH))
            }
            Box(
                modifier = Modifier.size(36.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                    modifier = Modifier.size(19.dp),
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "List item",
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = fontSizeSp.sp,
                    lineHeight = (fontSizeSp * 1.45f).sp,
                ),
                color = colorScheme.outline.copy(alpha = 0.78f),
            )
        }

        // Collapsible "Completed (N)" section (visible smoothly when >= 1 item checked)
        val completedAccordionSlidePx = with(LocalDensity.current) { 12.dp.roundToPx() }
        AnimatedVisibility(
            visibleState = completedSectionVisibleState,
            enter = expandVertically(
                animationSpec = tween(
                    durationMillis = CHECKLIST_ROW_MOTION_MS,
                    easing = CHECKLIST_ROW_MOTION_EASING,
                ),
                expandFrom = Alignment.Top,
            ) + fadeIn(
                animationSpec = tween(
                    durationMillis = 210,
                    delayMillis = 50,
                    easing = FastOutSlowInEasing,
                ),
            ),
            exit = shrinkVertically(
                animationSpec = tween(
                    durationMillis = CHECKLIST_ROW_MOTION_MS,
                    easing = CHECKLIST_ROW_MOTION_EASING,
                ),
                shrinkTowards = Alignment.Top,
            ) + fadeOut(
                animationSpec = tween(
                    durationMillis = 120,
                    easing = FastOutSlowInEasing,
                ),
            ),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Spacer(modifier = Modifier.height(6.dp))
                HorizontalDivider(
                    thickness = 0.75.dp,
                    color = colorScheme.outlineVariant.copy(alpha = if (isDark) 0.36f else 0.50f),
                )
                Spacer(modifier = Modifier.height(6.dp))

                val chevronRotation by animateFloatAsState(
                    targetValue = if (isCompletedExpanded) 90f else 0f,
                    animationSpec = tween(
                        durationMillis = 340,
                        easing = CHECKLIST_ACCORDION_EASING,
                    ),
                    label = "completedChevronRotation",
                )
                val displayCount = completedItems.size.takeIf { it > 0 } ?: lastNonZeroCompletedCount.coerceAtLeast(1)
                val completedHeaderLabel = "Completed ($displayCount)"

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onToggleCompletedExpanded)
                        .padding(vertical = 8.dp, horizontal = 4.dp)
                        .semantics {
                            contentDescription = completedHeaderLabel
                            stateDescription = if (isCompletedExpanded) "Expanded" else "Collapsed"
                        },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier.size(28.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .size(20.dp)
                                .graphicsLayer { rotationZ = chevronRotation },
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = completedHeaderLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = colorScheme.onSurfaceVariant,
                    )
                }

                AnimatedVisibility(
                    visible = isCompletedExpanded,
                    enter = expandVertically(
                        animationSpec = tween(
                            durationMillis = 360,
                            easing = CHECKLIST_ACCORDION_EASING,
                        ),
                        expandFrom = Alignment.Top,
                    ) + slideInVertically(
                        animationSpec = tween(
                            durationMillis = 360,
                            easing = CHECKLIST_ACCORDION_EASING,
                        ),
                        initialOffsetY = { fullHeight -> -minOf(completedAccordionSlidePx, fullHeight / 3) },
                    ) + fadeIn(
                        animationSpec = tween(
                            durationMillis = 300,
                            delayMillis = 40,
                            easing = FastOutSlowInEasing,
                        ),
                    ),
                    exit = shrinkVertically(
                        animationSpec = tween(
                            durationMillis = 300,
                            easing = CHECKLIST_ACCORDION_EASING,
                        ),
                        shrinkTowards = Alignment.Top,
                    ) + slideOutVertically(
                        animationSpec = tween(
                            durationMillis = 300,
                            easing = CHECKLIST_ACCORDION_EASING,
                        ),
                        targetOffsetY = { fullHeight -> -minOf(completedAccordionSlidePx, fullHeight / 3) },
                    ) + fadeOut(
                        animationSpec = tween(
                            durationMillis = 200,
                            easing = FastOutSlowInEasing,
                        ),
                    ),
                ) {
                    ReorderableChecklistGroup(
                        groupKey = "${noteId}_completed",
                        isCompletedSection = true,
                        entries = completedEntries,
                        sectionItems = completedItems,
                        isReorderMode = isReorderMode,
                        isDark = isDark,
                        fontSizeSp = fontSizeSp,
                        typingStyle = typingStyle,
                        hideCursorHandles = hideCursorHandles,
                        focusedItemId = focusedItemId,
                        pendingFocusItemId = pendingFocusItemId,
                        pendingSelectionOverride = pendingSelectionOverride,
                        focusRequestNonce = focusRequestNonce,
                        externalChecklistVersion = externalChecklistVersion,
                        splitInsertAfterProvider = { activeItems.lastOrNull()?.id },
                        onToggleItem = onToggleItem,
                        onItemContentChange = onItemContentChange,
                        onSelectionChange = onSelectionChange,
                        onSplitItem = onSplitItem,
                        onRemoveItem = onRemoveItem,
                        onBackspaceEmptyItem = onBackspaceEmptyItem,
                        onBackspaceAtStartNonEmpty = onBackspaceAtStartNonEmpty,
                        onBeginReorder = onBeginReorder,
                        onReorder = onReorderCompletedItem,
                        onFinishReorder = onFinishReorder,
                        onDragActiveChanged = onDragActiveChanged,
                        onDismissKeyboardForDrag = onDismissKeyboardForDrag,
                        onRowFocused = onRowFocused,
                        onRowBlurred = onRowBlurred,
                        onPendingFocusConsumed = onPendingFocusConsumed,
                        onPendingSelectionConsumed = onPendingSelectionConsumed,
                        onFocusedRowBoundsInRoot = onFocusedRowBoundsInRoot,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .graphicsLayer { compositingStrategy = CompositingStrategy.ModulateAlpha },
                    )
                }
            }
        }
    }
}

@Composable
private fun ReorderableChecklistGroup(
    groupKey: String,
    isCompletedSection: Boolean,
    entries: List<AnimatedChecklistEntry>,
    sectionItems: List<ChecklistItem>,
    isReorderMode: Boolean,
    isDark: Boolean,
    fontSizeSp: Int,
    typingStyle: RichTextStyle,
    hideCursorHandles: Boolean,
    focusedItemId: String?,
    pendingFocusItemId: String?,
    pendingSelectionOverride: Pair<String, TextRange>?,
    focusRequestNonce: Int,
    externalChecklistVersion: Int,
    splitInsertAfterProvider: (String) -> String?,
    onToggleItem: (String) -> Unit,
    onItemContentChange: (itemId: String, newText: String, newSpans: List<RichTextSpan>, newSelection: TextRange) -> Unit,
    onSelectionChange: (itemId: String, selection: TextRange) -> Unit,
    onSplitItem: (
        itemId: String,
        beforeText: String,
        beforeSpans: List<RichTextSpan>,
        afterText: String,
        afterSpans: List<RichTextSpan>,
        insertAfterItemId: String?,
    ) -> Unit,
    onRemoveItem: (String) -> Unit,
    onBackspaceEmptyItem: (String) -> Unit,
    onBackspaceAtStartNonEmpty: (String) -> Unit,
    onBeginReorder: () -> Unit,
    onReorder: (fromIndex: Int, toIndex: Int) -> Unit,
    onFinishReorder: () -> Unit,
    onDragActiveChanged: (Boolean) -> Unit,
    onDismissKeyboardForDrag: () -> Unit,
    onRowFocused: (itemId: String, selection: TextRange) -> Unit,
    onRowBlurred: (String) -> Unit,
    onPendingFocusConsumed: (String) -> Unit,
    onPendingSelectionConsumed: (String) -> Unit,
    onFocusedRowBoundsInRoot: ((Float, Float) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val rowMetrics = remember(groupKey) { mutableStateMapOf<String, ChecklistRowMetrics>() }
    val siblingGlideOffsets = remember(groupKey) { mutableMapOf<String, Animatable<Float, AnimationVector1D>>() }
    val liveDragOrder = remember(groupKey) { mutableListOf<String>() }
    var draggingItemId by remember(groupKey) { mutableStateOf<String?>(null) }
    var dragTranslationY by remember(groupKey) { mutableFloatStateOf(0f) }
    var settlingItemId by remember(groupKey) { mutableStateOf<String?>(null) }
    val settleOffsetAnim = remember(groupKey) { Animatable(0f) }

    val latestSectionItems by rememberUpdatedState(sectionItems)
    val latestIsReorderMode by rememberUpdatedState(isReorderMode)
    val latestOnBeginReorder by rememberUpdatedState(onBeginReorder)
    val latestOnReorder by rememberUpdatedState(onReorder)
    val latestOnFinishReorder by rememberUpdatedState(onFinishReorder)
    val latestOnDragActiveChanged by rememberUpdatedState(onDragActiveChanged)
    val latestOnDismissKeyboardForDrag by rememberUpdatedState(onDismissKeyboardForDrag)
    val rowSpacingPx = 0f

    fun getOrCreateSiblingOffset(id: String): Animatable<Float, AnimationVector1D> =
        siblingGlideOffsets.getOrPut(id) { Animatable(0f) }

    // Cancel any active drag cleanly if reorder mode is turned off externally
    LaunchedEffect(isReorderMode) {
        if (!isReorderMode && draggingItemId != null) {
            draggingItemId = null
            dragTranslationY = 0f
            settlingItemId = null
            liveDragOrder.clear()
            latestOnDragActiveChanged(false)
            latestOnFinishReorder()
        }
    }

    DisposableEffect(groupKey) {
        onDispose {
            if (draggingItemId != null) {
                liveDragOrder.clear()
                latestOnDragActiveChanged(false)
            }
        }
    }

    // Spacing lives inside each row (padding vertical = 3.dp) rather than spacedBy so enter/exit
    // AnimatedVisibility expands and collapses the full row pitch with zero gap snap.
    Column(
        modifier = modifier.fillMaxWidth(),
    ) {
        val canDragInGroup = isReorderMode && sectionItems.size > 1
        entries.forEach { entry ->
            key(entry.id) {
                val isDragging = draggingItemId == entry.id
                val isSettling = settlingItemId == entry.id
                val siblingOffset = remember(entry.id) { getOrCreateSiblingOffset(entry.id) }
                val dragScale by animateFloatAsState(
                    targetValue = if (isDragging) 1.015f else 1f,
                    animationSpec = if (isDragging) ZenoMotion.cardLiftSpring else ZenoMotion.dropSettleSpring,
                    label = "checklistDragScale",
                )
                val dragElevation by animateDpAsState(
                    targetValue = if (isDragging) 8.dp else 0.dp,
                    animationSpec = tween(durationMillis = 160),
                    label = "checklistDragElevation",
                )
                val dragBgColor by animateColorAsState(
                    targetValue = if (isDragging) {
                        colorScheme.surfaceContainerHighest.copy(alpha = if (isDark) 0.72f else 0.85f)
                    } else {
                        Color.Transparent
                    },
                    animationSpec = tween(durationMillis = 140),
                    label = "checklistDragBg",
                )
                val dragShadowColor = if (isDark) {
                    Color.Black.copy(alpha = 0.48f)
                } else {
                    Color(0xFF23201D).copy(alpha = 0.16f)
                }

                val rowModifier = Modifier
                    .fillMaxWidth()
                    .zIndex(if (isDragging || isSettling) 10f else 0f)
                    .onGloballyPositioned { coords ->
                        if (!entry.isExiting) {
                            rowMetrics[entry.id] = ChecklistRowMetrics(
                                topPx = coords.positionInParent().y,
                                heightPx = coords.size.height.toFloat(),
                            )
                        }
                    }
                    .graphicsLayer {
                        translationY = when {
                            isDragging -> dragTranslationY
                            isSettling -> settleOffsetAnim.value
                            else -> siblingOffset.value
                        }
                        scaleX = dragScale
                        scaleY = dragScale
                    }
                    .then(
                        if (dragElevation > 0.5.dp) {
                            Modifier.shadow(
                                elevation = dragElevation,
                                shape = RoundedCornerShape(12.dp),
                                clip = false,
                                ambientColor = dragShadowColor,
                                spotColor = dragShadowColor,
                            )
                        } else {
                            Modifier
                        },
                    )
                    .clip(RoundedCornerShape(12.dp))
                    .background(dragBgColor)

                val dragHandleModifier = if (canDragInGroup) {
                    Modifier.pointerInput(entry.id) {
                        detectDragGestures(
                            onDragStart = {
                                val snapshot = latestSectionItems
                                if (!latestIsReorderMode || snapshot.size <= 1) return@detectDragGestures
                                latestOnDismissKeyboardForDrag()
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                liveDragOrder.clear()
                                snapshot.forEach { liveDragOrder.add(it.id) }
                                settlingItemId = null
                                draggingItemId = entry.id
                                dragTranslationY = 0f
                                latestOnDragActiveChanged(true)
                                latestOnBeginReorder()
                            },
                            onDrag = { change, dragAmount ->
                                if (draggingItemId != entry.id) return@detectDragGestures
                                change.consume()
                                val currentIndex = liveDragOrder.indexOf(entry.id)
                                if (currentIndex < 0) return@detectDragGestures

                                val myMetrics = rowMetrics[entry.id] ?: return@detectDragGestures
                                val firstMetrics = rowMetrics[liveDragOrder.first()]
                                val lastMetrics = rowMetrics[liveDragOrder.last()]
                                val extraSlackPx = 28f
                                val minTrans = if (firstMetrics != null) {
                                    (firstMetrics.topPx - myMetrics.topPx) - extraSlackPx
                                } else {
                                    -1000f
                                }
                                val maxTrans = if (lastMetrics != null) {
                                    ((lastMetrics.topPx + lastMetrics.heightPx) - (myMetrics.topPx + myMetrics.heightPx)) + extraSlackPx
                                } else {
                                    1000f
                                }

                                dragTranslationY = (dragTranslationY + dragAmount.y).coerceIn(minTrans, maxTrans)
                                val dragCenterY = myMetrics.topPx + myMetrics.heightPx / 2f + dragTranslationY

                                if (currentIndex > 0 && dragAmount.y < 0f) {
                                    val prevId = liveDragOrder[currentIndex - 1]
                                    val prevMetrics = rowMetrics[prevId]
                                    if (prevMetrics != null && dragCenterY < prevMetrics.topPx + prevMetrics.heightPx * 0.55f) {
                                        val stepPx = prevMetrics.heightPx + rowSpacingPx
                                        dragTranslationY += stepPx
                                        liveDragOrder[currentIndex] = prevId
                                        liveDragOrder[currentIndex - 1] = entry.id
                                        rowMetrics[entry.id] = myMetrics.copy(topPx = prevMetrics.topPx)
                                        rowMetrics[prevId] = prevMetrics.copy(
                                            topPx = prevMetrics.topPx + myMetrics.heightPx + rowSpacingPx,
                                        )
                                        latestOnReorder(currentIndex, currentIndex - 1)
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        val displacedAnim = getOrCreateSiblingOffset(prevId)
                                        scope.launch {
                                            displacedAnim.snapTo(-(myMetrics.heightPx + rowSpacingPx))
                                            displacedAnim.animateTo(0f, ZenoMotion.glideTween(200))
                                        }
                                    }
                                } else if (currentIndex < liveDragOrder.lastIndex && dragAmount.y > 0f) {
                                    val nextId = liveDragOrder[currentIndex + 1]
                                    val nextMetrics = rowMetrics[nextId]
                                    if (nextMetrics != null && dragCenterY > nextMetrics.topPx + nextMetrics.heightPx * 0.45f) {
                                        val stepPx = nextMetrics.heightPx + rowSpacingPx
                                        dragTranslationY -= stepPx
                                        liveDragOrder[currentIndex] = nextId
                                        liveDragOrder[currentIndex + 1] = entry.id
                                        rowMetrics[nextId] = nextMetrics.copy(topPx = myMetrics.topPx)
                                        rowMetrics[entry.id] = myMetrics.copy(
                                            topPx = myMetrics.topPx + nextMetrics.heightPx + rowSpacingPx,
                                        )
                                        latestOnReorder(currentIndex, currentIndex + 1)
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        val displacedAnim = getOrCreateSiblingOffset(nextId)
                                        scope.launch {
                                            displacedAnim.snapTo(myMetrics.heightPx + rowSpacingPx)
                                            displacedAnim.animateTo(0f, ZenoMotion.glideTween(200))
                                        }
                                    }
                                }
                            },
                            onDragEnd = {
                                if (draggingItemId != entry.id) return@detectDragGestures
                                val startOffset = dragTranslationY
                                draggingItemId = null
                                dragTranslationY = 0f
                                liveDragOrder.clear()
                                latestOnDragActiveChanged(false)
                                latestOnFinishReorder()
                                if (kotlin.math.abs(startOffset) > 0.5f) {
                                    settlingItemId = entry.id
                                    scope.launch {
                                        settleOffsetAnim.snapTo(startOffset)
                                        settleOffsetAnim.animateTo(0f, ZenoMotion.dropSettleSpring)
                                        if (settlingItemId == entry.id) {
                                            settlingItemId = null
                                        }
                                    }
                                }
                            },
                            onDragCancel = {
                                if (draggingItemId != entry.id) return@detectDragGestures
                                draggingItemId = null
                                dragTranslationY = 0f
                                settlingItemId = null
                                liveDragOrder.clear()
                                latestOnDragActiveChanged(false)
                                latestOnFinishReorder()
                            },
                        )
                    }
                } else {
                    Modifier
                }

                AnimatedVisibility(
                    visibleState = entry.visibleState,
                    enter = expandVertically(
                        animationSpec = tween(
                            durationMillis = CHECKLIST_ROW_MOTION_MS,
                            easing = CHECKLIST_ROW_MOTION_EASING,
                        ),
                        expandFrom = Alignment.CenterVertically,
                    ) + fadeIn(
                        animationSpec = tween(
                            durationMillis = 190,
                            delayMillis = 70,
                            easing = FastOutSlowInEasing,
                        ),
                    ),
                    exit = shrinkVertically(
                        animationSpec = tween(
                            durationMillis = CHECKLIST_ROW_MOTION_MS,
                            easing = CHECKLIST_ROW_MOTION_EASING,
                        ),
                        shrinkTowards = Alignment.CenterVertically,
                    ) + fadeOut(
                        animationSpec = tween(
                            durationMillis = 110,
                            easing = FastOutSlowInEasing,
                        ),
                    ),
                    modifier = rowModifier,
                ) {
                    if (entry.isExiting) {
                        ExitingChecklistRowSnapshot(
                            item = entry.item,
                            displayChecked = entry.exitCheckedVisual,
                            exitingFromCompleted = isCompletedSection,
                            isReorderMode = isReorderMode,
                            isDark = isDark,
                            fontSizeSp = fontSizeSp,
                        )
                    } else {
                        InteractiveChecklistRow(
                            item = entry.item,
                            isReorderMode = isReorderMode,
                            isDragging = isDragging,
                            dragHandleModifier = dragHandleModifier,
                            isDark = isDark,
                            fontSizeSp = fontSizeSp,
                            typingStyle = typingStyle,
                            hideCursorHandles = hideCursorHandles,
                            isFocused = focusedItemId == entry.id,
                            shouldRequestFocus = pendingFocusItemId == entry.id,
                            pendingSelectionOverride = pendingSelectionOverride
                                ?.takeIf { it.first == entry.id }
                                ?.second,
                            focusRequestNonce = focusRequestNonce,
                            externalChecklistVersion = externalChecklistVersion,
                            onToggleChecked = { onToggleItem(entry.id) },
                            onContentChange = { text, spans, selection ->
                                onItemContentChange(entry.id, text, spans, selection)
                            },
                            onSelectionChange = { selection ->
                                onSelectionChange(entry.id, selection)
                            },
                            onSplitAtCursor = { beforeText, beforeSpans, afterText, afterSpans ->
                                onSplitItem(
                                    entry.id,
                                    beforeText,
                                    beforeSpans,
                                    afterText,
                                    afterSpans,
                                    splitInsertAfterProvider(entry.id),
                                )
                            },
                            onDeleteClick = { onRemoveItem(entry.id) },
                            onBackspaceEmpty = { onBackspaceEmptyItem(entry.id) },
                            onBackspaceAtStartNonEmpty = { onBackspaceAtStartNonEmpty(entry.id) },
                            onFocused = { selection -> onRowFocused(entry.id, selection) },
                            onBlurred = { onRowBlurred(entry.id) },
                            onFocusRequestHandled = { onPendingFocusConsumed(entry.id) },
                            onSelectionOverrideHandled = { onPendingSelectionConsumed(entry.id) },
                            onFocusedBoundsInRoot = onFocusedRowBoundsInRoot,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Lightweight, non-focusable replica rendered during a row's ~200ms exit animation so
 * focus/IME releases immediately with zero phantom cursor handles or double-tap glitches.
 */
@Composable
private fun ExitingChecklistRowSnapshot(
    item: ChecklistItem,
    displayChecked: Boolean,
    exitingFromCompleted: Boolean,
    isReorderMode: Boolean,
    isDark: Boolean,
    fontSizeSp: Int,
) {
    val colorScheme = MaterialTheme.colorScheme
    // Keep rows exiting from Completed softly muted while fading out so unchecking never
    // flashes bright white before disappearing (prevents double-vision while Active expands).
    val useMutedVisual = displayChecked || exitingFromCompleted
    val textColor = if (useMutedVisual) {
        colorScheme.onSurfaceVariant.copy(alpha = if (isDark) 0.58f else 0.66f)
    } else {
        colorScheme.onSurface
    }
    val rowTextStyle = MaterialTheme.typography.bodyLarge.copy(
        fontSize = fontSizeSp.sp,
        lineHeight = (fontSizeSp * 1.45f).sp,
        color = textColor,
        textDecoration = if (displayChecked) TextDecoration.LineThrough else TextDecoration.None,
    )
    val styledText = remember(item.text, item.spans, isDark, useMutedVisual) {
        RichTextSpanEngine.toAnnotatedString(
            text = item.text,
            spans = item.spans,
            isDark = isDark,
            isChecked = useMutedVisual,
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnimatedVisibility(
            visible = isReorderMode,
            enter = expandHorizontally(
                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                expandFrom = Alignment.Start,
            ) + fadeIn(tween(durationMillis = 200, easing = FastOutSlowInEasing)),
            exit = shrinkHorizontally(
                animationSpec = tween(durationMillis = 200, easing = ZenoMotion.GlideExitEasing),
                shrinkTowards = Alignment.Start,
            ) + fadeOut(tween(durationMillis = 160, easing = ZenoMotion.GlideExitEasing)),
        ) {
            Box(
                modifier = Modifier
                    .width(DRAG_HANDLE_SLOT_WIDTH)
                    .height(36.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = ChecklistDragHandleIcon,
                    contentDescription = null,
                    tint = colorScheme.outline.copy(alpha = if (isDark) 0.46f else 0.50f),
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        ChecklistSquareCheckbox(
            checked = displayChecked,
            isDark = isDark,
            itemLabel = item.text.ifBlank { "empty item" },
            enabled = false,
            onClick = {},
        )

        Spacer(modifier = Modifier.width(6.dp))

        Box(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 6.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (item.text.isEmpty()) {
                Text(
                    text = "List item",
                    style = rowTextStyle.copy(
                        color = colorScheme.outline.copy(alpha = 0.60f),
                        textDecoration = TextDecoration.None,
                    ),
                )
            } else {
                Text(
                    text = styledText,
                    style = rowTextStyle,
                )
            }
        }

        Spacer(modifier = Modifier.size(32.dp))
    }
}

@Composable
private fun InteractiveChecklistRow(
    item: ChecklistItem,
    isReorderMode: Boolean,
    isDragging: Boolean,
    dragHandleModifier: Modifier,
    isDark: Boolean,
    fontSizeSp: Int,
    typingStyle: RichTextStyle,
    hideCursorHandles: Boolean,
    isFocused: Boolean,
    shouldRequestFocus: Boolean,
    pendingSelectionOverride: TextRange?,
    focusRequestNonce: Int,
    externalChecklistVersion: Int,
    onToggleChecked: () -> Unit,
    onContentChange: (String, List<RichTextSpan>, TextRange) -> Unit,
    onSelectionChange: (TextRange) -> Unit,
    onSplitAtCursor: (
        beforeText: String,
        beforeSpans: List<RichTextSpan>,
        afterText: String,
        afterSpans: List<RichTextSpan>,
    ) -> Unit,
    onDeleteClick: () -> Unit,
    onBackspaceEmpty: () -> Unit,
    onBackspaceAtStartNonEmpty: () -> Unit,
    onFocused: (TextRange) -> Unit,
    onBlurred: () -> Unit,
    onFocusRequestHandled: () -> Unit,
    onSelectionOverrideHandled: () -> Unit,
    onFocusedBoundsInRoot: ((Float, Float) -> Unit)? = null,
) {
    val colorScheme = MaterialTheme.colorScheme
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusRequester = remember(item.id) { FocusRequester() }
    var localFocused by remember(item.id) { mutableStateOf(false) }
    var lastRowBoundsInRoot by remember(item.id) { mutableStateOf<Pair<Float, Float>?>(null) }
    var lastSplitAtMs by remember(item.id) { mutableLongStateOf(0L) }
    val latestTypingStyle by rememberUpdatedState(typingStyle)

    var fieldValue by remember(item.id) {
        mutableStateOf(TextFieldValue(item.text, TextRange(item.text.length)))
    }
    var localSpans by remember(item.id) {
        mutableStateOf(item.spans)
    }
    var lastHandledExternalVersion by remember(item.id) {
        mutableIntStateOf(externalChecklistVersion)
    }

    fun cleanTextOf(raw: String): String = raw.replace(EMPTY_FIELD_SENTINEL, "")

    fun cleanSelectionOf(value: TextFieldValue): TextRange {
        val raw = value.text
        val rawStart = value.selection.start.coerceIn(0, raw.length)
        val rawEnd = value.selection.end.coerceIn(0, raw.length)
        val cleanStart = raw.substring(0, rawStart).replace(EMPTY_FIELD_SENTINEL, "").length
        val cleanEnd = raw.substring(0, rawEnd).replace(EMPTY_FIELD_SENTINEL, "").length
        return TextRange(cleanStart, cleanEnd)
    }

    // Apply pending programmatic selection override (e.g. after closing custom color modal or merging rows)
    if (pendingSelectionOverride != null) {
        val clamped = TextRange(
            pendingSelectionOverride.start.coerceIn(0, item.text.length),
            pendingSelectionOverride.end.coerceIn(0, item.text.length),
        )
        fieldValue = if (item.text.isEmpty() && localFocused) {
            TextFieldValue(EMPTY_FIELD_SENTINEL, TextRange(1))
        } else {
            TextFieldValue(item.text, clamped)
        }
        localSpans = item.spans
        LaunchedEffect(item.id, pendingSelectionOverride) {
            onSelectionOverrideHandled()
        }
    } else if (lastHandledExternalVersion != externalChecklistVersion) {
        // Sync cleanly on Undo / Redo
        lastHandledExternalVersion = externalChecklistVersion
        fieldValue = if (item.text.isEmpty() && localFocused) {
            TextFieldValue(EMPTY_FIELD_SENTINEL, TextRange(1))
        } else {
            TextFieldValue(item.text, TextRange(item.text.length))
        }
        localSpans = item.spans
    } else {
        val localClean = cleanTextOf(fieldValue.text)
        if (localClean != item.text) {
            fieldValue = if (item.text.isEmpty() && localFocused) {
                TextFieldValue(EMPTY_FIELD_SENTINEL, TextRange(1))
            } else {
                val clampedStart = fieldValue.selection.start.coerceIn(0, item.text.length)
                val clampedEnd = fieldValue.selection.end.coerceIn(0, item.text.length)
                TextFieldValue(item.text, TextRange(clampedStart, clampedEnd))
            }
        }
        if (localSpans != item.spans) {
            localSpans = item.spans
        }
    }

    LaunchedEffect(shouldRequestFocus, focusRequestNonce) {
        if (shouldRequestFocus) {
            if (pendingSelectionOverride == null) {
                fieldValue = if (item.text.isEmpty()) {
                    TextFieldValue(EMPTY_FIELD_SENTINEL, TextRange(1))
                } else {
                    TextFieldValue(item.text, TextRange(item.text.length))
                }
            }
            val focusedNow = runCatching { focusRequester.requestFocus() }.isSuccess
            if (!focusedNow) {
                withFrameNanos { }
                val retried = runCatching { focusRequester.requestFocus() }.isSuccess
                if (!retried) {
                    withFrameNanos { }
                    runCatching { focusRequester.requestFocus() }
                }
            }
            keyboardController?.show()
            onFocusRequestHandled()
        }
    }

    fun splitAtCursorAndInsertBelow() {
        val now = SystemClock.uptimeMillis()
        if (now - lastSplitAtMs < SPLIT_ECHO_GUARD_MS) return
        lastSplitAtMs = now
        val raw = cleanTextOf(fieldValue.text)
        val cleanSel = cleanSelectionOf(fieldValue)
        val splitOffset = cleanSel.end.coerceIn(0, raw.length)
        val before = raw.substring(0, splitOffset)
        val after = raw.substring(splitOffset)
        val beforeSpans = RichTextSpanEngine.sliceSpans(localSpans, 0, splitOffset)
        val afterSpans = RichTextSpanEngine.sliceSpans(localSpans, splitOffset, raw.length)

        fieldValue = if (before.isEmpty() && localFocused) {
            TextFieldValue(EMPTY_FIELD_SENTINEL, TextRange(1))
        } else {
            TextFieldValue(before, TextRange(before.length))
        }
        localSpans = beforeSpans
        onSplitAtCursor(before, beforeSpans, after, afterSpans)
    }

    val textColor by animateColorAsState(
        targetValue = if (item.isChecked) {
            colorScheme.onSurfaceVariant.copy(alpha = if (isDark) 0.58f else 0.66f)
        } else {
            colorScheme.onSurface
        },
        animationSpec = tween(durationMillis = 180),
        label = "checklistTextColor",
    )

    val rowTextStyle = MaterialTheme.typography.bodyLarge.copy(
        fontSize = fontSizeSp.sp,
        lineHeight = (fontSizeSp * 1.45f).sp,
        color = textColor,
        textDecoration = if (item.isChecked) TextDecoration.LineThrough else TextDecoration.None,
    )

    val visualTransformation = remember(localSpans, isDark, item.isChecked) {
        RichTextSpanEngine.buildChecklistVisualTransformation(
            spans = localSpans,
            isDark = isDark,
            isChecked = item.isChecked,
        )
    }

    val handleTint by animateColorAsState(
        targetValue = if (isDragging) {
            colorScheme.primary
        } else {
            colorScheme.outline.copy(alpha = if (isDark) 0.56f else 0.60f)
        },
        animationSpec = tween(durationMillis = 140),
        label = "checklistDragHandleTint",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords ->
                val top = coords.positionInRoot().y
                val bounds = top to (top + coords.size.height)
                lastRowBoundsInRoot = bounds
                if (isFocused || localFocused) {
                    onFocusedBoundsInRoot?.invoke(bounds.first, bounds.second)
                }
            }
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Toggleable 6-dot drag handle (0dp / unmounted when Reorder Mode is OFF)
        AnimatedVisibility(
            visible = isReorderMode,
            enter = expandHorizontally(
                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                expandFrom = Alignment.Start,
            ) + fadeIn(tween(durationMillis = 200, easing = FastOutSlowInEasing)),
            exit = shrinkHorizontally(
                animationSpec = tween(durationMillis = 200, easing = ZenoMotion.GlideExitEasing),
                shrinkTowards = Alignment.Start,
            ) + fadeOut(tween(durationMillis = 160, easing = ZenoMotion.GlideExitEasing)),
        ) {
            Box(
                modifier = Modifier
                    .width(DRAG_HANDLE_SLOT_WIDTH)
                    .height(36.dp)
                    .then(dragHandleModifier)
                    .semantics {
                        contentDescription = "Drag to reorder ${item.text.ifBlank { "list item" }}"
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = ChecklistDragHandleIcon,
                    contentDescription = null,
                    tint = handleTint,
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        // Real tappable rounded-square checkbox on the left
        // Blank unchecked placeholder rows focus for typing instead of moving empty items to Completed
        val canToggle = ChecklistOperations.canToggleChecked(item)
        ChecklistSquareCheckbox(
            checked = item.isChecked,
            isDark = isDark,
            itemLabel = item.text.ifBlank { "empty item" },
            enabled = true,
            onClick = {
                if (canToggle) {
                    onToggleChecked()
                } else if (!isReorderMode) {
                    runCatching { focusRequester.requestFocus() }
                    keyboardController?.show()
                }
            },
        )

        Spacer(modifier = Modifier.width(6.dp))

        // Editable rich-text input right next to the checkbox
        Box(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 6.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (item.text.isEmpty()) {
                Text(
                    text = "List item",
                    style = rowTextStyle.copy(
                        color = colorScheme.outline.copy(alpha = 0.60f),
                        textDecoration = TextDecoration.None,
                    ),
                )
            }
            CompactCursorHandleScope(
                hideHandles = hideCursorHandles || fieldValue.selection.collapsed,
            ) {
                BasicTextField(
                    value = fieldValue,
                    onValueChange = { incoming ->
                        val prevCleanText = cleanTextOf(fieldValue.text)
                        val prevCleanSel = cleanSelectionOf(fieldValue)

                        // Detect software-keyboard Backspace on an empty row via sentinel removal
                        if (
                            prevCleanText.isEmpty() &&
                            localFocused &&
                            fieldValue.text == EMPTY_FIELD_SENTINEL &&
                            incoming.text.isEmpty()
                        ) {
                            onBackspaceEmpty()
                            return@BasicTextField
                        }

                        // Handle newline inserted by soft keyboard or paste (guarded against IME echo)
                        if (incoming.text.contains('\n')) {
                            val now = SystemClock.uptimeMillis()
                            if (now - lastSplitAtMs < SPLIT_ECHO_GUARD_MS) {
                                return@BasicTextField
                            }
                            lastSplitAtMs = now
                            val stripped = cleanTextOf(incoming.text)
                            val nlIndex = stripped.indexOf('\n')
                            val before = stripped.substring(0, nlIndex)
                            val after = stripped.substring(nlIndex + 1).replace('\n', ' ')
                            val beforeSpans = RichTextSpanEngine.applyTextEdit(
                                oldText = prevCleanText,
                                newText = before,
                                oldSpans = localSpans,
                                oldSelectionStart = prevCleanSel.start,
                                oldSelectionEnd = prevCleanSel.end,
                                newSelectionStart = before.length,
                                newSelectionEnd = before.length,
                                typingStyle = latestTypingStyle,
                            )
                            val afterSpans = if (prevCleanSel.end < prevCleanText.length) {
                                RichTextSpanEngine.sliceSpans(localSpans, prevCleanSel.end, prevCleanText.length)
                            } else {
                                emptyList()
                            }
                            fieldValue = if (before.isEmpty() && localFocused) {
                                TextFieldValue(EMPTY_FIELD_SENTINEL, TextRange(1))
                            } else {
                                TextFieldValue(before, TextRange(before.length))
                            }
                            localSpans = beforeSpans
                            onSplitAtCursor(before, beforeSpans, after, afterSpans)
                            return@BasicTextField
                        }

                        val cleaned = cleanTextOf(incoming.text)
                        if (cleaned.isEmpty()) {
                            fieldValue = if (localFocused) {
                                TextFieldValue(EMPTY_FIELD_SENTINEL, TextRange(1))
                            } else {
                                TextFieldValue("", TextRange(0))
                            }
                            val nextSel = TextRange(0)
                            if (prevCleanText.isNotEmpty() || localSpans.isNotEmpty()) {
                                localSpans = emptyList()
                                onContentChange("", emptyList(), nextSel)
                            } else {
                                onSelectionChange(nextSel)
                            }
                        } else {
                            val adjSel = cleanSelectionOf(incoming)
                            fieldValue = TextFieldValue(cleaned, adjSel)
                            if (cleaned != prevCleanText) {
                                val nextSpans = RichTextSpanEngine.applyTextEdit(
                                    oldText = prevCleanText,
                                    newText = cleaned,
                                    oldSpans = localSpans,
                                    oldSelectionStart = prevCleanSel.start,
                                    oldSelectionEnd = prevCleanSel.end,
                                    newSelectionStart = adjSel.start,
                                    newSelectionEnd = adjSel.end,
                                    typingStyle = latestTypingStyle,
                                )
                                localSpans = nextSpans
                                onContentChange(cleaned, nextSpans, adjSel)
                            } else if (adjSel != prevCleanSel) {
                                onSelectionChange(adjSel)
                            }
                        }
                    },
                    textStyle = rowTextStyle,
                    cursorBrush = SolidColor(colorScheme.primary),
                    visualTransformation = visualTransformation,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Next,
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { splitAtCursorAndInsertBelow() },
                        onDone = { splitAtCursorAndInsertBelow() },
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .onFocusChanged { state ->
                            val nowFocused = state.isFocused
                            if (nowFocused != localFocused) {
                                localFocused = nowFocused
                                if (nowFocused) {
                                    val cleanSel = if (item.text.isEmpty()) {
                                        fieldValue = TextFieldValue(EMPTY_FIELD_SENTINEL, TextRange(1))
                                        TextRange(0)
                                    } else {
                                        val existingClean = cleanSelectionOf(fieldValue)
                                        val targetSel = if (existingClean.collapsed && existingClean.start == 0 && fieldValue.text.isEmpty()) {
                                            TextRange(item.text.length)
                                        } else {
                                            TextRange(
                                                existingClean.start.coerceIn(0, item.text.length),
                                                existingClean.end.coerceIn(0, item.text.length),
                                            )
                                        }
                                        fieldValue = TextFieldValue(item.text, targetSel)
                                        targetSel
                                    }
                                    lastRowBoundsInRoot?.let { (top, bottom) ->
                                        onFocusedBoundsInRoot?.invoke(top, bottom)
                                    }
                                    onFocused(cleanSel)
                                } else {
                                    if (fieldValue.text == EMPTY_FIELD_SENTINEL) {
                                        fieldValue = TextFieldValue("", TextRange(0))
                                    }
                                    onBlurred()
                                }
                            }
                        }
                        .onPreviewKeyEvent { keyEvent ->
                            if (keyEvent.type == KeyEventType.KeyDown) {
                                when (keyEvent.key) {
                                    Key.Enter, Key.NumPadEnter -> {
                                        splitAtCursorAndInsertBelow()
                                        true
                                    }
                                    Key.Backspace -> {
                                        val cleanNow = cleanTextOf(fieldValue.text)
                                        val cleanSel = cleanSelectionOf(fieldValue)
                                        when {
                                            cleanNow.isEmpty() -> {
                                                onBackspaceEmpty()
                                                true
                                            }
                                            cleanSel.collapsed && cleanSel.start == 0 -> {
                                                onBackspaceAtStartNonEmpty()
                                                true
                                            }
                                            else -> false
                                        }
                                    }
                                    else -> false
                                }
                            } else {
                                false
                            }
                        }
                        .semantics {
                            contentDescription = if (item.text.isBlank()) {
                                "Checklist item input"
                            } else {
                                "Checklist item ${item.text}"
                            }
                        },
                )
            }
        }

        // Subtle `×` delete button on the right (visible when that row is focused)
        Box(
            modifier = Modifier.size(32.dp),
            contentAlignment = Alignment.Center,
        ) {
            androidx.compose.animation.AnimatedVisibility(
                visible = (isFocused || localFocused) && !isDragging,
                enter = fadeIn(tween(140)) + scaleIn(tween(140), initialScale = 0.82f),
                exit = fadeOut(tween(110)) + scaleOut(tween(110), targetScale = 0.82f),
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDeleteClick)
                        .semantics { contentDescription = "Delete checklist item" },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ChecklistSquareCheckbox(
    checked: Boolean,
    isDark: Boolean,
    itemLabel: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val fillColor by animateColorAsState(
        targetValue = if (checked) colorScheme.primary else Color.Transparent,
        animationSpec = tween(durationMillis = 180),
        label = "checkboxFill",
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) {
            colorScheme.primary
        } else {
            colorScheme.outline.copy(alpha = if (isDark) 0.90f else 0.85f)
        },
        animationSpec = tween(durationMillis = 180),
        label = "checkboxBorder",
    )
    val checkScale by animateFloatAsState(
        targetValue = if (checked) 1f else 0.6f,
        animationSpec = ZenoMotion.glideTween(200),
        label = "checkboxCheckScale",
    )
    val boxScale by animateFloatAsState(
        targetValue = if (checked) 1.0f else 0.96f,
        animationSpec = ZenoMotion.glideTween(180),
        label = "checkboxBoxScale",
    )
    val shape = RoundedCornerShape(6.dp)

    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false, radius = 18.dp),
                role = Role.Checkbox,
                onClick = onClick,
            )
            .semantics {
                contentDescription = if (checked) "Uncheck $itemLabel" else "Check $itemLabel"
                stateDescription = if (checked) "Checked" else "Unchecked"
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .graphicsLayer {
                    scaleX = boxScale
                    scaleY = boxScale
                }
                .clip(shape)
                .background(fillColor)
                .border(width = 1.75.dp, color = borderColor, shape = shape),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = colorScheme.onPrimary,
                    modifier = Modifier
                        .size(14.dp)
                        .graphicsLayer {
                            scaleX = checkScale
                            scaleY = checkScale
                        },
                )
            }
        }
    }
}

/**
 * Clean 6-dot (2×3) drag handle icon shown only while Reorder Mode is toggled ON.
 */
private val ChecklistDragHandleIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "ChecklistDragHandle",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        val xs = floatArrayOf(8.5f, 15.5f)
        val ys = floatArrayOf(5.5f, 12.0f, 18.5f)
        val r = 1.65f
        for (y in ys) {
            for (x in xs) {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(x - r, y)
                    arcTo(r, r, 0f, true, true, x + r, y)
                    arcTo(r, r, 0f, true, true, x - r, y)
                    close()
                }
            }
        }
    }.build()
}
