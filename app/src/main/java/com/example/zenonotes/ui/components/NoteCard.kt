package com.example.zenonotes.ui.components

import android.graphics.BlurMaskFilter
import android.graphics.Paint
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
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
private val WHITESPACE_RUN_REGEX = Regex("[ \\t]+")

private fun countNonBlankWords(text: String): Int {
    if (text.isBlank()) return 0
    var count = 0
    var inWord = false
    for (ch in text) {
        if (ch.isWhitespace()) {
            inWord = false
        } else if (!inWord) {
            inWord = true
            count++
        }
    }
    return count
}

internal fun computeAdaptiveTextScore(title: String, content: String): Int {
    val normalizedTitle = title.trim().replace(WHITESPACE_RUN_REGEX, " ")
    val normalizedBody = content.trim().replace(WHITESPACE_RUN_REGEX, " ")
    val charCount = normalizedTitle.length + normalizedBody.length
    val wordCount = countNonBlankWords(normalizedTitle) + countNonBlankWords(normalizedBody)
    return maxOf(charCount, wordCount * 5)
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
                .size(1080, 720)
                .scale(Scale.FILL)
                .precision(Precision.INEXACT)
                .memoryCacheKey(cacheKey)
                .placeholderMemoryCacheKey(cacheKey)
                .crossfade(false)
                .build()
        }
    }

    val elevation by animateDpAsState(
        targetValue = when {
            isDragging -> 18.dp
            isSelected -> 9.dp
            isDark -> 7.dp
            else -> 5.dp
        },
        animationSpec = if (isDragging) tween(durationMillis = 180) else ZenoMotion.glideTween(260),
        label = "cardElevation",
    )
    val cardScale by animateFloatAsState(
        targetValue = when {
            isDragging -> 1.04f
            isSelected -> 0.985f
            else -> 1f
        },
        animationSpec = if (isDragging) ZenoMotion.cardLiftSpring else ZenoMotion.dropSettleSpring,
        label = "cardScale",
    )
    val glowProgress by animateFloatAsState(
        targetValue = if (isDragging) 1f else 0f,
        animationSpec = if (isDragging) ZenoMotion.cardLiftSpring else ZenoMotion.dropSettleSpring,
        label = "cardGlowProgress",
    )
    val armedBorderColor = if (isDark) {
        Color(0xFFF4EFE6).copy(alpha = 0.92f)
    } else {
        lerp(colorScheme.onSurface, colorScheme.primary, 0.32f).copy(alpha = 0.88f)
    }
    val borderColor by animateColorAsState(
        targetValue = when {
            isDragging -> armedBorderColor
            isSelected -> colorScheme.primary
            else -> colorScheme.outlineVariant.copy(alpha = if (isDark) 0.38f else 0.48f)
        },
        animationSpec = if (isDragging) tween(durationMillis = 160) else ZenoMotion.glideTween(240),
        label = "cardBorderColor",
    )
    val borderWidth by animateDpAsState(
        targetValue = when {
            isDragging -> 2.dp
            isSelected -> 2.dp
            else -> 0.5.dp
        },
        animationSpec = if (isDragging) tween(durationMillis = 160) else ZenoMotion.glideTween(240),
        label = "cardBorderWidth",
    )

    val shape = RoundedCornerShape(20.dp)
    val border = BorderStroke(
        width = borderWidth,
        color = borderColor,
    )

    val cornerRadiusPx = with(density) { 20.dp.toPx() }
    val innerGlowRadiusPx = with(density) { 10.dp.toPx() }
    val outerGlowRadiusPx = with(density) { 22.dp.toPx() }
    // Lazily allocate native Paint + BlurMaskFilter only when a card is actually lifted/glowing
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

    val shadowColor = if (isDark) Color.Black.copy(alpha = 0.56f) else Color(0xFF23201D).copy(alpha = 0.14f)
    val isFixedHeight = viewMode == NoteViewMode.GRID || viewMode == NoteViewMode.LIST

    val attachments = remember(note.attachmentsJson) { NoteAttachmentCodec.decode(note.attachmentsJson) }
    val visualAttachments = remember(attachments) {
        attachments.filter { it.type == AttachmentType.IMAGE || it.type == AttachmentType.SKETCH }
    }
    val audioAttachments = remember(attachments) {
        attachments.filter { it.type == AttachmentType.AUDIO }
    }
    val primaryVisual = visualAttachments.firstOrNull()
    val extraVisualCount = (visualAttachments.size - 1).coerceAtLeast(0)
    val checklistPreviewItems = remember(note.checklistJson) {
        ChecklistOperations.previewOrdered(ChecklistCodec.decode(note.checklistJson))
            .filter { it.text.isNotBlank() }
    }
    val hasChecklist = checklistPreviewItems.isNotEmpty()
    val hasBody = note.content.isNotBlank()

    val titleMaxLines = when {
        viewMode == NoteViewMode.LIST -> 1
        viewMode == NoteViewMode.GRID && primaryVisual != null -> 1
        viewMode == NoteViewMode.GRID -> 2
        else -> 2
    }
    val adaptiveMaxHeightDp = if (viewMode == NoteViewMode.ADAPTIVE) {
        remember(note.title, note.content, hasChecklist, primaryVisual != null) {
            computeAdaptiveCardMaxHeightDp(
                title = note.title,
                content = note.content,
                hasChecklist = hasChecklist,
                hasVisualAttachment = primaryVisual != null,
            )
        }
    } else {
        ADAPTIVE_CARD_MAX_HEIGHT_DP
    }
    val adaptiveTextOnlyBodyMaxLines = if (
        viewMode == NoteViewMode.ADAPTIVE &&
        !hasChecklist &&
        primaryVisual == null
    ) {
        val configuration = LocalConfiguration.current
        val textMeasurer = rememberTextMeasurer(cacheSize = 8)
        val titleStyle = MaterialTheme.typography.titleLarge
        val bodyStyle = MaterialTheme.typography.bodyMedium
        val trimmedTitle = note.title.trim()
        val cardWidthDp = ((configuration.screenWidthDp - 44f) / 2f).coerceAtLeast(100f)
        val titleAvailableWidthPx = with(density) {
            (cardWidthDp - 32f - if (note.isPinned) 20f else 0f).coerceAtLeast(48f).dp.roundToPx()
        }
        val measuredTitleLines = if (trimmedTitle.isEmpty()) {
            0
        } else {
            remember(trimmedTitle, titleStyle, titleAvailableWidthPx, titleMaxLines) {
                textMeasurer.measure(
                    text = trimmedTitle,
                    style = titleStyle,
                    maxLines = titleMaxLines,
                    overflow = TextOverflow.Ellipsis,
                    constraints = Constraints(maxWidth = titleAvailableWidthPx),
                ).lineCount.coerceIn(1, titleMaxLines)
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

    Surface(
        modifier = modifier
            .fillMaxWidth()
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
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = shadowColor,
                spotColor = shadowColor,
            ),
        shape = shape,
        color = cardColor,
        border = border,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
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
                                    .clip(RoundedCornerShape(12.dp)),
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
                                    .clip(RoundedCornerShape(12.dp)),
                            )
                            Spacer(modifier = Modifier.height(if (viewMode == NoteViewMode.GRID) 6.dp else 10.dp))
                        }

                        NoteCardTextBlock(
                            note = note,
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
                        androidx.compose.animation.AnimatedVisibility(
                            visible = isSelected,
                            enter = fadeIn(ZenoMotion.glideTween(240)),
                            exit = fadeOut(ZenoMotion.glideExitTween(180)),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Selected",
                                tint = colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NoteCardTextBlock(
    note: NoteEntity,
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

    if (note.content.isNotBlank()) {
        val isDark = LocalIsDarkTheme.current
        val trimmedPreview = remember(note.content, note.formattingJson, isDark) {
            val raw = note.content
            val startTrim = raw.indexOfFirst { !it.isWhitespace() }.coerceAtLeast(0)
            val endTrim = (raw.indexOfLast { !it.isWhitespace() } + 1).coerceIn(startTrim, raw.length)
            val trimmedText = raw.substring(startTrim, endTrim)
            val spans = RichTextCodec.decode(note.formattingJson)
            if (spans.isEmpty()) {
                androidx.compose.ui.text.AnnotatedString(trimmedText)
            } else {
                val sliced = RichTextSpanEngine.sliceSpans(spans, startTrim, endTrim)
                RichTextSpanEngine.toAnnotatedString(trimmedText, sliced, isDark = isDark, maxFontSizeSp = 19)
            }
        }
        var adjustedPreview by remember(trimmedPreview, bodyMaxLines) {
            mutableStateOf<AnnotatedString?>(null)
        }
        Text(
            text = adjustedPreview ?: trimmedPreview,
            style = MaterialTheme.typography.bodyMedium,
            color = if (hasBackground) colorScheme.onSurface.copy(alpha = 0.86f) else colorScheme.onSurfaceVariant,
            maxLines = bodyMaxLines,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { layout ->
                if (adjustedPreview == null && layout.hasVisualOverflow && layout.lineCount > 0) {
                    val lastLine = layout.lineCount - 1
                    val rawEnd = layout.getLineEnd(lastLine, visibleEnd = true)
                    if (rawEnd < trimmedPreview.length) {
                        val cutIndex = NoteFormatters.trimTrailingPeriodBeforeEllipsis(trimmedPreview, rawEnd)
                        if (cutIndex >= 0) {
                            adjustedPreview = buildAnnotatedString {
                                append(trimmedPreview.subSequence(0, cutIndex))
                                append("\u2026")
                            }
                        }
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
    val colorScheme = MaterialTheme.colorScheme
    val visible = items.take(maxItems.coerceAtLeast(1))
    val remaining = (items.size - visible.size).coerceAtLeast(0)
    val miniBoxShape = RoundedCornerShape(3.5.dp)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        visible.forEach { item ->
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
                    text = item.text.trim(),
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
