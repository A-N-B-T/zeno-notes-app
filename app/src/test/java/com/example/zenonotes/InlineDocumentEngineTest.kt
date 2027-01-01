package com.example.zenonotes

import androidx.compose.ui.text.TextRange
import com.example.zenonotes.data.local.AttachmentType
import com.example.zenonotes.data.local.NoteAttachment
import com.example.zenonotes.data.local.NoteAttachmentCodec
import com.example.zenonotes.data.local.NoteDao
import com.example.zenonotes.data.local.NoteEntity
import com.example.zenonotes.data.local.RichTextSpanEngine
import com.example.zenonotes.data.local.RichTextStyle
import com.example.zenonotes.data.repository.NoteRepository
import com.example.zenonotes.ui.util.InlineDocumentBlock
import com.example.zenonotes.ui.util.InlineDocumentEngine
import com.example.zenonotes.ui.util.NotePage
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
import org.junit.Assert.assertTrue
import org.junit.Test

class InlineDocumentEngineTest {

    private fun imageAttachment(
        id: String,
        anchorOffset: Int = -1,
        anchorOrder: Int = 0,
        preferPreviousPage: Boolean = false,
    ) = NoteAttachment(
        id = id,
        type = AttachmentType.IMAGE,
        filePath = "/tmp/$id.jpg",
        displayName = id,
        anchorOffset = anchorOffset,
        anchorOrder = anchorOrder,
        preferPreviousPage = preferPreviousPage,
    )

    private fun audioAttachment(
        id: String,
        anchorOffset: Int = -1,
        anchorOrder: Int = 0,
    ) = NoteAttachment(
        id = id,
        type = AttachmentType.AUDIO,
        filePath = "/tmp/$id.m4a",
        displayName = id,
        durationMs = 15_000L,
        anchorOffset = anchorOffset,
        anchorOrder = anchorOrder,
    )

    @Test
    fun insertAttachmentAtMiddleOfLineSplitsCleanlyAndPreservesSpans() {
        val text = "Hello world"
        // Bold "world" (6..11)
        val spans = RichTextSpanEngine.toggleBold(emptyList(), 6, 11, text.length)
        val initialBlocks = InlineDocumentEngine.buildBlocks(text, emptyList())
        val firstSeg = (initialBlocks[0] as InlineDocumentBlock.TextBlock).segment

        val inserted = InlineDocumentEngine.insertAttachment(
            fullContent = text,
            fullSpans = spans,
            allAttachments = emptyList(),
            newAttachment = imageAttachment("img1"),
            targetSegment = firstSeg,
            cursorOffsetInSegment = 6,
        )

        assertEquals("Hello \nworld", inserted.content)
        assertEquals(1, inserted.attachments.size)
        assertEquals(7, inserted.attachments[0].anchorOffset)
        assertEquals(InlineDocumentEngine.segmentKeyAfter("img1"), inserted.focusSegmentKey)
        assertEquals(TextRange(0), inserted.localSelection)
        assertEquals(TextRange(7), inserted.globalSelection)

        // Bold span shifted from 6..11 to 7..12 ("world")
        assertTrue(RichTextSpanEngine.resolveStyleAt(inserted.spans, 7, 12, inserted.content.length).bold)
        assertFalse(RichTextSpanEngine.resolveStyleAt(inserted.spans, 0, 6, inserted.content.length).bold)

        // Rebuilt blocks display cleanly with no stray newlines
        val blocks = InlineDocumentEngine.buildBlocks(inserted.content, inserted.attachments)
        assertEquals(3, blocks.size)
        assertEquals("Hello ", (blocks[0] as InlineDocumentBlock.TextBlock).segment.displayText)
        assertEquals("img1", (blocks[1] as InlineDocumentBlock.AttachmentBlock).attachment.id)
        assertEquals("world", (blocks[2] as InlineDocumentBlock.TextBlock).segment.displayText)
    }

