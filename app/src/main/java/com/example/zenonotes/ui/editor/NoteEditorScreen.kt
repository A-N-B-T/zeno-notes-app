package com.example.zenonotes.ui.editor

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.zenonotes.data.local.NoteAttachment
import com.example.zenonotes.data.preferences.EditorPageViewMode
import com.example.zenonotes.ui.components.SwatchesSpectrumColorPicker
import com.example.zenonotes.ui.theme.LocalIsDarkTheme
import com.example.zenonotes.ui.theme.NotePaperTone
import com.example.zenonotes.ui.theme.ZenoMotion
import com.example.zenonotes.ui.util.FindMatch
import com.example.zenonotes.ui.util.FindSection
import com.example.zenonotes.ui.util.NoteAttachmentManager
import com.example.zenonotes.ui.util.NoteBackgroundManager
import com.example.zenonotes.ui.util.NoteFindHelper
import com.example.zenonotes.ui.util.NoteFormatters
import com.example.zenonotes.ui.util.NotePage
import com.example.zenonotes.ui.util.NotePaginator
import com.example.zenonotes.ui.viewmodel.EditorUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.roundToInt

private enum class ToolbarColorTarget {
    TEXT,
    HIGHLIGHT,
}

@Composable
fun NoteEditorScreen(
    uiState: EditorUiState,
    pageViewMode: EditorPageViewMode,
    onTitleChange: (String) -> Unit,
    onContentChange: (String) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onAddAttachment: (NoteAttachment) -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onBackgroundChange: (String?) -> Unit,
    onPageViewSelect: (EditorPageViewMode) -> Unit,
    onTogglePin: () -> Unit,
    onDeleteNote: () -> Unit,
    onSaveImmediately: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()

    val paperTone = NotePaperTone.fromKey(uiState.colorKey)
    val animatedCardColor by animateColorAsState(
        targetValue = paperTone.cardColor(isDark),
        animationSpec = tween(durationMillis = 220),
        label = "editorCardBackground",
    )
    val animatedAmbientTint by animateColorAsState(
        targetValue = paperTone.swatchColor(isDark),
        animationSpec = tween(durationMillis = 260),
        label = "editorAmbientTint",
    )

    var showOverflowMenu by remember { mutableStateOf(false) }
    var showInsertMenu by remember { mutableStateOf(false) }
    var showFontSizeMenu by remember { mutableStateOf(false) }
    var showAlignmentMenu by remember { mutableStateOf(false) }
    var showSketchPad by remember { mutableStateOf(false) }
    var activeToolbarColorPicker by remember { mutableStateOf<ToolbarColorTarget?>(null) }
    var formatState by remember(uiState.noteId) { mutableStateOf(EditorFormatState()) }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }
    var rootLeftPx by remember { mutableFloatStateOf(0f) }
    var fontSizeAnchorCenterXPx by remember { mutableFloatStateOf(0f) }
    var alignmentAnchorCenterXPx by remember { mutableFloatStateOf(0f) }

    // Find in note state
    var isFindBarOpen by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var activeMatchIndex by remember { mutableIntStateOf(0) }

    // Floating editor toast (e.g. "Image added", "Sketch added", "Background removed")
    var editorToastMessage by remember { mutableStateOf<String?>(null) }
    var toastJob by remember { mutableStateOf<Job?>(null) }
    fun showEditorToast(message: String) {
        toastJob?.cancel()
        editorToastMessage = message
        toastJob = scope.launch {
            delay(2_600L)
            editorToastMessage = null
        }
    }

    // Reset transient overlays whenever a different note is opened
    LaunchedEffect(uiState.noteId) {
        showOverflowMenu = false
        showInsertMenu = false
        showFontSizeMenu = false
        showAlignmentMenu = false
        showSketchPad = false
        activeToolbarColorPicker = null
        isFindBarOpen = false
        findQuery = ""
        activeMatchIndex = 0
    }

    // Load custom background image & softly blurred ambient bitmap asynchronously
    val cardBackgroundBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = uiState.backgroundUri) {
        value = NoteBackgroundManager.loadCardBitmap(context, uiState.backgroundUri, thumbnail = false)
    }
    val ambientBlurredBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = uiState.backgroundUri) {
        value = NoteBackgroundManager.loadAmbientBlurredBitmap(context, uiState.backgroundUri)
    }

    // Keep last loaded bitmap briefly while fading out on background removal
    var displayedCardBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var displayedAmbientBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    if (cardBackgroundBitmap != null) {
        displayedCardBitmap = cardBackgroundBitmap
    }
    if (ambientBlurredBitmap != null) {
        displayedAmbientBitmap = ambientBlurredBitmap
    }
    val hasActiveBackground = !uiState.backgroundUri.isNullOrBlank() && cardBackgroundBitmap != null
    val backgroundImageAlpha by animateFloatAsState(
        targetValue = if (hasActiveBackground) 1f else 0f,
        animationSpec = ZenoMotion.glideTween(420),
        label = "noteBackgroundAlpha",
    )

    // Device image picker for "Change background"
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val previousPath = uiState.backgroundUri
        scope.launch {
            val saved = NoteBackgroundManager.savePickedBackground(
                context = context,
                noteId = uiState.noteId.ifBlank { "draft" },
                sourceUri = uri,
            )
            saved.onSuccess { newPath ->
                onBackgroundChange(newPath)
                if (!previousPath.isNullOrBlank() && previousPath != newPath) {
                    NoteBackgroundManager.deleteBackgroundFileIfUnused(context, previousPath)
                }
            }.onFailure {
                showEditorToast("Could not load image")
            }
        }
    }

    // Android Photo Picker for inline "Add image"
    val inlineImagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val saved = NoteAttachmentManager.savePickedImage(
                context = context,
                noteId = uiState.noteId.ifBlank { "draft" },
                sourceUri = uri,
            )
            saved.onSuccess { attachment ->
                onAddAttachment(attachment)
                showEditorToast("Image added")
            }.onFailure {
                showEditorToast("Could not add image")
            }
        }
    }

    // Native Camera capture for inline "Camera"
    val cameraCaptureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { captured ->
        val file = pendingCameraFile
        pendingCameraFile = null
        if (!captured || file == null) {
            if (file != null) runCatching { file.delete() }
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            val saved = NoteAttachmentManager.finalizeCameraCapture(
                context = context,
                noteId = uiState.noteId.ifBlank { "draft" },
                tempFile = file,
            )
            saved.onSuccess { attachment ->
                onAddAttachment(attachment)
                showEditorToast("Image added")
            }.onFailure {
                showEditorToast("Could not save camera photo")
            }
        }
    }

    // Native Document Picker for inline "Audio file"
    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val saved = NoteAttachmentManager.savePickedAudio(
                context = context,
                noteId = uiState.noteId.ifBlank { "draft" },
                sourceUri = uri,
            )
            saved.onSuccess { attachment ->
                onAddAttachment(attachment)
                showEditorToast("Audio added")
            }.onFailure {
                showEditorToast("Could not add audio file")
            }
        }
    }

    fun handleRemoveAttachment(attachment: NoteAttachment) {
        onRemoveAttachment(attachment.id)
        scope.launch {
            NoteAttachmentManager.deleteAttachmentFile(context, attachment.filePath)
        }
    }

    val titleFocusRequester = remember { FocusRequester() }
    val bodyFocusRequester = remember { FocusRequester() }
    val findFocusRequester = remember { FocusRequester() }

    fun appendLinePrefix(prefix: String) {
        val current = uiState.content
        val next = when {
            current.isEmpty() -> prefix
            current.endsWith("\n") -> "$current$prefix"
            else -> "$current\n$prefix"
        }
        onContentChange(next)
        runCatching { bodyFocusRequester.requestFocus() }
    }

    fun indentLastLine() {
        val current = uiState.content
        if (current.isEmpty()) {
            onContentChange("    ")
            return
        }
        val lastNewline = current.lastIndexOf('\n')
        val updated = if (lastNewline < 0) {
            "    $current"
        } else {
            current.substring(0, lastNewline + 1) + "    " + current.substring(lastNewline + 1)
        }
        onContentChange(updated)
    }

    fun outdentLastLine() {
        val current = uiState.content
        if (current.isEmpty()) return
        val lastNewline = current.lastIndexOf('\n')
        val lineStart = if (lastNewline < 0) 0 else lastNewline + 1
        val line = current.substring(lineStart)
        val stripped = when {
            line.startsWith("    ") -> line.removePrefix("    ")
            line.startsWith("\t") -> line.removePrefix("\t")
            else -> line.trimStart { it == ' ' }
        }
        if (stripped != line) {
            onContentChange(current.substring(0, lineStart) + stripped)
        }
    }

    // Compute live Find-in-Note matches
    val findMatches = remember(uiState.title, uiState.content, findQuery, isFindBarOpen) {
        if (isFindBarOpen && findQuery.isNotEmpty()) {
            NoteFindHelper.findMatches(uiState.title, uiState.content, findQuery)
        } else {
            emptyList()
        }
    }
    LaunchedEffect(findMatches.size, findQuery) {
        activeMatchIndex = if (findMatches.isEmpty()) 0 else activeMatchIndex.coerceIn(0, findMatches.lastIndex)
    }
    val activeMatch: FindMatch? = if (findMatches.isNotEmpty()) {
        findMatches[activeMatchIndex.coerceIn(0, findMatches.lastIndex)]
    } else {
        null
    }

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

    // Focus Find bar input smoothly when opened
    LaunchedEffect(isFindBarOpen) {
        if (isFindBarOpen) {
            delay(120L)
            runCatching { findFocusRequester.requestFocus() }
        }
    }

    // Layered BackHandler: sketch pad -> insert/font/align popovers -> toolbar picker -> overflow -> find bar -> exit
    BackHandler {
        when {
            showSketchPad -> showSketchPad = false
            showInsertMenu -> showInsertMenu = false
            showFontSizeMenu -> showFontSizeMenu = false
            showAlignmentMenu -> showAlignmentMenu = false
            activeToolbarColorPicker != null -> activeToolbarColorPicker = null
            showOverflowMenu -> showOverflowMenu = false
            isFindBarOpen -> {
                isFindBarOpen = false
                findQuery = ""
                focusManager.clearFocus()
            }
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

    val cardShape = RoundedCornerShape(24.dp)
    val cardShadow = if (isDark) Color.Black.copy(alpha = 0.52f) else Color(0xFF23201D).copy(alpha = 0.14f)

    // Highlight palette calibrated for crisp legibility in both light and dark modes
    val matchHighlightBg = if (isDark) Color(0x66D4A04A) else Color(0x59CFA04E)
    val activeMatchBg = if (isDark) Color(0xFFE0A442) else Color(0xFFB57C2B)
    val activeMatchText = if (isDark) Color(0xFF1A140D) else Color(0xFFFAF9F4)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.surface)
            .onGloballyPositioned { rootLeftPx = it.positionInRoot().x },
    ) {
        // Layer 1: Subtle softly blurred ambient backdrop behind the rounded note card frame
        AmbientEditorBackdrop(
            isDark = isDark,
            ambientTint = animatedAmbientTint,
            primaryAccent = colorScheme.primary,
            surfaceBase = colorScheme.surface,
            ambientBitmap = displayedAmbientBitmap,
            imageAlpha = backgroundImageAlpha,
            modifier = Modifier.fillMaxSize(),
        )

        // Layer 2: Main vertical column — Top Bar + Inline Find Bar + Rounded Note Card
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding()
                .windowInsetsPadding(WindowInsets.navigationBars.exclude(WindowInsets.ime)),
        ) {
            // Editor Top Bar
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
                        onClick = {
                            showInsertMenu = false
                            showFontSizeMenu = false
                            showAlignmentMenu = false
                            activeToolbarColorPicker = null
                            showOverflowMenu = !showOverflowMenu
                        },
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

            // Inline Find-in-Note Search Bar (smoothly expands directly below the editor top bar)
            AnimatedVisibility(
                visible = isFindBarOpen,
                enter = expandVertically(ZenoMotion.glideTween(ZenoMotion.DURATION_ACCORDION)) +
                    fadeIn(ZenoMotion.glideTween(260)),
                exit = shrinkVertically(ZenoMotion.glideExitTween(240)) +
                    fadeOut(ZenoMotion.glideExitTween(180)),
            ) {
                InlineFindBar(
                    query = findQuery,
                    matchCount = findMatches.size,
                    activeIndex = activeMatchIndex,
                    focusRequester = findFocusRequester,
                    isDark = isDark,
                    onQueryChange = { next ->
                        findQuery = next
                        activeMatchIndex = 0
                    },
                    onPreviousMatch = {
                        if (findMatches.isNotEmpty()) {
                            activeMatchIndex = if (activeMatchIndex <= 0) findMatches.lastIndex else activeMatchIndex - 1
                        }
                    },
                    onNextMatch = {
                        if (findMatches.isNotEmpty()) {
                            activeMatchIndex = (activeMatchIndex + 1) % findMatches.size
                        }
                    },
                    onClose = {
                        isFindBarOpen = false
                        findQuery = ""
                        focusManager.clearFocus()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 10.dp),
                )
            }

            // Rounded Note Card Frame sitting over the softly blurred ambient backdrop
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(start = 12.dp, end = 12.dp, bottom = 10.dp)
                    .shadow(
                        elevation = if (isDark) 18.dp else 12.dp,
                        shape = cardShape,
                        ambientColor = cardShadow,
                        spotColor = cardShadow,
                    ),
                shape = cardShape,
                color = animatedCardColor,
                border = BorderStroke(
                    width = 0.75.dp,
                    color = colorScheme.outlineVariant.copy(alpha = if (isDark) 0.42f else 0.55f),
                ),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(cardShape),
                ) {
                    // Custom Note Background Image + Balanced Readability Overlay
                    if (displayedCardBitmap != null && backgroundImageAlpha > 0.005f) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .alpha(backgroundImageAlpha),
                        ) {
                            Image(
                                bitmap = displayedCardBitmap!!,
                                contentDescription = "Note background image",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                            val overlayBrush = remember(isDark) {
                                if (isDark) {
                                    Brush.verticalGradient(
                                        colorStops = arrayOf(
                                            0.0f to Color(0xFF161514).copy(alpha = 0.66f),
                                            0.45f to Color(0xFF161514).copy(alpha = 0.58f),
                                            1.0f to Color(0xFF161514).copy(alpha = 0.72f),
                                        ),
                                    )
                                } else {
                                    Brush.verticalGradient(
                                        colorStops = arrayOf(
                                            0.0f to Color(0xFFF6F4EE).copy(alpha = 0.74f),
                                            0.45f to Color(0xFFF6F4EE).copy(alpha = 0.68f),
                                            1.0f to Color(0xFFF6F4EE).copy(alpha = 0.78f),
                                        ),
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(overlayBrush),
                            )
                        }
                    }

                    // Page View Content: Smooth transition between Vertical and Horizontal modes
                    AnimatedContent(
                        targetState = pageViewMode,
                        transitionSpec = {
                            fadeIn(ZenoMotion.glideTween(340)) togetherWith fadeOut(ZenoMotion.glideExitTween(220))
                        },
                        label = "editorPageViewMode",
                        modifier = Modifier.fillMaxSize(),
                    ) { currentMode ->
                        when (currentMode) {
                            EditorPageViewMode.VERTICAL -> {
                                VerticalNotePageContent(
                                    uiState = uiState,
                                    editedLabel = editedLabel,
                                    wordCount = wordCount,
                                    statusText = statusText,
                                    findQuery = if (isFindBarOpen) findQuery else "",
                                    activeMatch = activeMatch,
                                    matchHighlightBg = matchHighlightBg,
                                    activeMatchBg = activeMatchBg,
                                    activeMatchText = activeMatchText,
                                    hasCustomBackground = hasActiveBackground,
                                    isDark = isDark,
                                    formatState = formatState,
                                    titleFocusRequester = titleFocusRequester,
                                    bodyFocusRequester = bodyFocusRequester,
                                    onTitleChange = onTitleChange,
                                    onContentChange = onContentChange,
                                    onRemoveAttachment = ::handleRemoveAttachment,
                                )
                            }
                            EditorPageViewMode.HORIZONTAL -> {
                                HorizontalNotePagerContent(
                                    uiState = uiState,
                                    editedLabel = editedLabel,
                                    wordCount = wordCount,
                                    statusText = statusText,
                                    findQuery = if (isFindBarOpen) findQuery else "",
                                    activeMatch = activeMatch,
                                    matchHighlightBg = matchHighlightBg,
                                    activeMatchBg = activeMatchBg,
                                    activeMatchText = activeMatchText,
                                    hasCustomBackground = hasActiveBackground,
                                    isDark = isDark,
                                    formatState = formatState,
                                    titleFocusRequester = titleFocusRequester,
                                    bodyFocusRequester = bodyFocusRequester,
                                    onTitleChange = onTitleChange,
                                    onContentChange = onContentChange,
                                    onRemoveAttachment = ::handleRemoveAttachment,
                                )
                            }
                        }
                    }
                }
            }

            // Floating Pill Bottom Editor Toolbar (lifts cleanly above IME keyboard)
            EditorBottomToolbar(
                isDark = isDark,
                isInsertMenuOpen = showInsertMenu,
                isFontSizeMenuOpen = showFontSizeMenu,
                isAlignmentMenuOpen = showAlignmentMenu,
                canUndo = uiState.canUndo,
                canRedo = uiState.canRedo,
                formatState = formatState,
                onToggleInsertMenu = {
                    activeToolbarColorPicker = null
                    showOverflowMenu = false
                    showFontSizeMenu = false
                    showAlignmentMenu = false
                    showInsertMenu = !showInsertMenu
                },
                onUndo = onUndo,
                onRedo = onRedo,
                onInsertChecklist = { appendLinePrefix("☐ ") },
                onOpenTextColorPicker = {
                    showInsertMenu = false
                    showFontSizeMenu = false
                    showAlignmentMenu = false
                    activeToolbarColorPicker = if (activeToolbarColorPicker == ToolbarColorTarget.TEXT) null else ToolbarColorTarget.TEXT
                },
                onOpenHighlightColorPicker = {
                    showInsertMenu = false
                    showFontSizeMenu = false
                    showAlignmentMenu = false
                    activeToolbarColorPicker = if (activeToolbarColorPicker == ToolbarColorTarget.HIGHLIGHT) null else ToolbarColorTarget.HIGHLIGHT
                },
                onToggleFontSizeMenu = {
                    showInsertMenu = false
                    showOverflowMenu = false
                    showAlignmentMenu = false
                    activeToolbarColorPicker = null
                    showFontSizeMenu = !showFontSizeMenu
                },
                onFontSizeAnchorCenterX = { centerX ->
                    fontSizeAnchorCenterXPx = centerX - rootLeftPx
                },
                onToggleBold = {
                    formatState = formatState.copy(isBold = !formatState.isBold)
                },
                onToggleItalic = {
                    formatState = formatState.copy(isItalic = !formatState.isItalic)
                },
                onToggleUnderline = {
                    formatState = formatState.copy(isUnderline = !formatState.isUnderline)
                },
                onInsertNumberedList = {
                    val existingLines = uiState.content.lines().count { it.trimStart().matches(Regex("^\\d+\\.\\s.*")) }
                    appendLinePrefix("${existingLines + 1}. ")
                },
                onInsertBulletList = { appendLinePrefix("• ") },
                onToggleAlignmentMenu = {
                    showInsertMenu = false
                    showOverflowMenu = false
                    showFontSizeMenu = false
                    activeToolbarColorPicker = null
                    showAlignmentMenu = !showAlignmentMenu
                },
                onAlignmentAnchorCenterX = { centerX ->
                    alignmentAnchorCenterXPx = centerX - rootLeftPx
                },
                onIndent = ::indentLastLine,
                onOutdent = ::outdentLastLine,
                modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
            )
        }

        // Layer 3: Animated top-right `⋮` Popover Menu
        EditorOverflowMenuOverlay(
            expanded = showOverflowMenu,
            hasBackground = !uiState.backgroundUri.isNullOrBlank(),
            pageViewMode = pageViewMode,
            onDismiss = { showOverflowMenu = false },
            onFindInNote = {
                isFindBarOpen = true
            },
            onShare = {
                val shareIntent = NoteBackgroundManager.buildShareIntent(
                    context = context,
                    title = uiState.title,
                    content = uiState.content,
                    backgroundPath = uiState.backgroundUri,
                )
                if (shareIntent != null) {
                    runCatching { context.startActivity(shareIntent) }
                        .onFailure { showEditorToast("Unable to open share sheet") }
                } else {
                    showEditorToast("Nothing to share yet")
                }
            },
            onChangeBackground = {
                imagePickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
            },
            onRemoveBackground = {
                val previous = uiState.backgroundUri
                onBackgroundChange(null)
                if (!previous.isNullOrBlank()) {
                    scope.launch {
                        NoteBackgroundManager.deleteBackgroundFileIfUnused(context, previous)
                    }
                }
                showEditorToast("Background removed")
            },
            onSelectPageView = onPageViewSelect,
            onDelete = onDeleteNote,
            modifier = Modifier.zIndex(30f),
        )

        // Layer 4b: Animated `+` Insert Popover Menu above the bottom toolbar
        InsertAttachmentPopoverOverlay(
            expanded = showInsertMenu,
            isDark = isDark,
            onDismiss = { showInsertMenu = false },
            onAddImage = {
                inlineImagePickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
            },
            onOpenDrawing = {
                focusManager.clearFocus()
                showSketchPad = true
            },
            onAddAudioFile = {
                audioPickerLauncher.launch(arrayOf("audio/*"))
            },
            onOpenCamera = {
                runCatching {
                    val (file, uri) = NoteAttachmentManager.createCameraCaptureTarget(
                        context = context,
                        noteId = uiState.noteId.ifBlank { "draft" },
                    )
                    pendingCameraFile = file
                    cameraCaptureLauncher.launch(uri)
                }.onFailure {
                    pendingCameraFile = null
                    showEditorToast("Camera unavailable")
                }
            },
            modifier = Modifier
                .imePadding()
                .windowInsetsPadding(WindowInsets.navigationBars.exclude(WindowInsets.ime))
                .zIndex(32f),
        )

        // Layer 4b2: Vertically scrollable Font Size popover anchored directly above the font-size button
        FontSizePickerPopoverOverlay(
            expanded = showFontSizeMenu,
            isDark = isDark,
            selectedFontSizeSp = formatState.fontSizeSp,
            anchorCenterXPx = fontSizeAnchorCenterXPx,
            onSelectFontSize = { chosenSize ->
                formatState = formatState.copy(fontSizeSp = chosenSize)
            },
            onDismiss = { showFontSizeMenu = false },
            modifier = Modifier
                .imePadding()
                .windowInsetsPadding(WindowInsets.navigationBars.exclude(WindowInsets.ime))
                .zIndex(33f),
        )

        // Layer 4b3: Floating horizontal Alignment pill popover anchored directly above the alignment button
        AlignmentPickerPopoverOverlay(
            expanded = showAlignmentMenu,
            isDark = isDark,
            selectedAlignment = formatState.textAlign,
            anchorCenterXPx = alignmentAnchorCenterXPx,
            onSelectAlignment = { chosenAlign ->
                formatState = formatState.copy(textAlign = chosenAlign)
            },
            onDismiss = { showAlignmentMenu = false },
            modifier = Modifier
                .imePadding()
                .windowInsetsPadding(WindowInsets.navigationBars.exclude(WindowInsets.ime))
                .zIndex(33f),
        )

        // Layer 4c: Reusable Swatches / Spectrum Color Picker for Editor text & highlight color
        AnimatedVisibility(
            visible = activeToolbarColorPicker != null,
            enter = slideInVertically(ZenoMotion.glideTween(ZenoMotion.DURATION_ENTER)) { it / 5 } + fadeIn(ZenoMotion.glideTween(280)),
            exit = slideOutVertically(ZenoMotion.glideExitTween(ZenoMotion.DURATION_EXIT)) { it / 5 } + fadeOut(ZenoMotion.glideExitTween(200)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .imePadding()
                .windowInsetsPadding(WindowInsets.navigationBars.exclude(WindowInsets.ime))
                .padding(start = 14.dp, end = 14.dp, bottom = 74.dp)
                .zIndex(34f),
        ) {
            val target = activeToolbarColorPicker
            if (target != null) {
                val initialColor = when (target) {
                    ToolbarColorTarget.TEXT -> formatState.textColor ?: colorScheme.onSurface
                    ToolbarColorTarget.HIGHLIGHT -> formatState.highlightColor ?: Color(0xFFE6C85C)
                }
                SwatchesSpectrumColorPicker(
                    selectedColor = initialColor,
                    isDark = isDark,
                    title = if (target == ToolbarColorTarget.TEXT) "Text color" else "Highlight",
                    showResetOption = true,
                    onColorSelected = { chosen ->
                        formatState = when (target) {
                            ToolbarColorTarget.TEXT -> formatState.copy(textColor = chosen)
                            ToolbarColorTarget.HIGHLIGHT -> formatState.copy(highlightColor = chosen)
                        }
                    },
                    onResetColor = {
                        formatState = when (target) {
                            ToolbarColorTarget.TEXT -> formatState.copy(textColor = null)
                            ToolbarColorTarget.HIGHLIGHT -> formatState.copy(highlightColor = null)
                        }
                        activeToolbarColorPicker = null
                    },
                    onDismiss = { activeToolbarColorPicker = null },
                )
            }
        }

        // Layer 5: Floating Editor Toast (e.g. "Image added", "Sketch added", "Background removed")
        var lastToast by remember { mutableStateOf<String?>(null) }
        if (editorToastMessage != null) {
            lastToast = editorToastMessage
        }
        AnimatedVisibility(
            visible = editorToastMessage != null,
            enter = slideInVertically(
                animationSpec = ZenoMotion.glideTween(340),
                initialOffsetY = { it / 2 },
            ) + fadeIn(ZenoMotion.glideTween(260)),
            exit = slideOutVertically(
                animationSpec = ZenoMotion.glideExitTween(240),
                targetOffsetY = { it / 2 },
            ) + fadeOut(ZenoMotion.glideExitTween(190)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .imePadding()
                .windowInsetsPadding(WindowInsets.navigationBars.exclude(WindowInsets.ime))
                .padding(bottom = 78.dp)
                .zIndex(40f),
        ) {
            val text = editorToastMessage ?: lastToast
            if (!text.isNullOrBlank()) {
                EditorFloatingToast(message = text, isDark = isDark)
            }
        }

        // Layer 6: Full-Screen Native Sketch Pad Overlay
        AnimatedVisibility(
            visible = showSketchPad,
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
                onClose = { showSketchPad = false },
                onDone = { bitmap ->
                    showSketchPad = false
                    scope.launch {
                        val saved = NoteAttachmentManager.saveSketchBitmap(
                            context = context,
                            noteId = uiState.noteId.ifBlank { "draft" },
                            bitmap = bitmap,
                        )
                        bitmap.recycle()
                        saved.onSuccess { attachment ->
                            onAddAttachment(attachment)
                            showEditorToast("Sketch added")
                        }.onFailure {
                            showEditorToast("Could not save sketch")
                        }
                    }
                },
            )
        }
    }
}

