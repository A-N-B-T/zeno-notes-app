package com.example.zenonotes.ui.util

import androidx.compose.ui.text.TextRange

enum class ActiveListKind {
    NONE,
    BULLET,
    NUMBERED,
}

data class ListEditResult(
    val text: String,
    val selection: TextRange,
)

/**
 * Pure text-transformation helper for bulleted (`• `) and numbered (`1. `, `2. `, …) lists
 * inside the Zeno note editor body field.
 */
object EditorListHelper {

    private val bulletLineRegex = Regex("^([ \\t]*)• (.*)$")
    private val emptyBulletLineRegex = Regex("^([ \\t]*)• ?$")
    private val numberedLineRegex = Regex("^([ \\t]*)(\\d+)\\. (.*)$")
    private val emptyNumberedLineRegex = Regex("^([ \\t]*)(\\d+)\\. ?$")

    /**
     * Detects whether the line at [cursorOffset] is currently a bulleted or numbered list line.
     */
    fun detectActiveListKind(text: String, cursorOffset: Int): ActiveListKind {
        if (text.isEmpty()) return ActiveListKind.NONE
        val (lineStart, lineEnd) = lineBoundsAt(text, cursorOffset)
        val line = text.substring(lineStart, lineEnd)
        return when {
            bulletLineRegex.matches(line) -> ActiveListKind.BULLET
            numberedLineRegex.matches(line) -> ActiveListKind.NUMBERED
            else -> ActiveListKind.NONE
        }
    }

    /**
     * Handles Enter key insertion for bulleted and numbered lists:
     * - Non-empty `• text` + Enter -> inserts `\n• ` on the new line.
     * - Empty `• ` + Enter -> removes the empty bullet prefix and exits list mode cleanly.
     * - Non-empty `N. text` + Enter -> inserts `\n(N+1). ` on the new line.
     * - Empty `N. ` + Enter -> removes the empty number prefix and exits list mode cleanly.
     *
     * Returns null if the edit is not a single Enter key press on a list line.
     */
    fun handleEnterContinuation(
        oldText: String,
        oldSelection: TextRange,
        newText: String,
        newSelection: TextRange,
    ): ListEditResult? {
        if (!newSelection.collapsed) return null
        val cursor = newSelection.start
        if (cursor < 1 || cursor > newText.length || newText[cursor - 1] != '\n') return null

        val oldStart = minOf(oldSelection.start, oldSelection.end).coerceIn(0, oldText.length)
        val oldEnd = maxOf(oldSelection.start, oldSelection.end).coerceIn(0, oldText.length)

        // Trailing text after cursor must match the text after old selection
        if (newText.substring(cursor) != oldText.substring(oldEnd)) return null

        // Exactly one new newline must have been introduced before the cursor
        val oldNewlines = countNewlines(oldText, 0, oldStart)
        val newNewlines = countNewlines(newText, 0, cursor)
        if (newNewlines != oldNewlines + 1) return null

        // Inspect the line immediately before the newly inserted '\n'
        val newlineIndex = cursor - 1
        val prevLineStart = if (newlineIndex == 0) {
            0
        } else {
            val idx = newText.lastIndexOf('\n', startIndex = newlineIndex - 1)
            if (idx < 0) 0 else idx + 1
        }
        val prevLine = newText.substring(prevLineStart, newlineIndex)

        // 1. Empty bullet line (`• ` or `•`) -> strip bullet & newline to exit list cleanly
        if (emptyBulletLineRegex.matches(prevLine)) {
            val updated = newText.removeRange(prevLineStart, cursor)
            return ListEditResult(
                text = updated,
                selection = TextRange(prevLineStart),
            )
        }

        // 2. Non-empty bullet line (`• text`) -> insert matching bullet on the new line
        val bulletMatch = bulletLineRegex.matchEntire(prevLine)
        if (bulletMatch != null) {
            val indent = bulletMatch.groupValues[1]
            val content = bulletMatch.groupValues[2]
            if (content.isBlank()) {
                val updated = newText.removeRange(prevLineStart, cursor)
                return ListEditResult(
                    text = updated,
                    selection = TextRange(prevLineStart),
                )
            }
            val prefix = "$indent• "
            val updated = newText.substring(0, cursor) + prefix + newText.substring(cursor)
            return ListEditResult(
                text = updated,
                selection = TextRange(cursor + prefix.length),
            )
        }

        // 3. Empty numbered line (`N. ` or `N.`) -> strip number prefix & newline to exit list cleanly
        if (emptyNumberedLineRegex.matches(prevLine)) {
            val updated = newText.removeRange(prevLineStart, cursor)
            return ListEditResult(
                text = updated,
                selection = TextRange(prevLineStart),
            )
        }

        // 4. Non-empty numbered line (`N. text`) -> insert `(N+1). ` on the new line
        val numberedMatch = numberedLineRegex.matchEntire(prevLine)
        if (numberedMatch != null) {
            val indent = numberedMatch.groupValues[1]
            val number = numberedMatch.groupValues[2].toIntOrNull() ?: return null
            val content = numberedMatch.groupValues[3]
            if (content.isBlank()) {
                val updated = newText.removeRange(prevLineStart, cursor)
                return ListEditResult(
                    text = updated,
                    selection = TextRange(prevLineStart),
                )
            }
            val prefix = "$indent${number + 1}. "
            val updated = newText.substring(0, cursor) + prefix + newText.substring(cursor)
            return ListEditResult(
                text = updated,
                selection = TextRange(cursor + prefix.length),
            )
        }

        return null
    }