    @Test
    fun insertAttachmentBetweenLinesAvoidsPhantomBlankLines() {
        val text = "First line\nSecond line"
        val seg = (InlineDocumentEngine.buildBlocks(text, emptyList())[0] as InlineDocumentBlock.TextBlock).segment

        // Case A: Cursor right before `\n` ("First line|\nSecond line")
        val resBeforeNl = InlineDocumentEngine.insertAttachment(
            fullContent = text,
            fullSpans = emptyList(),
            allAttachments = emptyList(),
            newAttachment = imageAttachment("imgA"),
            targetSegment = seg,
            cursorOffsetInSegment = 10,
        )
        assertEquals("First line\nSecond line", resBeforeNl.content)
        val blocksA = InlineDocumentEngine.buildBlocks(resBeforeNl.content, resBeforeNl.attachments)
        assertEquals("First line", (blocksA[0] as InlineDocumentBlock.TextBlock).segment.displayText)
        assertEquals("Second line", (blocksA[2] as InlineDocumentBlock.TextBlock).segment.displayText)

        // Case B: Cursor right after `\n` ("First line\n|Second line")
        val resAfterNl = InlineDocumentEngine.insertAttachment(
            fullContent = text,
            fullSpans = emptyList(),
            allAttachments = emptyList(),
            newAttachment = imageAttachment("imgB"),
            targetSegment = seg,
            cursorOffsetInSegment = 11,
        )
        assertEquals("First line\nSecond line", resAfterNl.content)
        val blocksB = InlineDocumentEngine.buildBlocks(resAfterNl.content, resAfterNl.attachments)
        assertEquals("First line", (blocksB[0] as InlineDocumentBlock.TextBlock).segment.displayText)
        assertEquals("Second line", (blocksB[2] as InlineDocumentBlock.TextBlock).segment.displayText)
    }

    @Test
    fun insertAtEndCreatesEditableSpaceBelowAndTypingBelowWorksCleanly() {
        val initial = "Top note"
        val seg0 = (InlineDocumentEngine.buildBlocks(initial, emptyList())[0] as InlineDocumentBlock.TextBlock).segment

        val inserted = InlineDocumentEngine.insertAttachment(
            fullContent = initial,
            fullSpans = emptyList(),
            allAttachments = emptyList(),
            newAttachment = audioAttachment("aud1"),
            targetSegment = seg0,
            cursorOffsetInSegment = initial.length,
        )

        assertEquals("Top note\n", inserted.content)
        assertEquals(9, inserted.attachments[0].anchorOffset)
        assertEquals(InlineDocumentEngine.segmentKeyAfter("aud1"), inserted.focusSegmentKey)

        // Rebuild blocks: Segment 1 below audio is empty and ready to edit
        val blocksAfterInsert = InlineDocumentEngine.buildBlocks(inserted.content, inserted.attachments)
        val segBelow = (blocksAfterInsert[2] as InlineDocumentBlock.TextBlock).segment
        assertEquals("", segBelow.displayText)
        assertEquals(InlineDocumentEngine.segmentKeyAfter("aud1"), segBelow.stableKey)

        // User taps below audio and types "Caption below"
        val edited = InlineDocumentEngine.applySegmentTextEdit(
            fullContent = inserted.content,
            fullSpans = inserted.spans,
            allAttachments = inserted.attachments,
            segment = segBelow,
            newDisplayText = "Caption below",
            oldLocalSelection = TextRange(0),
            newLocalSelection = TextRange("Caption below".length),
            typingStyle = RichTextStyle(),
        )
        assertEquals("Top note\nCaption below", edited.content)
        assertEquals(9, edited.attachments[0].anchorOffset)

        val blocksFinal = InlineDocumentEngine.buildBlocks(edited.content, edited.attachments)
        assertEquals("Top note", (blocksFinal[0] as InlineDocumentBlock.TextBlock).segment.displayText)
        assertEquals("aud1", (blocksFinal[1] as InlineDocumentBlock.AttachmentBlock).attachment.id)
        assertEquals("Caption below", (blocksFinal[2] as InlineDocumentBlock.TextBlock).segment.displayText)
    }

