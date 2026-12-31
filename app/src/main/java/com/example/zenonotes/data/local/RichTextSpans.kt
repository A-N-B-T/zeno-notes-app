package com.example.zenonotes.data.local

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.example.zenonotes.ui.util.FindMatch
import com.example.zenonotes.ui.util.FindSection
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class RichTextStyle(
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val textColorArgb: Long? = null,
    val highlightColorArgb: Long? = null,
    val fontSizeSp: Int? = null,
) {
    val isDefault: Boolean
        get() = !bold && !italic && !underline && textColorArgb == null && highlightColorArgb == null && fontSizeSp == null

    fun toSpanStyle(
        isDark: Boolean,
        maxFontSizeSp: Int? = null,
        isChecked: Boolean = false,
    ): SpanStyle {
        val textColor = textColorArgb?.let { raw ->
            val base = Color(raw.toInt())
            if (isChecked) base.copy(alpha = if (isDark) 0.58f else 0.66f) else base
        } ?: Color.Unspecified
        val highlightColor = highlightColorArgb?.let { raw ->
            Color(raw.toInt()).copy(
                alpha = when {
                    isChecked && isDark -> 0.22f
                    isChecked -> 0.20f
                    isDark -> 0.36f
                    else -> 0.34f
                },
            )
        } ?: Color.Unspecified
        val resolvedSize = fontSizeSp?.let { raw ->
            val clamped = if (maxFontSizeSp != null) raw.coerceAtMost(maxFontSizeSp) else raw
            clamped.sp
        } ?: TextUnit.Unspecified
        val decoration = when {
            isChecked && underline -> TextDecoration.combine(
                listOf(TextDecoration.LineThrough, TextDecoration.Underline),
            )
            isChecked -> TextDecoration.LineThrough
            underline -> TextDecoration.Underline
            else -> null
        }

        return SpanStyle(
            color = textColor,
            fontSize = resolvedSize,
            fontWeight = if (bold) FontWeight.Bold else null,
            fontStyle = if (italic) FontStyle.Italic else null,
            textDecoration = decoration,
            background = highlightColor,
        )
    }
}

@Serializable
data class RichTextSpan(
    val start: Int,
    val end: Int,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val textColorArgb: Long? = null,
    val highlightColorArgb: Long? = null,
    val fontSizeSp: Int? = null,
) {
    fun toStyle(): RichTextStyle = RichTextStyle(
        bold = bold,
        italic = italic,
        underline = underline,
        textColorArgb = textColorArgb,
        highlightColorArgb = highlightColorArgb,
        fontSizeSp = fontSizeSp,
    )

    companion object {
        fun of(start: Int, end: Int, style: RichTextStyle): RichTextSpan = RichTextSpan(
            start = start,
            end = end,
            bold = style.bold,
            italic = style.italic,
            underline = style.underline,
            textColorArgb = style.textColorArgb,
            highlightColorArgb = style.highlightColorArgb,
            fontSizeSp = style.fontSizeSp,
        )
    }
}

object RichTextCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = false
        explicitNulls = false
    }

    fun encode(spans: List<RichTextSpan>): String {
        if (spans.isEmpty()) return "[]"
        return runCatching { json.encodeToString(spans) }.getOrDefault("[]")
    }

    fun decode(raw: String?): List<RichTextSpan> {
        if (raw.isNullOrBlank() || raw == "[]") return emptyList()
        return runCatching {
            json.decodeFromString<List<RichTextSpan>>(raw)
        }.getOrDefault(emptyList())
    }
}

/**
 * Pure, deterministic character-range span engine for Zeno rich text.
 * Maintains a canonical sorted list of non-overlapping, merged, non-default [RichTextSpan]s.
 */
object RichTextSpanEngine {

