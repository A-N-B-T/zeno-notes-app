package com.example.zenonotes.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyLayoutScrollScope as GridLazyLayoutScrollScope
import androidx.compose.foundation.lazy.layout.LazyLayoutScrollScope
import androidx.compose.foundation.lazy.staggeredgrid.LazyLayoutScrollScope as StaggeredGridLazyLayoutScrollScope
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.example.zenonotes.ui.theme.LocalIsDarkTheme
import com.example.zenonotes.ui.theme.ZenoMotion
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.exp

internal const val SCROLL_JUMP_IDLE_HIDE_DELAY_MS = 2_500L
internal const val SCROLL_JUMP_POST_ACTION_HIDE_DELAY_MS = 1_750L
internal const val SCROLL_JUMP_DEFAULT_DEADZONE_PX = 30f
internal const val SCROLL_JUMP_BASE_STIFFNESS = 220f
internal const val SCROLL_JUMP_MAX_STIFFNESS = 4_800f
internal const val SCROLL_JUMP_BOTTOM_BASE_STIFFNESS = SCROLL_JUMP_BASE_STIFFNESS
internal const val SCROLL_JUMP_BOTTOM_MAX_STIFFNESS = SCROLL_JUMP_MAX_STIFFNESS
internal const val SCROLL_JUMP_MAX_CRUISE_VIEWPORTS_PER_SEC = 11.5f
internal const val SCROLL_JUMP_MAX_STEP_VIEWPORT_FRACTION = 0.22f
internal const val SCROLL_JUMP_BRAKE_RATE_PER_SEC = 6.2f
internal const val SCROLL_JUMP_ACCEL_RATE_PER_SEC = 14f
internal const val SCROLL_JUMP_MIN_SETTLE_SPEED_VIEWPORTS_PER_SEC = 0.14f
internal const val SCROLL_JUMP_MAX_DT_SEC = 1f / 45f

internal enum class ScrollJumpDirection {
    UP,
    DOWN,
}

/**
 * Pure state machine managing visibility, direction, deadzone filtering, edge flipping,
 * programmatic jump lifecycle, and suppression guards for the Home floating scroll button.
 */
