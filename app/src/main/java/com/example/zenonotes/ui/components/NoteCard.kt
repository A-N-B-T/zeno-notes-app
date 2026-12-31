package com.example.zenonotes.ui.components

import android.graphics.BlurMaskFilter
import android.graphics.Paint
import androidx.compose.animation.Animatable as ColorAnimatable
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PushPin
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
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.size.Precision
import coil3.size.Scale
import com.example.zenonotes.data.local.AttachmentType
import com.example.zenonotes.data.local.ChecklistCodec
import com.example.zenonotes.data.local.ChecklistItem
import com.example.zenonotes.data.local.ChecklistOperations
import com.example.zenonotes.data.local.NoteAttachment
import com.example.zenonotes.data.local.NoteAttachmentCodec
import com.example.zenonotes.data.local.NoteEntity
import com.example.zenonotes.data.local.RichTextCodec
import com.example.zenonotes.data.local.RichTextSpanEngine
import com.example.zenonotes.data.preferences.NoteViewMode
import com.example.zenonotes.ui.theme.LocalIsDarkTheme
import com.example.zenonotes.ui.theme.ZenoMotion
import com.example.zenonotes.ui.theme.resolveNoteSurfaceColors
import com.example.zenonotes.ui.util.NoteAttachmentManager
import com.example.zenonotes.ui.util.NoteFormatters
import java.io.File

internal const val ADAPTIVE_CARD_MIN_HEIGHT_DP = 88f
internal const val ADAPTIVE_CARD_MAX_HEIGHT_DP = 360f
private const val NOTE_CARD_PREVIEW_MAX_CHARS = 1_600
private val NoteCardShape = RoundedCornerShape(20.dp)
private val NoteCardThumbnailShape = RoundedCornerShape(12.dp)
private val ChecklistMiniBoxShape = RoundedCornerShape(3.5.dp)
private val NoOpTextLayout: (androidx.compose.ui.text.TextLayoutResult) -> Unit = {}

internal val LocalNoteCardTextMeasurer = staticCompositionLocalOf<TextMeasurer?> { null }
internal val LocalNotePreviewTrimCache = staticCompositionLocalOf<NotePreviewTrimCache?> { null }
internal val LocalNoteCardDerivedCache = staticCompositionLocalOf<NoteCardDerivedCache?> { null }

internal data class NoteCardDerivedKey(
    val noteId: String,
    val updatedAt: Long,
    val contentLength: Int,
    val titleLength: Int,
    val attachmentsHash: Int,
    val checklistHash: Int,
    val formattingHash: Int,
    val isDark: Boolean,
)

internal class NoteCardDerivedData(
    val visualAttachments: List<NoteAttachment>,
    val audioAttachments: List<NoteAttachment>,
    val checklistPreviewItems: List<ChecklistItem>,
    val adaptiveMaxHeightDp: Float,
    val trimmedPreview: AnnotatedString?,
)

internal class NoteCardDerivedCache(private val maxEntries: Int = 256) {
    private val entries = HashMap<NoteCardDerivedKey, NoteCardDerivedData>(128)

    fun getOrPut(key: NoteCardDerivedKey, compute: () -> NoteCardDerivedData): NoteCardDerivedData {
        entries[key]?.let { return it }
        if (entries.size >= maxEntries) {
            entries.clear()
        }
        val created = compute()
        entries[key] = created
        return created
    }
}

internal data class NoteTitleLinesKey(
    val titleHash: Int,
    val titleLength: Int,
    val isPinned: Boolean,
    val maxLines: Int,
)

internal data class NotePreviewTrimKey(
    val noteId: String,
    val updatedAt: Long,
    val contentLength: Int,
    val formattingHash: Int,
    val bodyMaxLines: Int,
    val isDark: Boolean,
)

internal class NotePreviewTrimCache(private val maxEntries: Int = 256) {
    private val entries = HashMap<NotePreviewTrimKey, AnnotatedString?>(64)
    private val titleLines = HashMap<NoteTitleLinesKey, Int>(128)

    fun contains(key: NotePreviewTrimKey): Boolean = entries.containsKey(key)

    fun get(key: NotePreviewTrimKey): AnnotatedString? = entries[key]

    fun put(key: NotePreviewTrimKey, value: AnnotatedString?) {
        if (entries.size >= maxEntries && !entries.containsKey(key)) {
            entries.clear()
        }
        entries[key] = value
    }

    fun getOrPutTitleLines(key: NoteTitleLinesKey, compute: () -> Int): Int {
        titleLines[key]?.let { return it }
        if (titleLines.size >= maxEntries) {
            titleLines.clear()
        }
        val measured = compute()
        titleLines[key] = measured
        return measured
    }
}

private data class CardVisualAppearance(
    val elevation: Dp,
    val scale: Float,
    val glowProgress: Float,
    val borderColor: Color,
    val borderWidth: Dp,
    val checkAlpha: Float,
)