    /**
     * Clips spans to `[0, textLength]`, drops empty or default-style spans, resolves any
     * overlapping spans (later span wins), sorts by start offset, and merges adjacent identical styles.
     */
    fun normalize(spans: List<RichTextSpan>, textLength: Int): List<RichTextSpan> {
        if (textLength <= 0 || spans.isEmpty()) return emptyList()

        val valid = spans.mapNotNull { span ->
            val s = span.start.coerceIn(0, textLength)
            val e = span.end.coerceIn(0, textLength)
            val style = span.toStyle()
            if (s < e && !style.isDefault) RichTextSpan.of(s, e, style) else null
        }
        if (valid.isEmpty()) return emptyList()

        // Fast path when already sorted and non-overlapping
        var isDisjointSorted = true
        for (i in 1 until valid.size) {
            if (valid[i].start < valid[i - 1].end) {
                isDisjointSorted = false
                break
            }
        }

        val disjoint = if (isDisjointSorted) {
            valid
        } else {
            val boundaries = sortedSetOf<Int>()
            for (span in valid) {
                boundaries.add(span.start)
                boundaries.add(span.end)
            }
            val points = boundaries.toList()
            val segments = mutableListOf<RichTextSpan>()
            for (i in 0 until points.lastIndex) {
                val segStart = points[i]
                val segEnd = points[i + 1]
                if (segStart >= segEnd) continue
                // Later span wins if overlapping
                var winningStyle: RichTextStyle? = null
                for (span in valid) {
                    if (span.start <= segStart && span.end >= segEnd) {
                        winningStyle = span.toStyle()
                    }
                }
                if (winningStyle != null && !winningStyle.isDefault) {
                    segments.add(RichTextSpan.of(segStart, segEnd, winningStyle))
                }
            }
            segments
        }

        // Merge adjacent spans with identical styles
        val merged = ArrayList<RichTextSpan>(disjoint.size)
        for (span in disjoint) {
            val prev = merged.lastOrNull()
            if (prev != null && prev.end == span.start && prev.toStyle() == span.toStyle()) {
                merged[merged.lastIndex] = prev.copy(end = span.end)
            } else {
                merged.add(span)
            }
        }
        return merged
    }

    /**
     * Resolves the active style for the toolbar:
     * - When `[start, end)` is a non-empty selection: each boolean flag is true iff ALL characters in
     *   the selection have that flag; colors are returned iff ALL characters share that exact color.
     * - When collapsed (`start == end`): inherits the style of the character immediately before the cursor
     *   (`cursor - 1`), or default style at index 0.
     */
    fun resolveStyleAt(
        spans: List<RichTextSpan>,
        selectionStart: Int,
        selectionEnd: Int,
        textLength: Int,
    ): RichTextStyle {
        if (textLength <= 0 || spans.isEmpty()) return RichTextStyle()
        val start = minOf(selectionStart, selectionEnd).coerceIn(0, textLength)
        val end = maxOf(selectionStart, selectionEnd).coerceIn(0, textLength)

        if (start == end) {
            val probeIndex = if (start > 0) start - 1 else 0
            return spans.firstOrNull { probeIndex in it.start until it.end }?.toStyle()
                ?: RichTextStyle()
        }

        val totalSelected = end - start
        var boldCovered = 0
        var italicCovered = 0
        var underlineCovered = 0
        var textColorCovered = 0
        var candidateTextColor: Long? = null
        var textColorMixed = false
        var highlightCovered = 0
        var candidateHighlight: Long? = null
        var highlightMixed = false
        var fontSizeCovered = 0
        var candidateFontSize: Int? = null
        var fontSizeMixed = false

        for (span in spans) {
            val overlapStart = maxOf(start, span.start)
            val overlapEnd = minOf(end, span.end)
            if (overlapStart >= overlapEnd) continue
            val len = overlapEnd - overlapStart
            if (span.bold) boldCovered += len
            if (span.italic) italicCovered += len
            if (span.underline) underlineCovered += len

            if (span.textColorArgb != null) {
                if (candidateTextColor == null) {
                    candidateTextColor = span.textColorArgb
                    textColorCovered += len
                } else if (candidateTextColor == span.textColorArgb) {
                    textColorCovered += len
                } else {
                    textColorMixed = true
                }
            }
            if (span.highlightColorArgb != null) {
                if (candidateHighlight == null) {
                    candidateHighlight = span.highlightColorArgb
                    highlightCovered += len
                } else if (candidateHighlight == span.highlightColorArgb) {
                    highlightCovered += len
                } else {
                    highlightMixed = true
                }
            }
            if (span.fontSizeSp != null) {
                if (candidateFontSize == null) {
                    candidateFontSize = span.fontSizeSp
                    fontSizeCovered += len
                } else if (candidateFontSize == span.fontSizeSp) {
                    fontSizeCovered += len
                } else {
                    fontSizeMixed = true
                }
            }
        }

        return RichTextStyle(
            bold = boldCovered == totalSelected,
            italic = italicCovered == totalSelected,
            underline = underlineCovered == totalSelected,
            textColorArgb = if (!textColorMixed && textColorCovered == totalSelected) candidateTextColor else null,
            highlightColorArgb = if (!highlightMixed && highlightCovered == totalSelected) candidateHighlight else null,
            fontSizeSp = if (!fontSizeMixed && fontSizeCovered == totalSelected) candidateFontSize else null,
        )
    }

