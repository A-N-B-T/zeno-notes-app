package com.example.zenonotes.ui.editor

import android.media.MediaPlayer
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.automirrored.rounded.FormatAlignRight
import androidx.compose.material.icons.automirrored.rounded.FormatIndentDecrease
import androidx.compose.material.icons.automirrored.rounded.FormatIndentIncrease
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.example.zenonotes.data.local.AttachmentType
import com.example.zenonotes.data.local.NoteAttachment
import com.example.zenonotes.ui.theme.ZenoMotion
import com.example.zenonotes.ui.util.NoteAttachmentManager
import kotlinx.coroutines.delay
import java.io.File

val EditorFontSizeOptions: List<Int> =
    (6..24).toList() + listOf(26, 28, 30, 32, 36, 40, 48, 60, 72)

data class EditorFormatState(
    val isBold: Boolean = false,
    val isItalic: Boolean = false,
    val isUnderline: Boolean = false,
    val isBulletListActive: Boolean = false,
    val isNumberedListActive: Boolean = false,
    val fontSizeSp: Int = 16,
    val textColor: Color? = null,
    val highlightColor: Color? = null,
    val textAlign: TextAlign = TextAlign.Start,
)

/**
 * Floating pill-shaped Editor Bottom Toolbar with a circular `+` insert trigger on the left
 * and horizontally scrollable formatting controls matching the Zeno editorial spec.
 */
