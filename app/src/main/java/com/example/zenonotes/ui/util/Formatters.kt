package com.example.zenonotes.ui.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object NoteFormatters {

    fun formatNoteCount(count: Int): String = if (count == 1) "1 note" else "$count notes"

    fun formatDeletedRelativeTime(timestampMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val relative = formatRelativeTime(timestampMillis, nowMillis)
        val normalized = if (relative == "Just now") "just now" else relative
        return "Deleted $normalized"
    }

    /**
     * Returns the character index before trailing period(s) and whitespace when a preview is
     * truncated right after a sentence-ending period, or -1 if no adjustment is needed.
     */
    fun trimTrailingPeriodBeforeEllipsis(text: CharSequence, visibleEnd: Int): Int {
        var end = visibleEnd.coerceIn(0, text.length)
        while (end > 0 && text[end - 1].isWhitespace()) {
            end--
        }
        if (end > 0 && text[end - 1] == '.') {
            while (end > 0 && text[end - 1] == '.') {
                end--
            }
            while (end > 0 && text[end - 1].isWhitespace()) {
                end--
            }
            return end
        }
        return -1
    }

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
