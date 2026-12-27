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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlin.math.roundToInt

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

/**
 * Full-disc luminous pastel rainbow color-wheel button matching Samsung Notes'
 * smooth airbrushed One UI color-wheel style (mint/cyan at right-bottom, violet/rose at left,
 * warm orange/yellow at top, with a broad silky white center bloom).
 */
@Composable
fun RainbowColorWheelSwatch(
    onClick: () -> Unit,
    size: Dp = 30.dp,
    contentDescription: String = "Custom color picker",
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    // Compose sweepGradient starts at 3 o'clock (0 deg) and sweeps clockwise
    val sweepColors = remember {
        listOf(
            Color(0xFF7CF29C), // 3:00 — soft mint green
            Color(0xFF6CD9FF), // 4:30 — soft sky cyan
            Color(0xFF6B7AFF), // 6:00 — luminous periwinkle blue
            Color(0xFFA84DFF), // 7:30 — vibrant violet
            Color(0xFFF04894), // 9:00 — magenta / rose pink
            Color(0xFFFF7256), // 10:30 — warm coral / orange-red
            Color(0xFFFFC854), // 12:00 — golden peach / warm yellow
            Color(0xFFD6F47A), // 1:30 — pastel yellow-green
            Color(0xFF7CF29C), // 3:00 — wrap cleanly back to soft mint green
        )
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .border(0.5.dp, colorScheme.outlineVariant.copy(alpha = 0.35f), CircleShape)
            .clickable(onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(brush = Brush.sweepGradient(colors = sweepColors))
            // Broad silky white center bloom matching the smooth airbrushed pastel wheel
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White,
                        0.26f to Color.White.copy(alpha = 0.86f),
                        0.56f to Color.White.copy(alpha = 0.38f),
                        0.84f to Color.White.copy(alpha = 0.08f),
                        1.0f to Color.Transparent,
                    ),
                ),
            )
        }
    }
}

/**
 * Samsung Notes–style 12-column × 10-row swatch matrix:
 * Column 0 = 10-step grayscale ramp (pure white -> pure black).
 * Columns 1..11 = 11 hue columns stepping from lightest pastel (row 0) to darkest shade (row 9).
 */
private object SamsungSwatchMatrix {
    const val COLUMNS = 12
    const val ROWS = 10

    private val columnHues = floatArrayOf(
        0f,   // Red
        28f,  // Orange
        56f,  // Yellow
        92f,  // Lime / Yellow-Green
        135f, // Green
        182f, // Cyan / Aqua
        208f, // Sky Blue
        236f, // Royal Blue
        272f, // Purple
        304f, // Magenta
        338f, // Rose / Crimson
    )

    private val rowSaturations = floatArrayOf(
        0.10f, 0.25f, 0.45f, 0.68f, 0.88f, 1.00f, 1.00f, 1.00f, 1.00f, 1.00f,
    )
    private val rowValues = floatArrayOf(
        1.00f, 1.00f, 1.00f, 1.00f, 1.00f, 0.96f, 0.80f, 0.62f, 0.44f, 0.26f,
    )

    val grid: List<List<Color>> by lazy {
        List(ROWS) { row ->
            List(COLUMNS) { col ->
                if (col == 0) {
                    val v = ((ROWS - 1 - row).toFloat() / (ROWS - 1).toFloat() * 255f).roundToInt()
                    Color(red = v, green = v, blue = v)
                } else {
                    val hue = columnHues[col - 1]
                    val sat = rowSaturations[row]
                    val value = rowValues[row]
                    Color(AndroidColor.HSVToColor(floatArrayOf(hue, sat, value)))
                }
            }
        }
    }

    fun findExactPosition(color: Color): Pair<Int, Int>? {
        val target = color.toArgb() and 0xFFFFFF
        for (r in 0 until ROWS) {
            for (c in 0 until COLUMNS) {
                if ((grid[r][c].toArgb() and 0xFFFFFF) == target) {
                    return r to c
                }
            }
        }
        return null
    }
}

