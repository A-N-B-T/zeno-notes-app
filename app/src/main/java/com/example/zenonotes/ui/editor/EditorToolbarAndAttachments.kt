package com.example.zenonotes.ui.editor

import android.media.MediaPlayer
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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.automirrored.rounded.FormatAlignRight
import androidx.compose.material.icons.automirrored.rounded.FormatIndentDecrease
import androidx.compose.material.icons.automirrored.rounded.FormatIndentIncrease
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.BorderColor
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.FormatUnderlined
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
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.example.zenonotes.data.local.AttachmentType
import com.example.zenonotes.data.local.NoteAttachment
import com.example.zenonotes.ui.util.NoteAttachmentManager
import kotlinx.coroutines.delay
import java.io.File

data class EditorFormatState(
    val isBold: Boolean = false,
    val isItalic: Boolean = false,
    val isUnderline: Boolean = false,
    val fontSizeSp: Int = 16,
    val isSerifBody: Boolean = false,
    val textColor: Color? = null,
    val highlightColor: Color? = null,
    val textAlign: TextAlign = TextAlign.Start,
) {
    fun nextFontSize(): Int = when (fontSizeSp) {
        14 -> 16
        16 -> 18
        18 -> 20
        20 -> 24
        else -> 14
    }

    fun nextAlign(): TextAlign = when (textAlign) {
        TextAlign.Start -> TextAlign.Center
        TextAlign.Center -> TextAlign.End
        else -> TextAlign.Start
    }
}

/**
 * Floating pill-shaped Editor Bottom Toolbar with a circular `+` insert trigger on the left
 * and horizontally scrollable formatting controls matching the Zeno editorial spec.
 */