@Composable
private fun rememberAnimatedCardVisualAppearance(
    noteId: String,
    isDragging: Boolean,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    isDark: Boolean,
    idleElevation: Dp,
    idleBorderColor: Color,
    armedBorderColor: Color,
    selectedBorderColor: Color,
    onSettledIdle: () -> Unit,
): CardVisualAppearance {
    val targetElevation = when {
        isDragging -> 18.dp
        isSelected -> 9.dp
        else -> idleElevation
    }
    val targetScale = when {
        isDragging -> 1.04f
        isSelected -> 0.985f
        else -> 1f
    }
    val targetGlow = if (isDragging) 1f else 0f
    val targetBorderColor = when {
        isDragging -> armedBorderColor
        isSelected -> selectedBorderColor
        else -> idleBorderColor
    }
    val targetBorderWidth = if (isDragging || isSelected) 2.dp else 0.5.dp
    val targetCheckAlpha = if (isSelected) 1f else 0f

    val elevationAnim = remember { Animatable(idleElevation, Dp.VectorConverter) }
    val scaleAnim = remember { Animatable(1f) }
    val glowAnim = remember { Animatable(0f) }
    val borderColorAnim = remember { ColorAnimatable(idleBorderColor) }
    val borderWidthAnim = remember { Animatable(0.5.dp, Dp.VectorConverter) }
    val checkAlphaAnim = remember { Animatable(0f) }
    var lastNoteId by remember { mutableStateOf(noteId) }

    LaunchedEffect(
        noteId,
        isDragging,
        isSelected,
        isSelectionMode,
        isDark,
        targetBorderColor,
    ) {
        val recycledDifferentNote = lastNoteId != noteId
        lastNoteId = noteId
        if (recycledDifferentNote) {
            elevationAnim.snapTo(targetElevation)
            scaleAnim.snapTo(targetScale)
            glowAnim.snapTo(targetGlow)
            borderColorAnim.snapTo(targetBorderColor)
            borderWidthAnim.snapTo(targetBorderWidth)
            checkAlphaAnim.snapTo(targetCheckAlpha)
        } else {
            val elevSpec = if (isDragging) tween<Dp>(durationMillis = 180) else ZenoMotion.glideTween(260)
            val scaleSpec = if (isDragging) ZenoMotion.cardLiftSpring else ZenoMotion.dropSettleSpring
            val glowSpec = if (isDragging) ZenoMotion.cardLiftSpring else ZenoMotion.dropSettleSpring
            val borderColorSpec = if (isDragging) tween<Color>(durationMillis = 160) else ZenoMotion.glideTween(240)
            val borderWidthSpec = if (isDragging) tween<Dp>(durationMillis = 160) else ZenoMotion.glideTween(240)
            val checkSpec = if (isSelected) ZenoMotion.glideTween<Float>(240) else ZenoMotion.glideExitTween(180)

            coroutineScope {
                if (elevationAnim.value != targetElevation) {
                    launch { elevationAnim.animateTo(targetElevation, elevSpec) }
                }
                if (scaleAnim.value != targetScale) {
                    launch { scaleAnim.animateTo(targetScale, scaleSpec) }
                }
                if (glowAnim.value != targetGlow) {
                    launch { glowAnim.animateTo(targetGlow, glowSpec) }
                }
                if (borderColorAnim.value != targetBorderColor) {
                    launch { borderColorAnim.animateTo(targetBorderColor, borderColorSpec) }
                }
                if (borderWidthAnim.value != targetBorderWidth) {
                    launch { borderWidthAnim.animateTo(targetBorderWidth, borderWidthSpec) }
                }
                if (checkAlphaAnim.value != targetCheckAlpha) {
                    launch { checkAlphaAnim.animateTo(targetCheckAlpha, checkSpec) }
                }
            }
        }
        if (!isDragging && !isSelected && !isSelectionMode) {
            onSettledIdle()
        }
    }

    return CardVisualAppearance(
        elevation = elevationAnim.value,
        scale = scaleAnim.value,
        glowProgress = glowAnim.value,
        borderColor = borderColorAnim.value,
        borderWidth = borderWidthAnim.value,
        checkAlpha = checkAlphaAnim.value,
    )
}

private fun measureNormalizedText(text: String, out: IntArray) {
    var start = 0
    var end = text.length - 1
    while (start <= end && text[start].isWhitespace()) start++
    while (end >= start && text[end].isWhitespace()) end--
    if (start > end) return

    var chars = out[0]
    var words = out[1]
    var inSpaceTabRun = false
    var inWord = false
    for (i in start..end) {
        val ch = text[i]
        if (ch == ' ' || ch == '\t') {
            if (!inSpaceTabRun) {
                chars++
                inSpaceTabRun = true
            }
            inWord = false
        } else {
            chars++
            inSpaceTabRun = false
            if (ch.isWhitespace()) {
                inWord = false
            } else if (!inWord) {
                inWord = true
                words++
            }
        }
    }
    out[0] = chars
    out[1] = words
}

