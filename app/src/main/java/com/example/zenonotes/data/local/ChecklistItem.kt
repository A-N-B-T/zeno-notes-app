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
)

object ChecklistCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun decode(rawJson: String?): List<ChecklistItem> {
        if (rawJson.isNullOrBlank() || rawJson == "[]") return emptyList()
        return runCatching {
            json.decodeFromString<List<ChecklistItem>>(rawJson)
                .sortedBy { it.order }
        }.getOrDefault(emptyList())
    }

    fun encode(items: List<ChecklistItem>): String {
        if (items.isEmpty()) return "[]"
        val normalized = ChecklistOperations.normalizeOrder(items)
        return json.encodeToString(normalized)
    }
}

data class ExtractedBodyLine(
    val itemText: String,
    val remainingBody: String,
    val removeStart: Int,
    val removeEnd: Int,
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
    ): Pair<List<ChecklistItem>, ChecklistItem> {
        val sorted = items.sortedBy { it.order }.toMutableList()
        val newItem = ChecklistItem(
            id = id,
            text = text,
            isChecked = false,
            order = sorted.size,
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

    fun toggleChecked(items: List<ChecklistItem>, itemId: String): List<ChecklistItem> {
        return items.map { item ->
            if (item.id == itemId) item.copy(isChecked = !item.isChecked) else item
        }
    }

    fun updateText(items: List<ChecklistItem>, itemId: String, newText: String): List<ChecklistItem> {
        return items.map { item ->
            if (item.id == itemId) item.copy(text = newText) else item
        }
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
    fun fromBodyText(bodyText: String): List<ChecklistItem> {
        val lines = bodyText
            .split('\n')
            .map { stripCheckboxPrefix(it) }
            .filter { it.isNotEmpty() }

        if (lines.isEmpty()) {
            return listOf(ChecklistItem(text = "", isChecked = false, order = 0))
        }
        return lines.mapIndexed { index, line ->
            ChecklistItem(
                text = line,
                isChecked = false,
                order = index,
            )
        }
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

    private fun stripCheckboxPrefix(rawLine: String): String {
        return rawLine.trim()
            .removePrefix("☐ ")
            .removePrefix("☑ ")
            .removePrefix("☐")
            .removePrefix("☑")
            .removePrefix("[ ] ")
            .removePrefix("[x] ")
            .removePrefix("[X] ")
            .trim()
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