@Composable
fun EditorBottomToolbar(
    isDark: Boolean,
    isInsertMenuOpen: Boolean,
    isChecklistActive: Boolean,
    isTextColorMenuOpen: Boolean,
    isHighlightColorMenuOpen: Boolean,
    isFontSizeMenuOpen: Boolean,
    isAlignmentMenuOpen: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    formatState: EditorFormatState,
    onToggleInsertMenu: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onInsertChecklist: () -> Unit,
    onOpenTextColorPicker: () -> Unit,
    onOpenHighlightColorPicker: () -> Unit,
    onToggleFontSizeMenu: () -> Unit,
    onFontSizeAnchorCenterX: (Float) -> Unit,
    onToggleBold: () -> Unit,
    onToggleItalic: () -> Unit,
    onToggleUnderline: () -> Unit,
    onInsertNumberedList: () -> Unit,
    onInsertBulletList: () -> Unit,
    onToggleAlignmentMenu: () -> Unit,
    onAlignmentAnchorCenterX: (Float) -> Unit,
    onIndent: () -> Unit,
    onOutdent: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val pillBg = if (isDark) Color(0xFF1F1E1C) else colorScheme.surfaceContainerLowest
    val pillShadow = if (isDark) Color.Black.copy(alpha = 0.54f) else Color(0xFF23201D).copy(alpha = 0.14f)
    val dividerColor = colorScheme.outlineVariant.copy(alpha = if (isDark) 0.42f else 0.55f)
    val scrollState = rememberScrollState()

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .shadow(
                elevation = 14.dp,
                shape = CircleShape,
                ambientColor = pillShadow,
                spotColor = pillShadow,
            ),
        shape = CircleShape,
        color = pillBg,
        border = BorderStroke(0.75.dp, colorScheme.outlineVariant.copy(alpha = if (isDark) 0.36f else 0.48f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .horizontalScroll(scrollState)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            // Circular `+` insert button on far left
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(
                        if (isInsertMenuOpen) colorScheme.primary.copy(alpha = 0.18f) else Color.Transparent,
                    )
                    .border(
                        width = 1.dp,
                        color = if (isInsertMenuOpen) colorScheme.primary else colorScheme.outlineVariant.copy(alpha = 0.55f),
                        shape = CircleShape,
                    )
                    .clickable(onClick = onToggleInsertMenu)
                    .semantics { contentDescription = "Insert attachment" },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = if (isInsertMenuOpen) colorScheme.primary else colorScheme.onSurface,
                    modifier = Modifier.size(20.dp),
                )
            }

            ToolbarVerticalDivider(dividerColor)

            // Undo & Redo
            ToolbarIconButton(
                icon = UndoArrowIcon,
                contentDescription = "Undo",
                enabled = canUndo,
                onClick = onUndo,
            )
            ToolbarIconButton(
                icon = RedoArrowIcon,
                contentDescription = "Redo",
                enabled = canRedo,
                onClick = onRedo,
            )

            ToolbarVerticalDivider(dividerColor)

            // Checklist
            ToolbarIconButton(
                icon = RoundedChecklistIcon,
                contentDescription = "Checklist",
                active = isChecklistActive,
                onClick = onInsertChecklist,
            )

            // Text color (`T` + underline bar dynamically synced to active text color)
            val activeTextColor = formatState.textColor
            val targetTextTint = activeTextColor
                ?: if (isTextColorMenuOpen) colorScheme.primary else colorScheme.onSurface
            val animatedTextTint by animateColorAsState(
                targetValue = targetTextTint,
                animationSpec = tween(durationMillis = 150),
                label = "toolbarTextColorTint",
            )
            val needsContrastBackdrop = activeTextColor != null &&
                colorContrastRatio(activeTextColor, pillBg) < 2.2f
            val targetTextBtnBg = when {
                needsContrastBackdrop -> if (isDark) {
                    Color(0xFFEFECE6).copy(alpha = 0.78f)
                } else {
                    Color(0xFF23201D).copy(alpha = 0.76f)
                }
                isTextColorMenuOpen -> colorScheme.primary.copy(alpha = 0.22f)
                activeTextColor != null -> colorScheme.primary.copy(alpha = 0.14f)
                else -> Color.Transparent
            }
            val animatedTextBtnBg by animateColorAsState(
                targetValue = targetTextBtnBg,
                animationSpec = tween(durationMillis = 150),
                label = "toolbarTextColorBg",
            )
            val textBtnBorderColor = when {
                needsContrastBackdrop -> colorScheme.outlineVariant.copy(alpha = if (isDark) 0.55f else 0.45f)
                else -> Color.Transparent
            }

            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(animatedTextBtnBg)
                    .then(
                        if (needsContrastBackdrop) {
                            Modifier.border(width = 0.75.dp, color = textBtnBorderColor, shape = CircleShape)
                        } else {
                            Modifier
                        },
                    )
                    .clickable(onClick = onOpenTextColorPicker)
                    .semantics { contentDescription = "Text color" },
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        modifier = Modifier.height(14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "T",
                            style = TextStyle(
                                fontSize = 14.sp,
                                lineHeight = 14.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Serif,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                            color = animatedTextTint,
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Box(
                        modifier = Modifier
                            .width(15.dp)
                            .height(2.5.dp)
                            .clip(CircleShape)
                            .background(animatedTextTint),
                    )
                }
            }

            // Highlight color (Typographic 'A' inside rounded highlight pill + matching bottom bar)
            val activeHighlight = formatState.highlightColor
            val highlightPillBg = when {
                activeHighlight != null -> activeHighlight.copy(alpha = if (isDark) 0.34f else 0.32f)
                isHighlightColorMenuOpen -> colorScheme.primary.copy(alpha = if (isDark) 0.22f else 0.16f)
                else -> colorScheme.onSurface.copy(alpha = if (isDark) 0.16f else 0.12f)
            }
            val highlightGlyphColor = when {
                activeHighlight != null -> colorScheme.onSurface
                isHighlightColorMenuOpen -> colorScheme.primary
                else -> colorScheme.onSurface
            }
            val highlightBarColor = activeHighlight
                ?: if (isHighlightColorMenuOpen) colorScheme.primary else colorScheme.onSurface

            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            isHighlightColorMenuOpen -> colorScheme.primary.copy(alpha = 0.22f)
                            activeHighlight != null -> colorScheme.primary.copy(alpha = 0.14f)
                            else -> Color.Transparent
                        },
                    )
                    .clickable(onClick = onOpenHighlightColorPicker)
                    .semantics { contentDescription = "Highlight color" },
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 17.dp, height = 14.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(highlightPillBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "A",
                            style = TextStyle(
                                fontSize = 11.5.sp,
                                lineHeight = 12.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Serif,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                            color = highlightGlyphColor,
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Box(
                        modifier = Modifier
                            .width(15.dp)
                            .height(2.5.dp)
                            .clip(CircleShape)
                            .background(highlightBarColor),
                    )
                }
            }

            // Font size (`16 ▾`) — opens vertical scrollable size picker above button
            Row(
                modifier = Modifier
                    .height(36.dp)
                    .onGloballyPositioned { coords ->
                        onFontSizeAnchorCenterX(coords.positionInRoot().x + coords.size.width / 2f)
                    }
                    .clip(CircleShape)
                    .background(
                        if (isFontSizeMenuOpen) colorScheme.primary.copy(alpha = 0.16f) else Color.Transparent,
                    )
                    .clickable(onClick = onToggleFontSizeMenu)
                    .padding(start = 10.dp, end = 6.dp)
                    .semantics { contentDescription = "Font size ${formatState.fontSizeSp}" },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${formatState.fontSizeSp}",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isFontSizeMenuOpen) colorScheme.primary else colorScheme.onSurface,
                )
                Icon(
                    imageVector = Icons.Rounded.ArrowDropDown,
                    contentDescription = null,
                    tint = if (isFontSizeMenuOpen) colorScheme.primary else colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
            }

            ToolbarVerticalDivider(dividerColor)

            // Bold, Italic, Underline (Samsung Notes–style editorial serif icons)
            ToolbarIconButton(
                icon = SerifBoldIcon,
                contentDescription = "Bold",
                active = formatState.isBold,
                iconSize = 20.dp,
                onClick = onToggleBold,
            )
            ToolbarIconButton(
                icon = SerifItalicIcon,
                contentDescription = "Italic",
                active = formatState.isItalic,
                iconSize = 20.dp,
                onClick = onToggleItalic,
            )
            ToolbarIconButton(
                icon = SerifUnderlineIcon,
                contentDescription = "Underline",
                active = formatState.isUnderline,
                iconSize = 20.dp,
                onClick = onToggleUnderline,
            )

            ToolbarVerticalDivider(dividerColor)

            // Numbered list & Bullet list
            ToolbarIconButton(
                icon = Icons.Rounded.FormatListNumbered,
                contentDescription = "Numbered list",
                active = formatState.isNumberedListActive,
                onClick = onInsertNumberedList,
            )
            ToolbarIconButton(
                icon = Icons.AutoMirrored.Rounded.FormatListBulleted,
                contentDescription = "Bullet list",
                active = formatState.isBulletListActive,
                onClick = onInsertBulletList,
            )

            ToolbarVerticalDivider(dividerColor)

            // Alignment (`≡ ▾`) — opens horizontal alignment pill popup above button
            val alignIcon = when (formatState.textAlign) {
                TextAlign.Center -> Icons.Rounded.FormatAlignCenter
                TextAlign.End -> Icons.AutoMirrored.Rounded.FormatAlignRight
                else -> Icons.AutoMirrored.Rounded.FormatAlignLeft
            }
            Row(
                modifier = Modifier
                    .height(36.dp)
                    .onGloballyPositioned { coords ->
                        onAlignmentAnchorCenterX(coords.positionInRoot().x + coords.size.width / 2f)
                    }
                    .clip(CircleShape)
                    .background(
                        if (isAlignmentMenuOpen) colorScheme.primary.copy(alpha = 0.16f) else Color.Transparent,
                    )
                    .clickable(onClick = onToggleAlignmentMenu)
                    .padding(horizontal = 6.dp)
                    .semantics { contentDescription = "Text alignment" },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = alignIcon,
                    contentDescription = null,
                    tint = if (isAlignmentMenuOpen) colorScheme.primary else colorScheme.onSurface,
                    modifier = Modifier.size(19.dp),
                )
                Icon(
                    imageVector = Icons.Rounded.ArrowDropDown,
                    contentDescription = null,
                    tint = if (isAlignmentMenuOpen) colorScheme.primary else colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
            }

            // Indent & Outdent
            ToolbarIconButton(
                icon = Icons.AutoMirrored.Rounded.FormatIndentIncrease,
                contentDescription = "Indent",
                onClick = onIndent,
            )
            ToolbarIconButton(
                icon = Icons.AutoMirrored.Rounded.FormatIndentDecrease,
                contentDescription = "Outdent",
                onClick = onOutdent,
            )
        }
    }
}

