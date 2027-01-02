package com.example.zenonotes.ui.util

import androidx.compose.ui.text.TextRange
import com.example.zenonotes.data.local.NoteAttachment
import com.example.zenonotes.data.local.RichTextSpan
import com.example.zenonotes.data.local.RichTextSpanEngine
import com.example.zenonotes.data.local.RichTextStyle

/**
 * One editable text slice in an inline document (before the first attachment, between two
 * attachments, or after the last attachment).
 *
 * - `[rawStart, rawEnd)` is the exact slice inside the note's full `content` string.
 * - [hasTrailingSeparator] is true when the raw slice ends with a single structural `'\n'`
 *   separating this text segment from the attachment directly below it; that structural `'\n'`
 *   is omitted from [displayText] so no phantom blank line appears above the attachment.
 */
data class InlineTextSegment(
    val segmentIndex: Int,
    val stableKey: String,
    val rawStart: Int,
    val rawEnd: Int,
    val displayText: String,
    val hasTrailingSeparator: Boolean,
)

sealed interface InlineDocumentBlock {
    val stableKey: String

    data class TextBlock(
        val segment: InlineTextSegment,
    ) : InlineDocumentBlock {
        override val stableKey: String get() = segment.stableKey
    }

    data class AttachmentBlock(
        val attachment: NoteAttachment,
        val attachmentOrderIndex: Int,
    ) : InlineDocumentBlock {
        override val stableKey: String get() = "att_${attachment.id}"
    }
}

data class InlineEditResult(
    val content: String,
    val spans: List<RichTextSpan>,
    val attachments: List<NoteAttachment>,
    val globalSelection: TextRange,
    val localSelection: TextRange,
    val rawStart: Int,
    val rawEnd: Int,
    val stayOnPinnedAttachmentPage: Boolean = false,
)

data class InlineInsertAttachmentResult(
    val content: String,
    val spans: List<RichTextSpan>,
    val attachments: List<NoteAttachment>,
    val insertedAttachment: NoteAttachment,
    val focusSegmentIndex: Int,
    val focusSegmentKey: String,
    val localSelection: TextRange,
    val globalSelection: TextRange,
)

data class InlineRemoveAttachmentResult(
    val content: String,
    val spans: List<RichTextSpan>,
    val attachments: List<NoteAttachment>,
    val globalSelection: TextRange,
)

/**
 * Pure, deterministic engine for inline cursor-anchored attachments in Zeno Notes.
 *
 * Keeps `NoteEntity.content` 100% pure plain text (no invisible placeholder glyphs),
 * supports lossless rich-text spans, legacy end-anchored attachments (`anchorOffset = -1`),
 * arbitrary vertical inline editing, and per-page attachment assignment in Horizontal mode.
 */
object InlineDocumentEngine {

    const val START_SEGMENT_KEY: String = "seg_start"

    fun segmentKeyAfter(attachmentId: String): String = "seg_after_$attachmentId"

    fun resolvedAnchorOffset(attachment: NoteAttachment, contentLength: Int): Int {
        val safeLen = contentLength.coerceAtLeast(0)
        return if (attachment.anchorOffset < 0) {
            safeLen
        } else {
            attachment.anchorOffset.coerceIn(0, safeLen)
        }
    }

    /**
     * Sorts [attachments] canonically by `(resolvedAnchorOffset, anchorOrder, originalIndex)`.
     */
    fun canonicalSortAttachments(
        attachments: List<NoteAttachment>,
        contentLength: Int,
    ): List<NoteAttachment> {
        if (attachments.size <= 1) return attachments
        return attachments
            .withIndex()
            .sortedWith(
                compareBy<IndexedValue<NoteAttachment>>(
                    { resolvedAnchorOffset(it.value, contentLength) },
                    { it.value.anchorOrder },
                    { it.index },
                ),
            )
            .map { it.value }
    }

