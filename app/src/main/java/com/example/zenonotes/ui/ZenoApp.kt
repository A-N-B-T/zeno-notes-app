package com.example.zenonotes.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import androidx.activity.compose.ReportDrawnWhen
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.zenonotes.di.AppContainer
import com.example.zenonotes.ui.components.ZenoToastPill
import com.example.zenonotes.ui.components.ZenoToastShadowBottomBleed
import com.example.zenonotes.ui.components.ZenoToastShadowHorizontalBleed
import com.example.zenonotes.ui.components.ZenoToastShadowTopBleed
import com.example.zenonotes.ui.editor.NoteEditorScreen
import com.example.zenonotes.ui.home.HomeScreen
import com.example.zenonotes.ui.theme.ZenoMotion
import com.example.zenonotes.ui.viewmodel.EditorViewModel
import com.example.zenonotes.ui.viewmodel.HomeViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun ZenoApp(
    appContainer: AppContainer,
    homeViewModel: HomeViewModel,
    allowRenderFallback: Boolean,
    onResolvedDarkTheme: (Boolean) -> Unit,
) {
    val editorViewModel: EditorViewModel = viewModel(
        factory = EditorViewModel.Factory(
            noteRepository = appContainer.noteRepository,
        ),
    )

    val homeState by homeViewModel.uiState.collectAsStateWithLifecycle()
    val editorState by editorViewModel.uiState.collectAsStateWithLifecycle()

    val isUiReady = homeState.isInitialDataReady || allowRenderFallback
    ReportDrawnWhen { isUiReady }

    // Hold Home composition while SplashScreen covers the window so ZenoTheme, card density,
    // note count, and user avatar render in their exact final state on the very first frame.
    if (!isUiReady) {
        val splashBg = if (isSystemInDarkTheme()) Color(0xFF161514) else Color(0xFFF6F4EE)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(splashBg),
        )
        return
    }

    LaunchedEffect(homeViewModel) {
        // Trigger automatic Firestore sync strictly after the first real Home frame has drawn
        withFrameNanos { }
        homeViewModel.onFirstFrameRendered()
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var isEditorVisible by rememberSaveable { mutableStateOf(false) }
    var activeToastJob by remember { mutableStateOf<Job?>(null) }

    fun showMessage(message: String) {
        activeToastJob?.cancel()
        snackbarHostState.currentSnackbarData?.dismiss()
        activeToastJob = scope.launch {
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Short,
            )
        }
    }

    LaunchedEffect(homeViewModel) {
        homeViewModel.messages.collect { message ->
            showMessage(message)
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = runCatching {
                val (json, count) = homeViewModel.exportBackupJson()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Unable to open destination file.")
                }
                count
            }
            result.onSuccess { count ->
                showMessage(if (count == 1) "Exported 1 note to JSON" else "Exported $count notes to JSON")
            }.onFailure { err ->
                showMessage("Export failed: ${err.localizedMessage ?: "unknown error"}")
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val readResult = runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                        it.readText()
                    } ?: error("Unable to read selected file.")
                }
            }
            readResult.onSuccess { rawJson ->
                val importResult = homeViewModel.importBackupJson(rawJson)
                importResult.onSuccess { count ->
                    showMessage(if (count == 1) "Imported 1 note" else "Imported $count notes")
                }.onFailure {
                    showMessage("Invalid backup JSON file")
                }
            }.onFailure { err ->
                showMessage("Import failed: ${err.localizedMessage ?: "unknown error"}")
            }
        }
    }

    com.example.zenonotes.ui.theme.ZenoTheme(
        themeMode = homeState.preferences.themeMode,
        accentColorArgb = homeState.preferences.accentColorArgb,
    ) {
        val isDark = com.example.zenonotes.ui.theme.LocalIsDarkTheme.current
        LaunchedEffect(isDark) {
            onResolvedDarkTheme(isDark)
            homeViewModel.onResolvedDarkThemeChanged(isDark)
        }

        Box(modifier = Modifier.fillMaxSize()) {
            HomeScreen(
                uiState = homeState,
                modifier = if (isEditorVisible) {
                    Modifier.semantics { hideFromAccessibility() }
                } else {
                    Modifier
                },
                onNoteClick = { noteId ->
                    editorViewModel.openNote(noteId)
                    isEditorVisible = true
                },
                onCreateNote = {
                    editorViewModel.openNote(null)
                    isEditorVisible = true
                },
                onSearchQueryChange = homeViewModel::onSearchQueryChange,
                onClearSearch = homeViewModel::clearSearch,
                onCycleViewMode = homeViewModel::cycleViewMode,
                onSelectTheme = homeViewModel::setThemeMode,
                onSelectAccentColor = homeViewModel::setAccentColor,
                onAddRecentCustomColor = homeViewModel::addRecentCustomColor,
                onSelectSort = homeViewModel::setSort,
                onToggleGroupByDate = homeViewModel::setGroupByDate,
                onSignInWithGoogle = {
                    val activity = context.findActivity()
                    if (activity != null) {
                        homeViewModel.signInWithGoogle(activity)
                    } else {
                        showMessage("Unable to launch Google Sign-In")
                    }
                },
                onSignOut = homeViewModel::signOut,
                onSyncNow = homeViewModel::syncNow,
                onToggleAutoSync = homeViewModel::setAutoSyncEnabled,
                onToggleSelection = homeViewModel::toggleSelection,
                onSelectAll = homeViewModel::selectAllVisible,
                onClearSelection = homeViewModel::clearSelection,
                onDeleteSelected = homeViewModel::deleteSelectedNotes,
                onSwipeDeleteNote = homeViewModel::deleteNoteWithUndo,
                onUndoDelete = homeViewModel::undoPendingDeletion,
                onTogglePinSelected = homeViewModel::togglePinSelectedNotes,
                onPersistReorder = homeViewModel::persistReorderedNotes,
                onExportJson = {
                    val dateStamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                    exportLauncher.launch("zeno-notes-$dateStamp.json")
                },
                onImportJson = {
                    importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                },
                onRestoreFromTrash = homeViewModel::restoreFromTrash,
                onPermanentlyDeleteFromTrash = homeViewModel::permanentlyDeleteFromTrash,
                onEmptyTrash = homeViewModel::emptyTrash,
                isToastVisible = snackbarHostState.currentSnackbarData != null,
            )

            AnimatedVisibility(
                visible = isEditorVisible,
                enter = slideInVertically(
                    animationSpec = ZenoMotion.glideTween(ZenoMotion.DURATION_SCREEN_ENTER),
                    initialOffsetY = { (it * 0.06f).toInt() },
                ) + scaleIn(
                    animationSpec = ZenoMotion.glideTween(ZenoMotion.DURATION_SCREEN_ENTER),
                    initialScale = 0.97f,
                ) + fadeIn(ZenoMotion.glideTween(340)),
                exit = slideOutVertically(
                    animationSpec = ZenoMotion.glideExitTween(ZenoMotion.DURATION_SCREEN_EXIT),
                    targetOffsetY = { (it * 0.06f).toInt() },
                ) + scaleOut(
                    animationSpec = ZenoMotion.glideExitTween(ZenoMotion.DURATION_SCREEN_EXIT),
                    targetScale = 0.98f,
                ) + fadeOut(ZenoMotion.glideExitTween(240)),
            ) {
                NoteEditorScreen(
                    uiState = editorState,
                    pageViewMode = homeState.preferences.pageViewMode,
                    recentCustomColors = homeState.preferences.recentCustomColors,
                    onAddRecentCustomColor = homeViewModel::addRecentCustomColor,
                    onTitleChange = editorViewModel::onTitleChange,
                    onContentChange = editorViewModel::onContentChange,
                    onSpansChange = editorViewModel::onSpansChange,
                    onAddChecklistItem = editorViewModel::onAddChecklistItem,
                    onEnableChecklistFromBody = editorViewModel::onEnableChecklistFromBody,
                    onDisableChecklistToBody = editorViewModel::onDisableChecklistToBody,
                    onChecklistItemTextChange = editorViewModel::onChecklistItemTextChange,
                    onToggleChecklistItem = editorViewModel::onToggleChecklistItem,
                    onRemoveChecklistItem = editorViewModel::onRemoveChecklistItem,
                    onUndo = editorViewModel::onUndo,
                    onRedo = editorViewModel::onRedo,
                    onAddAttachment = editorViewModel::onAddAttachment,
                    onRemoveAttachment = editorViewModel::onRemoveAttachment,
                    onColorChange = editorViewModel::onColorSelected,
                    onBackgroundChange = editorViewModel::onBackgroundSelected,
                    onPageViewSelect = homeViewModel::setPageViewMode,
                    onTogglePin = editorViewModel::onTogglePin,
                    onDeleteNote = {
                        editorViewModel.deleteCurrentNote { deletedNote ->
                            isEditorVisible = false
                            if (deletedNote != null) {
                                homeViewModel.recordExternalDeletion(deletedNote, "Moved to Trash")
                            } else {
                                showMessage("Moved to Trash")
                            }
                        }
                    },
                    onSaveImmediately = editorViewModel::saveImmediately,
                    onBack = {
                        editorViewModel.flushOnExit {
                            isEditorVisible = false
                        }
                    },
                )
            }

            val bottomImeInsets = WindowInsets.navigationBars.union(WindowInsets.ime)
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(bottomImeInsets)
                    .padding(bottom = (84.dp - ZenoToastShadowBottomBleed).coerceAtLeast(0.dp)),
            ) { data ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = ZenoToastShadowHorizontalBleed,
                            end = ZenoToastShadowHorizontalBleed,
                            top = ZenoToastShadowTopBleed,
                            bottom = ZenoToastShadowBottomBleed,
                        ),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    ZenoToastPill(
                        message = data.visuals.message,
                        actionLabel = data.visuals.actionLabel,
                        onAction = data.visuals.actionLabel?.let { { data.performAction() } },
                    )
                }
            }
        }
    }
}
