package com.example.zenonotes.ui.editor

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import com.example.zenonotes.data.local.ChecklistOperations
import com.example.zenonotes.data.local.RichTextSpanEngine
import com.example.zenonotes.data.preferences.EditorPageViewMode
import com.example.zenonotes.ui.components.SamsungStyleColorPickerModal
import com.example.zenonotes.ui.theme.ZenoMotion
import com.example.zenonotes.ui.theme.encodeCustomNoteColorKey
import com.example.zenonotes.ui.theme.parseCustomNoteColorArgb
import com.example.zenonotes.ui.theme.resolveNoteSurfaceColors
import com.example.zenonotes.ui.util.ActiveListKind
import com.example.zenonotes.ui.util.EditorListHelper
import com.example.zenonotes.ui.util.NoteAttachmentManager
import com.example.zenonotes.ui.util.NoteBackgroundManager
import com.example.zenonotes.ui.viewmodel.EditorUiState
import kotlinx.coroutines.launch

@Stable
internal class EditorMediaLaunchers(
    val launchBackgroundPhotoPicker: () -> Unit,
    val launchInlinePhotoPicker: () -> Unit,
    val requestCameraAction: () -> Unit,
    val requestAudioAction: () -> Unit,
)

@Composable
internal fun rememberEditorMediaLaunchers(
    controller: NoteEditorController,
): EditorMediaLaunchers {
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val previousPath = controller.uiState.backgroundUri
        controller.scope.launch {
            val saved = NoteBackgroundManager.savePickedBackground(
                context = controller.context,
                noteId = controller.uiState.noteId.ifBlank { "draft" },
                sourceUri = uri,
            )
            saved.onSuccess { newPath ->
                controller.callbacks.onBackgroundChange(newPath)
                if (!previousPath.isNullOrBlank() && previousPath != newPath) {
                    NoteBackgroundManager.deleteBackgroundFileIfUnused(controller.context, previousPath)
                }
            }.onFailure {
                controller.showEditorToast("Could not load image")
            }
        }
    }

    val inlineImagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        controller.scope.launch {
            val saved = NoteAttachmentManager.savePickedImage(
                context = controller.context,
                noteId = controller.uiState.noteId.ifBlank { "draft" },
                sourceUri = uri,
            )
            saved.onSuccess { attachment ->
                controller.handleInsertInlineAttachment(attachment)
                controller.showEditorToast("Image added")
            }.onFailure {
                controller.session.pendingAttachmentInsertTarget = null
                controller.showEditorToast("Could not add image")
            }
        }
    }

    val cameraCaptureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { captured ->
        val file = controller.overlay.pendingCameraFile
        controller.overlay.pendingCameraFile = null
        if (!captured || file == null) {
            if (file != null) runCatching { file.delete() }
            return@rememberLauncherForActivityResult
        }
        controller.scope.launch {
            val saved = NoteAttachmentManager.finalizeCameraCapture(
                context = controller.context,
                noteId = controller.uiState.noteId.ifBlank { "draft" },
                tempFile = file,
            )
            saved.onSuccess { attachment ->
                controller.handleInsertInlineAttachment(attachment)
                controller.showEditorToast("Image added")
            }.onFailure {
                controller.session.pendingAttachmentInsertTarget = null
                controller.showEditorToast("Could not save camera photo")
            }
        }
    }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        controller.scope.launch {
            val saved = NoteAttachmentManager.savePickedAudio(
                context = controller.context,
                noteId = controller.uiState.noteId.ifBlank { "draft" },
                sourceUri = uri,
            )
            saved.onSuccess { attachment ->
                controller.handleInsertInlineAttachment(attachment)
                controller.showEditorToast("Audio added")
            }.onFailure {
                controller.session.pendingAttachmentInsertTarget = null
                controller.showEditorToast("Could not add audio file")
            }
        }
    }

    fun launchCameraCapture() {
        runCatching {
            val (file, uri) = NoteAttachmentManager.createCameraCaptureTarget(
                context = controller.context,
                noteId = controller.uiState.noteId.ifBlank { "draft" },
            )
            controller.overlay.pendingCameraFile = file
            cameraCaptureLauncher.launch(uri)
        }.onFailure {
            controller.overlay.pendingCameraFile = null
            controller.showEditorToast("Camera unavailable")
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            launchCameraCapture()
        } else {
            controller.showEditorToast("Camera permission is required")
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            audioPickerLauncher.launch(arrayOf("audio/*"))
        } else {
            controller.showEditorToast("Audio permission is required")
        }
    }

    return remember(controller) {
        EditorMediaLaunchers(
            launchBackgroundPhotoPicker = {
                imagePickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
            },
            launchInlinePhotoPicker = {
                inlineImagePickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
            },
            requestCameraAction = {
                if (ContextCompat.checkSelfPermission(controller.context, Manifest.permission.CAMERA) ==
                    PackageManager.PERMISSION_GRANTED
                ) {
                    launchCameraCapture()
                } else {
                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                }
            },
            requestAudioAction = {
                val perm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    Manifest.permission.READ_MEDIA_AUDIO
                } else {
                    Manifest.permission.READ_EXTERNAL_STORAGE
                }
                if (ContextCompat.checkSelfPermission(controller.context, perm) ==
                    PackageManager.PERMISSION_GRANTED
                ) {
                    audioPickerLauncher.launch(arrayOf("audio/*"))
                } else {
                    audioPermissionLauncher.launch(perm)
                }
            },
        )
    }
}

