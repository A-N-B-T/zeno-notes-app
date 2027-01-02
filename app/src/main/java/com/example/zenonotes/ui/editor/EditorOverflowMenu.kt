package com.example.zenonotes.ui.editor

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.HideImage
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.ViewDay
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.zenonotes.data.preferences.EditorPageViewMode
import com.example.zenonotes.ui.components.RainbowColorWheelSwatch
import com.example.zenonotes.ui.theme.LocalIsDarkTheme
import com.example.zenonotes.ui.theme.NotePaperTone
import com.example.zenonotes.ui.theme.ZenoMotion
import com.example.zenonotes.ui.theme.parseCustomNoteColorArgb

@Composable
fun EditorOverflowMenuOverlay(
    expanded: Boolean,
    hasBackground: Boolean,
    noteColorKey: String,
    pageViewMode: EditorPageViewMode,
    onDismiss: () -> Unit,
    onFindInNote: () -> Unit,
    onShare: () -> Unit,
    onChangeBackground: () -> Unit,
    onRemoveBackground: () -> Unit,
    onSelectNoteColor: (String) -> Unit,
    onOpenCustomNoteColorPicker: () -> Unit,
    onSelectPageView: (EditorPageViewMode) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    visibleState: MutableTransitionState<Boolean>? = null,
) {
    val isDark = LocalIsDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val surfaceColor = if (isDark) colorScheme.surfaceContainerHigh else colorScheme.surfaceContainerLowest
    val shadowColor = if (isDark) Color.Black.copy(alpha = 0.60f) else Color(0xFF23201D).copy(alpha = 0.18f)
    val dangerRed = if (isDark) Color(0xFFE06C68) else colorScheme.error
    val menuShape = RoundedCornerShape(18.dp)

    var backgroundAccordionOpen by remember { mutableStateOf(false) }
    var pageViewAccordionOpen by remember { mutableStateOf(false) }

    // Reset accordions cleanly each time menu closes
    LaunchedEffect(expanded) {
        if (!expanded) {
            backgroundAccordionOpen = false
            pageViewAccordionOpen = false
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Click-outside dismiss scrim (only intercepts touches while menu is open)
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

        val menuEnter = scaleIn(
            initialScale = 0.90f,
            transformOrigin = TransformOrigin(1f, 0f),
            animationSpec = ZenoMotion.glideTween(ZenoMotion.DURATION_ENTER),
        ) + fadeIn(ZenoMotion.glideTween(280))
        val menuExit = scaleOut(
            targetScale = 0.94f,
            transformOrigin = TransformOrigin(1f, 0f),
            animationSpec = ZenoMotion.glideExitTween(ZenoMotion.DURATION_EXIT),
        ) + fadeOut(ZenoMotion.glideExitTween(200))
        val menuModifier = Modifier
            .align(Alignment.TopEnd)
            .statusBarsPadding()
            .padding(top = 60.dp, end = 14.dp)

        val menuContent: @Composable androidx.compose.animation.AnimatedVisibilityScope.() -> Unit = {
            Surface(
                modifier = Modifier
                    .width(248.dp)
                    .shadow(
                        elevation = 20.dp,
                        shape = menuShape,
                        ambientColor = shadowColor,
                        spotColor = shadowColor,
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
                shape = menuShape,
                color = surfaceColor,
                border = BorderStroke(0.75.dp, colorScheme.outlineVariant.copy(alpha = if (isDark) 0.42f else 0.50f)),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                ) {
                    // 1. Find in note
                    PopoverMenuItem(
                        icon = Icons.Rounded.Search,
                        label = "Find in note",
                        onClick = {
                            onDismiss()
                            onFindInNote()
                        },
                    )

                    // 2. Share
                    PopoverMenuItem(
                        icon = Icons.Outlined.Share,
                        label = "Share",
                        onClick = {
                            onDismiss()
                            onShare()
                        },
                    )

                    // 3. Note background (expandable accordion)
                    PopoverAccordionHeader(
                        icon = Icons.Outlined.Image,
                        label = "Note background",
                        expanded = backgroundAccordionOpen,
                        onClick = {
                            backgroundAccordionOpen = !backgroundAccordionOpen
                            if (backgroundAccordionOpen) {
                                pageViewAccordionOpen = false
                            }
                        },
                    )

                    AnimatedVisibility(
                        visible = backgroundAccordionOpen,
                        enter = expandVertically(ZenoMotion.glideTween(ZenoMotion.DURATION_ACCORDION)) +
                            fadeIn(ZenoMotion.glideTween(260)),
                        exit = shrinkVertically(ZenoMotion.glideExitTween(250)) +
                            fadeOut(ZenoMotion.glideExitTween(180)),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 10.dp, end = 4.dp, top = 2.dp, bottom = 4.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(colorScheme.surfaceContainer.copy(alpha = if (isDark) 0.65f else 0.72f))
                                .padding(vertical = 4.dp, horizontal = 4.dp),
                        ) {
                            PopoverSubItem(
                                icon = Icons.Outlined.AddPhotoAlternate,
                                label = "Change background",
                                isSelected = false,
                                enabled = true,
                                onClick = {
                                    onDismiss()
                                    onChangeBackground()
                                },
                            )
                            PopoverSubItem(
                                icon = Icons.Outlined.HideImage,
                                label = "Remove background",
                                isSelected = false,
                                enabled = hasBackground,
                                onClick = {
                                    if (hasBackground) {
                                        onDismiss()
                                        onRemoveBackground()
                                    }
                                },
                            )

                            HorizontalDivider(
                                color = colorScheme.outlineVariant.copy(alpha = 0.35f),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            )

                            Text(
                                text = "Color",
                                style = MaterialTheme.typography.labelMedium,
                                color = colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            val isCustomNoteColor = !hasBackground && parseCustomNoteColorArgb(noteColorKey) != null
                            val activePreset = if (!hasBackground && !isCustomNoteColor) {
                                NotePaperTone.fromKey(noteColorKey)
                            } else {
                                null
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                NotePaperTone.entries.forEach { tone ->
                                    val isSelected = activePreset == tone
                                    val swatchColor = tone.swatchColor(isDark)
                                    val checkTint = if (swatchColor.luminance() > 0.50f) {
                                        Color(0xFF1C1B19)
                                    } else {
                                        Color(0xFFFAF9F4)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(25.dp)
                                            .then(
                                                if (isSelected) {
                                                    Modifier.border(
                                                        width = 1.5.dp,
                                                        color = colorScheme.onSurface.copy(alpha = 0.72f),
                                                        shape = CircleShape,
                                                    )
                                                } else {
                                                    Modifier
                                                },
                                            )
                                            .padding(if (isSelected) 2.5.dp else 0.dp)
                                            .clip(CircleShape)
                                            .background(swatchColor)
                                            .then(
                                                if (!isSelected) {
                                                    val borderWidth = if (tone == NotePaperTone.DEFAULT) 1.dp else 0.75.dp
                                                    val borderColor = if (tone == NotePaperTone.DEFAULT) {
                                                        colorScheme.outline.copy(alpha = if (isDark) 0.55f else 0.45f)
                                                    } else {
                                                        colorScheme.outlineVariant.copy(alpha = if (isDark) 0.55f else 0.65f)
                                                    }
                                                    Modifier.border(
                                                        width = borderWidth,
                                                        color = borderColor,
                                                        shape = CircleShape,
                                                    )
                                                } else {
                                                    Modifier
                                                },
                                            )
                                            .clickable { onSelectNoteColor(tone.key) }
                                            .semantics { contentDescription = "Note color ${tone.label}" },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = checkTint,
                                                modifier = Modifier.size(12.dp),
                                            )
                                        }
                                    }
                                }

                                // Custom rainbow spectrum note color picker (matches Home screen Theme picker)
                                Box(
                                    modifier = Modifier
                                        .size(25.dp)
                                        .then(
                                            if (isCustomNoteColor) {
                                                Modifier.border(
                                                    width = 1.5.dp,
                                                    color = colorScheme.onSurface.copy(alpha = 0.72f),
                                                    shape = CircleShape,
                                                )
                                            } else {
                                                Modifier
                                            },
                                        )
                                        .padding(if (isCustomNoteColor) 2.5.dp else 0.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    RainbowColorWheelSwatch(
                                        size = if (isCustomNoteColor) 20.dp else 25.dp,
                                        onClick = {
                                            onDismiss()
                                            onOpenCustomNoteColorPicker()
                                        },
                                        contentDescription = "Custom note color",
                                    )
                                    if (isCustomNoteColor) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = Color(0xFF1C1B19),
                                            modifier = Modifier.size(12.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 4. Page view (expandable accordion)
                    PopoverAccordionHeader(
                        icon = Icons.Rounded.AutoStories,
                        label = "Page view",
                        expanded = pageViewAccordionOpen,
                        onClick = {
                            pageViewAccordionOpen = !pageViewAccordionOpen
                            if (pageViewAccordionOpen) {
                                backgroundAccordionOpen = false
                            }
                        },
                    )

                    AnimatedVisibility(
                        visible = pageViewAccordionOpen,
                        enter = expandVertically(ZenoMotion.glideTween(ZenoMotion.DURATION_ACCORDION)) +
                            fadeIn(ZenoMotion.glideTween(260)),
                        exit = shrinkVertically(ZenoMotion.glideExitTween(250)) +
                            fadeOut(ZenoMotion.glideExitTween(180)),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 10.dp, end = 4.dp, top = 2.dp, bottom = 4.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(colorScheme.surfaceContainer.copy(alpha = if (isDark) 0.65f else 0.72f))
                                .padding(vertical = 4.dp, horizontal = 4.dp),
                        ) {
                            PopoverSubItem(
                                icon = Icons.Rounded.ViewDay,
                                label = EditorPageViewMode.VERTICAL.label,
                                isSelected = pageViewMode == EditorPageViewMode.VERTICAL,
                                enabled = true,
                                onClick = {
                                    onSelectPageView(EditorPageViewMode.VERTICAL)
                                    onDismiss()
                                },
                            )
                            PopoverSubItem(
                                icon = Icons.Rounded.ViewCarousel,
                                label = EditorPageViewMode.HORIZONTAL.label,
                                isSelected = pageViewMode == EditorPageViewMode.HORIZONTAL,
                                enabled = true,
                                onClick = {
                                    onSelectPageView(EditorPageViewMode.HORIZONTAL)
                                    onDismiss()
                                },
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    HorizontalDivider(
                        color = colorScheme.outlineVariant.copy(alpha = 0.35f),
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                    Spacer(modifier = Modifier.height(4.dp))

                    // 5. Delete (danger red)
                    PopoverMenuItem(
                        icon = Icons.Outlined.DeleteOutline,
                        label = "Delete",
                        tint = dangerRed,
                        textColor = dangerRed,
                        onClick = {
                            onDismiss()
                            onDelete()
                        },
                    )
                }
            }
        }
        if (visibleState != null) {
            AnimatedVisibility(
                visibleState = visibleState,
                enter = menuEnter,
                exit = menuExit,
                modifier = menuModifier,
                content = menuContent,
            )
        } else {
            AnimatedVisibility(
                visible = expanded,
                enter = menuEnter,
                exit = menuExit,
                modifier = menuModifier,
                content = menuContent,
            )
        }
    }
}

@Composable
private fun PopoverMenuItem(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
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

@Composable
private fun PopoverAccordionHeader(
    icon: ImageVector,
    label: String,
    expanded: Boolean,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "accordionChevron",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp)
            .semantics { contentDescription = label },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (expanded) colorScheme.primary else colorScheme.onSurfaceVariant,
                modifier = Modifier.size(19.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurface,
            )
        }
        Icon(
            imageVector = Icons.Rounded.KeyboardArrowDown,
            contentDescription = if (expanded) "Collapse" else "Expand",
            tint = colorScheme.onSurfaceVariant,
            modifier = Modifier
                .size(18.dp)
                .rotate(chevronRotation),
        )
    }
}

@Composable
private fun PopoverSubItem(
    icon: ImageVector,
    label: String,
    isSelected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(9.dp))
            .background(
                if (isSelected) colorScheme.secondaryContainer.copy(alpha = 0.65f)
                else Color.Transparent,
            )
            .clickable(enabled = enabled, onClick = onClick)
            .alpha(if (enabled) 1f else 0.42f)
            .padding(horizontal = 10.dp, vertical = 9.dp)
            .semantics { contentDescription = label },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isSelected) colorScheme.primary else colorScheme.onSurfaceVariant,
                modifier = Modifier.size(17.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = if (isSelected) colorScheme.onSurface else colorScheme.onSurfaceVariant,
            )
        }
        if (isSelected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Selected",
                tint = colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}
