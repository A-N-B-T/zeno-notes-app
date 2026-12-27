package com.example.zenonotes.ui.editor

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.zenonotes.ui.components.RainbowColorWheelSwatch
import com.example.zenonotes.ui.components.SamsungStyleColorPickerModal
import com.example.zenonotes.ui.theme.LocalIsDarkTheme
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

private const val SKETCH_MIN_STROKE_PX = 2f
private const val SKETCH_MAX_STROKE_PX = 48f
private const val SKETCH_MAX_HISTORY = 60

private enum class SketchTool {
    PEN,
    ERASER,
}

internal data class SketchStroke(
    val points: List<Offset>,
    val color: Color,
    val strokeWidthPx: Float,
)

/**
 * Full-screen native Jetpack Compose Sketch Pad with smooth Bezier finger strokes,
 * true whole-stroke object erasing, Undo & Redo history (including Clear),
 * reusable Swatches/Spectrum color picker, tapered press-to-expand brush-size wedge slider
 * with theme-matched floating `XX px` preview pill, and crisp PNG bitmap export.
 */
@Composable
fun SketchPadScreen(
    recentCustomColors: List<Long> = emptyList(),
    onAddRecentCustomColor: (Long) -> Unit = {},
    onClose: () -> Unit,
    onDone: (Bitmap) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current

    val canvasBackground = if (isDark) Color(0xFF1D1C1A) else Color(0xFFFAF9F4)
    val defaultInkColor = if (isDark) Color(0xFFEFECE6) else Color(0xFF23201D)
    val destructiveRed = if (isDark) Color(0xFFE07873) else Color(0xFFC8433B)

    var activeTool by remember { mutableStateOf(SketchTool.PEN) }
    var activeColor by remember(isDark) { mutableStateOf(defaultInkColor) }
    var strokeSizePx by remember { mutableFloatStateOf(12f) }
    var isAdjustingSlider by remember { mutableStateOf(false) }
    var showColorPicker by remember { mutableStateOf(false) }

    // Committed strokes and snapshot history (supports Undo & Redo across draw, erase, and Clear)
    val strokes = remember { mutableStateListOf<SketchStroke>() }
    val undoSnapshots = remember { mutableStateListOf<List<SketchStroke>>() }
    val redoSnapshots = remember { mutableStateListOf<List<SketchStroke>>() }

    // Live active drawing stroke & subtle eraser touch indicator
    var livePoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var eraserCursorPos by remember { mutableStateOf<Offset?>(null) }
    var liveRenderTick by remember { mutableIntStateOf(0) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    fun pushUndoSnapshot(snapshot: List<SketchStroke>) {
        undoSnapshots.add(snapshot)
        if (undoSnapshots.size > SKETCH_MAX_HISTORY) {
            undoSnapshots.removeAt(0)
        }
        redoSnapshots.clear()
    }

    BackHandler {
        if (showColorPicker) {
            showColorPicker = false
        } else {
            onClose()
        }
    }

    val canUndo = undoSnapshots.isNotEmpty()
    val canRedo = redoSnapshots.isNotEmpty()
    val canClear = strokes.isNotEmpty()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.surface)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
        ) {
            // Top Bar: Close (×), "Sketch", Undo, Redo, Clear pill, Done pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SketchCircleButton(
                        onClick = onClose,
                        contentDescription = "Close sketch pad",
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = null,
                            tint = colorScheme.onSurface,
                            modifier = Modifier.size(19.dp),
                        )
                    }

                    Text(
                        text = "Sketch",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colorScheme.onSurface,
                        maxLines = 1,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    // Undo button (exact Note Editor U-turn vector)
                    SketchCircleButton(
                        onClick = {
                            if (undoSnapshots.isNotEmpty()) {
                                val previous = undoSnapshots.removeAt(undoSnapshots.lastIndex)
                                redoSnapshots.add(strokes.toList())
                                if (redoSnapshots.size > SKETCH_MAX_HISTORY) {
                                    redoSnapshots.removeAt(0)
                                }
                                strokes.clear()
                                strokes.addAll(previous)
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        },
                        enabled = canUndo,
                        contentDescription = "Undo stroke",
                    ) {
                        Icon(
                            imageVector = UndoArrowIcon,
                            contentDescription = null,
                            tint = if (canUndo) {
                                colorScheme.onSurface
                            } else {
                                colorScheme.onSurfaceVariant.copy(alpha = 0.30f)
                            },
                            modifier = Modifier.size(19.dp),
                        )
                    }

                    // Redo button (exact Note Editor U-turn vector)
                    SketchCircleButton(
                        onClick = {
                            if (redoSnapshots.isNotEmpty()) {
                                val next = redoSnapshots.removeAt(redoSnapshots.lastIndex)
                                undoSnapshots.add(strokes.toList())
                                if (undoSnapshots.size > SKETCH_MAX_HISTORY) {
                                    undoSnapshots.removeAt(0)
                                }
                                strokes.clear()
                                strokes.addAll(next)
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        },
                        enabled = canRedo,
                        contentDescription = "Redo stroke",
                    ) {
                        Icon(
                            imageVector = RedoArrowIcon,
                            contentDescription = null,
                            tint = if (canRedo) {
                                colorScheme.onSurface
                            } else {
                                colorScheme.onSurfaceVariant.copy(alpha = 0.30f)
                            },
                            modifier = Modifier.size(19.dp),
                        )
                    }

                    // Coral-red Clear pill (elevated surface + 1.dp subtle border, undoable)
                    val clearBg = if (isDark) {
                        colorScheme.surfaceContainerHigh.copy(alpha = if (canClear) 1f else 0.55f)
                    } else {
                        colorScheme.surfaceContainerLowest.copy(alpha = if (canClear) 1f else 0.65f)
                    }
                    val clearBorder = if (isDark) {
                        colorScheme.outlineVariant.copy(alpha = if (canClear) 0.72f else 0.32f)
                    } else {
                        colorScheme.outlineVariant.copy(alpha = if (canClear) 0.78f else 0.38f)
                    }
                    Surface(
                        onClick = {
                            if (strokes.isNotEmpty()) {
                                pushUndoSnapshot(strokes.toList())
                                strokes.clear()
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                        },
                        enabled = canClear,
                        shape = CircleShape,
                        color = clearBg,
                        border = BorderStroke(1.dp, clearBorder),
                        modifier = Modifier
                            .height(38.dp)
                            .semantics { contentDescription = "Clear sketch" },
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 13.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Clear",
                                style = MaterialTheme.typography.labelLarge,
                                color = destructiveRed.copy(alpha = if (canClear) 1f else 0.34f),
                                maxLines = 1,
                            )
                        }
                    }

                    // Primary Done pill
                    Surface(
                        onClick = {
                            if (strokes.isEmpty()) {
                                onClose()
                            } else {
                                val bitmap = renderSketchToBitmap(
                                    strokes = strokes.toList(),
                                    canvasSize = canvasSize,
                                    backgroundColor = canvasBackground,
                                    densityScale = density.density,
                                )
                                onDone(bitmap)
                            }
                        },
                        shape = CircleShape,
                        color = colorScheme.primary,
                        contentColor = colorScheme.onPrimary,
                        modifier = Modifier
                            .height(38.dp)
                            .semantics { contentDescription = "Done sketching" },
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Done",
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            // Rounded dark/light drawing canvas
            val canvasShape = RoundedCornerShape(24.dp)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = canvasShape,
                color = canvasBackground,
                border = BorderStroke(
                    width = 0.75.dp,
                    color = colorScheme.outlineVariant.copy(alpha = if (isDark) 0.42f else 0.55f),
                ),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(canvasShape)
                        .onSizeChanged { canvasSize = it }
                        .pointerInput(activeTool, activeColor, strokeSizePx) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                down.consume()
                                if (showColorPicker) {
                                    showColorPicker = false
                                }
                                val pointerId = down.id

                                if (activeTool == SketchTool.ERASER) {
                                    // Whole-stroke object erasing: capture snapshot once per drag gesture
                                    val snapshotBeforeErase = strokes.toList()
                                    var erasedAnyInGesture = false
                                    val fingerTolerancePx = 11.dp.toPx()
                                    val brushBonusPx = (strokeSizePx * density.density * 0.22f)
                                        .coerceIn(0f, 12.dp.toPx())
                                    val eraserTolerancePx = fingerTolerancePx + brushBonusPx

                                    var lastPos = down.position
                                    eraserCursorPos = lastPos

                                    fun eraseIntersecting(from: Offset, to: Offset) {
                                        if (strokes.isEmpty()) return
                                        var removedHere = false
                                        for (idx in strokes.lastIndex downTo 0) {
                                            if (isStrokeHitByEraserSegment(
                                                    stroke = strokes[idx],
                                                    segStart = from,
                                                    segEnd = to,
                                                    eraserTolerancePx = eraserTolerancePx,
                                                )
                                            ) {
                                                strokes.removeAt(idx)
                                                removedHere = true
                                            }
                                        }
                                        if (removedHere) {
                                            erasedAnyInGesture = true
                                            liveRenderTick++
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    }

                                    // Support direct tap-to-erase as well as swipe-to-erase
                                    eraseIntersecting(lastPos, lastPos)

                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                        if (change.changedToUpIgnoreConsumed()) {
                                            change.consume()
                                            break
                                        }
                                        val pos = change.position
                                        eraserCursorPos = pos
                                        if ((pos - lastPos).getDistance() >= 1.5f) {
                                            eraseIntersecting(lastPos, pos)
                                            lastPos = pos
                                        }
                                        change.consume()
                                    }

                                    eraserCursorPos = null
                                    if (erasedAnyInGesture) {
                                        pushUndoSnapshot(snapshotBeforeErase)
                                    }
                                    liveRenderTick++
                                } else {
                                    // Smooth pen drawing
                                    val currentList = mutableListOf(down.position)
                                    livePoints = currentList.toList()
                                    liveRenderTick++

                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                        if (change.changedToUpIgnoreConsumed()) {
                                            change.consume()
                                            break
                                        }
                                        val pos = change.position
                                        val last = currentList.last()
                                        if ((pos - last).getDistance() >= 2.2f) {
                                            currentList.add(pos)
                                            livePoints = currentList.toList()
                                            liveRenderTick++
                                        }
                                        change.consume()
                                    }

                                    if (currentList.isNotEmpty()) {
                                        pushUndoSnapshot(strokes.toList())
                                        strokes.add(
                                            SketchStroke(
                                                points = currentList.toList(),
                                                color = activeColor,
                                                strokeWidthPx = strokeSizePx * density.density * 0.55f,
                                            ),
                                        )
                                    }
                                    livePoints = emptyList()
                                    liveRenderTick++
                                }
                            }
                        },
                ) {
                    // Subtle empty-canvas guidance prompt before first stroke
                    if (strokes.isEmpty() && livePoints.isEmpty()) {
                        Text(
                            text = "Draw with your finger",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.outline.copy(alpha = 0.5f),
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }

                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .semantics { contentDescription = "Sketch drawing canvas" },
                    ) {
                        val ignoredTick = liveRenderTick
                        if (ignoredTick >= 0) {
                            strokes.forEach { stroke ->
                                drawSmoothStroke(stroke)
                            }
                            if (livePoints.isNotEmpty()) {
                                drawSmoothStroke(
                                    SketchStroke(
                                        points = livePoints,
                                        color = activeColor,
                                        strokeWidthPx = strokeSizePx * density.density * 0.55f,
                                    ),
                                )
                            }
                            eraserCursorPos?.let { pos ->
                                val ringRadius = (12.dp.toPx() + (strokeSizePx * density.density * 0.16f))
                                    .coerceIn(12.dp.toPx(), 24.dp.toPx())
                                drawCircle(
                                    color = colorScheme.onSurface.copy(alpha = 0.10f),
                                    radius = ringRadius,
                                    center = pos,
                                )
                                drawCircle(
                                    color = colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                    radius = ringRadius,
                                    center = pos,
                                    style = Stroke(width = 1.25.dp.toPx()),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Bottom Controls Bar: [Pen | Eraser] tool pill, Rainbow picker, Tapered Wedge slider, Active color dot
            SketchBottomToolBar(
                activeTool = activeTool,
                activeColor = activeColor,
                strokeSizePx = strokeSizePx,
                isAdjustingSlider = isAdjustingSlider,
                isDark = isDark,
                onSelectPen = {
                    activeTool = SketchTool.PEN
                    showColorPicker = false
                },
                onSelectEraser = {
                    activeTool = SketchTool.ERASER
                    showColorPicker = false
                },
                onToggleColorPicker = {
                    activeTool = SketchTool.PEN
                    showColorPicker = !showColorPicker
                },
                onStrokeSizeChange = { next ->
                    if (!isAdjustingSlider) {
                        isAdjustingSlider = true
                    }
                    strokeSizePx = next
                },
                onStrokeSizeChangeFinished = {
                    isAdjustingSlider = false
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
            )
        }

        // Bottom-anchored Samsung Notes–style Swatches / Spectrum Color Picker modal
        AnimatedVisibility(
            visible = showColorPicker,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(160)),
            modifier = Modifier
                .fillMaxSize()
                .zIndex(25f),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = if (isDark) 0.56f else 0.34f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { showColorPicker = false },
                    )
                    .padding(start = 14.dp, end = 14.dp, top = 16.dp, bottom = 14.dp),
                contentAlignment = Alignment.BottomCenter,
            ) {
                SamsungStyleColorPickerModal(
                    initialColor = activeColor,
                    recentColors = recentCustomColors,
                    isDark = isDark,
                    onDismiss = { showColorPicker = false },
                    onConfirm = { chosen ->
                        activeColor = chosen
                        activeTool = SketchTool.PEN
                        onAddRecentCustomColor(chosen.toArgb().toLong() and 0xFFFFFFFFL)
                        showColorPicker = false
                    },
                    modifier = Modifier
                        .animateEnterExit(
                            enter = slideInVertically(tween(240, easing = FastOutSlowInEasing)) { it / 6 },
                            exit = slideOutVertically(tween(180, easing = FastOutSlowInEasing)) { it / 6 },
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
}

@Composable
private fun SketchBottomToolBar(
    activeTool: SketchTool,
    activeColor: Color,
    strokeSizePx: Float,
    isAdjustingSlider: Boolean,
    isDark: Boolean,
    onSelectPen: () -> Unit,
    onSelectEraser: () -> Unit,
    onToggleColorPicker: () -> Unit,
    onStrokeSizeChange: (Float) -> Unit,
    onStrokeSizeChangeFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val barBg = if (isDark) colorScheme.surfaceContainerHigh else colorScheme.surfaceContainerLowest
    val barShadow = if (isDark) Color.Black.copy(alpha = 0.48f) else Color(0xFF23201D).copy(alpha = 0.14f)
    val density = LocalDensity.current
    val sizeInt = strokeSizePx.roundToInt()

    // Measure actual wedge horizontal span inside the bottom bar for accurate popup tracking
    var barRootX by remember { mutableFloatStateOf(0f) }
    var wedgeRootX by remember { mutableFloatStateOf(0f) }
    var wedgeWidthPx by remember { mutableFloatStateOf(0f) }
    var popupWidthPx by remember { mutableIntStateOf(0) }

    // Match ZenoToastPill container & border tokens 1-for-1 (no inverted colors)
    val toastContainerColor = if (isDark) {
        colorScheme.surfaceContainerHigh
    } else {
        colorScheme.surfaceContainerLowest
    }
    val toastBorderColor = if (isDark) {
        colorScheme.outlineVariant.copy(alpha = 0.72f)
    } else {
        colorScheme.outlineVariant.copy(alpha = 0.78f)
    }
    val toastTextColor = colorScheme.onSurface

    val fraction = ((strokeSizePx - SKETCH_MIN_STROKE_PX) / (SKETCH_MAX_STROKE_PX - SKETCH_MIN_STROKE_PX))
        .coerceIn(0f, 1f)

    Box(
        modifier = modifier.onGloballyPositioned { coords ->
            barRootX = coords.positionInRoot().x
        },
    ) {
        // Floating theme-matched brush-size pill above the active drag point on the tapered wedge
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopStart)
                .offset(y = (-54).dp)
                .zIndex(15f),
        ) {
            val maxContainerPx = with(density) { maxWidth.toPx() }
            val fallbackPopupWidthPx = with(density) { 88.dp.toPx() }
            val effectivePopupWidth = if (popupWidthPx > 0) popupWidthPx.toFloat() else fallbackPopupWidthPx
            val edgeMarginPx = with(density) { 8.dp.toPx() }

            val anchorCenterX = if (wedgeWidthPx > 1f) {
                (wedgeRootX - barRootX) + wedgeWidthPx * fraction
            } else {
                val trackStart = with(density) { 142.dp.toPx() }
                val trackEnd = (maxContainerPx - with(density) { 46.dp.toPx() }).coerceAtLeast(trackStart + 1f)
                trackStart + (trackEnd - trackStart) * fraction
            }
            val maxOffset = (maxContainerPx - effectivePopupWidth - edgeMarginPx).coerceAtLeast(edgeMarginPx)
            val previewOffsetX = (anchorCenterX - effectivePopupWidth / 2f)
                .coerceIn(edgeMarginPx, maxOffset)
                .roundToInt()

            AnimatedVisibility(
                visible = isAdjustingSlider,
                enter = fadeIn(tween(130)) + scaleIn(
                    animationSpec = tween(150, easing = FastOutSlowInEasing),
                    initialScale = 0.88f,
                    transformOrigin = TransformOrigin(0.5f, 1f),
                ),
                exit = fadeOut(tween(120)) + scaleOut(
                    animationSpec = tween(120, easing = FastOutSlowInEasing),
                    targetScale = 0.90f,
                    transformOrigin = TransformOrigin(0.5f, 1f),
                ),
                modifier = Modifier
                    .offset { IntOffset(previewOffsetX, 0) }
                    .onSizeChanged { popupWidthPx = it.width },
            ) {
                Surface(
                    shape = CircleShape,
                    color = toastContainerColor,
                    contentColor = toastTextColor,
                    shadowElevation = 6.dp,
                    border = BorderStroke(1.dp, toastBorderColor),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val previewDotColor = if (activeTool == SketchTool.ERASER) {
                            colorScheme.primary
                        } else {
                            activeColor
                        }
                        val lowContrastDot = sketchContrastRatio(previewDotColor, toastContainerColor) < 2.0f
                        val dotBorderColor = if (lowContrastDot) {
                            colorScheme.onSurface.copy(alpha = 0.45f)
                        } else {
                            colorScheme.outlineVariant.copy(alpha = 0.55f)
                        }
                        val previewDotDp = (strokeSizePx * 0.40f).coerceIn(5f, 18f).dp
                        Box(
                            modifier = Modifier
                                .size(previewDotDp)
                                .clip(CircleShape)
                                .background(previewDotColor)
                                .border(
                                    width = if (lowContrastDot) 1.dp else 0.75.dp,
                                    color = dotBorderColor,
                                    shape = CircleShape,
                                ),
                        )
                        Text(
                            text = "$sizeInt px",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = toastTextColor,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .shadow(
                    elevation = 10.dp,
                    shape = CircleShape,
                    ambientColor = barShadow,
                    spotColor = barShadow,
                ),
            shape = CircleShape,
            color = barBg,
            border = BorderStroke(
                width = 0.75.dp,
                color = colorScheme.outlineVariant.copy(alpha = if (isDark) 0.42f else 0.50f),
            ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 8.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Left rounded tool switcher pill: Pen & Tilted Baseline Eraser with smooth sliding indicator
                val toolPillBg = if (isDark) {
                    colorScheme.surfaceContainer.copy(alpha = 0.90f)
                } else {
                    colorScheme.surfaceContainerLow
                }
                val penActive = activeTool == SketchTool.PEN
                val eraserActive = activeTool == SketchTool.ERASER
                val toolSlideFraction by animateFloatAsState(
                    targetValue = if (eraserActive) 1f else 0f,
                    animationSpec = spring(
                        dampingRatio = 0.78f,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                    label = "sketchToolSlide",
                )
                val penTint by animateColorAsState(
                    targetValue = if (penActive) colorScheme.primary else colorScheme.onSurfaceVariant,
                    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                    label = "sketchPenTint",
                )
                val eraserTint by animateColorAsState(
                    targetValue = if (eraserActive) colorScheme.primary else colorScheme.onSurfaceVariant,
                    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                    label = "sketchEraserTint",
                )
                val penScale by animateFloatAsState(
                    targetValue = if (penActive) 1.05f else 0.94f,
                    animationSpec = spring(
                        dampingRatio = 0.76f,
                        stiffness = Spring.StiffnessMedium,
                    ),
                    label = "sketchPenScale",
                )
                val eraserScale by animateFloatAsState(
                    targetValue = if (eraserActive) 1.05f else 0.94f,
                    animationSpec = spring(
                        dampingRatio = 0.76f,
                        stiffness = Spring.StiffnessMedium,
                    ),
                    label = "sketchEraserScale",
                )

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(toolPillBg)
                        .border(
                            width = 0.75.dp,
                            color = colorScheme.outlineVariant.copy(alpha = if (isDark) 0.36f else 0.42f),
                            shape = CircleShape,
                        )
                        .padding(3.dp),
                ) {
                    // Sliding circular active pill indicator behind the two tool buttons
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .graphicsLayer {
                                translationX = toolSlideFraction * 38.dp.toPx()
                            }
                            .clip(CircleShape)
                            .background(colorScheme.primary.copy(alpha = 0.20f)),
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = onSelectPen,
                                )
                                .semantics { contentDescription = "Pen tool" },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = SketchPenOutlineIcon,
                                contentDescription = null,
                                tint = penTint,
                                modifier = Modifier
                                    .size(19.dp)
                                    .graphicsLayer {
                                        scaleX = penScale
                                        scaleY = penScale
                                    },
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = onSelectEraser,
                                )
                                .semantics { contentDescription = "Eraser tool" },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = SketchEraserBaselineIcon,
                                contentDescription = null,
                                tint = eraserTint,
                                modifier = Modifier
                                    .size(19.dp)
                                    .graphicsLayer {
                                        scaleX = eraserScale
                                        scaleY = eraserScale
                                    },
                            )
                        }
                    }
                }

                // Rainbow color-wheel picker button
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    RainbowColorWheelSwatch(
                        size = 26.dp,
                        onClick = onToggleColorPicker,
                        contentDescription = "Pick brush color",
                    )
                }

                // Tapered Brush-Stroke Wedge size slider (press-to-expand spring, 46dp touch target)
                TaperedBrushWedgeSlider(
                    value = strokeSizePx,
                    valueRange = SKETCH_MIN_STROKE_PX..SKETCH_MAX_STROKE_PX,
                    isPressed = isAdjustingSlider,
                    activeColor = activeColor,
                    isEraserActive = activeTool == SketchTool.ERASER,
                    barBackgroundColor = barBg,
                    isDark = isDark,
                    onValueChange = onStrokeSizeChange,
                    onValueChangeFinished = onStrokeSizeChangeFinished,
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .onGloballyPositioned { coords ->
                            wedgeRootX = coords.positionInRoot().x
                            wedgeWidthPx = coords.size.width.toFloat()
                        },
                )

                // Display-only circular active brush color dot on far right (non-interactive; no static numeric readout)
                val dotLowContrast = sketchContrastRatio(activeColor, barBg) < 2.0f
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(activeColor)
                        .border(
                            width = if (dotLowContrast) 1.25.dp else 1.dp,
                            color = if (dotLowContrast) {
                                colorScheme.onSurface.copy(alpha = 0.45f)
                            } else {
                                colorScheme.outlineVariant.copy(alpha = 0.72f)
                            },
                            shape = CircleShape,
                        )
                        .semantics { contentDescription = "Active brush color" },
                )
            }
        }
    }
}

