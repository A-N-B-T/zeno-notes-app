package com.example.zenonotes.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateTo
import androidx.compose.animation.core.copy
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
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.zenonotes.ui.theme.LocalIsDarkTheme
import com.example.zenonotes.ui.theme.ZenoMotion
import kotlinx.coroutines.delay
import kotlin.math.abs

internal const val SCROLL_JUMP_IDLE_HIDE_DELAY_MS = 2_500L
internal const val SCROLL_JUMP_POST_ACTION_HIDE_DELAY_MS = 1_750L
internal const val SCROLL_JUMP_DEFAULT_DEADZONE_PX = 30f
internal const val SCROLL_JUMP_BOTTOM_BASE_STIFFNESS = 580f
internal const val SCROLL_JUMP_BOTTOM_MAX_STIFFNESS = 4_800f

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
    val runway = if (columns <= 1) 6 else 8
    val teleportTrigger = if (columns <= 1) 14 else 20
    return if (firstVisibleItemIndex > teleportTrigger) runway else null
}

internal fun scrollBottomStagingIndex(
    lastVisibleItemIndex: Int,
    totalItemsCount: Int,
    columns: Int,
): Int? {
    if (totalItemsCount <= 0) return null
    val lastIndex = totalItemsCount - 1
    val runway = if (columns <= 1) 6 else 8
    val teleportTrigger = if (columns <= 1) 14 else 20
    val remainingItems = (lastIndex - lastVisibleItemIndex).coerceAtLeast(0)
    if (remainingItems <= teleportTrigger) return null
    return (lastIndex - runway).coerceAtLeast(0)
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

internal fun computeBottomApproachStiffness(
    initialVelocityPxPerSec: Float,
    remainingDistancePx: Float,
    baseStiffness: Float = SCROLL_JUMP_BOTTOM_BASE_STIFFNESS,
    maxStiffness: Float = SCROLL_JUMP_BOTTOM_MAX_STIFFNESS,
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
    val totalItems = layoutInfo.totalItemsCount
    if (totalItems <= 0 || !canScrollBackward) return

    // For long lists/grids (e.g. 100+ notes), skip composing dozens of off-screen intermediate
    // cards by staging ~1 screen below the top, then gliding smoothly to (0, 0) in one curve.
    val stageIndex = scrollTopStagingIndex(firstVisibleItemIndex, columns)
    if (stageIndex != null) {
        scrollToItem(index = stageIndex, scrollOffset = 0)
        withFrameNanos { }
    }
    animateScrollToItem(index = 0, scrollOffset = 0)
}

internal suspend fun LazyStaggeredGridState.smoothScrollToVeryTop(columns: Int) {
    val totalItems = layoutInfo.totalItemsCount
    if (totalItems <= 0 || !canScrollBackward) return

    val stageIndex = scrollTopStagingIndex(firstVisibleItemIndex, columns)
    if (stageIndex != null) {
        scrollToItem(index = stageIndex, scrollOffset = 0)
        withFrameNanos { }
    }
    animateScrollToItem(index = 0, scrollOffset = 0)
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
 * Single-session, closed-loop, velocity-continuous smooth scroll to the exact very bottom.
 *
 * Eliminates the frame-0 teleport freeze, frame-1 composition spike, and two-step undershoot
 * lurch by:
 * 1. Keeping the entire animation inside one `scroll { ... }` session (zero `isScrollInProgress`
 *    flips and zero `withFrameNanos` pauses between phases).
 * 2. Starting motion immediately from rest on frame 1 with a critically damped spring, and only
 *    staging mid-flight for genuinely large lists (> 14/20 remaining items).
 * 3. Switching seamlessly (preserving velocity via `sequentialAnimation = true`) to the exact
 *    pixel overflow the instant the last item enters the viewport, using a no-overshoot critically
 *    damped spring stiffness matched to the live approach velocity.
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
        var anim = AnimationState(0f)
        var hasTeleported = false

        // Phase 1: Continuous velocity-coupled cruise until the last item enters the viewport.
        var cruiseLoops = 0
        while (cruiseLoops < 24) {
            val metrics = readMetrics() ?: return@scroll
            if (!metrics.canScrollForward) return@scroll
            if (metrics.isLastItemVisible) break
            cruiseLoops++

            val viewportPx = metrics.viewportHeightPx
            val estimatedRemaining = estimateRemainingBottomScrollPx(metrics, columns)
            val maxStepTarget = viewportPx * 1.8f
            val targetPx = maxOf(estimatedRemaining * 1.2f, viewportPx * 1.1f).coerceAtMost(maxStepTarget)
            val reTargetAtPx = (targetPx * 0.6f).coerceAtLeast(viewportPx * 0.45f)
            val teleportAfterPx = viewportPx * 0.35f

            val carryVelocity = anim.velocity > 0.1f
            anim = if (carryVelocity) anim.copy(value = 0f) else AnimationState(0f)
            var prevValue = 0f
            var hitBoundary = false
            var foundLastItem = false

            anim.animateTo(
                targetValue = targetPx,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = SCROLL_JUMP_BOTTOM_BASE_STIFFNESS,
                    visibilityThreshold = 0.5f,
                ),
                sequentialAnimation = carryVelocity,
            ) {
                val coerced = value.coerceAtMost(targetPx)
                val delta = coerced - prevValue
                if (delta > 0f) {
                    val consumed = scrollBy(delta)
                    prevValue += delta

                    val live = readMetrics()
                    if (live == null || !live.canScrollForward || (delta >= 1f && consumed < delta - 0.5f)) {
                        hitBoundary = true
                        cancelAnimation()
                        return@animateTo
                    }
                    if (live.isLastItemVisible) {
                        foundLastItem = true
                        cancelAnimation()
                        return@animateTo
                    }
                    // For genuinely large lists (e.g. 100+ notes), teleport mid-flight after
                    // immediate initial motion so off-screen cards are skipped without a tap freeze.
                    if (!hasTeleported && prevValue >= teleportAfterPx) {
                        val stageIndex = scrollBottomStagingIndex(
                            lastVisibleItemIndex = live.maxVisibleIndex,
                            totalItemsCount = live.totalItemsCount,
                            columns = columns,
                        )
                        if (stageIndex != null) {
                            hasTeleported = true
                            lazyScope.snapToItem(index = stageIndex, offset = 0)
                            cancelAnimation()
                            return@animateTo
                        }
                    }
                    if (prevValue >= reTargetAtPx) {
                        cancelAnimation()
                        return@animateTo
                    }
                }
            }

            if (hitBoundary) return@scroll
            if (foundLastItem) break
        }

        // Phase 2: The last item is visible, so exactVisibleOverflowPx is exact to the pixel.
        // Carry live velocity seamlessly into one critically damped deceleration curve to the bottom.
        var settleAttempts = 0
        while (settleAttempts < 2) {
            val metrics = readMetrics() ?: return@scroll
            if (!metrics.canScrollForward) return@scroll
            val exactRemaining = metrics.exactVisibleOverflowPx
            if (exactRemaining <= 1f) {
                scrollBy(exactRemaining.coerceAtLeast(1f))
                return@scroll
            }
            settleAttempts++

            val carryVelocity = anim.velocity > 0.1f
            val approachStiffness = computeBottomApproachStiffness(
                initialVelocityPxPerSec = if (carryVelocity) anim.velocity else 0f,
                remainingDistancePx = exactRemaining,
            )

            anim = if (carryVelocity) anim.copy(value = 0f) else AnimationState(0f)
            var prevValue = 0f
            var hitBoundary = false

            anim.animateTo(
                targetValue = exactRemaining,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = approachStiffness,
                    visibilityThreshold = 1.5f,
                ),
                sequentialAnimation = carryVelocity,
            ) {
                val coerced = value.coerceAtMost(exactRemaining)
                val delta = coerced - prevValue
                if (delta > 0f) {
                    val consumed = scrollBy(delta)
                    prevValue += delta

                    val live = readMetrics()
                    if (live == null || !live.canScrollForward || (delta >= 1f && consumed < delta - 0.5f)) {
                        hitBoundary = true
                        cancelAnimation()
                        return@animateTo
                    }
                }
            }

            if (hitBoundary) return@scroll
            val post = readMetrics() ?: return@scroll
            if (!post.canScrollForward) return@scroll
            if (post.exactVisibleOverflowPx <= 4f) {
                scrollBy(post.exactVisibleOverflowPx.coerceAtLeast(1f))
                return@scroll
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
    val borderColor = colorScheme.outlineVariant.copy(alpha = if (isDark) 0.56f else 0.62f)
    val iconTint = colorScheme.onSurface.copy(alpha = if (isDark) 0.88f else 0.82f)
    val buttonShadow = if (isDark) {
        Color.Black.copy(alpha = 0.52f)
    } else {
        Color(0xFF23201D).copy(alpha = 0.14f)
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
            initialOffsetY = { it / 3 },
        ),
        exit = fadeOut(
            animationSpec = tween(durationMillis = 220, easing = ZenoMotion.GlideExitEasing),
        ) + scaleOut(
            animationSpec = tween(durationMillis = 220, easing = ZenoMotion.GlideExitEasing),
            targetScale = 0.84f,
        ) + slideOutVertically(
            animationSpec = tween(durationMillis = 220, easing = ZenoMotion.GlideExitEasing),
            targetOffsetY = { it / 3 },
        ),
        modifier = modifier,
    ) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = containerColor,
            contentColor = iconTint,
            border = BorderStroke(0.75.dp, borderColor),
            modifier = Modifier
                .size(42.dp)
                .shadow(
                    elevation = 10.dp,
                    shape = CircleShape,
                    ambientColor = buttonShadow,
                    spotColor = buttonShadow,
                )
                .semantics {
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
