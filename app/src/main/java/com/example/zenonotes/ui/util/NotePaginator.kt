package com.example.zenonotes.ui.util

import kotlin.math.ceil

data class NotePage(
    val pageIndex: Int,
    val startIndex: Int,
    val endIndex: Int,
    val text: String,
    val isFirstPage: Boolean,
    val trailingAttachmentOverflowLineStart: Int? = null,
)

data class MeasuredVisualLine(
    val start: Int,
    val end: Int,
    val topPx: Float,
    val bottomPx: Float,
)

/**
 * Splits note body text into balanced horizontal book-style pages while tracking
 * exact character offsets into the full note string for lossless editing and
 * accurate Find-in-note page navigation.
 */
object NotePaginator {

    /**
     * Paginates [content] using exact visual line bounds produced by Compose's `TextMeasurer`
     * so every page fills cleanly down to the bottom margin with zero oversized gaps regardless
     * of font size, variable-width characters, rich-text spans, or blank lines.
     */
    fun paginateByLineMetrics(
        content: String,
        lines: List<MeasuredVisualLine>,
        firstPageMaxHeightPx: Float,
        subsequentPageMaxHeightPx: Float,
        pinnedAttachmentOffsets: Set<Int> = emptySet(),
        pinnedTrailingLineOffsets: Set<Int> = emptySet(),
        preserveLeadingBlankAtOffset: Int? = null,
    ): List<NotePage> {
        if (content.isEmpty() || lines.isEmpty()) {
            return listOf(
                NotePage(
                    pageIndex = 0,
                    startIndex = 0,
                    endIndex = 0,
                    text = "",
                    isFirstPage = true,
                ),
            )
        }

        val safeFirstHeight = firstPageMaxHeightPx.coerceAtLeast(1f)
        val safeNextHeight = subsequentPageMaxHeightPx.coerceAtLeast(1f)
        val pages = mutableListOf<NotePage>()
        var lineIndex = 0

        while (lineIndex < lines.size) {
            val isFirst = pages.isEmpty()

            // Skip inter-page leading blank lines on pages 2..N (unless it is the final empty line
            // created by pressing Enter past a full page, or the actively focused blank line just
            // created by pressing Enter at a page boundary) so pages start cleanly at the top margin.
            if (!isFirst) {
                while (lineIndex < lines.lastIndex) {
                    val s = lines[lineIndex].start.coerceIn(0, content.length)
                    val e = lines[lineIndex].end.coerceIn(s, content.length)
                    if (preserveLeadingBlankAtOffset != null && preserveLeadingBlankAtOffset in s until e) {
                        break
                    }
                    if (s < e && content.substring(s, e).all { it == '\n' || it == ' ' }) {
                        lineIndex++
                    } else {
                        break
                    }
                }
            }

            val maxHeightPx = if (isFirst) safeFirstHeight else safeNextHeight
            val firstLineIndex = lineIndex
            val pageTopPx = lines[firstLineIndex].topPx
            var lastFittingLine = firstLineIndex

            var probe = firstLineIndex + 1
            while (probe < lines.size) {
                if (lines[probe].bottomPx - pageTopPx <= maxHeightPx + 0.5f) {
                    lastFittingLine = probe
                    probe++
                } else {
                    break
                }
            }

            // Allow a single trailing visual line directly beneath a pinned end-of-page attachment
            // (and keep an empty trailing slot at content.length after inserting an attachment at
            // the end of a full last page) so typing on that line stays on the current page while
            // anything after that line overflows cleanly to the next page.
            var trailingAttachmentOverflowLineStart: Int? = null
            if (lastFittingLine + 1 < lines.size) {
                val nextLine = lines[lastFittingLine + 1]
                val nextStart = nextLine.start.coerceIn(0, content.length)
                val nextEnd = nextLine.end.coerceIn(nextStart, content.length)
                val isFinalEmptyPinnedSlot =
                    lastFittingLine + 1 == lines.lastIndex &&
                        nextStart == content.length &&
                        nextEnd == content.length &&
                        nextStart in pinnedAttachmentOffsets
                val isPinnedTrailingLine = nextStart in pinnedTrailingLineOffsets
                if (isPinnedTrailingLine || isFinalEmptyPinnedSlot) {
                    lastFittingLine += 1
                    if (isPinnedTrailingLine) {
                        trailingAttachmentOverflowLineStart = nextStart
                    }
                }
            }

            val pageStart = lines[firstLineIndex].start.coerceIn(0, content.length)
            val rawEnd = lines[lastFittingLine].end.coerceIn(pageStart, content.length)
            val hasMoreLines = lastFittingLine + 1 < lines.size

            val visibleEnd = if (!hasMoreLines) {
                content.length
            } else {
                var end = rawEnd
                while (end > pageStart && (content[end - 1] == '\n' || content[end - 1] == ' ')) {
                    end--
                }
                if (end == pageStart) rawEnd else end
            }

            pages.add(
                NotePage(
                    pageIndex = pages.size,
                    startIndex = pageStart,
                    endIndex = visibleEnd,
                    text = content.substring(pageStart, visibleEnd),
                    isFirstPage = isFirst,
                    trailingAttachmentOverflowLineStart = trailingAttachmentOverflowLineStart,
                ),
            )

            lineIndex = lastFittingLine + 1
        }

        return pages
    }

