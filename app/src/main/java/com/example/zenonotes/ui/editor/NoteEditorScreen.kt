package com.example.zenonotes.ui.editor

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.zenonotes.data.preferences.ThemeMode
import com.example.zenonotes.ui.components.ScrollEdgeFade
import com.example.zenonotes.ui.theme.LocalIsDarkTheme
import com.example.zenonotes.ui.theme.NotePaperTone
import com.example.zenonotes.ui.util.NoteFormatters
import com.example.zenonotes.ui.viewmodel.EditorUiState
import kotlinx.coroutines.delay

@Composable
fun NoteEditorScreen(
    uiState: EditorUiState,
    themeMode: ThemeMode,
    onTitleChange: (String) -> Unit,
    onContentChange: (String) -> Unit,
    onColorSelect: (String) -> Unit,
    onThemeSelect: (ThemeMode) -> Unit,
    onTogglePin: () -> Unit,
    onDeleteNote: () -> Unit,
    onSaveImmediately: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val paperTone = NotePaperTone.fromKey(uiState.colorKey)
    val animatedBackground by animateColorAsState(
        targetValue = paperTone.editorColor(isDark),
        animationSpec = tween(durationMillis = 200),
        label = "editorPaperBackground",
    )

    var showAppearanceSheet by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val titleFocusRequester = remember { FocusRequester() }
    val bodyFocusRequester = remember { FocusRequester() }
    val scrollState = rememberScrollState()

    // Auto-save whenever the app pauses/backgrounds
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                onSaveImmediately()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Gently focus title on a brand-new empty note
    LaunchedEffect(uiState.isLoaded, uiState.noteId) {
        if (uiState.isLoaded && uiState.isNewNote && uiState.isBlankNote) {
            delay(160L)
            runCatching { titleFocusRequester.requestFocus() }
        }
    }

    // Layered BackHandler
    BackHandler {
        when {
            showDeleteDialog -> showDeleteDialog = false
            showAppearanceSheet -> showAppearanceSheet = false
            else -> onBack()
        }
    }

    val wordCount = NoteFormatters.countWords(uiState.title, uiState.content)
    val editedLabel = NoteFormatters.formatRelativeTime(uiState.updatedAt)
    val statusText = when {
        uiState.isSaving -> "Saving"
        uiState.hasPersistedOnce -> "Saved"
        else -> "Draft"
    }

    val statusTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val editorTopBarClearance = 74.dp

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(animatedBackground),
    ) {
        // Scrollable Editorial Writing Surface — flows smoothly behind top & bottom edge fades
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(scrollState)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {
                    runCatching { bodyFocusRequester.requestFocus() }
                }
                .padding(
                    start = 24.dp,
                    end = 24.dp,
                    top = statusTopPadding + editorTopBarClearance,
                    bottom = navBottomPadding + 72.dp,
                ),
        ) {
            // Metadata row (Spline Sans Mono, tabular-nums)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "$editedLabel  ·  ${NoteFormatters.formatVerboseWordCount(wordCount)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.outline,
                )
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (uiState.isSaving) colorScheme.primary else colorScheme.outline,
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Title input (Newsreader headlineLarge)
            Box(modifier = Modifier.fillMaxWidth()) {
                if (uiState.title.isEmpty()) {
                    Text(
                        text = "Title",
                        style = MaterialTheme.typography.headlineLarge,
                        color = colorScheme.outline.copy(alpha = 0.65f),
                    )
                }
                BasicTextField(
                    value = uiState.title,
                    onValueChange = { incoming ->
                        if (incoming.contains('\n')) {
                            val parts = incoming.split('\n', limit = 2)
                            onTitleChange(parts[0])
                            val overflow = parts.getOrNull(1).orEmpty()
                            if (overflow.isNotEmpty()) {
                                val nextBody = if (uiState.content.isEmpty()) overflow else "$overflow\n${uiState.content}"
                                onContentChange(nextBody)
                            }
                            runCatching { bodyFocusRequester.requestFocus() }
                        } else {
                            onTitleChange(incoming)
                        }
                    },
                    textStyle = MaterialTheme.typography.headlineLarge.copy(color = colorScheme.onSurface),
                    cursorBrush = SolidColor(colorScheme.primary),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Next,
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { runCatching { bodyFocusRequester.requestFocus() } },
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(titleFocusRequester)
                        .semantics { contentDescription = "Note title" },
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Body input (Lato bodyLarge)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 360.dp),
            ) {
                if (uiState.content.isEmpty()) {
                    Text(
                        text = "Start writing...",
                        style = MaterialTheme.typography.bodyLarge,
                        color = colorScheme.outline.copy(alpha = 0.65f),
                    )
                }
                BasicTextField(
                    value = uiState.content,
                    onValueChange = onContentChange,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = colorScheme.onSurface),
                    cursorBrush = SolidColor(colorScheme.primary),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 360.dp)
                        .focusRequester(bodyFocusRequester)
                        .semantics { contentDescription = "Note body" },
                )
            }

            Spacer(modifier = Modifier.height(32.dp))
        }

        // Translucent top fading background + floating editor top bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .background(ScrollEdgeFade.topBrush(animatedBackground))
                .statusBarsPadding()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 36.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                EditorCircleAction(
                    onClick = onBack,
                    contentDescription = "Back to notes",
                    containerColor = colorScheme.surfaceContainer.copy(alpha = 0.88f),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = null,
                        tint = colorScheme.onSurface,
                        modifier = Modifier.size(20.dp),
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    EditorCircleAction(
                        onClick = onTogglePin,
                        contentDescription = if (uiState.isPinned) "Unpin note" else "Pin note",
                        containerColor = if (uiState.isPinned) {
                            colorScheme.primary
                        } else {
                            colorScheme.surfaceContainer.copy(alpha = 0.88f)
                        },
                    ) {
                        Icon(
                            imageVector = if (uiState.isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                            contentDescription = null,
                            tint = if (uiState.isPinned) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp),
                        )
                    }

                    EditorCircleAction(
                        onClick = { showAppearanceSheet = !showAppearanceSheet },
                        contentDescription = "Note color and theme",
                        containerColor = if (showAppearanceSheet) {
                            colorScheme.secondaryContainer
                        } else {
                            colorScheme.surfaceContainer.copy(alpha = 0.88f)
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = null,
                            tint = if (showAppearanceSheet) colorScheme.onSecondaryContainer else colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp),
                        )
                    }

                    EditorCircleAction(
                        onClick = { showDeleteDialog = true },
                        contentDescription = "Delete note",
                        containerColor = colorScheme.surfaceContainer.copy(alpha = 0.88f),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = null,
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }

        // Collapsible Paper Color & Theme Switcher Strip anchored cleanly below the top bar
        AnimatedVisibility(
            visible = showAppearanceSheet,
            enter = expandVertically(tween(180)) + fadeIn(tween(150)),
            exit = shrinkVertically(tween(150)) + fadeOut(tween(120)),
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(start = 16.dp, end = 16.dp, top = 62.dp),
        ) {
            AppearancePanel(
                selectedColorKey = uiState.colorKey,
                selectedThemeMode = themeMode,
                isDark = isDark,
                onColorSelect = onColorSelect,
                onThemeSelect = onThemeSelect,
            )
        }

        // Translucent bottom fading background above nav bar / keyboard
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .imePadding()
                .background(ScrollEdgeFade.bottomBrush(animatedBackground))
                .windowInsetsPadding(WindowInsets.navigationBars.exclude(WindowInsets.ime))
                .height(52.dp),
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = if (isDark) colorScheme.surfaceContainerHigh else colorScheme.surfaceContainerLowest,
            title = {
                Text(
                    text = "Delete note?",
                    style = MaterialTheme.typography.headlineMedium,
                )
            },
            text = {
                Text(
                    text = "This permanently removes this note from your device.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteNote()
                    },
                ) {
                    Text(
                        text = "Delete",
                        color = colorScheme.error,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(
                        text = "Cancel",
                        color = colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            },
        )
    }
}