@Composable
private fun AmbientEditorBackdrop(
    isDark: Boolean,
    ambientTint: Color,
    primaryAccent: Color,
    surfaceBase: Color,
    ambientBitmap: ImageBitmap?,
    imageAlpha: Float,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        // Subtle ambient tone bloom around the rounded note card frame (even without a custom photo)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val topGlowAlpha = if (isDark) 0.24f else 0.34f
            val bottomGlowAlpha = if (isDark) 0.18f else 0.26f

            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ambientTint.copy(alpha = topGlowAlpha),
                        primaryAccent.copy(alpha = topGlowAlpha * 0.45f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.22f, size.height * 0.14f),
                    radius = size.maxDimension * 0.65f,
                ),
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryAccent.copy(alpha = bottomGlowAlpha),
                        ambientTint.copy(alpha = bottomGlowAlpha * 0.5f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.84f, size.height * 0.88f),
                    radius = size.maxDimension * 0.68f,
                ),
            )
        }

        // Softly blurred custom background image ambient aura behind the rounded card frame
        if (ambientBitmap != null && imageAlpha > 0.005f) {
            val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Modifier.blur(26.dp)
            } else {
                Modifier
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(imageAlpha),
            ) {
                Image(
                    bitmap = ambientBitmap,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(blurModifier)
                        .alpha(if (isDark) 0.56f else 0.46f),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to surfaceBase.copy(alpha = if (isDark) 0.46f else 0.48f),
                                    0.5f to surfaceBase.copy(alpha = if (isDark) 0.26f else 0.30f),
                                    1.0f to surfaceBase.copy(alpha = if (isDark) 0.48f else 0.52f),
                                ),
                            ),
                        ),
                )
            }
        }
    }
}

