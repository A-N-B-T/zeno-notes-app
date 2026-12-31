package com.example.zenonotes

import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.zenonotes.ui.home.smoothScrollToVeryBottom
import com.example.zenonotes.ui.home.smoothScrollToVeryTop
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

/**
 * Real on-device Compose LazyGrid & LazyStaggeredGrid verification for smoothScrollToVeryBottom.
 * Uses ActivityScenario directly (without Espresso's InputManager reflection) so it runs cleanly
 * on Android 17 (API 37) emulators as well as older API levels.
 */
@RunWith(AndroidJUnit4::class)
class HomeScrollToBottomInstrumentedTest {

    private fun awaitCondition(timeoutMs: Long = 5_000L, predicate: () -> Boolean) {
        val deadline = SystemClock.uptimeMillis() + timeoutMs
        while (SystemClock.uptimeMillis() < deadline) {
            if (predicate()) return
            SystemClock.sleep(16L)
        }
        assertTrue("Condition timed out after ${timeoutMs}ms", predicate())
    }

    @Test
    fun staggeredGrid20Items_scrollsToExactBottomInSingleContinuousSession() {
        val gridStateRef = AtomicReference<LazyStaggeredGridState?>(null)
        val scopeRef = AtomicReference<CoroutineScope?>(null)
        val scrollSessionStarts = AtomicInteger(0)
        val maxFrameJumpItems = AtomicInteger(0)

        ActivityScenario.launch(ComponentActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.setContent {
                    val gridState = rememberLazyStaggeredGridState()
                    val scope = rememberCoroutineScope()
                    gridStateRef.set(gridState)
                    scopeRef.set(scope)

                    LaunchedEffect(gridState) {
                        var wasScrolling = false
                        var prevFirstIdx = 0
                        snapshotFlow {
                            gridState.isScrollInProgress to gridState.firstVisibleItemIndex
                        }.collect { (scrolling, firstIdx) ->
                            if (scrolling && !wasScrolling) {
                                scrollSessionStarts.incrementAndGet()
                                prevFirstIdx = firstIdx
                            }
                            if (scrolling) {
                                val jump = kotlin.math.abs(firstIdx - prevFirstIdx)
                                if (jump > maxFrameJumpItems.get()) {
                                    maxFrameJumpItems.set(jump)
                                }
                                prevFirstIdx = firstIdx
                            }
                            wasScrolling = scrolling
                        }
                    }

                    // Mirrors the 18-note + 2-header Adaptive Home screen including a tall
                    // second-to-last card paired with a short last card.
                    LazyVerticalStaggeredGrid(
                        columns = StaggeredGridCells.Fixed(2),
                        state = gridState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 112.dp, bottom = 140.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalItemSpacing = 12.dp,
                    ) {
                        item(key = "header_pinned", span = StaggeredGridItemSpan.FullLine, contentType = "section_header") {
                            Box(modifier = Modifier.fillMaxWidth().height(26.dp))
                        }
                        items(count = 4, key = { "pinned_$it" }, contentType = { "note_card" }) { idx ->
                            val h = if (idx % 2 == 0) 240.dp else 190.dp
                            Box(modifier = Modifier.fillMaxWidth().height(h))
                        }
                        item(key = "header_notes", span = StaggeredGridItemSpan.FullLine, contentType = "section_header") {
                            Box(modifier = Modifier.fillMaxWidth().height(28.dp))
                        }
                        items(count = 14, key = { "note_$it" }, contentType = { "note_card" }) { idx ->
                            val h = when (idx) {
                                12 -> 340.dp // Very tall second-to-last card
                                13 -> 150.dp // Short last card
                                else -> (160 + (idx % 4) * 45).dp
                            }
                            Box(modifier = Modifier.fillMaxWidth().height(h))
                        }
                    }
                }
            }

            awaitCondition {
                val st = gridStateRef.get()
                st != null && st.layoutInfo.visibleItemsInfo.isNotEmpty() && st.canScrollForward
            }

            val done = AtomicBoolean(false)
            val elapsedMs = AtomicReference<Long>(0L)
            scenario.onActivity {
                val start = SystemClock.uptimeMillis()
                scopeRef.get()!!.launch {
                    gridStateRef.get()!!.smoothScrollToVeryBottom(columns = 2)
                    elapsedMs.set(SystemClock.uptimeMillis() - start)
                    done.set(true)
                }
            }

            awaitCondition(timeoutMs = 5_000L) { done.get() }
            SystemClock.sleep(50L)

            val state = gridStateRef.get()!!
            assertFalse("Expected exact bottom arrival (canScrollForward == false)", state.canScrollForward)
            assertTrue("Expected canScrollBackward == true at bottom", state.canScrollBackward)
            assertEquals(
                "Expected a single continuous scroll session without stop/restart pauses",
                1,
                scrollSessionStarts.get(),
            )
            assertTrue(
                "Expected smooth bottom glide under 1200ms, took ${elapsedMs.get()}ms",
                elapsedMs.get() in 100L..1200L,
            )

            // Verify scrolling back to top also lands cleanly at (0, 0) in a single continuous session
            scrollSessionStarts.set(0)
            val topDone = AtomicBoolean(false)
            val topElapsedMs = AtomicReference<Long>(0L)
            scenario.onActivity {
                val start = SystemClock.uptimeMillis()
                scopeRef.get()!!.launch {
                    gridStateRef.get()!!.smoothScrollToVeryTop(columns = 2)
                    topElapsedMs.set(SystemClock.uptimeMillis() - start)
                    topDone.set(true)
                }
            }
            awaitCondition(timeoutMs = 5_000L) { topDone.get() }
            SystemClock.sleep(50L)

            assertFalse("Expected exact top arrival", state.canScrollBackward)
            assertEquals(0, state.firstVisibleItemIndex)
            assertEquals(0, state.firstVisibleItemScrollOffset)
            assertEquals(
                "Expected a single continuous scroll-to-top session without stop/restart pauses",
                1,
                scrollSessionStarts.get(),
            )
            assertTrue(
                "Expected smooth 20-item top glide between 150ms and 1300ms, took ${topElapsedMs.get()}ms",
                topElapsedMs.get() in 150L..1300L,
            )
        }
    }

    @Test
    fun staggeredGrid110Items_stagesMidFlightAndReachesExactBottomAndTopInSingleSessions() {
        val gridStateRef = AtomicReference<LazyStaggeredGridState?>(null)
        val scopeRef = AtomicReference<CoroutineScope?>(null)
        val scrollSessionStarts = AtomicInteger(0)

        ActivityScenario.launch(ComponentActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.setContent {
                    val gridState = rememberLazyStaggeredGridState()
                    val scope = rememberCoroutineScope()
                    gridStateRef.set(gridState)
                    scopeRef.set(scope)

                    LaunchedEffect(gridState) {
                        var wasScrolling = false
                        snapshotFlow { gridState.isScrollInProgress }.collect { scrolling ->
                            if (scrolling && !wasScrolling) scrollSessionStarts.incrementAndGet()
                            wasScrolling = scrolling
                        }
                    }

                    LazyVerticalStaggeredGrid(
                        columns = StaggeredGridCells.Fixed(2),
                        state = gridState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 135.dp, bottom = 140.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalItemSpacing = 12.dp,
                    ) {
                        item(key = "header_pinned", span = StaggeredGridItemSpan.FullLine, contentType = "section_header") {
                            Box(modifier = Modifier.fillMaxWidth().height(26.dp))
                        }
                        items(count = 5, key = { "pinned_$it" }, contentType = { "note_card" }) { idx ->
                            val h = if (idx % 2 == 0) 240.dp else 185.dp
                            Box(modifier = Modifier.fillMaxWidth().height(h))
                        }
                        item(key = "header_notes", span = StaggeredGridItemSpan.FullLine, contentType = "section_header") {
                            Box(modifier = Modifier.fillMaxWidth().height(28.dp))
                        }
                        items(count = 103, key = { "large_$it" }, contentType = { "note_card" }) { idx ->
                            val h = when (idx) {
                                101 -> 340.dp
                                102 -> 140.dp
                                else -> (140 + (idx % 5) * 40).dp
                            }
                            Box(modifier = Modifier.fillMaxWidth().height(h))
                        }
                    }
                }
            }

            awaitCondition {
                val st = gridStateRef.get()
                st != null && st.layoutInfo.visibleItemsInfo.isNotEmpty() && st.canScrollForward
            }

            val done = AtomicBoolean(false)
            val elapsedMs = AtomicReference<Long>(0L)
            scenario.onActivity {
                val start = SystemClock.uptimeMillis()
                scopeRef.get()!!.launch {
                    gridStateRef.get()!!.smoothScrollToVeryBottom(columns = 2)
                    elapsedMs.set(SystemClock.uptimeMillis() - start)
                    done.set(true)
                }
            }

            awaitCondition(timeoutMs = 5_000L) { done.get() }
            SystemClock.sleep(50L)

            val state = gridStateRef.get()!!
            assertFalse("Expected exact bottom on 110-item staggered grid", state.canScrollForward)
            assertEquals(
                "Expected a single continuous scroll session even with mid-flight staging",
                1,
                scrollSessionStarts.get(),
            )
            assertTrue(
                "Expected smooth 110-item bottom scroll between 180ms and 1500ms, took ${elapsedMs.get()}ms",
                elapsedMs.get() in 180L..1500L,
            )

            // Now scroll all the way back to top with full-span Pinned & Notes headers + 135dp top padding
            scrollSessionStarts.set(0)
            val topDone = AtomicBoolean(false)
            val topElapsedMs = AtomicReference<Long>(0L)
            scenario.onActivity {
                val start = SystemClock.uptimeMillis()
                scopeRef.get()!!.launch {
                    gridStateRef.get()!!.smoothScrollToVeryTop(columns = 2)
                    topElapsedMs.set(SystemClock.uptimeMillis() - start)
                    topDone.set(true)
                }
            }

            awaitCondition(timeoutMs = 5_000L) { topDone.get() }
            SystemClock.sleep(50L)

            assertFalse("Expected exact top on 110-item staggered grid", state.canScrollBackward)
            assertEquals(0, state.firstVisibleItemIndex)
            assertEquals(0, state.firstVisibleItemScrollOffset)
            assertEquals(
                "Expected a single continuous scroll-to-top session even with mid-flight staging",
                1,
                scrollSessionStarts.get(),
            )
            assertTrue(
                "Expected smooth 110-item top scroll between 200ms and 1500ms, took ${topElapsedMs.get()}ms",
                topElapsedMs.get() in 200L..1500L,
            )
        }
    }

    @Test
    fun uniformGridAndList_scrollToExactBottomInSingleContinuousSession() {
        val uniformRef = AtomicReference<LazyGridState?>(null)
        val listRef = AtomicReference<LazyGridState?>(null)
        val scopeRef = AtomicReference<CoroutineScope?>(null)
        val uniformStarts = AtomicInteger(0)
        val listStarts = AtomicInteger(0)

        ActivityScenario.launch(ComponentActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.setContent {
                    val uniformState = rememberLazyGridState()
                    val listState = rememberLazyGridState()
                    val scope = rememberCoroutineScope()
                    uniformRef.set(uniformState)
                    listRef.set(listState)
                    scopeRef.set(scope)

                    LaunchedEffect(uniformState) {
                        var wasScrolling = false
                        snapshotFlow { uniformState.isScrollInProgress }.collect { scrolling ->
                            if (scrolling && !wasScrolling) uniformStarts.incrementAndGet()
                            wasScrolling = scrolling
                        }
                    }
                    LaunchedEffect(listState) {
                        var wasScrolling = false
                        snapshotFlow { listState.isScrollInProgress }.collect { scrolling ->
                            if (scrolling && !wasScrolling) listStarts.incrementAndGet()
                            wasScrolling = scrolling
                        }
                    }

                    Box(modifier = Modifier.fillMaxSize()) {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            state = uniformState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 112.dp, bottom = 140.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(count = 24, key = { "grid_$it" }, contentType = { "note_card" }) {
                                Box(modifier = Modifier.fillMaxWidth().height(180.dp))
                            }
                        }
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(1),
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 112.dp, bottom = 140.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(count = 24, key = { "list_$it" }, contentType = { "note_card" }) {
                                Box(modifier = Modifier.fillMaxWidth().height(124.dp))
                            }
                        }
                    }
                }
            }

            awaitCondition {
                val u = uniformRef.get()
                val l = listRef.get()
                u != null && l != null && u.canScrollForward && l.canScrollForward
            }

            val uniformDone = AtomicBoolean(false)
            val listDone = AtomicBoolean(false)
            scenario.onActivity {
                val scope = scopeRef.get()!!
                scope.launch {
                    uniformRef.get()!!.smoothScrollToVeryBottom(columns = 2)
                    uniformDone.set(true)
                }
                scope.launch {
                    listRef.get()!!.smoothScrollToVeryBottom(columns = 1)
                    listDone.set(true)
                }
            }

            awaitCondition(timeoutMs = 5_000L) { uniformDone.get() && listDone.get() }
            SystemClock.sleep(50L)

            assertFalse("Uniform grid must reach exact bottom", uniformRef.get()!!.canScrollForward)
            assertFalse("List view must reach exact bottom", listRef.get()!!.canScrollForward)
            assertEquals(1, uniformStarts.get())
            assertEquals(1, listStarts.get())

            // Verify smooth single-session return to top on both Uniform Grid and List views
            uniformStarts.set(0)
            listStarts.set(0)
            val uniformTopDone = AtomicBoolean(false)
            val listTopDone = AtomicBoolean(false)
            scenario.onActivity {
                val scope = scopeRef.get()!!
                scope.launch {
                    uniformRef.get()!!.smoothScrollToVeryTop(columns = 2)
                    uniformTopDone.set(true)
                }
                scope.launch {
                    listRef.get()!!.smoothScrollToVeryTop(columns = 1)
                    listTopDone.set(true)
                }
            }

            awaitCondition(timeoutMs = 5_000L) { uniformTopDone.get() && listTopDone.get() }
            SystemClock.sleep(50L)

            assertFalse("Uniform grid must reach exact top", uniformRef.get()!!.canScrollBackward)
            assertFalse("List view must reach exact top", listRef.get()!!.canScrollBackward)
            assertEquals(0, uniformRef.get()!!.firstVisibleItemIndex)
            assertEquals(0, uniformRef.get()!!.firstVisibleItemScrollOffset)
            assertEquals(0, listRef.get()!!.firstVisibleItemIndex)
            assertEquals(0, listRef.get()!!.firstVisibleItemScrollOffset)
            assertEquals(1, uniformStarts.get())
            assertEquals(1, listStarts.get())
        }
    }
}
