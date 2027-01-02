package com.example.zenonotes.ui.editor

import android.media.MediaPlayer
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.automirrored.rounded.FormatAlignRight
import androidx.compose.material.icons.automirrored.rounded.FormatIndentDecrease
import androidx.compose.material.icons.automirrored.rounded.FormatIndentIncrease
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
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
import com.example.zenonotes.ui.components.AnimatedIconSwap
import com.example.zenonotes.ui.components.RainbowColorWheelSwatch
import com.example.zenonotes.ui.theme.ZenoMotion
import com.example.zenonotes.ui.util.AttachmentMenuAction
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
            ToolbarInsertAndHistoryGroup(
                isInsertMenuOpen = isInsertMenuOpen,
                canUndo = canUndo,
                canRedo = canRedo,
                isChecklistActive = isChecklistActive,
                dividerColor = dividerColor,
                onToggleInsertMenu = onToggleInsertMenu,
                onUndo = onUndo,
                onRedo = onRedo,
                onInsertChecklist = onInsertChecklist,
            )
            ToolbarColorControlsGroup(
                isDark = isDark,
                pillBg = pillBg,
                activeTextColor = formatState.textColor,
                isTextColorMenuOpen = isTextColorMenuOpen,
                activeHighlight = formatState.highlightColor,
                isHighlightColorMenuOpen = isHighlightColorMenuOpen,
                onOpenTextColorPicker = onOpenTextColorPicker,
                onOpenHighlightColorPicker = onOpenHighlightColorPicker,
            )
            ToolbarFontAndStyleGroup(
                fontSizeSp = formatState.fontSizeSp,
                isFontSizeMenuOpen = isFontSizeMenuOpen,
                isBold = formatState.isBold,
                isItalic = formatState.isItalic,
                isUnderline = formatState.isUnderline,
                dividerColor = dividerColor,
                onToggleFontSizeMenu = onToggleFontSizeMenu,
                onFontSizeAnchorCenterX = onFontSizeAnchorCenterX,
                onToggleBold = onToggleBold,
                onToggleItalic = onToggleItalic,
                onToggleUnderline = onToggleUnderline,
            )
            ToolbarListAndAlignmentGroup(
                isNumberedListActive = formatState.isNumberedListActive,
                isBulletListActive = formatState.isBulletListActive,
                textAlign = formatState.textAlign,
                isAlignmentMenuOpen = isAlignmentMenuOpen,
                dividerColor = dividerColor,
                onInsertNumberedList = onInsertNumberedList,
                onInsertBulletList = onInsertBulletList,
                onToggleAlignmentMenu = onToggleAlignmentMenu,
                onAlignmentAnchorCenterX = onAlignmentAnchorCenterX,
                onIndent = onIndent,
                onOutdent = onOutdent,
            )
        }
    }
}

@Composable
private fun ToolbarInsertAndHistoryGroup(
    isInsertMenuOpen: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    isChecklistActive: Boolean,
    dividerColor: Color,
    onToggleInsertMenu: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onInsertChecklist: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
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

    ToolbarIconButton(
        icon = RoundedChecklistIcon,
        contentDescription = "Checklist",
        active = isChecklistActive,
        onClick = onInsertChecklist,
    )
}

@Composable
private fun ToolbarColorControlsGroup(
    isDark: Boolean,
    pillBg: Color,
    activeTextColor: Color?,
    isTextColorMenuOpen: Boolean,
    activeHighlight: Color?,
    isHighlightColorMenuOpen: Boolean,
    onOpenTextColorPicker: () -> Unit,
    onOpenHighlightColorPicker: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme

    // Text color (`T` + underline bar dynamically synced to active text color)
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
}

@Composable
private fun ToolbarFontAndStyleGroup(
    fontSizeSp: Int,
    isFontSizeMenuOpen: Boolean,
    isBold: Boolean,
    isItalic: Boolean,
    isUnderline: Boolean,
    dividerColor: Color,
    onToggleFontSizeMenu: () -> Unit,
    onFontSizeAnchorCenterX: (Float) -> Unit,
    onToggleBold: () -> Unit,
    onToggleItalic: () -> Unit,
    onToggleUnderline: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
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
            .semantics { contentDescription = "Font size $fontSizeSp" },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "$fontSizeSp",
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

    ToolbarIconButton(
        icon = SerifBoldIcon,
        contentDescription = "Bold",
        active = isBold,
        iconSize = 20.dp,
        onClick = onToggleBold,
    )
    ToolbarIconButton(
        icon = SerifItalicIcon,
        contentDescription = "Italic",
        active = isItalic,
        iconSize = 20.dp,
        onClick = onToggleItalic,
    )
    ToolbarIconButton(
        icon = SerifUnderlineIcon,
        contentDescription = "Underline",
        active = isUnderline,
        iconSize = 20.dp,
        onClick = onToggleUnderline,
    )
}

