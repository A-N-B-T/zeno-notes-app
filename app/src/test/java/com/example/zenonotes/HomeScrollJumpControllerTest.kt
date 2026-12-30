package com.example.zenonotes

import com.example.zenonotes.ui.home.HomeScrollJumpController
import com.example.zenonotes.ui.home.SCROLL_JUMP_IDLE_HIDE_DELAY_MS
import com.example.zenonotes.ui.home.SCROLL_JUMP_POST_ACTION_HIDE_DELAY_MS
import com.example.zenonotes.ui.home.ScrollJumpDirection
import com.example.zenonotes.ui.home.scrollBottomStagingIndex
import com.example.zenonotes.ui.home.scrollTopStagingIndex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeScrollJumpControllerTest {

    @Test
    fun nonScrollableList_neverShowsButton() {
        val controller = HomeScrollJumpController(deadzonePx = 30f)
        controller.updateEnvironment(
            canScrollBackward = false,
            canScrollForward = false,
            isScrollInProgress = false,
            isSuppressed = false,
        )
        controller.onUserScrollDelta(consumedY = -80f, canScrollBackward = false, canScrollForward = false)
        assertFalse(controller.isVisible)

        controller.onUserScrollDelta(consumedY = 80f, canScrollBackward = false, canScrollForward = false)
        assertFalse(controller.isVisible)
    }

    @Test
    fun initialLaunchAtTop_staysHiddenUntilUserScrollsPastDeadzone() {
        val controller = HomeScrollJumpController(deadzonePx = 30f)
        controller.updateEnvironment(
            canScrollBackward = false,
            canScrollForward = true,
            isScrollInProgress = false,
            isSuppressed = false,
        )
        assertFalse(controller.isVisible)

        // Small accidental jitter (< 30px) must not show the button
        controller.onUserScrollDelta(consumedY = -12f, canScrollBackward = true, canScrollForward = true)
        controller.onUserScrollDelta(consumedY = -10f, canScrollBackward = true, canScrollForward = true)
        assertFalse(controller.isVisible)

        // Lifting finger resets tiny accumulator so separate tiny taps never sum up
        controller.updateEnvironment(
            canScrollBackward = true,
            canScrollForward = true,
            isScrollInProgress = false,
            isSuppressed = false,
        )
        controller.onUserScrollDelta(consumedY = -20f, canScrollBackward = true, canScrollForward = true)
        assertFalse(controller.isVisible)

        // Exceeding deadzone shows button pointing DOWN
        controller.onUserScrollDelta(consumedY = -15f, canScrollBackward = true, canScrollForward = true)
        assertTrue(controller.isVisible)
        assertEquals(ScrollJumpDirection.DOWN, controller.direction)
        assertEquals(SCROLL_JUMP_IDLE_HIDE_DELAY_MS, controller.hideDelayMs)
    }

    @Test
    fun scrollingUpAndReversingDirection_flipsWithoutFlickeringVisibility() {
        val controller = HomeScrollJumpController(deadzonePx = 30f)
        controller.updateEnvironment(
            canScrollBackward = true,
            canScrollForward = true,
            isScrollInProgress = true,
            isSuppressed = false,
        )

        // Scroll down toward bottom (consumedY < 0)
        controller.onUserScrollDelta(consumedY = -36f, canScrollBackward = true, canScrollForward = true)
        assertTrue(controller.isVisible)
        assertEquals(ScrollJumpDirection.DOWN, controller.direction)

        // Tiny opposite jitter (< 30px) does not flip direction prematurely
        controller.onUserScrollDelta(consumedY = 18f, canScrollBackward = true, canScrollForward = true)
        assertTrue(controller.isVisible)
        assertEquals(ScrollJumpDirection.DOWN, controller.direction)

        // Intentional reverse scroll up (>= 30px) flips direction smoothly while staying visible
        controller.onUserScrollDelta(consumedY = 16f, canScrollBackward = true, canScrollForward = true)
        assertTrue(controller.isVisible)
        assertEquals(ScrollJumpDirection.UP, controller.direction)
    }

    @Test
    fun reachingAbsoluteTopOrBottomEdge_flipsArrowAndResetsIdleTimer() {
        val controller = HomeScrollJumpController(deadzonePx = 30f)
        controller.updateEnvironment(
            canScrollBackward = true,
            canScrollForward = true,
            isScrollInProgress = true,
            isSuppressed = false,
        )

        // Scroll down -> DOWN
        controller.onUserScrollDelta(consumedY = -40f, canScrollBackward = true, canScrollForward = true)
        assertEquals(ScrollJumpDirection.DOWN, controller.direction)
        val nonceBeforeBottom = controller.activityNonce

        // Reach absolute bottom -> flips to UP and bumps inactivity nonce
        controller.updateEnvironment(
            canScrollBackward = true,
            canScrollForward = false,
            isScrollInProgress = false,
            isSuppressed = false,
        )
        assertTrue(controller.isVisible)
        assertEquals(ScrollJumpDirection.UP, controller.direction)
        assertEquals(SCROLL_JUMP_IDLE_HIDE_DELAY_MS, controller.hideDelayMs)
        assertTrue(controller.activityNonce > nonceBeforeBottom)

        // Scroll up from bottom -> stays UP
        controller.onUserScrollDelta(consumedY = 45f, canScrollBackward = true, canScrollForward = true)
        assertEquals(ScrollJumpDirection.UP, controller.direction)
        val nonceBeforeTop = controller.activityNonce

        // Reach absolute top -> flips to DOWN and bumps inactivity nonce
        controller.updateEnvironment(
            canScrollBackward = false,
            canScrollForward = true,
            isScrollInProgress = false,
            isSuppressed = false,
        )
        assertTrue(controller.isVisible)
        assertEquals(ScrollJumpDirection.DOWN, controller.direction)
        assertEquals(SCROLL_JUMP_IDLE_HIDE_DELAY_MS, controller.hideDelayMs)
        assertTrue(controller.activityNonce > nonceBeforeTop)
    }

    @Test
    fun programmaticJump_flipsAtDestinationAndUsesPostActionFadeDelay() {
        val controller = HomeScrollJumpController(deadzonePx = 30f)
        controller.updateEnvironment(
            canScrollBackward = true,
            canScrollForward = true,
            isScrollInProgress = true,
            isSuppressed = false,
        )
        controller.onUserScrollDelta(consumedY = -40f, canScrollBackward = true, canScrollForward = true)
        assertTrue(controller.isVisible)
        assertEquals(ScrollJumpDirection.DOWN, controller.direction)

        // User taps button to jump to bottom
        controller.onProgrammaticJumpStarted()
        assertTrue(controller.isProgrammaticScrolling)

        // Programmatic jump completes at absolute bottom
        controller.onProgrammaticJumpFinished(
            canScrollBackward = true,
            canScrollForward = false,
            wasInterrupted = false,
        )
        assertFalse(controller.isProgrammaticScrolling)
        assertTrue(controller.isVisible)
        assertEquals(ScrollJumpDirection.UP, controller.direction)
        assertEquals(SCROLL_JUMP_POST_ACTION_HIDE_DELAY_MS, controller.hideDelayMs)

        // Next frame's environment sync must NOT clobber the shorter post-jump fade delay
        controller.updateEnvironment(
            canScrollBackward = true,
            canScrollForward = false,
            isScrollInProgress = false,
            isSuppressed = false,
        )
        assertEquals(SCROLL_JUMP_POST_ACTION_HIDE_DELAY_MS, controller.hideDelayMs)

        // Timeout hides smoothly
        controller.onAutoHideTimeout()
        assertFalse(controller.isVisible)
    }

    @Test
    fun interferenceGuards_hideImmediatelyAndIgnoreScrollWhileSuppressed() {
        val controller = HomeScrollJumpController(deadzonePx = 30f)
        controller.updateEnvironment(
            canScrollBackward = true,
            canScrollForward = true,
            isScrollInProgress = true,
            isSuppressed = false,
        )
        controller.onUserScrollDelta(consumedY = -45f, canScrollBackward = true, canScrollForward = true)
        assertTrue(controller.isVisible)

        // Suppression guard activates (Selection Mode / drag-reorder / keyboard open / toast)
        controller.updateEnvironment(
            canScrollBackward = true,
            canScrollForward = true,
            isScrollInProgress = false,
            isSuppressed = true,
        )
        assertFalse(controller.isVisible)

        // Scroll deltas while suppressed are ignored
        controller.onUserScrollDelta(consumedY = -60f, canScrollBackward = true, canScrollForward = true)
        assertFalse(controller.isVisible)

        // When guard clears, button stays hidden until user actively scrolls again
        controller.updateEnvironment(
            canScrollBackward = true,
            canScrollForward = true,
            isScrollInProgress = false,
            isSuppressed = false,
        )
        assertFalse(controller.isVisible)
    }

    @Test
    fun scrollStagingIndices_onlyStageWhenFarFromDestination() {
        // Short lists never teleport
        assertNull(scrollTopStagingIndex(firstVisibleItemIndex = 5, columns = 2))
        assertNull(scrollTopStagingIndex(firstVisibleItemIndex = 4, columns = 1))
        assertNull(scrollBottomStagingIndex(lastVisibleItemIndex = 6, totalItemsCount = 10, columns = 2))
        assertNull(scrollBottomStagingIndex(lastVisibleItemIndex = 5, totalItemsCount = 9, columns = 1))

        // Long lists (108 notes) stage ~1 screen from top or bottom so glide stays fast & silky
        assertEquals(8, scrollTopStagingIndex(firstVisibleItemIndex = 100, columns = 2))
        assertEquals(6, scrollTopStagingIndex(firstVisibleItemIndex = 100, columns = 1))
        assertEquals(99, scrollBottomStagingIndex(lastVisibleItemIndex = 5, totalItemsCount = 108, columns = 2))
        assertEquals(101, scrollBottomStagingIndex(lastVisibleItemIndex = 4, totalItemsCount = 108, columns = 1))
    }
}
