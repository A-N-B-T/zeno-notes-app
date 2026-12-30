package com.example.zenonotes

import com.example.zenonotes.ui.home.BottomScrollMetrics
import com.example.zenonotes.ui.home.HomeScrollJumpController
import com.example.zenonotes.ui.home.SCROLL_JUMP_BOTTOM_BASE_STIFFNESS
import com.example.zenonotes.ui.home.SCROLL_JUMP_BOTTOM_MAX_STIFFNESS
import com.example.zenonotes.ui.home.SCROLL_JUMP_IDLE_HIDE_DELAY_MS
import com.example.zenonotes.ui.home.SCROLL_JUMP_POST_ACTION_HIDE_DELAY_MS
import com.example.zenonotes.ui.home.ScrollJumpDirection
import com.example.zenonotes.ui.home.computeBottomApproachStiffness
import com.example.zenonotes.ui.home.estimateRemainingBottomScrollPx
import com.example.zenonotes.ui.home.scrollBottomStagingIndex
import com.example.zenonotes.ui.home.scrollTopStagingIndex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sqrt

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
        // Short and medium lists (including 18-note libraries) never teleport
        assertNull(scrollTopStagingIndex(firstVisibleItemIndex = 5, columns = 2))
        assertNull(scrollTopStagingIndex(firstVisibleItemIndex = 13, columns = 2))
        assertNull(scrollTopStagingIndex(firstVisibleItemIndex = 4, columns = 1))
        assertNull(scrollTopStagingIndex(firstVisibleItemIndex = 13, columns = 1))
        assertNull(scrollBottomStagingIndex(lastVisibleItemIndex = 6, totalItemsCount = 10, columns = 2))
        assertNull(scrollBottomStagingIndex(lastVisibleItemIndex = 7, totalItemsCount = 20, columns = 2))
        assertNull(scrollBottomStagingIndex(lastVisibleItemIndex = 5, totalItemsCount = 9, columns = 1))
        assertNull(scrollBottomStagingIndex(lastVisibleItemIndex = 6, totalItemsCount = 20, columns = 1))

        // Long lists (108 notes) stage ~1 screen from top or bottom so glide stays fast & silky
        assertEquals(8, scrollTopStagingIndex(firstVisibleItemIndex = 100, columns = 2))
        assertEquals(6, scrollTopStagingIndex(firstVisibleItemIndex = 100, columns = 1))
        assertEquals(99, scrollBottomStagingIndex(lastVisibleItemIndex = 5, totalItemsCount = 108, columns = 2))
        assertEquals(101, scrollBottomStagingIndex(lastVisibleItemIndex = 4, totalItemsCount = 108, columns = 1))
    }

    @Test
    fun estimateRemainingBottomScrollPx_returnsExactOverflowOnceLastItemVisible() {
        val lastVisibleMetrics = BottomScrollMetrics(
            totalItemsCount = 20,
            maxVisibleIndex = 19,
            exactVisibleOverflowPx = 412.5f,
            averageRowPitchPx = 560f,
            viewportHeightPx = 2400f,
            canScrollForward = true,
        )
        assertTrue(lastVisibleMetrics.isLastItemVisible)
        assertEquals(0, lastVisibleMetrics.remainingItems)
        assertEquals(412.5f, estimateRemainingBottomScrollPx(lastVisibleMetrics, columns = 2), 0.01f)

        val midListMetrics = BottomScrollMetrics(
            totalItemsCount = 20,
            maxVisibleIndex = 7,
            exactVisibleOverflowPx = 180f,
            averageRowPitchPx = 500f,
            viewportHeightPx = 2400f,
            canScrollForward = true,
        )
        assertFalse(midListMetrics.isLastItemVisible)
        assertEquals(12, midListMetrics.remainingItems)
        // 180 + (12 / 2) * 500 = 3180
        assertEquals(3180f, estimateRemainingBottomScrollPx(midListMetrics, columns = 2), 0.01f)

        val alreadyAtBottom = lastVisibleMetrics.copy(exactVisibleOverflowPx = 0f, canScrollForward = false)
        assertEquals(0f, estimateRemainingBottomScrollPx(alreadyAtBottom, columns = 2), 0.01f)
    }

    @Test
    fun computeBottomApproachStiffness_preventsOvershootAndRespectsBounds() {
        // Starting from rest uses base stiffness for a calm glide
        assertEquals(
            SCROLL_JUMP_BOTTOM_BASE_STIFFNESS,
            computeBottomApproachStiffness(initialVelocityPxPerSec = 0f, remainingDistancePx = 500f),
            0.01f,
        )

        // Moderate approach velocity where base stiffness already satisfies omega >= v / D
        assertEquals(
            SCROLL_JUMP_BOTTOM_BASE_STIFFNESS,
            computeBottomApproachStiffness(initialVelocityPxPerSec = 5_000f, remainingDistancePx = 800f),
            0.01f,
        )

        // High approach velocity into a medium runway scales stiffness so omega = sqrt(k) > v / D
        val highSpeedStiffness = computeBottomApproachStiffness(
            initialVelocityPxPerSec = 22_000f,
            remainingDistancePx = 700f,
        )
        assertTrue(highSpeedStiffness > SCROLL_JUMP_BOTTOM_BASE_STIFFNESS)
        assertTrue(sqrt(highSpeedStiffness) > 22_000f / 700f)

        // Tiny remaining distance clamps cleanly at max stiffness
        assertEquals(
            SCROLL_JUMP_BOTTOM_MAX_STIFFNESS,
            computeBottomApproachStiffness(initialVelocityPxPerSec = 25_000f, remainingDistancePx = 100f),
            0.01f,
        )
        assertEquals(
            SCROLL_JUMP_BOTTOM_MAX_STIFFNESS,
            computeBottomApproachStiffness(initialVelocityPxPerSec = 1_000f, remainingDistancePx = 0.5f),
            0.01f,
        )
    }
}
