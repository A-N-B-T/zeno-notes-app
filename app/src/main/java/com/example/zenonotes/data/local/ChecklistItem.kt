package com.example.zenonotes.data.local

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

@Serializable
data class ChecklistItem(
    val id: String = UUID.randomUUID().toString(),
    val text: String = "",
    val isChecked: Boolean = false,
    val order: Int = 0,
    val spans: List<RichTextSpan> = emptyList(),
)

object ChecklistCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

    fun decode(rawJson: String?): List<ChecklistItem> {
        if (rawJson.isNullOrBlank() || rawJson == "[]") return emptyList()
        return runCatching {
            json.decodeFromString<List<ChecklistItem>>(rawJson)
                .sortedBy { it.order }
                .map { item ->
                    val normalizedSpans = RichTextSpanEngine.normalize(item.spans, item.text.length)
                    if (normalizedSpans == item.spans) item else item.copy(spans = normalizedSpans)
                }
        }.getOrDefault(emptyList())
    }

    fun encode(items: List<ChecklistItem>): String {
        if (items.isEmpty()) return "[]"
        val normalized = ChecklistOperations.normalizeOrder(items).map { item ->
            val normalizedSpans = RichTextSpanEngine.normalize(item.spans, item.text.length)
            if (normalizedSpans == item.spans) item else item.copy(spans = normalizedSpans)
        }
        return json.encodeToString(normalized)
    }
}

data class ExtractedBodyLine(
    val itemText: String,
    val remainingBody: String,
    val removeStart: Int,
    val removeEnd: Int,
)

data class MergedChecklistResult(
    val items: List<ChecklistItem>,
    val targetItemId: String,
    val cursorOffset: Int,
)

object ChecklistOperations {

    fun normalizeOrder(items: List<ChecklistItem>): List<ChecklistItem> {
        return items.sortedBy { it.order }.mapIndexed { index, item ->
            if (item.order == index) item else item.copy(order = index)
        }
    }

    fun activeItems(items: List<ChecklistItem>): List<ChecklistItem> =
        items.filter { !it.isChecked }.sortedBy { it.order }

    fun completedItems(items: List<ChecklistItem>): List<ChecklistItem> =
        items.filter { it.isChecked }.sortedBy { it.order }

    fun previewOrdered(items: List<ChecklistItem>): List<ChecklistItem> =
        activeItems(items) + completedItems(items)

    fun addItem(
        items: List<ChecklistItem>,
        text: String = "",
        afterItemId: String? = null,
        id: String = UUID.randomUUID().toString(),
        spans: List<RichTextSpan> = emptyList(),
    ): Pair<List<ChecklistItem>, ChecklistItem> {
        val sorted = items.sortedBy { it.order }.toMutableList()
        val newItem = ChecklistItem(
            id = id,
            text = text,
            isChecked = false,
            order = sorted.size,
            spans = RichTextSpanEngine.normalize(spans, text.length),
        )
        val insertIndex = if (afterItemId != null) {
            val anchorIdx = sorted.indexOfFirst { it.id == afterItemId }
            if (anchorIdx >= 0) anchorIdx + 1 else sorted.size
        } else {
            sorted.size
        }
        sorted.add(insertIndex, newItem)
        val normalized = sorted.mapIndexed { index, item -> item.copy(order = index) }
        val resolvedNew = normalized.first { it.id == newItem.id }
        return normalized to resolvedNew
    }

    /**
     * Empty/blank unchecked placeholder rows cannot be checked off into Completed,
     * while any already-checked item can always be unchecked.
     */
    fun canToggleChecked(item: ChecklistItem): Boolean =
        item.isChecked || item.text.isNotBlank()

    fun toggleChecked(items: List<ChecklistItem>, itemId: String): List<ChecklistItem> {
        val target = items.firstOrNull { it.id == itemId } ?: return items
        if (!canToggleChecked(target)) return items
        return items.map { item ->
            if (item.id == itemId) item.copy(isChecked = !item.isChecked) else item
        }
    }

    fun updateText(items: List<ChecklistItem>, itemId: String, newText: String): List<ChecklistItem> {
        return items.map { item ->
            if (item.id == itemId) {
                item.copy(
                    text = newText,
                    spans = RichTextSpanEngine.normalize(item.spans, newText.length),
                )
            } else {
                item
            }
        }
    }

