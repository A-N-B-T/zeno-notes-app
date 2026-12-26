package com.example.zenonotes.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.zenonotes.data.local.NoteEntity
import com.example.zenonotes.data.preferences.NoteViewMode
import com.example.zenonotes.ui.theme.LocalIsDarkTheme
import com.example.zenonotes.ui.theme.NotePaperTone
import com.example.zenonotes.ui.util.NoteBackgroundManager
import com.example.zenonotes.ui.util.NoteFormatters

@Composable
fun NoteCard(
    note: NoteEntity,
    viewMode: NoteViewMode,
    isSelected: Boolean,
    isDragging: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val paperTone = NotePaperTone.fromKey(note.colorKey)
    val cardColor = paperTone.cardColor(isDark)

    val backgroundBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = note.backgroundUri) {
        value = NoteBackgroundManager.loadCardBitmap(context, note.backgroundUri, thumbnail = true)
    }
    val hasBackground = backgroundBitmap != null

    val elevation by animateDpAsState(
        targetValue = when {
            isDragging -> 14.dp
            isDark -> 4.dp
            else -> 2.dp
        },
        animationSpec = tween(durationMillis = 150),
        label = "cardElevation",
    )

    val shape = RoundedCornerShape(20.dp)
    val border = when {
        isSelected -> BorderStroke(2.dp, colorScheme.primary)
        isDragging -> BorderStroke(1.5.dp, colorScheme.primary.copy(alpha = 0.65f))
        else -> BorderStroke(0.5.dp, colorScheme.outlineVariant.copy(alpha = if (isDark) 0.35f else 0.45f))
    }

    val shadowColor = if (isDark) Color.Black.copy(alpha = 0.48f) else Color(0xFF23201D).copy(alpha = 0.12f)
    val isFixedHeight = viewMode == NoteViewMode.GRID || viewMode == NoteViewMode.LIST

    val titleMaxLines = when (viewMode) {
        NoteViewMode.LIST -> 1
        NoteViewMode.GRID -> 2
        NoteViewMode.ADAPTIVE -> 3
    }
    val bodyMaxLines = when (viewMode) {
        NoteViewMode.ADAPTIVE -> 8
        NoteViewMode.LIST -> 2
        NoteViewMode.GRID -> 5
    }
    val sizeModifier = when (viewMode) {
        NoteViewMode.GRID -> Modifier.height(180.dp)
        NoteViewMode.LIST -> Modifier.height(124.dp)
        NoteViewMode.ADAPTIVE -> Modifier.defaultMinSize(minHeight = 88.dp)
    }
    val verticalPadding = if (viewMode == NoteViewMode.LIST) 13.dp else 16.dp
    val titleBodyGap = if (viewMode == NoteViewMode.LIST) 4.dp else 6.dp
    val footerGap = when (viewMode) {
        NoteViewMode.LIST -> 6.dp
        NoteViewMode.GRID -> 8.dp
        NoteViewMode.ADAPTIVE -> 12.dp
    }

    val relativeTime = NoteFormatters.formatRelativeTime(note.updatedAt)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = shadowColor,
                spotColor = shadowColor,
            ),
        shape = shape,
        color = cardColor,
        border = border,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick),
        ) {
            if (backgroundBitmap != null) {
                Image(
                    bitmap = backgroundBitmap!!,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                )
                val scrimBrush = remember(isDark) {
                    if (isDark) {
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color(0xFF161514).copy(alpha = 0.60f),
                                0.55f to Color(0xFF161514).copy(alpha = 0.52f),
                                1.0f to Color(0xFF161514).copy(alpha = 0.72f),
                            ),
                        )
                    } else {
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color(0xFFF6F4EE).copy(alpha = 0.70f),
                                0.55f to Color(0xFFF6F4EE).copy(alpha = 0.62f),
                                1.0f to Color(0xFFF6F4EE).copy(alpha = 0.78f),
                            ),
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(scrimBrush),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(sizeModifier)
                    .padding(horizontal = 16.dp, vertical = verticalPadding),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (isFixedHeight) Modifier.weight(1f) else Modifier),
                ) {
                    if (note.title.isNotBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = note.title.trim(),
                                style = MaterialTheme.typography.titleLarge,
                                color = colorScheme.onSurface,
                                maxLines = titleMaxLines,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (note.isPinned) {
                                Icon(
                                    imageVector = Icons.Rounded.PushPin,
                                    contentDescription = "Pinned",
                                    tint = colorScheme.primary,
                                    modifier = Modifier
                                        .padding(start = 6.dp, top = 3.dp)
                                        .size(14.dp),
                                )
                            }
                        }
                        if (note.content.isNotBlank()) {
                            Spacer(modifier = Modifier.height(titleBodyGap))
                        }
                    } else if (note.isPinned) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = "Pinned",
                                tint = colorScheme.primary,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                    }

                    if (note.content.isNotBlank()) {
                        Text(
                            text = note.content.trim(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (hasBackground) colorScheme.onSurface.copy(alpha = 0.86f) else colorScheme.onSurfaceVariant,
                            maxLines = bodyMaxLines,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(footerGap))

                // Fixed-height footer keeps card dimensions 100% invariant in selection & drag modes
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = relativeTime,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (hasBackground) colorScheme.onSurfaceVariant else colorScheme.outline,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Box(
                        modifier = Modifier.size(18.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        androidx.compose.animation.AnimatedVisibility(
                            visible = isSelected,
                            enter = fadeIn(tween(120)),
                            exit = fadeOut(tween(100)),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Selected",
                                tint = colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