/**
 * Custom U-turn Undo arrow icon (solid left arrowhead + smooth semicircular return stroke).
 */
private val UndoArrowIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "UndoArrow",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(3.8f, 9.3f)
            lineTo(9.5f, 4.9f)
            lineTo(9.5f, 13.7f)
            close()
        }
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2.05f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(9.0f, 9.3f)
            lineTo(14.6f, 9.3f)
            arcTo(
                horizontalEllipseRadius = 4.4f,
                verticalEllipseRadius = 4.4f,
                theta = 0f,
                isMoreThanHalf = false,
                isPositiveArc = true,
                x1 = 14.6f,
                y1 = 18.1f,
            )
            lineTo(9.8f, 18.1f)
        }
    }.build()
}

/**
 * Custom U-turn Redo arrow icon (exact mirror of [UndoArrowIcon]).
 */
private val RedoArrowIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "RedoArrow",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(20.2f, 9.3f)
            lineTo(14.5f, 4.9f)
            lineTo(14.5f, 13.7f)
            close()
        }
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2.05f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(15.0f, 9.3f)
            lineTo(9.4f, 9.3f)
            arcTo(
                horizontalEllipseRadius = 4.4f,
                verticalEllipseRadius = 4.4f,
                theta = 0f,
                isMoreThanHalf = false,
                isPositiveArc = false,
                x1 = 9.4f,
                y1 = 18.1f,
            )
            lineTo(14.2f, 18.1f)
        }
    }.build()
}

/**
 * Custom soft-cornered rounded square checklist icon with a centered rounded checkmark.
 */
