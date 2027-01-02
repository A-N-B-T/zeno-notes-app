package com.example.zenonotes.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColor
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.size.Precision
import com.example.zenonotes.R
import com.example.zenonotes.data.auth.AuthUser
import com.example.zenonotes.data.local.NoteEntity
import com.example.zenonotes.data.preferences.NoteSortMode
import com.example.zenonotes.data.preferences.ThemeMode
import com.example.zenonotes.data.sync.SyncUiState
import com.example.zenonotes.ui.theme.LocalIsDarkTheme
import com.example.zenonotes.ui.theme.ZenoAccentPresets
import com.example.zenonotes.ui.theme.ZenoMotion
import com.example.zenonotes.ui.util.NoteFormatters
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.ceil

@Composable
fun UserAvatarCircle(
    user: AuthUser,
    size: Dp,
    modifier: Modifier = Modifier,
    borderWidth: Dp = 1.dp,
) {
    val isDark = LocalIsDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val borderColor = colorScheme.outlineVariant.copy(alpha = 0.55f)
    val shadowColor = if (isDark) Color.Black.copy(alpha = 0.45f) else Color(0xFF23201D).copy(alpha = 0.18f)

    Box(
        modifier = modifier
            .size(size)
            .shadow(
                elevation = 5.dp,
                shape = CircleShape,
                ambientColor = shadowColor,
                spotColor = shadowColor,
            )
            .clip(CircleShape)
            .background(colorScheme.secondaryContainer)
            .border(borderWidth, borderColor, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (!user.photoUrl.isNullOrBlank()) {
            val context = LocalContext.current
            val avatarRequest = remember(user.photoUrl) {
                val cacheKey = "user_avatar_${user.photoUrl}"
                ImageRequest.Builder(context)
                    .data(user.photoUrl)
                    .size(160, 160)
                    .precision(Precision.INEXACT)
                    .memoryCacheKey(cacheKey)
                    .placeholderMemoryCacheKey(cacheKey)
                    .crossfade(false)
                    .build()
            }
            SubcomposeAsyncImage(
                model = avatarRequest,
                contentDescription = user.resolvedName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                loading = {
                    AvatarInitialsText(initials = user.initials)
                },
                error = {
                    AvatarInitialsText(initials = user.initials)
                },
            )
        } else {
            AvatarInitialsText(initials = user.initials)
        }
    }
}

@Composable
private fun AvatarInitialsText(initials: String) {
    val colorScheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.secondaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initials,
            style = MaterialTheme.typography.labelLarge,
            color = colorScheme.onSecondaryContainer,
            maxLines = 1,
        )
    }
}

internal enum class SettingsMenuSection {
    SYNC,
    SORT,
    THEME,
    IMPORT_EXPORT,
}

internal fun toggleSettingsMenuSection(
    current: SettingsMenuSection?,
    clicked: SettingsMenuSection,
): SettingsMenuSection? = if (current == clicked) null else clicked

/**
 * Buttery-smooth gliding Home Settings Bubble Menu overlay anchored beneath the top-right avatar/menu button.
 * Matches the compact collapsible accordion layout: Account card -> Sync -> Sort by -> Theme (+ Color theme) ->
 * Import / Export -> Trash (with count badge).
 */