    /**
     * Applies [transform] strictly to the character range `[selectionStart, selectionEnd)`,
     * leaving all text outside that range untouched.
     */
    fun applyStyleToRange(
        spans: List<RichTextSpan>,
        selectionStart: Int,
        selectionEnd: Int,
        textLength: Int,
        transform: (RichTextStyle) -> RichTextStyle,
    ): List<RichTextSpan> {
        val start = minOf(selectionStart, selectionEnd).coerceIn(0, textLength)
        val end = maxOf(selectionStart, selectionEnd).coerceIn(0, textLength)
        if (start >= end) return normalize(spans, textLength)

        val normalized = normalize(spans, textLength)
        val result = mutableListOf<RichTextSpan>()

        // Keep parts strictly before `start` and strictly after `end`
        for (span in normalized) {
            if (span.end <= start || span.start >= end) {
                result.add(span)
            } else {
                if (span.start < start) {
                    result.add(span.copy(end = start))
                }
                if (span.end > end) {
                    result.add(span.copy(start = end))
                }
            }
        }

        // Walk `[start, end)` splitting at existing span boundaries so gaps receive transform(default)
        var cursor = start
        for (span in normalized) {
            if (span.end <= start) continue
            if (span.start >= end) break
            val overlapStart = maxOf(start, span.start)
            val overlapEnd = minOf(end, span.end)

            if (cursor < overlapStart) {
                val gapStyle = transform(RichTextStyle())
                if (!gapStyle.isDefault) {
                    result.add(RichTextSpan.of(cursor, overlapStart, gapStyle))
                }
            }

            val updatedStyle = transform(span.toStyle())
            if (!updatedStyle.isDefault) {
                result.add(RichTextSpan.of(overlapStart, overlapEnd, updatedStyle))
            }
            cursor = overlapEnd
        }

        if (cursor < end) {
            val tailStyle = transform(RichTextStyle())
            if (!tailStyle.isDefault) {
                result.add(RichTextSpan.of(cursor, end, tailStyle))
            }
        }

        return normalize(result, textLength)
    }

    fun toggleBold(spans: List<RichTextSpan>, start: Int, end: Int, textLength: Int): List<RichTextSpan> {
        val currentlyAllBold = resolveStyleAt(spans, start, end, textLength).bold
        return applyStyleToRange(spans, start, end, textLength) { it.copy(bold = !currentlyAllBold) }
    }

    fun toggleItalic(spans: List<RichTextSpan>, start: Int, end: Int, textLength: Int): List<RichTextSpan> {
        val currentlyAllItalic = resolveStyleAt(spans, start, end, textLength).italic
        return applyStyleToRange(spans, start, end, textLength) { it.copy(italic = !currentlyAllItalic) }
    }

    fun toggleUnderline(spans: List<RichTextSpan>, start: Int, end: Int, textLength: Int): List<RichTextSpan> {
        val currentlyAllUnderline = resolveStyleAt(spans, start, end, textLength).underline
        return applyStyleToRange(spans, start, end, textLength) { it.copy(underline = !currentlyAllUnderline) }
    }

    fun setTextColor(spans: List<RichTextSpan>, start: Int, end: Int, textLength: Int, argb: Long?): List<RichTextSpan> {
        return applyStyleToRange(spans, start, end, textLength) { it.copy(textColorArgb = argb) }
    }

    fun setHighlightColor(spans: List<RichTextSpan>, start: Int, end: Int, textLength: Int, argb: Long?): List<RichTextSpan> {
        return applyStyleToRange(spans, start, end, textLength) { it.copy(highlightColorArgb = argb) }
    }

    fun setFontSize(spans: List<RichTextSpan>, start: Int, end: Int, textLength: Int, fontSizeSp: Int?): List<RichTextSpan> {
        val resolved = if (fontSizeSp == 16) null else fontSizeSp
        return applyStyleToRange(spans, start, end, textLength) { it.copy(fontSizeSp = resolved) }
    }