@Composable
private fun VerticalNotePageContent(
    uiState: EditorUiState,
    editedLabel: String,
    wordCount: Int,
    statusText: String,
    findQuery: String,
    activeMatch: FindMatch?,
    matchHighlightBg: Color,
    activeMatchBg: Color,
    activeMatchText: Color,
    hasCustomBackground: Boolean,
    isDark: Boolean,
    formatState: EditorFormatState,
    titleFocusRequester: FocusRequester,
    bodyFocusRequester: FocusRequester,
    onTitleChange: (String) -> Unit,
    onContentChange: (String) -> Unit,
    onRemoveAttachment: (NoteAttachment) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val scrollState = rememberScrollState()

    var titleTopPx by remember { mutableFloatStateOf(0f) }
    var bodyTopPx by remember { mutableFloatStateOf(0f) }
    var titleLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
    var bodyLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }

    // Scroll smoothly to bring the active Find-in-Note match into view
    LaunchedEffect(activeMatch, titleLayoutResult, bodyLayoutResult) {
        val match = activeMatch ?: return@LaunchedEffect
        val (layout, baseTop) = when (match.section) {
            FindSection.TITLE -> titleLayoutResult to titleTopPx
            FindSection.BODY -> bodyLayoutResult to bodyTopPx
        }
        if (layout != null) {
            val safeOffset = match.start.coerceIn(0, layout.layoutInput.text.length)
            val box = runCatching { layout.getBoundingBox(safeOffset) }.getOrNull()
            if (box != null) {
                val marginPx = with(density) { 80.dp.toPx() }
                val targetY = (baseTop + box.top - marginPx).roundToInt().coerceAtLeast(0)
                scrollState.animateScrollTo(targetY.coerceAtMost(scrollState.maxValue))
            }
        }
    }

    val topFadeStrength by animateFloatAsState(
        targetValue = if (scrollState.value > 4) 1f else 0f,
        animationSpec = tween(durationMillis = 160),
        label = "verticalTopFade",
    )
    val bottomFadeStrength by animateFloatAsState(
        targetValue = if (scrollState.canScrollForward) 1f else 0f,
        animationSpec = tween(durationMillis = 160),
        label = "verticalBottomFade",
    )
    val topFadePx = with(density) { 28.dp.toPx() }
    val bottomFadePx = with(density) { 36.dp.toPx() }

    val titleTransformation = remember(findQuery, activeMatch, matchHighlightBg, activeMatchBg, activeMatchText) {
        NoteFindHelper.highlightTransformation(
            query = findQuery,
            section = FindSection.TITLE,
            activeMatch = activeMatch,
            highlightBackground = matchHighlightBg,
            activeBackground = activeMatchBg,
            activeTextColor = activeMatchText,
        )
    }
    val bodyTransformation = remember(findQuery, activeMatch, matchHighlightBg, activeMatchBg, activeMatchText) {
        NoteFindHelper.highlightTransformation(
            query = findQuery,
            section = FindSection.BODY,
            activeMatch = activeMatch,
            highlightBackground = matchHighlightBg,
            activeBackground = activeMatchBg,
            activeTextColor = activeMatchText,
        )
    }

    val metaColor = if (hasCustomBackground) colorScheme.onSurfaceVariant else colorScheme.outline

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            .drawWithContent {
                drawContent()
                if (topFadeStrength > 0.01f) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 1f - topFadeStrength),
                                Color.Black,
                            ),
                            startY = 0f,
                            endY = topFadePx,
                        ),
                        size = Size(size.width, topFadePx),
                        blendMode = BlendMode.DstIn,
                    )
                }
                if (bottomFadeStrength > 0.01f) {
                    val startY = (size.height - bottomFadePx).coerceAtLeast(0f)
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.Black,
                                Color.Black.copy(alpha = 1f - bottomFadeStrength),
                            ),
                            startY = startY,
                            endY = size.height,
                        ),
                        topLeft = Offset(0f, startY),
                        size = Size(size.width, bottomFadePx),
                        blendMode = BlendMode.DstIn,
                    )
                }
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {
                    runCatching { bodyFocusRequester.requestFocus() }
                }
                .padding(horizontal = 22.dp, vertical = 20.dp),
        ) {
            // Metadata row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "$editedLabel  ·  ${NoteFormatters.formatVerboseWordCount(wordCount)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = metaColor,
                )
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (uiState.isSaving) colorScheme.primary else metaColor,
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Title input
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { titleTopPx = it.positionInParent().y },
            ) {
                if (uiState.title.isEmpty()) {
                    Text(
                        text = "Title",
                        style = MaterialTheme.typography.headlineLarge,
                        color = metaColor.copy(alpha = 0.65f),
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
                    visualTransformation = titleTransformation,
                    onTextLayout = { titleLayoutResult = it },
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

            // Body input
            val bodyTextStyle = MaterialTheme.typography.bodyLarge.copy(
                color = formatState.textColor ?: colorScheme.onSurface,
                fontSize = formatState.fontSizeSp.sp,
                lineHeight = (formatState.fontSizeSp * 1.5f).sp,
                fontWeight = if (formatState.isBold) FontWeight.Bold else FontWeight.Normal,
                fontStyle = if (formatState.isItalic) FontStyle.Italic else FontStyle.Normal,
                textDecoration = if (formatState.isUnderline) TextDecoration.Underline else TextDecoration.None,
                background = formatState.highlightColor?.copy(alpha = 0.28f) ?: Color.Unspecified,
                textAlign = formatState.textAlign,
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = if (uiState.attachments.isEmpty()) 320.dp else 140.dp)
                    .onGloballyPositioned { bodyTopPx = it.positionInParent().y },
            ) {
                if (uiState.content.isEmpty()) {
                    Text(
                        text = "Start writing...",
                        style = bodyTextStyle.copy(color = metaColor.copy(alpha = 0.65f), background = Color.Unspecified),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                BasicTextField(
                    value = uiState.content,
                    onValueChange = onContentChange,
                    textStyle = bodyTextStyle,
                    cursorBrush = SolidColor(colorScheme.primary),
                    visualTransformation = bodyTransformation,
                    onTextLayout = { bodyLayoutResult = it },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = if (uiState.attachments.isEmpty()) 320.dp else 140.dp)
                        .focusRequester(bodyFocusRequester)
                        .semantics { contentDescription = "Note body" },
                )
            }

            if (uiState.attachments.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                NoteAttachmentsSection(
                    attachments = uiState.attachments,
                    isDark = isDark,
                    onRemoveAttachment = onRemoveAttachment,
                )
            }

            Spacer(modifier = Modifier.height(28.dp))
        }
    }
}