@Composable
internal fun rememberEditorFormatState(
    uiState: EditorUiState,
    controller: NoteEditorController,
): EditorFormatState {
    val session = controller.session
    val activeChecklistItem = controller.activeChecklistItem(uiState.checklistItems)
    val activeChecklistSelection = controller.activeChecklistSelection(activeChecklistItem)

    val activeRangeStyle = remember(
        activeChecklistItem,
        activeChecklistSelection,
        session.localSpans,
        session.globalBodySelection,
        session.bodyTextFieldValue.text.length,
        session.typingStyle,
    ) {
        if (activeChecklistItem != null) {
            if (!activeChecklistSelection.collapsed) {
                RichTextSpanEngine.resolveStyleAt(
                    spans = activeChecklistItem.spans,
                    selectionStart = activeChecklistSelection.start,
                    selectionEnd = activeChecklistSelection.end,
                    textLength = activeChecklistItem.text.length,
                )
            } else {
                session.typingStyle
            }
        } else if (!session.globalBodySelection.collapsed) {
            RichTextSpanEngine.resolveStyleAt(
                spans = session.localSpans,
                selectionStart = session.globalBodySelection.start,
                selectionEnd = session.globalBodySelection.end,
                textLength = session.bodyTextFieldValue.text.length,
            )
        } else {
            session.typingStyle
        }
    }

    val activeListKind = remember(
        session.bodyTextFieldValue.text,
        session.globalBodySelection,
        uiState.checklistItems.isEmpty(),
        session.isBodyFocused,
    ) {
        if (uiState.checklistItems.isEmpty() || session.isBodyFocused) {
            EditorListHelper.detectActiveListKind(session.bodyTextFieldValue.text, session.globalBodySelection.end)
        } else {
            ActiveListKind.NONE
        }
    }

    return remember(activeRangeStyle, activeListKind, session.fontSizeSp, session.textAlign) {
        EditorFormatState(
            isBold = activeRangeStyle.bold,
            isItalic = activeRangeStyle.italic,
            isUnderline = activeRangeStyle.underline,
            isBulletListActive = activeListKind == ActiveListKind.BULLET,
            isNumberedListActive = activeListKind == ActiveListKind.NUMBERED,
            fontSizeSp = activeRangeStyle.fontSizeSp ?: session.fontSizeSp,
            textColor = activeRangeStyle.textColorArgb?.let { Color(it.toInt()) },
            highlightColor = activeRangeStyle.highlightColorArgb?.let { Color(it.toInt()) },
            textAlign = session.textAlign,
        )
    }
}