    /**
     * Adjusts existing spans across any text edit (typing, backspace, paste, selection replace,
     * IME autocorrect) and applies [typingStyle] strictly to newly inserted characters.
     */
    fun applyTextEdit(
        oldText: String,
        newText: String,
        oldSpans: List<RichTextSpan>,
        oldSelectionStart: Int,
        oldSelectionEnd: Int,
        newSelectionStart: Int,
        newSelectionEnd: Int,
        typingStyle: RichTextStyle,
    ): List<RichTextSpan> {
        if (oldText == newText) return normalize(oldSpans, newText.length)
        if (newText.isEmpty()) return emptyList()

        val oldLen = oldText.length
        val newLen = newText.length
        val minLen = minOf(oldLen, newLen)

        var rawPrefix = 0
        while (rawPrefix < minLen && oldText[rawPrefix] == newText[rawPrefix]) {
            rawPrefix++
        }

        val oldSelMin = minOf(oldSelectionStart, oldSelectionEnd).coerceIn(0, oldLen)
        val newSelMin = minOf(newSelectionStart, newSelectionEnd).coerceIn(0, newLen)

        // Use cursor position to disambiguate repeated-character insertions/deletions
        val prefix = when {
            newLen > oldLen && oldSelMin <= rawPrefix && newSelMin >= oldSelMin -> oldSelMin
            newLen < oldLen && newSelMin <= rawPrefix -> newSelMin
            else -> rawPrefix
        }

        var suffix = 0
        val maxSuffix = minOf(oldLen - prefix, newLen - prefix)
        while (suffix < maxSuffix && oldText[oldLen - 1 - suffix] == newText[newLen - 1 - suffix]) {
            suffix++
        }

        val editStart = prefix
        val removedEnd = oldLen - suffix
        val insertedEnd = newLen - suffix
        val delta = (insertedEnd - editStart) - (removedEnd - editStart)

        val nextSpans = mutableListOf<RichTextSpan>()
        for (span in oldSpans) {
            // Portion strictly before the edit start stays unchanged
            if (span.start < editStart) {
                val keptEnd = minOf(span.end, editStart)
                if (span.start < keptEnd) {
                    nextSpans.add(span.copy(end = keptEnd))
                }
            }
            // Portion strictly after the removed region shifts by delta
            if (span.end > removedEnd) {
                val shiftedStart = maxOf(span.start, removedEnd) + delta
                val shiftedEnd = span.end + delta
                if (shiftedStart < shiftedEnd) {
                    nextSpans.add(span.copy(start = shiftedStart, end = shiftedEnd))
                }
            }
        }

        // Apply active/pending typingStyle strictly to newly inserted characters
        if (insertedEnd > editStart && !typingStyle.isDefault) {
            nextSpans.add(RichTextSpan.of(editStart, insertedEnd, typingStyle))
        }

        return normalize(nextSpans, newLen)
    }

    /**
     * Shifts spans losslessly across one or more non-overlapping range replacements
     * `(start, oldEnd, newLen)` ordered by ascending `start` in the original text.
     * Useful for multi-line prefix edits (bullet/numbered toggle, indent/outdent, renumbering)
     * so character-level formatting inside every line stays perfectly aligned.
     */
    fun applyRangeReplacements(
        oldSpans: List<RichTextSpan>,
        replacements: List<Triple<Int, Int, Int>>,
        newTextLength: Int,
    ): List<RichTextSpan> {
        if (oldSpans.isEmpty() || newTextLength <= 0) return emptyList()
        if (replacements.isEmpty()) return normalize(oldSpans, newTextLength)

        val sorted = replacements.sortedBy { it.first }

        fun mapStart(offset: Int): Int {
            var delta = 0
            for ((rStart, rEnd, newLen) in sorted) {
                when {
                    offset >= rEnd -> delta += (newLen - (rEnd - rStart))
                    offset > rStart -> return rStart + delta + newLen
                    else -> break
                }
            }
            return (offset + delta).coerceIn(0, newTextLength)
        }

        fun mapEnd(offset: Int): Int {
            var delta = 0
            for ((rStart, rEnd, newLen) in sorted) {
                when {
                    offset >= rEnd -> delta += (newLen - (rEnd - rStart))
                    offset > rStart -> return rStart + delta
                    else -> break
                }
            }
            return (offset + delta).coerceIn(0, newTextLength)
        }

        val shifted = ArrayList<RichTextSpan>(oldSpans.size)
        for (span in oldSpans) {
            val s = mapStart(span.start)
            val e = mapEnd(span.end)
            if (s < e) {
                shifted.add(span.copy(start = s, end = e))
            }
        }
        return normalize(shifted, newTextLength)
    }

    /**
     * Extracts the subset of spans intersecting `[sliceStart, sliceEnd)` rebased to 0.
     */
    fun sliceSpans(
        spans: List<RichTextSpan>,
        sliceStart: Int,
        sliceEnd: Int,
    ): List<RichTextSpan> {
        if (spans.isEmpty() || sliceStart >= sliceEnd) return emptyList()
        val sliced = mutableListOf<RichTextSpan>()
        for (span in spans) {
            val s = maxOf(span.start, sliceStart)
            val e = minOf(span.end, sliceEnd)
            if (s < e) {
                sliced.add(span.copy(start = s - sliceStart, end = e - sliceStart))
            }
        }
        return normalize(sliced, sliceEnd - sliceStart)
    }