    @Test
    fun consecutiveAttachmentsKeepOrderAndAllowTypingBetweenAndAbove() {
        // Blank note -> insert img1 -> immediately insert aud2 -> type between them -> type above img1
        val blankSeg = (InlineDocumentEngine.buildBlocks("", emptyList())[0] as InlineDocumentBlock.TextBlock).segment
        val r1 = InlineDocumentEngine.insertAttachment(
            fullContent = "",
            fullSpans = emptyList(),
            allAttachments = emptyList(),
            newAttachment = imageAttachment("img1"),
            targetSegment = blankSeg,
            cursorOffsetInSegment = 0,
        )
        val b1 = InlineDocumentEngine.buildBlocks(r1.content, r1.attachments)
        val segAfterImg1 = (b1[2] as InlineDocumentBlock.TextBlock).segment

        val r2 = InlineDocumentEngine.insertAttachment(
            fullContent = r1.content,
            fullSpans = r1.spans,
            allAttachments = r1.attachments,
            newAttachment = audioAttachment("aud2"),
            targetSegment = segAfterImg1,
            cursorOffsetInSegment = 0,
        )
        assertEquals(listOf("img1", "aud2"), r2.attachments.map { it.id })
        assertEquals(listOf(0, 1), r2.attachments.map { it.anchorOrder })

        val b2 = InlineDocumentEngine.buildBlocks(r2.content, r2.attachments)
        assertEquals(5, b2.size) // seg0, img1, segBetween, aud2, segBottom
        val segBetween = (b2[2] as InlineDocumentBlock.TextBlock).segment

        // Type between img1 and aud2
        val r3 = InlineDocumentEngine.applySegmentTextEdit(
            fullContent = r2.content,
            fullSpans = r2.spans,
            allAttachments = r2.attachments,
            segment = segBetween,
            newDisplayText = "Middle",
            oldLocalSelection = TextRange(0),
            newLocalSelection = TextRange(6),
            typingStyle = RichTextStyle(),
        )
        assertEquals("Middle\n", r3.content)
        assertEquals(0, r3.attachments.first { it.id == "img1" }.anchorOffset)
        assertEquals(7, r3.attachments.first { it.id == "aud2" }.anchorOffset)

        // Type above img1 -> shifts BOTH img1 and aud2
        val b3 = InlineDocumentEngine.buildBlocks(r3.content, r3.attachments)
        val segTop = (b3[0] as InlineDocumentBlock.TextBlock).segment
        val r4 = InlineDocumentEngine.applySegmentTextEdit(
            fullContent = r3.content,
            fullSpans = r3.spans,
            allAttachments = r3.attachments,
            segment = segTop,
            newDisplayText = "Header",
            oldLocalSelection = TextRange(0),
            newLocalSelection = TextRange(6),
            typingStyle = RichTextStyle(),
        )
        assertEquals("Header\nMiddle\n", r4.content)
        assertEquals(7, r4.attachments.first { it.id == "img1" }.anchorOffset)
        assertEquals(14, r4.attachments.first { it.id == "aud2" }.anchorOffset)

        val b4 = InlineDocumentEngine.buildBlocks(r4.content, r4.attachments)
        assertEquals("Header", (b4[0] as InlineDocumentBlock.TextBlock).segment.displayText)
        assertEquals("img1", (b4[1] as InlineDocumentBlock.AttachmentBlock).attachment.id)
        assertEquals("Middle", (b4[2] as InlineDocumentBlock.TextBlock).segment.displayText)
        assertEquals("aud2", (b4[3] as InlineDocumentBlock.AttachmentBlock).attachment.id)
        assertEquals("", (b4[4] as InlineDocumentBlock.TextBlock).segment.displayText)
    }

    @Test
    fun legacyAttachmentsWithoutAnchorOffsetDecodeAndSeparateTextCleanly() {
        val legacyJson = """[{"id":"old1","type":"IMAGE","filePath":"/tmp/old1.jpg","displayName":"Photo","durationMs":0,"width":800,"height":600,"createdAt":1000}]"""
        val decoded = NoteAttachmentCodec.decode(legacyJson)
        assertEquals(1, decoded.size)
        assertEquals(-1, decoded[0].anchorOffset)
        assertEquals(0, decoded[0].anchorOrder)
        assertFalse(decoded[0].preferPreviousPage)

        val content = "Legacy text"
        val blocks = InlineDocumentEngine.buildBlocks(content, decoded)
        assertEquals(3, blocks.size)
        assertEquals("Legacy text", (blocks[0] as InlineDocumentBlock.TextBlock).segment.displayText)
        assertEquals("", (blocks[2] as InlineDocumentBlock.TextBlock).segment.displayText)

        // Typing below legacy attachment automatically inserts `\n` so text never glues together
        val segBelow = (blocks[2] as InlineDocumentBlock.TextBlock).segment
        val edited = InlineDocumentEngine.applySegmentTextEdit(
            fullContent = content,
            fullSpans = emptyList(),
            allAttachments = decoded,
            segment = segBelow,
            newDisplayText = "New caption",
            oldLocalSelection = TextRange(0),
            newLocalSelection = TextRange(11),
            typingStyle = RichTextStyle(),
        )
        assertEquals("Legacy text\nNew caption", edited.content)
        assertEquals(12, edited.attachments[0].anchorOffset)
    }