@Composable
private fun ToolbarListAndAlignmentGroup(
    isNumberedListActive: Boolean,
    isBulletListActive: Boolean,
    textAlign: TextAlign,
    isAlignmentMenuOpen: Boolean,
    dividerColor: Color,
    onInsertNumberedList: () -> Unit,
    onInsertBulletList: () -> Unit,
    onToggleAlignmentMenu: () -> Unit,
    onAlignmentAnchorCenterX: (Float) -> Unit,
    onIndent: () -> Unit,
    onOutdent: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    ToolbarVerticalDivider(dividerColor)

    ToolbarIconButton(
        icon = Icons.Rounded.FormatListNumbered,
        contentDescription = "Numbered list",
        active = isNumberedListActive,
        onClick = onInsertNumberedList,
    )
    ToolbarIconButton(
        icon = Icons.AutoMirrored.Rounded.FormatListBulleted,
        contentDescription = "Bullet list",
        active = isBulletListActive,
        onClick = onInsertBulletList,
    )

    ToolbarVerticalDivider(dividerColor)

    val alignIcon = when (textAlign) {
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
        AnimatedIconSwap(
            targetState = alignIcon,
            label = "toolbarAlignIcon",
        ) { icon ->
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isAlignmentMenuOpen) colorScheme.primary else colorScheme.onSurface,
                modifier = Modifier.size(19.dp),
            )
        }
        Icon(
            imageVector = Icons.Rounded.ArrowDropDown,
            contentDescription = null,
            tint = if (isAlignmentMenuOpen) colorScheme.primary else colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
        )
    }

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

/**
 * Custom U-turn Undo arrow icon (solid left arrowhead + smooth semicircular return stroke).
 */