    /**
     * Builds the interleaved sequence of [InlineDocumentBlock.TextBlock] and
     * [InlineDocumentBlock.AttachmentBlock] items for `[rangeStart, rangeEnd)` inside [content].
     *
     * Always emits `N + 1` text segments for `N` attachments so there is ALWAYS an editable text
     * area above the first attachment, between any two adjacent attachments, and directly below
     * the final attachment.
     *
     * [precedingAttachmentId] specifies the last attachment on any earlier Horizontal page so
     * the first segment of a later page carries the exact full-document stable key
     * (`seg_after_<id>`) rather than `seg_start`.
     */
    fun buildBlocks(
        content: String,
        attachments: List<NoteAttachment>,
        rangeStart: Int = 0,
        rangeEnd: Int = content.length,
        precedingAttachmentId: String? = null,
    ): List<InlineDocumentBlock> {
        val safeStart = rangeStart.coerceIn(0, content.length)
        val safeEnd = rangeEnd.coerceIn(safeStart, content.length)
        val sorted = canonicalSortAttachments(attachments, content.length)
        val firstSegKey = precedingAttachmentId?.let { segmentKeyAfter(it) } ?: START_SEGMENT_KEY

        if (sorted.isEmpty()) {
            return listOf(
                InlineDocumentBlock.TextBlock(
                    InlineTextSegment(
                        segmentIndex = 0,
                        stableKey = firstSegKey,
                        rawStart = safeStart,
                        rawEnd = safeEnd,
                        displayText = content.substring(safeStart, safeEnd),
                        hasTrailingSeparator = false,
                    ),
                ),
            )
        }

        val blocks = ArrayList<InlineDocumentBlock>(sorted.size * 2 + 1)
        var cursor = safeStart

        sorted.forEachIndexed { idx, attachment ->
            val rawAnchor = resolvedAnchorOffset(attachment, content.length).coerceIn(cursor, safeEnd)
            val rawSlice = content.substring(cursor, rawAnchor)
            val hasSep = rawSlice.endsWith('\n')
            val display = if (hasSep) rawSlice.dropLast(1) else rawSlice
            val segKey = if (idx == 0) firstSegKey else segmentKeyAfter(sorted[idx - 1].id)

            blocks.add(
                InlineDocumentBlock.TextBlock(
                    InlineTextSegment(
                        segmentIndex = idx,
                        stableKey = segKey,
                        rawStart = cursor,
                        rawEnd = rawAnchor,
                        displayText = display,
                        hasTrailingSeparator = hasSep,
                    ),
                ),
            )
            blocks.add(
                InlineDocumentBlock.AttachmentBlock(
                    attachment = attachment,
                    attachmentOrderIndex = idx,
                ),
            )
            cursor = rawAnchor
        }

        val finalRaw = content.substring(cursor, safeEnd)
        blocks.add(
            InlineDocumentBlock.TextBlock(
                InlineTextSegment(
                    segmentIndex = sorted.size,
                    stableKey = segmentKeyAfter(sorted.last().id),
                    rawStart = cursor,
                    rawEnd = safeEnd,
                    displayText = finalRaw,
                    hasTrailingSeparator = false,
                ),
            ),
        )

        return blocks
    }

    /**
     * Partitions [attachments] across Horizontal [pages] by each attachment's anchored offset,
     * honoring [NoteAttachment.preferPreviousPage] at exact page boundaries so an attachment
     * placed at the bottom of Page `i` stays on Page `i` while one placed at the top of Page `i+1`
     * stays on Page `i+1`.
     */
    fun partitionAttachmentsByPage(
        pages: List<NotePage>,
        attachments: List<NoteAttachment>,
        fullContentLength: Int,
    ): List<List<NoteAttachment>> {
        if (pages.isEmpty()) return emptyList()
        if (attachments.isEmpty()) return List(pages.size) { emptyList() }

        val sorted = canonicalSortAttachments(attachments, fullContentLength)
        if (pages.size == 1) return listOf(sorted)

        val buckets = List(pages.size) { mutableListOf<NoteAttachment>() }
        for (att in sorted) {
            val pos = resolvedAnchorOffset(att, fullContentLength)
            var assignedPage = pages.lastIndex
            for (i in 0 until pages.lastIndex) {
                val nextStart = pages[i + 1].startIndex
                if (pos < nextStart || (pos == nextStart && att.preferPreviousPage)) {
                    assignedPage = i
                    break
                }
            }
            buckets[assignedPage].add(att)
        }
        return buckets
    }

