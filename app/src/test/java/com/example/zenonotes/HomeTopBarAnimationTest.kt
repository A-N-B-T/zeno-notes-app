package com.example.zenonotes

import com.example.zenonotes.ui.home.HOME_TOP_BAR_HIDE_DURATION_MS
import com.example.zenonotes.ui.home.HOME_TOP_BAR_SHOW_DURATION_MS
import com.example.zenonotes.ui.home.computeHomeTopBarAnimationMetrics
import com.example.zenonotes.ui.home.resolveHomeTopBarHideProgress
import com.example.zenonotes.ui.home.resolveSearchFeedShiftProgress
import com.example.zenonotes.ui.home.shouldHideHomeTopBar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeTopBarAnimationTest {

    @Test
    fun durationsStayInFluidNotTooFastNotTooSlowRange() {
        assertTrue(HOME_TOP_BAR_HIDE_DURATION_MS in 300..380)
        assertTrue(HOME_TOP_BAR_SHOW_DURATION_MS in 340..420)
    }

    @Test
    fun topBarHidesForSearchModeAndReorderingButNeverSelectionMode() {
        // Resting Home
        assertFalse(
            shouldHideHomeTopBar(
                isSelectionMode = false,
                hasActiveSearchQuery = false,
                isSearchFocused = false,
                isImeOpen = false,
                isImeHiding = false,
                isDragActive = false,
                isSettlingDrop = false,
            ),
        )

        // Tap Search (empty query, keyboard rising/open) -> hides
        assertTrue(
            shouldHideHomeTopBar(
                isSelectionMode = false,
                hasActiveSearchQuery = false,
                isSearchFocused = true,
                isImeOpen = true,
                isImeHiding = false,
                isDragActive = false,
                isSettlingDrop = false,
            ),
        )

        // Dismiss keyboard with empty query -> begins returning immediately on frame 0 of hide
        assertFalse(
            shouldHideHomeTopBar(
                isSelectionMode = false,
                hasActiveSearchQuery = false,
                isSearchFocused = true,
                isImeOpen = true,
                isImeHiding = true,
                isDragActive = false,
                isSettlingDrop = false,
            ),
        )

        // Active search query stays hidden both while keyboard dismisses and after keyboard closes
        assertTrue(
            shouldHideHomeTopBar(
                isSelectionMode = false,
                hasActiveSearchQuery = true,
                isSearchFocused = true,
                isImeOpen = true,
                isImeHiding = true,
                isDragActive = false,
                isSettlingDrop = false,
            ),
        )
        assertTrue(
            shouldHideHomeTopBar(
                isSelectionMode = false,
                hasActiveSearchQuery = true,
                isSearchFocused = false,
                isImeOpen = false,
                isImeHiding = false,
                isDragActive = false,
                isSettlingDrop = false,
            ),
        )

        // Active note reordering hides top bar; drop settle begins smooth return
        assertTrue(
            shouldHideHomeTopBar(
                isSelectionMode = false,
                hasActiveSearchQuery = false,
                isSearchFocused = false,
                isImeOpen = false,
                isImeHiding = false,
                isDragActive = true,
                isSettlingDrop = false,
            ),
        )
        assertFalse(
            shouldHideHomeTopBar(
                isSelectionMode = false,
                hasActiveSearchQuery = false,
                isSearchFocused = false,
                isImeOpen = false,
                isImeHiding = false,
                isDragActive = true,
                isSettlingDrop = true,
            ),
        )

        // Selection Mode always keeps SelectionTopBar visible even if a search query is active
        assertFalse(
            shouldHideHomeTopBar(
                isSelectionMode = true,
                hasActiveSearchQuery = true,
                isSearchFocused = false,
                isImeOpen = false,
                isImeHiding = false,
                isDragActive = false,
                isSettlingDrop = false,
            ),
        )
    }

    @Test
    fun feedShiftFollowsSearchProgressOnlyAndIgnoresReorderProgress() {
        // Live IME rising drives both top bar and feed 1:1
        assertEquals(0.45f, resolveHomeTopBarHideProgress(0.45f, 0f, 0f), 0.0001f)
        assertEquals(0.45f, resolveSearchFeedShiftProgress(0.45f, 0f), 0.0001f)

        // Pinned search query holds both at 1.0f even after keyboard closes (liveIme = 0f)
        assertEquals(1f, resolveHomeTopBarHideProgress(0f, 1f, 0f), 0.0001f)
        assertEquals(1f, resolveSearchFeedShiftProgress(0f, 1f), 0.0001f)

        // Reordering hides top bar cleanly while feed shift remains 0f (cards never jump under finger)
        assertEquals(0.8f, resolveHomeTopBarHideProgress(0f, 0f, 0.8f), 0.0001f)
        assertEquals(0f, resolveSearchFeedShiftProgress(0f, 0f), 0.0001f)

        // Out-of-range inputs clamp safely
        assertEquals(0f, resolveHomeTopBarHideProgress(-0.2f, -0.1f, -0.3f), 0.0001f)
        assertEquals(1f, resolveHomeTopBarHideProgress(1.4f, 0f, 0f), 0.0001f)
    }

    @Test
    fun topBarAnimationMetricsProgressSmoothlyAndStaggerActionsAheadOfTitle() {
        val visible = computeHomeTopBarAnimationMetrics(0f)
        assertEquals(0f, visible.titleTranslationYFraction, 0.0001f)
        assertEquals(1f, visible.titleScale, 0.0001f)
        assertEquals(1f, visible.titleAlpha, 0.0001f)
        assertEquals(1f, visible.actionsAlpha, 0.0001f)
        assertEquals(1f, visible.fullScrimAlpha, 0.0001f)
        assertEquals(0f, visible.compactScrimAlpha, 0.0001f)

        var prevTitleAlpha = visible.titleAlpha
        var prevActionsAlpha = visible.actionsAlpha
        var prevTitleY = visible.titleTranslationYFraction
        for (step in 1..20) {
            val p = step / 20f
            val m = computeHomeTopBarAnimationMetrics(p)
            assertTrue("Title alpha must decrease monotonically at p=$p", m.titleAlpha <= prevTitleAlpha + 0.0001f)
            assertTrue("Actions alpha must decrease monotonically at p=$p", m.actionsAlpha <= prevActionsAlpha + 0.0001f)
            assertTrue("Title must glide upward monotonically at p=$p", m.titleTranslationYFraction <= prevTitleY + 0.0001f)
            assertTrue("Actions should lead fade slightly ahead of title at p=$p", m.actionsAlpha <= m.titleAlpha + 0.0001f)
            assertEquals(1f, m.fullScrimAlpha + m.compactScrimAlpha, 0.0001f)
            prevTitleAlpha = m.titleAlpha
            prevActionsAlpha = m.actionsAlpha
            prevTitleY = m.titleTranslationYFraction
        }

        val hidden = computeHomeTopBarAnimationMetrics(1f)
        assertEquals(-1f, hidden.titleTranslationYFraction, 0.0001f)
        assertEquals(0f, hidden.titleAlpha, 0.0001f)
        assertEquals(0f, hidden.actionsAlpha, 0.0001f)
        assertEquals(0f, hidden.fullScrimAlpha, 0.0001f)
        assertEquals(1f, hidden.compactScrimAlpha, 0.0001f)

        // Clamping guards
        assertEquals(visible, computeHomeTopBarAnimationMetrics(-0.4f))
        assertEquals(hidden, computeHomeTopBarAnimationMetrics(1.6f))
    }
}