@Stable
internal class HomeScrollJumpController(
    private val deadzonePx: Float = SCROLL_JUMP_DEFAULT_DEADZONE_PX,
    private val scrollBoundsProvider: (() -> Pair<Boolean, Boolean>)? = null,
) {
    var isVisible by mutableStateOf(false)
        private set

    var direction by mutableStateOf(ScrollJumpDirection.DOWN)
        private set

    var hideDelayMs by mutableLongStateOf(SCROLL_JUMP_IDLE_HIDE_DELAY_MS)
        private set

    var activityNonce by mutableIntStateOf(0)
        private set

    var isProgrammaticScrolling by mutableStateOf(false)
        private set

    private var accumulatedDeltaPx: Float = 0f
    private var lastCanScrollBackward: Boolean = false
    private var lastCanScrollForward: Boolean = false
    private var suppressed: Boolean = false

    val nestedScrollConnection: NestedScrollConnection = object : NestedScrollConnection {
        override fun onPostScroll(
            consumed: Offset,
            available: Offset,
            source: NestedScrollSource,
        ): Offset {
            if (consumed.y != 0f) {
                val (canBack, canFwd) = scrollBoundsProvider?.invoke()
                    ?: (lastCanScrollBackward to lastCanScrollForward)
                onUserScrollDelta(
                    consumedY = consumed.y,
                    canScrollBackward = canBack,
                    canScrollForward = canFwd,
                )
            }
            return Offset.Zero
        }
    }

    /**
     * Synchronizes scroll bounds and suppression guards (selection mode, drag-reorder,
     * IME keyboard open, toast pill visible, overlays open).
     */
    fun updateEnvironment(
        canScrollBackward: Boolean,
        canScrollForward: Boolean,
        isScrollInProgress: Boolean,
        isSuppressed: Boolean,
    ) {
        lastCanScrollBackward = canScrollBackward
        lastCanScrollForward = canScrollForward
        suppressed = isSuppressed

        val isScrollable = canScrollBackward || canScrollForward
        if (!isScrollable || isSuppressed) {
            if (isVisible) {
                isVisible = false
            }
            accumulatedDeltaPx = 0f
            return
        }

        if (!isScrollInProgress && !isProgrammaticScrolling) {
            accumulatedDeltaPx = 0f
        }

        if (isProgrammaticScrolling) {
            return
        }

        // Edge handling: reaching absolute top switches to Down; reaching absolute bottom switches to Up.
        // Only runs while the button is already visible so initial app launch, tiny sub-deadzone taps,
        // or programmatic resets (e.g. clearing search) never pop up the button unprompted.
        val reachedTop = !canScrollBackward && canScrollForward
        val reachedBottom = !canScrollForward && canScrollBackward

        if (isVisible && reachedTop && direction != ScrollJumpDirection.DOWN) {
            direction = ScrollJumpDirection.DOWN
            hideDelayMs = SCROLL_JUMP_IDLE_HIDE_DELAY_MS
            activityNonce++
        } else if (isVisible && reachedBottom && direction != ScrollJumpDirection.UP) {
            direction = ScrollJumpDirection.UP
            hideDelayMs = SCROLL_JUMP_IDLE_HIDE_DELAY_MS
            activityNonce++
        }
    }

    /**
     * Processes vertical scroll delta from [NestedScrollConnection.onPostScroll].
     * In Compose screen coordinates:
     * - `consumedY < 0` -> finger moved up -> scrolling DOWN toward the bottom of the list.
     * - `consumedY > 0` -> finger moved down -> scrolling UP toward the top of the list.
     */
    fun onUserScrollDelta(
        consumedY: Float,
        canScrollBackward: Boolean = lastCanScrollBackward,
        canScrollForward: Boolean = lastCanScrollForward,
    ) {
        lastCanScrollBackward = canScrollBackward
        lastCanScrollForward = canScrollForward

        val isScrollable = canScrollBackward || canScrollForward
        if (!isScrollable || suppressed || isProgrammaticScrolling || consumedY == 0f) {
            return
        }

        // Reset accumulation immediately on direction reversal so flipping feels crisp
        if (accumulatedDeltaPx != 0f && (accumulatedDeltaPx > 0f) != (consumedY > 0f)) {
            accumulatedDeltaPx = consumedY
        } else {
            val maxAccum = deadzonePx * 4f
            accumulatedDeltaPx = (accumulatedDeltaPx + consumedY).coerceIn(-maxAccum, maxAccum)
        }

        // While already visible, any ongoing scroll movement resets the inactivity countdown
        if (isVisible) {
            hideDelayMs = SCROLL_JUMP_IDLE_HIDE_DELAY_MS
            activityNonce++
        }

        if (abs(accumulatedDeltaPx) < deadzonePx) {
            return
        }

        val desiredDirection = when {
            !canScrollBackward && canScrollForward -> ScrollJumpDirection.DOWN
            !canScrollForward && canScrollBackward -> ScrollJumpDirection.UP
            accumulatedDeltaPx < 0f -> ScrollJumpDirection.DOWN
            else -> ScrollJumpDirection.UP
        }

        direction = desiredDirection
        isVisible = true
        hideDelayMs = SCROLL_JUMP_IDLE_HIDE_DELAY_MS
        activityNonce++
    }

    fun onProgrammaticJumpStarted() {
        isProgrammaticScrolling = true
        accumulatedDeltaPx = 0f
    }

    fun onProgrammaticJumpFinished(
        canScrollBackward: Boolean,
        canScrollForward: Boolean,
        wasInterrupted: Boolean = false,
    ) {
        lastCanScrollBackward = canScrollBackward
        lastCanScrollForward = canScrollForward
        isProgrammaticScrolling = false
        accumulatedDeltaPx = 0f

        val isScrollable = canScrollBackward || canScrollForward
        if (!isScrollable || suppressed) {
            isVisible = false
            return
        }

        if (!wasInterrupted) {
            when {
                !canScrollBackward && canScrollForward -> direction = ScrollJumpDirection.DOWN
                !canScrollForward && canScrollBackward -> direction = ScrollJumpDirection.UP
            }
            if (isVisible) {
                hideDelayMs = SCROLL_JUMP_POST_ACTION_HIDE_DELAY_MS
                activityNonce++
            }
        }
    }

    fun onViewModeChanged() {
        accumulatedDeltaPx = 0f
        isProgrammaticScrolling = false
    }

    fun onAutoHideTimeout() {
        isVisible = false
        accumulatedDeltaPx = 0f
    }
}