/**
 * Custom Compose Canvas Tapered Brush-Stroke Wedge slider:
 * - Organic G1-continuous teardrop/wedge silhouette tapering from ~2.dp on the left to ~16.dp on the right at rest.
 * - Expands smoothly on press & drag via spring animation up to ~24.dp at the thick end.
 * - Clean fill up to the current size with a crisp thin hairline indicator inside the wedge (no external thumb).
 */
@Composable
private fun TaperedBrushWedgeSlider(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    isPressed: Boolean,
    activeColor: Color,
    isEraserActive: Boolean,
    barBackgroundColor: Color,
    isDark: Boolean,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val expandProgress by animateFloatAsState(
        targetValue = if (isPressed) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.68f,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "taperedWedgeExpand",
    )

    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(1f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    // Use active brush color when clearly chromatic and visible; otherwise fall back to warm primary accent
    val targetFillColor = remember(activeColor, isEraserActive, barBackgroundColor, colorScheme.primary) {
        if (isEraserActive) {
            colorScheme.primary
        } else {
            val hsv = FloatArray(3)
            AndroidColor.colorToHSV(activeColor.toArgb(), hsv)
            val isNeutralOrWhite = hsv[1] < 0.14f
            val lowContrast = sketchContrastRatio(activeColor, barBackgroundColor) < 2.1f
            if (isNeutralOrWhite || lowContrast) colorScheme.primary else activeColor
        }
    }
    val fillColor by animateColorAsState(
        targetValue = targetFillColor,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "taperedWedgeFillColor",
    )
    val trackColor = colorScheme.outlineVariant.copy(alpha = if (isDark) 0.42f else 0.54f)
    val trackOutlineColor = colorScheme.outlineVariant.copy(alpha = if (isDark) 0.58f else 0.66f)
    val hairlineColor = if (fillColor.luminance() > 0.46f) {
        Color(0xFF161514).copy(alpha = 0.72f)
    } else {
        Color(0xFFFAF9F4).copy(alpha = 0.88f)
    }

    Canvas(
        modifier = modifier
            .pointerInput(valueRange) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()

                    fun valueForX(x: Float): Float {
                        val width = size.width.toFloat().coerceAtLeast(1f)
                        val padLeft = 2.dp.toPx()
                        val padRight = 6.dp.toPx()
                        val usable = (width - padLeft - padRight).coerceAtLeast(1f)
                        val nextFrac = ((x - padLeft) / usable).coerceIn(0f, 1f)
                        return valueRange.start + nextFrac * span
                    }

                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onValueChange(valueForX(down.position.x))

                    val pointerId = down.id
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                        if (change.changedToUpIgnoreConsumed()) {
                            change.consume()
                            break
                        }
                        onValueChange(valueForX(change.position.x))
                        change.consume()
                    }
                    onValueChangeFinished()
                }
            }
            .semantics { contentDescription = "Stroke width slider" },
    ) {
        val w = size.width
        val h = size.height
        if (w <= 4f || h <= 4f) return@Canvas

        // Medium-thick resting profile: ~3.5.dp left -> ~21.dp right; Pressed/dragging: ~4.5.dp left -> ~29.dp right
        val rLeft = (1.75f + 0.5f * expandProgress).dp.toPx()
        val rRight = (10.5f + 4.0f * expandProgress).dp.toPx().coerceAtMost(h * 0.46f)
        val cy = h / 2f
        val xL = rLeft
        val xR = (w - rRight).coerceAtLeast(xL + 2f)
        val d = (xR - xL).coerceAtLeast(1f)

        val sinAlpha = ((rRight - rLeft) / d).coerceIn(-0.98f, 0.98f)
        val cosAlpha = sqrt((1f - sinAlpha * sinAlpha).coerceAtLeast(0f))
        val alphaDeg = (asin(sinAlpha) * 180.0 / PI).toFloat()

        val topLeftX = xL - rLeft * sinAlpha
        val topLeftY = cy - rLeft * cosAlpha
        val topRightX = xR - rRight * sinAlpha
        val topRightY = cy - rRight * cosAlpha
        val botLeftX = xL - rLeft * sinAlpha
        val botLeftY = cy + rLeft * cosAlpha

        // Build exact G1-continuous tangent teardrop/wedge silhouette
        val wedgePath = Path().apply {
            moveTo(topLeftX, topLeftY)
            lineTo(topRightX, topRightY)
            arcTo(
                rect = Rect(
                    left = xR - rRight,
                    top = cy - rRight,
                    right = xR + rRight,
                    bottom = cy + rRight,
                ),
                startAngleDegrees = -90f - alphaDeg,
                sweepAngleDegrees = 180f + 2f * alphaDeg,
                forceMoveTo = false,
            )
            lineTo(botLeftX, botLeftY)
            arcTo(
                rect = Rect(
                    left = xL - rLeft,
                    top = cy - rLeft,
                    right = xL + rLeft,
                    bottom = cy + rLeft,
                ),
                startAngleDegrees = 90f + alphaDeg,
                sweepAngleDegrees = 180f - 2f * alphaDeg,
                forceMoveTo = false,
            )
            close()
        }

        // Fill wedge track, active brush-size region, and crisp inner hairline indicator
        clipPath(wedgePath) {
            drawRect(color = trackColor)

            val minFillX = (rLeft * 2.2f).coerceAtMost(w)
            val fillX = (minFillX + (w - minFillX) * fraction).coerceIn(minFillX, w)
            drawRect(
                color = fillColor,
                topLeft = Offset.Zero,
                size = Size(width = fillX, height = h),
            )

            // Thin crisp hairline positioned cleanly inside the filled edge of the wedge
            val hairlineWidth = (1.75f + 0.35f * expandProgress).dp.toPx()
            val hairlineX = (fillX - hairlineWidth * 0.75f).coerceIn(rLeft + 1.5.dp.toPx(), w - 2.5.dp.toPx())
            drawLine(
                color = hairlineColor,
                start = Offset(hairlineX, 0f),
                end = Offset(hairlineX, h),
                strokeWidth = hairlineWidth,
                cap = StrokeCap.Round,
            )
        }

        // Whisper-subtle outline framing the full wedge silhouette cleanly
        drawPath(
            path = wedgePath,
            color = trackOutlineColor,
            style = Stroke(width = 0.75.dp.toPx()),
        )
    }
}