private val RoundedChecklistIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "RoundedChecklist",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        // Generously rounded square frame
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2.0f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(7.85f, 3.25f)
            lineTo(16.15f, 3.25f)
            arcTo(4.6f, 4.6f, 0f, false, true, 20.75f, 7.85f)
            lineTo(20.75f, 16.15f)
            arcTo(4.6f, 4.6f, 0f, false, true, 16.15f, 20.75f)
            lineTo(7.85f, 20.75f)
            arcTo(4.6f, 4.6f, 0f, false, true, 3.25f, 16.15f)
            lineTo(3.25f, 7.85f)
            arcTo(4.6f, 4.6f, 0f, false, true, 7.85f, 3.25f)
            close()
        }
        // Smooth rounded checkmark centered inside
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2.05f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(7.9f, 12.2f)
            lineTo(10.75f, 15.05f)
            lineTo(16.3f, 9.25f)
        }
    }.build()
}

private fun colorContrastRatio(a: Color, b: Color): Float {
    val l1 = maxOf(a.luminance(), b.luminance())
    val l2 = minOf(a.luminance(), b.luminance())
    return (l1 + 0.05f) / (l2 + 0.05f)
}

/**
 * Refined editorial serif Bold 'B' icon inspired by Samsung Notes:
 * firm vertical stem, crisp top/bottom left serifs, refined bowl stroke contrast, and slim height.
 */
private val SerifBoldIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "SerifBold",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(
            fill = SolidColor(Color.Black),
            pathFillType = PathFillType.EvenOdd,
        ) {
            // Outer silhouette of bold serif 'B' (cap height 4.2..19.8)
            moveTo(6.3f, 4.2f)
            lineTo(13.3f, 4.2f)
            curveTo(15.95f, 4.2f, 17.45f, 5.45f, 17.45f, 7.6f)
            curveTo(17.45f, 9.35f, 16.4f, 10.65f, 14.55f, 11.2f)
            curveTo(16.95f, 11.7f, 18.25f, 13.2f, 18.25f, 15.35f)
            curveTo(18.25f, 18.1f, 16.35f, 19.8f, 13.45f, 19.8f)
            lineTo(6.3f, 19.8f)
            lineTo(6.3f, 18.75f)
            curveTo(7.45f, 18.65f, 7.95f, 18.3f, 7.95f, 17.2f)
            lineTo(7.95f, 6.8f)
            curveTo(7.95f, 5.7f, 7.45f, 5.35f, 6.3f, 5.25f)
            close()

            // Upper counter cutout (refined thin top & waist strokes, firm outer bowl swell)
            moveTo(10.55f, 5.45f)
            lineTo(10.55f, 10.95f)
            lineTo(12.65f, 10.95f)
            curveTo(14.1f, 10.95f, 14.8f, 9.85f, 14.8f, 8.15f)
            curveTo(14.8f, 6.4f, 13.95f, 5.45f, 12.45f, 5.45f)
            close()

            // Lower counter cutout (slightly fuller classic serif proportion)
            moveTo(10.55f, 12.1f)
            lineTo(10.55f, 18.5f)
            lineTo(12.95f, 18.5f)
            curveTo(14.6f, 18.5f, 15.45f, 17.3f, 15.45f, 15.3f)
            curveTo(15.45f, 13.25f, 14.45f, 12.1f, 12.7f, 12.1f)
            close()
        }
    }.build()
}

/**
 * Slender, graceful slanted editorial serif Italic 'I' with crisp top and bottom serifs.
 */
private val SerifItalicIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "SerifItalic",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        // Top horizontal serif
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.6f,
            strokeLineCap = StrokeCap.Round,
        ) {
            moveTo(10.35f, 4.4f)
            lineTo(17.15f, 4.4f)
        }
        // Slender slanted stem
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.85f,
            strokeLineCap = StrokeCap.Round,
        ) {
            moveTo(13.75f, 4.4f)
            lineTo(10.25f, 19.6f)
        }
        // Bottom horizontal serif
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.6f,
            strokeLineCap = StrokeCap.Round,
        ) {
            moveTo(6.85f, 19.6f)
            lineTo(13.65f, 19.6f)
        }
    }.build()
}

/**
 * Sleek editorial serif Underline 'U' with subtle top serifs, refined bottom curve,
 * and a thin, crisp rounded-cap horizontal underline bar centered cleanly beneath.
 */
private val SerifUnderlineIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "SerifUnderline",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        // Subtle left and right top serifs
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.5f,
            strokeLineCap = StrokeCap.Round,
        ) {
            moveTo(5.9f, 3.85f)
            lineTo(9.1f, 3.85f)
            moveTo(14.9f, 3.85f)
            lineTo(18.1f, 3.85f)
        }
        // Refined 'U' stems and smooth curved base
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.75f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(7.45f, 3.85f)
            lineTo(7.45f, 11.35f)
            arcTo(
                horizontalEllipseRadius = 4.55f,
                verticalEllipseRadius = 4.55f,
                theta = 0f,
                isMoreThanHalf = false,
                isPositiveArc = false,
                x1 = 16.55f,
                y1 = 11.35f,
            )
            lineTo(16.55f, 3.85f)
        }
        // Thin, crisp rounded-cap horizontal underline bar on the shared optical baseline
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.6f,
            strokeLineCap = StrokeCap.Round,
        ) {
            moveTo(5.7f, 19.6f)
            lineTo(18.3f, 19.6f)
        }
    }.build()
}

