package com.example.zenonotes

import com.example.zenonotes.data.local.ChecklistCodec
import com.example.zenonotes.data.local.ChecklistItem
import com.example.zenonotes.data.local.ChecklistOperations
import com.example.zenonotes.data.local.RichTextCodec
import com.example.zenonotes.data.local.RichTextSpanEngine
import com.example.zenonotes.data.local.RichTextStyle
import com.example.zenonotes.ui.util.FindSection
import com.example.zenonotes.ui.util.NoteFindHelper
import com.example.zenonotes.ui.util.NotePaginator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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

    @Test
    fun richTextFormattingAppliesStrictlyToSelectedRangeAndPersistsViaCodec() {
        val text = "Hello quiet world"
        // Select only "quiet" (6..11)
        var spans = RichTextSpanEngine.toggleBold(emptyList(), 6, 11, text.length)
        spans = RichTextSpanEngine.toggleItalic(spans, 6, 11, text.length)
        spans = RichTextSpanEngine.toggleUnderline(spans, 6, 11, text.length)
        spans = RichTextSpanEngine.setTextColor(spans, 6, 11, text.length, 0xFFE06C68L)
        spans = RichTextSpanEngine.setHighlightColor(spans, 6, 11, text.length, 0xFFE6C85CL)

        assertEquals(1, spans.size)
        assertEquals(6, spans[0].start)
        assertEquals(11, spans[0].end)
        assertTrue(spans[0].bold)
        assertTrue(spans[0].italic)
        assertTrue(spans[0].underline)
        assertEquals(0xFFE06C68L, spans[0].textColorArgb)
        assertEquals(0xFFE6C85CL, spans[0].highlightColorArgb)

        // Outside text remains completely unstyled
        val beforeStyle = RichTextSpanEngine.resolveStyleAt(spans, 0, 6, text.length)
        val afterStyle = RichTextSpanEngine.resolveStyleAt(spans, 11, text.length, text.length)
        assertTrue(beforeStyle.isDefault)
        assertTrue(afterStyle.isDefault)

        // Toggling Bold off on "quiet" preserves Italic, Underline, Colors
        spans = RichTextSpanEngine.toggleBold(spans, 6, 11, text.length)
        val selectedStyle = RichTextSpanEngine.resolveStyleAt(spans, 6, 11, text.length)
        assertFalse(selectedStyle.bold)
        assertTrue(selectedStyle.italic)
        assertTrue(selectedStyle.underline)
        assertEquals(0xFFE06C68L, selectedStyle.textColorArgb)

        // JSON persistence round-trip
        val encoded = RichTextCodec.encode(spans)
        val decoded = RichTextCodec.decode(encoded)
        assertEquals(spans, decoded)
    }

    @Test
    fun richTextTypingStyleAtCollapsedCursorFormatsOnlyNewlyTypedCharacters() {
        val initial = "Hello "
        // User toggles Bold + Text color at collapsed cursor after space (existing text untouched)
        val pendingStyle = RichTextStyle(bold = true, textColorArgb = 0xFF5D9CE6L)

        var text = initial
        var spans = emptyList<com.example.zenonotes.data.local.RichTextSpan>()

        // Type "world" one character at a time
        for (ch in "world") {
            val prevText = text
            val prevCursor = prevText.length
            text = prevText + ch
            spans = RichTextSpanEngine.applyTextEdit(
                oldText = prevText,
                newText = text,
                oldSpans = spans,
                oldSelectionStart = prevCursor,
                oldSelectionEnd = prevCursor,
                newSelectionStart = text.length,
                newSelectionEnd = text.length,
                typingStyle = pendingStyle,
            )
        }

        assertEquals("Hello world", text)
        assertEquals(1, spans.size)
        assertEquals(6, spans[0].start)
        assertEquals(11, spans[0].end)
        assertTrue(spans[0].bold)
        assertEquals(0xFF5D9CE6L, spans[0].textColorArgb)

        // Toggle style back to default and type " again" -> "world" stays formatted, " again" is plain
        val prevText = text
        text = "$prevText again"
        spans = RichTextSpanEngine.applyTextEdit(
            oldText = prevText,
            newText = text,
            oldSpans = spans,
            oldSelectionStart = prevText.length,
            oldSelectionEnd = prevText.length,
            newSelectionStart = text.length,
            newSelectionEnd = text.length,
            typingStyle = RichTextStyle(),
        )

        assertEquals(1, spans.size)
        assertEquals(6, spans[0].start)
        assertEquals(11, spans[0].end)
        assertNull(RichTextSpanEngine.resolveStyleAt(spans, 11, text.length, text.length).textColorArgb)
    }

    @Test
    fun checklistOperationsOrderToggleSplitAndCodecRoundTrip() {
        val (list1, first) = ChecklistOperations.addItem(emptyList(), text = "Milk", id = "c1")
        val (list2, second) = ChecklistOperations.addItem(list1, text = "Eggs", afterItemId = first.id, id = "c2")
        val (list3, third) = ChecklistOperations.addItem(list2, text = "Bread", afterItemId = second.id, id = "c3")

        assertEquals(listOf("Milk", "Eggs", "Bread"), ChecklistOperations.activeItems(list3).map { it.text })
        assertTrue(ChecklistOperations.completedItems(list3).isEmpty())

        // Check first and third -> active has Eggs, completed has Milk + Bread
        val afterChecks = ChecklistOperations.toggleChecked(
            ChecklistOperations.toggleChecked(list3, first.id),
            third.id,
        )
        assertEquals(listOf("Eggs"), ChecklistOperations.activeItems(afterChecks).map { it.text })
        assertEquals(listOf("Milk", "Bread"), ChecklistOperations.completedItems(afterChecks).map { it.text })
        assertEquals(listOf("Eggs", "Milk", "Bread"), ChecklistOperations.previewOrdered(afterChecks).map { it.text })

        // Uncheck Milk -> returns to active list in its original relative position before Eggs
        val afterUncheck = ChecklistOperations.toggleChecked(afterChecks, first.id)
        assertEquals(listOf("Milk", "Eggs"), ChecklistOperations.activeItems(afterUncheck).map { it.text })
        assertEquals(listOf("Bread"), ChecklistOperations.completedItems(afterUncheck).map { it.text })

        // Codec round-trip preserves id, text, isChecked, order
        val encoded = ChecklistCodec.encode(afterUncheck)
        val decoded = ChecklistCodec.decode(encoded)
        assertEquals(afterUncheck, decoded)

        // Converting a regular body line extracts it cleanly without stray newlines
        val extracted = ChecklistOperations.extractCurrentLineForChecklist("Intro note\nBuy coffee\nOutro", 15)
        assertEquals("Buy coffee", extracted?.itemText)
        assertEquals("Intro note\nOutro", extracted?.remainingBody)
    }
}