@Composable
private fun SketchCircleButton(
    onClick: () -> Unit,
    contentDescription: String,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .size(38.dp)
            .semantics { this.contentDescription = contentDescription },
        shape = CircleShape,
        color = colorScheme.surfaceContainer,
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}

/**
 * Clean tilted outlined pen/pencil vector icon matching our bottom bar stroke weight.
 */
private val SketchPenOutlineIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "SketchPenOutline",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        // Outer tilted pencil/pen body with pointed tip at bottom-left
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.85f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(4.0f, 20.0f)
            lineTo(5.2f, 15.1f)
            lineTo(15.6f, 4.7f)
            curveTo(16.4f, 3.9f, 17.7f, 3.9f, 18.5f, 4.7f)
            lineTo(19.3f, 5.5f)
            curveTo(20.1f, 6.3f, 20.1f, 7.6f, 19.3f, 8.4f)
            lineTo(8.9f, 18.8f)
            close()
        }
        // Subtle collar band near the upper end
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.75f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(13.8f, 6.5f)
            lineTo(17.5f, 10.2f)
        }
    }.build()
}

/**
 * Clean tilted rectangular two-section rubber eraser resting on a crisp horizontal baseline,
 * with matching outline stroke weight to [SketchPenOutlineIcon].
 */
private val SketchEraserBaselineIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "SketchEraserBaseline",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        // Tilted rectangular rubber eraser resting flush on y = 19.8 baseline
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.85f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(7.2f, 19.8f)
            lineTo(4.1f, 16.7f)
            curveTo(3.3f, 15.9f, 3.3f, 14.6f, 4.1f, 13.8f)
            lineTo(12.8f, 5.1f)
            curveTo(13.6f, 4.3f, 14.9f, 4.3f, 15.7f, 5.1f)
            lineTo(19.3f, 8.7f)
            curveTo(20.1f, 9.5f, 20.1f, 10.8f, 19.3f, 11.6f)
            lineTo(11.1f, 19.8f)
            close()
        }
        // Center divider band separating the two sections of the rubber eraser
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(8.45f, 9.45f)
            lineTo(14.95f, 15.95f)
        }
        // Crisp horizontal baseline beneath the bottom edge
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.85f,
            strokeLineCap = StrokeCap.Round,
        ) {
            moveTo(3.8f, 19.8f)
            lineTo(20.4f, 19.8f)
        }
    }.build()
}