@Composable
private fun HorizontalNotePagerContent(
    uiState: EditorUiState,
    editedLabel: String,
    wordCount: Int,
    statusText: String,
    findQuery: String,
    activeMatch: FindMatch?,
    matchHighlightBg: Color,
    activeMatchBg: Color,
    activeMatchText: Color,
    hasCustomBackground: Boolean,
    isDark: Boolean,
    formatState: EditorFormatState,
    titleFocusRequester: FocusRequester,
    bodyFocusRequester: FocusRequester,
    onTitleChange: (String) -> Unit,
    onContentChange: (String) -> Unit,
    onRemoveAttachment: (NoteAttachment) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val metaColor = if (hasCustomBackground) colorScheme.onSurfaceVariant else colorScheme.outline

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        // Compute responsive page capacity from actual card viewport size
        val contentWidthDp = (maxWidth.value - 44f).coerceAtLeast(180f)
        val contentHeightDp = (maxHeight.value - 96f).coerceAtLeast(180f)
        val charsPerLine = (contentWidthDp / 8.6f).roundToInt().coerceIn(24, 58)
        val totalLines = (contentHeightDp / 25.5f).toInt().coerceAtLeast(8)
        val titleBlockLines = if (uiState.title.isBlank()) 4 else (4 + (uiState.title.length / 22).coerceAtMost(3))
        val firstPageLines = (totalLines - titleBlockLines).coerceAtLeast(6)
        val subsequentPageLines = (totalLines - 1).coerceAtLeast(8)

        val pages = remember(uiState.content, charsPerLine, firstPageLines, subsequentPageLines) {
            NotePaginator.paginate(
                content = uiState.content,
                charsPerLine = charsPerLine,
                firstPageLines = firstPageLines,
                subsequentPageLines = subsequentPageLines,
            )
        }

        val pagerState = rememberPagerState(
            initialPage = 0,
            pageCount = { pages.size },
        )

        // Clamp page index gracefully if note becomes shorter
        LaunchedEffect(pages.size) {
            if (pagerState.currentPage >= pages.size) {
                pagerState.scrollToPage((pages.size - 1).coerceAtLeast(0))
            }
        }

        // Jump cleanly to the page containing the active Find-in-Note match
        LaunchedEffect(activeMatch, pages) {
            val match = activeMatch ?: return@LaunchedEffect
            val targetPage = when (match.section) {
                FindSection.TITLE -> 0
                FindSection.BODY -> NotePaginator.pageIndexForContentOffset(pages, match.start)
            }.coerceIn(0, (pages.size - 1).coerceAtLeast(0))
            if (targetPage != pagerState.currentPage) {
                pagerState.animateScrollToPage(targetPage)
            }
        }

        val titleTransformation = remember(findQuery, activeMatch, matchHighlightBg, activeMatchBg, activeMatchText) {
            NoteFindHelper.highlightTransformation(
                query = findQuery,
                section = FindSection.TITLE,
                activeMatch = activeMatch,
                highlightBackground = matchHighlightBg,
                activeBackground = activeMatchBg,
                activeTextColor = activeMatchText,
            )
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
        ) { pageIndex ->
            val page: NotePage = pages.getOrElse(pageIndex) { pages.last() }
            val pageScroll = rememberScrollState()

            val pageBodyTransformation = remember(
                findQuery,
                activeMatch,
                page.startIndex,
                matchHighlightBg,
                activeMatchBg,
                activeMatchText,
            ) {
                NoteFindHelper.highlightTransformation(
                    query = findQuery,
                    section = FindSection.BODY,
                    activeMatch = activeMatch,
                    highlightBackground = matchHighlightBg,
                    activeBackground = activeMatchBg,
                    activeTextColor = activeMatchText,
                    sectionRangeOffset = page.startIndex,
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(pageScroll)
                    .padding(
                        start = 22.dp,
                        end = 22.dp,
                        top = 20.dp,
                        bottom = 72.dp,
                    ),
            ) {
                if (page.isFirstPage) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "$editedLabel  ·  ${NoteFormatters.formatVerboseWordCount(wordCount)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = metaColor,
                        )
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (uiState.isSaving) colorScheme.primary else metaColor,
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Box(modifier = Modifier.fillMaxWidth()) {
                        if (uiState.title.isEmpty()) {
                            Text(
                                text = "Title",
                                style = MaterialTheme.typography.headlineLarge,
                                color = metaColor.copy(alpha = 0.65f),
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
                            visualTransformation = titleTransformation,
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
                } else {
                    // Subtle running header on pages 2..N
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = uiState.title.ifBlank { "Untitled" },
                            style = MaterialTheme.typography.labelSmall,
                            color = metaColor.copy(alpha = 0.85f),
                            maxLines = 1,
                        )
                        Text(
                            text = "Page ${pageIndex + 1}",
                            style = MaterialTheme.typography.labelSmall,
                            color = metaColor.copy(alpha = 0.75f),
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }

                val pageBodyStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = formatState.textColor ?: colorScheme.onSurface,
                    fontSize = formatState.fontSizeSp.sp,
                    lineHeight = (formatState.fontSizeSp * 1.5f).sp,
                    fontWeight = if (formatState.isBold) FontWeight.Bold else FontWeight.Normal,
                    fontStyle = if (formatState.isItalic) FontStyle.Italic else FontStyle.Normal,
                    textDecoration = if (formatState.isUnderline) TextDecoration.Underline else TextDecoration.None,
                    background = formatState.highlightColor?.copy(alpha = 0.28f) ?: Color.Unspecified,
                    textAlign = formatState.textAlign,
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = if (page.isFirstPage && uiState.attachments.isNotEmpty()) 120.dp else 220.dp),
                ) {
                    if (page.isFirstPage && uiState.content.isEmpty()) {
                        Text(
                            text = "Start writing...",
                            style = pageBodyStyle.copy(color = metaColor.copy(alpha = 0.65f), background = Color.Unspecified),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    BasicTextField(
                        value = page.text,
                        onValueChange = { editedSlice ->
                            val updatedFull = NotePaginator.applyPageEdit(
                                fullContent = uiState.content,
                                page = page,
                                updatedPageText = editedSlice,
                            )
                            onContentChange(updatedFull)
                        },
                        textStyle = pageBodyStyle,
                        cursorBrush = SolidColor(colorScheme.primary),
                        visualTransformation = pageBodyTransformation,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = if (page.isFirstPage && uiState.attachments.isNotEmpty()) 120.dp else 220.dp)
                            .then(if (page.isFirstPage) Modifier.focusRequester(bodyFocusRequester) else Modifier)
                            .semantics { contentDescription = "Note body page ${pageIndex + 1}" },
                    )
                }

                if (page.isFirstPage && uiState.attachments.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    NoteAttachmentsSection(
                        attachments = uiState.attachments,
                        isDark = isDark,
                        onRemoveAttachment = onRemoveAttachment,
                    )
                }
            }
        }

        // Floating `< Page 1 / N >` bar centered at the bottom of the card
        FloatingPageIndicatorBar(
            currentPage = pagerState.currentPage + 1,
            totalPages = pages.size,
            isDark = isDark,
            onPrevious = {
                if (pagerState.currentPage > 0) {
                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                }
            },
            onNext = {
                if (pagerState.currentPage < pages.lastIndex) {
                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                }
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 14.dp),
        )
    }
}