    fun updateItemContent(
        items: List<ChecklistItem>,
        itemId: String,
        newText: String,
        newSpans: List<RichTextSpan>,
    ): List<ChecklistItem> {
        return items.map { item ->
            if (item.id == itemId) {
                item.copy(
                    text = newText,
                    spans = RichTextSpanEngine.normalize(newSpans, newText.length),
                )
            } else {
                item
            }
        }
    }

    fun updateSpans(
        items: List<ChecklistItem>,
        itemId: String,
        newSpans: List<RichTextSpan>,
    ): List<ChecklistItem> {
        return items.map { item ->
            if (item.id == itemId) {
                item.copy(spans = RichTextSpanEngine.normalize(newSpans, item.text.length))
            } else {
                item
            }
        }
    }

    /**
     * Splits [itemId] at [beforeText]/[afterText] while keeping both halves' rich-text spans
     * and inserting the trailing half directly after [afterAnchorId] (defaults to [itemId]).
     */
    fun splitItem(
        items: List<ChecklistItem>,
        itemId: String,
        beforeText: String,
        beforeSpans: List<RichTextSpan>,
        afterText: String,
        afterSpans: List<RichTextSpan>,
        insertAfterItemId: String? = itemId,
        newItemId: String = UUID.randomUUID().toString(),
    ): Pair<List<ChecklistItem>, ChecklistItem> {
        val updated = updateItemContent(items, itemId, beforeText, beforeSpans)
        return addItem(
            items = updated,
            text = afterText,
            afterItemId = insertAfterItemId,
            id = newItemId,
            spans = afterSpans,
        )
    }

    /**
     * Merges [itemId] onto the end of its previous visual sibling in the same section, preserving
     * both items' rich-text spans and returning the merged item ID + join cursor offset.
     */
    fun mergeWithPrevious(items: List<ChecklistItem>, itemId: String): MergedChecklistResult? {
        val target = items.firstOrNull { it.id == itemId } ?: return null
        val prevId = previousVisualItemId(items, itemId) ?: return null
        val prev = items.firstOrNull { it.id == prevId } ?: return null

        val joinOffset = prev.text.length
        val mergedText = prev.text + target.text
        val shiftedTargetSpans = target.spans.map { span ->
            span.copy(start = span.start + joinOffset, end = span.end + joinOffset)
        }
        val mergedSpans = RichTextSpanEngine.normalize(prev.spans + shiftedTargetSpans, mergedText.length)
        val remaining = items
            .filterNot { it.id == itemId }
            .map { item ->
                if (item.id == prevId) {
                    item.copy(text = mergedText, spans = mergedSpans)
                } else {
                    item
                }
            }
        return MergedChecklistResult(
            items = normalizeOrder(remaining),
            targetItemId = prevId,
            cursorOffset = joinOffset,
        )
    }

    /**
     * Moves an active (unchecked) item from [fromActiveIndex] to [toActiveIndex] within the active
     * list while keeping all completed items in their relative slots and normalizing order.
     */
    fun reorderActiveItem(
        items: List<ChecklistItem>,
        fromActiveIndex: Int,
        toActiveIndex: Int,
    ): List<ChecklistItem> = reorderWithinSection(
        items = items,
        isCompletedSection = false,
        fromIndex = fromActiveIndex,
        toIndex = toActiveIndex,
    )

    /**
     * Moves a completed (checked) item from [fromCompletedIndex] to [toCompletedIndex] within
     * the completed section while keeping all active items in their relative slots and normalizing order.
     */
    fun reorderCompletedItem(
        items: List<ChecklistItem>,
        fromCompletedIndex: Int,
        toCompletedIndex: Int,
    ): List<ChecklistItem> = reorderWithinSection(
        items = items,
        isCompletedSection = true,
        fromIndex = fromCompletedIndex,
        toIndex = toCompletedIndex,
    )

