package com.example.zenonotes.ui.util

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

enum class FindSection {
    TITLE,
    BODY,
}

data class FindMatch(
    val section: FindSection,
    val start: Int,
    val end: Int,
)

object NoteFindHelper {

    fun findMatches(
        title: String,
        content: String,
        query: String,
    ): List<FindMatch> {
        if (query.isEmpty()) return emptyList()
        val matches = mutableListOf<FindMatch>()
        collectMatches(title, query, FindSection.TITLE, matches)
        collectMatches(content, query, FindSection.BODY, matches)
        return matches
    }

    private fun collectMatches(
        source: String,
        query: String,
        section: FindSection,
        out: MutableList<FindMatch>,
    ) {
        if (source.isEmpty() || query.isEmpty()) return
        var searchFrom = 0
        while (searchFrom <= source.length - query.length) {
            val found = source.indexOf(query, startIndex = searchFrom, ignoreCase = true)
            if (found < 0) break
            out.add(FindMatch(section = section, start = found, end = found + query.length))
            searchFrom = found + query.length
        }
    }

    fun highlightTransformation(
        query: String,
        section: FindSection,
        activeMatch: FindMatch?,
        highlightBackground: Color,
        activeBackground: Color,
        activeTextColor: Color,
        sectionRangeOffset: Int = 0,
    ): VisualTransformation {
        if (query.isEmpty()) return VisualTransformation.None

        return VisualTransformation { text ->
            val raw = text.text
            if (raw.isEmpty()) {
                return@VisualTransformation TransformedText(text, OffsetMapping.Identity)
            }

            val builder = AnnotatedString.Builder(raw)
            var searchFrom = 0
            while (searchFrom <= raw.length - query.length) {
                val found = raw.indexOf(query, startIndex = searchFrom, ignoreCase = true)
                if (found < 0) break
                val end = found + query.length
                val globalStart = sectionRangeOffset + found
                val globalEnd = sectionRangeOffset + end
                val isActive = activeMatch != null &&
                    activeMatch.section == section &&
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

            TransformedText(builder.toAnnotatedString(), OffsetMapping.Identity)
        }
    }
}