internal data class TopScrollMetrics(
    val totalItemsCount: Int,
    val minVisibleIndex: Int,
    val exactVisibleUnderflowPx: Float,
    val averageRowPitchPx: Float,
    val viewportHeightPx: Float,
    val canScrollBackward: Boolean,
) {
    val remainingItems: Int
        get() = minVisibleIndex.coerceAtLeast(0)

    val isFirstItemVisible: Boolean
        get() = totalItemsCount > 0 && minVisibleIndex <= 0
}

internal data class BottomScrollMetrics(
    val totalItemsCount: Int,
    val maxVisibleIndex: Int,
    val exactVisibleOverflowPx: Float,
    val averageRowPitchPx: Float,
    val viewportHeightPx: Float,
    val canScrollForward: Boolean,
) {
    val remainingItems: Int
        get() = (totalItemsCount - 1 - maxVisibleIndex).coerceAtLeast(0)

    val isLastItemVisible: Boolean
        get() = totalItemsCount > 0 && maxVisibleIndex >= totalItemsCount - 1
}

internal fun scrollTopStagingIndex(
    firstVisibleItemIndex: Int,
    columns: Int,
): Int? {
    // Keep short and medium lists (up to ~4 screens) 100% continuous with zero staging; for
    // long 100+ note libraries, stage mid-flight to a generous ~2-screen runway so the scroll
    // stays brisk (~0.6s) while gliding smoothly through authentic top cards into a soft stop.
    val runway = if (columns <= 1) 11 else 18
    val teleportTrigger = if (columns <= 1) 20 else 32
    return if (firstVisibleItemIndex > teleportTrigger) runway else null
}

internal fun scrollBottomStagingIndex(
    lastVisibleItemIndex: Int,
    totalItemsCount: Int,
    columns: Int,
): Int? {
    if (totalItemsCount <= 0) return null
    val lastIndex = totalItemsCount - 1
    val runway = if (columns <= 1) 11 else 18
    val teleportTrigger = if (columns <= 1) 20 else 32
    val remainingItems = (lastIndex - lastVisibleItemIndex).coerceAtLeast(0)
    if (remainingItems <= teleportTrigger) return null
    return (lastIndex - runway).coerceAtLeast(0)
}

internal fun computeFramePacedScrollStep(
    currentVelocityPxPerSec: Float,
    remainingPx: Float,
    viewportHeightPx: Float,
    dtSec: Float,
    isExactRemaining: Boolean,
): Pair<Float, Float> {
    if (remainingPx <= 0f || viewportHeightPx <= 0f || dtSec <= 0f) {
        return 0f to 0f
    }
    val clampedDt = dtSec.coerceIn(1f / 240f, SCROLL_JUMP_MAX_DT_SEC)
    val maxCruiseSpeed = viewportHeightPx * SCROLL_JUMP_MAX_CRUISE_VIEWPORTS_PER_SEC
    val minSettleSpeed = viewportHeightPx * SCROLL_JUMP_MIN_SETTLE_SPEED_VIEWPORTS_PER_SEC

    // Pure exponential-out braking curve: v_brake(rem) = brakeRate * rem.
    // Adding a tiny minimum settle floor that tapers smoothly to 0 in the last 18px prevents
    // an endless sub-pixel tail while preserving a feather-soft landing.
    val tailBlend = (remainingPx / 18f).coerceIn(0f, 1f)
    val brakeSpeed = (SCROLL_JUMP_BRAKE_RATE_PER_SEC * remainingPx + minSettleSpeed * tailBlend)
        .coerceAtMost(maxCruiseSpeed)

    val nextVelocity = if (brakeSpeed >= currentVelocityPxPerSec) {
        val alpha = 1f - exp(-SCROLL_JUMP_ACCEL_RATE_PER_SEC * clampedDt)
        currentVelocityPxPerSec + (brakeSpeed - currentVelocityPxPerSec) * alpha
    } else if (isExactRemaining) {
        // Once the target boundary item is visible, follow the exact braking envelope cleanly
        // (with gentle smoothing when above it) so we never overshoot or slam into the edge.
        val decelAlpha = 1f - exp(-18f * clampedDt)
        val smoothed = currentVelocityPxPerSec + (brakeSpeed - currentVelocityPxPerSec) * decelAlpha
        minOf(smoothed, maxOf(brakeSpeed, remainingPx / clampedDt))
    } else {
        val decelAlpha = 1f - exp(-12f * clampedDt)
        currentVelocityPxPerSec + (brakeSpeed - currentVelocityPxPerSec) * decelAlpha
    }

    val maxStepPx = viewportHeightPx * SCROLL_JUMP_MAX_STEP_VIEWPORT_FRACTION
    var stepPx = (nextVelocity * clampedDt).coerceAtMost(maxStepPx)
    if (isExactRemaining) {
        stepPx = stepPx.coerceAtMost(remainingPx)
    }
    return stepPx to nextVelocity
}