@Composable
internal fun EditorTopBar(
    uiState: EditorUiState,
    isDark: Boolean,
    hasChecklistItems: Boolean,
    effectiveChecklistReorderMode: Boolean,
    showOverflowMenu: Boolean,
    onBack: () -> Unit,
    onToggleReorder: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleOverflow: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        EditorCircleAction(
            onClick = onBack,
            contentDescription = "Back to notes",
            containerColor = colorScheme.surfaceContainer.copy(alpha = if (isDark) 0.84f else 0.90f),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = null,
                tint = colorScheme.onSurface,
                modifier = Modifier.size(20.dp),
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            // Conditional Reorder Mode toggle directly to the left of Pin (only shown when checklist items exist)
            key(uiState.noteId, uiState.isLoaded) {
                AnimatedVisibility(
                    visible = hasChecklistItems,
                    enter = expandHorizontally(
                        animationSpec = tween(durationMillis = 230, easing = FastOutSlowInEasing),
                        expandFrom = Alignment.End,
                        clip = false,
                    ) + fadeIn(
                        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                    ) + scaleIn(
                        animationSpec = tween(durationMillis = 230, easing = FastOutSlowInEasing),
                        initialScale = 0.84f,
                    ),
                    exit = shrinkHorizontally(
                        animationSpec = tween(durationMillis = 210, easing = ZenoMotion.GlideExitEasing),
                        shrinkTowards = Alignment.End,
                        clip = false,
                    ) + fadeOut(
                        animationSpec = tween(durationMillis = 190, easing = ZenoMotion.GlideExitEasing),
                    ) + scaleOut(
                        animationSpec = tween(durationMillis = 210, easing = ZenoMotion.GlideExitEasing),
                        targetScale = 0.84f,
                    ),
                ) {
                    val reorderContainerColor by animateColorAsState(
                        targetValue = if (effectiveChecklistReorderMode) {
                            colorScheme.primary
                        } else {
                            colorScheme.surfaceContainer.copy(alpha = if (isDark) 0.84f else 0.90f)
                        },
                        animationSpec = tween(durationMillis = 180),
                        label = "reorderToggleBg",
                    )
                    val reorderIconTint by animateColorAsState(
                        targetValue = if (effectiveChecklistReorderMode) {
                            colorScheme.onPrimary
                        } else {
                            colorScheme.onSurfaceVariant
                        },
                        animationSpec = tween(durationMillis = 180),
                        label = "reorderToggleTint",
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        EditorCircleAction(
                            onClick = onToggleReorder,
                            contentDescription = if (effectiveChecklistReorderMode) {
                                "Done reordering checklist"
                            } else {
                                "Reorder checklist"
                            },
                            containerColor = reorderContainerColor,
                        ) {
                            AnimatedContent(
                                targetState = effectiveChecklistReorderMode,
                                transitionSpec = {
                                    (fadeIn(tween(170)) + scaleIn(tween(170), initialScale = 0.82f)) togetherWith
                                        (fadeOut(tween(140)) + scaleOut(tween(140), targetScale = 0.82f))
                                },
                                label = "reorderToggleIcon",
                            ) { active ->
                                Icon(
                                    imageVector = if (active) Icons.Rounded.Check else Icons.Rounded.SwapVert,
                                    contentDescription = null,
                                    tint = reorderIconTint,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                }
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
                        colorScheme.surfaceContainer.copy(alpha = if (isDark) 0.84f else 0.90f)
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
                    onClick = onToggleOverflow,
                    contentDescription = "More note options",
                    containerColor = if (showOverflowMenu) {
                        colorScheme.secondaryContainer
                    } else {
                        colorScheme.surfaceContainer.copy(alpha = if (isDark) 0.84f else 0.90f)
                    },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = null,
                        tint = if (showOverflowMenu) colorScheme.onSecondaryContainer else colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
internal fun EditorBottomToolbarHost(
    controller: NoteEditorController,
    uiState: EditorUiState,
    isDark: Boolean,
    liveImeAboveNavInsets: WindowInsets,
    modifier: Modifier = Modifier,
) {
    val overlay = controller.overlay
    val formatState = rememberEditorFormatState(uiState = uiState, controller = controller)

    EditorBottomToolbar(
        isDark = isDark,
        isInsertMenuOpen = overlay.showInsertMenu,
        isChecklistActive = uiState.checklistItems.isNotEmpty(),
        isTextColorMenuOpen = overlay.activeToolbarColorPicker == ToolbarColorTarget.TEXT,
        isHighlightColorMenuOpen = overlay.activeToolbarColorPicker == ToolbarColorTarget.HIGHLIGHT,
        isFontSizeMenuOpen = overlay.showFontSizeMenu,
        isAlignmentMenuOpen = overlay.showAlignmentMenu,
        canUndo = uiState.canUndo,
        canRedo = uiState.canRedo,
        formatState = formatState,
        onToggleInsertMenu = {
            val next = !overlay.showInsertMenu
            if (next) {
                controller.session.pendingAttachmentInsertTarget = controller.captureAttachmentInsertTarget()
            }
            controller.closeAllToolbarPopovers(keepInsert = true)
            overlay.showInsertMenu = next
        },
        onUndo = {
            controller.closeAllToolbarPopovers()
            controller.callbacks.onUndo()
        },
        onRedo = {
            controller.closeAllToolbarPopovers()
            controller.callbacks.onRedo()
        },
        onInsertChecklist = {
            controller.closeAllToolbarPopovers()
            controller.handleChecklistToolbarTap()
        },
        onOpenTextColorPicker = {
            controller.closeAllToolbarPopovers(keepColorPicker = true)
            overlay.activeToolbarColorPicker = if (overlay.activeToolbarColorPicker == ToolbarColorTarget.TEXT) {
                null
            } else {
                ToolbarColorTarget.TEXT
            }
        },
        onOpenHighlightColorPicker = {
            controller.closeAllToolbarPopovers(keepColorPicker = true)
            overlay.activeToolbarColorPicker = if (overlay.activeToolbarColorPicker == ToolbarColorTarget.HIGHLIGHT) {
                null
            } else {
                ToolbarColorTarget.HIGHLIGHT
            }
        },
        onToggleFontSizeMenu = {
            val next = !overlay.showFontSizeMenu
            controller.closeAllToolbarPopovers(keepFontSize = true)
            overlay.showFontSizeMenu = next
        },
        onFontSizeAnchorCenterX = { centerX ->
            overlay.fontSizeAnchorCenterXPx = centerX - overlay.rootLeftPx
        },
        onToggleBold = {
            controller.closeAllToolbarPopovers()
            controller.applyCharacterStyle(
                selectionAction = RichTextSpanEngine::toggleBold,
                collapsedTransform = { it.copy(bold = !it.bold) },
            )
        },
        onToggleItalic = {
            controller.closeAllToolbarPopovers()
            controller.applyCharacterStyle(
                selectionAction = RichTextSpanEngine::toggleItalic,
                collapsedTransform = { it.copy(italic = !it.italic) },
            )
        },
        onToggleUnderline = {
            controller.closeAllToolbarPopovers()
            controller.applyCharacterStyle(
                selectionAction = RichTextSpanEngine::toggleUnderline,
                collapsedTransform = { it.copy(underline = !it.underline) },
            )
        },
        onInsertNumberedList = {
            controller.closeAllToolbarPopovers()
            controller.handleNumberedListToolbarTap()
        },
        onInsertBulletList = {
            controller.closeAllToolbarPopovers()
            controller.handleBulletListToolbarTap()
        },
        onToggleAlignmentMenu = {
            val next = !overlay.showAlignmentMenu
            controller.closeAllToolbarPopovers(keepAlignment = true)
            overlay.showAlignmentMenu = next
        },
        onAlignmentAnchorCenterX = { centerX ->
            overlay.alignmentAnchorCenterXPx = centerX - overlay.rootLeftPx
        },
        onIndent = {
            controller.closeAllToolbarPopovers()
            controller.handleIndentToolbarTap()
        },
        onOutdent = {
            controller.closeAllToolbarPopovers()
            controller.handleOutdentToolbarTap()
        },
        modifier = modifier
            .navigationBarsPadding()
            .offset { IntOffset(0, -liveImeAboveNavInsets.getBottom(this)) }
            .padding(start = 12.dp, end = 12.dp, bottom = 10.dp)
            .zIndex(20f),
    )
}

/**
 * Hosts all editor popovers, color modals, and Sketch Pad behind [LazyMountedOverlay] so zero
 * closed menus or `BoxWithConstraints` subcompositions run during the cold note-open animation.
 */
@Composable
internal fun EditorOverlaysHost(
    controller: NoteEditorController,
    uiState: EditorUiState,
    pageViewMode: EditorPageViewMode,
    recentCustomColors: List<Long>,
    isDark: Boolean,
    mediaLaunchers: EditorMediaLaunchers,
    navBarInsets: WindowInsets,
    liveBottomImeInsets: WindowInsets,
) {
    val overlay = controller.overlay
    val session = controller.session

    // Layer 3: Animated top-right `⋮` Popover Menu
    LazyMountedOverlay(visible = overlay.showOverflowMenu) { visibleState ->
        EditorOverflowMenuOverlay(
            expanded = overlay.showOverflowMenu,
            visibleState = visibleState,
            hasBackground = !uiState.backgroundUri.isNullOrBlank(),
            noteColorKey = uiState.colorKey,
            pageViewMode = pageViewMode,
            onDismiss = { overlay.showOverflowMenu = false },
            onFindInNote = { overlay.isFindBarOpen = true },
            onShare = {
                val checklistShare = ChecklistOperations.formatForShare(uiState.checklistItems)
                val combinedShareBody = listOf(uiState.content.trim(), checklistShare)
                    .filter { it.isNotEmpty() }
                    .joinToString("\n\n")
                val shareIntent = NoteBackgroundManager.buildShareIntent(
                    context = controller.context,
                    title = uiState.title,
                    content = combinedShareBody,
                    backgroundPath = uiState.backgroundUri,
                )
                if (shareIntent != null) {
                    runCatching { controller.context.startActivity(shareIntent) }
                        .onFailure { controller.showEditorToast("Unable to open share sheet") }
                } else {
                    controller.showEditorToast("Nothing to share yet")
                }
            },
            onChangeBackground = mediaLaunchers.launchBackgroundPhotoPicker,
            onRemoveBackground = {
                val previous = uiState.backgroundUri
                controller.callbacks.onBackgroundChange(null)
                if (!previous.isNullOrBlank()) {
                    controller.scope.launch {
                        NoteBackgroundManager.deleteBackgroundFileIfUnused(controller.context, previous)
                    }
                }
                controller.showEditorToast("Background removed")
            },
            onSelectNoteColor = controller::handleSelectNoteColor,
            onOpenCustomNoteColorPicker = {
                controller.openCustomColorModal(ToolbarColorTarget.NOTE_BACKGROUND)
            },
            onSelectPageView = controller.callbacks.onPageViewSelect,
            onDelete = {
                overlay.isExitingEditor = true
                controller.dismissKeyboardNow(clearFocusOnlyWhileExiting = true)
                controller.callbacks.onDeleteNote()
            },
            modifier = Modifier.zIndex(30f),
        )
    }

    // Layer 4b: Animated `+` Insert Popover Menu above the bottom toolbar
    LazyMountedOverlay(visible = overlay.showInsertMenu) { visibleState ->
        InsertAttachmentPopoverOverlay(
            expanded = overlay.showInsertMenu,
            visibleState = visibleState,
            isDark = isDark,
            onDismiss = { overlay.showInsertMenu = false },
            onAddImage = {
                if (session.pendingAttachmentInsertTarget == null) {
                    session.pendingAttachmentInsertTarget = controller.captureAttachmentInsertTarget()
                }
                mediaLaunchers.launchInlinePhotoPicker()
            },
            onOpenDrawing = {
                if (session.pendingAttachmentInsertTarget == null) {
                    session.pendingAttachmentInsertTarget = controller.captureAttachmentInsertTarget()
                }
                controller.focusManager.clearFocus()
                overlay.showSketchPad = true
            },
            onAddAudioFile = {
                if (session.pendingAttachmentInsertTarget == null) {
                    session.pendingAttachmentInsertTarget = controller.captureAttachmentInsertTarget()
                }
                mediaLaunchers.requestAudioAction()
            },
            onOpenCamera = {
                if (session.pendingAttachmentInsertTarget == null) {
                    session.pendingAttachmentInsertTarget = controller.captureAttachmentInsertTarget()
                }
                mediaLaunchers.requestCameraAction()
            },
            modifier = Modifier
                .windowInsetsPadding(if (overlay.showInsertMenu) liveBottomImeInsets else navBarInsets)
                .zIndex(32f),
        )
    }

    // Layer 4b2: Vertically scrollable Font Size popover anchored directly above the font-size button
    LazyMountedOverlay(visible = overlay.showFontSizeMenu) { visibleState ->
        val formatState = rememberEditorFormatState(uiState = uiState, controller = controller)
        FontSizePickerPopoverOverlay(
            expanded = overlay.showFontSizeMenu,
            visibleState = visibleState,
            isDark = isDark,
            selectedFontSizeSp = formatState.fontSizeSp,
            anchorCenterXPx = overlay.fontSizeAnchorCenterXPx,
            onSelectFontSize = { chosenSize ->
                session.fontSizeSp = chosenSize
                val normalized = if (chosenSize == 16) null else chosenSize
                controller.applyCharacterStyle(
                    selectionAction = { spans, s, e, len ->
                        RichTextSpanEngine.setFontSize(spans, s, e, len, normalized)
                    },
                    collapsedTransform = { it.copy(fontSizeSp = normalized) },
                )
            },
            onDismiss = { overlay.showFontSizeMenu = false },
            modifier = Modifier
                .windowInsetsPadding(if (overlay.showFontSizeMenu) liveBottomImeInsets else navBarInsets)
                .zIndex(33f),
        )
    }

    // Layer 4b3: Floating horizontal Alignment pill popover anchored directly above the alignment button
    LazyMountedOverlay(visible = overlay.showAlignmentMenu) { visibleState ->
        AlignmentPickerPopoverOverlay(
            expanded = overlay.showAlignmentMenu,
            visibleState = visibleState,
            isDark = isDark,
            selectedAlignment = session.textAlign,
            anchorCenterXPx = overlay.alignmentAnchorCenterXPx,
            onSelectAlignment = { chosenAlign ->
                session.textAlign = chosenAlign
            },
            onDismiss = { overlay.showAlignmentMenu = false },
            modifier = Modifier
                .windowInsetsPadding(if (overlay.showAlignmentMenu) liveBottomImeInsets else navBarInsets)
                .zIndex(33f),
        )
    }

    // Layer 4c: Compact Samsung Notes–style `Font color` / `Font background` quick popovers
    LazyMountedOverlay(visible = overlay.activeToolbarColorPicker != null) { visibleState ->
        val formatState = rememberEditorFormatState(uiState = uiState, controller = controller)
        var lastTarget by remember { mutableStateOf(overlay.activeToolbarColorPicker) }
        if (overlay.activeToolbarColorPicker != null) {
            lastTarget = overlay.activeToolbarColorPicker
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(if (overlay.activeToolbarColorPicker != null) liveBottomImeInsets else navBarInsets)
                .zIndex(34f),
        ) {
            if (overlay.activeToolbarColorPicker != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 68.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { overlay.activeToolbarColorPicker = null },
                        ),
                )
            }

            AnimatedVisibility(
                visibleState = visibleState,
                enter = slideInVertically(ZenoMotion.glideTween(ZenoMotion.DURATION_ENTER)) { it / 5 } +
                    fadeIn(ZenoMotion.glideTween(280)),
                exit = slideOutVertically(ZenoMotion.glideExitTween(ZenoMotion.DURATION_EXIT)) { it / 5 } +
                    fadeOut(ZenoMotion.glideExitTween(200)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 14.dp, end = 14.dp, bottom = 74.dp),
            ) {
                when (lastTarget) {
                    ToolbarColorTarget.TEXT -> {
                        CompactFontColorPopover(
                            selectedColor = formatState.textColor,
                            isDark = isDark,
                            onSelectColor = { chosen ->
                                val argb = chosen.toArgb().toLong() and 0xFFFFFFFFL
                                controller.applyCharacterStyle(
                                    selectionAction = { spans, s, e, len ->
                                        RichTextSpanEngine.setTextColor(spans, s, e, len, argb)
                                    },
                                    collapsedTransform = { it.copy(textColorArgb = argb) },
                                )
                            },
                            onResetColor = {
                                controller.applyCharacterStyle(
                                    selectionAction = { spans, s, e, len ->
                                        RichTextSpanEngine.setTextColor(spans, s, e, len, null)
                                    },
                                    collapsedTransform = { it.copy(textColorArgb = null) },
                                )
                            },
                            onOpenCustomPicker = {
                                controller.openCustomColorModal(ToolbarColorTarget.TEXT)
                            },
                            onDismiss = { overlay.activeToolbarColorPicker = null },
                        )
                    }
                    ToolbarColorTarget.HIGHLIGHT -> {
                        CompactFontBackgroundPopover(
                            selectedColor = formatState.highlightColor,
                            isDark = isDark,
                            onSelectColor = { chosen ->
                                val argb = chosen.toArgb().toLong() and 0xFFFFFFFFL
                                controller.applyCharacterStyle(
                                    selectionAction = { spans, s, e, len ->
                                        RichTextSpanEngine.setHighlightColor(spans, s, e, len, argb)
                                    },
                                    collapsedTransform = { it.copy(highlightColorArgb = argb) },
                                )
                            },
                            onResetColor = {
                                controller.applyCharacterStyle(
                                    selectionAction = { spans, s, e, len ->
                                        RichTextSpanEngine.setHighlightColor(spans, s, e, len, null)
                                    },
                                    collapsedTransform = { it.copy(highlightColorArgb = null) },
                                )
                            },
                            onOpenCustomPicker = {
                                controller.openCustomColorModal(ToolbarColorTarget.HIGHLIGHT)
                            },
                            onDismiss = { overlay.activeToolbarColorPicker = null },
                        )
                    }
                    ToolbarColorTarget.NOTE_BACKGROUND, null -> Unit
                }
            }
        }
    }

    // Layer 4c2: Press-and-hold attachment context menu (Copy / Send / Delete)
    LazyMountedOverlay(visible = overlay.attachmentMenuRequest != null) { visibleState ->
        var lastRequest by remember { mutableStateOf(overlay.attachmentMenuRequest) }
        if (overlay.attachmentMenuRequest != null) {
            lastRequest = overlay.attachmentMenuRequest
        }
        val activeRequest = lastRequest
        AttachmentContextMenuOverlay(
            expanded = overlay.attachmentMenuRequest != null,
            visibleState = visibleState,
            attachment = activeRequest?.attachment,
            anchorInRoot = activeRequest?.anchorInRoot ?: Offset.Zero,
            rootLeftPx = overlay.rootLeftPx,
            rootTopPx = overlay.rootTopPx,
            isDark = isDark,
            onDismiss = controller::dismissAttachmentMenu,
            onCopy = {
                activeRequest?.let { controller.handleCopyAttachment(it.attachment) }
            },
            onSend = {
                activeRequest?.let { controller.handleSendAttachment(it.attachment) }
            },
            onDelete = {
                activeRequest?.let { controller.handleDeleteAttachmentFromMenu(it) }
            },
            modifier = Modifier.zIndex(36f),
        )
    }

    // Layer 4d: Bottom-anchored Samsung Notes–style Swatches / Spectrum custom color picker modal
    LazyMountedOverlay(visible = overlay.customColorModalTarget != null) { visibleState ->
        val colorScheme = MaterialTheme.colorScheme
        val formatState = rememberEditorFormatState(uiState = uiState, controller = controller)
        val resolvedSurfaceColors = remember(uiState.colorKey, isDark) {
            resolveNoteSurfaceColors(uiState.colorKey, isDark)
        }
        var lastModalTarget by remember { mutableStateOf(overlay.customColorModalTarget) }
        if (overlay.customColorModalTarget != null) {
            lastModalTarget = overlay.customColorModalTarget
        }

        AnimatedVisibility(
            visibleState = visibleState,
            enter = fadeIn(ZenoMotion.glideTween(240)),
            exit = fadeOut(ZenoMotion.glideExitTween(180)),
            modifier = Modifier
                .fillMaxSize()
                .zIndex(45f),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = if (isDark) 0.56f else 0.34f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { controller.closeCustomColorModal() },
                    )
                    .statusBarsPadding()
                    .windowInsetsPadding(liveBottomImeInsets)
                    .padding(start = 14.dp, end = 14.dp, top = 16.dp, bottom = 14.dp),
                contentAlignment = Alignment.BottomCenter,
            ) {
                val modalTarget = lastModalTarget
                if (modalTarget != null) {
                    val modalInitialColor = when (modalTarget) {
                        ToolbarColorTarget.TEXT -> formatState.textColor ?: colorScheme.onSurface
                        ToolbarColorTarget.HIGHLIGHT -> formatState.highlightColor ?: Color(0xFFFFEE32)
                        ToolbarColorTarget.NOTE_BACKGROUND -> parseCustomNoteColorArgb(uiState.colorKey)
                            ?.let { Color(it.toInt()) }
                            ?: resolvedSurfaceColors.ambientTint
                    }
                    SamsungStyleColorPickerModal(
                        initialColor = modalInitialColor,
                        recentColors = recentCustomColors,
                        isDark = isDark,
                        onDismiss = { controller.closeCustomColorModal() },
                        onConfirm = { chosen ->
                            val argb = chosen.toArgb().toLong() and 0xFFFFFFFFL
                            val targetChecklistId = session.savedChecklistItemIdBeforeColorModal
                            val activeChecklistItem = controller.activeChecklistItem(uiState.checklistItems)
                            val targetSelection = if (targetChecklistId != null) {
                                session.savedChecklistSelectionBeforeColorModal
                                    ?: controller.activeChecklistSelection(activeChecklistItem)
                            } else {
                                session.savedSelectionBeforeColorModal ?: session.globalBodySelection
                            }
                            when (modalTarget) {
                                ToolbarColorTarget.TEXT -> controller.applyCharacterStyle(
                                    selectionAction = { spans, s, e, len ->
                                        RichTextSpanEngine.setTextColor(spans, s, e, len, argb)
                                    },
                                    collapsedTransform = { it.copy(textColorArgb = argb) },
                                    selectionOverride = targetSelection,
                                    checklistItemIdOverride = targetChecklistId,
                                )
                                ToolbarColorTarget.HIGHLIGHT -> controller.applyCharacterStyle(
                                    selectionAction = { spans, s, e, len ->
                                        RichTextSpanEngine.setHighlightColor(spans, s, e, len, argb)
                                    },
                                    collapsedTransform = { it.copy(highlightColorArgb = argb) },
                                    selectionOverride = targetSelection,
                                    checklistItemIdOverride = targetChecklistId,
                                )
                                ToolbarColorTarget.NOTE_BACKGROUND -> {
                                    controller.handleSelectNoteColor(encodeCustomNoteColorKey(argb))
                                }
                            }
                            controller.callbacks.onAddRecentCustomColor(argb)
                            controller.closeCustomColorModal()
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

    // Layer 5: Full-Screen Native Sketch Pad Overlay
    LazyMountedOverlay(visible = overlay.showSketchPad) { visibleState ->
        AnimatedVisibility(
            visibleState = visibleState,
            enter = slideInVertically(
                animationSpec = ZenoMotion.glideTween(ZenoMotion.DURATION_SCREEN_ENTER),
                initialOffsetY = { (it * 0.06f).toInt() },
            ) + fadeIn(ZenoMotion.glideTween(320)),
            exit = slideOutVertically(
                animationSpec = ZenoMotion.glideExitTween(ZenoMotion.DURATION_SCREEN_EXIT),
                targetOffsetY = { (it * 0.06f).toInt() },
            ) + fadeOut(ZenoMotion.glideExitTween(220)),
            modifier = Modifier
                .fillMaxSize()
                .zIndex(50f),
        ) {
            SketchPadScreen(
                recentCustomColors = recentCustomColors,
                onAddRecentCustomColor = controller.callbacks.onAddRecentCustomColor,
                onClose = {
                    session.pendingAttachmentInsertTarget = null
                    overlay.showSketchPad = false
                },
                onDone = { bitmap ->
                    overlay.showSketchPad = false
                    controller.scope.launch {
                        val saved = NoteAttachmentManager.saveSketchBitmap(
                            context = controller.context,
                            noteId = uiState.noteId.ifBlank { "draft" },
                            bitmap = bitmap,
                        )
                        bitmap.recycle()
                        saved.onSuccess { attachment ->
                            controller.handleInsertInlineAttachment(attachment)
                            controller.showEditorToast("Sketch added")
                        }.onFailure {
                            session.pendingAttachmentInsertTarget = null
                            controller.showEditorToast("Could not save sketch")
                        }
                    }
                },
            )
        }
    }
}