@Composable
fun SettingsBubbleMenuOverlay(
    expanded: Boolean,
    authUser: AuthUser?,
    isSigningIn: Boolean,
    syncState: SyncUiState,
    sortMode: NoteSortMode,
    sortAscending: Boolean,
    groupByDate: Boolean,
    themeMode: ThemeMode,
    accentColorArgb: Long?,
    recentCustomColors: List<Long> = emptyList(),
    trashedCount: Int,
    onDismiss: () -> Unit,
    onSignInWithGoogle: () -> Unit,
    onSignOut: () -> Unit,
    onSyncNow: () -> Unit,
    onToggleAutoSync: (Boolean) -> Unit,
    onSelectSort: (NoteSortMode, Boolean) -> Unit,
    onToggleGroupByDate: (Boolean) -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectAccentColor: (Long?) -> Unit,
    onAddRecentCustomColor: (Long) -> Unit = {},
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onOpenTrash: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val surfaceColor = if (isDark) colorScheme.surfaceContainerHigh else colorScheme.surfaceContainerLowest
    val shadowColor = if (isDark) Color.Black.copy(alpha = 0.62f) else Color(0xFF23201D).copy(alpha = 0.18f)
    val dividerColor = colorScheme.outlineVariant.copy(alpha = if (isDark) 0.36f else 0.45f)
    val shape = RoundedCornerShape(22.dp)
    val scrollState = rememberScrollState()

    var expandedSection by remember { mutableStateOf<SettingsMenuSection?>(null) }
    var showCustomAccentPicker by remember { mutableStateOf(false) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val syncExpanded = expandedSection == SettingsMenuSection.SYNC
    val sortExpanded = expandedSection == SettingsMenuSection.SORT
    val themeExpanded = expandedSection == SettingsMenuSection.THEME
    val importExportExpanded = expandedSection == SettingsMenuSection.IMPORT_EXPORT

    // Reset accordions cleanly each time menu closes so reopening starts sleek & compact
    LaunchedEffect(expanded) {
        if (!expanded) {
            delay(240L)
            expandedSection = null
            showCustomAccentPicker = false
        }
    }

    LaunchedEffect(expanded, syncState.lastSyncedAt) {
        if (!expanded) return@LaunchedEffect
        nowMillis = System.currentTimeMillis()
        while (true) {
            delay(30_000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Subtle breathing dim backdrop for depth when menu is open
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(ZenoMotion.glideTween(280)),
            exit = fadeOut(ZenoMotion.glideExitTween(220)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = if (isDark) 0.24f else 0.08f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    ),
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = scaleIn(
                initialScale = 0.90f,
                transformOrigin = TransformOrigin(0.92f, 0f),
                animationSpec = ZenoMotion.glideTween(ZenoMotion.DURATION_ENTER),
            ) + slideInVertically(
                animationSpec = ZenoMotion.glideTween(ZenoMotion.DURATION_ENTER),
                initialOffsetY = { -it / 16 },
            ) + fadeIn(ZenoMotion.glideTween(280)),
            exit = scaleOut(
                targetScale = 0.94f,
                transformOrigin = TransformOrigin(0.92f, 0f),
                animationSpec = ZenoMotion.glideExitTween(ZenoMotion.DURATION_EXIT),
            ) + fadeOut(ZenoMotion.glideExitTween(210)),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 60.dp, end = 16.dp),
        ) {
            Surface(
                modifier = Modifier
                    .width(292.dp)
                    .heightIn(max = 650.dp)
                    .shadow(
                        elevation = 20.dp,
                        shape = shape,
                        ambientColor = shadowColor,
                        spotColor = shadowColor,
                    )
                    .animateContentSize(animationSpec = ZenoMotion.sizeGlideSpec)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
                shape = shape,
                color = surfaceColor,
                border = BorderStroke(0.75.dp, colorScheme.outlineVariant.copy(alpha = if (isDark) 0.42f else 0.48f)),
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(scrollState)
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                ) {
                    // 1. Account Card at top
                    AccountHeaderRow(
                        authUser = authUser,
                        isSigningIn = isSigningIn,
                        isDark = isDark,
                        onSignInWithGoogle = onSignInWithGoogle,
                        onSignOut = onSignOut,
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    // 2. Sync accordion
                    MenuAccordionHeader(
                        icon = Icons.Rounded.Sync,
                        label = "Sync",
                        expanded = syncExpanded,
                        onClick = {
                            expandedSection = toggleSettingsMenuSection(expandedSection, SettingsMenuSection.SYNC)
                            showCustomAccentPicker = false
                        },
                    )

                    AnimatedVisibility(
                        visible = syncExpanded,
                        enter = expandVertically(animationSpec = ZenoMotion.glideTween(ZenoMotion.DURATION_ACCORDION)) +
                            fadeIn(ZenoMotion.glideTween(260)),
                        exit = shrinkVertically(animationSpec = ZenoMotion.glideExitTween(260)) +
                            fadeOut(ZenoMotion.glideExitTween(180)),
                    ) {
                        SyncAccordionContent(
                            isSignedIn = authUser != null,
                            syncState = syncState,
                            nowMillis = nowMillis,
                            onSyncNow = {
                                if (authUser == null) onSignInWithGoogle() else onSyncNow()
                            },
                            onToggleAutoSync = onToggleAutoSync,
                        )
                    }

                    HorizontalDivider(
                        color = dividerColor,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                    )

                    // 3. Sort by accordion
                    MenuAccordionHeader(
                        icon = Icons.AutoMirrored.Rounded.Sort,
                        label = "Sort by",
                        expanded = sortExpanded,
                        onClick = {
                            expandedSection = toggleSettingsMenuSection(expandedSection, SettingsMenuSection.SORT)
                            showCustomAccentPicker = false
                        },
                    )

                    AnimatedVisibility(
                        visible = sortExpanded,
                        enter = expandVertically(animationSpec = ZenoMotion.glideTween(ZenoMotion.DURATION_ACCORDION)) +
                            fadeIn(ZenoMotion.glideTween(260)),
                        exit = shrinkVertically(animationSpec = ZenoMotion.glideExitTween(260)) +
                            fadeOut(ZenoMotion.glideExitTween(180)),
                    ) {
                        SortAccordionContent(
                            sortMode = sortMode,
                            sortAscending = sortAscending,
                            groupByDate = groupByDate,
                            dividerColor = dividerColor,
                            onSelectSort = onSelectSort,
                            onToggleGroupByDate = onToggleGroupByDate,
                        )
                    }

                    // 4. Theme accordion
                    MenuAccordionHeader(
                        icon = Icons.Outlined.Palette,
                        label = "Theme",
                        expanded = themeExpanded,
                        onClick = {
                            expandedSection = toggleSettingsMenuSection(expandedSection, SettingsMenuSection.THEME)
                            if (expandedSection != SettingsMenuSection.THEME) {
                                showCustomAccentPicker = false
                            }
                        },
                    )

                    AnimatedVisibility(
                        visible = themeExpanded,
                        enter = expandVertically(animationSpec = ZenoMotion.glideTween(ZenoMotion.DURATION_ACCORDION)) +
                            fadeIn(ZenoMotion.glideTween(260)),
                        exit = shrinkVertically(animationSpec = ZenoMotion.glideExitTween(260)) +
                            fadeOut(ZenoMotion.glideExitTween(180)),
                    ) {
                        ThemeAccordionContent(
                            isDark = isDark,
                            themeMode = themeMode,
                            accentColorArgb = accentColorArgb,
                            showCustomPicker = showCustomAccentPicker,
                            dividerColor = dividerColor,
                            onSelectTheme = onSelectTheme,
                            onSelectAccentColor = onSelectAccentColor,
                            onToggleCustomPicker = { showCustomAccentPicker = !showCustomAccentPicker },
                        )
                    }

                    // 5. Import / Export accordion
                    MenuAccordionHeader(
                        icon = Icons.Rounded.SwapVert,
                        label = "Import / Export",
                        expanded = importExportExpanded,
                        onClick = {
                            expandedSection = toggleSettingsMenuSection(expandedSection, SettingsMenuSection.IMPORT_EXPORT)
                            showCustomAccentPicker = false
                        },
                    )

                    AnimatedVisibility(
                        visible = importExportExpanded,
                        enter = expandVertically(animationSpec = ZenoMotion.glideTween(ZenoMotion.DURATION_ACCORDION)) +
                            fadeIn(ZenoMotion.glideTween(260)),
                        exit = shrinkVertically(animationSpec = ZenoMotion.glideExitTween(260)) +
                            fadeOut(ZenoMotion.glideExitTween(180)),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 8.dp, end = 4.dp, top = 2.dp, bottom = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            MenuSubActionRow(
                                icon = Icons.Rounded.FileUpload,
                                label = "Export all notes",
                                onClick = {
                                    onDismiss()
                                    onExportJson()
                                },
                            )
                            MenuSubActionRow(
                                icon = Icons.Rounded.FileDownload,
                                label = "Import notes",
                                onClick = {
                                    onDismiss()
                                    onImportJson()
                                },
                            )
                        }
                    }

                    HorizontalDivider(
                        color = dividerColor,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                    )

                    // 6. Trash row with pill count badge
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onDismiss()
                                onOpenTrash()
                            }
                            .padding(horizontal = 10.dp, vertical = 10.dp)
                            .semantics { contentDescription = "Trash ($trashedCount)" },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = null,
                                tint = colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp),
                            )
                            Text(
                                text = "Trash",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = colorScheme.onSurface,
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(
                                    if (isDark) colorScheme.surfaceContainerHighest else colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
                                )
                                .padding(horizontal = 9.dp, vertical = 3.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "$trashedCount",
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        // Bottom-anchored Samsung Notes–style Swatches / Spectrum modal for custom Color theme
        AnimatedVisibility(
            visible = expanded && showCustomAccentPicker,
            enter = fadeIn(ZenoMotion.glideTween(240)),
            exit = fadeOut(ZenoMotion.glideExitTween(180)),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = if (isDark) 0.56f else 0.34f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { showCustomAccentPicker = false },
                    )
                    .statusBarsPadding()
                    .imePadding()
                    .navigationBarsPadding()
                    .padding(start = 14.dp, end = 14.dp, top = 16.dp, bottom = 14.dp),
                contentAlignment = Alignment.BottomCenter,
            ) {
                val modalInitialColor = accentColorArgb?.let { Color(it.toInt()) } ?: colorScheme.primary
                SamsungStyleColorPickerModal(
                    initialColor = modalInitialColor,
                    recentColors = recentCustomColors,
                    isDark = isDark,
                    onDismiss = { showCustomAccentPicker = false },
                    onConfirm = { chosen ->
                        val argb = chosen.toArgb().toLong() and 0xFFFFFFFFL
                        onSelectAccentColor(argb)
                        onAddRecentCustomColor(argb)
                        showCustomAccentPicker = false
                    },
                    modifier = Modifier
                        .animateEnterExit(
                            enter = slideInVertically(ZenoMotion.glideTween(280)) { it / 6 } +
                                scaleIn(
                                    animationSpec = ZenoMotion.glideTween(260),
                                    initialScale = 0.96f,
                                ),
                            exit = slideOutVertically(ZenoMotion.glideExitTween(200)) { it / 6 } +
                                scaleOut(
                                    animationSpec = ZenoMotion.glideExitTween(180),
                                    targetScale = 0.96f,
                                ),
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        ),
                )
            }
        }
    }
}