internal val UndoArrowIcon: ImageVector by lazy {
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
internal val RedoArrowIcon: ImageVector by lazy {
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
internal val RoundedChecklistIcon: ImageVector by lazy {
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
internal val SerifBoldIcon: ImageVector by lazy {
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
internal val SerifItalicIcon: ImageVector by lazy {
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
internal val SerifUnderlineIcon: ImageVector by lazy {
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
    visibleState: MutableTransitionState<Boolean>? = null,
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

        val enterAnim = fadeIn(ZenoMotion.glideTween(280)) +
            scaleIn(
                animationSpec = ZenoMotion.glideTween(ZenoMotion.DURATION_ENTER),
                initialScale = 0.88f,
                transformOrigin = TransformOrigin(0.08f, 1f),
            ) +
            slideInVertically(
                animationSpec = ZenoMotion.glideTween(ZenoMotion.DURATION_ENTER),
                initialOffsetY = { it / 6 },
            )
        val exitAnim = fadeOut(ZenoMotion.glideExitTween(210)) +
            scaleOut(
                animationSpec = ZenoMotion.glideExitTween(ZenoMotion.DURATION_EXIT),
                targetScale = 0.92f,
                transformOrigin = TransformOrigin(0.08f, 1f),
            ) +
            slideOutVertically(
                animationSpec = ZenoMotion.glideExitTween(ZenoMotion.DURATION_EXIT),
                targetOffsetY = { it / 6 },
            )
        val menuMod = Modifier
            .align(Alignment.BottomStart)
            .padding(start = 14.dp, bottom = 74.dp)
        val menuBody: @Composable AnimatedVisibilityScope.() -> Unit = {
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
        if (visibleState != null) {
            AnimatedVisibility(visibleState = visibleState, enter = enterAnim, exit = exitAnim, modifier = menuMod, content = menuBody)
        } else {
            AnimatedVisibility(visible = expanded, enter = enterAnim, exit = exitAnim, modifier = menuMod, content = menuBody)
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
    visibleState: MutableTransitionState<Boolean>? = null,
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

        val enterAnim = fadeIn(ZenoMotion.glideTween(280)) +
            scaleIn(
                animationSpec = ZenoMotion.glideTween(ZenoMotion.DURATION_ENTER),
                initialScale = 0.88f,
                transformOrigin = TransformOrigin(originX, 1f),
            ) +
            slideInVertically(
                animationSpec = ZenoMotion.glideTween(ZenoMotion.DURATION_ENTER),
                initialOffsetY = { it / 7 },
            )
        val exitAnim = fadeOut(ZenoMotion.glideExitTween(210)) +
            scaleOut(
                animationSpec = ZenoMotion.glideExitTween(ZenoMotion.DURATION_EXIT),
                targetScale = 0.92f,
                transformOrigin = TransformOrigin(originX, 1f),
            ) +
            slideOutVertically(
                animationSpec = ZenoMotion.glideExitTween(ZenoMotion.DURATION_EXIT),
                targetOffsetY = { it / 7 },
            )
        val popupMod = Modifier
            .align(Alignment.BottomStart)
            .offset { IntOffset(clampedLeftPx.roundToInt(), 0) }
            .padding(bottom = 74.dp)
        val popupBody: @Composable AnimatedVisibilityScope.() -> Unit = {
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
        if (visibleState != null) {
            AnimatedVisibility(visibleState = visibleState, enter = enterAnim, exit = exitAnim, modifier = popupMod, content = popupBody)
        } else {
            AnimatedVisibility(visible = expanded, enter = enterAnim, exit = exitAnim, modifier = popupMod, content = popupBody)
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
    visibleState: MutableTransitionState<Boolean>? = null,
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

        val enterAnim = fadeIn(ZenoMotion.glideTween(280)) +
            scaleIn(
                animationSpec = ZenoMotion.glideTween(ZenoMotion.DURATION_ENTER),
                initialScale = 0.88f,
                transformOrigin = TransformOrigin(originX, 1f),
            ) +
            slideInVertically(
                animationSpec = ZenoMotion.glideTween(ZenoMotion.DURATION_ENTER),
                initialOffsetY = { it / 4 },
            )
        val exitAnim = fadeOut(ZenoMotion.glideExitTween(210)) +
            scaleOut(
                animationSpec = ZenoMotion.glideExitTween(ZenoMotion.DURATION_EXIT),
                targetScale = 0.92f,
                transformOrigin = TransformOrigin(originX, 1f),
            ) +
            slideOutVertically(
                animationSpec = ZenoMotion.glideExitTween(ZenoMotion.DURATION_EXIT),
                targetOffsetY = { it / 4 },
            )
        val popupMod = Modifier
            .align(Alignment.BottomStart)
            .offset { IntOffset(clampedLeftPx.roundToInt(), 0) }
            .padding(bottom = 74.dp)
        val popupBody: @Composable AnimatedVisibilityScope.() -> Unit = {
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
        if (visibleState != null) {
            AnimatedVisibility(visibleState = visibleState, enter = enterAnim, exit = exitAnim, modifier = popupMod, content = popupBody)
        } else {
            AnimatedVisibility(visible = expanded, enter = enterAnim, exit = exitAnim, modifier = popupMod, content = popupBody)
        }
    }
}

/**
 * Curated 4-page font color swatch palette for the compact Samsung Notes–style
 * `Font color` popover:
 * - Page 1: Default/auto theme swatch (`null`) + vivid core colors
 * - Page 2: Warm & earth tones
 * - Page 3: Soft pastels
 * - Page 4: Deep & muted editorial shades
 */
private val FontColorPopoverPages: List<List<Color?>> = listOf(
    listOf(
        null, // Default / auto theme text color
        Color(0xFFE53935), // Vivid Red
        Color(0xFFFB8C00), // Amber / Orange
        Color(0xFFFDD835), // Yellow
        Color(0xFF26D0A0), // Mint / Teal
        Color(0xFF42A5F5), // Sky Blue
        Color(0xFF2962FF), // Royal Blue
        Color(0xFFAB47BC), // Purple
    ),
    listOf(
        Color(0xFFC65D47), // Terracotta
        Color(0xFFB84A27), // Rust
        Color(0xFFD48A3B), // Warm Amber
        Color(0xFFC9A23F), // Ochre
        Color(0xFF7A8B3C), // Olive
        Color(0xFF6E9E76), // Sage
        Color(0xFF6D4C41), // Espresso
        Color(0xFF9E8270), // Warm Taupe
    ),
    listOf(
        Color(0xFFF4A7B9), // Blush Pink
        Color(0xFFF7B98A), // Peach
        Color(0xFFF5E28C), // Butter Yellow
        Color(0xFF9BE2C6), // Mint Pastel
        Color(0xFF9ACDF7), // Baby Blue
        Color(0xFFA7B4F5), // Periwinkle
        Color(0xFFCCA8F0), // Lavender
        Color(0xFFE5A9C8), // Rose Mauve
    ),
    listOf(
        Color(0xFF8E2438), // Burgundy
        Color(0xFF8D3B24), // Burnt Sienna
        Color(0xFF8C6D1F), // Deep Ochre
        Color(0xFF2E6B47), // Forest Green
        Color(0xFF1E6B73), // Deep Teal
        Color(0xFF23477A), // Deep Navy
        Color(0xFF3F3D8F), // Indigo
        Color(0xFF6A3273), // Plum
    ),
)

private val HighlightPresetColors: List<Color> = listOf(
    Color(0xFFF44336), // Red
    Color(0xFFFFA726), // Orange
    Color(0xFFFFEE32), // Yellow
    Color(0xFF2EE09B), // Mint / Green
    Color(0xFF2962FF), // Blue
    Color(0xFFA84DFF), // Purple
    Color(0xFFECEAE4), // White / Neutral
)

/**
 * Compact Samsung Notes–style `Font color` quick popover anchored above the bottom toolbar.
 * Features a clean header (`Font color` + circular `×` close button only), a single 4-page
 * swipeable row of circular swatches with a pinned rainbow color wheel on the far right,
 * and 4 subtle pagination dots centered underneath.
 */
@Composable
fun CompactFontColorPopover(
    selectedColor: Color?,
    isDark: Boolean,
    onSelectColor: (Color) -> Unit,
    onResetColor: () -> Unit,
    onOpenCustomPicker: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val cardBg = if (isDark) Color(0xFF282726) else colorScheme.surfaceContainerLowest
    val closeBg = if (isDark) Color(0xFF3A3937) else colorScheme.surfaceContainerHigh
    val shadowColor = if (isDark) Color.Black.copy(alpha = 0.56f) else Color(0xFF23201D).copy(alpha = 0.18f)
    val cardShape = RoundedCornerShape(24.dp)
    val defaultThemeSwatch = if (isDark) Color(0xFFFAF9F4) else Color(0xFF1C1B19)

    val initialPage = remember(selectedColor) {
        if (selectedColor == null) {
            0
        } else {
            val targetRgb = selectedColor.toArgb() and 0xFFFFFF
            FontColorPopoverPages.indexOfFirst { page ->
                page.any { swatch -> swatch != null && (swatch.toArgb() and 0xFFFFFF) == targetRgb }
            }.takeIf { it >= 0 } ?: 0
        }
    }
    val pagerState = rememberPagerState(
        initialPage = initialPage,
        pageCount = { FontColorPopoverPages.size },
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 16.dp,
                shape = cardShape,
                ambientColor = shadowColor,
                spotColor = shadowColor,
            ),
        shape = cardShape,
        color = cardBg,
        border = BorderStroke(0.75.dp, colorScheme.outlineVariant.copy(alpha = if (isDark) 0.36f else 0.52f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
        ) {
            // Header row: "Font color" on the left, ONLY circular `×` close button on the right
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Font color",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colorScheme.onSurface,
                )

                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(closeBg)
                        .clickable(onClick = onDismiss)
                        .semantics { contentDescription = "Close font color" },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Single swipeable row of circular swatches + pinned rainbow wheel on far right
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.weight(1f),
                    pageSpacing = 12.dp,
                ) { pageIndex ->
                    val pageSwatches = FontColorPopoverPages[pageIndex]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        pageSwatches.forEach { swatchColor ->
                            val isDefaultSwatch = swatchColor == null
                            val displayColor = swatchColor ?: defaultThemeSwatch
                            val isSelected = if (isDefaultSwatch) {
                                selectedColor == null
                            } else {
                                selectedColor != null &&
                                    (selectedColor.toArgb() and 0xFFFFFF) == (swatchColor.toArgb() and 0xFFFFFF)
                            }
                            val checkTint = if (displayColor.luminance() > 0.5f) {
                                Color(0xFF1C1B19)
                            } else {
                                Color(0xFFFAF9F4)
                            }

                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(displayColor)
                                    .border(
                                        width = if (isDefaultSwatch || displayColor.luminance() > 0.85f || displayColor.luminance() < 0.08f) {
                                            1.dp
                                        } else {
                                            0.5.dp
                                        },
                                        color = colorScheme.outlineVariant.copy(alpha = if (isDark) 0.5f else 0.55f),
                                        shape = CircleShape,
                                    )
                                    .clickable {
                                        if (isDefaultSwatch) {
                                            onResetColor()
                                        } else {
                                            onSelectColor(swatchColor)
                                        }
                                    }
                                    .semantics {
                                        contentDescription = if (isDefaultSwatch) {
                                            "Default font color"
                                        } else {
                                            "Font color swatch"
                                        }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Selected font color",
                                        tint = checkTint,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                RainbowColorWheelSwatch(
                    size = 30.dp,
                    onClick = onOpenCustomPicker,
                    contentDescription = "Custom font color picker",
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 4 subtle pagination dots centered underneath
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(FontColorPopoverPages.size) { dotIndex ->
                    val active = pagerState.currentPage == dotIndex
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(
                                if (active) {
                                    colorScheme.onSurface.copy(alpha = 0.85f)
                                } else {
                                    colorScheme.onSurfaceVariant.copy(alpha = 0.30f)
                                },
                            ),
                    )
                }
            }
        }
    }
}

/**
 * Compact Samsung Notes–style `Font background` (Highlight) quick popover anchored above
 * the bottom toolbar. Features `Font background` + circular `×` close button, followed by
 * a single clean row: clear/no-highlight swatch, 7 highlight presets, and the rainbow wheel.
 */
@Composable
fun CompactFontBackgroundPopover(
    selectedColor: Color?,
    isDark: Boolean,
    onSelectColor: (Color) -> Unit,
    onResetColor: () -> Unit,
    onOpenCustomPicker: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val cardBg = if (isDark) Color(0xFF282726) else colorScheme.surfaceContainerLowest
    val closeBg = if (isDark) Color(0xFF3A3937) else colorScheme.surfaceContainerHigh
    val noneBg = if (isDark) Color(0xFF171615) else Color(0xFFF3F1EB)
    val shadowColor = if (isDark) Color.Black.copy(alpha = 0.56f) else Color(0xFF23201D).copy(alpha = 0.18f)
    val cardShape = RoundedCornerShape(24.dp)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 16.dp,
                shape = cardShape,
                ambientColor = shadowColor,
                spotColor = shadowColor,
            ),
        shape = cardShape,
        color = cardBg,
        border = BorderStroke(0.75.dp, colorScheme.outlineVariant.copy(alpha = if (isDark) 0.36f else 0.52f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
        ) {
            // Header row: "Font background" on left, ONLY circular `×` close button on right
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Font background",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colorScheme.onSurface,
                )

                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(closeBg)
                        .clickable(onClick = onDismiss)
                        .semantics { contentDescription = "Close font background" },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Single clean row: No highlight + 7 presets + Rainbow wheel
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // 1st circle: No highlight / clear background
                val isNoneActive = selectedColor == null
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(noneBg)
                        .border(
                            width = 1.dp,
                            color = colorScheme.outlineVariant.copy(alpha = if (isDark) 0.52f else 0.65f),
                            shape = CircleShape,
                        )
                        .clickable(onClick = onResetColor)
                        .semantics { contentDescription = "No highlight" },
                    contentAlignment = Alignment.Center,
                ) {
                    AnimatedIconSwap(
                        targetState = isNoneActive,
                        label = "noHighlightSwatchIcon",
                    ) { noneActive ->
                        if (noneActive) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "No highlight selected",
                                tint = colorScheme.onSurface,
                                modifier = Modifier.size(16.dp),
                            )
                        } else {
                            val slashColor = colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                            Canvas(modifier = Modifier.size(16.dp)) {
                                drawLine(
                                    color = slashColor,
                                    start = Offset(0f, size.height),
                                    end = Offset(size.width, 0f),
                                    strokeWidth = 1.6.dp.toPx(),
                                    cap = StrokeCap.Round,
                                )
                            }
                        }
                    }
                }

                // 7 clean highlight presets
                HighlightPresetColors.forEachIndexed { idx, rawColor ->
                    val swatchColor = if (idx == HighlightPresetColors.lastIndex) {
                        if (isDark) Color(0xFFFAF9F4) else Color(0xFFD6D2C8)
                    } else {
                        rawColor
                    }
                    val isSelected = selectedColor != null &&
                        (selectedColor.toArgb() and 0xFFFFFF) == (swatchColor.toArgb() and 0xFFFFFF)
                    val checkTint = if (swatchColor.luminance() > 0.5f) {
                        Color(0xFF1C1B19)
                    } else {
                        Color(0xFFFAF9F4)
                    }

                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(swatchColor)
                            .border(
                                width = if (swatchColor.luminance() > 0.8f) 1.dp else 0.5.dp,
                                color = colorScheme.outlineVariant.copy(alpha = if (isDark) 0.45f else 0.55f),
                                shape = CircleShape,
                            )
                            .clickable { onSelectColor(swatchColor) }
                            .semantics { contentDescription = "Highlight color preset" },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected highlight color",
                                tint = checkTint,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }

                // Far right: Rainbow color-wheel circle
                RainbowColorWheelSwatch(
                    size = 30.dp,
                    onClick = onOpenCustomPicker,
                    contentDescription = "Custom highlight color picker",
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

/**
 * Computes clamped `(leftPx, topPx)` and normalized `TransformOrigin` for a floating context popup
 * anchored near [anchorX], [anchorY] so it sits comfortably near the attachment without ever
 * clipping behind system bars or screen edges.
 */
internal data class AnchoredPopupPlacement(
    val leftPx: Int,
    val topPx: Int,
    val originX: Float,
    val originY: Float,
)

internal fun computeAnchoredPopupPlacement(
    anchorX: Float,
    anchorY: Float,
    containerWidthPx: Float,
    containerHeightPx: Float,
    popupWidthPx: Float,
    popupHeightPx: Float,
    horizontalMarginPx: Float,
    topSafePx: Float,
    bottomSafePx: Float,
    verticalGapPx: Float,
): AnchoredPopupPlacement {
    val maxLeft = (containerWidthPx - popupWidthPx - horizontalMarginPx).coerceAtLeast(horizontalMarginPx)
    val clampedLeft = (anchorX - popupWidthPx / 2f).coerceIn(horizontalMarginPx, maxLeft)

    val maxTop = (containerHeightPx - bottomSafePx - popupHeightPx).coerceAtLeast(topSafePx)
    val preferredAboveTop = anchorY - popupHeightPx - verticalGapPx
    val preferredBelowTop = anchorY + verticalGapPx
    val rawTop = when {
        preferredAboveTop >= topSafePx -> preferredAboveTop
        preferredBelowTop <= maxTop -> preferredBelowTop
        else -> preferredAboveTop
    }
    val clampedTop = rawTop.coerceIn(topSafePx, maxTop)

    val originX = if (popupWidthPx > 0f) {
        ((anchorX - clampedLeft) / popupWidthPx).coerceIn(0.15f, 0.85f)
    } else {
        0.5f
    }
    val originY = if (clampedTop + popupHeightPx <= anchorY) 1f else 0f
    return AnchoredPopupPlacement(
        leftPx = clampedLeft.roundToInt(),
        topPx = clampedTop.roundToInt(),
        originX = originX,
        originY = originY,
    )
}

/**
 * Press-and-hold popup menu anchored near an inline image, sketch, or audio attachment.
 * - Images & sketches: Copy, Send, Delete
 * - Audio: Send, Delete (no Copy)
 */
@Composable
internal fun AttachmentContextMenuOverlay(
    expanded: Boolean,
    attachment: NoteAttachment?,
    anchorInRoot: Offset,
    rootLeftPx: Float,
    rootTopPx: Float,
    isDark: Boolean,
    onDismiss: () -> Unit,
    onCopy: () -> Unit,
    onSend: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    visibleState: MutableTransitionState<Boolean>? = null,
) {
    val targetAttachment = attachment ?: return
    val colorScheme = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val menuBg = if (isDark) colorScheme.surfaceContainerHigh else colorScheme.surfaceContainerLowest
    val menuShadow = if (isDark) Color.Black.copy(alpha = 0.60f) else Color(0xFF23201D).copy(alpha = 0.18f)
    val dangerRed = if (isDark) Color(0xFFE06C68) else colorScheme.error
    val dividerColor = colorScheme.outlineVariant.copy(alpha = 0.35f)
    val menuShape = RoundedCornerShape(18.dp)
    val popupWidth = 196.dp
    val actions = remember(targetAttachment.type) {
        NoteAttachmentManager.menuActionsFor(targetAttachment.type)
    }
    val estimatedHeightDp = remember(actions.size) {
        if (actions.size >= 3) 160.dp else 112.dp
    }
    var measuredHeightPx by remember(targetAttachment.id, actions.size) { mutableIntStateOf(0) }

    val statusTopPx = WindowInsets.statusBars.getTop(density).toFloat()
    val bottomInsetPx = WindowInsets.navigationBars.union(WindowInsets.ime).getBottom(density).toFloat()

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val scrimEnter = fadeIn(ZenoMotion.glideTween(220))
        val scrimExit = fadeOut(ZenoMotion.glideExitTween(180))
        val scrimContent: @Composable AnimatedVisibilityScope.() -> Unit = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = if (isDark) 0.18f else 0.06f))
                    .clickable(
                        enabled = expanded,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    ),
            )
        }
        if (visibleState != null) {
            AnimatedVisibility(visibleState = visibleState, enter = scrimEnter, exit = scrimExit, content = scrimContent)
        } else {
            AnimatedVisibility(visible = expanded, enter = scrimEnter, exit = scrimExit, content = scrimContent)
        }

        val containerWidthPx = with(density) { maxWidth.toPx() }
        val containerHeightPx = with(density) { maxHeight.toPx() }
        val popupWidthPx = with(density) { popupWidth.toPx() }
        val popupHeightPx = if (measuredHeightPx > 0) {
            measuredHeightPx.toFloat()
        } else {
            with(density) { estimatedHeightDp.toPx() }
        }
        val horizontalMarginPx = with(density) { 16.dp.toPx() }
        val topSafePx = statusTopPx + with(density) { 14.dp.toPx() }
        val bottomSafePx = bottomInsetPx + with(density) { 78.dp.toPx() }
        val verticalGapPx = with(density) { 12.dp.toPx() }
        val localAnchorX = if (anchorInRoot != Offset.Zero) {
            anchorInRoot.x - rootLeftPx
        } else {
            containerWidthPx * 0.5f
        }
        val localAnchorY = if (anchorInRoot != Offset.Zero) {
            anchorInRoot.y - rootTopPx
        } else {
            containerHeightPx * 0.45f
        }
        val placement = computeAnchoredPopupPlacement(
            anchorX = localAnchorX,
            anchorY = localAnchorY,
            containerWidthPx = containerWidthPx,
            containerHeightPx = containerHeightPx,
            popupWidthPx = popupWidthPx,
            popupHeightPx = popupHeightPx,
            horizontalMarginPx = horizontalMarginPx,
            topSafePx = topSafePx,
            bottomSafePx = bottomSafePx,
            verticalGapPx = verticalGapPx,
        )

        val enterAnim = fadeIn(ZenoMotion.glideTween(240)) +
            scaleIn(
                animationSpec = ZenoMotion.glideTween(ZenoMotion.DURATION_ENTER),
                initialScale = 0.88f,
                transformOrigin = TransformOrigin(placement.originX, placement.originY),
            )
        val exitAnim = fadeOut(ZenoMotion.glideExitTween(180)) +
            scaleOut(
                animationSpec = ZenoMotion.glideExitTween(ZenoMotion.DURATION_EXIT),
                targetScale = 0.92f,
                transformOrigin = TransformOrigin(placement.originX, placement.originY),
            )
        val popupMod = Modifier
            .align(Alignment.TopStart)
            .offset { IntOffset(placement.leftPx, placement.topPx) }
        val popupBody: @Composable AnimatedVisibilityScope.() -> Unit = {
            Surface(
                modifier = Modifier
                    .width(popupWidth)
                    .onSizeChanged { measuredHeightPx = it.height }
                    .shadow(
                        elevation = 18.dp,
                        shape = menuShape,
                        ambientColor = menuShadow,
                        spotColor = menuShadow,
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .semantics { contentDescription = "Attachment actions menu" },
                shape = menuShape,
                color = menuBg,
                border = BorderStroke(0.75.dp, colorScheme.outlineVariant.copy(alpha = if (isDark) 0.42f else 0.50f)),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                ) {
                    if (AttachmentMenuAction.COPY in actions) {
                        AttachmentPopupMenuRow(
                            icon = Icons.Outlined.ContentCopy,
                            label = "Copy",
                            tint = colorScheme.onSurfaceVariant,
                            textColor = colorScheme.onSurface,
                            onClick = onCopy,
                        )
                    }
                    if (AttachmentMenuAction.SEND in actions) {
                        AttachmentPopupMenuRow(
                            icon = Icons.AutoMirrored.Outlined.Send,
                            label = "Send",
                            tint = colorScheme.onSurfaceVariant,
                            textColor = colorScheme.onSurface,
                            onClick = onSend,
                        )
                    }
                    if (AttachmentMenuAction.DELETE in actions) {
                        HorizontalDivider(
                            color = dividerColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                        AttachmentPopupMenuRow(
                            icon = Icons.Outlined.DeleteOutline,
                            label = "Delete",
                            tint = dangerRed,
                            textColor = dangerRed,
                            onClick = onDelete,
                        )
                    }
                }
            }
        }
        if (visibleState != null) {
            AnimatedVisibility(visibleState = visibleState, enter = enterAnim, exit = exitAnim, modifier = popupMod, content = popupBody)
        } else {
            AnimatedVisibility(visible = expanded, enter = enterAnim, exit = exitAnim, modifier = popupMod, content = popupBody)
        }
    }
}

@Composable
private fun AttachmentPopupMenuRow(
    icon: ImageVector,
    label: String,
    tint: Color,
    textColor: Color,
    onClick: () -> Unit,
) {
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
            tint = tint,
            modifier = Modifier.size(19.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = textColor,
        )
    }
}

/**
 * Observes a stationary long-press on an attachment card in [PointerEventPass.Initial] without
 * interfering with vertical note scrolling, horizontal paging, short taps, Play/Pause clicks,
 * or audio seekbar scrubbing. Once long-press fires, emits subtle haptic feedback and consumes
 * remaining events until pointer release so child clickables never trigger on finger lift.
 */
@Composable
private fun Modifier.attachmentLongPressDetector(
    key: Any,
    cardCoordsProvider: () -> LayoutCoordinates?,
    onLongPress: (anchorInRoot: Offset) -> Unit,
): Modifier {
    val haptic = LocalHapticFeedback.current
    val latestOnLongPress by rememberUpdatedState(onLongPress)
    val latestCoordsProvider by rememberUpdatedState(cardCoordsProvider)
    return this.pointerInput(key) {
        val longPressTimeoutMs = viewConfiguration.longPressTimeoutMillis
        val touchSlop = viewConfiguration.touchSlop
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val downPos = down.position
            val pointerId = down.id

            var movedOrCancelled = false
            var liftedEarly = false
            withTimeoutOrNull(longPressTimeoutMs) {
                while (true) {
                    val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                    if (event.changes.count { it.pressed } > 1) {
                        movedOrCancelled = true
                        break
                    }
                    val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                    if (change.changedToUpIgnoreConsumed()) {
                        liftedEarly = true
                        break
                    }
                    if ((change.position - downPos).getDistance() > touchSlop) {
                        movedOrCancelled = true
                        break
                    }
                }
            }

            if (movedOrCancelled || liftedEarly) return@awaitEachGesture

            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            val coords = latestCoordsProvider()?.takeIf { it.isAttached }
            val anchorInRoot = coords?.localToRoot(downPos) ?: Offset.Zero
            latestOnLongPress(anchorInRoot)

            // Consume pointer updates through release so child controls don't trigger on lift
            while (true) {
                val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                change.consume()
                if (change.changedToUpIgnoreConsumed()) break
            }
        }
    }
}

/**
 * Renders a single inline image, sketch, or audio attachment block inside the Note Editor.
 * Consumes taps on the card body itself so interacting with an image or audio card never
 * accidentally jumps focus away to the empty canvas handler, while tapping below the card
 * moves the cursor directly to the text block underneath. Press-and-hold opens the attachment
 * action popup menu (Copy/Send/Delete for images & sketches; Send/Delete for audio).
 */
@Composable
fun InlineAttachmentCard(
    attachment: NoteAttachment,
    isDark: Boolean,
    onOpenMenu: (attachment: NoteAttachment, anchorInRoot: Offset, onBeforeDelete: (() -> Unit)?) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (attachment.type) {
        AttachmentType.IMAGE, AttachmentType.SKETCH -> {
            InlineVisualAttachmentBlock(
                attachment = attachment,
                isDark = isDark,
                onLongPress = { anchorInRoot ->
                    onOpenMenu(attachment, anchorInRoot, null)
                },
                modifier = modifier,
            )
        }
        AttachmentType.AUDIO -> {
            InlineAudioAttachmentBlock(
                attachment = attachment,
                isDark = isDark,
                onLongPress = { anchorInRoot, stopPlayback ->
                    onOpenMenu(attachment, anchorInRoot, stopPlayback)
                },
                modifier = modifier,
            )
        }
    }
}

/**
 * Renders a stacked list of attachment blocks (used for checklist-only notes without body text).
 */
@Composable
fun NoteAttachmentsSection(
    attachments: List<NoteAttachment>,
    isDark: Boolean,
    onOpenAttachmentMenu: (attachment: NoteAttachment, anchorInRoot: Offset, onBeforeDelete: (() -> Unit)?) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (attachments.isEmpty()) return

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        attachments.forEach { attachment ->
            InlineAttachmentCard(
                attachment = attachment,
                isDark = isDark,
                onOpenMenu = onOpenAttachmentMenu,
            )
        }
    }
}

@Composable
private fun InlineVisualAttachmentBlock(
    attachment: NoteAttachment,
    isDark: Boolean,
    onLongPress: (anchorInRoot: Offset) -> Unit,
    modifier: Modifier = Modifier,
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

    var cardCoords by remember(attachment.id) { mutableStateOf<LayoutCoordinates?>(null) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .onGloballyPositioned { cardCoords = it }
            .clip(shape)
            .background(containerBg)
            .border(
                width = 0.75.dp,
                color = colorScheme.outlineVariant.copy(alpha = if (isDark) 0.42f else 0.55f),
                shape = shape,
            )
            .attachmentLongPressDetector(
                key = attachment.id,
                cardCoordsProvider = { cardCoords },
                onLongPress = onLongPress,
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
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
    }
}

@Composable
private fun InlineAudioAttachmentBlock(
    attachment: NoteAttachment,
    isDark: Boolean,
    onLongPress: (anchorInRoot: Offset, stopPlayback: () -> Unit) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val cardBg = if (isDark) colorScheme.surfaceContainerHigh else colorScheme.surfaceContainerLow
    val shape = RoundedCornerShape(16.dp)

    var isPlaying by remember(attachment.id) { mutableStateOf(false) }
    var positionMs by remember(attachment.id) { mutableLongStateOf(0L) }
    var totalDurationMs by remember(attachment.id) { mutableLongStateOf(attachment.durationMs.coerceAtLeast(0L)) }
    var player by remember(attachment.id) { mutableStateOf<MediaPlayer?>(null) }
    var cardCoords by remember(attachment.id) { mutableStateOf<LayoutCoordinates?>(null) }

    fun stopAndReleasePlayer() {
        runCatching {
            player?.stop()
            player?.release()
        }
        player = null
        isPlaying = false
    }

    DisposableEffect(attachment.id) {
        onDispose {
            stopAndReleasePlayer()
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
        modifier = modifier
            .fillMaxWidth()
            .onGloballyPositioned { cardCoords = it }
            .attachmentLongPressDetector(
                key = attachment.id,
                cardCoordsProvider = { cardCoords },
                onLongPress = { anchorInRoot ->
                    onLongPress(anchorInRoot, ::stopAndReleasePlayer)
                },
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            ),
        shape = shape,
        color = cardBg,
        border = BorderStroke(0.75.dp, colorScheme.outlineVariant.copy(alpha = if (isDark) 0.42f else 0.55f)),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 10.dp),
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
                        AnimatedIconSwap(
                            targetState = isPlaying,
                            label = "audioPlayPauseIcon",
                        ) { playing ->
                            Icon(
                                imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp),
                            )
                        }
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
        }
    }
}