@Composable
private fun ToolbarVerticalDivider(color: Color) {
    Box(
        modifier = Modifier
            .padding(horizontal = 4.dp)
            .width(1.dp)
            .height(20.dp)
            .background(color),
    )
}

@Composable
private fun ToolbarIconButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean = true,
    active: Boolean = false,
    tintOverride: Color? = null,
    iconSize: Dp = 19.dp,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val tint = when {
        !enabled -> colorScheme.onSurfaceVariant.copy(alpha = 0.30f)
        tintOverride != null -> tintOverride
        active -> colorScheme.primary
        else -> colorScheme.onSurface
    }
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(if (active) colorScheme.primary.copy(alpha = 0.16f) else Color.Transparent)
            .clickable(enabled = enabled, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
    }
}

/**
 * Smooth animated `+` Insert Popover Menu anchored directly above the bottom toolbar's `+` button.
 * Provides 4 native attachment actions: Add image, Drawing, Audio file, and Camera.
 */
@Composable
fun InsertAttachmentPopoverOverlay(
    expanded: Boolean,
    isDark: Boolean,
    onDismiss: () -> Unit,
    onAddImage: () -> Unit,
    onOpenDrawing: () -> Unit,
    onAddAudioFile: () -> Unit,
    onOpenCamera: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val menuBg = if (isDark) colorScheme.surfaceContainerHigh else colorScheme.surfaceContainerLowest
    val menuShadow = if (isDark) Color.Black.copy(alpha = 0.56f) else Color(0xFF23201D).copy(alpha = 0.18f)
    val menuShape = RoundedCornerShape(18.dp)

    Box(modifier = modifier.fillMaxSize()) {
        if (expanded) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 68.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    ),
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(ZenoMotion.glideTween(280)) +
                scaleIn(
                    animationSpec = ZenoMotion.glideTween(ZenoMotion.DURATION_ENTER),
                    initialScale = 0.88f,
                    transformOrigin = TransformOrigin(0.08f, 1f),
                ) +
                slideInVertically(
                    animationSpec = ZenoMotion.glideTween(ZenoMotion.DURATION_ENTER),
                    initialOffsetY = { it / 6 },
                ),
            exit = fadeOut(ZenoMotion.glideExitTween(210)) +
                scaleOut(
                    animationSpec = ZenoMotion.glideExitTween(ZenoMotion.DURATION_EXIT),
                    targetScale = 0.92f,
                    transformOrigin = TransformOrigin(0.08f, 1f),
                ) +
                slideOutVertically(
                    animationSpec = ZenoMotion.glideExitTween(ZenoMotion.DURATION_EXIT),
                    targetOffsetY = { it / 6 },
                ),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 14.dp, bottom = 74.dp),
        ) {
            Surface(
                modifier = Modifier
                    .width(214.dp)
                    .shadow(
                        elevation = 18.dp,
                        shape = menuShape,
                        ambientColor = menuShadow,
                        spotColor = menuShadow,
                    ),
                shape = menuShape,
                color = menuBg,
                border = BorderStroke(0.75.dp, colorScheme.outlineVariant.copy(alpha = if (isDark) 0.45f else 0.55f)),
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 6.dp, horizontal = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    InsertMenuRow(
                        icon = Icons.Outlined.Image,
                        label = "Add image",
                        onClick = {
                            onDismiss()
                            onAddImage()
                        },
                    )
                    InsertMenuRow(
                        icon = Icons.Outlined.Draw,
                        label = "Drawing",
                        onClick = {
                            onDismiss()
                            onOpenDrawing()
                        },
                    )
                    InsertMenuRow(
                        icon = Icons.Outlined.AudioFile,
                        label = "Audio file",
                        onClick = {
                            onDismiss()
                            onAddAudioFile()
                        },
                    )
                    InsertMenuRow(
                        icon = Icons.Outlined.PhotoCamera,
                        label = "Camera",
                        onClick = {
                            onDismiss()
                            onOpenCamera()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun InsertMenuRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp)
            .semantics { contentDescription = label },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = colorScheme.onSurface,
        )
    }
}

/**
 * Floating vertically scrollable font-size picker anchored directly above the toolbar's font-size button.
 */