internal fun estimateRemainingTopScrollPx(
    metrics: TopScrollMetrics,
    columns: Int,
): Float {
    if (!metrics.canScrollBackward || metrics.totalItemsCount <= 0) return 0f
    if (metrics.isFirstItemVisible) {
        return metrics.exactVisibleUnderflowPx.coerceAtLeast(0f)
    }
    val remainingRows = metrics.remainingItems.toFloat() / columns.coerceAtLeast(1)
    return (metrics.exactVisibleUnderflowPx + remainingRows * metrics.averageRowPitchPx).coerceAtLeast(1f)
}

internal fun estimateRemainingBottomScrollPx(
    metrics: BottomScrollMetrics,
    columns: Int,
): Float {
    if (!metrics.canScrollForward || metrics.totalItemsCount <= 0) return 0f
    if (metrics.isLastItemVisible) {
        return metrics.exactVisibleOverflowPx.coerceAtLeast(0f)
    }
    val remainingRows = metrics.remainingItems.toFloat() / columns.coerceAtLeast(1)
    return (metrics.exactVisibleOverflowPx + remainingRows * metrics.averageRowPitchPx).coerceAtLeast(1f)
}

internal fun computeApproachStiffness(
    initialVelocityPxPerSec: Float,
    remainingDistancePx: Float,
    baseStiffness: Float = SCROLL_JUMP_BASE_STIFFNESS,
    maxStiffness: Float = SCROLL_JUMP_MAX_STIFFNESS,
): Float {
    if (remainingDistancePx <= 1f) return maxStiffness
    val v = initialVelocityPxPerSec.coerceAtLeast(0f)
    if (v <= 0f) return baseStiffness
    // Critically damped spring (dampingRatio = 1f) approaches target D without overshooting
    // whenever omega = sqrt(stiffness) >= v / D. A small safety factor absorbs frame discretization.
    val ratio = v / remainingDistancePx
    val noOvershootStiffness = ratio * ratio * 1.15f
    return noOvershootStiffness.coerceIn(baseStiffness, maxStiffness)
}

internal fun computeBottomApproachStiffness(
    initialVelocityPxPerSec: Float,
    remainingDistancePx: Float,
    baseStiffness: Float = SCROLL_JUMP_BOTTOM_BASE_STIFFNESS,
    maxStiffness: Float = SCROLL_JUMP_BOTTOM_MAX_STIFFNESS,
): Float = computeApproachStiffness(
    initialVelocityPxPerSec = initialVelocityPxPerSec,
    remainingDistancePx = remainingDistancePx,
    baseStiffness = baseStiffness,
    maxStiffness = maxStiffness,
)

private fun LazyGridState.readTopScrollMetrics(): TopScrollMetrics? {
    val info = layoutInfo
    val visible = info.visibleItemsInfo
    if (info.totalItemsCount <= 0 || visible.isEmpty()) return null
    var minIndex = Int.MAX_VALUE
    var minTop = Int.MAX_VALUE
    var heightSum = 0
    for (i in visible.indices) {
        val item = visible[i]
        if (item.index < minIndex) minIndex = item.index
        if (item.offset.y < minTop) minTop = item.offset.y
        heightSum += item.size.height
    }
    val topEdge = info.viewportStartOffset + info.beforeContentPadding
    val underflow = (topEdge - minTop).toFloat().coerceAtLeast(0f)
    val avgPitch = (heightSum.toFloat() / visible.size + info.mainAxisItemSpacing).coerceAtLeast(1f)
    return TopScrollMetrics(
        totalItemsCount = info.totalItemsCount,
        minVisibleIndex = minIndex,
        exactVisibleUnderflowPx = underflow,
        averageRowPitchPx = avgPitch,
        viewportHeightPx = info.viewportSize.height.toFloat().coerceAtLeast(1f),
        canScrollBackward = canScrollBackward,
    )
}