    fun toAnnotatedString(
        text: String,
        spans: List<RichTextSpan>,
        isDark: Boolean,
        maxFontSizeSp: Int? = null,
        isChecked: Boolean = false,
    ): AnnotatedString {
        if (text.isEmpty() || spans.isEmpty()) return AnnotatedString(text)
        val builder = AnnotatedString.Builder(text)
        for (span in spans) {
            val s = span.start.coerceIn(0, text.length)
            val e = span.end.coerceIn(0, text.length)
            if (s < e) {
                builder.addStyle(
                    span.toStyle().toSpanStyle(
                        isDark = isDark,
                        maxFontSizeSp = maxFontSizeSp,
                        isChecked = isChecked,
                    ),
                    s,
                    e,
                )
            }
        }
        return builder.toAnnotatedString()
    }

    /**
     * Identity-mapped [VisualTransformation] for checklist item rows, preserving bold, italic,
     * underline, font color, highlight color, and font size while harmonizing with checked strikethrough.
     */
    fun buildChecklistVisualTransformation(
        spans: List<RichTextSpan>,
        isDark: Boolean,
        isChecked: Boolean,
    ): VisualTransformation {
        if (spans.isEmpty()) return VisualTransformation.None
        return VisualTransformation { text ->
            val raw = text.text
            if (raw.isEmpty()) {
                return@VisualTransformation TransformedText(text, OffsetMapping.Identity)
            }
            val builder = AnnotatedString.Builder(raw)
            for (span in spans) {
                val s = span.start.coerceIn(0, raw.length)
                val e = span.end.coerceIn(0, raw.length)
                if (s < e) {
                    builder.addStyle(
                        span.toStyle().toSpanStyle(
                            isDark = isDark,
                            isChecked = isChecked,
                        ),
                        s,
                        e,
                    )
                }
            }
            TransformedText(builder.toAnnotatedString(), OffsetMapping.Identity)
        }
    }

    /**
     * Combines character-range [RichTextSpan] formatting with optional Find-in-Note match
     * highlights inside a single identity-mapped [VisualTransformation].
     */
    fun buildVisualTransformation(
        spans: List<RichTextSpan>,
        isDark: Boolean,
        findQuery: String,
        activeMatch: FindMatch?,
        highlightBackground: Color,
        activeBackground: Color,
        activeTextColor: Color,
        sectionRangeOffset: Int = 0,
    ): VisualTransformation {
        if (spans.isEmpty() && findQuery.isEmpty()) return VisualTransformation.None

        return VisualTransformation { text ->
            val raw = text.text
            if (raw.isEmpty()) {
                return@VisualTransformation TransformedText(text, OffsetMapping.Identity)
            }

            val builder = AnnotatedString.Builder(raw)

            // Layer 1: Character-range rich-text formatting spans
            for (span in spans) {
                val s = span.start.coerceIn(0, raw.length)
                val e = span.end.coerceIn(0, raw.length)
                if (s < e) {
                    builder.addStyle(span.toStyle().toSpanStyle(isDark), s, e)
                }
            }

            // Layer 2: Find-in-Note match highlights (rendered on top when search bar is open)
            if (findQuery.isNotEmpty()) {
                var searchFrom = 0
                while (searchFrom <= raw.length - findQuery.length) {
                    val found = raw.indexOf(findQuery, startIndex = searchFrom, ignoreCase = true)
                    if (found < 0) break
                    val end = found + findQuery.length
                    val globalStart = sectionRangeOffset + found
                    val globalEnd = sectionRangeOffset + end
                    val isActive = activeMatch != null &&
                        activeMatch.section == FindSection.BODY &&
                        activeMatch.start == globalStart &&
                        activeMatch.end == globalEnd

                    builder.addStyle(
                        style = if (isActive) {
                            SpanStyle(
                                background = activeBackground,
                                color = activeTextColor,
                                fontWeight = FontWeight.SemiBold,
                            )
                        } else {
                            SpanStyle(
                                background = highlightBackground,
                            )
                        },
                        start = found,
                        end = end,
                    )
                    searchFrom = end
                }
            }

            TransformedText(builder.toAnnotatedString(), OffsetMapping.Identity)
        }
    }
}