private fun sketchContrastRatio(a: Color, b: Color): Float {
    val l1 = max(a.luminance(), b.luminance())
    val l2 = min(a.luminance(), b.luminance())
    return (l1 + 0.05f) / (l2 + 0.05f)
}

/**
 * Pure geometric hit-test for whole-stroke object erasing.
 * Returns true if the eraser segment ([segStart] -> [segEnd]) comes within
 * `stroke.strokeWidthPx / 2f + eraserTolerancePx` of any point or segment of [stroke].
 */
internal fun isStrokeHitByEraserSegment(
    stroke: SketchStroke,
    segStart: Offset,
    segEnd: Offset,
    eraserTolerancePx: Float,
): Boolean {
    val pts = stroke.points
    if (pts.isEmpty()) return false

    val threshold = (stroke.strokeWidthPx * 0.5f) + eraserTolerancePx
    val thresholdSq = threshold * threshold

    if (pts.size == 1) {
        return pointToSegmentDistanceSq(pts[0], segStart, segEnd) <= thresholdSq
    }

    // Fast bounding-box rejection for eraser segment
    val eMinX = min(segStart.x, segEnd.x) - threshold
    val eMaxX = max(segStart.x, segEnd.x) + threshold
    val eMinY = min(segStart.y, segEnd.y) - threshold
    val eMaxY = max(segStart.y, segEnd.y) + threshold

    for (i in 0 until pts.lastIndex) {
        val a = pts[i]
        val b = pts[i + 1]
        if (max(a.x, b.x) < eMinX || min(a.x, b.x) > eMaxX ||
            max(a.y, b.y) < eMinY || min(a.y, b.y) > eMaxY
        ) {
            continue
        }
        if (segmentsIntersect(a, b, segStart, segEnd) ||
            segmentToSegmentDistanceSq(a, b, segStart, segEnd) <= thresholdSq
        ) {
            return true
        }
    }
    return false
}