private fun LazyStaggeredGridState.readTopScrollMetrics(): TopScrollMetrics? {
    val info = layoutInfo
    val visible = info.visibleItemsInfo
    if (info.totalItemsCount <= 0 || visible.isEmpty()) return null
    var minIndex = Int.MAX_VALUE
    var minTop = Int.MAX_VALUE
    var heightSum = 0
    for (i in visible.indices) {
        val item = visible[i]
        if (item.index < minIndex) minIndex = item.index
        if (item.offset.y < minTop) minTop = item.offset.y
        heightSum += item.size.height
    }
    val topEdge = info.viewportStartOffset + info.beforeContentPadding
    val underflow = (topEdge - minTop).toFloat().coerceAtLeast(0f)
    val avgPitch = (heightSum.toFloat() / visible.size + info.mainAxisItemSpacing).coerceAtLeast(1f)
    return TopScrollMetrics(
        totalItemsCount = info.totalItemsCount,
        minVisibleIndex = minIndex,
        exactVisibleUnderflowPx = underflow,
        averageRowPitchPx = avgPitch,
        viewportHeightPx = info.viewportSize.height.toFloat().coerceAtLeast(1f),
        canScrollBackward = canScrollBackward,
    )
}

private fun LazyGridState.readBottomScrollMetrics(): BottomScrollMetrics? {
    val info = layoutInfo
    val visible = info.visibleItemsInfo
    if (info.totalItemsCount <= 0 || visible.isEmpty()) return null
    var maxIndex = -1
    var maxBottom = Int.MIN_VALUE
    var heightSum = 0
    for (i in visible.indices) {
        val item = visible[i]
        if (item.index > maxIndex) maxIndex = item.index
        val bottom = item.offset.y + item.size.height
        if (bottom > maxBottom) maxBottom = bottom
        heightSum += item.size.height
    }
    val bottomEdge = info.viewportEndOffset - info.afterContentPadding
    val overflow = (maxBottom - bottomEdge).toFloat().coerceAtLeast(0f)
    val avgPitch = (heightSum.toFloat() / visible.size + info.mainAxisItemSpacing).coerceAtLeast(1f)
    return BottomScrollMetrics(
        totalItemsCount = info.totalItemsCount,
        maxVisibleIndex = maxIndex,
        exactVisibleOverflowPx = overflow,
        averageRowPitchPx = avgPitch,
        viewportHeightPx = info.viewportSize.height.toFloat().coerceAtLeast(1f),
        canScrollForward = canScrollForward,
    )
}

private fun LazyStaggeredGridState.readBottomScrollMetrics(): BottomScrollMetrics? {
    val info = layoutInfo
    val visible = info.visibleItemsInfo
    if (info.totalItemsCount <= 0 || visible.isEmpty()) return null
    var maxIndex = -1
    var maxBottom = Int.MIN_VALUE
    var heightSum = 0
    for (i in visible.indices) {
        val item = visible[i]
        if (item.index > maxIndex) maxIndex = item.index
        val bottom = item.offset.y + item.size.height
        if (bottom > maxBottom) maxBottom = bottom
        heightSum += item.size.height
    }
    val bottomEdge = info.viewportEndOffset - info.afterContentPadding
    val overflow = (maxBottom - bottomEdge).toFloat().coerceAtLeast(0f)
    val avgPitch = (heightSum.toFloat() / visible.size + info.mainAxisItemSpacing).coerceAtLeast(1f)
    return BottomScrollMetrics(
        totalItemsCount = info.totalItemsCount,
        maxVisibleIndex = maxIndex,
        exactVisibleOverflowPx = overflow,
        averageRowPitchPx = avgPitch,
        viewportHeightPx = info.viewportSize.height.toFloat().coerceAtLeast(1f),
        canScrollForward = canScrollForward,
    )
}

internal suspend fun LazyGridState.smoothScrollToVeryTop(columns: Int) {
    animateSmoothScrollToVeryTop(
        columns = columns,
        readMetrics = ::readTopScrollMetrics,
        createLazyScope = { scrollScope -> GridLazyLayoutScrollScope(this, scrollScope) },
    )
}

internal suspend fun LazyStaggeredGridState.smoothScrollToVeryTop(columns: Int) {
    animateSmoothScrollToVeryTop(
        columns = columns,
        readMetrics = ::readTopScrollMetrics,
        createLazyScope = { scrollScope -> StaggeredGridLazyLayoutScrollScope(this, scrollScope) },
    )
}

internal suspend fun LazyGridState.smoothScrollToVeryBottom(columns: Int) {
    animateSmoothScrollToVeryBottom(
        columns = columns,
        readMetrics = ::readBottomScrollMetrics,
        createLazyScope = { scrollScope -> GridLazyLayoutScrollScope(this, scrollScope) },
    )
}

