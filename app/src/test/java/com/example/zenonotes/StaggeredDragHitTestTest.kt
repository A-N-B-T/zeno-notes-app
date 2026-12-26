package com.example.zenonotes

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.example.zenonotes.data.local.NoteEntity
import com.example.zenonotes.ui.home.VisibleNoteSlot
import com.example.zenonotes.ui.home.buildLeadingEdgeProbes
import com.example.zenonotes.ui.home.findStaggeredSwapTargetIndex
import com.example.zenonotes.ui.home.staggeredTargetHitRect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StaggeredDragHitTestTest {

    private fun note(id: String) = NoteEntity(
        id = id,
        title = id,
        content = "",
    )

    @Test
    fun fixedMarginHitRect_preservesTopAndBottomThirdsOfTallCard() {
        val tallRect = Rect(left = 0f, top = 0f, right = 500f, bottom = 900f)
        val margin = 42f // 14dp at 3x density
        val hit = staggeredTargetHitRect(tallRect, margin)

        assertEquals(42f, hit.left, 0.01f)
        assertEquals(42f, hit.top, 0.01f)
        assertEquals(458f, hit.right, 0.01f)
        assertEquals(858f, hit.bottom, 0.01f)
        // Top third (y = 100) and bottom third (y = 800) are both inside hit box
        assertTrue(hit.contains(Offset(250f, 100f)))
        assertTrue(hit.contains(Offset(250f, 800f)))
    }

    @Test
    fun fixedMarginHitRect_clampsOnVeryShortCard() {
        val shortRect = Rect(left = 0f, top = 0f, right = 120f, bottom = 100f)
        val hit = staggeredTargetHitRect(shortRect, fixedMarginPx = 42f)

        // Clamped to 22% of width/height so short cards remain easy to hit
        assertEquals(26.4f, hit.left, 0.01f)
        assertEquals(22f, hit.top, 0.01f)
        assertEquals(93.6f, hit.right, 0.01f)
        assertEquals(78f, hit.bottom, 0.01f)
        assertTrue(hit.contains(shortRect.center))
    }

    @Test
    fun movingDown_leadingBottomEdgeTriggersTopThirdOfTallCardBeforeFingerArrives() {
        val notes = listOf(note("short"), note("tall"))
        val slots = listOf(
            VisibleNoteSlot("short", Rect(0f, 0f, 500f, 260f), lane = 0),
            VisibleNoteSlot("tall", Rect(0f, 296f, 500f, 1100f), lane = 0),
        )
        // Dragged short card moved down by 90px: pointer is still above tall card (y=220),
        // but dragged bottom edge (y=350) clearly entered tall card's top third (top+42 = 338).
        val draggedRect = Rect(0f, 90f, 500f, 350f)
        val pointer = Offset(250f, 220f)
        val probes = buildLeadingEdgeProbes(draggedRect, moveDir = Offset(0f, 40f), dirThresholdPx = 4.5f)

        val target = findStaggeredSwapTargetIndex(
            draggedId = "short",
            fromIndex = 0,
            lockedTargetId = null,
            pointerPos = pointer,
            leadingProbes = probes,
            moveDir = Offset(0f, 40f),
            dirThresholdPx = 4.5f,
            sectionSlots = slots,
            sectionList = notes,
            fixedMarginPx = 42f,
            columns = 2,
        )

        assertNotNull(target)
        assertEquals("tall", target!!.targetId)
        assertEquals(1, target.targetIndex)
    }

    @Test
    fun movingUp_leadingTopEdgeTriggersBottomThirdOfTallCard() {
        val notes = listOf(note("tall"), note("short"))
        val slots = listOf(
            VisibleNoteSlot("tall", Rect(0f, 0f, 500f, 800f), lane = 0),
            VisibleNoteSlot("short", Rect(0f, 836f, 500f, 1096f), lane = 0),
        )
        // Dragged short card moved up: top edge at y=740 enters tall card's bottom third (bottom-42 = 758)
        val draggedRect = Rect(0f, 740f, 500f, 1000f)
        val pointer = Offset(250f, 870f)
        val probes = buildLeadingEdgeProbes(draggedRect, moveDir = Offset(0f, -40f), dirThresholdPx = 4.5f)

        val target = findStaggeredSwapTargetIndex(
            draggedId = "short",
            fromIndex = 1,
            lockedTargetId = null,
            pointerPos = pointer,
            leadingProbes = probes,
            moveDir = Offset(0f, -40f),
            dirThresholdPx = 4.5f,
            sectionSlots = slots,
            sectionList = notes,
            fixedMarginPx = 42f,
            columns = 2,
        )

        assertNotNull(target)
        assertEquals("tall", target!!.targetId)
        assertEquals(0, target.targetIndex)
    }

    @Test
    fun lockedTargetIsSkippedWhileThirdCardStillTriggersImmediately() {
        val notes = listOf(note("a"), note("b"), note("c"))
        val slots = listOf(
            VisibleNoteSlot("a", Rect(0f, 0f, 500f, 260f), lane = 0),
            VisibleNoteSlot("b", Rect(0f, 296f, 500f, 900f), lane = 0),
            VisibleNoteSlot("c", Rect(536f, 0f, 1036f, 400f), lane = 1),
        )

        // Hovering over locked card "b" returns null (no ping-pong)
        val blocked = findStaggeredSwapTargetIndex(
            draggedId = "a",
            fromIndex = 0,
            lockedTargetId = "b",
            pointerPos = Offset(250f, 500f),
            leadingProbes = listOf(Offset(250f, 600f)),
            moveDir = Offset(0f, 30f),
            dirThresholdPx = 4.5f,
            sectionSlots = slots,
            sectionList = notes,
            fixedMarginPx = 42f,
            columns = 2,
        )
        assertNull(blocked)

        // Hovering onto different card "c" triggers immediately
        val immediate = findStaggeredSwapTargetIndex(
            draggedId = "a",
            fromIndex = 0,
            lockedTargetId = "b",
            pointerPos = Offset(750f, 200f),
            leadingProbes = listOf(Offset(750f, 200f)),
            moveDir = Offset(30f, 0f),
            dirThresholdPx = 4.5f,
            sectionSlots = slots,
            sectionList = notes,
            fixedMarginPx = 42f,
            columns = 2,
        )
        assertNotNull(immediate)
        assertEquals("c", immediate!!.targetId)
        assertEquals(2, immediate.targetIndex)
    }

    @Test
    fun pointerInEmptyGapAtBottomOfShorterColumnMovesToEndOfSection() {
        val notes = listOf(note("n0"), note("n1"), note("n2"), note("n3"))
        val slots = listOf(
            VisibleNoteSlot("n0", Rect(0f, 0f, 500f, 260f), lane = 0),
            VisibleNoteSlot("n1", Rect(536f, 0f, 1036f, 700f), lane = 1),
            VisibleNoteSlot("n2", Rect(0f, 296f, 500f, 550f), lane = 0),
            VisibleNoteSlot("n3", Rect(536f, 736f, 1036f, 1100f), lane = 1),
        )

        // Pointer is in Column 0 empty gap below n2 (y=750, while Column 1 extends to 1100)
        val target = findStaggeredSwapTargetIndex(
            draggedId = "n0",
            fromIndex = 0,
            lockedTargetId = null,
            pointerPos = Offset(250f, 750f),
            leadingProbes = emptyList(),
            moveDir = Offset(0f, 30f),
            dirThresholdPx = 4.5f,
            sectionSlots = slots,
            sectionList = notes,
            fixedMarginPx = 42f,
            columns = 2,
        )

        assertNotNull(target)
        assertEquals(3, target!!.targetIndex)
    }

    @Test
    fun continuingDownAfterSwapDoesNotPingPongIntoReflowedCardAbove() {
        // After short card swapped down to index 2, tallBeta shifted into Column 0 above it
        val notes = listOf(note("tallBeta"), note("tallAlpha"), note("short"))
        val slots = listOf(
            VisibleNoteSlot("tallBeta", Rect(0f, 0f, 500f, 635f), lane = 0),
            VisibleNoteSlot("tallAlpha", Rect(536f, 0f, 1036f, 635f), lane = 1),
            VisibleNoteSlot("short", Rect(0f, 671f, 500f, 935f), lane = 0),
        )

        // Still moving DOWN over tallBeta (which is above short's slot in the same column) -> must NOT bounce back up
        val blockedDown = findStaggeredSwapTargetIndex(
            draggedId = "short",
            fromIndex = 2,
            lockedTargetId = "tallAlpha",
            pointerPos = Offset(250f, 420f),
            leadingProbes = listOf(Offset(250f, 540f)),
            moveDir = Offset(0f, 35f),
            dirThresholdPx = 4.5f,
            sectionSlots = slots,
            sectionList = notes,
            fixedMarginPx = 42f,
            columns = 2,
        )
        assertNull(blockedDown)

        // Reversing UP over tallBeta -> immediately allowed
        val reversedUp = findStaggeredSwapTargetIndex(
            draggedId = "short",
            fromIndex = 2,
            lockedTargetId = "tallAlpha",
            pointerPos = Offset(250f, 420f),
            leadingProbes = listOf(Offset(250f, 300f)),
            moveDir = Offset(0f, -35f),
            dirThresholdPx = 4.5f,
            sectionSlots = slots,
            sectionList = notes,
            fixedMarginPx = 42f,
            columns = 2,
        )
        assertNotNull(reversedUp)
        assertEquals("tallBeta", reversedUp!!.targetId)
        assertEquals(0, reversedUp.targetIndex)
    }

    @Test
    fun diagonalUpRightDragDoesNotPingPongDownIntoReflowedSameColumnCard() {
        // After dragging diagonally up-right into right column, short is at index 1 (Col 1 top)
        // and tallAlpha reflowed right underneath it in Col 1.
        val notes = listOf(note("tallBeta"), note("short"), note("tallAlpha"))
        val slots = listOf(
            VisibleNoteSlot("tallBeta", Rect(0f, 0f, 500f, 635f), lane = 0),
            VisibleNoteSlot("short", Rect(536f, 0f, 1036f, 264f), lane = 1),
            VisibleNoteSlot("tallAlpha", Rect(536f, 300f, 1036f, 935f), lane = 1),
        )

        // Still moving diagonally UP-RIGHT (+91, -39) over tallAlpha (which is below short in Col 1)
        val blocked = findStaggeredSwapTargetIndex(
            draggedId = "short",
            fromIndex = 1,
            lockedTargetId = "tallBeta",
            pointerPos = Offset(800f, 520f),
            leadingProbes = listOf(Offset(800f, 400f)),
            moveDir = Offset(91f, -39f),
            dirThresholdPx = 4.5f,
            sectionSlots = slots,
            sectionList = notes,
            fixedMarginPx = 42f,
            columns = 2,
        )
        assertNull(blocked)
    }
}