    private fun reorderWithinSection(
        items: List<ChecklistItem>,
        isCompletedSection: Boolean,
        fromIndex: Int,
        toIndex: Int,
    ): List<ChecklistItem> {
        val sorted = normalizeOrder(items)
        val sectionSlots = mutableListOf<Int>()
        val sectionList = mutableListOf<ChecklistItem>()
        sorted.forEachIndexed { idx, item ->
            if (item.isChecked == isCompletedSection) {
                sectionSlots.add(idx)
                sectionList.add(item)
            }
        }
        if (
            fromIndex !in sectionList.indices ||
            toIndex !in sectionList.indices ||
            fromIndex == toIndex
        ) {
            return sorted
        }
        val moved = sectionList.removeAt(fromIndex)
        sectionList.add(toIndex, moved)

        val result = sorted.toMutableList()
        sectionSlots.forEachIndexed { sectionPos, globalSlot ->
            result[globalSlot] = sectionList[sectionPos]
        }
        return result.mapIndexed { index, item -> item.copy(order = index) }
    }

    fun removeItem(items: List<ChecklistItem>, itemId: String): List<ChecklistItem> {
        val remaining = items.filterNot { it.id == itemId }
        return remaining.sortedBy { it.order }.mapIndexed { index, item -> item.copy(order = index) }
    }

    /**
     * Returns the item ID directly above [itemId] in its current visual list (active or completed),
     * or null if [itemId] is the first item in that section (so focus can move back up cleanly).
     */
    fun previousVisualItemId(items: List<ChecklistItem>, itemId: String): String? {
        val target = items.firstOrNull { it.id == itemId } ?: return null
        val section = if (target.isChecked) completedItems(items) else activeItems(items)
        val idx = section.indexOfFirst { it.id == itemId }
        return if (idx > 0) section[idx - 1].id else null
    }

    /**
     * Picks the best remaining checklist item ID to receive focus after removing [itemId]:
     * 1. Previous row in the same visual section (active or completed)
     * 2. Next row in the same visual section
     * 3. Fallback row in the other section (when [includeCompletedFallback] allows focusing completed)
     * Returns null when no focusable checklist rows remain (so focus returns to the body editor).
     */
    fun adjacentVisualItemIdAfterRemoval(
        items: List<ChecklistItem>,
        itemId: String,
        includeCompletedFallback: Boolean = true,
    ): String? {
        val target = items.firstOrNull { it.id == itemId } ?: return null
        val active = activeItems(items)
        val completed = completedItems(items)
        val sameSection = if (target.isChecked) completed else active
        val idx = sameSection.indexOfFirst { it.id == itemId }
        if (idx > 0) return sameSection[idx - 1].id
        if (idx >= 0 && idx + 1 < sameSection.size) return sameSection[idx + 1].id

        return if (target.isChecked) {
            active.lastOrNull()?.id
        } else if (includeCompletedFallback) {
            completed.firstOrNull()?.id
        } else {
            null
        }
    }

    /**
     * Converts body text lines into unchecked checklist items when turning checkboxes ON.
     * Blank text yields a single empty checklist item ready for typing.
     */
    fun fromBodyText(bodyText: String): List<ChecklistItem> =
        fromBodyTextWithSpans(bodyText, emptyList())

    /**
     * Converts body text + character-range rich-text spans into unchecked checklist items,
     * preserving bold, italic, underline, font color, highlight, and font size on every line.
     */
    fun fromBodyTextWithSpans(
        bodyText: String,
        bodySpans: List<RichTextSpan>,
    ): List<ChecklistItem> {
        val normalizedBodySpans = RichTextSpanEngine.normalize(bodySpans, bodyText.length)
        val items = mutableListOf<ChecklistItem>()
        var lineStart = 0
        while (lineStart <= bodyText.length) {
            val nl = bodyText.indexOf('\n', startIndex = lineStart)
            val lineEnd = if (nl < 0) bodyText.length else nl
            val bounds = cleanChecklistLineBounds(bodyText, lineStart, lineEnd)
            if (bounds != null) {
                val (contentStart, contentEnd) = bounds
                val text = bodyText.substring(contentStart, contentEnd)
                val slicedSpans = RichTextSpanEngine.sliceSpans(normalizedBodySpans, contentStart, contentEnd)
                items.add(
                    ChecklistItem(
                        text = text,
                        isChecked = false,
                        order = items.size,
                        spans = slicedSpans,
                    ),
                )
            }
            if (nl < 0) break
            lineStart = nl + 1
        }
        if (items.isEmpty()) {
            return listOf(ChecklistItem(text = "", isChecked = false, order = 0))
        }
        return items
    }