internal suspend fun LazyStaggeredGridState.smoothScrollToVeryBottom(columns: Int) {
    animateSmoothScrollToVeryBottom(
        columns = columns,
        readMetrics = ::readBottomScrollMetrics,
        createLazyScope = { scrollScope -> StaggeredGridLazyLayoutScrollScope(this, scrollScope) },
    )
}

/**
 * Single-session, frame-paced, closed-loop smooth scroll to the exact very top `(0, 0)`.
 *
 * Eliminates every cause of Go-to-Top lag, stutter, and instant-snap feel:
 * 1. Keeps the entire animation inside one `scroll { ... }` session (zero `isScrollInProgress`
 *    flips and zero `withFrameNanos` phase-boundary pauses).
 * 2. Drives scrolling with a frame-paced (`withFrameNanos`) timestep clamped to `<= 22ms` and a
 *    bounded per-frame scroll step so Compose's LazyLayout prefetcher stays ahead of new cards
 *    (composing only ~1–3 cards/frame) and any GC hiccup can NEVER trigger a wall-clock catch-up
 *    teleport spiral.
 * 3. Glides continuously across 100+ note libraries with zero 10-card `snapToItem` composition
 *    freezes, only staging mid-flight for truly gigantic libraries (> 160 / 90 items).
 * 4. Tracks item `0` directly inside `visibleItemsInfo` across the entire top `beforeContentPadding`
 *    region (~135dp before resting top) for a feather-soft exponential-out landing at `(0, 0)`.
 */
internal suspend fun ScrollableState.animateSmoothScrollToVeryTop(
    columns: Int,
    readMetrics: () -> TopScrollMetrics?,
    createLazyScope: (ScrollScope) -> LazyLayoutScrollScope,
) {
    val initial = readMetrics() ?: return
    if (initial.totalItemsCount <= 0 || !initial.canScrollBackward) return

    scroll {
        val lazyScope = createLazyScope(this)
        var lastFrameNanos = -1L
        var velocityPxPerSec = 0f
        var cumulativeScrollPx = 0f
        var hasStaged = false
        var stalledFrames = 0
        var frameCount = 0

        while (frameCount < 360) {
            val frameNanos = withFrameNanos { it }
            val dtSec = if (lastFrameNanos < 0L) {
                1f / 60f
            } else {
                ((frameNanos - lastFrameNanos) / 1_000_000_000f)
                    .coerceIn(1f / 240f, SCROLL_JUMP_MAX_DT_SEC)
            }
            lastFrameNanos = frameNanos
            frameCount++

            val metrics = readMetrics() ?: break
            if (!metrics.canScrollBackward) break

            val viewportPx = metrics.viewportHeightPx
            if (!hasStaged && cumulativeScrollPx >= viewportPx * 0.65f) {
                val stageIndex = scrollTopStagingIndex(
                    firstVisibleItemIndex = metrics.minVisibleIndex,
                    columns = columns,
                )
                if (stageIndex != null) {
                    hasStaged = true
                    lazyScope.snapToItem(index = stageIndex, offset = 0)
                    // Reset frame clock so the very next vsync advances smoothly by one normal
                    // frame step (never catching up wall-clock time or wasting a stationary frame).
                    lastFrameNanos = -1L
                    continue
                }
            }

            val isExact = metrics.isFirstItemVisible
            val remainingPx = estimateRemainingTopScrollPx(metrics, columns)
            if (isExact && remainingPx <= 1.5f) {
                scrollBy(-(remainingPx + 1f))
                break
            }

            val (stepPx, nextVelocity) = computeFramePacedScrollStep(
                currentVelocityPxPerSec = velocityPxPerSec,
                remainingPx = remainingPx,
                viewportHeightPx = viewportPx,
                dtSec = dtSec,
                isExactRemaining = isExact,
            )
            velocityPxPerSec = nextVelocity
            if (stepPx <= 0.1f) {
                if (isExact) {
                    scrollBy(-(remainingPx + 1f))
                }
                break
            }

            val consumed = -scrollBy(-stepPx)
            cumulativeScrollPx += consumed

            val post = readMetrics()
            if (post == null || !post.canScrollBackward) break
            if (stepPx >= 2f && consumed <= 0.5f) {
                stalledFrames++
                if (stalledFrames >= 2) break
            } else {
                stalledFrames = 0
            }
        }
    }
}

