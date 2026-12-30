package com.example.zenonotes

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.example.zenonotes.data.local.NoteEntity
import com.example.zenonotes.ui.home.VisibleNoteSlot
import com.example.zenonotes.ui.home.buildLeadingEdgeProbes
import com.example.zenonotes.ui.home.clampDraggedCardTopLeft
import com.example.zenonotes.ui.home.computeDragAutoScrollPx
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

    @Test
    fun clampDraggedCardTopLeft_keepsCardBelowHeaderAndAboveNavBar() {
        val headerSafeBottom = 240f
        val navBottomSafe = 105f
        val containerHeight = 2400f
        val cardHeight = 400f
        val liftExtra = cardHeight * 0.02f // 8f

        // Dragging way up into status bar clamps cleanly below top header (+ lift expansion)
        val clampedTop = clampDraggedCardTopLeft(
            rawTopLeft = Offset(40f, -120f),
            cardHeightPx = cardHeight,
            containerHeightPx = containerHeight,
            headerSafeBottomPx = headerSafeBottom,
            navBottomSafePx = navBottomSafe,
        )
        assertEquals(40f, clampedTop.x, 0.01f)
        assertEquals(headerSafeBottom + liftExtra, clampedTop.y, 0.01f)

        // Dragging way down past nav bar clamps cleanly above system nav padding
        val clampedBottom = clampDraggedCardTopLeft(
            rawTopLeft = Offset(40f, 2200f),
            cardHeightPx = cardHeight,
            containerHeightPx = containerHeight,
            headerSafeBottomPx = headerSafeBottom,
            navBottomSafePx = navBottomSafe,
        )
        assertEquals(containerHeight - navBottomSafe - cardHeight - liftExtra, clampedBottom.y, 0.01f)

        // Mid-screen position passes through untouched
        val mid = clampDraggedCardTopLeft(
            rawTopLeft = Offset(40f, 900f),
            cardHeightPx = cardHeight,
            containerHeightPx = containerHeight,
            headerSafeBottomPx = headerSafeBottom,
            navBottomSafePx = navBottomSafe,
        )
        assertEquals(900f, mid.y, 0.01f)
    }

    @Test
    fun computeDragAutoScrollPx_triggersBelowHeaderAndAboveNavBarWithoutHorizontalFalsePositive() {
        val containerHeight = 2400f
        val headerSafeBottom = 240f
        val navBottomSafe = 105f
        val topBand = 240f
        val bottomBand = 250f

        // Card approaching just beneath header while dragging upward -> starts smooth upward scroll
        val scrollUp = computeDragAutoScrollPx(
            pointerY = 540f,
            unclampedCardTopY = 260f,
            unclampedCardBottomY = 660f,
            dragDeltaY = -120f,
            containerHeightPx = containerHeight,
            headerSafeBottomPx = headerSafeBottom,
            navBottomSafePx = navBottomSafe,
            topZoneBandPx = topBand,
            bottomZoneBandPx = bottomBand,
            dragIntentThresholdPx = 20f,
            maxSpeedPxPerSec = 2000f,
            deltaSec = 0.0083f,
        )
        assertTrue("Expected upward auto-scroll (< 0), got $scrollUp", scrollUp < 0f)

        // Horizontal drag on top row (no upward intent, finger below top zone) -> zero accidental scroll
        val horizontalOnly = computeDragAutoScrollPx(
            pointerY = 540f,
            unclampedCardTopY = 260f,
            unclampedCardBottomY = 660f,
            dragDeltaY = 4f,
            containerHeightPx = containerHeight,
            headerSafeBottomPx = headerSafeBottom,
            navBottomSafePx = navBottomSafe,
            topZoneBandPx = topBand,
            bottomZoneBandPx = bottomBand,
            dragIntentThresholdPx = 20f,
            maxSpeedPxPerSec = 2000f,
            deltaSec = 0.0083f,
        )
        assertEquals(0f, horizontalOnly, 0.001f)

        // Dragging down near bottom edge above nav bar -> smooth downward scroll
        val scrollDown = computeDragAutoScrollPx(
            pointerY = 2160f,
            unclampedCardTopY = 1900f,
            unclampedCardBottomY = 2300f,
            dragDeltaY = 180f,
            containerHeightPx = containerHeight,
            headerSafeBottomPx = headerSafeBottom,
            navBottomSafePx = navBottomSafe,
            topZoneBandPx = topBand,
            bottomZoneBandPx = bottomBand,
            dragIntentThresholdPx = 20f,
            maxSpeedPxPerSec = 2000f,
            deltaSec = 0.0083f,
        )
        assertTrue("Expected downward auto-scroll (> 0), got $scrollDown", scrollDown > 0f)
    }

    @Test
    fun listMode_leadingBottomEdgeSwapsBeforeFingerReachesNextCard() {
        // 1-column List mode: uniform 372px tall cards (124dp at 3x), 36px gap (12dp)
        val notes = listOf(note("a"), note("b"), note("c"))
        val slots = listOf(
            VisibleNoteSlot("a", Rect(0f, 0f, 1080f, 372f), lane = 0),
            VisibleNoteSlot("b", Rect(0f, 408f, 1080f, 780f), lane = 0),
            VisibleNoteSlot("c", Rect(0f, 816f, 1080f, 1188f), lane = 0),
        )
        // User grabbed near the top of card "a" and dragged down 90px:
        // pointer is still inside "a"'s original area (y = 180), well above "b",
        // while "a"'s bottom edge (462) has entered "b"'s 14dp (42px) hit margin (408 + 42 = 450).
        val draggedRect = Rect(0f, 90f, 1080f, 462f)
        val pointer = Offset(540f, 180f)
        val probes = buildLeadingEdgeProbes(draggedRect, moveDir = Offset(0f, 30f), dirThresholdPx = 4.5f)

        val target = findStaggeredSwapTargetIndex(
            draggedId = "a",
            fromIndex = 0,
            lockedTargetId = null,
            pointerPos = pointer,
            leadingProbes = probes,
            moveDir = Offset(0f, 30f),
            dirThresholdPx = 4.5f,
            sectionSlots = slots,
            sectionList = notes,
            fixedMarginPx = 42f,
            columns = 1,
        )

        assertNotNull(target)
        assertEquals("b", target!!.targetId)
        assertEquals(1, target.targetIndex)
    }

    @Test
    fun uniformGridMode_horizontalAndVerticalLeadingEdgesSwapImmediately() {
        // 2-column uniform Grid mode: 500x540px cards, 36px spacing
        val notes = listOf(note("n0"), note("n1"), note("n2"), note("n3"))
        val slots = listOf(
            VisibleNoteSlot("n0", Rect(0f, 0f, 500f, 540f), lane = 0),
            VisibleNoteSlot("n1", Rect(536f, 0f, 1036f, 540f), lane = 1),
            VisibleNoteSlot("n2", Rect(0f, 576f, 500f, 1116f), lane = 0),
            VisibleNoteSlot("n3", Rect(536f, 576f, 1036f, 1116f), lane = 1),
        )

        // Horizontal drag: "n0" moved right 90px -> right edge at 590 crosses n1's left+42 (578)
        // even while pointer is still inside column 0 (x = 220).
        val draggedRightRect = Rect(90f, 0f, 590f, 540f)
        val rightProbes = buildLeadingEdgeProbes(draggedRightRect, moveDir = Offset(30f, 0f), dirThresholdPx = 4.5f)
        val rightTarget = findStaggeredSwapTargetIndex(
            draggedId = "n0",
            fromIndex = 0,
            lockedTargetId = null,
            pointerPos = Offset(220f, 270f),
            leadingProbes = rightProbes,
            moveDir = Offset(30f, 0f),
            dirThresholdPx = 4.5f,
            sectionSlots = slots,
            sectionList = notes,
            fixedMarginPx = 42f,
            columns = 2,
        )
        assertNotNull(rightTarget)
        assertEquals("n1", rightTarget!!.targetId)
        assertEquals(1, rightTarget.targetIndex)

        // Vertical drag: "n0" moved down 90px -> bottom edge at 630 crosses n2's top+42 (618)
        // even while pointer is still inside row 0 (y = 260).
        val draggedDownRect = Rect(0f, 90f, 500f, 630f)
        val downProbes = buildLeadingEdgeProbes(draggedDownRect, moveDir = Offset(0f, 30f), dirThresholdPx = 4.5f)
        val downTarget = findStaggeredSwapTargetIndex(
            draggedId = "n0",
            fromIndex = 0,
            lockedTargetId = null,
            pointerPos = Offset(250f, 260f),
            leadingProbes = downProbes,
            moveDir = Offset(0f, 30f),
            dirThresholdPx = 4.5f,
            sectionSlots = slots,
            sectionList = notes,
            fixedMarginPx = 42f,
            columns = 2,
        )
        assertNotNull(downTarget)
        assertEquals("n2", downTarget!!.targetId)
        assertEquals(2, downTarget.targetIndex)
    }

    @Test
    fun clampAndAutoScroll_respectBottomDockBoundaryLikeTopHeader() {
        val containerHeight = 2400f
        val headerSafeBottom = 240f
        // Bottom dock top at 2153px + 37px (14dp) cushion => 284px clearance from bottom
        val bottomDockSafe = (containerHeight - 2153f) + 37f
        val cardHeight = 472f
        val liftExtra = cardHeight * 0.02f

        // Dragging down onto the bottom Search/Create dock stops strictly above bottomDockSafe
        val clamped = clampDraggedCardTopLeft(
            rawTopLeft = Offset(40f, 1950f),
            cardHeightPx = cardHeight,
            containerHeightPx = containerHeight,
            headerSafeBottomPx = headerSafeBottom,
            navBottomSafePx = bottomDockSafe,
        )
        val expectedMaxY = containerHeight - bottomDockSafe - cardHeight - liftExtra
        assertEquals(expectedMaxY, clamped.y, 0.01f)
        assertTrue(
            "Card bottom (${clamped.y + cardHeight + liftExtra}) must remain above bottom dock (2153)",
            clamped.y + cardHeight + liftExtra < 2153f,
        )

        // Downward auto-scroll begins smoothly right above the bottom dock without dragging onto it
        val scrollDown = computeDragAutoScrollPx(
            pointerY = 1980f,
            unclampedCardTopY = 1650f,
            unclampedCardBottomY = 2122f,
            dragDeltaY = 160f,
            containerHeightPx = containerHeight,
            headerSafeBottomPx = headerSafeBottom,
            navBottomSafePx = bottomDockSafe,
            topZoneBandPx = 240f,
            bottomZoneBandPx = 250f,
            dragIntentThresholdPx = 20f,
            maxSpeedPxPerSec = 2000f,
            deltaSec = 0.0083f,
        )
        assertTrue("Expected downward auto-scroll (> 0) above bottom dock, got $scrollDown", scrollDown > 0f)
    }
}