    /**
     * Returns the canonical IDs of all attachments in [allAttachments] that precede vs follow
     * the segment identified by [segmentKey] within the full document.
     */
    fun splitAttachmentIdsAroundSegmentKey(
        allAttachments: List<NoteAttachment>,
        contentLength: Int,
        segmentKey: String,
    ): Pair<Set<String>, Set<String>> {
        val sorted = canonicalSortAttachments(allAttachments, contentLength)
        if (sorted.isEmpty()) return emptySet<String>() to emptySet()
        if (segmentKey == START_SEGMENT_KEY) {
            return emptySet<String>() to sorted.mapTo(LinkedHashSet()) { it.id }
        }
        val afterIdx = sorted.indexOfFirst { segmentKeyAfter(it.id) == segmentKey }
        if (afterIdx < 0) {
            return sorted.mapTo(LinkedHashSet()) { it.id } to emptySet()
        }
        val before = sorted.subList(0, afterIdx + 1).mapTo(LinkedHashSet()) { it.id }
        val after = sorted.subList(afterIdx + 1, sorted.size).mapTo(LinkedHashSet()) { it.id }
        return before to after
    }

    /**
     * Applies a text edit inside [segment] and returns updated full content, spans, shifted
     * attachments, and global/local selection.
     */
    fun applySegmentTextEdit(
        fullContent: String,
        fullSpans: List<RichTextSpan>,
        allAttachments: List<NoteAttachment>,
        segment: InlineTextSegment,
        newDisplayText: String,
        oldLocalSelection: TextRange,
        newLocalSelection: TextRange,
        typingStyle: RichTextStyle,
        rangeReplacements: List<Triple<Int, Int, Int>>? = null,
        isHorizontalPageEdit: Boolean = false,
    ): InlineEditResult {
        val sortedAll = canonicalSortAttachments(allAttachments, fullContent.length)
        val (beforeIds, afterIds) = splitAttachmentIdsAroundSegmentKey(
            allAttachments = sortedAll,
            contentLength = fullContent.length,
            segmentKey = segment.stableKey,
        )
        val hasAttachmentBelowInFullDoc = afterIds.isNotEmpty()
        val hasAttachmentAboveInFullDoc = beforeIds.isNotEmpty()

        var workingContent = fullContent
        var workingSpans = fullSpans
        var workingAttachments = sortedAll.mapIndexed { idx, att ->
            att.copy(
                anchorOffset = resolvedAnchorOffset(att, fullContent.length),
                anchorOrder = idx,
            )
        }

        var safeRawStart = segment.rawStart.coerceIn(0, workingContent.length)
        var safeRawEnd = segment.rawEnd.coerceIn(safeRawStart, workingContent.length)

        // Special Horizontal page-bottom case: an attachment anchored at `page.endIndex + 1`
        // (after the inter-page `\n`) with `preferPreviousPage = true` gets clamped to
        // `page.endIndex` during page slicing. Advance past that single inter-page `\n` so
        // typing below the attachment inserts after the newline rather than gluing onto the
        // previous line.
        if (
            hasAttachmentAboveInFullDoc &&
            safeRawStart == safeRawEnd &&
            safeRawStart < workingContent.length &&
            workingContent[safeRawStart] == '\n'
        ) {
            val prevAttOffset = workingAttachments
                .lastOrNull { it.id in beforeIds }
                ?.anchorOffset
            if (prevAttOffset == safeRawStart + 1) {
                safeRawStart += 1
                safeRawEnd += 1
            }
        }

        // Safeguard for legacy end-anchored attachments (or any attachment directly touching
        // preceding non-newline text): ensure a structural `\n` separates the text above the
        // attachment from newly typed text below it so words never glue together.
        if (
            hasAttachmentAboveInFullDoc &&
            newDisplayText.isNotEmpty() &&
            safeRawStart > 0 &&
            workingContent[safeRawStart - 1] != '\n'
        ) {
            workingContent = workingContent.substring(0, safeRawStart) + "\n" + workingContent.substring(safeRawStart)
            workingSpans = RichTextSpanEngine.applyRangeReplacements(
                oldSpans = workingSpans,
                replacements = listOf(Triple(safeRawStart, safeRawStart, 1)),
                newTextLength = workingContent.length,
            )
            workingAttachments = workingAttachments.map { att ->
                if (att.anchorOffset >= safeRawStart) {
                    att.copy(anchorOffset = att.anchorOffset + 1)
                } else {
                    att
                }
            }
            safeRawStart += 1
            safeRawEnd += 1
        }

        // Determine raw replacement text for this segment
        val prevAttachment = if (hasAttachmentAboveInFullDoc) {
            workingAttachments.lastOrNull { it.id in beforeIds }
        } else {
            null
        }
        val nextAttachment = if (hasAttachmentBelowInFullDoc) {
            workingAttachments.firstOrNull { it.id in afterIds }
        } else {
            null
        }
        val hasDirectAttachmentAtRawEnd = nextAttachment != null &&
            (segment.hasTrailingSeparator || nextAttachment.anchorOffset == safeRawEnd)

        // Pressing Enter on an empty slot directly below a pinned end-of-page attachment right
        // before existing next-page text creates a single blank line at the top of the next page
        // with the cursor placed on that new blank line (not glued onto the next page's first word).
        val isPureNewlineFromEmptyInterPageSlot =
            isHorizontalPageEdit &&
                hasAttachmentAboveInFullDoc &&
                !hasDirectAttachmentAtRawEnd &&
                segment.rawStart == segment.rawEnd &&
                newDisplayText == "\n" &&
                safeRawEnd < workingContent.length &&
                workingContent[safeRawEnd] != '\n'

        // Clearing a pinned end-of-page attachment's trailing single line back to empty also
        // removes the single inter-page boundary `\n` that was added when text was first typed.
        val consumeClearedInterPageNewline =
            isHorizontalPageEdit &&
                prevAttachment != null &&
                prevAttachment.preferPreviousPage &&
                prevAttachment.hasTrailingLineOnPage &&
                !hasDirectAttachmentAtRawEnd &&
                newDisplayText.isEmpty() &&
                safeRawEnd < workingContent.length &&
                workingContent[safeRawEnd] == '\n' &&
                safeRawStart > 0 &&
                workingContent[safeRawStart - 1] == '\n'
        val effectiveRawEnd = if (consumeClearedInterPageNewline) safeRawEnd + 1 else safeRawEnd

        val needsInterPageBoundaryNewline =
            !hasDirectAttachmentAtRawEnd &&
                !isPureNewlineFromEmptyInterPageSlot &&
                hasAttachmentAboveInFullDoc &&
                segment.rawStart == segment.rawEnd &&
                newDisplayText.isNotEmpty() &&
                !newDisplayText.endsWith('\n') &&
                effectiveRawEnd < workingContent.length &&
                workingContent[effectiveRawEnd] != '\n'

        val needsTrailingBoundaryNewline = when {
            hasDirectAttachmentAtRawEnd -> newDisplayText.isNotEmpty()
            needsInterPageBoundaryNewline -> true
            else -> false
        }
        val newRawSlice = if (needsTrailingBoundaryNewline) {
            "$newDisplayText\n"
        } else {
            newDisplayText
        }

        val updatedContent = buildString(
            workingContent.length - (effectiveRawEnd - safeRawStart) + newRawSlice.length,
        ) {
            append(workingContent, 0, safeRawStart)
            append(newRawSlice)
            append(workingContent, effectiveRawEnd, workingContent.length)
        }
        val delta = newRawSlice.length - (effectiveRawEnd - safeRawStart)

        // Segment-local span update: keeps formatting strictly inside displayText (never coloring
        // the invisible structural separator `\n`) while shifting trailing spans by exact `delta`.
        val oldDisplayLen = segment.displayText.length
        val spansBefore = RichTextSpanEngine.sliceSpans(workingSpans, 0, safeRawStart)
        val oldSegSpans = RichTextSpanEngine.sliceSpans(
            workingSpans,
            safeRawStart,
            (safeRawStart + oldDisplayLen).coerceAtMost(workingContent.length),
        )
        val newSegSpans = if (rangeReplacements != null) {
            RichTextSpanEngine.applyRangeReplacements(
                oldSpans = oldSegSpans,
                replacements = rangeReplacements,
                newTextLength = newDisplayText.length,
            )
        } else {
            RichTextSpanEngine.applyTextEdit(
                oldText = segment.displayText,
                newText = newDisplayText,
                oldSpans = oldSegSpans,
                oldSelectionStart = oldLocalSelection.start,
                oldSelectionEnd = oldLocalSelection.end,
                newSelectionStart = newLocalSelection.start,
                newSelectionEnd = newLocalSelection.end,
                typingStyle = typingStyle,
            )
        }
        val rebasedSegSpans = newSegSpans.map {
            it.copy(start = it.start + safeRawStart, end = it.end + safeRawStart)
        }
        val spansAfter = RichTextSpanEngine.sliceSpans(workingSpans, effectiveRawEnd, workingContent.length).map {
            it.copy(start = it.start + effectiveRawEnd + delta, end = it.end + effectiveRawEnd + delta)
        }
        val updatedSpans = RichTextSpanEngine.normalize(
            spansBefore + rebasedSegSpans + spansAfter,
            updatedContent.length,
        )

        val prevAttId = prevAttachment?.id
        val nextTrailingLineFlag = when {
            prevAttachment == null || !prevAttachment.preferPreviousPage -> null
            newDisplayText.isEmpty() -> false
            !isHorizontalPageEdit -> null
            isPureNewlineFromEmptyInterPageSlot -> false
            newDisplayText.any { it != '\n' } -> true
            else -> prevAttachment.hasTrailingLineOnPage
        }

        val updatedAttachments = workingAttachments.map { att ->
            val shiftedOffset = if (att.id in afterIds) {
                (att.anchorOffset + delta).coerceIn(0, updatedContent.length)
            } else {
                att.anchorOffset.coerceIn(0, updatedContent.length)
            }
            val updatedTrailingFlag = if (att.id == prevAttId && nextTrailingLineFlag != null) {
                nextTrailingLineFlag
            } else {
                att.hasTrailingLineOnPage
            }
            att.copy(
                anchorOffset = shiftedOffset,
                hasTrailingLineOnPage = updatedTrailingFlag,
            )
        }

        val clampedLocalSel = TextRange(
            newLocalSelection.start.coerceIn(0, newDisplayText.length),
            newLocalSelection.end.coerceIn(0, newDisplayText.length),
        )
        val updatedGlobalSel = if (isPureNewlineFromEmptyInterPageSlot) {
            TextRange(safeRawStart.coerceIn(0, updatedContent.length))
        } else {
            TextRange(
                (safeRawStart + clampedLocalSel.start).coerceIn(0, updatedContent.length),
                (safeRawStart + clampedLocalSel.end).coerceIn(0, updatedContent.length),
            )
        }

        // Keep liveSlice.rawEnd strictly before any newly added inter-page `\n` so rapid keystrokes
        // before recomposition never overwrite the separator and glue text onto the next page.
        val resultRawEnd = if (needsInterPageBoundaryNewline) {
            safeRawStart + newDisplayText.length
        } else {
            safeRawStart + newRawSlice.length
        }
        val stayOnPinnedPage = isHorizontalPageEdit &&
            prevAttachment != null &&
            prevAttachment.preferPreviousPage &&
            newDisplayText.isEmpty() &&
            !isPureNewlineFromEmptyInterPageSlot

        return InlineEditResult(
            content = updatedContent,
            spans = updatedSpans,
            attachments = updatedAttachments,
            globalSelection = updatedGlobalSel,
            localSelection = clampedLocalSel,
            rawStart = safeRawStart,
            rawEnd = resultRawEnd,
            stayOnPinnedAttachmentPage = stayOnPinnedPage,
        )
    }

