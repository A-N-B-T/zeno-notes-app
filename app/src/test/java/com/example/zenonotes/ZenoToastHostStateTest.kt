package com.example.zenonotes

import com.example.zenonotes.ui.components.ZenoToastData
import com.example.zenonotes.ui.components.ZenoToastHostState
import com.example.zenonotes.ui.viewmodel.PendingUndoDeletion
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ZenoToastHostStateTest {

    @Test
    fun showingConsecutiveIdenticalMessagesReplacesActiveToastWithFreshMonotonicId() = runTest {
        val state = ZenoToastHostState()

        val firstId = state.show(this, message = "Moved to Trash", actionLabel = "Undo", autoDismiss = false)
        assertTrue(state.isVisible)
        assertEquals(firstId, state.currentToast?.id)
        assertEquals("Moved to Trash", state.currentToast?.message)
        assertEquals("Undo", state.currentToast?.actionLabel)

        // Swiping another note assigns a new monotonic id even though the message text is identical
        val secondId = state.show(this, message = "Moved to Trash", actionLabel = "Undo", autoDismiss = false)
        assertNotEquals(firstId, secondId)
        assertTrue(secondId > firstId)
        assertEquals(secondId, state.currentToast?.id)

        // A stale dismiss for firstId must NOT dismiss secondId
        state.dismiss(expectedId = firstId)
        assertEquals(secondId, state.currentToast?.id)

        // Dismissing the active id clears the host cleanly
        state.dismiss(expectedId = secondId)
        assertFalse(state.isVisible)
        assertNull(state.currentToast)
    }

    @Test
    fun replacingAutoDismissToastCancelsPreviousTimerAndPreventsPrematureDismiss() = runTest {
        val state = ZenoToastHostState()

        val id1 = state.show(this, message = "Note restored", durationMillis = 2_800L)
        advanceTimeBy(2_000L)
        runCurrent()
        assertEquals(id1, state.currentToast?.id)

        // Replace with a second toast before id1's timer expires (e.g., swipe delete right after restore)
        val id2 = state.show(this, message = "Moved to Trash", actionLabel = "Undo", autoDismiss = false)
        assertEquals(id2, state.currentToast?.id)

        // Advance well past id1's original 2.8s deadline — id2 must stay visible
        advanceTimeBy(2_000L)
        runCurrent()
        assertEquals(id2, state.currentToast?.id)
        assertEquals("Moved to Trash", state.currentToast?.message)
    }

    @Test
    fun autoDismissToastClearsAfterItsDurationAndConsecutivePermanentDeletesResetTimer() = runTest {
        val state = ZenoToastHostState()

        val id1 = state.show(this, message = "Deleted permanently", durationMillis = ZenoToastData.DEFAULT_DURATION_MS)
        advanceTimeBy(1_500L)
        runCurrent()
        assertEquals(id1, state.currentToast?.id)

        val id2 = state.show(this, message = "Deleted permanently", durationMillis = ZenoToastData.DEFAULT_DURATION_MS)
        assertNotEquals(id1, id2)

        // 1.5s after id2 (3.0s after id1): id2 must still be visible
        advanceTimeBy(1_500L)
        runCurrent()
        assertEquals(id2, state.currentToast?.id)

        // Remaining 1.3s + 1ms elapses: id2 auto-dismisses cleanly
        advanceTimeBy(1_301L)
        runCurrent()
        assertNull(state.currentToast)
        assertFalse(state.isVisible)
    }

    @Test
    fun pendingUndoDeletionAlwaysGeneratesStrictlyIncreasingUniqueTokens() {
        val first = PendingUndoDeletion(notes = emptyList())
        val second = PendingUndoDeletion(notes = emptyList())
        val third = PendingUndoDeletion(notes = emptyList())

        assertTrue(second.token > first.token)
        assertTrue(third.token > second.token)
    }
}