/**
 * Single-session, frame-paced, closed-loop smooth scroll to the exact very bottom.
 *
 * Shares the exact same frame-paced integrator and exponential-out landing physics as
 * [animateSmoothScrollToVeryTop] so scrolling up and down feel identically smooth and responsive.
 */
internal suspend fun ScrollableState.animateSmoothScrollToVeryBottom(
    columns: Int,
    readMetrics: () -> BottomScrollMetrics?,
    createLazyScope: (ScrollScope) -> LazyLayoutScrollScope,
) {
    val initial = readMetrics() ?: return
    if (initial.totalItemsCount <= 0 || !initial.canScrollForward) return

    scroll {
        val lazyScope = createLazyScope(this)
        var lastFrameNanos = -1L
        var velocityPxPerSec = 0f
        var cumulativeScrollPx = 0f
        var hasStaged = false
        var stalledFrames = 0
        var frameCount = 0

        while (frameCount < 360) {
            val frameNanos = withFrameNanos { it }
            val dtSec = if (lastFrameNanos < 0L) {
                1f / 60f
            } else {
                ((frameNanos - lastFrameNanos) / 1_000_000_000f)
                    .coerceIn(1f / 240f, SCROLL_JUMP_MAX_DT_SEC)
            }
            lastFrameNanos = frameNanos
            frameCount++

            val metrics = readMetrics() ?: break
            if (!metrics.canScrollForward) break

            val viewportPx = metrics.viewportHeightPx
            if (!hasStaged && cumulativeScrollPx >= viewportPx * 0.65f) {
                val stageIndex = scrollBottomStagingIndex(
                    lastVisibleItemIndex = metrics.maxVisibleIndex,
                    totalItemsCount = metrics.totalItemsCount,
                    columns = columns,
                )
                if (stageIndex != null) {
                    hasStaged = true
                    lazyScope.snapToItem(index = stageIndex, offset = 0)
                    lastFrameNanos = -1L
                    continue
                }
            }

            val isExact = metrics.isLastItemVisible
            val remainingPx = estimateRemainingBottomScrollPx(metrics, columns)
            if (isExact && remainingPx <= 1.5f) {
                scrollBy(remainingPx + 1f)
                break
            }

            val (stepPx, nextVelocity) = computeFramePacedScrollStep(
                currentVelocityPxPerSec = velocityPxPerSec,
                remainingPx = remainingPx,
                viewportHeightPx = viewportPx,
                dtSec = dtSec,
                isExactRemaining = isExact,
            )
            velocityPxPerSec = nextVelocity
            if (stepPx <= 0.1f) {
                if (isExact) {
                    scrollBy(remainingPx + 1f)
                }
                break
            }

            val consumed = scrollBy(stepPx)
            cumulativeScrollPx += consumed

            val post = readMetrics()
            if (post == null || !post.canScrollForward) break
            if (stepPx >= 2f && consumed <= 0.5f) {
                stalledFrames++
                if (stalledFrames >= 2) break
            } else {
                stalledFrames = 0
            }
        }
    }
}

/**
 * Isolated leaf host for [HomeScrollJumpButton] and its auto-hide timer so reading scroll
 * progress, visibility, direction, and activity nonces never recomposes [HomeScreen].
 */
@Composable
internal fun HomeScrollJumpHost(
    controller: HomeScrollJumpController,
    isGridScrolling: () -> Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isVisible = controller.isVisible
    val direction = controller.direction
    val isProgrammaticScrolling = controller.isProgrammaticScrolling
    val activityNonce = controller.activityNonce
    val hideDelayMs = controller.hideDelayMs
    val gridScrolling = isGridScrolling()

    LaunchedEffect(
        isVisible,
        gridScrolling,
        isProgrammaticScrolling,
        activityNonce,
        hideDelayMs,
    ) {
        if (isVisible && !gridScrolling && !isProgrammaticScrolling) {
            delay(hideDelayMs)
            controller.onAutoHideTimeout()
        }
    }

    HomeScrollJumpButton(
        visible = isVisible,
        direction = direction,
        onClick = onClick,
        modifier = modifier,
    )
}

/**
 * Compact, calm circular floating scroll jump button matching Zeno Notes' floating dock
 * surface, hairline border, and soft elevation in both Light and Dark themes.
 */