@Composable
fun EditorBottomToolbar(
    isDark: Boolean,
    isInsertMenuOpen: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    formatState: EditorFormatState,
    onToggleInsertMenu: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onInsertChecklist: () -> Unit,
    onOpenTextColorPicker: () -> Unit,
    onOpenHighlightColorPicker: () -> Unit,
    onToggleFontFamily: () -> Unit,
    onCycleFontSize: () -> Unit,
    onToggleBold: () -> Unit,
    onToggleItalic: () -> Unit,
    onToggleUnderline: () -> Unit,
    onInsertNumberedList: () -> Unit,
    onInsertBulletList: () -> Unit,
    onCycleAlignment: () -> Unit,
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
                elevation = 10.dp,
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
                icon = Icons.AutoMirrored.Rounded.Undo,
                contentDescription = "Undo",
                enabled = canUndo,
                onClick = onUndo,
            )
            ToolbarIconButton(
                icon = Icons.AutoMirrored.Rounded.Redo,
                contentDescription = "Redo",
                enabled = canRedo,
                onClick = onRedo,
            )

            ToolbarVerticalDivider(dividerColor)

            // Checklist
            ToolbarIconButton(
                icon = Icons.Outlined.CheckBox,
                contentDescription = "Insert checklist item",
                onClick = onInsertChecklist,
            )

            // Text color (`T` with underline indicator)
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(
                        if (formatState.textColor != null) colorScheme.primary.copy(alpha = 0.14f) else Color.Transparent,
                    )
                    .clickable(onClick = onOpenTextColorPicker)
                    .semantics { contentDescription = "Text color" },
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = "T",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = FontFamily.Serif,
                        color = colorScheme.onSurface,
                        lineHeight = 16.sp,
                    )
                    Spacer(modifier = Modifier.height(1.dp))
                    Box(
                        modifier = Modifier
                            .width(15.dp)
                            .height(2.5.dp)
                            .clip(CircleShape)
                            .background(formatState.textColor ?: colorScheme.onSurface),
                    )
                }
            }

            // Highlight
            ToolbarIconButton(
                icon = Icons.Rounded.BorderColor,
                contentDescription = "Highlight color",
                active = formatState.highlightColor != null,
                tintOverride = formatState.highlightColor,
                onClick = onOpenHighlightColorPicker,
            )

            // Font family (`Aa ▾`)
            Row(
                modifier = Modifier
                    .height(36.dp)
                    .clip(CircleShape)
                    .background(
                        if (formatState.isSerifBody) colorScheme.primary.copy(alpha = 0.14f) else Color.Transparent,
                    )
                    .clickable(onClick = onToggleFontFamily)
                    .padding(horizontal = 8.dp)
                    .semantics { contentDescription = "Toggle font style" },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Aa",
                    style = MaterialTheme.typography.labelLarge,
                    fontFamily = if (formatState.isSerifBody) FontFamily.Serif else FontFamily.SansSerif,
                    color = if (formatState.isSerifBody) colorScheme.primary else colorScheme.onSurface,
                )
                Icon(
                    imageVector = Icons.Rounded.ArrowDropDown,
                    contentDescription = null,
                    tint = colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
            }

            // Font size (`16`)
            Box(
                modifier = Modifier
                    .height(36.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onCycleFontSize)
                    .padding(horizontal = 8.dp)
                    .semantics { contentDescription = "Cycle font size (${formatState.fontSizeSp})" },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "${formatState.fontSizeSp}",
                    style = MaterialTheme.typography.labelLarge,
                    color = colorScheme.onSurface,
                )
            }

            ToolbarVerticalDivider(dividerColor)

            // Bold, Italic, Underline
            ToolbarIconButton(
                icon = Icons.Rounded.FormatBold,
                contentDescription = "Bold",
                active = formatState.isBold,
                onClick = onToggleBold,
            )
            ToolbarIconButton(
                icon = Icons.Rounded.FormatItalic,
                contentDescription = "Italic",
                active = formatState.isItalic,
                onClick = onToggleItalic,
            )
            ToolbarIconButton(
                icon = Icons.Rounded.FormatUnderlined,
                contentDescription = "Underline",
                active = formatState.isUnderline,
                onClick = onToggleUnderline,
            )

            ToolbarVerticalDivider(dividerColor)

            // Numbered list & Bullet list
            ToolbarIconButton(
                icon = Icons.Rounded.FormatListNumbered,
                contentDescription = "Numbered list",
                onClick = onInsertNumberedList,
            )
            ToolbarIconButton(
                icon = Icons.AutoMirrored.Rounded.FormatListBulleted,
                contentDescription = "Bullet list",
                onClick = onInsertBulletList,
            )

            ToolbarVerticalDivider(dividerColor)

            // Alignment (`≡ ▾`)
            val alignIcon = when (formatState.textAlign) {
                TextAlign.Center -> Icons.Rounded.FormatAlignCenter
                TextAlign.End -> Icons.AutoMirrored.Rounded.FormatAlignRight
                else -> Icons.AutoMirrored.Rounded.FormatAlignLeft
            }
            Row(
                modifier = Modifier
                    .height(36.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onCycleAlignment)
                    .padding(horizontal = 6.dp)
                    .semantics { contentDescription = "Cycle text alignment" },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = alignIcon,
                    contentDescription = null,
                    tint = colorScheme.onSurface,
                    modifier = Modifier.size(19.dp),
                )
                Icon(
                    imageVector = Icons.Rounded.ArrowDropDown,
                    contentDescription = null,
                    tint = colorScheme.onSurfaceVariant,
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
            modifier = Modifier.size(19.dp),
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
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    ),
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(tween(150)) +
                scaleIn(
                    animationSpec = tween(190, easing = FastOutSlowInEasing),
                    initialScale = 0.88f,
                    transformOrigin = TransformOrigin(0.08f, 1f),
                ) +
                slideInVertically(
                    animationSpec = tween(190, easing = FastOutSlowInEasing),
                    initialOffsetY = { it / 5 },
                ),
            exit = fadeOut(tween(120)) +
                scaleOut(
                    animationSpec = tween(140, easing = FastOutSlowInEasing),
                    targetScale = 0.92f,
                    transformOrigin = TransformOrigin(0.08f, 1f),
                ) +
                slideOutVertically(
                    animationSpec = tween(140),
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
                        elevation = 14.dp,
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
