package com.example.zenonotes

import com.example.zenonotes.ui.util.FindSection
import com.example.zenonotes.ui.util.NoteFindHelper
import com.example.zenonotes.ui.util.NotePaginator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorFeaturesUnitTest {

    @Test
    fun findMatchesFindsCaseInsensitiveMatchesAcrossTitleAndBody() {
        val matches = NoteFindHelper.findMatches(
            title = "Morning Coffee Notes",
            content = "Brew coffee slowly. A second COFFEE cup after noon.",
            query = "coffee",
        )

        assertEquals(3, matches.size)
        assertEquals(FindSection.TITLE, matches[0].section)
        assertEquals(8, matches[0].start)
        assertEquals(14, matches[0].end)

        assertEquals(FindSection.BODY, matches[1].section)
        assertEquals(5, matches[1].start)
        assertEquals(11, matches[1].end)

        assertEquals(FindSection.BODY, matches[2].section)
        assertEquals(29, matches[2].start)
        assertEquals(35, matches[2].end)
    }

    @Test
    fun findMatchesReturnsEmptyForBlankQueryOrNoHits() {
        assertTrue(NoteFindHelper.findMatches("Hello", "World", "").isEmpty())
        assertTrue(NoteFindHelper.findMatches("Hello", "World", "zeno").isEmpty())
    }

    @Test
    fun paginatorKeepsShortNoteOnSinglePage() {
        val shortNote = "A brief reflection on quiet mornings."
        val pages = NotePaginator.paginate(
            content = shortNote,
            charsPerLine = 38,
            firstPageLines = 12,
            subsequentPageLines = 16,
        )

        assertEquals(1, pages.size)
        assertTrue(pages[0].isFirstPage)
        assertEquals(shortNote, pages[0].text)
        assertEquals(0, pages[0].startIndex)
        assertEquals(shortNote.length, pages[0].endIndex)
    }

    @Test
    fun paginatorSplitsLongNoteIntoMultiplePagesAndSplicesEditsLosslessly() {
        val paragraphs = (1..12).map { index ->
            "Paragraph $index explores tactile typography, unbleached linen paper surfaces, and calm reading cadence on mobile screens."
        }
        val longContent = paragraphs.joinToString("\n\n")

        val pages = NotePaginator.paginate(
            content = longContent,
            charsPerLine = 34,
            firstPageLines = 10,
            subsequentPageLines = 14,
        )

        assertTrue("Expected multi-page split, got ${pages.size}", pages.size >= 3)
        assertTrue(pages.first().isFirstPage)
        assertTrue(pages.drop(1).all { !it.isFirstPage })

        // Editing page 2 should preserve page 1 and page 3 untouched
        val secondPage = pages[1]
        val editedSecond = secondPage.text + " [edited]"
        val merged = NotePaginator.applyPageEdit(longContent, secondPage, editedSecond)
        assertTrue(merged.startsWith(pages[0].text))
        assertTrue(merged.contains("[edited]"))
        assertTrue(merged.endsWith(pages.last().text))

        // Locating a match near the end resolves to the last page
        val lastParagraphOffset = longContent.indexOf("Paragraph 12")
        val resolvedPage = NotePaginator.pageIndexForContentOffset(pages, lastParagraphOffset)
        assertEquals(pages.lastIndex, resolvedPage)
    }
}