@Composable
private fun FloatingPageIndicatorBar(
    currentPage: Int,
    totalPages: Int,
    isDark: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val pillBg = if (isDark) {
        colorScheme.surfaceContainerHigh.copy(alpha = 0.92f)
    } else {
        colorScheme.surfaceContainerLowest.copy(alpha = 0.94f)
    }
    val pillShadow = if (isDark) Color.Black.copy(alpha = 0.45f) else Color(0xFF23201D).copy(alpha = 0.14f)
    val canPrev = currentPage > 1
    val canNext = currentPage < totalPages

    Surface(
        modifier = modifier.shadow(
            elevation = 8.dp,
            shape = CircleShape,
            ambientColor = pillShadow,
            spotColor = pillShadow,
        ),
        shape = CircleShape,
        color = pillBg,
        border = BorderStroke(0.75.dp, colorScheme.outlineVariant.copy(alpha = if (isDark) 0.45f else 0.55f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .clickable(enabled = canPrev, onClick = onPrevious)
                    .semantics { contentDescription = "Previous page" },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronLeft,
                    contentDescription = null,
                    tint = colorScheme.onSurface.copy(alpha = if (canPrev) 0.90f else 0.28f),
                    modifier = Modifier.size(19.dp),
                )
            }

            Text(
                text = "Page $currentPage / $totalPages",
                style = MaterialTheme.typography.labelSmall,
                color = colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 6.dp),
            )

            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .clickable(enabled = canNext, onClick = onNext)
                    .semantics { contentDescription = "Next page" },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = colorScheme.onSurface.copy(alpha = if (canNext) 0.90f else 0.28f),
                    modifier = Modifier.size(19.dp),
                )
            }
        }
    }
}

