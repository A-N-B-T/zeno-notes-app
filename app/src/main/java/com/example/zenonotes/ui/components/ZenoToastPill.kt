package com.example.zenonotes.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.zenonotes.ui.theme.LocalIsDarkTheme

/**
 * Single compact, theme-matched floating toast pill used across the entire app
 * (Home, Trash, Sync, Undo, and Note Editor). Never stretches full-width and
 * matches the active Dark/Light theme instead of inverting it.
 */
@Composable
fun ZenoToastPill(
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    actionContentDescription: String? = null,
) {
    val isDark = LocalIsDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val hasAction = !actionLabel.isNullOrBlank() && onAction != null

    val containerColor = if (isDark) {
        colorScheme.surfaceContainerHigh
    } else {
        colorScheme.surfaceContainerLowest
    }
    val borderColor = if (isDark) {
        colorScheme.outlineVariant.copy(alpha = 0.72f)
    } else {
        colorScheme.outlineVariant.copy(alpha = 0.78f)
    }
    val textColor = colorScheme.onSurface
    val actionBg = colorScheme.primary.copy(alpha = if (isDark) 0.22f else 0.16f)
    val actionTextColor = if (isDark) {
        colorScheme.primary
    } else {
        lerp(colorScheme.primary, colorScheme.onSurface, 0.28f)
    }

    Surface(
        modifier = modifier
            .wrapContentSize()
            .widthIn(max = 320.dp),
        shape = CircleShape,
        color = containerColor,
        contentColor = textColor,
        shadowElevation = 6.dp,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier.padding(
                start = if (hasAction) 16.dp else 18.dp,
                end = if (hasAction) 8.dp else 18.dp,
                top = if (hasAction) 7.dp else 10.dp,
                bottom = if (hasAction) 7.dp else 10.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 19.sp,
                ),
                color = textColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f, fill = false),
            )

            if (hasAction) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(actionBg)
                        .clickable(onClick = onAction)
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                        .semantics {
                            contentDescription = actionContentDescription ?: actionLabel
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = actionTextColor,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