private fun segmentToSegmentDistanceSq(
    a1: Offset,
    a2: Offset,
    b1: Offset,
    b2: Offset,
): Float {
    val d1 = pointToSegmentDistanceSq(a1, b1, b2)
    val d2 = pointToSegmentDistanceSq(a2, b1, b2)
    val d3 = pointToSegmentDistanceSq(b1, a1, a2)
    val d4 = pointToSegmentDistanceSq(b2, a1, a2)
    return min(min(d1, d2), min(d3, d4))
}

private fun pointToSegmentDistanceSq(
    p: Offset,
    s1: Offset,
    s2: Offset,
): Float {
    val dx = s2.x - s1.x
    val dy = s2.y - s1.y
    val lenSq = dx * dx + dy * dy
    if (lenSq <= 1e-6f) {
        val px = p.x - s1.x
        val py = p.y - s1.y
        return px * px + py * py
    }
    val t = (((p.x - s1.x) * dx + (p.y - s1.y) * dy) / lenSq).coerceIn(0f, 1f)
    val projX = s1.x + t * dx
    val projY = s1.y + t * dy
    val rx = p.x - projX
    val ry = p.y - projY
    return rx * rx + ry * ry
}

private fun segmentsIntersect(
    p1: Offset,
    p2: Offset,
    q1: Offset,
    q2: Offset,
): Boolean {
    fun cross(a: Offset, b: Offset, c: Offset): Float =
        (b.x - a.x) * (c.y - a.y) - (b.y - a.y) * (c.x - a.x)

    val d1 = cross(q1, q2, p1)
    val d2 = cross(q1, q2, p2)
    val d3 = cross(p1, p2, q1)
    val d4 = cross(p1, p2, q2)

    return ((d1 > 0f && d2 < 0f) || (d1 < 0f && d2 > 0f)) &&
        ((d3 > 0f && d4 < 0f) || (d3 < 0f && d4 > 0f))
}