    /**
     * Converts checklist items (active first, then completed) back into clean plain-text body lines
     * without checkbox symbols or strikethrough markers when turning checkboxes OFF.
     */
    fun toPlainBodyLines(items: List<ChecklistItem>): List<String> {
        return previewOrdered(items)
            .map { stripCheckboxPrefix(it.text) }
            .filter { it.isNotEmpty() }
    }

    /**
     * Converts checklist items back into newline-joined body text AND rebased rich-text spans.
     */
    fun toPlainBodyWithSpans(items: List<ChecklistItem>): Pair<String, List<RichTextSpan>> {
        val builder = StringBuilder()
        val combinedSpans = mutableListOf<RichTextSpan>()
        for (item in previewOrdered(items)) {
            val bounds = cleanChecklistLineBounds(item.text, 0, item.text.length) ?: continue
            val (contentStart, contentEnd) = bounds
            if (builder.isNotEmpty()) builder.append('\n')
            val offset = builder.length
            builder.append(item.text, contentStart, contentEnd)
            if (item.spans.isNotEmpty()) {
                val sliced = RichTextSpanEngine.sliceSpans(item.spans, contentStart, contentEnd)
                for (span in sliced) {
                    combinedSpans.add(span.copy(start = span.start + offset, end = span.end + offset))
                }
            }
        }
        val finalText = builder.toString()
        return finalText to RichTextSpanEngine.normalize(combinedSpans, finalText.length)
    }

    private fun cleanChecklistLineBounds(
        source: String,
        start: Int,
        end: Int,
    ): Pair<Int, Int>? {
        var s = start
        var e = end
        while (s < e && source[s].isWhitespace()) s++
        while (e > s && source[e - 1].isWhitespace()) e--
        if (s >= e) return null

        val prefixes = arrayOf("☐ ", "☑ ", "☐", "☑", "[ ] ", "[x] ", "[X] ")
        for (prefix in prefixes) {
            if (e - s >= prefix.length && source.regionMatches(s, prefix, 0, prefix.length)) {
                s += prefix.length
                break
            }
        }
        while (s < e && source[s].isWhitespace()) s++
        while (e > s && source[e - 1].isWhitespace()) e--
        return if (s < e) s to e else null
    }

    private fun stripCheckboxPrefix(rawLine: String): String {
        val bounds = cleanChecklistLineBounds(rawLine, 0, rawLine.length) ?: return ""
        return rawLine.substring(bounds.first, bounds.second)
    }

    /**
     * Extracts the non-empty line containing [cursorOffset] from [bodyText] so tapping the
     * toolbar Checklist button converts that regular line into a real checklist item.
     */
    fun extractCurrentLineForChecklist(bodyText: String, cursorOffset: Int): ExtractedBodyLine? {
        if (bodyText.isEmpty()) return null
        val safeCursor = cursorOffset.coerceIn(0, bodyText.length)
        val lineStart = bodyText.lastIndexOf('\n', startIndex = (safeCursor - 1).coerceAtLeast(0))
            .let { idx -> if (safeCursor == 0 || idx < 0) 0 else idx + 1 }
        val lineEnd = bodyText.indexOf('\n', startIndex = safeCursor)
            .let { idx -> if (idx < 0) bodyText.length else idx }

        val rawLine = bodyText.substring(lineStart, lineEnd)
        val cleanedText = rawLine.trim()
            .removePrefix("☐ ")
            .removePrefix("☑ ")
            .removePrefix("[ ] ")
            .removePrefix("[x] ")
            .removePrefix("[X] ")
            .trim()
        if (cleanedText.isEmpty()) return null

        val (removeStart, removeEnd) = when {
            lineEnd < bodyText.length -> lineStart to (lineEnd + 1)
            lineStart > 0 -> (lineStart - 1) to lineEnd
            else -> lineStart to lineEnd
        }
        val remainingBody = bodyText.removeRange(removeStart, removeEnd)
        return ExtractedBodyLine(
            itemText = cleanedText,
            remainingBody = remainingBody,
            removeStart = removeStart,
            removeEnd = removeEnd,
        )
    }

    fun formatForShare(items: List<ChecklistItem>): String {
        val nonBlank = previewOrdered(items).filter { it.text.isNotBlank() }
        if (nonBlank.isEmpty()) return ""
        return nonBlank.joinToString("\n") { item ->
            val mark = if (item.isChecked) "[x]" else "[ ]"
            "$mark ${item.text.trim()}"
        }
    }
}