@Composable
private fun InlineFindBar(
    query: String,
    matchCount: Int,
    activeIndex: Int,
    focusRequester: FocusRequester,
    isDark: Boolean,
    onQueryChange: (String) -> Unit,
    onPreviousMatch: () -> Unit,
    onNextMatch: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val barBg = if (isDark) {
        colorScheme.surfaceContainerHigh.copy(alpha = 0.95f)
    } else {
        colorScheme.surfaceContainerLowest.copy(alpha = 0.97f)
    }
    val barShadow = if (isDark) Color.Black.copy(alpha = 0.42f) else Color(0xFF23201D).copy(alpha = 0.12f)
    val barShape = RoundedCornerShape(24.dp)

    Surface(
        modifier = modifier
            .height(48.dp)
            .shadow(
                elevation = 8.dp,
                shape = barShape,
                ambientColor = barShadow,
                spotColor = barShadow,
            ),
        shape = barShape,
        color = barBg,
        border = BorderStroke(0.75.dp, colorScheme.outlineVariant.copy(alpha = if (isDark) 0.45f else 0.55f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 14.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = "Find in note",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.outline,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = colorScheme.onSurface),
                    cursorBrush = SolidColor(colorScheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onNextMatch() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .semantics { contentDescription = "Find in note input" },
                )
            }

            if (query.isNotEmpty()) {
                val counterText = if (matchCount > 0) "${activeIndex + 1}/$matchCount" else "0/0"
                Text(
                    text = counterText,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (matchCount > 0) colorScheme.onSurfaceVariant else colorScheme.error,
                    modifier = Modifier.padding(horizontal = 6.dp),
                )
            }

            val navEnabled = matchCount > 0
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable(enabled = navEnabled, onClick = onPreviousMatch)
                    .semantics { contentDescription = "Previous match" },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowUp,
                    contentDescription = null,
                    tint = colorScheme.onSurfaceVariant.copy(alpha = if (navEnabled) 1f else 0.30f),
                    modifier = Modifier.size(20.dp),
                )
            }

            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable(enabled = navEnabled, onClick = onNextMatch)
                    .semantics { contentDescription = "Next match" },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = colorScheme.onSurfaceVariant.copy(alpha = if (navEnabled) 1f else 0.30f),
                    modifier = Modifier.size(20.dp),
                )
            }

            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onClose)
                    .semantics { contentDescription = "Close find in note" },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = null,
                    tint = colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun EditorFloatingToast(
    message: String,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val pillShadow = if (isDark) Color.Black.copy(alpha = 0.48f) else Color(0xFF23201D).copy(alpha = 0.16f)

    Surface(
        modifier = modifier.shadow(
            elevation = 8.dp,
            shape = CircleShape,
            ambientColor = pillShadow,
            spotColor = pillShadow,
        ),
        shape = CircleShape,
        color = colorScheme.inverseSurface,
        contentColor = colorScheme.inverseOnSurface,
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = colorScheme.inverseOnSurface,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
        )
    }
}

@Composable
private fun EditorCircleAction(
    onClick: () -> Unit,
    contentDescription: String,
    containerColor: Color,
    content: @Composable () -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    val buttonShadow = if (isDark) Color.Black.copy(alpha = 0.45f) else Color(0xFF23201D).copy(alpha = 0.14f)
    Surface(
        onClick = onClick,
        modifier = Modifier
            .size(40.dp)
            .shadow(
                elevation = 5.dp,
                shape = CircleShape,
                ambientColor = buttonShadow,
                spotColor = buttonShadow,
            )
            .semantics { this.contentDescription = contentDescription },
        shape = CircleShape,
        color = containerColor,
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}
