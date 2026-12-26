package com.example.zenonotes.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.example.zenonotes.data.preferences.NoteSortMode
import com.example.zenonotes.data.preferences.ThemeMode
import com.example.zenonotes.ui.theme.LocalIsDarkTheme

@Composable
fun SettingsBubbleMenu(
    expanded: Boolean,
    sortMode: NoteSortMode,
    sortAscending: Boolean,
    themeMode: ThemeMode,
    onDismiss: () -> Unit,
    onSelectSort: (NoteSortMode, Boolean) -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    anchorOffset: IntOffset = IntOffset(0, 0),
) {
    if (!expanded) return

    val isDark = LocalIsDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val surfaceColor = if (isDark) colorScheme.surfaceContainerHigh else colorScheme.surfaceContainerLowest
    val shadowColor = if (isDark) Color.Black.copy(alpha = 0.56f) else Color(0xFF23201D).copy(alpha = 0.16f)
    val shape = RoundedCornerShape(16.dp)

    Popup(
        alignment = Alignment.TopEnd,
        offset = anchorOffset,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true),
    ) {
        Surface(
            modifier = Modifier
                .width(268.dp)
                .shadow(
                    elevation = 14.dp,
                    shape = shape,
                    ambientColor = shadowColor,
                    spotColor = shadowColor,
                ),
            shape = shape,
            color = surfaceColor,
            border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.35f)),
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "Sort by",
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )

                NoteSortMode.entries.forEach { mode ->
                    val isSelected = sortMode == mode
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isSelected) colorScheme.secondaryContainer.copy(alpha = 0.55f)
                                else Color.Transparent,
                            )
                            .clickable {
                                val nextAsc = if (isSelected && mode != NoteSortMode.MANUAL) {
                                    !sortAscending
                                } else {
                                    mode == NoteSortMode.TITLE
                                }
                                onSelectSort(mode, nextAsc)
                            }
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isSelected) colorScheme.onSurface else colorScheme.onSurfaceVariant,
                        )
                        if (isSelected) {
                            Icon(
                                imageVector = when {
                                    mode == NoteSortMode.MANUAL -> Icons.Rounded.Check
                                    sortAscending -> Icons.Rounded.ArrowUpward
                                    else -> Icons.Rounded.ArrowDownward
                                },
                                contentDescription = if (sortAscending) "Ascending" else "Descending",
                                tint = colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.35f))
                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Theme",
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colorScheme.surfaceContainer)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    ThemeMode.entries.forEach { mode ->
                        val active = themeMode == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (active) colorScheme.primary else Color.Transparent)
                                .clickable { onSelectTheme(mode) }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.35f))
                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Local backup",
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            onDismiss()
                            onExportJson()
                        }
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FileUpload,
                        contentDescription = null,
                        tint = colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Export JSON backup",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurface,
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            onDismiss()
                            onImportJson()
                        }
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FileDownload,
                        contentDescription = null,
                        tint = colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Import JSON backup",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurface,
                    )
                }
            }
        }
    }
}
