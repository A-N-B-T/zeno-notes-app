package com.example.zenonotes.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import coil3.compose.SubcomposeAsyncImage
import com.example.zenonotes.R
import com.example.zenonotes.data.auth.AuthUser
import com.example.zenonotes.data.preferences.NoteSortMode
import com.example.zenonotes.data.preferences.ThemeMode
import com.example.zenonotes.data.sync.SyncUiState
import com.example.zenonotes.ui.theme.LocalIsDarkTheme
import com.example.zenonotes.ui.util.NoteFormatters
import kotlinx.coroutines.delay

@Composable
fun UserAvatarCircle(
    user: AuthUser,
    size: Dp,
    modifier: Modifier = Modifier,
    borderWidth: Dp = 1.dp,
) {
    val colorScheme = MaterialTheme.colorScheme
    val borderColor = colorScheme.outlineVariant.copy(alpha = 0.55f)

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(colorScheme.secondaryContainer)
            .border(borderWidth, borderColor, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (!user.photoUrl.isNullOrBlank()) {
            SubcomposeAsyncImage(
                model = user.photoUrl,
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

@Composable
fun SettingsBubbleMenu(
    expanded: Boolean,
    authUser: AuthUser?,
    isSigningIn: Boolean,
    syncState: SyncUiState,
    sortMode: NoteSortMode,
    sortAscending: Boolean,
    themeMode: ThemeMode,
    onDismiss: () -> Unit,
    onSignInWithGoogle: () -> Unit,
    onSignOut: () -> Unit,
    onSyncNow: () -> Unit,
    onToggleAutoSync: (Boolean) -> Unit,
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
    val scrollState = rememberScrollState()

    var syncAccordionExpanded by remember { mutableStateOf(true) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(expanded, syncState.lastSyncedAt) {
        nowMillis = System.currentTimeMillis()
        while (true) {
            delay(30_000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    Popup(
        alignment = Alignment.TopEnd,
        offset = anchorOffset,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true),
    ) {
        Surface(
            modifier = Modifier
                .width(280.dp)
                .heightIn(max = 640.dp)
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
            Column(
                modifier = Modifier
                    .verticalScroll(scrollState)
                    .padding(14.dp),
            ) {
                // 1. Top Account Header Row
                AccountHeaderRow(
                    authUser = authUser,
                    isSigningIn = isSigningIn,
                    isDark = isDark,
                    onSignInWithGoogle = onSignInWithGoogle,
                    onSignOut = onSignOut,
                )

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.35f))
                Spacer(modifier = Modifier.height(8.dp))

                // 2. Animated Sync Accordion directly below Account row
                SyncAccordionSection(
                    expanded = syncAccordionExpanded,
                    isSignedIn = authUser != null,
                    syncState = syncState,
                    nowMillis = nowMillis,
                    onToggleExpand = { syncAccordionExpanded = !syncAccordionExpanded },
                    onSyncNow = {
                        if (authUser == null) {
                            onSignInWithGoogle()
                        } else {
                            onSyncNow()
                        }
                    },
                    onToggleAutoSync = onToggleAutoSync,
                )

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.35f))
                Spacer(modifier = Modifier.height(10.dp))

                // 3. Sort by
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

                // 4. Theme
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

                // 5. Local backup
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(colorScheme.surfaceContainer.copy(alpha = 0.6f))
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            UserAvatarCircle(
                user = authUser,
                size = 38.dp,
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
                    .size(32.dp)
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
    } else {
        Surface(
            onClick = { if (!isSigningIn) onSignInWithGoogle() },
            shape = RoundedCornerShape(12.dp),
            color = colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = "Sign in with Google" },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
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

@Composable
private fun SyncAccordionSection(
    expanded: Boolean,
    isSignedIn: Boolean,
    syncState: SyncUiState,
    nowMillis: Long,
    onToggleExpand: () -> Unit,
    onSyncNow: () -> Unit,
    onToggleAutoSync: (Boolean) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "syncChevronRotation",
    )

    val statusHint = when {
        syncState.isSyncing -> "Syncing"
        !isSignedIn -> "Offline"
        syncState.lastError != null -> "Error"
        syncState.autoSyncEnabled -> "Auto"
        else -> "Manual"
    }

    val headerIcon = when {
        syncState.isSyncing -> Icons.Rounded.CloudSync
        !isSignedIn -> Icons.Rounded.CloudOff
        syncState.lastSyncedAt > 0L -> Icons.Rounded.CloudDone
        else -> Icons.Rounded.CloudQueue
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onToggleExpand)
                .padding(horizontal = 8.dp, vertical = 8.dp)
                .semantics { contentDescription = "Toggle Sync section" },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = headerIcon,
                    contentDescription = null,
                    tint = if (isSignedIn) colorScheme.primary else colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "Sync",
                    style = MaterialTheme.typography.labelLarge,
                    color = colorScheme.onSurface,
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = statusHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (syncState.lastError != null && isSignedIn) {
                        colorScheme.error
                    } else {
                        colorScheme.onSurfaceVariant
                    },
                )
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = if (expanded) "Collapse Sync" else "Expand Sync",
                    tint = colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(18.dp)
                        .graphicsLayer { rotationZ = chevronRotation },
                )
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(
                animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
            ) + fadeIn(animationSpec = tween(durationMillis = 160)),
            exit = shrinkVertically(
                animationSpec = tween(durationMillis = 170, easing = FastOutSlowInEasing),
            ) + fadeOut(animationSpec = tween(durationMillis = 130)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colorScheme.surfaceContainer.copy(alpha = 0.65f))
                    .padding(horizontal = 4.dp, vertical = 4.dp),
            ) {
                // Sync now row + Last synced subtitle
                val lastSyncedSubtitle = when {
                    syncState.isSyncing -> "Syncing changes..."
                    !isSignedIn -> "Sign in to sync"
                    syncState.lastError != null -> "Sync failed - Tap to retry"
                    syncState.lastSyncedAt > 0L ->
                        "Last synced: ${NoteFormatters.formatRelativeTime(syncState.lastSyncedAt, nowMillis)}"
                    else -> "Not synced yet"
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(9.dp))
                        .clickable(enabled = !syncState.isSyncing, onClick = onSyncNow)
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (syncState.isSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = colorScheme.primary,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Sync,
                            contentDescription = null,
                            tint = if (isSignedIn) colorScheme.primary else colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp),
                    ) {
                        Text(
                            text = "Sync now",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isSignedIn) colorScheme.onSurface else colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = lastSyncedSubtitle,
                            style = MaterialTheme.typography.labelSmall,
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

                HorizontalDivider(
                    color = colorScheme.outlineVariant.copy(alpha = 0.25f),
                    modifier = Modifier.padding(horizontal = 8.dp),
                )

                // Auto sync toggle row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(9.dp))
                        .clickable { onToggleAutoSync(!syncState.autoSyncEnabled) }
                        .padding(start = 8.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp),
                    ) {
                        Text(
                            text = "Auto sync",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurface,
                        )
                        Text(
                            text = "Keep notes updated",
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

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
    }
}