/**
 * Full Samsung Notes–style Swatches / Spectrum custom color picker modal:
 * - Segmented Swatches / Spectrum top pill bar
 * - Seamless 12×10 color matrix (Swatches tab)
 * - 2D rainbow hue×saturation box + 0–100% brightness slider (Spectrum tab)
 * - Split Before / After color preview pill + live editable Hex / Red / Green / Blue fields
 * - Recently used colors (6 circular slots persisted via UserPreferencesRepository)
 * - Full-width Cancel | Done footer
 */
@Composable
fun SamsungStyleColorPickerModal(
    initialColor: Color,
    recentColors: List<Long>,
    isDark: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Color) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val cardBg = if (isDark) Color(0xFF282726) else colorScheme.surfaceContainerLowest
    val pillActiveBg = if (isDark) Color(0xFF474645) else colorScheme.surfaceContainerHighest
    val dividerColor = colorScheme.outlineVariant.copy(alpha = if (isDark) 0.55f else 0.72f)
    val shadowColor = if (isDark) Color.Black.copy(alpha = 0.62f) else Color(0xFF23201D).copy(alpha = 0.22f)
    val cardShape = RoundedCornerShape(28.dp)

    var activeTab by remember { mutableStateOf(ColorPickerTab.SWATCHES) }
    var draftColor by remember(initialColor) { mutableStateOf(initialColor) }

    val initialHsv = remember(initialColor) {
        FloatArray(3).also { AndroidColor.colorToHSV(initialColor.toArgb(), it) }
    }
    var hue by remember(initialColor) { mutableFloatStateOf(initialHsv[0]) }
    var sat by remember(initialColor) { mutableFloatStateOf(initialHsv[1]) }
    var value by remember(initialColor) { mutableFloatStateOf(initialHsv[2]) }

    var hexInput by remember(initialColor) {
        mutableStateOf(String.format(Locale.US, "#%06X", 0xFFFFFF and initialColor.toArgb()))
    }
    var redInput by remember(initialColor) {
        mutableStateOf(AndroidColor.red(initialColor.toArgb()).toString())
    }
    var greenInput by remember(initialColor) {
        mutableStateOf(AndroidColor.green(initialColor.toArgb()).toString())
    }
    var blueInput by remember(initialColor) {
        mutableStateOf(AndroidColor.blue(initialColor.toArgb()).toString())
    }

    var isHexFocused by remember { mutableStateOf(false) }
    var isRedFocused by remember { mutableStateOf(false) }
    var isGreenFocused by remember { mutableStateOf(false) }
    var isBlueFocused by remember { mutableStateOf(false) }

    fun syncFieldsFromColor(color: Color, updateFocused: Boolean = false) {
        val argb = color.toArgb()
        if (updateFocused || !isHexFocused) {
            hexInput = String.format(Locale.US, "#%06X", 0xFFFFFF and argb)
        }
        if (updateFocused || !isRedFocused) {
            redInput = AndroidColor.red(argb).toString()
        }
        if (updateFocused || !isGreenFocused) {
            greenInput = AndroidColor.green(argb).toString()
        }
        if (updateFocused || !isBlueFocused) {
            blueInput = AndroidColor.blue(argb).toString()
        }
    }

    fun updateFromHsv(nextHue: Float, nextSat: Float, nextVal: Float) {
        hue = nextHue.coerceIn(0f, 360f)
        sat = nextSat.coerceIn(0f, 1f)
        value = nextVal.coerceIn(0f, 1f)
        val c = Color(AndroidColor.HSVToColor(floatArrayOf(hue, sat, value)))
        draftColor = c
        syncFieldsFromColor(c, updateFocused = true)
    }

    fun updateFromColor(color: Color, syncAllFields: Boolean = true) {
        draftColor = color
        val hsv = FloatArray(3)
        AndroidColor.colorToHSV(color.toArgb(), hsv)
        if (hsv[1] > 0.001f && hsv[2] > 0.001f) {
            hue = hsv[0]
        }
        sat = hsv[1]
        value = hsv[2]
        syncFieldsFromColor(color, updateFocused = syncAllFields)
    }

    fun updateFromRgb(r: Int, g: Int, b: Int) {
        val c = Color(
            red = r.coerceIn(0, 255),
            green = g.coerceIn(0, 255),
            blue = b.coerceIn(0, 255),
        )
        draftColor = c
        val hsv = FloatArray(3)
        AndroidColor.colorToHSV(c.toArgb(), hsv)
        if (hsv[1] > 0.001f && hsv[2] > 0.001f) {
            hue = hsv[0]
        }
        sat = hsv[1]
        value = hsv[2]
        syncFieldsFromColor(c, updateFocused = false)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 400.dp)
            .shadow(
                elevation = 24.dp,
                shape = cardShape,
                ambientColor = shadowColor,
                spotColor = shadowColor,
            ),
        shape = cardShape,
        color = cardBg,
        border = BorderStroke(0.75.dp, colorScheme.outlineVariant.copy(alpha = if (isDark) 0.35f else 0.55f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
        ) {
            // 1. Top Segmented Pill Tab Bar: Swatches | Spectrum
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ColorPickerTab.entries.forEach { tab ->
                    val selected = tab == activeTab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(CircleShape)
                            .background(if (selected) pillActiveBg else Color.Transparent)
                            .clickable { activeTab = tab }
                            .semantics { contentDescription = "${tab.label} tab" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = if (selected) colorScheme.onSurface else colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 2. Main Picker Area: Swatches (12×10 matrix) or Spectrum (2D box + Brightness slider)
            when (activeTab) {
                ColorPickerTab.SWATCHES -> {
                    val selectedCell = remember(draftColor) {
                        SamsungSwatchMatrix.findExactPosition(draftColor)
                    }
                    val matrixShape = RoundedCornerShape(10.dp)

                    fun pickMatrixCell(x: Float, y: Float, width: Float, height: Float) {
                        if (width <= 0f || height <= 0f) return
                        val col = ((x / width) * SamsungSwatchMatrix.COLUMNS).toInt()
                            .coerceIn(0, SamsungSwatchMatrix.COLUMNS - 1)
                        val row = ((y / height) * SamsungSwatchMatrix.ROWS).toInt()
                            .coerceIn(0, SamsungSwatchMatrix.ROWS - 1)
                        updateFromColor(SamsungSwatchMatrix.grid[row][col], syncAllFields = true)
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(270.dp)
                            .clip(matrixShape)
                            .border(
                                width = 0.75.dp,
                                color = colorScheme.outlineVariant.copy(alpha = if (isDark) 0.25f else 0.45f),
                                shape = matrixShape,
                            )
                            .pointerInput(Unit) {
                                detectTapGestures { pos ->
                                    pickMatrixCell(pos.x, pos.y, size.width.toFloat(), size.height.toFloat())
                                }
                            }
                            .pointerInput(Unit) {
                                detectDragGestures { change, _ ->
                                    change.consume()
                                    pickMatrixCell(
                                        change.position.x,
                                        change.position.y,
                                        size.width.toFloat(),
                                        size.height.toFloat(),
                                    )
                                }
                            }
                            .semantics { contentDescription = "Color swatches grid" },
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val cellW = size.width / SamsungSwatchMatrix.COLUMNS
                            val cellH = size.height / SamsungSwatchMatrix.ROWS

                            for (r in 0 until SamsungSwatchMatrix.ROWS) {
                                for (c in 0 until SamsungSwatchMatrix.COLUMNS) {
                                    drawRect(
                                        color = SamsungSwatchMatrix.grid[r][c],
                                        topLeft = Offset(c * cellW, r * cellH),
                                        size = Size(cellW + 0.6f, cellH + 0.6f),
                                    )
                                }
                            }

                            if (selectedCell != null) {
                                val (sr, sc) = selectedCell
                                val tileColor = SamsungSwatchMatrix.grid[sr][sc]
                                val primaryOutline = if (tileColor.luminance() > 0.65f) Color(0xFF1A1918) else Color.White
                                val secondaryOutline = if (tileColor.luminance() > 0.65f) Color.White.copy(alpha = 0.85f) else Color.Black.copy(alpha = 0.5f)
                                val inset = 1.5.dp.toPx()
                                val left = sc * cellW + inset
                                val top = sr * cellH + inset
                                val w = (cellW - inset * 2f).coerceAtLeast(2f)
                                val h = (cellH - inset * 2f).coerceAtLeast(2f)
                                drawRoundRect(
                                    color = secondaryOutline,
                                    topLeft = Offset(left - 0.8.dp.toPx(), top - 0.8.dp.toPx()),
                                    size = Size(w + 1.6.dp.toPx(), h + 1.6.dp.toPx()),
                                    cornerRadius = CornerRadius(3.dp.toPx()),
                                    style = Stroke(width = 1.2.dp.toPx()),
                                )
                                drawRoundRect(
                                    color = primaryOutline,
                                    topLeft = Offset(left, top),
                                    size = Size(w, h),
                                    cornerRadius = CornerRadius(2.5.dp.toPx()),
                                    style = Stroke(width = 2.4.dp.toPx()),
                                )
                            }
                        }
                    }
                }

                ColorPickerTab.SPECTRUM -> {
                    val rainbowStops = remember {
                        listOf(
                            Color(0xFFFF0000),
                            Color(0xFFFFFF00),
                            Color(0xFF00FF00),
                            Color(0xFF00FFFF),
                            Color(0xFF0000FF),
                            Color(0xFFFF00FF),
                            Color(0xFFFF0000),
                        )
                    }
                    val fullBrightnessColor = remember(hue, sat) {
                        Color(AndroidColor.HSVToColor(floatArrayOf(hue, sat, 1f)))
                    }
                    val spectrumShape = RoundedCornerShape(10.dp)

                    // 2D Hue × Saturation Spectrum Box (white at top -> vivid rainbow at bottom)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(228.dp)
                            .pointerInput(Unit) {
                                detectTapGestures { pos ->
                                    val nextHue = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f) * 360f
                                    val nextSat = (pos.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    updateFromHsv(nextHue, nextSat, value)
                                }
                            }
                            .pointerInput(Unit) {
                                detectDragGestures { change, _ ->
                                    change.consume()
                                    val nextHue = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f) * 360f
                                    val nextSat = (change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    updateFromHsv(nextHue, nextSat, value)
                                }
                            }
                            .semantics { contentDescription = "Color spectrum area" },
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(spectrumShape)
                                .border(
                                    width = 0.75.dp,
                                    color = colorScheme.outlineVariant.copy(alpha = if (isDark) 0.28f else 0.45f),
                                    shape = spectrumShape,
                                ),
                        ) {
                            drawRect(brush = Brush.horizontalGradient(colors = rainbowStops))
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(Color.White, Color.Transparent),
                                ),
                            )
                        }

                        // Draggable pointer ring drawn over the box so edge positions remain crisp
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val cx = ((hue / 360f).coerceIn(0f, 1f)) * size.width
                            val cy = sat.coerceIn(0f, 1f) * size.height
                            val radius = 11.dp.toPx()
                            drawCircle(
                                color = Color.Black.copy(alpha = 0.28f),
                                radius = radius + 2.dp.toPx(),
                                center = Offset(cx, cy),
                            )
                            drawCircle(
                                color = fullBrightnessColor,
                                radius = radius,
                                center = Offset(cx, cy),
                            )
                            drawCircle(
                                color = Color.White,
                                radius = radius,
                                center = Offset(cx, cy),
                                style = Stroke(width = 2.6.dp.toPx()),
                            )
                            drawCircle(
                                color = Color.Black.copy(alpha = 0.22f),
                                radius = radius + 1.3.dp.toPx(),
                                center = Offset(cx, cy),
                                style = Stroke(width = 0.8.dp.toPx()),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Brightness Slider (black -> chosen hue at 100% brightness) + live % readout
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(24.dp)
                                .pointerInput(Unit) {
                                    detectTapGestures { pos ->
                                        val nextVal = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                        updateFromHsv(hue, sat, nextVal)
                                    }
                                }
                                .pointerInput(Unit) {
                                    detectDragGestures { change, _ ->
                                        change.consume()
                                        val nextVal = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                        updateFromHsv(hue, sat, nextVal)
                                    }
                                }
                                .semantics { contentDescription = "Brightness slider" },
                            contentAlignment = Alignment.Center,
                        ) {
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(18.dp)
                                    .clip(CircleShape)
                                    .border(
                                        width = 0.6.dp,
                                        color = colorScheme.outlineVariant.copy(alpha = 0.45f),
                                        shape = CircleShape,
                                    ),
                            ) {
                                drawRect(
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(Color.Black, fullBrightnessColor),
                                    ),
                                )
                            }
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val thumbR = 9.5.dp.toPx()
                                val thumbX = (value.coerceIn(0f, 1f) * size.width)
                                    .coerceIn(thumbR, (size.width - thumbR).coerceAtLeast(thumbR))
                                val center = Offset(thumbX, size.height / 2f)
                                drawCircle(
                                    color = Color.Black.copy(alpha = 0.28f),
                                    radius = thumbR + 1.2.dp.toPx(),
                                    center = center,
                                )
                                drawCircle(
                                    color = Color.White,
                                    radius = thumbR,
                                    center = center,
                                )
                                drawCircle(
                                    color = Color.Black.copy(alpha = 0.16f),
                                    radius = thumbR,
                                    center = center,
                                    style = Stroke(width = 0.8.dp.toPx()),
                                )
                            }
                        }

                        Text(
                            text = "${(value * 100f).roundToInt()}%",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Medium,
                            ),
                            color = colorScheme.onSurface,
                            textAlign = TextAlign.End,
                            modifier = Modifier.width(44.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 3. Live Color Comparison (Before / After split pill) + Editable Hex / Red / Green / Blue
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Split Before / After pill
                val pillShape = RoundedCornerShape(10.dp)
                Row(
                    modifier = Modifier
                        .width(72.dp)
                        .height(38.dp)
                        .clip(pillShape)
                        .border(
                            width = 0.9.dp,
                            color = colorScheme.outlineVariant.copy(alpha = if (isDark) 0.55f else 0.7f),
                            shape = pillShape,
                        ),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(initialColor)
                            .clickable { updateFromColor(initialColor, syncAllFields = true) }
                            .semantics { contentDescription = "Previous color" },
                    )
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(colorScheme.outlineVariant.copy(alpha = 0.8f)),
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(draftColor)
                            .semantics { contentDescription = "Selected color preview" },
                    )
                }

                // Hex column
                ColorValueColumn(
                    label = "Hex",
                    value = hexInput,
                    onValueChange = { raw ->
                        val cleaned = raw.uppercase(Locale.US).filter { it == '#' || it in '0'..'9' || it in 'A'..'F' }
                        val formatted = if (cleaned.startsWith("#")) {
                            cleaned.take(7)
                        } else {
                            "#${cleaned.take(6)}"
                        }
                        hexInput = formatted
                        val digits = formatted.removePrefix("#")
                        if (digits.length == 6) {
                            digits.toIntOrNull(16)?.let { rgbInt ->
                                val parsed = Color(0xFF000000.toInt() or rgbInt)
                                updateFromColor(parsed, syncAllFields = false)
                            }
                        }
                    },
                    onFocusChanged = { focused ->
                        isHexFocused = focused
                        if (!focused) syncFieldsFromColor(draftColor, updateFocused = true)
                    },
                    keyboardType = KeyboardType.Ascii,
                    modifier = Modifier.weight(1.45f),
                )

                // Red column
                ColorValueColumn(
                    label = "Red",
                    value = redInput,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(3)
                        redInput = digits
                        digits.toIntOrNull()?.let { r ->
                            val argb = draftColor.toArgb()
                            updateFromRgb(r.coerceIn(0, 255), AndroidColor.green(argb), AndroidColor.blue(argb))
                        }
                    },
                    onFocusChanged = { focused ->
                        isRedFocused = focused
                        if (!focused) syncFieldsFromColor(draftColor, updateFocused = true)
                    },
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(0.85f),
                )

                // Green column
                ColorValueColumn(
                    label = "Green",
                    value = greenInput,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(3)
                        greenInput = digits
                        digits.toIntOrNull()?.let { g ->
                            val argb = draftColor.toArgb()
                            updateFromRgb(AndroidColor.red(argb), g.coerceIn(0, 255), AndroidColor.blue(argb))
                        }
                    },
                    onFocusChanged = { focused ->
                        isGreenFocused = focused
                        if (!focused) syncFieldsFromColor(draftColor, updateFocused = true)
                    },
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(0.85f),
                )

                // Blue column
                ColorValueColumn(
                    label = "Blue",
                    value = blueInput,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(3)
                        blueInput = digits
                        digits.toIntOrNull()?.let { b ->
                            val argb = draftColor.toArgb()
                            updateFromRgb(AndroidColor.red(argb), AndroidColor.green(argb), b.coerceIn(0, 255))
                        }
                    },
                    onFocusChanged = { focused ->
                        isBlueFocused = focused
                        if (!focused) syncFieldsFromColor(draftColor, updateFocused = true)
                    },
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(0.85f),
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 4. Recently used colors header + dotted line
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Recently used colors",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                    color = colorScheme.onSurface,
                )
                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .height(1.dp),
                ) {
                    drawLine(
                        color = dividerColor,
                        start = Offset(0f, size.height / 2f),
                        end = Offset(size.width, size.height / 2f),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 4.dp.toPx()), 0f),
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 6 circular recent-color slots
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val emptyFill = if (isDark) Color(0xFF333230) else colorScheme.surfaceContainerLow
                val emptyBorder = if (isDark) Color(0xFF1B1A19) else colorScheme.outlineVariant.copy(alpha = 0.65f)

                for (slotIndex in 0 until 6) {
                    val slotArgb = recentColors.getOrNull(slotIndex)
                    if (slotArgb != null) {
                        val slotColor = Color(slotArgb.toInt())
                        val isMatch = (slotColor.toArgb() and 0xFFFFFF) == (draftColor.toArgb() and 0xFFFFFF)
                        val checkTint = if (slotColor.luminance() > 0.5f) Color(0xFF1C1B19) else Color(0xFFFAF9F4)
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(slotColor)
                                .border(
                                    width = if (isMatch) 2.dp else 1.dp,
                                    color = if (isMatch) colorScheme.primary else colorScheme.outlineVariant.copy(alpha = 0.55f),
                                    shape = CircleShape,
                                )
                                .clickable { updateFromColor(slotColor, syncAllFields = true) }
                                .semantics { contentDescription = "Recent color ${slotIndex + 1}" },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isMatch) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = checkTint,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(emptyFill)
                                .border(1.2.dp, emptyBorder, CircleShape),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 5. Bottom Action Row: Cancel | Done
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onDismiss)
                        .semantics { contentDescription = "Cancel color picker" },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Cancel",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colorScheme.onSurface,
                    )
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(18.dp)
                        .background(dividerColor),
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onConfirm(draftColor) }
                        .semantics { contentDescription = "Done color picker" },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Done",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun ColorValueColumn(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    onFocusChanged: (Boolean) -> Unit,
    keyboardType: KeyboardType,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(
                color = colorScheme.onSurface,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
            ),
            cursorBrush = SolidColor(colorScheme.primary),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { onFocusChanged(it.isFocused) }
                .semantics { contentDescription = "$label value" },
        )
    }
}