    /**
     * Inserts [newAttachment] directly at [cursorOffsetInSegment] inside [targetSegment],
     * splitting text cleanly with structural newlines, shifting spans and trailing attachments
     * losslessly, and returning the focus target directly below the newly inserted attachment.
     */
    fun insertAttachment(
        fullContent: String,
        fullSpans: List<RichTextSpan>,
        allAttachments: List<NoteAttachment>,
        newAttachment: NoteAttachment,
        targetSegment: InlineTextSegment,
        cursorOffsetInSegment: Int,
        preferPreviousPage: Boolean = false,
    ): InlineInsertAttachmentResult {
        val sortedAll = canonicalSortAttachments(allAttachments, fullContent.length)
        val (beforeIds, afterIds) = splitAttachmentIdsAroundSegmentKey(
            allAttachments = sortedAll,
            contentLength = fullContent.length,
            segmentKey = targetSegment.stableKey,
        )
        val hasAttachmentBelowInFullDoc = afterIds.isNotEmpty()
        val hasAttachmentAboveInFullDoc = beforeIds.isNotEmpty()

        var workingContent = fullContent
        var workingSpans = fullSpans
        var workingAttachments = sortedAll.mapIndexed { idx, att ->
            att.copy(
                anchorOffset = resolvedAnchorOffset(att, fullContent.length),
                anchorOrder = idx,
            )
        }

        var safeRawStart = targetSegment.rawStart.coerceIn(0, workingContent.length)
        var safeRawEnd = targetSegment.rawEnd.coerceIn(safeRawStart, workingContent.length)

        // Same Horizontal page-bottom boundary check as applySegmentTextEdit
        if (
            hasAttachmentAboveInFullDoc &&
            safeRawStart == safeRawEnd &&
            safeRawStart < workingContent.length &&
            workingContent[safeRawStart] == '\n'
        ) {
            val prevAttOffset = workingAttachments
                .lastOrNull { it.id in beforeIds }
                ?.anchorOffset
            if (prevAttOffset == safeRawStart + 1) {
                safeRawStart += 1
                safeRawEnd += 1
            }
        }

        val displayText = targetSegment.displayText
        val split = cursorOffsetInSegment.coerceIn(0, displayText.length)
        val beforeDisplay = displayText.substring(0, split)
        val afterDisplayRaw = displayText.substring(split)

        // Absorb a single boundary newline when splitting right before or right after a line break
        // so inserting an attachment between two lines never creates phantom blank lines.
        val consumedAfterLeadingNewline: Int
        val afterDisplay: String
        val beforeRaw: String

        when {
            beforeDisplay.isEmpty() -> {
                beforeRaw = ""
                consumedAfterLeadingNewline = 0
                afterDisplay = afterDisplayRaw
            }
            beforeDisplay.endsWith('\n') -> {
                // Existing trailing `\n` serves directly as the structural separator above attachment
                beforeRaw = beforeDisplay
                consumedAfterLeadingNewline = 0
                afterDisplay = afterDisplayRaw
            }
            afterDisplayRaw.startsWith('\n') -> {
                // Cursor was right before a line break (`Line1|\nLine2`) -> move that `\n` to structural separator
                beforeRaw = "$beforeDisplay\n"
                consumedAfterLeadingNewline = 1
                afterDisplay = afterDisplayRaw.drop(1)
            }
            else -> {
                // Cursor was at end of text or mid-line -> add 1 structural `\n`
                beforeRaw = "$beforeDisplay\n"
                consumedAfterLeadingNewline = 0
                afterDisplay = afterDisplayRaw
            }
        }

        val nextAttachment = if (hasAttachmentBelowInFullDoc) {
            workingAttachments.firstOrNull { it.id in afterIds }
        } else {
            null
        }
        val hasDirectAttachmentAtRawEnd = nextAttachment != null &&
            (targetSegment.hasTrailingSeparator || nextAttachment.anchorOffset == safeRawEnd)

        // If inserting at the very end of a non-last Horizontal page where the inter-page `\n`
        // already sits immediately at `safeRawEnd`, reuse that single `\n` instead of doubling it!
        val reuseTrailingInterPageNewline =
            !hasDirectAttachmentAtRawEnd &&
                afterDisplay.isEmpty() &&
                beforeRaw.endsWith('\n') &&
                !beforeDisplay.endsWith('\n') &&
                safeRawEnd < workingContent.length &&
                workingContent[safeRawEnd] == '\n'
        val effectiveRawEnd = if (reuseTrailingInterPageNewline) safeRawEnd + 1 else safeRawEnd

        val afterRaw = if (hasDirectAttachmentAtRawEnd && afterDisplay.isNotEmpty()) {
            "$afterDisplay\n"
        } else {
            afterDisplay
        }

        val replacement = beforeRaw + afterRaw
        val updatedContent = buildString(
            workingContent.length - (effectiveRawEnd - safeRawStart) + replacement.length,
        ) {
            append(workingContent, 0, safeRawStart)
            append(replacement)
            append(workingContent, effectiveRawEnd, workingContent.length)
        }

        val attachmentOffset = (safeRawStart + beforeRaw.length).coerceIn(0, updatedContent.length)
        val totalDelta = replacement.length - (effectiveRawEnd - safeRawStart)

        // Preserve all rich-text spans cleanly across the split
        val spansBeforeSeg = RichTextSpanEngine.sliceSpans(workingSpans, 0, safeRawStart)
        val beforeSegSpans = RichTextSpanEngine.sliceSpans(
            workingSpans,
            safeRawStart,
            (safeRawStart + split).coerceAtMost(workingContent.length),
        ).map { it.copy(start = it.start + safeRawStart, end = it.end + safeRawStart) }

        val afterDisplayOldStart = (safeRawStart + split + consumedAfterLeadingNewline)
            .coerceAtMost(workingContent.length)
        val afterDisplayOldEnd = (safeRawStart + displayText.length)
            .coerceAtMost(workingContent.length)
        val afterSegSpans = RichTextSpanEngine.sliceSpans(
            workingSpans,
            afterDisplayOldStart,
            afterDisplayOldEnd,
        ).map { it.copy(start = it.start + attachmentOffset, end = it.end + attachmentOffset) }

        val spansAfterSeg = RichTextSpanEngine.sliceSpans(
            workingSpans,
            effectiveRawEnd,
            workingContent.length,
        ).map { it.copy(start = it.start + effectiveRawEnd + totalDelta, end = it.end + effectiveRawEnd + totalDelta) }

        val updatedSpans = RichTextSpanEngine.normalize(
            spansBeforeSeg + beforeSegSpans + afterSegSpans + spansAfterSeg,
            updatedContent.length,
        )

        val beforeAttachments = workingAttachments
            .filter { it.id in beforeIds }
            .map { it.copy(anchorOffset = it.anchorOffset.coerceIn(0, updatedContent.length)) }
        val afterAttachments = workingAttachments
            .filter { it.id in afterIds }
            .map { it.copy(anchorOffset = (it.anchorOffset + totalDelta).coerceIn(0, updatedContent.length)) }

        val inheritTrailingLineFromPrev =
            preferPreviousPage &&
                beforeDisplay.isEmpty() &&
                afterDisplay.isNotEmpty() &&
                beforeAttachments.lastOrNull()?.let {
                    it.preferPreviousPage && it.hasTrailingLineOnPage && it.anchorOffset == attachmentOffset
                } == true

        val inserted = newAttachment.copy(
            anchorOffset = attachmentOffset,
            anchorOrder = beforeAttachments.size,
            preferPreviousPage = preferPreviousPage,
            hasTrailingLineOnPage = inheritTrailingLineFromPrev,
        )
        val finalAttachments = (beforeAttachments + inserted + afterAttachments).mapIndexed { idx, att ->
            att.copy(anchorOrder = idx)
        }
        val indexedInserted = finalAttachments[beforeAttachments.size]

        return InlineInsertAttachmentResult(
            content = updatedContent,
            spans = updatedSpans,
            attachments = finalAttachments,
            insertedAttachment = indexedInserted,
            focusSegmentIndex = beforeAttachments.size + 1,
            focusSegmentKey = segmentKeyAfter(indexedInserted.id),
            localSelection = TextRange(0),
            globalSelection = TextRange(attachmentOffset),
        )
    }

