package com.example.zenonotes

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.zenonotes.ui.editor.BottomLiftedRoundedRectShape
import com.example.zenonotes.ui.editor.EDITOR_HANDLE_SCALE
import com.example.zenonotes.ui.editor.HandleScaledDensity
import com.example.zenonotes.ui.editor.computeAnchoredPopupPlacement
import com.example.zenonotes.ui.editor.resolveChecklistReorderMode
import com.example.zenonotes.ui.editor.resolveEditorCardVisibleBottomPx
import com.example.zenonotes.ui.editor.shouldShowChecklistReorderAction
import com.example.zenonotes.ui.editor.shouldKeepLazyOverlayMounted
import com.example.zenonotes.data.local.AttachmentType
import com.example.zenonotes.data.local.ChecklistCodec
import com.example.zenonotes.data.local.ChecklistItem
import com.example.zenonotes.data.local.ChecklistOperations
import com.example.zenonotes.data.local.NoteDao
import com.example.zenonotes.data.local.NoteEntity
import com.example.zenonotes.data.local.RichTextCodec
import com.example.zenonotes.data.local.RichTextSpanEngine
import com.example.zenonotes.data.local.RichTextStyle
import com.example.zenonotes.data.preferences.EditorPageViewMode
import com.example.zenonotes.data.repository.NoteRepository
import com.example.zenonotes.ui.components.SettingsMenuSection
import com.example.zenonotes.ui.components.toggleSettingsMenuSection
import com.example.zenonotes.ui.editor.shouldShowEditorPageIndicator
import com.example.zenonotes.ui.shouldHoldEditorMountedAfterVisualExit
import com.example.zenonotes.ui.util.ActiveListKind
import com.example.zenonotes.ui.util.AttachmentMenuAction
import com.example.zenonotes.ui.util.EditorListHelper
import com.example.zenonotes.ui.util.FindSection
import com.example.zenonotes.ui.util.ImeRewriteReconciliation
import com.example.zenonotes.ui.util.MeasuredVisualLine
import com.example.zenonotes.ui.util.NoteAttachmentManager
import com.example.zenonotes.ui.util.NoteFindHelper
import com.example.zenonotes.ui.util.NotePage
import com.example.zenonotes.ui.util.NotePaginator
import com.example.zenonotes.ui.util.PendingImeRewrite
import com.example.zenonotes.ui.util.SmoothImeController
import com.example.zenonotes.ui.viewmodel.EditorViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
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

    @Test
    fun checklistToggleConversionAndAdjacentFocusSelectionWorkCleanly() {
        // Blank body -> single empty checklist item
        val fromBlank = ChecklistOperations.fromBodyText("")
        assertEquals(1, fromBlank.size)
        assertEquals("", fromBlank[0].text)
        assertFalse(fromBlank[0].isChecked)

        // Multi-line body -> unchecked items with checkbox symbols stripped
        val items = ChecklistOperations.fromBodyText("Buy milk\n\n☐ Call mom\n[x] Send report")
        assertEquals(listOf("Buy milk", "Call mom", "Send report"), items.map { it.text })
        assertTrue(items.all { !it.isChecked })

        // Check two items -> converting back to plain body lines keeps all non-empty items cleanly
        val checked = ChecklistOperations.toggleChecked(
            ChecklistOperations.toggleChecked(items, items[0].id),
            items[1].id,
        )
        val plainLines = ChecklistOperations.toPlainBodyLines(checked)
        assertEquals(listOf("Send report", "Buy milk", "Call mom"), plainLines)

        // All empty checklist items -> empty plain body lines
        val emptyItems = listOf(ChecklistItem(id = "e1", text = "   ", isChecked = false, order = 0))
        assertTrue(ChecklistOperations.toPlainBodyLines(emptyItems).isEmpty())

        // Adjacent focus selection when deleting rows via `×`
        val rows = listOf(
            ChecklistItem(id = "a", text = "First", isChecked = false, order = 0),
            ChecklistItem(id = "b", text = "Second", isChecked = false, order = 1),
            ChecklistItem(id = "c", text = "Third", isChecked = false, order = 2),
        )
        assertEquals("a", ChecklistOperations.adjacentVisualItemIdAfterRemoval(rows, "b"))
        assertEquals("b", ChecklistOperations.adjacentVisualItemIdAfterRemoval(rows, "a"))
        assertNull(ChecklistOperations.adjacentVisualItemIdAfterRemoval(listOf(rows[0]), "a"))
    }

    @Test
    fun bulletListAutoContinuesExitsOnEmptyAndTogglesCleanly() {
        // Toggle ON on blank note
        val started = EditorListHelper.toggleBulletList("", TextRange(0))
        assertEquals("• ", started.text)
        assertEquals(TextRange(2), started.selection)
        assertEquals(ActiveListKind.BULLET, EditorListHelper.detectActiveListKind(started.text, started.selection.end))

        // Enter on non-empty bullet line -> auto-insert `\n• `
        val typed = "• Coffee"
        val afterEnter = EditorListHelper.handleEnterContinuation(
            oldText = typed,
            oldSelection = TextRange(typed.length),
            newText = "$typed\n",
            newSelection = TextRange(typed.length + 1),
        )
        assertEquals("• Coffee\n• ", afterEnter?.text)
        assertEquals(TextRange(11), afterEnter?.selection)
        assertEquals(ActiveListKind.BULLET, EditorListHelper.detectActiveListKind(afterEnter!!.text, afterEnter.selection.end))

        // Enter on empty bullet line -> remove empty bullet and exit to plain line
        val afterSecondEnter = EditorListHelper.handleEnterContinuation(
            oldText = afterEnter.text,
            oldSelection = afterEnter.selection,
            newText = "${afterEnter.text}\n",
            newSelection = TextRange(afterEnter.text.length + 1),
        )
        assertEquals("• Coffee\n", afterSecondEnter?.text)
        assertEquals(TextRange(9), afterSecondEnter?.selection)
        assertEquals(ActiveListKind.NONE, EditorListHelper.detectActiveListKind(afterSecondEnter!!.text, afterSecondEnter.selection.end))

        // Toggle OFF on existing bulleted line
        val toggledOff = EditorListHelper.toggleBulletList("• Coffee", TextRange(8))
        assertEquals("Coffee", toggledOff.text)
        assertEquals(TextRange(6), toggledOff.selection)
        assertEquals(ActiveListKind.NONE, EditorListHelper.detectActiveListKind(toggledOff.text, toggledOff.selection.end))
    }

    @Test
    fun numberedListAutoIncrementsExitsOnEmptyAndTogglesCleanly() {
        // Toggle ON on blank note
        val started = EditorListHelper.toggleNumberedList("", TextRange(0))
        assertEquals("1. ", started.text)
        assertEquals(TextRange(3), started.selection)
        assertEquals(ActiveListKind.NUMBERED, EditorListHelper.detectActiveListKind(started.text, started.selection.end))

        // Enter on `1. First` -> `2. `
        val line1 = "1. First"
        val after1 = EditorListHelper.handleEnterContinuation(
            oldText = line1,
            oldSelection = TextRange(line1.length),
            newText = "$line1\n",
            newSelection = TextRange(line1.length + 1),
        )
        assertEquals("1. First\n2. ", after1?.text)
        assertEquals(TextRange(12), after1?.selection)
        assertEquals(ActiveListKind.NUMBERED, EditorListHelper.detectActiveListKind(after1!!.text, after1.selection.end))

        // Enter on `2. Second` -> `3. `
        val line2 = "1. First\n2. Second"
        val after2 = EditorListHelper.handleEnterContinuation(
            oldText = line2,
            oldSelection = TextRange(line2.length),
            newText = "$line2\n",
            newSelection = TextRange(line2.length + 1),
        )
        assertEquals("1. First\n2. Second\n3. ", after2?.text)
        assertEquals(TextRange(22), after2?.selection)
        assertEquals(ActiveListKind.NUMBERED, EditorListHelper.detectActiveListKind(after2!!.text, after2.selection.end))

        // Enter on empty `3. ` -> removes `3. ` and exits numbered list cleanly
        val after3 = EditorListHelper.handleEnterContinuation(
            oldText = after2.text,
            oldSelection = after2.selection,
            newText = "${after2.text}\n",
            newSelection = TextRange(after2.text.length + 1),
        )
        assertEquals("1. First\n2. Second\n", after3?.text)
        assertEquals(TextRange(19), after3?.selection)
        assertEquals(ActiveListKind.NONE, EditorListHelper.detectActiveListKind(after3!!.text, after3.selection.end))

        // Toggle OFF on numbered line
        val toggledOff = EditorListHelper.toggleNumberedList("2. Second", TextRange(9))
        assertEquals("Second", toggledOff.text)
        assertEquals(TextRange(6), toggledOff.selection)

        // Backspace back onto a newline must NOT trigger Enter continuation
        val backspaceResult = EditorListHelper.handleEnterContinuation(
            oldText = "1. First\n2",
            oldSelection = TextRange(10),
            newText = "1. First\n",
            newSelection = TextRange(9),
        )
        assertNull(backspaceResult)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun undoGroupsByWordAndPauseAndRedoRestoresCaretAtEndOfRestoredText() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        try {
            var fakeNow = 1_700_000_000_000L
            val initialUpdatedAt = fakeNow - 600_000L
            val dao = FakeNoteDao(
                NoteEntity(
                    id = "n1",
                    title = "Draft",
                    content = "restore",
                    updatedAt = initialUpdatedAt,
                    createdAt = initialUpdatedAt,
                ),
            )
            val vm = EditorViewModel(NoteRepository(dao), clock = { fakeNow })
            vm.openNote("n1")
            advanceUntilIdle()

            // Type "d" -> "restored", undo -> "restore|", redo -> "restored|" (not "restore|d")
            vm.onContentChange("restored", null, TextRange(8))
            vm.onUndo()
            assertEquals("restore", vm.uiState.value.content)
            assertEquals(TextRange(7), vm.uiState.value.externalSelection)

            vm.onRedo()
            assertEquals("restored", vm.uiState.value.content)
            assertEquals(TextRange(8), vm.uiState.value.externalSelection)

            // Rapidly type " hello" then " world" -> grouped by word boundary
            var text = "restored"
            for (ch in " hello") {
                fakeNow += 80L
                text += ch
                vm.onContentChange(text, null, TextRange(text.length))
            }
            for (ch in " world") {
                fakeNow += 80L
                text += ch
                vm.onContentChange(text, null, TextRange(text.length))
            }
            assertEquals("restored hello world", vm.uiState.value.content)

            // One Undo removes "world" as a single word group, leaving caret after "restored hello "
            vm.onUndo()
            assertEquals("restored hello ", vm.uiState.value.content)
            assertEquals(TextRange(15), vm.uiState.value.externalSelection)

            // Redo restores "world" with caret at end (20)
            vm.onRedo()
            assertEquals("restored hello world", vm.uiState.value.content)
            assertEquals(TextRange(20), vm.uiState.value.externalSelection)

            // Two Undos revert both word groups cleanly back to "restored" (no extra space-only step)
            vm.onUndo()
            vm.onUndo()
            assertEquals("restored", vm.uiState.value.content)
            assertEquals(TextRange(8), vm.uiState.value.externalSelection)
            vm.onRedo()
            vm.onRedo()
            assertEquals("restored hello world", vm.uiState.value.content)
            assertEquals(TextRange(20), vm.uiState.value.externalSelection)

            // Pause > 1.2s starts a new undo group even without whitespace
            fakeNow += EditorViewModel.UNDO_GROUP_PAUSE_MS + 300L
            vm.onContentChange("restored hello world!", null, TextRange(21))
            vm.onUndo()
            assertEquals("restored hello world", vm.uiState.value.content)
            assertEquals(TextRange(20), vm.uiState.value.externalSelection)

            // Pinning preserves updatedAt
            val beforePinUpdatedAt = vm.uiState.value.updatedAt
            fakeNow += 120_000L
            vm.onTogglePin()
            assertTrue(vm.uiState.value.isPinned)
            assertEquals(beforePinUpdatedAt, vm.uiState.value.updatedAt)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun paginatorLineMetricsFillsFirstPageCompletelyWithoutLargeBottomGap() {
        // 30 lines, each 24px tall, with an early blank paragraph break at line 6.
        // Page 1 holds 24 lines (576px); it must fill all 24 lines instead of breaking early at line 6.
        val rawLines = (1..30).map { i -> if (i == 6) "" else "Line $i content" }
        val content = rawLines.joinToString("\n")
        val measured = mutableListOf<MeasuredVisualLine>()
        var offset = 0
        rawLines.forEachIndexed { idx, lineText ->
            val end = if (idx < rawLines.lastIndex) offset + lineText.length + 1 else offset + lineText.length
            measured.add(
                MeasuredVisualLine(
                    start = offset,
                    end = end,
                    topPx = idx * 24f,
                    bottomPx = (idx + 1) * 24f,
                ),
            )
            offset = end
        }

        val pages = NotePaginator.paginateByLineMetrics(
            content = content,
            lines = measured,
            firstPageMaxHeightPx = 576f,
            subsequentPageMaxHeightPx = 624f,
        )

        assertEquals(2, pages.size)
        assertEquals(24, pages[0].text.split("\n").size)
        assertTrue(pages[0].text.endsWith("Line 24 content"))
        assertTrue(pages[1].text.startsWith("Line 25 content"))
        assertTrue(pages[1].text.endsWith("Line 30 content"))

        // Fallback character paginator must also not leave a huge half-page gap after an early blank line
        val fallbackPages = NotePaginator.paginate(
            content = content,
            charsPerLine = 40,
            firstPageLines = 24,
            subsequentPageLines = 26,
        )
        assertEquals(2, fallbackPages.size)
        assertTrue(fallbackPages[0].text.split("\n").size >= 22)
    }

    @Test
    fun paginatorLineMetricsCreatesSecondPageWhenPressingEnterPastFullFirstPage() {
        val rawLines = (1..24).map { "Line $it" }
        val content = rawLines.joinToString("\n") + "\n"
        val measured = mutableListOf<MeasuredVisualLine>()
        var offset = 0
        rawLines.forEachIndexed { idx, lineText ->
            val end = offset + lineText.length + 1
            measured.add(MeasuredVisualLine(offset, end, idx * 24f, (idx + 1) * 24f))
            offset = end
        }
        // Final empty visual line representing the trailing newline
        measured.add(MeasuredVisualLine(content.length, content.length, 24 * 24f, 25 * 24f))

        val pages = NotePaginator.paginateByLineMetrics(
            content = content,
            lines = measured,
            firstPageMaxHeightPx = 24 * 24f,
            subsequentPageMaxHeightPx = 26 * 24f,
        )

        assertEquals(2, pages.size)
        assertEquals("", pages[1].text)
        assertEquals(content.length, pages[1].startIndex)
        assertEquals(1, NotePaginator.pageIndexForContentOffset(pages, content.length))

        // Typing on empty Page 2 splices losslessly after the trailing newline
        val afterType = NotePaginator.applyPageEdit(content, pages[1], "Next page")
        assertEquals(content + "Next page", afterType)
    }

    @Test
    fun rapidSequentialHorizontalPageEditsWithLiveEndIndexNeverDuplicateCharactersRightOfCursor() {
        // Simulates multiple fast keystrokes arriving before recomposition updates the NotePage snapshot
        var fullContent = "sadfasdfaaaag"
        var liveStart = 0
        var liveEnd = fullContent.length
        var sliceText = fullContent

        for (ch in "e45y4w5 45qwy") {
            val nextSliceText = sliceText + ch
            val livePage = NotePage(
                pageIndex = 0,
                startIndex = liveStart,
                endIndex = liveEnd,
                text = sliceText,
                isFirstPage = true,
            )
            fullContent = NotePaginator.applyPageEdit(fullContent, livePage, nextSliceText)
            liveEnd = liveStart + nextSliceText.length
            sliceText = nextSliceText
        }

        assertEquals("sadfasdfaaaage45y4w5 45qwy", fullContent)
        assertEquals(fullContent, sliceText)
        assertEquals(fullContent.length, liveEnd)
    }

    @Test
    fun homeSettingsMenuAccordionsAreMutuallyExclusive() {
        var open: SettingsMenuSection? = null

        open = toggleSettingsMenuSection(open, SettingsMenuSection.SYNC)
        assertEquals(SettingsMenuSection.SYNC, open)

        // Opening Sort closes Sync
        open = toggleSettingsMenuSection(open, SettingsMenuSection.SORT)
        assertEquals(SettingsMenuSection.SORT, open)

        // Opening Theme closes Sort
        open = toggleSettingsMenuSection(open, SettingsMenuSection.THEME)
        assertEquals(SettingsMenuSection.THEME, open)

        // Opening Import / Export closes Theme
        open = toggleSettingsMenuSection(open, SettingsMenuSection.IMPORT_EXPORT)
        assertEquals(SettingsMenuSection.IMPORT_EXPORT, open)

        // Re-tapping the currently open section collapses it cleanly
        open = toggleSettingsMenuSection(open, SettingsMenuSection.IMPORT_EXPORT)
        assertNull(open)
    }

    @Test
    fun editorPageIndicatorOnlyShowsInHorizontalMode() {
        assertTrue(shouldShowEditorPageIndicator(EditorPageViewMode.HORIZONTAL))
        assertFalse(shouldShowEditorPageIndicator(EditorPageViewMode.VERTICAL))
    }

    @Test
    fun handleScaledDensityPreservesExactSpPixelsWhileScalingDpHandles() {
        val base = Density(density = 2.625f, fontScale = 1.0f)
        val scaled = HandleScaledDensity(base = base, handleScale = EDITOR_HANDLE_SCALE)

        // Dp handles shrink by EDITOR_HANDLE_SCALE (25.dp -> 16.5.dp equivalent px)
        val baseHandlePx = with(base) { 25.dp.toPx() }
        val scaledHandlePx = with(scaled) { 25.dp.toPx() }
        assertEquals(baseHandlePx * EDITOR_HANDLE_SCALE, scaledHandlePx, 0.01f)

        // Every Sp size (body, lineHeight, title, large headline) stays bit-for-bit invariant
        // in both directions (sp -> px AND px -> sp, used by Compose's resolveLineHeightInPx).
        for (sizeSp in listOf(12f, 16f, 24f, 28f, 34f, 72f)) {
            val basePx = with(base) { sizeSp.sp.toPx() }
            val scaledPx = with(scaled) { sizeSp.sp.toPx() }
            assertEquals("sp->px mismatch for ${sizeSp}sp", basePx, scaledPx, 0.01f)

            val roundTripSp = with(scaled) { scaledPx.toSp() }
            assertEquals("px->sp mismatch for ${sizeSp}sp", sizeSp, roundTripSp.value, 0.01f)
        }
    }

    @Test
    fun paginatorLineMetricsTrimsParagraphBreakNewlinesWithoutPhantomBlankLines() {
        val content = "Paragraph one.\n\nParagraph two."
        // Line 0: "Paragraph one.\n" (0..15), Line 1: "\n" (15..16), Line 2: "Paragraph two." (16..30)
        val measured = listOf(
            MeasuredVisualLine(start = 0, end = 15, topPx = 0f, bottomPx = 24f),
            MeasuredVisualLine(start = 15, end = 16, topPx = 24f, bottomPx = 48f),
            MeasuredVisualLine(start = 16, end = 30, topPx = 48f, bottomPx = 72f),
        )

        // Case A: Page 1 fits Line 0 + blank Line 1 -> trailing "\n\n" must not leave a trailing '\n' on Page 1
        val pagesA = NotePaginator.paginateByLineMetrics(
            content = content,
            lines = measured,
            firstPageMaxHeightPx = 50f,
            subsequentPageMaxHeightPx = 50f,
        )
        assertEquals(2, pagesA.size)
        assertEquals("Paragraph one.", pagesA[0].text)
        assertEquals("Paragraph two.", pagesA[1].text)
        assertEquals(
            "Paragraph one! \n\nParagraph two.",
            NotePaginator.applyPageEdit(content, pagesA[0], "Paragraph one! "),
        )

        // Case B: Page 1 fits only Line 0 -> Page 2 must skip the leading blank Line 1
        val pagesB = NotePaginator.paginateByLineMetrics(
            content = content,
            lines = measured,
            firstPageMaxHeightPx = 24f,
            subsequentPageMaxHeightPx = 50f,
        )
        assertEquals(2, pagesB.size)
        assertEquals("Paragraph one.", pagesB[0].text)
        assertEquals("Paragraph two.", pagesB[1].text)
    }

    @Test
    fun smoothImeControllerResolvesValidShowDurationsAndRejectsOutliers() {
        assertEquals(285L, SmoothImeController.resolveShowDurationMs(285L))
        assertEquals(320L, SmoothImeController.resolveShowDurationMs(320L))
        // Rejects invalid/instant (0 or -1) or absurdly long durations, preserving fallback
        assertEquals(285L, SmoothImeController.resolveShowDurationMs(-1L, 285L))
        assertEquals(285L, SmoothImeController.resolveShowDurationMs(50L, 285L))
        assertEquals(300L, SmoothImeController.resolveShowDurationMs(900L, 300L))
    }

    @Test
    fun editorCardBottomLiftOutlineTracksImeAndClampsSafely() {
        val density = Density(density = 2.625f, fontScale = 1f)
        val radiusPx = with(density) { 24.dp.toPx() }
        val cardSize = Size(width = 1000f, height = 1800f)

        // Keyboard closed -> full card height
        assertEquals(1800f, resolveEditorCardVisibleBottomPx(1800f, 0f, radiusPx), 0.01f)

        // Keyboard lifted by 760px -> visible bottom shrinks by exact 760px
        val liftedShape = BottomLiftedRoundedRectShape(cornerRadiusPx = radiusPx, bottomInsetPx = 760f)
        val liftedOutline = liftedShape.createOutline(cardSize, LayoutDirection.Ltr, density) as Outline.Rounded
        assertEquals(0f, liftedOutline.roundRect.top, 0.01f)
        assertEquals(1000f, liftedOutline.roundRect.right, 0.01f)
        assertEquals(1040f, liftedOutline.roundRect.bottom, 0.01f)
        assertEquals(radiusPx, liftedOutline.roundRect.bottomLeftCornerRadius.x, 0.01f)
        assertEquals(radiusPx, liftedOutline.roundRect.bottomRightCornerRadius.x, 0.01f)

        // Extreme IME lift (tiny split-screen / landscape) -> clamps to 2 * cornerRadius without inverting
        val extremeShape = BottomLiftedRoundedRectShape(cornerRadiusPx = radiusPx, bottomInsetPx = 2200f)
        val extremeOutline = extremeShape.createOutline(cardSize, LayoutDirection.Ltr, density) as Outline.Rounded
        assertEquals(radiusPx * 2f, extremeOutline.roundRect.bottom, 0.01f)
        assertEquals(radiusPx, extremeOutline.roundRect.bottomLeftCornerRadius.x, 0.01f)

        // Zero-height card does not crash or invert
        assertEquals(0f, resolveEditorCardVisibleBottomPx(0f, 400f, radiusPx), 0.01f)
    }

    @Test
    fun checklistRichTextSpansRoundTripSplitMergeAndConvertLosslessly() {
        val text = "Buy organic milk"
        var spans = RichTextSpanEngine.toggleBold(emptyList(), 0, 3, text.length)
        spans = RichTextSpanEngine.toggleItalic(spans, 4, 11, text.length)
        spans = RichTextSpanEngine.setTextColor(spans, 4, 11, text.length, 0xFFE53935L)
        spans = RichTextSpanEngine.setHighlightColor(spans, 12, 16, text.length, 0xFFFFEE32L)

        val item = ChecklistItem(id = "c1", text = text, isChecked = false, order = 0, spans = spans)
        val encoded = ChecklistCodec.encode(listOf(item))
        val decoded = ChecklistCodec.decode(encoded)
        assertEquals(listOf(item), decoded)

        // Legacy checklist JSON without `spans` field decodes cleanly with empty spans
        val legacyJson = """[{"id":"old1","text":"Legacy task","isChecked":false,"order":0}]"""
        val decodedLegacy = ChecklistCodec.decode(legacyJson)
        assertEquals(1, decodedLegacy.size)
        assertEquals("Legacy task", decodedLegacy[0].text)
        assertTrue(decodedLegacy[0].spans.isEmpty())

        // Split at offset 12 ("Buy organic " | "milk") preserves spans on both halves
        val beforeSpans = RichTextSpanEngine.sliceSpans(spans, 0, 12)
        val afterSpans = RichTextSpanEngine.sliceSpans(spans, 12, text.length)
        val (splitList, created) = ChecklistOperations.splitItem(
            items = listOf(item),
            itemId = "c1",
            beforeText = "Buy organic ",
            beforeSpans = beforeSpans,
            afterText = "milk",
            afterSpans = afterSpans,
            newItemId = "c2",
        )
        assertEquals(2, splitList.size)
        assertEquals("Buy organic ", splitList[0].text)
        assertTrue(RichTextSpanEngine.resolveStyleAt(splitList[0].spans, 0, 3, splitList[0].text.length).bold)
        assertEquals(0xFFE53935L, RichTextSpanEngine.resolveStyleAt(splitList[0].spans, 4, 11, splitList[0].text.length).textColorArgb)
        assertEquals("milk", created.text)
        assertEquals(0xFFFFEE32L, RichTextSpanEngine.resolveStyleAt(created.spans, 0, 4, created.text.length).highlightColorArgb)

        // Merge back joins text and restores original spans
        val merged = ChecklistOperations.mergeWithPrevious(splitList, "c2")
        assertEquals("c1", merged?.targetItemId)
        assertEquals(12, merged?.cursorOffset)
        assertEquals(1, merged?.items?.size)
        assertEquals(text, merged?.items?.first()?.text)
        assertEquals(spans, merged?.items?.first()?.spans)

        // Convert checklist -> plain body -> checklist preserves all formatting spans
        val (plainBody, bodySpans) = ChecklistOperations.toPlainBodyWithSpans(splitList)
        assertEquals("Buy organic\nmilk", plainBody)
        assertTrue(RichTextSpanEngine.resolveStyleAt(bodySpans, 0, 3, plainBody.length).bold)
        assertEquals(0xFFE53935L, RichTextSpanEngine.resolveStyleAt(bodySpans, 4, 11, plainBody.length).textColorArgb)
        assertEquals(0xFFFFEE32L, RichTextSpanEngine.resolveStyleAt(bodySpans, 12, 16, plainBody.length).highlightColorArgb)

        val reconverted = ChecklistOperations.fromBodyTextWithSpans(plainBody, bodySpans)
        assertEquals(2, reconverted.size)
        assertEquals("Buy organic", reconverted[0].text)
        assertTrue(RichTextSpanEngine.resolveStyleAt(reconverted[0].spans, 0, 3, reconverted[0].text.length).bold)
        assertEquals(0xFFE53935L, RichTextSpanEngine.resolveStyleAt(reconverted[0].spans, 4, 11, reconverted[0].text.length).textColorArgb)
        assertEquals("milk", reconverted[1].text)
        assertEquals(0xFFFFEE32L, RichTextSpanEngine.resolveStyleAt(reconverted[1].spans, 0, 4, reconverted[1].text.length).highlightColorArgb)
    }

    @Test
    fun checklistActiveReorderPreservesCompletedSlots() {
        val initial = listOf(
            ChecklistItem(id = "a", text = "First", isChecked = false, order = 0),
            ChecklistItem(id = "b", text = "Done", isChecked = true, order = 1),
            ChecklistItem(id = "c", text = "Second", isChecked = false, order = 2),
            ChecklistItem(id = "d", text = "Third", isChecked = false, order = 3),
        )

        // Move active index 2 ("d") to active index 0
        val reordered = ChecklistOperations.reorderActiveItem(initial, fromActiveIndex = 2, toActiveIndex = 0)
        assertEquals(listOf("d", "a", "c"), ChecklistOperations.activeItems(reordered).map { it.id })
        assertEquals(listOf("b"), ChecklistOperations.completedItems(reordered).map { it.id })
        // Completed item retains its slot index 1
        assertEquals(1, reordered.first { it.id == "b" }.order)
        assertEquals(listOf(0, 1, 2, 3), reordered.map { it.order })
    }

    @Test
    fun checklistCompletedReorderPreservesActiveSlotsAndReorderModeGuardsAutoReset() {
        // Conditional top-bar reorder icon visibility & auto-reset rules
        assertFalse(shouldShowChecklistReorderAction(0))
        assertTrue(shouldShowChecklistReorderAction(1))
        assertTrue(shouldShowChecklistReorderAction(4))
        assertFalse(resolveChecklistReorderMode(isReorderMode = false, checklistItemCount = 3))
        assertTrue(resolveChecklistReorderMode(isReorderMode = true, checklistItemCount = 3))
        assertFalse(resolveChecklistReorderMode(isReorderMode = true, checklistItemCount = 0))

        // Reordering completed items preserves active items in their exact slots
        val initial = listOf(
            ChecklistItem(id = "a1", text = "Active 1", isChecked = false, order = 0),
            ChecklistItem(id = "c1", text = "Done 1", isChecked = true, order = 1),
            ChecklistItem(id = "a2", text = "Active 2", isChecked = false, order = 2),
            ChecklistItem(id = "c2", text = "Done 2", isChecked = true, order = 3),
            ChecklistItem(id = "c3", text = "Done 3", isChecked = true, order = 4),
        )
        val reordered = ChecklistOperations.reorderCompletedItem(initial, fromCompletedIndex = 2, toCompletedIndex = 0)
        assertEquals(listOf("c3", "c1", "c2"), ChecklistOperations.completedItems(reordered).map { it.id })
        assertEquals(listOf("a1", "a2"), ChecklistOperations.activeItems(reordered).map { it.id })
        assertEquals(0, reordered.first { it.id == "a1" }.order)
        assertEquals(2, reordered.first { it.id == "a2" }.order)
        assertEquals(listOf(0, 1, 2, 3, 4), reordered.map { it.order })
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun blankUncheckedChecklistItemsCannotBeCheckedIntoCompleted() = runTest {
        val emptyActive = ChecklistItem(id = "e1", text = "", isChecked = false, order = 0)
        val whitespaceActive = ChecklistItem(id = "e2", text = "   ", isChecked = false, order = 1)
        val filledActive = ChecklistItem(id = "f1", text = "Pack passport", isChecked = false, order = 2)
        val legacyBlankCompleted = ChecklistItem(id = "e3", text = "", isChecked = true, order = 3)
        val items = listOf(emptyActive, whitespaceActive, filledActive, legacyBlankCompleted)

        assertFalse(ChecklistOperations.canToggleChecked(emptyActive))
        assertFalse(ChecklistOperations.canToggleChecked(whitespaceActive))
        assertTrue(ChecklistOperations.canToggleChecked(filledActive))
        // Legacy already-checked blank rows can still be unchecked to clean them up
        assertTrue(ChecklistOperations.canToggleChecked(legacyBlankCompleted))

        assertEquals(items, ChecklistOperations.toggleChecked(items, "e1"))
        assertEquals(items, ChecklistOperations.toggleChecked(items, "e2"))
        assertTrue(ChecklistOperations.toggleChecked(items, "f1").first { it.id == "f1" }.isChecked)
        assertFalse(ChecklistOperations.toggleChecked(items, "e3").first { it.id == "e3" }.isChecked)

        // ViewModel also ignores toggling blank unchecked items without polluting Undo history
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        try {
            val now = 1_700_000_000_000L
            val dao = FakeNoteDao(
                NoteEntity(
                    id = "n-blank-chk",
                    title = "Errands",
                    content = "",
                    checklistJson = ChecklistCodec.encode(listOf(emptyActive, filledActive)),
                    updatedAt = now,
                    createdAt = now,
                ),
            )
            val vm = EditorViewModel(NoteRepository(dao), clock = { now })
            vm.openNote("n-blank-chk")
            advanceUntilIdle()

            vm.onToggleChecklistItem("e1")
            assertFalse(vm.uiState.value.checklistItems.first { it.id == "e1" }.isChecked)
            assertFalse(vm.uiState.value.canUndo)

            vm.onToggleChecklistItem("f1")
            assertTrue(vm.uiState.value.checklistItems.first { it.id == "f1" }.isChecked)
            assertTrue(vm.uiState.value.canUndo)
            advanceUntilIdle()
        } finally {
            Dispatchers.resetMain()
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun checklistViewModelRichTextReorderAndUndoRedoFocusBehaveLikeKeep() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        try {
            var fakeNow = 1_700_000_000_000L
            val dao = FakeNoteDao(
                NoteEntity(
                    id = "n-chk",
                    title = "Groceries",
                    content = "",
                    checklistJson = ChecklistCodec.encode(
                        listOf(
                            ChecklistItem(id = "i1", text = "Apples", isChecked = false, order = 0),
                            ChecklistItem(id = "i2", text = "Bananas", isChecked = false, order = 1),
                            ChecklistItem(id = "i3", text = "Cherries", isChecked = false, order = 2),
                        ),
                    ),
                    updatedAt = fakeNow,
                    createdAt = fakeNow,
                ),
            )
            val vm = EditorViewModel(NoteRepository(dao), clock = { fakeNow })
            vm.openNote("n-chk")
            advanceUntilIdle()

            // Apply bold + color + highlight spans on checklist item i1
            val i1Spans = RichTextSpanEngine.setHighlightColor(
                RichTextSpanEngine.setTextColor(
                    RichTextSpanEngine.toggleBold(emptyList(), 0, 6, 6),
                    0,
                    6,
                    6,
                    0xFFFB8C00L,
                ),
                0,
                6,
                6,
                0xFF2EE09BL,
            )
            vm.onChecklistItemSpansChange("i1", i1Spans)
            assertEquals(i1Spans, vm.uiState.value.checklistItems.first { it.id == "i1" }.spans)

            // Drag reorder across multiple swaps is collapsed into a single Undo step
            vm.onBeginChecklistReorder()
            vm.onReorderActiveChecklistItem(2, 1)
            vm.onReorderActiveChecklistItem(1, 0)
            vm.onFinishChecklistReorder()
            assertEquals(listOf("i3", "i1", "i2"), vm.uiState.value.checklistItems.map { it.id })

            vm.onUndo()
            assertEquals(listOf("i1", "i2", "i3"), vm.uiState.value.checklistItems.map { it.id })

            // Deleting i3 then undoing restores i3 and sets externalChecklistFocusId to i3
            vm.onRemoveChecklistItem("i3")
            assertEquals(2, vm.uiState.value.checklistItems.size)
            vm.onUndo()
            assertEquals(3, vm.uiState.value.checklistItems.size)
            assertEquals("i3", vm.uiState.value.externalChecklistFocusId)

            // Checking i2 then undoing does NOT force keyboard focus onto i2
            vm.onToggleChecklistItem("i2")
            assertTrue(vm.uiState.value.checklistItems.first { it.id == "i2" }.isChecked)
            vm.onUndo()
            assertFalse(vm.uiState.value.checklistItems.first { it.id == "i2" }.isChecked)
            assertNull(vm.uiState.value.externalChecklistFocusId)

            // Reordering completed items collapses into a single Undo/Redo step and persists order
            vm.onToggleChecklistItem("i1")
            vm.onToggleChecklistItem("i2")
            vm.onToggleChecklistItem("i3")
            vm.onBeginChecklistReorder()
            vm.onReorderCompletedChecklistItem(2, 1)
            vm.onReorderCompletedChecklistItem(1, 0)
            vm.onFinishChecklistReorder()
            assertEquals(listOf("i3", "i1", "i2"), ChecklistOperations.completedItems(vm.uiState.value.checklistItems).map { it.id })
            vm.onUndo()
            assertEquals(listOf("i1", "i2", "i3"), ChecklistOperations.completedItems(vm.uiState.value.checklistItems).map { it.id })
            vm.onRedo()
            assertEquals(listOf("i3", "i1", "i2"), ChecklistOperations.completedItems(vm.uiState.value.checklistItems).map { it.id })
            advanceUntilIdle()
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun imeRewriteGuardBlocksSamsungFinishComposingEchoAndRebasesFastTypingAfterListEnter() {
        // Reproduces exact test27.mp4 failure:
        // User types "3. jdjdjs" (composing) and hits Enter -> handler rewrites to "3. jdjdjs\n4. "
        val base = "1. first\n2. never\n3. jdjdjs"
        val enterRaw = "$base\n"
        val continued = EditorListHelper.handleEnterContinuation(
            oldText = base,
            oldSelection = TextRange(base.length),
            newText = enterRaw,
            newSelection = TextRange(enterRaw.length),
        )!!
        assertEquals("$base\n4. ", continued.text)
        assertEquals("4. ", continued.insertedPrefix)

        val guard = PendingImeRewrite(
            preRewriteText = enterRaw,
            preRewriteCursor = enterRaw.length,
            rewrittenText = continued.text,
            rewrittenSelection = continued.selection,
            insertedPrefix = continued.insertedPrefix,
            createdAtMs = 1_000L,
        )

        // 1. Stale finishComposingText() echo arriving 5ms later with pre-rewrite buffer must be IGNORED
        val echoResult = EditorListHelper.reconcileIncomingAfterRewrite(
            guard = guard,
            incoming = TextFieldValue(enterRaw, TextRange(enterRaw.length)),
            nowMs = 1_005L,
        )
        assertEquals(ImeRewriteReconciliation.IgnoreStaleEcho, echoResult)

        // 2. Fast typing 'b' into stale buffer before restartInput finishes is rebased AFTER "4. "
        val fastTyped = EditorListHelper.reconcileIncomingAfterRewrite(
            guard = guard,
            incoming = TextFieldValue("${enterRaw}b", TextRange(enterRaw.length + 1)),
            nowMs = 1_015L,
        )
        assertTrue(fastTyped is ImeRewriteReconciliation.Rebased)
        val rebased = fastTyped as ImeRewriteReconciliation.Rebased
        assertEquals("$base\n4. b", rebased.value.text)
        assertEquals(TextRange(continued.text.length + 1), rebased.value.selection)

        // 3. Stale-buffer autocorrect right before '\n' (e.g. "djjs\n" -> "djjsd\n") preserves "4. "
        val autocorrected = EditorListHelper.reconcileIncomingAfterRewrite(
            guard = guard,
            incoming = TextFieldValue("1. first\n2. never\n3. jdjdjsd\n", TextRange(29)),
            nowMs = 1_020L,
        )
        assertTrue(autocorrected is ImeRewriteReconciliation.Rebased)
        assertEquals(
            "1. first\n2. never\n3. jdjdjsd\n4. ",
            (autocorrected as ImeRewriteReconciliation.Rebased).value.text,
        )

        // 4. Normal post-resync typing and real Backspace (deleting 1 char from "4. ") pass straight through
        assertEquals(
            ImeRewriteReconciliation.Synced,
            EditorListHelper.reconcileIncomingAfterRewrite(
                guard = guard,
                incoming = TextFieldValue("${continued.text}x", TextRange(continued.text.length + 1)),
                nowMs = 1_030L,
            ),
        )
        assertEquals(
            ImeRewriteReconciliation.Synced,
            EditorListHelper.reconcileIncomingAfterRewrite(
                guard = guard,
                incoming = TextFieldValue("$base\n4.", TextRange(continued.text.length - 1)),
                nowMs = 1_030L,
            ),
        )

        // 5. Empty-list exit stale echo (e.g. "1. a\n2. \n" -> "1. a\n") is also ignored
        val exitGuard = PendingImeRewrite(
            preRewriteText = "1. a\n2. \n",
            preRewriteCursor = 9,
            rewrittenText = "1. a\n",
            rewrittenSelection = TextRange(5),
            insertedPrefix = "",
            createdAtMs = 2_000L,
        )
        assertEquals(
            ImeRewriteReconciliation.IgnoreStaleEcho,
            EditorListHelper.reconcileIncomingAfterRewrite(
                guard = exitGuard,
                incoming = TextFieldValue("1. a\n2. \n", TextRange(9)),
                nowMs = 2_010L,
            ),
        )
    }

    @Test
    fun listEnterHandlesBatchedNextCharMidListRenumberingAndCursorAwareIndentOutdent() {
        // Batched Enter + next character arriving in the same IME commit still inserts bullet/number
        val batchedBullet = EditorListHelper.handleEnterContinuation(
            oldText = "• one",
            oldSelection = TextRange(5),
            newText = "• one\nt",
            newSelection = TextRange(7),
        )
        assertEquals("• one\n• t", batchedBullet?.text)
        assertEquals(TextRange(9), batchedBullet?.selection)

        // Inserting mid-list renumbers subsequent contiguous numbered lines cleanly
        val midListOld = "1. Alpha\n2. Beta\n3. Gamma"
        val midListEnter = "1. Alpha\n\n2. Beta\n3. Gamma"
        val midListResult = EditorListHelper.handleEnterContinuation(
            oldText = midListOld,
            oldSelection = TextRange(8),
            newText = midListEnter,
            newSelection = TextRange(9),
        )
        assertEquals("1. Alpha\n2. \n3. Beta\n4. Gamma", midListResult?.text)
        assertEquals(TextRange(12), midListResult?.selection)

        // Indent and outdent operate on the cursor's current line (not hardcoded last line) and preserve spans
        val multiLine = "First line\nSecond line\nThird line"
        val secondLineSpan = RichTextSpanEngine.toggleBold(emptyList(), 11, 17, multiLine.length)
        // Cursor in middle of line 2 ("Sec|ond line", offset 14)
        val indented = EditorListHelper.indentLines(multiLine, TextRange(14))
        assertEquals("First line\n    Second line\nThird line", indented.text)
        assertEquals(TextRange(18), indented.selection)
        val shiftedSpans = RichTextSpanEngine.applyRangeReplacements(
            oldSpans = secondLineSpan,
            replacements = indented.rangeReplacements,
            newTextLength = indented.text.length,
        )
        assertEquals("Second", indented.text.substring(shiftedSpans[0].start, shiftedSpans[0].end))

        // Outdent restores line 2 and cursor cleanly
        val outdented = EditorListHelper.outdentLines(indented.text, indented.selection)
        assertEquals(multiLine, outdented?.text)
        assertEquals(TextRange(14), outdented?.selection)
    }

    @Test
    fun exitingEditorStaysMountedOnlyWhileSmoothImeHideIsStillAnimating() {
        // Visual exit finished while smooth IME hide is still animating -> hold composition alive
        assertTrue(
            shouldHoldEditorMountedAfterVisualExit(
                isEditorVisible = false,
                isVisualExitComplete = true,
                isImeHideAnimating = true,
                imeHideHoldTimedOut = false,
            ),
        )

        // Smooth IME hide finished -> release editor immediately
        assertFalse(
            shouldHoldEditorMountedAfterVisualExit(
                isEditorVisible = false,
                isVisualExitComplete = true,
                isImeHideAnimating = false,
                imeHideHoldTimedOut = false,
            ),
        )

        // Safety timeout elapsed -> never hold indefinitely
        assertFalse(
            shouldHoldEditorMountedAfterVisualExit(
                isEditorVisible = false,
                isVisualExitComplete = true,
                isImeHideAnimating = true,
                imeHideHoldTimedOut = true,
            ),
        )

        // Editor reopened or still running its visual exit -> not in post-exit hold state
        assertFalse(
            shouldHoldEditorMountedAfterVisualExit(
                isEditorVisible = true,
                isVisualExitComplete = true,
                isImeHideAnimating = true,
                imeHideHoldTimedOut = false,
            ),
        )
        assertFalse(
            shouldHoldEditorMountedAfterVisualExit(
                isEditorVisible = false,
                isVisualExitComplete = false,
                isImeHideAnimating = true,
                imeHideHoldTimedOut = false,
            ),
        )
    }

    @Test
    fun openNotePopulatesNewAndExistingNotesSynchronouslyWithoutAsyncWait() {
        val fakeNow = 1_700_000_000_000L
        val existing = NoteEntity(
            id = "n-fast",
            title = "Fast Open",
            content = "Instant body text",
            colorKey = "sage",
            isPinned = true,
            sortOrder = 2,
            createdAt = fakeNow - 10_000L,
            updatedAt = fakeNow - 1_000L,
        )
        val vm = EditorViewModel(NoteRepository(FakeNoteDao(existing)), clock = { fakeNow })

        // New note with precomputed sortOrder is loaded synchronously before any coroutine runs
        vm.openNote(noteId = null, nextRegularSortOrder = -3)
        val newState = vm.uiState.value
        assertTrue(newState.isLoaded)
        assertTrue(newState.isNewNote)
        assertTrue(newState.isBlankNote)
        assertFalse(newState.hasPersistedOnce)
        assertEquals(-3, newState.sortOrder)
        assertTrue(newState.noteId.isNotBlank())

        // Existing note with cached entity is loaded synchronously before any coroutine runs
        vm.openNote(noteId = existing.id, initialNote = existing)
        val existingState = vm.uiState.value
        assertTrue(existingState.isLoaded)
        assertFalse(existingState.isNewNote)
        assertTrue(existingState.hasPersistedOnce)
        assertEquals("n-fast", existingState.noteId)
        assertEquals("Fast Open", existingState.title)
        assertEquals("Instant body text", existingState.content)
        assertEquals("sage", existingState.colorKey)
        assertTrue(existingState.isPinned)
    }

    @Test
    fun lazyMountedOverlayStaysMountedOnlyWhileVisibleOrAnimatingOut() {
        // Hidden & idle & settled closed -> do not mount on cold editor open
        assertFalse(
            shouldKeepLazyOverlayMounted(
                visible = false,
                isIdle = true,
                currentState = false,
            ),
        )
        // Becoming visible -> mount immediately
        assertTrue(
            shouldKeepLazyOverlayMounted(
                visible = true,
                isIdle = true,
                currentState = false,
            ),
        )
        // Closing while exit transition is still running -> keep mounted until exit completes
        assertTrue(
            shouldKeepLazyOverlayMounted(
                visible = false,
                isIdle = false,
                currentState = true,
            ),
        )
        assertTrue(
            shouldKeepLazyOverlayMounted(
                visible = false,
                isIdle = true,
                currentState = true,
            ),
        )
        assertTrue(
            shouldKeepLazyOverlayMounted(
                visible = false,
                isIdle = false,
                currentState = false,
            ),
        )
    }

    @Test
    fun attachmentContextMenuActionsAndMimeTypesMatchAttachmentKinds() {
        // Images & sketches offer Copy, Send, and Delete
        assertEquals(
            listOf(AttachmentMenuAction.COPY, AttachmentMenuAction.SEND, AttachmentMenuAction.DELETE),
            NoteAttachmentManager.menuActionsFor(AttachmentType.IMAGE),
        )
        assertEquals(
            listOf(AttachmentMenuAction.COPY, AttachmentMenuAction.SEND, AttachmentMenuAction.DELETE),
            NoteAttachmentManager.menuActionsFor(AttachmentType.SKETCH),
        )
        assertTrue(NoteAttachmentManager.supportsCopy(AttachmentType.IMAGE))
        assertTrue(NoteAttachmentManager.supportsCopy(AttachmentType.SKETCH))
        assertEquals("image/*", NoteAttachmentManager.shareMimeTypeFor(AttachmentType.IMAGE))
        assertEquals("image/*", NoteAttachmentManager.shareMimeTypeFor(AttachmentType.SKETCH))

        // Audio offers ONLY Send and Delete (no Copy)
        val audioActions = NoteAttachmentManager.menuActionsFor(AttachmentType.AUDIO)
        assertEquals(
            listOf(AttachmentMenuAction.SEND, AttachmentMenuAction.DELETE),
            audioActions,
        )
        assertFalse(AttachmentMenuAction.COPY in audioActions)
        assertFalse(NoteAttachmentManager.supportsCopy(AttachmentType.AUDIO))
        assertEquals("audio/*", NoteAttachmentManager.shareMimeTypeFor(AttachmentType.AUDIO))

        // Plain image filename detection
        assertTrue(NoteAttachmentManager.isPlainImageFileName("sketch_123.png"))
        assertTrue(NoteAttachmentManager.isPlainImageFileName("photo.JPG"))
        assertTrue(NoteAttachmentManager.isPlainImageFileName("pic.jpeg"))
        assertTrue(NoteAttachmentManager.isPlainImageFileName("sticker.webp"))
        assertFalse(NoteAttachmentManager.isPlainImageFileName("voice.m4a"))
        assertFalse(NoteAttachmentManager.isPlainImageFileName("sketch_raw"))
    }

    @Test
    fun anchoredAttachmentPopupClampsSafelyWithinViewportBounds() {
        // Normal mid-screen anchor -> opens above finger, centered horizontally
        val mid = computeAnchoredPopupPlacement(
            anchorX = 500f,
            anchorY = 900f,
            containerWidthPx = 1080f,
            containerHeightPx = 2400f,
            popupWidthPx = 400f,
            popupHeightPx = 320f,
            horizontalMarginPx = 32f,
            topSafePx = 120f,
            bottomSafePx = 220f,
            verticalGapPx = 24f,
        )
        assertEquals(300, mid.leftPx)
        assertEquals(556, mid.topPx)
        assertEquals(1f, mid.originY, 0.001f)

        // Near top-left corner -> flips below anchor and clamps inside horizontal margin
        val topLeft = computeAnchoredPopupPlacement(
            anchorX = 40f,
            anchorY = 150f,
            containerWidthPx = 1080f,
            containerHeightPx = 2400f,
            popupWidthPx = 400f,
            popupHeightPx = 320f,
            horizontalMarginPx = 32f,
            topSafePx = 120f,
            bottomSafePx = 220f,
            verticalGapPx = 24f,
        )
        assertEquals(32, topLeft.leftPx)
        assertEquals(174, topLeft.topPx)
        assertEquals(0f, topLeft.originY, 0.001f)

        // Near bottom-right corner -> clamps strictly inside right edge & above bottom safe zone
        val bottomRight = computeAnchoredPopupPlacement(
            anchorX = 1060f,
            anchorY = 2300f,
            containerWidthPx = 1080f,
            containerHeightPx = 2400f,
            popupWidthPx = 400f,
            popupHeightPx = 320f,
            horizontalMarginPx = 32f,
            topSafePx = 120f,
            bottomSafePx = 220f,
            verticalGapPx = 24f,
        )
        assertEquals(648, bottomRight.leftPx)
        assertTrue(bottomRight.topPx + 320 <= 2400 - 220)
    }

    private class FakeNoteDao(vararg initial: NoteEntity) : NoteDao {
        private val notes = LinkedHashMap<String, NoteEntity>().apply {
            initial.forEach { put(it.id, it) }
        }
        private val flow = MutableStateFlow(notes.values.toList())

        override fun observeAllNotes(): Flow<List<NoteEntity>> = flow
        override fun observeAllNotesIncludingTrash(): Flow<List<NoteEntity>> = flow
        override suspend fun getAllNotesOnce(): List<NoteEntity> = notes.values.filter { it.deletedAt == null }
        override suspend fun getAllNotesIncludingTrashOnce(): List<NoteEntity> = notes.values.toList()
        override suspend fun getNoteById(id: String): NoteEntity? = notes[id]?.takeIf { it.deletedAt == null }
        override fun observeNoteById(id: String): Flow<NoteEntity?> = MutableStateFlow(notes[id])
        override suspend fun getMinSortOrder(isPinned: Boolean): Int? = 0
        override suspend fun upsertNote(note: NoteEntity) { notes[note.id] = note }
        override suspend fun upsertNotes(notes: List<NoteEntity>) { notes.forEach { this.notes[it.id] = it } }
        override suspend fun updateNoteSortOrder(id: String, sortOrder: Int, syncUpdatedAt: Long) {}
        override suspend fun softDeleteByIds(ids: List<String>, deletedAt: Long, syncUpdatedAt: Long) {}
        override suspend fun deleteByIds(ids: List<String>) { ids.forEach { notes.remove(it) } }
        override suspend fun updatePinned(ids: List<String>, pinned: Boolean, syncUpdatedAt: Long) {
            ids.forEach { id -> notes[id]?.let { notes[id] = it.copy(isPinned = pinned, syncUpdatedAt = syncUpdatedAt) } }
        }
    }
}