internal fun computeAdaptiveTextScore(title: String, content: String): Int {
    val totals = IntArray(2)
    measureNormalizedText(title, totals)
    measureNormalizedText(content, totals)
    return maxOf(totals[0], totals[1] * 5)
}

internal fun computeAdaptiveCardMaxHeightDp(
    title: String,
    content: String,
    hasChecklist: Boolean,
    hasVisualAttachment: Boolean,
): Float {
    if (hasChecklist || hasVisualAttachment) {
        return ADAPTIVE_CARD_MAX_HEIGHT_DP
    }
    val score = computeAdaptiveTextScore(title, content)
    val startScore = 120f
    val maxScore = 750f
    val minCapDp = 238f
    if (score <= startScore) return minCapDp
    val fraction = ((score - startScore) / (maxScore - startScore)).coerceIn(0f, 1f)
    return minCapDp + fraction * (ADAPTIVE_CARD_MAX_HEIGHT_DP - minCapDp)
}

internal fun computeAdaptiveBodyMaxLines(
    maxCardHeightDp: Float,
    titleLines: Int,
    isPinnedWithoutTitle: Boolean,
    titleLineHeightDp: Float,
    bodyLineHeightDp: Float,
    verticalPaddingDp: Float = 16f,
    titleBodyGapDp: Float = 6f,
    footerGapDp: Float = 12f,
    footerHeightDp: Float = 20f,
    extraContentHeightDp: Float = 0f,
): Int {
    val titleBlockDp = when {
        titleLines > 0 -> titleLineHeightDp * titleLines + titleBodyGapDp
        isPinnedWithoutTitle -> 18f
        else -> 0f
    }
    val fixedChromeDp = verticalPaddingDp * 2f + footerGapDp + footerHeightDp
    val availableBodyDp = (maxCardHeightDp - fixedChromeDp - titleBlockDp - extraContentHeightDp)
        .coerceAtLeast(bodyLineHeightDp * 2f)
    return (availableBodyDp / bodyLineHeightDp).toInt().coerceIn(2, 14)
}