    @Test
    fun removeTrailingAttachmentCleansStructuralNewlineWhileKeepingMiddleParagraphBreak() {
        val seg = (InlineDocumentEngine.buildBlocks("Hello", emptyList())[0] as InlineDocumentBlock.TextBlock).segment
        val inserted = InlineDocumentEngine.insertAttachment(
            fullContent = "Hello",
            fullSpans = emptyList(),
            allAttachments = emptyList(),
            newAttachment = imageAttachment("img1"),
            targetSegment = seg,
            cursorOffsetInSegment = 5,
        )
        assertEquals("Hello\n", inserted.content)

        val removed = InlineDocumentEngine.removeAttachment(
            fullContent = inserted.content,
            fullSpans = inserted.spans,
            allAttachments = inserted.attachments,
            attachmentId = "img1",
        )
        assertEquals("Hello", removed.content)
        assertTrue(removed.attachments.isEmpty())

        // Middle attachment removal preserves the newline between paragraphs
        val midSeg = (InlineDocumentEngine.buildBlocks("Line 1\nLine 2", emptyList())[0] as InlineDocumentBlock.TextBlock).segment
        val midIns = InlineDocumentEngine.insertAttachment(
            fullContent = "Line 1\nLine 2",
            fullSpans = emptyList(),
            allAttachments = emptyList(),
            newAttachment = imageAttachment("mid"),
            targetSegment = midSeg,
            cursorOffsetInSegment = 6,
        )
        val midRem = InlineDocumentEngine.removeAttachment(
            fullContent = midIns.content,
            fullSpans = midIns.spans,
            allAttachments = midIns.attachments,
            attachmentId = "mid",
        )
        assertEquals("Line 1\nLine 2", midRem.content)
    }

    @Test
    fun horizontalPaginationAssignsAttachmentsToExactPagesAndShiftsLaterPagesOnEdit() {
        val pages = listOf(
            NotePage(pageIndex = 0, startIndex = 0, endIndex = 20, text = "Page 1 line A\nLine B", isFirstPage = true),
            NotePage(pageIndex = 1, startIndex = 21, endIndex = 41, text = "Page 2 line C\nLine D", isFirstPage = false),
            NotePage(pageIndex = 2, startIndex = 42, endIndex = 60, text = "Page 3 final text!", isFirstPage = false),
        )
        val fullText = "Page 1 line A\nLine B\nPage 2 line C\nLine D\nPage 3 final text!"

        val attPage1Mid = imageAttachment("p1_mid", anchorOffset = 14, anchorOrder = 0)
        val attPage1End = imageAttachment("p1_end", anchorOffset = 21, anchorOrder = 1, preferPreviousPage = true)
        val attPage2Top = audioAttachment("p2_top", anchorOffset = 21, anchorOrder = 2)
        val attPage2Mid = imageAttachment("p2_mid", anchorOffset = 35, anchorOrder = 3)
        val attPage3End = imageAttachment("p3_end", anchorOffset = fullText.length, anchorOrder = 4)

        val all = listOf(attPage1Mid, attPage1End, attPage2Top, attPage2Mid, attPage3End)
        val buckets = InlineDocumentEngine.partitionAttachmentsByPage(pages, all, fullText.length)

        assertEquals(3, buckets.size)
        assertEquals(listOf("p1_mid", "p1_end"), buckets[0].map { it.id })
        assertEquals(listOf("p2_top", "p2_mid"), buckets[1].map { it.id })
        assertEquals(listOf("p3_end"), buckets[2].map { it.id })

        // Editing Page 2's first segment uses precedingAttachmentId = "p1_end", so Page 1 attachments
        // remain untouched while Page 2 and Page 3 attachments shift accurately!
        val page2Blocks = InlineDocumentEngine.buildBlocks(
            content = fullText,
            attachments = buckets[1],
            rangeStart = pages[1].startIndex,
            rangeEnd = pages[1].endIndex,
            precedingAttachmentId = buckets[0].last().id,
        )
        val page2SegBetweenTopAndMid = (page2Blocks[2] as InlineDocumentBlock.TextBlock).segment
        assertEquals(InlineDocumentEngine.segmentKeyAfter("p2_top"), page2SegBetweenTopAndMid.stableKey)

        val edited = InlineDocumentEngine.applySegmentTextEdit(
            fullContent = fullText,
            fullSpans = emptyList(),
            allAttachments = all,
            segment = page2SegBetweenTopAndMid,
            newDisplayText = page2SegBetweenTopAndMid.displayText + "++",
            oldLocalSelection = TextRange(page2SegBetweenTopAndMid.displayText.length),
            newLocalSelection = TextRange(page2SegBetweenTopAndMid.displayText.length + 2),
            typingStyle = RichTextStyle(),
        )
        // Page 1 attachments & p2_top stay fixed; p2_mid and p3_end shift by +2
        assertEquals(14, edited.attachments.first { it.id == "p1_mid" }.anchorOffset)
        assertEquals(21, edited.attachments.first { it.id == "p1_end" }.anchorOffset)
        assertEquals(21, edited.attachments.first { it.id == "p2_top" }.anchorOffset)
        assertEquals(37, edited.attachments.first { it.id == "p2_mid" }.anchorOffset)
        assertEquals(fullText.length + 2, edited.attachments.first { it.id == "p3_end" }.anchorOffset)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun editorViewModelUndoAndRedoRestoreInlineAttachmentsAndTextAtomically() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        try {
            var fakeNow = 1_700_000_000_000L
            val dao = InlineFakeNoteDao(
                NoteEntity(
                    id = "n-inline",
                    title = "Travel",
                    content = "Before After",
                    createdAt = fakeNow,
                    updatedAt = fakeNow,
                ),
            )
            val vm = EditorViewModel(NoteRepository(dao), clock = { fakeNow })
            vm.openNote("n-inline")
            advanceUntilIdle()

            // Insert attachment at offset 7 ("Before |After")
            val seg = (InlineDocumentEngine.buildBlocks(vm.uiState.value.content, emptyList())[0] as InlineDocumentBlock.TextBlock).segment
            val inserted = InlineDocumentEngine.insertAttachment(
                fullContent = vm.uiState.value.content,
                fullSpans = vm.uiState.value.spans,
                allAttachments = vm.uiState.value.attachments,
                newAttachment = imageAttachment("photo1"),
                targetSegment = seg,
                cursorOffsetInSegment = 7,
            )
            fakeNow += 500L
            vm.onApplyInlineAttachmentChange(
                newContent = inserted.content,
                newSpans = inserted.spans,
                newAttachments = inserted.attachments,
                newSelection = inserted.globalSelection,
                focusSegmentKey = inserted.focusSegmentKey,
            )
            advanceUntilIdle()

            assertEquals("Before \nAfter", vm.uiState.value.content)
            assertEquals(1, vm.uiState.value.attachments.size)
            assertEquals("photo1", vm.uiState.value.attachments[0].id)
            assertTrue(vm.uiState.value.canUndo)

            // Undo removes the inline attachment and restores "Before After"
            vm.onUndo()
            assertEquals("Before After", vm.uiState.value.content)
            assertTrue(vm.uiState.value.attachments.isEmpty())
            assertTrue(vm.uiState.value.canRedo)
            assertTrue(vm.isAttachmentReferencedInHistory("/tmp/photo1.jpg"))

            // Redo restores the inline attachment at exact offset 8
            vm.onRedo()
            assertEquals("Before \nAfter", vm.uiState.value.content)
            assertEquals(1, vm.uiState.value.attachments.size)
            assertEquals(8, vm.uiState.value.attachments[0].anchorOffset)
            advanceUntilIdle()
        } finally {
            Dispatchers.resetMain()
        }
    }
}

