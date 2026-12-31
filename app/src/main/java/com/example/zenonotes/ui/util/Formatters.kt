package com.example.zenonotes.ui.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

object NoteFormatters {

    private class DateFormatCache(
        val locale: Locale,
        val timeZone: TimeZone,
    ) {
        val calNow: Calendar = Calendar.getInstance(timeZone, locale)
        val calTarget: Calendar = Calendar.getInstance(timeZone, locale)
        val date: Date = Date()
        val sameYearFormat: SimpleDateFormat = SimpleDateFormat("MMM d", locale).apply {
            this.timeZone = this@DateFormatCache.timeZone
        }
        val otherYearFormat: SimpleDateFormat = SimpleDateFormat("MMM d, yyyy", locale).apply {
            this.timeZone = this@DateFormatCache.timeZone
        }
    }

    private val dateFormatCache = object : ThreadLocal<DateFormatCache>() {
        override fun initialValue(): DateFormatCache = DateFormatCache(
            locale = Locale.getDefault(),
            timeZone = TimeZone.getDefault(),
        )
    }

    private fun currentDateCache(): DateFormatCache {
        val locale = Locale.getDefault()
        val timeZone = TimeZone.getDefault()
        val existing = dateFormatCache.get()
        if (existing != null && existing.locale == locale && existing.timeZone == timeZone) {
            return existing
        }
        val fresh = DateFormatCache(locale, timeZone)
        dateFormatCache.set(fresh)
        return fresh
    }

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

        val cache = currentDateCache()
        cache.calNow.timeInMillis = nowMillis
        cache.calTarget.timeInMillis = timestampMillis

        val sameYear = cache.calNow.get(Calendar.YEAR) == cache.calTarget.get(Calendar.YEAR)
        val daysDiff = cache.calNow.get(Calendar.DAY_OF_YEAR) - cache.calTarget.get(Calendar.DAY_OF_YEAR)
        if (sameYear && daysDiff == 1) {
            return "Yesterday"
        }

        cache.date.time = abs(timestampMillis)
        val formatter = if (sameYear) cache.sameYearFormat else cache.otherYearFormat
        return formatter.format(cache.date)
    }
}
