package com.example.zenonotes.ui.util

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

enum class ActiveListKind {
    NONE,
    BULLET,
    NUMBERED,
}

data class ListEditResult(
    val text: String,
    val selection: TextRange,
    val insertedPrefix: String = "",
    /**
     * Exact non-overlapping `(start, oldEnd, newLen)` replacements relative to the input text,
     * allowing [com.example.zenonotes.data.local.RichTextSpanEngine.applyRangeReplacements] to
     * shift spans losslessly across single-line and multi-line list/indent operations.
     */
    val rangeReplacements: List<Triple<Int, Int, Int>> = emptyList(),
)

/**
 * Snapshot of a programmatic text rewrite (e.g., auto-inserting `4. ` or `• ` on Enter, exiting
 * an empty list line, toggling lists, or indenting/outdenting) used to protect against stale
 * pre-rewrite `InputConnection` callbacks (such as Samsung Keyboard / Gboard `finishComposingText()`
 * or queued keystrokes arriving before Compose's `SideEffect` + `IMM.restartInput` completes).
 */
data class PendingImeRewrite(
    val preRewriteText: String,
    val preRewriteCursor: Int,
    val rewrittenText: String,
    val rewrittenSelection: TextRange,
    val insertedPrefix: String = "",
    val createdAtMs: Long,
)

sealed interface ImeRewriteReconciliation {
    /** Incoming matches the post-rewrite buffer normally; clear guard and process incoming normally. */
    data object Synced : ImeRewriteReconciliation

    /** Incoming is a stale IME echo on the pre-rewrite buffer; ignore and force IME resync. */
    data object IgnoreStaleEcho : ImeRewriteReconciliation

    /** Incoming applied a user edit or autocorrect onto the stale pre-rewrite buffer; rebase it. */
    data class Rebased(
        val value: TextFieldValue,
        val updatedGuard: PendingImeRewrite?,
    ) : ImeRewriteReconciliation
}

/**
 * Pure text-transformation helper for bulleted (`• `), numbered (`1. `, `2. `, …), and
 * indented/outdented lines inside the Zeno note editor body field.
 */
object EditorListHelper {

    internal const val IME_REWRITE_GUARD_WINDOW_MS = 380L
    private const val INDENT_SPACES = "    "

    // Accept regular space or non-breaking space (\u00A0) emitted by some Android IMEs
    private val bulletLineRegex = Regex("^([ \\t]*)•[ \\u00A0](.*)$")
    private val emptyBulletLineRegex = Regex("^([ \\t]*)•[ \\u00A0]?$")
    private val numberedLineRegex = Regex("^([ \\t]*)(\\d+)\\.[ \\u00A0](.*)$")
    private val emptyNumberedLineRegex = Regex("^([ \\t]*)(\\d+)\\.[ \\u00A0]?$")