private class InlineFakeNoteDao(initial: NoteEntity) : NoteDao {
    private val store = MutableStateFlow(listOf(initial))

    override fun observeAllNotes(): Flow<List<NoteEntity>> = store
    override fun observeAllNotesIncludingTrash(): Flow<List<NoteEntity>> = store
    override suspend fun getAllNotesOnce(): List<NoteEntity> = store.value.filter { it.deletedAt == null }
    override suspend fun getAllNotesIncludingTrashOnce(): List<NoteEntity> = store.value
    override suspend fun getNoteById(id: String): NoteEntity? = store.value.firstOrNull { it.id == id && it.deletedAt == null }
    override fun observeNoteById(id: String): Flow<NoteEntity?> = MutableStateFlow(store.value.firstOrNull { it.id == id })
    override suspend fun getMinSortOrder(isPinned: Boolean): Int? = store.value.filter { it.isPinned == isPinned }.minOfOrNull { it.sortOrder }
    override suspend fun upsertNote(note: NoteEntity) {
        store.value = store.value.filterNot { it.id == note.id } + note
    }
    override suspend fun upsertNotes(notes: List<NoteEntity>) {
        val incomingIds = notes.map { it.id }.toSet()
        store.value = store.value.filterNot { it.id in incomingIds } + notes
    }
    override suspend fun updateNoteSortOrder(id: String, sortOrder: Int, syncUpdatedAt: Long) {}
    override suspend fun softDeleteByIds(ids: List<String>, deletedAt: Long, syncUpdatedAt: Long) {}
    override suspend fun deleteByIds(ids: List<String>) {
        store.value = store.value.filterNot { it.id in ids }
    }
    override suspend fun updatePinned(ids: List<String>, pinned: Boolean, syncUpdatedAt: Long) {}
}