    /**
     * Toggles bulleted list (`• `) on the current line (or across all selected lines).
     */
    fun toggleBulletList(text: String, selection: TextRange): ListEditResult {
        val selStart = minOf(selection.start, selection.end).coerceIn(0, text.length)
        val selEnd = maxOf(selection.start, selection.end).coerceIn(0, text.length)

        if (selStart == selEnd) {
            val (lineStart, lineEnd) = lineBoundsAt(text, selStart)
            val line = text.substring(lineStart, lineEnd)
            val bulletMatch = bulletLineRegex.matchEntire(line)
            if (bulletMatch != null) {
                val indent = bulletMatch.groupValues[1]
                val rest = bulletMatch.groupValues[2]
                val replacement = indent + rest
                val updated = text.replaceRange(lineStart, lineEnd, replacement)
                val removedLen = line.length - replacement.length
                val nextCursor = (selStart - removedLen).coerceAtLeast(lineStart + indent.length)
                return ListEditResult(updated, TextRange(nextCursor))
            }

            val numberedMatch = numberedLineRegex.matchEntire(line)
            if (numberedMatch != null) {
                val indent = numberedMatch.groupValues[1]
                val rest = numberedMatch.groupValues[3]
                val replacement = "$indent• $rest"
                val updated = text.replaceRange(lineStart, lineEnd, replacement)
                val delta = replacement.length - line.length
                val nextCursor = (selStart + delta).coerceIn(lineStart + indent.length + 2, lineStart + replacement.length)
                return ListEditResult(updated, TextRange(nextCursor))
            }

            val indent = leadingIndent(line)
            val rest = line.substring(indent.length)
            val replacement = "$indent• $rest"
            val updated = text.replaceRange(lineStart, lineEnd, replacement)
            val nextCursor = if (selStart <= lineStart + indent.length) {
                lineStart + indent.length + 2
            } else {
                selStart + 2
            }
            return ListEditResult(updated, TextRange(nextCursor.coerceIn(0, updated.length)))
        }

        // Multi-line selection toggle
        val blockStart = lineBoundsAt(text, selStart).first
        val endAnchor = if (selEnd > selStart && selEnd > 0 && text[selEnd - 1] == '\n') selEnd - 1 else selEnd
        val blockEnd = lineBoundsAt(text, endAnchor).second
        val lines = text.substring(blockStart, blockEnd).split('\n')
        val allBulleted = lines.all { bulletLineRegex.matches(it) }

        val transformed = lines.map { line ->
            if (allBulleted) {
                val m = bulletLineRegex.matchEntire(line)
                if (m != null) m.groupValues[1] + m.groupValues[2] else line
            } else {
                when {
                    bulletLineRegex.matches(line) -> line
                    numberedLineRegex.matches(line) -> {
                        val m = numberedLineRegex.matchEntire(line)!!
                        "${m.groupValues[1]}• ${m.groupValues[3]}"
                    }
                    else -> {
                        val indent = leadingIndent(line)
                        "$indent• ${line.substring(indent.length)}"
                    }
                }
            }
        }.joinToString("\n")

        val updated = text.replaceRange(blockStart, blockEnd, transformed)
        return ListEditResult(updated, TextRange(blockStart, blockStart + transformed.length))
    }