    /**
     * Reconciles an incoming `BasicTextField` [TextFieldValue] against an active [PendingImeRewrite].
     * Prevents Samsung Keyboard / Gboard `finishComposingText()` or stale-buffer keystrokes from
     * erasing newly inserted list prefixes (`4. `, `• `) or resetting active formatting styles.
     */
    fun reconcileIncomingAfterRewrite(
        guard: PendingImeRewrite?,
        incoming: TextFieldValue,
        nowMs: Long,
    ): ImeRewriteReconciliation {
        if (guard == null) return ImeRewriteReconciliation.Synced
        if (nowMs - guard.createdAtMs > IME_REWRITE_GUARD_WINDOW_MS) {
            return ImeRewriteReconciliation.Synced
        }

        // Already synced with the rewritten buffer (e.g. selection move or normal post-resync event)
        if (incoming.text == guard.rewrittenText) {
            return ImeRewriteReconciliation.Synced
        }

        // Case 1: Exact stale IME echo (e.g. finishComposingText() firing on EditProcessor's pre-rewrite buffer)
        // Checked BEFORE rwHead/rwTail so empty-list exit & outdent echoes are caught too.
        if (incoming.text == guard.preRewriteText) {
            return ImeRewriteReconciliation.IgnoreStaleEcho
        }

        // Fast-path check: incoming is clearly a normal user edit applied ON TOP of rewrittenText
        val rwCursor = guard.rewrittenSelection.end.coerceIn(0, guard.rewrittenText.length)
        val rwHead = guard.rewrittenText.substring(0, rwCursor)
        val rwTail = guard.rewrittenText.substring(rwCursor)
        if (
            incoming.text.length >= guard.rewrittenText.length &&
            incoming.text.startsWith(rwHead) &&
            incoming.text.endsWith(rwTail)
        ) {
            return ImeRewriteReconciliation.Synced
        }

        // Only attempt stale-buffer rebasing when we inserted a list prefix (e.g. "• " or "4. ")
        if (guard.insertedPrefix.isNotEmpty() && incoming.selection.collapsed) {
            val preCursor = guard.preRewriteCursor.coerceIn(0, guard.preRewriteText.length)
            val preHead = guard.preRewriteText.substring(0, preCursor)
            val preTail = guard.preRewriteText.substring(preCursor)
            val inCursor = incoming.selection.start.coerceIn(0, incoming.text.length)

            // Case 2: User typed character(s) (or pressed Enter again) on top of the stale pre-rewrite buffer.
            // First exclude genuine Backspace inside the newly inserted prefix (e.g. "4. " -> "4." or "• " -> "•").
            if (
                incoming.text.length > guard.preRewriteText.length &&
                incoming.text.startsWith(preHead) &&
                incoming.text.endsWith(preTail) &&
                inCursor >= preHead.length &&
                inCursor <= incoming.text.length - preTail.length
            ) {
                val typed = incoming.text.substring(preHead.length, incoming.text.length - preTail.length)
                if (
                    incoming.text.length < guard.rewrittenText.length &&
                    guard.insertedPrefix.startsWith(typed)
                ) {
                    return ImeRewriteReconciliation.Synced
                }
                if (typed.isNotEmpty()) {
                    val rebasedText = rwHead + typed + rwTail
                    val typedBeforeCursor = (inCursor - preHead.length).coerceIn(0, typed.length)
                    val rebasedCursor = rwHead.length + typedBeforeCursor
                    val rebasedValue = TextFieldValue(rebasedText, TextRange(rebasedCursor))
                    val nextGuard = PendingImeRewrite(
                        preRewriteText = incoming.text,
                        preRewriteCursor = inCursor,
                        rewrittenText = rebasedText,
                        rewrittenSelection = TextRange(rebasedCursor),
                        insertedPrefix = guard.insertedPrefix,
                        createdAtMs = nowMs,
                    )
                    return ImeRewriteReconciliation.Rebased(rebasedValue, nextGuard)
                }
            }

            // Case 3: Stale IME buffer autocorrected/committed the composing word right before '\n'
            // (so text before '\n' changed slightly, trailing text matches, newline count matches,
            // and the inserted prefix is still missing after '\n').
            if (
                inCursor > 0 &&
                incoming.text[inCursor - 1] == '\n' &&
                incoming.text.substring(inCursor) == preTail &&
                countNewlines(incoming.text, 0, inCursor) == countNewlines(guard.preRewriteText, 0, preCursor)
            ) {
                val rebasedText = incoming.text.substring(0, inCursor) + guard.insertedPrefix + preTail
                val rebasedCursor = inCursor + guard.insertedPrefix.length
                val rebasedValue = TextFieldValue(rebasedText, TextRange(rebasedCursor))
                val nextGuard = PendingImeRewrite(
                    preRewriteText = incoming.text,
                    preRewriteCursor = inCursor,
                    rewrittenText = rebasedText,
                    rewrittenSelection = TextRange(rebasedCursor),
                    insertedPrefix = guard.insertedPrefix,
                    createdAtMs = nowMs,
                )
                return ImeRewriteReconciliation.Rebased(rebasedValue, nextGuard)
            }
        }

        return ImeRewriteReconciliation.Synced
    }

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
     * - Non-empty `• text` + Enter -> inserts `• ` on the new line.
     * - Empty `• ` + Enter -> removes the empty bullet prefix and exits list mode cleanly.
     * - Non-empty `N. text` + Enter -> inserts `(N+1). ` on the new line (and renumbers any
     *   contiguous subsequent numbered lines at the same indent when inserting mid-list).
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
        if (cursor < 1 || cursor > newText.length) return null