@Composable
internal fun HomeScrollJumpButton(
    visible: Boolean,
    direction: ScrollJumpDirection,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val colorScheme = MaterialTheme.colorScheme

    val containerColor = if (isDark) {
        colorScheme.surfaceContainerHigh
    } else {
        colorScheme.surfaceContainerLowest
    }
    val borderWidth = if (isDark) 0.75.dp else 1.dp
    val borderColor = if (isDark) {
        colorScheme.outlineVariant.copy(alpha = 0.56f)
    } else {
        colorScheme.outline.copy(alpha = 0.36f)
    }
    val iconTint = colorScheme.onSurface.copy(alpha = if (isDark) 0.88f else 0.82f)
    val darkButtonShadow = Color.Black.copy(alpha = 0.52f)
    val lightShadowBleed = 22.dp
    val shadowBleedPx = if (isDark) 0 else with(LocalDensity.current) { lightShadowBleed.roundToPx() }
    val lightAmbientShadow = remember {
        Shadow(
            radius = 10.dp,
            color = Color(0xFF23201D),
            offset = DpOffset(0.dp, 3.dp),
            alpha = 0.13f,
        )
    }
    val lightContactShadow = remember {
        Shadow(
            radius = 2.5.dp,
            color = Color(0xFF23201D),
            offset = DpOffset(0.dp, 1.dp),
            alpha = 0.06f,
        )
    }

    val arrowRotation by animateFloatAsState(
        targetValue = if (direction == ScrollJumpDirection.UP) 0f else 180f,
        animationSpec = spring(
            dampingRatio = 0.82f,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "homeScrollJumpArrowRotation",
    )

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(
            animationSpec = tween(durationMillis = 220, easing = ZenoMotion.GlideEasing),
        ) + scaleIn(
            animationSpec = tween(durationMillis = 240, easing = ZenoMotion.GlideEasing),
            initialScale = 0.84f,
        ) + slideInVertically(
            animationSpec = tween(durationMillis = 240, easing = ZenoMotion.GlideEasing),
            initialOffsetY = { (it - shadowBleedPx * 2).coerceAtLeast(0) / 3 },
        ),
        exit = fadeOut(
            animationSpec = tween(durationMillis = 220, easing = ZenoMotion.GlideExitEasing),
        ) + scaleOut(
            animationSpec = tween(durationMillis = 220, easing = ZenoMotion.GlideExitEasing),
            targetScale = 0.84f,
        ) + slideOutVertically(
            animationSpec = tween(durationMillis = 220, easing = ZenoMotion.GlideExitEasing),
            targetOffsetY = { (it - shadowBleedPx * 2).coerceAtLeast(0) / 3 },
        ),
        modifier = if (isDark) {
            modifier
        } else {
            // Keep the shadow bleed inside AnimatedVisibility's alpha graphicsLayer while
            // preserving the exact 42.dp layout footprint and position above the search bar.
            modifier.layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                if (placeable.width == 0 || placeable.height == 0) {
                    layout(0, 0) {}
                } else {
                    val width = (placeable.width - shadowBleedPx * 2).coerceAtLeast(0)
                    val height = (placeable.height - shadowBleedPx * 2).coerceAtLeast(0)
                    layout(width, height) {
                        placeable.place(-shadowBleedPx, -shadowBleedPx)
                    }
                }
            }
        },
    ) {
        val surfaceModifier = if (isDark) {
            Modifier
                .size(42.dp)
                .shadow(
                    elevation = 10.dp,
                    shape = CircleShape,
                    ambientColor = darkButtonShadow,
                    spotColor = darkButtonShadow,
                )
        } else {
            // Use Canvas dropShadow in Light Mode so the circular shadow is perfectly round
            // (no HWUI polygonal cutout artifacts) and fades smoothly 1:1 with alpha < 1f.
            Modifier
                .size(42.dp)
                .dropShadow(shape = CircleShape, shadow = lightAmbientShadow)
                .dropShadow(shape = CircleShape, shadow = lightContactShadow)
        }

        Box(modifier = if (isDark) Modifier else Modifier.padding(lightShadowBleed)) {
            Surface(
                onClick = onClick,
                shape = CircleShape,
                color = containerColor,
                contentColor = iconTint,
                shadowElevation = 0.dp,
                border = BorderStroke(borderWidth, borderColor),
                modifier = surfaceModifier.semantics {
                    contentDescription = if (direction == ScrollJumpDirection.UP) {
                        "Scroll to top"
                    } else {
                        "Scroll to bottom"
                    }
                },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowUpward,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier
                            .size(20.dp)
                            .graphicsLayer {
                                rotationZ = arrowRotation
                            },
                    )
                }
            }
        }
    }
}