    /**
     * Toggles numbered list (`1. `, `2. `, …) on the current line (or across all selected lines).
     */
    fun toggleNumberedList(text: String, selection: TextRange): ListEditResult {
        val selStart = minOf(selection.start, selection.end).coerceIn(0, text.length)
        val selEnd = maxOf(selection.start, selection.end).coerceIn(0, text.length)

        if (selStart == selEnd) {
            val (lineStart, lineEnd) = lineBoundsAt(text, selStart)
            val line = text.substring(lineStart, lineEnd)
            val numberedMatch = numberedLineRegex.matchEntire(line)
            if (numberedMatch != null) {
                val indent = numberedMatch.groupValues[1]
                val rest = numberedMatch.groupValues[3]
                val replacement = indent + rest
                val updated = text.replaceRange(lineStart, lineEnd, replacement)
                val removedLen = line.length - replacement.length
                val nextCursor = (selStart - removedLen).coerceAtLeast(lineStart + indent.length)
                return ListEditResult(updated, TextRange(nextCursor))
            }

            val indent = leadingIndent(line)
            val nextNumber = resolveStartingNumber(text, lineStart, indent)
            val prefix = "$indent$nextNumber. "

            val bulletMatch = bulletLineRegex.matchEntire(line)
            if (bulletMatch != null) {
                val rest = bulletMatch.groupValues[2]
                val replacement = "$prefix$rest"
                val updated = text.replaceRange(lineStart, lineEnd, replacement)
                val delta = replacement.length - line.length
                val nextCursor = (selStart + delta).coerceIn(lineStart + prefix.length, lineStart + replacement.length)
                return ListEditResult(updated, TextRange(nextCursor))
            }

            val rest = line.substring(indent.length)
            val replacement = "$prefix$rest"
            val updated = text.replaceRange(lineStart, lineEnd, replacement)
            val prefixAddedLen = prefix.length - indent.length
            val nextCursor = if (selStart <= lineStart + indent.length) {
                lineStart + prefix.length
            } else {
                selStart + prefixAddedLen
            }
            return ListEditResult(updated, TextRange(nextCursor.coerceIn(0, updated.length)))
        }

        // Multi-line selection toggle
        val blockStart = lineBoundsAt(text, selStart).first
        val endAnchor = if (selEnd > selStart && selEnd > 0 && text[selEnd - 1] == '\n') selEnd - 1 else selEnd
        val blockEnd = lineBoundsAt(text, endAnchor).second
        val lines = text.substring(blockStart, blockEnd).split('\n')
        val allNumbered = lines.all { numberedLineRegex.matches(it) }

        val firstIndent = leadingIndent(lines.firstOrNull().orEmpty())
        var counter = resolveStartingNumber(text, blockStart, firstIndent)
        val transformed = lines.map { line ->
            if (allNumbered) {
                val m = numberedLineRegex.matchEntire(line)
                if (m != null) m.groupValues[1] + m.groupValues[3] else line
            } else {
                val num = counter++
                when {
                    numberedLineRegex.matches(line) -> {
                        val m = numberedLineRegex.matchEntire(line)!!
                        "${m.groupValues[1]}$num. ${m.groupValues[3]}"
                    }
                    bulletLineRegex.matches(line) -> {
                        val m = bulletLineRegex.matchEntire(line)!!
                        "${m.groupValues[1]}$num. ${m.groupValues[2]}"
                    }
                    else -> {
                        val indent = leadingIndent(line)
                        "$indent$num. ${line.substring(indent.length)}"
                    }
                }
            }
        }.joinToString("\n")

        val updated = text.replaceRange(blockStart, blockEnd, transformed)
        return ListEditResult(updated, TextRange(blockStart, blockStart + transformed.length))
    }

    private fun resolveStartingNumber(text: String, currentLineStart: Int, currentIndent: String): Int {
        if (currentLineStart <= 0) return 1
        val prevLineEnd = currentLineStart - 1
        val prevLineStart = if (prevLineEnd == 0) {
            0
        } else {
            val idx = text.lastIndexOf('\n', startIndex = prevLineEnd - 1)
            if (idx < 0) 0 else idx + 1
        }
        val prevLine = text.substring(prevLineStart, prevLineEnd)
        val match = numberedLineRegex.matchEntire(prevLine) ?: return 1
        if (match.groupValues[1] != currentIndent) return 1
        return (match.groupValues[2].toIntOrNull() ?: 0) + 1
    }

    private fun lineBoundsAt(text: String, offset: Int): Pair<Int, Int> {
        val safe = offset.coerceIn(0, text.length)
        val start = if (safe == 0) {
            0
        } else {
            val idx = text.lastIndexOf('\n', startIndex = safe - 1)
            if (idx < 0) 0 else idx + 1
        }
        val end = text.indexOf('\n', startIndex = safe).let { if (it < 0) text.length else it }
        return start to end
    }

    private fun leadingIndent(line: String): String {
        var i = 0
        while (i < line.length && (line[i] == ' ' || line[i] == '\t')) {
            i++
        }
        return line.substring(0, i)
    }

    private fun countNewlines(text: String, start: Int, end: Int): Int {
        var count = 0
        for (i in start until end) {
            if (text[i] == '\n') count++
        }
        return count
    }
}