        val oldStart = minOf(oldSelection.start, oldSelection.end).coerceIn(0, oldText.length)
        val oldEnd = maxOf(oldSelection.start, oldSelection.end).coerceIn(0, oldText.length)

        // Trailing text after cursor must match the text after old selection
        if (newText.substring(cursor) != oldText.substring(oldEnd)) return null

        // Exactly one new newline must have been introduced before the cursor
        val oldNewlines = countNewlines(oldText, 0, oldStart)
        val newNewlines = countNewlines(newText, 0, cursor)
        if (newNewlines != oldNewlines + 1) return null

        // Locate the newly inserted '\n' (supports both plain Enter and fast IME-batched Enter + 1..4 chars)
        val newlineIndex = newText.lastIndexOf('\n', startIndex = cursor - 1)
        if (newlineIndex < 0) return null
        val insertPos = newlineIndex + 1
        val typedAfterNewlineLen = cursor - insertPos
        if (typedAfterNewlineLen > 4) return null

        // Inspect the line immediately before the newly inserted '\n'
        val prevLineStart = if (newlineIndex == 0) {
            0
        } else {
            val idx = newText.lastIndexOf('\n', startIndex = newlineIndex - 1)
            if (idx < 0) 0 else idx + 1
        }
        val prevLine = newText.substring(prevLineStart, newlineIndex)

        // 1. Empty bullet line (`• ` or `•`) -> strip bullet & newline to exit list cleanly
        if (emptyBulletLineRegex.matches(prevLine)) {
            val updated = newText.removeRange(prevLineStart, insertPos)
            return ListEditResult(
                text = updated,
                selection = TextRange(prevLineStart + typedAfterNewlineLen),
                insertedPrefix = "",
                rangeReplacements = listOf(Triple(prevLineStart, insertPos, 0)),
            )
        }

        // 2. Non-empty bullet line (`• text`) -> insert matching bullet on the new line
        val bulletMatch = bulletLineRegex.matchEntire(prevLine)
        if (bulletMatch != null) {
            val indent = bulletMatch.groupValues[1]
            val content = bulletMatch.groupValues[2]
            if (content.isBlank()) {
                val updated = newText.removeRange(prevLineStart, insertPos)
                return ListEditResult(
                    text = updated,
                    selection = TextRange(prevLineStart + typedAfterNewlineLen),
                    insertedPrefix = "",
                    rangeReplacements = listOf(Triple(prevLineStart, insertPos, 0)),
                )
            }
            val prefix = "$indent• "
            val updated = newText.substring(0, insertPos) + prefix + newText.substring(insertPos)
            return ListEditResult(
                text = updated,
                selection = TextRange(cursor + prefix.length),
                insertedPrefix = prefix,
                rangeReplacements = listOf(Triple(insertPos, insertPos, prefix.length)),
            )
        }

        // 3. Empty numbered line (`N. ` or `N.`) -> strip number prefix & newline to exit list cleanly
        if (emptyNumberedLineRegex.matches(prevLine)) {
            val updated = newText.removeRange(prevLineStart, insertPos)
            return ListEditResult(
                text = updated,
                selection = TextRange(prevLineStart + typedAfterNewlineLen),
                insertedPrefix = "",
                rangeReplacements = listOf(Triple(prevLineStart, insertPos, 0)),
            )
        }

