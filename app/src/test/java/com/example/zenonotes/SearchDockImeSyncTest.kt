package com.example.zenonotes

import com.example.zenonotes.ui.home.computeImeDockLiftProgress
import com.example.zenonotes.ui.home.computeSearchDockFrameMetrics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchDockImeSyncTest {

    @Test
    fun imeLiftProgressMatchesExactDockVerticalTravelRange() {
        val navBottom = 64
        val targetIme = 784 // travelSpan = 720px

        assertEquals(0f, computeImeDockLiftProgress(0, navBottom, targetIme, false), 0.0001f)
        assertEquals(0f, computeImeDockLiftProgress(navBottom, navBottom, targetIme, false), 0.0001f)
        assertEquals(0.25f, computeImeDockLiftProgress(navBottom + 180, navBottom, targetIme, false), 0.0001f)
        assertEquals(0.50f, computeImeDockLiftProgress(navBottom + 360, navBottom, targetIme, false), 0.0001f)
        assertEquals(0.75f, computeImeDockLiftProgress(navBottom + 540, navBottom, targetIme, false), 0.0001f)
        assertEquals(1.00f, computeImeDockLiftProgress(targetIme, navBottom, targetIme, false), 0.0001f)
    }

    @Test
    fun imeLiftProgressStaysLockedAtFullDuringInPlaceKeyboardResize() {
        assertEquals(
            1f,
            computeImeDockLiftProgress(
                currentImeBottomPx = 780,
                navBottomPx = 64,
                targetImeBottomPx = 920,
                isImeResizingWhileOpen = true,
            ),
            0.0001f,
        )
    }

    @Test
    fun imeLiftProgressReversesSmoothlyMidFlightWithoutSnapping() {
        val navBottom = 64
        val fullTarget = 784
        val halfUp = computeImeDockLiftProgress(424, navBottom, fullTarget, false)
        val reversingDown = computeImeDockLiftProgress(388, navBottom, fullTarget, false)
        val nearBottom = computeImeDockLiftProgress(100, navBottom, fullTarget, false)

        assertEquals(0.5f, halfUp, 0.0001f)
        assertTrue(reversingDown in 0.4f..0.49f)
        assertTrue(nearBottom in 0.01f..0.1f)
        assertTrue(halfUp > reversingDown && reversingDown > nearBottom)
    }

    @Test
    fun imeLiftProgressHandlesMissingTargetOrZeroNavSafely() {
        assertEquals(1f, computeImeDockLiftProgress(700, 64, 0, false), 0.0001f)
        assertEquals(0.5f, computeImeDockLiftProgress(350, 0, 700, false), 0.0001f)
        assertEquals(0f, computeImeDockLiftProgress(0, 0, 0, false), 0.0001f)
    }

    @Test
    fun dockMetricsRestExpandAndPushNewNoteOffScreenWithoutOverlap() {
        val totalWidth = 1080
        val inset = 42
        val gap = 32
        val buttonSize = 136
        val clearance = 16

        val resting = computeSearchDockFrameMetrics(
            totalWidthPx = totalWidth,
            horizontalInsetPx = inset,
            gapPx = gap,
            buttonSizePx = buttonSize,
            offscreenClearancePx = clearance,
            expansionProgress = 0f,
        )
        assertEquals(inset, resting.searchStartX)
        assertEquals(totalWidth - inset * 2 - buttonSize - gap, resting.searchWidthPx)
        assertEquals(totalWidth - inset - buttonSize, resting.createButtonStartX)
        assertEquals(1f, resting.createButtonAlpha, 0.0001f)
        assertEquals(1f, resting.createButtonScale, 0.0001f)
        assertTrue(resting.placeCreateButton)

        // Monotonic expansion and push-out with tight non-overlapping gap at every intermediate frame
        var prevSearchWidth = resting.searchWidthPx
        var prevButtonX = resting.createButtonStartX
        for (step in 1..20) {
            val p = step / 20f
            val m = computeSearchDockFrameMetrics(
                totalWidthPx = totalWidth,
                horizontalInsetPx = inset,
                gapPx = gap,
                buttonSizePx = buttonSize,
                offscreenClearancePx = clearance,
                expansionProgress = p,
            )
            assertTrue("Search width must grow monotonically at p=$p", m.searchWidthPx >= prevSearchWidth)
            assertTrue("New Note button must slide rightward monotonically at p=$p", m.createButtonStartX >= prevButtonX)
            val searchRight = m.searchStartX + m.searchWidthPx
            val liveGap = m.createButtonStartX - searchRight
            assertTrue(
                "Search bar must push rather than overlap the New Note button at p=$p (gap=$liveGap)",
                liveGap >= gap - 1,
            )
            if (p <= 0.6f) {
                assertTrue(
                    "Push gap must stay tightly coupled while button is visibly exiting at p=$p (gap=$liveGap)",
                    liveGap <= gap + 18,
                )
            }
            prevSearchWidth = m.searchWidthPx
            prevButtonX = m.createButtonStartX
        }

        // Mid-flight (p = 0.5): button stays solid while visibly crossing past the screen edge
        val mid = computeSearchDockFrameMetrics(
            totalWidthPx = totalWidth,
            horizontalInsetPx = inset,
            gapPx = gap,
            buttonSizePx = buttonSize,
            offscreenClearancePx = clearance,
            expansionProgress = 0.5f,
        )
        assertEquals(1f, mid.createButtonAlpha, 0.0001f)
        assertTrue(mid.createButtonStartX + buttonSize > totalWidth)
        assertTrue(mid.placeCreateButton)

        // Fully expanded (p = 1.0): Search fills full dock width; button completely pushed past edge + clearance
        val expanded = computeSearchDockFrameMetrics(
            totalWidthPx = totalWidth,
            horizontalInsetPx = inset,
            gapPx = gap,
            buttonSizePx = buttonSize,
            offscreenClearancePx = clearance,
            expansionProgress = 1f,
        )
        assertEquals(totalWidth - inset * 2, expanded.searchWidthPx)
        assertTrue(expanded.createButtonStartX >= totalWidth + clearance - 1)
        assertEquals(0f, expanded.createButtonAlpha, 0.0001f)
        assertFalse(expanded.placeCreateButton)
    }

    @Test
    fun dockMetricsClampOutOfRangeProgressCleanly() {
        val below = computeSearchDockFrameMetrics(1080, 42, 32, 136, 64, -0.5f)
        val zero = computeSearchDockFrameMetrics(1080, 42, 32, 136, 64, 0f)
        val above = computeSearchDockFrameMetrics(1080, 42, 32, 136, 64, 1.8f)
        val one = computeSearchDockFrameMetrics(1080, 42, 32, 136, 64, 1f)

        assertEquals(zero, below)
        assertEquals(one, above)
    }
}