@Composable
private fun AppearancePanel(
    selectedColorKey: String,
    selectedThemeMode: ThemeMode,
    isDark: Boolean,
    onColorSelect: (String) -> Unit,
    onThemeSelect: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val panelSurface = if (isDark) colorScheme.surfaceContainerHigh else colorScheme.surfaceContainerLowest
    val panelShadow = if (isDark) Color.Black.copy(alpha = 0.50f) else Color(0xFF23201D).copy(alpha = 0.14f)
    val panelShape = RoundedCornerShape(16.dp)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 10.dp,
                shape = panelShape,
                ambientColor = panelShadow,
                spotColor = panelShadow,
            ),
        shape = panelShape,
        color = panelSurface,
        border = BorderStroke(0.5.dp, colorScheme.outlineVariant.copy(alpha = 0.45f)),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "Paper tone",
                style = MaterialTheme.typography.labelMedium,
                color = colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NotePaperTone.entries.forEach { tone ->
                    val isSelected = tone.key == selectedColorKey
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onColorSelect(tone.key) }
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(tone.swatchColor(isDark))
                                .border(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) colorScheme.primary else colorScheme.outlineVariant,
                                    shape = CircleShape,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "${tone.label} selected",
                                    tint = colorScheme.onSurface,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                        Text(
                            text = tone.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) colorScheme.onSurface else colorScheme.outline,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.35f))
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Theme",
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.onSurfaceVariant,
                )

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(colorScheme.surfaceContainer)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    ThemeMode.entries.forEach { mode ->
                        val active = mode == selectedThemeMode
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) colorScheme.primary else Color.Transparent)
                                .clickable { onThemeSelect(mode) }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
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
            }
        }
    }
}

@Composable
private fun EditorCircleAction(
    onClick: () -> Unit,
    contentDescription: String,
    containerColor: Color,
    content: @Composable () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .size(40.dp)
            .semantics { this.contentDescription = contentDescription },
        shape = CircleShape,
        color = containerColor,
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}