        // 4. Non-empty numbered line (`N. text`) -> insert `(N+1). ` on the new line
        val numberedMatch = numberedLineRegex.matchEntire(prevLine)
        if (numberedMatch != null) {
            val indent = numberedMatch.groupValues[1]
            val number = numberedMatch.groupValues[2].toIntOrNull() ?: return null
            val content = numberedMatch.groupValues[3]
            if (content.isBlank()) {
                val updated = newText.removeRange(prevLineStart, insertPos)
                return ListEditResult(
                    text = updated,
                    selection = TextRange(prevLineStart + typedAfterNewlineLen),
                    insertedPrefix = "",
                    rangeReplacements = listOf(Triple(prevLineStart, insertPos, 0)),
                )
            }
            val nextNum = number + 1
            val prefix = "$indent$nextNum. "
            val replacements = mutableListOf(Triple(insertPos, insertPos, prefix.length))
            val builder = StringBuilder(newText.length + prefix.length + 16)
            builder.append(newText, 0, insertPos)
            builder.append(prefix)

            // If inserting in the middle of an existing numbered list, keep subsequent contiguous
            // items at the same indent cleanly renumbered (e.g. 2. -> 3., 3. -> 4.)
            val afterInsert = newText.substring(insertPos)
            val firstNlAfter = afterInsert.indexOf('\n')
            if (firstNlAfter >= 0) {
                // Keep the trailing portion of the split line untouched
                builder.append(afterInsert, 0, firstNlAfter + 1)
                var scanOffset = insertPos + firstNlAfter + 1
                var expectedNext = nextNum + 1
                while (scanOffset <= newText.length) {
                    val lineNl = newText.indexOf('\n', startIndex = scanOffset)
                    val lineEnd = if (lineNl < 0) newText.length else lineNl
                    val line = newText.substring(scanOffset, lineEnd)
                    val subMatch = numberedLineRegex.matchEntire(line)
                    if (subMatch != null && subMatch.groupValues[1] == indent) {
                        val oldNumStr = subMatch.groupValues[2]
                        val newNumStr = expectedNext.toString()
                        val numStart = scanOffset + indent.length
                        val numEnd = numStart + oldNumStr.length
                        if (oldNumStr != newNumStr) {
                            replacements.add(Triple(numStart, numEnd, newNumStr.length))
                        }
                        builder.append(indent)
                        builder.append(newNumStr)
                        builder.append(newText, numEnd, lineEnd)
                        if (lineNl >= 0) builder.append('\n')
                        expectedNext++
                        if (lineNl < 0) {
                            scanOffset = newText.length + 1
                            break
                        }
                        scanOffset = lineNl + 1
                    } else {
                        builder.append(newText, scanOffset, newText.length)
                        break
                    }
                }
            } else {
                builder.append(afterInsert)
            }

            return ListEditResult(
                text = builder.toString(),
                selection = TextRange(cursor + prefix.length),
                insertedPrefix = prefix,
                rangeReplacements = replacements,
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
                val prefixStart = lineStart + indent.length
                val prefixLen = line.length - indent.length - rest.length
                val replacement = indent + rest
                val updated = text.replaceRange(lineStart, lineEnd, replacement)
                val nextCursor = (selStart - prefixLen).coerceAtLeast(prefixStart)
                return ListEditResult(
                    text = updated,
                    selection = TextRange(nextCursor),
                    rangeReplacements = listOf(Triple(prefixStart, prefixStart + prefixLen, 0)),
                )
            }

            val numberedMatch = numberedLineRegex.matchEntire(line)
            if (numberedMatch != null) {
                val indent = numberedMatch.groupValues[1]
                val rest = numberedMatch.groupValues[3]
                val prefixStart = lineStart + indent.length
                val oldPrefixLen = line.length - indent.length - rest.length
                val replacement = "$indent• $rest"
                val updated = text.replaceRange(lineStart, lineEnd, replacement)
                val delta = 2 - oldPrefixLen
                val nextCursor = (selStart + delta).coerceIn(prefixStart + 2, lineStart + replacement.length)
                return ListEditResult(
                    text = updated,
                    selection = TextRange(nextCursor),
                    rangeReplacements = listOf(Triple(prefixStart, prefixStart + oldPrefixLen, 2)),
                )
            }

            val indent = leadingIndent(line)
            val prefixStart = lineStart + indent.length
            val rest = line.substring(indent.length)
            val replacement = "$indent• $rest"
            val updated = text.replaceRange(lineStart, lineEnd, replacement)
            val nextCursor = if (selStart <= prefixStart) {
                prefixStart + 2
            } else {
                selStart + 2
            }
            return ListEditResult(
                text = updated,
                selection = TextRange(nextCursor.coerceIn(0, updated.length)),
                insertedPrefix = "• ",
                rangeReplacements = listOf(Triple(prefixStart, prefixStart, 2)),
            )
        }

