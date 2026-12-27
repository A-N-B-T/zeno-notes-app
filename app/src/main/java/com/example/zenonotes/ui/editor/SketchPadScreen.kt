package com.example.zenonotes.ui.editor

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.AutoFixNormal
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.zenonotes.ui.components.RainbowColorWheelSwatch
import com.example.zenonotes.ui.components.SamsungStyleColorPickerModal
import com.example.zenonotes.ui.theme.LocalIsDarkTheme
import kotlin.math.max
import kotlin.math.roundToInt

private enum class SketchTool {
    PEN,
    ERASER,
}

private data class SketchStroke(
    val points: List<Offset>,
    val color: Color,
    val strokeWidthPx: Float,
    val isEraser: Boolean,
)

/**
 * Full-screen native Jetpack Compose Sketch Pad with smooth Bezier finger strokes,
 * Pen/Eraser tools, undo history (including Clear), reusable Swatches/Spectrum color picker,
 * stroke-width slider with floating `XX px` preview pill, and crisp PNG bitmap export.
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

    var activeTool by remember { mutableStateOf(SketchTool.PEN) }
    var activeColor by remember(isDark) { mutableStateOf(defaultInkColor) }
    var strokeSizePx by remember { mutableFloatStateOf(12f) }
    var isAdjustingSlider by remember { mutableStateOf(false) }
    var showColorPicker by remember { mutableStateOf(false) }

    // Committed strokes and snapshot history (supports undoing both strokes and Clear)
    val strokes = remember { mutableStateListOf<SketchStroke>() }
    val undoSnapshots = remember { mutableStateListOf<List<SketchStroke>>() }

    // Live active stroke state
    var livePoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var liveRenderTick by remember { mutableIntStateOf(0) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    BackHandler {
        if (showColorPicker) {
            showColorPicker = false
        } else {
            onClose()
        }
    }

    val canUndo = undoSnapshots.isNotEmpty()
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
            // Top Bar: Close (×), "Sketch", Undo, Clear/Trash, Done pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SketchCircleButton(
                        onClick = onClose,
                        contentDescription = "Close sketch pad",
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = null,
                            tint = colorScheme.onSurface,
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    Text(
                        text = "Sketch",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colorScheme.onSurface,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SketchCircleButton(
                        onClick = {
                            if (undoSnapshots.isNotEmpty()) {
                                val previous = undoSnapshots.removeAt(undoSnapshots.lastIndex)
                                strokes.clear()
                                strokes.addAll(previous)
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        },
                        enabled = canUndo,
                        contentDescription = "Undo stroke",
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Undo,
                            contentDescription = null,
                            tint = colorScheme.onSurfaceVariant.copy(alpha = if (canUndo) 1f else 0.32f),
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    SketchCircleButton(
                        onClick = {
                            if (strokes.isNotEmpty()) {
                                undoSnapshots.add(strokes.toList())
                                strokes.clear()
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                        },
                        enabled = canClear,
                        contentDescription = "Clear sketch",
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = null,
                            tint = colorScheme.onSurfaceVariant.copy(alpha = if (canClear) 1f else 0.32f),
                            modifier = Modifier.size(20.dp),
                        )
                    }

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
                        modifier = Modifier.semantics { contentDescription = "Done sketching" },
                    ) {
                        Text(
                            text = "Done",
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                        )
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
                                val currentList = mutableListOf(down.position)
                                livePoints = currentList.toList()
                                liveRenderTick++

                                val pointerId = down.id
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
                                    undoSnapshots.add(strokes.toList())
                                    if (undoSnapshots.size > 60) {
                                        undoSnapshots.removeAt(0)
                                    }
                                    strokes.add(
                                        SketchStroke(
                                            points = currentList.toList(),
                                            color = activeColor,
                                            strokeWidthPx = strokeSizePx * density.density * 0.55f,
                                            isEraser = activeTool == SketchTool.ERASER,
                                        ),
                                    )
                                }
                                livePoints = emptyList()
                                liveRenderTick++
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

                    // Offscreen compositing canvas so Eraser (BlendMode.Clear) cleanly reveals canvasBackground
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                            .semantics { contentDescription = "Sketch drawing canvas" },
                    ) {
                        // Reference liveRenderTick to trigger redraw smoothly during active finger strokes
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
                                        isEraser = activeTool == SketchTool.ERASER,
                                    ),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Bottom Controls Bar: Pen, Eraser, Rainbow picker, Slider with floating preview, Active color dot, Size label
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
                    isAdjustingSlider = true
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

    Box(modifier = modifier) {
        // Floating size preview pill (e.g., `24 px`) right above the slider while dragging
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .offset(y = (-52).dp)
                .zIndex(15f),
        ) {
            val fraction = ((strokeSizePx - 2f) / 46f).coerceIn(0f, 1f)
            val previewOffsetX = with(density) {
                val trackStart = 128.dp.toPx()
                val trackEnd = (maxWidth.toPx() - 78.dp.toPx()).coerceAtLeast(trackStart + 1f)
                val centerX = trackStart + (trackEnd - trackStart) * fraction
                (centerX - 44.dp.toPx()).roundToInt().coerceIn(8, (maxWidth.toPx() - 96.dp.toPx()).roundToInt().coerceAtLeast(8))
            }

            AnimatedVisibility(
                visible = isAdjustingSlider,
                enter = fadeIn(tween(110)) + scaleIn(tween(130), initialScale = 0.88f),
                exit = fadeOut(tween(110)) + scaleOut(tween(110), targetScale = 0.90f),
                modifier = Modifier.offset { IntOffset(previewOffsetX, 0) },
            ) {
                Surface(
                    shape = CircleShape,
                    color = colorScheme.inverseSurface,
                    contentColor = colorScheme.inverseOnSurface,
                    shadowElevation = 8.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val previewDotDp = (strokeSizePx * 0.42f).coerceIn(4f, 18f).dp
                        Box(
                            modifier = Modifier
                                .size(previewDotDp)
                                .clip(CircleShape)
                                .background(
                                    if (activeTool == SketchTool.ERASER) colorScheme.inverseOnSurface else activeColor,
                                )
                                .border(0.5.dp, colorScheme.outlineVariant.copy(alpha = 0.5f), CircleShape),
                        )
                        Text(
                            text = "$sizeInt px",
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.inverseOnSurface,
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
            border = BorderStroke(0.75.dp, colorScheme.outlineVariant.copy(alpha = if (isDark) 0.42f else 0.50f)),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                // Pen tool
                val penActive = activeTool == SketchTool.PEN
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(if (penActive) colorScheme.primary.copy(alpha = 0.18f) else Color.Transparent)
                        .clickable(onClick = onSelectPen)
                        .semantics { contentDescription = "Pen tool" },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = null,
                        tint = if (penActive) colorScheme.primary else colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp),
                    )
                }

                // Eraser tool
                val eraserActive = activeTool == SketchTool.ERASER
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(if (eraserActive) colorScheme.primary.copy(alpha = 0.18f) else Color.Transparent)
                        .clickable(onClick = onSelectEraser)
                        .semantics { contentDescription = "Eraser tool" },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoFixNormal,
                        contentDescription = null,
                        tint = if (eraserActive) colorScheme.primary else colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp),
                    )
                }

                // Rainbow color picker button (matches pastel luminous Samsung-style wheel)
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    RainbowColorWheelSwatch(
                        size = 26.dp,
                        onClick = onToggleColorPicker,
                        contentDescription = "Pick brush color",
                    )
                }

                // Smooth stroke-width slider
                Slider(
                    value = strokeSizePx,
                    onValueChange = onStrokeSizeChange,
                    onValueChangeFinished = onStrokeSizeChangeFinished,
                    valueRange = 2f..48f,
                    colors = SliderDefaults.colors(
                        thumbColor = colorScheme.primary,
                        activeTrackColor = colorScheme.primary,
                        inactiveTrackColor = colorScheme.outlineVariant.copy(alpha = 0.45f),
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .semantics { contentDescription = "Stroke width slider" },
                )

                // Active color dot
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(activeColor)
                        .border(1.dp, colorScheme.outlineVariant.copy(alpha = 0.7f), CircleShape),
                )

                Spacer(modifier = Modifier.width(2.dp))

                // Numeric stroke size label
                Text(
                    text = "$sizeInt",
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = 6.dp),
                )
            }
        }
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
            .size(40.dp)
            .semantics { this.contentDescription = contentDescription },
        shape = CircleShape,
        color = colorScheme.surfaceContainer,
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}

private fun DrawScope.drawSmoothStroke(stroke: SketchStroke) {
    val pts = stroke.points
    if (pts.isEmpty()) return
    val blendMode = if (stroke.isEraser) BlendMode.Clear else BlendMode.SrcOver
    val drawColor = if (stroke.isEraser) Color.Black else stroke.color

    if (pts.size == 1) {
        drawCircle(
            color = drawColor,
            radius = (stroke.strokeWidthPx / 2f).coerceAtLeast(1.5f),
            center = pts.first(),
            blendMode = blendMode,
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
        color = drawColor,
        style = Stroke(
            width = stroke.strokeWidthPx,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        ),
        blendMode = blendMode,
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

    // Draw all strokes & erasers on an isolated transparent layer, then composite over background
    val strokeLayer = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
    val layerCanvas = AndroidCanvas(strokeLayer)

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
    val clearXfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)

    for (stroke in strokes) {
        val pts = stroke.points
        if (pts.isEmpty()) continue
        val scaledWidth = (stroke.strokeWidthPx * scale).coerceAtLeast(2f * densityScale * 0.4f)
        if (pts.size == 1) {
            dotPaint.xfermode = if (stroke.isEraser) clearXfermode else null
            dotPaint.color = if (stroke.isEraser) android.graphics.Color.TRANSPARENT else stroke.color.toArgb()
            layerCanvas.drawCircle(pts[0].x * scale, pts[0].y * scale, scaledWidth / 2f, dotPaint)
            continue
        }

        paint.strokeWidth = scaledWidth
        paint.xfermode = if (stroke.isEraser) clearXfermode else null
        paint.color = if (stroke.isEraser) android.graphics.Color.TRANSPARENT else stroke.color.toArgb()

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
        layerCanvas.drawPath(path, paint)
    }

    outCanvas.drawBitmap(strokeLayer, 0f, 0f, null)
    strokeLayer.recycle()
    return result
}
