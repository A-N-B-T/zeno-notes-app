package com.example.zenonotes.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.zenonotes.data.local.NoteEntity
import com.example.zenonotes.data.preferences.NoteViewMode
import com.example.zenonotes.ui.theme.LocalIsDarkTheme
import com.example.zenonotes.ui.theme.NotePaperTone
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
    val paperTone = NotePaperTone.fromKey(note.colorKey)
    val cardColor = paperTone.cardColor(isDark)

    val scale by animateFloatAsState(
        targetValue = when {
            isDragging -> 1.035f
            isSelected -> 0.985f
            else -> 1f
        },
        animationSpec = tween(durationMillis = 150),
        label = "cardScale",
    )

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
    val bodyMaxLines = when (viewMode) {
        NoteViewMode.ADAPTIVE -> 8
        NoteViewMode.LIST -> 2
        NoteViewMode.GRID -> 4
    }
    val minHeight = when (viewMode) {
        NoteViewMode.GRID -> 164.dp
        NoteViewMode.ADAPTIVE -> 88.dp
        NoteViewMode.LIST -> 76.dp
    }

    val wordCount = NoteFormatters.countWords(note.title, note.content)
    val relativeTime = NoteFormatters.formatRelativeTime(note.updatedAt)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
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
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = minHeight)
                .clickable(onClick = onClick)
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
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
                            maxLines = if (viewMode == NoteViewMode.LIST) 1 else 3,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Selected",
                                tint = colorScheme.primary,
                                modifier = Modifier
                                    .padding(start = 8.dp, top = 2.dp)
                                    .size(18.dp),
                            )
                        } else if (note.isPinned) {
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
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                } else if (isSelected || note.isPinned) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Selected",
                                tint = colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        } else if (note.isPinned) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = "Pinned",
                                tint = colorScheme.primary,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }

                if (note.content.isNotBlank()) {
                    Text(
                        text = note.content.trim(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = bodyMaxLines,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = relativeTime,
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.outline,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (wordCount > 0) {
                    Text(
                        text = NoteFormatters.formatCompactWordCount(wordCount),
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.outline,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