        // Multi-line selection toggle
        val blockStart = lineBoundsAt(text, selStart).first
        val endAnchor = if (selEnd > selStart && selEnd > 0 && text[selEnd - 1] == '\n') selEnd - 1 else selEnd
        val blockEnd = lineBoundsAt(text, endAnchor).second
        val lines = text.substring(blockStart, blockEnd).split('\n')
        val allBulleted = lines.all { bulletLineRegex.matches(it) }
        val replacements = mutableListOf<Triple<Int, Int, Int>>()

        var lineOffset = blockStart
        val transformed = lines.map { line ->
            val result = if (allBulleted) {
                val m = bulletLineRegex.matchEntire(line)
                if (m != null) {
                    val indent = m.groupValues[1]
                    val rest = m.groupValues[2]
                    val prefixStart = lineOffset + indent.length
                    val oldLen = line.length - indent.length - rest.length
                    replacements.add(Triple(prefixStart, prefixStart + oldLen, 0))
                    indent + rest
                } else {
                    line
                }
            } else {
                when {
                    bulletLineRegex.matches(line) -> line
                    numberedLineRegex.matches(line) -> {
                        val m = numberedLineRegex.matchEntire(line)!!
                        val indent = m.groupValues[1]
                        val rest = m.groupValues[3]
                        val prefixStart = lineOffset + indent.length
                        val oldLen = line.length - indent.length - rest.length
                        replacements.add(Triple(prefixStart, prefixStart + oldLen, 2))
                        "$indent• $rest"
                    }
                    else -> {
                        val indent = leadingIndent(line)
                        val prefixStart = lineOffset + indent.length
                        replacements.add(Triple(prefixStart, prefixStart, 2))
                        "$indent• ${line.substring(indent.length)}"
                    }
                }
            }
            lineOffset += line.length + 1
            result
        }.joinToString("\n")

