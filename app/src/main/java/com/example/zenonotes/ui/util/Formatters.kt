package com.example.zenonotes.ui.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object NoteFormatters {

    fun countWords(title: String, content: String, checklistTexts: List<String> = emptyList()): Int {
        val extra = if (checklistTexts.isEmpty()) "" else checklistTexts.joinToString(" ")
        val combined = "$title $content $extra".trim()
        if (combined.isEmpty()) return 0
        return combined.split(Regex("\\s+")).count { it.isNotEmpty() }
    }

    fun formatCompactWordCount(count: Int): String = "${count}w"

    fun formatVerboseWordCount(count: Int): String = if (count == 1) "1 word" else "$count words"

    fun formatNoteCount(count: Int): String = if (count == 1) "1 note" else "$count notes"

    fun formatRelativeTime(timestampMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val diff = nowMillis - timestampMillis
        if (diff < 60_000L && diff >= -60_000L) return "Just now"

        val minutes = diff / 60_000L
        if (minutes in 1..59) return "${minutes}m ago"

        val hours = diff / 3_600_000L
        if (hours in 1..23) return "${hours}h ago"

        val calNow = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val calTarget = Calendar.getInstance().apply { timeInMillis = timestampMillis }

        val daysDiff = calNow.get(Calendar.DAY_OF_YEAR) - calTarget.get(Calendar.DAY_OF_YEAR)
        if (calNow.get(Calendar.YEAR) == calTarget.get(Calendar.YEAR) && daysDiff == 1) {
            return "Yesterday"
        }

        val pattern = if (calNow.get(Calendar.YEAR) == calTarget.get(Calendar.YEAR)) {
            "MMM d"
        } else {
            "MMM d, yyyy"
        }
        return SimpleDateFormat(pattern, Locale.getDefault()).format(Date(abs(timestampMillis)))
    }
}