private fun DrawScope.drawSmoothStroke(stroke: SketchStroke) {
    val pts = stroke.points
    if (pts.isEmpty()) return

    if (pts.size == 1) {
        drawCircle(
            color = stroke.color,
            radius = (stroke.strokeWidthPx / 2f).coerceAtLeast(1.5f),
            center = pts.first(),
        )
        return
    }

    val path = Path().apply {
        moveTo(pts[0].x, pts[0].y)
        if (pts.size == 2) {
            lineTo(pts[1].x, pts[1].y)
        } else {
            for (i in 1 until pts.size - 1) {
                val midX = (pts[i].x + pts[i + 1].x) / 2f
                val midY = (pts[i].y + pts[i + 1].y) / 2f
                quadraticTo(pts[i].x, pts[i].y, midX, midY)
            }
            lineTo(pts.last().x, pts.last().y)
        }
    }

    drawPath(
        path = path,
        color = stroke.color,
        style = Stroke(
            width = stroke.strokeWidthPx,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        ),
    )
}

private fun renderSketchToBitmap(
    strokes: List<SketchStroke>,
    canvasSize: IntSize,
    backgroundColor: Color,
    densityScale: Float,
): Bitmap {
    val srcW = canvasSize.width.coerceAtLeast(720)
    val srcH = canvasSize.height.coerceAtLeast(960)
    val maxExportDim = 1440f
    val longest = max(srcW, srcH).toFloat()
    val scale = if (longest > maxExportDim) maxExportDim / longest else 1f
    val outW = (srcW * scale).roundToInt().coerceAtLeast(1)
    val outH = (srcH * scale).roundToInt().coerceAtLeast(1)

    val result = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
    val outCanvas = AndroidCanvas(result)
    outCanvas.drawColor(backgroundColor.toArgb())

    val paint = AndroidPaint().apply {
        isAntiAlias = true
        isDither = true
        style = AndroidPaint.Style.STROKE
        strokeCap = AndroidPaint.Cap.ROUND
        strokeJoin = AndroidPaint.Join.ROUND
    }
    val dotPaint = AndroidPaint().apply {
        isAntiAlias = true
        style = AndroidPaint.Style.FILL
    }

    for (stroke in strokes) {
        val pts = stroke.points
        if (pts.isEmpty()) continue
        val scaledWidth = (stroke.strokeWidthPx * scale).coerceAtLeast(2f * densityScale * 0.4f)
        if (pts.size == 1) {
            dotPaint.color = stroke.color.toArgb()
            outCanvas.drawCircle(pts[0].x * scale, pts[0].y * scale, scaledWidth / 2f, dotPaint)
            continue
        }

        paint.strokeWidth = scaledWidth
        paint.color = stroke.color.toArgb()

        val path = AndroidPath().apply {
            moveTo(pts[0].x * scale, pts[0].y * scale)
            if (pts.size == 2) {
                lineTo(pts[1].x * scale, pts[1].y * scale)
            } else {
                for (i in 1 until pts.size - 1) {
                    val midX = ((pts[i].x + pts[i + 1].x) / 2f) * scale
                    val midY = ((pts[i].y + pts[i + 1].y) / 2f) * scale
                    quadTo(pts[i].x * scale, pts[i].y * scale, midX, midY)
                }
                lineTo(pts.last().x * scale, pts.last().y * scale)
            }
        }
        outCanvas.drawPath(path, paint)
    }

    return result
}