@Composable
fun NoteCard(
    note: NoteEntity,
    viewMode: NoteViewMode,
    isSelected: Boolean,
    isDragging: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    clickEnabled: Boolean = true,
    isSelectionMode: Boolean = false,
    enableStateAnimations: Boolean = false,
    nowMillis: Long = System.currentTimeMillis(),
) {
    val isDark = LocalIsDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val density = LocalDensity.current
    val cardColor = resolveNoteSurfaceColors(note.colorKey, isDark).cardColor

    val bgUri = note.backgroundUri?.takeIf { it.isNotBlank() }
    val hasBackground = bgUri != null
    val backgroundRequest = remember(bgUri) {
        bgUri?.let { uri ->
            val model: Any = if (
                uri.startsWith("content://") ||
                uri.startsWith("file://") ||
                uri.startsWith("http://") ||
                uri.startsWith("https://")
            ) {
                uri
            } else {
                File(uri)
            }
            val cacheKey = "note_bg_card_$uri"
            ImageRequest.Builder(context)
                .data(model)
                .size(640, 480)
                .scale(Scale.FILL)
                .precision(Precision.INEXACT)
                .memoryCacheKey(cacheKey)
                .placeholderMemoryCacheKey(cacheKey)
                .crossfade(false)
                .build()
        }
    }

    val idleElevation = if (isDark) 7.dp else 5.dp
    val idleBorderColor = colorScheme.outlineVariant.copy(alpha = if (isDark) 0.38f else 0.48f)
    val armedBorderColor = if (isDark) {
        Color(0xFFF4EFE6).copy(alpha = 0.92f)
    } else {
        lerp(colorScheme.onSurface, colorScheme.primary, 0.32f).copy(alpha = 0.88f)
    }

    val needsInteractiveState = enableStateAnimations || isDragging || isSelected || isSelectionMode
    var keepStateAnimationsAlive by remember { mutableStateOf(needsInteractiveState) }
    if (needsInteractiveState && !keepStateAnimationsAlive) {
        keepStateAnimationsAlive = true
    }

    val appearance = if (keepStateAnimationsAlive) {
        rememberAnimatedCardVisualAppearance(
            noteId = note.id,
            isDragging = isDragging,
            isSelected = isSelected,
            isSelectionMode = isSelectionMode || enableStateAnimations,
            isDark = isDark,
            idleElevation = idleElevation,
            idleBorderColor = idleBorderColor,
            armedBorderColor = armedBorderColor,
            selectedBorderColor = colorScheme.primary,
            onSettledIdle = {
                if (!enableStateAnimations && !isDragging && !isSelected && !isSelectionMode) {
                    keepStateAnimationsAlive = false
                }
            },
        )
    } else {
        CardVisualAppearance(
            elevation = idleElevation,
            scale = 1f,
            glowProgress = 0f,
            borderColor = idleBorderColor,
            borderWidth = 0.5.dp,
            checkAlpha = 0f,
        )
    }

    val elevation = appearance.elevation
    val cardScale = appearance.scale
    val glowProgress = appearance.glowProgress
    val borderColor = appearance.borderColor
    val borderWidth = appearance.borderWidth
    val checkAlpha = appearance.checkAlpha

    val shape = NoteCardShape
    val border = remember(borderWidth, borderColor) {
        BorderStroke(
            width = borderWidth,
            color = borderColor,
        )
    }

    val shadowColor = if (isDark) Color.Black.copy(alpha = 0.56f) else Color(0xFF23201D).copy(alpha = 0.14f)
    val isFixedHeight = viewMode == NoteViewMode.GRID || viewMode == NoteViewMode.LIST

    val derivedCache = LocalNoteCardDerivedCache.current
    val derivedData = remember(
        note.id,
        note.updatedAt,
        note.title,
        note.content,
        note.attachmentsJson,
        note.checklistJson,
        note.formattingJson,
        isDark,
        derivedCache,
    ) {
        val compute = {
            val decodedAttachments = NoteAttachmentCodec.decode(note.attachmentsJson)
            val visuals = if (decodedAttachments.isEmpty()) {
                emptyList()
            } else {
                decodedAttachments.filter { it.type == AttachmentType.IMAGE || it.type == AttachmentType.SKETCH }
            }
            val audios = if (decodedAttachments.isEmpty()) {
                emptyList()
            } else {
                decodedAttachments.filter { it.type == AttachmentType.AUDIO }
            }
            val checklistItems = if (note.checklistJson.isBlank() || note.checklistJson == "[]") {
                emptyList()
            } else {
                ChecklistOperations.previewOrdered(ChecklistCodec.decode(note.checklistJson))
                    .filter { it.text.isNotBlank() }
            }
            val maxHeightDp = computeAdaptiveCardMaxHeightDp(
                title = note.title,
                content = note.content,
                hasChecklist = checklistItems.isNotEmpty(),
                hasVisualAttachment = visuals.isNotEmpty(),
            )
            val preview = if (note.content.isBlank()) {
                null
            } else {
                val raw = note.content
                val startTrim = raw.indexOfFirst { !it.isWhitespace() }.coerceAtLeast(0)
                val fullEndTrim = (raw.indexOfLast { !it.isWhitespace() } + 1).coerceIn(startTrim, raw.length)
                var endTrim = minOf(fullEndTrim, startTrim + NOTE_CARD_PREVIEW_MAX_CHARS)
                if (endTrim < fullEndTrim && endTrim > startTrim && Character.isHighSurrogate(raw[endTrim - 1])) {
                    endTrim--
                }
                val trimmedText = raw.substring(startTrim, endTrim)
                val spans = RichTextCodec.decode(note.formattingJson)
                if (spans.isEmpty()) {
                    AnnotatedString(trimmedText)
                } else {
                    val sliced = RichTextSpanEngine.sliceSpans(spans, startTrim, endTrim)
                    RichTextSpanEngine.toAnnotatedString(trimmedText, sliced, isDark = isDark, maxFontSizeSp = 19)
                }
            }
            NoteCardDerivedData(
                visualAttachments = visuals,
                audioAttachments = audios,
                checklistPreviewItems = checklistItems,
                adaptiveMaxHeightDp = maxHeightDp,
                trimmedPreview = preview,
            )
        }
        if (derivedCache != null) {
            val key = NoteCardDerivedKey(
                noteId = note.id,
                updatedAt = note.updatedAt,
                contentLength = note.content.length,
                titleLength = note.title.length,
                attachmentsHash = note.attachmentsJson.hashCode(),
                checklistHash = note.checklistJson.hashCode(),
                formattingHash = note.formattingJson.hashCode(),
                isDark = isDark,
            )
            derivedCache.getOrPut(key, compute)
        } else {
            compute()
        }
    }
    val visualAttachments = derivedData.visualAttachments
    val audioAttachments = derivedData.audioAttachments
    val primaryVisual = visualAttachments.firstOrNull()
    val extraVisualCount = (visualAttachments.size - 1).coerceAtLeast(0)
    val checklistPreviewItems = derivedData.checklistPreviewItems
    val hasChecklist = checklistPreviewItems.isNotEmpty()
    val hasBody = derivedData.trimmedPreview != null

    val titleMaxLines = when {
        viewMode == NoteViewMode.LIST -> 1
        viewMode == NoteViewMode.GRID && primaryVisual != null -> 1
        viewMode == NoteViewMode.GRID -> 2
        else -> 2
    }
    val adaptiveMaxHeightDp = if (viewMode == NoteViewMode.ADAPTIVE) {
        derivedData.adaptiveMaxHeightDp
    } else {
        ADAPTIVE_CARD_MAX_HEIGHT_DP
    }
    val adaptiveTextOnlyBodyMaxLines = if (
        viewMode == NoteViewMode.ADAPTIVE &&
        !hasChecklist &&
        primaryVisual == null
    ) {
        val configuration = LocalConfiguration.current
        val textMeasurer = LocalNoteCardTextMeasurer.current ?: rememberTextMeasurer(cacheSize = 8)
        val layoutCache = LocalNotePreviewTrimCache.current
        val titleStyle = MaterialTheme.typography.titleLarge
        val bodyStyle = MaterialTheme.typography.bodyMedium
        val trimmedTitle = note.title.trim()
        val measuredTitleLines = if (trimmedTitle.isEmpty()) {
            0
        } else {
            val measureBlock = {
                val cardWidthDp = ((configuration.screenWidthDp - 44f) / 2f).coerceAtLeast(100f)
                val titleAvailableWidthPx = with(density) {
                    (cardWidthDp - 32f - if (note.isPinned) 20f else 0f).coerceAtLeast(48f).dp.roundToPx()
                }
                textMeasurer.measure(
                    text = trimmedTitle,
                    style = titleStyle,
                    maxLines = titleMaxLines,
                    overflow = TextOverflow.Ellipsis,
                    constraints = Constraints(maxWidth = titleAvailableWidthPx),
                ).lineCount.coerceIn(1, titleMaxLines)
            }
            if (layoutCache != null) {
                layoutCache.getOrPutTitleLines(
                    NoteTitleLinesKey(
                        titleHash = trimmedTitle.hashCode(),
                        titleLength = trimmedTitle.length,
                        isPinned = note.isPinned,
                        maxLines = titleMaxLines,
                    ),
                    measureBlock,
                )
            } else {
                remember(trimmedTitle, titleStyle, configuration.screenWidthDp, note.isPinned, titleMaxLines) {
                    measureBlock()
                }
            }
        }
        val titleLineHeightDp = with(density) { titleStyle.lineHeight.toDp().value }
        val bodyLineHeightDp = with(density) { bodyStyle.lineHeight.toDp().value }
        computeAdaptiveBodyMaxLines(
            maxCardHeightDp = adaptiveMaxHeightDp,
            titleLines = measuredTitleLines,
            isPinnedWithoutTitle = trimmedTitle.isEmpty() && note.isPinned,
            titleLineHeightDp = titleLineHeightDp,
            bodyLineHeightDp = bodyLineHeightDp,
            extraContentHeightDp = if (audioAttachments.isNotEmpty()) 32f else 0f,
        )
    } else {
        9
    }
    val bodyMaxLines = when {
        viewMode == NoteViewMode.LIST && hasChecklist -> 1
        viewMode == NoteViewMode.LIST -> 2
        viewMode == NoteViewMode.GRID && primaryVisual != null -> 1
        viewMode == NoteViewMode.GRID && hasChecklist -> 2
        viewMode == NoteViewMode.GRID -> 5
        hasChecklist && primaryVisual != null -> 2
        hasChecklist -> 3
        primaryVisual != null -> 4
        else -> adaptiveTextOnlyBodyMaxLines
    }
    val maxChecklistItems = when {
        viewMode == NoteViewMode.LIST && hasBody -> 1
        viewMode == NoteViewMode.LIST -> 2
        viewMode == NoteViewMode.GRID && (primaryVisual != null || hasBody) -> 2
        viewMode == NoteViewMode.GRID -> 4
        primaryVisual != null && hasBody -> 2
        primaryVisual != null -> 3
        hasBody -> 4
        else -> 6
    }
    val sizeModifier = when (viewMode) {
        NoteViewMode.GRID -> Modifier.height(180.dp)
        NoteViewMode.LIST -> Modifier.height(124.dp)
        NoteViewMode.ADAPTIVE -> Modifier.heightIn(
            min = ADAPTIVE_CARD_MIN_HEIGHT_DP.dp,
            max = adaptiveMaxHeightDp.dp,
        )
    }
    val verticalPadding = if (viewMode == NoteViewMode.LIST) 13.dp else 16.dp
    val titleBodyGap = if (viewMode == NoteViewMode.LIST) 4.dp else 6.dp
    val footerGap = when (viewMode) {
        NoteViewMode.LIST -> 6.dp
        NoteViewMode.GRID -> 8.dp
        NoteViewMode.ADAPTIVE -> 12.dp
    }

    val relativeTime = remember(note.updatedAt, nowMillis) {
        NoteFormatters.formatRelativeTime(note.updatedAt, nowMillis)
    }

    val scaleModifier = if (keepStateAnimationsAlive) {
        val cornerRadiusPx = with(density) { 20.dp.toPx() }
        val innerGlowRadiusPx = with(density) { 10.dp.toPx() }
        val outerGlowRadiusPx = with(density) { 22.dp.toPx() }
        val glowHolder = remember(innerGlowRadiusPx, outerGlowRadiusPx) {
            object {
                var paint: Paint? = null
                var innerFilter: BlurMaskFilter? = null
                var outerFilter: BlurMaskFilter? = null

                fun ensureAllocated() {
                    if (paint == null) {
                        paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.FILL
                        }
                        innerFilter = BlurMaskFilter(innerGlowRadiusPx.coerceAtLeast(1f), BlurMaskFilter.Blur.OUTER)
                        outerFilter = BlurMaskFilter(outerGlowRadiusPx.coerceAtLeast(1f), BlurMaskFilter.Blur.OUTER)
                    }
                }
            }
        }
        val innerGlowBaseColor = if (isDark) Color(0xFFF4EFE6) else colorScheme.primary
        val outerGlowBaseColor = if (isDark) colorScheme.primary else Color(0xFF23201D)
        val innerGlowMaxAlpha = if (isDark) 0.30f else 0.26f
        val outerGlowMaxAlpha = if (isDark) 0.24f else 0.16f

        Modifier
            .graphicsLayer {
                scaleX = cardScale
                scaleY = cardScale
            }
            .drawBehind {
                val progress = glowProgress.coerceIn(0f, 1f)
                if (progress > 0.005f) {
                    glowHolder.ensureAllocated()
                    val paint = glowHolder.paint ?: return@drawBehind
                    drawIntoCanvas { canvas ->
                        val nativeCanvas = canvas.nativeCanvas
                        paint.maskFilter = glowHolder.outerFilter
                        paint.color = outerGlowBaseColor
                            .copy(alpha = (outerGlowMaxAlpha * progress).coerceIn(0f, 1f))
                            .toArgb()
                        nativeCanvas.drawRoundRect(
                            0f,
                            0f,
                            size.width,
                            size.height,
                            cornerRadiusPx,
                            cornerRadiusPx,
                            paint,
                        )
                        paint.maskFilter = glowHolder.innerFilter
                        paint.color = innerGlowBaseColor
                            .copy(alpha = (innerGlowMaxAlpha * progress).coerceIn(0f, 1f))
                            .toArgb()
                        nativeCanvas.drawRoundRect(
                            0f,
                            0f,
                            size.width,
                            size.height,
                            cornerRadiusPx,
                            cornerRadiusPx,
                            paint,
                        )
                    }
                }
            }
    } else {
        Modifier
    }

    // Single hardware-backed container (replaces nested Surface + Box + clip + graphicsLayers)
    // preserving identical rounded shape, elevation shadow, hairline border, and ripple behavior.
    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(scaleModifier)
            .shadow(
                elevation = elevation,
                shape = shape,
                clip = true,
                ambientColor = shadowColor,
                spotColor = shadowColor,
            )
            .background(cardColor, shape)
            .border(border, shape)
            .then(if (clickEnabled) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
            if (backgroundRequest != null) {
                Box(
                    modifier = Modifier.matchParentSize(),
                ) {
                    AsyncImage(
                        model = backgroundRequest,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize(),
                    )
                    val scrimBrush = remember(isDark) {
                        if (isDark) {
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color(0xFF161514).copy(alpha = 0.60f),
                                    0.55f to Color(0xFF161514).copy(alpha = 0.52f),
                                    1.0f to Color(0xFF161514).copy(alpha = 0.72f),
                                ),
                            )
                        } else {
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color(0xFFF6F4EE).copy(alpha = 0.70f),
                                    0.55f to Color(0xFFF6F4EE).copy(alpha = 0.62f),
                                    1.0f to Color(0xFFF6F4EE).copy(alpha = 0.78f),
                                ),
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(scrimBrush),
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(sizeModifier)
                    .padding(horizontal = 16.dp, vertical = verticalPadding),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (isFixedHeight) Modifier.weight(1f) else Modifier.weight(1f, fill = false)),
                ) {
                    if (viewMode == NoteViewMode.LIST && primaryVisual != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                NoteCardTextBlock(
                                    note = note,
                                    trimmedPreview = derivedData.trimmedPreview,
                                    checklistItems = checklistPreviewItems,
                                    maxChecklistItems = maxChecklistItems,
                                    titleMaxLines = titleMaxLines,
                                    bodyMaxLines = bodyMaxLines,
                                    titleBodyGap = titleBodyGap,
                                    hasBackground = hasBackground,
                                )
                            }
                            NoteCardThumbnail(
                                attachment = primaryVisual,
                                extraCount = extraVisualCount,
                                isDark = isDark,
                                modifier = Modifier
                                    .size(66.dp)
                                    .clip(NoteCardThumbnailShape),
                            )
                        }
                    } else {
                        if (primaryVisual != null) {
                            val thumbHeight = if (viewMode == NoteViewMode.GRID) 68.dp else 104.dp
                            NoteCardThumbnail(
                                attachment = primaryVisual,
                                extraCount = extraVisualCount,
                                isDark = isDark,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(thumbHeight)
                                    .clip(NoteCardThumbnailShape),
                            )
                            Spacer(modifier = Modifier.height(if (viewMode == NoteViewMode.GRID) 6.dp else 10.dp))
                        }

                        NoteCardTextBlock(
                            note = note,
                            trimmedPreview = derivedData.trimmedPreview,
                            checklistItems = checklistPreviewItems,
                            maxChecklistItems = maxChecklistItems,
                            titleMaxLines = titleMaxLines,
                            bodyMaxLines = bodyMaxLines,
                            titleBodyGap = titleBodyGap,
                            hasBackground = hasBackground,
                        )

                        if (audioAttachments.isNotEmpty() && viewMode != NoteViewMode.GRID) {
                            val firstAudio = audioAttachments.first()
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(colorScheme.surfaceContainer.copy(alpha = if (isDark) 0.72f else 0.85f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.GraphicEq,
                                    contentDescription = null,
                                    tint = colorScheme.primary,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = buildString {
                                        append(firstAudio.displayName.ifBlank { "Audio" })
                                        if (firstAudio.durationMs > 0L) {
                                            append(" · ")
                                            append(NoteAttachmentManager.formatDuration(firstAudio.durationMs))
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(footerGap))

                // Fixed-height footer keeps card dimensions 100% invariant in selection & drag modes
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = relativeTime,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (hasBackground) colorScheme.onSurfaceVariant else colorScheme.outline,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Box(
                        modifier = Modifier.size(18.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (checkAlpha > 0.005f) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Selected",
                                tint = colorScheme.primary,
                                modifier = Modifier
                                    .size(18.dp)
                                    .graphicsLayer { alpha = checkAlpha },
                            )
                        }
                    }
                }
            }
        }
}