@Composable
private fun MenuAccordionHeader(
    icon: ImageVector,
    label: String,
    expanded: Boolean,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = ZenoMotion.glideTween(ZenoMotion.DURATION_ACCORDION),
        label = "accordionChevron_$label",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 11.dp)
            .semantics { contentDescription = "Toggle $label section" },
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
                tint = colorScheme.onSurfaceVariant,
                modifier = Modifier.size(19.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = colorScheme.onSurface,
            )
        }

        Icon(
            imageVector = Icons.Rounded.KeyboardArrowDown,
            contentDescription = if (expanded) "Collapse $label" else "Expand $label",
            tint = colorScheme.onSurfaceVariant,
            modifier = Modifier
                .size(19.dp)
                .graphicsLayer { rotationZ = chevronRotation },
        )
    }
}

@Composable
private fun SyncAccordionContent(
    isSignedIn: Boolean,
    syncState: SyncUiState,
    nowMillis: Long,
    onSyncNow: () -> Unit,
    onToggleAutoSync: (Boolean) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val lastSyncedSubtitle = when {
        syncState.isSyncing -> "Syncing changes..."
        !isSignedIn -> "Sign in to sync"
        syncState.lastError != null -> "Sync failed · Tap to retry"
        syncState.lastSyncedAt > 0L ->
            "Last synced: ${NoteFormatters.formatRelativeTime(syncState.lastSyncedAt, nowMillis)}"
        else -> "Last synced: Just now"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 8.dp, end = 4.dp, top = 2.dp, bottom = 6.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        // Sync now row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(enabled = !syncState.isSyncing, onClick = onSyncNow)
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier.size(18.dp),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedIconSwap(
                    targetState = syncState.isSyncing,
                    label = "syncNowIcon",
                ) { syncing ->
                    if (syncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(17.dp),
                            strokeWidth = 2.dp,
                            color = colorScheme.primary,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Sync,
                            contentDescription = null,
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "Sync now",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isSignedIn) colorScheme.onSurface else colorScheme.onSurfaceVariant,
                )
                Text(
                    text = lastSyncedSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (syncState.lastError != null && isSignedIn) {
                        colorScheme.error
                    } else {
                        colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Auto sync toggle row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { onToggleAutoSync(!syncState.autoSyncEnabled) }
                .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.CloudQueue,
                    contentDescription = null,
                    tint = colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "Auto sync",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurface,
                )
            }

            Switch(
                checked = syncState.autoSyncEnabled,
                onCheckedChange = onToggleAutoSync,
                modifier = Modifier
                    .scale(0.82f)
                    .semantics { contentDescription = "Auto sync" },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = colorScheme.onPrimary,
                    checkedTrackColor = colorScheme.primary,
                    checkedBorderColor = colorScheme.primary,
                    uncheckedThumbColor = colorScheme.onSurfaceVariant,
                    uncheckedTrackColor = colorScheme.surfaceContainerHighest,
                    uncheckedBorderColor = colorScheme.outlineVariant,
                ),
            )
        }
    }
}