        val updated = text.replaceRange(blockStart, blockEnd, transformed)
        return ListEditResult(
            text = updated,
            selection = TextRange(blockStart, blockStart + transformed.length),
            rangeReplacements = replacements,
        )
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
                val prefixStart = lineStart + indent.length
                val oldPrefixLen = line.length - indent.length - rest.length
                val replacement = indent + rest
                val updated = text.replaceRange(lineStart, lineEnd, replacement)
                val nextCursor = (selStart - oldPrefixLen).coerceAtLeast(prefixStart)
                return ListEditResult(
                    text = updated,
                    selection = TextRange(nextCursor),
                    rangeReplacements = listOf(Triple(prefixStart, prefixStart + oldPrefixLen, 0)),
                )
            }

            val indent = leadingIndent(line)
            val nextNumber = resolveStartingNumber(text, lineStart, indent)
            val numPrefix = "$nextNumber. "
            val prefixStart = lineStart + indent.length

            val bulletMatch = bulletLineRegex.matchEntire(line)
            if (bulletMatch != null) {
                val rest = bulletMatch.groupValues[2]
                val oldPrefixLen = line.length - indent.length - rest.length
                val replacement = "$indent$numPrefix$rest"
                val updated = text.replaceRange(lineStart, lineEnd, replacement)
                val delta = numPrefix.length - oldPrefixLen
                val nextCursor = (selStart + delta).coerceIn(
                    prefixStart + numPrefix.length,
                    lineStart + replacement.length,
                )
                return ListEditResult(
                    text = updated,
                    selection = TextRange(nextCursor),
                    rangeReplacements = listOf(Triple(prefixStart, prefixStart + oldPrefixLen, numPrefix.length)),
                )
            }

            val rest = line.substring(indent.length)
            val replacement = "$indent$numPrefix$rest"
            val updated = text.replaceRange(lineStart, lineEnd, replacement)
            val nextCursor = if (selStart <= prefixStart) {
                prefixStart + numPrefix.length
            } else {
                selStart + numPrefix.length
            }
            return ListEditResult(
                text = updated,
                selection = TextRange(nextCursor.coerceIn(0, updated.length)),
                insertedPrefix = numPrefix,
                rangeReplacements = listOf(Triple(prefixStart, prefixStart, numPrefix.length)),
            )
        }

        // Multi-line selection toggle
        val blockStart = lineBoundsAt(text, selStart).first
        val endAnchor = if (selEnd > selStart && selEnd > 0 && text[selEnd - 1] == '\n') selEnd - 1 else selEnd
        val blockEnd = lineBoundsAt(text, endAnchor).second
        val lines = text.substring(blockStart, blockEnd).split('\n')
        val allNumbered = lines.all { numberedLineRegex.matches(it) }
        val replacements = mutableListOf<Triple<Int, Int, Int>>()

        val firstIndent = leadingIndent(lines.firstOrNull().orEmpty())
        var counter = resolveStartingNumber(text, blockStart, firstIndent)
        var lineOffset = blockStart
        val transformed = lines.map { line ->
            val result = if (allNumbered) {
                val m = numberedLineRegex.matchEntire(line)
                if (m != null) {
                    val indent = m.groupValues[1]
                    val rest = m.groupValues[3]
                    val prefixStart = lineOffset + indent.length
                    val oldLen = line.length - indent.length - rest.length
                    replacements.add(Triple(prefixStart, prefixStart + oldLen, 0))
                    indent + rest
                } else {
                    line
                }
            } else {
                val numPrefix = "${counter++}. "
                when {
                    numberedLineRegex.matches(line) -> {
                        val m = numberedLineRegex.matchEntire(line)!!
                        val indent = m.groupValues[1]
                        val rest = m.groupValues[3]
                        val prefixStart = lineOffset + indent.length
                        val oldLen = line.length - indent.length - rest.length
                        replacements.add(Triple(prefixStart, prefixStart + oldLen, numPrefix.length))
                        "$indent$numPrefix$rest"
                    }
                    bulletLineRegex.matches(line) -> {
                        val m = bulletLineRegex.matchEntire(line)!!
                        val indent = m.groupValues[1]
                        val rest = m.groupValues[2]
                        val prefixStart = lineOffset + indent.length
                        val oldLen = line.length - indent.length - rest.length
                        replacements.add(Triple(prefixStart, prefixStart + oldLen, numPrefix.length))
                        "$indent$numPrefix$rest"
                    }
                    else -> {
                        val indent = leadingIndent(line)
                        val prefixStart = lineOffset + indent.length
                        replacements.add(Triple(prefixStart, prefixStart, numPrefix.length))
                        "$indent$numPrefix${line.substring(indent.length)}"
                    }
                }
            }
            lineOffset += line.length + 1
            result
        }.joinToString("\n")

        val updated = text.replaceRange(blockStart, blockEnd, transformed)
        return ListEditResult(
            text = updated,
            selection = TextRange(blockStart, blockStart + transformed.length),
            rangeReplacements = replacements,
        )
    }

    /**
     * Indents the line at the current cursor (or every line covered by a multi-line selection)
     * by 4 spaces, keeping cursor/selection aligned and recording exact span shifts.
     */
    fun indentLines(text: String, selection: TextRange): ListEditResult {
        val selStart = minOf(selection.start, selection.end).coerceIn(0, text.length)
        val selEnd = maxOf(selection.start, selection.end).coerceIn(0, text.length)

        if (selStart == selEnd) {
            val (lineStart, _) = lineBoundsAt(text, selStart)
            val updated = text.substring(0, lineStart) + INDENT_SPACES + text.substring(lineStart)
            return ListEditResult(
                text = updated,
                selection = TextRange((selStart + INDENT_SPACES.length).coerceIn(0, updated.length)),
                rangeReplacements = listOf(Triple(lineStart, lineStart, INDENT_SPACES.length)),
            )
        }

        val blockStart = lineBoundsAt(text, selStart).first
        val endAnchor = if (selEnd > selStart && selEnd > 0 && text[selEnd - 1] == '\n') selEnd - 1 else selEnd
        val blockEnd = lineBoundsAt(text, endAnchor).second
        val lines = text.substring(blockStart, blockEnd).split('\n')
        val replacements = mutableListOf<Triple<Int, Int, Int>>()

        var lineOffset = blockStart
        val transformed = lines.map { line ->
            replacements.add(Triple(lineOffset, lineOffset, INDENT_SPACES.length))
            lineOffset += line.length + 1
            INDENT_SPACES + line
        }.joinToString("\n")

        val updated = text.replaceRange(blockStart, blockEnd, transformed)
        return ListEditResult(
            text = updated,
            selection = TextRange(blockStart, blockStart + transformed.length),
            rangeReplacements = replacements,
        )
    }

    /**
     * Outdents the line at the current cursor (or every line covered by a multi-line selection)
     * by up to 4 leading spaces or 1 tab, returning null if nothing could be outdented.
     */
    fun outdentLines(text: String, selection: TextRange): ListEditResult? {
        if (text.isEmpty()) return null
        val selStart = minOf(selection.start, selection.end).coerceIn(0, text.length)
        val selEnd = maxOf(selection.start, selection.end).coerceIn(0, text.length)

        fun removablePrefixLength(line: String): Int = when {
            line.startsWith(INDENT_SPACES) -> INDENT_SPACES.length
            line.startsWith("\t") -> 1
            else -> {
                var spaces = 0
                while (spaces < line.length && spaces < INDENT_SPACES.length && line[spaces] == ' ') {
                    spaces++
                }
                spaces
            }
        }

        if (selStart == selEnd) {
            val (lineStart, lineEnd) = lineBoundsAt(text, selStart)
            val line = text.substring(lineStart, lineEnd)
            val removeLen = removablePrefixLength(line)
            if (removeLen <= 0) return null
            val updated = text.removeRange(lineStart, lineStart + removeLen)
            val nextCursor = (selStart - removeLen).coerceAtLeast(lineStart).coerceIn(0, updated.length)
            return ListEditResult(
                text = updated,
                selection = TextRange(nextCursor),
                rangeReplacements = listOf(Triple(lineStart, lineStart + removeLen, 0)),
            )
        }

        val blockStart = lineBoundsAt(text, selStart).first
        val endAnchor = if (selEnd > selStart && selEnd > 0 && text[selEnd - 1] == '\n') selEnd - 1 else selEnd
        val blockEnd = lineBoundsAt(text, endAnchor).second
        val lines = text.substring(blockStart, blockEnd).split('\n')
        val replacements = mutableListOf<Triple<Int, Int, Int>>()

        var lineOffset = blockStart
        var anyChanged = false
        val transformed = lines.map { line ->
            val removeLen = removablePrefixLength(line)
            val out = if (removeLen > 0) {
                anyChanged = true
                replacements.add(Triple(lineOffset, lineOffset + removeLen, 0))
                line.substring(removeLen)
            } else {
                line
            }
            lineOffset += line.length + 1
            out
        }.joinToString("\n")

        if (!anyChanged) return null
        val updated = text.replaceRange(blockStart, blockEnd, transformed)
        return ListEditResult(
            text = updated,
            selection = TextRange(blockStart, blockStart + transformed.length),
            rangeReplacements = replacements,
        )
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