@Composable
private fun NoteCardTextBlock(
    note: NoteEntity,
    trimmedPreview: AnnotatedString?,
    checklistItems: List<ChecklistItem>,
    maxChecklistItems: Int,
    titleMaxLines: Int,
    bodyMaxLines: Int,
    titleBodyGap: androidx.compose.ui.unit.Dp,
    hasBackground: Boolean,
) {
    val colorScheme = MaterialTheme.colorScheme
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
                maxLines = titleMaxLines,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (note.isPinned) {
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
        if (note.content.isNotBlank() || checklistItems.isNotEmpty()) {
            Spacer(modifier = Modifier.height(titleBodyGap))
        }
    } else if (note.isPinned) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            Icon(
                imageVector = Icons.Rounded.PushPin,
                contentDescription = "Pinned",
                tint = colorScheme.primary,
                modifier = Modifier.size(14.dp),
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
    }

    if (trimmedPreview != null) {
        val isDark = LocalIsDarkTheme.current
        val trimCache = LocalNotePreviewTrimCache.current
        val trimKey = remember(note.id, note.updatedAt, note.content.length, note.formattingJson, bodyMaxLines, isDark) {
            NotePreviewTrimKey(
                noteId = note.id,
                updatedAt = note.updatedAt,
                contentLength = note.content.length,
                formattingHash = note.formattingJson.hashCode(),
                bodyMaxLines = bodyMaxLines,
                isDark = isDark,
            )
        }
        val initialCachedTrim = remember(trimCache, trimKey) {
            if (trimCache != null && trimCache.contains(trimKey)) trimCache.get(trimKey) else null
        }
        val alreadyResolvedInCache = remember(trimCache, trimKey) {
            trimCache != null && trimCache.contains(trimKey)
        }
        var adjustedPreview by remember(trimmedPreview, bodyMaxLines, initialCachedTrim) {
            mutableStateOf(initialCachedTrim)
        }
        Text(
            text = adjustedPreview ?: trimmedPreview,
            style = MaterialTheme.typography.bodyMedium,
            color = if (hasBackground) colorScheme.onSurface.copy(alpha = 0.86f) else colorScheme.onSurfaceVariant,
            maxLines = bodyMaxLines,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = if (alreadyResolvedInCache) {
                NoOpTextLayout
            } else {
                { layout ->
                    if (adjustedPreview == null) {
                        if (layout.hasVisualOverflow && layout.lineCount > 0) {
                            val lastLine = layout.lineCount - 1
                            val rawEnd = layout.getLineEnd(lastLine, visibleEnd = true)
                            if (rawEnd < trimmedPreview.length) {
                                val cutIndex = NoteFormatters.trimTrailingPeriodBeforeEllipsis(trimmedPreview, rawEnd)
                                if (cutIndex >= 0) {
                                    val trimmed = buildAnnotatedString {
                                        append(trimmedPreview.subSequence(0, cutIndex))
                                        append("\u2026")
                                    }
                                    trimCache?.put(trimKey, trimmed)
                                    adjustedPreview = trimmed
                                    return@Text
                                }
                            }
                        }
                        trimCache?.put(trimKey, null)
                    }
                }
            },
        )
    }

    if (checklistItems.isNotEmpty()) {
        if (note.content.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
        }
        NoteCardChecklistPreview(
            items = checklistItems,
            maxItems = maxChecklistItems,
            hasBackground = hasBackground,
        )
    }
}