    /**
     * Removes the attachment with [attachmentId], cleaning up any trailing structural newline that
     * only existed to anchor a final attachment at the end of the note, and re-indexing `anchorOrder`.
     */
    fun removeAttachment(
        fullContent: String,
        fullSpans: List<RichTextSpan>,
        allAttachments: List<NoteAttachment>,
        attachmentId: String,
    ): InlineRemoveAttachmentResult {
        val sorted = canonicalSortAttachments(allAttachments, fullContent.length)
        val removeIdx = sorted.indexOfFirst { it.id == attachmentId }
        if (removeIdx < 0) {
            return InlineRemoveAttachmentResult(
                content = fullContent,
                spans = fullSpans,
                attachments = allAttachments,
                globalSelection = TextRange(fullContent.length),
            )
        }

        val target = sorted[removeIdx]
        val resolvedOffset = resolvedAnchorOffset(target, fullContent.length)
        val remaining = sorted.filterNot { it.id == attachmentId }
            .mapIndexed { idx, att ->
                att.copy(
                    anchorOffset = resolvedAnchorOffset(att, fullContent.length),
                    anchorOrder = idx,
                )
            }

        // If the removed attachment sat at the very end of the note right after a single trailing
        // structural `\n` (and no other attachment shares that exact trailing anchor), trim that
        // 1 trailing `\n` so the note doesn't accumulate stray blank lines.
        val anotherAtEnd = remaining.any { it.anchorOffset == fullContent.length }
        val trimTrailingNewline =
            resolvedOffset == fullContent.length &&
                !anotherAtEnd &&
                fullContent.isNotEmpty() &&
                fullContent.endsWith('\n')

        val updatedContent = if (trimTrailingNewline) fullContent.dropLast(1) else fullContent
        val updatedSpans = RichTextSpanEngine.normalize(fullSpans, updatedContent.length)
        val transferTrailingFlagIdx = if (target.hasTrailingLineOnPage) {
            remaining.indexOfLast { it.preferPreviousPage && it.anchorOffset == resolvedOffset }
        } else {
            -1
        }
        val clampedRemaining = remaining.mapIndexed { idx, att ->
            att.copy(
                anchorOffset = att.anchorOffset.coerceIn(0, updatedContent.length),
                hasTrailingLineOnPage = if (idx == transferTrailingFlagIdx) true else att.hasTrailingLineOnPage,
            )
        }
        val safeCursor = resolvedOffset.coerceIn(0, updatedContent.length)

        return InlineRemoveAttachmentResult(
            content = updatedContent,
            spans = updatedSpans,
            attachments = clampedRemaining,
            globalSelection = TextRange(safeCursor),
        )
    }

