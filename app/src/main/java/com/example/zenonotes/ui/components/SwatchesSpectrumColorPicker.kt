package com.example.zenonotes.ui.components

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.util.Locale

private enum class ColorPickerTab(val label: String) {
    SWATCHES("Swatches"),
    SPECTRUM("Spectrum"),
}

val CuratedPickerSwatches: List<Color> = listOf(
    Color(0xFFEFECE6), // Warm Paper White
    Color(0xFF23201D), // Printer Ink
    Color(0xFFA28670), // Warm Taupe
    Color(0xFFE06C68), // Coral Red
    Color(0xFFE59B56), // Warm Amber
    Color(0xFFE6C85C), // Soft Ochre
    Color(0xFF7CB682), // Sage Green
    Color(0xFF4CA69E), // Sea Teal
    Color(0xFF5D9CE6), // Sky Cobalt
    Color(0xFF7E78E0), // Soft Indigo
    Color(0xFFB77FD8), // Dusk Lavender
    Color(0xFFD9729E), // Rose Berry
    Color(0xFF8C7A6B), // Espresso Stone
    Color(0xFF5A5550), // Graphite
    Color(0xFFA64B42), // Terracotta
    Color(0xFF3E7A5B), // Forest Moss
    Color(0xFF355C8C), // Deep Navy
    Color(0xFF6B4E71), // Mulberry
)

/**
 * Reusable Swatches / Spectrum color picker popover shared by both the Editor
 * formatting toolbar (text/highlight color) and the full-screen Sketch Pad.
 */
