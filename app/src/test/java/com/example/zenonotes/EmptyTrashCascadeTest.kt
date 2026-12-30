package com.example.zenonotes

import com.example.zenonotes.ui.components.EMPTY_TRASH_CARD_DURATION_MS
import com.example.zenonotes.ui.components.EMPTY_TRASH_MAX_TOTAL_DURATION_MS
import com.example.zenonotes.ui.components.EMPTY_TRASH_NOMINAL_STAGGER_MS
import com.example.zenonotes.ui.components.buildEmptyTrashCascadePlan
import com.example.zenonotes.ui.components.computeEmptyTrashCardProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EmptyTrashCascadeTest {

    @Test
    fun singleVisibleCard_startsImmediatelyAndFinishesInCardDuration() {
        val plan = buildEmptyTrashCascadePlan(listOf("n1"))
        assertEquals(0f, plan.cardDelaysMs.getValue("n1"), 0.001f)
        assertEquals(EMPTY_TRASH_CARD_DURATION_MS, plan.totalDurationMs)
        assertEquals(0f, computeEmptyTrashCardProgress(plan, "n1", elapsedMs = 0f), 0.001f)
        assertEquals(1f, computeEmptyTrashCardProgress(plan, "n1", elapsedMs = plan.totalDurationMs.toFloat()), 0.001f)
    }

    @Test
    fun fourVisibleCards_useNominalTopToBottomStaggerWithinTargetWindow() {
        val ids = listOf("n1", "n2", "n3", "n4")
        val plan = buildEmptyTrashCascadePlan(ids)

        assertEquals(0f, plan.cardDelaysMs.getValue("n1"), 0.001f)
        assertEquals(EMPTY_TRASH_NOMINAL_STAGGER_MS.toFloat(), plan.cardDelaysMs.getValue("n2"), 0.001f)
        assertEquals((EMPTY_TRASH_NOMINAL_STAGGER_MS * 2).toFloat(), plan.cardDelaysMs.getValue("n3"), 0.001f)
        assertEquals((EMPTY_TRASH_NOMINAL_STAGGER_MS * 3).toFloat(), plan.cardDelaysMs.getValue("n4"), 0.001f)
        assertTrue(plan.totalDurationMs in 260..320)

        // Mid-wave progress decreases monotonically from top to bottom
        val midElapsed = 100f
        val p1 = computeEmptyTrashCardProgress(plan, "n1", midElapsed)
        val p2 = computeEmptyTrashCardProgress(plan, "n2", midElapsed)
        val p3 = computeEmptyTrashCardProgress(plan, "n3", midElapsed)
        val p4 = computeEmptyTrashCardProgress(plan, "n4", midElapsed)
        assertTrue(p1 > p2)
        assertTrue(p2 > p3)
        assertTrue(p3 > p4)
        assertEquals(0f, p4, 0.001f)

        // At totalDurationMs every visible card has completed its exit
        ids.forEach { id ->
            assertEquals(
                1f,
                computeEmptyTrashCardProgress(plan, id, plan.totalDurationMs.toFloat()),
                0.001f,
            )
        }
    }

    @Test
    fun fiveVisibleCards_stayInStaggerAndTotalDurationCaps() {
        val ids = (1..5).map { "note_$it" }
        val plan = buildEmptyTrashCascadePlan(ids)
        val step = plan.cardDelaysMs.getValue("note_2") - plan.cardDelaysMs.getValue("note_1")

        assertTrue(step in 35f..45f)
        assertTrue(plan.totalDurationMs in 260..320)
        assertEquals(EMPTY_TRASH_MAX_TOTAL_DURATION_MS, plan.totalDurationMs)
    }

    @Test
    fun manyVisibleCards_capTotalDurationAndPreserveStrictOrder() {
        val ids = (1..25).map { "note_$it" }
        val plan = buildEmptyTrashCascadePlan(ids)

        assertTrue(plan.totalDurationMs <= EMPTY_TRASH_MAX_TOTAL_DURATION_MS)
        assertTrue(plan.totalDurationMs in 260..320)

        var previousDelay = -1f
        ids.forEach { id ->
            val delay = plan.cardDelaysMs.getValue(id)
            assertTrue(delay > previousDelay)
            previousDelay = delay
            assertEquals(
                1f,
                computeEmptyTrashCardProgress(plan, id, plan.totalDurationMs.toFloat()),
                0.001f,
            )
        }
    }

    @Test
    fun offscreenCardNotInVisiblePlan_isImmediatelyHidden() {
        val plan = buildEmptyTrashCascadePlan(listOf("visible_1", "visible_2"))
        assertEquals(0f, computeEmptyTrashCardProgress(plan, "visible_1", elapsedMs = 0f), 0.001f)
        assertEquals(1f, computeEmptyTrashCardProgress(plan, "offscreen_99", elapsedMs = 0f), 0.001f)
    }
}