@Composable
private fun SortAccordionContent(
    sortMode: NoteSortMode,
    sortAscending: Boolean,
    groupByDate: Boolean,
    dividerColor: Color,
    onSelectSort: (NoteSortMode, Boolean) -> Unit,
    onToggleGroupByDate: (Boolean) -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val selectedPillColor = if (isDark) colorScheme.surfaceContainerHighest else colorScheme.surfaceContainerHigh.copy(alpha = 0.80f)
    val orderedModes = remember {
        listOf(
            NoteSortMode.MANUAL,
            NoteSortMode.CREATED,
            NoteSortMode.UPDATED,
            NoteSortMode.TITLE,
        )
    }
    val canGroupByDate = sortMode == NoteSortMode.CREATED || sortMode == NoteSortMode.UPDATED

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 4.dp, end = 4.dp, top = 2.dp, bottom = 6.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        orderedModes.forEach { mode ->
            val isSelected = sortMode == mode
            val rowBg by animateColorAsState(
                targetValue = if (isSelected) selectedPillColor else Color.Transparent,
                animationSpec = ZenoMotion.glideTween(260),
                label = "sortRowBg_${mode.key}",
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(rowBg)
                    .clickable {
                        val nextAsc = if (isSelected && mode != NoteSortMode.MANUAL) {
                            !sortAscending
                        } else {
                            mode == NoteSortMode.TITLE
                        }
                        onSelectSort(mode, nextAsc)
                    }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = mode.label,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
                    ),
                    color = if (isSelected) colorScheme.onSurface else colorScheme.onSurfaceVariant,
                )

                // Show direction/order icon ONLY for the currently active sort option
                if (isSelected) {
                    if (mode == NoteSortMode.MANUAL) {
                        Icon(
                            imageVector = Icons.Rounded.DragIndicator,
                            contentDescription = "Custom order",
                            tint = colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                    } else {
                        AnimatedIconSwap(
                            targetState = sortAscending,
                            label = "sortDirectionIcon_${mode.key}",
                        ) { ascending ->
                            Icon(
                                imageVector = if (ascending) {
                                    Icons.Rounded.ArrowUpward
                                } else {
                                    Icons.Rounded.ArrowDownward
                                },
                                contentDescription = if (ascending) "Ascending" else "Descending",
                                tint = colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(
            color = dividerColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(enabled = canGroupByDate) { onToggleGroupByDate(!groupByDate) }
                .alpha(if (canGroupByDate) 1f else 0.45f)
                .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Group by date",
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant,
            )
            Switch(
                checked = groupByDate && canGroupByDate,
                onCheckedChange = { if (canGroupByDate) onToggleGroupByDate(it) },
                enabled = canGroupByDate,
                modifier = Modifier
                    .scale(0.82f)
                    .semantics { contentDescription = "Group by date" },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = colorScheme.onPrimary,
                    checkedTrackColor = colorScheme.primary,
                    checkedBorderColor = colorScheme.primary,
                    uncheckedThumbColor = colorScheme.onSurfaceVariant,
                    uncheckedTrackColor = colorScheme.surfaceContainerHighest,
                    uncheckedBorderColor = colorScheme.outlineVariant,
                ),
            )
        }
    }
}

@Composable
private fun ThemeAccordionContent(
    isDark: Boolean,
    themeMode: ThemeMode,
    accentColorArgb: Long?,
    showCustomPicker: Boolean,
    dividerColor: Color,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectAccentColor: (Long?) -> Unit,
    onToggleCustomPicker: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val selectedPillColor = if (isDark) colorScheme.surfaceContainerHighest else colorScheme.surfaceContainerHigh.copy(alpha = 0.80f)
    val themeOptions = remember {
        listOf(
            Triple(ThemeMode.SYSTEM, Icons.Rounded.Contrast, "System"),
            Triple(ThemeMode.LIGHT, Icons.Outlined.LightMode, "Light"),
            Triple(ThemeMode.DARK, Icons.Outlined.DarkMode, "Dark"),
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 4.dp, end = 4.dp, top = 2.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        themeOptions.forEach { (mode, icon, label) ->
            val isSelected = themeMode == mode
            val rowBg by animateColorAsState(
                targetValue = if (isSelected) selectedPillColor else Color.Transparent,
                animationSpec = ZenoMotion.glideTween(260),
                label = "themeRowBg_${mode.key}",
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(rowBg)
                    .clickable { onSelectTheme(mode) }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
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
                        tint = if (isSelected) colorScheme.onSurface else colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
                        ),
                        color = if (isSelected) colorScheme.onSurface else colorScheme.onSurfaceVariant,
                    )
                }

                if (isSelected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Selected theme",
                        tint = colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }

        HorizontalDivider(
            color = dividerColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
        )

        Text(
            text = "Color theme",
            style = MaterialTheme.typography.labelMedium,
            color = colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
        )

        Spacer(modifier = Modifier.height(4.dp))

        val isCustomColor = accentColorArgb != null && ZenoAccentPresets.none { it.argb == accentColorArgb }
        val rainbowBrush = remember {
            Brush.sweepGradient(
                listOf(
                    Color(0xFFFF5E5E),
                    Color(0xFFFFC247),
                    Color(0xFF5BD47A),
                    Color(0xFF47B5FF),
                    Color(0xFF9F6BFF),
                    Color(0xFFFF5EAB),
                    Color(0xFFFF5E5E),
                ),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ZenoAccentPresets.forEach { preset ->
                val isSelected = accentColorArgb == preset.argb
                val checkTint = if (preset.swatchColor.luminance() > 0.50f) Color(0xFF1C1B19) else Color(0xFFFAF9F4)
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .then(
                            if (isSelected) {
                                Modifier.border(1.5.dp, colorScheme.onSurface.copy(alpha = 0.72f), CircleShape)
                            } else {
                                Modifier
                            },
                        )
                        .padding(if (isSelected) 2.5.dp else 0.dp)
                        .clip(CircleShape)
                        .background(preset.swatchColor)
                        .clickable { onSelectAccentColor(preset.argb) }
                        .semantics { contentDescription = "Color theme ${preset.name}" },
                    contentAlignment = Alignment.Center,
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = checkTint,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }
            }

            // Custom rainbow spectrum accent trigger (matches Samsung Notes pastel luminous wheel)
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .then(
                        if (isCustomColor || showCustomPicker) {
                            Modifier.border(1.5.dp, colorScheme.onSurface.copy(alpha = 0.72f), CircleShape)
                        } else {
                            Modifier
                        },
                    )
                    .padding(if (isCustomColor || showCustomPicker) 2.5.dp else 0.dp),
                contentAlignment = Alignment.Center,
            ) {
                RainbowColorWheelSwatch(
                    size = if (isCustomColor || showCustomPicker) 23.dp else 28.dp,
                    onClick = onToggleCustomPicker,
                    contentDescription = "Custom color theme",
                )
                if (isCustomColor) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = Color(0xFF1C1B19),
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun MenuSubActionRow(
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
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun AccountHeaderRow(
    authUser: AuthUser?,
    isSigningIn: Boolean,
    isDark: Boolean,
    onSignInWithGoogle: () -> Unit,
    onSignOut: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme

    if (authUser != null) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = colorScheme.surfaceContainer.copy(alpha = if (isDark) 0.72f else 0.78f),
            border = BorderStroke(0.75.dp, colorScheme.outlineVariant.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                UserAvatarCircle(
                    user = authUser,
                    size = 40.dp,
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    Text(
                        text = authUser.resolvedName,
                        style = MaterialTheme.typography.labelLarge,
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!authUser.email.isNullOrBlank()) {
                        Text(
                            text = authUser.email,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onSignOut)
                        .semantics { contentDescription = "Sign out" },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        tint = colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    } else {
        Surface(
            onClick = { if (!isSigningIn) onSignInWithGoogle() },
            shape = RoundedCornerShape(16.dp),
            color = colorScheme.surfaceContainer,
            border = BorderStroke(0.75.dp, colorScheme.outlineVariant.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = "Sign in with Google" },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(
                            if (isDark) colorScheme.surfaceContainerHighest
                            else colorScheme.surfaceContainerLowest,
                        )
                        .border(0.75.dp, colorScheme.outlineVariant.copy(alpha = 0.45f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_google_g),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    Text(
                        text = "Sign in with Google",
                        style = MaterialTheme.typography.labelLarge,
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Sync notes across devices",
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (isSigningIn) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = colorScheme.primary,
                    )
                }
            }
        }
    }
}

internal const val EMPTY_TRASH_CARD_DURATION_MS = 175
internal const val EMPTY_TRASH_NOMINAL_STAGGER_MS = 40
internal const val EMPTY_TRASH_MAX_TOTAL_DURATION_MS = 315
internal const val EMPTY_TRASH_EXIT_SCALE = 0.92f
internal val EMPTY_TRASH_EXIT_SHIFT_DP = 12.dp
internal const val EMPTY_TRASH_REVEAL_DURATION_MS = 200
private val EmptyTrashExitEasing = LinearOutSlowInEasing

internal data class EmptyTrashCascadePlan(
    val cardDelaysMs: Map<String, Float>,
    val cardDurationMs: Float,
    val totalDurationMs: Int,
)

internal fun buildEmptyTrashCascadePlan(
    visibleNoteIds: List<String>,
    cardDurationMs: Int = EMPTY_TRASH_CARD_DURATION_MS,
    nominalStaggerMs: Int = EMPTY_TRASH_NOMINAL_STAGGER_MS,
    maxTotalDurationMs: Int = EMPTY_TRASH_MAX_TOTAL_DURATION_MS,
): EmptyTrashCascadePlan {
    val ids = visibleNoteIds.distinct()
    val safeCardDurationMs = cardDurationMs.coerceAtLeast(1)
    val safeMaxTotalMs = maxTotalDurationMs.coerceAtLeast(safeCardDurationMs)
    val durationFloat = safeCardDurationMs.toFloat()
    if (ids.isEmpty()) {
        return EmptyTrashCascadePlan(
            cardDelaysMs = emptyMap(),
            cardDurationMs = durationFloat,
            totalDurationMs = safeCardDurationMs,
        )
    }
    val maxSpreadMs = (safeMaxTotalMs - safeCardDurationMs).coerceAtLeast(0).toFloat()
    val effectiveStaggerMs = if (ids.size <= 1) {
        0f
    } else {
        minOf(nominalStaggerMs.coerceAtLeast(0).toFloat(), maxSpreadMs / (ids.size - 1))
    }
    val delays = LinkedHashMap<String, Float>(ids.size)
    var lastDelay = 0f
    ids.forEachIndexed { index, id ->
        val delay = if (index == 0) 0f else (index * effectiveStaggerMs).coerceAtMost(maxSpreadMs)
        delays[id] = delay
        lastDelay = delay
    }
    val totalMs = ceil(lastDelay + durationFloat).toInt()
        .coerceIn(safeCardDurationMs, safeMaxTotalMs)
    return EmptyTrashCascadePlan(
        cardDelaysMs = delays,
        cardDurationMs = durationFloat,
        totalDurationMs = totalMs,
    )
}

internal fun computeEmptyTrashCardProgress(
    plan: EmptyTrashCascadePlan,
    noteId: String,
    elapsedMs: Float,
): Float {
    val startDelay = plan.cardDelaysMs[noteId] ?: return 1f
    if (plan.cardDurationMs <= 0f) return 1f
    return ((elapsedMs - startDelay) / plan.cardDurationMs).coerceIn(0f, 1f)
}

/**
 * Full-screen gliding Trash overlay for reviewing, restoring, or permanently deleting trashed notes.
 */
@Composable
fun TrashOverlay(
    visible: Boolean,
    trashedNotes: List<NoteEntity>,
    onClose: () -> Unit,
    onRestoreNote: (NoteEntity) -> Unit,
    onPermanentlyDeleteNote: (String) -> Unit,
    onEmptyTrash: () -> Unit,
    modifier: Modifier = Modifier,
    nowMillis: Long = System.currentTimeMillis(),
) {
    val isDark = LocalIsDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val cardShadow = if (isDark) Color.Black.copy(alpha = 0.44f) else Color(0xFF23201D).copy(alpha = 0.10f)
    val density = LocalDensity.current
    val exitShiftPx = with(density) { EMPTY_TRASH_EXIT_SHIFT_DP.toPx() }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val latestOnEmptyTrash by rememberUpdatedState(onEmptyTrash)

    var pendingDeleteNoteId by remember { mutableStateOf<String?>(null) }
    var deletingNoteIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showEmptyConfirmDialog by remember { mutableStateOf(false) }
    var emptyCascadePlan by remember { mutableStateOf<EmptyTrashCascadePlan?>(null) }
    var emptyTrashDeleteDispatched by remember { mutableStateOf(false) }
    var emptyTrashJob by remember { mutableStateOf<Job?>(null) }
    val emptyCascadeElapsedMs = remember { Animatable(0f) }
    val isEmptyingTrash = emptyCascadePlan != null

    // Reset transient confirmation states when Trash closes or armed note disappears
    LaunchedEffect(visible) {
        if (!visible) {
            pendingDeleteNoteId = null
            showEmptyConfirmDialog = false
        }
    }
    LaunchedEffect(pendingDeleteNoteId) {
        if (pendingDeleteNoteId != null) {
            delay(2_800L)
            pendingDeleteNoteId = null
        }
    }
    LaunchedEffect(trashedNotes) {
        val liveIds = trashedNotes.mapTo(HashSet()) { it.id }
        if (deletingNoteIds.isNotEmpty()) {
            deletingNoteIds = deletingNoteIds.filterTo(HashSet()) { it in liveIds }
        }
        val armedId = pendingDeleteNoteId
        if (armedId != null && armedId !in liveIds) {
            pendingDeleteNoteId = null
        }
        if (trashedNotes.isEmpty()) {
            showEmptyConfirmDialog = false
        }
    }
    // Keep cards hidden after cascade completes until Room emits the empty Trash list
    LaunchedEffect(emptyCascadePlan, emptyTrashDeleteDispatched, trashedNotes.isEmpty(), visible) {
        val plan = emptyCascadePlan ?: return@LaunchedEffect
        if (trashedNotes.isEmpty()) {
            emptyCascadePlan = null
            emptyTrashDeleteDispatched = false
            emptyCascadeElapsedMs.snapTo(0f)
        } else if (emptyTrashDeleteDispatched) {
            if (!visible) {
                emptyCascadePlan = null
                emptyTrashDeleteDispatched = false
                emptyCascadeElapsedMs.snapTo(0f)
            } else {
                delay(1_500L)
                if (emptyCascadePlan === plan) {
                    emptyCascadePlan = null
                    emptyTrashDeleteDispatched = false
                    emptyCascadeElapsedMs.snapTo(0f)
                }
            }
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(
            animationSpec = ZenoMotion.glideTween(ZenoMotion.DURATION_SCREEN_ENTER),
            initialOffsetY = { (it * 0.08f).toInt() },
        ) + fadeIn(ZenoMotion.glideTween(320)),
        exit = slideOutVertically(
            animationSpec = ZenoMotion.glideExitTween(ZenoMotion.DURATION_SCREEN_EXIT),
            targetOffsetY = { (it * 0.08f).toInt() },
        ) + fadeOut(ZenoMotion.glideExitTween(220)),
        modifier = modifier.fillMaxSize(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colorScheme.surface)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {
                    if (pendingDeleteNoteId != null) {
                        pendingDeleteNoteId = null
                    }
                }
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        onClick = {
                            pendingDeleteNoteId = null
                            onClose()
                        },
                        shape = CircleShape,
                        color = colorScheme.surfaceContainer,
                        modifier = Modifier
                            .size(40.dp)
                            .shadow(
                                elevation = 4.dp,
                                shape = CircleShape,
                                ambientColor = cardShadow,
                                spotColor = cardShadow,
                            )
                            .semantics { contentDescription = "Close trash" },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = null,
                                tint = colorScheme.onSurface,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    Column {
                        Text(
                            text = "Trash",
                            style = MaterialTheme.typography.headlineMedium,
                            color = colorScheme.onSurface,
                        )
                        Text(
                            text = if (trashedNotes.size == 1) "1 deleted note" else "${trashedNotes.size} deleted notes",
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = trashedNotes.isNotEmpty() && !isEmptyingTrash,
                    enter = fadeIn(tween(durationMillis = 180, easing = LinearOutSlowInEasing)),
                    exit = fadeOut(tween(durationMillis = 150, easing = LinearOutSlowInEasing)),
                ) {
                    TextButton(
                        enabled = !isEmptyingTrash,
                        onClick = {
                            if (isEmptyingTrash) return@TextButton
                            pendingDeleteNoteId = null
                            showEmptyConfirmDialog = true
                        },
                    ) {
                        Text(
                            text = "Empty",
                            style = MaterialTheme.typography.labelLarge,
                            color = colorScheme.error,
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                if (trashedNotes.isNotEmpty()) {
                    LazyColumn(
                        state = listState,
                        userScrollEnabled = !isEmptyingTrash,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 6.dp, bottom = 10.dp),
                    ) {
                        items(trashedNotes, key = { it.id }) { note ->
                            val cardShape = RoundedCornerShape(18.dp)
                            val isDeleting = note.id in deletingNoteIds
                            val isConfirming = pendingDeleteNoteId == note.id || isDeleting
                            val cardInteractionsEnabled = !isDeleting && !isEmptyingTrash
                            val cardScale by animateFloatAsState(
                                targetValue = if (isDeleting) 0.96f else 1f,
                                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                                label = "trashCardDeleteScale",
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateItem(
                                        fadeInSpec = tween(200),
                                        fadeOutSpec = tween(200),
                                        placementSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                    ),
                            ) {
                                androidx.compose.animation.AnimatedVisibility(
                                    visible = !isDeleting,
                                    enter = fadeIn(tween(200)),
                                    exit = fadeOut(tween(180)) + shrinkVertically(
                                        animationSpec = tween(240),
                                        shrinkTowards = Alignment.Top,
                                    ),
                                ) {
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 10.dp)
                                            .graphicsLayer {
                                                val plan = emptyCascadePlan
                                                if (plan != null) {
                                                    val rawProgress = computeEmptyTrashCardProgress(
                                                        plan = plan,
                                                        noteId = note.id,
                                                        elapsedMs = emptyCascadeElapsedMs.value,
                                                    )
                                                    val eased = EmptyTrashExitEasing.transform(rawProgress)
                                                    val cascadeScale = 1f - ((1f - EMPTY_TRASH_EXIT_SCALE) * eased)
                                                    alpha = (1f - eased).coerceIn(0f, 1f)
                                                    scaleX = cardScale * cascadeScale
                                                    scaleY = cardScale * cascadeScale
                                                    translationY = -exitShiftPx * eased
                                                    transformOrigin = TransformOrigin(0.5f, 0.35f)
                                                } else {
                                                    scaleX = cardScale
                                                    scaleY = cardScale
                                                    transformOrigin = TransformOrigin(0.5f, 0.35f)
                                                }
                                            }
                                            .shadow(
                                                elevation = 5.dp,
                                                shape = cardShape,
                                                ambientColor = cardShadow,
                                                spotColor = cardShadow,
                                            )
                                            .clickable(
                                                enabled = !isEmptyingTrash,
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null,
                                            ) {
                                                if (pendingDeleteNoteId != null) {
                                                    pendingDeleteNoteId = null
                                                }
                                            },
                                        shape = cardShape,
                                        color = if (isDark) colorScheme.surfaceContainer else colorScheme.surfaceContainerLowest,
                                        border = BorderStroke(0.75.dp, colorScheme.outlineVariant.copy(alpha = 0.4f)),
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 14.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Text(
                                                text = note.title.ifBlank { "Untitled note" },
                                                style = MaterialTheme.typography.titleMedium,
                                                color = colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (note.content.isNotBlank()) {
                                                val rawPreview = note.content.trim()
                                                var adjustedPreview by remember(rawPreview) { mutableStateOf<String?>(null) }
                                                Text(
                                                    text = adjustedPreview ?: rawPreview,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = colorScheme.onSurfaceVariant,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                    onTextLayout = { layout ->
                                                        if (adjustedPreview == null && layout.hasVisualOverflow && layout.lineCount > 0) {
                                                            val lastLine = layout.lineCount - 1
                                                            val rawEnd = layout.getLineEnd(lastLine, visibleEnd = true)
                                                            if (rawEnd < rawPreview.length) {
                                                                val cutIndex = NoteFormatters.trimTrailingPeriodBeforeEllipsis(rawPreview, rawEnd)
                                                                if (cutIndex >= 0) {
                                                                    adjustedPreview = rawPreview.substring(0, cutIndex) + "\u2026"
                                                                }
                                                            }
                                                        }
                                                    },
                                                )
                                            }
                                            Text(
                                                text = NoteFormatters.formatDeletedRelativeTime(
                                                    timestampMillis = note.deletedAt ?: note.updatedAt,
                                                    nowMillis = nowMillis,
                                                ),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colorScheme.outline,
                                            )

                                            Spacer(modifier = Modifier.height(6.dp))

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Surface(
                                                    onClick = {
                                                        if (!cardInteractionsEnabled) return@Surface
                                                        pendingDeleteNoteId = null
                                                        onRestoreNote(note)
                                                    },
                                                    enabled = cardInteractionsEnabled,
                                                    shape = CircleShape,
                                                    color = colorScheme.secondaryContainer.copy(alpha = if (isDark) 0.78f else 0.72f),
                                                    contentColor = colorScheme.onSecondaryContainer,
                                                    modifier = Modifier.semantics { contentDescription = "Restore" },
                                                ) {
                                                    Text(
                                                        text = "Restore",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                                    )
                                                }

                                                TrashDeleteConfirmButton(
                                                    isConfirming = isConfirming,
                                                    enabled = cardInteractionsEnabled,
                                                    onClick = {
                                                        if (!cardInteractionsEnabled) return@TrashDeleteConfirmButton
                                                        if (pendingDeleteNoteId == note.id) {
                                                            pendingDeleteNoteId = null
                                                            deletingNoteIds = deletingNoteIds + note.id
                                                            scope.launch {
                                                                delay(240L)
                                                                onPermanentlyDeleteNote(note.id)
                                                                delay(1_500L)
                                                                if (note.id in deletingNoteIds) {
                                                                    deletingNoteIds = deletingNoteIds - note.id
                                                                }
                                                            }
                                                        } else {
                                                            pendingDeleteNoteId = note.id
                                                        }
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (isEmptyingTrash) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(Unit) {
                                    awaitEachGesture {
                                        awaitFirstDown(requireUnconsumed = false)
                                        do {
                                            val event = awaitPointerEvent()
                                            event.changes.forEach { it.consume() }
                                        } while (event.changes.any { it.pressed })
                                    }
                                },
                        )
                    }
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = trashedNotes.isEmpty(),
                    enter = fadeIn(
                        animationSpec = tween(
                            durationMillis = EMPTY_TRASH_REVEAL_DURATION_MS,
                            easing = LinearOutSlowInEasing,
                        ),
                    ),
                    exit = fadeOut(
                        animationSpec = tween(
                            durationMillis = 120,
                            easing = LinearOutSlowInEasing,
                        ),
                    ),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = null,
                                tint = colorScheme.outline,
                                modifier = Modifier.size(36.dp),
                            )
                            Text(
                                text = "Trash is empty",
                                style = MaterialTheme.typography.titleLarge,
                                color = colorScheme.onSurface,
                            )
                            Text(
                                text = "Deleted notes appear here so you can restore them anytime.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }

    if (visible && showEmptyConfirmDialog && !isEmptyingTrash) {
        val count = trashedNotes.size
        ZenoConfirmDialog(
            icon = Icons.Outlined.DeleteOutline,
            title = "Empty Trash?",
            message = buildAnnotatedString {
                append("Are you sure you want to permanently delete ")
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = colorScheme.onSurface)) {
                    append(if (count == 1) "1 note" else "$count notes")
                }
                append("? This cannot be undone.")
            },
            confirmText = if (count == 1) "Delete" else "Delete all",
            dismissText = "Cancel",
            isDestructive = true,
            onDismiss = { showEmptyConfirmDialog = false },
            onConfirm = {
                if (isEmptyingTrash || trashedNotes.isEmpty()) {
                    showEmptyConfirmDialog = false
                    return@ZenoConfirmDialog
                }
                showEmptyConfirmDialog = false
                pendingDeleteNoteId = null

                val visibleKeys = listState.layoutInfo.visibleItemsInfo
                    .sortedBy { it.offset }
                    .mapNotNull { it.key as? String }
                val activeVisibleKeys = visibleKeys
                    .filterNot { it in deletingNoteIds }
                    .ifEmpty { visibleKeys }
                    .ifEmpty { trashedNotes.take(6).map { it.id } }

                val plan = buildEmptyTrashCascadePlan(activeVisibleKeys)
                emptyCascadePlan = plan
                emptyTrashDeleteDispatched = false
                emptyTrashJob?.cancel()
                emptyTrashJob = scope.launch {
                    try {
                        emptyCascadeElapsedMs.snapTo(0f)
                        // Let the confirmation Dialog window finish tearing down so the first
                        // visible card's staggered exit is never obscured behind the dialog.
                        withFrameNanos { }
                        emptyCascadeElapsedMs.animateTo(
                            targetValue = plan.totalDurationMs.toFloat(),
                            animationSpec = tween(
                                durationMillis = plan.totalDurationMs,
                                easing = LinearEasing,
                            ),
                        )
                    } finally {
                        if (!emptyTrashDeleteDispatched) {
                            emptyTrashDeleteDispatched = true
                            latestOnEmptyTrash()
                        }
                    }
                }
            },
        )
    }
}

@Composable
private fun TrashDeleteConfirmButton(
    isConfirming: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val coralPillColor = Color(0xFFE57373)
    val idleTextColor = if (isDark) Color(0xFFE57373) else Color(0xFFC9554E)
    val confirmTextColor = Color(0xFF1A1414)

    val transition = updateTransition(
        targetState = isConfirming,
        label = "trashDeleteConfirmTransition",
    )
    val pillBg by transition.animateColor(
        transitionSpec = { tween(durationMillis = 200, easing = FastOutSlowInEasing) },
        label = "trashDeletePillBg",
    ) { confirming ->
        if (confirming) coralPillColor else coralPillColor.copy(alpha = 0f)
    }
    val textColor by transition.animateColor(
        transitionSpec = { tween(durationMillis = 200, easing = FastOutSlowInEasing) },
        label = "trashDeleteTextColor",
    ) { confirming ->
        if (confirming) confirmTextColor else idleTextColor
    }
    val idleLabelAlpha by transition.animateFloat(
        transitionSpec = { tween(durationMillis = 200, easing = FastOutSlowInEasing) },
        label = "trashDeleteIdleLabelAlpha",
    ) { confirming ->
        if (confirming) 0f else 1f
    }
    val confirmLabelAlpha by transition.animateFloat(
        transitionSpec = { tween(durationMillis = 200, easing = FastOutSlowInEasing) },
        label = "trashDeleteConfirmLabelAlpha",
    ) { confirming ->
        if (confirming) 1f else 0f
    }
    val pillScale by transition.animateFloat(
        transitionSpec = { tween(durationMillis = 200, easing = FastOutSlowInEasing) },
        label = "trashDeletePillScale",
    ) { confirming ->
        if (confirming) 1.025f else 1f
    }

    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = pillBg,
        contentColor = textColor,
        modifier = modifier
            .graphicsLayer {
                scaleX = pillScale
                scaleY = pillScale
            }
            .semantics {
                contentDescription = if (isConfirming) "Confirm delete" else "Delete forever"
            },
    ) {
        Box(
            modifier = Modifier
                .widthIn(min = 128.dp)
                .padding(horizontal = 14.dp, vertical = 7.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Delete forever",
                style = MaterialTheme.typography.labelMedium,
                color = textColor,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .graphicsLayer { alpha = idleLabelAlpha }
                    .then(if (isConfirming) Modifier.clearAndSetSemantics {} else Modifier),
            )
            Text(
                text = "Confirm delete",
                style = MaterialTheme.typography.labelMedium,
                color = textColor,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .graphicsLayer { alpha = confirmLabelAlpha }
                    .then(if (!isConfirming) Modifier.clearAndSetSemantics {} else Modifier),
            )
        }
    }
}