@Composable
fun SwatchesSpectrumColorPicker(
    selectedColor: Color,
    isDark: Boolean,
    title: String = "Color",
    showResetOption: Boolean = false,
    onColorSelected: (Color) -> Unit,
    onResetColor: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val surfaceBg = if (isDark) colorScheme.surfaceContainerHigh else colorScheme.surfaceContainerLowest
    val shadowColor = if (isDark) Color.Black.copy(alpha = 0.54f) else Color(0xFF23201D).copy(alpha = 0.18f)
    val cardShape = RoundedCornerShape(20.dp)

    var activeTab by remember { mutableStateOf(ColorPickerTab.SWATCHES) }

    val initialHsv = remember(selectedColor) {
        FloatArray(3).also { AndroidColor.colorToHSV(selectedColor.toArgb(), it) }
    }
    var hue by remember { mutableFloatStateOf(initialHsv[0]) }
    var sat by remember { mutableFloatStateOf(initialHsv[1]) }
    var value by remember { mutableFloatStateOf(initialHsv[2]) }

    LaunchedEffect(selectedColor) {
        val hsv = FloatArray(3)
        AndroidColor.colorToHSV(selectedColor.toArgb(), hsv)
        hue = hsv[0]
        sat = hsv[1]
        value = hsv[2]
    }

    fun emitHsv(nextHue: Float, nextSat: Float, nextVal: Float) {
        hue = nextHue.coerceIn(0f, 360f)
        sat = nextSat.coerceIn(0f, 1f)
        value = nextVal.coerceIn(0f, 1f)
        val argb = AndroidColor.HSVToColor(floatArrayOf(hue, sat, value))
        onColorSelected(Color(argb))
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 14.dp,
                shape = cardShape,
                ambientColor = shadowColor,
                spotColor = shadowColor,
            ),
        shape = cardShape,
        color = surfaceBg,
        border = BorderStroke(0.75.dp, colorScheme.outlineVariant.copy(alpha = if (isDark) 0.45f else 0.55f)),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header row: title + segmented Swatches / Spectrum toggle + close
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = colorScheme.onSurface,
                )

                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colorScheme.surfaceContainer)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    ColorPickerTab.entries.forEach { tab ->
                        val active = tab == activeTab
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (active) colorScheme.primary else Color.Transparent)
                                .clickable { activeTab = tab }
                                .padding(horizontal = 12.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDismiss)
                        .semantics { contentDescription = "Close color picker" },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            when (activeTab) {
                ColorPickerTab.SWATCHES -> {
                    val rows = CuratedPickerSwatches.chunked(6)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        rows.forEach { rowColors ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                rowColors.forEach { swatch ->
                                    val isChosen = swatch.toArgb() == selectedColor.toArgb()
                                    val checkTint = if (swatch.luminance() > 0.45f) Color(0xFF1C1B19) else Color(0xFFFAF9F4)
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(swatch)
                                            .border(
                                                width = if (isChosen) 2.5.dp else 1.dp,
                                                color = if (isChosen) colorScheme.primary else colorScheme.outlineVariant.copy(alpha = 0.55f),
                                                shape = CircleShape,
                                            )
                                            .clickable { onColorSelected(swatch) },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (isChosen) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = "Selected color",
                                                tint = checkTint,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                ColorPickerTab.SPECTRUM -> {
                    val pureHueColor = Color(AndroidColor.HSVToColor(floatArrayOf(hue, 1f, 1f)))

                    // 2D Saturation x Value spectrum panel
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(148.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(0.75.dp, colorScheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                            .pointerInput(Unit) {
                                detectTapGestures { pos ->
                                    val nextSat = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    val nextVal = (1f - pos.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    emitHsv(hue, nextSat, nextVal)
                                }
                            }
                            .pointerInput(Unit) {
                                detectDragGestures { change, _ ->
                                    change.consume()
                                    val pos = change.position
                                    val nextSat = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    val nextVal = (1f - pos.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    emitHsv(hue, nextSat, nextVal)
                                }
                            },
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(Color.White, pureHueColor),
                                ),
                            )
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, Color.Black),
                                ),
                            )
                            val cx = sat * size.width
                            val cy = (1f - value) * size.height
                            drawCircle(
                                color = Color.White,
                                radius = 10.dp.toPx(),
                                center = Offset(cx, cy),
                                style = Stroke(width = 2.5.dp.toPx()),
                            )
                            drawCircle(
                                color = Color.Black.copy(alpha = 0.45f),
                                radius = 11.5.dp.toPx(),
                                center = Offset(cx, cy),
                                style = Stroke(width = 1.dp.toPx()),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Full-spectrum Hue slider bar
                    val rainbowColors = remember {
                        listOf(
                            Color(0xFFFF3B30),
                            Color(0xFFFFCC00),
                            Color(0xFF34C759),
                            Color(0xFF00C7BE),
                            Color(0xFF007AFF),
                            Color(0xFFAF52DE),
                            Color(0xFFFF2D55),
                            Color(0xFFFF3B30),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(26.dp)
                            .clip(CircleShape)
                            .border(0.75.dp, colorScheme.outlineVariant.copy(alpha = 0.5f), CircleShape)
                            .pointerInput(Unit) {
                                detectTapGestures { pos ->
                                    val nextHue = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f) * 360f
                                    emitHsv(nextHue, sat, value)
                                }
                            }
                            .pointerInput(Unit) {
                                detectDragGestures { change, _ ->
                                    change.consume()
                                    val nextHue = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f) * 360f
                                    emitHsv(nextHue, sat, value)
                                }
                            },
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawRect(brush = Brush.horizontalGradient(colors = rainbowColors))
                            val thumbX = ((hue / 360f).coerceIn(0f, 1f) * size.width)
                                .coerceIn(10.dp.toPx(), (size.width - 10.dp.toPx()).coerceAtLeast(10.dp.toPx()))
                            drawCircle(
                                color = pureHueColor,
                                radius = 9.dp.toPx(),
                                center = Offset(thumbX, size.height / 2f),
                            )
                            drawCircle(
                                color = Color.White,
                                radius = 9.5.dp.toPx(),
                                center = Offset(thumbX, size.height / 2f),
                                style = Stroke(width = 2.5.dp.toPx()),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Selected color preview & hex readout
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(selectedColor)
                                    .border(1.dp, colorScheme.outlineVariant, CircleShape),
                            )
                            val hex = String.format(Locale.US, "#%06X", 0xFFFFFF and selectedColor.toArgb())
                            Text(
                                text = hex,
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurfaceVariant,
                            )
                        }
                        if (showResetOption && onResetColor != null) {
                            Text(
                                text = "Reset",
                                style = MaterialTheme.typography.labelMedium,
                                color = colorScheme.primary,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable(onClick = onResetColor)
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }

            if (activeTab == ColorPickerTab.SWATCHES && showResetOption && onResetColor != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    Text(
                        text = "Reset to default",
                        style = MaterialTheme.typography.labelMedium,
                        color = colorScheme.primary,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onResetColor)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

/**
 * Circular rainbow wheel icon button used to launch the Swatches / Spectrum picker.
 */
@Composable
fun RainbowColorWheelIcon(
    activeColor: Color,
    modifier: Modifier = Modifier,
) {
    val sweepColors = remember {
        listOf(
            Color(0xFFFF3B30),
            Color(0xFFFF9500),
            Color(0xFFFFCC00),
            Color(0xFF34C759),
            Color(0xFF00C7BE),
            Color(0xFF007AFF),
            Color(0xFFAF52DE),
            Color(0xFFFF2D55),
            Color(0xFFFF3B30),
        )
    }
    Canvas(modifier = modifier.size(24.dp)) {
        val strokeWidth = 3.5.dp.toPx()
        val ringRadius = (size.minDimension - strokeWidth) / 2f
        drawCircle(
            brush = Brush.sweepGradient(colors = sweepColors),
            radius = ringRadius,
            style = Stroke(width = strokeWidth),
        )
        drawCircle(
            color = activeColor,
            radius = (ringRadius - strokeWidth * 0.85f).coerceAtLeast(3.dp.toPx()),
        )
    }
}