@Composable
private fun NoteCardChecklistPreview(
    items: List<ChecklistItem>,
    maxItems: Int,
    hasBackground: Boolean,
) {
    val isDark = LocalIsDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme
    val visible = items.take(maxItems.coerceAtLeast(1))
    val remaining = (items.size - visible.size).coerceAtLeast(0)
    val miniBoxShape = ChecklistMiniBoxShape

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        visible.forEach { item ->
            val previewText = remember(item.text, item.spans, item.isChecked, isDark) {
                val raw = item.text
                val startTrim = raw.indexOfFirst { !it.isWhitespace() }.coerceAtLeast(0)
                val endTrim = (raw.indexOfLast { !it.isWhitespace() } + 1).coerceIn(startTrim, raw.length)
                val trimmed = raw.substring(startTrim, endTrim)
                if (item.spans.isEmpty()) {
                    AnnotatedString(trimmed)
                } else {
                    val sliced = RichTextSpanEngine.sliceSpans(item.spans, startTrim, endTrim)
                    RichTextSpanEngine.toAnnotatedString(
                        text = trimmed,
                        spans = sliced,
                        isDark = isDark,
                        maxFontSizeSp = 15,
                        isChecked = item.isChecked,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(13.dp)
                        .clip(miniBoxShape)
                        .then(
                            if (item.isChecked) {
                                Modifier.background(colorScheme.primary)
                            } else {
                                Modifier.border(
                                    width = 1.25.dp,
                                    color = if (hasBackground) {
                                        colorScheme.onSurface.copy(alpha = 0.72f)
                                    } else {
                                        colorScheme.outline
                                    },
                                    shape = miniBoxShape,
                                )
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (item.isChecked) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = colorScheme.onPrimary,
                            modifier = Modifier.size(9.5.dp),
                        )
                    }
                }
                Text(
                    text = previewText,
                    style = MaterialTheme.typography.bodySmall,
                    color = when {
                        item.isChecked && hasBackground -> colorScheme.onSurface.copy(alpha = 0.56f)
                        item.isChecked -> colorScheme.outline.copy(alpha = 0.86f)
                        hasBackground -> colorScheme.onSurface.copy(alpha = 0.88f)
                        else -> colorScheme.onSurfaceVariant
                    },
                    textDecoration = if (item.isChecked) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        if (remaining > 0) {
            Text(
                text = "+$remaining more",
                style = MaterialTheme.typography.labelSmall,
                color = if (hasBackground) colorScheme.onSurfaceVariant else colorScheme.outline,
                maxLines = 1,
                modifier = Modifier.padding(start = 20.dp),
            )
        }
    }
}

@Composable
private fun NoteCardThumbnail(
    attachment: NoteAttachment,
    extraCount: Int,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val request = remember(attachment.filePath) {
        val cacheKey = "note_thumb_${attachment.filePath}"
        ImageRequest.Builder(context)
            .data(File(attachment.filePath))
            .size(480, 360)
            .precision(Precision.INEXACT)
            .memoryCacheKey(cacheKey)
            .placeholderMemoryCacheKey(cacheKey)
            .crossfade(false)
            .build()
    }
    val thumbBg = if (attachment.type == AttachmentType.SKETCH) {
        if (isDark) Color(0xFF1D1C1A) else Color(0xFFFAF9F4)
    } else {
        colorScheme.surfaceContainerLow
    }

    Box(
        modifier = modifier.background(thumbBg),
    ) {
        AsyncImage(
            model = request,
            contentDescription = if (attachment.type == AttachmentType.SKETCH) "Sketch preview" else "Image thumbnail",
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize(),
        )
        if (extraCount > 0) {
            Surface(
                shape = CircleShape,
                color = Color(0xBD161514),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(5.dp),
            ) {
                Text(
                    text = "+$extraCount",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFFAF9F4),
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }
    }
}