@Composable
fun FontSizePickerPopoverOverlay(
    expanded: Boolean,
    isDark: Boolean,
    selectedFontSizeSp: Int,
    anchorCenterXPx: Float,
    onSelectFontSize: (Int) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val menuBg = if (isDark) colorScheme.surfaceContainerHigh else colorScheme.surfaceContainerLowest
    val menuShadow = if (isDark) Color.Black.copy(alpha = 0.56f) else Color(0xFF23201D).copy(alpha = 0.18f)
    val menuShape = RoundedCornerShape(24.dp)
    val popupWidth = 84.dp
    val listState = rememberLazyListState()

    LaunchedEffect(expanded, selectedFontSizeSp) {
        if (expanded) {
            val idx = EditorFontSizeOptions.indexOf(selectedFontSizeSp)
            if (idx >= 0) {
                listState.scrollToItem((idx - 2).coerceAtLeast(0))
            }
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        if (expanded) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 68.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    ),
            )
        }

        val maxWidthPx = with(density) { maxWidth.toPx() }
        val popupWidthPx = with(density) { popupWidth.toPx() }
        val edgeMarginPx = with(density) { 12.dp.toPx() }
        val targetCenterPx = if (anchorCenterXPx > 0f) anchorCenterXPx else maxWidthPx * 0.5f
        val clampedLeftPx = (targetCenterPx - popupWidthPx / 2f).coerceIn(
            edgeMarginPx,
            (maxWidthPx - popupWidthPx - edgeMarginPx).coerceAtLeast(edgeMarginPx),
        )
        val originX = ((targetCenterPx - clampedLeftPx) / popupWidthPx).coerceIn(0.18f, 0.82f)

        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(ZenoMotion.glideTween(280)) +
                scaleIn(
                    animationSpec = ZenoMotion.glideTween(ZenoMotion.DURATION_ENTER),
                    initialScale = 0.88f,
                    transformOrigin = TransformOrigin(originX, 1f),
                ) +
                slideInVertically(
                    animationSpec = ZenoMotion.glideTween(ZenoMotion.DURATION_ENTER),
                    initialOffsetY = { it / 7 },
                ),
            exit = fadeOut(ZenoMotion.glideExitTween(210)) +
                scaleOut(
                    animationSpec = ZenoMotion.glideExitTween(ZenoMotion.DURATION_EXIT),
                    targetScale = 0.92f,
                    transformOrigin = TransformOrigin(originX, 1f),
                ) +
                slideOutVertically(
                    animationSpec = ZenoMotion.glideExitTween(ZenoMotion.DURATION_EXIT),
                    targetOffsetY = { it / 7 },
                ),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset { IntOffset(clampedLeftPx.roundToInt(), 0) }
                .padding(bottom = 74.dp),
        ) {
            Surface(
                modifier = Modifier
                    .width(popupWidth)
                    .height(216.dp)
                    .shadow(
                        elevation = 18.dp,
                        shape = menuShape,
                        ambientColor = menuShadow,
                        spotColor = menuShadow,
                    ),
                shape = menuShape,
                color = menuBg,
                border = BorderStroke(0.75.dp, colorScheme.outlineVariant.copy(alpha = if (isDark) 0.45f else 0.55f)),
            ) {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(vertical = 8.dp, horizontal = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .semantics { contentDescription = "Font size list" },
                ) {
                    items(EditorFontSizeOptions, key = { it }) { sizeSp ->
                        val isSelected = sizeSp == selectedFontSizeSp
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (isSelected) {
                                        colorScheme.primary.copy(alpha = if (isDark) 0.24f else 0.16f)
                                    } else {
                                        Color.Transparent
                                    },
                                )
                                .clickable {
                                    onSelectFontSize(sizeSp)
                                    onDismiss()
                                }
                                .semantics { contentDescription = "Font size $sizeSp" },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "$sizeSp",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                ),
                                color = if (isSelected) colorScheme.primary else colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Floating pill-shaped horizontal alignment picker (Left / Center / Right) anchored directly
 * above the toolbar's alignment button.
 */
@Composable
fun AlignmentPickerPopoverOverlay(
    expanded: Boolean,
    isDark: Boolean,
    selectedAlignment: TextAlign,
    anchorCenterXPx: Float,
    onSelectAlignment: (TextAlign) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val menuBg = if (isDark) colorScheme.surfaceContainerHigh else colorScheme.surfaceContainerLowest
    val menuShadow = if (isDark) Color.Black.copy(alpha = 0.56f) else Color(0xFF23201D).copy(alpha = 0.18f)
    val popupWidth = 152.dp

    val options = remember {
        listOf(
            Triple(TextAlign.Start, Icons.AutoMirrored.Rounded.FormatAlignLeft, "Align left"),
            Triple(TextAlign.Center, Icons.Rounded.FormatAlignCenter, "Align center"),
            Triple(TextAlign.End, Icons.AutoMirrored.Rounded.FormatAlignRight, "Align right"),
        )
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        if (expanded) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 68.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    ),
            )
        }

        val maxWidthPx = with(density) { maxWidth.toPx() }
        val popupWidthPx = with(density) { popupWidth.toPx() }
        val edgeMarginPx = with(density) { 12.dp.toPx() }
        val targetCenterPx = if (anchorCenterXPx > 0f) anchorCenterXPx else maxWidthPx * 0.5f
        val clampedLeftPx = (targetCenterPx - popupWidthPx / 2f).coerceIn(
            edgeMarginPx,
            (maxWidthPx - popupWidthPx - edgeMarginPx).coerceAtLeast(edgeMarginPx),
        )
        val originX = ((targetCenterPx - clampedLeftPx) / popupWidthPx).coerceIn(0.15f, 0.85f)

        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(ZenoMotion.glideTween(280)) +
                scaleIn(
                    animationSpec = ZenoMotion.glideTween(ZenoMotion.DURATION_ENTER),
                    initialScale = 0.88f,
                    transformOrigin = TransformOrigin(originX, 1f),
                ) +
                slideInVertically(
                    animationSpec = ZenoMotion.glideTween(ZenoMotion.DURATION_ENTER),
                    initialOffsetY = { it / 4 },
                ),
            exit = fadeOut(ZenoMotion.glideExitTween(210)) +
                scaleOut(
                    animationSpec = ZenoMotion.glideExitTween(ZenoMotion.DURATION_EXIT),
                    targetScale = 0.92f,
                    transformOrigin = TransformOrigin(originX, 1f),
                ) +
                slideOutVertically(
                    animationSpec = ZenoMotion.glideExitTween(ZenoMotion.DURATION_EXIT),
                    targetOffsetY = { it / 4 },
                ),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset { IntOffset(clampedLeftPx.roundToInt(), 0) }
                .padding(bottom = 74.dp),
        ) {
            Surface(
                modifier = Modifier
                    .width(popupWidth)
                    .shadow(
                        elevation = 18.dp,
                        shape = CircleShape,
                        ambientColor = menuShadow,
                        spotColor = menuShadow,
                    ),
                shape = CircleShape,
                color = menuBg,
                border = BorderStroke(0.75.dp, colorScheme.outlineVariant.copy(alpha = if (isDark) 0.45f else 0.55f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    options.forEach { (alignment, icon, label) ->
                        val isSelected = selectedAlignment == alignment ||
                            (alignment == TextAlign.Start && selectedAlignment != TextAlign.Center && selectedAlignment != TextAlign.End)
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) {
                                        colorScheme.primary.copy(alpha = if (isDark) 0.26f else 0.18f)
                                    } else {
                                        Color.Transparent
                                    },
                                )
                                .clickable {
                                    onSelectAlignment(alignment)
                                }
                                .semantics { contentDescription = label },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (isSelected) {
                                    if (isDark) colorScheme.onSurface else colorScheme.primary
                                } else {
                                    colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Renders inline image, sketch, and audio attachment blocks inside the Note Editor.
 */
@Composable
fun NoteAttachmentsSection(
    attachments: List<NoteAttachment>,
    isDark: Boolean,
    onRemoveAttachment: (NoteAttachment) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (attachments.isEmpty()) return

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        attachments.forEach { attachment ->
            when (attachment.type) {
                AttachmentType.IMAGE, AttachmentType.SKETCH -> {
                    InlineVisualAttachmentBlock(
                        attachment = attachment,
                        isDark = isDark,
                        onRemove = { onRemoveAttachment(attachment) },
                    )
                }
                AttachmentType.AUDIO -> {
                    InlineAudioAttachmentBlock(
                        attachment = attachment,
                        isDark = isDark,
                        onRemove = { onRemoveAttachment(attachment) },
                    )
                }
            }
        }
    }
}

@Composable
private fun InlineVisualAttachmentBlock(
    attachment: NoteAttachment,
    isDark: Boolean,
    onRemove: () -> Unit,
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(16.dp)
    val aspect = if (attachment.width > 0 && attachment.height > 0) {
        (attachment.width.toFloat() / attachment.height.toFloat()).coerceIn(0.68f, 1.95f)
    } else {
        1.35f
    }

    val imageRequest = remember(attachment.filePath) {
        ImageRequest.Builder(context)
            .data(File(attachment.filePath))
            .crossfade(true)
            .build()
    }

    val containerBg = if (attachment.type == AttachmentType.SKETCH) {
        if (isDark) Color(0xFF1D1C1A) else Color(0xFFFAF9F4)
    } else {
        colorScheme.surfaceContainerLow
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(containerBg)
            .border(
                width = 0.75.dp,
                color = colorScheme.outlineVariant.copy(alpha = if (isDark) 0.42f else 0.55f),
                shape = shape,
            ),
    ) {
        AsyncImage(
            model = imageRequest,
            contentDescription = if (attachment.type == AttachmentType.SKETCH) "Inline sketch" else "Inline image",
            contentScale = if (attachment.type == AttachmentType.SKETCH) ContentScale.Fit else ContentScale.Crop,
            modifier = if (attachment.type == AttachmentType.SKETCH) {
                Modifier
                    .fillMaxWidth()
                    .height(256.dp)
            } else {
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 160.dp, max = 280.dp)
                    .aspectRatio(aspect, matchHeightConstraintsFirst = true)
            },
        )

        if (attachment.type == AttachmentType.SKETCH) {
            Surface(
                shape = CircleShape,
                color = Color(0xAA161514),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp),
            ) {
                Text(
                    text = "Sketch",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFEFECE6),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }

        // Circular `×` remove button in the top-right corner
        Surface(
            onClick = onRemove,
            shape = CircleShape,
            color = Color(0xB8161514),
            contentColor = Color(0xFFFAF9F4),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
                .size(30.dp)
                .semantics { contentDescription = "Remove ${attachment.displayName.ifBlank { "attachment" }}" },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun InlineAudioAttachmentBlock(
    attachment: NoteAttachment,
    isDark: Boolean,
    onRemove: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val cardBg = if (isDark) colorScheme.surfaceContainerHigh else colorScheme.surfaceContainerLow
    val shape = RoundedCornerShape(16.dp)

    var isPlaying by remember(attachment.id) { mutableStateOf(false) }
    var positionMs by remember(attachment.id) { mutableLongStateOf(0L) }
    var totalDurationMs by remember(attachment.id) { mutableLongStateOf(attachment.durationMs.coerceAtLeast(0L)) }
    var player by remember(attachment.id) { mutableStateOf<MediaPlayer?>(null) }

    DisposableEffect(attachment.id) {
        onDispose {
            runCatching {
                player?.stop()
                player?.release()
            }
            player = null
            isPlaying = false
        }
    }

    LaunchedEffect(isPlaying, player) {
        while (isPlaying) {
            val mp = player
            if (mp != null) {
                runCatching {
                    positionMs = mp.currentPosition.toLong().coerceAtLeast(0L)
                    if (totalDurationMs <= 0L && mp.duration > 0) {
                        totalDurationMs = mp.duration.toLong()
                    }
                    if (!mp.isPlaying) {
                        isPlaying = false
                    }
                }
            }
            delay(120L)
        }
    }

    fun togglePlayback() {
        val currentPlayer = player
        if (currentPlayer != null) {
            if (currentPlayer.isPlaying) {
                currentPlayer.pause()
                isPlaying = false
            } else {
                currentPlayer.start()
                isPlaying = true
            }
            return
        }

        val file = File(attachment.filePath)
        if (!file.exists()) return
        runCatching {
            val mp = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                prepare()
                if (duration > 0) {
                    totalDurationMs = duration.toLong()
                }
                setOnCompletionListener {
                    isPlaying = false
                    positionMs = 0L
                    runCatching { seekTo(0) }
                }
                start()
            }
            player = mp
            isPlaying = true
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = cardBg,
        border = BorderStroke(0.75.dp, colorScheme.outlineVariant.copy(alpha = if (isDark) 0.42f else 0.55f)),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 40.dp, top = 12.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    onClick = ::togglePlayback,
                    shape = CircleShape,
                    color = colorScheme.primary,
                    contentColor = colorScheme.onPrimary,
                    modifier = Modifier
                        .size(40.dp)
                        .semantics { contentDescription = if (isPlaying) "Pause audio" else "Play audio" },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = colorScheme.primary,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = attachment.displayName.ifBlank { "Audio clip" },
                            style = MaterialTheme.typography.labelLarge,
                            color = colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    val maxMs = totalDurationMs.coerceAtLeast(1L)
                    val progress = (positionMs.toFloat() / maxMs.toFloat()).coerceIn(0f, 1f)

                    Slider(
                        value = progress,
                        onValueChange = { fraction ->
                            val seekTarget = (fraction * maxMs).toLong()
                            positionMs = seekTarget
                            runCatching { player?.seekTo(seekTarget.toInt()) }
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = colorScheme.primary,
                            activeTrackColor = colorScheme.primary,
                            inactiveTrackColor = colorScheme.outlineVariant.copy(alpha = 0.45f),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(26.dp),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = NoteAttachmentManager.formatDuration(positionMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.outline,
                        )
                        Text(
                            text = if (totalDurationMs > 0L) {
                                NoteAttachmentManager.formatDuration(totalDurationMs)
                            } else {
                                "0:00"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.outline,
                        )
                    }
                }
            }

            // Circular `×` remove button in top-right corner
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(colorScheme.surfaceContainer)
                    .clickable {
                        runCatching {
                            player?.stop()
                            player?.release()
                        }
                        player = null
                        isPlaying = false
                        onRemove()
                    }
                    .semantics { contentDescription = "Remove audio attachment" },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = null,
                    tint = colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp),
                )
            }
        }
    }
}
