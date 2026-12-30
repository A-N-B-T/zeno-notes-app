package com.example.zenonotes.ui.editor

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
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
import com.example.zenonotes.data.local.ChecklistItem
import com.example.zenonotes.data.local.ChecklistOperations
import com.example.zenonotes.ui.theme.ZenoMotion
import kotlinx.coroutines.delay

private const val EMPTY_FIELD_SENTINEL = "\u200B"

/**
 * Interactive Google Keep–style checklist section for the Note Editor.
 * Renders active unchecked rows, an inline "+ List item" quick-add row,
 * and a collapsible "Completed (N)" dropdown section underneath.
 */
@Composable
fun NoteChecklistSection(
    items: List<ChecklistItem>,
    isDark: Boolean,
    fontSizeSp: Int,
    hideCursorHandles: Boolean = false,
    focusedItemId: String?,
    pendingFocusItemId: String?,
    focusRequestNonce: Int,
    isCompletedExpanded: Boolean,
    onToggleCompletedExpanded: () -> Unit,
    onToggleItem: (String) -> Unit,
    onTextChange: (String, String) -> Unit,
    onAddItemAfter: (afterItemId: String?, initialText: String) -> Unit,
    onRemoveItem: (String) -> Unit,
    onBackspaceEmptyItem: (String) -> Unit,
    onRowFocused: (String) -> Unit,
    onRowBlurred: (String) -> Unit,
    onPendingFocusConsumed: (String) -> Unit,
    onFocusedRowBoundsInRoot: ((Float, Float) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return

    val colorScheme = MaterialTheme.colorScheme
    val activeItems = remember(items) { ChecklistOperations.activeItems(items) }
    val completedItems = remember(items) { ChecklistOperations.completedItems(items) }

    Column(
        modifier = modifier.fillMaxWidth(),
    ) {
        // Active unchecked items
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            activeItems.forEach { item ->
                key(item.id) {
                    InteractiveChecklistRow(
                        item = item,
                        isDark = isDark,
                        fontSizeSp = fontSizeSp,
                        hideCursorHandles = hideCursorHandles,
                        isFocused = focusedItemId == item.id,
                        shouldRequestFocus = pendingFocusItemId == item.id,
                        focusRequestNonce = focusRequestNonce,
                        onToggleChecked = { onToggleItem(item.id) },
                        onTextChange = { text -> onTextChange(item.id, text) },
                        onEnterSplit = { trailingText ->
                            onAddItemAfter(item.id, trailingText)
                        },
                        onDeleteClick = { onRemoveItem(item.id) },
                        onBackspaceEmpty = { onBackspaceEmptyItem(item.id) },
                        onFocused = { onRowFocused(item.id) },
                        onBlurred = { onRowBlurred(item.id) },
                        onFocusRequestHandled = { onPendingFocusConsumed(item.id) },
                        onFocusedBoundsInRoot = onFocusedRowBoundsInRoot,
                    )
                }
            }
        }

        // Subtle "+ List item" quick-add action directly beneath active items
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable { onAddItemAfter(activeItems.lastOrNull()?.id, "") }
                .padding(vertical = 7.dp)
                .semantics { contentDescription = "Add list item" },
            verticalAlignment = Alignment.CenterVertically,
        ) {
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

        // Google Keep–style collapsible "Completed (N)" section (visible only when >= 1 item checked)
        AnimatedVisibility(
            visible = completedItems.isNotEmpty(),
            enter = expandVertically(ZenoMotion.glideTween(240)) + fadeIn(ZenoMotion.glideTween(180)),
            exit = shrinkVertically(ZenoMotion.glideExitTween(200)) + fadeOut(ZenoMotion.glideExitTween(160)),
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
                    animationSpec = ZenoMotion.glideTween(220),
                    label = "completedChevronRotation",
                )
                val completedHeaderLabel = "Completed (${completedItems.size})"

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
                    enter = expandVertically(ZenoMotion.glideTween(260)) + fadeIn(ZenoMotion.glideTween(200)),
                    exit = shrinkVertically(ZenoMotion.glideExitTween(220)) + fadeOut(ZenoMotion.glideExitTween(160)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        completedItems.forEach { item ->
                            key(item.id) {
                                InteractiveChecklistRow(
                                    item = item,
                                    isDark = isDark,
                                    fontSizeSp = fontSizeSp,
                                    hideCursorHandles = hideCursorHandles,
                                    isFocused = focusedItemId == item.id,
                                    shouldRequestFocus = pendingFocusItemId == item.id,
                                    focusRequestNonce = focusRequestNonce,
                                    onToggleChecked = { onToggleItem(item.id) },
                                    onTextChange = { text -> onTextChange(item.id, text) },
                                    onEnterSplit = { trailingText ->
                                        onAddItemAfter(activeItems.lastOrNull()?.id, trailingText)
                                    },
                                    onDeleteClick = { onRemoveItem(item.id) },
                                    onBackspaceEmpty = { onBackspaceEmptyItem(item.id) },
                                    onFocused = { onRowFocused(item.id) },
                                    onBlurred = { onRowBlurred(item.id) },
                                    onFocusRequestHandled = { onPendingFocusConsumed(item.id) },
                                    onFocusedBoundsInRoot = onFocusedRowBoundsInRoot,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InteractiveChecklistRow(
    item: ChecklistItem,
    isDark: Boolean,
    fontSizeSp: Int,
    hideCursorHandles: Boolean,
    isFocused: Boolean,
    shouldRequestFocus: Boolean,
    focusRequestNonce: Int,
    onToggleChecked: () -> Unit,
    onTextChange: (String) -> Unit,
    onEnterSplit: (String) -> Unit,
    onDeleteClick: () -> Unit,
    onBackspaceEmpty: () -> Unit,
    onFocused: () -> Unit,
    onBlurred: () -> Unit,
    onFocusRequestHandled: () -> Unit,
    onFocusedBoundsInRoot: ((Float, Float) -> Unit)? = null,
) {
    val colorScheme = MaterialTheme.colorScheme
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusRequester = remember(item.id) { FocusRequester() }
    var localFocused by remember(item.id) { mutableStateOf(false) }
    var lastRowBoundsInRoot by remember(item.id) { mutableStateOf<Pair<Float, Float>?>(null) }

    var fieldValue by remember(item.id) {
        mutableStateOf(TextFieldValue(item.text, TextRange(item.text.length)))
    }

    // Keep local TextFieldValue in sync with external changes (e.g. Undo/Redo)
    val localClean = fieldValue.text.replace(EMPTY_FIELD_SENTINEL, "")
    if (localClean != item.text) {
        fieldValue = if (item.text.isEmpty() && localFocused) {
            TextFieldValue(EMPTY_FIELD_SENTINEL, TextRange(1))
        } else {
            val clampedEnd = fieldValue.selection.end.coerceIn(0, item.text.length)
            TextFieldValue(item.text, TextRange(clampedEnd))
        }
    }

    LaunchedEffect(shouldRequestFocus, focusRequestNonce) {
        if (shouldRequestFocus) {
            delay(40L)
            runCatching { focusRequester.requestFocus() }
            keyboardController?.show()
            onFocusRequestHandled()
        }
    }

    fun splitAtCursorAndInsertBelow() {
        val raw = fieldValue.text.replace(EMPTY_FIELD_SENTINEL, "")
        val rawSelEnd = fieldValue.selection.end.coerceIn(0, fieldValue.text.length)
        val cleanCursor = fieldValue.text.substring(0, rawSelEnd).replace(EMPTY_FIELD_SENTINEL, "").length
            .coerceIn(0, raw.length)
        val before = raw.substring(0, cleanCursor)
        val after = raw.substring(cleanCursor)
        if (before != item.text) {
            onTextChange(before)
        }
        fieldValue = if (before.isEmpty() && localFocused) {
            TextFieldValue(EMPTY_FIELD_SENTINEL, TextRange(1))
        } else {
            TextFieldValue(before, TextRange(before.length))
        }
        onEnterSplit(after)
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
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Real tappable rounded-square checkbox on the left
        ChecklistSquareCheckbox(
            checked = item.isChecked,
            isDark = isDark,
            itemLabel = item.text.ifBlank { "empty item" },
            onClick = onToggleChecked,
        )

        Spacer(modifier = Modifier.width(6.dp))

        // Editable text input right next to the checkbox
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
                        // Detect software-keyboard Backspace on an empty row via sentinel removal
                        if (
                            item.text.isEmpty() &&
                            localFocused &&
                            fieldValue.text == EMPTY_FIELD_SENTINEL &&
                            incoming.text.isEmpty()
                        ) {
                            onBackspaceEmpty()
                            return@BasicTextField
                        }

                        // Handle newline inserted by soft keyboard or paste
                        if (incoming.text.contains('\n')) {
                            val stripped = incoming.text.replace(EMPTY_FIELD_SENTINEL, "")
                            val nlIndex = stripped.indexOf('\n')
                            val before = stripped.substring(0, nlIndex)
                            val after = stripped.substring(nlIndex + 1).replace('\n', ' ')
                            fieldValue = if (before.isEmpty() && localFocused) {
                                TextFieldValue(EMPTY_FIELD_SENTINEL, TextRange(1))
                            } else {
                                TextFieldValue(before, TextRange(before.length))
                            }
                            if (before != item.text) {
                                onTextChange(before)
                            }
                            onEnterSplit(after)
                            return@BasicTextField
                        }

                        val cleaned = incoming.text.replace(EMPTY_FIELD_SENTINEL, "")
                        if (cleaned.isEmpty()) {
                            fieldValue = if (localFocused) {
                                TextFieldValue(EMPTY_FIELD_SENTINEL, TextRange(1))
                            } else {
                                TextFieldValue("", TextRange(0))
                            }
                            if (item.text.isNotEmpty()) {
                                onTextChange("")
                            }
                        } else {
                            val rawStart = incoming.selection.start.coerceIn(0, incoming.text.length)
                            val rawEnd = incoming.selection.end.coerceIn(0, incoming.text.length)
                            val adjStart = incoming.text.substring(0, rawStart)
                                .replace(EMPTY_FIELD_SENTINEL, "").length
                            val adjEnd = incoming.text.substring(0, rawEnd)
                                .replace(EMPTY_FIELD_SENTINEL, "").length
                            fieldValue = TextFieldValue(cleaned, TextRange(adjStart, adjEnd))
                            if (cleaned != item.text) {
                                onTextChange(cleaned)
                            }
                        }
                    },
                    textStyle = rowTextStyle,
                    cursorBrush = SolidColor(colorScheme.primary),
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
                                    if (item.text.isEmpty()) {
                                        fieldValue = TextFieldValue(EMPTY_FIELD_SENTINEL, TextRange(1))
                                    } else {
                                        fieldValue = TextFieldValue(item.text, TextRange(item.text.length))
                                    }
                                    lastRowBoundsInRoot?.let { (top, bottom) ->
                                        onFocusedBoundsInRoot?.invoke(top, bottom)
                                    }
                                    onFocused()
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
                                        if (item.text.isEmpty()) {
                                            onBackspaceEmpty()
                                            true
                                        } else {
                                            false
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
                visible = isFocused || localFocused,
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