    fun paginate(
        content: String,
        charsPerLine: Int = 38,
        firstPageLines: Int = 14,
        subsequentPageLines: Int = 19,
    ): List<NotePage> {
        val safeCharsPerLine = charsPerLine.coerceAtLeast(16)
        val safeFirstLines = firstPageLines.coerceAtLeast(5)
        val safeNextLines = subsequentPageLines.coerceAtLeast(8)

        if (content.isEmpty()) {
            return listOf(
                NotePage(
                    pageIndex = 0,
                    startIndex = 0,
                    endIndex = 0,
                    text = "",
                    isFirstPage = true,
                ),
            )
        }

        val pages = mutableListOf<NotePage>()
        var cursor = 0
        val totalLength = content.length

        while (cursor < totalLength) {
            val isFirst = pages.isEmpty()
            val maxLines = if (isFirst) safeFirstLines else safeNextLines

            // Skip inter-page leading whitespace on pages 2..N so each page starts cleanly
            var pageStart = cursor
            if (!isFirst) {
                while (pageStart < totalLength && (content[pageStart] == '\n' || content[pageStart] == ' ')) {
                    pageStart++
                }
                if (pageStart >= totalLength) break
            }

            val end = findPageEnd(
                content = content,
                start = pageStart,
                charsPerLine = safeCharsPerLine,
                maxLines = maxLines,
            )

            // Trim trailing separator whitespace at the split boundary (only when another page follows)
            var visibleEnd = end
            if (end < totalLength) {
                while (visibleEnd > pageStart && (content[visibleEnd - 1] == '\n' || content[visibleEnd - 1] == ' ')) {
                    visibleEnd--
                }
                if (visibleEnd == pageStart) {
                    visibleEnd = end
                }
            }

            pages.add(
                NotePage(
                    pageIndex = pages.size,
                    startIndex = pageStart,
                    endIndex = visibleEnd,
                    text = content.substring(pageStart, visibleEnd),
                    isFirstPage = isFirst,
                ),
            )

            cursor = end
        }

        if (pages.isEmpty()) {
            pages.add(
                NotePage(
                    pageIndex = 0,
                    startIndex = 0,
                    endIndex = content.length,
                    text = content,
                    isFirstPage = true,
                ),
            )
        }

        return pages
    }

    /**
     * Splices an edit made on [page] back into [fullContent] without disturbing
     * surrounding pages or paragraph separators.
     */
    fun applyPageEdit(
        fullContent: String,
        page: NotePage,
        updatedPageText: String,
    ): String {
        val safeStart = page.startIndex.coerceIn(0, fullContent.length)
        val safeEnd = page.endIndex.coerceIn(safeStart, fullContent.length)
        return buildString(fullContent.length - (safeEnd - safeStart) + updatedPageText.length) {
            append(fullContent, 0, safeStart)
            append(updatedPageText)
            append(fullContent, safeEnd, fullContent.length)
        }
    }

    fun pageIndexForContentOffset(pages: List<NotePage>, offset: Int): Int {
        if (pages.isEmpty()) return 0
        val direct = pages.indexOfFirst { offset >= it.startIndex && offset < it.endIndex }
        if (direct >= 0) return direct
        val lastBefore = pages.indexOfLast { offset >= it.startIndex }
        return if (lastBefore >= 0) lastBefore else 0
    }

    private fun findPageEnd(
        content: String,
        start: Int,
        charsPerLine: Int,
        maxLines: Int,
    ): Int {
        val total = content.length
        var index = start
        var usedLines = 0
        var lastParagraphBreak = -1
        var linesAtLastParagraphBreak = 0
        var lastLineBreak = -1

        while (index < total) {
            val nextNewline = content.indexOf('\n', startIndex = index)
            val lineEnd = if (nextNewline >= 0) nextNewline else total
            val lineLen = lineEnd - index
            val visualLines = if (lineLen == 0) 1 else ceil(lineLen.toDouble() / charsPerLine.toDouble()).toInt()

            if (usedLines + visualLines <= maxLines) {
                usedLines += visualLines
                index = if (nextNewline >= 0) nextNewline + 1 else total
                if (nextNewline >= 0) {
                    lastLineBreak = index
                    if (lineLen == 0 || (index < total && content[index] == '\n')) {
                        lastParagraphBreak = index
                        linesAtLastParagraphBreak = usedLines
                    }
                }
                if (usedLines == maxLines) {
                    return index
                }
            } else {
                val remainingLines = maxLines - usedLines
                // Only break early at a paragraph break if that break itself sits near the bottom of the page
                if (lastParagraphBreak > start && linesAtLastParagraphBreak >= (maxLines * 0.88f).toInt()) {
                    return lastParagraphBreak
                }
                if (remainingLines <= 0) {
                    return if (lastLineBreak > start) lastLineBreak else index.coerceAtLeast(start + 1)
                }

                // Fit as many whole words from the current paragraph as fit in remainingLines
                val maxCharsFit = (remainingLines * charsPerLine).coerceAtLeast(1)
                val hardLimit = (index + maxCharsFit).coerceAtMost(lineEnd)
                if (hardLimit >= lineEnd) {
                    return if (nextNewline >= 0) nextNewline + 1 else total
                }

                val wordBreak = content.lastIndexOf(' ', startIndex = hardLimit)
                return when {
                    wordBreak > index -> wordBreak + 1
                    lastLineBreak > start -> lastLineBreak
                    else -> hardLimit.coerceAtLeast(start + 1)
                }
            }
        }
        return total
    }
}