    /**
     * Resolves which text segment in [blocks] owns [globalOffset], preferring [preferredSegmentKey]
     * when multiple segments share the exact same boundary offset (e.g., empty slots adjacent to
     * attachments).
     */
    fun resolveSegmentForOffset(
        blocks: List<InlineDocumentBlock>,
        globalOffset: Int,
        preferredSegmentKey: String? = null,
    ): InlineTextSegment {
        val segments = blocks.mapNotNull { (it as? InlineDocumentBlock.TextBlock)?.segment }
        require(segments.isNotEmpty()) { "Inline document must always contain at least one text segment." }

        if (preferredSegmentKey != null) {
            segments.firstOrNull { it.stableKey == preferredSegmentKey }?.let { preferred ->
                val endEditable = preferred.rawStart + preferred.displayText.length
                if (globalOffset in preferred.rawStart..endEditable || globalOffset in preferred.rawStart..preferred.rawEnd) {
                    return preferred
                }
            }
        }

        // Prefer a segment whose visible editable range covers globalOffset
        segments.firstOrNull { seg ->
            val endEditable = seg.rawStart + seg.displayText.length
            globalOffset in seg.rawStart..endEditable
        }?.let { return it }

        segments.firstOrNull { seg ->
            globalOffset in seg.rawStart..seg.rawEnd
        }?.let { return it }

        return if (globalOffset <= segments.first().rawStart) segments.first() else segments.last()
    }
}
